// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Schermata MG4 Clima (una sola app per SWI68, SWI69, SWI132 e SWI133, il modello si riconosce da solo): mostra lo
 * stato reale del clima e i tasti comandano l'auto come l'app originale. Dalle impostazioni: apertura del clima,
 * chiusura del pannello clima di sistema, aggiornamenti, modello, clima originale, test automatico e diagnostica.
 */
public final class ClimaActivity extends Activity {
    private static final int IMMERSIVE = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
    private static final long BYPASS_MS = 2 * 60_000L;
    private static final String SETTINGS = "impostazioni", DIAG = "diagnostica";
    /** Istante (ora, ms) in cui è comparsa l'app clima originale sostituita (1.3.1, per misurare il lampeggio). */
    static final String EXTRA_ORIGINAL_AT = "com.mg4.clima.ORIGINALE_AT";
    private long originalAt;

    private ClimaView view;
    private TextView banner;
    private boolean testRunning;
    private long lastSend;
    private HvacClient client;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        overridePendingTransition(0, 0);   // 1.3.1: senza animazione, copre subito l'app originale
        if (Store.fresh(this)) {   // prima installazione: niente "Novità"
            Store.setNewsSeen(this, BuildInfo.code(this));
            Verifiche.novita = Verifiche.OK + " non mostrata: " + NovitaRegole.PRIMA;
        }
        L.init(this, Store.language(this));
        // 1.3.1: modello scelto a mano uguale a quello che dice il nome del software → si torna al riconoscimento automatico
        if (Model.manual(this) && Store.model(this).equals(Model.fromSoftware())) {
            Store.setModel(this, "");
            Store.event(this, "modello " + Model.fromSoftware() + " riconosciuto dal software " + Model.software() + ": torna automatico");
        }
        getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
        view = new ClimaView(this);
        view.setRightHand(Store.rightHand(this));
        view.setControlsRight(Store.controlsRight(this));   // 1.4.9 (issue #18)
        view.setAnimated(Store.animatedAir(this));
        view.setDashStyle(Store.dashStyle(this));
        view.setDefrostTiles(Store.defrostTiles(this));
        view.setShowLabels(Store.showLabels(this));
        view.setListener(this::onTap);
        root = new FrameLayout(this);
        root.addView(view);
        banner = new TextView(this);
        banner.setTextSize(22);
        bannerColors();   // 1.4.3: panel/text della palette (prima blu fisso)
        banner.setPadding(40, 18, 40, 18);
        banner.setVisibility(View.GONE);
        root.addView(banner, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        setContentView(root);
        client = new HvacClient(this);
        cmd = new Comandi(this, client, this::toast, this::openOriginal);   // 1.4.5
        joy = new Joystick(this, new Joystick.Listener() {
            @Override
            public void onKey(int code, boolean down, boolean lp, boolean consumed) {
                h.post(() -> {
                    armAutoClose();   // 1.4.4: ogni tasto del joystick fa ripartire il conteggio
                    onWheelKey(code, down, lp, consumed);
                });
            }

            @Override
            public void onSystemKey(int sysCode, boolean down) {
                h.post(() -> onSysKey(sysCode, down));
            }
        });
        joy.onDecided = () -> {   // 1.4.2: esclusiva non possibile → i comandi restano (col broadcast), con l'avviso
            if (Store.joystick(this) != Store.JOY_OFF) toastLong(L.s(R.string.a_joy_shared));
        };
        // al primo avvio dopo l'installazione attiva la sostituzione dell'app clima
        ClimaGuard.ensureEnabled(this);
        if (ClimaGuard.hasOriginalApp(this) && !ClimaGuard.originalKnown(this)) {
            toastLong(L.f(R.string.a_original_unverified, ClimaGuard.originalVersion(this)));
        }
        Store.event(this, "schermata aperta · " + Model.get(this) + (Model.manual(this) ? " (scelto a mano)" : ""));
        fromGuard(getIntent());
        opened(getIntent());
        fromLauncher(getIntent());
    }

    /** 1.4.4: da dove è stata aperta (zona sopra la barra, oppure l'app che c'era davanti): lì si torna alla chiusura. */
    private void opened(Intent i) {
        String z = i == null ? null : i.getStringExtra(Ritorno.EXTRA_FROM);
        if (z != null) {
            Ritorno.onOpen(this, z, "barra");
            return;
        }
        // 1.4.7: pacchetto del chiamante, se Android lo dice; altrimenti l'app che c'era davanti
        String caller = null;
        try {
            android.net.Uri ref = getReferrer();
            if (ref != null && "android-app".equals(ref.getScheme())) caller = ref.getHost();
        } catch (Throwable ignored) {
        }
        if (caller != null && caller.equals(getPackageName())) caller = null;
        Ritorno.onOpen(this, caller != null ? caller : ClimaGuard.lastOther,
                originalAt > 0 ? "al posto del clima originale" : caller != null ? "chiamante" : "app davanti prima");
    }

    // ---- 1.4.4: chiusura automatica dopo N secondi senza tocchi né tasti del joystick (issue #11) ----------------
    private final Runnable autoCloseR = () -> {
        if (!resumed) return;
        if (testRunning) {   // durante il test o la verifica non si chiude
            armAutoClose();
            return;
        }
        close("chiusura automatica dopo " + Store.autoClose(this) + " s senza tocchi");
    };

    private void armAutoClose() {
        h.removeCallbacks(autoCloseR);
        int sec = Store.autoClose(this);
        if (sec > 0 && resumed) h.postDelayed(autoCloseR, sec * 1000L);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        overridePendingTransition(0, 0);
        fromGuard(i);
        opened(i);
        fromLauncher(i);
    }

    /** Aperta al posto dell'app clima originale: si ricorda quando è comparsa l'originale (1.3.1). */
    private void fromGuard(Intent i) {
        long at = i == null ? 0 : i.getLongExtra(EXTRA_ORIGINAL_AT, 0);
        if (at > 0) originalAt = at;
    }

    /** 1.3.1: la nostra è davvero sullo schermo: nel log quanto è rimasta visibile l'originale. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // 1.4.0: posizione e misura della schermata (per la finestra pronta) e via la finestra pronta
            int[] loc = new int[2];
            View d = getWindow().getDecorView();
            d.getLocationOnScreen(loc);
            Store.setScreenRect(this, loc[0], loc[1], d.getWidth(), d.getHeight());
            ClimaGuard.screenReady();
        }
        if (!hasFocus || originalAt <= 0) return;
        long now = System.currentTimeMillis();
        Store.event(this, "MG4 Clima aperta alle " + Store.ms(now) + " · originale comparsa alle " + Store.ms(originalAt)
                + " (+" + Math.max(0, now - originalAt) + " ms)");
        originalAt = 0;
    }

    /** Aperta dal launcher MG4: con la sostituzione spenta si va al clima originale. */
    private void fromLauncher(Intent i) {
        if (i != null && "com.mg4.clima.APRI".equals(i.getAction()) && !Store.replace(this)) openOriginal();
    }

    @Override
    protected void onStart() {
        Tema.listener = this::applyTheme;   // 1.4.3, 2.0.2: il tema cambia anche con la schermata aperta o in secondo piano
        super.onStart();
        client.start(this::onState);
        h.post(clock);
        LogSend.dailyIfNeeded(this);   // 1.4.10
    }

    @Override
    protected void onStop() {
        Tema.listener = null;   // 2.0.2: fino a qui la schermata si vede e segue il tema (anche dietro un'altra finestra)
        resumed = false;   // 1.4.5: anche se onPause non bastasse
        h.removeCallbacks(newsR);   // 2.0.2
        // diagnostica nei log quando si esce (se ci sono eventi nuovi, al massimo ogni 2 minuti)
        // 1.4.10: solo se c'è un fatto da guardare (errore, ✗, novità, sostituzione); altrimenti il log giornaliero
        if (Store.unsent() && System.currentTimeMillis() - lastSend > 120_000) {
            if (Store.notableUnsent()) lastSend = System.currentTimeMillis();
            LogSend.onExit(this);
        }
        client.stop();
        h.removeCallbacks(clock);
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        h.postDelayed(this::maybeAskVerify, 2500);
        if (L.init(this, Store.language(this))) view.invalidate();   // lingua dell'auto cambiata
        getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
        if (Store.closeShade(this)) {
            shadeBlock(true);
            if (Model.sysUiPanel(this)) SysUiPanel.prepare(this);
        }
        edges();
        Tema.start(this);   // 2.0.2: anche se il servizio non fosse partito
        // 2.0.2: all'apertura già col tema del launcher (senza launcher resta la conferma di 60 s di prima)
        Tema.evaluate(getApplicationContext(), Tema.launcherPresente(this));
        applyTheme();
        resumed = true;
        front = new java.lang.ref.WeakReference<>(this);   // 1.4.7
        aperta(true, "onResume");   // 1.4.5
        armAutoClose();   // 1.4.4
        filterCodes.clear();
        joy.register();   // 1.3.3: tasti del volante solo con la schermata aperta e in primo piano
        // 1.4.0: tasti in esclusiva (filtro dell'accessibilità) solo con la schermata in primo piano e il joystick acceso
        // 1.4.1: il filtro resta acceso nel servizio; la schermata in primo piano riceve (e fa consumare) i tasti
        ClimaGuard.keyListener(this::onFilterKey);
        ClimaGuard.refreshFilter(this);   // 1.4.2: controlla che il flag del filtro sia davvero acceso
        h.removeCallbacks(newsR);
        h.postDelayed(newsR, 1500);
        h.postDelayed(this::maybeRemote, 3000);   // 1.4.2: avvisi da remoto e versione nuova
        Updater.askListener = this::maybeAskData;   // 1.5.0: domanda della connessione dati
        h.postDelayed(this::maybeAskData, 1000);
    }

