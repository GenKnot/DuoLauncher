package com.duo.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.os.Bundle;

/**
 * A black stand-in on the second screen that opens a game there and notices when it ends.
 * <p>
 * A game started straight on the second screen leaves nothing of ours behind it: when it closes, Android puts its own
 * second-screen home there and the launcher on the other screen never hears of it. Started from this page instead,
 * the game sits on top of it, so the moment the game closes this page is back in front: it tells the launcher and
 * goes away, and the launcher's second window returns to that screen.
 */
public final class GameHost extends Activity {
    /** The game to open, handed over by the launcher just before this page starts. */
    static Intent pending;
    /** Run once the game is over (or could not be opened). */
    static Runnable onDone;
    /** Run instead of onDone when the emulator could not be started at all. */
    static Runnable onFailed;
    /** An emulator still showing the last game on this screen, to be closed before the new one opens, or null. */
    static String closeFirst;
    private static GameHost current;
    private boolean left, resumed;
    /** When a game was last handed over to be opened here. */
    private static long handedAt;

    /** Hands a game over to be opened by the stand-in page about to start. */
    static void hand(Intent game) {
        pending = game;
        handedAt = android.os.SystemClock.uptimeMillis();
    }

    /**
     * A game is on its way to the second screen but not in front yet: handed over and the page not started, or the
     * page started and the game not over it yet (for a few seconds at most, in case the emulator went elsewhere).
     * Meanwhile the launcher may be resumed for a moment, which must not be taken for the game being over.
     */
    static boolean starting() {
        if (android.os.SystemClock.uptimeMillis() - handedAt > 4000) return false;
        return pending != null || (current != null && !current.left && !current.isFinishing());
    }

    /** Whether a game opened from here is still over this page (still running). */
    static boolean gameOnTop() { return current != null && current.left && !current.resumed && !current.isFinishing(); }

    /** Neither up nor on its way: Android took the page down while the game ran (or the player did). */
    static boolean gone() { return current == null && pending == null; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        current = this;
        Intent game = pending;
        pending = null;
        String old = closeFirst;
        closeFirst = null;
        if (game == null) { finishQuietly(); return; }
        if (old == null) { open(game); return; }
        // only an app out of sight can be closed: this page covers it first, then it has to stop
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        h.postDelayed(() -> {
            getSystemService(android.app.ActivityManager.class).killBackgroundProcesses(old);
            h.postDelayed(() -> { if (!isFinishing() && !isDestroyed()) open(game); }, 300);
        }, 900);
    }

    private void open(Intent game) {
        try {
            startActivity(game, ActivityOptions.makeBasic().setLaunchDisplayId(getDisplay().getDisplayId()).toBundle());
        } catch (RuntimeException e) {
            Runnable r = onFailed;
            onFailed = null;
            onDone = null;
            finishQuietly();
            if (r != null) r.run();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        left = true;
    }

    /** In front again after the game covered this page: the game is over. */
    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (!left) return;
        Runnable r = onDone;
        onDone = null;
        onFailed = null;
        finishQuietly();
        if (r != null) r.run();
    }

    @Override protected void onDestroy() {
        if (current == this) current = null;
        super.onDestroy();
    }

    private void finishQuietly() {
        finish();
        overridePendingTransition(0, 0);
    }

    /** Takes the page down without a word (the launcher came back some other way). */
    static void close() {
        onDone = null;
        onFailed = null;
        pending = null;
        if (current != null) current.finishQuietly();
    }
}
