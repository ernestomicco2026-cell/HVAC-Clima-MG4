// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import java.util.List;

/** 2.0.0, parte A: prove in Java semplice di {@link TastiVolante} (senza Android). */
public final class ProveTasti {
    private static int fatte, fallite;

    static void vero(boolean b, String cosa) {
        fatte++;
        if (!b) {
            fallite++;
            System.out.println("  ✗ " + cosa);
        }
    }

    static final int I = TastiVolante.INIZIO, R = TastiVolante.RIPETIZIONE, F = TastiVolante.FINE;
    static final long SU = TastiVolante.chiave(3, 19), GIU = TastiVolante.chiave(3, 20);

    public static void main(String[] a) {
        pressioneNormale();
        tenutaPremuta();
        schermataChiusaAMeta();
        schermataApertaAMetaDiUnaPressioneDelSistema();
        dueTastiInsieme();
        fineMaiArrivata();
        tastoNonAssociato();
        erroreDellaSchermata();
        ripetizioneOFineSenzaInizio();
        stessoTastoDaDueDispositivi();
        nuovoInizioSenzaFine();
        ripetizioniDelVolanteComeInizi();
        ripetizioniComeIniziConSchermataApertaAMeta();
        fineArrivataDopoLaScadenza();
        System.out.println("ProveTasti: " + (fatte - fallite) + "/" + fatte + " passate");
        if (fallite > 0) System.exit(1);
    }

    static void pressioneNormale() {
        TastiVolante t = new TastiVolante();
        TastiVolante.Esito e1 = t.tasto(SU, I, 1000, true);
        vero(e1.consuma && !e1.avvisa, "normale: l'inizio è di MG4 Clima, la schermata è già stata interpellata");
        TastiVolante.Esito e2 = t.tasto(SU, F, 1100, false);
        vero(e2.consuma && e2.avvisa, "normale: la fine è di MG4 Clima e la schermata viene avvisata");
        vero(t.prese() == 1 && t.senzaFine() == 0 && t.errori() == 0, "normale: contatori 1/0/0");
        vero(!t.aperte(), "normale: nessuna pressione resta aperta");
    }

    static void tenutaPremuta() {
        TastiVolante t = new TastiVolante();
        t.tasto(SU, I, 0, true);
        int avvisi = 0;
        for (int i = 1; i <= 40; i++) {
            TastiVolante.Esito e = t.tasto(SU, R, i * 50, true);
            vero(e.consuma, "tenuta: la ripetizione " + i + " resta a MG4 Clima");
            if (e.avvisa) avvisi++;
        }
        vero(avvisi == 0, "tenuta: le ripetizioni non avvisano la schermata (un solo comando)");
        vero(t.prese() == 1, "tenuta: una sola pressione contata");
        vero(t.tasto(SU, F, 2100, false).avvisa, "tenuta: la fine avvisa una volta");
    }

    static void schermataChiusaAMeta() {
        TastiVolante t = new TastiVolante();
        t.tasto(SU, I, 0, true);
        // la schermata si è chiusa: la ripetizione e la fine dicono "non lo voglio", ma la pressione era nostra
        vero(t.tasto(SU, R, 400, false).consuma, "chiusa a metà: la ripetizione resta a MG4 Clima");
        vero(t.tasto(SU, F, 600, false).consuma, "chiusa a metà: anche la fine resta a MG4 Clima (niente mezza pressione)");
        vero(!t.tasto(SU, I, 2000, false).consuma, "chiusa a metà: la pressione dopo va al sistema");
        vero(!t.tasto(SU, F, 2100, false).consuma, "chiusa a metà: e anche la sua fine");
    }

    static void schermataApertaAMetaDiUnaPressioneDelSistema() {
        TastiVolante t = new TastiVolante();
        vero(!t.tasto(SU, I, 0, false).consuma, "aperta a metà: l'inizio è del sistema");
        vero(!t.tasto(SU, R, 300, true).consuma, "aperta a metà: la ripetizione resta al sistema anche se ora la schermata vuole");
        TastiVolante.Esito f = t.tasto(SU, F, 500, true);
        vero(!f.consuma && !f.avvisa, "aperta a metà: la fine va al sistema e la schermata non viene avvisata");
        vero(t.tasto(SU, I, 1000, true).consuma, "aperta a metà: la pressione dopo è di MG4 Clima");
    }

    static void dueTastiInsieme() {
        TastiVolante t = new TastiVolante();
        vero(t.tasto(SU, I, 0, true).consuma, "due tasti: su a MG4 Clima");
        vero(!t.tasto(GIU, I, 10, false).consuma, "due tasti: giù al sistema");
        vero(t.tasto(SU, R, 60, true).consuma && !t.tasto(GIU, R, 70, true).consuma, "due tasti: ripetizioni separate");
        vero(!t.tasto(GIU, F, 100, true).consuma, "due tasti: fine di giù al sistema");
        vero(t.tasto(SU, F, 120, false).consuma, "due tasti: fine di su a MG4 Clima");
        vero(!t.aperte(), "due tasti: nessuna pressione aperta");
    }

