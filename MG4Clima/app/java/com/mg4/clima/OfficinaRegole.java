// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * 2.0.2: regole della modalità officina senza Android (provate in prove/ProveOfficina.java).
 * Officina di Clima: sospensione lunga scelta in Strumenti (1, 3 o 7 giorni). Officina comune: chiave di sistema
 * «mg4_officina_fino» scritta da MG4 Store (ora di fine in ms UTC, come testo). Clima è in officina se è attiva
 * una delle due.
 */
final class OfficinaRegole {
    /**
     * Sotto questa durata la sospensione di Clima è solo «app originale aperta apposta» (2 minuti), non l'officina.
     * Le due usano la stessa chiave salvata: negli ultimi 10 minuti dell'officina la verifica dice «nessuna» mentre la
     * sostituzione resta ancora sospesa fino alla fine (differenza voluta, solo nel testo della verifica).
     */
    static final long MINIMO_PROPRIA_MS = 10 * 60_000L;
    static final String NESSUNA = "nessuna", CLIMA = "Clima", COMUNE = "comune", ENTRAMBE = "Clima e comune";

    private OfficinaRegole() {}

    /** Ora di fine della chiave comune; 0 se vuota, non valida, 0 o già passata. */
    static long fineComune(String testo, long ora) {
        if (testo == null) return 0;
        String t = testo.trim();
        if (t.isEmpty()) return 0;
        long v;
        try {
            v = Long.parseLong(t);
        } catch (NumberFormatException e) {
            return 0;
        }
        return v > ora ? v : 0;
    }

    /** Officina di Clima attiva: sospensione salvata ancora valida e abbastanza lunga da non essere quella di 2 minuti. */
    static boolean propriaAttiva(long fino, long ora) {
        return fino > ora && fino - ora > MINIMO_PROPRIA_MS;
    }

    /** Fonte dell'officina in corso. */
    static String fonte(long propriaFino, String comuneTesto, long ora) {
        boolean p = propriaAttiva(propriaFino, ora), c = fineComune(comuneTesto, ora) > 0;
        return p && c ? ENTRAMBE : p ? CLIMA : c ? COMUNE : NESSUNA;
    }

    static boolean attiva(long propriaFino, String comuneTesto, long ora) {
        return !NESSUNA.equals(fonte(propriaFino, comuneTesto, ora));
    }
}
