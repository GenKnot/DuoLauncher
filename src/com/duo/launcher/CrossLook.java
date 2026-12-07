package com.duo.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/**
 * The cross menu's look, shared by both screens: the background colour (one colour, a colour per month, or the
 * chosen platform's), its gradient, the ribbon of light and the white icons.
 */
final class CrossLook {
    private CrossLook() {}

    /** The colour to show now; {@code follow} is the chosen platform's, used when the background follows it. */
    static int target(int follow) {
        if (ShelfView.crossBgMode == 2) return follow;
        if (ShelfView.crossBgMode == 1) return ShelfView.MONTH_COLORS[java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)];
        return ShelfView.crossBgColor;
    }

    private static int hsv(float h, float s, float v) {
        return Color.HSVToColor(new float[]{h, Math.max(0, Math.min(1, s)), Math.max(0, Math.min(1, v))});
    }

    /** One step of the colour moving towards {@code to}. */
    static int toward(int from, int to, float t) {
        if (from == 0) return to;
        int r = (int) (((from >> 16) & 255) + (((to >> 16) & 255) - ((from >> 16) & 255)) * t);
        int g = (int) (((from >> 8) & 255) + (((to >> 8) & 255) - ((from >> 8) & 255)) * t);
        int b = (int) ((from & 255) + ((to & 255) - (from & 255)) * t);
        int out = 0xFF000000 | (r << 16) | (g << 8) | b;
        // close enough: land on it, so the animation stops
        return Math.abs(r - ((to >> 16) & 255)) + Math.abs(g - ((to >> 8) & 255)) + Math.abs(b - (to & 255)) < 4 ? to : out;
    }

    /** The colour a little deeper in dark mode, brighter at the top in light mode, filling the screen. */
    static void background(Canvas c, Paint p, float w, float h, int base) {
        float[] q = new float[3];
        Color.colorToHSV(base, q);
        float s = q[1] < 0.12f ? q[1] : Math.max(0.38f, Math.min(0.8f, q[1]));
        int top, bottom;
        if (Palette.dark) { top = hsv(q[0], s * 0.85f, 0.34f); bottom = hsv(q[0], s, 0.12f); }
        else { float v = Math.min(q[2], 0.8f); top = hsv(q[0], s * 0.62f, Math.min(1f, v * 1.18f)); bottom = hsv(q[0], s, v * 0.7f); }
        p.setShader(new LinearGradient(0, 0, w * 0.35f, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    /** Seconds for the ribbon's motion; still in Duo Lite. */
    static float time() { return ShelfView.lite ? 3f : (SystemClock.uptimeMillis() % 3_600_000L) / 1000f; }

    /** Many fine lines a hair apart, twisting slowly around {@code cy}: a ribbon of light. */
    static void ribbon(Canvas c, Paint p, Path path, float w, float h, float u, float cy, float amp0) {
        float t = time();
        // a soft glow under the lines
        path.reset();
        for (float x = 0; x <= w + 10 * u; x += 12 * u) {
            float y = cy + amp0 * (float) Math.sin(x / w * Math.PI * 1.5 + t * 0.29) - 26 * u;
            if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        for (float x = w + 10 * u; x >= 0; x -= 12 * u)
            path.lineTo(x, cy + amp0 * (float) Math.sin(x / w * Math.PI * 1.5 + t * 0.29 + 0.5) + 30 * u);
        path.close();
        p.setColor(0xFFFFFFFF);
        p.setAlpha(Palette.dark ? 10 : 16);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f * u);
        for (int j = 0; j < 18; j++) {
            path.reset();
            float amp = amp0 * (0.75f + 0.25f * (float) Math.sin(j * 0.35 + t * 0.4));
            float ph = t * 0.29f + j * 0.03f, spread = (j - 9) * 2.2f * u;
            for (float x = 0; x <= w + 10 * u; x += 12 * u) {
                float y = cy + amp * (float) Math.sin(x / w * Math.PI * 1.5 + ph) + spread * (float) Math.sin(x / w * Math.PI * 2.2 + t * 0.17);
                if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            p.setAlpha((Palette.dark ? 26 : 40) - Math.abs(j - 9) * 2);
            c.drawPath(path, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
    }

    /**
     * The cross menu's own white icon for a tool or list ("search", "toolbox" …), drawn for this menu in one
     * style; null when there is none (the coloured icon is then turned white) or the icons are in colour.
     */
    static android.graphics.Bitmap icon(String id) {
        if (!ShelfView.crossWhite || id == null) return null;
        switch (id) {
            case "custom": id = "favorites"; break;
            case "gear": id = "settings"; break;
            default: break;
        }
        return Theme.asset("xmb/" + id + ".png");
    }

    /**
     * The cross menu's own white icon for a platform; null for none or colour icons. A console keeps a picture the
     * player chose for it; genre folders (whose own pictures are made in one go by AI) take the white set, so the
     * menu stays one family; "original colours" shows those pictures again.
     */
    static android.graphics.Bitmap icon(Library.Platform p) {
        if (!ShelfView.crossWhite || p == null) return null;
        boolean genre = p.name.startsWith("genre-");
        if (!genre && Theme.isCustom(p.name, Theme.CONSOLE)) return null;
        return Theme.asset("xmb/" + (genre ? p.name : p.type()) + ".png");
    }

    private static ColorFilter white;

    /** Every icon turned to soft white porcelain, its own shading kept as light grey: one family. */
    static ColorFilter white() {
        if (white == null) {
            float k = 0.42f;
            white = new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                    0.299f * k, 0.587f * k, 0.114f * k, 0, 150,
                    0.299f * k, 0.587f * k, 0.114f * k, 0, 152,
                    0.299f * k, 0.587f * k, 0.114f * k, 0, 158,
                    0, 0, 0, 1, 0}));
        }
        return white;
    }

    /** {@code d} drawn white (when the cross menu's icons are white). */
    static Drawable whiten(Drawable d) {
        if (!ShelfView.crossWhite) return d;
        return new Drawable() {
            private final Paint lp = new Paint();
            { lp.setColorFilter(white()); }

            @Override public void draw(Canvas c) {
                d.setBounds(getBounds());
                int save = c.saveLayer(getBounds().left, getBounds().top, getBounds().right, getBounds().bottom, lp);
                d.draw(c);
                c.restoreToCount(save);
            }
            @Override public int getIntrinsicWidth() { return d.getIntrinsicWidth(); }
            @Override public int getIntrinsicHeight() { return d.getIntrinsicHeight(); }
            @Override public void setAlpha(int a) { d.setAlpha(a); }
            @Override public void setColorFilter(ColorFilter cf) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }
}
