package com.mg4.clima;

import android.content.Context;

/**
 * 1.4.9: controlli automatici delle cose nuove o corrette di questa versione. Ogni controllo dà ✓ / ✗ / "non
 * disponibile su questa auto" (o "non ancora provato"), che non conta come errore. Escono nella diagnostica e in
 * ogni log inviato (righe "verifica.*"); i controlli legati a un fatto (tendina, AllGo, tema del pannello) scrivono
 * anche una riga nel log quando il fatto succede.
 */
final class Verifiche {
    static final String OK = "✓", KO = "✗", NA = "non disponibile";
    /** 1.5.3: in attesa di qualcosa che deve ancora succedere (es. orologio non aggiornato): non è un errore. 1.5.4: «—». */
    static final String WAIT = "—";

    private Verifiche() {
    }

    // ---- fatti registrati quando succedono -------------------------------------------------------------------------
    private static volatile String tendina = NA + " (nessuna apertura dalla barra con la tendina originale)";
    private static volatile String allgo = NA + " (Android Auto/CarPlay non si è ripreso lo schermo)";
    private static volatile String temaPannello = NA + " (pannello sovrapposto non ancora mostrato)";

    /** Tendina originale: cosa ha scritto il log e cosa c'era davvero sullo schermo 1,5 s dopo. */
    static void tendina(Context c, String said, boolean saidClosed, int pageShown) {
        String r;
        if (pageShown < 0) r = NA + " (finestra della tendina non riconosciuta su questa auto) · log: " + said;
        else if (saidClosed == (pageShown == 0)) r = OK + " il log dice il vero: " + said;
        else r = KO + " il log dice «" + said + "» ma la tendina " + (pageShown == 1 ? "è ancora aperta" : "non c'è più");
        tendina = r;
        Store.event(c, "verifica.tendina: " + r);
    }

    /** 1.5.2, SWI69/SWI132: chiusura dalla barra col comando della SystemUI (il pannello rapido non si può leggere). */
    static void tendinaMenu(Context c, String said, boolean sent) {
        String r = sent ? OK + " comando mandato: com.system.menu.visibility=3 (pannello rapido) · log: " + said
                : NA + " (nessun comando: " + said + ")";
        tendina = r;
        Store.event(c, "verifica.tendina: " + r);
    }

    /** 1.5.2, SWI69/SWI132: pannello grande del clima della SystemUI aperto: neutro, non è un errore. */
    static void tendinaSistema(Context c) {
        tendina = NA + " (pannello clima di sistema: non chiudibile dall'esterno)";
    }

    /** AllGo si è ripreso lo schermo dopo l'apertura dalla barra (secondo controllo). */
    static void allgo(Context c, double sec, boolean panelShown) {
        String r = (panelShown ? OK + " dopo " + sec + " s → pannello sovrapposto mostrato"
                : KO + " dopo " + sec + " s → pannello rifiutato dal sistema");
        allgo = r;
        Store.event(c, "verifica.allgo: " + r);
    }

    /** Tema del pannello sovrapposto: deve essere quello di adesso (anche cambiando mentre è aperto). */
    static void temaPannello(Context c, String when, boolean viewDay, boolean wantDay) {
        String r = (viewDay == wantDay ? OK : KO) + " " + when + ": pannello " + (viewDay ? "giorno" : "notte")
                + ", tema " + (wantDay ? "giorno" : "notte");
        temaPannello = r;
        Store.event(c, "verifica.tema-pannello: " + r);
    }

    // ---- controlli fatti al momento ----------------------------------------------------------------------------------

    /** Lato dei comandi: quello scelto, quello disegnato e dove sta davvero il pulsante di accensione. */
    static String lato(Context c, ClimaView v, String where) {
        boolean want = Store.controlsRight(c);
        if (v == null) return NA + " (" + where + " non aperta)";
        float x = v.powerCenterX();
        if (Float.isNaN(x)) return NA + " (" + where + " non ancora disegnata)";
        boolean drawnRight = x > ClimaView.designWidth() / 2;
        boolean ok = v.controlsRight() == want && drawnRight == want;
        return (ok ? OK : KO) + " " + where + ": comandi a " + (drawnRight ? "destra" : "sinistra")
                + " (atteso " + (want ? "destra" : "sinistra") + " · " + Store.sideText(c) + ")";
    }

    /** Sedili: scelta, guida e scambio davvero attivo nei comandi (SET_DRV_SEAT_PRESS ↔ SET_PSG_SEAT_PRESS). */
    static String sedili(Context c, HvacClient h, String where) {
        HvacClient.State s = ClimaGuard.lastState;
        if (s != null && !s.hasSeatHeat()) return NA + " (questa auto non ha i sedili riscaldati)";
        if (h == null) return NA + " (" + where + " non aperta)";
        boolean want = Store.swapSeats(c), is = h.swapping();
        int drv = HvacClient.SET_DRV_SEAT_PRESS, sent = is ? HvacClient.swapCmd(drv) : drv;
        boolean cmdOk = (sent == HvacClient.SET_PSG_SEAT_PRESS) == want;
        return (is == want && cmdOk ? OK : KO) + " " + where + ": tasto guidatore → comando "
                + (sent == HvacClient.SET_PSG_SEAT_PRESS ? "SET_PSG_SEAT_PRESS" : "SET_DRV_SEAT_PRESS")
                + " (" + Store.seatsText(c) + ")";
    }

