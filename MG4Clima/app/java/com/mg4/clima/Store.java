// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Impostazioni (in device-protected storage: leggibili anche prima dello sblocco, così non si va mai in crash
 * all'accensione) e diagnostica su file (Android/data/com.mg4.clima/files/diagnostica.txt).
 */
public final class Store {
    private static final String TAG = "MG4Clima";

    private Store() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().createDeviceProtectedStorageContext()
                .getSharedPreferences("mg4clima", Context.MODE_PRIVATE);
    }

    /** Sostituire l'app clima originale quando si apre (interruttore). */
    public static boolean replace(Context c) {
        return sp(c).getBoolean("sostituisci", true);
    }

    public static void setReplace(Context c, boolean on) {
        sp(c).edit().putBoolean("sostituisci", on).apply();
    }

    /** 1.5.1: ultimo tema applicato (1 giorno, 0 notte, -1 nessuno), in memoria protetta: si legge prima dello sblocco. */
    static int savedTheme(Context c) {
        try {
            return sp(c).getInt("temaSalvato", -1);
        } catch (Throwable e) {
            return -1;
        }
    }

    static void setSavedTheme(Context c, boolean day) {
        try {
            if (savedTheme(c) != (day ? 1 : 0)) sp(c).edit().putInt("temaSalvato", day ? 1 : 0).apply();
        } catch (Throwable ignored) {
        }
    }

    // ---- 1.5.1: meno rumore nei log ------------------------------------------------------------------------------
    private static volatile boolean deadLogged;
    static volatile int deadHidden, netHidden;

    /** Il sistema Android si sta riavviando (DeadSystemException nella catena delle cause). */
    static boolean deadSystem(Throwable t) {
        for (int i = 0; t != null && i < 8; i++, t = t.getCause())
            if ("android.os.DeadSystemException".equals(t.getClass().getName())) return true;
        return false;
    }

    /** Una sola riga per avvio quando il sistema si riavvia; true se l'errore era questo (riga già scritta o tenuta fuori). */
    static boolean deadSystemOnce(Context c, Throwable t, String where) {
        if (!deadSystem(t)) return false;
        if (!deadLogged) {
            deadLogged = true;
            event(c, "sistema riavviato durante il controllo (" + where + ", DeadSystemException: non è un errore di MG4 Clima;"
                    + " questa riga una volta per avvio)");
        } else deadHidden++;
        return true;
    }

    /** Tipo di errore di rete (UnknownHost, SSL, Connect, Timeout, NoRoute), o null se non è un errore di rete. */
    static String netError(Throwable t) {
        for (int i = 0; t != null && i < 8; i++, t = t.getCause()) {
            if (t instanceof java.net.UnknownHostException || t instanceof javax.net.ssl.SSLException
                    || t instanceof java.net.ConnectException || t instanceof java.net.SocketTimeoutException
                    || t instanceof java.net.NoRouteToHostException) return t.getClass().getSimpleName();
        }
        return null;
    }

    /** Errore di rete: una riga al giorno per punto e per tipo. true se l'errore era di rete (riga scritta o tenuta fuori). */
    static boolean netOncePerDay(Context c, Throwable t, String where, String line) {
        String type = netError(t);
        if (type == null) return false;
        String key = "reteGiorno." + where + "." + type;
        String day = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date());
        try {
            if (day.equals(sp(c).getString(key, ""))) {
                netHidden++;
                return true;
            }
            sp(c).edit().putString(key, day).apply();
        } catch (Throwable ignored) {
        }
        event(c, line + " (" + type + ", senza rete: questa riga una volta al giorno)");
        return true;
    }

    /** 1.5.0: con la connessione dati dell'auto chiedere prima di scaricare un aggiornamento (acceso di serie). */
    public static boolean askOnData(Context c) {
        return sp(c).getBoolean("datiChiediPrima", true);
    }

    public static void setAskOnData(Context c, boolean on) {
        sp(c).edit().putBoolean("datiChiediPrima", on).apply();
    }

    /** Chiudere il menù a tendina che il sistema apre quando si accende/spegne il clima. */
    /** Pannello clima di sistema (1.1.0): 0 lascia, 1 chiudi solo con MG4 Clima aperto, 2 chiudi sempre. */
    public static final int PANEL_LEAVE = 0, PANEL_WITH_APP = 1, PANEL_ALWAYS = 2;

    public static int panelMode(Context c) {
        SharedPreferences s = sp(c);
        if (s.contains("pannelloModo")) return s.getInt("pannelloModo", PANEL_ALWAYS);
        return s.getBoolean("chiudiTendina", true) ? PANEL_ALWAYS : PANEL_LEAVE;   // come prima della 1.1.0
    }

    public static void setPanelMode(Context c, int m) {
        sp(c).edit().putInt("pannelloModo", m).putBoolean("chiudiTendina", m != PANEL_LEAVE).apply();
    }

    /** Lingua (1.2.0): "auto" = quella dell'auto, altrimenti il codice scelto (it, en, …). */
    public static String language(Context c) {
        return sp(c).getString("lingua", L.AUTO);
    }

    public static void setLanguage(Context c, String code) {
        sp(c).edit().putString("lingua", code).apply();
    }

    /** Stile del cruscotto (1.2.0): 0 disegnato, 1 realistico (foto). */
    public static final int STYLE_DRAWN = 0, STYLE_PHOTO = 1;

    public static int dashStyle(Context c) {
        return sp(c).getInt("stileCruscotto", STYLE_DRAWN);
    }

    public static void setDashStyle(Context c, int s) {
        sp(c).edit().putInt("stileCruscotto", s).apply();
    }

    /** Tasti Parabrezza e Lunotto nella fila in basso (1.2.0, spenti di default: ci sono i tasti fisici). */
    public static boolean defrostTiles(Context c) {
        return sp(c).getBoolean("tastiSbrinamento", false);
    }

    public static void setDefrostTiles(Context c, boolean on) {
        sp(c).edit().putBoolean("tastiSbrinamento", on).apply();
    }

    /** Aria animata nella schermata del clima (1.1.0, accesa di default). */
    public static boolean animatedAir(Context c) {
        return sp(c).getBoolean("ariaAnimata", true);
    }

    public static void setAnimatedAir(Context c, boolean on) {
        sp(c).edit().putBoolean("ariaAnimata", on).apply();
    }

    public static boolean closeShade(Context c) {
        return panelMode(c) != PANEL_LEAVE;
    }

    public static void setCloseShade(Context c, boolean on) {
        setPanelMode(c, on ? PANEL_ALWAYS : PANEL_LEAVE);
    }

    /** Modello scelto a mano nelle impostazioni ("" = riconosciuto in automatico). */
    public static String model(Context c) {
        return sp(c).getString("modello", "");
    }

    public static void setModel(Context c, String m) {
        sp(c).edit().putString("modello", m == null ? "" : m).commit();
    }

    /** Guida a destra (la schermata si specchia). */
    public static boolean rightHand(Context c) {
        return sp(c).getBoolean("guidaDestra", false);
    }

    public static void setRightHand(Context c, boolean on) {
        sp(c).edit().putBoolean("guidaDestra", on).apply();
    }

    /**
     * Chiusura con swipe: 0 spenta, 1 dal basso verso l'alto, 2 dall'alto verso il basso, 3 automatica (1.3.1: swipe
     * verticale in entrambe le direzioni e da entrambi i bordi). 1.3.1: automatica di default (prima spenta).
     */
    public static final int SWIPE_OFF = 0, SWIPE_UP = 1, SWIPE_DOWN = 2, SWIPE_AUTO = 3;

    public static int swipeMode(Context c) {
        int m = sp(c).getInt("swipeMode", SWIPE_AUTO);
        return m >= SWIPE_OFF && m <= SWIPE_AUTO ? m : SWIPE_AUTO;
    }

    static String swipeName(int m) {
        return m == SWIPE_OFF ? "spenta" : m == SWIPE_UP ? "verso l'alto" : m == SWIPE_DOWN ? "verso il basso" : "automatica";
    }

    /** Versione per cui è già stata chiesta la verifica all'apertura (1.3.1: una volta per versione). */
    public static String askedVerify(Context c) {
        return sp(c).getString("verificaChiesta", "");
    }

    public static void setAskedVerify(Context c, String v) {
        sp(c).edit().putString("verificaChiesta", v == null ? "" : v).apply();
    }

    /** 1.3.3: parti già fatte del test / della verifica interrotti ("" = niente da riprendere). */
    /**
     * 1.4.4: prova della verifica non riuscita (sedili, volante, ricircolo), per versione di MG4 Clima e versione
     * dell'app clima originale: non si ripete, si usa il risultato salvato. "" = mai fallita.
     */
    public static String partFailed(Context c, String climaVer, String origVer, String part) {
        return sp(c).getString("provaKo_" + climaVer + "_" + origVer + "_" + part, "");
    }

    public static void setPartFailed(Context c, String climaVer, String origVer, String part, String detail) {
        sp(c).edit().putString("provaKo_" + climaVer + "_" + origVer + "_" + part, detail).apply();
    }

    /** 1.4.4: verifica già fallita per questa coppia di versioni: non si ripropone da sola all'apertura. */
    public static boolean verifyFailed(Context c, String climaVer, String origVer) {
        return sp(c).getBoolean("verificaKo_" + climaVer + "_" + origVer, false);
    }

    public static void setVerifyFailed(Context c, String climaVer, String origVer) {
        sp(c).edit().putBoolean("verificaKo_" + climaVer + "_" + origVer, true).apply();
    }

    /** 1.4.4: ultimo ritorno alla chiusura (1.4.7: riga clima.chiusura). */
    private static volatile String ritorno = "nessuna chiusura in questa accensione";

    public static void setRitorno(Context c, String line) {
        ritorno = line;
        event(c, "clima.chiusura: " + line);
    }

    /** 1.4.6 (issue #12): scambio dei sedili guida/passeggero (comandi e letture), spento di serie. */
    /** 1.4.10: sbrinamento rapido: durata in minuti (5 / 10 / 15, 10 di serie) e "acceso, da rimettere com'era". */
    public static int quickDefrostMinutes(Context c) {
        int m = sp(c).getInt("sbrinamentoRapidoMin", 10);
        return m == 5 || m == 15 ? m : 10;
    }

    public static void setQuickDefrostMinutes(Context c, int m) {
        sp(c).edit().putInt("sbrinamentoRapidoMin", m).apply();
    }

    static boolean quickDefrostPending(Context c) {
        return sp(c).getBoolean("sbrinamentoRapidoAcceso", false);
    }

    static void setQuickDefrostPending(Context c, boolean on) {
        sp(c).edit().putBoolean("sbrinamentoRapidoAcceso", on).apply();
    }

    /** 1.4.9 (issue #12): sedili guida/passeggero. Automatico = invertiti con la guida a destra (di serie). */
    public static final int SEATS_AUTO = 0, SEATS_NORMAL = 1, SEATS_SWAPPED = 2;

    /** Scelta dei sedili. Chi nella 1.4.6–1.4.8 aveva acceso l'inversione a mano la ritrova come Invertiti. */
    public static int seatsMode(Context c) {
        SharedPreferences p = sp(c);
        if (p.contains("sedili")) return Math.max(SEATS_AUTO, Math.min(SEATS_SWAPPED, p.getInt("sedili", SEATS_AUTO)));
        return p.getBoolean("scambiaSedili", false) ? SEATS_SWAPPED : SEATS_AUTO;
    }

    public static void setSeatsMode(Context c, int mode) {
        sp(c).edit().putInt("sedili", mode).remove("scambiaSedili").apply();
    }

    /** Sedili invertiti adesso: Invertiti, oppure Automatico con la guida a destra. */
    public static boolean swapSeats(Context c) {
        int m = seatsMode(c);
        return m == SEATS_SWAPPED || (m == SEATS_AUTO && rightHand(c));
    }

    static String seatsModeName(int m) {
        return m == SEATS_SWAPPED ? "invertiti" : m == SEATS_NORMAL ? "normali" : "automatico";
    }

    /** 1.4.9 (issue #18): lato dei comandi. Segui la guida (di serie) / Sinistra / Destra: solo i comandi, non il disegno. */
    public static final int SIDE_FOLLOW = 0, SIDE_LEFT = 1, SIDE_RIGHT = 2;

    public static int controlsSide(Context c) {
        int v = sp(c).getInt("latoComandi", SIDE_FOLLOW);
        return v < SIDE_FOLLOW || v > SIDE_RIGHT ? SIDE_FOLLOW : v;
    }

    public static void setControlsSide(Context c, int side) {
        sp(c).edit().putInt("latoComandi", side).apply();
    }

    /** Comandi a destra adesso. */
    public static boolean controlsRight(Context c) {
        int s = controlsSide(c);
        return s == SIDE_RIGHT || (s == SIDE_FOLLOW && rightHand(c));
    }

    /** 1.4.9: riga clima.lato (guida, scelta, lato effettivo). */
    static String sideText(Context c) {
        return "guida " + (rightHand(c) ? "destra" : "sinistra") + " · scelta " + sideName(controlsSide(c))
                + " · comandi a " + (controlsRight(c) ? "destra" : "sinistra");
    }

    /** 1.4.9: riga clima.sedili (guida, scelta, sedili effettivi). */
    static String seatsText(Context c) {
        return "guida " + (rightHand(c) ? "destra" : "sinistra") + " · scelta " + seatsModeName(seatsMode(c))
                + " · comandi dei sedili " + (swapSeats(c) ? "invertiti (guidatore ↔ passeggero)" : "normali");
    }

    static String sideName(int s) {
        return s == SIDE_RIGHT ? "destra" : s == SIDE_LEFT ? "sinistra" : "segui la guida";
    }

    /** 1.4.6: tema di MG4 Clima: Automatico (come il launcher/sistema), Chiaro, Scuro. */
    public static final int THEME_AUTO = 0, THEME_LIGHT = 1, THEME_DARK = 2;

    public static int themeMode(Context c) {
        return sp(c).getInt("temaScelto", THEME_AUTO);
    }

    public static void setThemeMode(Context c, int m) {
        sp(c).edit().putInt("temaScelto", m).apply();
    }

    /** 1.4.4: chiusura automatica dopo N secondi senza tocchi (0 = mai). */
    public static final int[] AUTO_CLOSE = {0, 10, 20, 30, 60};

    public static int autoClose(Context c) {
        return sp(c).getInt("chiudiDopo", 0);
    }

    public static void setAutoClose(Context c, int sec) {
        sp(c).edit().putInt("chiudiDopo", sec).apply();
    }

    public static String testProgress(Context c, String kind) {
        return sp(c).getString("ripresa_" + kind, "");
    }

    public static void setTestProgress(Context c, String kind, String json) {
        sp(c).edit().putString("ripresa_" + kind, json == null ? "" : json).apply();
    }

    /**
     * Comandi dal joystick del volante: 0 spenti, 1 accesi (joystick destro). 1.4.0: la scelta "joystick sinistro" non
     * c'è più (nei log manda gli stessi codici del destro): chi l'aveva scelta passa al destro. Di default accesi, ma
     * spenti se su questo software i tasti non si possono tenere in esclusiva (arrivano anche alla musica).
     */
    public static final int JOY_OFF = 0, JOY_RIGHT = 1, JOY_LEFT = 2;

    public static int joystick(Context c) {
        SharedPreferences s = sp(c);
        if (s.contains("joystick")) return s.getInt("joystick", JOY_RIGHT) == JOY_OFF ? JOY_OFF : JOY_RIGHT;
        // 1.4.2: acceso di default anche dove l'esclusiva non è possibile (i comandi vanno col broadcast; nelle
        // impostazioni c'è la spiegazione che volume e brano possono cambiare insieme al clima)
        return JOY_RIGHT;
    }

    public static void setJoystick(Context c, int m) {
        sp(c).edit().putInt("joystick", m == JOY_OFF ? JOY_OFF : JOY_RIGHT).apply();
    }

    /** 1.4.0: codici di fabbrica del joystick destro (14 associazioni nei log, SWI68 e SWI69: tutte uguali). */
    static final int[] FACTORY_RIGHT = {297, 298, 299, 300, 301};   // su, giù, sinistra, destra, ok

    /** Codice del tasto associato a un'azione del joystick (su, giu, sinistra, destra, ok), -1 se non associato. */
    public static int joyCode(Context c, int side, String action) {
        int v = sp(c).getInt("joy" + side + "_" + action, -1);
        if (v >= 0 || side != JOY_RIGHT) return v;
        for (int i = 0; i < Joystick.ACTIONS.length; i++) if (Joystick.ACTIONS[i].equals(action)) return FACTORY_RIGHT[i];
        return -1;
    }

    /** L'associazione del joystick destro è quella di fabbrica (nessuna associazione salvata a mano). */
    public static boolean joyFactory(Context c) {
        for (String a : Joystick.ACTIONS) if (sp(c).contains("joy" + JOY_RIGHT + "_" + a)) return false;
        return true;
    }

    public static void setJoyCode(Context c, int side, String action, int code) {
        sp(c).edit().putInt("joy" + side + "_" + action, code).apply();
    }

    public static void clearJoy(Context c, int side) {
        SharedPreferences.Editor e = sp(c).edit();
        for (String a : Joystick.ACTIONS) e.remove("joy" + side + "_" + a);
        e.apply();
    }

    /**
     * 1.4.0: esclusiva dei tasti del volante su questo software dell'auto: -1 non ancora provata, 1 riuscita
     * (con il filtro attivo le altre app non ricevono più i tasti), 0 non possibile (li ricevono lo stesso).
     */
    // 1.4.2: chiave nuova ("joyEsclusiva2_"): le misure della 1.4.0/1.4.1 non contano più (la 1.4.0 accendeva il
    // filtro solo all'apertura e la 1.4.1 poteva non consultare la schermata se l'app in primo piano era letta male),
    // quindi su ogni auto l'esclusiva si rimisura.
    public static int joyExclusive(Context c) {
        return sp(c).getInt("joyEsclusiva2_" + Model.software(), -1);
    }

    public static void setJoyExclusive(Context c, int v, String detail) {
        sp(c).edit().putInt("joyEsclusiva2_" + Model.software(), v).putString("joyEsclusivaDettaglio", detail).apply();
    }

    public static String joyExclusiveDetail(Context c) {
        return sp(c).getString("joyEsclusivaDettaglio", "");
    }

    /** 1.4.8 (issue #17): frecce della temperatura colorate (alzare = caldo, abbassare = freddo), accese di serie. */
    public static boolean coloredArrows(Context c) {
        return sp(c).getBoolean("frecceColorate", true);
    }

    public static void setColoredArrows(Context c, boolean on) {
        sp(c).edit().putBoolean("frecceColorate", on).apply();
    }

    /** 1.4.0: scritte sotto le icone dei pulsanti (accese di default); spente = solo icone più grandi. */
    public static boolean showLabels(Context c) {
        return sp(c).getBoolean("scritte", true);
    }

    public static void setShowLabels(Context c, boolean on) {
        sp(c).edit().putBoolean("scritte", on).apply();
    }

    /**
     * 1.4.0: valore (in decimi di grado) da mandare all'auto per LO e HI sul servizio caradapter, scelto dalla verifica
     * per quella versione dell'app clima originale. NaN = nessun valore funziona: LO / HI nascosti. null = mai provato.
     */
    public static Float tempLimit(Context c, String which, String version) {
        String k = "limite" + which + "_" + version;
        SharedPreferences s = sp(c);
        if (!s.contains(k)) return null;
        return s.getFloat(k, Float.NaN);
    }

    public static void setTempLimit(Context c, String which, String version, float v) {
        sp(c).edit().putFloat("limite" + which + "_" + version, v).apply();
    }

    /**
     * 1.4.2: intervallo di temperatura misurato dalla verifica per questa versione dell'app clima originale:
     * {LO da mandare, LO come lo rilegge l'auto, HI da mandare, HI come lo rilegge l'auto, ventola massima (-1 = non
     * misurata)}. NaN in LO/HI = nessun valore funziona (nascosto). null = mai misurato con la 1.4.2.
     */
    public static float[] tempRange(Context c, String version) {
        String v = sp(c).getString("intervallo_" + version, null);
        if (v == null) return null;
        String[] p = v.split(";");
        if (p.length != 5) return null;
        float[] r = new float[5];
        try {
            for (int i = 0; i < 5; i++) r[i] = "nan".equals(p[i]) ? Float.NaN : Float.parseFloat(p[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return r;
    }

    /** 1.4.6: SWI69/SWI132 con LO nascosto: minimo numerico misurato dalla verifica (0 = non misurato). */
    public static int minNumeric(Context c, String version) {
        return sp(c).getInt("minimoNumerico_" + version, 0);
    }

    public static void setMinNumeric(Context c, String version, int v) {
        sp(c).edit().putInt("minimoNumerico_" + version, v).apply();
    }

    public static void setTempRange(Context c, String version, float loSend, float loRead, float hiSend, float hiRead, int fanMax) {
        float[] r = {loSend, loRead, hiSend, hiRead, fanMax};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            if (i > 0) b.append(';');
            b.append(Float.isNaN(r[i]) ? "nan" : String.valueOf(r[i]));
        }
        sp(c).edit().putString("intervallo_" + version, b.toString()).apply();
    }

    /** 1.4.2: zona per aprire MG4 Clima dalla barra in alto durante Android Auto / CarPlay (spenta di default). */
    public static boolean projectionZone(Context c) {
        return sp(c).getBoolean("zonaProiezione", false);
    }

    public static void setProjectionZone(Context c, boolean on) {
        sp(c).edit().putBoolean("zonaProiezione", on).apply();
    }

    // ---- 1.4.2: aggiornamento forzato e avvisi da remoto -----------------------------------------------------------
    public static int forcedTries(Context c, String version) {
        return sp(c).getInt("forzatoTentativi_" + version, 0);
    }

    public static void setForcedTries(Context c, String version, int n) {
        sp(c).edit().putInt("forzatoTentativi_" + version, n).apply();
    }

    public static boolean noticeShown(Context c, String id) {
        return sp(c).getStringSet("avvisiMostrati", java.util.Collections.emptySet()).contains(id);
    }

    public static void setNoticeShown(Context c, String id) {
        java.util.Set<String> s = new java.util.HashSet<>(sp(c).getStringSet("avvisiMostrati", java.util.Collections.emptySet()));
        s.add(id);
        sp(c).edit().putStringSet("avvisiMostrati", s).apply();
    }

    public static boolean noticeConfirmed(Context c, String id) {
        return sp(c).getStringSet("avvisiOk", java.util.Collections.emptySet()).contains(id);
    }

    public static void setNoticeConfirmed(Context c, String id) {
        java.util.Set<String> s = new java.util.HashSet<>(sp(c).getStringSet("avvisiOk", java.util.Collections.emptySet()));
        s.add(id);
        sp(c).edit().putStringSet("avvisiOk", s).apply();
    }

    public static String noticesSeen(Context c) {
        java.util.Set<String> s = sp(c).getStringSet("avvisiMostrati", java.util.Collections.emptySet());
        return s.isEmpty() ? "nessuno" : String.join(", ", new java.util.TreeSet<>(s));
    }

    /** 1.4.0: posizione e misura della schermata sullo schermo (per la finestra pronta che copre il lampeggio). */
    public static int[] screenRect(Context c) {
        String v = sp(c).getString("riquadroSchermata", "");
        String[] p = v.split(",");
        if (p.length != 4) return null;
        try {
            int[] r = new int[4];
            for (int i = 0; i < 4; i++) r[i] = Integer.parseInt(p[i]);
            return r[2] > 100 && r[3] > 100 ? r : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static void setScreenRect(Context c, int x, int y, int w, int h) {
        String v = x + "," + y + "," + w + "," + h;
        if (!v.equals(sp(c).getString("riquadroSchermata", ""))) sp(c).edit().putString("riquadroSchermata", v).apply();
    }

    /** 1.4.0: finestra pronta all'apertura al posto dell'app originale (accesa di default). */
    public static boolean quickCover(Context c) {
        return sp(c).getBoolean("finestraPronta", true);
    }

    public static void setQuickCover(Context c, boolean on) {
        sp(c).edit().putBoolean("finestraPronta", on).apply();
    }

    /** 1.4.0: ultima versione di cui è stato mostrato il popup "Novità". */
    public static int newsSeen(Context c) {
        return sp(c).getInt("novitaViste", 0);
    }

    public static void setNewsSeen(Context c, int code) {
        sp(c).edit().putInt("novitaViste", code).apply();
    }

    /** Prima installazione (nessuna impostazione salvata): niente popup Novità. Da chiamare all'avvio. */
    public static boolean fresh(Context c) {
        return sp(c).getAll().isEmpty();
    }

    /** Ora con i millisecondi, per misurare il lampeggio (1.3.1). */
    public static String ms(long wall) {
        return new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date(wall));
    }

    public static void setSwipeMode(Context c, int m) {
        sp(c).edit().putInt("swipeMode", m).apply();
    }

    /** Versioni dell'app clima originale verificate su quest'auto (1.3.0). */
    public static boolean isVerified(Context c, String v) {
        return ("|" + sp(c).getString("verificate", "") + "|").contains("|" + v + "|");
    }

    public static void addVerified(Context c, String v) {
        if (v == null || v.isEmpty() || isVerified(c, v)) return;
        String old = sp(c).getString("verificate", "");
        sp(c).edit().putString("verificate", old.isEmpty() ? v : old + "|" + v).apply();
    }

    /** Versione vista ma non ancora verificata ("" = nessuna). */
    public static String pendingVerify(Context c) {
        return sp(c).getString("daVerificare", "");
    }

    public static void setPendingVerify(Context c, String v) {
        sp(c).edit().putString("daVerificare", v == null ? "" : v).apply();
    }

    /** Fino a quando la sostituzione è sospesa (modalità officina); 0 = mai. */
    public static long bypassUntil(Context c) {
        return sp(c).getLong("bypassFinoA", 0);
    }

    /** Per un po' l'app clima originale non viene sostituita (aperta apposta). */
    public static void bypass(Context c, long ms) {
        sp(c).edit().putLong("bypassFinoA", System.currentTimeMillis() + ms).apply();
    }

    public static boolean bypassed(Context c) {
        return System.currentTimeMillis() < sp(c).getLong("bypassFinoA", 0);
    }

    /** Codice anonimo di questa installazione (per la cartella dei log). */
    public static String installId(Context c) {
        String id = sp(c).getString("id", "");
        if (id.isEmpty()) {
            id = java.util.UUID.randomUUID().toString().substring(0, 8);
            sp(c).edit().putString("id", id).apply();
        }
        return id;
    }

    // ---------------------------------------------------------------------- diagnostica

    private static final ArrayDeque<String> EVENTS = new ArrayDeque<>();
    private static String lastState = "";
    private static long lastWrite;

    private static int eventCount, sentCount;

    /** Ci sono eventi nuovi dall'ultimo invio dei log. */
    public static synchronized boolean unsent() {
        return eventCount != sentCount;
    }

    public static synchronized void markSent() {
        sentCount = eventCount;
        notable = false;
    }

    // ---- 1.4.10: meno log ------------------------------------------------------------------------------------------
    // Il log "uscita" parte solo se dall'ultimo invio c'è stato un fatto da guardare (errore, ✗, novità di versione,
    // sostituzione accesa/spenta). Le altre righe restano in un file (anche se il processo si chiude) e partono nel
    // log "giornaliero" al primo avvio del giorno dopo, o con "Invia log".
    private static final java.util.regex.Pattern NOTABLE = java.util.regex.Pattern.compile(
            "✗|[Ee]rrore|ERRORE|Exception|eccezione|non riuscit|fallit|novità della|sostituzione (attivata|spenta)");
    private static final java.util.regex.Pattern NET = java.util.regex.Pattern.compile(
            "UnknownHost|Unable to resolve|senza rete|log\\.invio");
    private static boolean notable;
    private static String notableWhy = "";
    /** Righe rimaste nel file da un processo precedente (null = non ancora lette). */
    private static String before;

    static boolean isNotable(String what) {
        return NOTABLE.matcher(what).find() && !NET.matcher(what).find();
    }

    /** Fatto da guardare dall'ultimo invio (per il log "uscita"). */
    public static synchronized boolean notableUnsent() {
        return notable;
    }

    static synchronized String notableWhy() {
        return notableWhy;
    }

    private static File pendingFile(Context c) {
        return new File(c.getApplicationContext().createDeviceProtectedStorageContext().getFilesDir(), "eventi-da-inviare.txt");
    }

    private static void loadBefore(Context c) {
        if (before != null) return;
        before = "";
        try {
            File f = pendingFile(c);
            if (f.exists() && f.length() > 0) {
                byte[] b = new byte[(int) Math.min(f.length(), 300_000)];
                try (java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r")) {
                    r.seek(f.length() - b.length);
                    r.readFully(b);
                }
                before = new String(b, "UTF-8");
            }
        } catch (Throwable e) {
            Log.w(TAG, "eventi in attesa: " + e);
        }
    }

    private static void appendPending(Context c, String line) {
        try {
            File f = pendingFile(c);
            if (f.length() > 400_000) {   // tetto: si tiene la parte finale (gli ultimi 200 KB del file)
                byte[] b = new byte[200_000];
                try (java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r")) {
                    r.seek(f.length() - b.length);
                    r.readFully(b);
                }
                try (FileOutputStream o = new FileOutputStream(f)) {
                    o.write(b);
                }
            }
            try (FileOutputStream o = new FileOutputStream(f, true)) {
                o.write((line + "\n").getBytes("UTF-8"));
            }
        } catch (Throwable e) {
            Log.w(TAG, "eventi in attesa: " + e);
        }
    }

    /** Righe in attesa di invio (anche di processi precedenti), per il log giornaliero. */
    static synchronized boolean hasPending(Context c) {
        loadBefore(c);
        return eventCount != sentCount || !before.isEmpty() || pendingFile(c).length() > 0;
    }

    /** Dopo un invio: il file degli eventi in attesa si svuota (le righe sono nel log appena preparato). */
    static synchronized void clearPending(Context c) {
        loadBefore(c);
        before = "";
        try {
            new FileOutputStream(pendingFile(c)).close();
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void event(Context c, String what) {
        eventCount++;
        if (isNotable(what) && !notable) {   // 1.4.10
            notable = true;
            notableWhy = what.length() > 80 ? what.substring(0, 80) : what;
        }
        loadBefore(c);
        appendPending(c, new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date()) + "  " + what);
        String line = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + what;
        Log.i(TAG, what);
        EVENTS.addLast(line);
        while (EVENTS.size() > 400) EVENTS.removeFirst();
        write(c, true);
    }

    /** Stato letto dall'auto: si scrive solo se cambia (o al massimo ogni 30 s). */
    public static synchronized void diag(Context c, String state) {
        boolean changed = !state.equals(lastState);
        lastState = state;
        if (changed || System.currentTimeMillis() - lastWrite > 30_000) write(c, changed);
    }

    public static synchronized String text(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("MG4 Clima ").append(BuildInfo.version(c)).append(" · ")
                .append(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("modello: ").append(Model.get(c)).append(Model.manual(c) ? " (scelto a mano)" : " (riconosciuto: " + Model.how(c) + ")")
                .append(" · software ").append(Model.software().isEmpty() ? "?" : Model.software()).append('\n');
        int pm = panelMode(c);
        sb.append("lingua: ").append(language(c)).append(" · cruscotto: ").append(dashStyle(c) == STYLE_PHOTO ? "realistico" : "disegnato")
                .append(" · tasti parabrezza/lunotto: ").append(defrostTiles(c) ? "sì" : "no").append('\n');
        sb.append("chiusura pannello/tendina: ").append(pm == PANEL_ALWAYS ? "sempre" : pm == PANEL_WITH_APP ? "solo con MG4 Clima aperto" : "spenta")
                .append(Model.sysUiPanel(c) ? " · interfaccia pannello di sistema: " + SysUiPanel.interfaceName() : "").append('\n');
        sb.append("chiusura con swipe: ").append(swipeName(swipeMode(c))).append('\n');
        int js = joystick(c);
        sb.append("comandi dal joystick: ").append(js == JOY_OFF ? "spenti" : "joystick destro")
                .append(" (").append(Joystick.mapText(c, JOY_RIGHT)).append(joyFactory(c) ? ", di fabbrica" : ", associato a mano").append(')')
                .append(joyCode(c, JOY_LEFT, "su") >= 0 ? " · sinistro: " + Joystick.mapText(c, JOY_LEFT) : "").append('\n');
        sb.append("joystick.esclusiva = ").append(Joystick.exclusiveLine(c)).append('\n');
        sb.append("joystick.tasti del filtro = ").append(ClimaGuard.seenText()).append('\n');
        sb.append("aggiornamento.stato = ").append(Remote.updateState()).append('\n');
        sb.append("avvisi.stato = ").append(Remote.noticeState()).append('\n');
        sb.append("tema = ").append(Tema.stateText(c)).append('\n');
        sb.append("sedili = guida rilevata dall'auto: non disponibile (l'app clima originale non la legge e non scambia i sedili)")
                .append(" · guida nella grafica: ").append(rightHand(c) ? "destra" : "sinistra")
                .append(" · clima.lato = comandi ").append(controlsRight(c) ? "destra" : "sinistra")
                .append(" (scelta: ").append(sideName(controlsSide(c))).append(")")
                .append(" · clima.sedili = ").append(seatsModeName(seatsMode(c)))
                .append(" → ").append(swapSeats(c) ? "invertiti" : "normali").append('\n');
        sb.append("clima.avvio = ").append(ClimaGuard.avvioText()).append('\n');
        sb.append(Verifiche.lines(c));   // 1.4.9: controlli automatici (✓ / ✗ / non disponibile)
        sb.append("clima.aperta = ").append(ClimaActivity.apertaText()).append(" · davanti ").append(ClimaGuard.foreground())
                .append(" · pannello ").append(Pannello.stateText()).append('\n');
        String hr = com.mg4.homerescue.HomeRescue.last(c);
        sb.append("clima.homeRescue = ").append(hr == null ? "niente da segnalare" : hr).append('\n');
        sb.append("clima.chiusura = ").append(ritorno).append(" · chiusura automatica ")
                .append(autoClose(c) == 0 ? "mai" : autoClose(c) + " s").append('\n');
        sb.append("clima.proiezione = ").append(ProjectionZone.stateText(c)).append('\n');
        sb.append("scritte sui pulsanti: ").append(showLabels(c) ? "sì" : "no")
                .append(" · frecce colorate: ").append(coloredArrows(c) ? "sì" : "no").append(" · finestra pronta: ")
                .append(quickCover(c) ? "sì" : "no").append('\n');
        sb.append("app clima originale: ").append(ClimaGuard.originalLine(c)).append('\n');
        if (!Model.saic(c)) sb.append("temperatura (verifica): ").append(CarAdapterBackend.limitsText()).append('\n');
        sb.append("clima.intervallo = ").append(Model.saic(c) ? SaicBackend.rangeText() : CarAdapterBackend.rangeText()).append('\n');
        sb.append("sostituzione: ").append(replace(c) ? "attiva" : "spenta")
                .append(bypassed(c) ? " (sospesa: app originale aperta apposta)" : "")
                .append(" · accessibilità: ").append(ClimaGuard.enabledState(c)).append('\n');
        sb.append("\n== STATO LETTO ==\n").append(lastState).append('\n');
        sb.append("\n== EVENTI ==\n");
        for (String e : EVENTS) sb.append(e).append('\n');
        // 1.4.10: righe di sessioni precedenti non ancora inviate (il processo si è chiuso prima del log)
        if (before != null && !before.isEmpty()) sb.append("\neventi di prima, non ancora inviati:\n").append(before);
        return sb.toString();
    }

    private static void write(Context c, boolean log) {
        lastWrite = System.currentTimeMillis();
        try {
            File dir = c.getApplicationContext().getExternalFilesDir(null);
            if (dir == null) return;
            try (FileOutputStream o = new FileOutputStream(new File(dir, "diagnostica.txt"))) {
                o.write(text(c).getBytes("UTF-8"));
            }
        } catch (Throwable e) {
            if (log) Log.w(TAG, "diagnostica: " + e);
        }
    }
}