    /**
     * 1.4.0: la schermata è in primo piano (il filtro dei tasti consuma solo in questo caso).
     * 1.4.5: vero solo tra onResume e onPause/onStop; non si salva mai, così non può restare acceso. Per "MG4 Clima
     * aperta" serve anche la conferma del servizio di accessibilità ({@link ClimaGuard#climaFront()}).
     */
    static volatile boolean resumed;
    /** 1.4.7: la schermata in primo piano, per chiuderla dal gesto sul bordo se l'indietro di sistema non va. */
    private static volatile java.lang.ref.WeakReference<ClimaActivity> front;

    /** 1.4.9 (Verifiche): schermata in primo piano, null se non c'è. */
    static ClimaActivity current() {
        java.lang.ref.WeakReference<ClimaActivity> w = front;
        return w == null ? null : w.get();
    }

    ClimaView climaView() {
        return view;
    }

    HvacClient hvac() {
        return client;
    }

    /** 1.4.7: chiude la schermata in primo piano come il tasto indietro (mai l'intent HOME). false = non c'era. */
    static boolean closeFront(String how) {
        java.lang.ref.WeakReference<ClimaActivity> w = front;
        ClimaActivity a = w == null ? null : w.get();
        if (a == null || !resumed || a.isFinishing()) return false;
        a.h.post(() -> {
            if (!a.isFinishing()) a.close(how);
        });
        return true;
    }
    /** 1.4.5: motivo della prossima chiusura (chiusura automatica, ritorno…), per la riga clima.aperta. */
    private static volatile String closing;
    private static volatile String apertaState = "no (mai aperta in questa accensione)";

    /** 1.4.5: riga clima.aperta = sì/no con il motivo (log a ogni cambio). */
    private void aperta(boolean on, String why) {
        String c = closing;
        String line = (on ? "sì" : "no") + " (" + why + (!on && c != null ? " · " + c : "") + ")";
        if (!on) closing = null;
        if (line.equals(apertaState)) return;
        apertaState = line;
        Store.event(this, "clima.aperta = " + line);
    }

    static String apertaText() {
        return apertaState;
    }

    /** Strisce sui bordi per lo swipe dal bordo, solo mentre MG4 Clima è in primo piano (1.3.1). */
    private void edges() {
        int m = Store.swipeMode(this);
        ClimaGuard.edges(this, GestoChiusura.strisce(m));
        // 1.3.3: se dopo qualche secondo il servizio di accessibilità non si è collegato, lo si dice una volta
        if (m != Store.SWIPE_OFF && !a11yWarned) h.postDelayed(() -> {
            if (a11yWarned || ClimaGuard.connected() || isFinishing()) return;
            a11yWarned = true;
            Store.event(this, "avviso: servizio di accessibilità non collegato (mostrato all'utente)");
            toastLong(L.s(R.string.a_a11y_off));
        }, 6000);
    }

    private static boolean a11yWarned;

    /** L'ora sul quadro strumenti stilizzato. */
    private final Runnable clock = new Runnable() {
        @Override
        public void run() {
            view.invalidate();
            h.postDelayed(this, 30_000);
        }
    };

    private void onTap(String id) {
        if ("chiudi".equals(id)) {
            close("tasto chiudi");
            return;
        }
        if ("fuori".equals(id)) {
            close("tocco fuori dal pannello");
            return;
        }
        if (testRunning) {
            toast(L.s(R.string.a_test_running));
            return;
        }
        if ("impostazioni".equals(id)) {
            settings();
            return;
        }
        command(id);
    }

    // ---------------------------------------------------------------------------------- comandi

    private HvacClient.State last = new HvacClient.State();
    /** 1.4.5: logica dei comandi in {@link Comandi}, la stessa del pannello sovrapposto (Android Auto/CarPlay). */
    private Comandi cmd;

    private void onState(HvacClient.State s) {
        last = s;
        ClimaGuard.lastState = s;   // 1.4.0: per la finestra pronta
        cmd.onState(s);
        view.setState(s);
    }

    private void command(String id) {
        cmd.command(id);
    }

    private void send(String what, int code, Integer arg) {
        cmd.send(what, code, arg);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void toastLong(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }


    private long lastOriginalAt;

    /** Clima originale: app clima (SWI68, SWI69, SWI132) o pannello del SystemUI (SWI133). */
    private void openOriginal() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastOriginalAt < 3000) return;   // niente rimbalzi tra MG4 Clima e il clima originale
        lastOriginalAt = now;
        Store.bypass(this, BYPASS_MS);
        try {
            if (ClimaGuard.hasOriginalApp(this)) {
                startActivity(new Intent(Intent.ACTION_MAIN)
                        .setComponent(new ComponentName(ClimaGuard.hvacPkg(this), ClimaGuard.hvacMain(this)))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                finish();
            } else {
                SysUiPanel.open(this);
                moveTaskToBack(true);
            }
        } catch (Throwable e) {
            toast(L.s(R.string.a_original_missing));
        }
    }

    // ---------------------------------------------------------------------------------- impostazioni

    private Sheet sheet;
    private FrameLayout root;
    private String currentSheet = "";
    private boolean updateChecked;
    private TextView updText;

    private boolean settingsShowing() {
        return sheet != null && sheet.showing() && SETTINGS.equals(currentSheet);
    }

