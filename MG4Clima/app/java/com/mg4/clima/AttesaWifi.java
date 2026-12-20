// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.app.job.JobParameters;
import android.app.job.JobService;

/**
 * 1.5.0: lavoro pianificato con NETWORK_TYPE_UNMETERED. Il sistema lo fa partire solo quando c'è il Wi-Fi: riprende
 * lo scaricamento messo in pausa o rimandato perché c'era la connessione dati dell'auto.
 */
public final class AttesaWifi extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        Store.event(this, "aggiornamento.rete: wifi · lavoro pianificato partito");
        Updater.get(this).onWifi("lavoro pianificato");
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
