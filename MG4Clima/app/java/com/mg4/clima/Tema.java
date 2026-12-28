// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Tema giorno/notte uguale a quello del launcher. Fonti, in ordine:
 * <ol>
 *   <li>2.0.2: con MG4 Launcher installato (qualsiasi versione) il tema è SEMPRE quello che il launcher ha scritto nel
 *       sistema, anche se in Clima era scelto Chiaro o Scuro (la scelta torna valida se il launcher non c'è più):
 *       SWI69/SWI132 SKIN_THEME_CONFIG (se c'è, altrimenti UiModeManager), SWI68/SWI133 UiModeManager. Si legge ogni
 *       2 s e alla notifica del sistema, anche con la schermata chiusa o in secondo piano (servizio sempre attivo).
 *       Fino alla 2.0.1 serviva una versione minima del launcher: dove non la riconosceva, Clima usava l'orario
 *       (alba/tramonto) e andava per conto suo (nei log «SKIN_THEME_CONFIG non affidabile»);</li>
 *   <li>1.4.4: il tema scritto nel sistema dal launcher MG4 (come faceva il launcher SAIC):
 *       SWI68/SWI133 {@code UiModeManager.getNightMode()} (non Configuration.uiMode, che sulla SWI133 resta su "notte");
 *       SWI69/SWI132 Settings.System {@code SKIN_THEME_CONFIG} (0 = scuro, 1 = chiaro), con il broadcast
 *       {@code com.saicmotor.changeSkin}. Vale se è affidabile (ha detto "notte" o è cambiato nelle ultime 72 ore) e non è
 *       bloccato (fermo da 12 ore di accensione e contrario al sole, o "notte" alla prima accensione col sole sopra +10°).
 *       Quando cambia si applica subito;</li>
 *   <li>alba e tramonto calcolati senza internet dall'ultima posizione nota (se manca, fuso orario e Italia), con 60 s
 *       di conferma (regola del launcher 1.0.3, senza i fari).</li>
 * </ol>
 */
final class Tema {
    static final String SKIN_KEY = "SKIN_THEME_CONFIG", SKIN_ACTION = "com.saicmotor.changeSkin";
    private static final long CONFIRM_MS = 60_000, TICK_MS = 20_000;
    /** 2.0.2: controllo veloce del tema del launcher e tolleranza della verifica. */
    static final long LAUNCHER_TICK_MS = 2_000, DIVERSO_MAX_MS = 5_000;
    private static final long RELIABLE_WINDOW_MS = 72L * 60 * 60 * 1000, UI_STUCK_ON_MS = 12L * 60 * 60 * 1000;
    private static final double ITALY_LAT = 42.5, ITALY_LON = 12.5;
    private static final String K_SYS_NIGHT_AT = "temaNotteSistemaAlle", K_LAT = "temaUltimaLat", K_LON = "temaUltimaLon",
            K_UI_LAST = "temaUiUltimo", K_UI_CHANGED_AT = "temaUiCambiatoAlle", K_UI_ON_MS = "temaUiAccesoMs",
            K_UI_STUCK = "temaUiBloccato", K_UI_STUCK_WHY = "temaUiBloccatoPerche";

    private static Boolean applied, pending;
    private static long pendingSince;
    private static String source = "—", detail = "", lastChange = "—";
    private static int lastUiNight = -1;
    private static long onTickAt, onPending, onSavedAt;
    private static Handler work;
    private static final Handler main = new Handler(Looper.getMainLooper());
    /** Schermata aperta da ridisegnare quando il tema cambia (thread principale). */
    static volatile Runnable listener;
    /** 1.4.6: pannello sovrapposto (Android Auto/CarPlay) da ridisegnare quando il tema cambia. */
    static volatile Runnable panelListener;

    private Tema() {
    }

    /**
     * 2.0.2: le righe di log del tema si scrivono su un thread a parte, fuori dal lock di Tema: Store.event prende il lock
     * di Store, e Store.text (che lo tiene) chiama Tema.stateText. Con le due cose sullo stesso thread si poteva bloccare
     * tutto (anche il thread principale, che legge isDay). L'ordine delle righe resta quello di scrittura.
     */
    private static volatile Handler logTh;

    private static void ev(Context c, String riga) {
        final Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        Handler h = logTh;
        if (h == null) {
            synchronized (Tema.class) {
                if (logTh == null) {
                    HandlerThread t = new HandlerThread("mg4-clima-tema-log");
                    t.start();
                    logTh = new Handler(t.getLooper());
                }
                h = logTh;
            }
        }
        h.post(() -> Store.event(app, riga));
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("mg4clima_tema2", Context.MODE_PRIVATE);
    }

    /** Tema da usare adesso (true = giorno). Alla prima chiamata si calcola subito. */
    static synchronized boolean isDay(Context c) {
        if (applied == null) evaluate(c.getApplicationContext(), true);
        return applied == null || applied;
    }

    /** Dal servizio (sempre attivo): controllo ogni 20 s e ascolto della chiave del launcher. */
    static synchronized void start(Context c) {
        final Context ctx = c.getApplicationContext();
        if (work != null) return;
        HandlerThread t = new HandlerThread("mg4-clima-tema");
        t.start();
        work = new Handler(t.getLooper());
        work.post(new Runnable() {
            @Override
            public void run() {
                evaluate(ctx, false);
                work.postDelayed(this, TICK_MS);
            }
        });
        work.postDelayed(new Runnable() {   // 2.0.2: tema del launcher ogni 2 s
            @Override
            public void run() {
                controlloVeloce(ctx);
                work.postDelayed(this, LAUNCHER_TICK_MS);
            }
        }, LAUNCHER_TICK_MS);
        try {   // 2.0.3: chiave comune mg4_tema scritta dai launcher 2.0.3 / 1.0.3: cambio subito, senza aspettare i 2 s
            ctx.getContentResolver().registerContentObserver(Settings.Global.getUriFor(TemaRegole.CHIAVE), false,
                    new ContentObserver(work) {
                        @Override
                        public void onChange(boolean self) {
                            chiaveCambiataMs = SystemClock.elapsedRealtime();
                            evaluate(ctx, true);
                        }
                    });
            osservatoreChiave = true;
        } catch (Throwable e) {
            ev(ctx, "tema: ascolto di mg4_tema non riuscito (" + e.getClass().getSimpleName() + ")");
        }
        try {   // SWI69/SWI132: il launcher scrive SKIN_THEME_CONFIG e manda com.saicmotor.changeSkin
            ctx.getContentResolver().registerContentObserver(Settings.System.getUriFor(SKIN_KEY), false,
                    new ContentObserver(work) {
                        @Override
                        public void onChange(boolean self) {
                            evaluate(ctx, false);
                        }
                    });
            ctx.registerReceiver(new android.content.BroadcastReceiver() {
                @Override
                public void onReceive(Context x, android.content.Intent i) {
                    work.post(() -> evaluate(ctx, false));
                }
            }, new android.content.IntentFilter(SKIN_ACTION), null, work);
        } catch (Throwable ignored) {
        }
        new Thread(() -> ensureLocationPermission(ctx), "mg4-clima-posizione").start();
    }

    /** Il sistema ha cambiato uiMode: si rivaluta subito e dopo il tempo di conferma. */
    static void onConfigurationChanged(Context c) {
        final Context ctx = c.getApplicationContext();
        Handler w = work;
        if (w == null) {
            evaluate(ctx, false);
            return;
        }
        w.post(() -> evaluate(ctx, false));
        w.postDelayed(() -> evaluate(ctx, false), CONFIRM_MS + 1000);
    }

    // ---- 1.5.1: prima dello sblocco le preferenze normali non si leggono (IllegalStateException) -----------------
    /** Tema applicato prima dello sblocco (dal salvato): alla prima lettura dopo lo sblocco si applica subito. */
    private static boolean lockedTheme;
    /** Per verifica.tema: errori dopo lo sblocco, ora della rilettura dopo lo sblocco. */
    private static int errorsUnlocked;
    private static String lockedTxt = "", rereadAt = "", lastError = "";

    /** 2.0.2: dopo lo sblocco non si torna indietro: si ricorda e non si chiede più al sistema ogni 2 s. */
    private static volatile boolean sbloccato;

    private static boolean unlocked(Context c) {
        if (sbloccato) return true;
        try {
            android.os.UserManager um = (android.os.UserManager) c.getSystemService(Context.USER_SERVICE);
            boolean u = um == null || um.isUserUnlocked();
            if (u) sbloccato = true;
            return u;
        } catch (Throwable e) {
            return true;   // ripiego: come nella 1.5.0
        }
    }

    /**
     * 1.5.1: tema salvato in memoria protetta del dispositivo (Store, leggibile anche prima dello sblocco); se non c'è,
     * quello di sistema (UiModeManager / SKIN_THEME_CONFIG, leggibili prima dello sblocco); se manca anche quello, giorno.
     */
    private static boolean savedOrSystem(Context c, String why) {
        int saved = Store.savedTheme(c);
        if (saved >= 0) {
            source = "tema salvato (" + why + ")";
            return saved == 1;
        }
        int ui = systemNight(c);
        if (ui >= 0) {
            source = "sistema " + sysName + " (" + why + ", nessun tema salvato)";
            return ui == 0;
        }
        source = "giorno di riserva (" + why + ", nessun tema salvato)";
        return true;
    }

    /** Valuta le fonti; il tema del launcher si applica subito, gli altri dopo 60 s di conferma (o subito all'avvio). */
    static synchronized void evaluate(Context c, boolean immediate) {
        boolean target;
        boolean fromLauncher;
        int chiave = chiaveNight(c);   // 2.0.3: Settings.Global si legge anche prima dello sblocco
        fonte = TemaRegole.fonte(chiaveTesto, launcherPresente(c) ? launcherVersione : null,
                launcherVersione.isEmpty() ? -1 : Updater.compare(launcherVersione, versioneChiave(c)));
        boolean conLauncher = fonte == TemaRegole.LAUNCHER_SISTEMA;   // solo launcher vecchi (2.0.2)
        if (chiave >= 0) {   // 2.0.3: decide il launcher con la chiave comune, prima e dopo lo sblocco
            target = chiave == 0;
            source = "launcher (mg4_tema = " + (target ? "giorno" : "notte") + ")";
            detail = "seguito sempre";
            if (lockedTheme && unlocked(c)) lockedTheme = false;
            if (applied == null || applied != target) applyNow(c, target, unlocked(c) ? "dalla chiave" : "dalla chiave, prima dello sblocco");
            return;
        }
        if ((conLauncher || Store.themeMode(c) == Store.THEME_AUTO) && !unlocked(c)) {
            // 1.5.1: prima dello sblocco si usa il tema salvato; dopo lo sblocco si rilegge (controllo ogni 20 s)
            int lnPrima = conLauncher ? launcherNight(c) : -1;   // 2.0.2: il tema del launcher si legge anche prima dello sblocco
            boolean day;
            if (lnPrima >= 0) {
                day = lnPrima == 0;
                source = "launcher MG4 " + launcherVersione + " (" + sysName + ", prima dello sblocco)";
            } else day = savedOrSystem(c, "prima dello sblocco");
            lockedTxt = (day ? "giorno" : "notte") + " da " + source;
            lockedTheme = true;
            if (applied == null || applied != day) applyNow(c, day, "prima dello sblocco");
            return;
        }
        if (lockedTheme) {
            immediate = true;   // prima lettura vera dopo lo sblocco: niente attesa di 60 s
            rereadAt = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date());
        }
        try {
            int mode = Store.themeMode(c);
            int ln = conLauncher ? launcherNight(c) : -1;
            if (ln >= 0) {   // 2.0.2: il launcher decide, Clima segue
                target = ln == 0;
                source = "launcher MG4 " + launcherVersione + " (" + sysName + " " + (target ? "giorno" : "notte") + ")";
                detail = "seguito sempre";
                fromLauncher = true;
                if (notaLauncher(ln)) appenaCambiato = true;
            } else if (mode != Store.THEME_AUTO) {   // 1.4.6: scelta a mano nelle impostazioni di MG4 Clima
                target = mode == Store.THEME_LIGHT;
                source = "scelta nelle impostazioni (" + (target ? "Chiaro" : "Scuro") + ")";
                detail = "";
                fromLauncher = true;   // si applica subito
            } else {
                target = compute(c);
                fromLauncher = fromSystem;   // tema scritto dal launcher: già deciso da lui, si applica subito
            }
        } catch (Throwable e) {
            // 1.5.1: niente più "fonte errore · applicato —": si usa il tema salvato e si riprova al prossimo controllo
            errorsUnlocked++;
            lastError = e.getClass().getSimpleName();
            boolean fallback = savedOrSystem(c, "errore " + lastError);
            if (applied == null) applyNow(c, fallback, "riserva");
            return;
        }
        if (lockedTheme) {
            lockedTheme = false;
            if (applied == null || applied != target) applyNow(c, target, "riletto dopo lo sblocco");
            else ev(c, "tema = fonte " + source + " · riletto dopo lo sblocco, resta " + (target ? "giorno" : "notte"));
            return;
        }
        if (applied == null) {
            applyNow(c, target, "avvio");
            return;
        }
        if (applied == target) {
            pending = null;
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (fromLauncher || immediate) {
            pending = null;
            applyNow(c, target, fromLauncher ? "dal sistema" : "subito");
        } else if (pending == null || pending != target) {
            pending = target;
            pendingSince = now;
        } else if (now - pendingSince >= CONFIRM_MS) {
            pending = null;
            applyNow(c, target, "confermato dopo 60 s");
        }
    }

    private static void applyNow(Context c, boolean day, String how) {
        boolean changed = applied != null && applied != day;
        applied = day;
        lastChange = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date()) + " (" + how + ")";
        ev(c, "tema = fonte " + source + " · applicato " + (day ? "giorno" : "notte") + " (" + how + ")");
        if (changed) {   // 2.0.2, 2.0.3: una riga sola, solo quando cambia (formato della regola comune)
            String dopo;
            if (fonte == TemaRegole.LAUNCHER_CHIAVE && chiaveCambiataMs >= 0
                    && SystemClock.elapsedRealtime() - chiaveCambiataMs < 5_000)   // solo se il cambio della chiave è recente
                dopo = " · " + (SystemClock.elapsedRealtime() - chiaveCambiataMs) + " ms dopo il cambio della chiave";
            else if (appenaCambiato && fonte == TemaRegole.LAUNCHER_SISTEMA)
                dopo = ritardoMaxMs > 10_000 ? " · visto dopo una pausa (auto ferma o controllo sospeso)"
                        : " · visto entro " + String.format(Locale.US, "%.1f", ritardoMaxMs / 1000.0) + " s dal cambio del launcher";
            else dopo = " · " + how;
            appenaCambiato = false;
            chiaveCambiataMs = -1;
            ev(c, "tema.cambio = " + (day ? "giorno" : "notte") + " · fonte " + TemaRegole.nome(fonte) + dopo + " (" + source + ")");
        }
        if (!how.equals("prima dello sblocco") && !how.equals("riserva")) Store.setSavedTheme(c, day);   // 1.5.1
        if (changed) {
            Runnable l = listener, pl = panelListener;
            if (l != null) main.post(l);
            if (pl != null) main.post(pl);
        }
    }

    // ---- regola del launcher 1.0.3, senza i fari ------------------------------------------------------------------

    private static boolean fromSystem;
    private static String sysName = "—";

    /** 1.4.4: tema scritto nel sistema dal launcher: 1 = notte, 0 = giorno, -1 = non c'è. */
    /** Solo per i test e gli screenshot: tema di sistema simulato (-2 = no). */
    static volatile int testNight = -2;

    static int systemNight(Context c) {
        if (testNight != -2) {
            sysName = "test";
            return testNight;
        }
        if (Model.saic(c)) {   // SWI68 / SWI133
            sysName = "UiModeManager";
            try {
                android.app.UiModeManager um = (android.app.UiModeManager) c.getSystemService(Context.UI_MODE_SERVICE);
                int m = um.getNightMode();
                return m == android.app.UiModeManager.MODE_NIGHT_YES ? 1 : m == android.app.UiModeManager.MODE_NIGHT_NO ? 0 : -1;
            } catch (Throwable e) {
                return -1;
            }
        }
        sysName = SKIN_KEY;   // SWI69 / SWI132
        try {
            int v = Settings.System.getInt(c.getContentResolver(), SKIN_KEY, -1);
            return v == 0 ? 1 : v == 1 ? 0 : -1;
        } catch (Throwable e) {
            return -1;
        }
    }

    /**
     * 1.4.6 (issue #13): versione del launcher MG4 se è uno di quelli che scrivono il tema nel sistema (SWI68 ≥ 1.0.4,
     * SWI69 ≥ 0.4.4, SWI132 ≥ 0.3.3, SWI133 ≥ 0.3.4), altrimenti null.
     */
    static String launcherWriting(Context c) {
        String v;
        try {
            v = c.getPackageManager().getPackageInfo("com.mg4.launcher", 0).versionName;
        } catch (Throwable e) {
            return null;
        }
        if (v == null) return null;
        String m = Model.get(c), min = Model.SWI68.equals(m) ? "1.0.4" : Model.SWI69.equals(m) ? "0.4.4"
                : Model.SWI132.equals(m) ? "0.3.3" : Model.SWI133.equals(m) ? "0.3.4" : null;
        try {
            return min != null && Updater.compare(v, min) >= 0 ? v : null;
        } catch (Throwable e) {
            return null;
        }
    }

    // ---- 2.0.2: tema del launcher -----------------------------------------------------------------------------------

    // ---- 2.0.3: chiave comune mg4_tema -----------------------------------------------------------------------------
    /** Solo per i test: valore simulato di mg4_tema (null = si legge davvero). */
    static volatile String testChiave;
    private static volatile String chiaveTesto = "";
    private static volatile boolean osservatoreChiave;
    private static volatile int fonte = TemaRegole.APP;
    private static long chiaveCambiataMs = -1;

    /** Versione da cui il launcher di QUESTA auto scrive mg4_tema (modello riconosciuto, DBI68 = SWI68). */
    static String versioneChiave(Context c) {
        return TemaRegole.versioneChiave(Model.get(c));
    }

    /** Da quando chiave e tema applicato sono diversi (-1 = uguali), per la tolleranza della verifica. */
    private static long chiaveDiversaDa = -1;

    /** Valore di mg4_tema: 0 giorno, 1 notte, -1 vuota o altro. */
    static int chiaveNight(Context c) {
        String v = testChiave;
        if (v == null) {
            try {
                v = Settings.Global.getString(c.getContentResolver(), TemaRegole.CHIAVE);
            } catch (Throwable e) {
                v = null;
            }
        }
        chiaveTesto = v == null ? "" : v;
        return TemaRegole.daChiave(v);
    }

    /** Il tema lo decide il launcher (chiave comune o launcher vecchio): nelle impostazioni la riga al posto della scelta. */
    static boolean seguoLauncher(Context c) {
        int k = chiaveNight(c);
        if (k >= 0) return true;
        if (!launcherPresente(c)) return false;
        return Updater.compare(launcherVersione, versioneChiave(c)) < 0;
    }

    /** Parte della verifica.tema della 2.0.3: chiave, uiMode, tema in uso, fonte, osservatore. */
    static synchronized String verificaChiave(Context c) {
        int k = chiaveNight(c);
        int ui = -1;
        try {
            int m = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            ui = m == android.content.res.Configuration.UI_MODE_NIGHT_YES ? 1 : m == android.content.res.Configuration.UI_MODE_NIGHT_NO ? 0 : -1;
        } catch (Throwable ignored) {
        }
        String uso = applied == null ? "non ancora valutato" : applied ? "giorno" : "notte";
        String r = "mg4_tema=" + (chiaveTesto.isEmpty() ? "vuota" : chiaveTesto) + " · uiMode " + (ui == 1 ? "notte" : ui == 0 ? "giorno" : "nd")
                + " · in uso " + uso + " · fonte " + TemaRegole.nome(fonte) + " · osservatore " + (osservatoreChiave ? "sì" : "no");
        if (k >= 0 && applied != null && applied != (k == 0)) {   // ✗ solo se diversi da più di 5 s
            long now = SystemClock.elapsedRealtime();
            if (chiaveDiversaDa < 0) chiaveDiversaDa = now;
            if (now - chiaveDiversaDa > DIVERSO_MAX_MS) return Verifiche.KO + " " + r + " (diverso dalla chiave da più di 5 s)";
            return Verifiche.NA + " " + r + " (cambio in corso)";
        }
        chiaveDiversaDa = -1;
        if (!osservatoreChiave) return Verifiche.NA + " " + r;
        return Verifiche.OK + " " + r;
    }

    /** Solo per i test: launcher presente simulato (null = si guarda davvero). */
    static volatile Boolean testLauncher;
    /** Solo per i test: versione del launcher simulato. */
    static volatile String testLauncherVersione;
    private static volatile String launcherVersione = "";
    private static volatile boolean launcherCache;
    private static volatile long launcherLettoAlle = -1;
    /** Ultimo valore del launcher visto (-1 = mai), quando lo si è visto uguale l'ultima volta, quando è cambiato. */
    private static int launcherUltimo = -1;
    private static long launcherUgualeAlle, ritardoMaxMs;
    /** Il cambio del launcher è stato visto adesso (si scrive il ritardo nella riga tema.cambio). */
    private static boolean appenaCambiato;
    /** Da quando il tema del launcher e quello di Clima sono diversi (-1 = uguali). */
    private static long diversoDa = -1;

    /** MG4 Launcher installato (qualsiasi versione); riletto al massimo ogni 60 s. */
    static boolean launcherPresente(Context c) {
        if (testLauncher != null) {
            launcherVersione = testLauncherVersione != null ? testLauncherVersione : "test";
            return testLauncher;
        }
        long now = SystemClock.elapsedRealtime();
        if (launcherLettoAlle >= 0 && now - launcherLettoAlle < 60_000) return launcherCache;
        boolean p;
        try {
            int flags = 0x00040000 | 0x00080000;   // MATCH_DIRECT_BOOT_AWARE | UNAWARE: si vede anche prima dello sblocco
            String v = c.getPackageManager().getPackageInfo("com.mg4.launcher", flags).versionName;
            launcherVersione = v == null ? "?" : v;
            p = true;
        } catch (Throwable e) {
            launcherVersione = "";
            p = false;
        }
        launcherCache = p;
        launcherLettoAlle = now;
        return p;
    }

    /** Tema scritto dal launcher: 1 = notte, 0 = giorno, -1 = non leggibile. */
    static int launcherNight(Context c) {
        int v = systemNight(c);   // SWI69/SWI132: SKIN_THEME_CONFIG · SWI68/SWI133: UiModeManager · test
        if (v >= 0 || testNight != -2 || Model.saic(c)) return v;
        sysName = "UiModeManager";   // SWI69 senza SKIN_THEME_CONFIG: il launcher scrive solo UiModeManager
        try {
            android.app.UiModeManager um = (android.app.UiModeManager) c.getSystemService(Context.UI_MODE_SERVICE);
            int m = um.getNightMode();
            return m == android.app.UiModeManager.MODE_NIGHT_YES ? 1 : m == android.app.UiModeManager.MODE_NIGHT_NO ? 0 : -1;
        } catch (Throwable e) {
            return -1;
        }
    }

    /**
     * Segna ogni lettura del launcher (ogni 2 s e a ogni valutazione). Ritorna true se il valore è cambiato rispetto
     * alla lettura precedente: il cambio vero è avvenuto tra le due letture (ritardoMaxMs = tempo trascorso).
     */
    private static boolean notaLauncher(int v) {
        long now = SystemClock.elapsedRealtime();
        boolean cambiato = launcherUltimo >= 0 && v != launcherUltimo;
        if (cambiato) ritardoMaxMs = now - launcherUgualeAlle;
        launcherUltimo = v;
        launcherUgualeAlle = now;
        return cambiato;
    }

    /** Ogni 2 s dal servizio: se il launcher ha cambiato tema si applica subito; tiene il conto della differenza. */
    static synchronized void controlloVeloce(Context c) {
        try {
            if (chiaveNight(c) >= 0) {   // 2.0.3: decide la chiave (osservatore); qui solo un controllo di riserva
                if (applied == null || applied != (chiaveNight(c) == 0)) evaluate(c, true);
                diversoDa = -1;
                return;
            }
            if (!launcherPresente(c) || !unlocked(c)
                    || Updater.compare(launcherVersione, versioneChiave(c)) >= 0) {
                diversoDa = -1;
                return;
            }
            int ln = launcherNight(c);
            if (ln < 0) {
                diversoDa = -1;
                return;
            }
            if (notaLauncher(ln)) appenaCambiato = true;
            if (applied == null || applied != (ln == 0)) evaluate(c, true);
            long now = SystemClock.elapsedRealtime();
            boolean diverso = applied != null && applied != (ln == 0);
            if (!diverso) diversoDa = -1;
            else if (diversoDa < 0) diversoDa = now;
        } catch (Throwable ignored) {
            // il controllo lento delle 20 s resta
        }
    }

    /** Parte della verifica.tema: tema del launcher e tema di Clima uguali (✗ se diversi da più di 5 s). */
    static synchronized String confrontoLauncher(Context c) {
        int k = chiaveNight(c);   // 2.0.3: con la chiave il confronto è chiave ↔ Clima
        if (k >= 0) {
            if (applied == null) return Verifiche.NA + " tema di Clima non ancora valutato";
            String l = k == 0 ? "giorno" : "notte", m = applied ? "giorno" : "notte";
            return (l.equals(m) ? Verifiche.OK : Verifiche.KO) + " launcher " + l + " (mg4_tema) · Clima " + m;
        }
        if (launcherPresente(c) && Updater.compare(launcherVersione, versioneChiave(c)) >= 0)
            return Verifiche.NA + " launcher MG4 " + launcherVersione + " non decide il tema (mg4_tema vuota): scelta di Clima";
        if (!launcherPresente(c)) return Verifiche.NA + " launcher MG4 non installato: scelta di Clima (" + (Store.themeMode(c) == Store.THEME_AUTO
                ? "Automatico" : Store.themeMode(c) == Store.THEME_LIGHT ? "Chiaro" : "Scuro") + ")";
        int ln = launcherNight(c);
        if (ln < 0) return Verifiche.NA + " launcher MG4 " + launcherVersione + " · tema di sistema non leggibile (" + sysName + ")";
        if (applied == null) return Verifiche.NA + " tema di Clima non ancora valutato";
        String l = ln == 0 ? "giorno" : "notte", m = applied ? "giorno" : "notte";
        if (l.equals(m)) return Verifiche.OK + " launcher " + l + " · Clima " + m + " (" + sysName + ")";
        long da = diversoDa < 0 ? 0 : SystemClock.elapsedRealtime() - diversoDa;
        return (da > DIVERSO_MAX_MS ? Verifiche.KO : Verifiche.NA) + " launcher " + l + " · Clima " + m + " da "
                + String.format(Locale.US, "%.1f", da / 1000.0) + " s (" + sysName + ")";
    }

    private static boolean compute(Context c) {
        SharedPreferences sp = sp(c);
        fromSystem = false;
        int uiNight = systemNight(c);
        String uiTxt = uiNight == 1 ? "notte" : uiNight == 0 ? "giorno" : "non c'è";
        boolean sysNight = uiNight == 1;
        // 1.4.6 (issue #13): con il launcher MG4 che scrive il tema, Clima lo segue SEMPRE: niente protezione contro il
        // tema bloccato (scattava a vuoto quando nel launcher si sceglie "Notte" a mano). La protezione resta per le
        // auto senza il nostro launcher.
        String lv = uiNight >= 0 ? launcherWriting(c) : null;
        if (lv != null) {
            trackUiChanges(sp, uiNight, System.currentTimeMillis());
            source = "launcher MG4 " + lv + " (" + sysName + " " + uiTxt + ")";
            detail = "seguito sempre (protezione contro il tema bloccato non usata)";
            fromSystem = true;
            return !sysNight;
        }
        long wall = System.currentTimeMillis();
        trackUiChanges(sp, uiNight, wall);
        long prevSeen = sp.getLong(K_SYS_NIGHT_AT, 0);
        boolean changed = lastUiNight >= 0 && uiNight >= 0 && uiNight != lastUiNight;
        if ((sysNight || changed) && wall - prevSeen > 60 * 60_000L) sp.edit().putLong(K_SYS_NIGHT_AT, wall).apply();
        if (uiNight >= 0) lastUiNight = uiNight;
        long seen = sp.getLong(K_SYS_NIGHT_AT, 0);
        boolean reliable = seen > 0 && wall - seen < RELIABLE_WINDOW_MS && wall >= seen;

        double[] loc = location(c, sp);
        Sun sun = sun(loc[0], loc[1], wall);
        String sunTxt = "alba " + sun.rise + " · tramonto " + sun.set + " · sole a " + Math.round(sun.elevation) + "° ("
                + (loc[2] == 1 ? "posizione" : loc[2] == 2 ? "ultima posizione salvata" : "fuso orario/Italia") + ")";

        String stuckTxt = "";
        if (uiNight >= 0) {
            boolean contradicts = uiNight == 1 ? sun.elevation > 6 : sun.elevation < -6;
            long onMs = sp.getLong(K_UI_ON_MS, 0) + onPending;
            boolean noHistory = sp.getLong(K_UI_CHANGED_AT, 0) == 0 && onMs < UI_STUCK_ON_MS;
            if (!sp.getBoolean(K_UI_STUCK, false)) {
                if (onMs >= UI_STUCK_ON_MS && contradicts) markStuck(sp, "mai cambiato da 12 h, contraddice il sole");
                else if (noHistory && uiNight == 1 && sun.elevation > 10)
                    markStuck(sp, "prima accensione, notte con il sole a " + Math.round(sun.elevation) + "°");
            }
            if (sp.getBoolean(K_UI_STUCK, false)) {
                stuckTxt = sysName + " " + uiTxt + " (" + sp.getString(K_UI_STUCK_WHY, "bloccato") + ": ignorato)";
                reliable = false;
            }
        }
        long at = sp.getLong(K_UI_CHANGED_AT, 0);
        String hist = "ultimo cambio " + sysName + " " + (at == 0 ? "mai visto" : new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date(at)))
                + " (" + (sp.getLong(K_UI_ON_MS, 0) + onPending) / 3_600_000L + " h di accensione da allora)";
        detail = (stuckTxt.isEmpty() ? "" : stuckTxt + " · ") + hist + " · " + sysName + " " + uiTxt + " · " + sunTxt;
        if (reliable && uiNight >= 0) {
            source = "sistema (" + sysName + ", scritto dal launcher)";
            fromSystem = true;
            return !sysNight;
        }
        source = "orario (alba/tramonto)" + (uiNight < 0 ? ", " + sysName + " non c'è" : ", " + sysName + " non affidabile");
        return sun.elevation >= -0.833;
    }

    private static void trackUiChanges(SharedPreferences sp, int uiNight, long wall) {
        long now = SystemClock.elapsedRealtime();
        if (onTickAt > 0) onPending += Math.max(0, Math.min(now - onTickAt, 3 * TICK_MS));
        onTickAt = now;
        if (uiNight < 0) return;
        int last = sp.getInt(K_UI_LAST, -1);
        SharedPreferences.Editor e = null;
        if (last != uiNight) {
            e = sp.edit().putInt(K_UI_LAST, uiNight);
            if (last >= 0) {
                e.putLong(K_UI_CHANGED_AT, wall).putLong(K_UI_ON_MS, 0).putBoolean(K_UI_STUCK, false).remove(K_UI_STUCK_WHY);
                onPending = 0;
                onSavedAt = now;
            }
        }
        if (onPending > 0 && (now - onSavedAt > 5 * 60_000L || e != null)) {
            if (e == null) e = sp.edit();
            e.putLong(K_UI_ON_MS, sp.getLong(K_UI_ON_MS, 0) + onPending);
            onPending = 0;
            onSavedAt = now;
        }
        if (e != null) e.apply();
    }

    private static void markStuck(SharedPreferences sp, String why) {
        sp.edit().putBoolean(K_UI_STUCK, true).putString(K_UI_STUCK_WHY, why).apply();
    }

    /** 1.5.1: verifica.tema = ✓ nessun errore dopo lo sblocco (prima si usa il tema salvato), ✗ errori, non disponibile. */
    static synchronized String check() {
        String pre = lockedTxt.isEmpty() ? "" : " · prima dello sblocco: " + lockedTxt
                + (rereadAt.isEmpty() ? " · non ancora riletto" : " · riletto dopo lo sblocco alle " + rereadAt);
        if (errorsUnlocked > 0) return Verifiche.KO + " " + errorsUnlocked + " letture non riuscite dopo lo sblocco (" + lastError
                + "), usato il tema salvato" + pre;
        if (applied == null) return Verifiche.NA + " (tema non ancora valutato)";
        return Verifiche.OK + " nessun errore · applicato " + (applied ? "giorno" : "notte") + " da " + source + pre;
    }

    /** Riga "tema" della diagnostica. */
    static synchronized String stateText(Context c) {
        if (applied == null) evaluate(c.getApplicationContext(), true);
        return "fonte " + source + " · applicato " + (applied == null ? "—" : applied ? "giorno" : "notte")
                + (pending != null ? " (in conferma: " + (pending ? "giorno" : "notte") + ")" : "")
                + " · ultimo cambio " + lastChange + (detail.isEmpty() ? "" : " · " + detail);
    }

    // ---- posizione ---------------------------------------------------------------------------------------------

    private static void ensureLocationPermission(Context c) {
        String perm = "android.permission.ACCESS_COARSE_LOCATION";
        if (c.checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            pm.getClass().getMethod("grantRuntimePermission", String.class, String.class, android.os.UserHandle.class)
                    .invoke(pm, c.getPackageName(), perm, android.os.Process.myUserHandle());
        } catch (Throwable ignored) {
        }
    }

    /** {lat, lon, tipo}: tipo 1 = posizione attuale, 2 = ultima salvata, 0 = fuso orario/Italia. */
    private static double[] location(Context c, SharedPreferences sp) {
        try {
            android.location.LocationManager lm = (android.location.LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            android.location.Location best = null;
            if (lm != null) {
                for (String prov : lm.getProviders(false)) {
                    try {
                        android.location.Location l = lm.getLastKnownLocation(prov);
                        if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (best != null && (best.getLatitude() != 0 || best.getLongitude() != 0)) {
                sp.edit().putFloat(K_LAT, (float) best.getLatitude()).putFloat(K_LON, (float) best.getLongitude()).apply();
                return new double[]{best.getLatitude(), best.getLongitude(), 1};
            }
        } catch (Throwable ignored) {
        }
        if (sp.contains(K_LAT)) return new double[]{sp.getFloat(K_LAT, 0), sp.getFloat(K_LON, 0), 2};
        TimeZone tz = TimeZone.getDefault();
        String id = tz.getID();
        if (id == null || id.equals("Europe/Rome") || id.equals("GMT") || id.equals("UTC")) return new double[]{ITALY_LAT, ITALY_LON, 0};
        return new double[]{ITALY_LAT, tz.getRawOffset() / 3_600_000.0 * 15.0, 0};
    }

    // ---- sole (formule NOAA semplificate, precisione di qualche minuto) -------------------------------------------

    static final class Sun {
        double elevation;
        String rise = "—", set = "—";
    }

    static Sun sun(double lat, double lon, long wallMs) {
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.setTimeInMillis(wallMs);
        int doy = u.get(Calendar.DAY_OF_YEAR);
        double hour = u.get(Calendar.HOUR_OF_DAY) + u.get(Calendar.MINUTE) / 60.0 + u.get(Calendar.SECOND) / 3600.0;
        double g = 2 * Math.PI / 365.0 * (doy - 1 + (hour - 12) / 24.0);
        double eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
        double decl = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g)
                - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g);
        double tst = hour * 60 + eq + 4 * lon;
        double ha = Math.toRadians(tst / 4.0 - 180);
        double la = Math.toRadians(lat);
        double cosZ = Math.sin(la) * Math.sin(decl) + Math.cos(la) * Math.cos(decl) * Math.cos(ha);
        Sun s = new Sun();
        s.elevation = 90 - Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, cosZ))));
        double cc = Math.cos(Math.toRadians(90.833)) / (Math.cos(la) * Math.cos(decl)) - Math.tan(la) * Math.tan(decl);
        if (cc >= -1 && cc <= 1) {
            double ha0 = Math.toDegrees(Math.acos(cc));
            s.rise = localTime(u, 720 - 4 * (lon + ha0) - eq);
            s.set = localTime(u, 720 - 4 * (lon - ha0) - eq);
        }
        return s;
    }

    private static String localTime(Calendar utcDay, double minutesUtc) {
        Calendar c = (Calendar) utcDay.clone();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        long ms = c.getTimeInMillis() + Math.round(minutesUtc * 60_000);
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(ms));
    }

    /** Per i test e gli screenshot: azzera lo stato. */
    static synchronized void resetForTest() {
        launcherLettoAlle = -1;
        launcherUltimo = -1;
        chiaveCambiataMs = -1;
        fonte = TemaRegole.APP;
        launcherUgualeAlle = 0;
        ritardoMaxMs = 0;
        appenaCambiato = false;
        launcherVersione = "";
        diversoDa = -1;
        lockedTheme = false;
        errorsUnlocked = 0;
        sbloccato = false;
        applied = null;
        pending = null;
        source = "—";
        detail = "";
    }
}
