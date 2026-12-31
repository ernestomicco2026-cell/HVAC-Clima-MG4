// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * 2.0.0: decisioni dell'area invisibile al centro della barra in alto, che apre MG4 Clima durante Android Auto e
 * CarPlay. Nessuna classe Android: si prova con Java semplice (MG4Clima/prove). La finestra vera la mette e la toglie
 * {@link ProjectionZone}, che chiede qui cosa fare confrontando quello che serve con quello che c'è.
 * <p>
 * 2.0.4 (issue #22): l'area serve solo se la barra SAIC si vede davvero. Con Android Auto o CarPlay a tutto schermo
 * (per esempio con MG4 Link) la barra non c'è ma l'app davanti resta la stessa: si decide dalle finestre a schermo.
 * <ul>
 * <li><b>Finestre</b> (servizio di accessibilità, elenco delle finestre visibili): la barra è la finestra di sistema
 * larga quanto lo schermo, in alto, alta 40-120 px (nei log di SWI68 e SWI133: 1920×80). Il sistema non mette
 * nell'elenco le finestre nascoste né quelle coperte del tutto da altre finestre, quindi con la proiezione a tutto
 * schermo (barra nascosta o coperta) sparisce. Se in alto c'è invece un'altra finestra di sistema più bassa di 600 px
 * (la tendina del clima, un avviso) la barra è solo coperta per un momento: l'area resta come prima.</li>
 * <li><b>Segnale del sistema</b> (SYSTEM_UI_FLAG_FULLSCREEN letto da una vista di controllo che non tocca niente): si
 * usa solo se la finestra della barra non si è mai vista in questa accensione, e solo se il segnale è arrivato davvero
 * almeno una volta.</li>
 * <li>Se nessuno dei due funziona su quel modello «non si sa»: l'area resta come prima e il log lo dice.</li>
 * </ul>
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

    /** 2.0.4: come sopra, e in più la barra non deve essere nascosta («non si sa» = come prima, l'area resta). */
    static boolean serve(boolean opzione, String davanti, boolean schermataAperta, int barra) {
        return serve(opzione, davanti, schermataAperta) && barra != BARRA_NASCOSTA;
    }

    // ---- 2.0.4: la barra SAIC si vede? ----------------------------------------------------------------------------

    static final int BARRA_NON_SO = -1, BARRA_NASCOSTA = 0, BARRA_VISIBILE = 1;
    static final int ALTA_MIN = 40, ALTA_MAX = 120, TUTTO_SCHERMO = 600;

    /** Una finestra dell'elenco del sistema: di sistema o no, nostra o no, e dove sta (px). */
    static final class Finestra {
        final boolean sistema, nostra;
        final int sinistra, alto, destra, basso;

        Finestra(boolean sistema, boolean nostra, int sinistra, int alto, int destra, int basso) {
            this.sistema = sistema;
            this.nostra = nostra;
            this.sinistra = sinistra;
            this.alto = alto;
            this.destra = destra;
            this.basso = basso;
        }
    }

    /** La finestra della barra si è vista almeno una volta (su questo modello l'elenco delle finestre la mostra). */
    private boolean barraVista;
    private int dalleFinestre = BARRA_NON_SO;
    private String motivoFinestre = "finestre non ancora lette";
    private boolean segnaleArrivato, segnalePieno;

    /**
     * Legge l'elenco delle finestre visibili. null (elenco non disponibile) = non cambia niente.
     * @param largo larghezza dello schermo in px
     */
    void finestre(java.util.List<Finestra> ws, int largo) {
        if (ws == null || largo <= 0) return;
        boolean barra = false, copertaInAlto = false;
        for (Finestra f : ws) {
            if (f == null || !f.sistema || f.nostra) continue;
            int alta = f.basso - f.alto, larga = f.destra - f.sinistra;
            if (f.alto <= 0 && f.basso >= ALTA_MIN && alta <= ALTA_MAX && larga >= largo - 2) barra = true;
            else if (f.alto <= 0 && f.basso > 0 && alta < TUTTO_SCHERMO && larga >= largo / 2) copertaInAlto = true;
        }
        if (barra) {
            barraVista = true;
            dalleFinestre = BARRA_VISIBILE;
            motivoFinestre = "finestra della barra a schermo";
        } else if (!barraVista) {
            dalleFinestre = BARRA_NON_SO;
            motivoFinestre = "finestra della barra mai vista in questa accensione";
        } else if (copertaInAlto) {
            dalleFinestre = BARRA_VISIBILE;
            motivoFinestre = "barra coperta per un momento da una finestra del sistema (tendina o avviso)";
        } else {
            dalleFinestre = BARRA_NASCOSTA;
            motivoFinestre = "finestra della barra non a schermo";
        }
    }

    /** Segnale del sistema dalla vista di controllo: true = SYSTEM_UI_FLAG_FULLSCREEN (barra nascosta). */
    void segnale(boolean pieno) {
        segnaleArrivato = true;
        segnalePieno = pieno;
    }

    /** La barra adesso: prima le finestre, poi il segnale del sistema, altrimenti «non si sa». */
    int barra() {
        if (dalleFinestre != BARRA_NON_SO) return dalleFinestre;
        if (segnaleArrivato) return segnalePieno ? BARRA_NASCOSTA : BARRA_VISIBILE;
        return BARRA_NON_SO;
    }

    /** Da dove arriva la decisione (per log e verifica). */
    String metodo() {
        if (dalleFinestre != BARRA_NON_SO) return "finestre";
        if (segnaleArrivato) return "segnale del sistema";
        return "non si sa";
    }

    String motivo() {
        if (dalleFinestre != BARRA_NON_SO) return motivoFinestre;
        if (segnaleArrivato) return segnalePieno ? "il sistema dice schermo intero" : "il sistema dice barra visibile";
        return motivoFinestre + ", nessun segnale del sistema";
    }

    static String nome(String davanti) {
        return CARPLAY.equals(davanti) ? "CarPlay" : ANDROID_AUTO.equals(davanti) ? "Android Auto" : davanti;
    }

    // ---- 2.0.4: conti per verifica.zonaBarra ----------------------------------------------------------------------

    int nascosta, tolte, rimesse, tocchiNascosta;
    boolean proiezioneVista, nonSoScritto;
    private boolean toltaPerBarra;
    private int ultimaBarra = BARRA_NON_SO;

    /**
     * Da chiamare a ogni controllo durante la proiezione: conta le volte che la barra diventa nascosta e restituisce la
     * riga clima.proiezione da scrivere (null = niente). Prima il passo, poi questa, con l'azione fatta.
     */
    String dopoPasso(int barra, int azione, String davanti, boolean opzione, boolean schermataAperta) {
        boolean inGioco = opzione && proiezione(davanti) && !schermataAperta;
        if (inGioco) proiezioneVista = true;
        String r = null;
        if (inGioco && barra == BARRA_NASCOSTA && ultimaBarra != BARRA_NASCOSTA) nascosta++;
        if (inGioco && barra == BARRA_NASCOSTA) {
            if (azione == TOGLI) {
                tolte++;
                r = "zona tolta: barra nascosta, " + nome(davanti) + " a tutto schermo (" + motivo() + ")";
            } else if (!toltaPerBarra) {
                r = "zona non messa: barra nascosta, " + nome(davanti) + " a tutto schermo (" + motivo() + ")";
            }
            toltaPerBarra = true;
        } else if (azione == METTI && toltaPerBarra) {
            rimesse++;
            toltaPerBarra = false;
            r = "zona rimessa: barra di nuovo visibile (" + motivo() + ")";
        } else if (!inGioco) {
            toltaPerBarra = false;
        }
        if (inGioco && barra == BARRA_NON_SO && !nonSoScritto) {
            nonSoScritto = true;
            String n = "barra: su questo modello non si capisce se è visibile (" + motivo() + "): zona come prima";
            r = r == null ? n : r + " · " + n;
        }
        if (inGioco) ultimaBarra = barra;
        return r;
    }

    /** Un tocco è arrivato alla zona: con la barra nascosta non deve succedere (verifica.zonaBarra). */
    boolean tocco() {
        if (barra() != BARRA_NASCOSTA) return false;
        tocchiNascosta++;
        return true;
    }

    /** verifica.zonaBarra (senza il simbolo: lo mette Verifiche). 1 = OK, 0 = KO, -1 = non disponibile. */
    int esito(boolean opzione) {
        if (tocchiNascosta > 0) return 0;
        if (!opzione || !proiezioneVista || barra() == BARRA_NON_SO && nascosta == 0) return -1;
        return 1;
    }

    String verifica(boolean opzione) {
        String conti = "barra nascosta " + nascosta + " volte · zona tolta " + tolte + " · rimessa " + rimesse
                + " · tocchi con la barra nascosta " + tocchiNascosta;
        if (tocchiNascosta > 0) return conti + " (devono essere 0) · metodo " + metodo();
        if (!opzione) return "opzione spenta";
        if (!proiezioneVista) return "nessuna proiezione con la zona in questa accensione";
        if (barra() == BARRA_NON_SO && nascosta == 0)
            return "su questo modello non si capisce se la barra è visibile (" + motivo() + "): zona come prima";
        return "metodo " + metodo() + " · " + conti;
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