    private void settings() {
        if (sheet == null) sheet = new Sheet(this, root, view);
        String model = Model.get(this);
        boolean panelModel = Model.sysUiPanel(this), app = ClimaGuard.hasOriginalApp(this);
        Sheet s = sheet.open(L.s(R.string.s_title), "MG4 Clima " + BuildInfo.version(this) + " · " + Model.label(model));
        currentSheet = SETTINGS;

        // ---- schermata
        s.label(L.s(R.string.s_screen));
        LinearLayout c0 = s.card();
        boolean rh = Store.rightHand(this);
        s.row(c0, L.s(R.string.s_side), L.s(R.string.s_side_sub),
                s.choices(new String[]{L.s(R.string.s_left), L.s(R.string.s_right)}, rh ? 1 : 0, i -> {
                    if ((i == 1) == rh) return;
                    Store.setRightHand(this, i == 1);
                    applySides("guida cambiata");
                    settings();
                }), false);
        // 1.4.9 (issue #18): lato dei comandi, separato dal disegno
        int side = Store.controlsSide(this);
        s.row(c0, L.s(R.string.s_ctrl_side), L.s(R.string.s_ctrl_side_sub),
                s.choices(new String[]{L.s(R.string.s_ctrl_follow), L.s(R.string.s_left), L.s(R.string.s_right)}, side, i -> {
                    if (i == side) return;
                    Store.setControlsSide(this, i);
                    applySides("lato dei comandi cambiato");
                    settings();
                }), false);
        int ds = Store.dashStyle(this);
        s.row(c0, L.s(R.string.s_dash), L.s(R.string.s_dash_sub),
                s.choices(new String[]{L.s(R.string.s_dash_drawn), L.s(R.string.s_dash_photo)}, ds == Store.STYLE_PHOTO ? 1 : 0, i -> {
                    int st = i == 1 ? Store.STYLE_PHOTO : Store.STYLE_DRAWN;
                    Store.setDashStyle(this, st);
                    view.setDashStyle(st);
                    Store.event(this, "cruscotto " + (i == 1 ? "realistico" : "disegnato"));
                    settings();
                }), false);
        // 1.4.6 (issue #13): tema Automatico (come il launcher MG4 / il sistema) / Chiaro / Scuro
        // 2.0.2: con MG4 Launcher il tema lo decide il launcher: qui solo una riga che lo dice (la scelta resta salvata)
        if (Tema.seguoLauncher(this))   // 2.0.3: chiave mg4_tema (o launcher vecchio): una riga sola, la scelta resta salvata
            s.row(c0, L.s(R.string.s_theme), L.s(R.string.s_theme_launcher), null, false);
        else s.row(c0, L.s(R.string.s_theme), L.s(R.string.s_theme_sub),
                s.choices(new String[]{L.s(R.string.s_theme_auto), L.s(R.string.s_theme_light), L.s(R.string.s_theme_dark)},
                        Store.themeMode(this), i -> {
                            Store.setThemeMode(this, i);
                            Store.event(this, "tema scelto: " + (i == 0 ? "automatico" : i == 1 ? "chiaro" : "scuro"));
                            Tema.evaluate(getApplicationContext(), true);
                            applyTheme();
                            settings();
                        }), false);
        s.row(c0, L.s(R.string.s_anim), L.s(R.string.s_anim_sub),
                s.toggle(Store.animatedAir(this), v -> {
                    Store.setAnimatedAir(this, v);
                    view.setAnimated(v);
                    Store.event(this, "aria animata " + (v ? "accesa" : "spenta"));
                }), false);
        s.row(c0, L.s(R.string.s_labels), L.s(R.string.s_labels_sub),
                s.toggle(Store.showLabels(this), v -> {
                    Store.setShowLabels(this, v);
                    view.setShowLabels(v);
                    Store.event(this, "scritte sui pulsanti " + (v ? "mostrate" : "nascoste"));
                }), false);
        // 1.4.10: durata dello sbrinamento rapido (5 / 10 / 15 minuti, 10 di serie)
        final int[] qd = {5, 10, 15};
        int qdNow = Store.quickDefrostMinutes(this);
        s.row(c0, L.s(R.string.s_quick_defrost), L.s(R.string.s_quick_defrost_sub),
                s.choices(new String[]{L.f(R.string.u_minutes, 5), L.f(R.string.u_minutes, 10), L.f(R.string.u_minutes, 15)},
                        qdNow == 5 ? 0 : qdNow == 15 ? 2 : 1, i -> {
                            Store.setQuickDefrostMinutes(this, qd[i]);
                            Store.event(this, "clima.sbrinamentoRapido: durata " + qd[i] + " min");
                        }), false);
        s.row(c0, L.s(R.string.s_defrost_tiles), L.s(R.string.s_defrost_tiles_sub),
                s.toggle(Store.defrostTiles(this), v -> {
                    Store.setDefrostTiles(this, v);
                    view.setDefrostTiles(v);
                    Store.event(this, "tasti parabrezza/lunotto " + (v ? "mostrati" : "nascosti"));
                }), false);
        String lp = Store.language(this);
        s.row(c0, L.s(R.string.s_language), L.AUTO.equals(lp) ? L.f(R.string.s_language_auto, L.nameOf(L.resolve(L.AUTO))) : L.nameOf(lp),
                s.button(L.s(R.string.b_change), v -> languages()), true);

        // ---- clima automatico: le impostazioni dell'app clima originale, lette e scritte nell'auto
        // 1.3.1: se l'auto non le fornisce (es. SWI132: -1) la sezione non si mostra; ogni voce solo se c'è il valore
        HvacClient.State st = last;
        boolean any = st.autoLevel >= 0 || st.econLink >= 0 || st.defrostLink >= 0;
        if (any) {
            s.label(L.s(R.string.s_auto_section));
            LinearLayout ca = s.card();
            if (st.autoLevel >= 0) {
                int sel = st.autoLevel == HvacClient.AUTO_LOW ? 0 : st.autoLevel == HvacClient.AUTO_MEDIUM ? 1 : 2;
                s.row(ca, L.s(R.string.s_auto_level), L.s(R.string.s_auto_level_sub),
                        s.choices(new String[]{L.s(R.string.v_level_low), L.s(R.string.v_level_medium), L.s(R.string.v_level_high)}, sel, i -> {
                            int v = i == 0 ? HvacClient.AUTO_LOW : i == 1 ? HvacClient.AUTO_MEDIUM : HvacClient.AUTO_HIGH;
                            setting("intensità AUTO", HvacClient.SET_AUTO_LEVEL, v);
                        }), st.econLink < 0 && st.defrostLink < 0);
            }
            if (st.econLink >= 0) {
                s.row(ca, L.s(R.string.s_econ_link), L.s(R.string.s_econ_link_sub),
                        s.toggle(st.econLink == 1, v -> setting("segui ECO", HvacClient.SET_ECON_LINK, v ? 1 : 2)), st.defrostLink < 0);
            }
            if (st.defrostLink >= 0) {
                s.row(ca, L.s(R.string.s_defrost_link), L.s(R.string.s_defrost_link_sub),
                        s.toggle(st.defrostLink == 0, v -> setting("lunotto automatico", HvacClient.SET_DEFROST_LINK, v ? 0 : 1)), true);
            }
        }

        // ---- apertura del clima
        s.label(L.s(R.string.s_opening));
        LinearLayout c1 = s.card();
        if (app) {
            boolean known = ClimaGuard.originalKnown(this);
            s.row(c1, L.s(R.string.s_replace),
                    known ? L.s(R.string.s_replace_sub) : L.f(R.string.s_replace_unverified, ClimaGuard.originalVersion(this)),
                    s.toggle(Store.replace(this), v -> {
                        Store.setReplace(this, v);
                        Store.event(this, "sostituzione " + (v ? "attivata" : "spenta"));
                    }), false);
        } else {
            s.row(c1, L.s(R.string.s_launcher_button), L.s(R.string.s_launcher_button_sub),
                    s.toggle(Store.replace(this), v -> {
                        Store.setReplace(this, v);
                        Store.event(this, "apertura dal launcher " + (v ? "attivata" : "spenta"));
                    }), false);
        }
        // 1.3.1: Spento / Automatico (entrambe le direzioni) / Verso l'alto / Verso il basso
        final int[] swModes = {Store.SWIPE_OFF, Store.SWIPE_AUTO, Store.SWIPE_UP, Store.SWIPE_DOWN};
        int swSel = 1;
        for (int i = 0; i < swModes.length; i++) if (swModes[i] == Store.swipeMode(this)) swSel = i;
        s.row(c1, L.s(R.string.s_swipe), L.s(R.string.s_swipe_sub),
                s.choices(new String[]{L.s(R.string.s_swipe_off), L.s(R.string.s_swipe_auto), L.s(R.string.s_swipe_bottom),
                        L.s(R.string.s_swipe_top)}, swSel, i -> {
                    Store.setSwipeMode(this, swModes[i]);
                    Store.event(this, "chiusura con swipe: " + Store.swipeName(swModes[i]));
                    edges();
                }), false);
        // 1.4.4: chiusura automatica senza tocchi (issue #11): Mai / 10 / 20 / 30 / 60 s
        int acSel = 0;
        for (int i = 0; i < Store.AUTO_CLOSE.length; i++) if (Store.AUTO_CLOSE[i] == Store.autoClose(this)) acSel = i;
        String[] acNames = new String[Store.AUTO_CLOSE.length];
        for (int i = 0; i < acNames.length; i++) acNames[i] = i == 0 ? L.s(R.string.s_never) : Store.AUTO_CLOSE[i] + " s";
        s.row(c1, L.s(R.string.s_autoclose), L.s(R.string.s_autoclose_sub), s.choices(acNames, acSel, i -> {
            Store.setAutoClose(this, Store.AUTO_CLOSE[i]);
            Store.event(this, "chiusura automatica: " + (i == 0 ? "mai" : Store.AUTO_CLOSE[i] + " s senza tocchi"));
            armAutoClose();
        }), false);
        // 1.3.3: comandi dal joystick del volante (solo con la schermata aperta)
        // 1.4.0: solo spento / acceso (il joystick sinistro non manda codici suoi); spiegazione se non c'è l'esclusiva
        int js = Store.joystick(this), ex = Store.joyExclusive(this);
        s.row(c1, L.s(R.string.s_joy), ex == 0 ? L.s(R.string.s_joy_shared) : ex == 1 ? L.s(R.string.s_joy_excl) : L.s(R.string.s_joy_sub),
                s.choices(new String[]{L.s(R.string.s_swipe_off), L.s(R.string.s_joy_on)}, js == Store.JOY_OFF ? 0 : 1, i -> {
                    Store.setJoystick(this, i == 0 ? Store.JOY_OFF : Store.JOY_RIGHT);
                    ClimaGuard.refreshFilter(this);   // 1.4.1: filtro dei tasti acceso solo con i comandi accesi
                    Store.event(this, "comandi dal joystick: " + (i == 0 ? "spenti" : "accesi (" + Joystick.mapText(this, Store.JOY_RIGHT) + ")"));
                    settings();
                }), false);
        // 1.4.2: un'altra app con il filtro dei tasti (es. MG4 Control) può prendere gli stessi tasti
        String others = ClimaGuard.conflictApps(this);
        if (!others.isEmpty()) {
            Store.event(this, "joystick: altre app che possono prendere i tasti: " + others);
            s.row(c1, L.s(R.string.s_joy_conflict), L.f(R.string.s_joy_conflict_sub, others.replaceAll(" \\([a-z0-9_.]+\\)", "")), null, false);
        }
        s.row(c1, L.s(R.string.s_quick), L.s(R.string.s_quick_sub),
                s.toggle(Store.quickCover(this), v -> {
                    Store.setQuickCover(this, v);
                    Store.event(this, "finestra pronta " + (v ? "accesa" : "spenta"));
                }), false);
        // 1.4.2: clima durante Android Auto e CarPlay (spento di default)
        s.row(c1, L.s(R.string.s_proj), L.s(R.string.s_proj_sub),
                s.toggle(Store.projectionZone(this), v -> {
                    Store.setProjectionZone(this, v);
                    ProjectionZone.refresh(this);
                    Store.event(this, "clima.proiezione: opzione " + (v ? "accesa" : "spenta"));
                }), false);
        if (panelModel) {
            int pm = Store.panelMode(this);
            s.row(c1, L.s(R.string.s_panel), L.s(R.string.s_panel_sub),
                    s.choices(new String[]{L.s(R.string.s_panel_always), L.s(R.string.s_panel_with), L.s(R.string.s_panel_leave)},
                            pm == Store.PANEL_ALWAYS ? 0 : pm == Store.PANEL_WITH_APP ? 1 : 2, i -> {
                                int m = i == 0 ? Store.PANEL_ALWAYS : i == 1 ? Store.PANEL_WITH_APP : Store.PANEL_LEAVE;
                                Store.setPanelMode(this, m);
                                Store.event(this, "pannello clima di sistema: modo " + m);
                                shadeBlock(m != Store.PANEL_LEAVE);
                                settings();
                            }), true);
        } else s.row(c1, L.s(R.string.s_shade), L.s(R.string.s_shade_sub),
                s.toggle(Store.closeShade(this), v -> {
                    Store.setCloseShade(this, v);
                    Store.event(this, "chiusura pannello/tendina " + (v ? "attivata" : "spenta"));
                    shadeBlock(v);
                }), true);

        // ---- versione e aggiornamenti
        s.label(L.s(R.string.s_updates));
        LinearLayout c3 = s.card();
        Updater up = Updater.get(this);
        Updater.Release rel = up.last() != null ? up.last() : Remote.latest();   // 1.4.2: anche dal controllo automatico
        String ut = up.lastText().isEmpty() ? L.f(R.string.s_installed, BuildInfo.version(this)) : up.lastText();
        // 2.0.3: versione saltata in MG4 Store (chiave riletta adesso; un obbligatorio non si salta) e officina
        boolean saltata = rel != null && rel.newer && Updater.saltataOra(this, rel);
        boolean inOfficina = Officina.attiva(this);
        if (rel != null && rel.newer && inOfficina && !up.busy()) ut = L.s(R.string.u_officina);
        else if (saltata && !up.busy()) ut = L.f(R.string.u_skipped, rel.version);
        else if (rel != null && rel.newer && !rel.notes.isEmpty() && !up.busy()) ut += "\n" + rel.notes;
        View ub = up.busy() ? s.busyButton("…")
                : rel != null && rel.newer && !saltata && !inOfficina ? s.primary(L.s(R.string.b_update), v -> confirmUpdate(rel))
                : s.button(L.s(R.string.b_check), v -> up.check());
        updText = s.row(c3, L.f(R.string.s_version, BuildInfo.version(this)), ut, ub, false);
        // 1.5.0: regola delle reti (in Wi-Fi da soli, con la connessione dati si chiede prima)
        s.row(c3, L.s(R.string.s_data_ask), L.s(R.string.s_data_ask_sub),
                s.toggle(Store.askOnData(this), v -> {
                    Store.setAskOnData(this, v);
                    Store.event(this, "aggiornamento.rete: opzione «chiedi prima con i dati» " + (v ? "accesa" : "spenta"));
                }), true);
        up.setListener((text, r, busy) -> {
            if (!settingsShowing()) return;
            if (busy && updText != null) updText.setText(text);
            else settings();
        });
        if (!updateChecked && !up.busy()) {
            updateChecked = true;
            up.check();
        }

        // ---- auto
        s.label(L.s(R.string.s_car));
        LinearLayout c4 = s.card();
        String sw = Model.software();
        String how = Model.manual(this) ? L.f(R.string.s_model_manual, Model.detected(this))
                : L.s(R.string.s_model_auto) + (sw.isEmpty() ? "" : " · " + sw);
        String[] names = {L.s(R.string.s_model_auto_short), "68", "69", "132", "133"};
        int sel = 0;
        if (Model.manual(this)) for (int i = 0; i < Model.ALL.length; i++) if (Model.ALL[i].equals(model)) sel = i + 1;
        boolean seats = last.hasSeatHeat();
        s.row(c4, Model.label(model), how, s.choices(names, sel, i -> confirmModel(i == 0 ? "" : Model.ALL[i - 1])), !seats);
        // 1.4.9 (issue #12): sedili Automatico (invertiti con la guida a destra) / Normali / Invertiti
        int sm = Store.seatsMode(this);
        if (seats) s.row(c4, L.s(R.string.s_swap_seats), L.s(R.string.s_swap_seats_sub),
                s.choices(new String[]{L.s(R.string.s_seats_auto), L.s(R.string.s_seats_normal), L.s(R.string.s_seats_swapped)}, sm, i -> {
                    if (i == sm) return;
                    Store.setSeatsMode(this, i);
                    applySides("sedili cambiati");
                    settings();
                }), true);

        // ---- strumenti
        s.label(L.s(R.string.s_tools));
        LinearLayout c5 = s.card();
        s.row(c5, L.s(app ? R.string.s_orig_app : R.string.s_orig_panel), L.s(app ? R.string.s_orig_app_sub : R.string.s_orig_panel_sub),
                s.button(L.s(R.string.b_open), v -> openOriginal()), false);
        if (ClimaGuard.hasOriginalApp(this) && !ClimaGuard.originalKnown(this))
            s.row(c5, L.s(R.string.s_verify), L.s(R.string.s_verify_sub), s.button(L.s(AutoTest.resumable(this, "verifica")
                    ? R.string.b_resume : R.string.b_start), v -> confirmVerify()), false);
        s.row(c5, L.s(R.string.s_keys), L.s(R.string.s_keys_sub), s.button(L.s(R.string.b_open), v -> keyTest()), false);
        s.row(c5, L.s(R.string.s_test), L.s(R.string.s_test_sub), s.button(L.s(AutoTest.resumable(this, "test")
                ? R.string.b_resume : R.string.b_start), v -> confirmTest()), false);
        s.row(c5, L.s(R.string.s_diag), L.s(R.string.s_diag_sub), s.button(L.s(R.string.b_show), v -> diagnostics()), false);
        s.row(c5, L.s(R.string.s_send_diag), L.s(R.string.s_send_diag_sub),
                s.button(L.s(R.string.b_send), v -> LogSend.send(this, "manuale", r -> h.post(() -> toast(
                        "ok".equals(r) ? L.s(R.string.a_diag_sent) : r)))), true);
        // 2.0.3: officina comune di tutte le app MG4 (regola comune): accendibile e spegnibile anche da qui
        officinaCard(s);
        // 1.5.0: Disinstalla in fondo, in una scheda a sé, pulsante ROSSO della palette (Confirm.DANGER del launcher SWI68)
        LinearLayout c6 = s.card();
        s.row(c6, L.s(R.string.s_license), L.s(R.string.s_license_sub), s.button(L.s(R.string.b_open), v -> licenza()), false);   // 2.0.1
        s.row(c6, L.s(R.string.s_uninstall), L.s(R.string.s_uninstall_sub),
                s.danger(L.s(R.string.b_uninstall), v -> confirmUninstall()), true);
    }

