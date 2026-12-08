package com.duo.launcher;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Home style "handheld": a clean white (or graphite) home like a handheld console's own, the chosen picture alone in
 * the middle of the upper screen, broad S-shaped ribbons drifting slowly behind it.
 */
final class HandheldLook {
    private HandheldLook() { }

    static final int TEAL = 0xFF2EC4B6;
    /** The ribbons' colour as drawn last, moving toward the chosen platform's. */
    private static int shown;

    static int ink() { return Palette.dark ? 0xFFF1F3F5 : 0xFF2B2F33; }
    static int ink2() { return Palette.dark ? 0xFFA9B1B8 : 0xFF7A828A; }

    /** The backdrop: a soft vertical shade, and (upper screen) the ribbons in the platform's colour. */
    static void backdrop(Canvas c, Paint p, Path path, float w, float h, float t, int tint, float u, boolean ribbons) {
        int top = Palette.dark ? 0xFF2A2F35 : 0xFFFBFCFD, bottom = Palette.dark ? 0xFF1C2025 : 0xFFEDF1F4;
        p.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        if (!ribbons) return;
        int target = tint == 0 || !ShelfView.pagesTint ? TEAL : tint;
        // the ribbons take a new platform's colour over a few frames rather than all at once
        shown = shown == 0 ? target : CrossLook.toward(shown, target, 0.12f);
        int col = shown;
        float s = h / 360f;
        for (int k = 0; k < 4; k++) {
            int rc = k % 2 == 1 ? (Palette.dark ? 0xFFFFFFFF : 0xFF9FB0BE) : col;
            float a = Palette.dark ? 0.10f + k * 0.025f : 0.13f + k * 0.03f;
            float th = (22 + k * 10) * s;
            path.reset();
            float step = 8 * u;
            for (float x = 0; x <= w + step; x += step) {
                float y = sy(x, w, h, t, k);
                if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            for (float x = w + step; x >= -step; x -= step) {
                float y = sy(x, w, h, t, k + 0.35f) + th * (0.6f + 0.4f * (float) Math.sin(x / w * 3 + t * 0.3f + k));
                path.lineTo(x, y);
            }
            path.close();
            p.setShader(new LinearGradient(0, 0, 0, h, alpha(rc, a * 1.4f), alpha(rc, a * 0.3f), Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            // a fine bright line along the ribbon's upper edge
            path.reset();
            for (float x = 0; x <= w + step; x += step) {
                float y = sy(x, w, h, t, k);
                if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * u);
            p.setColor(alpha(rc, a * 1.6f));
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** The upper edge of ribbon {@code k}: one long S across the screen, both bends drifting at their own pace. */
    private static float sy(float x, float w, float h, float t, float k) {
        double q = x / w;
        return h * (0.62f - 0.02f * k) + (float) Math.sin(q * Math.PI * 1.6 + t * 0.35 + k * 0.5) * h * (0.13f + 0.02f * k)
                + (float) Math.sin(q * Math.PI * 0.7 - t * 0.22 + k) * h * 0.05f;
    }

    private static int alpha(int color, float a) {
        return (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24) | (color & 0x00FFFFFF);
    }

    /** A round white stand under a platform's picture, with its shadow on the floor. */
    static void pedestal(Canvas c, Paint p, RectF pic, float u) {
        // a gradient's radius must be above zero: a stand with no room is not drawn
        if (pic.width() < 2 || pic.height() < 2) return;
        float cx = pic.centerX(), rw = Math.min(pic.width(), pic.height()) * 0.5f, rh = rw * 0.16f, top = pic.bottom - rh * 1.3f, depth = 26 * u;
        // shadow
        p.setShader(new RadialGradient(cx, top + depth + rh, rw * 1.15f, Palette.dark ? 0x66000000 : 0x26203040, 0x00000000, Shader.TileMode.CLAMP));
        c.save();
        c.scale(1f, 0.2f, cx, top + depth + rh);
        c.drawCircle(cx, top + depth + rh, rw * 1.15f, p);
        c.restore();
        p.setShader(null);
        // the side of the disc
        RectF r = new RectF(cx - rw, top - rh + depth, cx + rw, top + rh + depth);
        p.setColor(Palette.dark ? 0xFF3A4048 : 0xFFDCE2E8);
        c.drawOval(r, p);
        c.drawRect(cx - rw, top, cx + rw, top + depth, p);
        // its top, lit from above
        r.set(cx - rw, top - rh, cx + rw, top + rh);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, Palette.dark ? 0xFF4C535C : 0xFFFFFFFF, Palette.dark ? 0xFF40464E : 0xFFF0F3F6, Shader.TileMode.CLAMP));
        c.drawOval(r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * u);
        p.setColor(Palette.dark ? 0x33FFFFFF : 0x14000000);
        c.drawOval(r, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** The edge round a bottom-screen tile. */
    static int frame() { return Palette.dark ? 0xFF353B42 : 0xFFFFFFFF; }

    /** The face of a bottom-screen tile: plain white (graphite in dark mode), a breath darker towards the bottom. */
    static void tileFill(Canvas c, Paint p, RectF r, float rad) {
        int top = Palette.dark ? 0xFF3C424A : 0xFFFFFFFF, bottom = Palette.dark ? 0xFF32373E : 0xFFF1F4F7;
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
    }

    /** The light card a cover sits in: a thin edge and a soft shadow. */
    static void card(Canvas c, Paint p, RectF r, float rad, float u) {
        p.setShadowLayer(18 * u, 0, 6 * u, Palette.dark ? 0x66000000 : 0x22203040);
        p.setColor(Palette.dark ? 0xFF3A4047 : 0xFFFFFFFF);
        c.drawRoundRect(r, rad, rad, p);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * u);
        p.setColor(Palette.dark ? 0xFF4A525B : 0xFFD9DEE3);
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
    }
}
