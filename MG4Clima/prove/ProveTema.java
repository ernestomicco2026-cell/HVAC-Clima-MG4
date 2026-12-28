// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.3: prove senza Android della scelta della fonte del tema (chiave mg4_tema). */
public class ProveTema {
    static int ok, ko;

    static void eq(String nome, Object atteso, Object vero) {
        if (atteso.equals(vero)) ok++;
        else {
            ko++;
            System.out.println("✗ " + nome + ": atteso «" + atteso + "», trovato «" + vero + "»");
        }
    }

    public static void main(String[] a) {
        eq("chiave giorno", 0, TemaRegole.daChiave("giorno"));
        eq("chiave notte", 1, TemaRegole.daChiave("notte"));
        eq("chiave con spazi e maiuscole", 1, TemaRegole.daChiave(" Notte \n"));
        eq("chiave vuota", -1, TemaRegole.daChiave(""));
        eq("chiave assente", -1, TemaRegole.daChiave(null));
        eq("valore strano", -1, TemaRegole.daChiave("dark"));
        eq("valore strano 2", -1, TemaRegole.daChiave("1"));
        eq("fonte: giorno → launcher", TemaRegole.LAUNCHER_CHIAVE, TemaRegole.fonte("giorno", "2.0.3", 0));
        eq("fonte: notte → launcher anche con launcher vecchio", TemaRegole.LAUNCHER_CHIAVE, TemaRegole.fonte("notte", "2.0.2", -1));
        eq("fonte: notte senza launcher installato → launcher (vale la chiave)", TemaRegole.LAUNCHER_CHIAVE, TemaRegole.fonte("notte", null, -1));
        eq("fonte: vuota, launcher che scrive la chiave → scelta dell'app", TemaRegole.APP, TemaRegole.fonte("", "2.0.3", 0));
        eq("fonte: vuota, launcher vecchio → sistema (come la 2.0.2)", TemaRegole.LAUNCHER_SISTEMA, TemaRegole.fonte("", "2.0.2", -1));
        eq("fonte: valore strano, launcher nuovo → scelta dell'app", TemaRegole.APP, TemaRegole.fonte("dark", "1.0.3", 0));
        eq("fonte: launcher assente → scelta dell'app", TemaRegole.APP, TemaRegole.fonte(null, null, -1));
        eq("fonte: launcher assente (stringa vuota)", TemaRegole.APP, TemaRegole.fonte("", "", -1));
        eq("versione chiave SWI68", "2.0.3", TemaRegole.versioneChiave("SWI68"));
        eq("versione chiave SWI69", "1.0.3", TemaRegole.versioneChiave("SWI69"));
        eq("versione chiave SWI133", "1.0.3", TemaRegole.versioneChiave("SWI133"));
        eq("nome launcher", "launcher", TemaRegole.nome(TemaRegole.LAUNCHER_CHIAVE));
        eq("nome sistema", "sistema", TemaRegole.nome(TemaRegole.LAUNCHER_SISTEMA));
        eq("nome app", "scelta dell'app", TemaRegole.nome(TemaRegole.APP));
        System.out.println("Tema: " + ok + "/" + (ok + ko));
        if (ko > 0) System.exit(1);
    }
}
