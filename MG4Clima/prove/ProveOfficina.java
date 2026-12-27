// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.2: prove senza Android dell'officina (propria, comune, scadenza, chiave a 0). */
public class ProveOfficina {
    static int ok, ko;
    static final long ORA = 1_766_000_000_000L, GIORNO = 24 * 3600_000L;

    static void eq(String nome, Object atteso, Object vero) {
        if (atteso.equals(vero)) ok++;
        else {
            ko++;
            System.out.println("✗ " + nome + ": atteso «" + atteso + "», trovato «" + vero + "»");
        }
    }

    public static void main(String[] a) {
        String dopo = String.valueOf(ORA + GIORNO), prima = String.valueOf(ORA - 1000);
        // chiave comune
        eq("comune vuota", 0L, OfficinaRegole.fineComune("", ORA));
        eq("comune assente", 0L, OfficinaRegole.fineComune(null, ORA));
        eq("comune a 0", 0L, OfficinaRegole.fineComune("0", ORA));
        eq("comune passata", 0L, OfficinaRegole.fineComune(prima, ORA));
        eq("comune proprio adesso = finita", 0L, OfficinaRegole.fineComune(String.valueOf(ORA), ORA));
        eq("comune non numerica", 0L, OfficinaRegole.fineComune("domani", ORA));
        eq("comune negativa", 0L, OfficinaRegole.fineComune("-5", ORA));
        eq("comune futura", ORA + GIORNO, OfficinaRegole.fineComune(dopo, ORA));
        eq("comune con spazi", ORA + GIORNO, OfficinaRegole.fineComune(" " + dopo + "\n", ORA));
        // fonte
        eq("nessuna", OfficinaRegole.NESSUNA, OfficinaRegole.fonte(0, "", ORA));
        eq("solo Clima (3 giorni)", OfficinaRegole.CLIMA, OfficinaRegole.fonte(ORA + 3 * GIORNO, "", ORA));
        eq("solo comune", OfficinaRegole.COMUNE, OfficinaRegole.fonte(0, dopo, ORA));
        eq("entrambe", OfficinaRegole.ENTRAMBE, OfficinaRegole.fonte(ORA + GIORNO, dopo, ORA));
        eq("Clima scaduta + comune a 0", OfficinaRegole.NESSUNA, OfficinaRegole.fonte(ORA - 1, "0", ORA));
        eq("Clima scaduta + comune attiva", OfficinaRegole.COMUNE, OfficinaRegole.fonte(ORA - 1, dopo, ORA));
        eq("app originale aperta apposta (2 min) non è officina", OfficinaRegole.NESSUNA,
                OfficinaRegole.fonte(ORA + 2 * 60_000L, "", ORA));
        eq("Clima attiva + comune passata", OfficinaRegole.CLIMA, OfficinaRegole.fonte(ORA + GIORNO, prima, ORA));
        // attiva = la sua OPPURE la comune
        eq("attiva con la comune", true, OfficinaRegole.attiva(0, dopo, ORA));
        eq("attiva con la propria", true, OfficinaRegole.attiva(ORA + GIORNO, null, ORA));
        eq("non attiva con chiave a 0", false, OfficinaRegole.attiva(0, "0", ORA));
        eq("scadenza: un istante dopo la fine non è più attiva", false, OfficinaRegole.attiva(0, dopo, ORA + GIORNO + 1));
        System.out.println("Officina: " + ok + "/" + (ok + ko));
        if (ko > 0) System.exit(1);
    }
}
