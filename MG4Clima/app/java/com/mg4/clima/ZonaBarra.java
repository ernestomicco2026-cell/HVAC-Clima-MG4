// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * 2.0.0: decisioni dell'area invisibile al centro della barra in alto, che apre MG4 Clima durante Android Auto e
 * CarPlay. Nessuna classe Android: si prova con Java semplice (MG4Clima/prove). La finestra vera la mette e la toglie
 * {@link ProjectionZone}, che chiede qui cosa fare confrontando quello che serve con quello che c'è.
 */
final class ZonaBarra {
    static final String ANDROID_AUTO = "com.allgo.app.androidauto", CARPLAY = "com.allgo.carplay.service";
    static final int NIENTE = 0, METTI = 1, TOGLI = 2;

    /** App di proiezione davanti (Android Auto o CarPlay). */
    static boolean proiezione(String pkg) {
        return ANDROID_AUTO.equals(pkg) || CARPLAY.equals(pkg);
    }

    /** L'area serve solo con l'opzione accesa, la proiezione davanti e la schermata di MG4 Clima chiusa. */
    static boolean serve(boolean opzione, String davanti, boolean schermataAperta) {
        return opzione && proiezione(davanti) && !schermataAperta;
    }

    /** App davanti quando la finestra è stata rifiutata (null = nessun rifiuto in sospeso). */
    private String rifiutataCon;

    /**
     * Cosa fare adesso. Dopo un rifiuto non si riprova finché la stessa app di proiezione resta davanti: si riprova alla
     * comparsa successiva di Android Auto o CarPlay.
     */
    int passo(boolean serve, boolean presente, String davanti) {
        if (!serve) {
            rifiutataCon = null;
            return presente ? TOGLI : NIENTE;
        }
        if (presente) return NIENTE;
        if (rifiutataCon != null && rifiutataCon.equals(davanti)) return NIENTE;
        rifiutataCon = null;
        return METTI;
    }

    /** Servizio ricollegato: un rifiuto del servizio di prima non conta (si riprova subito). */
    void azzera() {
        rifiutataCon = null;
    }

    /** La finestra è stata rifiutata dal sistema con questa app davanti. */
    void rifiutata(String davanti) {
        rifiutataCon = davanti == null ? "" : davanti;
    }

    private Boolean ultimaOpzione, ultimaAttiva;

    /**
     * Riga clima.proiezione: si scrive solo quando cambiano l'opzione o l'area attiva, non a ogni cambio di app.
     * null = niente da scrivere.
     */
    String riga(boolean opzione, boolean attiva, int aperture, String davanti) {
        if (Boolean.valueOf(opzione).equals(ultimaOpzione) && Boolean.valueOf(attiva).equals(ultimaAttiva)) return null;
        ultimaOpzione = opzione;
        ultimaAttiva = attiva;
        return testo(opzione, attiva, aperture, davanti);
    }

    static String testo(boolean opzione, boolean attiva, int aperture, String davanti) {
        return "opzione " + (opzione ? "accesa" : "spenta") + " · area attiva: " + (attiva ? "sì" : "no")
                + " · aperture " + aperture + " · davanti " + (davanti == null || davanti.isEmpty() ? "-" : davanti);
    }
}
