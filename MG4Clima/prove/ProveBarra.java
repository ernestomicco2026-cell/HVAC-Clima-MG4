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
        // 2.0.4 (issue #22): la zona solo con la barra SAIC visibile
        barraDalleFinestre();
        androidAutoATuttoSchermo();
        carPlayUguale();
        schermataApertaNienteZona();
        cambiVelociSenzaDoppie();
        segnaleDelSistemaSoloSeServe();
        modelloCheNonLoDice();
        toccoConLaBarraNascosta();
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
    // ---- 2.0.4 ---------------------------------------------------------------------------------------------------

    static ZonaBarra.Finestra sis(int l, int t, int r, int b) {
        return new ZonaBarra.Finestra(true, false, l, t, r, b);
    }

    static final ZonaBarra.Finestra BARRA = sis(0, 0, 1920, 80), ZONA = new ZonaBarra.Finestra(true, true, 780, 0, 1140, 80),
            DOCK = sis(0, 80, 142, 720), TENDINA = sis(0, 0, 1920, 221), COPERTURA = sis(0, 0, 1920, 720),
            APP_AA = new ZonaBarra.Finestra(false, false, 0, 80, 1920, 720),
            APP_AA_PIENA = new ZonaBarra.Finestra(false, false, 0, 0, 1920, 720);

    static java.util.List<ZonaBarra.Finestra> fin(ZonaBarra.Finestra... f) {
        return java.util.Arrays.asList(f);
    }

    /** Schermo finto: applica il passo come ProjectionZone e controlla che non ci siano zone doppie. */
    static final class Schermo {
        final ZonaBarra z = new ZonaBarra();
        boolean zona;
        int doppie, messe, tolte;

        void passo(boolean opzione, String davanti, boolean aperta) {
            int barra = z.barra();
            int a = z.passo(ZonaBarra.serve(opzione, davanti, aperta, barra), zona, davanti);
            if (a == ZonaBarra.METTI) {
                if (zona) doppie++;
                zona = true;
                messe++;
            } else if (a == ZonaBarra.TOGLI) {
                if (!zona) doppie++;
                zona = false;
                tolte++;
            }
            z.dopoPasso(barra, a, davanti, opzione, aperta);
        }
    }

    static void barraDalleFinestre() {
        ZonaBarra z = new ZonaBarra();
        vero(z.barra() == ZonaBarra.BARRA_NON_SO, "finestre mai lette: non si sa");
        z.finestre(fin(APP_AA, DOCK), 1920);
        vero(z.barra() == ZonaBarra.BARRA_NON_SO, "barra mai vista: non si sa (niente supposizioni)");
        z.finestre(fin(APP_AA, DOCK, BARRA, ZONA), 1920);
        vero(z.barra() == ZonaBarra.BARRA_VISIBILE && z.metodo().equals("finestre"), "finestra 1920×80 in alto: barra visibile");
        z.finestre(fin(APP_AA_PIENA, ZONA), 1920);
        vero(z.barra() == ZonaBarra.BARRA_NASCOSTA, "barra già vista e ora non a schermo: nascosta");
        z.finestre(fin(COPERTURA, ZONA), 1920);
        vero(z.barra() == ZonaBarra.BARRA_NASCOSTA, "coperta da una finestra a tutto schermo (barra fuori elenco): nascosta");
        z.finestre(fin(APP_AA, TENDINA, ZONA), 1920);
        vero(z.barra() == ZonaBarra.BARRA_VISIBILE, "tendina del clima sopra la barra: resta come prima");
        z.finestre(null, 1920);
        vero(z.barra() == ZonaBarra.BARRA_VISIBILE, "elenco non disponibile: non cambia niente");
        z.finestre(fin(APP_AA, new ZonaBarra.Finestra(true, true, 0, 0, 1920, 80)), 1920);
        vero(z.barra() == ZonaBarra.BARRA_NASCOSTA, "una finestra nostra larga come la barra non conta come barra");
        z.finestre(fin(APP_AA, sis(0, 0, 1920, 60)), 1920);
        vero(z.barra() == ZonaBarra.BARRA_VISIBILE, "barra alta 60 px: visibile");
        z.finestre(fin(APP_AA, sis(0, -80, 1920, 0)), 1920);
        vero(z.barra() == ZonaBarra.BARRA_NASCOSTA, "barra spostata fuori dallo schermo: nascosta");
    }

    static void androidAutoATuttoSchermo() {
        Schermo s = new Schermo();
        s.z.finestre(fin(BARRA, APP_AA), 1920);
        s.passo(true, AA, false);
        vero(s.zona, "AA con la barra visibile: zona");
        s.z.finestre(fin(APP_AA_PIENA, ZONA), 1920);
        s.passo(true, AA, false);
        vero(!s.zona, "AA a tutto schermo: niente zona");
        vero(s.z.tolte == 1 && s.z.nascosta == 1, "conti: barra nascosta 1, zona tolta 1");
        s.z.finestre(fin(BARRA, APP_AA), 1920);
        s.passo(true, AA, false);
        vero(s.zona && s.z.rimesse == 1, "la barra torna: zona di nuovo (rimessa 1)");
        vero(s.doppie == 0, "AA: nessuna zona doppia");
    }

    static void carPlayUguale() {
        Schermo s = new Schermo();
        s.z.finestre(fin(BARRA), 1920);
        s.passo(true, CP, false);
        vero(s.zona, "CarPlay con la barra visibile: zona");
        s.z.finestre(fin(COPERTURA), 1920);
        s.passo(true, CP, false);
        vero(!s.zona, "CarPlay a tutto schermo: niente zona");
        s.z.finestre(fin(BARRA, ZONA), 1920);
        s.passo(true, CP, false);
        vero(s.zona && s.doppie == 0, "CarPlay: la barra torna, zona di nuovo");
        String r = new ZonaBarra().dopoPasso(ZonaBarra.BARRA_NASCOSTA, ZonaBarra.TOGLI, CP, true, false);
        vero(r != null && r.startsWith("zona tolta: barra nascosta, CarPlay a tutto schermo"), "riga di log con il motivo: " + r);
    }

    static void schermataApertaNienteZona() {
        Schermo s = new Schermo();
        s.z.finestre(fin(BARRA), 1920);
        s.passo(true, AA, true);
        vero(!s.zona, "schermata di MG4 Clima aperta: niente zona (come oggi)");
        s.passo(true, AA, false);
        vero(s.zona, "schermata chiusa: zona");
        s.passo(true, AA, true);
        vero(!s.zona, "schermata riaperta: zona tolta");
        vero(s.z.tolte == 0, "zona tolta per la schermata: non conta come barra nascosta");
    }

    static void cambiVelociSenzaDoppie() {
        Schermo s = new Schermo();
        java.util.Random r = new java.util.Random(204);
        String[] app = {AA, CP, ALTRA};
        for (int i = 0; i < 2000; i++) {
            int k = r.nextInt(3);
            s.z.finestre(k == 0 ? fin(BARRA, APP_AA) : k == 1 ? fin(APP_AA_PIENA) : fin(COPERTURA, ZONA), 1920);
            String d = app[r.nextInt(3)];
            boolean aperta = r.nextInt(5) == 0, opzione = r.nextInt(8) != 0;
            s.passo(opzione, d, aperta);
            boolean atteso = ZonaBarra.serve(opzione, d, aperta, s.z.barra());
            if (s.zona != atteso) {
                vero(false, "cambio " + i + ": zona " + s.zona + " invece di " + atteso);
                return;
            }
        }
        vero(s.doppie == 0, "2000 cambi veloci: nessuna zona doppia o tolta due volte");
        vero(s.messe - s.tolte == (s.zona ? 1 : 0), "2000 cambi veloci: nessuna finestra lasciata aperta");
    }

    static void segnaleDelSistemaSoloSeServe() {
        ZonaBarra z = new ZonaBarra();
        z.segnale(true);
        vero(z.barra() == ZonaBarra.BARRA_NASCOSTA && z.metodo().equals("segnale del sistema"),
                "finestre mute, segnale schermo intero: nascosta");
        z.segnale(false);
        vero(z.barra() == ZonaBarra.BARRA_VISIBILE, "segnale barra visibile: visibile");
        z.finestre(fin(BARRA), 1920);
        z.segnale(true);
        vero(z.barra() == ZonaBarra.BARRA_VISIBILE && z.metodo().equals("finestre"), "le finestre valgono più del segnale");
    }

    static void modelloCheNonLoDice() {
        Schermo s = new Schermo();
        s.z.finestre(fin(APP_AA_PIENA), 1920);   // la barra non compare mai nell'elenco
        s.passo(true, AA, false);
        vero(s.zona, "modello che non lo dice: la zona resta come oggi");
        String r = new ZonaBarra().dopoPasso(ZonaBarra.BARRA_NON_SO, ZonaBarra.METTI, AA, true, false);
        vero(r != null && r.contains("non si capisce"), "riga di log per il modello che non lo dice: " + r);
        vero(s.z.esito(true) == -1 && s.z.verifica(true).contains("non si capisce"), "verifica: non disponibile, scritto il perché");
    }

    static void toccoConLaBarraNascosta() {
        ZonaBarra z = new ZonaBarra();
        z.finestre(fin(BARRA), 1920);
        vero(!z.tocco(), "tocco con la barra visibile: normale");
        z.dopoPasso(ZonaBarra.BARRA_VISIBILE, ZonaBarra.METTI, AA, true, false);
        vero(z.esito(true) == 1 && z.verifica(true).contains("tocchi con la barra nascosta 0"), "verifica ✓ con 0 tocchi");
        z.finestre(fin(APP_AA_PIENA), 1920);
        vero(z.tocco(), "tocco con la barra nascosta: contato");
        vero(z.esito(true) == 0, "verifica ✗ se un tocco arriva con la barra nascosta");
        vero(new ZonaBarra().esito(false) == -1, "opzione spenta: non disponibile");
    }
}
