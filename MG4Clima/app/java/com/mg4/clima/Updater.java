// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Aggiornamento di MG4 Clima dalle impostazioni, come MG4 Launcher: legge releases/latest.json del repository GitHub
 * (voce "MG4Clima", un solo APK per tutti i modelli), scarica l'APK, controlla dimensione, impronta SHA-256 (se c'è),
 * pacchetto e versione, e lo installa con PackageInstaller (firma di piattaforma: nessuna conferma).
 * 1.5.0: regola delle reti (vedi {@link Rete}): in Wi-Fi scarica da solo, con la connessione dati chiede prima
 * (anche per gli aggiornamenti obbligatori); se a metà si passa ai dati mette in pausa e riprende col Wi-Fi.
 */
final class Updater {
    private static final String REPO = "ernestomicco2026-cell/HVAC-Clima-MG4";
    private static final String API = "https://api.github.com/repos/" + REPO + "/contents/";
    private static final String RAW = "https://raw.githubusercontent.com/" + REPO + "/main/";
    private static final String KEY = "MG4Clima";
    /** 1.5.0: solo per le prove sul banco (server locale); in auto resta sempre null. */
    static volatile String testBase;
    private static final String ACTION_RESULT = "com.mg4.clima.UPDATE_RESULT";

    static final class Release {
        /** minima (1.4.2): versione più vecchia ammessa; sotto si aggiorna da soli ad auto ferma (vedi Remote). */
        String version = "", notes = "", apk = "", sha256 = "", minima = "";
        long size;
        boolean newer;
        /** 2.0.3: versione saltata in MG4 Store (mg4_salta_com.mg4.clima) e valore letto della chiave. */
        boolean saltata;
        String salto = "";
    }

    interface Listener {
        /** Sul thread principale. busy = operazione in corso. */
        void status(String text, Release r, boolean busy);
    }

    private static Updater instance;
    private final Context ctx;
    private final Handler bg, main = new Handler(Looper.getMainLooper());
    private Listener listener;
    private volatile boolean busy;
    private String lastText = "";
    private Release last;

    static synchronized Updater get(Context c) {
        L.pronto(c);   // 2.0.2: messaggi dell'aggiornamento anche senza schermata aperta
        if (instance == null) instance = new Updater(c.getApplicationContext());
        return instance;
    }

    private Updater(Context c) {
        ctx = c;
        HandlerThread t = new HandlerThread("mg4-clima-update");
        t.start();
        bg = new Handler(t.getLooper());
        Rete.watch(c, () -> onWifi("rete"));   // 1.5.0
    }

    void setListener(Listener l) {
        listener = l;
    }

    boolean busy() {
        return busy;
    }

    String lastText() {
        return lastText;
    }

    Release last() {
        return last;
    }

    private void status(String s, Release r, boolean b) {
        busy = b;
        lastText = s;
        main.post(() -> {
            if (listener != null) listener.status(s, r, b);
        });
    }

    /** Controlla se c'è una versione nuova. */
    void check() {
        if (busy) return;
        status(L.s(R.string.u_checking), null, true);
        bg.post(() -> {
            try {
                Release r = latest();
                last = r;
                if (r.apk.isEmpty()) status(L.s(R.string.u_none), r, false);
                else if (r.newer) status(L.f(R.string.u_available, r.version), r, false);
                else status(L.f(R.string.u_latest, BuildInfo.version(ctx)), r, false);
                Store.event(ctx, "aggiornamenti: ultima " + (r.version.isEmpty() ? "nessuna" : r.version) + (r.newer ? " (nuova)" : ""));
            } catch (Exception e) {
                status(L.f(R.string.u_check_failed, msg(e)), null, false);
                if (!Store.netOncePerDay(ctx, e, "aggiornamenti.controllo", "aggiornamenti: controllo non riuscito"))   // 1.5.1
                    Store.event(ctx, "aggiornamenti: controllo non riuscito " + e);
            }
        });
    }

