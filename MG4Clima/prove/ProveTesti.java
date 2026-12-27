// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.2: prove senza Android delle regole dei testi (lingua usata e ripiego inglese → italiano). */
public class ProveTesti {
    static int ok, ko;
    static final String[] CODES = {"it", "en", "es", "de", "pt", "fr", "tr", "pl"};

    static void eq(String nome, String atteso, String vero) {
        if (atteso.equals(vero)) ok++;
        else {
            ko++;
            System.out.println("✗ " + nome + ": atteso «" + atteso + "», trovato «" + vero + "»");
        }
    }

    public static void main(String[] a) {
        // lingua
        eq("auto con lingua dell'auto tradotta", "de", Testi.lingua("auto", "de", CODES));
        eq("auto con lingua non supportata (giapponese)", "en", Testi.lingua("auto", "ja", CODES));
        eq("auto con lingua non supportata (olandese)", "en", Testi.lingua("auto", "nl", CODES));
        eq("auto senza lingua di sistema", "en", Testi.lingua("auto", null, CODES));
        eq("scelta nulla = auto", "fr", Testi.lingua(null, "fr", CODES));
        eq("scelta vuota = auto", "pl", Testi.lingua("", "pl", CODES));
        eq("scelta esplicita", "tr", Testi.lingua("tr", "de", CODES));
        eq("scelta esplicita italiano con auto in inglese", "it", Testi.lingua("it", "en", CODES));
        eq("scelta salvata non più tradotta", "en", Testi.lingua("xx", "it", CODES));
        // ripiego dei testi
        eq("testo presente", "Lizenz", Testi.scegli("Lizenz", "Licence", "Licenza", "s_license"));
        eq("chiave mancante nella lingua → inglese", "Licence", Testi.scegli("", "Licence", "Licenza", "s_license"));
        eq("testo di soli spazi → inglese", "Licence", Testi.scegli("   ", "Licence", "Licenza", "s_license"));
        eq("manca anche l'inglese → italiano", "Licenza", Testi.scegli(null, "", "Licenza", "s_license"));
        eq("manca ovunque → nome della voce, mai vuota", "s_license", Testi.scegli(null, null, null, "s_license"));
        eq("manca ovunque senza nome → mai vuota", "?", Testi.scegli("", "", "", ""));
        System.out.println("Testi: " + ok + "/" + (ok + ko));
        if (ko > 0) System.exit(1);
    }
}
