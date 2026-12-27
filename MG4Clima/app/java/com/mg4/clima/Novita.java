// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 2.0.2: finestra delle novità al centro (regola comune delle app MG4, modello: ui/Confirm.notice() del launcher).
 * Schermata scurita dietro (nero 40% di giorno, 70% di notte) con i tocchi bloccati; riquadro largo 1000 col fondo
 * «panel», angoli 28, margini 44/36/30; titolo 32 medio, sottotitolo 18, punti tondi da 8 e testo 20 con interlinea
 * 1,1 e 12 tra le voci (scorre se è lungo); un solo tasto OK in basso a destra, alto 60, come il tasto principale del
 * launcher (fondo «text», scritta «panel»). Solo colori della palette.
 */
final class Novita {
    private static FrameLayout aperta;
    private static Runnable dopoOk;

    private Novita() {}

    static boolean showing() {
        FrameLayout a = aperta;
        return a != null && a.getParent() != null && a.isAttachedToWindow();
    }

    /** OK o indietro: chiude e segna la versione come vista. */
    static void ok() {
        Runnable d = dopoOk;
        chiudi();
        if (d != null) d.run();
    }

    /** Chiude senza segnarla vista (schermata chiusa, cambio di tema: si rimostra coi colori giusti). */
    static boolean chiudi() {
        dopoOk = null;
        boolean era = showing();
        FrameLayout a = aperta;
        aperta = null;
        if (a != null && a.getParent() != null) ((ViewGroup) a.getParent()).removeView(a);
        return era;
    }

    static void mostra(FrameLayout root, ClimaView v, String titolo, String sotto, String[] voci, String ok, Runnable dopo) {
        Context c = root.getContext();
        boolean giorno = v.isDayTheme();
        FrameLayout dim = new FrameLayout(c);
        dim.setBackgroundColor(giorno ? 0x66000000 : 0xB3000000);
        dim.setClickable(true);   // i tocchi dietro non passano
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(v.PANEL, dp(c, 28)));
        card.setPadding(dp(c, 44), dp(c, 36), dp(c, 44), dp(c, 30));
        card.setClickable(true);
        TextView t = testo(c, titolo, 32, v.TEXT, true);
        card.addView(t);
        boolean conSotto = sotto != null && !sotto.isEmpty();
        if (conSotto) card.addView(testo(c, sotto, 18, v.SUB, false), margini(-2, -2, 0, dp(c, 8), 0, 0));
        LinearLayout lista = new LinearLayout(c);
        lista.setOrientation(LinearLayout.VERTICAL);
        for (String it : voci) {
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.TOP);
            View punto = new View(c);
            punto.setBackground(round(v.TEXT, dp(c, 4)));
            r.addView(punto, margini(dp(c, 8), dp(c, 8), 0, dp(c, 10), dp(c, 16), 0));
            TextView tv = testo(c, it, 20, v.TEXT, false);
            tv.setLineSpacing(0, 1.1f);
            r.addView(tv, new LinearLayout.LayoutParams(0, -2, 1));
            lista.addView(r, margini(-1, -2, 0, dp(c, 12), 0, 0));
        }
        // l'elenco scorre dentro il riquadro: mai più alto dello spazio che resta tolti titolo, tasto e margini
        int schermo = c.getResources().getDisplayMetrics().heightPixels;
        int fisso = dp(c, 30 + 30 + 36 + 30 + 46 + 12 + 26 + 60) + (conSotto ? dp(c, 34) : 0);
        final int massimo = Math.max(dp(c, 120), schermo - fisso);
        ScrollView sv = new ScrollView(c) {
            @Override
            protected void onMeasure(int w, int h) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(massimo, View.MeasureSpec.AT_MOST));
            }
        };
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(lista);
        card.addView(sv, margini(-1, -2, 0, dp(c, 12), 0, 0));
        LinearLayout tasti = new LinearLayout(c);
        tasti.setGravity(Gravity.END);
        TextView b = testo(c, ok, 20, v.PANEL, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 28), 0, dp(c, 28), 0);
        b.setMinWidth(dp(c, 120));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf((v.PANEL & 0xFFFFFF) | 0x33000000),
                round(v.TEXT, dp(c, 16)), round(0xFF000000, dp(c, 16))));
        b.setClickable(true);
        b.setOnClickListener(x -> ok());
        tasti.addView(b, new LinearLayout.LayoutParams(-2, dp(c, 60)));
        card.addView(tasti, margini(-1, -2, 0, dp(c, 26), 0, 0));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(c, 1000), -2, Gravity.CENTER);
        lp.topMargin = dp(c, 30);
        lp.bottomMargin = dp(c, 30);
        dim.addView(card, lp);
        chiudi();
        aperta = dim;
        dopoOk = dopo;
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));
    }

    private static TextView testo(Context c, String s, float size, int color, boolean medio) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(medio ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private static LinearLayout.LayoutParams margini(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private static GradientDrawable round(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }
}
