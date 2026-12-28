// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.2: prove senza Android di quando si mostra la finestra delle novità e di come si leggono le voci. */
public class ProveNovita {
    static int ok, ko;

    static void eq(String nome, Object atteso, Object vero) {
        if (atteso.equals(vero)) ok++;
        else {
            ko++;
            System.out.println("✗ " + nome + ": atteso «" + atteso + "», trovato «" + vero + "»");
        }
    }

    public static void main(String[] a) {
        eq("dopo un aggiornamento", NovitaRegole.MOSTRA, NovitaRegole.decidi(201, 202, false, false, false, false));
        eq("prima installazione", NovitaRegole.PRIMA, NovitaRegole.decidi(0, 202, true, false, false, false));
        eq("già vista", NovitaRegole.VISTA, NovitaRegole.decidi(202, 202, false, false, false, false));
        eq("in marcia", "rimandata: auto in marcia", NovitaRegole.decidi(201, 202, false, true, false, false));
        eq("chiamata", "rimandata: chiamata in corso", NovitaRegole.decidi(201, 202, false, false, true, false));
        eq("telecamera sopra", "rimandata: telecamera o altra finestra sopra", NovitaRegole.decidi(201, 202, false, false, false, true));
        eq("officina", "rimandata: officina", NovitaRegole.decidi(201, 202, false, true, false, false, false));
        eq("officina ma già vista", NovitaRegole.VISTA, NovitaRegole.decidi(202, 202, false, true, false, false, false));
        eq("già vista anche in marcia", NovitaRegole.VISTA, NovitaRegole.decidi(202, 202, false, true, true, true));
        eq("voci: 4", 4, NovitaRegole.voci("Uno.\nDue.\n\nTre.\n• Quattro.").length);
        eq("voci: punto a mano tolto", "Quattro.", NovitaRegole.voci("• Quattro.")[0]);
        eq("voci: testo nullo", 0, NovitaRegole.voci(null).length);
        System.out.println("Novità: " + ok + "/" + (ok + ko));
        if (ko > 0) System.exit(1);
    }
}