    static void fineMaiArrivata() {
        TastiVolante t = new TastiVolante();
        t.tasto(SU, I, 0, true);
        vero(t.scadute(TastiVolante.SCADENZA_MS - 1).isEmpty(), "senza fine: prima della scadenza non si chiude");
        t.tasto(SU, R, 10_000, true);   // un segnale sposta la scadenza
        vero(t.scadute(TastiVolante.SCADENZA_MS + 100).isEmpty(), "senza fine: la ripetizione sposta la scadenza");
        List<Long> s = t.scadute(10_000 + TastiVolante.SCADENZA_MS);
        vero(s.size() == 1 && s.get(0) == SU, "senza fine: chiusa da sola dopo la scadenza");
        vero(t.senzaFine() == 1, "senza fine: contata (verifica ✗)");
        vero(t.scadute(10_000 + 2 * TastiVolante.SCADENZA_MS).isEmpty(), "senza fine: si chiude una volta sola");
        vero(!t.aperte(), "senza fine: niente più da sorvegliare");
        TastiVolante.Esito tardi = t.tasto(SU, F, 90_000, false);
        vero(tardi.consuma && !tardi.avvisa, "senza fine: la fine arrivata tardi non va al sistema e non riavvisa");
        vero(t.tasto(SU, I, 95_000, true).consuma, "senza fine: il tasto non resta bloccato, la pressione dopo funziona");
        vero(!new TastiVolante().tasto(GIU, I, 0, false).consuma, "senza fine: un tasto del sistema non si sorveglia");
    }

    static void tastoNonAssociato() {
        TastiVolante t = new TastiVolante();
        vero(!t.tasto(GIU, I, 0, false).consuma, "non associato: inizio al sistema");
        vero(!t.tasto(GIU, F, 50, false).consuma, "non associato: fine al sistema");
        vero(t.prese() == 0, "non associato: nessuna presa contata");
    }

    static void erroreDellaSchermata() {
        TastiVolante t = new TastiVolante();
        t.errore();   // il ponte ha preso un'eccezione dalla schermata: "la schermata non lo vuole"
        vero(!t.tasto(SU, I, 0, false).consuma, "errore: il tasto va al sistema");
        vero(!t.tasto(SU, F, 50, false).consuma, "errore: anche la fine");
        vero(t.errori() == 1, "errore: contato (verifica ✗)");
    }

    static void ripetizioneOFineSenzaInizio() {
        TastiVolante t = new TastiVolante();
        vero(!t.tasto(SU, R, 0, true).consuma, "senza inizio: ripetizione al sistema (inizio visto da lui)");
        vero(!t.tasto(SU, F, 10, true).consuma, "senza inizio: fine al sistema");
    }

    static void stessoTastoDaDueDispositivi() {
        TastiVolante t = new TastiVolante();
        long a = TastiVolante.chiave(3, 19), b = TastiVolante.chiave(7, 19);
        vero(a != b, "dispositivi: chiavi diverse");
        t.tasto(a, I, 0, true);
        vero(!t.tasto(b, I, 5, false).consuma, "dispositivi: stesso codice da un altro dispositivo, decisione sua");
        vero(t.tasto(a, F, 50, false).consuma && !t.tasto(b, F, 60, false).consuma, "dispositivi: fini separate");
    }

    /** Android 9: il filtro vede le ripetizioni del volante come nuovi inizi (contatore sempre 0). */
    static void ripetizioniDelVolanteComeInizi() {
        TastiVolante t = new TastiVolante();
        int chiamate = 0;
        for (int i = 0; i < 30; i++) {
            long ora = i * 50;
            int f = t.fase(SU, I, ora);
            if (f == I) chiamate++;   // solo un inizio vero interpella la schermata
            vero(t.tasto(SU, f, ora, f == I).consuma, "ripetizioni come inizi: il segnale " + i + " resta a MG4 Clima");
        }
        vero(chiamate == 1, "ripetizioni come inizi: la schermata è interpellata una volta sola (un solo comando)");
        TastiVolante.Esito fine = t.tasto(SU, t.fase(SU, F, 1500), 1500, false);
        vero(fine.consuma && fine.avvisa, "ripetizioni come inizi: la fine allo stesso padrone");
        vero(t.senzaFine() == 0 && t.prese() == 1, "ripetizioni come inizi: nessun falso ✗");
    }

    static void ripetizioniComeIniziConSchermataApertaAMeta() {
        TastiVolante t = new TastiVolante();
        vero(!t.tasto(SU, t.fase(SU, I, 0), 0, false).consuma, "aperta a metà (contatore 0): l'inizio va al sistema");
        int f = t.fase(SU, I, 500);
        vero(f == R, "aperta a metà (contatore 0): il secondo giù è una ripetizione");
        vero(!t.tasto(SU, f, 500, true).consuma, "aperta a metà (contatore 0): resta al sistema anche se ora la schermata vuole");
        vero(!t.tasto(SU, t.fase(SU, F, 600), 600, true).consuma, "aperta a metà (contatore 0): la fine al sistema");
    }

    static void fineArrivataDopoLaScadenza() {
        TastiVolante t = new TastiVolante();
        t.tasto(SU, I, 0, true);
        t.scadute(TastiVolante.SCADENZA_MS);
        vero(t.senzaFine() == 1, "fine tardiva: contata mentre manca");
        t.tasto(SU, F, TastiVolante.SCADENZA_MS + 5000, false);
        vero(t.senzaFine() == 0, "fine tardiva: arrivata, non è più una pressione senza fine");
    }

    static void nuovoInizioSenzaFine() {
        TastiVolante t = new TastiVolante();
        t.tasto(SU, I, 0, true);
        vero(t.fase(SU, I, 500) == R, "doppio inizio ravvicinato: è una ripetizione");
        vero(t.fase(SU, I, 500 + TastiVolante.RIPETIZIONE_MS) == I, "doppio inizio lontano: è un inizio vero (fine persa)");
        vero(!t.tasto(SU, I, 500 + TastiVolante.RIPETIZIONE_MS, false).consuma, "doppio inizio: il nuovo inizio decide da capo");
        vero(t.senzaFine() == 1, "doppio inizio: la pressione rimasta senza fine è contata");
        vero(!t.tasto(SU, F, 600, false).consuma, "doppio inizio: la fine segue il nuovo inizio");
    }
}
