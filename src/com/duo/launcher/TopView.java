package com.duo.launcher;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.duo.launcher.I18n.S;
import static com.duo.launcher.I18n.t;

/** Upper screen: platform showcase or the focused game's artwork, with a slow 3D tilt. */
final class TopView extends ViewGroup {
    private final Icons icons;
    private final ImageView bg;
    private final HeroView hero;
    private final View scrim;
    private final BackdropView dots;
    private final TextView title, desc, message;
    private final ChipsView chips, hints;
    private final StatusView status;
    private final SaverView saver;
    private final StatsView stats;
    private final VideoPane video;
    /** Cross menu: its colour and ribbon behind, and one line about what is shown. */
    private final CrossBg crossBg;
    private final TextView info;
    /** Cross menu: a dark fade over the lower part of a game's picture or video, under its name. */
    private final View shade;
    private int crossFollow;
    /** Channel pages: a quiet room with a floor; the chosen thing on a round stand, notes and games floating round it. */
    private final Plaza plaza;
    /** Channel pages, game page: what is drawn over the picture when it fills the screen (layout B). */
    private final View plazaFront;
    private boolean plazaGame;
    /** Channel pages, the game page's layout: 0 picture beside the text, 1 picture filling the screen, 2 cover in the middle. */
    static int gameLayout = 1;
    static final int GAME_SIDE = 0, GAME_POSTER = 1, GAME_CENTER = 2;
    /** The game page layout in use: the handheld style always has the cover in the middle. */
    static int layoutNow() { return ShelfView.handheld ? GAME_CENTER : gameLayout; }
    /** Set just before showPlatform: extra notes and games for the plaza (most played, last played). */
    private String[] plazaExtra;
    private List<Library.Game> plazaGames;
    private boolean crossGame;
    /** The game shown in the cross menu has a real backdrop (not just its box or icon). */
    private boolean crossArt;
    /** The game has a picture or a video for the PSP game page's frame (else only its logo or box is shown). */
    private boolean crossPic;
    /** The soft blur behind the upper screen; Android 12 (API 31) and later only, a plain picture before that. */
    private final Object blur = android.os.Build.VERSION.SDK_INT >= 31 ? RenderEffect.createBlurEffect(70, 70, Shader.TileMode.CLAMP) : null;

    private void blurBg(boolean on) {
        if (android.os.Build.VERSION.SDK_INT >= 31) bg.setRenderEffect(on ? (RenderEffect) blur : null);
    }
    /**
     * PSP style, from Settings: a game's video or picture fills the right of the upper screen and fades into the PSP
     * background and ribbon, its logo standing in for its name on the left (off: it fills the upper screen as before).
     */
    static boolean crossWindow = true;
    /** Where the game's picture is, in pixels (set when laid out). */
    private final RectF winR = new RectF();
    private CrossFade crossFade;
    /** The PSP style's game page with the logo shown in place of the name. */
    private boolean crossLogo() { return windowed() && hero.mode() == HeroView.LOGO; }
    private boolean windowed() { return crossGame && crossWindow; }
    private void windowRect(int w, int h, float u) {
        // the middle of the screen from the top down to the text; its sides and lower edge fade into the background
        // (see crossFade), and a logo stands on that faded lower edge
        winR.set(w * 0.12f, 0, w * 0.88f, Math.max(h * 0.4f, crossTextTop(h, u)));
    }

    /** Where the game's text (its name or the line about it) starts: at the bottom, or with only a logo, in the middle with it. */
    private int crossTextTop(int h, float u) {
        int gap = (int) (14 * u);
        int tot = (title.getVisibility() == VISIBLE ? title.getMeasuredHeight() + gap : 0) + info.getMeasuredHeight()
                + (desc.getVisibility() == VISIBLE ? gap + desc.getMeasuredHeight() : 0);
        int yy = h - (int) (64 * u) - tot;
        if (windowed() && crossLogo() && !crossPic) {
            // nothing to show but the logo: the logo with its text under it, together in the middle
            int lh = hero.getMeasuredHeight();
            yy = Math.min(yy, lh + Math.max((int) (70 * u), (h - lh - tot) / 2));
        }
        return yy;
    }

    /** Set from Settings: play a game's video snap after it stays selected for a moment. */
    static boolean videoEnabled = true;
    /** Duo Lite: no blurred artwork behind a game and no entrance animation. */
    static boolean lite;
    static android.content.SharedPreferences prefs;
    /** A line shown above a game's description, such as why the AI picked it. */
    static final java.util.Map<Library.Game, String> extra = new java.util.HashMap<>();

    /** Per game: auto (video when there is one and previews are on), logo, cover or video. */
    static String displayMode(Library.Game g) {
        return prefs == null ? "auto" : prefs.getString("show:" + g.key(), "auto");
    }

    static boolean wantsVideo(Library.Game g) {
        String m = displayMode(g);
        // not looked up yet: no video for now (the look-up runs in the background and shows the game again)
        return g.known("video") && g.asset("video") != null && (m.equals("video") || (m.equals("auto") && videoEnabled));
    }

    /** Forget what is shown, so the next show call redraws it (after a display change). */
    void reset() {
        stopVideo();
        shown = null;
    }

    /** While the AI chat covers this screen: no video previews (their sound would drown out the spoken reply). */
    private boolean quiet;

    void setQuiet(boolean q) {
        quiet = q;
        if (q) stopVideo();
    }

    private void stopVideo() {
        if (video == null) return;
        if (startVideo != null) removeCallbacks(startVideo);
        video.stop();
        hero.setAlpha(1f);
    }
    private Runnable startVideo;
    private Object shown;
    private boolean dark;
    private final Runnable tick = new Runnable() {
        @Override public void run() { status.invalidate(); postDelayed(this, 30_000); }
    };

    TopView(Context c, Icons icons) {
        super(c);
        this.icons = icons;

        plaza = new Plaza(c);
        plaza.setVisibility(GONE);
        plazaFront = new View(c) {
            @Override protected void onDraw(Canvas cv) {
                if (plaza.getVisibility() == VISIBLE && plazaGame && layoutNow() == GAME_POSTER) plaza.drawFront(cv);
            }
        };
        crossBg = new CrossBg(c);
        crossBg.setVisibility(GONE);
        crossFade = new CrossFade(c);
        crossFade.setVisibility(GONE);
        shade = new View(c) {
            final Paint p = new Paint();
            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight();
                p.setShader(new LinearGradient(0, h * 0.35f, 0, h, 0x00000000, 0xE0000000, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, p);
                p.setShader(new LinearGradient(0, 0, 0, h * 0.18f, 0x66000000, 0x00000000, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h * 0.18f, p);
            }
        };
        shade.setVisibility(GONE);
        dots = new BackdropView(c);
        bg = new ImageView(c);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        blurBg(true);
        scrim = new View(c) {
            final Paint p = new Paint();
            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight();
                if (w < 2 || h < 2) return;  // a gradient's radius must be above zero
                p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0x55000000, 0x33000000, 0xDD000000},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, p);
                p.setShader(new RadialGradient(w / 2, h / 2, w * 0.75f, 0x00000000, 0x88000000, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, p);
            }
        };
        hero = new HeroView(c);
        title = text(c, Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        desc = text(c, Typeface.NORMAL);
        desc.setMaxLines(2);
        desc.setEllipsize(TextUtils.TruncateAt.END);
        desc.setLineSpacing(0, 1.15f);
        message = text(c, Typeface.NORMAL);
        info = text(c, Typeface.NORMAL);
        info.setMaxLines(1);
        info.setEllipsize(TextUtils.TruncateAt.END);
        info.setVisibility(GONE);
        chips = new ChipsView(c, false);
        hints = new ChipsView(c, true);
        hints.keys = true;
        status = new StatusView(c);
        status.onWidth = () -> { if (plaza != null) { plaza.invalidate(); plazaFront.invalidate(); } };
        saver = new SaverView(c);
        stats = new StatsView(c, icons);
        video = new VideoPane(c);
        // the box or logo fades out while the video plays over it; a logo standing in for the name stays
        video.setCallbacks(() -> { if (!crossLogo()) hero.animate().alpha(0f).setDuration(450).start(); },
                () -> hero.animate().alpha(1f).setDuration(250).start());
        hero.onMode = () -> {
            if (!windowed()) return;
            title.setVisibility(hero.mode() == HeroView.LOGO ? GONE : VISIBLE);
            hero.setVisibility(crossArt && hero.mode() != HeroView.LOGO ? GONE : VISIBLE);
            // a logo standing in for the name stays; anything else keeps the fade a playing video gave it
            if (crossLogo()) { hero.animate().cancel(); hero.setAlpha(1f); }
            requestLayout();
        };
        for (View v : new View[]{plaza, crossBg, dots, bg, scrim, video, crossFade, hero, plazaFront, shade, title, chips, info, desc, hints, stats, status, message, saver}) addView(v);

        tilt = ObjectAnimator.ofFloat(hero, "rotationY", -10f, 10f);
        tilt.setDuration(4200);
        tilt.setRepeatCount(ValueAnimator.INFINITE);
        tilt.setRepeatMode(ValueAnimator.REVERSE);
        tilt.setInterpolator(new AccelerateDecelerateInterpolator());
        tilt.addUpdateListener(a -> { if (hero.mode() == HeroView.CARD) hero.invalidate(); });
        tilt.start();
        bob = ObjectAnimator.ofFloat(hero, "translationY", 0f, -12f);
        bob.setDuration(3000);
        bob.setRepeatCount(ValueAnimator.INFINITE);
        bob.setRepeatMode(ValueAnimator.REVERSE);
        bob.setInterpolator(new AccelerateDecelerateInterpolator());
        bob.start();
        applyMotion(true);
        setDark(false);
        showMessage(t(S.LOADING));
    }

    private static TextView text(Context c, int style) {
        TextView t = new TextView(c);
        t.setTypeface(Theme.font(style == Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        return t;
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); post(tick); }

    /** The clock and battery line is not redrawn while a game runs. */
    void pauseTick() { removeCallbacks(tick); applyMotion(false); }

    /** The hero's gentle tilt and bob: they run only while this screen is in front, and never in Duo Lite. */
    private ObjectAnimator tilt, bob;

    void applyMotion(boolean inFront) {
        boolean on = inFront && !lite;
        for (ObjectAnimator a : new ObjectAnimator[]{tilt, bob}) {
            if (a == null) continue;
            if (on) a.resume(); else a.pause();
        }
        if (!on && lite) { hero.setRotationY(0); hero.setTranslationY(0); }
        dots.invalidate();   // the backdrop's drifting dots start again, or draw once still
    }

    void resumeTick() { removeCallbacks(tick); post(tick); applyMotion(true); }
    @Override protected void onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow(); }

    // ---- layout on a 1920x1080 design canvas ----

    /** A full-screen view above everything else (the gamepad keyboard), or null. */
    private View overlay;

