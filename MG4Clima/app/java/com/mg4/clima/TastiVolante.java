// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 2.0.0: decide di chi è ogni pressione di un tasto del volante, di MG4 Clima o del sistema. Nessuna classe Android:
 * si prova con Java semplice (MG4Clima/prove).
 * <ul>
 *   <li>Il padrone si decide all'inizio della pressione, con la risposta della schermata; ripetizioni e fine lo
 *   seguono, anche se nel frattempo la schermata si è aperta o chiusa. Così il sistema non vede mai mezza pressione.</li>
 *   <li>Ripetizione o fine senza un inizio visto: al sistema (l'inizio l'ha avuto lui).</li>
 *   <li>Una pressione di MG4 Clima senza segnali da {@link #SCADENZA_MS} si chiude da sola: la schermata va avvisata
 *   come per una fine e la pressione dopo si decide da capo, quindi il tasto non resta mai bloccato.</li>
 * </ul>
 * Ogni chiave è dispositivo + codice del tasto, quindi due tasti premuti insieme hanno due pressioni separate.
 * <p>
 * In Android 9 il filtro dell'accessibilità riceve i tasti prima che il sistema riconosca le ripetizioni: un tasto
 * tenuto può arrivare come tanti "giù" con il contatore a 0. {@link #fase} li riconosce come ripetizioni.
 */
final class TastiVolante {
    static final int INIZIO = 0, RIPETIZIONE = 1, FINE = 2;
    /** Senza segnali per questo tempo una pressione di MG4 Clima si considera finita. */
    static final long SCADENZA_MS = 30_000;
    /** Un "giù" con la pressione dello stesso tasto aperta da meno di questo tempo è una ripetizione. */
    static final long RIPETIZIONE_MS = 1000;

    /** consuma = il tasto è di MG4 Clima (il sistema non lo vede); avvisa = dire alla schermata che il tasto è finito. */
    static final class Esito {
        final boolean consuma, avvisa;

        private Esito(boolean consuma, boolean avvisa) {
            this.consuma = consuma;
            this.avvisa = avvisa;
        }
    }

    private static final Esito SISTEMA = new Esito(false, false), CLIMA = new Esito(true, false),
            CLIMA_FINE = new Esito(true, true);

    private static final class Pressione {
        final boolean clima;
        long ultimo;
        boolean scaduta;

        Pressione(boolean clima, long ora) {
            this.clima = clima;
            this.ultimo = ora;
        }
    }

    private final Map<Long, Pressione> pressioni = new HashMap<>();
    private int prese, senzaFine, errori;

    static long chiave(int dispositivo, int codice) {
        return ((long) dispositivo << 32) | (codice & 0xFFFFFFFFL);
    }

    static int codice(long chiave) {
        return (int) chiave;
    }

    /**
     * Fase vera del segnale: un inizio che arriva con la pressione dello stesso tasto ancora aperta e un segnale da meno
     * di {@link #RIPETIZIONE_MS} è una ripetizione. Va chiesta prima di interpellare la schermata (solo per un inizio).
     */
    synchronized int fase(long chiave, int fase, long ora) {
        if (fase != INIZIO) return fase;
        Pressione p = pressioni.get(chiave);
        return p != null && !p.scaduta && ora - p.ultimo < RIPETIZIONE_MS ? RIPETIZIONE : INIZIO;
    }

    /**
     * Un segnale del tasto. {@code schermataLoVuole} conta solo per l'inizio (la risposta della schermata, che a quel
     * punto ha già ricevuto il tasto). {@code ora} in ms, sempre dallo stesso orologio.
     */
    synchronized Esito tasto(long chiave, int fase, long ora, boolean schermataLoVuole) {
        Pressione p = pressioni.get(chiave);
        if (fase == INIZIO) {
            if (p != null && p.clima && !p.scaduta) senzaFine++;   // la pressione prima non ha mai avuto la fine
            pressioni.put(chiave, new Pressione(schermataLoVuole, ora));
            if (schermataLoVuole) prese++;
            return schermataLoVuole ? CLIMA : SISTEMA;
        }
        if (p == null) return SISTEMA;
        p.ultimo = ora;
        if (fase == RIPETIZIONE) return p.clima ? CLIMA : SISTEMA;
        pressioni.remove(chiave);
        if (!p.clima) return SISTEMA;
        if (!p.scaduta) return CLIMA_FINE;
        senzaFine--;   // la fine è arrivata in ritardo: non è più una pressione senza fine
        return CLIMA;   // la schermata è già stata avvisata alla scadenza
    }

    /**
     * Pressioni di MG4 Clima ferme da {@link #SCADENZA_MS}: si chiudono e si restituiscono (la schermata va avvisata).
     * Quelle del sistema ferme da tanto si dimenticano: la loro fine andrebbe comunque al sistema.
     */
    synchronized List<Long> scadute(long ora) {
        List<Long> r = new ArrayList<>();
        for (Iterator<Map.Entry<Long, Pressione>> it = pressioni.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Pressione> e = it.next();
            Pressione p = e.getValue();
            if (ora - p.ultimo < SCADENZA_MS || p.scaduta) continue;
            if (p.clima) {
                p.scaduta = true;   // resta in elenco: se la fine arriva tardi la si prende senza darla al sistema
                senzaFine++;
                r.add(e.getKey());
            } else {
                it.remove();
            }
        }
        return r;
    }

    /** C'è una pressione di MG4 Clima ancora da sorvegliare (per sapere se controllare di nuovo la scadenza). */
    synchronized boolean aperte() {
        for (Pressione p : pressioni.values()) if (p.clima && !p.scaduta) return true;
        return false;
    }

    /** Errore nel nostro codice (per esempio la schermata ha dato un'eccezione): il tasto è andato al sistema. */
    synchronized void errore() {
        errori++;
    }

    synchronized int prese() {
        return prese;
    }

    synchronized int senzaFine() {
        return senzaFine;
    }

    synchronized int errori() {
        return errori;
    }
}
