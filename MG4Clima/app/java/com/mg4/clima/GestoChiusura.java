// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import java.util.Locale;

/**
 * 2.0.1: quando un gesto verticale chiude MG4 Clima. Nessuna classe Android: si prova con Java semplice
 * (MG4Clima/prove). Chi raccoglie il gesto (la schermata per il pannello, il servizio per le strisce sui bordi) misura
 * lo spostamento dall'appoggio del dito al sollevamento e la velocità verticale al sollevamento, poi chiede qui.
 */
final class GestoChiusura {
    // Soglie misurate dal codice della 2.0.0 (stessi valori, stessi confronti stretti):
    /** Spostamento verticale da superare, in px. I tocchi brevi stanno tra 3 e 13 px. */
    static final float DISTANZA_PX = 60;
    /** Velocità verticale da superare al sollevamento del dito, in px al secondo. */
    static final float VELOCITA_PX_S = 100;
    /** Solo nel pannello: lo spostamento verticale deve superare di 1,5 volte quello orizzontale (scorrimenti). */
    static final float VERTICALE_SU_ORIZZONTALE = 1.5f;
    /** Sotto questo spostamento verticale è un tocco: un tentativo non riconosciuto non va nel log. */
    static final float TOCCO_PX = 30;

    /** Modi della chiusura con swipe: stessi valori di Store.SWIPE_*. */
    static final int SPENTO = 0, DAL_BASSO = 1, DALL_ALTO = 2, AUTOMATICO = 3;
    /** Dove è partito il gesto. */
    static final int PANNELLO = 0, BORDO_ALTO = 1, BORDO_BASSO = 2;
    /** Strisce sui bordi da mettere (somma): stessi valori di ClimaGuard.edges. */
    static final int STRISCIA_BASSO = 1, STRISCIA_ALTO = 2;

    private GestoChiusura() {
    }

    /** Strisce sui bordi per un modo: dal basso → bordo basso, dall'alto → bordo alto, automatico → tutte e due. */
    static int strisce(int modo) {
        switch (modo) {
            case DAL_BASSO:
                return STRISCIA_BASSO;
            case DALL_ALTO:
                return STRISCIA_ALTO;
            case AUTOMATICO:
                return STRISCIA_BASSO | STRISCIA_ALTO;
            default:
                return 0;
        }
    }

    /**
     * true se il gesto chiude. {@code dx} e {@code dy}: spostamento in px (dy negativo = verso l'alto); {@code vy}:
     * velocità verticale al sollevamento in px/s.
     */
    static boolean chiude(int dove, int modo, float dx, float dy, float vy) {
        if (Math.abs(vy) <= VELOCITA_PX_S) return false;
        boolean versoAlto = dy < 0;
        if (dove == PANNELLO) {
            boolean lungo = Math.abs(dy) > DISTANZA_PX && Math.abs(dy) > Math.abs(dx) * VERTICALE_SU_ORIZZONTALE;
            return lungo && versoAmmesso(modo, versoAlto);
        }
        // Sulle strisce conta solo la distanza verso il centro dello schermo, e la striscia deve esserci per quel modo
        int striscia = dove == BORDO_ALTO ? STRISCIA_ALTO : STRISCIA_BASSO;
        if ((strisce(modo) & striscia) == 0) return false;
        return dove == BORDO_ALTO ? dy > DISTANZA_PX : -dy > DISTANZA_PX;
    }

    private static boolean versoAmmesso(int modo, boolean versoAlto) {
        if (modo == AUTOMATICO) return true;
        if (modo == DAL_BASSO) return versoAlto;
        return modo == DALL_ALTO && !versoAlto;
    }

    /** Un gesto non riconosciuto merita una riga di log: verticale e più lungo di un tocco. */
    static boolean daScrivere(float dx, float dy) {
        return Math.abs(dy) >= TOCCO_PX && Math.abs(dy) > Math.abs(dx);
    }

    /** Testo del gesto per il log, per esempio «swipe dal bordo basso (88 px, velocità 640)». */
    static String descrizione(int dove, float dy, float vy) {
        String dove2 = dove == BORDO_ALTO ? "dal bordo alto" : dove == BORDO_BASSO ? "dal bordo basso"
                : (dy < 0 ? "verso l'alto" : "verso il basso") + " nel pannello";
        return String.format(Locale.ROOT, "swipe %s (%d px, velocità %d)", dove2, Math.round(Math.abs(dy)), Math.round(Math.abs(vy)));
    }
}
