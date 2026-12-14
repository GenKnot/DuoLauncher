package com.duo.launcher;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewOutlineProvider;

import java.io.File;

/** A game's video snap on the upper screen, looping quietly over its cover art. */
final class VideoPane extends TextureView implements TextureView.SurfaceTextureListener {
    private MediaPlayer player;
    /** The start being set up off the main thread; replaced or cleared when it should no longer show. */
    private Object starting;
    /**
     * Opening, stopping and freeing a player wait on the media service: 40-70 ms on the Duo, far longer on some
     * handhelds, felt as a stuck cursor when it happens on the main thread. One thread keeps them in order.
     */
    private static final java.util.concurrent.ExecutorService media = java.util.concurrent.Executors.newSingleThreadExecutor();

    private static void free(MediaPlayer mp) {
        media.execute(() -> {
            try { mp.stop(); } catch (RuntimeException ignored) { }
            try { mp.release(); } catch (RuntimeException ignored) { }
        });
    }
    private Surface surface;
    private File pending;
    private int videoW, videoH;
    private Runnable onShow, onHide;

    /** 0 silent, 0.35 low, 1 normal (Settings › Look and sound › Video preview volume). */
    static volatile float volume = 1f;

    VideoPane(Context c) {
        super(c);
        setSurfaceTextureListener(this);
        setOpaque(false);
        setAlpha(0f);
        setVisibility(GONE);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                // round the corners of the area the picture actually covers
                float[] r = videoRect();
                o.setRoundRect((int) r[0], (int) r[1], (int) r[2], (int) r[3], 24 * getWidth() / 1120f);
            }
        });
        setClipToOutline(true);
    }

    /** onShow/onHide let the owner fade the cover art out and back in. */
    void setCallbacks(Runnable onShow, Runnable onHide) {
        this.onShow = onShow;
        this.onHide = onHide;
    }

    void play(File f) {
        stop();
        pending = f;
        setVisibility(VISIBLE);
        if (surface != null) start();
    }

    void stop() {
        pending = null;
        starting = null;
        animate().cancel();
        setAlpha(0f);
        if (player != null) {
            free(player);
            player = null;
            if (onHide != null) onHide.run();
        }
        setVisibility(GONE);
    }

    private void start() {
        File f = pending;
        Surface s = surface;
        if (f == null || s == null) return;
        Object token = new Object();
        starting = token;
        media.execute(() -> {
            MediaPlayer mp = new MediaPlayer();
            try {
                mp.setDataSource(f.getPath());
                mp.setSurface(s);
                mp.setLooping(true);
                mp.setVolume(volume, volume);
            } catch (Exception e) {
                free(mp);
                post(() -> { if (starting == token) stop(); });
                return;
            }
            post(() -> {
                if (starting != token || surface != s) { free(mp); return; }
                starting = null;
                begin(mp);
            });
        });
    }

    /** On the main thread, with the file and surface already set: listens, then prepares without waiting. */
    private void begin(MediaPlayer mp) {
        player = mp;
        try {
            mp.setOnVideoSizeChangedListener((m, w, h) -> { videoW = w; videoH = h; fit(); });
            mp.setOnPreparedListener(m -> {
                if (player != m) return;
                m.start();
                // a player that never reports its first frame is shown anyway a moment later
                postDelayed(() -> { if (player == m && getAlpha() == 0f) reveal(); }, 1500);
            });
            // shown once its first frame is drawn: until then the view still holds the last frame of the video
            // played before (another game's), which would show under this game's name
            mp.setOnInfoListener((m, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && player == m && getAlpha() == 0f) reveal();
                return false;
            });
            mp.setOnErrorListener((m, what, extra) -> { stop(); return true; });
            mp.prepareAsync();
        } catch (Exception e) {
            stop();
        }
    }

    private void reveal() {
        animate().alpha(1f).setDuration(450).start();
        if (onShow != null) onShow.run();
    }

    /** Left, top, right, bottom of the letterboxed video inside this view. */
    private float[] videoRect() {
        float w = getWidth(), h = getHeight();
        if (videoW <= 0 || videoH <= 0 || w <= 0 || h <= 0) return new float[]{0, 0, w, h};
        float k = fill ? Math.max(w / videoW, h / videoH) : Math.min(w / videoW, h / videoH), dw = videoW * k, dh = videoH * k;
        return new float[]{(w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2};
    }

    /** Fill the whole view (cropping the edges) instead of fitting inside it. */
    boolean fill;

    void setFill(boolean f) { if (fill != f) { fill = f; fit(); } }

    private void fit() {
        float w = getWidth(), h = getHeight();
        if (videoW <= 0 || w <= 0) return;
        float[] r = videoRect();
        Matrix m = new Matrix();
        m.setScale((r[2] - r[0]) / w, (r[3] - r[1]) / h, w / 2, h / 2);
        setTransform(m);
        invalidateOutline();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); fit(); }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        surface = new Surface(st);
        if (pending != null && player == null && starting == null) start();
    }

    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { fit(); }

    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        starting = null;
        if (player != null) { free(player); player = null; }
        if (surface != null) { surface.release(); surface = null; }
        return true;
    }

    @Override public void onSurfaceTextureUpdated(SurfaceTexture st) { }
}