    // ---- 1.5.0: regola Wi-Fi / connessione dati -----------------------------------------------------------------
    /** Aggiornamento in attesa di una risposta (connessione dati) o del Wi-Fi. */
    static final class Ask {
        final Release r;
        /** "aggiornamento" (dalle impostazioni) o "aggiornamento obbligatorio" (minima, da Remote). */
        final String cosa;
        /** true = scaricamento iniziato e messo in pausa a metà. */
        final boolean paused;
        final long done;

        Ask(Release r, String cosa, boolean paused, long done) {
            this.r = r;
            this.cosa = cosa;
            this.paused = paused;
            this.done = done;
        }

        /** MB ancora da scaricare. */
        double mb() {
            long tot = r.size > 0 ? r.size : 0;
            return Math.max(0, tot - done) / 1048576.0;
        }
    }

    /** Domanda da mostrare (null = nessuna). */
    private volatile Ask question;
    /** Lavoro da riprendere appena torna il Wi-Fi (null = nessuno). */
    private volatile Ask waiting;
    /** Ok dato per scaricare con i dati (vale per lo scaricamento in corso). */
    private volatile boolean dataOk;
    /** La schermata mostra la domanda (sul thread principale). */
    static volatile Runnable askListener;

    Ask question() {
        return question;
    }

    /** Con la rete di adesso, uno scaricamento chiederebbe prima? */
    boolean wouldAsk() {
        return !Rete.now(ctx).wifi() && Store.askOnData(ctx);
    }

    static String mbText(double mb) {
        return String.format(L.locale(), "%.1f", Math.max(0.1, mb));   // virgola o punto secondo la lingua dell'app
    }

    private static String mbLog(double mb) {
        return String.format(java.util.Locale.US, "%.1f MB", mb);
    }

    /** Scarica e installa la versione trovata (dalle impostazioni). */
    void install(Release r) {
        start(r, "aggiornamento");
    }

    /** Aggiornamento obbligatorio (Remote, "minima"): stessa regola, anche lui chiede con i dati. */
    void installForced(Release r) {
        start(r, "aggiornamento obbligatorio");
    }

    private void start(Release r, String cosa) {
        if (busy || r == null || r.apk.isEmpty()) return;
        if (!Sblocco.ce(ctx, "aggiornamento")) return;   // 2.0.4: il file è nella memoria normale (cache)
        if (Officina.attiva(ctx)) {   // 2.0.3: in officina niente aggiornamenti (ripartono alla fine)
            Store.event(ctx, "aggiornamenti: rimandato (officina) · " + cosa + " " + r.version);
            return;
        }
        if (!cosa.endsWith("obbligatorio") && SaltaRegole.saltata(salto(ctx), r.version)) {   // 2.0.3: saltata in MG4 Store (riletta adesso)
            Store.event(ctx, "aggiornamenti: " + r.version + " saltata in MG4 Store: non installata");
            return;
        }
        if (r.sha256.isEmpty()) {   // 1.5.3: senza sha256 non si scarica e non si installa (Wi-Fi o dati)
            shaCheck = Verifiche.OK + " " + cosa + " " + r.version + " rifiutato: sha256 mancante in latest.json";
            Store.event(ctx, "aggiornamenti: sha256 mancante: non installato (" + cosa + " " + r.version + ")");
            status(L.s(R.string.u_no_sha), r, false);
            return;
        }
        Ask q = question;
        if (q != null && q.r.version.equals(r.version)) {   // domanda già aperta per questa versione
            showAsk();
            return;
        }
        Rete.Stato net = Rete.now(ctx);
        boolean ask = !net.wifi() && Store.askOnData(ctx);
        File f = new File(ctx.getCacheDir(), "aggiornamento.apk");
        long have = partialOf(f, r);
        Ask a = new Ask(r, cosa, have > 0, have);
        Store.event(ctx, "aggiornamento.rete: " + net.nome() + " (" + net.come + ") · " + cosa + " " + r.version + " · "
                + mbLog(a.mb()) + " · chiesto: " + (ask ? "sì" : "no"));
        if (ask) {
            askNow(a);
            return;
        }
        dataOk = !net.wifi();   // domanda spenta: i dati sono ammessi
        run(a, net.nome(), false);
    }

