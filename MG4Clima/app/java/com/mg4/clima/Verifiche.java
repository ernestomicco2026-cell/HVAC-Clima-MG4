// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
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

    /** 2.0.2: finestra delle novità (scritto dalla schermata). Se nessuno la tocca: già vista per questa versione. */
    static volatile String novita = null;

    static String novita(Context c) {
        String n = novita;
        if (n != null) return n;
        return Store.newsSeen(c) >= BuildInfo.code(c) ? OK + " già vista per la " + BuildInfo.version(c)
                : NA + " (non ancora controllata: si controlla all'apertura della schermata)";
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
    static String volante() {
        TastiVolante t = ClimaGuard.TASTI;
        int prese = t.prese(), senzaFine = t.senzaFine(), errori = t.errori();
        if (senzaFine > 0 || errori > 0)
            return KO + " pressioni senza rilascio " + senzaFine + ", errori " + errori + " (prese da MG4 Clima " + prese + ")";
        if (prese == 0) return NA + " (nessun tasto preso da MG4 Clima in questo avvio)";
        return OK + " " + prese + " pressioni prese da MG4 Clima, tutte con il rilascio";
    }

    // ---- 2.0.1: regola comune X e ingranaggio --------------------------------------------------------------------
    /** NON_CONTROLLATO finché la schermata principale non è stata disegnata; null = come da regola. */
    private static final String NON_CONTROLLATO = "non ancora";
    private static volatile String tastiGrandi = NON_CONTROLLATO, tastoPiccolo;

    /**
     * Schermata principale appena disegnata: X nell'angolo (40 dal bordo alto e dal lato), ingranaggio accanto con 16
     * di spazio, riquadri 72. Disegni: ic_close (X grande di Clima, 54×40) e ic_gear (del launcher, 40×40), colore sub.
     */
    static void tastiGrandi(float w, boolean specchio, float xx, float gx) {
        float xAtteso = specchio ? 40 : w - 40 - 72;
        float gAtteso = specchio ? 40 + 72 + 16 : w - 40 - 72 - 16 - 72;
        tastiGrandi = xx == xAtteso && gx == gAtteso ? null
                : "posizione: X a " + Math.round(xx) + " (attesa " + Math.round(xAtteso) + "), ingranaggio a " + Math.round(gx)
                + " (atteso " + Math.round(gAtteso) + ")";
    }

    /** X delle impostazioni e dei pannelli: cerchio 64 col disegno da 30 (margine 17 per lato), in dp. */
    static void tastoPiccolo(int latoPx, int marginePx, float densita) {
        // dp con i decimali e 1 dp di tolleranza: con densità 1,33 o 1,5 l'arrotondamento dei px sposta di poco
        float lato = latoPx / densita, disegno = (latoPx - 2 * marginePx) / densita;
        tastoPiccolo = Math.abs(lato - 64) <= 1 && Math.abs(disegno - 30) <= 1 ? null
                : String.format(java.util.Locale.ROOT, "X piccola: lato %.1f, disegno %.1f (attesi 64 e 30)", lato, disegno);
    }

    static String tasti() {
        String g = tastiGrandi, p = tastoPiccolo;
        if (NON_CONTROLLATO.equals(g)) return NA + " (schermata principale non ancora disegnata)";
        if (g != null) return KO + " " + g;
        if (p != null) return KO + " " + p;
        return OK + " X e ingranaggio 72 con angoli 22 (ingranaggio del launcher 40×40, colore sub), X piccola 64 tonda (colore testo)";
    }

    // ---- 2.0.2: tema e cruscotto (issue #21) ----------------------------------------------------------------------
    /** Lettura del tema (1.5.1) + stile del cruscotto, tema in uso e immagini davvero mostrate. */
    static String tema(Context c, ClimaView v) {
        String chiave = Tema.verificaChiave(c);   // 2.0.3: chiave comune mg4_tema
        if (chiave.startsWith(KO)) return chiave + " · " + Tema.check();
        String confronto = Tema.confrontoLauncher(c);   // 2.0.2: tema del launcher = tema di Clima
        if (confronto.startsWith(KO)) return confronto + " · " + Tema.check();
        String lettura = Tema.check() + " · " + chiave.substring(chiave.startsWith(OK) ? OK.length() + 1 : NA.length() + 1) + " · " + (confronto.startsWith(OK) ? confronto.substring(OK.length() + 1)
                : confronto.startsWith(NA) ? confronto.substring(NA.length() + 1) : confronto);
        boolean giorno = Tema.isDay(c);
        int stile = Store.dashStyle(c);
        String cruscotto = cruscotto(stile, giorno, v == null ? null : v.varianteMostrata(), v != null && v.isDayTheme());
        if (cruscotto.startsWith(KO)) return cruscotto + " · lettura del tema: " + lettura;
        String resto = cruscotto.startsWith(OK) ? cruscotto.substring(OK.length() + 1) : cruscotto.substring(NA.length() + 1);
        return lettura + " · " + resto;
    }

    /**
     * Parte del cruscotto, senza Android (provata nel banco Robolectric): mostrata = null se la schermata non c'è,
     * "" se non è ancora disegnata, "-" se le immagini non si sono caricate.
     */
    static String cruscotto(int stile, boolean temaGiorno, String mostrata, boolean palettaGiorno) {
        String nome = stile == Store.STYLE_PHOTO ? "realistico" : "disegnato";
        String attesa = ClimaView.variante(stile, temaGiorno);
        String inizio = "cruscotto " + nome + " · tema " + (temaGiorno ? "giorno" : "notte");
        if (mostrata == null) return NA + " " + inizio + " · variante attesa " + attesa + " (schermata non aperta)";
        if (mostrata.isEmpty()) return NA + " " + inizio + " · variante attesa " + attesa + " (non ancora disegnata)";
        if (mostrata.equals("-")) return KO + " " + inizio + " · immagini " + attesa + " non caricate (disegno classico)";
        if (!mostrata.equals(attesa)) return KO + " " + inizio + " · mostrata " + mostrata + " invece di " + attesa;
        if (palettaGiorno != temaGiorno) return KO + " " + inizio + " · variante " + mostrata + " ma colori " + (palettaGiorno ? "giorno" : "notte");
        return OK + " " + inizio + " · variante mostrata " + mostrata;
    }

    // ---- 2.0.2: frecce della temperatura sempre colorate -------------------------------------------------------------
    static String frecce(ClimaView v) {
        if (v == null) return NA + " (schermata non aperta) · frecce sempre colorate, nessuna voce nelle impostazioni";
        return frecce(v.frecciaSu, v.frecciaGiu, v.HEAT, v.FREDDO, v.SUB, v.isDayTheme());
    }

    /** Senza Android: colori disegnati confrontati con quelli attesi (FF7A3D per alzare, blu freddo per abbassare). */
    static String frecce(int su, int giu, int caldo, int freddo, int spento, boolean giorno) {
        String tema = giorno ? "giorno" : "notte";
        if (su == 0 && giu == 0) return NA + " (frecce non ancora disegnate)";
        if (su == spento && giu == spento) return NA + " (clima non disponibile: frecce grigie) · tema " + tema;
        if (su == 0xFFFF7A3D && caldo == 0xFFFF7A3D && giu == freddo)
            return OK + " alza FF7A3D, abbassa " + hex(giu) + " · tema " + tema + " · sempre colorate";
        return KO + " alza " + hex(su) + ", abbassa " + hex(giu) + " (attesi FF7A3D e " + hex(freddo) + ") · tema " + tema;
    }

    private static String hex(int c) {
        return String.format(java.util.Locale.ROOT, "%06X", c & 0xFFFFFF);
    }

    // ---- 2.0.1: licenza ------------------------------------------------------------------------------------------
    /** ✓ se il testo della licenza nell'APK si apre ed è la GPL 3, e la voce Licenza ha il suo testo. */
    static String licenza(Context c) {
        String t = ClimaActivity.leggiLicenza(c);
        if (t == null) return KO + " testo della licenza assente dall'APK (assets/LICENSE)";
        if (!t.contains("GNU GENERAL PUBLIC LICENSE") || !t.contains("Version 3")) return KO + " assets/LICENSE non è la GNU GPL 3";
        if (!L.haTesto(c, R.string.s_license)) return KO + " voce Licenza senza testo";
        return OK + " GPL-3.0-or-later, testo completo nell'APK (" + t.length() + " caratteri), voce Licenza in Strumenti";
    }

    // ---- 2.0.1: icone col tema ----------------------------------------------------------------------------------
    /**
     * Tema in uso; icona dell'app: scura (android:icon) e chiara (meta-data mg4.icona_giorno) presenti e leggibili.
     * Le icone disegnate dall'app prendono i colori dalla palette del tema (ClimaView.theme). MG4 Clima non mostra
     * icone di altre app, quindi non c'è niente da contare né misure di barre da confrontare.
     */
    static String icone(Context c) {
        String tema = Tema.isDay(c) ? "giorno" : "notte";
        try {
            android.content.pm.ApplicationInfo ai = c.getPackageManager().getApplicationInfo(c.getPackageName(),
                    android.content.pm.PackageManager.GET_META_DATA);
            int chiara = ai.metaData == null ? 0 : ai.metaData.getInt("mg4.icona_giorno");
            if (chiara == 0) return KO + " tema " + tema + " · meta-data mg4.icona_giorno assente";
            if (c.getDrawable(chiara) == null || ai.icon == 0 || c.getDrawable(ai.icon) == null)
                return KO + " tema " + tema + " · icona chiara o scura non leggibile";
            return OK + " tema " + tema + " · icona dell'app scura e chiara (mg4.icona_giorno) · icone dei tasti con la palette del tema"
                    + " · nessuna icona di altre app mostrata";
        } catch (Throwable t) {
            return KO + " tema " + tema + " · " + t.getClass().getSimpleName();
        }
    }

    // ---- 2.0.1: chiusura con swipe ----------------------------------------------------------------------------------
    private static volatile String ultimoSwipe;

    /** Un gesto ha chiuso MG4 Clima (descrizione di GestoChiusura). */
    static void swipeRiconosciuto(String come) {
        ultimoSwipe = come;
    }

    /** Modo scelto, soglie in uso, ultimo swipe riconosciuto. Spento: niente da verificare. */
    static String swipe(Context c) {
        int m = Store.swipeMode(c);
        if (m == Store.SWIPE_OFF) return NA + " (chiusura con swipe spenta)";
        String u = ultimoSwipe;
        return OK + " modo " + Store.swipeName(m) + " · soglie: oltre " + Math.round(GestoChiusura.DISTANZA_PX) + " px e "
                + Math.round(GestoChiusura.VELOCITA_PX_S) + " px/s, nel pannello verticale oltre "
                + GestoChiusura.VERTICALE_SU_ORIZZONTALE + " volte l'orizzontale · ultimo: " + (u == null ? "non ancora" : u);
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
        L.pronto(c);   // 2.0.2: senza schermata aperta i testi non erano pronti e la voce Licenza risultava vuota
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
        sb.append("verifica.tema = ").append(tema(c, a == null ? Pannello.view() : a.climaView())).append('\n');   // 1.5.1, 2.0.2
        sb.append("verifica.rumore = ").append(Verifiche.OK).append(" righe ripetute tenute fuori in questo avvio: sistema riavviato ")
                .append(Store.deadHidden).append(", errori di rete ").append(Store.netHidden).append('\n');   // 1.5.1
        sb.append("verifica.volante = ").append(volante()).append('\n');   // 2.0.0 (2.0.1: prima verifica.tasti)
        sb.append("verifica.swipe = ").append(swipe(c)).append('\n');   // 2.0.1
        sb.append("verifica.tasti = ").append(tasti()).append('\n');   // 2.0.1: X e ingranaggio (regola comune)
        sb.append("verifica.testi = ").append(L.verifica(c)).append('\n');   // 2.0.2
        sb.append("verifica.licenza = ").append(licenza(c)).append('\n');   // 2.0.1
        sb.append("verifica.icone = ").append(icone(c)).append('\n');   // 2.0.1
        sb.append("verifica.frecce = ").append(frecce(a == null ? Pannello.view() : a.climaView())).append('\n');   // 2.0.2
        sb.append("verifica.salta = ").append(Updater.verificaSalta(c)).append('\n');   // 2.0.3
        sb.append("verifica.officina = ").append(Officina.verifica(c)).append('\n');   // 2.0.2
        sb.append("verifica.novita = ").append(novita(c)).append('\n');   // 2.0.2
        sb.append("verifica.barra = ").append(barra).append('\n');   // 2.0.0
        sb.append("verifica.avvioBloccato = ").append(Sblocco.verifica()).append('\n');   // 2.0.4
        sb.append("verifica.zonaBarra = ").append(ProjectionZone.verifica(c)).append('\n');   // 2.0.4
        sb.append("verifica.disinstalla = ").append(disinstalla).append('\n');   // 1.5.0
        return sb.toString();
    }
}
