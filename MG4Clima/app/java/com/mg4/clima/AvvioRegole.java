// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.0.4, regola comune «avvio prima dello sblocco»: conti e lavori rimandati finché l'utente non è sbloccato. Nessuna
 * classe Android: si prova con Java semplice (MG4Clima/prove). Le chiamate vere le fa {@link Sblocco}.
 * <p>
 * Prima dello sblocco la memoria normale (CE) non si tocca: chi ci prova viene contato e rimandato; i lavori registrati
 * con {@link #dopo} partono una volta sola allo sblocco, nell'ordine in cui sono arrivati (lo stesso nome una volta).
 */
final class AvvioRegole {
    private final LinkedHashMap<String, Runnable> lavori = new LinkedHashMap<>();
    private final LinkedHashMap<String, Integer> rinvii = new LinkedHashMap<>();
    private boolean bloccatoVisto, sbloccato;
    private long bloccatoDaS = -1, sbloccatoS = -1;
    private int partiti;

    /** L'utente è risultato bloccato (secondi dall'accensione). Solo la prima volta conta. */
    synchronized void bloccato(long oraS) {
        if (sbloccato || bloccatoVisto) return;
        bloccatoVisto = true;
        bloccatoDaS = oraS;
    }

    synchronized boolean bloccatoVisto() {
        return bloccatoVisto;
    }

    synchronized boolean sbloccato() {
        return sbloccato;
    }

    /** Un accesso alla memoria normale tenuto fuori prima dello sblocco. */
    synchronized void rinviato(String cosa) {
        Integer n = rinvii.get(cosa);
        rinvii.put(cosa, n == null ? 1 : n + 1);
    }

    /**
     * Lavoro da fare allo sblocco. false = l'utente è già sbloccato (chi chiama lo esegue subito). Lo stesso nome si
     * registra una volta sola.
     */
    synchronized boolean dopo(String nome, Runnable r) {
        if (sbloccato) return false;
        if (!lavori.containsKey(nome)) lavori.put(nome, r);
        rinviato(nome);
        return true;
    }

    /** Sblocco arrivato: i lavori da eseguire, una volta sola (le chiamate dopo la prima danno null). */
    synchronized List<Runnable> sblocco(long oraS) {
        if (sbloccato) return null;
        sbloccato = true;
        sbloccatoS = oraS;
        List<Runnable> l = new ArrayList<>(lavori.values());
        partiti = l.size();
        lavori.clear();
        return l;
    }

    synchronized int rinviiTotali() {
        int t = 0;
        for (int n : rinvii.values()) t += n;
        return t;
    }

    synchronized int inAttesa() {
        return lavori.size();
    }

    private String elenco() {
        if (rinvii.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(" (");
        boolean primo = true;
        for (Map.Entry<String, Integer> e : rinvii.entrySet()) {
            if (!primo) sb.append(", ");
            primo = false;
            sb.append(e.getKey()).append(' ').append(e.getValue());
        }
        return sb.append(')').toString();
    }

    /** Riga clima.avvio allo sblocco. */
    synchronized String rigaSblocco() {
        return "utente sbloccato " + sbloccatoS + " s dopo l'accensione (bloccato visto a " + bloccatoDaS + " s) · accessi "
                + "rimandati " + rinviiTotali() + elenco() + " · lavori partiti " + partiti;
    }

    /** verifica.avvioBloccato (senza simbolo). 1 = OK, -1 = non disponibile (ancora bloccato). */
    synchronized int esito() {
        return bloccatoVisto && !sbloccato ? -1 : 1;
    }

    synchronized String verifica(long oraS) {
        if (!bloccatoVisto) return "avvio già sbloccato: niente da rimandare (accessi rimandati " + rinviiTotali() + ")";
        if (!sbloccato) return "utente ancora bloccato da " + Math.max(0, oraS - bloccatoDaS) + " s · accessi rimandati "
                + rinviiTotali() + elenco() + " · lavori in attesa " + lavori.size();
        return "sblocco " + sbloccatoS + " s dopo l'accensione · accessi rimandati allo sblocco " + rinviiTotali() + elenco()
                + " · lavori partiti una volta " + partiti + " · nessun accesso alla memoria normale prima dello sblocco";
    }
}
