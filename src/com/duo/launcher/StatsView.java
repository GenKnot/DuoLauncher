package com.duo.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import static com.duo.launcher.I18n.S;
import static com.duo.launcher.I18n.t;

/** Upper screen for the statistics tile: total play time, the last seven days, platforms and top games. */
final class StatsView extends View {

    static final class Stats {
        long total;
        final long[] week = new long[7];          // oldest first, today last
        final String[] weekLabels = new String[7];
        final List<String> platformNames = new ArrayList<>();
        final List<Long> platformTimes = new ArrayList<>();
        final List<Integer> platformColors = new ArrayList<>();
        final List<Library.Game> top = new ArrayList<>();
        final List<Long> topTimes = new ArrayList<>();
        /** Set for one game's play history (Y → Game info): the page then shows that game only. */
        Library.Game game;
        final long[] month = new long[30];        // oldest first, today last
        final String[] monthLabels = new String[30];
        int plays;
        long longest;
        String last;
        /** Set for a play report: the page of it shown. */
        PlayReport report;
        int page;
    }

    private final Icons icons;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Rect src = new Rect();
    private final Path path = new Path();
    private Stats s;
    /** Cross menu home style: the colour to follow, drawn with the ribbon behind glass cards; 0 for the paper look. */
    int cross;
    /** The page's width in layout units (1920 on a 16:9 screen), and one column's width on the overview. */
    private float W = 1920, col = 830;

    private final ReportPainter painter;

    StatsView(Context c, Icons icons) {
        super(c);
        this.icons = icons;
        painter = new ReportPainter(g -> icons.tile(g, this::invalidate));
        setVisibility(GONE);
    }

    void set(Stats stats) {
        s = stats;
        invalidate();
    }

    static String duration(long ms) {
        long min = ms / 60_000;
        return min >= 60 ? I18n.f(S.PLAYED_HM, min / 60, min % 60) : I18n.f(S.PLAYED_M, min);
    }

    /** A length of time without the "Played" words; under a minute reads "< 1 min" rather than "0 min". */
    static String span(long ms) {
        String one = duration(Math.max(ms, 60_000)).replaceFirst("^\\D+", "");
        return ms > 0 && ms < 60_000 ? "< " + one : one;
    }

    private void text(Canvas c, String str, float x, float y, float size, int color, boolean bold, Paint.Align a) {
        p.setTextSize(size * Palette.textScale);
        p.setColor(color);
        p.setTypeface(Theme.font(bold));
        p.setTextAlign(a);
        c.drawText(str, x, y, p);
    }

    private String fit(String str, float maxW, float size) {
        p.setTextSize(size * Palette.textScale);
        if (p.measureText(str) <= maxW) return str;
        while (str.length() > 1 && p.measureText(str + "…") > maxW) str = str.substring(0, str.length() - 1);
        return str + "…";
    }

    private void card(Canvas c, RectF r, int color, float u) {
        if (cross != 0) {
            // glass over the colour, like the cross menu's panels: a faint fill and a thin light edge
            p.setColor(Palette.dark ? 0x26FFFFFF : 0x2EFFFFFF);
            c.drawRoundRect(r, 28 * u, 28 * u, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * u);
            p.setColor(0x4DFFFFFF);
            c.drawRoundRect(r, 28 * u, 28 * u, p);
            p.setStyle(Paint.Style.FILL);
            return;
        }
        if (look == GLASS) { WiiLook.pane(c, p, r, 36 * u, u); return; }
        if (look == HANDHELD) { HandheldLook.card(c, p, r, 30 * u, u); return; }
        p.setColor(color);
        p.setShadowLayer(24 * u, 0, 6 * u, Palette.dark ? 0x66000000 : 0x22304060);
        c.drawRoundRect(r, 32 * u, 32 * u, p);
        p.clearShadowLayer();
    }

