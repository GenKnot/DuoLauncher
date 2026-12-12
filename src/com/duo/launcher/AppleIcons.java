package com.duo.launcher;

import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * App icons in Apple's manner, drawn rather than painted, for the glass style's dock: a rounded square in its own
 * colour, top lit, with one simple white symbol and a thin bright rim. In dark mode the square goes near black and the
 * symbol takes the colour, as Apple's dark icons do. Drawn at any size, so they stay sharp and always match.
 */
final class AppleIcons {
    private AppleIcons() {}

    /** Top and bottom colour of each icon. */
    private static int[] colours(String id) {
        switch (id) {
            case "search": return new int[]{0xFF5AC8FA, 0xFF0A6CFF};
            case "stats": return new int[]{0xFF5EE07A, 0xFF1F9E46};
            case "storage": return new int[]{0xFFFFC145, 0xFFFF7E0A};
            case "random": return new int[]{0xFFFF7A95, 0xFFE5244F};
            case "settings": return new int[]{0xFFDCDDE2, 0xFF8A8C94};
            case "desktop": return new int[]{0xFF9C9AFF, 0xFF5A52E0};
            case "add": return new int[]{0xFF4FE3D2, 0xFF0FA79A};
            case "recent": return new int[]{0xFFFFA43D, 0xFFFF5F1F};
            case "continue": return new int[]{0xFFFF6B8A, 0xFFD81E5B};
            default: return null;
        }
    }

    static boolean has(String id) { return id != null && colours(id) != null; }

