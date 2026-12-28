// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.2 (regola comune Novità): quando mostrare la finestra. Senza Android, provata in prove/ProveNovita.java. */
final class NovitaRegole {
    static final String MOSTRA = "mostra", VISTA = "già vista", PRIMA = "prima installazione";

    private NovitaRegole() {}

    /**
     * Esito per questa apertura. vista = ultima versione già mostrata; marcia: true solo se la velocità è letta e
     * sopra 0 (non leggibile = non in marcia, come per il resto dell'app); coperta = telecamera o altra finestra sopra.
     * Ritorna {@link #MOSTRA}, {@link #VISTA}, {@link #PRIMA} oppure "rimandata: motivo".
     */
    static String decidi(int vista, int codice, boolean primaInstallazione, boolean marcia, boolean chiamata, boolean coperta) {
        return decidi(vista, codice, primaInstallazione, false, marcia, chiamata, coperta);
    }

    /** 2.0.3: in officina la finestra si rimanda alla fine. */
    static String decidi(int vista, int codice, boolean primaInstallazione, boolean officina, boolean marcia, boolean chiamata, boolean coperta) {
        if (primaInstallazione) return PRIMA;
        if (vista >= codice) return VISTA;
        if (officina) return "rimandata: officina";
        if (marcia) return "rimandata: auto in marcia";
        if (chiamata) return "rimandata: chiamata in corso";
        if (coperta) return "rimandata: telecamera o altra finestra sopra";
        return MOSTRA;
    }

    /** Voci dal testo (una per riga), senza righe vuote né punti scritti a mano. */
    static String[] voci(String testo) {
        if (testo == null) return new String[0];
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String r : testo.split("\n")) {
            String t = r.trim();
            if (t.startsWith("•")) t = t.substring(1).trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out.toArray(new String[0]);
    }
}
