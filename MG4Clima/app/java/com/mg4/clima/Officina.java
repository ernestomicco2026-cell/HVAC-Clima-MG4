// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 2.0.2: officina comune con MG4 Store. Clima legge la chiave {@link #CHIAVE} all'avvio e ne segue i cambi;
 * non la scrive mai (la sua officina resta nelle sue preferenze). Regole in {@link OfficinaRegole}.
 */
final class Officina {
    static final String CHIAVE = "mg4_officina_fino";
    private static volatile String comune = "";
    private static volatile boolean inAscolto;

    private Officina() {}

    /** Dal servizio di accessibilità: prima lettura e ascolto dei cambi. Una volta sola. */
    static synchronized void ascolta(Context c) {
        final Context app = c.getApplicationContext();
        leggi(app, "avvio");
        if (inAscolto) return;
        try {
            app.getContentResolver().registerContentObserver(Settings.Global.getUriFor(CHIAVE), false,
                    new ContentObserver(new Handler(Looper.getMainLooper())) {
                        @Override
                        public void onChange(boolean self) {
                            leggi(app, "cambio");
                        }
                    });
            inAscolto = true;
        } catch (Throwable e) {
            Store.event(app, "officina.comune: ascolto non riuscito (" + e.getClass().getSimpleName() + ")");
        }
    }

    private static void leggi(Context app, String quando) {
        String v;
        try {
            v = Settings.Global.getString(app.getContentResolver(), CHIAVE);
        } catch (Throwable e) {
            v = null;
        }
        comune = v == null ? "" : v;
        long fine = OfficinaRegole.fineComune(comune, System.currentTimeMillis());
        Store.event(app, "officina.comune: " + quando + " · " + (fine > 0 ? "attiva fino al " + data(fine)
                : comune.trim().isEmpty() ? "nessuna" : "nessuna (valore " + breve(comune) + " vuoto, 0 o passato)"));
    }

    /** Ultimo valore letto (se il servizio non è partito, lo legge al momento). */
    private static String comune(Context c) {
        if (!inAscolto) try {
            String v = Settings.Global.getString(c.getContentResolver(), CHIAVE);
            return v == null ? "" : v;
        } catch (Throwable e) {
            return "";
        }
        return comune;
    }

    static long fineComune(Context c) {
        return OfficinaRegole.fineComune(comune(c), System.currentTimeMillis());
    }

    static boolean comuneAttiva(Context c) {
        return fineComune(c) > 0;
    }

    static String fonte(Context c) {
        return OfficinaRegole.fonte(Store.bypassUntil(c), comune(c), System.currentTimeMillis());
    }

    /** Clima in officina: la sua OPPURE quella comune. */
    static boolean attiva(Context c) {
        return OfficinaRegole.attiva(Store.bypassUntil(c), comune(c), System.currentTimeMillis());
    }

    static String verifica(Context c) {
        String f = fonte(c);
        boolean meta = false;
        try {
            android.content.pm.ApplicationInfo ai = c.getPackageManager().getApplicationInfo(c.getPackageName(),
                    android.content.pm.PackageManager.GET_META_DATA);
            meta = ai.metaData != null && "1".equals(String.valueOf(ai.metaData.get("mg4.officina_comune")));
        } catch (Throwable ignored) {
        }
        if (!meta) return Verifiche.KO + " meta-data mg4.officina_comune assente · fonte " + f;
        String ascolto = inAscolto ? "chiave comune seguita" : "chiave comune letta al momento (servizio non partito)";
        if (OfficinaRegole.NESSUNA.equals(f)) return Verifiche.OK + " nessuna officina · " + ascolto;
        long fine = Math.max(OfficinaRegole.propriaAttiva(Store.bypassUntil(c), System.currentTimeMillis())
                ? Store.bypassUntil(c) : 0, fineComune(c));
        return Verifiche.OK + " in officina fino al " + data(fine) + " · fonte " + f + " · sostituzione sospesa · " + ascolto;
    }

    static String data(long ms) {
        return new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date(ms));
    }

    private static String breve(String v) {
        String t = v.trim();
        return t.length() > 20 ? t.substring(0, 20) + "…" : t;
    }
}