    /** One game's play history: the game and its total, the last 30 days, and three numbers. */
    private void drawGame(Canvas c, float u, int title, int sub, int accent, int card) {
        Library.Game g = s.game;
        // header: cover, title, console and the total
        r.set(100 * u, 90 * u, (W - 100) * u, 320 * u);
        card(c, r, card, u);
        RectF ic = new RectF(r.left + 36 * u, r.top + 30 * u, r.left + 36 * u + 170 * u, r.top + 200 * u);
        Bitmap b = icons.tile(g, this::invalidate);
        c.save();
        path.reset();
        path.addRoundRect(ic, 22 * u, 22 * u, Path.Direction.CW);
        c.clipPath(path);
        if (b != null) {
            src.set(0, 0, b.getWidth(), b.getHeight());
            c.drawBitmap(b, src, ic, p);
        } else {
            p.setColor(Palette.cardSoft());
            c.drawRect(ic, p);
        }
        c.restore();
        float tx = ic.right + 40 * u, maxW = r.right - tx - 40 * u;
        text(c, fit(g.title, maxW, 50 * u), tx, r.top + 86 * u, 50 * u, title, true, Paint.Align.LEFT);
        text(c, fit(g.platform.title(), maxW, 28 * u), tx, r.top + 132 * u, 28 * u, sub, false, Paint.Align.LEFT);
        text(c, s.total > 0 ? span(s.total) : t(S.NO_PLAY_YET), tx, r.top + 196 * u, 44 * u, accent, true, Paint.Align.LEFT);

        // the last 30 days: one bar a day, today in the accent colour
        r.set(100 * u, 350 * u, (W - 100) * u, 750 * u);
        card(c, r, card, u);
        text(c, t(S.LAST_30_DAYS), r.left + 36 * u, r.top + 62 * u, 32 * u, title, true, Paint.Align.LEFT);
        long max = 1;
        for (long v : s.month) max = Math.max(max, v);
        float gap = 12 * u, bw = (r.width() - 72 * u - 29 * gap) / 30, base = r.bottom - 70 * u, top = r.top + 110 * u;
        for (int i = 0; i < 30; i++) {
            float x = r.left + 36 * u + i * (bw + gap), bh = (base - top) * s.month[i] / max;
            RectF bar = new RectF(x, base - Math.max(bh, 6 * u), x + bw, base);
            p.setColor(i == 29 ? accent : s.month[i] > 0 ? (accent & 0x00FFFFFF) | 0x99000000 : (accent & 0x00FFFFFF) | 0x26000000);
            c.drawRoundRect(bar, 8 * u, 8 * u, p);
            // a date under every seventh bar, counted back from today
            if ((29 - i) % 7 == 0) text(c, s.monthLabels[i], x + bw / 2, base + 46 * u, 24 * u, sub, i == 29, Paint.Align.CENTER);
        }

        // three numbers
        String[][] cells = {{t(S.TIMES_PLAYED), String.valueOf(s.plays)},
                {t(S.LONGEST_SESSION), s.longest > 0 ? span(s.longest) : "–"},
                {t(S.LAST_TIME), s.last}};
        float cw = ((W - 200) * u - 2 * 30 * u) / 3;
        for (int i = 0; i < 3; i++) {
            float x = 100 * u + i * (cw + 30 * u);
            r.set(x, 780 * u, x + cw, 990 * u);
            card(c, r, card, u);
            text(c, fit(cells[i][0], cw - 72 * u, 28 * u), r.left + 36 * u, r.top + 70 * u, 28 * u, sub, false, Paint.Align.LEFT);
            text(c, fit(cells[i][1], cw - 72 * u, 46 * u), r.left + 36 * u, r.top + 150 * u, 46 * u, title, true, Paint.Align.LEFT);
        }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        // laid out on a canvas 1080 high and as wide as the screen's shape allows: on a 4:3 screen the words and
        // cards grow (up to a quarter) and the columns narrow, so the page fills it instead of a 16:9 strip
        float u = Math.min(h / 1080f, w / 1920f * 1.25f);
        W = w / u;
        col = (W - 200 - 60) / 2;
        float oy = Math.max(0, (h - 1080 * u) / 2);
        if (cross != 0) { drawCross(c, w, h, u, oy); return; }
        look = ShelfView.handheld ? HANDHELD : ShelfView.pages ? GLASS : PAPER;
        painter.look = look;
        if (look != PAPER) { drawStyled(c, w, h, u, oy); return; }
        int paper = Palette.backdropPaper(), ink = Palette.backdropInk();
        c.drawColor(paper);
        // the same kind of line-art backdrop as the other pages, in the theme's paper and ink colours
        Bitmap bg = Theme.toolBackground("stats");
        if (bg == null) bg = Theme.toolBackground("recent");
        if (bg != null) {
            float k = Math.max(w / bg.getWidth(), h / bg.getHeight());
            float dw = bg.getWidth() * k, dh = bg.getHeight() * k;
            r.set((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2);
            src.set(0, 0, bg.getWidth(), bg.getHeight());
            boolean plain = !Theme.isTintable(bg) || paper == 0xFFFFFFFF && ink == 0xFF000000;
            p.setColorFilter(plain ? null : BackdropView.duotone(paper, ink));
            p.setAlpha(Palette.dark ? 150 : 120);   // a soft texture behind the cards, not a picture to look at
            c.drawBitmap(bg, src, r, p);
            p.setAlpha(255);
            p.setColorFilter(null);
        }
        if (s == null) return;
        int title = Palette.topTitle(), sub = Palette.topText(), accent = Palette.accent();
        int card = Palette.dark ? 0xEE1E2530 : 0xF5FFFFFF;
        if (s.report != null) { report(c, w); return; }
        c.save();
        c.translate(0, oy);
        drawPages(c, u, title, sub, accent, card);
        c.restore();
    }

    private static final int PAPER = 0, GLASS = 1, HANDHELD = 2;
    /** Which home style the page dresses in: Duo Launcher 1's paper, the glass of 2 and 3, or the handheld's. */
    private int look;

    /** Duo Launcher 2 and 3, and the handheld style: the same moving backdrop as their other upper pages, cards in their glass. */
    private void drawStyled(Canvas c, float w, float h, float u, float oy) {
        float t = ShelfView.lite ? 0 : android.os.SystemClock.uptimeMillis() / 1000f;
        if (look == HANDHELD) HandheldLook.backdrop(c, p, ribbon, w, h, t, 0, u, true);
        else WiiLook.backdrop(c, p, ribbon, w, h, t, 0, u, 22);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
        if (s != null && s.report != null) report(c, w);
        else if (s != null) {
            int title = look == HANDHELD ? HandheldLook.ink() : WiiLook.ink(), sub = look == HANDHELD ? HandheldLook.ink2() : WiiLook.ink2();
            int accent = look == HANDHELD ? Palette.accent() : WiiLook.accent();
            c.save();
            c.translate(0, oy);
            drawPages(c, u, title, sub, accent, 0);
            c.restore();
        }
        if (!ShelfView.lite) postInvalidateDelayed(33);
    }

    /** A report page is laid out 16:9; on a taller upper screen (4:3, as on the RG DS) it sits in the middle
     * instead of filling only the top. */
    private void report(Canvas c, float w) {
        float dy = Math.max(0, (getHeight() - w * 1080f / 1920f) / 2f);
        c.save();
        c.translate(0, dy);
        painter.draw(c, w, s.report, s.page);
        c.restore();
    }

    private int crossFrom;
    private final Path ribbon = new Path();

    /** Cross menu: its colour and moving ribbon of light, the same numbers on glass cards in white. */
    private void drawCross(Canvas c, float w, float h, float u, float oy) {
        int target = CrossLook.target(cross);
        crossFrom = ShelfView.lite ? target : CrossLook.toward(crossFrom, target, 0.12f);
        p.setColor(0xFF000000);   // the shader takes the paint's alpha: keep it opaque
        CrossLook.background(c, p, w, h, crossFrom);
        CrossLook.ribbon(c, p, ribbon, w, h, u * 1.4f, h * 0.68f, h * 0.11f);
        painter.look = 3;
        if (s != null && s.report != null) report(c, w);
        else if (s != null) { c.save(); c.translate(0, oy); drawPages(c, u, 0xFFFFFFFF, 0xC8FFFFFF, 0xFFFFFFFF, 0); c.restore(); }
        if (!ShelfView.lite) postInvalidateDelayed(crossFrom != target ? 16 : 50);
    }

    private void drawPages(Canvas c, float u, int title, int sub, int accent, int card) {
        if (s.game != null) { drawGame(c, u, title, sub, accent, card); return; }

        // header: title and the total, with the accent as a side stripe
        r.set(100 * u, 90 * u, (100 + col) * u, 320 * u);
        card(c, r, card, u);
        p.setColor(accent);
        c.drawRoundRect(new RectF(r.left + 36 * u, r.top + 44 * u, r.left + 46 * u, r.bottom - 44 * u), 5 * u, 5 * u, p);
        text(c, t(S.STATS), r.left + 76 * u, r.top + 90 * u, 52 * u, title, true, Paint.Align.LEFT);
        text(c, t(S.TOTAL_PLAYED), r.left + 78 * u, r.top + 140 * u, 28 * u, sub, false, Paint.Align.LEFT);
        text(c, s.total > 0 ? duration(s.total).replaceFirst("^\\D+", "") : t(S.NO_PLAY_YET), r.left + 76 * u, r.top + 200 * u, 50 * u, accent, true, Paint.Align.LEFT);

        // this week: seven bars
        r.set(100 * u, 350 * u, (100 + col) * u, 750 * u);
        card(c, r, card, u);
        text(c, t(S.THIS_WEEK), r.left + 36 * u, r.top + 62 * u, 32 * u, title, true, Paint.Align.LEFT);
        long max = 1;
        for (long v : s.week) max = Math.max(max, v);
        float bw = Math.min(64, (col - 72) / 7 * 0.72f) * u, gap = (r.width() - 72 * u - 7 * bw) / 6, base = r.bottom - 70 * u, top = r.top + 110 * u;
        for (int i = 0; i < 7; i++) {
            float x = r.left + 36 * u + i * (bw + gap), bh = (base - top) * s.week[i] / max;
            RectF bar = new RectF(x, base - Math.max(bh, 8 * u), x + bw, base);
            p.setColor(i == 6 ? accent : (accent & 0x00FFFFFF) | 0x88000000);
            c.drawRoundRect(bar, 14 * u, 14 * u, p);
            text(c, s.weekLabels[i], x + bw / 2, base + 46 * u, 26 * u, sub, i == 6, Paint.Align.CENTER);
        }

        // platforms: one stacked bar with a legend
        r.set(100 * u, 780 * u, (100 + col) * u, 990 * u);
        card(c, r, card, u);
        long sum = 0;
        for (long v : s.platformTimes) sum += v;
        float bx = r.left + 36 * u, bxEnd = r.right - 36 * u, by = r.top + 40 * u;
        if (sum > 0) {
            float x = bx;
            for (int i = 0; i < s.platformTimes.size(); i++) {
                float seg = (bxEnd - bx) * s.platformTimes.get(i) / sum;
                p.setColor(s.platformColors.get(i));
                c.drawRect(x, by, x + seg, by + 26 * u, p);
                x += seg;
            }
            float lx = bx, ly = by + 90 * u;
            for (int i = 0; i < Math.min(4, s.platformNames.size()); i++) {
                p.setColor(s.platformColors.get(i));
                c.drawCircle(lx + 10 * u, ly - 9 * u, 10 * u, p);
                String label = fit(s.platformNames.get(i), 160 * u, 24 * u) + " " + Math.round(100.0 * s.platformTimes.get(i) / sum) + "%";
                text(c, label, lx + 28 * u, ly, 24 * u, sub, false, Paint.Align.LEFT);
                lx += 28 * u + p.measureText(label) + 44 * u;
                if (lx > bxEnd - 120 * u) break;
            }
        }

        // most played
        r.set((W - 100 - col) * u, 90 * u, (W - 100) * u, 990 * u);
        card(c, r, card, u);
        text(c, t(S.TOP_GAMES), r.left + 40 * u, r.top + 70 * u, 34 * u, title, true, Paint.Align.LEFT);
        float rowH = 148 * u, y = r.top + 110 * u;
        if (s.top.isEmpty()) text(c, t(S.NO_PLAY_YET), r.centerX(), r.centerY(), 30 * u, sub, false, Paint.Align.CENTER);
        for (int i = 0; i < s.top.size(); i++) {
            Library.Game g = s.top.get(i);
            RectF ic = new RectF(r.left + 40 * u, y, r.left + 40 * u + rowH - 24 * u, y + rowH - 24 * u);
            Bitmap b = icons.tile(g, this::invalidate);
            c.save();
            path.reset();
            path.addRoundRect(ic, 18 * u, 18 * u, Path.Direction.CW);
            c.clipPath(path);
            if (b != null) {
                src.set(0, 0, b.getWidth(), b.getHeight());
                c.drawBitmap(b, src, ic, p);
            } else {
                p.setColor(Palette.cardSoft());
                c.drawRect(ic, p);
            }
            c.restore();
            float tx = ic.right + 28 * u, maxW = r.right - tx - 40 * u;
            text(c, (i + 1) + "  " + fit(g.title, maxW - 40 * u, 32 * u), tx, y + 48 * u, 32 * u, title, true, Paint.Align.LEFT);
            text(c, g.platform.title() + "  ·  " + duration(s.topTimes.get(i)), tx, y + 94 * u, 25 * u, sub, false, Paint.Align.LEFT);
            y += rowH;
        }
    }
}
