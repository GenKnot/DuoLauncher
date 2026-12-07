package com.duo.launcher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * The channel pages' look, shared by both screens: soft white (or slate) surfaces, framed tiles with a pastel fill,
 * a cyan glow round what is chosen, white pills and round buttons with one-colour line icons.
 */
final class WiiLook {
    private WiiLook() {}

    /** The chosen tile's glow and the active page dot. */
    static final int CYAN = 0xFF29C9EE;

    static int ink() { return Palette.dark ? 0xFFF1F4F8 : 0xFF222B36; }
    static int ink2() { return Palette.dark ? 0xFFA9B3C1 : 0xFF5B6673; }
    /** Pills, cards and tile frames. */
    static int surface() { return Palette.dark ? 0xFF2B3140 : 0xFFFFFFFF; }
    static int surfaceSoft() { return Palette.dark ? 0xE62B3140 : 0xE6FFFFFF; }
    static int shadow() { return Palette.dark ? 0x77000000 : 0x26304A66; }
    static int pageTop() { return Palette.dark ? 0xFF232836 : 0xFFF3F5F8; }
    static int pageBottom() { return Palette.dark ? 0xFF1B1F2A : 0xFFE8ECF1; }

    /** A one-colour line icon from assets/wiiu, drawn in {@code color}; null when there is none. */
    static Bitmap icon(String name) { return Theme.asset("wiiu/" + name + ".png"); }

    static void drawIcon(Canvas c, Paint p, String name, RectF into, int color) {
        Bitmap b = icon(name);
        if (b == null) return;
        Rect src = new Rect(0, 0, b.getWidth(), b.getHeight());
        float s = Math.min(into.width(), into.height());
        RectF dst = new RectF(into.centerX() - s / 2, into.centerY() - s / 2, into.centerX() + s / 2, into.centerY() + s / 2);
        p.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        c.drawBitmap(b, src, dst, p);
        p.setColorFilter(null);
    }

    /** A raised white (dark: slate) rounded shape with a soft shadow. */
    static void raised(Canvas c, Paint p, RectF r, float rad, int color, float u) {
        p.setColor(color);
        p.setShadowLayer(12 * u, 0, 4 * u, shadow());
        c.drawRoundRect(r, rad, rad, p);
        p.clearShadowLayer();
    }