    /** Impostazione dell'app clima originale: si manda all'auto e la pagina si ridisegna appena l'auto risponde. */
    private void setting(String what, int code, int value) {
        if (!last.connected) {
            toast(L.s(R.string.a_not_connected));
            return;
        }
        send(what, code, value);
        h.postDelayed(() -> {
            if (settingsShowing()) settings();
        }, 1200);
    }

    /** Pagina delle lingue: automatica (quella dell'auto) o una delle 8 tradotte. */
    private void languages() {
        Sheet s = sheet.open(L.s(R.string.s_language), null);
        currentSheet = "lingua";
        LinearLayout c = s.card();
        String cur = Store.language(this);
        String[] codes = new String[L.CODES.length + 1];
        codes[0] = L.AUTO;
        System.arraycopy(L.CODES, 0, codes, 1, L.CODES.length);
        for (int i = 0; i < codes.length; i++) {
            final String code = codes[i];
            String name = L.AUTO.equals(code) ? L.f(R.string.s_language_auto, L.nameOf(L.resolve(L.AUTO))) : L.nameOf(code);
            boolean on = code.equals(cur);
            s.row(c, name, null, on ? s.primary("✓", null) : s.button(L.s(R.string.b_use), v -> {
                Store.setLanguage(this, code);
                L.init(this, code);
                Store.event(this, "lingua: " + code);
                view.invalidate();
                settings();
            }), i == codes.length - 1);
        }
    }

    private void confirmUpdate(Updater.Release r) {
        Updater up = Updater.get(this);
        if (up.wouldAsk()) {   // 1.5.0: con i dati la domanda della rete (con i MB) fa anche da conferma
            up.install(r);
            return;
        }
        sheet.confirm(L.s(R.string.c_update), L.f(R.string.c_update_msg, r.version) + (r.notes.isEmpty() ? "" : "\n\n" + r.notes),
                L.s(R.string.b_cancel), L.s(R.string.b_update), () -> Updater.get(this).install(r));
    }

    /**
     * 1.5.0: domanda prima di scaricare con la connessione dati dell'auto. "Più tardi" è la scelta di serie (pulsante
     * evidenziato): chi non tocca niente o chiude non scarica niente.
     */
    private void maybeAskData() {
        Updater up = Updater.get(this);
        Updater.Ask a = up.question();
        if (a == null || isFinishing() || !resumed || testRunning || askShowing) return;
        if (Officina.attiva(this)) return;   // 2.0.3: la domanda si rifà dopo l'officina
        if (sheet == null) sheet = new Sheet(this, root, view);
        askShowing = true;
        String msg = L.f(R.string.c_data_msg, Updater.mbText(a.mb()))
                + (a.paused ? "\n\n" + L.s(R.string.u_paused) : "");
        sheet.confirm(L.f(R.string.c_data_title, a.r.version), msg, L.s(R.string.b_download), L.s(R.string.b_later), () -> {
            askShowing = false;
            up.later();
        }, () -> {
            askShowing = false;
            up.accept();
        });
    }

    private boolean askShowing;

    /**
     * 1.4.9: guida, lato dei comandi e sedili applicati insieme (schermata, comandi dei sedili, pannello) e scritti nel
     * log: clima.lato e clima.sedili. Si chiama dopo ogni cambio nelle impostazioni.
     */
    private void applySides(String why) {
        view.setRightHand(Store.rightHand(this));
        view.setControlsRight(Store.controlsRight(this));
        client.setSwapSeats(Store.swapSeats(this));
        Pannello.applySides(this);
        Store.event(this, "clima.lato: " + Store.sideText(this) + " (" + why + ")");
        Store.event(this, "clima.sedili: " + Store.seatsText(this) + " (" + why + ")");
        // 1.4.9: controllo automatico dopo il nuovo disegno
        view.postDelayed(() -> {
            if (isFinishing()) return;
            Store.event(this, "verifica.lato: " + Verifiche.lato(this, view, "schermata"));
            Store.event(this, "verifica.sedili: " + Verifiche.sedili(this, client, "schermata"));
        }, 300);
    }

