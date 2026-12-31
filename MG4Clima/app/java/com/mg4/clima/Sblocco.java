// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserManager;

import java.util.List;

/**
 * 2.0.4, regola comune «avvio prima dello sblocco». All'accensione Android parte bloccato: per qualche secondo la memoria
 * normale dell'app (CE: preferenze di sempre, getFilesDir, getCacheDir, memoria esterna) non c'è e chi la legge va in
 * crash (IllegalStateException). Ogni accesso alla memoria normale passa da {@link #ce}; i lavori che la usano si
 * registrano con {@link #dopo} e partono una volta sola allo sblocco (ACTION_USER_UNLOCKED, o il primo controllo che
 * trova l'utente sbloccato). Le informazioni comuni si leggono solo da Settings.Global; lo stato di MG4 Clima che serve
 * prima dello sblocco sta già nella memoria protetta ({@link Store#sp}, log). Regole e conti in {@link AvvioRegole}.
 */
final class Sblocco {
    private Sblocco() {
    }

    static volatile AvvioRegole regole = new AvvioRegole();
    private static volatile boolean pronto;
    private static boolean ascolto;
    private static Context app;
    /** Solo per le prove: null = si chiede a UserManager. */
    static volatile Boolean testSbloccato;

    private static final BroadcastReceiver ricevitore = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            pronto(c);
        }
    };

    /** L'utente è sbloccato? Se no, si ascolta lo sblocco (una volta). Thread qualsiasi. */
    static boolean pronto(Context c) {
        if (pronto) return true;
        boolean u = sbloccatoOra(c);
        if (u) {
            pronto = true;
            if (regole.bloccatoVisto()) allaFine(c);
        } else {
            regole.bloccato(SystemClock.elapsedRealtime() / 1000);
            ascolta(c);
        }
        return u;
    }

    /** Accesso alla memoria normale: true = si può. false = utente bloccato, accesso contato e tenuto fuori. */
    static boolean ce(Context c, String cosa) {
        if (pronto(c)) return true;
        regole.rinviato(cosa);
        return false;
    }

    /** Lavoro che usa la memoria normale: subito se l'utente è sbloccato, altrimenti allo sblocco (una volta per nome). */
    static void dopo(Context c, String nome, Runnable r) {
        if (pronto(c) || !regole.dopo(nome, r)) r.run();
    }

    private static boolean sbloccatoOra(Context c) {
        Boolean t = testSbloccato;
        if (t != null) return t;
        try {
            UserManager um = (UserManager) c.getSystemService(Context.USER_SERVICE);
            return um == null || um.isUserUnlocked();
        } catch (Throwable e) {
            return true;   // ripiego: come prima della 2.0.4
        }
    }

    private static synchronized void ascolta(Context c) {
        if (ascolto) return;
        ascolto = true;
        app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        try {
            app.registerReceiver(ricevitore, new IntentFilter(Intent.ACTION_USER_UNLOCKED), null, principale());
        } catch (Throwable t) {
            // senza ricevitore: si scopre lo sblocco al primo controllo (servizio, tema, schermata)
            final String n = t.getClass().getSimpleName();
            final Context a = app;
            principale().post(() -> Store.event(a, "clima.avvio: ascolto dello sblocco non riuscito (" + n + ")"));
        }
    }

    /**
     * Sblocco: la riga clima.avvio (una per accensione) e i lavori rimandati, una volta sola. Tutto sul thread principale,
     * mai dentro chi ha chiesto: pronto() si chiama anche da dentro i lock di Tema e Store, e Store.event da lì li
     * prenderebbe in ordine inverso (blocco reciproco trovato al banco).
     */
    private static void allaFine(Context c) {
        final List<Runnable> l = regole.sblocco(SystemClock.elapsedRealtime() / 1000);
        if (l == null) return;   // già fatto
        final Context a = app != null ? app : c.getApplicationContext();
        principale().post(() -> {
            smetti(a);
            Store.event(a, "clima.avvio: " + regole.rigaSblocco());
            for (Runnable r : l) {
                try {
                    r.run();
                } catch (Throwable t) {
                    Store.event(a, "clima.avvio: lavoro rimandato non riuscito (" + t.getClass().getSimpleName() + ")");
                }
            }
        });
    }

    private static synchronized void smetti(Context a) {
        if (!ascolto) return;
        ascolto = false;
        try {
            a.unregisterReceiver(ricevitore);
        } catch (Throwable ignored) {
        }
    }

    private static Handler principale() {
        return new Handler(Looper.getMainLooper());
    }

    /** verifica.avvioBloccato. */
    static String verifica() {
        String t = regole.verifica(SystemClock.elapsedRealtime() / 1000);
        return regole.esito() == 1 ? Verifiche.OK + " " + t : Verifiche.NA + " (" + t + ")";
    }

    /** Solo per le prove. */
    static void resetForTest() {
        pronto = false;
        testSbloccato = null;
        regole = new AvvioRegole();
        synchronized (Sblocco.class) {
            if (ascolto && app != null) {
                try {
                    app.unregisterReceiver(ricevitore);
                } catch (Throwable ignored) {
                }
            }
            ascolto = false;
        }
    }
}