    /** A round button: light, slightly domed, with a line icon in the middle. */
    static void roundButton(Canvas c, Paint p, RectF r, String icon, float u) {
        float rad = r.width() / 2;
        p.setShadowLayer(10 * u, 0, 3 * u, shadow());
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, Palette.dark ? 0xFF3A4152 : 0xFFFFFFFF,
                Palette.dark ? 0xFF2A303D : 0xFFE6EBF1, Shader.TileMode.CLAMP));
        c.drawCircle(r.centerX(), r.centerY(), rad, p);
        p.setShader(null);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * u);
        p.setColor(Palette.dark ? 0x33FFFFFF : 0xFFFFFFFF);
        c.drawCircle(r.centerX(), r.centerY(), rad - u, p);
        p.setStyle(Paint.Style.FILL);
        RectF in = new RectF(r);
        in.inset(rad * 0.46f, rad * 0.46f);
        drawIcon(c, p, icon, in, Palette.dark ? 0xFFFFFFFF : 0xFF2A3340);
    }

    /** The cyan ring and glow round a chosen shape. */
    static void glow(Canvas c, Paint p, RectF r, float rad, float u, float pulse) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7 * u);
        p.setColor(CYAN);
        p.setAlpha((int) (255 * pulse));
        p.setShadowLayer(16 * u, 0, 0, CYAN);
        RectF g = new RectF(r);
        g.inset(-4 * u, -4 * u);
        c.drawRoundRect(g, rad + 4 * u, rad + 4 * u, p);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
    }

    /** The fill inside a platform tile: a pastel of its colour fading lighter (light mode), or the colour itself (dark). */
    static void tileFill(Canvas c, Paint p, RectF r, float rad, int color) {
        int top, bottom;
        if (Palette.dark) { top = mix(color, 0xFFFFFFFF, 0.12f); bottom = mix(color, 0xFF141821, 0.35f); }
        else { top = mix(color, 0xFFFFFFFF, 0.3f); bottom = mix(color, 0xFFFFFFFF, 0.78f); }
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
    }

    /** The colour of a tile's name: dark on the light pastel, white on the dark fill. */
    static int tileText() { return Palette.dark ? 0xFFFFFFFF : 0xFF222B36; }

    static int mix(int a, int b, float t) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /**
     * The moving backdrop of both screens: a clear middle, edges tinted like glass, big soft waves along the lower left
     * and upper right with a bright line on each crest, and a few specks of light drifting up. {@code tint} is the
     * chosen platform's colour (0: none); {@code t} the time in seconds (0 holds it still).
     */
    static void backdrop(Canvas c, Paint p, Path path, float w, float h, float t, int tint, float u, int specks) {
        boolean dk = Palette.dark;
        int col = tint == 0 ? CYAN : tint;
        p.setShader(new LinearGradient(0, 0, w, h, dk ? mix(0xFF262C3C, col, 0.08f) : 0xFFF8FCFE,
                dk ? 0xFF181C27 : mix(col, 0xFFFFFFFF, 0.84f), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        int edge = dk ? mix(col, 0xFF1A1E2A, 0.4f) : mix(0xFF8FE6F6, col, 0.35f);
        p.setShader(new android.graphics.RadialGradient(w * 0.5f, h * 0.48f, (float) Math.hypot(w, h) * 0.56f,
                new int[]{edge & 0x00FFFFFF, edge & 0x00FFFFFF, (edge & 0x00FFFFFF) | ((dk ? 160 : 130) << 24)}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        // a broad sweep of light from the top left, slowly drifting
        float drift = (float) Math.sin(t * 0.18) * w * 0.025f;
        path.reset();
        path.moveTo(0, h * 0.05f);
        path.cubicTo(w * 0.25f + drift, -h * 0.05f, w * 0.48f + drift, h * 0.16f, w * 0.78f + drift, 0);
        path.lineTo(w * 0.98f + drift, 0);
        path.cubicTo(w * 0.62f + drift, h * 0.3f, w * 0.3f + drift, h * 0.12f, 0, h * 0.42f);
        path.close();
        int sweep = dk ? mix(col, 0xFFFFFFFF, 0.15f) : mix(0xFF7ADFF3, col, 0.25f);
        p.setShader(new LinearGradient(0, 0, w * 0.8f, h * 0.3f, (sweep & 0x00FFFFFF) | ((dk ? 70 : 85) << 24), sweep & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        int base = dk ? mix(col, 0xFF5B6E96, 0.3f) : mix(0xFF5FDDF4, col, 0.45f);
        int line = dk ? mix(col, 0xFFFFFFFF, 0.55f) : 0xFFFFFFFF;
        float[][] bands = {{0.76f, 0.18f, 0.0f, dk ? 110 : 120}, {0.86f, 0.13f, 1.7f, dk ? 74 : 80}, {0.94f, 0.08f, 3.1f, dk ? 52 : 56}};
        android.graphics.Path crest = new android.graphics.Path();
        for (float[] b : bands) {
            int a = (int) b[3];
            // lower part: a band whose crest is two travelling waves, so it flows sideways like water
            float y0 = h * b[0];
            crest.reset();
            for (int i = 0; i <= 48; i++) {
                float x = w * i / 48f, f = x / w;
                float y = y0 + h * 0.07f * (f - 0.4f)
                        + h * b[1] * 0.32f * (float) Math.sin(f * 5.2f - t * 0.55f + b[2])
                        + h * b[1] * 0.16f * (float) Math.sin(f * 9.1f + t * 0.38f + b[2] * 1.7f);
                if (i == 0) crest.moveTo(x, y); else crest.lineTo(x, y);
            }
            path.set(crest);
            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            p.setShader(new LinearGradient(0, y0 - h * 0.1f, 0, h, (base & 0x00FFFFFF) | (a << 24), (base & 0x00FFFFFF) | ((a / 3) << 24), Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            crestLine(c, p, crest, line, a, u);
            // upper right: a band sloping down from the top edge, flowing the other way
            crest.reset();
            for (int i = 0; i <= 48; i++) {
                float x = w * i / 48f, f = x / w;
                float y = h * (-0.32f + (0.62f + b[1]) * f) - h * (b[0] - 0.76f) * 1.4f
                        + h * b[1] * 0.28f * (float) Math.sin(f * 4.6f + t * 0.5f + b[2])
                        + h * b[1] * 0.12f * (float) Math.sin(f * 8.3f - t * 0.33f + b[2] * 2.3f);
                if (i == 0) crest.moveTo(x, y); else crest.lineTo(x, y);
            }
            path.set(crest);
            path.lineTo(w, 0);
            path.lineTo(0, 0);
            path.close();
            p.setShader(new LinearGradient(w, 0, w * 0.55f, h * 0.35f, (base & 0x00FFFFFF) | (a << 24), (base & 0x00FFFFFF), Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            crestLine(c, p, crest, line, a, u);
        }
        // specks of light rising slowly and twinkling; each has its own fixed lane and pace
        for (int i = 0; i < specks; i++) {
            float fx = frac(i * 0.6180339f + 0.13f), speed = 0.012f + 0.02f * frac(i * 0.7548777f);
            float fy = 1f - frac(t * speed + frac(i * 0.5698403f));
            float x = fx * w + (float) Math.sin(t * 0.4 + i) * 14 * u, y = fy * h;
            float tw = 0.5f + 0.5f * (float) Math.sin(t * (1.2 + 0.3 * (i % 4)) + i * 1.7);
            float fade = Math.min(1f, Math.min(fy, 1f - fy) * 6f);
            float r = (2.2f + 2.2f * frac(i * 0.37f)) * u;
            int sc = dk ? mix(col, 0xFFFFFFFF, 0.7f) : 0xFFFFFFFF;
            p.setColor(sc);
            p.setAlpha((int) (60 * tw * fade));
            c.drawCircle(x, y, r * 3.2f, p);
            p.setAlpha((int) (230 * tw * fade));
            c.drawCircle(x, y, r, p);
        }
        p.setAlpha(255);
    }

    private static float frac(float v) { return v - (float) Math.floor(v); }

    private static void crestLine(Canvas c, Paint p, android.graphics.Path crest, int color, int a, float u) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f * u);
        p.setColor(color);
        p.setAlpha(Math.min(255, a * 2));
        c.drawPath(crest, p);
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
    }

    /** A frosted-glass panel: see-through white (dark: slate) with a bright rim and a soft shadow. */
    static void glass(Canvas c, Paint p, RectF r, float rad, float u) {
        Path s = new Path();
        s.addRoundRect(r, rad, rad, Path.Direction.CW);
        glass(c, p, s, r, u);
    }

    /** The same glass in any shape; {@code r} is its bounds (for the rim's shading). */
    static void glass(Canvas c, Paint p, Path shape, RectF r, float u) {
        boolean dk = Palette.dark;
        p.setColor(dk ? 0xC22B3140 : 0xC8FFFFFF);
        p.setShadowLayer(14 * u, 0, 4 * u, shadow());
        c.drawPath(shape, p);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * u);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, dk ? 0x55FFFFFF : 0xFFFFFFFF, dk ? 0x14FFFFFF : 0x80FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(shape, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    /** A white speech bubble with its tail pointing down at (tipX, tipY) - or up, when {@code up}. */
    static void bubble(Canvas c, Paint p, Path path, RectF r, float tipX, boolean up, float u) {
        float h = r.height();
        p.setColor(surface());
        p.setShadowLayer(10 * u, 0, 3 * u, shadow());
        c.drawRoundRect(r, h / 2, h / 2, p);
        path.reset();
        float px = Math.max(r.left + h / 2, Math.min(r.right - h / 2, tipX));
        if (up) { path.moveTo(px - 12 * u, r.top + 1); path.lineTo(px, r.top - 12 * u); path.lineTo(px + 12 * u, r.top + 1); }
        else { path.moveTo(px - 12 * u, r.bottom - 1); path.lineTo(px, r.bottom + 12 * u); path.lineTo(px + 12 * u, r.bottom - 1); }
        path.close();
        c.drawPath(path, p);
        p.clearShadowLayer();
    }
}
