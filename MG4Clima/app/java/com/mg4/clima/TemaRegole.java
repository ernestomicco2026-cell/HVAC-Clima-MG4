// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/**
 * 2.0.3 (regola comune «tema dal launcher»): scelta della fonte del tema, senza Android (prove/ProveTema.java).
 * <ul>
 *   <li>Settings.Global «mg4_tema» = «giorno» o «notte» (launcher 2.0.3 SWI68 / 1.0.3 SWI69-132-133): il launcher
 *       decide, Clima segue la chiave;</li>
 *   <li>chiave vuota (o un altro valore) con un launcher che la scrive: il launcher non decide più (officina, home MG
 *       tornata predefinita…): vale la scelta di Clima (Automatico = tema di sistema / alba-tramonto, Chiaro, Scuro);</li>
 *   <li>chiave vuota con un launcher MG4 vecchio, che non la conosce: come la 2.0.2 (tema che il launcher scrive nel
 *       sistema);</li>
 *   <li>launcher assente: la scelta di Clima.</li>
 * </ul>
 */
final class TemaRegole {
    static final String CHIAVE = "mg4_tema";
    static final int LAUNCHER_CHIAVE = 1, LAUNCHER_SISTEMA = 2, APP = 3;

    private TemaRegole() {}

    /** 0 = giorno, 1 = notte, -1 = vuota o altro valore. */
    static int daChiave(String v) {
        if (v == null) return -1;
        String t = v.trim().toLowerCase(java.util.Locale.ROOT);
        return t.equals("giorno") ? 0 : t.equals("notte") ? 1 : -1;
    }

    /** Versione da cui il launcher del modello scrive «mg4_tema». */
    static String versioneChiave(String modello) {
        return "SWI68".equals(modello) ? "2.0.3" : "1.0.3";
    }

    /**
     * Fonte da usare. launcher = versione di MG4 Launcher installata (null o vuota = non installato);
     * confronto = risultato di Updater.compare(launcher, versioneChiave) (≥ 0 = scrive la chiave).
     */
    static int fonte(String chiave, String launcher, int confronto) {
        if (daChiave(chiave) >= 0) return LAUNCHER_CHIAVE;
        if (launcher == null || launcher.isEmpty()) return APP;
        return confronto >= 0 ? APP : LAUNCHER_SISTEMA;
    }

    static String nome(int fonte) {
        return fonte == LAUNCHER_CHIAVE ? "launcher" : fonte == LAUNCHER_SISTEMA ? "sistema" : "scelta dell'app";
    }
}
