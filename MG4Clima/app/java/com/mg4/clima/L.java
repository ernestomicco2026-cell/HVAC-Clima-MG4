// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/**
 * Lingua di MG4 Clima (1.2.0, come il launcher MG4). "auto" segue la lingua di sistema dell'auto (se non è tra quelle tradotte si usa l'inglese);
 * altrimenti la lingua scelta nelle impostazioni. I testi sono in res/values-xx/strings.xml
 * (generati da tools/i18n.py).
 */
public final class L {
    public static final String AUTO = "auto";
    /** Lingue tradotte, con il loro nome nella lingua stessa. */
    public static final String[] CODES = {"it", "en", "es", "de", "pt", "fr", "tr", "pl"};
    public static final String[] NAMES = {"Italiano", "English", "Español", "Deutsch", "Português", "Français", "Türkçe", "Polski"};

    private static volatile Resources res, resEn, resIt;
    /** 2.0.2: contesto dell'app, per preparare i testi anche quando nessuna schermata è aperta. */
    private static volatile Context app;
    private static volatile Locale locale = Locale.ITALY;
    private static String systemTag = "";

    private L() {}

    /** Lingua di sistema dell'auto (quella che "auto" seguirebbe). */
    /** 1.4.2: lingua in uso nell'app (codice a due lettere: it, en, es, de, pt, fr, tr, pl). */
    public static String lang() {
        return locale.getLanguage();
    }

    public static Locale systemLocale() {
        Configuration sys = Resources.getSystem().getConfiguration();
        return sys.getLocales().isEmpty() ? Locale.getDefault() : sys.getLocales().get(0);
    }

    /** Codice effettivo: per "auto" la lingua di sistema se tradotta, altrimenti inglese. */
    public static String resolve(String pref) {
        return Testi.lingua(pref, systemLocale().getLanguage(), CODES);
    }

    public static String nameOf(String code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return NAMES[i];
        return code;
    }

    /** Prepara i testi per la lingua scelta. Restituisce true se la lingua è cambiata. */
    public static synchronized boolean init(Context c, String pref) {
        Context a = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        app = a;
        String code = resolve(pref);
        String tag = code + "|" + systemLocale().toLanguageTag();
        if (res != null && tag.equals(systemTag)) return false;
        systemTag = tag;
        Locale l = forCode(code);
        res = risorse(a, l);
        if (resEn == null) resEn = risorse(a, Locale.UK);
        if (resIt == null) resIt = risorse(a, Locale.ITALY);
        locale = l;
        return true;
    }

    private static Resources risorse(Context a, Locale l) {
        Configuration cfg = new Configuration(a.getResources().getConfiguration());
        cfg.setLocale(l);
        return a.createConfigurationContext(cfg).getResources();
    }

    /**
     * 2.0.2 (verifica.licenza vuota nei log): prepara i testi se non lo sono ancora. Da chiamare dove si parte senza
     * schermata (accessibilità, diagnostica, aggiornamenti). Non cambia la lingua se è già pronta.
     */
    public static void pronto(Context c) {
        if (res != null || c == null) return;
        try {
            init(c, Store.language(c));
        } catch (Throwable ignored) {
            // senza testi pronti s() prova comunque col contesto ricordato
        }
    }

    private static Locale forCode(String code) {
        switch (code) {
            case "it": return Locale.ITALY;
            case "en": return Locale.UK;
            case "es": return new Locale("es", "ES");
            case "de": return Locale.GERMANY;
            case "pt": return new Locale("pt", "PT");
            case "fr": return Locale.FRANCE;
            case "tr": return new Locale("tr", "TR");
            case "pl": return new Locale("pl", "PL");
            default: return new Locale(code);
        }
    }

    public static Locale locale() {
        return locale;
    }

    public static String s(int id) {
        if (res == null && app != null) pronto(app);
        // in ordine (stesse regole di Testi.scegli): si legge la lingua dopo solo se manca la prima
        String t = leggi(res, id);
        if (Testi.pieno(t)) return t;
        t = leggi(resEn, id);
        if (Testi.pieno(t)) return t;
        t = leggi(resIt, id);
        if (Testi.pieno(t)) return t;
        return Testi.scegli(null, null, null, nome(id));
    }

    /** 2.0.2: la voce ha un testo vero (nella lingua usata, in inglese o in italiano). */
    static boolean haTesto(Context c, int id) {
        pronto(c);
        return Testi.pieno(leggi(res, id)) || Testi.pieno(leggi(resEn, id)) || Testi.pieno(leggi(resIt, id));
    }

    private static String leggi(Resources r, int id) {
        if (r == null) return "";
        try {
            return r.getString(id);
        } catch (Throwable e) {
            return "";
        }
    }

    private static String nome(int id) {
        Resources r = res != null ? res : resEn;
        try {
            return r == null ? "" : r.getResourceEntryName(id);
        } catch (Throwable e) {
            return "";
        }
    }

    /**
     * 2.0.2, verifica.testi: lingua di sistema, lingua usata e quante voci mancano. Una voce è "vuota" se manca anche
     * in inglese e in italiano (si vedrebbe solo il suo nome).
     */
    static String verifica(Context c) {
        pronto(c);
        String sys = systemLocale().toLanguageTag();
        if (res == null) return Verifiche.KO + " testi non pronti · lingua di sistema " + sys;
        int tot = 0, italiano = 0, vuoti = 0;
        for (java.lang.reflect.Field f : R.string.class.getFields()) {
            int id;
            try {
                id = f.getInt(null);
            } catch (Throwable e) {
                continue;
            }
            tot++;
            // una voce che manca in values-xx la dà già Android in inglese (values/): qui resta solo il caso in cui
            // manca anche l'inglese (si usa l'italiano) o manca ovunque (vuota)
            if (Testi.pieno(leggi(res, id)) || Testi.pieno(leggi(resEn, id))) continue;
            if (Testi.pieno(leggi(resIt, id))) italiano++;
            else vuoti++;
        }
        String r = "lingua di sistema " + sys + " · lingua usata " + lang() + " (" + nameOf(lang()) + ") · " + tot
                + " testi pronti · senza inglese (presi in italiano): " + italiano + " · testi vuoti trovati: " + vuoti;
        return (vuoti == 0 && tot > 0 ? Verifiche.OK : Verifiche.KO) + " " + r;
    }

    public static String f(int id, Object... args) {
        return String.format(locale, s(id), args);
    }
}