    // ---- 1.4.10 --------------------------------------------------------------------------------------------------

    /** Direzioni capite dal valore grezzo (0..6 come l'originale, 7 = decisa dall'auto in AUTO). */
    static String dirText(HvacClient.State s) {
        if (s.blowerMode == 7) return "decisa dall'auto (AUTO): flusso tenue verso il viso";
        if (s.blowerMode < 0) return "non letta";
        boolean[] d = s.directions();
        if (!d[0] && !d[1] && !d[2]) return "valore sconosciuto";
        StringBuilder b = new StringBuilder();
        if (d[0]) b.append("parabrezza ");
        if (d[1]) b.append("viso ");
        if (d[2]) b.append("piedi ");
        return b.toString().trim().replace(' ', '+');
    }

    /** 1.5.0: ripristino prima della disinstallazione (scritto da {@link Ripristino}). */
    static volatile String disinstalla = NA + " (disinstallazione non richiesta)";

    private static volatile String direzione = NA + " (direzione non ancora letta)";

    /** Ogni valore letto deve diventare almeno una direzione (o AUTO): altrimenti l'aria non si disegna. */
    static String direzione(HvacClient.State s) {
        String r;
        if (s.blowerMode < 0) r = NA + " (l'auto non dice la direzione)";
        else if (s.blowerMode == 7) r = OK + " 7 = AUTO, flusso tenue verso il viso";
        else {
            boolean[] d = s.directions();
            r = d[0] || d[1] || d[2] ? OK + " " + s.blowerMode + " = " + dirText(s) : KO + " valore " + s.blowerMode + " non tradotto: aria non disegnata";
        }
        direzione = r;
        return r;
    }

    // ---- 2.0.0: tasti del volante e apertura dalla barra ------------------------------------------------------------

    /** ✗ solo se una pressione è rimasta senza fine o c'è stato un errore nel nostro codice. */
    static String tasti() {
        TastiVolante t = ClimaGuard.TASTI;
        int prese = t.prese(), senzaFine = t.senzaFine(), errori = t.errori();
        if (senzaFine > 0 || errori > 0)
            return KO + " pressioni senza rilascio " + senzaFine + ", errori " + errori + " (prese da MG4 Clima " + prese + ")";
        if (prese == 0) return NA + " (nessun tasto preso da MG4 Clima in questo avvio)";
        return OK + " " + prese + " pressioni prese da MG4 Clima, tutte con il rilascio";
    }

    private static volatile String barra = NA + " (area non ancora controllata)";

    /** ✗ solo se l'area serviva e non c'era, o il contrario. Nel log una riga solo quando l'esito cambia. */
    static void barra(Context c, boolean serve, boolean presente) {
        String r = serve == presente ? OK + " area " + (serve ? "presente con Android Auto/CarPlay davanti" : "assente: non serve")
                : KO + (serve ? " l'area serviva ma non c'è" : " l'area c'è ma non serve");
        String prima = barra;
        barra = r;
        if (!r.equals(prima) && (r.startsWith(KO) || prima.startsWith(KO))) Store.event(c, "verifica.barra: " + r);
    }

    /** Tutte le righe, per la diagnostica e i log. Thread qualsiasi. */
    static String lines(Context c) {
        StringBuilder sb = new StringBuilder();
        ClimaActivity a = ClimaActivity.current();
        sb.append("verifica.lato = ").append(lato(c, a == null ? null : a.climaView(), "schermata")).append('\n');
        if (Pannello.showing()) sb.append("verifica.lato.pannello = ").append(lato(c, Pannello.view(), "pannello")).append('\n');
        sb.append("verifica.sedili = ").append(sedili(c, a == null ? Pannello.client() : a.hvac(),
                a == null ? "schermata/pannello" : "schermata")).append('\n');
        sb.append("verifica.tendina = ").append(tendina).append('\n');
        sb.append("verifica.allgo = ").append(allgo).append('\n');
        sb.append("verifica.tema-pannello = ").append(temaPannello).append('\n');
        sb.append("verifica.direzione = ").append(direzione).append('\n');   // 1.4.10
        sb.append("verifica.sbrinamentoRapido = ").append(SbrinamentoRapido.lastCheck).append('\n');
        sb.append("verifica.log = ").append(LogSend.ruleCheck(c)).append('\n');
        sb.append("verifica.rete = ").append(Rete.check(c)).append('\n');   // 1.5.0
        sb.append("verifica.aggiornamento = ").append(Updater.shaCheck).append('\n');   // 1.5.3
        sb.append("verifica.tema = ").append(Tema.check()).append('\n');   // 1.5.1
        sb.append("verifica.rumore = ").append(Verifiche.OK).append(" righe ripetute tenute fuori in questo avvio: sistema riavviato ")
                .append(Store.deadHidden).append(", errori di rete ").append(Store.netHidden).append('\n');   // 1.5.1
        sb.append("verifica.tasti = ").append(tasti()).append('\n');   // 2.0.0
        sb.append("verifica.barra = ").append(barra).append('\n');   // 2.0.0
        sb.append("verifica.disinstalla = ").append(disinstalla).append('\n');   // 1.5.0
        return sb.toString();
    }
}
