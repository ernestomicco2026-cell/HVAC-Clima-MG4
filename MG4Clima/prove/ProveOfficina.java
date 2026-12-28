// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.3: prove senza Android dell'officina comune (lettura della chiave, passaggio dalla vecchia officina, scadenza). */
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
        // lettura della chiave
        eq("vuota", 0L, OfficinaRegole.fineComune("", ORA));
        eq("assente", 0L, OfficinaRegole.fineComune(null, ORA));
        eq("«0» (Termina)", 0L, OfficinaRegole.fineComune("0", ORA));
        eq("testo non numerico", 0L, OfficinaRegole.fineComune("domani", ORA));
        eq("negativa", 0L, OfficinaRegole.fineComune("-5", ORA));
        eq("passata", 0L, OfficinaRegole.fineComune(prima, ORA));
        eq("proprio adesso = finita", 0L, OfficinaRegole.fineComune(String.valueOf(ORA), ORA));
        eq("futura", ORA + GIORNO, OfficinaRegole.fineComune(dopo, ORA));
        eq("futura con spazi", ORA + GIORNO, OfficinaRegole.fineComune(" " + dopo + "\n", ORA));
        eq("attiva se futura", true, OfficinaRegole.attiva(dopo, ORA));
        eq("spenta se «0»", false, OfficinaRegole.attiva("0", ORA));
        // scadenza
        eq("scadenza: un istante dopo la fine è spenta", false, OfficinaRegole.attiva(dopo, ORA + GIORNO + 1));
        eq("scadenza: un istante prima è ancora accesa", true, OfficinaRegole.attiva(dopo, ORA + GIORNO - 1));
        // fine per 1/3/7 giorni
        eq("fine tra 1 giorno", ORA + GIORNO, OfficinaRegole.fineTra(1, ORA));
        eq("fine tra 7 giorni", ORA + 7 * GIORNO, OfficinaRegole.fineTra(7, ORA));
        // passaggio dalla vecchia officina di Clima
        eq("vecchia spenta: niente", -1L, OfficinaRegole.passaggio(0, "", ORA));
        eq("vecchia scaduta: niente", -1L, OfficinaRegole.passaggio(ORA - 1, "", ORA));
        eq("solo «aperta apposta» (2 min): niente", -1L, OfficinaRegole.passaggio(ORA + 2 * 60_000L, "", ORA));
        eq("vecchia 3 giorni, comune vuota: si scrive", ORA + 3 * GIORNO, OfficinaRegole.passaggio(ORA + 3 * GIORNO, "", ORA));
        eq("vecchia 3 giorni, comune 1 giorno: si scrive la più lontana", ORA + 3 * GIORNO, OfficinaRegole.passaggio(ORA + 3 * GIORNO, dopo, ORA));
        eq("vecchia 1 giorno, comune 7 giorni: resta la comune", -1L, OfficinaRegole.passaggio(ORA + GIORNO, String.valueOf(ORA + 7 * GIORNO), ORA));
        eq("vecchia 3 giorni, comune «0»: si scrive", ORA + 3 * GIORNO, OfficinaRegole.passaggio(ORA + 3 * GIORNO, "0", ORA));
        eq("era officina (3 giorni)", true, OfficinaRegole.eraOfficina(ORA + 3 * GIORNO, ORA));
        eq("non era officina (2 min)", false, OfficinaRegole.eraOfficina(ORA + 2 * 60_000L, ORA));
        // riga del giorno
        eq("stesso giorno", OfficinaRegole.giorno(ORA), OfficinaRegole.giorno(ORA + 1000));
        eq("giorno dopo", OfficinaRegole.giorno(ORA) + 1, OfficinaRegole.giorno(ORA + GIORNO));
        System.out.println("Officina: " + ok + "/" + (ok + ko));
        if (ko > 0) System.exit(1);
    }
}
