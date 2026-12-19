package com.duo.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Display;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;

/**
 * The launcher's home for the second screen (Android's SECONDARY_HOME).
 * <p>
 * The lower screen is a window of the launcher on the upper one, so whenever the launcher is not in front, Android
 * shows its second-screen home there. Without one of ours that was the system's own app drawer: right after boot
 * (before the launcher had the focus) and while another app was open above. This page takes that place: it shows the
 * logo and brings the launcher back when touched, and at boot it starts the launcher if it is not running yet.
 */
public final class LowerHome extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (MainActivity.live() == null) I18n.set(getSharedPreferences("duo", MODE_PRIVATE).getString("lang", I18n.systemDefault()));   // at boot, before the launcher
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.BLACK);
        ImageView logo = new ImageView(this);
        boolean classic = getSharedPreferences("duo", MODE_PRIVATE).getBoolean("classicLogo", false);
        try (InputStream in = getAssets().open(classic ? "logos/classic.png" : "logo-dark.png")) {
            Bitmap bm = BitmapFactory.decodeStream(in);
            logo.setImageBitmap(bm);
        } catch (Exception ignored) {
        }
        logo.setAdjustViewBounds(true);
        logo.setAlpha(0.85f);
        int w = Math.round(getResources().getDisplayMetrics().widthPixels * 0.42f);
        box.addView(logo, new LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView hint = new TextView(this);
        hint.setText(I18n.t(I18n.S.LOWER_HOME_TAP));
        hint.setTextColor(0xB3FFFFFF);
        hint.setTextSize(16);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Math.round(24 * getResources().getDisplayMetrics().density), 0, 0);
        box.addView(hint);
        box.setOnClickListener(v -> bringLauncher());
        setContentView(box);
        page = box;
    }

    private android.view.View page;
    private final Runnable stays = () -> { MainActivity m = MainActivity.live(); if (m != null) m.lowerHomeStays(); };
    /** A still logo must not stay lit on an OLED screen: after a while the page fades to black (a touch still works). */
    private final Runnable fade = () -> { if (page != null) page.animate().alpha(0f).setDuration(1500).start(); };

    @Override protected void onResume() {
        super.onResume();
        if (page != null) { page.animate().cancel(); page.setAlpha(1f); page.removeCallbacks(fade); page.postDelayed(fade, 20_000); }
        MainActivity m = MainActivity.live();
        // at boot nothing of ours is running yet: start the launcher. Later the launcher can also be gone because
        // Android ended it for memory while a game runs on the upper screen; starting it then would cover the game
        if (m == null && android.os.SystemClock.elapsedRealtime() < 120_000) bringLauncher();
        else if (m != null) m.lowerHomeShown();
        if (page != null) { page.removeCallbacks(stays); page.postDelayed(stays, 700); }
    }

    @Override protected void onPause() {
        if (page != null) { page.removeCallbacks(fade); page.removeCallbacks(stays); }
        super.onPause();
    }

    private void bringLauncher() {
        try {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY).toBundle());
        } catch (RuntimeException ignored) {
        }
    }
}
