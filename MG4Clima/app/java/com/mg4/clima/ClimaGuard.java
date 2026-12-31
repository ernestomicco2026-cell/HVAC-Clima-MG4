// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Sostituzione dell'app clima originale e chiusura del pannello clima di sistema, per ogni modello:
 * <ul>
 *   <li>SWI68: app com.saicmotor.hmi.hvac (HvacActivity), pannello clima del SystemUI MG;</li>
 *   <li>SWI69 / SWI132: app com.saicmotor.hvac (MainActivity), menù a tendina normale;</li>
 *   <li>SWI133: il clima originale è solo il pannello del SystemUI (nessuna app da sostituire).</li>
 * </ul>
 * Usa solo gli eventi di cambio finestra (nessun contenuto dello schermo). Quando la schermata principale dell'app
 * clima va in primo piano, apre sopra MG4 Clima. Protezioni:
 * <ul>
 *   <li>solo se la versione dell'app clima è una di quelle analizzate;</li>
 *   <li>solo la schermata principale: popup e finestre di sistema non si toccano;</li>
 *   <li>interruttore nelle impostazioni e sospensione quando l'app originale si apre apposta;</li>
 *   <li>anti-ciclo: più di 3 sostituzioni in 10 s → pausa di 2 minuti.</li>
 * </ul>
 * L'app originale non viene modificata: se MG4 Clima non c'è o va in crash, l'originale resta usabile.
 */
public final class ClimaGuard extends AccessibilityService {
    /** App clima originale del modello: {pacchetto, schermata principale ("-" = nessuna), versioni analizzate…}. */
    private static String[] original(Context c) {
        switch (Model.get(c)) {
            case Model.SWI68:
                // 1.3.1: HVAC.41131 (SWI68 R40, verifica 25/25) e HVAC.47141 (SWI165-29176, verifica 23/23),
                // verificate in auto dagli utenti con la verifica della 1.3.0
                return new String[]{"com.saicmotor.hmi.hvac", "com.saicmotor.hmi.hvac.HvacActivity",
                        "HVAC.44041", "HVAC.4C051", "1.0.0_EH32_SOP_2502201112", "HVAC.41131", "HVAC.47141",
                        // 1.3.3: SWI68 R63 (3 auto, 20 comandi ok; il massimo fallito era il test, che saltava da LO a 32)
                        "1.0.0_EH32_SOP_2407251338"};
            case Model.SWI69:
            case Model.SWI132:   // SWI69 R45 e SWI132 R43: stesso file
                return new String[]{"com.saicmotor.hvac", "com.saicmotor.hvac.ui.activity.MainActivity", "A9_Hvac_V1.0.1.120"};
            default:   // SWI133: pannello del SystemUI
                return new String[]{"com.android.car.hvac", "-"};
        }
    }

    public static String hvacPkg(Context c) {
        return original(c)[0];
    }

    public static String hvacMain(Context c) {
        return original(c)[1];
    }

    /** C'è un'app clima originale da sostituire (non sulla SWI133). */
    public static boolean hasOriginalApp(Context c) {
        return !"-".equals(hvacMain(c));
    }

    private static final long LOOP_WINDOW_MS = 30_000, LOOP_PAUSE_MS = 2 * 60_000L;
    private static final int LOOP_MAX = 3;
    /** 1.3.1: eventi doppi della stessa apertura (DUP_MS) e al massimo una sostituzione ogni GAP_MS. */
    private static final long DUP_MS = 1500, GAP_MS = 4000;
    private long lastReplaceAt = -60_000, dupLogged;
    private final ArrayDeque<Long> seen = new ArrayDeque<>();
    private long pausedUntil = -1;

    public static String originalVersion(Context c) {
        try {
            String v = c.getPackageManager().getPackageInfo(hvacPkg(c), 0).versionName;
            return v == null || v.isEmpty() ? "senza nome" : v;
        } catch (Exception e) {
            return "assente";
        }
    }