    private void askNow(Ask a) {
        question = a;
        waiting = a;
        Rete.scheduleWifiJob(ctx);
        status(a.paused ? L.s(R.string.u_paused) : L.f(R.string.u_wait_data, mbText(a.mb())), a.r, false);
        showAsk();
    }

    private void showAsk() {
        main.post(() -> {
            Runnable l = askListener;
            if (l != null) l.run();
        });
    }

    /** "Scarica": ok a usare la connessione dati per questo scaricamento. */
    void accept() {
        Ask a = question;
        if (a == null) return;
        question = null;
        waiting = null;
        Rete.cancelWifiJob(ctx);
        Store.event(ctx, "aggiornamento.rete: dati · " + a.cosa + " " + a.r.version + " · " + mbLog(a.mb()) + " · chiesto · accettato");
        dataOk = true;
        run(a, "dati", true);
    }

    /** "Più tardi": non si scarica niente. Una pausa a metà o un obbligatorio ripartono da soli col Wi-Fi. */
    void later() {
        Ask a = question;
        if (a == null) return;
        question = null;
        boolean keep = a.paused || a.cosa.endsWith("obbligatorio");
        if (!keep) {
            waiting = null;
            Rete.cancelWifiJob(ctx);
        }
        Store.event(ctx, "aggiornamento.rete: dati · " + a.cosa + " " + a.r.version + " · " + mbLog(a.mb()) + " · chiesto · rifiutato"
                + (keep ? " (riparte da solo col Wi-Fi)" : ""));
        status(keep ? L.f(R.string.u_wait_data, mbText(a.mb())) : L.f(R.string.u_available, a.r.version), a.r, false);
    }

    /** È tornato il Wi-Fi (richiamata della rete o lavoro pianificato): si riprende il lavoro in attesa. */
    void onWifi(String from) {
        bg.post(() -> {
            Ask a = waiting;
            if (a == null || busy) return;
            if (!Sblocco.ce(ctx, "aggiornamento")) return;   // 2.0.4
            if (!Rete.now(ctx).wifi()) return;
            if (Officina.attiva(ctx)) return;   // 2.0.3: si riprende alla fine dell'officina
            if (!a.cosa.endsWith("obbligatorio") && SaltaRegole.saltata(salto(ctx), a.r.version)) {   // 2.0.3
                waiting = null;
                question = null;
                Rete.cancelWifiJob(ctx);
                Store.event(ctx, "aggiornamenti: " + a.r.version + " saltata in MG4 Store: scaricamento in attesa annullato");
                return;
            }
            waiting = null;
            question = null;
            Rete.cancelWifiJob(ctx);
            File f = new File(ctx.getCacheDir(), "aggiornamento.apk");
            long have = partialOf(f, a.r);
            Store.event(ctx, "aggiornamento.rete: wifi tornato (" + from + ") · " + a.cosa + " " + a.r.version
                    + (have > 0 ? " · riprendo da " + mbLog(have / 1048576.0) : " · scarico"));
            dataOk = false;
            run(new Ask(a.r, a.cosa, have > 0, have), "wifi", false);
        });
    }

    /** Byte già scaricati di questa versione (file a metà rimasto da una pausa), 0 se non ce ne sono. */
    private long partialOf(File f, Release r) {
        if (!f.exists() || r.size <= 0 || !r.version.equals(partialVersion)) return 0;
        long l = f.length();
        return l > 0 && l < r.size ? l : 0;
    }

    private volatile String partialVersion = "";

    /** Errore che ferma lo scaricamento per la regola della rete (il file a metà resta). */
    private static final class Paused extends Exception {
        private static final long serialVersionUID = 1L;
        final long done;

        Paused(long done) {
            super("pausa");
            this.done = done;
        }
    }

