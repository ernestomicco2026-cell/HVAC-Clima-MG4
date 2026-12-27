// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Schermata clima in stile Tesla (grafica approvata): cruscotto MG4 2022 stilizzato al centro, comandi sul lato
 * guida (accensione, temperatura, ventola), tasti in basso. Disegnata su una tela 1920×720 e scalata allo schermo.
 * Con la guida a destra tutto si specchia; i testi restano leggibili.
 */
public final class ClimaView extends View {
    public interface Listener {
        void onTap(String id);
    }

    private static final float DW = 1920, DH = 720, W = 1880;

    private HvacClient.State st = new HvacClient.State();
    /** rhd = disegno con la guida a destra (cruscotto specchiato); ctrlRight = comandi a destra (1.4.9, issue #18). */
    private boolean rhd, ctrlRight, day;
    private Listener listener;

    // colori: PALETTE MG4 (1.4.3), uguale al launcher; nessun accento, attivo = colore del testo
    int BG, PANEL, CHIP, TRACK, TEXT, SUB;
    private int ONTEXT, HEATBG, FLOW, FLOW2;
    int HEAT;
    /** Pulsante attivo: ACCENTBG = sfondo (colore del testo), ACCENT = icona e scritta in contrasto. FREDDO solo per A/C. */
    int ACCENT, ACCENTBG, FREDDO;
    private int GLASS1, GLASS2, TOP1, TOP2, FACE1, FACE2, PILLAR, LINE, DARK, BEZEL, COLUMN, CONSOLE, CONSOLE_LINE;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private final List<Object[]> hits = new ArrayList<>();   // {id, RectF} in coordinate del pannello
    private final Matrix toDesign = new Matrix();
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);

    public ClimaView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        theme();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    // ---- aria animata (1.1.0): circa 25 ridisegni al secondo solo con clima acceso, una direzione attiva e lo
    // schermo visibile (con la vista nascosta Android non chiama onDraw e il ciclo si ferma da solo)
    private boolean animated = true;
    private float phase, warmth = -1;
    private long animStart;

    public void setAnimated(boolean on) {
        animated = on;
        invalidate();
    }

    private static int mix(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | Math.round(ar + (br - ar) * t) << 16 | Math.round(ag + (bg - ag) * t) << 8 | Math.round(ab + (bb - ab) * t);
    }

    // ---- cruscotto a immagini (1.2.0): "Disegnato" (vettoriale) o "Realistico" (foto), a strati: fondo, aria, volante
    private int style = Store.STYLE_DRAWN;
    private boolean defrostTiles;
    private Bitmap imgBase, imgWheel, imgWheelHot;
    private int loadedStyle = -1;
    private String loadedPre = "";
    private boolean imgFailed;
    private int flowColor;   // colore attuale dell'aria (passa gradualmente a quello nuovo)
    private final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    /** Posizione del cruscotto (1420×520) nella tela 1920×720 (coordinate del pannello). */
    private static final float IX = 450, IY = 2, IW = 1420, IH = 520;

    public void setDashStyle(int s) {
        style = s;
        theme();
        invalidate();
    }

    /** 1.4.0: scritte sotto le icone (spente = solo icone più grandi, come nella home del launcher). */
    private boolean labels = true;

    /** 2.0.2 (regola di tutte le app MG4, 20/12): frecce della temperatura sempre colorate. Colori dell'ultimo disegno (verifica.frecce), 0 = non ancora disegnate. */
    volatile int frecciaSu, frecciaGiu;

    public void setShowLabels(boolean on) {
        labels = on;
        invalidate();
    }

    public void setDefrostTiles(boolean on) {
        defrostTiles = on;
        invalidate();
    }

    private Bitmap asset(String name) {
        try (java.io.InputStream in = getContext().getAssets().open("cruscotto/" + name + ".webp")) {
            return BitmapFactory.decodeStream(in);
        } catch (Throwable e) {
            return null;
        }
    }

    /** 2.0.2 (issue #21): nome delle immagini da usare; anche il realistico ha giorno e notte. */
    static String variante(int style, boolean day) {
        if (style == Store.STYLE_PHOTO) return day ? "realistico_chiaro" : "realistico";
        return day ? "disegnato_chiaro" : "disegnato";
    }

    /** 2.0.2 (verifica.tema): immagini caricate davvero, "" prima del primo disegno, "-" se non si sono caricate. */
    String varianteMostrata() {
        if (loadedPre.isEmpty()) return "";
        return imgFailed ? "-" : loadedPre;
    }

    boolean realistico() {
        return style == Store.STYLE_PHOTO;
    }

    /** Carica gli strati dello stile scelto (solo quello: l'altro si libera). */
    private boolean ensureImages() {
        String pre = variante(style, day);
        if (loadedStyle == style && loadedPre.equals(pre) && imgBase != null) return true;
        if (imgFailed && loadedStyle == style && loadedPre.equals(pre)) return false;
        Bitmap b = asset(pre + "_base"), w = asset(pre + "_volante"), h = asset(pre + "_volante_caldo");
        loadedStyle = style;
        loadedPre = pre;
        if (b == null || w == null || h == null) {
            imgFailed = true;
            Store.event(getContext(), "cruscotto " + pre + ": immagini non caricate, uso il disegno classico");
            return false;
        }
        imgFailed = false;
        imgBase = b;
        imgWheel = w;
        imgWheelHot = h;
        return true;
    }

    /** Geometria di ogni stile, in pixel dell'immagine 1420×520. */
    private static final class Geo {
        float[][] face;     // {x0, x1, y, verso}
        float[][] feet;     // {x, y}
        float glassY0, glassY1, glassMid, glassSpread, glassSkip0, glassSkip1;
        float barX, barY, barW, clockX, clockY, clockSize;
        float tempX, tempY, tempSize, outX, outY, outSize;
        float dotX, dotY, dotR, l1X, l1Y, l1W, l2Y, l2W;
    }

    private static final Geo DRAWN = new Geo(), PHOTO = new Geo();

    static {
        Geo g = DRAWN;
        g.face = new float[][]{{20, 180, 312, -1}, {520, 900, 312, 0}, {1240, 1400, 312, 1}};
        g.feet = new float[][]{{300, 400}, {1180, 392}};
        g.glassY0 = 146; g.glassY1 = 18; g.glassMid = 700; g.glassSpread = 560; g.glassSkip0 = 500; g.glassSkip1 = 920;
        g.barX = 252; g.barY = 146; g.barW = 56; g.clockX = 330; g.clockY = 180; g.clockSize = 30;
        g.tempX = 548; g.tempY = 112; g.tempSize = 44; g.outX = 550; g.outY = 150; g.outSize = 18;
        g.dotX = 760; g.dotY = 96; g.dotR = 20; g.l1X = 794; g.l1Y = 86; g.l1W = 84; g.l2Y = 102; g.l2W = 56;
        g = PHOTO;
        g.face = new float[][]{{20, 120, 250, -1}, {565, 830, 262, 0}, {1205, 1370, 262, 1}};
        g.feet = new float[][]{{270, 330}, {1120, 300}};
        g.glassY0 = 96; g.glassY1 = 8; g.glassMid = 700; g.glassSpread = 600; g.glassSkip0 = 540; g.glassSkip1 = 860;
        g.barX = 290; g.barY = 132; g.barW = 50; g.clockX = 352; g.clockY = 196; g.clockSize = 26;
        g.tempX = 592; g.tempY = 132; g.tempSize = 40; g.outX = 594; g.outY = 164; g.outSize = 16;
        g.dotX = 735; g.dotY = 118; g.dotR = 17; g.l1X = 760; g.l1Y = 110; g.l1W = 48; g.l2Y = 124; g.l2W = 34;
    }

    /** Aria: riscalda (impostata oltre 3° sopra l'esterna), raffresca (oltre 3° sotto) o mantiene. */
    static final int MODE_KEEP = 0, MODE_HEAT = 1, MODE_COOL = 2;
    static final int C_HEAT = 0xFFFF7A3D, C_COOL = 0xFF4FB3FF, C_KEEP = 0xFFECECEC;   // 1.4.3: caldo e freddo della palette

    /** Temperatura impostata → intensità del colore: -1 blu pieno (16 °), 0 neutro (21 °), +1 arancio pieno (26 °). Graduale. */
    static float heatFactor(HvacClient.State s) {
        if (s.temp < 0) return 0f;
        float f = (s.temp - 21f) / 5f;
        return f < -1f ? -1f : f > 1f ? 1f : f;
    }

    /** Colore della temperatura e dell'aria: scorre gradualmente da blu a neutro ad arancio. */
    static int tempColor(HvacClient.State s) {
        float f = heatFactor(s);
        return f < 0 ? mix(C_KEEP, C_COOL, -f) : mix(C_KEEP, C_HEAT, f);
    }

    /** Parola (riscalda / mantiene / raffresca), coerente col colore. */
    static int thermalMode(HvacClient.State s) {
        float f = heatFactor(s);
        return f > .25f ? MODE_HEAT : f < -.25f ? MODE_COOL : MODE_KEEP;
    }

    private static int modeColor(int m) {
        return m == MODE_HEAT ? C_HEAT : m == MODE_COOL ? C_COOL : C_KEEP;
    }

    /** 1.4.10: 1 = aria normale, meno di 1 = flusso tenue (direzione decisa dall'auto in AUTO). */
    private float flowAlpha = 1f;

    /** Opacità dei flussi (0..255 → maschera ARGB) con il flusso tenue applicato. */
    private int fa(int a) {
        return Math.round(a * flowAlpha) << 24;
    }

    /** Un soffio: traccia tenue fissa + tratti che scorrono. */
    private void stream(Canvas c, Path pa, float w, int color, float[] dash, float offset) {
        stroke(color, w);
        p.setAlpha(Math.round(56 * flowAlpha));
        c.drawPath(pa, p);
        stroke(color, w);
        p.setAlpha(Math.round((animated ? 242 : 200) * flowAlpha));
        p.setPathEffect(new DashPathEffect(dash, animated ? offset : 0));
        c.drawPath(pa, p);
        p.setPathEffect(null);
    }

    /** Cruscotto a immagini: tutto in pixel dell'immagine, specchiato con la guida a destra. */
    private void drawImageDash(Canvas c, boolean on, boolean[] dir, int fan, int col, boolean frontDef, boolean wheelHot) {
        Geo g = style == Store.STYLE_PHOTO ? PHOTO : DRAWN;
        c.save();
        // 1.4.9: il cruscotto sta dalla parte opposta ai comandi; lo specchio dipende solo dalla guida
        c.translate(ctrlRight ? W - IX - IW : IX, IY);
        if (rhd) {
            c.translate(IW, 0);
            c.scale(-1, 1);
        }
        r.set(0, 0, IW, IH);
        path.reset();
        path.addRoundRect(r, 26, 26, Path.Direction.CW);
        c.clipPath(path);
        r.set(0, 0, IW, IH);
        c.drawBitmap(imgBase, null, r, bp);
        float sp = 70 + fan * 22;
        // parabrezza: aria che sale dal cruscotto (dietro agli schermi) e righe calde se lo sbrinamento è acceso
        if (on && dir[0]) for (int k = 0; k < 10; k++) {
            float t = (k - 4.5f) / 4.5f, x0 = g.glassMid + t * g.glassSpread;
            if (x0 > g.glassSkip0 && x0 < g.glassSkip1) continue;
            float x2 = x0 + t * 70;
            path.reset();
            path.moveTo(x0, g.glassY0);
            path.cubicTo(x0, g.glassY0 - (g.glassY0 - g.glassY1) * .28f, x2 - t * 30, g.glassY1 + (g.glassY0 - g.glassY1) * .3f, x2, g.glassY1);
            stream(c, path, 5.5f, col, new float[]{26, 26}, -(phase * sp * .8f) + k * 17);
        }
        if (frontDef) for (int k = 0; k < 9; k++) {
            float x = 160 + k * 135;
            if (x > g.glassSkip0 - 20 && x < g.glassSkip1 + 20) continue;
            path.reset();
            path.moveTo(x, g.glassY0 - 6);
            path.rQuadTo(8, -10, 0, -20); path.rQuadTo(-8, -10, 0, -20); path.rQuadTo(8, -10, 0, -20);
            stroke(HEAT, 3);
            p.setAlpha(217);
            c.drawPath(path, p);
        }
        // schermi: solo le nostre indicazioni
        rr(c, g.barX, g.barY, g.barW, 7, 3.5f, 0xFF34C77B, 0, 0);
        String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        int scr = TEXT;
        flatText(c, time, g.clockX, g.clockY, g.clockSize, scr, Paint.Align.CENTER);
        flatText(c, tempText(), g.tempX, g.tempY, g.tempSize, scr, Paint.Align.LEFT);
        // 1.5.1: la temperatura esterna è già nella colonna, sullo schermo del cruscotto non si ripete
        // 2.0.2: il realistico di giorno ha gli schermi chiari, pallino e righe in grigio chiaro
        boolean schermiChiari = day && style == Store.STYLE_PHOTO;
        fill(schermiChiari ? 0xFFD5DAE0 : 0xFF262A30);
        c.drawCircle(g.dotX, g.dotY, g.dotR, p);
        rr(c, g.l1X, g.l1Y, g.l1W, 7, 3.5f, schermiChiari ? 0xFFC9CED4 : 0xFF3A3F47, 0, 0);
        rr(c, g.l1X, g.l2Y, g.l2W, 6, 3, schermiChiari ? 0xFFDDE1E6 : 0xFF262A30, 0, 0);
        // viso: dalle bocchette vere, dietro al volante
        if (on && dir[1]) {
            int n = 3 + Math.round(fan / 3f);
            for (float[] v : g.face) for (int k = 0; k < n; k++) {
                float t = (k - (n - 1) / 2f) / Math.max(1, (n - 1) / 2f);
                float x = (v[0] + v[1]) / 2 + t * (v[1] - v[0]) / 2 * .85f, y = v[2], len = 90 + fan * 9;
                float x2 = x + t * 70 + v[3] * 90, y2 = y + len;
                path.reset();
                path.moveTo(x, y);
                path.cubicTo(x, y + len * .35f, x2 - t * 25, y2 - len * .45f, x2, y2);
                stream(c, path, 5f + (1 - Math.abs(t)) * 3.5f, col, new float[]{34, 30}, -(phase * sp) + k * 23 + v[0] * .37f);
            }
        }
        if (on && dir[2]) for (float[] f : g.feet) for (int k = 0; k < 5; k++) {
            float off = (k - 2) * 28, y0 = f[1];
            path.reset();
            path.moveTo(f[0] + off, y0);
            path.cubicTo(f[0] + off, y0 + 40, f[0] + off * 1.4f, y0 + (IH - y0) * .6f, f[0] + off * 1.9f, IH);
            stream(c, path, 6f, col, new float[]{4, 12}, -(phase * sp * .45f) + k * 5);
        }
        // volante (normale o riscaldato) sopra l'aria
        r.set(0, 0, IW, IH);
        c.drawBitmap(wheelHot ? imgWheelHot : imgWheel, null, r, bp);
        c.restore();
    }

    /** Testo dentro il cruscotto specchiato: resta leggibile (con la guida a destra l'allineamento si inverte). */
    private void flatText(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        if (rhd) {
            c.save();
            c.scale(-1, 1, x, 0);
            if (a == Paint.Align.LEFT) a = Paint.Align.RIGHT;
            else if (a == Paint.Align.RIGHT) a = Paint.Align.LEFT;
        }
        text(c, s, x, y, size, color, a, regular);
        if (rhd) c.restore();
    }

    public void setRightHand(boolean on) {
        rhd = on;
        invalidate();
    }

    /** 1.4.9 (issue #18): comandi (colonna, ✕/⚙, ordine dei tasti) a destra o a sinistra, il disegno non cambia. */
    public void setControlsRight(boolean on) {
        ctrlRight = on;
        invalidate();
    }

    boolean controlsRight() {
        return ctrlRight;
    }

    /** 1.4.9 (Verifiche): centro del pulsante di accensione nel disegno, NaN se la schermata non è ancora disegnata. */
    float powerCenterX() {
        try {
            RectF b = hitRect("accensione");
            return b == null ? Float.NaN : b.centerX();
        } catch (RuntimeException e) {   // lista dei pulsanti rifatta mentre la si legge
            return Float.NaN;
        }
    }

    static float designWidth() {
        return W;
    }

    public void setState(HvacClient.State s) {
        st = s;
        invalidate();
    }

    /**
     * 1.4.3: PALETTE MG4 (fonte unica Theme.java del launcher SWI68). Tema giorno/notte deciso da {@link Tema} come nel
     * launcher, non più solo da uiMode. Nessun colore d'accento: un pulsante attivo ha lo sfondo del colore del testo e
     * icona/scritta in contrasto (ONACCENT). Il blu (FREDDO) resta solo per A/C e per l'aria fredda; il caldo è FF7A3D
     * in entrambi i temi.
     */
    public void theme() {
        glows.clear();   // 1.4.8: il colore del bagliore cambia tra giorno e notte
        // 2.0.2 (issue #21): anche il realistico segue il tema (foto schiarita di giorno)
        day = Tema.isDay(getContext());
        if (day) {
            BG = 0xFFE6E8EB; PANEL = 0xFFFFFFFF; CHIP = 0xFFF1F3F5; TRACK = 0xFFE1E4E8; TEXT = 0xFF111318; SUB = 0xFF555C66;
            HEAT = 0xFFFF7A3D; HEATBG = 0xFFFFF1EA; FREDDO = 0xFF0B6BCB; FLOW = 0xFF7D8793; FLOW2 = 0xFFB9C0C8;
            GLASS1 = 0xFFE9EEF4; GLASS2 = 0xFFD5DCE5; TOP1 = 0xFFD9DDE2; TOP2 = 0xFFC9CED4; FACE1 = 0xFFCDD2D8; FACE2 = 0xFFBFC5CC;
            PILLAR = 0xFFB8BEC6; LINE = 0xFFB0B6BE; DARK = 0xFF2A2E35; BEZEL = 0xFF8C939C;
            COLUMN = 0xFF8C939C; CONSOLE = 0xFFB4BAC1; CONSOLE_LINE = 0xFF9AA1A9;
        } else {
            BG = 0xFF0A0B0D; PANEL = 0xFF15171B; CHIP = 0xFF1E2126; TRACK = 0xFF262A30; TEXT = 0xFFF2F3F5; SUB = 0xFF9BA1A9;
            HEAT = 0xFFFF7A3D; HEATBG = 0xFF2E241F; FREDDO = 0xFF4FB3FF; FLOW = 0xFFE0E0E0; FLOW2 = 0xFF999999;
            // abitacolo: grigi neutri tra bg 0A0B0D e road 2A2E35, stessi rapporti di chiaro/scuro della 1.4.2
            GLASS1 = 0xFF111316; GLASS2 = 0xFF1A1D21; TOP1 = 0xFF23262C; TOP2 = 0xFF191B20; FACE1 = 0xFF17191D; FACE2 = 0xFF111316;
            PILLAR = 0xFF202328; LINE = 0xFF24282E; DARK = 0xFF0A0B0D; BEZEL = 0xFF2A2E35;
            COLUMN = 0xFF16181C; CONSOLE = 0xFF101215; CONSOLE_LINE = 0xFF22252B;
        }
        // come Theme.java del launcher: accent = text, sopra 111318 se il testo è chiaro, FFFFFF se è scuro
        ACCENTBG = TEXT;
        ACCENT = luminance(TEXT) > 0.6 ? 0xFF111318 : 0xFFFFFFFF;
        ONTEXT = ACCENT;
        invalidate();
    }

    private static double luminance(int c) {
        return (0.299 * ((c >> 16) & 0xFF) + 0.587 * ((c >> 8) & 0xFF) + 0.114 * (c & 0xFF)) / 255.0;
    }

    boolean isDayTheme() {
        return day;
    }

    @Override
    protected void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        Tema.onConfigurationChanged(getContext());
        theme();
    }

    // ======================================================================================== disegno

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth() / DW, getHeight() / DH);
        float ox = (getWidth() - DW * s) / 2, oy = (getHeight() - DH * s) / 2;
        c.drawColor(BG);
        c.save();
        c.translate(ox, oy);
        c.scale(s, s);
        c.translate(20, 20);
        toDesign.reset();
        toDesign.postTranslate(-ox, -oy);
        toDesign.postScale(1 / s, 1 / s);
        toDesign.postTranslate(-20, -20);
        hits.clear();
        fill(PANEL);
        r.set(0, 0, W, 680);
        c.drawRoundRect(r, 28, 28, p);

        boolean usable = st.usable(), on = st.on();
        boolean[] dir = st.directions();
        // 1.4.10 (issue #20): direzione 7 = decisa dall'auto in AUTO (SWI68/69/132/133): l'auto non dice quale,
        // quindi un flusso tenue verso il viso (con la scritta "Direzione dell'aria automatica" sotto la colonna)
        boolean autoAir = on && st.blowerMode == 7;
        boolean[] flow = autoAir ? new boolean[]{false, true, false} : dir;
        flowAlpha = autoAir ? .45f : 1f;
        int fan = st.fan == HvacClient.FAN_AUTO ? Math.max(1, st.fanMax / 2) : Math.max(0, st.fan);
        boolean warm = st.temp >= 25;
        float target = warm ? 1f : 0f;
        if (warmth < 0 || !animated) warmth = target;
        else if (Math.abs(warmth - target) > .02f) warmth += (target - warmth) * .12f;
        else warmth = target;
        int fl = mix(FLOW, 0xFFFFB27A, warmth), fl2 = mix(FLOW2, HEAT, warmth);
        // 1.2.0: colore dall'impostata rispetto all'esterna, con passaggio graduale
        int want = tempColor(st);
        boolean colorMoving = flowColor != want;
        if (flowColor == 0 || !animated) flowColor = want;
        else if (colorMoving) {
            int nc = mix(flowColor, want, .15f);
            flowColor = nc == flowColor ? want : nc;
        }
        long nowMs = android.os.SystemClock.uptimeMillis();
        if (animStart == 0) animStart = nowMs;
        phase = (nowMs - animStart) / 1000f;
        float cx = ctrlRight ? 750 : 1130;   // 1.4.9: centro del cruscotto, dalla parte opposta ai comandi

        // ---- cruscotto: a immagini (1.2.0); se le immagini non si caricano, il disegno classico di prima
        if (ensureImages()) {
            drawImageDash(c, on, flow, fan, flowColor, st.frontDefrost == 1, st.wheel == 3);
        } else {
            c.save();
            if (rhd) {
                c.translate(2 * cx, 0);
                c.scale(-1, 1);
            }
            drawDash(c, cx, on, flow, fan, fl, fl2, st.frontDefrost == 1, st.wheel == 3);
            c.restore();
            drawDashTexts(c, cx);
        }

        // ---- colonna lato guida
        drawDriverColumn(c, usable, on);

        // ---- chiudi (nell'angolo) e impostazioni accanto (lato passeggero)
        float xx = ctrlRight ? 40 : W - 40 - 72;
        float gx = ctrlRight ? 40 + 72 + 16 : W - 40 - 72 - 16 - 72;
        tile(c, xx, 40, 72, 72, 22, CHIP);
        icon(c, R.drawable.ic_close, xx + 9, 40 + 16, 54, 40, SUB);
        hit("chiudi", xx, 40, 72, 72);
        tile(c, gx, 40, 72, 72, 22, CHIP);
        icon(c, R.drawable.ic_gear, gx + 16, 40 + 16, 40, 40, SUB);   // 2.0.1: ingranaggio del launcher, 40×40
        hit("impostazioni", gx, 40, 72, 72);
        Verifiche.tastiGrandi(W, ctrlRight, xx, gx);   // 2.0.1: regola comune X e ingranaggio
        // sotto la colonna dei comandi: solo la direzione automatica (la versione è nelle impostazioni, 1.2.0)
        // 1.5.1: la colonna arriva fino al fondo del cruscotto, la scritta va nell'angolo del cruscotto accanto alla colonna
        if (on && st.blowerMode == 7) text(c, L.s(R.string.v_dir_auto), ctrlRight ? W - IX - 24 : IX + 24, 506, 17, SUB, ctrlRight ? Paint.Align.RIGHT : Paint.Align.LEFT, regular);

        // ---- tasti in basso
        drawTiles(c, usable, on, dir);
        drawGlows(c);   // 1.4.8: bagliore al tocco / joystick sopra i pulsanti
        c.restore();
        // aria animata: prossimo fotogramma tra 40 ms se c'è aria che esce o se il colore sta ancora cambiando
        if (animated && (on && (flow[0] || flow[1] || flow[2]) || Math.abs(warmth - (warm ? 1f : 0f)) > .001f || colorMoving)) postInvalidateDelayed(40);
    }

    private void drawDash(Canvas c, float cx, boolean on, boolean[] dir, int fan, int fl, int fl2, boolean frontDef, boolean wheelHot) {
        // parabrezza e montanti
        path.reset();
        path.moveTo(cx - 505, 150); path.lineTo(cx - 405, 34); path.lineTo(cx + 405, 34); path.lineTo(cx + 505, 150); path.close();
        grad(0, 34, 0, 150, GLASS1, GLASS2);
        c.drawPath(path, p);
        p.setShader(null);
        stroke(PILLAR, 18);
        c.drawLine(cx - 505, 150, cx - 405, 34, p);
        c.drawLine(cx + 505, 150, cx + 405, 34, p);
        if (on && dir[0]) for (int k = 0; k < 11; k++) {
            float x = cx - 420 + k * 84, sp = (k - 5) * 10;
            path.reset();
            path.moveTo(x, 146);
            path.cubicTo(x + sp * .3f, 118, x + sp * .7f, 92, x + sp, 62 + Math.abs(k - 5) * 5);
            stroke(fl, 5);
            p.setAlpha(128);
            c.drawPath(path, p);
        }
        if (frontDef) for (int k = 0; k < 9; k++) {
            float x = cx - 340 + k * 85, y = 132 - Math.abs(k - 4) * 3;
            path.reset();
            path.moveTo(x, y);
            path.rQuadTo(8, -10, 0, -20); path.rQuadTo(-8, -10, 0, -20); path.rQuadTo(8, -10, 0, -20);
            stroke(HEAT, 3);
            p.setAlpha(217);
            c.drawPath(path, p);
        }
        // piano e frontale del cruscotto
        path.reset();
        path.moveTo(cx - 520, 205); path.quadTo(cx - 512, 152, cx - 462, 148); path.lineTo(cx + 462, 148);
        path.quadTo(cx + 512, 152, cx + 520, 205); path.close();
        grad(0, 148, 0, 205, TOP1, TOP2);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(cx - 520, 205); path.lineTo(cx + 520, 205); path.lineTo(cx + 506, 338);
        path.quadTo(cx, 352, cx - 506, 338); path.close();
        grad(0, 205, 0, 345, FACE1, FACE2);
        c.drawPath(path, p);
        p.setShader(null);
        stroke(PILLAR, 2);
        c.drawPath(path, p);
        stroke(LINE, 2);
        c.drawLine(cx - 516, 224, cx + 516, 224, p);
        // bocchette come la MG4: laterale guidatore, due centrali sotto lo schermo, laterale passeggero
        vent(c, cx - 508, cx - 404);
        vent(c, cx - 140, cx - 14);
        vent(c, cx + 14, cx + 140);
        vent(c, cx + 404, cx + 508);
        // quadro strumenti dietro il volante
        // aria al parabrezza (1.1.0): sale dal cruscotto verso il vetro, dietro agli schermi
        if (on && dir[0]) {
            float sp = (70 + fan * 22) * .8f;
            for (int k = 0; k < 9; k++) {
                float t = (k - 4) / 4f;
                float x0 = cx - 20 + t * 400, y0 = 176, x2 = x0 + t * 80, y2 = 46;
                path.reset();
                path.moveTo(x0, y0);
                path.cubicTo(x0, y0 - 40, x2 - t * 40, y2 + 40, x2, y2);
                if (animated) {
                    stroke(0xFF000000, 4);
                    p.setShader(new LinearGradient(x0, y0, x2, y2, (fl & 0xFFFFFF) | 0x33000000, fl2 & 0xFFFFFF, Shader.TileMode.CLAMP));
                    c.drawPath(path, p);
                    p.setPathEffect(new DashPathEffect(new float[]{22, 30}, -(phase * sp) + k * 17));
                }
                stroke(0xFF000000, 4.5f);
                p.setShader(new LinearGradient(x0, y0, x2, y2, (fl & 0xFFFFFF) | fa(animated ? 0xE6 : 0x99),
                        fl2 & 0xFFFFFF, Shader.TileMode.CLAMP));
                c.drawPath(path, p);
                p.setPathEffect(null);
                p.setShader(null);
            }
        }
        float wx = cx - 270, wy = 330;
        rr(c, wx - 92, 146, 184, 70, 12, DARK, BEZEL, 2);
        r.set(wx - 85, 153, wx + 85, 209);
        grad(wx - 85, 153, wx + 85, 209, 0xFF22262D, 0xFF0F1114);
        c.drawRoundRect(r, 8, 8, p);
        p.setShader(null);
        rr(c, wx - 74, 190, 40, 7, 3.5f, 0xFF262A30, 0, 0);
        rr(c, wx - 74, 190, 30, 7, 3.5f, 0xFF34C77B, 0, 0);
        rr(c, wx + 44, 168, 28, 28, 6, 0xFF1E2126, 0, 0);
        // schermo centrale flottante con supporto
        float sx = cx - 150, sw = 300;
        path.reset();
        path.moveTo(sx + sw / 2 - 26, 214); path.lineTo(sx + sw / 2 + 26, 214); path.lineTo(sx + sw / 2 + 36, 150);
        path.lineTo(sx + sw / 2 - 36, 150); path.close();
        fill(0xFF1A1C20);
        c.drawPath(path, p);
        rr(c, sx, 84, sw, 132, 14, DARK, BEZEL, 2.5f);
        r.set(sx + 8, 92, sx + sw - 8, 196);
        grad(sx + 8, 92, sx + sw - 8, 196, 0xFF22262D, 0xFF0F1114);
        c.drawRoundRect(r, 8, 8, p);
        p.setShader(null);
        float c1 = (sw - 40) * .45f, c2 = (sw - 40) * .55f;
        rr(c, sx + 16, 100, c1, 88, 6, 0xFF15171B, 0, 0);
        rr(c, sx + 24 + c1, 100, c2, 88, 6, 0xFF15171B, 0, 0);
        fill(0xFF262A30);
        c.drawCircle(sx + 50 + c1, 132, 14, p);
        rr(c, sx + 72 + c1, 124, 70, 7, 3.5f, 0xFF3A3F47, 0, 0);
        rr(c, sx + 72 + c1, 137, 46, 6, 3, 0xFF262A30, 0, 0);
        rr(c, sx + 8, 200, sw - 16, 10, 4, 0xFF15171B, 0, 0);
        for (int i = 0; i < 8; i++) rr(c, sx + 30 + i * 32, 203, 14, 4, 2, 0xFF3A3F47, 0, 0);
        // flussi verso il viso (1.1.0: animati, una traccia tenue e i soffi che scorrono; velocità dalla ventola)
        float speed = 70 + fan * 22;
        if (on && dir[1]) {
            float[] outlets = {cx - 456, cx - 77, cx + 77, cx + 456};
            int n = 3 + Math.round(fan / 3f);
            for (float o : outlets) {
                float sgn = (o - cx) / 520;
                for (int k = 0; k < n; k++) {
                    float t = (k - (n - 1) / 2f) / Math.max(1, (n - 1) / 2f);
                    float x0 = o + t * 34, y0 = 262, len = 110 + fan * 8;
                    float x2 = x0 + t * 80 + sgn * 110, y2 = y0 + len;
                    path.reset();
                    path.moveTo(x0, y0);
                    path.cubicTo(x0, y0 + len * .35f, x2 - t * 30, y2 - len * .45f, x2, y2);
                    float w = 3.5f + (1 - Math.abs(t)) * 3;
                    if (animated) {
                        stroke(0xFF000000, w);
                        p.setShader(new LinearGradient(x0, y0, x2, y2, (fl & 0xFFFFFF) | 0x40000000, fl2 & 0xFFFFFF, Shader.TileMode.CLAMP));
                        c.drawPath(path, p);
                        p.setPathEffect(new DashPathEffect(new float[]{34, 40}, -(phase * speed) + k * 23 + o * .37f));
                    }
                    stroke(0xFF000000, w);
                    p.setShader(new LinearGradient(x0, y0, x2, y2, (fl & 0xFFFFFF) | fa(animated ? 0xF2 : 0xD9),
                            fl2 & 0xFFFFFF, Shader.TileMode.CLAMP));
                    c.drawPath(path, p);
                    p.setPathEffect(null);
                    p.setShader(null);
                }
            }
        }
        // console sospesa: manopola rotante cromata a destra, tasti, piano liscio, profilo cromato, vano sotto
        drawConsole(c, sx + sw / 2);
        // aria ai piedi
        if (on && dir[2]) {
            float[][] feet = {{wx, 460}, {cx + 330, 350}};
            for (float[] f : feet) for (int k = 0; k < 5; k++) {
                float off = (k - 2) * 26, y0 = f[1];
                path.reset();
                path.moveTo(f[0] + off, y0);
                path.cubicTo(f[0] + off, y0 + 20, f[0] + off * 1.4f, y0 + (500 - y0) * .7f, f[0] + off * 1.8f, 500);
                stroke(fl, 5);
                p.setAlpha(204);
                p.setPathEffect(new DashPathEffect(new float[]{3, 11}, animated ? -(phase * speed * .45f) + k * 5 : 0));
                c.drawPath(path, p);
                p.setPathEffect(null);
            }
        }
        // piantone e volante
        rr(c, wx - 34, wy + 70, 68, 90, 12, COLUMN, 0, 0);
        drawWheel(c, wx, wy, wheelHot);
    }

    private void vent(Canvas c, float x1, float x2) {
        rr(c, x1, 240, x2 - x1, 20, 8, DARK, BEZEL, 1.5f);
        stroke(0xFF23262B, 3);
        for (float x = x1 + 12; x < x2 - 8; x += 14) c.drawLine(x, 244, x, 256, p);
        r.set(x1, 266, x2, 270);
        grad(0, 266, 0, 270, 0xFFC9CED6, 0xFF6E747D);
        c.drawRoundRect(r, 2, 2, p);
        p.setShader(null);
    }

    private void drawConsole(Canvas c, float mid) {
        float tw = 104, bw = 126, yT = 346, yP = 430, yB = 508;
        path.reset();
        path.moveTo(mid - tw + 14, yT); path.lineTo(mid + tw - 14, yT); path.quadTo(mid + tw, yT, mid + tw + 2, yT + 14);
        path.lineTo(mid + tw + 10, yP); path.lineTo(mid - tw - 10, yP); path.lineTo(mid - tw - 2, yT + 14);
        path.quadTo(mid - tw, yT, mid - tw + 14, yT); path.close();
        fill(0xFF24272C);
        c.drawPath(path, p);
        stroke(0xFF3A3F47, 2);
        c.drawPath(path, p);
        rr(c, mid - tw + 6, yT + 14, tw - 8, yP - yT - 30, 8, 0xFF1C1F23, 0xFF2E3238, 1.5f);
        float kx = mid + 34, ky = yT + 46;
        fill(0xFF14161A);
        r.set(kx - 28, ky + 17, kx + 28, ky + 35);
        c.drawOval(r, p);
        path.reset();
        path.moveTo(kx - 26, ky); path.lineTo(kx - 26, ky + 22);
        r.set(kx - 26, ky + 14, kx + 26, ky + 30);
        path.arcTo(r, 180, -180);
        path.lineTo(kx + 26, ky); path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(kx - 26, 0, kx + 26, 0, new int[]{0xFF6E747D, 0xFFE3E7EC, 0xFF9AA0A8, 0xFF5E636B},
                new float[]{0, .35f, .6f, 1}, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        stroke(0x33000000, 1);
        for (int i = -22; i <= 22; i += 4) {
            float h = (float) Math.sqrt(Math.max(0, 1 - Math.pow(i / 26f, 2))) * 8;
            c.drawLine(kx + i, ky + 2, kx + i, ky + 20 + h, p);
        }
        r.set(kx - 26, ky - 8, kx + 26, ky + 8);
        fill(0xFF2A2E35);
        c.drawOval(r, p);
        stroke(0xFFC9CED6, 2);
        c.drawOval(r, p);
        r.set(kx - 17, ky - 5, kx + 17, ky + 5);
        fill(0xFF1E2126);
        c.drawOval(r, p);
        rr(c, kx + 36, ky - 10, 26, 14, 4, 0xFF2E3238, 0xFF3E434B, 1);
        rr(c, kx + 36, ky + 10, 26, 14, 4, 0xFF2E3238, 0xFF3E434B, 1);
        path.reset();
        path.moveTo(mid - tw - 6, yP - 26); path.quadTo(mid - tw - 12, yP, mid - tw + 14, yP + 2); path.lineTo(mid + tw + 8, yP + 2);
        stroke(0xFF000000, 5);
        p.setShader(new LinearGradient(0, yP - 26, 0, yP + 4, 0xFFC9CED6, 0xFF6E747D, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        path.reset();
        path.moveTo(mid - tw - 6, yP + 8); path.lineTo(mid + tw + 6, yP + 8); path.lineTo(mid + bw, yB); path.lineTo(mid - bw, yB); path.close();
        fill(CONSOLE);
        c.drawPath(path, p);
        stroke(CONSOLE_LINE, 3);
        c.drawLine(mid - tw + 4, yP + 44, mid + tw - 4, yP + 44, p);
        stroke(0xFF2C3036, 3);
        c.drawLine(mid - tw - 4, yP + 8, mid - bw + 2, yB, p);
        c.drawLine(mid + tw + 4, yP + 8, mid + bw - 2, yB, p);
    }

    /** Corona tonda con un tratto piatto corto sopra e sotto (volante MG4 2022). */
    private void wheelShape(Path pa, float wx, float wy, float hw, float hh, float f) {
        pa.moveTo(wx - f, wy - hh);
        pa.lineTo(wx + f, wy - hh);
        r.set(wx + f - (hw - f), wy - hh, wx + f + (hw - f), wy + hh);
        pa.arcTo(r, -90, 180);
        pa.lineTo(wx - f, wy + hh);
        r.set(wx - f - (hw - f), wy - hh, wx - f + (hw - f), wy + hh);
        pa.arcTo(r, 90, 180);
        pa.close();
    }

    private void drawWheel(Canvas c, float wx, float wy, boolean hot) {
        if (hot) {
            path.reset();
            wheelShape(path, wx, wy, 121, 106, 34);
            stroke(HEAT, 34);
            p.setAlpha(40);
            c.drawPath(path, p);
            stroke(HEAT, 22);
            p.setAlpha(70);
            c.drawPath(path, p);
        }
        path.reset();
        path.setFillType(Path.FillType.EVEN_ODD);
        wheelShape(path, wx, wy, 130, 114, 36);
        wheelShape(path, wx, wy, 111, 96, 30);
        grad(0, wy - 114, 0, wy + 114, hot ? 0xFFFF8A4C : 0xFF3B4048, hot ? 0xFFB9562A : 0xFF24272C);
        c.drawPath(path, p);
        p.setShader(null);
        stroke(hot ? 0xFF8A4524 : 0xFF454A52, 2);
        c.drawPath(path, p);
        path.setFillType(Path.FillType.WINDING);
        for (int sd = -1; sd <= 1; sd += 2) {
            path.reset();
            path.moveTo(wx + sd * 44, wy - 12); path.lineTo(wx + sd * 114, wy - 6); path.lineTo(wx + sd * 114, wy + 22);
            path.lineTo(wx + sd * 44, wy + 28); path.close();
            fill(0xFF26292E);
            c.drawPath(path, p);
            stroke(0xFF3A3F47, 1.5f);
            c.drawPath(path, p);
            rr(c, wx + sd * 78 - 16, wy - 6, 32, 26, 9, 0xFF1A1C20, 0xFF3A3F47, 1.5f);
            fill(0xFF3A3F47);
            c.drawCircle(wx + sd * 78, wy + 7, 5, p);
        }
        path.reset();
        path.moveTo(wx - 22, wy + 36); path.lineTo(wx + 22, wy + 36); path.lineTo(wx + 14, wy + 86); path.lineTo(wx - 14, wy + 86); path.close();
        fill(0xFF26292E);
        c.drawPath(path, p);
        stroke(0xFF3A3F47, 1.5f);
        c.drawPath(path, p);
        r.set(wx - 4, wy + 46, wx + 4, wy + 80);
        grad(0, wy + 46, 0, wy + 80, 0xFFC9CED6, 0xFF6E747D);
        c.drawRoundRect(r, 3, 3, p);
        p.setShader(null);
        r.set(wx - 50, wy - 40, wx + 50, wy + 40);
        grad(0, wy - 40, 0, wy + 40, 0xFF2E3238, 0xFF1D2025);
        c.drawRoundRect(r, 26, 26, p);
        p.setShader(null);
        stroke(0xFF3A3F47, 2);
        c.drawRoundRect(r, 26, 26, p);
        rr(c, wx - 18, wy - 9, 36, 18, 8, 0xFF33373E, 0, 0);
    }

    private void drawDashTexts(Canvas c, float cx) {
        float wx = cx - 270, sx = cx - 150;
        String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        text(c, time, x(cx, wx), 192, 24, 0xFFE6E9ED, Paint.Align.CENTER, regular);
        text(c, tempText(), x(cx, sx + 24), 136, 30, 0xFFF2F3F5, rhd ? Paint.Align.RIGHT : Paint.Align.LEFT, regular);
        if (!Float.isNaN(st.outTemp)) {
            text(c, L.f(R.string.v_out_short, Math.round(st.outTemp)), x(cx, sx + 24), 176, 14, 0xFF9BA1A9,
                    rhd ? Paint.Align.RIGHT : Paint.Align.LEFT, regular);
        }
    }

    static String autoLevelName(int lv) {
        return L.s(lv == HvacClient.AUTO_LOW ? R.string.v_level_low : lv == HvacClient.AUTO_HIGH ? R.string.v_level_high : R.string.v_level_medium);
    }

    private float x(float cx, float v) {
        return rhd ? 2 * cx - v : v;
    }

    private String tempText() {
        if (st.temp < 0) return "–";
        if (st.temp <= st.tempMin) return "LO";
        if (st.temp >= st.tempMax) return "HI";
        return st.temp + "°";
    }

    /**
     * 1.5.1 (grafica concordata il 07/12): colonna a tre riquadri come il launcher. Accensione grande e tonda in alto
     * (140), temperatura e ventola in due riquadri uguali da 160 (1.5.2) con gli stessi tasti 76×76. Stessi pulsanti e stessi id di
     * prima (accensione, temp-, temp+, fan-, fan+), quindi tocchi e joystick non cambiano.
     */
    private void drawDriverColumn(Canvas c, boolean usable, boolean on) {
        float cx0 = ctrlRight ? W - 40 - 380 : 40, top = 34, cw = 380;
        // ---- accensione: riquadro 150, tasto tondo 104 dentro un anello 124
        float y = top;
        tile(c, cx0, y, cw, 140, 22, CHIP);
        float pcx = cx0 + 16 + 62, pcy = y + 70;
        fill(TRACK);
        c.drawCircle(pcx, pcy, 62, p);
        if (on) {
            fill(PANEL);
            c.drawCircle(pcx, pcy, 55, p);
            fill((TEXT & 0xFFFFFF) | 0x59000000);
            c.drawCircle(pcx, pcy, 54.5f, p);
        }
        fill(on ? TEXT : CHIP);
        c.drawCircle(pcx, pcy, 52, p);
        icon(c, R.drawable.clima_accensione, pcx - 24, pcy - 24, 48, 48, on ? ONTEXT : SUB);
        hit("accensione", cx0, y, 160, 140);
        String title = !usable ? L.s(R.string.v_unavailable) : on ? L.s(R.string.v_on) : L.s(R.string.v_off);
        String sub = !st.connected ? L.s(R.string.v_waiting)
                : !usable ? L.s(R.string.v_switch_on)
                : Float.isNaN(st.outTemp) ? "" : L.f(R.string.v_outside, Math.round(st.outTemp));
        float tx = cx0 + 160, tmax = cw - 160 - 16;
        text(c, title, tx, y + 66, fit(title, 30, tmax, bold), TEXT, Paint.Align.LEFT, bold);
        text(c, sub, tx, y + 96, fit(sub, 18, tmax, regular), SUB, Paint.Align.LEFT, regular);
        // ---- temperatura: riquadro 160 (1.5.2: uguale a quello della ventola: stessa altezza, stessi tasti 76×76)
        y += 140 + 14;
        final float box = 160, bs = 76, lblY = 30, btnY = 52;
        tile(c, cx0, y, cw, box, 22, CHIP);
        String tl = L.s(R.string.v_temperature).toUpperCase(L.locale());
        text(c, tl, cx0 + 22, y + lblY, fit(tl, 15, cw - 44, regular), SUB, Paint.Align.LEFT, regular);
        // 1.4.6 (issue #14) ▼ a sinistra abbassa, ▲ a destra alza; 2.0.2: frecce sempre colorate (FF7A3D alza, blu freddo abbassa)
        float by = y + btnY;
        int coolBg = mix(CHIP, FREDDO, .14f), warmBg = HEATBG;
        tile(c, cx0 + 20, by, bs, bs, 20, usable ? coolBg : TRACK);
        tile(c, cx0 + cw - 20 - bs, by, bs, bs, 20, usable ? warmBg : TRACK);
        frecciaGiu = usable ? FREDDO : SUB;
        frecciaSu = usable ? HEAT : SUB;
        icon(c, R.drawable.ic_down, cx0 + 20 + 18, by + 18, 40, 40, frecciaGiu);
        icon(c, R.drawable.ic_up, cx0 + cw - 20 - bs + 18, by + 18, 40, 40, frecciaSu);
        hit("temp-", cx0, y, cw / 2, box);
        hit("temp+", cx0 + cw / 2, y, cw / 2, box);
        String t = st.temp < 0 ? "–" : st.temp <= st.tempMin ? "LO" : st.temp >= st.tempMax ? "HI" : String.valueOf(st.temp);
        float tcx = cx0 + cw / 2;
        text(c, t, tcx, y + btnY + bs / 2 + 27, 76, on ? TEXT : SUB, Paint.Align.CENTER, light);
        if (Character.isDigit(t.charAt(0))) {
            p.setTextSize(76);
            float tw = p.measureText(t);
            text(c, "°", tcx + tw / 2 + 3, y + btnY + bs / 2 - 15, 32, SUB, Paint.Align.LEFT, regular);
        }
        // ---- ventola: riquadro 160 come la temperatura (fino al fondo del cruscotto, 522)
        y += box + 14;
        float fh = box;
        tile(c, cx0, y, cw, fh, 22, CHIP);
        boolean fanAuto = st.fan == HvacClient.FAN_AUTO || st.auto == 1;
        String fanLabel = L.s(R.string.v_fan);
        if (fanAuto && on) fanLabel += st.autoLevel >= 0 ? " · AUTO · " + autoLevelName(st.autoLevel) : " · " + L.s(R.string.v_fan_auto);
        fanLabel = fanLabel.toUpperCase(L.locale());
        // 1.5.2: stessi tasti della temperatura (76×76 alle stesse posizioni), stessa scritta in alto a sinistra
        float fby = y + btnY;
        tile(c, cx0 + 20, fby, bs, bs, 20, TRACK);
        tile(c, cx0 + cw - 20 - bs, fby, bs, bs, 20, TRACK);
        icon(c, R.drawable.ic_left, cx0 + 20 + 18, fby + 18, 40, 40, usable ? TEXT : SUB);
        icon(c, R.drawable.ic_right, cx0 + cw - 20 - bs + 18, fby + 18, 40, 40, usable ? TEXT : SUB);
        hit("fan-", cx0, y, cw / 2, fh);
        hit("fan+", cx0 + cw / 2, y, cw / 2, fh);
        float mx0 = cx0 + 20 + bs + 16, mw = cw - 2 * (20 + bs + 16);
        text(c, fanLabel, cx0 + 22, y + lblY, fit(fanLabel, 15, cw - 44, regular), SUB, Paint.Align.LEFT, regular);
        String f = !on ? "–" : st.fan == HvacClient.FAN_AUTO ? "A" : st.fan <= 0 ? "OFF" : String.valueOf(st.fan);
        icon(c, R.drawable.clima_ventola, mx0, fby + 2, 26, 26, on ? TEXT : SUB);
        text(c, f, mx0 + 34, fby + 25, 26, on ? TEXT : SUB, Paint.Align.LEFT, regular);
        int lv = on && st.fan > 0 && st.fan != HvacClient.FAN_AUTO ? st.fan : 0;
        int n = Math.max(1, st.fanMax);
        float gap = 5, sw = (mw - gap * (n - 1)) / n, base = fby + bs, maxH = bs - 36;
        for (int i = 0; i < n; i++) {
            float h = maxH * (.35f + .65f * i / Math.max(1, n - 1));
            rr(c, mx0 + i * (sw + gap), base - h, sw, h, 5, i < lv ? TEXT : TRACK, 0, 0);
        }
    }

    /**
     * 1.5.1 (grafica concordata il 07/12): tasti in gruppi staccati (clima · ricircolo · aria · calore) e un solo stile
     * per "acceso": sfondo pieno. Pieno del colore del testo per tutti (anche A/C, niente più azzurro), arancio pieno per
     * i riscaldamenti. Livelli dei sedili in tre barrette grandi dentro il tasto. Stessi id di prima.
     */
    private void drawTiles(Canvas c, boolean usable, boolean on, boolean[] dir) {
        String[][] groupsIds = {{"auto", "ac", "eco"}, {"ricircolo"}, {"vetro", "viso", "piedi", "sbrinRapido", "parabrezza", "lunotto"},
                {"volante", "sedileGuida", "sedilePasseggero"}};
        List<List<String>> groups = new ArrayList<>();
        for (String[] gIds : groupsIds) {
            List<String> g = new ArrayList<>();
            for (String id : gIds) {
                if (id.startsWith("sedile") && !st.hasSeatHeat()) continue;
                if (id.equals("volante") && !st.hasWheel) continue;
                if ((id.equals("parabrezza") || id.equals("lunotto")) && !defrostTiles) continue;
                g.add(id);
            }
            if (!g.isEmpty()) groups.add(g);
        }
        if (ctrlRight) {   // 1.4.9: l'ordine dei tasti segue il lato dei comandi
            java.util.Collections.reverse(groups);
            for (List<String> g : groups) java.util.Collections.reverse(g);
        }
        int count = 0;
        for (List<String> g : groups) count += g.size();
        float inner = 10, outer = 28;
        float avail = W - 80 - outer * (groups.size() - 1) - inner * (count - groups.size());
        float tw = (float) Math.floor(avail / count);
        float x = 40, top = 538, h = 118;
        for (List<String> g : groups) {
            for (String id : g) {
                drawTile(c, id, x, top, tw, h, usable, on, dir);
                x += tw + inner;
            }
            x += outer - inner;
        }
    }

    private void drawTile(Canvas c, String id, float x, float top, float tw, float h, boolean usable, boolean on, boolean[] dir) {
        boolean active, hot = false;
        int ic, level = -1;
        String label;
        switch (id) {
            case "auto": active = on && st.auto == 1; ic = R.drawable.clima_auto; label = L.s(R.string.t_auto); break;
            case "ac": active = on && st.ac == 1; ic = R.drawable.clima_ac; label = L.s(R.string.t_ac); break;
            case "eco": active = on && st.econ == 1; ic = R.drawable.clima_eco; label = L.s(R.string.t_eco); break;
            case "vetro": active = on && dir[0]; ic = R.drawable.clima_aria_parabrezza; label = L.s(R.string.t_glass); break;
            case "viso": active = on && dir[1]; ic = R.drawable.clima_aria_viso; label = L.s(R.string.t_face); break;
            case "piedi": active = on && dir[2]; ic = R.drawable.clima_aria_piedi; label = L.s(R.string.t_feet); break;
            case "ricircolo":
                // 1.4.0: un'icona per stato (0 interno, 1 esterno, 2 automatico); interno e automatico = acceso
                active = on && (st.loop == 0 || st.loop == 2);
                ic = recircIcon(st.loop);
                label = L.s(st.loop == 0 ? R.string.t_recirc : st.loop == 2 ? R.string.t_recirc_auto : R.string.t_fresh);
                break;
            case "sbrinRapido":   // 1.4.10: sbrinamento rapido (icona del parabrezza con "MAX")
                hot = SbrinamentoRapido.active(); active = hot; ic = R.drawable.clima_sbrinamento_anteriore;
                label = hot ? L.f(R.string.t_quick_defrost_left, SbrinamentoRapido.minutesLeft()) : L.s(R.string.t_quick_defrost_tile);
                break;
            case "parabrezza": hot = st.frontDefrost == 1; active = hot; ic = R.drawable.clima_sbrinamento_anteriore; label = L.s(R.string.t_front); break;
            case "lunotto": hot = st.rearDefrost == 1; active = hot; ic = R.drawable.clima_sbrinamento_posteriore; label = L.s(R.string.t_rear); break;
            case "volante": hot = st.wheel == 3; active = hot; ic = R.drawable.clima_volante_riscaldato; label = L.s(R.string.t_wheel); break;
            case "sedileGuida":
                level = st.seatDrv >= 0 && st.seatDrv <= 3 ? st.seatDrv : 0; hot = level > 0; active = hot;
                ic = R.drawable.clima_sedile_riscaldato; label = L.s(R.string.t_driver);
                break;
            default:
                level = st.seatPsg >= 0 && st.seatPsg <= 3 ? st.seatPsg : 0; hot = level > 0; active = hot;
                ic = R.drawable.clima_sedile_riscaldato; label = L.s(R.string.t_passenger);
                break;
        }
        boolean na = !usable;
        boolean filled = active && !hot;
        int dim = (SUB & 0xFFFFFF) | 0x66000000;
        int bg = hot ? HEAT : filled ? ACCENTBG : CHIP;
        int fg = hot ? 0xFF15171B : filled ? ACCENT : na ? dim : SUB;
        int lab = fg;
        tile(c, x, top, tw, h, 20, bg);
        hit(id, x, top, tw, h);
        float mx = x + tw / 2;
        boolean text = ic == R.drawable.clima_auto || ic == R.drawable.clima_ac || ic == R.drawable.clima_eco;
        boolean seat = level >= 0;
        boolean dashes = id.equals("auto") && st.autoLevel >= 0;
        boolean marks = seat || dashes;   // tacche sotto l'icona (livelli del sedile, intensità di AUTO)
        float ih = labels ? (text ? 40 : 48) : (text ? 54 : 66), iw = text ? ih * 2 : ih;
        if (marks && !labels) ih = Math.min(ih, 58);
        if (text) iw = ih * 2;
        float areaTop = top + 10, areaBot = top + h - (labels ? 36 : 10) - (marks ? 16 : 0);
        float iy = (areaTop + areaBot) / 2 - ih / 2;
        boolean flip = seat && (id.equals("sedilePasseggero") != ctrlRight);   // solo i sedili: quello a destra guarda a sinistra
        if (flip) {
            c.save();
            c.scale(-1, 1, mx, 0);
        }
        icon(c, ic, mx - iw / 2, iy, iw, ih, fg);
        if (flip) c.restore();
        if (id.equals("sbrinRapido")) text(c, "MAX", x + tw - 12, top + 24, 14, fg, Paint.Align.RIGHT, bold);   // sigla uguale in tutte le lingue
        float my = areaBot + 5;
        int offBar = hot ? 0x40000000 : TRACK;
        if (seat) for (int i = 0; i < 3; i++) rr(c, mx - 43 + i * 30, my, 26, 7, 3.5f, i < level ? fg : offBar, 0, 0);
        if (dashes) {   // 1.2.0: intensità di AUTO (bassa / media / alta), si cambia toccando AUTO
            int lit = 3 - st.autoLevel;
            for (int i = 0; i < 3; i++)
                rr(c, mx - 43 + i * 30, my, 26, 6, 3, i < lit ? fg : (fg & 0xFFFFFF) | 0x40000000, 0, 0);
        }
        if (labels) text(c, label, mx, top + h - 15, fit(label, 16, tw - 12, active || hot ? bold : regular), lab,
                Paint.Align.CENTER, active || hot ? bold : regular);
    }

    /** 1.4.0: icona del ricircolo per stato: 0 interno, 1 esterno, 2 automatico (come i tasti fisici). */
    static int recircIcon(int loop) {
        return loop == 0 ? R.drawable.clima_ricircolo_interno : loop == 2 ? R.drawable.clima_ricircolo_auto : R.drawable.clima_aria_esterna;
    }

    // ---- 1.4.8 (issue #19): bagliore al tocco e col joystick, come nella home del launcher -----------------------
    // È lo stesso RippleDrawable del launcher (Ui.pressable): colore 0x22000000 di giorno, 0x33FFFFFF di notte, e le
    // durate di Android. Al tocco si accende dal punto toccato e si spegne piano al rilascio. Col joystick resta acceso
    // sul pulsante finché il tasto è premuto e si spegne piano al rilascio (il "lampo" del clic).
    // Prende il posto del contorno di mezzo secondo delle versioni 1.3.3–1.4.7.

    private static final int[] PRESSED = {android.R.attr.state_enabled, android.R.attr.state_pressed};
    private static final int[] RELEASED = {android.R.attr.state_enabled};
    /** Bagliori per id del pulsante, creati alla prima pressione (coordinate del disegno). */
    private final java.util.Map<String, android.graphics.drawable.RippleDrawable> glows = new java.util.HashMap<>();
    private String touchId, joyId;

    private android.graphics.drawable.RippleDrawable glow(String id) {
        android.graphics.drawable.RippleDrawable d = glows.get(id);
        if (d != null) return d;
        RectF b = hitRect(id);
        if (b == null) return null;
        android.graphics.drawable.GradientDrawable mask = new android.graphics.drawable.GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        if ("accensione".equals(id)) mask.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        else mask.setCornerRadius(half(id) ? 18 : 22);
        d = new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(day ? 0x22000000 : 0x33FFFFFF), null, mask);
        place(id, d, b);
        d.setCallback(this);
        glows.put(id, d);
        return d;
    }

    /** Metà di un riquadro (temperatura, ventola): il bagliore resta dentro, senza toccare il bordo. */
    private static boolean half(String id) {
        return id.startsWith("temp") || id.startsWith("fan");
    }

    private static void place(String id, Drawable d, RectF b) {
        int in = half(id) ? 6 : 0;
        d.setBounds(Math.round(b.left) + in, Math.round(b.top) + in, Math.round(b.right) - in, Math.round(b.bottom) - in);
    }

    private RectF hitRect(String id) {
        for (Object[] h : hits) if (id.equals(h[0])) return (RectF) h[1];
        return null;
    }

    private void press(String id, float x, float y) {
        android.graphics.drawable.RippleDrawable d = glow(id);
        if (d == null) return;
        d.setHotspot(x, y);
        d.setState(PRESSED);   // da rilasciato a premuto: parte un bagliore nuovo dal punto toccato
        invalidate();
    }

    private void release(String id) {
        android.graphics.drawable.RippleDrawable d = id == null ? null : glows.get(id);
        if (d != null) d.setState(RELEASED);
        invalidate();
    }

    /** Joystick: bagliore acceso sul pulsante (es. "temp+", "fan-", "accensione") finché non arriva joyRelease(). */
    public void joyPress(String id) {
        if (id.equals(joyId)) return;   // tasto tenuto premuto: resta acceso
        if (joyId != null) release(joyId);
        RectF b = hitRect(id);
        if (b == null) return;
        joyId = id;
        press(id, b.centerX(), b.centerY());
        removeCallbacks(joyTimeout);
        postDelayed(joyTimeout, 15000);   // se il rilascio non arriva, si spegne lo stesso
    }

    /** Joystick: tasto rilasciato, il bagliore si spegne piano. */
    public void joyRelease() {
        removeCallbacks(joyTimeout);
        String id = joyId;
        joyId = null;
        release(id);
    }

    private final Runnable joyTimeout = this::joyRelease;

    /** Disegna i bagliori nella posizione di adesso (i pulsanti si spostano con guida a destra, sedili, scritte). */
    private void drawGlows(Canvas c) {
        for (java.util.Map.Entry<String, android.graphics.drawable.RippleDrawable> e : glows.entrySet()) {
            RectF b = hitRect(e.getKey());
            if (b == null) continue;   // pulsante non più mostrato
            place(e.getKey(), e.getValue(), b);
            e.getValue().draw(c);
        }
    }

    @Override
    protected boolean verifyDrawable(Drawable who) {
        return glows.containsValue(who) || super.verifyDrawable(who);
    }

    @Override
    public void invalidateDrawable(Drawable who) {
        if (glows.containsValue(who)) invalidate();
        else super.invalidateDrawable(who);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(joyTimeout);
        joyId = null;
        touchId = null;
        for (android.graphics.drawable.RippleDrawable d : glows.values()) d.setCallback(null);
        glows.clear();
        super.onDetachedFromWindow();
    }

    // ======================================================================================== tocchi

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        float[] pt = {e.getX(), e.getY()};
        toDesign.mapPoints(pt);
        if (a == MotionEvent.ACTION_DOWN) {   // 1.4.8: il pulsante si illumina dal punto toccato
            touchId = null;
            for (Object[] h : hits) {
                if (((RectF) h[1]).contains(pt[0], pt[1])) {
                    touchId = (String) h[0];
                    press(touchId, pt[0], pt[1]);
                    break;
                }
            }
            return true;
        }
        if (a == MotionEvent.ACTION_MOVE) {   // dito uscito dal pulsante: il bagliore si spegne
            if (touchId != null) {
                RectF b = hitRect(touchId);
                if (b == null || !b.contains(pt[0], pt[1])) {
                    release(touchId);
                    touchId = null;
                }
            }
            return true;
        }
        if (a == MotionEvent.ACTION_CANCEL) {
            release(touchId);
            touchId = null;
            return true;
        }
        if (a != MotionEvent.ACTION_UP) return super.onTouchEvent(e);
        if (touchId != null) {
            release(touchId);   // si spegne piano dopo il rilascio
            touchId = null;
        }
        for (Object[] h : hits) {
            if (((RectF) h[1]).contains(pt[0], pt[1])) {
                if (listener != null) listener.onTap((String) h[0]);
                return true;
            }
        }
        // 1.3.1: tocco fuori dal pannello (bordo intorno al riquadro) = chiudi
        if (listener != null && (pt[0] < -4 || pt[0] > W + 4 || pt[1] < -4 || pt[1] > 684)) listener.onTap("fuori");
        return true;
    }

    // ======================================================================================== aiuti

    private void hit(String id, float x, float y, float w, float h) {
        hits.add(new Object[]{id, new RectF(x, y, x + w, y + h)});
    }

    private void fill(int color) {
        p.reset();
        p.setAntiAlias(true);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void stroke(int color, float w) {
        p.reset();
        p.setAntiAlias(true);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
    }

    private void grad(float x0, float y0, float x1, float y1, int a, int b) {
        fill(0xFF000000);
        p.setShader(new LinearGradient(x0, y0, x1, y1, a, b, Shader.TileMode.CLAMP));
    }

    private void rr(Canvas c, float x, float y, float w, float h, float rad, int fillColor, int strokeColor, float sw) {
        r.set(x, y, x + w, y + h);
        fill(fillColor);
        c.drawRoundRect(r, rad, rad, p);
        if (sw > 0) {
            stroke(strokeColor, sw);
            c.drawRoundRect(r, rad, rad, p);
        }
    }

    private void tile(Canvas c, float x, float y, float w, float h, float rad, int color) {
        rr(c, x, y, w, h, rad, color, 0, 0);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align align, Typeface tf) {
        if (s == null || s.isEmpty()) return;
        fill(color);
        p.setTextSize(size);
        p.setTypeface(tf);
        p.setTextAlign(align);
        c.drawText(s, x, y, p);
    }

    /** Dimensione del testo perché stia in maxW (al minimo il 60%). */
    private float fit(String s, float size, float maxW, Typeface tf) {
        if (s == null || s.isEmpty()) return size;
        p.setTypeface(tf);
        p.setTextSize(size);
        float w = p.measureText(s);
        return w <= maxW ? size : Math.max(size * .6f, size * maxW / w);
    }

    private void icon(Canvas c, int res, float x, float y, float w, float h, int color) {
        Drawable d = getContext().getDrawable(res);
        if (d == null) return;
        d = d.mutate();
        d.setTint(color);
        d.setBounds(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
        d.draw(c);
    }
}
