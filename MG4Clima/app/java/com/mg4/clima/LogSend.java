// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.os.SystemClock;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Invio della diagnostica nel repository privato dei log, attraverso il ponte (1.4.7):
 *   PUT &lt;ponte&gt;/repos/ernestomicco2026-cell/mg4-launcher-logs/contents/CLIMA-&lt;modello&gt;/&lt;id&gt;/&lt;aaaa-mm-gg&gt;/&lt;hh-mm-ss&gt;-&lt;motivo&gt;.txt
 * Il ponte imita l'API di GitHub e accetta solo PUT di file .txt con questi percorsi.
 * Indirizzo del ponte e chiave NON sono nel codice: build.sh genera LogConfig da tools/log-relay.txt e
 * tools/log-token.txt (esclusi da git). La chiave serve solo a consegnare log, mai ad altro.
 * Senza rete resta in coda (al massimo 20) e parte con l'invio successivo. La coda delle versioni vecchie
 * (stessa cartella, stessi nomi) viene inviata anche lei attraverso il ponte.
 */
public final class LogSend {
    private static final String REPO = "ernestomicco2026-cell/mg4-launcher-logs";
    private static final int MAX_QUEUE = 20;
    /** Il ponte accetta circa 1 MB: si resta sotto con margine. */
    static final int MAX_BYTES = 900 * 1024;
    /** Dopo un 401 (chiave rifiutata) niente nuovi tentativi per un'ora. */
    private static final long KEY_PAUSE_MS = 60 * 60_000L;
    private static final Pattern PATH = Pattern.compile(
            "CLIMA-(SWI68|SWI69|SWI132|SWI133|DBI68)/[0-9a-f]{6,16}/[0-9]{4}-[0-9]{2}-[0-9]{2}/[A-Za-z0-9._-]{1,76}\\.txt");

    private static final Object LOCK = new Object();
    private static volatile long keyRefusedAt;

    private LogSend() {
    }

    public static boolean configured() {
        return LogConfig.token().length() > 10 && LogConfig.relay().startsWith("https://");
    }

    /** Esito di un PUT. */
    static final int SENT = 0, RETRY = 1, BAD_KEY = 2, DROP = 3;

    /** Come trattare la risposta del ponte. */
    static int outcome(int http) {
        if (http == 201 || http == 200 || http == 422) return SENT;   // 422 = già presente
        if (http == 401) return BAD_KEY;
        if (http == 413 || http == 400) return DROP;                  // troppo grande / percorso rifiutato: inutile riprovare
        return RETRY;
    }

    /** Motivo nel nome del file: solo lettere, cifre, punto, trattino e trattino basso. */
    static String cleanName(String s) {
        String r = s == null ? "" : s.replaceAll("[^A-Za-z0-9._-]", "-");
        if (r.isEmpty()) r = "log";
        return r.length() > 40 ? r.substring(0, 40) : r;
    }

