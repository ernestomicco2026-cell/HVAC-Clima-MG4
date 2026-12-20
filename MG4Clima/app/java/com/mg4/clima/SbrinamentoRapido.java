// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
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
    /** 1.5.4: stop chiesto mentre la partenza era in corso (null = nessuno). */
    private static volatile String cancelWhy;
    private static volatile long endsAt;
    /** Valori prima di partire e cosa è stato cambiato davvero. */
    private static HvacClient.State before;
    static final List<String> changed = new ArrayList<>();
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
        cancelWhy = null;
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
                HvacClient.State after = commands(link(h), s, skipped);
                int min = Store.quickDefrostMinutes(app);
                active = true;
                endsAt = SystemClock.elapsedRealtime() + min * 60_000L;
                Store.setQuickDefrostPending(app, true);
                main.removeCallbacks(timeout);
                main.postDelayed(timeout, min * 60_000L);
                Store.event(app, "clima.sbrinamentoRapido: dopo · " + text(after) + " · cambiati: " + changed
                        + (skipped.isEmpty() ? "" : " · saltati (non presenti su questa auto): " + skipped)
                        + " · tempi: " + lastTiming + " · ripristino tra " + min + " min");
                lastCheck = check(after, skipped);
                Store.event(app, "verifica.sbrinamentoRapido: " + lastCheck);
            } catch (Throwable e) {
                Store.event(app, "clima.sbrinamentoRapido: errore " + e);
            } finally {
                busy = false;
                String why = cancelWhy;
                cancelWhy = null;
                if (why != null && active) stop(why + ", durante la partenza");
            }
        });
    }

    /** Collegamento al clima: comandi e letture (nelle prove sul banco c'è un'auto finta). */
    interface Link {
        void send(int cmd, Integer arg) throws Exception;

        HvacClient.State read();
    }

    private static Link link(HvacClient h) {
        return new Link() {
            @Override
            public void send(int cmd, Integer arg) throws Exception {
                h.send(cmd, arg);
            }

            @Override
            public HvacClient.State read() {
                return h.readNow();
            }
        };
    }

    /** 1.5.4: tempi dell'ultima partenza, per il log (accensione confermata, nuovo tentativo). */
    static volatile String lastTiming = "";

    /**
     * I comandi della partenza, a partire dallo stato {@code s}. Restituisce lo stato riletto alla fine. Thread di lavoro.
     * 1.5.4: con il clima spento l'auto ignora parabrezza e lunotto mandati insieme all'accensione (log SWI69 del 13/12):
     * prima l'accensione, poi si aspetta di rileggerla accesa (al massimo 3 s), poi il resto. Dopo 1,5 s si rilegge e
     * si riprova UNA volta parabrezza e lunotto rimasti spenti.
     */
    static HvacClient.State commands(Link h, HvacClient.State s, List<String> skipped) {
        List<String> times = new ArrayList<>();
        // è un pulsante: si preme solo con il clima letto spento (con -1 = non letto, mai al buio)
        boolean seenOn = s.power == 1;
        if (s.power == 0) {
            step(h, "accensione", HvacClient.SET_POWER_PRESS, 1, skipped, true);
            seenOn = waitOn(h, times);
        }
        boolean front = s.frontDefrost != 1, rear = s.rearDefrost != 1;
        if (front) step(h, "parabrezza", HvacClient.FRONT_DEFROST_OPEN, null, skipped, true);
        if (rear) step(h, "lunotto", HvacClient.REAR_DEFROST_OPEN, null, skipped, true);
        HvacClient.State m = h.read();
        if (m.fan != s.fanMax) step(h, "ventola al massimo", HvacClient.SET_AIR_VOLUME, s.fanMax, skipped, s.fan != s.fanMax);
        if (m.blowerMode != 4) step(h, "aria sul parabrezza", HvacClient.SET_BLOWER_MODE, 4, skipped, s.blowerMode != 4);
        m = h.read();
        if (m.ac != 1) step(h, "A/C", HvacClient.SET_AC_PRESS, 1, skipped, true);
        SystemClock.sleep(1500);
        HvacClient.State a = h.read();
        List<String> again = new ArrayList<>();
        if (front && a.frontDefrost != 1 && !skipped.contains("parabrezza")) again.add("parabrezza");
        if (rear && a.rearDefrost != 1 && !skipped.contains("lunotto")) again.add("lunotto");
        if (!again.isEmpty()) {
            if (seenOn && a.power == 0) {   // visto acceso e poi spento nel frattempo: si riaccende prima di riprovare
                step(h, "accensione", HvacClient.SET_POWER_PRESS, 1, skipped, true);
                waitOn(h, times);
            }
            if (again.contains("parabrezza")) step(h, "parabrezza", HvacClient.FRONT_DEFROST_OPEN, null, skipped, true);
            if (again.contains("lunotto")) step(h, "lunotto", HvacClient.REAR_DEFROST_OPEN, null, skipped, true);
            SystemClock.sleep(1500);
            a = h.read();
            times.add("nuovo tentativo " + again);
        }
        if (times.isEmpty()) times.add(s.power == 1 ? "clima già acceso" : "accensione non letta, non premuta");
        lastTiming = String.join(" · ", times);
        return a;
    }

    /** Aspetta di rileggere il clima acceso, al massimo 3 s; il tempo va in {@code times}. true = confermato. */
    private static boolean waitOn(Link h, List<String> times) {
        long t0 = SystemClock.elapsedRealtime();
        while (SystemClock.elapsedRealtime() - t0 < 3000) {
            if (h.read().power == 1) {
                times.add("accensione confermata dopo " + (SystemClock.elapsedRealtime() - t0) + " ms");
                return true;
            }
            SystemClock.sleep(100);
        }
        times.add("accensione non confermata entro 3 s");
        return false;
    }

    /** Controllo automatico: dopo la partenza devono essere accesi i pezzi che l'auto ha. */
    static String check(HvacClient.State a, List<String> skipped) {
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
    private static void step(Link h, String what, int code, Integer arg, List<String> skipped, boolean remember) {
        try {
            h.send(code, arg);
            if (remember && !changed.contains(what)) changed.add(what);
        } catch (Throwable e) {
            if (!skipped.contains(what)) skipped.add(what);
        }
        SystemClock.sleep(400);
    }

    static void stop(String why) {
        main.removeCallbacks(timeout);
        if (!active) {
            if (busy) cancelWhy = why;   // 1.5.4: partenza ancora in corso: si rimette tutto appena finisce
            return;
        }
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
