// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import java.util.List;

/**
 * 2.0.4: prove in Java semplice di {@link AvvioRegole} (regola comune «avvio prima dello sblocco»): avvio con utente
 * bloccato → eventi prima dello sblocco → ACTION_USER_UNLOCKED.
 */
public final class ProveAvvio {
    private static int fatte, fallite;

    static void vero(boolean b, String cosa) {
        fatte++;
        if (!b) {
            fallite++;
            System.out.println("  ✗ " + cosa);
        }
    }

    public static void main(String[] a) {
        avvioBloccato();
        avvioGiaSbloccato();
        sbloccoDoppio();
        System.out.println("Avvio: " + (fatte - fallite) + "/" + fatte);
        if (fallite > 0) System.exit(1);
    }

    static void avvioBloccato() {
        AvvioRegole r = new AvvioRegole();
        final int[] aggiornamenti = {0}, tema = {0};
        r.bloccato(4);
        vero(r.dopo("controllo aggiornamenti", () -> aggiornamenti[0]++), "bloccato: aggiornamenti rimandati");
        vero(r.dopo("tema riletto", () -> tema[0]++), "bloccato: tema rimandato");
        vero(r.dopo("controllo aggiornamenti", () -> aggiornamenti[0] += 100), "servizio ricollegato: stesso lavoro non doppio");
        r.rinviato("aggiornamento");
        r.rinviato("diagnostica");
        r.rinviato("diagnostica");
        vero(aggiornamenti[0] == 0 && tema[0] == 0, "prima dello sblocco nessun lavoro parte");
        vero(r.esito() == -1 && r.verifica(9).contains("ancora bloccato da 5 s"), "verifica prima dello sblocco: " + r.verifica(9));
        List<Runnable> l = r.sblocco(12);
        vero(l != null && l.size() == 2, "allo sblocco 2 lavori");
        for (Runnable x : l) x.run();
        vero(aggiornamenti[0] == 1 && tema[0] == 1, "lavori partiti una volta sola");
        vero(r.rinviiTotali() == 6, "accessi rimandati contati: " + r.rinviiTotali());
        vero(r.esito() == 1 && r.verifica(30).startsWith("sblocco 12 s dopo l'accensione · accessi rimandati allo sblocco 6"),
                "verifica dopo lo sblocco: " + r.verifica(30));
        vero(r.rigaSblocco().contains("utente sbloccato 12 s dopo l'accensione (bloccato visto a 4 s)")
                && r.rigaSblocco().contains("lavori partiti 2"), "riga clima.avvio: " + r.rigaSblocco());
        vero(!r.dopo("controllo aggiornamenti", () -> aggiornamenti[0]++), "dopo lo sblocco: chi chiama lo esegue subito");
    }

    static void avvioGiaSbloccato() {
        AvvioRegole r = new AvvioRegole();
        vero(r.sblocco(20) != null, "avvio già sbloccato: niente da rimandare");
        vero(!r.dopo("x", () -> { }), "avvio già sbloccato: i lavori partono subito");
        vero(r.esito() == 1 && r.verifica(25).startsWith("avvio già sbloccato"), "verifica: " + r.verifica(25));
    }

    static void sbloccoDoppio() {
        AvvioRegole r = new AvvioRegole();
        r.bloccato(3);
        r.dopo("a", () -> { });
        vero(r.sblocco(5).size() == 1, "primo sblocco: 1 lavoro");
        vero(r.sblocco(6) == null, "secondo avviso di sblocco: niente (una volta sola)");
        r.bloccato(7);
        vero(r.verifica(8).startsWith("sblocco 5 s"), "un «bloccato» dopo lo sblocco non conta");
    }
}
