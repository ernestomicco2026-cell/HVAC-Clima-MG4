// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

/** 2.0.1: prove in Java semplice di {@link GestoChiusura} (senza Android). */
public final class ProveSwipe {
    private static int fatte, fallite;

    static void vero(boolean b, String cosa) {
        fatte++;
        if (!b) {
            fallite++;
            System.out.println("  ✗ " + cosa);
        }
    }

    static final int OFF = GestoChiusura.SPENTO, BASSO = GestoChiusura.DAL_BASSO, ALTO = GestoChiusura.DALL_ALTO,
            AUTO = GestoChiusura.AUTOMATICO;
    static final int P = GestoChiusura.PANNELLO, BA = GestoChiusura.BORDO_ALTO, BB = GestoChiusura.BORDO_BASSO;

    public static void main(String[] a) {
        casiDelPrompt();
        stessoEsitoDellaVersione200();
        strisce();
        tentativiDaScrivere();
        descrizioni();
        System.out.println("ProveSwipe: " + (fatte - fallite) + "/" + fatte + " passate");
        if (fallite > 0) System.exit(1);
    }

    static void casiDelPrompt() {
        vero(GestoChiusura.chiude(P, AUTO, 5, -200, -900), "pannello: dal basso verso l'alto valido");
        vero(GestoChiusura.chiude(P, AUTO, -5, 200, 900), "pannello: dall'alto verso il basso valido");
        vero(GestoChiusura.chiude(BB, BASSO, 0, -120, -600), "bordo basso: valido");
        vero(GestoChiusura.chiude(BA, ALTO, 0, 120, 600), "bordo alto: valido");
        vero(!GestoChiusura.chiude(P, AUTO, 0, -60, -900), "troppo corto (60 px esatti non bastano)");
        vero(!GestoChiusura.chiude(P, AUTO, 0, -300, -100), "troppo lento (100 px/s esatti non bastano)");
        vero(!GestoChiusura.chiude(P, AUTO, 300, -200, -900), "orizzontale");
        vero(!GestoChiusura.chiude(P, AUTO, 134, -200, -900), "obliquo: 200 non supera 1,5 × 134");
        vero(GestoChiusura.chiude(P, AUTO, 133, -200, -900), "quasi verticale: 200 supera 1,5 × 133");
        vero(!GestoChiusura.chiude(P, OFF, 0, -300, -2000), "modo spento: niente nel pannello");
        vero(!GestoChiusura.chiude(BB, OFF, 0, -300, -2000), "modo spento: niente sul bordo");
        vero(!GestoChiusura.chiude(P, BASSO, 0, 300, 2000), "modo dal basso: verso il basso non chiude");
        vero(!GestoChiusura.chiude(P, ALTO, 0, -300, -2000), "modo dall'alto: verso l'alto non chiude");
        vero(GestoChiusura.chiude(BB, AUTO, 400, -120, -600), "bordo: lo spostamento orizzontale non conta (come oggi)");
        vero(!GestoChiusura.chiude(BB, AUTO, 0, 120, 600), "bordo basso: verso il basso non chiude");
        vero(!GestoChiusura.chiude(BA, BASSO, 0, 120, 600), "bordo alto con modo dal basso: la striscia non c'è");
    }

    /** Le regole della 2.0.0 scritte come formula, da confrontare su una griglia di gesti. */
    static boolean regola200(int dove, int modo, float dx, float dy, float vy) {
        if (modo == OFF) return false;
        float ady = Math.abs(dy), avy = Math.abs(vy);
        if (dove == P) {
            boolean verso = modo == AUTO || (modo == BASSO && dy < 0) || (modo == ALTO && dy >= 0);
            return ady > 60 && avy > 100 && ady > Math.abs(dx) * 1.5f && verso;
        }
        boolean striscia = dove == BA ? (modo == ALTO || modo == AUTO) : (modo == BASSO || modo == AUTO);
        return striscia && avy > 100 && (dove == BA ? dy > 60 : dy < -60);
    }

    static void stessoEsitoDellaVersione200() {
        float[] ds = {-400, -150, -61, -60, -59, -30, 0, 30, 59, 60, 61, 150, 400};
        float[] xs = {-300, -100, -40, 0, 40, 100, 300};
        float[] vs = {-3000, -101, -100, -50, 0, 50, 100, 101, 3000};
        int diversi = 0, n = 0;
        for (int dove : new int[]{P, BA, BB})
            for (int modo : new int[]{OFF, BASSO, ALTO, AUTO})
                for (float dy : ds)
                    for (float dx : xs)
                        for (float vy : vs) {
                            n++;
                            if (GestoChiusura.chiude(dove, modo, dx, dy, vy) != regola200(dove, modo, dx, dy, vy)) diversi++;
                        }
        vero(diversi == 0, "stesso esito della 2.0.0 su " + n + " gesti (diversi: " + diversi + ")");
    }

    static void strisce() {
        vero(GestoChiusura.strisce(OFF) == 0, "strisce: spento = nessuna");
        vero(GestoChiusura.strisce(BASSO) == GestoChiusura.STRISCIA_BASSO, "strisce: dal basso = bordo basso");
        vero(GestoChiusura.strisce(ALTO) == GestoChiusura.STRISCIA_ALTO, "strisce: dall'alto = bordo alto");
        vero(GestoChiusura.strisce(AUTO) == (GestoChiusura.STRISCIA_BASSO | GestoChiusura.STRISCIA_ALTO), "strisce: automatico = tutte e due");
        vero(GestoChiusura.STRISCIA_BASSO == 1 && GestoChiusura.STRISCIA_ALTO == 2, "strisce: valori come ClimaGuard.edges (1 basso, 2 alto, 3 entrambi)");
    }

    static void tentativiDaScrivere() {
        vero(!GestoChiusura.daScrivere(0, 29), "tocco di 29 px: non si scrive");
        vero(GestoChiusura.daScrivere(0, -30), "tentativo verticale di 30 px: si scrive");
        vero(!GestoChiusura.daScrivere(200, 40), "gesto orizzontale: non si scrive");
    }

    static void descrizioni() {
        vero(GestoChiusura.descrizione(P, -142.4f, -1830.6f).equals("swipe verso l'alto nel pannello (142 px, velocità 1831)"),
                "descrizione nel pannello come nei log di oggi: " + GestoChiusura.descrizione(P, -142.4f, -1830.6f));
        vero(GestoChiusura.descrizione(BB, -88, -640).equals("swipe dal bordo basso (88 px, velocità 640)"), "descrizione bordo basso");
        vero(GestoChiusura.descrizione(BA, 95, 700).equals("swipe dal bordo alto (95 px, velocità 700)"), "descrizione bordo alto");
    }
}