    /** The player's own picture for a tool, set on a plain rounded square so it sits among the drawn icons. */
    static void drawPicture(Canvas c, Paint p, android.graphics.Bitmap b, RectF r, boolean dark) {
        float s = r.width(), rad = s * 0.235f;
        if (s < 2) return;   // nothing to draw at no size (a gradient of radius 0 throws on Android 13)
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
        p.setColor(dark ? 0xFF2C2C30 : 0xFFF7F8FC);
        p.setShadowLayer(s * 0.07f, 0, s * 0.035f, dark ? 0x66000000 : 0x38202040);
        c.drawRoundRect(r, rad, rad, p);
        p.clearShadowLayer();
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, dark ? 0xFF3A3A3E : 0xFFFFFFFF, dark ? 0xFF1C1C1F : 0xFFE6E9F2, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        if (b != null) {
            float k = Math.min(s * 0.78f / b.getWidth(), s * 0.78f / b.getHeight()), w = b.getWidth() * k, h = b.getHeight() * k;
            p.setFilterBitmap(true);
            c.drawBitmap(b, null, new RectF(r.centerX() - w / 2, r.centerY() - h / 2, r.centerX() + w / 2, r.centerY() + h / 2), p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, s * 0.014f));
        q.set(r);
        q.inset(s * 0.007f, s * 0.007f);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{dark ? 0x80FFFFFF : 0xC0FFFFFF, 0x10FFFFFF, dark ? 0x30FFFFFF : 0x60FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(q, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    private static final Path path = new Path(), hole = new Path();
    private static final RectF q = new RectF();

    /** The icon filling {@code r} (a square). */
    static void draw(Canvas c, Paint p, String id, RectF r, boolean dark) {
        int[] col = colours(id);
        if (col == null) return;
        float s = r.width(), rad = s * 0.235f;
        if (s < 2) return;   // nothing to draw at no size (a gradient of radius 0 throws on Android 13)
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
        // a soft shadow beneath, then the square, lit from the top
        p.setColor(dark ? 0xFF1C1C1E : col[1]);
        p.setShadowLayer(s * 0.07f, 0, s * 0.035f, dark ? 0x66000000 : 0x38202040);
        c.drawRoundRect(r, rad, rad, p);
        p.clearShadowLayer();
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, dark ? 0xFF3A3A3E : col[0], dark ? 0xFF1C1C1F : col[1], Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        // a sheen over the upper half, as glass catches the light
        c.save();
        path.reset();
        path.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        p.setShader(new RadialGradient(r.centerX(), r.top, s * 0.75f, new int[]{dark ? 0x22FFFFFF : 0x55FFFFFF, 0x00FFFFFF},
                null, Shader.TileMode.CLAMP));
        c.drawOval(r.left - s * 0.3f, r.top - s * 0.55f, r.right + s * 0.3f, r.top + s * 0.55f, p);
        c.restore();
        // the symbol: white with a slight shadow, or in the icon's colour on the dark square
        if (dark) p.setShader(new LinearGradient(0, r.top + s * 0.2f, 0, r.bottom - s * 0.2f, col[0], col[1], Shader.TileMode.CLAMP));
        else p.setShader(new LinearGradient(0, r.top + s * 0.2f, 0, r.bottom - s * 0.2f, 0xFFFFFFFF, 0xFFEEF2FA, Shader.TileMode.CLAMP));
        p.setShadowLayer(s * 0.025f, 0, s * 0.015f, dark ? 0x40000000 : 0x40102040);
        symbol(c, p, id, r.centerX(), r.centerY(), s, dark ? 0xFF2A2A2E : col[1]);
        p.clearShadowLayer();
        p.setShader(null);
        // a thin rim, bright at the upper left, catching a little light again at the lower right
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, s * 0.014f));
        q.set(r);
        q.inset(s * 0.007f, s * 0.007f);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{dark ? 0x80FFFFFF : 0xC0FFFFFF, 0x10FFFFFF, dark ? 0x30FFFFFF : 0x60FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(q, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setPathEffect(null);
    }

    /** The white (or coloured) symbol, about half the icon across; {@code cut} is the colour of marks cut into it. */
    private static void symbol(Canvas c, Paint p, String id, float cx, float cy, float s, int cut) {
        switch (id) {
            case "search": {
                float w = s * 0.085f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w);
                p.setStrokeCap(Paint.Cap.ROUND);
                float ox = cx - s * 0.05f, oy = cy - s * 0.05f, cr = s * 0.17f;
                c.drawCircle(ox, oy, cr, p);
                float d = cr * 0.7071f;
                c.drawLine(ox + d + w * 0.3f, oy + d + w * 0.3f, cx + s * 0.22f, cy + s * 0.22f, p);
                p.setStrokeCap(Paint.Cap.BUTT);
                p.setStyle(Paint.Style.FILL);
                break;
            }
            case "stats": {
                float bw = s * 0.12f, gap = s * 0.055f, base = cy + s * 0.23f, x = cx - bw * 1.5f - gap;
                float[] hs = {0.2f, 0.32f, 0.46f};
                for (int i = 0; i < 3; i++) {
                    float l = x + i * (bw + gap);
                    c.drawRoundRect(l, base - s * hs[i], l + bw, base, bw * 0.4f, bw * 0.4f, p);
                }
                break;
            }
            case "storage": {
                // a stack of disks: a cylinder with two bands cut into it
                float w = s * 0.25f, top = cy - s * 0.2f, bot = cy + s * 0.2f, eh = s * 0.085f;
                path.reset();
                path.addRect(cx - w, top, cx + w, bot, Path.Direction.CW);
                path.addOval(cx - w, bot - eh, cx + w, bot + eh, Path.Direction.CW);
                path.addOval(cx - w, top - eh, cx + w, top + eh, Path.Direction.CW);
                c.drawPath(path, p);
                Shader sh = p.getShader();
                p.setShader(null);
                p.clearShadowLayer();
                p.setColor(cut);
                p.setAlpha(110);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(s * 0.028f);
                for (float y : new float[]{top + (bot - top) / 3f, top + (bot - top) * 2f / 3f})
                    c.drawArc(cx - w, y - eh, cx + w, y + eh, 0, 180, false, p);
                c.drawOval(cx - w * 0.97f, top - eh * 0.9f, cx + w * 0.97f, top + eh * 0.9f, p);
                p.setStyle(Paint.Style.FILL);
                p.setAlpha(255);
                p.setShader(sh);
                break;
            }
            case "random": {
                // a die, turned a little, with five pips
                float h = s * 0.25f;
                c.save();
                c.rotate(-12, cx, cy);
                c.drawRoundRect(cx - h, cy - h, cx + h, cy + h, h * 0.36f, h * 0.36f, p);
                Shader sh = p.getShader();
                p.setShader(null);
                p.clearShadowLayer();
                p.setColor(cut);
                float pr = h * 0.15f, o = h * 0.5f;
                c.drawCircle(cx, cy, pr, p);
                c.drawCircle(cx - o, cy - o, pr, p);
                c.drawCircle(cx + o, cy - o, pr, p);
                c.drawCircle(cx - o, cy + o, pr, p);
                c.drawCircle(cx + o, cy + o, pr, p);
                p.setShader(sh);
                c.restore();
                break;
            }
            case "settings": {
                // a gear: eight broad teeth round a hole, as on Apple's Settings icon
                int teeth = 8;
                float ro = s * 0.32f, ri = s * 0.235f;
                path.reset();
                for (int i = 0; i < teeth; i++) {
                    double a0 = Math.PI * 2 * i / teeth, step = Math.PI * 2 / teeth;
                    double[] as = {a0 - step * 0.5, a0 - step * 0.3, a0 - step * 0.19, a0 + step * 0.19, a0 + step * 0.3};
                    float[] rs = {ri, ri, ro, ro, ri};
                    for (int k = 0; k < as.length; k++) {
                        float x = cx + (float) Math.cos(as[k]) * rs[k], y = cy + (float) Math.sin(as[k]) * rs[k];
                        if (i == 0 && k == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                }
                path.close();
                p.setPathEffect(new CornerPathEffect(s * 0.012f));
                c.drawPath(path, p);
                p.setPathEffect(null);
                Shader sh = p.getShader();
                p.setShader(null);
                p.clearShadowLayer();
                p.setColor(cut);
                c.drawCircle(cx, cy, s * 0.11f, p);
                p.setShader(sh);
                break;
            }
            case "desktop": {
                float b = s * 0.17f, g = s * 0.06f, rr = b * 0.3f;
                for (int i = 0; i < 4; i++) {
                    float l = cx - b - g / 2 + (i % 2) * (b + g), t = cy - b - g / 2 + (i / 2) * (b + g);
                    c.drawRoundRect(l, t, l + b, t + b, rr, rr, p);
                }
                break;
            }
            case "add": {
                // a folder with a plus cut into it
                float w = s * 0.27f, top = cy - s * 0.13f, bot = cy + s * 0.22f, rr = s * 0.045f;
                path.reset();
                path.addRoundRect(cx - w, top - s * 0.08f, cx - w + s * 0.22f, top + s * 0.06f, rr, rr, Path.Direction.CW);
                path.addRoundRect(cx - w, top, cx + w, bot, rr, rr, Path.Direction.CW);
                c.drawPath(path, p);
                Shader sh = p.getShader();
                p.setShader(null);
                p.clearShadowLayer();
                p.setColor(cut);
                float pc = (top + bot) / 2 + s * 0.01f, pl = s * 0.09f, pw = s * 0.045f;
                c.drawRoundRect(cx - pl, pc - pw / 2, cx + pl, pc + pw / 2, pw / 2, pw / 2, p);
                c.drawRoundRect(cx - pw / 2, pc - pl, cx + pw / 2, pc + pl, pw / 2, pw / 2, p);
                p.setShader(sh);
                break;
            }
            case "recent": {
                float w = s * 0.075f, cr = s * 0.25f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w);
                p.setStrokeCap(Paint.Cap.ROUND);
                c.drawCircle(cx, cy, cr, p);
                c.drawLine(cx, cy, cx, cy - cr * 0.6f, p);
                c.drawLine(cx, cy, cx + cr * 0.45f, cy + cr * 0.2f, p);
                p.setStrokeCap(Paint.Cap.BUTT);
                p.setStyle(Paint.Style.FILL);
                break;
            }
            case "continue": {
                float h = s * 0.24f;
                path.reset();
                path.moveTo(cx - h * 0.75f, cy - h);
                path.lineTo(cx + h, cy);
                path.lineTo(cx - h * 0.75f, cy + h);
                path.close();
                p.setPathEffect(new CornerPathEffect(s * 0.05f));
                c.drawPath(path, p);
                p.setPathEffect(null);
                break;
            }
        }
    }
}
