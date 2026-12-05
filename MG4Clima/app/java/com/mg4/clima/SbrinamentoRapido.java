package com.mg4.clima;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.4.10: sbrinamento rapido ("Max defrost"): accende insieme sbrinamento del parabrezza, lunotto, ventola al massimo,
 * aria sul parabrezza e A/C. Ripremendo il tasto, o dopo la durata scelta (5 / 10 / 15 minuti, 10 di serie), rimette
 * com'era solo quello che aveva cambiato, con i valori letti prima di partire.
 * Sono comandi che il clima ha sempre fatto, quindi vale anche in marcia. Un comando che l'auto non ha (eccezione dal
 * servizio) si salta e si scrive nel log. Vive nel processo dell'app (non nella schermata): continua anche chiudendo
 * MG4 Clima. Se l'auto si spegne prima della fine, alla riaccensione NON si rimette niente (niente comandi a sorpresa).
 */
final class SbrinamentoRapido {
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static HvacClient client;
    private static volatile boolean active, busy;
    private static volatile long endsAt;
    /** Valori prima di partire e cosa è stato cambiato davvero. */
    private static HvacClient.State before;
    private static final List<String> changed = new ArrayList<>();
    private static Context app;
    private static final Runnable timeout = () -> stop("tempo scaduto");
    /** Ultimo esito per il controllo automatico (verifica.sbrinamentoRapido). */
    static volatile String lastCheck = Verifiche.NA + " (sbrinamento rapido non ancora usato)";

    private SbrinamentoRapido() {
    }

    static boolean active() {
        return active;
    }

    /** Minuti che mancano (arrotondati per eccesso), 0 se spento. */
    static int minutesLeft() {
        if (!active) return 0;
        long ms = endsAt - SystemClock.elapsedRealtime();
        return ms <= 0 ? 0 : (int) ((ms + 59_999) / 60_000);
    }

    /** Tasto: acceso → spento (ripristino), spento → acceso. */
    static void toggle(Context c) {
        if (busy) return;
        if (active) stop("tasto premuto di nuovo");
        else start(c);
    }

    private static HvacClient client(Context c) {
        if (app == null) app = c.getApplicationContext();
        if (client == null || !client.running()) {
            client = new HvacClient(app);
            client.setSwapSeats(Store.swapSeats(app));
            client.startLight();
        }
        return client;
    }

    /** Stato letto dal servizio, aspettando il collegamento (al massimo 3 s). Thread di lavoro. */
    private static HvacClient.State read(HvacClient h) {
        HvacClient.State s = h.readNow();
        for (int i = 0; i < 15 && !s.connected; i++) {
            SystemClock.sleep(200);
            s = h.readNow();
        }
        return s;
    }

    private static void start(Context c) {
        HvacClient h = client(c);
        busy = true;
        h.post(() -> {
            try {
                HvacClient.State s = read(h);
                if (!s.usable()) {
                    Store.event(app, "clima.sbrinamentoRapido: non partito (clima non disponibile: auto spenta o servizio non pronto)");
                    lastCheck = Verifiche.NA + " (clima non disponibile)";
                    return;
                }
                before = s;
                changed.clear();
                List<String> skipped = new ArrayList<>();
                Store.event(app, "clima.sbrinamentoRapido: prima · " + text(s));
                if (s.power != 1) step(h, "accensione", HvacClient.SET_POWER_PRESS, 1, skipped, true);
                if (s.frontDefrost != 1) step(h, "parabrezza", HvacClient.FRONT_DEFROST_OPEN, null, skipped, true);
                if (s.rearDefrost != 1) step(h, "lunotto", HvacClient.REAR_DEFROST_OPEN, null, skipped, true);
                HvacClient.State m = h.readNow();
                if (m.fan != s.fanMax) step(h, "ventola al massimo", HvacClient.SET_AIR_VOLUME, s.fanMax, skipped, s.fan != s.fanMax);
                if (m.blowerMode != 4) step(h, "aria sul parabrezza", HvacClient.SET_BLOWER_MODE, 4, skipped, s.blowerMode != 4);
                m = h.readNow();
                if (m.ac != 1) step(h, "A/C", HvacClient.SET_AC_PRESS, 1, skipped, true);
                SystemClock.sleep(700);
                HvacClient.State after = h.readNow();
                int min = Store.quickDefrostMinutes(app);
                active = true;
                endsAt = SystemClock.elapsedRealtime() + min * 60_000L;
                Store.setQuickDefrostPending(app, true);
                main.removeCallbacks(timeout);
                main.postDelayed(timeout, min * 60_000L);
                Store.event(app, "clima.sbrinamentoRapido: dopo · " + text(after) + " · cambiati: " + changed
                        + (skipped.isEmpty() ? "" : " · saltati (non presenti su questa auto): " + skipped)
                        + " · ripristino tra " + min + " min");
                lastCheck = check(after, skipped);
                Store.event(app, "verifica.sbrinamentoRapido: " + lastCheck);
            } catch (Throwable e) {
                Store.event(app, "clima.sbrinamentoRapido: errore " + e);
            } finally {
                busy = false;
            }
        });
    }