    /**
     * 1.3.1: versione completa per i log: pacchetto, versionName e versionCode (sulla SWI133 il versionName è solo
     * "9", il codice dice di più). Sulla SWI133 il clima originale è il pannello del SystemUI.
     */
    public static String originalDetails(Context c) {
        String pkg = hasOriginalApp(c) ? hvacPkg(c) : "com.android.systemui";
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(pkg, 0);
            @SuppressWarnings("deprecation") long code = pi.versionCode;
            return pkg + " " + pi.versionName + " (codice " + code + ")"
                    + (hasOriginalApp(c) ? "" : " · " + hvacPkg(c) + " " + originalVersion(c));
        } catch (Exception e) {
            return pkg + " assente";
        }
    }

    /** Riga per la diagnostica: sulla SWI133 non c'è un'app da verificare (si apre il pannello di sistema). */
    public static String originalLine(Context c) {
        if (!hasOriginalApp(c)) return "pannello del SystemUI (nessuna app da sostituire) · " + originalDetails(c);
        return originalVersion(c) + (originalKnown(c) ? " (verificata)" : " (non verificata: niente sostituzione)")
                + " · " + originalDetails(c);
    }

    public static boolean originalKnown(Context c) {
        String v = originalVersion(c);
        String[] o = original(c);
        for (int i = 2; i < o.length; i++) if (o[i].equals(v)) return true;
        return Store.isVerified(c, v);   // verificata su quest'auto (1.3.0)
    }

    /** Attiva il servizio in modo permanente (WRITE_SECURE_SETTINGS, firma platform), senza toccare gli altri. */
    public static void ensureEnabled(Context c) {
        try {
            String me = new ComponentName(c, ClimaGuard.class).flattenToString();
            String cur = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            boolean listed = false;
            if (!TextUtils.isEmpty(cur)) for (String s : cur.split(":")) if (s.equalsIgnoreCase(me)) listed = true;
            if (!listed) {
                Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                        TextUtils.isEmpty(cur) ? me : cur + ":" + me);
                Store.event(c, "accessibilità attivata");
            }
            if (Settings.Secure.getInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) {
                Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            }
        } catch (Throwable e) {
            Store.event(c, "accessibilità: errore " + e);
        }
    }

    public static String enabledState(Context c) {
        try {
            String me = new ComponentName(c, ClimaGuard.class).flattenToString();
            String cur = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return cur != null && cur.toLowerCase().contains(me.toLowerCase()) ? "attiva" : "non attiva";
        } catch (Throwable e) {
            return "?";
        }
    }

    // ---- menù a tendina: il sistema lo apre quando il clima si accende/spegne (anche dal tasto fisico) -----------

    private HvacClient hvac;
    private android.os.Handler bg;
    private volatile int knownPower = -1;
    private volatile long powerChangedAt, sysUiAt, lastSend;
    private final Set<String> seenSysUi = new HashSet<>();

    private final Runnable powerPoll = new Runnable() {
        @Override
        public void run() {
            try {
                if (Sblocco.pronto(ClimaGuard.this)) {   // 2.0.4: regola comune (prima: UserManager qui)
                    if (hvac == null) {
                        hvac = new HvacClient(ClimaGuard.this);
                        // 1.0.2: avviso immediato dal servizio clima (SWI68/SWI133), oltre al controllo periodico
                        hvac.setOnChange(() -> {
                            android.os.Handler b = bg;
                            if (b != null) b.postAtFrontOfQueue(ClimaGuard.this::checkPower);
                        });
                        hvac.startLight();
                    } else {
                        checkPower();
                    }
                }
            } catch (Throwable t) {
                // 1.5.1: sistema che si riavvia (DeadSystemException): una riga per avvio, senza la pila
                if (!Store.deadSystemOnce(ClimaGuard.this, t, "controllo accensione"))
                    Store.event(ClimaGuard.this, "controllo accensione: " + t);
            }
            // 1.0.2: ogni 300 ms (prima 1 s), così l'accensione del clima si vede prima e il pannello si richiude subito
            bg.postDelayed(this, 300);
        }
    };

    /** Legge l'accensione; se il clima si è appena acceso richiude il pannello del SystemUI. */
    private void checkPower() {
        HvacClient c = hvac;
        if (c == null) return;
        int p = c.readPower();
        long now = SystemClock.elapsedRealtime();
        if (p >= 0 && knownPower >= 0 && p != knownPower) {
            powerChangedAt = now;
            // SWI68/SWI133: il SystemUI apre il pannello clima quando il clima si accende (segnale 4001);
            // SWI69/SWI132: il menù si è aperto un attimo prima che ce ne accorgessimo
            if ((panel && p == 1) || now - sysUiAt < 1500) collapse("clima " + (p == 1 ? "acceso" : "spento"));
        }
        if (p >= 0) knownPower = p;
    }

    private static boolean isSysUi(CharSequence pkg) {
        return pkg != null && pkg.toString().toLowerCase(java.util.Locale.ROOT).contains("systemui");
    }

    /** App in primo piano (dall'ultimo cambio di finestra che non è del SystemUI). */
    private volatile String fgPkg = "";
    /**
     * App davanti cambiata: dall'evento di finestra o (1.4.6) dal controllo diretto {@link #fgPoll}. Thread principale.
     */
    private void foregroundChanged(String pkg) {
        fgPkg = pkg;
        checkReclaim(pkg);   // 1.4.6 (5b)
        Pannello.onForeground(fgPkg);   // 1.4.5: pannello sovrapposto solo con la proiezione davanti
        // 1.4.4: l'ultima app davanti che non è MG4 Clima né il clima originale (per tornare lì alla chiusura)
        if (!fgPkg.isEmpty() && !getPackageName().equals(fgPkg) && !hvacPkg.equals(fgPkg)) lastOther = fgPkg;
        ProjectionZone.onForeground(this, fgPkg);   // 1.4.2: zona clima durante Android Auto / CarPlay
        // 1.4.0: un'altra app (non la nostra né il clima originale) davanti → via la finestra pronta
        // (1.4.1: il filtro dei tasti resta, ma con un'altra app davanti non consuma niente)
        if (!getPackageName().equals(fgPkg) && !hvacPkg.equals(fgPkg)) {
            if (cover != null) hideCover("davanti " + fgPkg);
        }
    }

    // ---- 1.4.6 (issue #15): app davanti letta direttamente, senza aspettare un evento ----------------------------
    // All'accensione Android Auto può andare davanti PRIMA che il servizio di accessibilità si colleghi: quell'evento
    // di finestra non arriva mai, il servizio non sa che c'è la proiezione e la zona sopra la barra non compare finché
    // non cambia app (per esempio aprendo MG4 Clima una volta). Ora l'app davanti si legge al collegamento e poi ogni
    // 2 s nei primi 3 minuti (poi ogni 10 s) dalla lista dei task (REAL_GET_TASKS, chiave di piattaforma).

    private long connectedAt;

    /** Pacchetto dell'attività in cima (null se non si legge). La schermata di MG4 Clima conta solo se è davvero aperta. */
    @SuppressWarnings("deprecation")
    private String topPackage() {
        try {
            java.util.List<android.app.ActivityManager.RunningTaskInfo> t =
                    ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getRunningTasks(1);
            if (t == null || t.isEmpty() || t.get(0).topActivity == null) return null;
            String p = t.get(0).topActivity.getPackageName();
            if (getPackageName().equals(p) && !ClimaActivity.resumed) return null;
            return isSysUi(p) ? null : p;
        } catch (Throwable e) {
            return null;
        }
    }

    private final Runnable fgPoll = new Runnable() {
        @Override
        public void run() {
            // 1.4.6: letta sul thread principale nel momento in cui si usa: una lettura vecchia non sovrascrive un evento
            main.post(() -> {
                String top = topPackage();
                if (top == null || top.equals(fgPkg)) return;
                if (!avvioTop) {
                    avvioTop = true;
                    avvio("app davanti letta direttamente: " + top + (fgPkg.isEmpty() ? " (nessun evento ricevuto prima)" : " (prima " + fgPkg + ")"));
                }
                foregroundChanged(top);
            });
            android.os.Handler b = bg;
            if (b != null) b.postDelayed(this, SystemClock.elapsedRealtime() - connectedAt < 180_000 ? 2000 : 10_000);
        }
    };

    // ---- 1.4.6: riga clima.avvio (secondi dall'accensione) ----
    private static final StringBuilder avvio = new StringBuilder();
    private static boolean avvioTop, avvioZone, avvioTap;
    static volatile long bootReceivedS = -1;

    static synchronized void avvio(String what) {
        long s = SystemClock.elapsedRealtime() / 1000;
        if (avvio.length() > 0) avvio.append(" · ");
        avvio.append(what).append(" a ").append(s).append(" s");
        ClimaGuard g = instance;
        if (g != null) Store.event(g, "clima.avvio: " + what + " a " + s + " s dall'accensione");
    }

    static void onZoneShown() {
        if (avvioZone) return;
        avvioZone = true;
        avvio("zona sopra la barra registrata");
    }

    static synchronized String avvioText() {
        return (bootReceivedS >= 0 ? "BOOT_COMPLETED a " + bootReceivedS + " s · " : "") + (avvio.length() == 0 ? "—" : avvio.toString());
    }

    /** 1.4.4: ultima app in primo piano diversa da MG4 Clima e dal clima originale (SystemUI esclusa). */
    static volatile String lastOther = "";

    /**
     * 1.4.5: "MG4 Clima aperta" solo se la schermata è davvero visibile (tra onResume e onPause) E il servizio vede la
     * sua finestra davanti. Nessun segno salvato.
     */
    boolean climaFront() {
        return ClimaActivity.resumed && getPackageName().equals(fgPkg);
    }

    static boolean climaFrontNow() {
        ClimaGuard g = instance;
        return g != null && g.climaFront();
    }

    /** 1.4.5: app davanti vista dal servizio (SystemUI e finestre nostre sovrapposte escluse). */
    static String foreground() {
        ClimaGuard g = instance;
        return g == null ? "-" : g.fgPkg;
    }

    private final android.os.Handler mainH = new android.os.Handler(android.os.Looper.getMainLooper());
    private int barTaps;

    /**
     * 1.4.5 (issue #9): tocco sulla barra con la proiezione davanti (zona o tendina). Avvia MG4 Clima e dopo 1 s
     * controlla che sia davvero davanti. Se AllGo si è ripreso lo schermo, mostra il pannello sovrapposto. La tendina
     * originale si chiude solo se Clima (schermata o pannello) è davvero comparsa; altrimenti resta aperta.
     */
    void openFromBar(String who) {
        final String under = fgPkg;
        final int n = ++barTaps;
        if (!avvioTap) {
            avvioTap = true;
            avvio("primo tocco sulla barra gestito (" + who + ")");
        }
        Store.event(this, "clima.barra #" + n + ": tocco preso da " + who + " sopra " + under + " → avvio MG4 Clima"
                + (qsJustOpened() ? " (pannello rapido aperto da meno di 3 s: apertura chiesta dall'utente)" : ""));   // 1.5.2
        try {
            startActivity(new Intent(this, ClimaActivity.class)
                    .putExtra(Ritorno.EXTRA_FROM, under)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        } catch (Throwable t) {
            Store.event(this, "clima.barra #" + n + ": avvio non riuscito " + t.getClass().getSimpleName());
        }
        barOpenAt = SystemClock.elapsedRealtime();
        barOpenN = n;
        final boolean tendina = who.startsWith("tendina");
        mainH.postDelayed(() -> afterBarOpen(n, tendina, 1), 1000);
        // 1.4.6 (correzione 5b): secondo controllo a 3 s (i log della 1.4.5 mostrano AllGo che si riprende lo schermo
        // da 1 a 10 s dopo); oltre a questo, foregroundChanged() mostra il pannello appena la proiezione torna davanti
        mainH.postDelayed(() -> afterBarOpen(n, false, 3), 3000);
    }

    /** 1.4.6: apertura dalla barra (elapsedRealtime) e numero, per riconoscere AllGo che si riprende lo schermo. */
    private long barOpenAt;
    private int barOpenN;
    private static final long BAR_RECLAIM_MS = 12_000;

    private void afterBarOpen(int n, boolean tendina, int sec) {
        if (n != barOpenN) return;   // c'è già stato un altro tocco
        if (climaFront() || Pannello.showing()) {
            if (sec == 1) {
                String t = "";
                // 1.5.2: su SWI69/SWI132 aprendo MG4 Clima dalla barra si chiude anche il pannello rapido (visibility=3)
                if (tendina || !panel) t = closeTendina(climaFront() ? "MG4 Clima aperta davvero dalla barra" : "pannello MG4 Clima mostrato");
                Store.event(this, "clima.barra #" + n + ": " + (climaFront() ? "MG4 Clima davanti" : "pannello davanti") + " dopo 1 s" + t);
            }
            return;
        }
        // l'ha chiusa l'utente (✕, chiusura automatica, ritorno), anche il pannello: non si riapre da solo
        if (Ritorno.closedRecently(2500) || Pannello.closedRecently(BAR_RECLAIM_MS)) return;
        String now = fgPkg;
        if (ProjectionZone.isProjection(now)) {
            boolean ok = Pannello.show(this, now);
            if (ok) barOpenAt = 0;   // pannello mostrato: niente altri tentativi per questo tocco
            String t = ok && tendina ? closeTendina("pannello MG4 Clima mostrato") : tendina ? ", tendina originale lasciata" : "";
            Store.event(this, "clima.barra #" + n + ": dopo " + sec + " s davanti c'è " + now
                    + (ok ? " → MG4 Clima come pannello sovrapposto" : " → pannello rifiutato") + t);
        } else if (sec == 1) {
            Store.event(this, "clima.barra #" + n + ": MG4 Clima non è davanti (davanti " + now + ")"
                    + (tendina ? ": tendina originale lasciata" : ""));
            if (tendina) checkTendina("tendina originale lasciata (MG4 Clima non davanti)", false);
        }
    }

    /** 1.4.5 (5a): il log dice se la tendina si è chiusa davvero o è rimasta (impostazione "lascia il pannello"). */
    private String closeTendina(String why) {
        lastCollapse = 0;
        boolean closed = collapse(why);
        String r = closed ? (panel ? " → chiusura della tendina originale chiesta" : " → tendina chiusa (com.system.menu.visibility=3)")
                : Store.panelMode(this) == Store.PANEL_LEAVE
                ? " → tendina originale lasciata (impostazione «lascia il pannello»)" : " → tendina originale non chiusa";
        checkTendina(r.substring(3), closed);
        return r;
    }

    /** 1.4.9 (Verifiche): 1,5 s dopo si guarda se la tendina c'è davvero, per sapere se il log ha detto il vero. */
    private void checkTendina(String said, boolean closed) {
        if (!panel) {   // 1.5.2: SWI69/SWI132, il pannello rapido non si legge: si dice il comando mandato
            Verifiche.tendinaMenu(this, said, closed);
            return;
        }
        mainH.postDelayed(() -> Verifiche.tendina(this, said, closed, hvacPageNow()), 1500);
    }

    /** 1.4.9: la finestra "hvac page" adesso: 1 = c'è, 0 = non c'è, -1 = su questa auto non si è mai vista (non si sa). */
    private int hvacPageNow() {
        try {
            java.util.List<android.view.accessibility.AccessibilityWindowInfo> ws = getWindows();
            if (ws != null) for (android.view.accessibility.AccessibilityWindowInfo w : ws) {
                CharSequence t = w == null ? null : w.getTitle();
                if (t != null && t.toString().toLowerCase(java.util.Locale.ROOT).contains("hvac page")) {
                    hvacPageEverSeen = true;
                    return 1;
                }
            }
        } catch (Throwable ignored) {
        }
        return hvacPageEverSeen ? 0 : -1;
    }

    private boolean hvacPageEverSeen;

    /**
     * 1.4.6: la proiezione è tornata davanti entro 12 s dall'apertura dalla barra senza che MG4 Clima si sia chiusa
     * da sola: AllGo si è ripreso lo schermo → pannello sovrapposto subito.
     */
    private void checkReclaim(String pkg) {
        if (barOpenAt == 0 || !ProjectionZone.isProjection(pkg) || Pannello.showing()) return;
        long dt = SystemClock.elapsedRealtime() - barOpenAt;
        if (dt > BAR_RECLAIM_MS || Ritorno.closedRecently(2500) || Pannello.closedRecently(BAR_RECLAIM_MS)) return;
        barOpenAt = 0;
        boolean ok = Pannello.show(this, pkg);
        Store.event(this, "clima.barra #" + barOpenN + ": " + pkg + " si è ripreso lo schermo dopo " + (dt / 100) / 10.0
                + " s → " + (ok ? "MG4 Clima come pannello sovrapposto" : "pannello rifiutato"));
        Verifiche.allgo(this, (dt / 100) / 10.0, ok);   // 1.4.9
    }

    /**
     * Finestra del SystemUI: si legge subito l'accensione; se è appena cambiata il pannello l'ha aperto il clima.
     * Con MG4 Clima in primo piano il pannello clima di sistema non serve mai (es. tasto fisico del clima): si chiude.
     */
    private void onSysUi(AccessibilityEvent e) {
        sysUiAt = SystemClock.elapsedRealtime();
        String what = e.getPackageName() + "/" + e.getClassName();
        if (seenSysUi.size() < 20 && seenSysUi.add(what)) Store.event(this, "finestra di sistema: " + what);
        // 1.5.2: SWI69/SWI132, pannello grande del clima della SystemUI: dall'esterno non si chiude (decisione di Ernesto)
        if (!panel && e.getClassName() != null && e.getClassName().toString().contains("HvacLargeDialog")) {
            long now = SystemClock.elapsedRealtime();
            if (now - largeLogAt > 10_000) {
                largeLogAt = now;
                Store.event(this, "pannello clima di sistema aperto: dall'esterno non si chiude (sopra " + fgPkg + ")");
                Verifiche.tendinaSistema(this);
            }
            return;
        }
        if (panel && climaFront()) {   // 1.4.5: solo con la schermata davvero davanti
            collapse("MG4 Clima davanti");
            return;
        }
        if (bg == null || hvac == null) return;
        bg.post(() -> {
            int p = hvac.readPower();
            long now = SystemClock.elapsedRealtime();
            boolean changed = (p >= 0 && knownPower >= 0 && p != knownPower) || now - powerChangedAt < 2000;
            if (p >= 0 && knownPower >= 0 && p != knownPower) powerChangedAt = now;
            if (p >= 0) knownPower = p;
            if (changed) collapse("clima " + (p == 1 ? "acceso" : "spento"));
        });
    }

    private long largeLogAt;
    private boolean hvacPageShown;
    private final java.util.Set<String> seenProjWin = new java.util.HashSet<>();
    /** 1.4.2: fino a quando (elapsedRealtime) un pannello "hvac page" si considera quello dell'accensione. */
    private long bootUntil;

    /**
     * 1.1.0 (idea di NoHvacPopup): la finestra del pannello clima del SystemUI si chiama "hvac page". Appena compare
     * si chiude col comando del sistema, se sopra c'è MG4 Clima o se il clima si è appena acceso/spento (il tasto
     * fisico del clima, sopra le altre app, continua ad aprirlo).
     */
    private void onWindows() {
        boolean shown = false;
        boolean proj = ProjectionZone.isProjection(fgPkg);
        try {
            java.util.List<android.view.accessibility.AccessibilityWindowInfo> ws = getWindows();
            if (ws != null) {
                for (android.view.accessibility.AccessibilityWindowInfo w : ws) {
                    CharSequence t = w == null ? null : w.getTitle();
                    String tl = t == null ? "" : t.toString().toLowerCase(java.util.Locale.ROOT);
                    // 1.4.6 (issue #15): con la proiezione davanti si annotano (una volta) titolo e misura delle
                    // finestre di sistema, per riconoscere la tendina del clima sulle auto che non la chiamano
                    // "hvac page"
                    if (proj && w != null && w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM
                            && seenProjWin.size() < 20) {
                        android.graphics.Rect b = new android.graphics.Rect();
                        w.getBoundsInScreen(b);
                        String k = (t == null ? "(senza titolo)" : t.toString()) + " " + b.width() + "×" + b.height();
                        if (seenProjWin.add(k)) Store.event(this, "clima.tendina: finestra di sistema sopra " + fgPkg + ": " + k);
                    }
                    if (tl.contains("hvac page")) {   // altri titoli: dai log (righe clima.tendina) prima di allargare
                        shown = true;
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (shown) hvacPageEverSeen = true;   // 1.4.9
        if (shown == hvacPageShown) return;
        hvacPageShown = shown;
        if (!shown) return;
        boolean ours = climaFront();   // 1.4.5: schermata davvero davanti, non un segno rimasto acceso
        long nowE = SystemClock.elapsedRealtime();
        boolean justChanged = nowE - powerChangedAt < 2500;
        boolean atBoot = nowE < bootUntil;   // 1.4.2 (issue #2): pannello che scende all'accensione dell'infotainment
        Store.event(this, "finestra \"hvac page\" vista (sopra " + fgPkg + (justChanged ? ", clima appena cambiato" : "")
                + (atBoot ? ", all'accensione, " + (nowE / 1000) + " s dall'avvio" : "") + ")");
        // 1.4.5 (issue #9): con Android Auto / CarPlay davanti e l'opzione accesa il tocco sulla barra ha aperto la
        // tendina originale (zona assente): si apre MG4 Clima; la tendina si chiude solo se Clima compare davvero
        // (1.4.6: non nei primi 40 s né finché l'accensione del clima non è nota: lì la tendina può scendere da sola,
        // issue #2; il primo tocco lo prende la zona, che ora compare subito)
        if (!ours && !justChanged && !atBoot && knownPower >= 0 && Store.projectionZone(this)
                && ProjectionZone.isProjection(fgPkg) && !Pannello.showing()) {
            openFromBar("tendina originale");
            return;
        }
        if (ours || justChanged || (atBoot && Store.panelMode(this) == Store.PANEL_ALWAYS)) {
            lastCollapse = 0;   // subito, anche se c'è appena stata un'altra serie di chiusure
            collapse(ours ? "finestra vista sopra MG4 Clima" : atBoot && !justChanged ? "pannello all'accensione"
                    : "finestra vista dopo l'accensione");
        }
    }

    private long lastCollapse;
    /** Modello col pannello clima nel SystemUI MG (SWI68, SWI133). */
    private volatile boolean panel;
    private volatile String hvacPkg = "-", hvacMain = "-";

    /**
     * SWI68/SWI133: comando del SystemUI MG (closeHvac / stopHVAC), invariato.
     * 1.5.2, SWI69/SWI132 (studio della SystemUI, punti 3.2 e 4.4): la SystemUI SAIC non si registra come barra di stato,
     * quindi StatusBarManager.collapsePanels() non faceva niente (e il log diceva lo stesso "chiuso"). Ora si chiude il
     * pannello rapido (QSPanel) col comando della SystemUI, il broadcast com.system.menu.visibility con visibility = 3,
     * lo stesso del clima e del launcher originali (HiBoard.setVisibility). Il pannello grande del clima
     * (HvacLargeDialogImplEH32) dall'esterno non si chiude: si lascia com'è e il log lo dice.
     * 1.4.6: true se ha mandato la chiusura (false con l'impostazione "lascia il pannello" o se ne è appena partita una).
     */
    private boolean collapse(String why) {
        int mode = Store.panelMode(this);
        if (mode == Store.PANEL_LEAVE) return false;
        // 1.1.0: "solo con MG4 Clima aperto" → sopra le altre app il pannello si lascia
        if (mode == Store.PANEL_WITH_APP && !climaFront() && !Pannello.showing()) return false;
        long t = SystemClock.elapsedRealtime();
        if (t - lastCollapse < 2500) return false;   // una serie di chiusure alla volta
        lastCollapse = t;
        boolean ok = true;
        if (panel) {
            SysUiPanel.closeSoon(this, why);
        } else if (why.startsWith("clima ")) {
            // 1.5.2: clima acceso/spento su SWI69/SWI132 → si apre il pannello grande del clima, non il pannello rapido.
            // Il comando del pannello rapido qui non serve, e chiuderebbe un pannello rapido che l'utente ha aperto.
            lastCollapse = 0;
            Store.event(this, "pannello clima di sistema: dall'esterno non si chiude (" + why + "), nessun comando mandato");
            return false;
        } else {
            ok = closeQsPanel(why);
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastSend > 10 * 60_000L) {
            lastSend = now;
            LogSend.send(this, "tendina", null);
        }
        return ok;
    }

    // ---- 1.5.2: SWI69/SWI132, pannello rapido della SystemUI SAIC ---------------------------------------------------
    static final String MENU_ACTION = "com.system.menu.visibility";
    /** Ultimo invio nostro (elapsedRealtime), per riconoscere il nostro broadcast quando torna al ricevitore. */
    private long ourMenuAt;
    /** Ultima apertura del pannello rapido vista (visibility 1 o 2), per il controllo dei 3 s. */
    private volatile long qsOpenAt;

    /** Manda il comando di chiusura del pannello rapido (visibility = 3). true se mandato. */
    private boolean closeQsPanel(String why) {
        try {
            Intent i = new Intent(MENU_ACTION).putExtra("visibility", 3);
            ourMenuAt = SystemClock.elapsedRealtime();
            sendBroadcast(i);
            Store.event(this, "tendina chiusa: com.system.menu.visibility=3 (pannello rapido, " + why + ")");
            return true;
        } catch (Throwable e) {
            Store.event(this, "tendina non chiusa: com.system.menu.visibility=3 non mandato (" + e.getClass().getSimpleName() + ", " + why + ")");
            return false;   // 1.4.7: il log della barra non deve dire "chiusa" se non lo è
        }
    }

    /** Solo lettura: chi apre e chiude il pannello rapido (per il resoconto e per non richiuderlo per sbaglio). */
    private final android.content.BroadcastReceiver menuReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int v = i.getIntExtra("visibility", -1);
            long now = SystemClock.elapsedRealtime();
            boolean ours = v == 3 && now - ourMenuAt < 1500;
            if (v == 1 || v == 2) qsOpenAt = now;
            if (!ours && now - menuLogAt > 5000) {
                menuLogAt = now;
                Store.event(ClimaGuard.this, "pannello rapido: com.system.menu.visibility=" + v + " da un'altra app"
                        + (v == 1 ? " (alterna)" : v == 2 ? " (apri)" : v == 3 ? " (chiudi)" : ""));
            }
        }
    };
    private long menuLogAt;
    private boolean menuReceiverOn;

    /** true se il pannello rapido è stato aperto (col broadcast) da meno di 3 s. */
    boolean qsJustOpened() {
        return SystemClock.elapsedRealtime() - qsOpenAt < 3000;
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Tema.onConfigurationChanged(this);   // 2.0.2: il launcher ha scritto il tema (UiModeManager) anche a schermata chiusa
    }

    @Override
    protected void onServiceConnected() {
        L.pronto(this);   // 2.0.2: i testi servono anche senza schermata (verifiche, finestra pronta, avvisi)
        Officina.ascolta(this);   // 2.0.2: officina comune con MG4 Store
        panel = Model.sysUiPanel(this);
        hvacPkg = hvacPkg(this);
        hvacMain = hvacMain(this);
        long up = SystemClock.elapsedRealtime();
        Store.event(this, "servizio collegato · " + Model.get(this) + " · clima originale " + originalLine(this)
                + " · " + (up / 1000) + " s dall'accensione");
        instance = this;
        connectedAt = up;
        avvio("servizio collegato");   // 1.4.6: riga clima.avvio
        SbrinamentoRapido.onServiceStart(this);   // 1.4.10
        LogSend.dailyIfNeeded(this);   // 1.4.10: il log "giornaliero" del giorno prima
        Store.event(this, "verifica.aggiornamento = " + Updater.shaCheck);   // 1.5.3: una riga per avvio
        if (!timeReceiverOn) {   // 1.5.3: all'accensione l'orologio è al 2019: si ricontrolla appena l'ora è giusta
            try {
                android.content.IntentFilter tf = new android.content.IntentFilter(android.content.Intent.ACTION_TIME_CHANGED);
                tf.addAction(android.content.Intent.ACTION_TIMEZONE_CHANGED);
                tf.addAction(android.content.Intent.ACTION_DATE_CHANGED);   // mezzanotte con l'app aperta
                registerReceiver(timeReceiver, tf);
                timeReceiverOn = true;
            } catch (Throwable t) {
                Store.event(this, "log.orologio: ascolto del cambio d'ora non riuscito (" + t.getClass().getSimpleName() + ")");
            }
        }
        // 1.4.6 (issue #15): l'app davanti si legge subito, non solo dal prossimo evento di finestra
        main.post(() -> {
            String top = topPackage();
            if (top != null && !top.equals(fgPkg)) {
                avvioTop = true;
                avvio("app davanti letta al collegamento: " + top);
                foregroundChanged(top);
            }
        });
        // 1.4.2 (issue #2): appena acceso l'infotainment il SystemUI fa scendere il pannello clima. Per 40 s dopo il
        // collegamento (solo se l'infotainment è acceso da meno di 3 minuti) il pannello si chiude come col clima
        // appena cambiato; subito il collegamento al SystemUI e il controllo delle finestre già aperte.
        if (up < 180_000) {
            bootUntil = up + 40_000;
            if (panel) SysUiPanel.prepare(this);
            main.post(this::onWindows);
            main.postDelayed(this::onWindows, 1500);
        }
        // 1.3.3: se MG4 Clima è già aperta (il servizio si collega dopo), mette subito le strisce sui bordi
        if (wantedEdges != 0) edges(this, wantedEdges);
        // 1.4.1: filtro dei tasti acceso se i comandi dal joystick sono accesi (consuma solo con la schermata davanti)
        filterOn = false;
        applyFilter(Store.joystick(this) != Store.JOY_OFF);
        main.postDelayed(this::prepareCover, 25_000);
        Tema.start(this);     // 1.4.3: tema giorno/notte come il launcher (controllo ogni 20 s)
        final Context app = getApplicationContext();   // 1.4.5: riga clima.homeRescue nel log di Clima
        com.mg4.homerescue.HomeRescue.sink = (k, v) -> Store.event(app, "clima.homeRescue = " + v);
        Ritorno.bind(this);   // 1.4.4: sessione Android Auto / CarPlay (AllGo) per il ritorno alla chiusura
        Remote.start(this);   // 1.4.2: aggiornamenti e avvisi da remoto (dopo 2 minuti, poi ogni 6 ore; 2.0.4: dallo sblocco)
        // 2.0.4: allo sblocco il tema si rilegge subito dalle impostazioni di sempre (prima solo dalla memoria protetta)
        Sblocco.dopo(this, "tema riletto", () -> Tema.evaluate(app, true));
        ProjectionZone.attach(this);
        if (!panel && !menuReceiverOn) {   // 1.5.2: solo SWI69/SWI132, solo lettura
            try {
                registerReceiver(menuReceiver, new android.content.IntentFilter(MENU_ACTION));
                menuReceiverOn = true;
            } catch (Throwable t) {
                Store.event(this, "pannello rapido: ascolto non riuscito (" + t.getClass().getSimpleName() + ")");
            }
        }
        if (bg == null) {
            android.os.HandlerThread th = new android.os.HandlerThread("mg4-clima-guard");
            th.start();
            bg = new android.os.Handler(th.getLooper());
            bg.postDelayed(powerPoll, 2_000);   // 1.4.6: prima 20 s; serve subito per chiudere la tendina all'accensione
            bg.postDelayed(fgPoll, 2_000);      // 1.4.6 (issue #15)
            if (panel) bg.postDelayed(() -> SysUiPanel.prepare(this), 20_000);
        }
    }

    /** 1.5.3: ascolto del cambio d'ora (registrato in onServiceConnected, tolto in onDestroy). */
    private boolean timeReceiverOn;
    private final android.content.BroadcastReceiver timeReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context c, android.content.Intent i) {
            LogSend.dailyIfNeeded(c);
        }
    };

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        if (timeReceiverOn) {   // 1.5.3
            timeReceiverOn = false;
            try {
                unregisterReceiver(timeReceiver);
            } catch (Throwable ignored) {
            }
        }
        if (menuReceiverOn) {   // 1.5.2
            menuReceiverOn = false;
            try {
                unregisterReceiver(menuReceiver);
            } catch (Throwable ignored) {
            }
        }
        edgesOff();
        hideCover("servizio chiuso");
        ProjectionZone.hide(this, "servizio chiuso");
        filterOn = false;
        main.removeCallbacks(scadenzaTasti);   // 2.0.0
        if (bg != null) bg.removeCallbacksAndMessages(null);
        mainH.removeCallbacksAndMessages(null);   // 1.4.9: anche i controlli della tendina in attesa
        if (hvac != null) hvac.stop();
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e != null && e.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            if (panel) onWindows();
            if (Store.projectionZone(this)) ProjectionZone.onWindowsChanged(this);   // 2.0.4: barra visibile o no
            return;
        }
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (isSysUi(e.getPackageName())) {
            onSysUi(e);
            return;
        }
        // 1.4.5 (issue #9): le finestre nostre che non sono la schermata vera (zona sopra la barra, finestra pronta,
        // pannello sovrapposto) non contano come "MG4 Clima davanti". Prima la zona, appena aggiunta, faceva credere
        // al servizio che Clima fosse aperta: si toglieva da sola dopo 1 s e la tendina originale veniva richiusa.
        if (e.getPackageName() != null && getPackageName().contentEquals(e.getPackageName())) {
            CharSequence cls = e.getClassName();
            if (cls == null || !ClimaActivity.class.getName().contentEquals(cls)) return;
        }
        if (e.getPackageName() != null) foregroundChanged(e.getPackageName().toString());
        if (e.getPackageName() == null || !hvacPkg.contentEquals(e.getPackageName())) return;
        CharSequence cls = e.getClassName();
        if (cls == null || !hvacMain.contentEquals(cls)) return;   // solo la schermata principale
        // 1.3.1: istante preciso in cui la finestra originale è comparsa (ora dell'evento, in ms)
        long shownAt = System.currentTimeMillis() - Math.max(0, SystemClock.uptimeMillis() - e.getEventTime());
        // 1.3.3: anche quando l'originale si lascia, nel log l'ora in ms (per misurare il lampeggio)
        String at = " · originale comparsa alle " + Store.ms(shownAt);
        if (!Store.replace(this)) {
            Store.event(this, "app clima originale lasciata (sostituzione spenta)" + at);
            return;
        }
        if (Officina.comuneAttiva(this)) {   // 2.0.2
            Store.event(this, "app clima originale lasciata (officina comune fino al " + Officina.data(Officina.fineComune(this)) + ")" + at);
            return;
        }
        if (Store.bypassed(this)) {
            Store.event(this, "app clima originale lasciata (aperta apposta)" + at);
            return;
        }
        if (!originalKnown(this)) {
            Store.setPendingVerify(this, originalVersion(this));   // da verificare alla prossima apertura di MG4 Clima
            Store.event(this, "app clima " + originalVersion(this) + " non verificata: niente sostituzione" + at);
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (pausedUntil > now) {
            Store.event(this, "app clima originale lasciata (pausa anti-ciclo)" + at);
            return;
        }
        // 1.3.1: la stessa apertura arriva spesso con due eventi di seguito: una sola sostituzione
        if (now - lastReplaceAt < DUP_MS) {
            if (dupLogged != lastReplaceAt) {
                dupLogged = lastReplaceAt;
                Store.event(this, "app clima originale: evento doppio ignorato (" + (now - lastReplaceAt) + " ms dopo la sostituzione)");
            }
            return;
        }
        // 1.3.1: se l'originale si riapre subito dopo la sostituzione la si lascia (niente alternanza tra le due)
        if (now - lastReplaceAt < GAP_MS) {
            Store.event(this, "app clima originale riaperta " + (now - lastReplaceAt) + " ms dopo la sostituzione: lasciata");
            return;
        }
        seen.addLast(now);
        while (!seen.isEmpty() && now - seen.peekFirst() > LOOP_WINDOW_MS) seen.removeFirst();
        if (seen.size() > LOOP_MAX) {
            pausedUntil = now + LOOP_PAUSE_MS;
            seen.clear();
            Store.event(this, "sostituzione sospesa 2 minuti (l'app clima si è riaperta troppe volte)");
            return;
        }
        try {
            lastReplaceAt = now;
            Store.event(this, "app clima originale comparsa alle " + Store.ms(shownAt) + " (evento ricevuto dopo "
                    + Math.max(0, System.currentTimeMillis() - shownAt) + " ms)");
            // 1.4.0: prima la finestra pronta (già disegnata), poi la schermata vera che si apre sotto
            showCover(shownAt);
            startActivity(new Intent(this, ClimaActivity.class)
                    .putExtra(ClimaActivity.EXTRA_ORIGINAL_AT, shownAt)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
            Store.event(this, "app clima originale sostituita"
                    + (qsJustOpened() ? " (pannello rapido aperto da meno di 3 s: l'utente ha aperto il clima)" : ""));   // 1.5.2
            // 1.5.2: SWI69/SWI132, l'utente ha aperto il clima: si chiude il pannello rapido se era aperto (visibility=3)
            if (!panel) mainH.postDelayed(() -> {
                if (climaFront()) closeTendina("MG4 Clima aperta al posto del clima originale");
            }, 1000);
        } catch (Throwable t) {
            Store.event(this, "sostituzione non riuscita: " + t);
        }
    }

    // ---- chiusura con un gesto che parte dai bordi dello schermo (2.0.1) ---------------------------------------
    // Sopra e sotto la schermata ci sono le barre del sistema, che si prendono i gesti nati lì. Mentre MG4 Clima è
    // davanti il servizio mette sui bordi scelti una striscia invisibile alta pochi px (finestra di accessibilità,
    // nessun permesso in più). La striscia segue il dito fino al sollevamento e chiede a GestoChiusura se il gesto
    // chiude; se sì manda "indietro". Quando MG4 Clima esce le strisce si tolgono.

    private static volatile ClimaGuard instance;
    /** Ultimo "indietro" mandato da una striscia (per distinguere nel log lo swipe dal bordo dal tasto indietro). */
    static volatile long edgeBackAt;
    /** 2.0.1: il gesto di quell'"indietro", per la riga «chiusura: … → chiusa». */
    static volatile String edgeHow = "swipe dal bordo";
    private static boolean edgeWarned;
    /** Strisce volute dalla schermata (0 = nessuna): si mettono anche se il servizio si collega dopo (1.3.3). */
    private static volatile int wantedEdges;

    /** Il servizio di accessibilità è collegato (serve per la sostituzione, la tendina e lo swipe dal bordo). */
    static boolean connected() {
        return instance != null;
    }

    /** 2.0.0: il servizio collegato (null se non c'è), per l'area sopra la barra. */
    static ClimaGuard instance() {
        return instance;
    }
    /** Altezza delle strisce sui bordi, in px. */
    private static final int STRISCIA_PX = 12;
    private android.view.View edgeTop, edgeBottom;

    /** Accende (mode 1 = bordo basso, 2 = bordo alto, 3 = entrambi) o spegne (0) le strisce. Dal thread principale. */
    static void edges(Context c, int mode) {
        wantedEdges = mode;
        ClimaGuard g = instance;
        if (g == null) {
            if (mode != 0 && !edgeWarned) {
                edgeWarned = true;
                Store.event(c, "chiusura dal bordo non disponibile: servizio di accessibilità non collegato");
            }
            return;
        }
        g.edgesOff();
        if (mode == 0) return;
        try {
            if ((mode & GestoChiusura.STRISCIA_BASSO) != 0) g.edgeBottom = g.edge(false);
            if ((mode & GestoChiusura.STRISCIA_ALTO) != 0) g.edgeTop = g.edge(true);
        } catch (Throwable t) {
            Store.event(c, "chiusura dal bordo: strisce non aggiunte " + t);
            g.edgesOff();
        }
    }

    private android.view.View edge(final boolean top) {
        android.view.WindowManager wm = (android.view.WindowManager) getSystemService(WINDOW_SERVICE);
        android.view.WindowManager.LayoutParams lp = new android.view.WindowManager.LayoutParams(
                android.view.WindowManager.LayoutParams.MATCH_PARENT, STRISCIA_PX,
                android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        lp.gravity = (top ? android.view.Gravity.TOP : android.view.Gravity.BOTTOM) | android.view.Gravity.LEFT;
        lp.setTitle("MG4 Clima bordo " + (top ? "alto" : "basso"));
        android.view.View v = new Striscia(this, top ? GestoChiusura.BORDO_ALTO : GestoChiusura.BORDO_BASSO);
        wm.addView(v, lp);
        return v;
    }

    /** Striscia invisibile su un bordo: segue il dito e al sollevamento decide con GestoChiusura. */
    private static final class Striscia extends android.view.View {
        private final ClimaGuard g;
        private final int bordo;
        private float daY;
        private android.view.VelocityTracker velocita;

        Striscia(ClimaGuard g, int bordo) {
            super(g);
            this.g = g;
            this.bordo = bordo;
        }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    daY = e.getRawY();
                    if (velocita == null) velocita = android.view.VelocityTracker.obtain();
                    velocita.clear();
                    velocita.addMovement(e);
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    if (velocita != null) velocita.addMovement(e);
                    break;
                case android.view.MotionEvent.ACTION_UP:
                    if (velocita == null) break;
                    velocita.addMovement(e);
                    velocita.computeCurrentVelocity(1000,
                            android.view.ViewConfiguration.get(getContext()).getScaledMaximumFlingVelocity());
                    g.gestoSulBordo(bordo, e.getRawY() - daY, velocita.getYVelocity(e.getPointerId(0)));
                    break;
                default:
                    break;
            }
            return true;   // la striscia tiene per sé i tocchi nati sul bordo, come prima
        }

        @Override
        protected void onDetachedFromWindow() {
            if (velocita != null) {
                velocita.recycle();
                velocita = null;
            }
            super.onDetachedFromWindow();
        }
    }

    /** Fine di un gesto nato su una striscia: se chiude manda "indietro" (o chiude la schermata direttamente). */
    private void gestoSulBordo(int bordo, float dy, float vy) {
        String come = GestoChiusura.descrizione(bordo, dy, vy);
        if (!GestoChiusura.chiude(bordo, Store.swipeMode(this), 0, dy, vy)) {
            if (GestoChiusura.daScrivere(0, dy)) Store.event(this, "chiusura: " + come + " non riconosciuto");
            return;
        }
        Verifiche.swipeRiconosciuto(come);
        edgeHow = come;
        edgeBackAt = SystemClock.elapsedRealtime();
        boolean mandato = performGlobalAction(GLOBAL_ACTION_BACK);
        Store.event(this, "chiusura: " + come + " → indietro " + (mandato ? "mandato" : "non riuscito"));
        if (mandato) return;
        // 1.4.7: niente intent HOME: si chiude la schermata come con il tasto indietro
        boolean chiusa = ClimaActivity.closeFront(come);
        if (!chiusa) edgeBackAt = 0;
        Store.event(this, "chiusura: " + come + " → " + (chiusa ? "chiusa direttamente" : "schermata non davanti"));
    }

    private void edgesOff() {
        android.view.WindowManager wm = (android.view.WindowManager) getSystemService(WINDOW_SERVICE);
        for (android.view.View v : new android.view.View[]{edgeTop, edgeBottom}) {
            if (v == null) continue;
            try {
                wm.removeView(v);
            } catch (Throwable ignored) {
            }
        }
        edgeTop = edgeBottom = null;
    }


    // ---- tasti del volante: chi li riceve (KeyListener), filtro acceso/spento secondo «Comandi dal joystick»,
    // righe di diagnostica (tasti visti, altre app che filtrano i tasti). La decisione su ogni tasto è più sotto, in
    // onKeyEvent, che passa da TastiVolante. ----------------------------------------------------------------------

    /** Chi riceve i tasti mentre la schermata è aperta. true = il tasto è di MG4 Clima. */
    interface KeyListener {
        boolean onFilterKey(int keyCode, int scanCode, boolean down, int repeat);
    }

    private static volatile KeyListener keyListener;
    private static volatile boolean filterOn;
    private static int unknownLogged;

    /** 1.4.2: stato del clima letto ora (thread di sfondo; null se il servizio non è collegato). */
    static HvacClient.State readState() {
        ClimaGuard g = instance;
        if (g == null || g.hvac == null) return null;
        return g.hvac.readNow();
    }

    static boolean keyFilterOn() {
        return filterOn;
    }

    // ---- 1.4.2: tasti visti dal filtro (diagnostica) e app che possono prendere gli stessi tasti --------------------
    private static final java.util.ArrayDeque<String> seenKeys = new java.util.ArrayDeque<>();
    private static int seenCount;

    /** Ultimi tasti visti dal filtro con la schermata aperta: keycode, scancode, sorgente, dispositivo. */
    private static void seen(android.view.KeyEvent e) {
        try {
            seenCount++;
            android.view.InputDevice d = e.getDevice();
            String line = Store.ms(System.currentTimeMillis()) + " keycode " + e.getKeyCode() + " scancode " + e.getScanCode()
                    + " sorgente 0x" + Integer.toHexString(e.getSource()) + " dispositivo " + e.getDeviceId()
                    + (d != null ? " \"" + d.getName() + "\"" : "");
            synchronized (seenKeys) {
                seenKeys.addFirst(line);
                while (seenKeys.size() > 12) seenKeys.removeLast();
            }
        } catch (Throwable ignored) {
        }
    }

    /** Riga joystick.tasti del filtro per la diagnostica. */
    static String seenText() {
        synchronized (seenKeys) {
            if (seenKeys.isEmpty()) return "nessun tasto visto con la schermata aperta";
            return seenCount + " tasti visti, ultimi: " + String.join(" | ", seenKeys);
        }
    }

    /** App note che possono prendere i tasti del volante prima di noi o insieme a noi. */
    private static final String[] KNOWN_CONFLICTS = {"com.mg4.control", "com.mg4.control.offline", "com.shihab.diplay"};

    /**
     * 1.4.2: app che possono prendere gli stessi tasti: le app note (anche solo installate con il servizio attivo) e
     * gli altri servizi di accessibilità con il filtro dei tasti. Nome visibile e pacchetto; "" se nessuna.
     */
    static String conflictApps(Context c) {
        java.util.LinkedHashSet<String> pk = new java.util.LinkedHashSet<>();
        try {
            android.view.accessibility.AccessibilityManager am =
                    (android.view.accessibility.AccessibilityManager) c.getSystemService(ACCESSIBILITY_SERVICE);
            for (android.accessibilityservice.AccessibilityServiceInfo i : am.getEnabledAccessibilityServiceList(
                    android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
                if (i == null || i.getResolveInfo() == null || i.getResolveInfo().serviceInfo == null) continue;
                String p = i.getResolveInfo().serviceInfo.packageName;
                if (c.getPackageName().equals(p)) continue;
                boolean known = java.util.Arrays.asList(KNOWN_CONFLICTS).contains(p);
                boolean filters = (i.getCapabilities() & android.accessibilityservice.AccessibilityServiceInfo.CAPABILITY_CAN_REQUEST_FILTER_KEY_EVENTS) != 0;
                if (known || filters) pk.add(p);
            }
        } catch (Throwable ignored) {
        }
        StringBuilder sb = new StringBuilder();
        for (String p : pk) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(appName(c, p)).append(" (").append(p).append(')');
        }
        return sb.toString();
    }

    static String appName(Context c, String pkg) {
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable t) {
            return pkg;
        }
    }

    /** Chi riceve i tasti: la schermata in onResume, null in onPause. Il filtro non si spegne. */
    static void keyListener(KeyListener l) {
        keyListener = l;
    }

    /**
     * Accende o spegne il filtro secondo l'impostazione "Comandi dal joystick" (all'avvio, quando cambia e a ogni
     * apertura della schermata). 1.4.2: controlla il flag vero del servizio, non solo la nostra variabile: se il
     * sistema l'ha perso (riavvio del servizio, aggiornamento) lo rimette e lo scrive nel log.
     */
    static void refreshFilter(Context c) {
        ClimaGuard g = instance;
        if (g != null) g.applyFilter(Store.joystick(c) != Store.JOY_OFF);
    }

    /** 1.4.2: il flag FLAG_REQUEST_FILTER_KEY_EVENTS è davvero acceso nel servizio collegato (riletto dal sistema). */
    static boolean filterVerified() {
        ClimaGuard g = instance;
        if (g == null) return false;
        try {
            android.accessibilityservice.AccessibilityServiceInfo i = g.getServiceInfo();
            return i != null && (i.flags & android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private void applyFilter(boolean on) {
        if (on == filterOn && on == filterVerified()) return;
        if (on == filterOn) Store.event(this, "joystick: flag del filtro dei tasti perso dal sistema, lo rimetto");
        try {
            android.accessibilityservice.AccessibilityServiceInfo i = getServiceInfo();
            if (i == null) return;
            if (on) i.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            else i.flags &= ~android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(i);
            filterOn = on;
            boolean really = filterVerified();
            Store.event(this, "joystick: filtro dei tasti " + (on ? "acceso (consuma solo con MG4 Clima in primo piano)" : "spento")
                    + " · flag nel servizio: " + (really ? "sì" : "no") + otherFilters(this));
        } catch (Throwable t) {
            filterOn = false;
            Store.event(this, "joystick: filtro dei tasti non " + (on ? "acceso " : "spento ") + t);
        }
    }

    /**
     * Altri servizi di accessibilità attivi che possono filtrare i tasti (es. MG4 Control): se riprogrammano gli stessi
     * tasti del joystick, quello che li vede prima se li prende. "" se non ce ne sono.
     */
    static String otherFilters(Context c) {
        String o = conflictApps(c);
        return o.isEmpty() ? "" : " · altri servizi che possono prendere i tasti: " + o;
    }

    // ---- 2.0.0: tasti del volante, ponte tra Android e TastiVolante -------------------------------------------------
    // Qui si decide soltanto: la risposta al sistema parte subito. Le righe di diagnostica (seen, tasto non associato,
    // errori) si scrivono subito dopo, dal thread principale. Qualsiasi errore nostro → il tasto va al sistema.

    /** Pressioni dei tasti del volante (anche per la verifica.volante). */
    static final TastiVolante TASTI = new TastiVolante();

    @Override
    protected boolean onKeyEvent(android.view.KeyEvent e) {
        boolean vuole = false, errore = false;
        int fase = -1;
        try {
            int a = e.getAction();
            fase = a == android.view.KeyEvent.ACTION_UP ? TastiVolante.FINE
                    : a == android.view.KeyEvent.ACTION_DOWN
                    ? (e.getRepeatCount() == 0 ? TastiVolante.INIZIO : TastiVolante.RIPETIZIONE) : -1;
            if (fase < 0) return false;
            int code = e.getKeyCode();
            long k = TastiVolante.chiave(e.getDeviceId(), code);
            fase = TASTI.fase(k, fase, e.getEventTime());   // ripetizioni del volante che arrivano come nuovi "giù"
            KeyListener l = keyListener;
            if (fase == TastiVolante.INIZIO && l != null && ClimaActivity.resumed) {
                try {
                    vuole = l.onFilterKey(code, e.getScanCode(), true, 0);
                } catch (Throwable t) {
                    errore = true;
                    TASTI.errore();
                    dopo("joystick: errore della schermata sul tasto " + code + " (" + t.getClass().getSimpleName() + "): lasciato al sistema");
                }
            }
            TastiVolante.Esito r = TASTI.tasto(k, fase, e.getEventTime(), vuole);
            if (r.avvisa && l != null) {
                try {
                    l.onFilterKey(code, e.getScanCode(), false, 0);
                } catch (Throwable t) {
                    TASTI.errore();
                    dopo("joystick: errore della schermata alla fine del tasto " + code + " (" + t.getClass().getSimpleName() + ")");
                }
            }
            if (r.consuma && fase == TastiVolante.INIZIO) {
                main.removeCallbacks(scadenzaTasti);
                main.postDelayed(scadenzaTasti, TastiVolante.SCADENZA_MS + 500);
            }
            return r.consuma;
        } catch (Throwable t) {
            TASTI.errore();
            dopo("joystick: errore nel filtro dei tasti (" + t.getClass().getSimpleName() + "): tasto lasciato al sistema");
            return false;
        } finally {
            if (fase == TastiVolante.INIZIO && keyListener != null && ClimaActivity.resumed) diagnostica(e, vuole, errore);
        }
    }

    /** Righe seen() e "tasto non associato", scritte dopo la risposta al sistema. Un errore qui non tocca il tasto. */
    private void diagnostica(android.view.KeyEvent e, boolean associato, boolean errore) {
        try {
            final android.view.KeyEvent copia = new android.view.KeyEvent(e);
            main.post(() -> {
                seen(copia);
                if (!associato && !errore && unknownLogged < 15 && Store.joystick(this) != Store.JOY_OFF) {
                    unknownLogged++;
                    Store.event(this, "joystick: tasto non associato keycode " + copia.getKeyCode() + " scancode "
                            + copia.getScanCode() + " con la schermata aperta: lasciato al sistema");
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** Riga di log scritta dopo la risposta al sistema. */
    private void dopo(String riga) {
        main.post(() -> Store.event(this, riga));
    }

    /** Pressioni di MG4 Clima rimaste senza fine: si chiudono e la schermata viene avvisata come per un rilascio. */
    private final Runnable scadenzaTasti = new Runnable() {
        @Override
        public void run() {
            for (long k : TASTI.scadute(SystemClock.uptimeMillis())) {
                int code = TastiVolante.codice(k);
                KeyListener l = keyListener;
                try {
                    if (l != null) l.onFilterKey(code, 0, false, 0);
                } catch (Throwable t) {
                    TASTI.errore();
                }
                Store.event(ClimaGuard.this, "joystick: tasto " + code + " senza rilascio da " + TastiVolante.SCADENZA_MS / 1000
                        + " s: pressione chiusa da MG4 Clima");
            }
            if (TASTI.aperte()) main.postDelayed(this, TastiVolante.SCADENZA_MS / 2);
        }
    };

    // ---- 1.4.0: finestra pronta contro il lampeggio dell'app originale ---------------------------------------------
    // L'avviso arriva ~60 ms dopo la comparsa dell'originale, ma la schermata vera ne impiega 350–1100 per aprirsi.
    // Il servizio tiene pronta una ClimaView (stesse impostazioni, ultimo stato letto) e la mette subito sopra, come
    // finestra di accessibilità che non riceve tocchi, nella stessa posizione della schermata. Si toglie appena la
    // schermata vera è disegnata, se davanti va un'altra app o al più tardi dopo 3 s. L'app originale non si tocca.

    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    private ClimaView coverView;
    private android.view.View cover;
    private long coverAt, coverOriginalAt;
    /** Ultimo stato letto dalla schermata (stesso processo): la finestra pronta parte da qui. */
    static volatile HvacClient.State lastState;

    private void prepareCover() {
        if (coverView != null || !Store.quickCover(this)) return;
        try {
            L.init(this, Store.language(this));
            ClimaView v = new ClimaView(this);
            v.setAnimated(false);
            // un disegno a vuoto subito: carica immagini e caratteri, così all'apertura il primo disegno è veloce
            int[] r = Store.screenRect(this);
            int w = r != null ? r[2] : 1920, h = r != null ? r[3] : 720;
            v.setDashStyle(Store.dashStyle(this));
            v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            v.draw(new android.graphics.Canvas(b));
            b.recycle();
            coverView = v;
        } catch (Throwable t) {
            Store.event(this, "finestra pronta non preparata: " + t);
        }
    }

    private void showCover(long originalAt) {
        if (!Store.quickCover(this)) return;
        int[] r = Store.screenRect(this);
        if (r == null) {
            Store.event(this, "finestra pronta: misura della schermata non ancora nota (la prossima volta sì)");
            return;
        }
        try {
            prepareCover();
            ClimaView v = coverView;
            if (v == null) return;
            hideCover(null);
            v.setRightHand(Store.rightHand(this));
            v.setControlsRight(Store.controlsRight(this));   // 1.4.9
            v.setDashStyle(Store.dashStyle(this));
            v.setDefrostTiles(Store.defrostTiles(this));
            v.setShowLabels(Store.showLabels(this));
            v.theme();
            HvacClient.State st = lastState;
            if (st != null) v.setState(st);
            android.view.WindowManager wm = (android.view.WindowManager) getSystemService(WINDOW_SERVICE);
            android.view.WindowManager.LayoutParams lp = new android.view.WindowManager.LayoutParams(r[2], r[3],
                    android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                            | android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.graphics.PixelFormat.OPAQUE);
            lp.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
            lp.x = r[0];
            lp.y = r[1];
            lp.windowAnimations = 0;
            lp.setTitle("MG4 Clima finestra pronta");
            wm.addView(v, lp);
            cover = v;
            coverAt = System.currentTimeMillis();
            coverOriginalAt = originalAt;
            Store.event(this, "finestra pronta mostrata alle " + Store.ms(coverAt) + " (+" + Math.max(0, coverAt - originalAt)
                    + " ms dalla comparsa dell'originale)");
            main.postDelayed(coverTimeout, 3000);
            // stato aggiornato appena letto (in background), così la finestra pronta mostra quello attuale
            if (bg != null && hvac != null) bg.post(() -> {
                try {
                    HvacClient.State s2 = hvac.readNow();
                    if (s2 != null && s2.connected) main.post(() -> {
                        if (cover != null) coverView.setState(s2);
                    });
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable t) {
            cover = null;
            Store.event(this, "finestra pronta non mostrata: " + t);
        }
    }

    private final Runnable coverTimeout = () -> hideCover("dopo 3 s");

    /** La schermata vera è sullo schermo: si toglie la finestra pronta (dopo un fotogramma, così non si vede il buco). */
    static void screenReady() {
        ClimaGuard g = instance;
        if (g == null || g.cover == null) return;
        g.main.postDelayed(() -> g.hideCover("schermata vera aperta"), 60);
    }

    private void hideCover(String why) {
        main.removeCallbacks(coverTimeout);
        android.view.View v = cover;
        cover = null;
        if (v == null) return;
        try {
            ((android.view.WindowManager) getSystemService(WINDOW_SERVICE)).removeView(v);
        } catch (Throwable ignored) {
        }
        if (why != null) {
            long now = System.currentTimeMillis();
            Store.event(this, "finestra pronta tolta (" + why + ") dopo " + (now - coverAt) + " ms · originale coperta da +"
                    + Math.max(0, coverAt - coverOriginalAt) + " ms");
        }
    }

    @Override
    public void onInterrupt() {
    }
}