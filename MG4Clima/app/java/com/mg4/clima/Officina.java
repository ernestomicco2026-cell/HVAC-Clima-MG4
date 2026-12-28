// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Officina comune di tutte le app MG4 (2.0.2: seguita; 2.0.3: unica, accendibile e spegnibile anche da Clima).
 * Settings.Global si legge anche prima dello sblocco; lo stato di Clima sta nella memoria protetta (Store).
 * Mentre è attiva: torna il clima originale (sostituzione sospesa), niente aggiornamenti, niente Novità né avvisi.
 * Alla fine (scadenza o «Termina», anche da un'altra app) tutto riparte da solo.
 */
final class Officina {
    static final String CHIAVE = "mg4_officina_fino", CHIAVE_DA = "mg4_officina_da";
    private static volatile String comune = "";
    private static volatile boolean inAscolto;
    private static volatile Handler h;
    /** Ultimo stato scritto nel log (null = ancora nessuno) e giorno dell'ultima riga «ancora accesa». */
    private static Boolean statoScritto;
    private static long giornoScritto = -1, fineScritta;

    private Officina() {}

    /** Dal servizio di accessibilità: passaggio dalla vecchia officina, prima lettura, ascolto e controllo ogni minuto. */
    static synchronized void ascolta(Context c) {
        final Context app = c.getApplicationContext();
        passaggio(app);
        if (h == null) {
            HandlerThread t = new HandlerThread("mg4-clima-officina");
            t.start();
            h = new Handler(t.getLooper());
        }
        leggi(app, "avvio");
        if (!inAscolto) {
            try {
                app.getContentResolver().registerContentObserver(Settings.Global.getUriFor(CHIAVE), false,
                        new ContentObserver(h) {
                            @Override
                            public void onChange(boolean self) {
                                leggi(app, "cambio");
                            }
                        });
                inAscolto = true;
            } catch (Throwable e) {
                Store.event(app, "officina: ascolto non riuscito (" + e.getClass().getSimpleName() + ")");
            }
            h.postDelayed(new Runnable() {   // scadenza e riga giornaliera, senza riavviare l'auto
                @Override
                public void run() {
                    leggi(app, "controllo");
                    h.postDelayed(this, 60_000);
                }
            }, 60_000);
        }
    }

    /** Passaggio dalla vecchia officina propria (2.0.2 e prima) alla chiave comune. Una volta sola. */
    static void passaggio(Context app) {
        long ora = System.currentTimeMillis();
        long vecchia = Store.bypassUntil(app);
        if (!OfficinaRegole.eraOfficina(vecchia, ora)) return;
        long scrivi = OfficinaRegole.passaggio(vecchia, testo(app), ora);
        boolean ok = true;
        if (scrivi > 0) ok = scrivi(app, scrivi);
        if (ok) Store.bypass(app, 0);   // cancellata solo se la comune l'ha presa (o era già più lontana)
        Store.event(app, "officina.passaggio: vecchia officina di Clima fino al " + data(vecchia) + " → "
                + (scrivi > 0 ? (ok ? "scritta nella chiave comune" : "chiave comune non scritta (manca il permesso): vecchia tenuta")
                : "chiave comune già più lontana") + (ok ? " · vecchio stato cancellato" : ""));
    }

    private static String testo(Context c) {
        try {
            String v = Settings.Global.getString(c.getContentResolver(), CHIAVE);
            return v == null ? "" : v;
        } catch (Throwable e) {
            return "";
        }
    }

    private static String da(Context c) {
        try {
            String v = Settings.Global.getString(c.getContentResolver(), CHIAVE_DA);
            return v == null || v.trim().isEmpty() ? "?" : v.trim();
        } catch (Throwable e) {
            return "?";
        }
    }

    /** Rilegge la chiave e scrive «officina.stato» solo quando cambia (mentre è attiva, al massimo una riga al giorno). */
    static synchronized void leggi(Context app, String quando) {
        comune = testo(app);
        long ora = System.currentTimeMillis();
        long fine = OfficinaRegole.fineComune(comune, ora);
        boolean attiva = fine > 0;
        if (statoScritto == null || statoScritto != attiva || (attiva && fine != fineScritta)) {
            if (attiva) Store.event(app, "officina.stato = accesa da " + da(app) + " fino al " + data(fine) + " · clima originale ridato (sostituzione sospesa)");
            else if (statoScritto != null) {
                boolean scaduta = fineScritta > 0 && ora >= fineScritta && !"0".equals(comune.trim());
                Store.event(app, "officina.stato = spenta (" + (scaduta ? "scaduta" : "Termina da " + da(app)) + ") · MG4 Clima torna attiva");
                // gli aggiornamenti rimandati ripartono con la regola normale (su un altro thread, fuori dal lock)
                Remote.checkSoon(app);
                Updater.get(app).onWifi("fine officina");
            } else Store.event(app, "officina.stato = spenta (" + quando + ")");
            statoScritto = attiva;
            fineScritta = fine;
            giornoScritto = OfficinaRegole.giorno(ora);
        } else if (attiva && OfficinaRegole.giorno(ora) != giornoScritto) {
            Store.event(app, "officina.stato = accesa fino al " + data(fine) + " (riga del giorno)");
            giornoScritto = OfficinaRegole.giorno(ora);
        }
    }

    /** Clima può scrivere la chiave comune (WRITE_SECURE_SETTINGS con la firma platform). */
    static boolean puoScrivere(Context c) {
        try {
            return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Accende l'officina per tutte le app fino a «fino» (ms UTC). */
    static boolean scrivi(Context c, long fino) {
        try {
            Settings.Global.putString(c.getContentResolver(), CHIAVE_DA, c.getPackageName());
            boolean ok = Settings.Global.putString(c.getContentResolver(), CHIAVE, String.valueOf(fino));
            if (ok) leggi(c.getApplicationContext(), "accesa da Clima");
            return ok;
        } catch (Throwable e) {
            Store.event(c, "officina: chiave non scritta (" + e.getClass().getSimpleName() + ")");
            return false;
        }
    }

    /** «Termina»: scrive «0» per tutte le app (e toglie una vecchia officina di Clima rimasta, se c'è). */
    static boolean termina(Context c) {
        if (OfficinaRegole.eraOfficina(Store.bypassUntil(c), System.currentTimeMillis())) {
            Store.bypass(c, 0);
            Store.event(c, "officina: vecchia officina di Clima terminata");
        }
        try {
            Settings.Global.putString(c.getContentResolver(), CHIAVE_DA, c.getPackageName());
            boolean ok = Settings.Global.putString(c.getContentResolver(), CHIAVE, "0");
            if (ok) leggi(c.getApplicationContext(), "Termina");
            return ok;
        } catch (Throwable e) {
            Store.event(c, "officina: Termina non scritta (" + e.getClass().getSimpleName() + ")");
            return false;
        }
    }

    /** Apre MG4 Store (quando Clima non può scrivere la chiave). */
    static boolean apriStore(Context c) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage("com.mg4.store");
            if (i == null) return false;
            c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Ultimo valore letto (se il servizio non è partito, lo legge al momento). */
    private static String comune(Context c) {
        return inAscolto ? comune : testo(c);
    }

    static long fineComune(Context c) {
        return OfficinaRegole.fineComune(comune(c), System.currentTimeMillis());
    }

    static boolean comuneAttiva(Context c) {
        return fineComune(c) > 0;
    }

    /** Clima in officina (c'è solo quella comune; una vecchia rimasta perché la chiave non si è potuta scrivere conta lo stesso). */
    static boolean attiva(Context c) {
        return comuneAttiva(c) || OfficinaRegole.eraOfficina(Store.bypassUntil(c), System.currentTimeMillis());
    }

    /** Fine dell'officina in corso (comune o vecchia rimasta), 0 se spenta. */
    static long fine(Context c) {
        long v = Store.bypassUntil(c);
        return Math.max(fineComune(c), OfficinaRegole.eraOfficina(v, System.currentTimeMillis()) ? v : 0);
    }

    static String verifica(Context c) {
        boolean meta = false;
        try {
            android.content.pm.ApplicationInfo ai = c.getPackageManager().getApplicationInfo(c.getPackageName(),
                    PackageManager.GET_META_DATA);
            meta = ai.metaData != null && "1".equals(String.valueOf(ai.metaData.get("mg4.officina_comune")));
        } catch (Throwable ignored) {
        }
        String v = comune(c).trim();
        long fine = fineComune(c);
        String r = "chiave letta (" + (v.isEmpty() ? "vuota" : v) + ") · permesso di scrivere " + (puoScrivere(c) ? "sì" : "no")
                + " · osservatore " + (inAscolto ? "sì" : "no (servizio non partito)") + " · "
                + (fine > 0 ? "accesa fino al " + data(fine) + " da " + da(c) + " · clima originale ridato (sostituzione sospesa)"
                : "spenta · sostituzione normale");
        if (!meta) return Verifiche.KO + " meta-data mg4.officina_comune assente · " + r;
        if (OfficinaRegole.eraOfficina(Store.bypassUntil(c), System.currentTimeMillis()))
            return Verifiche.KO + " vecchia officina di Clima ancora salvata · " + r;
        return Verifiche.OK + " " + r;
    }

    static String data(long ms) {
        return new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date(ms));
    }
}