    private void confirmModel(String m) {
        String name = m.isEmpty() ? L.f(R.string.c_model_auto, Model.detected(this)) : Model.label(m);
        sheet.confirm(L.s(R.string.c_model), L.f(R.string.c_model_msg, name),
                L.s(R.string.b_cancel), L.s(R.string.b_change), () -> {
                    Store.setModel(this, m);
                    Store.event(this, "modello " + (m.isEmpty() ? "automatico" : "scelto a mano: " + m));
                    restart();
                });
    }

    /** Riavvia MG4 Clima: col modello cambiano servizi e app originale, si riparte puliti. */
    private void restart() {
        try {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(this, 1,
                    new Intent(this, ClimaActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    android.app.PendingIntent.FLAG_CANCEL_CURRENT);
            am.set(android.app.AlarmManager.ELAPSED_REALTIME, android.os.SystemClock.elapsedRealtime() + 600, pi);
        } catch (Throwable ignored) {
        }
        finishAffinity();
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    private void confirmTest() {
        sheet.confirm(L.s(R.string.s_test), L.s(R.string.c_test_msg),
                L.s(R.string.b_cancel), L.s(R.string.b_start), () -> {
                    sheet.close();
                    runTest();
                });
    }

    private static boolean officinaSenzaPermessoScritto;

    /** 2.0.3: giorni scelti per la modalità officina (1, 3 o 7). */
    private int officinaGiorni = 1;

    /**
     * 2.0.3: riquadro «Modalità officina (tutte le app MG4)», uguale in tutte le app. Spenta: 1/3/7 giorni e «Attiva»
     * (con conferma). Attiva: «Attiva fino al … alle …» e «Termina». Senza il permesso di scrivere: solo lo stato e
     * «Apri MG4 Store», mai un errore in rosso.
     */
    private void officinaCard(Sheet s) {
        s.label(L.s(R.string.o_title));
        LinearLayout co = s.card();
        long fine = Officina.fine(this);
        boolean puo = Officina.puoScrivere(this);
        View store = s.button(L.s(R.string.o_store), v -> {
            if (!Officina.apriStore(this)) toast(L.s(R.string.o_store_missing));
        });
        if (fine > 0) {
            String quando = L.f(R.string.o_on, new java.text.SimpleDateFormat("dd/MM", java.util.Locale.US).format(new java.util.Date(fine)),
                    new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date(fine)));
            s.row(co, L.s(R.string.s_officina), quando, puo ? s.button(L.s(R.string.o_end), v -> {
                if (!Officina.termina(this)) Store.event(this, "officina: Termina non riuscita (chiave non scritta)");
                settings();
            }) : store, true);
            return;
        }
        if (!puo) {
            if (!officinaSenzaPermessoScritto) {   // una riga per avvio, non a ogni ridisegno
                officinaSenzaPermessoScritto = true;
                Store.event(this, "officina: Clima non può scrivere la chiave comune (manca WRITE_SECURE_SETTINGS): solo lo stato e «Apri MG4 Store»");
            }
            s.row(co, L.s(R.string.s_officina), L.s(R.string.o_sub), store, true);
            return;
        }
        int[] giorni = {1, 3, 7};
        int sel = officinaGiorni == 7 ? 2 : officinaGiorni == 3 ? 1 : 0;
        LinearLayout destra = new LinearLayout(this);
        destra.setGravity(android.view.Gravity.CENTER_VERTICAL);
        destra.addView(s.choices(new String[]{L.s(R.string.s_officina_1), L.s(R.string.s_officina_3), L.s(R.string.s_officina_7)}, sel,
                i -> {
                    officinaGiorni = giorni[i];
                    settings();
                }));
        View attiva = s.primary(L.s(R.string.o_activate), v -> confirmOfficina(officinaGiorni));
        float dens = getResources().getDisplayMetrics().density;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Math.round(60 * dens));   // alto come le scelte
        lp.leftMargin = Math.round(16 * dens);
        destra.addView(attiva, lp);
        s.row(co, L.s(R.string.s_officina), L.s(R.string.o_sub), destra, true);
    }