    void setOverlay(View v) {
        if (overlay != null) removeView(overlay);
        overlay = v;
        if (v != null) addView(v);
        requestLayout();
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
        setMeasuredDimension(w, h);
        float u = unit(w, h), ts = u * Palette.textScale;
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, 62 * ts);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_PX, 27 * ts);
        message.setTextSize(TypedValue.COMPLEX_UNIT_PX, 40 * ts);
        chips.setTextSize(27 * ts);
        hints.setTextSize(25 * ts);
        int ex = MeasureSpec.EXACTLY, at = MeasureSpec.AT_MOST;
        for (View v : new View[]{plaza, crossBg, shade, dots, bg, scrim, saver, stats}) v.measure(MeasureSpec.makeMeasureSpec(w, ex), MeasureSpec.makeMeasureSpec(h, ex));
        hero.measure(MeasureSpec.makeMeasureSpec((int) (1120 * u), ex), MeasureSpec.makeMeasureSpec((int) (560 * u), ex));
        if (!windowed()) {
            if (crossGame) video.measure(MeasureSpec.makeMeasureSpec(w, ex), MeasureSpec.makeMeasureSpec(h, ex));
            else video.measure(MeasureSpec.makeMeasureSpec((int) (1120 * u), ex), MeasureSpec.makeMeasureSpec((int) (560 * u), ex));
        }
        int textW = (int) (crossGame ? w - 220 * u : w - 300 * u);
        title.measure(MeasureSpec.makeMeasureSpec(textW, ex), MeasureSpec.makeMeasureSpec(h, at));
        desc.measure(MeasureSpec.makeMeasureSpec(crossGame ? textW : (int) (1240 * u), ex), MeasureSpec.makeMeasureSpec(h, at));
        info.setTextSize(TypedValue.COMPLEX_UNIT_PX, 30 * ts);
        info.measure(MeasureSpec.makeMeasureSpec(textW, ex), MeasureSpec.makeMeasureSpec(h, at));
        if (windowed()) {
            // the logo first (its height places the rest), then the picture above the text
            if (crossLogo()) {
                int lw = (int) (crossPic ? 760 * u : 1000 * u), lh = (int) (crossPic ? 300 * u : 440 * u);
                hero.measure(MeasureSpec.makeMeasureSpec(lw, ex), MeasureSpec.makeMeasureSpec(lh, ex));
            }
            windowRect(w, h, u);
            for (View v : new View[]{video, bg}) v.measure(MeasureSpec.makeMeasureSpec(Math.max(1, (int) winR.width()), ex), MeasureSpec.makeMeasureSpec(Math.max(1, (int) winR.height()), ex));
            crossFade.measure(MeasureSpec.makeMeasureSpec(w, ex), MeasureSpec.makeMeasureSpec(h, ex));
            if (!crossLogo()) hero.measure(MeasureSpec.makeMeasureSpec(Math.max(1, (int) (winR.width() * 0.7f)), ex), MeasureSpec.makeMeasureSpec(Math.max(1, (int) (winR.height() * 0.78f)), ex));
        }
        int mw = (int) (msgLayout == MSG_QR ? Math.min(960 * u, w * 0.5f) : msgLayout == MSG_TEXT ? Math.min(1400 * u, w - 80 * u) : w - 300 * u);
        if (msgLayout != MSG_LOGO) message.setTextSize(TypedValue.COMPLEX_UNIT_PX, 34 * ts);
        message.measure(MeasureSpec.makeMeasureSpec(mw, ex), MeasureSpec.makeMeasureSpec(msgLayout == MSG_TEXT ? h - (int) (220 * u) : h, at));
        chips.measure(MeasureSpec.makeMeasureSpec(w, ex), MeasureSpec.makeMeasureSpec(h, at));
        hints.measure(MeasureSpec.makeMeasureSpec(w, ex), MeasureSpec.makeMeasureSpec(h, at));
        status.measure(MeasureSpec.makeMeasureSpec((int) (420 * u), ex), MeasureSpec.makeMeasureSpec((int) (56 * u), ex));
        if (plaza.getVisibility() == VISIBLE) {
            plaza.frame(w, h, u);
            RectF f = plaza.inner;
            if (plazaGame) {
                int pw = layoutNow() == GAME_CENTER ? 0 : (int) f.width(), ph = layoutNow() == GAME_CENTER ? 0 : (int) f.height();
                for (View v : new View[]{bg, video, hero}) v.measure(MeasureSpec.makeMeasureSpec(pw, ex), MeasureSpec.makeMeasureSpec(ph, ex));
            } else hero.measure(MeasureSpec.makeMeasureSpec((int) f.width(), ex), MeasureSpec.makeMeasureSpec((int) f.height(), ex));
            status.measure(MeasureSpec.makeMeasureSpec((int) (520 * u), ex), MeasureSpec.makeMeasureSpec((int) (56 * u), ex));
        }
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        float u = unit(w, h);
        for (View v : new View[]{plaza, plazaFront, crossBg, shade, dots, bg, scrim, saver, stats}) v.layout(0, 0, w, h);
        if (overlay != null) {
            overlay.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
            overlay.layout(0, 0, w, h);
        }
        boolean hasDesc = desc.getVisibility() == VISIBLE && desc.getText().length() > 0;
        // a screen taller than 16:9 (4:3 on the RG DS, 5:3 on the RG DDS) shares the spare height above and below
        int hy = (int) ((hasDesc ? 96 : 120) * u + Math.max(0, (h - 1080 * u) / 2f));
        boolean qr = msgLayout == MSG_QR && message.getVisibility() == VISIBLE;
        // beside its explanation, the QR code's centre sits at a quarter of the width
        if (qr) place(hero, (int) (w * 0.25f - hero.getMeasuredWidth() / 2f), (h - hero.getMeasuredHeight()) / 2);
        else place(hero, (w - hero.getMeasuredWidth()) / 2, hy);
        place(video, (w - video.getMeasuredWidth()) / 2, hy);
        hero.setPivotX(hero.getMeasuredWidth() / 2f);
        hero.setPivotY(hero.getMeasuredHeight() / 2f);
        hero.setCameraDistance(9000 * getResources().getDisplayMetrics().density);
        int y = hy + hero.getMeasuredHeight() + (int) (34 * u);
        place(title, (w - title.getMeasuredWidth()) / 2, y);
        y += title.getMeasuredHeight() + (int) (22 * u);
        place(chips, 0, y);
        y += chips.getMeasuredHeight() + (int) (22 * u);
        place(desc, (w - desc.getMeasuredWidth()) / 2, y);
        // below the logo, so the two never overlap
        int my = Math.max((h - message.getMeasuredHeight()) / 2, hy + hero.getMeasuredHeight() + (int) (34 * u));
        if (qr) place(message, (int) (w * 0.47f), Math.max(0, (h - message.getMeasuredHeight()) / 2));
        else if (msgLayout == MSG_TEXT) place(message, (w - message.getMeasuredWidth()) / 2, Math.max(0, (h - message.getMeasuredHeight()) / 2));
        else place(message, (w - message.getMeasuredWidth()) / 2, Math.min(my, h - message.getMeasuredHeight() - (int) (40 * u)));
        place(status, w - status.getMeasuredWidth() - (int) (40 * u), (int) (26 * u));
        place(hints, -(int) (40 * u), h - hints.getMeasuredHeight() - (int) (30 * u));
        if (plaza.getVisibility() == VISIBLE) {
            RectF f = plaza.inner;
            if (plazaGame) for (View v : new View[]{bg, video}) place(v, (int) f.left, (int) f.top);
            place(hero, (int) f.left, (int) f.top);
            // the status view's right edge sits a pill's padding inside the pill's right end (W - 36)
            place(status, (int) (w - (36 + Plaza.STATUS_PAD + 6) * u) - status.getMeasuredWidth(), (int) (50 * u));
            return;
        }
        if (crossBg.getVisibility() != VISIBLE) return;
        if (crossGame) {
            // the game's picture or video fills the screen (or sits in its frame); its name and a line about it in the lower left
            crossFade.layout(0, 0, w, h);
            if (windowed()) {
                windowRect(w, h, u);
                for (View v : new View[]{video, bg}) place(v, (int) winR.left, (int) winR.top);
                if (!crossLogo()) place(hero, (int) (winR.centerX() - hero.getMeasuredWidth() / 2f), (int) (winR.centerY() - hero.getMeasuredHeight() / 2f));
            } else place(video, 0, 0);
            int x = (int) (110 * u), gap = (int) (14 * u);
            int bottom = h - (int) (64 * u), tot = (title.getVisibility() == VISIBLE ? title.getMeasuredHeight() + gap : 0) + info.getMeasuredHeight()
                    + (desc.getVisibility() == VISIBLE ? gap + desc.getMeasuredHeight() : 0);
            int yy = windowed() ? crossTextTop(h, u) : bottom - tot;
            // the logo stands in for the name, centred just above the text
            if (crossLogo()) place(hero, (w - hero.getMeasuredWidth()) / 2, yy - hero.getMeasuredHeight() + (int) (10 * u));
            place(title, x, yy);
            if (title.getVisibility() == VISIBLE) yy += title.getMeasuredHeight() + gap;
            place(info, x, yy);
            yy += info.getMeasuredHeight() + gap;
            place(desc, x, yy);
            if (hero.getVisibility() == VISIBLE && !windowed()) {
                // no backdrop of its own: the box or icon in the space above the text
                int top = (int) (40 * u), room = bottom - tot - top - (int) (24 * u);
                place(hero, (w - hero.getMeasuredWidth()) / 2, top + Math.max(0, (room - hero.getMeasuredHeight()) / 2));
            }
        } else {
            // a platform or tool: the big white icon, its name, one line under it
            place(info, (w - info.getMeasuredWidth()) / 2, chips.getTop());
        }
    }

    /** Cross menu: the colour and the ribbon of light, as on the lower screen, a little lower down. */
    private final class CrossBg extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();
        int from;

        CrossBg(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), u = w / 1920f;
            int target = CrossLook.target(crossFollow);
            from = lite ? target : CrossLook.toward(from, target, 0.12f);
            CrossLook.background(c, p, w, h, from);
            CrossLook.ribbon(c, p, path, w, h, u * 1.4f, h * 0.68f, h * 0.11f);
            crossFade.invalidate();
            if (!lite) postInvalidateDelayed(from != target ? 16 : 50);
        }
    }

    /**
     * Over the game's picture in the PSP style: the same background and ribbon again, shown only where the picture
     * should fade (its left, lower and upper edges), so the ribbon runs behind the picture.
     */
    private final class CrossFade extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint out = new Paint(), in = new Paint();
        private final android.graphics.Path path = new android.graphics.Path();
        private final RectF gradFor = new RectF();
        private Shader gLeft, gRight, gBottom, gTop;

        CrossFade(Context c) {
            super(c);
            out.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT));
            in.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), u = w / 1920f;
            if (!windowed() || winR.isEmpty() || w < 2 || h < 2) return;
            c.saveLayer(0, 0, w, h, null);
            CrossLook.background(c, p, w, h, crossBg.from);
            // the ribbon is part of the background, so it passes behind the picture and fades out with the rest
            CrossLook.ribbon(c, p, path, w, h, u * 1.4f, h * 0.68f, h * 0.11f);
            // cut out the middle of the picture: clear inside it, ramping in from its left, lower and upper edges
            if (!winR.equals(gradFor)) {
                // the masks depend only on where the picture is: made once per layout, not on every frame
                float fx = winR.width() * 0.42f, fy = winR.height() * 0.38f;
                fx = winR.width() * 0.26f;
                gLeft = new LinearGradient(winR.left, 0, winR.left + fx, 0, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP);
                gRight = new LinearGradient(winR.right - fx, 0, winR.right, 0, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP);
                gBottom = new LinearGradient(0, winR.bottom - fy, 0, winR.bottom, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP);
                gTop = new LinearGradient(0, winR.top, 0, winR.top + winR.height() * 0.16f, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP);
                gradFor.set(winR);
            }
            c.saveLayer(winR, out);
            p.setShader(gLeft);
            c.drawRect(winR, p);
            in.setShader(gBottom);
            c.drawRect(winR, in);
            in.setShader(gRight);
            c.drawRect(winR, in);
            // and a little from the top, so the clock in the corner stays on the background
            in.setShader(gTop);
            c.drawRect(winR, in);
            in.setShader(null);
            p.setShader(null);
            c.restore();
            c.restore();
        }
    }

    /**
     * Cross menu style for what was just shown: its colour and ribbon behind; a game's picture filling the screen with
     * its name in the lower left; a platform or tool as a white icon with one line under its name. No cards or tags.
     */
    private void crossStyle(boolean game, int follow, String line) {
        if (!ShelfView.cross) return;
        crossGame = game;
        crossFollow = follow;
        title.setVisibility(VISIBLE);
        crossFade.setVisibility(GONE);
        crossBg.setVisibility(VISIBLE);
        crossBg.invalidate();
        dots.setVisibility(GONE);
        chips.setVisibility(GONE);
        hints.setVisibility(GONE);
        info.setText(line);
        info.setVisibility(line == null || line.isEmpty() ? GONE : VISIBLE);
        info.setTextColor(0xE6FFFFFF);
        info.setShadowLayer(8, 0, 2, 0x88000000);
        title.setTextColor(0xFFFFFFFF);
        title.setShadowLayer(14, 0, 3, 0x88000000);
        desc.setTextColor(0xCCFFFFFF);
        desc.setShadowLayer(8, 0, 2, 0x88000000);
        status.dark = true;
        status.invalidate();
        setBackgroundColor(0xFF000000);
        int g = game && !crossWindow ? Gravity.START : Gravity.CENTER;
        title.setGravity(g);
        desc.setGravity(g);
        info.setGravity(g);
        if (game && crossWindow) {
            // the PSP background stays; a real backdrop or the video in the frame at the upper right, else the box there
            blurBg(false);
            crossFade.setVisibility(VISIBLE);
            title.setVisibility(hero.mode() == HeroView.LOGO ? GONE : VISIBLE);
            bg.setVisibility(crossArt ? VISIBLE : GONE);
            scrim.setVisibility(GONE);
            shade.setVisibility(GONE);
            hero.setVisibility(crossArt && hero.mode() != HeroView.LOGO ? GONE : VISIBLE);
            video.setFill(true);
            for (View v : new View[]{bg, video}) v.setClipToOutline(false);
        } else if (game) {
            // a real backdrop fills the screen sharp; a box or an app icon only stretched to fit would look
            // rough, so it stays a soft blur behind, with the box or icon itself shown in front
            for (View v : new View[]{bg, video}) v.setClipToOutline(false);
            blurBg(!crossArt);
            bg.setVisibility(VISIBLE);
            scrim.setVisibility(GONE);
            shade.setVisibility(VISIBLE);
            hero.setVisibility(crossArt ? GONE : VISIBLE);
            video.setFill(true);
        } else {
            bg.setVisibility(GONE);
            scrim.setVisibility(GONE);
            shade.setVisibility(GONE);
            hero.setVisibility(VISIBLE);
            video.setFill(false);
        }
        requestLayout();
    }

    /**
     * Channel pages style for what was just shown, drawn by {@link #plaza}: flowing waves behind, a bar with the way
     * there and the clock, the platform's picture (a game's in a white frame) on the left, its name and facts on the
     * right; a platform's recent games on a card along the bottom, a game's description and a Play button.
     * @param rows "icon|text" lines shown as white pills (icon may be empty)
     */
    private void plazaStyle(boolean game, String crumb, String... rows) {
        if (!ShelfView.pages) return;
        plazaGame = game;
        Plaza.Content k = plaza.new Content();
        k.title = title.getText().toString();
        k.crumb = crumb;
        for (String r : rows) if (r != null && r.indexOf('|') >= 0 && r.length() > r.indexOf('|') + 1) k.rows.add(r.split("\\|", 2));
        if (game) {
            k.desc = desc.getText().toString();
            k.play = hintsPlay;
        } else if (plazaGames != null) {
            k.games = plazaGames;
            k.total = plazaExtra != null && plazaExtra.length > 0 ? plazaExtra[0] : null;
            k.gamesLabel = plazaExtra != null && plazaExtra.length > 1 ? plazaExtra[1] : t(S.RECENT);
        }
        plazaExtra = null;
        plazaGames = null;
        k.wg = pendingWidgets;
        pendingWidgets = null;
        plaza.set(k);
        plaza.setVisibility(VISIBLE);
        plazaFront.invalidate();
        for (View v : new View[]{dots, scrim, shade, chips, title, desc, hints}) v.setVisibility(GONE);
        setBackgroundColor(WiiLook.pageTop());
        status.dark = Palette.dark;
        status.invalidate();
        if (game) {
            boolean art = bg.getDrawable() != null && crossArt;
            blurBg(false);
            bg.setVisibility(art ? VISIBLE : GONE);
            hero.setVisibility(art ? GONE : VISIBLE);
            for (View v : new View[]{bg, video}) {
                v.setClipToOutline(true);
                v.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override public void getOutline(View vv, android.graphics.Outline o) { o.setRoundRect(0, 0, vv.getWidth(), vv.getHeight(), layoutNow() == GAME_POSTER ? 0 : 24 * unit(getWidth(), getHeight())); }
                });
            }
            video.setFill(true);
        } else {
            bg.setVisibility(GONE);
            hero.setVisibility(VISIBLE);
            video.setFill(false);
        }
        requestLayout();
    }

    /** What the glass style's home page shows on the upper screen: Apple-like widgets. */
    static final class Widgets {
        Library.Game cont;
        String contPlatform, contPlayed, weekTotal;
        List<Library.Game> recent = new ArrayList<>();
        long[] week = new long[7];
        String[] days = new String[7];
    }

    private Widgets pendingWidgets;

    /** Glass style, "Continue" chosen: the clock, the game to go on with, recent games, this week's play and the battery. */
    void showWidgets(Widgets w) {
        message.setVisibility(GONE);
        setDark(false);
        enter(ShelfView.CONTINUE);
        title.setText("");
        plaza.tint(0);
        pendingWidgets = w;
        plazaStyle(false, null);
        hero.setVisibility(GONE);
        requestLayout();
    }

    /** Redraws the key hints after they were switched on or off. */
    void refreshKeyHints() { hints.invalidate(); }

    /** The label of the Play button (from the hints of the game shown), or null. */
    private String hintsPlay;

    /** Set just before showPlatform on the channel pages: {total play time} and the platform's recent games. */
    void setPlazaExtras(String[] notes, List<Library.Game> games) {
        plazaExtra = notes;
        plazaGames = games;
    }

    private void plazaOff() {
        if (plaza.getVisibility() != VISIBLE) return;
        plaza.setVisibility(GONE);
        plazaGame = false;
        for (View v : new View[]{chips, title, hints, hero}) v.setVisibility(VISIBLE);
        blurBg(true);
        for (View v : new View[]{bg, video}) { v.setClipToOutline(false); v.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND); }
        video.setFill(false);
    }

    /** The channel pages' upper screen. */
    private final class Plaza extends View {
        final class Content {
            String title, crumb, desc, play, total, gamesLabel;
            final List<String[]> rows = new ArrayList<>();
            Widgets wg;
            List<Library.Game> games;
        }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();
        private final RectF r = new RectF();
        private final android.graphics.Rect src = new android.graphics.Rect();
        /** Where the picture goes: the hero's area for a platform, the inside of the frame for a game. */
        final RectF inner = new RectF(), frameR = new RectF();
        private Content k = new Content();
        private int tint;

        Plaza(Context c) { super(c); }

        void set(Content c) { k = c; descLine = 0; descLines = null; invalidate(); }

        static final float STATUS_PAD = 34;
        private static final float PLAY_H = 104, DESC_SIZE = 30, DESC_LH = 48, DESC_PAD = 34;
        /** The description wrapped to the card (worked out once per width), the first line shown and how many fit. */
        private List<String> descLines;
        private float descW;
        private int descLine, descVisible;

        /** Moves the description one line; false at either end, or when it all fits. */
        boolean scrollDesc(int dir) {
            if (descLines == null) return false;
            int max = Math.max(0, descLines.size() - descVisible);
            int n = Math.max(0, Math.min(max, descLine + dir));
            if (n == descLine) return false;
            descLine = n;
            invalidate();
            return true;
        }

        /** Every line of {@code s} in {@code maxW}; its own line breaks kept. */
        private List<String> wrapAll(String s, float maxW, float size) {
            List<String> out = new ArrayList<>();
            for (String para : s.split("\n")) {
                if (para.trim().isEmpty()) { if (!out.isEmpty()) out.add(""); continue; }
                out.addAll(wrap(para.trim(), maxW, size, false, Integer.MAX_VALUE));
            }
            while (!out.isEmpty() && out.get(out.size() - 1).isEmpty()) out.remove(out.size() - 1);
            return out;
        }
        void tint(int color) { tint = color; }

        private float U, W, H;
        /** The handheld style's upper screen failed to draw once (see onDraw): the plainer page is used instead. */
        private boolean handheldFailed;

        /** Works out the areas for a screen this size (design units: 1080 high, as wide as the screen's shape). */
        void frame(int w, int h, float u) {
            U = u; W = w / u; H = h / u;
            if (k.wg != null) { inner.set(0, 0, 0, 0); frameR.set(inner); return; }
            if (WiiLook.liquid && !plazaGame && !ShelfView.handheld) {
                // the console on the left of one wide glass card
                inner.set(90 * u, 180 * u, W * 0.45f * u, (cardBottom() - 24) * u);
                frameR.set(inner);
                return;
            }
            if (ShelfView.handheld) {
                // handheld home: the picture alone in the middle, the name and a line under it
                if (plazaGame) {
                    float ch = H * 0.62f;
                    frameR.set((W / 2 - ch * 0.9f) * u, 120 * u, (W / 2 + ch * 0.9f) * u, (120 + ch) * u);
                } else frameR.set((W / 2 - 600) * u, 110 * u, (W / 2 + 600) * u, (H - 300) * u);  // wide enough for the recent games fanned out
                inner.set(frameR);
                return;
            }
            if (plazaGame && layoutNow() == GAME_POSTER) {
                // the picture fills the screen; the words are drawn over its darkened lower part
                frameR.set(0, 0, w, h);
                inner.set(frameR);
            } else if (plazaGame && layoutNow() == GAME_CENTER) {
                // the cover in the middle, as on a handheld's home screen; name, facts and Play under it
                float ch = H - 150 - 40 - PLAY_H - 200;
                frameR.set((W / 2 - ch * 0.62f) * u, 150 * u, (W / 2 + ch * 0.62f) * u, (150 + ch) * u);
                inner.set(frameR);
            } else if (plazaGame) {
                // the picture on the left, the Play button under it; the right column takes the name, facts and description
                float fw = W * 0.54f - 50, fh = H - 150 - 40 - PLAY_H - 36;
                fh = Math.min(fh, fw * 0.75f);
                fw = Math.min(fw, fh / 0.56f);
                frameR.set(50 * u, 150 * u, (50 + fw) * u, (150 + fh) * u);
                inner.set(frameR);
                inner.inset(16 * u, 16 * u);
            } else {
                boolean card = k.games != null && !k.games.isEmpty();
                float bottom = card ? H - cardH() - 60 : H - 60;
                inner.set(10 * u, 130 * u, W * 0.56f * u, bottom * u);
            }
        }

        private float text(Canvas c, String s, float x, float y, float size, int color, boolean bold, Paint.Align a) {
            p.setTextSize(size * U * Palette.textScale);
            p.setTypeface(Theme.font(bold));
            p.setColor(color);
            p.setTextAlign(a);
            c.drawText(s, x * U, y * U, p);
            return p.measureText(s) / U;
        }

        private float measure(String s, float size, boolean bold) {
            p.setTextSize(size * U * Palette.textScale);
            p.setTypeface(Theme.font(bold));
            return p.measureText(s) / U;
        }

        private String fit(String s, float maxW, float size, boolean bold) {
            if (s == null) return "";
            if (measure(s, size, bold) <= maxW) return s;
            while (s.length() > 1 && measure(s + "…", size, bold) > maxW) s = s.substring(0, s.length() - 1);
            return s + "…";
        }

        private static final String OPENERS = "《「『（(“‘【〈", CLOSERS = "，。、；：！？》」』）)”’】〉…,.;:!?";

        /** Up to {@code max} lines of {@code s} in {@code maxW}, the last one cut short with "…" if needed. */
        private List<String> wrap(String s, float maxW, float size, boolean bold, int max) {
            List<String> out = new ArrayList<>();
            if (s == null || s.isEmpty()) return out;
            int i = 0;
            while (i < s.length() && out.size() < max) {
                int j = i + 1;
                while (j <= s.length() && measure(s.substring(i, j), size, bold) <= maxW) j++;
                j--;
                if (j <= i) j = i + 1;
                // prefer breaking at a space for words
                if (j < s.length()) { int sp = s.lastIndexOf(' ', j); if (sp > i + (j - i) / 2) j = sp + 1; }
                // CJK line breaking: an opening bracket goes to the next line, closing punctuation stays on this one
                if (j < s.length() && j - i > 2) {
                    if (OPENERS.indexOf(s.charAt(j - 1)) >= 0) j--;
                    else if (CLOSERS.indexOf(s.charAt(j)) >= 0) j++;
                }
                String line = s.substring(i, j).trim();
                if (out.size() == max - 1 && j < s.length()) line = fit(s.substring(i).trim(), maxW, size, bold);
                out.add(line);
                i = j;
            }
            return out;
        }

        /** Height of the games card: room for square covers shown whole, a header above them. */
        private float cardH() { return Math.min(380, Math.max(290, H * 0.3f)); }

        private RectF R(float l, float t, float rr, float b) { r.set(l * U, t * U, rr * U, b * U); return r; }

        private float pillWidth(float h, String icon, String s, float size, boolean bold) {
            float pad = h * 0.42f, iw = icon == null || icon.isEmpty() ? 0 : h * 0.5f + h * 0.22f;
            return 2 * pad + iw + measure(s, size, bold);
        }

        /** A white pill with an optional line icon and its text; returns its width. */
        private float pill(Canvas c, float x, float y, float h, String icon, String s, float size, boolean bold, float maxW) {
            float pad = h * 0.42f, iw = icon == null || icon.isEmpty() ? 0 : h * 0.5f + h * 0.22f;
            s = fit(s, maxW - 2 * pad - iw, size, bold);
            float w = 2 * pad + iw + measure(s, size, bold);
            WiiLook.glass(c, p, R(x, y, x + w, y + h), h / 2 * U, U);
            if (iw > 0) {
                RectF ic = new RectF((x + pad) * U, (y + h * 0.25f) * U, (x + pad + h * 0.5f) * U, (y + h * 0.75f) * U);
                WiiLook.drawIcon(c, p, icon, ic, WiiLook.ink2());
            }
            text(c, s, x + pad + iw, y + h / 2 + size * 0.36f, size, WiiLook.ink(), bold, Paint.Align.LEFT);
            return w;
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (U == 0) frame((int) w, (int) h, unit((int) w, (int) h));
            float t = lite ? 0 : android.os.SystemClock.uptimeMillis() / 1000f;
            if (ShelfView.handheld && !handheldFailed) {
                try {
                    HandheldLook.backdrop(c, p, path, w, h, t, tint, U, true);
                    if (!plazaGame) HandheldLook.pedestal(c, p, inner, U);
                    handheldCorner(c);
                    if (plazaGame) drawCenter(c); else handheldPlatform(c);
                } catch (RuntimeException e) {
                    // drawn the plainer way from now on rather than closing the launcher; the error is kept to be sent
                    handheldFailed = true;
                    p.setShader(null);
                    p.setStyle(Paint.Style.FILL);
                    CrashGuard.caught(e);
                    invalidate();
                    return;
                }
                if (!lite) postInvalidateDelayed(33);  // the ribbons are the whole show here: a steadier 30 frames a second
                return;
            }
            waves(c, w, h, t);
            if (k.wg != null) {
                drawWidgets(c, k.wg);
                if (!lite) postInvalidateDelayed(50);
                return;
            }
            if (WiiLook.liquid && !plazaGame) {
                drawBar(c);
                drawShelfCard(c);
                if (!lite) postInvalidateDelayed(50);
                return;
            }
            if (!plazaGame) stage(c, t);
            boolean poster = plazaGame && layoutNow() == GAME_POSTER;
            if (!poster) {
                drawBar(c);
                if (plazaGame) { if (layoutNow() == GAME_CENTER) drawCenter(c); else drawGame(c); } else drawPlatform(c);
            }
            if (!lite) postInvalidateDelayed(50);
        }

        /** The bar: home, the way here, and a pill behind the clock. */
        private void drawBar(Canvas c) {
            WiiLook.roundButton(c, p, R(46, 40, 126, 120), "home", U);
            if (k.crumb != null) {
                String[] parts = k.crumb.split("\n");
                float x = 146, size = 30, y = 48, hh = 64;
                float wsum = 56;
                for (int i = 0; i < parts.length; i++) wsum += measure(parts[i], size, i == parts.length - 1) + (i > 0 ? 50 : 0);
                float maxW = W - 560 - x;
                if (wsum > maxW) parts[parts.length - 1] = fit(parts[parts.length - 1], maxW - (wsum - measure(parts[parts.length - 1], size, true)), size, true);
                wsum = 56;
                for (int i = 0; i < parts.length; i++) wsum += measure(parts[i], size, i == parts.length - 1) + (i > 0 ? 50 : 0);
                WiiLook.glass(c, p, R(x, y, x + wsum, y + hh), hh / 2 * U, U);
                float tx = x + 28;
                for (int i = 0; i < parts.length; i++) {
                    boolean last = i == parts.length - 1;
                    if (i > 0) { text(c, "›", tx + 16, y + hh / 2 + 11, size, WiiLook.ink2(), false, Paint.Align.LEFT); tx += 50; }
                    tx += text(c, parts[i], tx, y + hh / 2 + 11, size, last ? WiiLook.link() : WiiLook.ink(), last, Paint.Align.LEFT);
                }
            }
            // the pill behind the clock and battery, as wide as they are
            // even room on both sides: the same padding left of the clock as right of the battery
            float pl = W - 470, pr = W - 36;
            if (status.contentLeft >= 0) {
                pl = (status.getLeft() + status.contentLeft) / U - STATUS_PAD;
                pr = (status.getLeft() + status.contentRight) / U + STATUS_PAD;
            }
            WiiLook.glass(c, p, R(pl, 40, pr, 116), 38 * U, U);
        }

        /** The platform's colour glowing behind its picture, and a soft shadow and sheen under it, as on a table. */
        private void stage(Canvas c, float t) {
            if (inner.width() < 2 || inner.height() < 2) return;   // gradients of radius 0 throw on Android 13
            int col = tint == 0 ? WiiLook.accent() : tint;
            float cx = inner.centerX(), cy = inner.centerY(), rad = Math.max(inner.width(), inner.height()) * 0.62f;
            float breathe = 1f + 0.03f * (float) Math.sin(t * 0.8);
            p.setShader(new android.graphics.RadialGradient(cx, cy, rad * breathe,
                    new int[]{(col & 0x00FFFFFF) | (Palette.dark ? 0x8C000000 : 0x7A000000), (col & 0x00FFFFFF) | (Palette.dark ? 0x30000000 : 0x2C000000), col & 0x00FFFFFF},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, rad * breathe, p);
            p.setShader(null);
            // a ring of light round it, tilted like an orbit, with a bright spark running along it
            float ow = inner.width() * 0.44f, oh = inner.height() * 0.18f, oy = cy + inner.height() * 0.2f;
            RectF o = new RectF(cx - ow, oy - oh, cx + ow, oy + oh);
            p.setStyle(Paint.Style.STROKE);
            int ring = Palette.dark ? WiiLook.mix(col, 0xFFFFFFFF, 0.35f) : WiiLook.mix(col, WiiLook.accent(), 0.25f);
            p.setStrokeWidth(16 * U);
            p.setColor((ring & 0x00FFFFFF) | 0x30000000);
            c.drawOval(o, p);
            p.setStrokeWidth(4.5f * U);
            p.setShader(new android.graphics.SweepGradient(cx, oy, new int[]{(ring & 0x00FFFFFF) | 0x30000000, ring, 0xFFFFFFFF, ring, (ring & 0x00FFFFFF) | 0x30000000},
                    new float[]{0f, 0.3f, 0.5f, 0.7f, 1f}));
            c.drawOval(o, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            double ang = t * 0.6;
            float sx = cx + ow * (float) Math.cos(ang), sy0 = oy + oh * (float) Math.sin(ang);
            p.setShader(new android.graphics.RadialGradient(sx, sy0, 26 * U, new int[]{0xFFFFFFFF, (ring & 0x00FFFFFF) | 0x88000000, ring & 0x00FFFFFF},
                    new float[]{0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(sx, sy0, 26 * U, p);
            p.setShader(null);
            // the shadow it casts
            float sy = inner.bottom - inner.height() * 0.06f, sw = inner.width() * 0.36f, sh = inner.height() * 0.06f;
            p.setShader(new android.graphics.RadialGradient(cx, sy, sw, Palette.dark ? 0x99000000 : 0x40203040, 0x00000000, Shader.TileMode.CLAMP));
            c.save();
            c.scale(1f, sh / sw, cx, sy);
            c.drawCircle(cx, sy, sw, p);
            c.restore();
            p.setShader(null);
        }

        /** The shared moving backdrop, in the platform's colour. */
        private void waves(Canvas c, float w, float h, float t) {
            WiiLook.backdrop(c, p, path, w, h, t, ShelfView.pagesTint ? tint : 0, U, 22);
        }

        private void accentTitle(Canvas c, float x, float y, float maxW, float size, int lines) {
            List<String> ls = wrap(k.title, maxW - 40, size, true, lines);
            float lh = size * 1.08f;
            p.setColor(WiiLook.accent());
            float barH = Math.max(1, ls.size()) * lh - size * 0.25f;
            c.drawRoundRect(R(x, y - size * 0.82f, x + 14, y - size * 0.82f + barH), 7 * U, 7 * U, p);
            for (int i = 0; i < ls.size(); i++) text(c, ls.get(i), x + 40, y + i * lh, size, WiiLook.ink(), true, Paint.Align.LEFT);
        }

        private float titleBottom(float y, float maxW, float size, int lines) {
            return y + (Math.max(1, wrap(k.title, maxW - 40, size, true, lines).size()) - 1) * size * 1.08f;
        }

        /** Bottom of the glass style's platform card: above the row of covers when there is one. */
        private float cardBottom() {
            boolean row = k.games != null && !k.games.isEmpty();
            return row ? H - rowH() - 96 : H - 60;
        }

        private float rowH() { return Math.min(300, Math.max(220, H * 0.24f)); }

        /**
         * Glass style, a platform: one wide clear card, Apple TV's top shelf, the console on its left, the name and
         * facts on its right; under it a label and a row of covers in glass.
         */
        private void drawShelfCard(Canvas c) {
            float cb = cardBottom();
            WiiLook.pane(c, p, R(50, 150, W - 50, cb), 48 * U, U);
            float col = W * 0.48f, colW = W - 100 - col;
            float size = Math.min(112, Math.max(64, colW / 6f));
            List<String> ls = wrap(k.title, colW, size, true, 2);
            float block = ls.size() * size * 1.1f + 36 + k.rows.size() * 84;
            float y = (150 + cb - block) / 2 + size * 0.9f;
            for (int i = 0; i < ls.size(); i++) text(c, ls.get(i), col, y + i * size * 1.1f, size, WiiLook.ink(), true, Paint.Align.LEFT);
            y += (ls.size() - 1) * size * 1.1f + 46;
            float x = col;
            for (int i = 0; i < k.rows.size(); i++) {
                String[] r = k.rows.get(i);
                float pw = pill(c, x, y, 68, r[0], r[1], 30, true, colW - (x - col));
                x += pw + 20;
                if (x > W - 200) { x = col; y += 84; }
            }
            if (k.games == null || k.games.isEmpty()) return;
            float ly = cb + 56;
            float lx = 64 + text(c, k.gamesLabel, 64, ly, 32, WiiLook.ink(), true, Paint.Align.LEFT);
            if (k.total != null) text(c, "·  " + k.total, lx + 18, ly, 28, WiiLook.ink2(), true, Paint.Align.LEFT);
            float top = ly + 26, s = H - 40 - top, left = 56, right = W - 56, minGap = 26;
            int n = Math.max(1, Math.min(k.games.size(), (int) ((right - left + minGap) / (s + minGap))));
            float gap = n > 1 ? (right - left - n * s) / (n - 1) : 0;
            float cx = n > 1 ? left : (W - s) / 2;
            for (int i = 0; i < n; i++) {
                cover(c, k.games.get(i), R(cx, top, cx + s, top + s), 30);
                cx += s + gap;
            }
        }

        /** A game's tile in a glass frame. */
        private void cover(Canvas c, Library.Game g, RectF fr, float rad) {
            RectF f = new RectF(fr);
            WiiLook.pane(c, p, f, rad * U, U);
            Bitmap b = g == null ? null : icons.tile(g, this::invalidate);
            if (b == null) return;
            RectF in = new RectF(f);
            in.inset(8 * U, 8 * U);
            c.save();
            path.reset();
            path.addRoundRect(in, (rad - 7) * U, (rad - 7) * U, android.graphics.Path.Direction.CW);
            c.clipPath(path);
            src.set(0, 0, b.getWidth(), b.getHeight());
            p.setAlpha(255);
            c.drawBitmap(b, src, in, p);
            c.restore();
        }

        private long batAt;
        private int batLevel = -1;
        private boolean batCharging;

        private void readBattery() {
            long now = android.os.SystemClock.uptimeMillis();
            if (batLevel >= 0 && now - batAt < 30_000) return;
            batAt = now;
            Intent i = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return;
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            batLevel = l < 0 ? -1 : l * 100 / Math.max(1, sc);
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            batCharging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
        }

        /** Glass style home: a big clock and date, then widgets as on an iPad - continue, recent, this week, battery. */
        private void drawWidgets(Canvas c, Widgets w) {
            // the pill behind the status (clock and battery), as on the other pages
            float pl = W - 470, pr = W - 36;
            if (status.contentLeft >= 0) {
                pl = (status.getLeft() + status.contentLeft) / U - STATUS_PAD;
                pr = (status.getLeft() + status.contentRight) / U + STATUS_PAD;
            }
            WiiLook.glass(c, p, R(pl, 40, pr, 116), 38 * U, U);
            Locale loc = Locale.forLanguageTag(I18n.code());
            Date now = new Date();
            String hm = new SimpleDateFormat(android.text.format.DateFormat.is24HourFormat(getContext()) ? "HH:mm" : "h:mm", loc).format(now);
            String day = new SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc, "MMMdEEEE"), loc).format(now);
            text(c, hm, 64, 214, 168, WiiLook.ink(), true, Paint.Align.LEFT);
            text(c, day, 70, 284, 42, WiiLook.ink2(), true, Paint.Align.LEFT);
            float top = 340, bot = H - 50, gap = 30, mid = top + (bot - top) * 0.6f;
            float lw = (W - 120 - gap) * 0.52f, x2 = 60 + lw + gap, sw = (W - 60 - x2 - gap) / 2, x3 = x2 + sw + gap;
            // continue: the cover big, the name, where and how long, and a Play button
            RectF big = R(60, top, 60 + lw, bot);
            WiiLook.pane(c, p, big, 44 * U, U);
            text(c, t(S.CONTINUE), 100, top + 70, 40, WiiLook.ink(), true, Paint.Align.LEFT);
            if (w.cont != null) {
                float cs = Math.min(lw * 0.48f, bot - top - 140);
                cover(c, w.cont, R(96, top + 104, 96 + cs, top + 104 + cs), 30);
                float tx = 96 + cs + 36, tw = 60 + lw - 36 - tx, ty = top + 150;
                List<String> ls = wrap(w.cont.title, tw, 44, true, 2);
                for (int i = 0; i < ls.size(); i++) text(c, ls.get(i), tx, ty + i * 52, 44, WiiLook.ink(), true, Paint.Align.LEFT);
                ty += (ls.size() - 1) * 52 + 56;
                if (w.contPlatform != null) { text(c, fit(w.contPlatform, tw, 30, false), tx, ty, 30, WiiLook.ink2(), false, Paint.Align.LEFT); ty += 44; }
                if (w.contPlayed != null) text(c, fit(w.contPlayed, tw, 30, false), tx, ty, 30, WiiLook.ink2(), false, Paint.Align.LEFT);
                // the Play button: a glass capsule with a play mark in the accent colour
                float by = top + 104 + cs - 88;
                RectF b = R(tx, by, tx + Math.min(tw, 230), by + 88);
                WiiLook.glass(c, p, b, 44 * U, U);
                float pcx = b.centerX(), pcy = b.centerY(), ph = 20 * U;
                path.reset();
                path.moveTo(pcx - ph * 0.8f, pcy - ph);
                path.lineTo(pcx + ph, pcy);
                path.lineTo(pcx - ph * 0.8f, pcy + ph);
                path.close();
                p.setColor(WiiLook.accent());
                p.setPathEffect(new android.graphics.CornerPathEffect(5 * U));
                c.drawPath(path, p);
                p.setPathEffect(null);
            } else text(c, t(S.NO_PLAY_YET), 100, top + 150, 32, WiiLook.ink2(), false, Paint.Align.LEFT);
            // recent: four covers
            RectF rec = R(x2, top, x2 + sw, mid);
            WiiLook.pane(c, p, rec, 40 * U, U);
            text(c, fit(t(S.RECENT), sw - 60, 32, true), x2 + 30, top + 58, 32, WiiLook.ink(), true, Paint.Align.LEFT);
            float g0 = top + 84, gs = Math.min((sw - 60 - 18) / 2, (mid - 24 - g0 - 18) / 2);
            float gx = x2 + (sw - (2 * gs + 18)) / 2;
            for (int i = 0; i < 4; i++) {
                Library.Game g = i < w.recent.size() ? w.recent.get(i) : null;
                float cx = gx + (i % 2) * (gs + 18), cy = g0 + (i / 2) * (gs + 18);
                if (g != null) cover(c, g, R(cx, cy, cx + gs, cy + gs), 20);
            }
            // this week: the total and a bar a day, today in the accent colour
            RectF wk = R(x3, top, x3 + sw, mid);
            WiiLook.pane(c, p, wk, 40 * U, U);
            text(c, fit(t(S.THIS_WEEK), sw - 60, 32, true), x3 + 30, top + 58, 32, WiiLook.ink(), true, Paint.Align.LEFT);
            text(c, fit(w.weekTotal != null ? w.weekTotal : "0", sw - 60, 34, true), x3 + 30, top + 108, 34, WiiLook.ink(), true, Paint.Align.LEFT);
            long mx = 1;
            for (long v : w.week) mx = Math.max(mx, v);
            float bx0 = x3 + 30, bx1 = x3 + sw - 30, bb = mid - 62, btop = top + 136, step = (bx1 - bx0) / 7, bw = step * 0.56f;
            for (int i = 0; i < 7; i++) {
                float bh = Math.max(14, (bb - btop) * w.week[i] / (float) mx);
                float l = bx0 + i * step + (step - bw) / 2;
                p.setColor(i == 6 ? WiiLook.accent() : (WiiLook.accent() & 0x00FFFFFF) | 0x55000000);
                c.drawRoundRect(R(l, bb - bh, l + bw, bb), bw / 2 * U, bw / 2 * U, p);
                if (w.days[i] != null) text(c, w.days[i], l + bw / 2, mid - 26, 22, WiiLook.ink2(), true, Paint.Align.CENTER);
            }
            // battery: a ring and the level
            readBattery();
            RectF bat = R(x2, mid + gap, x3 + sw, bot);
            WiiLook.pane(c, p, bat, 40 * U, U);
            float rcx = x2 + 40 + (bot - mid - gap) / 2 - 10, rcy = (mid + gap + bot) / 2, rr = (bot - mid - gap) / 2 - 34;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(16 * U);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Palette.dark ? 0x33FFFFFF : 0x22303050);
            c.drawCircle(rcx * U, rcy * U, rr * U, p);
            int lvl = Math.max(0, batLevel);
            p.setColor(lvl <= 20 && !batCharging ? 0xFFFF453A : 0xFF34C759);
            c.drawArc(R(rcx - rr, rcy - rr, rcx + rr, rcy + rr), -90, 360f * lvl / 100f, false, p);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStyle(Paint.Style.FILL);
            if (batCharging) text(c, "⚡", rcx, rcy + 14, 40, 0xFF34C759, true, Paint.Align.CENTER);
            float bx = rcx + rr + 50;
            text(c, batLevel < 0 ? "—" : batLevel + "%", bx, rcy + 26, 76, WiiLook.ink(), true, Paint.Align.LEFT);
            text(c, t(batCharging ? S.W_CHARGING : S.W_BATTERY), bx + measure(batLevel < 0 ? "—" : batLevel + "%", 76, true) + 24, rcy + 22, 30, WiiLook.ink2(), true, Paint.Align.LEFT);
        }

        private void drawPlatform(Canvas c) {
            float col = W * 0.575f, colW = W - 60 - col;
            float size = Math.min(122, Math.max(66, colW / 6.4f));
            // the name and its pills as one block, centred beside the picture
            int lines = Math.max(1, wrap(k.title, colW - 40, size, true, 2).size());
            float block = lines * size * 1.08f + 40;
            for (int i = 0; i < k.rows.size(); i++) block += (i == 0 ? 76 : 68) + 22;
            float areaTop = inner.top / U, areaBottom = inner.bottom / U;
            float y = Math.max(areaTop + size, (areaTop + areaBottom - block) / 2 + size * 0.85f);
            accentTitle(c, col, y, colW, size, 2);
            y = titleBottom(y, colW, size, 2) + 50;
            for (int i = 0; i < k.rows.size(); i++) {
                String[] r = k.rows.get(i);
                boolean big = i == 0;
                float hh = big ? 76 : 68;
                pill(c, col + 40, y, hh, r[0], r[1], big ? 38 : 30, big, colW - 40);
                y += hh + 22;
            }
            if (k.games == null) return;
            // the card of recent games along the bottom
            if (k.games.isEmpty()) return;
            float top = H - cardH() - 36, bottom = H - 36, body = top + 58, rad = 40;
            // the card's title sits on a raised tab, like a badge, and the edge steps down to the covers after it
            float tw = 62 + 46 + measure(k.gamesLabel, 32, true) + 36;
            if (k.total != null) tw += 34 + 46 + measure(k.total, 28, true);
            tw = Math.min(tw, W - 100 - 2 * rad - 90);
            float x0 = 50, x1 = W - 50, tr = x0 + tw, curve = 70;
            path.reset();
            path.moveTo(x0 * U, (top + rad) * U);
            path.quadTo(x0 * U, top * U, (x0 + rad) * U, top * U);
            path.lineTo((tr - 26) * U, top * U);
            path.cubicTo((tr + curve * 0.25f) * U, top * U, (tr + curve * 0.35f) * U, body * U, (tr + curve) * U, body * U);
            path.lineTo((x1 - rad) * U, body * U);
            path.quadTo(x1 * U, body * U, x1 * U, (body + rad) * U);
            path.lineTo(x1 * U, (bottom - rad) * U);
            path.quadTo(x1 * U, bottom * U, (x1 - rad) * U, bottom * U);
            path.lineTo((x0 + rad) * U, bottom * U);
            path.quadTo(x0 * U, bottom * U, x0 * U, (bottom - rad) * U);
            path.close();
            WiiLook.glass(c, p, path, R(x0, top, x1, bottom), U);
            float ty = top + 42;
            WiiLook.drawIcon(c, p, "history", new RectF(84 * U, (ty - 30) * U, 124 * U, (ty + 10) * U), WiiLook.accent());
            float lx = 140 + text(c, k.gamesLabel, 140, ty, 32, WiiLook.ink(), true, Paint.Align.LEFT);
            if (k.total != null) {
                lx += 34;
                WiiLook.drawIcon(c, p, "controller", new RectF(lx * U, (ty - 28) * U, (lx + 36) * U, (ty + 8) * U), WiiLook.ink2());
                text(c, k.total, lx + 46, ty, 28, WiiLook.ink2(), true, Paint.Align.LEFT);
            }
            // square covers, shown whole; as many as fit, the gaps spread so the row runs edge to edge
            float left = 84, right = W - 84, yy = body + 22, s = bottom - 22 - yy, minGap = 20;
            int n = Math.max(1, Math.min(k.games.size(), (int) ((right - left + minGap) / (s + minGap))));
            float gap = n > 1 ? (right - left - n * s) / (n - 1) : 0;
            float x = n > 1 ? left : (W - s) / 2;
            for (int i = 0; i < n; i++) {
                RectF fr = R(x, yy, x + s, yy + s);
                WiiLook.raised(c, p, fr, 22 * U, WiiLook.surface(), U);
                Bitmap b = icons.tile(k.games.get(i), this::invalidate);
                if (b != null) {
                    RectF in = new RectF(fr);
                    in.inset(6 * U, 6 * U);
                    c.save();
                    path.reset();
                    path.addRoundRect(in, 17 * U, 17 * U, android.graphics.Path.Direction.CW);
                    c.clipPath(path);
                    src.set(0, 0, b.getWidth(), b.getHeight());
                    c.drawBitmap(b, src, in, p);
                    c.restore();
                }
                x += s + gap;
            }
        }

        private void drawGame(Canvas c) {
            // the white frame round the picture
            WiiLook.raised(c, p, frameR, 38 * U, WiiLook.surface(), U);
            p.setColor(Palette.dark ? 0xFF1B2029 : 0xFFE9EEF3);
            c.drawRoundRect(inner, 24 * U, 24 * U, p);
            float col = frameR.right / U + 50, colW = W - 50 - col;
            float size = Math.min(80, Math.max(56, colW / 7.5f));
            // the name's capitals line up with the top of the picture
            float y = frameR.top / U + size * 0.78f;
            accentTitle(c, col, y, colW, size, 2);
            y = titleBottom(y, colW, size, 2) + 30;
            y = facts(c, col + 40, y, colW - 40, 28, WiiLook.ink2(), false) + 30;
            boolean hasDesc = k.desc != null && !k.desc.trim().isEmpty();
            if (hasDesc) drawDesc(c, col, y, W - 50, H - 40);
            if (k.play != null) playButton(c, frameR.centerX() / U, H - 40 - PLAY_H, Math.min(560, frameR.width() / U));
        }

        /**
         * The game's facts (genre, time played, last played, emulator) as one quiet line, each with its small icon,
         * flowing on to a second line only when they do not fit; centred, the ones that do not fit are left out.
         * Returns the y below them.
         */
        /** How many lines {@link #facts} takes from the left edge in {@code maxW}. */
        private int factsLines(float maxW, float size) {
            float ic = size * 0.95f, icGap = size * 0.35f, gap = size * 1.5f, x = 0;
            int lines = k.rows.isEmpty() ? 0 : 1;
            for (int i = 0; i < k.rows.size(); i++) {
                String[] r = k.rows.get(i);
                float sw = Math.min(maxW, (r[0].isEmpty() ? 0 : ic + icGap) + measure(r[1], size, false));
                if (i > 0) {
                    if (x + gap + sw > maxW) { x = 0; lines++; } else x += gap;
                }
                x += sw;
            }
            return Math.max(1, lines);
        }

        private float facts(Canvas c, float x0, float y, float maxW, float size, int color, boolean center) {
            float ic = size * 0.95f, icGap = size * 0.35f, gap = size * 1.5f, lh = size * 1.6f;
            List<float[]> ws = new ArrayList<>();
            for (String[] r : k.rows) ws.add(new float[]{(r[0].isEmpty() ? 0 : ic + icGap) + measure(r[1], size, false)});
            float x = x0, top = y;
            int n = k.rows.size();
            if (center) {
                float tot = 0;
                int fitN = 0;
                for (int i = 0; i < n; i++) {
                    float add = ws.get(i)[0] + (i > 0 ? gap : 0);
                    if (tot + add > maxW) break;
                    tot += add;
                    fitN++;
                }
                n = fitN;
                x = x0 - tot / 2;
            }
            if (n == 0) return y;
            for (int i = 0; i < n; i++) {
                String[] r = k.rows.get(i);
                float sw = Math.min(maxW, ws.get(i)[0]);
                if (i > 0) {
                    if (!center && x + gap + sw > x0 + maxW) { x = x0; y += lh; }
                    else {
                        // a small dot between two facts
                        p.setColor((color & 0x00FFFFFF) | 0x80000000);
                        c.drawCircle((x + gap / 2) * U, (y + lh / 2) * U, size * 0.1f * U, p);
                        x += gap;
                    }
                }
                if (!r[0].isEmpty()) {
                    float iy = y + (lh - ic) / 2;
                    WiiLook.drawIcon(c, p, r[0], new RectF(x * U, iy * U, (x + ic) * U, (iy + ic) * U), color);
                    x += ic + icGap;
                }
                String s = fit(r[1], x0 + maxW - x, size, false);
                x += text(c, s, x, y + lh / 2 + size * 0.36f, size, color, false, Paint.Align.LEFT);
            }
            return y + lh;
        }

        /** The round Play button, centred on {@code cx}, its top at {@code by}. */
        private void playButton(Canvas c, float cx, float by, float bw) {
            {
                float bh = PLAY_H, bx = cx - bw / 2;
                RectF br = R(bx, by, bx + bw, by + bh);
                // cyan, or in the glass style a violet that matches its glow
                boolean lq = WiiLook.liquid;
                p.setShadowLayer(18 * U, 0, 6 * U, lq ? 0x557A63E8 : 0x5529C9EE);
                p.setShader(new LinearGradient(0, br.top, 0, br.bottom, lq ? 0xFFB3A4FF : 0xFF5FE3FA, lq ? 0xFF7A63E8 : 0xFF14B4DD, Shader.TileMode.CLAMP));
                c.drawRoundRect(br, bh / 2 * U, bh / 2 * U, p);
                p.setShader(null);
                p.clearShadowLayer();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4 * U);
                p.setColor(0xCCFFFFFF);
                c.drawRoundRect(br, bh / 2 * U, bh / 2 * U, p);
                p.setStyle(Paint.Style.FILL);
                float lw = measure(k.play, 44, true), cr = 32, gx = cx - (lw + 2 * cr + 22) / 2;
                p.setColor(0xFFFFFFFF);
                c.drawCircle((gx + cr) * U, (by + bh / 2) * U, cr * U, p);
                text(c, "A", gx + cr, by + bh / 2 + 13, 36, WiiLook.liquid ? 0xFF7A63E8 : 0xFF14B4DD, true, Paint.Align.CENTER);
                text(c, k.play, gx + 2 * cr + 22, by + bh / 2 + 16, 44, 0xFFFFFFFF, true, Paint.Align.LEFT);
            }
        }

        /** The cover on show, when it appeared, the shape of the last one, and whether the one before had to be waited for. */
        private Bitmap coverNow;
        private long coverAt;
        private float coverAspect = 0.9f;
        private boolean coverWaited;
        private static final long COVER_FADE = 140;

        /** C: the cover whole in the middle, the name, facts and Play button centred under it. */
        private void drawCenter(Canvas c) {
            Library.Game g = shown instanceof Library.Game ? (Library.Game) shown : null;
            Bitmap b = null;
            boolean waiting = false;
            if (g != null) {
                java.io.File box = art(g, "box_front");
                b = box != null ? icons.image(box, 640, this::invalidate) : null;
                // the box art still loading: keep the frame as it was and wait for it, rather than showing the small
                // tile picture first and jumping to the box's shape a moment later
                waiting = b == null && box != null && !icons.failed("img:640:" + box.getPath());
                if (b == null && !waiting) b = icons.tile(g, this::invalidate);
            }
            long now = android.os.SystemClock.uptimeMillis();
            if (b != coverNow) {
                // a picture that had to be waited for fades in; one already in memory shows at once
                coverAt = coverWaited ? now : now - COVER_FADE;
                coverNow = b;
            }
            if (b != null) coverAspect = b.getWidth() / (float) b.getHeight();
            coverWaited = waiting;
            float cx = W / 2;
            RectF fr = new RectF(frameR);
            {
                // as large as the space allows, the cover's own shape (the last one's while it loads)
                float aw = frameR.width(), ah = frameR.height(), ar = coverAspect;
                float bw = Math.min(aw, ah * ar), bh = bw / ar;
                fr.set(cx * U - bw / 2, frameR.top, cx * U + bw / 2, frameR.top + bh);
            }
            RectF outer = new RectF(fr);
            boolean hh = ShelfView.handheld;
            outer.inset((hh ? -8 : -12) * U, (hh ? -8 : -12) * U);
            if (hh) HandheldLook.card(c, p, outer, 24 * U, U);
            else WiiLook.raised(c, p, outer, 30 * U, WiiLook.surface(), U);
            if (b != null) {
                c.save();
                path.reset();
                path.addRoundRect(fr, 20 * U, 20 * U, android.graphics.Path.Direction.CW);
                c.clipPath(path);
                src.set(0, 0, b.getWidth(), b.getHeight());
                float fade = Math.min(1f, (now - coverAt) / (float) COVER_FADE);
                p.setAlpha((int) (255 * fade));
                c.drawBitmap(b, src, fr, p);
                p.setAlpha(255);
                c.restore();
                if (fade < 1f) postInvalidateOnAnimation();
            }
            float size = 64, y = outer.bottom / U + 36 + size * 0.8f;
            text(c, fit(k.title, W - 200, size, true), cx, y, size, hh ? HandheldLook.ink() : WiiLook.ink(), true, Paint.Align.CENTER);
            float fy = facts(c, cx, y + 16, W - 240, 28, hh ? HandheldLook.ink2() : WiiLook.ink2(), true);
            if (k.play != null && !hh) playButton(c, cx, H - 40 - PLAY_H, 500);
            if (hh && k.desc != null && !k.desc.trim().isEmpty()) centerDesc(c, cx, fy + 10, H - 24);
        }

        /** Handheld home: the description centred under the facts, the lines that fit; the right stick scrolls it. */
        private void centerDesc(Canvas c, float cx, float top, float bottom) {
            int vis = (int) ((bottom - top + (DESC_LH - DESC_SIZE)) / DESC_LH);
            if (vis < 1) return;
            float tw = Math.min(W - 240, 1500);
            if (descLines == null || descW != tw) { descLines = wrapAll(k.desc, tw, DESC_SIZE); descW = tw; }
            descVisible = vis;
            descLine = Math.max(0, Math.min(descLine, descLines.size() - vis));
            int ink = HandheldLook.ink2();
            for (int i = 0; i < vis && descLine + i < descLines.size(); i++) {
                // the last line shown fades when the text goes on
                boolean fade = i == vis - 1 && descLine + vis < descLines.size();
                text(c, descLines.get(descLine + i), cx, top + DESC_SIZE * 0.86f + i * DESC_LH, DESC_SIZE,
                        fade ? (ink & 0x00FFFFFF) | 0x8C000000 : ink, false, Paint.Align.CENTER);   // only two lines: still readable
            }
        }

        /** Handheld home: where this is, in small letters at the top left (the clock sits top right on its own). */
        private void handheldCorner(Canvas c) {
            if (k.crumb == null) return;
            String s = String.join("  ·  ", k.crumb.split("\n"));
            text(c, fit(s, W - 700, 28, false), 56, 74, 28, HandheldLook.ink2(), false, Paint.Align.LEFT);
        }

        /** Handheld home, a platform: its picture on a round stand in the middle, the name and its first fact under it. */
        private void handheldPlatform(Canvas c) {
            float cx = W / 2, size = 70, y = inner.bottom / U + 70 + size * 0.5f;
            text(c, fit(k.title, W - 200, size, true), cx, y, size, HandheldLook.ink(), true, Paint.Align.CENTER);
            if (!k.rows.isEmpty()) text(c, fit(k.rows.get(0)[1], W - 240, 34, false), cx, y + 62, 34, HandheldLook.ink2(), false, Paint.Align.CENTER);
        }

        /** B: over the picture that fills the screen: shades top and bottom, the bar, then name, facts, description and Play. */
        void drawFront(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setShader(new LinearGradient(0, 0, 0, 230 * U, 0x8C000000, 0x00000000, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, 230 * U, p);
            p.setShader(new LinearGradient(0, h * 0.34f, 0, h, new int[]{0x00000000, 0xB0000000, 0xEB000000}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, h * 0.34f, w, h, p);
            p.setShader(null);
            drawBar(c);
            float l = 80, bw = 470, right = W - 80;
            float textR = k.play != null ? right - bw - 60 : right;
            boolean hasDesc = k.desc != null && !k.desc.trim().isEmpty();
            // from the bottom up: three lines of description, the facts, the name
            float descB = H - 56, descT = hasDesc ? descB - 3 * DESC_LH + (DESC_LH - DESC_SIZE) : descB;
            // the facts can run onto a second line (a long genre or emulator name): everything above moves up for it
            float factsH = factsLines(textR - l - 40, 28) * 28 * 1.6f, factsT = descT - 22 - factsH;
            float size = 76, titleY = factsT - 18;
            p.setColor(WiiLook.accent());
            c.drawRoundRect(R(l, titleY - size * 0.8f, l + 14, titleY + 4), 7 * U, 7 * U, p);
            text(c, fit(k.title, textR - l - 40, size, true), l + 40, titleY, size, 0xFFFFFFFF, true, Paint.Align.LEFT);
            facts(c, l + 40, factsT, textR - l - 40, 28, 0xDDFFFFFF, false);
            if (hasDesc) {
                float tw = textR - l - 40;
                if (descLines == null || descW != tw) { descLines = wrapAll(k.desc, tw, DESC_SIZE); descW = tw; }
                descVisible = 3;
                descLine = Math.max(0, Math.min(descLine, descLines.size() - 3));
                for (int i = 0; i < 3 && descLine + i < descLines.size(); i++) {
                    boolean fade = i == 2 && descLine + 3 < descLines.size();
                    text(c, descLines.get(descLine + i), l + 40, descT + DESC_SIZE * 0.86f + i * DESC_LH, DESC_SIZE,
                            fade ? 0x66FFFFFF : 0xCCFFFFFF, false, Paint.Align.LEFT);
                }
            }
            if (k.play != null) playButton(c, right - bw / 2, H - 56 - PLAY_H, bw);
        }

        /** The description on a glass card filling the rest of the column; the right stick scrolls it when it is longer. */
        private void drawDesc(Canvas c, float l, float t, float rr, float b) {
            if (b - t < DESC_PAD * 2 + DESC_LH) return;
            float tw = rr - l - DESC_PAD * 2 - 18;
            if (descLines == null || descW != tw) { descLines = wrapAll(k.desc, tw, DESC_SIZE); descW = tw; }
            int vis = Math.max(1, (int) ((b - t - DESC_PAD * 2 + (DESC_LH - DESC_SIZE)) / DESC_LH));
            descVisible = vis;
            boolean more = descLines.size() > vis;
            // a card only as tall as its text when that is short, so a line or two does not sit in a big empty box
            float bottom = more ? b : Math.min(b, t + DESC_PAD * 2 + descLines.size() * DESC_LH - (DESC_LH - DESC_SIZE));
            WiiLook.glass(c, p, R(l, t, rr, bottom), 30 * U, U);
            descLine = Math.max(0, Math.min(descLine, descLines.size() - vis));
            float ty = t + DESC_PAD + DESC_SIZE * 0.86f;
            for (int i = 0; i < vis && descLine + i < descLines.size(); i++) {
                // the last line shown fades when the text goes on, instead of stopping hard
                boolean fade = i == vis - 1 && descLine + vis < descLines.size();
                int col = fade ? (WiiLook.ink2() & 0x00FFFFFF) | 0x59000000 : WiiLook.ink2();
                text(c, descLines.get(descLine + i), l + DESC_PAD, ty + i * DESC_LH, DESC_SIZE, col, false, Paint.Align.LEFT);
            }
            if (!more) return;
            // where in the text this is: a thin track with its thumb along the card's right edge
            float trackT = t + DESC_PAD, trackB = bottom - DESC_PAD, x = rr - 22;
            p.setColor((WiiLook.ink2() & 0x00FFFFFF) | 0x30000000);
            c.drawRoundRect(R(x, trackT, x + 6, trackB), 3 * U, 3 * U, p);
            float total = descLines.size(), th = Math.max(40, (trackB - trackT) * vis / total);
            float ty0 = trackT + (trackB - trackT - th) * descLine / Math.max(1, total - vis);
            p.setColor(WiiLook.accent());
            c.drawRoundRect(R(x, ty0, x + 6, ty0 + th), 3 * U, 3 * U, p);
        }
    }

    /** Back to the usual look (any show* call starts here, through setDark). */
    private void crossOff() {
        if (crossBg.getVisibility() != VISIBLE && !crossGame) return;
        crossGame = false;
        crossBg.setVisibility(GONE);
        crossFade.setVisibility(GONE);
        title.setVisibility(VISIBLE);
        hero.logoBottom = false;
        shade.setVisibility(GONE);
        info.setVisibility(GONE);
        chips.setVisibility(VISIBLE);
        hints.setVisibility(VISIBLE);
        hero.setVisibility(VISIBLE);
        blurBg(true);
        video.setFill(false);
        title.setGravity(Gravity.CENTER);
        desc.setGravity(Gravity.CENTER);
    }

    void startSaver(List<Library.Game> games) { saver.start(games); }

    /** Statistics page (the home statistics tile); any other show* call hides it again. */
    void showStats(StatsView.Stats s) {
        message.setVisibility(GONE);
        setDark(false);
        enter(ShelfView.STATS);
        stats.cross = ShelfView.cross ? (crossFollow != 0 ? crossFollow : 0xFF6D8299) : 0;
        stats.set(s);
        stats.setVisibility(VISIBLE);
        if (ShelfView.cross) { status.dark = true; status.invalidate(); }
    }

    void stopSaver() { saver.stop(); }

    /**
     * The layout is drawn on a 1920x1080 canvas. A screen taller than 16:9 has height to spare, so the logo and the
     * words grow with it, up to a quarter: on a small 4:3 upper screen they would otherwise come out tiny.
     */
    static float unit(int w, int h) {
        if (w <= 0) return 1f;
        float u = w / 1920f;
        if (bigBeside) return u;
        return u * Math.max(1f, Math.min(1.25f, h / (1080f * u)));
    }

    /**
     * This page is on the smaller of two unequal screens (a Duo with the screens swapped: the 4:3 lower one). There
     * the words do not grow with the height, which made them look oversized beside the launcher.
     */
    static boolean bigBeside;

    private static void place(View v, int x, int y) { v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight()); }

    private void setDark(boolean d) {
        crossOff();
        plazaOff();
        colours(d);
    }

    private void colours(boolean d) {
        dark = d;
        dots.setVisibility(d ? GONE : VISIBLE);
        bg.setVisibility(d && !lite ? VISIBLE : GONE);   // the blur costs the most to draw
        scrim.setVisibility(d ? VISIBLE : GONE);
        // d: a game's artwork is shown (always dark); otherwise follow the light/dark palette
        setBackgroundColor(d ? 0xFF0E1216 : Palette.topBg());
        title.setTextColor(d ? 0xFFFFFFFF : Palette.topTitle());
        desc.setTextColor(d ? 0xCCE6ECF2 : Palette.topText());
        message.setTextColor(Palette.topText());
        title.setShadowLayer(d ? 16 : 0, 0, 4, 0xAA000000);
        desc.setShadowLayer(d ? 8 : 0, 0, 2, 0x99000000);
        status.dark = d || Palette.dark;
        status.invalidate();
    }

    /**
     * A game with no picture at all: its platform's own backdrop in the light or dark palette, as on the home page,
     * instead of an empty black screen. The cross menu and the channel pages have backgrounds of their own.
     */
    private void plainGame(Library.Game g) {
        if (!dark || ShelfView.cross || ShelfView.pages || wantsVideo(g)) return;
        Library.Platform p = g.platform;
        colours(false);
        dots.set(p.accent(), p.isCustom() ? p.title() : p.name, Theme.background(p));
        chips.set(Palette.dark, gameTags);
        hints.set(Palette.dark, gameHints);
    }

    /** Starts loading the box art of the games either side of this one, so moving along shows them at once. */
    private void loadAround(Library.Game g) {
        // the shelf's own order (its sort), else the platform's
        List<?> list = shelfOrder != null && shelfOrder.contains(g) ? shelfOrder : g.platform != null ? g.platform.games : null;
        if (list == null) return;
        int i = list.indexOf(g);
        if (i < 0) return;
        for (int d : new int[]{1, -1, 2, -2, 3}) {
            int j = i + d;
            if (j < 0 || j >= list.size() || !(list.get(j) instanceof Library.Game)) continue;
            java.io.File box = art((Library.Game) list.get(j), "box_front");
            if (box != null) icons.image(box, 640, null);
        }
    }

    /** What the shelf shows, in its order (set before showGame). */
    List<?> shelfOrder;

    /** Fade and scale the new content in when the selection changes. */
    private void enter(Object item) {
        if (stats != null && item != ShelfView.STATS) stats.setVisibility(GONE);
        if (item != shown) stopVideo();
        if (item == shown) return;
        shown = item;
        if (item instanceof Library.Game && ShelfView.pages && layoutNow() == GAME_CENTER) loadAround((Library.Game) item);
        if (lite) {
            for (View v : new View[]{hero, title, chips, desc}) { v.animate().cancel(); v.setAlpha(1f); v.setTranslationY(0); }
            hero.setScaleX(1f);
            hero.setScaleY(1f);
            return;
        }
        for (View v : new View[]{hero, title, chips, desc}) {
            v.animate().cancel();
            v.setAlpha(0f);
        }
        hero.setScaleX(0.93f);
        hero.setScaleY(0.93f);
        hero.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(new DecelerateInterpolator(2f)).start();
        title.setTranslationY(16);
        title.animate().alpha(1f).translationY(0).setDuration(260).setStartDelay(40).start();
        chips.animate().alpha(1f).setDuration(260).setStartDelay(90).start();
        desc.animate().alpha(1f).setDuration(300).setStartDelay(130).start();
    }

    /** How a message is laid out: under the logo, as a page of text on its own, or beside a QR code. */
    private static final int MSG_LOGO = 0, MSG_TEXT = 1, MSG_QR = 2;
    private int msgLayout = MSG_LOGO;

    void showMessage(String m) {
        Bitmap logo = Theme.logo();
        if (logo != null) hero.setBitmap(HeroView.LOGO, logo); else hero.clear();
        message(m, MSG_LOGO);
    }

    /** Changes the words under the logo while that message is up (the scan's progress); otherwise nothing. */
    void updateMessage(String m) {
        if (message.getVisibility() == VISIBLE && msgLayout == MSG_LOGO && !m.contentEquals(message.getText())) message.setText(m);
    }

    /** A longer text (a step of the welcome guide) filling the screen, lines aligned on the left. */
    void showText(String m) {
        hero.clear();
        message(m, MSG_TEXT);
    }

    /** A long text (a game's whole description) on a card; {@link #scrollText} moves it when it is taller than the screen. */
    void showLongText(String m) {
        showText(m);
        message.scrollTo(0, 0);
    }

    /** The right stick: the description on a style 2 game page, otherwise a long text when one is up. */
    boolean scrollDesc(int dir) {
        if (message.getVisibility() == VISIBLE && msgLayout == MSG_TEXT) return scrollText(dir);
        if (plaza.getVisibility() == VISIBLE && plazaGame) { boolean m = plaza.scrollDesc(dir); plazaFront.invalidate(); return m; }
        return scrollDescView(dir);
    }

    /** The game's whole description, and the first of its lines shown in the two-line text under the name. */
    private String descFull;
    private int descLineAt;

    /**
     * Duo Launcher 1 and PSP style: the description is two lines cut short with "…"; the right stick moves it a line
     * at a time by showing it from a later line on, so the "…" still says when there is more.
     */
    private boolean scrollDescView(int dir) {
        if (descFull == null || descFull.isEmpty() || desc.getVisibility() != VISIBLE || !(shown instanceof Library.Game)) return false;
        int w = desc.getWidth() - desc.getTotalPaddingLeft() - desc.getTotalPaddingRight();
        if (w <= 0) return false;
        android.text.StaticLayout sl = android.text.StaticLayout.Builder.obtain(descFull, 0, descFull.length(), desc.getPaint(), w)
                .setLineSpacing(desc.getLineSpacingExtra(), desc.getLineSpacingMultiplier()).build();
        int max = Math.max(0, sl.getLineCount() - desc.getMaxLines());
        int n = Math.max(0, Math.min(max, descLineAt + dir));
        if (n == descLineAt) return false;
        descLineAt = n;
        desc.setText(descFull.substring(sl.getLineStart(n)));
        return true;
    }

    /** Scrolls the long text by about a third of the card; false when it is already at that end (or fits). */
    boolean scrollText(int dir) {
        android.text.Layout l = message.getLayout();
        if (message.getVisibility() != VISIBLE || msgLayout != MSG_TEXT || l == null) return false;
        int view = message.getHeight() - message.getPaddingTop() - message.getPaddingBottom();
        int max = Math.max(0, l.getHeight() - view);
        int y = Math.max(0, Math.min(max, message.getScrollY() + dir * Math.max(1, view / 3)));
        if (y == message.getScrollY()) return false;
        message.scrollTo(0, y);
        return true;
    }

    /** A QR code on the left (the Wi-Fi page address) and its explanation on the right. */
    void showQr(Bitmap qr, String m) {
        hero.setBitmap(HeroView.PIXEL, qr);
        message(m, MSG_QR);
    }

    private void message(String m, int layout) {
        stopVideo();
        shown = null;
        setDark(false);
        msgLayout = layout;
        dots.set(0xFF6C5CE7, "", Theme.toolBackground("launcher"));
        title.setText("");
        chips.set(false);
        desc.setText("");
        hints.set(false);
        message.setGravity(layout == MSG_LOGO ? Gravity.CENTER : Gravity.START | Gravity.CENTER_VERTICAL);
        // a page of text sits on a card, so the backdrop's drawings never run through the lines
        if (layout == MSG_LOGO) {
            message.setBackground(null);
            message.setPadding(0, 0, 0, 0);
        } else {
            android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
            float u = getWidth() > 0 ? getWidth() / 1920f : 1f;
            card.setCornerRadius(36 * u);
            card.setColor((Palette.card() & 0x00FFFFFF) | 0xEB000000);
            message.setBackground(card);
            int pad = (int) (48 * u);
            message.setPadding(pad, pad, pad, pad);
        }
        message.scrollTo(0, 0);
        message.setText(m);
        message.setVisibility(VISIBLE);
        requestLayout();
    }

    /** @param list "recent", "favorites" or "search" for those game lists, null for a platform or folder */
    void showPlatform(Library.Platform p, String emu, String list) {
        message.setVisibility(GONE);
        setDark(false);
        enter(p);
        boolean recent = list != null, genre = "genre".equals(list);
        String label = genre ? p.title() : "favorites".equals(list) ? ShelfView.toolName("favorites", t(S.FAVORITES)) : ShelfView.toolName("recent", t(S.RECENT));
        if (recent) {
            refreshFan(p);
            boolean fav = "favorites".equals(list);
            dots.set(genre ? p.accent() : fav ? ShelfView.FAVORITES_COLOR : 0xFFF2A93B, label, Theme.toolBackground(genre ? "custom" : fav ? "favorites" : "recent"));
        } else {
            hero.setDrawable(ConsoleDrawable.of(p, true));
            dots.set(p.accent(), p.isCustom() ? p.title() : p.name, Theme.background(p));
        }
        boolean native_ = p.system.equals("ANDROID") || p.system.equals("APPS") || p.system.equals("SHORTCUTS") || p.isCustom();
        title.setText(recent ? label : p.title());
        if (genre && emu != null) chips.set(Palette.dark, I18n.f(S.GAMES_COUNT, p.games.size()), emu);
        else if (recent || native_ || emu == null) chips.set(Palette.dark, I18n.f(S.GAMES_COUNT, p.games.size()));
        else chips.set(Palette.dark, I18n.f(S.GAMES_COUNT, p.games.size()), "▶ " + emu);
        desc.setText("");
        desc.setVisibility(GONE);
        if (p.isCustom()) hints.set(Palette.dark, "A|" + t(S.OPEN), "Y|" + t(S.EDIT_FOLDER));
        else if (recent || native_) hints.set(Palette.dark, "A|" + t(S.OPEN));
        else hints.set(Palette.dark, "A|" + t(S.OPEN), "Y|" + t(S.PLATFORM_EMULATOR));
        if (ShelfView.cross) {
            if (genre) hero.setDrawable(ConsoleDrawable.of(p, true));
            else if (recent) {
                Bitmap ic = CrossLook.icon("favorites".equals(list) ? "favorites" : "search".equals(list) ? "search" : "recent");
                if (ic == null) ic = Theme.toolIcon("favorites".equals(list) ? "favorites" : "recent");
                hero.setDrawable(new ConsoleDrawable("recent", ic, true));
            } else hero.setDrawable(ConsoleDrawable.of(p, true));
            String line = I18n.f(S.GAMES_COUNT, p.games.size()) + (recent || native_ || emu == null ? "" : "  ·  ▶ " + emu);
            crossStyle(false, recent && !genre ? ("favorites".equals(list) ? ShelfView.FAVORITES_COLOR : ShelfView.RECENT_COLOR) : p.accent(), line);
        }
        plaza.tint(p.accent());
        String crumb = t(S.HOME) + "\n" + (recent ? label : p.title());
        if (genre && emu != null) plazaStyle(false, crumb, "|" + I18n.f(S.GAMES_COUNT, p.games.size()), "clock|" + emu);
        else plazaStyle(false, crumb, "|" + I18n.f(S.GAMES_COUNT, p.games.size()), recent || native_ || emu == null ? null : "chip|" + emu);
        requestLayout();
    }

    /** The Settings or Search tile on the home page. */
    /** Free space lines for the storage tile ("TF card 32.3 GB free of 460.9 GB" …). */
    static String[] storageInfo = new String[0];

    void showTool(Object which) {
        if (which == ShelfView.STORAGE) { showStorageTool(); return; }
        boolean settings = which == ShelfView.SETTINGS, desktop = which == ShelfView.DESKTOP, random = which == ShelfView.RANDOM,
                add = which == ShelfView.ADD;
        message.setVisibility(GONE);
        setDark(false);
        enter(which);
        String name = settings ? "settings" : desktop ? "desktop" : random ? "random" : add ? "add" : "search";
        Bitmap icon = Theme.toolIcon(name);
        if (icon == null && desktop) { name = "apps"; icon = Theme.toolIcon(name); }
        if (icon == null && random) { name = "recent"; icon = Theme.toolIcon(name); }
        if (icon != null) hero.setDrawable(new ConsoleDrawable(name, icon, true));
        else hero.setDrawable(new ConsoleDrawable(settings ? "gear" : desktop ? "apps" : "search", null, true));
        String label = add ? ShelfView.toolName("add", t(S.NEW_ITEM)) : settings ? ShelfView.toolName("settings", t(S.SETTINGS))
                : desktop ? ShelfView.toolName("desktop", t(S.ANDROID_DESKTOP)) : random ? ShelfView.toolName("random", t(S.RANDOM_GAME))
                : ShelfView.toolName("search", t(S.SEARCH));
        dots.set(add ? ShelfView.FAVORITES_COLOR : settings ? 0xFF6D8299 : desktop ? ShelfView.DESKTOP_COLOR : random ? ShelfView.RANDOM_COLOR : 0xFF2F8BFF, label, Theme.toolBackground(name));
        title.setText(label);
        if (add) chips.set(Palette.dark, t(S.NEW_ITEM_HINT));
        else if (settings) chips.set(Palette.dark, t(S.SETTINGS_HINT), I18n.name());
        else if (desktop) chips.set(Palette.dark, t(S.DESKTOP_HINT));
        else if (random) chips.set(Palette.dark, t(S.RANDOM_HINT));
        else chips.set(Palette.dark, t(S.SEARCH_HINT));
        desc.setText("");
        desc.setVisibility(GONE);
        hints.set(Palette.dark, "A|" + t(S.OPEN));
        if (ShelfView.cross) {
            Bitmap w = CrossLook.icon(add ? "add" : name);
            hero.setDrawable(new ConsoleDrawable(name, w != null ? w : icon != null ? icon : Theme.toolIcon("apps"), true));
            String line = add ? t(S.NEW_ITEM_HINT) : settings ? t(S.SETTINGS_HINT) + "  ·  " + I18n.name() : desktop ? t(S.DESKTOP_HINT) : random ? t(S.RANDOM_HINT) : t(S.SEARCH_HINT);
            crossStyle(false, add ? ShelfView.FAVORITES_COLOR : settings ? 0xFF6D8299 : desktop ? ShelfView.DESKTOP_COLOR : random ? ShelfView.RANDOM_COLOR : 0xFF2F8BFF, line);
        }
        plaza.tint(0xFF2F8BFF);
        plazaStyle(false, t(S.HOME) + "\n" + label, "|" + (add ? t(S.NEW_ITEM_HINT) : settings ? t(S.SETTINGS_HINT) : desktop ? t(S.DESKTOP_HINT) : random ? t(S.RANDOM_HINT) : t(S.SEARCH_HINT)),
                settings ? "|" + I18n.name() : null);
        requestLayout();
    }

    /** The "add shortcut" tile in the Shortcuts folder: what it does, and that apps can add them too. */
    void showAddShortcut() {
        message.setVisibility(GONE);
        setDark(false);
        enter(ShelfView.ADD_CUT);
        int color = ShelfView.toolColor("apps", 0xFF5B7FE0);
        hero.setDrawable(new ConsoleDrawable("apps", Theme.toolIcon("apps"), true));
        String label = t(S.CUT_ADD);
        dots.set(color, label, Theme.toolBackground("apps"));
        title.setText(label);
        chips.set(Palette.dark, t(S.SHORTCUTS));
        desc.setText(t(S.H_CUT_ADD));
        desc.setVisibility(VISIBLE);
        hints.set(Palette.dark, "A|" + t(S.OPEN));
        plaza.tint(color);
        plazaStyle(false, t(S.SHORTCUTS) + "\n" + label, "|" + t(S.H_CUT_ADD), null);
        requestLayout();
    }

    /** The cross menu's tools category: its icon, its name and the tools inside. */
    void showToolbox(Object key, String names) {
        message.setVisibility(GONE);
        setDark(false);
        enter(key);
        Bitmap icon = CrossLook.icon("toolbox");
        if (icon == null) icon = Theme.toolIcon("toolbox");
        hero.setDrawable(new ConsoleDrawable("toolbox", icon, true));
        String label = t(S.CROSS_TOOLS);
        dots.set(0xFF6D8299, label, Theme.toolBackground("settings"));
        title.setText(label);
        chips.set(Palette.dark, names);
        desc.setText("");
        desc.setVisibility(GONE);
        hints.set(Palette.dark, "A|" + t(S.OPEN));
        crossStyle(false, 0xFF6D8299, names);
        requestLayout();
    }

    private void showStorageTool() {
        message.setVisibility(GONE);
        setDark(false);
        enter(ShelfView.STORAGE);
        Bitmap icon = Theme.toolIcon("storage");
        hero.setDrawable(icon != null ? new ConsoleDrawable("storage", icon, true) : new ConsoleDrawable("apps", Theme.toolIcon("apps"), true));
        String label = ShelfView.toolName("storage", t(S.STORAGE));
        dots.set(ShelfView.STORAGE_COLOR, label, Theme.toolBackground("storage"));
        title.setText(label);
        chips.set(Palette.dark, storageInfo);
        desc.setText("");
        desc.setVisibility(GONE);
        hints.set(Palette.dark, "A|" + t(S.OPEN), "Y|" + t(S.EDIT_FOLDER));
        if (ShelfView.cross) {
            Bitmap w = CrossLook.icon("storage");
            if (w != null) icon = w;
            hero.setDrawable(icon != null ? new ConsoleDrawable("storage", icon, true) : new ConsoleDrawable("apps", Theme.toolIcon("apps"), true));
            crossStyle(false, ShelfView.STORAGE_COLOR, String.join("  ·  ", storageInfo));
        }
        plaza.tint(ShelfView.STORAGE_COLOR);
        String[] rows = new String[storageInfo.length];
        for (int i = 0; i < rows.length; i++) rows[i] = "storage|" + storageInfo[i];
        plazaStyle(false, t(S.HOME) + "\n" + label, rows);
        requestLayout();
    }

    /**
     * @param emu    emulator label, or null for Android games and apps
     * @param played play-time and last-played tags, empty when never played from here
     */
    /** A screenshot filling the upper screen, with its date as the title. */
    void showPicture(File f, String caption) {
        stopVideo();
        message.setVisibility(GONE);
        enter(f);
        setDark(true);
        hero.clear();
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inSampleSize = f.length() > 3_000_000 ? 2 : 1;
        Bitmap pic = android.graphics.BitmapFactory.decodeFile(f.getPath(), o);
        bg.setImageBitmap(pic);              // blurred behind, sharp in the middle
        if (pic != null) hero.setBitmap(HeroView.CARD, pic);
        title.setText(caption);
        chips.set(true);
        desc.setText("");
        desc.setVisibility(GONE);
        hints.set(true, "B|" + t(S.BACK));
        requestLayout();
    }

    /** The newest screenshot or save-state picture of the game shown, replacing its background art. */
    void showLastShot(Library.Game g, File f) {
        if (shown != g || f == null) return;
        Bitmap b = icons.image(f, 640, () -> showLastShot(g, f));
        if (b == null) return;
        bg.setImageBitmap(b);
        bg.setAlpha(0f);
        bg.animate().alpha(1f).setDuration(350).start();
        if (plazaGame) { bg.setVisibility(VISIBLE); hero.setVisibility(GONE); }
    }

    void showGame(Library.Game g, String emu, String... played) {
        message.setVisibility(GONE);
        boolean fresh = shown != g, artJustFound = artFoundFor == g;
        artFoundFor = null;
        lastEmu = emu;
        lastPlayed = played;
        // from one game without pictures to the next: no black in between while the next one's are looked for
        boolean plain = shown instanceof Library.Game && !dark && !g.known(ART_KINDS);
        setDark(true);
        enter(g);
        title.setText(g.title);
        List<String> tags = new ArrayList<>();
        tags.add(g.platform.title());
        String kind = Series.label(g), gen = g.genre != null ? Genres.name(g.genre) : null;
        if (gen != null || kind != null) tags.add(gen == null ? kind : kind == null ? gen : gen + " · " + kind);
        if (emu != null) tags.add("▶ " + emu);
        for (String s : played) if (s != null) tags.add(s);
        gameTags = tags.toArray(new String[0]);
        chips.set(true, gameTags);
        String text = g.description.replace("\\n", " ").replace('\n', ' ');
        String note = prefs != null && g.path != null ? prefs.getString("note:" + g.key(), null) : null, why = extra.get(g);
        if (note != null) text = "✎ " + note + (text.isEmpty() ? "" : "\n" + text);
        if (why != null) text = "✦ " + why + (text.isEmpty() ? "" : "\n" + text);
        desc.setText(text);
        descFull = text;
        descLineAt = 0;
        desc.setVisibility(text.isEmpty() ? GONE : VISIBLE);
        gameHints = emu != null ? new String[]{"A|" + t(S.PLAY), "Y|" + t(S.GAME_MENU)} : new String[]{"A|" + t(S.OPEN)};
        hints.set(true, gameHints);
        if (fresh) {
            bg.setImageDrawable(null);
            hero.clear();
        }
        if (plain) plainGame(g);
        refreshGameImages(g);
        if ((fresh || artJustFound) && wantsVideo(g) && !(ShelfView.pages && layoutNow() == GAME_CENTER)) {
            startVideo = () -> {
                File v = shown == g && !quiet ? g.asset("video") : null;
                if (v != null) { video.play(v); crossBg.invalidate(); }
            };
            postDelayed(startVideo, displayMode(g).equals("video") ? 500 : 1800);
        }
        crossArt = art(g, "background") != null;
        crossPic = crossArt || wantsVideo(g);
        hero.logoBottom = ShelfView.cross && crossWindow;
        if (ShelfView.cross) crossStyle(true, g.platform.accent(), String.join("  ·  ", tags));
        plaza.tint(g.platform.accent());
        hintsPlay = emu != null ? t(S.PLAY) : t(S.OPEN);
        String genreLine = gen == null ? kind : kind == null ? gen : gen + " · " + kind;
        plazaStyle(true, t(S.HOME) + "\n" + g.platform.title() + "\n" + g.title,
                genreLine == null ? null : "controller|" + genreLine,
                played.length > 0 && played[0] != null ? "clock|" + played[0].replace("⏱ ", "") : null,
                played.length > 1 && played[1] != null ? "calendar|" + played[1].replace("⏱ ", "") : null,
                emu == null ? null : "chip|" + emu);
        requestLayout();
    }

    // ---- a game's pictures are looked for on the card off the main thread: right after a big copy the card can
    // answer slowly, and a screen waiting on it for five seconds is closed by Android as not responding ----

    static final String[] ART_KINDS = {"box_front", "background", "logo", "video"};
    private static final java.util.concurrent.ExecutorService artLookup = java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.Set<Library.Game> looking = new java.util.HashSet<>();
    private Library.Game artFoundFor;
    private String lastEmu;
    private String[] lastPlayed = new String[0], gameTags = new String[0], gameHints = new String[0];

    /** The picture if it was already looked up; otherwise null for now, and the game is shown again when it is found. */
    private File art(Library.Game g, String kind) {
        if (g.known(kind)) return g.asset(kind);
        if (looking.add(g)) artLookup.execute(() -> {
            // a card read failing part-way must not leave the game marked as being looked up for good
            try { for (String k : ART_KINDS) g.asset(k); } catch (RuntimeException ignored) { }
            post(() -> {
                looking.remove(g);
                if (shown == g) { artFoundFor = g; showGame(g, lastEmu, lastPlayed); }
                else invalidate();
            });
        });
        return null;
    }

    private void refreshFan(Library.Platform recent) {
        if (shown != recent || ShelfView.cross) return;   // the cross menu shows its white icon instead
        Bitmap[] tiles = new Bitmap[Math.min(5, recent.games.size())];
        for (int i = 0; i < tiles.length; i++) tiles[i] = icons.tile(recent.games.get(i), () -> refreshFan(recent));
        hero.setFan(tiles);
    }

    private void refreshGameImages(Library.Game g) {
        if (shown != g) return;
        Runnable again = () -> refreshGameImages(g);
        File box = art(g, "box_front"), back = art(g, "background"), logo = art(g, "logo");
        if (!g.known(ART_KINDS)) return;   // shown again once the look-up is done
        if (box == null && back == null && logo == null && (icons.failed("icon:" + g.key()) || !Icons.mayHaveIcon(g))) plainGame(g);

        if (bg.getDrawable() == null) {
            Bitmap bb = icons.image(back != null ? back : box, 640, again);
            if (bb == null && back == null && box == null) bb = icons.romIcon(g, again);
            if (bb != null) {
                bg.setImageBitmap(bb);
                bg.setAlpha(0f);
                bg.animate().alpha(1f).setDuration(350).start();
                if (plazaGame && crossArt) { bg.setVisibility(VISIBLE); hero.setVisibility(GONE); }
            }
        }
        if (hero.mode() == HeroView.NONE) {
            if (logo != null && !displayMode(g).equals("cover")) {
                Bitmap b = icons.image(logo, 1200, again);
                if (b != null) { hero.setBitmap(HeroView.LOGO, b); return; }
                if (!icons.failed("img:1200:" + logo.getPath())) return;
            }
            if (box != null) {
                Bitmap b = icons.image(box, 1000, again);
                if (b != null) { hero.setBitmap(HeroView.CARD, b); return; }
                if (!icons.failed("img:1000:" + box.getPath())) return;
            }
            Bitmap b = icons.romIcon(g, again);
            if (b != null) hero.setBitmap(HeroView.PIXEL, b);
            else if (icons.failed("icon:" + g.key())) hero.setDrawable(ConsoleDrawable.of(g.platform, true));
        }
    }

    /** Clock and battery, top right. */
    static final int BAT_CLASSIC = 0, BAT_CELLS = 1, BAT_RING = 2, BAT_NUMBER = 3, BAT_OFF = 4;
    /** The battery's look (Settings › Look › Battery), its colour (0 = the style's own) and whether its percentage shows. */
    static int batStyle = BAT_CLASSIC, batColor = 0;
    static boolean batPercent = true, batPctRight = false, wifiShow = true, wifiRight = false;
    static final int[] BAT_COLORS = {0, 0xFF3FBF4F, 0xFF2F8BFF, 0xFFF2994A, 0xFFE86AA6, 1};

    /** The fill of the battery: the cells of the 3DS look are green unless another colour was picked. */
    private static int batColor(int fg) {
        int c = BAT_COLORS[Math.max(0, Math.min(BAT_COLORS.length - 1, batColor))];
        if (c == 0) return batStyle == BAT_CELLS || batStyle == BAT_RING ? BAT_COLORS[1] : fg;
        return c == 1 ? fg : c;
    }

    void refreshStatus() { status.invalidate(); }

    /**
     * The clock, Wi-Fi and battery, drawn from the right edge leftwards: battery and its percentage (on the side the
     * player picked), the Wi-Fi fan, then the time. {@link #contentLeft} and {@link #contentRight} say where it all
     * went, so the pill behind it on the channel pages can fit it with even room on both sides.
     */
    private static final class StatusView extends View {
        boolean dark;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final android.content.BroadcastReceiver net = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { if (wifiShow) invalidate(); }
        };

        StatusView(Context c) { super(c); }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            IntentFilter f = new IntentFilter(android.net.wifi.WifiManager.RSSI_CHANGED_ACTION);
            f.addAction(android.net.wifi.WifiManager.NETWORK_STATE_CHANGED_ACTION);
            f.addAction(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION);
            try { getContext().registerReceiver(net, f); } catch (RuntimeException ignored) { }
        }

        @Override protected void onDetachedFromWindow() {
            try { getContext().unregisterReceiver(net); } catch (RuntimeException ignored) { }
            super.onDetachedFromWindow();
        }

        /** Wi-Fi strength as 0-3 lit arcs, or -1 when not connected to one. */
        private int wifiLevel() {
            try {
                android.net.ConnectivityManager cm = getContext().getSystemService(android.net.ConnectivityManager.class);
                android.net.NetworkCapabilities nc = cm == null ? null : cm.getNetworkCapabilities(cm.getActiveNetwork());
                if (nc == null || !nc.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)) return -1;
                android.net.wifi.WifiManager wm = getContext().getApplicationContext().getSystemService(android.net.wifi.WifiManager.class);
                @SuppressWarnings("deprecation") int rssi = wm.getConnectionInfo().getRssi();
                int lv = wm.calculateSignalLevel(rssi), max = Math.max(1, wm.getMaxSignalLevel());
                return Math.max(1, Math.round(lv * 3f / max));
            } catch (RuntimeException e) {
                return -1;
            }
        }

        @Override protected void onDraw(Canvas c) {
            float h = getHeight(), w = getWidth();
            int fg = dark ? 0xFFFFFFFF : 0xFF3A4654, faint = (fg & 0x00FFFFFF) | (dark ? 0x40000000 : 0x2E000000);
            Intent bat = getContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int pct = 0;
            boolean charging = false;
            if (bat != null) {
                int lv = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, 0), sc = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                pct = lv * 100 / Math.max(1, sc);
                int st = bat.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
                charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            }
            int col = batColor(fg);
            if (charging && batColor == 0 && batStyle == BAT_CLASSIC) col = 0xFF3FBF6F;
            boolean low = pct <= 15 && !charging;
            if (low) col = 0xFFE5484D;
            // room between the groups (clock, Wi-Fi, battery), so each reads on its own; less between a battery and its number
            float gap = h * 0.5f, near = h * 0.2f, base = h * 0.68f;
            float x = w - h * 0.06f, right = x;
            p.setTypeface(Theme.font(true));
            p.setTextAlign(Paint.Align.RIGHT);
            String pctText = (charging ? "⚡" : "") + pct + "%";
            boolean showPct = batStyle == BAT_NUMBER || batStyle != BAT_OFF && batPercent;
            boolean icon = batStyle == BAT_CLASSIC || batStyle == BAT_CELLS || batStyle == BAT_RING;
            if (showPct && batPctRight && icon) { x = pctAt(c, pctText, x, base, h, fg) - near; }
            if (icon) x = battery(c, x, h, pct, col, fg, faint);
            if (showPct && (!batPctRight || !icon)) {
                if (icon) x -= near;
                x = pctAt(c, pctText, x, base, h, batStyle == BAT_NUMBER ? col : fg);
            } else if (charging && icon && !showPct) {
                p.setColor(fg);
                p.setTextSize(h * 0.5f);
                c.drawText("⚡", x - h * 0.12f, base, p);
                x -= h * 0.12f + p.measureText("⚡");
            }
            if (batStyle != BAT_OFF) x -= gap;
            int level = wifiShow ? wifiLevel() : -2;
            if (wifiShow && wifiRight) x = wifi(c, x, h, level, fg, faint) - gap;
            p.setColor(fg);
            p.setTextAlign(Paint.Align.RIGHT);
            p.setTextSize(h * 0.52f);
            String time = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, Locale.forLanguageTag(I18n.code())).format(new Date());
            c.drawText(time, x, base, p);
            float left = x - p.measureText(time);
            if (wifiShow && !wifiRight) left = wifi(c, left - gap, h, level, fg, faint);
            if (Math.abs(left - contentLeft) > 0.5f || Math.abs(right - contentRight) > 0.5f) {
                contentLeft = left;
                contentRight = right;
                if (onWidth != null) onWidth.run();
            }
        }

        private float pctAt(Canvas c, String s, float x, float base, float h, int color) {
            p.setColor(color);
            p.setTextSize(h * 0.48f);
            p.setTextAlign(Paint.Align.RIGHT);
            c.drawText(s, x, base, p);
            return x - p.measureText(s);
        }

        /** The battery icon with its right edge at {@code x}; returns its left edge. */
        private float battery(Canvas c, float x, float h, int pct, int col, int fg, int faint) {
            if (batStyle == BAT_RING) {
                float rad = h * 0.27f, cx = x - rad - h * 0.045f, cy = h / 2;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.09f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(faint);
                c.drawCircle(cx, cy, rad, p);
                p.setColor(col);
                r.set(cx - rad, cy - rad, cx + rad, cy + rad);
                c.drawArc(r, -90, 360f * pct / 100f, false, p);
                p.setStrokeCap(Paint.Cap.BUTT);
                p.setStyle(Paint.Style.FILL);
                return cx - rad - h * 0.045f;
            }
            if (batStyle == BAT_CLASSIC) {
                float bh = h * 0.5f, bw = bh * 2.1f, tip = h * 0.06f, bx = x - tip - h * 0.02f - bw, by = (h - bh) / 2;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.05f);
                p.setColor(fg);
                r.set(bx, by, bx + bw, by + bh);
                c.drawRoundRect(r, bh * 0.25f, bh * 0.25f, p);
                p.setStyle(Paint.Style.FILL);
                r.set(bx + bw + h * 0.02f, by + bh * 0.3f, bx + bw + h * 0.02f + tip, by + bh * 0.7f);
                c.drawRoundRect(r, h * 0.02f, h * 0.02f, p);
                float in = h * 0.07f;
                p.setColor(col);
                r.set(bx + in, by + in, bx + in + (bw - in * 2) * pct / 100f, by + bh - in);
                c.drawRoundRect(r, bh * 0.12f, bh * 0.12f, p);
                return bx;
            }
            // the 3DS look: a soft rounded case, a separate nub, and evenly spaced cells with a little shine on top
            float bh = h * 0.54f, bw = bh * 2.0f, sw = h * 0.05f, nubW = h * 0.07f, nubGap = h * 0.035f;
            float bx = x - nubW - nubGap - bw, by = (h - bh) / 2, rad = bh * 0.3f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setColor(fg);
            r.set(bx, by, bx + bw, by + bh);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.FILL);
            r.set(bx + bw + nubGap, by + bh * 0.32f, bx + bw + nubGap + nubW, by + bh * 0.68f);
            c.drawRoundRect(r, nubW * 0.45f, nubW * 0.45f, p);
            int cells = 4, lit = pct <= 0 ? 0 : Math.max(1, Math.min(cells, Math.round(pct / 25f)));
            float pad = sw / 2 + h * 0.045f, cg = h * 0.04f;
            float ix = bx + pad, iy = by + pad, iw = bw - pad * 2, ih = bh - pad * 2, cw = (iw - cg * (cells - 1)) / cells;
            float cr = Math.min(cw, ih) * 0.28f;
            for (int i = 0; i < cells; i++) {
                float cx = ix + i * (cw + cg);
                r.set(cx, iy, cx + cw, iy + ih);
                if (i < lit) {
                    p.setShader(new LinearGradient(0, iy, 0, iy + ih, WiiLook.mix(col, 0xFFFFFFFF, 0.38f), col, Shader.TileMode.CLAMP));
                    c.drawRoundRect(r, cr, cr, p);
                    p.setShader(null);
                } else {
                    p.setColor(faint);
                    c.drawRoundRect(r, cr, cr, p);
                }
            }
            return bx;
        }

        private final android.graphics.Path wpath = new android.graphics.Path();

        /**
         * Wi-Fi as a solid fan cut into three bands, lit from the point outwards by strength; faint when not connected.
         * Filled bands with soft corners read more cleanly at this size than thin arcs.
         */
        private float wifi(Canvas c, float x, float h, int level, int fg, int faint) {
            float R = h * 0.56f, half = R * 0.7071f, cx = x - half, by = h / 2 + R * 0.4f, cut = h * 0.045f;
            p.setStyle(Paint.Style.FILL);
            p.setPathEffect(new android.graphics.CornerPathEffect(h * 0.035f));
            for (int i = 0; i < 3; i++) {
                float in = i == 0 ? 0 : R * i / 3f + cut / 2, out = R * (i + 1) / 3f - (i == 2 ? 0 : cut / 2);
                wpath.reset();
                if (in <= 0) wpath.moveTo(cx, by);
                else { r.set(cx - in, by - in, cx + in, by + in); wpath.arcTo(r, -45, -90, true); }
                r.set(cx - out, by - out, cx + out, by + out);
                wpath.arcTo(r, -135, 90, false);
                wpath.close();
                p.setColor(level > i ? fg : faint);
                c.drawPath(wpath, p);
            }
            p.setPathEffect(null);
            return x - 2 * half;
        }

        /** Where the clock starts and the battery ends, from this view's left edge: the pill behind is sized to fit. */
        float contentLeft = -1, contentRight = -1;
        Runnable onWidth;
    }
}
