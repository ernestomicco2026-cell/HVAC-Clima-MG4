// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * Regole dell'officina comune senza Android (provate in prove/ProveOfficina.java).
 * 2.0.3 (regola comune «officina»): c'è solo l'officina comune, Settings.Global «mg4_officina_fino» (ora di fine in
 * ms UTC, come testo; vuota, «0», non numerica o passata = spenta) e «mg4_officina_da» (chi l'ha accesa). L'officina
 * propria di Clima (1/3/7 giorni, fino alla 2.0.2) non c'è più: se all'aggiornamento era attiva passa nella chiave comune.
 */
final class OfficinaRegole {
    /**
     * Sotto questa durata la sospensione salvata da Clima è solo «app originale aperta apposta» (2 minuti), non
     * l'officina della 2.0.2: non si porta nella chiave comune.
     */
    static final long MINIMO_PROPRIA_MS = 10 * 60_000L;
    static final long GIORNO_MS = 24 * 3600_000L;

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

    static boolean attiva(String comuneTesto, long ora) {
        return fineComune(comuneTesto, ora) > 0;
    }

    /** Fine dell'officina per «giorni» giorni da adesso (1, 3 o 7). */
    static long fineTra(int giorni, long ora) {
        return ora + giorni * GIORNO_MS;
    }

    /**
     * Passaggio dalla vecchia officina di Clima: valore da scrivere nella chiave comune, oppure -1 se non serve
     * (vecchia spenta, solo «aperta apposta», o chiave comune già più lontana).
     */
    static long passaggio(long vecchiaFino, String comuneTesto, long ora) {
        if (vecchiaFino <= ora || vecchiaFino - ora <= MINIMO_PROPRIA_MS) return -1;
        return vecchiaFino > fineComune(comuneTesto, ora) ? vecchiaFino : -1;
    }

    /** true se la sospensione salvata è la vecchia officina (da cancellare dopo il passaggio). */
    static boolean eraOfficina(long vecchiaFino, long ora) {
        return vecchiaFino > ora && vecchiaFino - ora > MINIMO_PROPRIA_MS;
    }

    /** Giorno UTC (numero) per il «al massimo una riga al giorno» mentre è attiva. */
    static long giorno(long ora) {
        return Math.floorDiv(ora, GIORNO_MS);
    }
}