    /** 2.0.3: conferma prima di accendere l'officina per tutte le app (modello Confirm del launcher). */
    private void confirmOfficina(int days) {
        long fine = OfficinaRegole.fineTra(days, System.currentTimeMillis());
        String quando = L.f(R.string.o_on, new java.text.SimpleDateFormat("dd/MM", java.util.Locale.US).format(new java.util.Date(fine)),
                new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date(fine)));
        sheet.confirm(L.s(R.string.o_confirm_title), L.s(R.string.o_confirm_msg) + "\n\n" + quando,
                L.s(R.string.b_cancel), L.s(R.string.o_activate), () -> {
                    if (!Officina.scrivi(this, fine)) toast(L.s(R.string.o_not_written));
                    settings();
                });
    }

    /** Verifica di una versione nuova dell'app clima originale (1.3.0): stessi comandi del test automatico. */
    private void confirmVerify() {
        sheet.confirm(L.s(R.string.s_verify), L.s(R.string.c_verify_msg),
                L.s(R.string.b_cancel), L.s(R.string.b_start), () -> {
                    sheet.close();
                    runVerify();
                });
    }

    private void runVerify() {
        final String ver = ClimaGuard.originalVersion(this);
        testRunning = true;
        banner.setText(L.s(R.string.s_verify));
        banner.setVisibility(View.VISIBLE);
        Store.event(this, "verifica app clima " + ver + (AutoTest.resumable(this, "verifica") ? " ripresa" : " avviata"));
        AutoTest.start(this, client,
                x -> h.post(() -> banner.setText(L.s(R.string.s_verify) + " · " + x)), "verifica",
                r -> h.post(() -> {
                    boolean ok = !r.startsWith("interrotto") && !r.startsWith("errore") && r.contains(", 0 non riusciti");
                    boolean moving = r.contains(AutoTest.MOVING);
                    if (ok) Store.addVerified(this, ver);
                    if (ok) Store.setPendingVerify(this, "");
                    // 1.4.4: fallita (non interrotta): non si ripropone da sola per questa coppia di versioni
                    if (!ok && !moving && !r.startsWith("interrotto")) Store.setVerifyFailed(this, BuildInfo.version(this), ver);
                    Store.event(this, "verifica " + ver + (ok ? ": riuscita" : moving ? ": interrotta (auto in movimento, si può riprendere)"
                            : ": non riuscita") + " · " + r);
                    LogSend.send(this, "verifica", res -> h.post(() -> {
                        testRunning = false;
                        banner.setText((ok ? L.f(R.string.a_verify_ok, ver) : moving ? L.s(R.string.a_test_moving)
                                : L.f(R.string.a_verify_fail, ver)) + " · log " + ("ok".equals(res) ? "✓" : res));
                        banner.setOnClickListener(v -> banner.setVisibility(View.GONE));
                        h.postDelayed(() -> banner.setVisibility(View.GONE), 60_000);
                    }));
                }));
    }

    /** All'apertura: se c'è una versione sconosciuta in attesa, chiede la verifica (solo clima spento, auto ferma). */
    private void maybeAskVerify() {
        if (!ClimaGuard.hasOriginalApp(this) || ClimaGuard.originalKnown(this)) return;
        String ver = ClimaGuard.originalVersion(this);
        // 1.3.1: si chiede una volta per versione (prima solo dopo che l'originale era stata aperta)
        if (Store.verifyFailed(this, BuildInfo.version(this), ver)) return;   // 1.4.4: già fallita, solo a mano
        boolean pending = ver.equals(Store.pendingVerify(this));
        if (!pending && ver.equals(Store.askedVerify(this))) return;
        if (System.currentTimeMillis() < Store.bypassUntil(this) || Officina.comuneAttiva(this)) return;   // 2.0.2: anche officina comune
        if (testRunning || (sheet != null && sheet.showing())) return;
        // 1.3.1: senza velocità (SWI69: NaN) si chiede lo stesso, la conferma dice di stare fermi; il test si ferma da solo
        if (!last.connected || last.on() || (!Float.isNaN(last.speed) && last.speed > 0f)) return;
        Store.setAskedVerify(this, ver);
        Store.event(this, "verifica di " + ver + " proposta all'apertura");
        if (sheet == null) sheet = new Sheet(this, root, view);
        confirmVerify();
    }

    private void runTest() {
        testRunning = true;
        banner.setText(L.s(R.string.a_test_start));
        banner.setVisibility(View.VISIBLE);
        Store.event(this, "test automatico " + (AutoTest.resumable(this, "test") ? "ripreso" : "avviato"));
        AutoTest.start(this, client,
                x -> h.post(() -> banner.setText(L.s(R.string.s_test) + " · " + x)), "test",
                r -> h.post(() -> {
                    final String shown = r.contains(AutoTest.MOVING) ? L.s(R.string.a_test_moving) : L.f(R.string.a_test_done, r);
                    banner.setText(shown + " · " + L.s(R.string.a_sending_log));
                    LogSend.send(this, "test", res -> h.post(() -> {
                        testRunning = false;
                        banner.setText(shown + " · log " + ("ok".equals(res) ? "✓" : res));
                        banner.setOnClickListener(v -> banner.setVisibility(View.GONE));
                        h.postDelayed(() -> banner.setVisibility(View.GONE), 60_000);
                    }));
                }));
    }

    // ---------------------------------------------------------------------------------- joystick del volante (1.3.3)

    private Joystick joy;
    private boolean consumeLogged;
    private final java.util.ArrayDeque<String> keysSeen = new java.util.ArrayDeque<>();
    /** Associazione in corso dalla schermata Prova tasti: joystick (1/2) e passo (indice in Joystick.ACTIONS). */
    private int assignSide, assignStep = -1;
    private static final String KEYS = "tasti";

    private void onWheelKey(int code, boolean down, boolean lp, boolean consumed) {
        if (!consumeLogged && down) {
            consumeLogged = true;
            Store.event(this, "joystick: tasti del volante " + (consumed ? "consumati da MG4 Clima (le altre app non li ricevono)"
                    : ClimaGuard.keyFilterOn() ? "ricevuti col broadcast mentre il filtro è attivo (si misura l'esclusiva)"
                    : "ricevuti anche dalle altre app (il sistema non permette di bloccarli)"));
        }
        if (ClimaGuard.keyFilterOn() && down && !lp) joy.sawCast(code, h);
        handleKey(code, down, lp, "broadcast");
    }

    /**
     * 1.4.0: tasto visto dal filtro dell'accessibilità (thread principale, deve tornare subito). Si consumano solo i
     * tasti del joystick associati, e solo con la schermata in primo piano; tutti gli altri restano al sistema.
     */
    private boolean onFilterKey(int keyCode, int scanCode, boolean down, int repeat) {
        boolean keyTest = sheet != null && sheet.showing() && KEYS.equals(currentSheet);
        if (down) {
            boolean mapped = Store.joystick(this) != Store.JOY_OFF && (Joystick.actionOf(this, Store.JOY_RIGHT, keyCode) != null
                    || Joystick.actionOf(this, Store.JOY_LEFT, keyCode) != null);
            if (!mapped && !(keyTest && assignStep >= 0 && keyCode >= 280)) return false;
        }
        h.post(() -> {
            if (down) joy.sawFilter(keyCode, h);   // 2.0.0: dopo la risposta al sistema (può scrivere nel log)
            if (keyTest) Store.event(this, "filtro: keycode " + keyCode + " scancode " + scanCode + (down ? " premuto" : " rilasciato"));
            handleKey(keyCode, down, false, "filtro");
        });
        return true;
    }

    /** Stesso tasto arrivato dal filtro e dal broadcast: lo si usa una volta sola (il primo che arriva). */
    private int lastKeyCode = -1;
    private boolean lastKeyDown;
    private long lastKeyAt;

    /** 1.4.0: codici visti dal filtro da quando la schermata è in primo piano: per questi si usa solo il filtro. */
    private final java.util.Set<Integer> filterCodes = new java.util.HashSet<>();

    private void handleKey(int code, boolean down, boolean lp, String from) {
        long now = android.os.SystemClock.uptimeMillis();
        // stesso tasto dal filtro e dal broadcast: se il filtro lo vede si usa solo il filtro (niente doppi comandi)
        if ("filtro".equals(from)) filterCodes.add(code);
        else if (filterCodes.contains(code) && ClimaGuard.keyFilterOn()) return;
        // 1.4.0: SWI132/SWI69, joystick nella modalità clima dell'auto: codici 311–315, li gestisce l'auto
        if (code >= 311 && code <= 315 && !(sheet != null && sheet.showing())) {
            if (down && !carModeLogged) {
                carModeLogged = true;
                Store.event(this, "joystick in modalità clima dell'auto (codice " + code + "): comandi lasciati all'auto");
            }
            return;
        }
        if (!lp) {
            lastKeyCode = code;
            lastKeyDown = down;
            lastKeyAt = now;
        }
        // schermata Prova tasti: si mostra e si scrive ogni tasto, niente comandi
        if (sheet != null && sheet.showing() && KEYS.equals(currentSheet)) {
            String line = code + (down ? " premuto" : " rilasciato") + (lp ? " (lungo)" : "") + ("filtro".equals(from) ? " · filtro" : "");
            Store.event(this, "tasto volante: codice " + line);
            keysSeen.addFirst(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date()) + "  " + line);
            while (keysSeen.size() > 12) keysSeen.removeLast();
            if (down && !lp && assignStep >= 0) {
                String a = Joystick.ACTIONS[assignStep];
                Store.setJoyCode(this, assignSide, a, code);
                assignStep++;
                if (assignStep >= Joystick.ACTIONS.length) {
                    assignStep = -1;
                    assignDone();
                }
            }
            keyTest();
            return;
        }
        if ((sheet != null && sheet.showing()) || Novita.showing()) {   // impostazioni o novità aperte: i tasti non comandano il clima
            view.joyRelease();   // 1.4.8: niente bagliore rimasto acceso sotto le impostazioni
            return;
        }
        if (Store.joystick(this) == Store.JOY_OFF) return;
        String action = Joystick.actionOf(this, Store.JOY_RIGHT, code);
        if (action == null) action = Joystick.actionOf(this, Store.JOY_LEFT, code);
        if (action == null) return;
        if (!down) {
            stopRepeat();
            view.joyRelease();   // 1.4.8 (issue #19): il bagliore si spegne piano al rilascio (il "lampo")
            return;
        }
        view.joyPress(flashId(action));   // 1.4.8: bagliore acceso sul pulsante finché il tasto è premuto
        if (lp && repeatAction != null) return;   // già in ripetizione col nostro timer
        // 1.4.0: si aspetta un attimo il tasto rigirato dalla SystemUI: se il joystick è nella modalità clima dell'auto
        // (tasto ★) il clima lo comanda già l'auto, MG4 Clima non manda niente (niente doppi comandi)
        final String act = action;
        final long pressAt = now;
        // 1.4.1: preso dal filtro → la SystemUI non l'ha visto, niente da aspettare: comando subito
        if ("filtro".equals(from)) {
            joyAction(code, act, false);
            if (!"ok".equals(act)) startRepeat(code, act);
            return;
        }
        h.postDelayed(() -> {
            if (sysAt >= pressAt - 100 && sysMode == 2) {
                if (!carModeLogged) {
                    carModeLogged = true;
                    Store.event(this, "joystick in modalità clima dell'auto (tasto ★): comandi lasciati all'auto, MG4 Clima mostra solo lo stato");
                }
                return;   // 1.4.8: il bagliore è già sul pulsante (joyPress)
            }
            joyAction(code, act, false);
            // ripetizione solo se il tasto è ancora premuto (un tocco breve è già stato rilasciato)
            if (!"ok".equals(act) && lastKeyCode == code && lastKeyDown) startRepeat(code, act);
        }, SYS_WAIT_MS);
    }

    private static final long SYS_WAIT_MS = 150;
    /** 1.4.0: ultimo tasto rigirato dalla SystemUI e modo del joystick che indica (vedi Joystick.sysMode). */
    private long sysAt;
    private int sysMode = -1, sysModeLogged = -2;
    private boolean carModeLogged;

    private void onSysKey(int sysCode, boolean down) {
        int m = Joystick.sysMode(sysCode);
        if (m < 0) return;
        if (down) {
            sysAt = android.os.SystemClock.uptimeMillis();
            sysMode = m;
            if (m == 2) joy.carClimaMode = true;   // la musica non c'entra: niente misura dell'esclusiva
            if (m == 0 && ClimaGuard.keyFilterOn()) joy.sawSystemMusic();
        }
        if (m != sysModeLogged && Store.joystick(this) != Store.JOY_OFF) {
            sysModeLogged = m;
            Store.event(this, "joystick.modo dell'auto = " + Joystick.sysModeName(m) + " (la SystemUI rigira il codice " + sysCode + ")");
        }
    }

    private static String flashId(String action) {
        switch (action) {
            case "su": return "temp+";
            case "giu": return "temp-";
            case "sinistra": return "fan-";
            case "destra": return "fan+";
            default: return "accensione";
        }
    }

    /**
     * Fine associazione. 1.4.0: il joystick sinistro si salva solo se manda codici diversi dal destro, altrimenti
     * "il joystick sinistro non è disponibile su questa auto" (nei log manda gli stessi codici del destro).
     */
    private void assignDone() {
        if (assignSide == Store.JOY_LEFT) {
            boolean same = true;
            for (String a : Joystick.ACTIONS) {
                int k = Store.joyCode(this, Store.JOY_LEFT, a);
                if (Joystick.actionOf(this, Store.JOY_RIGHT, k) == null) same = false;
            }
            if (same) {
                Store.clearJoy(this, Store.JOY_LEFT);
                Store.event(this, "joystick sinistro: stessi codici del destro → non disponibile su questa auto");
                toastLong(L.s(R.string.k_left_none));
                LogSend.send(this, "joystick", null);
                return;
            }
        }
        Store.event(this, "joystick " + (assignSide == Store.JOY_RIGHT ? "destro" : "sinistro") + " associato: "
                + Joystick.mapText(this, assignSide));
        LogSend.send(this, "joystick", null);
    }

    /** Esegue l'azione: OK accende (in AUTO) o spegne, su/giù temperatura, sinistra/destra ventola. */
    private void joyAction(int code, String action, boolean repeat) {
        HvacClient.State s = last;
        String id, what, esito = "inviato";
        switch (action) {
            case "ok":
                id = s.on() ? "accensione" : "auto";
                what = s.on() ? "spegni clima" : "accendi clima (AUTO)";
                break;
            case "su":
                id = "temp+";
                what = "temperatura +";
                if (s.temp >= s.setMax()) esito = s.noHi ? "già al massimo (HI nascosto)" : "già al massimo (HI)";
                break;
            case "giu":
                id = "temp-";
                what = "temperatura -";
                if (s.temp <= s.setMin()) esito = s.noLo ? "già al minimo (LO nascosto)" : "già al minimo (LO)";
                break;
            case "sinistra":
                id = "fan-";
                what = !s.on() ? "ventola - (clima spento)" : s.fan >= 1 && s.fan <= 11 && s.fan <= Math.max(1, s.fanMin)
                        ? "ventola - al minimo → spegni clima" : "ventola -";
                if (!s.on()) esito = "clima spento";
                else if (repeat && s.fan >= 1 && s.fan <= Math.max(1, s.fanMin)) esito = "già al minimo";   // tenendo premuto non si spegne
                break;
            default:
                id = "fan+";
                what = s.on() ? "ventola +" : "ventola + → accendi clima";
                if (s.on() && s.fan >= 1 && s.fan <= 11 && s.fan >= Math.min(11, s.fanMax)) esito = "già al massimo";
                if (!s.on() && repeat) esito = "già acceso";
                break;
        }
        if (!s.connected) esito = "servizio clima non collegato";
        else if (!s.usable()) esito = "auto non accesa";
        if (!repeat || !"inviato".equals(esito)) Store.event(this, "joystick: codice " + code + " → " + what + " → " + esito);
        if ("inviato".equals(esito)) command(id);
        else if (repeat) stopRepeat();
    }

    private String repeatAction;
    private int repeatCode, repeatCount;
    private final Runnable repeater = new Runnable() {
        @Override
        public void run() {
            if (repeatAction == null) return;
            if (++repeatCount > 30) {   // al massimo 30 ripetizioni (se il rilascio non arrivasse)
                stopRepeat();
                return;
            }
            joyAction(repeatCode, repeatAction, true);
            h.postDelayed(this, 300);
        }
    };

    /** Tenendo premuto su/giù/sinistra/destra il comando si ripete (dopo mezzo secondo, ogni 0,3 s). */
    private void startRepeat(int code, String action) {
        stopRepeat();
        repeatAction = action;
        repeatCode = code;
        repeatCount = 0;
        h.postDelayed(repeater, 500);
    }

    private void stopRepeat() {
        repeatAction = null;
        h.removeCallbacks(repeater);
    }

    /** Schermata Prova tasti del volante: mostra i codici premuti e permette di associare il joystick. */
    private void keyTest() {
        if (sheet == null) sheet = new Sheet(this, root, view);
        Sheet s = sheet.open(L.s(R.string.s_keys), L.s(R.string.s_keys_hint));
        currentSheet = KEYS;
        LinearLayout c = s.card();
        String prompt = assignStep >= 0 ? L.f(R.string.k_press, L.s(assignSide == Store.JOY_RIGHT ? R.string.s_joy_right : R.string.s_joy_left),
                L.s(actionName(Joystick.ACTIONS[assignStep]))) : L.s(R.string.k_idle);
        s.row(c, prompt, keysSeen.isEmpty() ? L.s(R.string.k_none) : String.join("\n", keysSeen), null, true);
        LinearLayout c2 = s.card();
        s.row(c2, L.s(R.string.s_joy_right), Joystick.mapText(this, Store.JOY_RIGHT)
                        + (Store.joyFactory(this) ? " · " + L.s(R.string.k_factory) : ""),
                s.button(L.s(R.string.b_assign), v -> {
                    Store.clearJoy(this, Store.JOY_RIGHT);
                    assignSide = Store.JOY_RIGHT;
                    assignStep = 0;
                    Store.event(this, "associazione joystick destro avviata");
                    keyTest();
                }), false);
        // 1.4.0: il sinistro non è una scelta: si prova se manda codici suoi (di solito no)
        boolean leftSaved = Store.joyCode(this, Store.JOY_LEFT, "su") >= 0;
        s.row(c2, L.s(R.string.s_joy_left), leftSaved ? Joystick.mapText(this, Store.JOY_LEFT) : L.s(R.string.k_left_try),
                s.button(L.s(R.string.b_try), v -> {
                    Store.clearJoy(this, Store.JOY_LEFT);
                    assignSide = Store.JOY_LEFT;
                    assignStep = 0;
                    Store.event(this, "prova joystick sinistro avviata");
                    keyTest();
                }), true);
    }

    private static int actionName(String a) {
        switch (a) {
            case "su": return R.string.k_up;
            case "giu": return R.string.k_down;
            case "sinistra": return R.string.k_left;
            case "destra": return R.string.k_right;
            default: return R.string.k_ok;
        }
    }

    /** 1.4.2: versione nuova già avvisata in questa accensione (avviso discreto, una volta). */
    private static String updateNoticed = "";

    /**
     * 1.4.2: avviso da remoto (releases/avvisi.json) oppure, se non c'è, avviso discreto di una versione nuova con
     * il pulsante Aggiorna. Mai durante test/verifica o con un pannello aperto.
     */
    private void maybeRemote() {
        if (isFinishing() || !resumed || testRunning || (sheet != null && sheet.showing())) return;
        if (Officina.attiva(this)) return;   // 2.0.3: in officina nessun avviso (neanche la domanda della rete)
        if (askShowing || Updater.get(this).question() != null) return;   // 1.5.0: prima la domanda della rete
        if (sheet == null) sheet = new Sheet(this, root, view);
        Remote.Notice n = Remote.pending();
        Updater.Release r = Remote.latest();
        boolean canUpdate = r != null && r.newer && !r.apk.isEmpty() && !Updater.saltataOra(this, r);   // 2.0.3: saltata in MG4 Store
        if (n != null) {
            Remote.shown(this, n);
            Runnable ok = () -> Remote.confirmed(this, n);
            if (n.updateButton && canUpdate) {
                sheet.confirm(L.s(R.string.r_notice), n.text, L.s(R.string.b_later), L.s(R.string.b_update), () -> {
                    Remote.confirmed(this, n);
                    confirmUpdate(r);
                });
            } else {
                sheet.confirm(L.s(R.string.r_notice), n.text, L.s(R.string.b_later), L.s(R.string.b_ok), ok);
            }
            return;
        }
        if (canUpdate && !r.version.equals(updateNoticed)) {
            updateNoticed = r.version;
            Store.event(this, "aggiornamento " + r.version + " disponibile: avviso mostrato");
            sheet.confirm(L.f(R.string.r_update_title, r.version), r.notes.isEmpty() ? L.s(R.string.r_update_msg) : r.notes,
                    L.s(R.string.b_later), L.s(R.string.b_update), () -> confirmUpdate(r));
        }
    }

    /** 2.0.2: ultimo esito delle novità scritto nel log (le attese si ripetono, il log no). */
    private String ultimoEsitoNovita = "";
    /** 2.0.2: un solo giro di tentativi alla volta (lo stesso oggetto si può togliere con removeCallbacks). */
    private final Runnable newsR = this::maybeNews;

    /**
     * 1.4.0, 2.0.2: finestra "Novità" al centro una volta per versione (non alla prima installazione). Mai in marcia,
     * durante una chiamata o con la telecamera (o un'altra finestra) sopra: si riprova finché la schermata è aperta.
     */
    private void maybeNews() {
        int code = BuildInfo.code(this);
        if (isFinishing() || !resumed) return;
        if (Store.newsSeen(this) >= code) return;
        if (testRunning || (sheet != null && sheet.showing()) || Novita.showing()) {
            h.removeCallbacks(newsR);
            h.postDelayed(newsR, 10_000);
            return;
        }
        boolean marcia = !Float.isNaN(last.speed) && last.speed > 0f;
        boolean chiamata = false;
        try {
            int m = ((android.media.AudioManager) getSystemService(AUDIO_SERVICE)).getMode();
            chiamata = m == android.media.AudioManager.MODE_IN_CALL || m == android.media.AudioManager.MODE_IN_COMMUNICATION
                    || m == android.media.AudioManager.MODE_RINGTONE;
        } catch (Throwable ignored) {
        }
        String esito = NovitaRegole.decidi(Store.newsSeen(this), code, false, Officina.attiva(this), marcia, chiamata, !hasWindowFocus());
        String[] voci = NovitaRegole.voci(L.s(R.string.n_body));
        String lingua = L.lang() + " (" + L.nameOf(L.lang()) + ")";
        if (!NovitaRegole.MOSTRA.equals(esito)) {
            Verifiche.novita = Verifiche.NA + " " + esito + " · versione " + BuildInfo.version(this) + " · lingua " + lingua
                    + " · " + voci.length + (voci.length == 1 ? " voce" : " voci");
            if (!esito.equals(ultimoEsitoNovita)) Store.event(this, "verifica.novita: " + Verifiche.novita);
            ultimoEsitoNovita = esito;
            h.removeCallbacks(newsR);
            h.postDelayed(newsR, 10_000);
            return;
        }
        // vista solo quando si chiude (OK o indietro): se la schermata si chiude da sola prima, la si rivede
        Novita.mostra(root, view, L.f(R.string.n_title, BuildInfo.version(this)), L.s(R.string.n_sub), voci, L.s(R.string.b_ok),
                () -> Store.setNewsSeen(this, code));
        Verifiche.novita = (voci.length >= 1 && voci.length <= 5 ? Verifiche.OK : Verifiche.KO) + " mostrata al centro · versione "
                + BuildInfo.version(this) + " · lingua " + lingua + " · " + voci.length + (voci.length == 1 ? " voce" : " voci") + " · tema " + (view.isDayTheme() ? "giorno" : "notte");
        Store.event(this, "novità della " + BuildInfo.version(this) + " mostrate");
        Store.event(this, "verifica.novita: " + Verifiche.novita);
    }

    // ---------------------------------------------------------------------------------- licenza (2.0.1)

    /** Indirizzo del codice sorgente, mostrato solo come testo. */
    static final String SORGENTE = "github.com/ernestomicco2026-cell/HVAC-Clima-MG4";

    /** Voce Licenza: copyright, software libero, nessuna garanzia, sorgente, testo completo, parti di terzi. Senza internet. */
    private void licenza() {
        Sheet s = sheet.open(L.s(R.string.s_license), "MG4 Clima " + BuildInfo.version(this));
        currentSheet = "licenza";
        LinearLayout c1 = s.card();
        s.bullet(c1, L.s(R.string.l_copyright), false);
        s.bullet(c1, L.s(R.string.l_free), false);
        s.bullet(c1, L.s(R.string.l_warranty), false);
        s.bullet(c1, L.f(R.string.l_source, SORGENTE), true);
        LinearLayout c2 = s.card();
        s.row(c2, L.s(R.string.l_read), L.s(R.string.l_read_sub), s.button(L.s(R.string.b_open), v -> testoLicenza()), true);
        s.label(L.s(R.string.l_third));
        LinearLayout c3 = s.card();
        s.bullet(c3, L.s(R.string.l_inter), false);
        s.bullet(c3, L.s(R.string.l_dash), false);
        s.bullet(c3, L.s(R.string.l_marks), true);
    }

    /** Testo completo della licenza (in inglese, come l'originale), dal file LICENSE dentro l'APK. */
    private void testoLicenza() {
        String t = leggiLicenza(this);
        Sheet s = sheet.open(L.s(R.string.l_read), "GNU GPL-3.0-or-later");
        currentSheet = "licenza-testo";
        s.body(s.card(), t != null ? t : L.s(R.string.l_missing));
    }

    /** Il file LICENSE degli assets, o null se manca o non si legge. */
    static String leggiLicenza(android.content.Context c) {
        try (java.io.InputStream in = c.getAssets().open("LICENSE")) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return new String(b.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private void diagnostics() {
        Sheet s = sheet.open(L.s(R.string.s_diag), "MG4 Clima " + BuildInfo.version(this));
        currentSheet = DIAG;
        // 1.4.9: i controlli automatici di questa versione finiscono anche nel log
        Store.event(this, "verifica (diagnostica aperta): " + Verifiche.lato(this, view, "schermata") + " · "
                + Verifiche.sedili(this, client, "schermata"));
        s.body(s.card(), Store.text(this));
    }

    // ---------------------------------------------------------------------------------- menù a tendina

    /**
     * Fino alla 1.5.1 bloccava il menù a tendina con StatusBarManager.disable(DISABLE_EXPAND) mentre MG4 Clima era davanti.
     * 1.5.2: tolto. Lo studio della SystemUI (punto 4.4, modo 4) mostra che non ha effetto su nessun software:
     * su SWI68/SWI133 i metodi della barra sono vuoti, su SWI69/SWI132 la SystemUI SAIC non si registra come barra di
     * stato. La tendina si chiude coi comandi veri in ClimaGuard (closeHvac / stopHVAC su SWI68/SWI133,
     * com.system.menu.visibility=3 su SWI69/SWI132). Il metodo resta vuoto per non cambiare i punti che lo chiamano.
     */
    @SuppressWarnings("unused")
    private void shadeBlock(boolean on) {
    }

    @Override
    protected void onDestroy() {
        Novita.chiudi();   // 2.0.2: la finestra delle novità non resta legata a una schermata chiusa
        if (velocita != null) {   // 2.0.1
            velocita.recycle();
            velocita = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        resumed = false;
        Updater.askListener = null;   // 1.5.0: la domanda dei dati si mostra solo con la schermata davanti
        front = null;
        aperta(false, "onPause");   // 1.4.5
        h.removeCallbacks(autoCloseR);
        ClimaGuard.keyListener(null);   // i tasti tornano subito alle altre app (un tasto già premuto finisce da noi)
        if (view != null) view.joyRelease();   // 1.4.8: il rilascio potrebbe non arrivare più
        shadeBlock(false);
        ClimaGuard.edges(this, 0);
        joy.unregister();
        stopRepeat();
        super.onPause();
    }

    /** Il manifest dichiara uiMode in configChanges: l'activity non si ricrea, quindi avvisa la vista del nuovo tema (1.3.0). */
    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Tema.onConfigurationChanged(this);
        applyTheme();
    }

    /** 1.4.3: ridisegna con il tema attuale (giorno/notte come il launcher). */
    private void applyTheme() {
        if (view == null) return;
        view.theme();
        if (Novita.showing()) {   // 2.0.2: la finestra delle novità si rifà coi colori del tema nuovo
            Novita.chiudi();
            h.removeCallbacks(newsR);
            h.post(newsR);
        }
        bannerColors();
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(view.BG));
    }

    private void bannerColors() {
        if (banner == null || view == null) return;
        banner.setTextColor(view.TEXT);
        banner.setBackgroundColor((view.PANEL & 0xFFFFFF) | 0xE0000000);
    }


    /** Disinstallazione di MG4 Clima (1.3.0): come nel launcher, ma senza toccare l'accessibilità (Android la toglie col pacchetto). */
    private void confirmUninstall() {
        sheet.confirmDanger(L.s(R.string.s_uninstall), L.s(R.string.c_uninstall_msg), L.s(R.string.b_cancel), L.s(R.string.b_uninstall), () -> {
            sheet.close();
            Store.event(this, "disinstallazione richiesta");
            // 1.5.0: prima si rimette tutto com'era (sbrinamento, pannello, tendina, accessibilità, app originale)
            shadeBlock(false);
            Ripristino.prima(this, () -> Disinstalla.avvia(getApplicationContext()));   // 2.0.2: strada dello Store
        });
    }

    // ---- 2.0.1: chiusura con un gesto verticale sulla schermata (regole in GestoChiusura) ------------------------
    // Il gesto si guarda passare senza prenderlo: i tasti ricevono i tocchi come sempre. Solo quando chiude, il
    // sollevamento del dito non arriva ai tasti. Con le impostazioni aperte il gesto non conta.

    /** Dove si è appoggiato il dito (coordinate dello schermo). */
    private float gestoDaX, gestoDaY;
    private android.view.VelocityTracker velocita;
    /** Un gesto partito a impostazioni chiuse è in corso (dall'appoggio al sollevamento o all'annullamento). */
    private boolean gestoInCorso;
    /** Ultimo tentativo non riconosciuto scritto nel log (elapsedRealtime): al massimo uno ogni 3 s. */
    private long gestoMancatoAt;

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) armAutoClose();   // 1.4.4
        if (gestoChiude(e)) return true;
        return super.dispatchTouchEvent(e);
    }

    /** Segue il gesto; true solo al sollevamento di un gesto che chiude (la schermata a quel punto si chiude). */
    private boolean gestoChiude(android.view.MotionEvent e) {
        int modo = Store.swipeMode(this);
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) gestoInCorso = false;
        if (modo == Store.SWIPE_OFF || (sheet != null && sheet.showing()) || Novita.showing()) return false;
        switch (e.getActionMasked()) {
            case android.view.MotionEvent.ACTION_DOWN:
                gestoInCorso = true;
                gestoDaX = e.getRawX();
                gestoDaY = e.getRawY();
                if (velocita == null) velocita = android.view.VelocityTracker.obtain();
                velocita.clear();
                velocita.addMovement(e);
                return false;
            case android.view.MotionEvent.ACTION_MOVE:
                if (gestoInCorso && velocita != null) velocita.addMovement(e);
                return false;
            case android.view.MotionEvent.ACTION_CANCEL:
                gestoInCorso = false;
                return false;
            case android.view.MotionEvent.ACTION_UP:
                if (!gestoInCorso || velocita == null) return false;   // l'appoggio era a impostazioni aperte
                gestoInCorso = false;
                velocita.addMovement(e);
                velocita.computeCurrentVelocity(1000,
                        android.view.ViewConfiguration.get(this).getScaledMaximumFlingVelocity());
                float vy = velocita.getYVelocity(e.getPointerId(0));
                float dx = e.getRawX() - gestoDaX, dy = e.getRawY() - gestoDaY;
                String come = GestoChiusura.descrizione(GestoChiusura.PANNELLO, dy, vy);
                if (GestoChiusura.chiude(GestoChiusura.PANNELLO, modo, dx, dy, vy)) {
                    Verifiche.swipeRiconosciuto(come);
                    close(come);
                    return true;
                }
                long ora = android.os.SystemClock.elapsedRealtime();
                if (GestoChiusura.daScrivere(dx, dy) && ora - gestoMancatoAt > 3000) {
                    gestoMancatoAt = ora;
                    Store.event(this, "chiusura: " + come + " non riconosciuto (modo " + Store.swipeName(modo) + ")");
                }
                return false;
            default:
                return false;
        }
    }

    /** Chiudendo si torna all'app di prima (1.4.7: mai l'intent HOME). */
    @Override
    public void onBackPressed() {
        if (Novita.showing()) {   // 2.0.2: la finestra delle novità si chiude come con OK
            Novita.ok();
            return;
        }
        if (sheet != null && sheet.showing()) {
            assignStep = -1;   // associazione del joystick lasciata a metà: si ricomincia da "Associa"
            sheet.close();
            return;
        }
        boolean edge = android.os.SystemClock.elapsedRealtime() - ClimaGuard.edgeBackAt < 1500;
        ClimaGuard.edgeBackAt = 0;
        close(edge ? ClimaGuard.edgeHow : "tasto indietro");
    }

    /** 1.3.1: ogni chiusura va nel log con il modo in cui è avvenuta. */
    private void close(String how) {
        if (sheet != null && sheet.showing()) sheet.close();
        Store.event(this, "chiusura: " + how + " → chiusa");
        closing = how.startsWith("chiusura automatica") ? "chiusura automatica"
                : Ritorno.fromProjection() ? "ritorno ad Android Auto/CarPlay" : how;
        Ritorno.back(this);   // 1.4.7: torna ad Android Auto / CarPlay o all'app di prima (mai l'intent HOME)
        finish();
    }
}
