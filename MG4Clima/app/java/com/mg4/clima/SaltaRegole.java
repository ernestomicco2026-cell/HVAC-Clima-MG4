// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * 2.0.3: «Salta questa versione» di MG4 Store (regola comune), senza Android (prove/ProveSalta.java).
 * Settings.Global «mg4_salta_com.mg4.clima» = versione saltata (testo), scritta solo dallo Store. Quella versione non
 * si propone e non si installa da sola; la successiva sì; un aggiornamento obbligatorio («minima») non si salta.
 */
final class SaltaRegole {
    static final String PREFISSO = "mg4_salta_";

    private SaltaRegole() {}

    static boolean saltata(String chiave, String versione) {
        if (chiave == null || versione == null) return false;
        String k = chiave.trim(), v = versione.trim();
        return !k.isEmpty() && k.equals(v);
    }

    /** Si propone (avviso, tasto Aggiorna) o si installa da sola? */
    static boolean proporre(boolean nuova, boolean saltata, boolean obbligatoria) {
        if (!nuova) return false;
        return obbligatoria || !saltata;
    }
}