    private void run(Ask a, String rete, boolean withOk) {
        Release r = a.r;
        if (!Sblocco.ce(ctx, "aggiornamento")) return;   // 2.0.4
        busy = true;
        status(L.s(R.string.u_downloading), r, true);
        Rete.downloadStarted(rete, !"wifi".equals(rete) && Store.askOnData(ctx), withOk);
        bg.post(() -> {
            File f = new File(ctx.getCacheDir(), "aggiornamento.apk");
            try {
                partialVersion = r.version;
                try {
                    download((testBase != null ? testBase : RAW) + r.apk, "application/octet-stream", f, r);
                    if (!good(f, r)) throw new Exception("file diverso");
                } catch (Paused p) {
                    throw p;
                } catch (Exception first) {
                    if (pauseNeeded()) throw new Paused(f.exists() ? f.length() : 0);
                    Store.event(ctx, "aggiornamenti: download diretto non riuscito (" + first.getMessage() + "), provo l'API");
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                    download(API + r.apk, "application/vnd.github.raw", f, r);
                }
                if (!good(f, r)) throw new Exception(L.s(R.string.u_bad_file));
                shaCheck = Verifiche.OK + " " + a.cosa + " " + r.version + ": sha256 controllato, uguale a latest.json";
                PackageInfo pi = ctx.getPackageManager().getPackageArchiveInfo(f.getPath(), 0);
                if (pi == null || !ctx.getPackageName().equals(pi.packageName)) throw new Exception(L.s(R.string.u_not_app));
                if (!sameSignature(f)) throw new Exception(L.s(R.string.u_bad_sign));   // 1.4.2
                dataOk = false;
                status(L.f(R.string.u_installing, pi.versionName), r, true);
                Store.event(ctx, "aggiornamenti: installo " + pi.versionName);
                installApk(f);
            } catch (Paused p) {
                // 1.5.0: la rete è passata dal Wi-Fi ai dati a metà: pausa, file tenuto, domanda
                busy = false;
                dataOk = false;
                Ask q = new Ask(r, a.cosa, true, p.done);
                Store.event(ctx, "aggiornamento.rete: da wifi a dati a metà (" + mbLog(p.done / 1048576.0) + " su "
                        + mbLog(r.size / 1048576.0) + ") · " + a.cosa + " " + r.version + " · pausa · chiesto");
                askNow(q);
            } catch (Exception e) {
                dataOk = false;
                status(L.f(R.string.u_failed, msg(e)), r, false);
                if (!Store.netOncePerDay(ctx, e, "aggiornamenti.scarico", "aggiornamenti: non riuscito"))   // 1.5.1
                    Store.event(ctx, "aggiornamenti: non riuscito " + e);
                partialVersion = "";
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        });
    }

    /** Lo scaricamento va fermato: niente Wi-Fi, domanda accesa e nessun ok per i dati. */
    private boolean pauseNeeded() {
        return !dataOk && Store.askOnData(ctx) && !Rete.now(ctx).wifi();
    }

    /** 1.5.3: esito del controllo sha256 (verifica.aggiornamento). */
    static volatile String shaCheck = Verifiche.OK + " sha256 obbligatorio (nessun aggiornamento provato in questo avvio)";

    private static boolean good(File f, Release r) {
        if (f.length() < 1024) return false;
        if (r.size > 0 && f.length() != r.size) return false;
        return !r.sha256.isEmpty() && r.sha256.equalsIgnoreCase(sha256(f));   // 1.5.3: sha256 obbligatorio
    }

    static String sha256(File f) {
        try (InputStream in = new FileInputStream(f)) {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte x : md.digest()) sb.append(String.format(java.util.Locale.ROOT, "%02x", x));
            return sb.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    private static String msg(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private Release latest() throws Exception {
        String json;
        try {
            json = text(API + "releases/latest.json", "application/vnd.github.raw");
        } catch (Exception e) {
            json = text(RAW + "releases/latest.json", "application/json");
        }
        JSONObject o = new JSONObject(json).optJSONObject(KEY);
        if (o == null) return new Release();
        return parse(ctx, o);
    }

    /** Voce "MG4Clima" di latest.json (anche da Remote). Campi in più sono ignorati dalle versioni vecchie. */
    static Release parse(Context ctx, JSONObject o) {
        Release r = new Release();
        r.version = o.optString("version", "");
        r.notes = o.optString("notes", "");
        r.apk = o.optString("apk", "");
        r.sha256 = o.optString("sha256", "");
        r.minima = o.optString("minima", "");
        r.size = o.optLong("size", 0);
        r.newer = !r.apk.isEmpty() && compare(r.version, BuildInfo.version(ctx)) > 0;
        r.salto = salto(ctx);
        r.saltata = SaltaRegole.saltata(r.salto, r.version);
        return r;
    }

    /** 2.0.3: versione saltata dall'utente in MG4 Store ("" se nessuna). Settings.Global: si legge sempre. */
    static String salto(Context ctx) {
        try {
            String v = android.provider.Settings.Global.getString(ctx.getContentResolver(), SaltaRegole.PREFISSO + ctx.getPackageName());
            return v == null ? "" : v.trim();
        } catch (Throwable e) {
            return "";
        }
    }

    /** 2.0.3: la versione è saltata adesso (chiave riletta) e non è obbligatoria (minima più nuova dell'installata). */
    static boolean saltataOra(Context ctx, Release r) {
        if (r == null) return false;
        boolean obbl = !r.minima.isEmpty() && compare(BuildInfo.version(ctx), r.minima) < 0;
        return !SaltaRegole.proporre(r.newer, SaltaRegole.saltata(salto(ctx), r.version), obbl) && r.newer;
    }

    /** 2.0.3: riga verifica.salta (chiave, ultima versione, esito). */
    static String verificaSalta(Context ctx) {
        String k = salto(ctx);
        Release r = Remote.latest();
        if (r == null) return Verifiche.NA + " mg4_salta=" + (k.isEmpty() ? "vuota" : k) + " · ultima versione non ancora letta";
        boolean salt = SaltaRegole.saltata(k, r.version);
        boolean obbl = !r.minima.isEmpty() && compare(BuildInfo.version(ctx), r.minima) < 0;
        Updater u = instance;
        Ask w = u == null ? null : u.waiting, q = u == null ? null : u.question;
        if (salt && !obbl && ((w != null && w.r.version.equals(r.version)) || (q != null && q.r.version.equals(r.version))))
            return Verifiche.KO + " mg4_salta=" + k + " · " + r.version + " saltata ma ancora in attesa di scaricamento";
        return Verifiche.OK + " mg4_salta=" + (k.isEmpty() ? "vuota" : k) + " · ultima " + r.version
                + (r.newer ? (salt ? (obbl ? " · saltata ma obbligatoria: si installa" : " · saltata: non proposta") : " · proposta")
                : " · già installata");
    }

    /** 1.4.2: il file scaricato è firmato con la stessa chiave dell'app installata. */
    @SuppressWarnings("deprecation")
    private boolean sameSignature(File f) {
        try {
            android.content.pm.PackageManager pm = ctx.getPackageManager();
            PackageInfo a = pm.getPackageArchiveInfo(f.getPath(), android.content.pm.PackageManager.GET_SIGNATURES);
            PackageInfo b = pm.getPackageInfo(ctx.getPackageName(), android.content.pm.PackageManager.GET_SIGNATURES);
            if (a == null || b == null || a.signatures == null || b.signatures == null || a.signatures.length == 0) return false;
            return java.util.Arrays.equals(a.signatures, b.signatures);
        } catch (Throwable t) {
            return false;
        }
    }

    private static HttpURLConnection open(String url, String accept) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("Accept", accept);
        c.setRequestProperty("User-Agent", "MG4Clima");
        return c;
    }

    private static String text(String url, String accept) throws Exception {
        HttpURLConnection c = open(url, accept);
        int code = c.getResponseCode();
        if (code != 200) {
            c.disconnect();
            throw new Exception("HTTP " + code);
        }
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            return bo.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    /** 1.5.0: riprende da dove era (Range) se c'è un file a metà di questa versione; si ferma se la rete passa ai dati. */
    private void download(String url, String accept, File out, Release r) throws Exception {
        long from = partialOf(out, r);
        if (from == 0 && out.exists()) //noinspection ResultOfMethodCallIgnored
            out.delete();
        HttpURLConnection c = open(url, accept);
        if (from > 0) c.setRequestProperty("Range", "bytes=" + from + "-");
        int code = c.getResponseCode();
        if (code == 200 && from > 0) {
            Store.event(ctx, "aggiornamento.rete: il server non riprende da metà, riparto da zero");
            from = 0;
        } else if (code != 200 && code != 206) {
            c.disconnect();
            throw new Exception(code == 404 ? L.s(R.string.u_apk_missing) : "HTTP " + code);
        }
        long total = r.size > 0 ? r.size : from + c.getContentLengthLong();
        long done = from;
        try (InputStream in = c.getInputStream(); OutputStream os = new FileOutputStream(out, from > 0)) {
            byte[] buf = new byte[65536];
            int last = -1, n, chunks = 0;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
                done += n;
                if (++chunks % 2 == 0 && pauseNeeded()) {   // ogni 128 kB si guarda la rete
                    os.flush();
                    throw new Paused(done);
                }
                if (total > 0) {
                    int pct = (int) Math.min(100, done * 100 / total);
                    if (pct / 10 != last / 10) {
                        last = pct;
                        status(L.f(R.string.u_download_pct, pct), r, true);
                    }
                }
            }
        } catch (java.io.IOException io) {
            if (pauseNeeded()) throw new Paused(out.length());   // la connessione è caduta passando ai dati
            throw io;
        } finally {
            c.disconnect();
        }
    }

    private void installApk(File f) throws Exception {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        p.setAppPackageName(ctx.getPackageName());
        p.setSize(f.length());
        // memoria interna: il firmware MG blocca le app sull'archivio "automatico" (come adb install -r -f)
        p.setInstallLocation(PackageInfo.INSTALL_LOCATION_INTERNAL_ONLY);
        try {
            java.lang.reflect.Field fl = PackageInstaller.SessionParams.class.getField("installFlags");
            fl.setInt(p, fl.getInt(p) | 0x2 | 0x10);
        } catch (Throwable ignored) {
        }
        int id = pi.createSession(p);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(f); OutputStream os = s.openWrite("base.apk", 0, f.length())) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                s.fsync(os);
            }
            ctx.registerReceiver(new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
                    if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                        Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                        if (confirm != null) ctx.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        return;
                    }
                    try {
                        ctx.unregisterReceiver(this);
                    } catch (Throwable ignored) {
                    }
                    String m = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                    if (st == PackageInstaller.STATUS_SUCCESS) status(L.s(R.string.u_updated), null, false);
                    else status(L.f(R.string.u_install_failed, m == null ? "status " + st : m), null, false);
                    Store.event(ctx, "aggiornamenti: installazione " + (st == PackageInstaller.STATUS_SUCCESS ? "ok" : "stato " + st + " " + m));
                }
            }, new IntentFilter(ACTION_RESULT));
            PendingIntent cb = PendingIntent.getBroadcast(ctx, id, new Intent(ACTION_RESULT).setPackage(ctx.getPackageName()),
                    PendingIntent.FLAG_UPDATE_CURRENT);
            s.commit(cb.getIntentSender());
        } catch (Exception e) {
            try {
                pi.abandonSession(id);
            } catch (Exception ignored) {
            }
            throw e;
        }
    }

    /** Confronta versioni tipo "1.0.0" e "0.4.3-beta" numero per numero. */
    static int compare(String a, String b) {
        int[] x = nums(a), y = nums(b);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? x[i] : 0, q = i < y.length ? y[i] : 0;
            if (p != q) return p < q ? -1 : 1;
        }
        return 0;
    }

    private static int[] nums(String v) {
        String core = v == null ? "" : v.split("-")[0];
        String[] parts = core.replaceAll("[^0-9.]", "").split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                out[i] = 0;
            }
        }
        return out;
    }
}
