// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.0, parte B: prove in Java semplice di {@link ZonaBarra} (senza Android). */
public final class ProveBarra {
    private static int fatte, fallite;

    static void vero(boolean b, String cosa) {
        fatte++;
        if (!b) {
            fallite++;
            System.out.println("  ✗ " + cosa);
        }
    }

    static final String AA = "com.allgo.app.androidauto", CP = "com.allgo.carplay.service", ALTRA = "com.saicmotor.hmi.radio";

    public static void main(String[] a) {
        tutteLeCombinazioni();
        messaETolta();
        rifiutataEPoiAccettata();
        rifiutataPassaggioDaAndroidAutoACarPlay();
        rifiutataPoiServizioRicollegato();
        opzioneCambiataConAndroidAuto();
        righeSoloPerICambiVeri();
        System.out.println("ProveBarra: " + (fatte - fallite) + "/" + fatte + " passate");
        if (fallite > 0) System.exit(1);
    }

    static void tutteLeCombinazioni() {
        String[] davanti = {AA, CP, ALTRA, "", null, "com.mg4.clima"};
        for (boolean opzione : new boolean[]{false, true})
            for (String d : davanti)
                for (boolean aperta : new boolean[]{false, true}) {
                    boolean atteso = opzione && (AA.equals(d) || CP.equals(d)) && !aperta;
                    vero(ZonaBarra.serve(opzione, d, aperta) == atteso,
                            "serve(opzione " + opzione + ", davanti " + d + ", schermata " + aperta + ") = " + atteso);
                }
    }

    static void messaETolta() {
        ZonaBarra z = new ZonaBarra();
        vero(z.passo(true, false, AA) == ZonaBarra.METTI, "serve e non c'è: si mette");
        vero(z.passo(true, true, AA) == ZonaBarra.NIENTE, "serve e c'è: niente");
        vero(z.passo(false, true, ALTRA) == ZonaBarra.TOGLI, "non serve e c'è: si toglie");
        vero(z.passo(false, false, ALTRA) == ZonaBarra.NIENTE, "non serve e non c'è: niente");
    }

    static void rifiutataEPoiAccettata() {
        ZonaBarra z = new ZonaBarra();
        vero(z.passo(true, false, AA) == ZonaBarra.METTI, "rifiutata: primo tentativo");
        z.rifiutata(AA);
        vero(z.passo(true, false, AA) == ZonaBarra.NIENTE, "rifiutata: nessun nuovo tentativo con la stessa comparsa");
        vero(z.passo(false, false, ALTRA) == ZonaBarra.NIENTE, "rifiutata: un'altra app davanti");
        vero(z.passo(true, false, AA) == ZonaBarra.METTI, "rifiutata: si riprova alla comparsa successiva");
    }

    static void rifiutataPassaggioDaAndroidAutoACarPlay() {
        ZonaBarra z = new ZonaBarra();
        z.passo(true, false, AA);
        z.rifiutata(AA);
        vero(z.passo(true, false, CP) == ZonaBarra.METTI, "rifiutata: comparsa di CarPlay dopo Android Auto = nuovo tentativo");
    }

    static void rifiutataPoiServizioRicollegato() {
        ZonaBarra z = new ZonaBarra();
        z.passo(true, false, AA);
        z.rifiutata(AA);
        z.azzera();
        vero(z.passo(true, false, AA) == ZonaBarra.METTI, "rifiutata: col servizio ricollegato si riprova subito");
    }

    static void opzioneCambiataConAndroidAuto() {
        ZonaBarra z = new ZonaBarra();
        vero(z.passo(ZonaBarra.serve(true, AA, false), false, AA) == ZonaBarra.METTI, "opzione accesa con AA: si mette");
        vero(z.passo(ZonaBarra.serve(false, AA, false), true, AA) == ZonaBarra.TOGLI, "opzione spenta con AA: si toglie subito");
        vero(z.passo(ZonaBarra.serve(true, AA, false), false, AA) == ZonaBarra.METTI, "riaccesa con AA: torna subito");
        vero(z.passo(ZonaBarra.serve(true, AA, true), true, AA) == ZonaBarra.TOGLI, "schermata aperta: si toglie");
    }

    static void righeSoloPerICambiVeri() {
        ZonaBarra z = new ZonaBarra();
        String r1 = z.riga(true, false, 0, ALTRA);
        vero(r1 != null && r1.contains("opzione accesa") && r1.contains("area attiva: no") && r1.contains("aperture 0")
                && r1.contains("davanti " + ALTRA), "riga: la prima volta si scrive, con tutti i campi");
        vero(z.riga(true, false, 0, "com.saicmotor.hmi.media") == null, "riga: un cambio di app da solo non scrive");
        vero(z.riga(true, false, 3, ALTRA) == null, "riga: le aperture da sole non scrivono");
        String r2 = z.riga(true, true, 3, AA);
        vero(r2 != null && r2.contains("area attiva: sì") && r2.contains("aperture 3"), "riga: area attivata = cambio vero");
        vero(z.riga(true, true, 3, CP) == null, "riga: da AA a CarPlay con l'area già attiva non scrive");
        vero(z.riga(false, false, 3, CP) != null, "riga: opzione spenta = cambio vero");
    }
}