    /** Cifre non latine (es. ٢٠٢٦ scritto dalle versioni vecchie con il sistema in arabo) → 0-9. */
    static String asciiDigits(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch > 127 && Character.isDigit(ch)) sb.append((char) ('0' + Character.digit(ch, 10)));
            else sb.append(ch);
        }
        return sb.toString();
    }

    static boolean validPath(String p) {
        return p != null && PATH.matcher(p).matches();
    }

    /** Percorso di un file in coda (anche delle versioni vecchie), sistemato; null se non si può sistemare. */
    static String fixQueued(String p) {
        String s = asciiDigits(p);
        int slash = s.lastIndexOf('/');
        if (slash < 0 || !s.endsWith(".txt")) return null;
        String name = s.substring(slash + 1, s.length() - 4).replaceAll("[^A-Za-z0-9._-]", "-");
        if (name.length() > 76) name = name.substring(0, 76);
        String r = s.substring(0, slash + 1) + name + ".txt";
        return validPath(r) ? r : null;
    }

    /** Taglia un testo troppo grande tenendo la parte finale (la più recente). */
    static byte[] fit(byte[] data) {
        if (data.length <= MAX_BYTES) return data;
        byte[] head = "[log tagliato: tenuta la parte finale]\n".getBytes();
        byte[] r = new byte[MAX_BYTES];
        System.arraycopy(head, 0, r, 0, head.length);
        System.arraycopy(data, data.length - (MAX_BYTES - head.length), r, head.length, MAX_BYTES - head.length);
        return r;
    }

    /** Invia la diagnostica attuale (in un thread a parte). done riceve "ok" o l'errore; può essere null. */
    public static void send(Context c, String why, java.util.function.Consumer<String> done) {
        Context ctx = c.getApplicationContext();
        String text = Store.text(ctx);
        Store.markSent();
        Store.clearPending(ctx);   // 1.4.10: le righe in attesa sono nel testo (se l'invio fallisce restano in coda)
        new Thread(() -> {
            String r;
            try {
                r = sendNow(ctx, why, text);
            } catch (Throwable e) {
                r = "non inviato (" + e.getClass().getSimpleName() + ")";
            }
            android.util.Log.i("MG4Clima", "log: " + r);
            if (done != null) done.accept(r);
        }, "mg4-clima-log").start();
    }

    private static String sendNow(Context ctx, String why, String text) throws Exception {
        Date now = new Date();
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now);
        String time = new SimpleDateFormat("HH-mm-ss", Locale.US).format(now);
        String path = "CLIMA-" + Model.get(ctx) + "/" + Store.installId(ctx) + "/" + day + "/" + time + "-" + cleanName(why) + ".txt";
        byte[] data = fit(text.getBytes("UTF-8"));
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (!validPath(path)) {
            Store.event(ctx, "log.invio: via ponte · " + name + " · percorso non valido, non inviato");
            return "percorso non valido";
        }
        synchronized (LOCK) {
            if (!configured()) {   // 1.4.7: APK senza chiave o senza ponte: il log resta in coda per la versione dopo
                enqueue(ctx, path, data);
                return "invio log non configurato in questa versione (log in coda)";
            }
            if (keyPaused()) {
                enqueue(ctx, path, data);
                Store.event(ctx, "log.invio: via ponte · " + name + " · in coda (chiave rifiutata da poco)");
                return "chiave rifiutata dal ponte, riprovo più tardi";
            }
            int http;
            try {
                http = put(path, data);
            } catch (Exception e) {
                netFailAt = SystemClock.elapsedRealtime();   // 1.5.4: per verifica.log (niente ✗ senza rete)
                enqueue(ctx, path, data);
                // 1.4.10: senza rete una riga al giorno, non una per log; 1.5.1: anche SSL, Connect e Timeout, per tipo
                if (!Store.netOncePerDay(ctx, e, "log.invio", "log.invio: via ponte · " + name + " · resta in coda"))
                    Store.event(ctx, "log.invio: via ponte · " + name + " · errore " + e.getClass().getSimpleName() + ", resta in coda");
                return "non inviato (rete), riprovo al prossimo invio";
            }
            netFailAt = -1;   // 1.5.4: il ponte ha risposto, la rete c'è
            int o = outcome(http);
            if (o == SENT) {
                Store.event(ctx, "log.invio: via ponte · " + name + " · " + http + (http == 422 ? " già presente" : " inviato"));
                String q = flush(ctx);
                if (q != null) Store.event(ctx, "log.invio: via ponte · coda: " + q);
                return "ok";
            }
            if (o == BAD_KEY) {
                keyRefusedAt = SystemClock.elapsedRealtime();
                enqueue(ctx, path, data);
                Store.event(ctx, "log.invio: via ponte · " + name + " · 401 chiave rifiutata, resta in coda, niente tentativi per 1 ora");
                return "chiave rifiutata dal ponte (401)";
            }
            if (o == DROP) {
                Store.event(ctx, "log.invio: via ponte · " + name + " · " + http + (http == 413 ? " troppo grande" : " rifiutato") + ", scartato");
                return "rifiutato dal ponte (HTTP " + http + ")";
            }
            enqueue(ctx, path, data);
            Store.event(ctx, "log.invio: via ponte · " + name + " · HTTP " + http + ", resta in coda");
            return "non inviato (HTTP " + http + "), riprovo al prossimo invio";
        }
    }


    /** 1.4.10: log "uscita" solo se c'è un fatto da guardare; altrimenti le righe aspettano il giornaliero. */
    static void onExit(Context c) {
        if (Store.notableUnsent()) {
            String why = Store.notableWhy();
            Store.event(c, "log.regola: uscita inviata (fatto da guardare: " + why + ")");
            send(c, "uscita", null);
            lastRule = "uscita inviata (fatto: " + why + ")";
        } else if (Store.unsent()) {
            lastRule = "uscita non inviata: niente di nuovo, righe tenute per il giornaliero";
            Store.event(c, "log.regola: uscita senza fatti nuovi, righe tenute per il log giornaliero");
        }
    }

    private static volatile String lastRule = "nessuna uscita ancora in questa sessione";

    // ---- 1.5.3: orologio dell'infotainment ----------------------------------------------------------------------
    /** Primo anno considerato giusto. All'accensione l'infotainment parte dal 2018/2019 finché non riceve l'ora. 1.5.4: 2026. */
    static final int MIN_YEAR = 2026;

    /** Solo per le prove sul banco: ora finta (0 = ora vera). */
    static volatile long testNow;

    private static long now() {
        long t = testNow;
        return t > 0 ? t : System.currentTimeMillis();
    }

    /** Orologio valido adesso? */
    static boolean clockOk() {
        return clockOk(now());
    }

    /** Orologio valido all'istante {@code ms}? (anno ≥ {@link #MIN_YEAR}) */
    static boolean clockOk(long ms) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(ms);
        return cal.get(java.util.Calendar.YEAR) >= MIN_YEAR;
    }

    /** Una data «aaaa-mm-gg» salvata è buona? Le date di prima del 2025 (es. 2019-01-01) valgono come vuote. */
    static boolean dayOk(String d) {
        if (d == null || d.length() < 10) return false;
        try {
            return Integer.parseInt(d.substring(0, 4)) >= MIN_YEAR;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(now()));
    }

    /** Data sbagliata vista all'avvio ("" = orologio sempre stato valido in questo avvio). */
    private static volatile String badDay = "";
    /** Riga già scritta: "valido dopo N s". */
    private static volatile boolean goodNoted;
    /** Ultimo stato dell'orologio, per verifica.log e log.orologio. */
    static volatile String clockLine = "";

    /** Scrive log.orologio una volta quando non è valido e una volta quando torna giusto. */
    private static void noteClock(Context a, boolean ok, String day) {
        if (!ok) {
            if (badDay.isEmpty()) {
                badDay = day;
                clockLine = "non valido all'avvio (" + day + ") · in attesa dell'ora";
                Store.event(a, "log.orologio = " + clockLine);
            }
        } else if (!badDay.isEmpty() && !goodNoted) {
            goodNoted = true;
            clockLine = "non valido all'avvio (" + badDay + ") · valido dopo " + (SystemClock.elapsedRealtime() / 1000) + " s";
            Store.event(a, "log.orologio = " + clockLine);
        }
    }

    /**
     * 1.4.10: al primo avvio del giorno, un log "giornaliero" con le righe del giorno prima (se ce ne sono).
     * 1.5.3: con l'orologio ancora al 2019 non salva niente e non manda niente; si riprova al cambio dell'ora
     * (ClimaGuard ascolta ACTION_TIME_CHANGED / ACTION_TIMEZONE_CHANGED).
     */
    static void dailyIfNeeded(Context c) {
        Context a = c.getApplicationContext();
        boolean send, first;
        String last;
        synchronized (DAILY_LOCK) {
            String today = today();
            boolean ok = clockOk();
            noteClock(a, ok, today);
            if (!ok) return;
            first = !checkedOk;
            checkedOk = true;
            android.content.SharedPreferences p = prefs(a);
            last = p.getString("giornaliero", "");
            if (!dayOk(last)) last = "";   // 1.5.3: «2019-01-01» salvato dalle versioni prima = vuoto
            if (today.equals(last)) {
                send = false;
            } else {
                p.edit().putString("giornaliero", today).putLong("giornalieroMs", now()).apply();   // 1.5.4: anche l'ora
                send = !last.isEmpty() && Store.hasPending(a);   // vuoto = si parte da oggi
            }
        }
        if (send) {
            Store.event(a, "log.regola: log giornaliero con le righe dal " + last);
            send(a, "giornaliero", null);
        }
        if (first) Store.event(a, "verifica.log = " + ruleCheck(a));   // 1.5.3: una riga per avvio, per MG4 Collaudo
    }

    private static final Object DAILY_LOCK = new Object();
    /** Il giornaliero è stato controllato con l'orologio giusto in questo avvio. */
    private static volatile boolean checkedOk;

    private static android.content.SharedPreferences prefs(Context c) {
        return c.getApplicationContext().createDeviceProtectedStorageContext()
                .getSharedPreferences("mg4clima_log", Context.MODE_PRIVATE);
    }

    /** 1.4.10: controllo automatico della regola dei log (verifica.log). 1.5.3: mai ✗ per l'orologio al 2019. */
    static String ruleCheck(Context c) {
        String tail = " · " + lastRule + (Store.notableUnsent() ? " · fatto da inviare: " + Store.notableWhy() : "");
        if (!clockOk()) return Verifiche.WAIT + " in attesa (orologio non ancora aggiornato, " + today() + ")" + tail;
        String last = prefs(c).getString("giornaliero", "");
        String clock = clockLine.isEmpty() ? "" : " · orologio " + clockLine;
        if (!checkedOk && !badDay.isEmpty())
            return Verifiche.WAIT + " in attesa (orologio appena aggiornato, giornaliero da controllare)" + clock + tail;
        if (!dayOk(last)) return Verifiche.NA + " (giornaliero non ancora controllato)" + clock;   // come prima della 1.5.3
        if (today().equals(last)) return Verifiche.OK + " giornaliero controllato oggi" + clock + tail;
        // 1.5.4: ✗ solo se l'ultimo giornaliero ha più di 26 ore E c'è rete (orologio già controllato sopra)
        long age = now() - lastDailyMs(prefs(c), last);
        if (age <= 26 * 3600_000L)
            return Verifiche.WAIT + " in attesa (giornaliero del " + last + ", meno di 26 ore fa)" + clock + tail;
        if (!online(c) || netFailRecent())
            return Verifiche.WAIT + " in attesa (senza rete, giornaliero del " + last + ")" + clock + tail;
        return Verifiche.KO + " giornaliero fermo al " + last + clock + tail;
    }

    /** Ora dell'ultimo giornaliero: quella salvata (1.5.4) o, per le date salvate prima, la mezzanotte di quel giorno. */
    private static long lastDailyMs(android.content.SharedPreferences p, String last) {
        long ms = p.getLong("giornalieroMs", 0);
        if (ms > 0 && clockOk(ms)) return ms;
        try {
            Date day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(last);
            return day == null ? now() : day.getTime();
        } catch (java.text.ParseException e) {
            return now();
        }
    }

    /** 1.5.4: c'è una rete attiva con internet? */
    private static boolean online(Context c) {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            android.net.Network n = cm == null ? null : cm.getActiveNetwork();
            android.net.NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            return nc != null && nc.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 1.5.4: quando un invio è fallito per la rete (es. UnknownHostException), -1 = nessuno o già riuscito dopo. */
    static volatile long netFailAt = -1;

    /** Invio fallito per la rete negli ultimi 10 minuti. */
    private static boolean netFailRecent() {
        long t = netFailAt;
        return t >= 0 && SystemClock.elapsedRealtime() - t < 10 * 60_000L;
    }

    private static boolean keyPaused() {
        long at = keyRefusedAt;
        return at > 0 && SystemClock.elapsedRealtime() - at < KEY_PAUSE_MS;
    }

    private static File queueDir(Context c) {
        File d = new File(c.createDeviceProtectedStorageContext().getFilesDir(), "log-coda");
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }

    private static void enqueue(Context c, String path, byte[] data) {
        File dir = queueDir(c);
        File[] old = dir.listFiles();
        if (old != null && old.length >= MAX_QUEUE) {
            Arrays.sort(old, (a, b) -> a.getName().compareTo(b.getName()));
            for (int i = 0; i <= old.length - MAX_QUEUE; i++) //noinspection ResultOfMethodCallIgnored
                old[i].delete();
        }
        try (OutputStream o = new FileOutputStream(new File(dir, path.replace('/', '~')))) {
            o.write(data);
        } catch (Exception ignored) {
        }
    }

    /** Invia la coda (chiamato con LOCK preso). Ritorna un riassunto, o null se la coda era vuota. */
    private static String flush(Context c) {
        File[] files = queueDir(c).listFiles();
        if (files == null || files.length == 0) return null;
        Arrays.sort(files, (a, b) -> a.getName().compareTo(b.getName()));
        int sent = 0, dropped = 0;
        String stop = null;
        for (File f : files) {
            String p = fixQueued(f.getName().replace('~', '/'));
            if (p == null) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
                dropped++;
                continue;
            }
            int o;
            try {
                o = outcome(put(p, fit(readAll(new FileInputStream(f)))));
            } catch (Exception e) {
                stop = "rete";
                break;
            }
            if (o == SENT || o == DROP) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
                if (o == SENT) sent++;
                else dropped++;
            } else {
                if (o == BAD_KEY) keyRefusedAt = SystemClock.elapsedRealtime();
                stop = o == BAD_KEY ? "401" : "errore";
                break;
            }
        }
        return sent + " inviati, " + dropped + " scartati" + (stop != null ? ", fermata (" + stop + ")" : "");
    }

    /** PUT al ponte. Ritorna il codice HTTP; eccezione solo se la rete non risponde. */
    private static int put(String path, byte[] data) throws Exception {
        JSONObject body = new JSONObject();
        body.put("message", "log " + path);
        body.put("content", Base64.encodeToString(data, Base64.NO_WRAP));
        HttpURLConnection c = (HttpURLConnection) new URL(LogConfig.relay() + "/repos/" + REPO + "/contents/" + path).openConnection();
        try {
            c.setRequestMethod("PUT");
            c.setInstanceFollowRedirects(false);   // la chiave non deve seguire un rinvio verso altri indirizzi
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setDoOutput(true);
            c.setRequestProperty("Authorization", "Bearer " + LogConfig.token());
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("User-Agent", "MG4Clima");
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream o = c.getOutputStream()) {
                o.write(body.toString().getBytes("UTF-8"));
            }
            return c.getResponseCode();
        } finally {
            c.disconnect();
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream i = in) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = i.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        }
    }
}
