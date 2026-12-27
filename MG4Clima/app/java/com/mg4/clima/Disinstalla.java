// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/**
 * 2.0.2 (issue launcher SWI133 #6): disinstallazione di MG4 Clima con la stessa strada di MG4 Store.
 * <p>
 * Prima (fino alla 2.0.1) il ricevitore dell'esito era legato alla schermata: dopo il ripristino (pannello tolto,
 * accessibilità tolta) la schermata si chiudeva e il ricevitore spariva con lei, quindi l'esito di PackageInstaller
 * non arrivava a nessuno (nei log solo «disinstallazione richiesta» e il ripristino) e la conferma di sistema, se
 * serviva, non veniva aperta. Ora, come nello Store: ricevitore sul contesto dell'app, azione e codice propri, conferma
 * di sistema aperta dall'app, esito sempre nel log. Se entro {@link #ATTESA_MS} non arriva niente si considera non
 * riuscita: accessibilità rimessa e messaggio con «Disinstalla da MG4 Store».
 */
final class Disinstalla {
    static final long ATTESA_MS = 45_000;
    private static final String AZIONE = "com.mg4.clima.DISINSTALLA_ESITO";
    private static final Handler main = new Handler(Looper.getMainLooper());
    /** Una sola richiesta alla volta (un secondo tocco entro il tempo massimo non registra un altro ricevitore). */
    private static boolean inCorso;

    private Disinstalla() {}

    /** Dal thread principale, dopo {@link Ripristino#prima}. */
    static void avvia(Context c) {
        final Context app = c.getApplicationContext();
        if (inCorso) {
            Store.event(app, "disinstallazione già in corso: richiesta ignorata");
            return;
        }
        inCorso = true;
        final String pkg = app.getPackageName();
        final boolean[] finito = {false};
        final BroadcastReceiver[] rr = new BroadcastReceiver[1];
        final Runnable nessunaRisposta = () -> {
            if (finito[0]) return;
            finito[0] = true;
            togli(app, rr[0]);
            fallita(app, L.s(R.string.a_uninstall_noanswer), "nessuna risposta in " + (ATTESA_MS / 1000) + " s");
        };
        rr[0] = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent i) {
                int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
                String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent conferma = i.getParcelableExtra(Intent.EXTRA_INTENT);
                    boolean aperta = false;
                    if (conferma != null) try {
                        app.startActivity(conferma.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        aperta = true;
                    } catch (Throwable ignored) {
                    }
                    Store.event(app, "disinstallazione esito: " + descrivi(st, msg)
                            + (aperta ? " · conferma di sistema aperta" : " · conferma di sistema non apribile"));
                    if (aperta) {   // si aspetta la risposta dopo la conferma: il tempo massimo riparte da qui
                        main.removeCallbacks(nessunaRisposta);
                        main.postDelayed(nessunaRisposta, ATTESA_MS);
                        return;
                    }
                }
                if (finito[0]) return;
                finito[0] = true;
                main.removeCallbacks(nessunaRisposta);
                togli(app, this);
                if (st == PackageInstaller.STATUS_SUCCESS) {
                    Store.event(app, "disinstallazione esito: " + descrivi(st, msg));
                    return;
                }
                fallita(app, msg == null || msg.isEmpty() ? L.f(R.string.a_uninstall_code, st) : msg, descrivi(st, msg));
            }
        };
        try {
            // solo chi ha DELETE_PACKAGES (il sistema) può mandare l'esito: un'altra app non può fingere una risposta
            app.registerReceiver(rr[0], new IntentFilter(AZIONE), android.Manifest.permission.DELETE_PACKAGES, null);
            PendingIntent pi = PendingIntent.getBroadcast(app, AZIONE.hashCode(),
                    new Intent(AZIONE).setPackage(pkg), PendingIntent.FLAG_UPDATE_CURRENT);
            Store.event(app, "disinstallazione: chiesta a PackageInstaller (come MG4 Store)");
            main.postDelayed(nessunaRisposta, ATTESA_MS);
            app.getPackageManager().getPackageInstaller().uninstall(pkg, pi.getIntentSender());
        } catch (Throwable e) {
            if (finito[0]) return;
            finito[0] = true;
            main.removeCallbacks(nessunaRisposta);
            togli(app, rr[0]);
            fallita(app, e.getClass().getSimpleName(), "PackageInstaller non usabile: " + e.getClass().getSimpleName());
        }
    }

    /** Testo dell'esito per il log (senza Android a parte le costanti). */
    static String descrivi(int st, String msg) {
        String nome;
        switch (st) {
            case PackageInstaller.STATUS_SUCCESS: nome = "riuscita"; break;
            case PackageInstaller.STATUS_PENDING_USER_ACTION: nome = "serve la conferma"; break;
            case PackageInstaller.STATUS_FAILURE_ABORTED: nome = "annullata"; break;
            case PackageInstaller.STATUS_FAILURE_BLOCKED: nome = "bloccata dal sistema"; break;
            case PackageInstaller.STATUS_FAILURE_CONFLICT: nome = "conflitto"; break;
            case PackageInstaller.STATUS_FAILURE_STORAGE: nome = "problema di memoria"; break;
            default: nome = "non riuscita";
        }
        return nome + " (codice " + st + (msg == null || msg.isEmpty() ? "" : ", " + msg) + ")";
    }

    private static void fallita(Context app, String perUtente, String motivo) {
        Store.event(app, "disinstallazione esito: non riuscita · " + motivo + " · indicato «Disinstalla da MG4 Store»");
        Verifiche.disinstalla = Verifiche.KO + " disinstallazione non riuscita: " + motivo;
        Ripristino.undo(app);   // MG4 Clima resta: torna attiva come prima
        main.post(() -> Toast.makeText(app, L.f(R.string.a_uninstall_failed, perUtente), Toast.LENGTH_LONG).show());
    }

    private static void togli(Context app, BroadcastReceiver r) {
        inCorso = false;   // esito, errore o tempo scaduto: si può richiedere di nuovo
        if (r == null) return;
        try {
            app.unregisterReceiver(r);
        } catch (Throwable ignored) {
        }
    }
}
