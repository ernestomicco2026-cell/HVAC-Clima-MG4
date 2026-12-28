// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.3: prove senza Android di «Salta questa versione» (mg4_salta_com.mg4.clima). */
public class ProveSalta {
    static int ok, ko;

    static void eq(String nome, Object atteso, Object vero) {
        if (atteso.equals(vero)) ok++;
        else {
            ko++;
            System.out.println("✗ " + nome + ": atteso «" + atteso + "», trovato «" + vero + "»");
        }
    }

    public static void main(String[] a) {
        eq("stessa versione saltata", true, SaltaRegole.saltata("2.0.4", "2.0.4"));
        eq("con spazi", true, SaltaRegole.saltata(" 2.0.4\n", "2.0.4"));
        eq("versione successiva non saltata", false, SaltaRegole.saltata("2.0.4", "2.0.5"));
        eq("chiave vuota", false, SaltaRegole.saltata("", "2.0.4"));
        eq("chiave assente", false, SaltaRegole.saltata(null, "2.0.4"));
        eq("saltata: non si propone", false, SaltaRegole.proporre(true, true, false));
        eq("saltata ma obbligatoria: si propone", true, SaltaRegole.proporre(true, true, true));
        eq("non saltata: si propone", true, SaltaRegole.proporre(true, false, false));
        eq("già installata: niente", false, SaltaRegole.proporre(false, false, false));
        System.out.println("Salta: " + ok + "/" + (ok + ko));
        if (ko > 0) System.exit(1);
    }
}
