// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * 2.0.2: regole dei testi senza Android (provate in prove/ProveTesti.java).
 * Lingua: quella scelta, oppure per "auto" quella dell'auto se tradotta, altrimenti inglese.
 * Testo: quello della lingua usata; se manca, l'inglese; poi l'italiano; mai una voce vuota.
 */
final class Testi {
    private Testi() {}

    /** Codice della lingua da usare. pref = scelta nelle impostazioni ("auto" o null = segue l'auto). */
    static String lingua(String pref, String sistema, String[] tradotte) {
        if (pref != null && !pref.isEmpty() && !"auto".equals(pref)) {
            for (String c : tradotte) if (c.equals(pref)) return pref;
            return "en";   // scelta salvata con una lingua che non c'è più
        }
        if (sistema != null) for (String c : tradotte) if (c.equals(sistema)) return c;
        return "en";
    }

    /** Il primo testo non vuoto tra lingua usata, inglese e italiano; se mancano tutti, il nome della voce. */
    static String scegli(String usata, String inglese, String italiano, String nome) {
        if (pieno(usata)) return usata;
        if (pieno(inglese)) return inglese;
        if (pieno(italiano)) return italiano;
        return nome == null || nome.isEmpty() ? "?" : nome;
    }

    static boolean pieno(String t) {
        return t != null && !t.trim().isEmpty();
    }
}