    /** Controllo automatico: dopo la partenza devono essere accesi i pezzi che l'auto ha. */
    private static String check(HvacClient.State a, List<String> skipped) {
        List<String> ko = new ArrayList<>();
        if (a.frontDefrost != 1 && !skipped.contains("parabrezza")) ko.add("parabrezza");
        if (a.rearDefrost != 1 && !skipped.contains("lunotto")) ko.add("lunotto");
        if (a.ac != 1 && !skipped.contains("A/C")) ko.add("A/C");
        // ventola e direzione: con lo sbrinamento acceso alcune auto le decidono da sole, si scrivono e basta
        String info = " (ventola " + a.fan + "/" + a.fanMax + ", direzione " + a.blowerMode + ")";
        if (!ko.isEmpty()) return Verifiche.KO + " non accesi: " + ko + info;
        return Verifiche.OK + " comandi presenti: " + (5 - skipped.size()) + " di 5"
                + (skipped.isEmpty() ? "" : ", mancanti: " + skipped) + info;
    }

    /** Un comando: se l'auto non ce l'ha si salta. remember = da rimettere com'era alla fine. */
    private static void step(HvacClient h, String what, int code, Integer arg, List<String> skipped, boolean remember) {
        try {
            h.send(code, arg);
            if (remember && !changed.contains(what)) changed.add(what);
        } catch (Throwable e) {
            skipped.add(what);
        }
        SystemClock.sleep(400);
    }

    static void stop(String why) {
        main.removeCallbacks(timeout);
        if (!active) return;
        active = false;
        HvacClient h = client;
        HvacClient.State b = before;
        if (h == null || b == null) return;
        busy = true;
        h.post(() -> {
            List<String> done = new ArrayList<>(), skipped = new ArrayList<>();
            try {
                HvacClient.State s = h.readNow();
                if (!s.usable()) {
                    Store.event(app, "clima.sbrinamentoRapido: ripristino non fatto (" + why + ", clima non disponibile)");
                    return;
                }
                // prima gli sbrinamenti (spegnendoli l'auto rimette da sola ventola e direzione di prima)
                if (changed.contains("parabrezza") && s.frontDefrost == 1) back(h, "parabrezza", HvacClient.FRONT_DEFROST_CLOSE, null, done, skipped);
                if (changed.contains("lunotto") && s.rearDefrost == 1) back(h, "lunotto", HvacClient.REAR_DEFROST_CLOSE, null, done, skipped);
                s = h.readNow();
                if (changed.contains("ventola al massimo") && b.fan >= s.fanMin && b.fan <= s.fanMax && s.fan != b.fan)
                    back(h, "ventola " + b.fan, HvacClient.SET_AIR_VOLUME, b.fan, done, skipped);
                if (changed.contains("aria sul parabrezza") && b.blowerMode >= 0 && b.blowerMode <= 6 && s.blowerMode != b.blowerMode)
                    back(h, "direzione " + b.blowerMode, HvacClient.SET_BLOWER_MODE, b.blowerMode, done, skipped);
                s = h.readNow();
                if (changed.contains("A/C") && b.ac == 0 && s.ac == 1) back(h, "A/C", HvacClient.SET_AC_PRESS, 1, done, skipped);
                if (b.auto == 1 && s.auto == 0) back(h, "AUTO", HvacClient.SET_AUTO_PRESS, 1, done, skipped);
                s = h.readNow();
                if (changed.contains("accensione") && b.power == 0 && s.power == 1) back(h, "spegnimento", HvacClient.SET_POWER_PRESS, 1, done, skipped);
                SystemClock.sleep(700);
                HvacClient.State a = h.readNow();
                Store.event(app, "clima.sbrinamentoRapido: ripristino (" + why + ") · rimessi: " + done
                        + (skipped.isEmpty() ? "" : " · non riusciti: " + skipped) + " · ora " + text(a));
                boolean ok = skipped.isEmpty() && (!changed.contains("parabrezza") || a.frontDefrost == b.frontDefrost)
                        && (!changed.contains("lunotto") || a.rearDefrost == b.rearDefrost)
                        && (!changed.contains("A/C") || a.ac == b.ac) && (!changed.contains("accensione") || a.power == b.power);
                lastCheck = (ok ? Verifiche.OK + " ripristino completo" : Verifiche.KO + " ripristino incompleto") + " (" + why + ")";
                Store.event(app, "verifica.sbrinamentoRapido: " + lastCheck);
            } catch (Throwable e) {
                Store.event(app, "clima.sbrinamentoRapido: errore nel ripristino " + e);
            } finally {
                Store.setQuickDefrostPending(app, false);
                changed.clear();
                before = null;
                busy = false;
                h.stop();
                if (client == h) client = null;
            }
        });
    }

    private static void back(HvacClient h, String what, int code, Integer arg, List<String> done, List<String> skipped) {
        try {
            h.send(code, arg);
            done.add(what);
        } catch (Throwable e) {
            skipped.add(what);
        }
        SystemClock.sleep(400);
    }

    /** Alla partenza del servizio: uno sbrinamento rimasto a metà (auto spenta prima della fine) non si rimette. */
    static void onServiceStart(Context c) {
        if (!Store.quickDefrostPending(c)) return;
        Store.setQuickDefrostPending(c, false);
        Store.event(c, "clima.sbrinamentoRapido: finito con lo spegnimento dell'auto, niente ripristino automatico");
    }

    private static String text(HvacClient.State s) {
        return "acceso " + s.power + " · parabrezza " + s.frontDefrost + " · lunotto " + s.rearDefrost + " · ventola "
                + s.fan + " · direzione " + s.blowerMode + " · A/C " + s.ac + " · AUTO " + s.auto;
    }
}
