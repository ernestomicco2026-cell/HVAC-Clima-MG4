// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * 2.0.0: area invisibile al centro della barra in alto che apre MG4 Clima durante Android Auto e CarPlay (opzione
 * {@link Store#projectionZone}). Cosa serve lo decide {@link ZonaBarra}; qui si mette o si toglie la finestra
 * confrontando quello che serve con quello che c'è. Tutto sul thread principale.
 * <p>
 * Misure e tipo dai log di MG4 Clima su SWI68, SWI69, SWI132 e SWI133: barra alta 80 px, centro largo 360 px, finestra
 * di tipo 2017 (TYPE_STATUS_BAR_SUB_PANEL), sempre accettata. Se il sistema la rifiuta lo si scrive nel log con il
 * motivo e si riprova alla comparsa successiva di Android Auto o CarPlay.
 * <p>
 * 2.0.4 (issue #22): con la barra SAIC nascosta (proiezione a tutto schermo) la finestra si toglie, così ogni tocco
 * arriva ad Android Auto o CarPlay; torna quando la barra si rivede. Se la barra si vede lo dicono l'elenco delle
 * finestre del servizio di accessibilità (letto a ogni cambio di finestre) e, solo dove l'elenco non basta, il segnale
 * SYSTEM_UI_FLAG_FULLSCREEN letto da una vista di controllo di 1×1 px che non tocca niente. Le regole sono in
 * {@link ZonaBarra}.
 */
final class ProjectionZone {
    static final int ALTEZZA_PX = 80, LARGHEZZA_PX = 360;
    static final int TIPO = 2017;   // WindowManager.LayoutParams.TYPE_STATUS_BAR_SUB_PANEL (nascosto nell'SDK)

    private ProjectionZone() {
    }

    static boolean isProjection(String pkg) {
        return ZonaBarra.proiezione(pkg);
    }

    private static final ZonaBarra zona = new ZonaBarra();
    private static View area;
    private static int aperture;
    private static String davanti = "";

    static void attach(ClimaGuard g) {
        zona.azzera();
        aggiorna(g, ClimaGuard.foreground());
    }

    static void onForeground(ClimaGuard g, String pkg) {
        aggiorna(g, pkg);
    }

    /** 2.0.4: le finestre a schermo sono cambiate (evento del servizio di accessibilità). */
    static void onWindowsChanged(ClimaGuard g) {
        aggiorna(g, ClimaGuard.foreground());
    }

    /** L'opzione è cambiata nelle impostazioni: vale subito. */
    static void refresh(Context c) {
        ClimaGuard g = ClimaGuard.instance();
        if (g != null) aggiorna(g, ClimaGuard.foreground());
        else scrivi(c);
    }

    /** Il servizio si chiude: non deve restare niente a schermo. */
    static void hide(ClimaGuard g, String why) {
        if (area != null) togli(g, why);
        togliSonda(g);
        scrivi(g);
        Verifiche.barra(g, false, false);
    }

    static String stateText(Context c) {
        return ZonaBarra.testo(Store.projectionZone(c), area != null, aperture, davanti) + " · barra "
                + barraNome(zona.barra()) + " (" + zona.metodo() + ")";
    }

    /** 2.0.4: verifica.zonaBarra. */
    static String verifica(Context c) {
        boolean o = Store.projectionZone(c);
        int e = zona.esito(o);
        return (e == 1 ? Verifiche.OK + " " : e == 0 ? Verifiche.KO + " " : Verifiche.NA + " (") + zona.verifica(o)
                + (e == -1 ? ")" : "");
    }

    static String barraNome(int b) {
        return b == ZonaBarra.BARRA_VISIBILE ? "visibile" : b == ZonaBarra.BARRA_NASCOSTA ? "nascosta" : "non si sa";
    }

    /** Confronta quello che serve con quello che c'è e mette o toglie la finestra. */
    private static void aggiorna(ClimaGuard g, String pkg) {
        davanti = pkg == null ? "" : pkg;
        boolean opzione = Store.projectionZone(g), aperta = ClimaActivity.resumed;
        boolean inGioco = ZonaBarra.serve(opzione, davanti, aperta);
        // la barra si impara anche fuori dalla proiezione (schermata home): così con Android Auto già a tutto schermo
        // all'arrivo si sa lo stesso che manca
        if (opzione) leggiFinestre(g);
        if (inGioco) mettiSonda(g);
        else togliSonda(g);
        int barra = zona.barra();
        boolean serve = ZonaBarra.serve(opzione, davanti, aperta, barra);
        int azione = zona.passo(serve, area != null, davanti);
        switch (azione) {
            case ZonaBarra.METTI:
                metti(g);
                break;
            case ZonaBarra.TOGLI:
                togli(g, "non serve più");
                break;
            default:
                break;
        }
        String r = zona.dopoPasso(barra, azione, davanti, opzione, aperta);
        if (r != null) Store.event(g, "clima.proiezione: " + r);
        scrivi(g);
        Verifiche.barra(g, serve, area != null);
    }

    /** 2.0.4: elenco delle finestre visibili → {@link ZonaBarra#finestre}. Elenco non disponibile = niente. */
    private static void leggiFinestre(ClimaGuard g) {
        java.util.List<android.view.accessibility.AccessibilityWindowInfo> ws;
        try {
            ws = g.getWindows();
        } catch (Throwable t) {
            return;
        }
        if (ws == null) return;
        java.util.ArrayList<ZonaBarra.Finestra> l = new java.util.ArrayList<>(ws.size());
        android.graphics.Rect b = new android.graphics.Rect();
        for (android.view.accessibility.AccessibilityWindowInfo w : ws) {
            if (w == null) continue;
            w.getBoundsInScreen(b);
            boolean sistema = w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM;
            boolean nostra = false;
            if (sistema && b.top <= 0) nostra = nostra(g, w);   // solo quelle in alto: poche
            l.add(new ZonaBarra.Finestra(sistema, nostra, b.left, b.top, b.right, b.bottom));
        }
        zona.finestre(l, larghezza(g));
    }

    private static boolean nostra(ClimaGuard g, android.view.accessibility.AccessibilityWindowInfo w) {
        try {
            android.view.accessibility.AccessibilityNodeInfo n = w.getRoot();
            if (n == null) return false;
            CharSequence p = n.getPackageName();
            n.recycle();
            return p != null && g.getPackageName().contentEquals(p);
        } catch (Throwable t) {
            return false;
        }
    }

    private static int largo;

    private static int larghezza(Context c) {
        if (largo > 0) return largo;
        try {
            android.graphics.Point p = new android.graphics.Point();
            ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealSize(p);
            largo = Math.max(p.x, p.y);
        } catch (Throwable t) {
            return 1920;
        }
        return largo;
    }

    // ---- 2.0.4: vista di controllo del segnale SYSTEM_UI_FLAG_FULLSCREEN (1×1 px, non toccabile) ------------------

    private static View sonda;
    private static boolean sondaRifiutata;

    private static void mettiSonda(final ClimaGuard g) {
        if (sonda != null || sondaRifiutata) return;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(1, 1, TIPO,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.windowAnimations = 0;
        lp.setTitle("MG4 Clima controllo barra");
        View v = new View(g);
        v.setOnSystemUiVisibilityChangeListener(vis -> {
            if (sonda == null) return;
            zona.segnale((vis & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0);
            aggiorna(g, ClimaGuard.foreground());
        });
        try {
            ((WindowManager) g.getSystemService(Context.WINDOW_SERVICE)).addView(v, lp);
            sonda = v;
        } catch (Throwable t) {
            sondaRifiutata = true;   // una volta per accensione: si va avanti con le sole finestre
            Store.event(g, "clima.proiezione: vista di controllo della barra rifiutata (" + t.getClass().getSimpleName()
                    + "): si usano solo le finestre");
        }
    }

    private static void togliSonda(Context c) {
        View v = sonda;
        if (v == null) return;
        sonda = null;
        try {
            ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).removeView(v);
        } catch (Throwable ignored) {
        }
    }

    private static void metti(final ClimaGuard g) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(LARGHEZZA_PX, ALTEZZA_PX, TIPO,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.windowAnimations = 0;
        lp.setTitle("MG4 Clima barra");
        View v = new View(g);
        v.setOnClickListener(x -> {
            if (zona.tocco()) {   // 2.0.4: con la barra nascosta la zona non deve esserci: il tocco non apre niente
                Store.event(g, "clima.proiezione: tocco arrivato alla zona con la barra nascosta: non apre MG4 Clima, zona tolta");
                aggiorna(g, ClimaGuard.foreground());
                return;
            }
            aperture++;
            g.openFromBar("barra in alto");
        });
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View x) {
                ClimaGuard.onZoneShown();
            }

            @Override
            public void onViewDetachedFromWindow(View x) {
            }
        });
        try {
            ((WindowManager) g.getSystemService(Context.WINDOW_SERVICE)).addView(v, lp);
            area = v;
        } catch (Throwable t) {
            zona.rifiutata(davanti);
            Store.event(g, "clima.proiezione: area rifiutata dal sistema (" + t.getClass().getSimpleName()
                    + (t.getMessage() == null ? "" : ": " + t.getMessage()) + "), si riprova alla prossima comparsa di "
                    + "Android Auto o CarPlay");
        }
    }

    private static void togli(ClimaGuard g, String why) {
        View v = area;
        area = null;
        try {
            ((WindowManager) g.getSystemService(Context.WINDOW_SERVICE)).removeView(v);
        } catch (Throwable t) {
            Store.event(g, "clima.proiezione: area non tolta (" + t.getClass().getSimpleName() + ")"
                    + (why.isEmpty() ? "" : ", " + why));
        }
    }

    /** Riga clima.proiezione solo per i cambi veri (opzione, area attiva). */
    private static void scrivi(Context c) {
        String r = zona.riga(Store.projectionZone(c), area != null, aperture, davanti);
        if (r != null) Store.event(c, "clima.proiezione: " + r);
    }
}
