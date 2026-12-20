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

    /** L'opzione è cambiata nelle impostazioni: vale subito. */
    static void refresh(Context c) {
        ClimaGuard g = ClimaGuard.instance();
        if (g != null) aggiorna(g, ClimaGuard.foreground());
        else scrivi(c);
    }

    /** Il servizio si chiude: non deve restare niente a schermo. */
    static void hide(ClimaGuard g, String why) {
        if (area != null) togli(g, why);
        scrivi(g);
        Verifiche.barra(g, false, false);
    }

    static String stateText(Context c) {
        return ZonaBarra.testo(Store.projectionZone(c), area != null, aperture, davanti);
    }

    /** Confronta quello che serve con quello che c'è e mette o toglie la finestra. */
    private static void aggiorna(ClimaGuard g, String pkg) {
        davanti = pkg == null ? "" : pkg;
        boolean serve = ZonaBarra.serve(Store.projectionZone(g), davanti, ClimaActivity.resumed);
        switch (zona.passo(serve, area != null, davanti)) {
            case ZonaBarra.METTI:
                metti(g);
                break;
            case ZonaBarra.TOGLI:
                togli(g, "non serve più");
                break;
            default:
                break;
        }
        scrivi(g);
        Verifiche.barra(g, serve, area != null);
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
