// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/**
 * 1.5.0: regola degli scaricamenti uguale per tutte le app MG4 (decisione di Ernesto del 06/12).
 * <ul>
 *   <li>Wi-Fi = rete con NOT_METERED oppure TRANSPORT_WIFI; tutto il resto è la connessione dati dell'auto.
 *       Se la rete non si legge (servizio assente, permesso mancante, nessuna rete) si tratta come dati.</li>
 *   <li>In Wi-Fi gli aggiornamenti si scaricano da soli; con i dati si chiede prima (vedi {@link Updater}).</li>
 *   <li>Quando torna il Wi-Fi: richiamata della rete e lavoro pianificato con NETWORK_TYPE_UNMETERED ({@link AttesaWifi}).</li>
 * </ul>
 */
final class Rete {
    static final int WIFI = 1, DATI = 2;
    private static final int JOB_ID = 4510;

    private Rete() {
    }

    /** Tipo e spiegazione per i log, letti adesso. */
    static final class Stato {
        final int tipo;
        final String come;
        /** false se la rete non si è potuta leggere (allora vale come dati). */
        final boolean letta;

        Stato(int tipo, String come, boolean letta) {
            this.tipo = tipo;
            this.come = come;
            this.letta = letta;
        }

        boolean wifi() {
            return tipo == WIFI;
        }

        String nome() {
            return tipo == WIFI ? "wifi" : "dati";
        }
    }

    /** Rete attiva adesso (thread qualsiasi). */
    static Stato now(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return new Stato(DATI, "servizio di rete assente, vale come dati", false);
            Network n = cm.getActiveNetwork();
            if (n == null) return new Stato(DATI, "nessuna rete attiva, vale come dati", true);
            return of(cm.getNetworkCapabilities(n));
        } catch (Throwable t) {
            return new Stato(DATI, "rete non letta (" + t.getClass().getSimpleName() + "), vale come dati", false);
        }
    }

    /** Regola su una rete: NOT_METERED o TRANSPORT_WIFI = Wi-Fi, tutto il resto = dati. */
    static Stato of(NetworkCapabilities nc) {
        if (nc == null) return new Stato(DATI, "rete senza caratteristiche, vale come dati", true);
        boolean unmetered = nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
        boolean wifi = nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        if (unmetered || wifi) return new Stato(WIFI, (wifi ? "TRANSPORT_WIFI" : "") + (wifi && unmetered ? " + " : "")
                + (unmetered ? "NOT_METERED" : ""), true);
        String t = nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "cellulare"
                : nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "ethernet a consumo"
                : nc.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) ? "bluetooth"
                : nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ? "vpn" : "altra";
        return new Stato(DATI, t + ", a consumo", true);
    }

    // ---- avviso quando torna il Wi-Fi -------------------------------------------------------------------------------
    private static boolean watching;
    private static volatile boolean lastWifi;

    /** Una volta per processo: chiama onWifi quando la rete passa da dati (o niente) a Wi-Fi. */
    static synchronized void watch(Context c, Runnable onWifi) {
        if (watching) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            lastWifi = now(c).wifi();
            cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override
                public void onCapabilitiesChanged(Network network, NetworkCapabilities nc) {
                    boolean w = of(nc).wifi();
                    boolean was = lastWifi;
                    lastWifi = w;
                    if (w && !was) onWifi.run();
                }

                @Override
                public void onLost(Network network) {
                    lastWifi = false;
                }
            });
            watching = true;
        } catch (Throwable t) {
            Store.event(c, "aggiornamento.rete: richiamata della rete non registrata (" + t.getClass().getSimpleName() + ")");
        }
    }

    /** Lavoro pianificato che parte solo con una rete non a consumo (Wi-Fi). */
    static void scheduleWifiJob(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            JobInfo ji = new JobInfo.Builder(JOB_ID, new ComponentName(c, AttesaWifi.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                    .build();
            int r = js.schedule(ji);
            Store.event(c, "aggiornamento.rete: lavoro in attesa del Wi-Fi " + (r == JobScheduler.RESULT_SUCCESS ? "pianificato" : "non pianificato"));
        } catch (Throwable t) {
            Store.event(c, "aggiornamento.rete: lavoro in attesa del Wi-Fi non pianificato (" + t.getClass().getSimpleName() + ")");
        }
    }

    static void cancelWifiJob(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js != null) js.cancel(JOB_ID);
        } catch (Throwable ignored) {
        }
    }

    static boolean wifiJobPending(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            return js != null && js.getPendingJob(JOB_ID) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- controllo automatico (verifica.rete) ----------------------------------------------------------------------
    /** Ultimo scaricamento: rete, se serviva chiedere e se c'era l'ok. Scritto da Updater. */
    private static volatile String lastDownload = "";
    private static volatile boolean broken;

    static void downloadStarted(String rete, boolean neededAsk, boolean ok) {
        lastDownload = rete + (neededAsk ? (ok ? " con l'ok" : " SENZA l'ok") : " senza bisogno di chiedere");
        if (neededAsk && !ok) broken = true;
    }

    /** ✓ / ✗ / non disponibile: la rete si legge e nessuno scaricamento è partito sui dati senza l'ok. */
    static String check(Context c) {
        Stato s = now(c);
        boolean ask = Store.askOnData(c);
        String rule = s.wifi() ? "scarica da solo" : ask ? "chiede prima" : "scarica (domanda spenta nelle impostazioni)";
        String tail = " · ultimo scaricamento: " + (lastDownload.isEmpty() ? "nessuno" : lastDownload)
                + (wifiJobPending(c) ? " · lavoro in attesa del Wi-Fi" : "");
        if (broken) return Verifiche.KO + " uno scaricamento è partito con i dati senza l'ok" + tail;
        if (!s.letta) return Verifiche.NA + " (" + s.come + ") · regola: chiede prima" + tail;
        return Verifiche.OK + " rete " + s.nome() + " (" + s.come + ") · regola: " + rule + tail;
    }
}
