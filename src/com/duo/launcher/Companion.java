package com.duo.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

/**
 * The second screen while a game runs on the launcher's own screen (the upper one on the Duo). The launcher is covered
 * there, and a window of its own on the other screen would go with it, so this page takes the launcher's content over
 * for the game's length: the guide page, the launcher itself, or the note, as "单屏游戏时另一块屏幕" says. Keys and
 * touches go to the launcher as they do from its second window; when the game is over the content goes back.
 */
public final class Companion extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        MainActivity m = MainActivity.live();
        if (m == null || !m.companionReady(this)) { finish(); return; }
        // full screen like the launcher; the window has its content (and so its decor) only now
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController c = getWindow().getInsetsController();
        if (c != null) {
            c.hide(WindowInsets.Type.systemBars());
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        MainActivity m = MainActivity.live();
        return (m != null && m.companionKey(e)) || super.dispatchKeyEvent(e);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        MainActivity m = MainActivity.live();
        return (m != null && m.companionMotion(e)) || super.dispatchGenericMotionEvent(e);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        MainActivity m = MainActivity.live();
        if (m != null && m.companionTouch(e)) return true;
        return super.dispatchTouchEvent(e);
    }

    /** Back is one of the launcher's keys here (it reaches it through dispatchKeyEvent), never a way out of the page. */
    @Override public void onBackPressed() { }

    @Override protected void onDestroy() {
        MainActivity m = MainActivity.live();
        if (m != null) m.companionGone(this);
        super.onDestroy();
    }
}
