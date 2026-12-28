package com.duo.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.Presentation;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.StrictMode;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Display;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.text.DateFormat;
import java.util.ArrayList;
import java.io.File;
import android.os.SystemClock;
import java.util.Date;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;

import static com.duo.launcher.I18n.S;
import static com.duo.launcher.I18n.t;

public final class MainActivity extends Activity implements ShelfView.Listener {
    private static final int MAX_RECENT = 20;
    private static final int PICK_IMAGE = 1, PICK_FOLDER = 2;
    private static final long MAX_SESSION = 24L * 3600_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ShelfView.State shelfState = new ShelfView.State();
    private final Set<String> hiddenGames = new HashSet<>();
    private final java.util.Map<Library.Platform, List<Library.Game>> fullLists = new java.util.HashMap<>();
    private SharedPreferences prefs;
    private Icons icons;
    private TopView top;
    private ShelfView shelf;
    private Presentation pres;
    /** This window's content: the upper-screen view, or the shelf when the screens are swapped. */
    private android.widget.FrameLayout host;
    /** The shelf is in this window and the upper-screen view in the presentation (see placeScreens). */
    private boolean swapped;
    private boolean askedToMove;
    private Library lib;
    private boolean loading, reloadPending, askedPermission;
    private int stickX, stickY, rStickY;
    private final Runnable rStickRepeat = new Runnable() {
        @Override public void run() {
            if (rStickY == 0 || top == null) return;
            top.scrollDesc(rStickY);
            main.postDelayed(this, 110);
        }
    };
    private String pickPlatform, pickKind;

    /** The launcher while it exists, for the stand-in page Android puts on the second screen (LowerHome). */
    private static java.lang.ref.WeakReference<MainActivity> self = new java.lang.ref.WeakReference<>(null);
    private boolean resumedNow;

    static MainActivity live() {
        MainActivity m = self.get();
        return m == null || m.isFinishing() || m.isDestroyed() ? null : m;
    }

    /**
     * Android brought our second-screen home up there (at boot, or Home pressed on that screen). If the launcher is in
     * front, its lower-screen window goes back over it; at boot the second screen can take the focus first, so the
     * window that waits for focus would never come.
     */
    void lowerHomeShown() {
        if (resumedNow && pres == null && !gameElsewhere) showShelf();
    }

    /** The second screen has stood at its home page for a moment: a game that ran there was swiped away or left. */
    void lowerHomeStays() {
        if (gameElsewhere && companion == null && resumedNow && !GameHost.starting()) leaveGameElsewhere();
    }

    /** Scans again when a card mounts; let go of when the screen closes (a settings import makes a new one). */
    private android.content.BroadcastReceiver cardMounted;

    /** Adds up how long the screens were off while a game runs: on the charger the handheld never truly sleeps. */
    private android.content.BroadcastReceiver screenOff;
    private long darkSince = -1, darkTotal;

    private void watchScreen() {
        screenOff = new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, Intent i) {
                long up = android.os.SystemClock.uptimeMillis();
                if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) { if (darkSince < 0) darkSince = up; }
                else if (darkSince >= 0) { darkTotal += up - darkSince; darkSince = -1; }
            }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(screenOff, f);   // only the system can send these two
    }

    @Override protected void onDestroy() {
        if (screenOff != null) { try { unregisterReceiver(screenOff); } catch (IllegalArgumentException ignored) { } screenOff = null; }
        if (updateDone != null) { try { unregisterReceiver(updateDone); } catch (IllegalArgumentException ignored) { } updateDone = null; }
        if (cardMounted != null) {
            try { unregisterReceiver(cardMounted); } catch (IllegalArgumentException ignored) { }
            cardMounted = null;
        }
        // swiped away in Recents while a game runs on this screen: the page on the other one holds this window's
        // content and would stay there with nothing behind it
        if (gameElsewhere) GameHost.close();
        if (companion != null) {
            Companion c = companion;
            companion = null;
            if (!c.isFinishing()) c.finish();
        }
        super.onDestroy();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        // opened from its icon and then made the home app (or the other way round), Android keeps the first window and
        // makes a second one as home: two launchers, each wanting the other screen, and a stray card in Recents
        MainActivity old = live();
        if (old != null && old != this) old.finishAndRemoveTask();
        self = new java.lang.ref.WeakReference<>(this);
        // a card that mounts after start-up (at boot it often comes a little after the launcher): scan again then
        IntentFilter mounted = new IntentFilter(Intent.ACTION_MEDIA_MOUNTED);
        mounted.addDataScheme("file");
        cardMounted = new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, Intent i) {
                mountSeq++;   // the list on screen is from before this card: the next scan replaces it, pictures and all
                main.postDelayed(() -> { if (!isFinishing() && !isDestroyed()) { cardRetries = 0; quietScan = true; load(); } }, 1500);
            }
        };
        registerReceiver(cardMounted, mounted, android.os.Build.VERSION.SDK_INT >= 33 ? RECEIVER_NOT_EXPORTED : 0);   // the flag is Android 13's
        watchScreen();
        Library.detectDevice(this);
        // emulators such as DraStic take plain file paths in extras; allow file:// data too
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder().build());
        prefs = getSharedPreferences("duo", MODE_PRIVATE);
        // a fresh install has the welcome guide; only an update is told what is new
        if (!prefs.contains("lang") && !prefs.contains("newsSeen")) prefs.edit().putInt("newsSeen", NEWS).apply();
        // names of apps chosen by hand as emulators, for the menus
        for (java.util.Map.Entry<String, ?> e : prefs.getAll().entrySet())
            if (e.getKey().startsWith("appname:") && e.getValue() instanceof String) Library.nameApp(e.getKey().substring(8), (String) e.getValue());
        Usage.init(this);
        I18n.set(prefs.getString("lang", I18n.systemDefault()));
        applyDisplayMode();
        shelfState.hidden.addAll(prefs.getStringSet("hidden", new HashSet<>()));
        for (String k : prefs.getString("homeOrder", "").split("\n")) if (!k.isEmpty()) shelfState.homeOrder.add(k);
        for (String k : prefs.getString("homePins", "").split("\n")) if (!k.isEmpty()) shelfState.homePins.add(k);
        for (java.util.Map.Entry<String, ?> e : prefs.getAll().entrySet())
            if (e.getKey().startsWith("order:") && e.getValue() instanceof String) {
                List<String> keys = new ArrayList<>();
                for (String k : ((String) e.getValue()).split("\n")) if (!k.isEmpty()) keys.add(k);
                shelfState.gameOrder.put(e.getKey().substring(6), keys);
            }
        shelfState.homeMode = prefs.getInt("homeMode", prefs.getBoolean("homeByGenre", false) ? 1 : 0);
        shelfState.tilePad = prefs.getInt("tilePad", 0);
        shelfState.zoom = Math.max(0, Math.min(ShelfView.ZOOM.length - 1, prefs.getInt("gridZoom", ShelfView.ZOOM_DEFAULT)));
        ShelfView.gridRows = Math.max(0, Math.min(8, prefs.getInt("gridRows", 0)));
        ShelfView.homeCols = Math.max(0, Math.min(12, prefs.getInt("homeCols", 0)));
        ShelfView.gameCols = Math.max(0, Math.min(12, prefs.getInt("gridCols", 0)));
        ShelfView.gameNames = prefs.getBoolean("gameNames", false);
        loadFooter();
        shelfState.startKey = prefs.getInt("startKey", 0);
        shelfState.lrPage = prefs.getBoolean("lrPage", false);
        shelfState.footerHide = prefs.getInt("footerHide", 0);
        ChipsView.keyHintsOff = prefs.getBoolean("topKeyHintsOff", false);
        TopView.batStyle = prefs.getInt("batStyle", TopView.BAT_CLASSIC);
        TopView.gameLayout = Math.max(0, Math.min(2, prefs.getInt("gameLayout", 1)));
        TopView.batColor = prefs.getInt("batColor", 0);
        TopView.batPercent = prefs.getBoolean("batPercent", true);
        TopView.batPctRight = prefs.getBoolean("batPctRight", false);
        TopView.wifiShow = prefs.getBoolean("wifiShow", true);
        TopView.wifiRight = prefs.getBoolean("wifiRight", false);
        Icons.romIconTile = prefs.getBoolean("romIconTile", true);
        Icons.tileFit = prefs.getInt("tileFit", 3);
        // a player who set the launcher up before (chose a language) is told once that the icons changed
        if (!prefs.contains("iconsTold")) prefs.edit().putBoolean("iconsTold", !prefs.contains("lang")).apply();
        Theme.setClassicIcons(prefs.getBoolean("classicIcons", false));
        Theme.classicLogo = prefs.getBoolean("classicLogo", false);
        applyAppIcon();
        applyVideoVolume();
        loadArtSources();
        hiddenGames.addAll(prefs.getStringSet("hiddenGames", new HashSet<>()));
        Theme.init(this);
        applyTextScale();
        applyLite();
        Storage.mode = prefs.getString("dataHome", Storage.AUTO);
        Storage.init(this);
        CrashGuard.install(this);
        File crashDir = null;
        try { crashDir = new File(Backups.folder(volumeRoots()).getParentFile(), "exports"); } catch (RuntimeException ignored) { }
        CrashGuard.Result cg = CrashGuard.check(this, prefs, crashDir);
        if (cg.styleReset) applyLite();
        // the last run closed by itself: say so, and where the report is (Wi-Fi transfer offers it for download)
        if (cg.report != null) Toast.makeText(this, I18n.f(cg.styleReset ? S.CRASH_STYLE_RESET : S.CRASH_SAVED, cg.report.getName()), Toast.LENGTH_LONG).show();
        prefs.registerOnSharedPreferenceChangeListener(copyWatch);
        TopView.prefs = prefs;
        Sources.prefs = prefs;
        loadSeenNew();
        // RetroArch keeps the config file the game's launch line names (its own retroarch.cfg): that one shows Retroid's
        // per-system frames at full size. Retroid's per-screen retroarch1920x1080.cfg draws every game small inside
        // a TV frame on the Duo's upper screen, so it is not used.
        loadToolLooks();
        loadSounds();
        icons = new Icons(this);
        top = new TopView(this, icons);
        host = new android.widget.FrameLayout(this);
        host.addView(top, new android.widget.FrameLayout.LayoutParams(-1, -1));
        setContentView(host);
    }

    /** {@link Library#appsStamp} at the last scan. */
    private volatile String appsStamp;

    /**
     * The first scan, with nothing cached to show meanwhile: which folder is being read and how many games are found,
     * so a big card on a slow handheld does not look stuck.
     */
    private final Runnable scanTick = new Runnable() {
        @Override public void run() {
            if (lib != null || !loading || top == null) return;
            String at = Library.scanFolder;
            int n = Library.scanGames;
            if (at != null) top.updateMessage(t(S.LOADING) + "\n" + (at.isEmpty() ? I18n.f(S.SCAN_SORTING, n) : I18n.f(S.SCAN_PROGRESS, at, n)));
            main.postDelayed(this, 400);
        }
    };

    private long scanStartMs;
    /** The last scan found a card's games missing and another look is coming (the card mounts late at boot). */
    private volatile boolean cardWait;

    /** The small "loading" note on the lower screen while games are read again behind the list already shown. */
    private final Runnable busyTick = new Runnable() {
        @Override public void run() {
            String b = null;
            if (lib != null && cardWait) b = t(S.BUSY_CARD);
            else if (lib != null && loading && SystemClock.uptimeMillis() - scanStartMs > 1500)
                b = Library.scanGames > 0 ? I18n.f(S.BUSY_SCAN_N, Library.scanGames) : t(S.BUSY_SCAN);
            if (!java.util.Objects.equals(b, shelfState.busy)) {
                shelfState.busy = b;
                if (shelf != null) shelf.invalidate();
            }
            if (loading || cardWait) main.postDelayed(this, 400);
        }
    };

    /** At boot the second screen may hold the focus: the lower screen is set up without waiting for ours. */
    private final Runnable lateShelf = this::lateShelf;
    private void lateShelf() {
        if (!resumedNow || pres != null || gameElsewhere || isFinishing()) return;
        // only when there is a second screen that is not this window's own (else showShelf already said there is none)
        Display own = windowDisplay();
        for (Display d : getSystemService(DisplayManager.class).getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION))
            if (own == null || d.getDisplayId() != own.getDisplayId()) { showShelf(); return; }
    }

    /** Still in front after a game was to open over this window: it did not, so both screens come back. */
    private final Runnable notStarted = this::notStarted;
    private void notStarted() {
        if (resumedNow && gameElsewhere && companion != null && !GameHost.starting()) leaveGameElsewhere();
    }

    @Override protected void onResume() {
        super.onResume();
        resumedNow = true;
        // at boot the second screen may hold the focus: do not wait for ours to set the lower screen up
        main.removeCallbacks(lateShelf);
        main.postDelayed(lateShelf, 800);
        // listened for at once: the early returns below (a game on the other screen) must not leave screen changes unheard
        getSystemService(DisplayManager.class).registerDisplayListener(displays, main);
        Library.paused = false;
        Storage.init(this);   // a card may have been put in or taken out
        // emulators installed under other package names, looked for now so the emulator menu opens at once
        new Thread(() -> {
            try { Library.scanForks(getPackageManager()); } catch (RuntimeException ignored) { }
            // an app installed, updated or removed while we were away: its tile comes or goes without a manual rescan
            String stamp;
            try { stamp = Library.appsStamp(this); } catch (RuntimeException e) { return; }
            main.post(() -> { if (lib != null && appsStamp != null && !stamp.equals(appsStamp)) { quietScan = true; load(); } });
        }, "forks").start();
        main.removeCallbacks(copyTick);
        main.postDelayed(copyTick, 30_000);
        if (top != null) top.resumeTick();
        if (lib != null && !shortcutKeys(lib).equals(pinnedKeys())) { quietScan = true; load(); }   // a shortcut was added or removed
        hideBars();
        applyDisplayMode();
        // back from allowing installs from this app: the downloaded update goes on
        if (updateWaiting != null && getPackageManager().canRequestPackageInstalls()) {
            File f = updateWaiting;
            updateWaiting = null;   // once: onResume can come twice in a row
            main.postDelayed(() -> installUpdate(f), 500);
        }
        // an emulator that ignored the screen it was given covered this window instead: back to normal
        if (gameElsewhere && companion != null) {
            if (GameHost.starting()) {
                // it may never come (the emulator gone, the start refused): looked at again once it has had its time
                main.removeCallbacks(notStarted);
                main.postDelayed(notStarted, 4200);
                return;
            }
            // the game was on this screen and this window is in front of it now: swiped away in Recents, or Home was
            // pressed. Its stand-in page is not told of that; the content is still on the other screen and this
            // window was left an empty grey
            leaveGameElsewhere();
        }
        if (gameElsewhere && GameHost.gameOnTop()) {
            // back from an app opened here while the game still runs on the other screen: the shelf (or the black
            // page) comes back here, and the game's screen is left alone
            if (elsewhereMode().equals("launcher")) shelfHere();
            lastInput = SystemClock.uptimeMillis();
            main.removeCallbacks(elsewhereIdle);
            main.postDelayed(elsewhereIdle, 30_000);
            return;
        }
        if (gameElsewhere && GameHost.starting()) {
            // resumed for a moment while the game is still on its way to the other screen (the second window was
            // just taken down): not a sign the game is over. Taking this for one cleared the game before the stand-in
            // page could open it, and pressing A did nothing (now and then, with the game on the lower screen)
            return;
        }
        if (gameElsewhere) {
            // the emulator ignored the screen it was given and covered this window instead: back to normal
            gameElsewhere = false;
            giveHostBack();
            GameHost.close();
            main.removeCallbacks(dimNote);
            main.removeCallbacks(elsewhereIdle);
            if (elsewhereNote != null) { host.removeView(elsewhereNote); elsewhereNote = null; elsewhereText = null; }
        }
        finishPlaySession();
        if (sfx != null) sfx.resumeMusic();
        lastInput = SystemClock.uptimeMillis();
        main.removeCallbacks(idleCheck);
        main.postDelayed(idleCheck, 15_000);
        keepAwake(prefs.getInt("screensaver", 5) > 0 || (wifi != null && wifi.running()));
        showShelf();
        shelfState.askAi = true;
        PadKeyboard.askAi = true;
        if (lib == null && !loading) {
            if (Environment.isExternalStorageManager()) {
                load();
            } else {
                top.showMessage(t(S.NEED_PERMISSION));
                if (!askedPermission) {
                    askedPermission = true;
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName())));
                    } catch (Exception e) {
                        startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                    }
                }
            }
        } else if (lib != null && shelf != null) {
            // games copied while the launcher was in the background show up without a manual rescan
            if (!loading && SystemClock.uptimeMillis() - lastScanAt > RESCAN_MS) { quietScan = true; load(); }
            shelf.setRecent(recentGames());
            if (pendingPermissions && shelfState.menu != null) showPermissionsMenu(shelfState.menu.parent);
            if (shelfState.menu == null) onFocus(shelf.selected());
            if (askBackup && shelfState.menu == null) showBackupReminder();
            if (!newGames.isEmpty() && shelfState.menu == null) askNewGenres();
            if (!prefs.contains("lang") && shelfState.menu == null) showGuide(G_LANG);
        }
    }

    /**
     * Android is running short of memory (a big game on the other screen): the pictures held in memory go, so Android
     * does not close the launcher to make room. They come back from the card or the disk cache when next drawn.
     */
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // hidden is not short of memory: the pictures stay, so coming back does not decode every backdrop again
        if (level < TRIM_MEMORY_RUNNING_LOW || level == TRIM_MEMORY_UI_HIDDEN) return;
        if (icons != null) icons.trim();
        Theme.trim();
    }

    @Override protected void onPause() {
        resumedNow = false;
        main.removeCallbacks(lateShelf);
        if (swapRevert != null) {
            cancelSwapRevert();
            prefs.edit().putBoolean("swapScreens", swapWas).apply();
            if (shelf != null) shelf.closeMenu();
        }
        main.removeCallbacks(copyTick);
        stopBanner();
        main.removeCallbacks(idleCheck);
        if (saving) stopSaver();
        keepAwake(false);
        if (sfx != null) sfx.pauseMusic();
        // a game's video must not keep playing (or start late) under the emulator; redrawn on return
        if (voice != null) { voice.stop(); voice = null; }
        voiceTo = null;
        main.removeCallbacks(holdFired);
        holdCode = 0;
        holdListening = false;
        closeChat();
        closeKeyboard();
        if (top != null) { top.reset(); top.pauseTick(); }
        stopRepeat();
        // a game (or another app) takes over: a scan under way waits, and the pictures in memory are let go
        Library.paused = true;
        if (icons != null) icons.trim();
        // emulators drive the second screen themselves
        // (with the screens swapped the shelf is in this window, not the second one: take it out before forgetting it)
        if (pres != null) { pres.dismiss(); pres = null; if (!swapped) shelf = null; }
        // ...unless the companion page holds this window's content for the game's length ("照常使用" on a handheld
        // whose main screen is the lower one, the RG DS): the launcher there is what the player uses meanwhile
        if (swapped && shelf != null && !(companion != null && elsewhereMode().equals("launcher"))) { host.removeView(shelf); shelf = null; }
        getSystemService(DisplayManager.class).unregisterDisplayListener(displays);
        super.onPause();
    }

    /** Pressing Home while this is the home app returns to the home page. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            shelfState.menu = null;
            if (shelf != null && lib != null) shelf.goHome();
        }
    }

    private void hideBars() {
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController c = getWindow().getInsetsController();
        if (c != null) {
            c.hide(WindowInsets.Type.systemBars());
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    private final DisplayManager.DisplayListener displays = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int id) { if (pres == null && hasWindowFocus()) showShelf(); }

        @Override public void onDisplayRemoved(int id) {
            if (pres != null && pres.getDisplay() != null && pres.getDisplay().getDisplayId() == id) {
                try { pres.dismiss(); } catch (RuntimeException ignored) { }
                pres = null;
                shelf = null;
            }
        }

        @Override public void onDisplayChanged(int id) { }
    };

    /**
     * Which screen is the lower one. A presentation (the second window) can only go on a screen Android marks for it,
     * and on some dual-screen handhelds that is the upper screen (the RG DS's main screen is the lower one), so the
     * shelf and the upper-screen view swap windows there. Different sizes: the larger screen is the upper one (Duo,
     * Thor, RG DDS); the same size: Android's main screen is the lower one (RG DS). Settings can swap it by hand.
     */
    private boolean shelfInThisWindow(Display mine, Display other) {
        // the panels' own resolution: getRealSize() can report this window's size for the other screen too
        Display.Mode ma = mine.getMode(), mb = other.getMode();
        long here = (long) ma.getPhysicalWidth() * ma.getPhysicalHeight(), there = (long) mb.getPhysicalWidth() * mb.getPhysicalHeight();
        boolean auto = here < there || (here == there && mine.getDisplayId() == Display.DEFAULT_DISPLAY);
        // guessed, not known: two screens of one size, or the second screen the larger one
        screensGuessed = here <= there;
        return prefs.getBoolean("swapScreens", false) != auto;
    }

    /**
     * The screen this window is really on. After a move to another screen the activity's own getDisplay() can keep
     * naming the old one; the window's view knows where it is.
     */
    private Display windowDisplay() {
        android.view.View decor = getWindow() != null ? getWindow().peekDecorView() : null;
        Display d = decor != null && decor.isAttachedToWindow() ? decor.getDisplay() : null;
        return d != null ? d : getDisplay();
    }

    private void showShelf() {
        // a game has the other screen: a second window there now would cover it
        if (pres != null || gameElsewhere) return;
        DisplayManager dm = getSystemService(DisplayManager.class);
        Display mine = windowDisplay();
        Display target = null;
        for (Display d : dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if (mine == null || d.getDisplayId() != mine.getDisplayId()) { target = d; break; }
        }
        if (mine != null && mine.getDisplayId() == Display.DEFAULT_DISPLAY) askedToMove = false;
        if (target == null && mine != null && mine.getDisplayId() != Display.DEFAULT_DISPLAY && !askedToMove) {
            // opened on the second screen (from an app drawer there): move to the main screen, so this one is free
            askedToMove = true;
            try {
                startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY).toBundle());
                // the move does not always say it is done: look again a few times until the second screen is up
                for (int ms : new int[]{600, 1500, 3000}) main.postDelayed(() -> { if (pres == null && !isFinishing()) showShelf(); }, ms);
                return;
            } catch (RuntimeException ignored) {
            }
        }
        if (target == null) {
            // on the second screen and moving back to the main one (opened from the lower screen's app list): both
            // screens are there, the move just is not done yet; the retries above set them up. Only a window on the
            // main screen with no other screen at all means a one-screen device.
            if (mine == null || mine.getDisplayId() == Display.DEFAULT_DISPLAY) Toast.makeText(this, t(S.NO_SECOND_SCREEN), Toast.LENGTH_LONG).show();
            return;
        }
        swapped = mine != null && shelfInThisWindow(mine, target);
        // the upper screen's page on a screen smaller than the launcher's (a Duo with the screens swapped) keeps the
        // upper screen's proportions; only a small screen beside one no bigger (an RG DS) has its words grown
        TopView.bigBeside = mine != null && areaOf(swapped ? target : mine) < areaOf(swapped ? mine : target);
        if (swapped) {
            if (top.getParent() != null) ((android.view.ViewGroup) top.getParent()).removeView(top);
            if (shelf != null && shelf.getParent() != host) shelf = null;
            if (shelf == null) {
                shelf = new ShelfView(this, shelfState, icons, this);
                host.addView(shelf, 0, new android.widget.FrameLayout.LayoutParams(-1, -1));
            }
            dropStrayShelves();
        } else if (top.getParent() != host) {
            if (shelf != null) { host.removeView(shelf); shelf = null; }
            if (top.getParent() != null) ((android.view.ViewGroup) top.getParent()).removeView(top);
            host.addView(top, new android.widget.FrameLayout.LayoutParams(-1, -1));
        }
        boolean swap = swapped;
        shownOnDisplay = mine == null ? -1 : mine.getDisplayId();
        pres = new Presentation(this, target) {
            @Override protected void onCreate(Bundle s) {
                super.onCreate(s);
                if (swap) {
                    if (top.getParent() != null) ((android.view.ViewGroup) top.getParent()).removeView(top);
                    setContentView(top);
                } else {
                    shelf = new ShelfView(getContext(), shelfState, icons, MainActivity.this);
                    setContentView(shelf);
                }
            }

            // Touching the lower screen moves key focus to this window; route the gamepad back.
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                return handleKey(e) || super.dispatchKeyEvent(e);
            }

            @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
                return handleMotion(e) || super.dispatchGenericMotionEvent(e);
            }

            // a touch on the lower screen also ends the screensaver (and is not passed on)
            @Override public boolean dispatchTouchEvent(MotionEvent e) {
                if (noteActivity(e)) return true;
                return super.dispatchTouchEvent(e);
            }
        };
        pres.show();
        fillNewShelf();
        if (lib != null) { maybeAskScreens(); maybeTellIcons(); maybeReopenLogo(); maybeShowNews(); }
    }

    /**
     * A shelf made after the library was read (the window moved screens while it loaded) starts empty: give it the
     * library and show the selection on the upper screen. A shelf that already has its tiles is left as it is.
     */
    private void fillNewShelf() {
        if (shelf == null || lib == null || !shelfState.items.isEmpty()) return;
        shelf.setLibrary(lib, recentGames());
        if (shelfState.menu == null) onFocus(shelf.selected());
    }

    private int shownOnDisplay = -1;
    /** A swap waiting for "Keep": undone by this when it does not come in time. */
    private Runnable swapRevert;
    private boolean swapWas;
    private static final long SWAP_CONFIRM_MS = 12_000;

    /**
     * Swaps the screens at once and asks "Right now?" on the new layout. Only "Keep" keeps it; "Undo", B, or no
     * answer within a few seconds (a touch screen now in the wrong place, or someone only trying it) puts it back.
     */
    private void swapAndConfirm(Runnable kept, Runnable undone) {
        if (shelf == null) return;
        cancelSwapRevert();
        swapWas = prefs.getBoolean("swapScreens", false);
        prefs.edit().putBoolean("swapScreens", !swapWas).apply();
        shelf.closeMenu();
        relayoutScreens();
        if (shelf == null) return;
        Runnable revert = () -> {
            cancelSwapRevert();
            prefs.edit().putBoolean("swapScreens", swapWas).apply();
            if (shelf != null) shelf.closeMenu();
            relayoutScreens();
            undone.run();
        };
        ShelfView.Menu m = new ShelfView.Menu(t(S.SWAP_CONFIRM), null);
        top.showMessage(t(S.SWAP_CONFIRM_TEXT));
        m.add(t(S.SWAP_KEEP), false, () -> { cancelSwapRevert(); if (shelf != null) shelf.closeMenu(); kept.run(); });
        m.add(t(S.SWAP_UNDO), false, revert);
        m.onBack = revert;
        swapRevert = revert;
        main.postDelayed(revert, SWAP_CONFIRM_MS);
        shelf.showMenu(m);
    }

    private void cancelSwapRevert() {
        if (swapRevert != null) main.removeCallbacks(swapRevert);
        swapRevert = null;
    }

    /** Which screen is the upper one was guessed (see shelfInThisWindow); such handhelds are asked once. */
    private boolean screensGuessed;

    /**
     * Asks once, outside the welcome guide, whether the screens are the right way round: only on handhelds where
     * that was guessed (an update on an RG DS, say), never on a Duo, and not while another question is on screen.
     */
    /**
     * Once, after updating from a version with the earlier cute icons: they are now the realistic ones, and the old
     * ones are one switch away. A first install is not told (it never saw the old ones).
     */
    private void maybeTellIcons() {
        if (pres == null || shelf == null || guideStep >= 0 || shelfState.menu != null
                || !prefs.contains("lang") || prefs.getBoolean("iconsTold", true)) return;
        // marked as told the moment it shows: however it is left (Home, a game, the app closed) it never comes back
        prefs.edit().putBoolean("iconsTold", true).apply();
        ShelfView.Menu m = new ShelfView.Menu(t(S.ICONS_CHANGED), null);
        top.showMessage(t(S.ICONS_CHANGED_TEXT));
        Runnable done = () -> {
            shelf.closeMenu();
            onFocus(shelf.selected());
            maybeShowNews();   // an update from before 1.8.4: what else is new comes straight after, not next time
        };
        m.add(t(S.ICONS_OK), false, done);
        m.add(t(S.ICONS_GO_CLASSIC), false, () -> {
            prefs.edit().putBoolean("classicIcons", true).apply();
            Theme.setClassicIcons(true);
            shelf.refresh();
            top.invalidate();
            done.run();
        }).hint(t(S.H_ICON_STYLE));
        m.onBack = done;
        shelf.showMenu(m);
    }

    /** The release whose news {@link #showNews} tells; raise it with each release that has news worth a look. */
    private static final int NEWS = 189;

    /**
     * After an update, once: "Duo Launcher has been updated, see what's new?" on both screens. Skipping, B, Home or
     * the app closing all count as seen; it never repeats for the same release, and Settings › Updates turns it off.
     */
    private void maybeShowNews() {
        if (pres == null || shelf == null || guideStep >= 0 || shelfState.menu != null || !prefs.contains("lang")
                || prefs.getInt("newsSeen", 0) >= NEWS || !prefs.getBoolean("newsOn", true)) return;
        prefs.edit().putInt("newsSeen", NEWS).apply();
        ShelfView.Menu m = new ShelfView.Menu(t(S.NEWS_ASK_TITLE), null);
        top.showMessage(t(S.NEWS_ASK));
        Runnable done = () -> {
            shelf.closeMenu();
            onFocus(shelf.selected());
        };
        m.add(t(S.NEWS_SEE), false, this::showNews);
        m.add(t(S.NEWS_SKIP), false, done);
        m.add(t(S.NEWS_NEVER), false, () -> { prefs.edit().putBoolean("newsOn", false).apply(); done.run(); }).hint(t(S.H_NEWS_SETTING));
        m.onBack = done;
        shelf.showMenu(m);
    }

    /** What is new, one line each; the line under the list says where to find the chosen one. */
    private void showNews() {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.NEWS_TITLE) + " · " + versionName(), null);
        // opened from Settings it goes back there; from the offer after an update it closes
        ShelfView.Menu from = guideFrom(shelfState.menu);
        m.parent = from;
        Runnable done = from != null ? () -> { shelf.showMenu(from.page != null ? from.page : from); top.showMessage(settingsStatus()); } : () -> {
            shelf.closeMenu();
            onFocus(shelf.selected());
        };
        S[][] items = {
                {S.N_PLATFORMS, S.H_N_PLATFORMS}, {S.N_PSPICONS, S.H_N_PSPICONS}, {S.N_NOPIC, S.H_N_NOPIC},
                {S.N_ZHFILES, S.H_N_ZHFILES}, {S.N_3DS, S.H_N_3DS},
        };
        top.showMessage(t(items[0][1]));
        for (S[] it : items) m.add("·  " + t(it[0]), false, () -> top.showMessage(t(it[1]))).hint(t(it[1]));
        m.add(t(S.NEWS_DONE), false, done);
        m.onBack = done;
        shelf.showMenu(m);
    }

    /** The settings menu open now, or null (the offer after an update is no settings menu). */
    private static ShelfView.Menu guideFrom(ShelfView.Menu m) {
        return m != null && (m.isPage() || m.page != null) ? m : null;
    }

    private void maybeAskScreens() {
        if (!screensGuessed || pres == null || shelf == null || guideStep >= 0 || shelfState.menu != null
                || !prefs.contains("lang") || prefs.getBoolean("screensAsked", false)) return;
        showScreensQuestion(false);
    }

    /**
     * "Are the screens the right way round?" The upper screen says what belongs there; "Swap" swaps them at once and
     * asks again, so the answer is seen before going on. Settings has the same switch (Look and sound).
     */
    private void showScreensQuestion(boolean inGuide) {
        if (shelf == null) return;
        if (inGuide) guideStep = G_SCREENS;
        ShelfView.Menu m = new ShelfView.Menu(t(S.GUIDE_SCREENS), null);
        top.showMessage(t(S.GUIDE_SCREENS_TEXT));
        Runnable done = () -> {
            prefs.edit().putBoolean("screensAsked", true).apply();
            if (inGuide) showGuide(G_PERMS);
            else { shelf.closeMenu(); onFocus(shelf.selected()); }
        };
        m.add(t(S.SCREENS_RIGHT), false, done);
        m.add(t(S.SCREENS_SWAP), false, () -> swapAndConfirm(done, () -> showScreensQuestion(inGuide)))
                .hint(t(S.H_SWAP_SCREENS));
        if (inGuide) {
            m.add(t(S.GUIDE_SKIP), false, this::endGuide);
            m.onBack = () -> showGuide(G_LANG);
        } else m.onBack = done;
        m.reopen = () -> showScreensQuestion(inGuide);
        shelf.showMenu(m);
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        // only where there is a second screen, so a one-screen device is not told so again and again
        if (focus && pres == null && getSystemService(DisplayManager.class).getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).length > 0) showShelf();
    }

    /** Moved to another screen (asked for in showShelf): set the two screens up again there. */
    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        Display d = windowDisplay();
        int id = d == null ? -1 : d.getDisplayId();
        if (id != shownOnDisplay && shownOnDisplay != -1 && pres != null) relayoutScreens();
        else if (pres == null && hasWindowFocus()) showShelf();
        shownOnDisplay = id;
    }

    /** Takes both screens down and puts them up again, after a move or when "Swap screens" changes. */
    private void relayoutScreens() {
        if (pres != null) { try { pres.dismiss(); } catch (RuntimeException ignored) { } pres = null; }
        if (swapped && shelf != null) host.removeView(shelf);
        shelf = null;
        if (top.getParent() != null && top.getParent() != host) ((android.view.ViewGroup) top.getParent()).removeView(top);
        if (top.getParent() == null) host.addView(top, new android.widget.FrameLayout.LayoutParams(-1, -1));
        swapped = false;
        showShelf();
        if (shelf != null) { shelf.refresh(); onFocus(shelf.selected()); }
    }

    /**
     * Scans the game folders in the background. At start-up the library saved after the previous scan is
     * shown first, so the launcher is usable at once; the fresh scan replaces it only if something changed.
     */
    private void load() {
        if (loading) { reloadPending = true; return; }
        loading = true;
        scanStartMs = SystemClock.uptimeMillis();
        main.removeCallbacks(busyTick);
        main.postDelayed(busyTick, 400);
        boolean first = lib == null, manual = lib != null && !quietScan;
        quietScan = false;
        if (first) {
            top.showMessage(t(S.LOADING));
            main.postDelayed(scanTick, 600);
        }
        File cacheFile = new File(getFilesDir(), "library.cache");
        loadChosenSystems();
        NameClean.on = new HashSet<>(prefs.getStringSet("nameClean", new HashSet<>()));
        Arcade.on = prefs.getBoolean("arcadeNames", true);
        ZhNames.on = prefs.getBoolean("zhNames", true);
        ShelfView.pageGlass = prefs.getBoolean("settingsGlass", true);
        I18n.brief = prefs.getBoolean("briefHints", true);
        raDeviceLook = prefs.getBoolean("raDeviceLook", true);
        Map<String, String> own = new HashMap<>();
        for (String line : prefs.getString("folderSys", "").split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) own.put(line.substring(0, eq), line.substring(eq + 1));
        }
        Library.userFolders = own;
        List<String> folders = folders();
        boolean autoFind = prefs.getBoolean("autoFind", true);
        Set<String> apps = new HashSet<>(prefs.getStringSet("apps", new HashSet<>()));
        Library.asGame = new HashSet<>(prefs.getStringSet("asGame", new HashSet<>()));
        Library.asApp = new HashSet<>(prefs.getStringSet("asApp", new HashSet<>()));
        Library.guessGames = prefs.getBoolean("guessGames", true);
        Library before = lib;
        int seqAtStart = mountSeq;
        new Thread(() -> {
            Library prev = before;
            if (first) {
                Library cached = null;
                // a cache too big for memory must not end this thread either (see the catch below)
                try { cached = Library.readCache(cacheFile); } catch (Throwable e) { CrashGuard.caught(e); }
                Library cachedLib = cached;
                if (cachedLib != null) main.post(() -> { if (lib == null) { libSeq = -1; applyLibrary(cachedLib, false); } });
                if (prev == null) prev = cachedLib;
            }
            long t0 = SystemClock.uptimeMillis();
            Library l;
            try {
                appsStamp = Library.appsStamp(this);
                l = Library.load(this, folders, autoFind, apps);
            } catch (Throwable e) {
                // any failure, out of memory included: before, only RuntimeException was caught, so an Error ended this
                // thread with "loading" still set and the first-start screen stayed on "looking for games" with every
                // key ignored. Now the error is kept as a report and the launcher opens (with what was cached, or
                // empty) so Settings and the game folders can still be reached
                CrashGuard.caught(e);
                main.post(() -> {
                    loading = false;
                    main.removeCallbacks(scanTick);
                    if (lib == null) applyLibrary(new Library(), false);
                    Toast.makeText(this, I18n.f(S.LAUNCH_FAILED, e.getClass().getSimpleName() + ": " + e.getMessage()), Toast.LENGTH_LONG).show();
                });
                return;
            }
            lastScanMs = SystemClock.uptimeMillis() - t0;
            lastScanAt = SystemClock.uptimeMillis();
            // right after start-up the SD card may not be mounted yet: keep what we had and look again shortly
            if (prev != null && volumeMissing(prev, l) && cardRetries < 8) {
                cardRetries++;
                cardWait = true;
                main.post(() -> {
                    loading = false;
                    main.postDelayed(() -> { quietScan = true; load(); }, 15_000);
                });
                return;
            }
            cardRetries = 0;
            cardWait = false;
            Library.writeCache(cacheFile, l);
            main.post(() -> {
                loading = false;
                // the list on screen came from the saved copy or from before a card mounted: its pictures may have been
                // looked for while the card was not readable yet and remembered as missing (before, those covers stayed
                // away until a restart), so they are looked for again even when the same games were found
                boolean stale = libSeq != seqAtStart;
                libSeq = seqAtStart;
                if (lib == null || !lib.signature.equals(l.signature)) {
                    if (stale && icons != null) icons.forgetMissing();
                    applyLibrary(l, lib != null);
                } else if (stale) {
                    // the same games: the list, the page and any open menu stay as they are, only the pictures come back
                    for (Library.Platform p : lib.platforms) for (Library.Game g : p.games) g.forgetMissingArt();
                    if (icons != null) icons.forgetMissing();
                    if (shelf != null) { shelf.invalidate(); if (shelfState.menu == null) onFocus(shelf.selected()); }
                }
                // the guide's "what was found" page waits for the scan
                if (guideStep == G_FOUND && shelfState.menu != null && t(S.GUIDE_FOUND).equals(shelfState.menu.title)) showGuide(G_FOUND);
                int n = 0;
                for (Library.Platform p : l.platforms) n += p.games.size();
                if (n == 0) Toast.makeText(this, t(S.NO_GAMES), Toast.LENGTH_LONG).show();
                else if (manual && !reloadPending) Toast.makeText(this, I18n.f(S.SCAN_DONE, n), Toast.LENGTH_SHORT).show();
                if (reloadPending) { reloadPending = false; load(); } else {
                    prepareSearchIndex(); askNewGenres(); writeCatalog(); prepareShells(l);
                    List<Runnable> then = new ArrayList<>(afterLoad);
                    afterLoad.clear();
                    for (Runnable r : then) r.run();
                }
                checkForUpdate(false, null);
                if (Achievements.configured(prefs)) new Thread(() -> Achievements.refresh(prefs, false), "ra").start();
            });
        }, "library").start();
    }

    /** Puts a library on screen; with {@code keep}, the open platform page stays open. */
    private void applyLibrary(Library l, boolean keep) {
        Library.Platform cur = shelfState.current;
        String curName = keep && cur != null && shelf != null && !shelf.isPseudo(cur) ? cur.name : null;
        int curSel = shelfState.sel;
        lib = l;
        if (forgetAfterScan != null) { Theme.forgetPlatform(forgetAfterScan); forgetAfterScan = null; }
        fullLists.clear();
        pinyin.clear();
        shelfState.message = null;
        shelfState.current = null;
        applyHiddenGames();
        applyMerges();
        noteNewGames();
        applyCustomFolders();
        applyFavorites();
        if (cutsBefore != null) {
            // the shortcut just made from the New tile: onto the home page with it
            Set<String> now = cutGameKeys(l);
            now.removeAll(cutsBefore);
            cutsBefore = null;
            if (!now.isEmpty()) {
                for (String k : now) if (!shelfState.homePins.contains(k)) shelfState.homePins.add(k);
                prefs.edit().putString("homePins", String.join("\n", shelfState.homePins)).apply();
            }
        }
        for (Library.Platform p : l.platforms) {
            if (p.isCustom()) continue;
            p.color = prefs.getInt("pcolor:" + p.name, 0);
            p.label = prefs.getString("pname:" + p.name, null);
        }
        if (shelf != null) {
            shelf.setLibrary(l, recentGames());
            if (curName != null) shelf.openByName(curName, curSel);
        } else {
            shelfState.lib = l;
        }
        // not again while the guide or the restore offer is already on screen (a rescan lands here too)
        if (!prefs.contains("lang") && guideStep < 0) showGuide(G_LANG);
        else if (prefs.contains("lang") && guideStep < 0) { maybeAskScreens(); maybeTellIcons(); maybeReopenLogo(); maybeShowNews(); maybeReportReady(); }
    }

    private List<String> folders() {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString("folders", "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private void setFolders(List<String> fs) { prefs.edit().putString("folders", String.join("\n", fs)).apply(); }

    // ---- display mode ----

    private void applyDisplayMode() {
        String mode = prefs.getString("mode", "system");
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Palette.dark = mode.equals("dark") || (mode.equals("system") && night);
    }

    private void showDisplayModeMenu(ShelfView.Menu parent) {
        String mode = prefs.getString("mode", "system");
        ShelfView.Menu m = new ShelfView.Menu(t(S.DISPLAY_MODE), null);
        m.parent = parent;
        String[] keys = {"system", "light", "dark"};
        S[] labels = {S.MODE_SYSTEM, S.MODE_LIGHT, S.MODE_DARK};
        for (int i = 0; i < keys.length; i++) {
            String k = keys[i];
            m.add(t(labels[i]), k.equals(mode), () -> {
                prefs.edit().putString("mode", k).apply();
                applyDisplayMode();
                onSettings();
                if (shelf != null) shelf.invalidate();
            });
        }
        shelf.showMenu(m);
    }

    // ---- emulator choice ----

    private String effectiveCmd(Library.Game g) {
        String c = prefs.getString("emu:" + g.key(), null);
        if (c != null) return c;
        // a pack may repeat the collection's line under each game: that is no choice of its own, so one made for the
        // whole platform counts for the game too. A line of its own stays the game's, also with the same emulator (it
        // may carry options only this game needs), and so does that of a title installed inside an emulator
        if (g.launch != null && (g.platform == null || (g.file != null && g.file.endsWith(".app"))
                || !Library.sameLine(g.launch, g.platform.launch))) return g.launch;
        return platformCmd(g.platform);
    }

    private String platformCmd(Library.Platform p) {
        String c = prefs.getString("pemu:" + p.name, null);
        if (c == null && p.isDiskPage()) c = prefs.getString("pemu:NES", null);   // what was chosen before the disks had a page
        return c != null ? c : p.launch;
    }

    @Override public String chosenCmd(Object item) {
        if (item instanceof Library.Game) return prefs.getString("emu:" + ((Library.Game) item).key(), null);
        if (item instanceof Library.Platform) return prefs.getString("pemu:" + ((Library.Platform) item).name, null);
        return null;
    }

    // ---- which screen a game opens on ----

    /** "upper" or "lower" as chosen for the game, else for its console; null: the emulator's own (main) screen. */
    private String chosenScreen(Object item) {
        if (item instanceof Library.Game) {
            Library.Game g = (Library.Game) item;
            String own = prefs.getString("scr:" + g.key(), null);
            String p = own != null ? own : g.platform == null ? null : prefs.getString("pscr:" + g.platform.name, null);
            return p != null ? p : prefs.getString("screenAll", null);
        }
        return item instanceof Library.Platform ? prefs.getString("pscr:" + ((Library.Platform) item).name, prefs.getString("screenAll", null)) : null;
    }

    /** The screen Android opens apps on (where this window is) is the upper one: true on the Duo, false on the RG DS. */
    private boolean mainIsUpper() { return !swapped; }

    /** Whether the two screens differ in size (the Duo's), from this window's screen and the other one. */
    private boolean screensDiffer() {
        Display mine = windowDisplay(), other = secondDisplay();
        return mine != null && other != null && areaOf(mine) != areaOf(other);
    }

    private static long areaOf(Display d) {
        android.graphics.Point p = new android.graphics.Point();
        d.getRealSize(p);
        return (long) p.x * p.y;
    }

    /** Where games open when neither they nor their console say: the general setting, else Android's main screen. */
    private boolean defaultUpper() {
        String all = prefs.getString("screenAll", null);
        return all != null ? all.equals("upper") : mainIsUpper();
    }

    private String screenName(boolean upper) { return t(upper ? S.SCREEN_UPPER : S.SCREEN_LOWER); }

    @Override public String screenLabel(Object item) {
        if (pres == null) return null;
        String own = item instanceof Library.Game ? prefs.getString("scr:" + ((Library.Game) item).key(), null) : chosenScreen(item);
        if (own != null) return screenName(own.equals("upper"));
        if (item instanceof Library.Game) {
            String p = chosenScreen(item);
            return I18n.f(S.SCREEN_FOLLOW, screenName(p != null ? p.equals("upper") : defaultUpper()));
        }
        return screenName(own != null ? own.equals("upper") : defaultUpper());
    }

    @Override public void onPickScreen(Object item, ShelfView.Menu parent) {
        if (shelf == null) return;
        boolean game = item instanceof Library.Game;
        String title = game ? ((Library.Game) item).title : ((Library.Platform) item).title();
        ShelfView.Menu m = new ShelfView.Menu(t(S.GAME_SCREEN), title);
        m.parent = parent;
        String key = game ? "scr:" + ((Library.Game) item).key() : "pscr:" + ((Library.Platform) item).name;
        String cur = prefs.getString(key, null);
        Runnable back = () -> { if (parent != null && parent.reopen != null) parent.reopen.run(); else shelf.closeMenu(); };
        java.util.function.Consumer<String> set = v -> {
            SharedPreferences.Editor e = prefs.edit();
            if (v == null) e.remove(key); else e.putString(key, v);
            if (!game) for (Library.Platform src : ((Library.Platform) item).mergedFrom) {
                if (v == null) e.remove("pscr:" + src.name); else e.putString("pscr:" + src.name, v);
            }
            e.apply();
            shelf.closeMenu();
            shelf.openEmulatorMenu();
        };
        if (game) {
            String p = chosenScreen(((Library.Game) item).platform);
            m.add(I18n.f(S.SCREEN_FOLLOW, screenName(p != null ? p.equals("upper") : defaultUpper())), cur == null, () -> set.accept(null))
                    .hint(t(S.H_SCREEN_FOLLOW));
        }
        boolean upperNow = cur != null ? cur.equals("upper") : !game && defaultUpper();
        boolean lowerNow = cur != null ? cur.equals("lower") : !game && !defaultUpper();
        // a console set to what the general setting says follows it (and any later change of it)
        m.add(screenName(true), upperNow, () -> set.accept(!game && defaultUpper() ? null : "upper")).hint(t(S.H_SCREEN_UPPER));
        m.add(screenName(false), lowerNow, () -> set.accept(!game && !defaultUpper() ? null : "lower")).hint(t(S.H_SCREEN_LOWER));
        m.onBack = back;
        shelf.showMenu(m);
    }

    // ---- a game on the other screen: this window stays up, so Android does not pause it ----

    /** A game runs on the screen of the second window (the presentation, taken down for it). */
    private boolean gameElsewhere;
    private long lastTouchAt;
    private android.view.View elsewhereNote, elsewhereText;

    /** What this screen does while the game is on the other one: "note" (words, then black), "black", or "launcher". */
    private String elsewhereMode() { return prefs.getString("elsewhere", "note"); }

    /**
     * This window goes quiet as if a game had covered it. Its screen then shows a note that fades to black, stays
     * black, or stays the launcher, free for other apps (a video, a browser) while the game runs on the other screen.
     */
    private void enterGameElsewhere(boolean onUpper) {
        gameElsewhere = true;
        noteKeyDown = -1;
        elsewhereUpper = onUpper;
        if (pres != null) { try { pres.dismiss(); } catch (RuntimeException ignored) { } pres = null; if (!swapped) shelf = null; }
        if (shelf != null && shelfState.menu != null) shelf.closeMenu();
        boolean useHere = elsewhereMode().equals("launcher");
        if (useHere) {
            shelfHere();
            // the game just started leads 继续游玩 on the screen left free
            if (shelf != null && lib != null) shelf.setRecent(recentGames());
        }
        main.removeCallbacks(copyTick);
        stopBanner();
        main.removeCallbacks(idleCheck);
        if (saving) stopSaver();
        if (sfx != null) sfx.pauseMusic();
        if (voice != null) { voice.stop(); voice = null; }
        closeChat();
        closeKeyboard();
        if (top != null) { top.reset(); top.pauseTick(); }
        stopRepeat();
        if (useHere) {
            // the gamepad follows the screen last touched, so it now plays the game and this screen looked frozen to
            // players: say how to bring it here (the first few times only)
            int told = prefs.getInt("padHintShown", 0);
            if (told < 3) {
                prefs.edit().putInt("padHintShown", told + 1).apply();
                main.postDelayed(() -> { if (gameElsewhere) Toast.makeText(this, t(S.PAD_ON_GAME), Toast.LENGTH_LONG).show(); }, 1500);
            }
            // left to the player; after a while untouched it goes black, so a still picture cannot mark an OLED screen
            lastInput = SystemClock.uptimeMillis();
            main.removeCallbacks(elsewhereIdle);
            main.postDelayed(elsewhereIdle, 30_000);
            return;
        }
        Library.paused = true;
        if (icons != null) icons.trim();
        if (elsewhereMode().equals("guide")) showGuidePage(elsewhereGame);
        else showElsewhereNote(elsewhereMode().equals("black"));
    }

    private boolean elsewhereUpper;
    /** The game started on the other screen, for the guide page. */
    private Library.Game elsewhereGame;

    /**
     * "guide" mode: while the game runs on the other screen, this one shows how to play it (the AI's note on controls
     * and basics, kept per game) and a way to look a guide up on the web. Touch only, so the gamepad stays with the
     * game; two minutes untouched and the words go dark (the black stays), a touch brings them back.
     */
    private void showGuidePage(Library.Game g) {
        if (elsewhereNote != null) return;
        if (g == null) { showElsewhereNote(false); return; }
        float w = hereContext().getResources().getDisplayMetrics().widthPixels;
        int pad = (int) (w / 22);
        android.widget.LinearLayout col = new android.widget.LinearLayout(this);
        col.setOrientation(android.widget.LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);
        android.widget.TextView head = new android.widget.TextView(this);
        // the page takes the launcher's own colours (light or dark, and a theme pack's), so it looks like part of it
        head.setTextColor(Palette.text());
        head.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, w / 26f);
        head.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        head.setText(t(S.HOW_TO) + " · " + g.title);
        col.addView(head);
        android.widget.TextView body = new android.widget.TextView(this);
        body.setTextColor(Palette.text2());
        body.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, w / 36f);
        body.setLineSpacing(0, 1.35f);
        body.setPadding(0, pad / 2, 0, pad / 2);
        String cached = prefs.getString("howto:" + g.key(), null);
        body.setText(cached != null ? cached : t(S.GUIDE_NONE));
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(body);
        col.addView(scroll, new android.widget.LinearLayout.LayoutParams(-1, 0, 1f));
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        java.util.function.BiConsumer<String, Runnable> button = (label, run) -> {
            android.widget.TextView b = new android.widget.TextView(this);
            b.setText(label);
            // big, plain buttons a child can hit: the theme's card colour with its text, outlined in its accent
            b.setTextColor(Palette.text());
            b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, w / 34f);
            b.setPadding(pad / 2, pad / 3, pad / 2, pad / 3);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(Palette.card());
            bg.setStroke(Math.max(2, (int) (w / 400)), Palette.accent());
            bg.setCornerRadius(w / 60f);
            b.setBackground(bg);
            b.setOnClickListener(v -> run.run());
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = pad / 3;
            row.addView(b, lp);
        };
        if (cached == null && Ai.from(prefs) != null) button.accept(t(S.GUIDE_WRITE), () -> {
            body.setText(t(S.THINKING));
            Ai ai = Ai.from(prefs);
            String game = g.title + (g.original != null && !g.original.isEmpty() ? " (" + g.original + ")" : "") + ", " + platformName(g);
            String lang = I18n.name();
            new Thread(() -> {
                String a = ai.chat("You explain how to play a retro video game to someone starting it on a handheld emulator whose "
                        + "buttons follow the original console's layout. Write in " + lang + ", plain text without markdown, at most "
                        + "about 180 words: first the controls, then the few rules or systems a newcomer must know. If unsure of a "
                        + "detail, leave it out.", "Game: " + game, 900);
                String err = ai.error;
                main.post(() -> {
                    if (a == null) { body.setText(I18n.f(S.AI_FAILED, err)); return; }
                    String text = a.replace("**", "").replace("##", "").trim();
                    prefs.edit().putString("howto:" + g.key(), text).apply();
                    body.setText(text);
                    row.getChildAt(0).setVisibility(android.view.View.GONE);   // this button: its job is done
                });
            }, "guide").start();
        });
        button.accept(t(S.WEB_GUIDE), () -> {
            // the browser opens on this screen, beside the game
            String q = Uri.encode(g.title + " " + t(S.GUIDE_WORD));
            String url = I18n.index() <= 1 ? "https://search.bilibili.com/all?keyword=" + q : "https://www.youtube.com/results?search_query=" + q;
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        ActivityOptions.makeBasic().setLaunchDisplayId(hereDisplayId()).toBundle());
            } catch (RuntimeException none) {
                Toast.makeText(this, t(S.NO_BROWSER), Toast.LENGTH_LONG).show();
            }
        });
        if (Ai.from(prefs) != null) button.accept(t(S.ASK_AI), () -> companionAsk(g, body, scroll, col, row, w, pad));
        // the screen goes black at once (an OLED pixel that is black is off); a touch brings the page back
        button.accept(t(S.SCREEN_DARK), () -> { main.removeCallbacks(dimNote); dimNote.run(); });
        button.accept(t(S.GUIDE_DONE), this::leaveGameElsewhere);
        android.widget.HorizontalScrollView rowScroll = new android.widget.HorizontalScrollView(this);
        rowScroll.setHorizontalScrollBarEnabled(false);
        rowScroll.addView(row);
        col.addView(rowScroll);
        companionTalk.clear();
        main.removeCallbacks(companionShift);
        if (prefs.getBoolean("companionShift", true)) main.postDelayed(companionShift, 60_000);
        // the first touch on a dark page only wakes it
        android.widget.FrameLayout box = new android.widget.FrameLayout(this) {
            @Override public boolean onInterceptTouchEvent(android.view.MotionEvent ev) {
                if (ev.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    boolean dark = col.getAlpha() < 0.5f;
                    wakeNote(col);
                    return dark;
                }
                return false;
            }
            @Override public boolean onTouchEvent(android.view.MotionEvent ev) { return true; }
        };
        box.setBackgroundColor(0xFF000000);
        box.addView(new CompanionBackdrop(this, col), new android.widget.FrameLayout.LayoutParams(-1, -1));
        box.addView(col, new android.widget.FrameLayout.LayoutParams(-1, -1));
        elsewhereNote = box;
        elsewhereText = col;
        host.addView(box, new android.widget.FrameLayout.LayoutParams(-1, -1));
        wakeNote(col);
    }

    // ---- the game companion: questions about the game asked by touch (typed or spoken) on the free screen ----

    /**
     * Behind the companion page: a deep night-blue gradient with the cross menu's slow ribbon of light, so the page
     * is never a flat black slab and nothing stays lit in one place. It fades out with the page when that goes dark
     * (then it only checks back now and then), and stands still in Duo Lite.
     */
    private static final class CompanionBackdrop extends android.view.View {
        private final android.view.View page;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();

        CompanionBackdrop(android.content.Context c, android.view.View page) { super(c); this.page = page; }

        @Override protected void onDraw(android.graphics.Canvas c) {
            float a = page.getAlpha(), w = getWidth(), h = getHeight();
            if (a > 0.01f && w > 0 && h > 0) {
                int layer = c.saveLayerAlpha(0, 0, w, h, Math.round(a * 255));
                // the launcher's own background colours with a touch of its accent, light or dark as the player chose
                p.setShader(new android.graphics.LinearGradient(0, 0, w * 0.35f, h,
                        blendColor(Palette.shelfTop(), Palette.accent(), 0.12f), Palette.shelfBottom(),
                        android.graphics.Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
                p.setShader(null);
                CrossLook.ribbon(c, p, path, w, h, w / 1280f, h * 0.72f, h * 0.09f);
                c.restoreToCount(layer);
            }
            if (!ShelfView.lite) postInvalidateDelayed(a > 0.01f ? 66 : 500);
        }
    }

    private static int blendColor(int a, int b, float k) {
        int r = Math.round(android.graphics.Color.red(a) * (1 - k) + android.graphics.Color.red(b) * k);
        int g = Math.round(android.graphics.Color.green(a) * (1 - k) + android.graphics.Color.green(b) * k);
        int bl = Math.round(android.graphics.Color.blue(a) * (1 - k) + android.graphics.Color.blue(b) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** This game's questions and answers so far, sent along so a follow-up question makes sense. */
    private final java.util.List<String[]> companionTalk = new java.util.ArrayList<>();

    /**
     * Against burn-in: a lit page left for a whole game marks an OLED screen where it never moves, so the words drift a
     * little every minute (the black around them is pixels off and does not age).
     */
    private final Runnable companionShift = new Runnable() {
        @Override public void run() {
            if (elsewhereText == null || !gameElsewhere) return;
            float r = getResources().getDisplayMetrics().widthPixels / 60f;
            java.util.Random rnd = new java.util.Random();
            elsewhereText.animate().translationX((rnd.nextFloat() * 2 - 1) * r).translationY((rnd.nextFloat() * 2 - 1) * r).setDuration(1500).start();
            main.postDelayed(this, 60_000);
        }
    };

    /** The question box under the guide: typed with the touch keyboard, or spoken while the button is held. */
    private void companionAsk(Library.Game g, android.widget.TextView body, android.widget.ScrollView scroll,
                              android.widget.LinearLayout col, android.widget.LinearLayout row, float w, int pad) {
        if (col.findViewWithTag("ask") != null) return;
        android.widget.LinearLayout ask = new android.widget.LinearLayout(this);
        ask.setTag("ask");
        ask.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        ask.setGravity(android.view.Gravity.CENTER_VERTICAL);
        android.widget.EditText in = new android.widget.EditText(this);
        in.setHint(t(S.COMPANION_HINT));
        in.setTextColor(Palette.text());
        in.setHintTextColor(Palette.text3());
        in.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, w / 40f);
        in.setSingleLine(true);
        // the keyboard over the lower half only (not its full-screen editor), the question box being at the top
        in.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
        android.graphics.drawable.GradientDrawable fieldBg = new android.graphics.drawable.GradientDrawable();
        fieldBg.setColor(Palette.cardSoft());
        fieldBg.setCornerRadius(w / 60f);
        in.setBackground(fieldBg);
        in.setPadding(pad / 2, pad / 4, pad / 2, pad / 4);
        ask.addView(in, new android.widget.LinearLayout.LayoutParams(0, -2, 1f));
        java.util.function.Consumer<String> send = q -> {
            if (q == null || q.trim().isEmpty()) return;
            in.setText("");
            hideKeyboardOf(in);
            companionQuestion(g, q.trim(), body, scroll, col);
        };
        in.setOnEditorActionListener((v, id, e) -> { send.accept(in.getText().toString()); return true; });
        java.util.function.Function<String, android.widget.TextView> chip = label -> {
            android.widget.TextView b = new android.widget.TextView(this);
            b.setText(label);
            // big, plain buttons a child can hit: the theme's card colour with its text, outlined in its accent
            b.setTextColor(Palette.text());
            b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, w / 34f);
            b.setPadding(pad / 2, pad / 3, pad / 2, pad / 3);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(Palette.card());
            bg.setStroke(Math.max(2, (int) (w / 400)), Palette.accent());
            bg.setCornerRadius(w / 60f);
            b.setBackground(bg);
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = pad / 3;
            ask.addView(b, lp);
            return b;
        };
        chip.apply(t(S.SEND)).setOnClickListener(v -> send.accept(in.getText().toString()));
        if (AiImage.from(prefs) != null) {
            android.widget.TextView talk = chip.apply(t(S.HOLD_TO_TALK));
            talk.setOnTouchListener((v, ev) -> {
                int a = ev.getActionMasked();
                if (a == android.view.MotionEvent.ACTION_DOWN) {
                    if (voice != null || !voiceReady()) return true;
                    Voice vc = new Voice();
                    if (!vc.start()) { Toast.makeText(this, I18n.f(S.VOICE_FAILED, String.valueOf(vc.error)), Toast.LENGTH_LONG).show(); return true; }
                    voice = vc;
                    talk.setText(t(S.LISTENING));
                } else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) {
                    Voice vc = voice;
                    talk.setText(t(S.HOLD_TO_TALK));
                    if (vc == null) return true;
                    voice = null;
                    byte[] wav = vc.stop();
                    if (wav == null) return true;
                    in.setHint(t(S.TRANSCRIBING));
                    AiImage img = AiImage.from(prefs);
                    new Thread(() -> {
                        String heard = vc.transcribe(img, wav);
                        main.post(() -> {
                            in.setHint(t(S.COMPANION_HINT));
                            if (heard == null || heard.trim().isEmpty()) Toast.makeText(this, I18n.f(S.VOICE_FAILED, String.valueOf(vc.error)), Toast.LENGTH_LONG).show();
                            else send.accept(heard);
                        });
                    }, "companion-voice").start();
                }
                return true;
            });
        }
        ask.setPadding(0, pad / 3, 0, 0);
        col.addView(ask, 1);
        in.requestFocus();
        wakeNote(col);
    }

    private void hideKeyboardOf(android.view.View v) {
        android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    /** Asks the AI about the running game; the answer goes under the guide, newest last. */
    private void companionQuestion(Library.Game g, String q, android.widget.TextView body, android.widget.ScrollView scroll, android.view.View col) {
        Ai ai = Ai.from(prefs);
        if (ai == null) return;
        String before = body.getText().toString();
        String shown = before + "\n\n" + t(S.YOU_ASKED) + q + "\n" + t(S.THINKING);
        body.setText(shown);
        scroll.post(() -> scroll.fullScroll(android.view.View.FOCUS_DOWN));
        wakeNote(col);
        String game = g.title + (g.original != null && !g.original.isEmpty() ? " (" + g.original + ")" : "") + ", " + platformName(g);
        StringBuilder talk = new StringBuilder();
        for (String[] qa : companionTalk) talk.append("Q: ").append(qa[0]).append("\nA: ").append(qa[1]).append("\n");
        new Thread(() -> {
            String a = ai.chat("You keep someone company while they play a retro video game on a handheld, answering their "
                    + "questions about it: where to go, how to beat something, what an item does. Answer in the language the "
                    + "question is written in, short and practical (at most about 120 words, plain text, no markdown). If you "
                    + "are not sure about a specific detail, say so rather than guessing; avoid spoiling the story unless asked.",
                    "Game: " + game + (talk.length() > 0 ? "\nEarlier:\n" + talk : "") + "\nQuestion: " + q, 700);
            String err = ai.error;
            main.post(() -> {
                if (!gameElsewhere || elsewhereText != col) return;
                String text = a != null ? a.replace("**", "").replace("##", "").trim() : I18n.f(S.AI_FAILED, err);
                if (a != null) { companionTalk.add(new String[]{q, text}); while (companionTalk.size() > 4) companionTalk.remove(0); }
                body.setText(before + "\n\n" + t(S.YOU_ASKED) + q + "\n" + text);
                scroll.post(() -> scroll.fullScroll(android.view.View.FOCUS_DOWN));
                wakeNote(col);
            });
        }, "companion").start();
    }

    /** "launcher" mode: the shelf on this screen (on the Duo it lived in the second window) until the game is over. */
    private void shelfHere() {
        if (shelf == null || shelf.getParent() != host) {
            if (top.getParent() != null) ((android.view.ViewGroup) top.getParent()).removeView(top);
            if (shelf != null && shelf.getParent() != null) ((android.view.ViewGroup) shelf.getParent()).removeView(shelf);
            shelf = new ShelfView(hereContext(), shelfState, icons, this);
            host.addView(shelf, 0, new android.widget.FrameLayout.LayoutParams(-1, -1));
            fillNewShelf();
        }
        dropStrayShelves();
    }

    /**
     * Only the shelf the keys go to may be on this screen: one left over from an earlier layout would show menus the
     * gamepad no longer moves.
     */
    private void dropStrayShelves() {
        for (int i = host.getChildCount() - 1; i >= 0; i--) {
            android.view.View v = host.getChildAt(i);
            if (v instanceof ShelfView && v != shelf) host.removeViewAt(i);
        }
    }

    /** In "launcher" mode: two minutes without a touch or key here, and the screen goes black until the next one. */
    private final Runnable elsewhereIdle = new Runnable() {
        @Override public void run() {
            if (!gameElsewhere || elsewhereNote != null) return;
            if (SystemClock.uptimeMillis() - lastInput > 120_000) showElsewhereNote(true);
            else main.postDelayed(this, 30_000);
        }
    };

    /** The black page over this screen, its words shown for a moment unless it starts dark. */
    private void showElsewhereNote(boolean dark) {
        if (elsewhereNote != null) return;
        android.widget.TextView note = new android.widget.TextView(this);
        note.setTextColor(0xFF9AA0A6);
        note.setGravity(android.view.Gravity.CENTER);
        int wide = hereContext().getResources().getDisplayMetrics().widthPixels;
        note.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, wide / 34f);
        int pad = wide / 12;
        note.setPadding(pad, 0, pad, 0);
        note.setLineSpacing(0, 1.3f);
        boolean useHere = elsewhereMode().equals("launcher");
        note.setText(I18n.f(S.PLAYING_ELSEWHERE, screenName(elsewhereUpper)) + "\n\n"
                + t(useHere ? S.H_PLAYING_ELSEWHERE_USE : S.H_PLAYING_ELSEWHERE));
        // a lit line left on for a whole game marks an OLED screen: the words fade out and the screen stays black
        // (pixels off); a touch shows them for a moment, and a touch while they show acts
        note.setOnClickListener(v -> {
            if (note.getAlpha() < 0.5f) wakeNote(note);
            else if (useHere) hideElsewhereNote();
            else leaveGameElsewhere();
        });
        // the black stays when the words fade (only they go transparent)
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        box.setBackgroundColor(0xFF000000);
        box.addView(note, new android.widget.FrameLayout.LayoutParams(-1, -1));
        elsewhereNote = box;
        elsewhereText = note;
        host.addView(box, new android.widget.FrameLayout.LayoutParams(-1, -1));
        if (dark) note.setAlpha(0f); else wakeNote(note);
    }

    /** "launcher" mode: the black page goes and the launcher is there to use again. */
    private void hideElsewhereNote() {
        main.removeCallbacks(dimNote);
        if (elsewhereNote != null) { host.removeView(elsewhereNote); elsewhereNote = null; elsewhereText = null; }
        lastInput = SystemClock.uptimeMillis();
        main.removeCallbacks(elsewhereIdle);
        main.postDelayed(elsewhereIdle, 30_000);
    }

    private final Runnable dimNote = () -> { if (elsewhereText != null) elsewhereText.animate().alpha(0f).setDuration(600).start(); };

    /** The words on the black screen for five seconds. */
    private void wakeNote(android.view.View note) {
        note.animate().cancel();
        note.setAlpha(1f);
        main.removeCallbacks(dimNote);
        int after = elsewhereMode().equals("guide") ? prefs.getInt("companionDark", 120) : 5;
        if (after > 0) main.postDelayed(dimNote, after * 1000L);
    }

    /** The game is over (or the player says so): the session is counted and both screens come back. */
    /** The second screen Android offers for a window of ours, or null (a single screen). */
    private Display secondDisplay() {
        Display[] ds = getSystemService(DisplayManager.class).getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION);
        for (Display d : ds) if (d.getDisplayId() != windowDisplay().getDisplayId()) return d;
        return null;
    }

    private void leaveGameElsewhere() {
        if (!gameElsewhere) return;
        // the player said so while the game still runs on the other screen: no "could not start" note for it
        boolean stillRunning = GameHost.gameOnTop();
        String ranIn = prefs.getString("running", "");
        String ranPkg = ranIn.substring(ranIn.lastIndexOf('\n') + 1);
        if (ranPkg.contains("retroarch")) {
            boolean stays = stillRunning && keepsOldGame(ranPkg);
            raLeft = stays ? elsewhereGame : null;
            raInSight = stays && companion == null;   // on the other screen, where no page of ours comes over it
        }
        gameElsewhere = false;
        // left from the companion page while the game still runs, or was swiped away: the launcher comes back on its
        // own screen. Asked for by the page while it is still up: from an app with no page in front Android refuses
        // it, and that screen stayed at Android's home with only this one back
        if (companion != null && (stillRunning || GameHost.gone()) && !resumedNow) {
            try {
                companion.startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                        ActivityOptions.makeBasic().setLaunchDisplayId(windowDisplay() != null ? windowDisplay().getDisplayId() : Display.DEFAULT_DISPLAY).toBundle());
            } catch (RuntimeException ignored) {
            }
        }
        giveHostBack();
        GameHost.close();
        main.removeCallbacks(dimNote);
        main.removeCallbacks(elsewhereIdle);
        main.removeCallbacks(companionShift);
        if (voice != null) { voice.stop(); voice = null; }
        if (elsewhereNote != null) { host.removeView(elsewhereNote); elsewhereNote = null; elsewhereText = null; }
        Library.paused = false;
        finishPlaySession(!stillRunning);
        if (top != null) top.resumeTick();
        if (sfx != null) sfx.resumeMusic();
        lastInput = SystemClock.uptimeMillis();
        main.removeCallbacks(idleCheck);
        main.postDelayed(idleCheck, 15_000);
        main.removeCallbacks(copyTick);
        main.postDelayed(copyTick, 30_000);
        showShelf();
        if (shelf != null && lib != null) {
            shelf.setRecent(recentGames());
            if (shelfState.menu == null) onFocus(shelf.selected());
        }
    }

    @Override public void onChoose(Object item, String cmd) {
        String k = item instanceof Library.Game ? "emu:" + ((Library.Game) item).key() : "pemu:" + ((Library.Platform) item).name;
        SharedPreferences.Editor e = prefs.edit();
        if (cmd == null) e.remove(k); else e.putString(k, cmd);
        if (item instanceof Library.Platform) for (Library.Platform src : ((Library.Platform) item).mergedFrom) {
            if (cmd == null) e.remove("pemu:" + src.name); else e.putString("pemu:" + src.name, cmd);
        }
        e.apply();
    }

    // ---- settings ----

    /** The settings page last shown, so a refresh keeps the category and rows where they were. */
    private ShelfView.Menu settingsPage;

    @Override public void onSettings() {
        if (shelf == null) return;
        ShelfView.Menu old = settingsPage;
        ShelfView.Menu page = new ShelfView.Menu(t(S.SETTINGS), "Duo Launcher " + versionName());
        settingsPage = page;
        ShelfView.Menu look = page.tab(t(S.TAB_LOOK), 0xFFE07A3F), games = page.tab(t(S.TAB_LIBRARY), 0xFF2BAE66),
                play = page.tab(t(S.TAB_PLAY), 0xFF6366F1), ai = page.tab(t(S.TAB_AI), 0xFF9B5DE5), data = page.tab(t(S.TAB_DATA), 0xFF14A38B),
                tools = page.tab(t(S.TOOLS), 0xFF2F8BFF), sys = page.tab(t(S.TAB_SYSTEM), 0xFF6D8299);

        // look and sound; Duo Lite first, since it switches several of the rows below off at once
        boolean lite = prefs.getBoolean("lite", false);
        look.toggle(t(S.LITE), lite, () -> {
            prefs.edit().putBoolean("lite", !lite).apply();
            applyLite();
            if (!lite) { stopBanner(); Toast.makeText(this, t(S.LITE_ON), Toast.LENGTH_LONG).show(); }
            if (shelf != null) shelf.invalidate();
            onSettings();
        }).hint(t(S.H_LITE));
        String mode = prefs.getString("mode", "system");
        look.add(t(S.DISPLAY_MODE) + "  ·  " + t(mode.equals("dark") ? S.MODE_DARK : mode.equals("light") ? S.MODE_LIGHT : S.MODE_SYSTEM),
                false, () -> showDisplayModeMenu(look));
        String styleNow = prefs.getString("homeStyle", "");
        int styleIdx = styleNow.equals("pages") ? 1 : styleNow.equals("cross") ? 2 : styleNow.equals("handheld") ? 3 : styleNow.equals("glass") ? 4 : 0;
        S[] styleNames = {S.STYLE_FOLDERS, S.STYLE_PAGES, S.STYLE_CROSS, S.STYLE_HANDHELD, S.STYLE_GLASS},
                styleHints = {S.H_STYLE_FOLDERS, S.H_STYLE_PAGES, S.H_STYLE_CROSS, S.H_STYLE_HANDHELD, S.H_STYLE_GLASS};
        look.add(t(S.HOME_STYLE) + "  ·  " + t(styleNames[styleIdx]), false, () -> {
            ShelfView.Menu hm = new ShelfView.Menu(t(S.HOME_STYLE), null);
            hm.parent = look;
            String[] ids = {"", "pages", "cross", "handheld", "glass"};
            // listed as Duo Launcher 1, 2, 3, then the PSP and handheld styles
            int[] order = {0, 1, 4, 2, 3};
            for (int n = 0; n < order.length; n++) {
                int k = order[n];
                String id = ids[k];
                hm.add(t(styleNames[k]), k == styleIdx, () -> setHomeStyle(id)).hint(t(styleHints[k]));
                if (k == styleIdx) hm.sel = n;
            }
            shelf.showMenu(hm);
        }).hint(t(styleHints[styleIdx]));
        if (styleIdx == 1 || styleIdx == 3 || styleIdx == 4) {
            // channel pages: one calm colour unless the player wants it to follow the chosen platform (the glass
            // style's backdrop is a picture, so it has no colour to follow)
            boolean tintOn = ShelfView.pagesTint;
            if (styleIdx == 4) {
                boolean clearOn = WiiLook.clear;
                look.toggle(t(S.GLASS_CLEAR), clearOn, () -> {
                    prefs.edit().putBoolean("glassClear", !clearOn).apply();
                    WiiLook.clear = !clearOn;
                    if (shelf != null) shelf.invalidate();
                    if (top != null) top.invalidate();
                    onSettings();
                }).hint(t(S.H_GLASS_CLEAR));
                if (clearOn) {
                    boolean iconsOn = WiiLook.clearIcons;
                    look.toggle(t(S.GLASS_CLEAR_ICONS), iconsOn, () -> {
                        prefs.edit().putBoolean("glassClearIcons", !iconsOn).apply();
                        WiiLook.clearIcons = !iconsOn;
                        if (shelf != null) shelf.invalidate();
                        onSettings();
                    }).hint(t(S.H_GLASS_CLEAR_ICONS));
                }
                boolean flowOn = WiiLook.flow;
                look.toggle(t(S.GLASS_FLOW), flowOn, () -> {
                    prefs.edit().putBoolean("glassFlow", !flowOn).apply();
                    WiiLook.flow = !flowOn;
                    if (shelf != null) shelf.invalidate();
                    if (top != null) top.invalidate();
                    onSettings();
                }).hint(t(S.H_GLASS_FLOW));
                boolean wgOn = WiiLook.widgets;
                look.toggle(t(S.GLASS_WIDGETS), wgOn, () -> {
                    prefs.edit().putBoolean("glassWidgets", !wgOn).apply();
                    WiiLook.widgets = !wgOn;
                    onSettings();
                }).hint(t(S.H_GLASS_WIDGETS));
            }
            if (styleIdx != 4) look.toggle(t(S.PAGES_TINT), tintOn, () -> {
                prefs.edit().putBoolean("pagesTint", !tintOn).apply();
                ShelfView.pagesTint = !tintOn;
                if (shelf != null) { shelf.invalidate(); shelf.fireFocus(); }
                onSettings();
            }).hint(t(S.H_PAGES_TINT));
            // the game page: picture beside the text, picture filling the screen, or the cover in the middle
            if (styleIdx == 1 || styleIdx == 4) {
            int glRow = look.labels.size();
            look.add(gameLayoutLabel(), false, () -> {
                TopView.gameLayout = (TopView.gameLayout + 1) % 3;
                prefs.edit().putInt("gameLayout", TopView.gameLayout).apply();
                look.labels.set(glRow, gameLayoutLabel());
                if (shelf != null) { shelf.invalidate(); shelf.fireFocus(); }
            }).hint(t(S.H_GAME_LAYOUT));
            }
        }
        if (styleIdx == 2) {
            // the cross menu's own choices: its background and its icons
            int bgMode = ShelfView.crossBgMode;
            S[] bgNames = {S.CROSS_BG_FIXED, S.CROSS_BG_MONTH, S.CROSS_BG_FOLLOW}, bgHints = {S.H_CROSS_BG_FIXED, S.H_CROSS_BG_MONTH, S.H_CROSS_BG_FOLLOW};
            look.add(t(S.CROSS_BG) + "  ·  " + t(bgNames[bgMode]), false, () -> showCrossBgMenu(look)).hint(t(bgHints[bgMode]));
            look.add(t(S.CROSS_ICONS) + "  ·  " + t(ShelfView.crossWhite ? S.CROSS_ICONS_WHITE : S.CROSS_ICONS_COLOUR), false, () -> {
                ShelfView.crossWhite = !ShelfView.crossWhite;
                prefs.edit().putBoolean("crossWhite", ShelfView.crossWhite).apply();
                onSettings();
            });
            look.toggle(t(S.CROSS_GAME_ART), ShelfView.crossGameArt, () -> {
                ShelfView.crossGameArt = !ShelfView.crossGameArt;
                prefs.edit().putBoolean("crossGameArt", ShelfView.crossGameArt).apply();
                onSettings();
            }).hint(t(S.H_CROSS_GAME_ART));
            look.add(t(S.CROSS_WINDOW) + "  ·  " + t(TopView.crossWindow ? S.CROSS_WINDOW_ON : S.CROSS_WINDOW_OFF), false, () -> {
                TopView.crossWindow = !TopView.crossWindow;
                prefs.edit().putBoolean("crossWindow", TopView.crossWindow).apply();
                onSettings();
            }).hint(t(S.H_CROSS_WINDOW));
        }
        look.add(t(S.APPEARANCE), false, () -> showAppearanceMenu(look));
        look.add(t(S.OWN_LOGO) + "  ·  " + t(Theme.isCustom(Theme.LOGO, Theme.CONSOLE) ? S.LOWER_BG_OWN : Theme.classicLogo ? S.LOGO_CLASSIC : S.DEFAULT), false, () -> showLogoMenu(look))
                .hint(t(S.H_OWN_LOGO));
        look.add(t(S.LOWER_BG) + "  ·  " + t(Theme.isCustom(Theme.LOWER, Theme.BACKGROUND) || Theme.isCustom(Theme.LOWER, Theme.BACKGROUND_DARK) ? S.LOWER_BG_OWN : S.DEFAULT),
                false, () -> showLowerBgMenu(look)).hint(t(S.H_LOWER_BG));
        boolean glassOn = ShelfView.pageGlass;
        look.toggle(t(S.SETTINGS_GLASS), glassOn, () -> {
            prefs.edit().putBoolean("settingsGlass", !glassOn).apply();
            ShelfView.pageGlass = !glassOn;
            onSettings();
        }).hint(t(S.H_SETTINGS_GLASS));
        if (ShelfView.pages) look.add(t(S.PLAZA_PICKS), false, () -> showPicksMenu(look)).hint(t(S.H_PICKS_SETTINGS));
        int batRow = look.labels.size();
        look.add(batteryLabel(), false, () -> showBatteryMenu(look, batRow, 0)).hint(t(S.H_BATTERY));
        boolean swapPref = prefs.getBoolean("swapScreens", false);
        look.toggle(t(S.SWAP_SCREENS), swapPref, () -> swapAndConfirm(this::onSettings, this::onSettings))
                .hint(t(S.H_SWAP_SCREENS));
        if (pres != null || swapped) {
            boolean up = defaultUpper();
            look.add(t(S.SCREEN_ALL) + "  ·  " + screenName(up), false, () -> {
                ShelfView.Menu sm = new ShelfView.Menu(t(S.SCREEN_ALL), null);
                sm.parent = look;
                for (boolean u : new boolean[]{true, false})
                    sm.add(screenName(u), u == up, () -> {
                        // Android's own screen needs no setting: it is what every game did before
                        if (u == mainIsUpper()) prefs.edit().remove("screenAll").apply();
                        else prefs.edit().putString("screenAll", u ? "upper" : "lower").apply();
                        onSettings();
                    }).hint(t(u ? S.H_SCREEN_UPPER : S.H_SCREEN_LOWER));
                sm.sel = up ? 0 : 1;
                shelf.showMenu(sm);
            }).hint(t(S.H_SCREEN_ALL));
        }
        S[] modes = {S.ELSEWHERE_NOTE, S.ELSEWHERE_BLACK, S.ELSEWHERE_LAUNCHER, S.ELSEWHERE_GUIDE};
        String[] keys = {"note", "black", "launcher", "guide"};
        int now = Math.max(0, java.util.Arrays.asList(keys).indexOf(elsewhereMode()));
        look.add(t(S.ELSEWHERE) + "  ·  " + t(modes[now]), false, () -> {
            ShelfView.Menu em = new ShelfView.Menu(t(S.ELSEWHERE), null);
            em.parent = look;
            for (int i = 0; i < keys.length; i++) {
                String k = keys[i];
                em.add(t(modes[i]), i == now, () -> { prefs.edit().putString("elsewhere", k).apply(); onSettings(); })
                        .hint(t(i == 0 ? S.H_ELSEWHERE_NOTE : i == 1 ? S.H_ELSEWHERE_BLACK : i == 2 ? S.H_ELSEWHERE_LAUNCHER : S.H_ELSEWHERE_GUIDE));
            }
            em.sel = now;
            shelf.showMenu(em);
        }).hint(t(S.H_ELSEWHERE));
        if (keys[now].equals("guide")) {
            int[] darkAfter = {120, 300, 600, 0};
            S[] darkNames = {S.DARK_2_MIN, S.DARK_5_MIN, S.DARK_10_MIN, S.STAY_ON};
            int dNow = Math.max(0, java.util.Arrays.stream(darkAfter).boxed().collect(java.util.stream.Collectors.toList()).indexOf(prefs.getInt("companionDark", 120)));
            look.add(t(S.COMPANION_DARK) + "  ·  " + t(darkNames[dNow]), false, () -> {
                ShelfView.Menu dm = new ShelfView.Menu(t(S.COMPANION_DARK), null);
                dm.parent = look;
                for (int i = 0; i < darkAfter.length; i++) {
                    int v = darkAfter[i];
                    dm.add(t(darkNames[i]), i == dNow, () -> { prefs.edit().putInt("companionDark", v).apply(); onSettings(); })
                            .hint(t(v == 0 ? S.H_STAY_ON : S.H_COMPANION_DARK));
                }
                dm.sel = dNow;
                shelf.showMenu(dm);
            }).hint(t(S.H_COMPANION_DARK));
            boolean shiftOn = prefs.getBoolean("companionShift", true);
            look.toggle(t(S.COMPANION_SHIFT), shiftOn, () -> {
                prefs.edit().putBoolean("companionShift", !shiftOn).apply();
                onSettings();
            }).hint(t(S.H_COMPANION_SHIFT));
        }
        File pack = Theme.packDir();
        String themeNow = prefs.getString("theme", "");
        String themeName = pack != null ? Theme.packName(pack) : themeNow.equals("custom") ? t(S.CUSTOM_COLORS)
                : themeNow.startsWith("preset:") ? presetName(themeNow) : t(S.DEFAULT);
        look.add(t(S.THEME) + "  ·  " + themeName, false, () -> showThemeMenu(look));
        int fontRow = look.labels.size();
        look.add(t(S.FONT_SIZE) + "  ·  " + t(TEXT_SIZE_NAMES[prefs.getInt("textScale", 1)]), false, () -> showTextSizeMenu(fontRow));
        int gridRow = look.labels.size();
        look.add(gridLabel(), false, () -> showGridMenu(gridRow)).hint(t(S.H_GRID));
        int padRow = look.labels.size();
        look.add(tilePadLabel(), false, () -> {
            shelfState.tilePad = (shelfState.tilePad + 1) % 4;
            prefs.edit().putInt("tilePad", shelfState.tilePad).apply();
            look.labels.set(padRow, tilePadLabel());
            shelf.invalidate();
        });
        int fitRow = look.labels.size();
        look.add(tileFitLabel(), false, () -> {
            // shown as auto, crop, stretch, whole
            int[] next = {1, 2, 3, 0};
            int v = next[Math.max(0, Math.min(3, prefs.getInt("tileFit", 3)))];
            prefs.edit().putInt("tileFit", v).apply();
            Icons.tileFit = v;
            icons.forgetTiles();
            look.labels.set(fitRow, tileFitLabel());
            shelf.invalidate();
        }).hint(t(S.H_TILE_FIT));
        // NDS/3DS tiles: the little icon stored in the game, or the cover like every other platform
        int romRow = look.labels.size();
        look.add(romIconLabel(), false, () -> {
            boolean on = !prefs.getBoolean("romIconTile", true);
            prefs.edit().putBoolean("romIconTile", on).apply();
            Icons.romIconTile = on;
            icons.forgetTiles();
            look.labels.set(romRow, romIconLabel());
            shelf.invalidate();
        }).hint(t(S.H_ROM_ICON_TILE));
        // the realistic console, tool and genre icons, or the earlier rounded ones
        int iconRow = look.labels.size();
        look.add(iconStyleLabel(), false, () -> {
            boolean classic = !prefs.getBoolean("classicIcons", false);
            prefs.edit().putBoolean("classicIcons", classic).apply();
            Theme.setClassicIcons(classic);
            look.labels.set(iconRow, iconStyleLabel());
            shelf.refresh();
            top.invalidate();
        }).hint(t(S.H_ICON_STYLE));
        int footRow = look.labels.size();
        look.add(footerLabel(), false, () -> showFooterMenu(look, footRow, 0)).hint(t(S.H_FOOTER_BAR));
        boolean video = prefs.getBoolean("videoPreview", true);
        // under Duo Lite these read off, and say why instead of switching
        Runnable liteSays = () -> Toast.makeText(this, t(S.LITE_ON), Toast.LENGTH_LONG).show();
        look.toggle(t(S.VIDEO_PREVIEW), video && !lite, lite ? liteSays : () -> {
            prefs.edit().putBoolean("videoPreview", !video).apply();
            applyLite();
            onSettings();
        });
        int volRow = look.labels.size();
        look.add(videoVolumeLabel(), false, () -> {
            prefs.edit().putInt("videoVolume", (prefs.getInt("videoVolume", 2) + 1) % 3).apply();
            applyVideoVolume();
            look.labels.set(volRow, videoVolumeLabel());
            shelf.invalidate();
        }).hint(t(S.H_VIDEO_VOLUME));
        boolean sounds = prefs.getBoolean("sounds", true);
        look.toggle(t(S.SOUNDS), sounds, () -> {
            prefs.edit().putBoolean("sounds", !sounds).apply();
            sfx.enabled = !sounds;
            onSettings();
        });
        if (sfx.hasMusic()) {
            boolean music = prefs.getBoolean("music", true);
            look.toggle(t(S.MUSIC), music, () -> {
                prefs.edit().putBoolean("music", !music).apply();
                sfx.musicEnabled = !music;
                if (music) sfx.pauseMusic(); else sfx.resumeMusic();
                onSettings();
            });
        }
        boolean banner = prefs.getBoolean("bannerMusic", true);
        look.toggle(t(S.BANNER_MUSIC), banner && !lite, lite ? liteSays : () -> {
            prefs.edit().putBoolean("bannerMusic", !banner).apply();
            if (banner) stopBanner();
            onSettings();
        });
        int saverMin = prefs.getInt("screensaver", 5);
        look.add(t(S.SCREENSAVER) + "  ·  " + (saverMin == 0 ? t(S.OFF) : I18n.f(S.MINUTES, saverMin)), false, () -> {
            ShelfView.Menu sm = new ShelfView.Menu(t(S.SCREENSAVER), null);
            sm.parent = look;
            for (int v : new int[]{0, 1, 3, 5, 10, 20}) {
                sm.add(v == 0 ? t(S.OFF) : I18n.f(S.MINUTES, v), v == saverMin, () -> {
                    prefs.edit().putInt("screensaver", v).apply();
                    onSettings();
                });
            }
            shelf.showMenu(sm);
        });

        // home and library
        games.add(t(S.GAME_FOLDERS), false, () -> showFoldersMenu(games));
        games.add(t(S.CHOOSE_APPS), false, () -> showAppsMenu(games, 0));
        boolean guess = prefs.getBoolean("guessGames", true);
        games.toggle(t(S.GUESS_GAMES), guess, () -> {
            prefs.edit().putBoolean("guessGames", !guess).apply();
            Library.guessGames = !guess;
            load();
            onSettings();
        }).hint(t(S.H_GUESS_GAMES));
        games.add(t(S.ADD_SHORTCUT), false, () -> { pinNextShortcut = false; showShortcutMakers(games); }).hint(t(S.H_ADD_SHORTCUT));
        games.add(t(S.HIDDEN_FOLDERS) + (shelfState.hidden.isEmpty() ? "" : "  ·  " + shelfState.hidden.size()), false, () -> showHiddenMenu(games, 0));
        int rulesOn = prefs.getStringSet("nameClean", new HashSet<>()).size();
        games.add(t(S.NAME_CLEAN) + "  ·  " + (rulesOn == 0 ? t(S.OFF) : String.valueOf(rulesOn)), rulesOn > 0,
                () -> showNameCleanMenu(games, 0, new boolean[1]));
        if (!hiddenGames.isEmpty())
            games.add(t(S.HIDDEN_GAMES) + "  ·  " + hiddenGames.size(), false, () -> showHiddenGamesMenu(games, 0));
        games.add(t(S.SOURCES) + "  ·  " + Sources.countOn() + " / " + Sources.ALL.length, false, () -> showSourcesMenu(games, 0))
                .hint(t(S.H_SOURCES));
        int artRow = games.labels.size();
        games.add(artOrderLabel(), false, () -> showArtOrderMenu(games, artRow)).hint(t(S.H_ART_ORDER));
        boolean badges = prefs.getBoolean("newBadges", true);
        games.toggle(t(S.NEW_BADGES), badges, () -> {
            prefs.edit().putBoolean("newBadges", !badges).apply();
            ShelfView.newBadges = !badges;
            shelf.invalidate();
            onSettings();
        });
        List<Library.Game> freshNow = allNewGames();
        if (badges && !freshNow.isEmpty())
            games.add(I18n.f(S.MARK_ALL_SEEN, freshNow.size()), false, () -> { onMarkSeen(freshNow); onSettings(); });

        // playing
        play.add(t(S.BUTTONS), false, () -> showButtonsMenu(0));
        boolean ra = Achievements.configured(prefs);
        play.add("RetroAchievements  ·  " + (ra ? prefs.getString("ra.user", "") : t(S.OFF)), ra, () -> showRaMenu(play));
        play.add(t(S.REPORTS), false, () -> showReportSettings(0)).hint(t(S.H_REPORTS));
        boolean askDisc = prefs.getBoolean("askDisc", true);
        play.toggle(t(S.ASK_DISC), askDisc, () -> {
            prefs.edit().putBoolean("askDisc", !askDisc).apply();
            onSettings();
        }).hint(t(S.H_ASK_DISC));
        if (hasDeviceRaSetup()) {
            boolean raLook = raDeviceLook;
            play.toggle(t(S.RA_DEVICE_LOOK), raLook, () -> {
                prefs.edit().putBoolean("raDeviceLook", !raLook).apply();
                raDeviceLook = !raLook;
                onSettings();
            }).hint(t(S.H_RA_DEVICE_LOOK));
            boolean borders = prefs.getBoolean("raBorders", false);
            play.toggle(t(S.RA_BORDERS), borders, () -> {
                prefs.edit().putBoolean("raBorders", !borders).apply();
                if (!borders) fetchBorders();
                onSettings();
            }).hint(t(S.H_RA_BORDERS));
            if (borders) {
                int style = prefs.getInt("borderStyle", 0);
                play.add(t(S.BORDER_STYLE) + "  ·  " + t(style == 1 ? S.BORDER_AMBIENT : S.BORDER_AUTO), false, () -> {
                    prefs.edit().putInt("borderStyle", 1 - style).apply();
                    onSettings();
                }).hint(t(S.H_BORDER_STYLE));
                boolean guard = prefs.getBoolean("borderGuard", true);
                play.toggle(t(S.BORDER_GUARD), guard, () -> {
                    prefs.edit().putBoolean("borderGuard", !guard).apply();
                    onSettings();
                }).hint(t(S.H_BORDER_GUARD));
            }
            long bytes = Border.size();
            if (bytes > 0) play.add(t(S.RA_BORDERS_CLEAR) + "  ·  " + android.text.format.Formatter.formatShortFileSize(this, bytes), false, () -> {
                Border.clear();
                Toast.makeText(this, t(S.DELETED), Toast.LENGTH_SHORT).show();
                onSettings();
            }).hint(t(S.H_RA_BORDERS_CLEAR));
        }

        // AI: the two things to do with it, then three doors (services, library jobs, chat history) and the cost
        aiTab = ai;
        ai.add(t(S.AI_CHAT), false, () -> { shelf.closeMenu(); startChat(); });
        ai.add(t(S.AI_PICK), false, this::aiPick);
        int aiOn = (Ai.from(prefs) != null ? 1 : 0) + (AiImage.from(prefs) != null ? 1 : 0) + (Speaker.ready(prefs) ? 1 : 0);
        ai.add(t(S.AI_SERVICES) + "  ·  " + (aiOn == 0 ? t(S.OFF) : aiOn + " / 3"), false, () -> showAiServices(ai, 0)).hint(t(S.H_AI_SERVICES));
        ai.add(t(S.AI_LIBRARY), false, () -> showAiLibrary(0)).hint(t(S.H_AI_LIBRARY));
        int chats = ChatHistory.count(getFilesDir());
        ai.add(t(S.CHAT_HISTORY) + (chats == 0 ? "" : "  ·  " + chats), false, () -> showChatHistory(ai)).hint(t(S.H_AI_CHAT_HISTORY));
        ai.add(t(S.USAGE) + "  ·  " + t(S.USAGE_MONTH) + " " + Usage.money(Usage.since(Usage.monthStart(), null)[4]), false, () -> showUsageMenu(ai));

        // saves, transfer and sharing
        data.add(t(S.WIFI_TRANSFER) + (wifi != null && wifi.running() ? "  ·  " + t(S.ON) : ""), wifi != null && wifi.running(), this::showWifiMenu);
        addToolRows(tools, data, ai, play);
        data.add(t(S.EXPORT_CONFIG), false, () -> showExportMenu(data, java.util.EnumSet.copyOf(Config.SHARE), 0));
        data.add(t(S.IMPORT_CONFIG), false, () -> showImportConfigMenu(data));
        data.add(t(S.DATA_HOME) + "  ·  " + dataHomeName(), false, () -> showDataHome(0)).hint(t(S.H_DATA_HOME));

        // system
        sys.add(t(S.LANGUAGE) + "  ·  " + I18n.name(), false, () -> showLanguageMenu(sys, false));
        sys.add(t(S.SET_HOME), false, () -> {
            try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } catch (Exception ignored) { }
        });
        sys.add(t(S.EXIT_TO_DESKTOP), false, this::onOpenDesktop);
        sys.add(t(S.ANDROID_SETTINGS), false, () -> {
            shelf.closeMenu();
            try { startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception ignored) { }
        });
        sys.add(t(S.PERMISSIONS) + (hasUsageAccess() ? "" : "  ·  !"), false, () -> showPermissionsMenu(sys));
        boolean tips = prefs.getBoolean("tips", true);
        sys.toggle(t(S.TIPS), tips, () -> {
            prefs.edit().putBoolean("tips", !tips).apply();
            onSettings();
        }).hint(t(S.H_TIPS));
        boolean briefOn = I18n.brief;
        sys.toggle(t(S.BRIEF_HINTS), briefOn, () -> {
            prefs.edit().putBoolean("briefHints", !briefOn).apply();
            I18n.brief = !briefOn;
            onSettings();
        }).hint(t(S.H_BRIEF_HINTS));
        // the "what's new" offer after an update, and that list again for whoever skipped it
        boolean newsOn = prefs.getBoolean("newsOn", true);
        sys.toggle(t(S.NEWS_SETTING), newsOn, () -> {
            prefs.edit().putBoolean("newsOn", !newsOn).apply();
            onSettings();
        }).hint(t(S.H_NEWS_SETTING));
        sys.add(t(S.NEWS_TITLE) + "  ·  " + versionName(), false, this::showNews);
        if (tips && anyTipSeen()) sys.add(t(S.TIPS_AGAIN), false, () -> {
            SharedPreferences.Editor e = prefs.edit();
            for (String k : prefs.getAll().keySet()) if (k.startsWith("tip.")) e.remove(k);
            e.remove("newsSeen");   // the "what's new" offer comes back too, next time the launcher opens
            e.apply();
            Toast.makeText(this, t(S.TIPS_RESET), Toast.LENGTH_SHORT).show();
            onSettings();
        });
        sys.add(t(S.GUIDE_AGAIN), false, () -> showGuide(G_LANG)).hint(t(S.H_GUIDE));
        // only once there is something to read
        int crashes = crashReports().size();
        if (crashes > 0) sys.add(t(S.CRASH_LOGS_TITLE) + "  ·  " + crashes, false, () -> showCrashMenu(sys)).hint(t(S.H_CRASH_LOGS));
        String newer = newerVersion();
        sys.add(t(S.ABOUT) + "  ·  Duo Launcher " + versionName() + (newer != null ? "  ·  " + I18n.f(S.UPDATE_AVAILABLE, newer) : ""),
                newer != null, this::showUpdateMenu);

        // the same place as before a refresh; a fresh page opens on its first category
        for (int i = 0; i < page.tabs.size(); i++) {
            ShelfView.Menu tb = page.tabs.get(i);
            tb.sel = old != null && i < old.tabs.size() ? Math.min(old.tabs.get(i).sel, Math.max(0, tb.labels.size() - 1)) : 0;
            tb.top = old != null && i < old.tabs.size() ? Math.min(old.tabs.get(i).top, tb.sel) : 0;
        }
        if (old != null) { page.tab = Math.min(old.tab, page.tabs.size() - 1); page.inRows = old.inRows; }
        if (top != null) top.showMessage(settingsStatus());
        shelf.showMenu(page);
    }

    /** What the upper screen shows with Settings open: version, free space, AI and Wi-Fi. */
    private String settingsStatus() {
        StringBuilder b = new StringBuilder("Duo Launcher " + versionName());
        java.util.Set<String> vols = new java.util.LinkedHashSet<>();
        if (lib != null) for (Library.Game g : lib.byKey.values()) if (g.pkg == null && g.path != null) vols.add(volumeOf(g.path));
        for (String v : vols) {
            try {
                android.os.StatFs fs = new android.os.StatFs(v);
                b.append("\n").append(I18n.f(S.STORAGE_FREE, v.startsWith("/storage/emulated") ? t(S.INTERNAL_STORAGE) : t(S.CARD_STORAGE),
                        gb(fs.getAvailableBytes()), gb(fs.getTotalBytes())));
            } catch (Exception ignored) {
            }
        }
        Ai aiNow = Ai.from(prefs);
        b.append("\n").append(t(S.AI_TRANSLATE)).append("  ·  ").append(aiNow == null ? t(S.OFF) : Ai.preset(aiNow.provider)[1] == null ? t(S.CUSTOM) : Ai.preset(aiNow.provider)[1]);
        b.append("\n").append(t(S.TTS_REPLY)).append("  ·  ").append(ttsName(Speaker.provider(prefs)));
        if (wifi != null && wifi.running() && WifiServer.address() != null) b.append("\n").append(t(S.WIFI_TRANSFER)).append("  ·  ").append(WifiServer.address());
        return b.toString();
    }

    /** Settings → Import a config: the configs found in DuoLauncher/exports and Download, newest first. */
    private void showImportConfigMenu(ShelfView.Menu parent) {
        List<File> dirs = new ArrayList<>();
        dirs.add(new File(Backups.folder(volumeRoots()).getParentFile(), "exports"));
        dirs.add(new File(android.os.Environment.getExternalStorageDirectory(), "Download"));
        for (File v : volumeRoots()) dirs.add(new File(v, "DuoLauncher/exports"));
        ShelfView.Menu m = new ShelfView.Menu(t(S.IMPORT_CONFIG), t(S.IMPORT_CONFIG_HINT));
        m.parent = parent;
        List<File> found = Config.find(dirs);
        if (found.isEmpty()) m.add(t(S.NONE_FOUND), false, null);
        for (File z : found) m.add(z.getName(), false, () -> {
            java.util.Set<Config.Part> has = Config.partsIn(z);
            showImportPartsMenu(m, z, has, java.util.EnumSet.copyOf(has.isEmpty() ? Config.SHARE : has), 0);
        });
        shelf.showMenu(m);
    }

    // ---- what goes into an export, and what is taken from an import ----

    private static final Config.Part[] PARTS = Config.Part.values();
    private static final S[] PART_NAMES = {S.PART_SETTINGS, S.PART_PLAY, S.PART_NOTES, S.PART_KEYS, S.PART_AI, S.PART_CARD};

    /** The DuoLauncher folders on the storages (where the game data and exports live). */
    private List<File> launcherDirs() {
        List<File> out = new ArrayList<>();
        for (File v : volumeRoots()) {
            File d = new File(v, "DuoLauncher");
            if (d.isDirectory()) out.add(d);
        }
        return out;
    }

    /** One row per part, ticked or not; a tick toggles it and the menu is shown again at the same row. */
    private void addPartRows(ShelfView.Menu m, java.util.Set<Config.Part> have, java.util.Set<Config.Part> sel, String cardSize,
                             java.util.function.IntConsumer reshow) {
        for (Config.Part pt : PARTS) {
            if (have != null && !have.contains(pt)) continue;
            String label = t(PART_NAMES[pt.ordinal()]) + (pt == Config.Part.CARD && cardSize != null ? "  ·  " + cardSize : "");
            int row = m.labels.size();
            // drawn like the cheat picker, so an unticked row still reads as something to tick
            m.add((sel.contains(pt) ? "☑  " : "☐  ") + label, false, () -> {
                if (!sel.remove(pt)) sel.add(pt);
                reshow.accept(row);
            });
        }
    }

    private String cardSize;

    /** Settings → Export my config: pick what goes in ("share with others", "full backup" or any mix), then export. */
    private void showExportMenu(ShelfView.Menu parent, java.util.Set<Config.Part> sel, int row) {
        if (shelf == null) return;
        if (cardSize == null) {   // the size of the game data, worked out once in the background
            cardSize = "…";
            new Thread(() -> {
                long n = 0;
                for (File d : Config.gameData(launcherDirs())) n += Config.size(d);
                String v = n >= 1L << 30 ? String.format(Locale.ROOT, "%.1f GB", n / (double) (1L << 30)) : (n >> 20) + " MB";
                main.post(() -> {
                    cardSize = v;
                    if (shelfState.menu != null && t(S.EXPORT_WHAT).equals(shelfState.menu.title)) showExportMenu(parent, sel, shelfState.menu.sel);
                });
            }, "game-data-size").start();
        }
        ShelfView.Menu m = new ShelfView.Menu(t(S.EXPORT_WHAT), sel.contains(Config.Part.KEYS) ? t(S.KEYS_WARNING) : t(S.EXPORT_WHAT_HINT));
        m.parent = parent;
        m.add(t(S.PRESET_SHARE), sel.equals(Config.SHARE), () -> { sel.clear(); sel.addAll(Config.SHARE); showExportMenu(parent, sel, 0); });
        m.add(t(S.PRESET_FULL), sel.equals(Config.FULL), () -> { sel.clear(); sel.addAll(Config.FULL); showExportMenu(parent, sel, 1); });
        addPartRows(m, null, sel, cardSize, r -> showExportMenu(parent, sel, r));
        m.add(t(S.SELECT_ALL), false, () -> { sel.addAll(Config.FULL); showExportMenu(parent, sel, 2 + PARTS.length); });
        m.add(t(S.SELECT_NONE), false, () -> { sel.clear(); showExportMenu(parent, sel, 3 + PARTS.length); });
        m.add("↓  " + t(S.START_EXPORT), false, () -> {
            if (sel.isEmpty()) { Toast.makeText(this, t(S.NOTHING_PICKED), Toast.LENGTH_SHORT).show(); return; }
            java.util.Set<Config.Part> parts = java.util.EnumSet.copyOf(sel);
            List<File> dirs = launcherDirs();
            File files = getFilesDir();
            shelf.closeMenu();
            runInBackground(() -> {
                File out = Config.export(prefs, Theme.dir, files, dirs, parts, new File(Backups.folder(volumeRoots()).getParentFile(), "exports"));
                return () -> Toast.makeText(this, I18n.f(S.EXPORTED, out.getAbsolutePath()), Toast.LENGTH_LONG).show();
            });
        });
        m.sel = Math.min(row, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    /** Import: the parts this config holds, all ticked to begin with; untick what should stay as it is. */
    private void showImportPartsMenu(ShelfView.Menu parent, File z, java.util.Set<Config.Part> has, java.util.Set<Config.Part> sel, int row) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.IMPORT_WHAT), z.getName() + "  ·  " + t(S.IMPORT_WHAT_HINT));
        m.parent = parent;
        addPartRows(m, has, sel, null, r -> showImportPartsMenu(parent, z, has, sel, r));
        m.add("↑  " + t(S.START_IMPORT), false, () -> {
            if (sel.isEmpty()) { Toast.makeText(this, t(S.NOTHING_PICKED), Toast.LENGTH_SHORT).show(); return; }
            java.util.Set<Config.Part> parts = java.util.EnumSet.copyOf(sel);
            File cardRoot = Backups.folder(volumeRoots()).getParentFile();
            File files = getFilesDir();
            shelf.closeMenu();
            runInBackground(() -> {
                stopSpeaking();
                int n = Config.apply(z, prefs, Theme.dir, files, cardRoot, parts);
                // a restore without the settings must not be offered again after the restart
                if (!prefs.contains("lang")) prefs.edit().putString("lang", I18n.code()).commit();
                Usage.reload(this);
                // the scan is done again, so pictures, names and dates just taken over are used
                if (parts.contains(Config.Part.CARD) || parts.contains(Config.Part.PLAY)) new File(files, "library.cache").delete();
                return () -> {
                    Toast.makeText(this, I18n.f(S.CONFIG_IMPORTED, n), Toast.LENGTH_LONG).show();
                    settingsPage = null;
                    recreate();   // the look, home and language all come from the settings just taken over
                };
            });
        });
        m.add(t(S.CANCEL), false, () -> shelf.showMenu(parent));
        m.sel = Math.min(row, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    // ---- new versions: the latest GitHub release, looked up at most once a day; downloads stay on GitHub ----

    private static final String RELEASES_API = "https://api.github.com/repos/GenKnot/DuoLauncher/releases/latest";
    static final String RELEASES_PAGE = "https://github.com/GenKnot/DuoLauncher/releases/latest";

    /** "1.2.0" when the last check found a release newer than this build, else null. */
    private String newerVersion() {
        String tag = prefs.getString("update.tag", "");
        return !tag.isEmpty() && compareVersions(tag, versionName()) > 0 ? tag : null;
    }

    static int compareVersions(String a, String b) {
        String[] x = a.replaceAll("[^0-9.]", "").split("\\."), y = b.replaceAll("[^0-9.]", "").split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0, q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    /** Looks up the latest release in the background (forced, or when the last look is a day old). */
    private void checkForUpdate(boolean force, Runnable then) {
        if (!force && System.currentTimeMillis() - prefs.getLong("update.checked", 0) < 24L * 3600 * 1000) return;
        new Thread(() -> {
            // GitHub first, then mirrors that also reach it from mainland China
            Updater.Release r = Updater.latest();
            main.post(() -> {
                if (r != null) {
                    SharedPreferences.Editor e = prefs.edit().putString("update.tag", r.version).putLong("update.checked", System.currentTimeMillis())
                            .putString("update.url", r.apkUrl);
                    if (r.sha256 != null) e.putString("update.sha", r.sha256); else e.remove("update.sha");
                    e.apply();
                }
                if (then != null) then.run();
            });
        }, "update-check").start();
    }

    private void showUpdateMenu() {
        String newer = newerVersion();
        ShelfView.Menu m = new ShelfView.Menu("Duo Launcher " + versionName(), newer != null ? I18n.f(S.UPDATE_AVAILABLE, newer) : null);
        m.parent = shelfState.menu;
        if (newer != null) {
            int row = m.labels.size();
            m.add("⇣ " + I18n.f(S.DOWNLOAD_VERSION, newer), false, () -> downloadUpdate(m, row, newer));
        }
        m.add(t(S.CHECK_UPDATES), false, () -> checkForUpdate(true, () -> {
            String n = newerVersion();
            Toast.makeText(this, n != null ? I18n.f(S.UPDATE_AVAILABLE, n) : t(S.UP_TO_DATE), Toast.LENGTH_LONG).show();
            if (shelf != null) { shelf.closeMenu(); onSettings(); }
        }));
        m.add(t(S.UPD_WEB) + " · github.com/GenKnot/DuoLauncher", false, this::openReleasePage);
        shelf.showMenu(m);
    }

    /** The downloaded update waiting for the player to allow installs from this app (Android asks once). */
    private File updateWaiting;
    private android.content.BroadcastReceiver updateDone;

    /**
     * Downloads the new version (GitHub, else a mirror reachable from mainland China), shows how far it is on the
     * menu row, and opens Android's install window when it is complete and checked.
     */
    private void downloadUpdate(ShelfView.Menu m, int row, String version) {
        if (Updater.busy) { Toast.makeText(this, t(S.UPD_BUSY), Toast.LENGTH_SHORT).show(); return; }
        Updater.Release r = new Updater.Release();
        r.version = version;
        r.apkUrl = prefs.getString("update.url", "https://github.com/GenKnot/DuoLauncher/releases/download/v" + version + "/DuoLauncher.apk");
        r.sha256 = prefs.getString("update.sha", null);
        Updater.busy = true;
        Updater.cancel = false;
        String label = m.labels.get(row);
        java.util.function.Consumer<String> show = text -> {
            if (row < m.labels.size()) m.labels.set(row, text);
            if (shelf != null) shelf.invalidate();
        };
        show.accept(I18n.f(S.UPD_DOWNLOADING, 0, "github.com"));
        new Thread(() -> {
            File f = null;
            String err = null;
            try {
                f = Updater.download(this, r, (done, total, via) -> {
                    int pct = total > 0 ? (int) Math.min(99, done * 100 / total) : 0;
                    main.post(() -> show.accept(I18n.f(S.UPD_DOWNLOADING, pct, via)));
                });
            } catch (java.io.IOException e) {
                err = e.getMessage();
            }
            File got = f;
            String why = err;
            main.post(() -> {
                Updater.busy = false;
                show.accept(label);
                if (got == null) {
                    Toast.makeText(this, t("checksum".equals(why) ? S.UPD_BAD_FILE : S.UPD_NET_FAILED), Toast.LENGTH_LONG).show();
                    return;
                }
                installUpdate(got);
            });
        }, "update-download").start();
    }

    private void installUpdate(File f) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            // Android asks once whether this app may install apps; back here, the install goes on by itself
            updateWaiting = f;
            Toast.makeText(this, t(S.UPD_ALLOW), Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (RuntimeException e) {
                openReleasePage();
            }
            return;
        }
        updateWaiting = null;
        if (updateDone == null) {
            updateDone = new android.content.BroadcastReceiver() {
                @Override public void onReceive(android.content.Context c, Intent i) {
                    int st = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, android.content.pm.PackageInstaller.STATUS_FAILURE);
                    if (st == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
                        Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                        if (confirm != null) {
                            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            try { startActivity(confirm); } catch (RuntimeException e) { openReleasePage(); }
                        }
                    } else if (st != android.content.pm.PackageInstaller.STATUS_SUCCESS && st != android.content.pm.PackageInstaller.STATUS_FAILURE_ABORTED) {
                        String msg = i.getStringExtra(android.content.pm.PackageInstaller.EXTRA_STATUS_MESSAGE);
                        Toast.makeText(MainActivity.this, I18n.f(S.UPD_INSTALL_FAILED, msg == null ? String.valueOf(st) : msg), Toast.LENGTH_LONG).show();
                    }
                }
            };
            registerReceiver(updateDone, new android.content.IntentFilter(Updater.ACTION_DONE),
                    android.os.Build.VERSION.SDK_INT >= 33 ? RECEIVER_NOT_EXPORTED : 0);
        }
        try {
            Toast.makeText(this, t(S.UPD_INSTALLING), Toast.LENGTH_LONG).show();
            Updater.install(this, f);
        } catch (Exception e) {
            Toast.makeText(this, I18n.f(S.UPD_INSTALL_FAILED, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private void openReleasePage() {
        shelf.closeMenu();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, RELEASES_PAGE, Toast.LENGTH_LONG).show();
        }
    }

    // ---- the system's own home screen, for when this launcher is the default one ----

    @Override public boolean isDefaultHome() {
        android.content.pm.ResolveInfo ri = getPackageManager().resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        return ri != null && ri.activityInfo != null && getPackageName().equals(ri.activityInfo.packageName);
    }

    /**
     * Asks before leaving for the Android home screen. While this is the default home app the system
     * sends any home request straight back here, so the way out is the system's default-home page.
     */
    @Override public void onOpenDesktop() {
        if (shelf == null) return;
        boolean ours = isDefaultHome();
        ShelfView.Menu m = new ShelfView.Menu(t(S.DESKTOP_ASK), null);
        m.add((ours ? t(S.GO) + "  ·  " + t(S.DESKTOP_HOW) : t(S.GO)), false, () -> {
            shelf.closeMenu();
            if (ours) {
                try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } catch (Exception ignored) { }
            } else {
                moveTaskToBack(true);
            }
        });
        m.add(t(S.CANCEL), false, () -> shelf.closeMenu());
        shelf.showMenu(m);
    }

    // ---- editing the built-in home tiles: prefs "tool.<id>.name" / "tool.<id>.color", hidden as "tool:<id>" ----

    private void loadToolLooks() {
        ShelfView.TOOL_NAMES.clear();
        ShelfView.TOOL_COLORS.clear();
        for (String id : new String[]{"continue", "recent", "favorites", "add", "search", "stats", "storage", "random", "settings", "desktop"}) {
            String n = prefs.getString("tool." + id + ".name", null);
            if (n != null) ShelfView.TOOL_NAMES.put(id, n);
            if (prefs.contains("tool." + id + ".color")) ShelfView.TOOL_COLORS.put(id, prefs.getInt("tool." + id + ".color", 0));
        }
    }

    @Override public void onEditTool(String id, String label, int color) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(label, null);
        if (id.equals("random")) {
            m.add(t(S.AI_PICK), false, this::aiPick);
            m.add(t(S.AI_CHAT), false, this::startChat);
        }
        // the tile's icon: the user's own picture or one drawn by the image service, instead of the bundled one
        Library.Platform tp = new Library.Platform();
        tp.name = "tool-" + id;
        tp.system = "CUSTOM";
        tp.label = label;
        Runnable iconChanged = () -> { Theme.forgetPlatform(tp.name); if (shelf != null) { shelf.closeMenu(); shelf.refresh(); } };
        m.add(t(S.ICON) + "  ·  " + t(S.AI_MAKE), false, () -> { shelf.closeMenu(); aiPicture(tp, Theme.CONSOLE, iconChanged); });
        m.add(t(S.ICON) + "  ·  " + t(S.PICK_IMAGE), false, () -> pickImage(tp, Theme.CONSOLE));
        m.add(t(S.ICON) + "  ·  " + t(S.BUILTIN_ICONS), false, () -> showBuiltinIcons(m, tp, iconChanged));
        if (Theme.isCustom(tp.name, Theme.CONSOLE)) m.add(t(S.ICON) + "  ·  " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(tp.name, Theme.CONSOLE);
            iconChanged.run();
        });
        // and its backdrop on the upper screen
        m.add(t(S.BACKGROUND_LIGHT) + "  ·  " + t(S.AI_MAKE), false, () -> { shelf.closeMenu(); aiPicture(tp, Theme.BACKGROUND, iconChanged); });
        m.add(t(S.BACKGROUND_LIGHT) + "  ·  " + t(S.PICK_IMAGE), false, () -> pickImage(tp, Theme.BACKGROUND));
        if (Theme.isCustom(tp.name, Theme.BACKGROUND)) m.add(t(S.BACKGROUND_LIGHT) + "  ·  " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(tp.name, Theme.BACKGROUND);
            iconChanged.run();
        });
        m.add(t(S.BACKGROUND_DARK) + "  ·  " + t(S.AI_FROM_LIGHT), false, () -> {
            shelf.closeMenu();
            aiDarkCut(tp.name, Theme.lightBackdrop("tool:" + id, id), iconChanged);
        });
        if (Theme.isCustom(tp.name, Theme.BACKGROUND_DARK)) m.add(t(S.BACKGROUND_DARK) + "  ·  " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(tp.name, Theme.BACKGROUND_DARK);
            iconChanged.run();
        });
        m.add(t(S.RENAME), false, () -> askText(t(S.RENAME), label, name -> {
            prefs.edit().putString("tool." + id + ".name", name).apply();
            loadToolLooks();
            shelf.closeMenu();
            shelf.refresh();
        }));
        if (prefs.contains("tool." + id + ".name")) m.add(t(S.RENAME) + "  ·  " + t(S.RESET_DEFAULT), false, () -> {
            prefs.edit().remove("tool." + id + ".name").apply();
            loadToolLooks();
            shelf.closeMenu();
            shelf.refresh();
        });
        m.add(t(S.COLOR), false, color, null, () -> {
            ShelfView.Menu cm = new ShelfView.Menu(t(S.COLOR), label);
            cm.parent = shelfState.menu;
            cm.add(t(S.RESET_DEFAULT), !prefs.contains("tool." + id + ".color"), () -> {
                prefs.edit().remove("tool." + id + ".color").apply();
                loadToolLooks();
                shelf.closeMenu();
                shelf.refresh();
            });
            for (int c : Theme.SWATCHES) cm.add(colorName(c), false, c, null, () -> {
                prefs.edit().putInt("tool." + id + ".color", c).apply();
                loadToolLooks();
                shelf.closeMenu();
                shelf.refresh();
            });
            shelf.showMenu(cm);
        });
        m.add(t(S.HIDE_TILE) + (id.equals("settings") ? "  ·  " + t(S.START_SETTINGS_HINT) : ""), false, () -> {
            shelf.closeMenu();
            shelfState.hidden.add("tool:" + id);
            prefs.edit().putStringSet("hidden", new HashSet<>(shelfState.hidden)).apply();
            shelf.refresh();
        });
        shelf.showMenu(m);
    }

    @Override public void onRenamePlatform(Library.Platform p) {
        askText(t(S.RENAME), p.title(), name -> {
            prefs.edit().putString("pname:" + p.name, name).apply();
            p.label = name;
            if (shelf != null) { shelf.closeMenu(); shelf.refresh(); }
        });
    }

    private static final S[] TEXT_SIZE_NAMES = {S.ZOOM_S, S.ZOOM_M, S.ZOOM_L, S.SIZE_XL};

    /** "Cover margin · Fill" and so on: A on the row steps through fill, small, medium and large. */
    private String videoVolumeLabel() {
        S[] names = {S.OFF, S.VOL_LOW, S.VOL_NORMAL};
        return t(S.VIDEO_VOLUME) + "  ·  " + t(names[Math.max(0, Math.min(2, prefs.getInt("videoVolume", 2)))]);
    }

    /** Off, low (the level used up to 1.7.1) or normal, like ES-DE. */
    private void applyVideoVolume() {
        float[] v = {0f, 0.35f, 1f};
        VideoPane.volume = v[Math.max(0, Math.min(2, prefs.getInt("videoVolume", 2)))];
    }

    private static final S[] BAT_STYLES = {S.BAT_CLASSIC, S.BAT_CELLS, S.BAT_RING, S.BAT_NUMBER, S.OFF};
    private static final S[] BAT_COLOR_NAMES = {S.BAT_AUTO, S.BAT_GREEN, S.BAT_BLUE, S.BAT_ORANGE, S.BAT_PINK, S.BAT_PLAIN};

    private String batteryLabel() {
        return t(S.BATTERY) + "  ·  " + t(BAT_STYLES[Math.max(0, Math.min(BAT_STYLES.length - 1, TopView.batStyle))]);
    }

    /**
     * Settings › Look › Battery. What is chosen now is on top: the percentage and Wi-Fi switches, then a row each for
     * the style and the colour showing their current value, which open their own lists. The clock above shows each change.
     */
    private void showBatteryMenu(ShelfView.Menu parent, int row, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.BATTERY), null);
        m.parent = parent;
        if (row >= 0 && row < parent.labels.size()) parent.labels.set(row, batteryLabel());
        int style = TopView.batStyle;
        boolean icon = style == TopView.BAT_CLASSIC || style == TopView.BAT_CELLS || style == TopView.BAT_RING;
        if (icon) {
            int at = m.labels.size();
            m.toggle(t(S.BAT_PERCENT), TopView.batPercent, () -> {
                TopView.batPercent = !TopView.batPercent;
                prefs.edit().putBoolean("batPercent", TopView.batPercent).apply();
                top.refreshStatus();
                showBatteryMenu(parent, row, at);
            });
            if (TopView.batPercent) {
                int at2 = m.labels.size();
                m.add(t(S.BAT_PCT_SIDE) + "  ·  " + t(TopView.batPctRight ? S.BAT_PCT_RIGHT : S.BAT_PCT_LEFT), false, () -> {
                    TopView.batPctRight = !TopView.batPctRight;
                    prefs.edit().putBoolean("batPctRight", TopView.batPctRight).apply();
                    top.refreshStatus();
                    showBatteryMenu(parent, row, at2);
                });
            }
        }
        int atW = m.labels.size();
        m.toggle(t(S.WIFI_SHOW), TopView.wifiShow, () -> {
            TopView.wifiShow = !TopView.wifiShow;
            prefs.edit().putBoolean("wifiShow", TopView.wifiShow).apply();
            top.refreshStatus();
            showBatteryMenu(parent, row, atW);
        }).hint(t(S.H_WIFI_SHOW));
        if (TopView.wifiShow) {
            int atWs = m.labels.size();
            m.add(t(S.WIFI_SIDE) + "  ·  " + t(TopView.wifiRight ? S.WIFI_RIGHT : S.WIFI_LEFT), false, () -> {
                TopView.wifiRight = !TopView.wifiRight;
                prefs.edit().putBoolean("wifiRight", TopView.wifiRight).apply();
                top.refreshStatus();
                showBatteryMenu(parent, row, atWs);
            });
        }
        int atS = m.labels.size();
        m.add(t(S.BAT_STYLE) + "  ·  " + t(BAT_STYLES[Math.max(0, Math.min(BAT_STYLES.length - 1, style))]) + "  ›", false, () -> {
            ShelfView.Menu sm = new ShelfView.Menu(t(S.BAT_STYLE), null);
            sm.parent = m;
            for (int i = 0; i < BAT_STYLES.length; i++) {
                int v = i;
                sm.add(t(BAT_STYLES[i]), TopView.batStyle == i, () -> {
                    TopView.batStyle = v;
                    prefs.edit().putInt("batStyle", v).apply();
                    top.refreshStatus();
                    showBatteryMenu(parent, row, atS);
                });
            }
            sm.sel = Math.max(0, TopView.batStyle);
            shelf.showMenu(sm);
        });
        if (style != TopView.BAT_OFF) {
            int atC = m.labels.size(), cNow = Math.max(0, Math.min(BAT_COLOR_NAMES.length - 1, TopView.batColor));
            int swNow = TopView.BAT_COLORS[cNow];
            m.add(t(S.BAT_COLOR) + "  ·  " + t(BAT_COLOR_NAMES[cNow]) + "  ›", false, swNow == 0 || swNow == 1 ? null : swNow, null, () -> {
                ShelfView.Menu cm = new ShelfView.Menu(t(S.BAT_COLOR), null);
                cm.parent = m;
                for (int i = 0; i < BAT_COLOR_NAMES.length; i++) {
                    int v = i, sw = TopView.BAT_COLORS[i];
                    cm.add(t(BAT_COLOR_NAMES[i]), TopView.batColor == i, sw == 0 || sw == 1 ? null : sw, null, () -> {
                        TopView.batColor = v;
                        prefs.edit().putInt("batColor", v).apply();
                        top.refreshStatus();
                        showBatteryMenu(parent, row, atC);
                    });
                }
                cm.sel = cNow;
                shelf.showMenu(cm);
            });
        }
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
        shelf.invalidate();
    }

    /**
     * The key bar is kept on or off per look: Duo Launcher 3 starts without it (its icons say what they are and the
     * keys are the usual ones), the other looks with it.
     */
    private String footerKey() { return WiiLook.liquid ? "footerOffGlass" : "footerOff"; }
    private void loadFooter() { shelfState.footerOff = prefs.getBoolean(footerKey(), WiiLook.liquid); }

    private String footerLabel() {
        S v = shelfState.footerOff ? S.OFF : shelfState.footerHide != 0 || ChipsView.keyHintsOff ? S.FOOTER_SOME : S.ON;
        return t(S.FOOTER_BAR) + "  ·  " + t(v);
    }

    /** Settings › Look and sound › Key bar: the whole bar on or off, then each hint of the home and folder bar. */
    private void showFooterMenu(ShelfView.Menu parent, int row, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.FOOTER_BAR), null);
        m.parent = parent;
        if (row >= 0 && row < parent.labels.size()) parent.labels.set(row, footerLabel());
        m.toggle(t(S.FOOTER_SHOW), !shelfState.footerOff, () -> {
            shelfState.footerOff = !shelfState.footerOff;
            prefs.edit().putBoolean(footerKey(), shelfState.footerOff).apply();
            showFooterMenu(parent, row, 0);
        }).hint(t(S.H_FOOTER_SHOW));
        int[] bits = {ShelfView.FOOT_A, ShelfView.FOOT_B, ShelfView.FOOT_Y, ShelfView.FOOT_SEL, ShelfView.FOOT_X,
                ShelfView.FOOT_R, ShelfView.FOOT_L, ShelfView.FOOT_MOVE};
        String[] names = {"A  ·  " + t(S.OPEN) + " / " + t(S.PLAY), "B  ·  " + t(S.BACK), "Y  ·  " + t(S.GAME_MENU),
                "SEL  ·  " + t(S.HOME_BY_GENRE) + " / " + t(S.SORT), "X  ·  " + t(S.SIZE), "R  ·  " + t(S.R_ASK_AI),
                "L  ·  " + t(S.L_VOICE_SEARCH), "A  ·  " + t(S.HOLD_TO_MOVE)};
        for (int i = 0; i < bits.length; i++) {
            int bit = bits[i], i1 = i + 1;
            boolean on = (shelfState.footerHide & bit) == 0;
            // with the whole bar off the single hints have nothing to show; they say so instead of switching
            m.toggle(names[i], on && !shelfState.footerOff, shelfState.footerOff
                    ? () -> Toast.makeText(this, t(S.H_FOOTER_SHOW), Toast.LENGTH_LONG).show()
                    : () -> {
                        shelfState.footerHide ^= bit;
                        prefs.edit().putInt("footerHide", shelfState.footerHide).apply();
                        showFooterMenu(parent, row, i1);
                    }).hint(t(S.H_FOOTER_ITEM));
        }
        // the same kind of hints on the upper screen, which stay there even with the bar below off
        int topRow = bits.length + 1;
        m.toggle(t(S.TOP_KEY_HINTS), !ChipsView.keyHintsOff, () -> {
            ChipsView.keyHintsOff = !ChipsView.keyHintsOff;
            prefs.edit().putBoolean("topKeyHintsOff", ChipsView.keyHintsOff).apply();
            top.refreshKeyHints();
            showFooterMenu(parent, row, topRow);
        }).hint(t(S.H_TOP_KEY_HINTS));
        m.sel = sel;
        shelf.showMenu(m);
        shelf.invalidate();
    }

    private String gameLayoutLabel() {
        S[] names = {S.GAME_LAYOUT_SIDE, S.GAME_LAYOUT_POSTER, S.GAME_LAYOUT_CENTER};
        return t(S.GAME_LAYOUT) + "  ·  " + t(names[Math.max(0, Math.min(2, TopView.gameLayout))]);
    }

    private String iconStyleLabel() {
        return t(S.ICON_STYLE) + "  ·  " + t(prefs.getBoolean("classicIcons", false) ? S.ICON_STYLE_CLASSIC : S.ICON_STYLE_NEW);
    }

    private String tileFitLabel() {
        S[] names = {S.FIT_CROP, S.FIT_STRETCH, S.FIT_WHOLE, S.FIT_AUTO};
        return t(S.TILE_FIT) + "  ·  " + t(names[Math.max(0, Math.min(3, prefs.getInt("tileFit", 3)))]);
    }

    private String romIconLabel() {
        return t(S.ROM_ICON_TILE) + "  ·  " + t(prefs.getBoolean("romIconTile", true) ? S.ROM_ICON_GAME : S.DISPLAY_COVER);
    }

    private String tilePadLabel() {
        S[] names = {S.TILE_FILL, S.ZOOM_S, S.ZOOM_M, S.ZOOM_L};
        return t(S.TILE_PAD) + "  ·  " + t(names[Math.max(0, Math.min(3, shelfState.tilePad))]);
    }

    private void applyTextScale() {
        int i = Math.max(0, Math.min(Palette.TEXT_SCALES.length - 1, prefs.getInt("textScale", 1)));
        Palette.textScale = Palette.TEXT_SCALES[i];
    }

    /** Text size for both screens; the change shows at once so the sizes can be compared. */
    /** Settings → Game grid, as its row says it: "5 per row · rows: auto · names". */
    private String gridLabel() {
        String rows = ShelfView.gridRows == 0 ? t(S.ROWS_AUTO) : I18n.f(S.ROWS_N, ShelfView.gridRows);
        String s = t(S.GRID) + "  ·  " + ShelfView.zoomName(shelfState.zoom);
        if (ShelfView.ZOOM[shelfState.zoom] != 0) s += " · " + rows;
        return ShelfView.gameNames ? s + " · " + t(S.GRID_NAMES_SHORT) : s;
    }

    /** Per row (3-8 or the list), rows per screen, names under the pictures; X in a console still changes the size. */
    private void showGridMenu(int settingsRow) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.GRID), null);
        m.parent = shelfState.menu;
        m.add(t(S.GRID_COLS) + "  ·  " + ShelfView.zoomName(shelfState.zoom), false, () -> {
            ShelfView.Menu cm = new ShelfView.Menu(t(S.GRID_COLS), null);
            cm.parent = shelfState.menu;
            // 1 to 12 a row, then the list; the sizes X steps through are kept as its steps, the others ride on the
            // nearest step so X carries on from there
            boolean list = ShelfView.ZOOM[shelfState.zoom] == 0;
            int nowCols = list ? 0 : ShelfView.gameCols > 0 ? ShelfView.gameCols : ShelfView.ZOOM[shelfState.zoom];
            for (int n = 1; n <= 13; n++) {
                int cols = n <= 12 ? n : 0;
                boolean on = cols == nowCols;
                cm.add(cols == 0 ? t(S.LIST_VIEW) : I18n.f(S.PER_ROW, cols), on, () -> {
                    int z = -1;
                    for (int i = 0; i < ShelfView.ZOOM.length; i++) if (ShelfView.ZOOM[i] == cols) z = i;
                    if (z < 0) z = cols < ShelfView.ZOOM[0] ? 0 : ShelfView.ZOOM.length - 2;
                    shelfState.zoom = z;
                    ShelfView.gameCols = cols == 0 || ShelfView.ZOOM[z] == cols ? 0 : cols;
                    prefs.edit().putInt("gridZoom", z).putInt("gridCols", ShelfView.gameCols).apply();
                    shelf.relayout();
                    reopenSettingsAt(settingsRow);
                    showGridMenu(settingsRow);
                }).hint(t(S.H_GRID));
                if (on) cm.sel = n - 1;
            }
            shelf.showMenu(cm);
        }).hint(t(S.H_GRID));
        m.add(t(S.GRID_ROWS) + "  ·  " + (ShelfView.gridRows == 0 ? t(S.ROWS_AUTO) : I18n.f(S.ROWS_N, ShelfView.gridRows)), false, () -> {
            ShelfView.Menu rm = new ShelfView.Menu(t(S.GRID_ROWS), null);
            rm.parent = shelfState.menu;
            int[] opts = {0, 3, 4, 5, 6, 7};
            for (int i = 0; i < opts.length; i++) {
                int v = opts[i];
                rm.add(v == 0 ? t(S.ROWS_AUTO) : I18n.f(S.ROWS_N, v), v == ShelfView.gridRows, () -> {
                    ShelfView.gridRows = v;
                    prefs.edit().putInt("gridRows", v).apply();
                    shelf.relayout();
                    reopenSettingsAt(settingsRow);
                    showGridMenu(settingsRow);
                }).hint(t(S.H_GRID_ROWS));
                if (v == ShelfView.gridRows) rm.sel = i;
            }
            shelf.showMenu(rm);
        }).hint(t(S.H_GRID_ROWS));
        m.toggle(t(S.GRID_NAMES), ShelfView.gameNames, () -> {
            ShelfView.gameNames = !ShelfView.gameNames;
            prefs.edit().putBoolean("gameNames", ShelfView.gameNames).apply();
            shelf.relayout();
            reopenSettingsAt(settingsRow);
            showGridMenu(settingsRow);
            shelfState.menu.sel = 2;
        }).hint(t(S.H_GRID_NAMES));
        // the home page's own tiles per row (the PSP style's row of categories has none)
        if (!ShelfView.cross) m.add(t(S.HOME_COLS) + "  ·  " + (ShelfView.homeCols == 0 ? t(S.COLS_AUTO) : I18n.f(S.PER_ROW, ShelfView.homeCols)), false, () -> {
            ShelfView.Menu hm = new ShelfView.Menu(t(S.HOME_COLS), null);
            hm.parent = shelfState.menu;
            for (int n = 0; n <= 12; n++) {
                int v = n;
                hm.add(v == 0 ? t(S.COLS_AUTO) : I18n.f(S.PER_ROW, v), v == ShelfView.homeCols, () -> {
                    ShelfView.homeCols = v;
                    prefs.edit().putInt("homeCols", v).apply();
                    shelf.relayout();
                    reopenSettingsAt(settingsRow);
                    showGridMenu(settingsRow);
                    shelfState.menu.sel = 3;
                }).hint(t(S.H_HOME_COLS));
                if (v == ShelfView.homeCols) hm.sel = n;
            }
            shelf.showMenu(hm);
        }).hint(t(S.H_HOME_COLS));
        shelf.showMenu(m);
    }

    private void showTextSizeMenu(int settingsRow) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.FONT_SIZE), null);
        int cur = prefs.getInt("textScale", 1);
        for (int i = 0; i < TEXT_SIZE_NAMES.length; i++) {
            int idx = i;
            m.add(t(TEXT_SIZE_NAMES[i]), i == cur, () -> {
                prefs.edit().putInt("textScale", idx).apply();
                applyTextScale();
                if (top != null) top.requestLayout();
                reopenSettingsAt(settingsRow);
                showTextSizeMenu(settingsRow);
            });
        }
        m.parent = shelfState.menu;
        shelf.showMenu(m);
    }

    // ---- AI translation: service, key, model; the key can also be pasted on the Wi-Fi page ----

    /** The AI category of the settings page last built, so its door menus can be shown on top of it. */
    private ShelfView.Menu aiTab;

    /** Settings → AI → AI services and keys: translation, pictures and voice, each saying whether it is set up. */
    private void showAiServices(ShelfView.Menu parent, int sel) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_SERVICES), null);
        m.parent = parent;
        // from Settings it comes back over the rebuilt page, so it takes the new AI category as its parent
        m.reopen = () -> showAiServices(parent != null && parent.page != null ? aiTab : parent, m.sel);
        Ai aiNow = Ai.from(prefs);
        m.add(t(S.AI_TRANSLATE) + "  ·  " + (aiNow == null ? t(S.OFF) : Ai.preset(aiNow.provider)[1] == null ? t(S.CUSTOM) : Ai.preset(aiNow.provider)[1]),
                aiNow != null, () -> showAiMenu(m, 0)).hint(t(S.AI_HINT));
        AiImage imgNow = AiImage.from(prefs);
        m.add(t(S.AI_IMAGES) + "  ·  " + (imgNow == null ? t(S.OFF) : imgNow.model.isEmpty() ? AiImage.DEFAULT_MODEL : imgNow.model),
                imgNow != null, () -> { imageMenuBack = null; showImageAiMenu(m, 0); }).hint(t(S.AI_IMAGES_HINT));
        m.add(t(S.TTS_REPLY) + "  ·  " + ttsName(Speaker.provider(prefs)), Speaker.ready(prefs), () -> showVoiceMenu(m, 0)).hint(t(S.TTS_HINT));
        m.add(t(S.AI_ON_PHONE), false, this::showWifiMenu);
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** Settings → AI → Let AI tidy the library: the jobs that go through the whole library. */
    private void showAiLibrary(int sel) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_LIBRARY), null);
        m.parent = aiTab;
        m.add(t(S.AI_GAME_TEXT), false, this::showGameTextMenu);
        m.add(t(S.AI_GENRES), false, this::showGenresMenu);
        m.add(t(S.AI_SERIES), false, this::showSeriesMenu);
        m.add(t(S.AI_GENRE_ICONS), false, this::confirmGenreIcons);
        if (imageJob != null) m.add(t(S.AI_PICTURES_STOP), false, () -> { imageJob.set(true); shelf.closeMenu(); });
        else m.add(t(S.AI_PICTURES), false, this::showAiPicturesMenu);
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** B from a settings submenu: Settings with fresh labels, and the door menu it was opened from, if any. */
    private void backToSettings(ShelfView.Menu parent) {
        shelf.closeMenu();
        if (parent == null || parent.reopen == null) { onSettings(); return; }
        // a door menu: Settings underneath again when it was opened from there, then the door itself
        if (parent.parent != null && (parent.parent.page != null || parent.parent.isPage())) onSettings();
        parent.reopen.run();
    }

    private void showAiMenu(ShelfView.Menu parent, int sel) {
        String provider = prefs.getString("ai.provider", "deepseek");
        String[] p = Ai.preset(provider);
        String key = prefs.getString("ai.key", "");
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_TRANSLATE), t(S.AI_HINT));
        m.parent = parent;
        m.onBack = () -> backToSettings(parent);
        m.add(t(S.AI_SERVICE) + "  ·  " + (p[1] == null ? t(S.CUSTOM) : p[1]), false, () -> {
            ShelfView.Menu pm = new ShelfView.Menu(t(S.AI_SERVICE), null);
            pm.parent = m;
            for (String[] q : Ai.PROVIDERS) pm.add(q[1] == null ? t(S.CUSTOM) : q[1], q[0].equals(provider), () -> {
                // a new service starts from its own address and model
                prefs.edit().putString("ai.provider", q[0]).remove("ai.url").remove("ai.model").apply();
                showAiMenu(parent, 0);
            });
            shelf.showMenu(pm);
        });
        m.add(t(S.API_KEY) + "  ·  " + (key.isEmpty() ? t(S.NOT_SET) : Ai.masked(key)), !key.isEmpty(),
                () -> askText(t(S.API_KEY), "", k -> { prefs.edit().putString("ai.key", k.trim()).apply(); showAiMenu(parent, 1); }));
        String model = prefs.getString("ai.model", "");
        m.add(t(S.AI_MODEL) + "  ·  " + (model.isEmpty() ? p[3] : model), false,
                () -> askText(t(S.AI_MODEL), model.isEmpty() ? p[3] : model, v -> { prefs.edit().putString("ai.model", v.trim()).apply(); showAiMenu(parent, 2); }));
        String url = prefs.getString("ai.url", "");
        m.add(t(S.AI_URL) + "  ·  " + (url.isEmpty() ? (p[2].isEmpty() ? t(S.NOT_SET) : p[2]) : url), false,
                () -> askText(t(S.AI_URL), url.isEmpty() ? p[2] : url, v -> { prefs.edit().putString("ai.url", v.trim()).apply(); showAiMenu(parent, 3); }));
        m.add(t(S.AI_ON_PHONE), false, this::showWifiMenu);
        m.add(t(S.AI_TEST), false, () -> {
            Ai ai = Ai.from(prefs);
            if (ai == null) { Toast.makeText(this, t(S.API_KEY) + " · " + t(S.NOT_SET), Toast.LENGTH_LONG).show(); return; }
            String lang = Translate.target() != null ? Translate.target() : "zh-CN";
            runInBackground(() -> {
                List<String> r = ai.translate(java.util.Arrays.asList("Infinite Health", "Max Money"), lang, null);
                return () -> Toast.makeText(this, r != null ? I18n.f(S.AI_OK, r.get(0) + " · " + r.get(1)) : I18n.f(S.AI_FAILED, ai.error),
                        Toast.LENGTH_LONG).show();
            });
        });
        if (!key.isEmpty()) m.add(t(S.AI_OFF), false, () -> { prefs.edit().remove("ai.key").apply(); showAiMenu(parent, 0); });
        m.sel = Math.min(sel, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    /** Where B leaves the picture settings when they were opened because a picture needed a key; null = Settings. */
    private Runnable imageMenuBack;

    /** A picture was asked for without a key: the picture settings open right away, and B goes back to where it was. */
    private void askImageKey() {
        Toast.makeText(this, t(S.AI_IMAGES_NEEDED), Toast.LENGTH_LONG).show();
        if (shelf == null) return;
        final ShelfView.Menu was = shelfState.menu;
        imageMenuBack = () -> {
            imageMenuBack = null;
            if (was != null) shelf.showMenu(was);
            else shelf.closeMenu();
        };
        showImageAiMenu(was, 0);
    }

    private void showImageAiMenu(ShelfView.Menu parent, int sel) {
        String key = prefs.getString("img.key", "");
        AiImage now = AiImage.from(prefs);
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_IMAGES), t(S.AI_IMAGES_HINT));
        m.parent = parent;
        final Runnable back = imageMenuBack;
        m.onBack = back != null ? back : () -> backToSettings(parent);
        m.add(t(S.API_KEY) + "  ·  " + (!key.isEmpty() ? Ai.masked(key) : now != null && now.shared ? t(S.AI_IMG_SHARED) : t(S.NOT_SET)), now != null,
                () -> askText(t(S.API_KEY), "", k -> { prefs.edit().putString("img.key", k.trim()).apply(); showImageAiMenu(parent, 0); }));
        String model = prefs.getString("img.model", "");
        m.add(t(S.AI_MODEL) + "  ·  " + (model.isEmpty() ? AiImage.DEFAULT_MODEL : model), false,
                () -> askText(t(S.AI_MODEL), model.isEmpty() ? AiImage.DEFAULT_MODEL : model, v -> { prefs.edit().putString("img.model", v.trim()).apply(); showImageAiMenu(parent, 1); }));
        String url = prefs.getString("img.url", "");
        m.add(t(S.AI_URL) + "  ·  " + (url.isEmpty() ? AiImage.DEFAULT_URL : url), false,
                () -> askText(t(S.AI_URL), url.isEmpty() ? AiImage.DEFAULT_URL : url, v -> { prefs.edit().putString("img.url", v.trim()).apply(); showImageAiMenu(parent, 2); }));
        m.add(t(S.AI_ON_PHONE), false, this::showWifiMenu);
        // one small picture: tells at once whether the key can draw, instead of finding out on the first cover
        m.add(t(S.AI_IMG_TEST), false, () -> {
            AiImage ai = AiImage.from(prefs);
            if (ai == null) { Toast.makeText(this, t(S.AI_IMAGES_NEEDED), Toast.LENGTH_LONG).show(); return; }
            Toast.makeText(this, t(S.AI_DRAWING), Toast.LENGTH_LONG).show();
            runInBackground(() -> {
                android.graphics.Bitmap b = ai.generate("A small cute red apple as a glossy 3D clay toy, plain white background, no text.", "1024x1024");
                return () -> Toast.makeText(this, b != null ? I18n.f(S.AI_IMG_TEST_OK, ai.model) : I18n.f(S.AI_IMG_FAILED, ai.error),
                        Toast.LENGTH_LONG).show();
            });
        });
        if (!key.isEmpty()) m.add(t(S.REMOVE_KEY), false, () -> { prefs.edit().remove("img.key").apply(); showImageAiMenu(parent, 0); });
        m.sel = Math.min(sel, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    private static String ttsName(String provider) {
        switch (provider) {
            case Speaker.SONIOX: return "Soniox";
            case Speaker.OPENAI: return "OpenAI";
            default: return t(S.OFF);
        }
    }

    /** Settings → AI voice replies: off, Soniox (its own key) or OpenAI (the image service's key), the voice, a test. */
    private void showVoiceMenu(ShelfView.Menu parent, int sel) {
        String prov = Speaker.provider(prefs), key = prefs.getString("soniox.key", "");
        ShelfView.Menu m = new ShelfView.Menu(t(S.TTS_REPLY), t(S.TTS_HINT));
        m.parent = parent;
        m.onBack = () -> backToSettings(parent);
        for (String p : new String[]{Speaker.OFF, Speaker.SONIOX, Speaker.OPENAI}) {
            int row = m.labels.size();
            m.add(ttsName(p), p.equals(prov), () -> { prefs.edit().putString("tts.provider", p).apply(); showVoiceMenu(parent, row); });
        }
        int keyRow = m.labels.size();
        m.add(t(S.SONIOX_KEY) + "  ·  " + (key.isEmpty() ? t(S.NOT_SET) : Ai.masked(key)), !key.isEmpty(),
                () -> askText(t(S.SONIOX_KEY), "", k -> { prefs.edit().putString("soniox.key", k.trim()).apply(); showVoiceMenu(parent, keyRow); }));
        if (prov.equals(Speaker.OPENAI) && AiImage.from(prefs) == null) m.add(t(S.TTS_OPENAI_KEY), false, () -> showImageAiMenu(parent, 0));
        if (!prov.equals(Speaker.OFF)) {
            String vk = "tts.voice." + prov, def = prov.equals(Speaker.SONIOX) ? Speaker.SONIOX_VOICE : Speaker.OPENAI_VOICE;
            String voiceName = prefs.getString(vk, def);
            int voiceRow = m.labels.size();
            m.add(t(S.TTS_VOICE) + "  ·  " + voiceName, false, () -> askText(t(S.TTS_VOICE), voiceName, v -> {
                if (v.trim().isEmpty()) prefs.edit().remove(vk).apply();
                else prefs.edit().putString(vk, v.trim()).apply();
                showVoiceMenu(parent, voiceRow);
            }));
            int paceRow = m.labels.size();
            S[] paces = {S.SPEED_NORMAL, S.SPEED_FAST, S.SPEED_FASTER};
            m.add(t(S.TTS_SPEED) + "  ·  " + t(paces[Speaker.pace(prefs)]), false, () -> {
                prefs.edit().putInt("tts.pace", (Speaker.pace(prefs) + 1) % 3).apply();
                showVoiceMenu(parent, paceRow);
            });
            m.add(t(S.TTS_TEST), false, () -> {
                if (!Speaker.ready(prefs)) { Toast.makeText(this, t(S.TTS_NEEDS_KEY), Toast.LENGTH_LONG).show(); return; }
                speaker().say(t(S.TTS_TEST_TEXT), I18n.code(), err -> Toast.makeText(this, I18n.f(S.TTS_FAILED, String.valueOf(err)), Toast.LENGTH_LONG).show());
            });
        }
        m.add(t(S.AI_ON_PHONE), false, this::showWifiMenu);
        if (!key.isEmpty()) m.add(t(S.REMOVE_KEY), false, () -> { prefs.edit().remove("soniox.key").apply(); showVoiceMenu(parent, 0); });
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** Settings → AI usage: requests, tokens, pictures, minutes of speech and an estimated cost, by period and service. */
    private void showUsageMenu(ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.USAGE), t(S.USAGE_HINT));
        m.parent = parent;
        String[][] periods = {{Usage.today(), t(S.USAGE_TODAY)}, {Usage.weekStart(), t(S.USAGE_WEEK)}, {Usage.monthStart(), t(S.USAGE_MONTH)}, {null, t(S.USAGE_ALL)}};
        for (String[] pr : periods) {
            double[] a = Usage.since(pr[0], null);
            m.add(pr[1] + "  ·  " + I18n.f(S.USAGE_CALLS, (int) a[0]) + "  ·  ≈ " + Usage.money(a[4]), false, null);
        }
        String month = Usage.monthStart();
        double[] tx = Usage.since(month, Usage.TEXT), im = Usage.since(month, Usage.IMAGE), st = Usage.since(month, Usage.STT), ts = Usage.since(month, Usage.TTS);
        m.add(t(S.USAGE_TEXT) + "  ·  " + I18n.f(S.USAGE_CALLS, (int) tx[0]) + " · " + tokens(tx[1] + tx[2]) + " tokens · ≈ " + Usage.money(tx[4]), false, null);
        m.add(t(S.USAGE_IMAGE) + "  ·  " + I18n.f(S.USAGE_PICTURES, (int) im[0]) + " · ≈ " + Usage.money(im[4]), false, null);
        m.add(t(S.USAGE_STT) + "  ·  " + I18n.f(S.USAGE_MIN, String.format(Locale.ROOT, "%.1f", st[3] / 60)) + " · ≈ " + Usage.money(st[4]), false, null);
        m.add(t(S.USAGE_TTS) + "  ·  " + I18n.f(S.USAGE_MIN, String.format(Locale.ROOT, "%.1f", ts[3] / 60)) + " · ≈ " + Usage.money(ts[4]), false, null);
        // the prices used, each the player's own or the published one for the service in use
        Ai aiNow = Ai.from(prefs);
        String[][] rows = {
                {Usage.TEXT, t(S.PRICE_TEXT), aiNow == null ? null : aiNow.model},
                {Usage.IMAGE, t(S.PRICE_IMAGE), null},
                {Usage.STT, t(S.PRICE_STT), null},
                {Usage.TTS, t(S.PRICE_TTS), Speaker.provider(prefs)}};
        for (String[] r : rows) {
            double[] p = Usage.price(r[0], r[2]);
            String shown = p == null ? t(S.NOT_SET) : p.length > 1 ? "$" + num(p[0]) + " / $" + num(p[1]) : "$" + num(p[0]);
            boolean own = Usage.own(r[0]) != null;
            int row = m.labels.size();
            m.add(r[1] + "  ·  " + shown + (own ? "" : "  (" + t(S.DEFAULT) + ")"), own, () -> askText(r[1],
                    p == null ? "" : p.length > 1 ? num(p[0]) + "/" + num(p[1]) : num(p[0]), v -> {
                        if (v.trim().isEmpty() || v.trim().equalsIgnoreCase("default")) prefs.edit().remove("price." + r[0]).apply();
                        else prefs.edit().putString("price." + r[0], v.trim()).apply();
                        showUsageMenu(parent);
                    }));
        }
        m.add(t(S.PRICE_RESET), false, () -> {
            prefs.edit().remove("price.text").remove("price.image").remove("price.stt").remove("price.tts").apply();
            showUsageMenu(parent);
        });
        m.add(t(S.USAGE_RESET), false, () -> {
            ShelfView.Menu sure = new ShelfView.Menu(t(S.USAGE_RESET), null);
            sure.parent = m;
            sure.add(t(S.GO), false, () -> { Usage.clear(); showUsageMenu(parent); });
            sure.add(t(S.CANCEL), false, () -> shelf.showMenu(m));
            shelf.showMenu(sure);
        });
        m.sel = 2;
        shelf.showMenu(m);
    }

    private static String num(double v) {
        String s = String.format(Locale.ROOT, "%.4f", v).replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    private static String tokens(double n) {
        return n >= 1_000_000 ? String.format(Locale.ROOT, "%.1fM", n / 1e6) : n >= 1000 ? String.format(Locale.ROOT, "%.1fk", n / 1e3) : String.valueOf((long) n);
    }

    private Speaker speaker;

    private Speaker speaker() {
        if (speaker == null) speaker = new Speaker(getApplicationContext(), prefs);
        return speaker;
    }

    private void stopSpeaking() {
        if (speaker != null) speaker.stop();
    }

    private void showRaMenu(ShelfView.Menu parent) {
        String user = prefs.getString("ra.user", ""), key = prefs.getString("ra.key", "");
        ShelfView.Menu m = new ShelfView.Menu("RetroAchievements", t(S.RA_HINT));
        m.parent = parent;
        m.onBack = () -> backToSettings(parent);
        m.add(t(S.RA_USER) + "  ·  " + (user.isEmpty() ? t(S.NOT_SET) : user), !user.isEmpty(),
                () -> askText(t(S.RA_USER), user, v -> { prefs.edit().putString("ra.user", v.trim()).apply(); showRaMenu(parent); }));
        m.add(t(S.RA_KEY) + "  ·  " + (key.isEmpty() ? t(S.NOT_SET) : Ai.masked(key)), !key.isEmpty(),
                () -> askText(t(S.RA_KEY), "", v -> { prefs.edit().putString("ra.key", v.trim()).apply(); showRaMenu(parent); }));
        m.add(t(S.AI_ON_PHONE), false, this::showWifiMenu);
        if (Achievements.configured(prefs)) m.add("🏆 " + t(S.RA_RECENT), false, () -> runInBackground(() -> {
            boolean ok = Achievements.refresh(prefs, true);
            List<Achievements.Game> gs = Achievements.cached(prefs);
            return () -> {
                if (!ok) { Toast.makeText(this, I18n.f(S.AI_FAILED, Achievements.error), Toast.LENGTH_LONG).show(); return; }
                ShelfView.Menu r = new ShelfView.Menu(t(S.RA_RECENT), user);
                r.parent = m;
                if (gs.isEmpty()) r.add(t(S.NONE_FOUND), false, null);
                for (Achievements.Game a : gs) r.add(a.title + "  ·  " + a.console + "  ·  🏆 " + a.got + " / " + a.total, a.total > 0 && a.got == a.total, null);
                shelf.showMenu(r);
            };
        }));
        if (!key.isEmpty()) m.add(t(S.REMOVE_KEY), false, () -> {
            prefs.edit().remove("ra.key").remove("ra.cache").apply();
            showRaMenu(parent);
        });
        shelf.showMenu(m);
    }

    /** A console picture or backdrop for a platform or folder, made by the image service from its name. */
    /** What the picture of a home tool tile shows, in words the image service understands. */
    private static String toolSubject(String id, String label) {
        switch (id) {
            case "storage": return "SD memory cards, a storage gauge bar, folders and boxes";
            case "stats": return "a golden trophy with small bar charts";
            case "random": return "two dice";
            case "search": return "a magnifying glass over a game cartridge";
            case "settings": return "a gear and a wrench";
            case "desktop": return "a little house surrounded by app icons";
            case "add": return "a folder with a plus sign";
            case "continue": return "a big play button with a game controller";
            case "recent": return "a clock with game cartridges";
            case "favorites": return "a golden star with a game cartridge";
            default: return label;
        }
    }

    private void aiPicture(Library.Platform p, String kind, Runnable then) {
        AiImage ai = AiImage.from(prefs);
        if (ai == null) { askImageKey(); return; }
        boolean icon = kind.equals(Theme.CONSOLE);
        String subject = p.name.startsWith("tool-") ? toolSubject(p.name.substring(5), p.title())
                : p.name.equals(Theme.LOGO) ? "a logo for a game launcher called Duo Launcher, a clean emblem with the words Duo Launcher"
                : p.name.equals(Theme.LOWER) ? "a calm, softly lit abstract wallpaper for a game launcher, no text, no characters"
                : p.isCustom() ? p.title() : p.name.startsWith("series-") ? p.title() + " video game series: one iconic object or creature from it"
                : p.system.equals("GENRE") ? Genres.subject(p.name.substring("genre-".length()))
                : Library.platformTitle(p.system.isEmpty() ? p.name : p.system) + " video game console";
        askText(t(S.AI_SUBJECT), subject, what -> {
            Toast.makeText(this, t(S.AI_DRAWING), Toast.LENGTH_LONG).show();
            new Thread(() -> {
                android.graphics.Bitmap b = ai.generate(icon ? AiImage.iconPrompt(what) : AiImage.backdropPrompt(what), icon ? "1024x1024" : "1536x1024", icon);
                boolean ok = false;
                if (b != null) {
                    try { ok = Theme.save(p.name, kind, new java.io.ByteArrayInputStream(AiImage.png(icon ? AiImage.cutOut(b) : b))); } catch (IOException ignored) { }
                }
                boolean done = ok;
                main.post(() -> {
                    Toast.makeText(this, done ? t(S.SAVED) : I18n.f(S.AI_IMG_FAILED, ai.error), Toast.LENGTH_LONG).show();
                    Theme.forgetPlatform(p.name);
                    if (shelf != null) then.run();
                });
            }, "ai-picture").start();
        });
    }

    /** The dark-mode backdrop of an owner, redrawn by the image service from its light one as clean line art. */
    private void aiDarkCut(String owner, android.graphics.Bitmap light, Runnable then) {
        AiImage ai = AiImage.from(prefs);
        if (ai == null) { askImageKey(); return; }
        if (light == null) { Toast.makeText(this, t(S.NONE_FOUND), Toast.LENGTH_SHORT).show(); return; }
        Toast.makeText(this, t(S.AI_DRAWING), Toast.LENGTH_LONG).show();
        new Thread(() -> {
            android.graphics.Bitmap b = ai.edit(light, AiImage.darkCutPrompt(), "1536x1024");
            boolean ok = false;
            if (b != null) {
                // greyscale, like the bundled cuts, so the theme can colour it
                android.graphics.Bitmap g = android.graphics.Bitmap.createBitmap(b.getWidth(), b.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(g);
                android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
                cm.setSaturation(0);
                android.graphics.Paint pt = new android.graphics.Paint();
                pt.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
                cv.drawBitmap(b, 0, 0, pt);
                try { ok = Theme.save(owner, Theme.BACKGROUND_DARK, new java.io.ByteArrayInputStream(AiImage.png(g))); } catch (IOException ignored) { }
            }
            boolean done = ok;
            main.post(() -> {
                Toast.makeText(this, done ? t(S.SAVED) : I18n.f(S.AI_IMG_FAILED, ai.error), Toast.LENGTH_LONG).show();
                Theme.forgetPlatform(owner);
                if (shelf != null) then.run();
            });
        }, "ai-dark-cut").start();
    }

    // ---- AI pictures for every game that lacks one: covers, backgrounds, title logos ----

    private static final String[] PIC_KINDS = {"box_front", "background", "logo"};
    /** Set while pictures are being drawn; setting it to true stops after the current one. */
    private java.util.concurrent.atomic.AtomicBoolean imageJob;

    private File ownMediaDir(Library.Game g) {
        return new File(GameText.ownDir(g.platform, g), "media/" + (g.mediaBase != null ? g.mediaBase : new File(g.baseName()).getName()));
    }

    private static String picName(String kind) {
        switch (kind) {
            case "box_front": return t(S.AI_COVER);
            case "background": return t(S.BACKGROUND_IMAGE);
            default: return t(S.AI_LOGO);
        }
    }

    /** Games of the platform without this kind of picture (a logo only for games whose English title is known). */
    private static List<Library.Game> missingPictures(Library.Platform p, String kind) {
        List<Library.Game> out = new ArrayList<>();
        for (Library.Game g : p.games) {
            if (g.pkg != null || g.path == null || g.asset(kind) != null) continue;
            if (kind.equals("logo") && (g.original == null || g.original.trim().isEmpty())) continue;
            out.add(g);
        }
        return out;
    }

    private void showAiPicturesMenu() {
        if (AiImage.from(prefs) == null) { askImageKey(); return; }
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_PICTURES), t(S.AI_PICTURES_HINT));
        m.parent = shelfState.menu;
        // each kind says how many games lack it, so the next page's numbers are no surprise
        for (String kind : PIC_KINDS) {
            int n = 0;
            for (Library.Platform p : picturePlatforms()) n += missingPictures(p, kind).size();
            m.add(picName(kind) + "  ·  " + I18n.f(S.PICS_MISSING, n), false, () -> showAiPicturesFor(m, kind))
                    .hint(kind.equals("logo") ? t(S.AI_LOGO_HINT) : null);
        }
        shelf.showMenu(m);
    }

    /** The consoles whose games can get pictures (not folders, lists or files without a console). */
    private List<Library.Platform> picturePlatforms() {
        List<Library.Platform> out = new ArrayList<>();
        if (lib != null) for (Library.Platform p : lib.platforms)
            if (!p.isCustom() && !shelf.isPseudo(p) && !Library.UNSORTED.equals(p.system)) out.add(p);
        return out;
    }

    /** A console's name, with its folder when two consoles would read the same ("GBA" and its hack folder). */
    private String distinctTitle(Library.Platform p, List<Library.Platform> all) {
        for (Library.Platform o : all)
            if (o != p && o.title().equals(p.title()) && !p.games.isEmpty() && p.games.get(0).dir != null)
                return p.title() + " (" + p.games.get(0).dir.getName() + ")";
        return p.title();
    }

    private void showAiPicturesFor(ShelfView.Menu parent, String kind) {
        List<Library.Platform> all = picturePlatforms(), ps = new ArrayList<>();
        List<Library.Game> every = new ArrayList<>();
        for (Library.Platform p : all) {
            List<Library.Game> gs = missingPictures(p, kind);
            if (gs.isEmpty()) continue;
            ps.add(p);
            every.addAll(gs);
        }
        ShelfView.Menu m = new ShelfView.Menu(picName(kind) + "  ·  " + I18n.f(S.PICS_MISSING, every.size()), t(S.PICK_PLATFORM_OR_ALL));
        m.parent = parent;
        if (ps.isEmpty()) m.add(t(S.NONE_FOUND), false, null);
        else if (ps.size() > 1) m.add(t(S.ALL_PLATFORMS) + "  ·  " + I18n.f(S.GAMES_COUNT, every.size()), false, () -> confirmAiPictures(m, every, kind));
        for (Library.Platform p : ps) {
            List<Library.Game> gs = missingPictures(p, kind);
            m.add(distinctTitle(p, all) + "  ·  " + I18n.f(S.GAMES_COUNT, gs.size()), false, () -> confirmAiPictures(m, gs, kind));
        }
        shelf.showMenu(m);
    }

    private void confirmAiPictures(ShelfView.Menu parent, List<Library.Game> gs, String kind) {
        ShelfView.Menu m = new ShelfView.Menu(picName(kind), I18n.f(S.AI_PICTURES_CONFIRM, gs.size(), Math.max(1, gs.size() / 2)));
        m.parent = parent;
        m.add(t(S.GO), false, () -> { shelf.closeMenu(); runAiPictures(gs, kind); });
        m.add(t(S.CANCEL), false, () -> shelf.showMenu(parent));
        shelf.showMenu(m);
    }

    private void runAiPictures(List<Library.Game> games, String kind) {
        AiImage ai = AiImage.from(prefs);
        if (ai == null) return;
        if (imageJob != null) { Toast.makeText(this, t(S.AI_PICTURES_BUSY), Toast.LENGTH_LONG).show(); return; }
        java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean();
        imageJob = stop;
        Toast.makeText(this, I18n.f(S.AI_PICTURES_PROGRESS, 0, games.size()), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int done = 0, failed = 0;
            for (int i = 0; i < games.size() && !stop.get(); i++) {
                Library.Game g = games.get(i);
                android.graphics.Bitmap b = drawGamePicture(ai, g, kind);
                boolean ok = false;
                if (b != null) {
                    File dir = ownMediaDir(g);
                    dir.mkdirs();
                    try (java.io.FileOutputStream o = new java.io.FileOutputStream(new File(dir, picFile(kind)))) {
                        o.write(AiImage.png(b));
                        ok = true;
                    } catch (IOException e) {
                        ai.error = e.getMessage();
                    }
                }
                if (ok) done++; else failed++;
                // a key that is refused or out of credit fails every time: stop early
                if (!ok && done == 0 && failed >= 2) break;
                int n = i + 1;
                main.post(() -> Toast.makeText(this, I18n.f(S.AI_PICTURES_PROGRESS, n, games.size()), Toast.LENGTH_SHORT).show());
            }
            int made = done;
            String err = made < games.size() && !stop.get() ? ai.error : null;
            main.post(() -> {
                imageJob = null;
                Toast.makeText(this, I18n.f(S.AI_PICTURES_DONE, made) + (err != null ? "\n" + I18n.f(S.AI_IMG_FAILED, err) : ""), Toast.LENGTH_LONG).show();
                for (Library.Game g : games) icons.forget(g, ownMediaDir(g));
                if (made > 0) load();
            });
        }, "ai-pictures").start();
    }

    // ---- Wi-Fi transfer ----

    private WifiServer wifi;
    private int wifiReceived;

    /** Folders the transfer page can write to: every platform folder, plus the themes folder. */
    private java.util.Map<String, File> wifiTargets() {
        java.util.Map<String, File> m = new java.util.LinkedHashMap<>();
        if (lib != null) for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || p.games.isEmpty() || p.games.get(0).dir == null || p.games.get(0).pkg != null) continue;
            m.put(p.title() + "  —  " + p.games.get(0).dir.getAbsolutePath(), p.games.get(0).dir);
        }
        File themes = Backups.folder(volumeRoots()).getParentFile();
        m.put(t(S.THEME) + "  —  " + new File(themes, "themes").getAbsolutePath(), new File(themes, "themes"));
        // a config sent here shows up in Settings → Import a config
        m.put(t(S.IMPORT_TARGET) + "  —  " + new File(themes, "exports").getAbsolutePath(), new File(themes, "exports"));
        return m;
    }

    /**
     * Reports of the launcher closing by itself (crash-…) or of a drawing it worked around (problem-…), newest first:
     * from DuoLauncher/exports, and from the app's own folder when the card could not be written.
     */
    private List<File> crashReports() { return crashReports(false); }

    /** {@code all}: also copies of the same report in both places, so clearing leaves none behind. */
    private List<File> crashReports(boolean all) {
        List<File> out = new ArrayList<>();
        java.util.Set<String> names = new HashSet<>();
        File exports = null;
        try { exports = new File(Backups.folder(volumeRoots()).getParentFile(), "exports"); } catch (RuntimeException ignored) { }
        for (File dir : new File[]{exports, getFilesDir()}) {
            File[] fs = dir == null ? null : dir.listFiles((d, n) -> (n.startsWith("crash-") || n.startsWith("problem-")) && n.endsWith(".txt") && !n.equals("crash-last.txt"));
            if (fs != null) for (File f : fs) if (names.add(f.getName()) || all) out.add(f);
        }
        out.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    /** Settings → System → Crash reports: each one to read on the upper screen, and a row that clears them all. */
    private void showCrashMenu(ShelfView.Menu parent) {
        List<File> reports = crashReports();
        ShelfView.Menu m = new ShelfView.Menu(t(S.CRASH_LOGS_TITLE), t(S.H_CRASH_LOGS));
        m.parent = parent;
        java.text.DateFormat df = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT);
        for (File f : reports) {
            m.add(df.format(new java.util.Date(f.lastModified())) + "  ·  " + f.getName(), false, () -> {
                String text;
                try {
                    byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
                    text = new String(b, 0, Math.min(b.length, 12000), java.nio.charset.StandardCharsets.UTF_8);
                } catch (Exception e) {
                    text = f.getName();
                }
                top.showText(text);
            }).hint(f.getAbsolutePath());
        }
        m.add(t(S.CRASH_LOGS_CLEAR), false, () -> {
            for (File f : crashReports(true)) f.delete();
            Toast.makeText(this, t(S.CRASH_LOGS_CLEARED), Toast.LENGTH_SHORT).show();
            onSettings();
        });
        shelf.showMenu(m);
    }

    /** What the Wi-Fi page offers for download: exported configs and themes, then save backups, each newest first. */
    private List<File> wifiDownloads() {
        List<File> out = new ArrayList<>();
        File backups = Backups.folder(volumeRoots());
        out.addAll(Backups.list(new File(backups.getParentFile(), "exports")));
        out.addAll(Backups.list(backups));
        // crash reports, so a player can send one without a computer
        out.addAll(crashReports());
        return out;
    }

    /** The QR code of a short text (the Wi-Fi page address), drawn with square modules; null if it does not fit. */
    private static Bitmap qrBitmap(String text) {
        boolean[][] m = QrCode.encode(text);
        if (m == null) return null;
        int n = m.length, k = Math.max(1, 640 / n), s = n * k;
        int[] px = new int[s * s];
        for (int y = 0; y < s; y++)
            for (int x = 0; x < s; x++) px[y * s + x] = m[y / k][x / k] ? 0xFF1F2A36 : 0xFFFFFFFF;
        return Bitmap.createBitmap(px, s, s, Bitmap.Config.ARGB_8888);
    }

    /** The menu the Wi-Fi page was opened from, where B goes back to. */
    private ShelfView.Menu wifiBack;

    private void showWifiMenu() {
        ShelfView.Menu from = shelfState.menu;
        if (from == null || !t(S.WIFI_TRANSFER).equals(from.title)) wifiBack = from;
        if (wifi == null || !wifi.running()) {
            wifiReceived = 0;
            wifi = new WifiServer(wifiTargets(), name -> main.post(() -> {
                wifiReceived++;
                Toast.makeText(this, I18n.f(S.UPLOADED, name), Toast.LENGTH_SHORT).show();
            }), new WifiServer.AiSettings() {
                @Override public String[] current() {
                    return new String[]{prefs.getString("ai.provider", "deepseek"), prefs.getString("ai.url", ""),
                            prefs.getString("ai.model", ""), Ai.masked(prefs.getString("ai.key", ""))};
                }

                @Override public void save(String provider, String url, String model, String key) {
                    SharedPreferences.Editor e = prefs.edit().putString("ai.provider", provider).putString("ai.url", url).putString("ai.model", model);
                    // an empty field keeps the key already set, but only for the same address: a stored key is
                    // never sent to a new one
                    if (key != null) e.putString("ai.key", key);
                    else if (!url.equals(prefs.getString("ai.url", "")) || !provider.equals(prefs.getString("ai.provider", provider))) e.remove("ai.key");
                    e.apply();
                    main.post(() -> Toast.makeText(MainActivity.this, t(S.AI_SAVED), Toast.LENGTH_LONG).show());
                }

                @Override public String password() { return adminPassword(); }

                @Override public String[] currentRa() {
                    return new String[]{prefs.getString("ra.user", ""), Ai.masked(prefs.getString("ra.key", ""))};
                }

                @Override public void saveRa(String user, String key) {
                    SharedPreferences.Editor e = prefs.edit().putString("ra.user", user);
                    if (key != null) e.putString("ra.key", key);
                    e.apply();
                }

                @Override public String[] currentImage() {
                    return new String[]{prefs.getString("img.url", ""), prefs.getString("img.model", ""), Ai.masked(prefs.getString("img.key", ""))};
                }

                @Override public String[] currentVoice() {
                    return new String[]{Speaker.provider(prefs), prefs.getString("tts.voice." + Speaker.provider(prefs), ""), Ai.masked(prefs.getString("soniox.key", ""))};
                }

                @Override public void saveVoice(String provider, String voice, String key) {
                    SharedPreferences.Editor e = prefs.edit().putString("tts.provider", provider);
                    if (!provider.equals(Speaker.OFF)) {
                        if (voice.isEmpty()) e.remove("tts.voice." + provider);
                        else e.putString("tts.voice." + provider, voice);
                    }
                    if (key != null) e.putString("soniox.key", key);
                    e.apply();
                }

                @Override public void saveImage(String url, String model, String key) {
                    SharedPreferences.Editor e = prefs.edit().putString("img.url", url).putString("img.model", model);
                    if (key != null) e.putString("img.key", key);
                    else if (!url.equals(prefs.getString("img.url", ""))) e.remove("img.key");
                    e.apply();
                    main.post(() -> Toast.makeText(MainActivity.this, t(S.AI_SAVED), Toast.LENGTH_LONG).show());
                }
            }, this::wifiDownloads);
            wifi.library = new WebLibrary(webHost);
            new Thread(() -> {
                try { wifi.start(); } catch (IOException e) { wifi = null; }
                WifiServer w = wifi;
                if (w != null && w.library != null) new Thread(w.library::warmUp, "library-warm").start();
                main.post(this::showWifiMenu2);
            }, "wifi-start").start();
            return;
        }
        showWifiMenu2();
    }

    /** Unlocks the settings on the Wi-Fi page; a random six-digit one until the user sets their own. */
    private String adminPassword() {
        String pw = prefs.getString("admin.pw", "");
        if (pw.isEmpty()) {
            pw = String.format(Locale.ROOT, "%06d", new java.security.SecureRandom().nextInt(1_000_000));
            prefs.edit().putString("admin.pw", pw).apply();
        }
        return pw;
    }

    private void showWifiMenu2() {
        if (shelf == null) return;
        String url = WifiServer.address();
        if (wifi == null || url == null) {
            Toast.makeText(this, t(S.NONE_FOUND), Toast.LENGTH_SHORT).show();
            return;
        }
        String info = t(S.WIFI_OPEN) + "\n" + url + "\n" + t(S.ADMIN_PASSWORD) + "  " + adminPassword() + "\n\n" + t(S.WIFI_WHAT) + "\n\n" + t(S.WIFI_KEEP_ON);
        Bitmap qr = qrBitmap(url);
        if (qr != null) top.showQr(qr, t(S.WIFI_SCAN) + "\n\n" + info); else top.showMessage(info);
        keepAwake(true);   // with the screen off the page would not open
        ShelfView.Menu m = new ShelfView.Menu(t(S.WIFI_TRANSFER), url);
        m.parent = wifiBack;
        m.onBack = this::leaveWifiMenu;
        m.add(url, false, null);
        m.add(t(S.ADMIN_PASSWORD) + "  ·  " + adminPassword(), false, () -> askText(t(S.ADMIN_PASSWORD), "", pw -> {
            if (pw.trim().length() >= 4) prefs.edit().putString("admin.pw", pw.trim()).apply();
            showWifiMenu2();
        }));
        m.add(t(S.WIFI_STOP), false, () -> {
            wifi.stop();
            wifi = null;
            keepAwake(prefs.getInt("screensaver", 5) > 0);
            if (wifiReceived > 0) load();
            leaveWifiMenu();
        });
        shelf.showMenu(m);
    }

    /** B on the Wi-Fi page (or after stopping it): back where it was opened from, with fresh labels. */
    private void leaveWifiMenu() {
        ShelfView.Menu b = wifiBack;
        wifiBack = null;
        if (b == null) { shelf.closeMenu(); onFocus(shelf.selected()); return; }
        if (b.reopen != null || b.page != null) { backToSettings(b); return; }
        if (b.isPage()) { shelf.closeMenu(); onSettings(); return; }
        shelf.showMenu(b);
        onFocus(shelf.selected());
    }

    private List<File> volumeRoots() {
        List<File> out = new ArrayList<>();
        android.os.storage.StorageManager sm = getSystemService(android.os.storage.StorageManager.class);
        for (android.os.storage.StorageVolume v : sm.getStorageVolumes()) if (v.getDirectory() != null) out.add(v.getDirectory());
        return out;
    }

    // ---- tidy-up tools: duplicates, missing covers, backups, theme export, diagnostics ----

    private void runInBackground(java.util.concurrent.Callable<Runnable> work) {
        Toast.makeText(this, t(S.WORKING), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            Runnable then;
            try { then = work.call(); } catch (Exception e) { then = () -> Toast.makeText(this, String.valueOf(e.getMessage()), Toast.LENGTH_LONG).show(); }
            Runnable result = then;
            main.post(() -> {
                try {
                    result.run();
                } catch (NullPointerException gone) {
                    // the lower screen went away (power button, a game started) while this was working
                }
            });
        }, "tools").start();
    }

    /** The tools, each in its settings category. */
    private void addToolRows(ShelfView.Menu tools, ShelfView.Menu data, ShelfView.Menu ai, ShelfView.Menu play) {
        tools.add(t(S.PROBLEMS) + (lastProblems == null || lib != lastProblems.lib ? "" : "  ·  " + lastProblems.total()), false,
                () -> showProblems(tools)).hint(t(S.H_PROBLEMS));
        tools.add(t(S.STORAGE), false, this::showStorage);
        tools.add(t(S.FILL_COVERS), false, () -> fetchCoversHere(tools, () -> shelf.showMenu(tools)));
        data.add(t(S.BACKUP_SAVES), false, () -> runInBackground(() -> {
            File out = Backups.backup(Backups.folder(volumeRoots()));
            prefs.edit().putLong("unbackedPlay", 0).apply();
            return () -> Toast.makeText(this, I18n.f(S.BACKUP_DONE, out.getAbsolutePath()), Toast.LENGTH_LONG).show();
        }));
        data.add(t(S.BACKUP_REMINDER) + "  ·  " + backupRemindLabel(), false, () -> showBackupRemindMenu(data));
        data.add(t(S.RESTORE_SAVES), false, () -> {
            ShelfView.Menu rm = new ShelfView.Menu(t(S.RESTORE_SAVES), null);
            rm.parent = shelfState.menu;
            List<File> zips = Backups.list(Backups.folder(volumeRoots()));
            if (zips.isEmpty()) rm.add(t(S.NONE_FOUND), false, null);
            for (File z : zips) rm.add(z.getName() + "  ·  " + (z.length() >> 20) + " MB", false, () -> {
                ShelfView.Menu sure = new ShelfView.Menu(t(S.RESTORE_SAVES), z.getName());
                sure.parent = shelfState.menu;
                sure.add(t(S.GO), false, () -> runInBackground(() -> {
                    int n = Backups.restore(z);
                    return () -> { shelf.closeMenu(); Toast.makeText(this, I18n.f(S.RESTORE_DONE, n), Toast.LENGTH_LONG).show(); };
                }));
                sure.add(t(S.CANCEL), false, () -> shelf.closeMenu());
                shelf.showMenu(sure);
            });
            shelf.showMenu(rm);
        });
        String lang = Translate.target();
        if (lang != null) tools.add(t(S.TRANSLATE_ALL_CHEATS), false, () -> runInBackground(() -> {
            Translate tr = new Translate(new File(getFilesDir(), "translations.tsv"), lang, Ai.from(prefs));
            int n = 0, left = 0;
            List<Cheats.Store> stores = new ArrayList<>();
            for (String tid : Cheats.allTitleIds()) stores.add(Cheats.citra(tid));
            stores.addAll(RaCheats.all());
            stores.addAll(NdsCheats.all());
            stores.addAll(PspCheats.all());
            for (Cheats.Store st : stores) {
                int[] r = Cheats.translate(st, tr);
                n += r[0];
                left += r[1];
            }
            int done = n, rest = left;
            String err = tr.aiError();
            return () -> Toast.makeText(this, I18n.f(S.TRANSLATED, done) + (rest > 0 ? "  ·  " + I18n.f(S.NOT_TRANSLATED, rest) : "")
                    + (err != null ? "\n" + I18n.f(S.AI_FAILED, err) : ""), Toast.LENGTH_LONG).show();
        }));
        int restRow = play.labels.size();
        play.add(restLabel(), false, () -> {
            prefs.edit().putInt("restHours", (prefs.getInt("restHours", 2) + 1) % 4).apply();
            play.labels.set(restRow, restLabel());
            shelf.invalidate();
        });
        data.add(t(S.EXPORT_THEME), false, () -> runInBackground(() -> {
            File out = Theme.export(this, new File(Backups.folder(volumeRoots()).getParentFile(), "exports"));
            return () -> Toast.makeText(this, I18n.f(S.EXPORTED, out.getAbsolutePath()), Toast.LENGTH_LONG).show();
        }));
        tools.add(t(S.DIAGNOSTICS), false, this::showDiagnostics);
    }

    /** Game names and descriptions into the interface language with the AI service, platform by platform. */
    private void showGameTextMenu() {
        Ai ai = Ai.from(prefs);
        if (ai == null) { Toast.makeText(this, t(S.AI_NEEDED), Toast.LENGTH_LONG).show(); return; }
        String lang = I18n.code();
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_GAME_TEXT), t(S.AI_GAME_TEXT_HINT));
        m.parent = shelfState.menu;
        List<Library.Platform> ps = new ArrayList<>();
        int total = 0;
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || shelf.isPseudo(p)) continue;
            int n = GameText.todo(p, lang).size();
            if (n == 0) continue;
            ps.add(p);
            total += n;
            m.add(p.title() + "  ·  " + I18n.f(S.GAMES_COUNT, n), false, () -> runGameText(java.util.Collections.singletonList(p), ai, lang));
        }
        if (ps.isEmpty()) m.add(t(S.NONE_FOUND), false, null);
        else if (ps.size() > 1) m.add(t(S.ALL_PLATFORMS) + "  ·  " + I18n.f(S.GAMES_COUNT, total), false, () -> runGameText(ps, ai, lang));
        shelf.showMenu(m);
    }

    /** Settings → Tools → AI: sort games into genres, per platform or all at once. */
    private void showGenresMenu() {
        Ai ai = Ai.from(prefs);
        if (ai == null) { Toast.makeText(this, t(S.AI_NEEDED), Toast.LENGTH_LONG).show(); return; }
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_GENRES), t(S.AI_GENRES_HINT));
        m.parent = shelfState.menu;
        List<Library.Platform> ps = new ArrayList<>();
        int total = 0;
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || shelf.isPseudo(p)) continue;
            int n = Genres.todo(p).size();
            if (n == 0) continue;
            ps.add(p);
            total += n;
            m.add(p.title() + "  ·  " + I18n.f(S.GAMES_COUNT, n), false, () -> runGenres(java.util.Collections.singletonList(p), ai));
        }
        if (ps.isEmpty()) m.add(t(S.NONE_FOUND), false, null);
        else if (ps.size() > 1) m.add(t(S.ALL_PLATFORMS) + "  ·  " + I18n.f(S.GAMES_COUNT, total), false, () -> runGenres(ps, ai));
        boolean ask = prefs.getBoolean("askGenres", true);
        m.add(t(S.ASK_NEW_GAMES) + "  ·  " + t(ask ? S.ON : S.OFF), ask, () -> {
            prefs.edit().putBoolean("askGenres", !ask).apply();
            showGenresMenu();
        });
        shelf.showMenu(m);
    }

    private boolean sorting;

    private void runGenres(List<Library.Platform> ps, Ai ai) { runGenres(ps, ai, false); }

    /** Genres, and with {@code alsoSeries} the series too (for new games). */
    private void runGenres(List<Library.Platform> ps, Ai ai, boolean alsoSeries) {
        shelf.closeMenu();
        if (sorting) return;
        sorting = true;
        int total = 0;
        for (Library.Platform p : ps) total += Genres.todo(p).size() + (alsoSeries ? Series.todo(p).size() : 0);
        int all = total;
        Toast.makeText(this, I18n.f(S.AI_GENRES_PROGRESS, 0, all), Toast.LENGTH_SHORT).show();
        Library startLib = lib;
        new Thread(() -> {
            int done = 0;
            outer:
            for (Library.Platform p : ps) {
                for (java.util.Map.Entry<Library.Platform, List<Library.Game>> e : byPlatform(Genres.todo(p)).entrySet()) {
                    List<Library.Game> gs = e.getValue();
                    int base = done;
                    int n = Genres.classify(ai, e.getKey(), gs, k -> main.post(() ->
                            Toast.makeText(this, I18n.f(S.AI_GENRES_PROGRESS, base + k, all), Toast.LENGTH_SHORT).show()), null);
                    done += n;
                    if (n < gs.size() && ai.error != null) break outer;
                }
            }
            if (alsoSeries && ai.error == null) done += seriesPass(ps, ai, done, all, S.AI_GENRES_PROGRESS);
            int finished = done;
            String err = ai.error;
            main.post(() -> {
                sorting = false;
                Toast.makeText(this, I18n.f(S.AI_GENRES_DONE, finished) + (err != null ? "\n" + I18n.f(S.AI_FAILED, err) : ""), Toast.LENGTH_LONG).show();
                if (lib != startLib) load();
                else { if (shelf != null) shelf.refresh(); writeCatalog(); }
            });
        }, "genres").start();
    }

    /** Games grouped by their own platform, whose folder their files are kept in. */
    private static java.util.Map<Library.Platform, List<Library.Game>> byPlatform(List<Library.Game> games) {
        java.util.Map<Library.Platform, List<Library.Game>> m = new java.util.LinkedHashMap<>();
        for (Library.Game g : games) m.computeIfAbsent(g.platform, k -> new ArrayList<>()).add(g);
        return m;
    }

    // ---- new games: offer to sort them ----

    /** Games first seen in this run of the launcher, until the user has been asked about them. */
    private final List<Library.Game> newGames = new ArrayList<>();

    private void askNewGenres() {
        if (newGames.isEmpty() || shelf == null || lib == null || shelfState.menu != null || sorting || kb != null) return;
        Ai ai = Ai.from(prefs);
        if (ai == null || !prefs.getBoolean("askGenres", true)) { newGames.clear(); return; }
        java.util.LinkedHashSet<Library.Platform> ps = new java.util.LinkedHashSet<>();
        int n = 0;
        for (Library.Game old : newGames) {
            Library.Game g = lib.byKey.get(old.key());
            if (g == null || g.genre != null) continue;
            n++;
            ps.add(g.platform);
        }
        newGames.clear();
        if (n == 0) return;
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.NEW_GAMES_FOUND, n), t(S.AI_GENRES_HINT));
        m.add(t(S.SORT_NOW), false, () -> runGenres(new ArrayList<>(ps), ai, true));
        m.add(t(S.NOT_NOW), false, () -> shelf.closeMenu());
        m.add(t(S.NEVER_ASK), false, () -> {
            prefs.edit().putBoolean("askGenres", false).apply();
            shelf.closeMenu();
        });
        shelf.showMenu(m);
    }

    // ---- series ----

    /** Settings → Tools → AI: find the series of games, per platform or all at once. */
    private void showSeriesMenu() {
        Ai ai = Ai.from(prefs);
        if (ai == null) { Toast.makeText(this, t(S.AI_NEEDED), Toast.LENGTH_LONG).show(); return; }
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_SERIES), t(S.AI_SERIES_HINT));
        m.parent = shelfState.menu;
        List<Library.Platform> ps = new ArrayList<>();
        int total = 0;
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || shelf.isPseudo(p)) continue;
            int n = Series.todo(p).size();
            if (n == 0) continue;
            ps.add(p);
            total += n;
            m.add(p.title() + "  ·  " + I18n.f(S.GAMES_COUNT, n), false, () -> runSeries(java.util.Collections.singletonList(p), ai));
        }
        if (ps.isEmpty()) m.add(t(S.NONE_FOUND), false, null);
        else if (ps.size() > 1) m.add(t(S.ALL_PLATFORMS) + "  ·  " + I18n.f(S.GAMES_COUNT, total), false, () -> runSeries(ps, ai));
        shelf.showMenu(m);
    }

    private void runSeries(List<Library.Platform> ps, Ai ai) {
        shelf.closeMenu();
        if (sorting) return;
        sorting = true;
        int total = 0;
        for (Library.Platform p : ps) total += Series.todo(p).size();
        int all = total;
        Toast.makeText(this, I18n.f(S.AI_SERIES_PROGRESS, 0, all), Toast.LENGTH_SHORT).show();
        Library startLib = lib;
        new Thread(() -> {
            int finished = seriesPass(ps, ai, 0, all, S.AI_SERIES_PROGRESS);
            String err = ai.error;
            main.post(() -> {
                sorting = false;
                Toast.makeText(this, I18n.f(S.AI_SERIES_DONE, finished) + (err != null ? "\n" + I18n.f(S.AI_FAILED, err) : ""), Toast.LENGTH_LONG).show();
                if (lib != startLib) load();
                else { if (shelf != null) shelf.refresh(); writeCatalog(); }
            });
        }, "series").start();
    }

    /** Runs in the background: the series of every game of {@code ps} not looked at yet; returns how many were done. */
    private int seriesPass(List<Library.Platform> ps, Ai ai, int base0, int all, S progress) {
        java.util.Set<String> known = Series.known(lib);
        int done = 0;
        for (Library.Platform p : ps) {
            for (java.util.Map.Entry<Library.Platform, List<Library.Game>> e : byPlatform(Series.todo(p)).entrySet()) {
                List<Library.Game> gs = e.getValue();
                int base = base0 + done;
                int n = Series.classify(ai, e.getKey(), gs, known, k -> main.post(() ->
                        Toast.makeText(this, I18n.f(progress, base + k, all), Toast.LENGTH_SHORT).show()));
                done += n;
                if (n < gs.size() && ai.error != null) return done;
            }
        }
        return done;
    }

    // ---- status (playing, want to play, done, dropped) and a 1-5 star rating ----

    private static final String[] STATUSES = {"playing", "wish", "done", "dropped"};

    private String restLabel() {
        int rest = prefs.getInt("restHours", 2);
        return t(S.REST_SETTING) + "  ·  " + (rest == 0 ? t(S.OFF) : I18n.f(S.REST_HOURS, rest));
    }

    private static String statusName(String s) {
        switch (s) {
            case "playing": return t(S.STATUS_PLAYING);
            case "wish": return t(S.STATUS_WISH);
            case "done": return t(S.STATUS_DONE);
            case "dropped": return t(S.STATUS_DROPPED);
            default: return t(S.STATUS_NONE);
        }
    }

    private static String stars(int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 1; i <= 5; i++) b.append(i <= n ? '★' : '☆');
        return b.toString();
    }

    /** "Playing · ★★★★☆" for the top screen, or null when nothing is set. */
    private String statusTag(Library.Game g) {
        String s = prefs.getString("status:" + g.key(), null);
        int r = prefs.getInt("rating:" + g.key(), 0);
        if (s == null && r == 0) return null;
        return (s != null ? statusName(s) : "") + (s != null && r > 0 ? " · " : "") + (r > 0 ? stars(r) : "");
    }

    @Override public String statusLine(Library.Game g) {
        String tag = statusTag(g);
        return tag != null ? tag : t(S.STATUS_NONE);
    }

    @Override public void onStatus(Library.Game g, ShelfView.Menu parent) {
        String cur = prefs.getString("status:" + g.key(), "");
        int rating = prefs.getInt("rating:" + g.key(), 0);
        ShelfView.Menu m = new ShelfView.Menu(t(S.STATUS), g.title);
        m.parent = parent;
        m.add(t(S.STATUS_NONE), cur.isEmpty(), () -> setStatus(g, null, -1));
        for (String s : STATUSES) m.add(statusName(s), s.equals(cur), () -> setStatus(g, s, -1));
        for (int i = 5; i >= 1; i--) {
            int r = i;
            m.add(stars(r), r == rating, () -> setStatus(g, cur.isEmpty() ? null : cur, r));
        }
        m.add(t(S.NO_RATING), rating == 0, () -> setStatus(g, cur.isEmpty() ? null : cur, 0));
        shelf.showMenu(m);
    }

    /** rating -1 keeps the rating. */
    private void setStatus(Library.Game g, String status, int rating) {
        SharedPreferences.Editor e = prefs.edit();
        if (status == null) e.remove("status:" + g.key()); else e.putString("status:" + g.key(), status);
        if (rating == 0) e.remove("rating:" + g.key()); else if (rating > 0) e.putInt("rating:" + g.key(), rating);
        e.apply();
        playedCache.clear();
        applyCustomFolders();
        if (shelf != null) {
            shelf.closeMenu();
            shelf.refresh();
            onFocus(shelf.selected());
        }
    }

    // ---- how to play: controls and basics written by the AI once, kept for next time ----

    @Override public void onWebGuide(Library.Game g, ShelfView.Menu parent) {
        String q = g.title + " " + t(S.GUIDE_WORD);
        String e = Uri.encode(q);
        boolean zh = I18n.index() <= 1;
        String[][] sites = zh
                ? new String[][]{{"哔哩哔哩", "https://search.bilibili.com/all?keyword=" + e}, {"百度", "https://www.baidu.com/s?wd=" + e},
                        {"Google", "https://www.google.com/search?q=" + e}}
                : new String[][]{{"YouTube", "https://www.youtube.com/results?search_query=" + e}, {"Google", "https://www.google.com/search?q=" + e},
                        {"GameFAQs", "https://gamefaqs.gamespot.com/search?game=" + Uri.encode(g.original != null ? g.original : g.title)}};
        ShelfView.Menu m = new ShelfView.Menu(t(S.WEB_GUIDE), q);
        m.parent = parent;
        for (String[] site : sites) m.add(site[0], false, () -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(site[1])).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                shelf.closeMenu();
            } catch (android.content.ActivityNotFoundException none) {
                Toast.makeText(this, t(S.NO_BROWSER), Toast.LENGTH_LONG).show();
            }
        });
        shelf.showMenu(m);
    }

    @Override public void onHowTo(Library.Game g) {
        String cached = prefs.getString("howto:" + g.key(), null);
        if (cached != null) { showHowTo(g, cached); return; }
        Ai ai = Ai.from(prefs);
        if (ai == null) { Toast.makeText(this, t(S.AI_NEEDED), Toast.LENGTH_LONG).show(); return; }
        if (shelf != null) shelf.closeMenu();
        Toast.makeText(this, t(S.THINKING), Toast.LENGTH_SHORT).show();
        String game = g.title + (g.original != null && !g.original.isEmpty() ? " (" + g.original + ")" : "") + ", " + platformName(g);
        String lang = I18n.name();
        new Thread(() -> {
            String a = ai.chat("You explain how to play a retro video game to someone starting it on a handheld emulator whose "
                    + "buttons follow the original console's layout. Write in " + lang + ", plain text without markdown, at most "
                    + "about 180 words: first the controls (which button does what, including confirm/cancel when they are swapped "
                    + "as in many Japanese releases), then the few rules or systems a newcomer must know. If unsure of a detail, "
                    + "leave it out.", "Game: " + game, 900);
            String err = ai.error;
            main.post(() -> {
                if (a == null) { Toast.makeText(this, I18n.f(S.AI_FAILED, err), Toast.LENGTH_LONG).show(); return; }
                String text = a.replace("**", "").replace("##", "").trim();
                prefs.edit().putString("howto:" + g.key(), text).apply();
                showHowTo(g, text);
            });
        }, "how-to").start();
    }

    private void showHowTo(Library.Game g, String text) {
        showTextDialog(t(S.HOW_TO) + " · " + g.title, text, t(S.REGENERATE), () -> {
            prefs.edit().remove("howto:" + g.key()).apply();
            onHowTo(g);
        });
    }

    // ---- the last picture of a played game (newest screenshot or save-state picture) on the top screen ----

    private final java.util.Map<String, File> lastShots = new java.util.HashMap<>();
    private Runnable shotLookup;

    private void lookUpLastShot(Library.Game g) {
        if (shotLookup != null) main.removeCallbacks(shotLookup);
        shotLookup = null;
        if (!prefs.getBoolean("lastShot", true) || prefs.getString("sessions:" + g.key(), "").isEmpty()) return;
        if (lastShots.containsKey(g.key())) { top.showLastShot(g, lastShots.get(g.key())); return; }
        shotLookup = () -> new Thread(() -> {
            List<File> shots = screenshots(g);
            File f = shots.isEmpty() ? null : shots.get(0);
            main.post(() -> {
                lastShots.put(g.key(), f);
                if (top != null) top.showLastShot(g, f);
            });
        }, "last-shot").start();
        main.postDelayed(shotLookup, 700);   // not while scrolling past
    }

    // ---- one game's saves: list, back up, restore ----

    @Override public void onSaves(Library.Game g, ShelfView.Menu parent) {
        Toast.makeText(this, t(S.WORKING), Toast.LENGTH_SHORT).show();
        File dir = Backups.folder(volumeRoots());
        new Thread(() -> {
            List<File> saves = Backups.gameSaves(g);
            main.post(() -> showSaves(g, saves, dir, parent));
        }, "saves").start();
    }

    private static String safeName(String s) {
        String t = s.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        return t.length() > 40 ? t.substring(0, 40) : t;
    }

    private void showSaves(Library.Game g, List<File> saves, File dir, ShelfView.Menu parent) {
        if (shelf == null) return;
        long total = 0;
        for (File f : saves) total += f.length();
        ShelfView.Menu m = new ShelfView.Menu(t(S.SAVES) + " · " + g.title,
                saves.isEmpty() ? t(S.SAVES_NONE) : I18n.f(S.SAVES_HINT, saves.size(), gb(total)));
        m.parent = parent;
        String prefix = "game-" + safeName(g.title);
        if (!saves.isEmpty()) m.add(t(S.SAVES_BACKUP), false, () -> runInBackground(() -> {
            Backups.backupFiles(dir, prefix, saves);
            return () -> Toast.makeText(this, I18n.f(S.SAVES_DONE, saves.size()), Toast.LENGTH_LONG).show();
        }));
        File[] zips = dir.listFiles((d, n) -> n.startsWith(prefix + "-") && n.endsWith(".zip"));
        if (zips != null) {
            java.util.Arrays.sort(zips, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag(I18n.code()));
            for (File z : zips) m.add(I18n.f(S.SAVES_RESTORE, df.format(new Date(z.lastModified()))), false, () -> {
                ShelfView.Menu sure = new ShelfView.Menu(t(S.SAVES_RESTORE_Q), z.getName());
                sure.parent = m;
                sure.add(t(S.GO), false, () -> runInBackground(() -> {
                    int n = Backups.restore(z);
                    return () -> Toast.makeText(this, I18n.f(S.SAVES_RESTORED, n), Toast.LENGTH_LONG).show();
                }));
                sure.add(t(S.CANCEL), false, () -> shelf.showMenu(m));
                shelf.showMenu(sure);
            });
        }
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.forLanguageTag(I18n.code()));
        for (File f : saves) m.add(f.getName() + "  ·  " + gb(f.length()) + "  ·  " + df.format(new Date(f.lastModified())), false, null);
        shelf.showMenu(m);
    }

    // ---- game notes ----

    @Override public String noteOf(Library.Game g) { return prefs.getString("note:" + g.key(), null); }

    private void setNote(Library.Game g, String s) {
        if (s == null || s.trim().isEmpty()) prefs.edit().remove("note:" + g.key()).apply();
        else prefs.edit().putString("note:" + g.key(), s.trim()).apply();
        if (shelf != null) {
            shelf.closeMenu();
            onFocus(shelf.selected());
        }
    }

    // ---- one game's play history ----

    /** A game's play time per day ("yyyyMMdd" → ms), from "gday:<key>". */
    private java.util.TreeMap<String, Long> gameDays(String key) {
        java.util.TreeMap<String, Long> m = new java.util.TreeMap<>();
        for (String kv : prefs.getString("gday:" + key, "").split(",")) {
            int e = kv.indexOf('=');
            if (e == 8) try { m.put(kv.substring(0, 8), Long.parseLong(kv.substring(9))); } catch (NumberFormatException ignored) { }
        }
        return m;
    }

    private static String joinDays(java.util.TreeMap<String, Long> m) {
        StringBuilder b = new StringBuilder();
        for (java.util.Map.Entry<String, Long> e : m.entrySet()) b.append(b.length() == 0 ? "" : ",").append(e.getKey()).append('=').append(e.getValue());
        return b.toString();
    }

    @Override public String playLine(Library.Game g) {
        long ms = prefs.getLong("time:" + g.key(), 0);
        return ms <= 0 ? t(S.NOT_PLAYED) : StatsView.span(ms);
    }

    private StatsView.Stats collectGameStats(Library.Game g) {
        String key = g.key();
        StatsView.Stats s = new StatsView.Stats();
        s.game = g;
        s.total = prefs.getLong("time:" + key, 0);
        java.text.SimpleDateFormat ymd = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        java.util.TreeMap<String, Long> days = gameDays(key);
        java.util.Set<String> recorded = new java.util.HashSet<>(days.keySet());
        int sessions = 0;
        for (String x : prefs.getString("sessions:" + key, "").split(",")) {
            int d = x.indexOf('-'), e = x.indexOf('~');
            if (d <= 0) continue;
            try {
                long a = Long.parseLong(x.substring(0, d)), b = Long.parseLong(x.substring(d + 1, e < 0 ? x.length() : e));
                long spent = e < 0 ? Math.max(0, Math.min(b - a, MAX_SESSION)) : Long.parseLong(x.substring(e + 1));
                sessions++;
                s.longest = Math.max(s.longest, spent);
                // sessions from before the day record existed still show up in the chart
                if (e < 0) { String dk = ymd.format(new Date(b)); if (!recorded.contains(dk)) days.merge(dk, spent, Long::sum); }
            } catch (NumberFormatException ignored) { }
        }
        s.plays = prefs.getInt("plays:" + key, sessions);
        java.util.Calendar cal = java.util.Calendar.getInstance();
        java.text.SimpleDateFormat label = new java.text.SimpleDateFormat("M/d", Locale.ROOT);
        cal.add(java.util.Calendar.DAY_OF_YEAR, -29);
        for (int i = 0; i < 30; i++) {
            Long v = days.get(ymd.format(cal.getTime()));
            s.month[i] = v == null ? 0 : v;
            s.monthLabels[i] = label.format(cal.getTime());
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }
        long last = prefs.getLong("last:" + key, 0);
        s.last = last == 0 ? t(S.NOT_PLAYED) : android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(last));
        return s;
    }

    @Override public void onPlayHistory(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        top.showStats(collectGameStats(g));
        ShelfView.Menu m = new ShelfView.Menu(t(S.PLAY_HISTORY), g.title);
        m.parent = parent;
        // B: the game menu again (with fresh numbers), and the game back on the upper screen
        m.onBack = () -> {
            if (parent != null && parent.reopen != null) parent.reopen.run(); else shelf.closeMenu();
            onFocus(g);
        };
        String key = g.key();
        boolean any = prefs.getLong("time:" + key, 0) > 0 || !prefs.getString("sessions:" + key, "").isEmpty();
        if (!any) m.add(t(S.NO_PLAY_YET), false, null);
        else m.add(t(S.CLEAR_PLAY_HISTORY), false, () -> {
            ShelfView.Menu c = new ShelfView.Menu(t(S.CLEAR_PLAY_SURE), g.title);
            c.parent = m;
            c.add(t(S.CANCEL), false, () -> shelf.showMenu(m));
            c.add(t(S.CLEAR_PLAY_HISTORY), false, () -> {
                clearPlay(g);
                Toast.makeText(this, t(S.PLAY_CLEARED), Toast.LENGTH_SHORT).show();
                onPlayHistory(g, parent);
            });
            shelf.showMenu(c);
        });
        shelf.showMenu(m);
    }

    /** Removes a game's play time, sessions and day record; its share of the daily totals goes with it. */
    private void clearPlay(Library.Game g) {
        String k = g.key();
        java.util.TreeMap<String, Long> days = gameDays(k);
        prefs.edit().remove("time:" + k).remove("last:" + k).remove("sessions:" + k).remove("gday:" + k).remove("plays:" + k).apply();
        File files = getFilesDir();
        java.util.Map<String, Library.Game> byKey = lib != null ? lib.byKey : null;
        PlayLog.later(() -> {
            PlayLog.backfill(files, prefs, byKey);
            // per day the larger of what the game's own record and its logged sessions say
            java.text.SimpleDateFormat ymd = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT);
            java.util.Map<String, Long> logged = new java.util.HashMap<>();
            for (PlayLog.Entry x : PlayLog.read(files)) if (x.key.equals(k)) logged.merge(ymd.format(new Date(x.end)), x.spent, Long::sum);
            for (java.util.Map.Entry<String, Long> d : logged.entrySet()) days.merge(d.getKey(), d.getValue(), Math::max);
            SharedPreferences.Editor e = prefs.edit();
            for (java.util.Map.Entry<String, Long> d : days.entrySet()) {
                long v = prefs.getLong("day:" + d.getKey(), 0) - d.getValue();
                if (v > 0) e.putLong("day:" + d.getKey(), v); else e.remove("day:" + d.getKey());
            }
            e.apply();
            PlayLog.remove(files, k);
        });
        lastShots.remove(k);
        playedCache.clear();
        applyCustomFolders();
        // and out of Recently played
        List<String> rk = new ArrayList<>();
        for (String x : prefs.getString("recent", "").split("\n")) if (!x.isEmpty() && !x.equals(k)) rk.add(x);
        prefs.edit().putString("recent", String.join("\n", rk)).apply();
        if (shelf != null) shelf.setRecent(recentGames());
    }

    // ---- the game library in a browser ----

    private String libraryPage;

    private final WebLibrary.Host webHost = new WebLibrary.Host() {
        @Override public Library library() { return lib; }

        @Override public SharedPreferences prefs() { return prefs; }

        @Override public boolean onMain(Runnable r) {
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) { r.run(); return true; }
            java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            main.post(() -> { try { r.run(); } finally { done.countDown(); } });
            try { return done.await(10, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException e) { return false; }
        }

        @Override public void pictureChanged(Library.Game g, File dir) {
            main.post(() -> icons.forget(g, dir));
        }

        @Override public void changed(boolean rescan) {
            main.post(() -> {
                playedCache.clear();
                applyCustomFolders();
                if (shelf != null) { shelf.refresh(); if (shelfState.menu == null) onFocus(shelf.selected()); }
                if (rescan) { quietScan = true; load(); }
            });
        }

        @Override public File mediaDir(Library.Game g) { return ownMediaDir(g); }

        @Override public File cacheDir() { return getCacheDir(); }

        @Override public String statusName(String id) { return MainActivity.this.statusName(id); }

        @Override public byte[] asset(String path) {
            try (java.io.InputStream in = Theme.bundled(path)) { return readAll(in); } catch (IOException e) { return null; }
        }

        @Override public String pageHtml() {
            if (libraryPage == null) {
                try (java.io.InputStream in = getAssets().open("web/library.html")) {
                    libraryPage = new String(readAll(in), java.nio.charset.StandardCharsets.UTF_8);
                } catch (IOException e) {
                    return "<!doctype html><title>Duo Library</title><p>library page missing</p>";
                }
            }
            return libraryPage;
        }
    };

    private static byte[] readAll(java.io.InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[64 * 1024];
        int r;
        while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        return out.toByteArray();
    }

    // ---- monthly and yearly play reports ----

    /** A row that opens a smaller menu, marked like the doors on the lower screen. */
    private static String door(String label) { return label + "  ›"; }

    /** Builds a report in the background, then shows its first page on the upper screen with the pages below. */
    private void showReport(int year, int month, ShelfView.Menu parent, int page) {
        if (shelf == null) return;
        java.util.Map<String, Library.Game> byKey = lib != null ? lib.byKey : null;
        File files = getFilesDir();
        runInBackground(() -> {
            PlayLog.backfill(files, prefs, byKey);
            PlayReport rep = PlayReport.build(prefs, PlayLog.read(files), byKey, year, month);
            return () -> { if (shelf != null && shelfState.menu == parent) openReport(rep, parent, page); };
        });
    }

    private void openReport(PlayReport rep, ShelfView.Menu parent, int page) {
        if (shelf == null) return;
        StatsView.Stats s = new StatsView.Stats();
        s.report = rep;
        s.page = page;
        top.showStats(s);
        ShelfView.Menu m = new ShelfView.Menu(rep.title, t(rep.isYear() ? S.REPORT_YEAR : S.REPORT_MONTH));
        m.parent = parent;
        // B: back to the report list, and the statistics page back on the upper screen
        boolean fromTile = shelf.selected() == ShelfView.STATS;
        m.onBack = () -> { shelf.showMenu(parent); if (fromTile) top.showStats(collectStats()); else onFocus(shelf.selected()); };
        for (int i = 0; i < ReportPainter.PAGES; i++) {
            int pg = i;
            m.add(ReportPainter.pageName(i), false, () -> { s.page = pg; top.showStats(s); }).hint(t(S.H_REPORT_PAGE));
        }
        m.add(t(S.REPORT_SAVE), false, () -> saveReportPicture(rep)).hint(t(S.H_REPORT_SAVE));
        // moving the cursor turns the page
        m.onSelect = i -> { if (i < ReportPainter.PAGES) { s.page = i; top.showStats(s); } };
        m.sel = Math.max(0, Math.min(page, ReportPainter.PAGES - 1));
        shelf.showMenu(m);
    }

    /** All pages as one picture in Pictures/DuoLauncher, where the gallery and other apps find it. */
    private void saveReportPicture(PlayReport rep) {
        Toast.makeText(this, t(S.REPORT_SAVING), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String msg;
            try {
                Bitmap b = ReportPainter.picture(rep, g -> icons.tileNow(g), 0.6f);
                File dir = new File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES), "DuoLauncher");
                dir.mkdirs();
                String name = "report-" + rep.year + (rep.isYear() ? "" : String.format(Locale.ROOT, "-%02d", rep.month + 1)) + ".png";
                File f = new File(dir, name);
                try (java.io.OutputStream o = new java.io.FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
                b.recycle();
                android.media.MediaScannerConnection.scanFile(this, new String[]{f.getAbsolutePath()}, new String[]{"image/png"}, null);
                msg = I18n.f(S.REPORT_SAVED, "Pictures/DuoLauncher/" + name);
            } catch (Exception | OutOfMemoryError e) {
                msg = t(S.REPORT_SAVE_FAILED);
            }
            String m = msg;
            main.post(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show());
        }, "report-picture").start();
    }

    /** Every month and year with play, newest first. */
    private void showReportPicker(ShelfView.Menu parent) {
        if (shelf == null) return;
        boolean mo = prefs.getBoolean("report.month", true), yr = prefs.getBoolean("report.year", true);
        Locale loc = Locale.forLanguageTag(I18n.code());
        ShelfView.Menu m = new ShelfView.Menu(t(S.REPORT_EARLIER), null);
        m.parent = parent;
        for (int[] pr : PlayReport.periods(prefs)) {
            if (pr[1] < 0 ? !yr : !mo) continue;
            String label = pr[1] < 0 ? t(S.REPORT_YEAR) + "  ·  " + PlayReport.title(loc, pr[0], -1) : "      " + PlayReport.title(loc, pr[0], pr[1]);
            m.add(label, false, () -> showReport(pr[0], pr[1], m, 0));
        }
        if (m.labels.isEmpty()) m.add(t(S.NO_PLAY_YET), false, null);
        shelf.showMenu(m);
    }

    /** Settings → Playing → Play reports: which reports, the reminder, and opening one. */
    private void showReportSettings(int sel) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.REPORTS), null);
        m.parent = settingsPage;
        m.onBack = () -> { shelf.closeMenu(); onSettings(); };
        String[][] keys = {{"report.month", t(S.REPORT_MONTHLY), t(S.H_REPORT_MONTHLY)}, {"report.year", t(S.REPORT_YEARLY), t(S.H_REPORT_YEARLY)},
                {"report.remind", t(S.REPORT_REMIND), t(S.H_REPORT_REMIND)}};
        for (String[] k : keys) {
            int row = m.labels.size();
            boolean on = prefs.getBoolean(k[0], true);
            m.toggle(k[1], on, () -> { prefs.edit().putBoolean(k[0], !on).apply(); showReportSettings(row); }).hint(k[2]);
        }
        m.add(t(S.REPORT_OPEN), false, () -> showReportPicker(m)).hint(t(S.H_REPORT_OPEN));
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** Once per month (and once per year in January): last month's report is ready, if it has anything in it. */
    private void maybeReportReady() {
        if (shelf == null || shelfState.menu != null || !prefs.getBoolean("report.remind", true)) return;
        java.util.Calendar prev = java.util.Calendar.getInstance();
        prev.add(java.util.Calendar.MONTH, -1);
        int y = prev.get(java.util.Calendar.YEAR), mo = prev.get(java.util.Calendar.MONTH);
        Locale loc = Locale.forLanguageTag(I18n.code());
        String tile = ShelfView.toolName("stats", t(S.STATS));
        boolean newYear = mo == 11;
        String seen = "report.seen." + y + String.format(Locale.ROOT, "%02d", mo + 1);
        if (prefs.getBoolean(seen, false)) return;
        boolean mOn = prefs.getBoolean("report.month", true), yOn = prefs.getBoolean("report.year", true);
        if (!mOn && !yOn) return;
        // only for a month (or, in January, a year) with play in it
        String monthKey = "day:" + y + String.format(Locale.ROOT, "%02d", mo + 1), yearKey = "day:" + y;
        boolean monthAny = false, yearAny = false;
        for (java.util.Map.Entry<String, ?> kv : prefs.getAll().entrySet()) {
            if (!(kv.getValue() instanceof Long) || (Long) kv.getValue() <= 0) continue;
            if (kv.getKey().startsWith(monthKey)) monthAny = true;
            if (kv.getKey().startsWith(yearKey)) yearAny = true;
        }
        prefs.edit().putBoolean(seen, true).apply();
        String what = newYear && yOn && yearAny ? PlayReport.title(loc, y, -1) : mOn && monthAny ? PlayReport.title(loc, y, mo) : null;
        if (what != null) shelf.showTip(I18n.f(S.REPORT_READY, what, tile));
    }

    @Override public void onNote(Library.Game g, ShelfView.Menu parent) {
        String cur = noteOf(g);
        ShelfView.Menu m = new ShelfView.Menu(t(S.NOTE), cur != null ? cur : t(S.NOTE_HINT));
        m.parent = parent;
        m.add(t(S.WRITE_NOTE), false, () -> askText(t(S.NOTE), cur != null ? cur : "", s -> setNote(g, s)));
        m.add(t(S.SPEAK_NOTE), false, () -> { shelf.closeMenu(); listen(s -> setNote(g, s)); });
        if (cur != null) m.add(t(S.DELETE_NOTE), false, () -> setNote(g, null));
        shelf.showMenu(m);
    }

    // ---- asking the AI about a game ----

    @Override public void onAskAi(Library.Game g, ShelfView.Menu parent) {
        if (Ai.from(prefs) == null) { Toast.makeText(this, t(S.AI_NEEDED), Toast.LENGTH_LONG).show(); return; }
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.ASK_AI), g.title);
        m.parent = parent;
        m.add(t(S.ASK_TYPE), false, () -> askText(t(S.ASK_AI), "", q -> askAi(g, q)));
        m.add(t(S.ASK_SPEAK), false, () -> { shelf.closeMenu(); listen(q -> askAi(g, q)); });
        shelf.showMenu(m);
    }

    private static String platformName(Library.Game g) {
        return Library.platformTitle(g.platform.system.isEmpty() ? g.platform.name : g.platform.system);
    }

    private void askAi(Library.Game g, String q) {
        Ai ai = Ai.from(prefs);
        if (ai == null) return;
        if (shelf != null) shelf.closeMenu();
        Toast.makeText(this, t(S.THINKING), Toast.LENGTH_SHORT).show();
        String game = g.title + (g.original != null && !g.original.isEmpty() ? " (" + g.original + ")" : "") + ", " + platformName(g);
        new Thread(() -> {
            String a = ai.chat("You help someone playing a retro video game on a handheld. Answer the question about the game in the "
                    + "language the question is written in, short and practical (at most about 150 words, plain text, no markdown). "
                    + "If you are not sure about a specific detail, say so rather than guessing.", "Game: " + game + "\nQuestion: " + q, 700);
            String err = ai.error;
            main.post(() -> showAnswer(g, q, a != null ? a.replace("**", "").replace("##", "").trim() : I18n.f(S.AI_FAILED, err)));
        }, "ask-ai").start();
    }

    private void showAnswer(Library.Game g, String q, String a) {
        showTextDialog(q, a, t(S.ASK_AGAIN), () -> onAskAi(g, null));
    }

    /**
     * A text from the AI on the top screen, made for the gamepad: A or B closes it, Y does {@code onY}, up and down
     * scroll a long text. (A dialog's own buttons would need the d-pad to reach, and B would not close it.)
     */
    private void showTextDialog(String title, String text, String yLabel, Runnable onY) {
        int theme = Palette.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        AlertDialog.Builder b = new AlertDialog.Builder(this, theme).setTitle(title).setMessage(text)
                .setPositiveButton("A · " + t(S.ASK_CLOSE), null);
        if (onY != null) b.setNeutralButton("Y · " + yLabel, (x, w) -> onY.run());
        AlertDialog d = b.create();
        d.setOnKeyListener((di, code, e) -> {
            int k = remap(code);
            boolean ours = k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_BUTTON_B || k == KeyEvent.KEYCODE_BUTTON_Y
                    || k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN;
            if (!ours) return false;
            if (e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() > 0 && k != KeyEvent.KEYCODE_DPAD_UP && k != KeyEvent.KEYCODE_DPAD_DOWN) return true;
            if (k == KeyEvent.KEYCODE_BUTTON_Y) {
                if (onY == null) return true;
                di.dismiss();
                onY.run();
            } else if (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN) {
                android.view.View v = d.findViewById(android.R.id.message);
                while (v != null && !(v instanceof android.widget.ScrollView)) v = v.getParent() instanceof android.view.View ? (android.view.View) v.getParent() : null;
                if (v != null) ((android.widget.ScrollView) v).smoothScrollBy(0, (k == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1) * v.getHeight() / 2);
            } else {
                di.dismiss();
            }
            return true;
        });
        d.show();
    }

    // ---- AI: what to play today ----

    private void aiPick() {
        Ai ai = Ai.from(prefs);
        if (ai == null) { Toast.makeText(this, t(S.AI_NEEDED), Toast.LENGTH_LONG).show(); return; }
        if (lib == null) return;
        if (shelf != null) shelf.closeMenu();
        Toast.makeText(this, t(S.THINKING), Toast.LENGTH_LONG).show();
        List<Library.Game> all = new ArrayList<>();
        for (Library.Game g : lib.byKey.values()) if (g.pkg == null && g.path != null) all.add(g);
        List<Library.Game> most = new ArrayList<>(all);
        most.sort((a, b) -> Long.compare(prefs.getLong("time:" + b.key(), 0), prefs.getLong("time:" + a.key(), 0)));
        StringBuilder sb = new StringBuilder("Most played:\n");
        for (int i = 0; i < Math.min(15, most.size()); i++) {
            Library.Game g = most.get(i);
            long min = prefs.getLong("time:" + g.key(), 0) / 60_000;
            if (min < 1) break;
            sb.append(g.title).append(" (").append(platformName(g)).append(", ").append(min).append(" min)\n");
        }
        sb.append("\nLibrary (index|title|platform|genre|minutes played):\n");
        for (int i = 0; i < all.size(); i++) {
            Library.Game g = all.get(i);
            sb.append(i).append('|').append(g.title).append('|').append(platformName(g)).append('|')
                    .append(g.genre == null ? "" : g.genre).append('|').append(prefs.getLong("time:" + g.key(), 0) / 60_000).append('\n');
        }
        String lang = I18n.name();
        new Thread(() -> {
            String a = ai.chat("You recommend what to play next from the user's own game library. Judge their taste from the most "
                    + "played games. Pick 6 games from the library that they have played little or not at all: varied in platform "
                    + "and genre, well regarded, good on a handheld. Answer only with a JSON array of objects {\"i\": index, "
                    + "\"why\": one short sentence in " + lang + "}.", sb.toString(), 900);
            List<Library.Game> picks = new ArrayList<>();
            java.util.Map<Library.Game, String> whys = new java.util.HashMap<>();
            if (a != null) {
                int x = a.indexOf('['), y = a.lastIndexOf(']');
                try {
                    org.json.JSONArray arr = new org.json.JSONArray(a.substring(x, y + 1));
                    for (int j = 0; j < arr.length(); j++) {
                        org.json.JSONObject o = arr.getJSONObject(j);
                        int i = o.optInt("i", -1);
                        if (i < 0 || i >= all.size() || picks.contains(all.get(i))) continue;
                        picks.add(all.get(i));
                        whys.put(all.get(i), o.optString("why", ""));
                    }
                } catch (Exception ignored) {
                }
            }
            String err = ai.error;
            main.post(() -> {
                if (picks.isEmpty()) {
                    Toast.makeText(this, I18n.f(S.AI_FAILED, err != null ? err : "unexpected answer"), Toast.LENGTH_LONG).show();
                    return;
                }
                TopView.extra.clear();
                TopView.extra.putAll(whys);
                searchText = "";
                searchGenre = null;
                if (shelf != null) shelf.showResults(t(S.AI_PICK), picks);
            });
        }, "ai-pick").start();
    }

    /** The library as DuoLauncher/catalog.tsv, written in the background. */
    private void writeCatalog() {
        Library l = lib;
        if (l == null) return;
        new Thread(() -> GameDb.writeCatalog(l, prefs), "catalog").start();
    }

    // ---- talking with the AI about what to play: say or type what you feel like, then narrow it down ----

    private void startChat() {
        openChat();
    }

    // ---- storage: what takes the space, and deleting games ----

    private final java.util.Map<Library.Game, Long> sizes = new java.util.HashMap<>();

    private static long sizeOf(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long s = 0;
        File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) s += sizeOf(x);
        return s;
    }

    /** Every file of a game: the file itself, its other discs, and what a .cue or .m3u names next to it. */
    private static List<File> gameFiles(Library.Game g) {
        java.util.LinkedHashSet<File> out = new java.util.LinkedHashSet<>();
        List<File> todo = new ArrayList<>();
        todo.add(g.path);
        // further discs are named relative to the game list's folder, not the first disc's
        for (String d : g.discs) todo.add(new File(g.dir != null ? g.dir : g.path.getParentFile(), d));
        for (int i = 0; i < todo.size() && i < 64; i++) {
            File f = todo.get(i);
            if (!out.add(f) || !f.isFile()) continue;
            String n = f.getName().toLowerCase(java.util.Locale.ROOT);
            if (!n.endsWith(".cue") && !n.endsWith(".m3u")) continue;
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), java.nio.charset.StandardCharsets.UTF_8))) {
                for (String line; (line = r.readLine()) != null; ) {
                    String t = line.trim(), name = null;
                    if (n.endsWith(".m3u")) { if (!t.isEmpty() && !t.startsWith("#")) name = t; }
                    else if (t.regionMatches(true, 0, "FILE", 0, 4)) {
                        int a = t.indexOf('"'), b = t.lastIndexOf('"');
                        name = a >= 0 && b > a ? t.substring(a + 1, b) : t.substring(4).trim().replaceAll("\\s+\\S+$", "");
                    }
                    if (name == null || name.contains("..")) continue;
                    File c = new File(f.getParentFile(), name.replace('\\', '/'));
                    if (c.getParentFile() != null && c.getParentFile().getAbsolutePath().equals(f.getParentFile().getAbsolutePath())) todo.add(c);
                }
            } catch (IOException ignored) {
            }
        }
        return new ArrayList<>(out);
    }

    private static long gameSize(Library.Game g) {
        long s = 0;
        for (File f : gameFiles(g)) s += sizeOf(f);
        return s;
    }

    static String gb(long b) {
        return b >= 1L << 30 ? String.format(java.util.Locale.ROOT, "%.1f GB", b / (double) (1L << 30))
                : String.format(java.util.Locale.ROOT, "%d MB", Math.max(1, b >> 20));
    }

    private static String volumeOf(File f) {
        String path = f.getAbsolutePath();
        if (path.startsWith("/storage/emulated/0/")) return "/storage/emulated/0";
        if (path.startsWith("/storage/")) {
            int s = path.indexOf('/', 9);
            return s < 0 ? path : path.substring(0, s);
        }
        return f.getParentFile().getAbsolutePath();
    }

    /** Installed 3DS titles live in the emulator's own folders: shown, but not deleted from here. */
    static boolean deletable(Library.Game g) {
        return g.pkg == null && g.path != null && g.treeDir == null && !g.path.getName().endsWith(".app");
    }

    private void showStorage() {
        if (lib == null) return;
        Toast.makeText(this, t(S.COUNTING), Toast.LENGTH_SHORT).show();
        List<Library.Game> gs = new ArrayList<>();
        for (Library.Game g : lib.byKey.values()) if (g.pkg == null && g.path != null) gs.add(g);
        new Thread(() -> {
            java.util.Map<Library.Game, Long> m = new java.util.HashMap<>();
            for (Library.Game g : gs) m.put(g, gameSize(g));
            main.post(() -> {
                sizes.clear();
                sizes.putAll(m);
                showStorageMenu();
            });
        }, "sizes").start();
    }

    private void showStorageMenu() {
        if (shelf == null) return;
        java.util.Set<String> vols = new java.util.LinkedHashSet<>();
        for (Library.Game g : sizes.keySet()) vols.add(volumeOf(g.path));
        StringBuilder hint = new StringBuilder();
        for (String v : vols) {
            try {
                android.os.StatFs fs = new android.os.StatFs(v);
                if (hint.length() > 0) hint.append("  ·  ");
                hint.append(I18n.f(S.STORAGE_FREE, v.startsWith("/storage/emulated") ? t(S.INTERNAL_STORAGE) : t(S.CARD_STORAGE),
                        gb(fs.getAvailableBytes()), gb(fs.getTotalBytes())));
            } catch (Exception ignored) {
            }
        }
        ShelfView.Menu m = new ShelfView.Menu(t(S.STORAGE), hint.toString());
        m.parent = shelfState.menu;
        List<Library.Game> unplayed = new ArrayList<>();
        for (Library.Game g : sizes.keySet()) if (playedLine(g) == null) unplayed.add(g);
        unplayed.sort((a, b) -> Long.compare(sizes.get(b), sizes.get(a)));
        if (unplayed.size() > 40) unplayed.subList(40, unplayed.size()).clear();
        m.add(t(S.BIG_UNPLAYED), false, () -> showSizeList(t(S.BIG_UNPLAYED), unplayed, m));
        List<Library.Platform> ps = new ArrayList<>();
        java.util.Map<Library.Platform, Long> totals = new java.util.HashMap<>();
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || shelf.isPseudo(p)) continue;
            long s = 0;
            for (Library.Game g : p.games) s += sizes.getOrDefault(g, 0L);
            if (s == 0) continue;
            ps.add(p);
            totals.put(p, s);
        }
        ps.sort((a, b) -> Long.compare(totals.get(b), totals.get(a)));
        for (Library.Platform p : ps) {
            List<Library.Game> gs = new ArrayList<>();
            for (Library.Game g : p.games) if (sizes.containsKey(g)) gs.add(g);
            gs.sort((a, b) -> Long.compare(sizes.get(b), sizes.get(a)));
            m.add(p.title() + "  ·  " + gb(totals.get(p)) + "  ·  " + I18n.f(S.GAMES_COUNT, gs.size()), false, () -> showSizeList(p.title(), gs, m));
        }
        shelf.showMenu(m);
    }

    private void showSizeList(String title, List<Library.Game> gs, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(title, null);
        m.parent = parent;
        if (gs.isEmpty()) m.add(t(S.NONE_FOUND), false, null);
        for (Library.Game g : gs) {
            String played = playedLine(g);
            m.add(g.title + "  ·  " + gb(sizes.getOrDefault(g, 0L)) + "  ·  " + (played == null ? t(S.NOT_PLAYED) : played), false,
                    deletable(g) ? () -> confirmDeleteGame(g, gs, title, m) : null);
        }
        shelf.showMenu(m);
    }

    private void confirmDeleteGame(Library.Game g, List<Library.Game> list, String title, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.DELETE_GAME_Q, g.title), I18n.f(S.DELETE_GAME_HINT, gb(sizes.getOrDefault(g, 0L))));
        m.parent = parent;
        m.add(t(S.DELETE_GAME), false, () -> {
            shelf.closeMenu();
            new Thread(() -> {
                boolean ok = true;
                for (File f : gameFiles(g)) ok &= deleteTree(f);
                boolean done = ok;
                main.post(() -> {
                    Toast.makeText(this, done ? I18n.f(S.GAME_DELETED, g.title) : t(S.DELETE_FAILED), Toast.LENGTH_SHORT).show();
                    sizes.remove(g);
                    list.remove(g);
                    if (shelf != null) showSizeList(title, list, parent.parent);
                    load();
                });
            }, "delete").start();
        });
        m.add(t(S.CANCEL), false, () -> shelf.showMenu(parent));
        shelf.showMenu(m);
    }

    private static boolean deleteTree(File f) {
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) for (File x : fs) deleteTree(x);
        }
        return f.delete() || !f.exists();
    }

    // ---- speech: hold L while the keyboard is open, or after choosing to speak ----

    private Voice voice;
    /** Where the next spoken words go when the keyboard is not open. */
    private java.util.function.Consumer<String> voiceTo;
    private long voiceToAt;

    private boolean voiceReady() {
        if (AiImage.from(prefs) == null) { Toast.makeText(this, t(S.VOICE_NEEDS_KEY), Toast.LENGTH_LONG).show(); return false; }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 7);
            Toast.makeText(this, t(S.MIC_PERMISSION), Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    private void listen(java.util.function.Consumer<String> to) {
        if (!voiceReady()) return;
        voiceTo = to;
        voiceToAt = SystemClock.uptimeMillis();
        Toast.makeText(this, t(S.HOLD_L), Toast.LENGTH_LONG).show();
    }

    private void startVoice() {
        if (voice != null || !voiceReady()) return;
        Voice v = new Voice();
        if (!v.start()) { Toast.makeText(this, I18n.f(S.VOICE_FAILED, String.valueOf(v.error)), Toast.LENGTH_LONG).show(); return; }
        voice = v;
        String msg = t(holdCode == KeyEvent.KEYCODE_BUTTON_R1 ? S.R_LISTENING : S.LISTENING);
        if (kb != null) kb.setStatus(msg);
        else Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void stopVoice() {
        Voice v = voice;
        if (v == null) return;
        voice = null;
        byte[] wav = v.stop();
        if (wav == null) {
            if (kb != null) kb.setStatus(null);
            if (chat != null) chat.setStatus(null);
            return;
        }
        if (kb != null) kb.setStatus(t(S.TRANSCRIBING));
        else Toast.makeText(this, t(S.TRANSCRIBING), Toast.LENGTH_SHORT).show();
        AiImage ai = AiImage.from(prefs);
        PadKeyboard forKb = kb;
        java.util.function.Consumer<String> to = voiceTo;
        new Thread(() -> {
            String heard = v.transcribe(ai, wav);
            String text = heard == null ? null : heard.replaceAll("[。．.！!？?，,、\\s]+$", "");
            main.post(() -> {
                if (text == null || text.isEmpty()) {
                    if (kb != null) kb.setStatus(null);
                    if (chat != null) chat.setStatus(null);   // no "transcribing…" left behind in the chat
                    Toast.makeText(this, I18n.f(S.VOICE_FAILED, String.valueOf(v.error)), Toast.LENGTH_LONG).show();
                    return;
                }
                if (forKb != null && kb == forKb) kb.insert(text);
                else if (to != null && voiceTo == to) {
                    voiceTo = null;
                    to.accept(text);
                }
            });
        }, "voice").start();
    }

    // ---- merging console folders ----

    private static boolean mergeable(Library.Platform p) {
        return !p.isCustom() && !p.system.equals("ANDROID") && !p.system.equals("APPS") && !p.system.equals("SHORTCUTS") && !p.system.equals("GENRE");
    }

    /**
     * Shows a console folder inside another one: the user's choice ("merge:" + name = target name), and two folders of
     * the same name found in different places. The games keep their own platform for launching and the launcher's files.
     */
    /** Puts merged folders back on their own (their games are taken out of the folder they were shown in). */
    private void unmerge() {
        for (int i = 0; i < lib.platforms.size(); i++) {
            Library.Platform p = lib.platforms.get(i);
            if (p.mergedFrom.isEmpty()) continue;
            p.games.removeIf(g -> g.platform != p);
            lib.platforms.addAll(i + 1, p.mergedFrom);
            p.mergedFrom.clear();
        }
    }

    /** The folder a merge chain ends in (A → B → C gives C), or null. */
    private String mergeTarget(String name) {
        String to = prefs.getString("merge:" + name, null);
        for (int hops = 0; to != null && hops < 8; hops++) {
            String next = prefs.getString("merge:" + to, null);
            if (next == null || next.equals(name)) break;
            to = next;
        }
        return to == null || to.equals(name) ? null : to;
    }

    private void applyMerges() {
        if (lib == null) return;
        unmerge();
        java.text.Collator col = java.text.Collator.getInstance(java.util.Locale.forLanguageTag(I18n.code()));
        for (Library.Platform p : new ArrayList<>(lib.platforms)) {
            if (!mergeable(p) || !lib.platforms.contains(p)) continue;
            String to = mergeTarget(p.name);
            Library.Platform target = null;
            for (Library.Platform q : lib.platforms) {
                if (q == p || !mergeable(q)) continue;
                if (to != null ? q.name.equals(to) : q.name.equalsIgnoreCase(p.name) && lib.platforms.indexOf(q) < lib.platforms.indexOf(p)) {
                    target = q;
                    break;
                }
            }
            if (target == null) continue;
            target.games.addAll(p.games);
            target.games.sort((a, b) -> col.compare(a.title, b.title));
            target.mergedFrom.add(p);
            lib.platforms.remove(p);
        }
    }

    private void remerge() {
        applyHiddenGames();
        shelfState.current = null;
        if (shelf != null) shelf.setLibrary(lib, recentGames());
    }

    /** The folder a platform's games are in, or null (installed apps, several folders). */
    private static File folderOf(Library.Platform p) {
        File d = null;
        for (Library.Game g : p.games) {
            if (g.dir == null || g.pkg != null) return null;
            if (d == null) d = g.dir; else if (!d.equals(g.dir)) return null;
        }
        return d;
    }

    @Override public boolean canPickFolderSystem(Library.Platform p) { return !p.isCustom() && folderOf(p) != null; }

    /** "This folder is …": the player tells the launcher which platform a folder holds; a rescan follows. */
    @Override public void onPickFolderSystem(Library.Platform p, ShelfView.Menu parent) {
        File dir = folderOf(p);
        if (shelf == null || dir == null) return;
        String key = Library.folderKey(dir.getName());
        String cur = Library.userFolders.get(key);
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.FOLDER_SYSTEM_OF, dir.getName()), t(S.H_FOLDER_SYSTEM));
        m.parent = parent;
        m.add(t(S.FOLDER_SYSTEM_AUTO), cur == null, () -> { forgetAfterScan = p.name; setFolderSystem(key, null); });
        for (String[] c : Library.systemChoices()) m.add(c[1], c[0].equals(cur), () -> { forgetAfterScan = p.name; setFolderSystem(key, c[0]); });
        if (cur != null) {
            int at = 1;
            List<String[]> all = Library.systemChoices();
            for (int i = 0; i < all.size(); i++) if (all.get(i)[0].equals(cur)) at = i + 1;
            m.sel = at;
        }
        shelf.showMenu(m);
    }

    /** A folder whose platform the player just set: its pictures are looked up again once the new scan is in. */
    private String forgetAfterScan;

    private void setFolderSystem(String key, String sys) {
        Map<String, String> own = new HashMap<>(Library.userFolders);
        if (sys == null) own.remove(key); else own.put(key, sys);
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : own.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        prefs.edit().putString("folderSys", b.toString()).apply();
        Library.userFolders = own;
        shelf.closeMenu();
        Toast.makeText(this, t(S.FOLDER_SYSTEM_SET), Toast.LENGTH_SHORT).show();
        quietScan = true;
        load();
    }

    @Override public void onMergePlatform(Library.Platform p, ShelfView.Menu parent) {
        if (shelf == null || lib == null) return;
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.MERGE_INTO, p.title()), t(S.MERGE_HINT));
        m.parent = parent;
        for (Library.Platform q : lib.platforms) {
            if (q == p || !mergeable(q) || shelf.isPseudo(q)) continue;
            m.add(q.title() + "  ·  " + I18n.f(S.GAMES_COUNT, q.games.size()), false, () -> {
                prefs.edit().putString("merge:" + p.name, q.name).apply();
                shelf.closeMenu();
                remerge();
                Toast.makeText(this, I18n.f(S.MERGED, p.title(), q.title()), Toast.LENGTH_SHORT).show();
            });
        }
        for (Library.Platform src : p.mergedFrom) {
            if (!prefs.contains("merge:" + src.name)) continue;
            m.add(I18n.f(S.UNMERGE, src.title()), false, () -> {
                prefs.edit().remove("merge:" + src.name).apply();
                shelf.closeMenu();
                remerge();
            });
        }
        shelf.showMenu(m);
    }

    /**
     * The launcher's own icons to choose from for a console, folder, genre or home tool: the icon library first, then
     * the bundled console icons. The chosen one is saved as that item's own picture, so "reset to default" undoes it.
     */
    /**
     * Built-in pictures for a platform or folder, by set: the realistic icons, the earlier cute ones, the ones before
     * those (kept so a picture a player liked is never lost), and the icon library. The one picked is copied, so it
     * stays whichever set is in use later.
     */
    private void showBuiltinIcons(ShelfView.Menu parent, Library.Platform p, Runnable done) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.BUILTIN_ICONS), p.title());
        m.parent = parent;
        String[][] sets = {{"consoles", t(S.ICONS_SET_NEW)}, {"consoles_classic", t(S.ICONS_SET_CLASSIC)}, {"consoles_old", t(S.ICONS_SET_OLDER)}};
        for (String[] set : sets) {
            List<String> paths = IconLibrary.inFolder(this, set[0]);
            if (paths.isEmpty()) continue;
            List<String> names = new ArrayList<>();
            for (String x : paths) names.add(IconLibrary.label(x));
            m.add(set[1] + "  ·  " + paths.size(), false, () -> showIconSet(m, p, set[1], paths, names, done));
        }
        List<String> lib = new ArrayList<>(), libNames = new ArrayList<>();
        for (int i = 0; i < IconLibrary.ICONS.length; i++) {
            lib.add("library/" + IconLibrary.ICONS[i][0] + ".webp");
            libNames.add(IconLibrary.name(i));
        }
        m.add(t(S.ICONS_SET_LIBRARY) + "  ·  " + lib.size(), false, () -> showIconSet(m, p, t(S.ICONS_SET_LIBRARY), lib, libNames, done));
        shelf.showMenu(m);
    }

    private void showIconSet(ShelfView.Menu parent, Library.Platform p, String title, List<String> paths, List<String> names, Runnable done) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(title, I18n.f(S.BUILTIN_ICONS_SUB, paths.size()));
        m.parent = parent;
        for (int i = 0; i < paths.size(); i++) {
            String path = paths.get(i);
            m.add(names.get(i), false, null, IconLibrary.thumb(this, path), () -> {
                boolean ok = false;
                try (java.io.InputStream in = getAssets().open(path)) { ok = Theme.save(p.name, Theme.CONSOLE, in); } catch (IOException ignored) { }
                Theme.forgetPlatform(p.name);
                if (!ok) { Toast.makeText(this, t(S.LAUNCH_FAILED).replace("%s", path), Toast.LENGTH_SHORT).show(); return; }
                done.run();
            });
        }
        shelf.showMenu(m);
    }

    // ---- genre folder pictures ----

    @Override public void onEditGenre(Library.Platform p) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.ICON), p.title());
        m.add(t(S.AI_MAKE), false, () -> { shelf.closeMenu(); aiPicture(p, Theme.CONSOLE, () -> shelf.refresh()); });
        m.add(t(S.PICK_IMAGE), false, () -> pickImage(p, Theme.CONSOLE));
        m.add(t(S.BUILTIN_ICONS), false, () -> showBuiltinIcons(m, p, () -> { shelf.closeMenu(); shelf.refresh(); }));
        if (Theme.isCustom(p.name, Theme.CONSOLE)) m.add(t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(p.name, Theme.CONSOLE);
            Theme.forgetPlatform(p.name);
            shelf.closeMenu();
            shelf.refresh();
        });
        shelf.showMenu(m);
    }

    /** Settings → Tools: a clay icon for every genre folder that has no picture yet. */
    private void confirmGenreIcons() {
        if (AiImage.from(prefs) == null) { askImageKey(); return; }
        List<String> ids = new ArrayList<>();
        for (Library.Platform g : shelfState.genres) if (!Theme.isCustom(g.name, Theme.CONSOLE)) ids.add(g.name.substring("genre-".length()));
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_GENRE_ICONS), ids.isEmpty() ? null : I18n.f(S.AI_PICTURES_CONFIRM, ids.size(), Math.max(1, ids.size() / 2)));
        m.parent = shelfState.menu;
        if (!ids.isEmpty()) m.add(t(S.GO), false, () -> { shelf.closeMenu(); runGenreIcons(ids); });
        // drawing them all again keeps one style across the set
        List<String> all = new ArrayList<>();
        for (Library.Platform g : shelfState.genres) all.add(g.name.substring("genre-".length()));
        if (!all.isEmpty()) m.add(I18n.f(S.REDRAW_ALL, all.size()), false, () -> { shelf.closeMenu(); runGenreIcons(all); });
        m.add(t(S.CANCEL), false, () -> shelf.showMenu(m.parent));
        shelf.showMenu(m);
    }

    private void runGenreIcons(List<String> ids) {
        AiImage ai = AiImage.from(prefs);
        if (ai == null || imageJob != null) return;
        java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean();
        imageJob = stop;
        Toast.makeText(this, I18n.f(S.AI_PICTURES_PROGRESS, 0, ids.size()), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int done = 0, failed = 0;
            for (int i = 0; i < ids.size() && !stop.get(); i++) {
                String name = "genre-" + ids.get(i);
                android.graphics.Bitmap b = ai.generate(AiImage.iconPrompt(Genres.subject(ids.get(i))), "1024x1024", true);
                boolean ok = false;
                if (b != null) {
                    try { ok = Theme.save(name, Theme.CONSOLE, new java.io.ByteArrayInputStream(AiImage.png(AiImage.cutOut(b)))); } catch (IOException ignored) { }
                }
                if (ok) done++; else failed++;
                if (!ok && done == 0 && failed >= 2) break;
                int n = i + 1;
                main.post(() -> {
                    Theme.forgetPlatform(name);
                    if (shelf != null) shelf.refresh();
                    Toast.makeText(this, I18n.f(S.AI_PICTURES_PROGRESS, n, ids.size()), Toast.LENGTH_SHORT).show();
                });
            }
            int made = done;
            String err = made < ids.size() && !stop.get() ? ai.error : null;
            main.post(() -> {
                imageJob = null;
                Toast.makeText(this, I18n.f(S.AI_PICTURES_DONE, made) + (err != null ? "\n" + I18n.f(S.AI_IMG_FAILED, err) : ""), Toast.LENGTH_LONG).show();
                if (shelf != null) shelf.refresh();
            });
        }, "genre-icons").start();
    }

    private boolean gameTextRunning;

    private void runGameText(List<Library.Platform> ps, Ai ai, String lang) {
        shelf.closeMenu();
        if (gameTextRunning) { Toast.makeText(this, t(S.WORKING), Toast.LENGTH_SHORT).show(); return; }
        gameTextRunning = true;
        int total = 0;
        for (Library.Platform p : ps) total += GameText.todo(p, lang).size();
        int all = total;
        Toast.makeText(this, I18n.f(S.AI_GAME_TEXT_PROGRESS, 0, all), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int done = 0, skipped = 0, seen = 0;
            outer:
            for (Library.Platform p : ps) {
                for (java.util.Map.Entry<Library.Platform, List<Library.Game>> e : byPlatform(GameText.todo(p, lang)).entrySet()) {
                    List<Library.Game> gs = e.getValue();
                    int base = seen;
                    int n = GameText.translate(ai, e.getKey(), gs, lang, k -> main.post(() ->
                            Toast.makeText(this, I18n.f(S.AI_GAME_TEXT_PROGRESS, base + k, all), Toast.LENGTH_SHORT).show()));
                    done += n;
                    skipped += GameText.skipped;
                    seen += gs.size();
                    if (GameText.gaveUp) break outer;   // failing again and again (a wrong key, no network): stop
                }
            }
            int finished = done, left = skipped;
            String err = GameText.gaveUp ? ai.error : null;
            main.post(() -> {
                gameTextRunning = false;
                Toast.makeText(this, I18n.f(S.TRANSLATED, finished) + (left > 0 ? "  ·  " + I18n.f(S.AI_SKIPPED, left) : "")
                        + (err != null ? "\n" + I18n.f(S.AI_FAILED, err) : ""), Toast.LENGTH_LONG).show();
                if (finished > 0) load();
            });
        }, "game-text").start();
    }

    /** Same platform, same file size and the same name once tags and punctuation are ignored. */
    // ---- the problem centre: everything that may need the player, gathered in one place ----

    private static final class Problems {
        Library lib;
        final List<Library.Game> unsorted = new ArrayList<>(), covers = new ArrayList<>(), dups = new ArrayList<>(), broken = new ArrayList<>();
        final List<Library.Platform> noEmu = new ArrayList<>();
        boolean perms;

        int total() { return unsorted.size() + covers.size() + dups.size() + broken.size() + noEmu.size() + (perms ? 1 : 0); }
    }

    /** The last check, for the count on the Tools row (shown only while it is about the library on screen). */
    private Problems lastProblems;

    /** Looks through the library; slow on a big card (it checks files), so never on the main thread. */
    private Problems findProblems(Library l) { return findProblems(l, (d, n, w) -> { }); }

    private Problems findProblems(Library l, Covers.Progress progress) {
        Problems pr = new Problems();
        pr.lib = l;
        pr.perms = !Environment.isExternalStorageManager() || !hasUsageAccess();
        if (l == null) return pr;
        android.content.pm.PackageManager pm = getPackageManager();
        java.util.Set<Library.Game> seen = new HashSet<>();
        int at = 0;
        for (Library.Platform p : l.platforms) {
            progress.at(at++, l.platforms.size(), p.title());
            if (p.isCustom() || p.system.equals("ANDROID") || p.system.equals("APPS") || p.system.equals("SHORTCUTS") || ShelfView.isGenre(p)) continue;
            boolean unsorted = Library.UNSORTED.equals(p.system);
            for (Library.Game g : p.games) {
                if (!seen.add(g) || g.pkg != null || g.path == null) continue;
                if (unsorted) { pr.unsorted.add(g); continue; }
                // listed (by Pegasus or ES-DE) but not on the card, or an empty file; missing extra discs are
                // already left out by the scan
                if (!g.path.exists() || g.path.isFile() && g.path.length() == 0) pr.broken.add(g);
            }
            if (unsorted || p.games.isEmpty() || p.games.get(0).pkg != null) continue;
            // the console's emulator: the one chosen, else Pegasus' or the built-in default
            String cmd = platformCmd(p), pkg = Library.packageOf(cmd);
            boolean works = pkg != null ? Library.installed(pm, pkg) || Library.installedFork(cmd, pm) != null
                    || Library.installedOption(p.system, pm) != null : cmd != null && !cmd.isEmpty();
            if (!works) pr.noEmu.add(p);
        }
        progress.at(l.platforms.size(), l.platforms.size(), t(S.MISSING_COVERS));
        for (Library.Game g : Covers.missing(l)) if (!Library.UNSORTED.equals(g.platform.system)) pr.covers.add(g);
        progress.at(l.platforms.size(), l.platforms.size(), t(S.DUPLICATES));
        pr.dups.addAll(findDuplicates(l));
        return pr;
    }

    /** Settings → Tools → Problem centre: checked again each time it is opened. */
    private void showProblems(ShelfView.Menu parent) {
        if (shelf == null) return;
        ShelfView.Menu wait = new ShelfView.Menu(t(S.PROBLEMS), t(S.CHECKING));
        wait.parent = parent;
        wait.add(t(S.CHECKING), false, null);
        shelf.showMenu(wait);
        Library l = lib;
        new Thread(() -> {
            Problems pr = findProblems(l, liveRow(wait, (d, n, w) -> I18n.f(S.CHECKING_AT, d, n, w)));
            main.post(() -> {
                lastProblems = pr;
                if (shelf != null && shelfState.menu == wait) showProblems(parent, pr, 0);
            });
        }, "problems").start();
    }

    private void showProblems(ShelfView.Menu parent, Problems pr, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.PROBLEMS), null);
        m.parent = parent;
        m.reopen = () -> showProblems(parent);
        if (pr.total() == 0) m.add(t(S.NO_PROBLEMS), false, null);
        else m.add(t(S.PROBLEMS_HINT), false, null);   // none of it is urgent: said once, as the first row
        if (pr.perms) m.add(t(S.P_PERMS), false, () -> showPermissionsMenu(m)).hint(t(S.H_P_PERMS));
        if (!pr.unsorted.isEmpty()) m.add(t(S.P_UNSORTED) + "  ·  " + pr.unsorted.size(), false, () -> {
            shelf.closeMenu();
            shelf.openByName(Library.UNSORTED, 0);
        }).hint(t(S.H_P_UNSORTED));
        if (!pr.noEmu.isEmpty()) m.add(t(S.P_NO_EMU) + "  ·  " + pr.noEmu.size(), false, () -> {
            ShelfView.Menu pm = new ShelfView.Menu(t(S.P_NO_EMU), t(S.H_P_NO_EMU));
            pm.parent = m;
            for (Library.Platform p : pr.noEmu)
                pm.add(p.title() + "  ·  " + I18n.f(S.GAMES_COUNT, p.games.size()), false, () -> showEmulatorFix(pm, p));
            shelf.showMenu(pm);
        }).hint(t(S.H_P_NO_EMU));
        if (!pr.broken.isEmpty()) m.add(t(S.P_BROKEN) + "  ·  " + pr.broken.size(), false, () -> {
            shelf.closeMenu();
            shelf.showList(t(S.P_BROKEN), pr.broken, () -> showProblems(parent));
        }).hint(t(S.H_P_BROKEN));
        if (!pr.covers.isEmpty()) m.add(t(S.MISSING_COVERS) + "  ·  " + pr.covers.size(), false,
                () -> showMissingCovers(parent, pr, null)).hint(t(S.H_P_COVERS));
        if (!pr.dups.isEmpty()) m.add(t(S.DUPLICATES) + "  ·  " + pr.dups.size(), false, () -> {
            shelf.closeMenu();
            shelf.showList(t(S.DUPLICATES), pr.dups, () -> showProblems(parent));
        }).hint(t(S.H_P_DUPLICATES));
        m.sel = Math.max(pr.total() > 0 ? 1 : 0, Math.min(sel, m.labels.size() - 1));   // on the first problem, past the note
        shelf.showMenu(m);
    }

    /**
     * Problem centre → Games without covers: which ones, fetch them online, or draw exactly these with AI.
     * Everything happens here: after a fetch the check runs again and this menu comes back with the new count.
     * @param note a line saying how the last fetch went, or null
     */
    private void showMissingCovers(ShelfView.Menu problemsParent, Problems pr, String note) {
        ShelfView.Menu cm = new ShelfView.Menu(t(S.MISSING_COVERS), note != null ? note : t(S.H_P_COVERS));
        cm.parent = problemsParent;
        cm.onBack = () -> showProblems(problemsParent);
        int n = pr.covers.size();
        if (n == 0) cm.add(t(S.NO_PROBLEMS), false, null);
        else {
            cm.add(I18n.f(S.SHOW_WHICH, n), false, () -> { shelf.closeMenu(); shelf.showList(t(S.MISSING_COVERS), pr.covers, () -> showProblems(problemsParent)); });
            cm.add(t(S.FILL_COVERS), false, () -> fetchCoversHere(cm, () -> {
                Problems now = lastProblems != null ? lastProblems : pr;
                showMissingCovers(problemsParent, now, null);
            }));
            cm.add(I18n.f(S.AI_DRAW_THESE, n), false, () -> {
                if (AiImage.from(prefs) == null) { askImageKey(); return; }
                confirmAiPictures(cm, new ArrayList<>(pr.covers), "box_front");
            });
        }
        shelf.showMenu(cm);
    }

    /** How a waiting menu's first row reads at a given point. */
    private interface Line { String text(int done, int total, String what); }

    /**
     * Progress that keeps the first row of a waiting menu up to date from a background thread (at most five times a
     * second), as long as that menu is still on screen.
     */
    private Covers.Progress liveRow(ShelfView.Menu wait, Line line) {
        final long[] last = {0};
        return (d, n, w) -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - last[0] < 200 && d < n) return;
            last[0] = now;
            String label = line.text(d, n, w == null ? "" : w);
            main.post(() -> {
                if (shelf != null && shelfState.menu == wait && !wait.labels.isEmpty()) { wait.labels.set(0, label); shelf.invalidate(); }
            });
        };
    }

    /** Set by the Stop row while covers are being fetched. */
    private volatile boolean coversStop;

    /**
     * Fetches the missing covers with the progress on screen (how many of how many, and which game), then rescans and
     * shows what happened: which games got a cover, which were not found online, which platforms have no picture set
     * online at all, and which downloads failed. B on the result runs back.
     */
    private void fetchCoversHere(ShelfView.Menu from, Runnable back) {
        ShelfView.Menu wait = new ShelfView.Menu(t(S.FILL_COVERS), t(S.H_COVERS_WAIT));
        wait.parent = from;
        wait.add(t(S.FETCHING_COVERS), false, null);
        wait.add(t(S.STOP), false, () -> coversStop = true);
        // AI makes this better: it finds the official English name of games named in Chinese and the like
        if (Ai.from(prefs) == null) wait.add(t(S.COVERS_AI_TIP), false, () -> showAiMenu(wait, 0)).hint(t(S.H_COVERS_AI_TIP));
        wait.onBack = () -> coversStop = true;   // leaving stops it too; what was fetched so far stays
        wait.reopen = () -> shelf.showMenu(wait);
        shelf.showMenu(wait);
        coversStop = false;
        Library l = lib;
        Covers.Report r = new Covers.Report();
        Covers.Progress live = liveRow(wait, (d, n, w) -> d >= n ? t(S.COVERS_RESCAN) : I18n.f(S.COVERS_PROGRESS, d, n, r.got.size(), w));
        new Thread(() -> {
            Covers.fetchMissing(this, l, new Covers.Progress() {
                @Override public void at(int d, int n, String w) { live.at(d, n, w); }
                @Override public boolean stopped() { return coversStop; }
            }, r);
            // new covers sit in the games' own media folders, which only a scan picks up: show the result after it
            Runnable show = () -> new Thread(() -> {
                Problems pr = findProblems(lib);
                main.post(() -> {
                    lastProblems = pr;
                    if (shelf == null) return;
                    // still waiting on this page: the result opens; elsewhere (the AI settings, say) it is said briefly
                    if (shelfState.menu == wait) showCoverReport(from, r, back);
                    else Toast.makeText(this, I18n.f(S.COVERS_GOT, r.got.size()), Toast.LENGTH_LONG).show();
                });
            }, "problems").start();
            main.post(() -> {
                if (r.got.isEmpty()) { show.run(); return; }
                newPictures(r.got);
                afterLoad.add(show);
                quietScan = true;
                load();
            });
        }, "covers").start();
    }

    /** AI finds the official English names of these games (and writes their titles and descriptions), then covers again. */
    private void findNamesThenCovers(ShelfView.Menu from, List<Library.Game> gs, Ai ai, Runnable back) {
        if (gameTextRunning) { Toast.makeText(this, t(S.WORKING), Toast.LENGTH_SHORT).show(); return; }
        gameTextRunning = true;
        ShelfView.Menu wait = new ShelfView.Menu(t(S.FILL_COVERS), null);
        wait.parent = from;
        wait.add(I18n.f(S.AI_GAME_TEXT_PROGRESS, 0, gs.size()), false, null);
        shelf.showMenu(wait);
        String lang = I18n.code();
        Covers.Progress live = liveRow(wait, (d, n, w) -> I18n.f(S.AI_GAME_TEXT_PROGRESS, d, n));
        new Thread(() -> {
            int seen = 0;
            for (java.util.Map.Entry<Library.Platform, List<Library.Game>> e : byPlatform(gs).entrySet()) {
                int base = seen;
                GameText.translate(ai, e.getKey(), e.getValue(), lang, k -> live.at(base + k, gs.size(), null));
                seen += e.getValue().size();
                if (GameText.gaveUp) break;
            }
            String err = GameText.gaveUp ? ai.error : null;
            main.post(() -> {
                gameTextRunning = false;
                if (err != null) Toast.makeText(this, I18n.f(S.AI_FAILED, err), Toast.LENGTH_LONG).show();
                // the new names are read by a scan; then the covers run again over what is still missing
                afterLoad.add(() -> { if (shelf != null && shelfState.menu == wait) fetchCoversHere(from, back); });
                quietScan = true;
                load();
            });
        }, "cover-names").start();
    }

    /** The games of a report as they are in the library now (after the rescan the old objects are stale). */
    private List<Library.Game> current(List<Library.Game> gs) {
        java.util.Map<String, Library.Game> byPath = new java.util.HashMap<>();
        if (lib != null) for (Library.Platform p : lib.platforms) for (Library.Game g : p.games) if (g.path != null) byPath.putIfAbsent(g.path.getPath(), g);
        List<Library.Game> out = new ArrayList<>();
        for (Library.Game g : gs) {
            Library.Game now = g.path == null ? null : byPath.get(g.path.getPath());
            out.add(now != null ? now : g);
        }
        return out;
    }

    private void showCoverReport(ShelfView.Menu from, Covers.Report r, Runnable back) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.COVERS_RESULT), null);
        m.parent = from;
        m.onBack = back;
        Runnable again = () -> showCoverReport(from, r, back);
        m.reopen = again;
        int all = r.got.size() + r.notFound.size() + r.noSource.size() + r.failed.size();
        if (r.off) m.add(t(S.COVERS_OFF), false, () -> showSourcesMenu(m, 1)).hint(t(S.H_SOURCES));
        else if (all == 0) m.add(t(S.NO_PROBLEMS), false, null);
        if (!r.got.isEmpty()) m.add(I18n.f(S.COVERS_GOT, r.got.size()), true, () -> {
            shelf.closeMenu();
            shelf.showList(t(S.COVERS_RESULT), current(r.got), again);
        });
        if (!r.notFound.isEmpty()) m.add(I18n.f(S.COVERS_NOT_FOUND, r.notFound.size()), false, () -> {
            shelf.closeMenu();
            shelf.showList(t(S.COVERS_RESULT), current(r.notFound), again);
        }).hint(t(S.H_COVERS_NOT_FOUND));
        if (!r.noSource.isEmpty()) m.add(I18n.f(S.COVERS_NO_SOURCE, r.noSource.size()), false, () -> {
            shelf.closeMenu();
            shelf.showList(t(S.COVERS_RESULT), current(r.noSource), again);
        }).hint(I18n.f(S.H_COVERS_NO_SOURCE, String.join(I18n.code().startsWith("zh") || I18n.code().equals("ja") ? "、" : ", ", r.noSourcePlatforms)));
        if (!r.failed.isEmpty()) m.add(I18n.f(S.COVERS_FAILED, r.failed.size()), false, () -> {
            shelf.closeMenu();
            shelf.showList(t(S.COVERS_RESULT), current(r.failed), again);
        }).hint(t(r.limited ? S.H_COVERS_LIMITED : S.H_COVERS_FAILED));
        if (coversStop) m.add(t(S.COVERS_STOPPED), false, null);
        // names that did not match: AI can find their official English names, then the search runs again
        List<Library.Game> unnamed = new ArrayList<>();
        for (Library.Game g : current(r.notFound)) if (g.original == null || g.original.trim().isEmpty()) unnamed.add(g);
        if (!unnamed.isEmpty()) {
            Ai ai = Ai.from(prefs);
            if (ai == null) m.add(t(S.COVERS_AI_TIP), false, () -> showAiMenu(m, 0)).hint(t(S.H_COVERS_AI_TIP));
            else m.add(I18n.f(S.COVERS_AI_NAMES, unnamed.size()), false, () -> findNamesThenCovers(from, unnamed, ai, back))
                    .hint(t(S.H_COVERS_AI_NAMES));
        }
        // what is still without a cover can be drawn right here
        List<Library.Game> left = new ArrayList<>(current(r.notFound));
        left.addAll(current(r.noSource));
        if (!left.isEmpty()) m.add(I18n.f(S.AI_DRAW_THESE, left.size()), false, () -> {
            if (AiImage.from(prefs) == null) { askImageKey(); return; }
            confirmAiPictures(m, left, "box_front");
        });
        shelf.showMenu(m);
    }

    /**
     * RetroArch with any core: the well-known cores for this system, then a search over every core RetroArch for
     * Android offers. The core has to be downloaded in RetroArch first; RetroArch says so if it isn't.
     */
    @Override public void onPickCore(Object item, String system, ShelfView.Menu parent) {
        String cur = chosenCmd(item);
        ShelfView.Menu m = new ShelfView.Menu(t(S.RA_OTHER_CORE).replace("…", ""), "RetroArch");
        m.parent = parent;
        for (String[] c : Library.cores(system)) {
            String cmd = Library.retroArch(c[1]);
            m.add(c[0] + "  ·  " + c[1], cmd.equals(cur), () -> { onChoose(item, cmd); shelf.closeMenu(); }).hint(t(S.H_RA_CORE));
        }
        m.add(t(S.RA_TYPE_CORE), false, () -> searchCores(item, system)).hint(t(S.H_RA_TYPE_CORE));
        shelf.showMenu(m);
    }

    /**
     * Type and the list below narrows to the cores whose name, file name or system matches; this platform's cores come
     * first. A name that isn't on the list (a newer or self-built core) can still be used as typed.
     */
    private void searchCores(Object item, String system) {
        int theme = Palette.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        android.content.Context tc = new android.view.ContextThemeWrapper(this, theme);
        List<String[]> all = Library.allCores(system);
        List<String[]> shown = new ArrayList<>();
        EditText field = new EditText(tc);
        field.setSingleLine(true);
        field.setHint(t(S.RA_CORE_NAME));
        field.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_ACTION_DONE);
        android.widget.ListView list = new android.widget.ListView(tc);
        android.widget.ArrayAdapter<String[]> ad = new android.widget.ArrayAdapter<String[]>(tc, android.R.layout.simple_list_item_2, android.R.id.text1, shown) {
            @Override public android.view.View getView(int pos, android.view.View v, android.view.ViewGroup parent) {
                v = super.getView(pos, v, parent);
                String[] c = shown.get(pos);
                ((android.widget.TextView) v.findViewById(android.R.id.text1)).setText(c[1] == null ? I18n.f(S.RA_USE_CORE, c[0]) : c[1] + "  ·  " + c[0]);
                ((android.widget.TextView) v.findViewById(android.R.id.text2)).setText(c[1] == null ? t(S.H_RA_CORE) : c[3]);
                return v;
            }
        };
        list.setAdapter(ad);
        Runnable filter = () -> {
            String q = field.getText().toString().trim().toLowerCase(Locale.ROOT);
            shown.clear();
            boolean exact = false;
            for (String[] c : all) {
                if (q.isEmpty() || c[0].contains(q) || c[1].toLowerCase(Locale.ROOT).contains(q) || c[3].toLowerCase(Locale.ROOT).contains(q)) shown.add(c);
                exact |= c[0].equals(Library.coreName(q));
            }
            String own = Library.coreName(q);
            if (own != null && !exact) shown.add(new String[]{own, null, "", ""});
            ad.notifyDataSetChanged();
        };
        filter.run();
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable e) { filter.run(); }
        });
        android.widget.LinearLayout box = new android.widget.LinearLayout(tc);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.addView(field);
        box.addView(list, new android.widget.LinearLayout.LayoutParams(-1, Math.round(getResources().getDisplayMetrics().heightPixels * 0.45f)));
        AlertDialog d = new AlertDialog.Builder(this, theme).setTitle(t(S.RA_TYPE_CORE).replace("…", "")).setView(inset(box))
                .setNegativeButton(android.R.string.cancel, null).create();
        list.setOnItemClickListener((x, v, pos, id) -> {
            onChoose(item, Library.retroArch(shown.get(pos)[0]));
            d.dismiss();
            shelf.closeMenu();
        });
        field.setOnEditorActionListener((v, a, e) -> {
            if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;   // a hardware Enter calls this on down and up
            if (shown.size() == 1) list.performItemClick(null, 0, 0);
            return true;
        });
        padKeys(d);
        d.show();
    }

    /**
     * Any app as the emulator: the installed apps by name, then how to start it – the way of the emulator it is a build
     * of, or by handing it the game file. Its name is kept so menus show it after a restart too.
     */
    @Override public void onPickEmulatorApp(Object item, ShelfView.Menu parent) {
        runInBackground(() -> {
            android.content.pm.PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<String[]> apps = new ArrayList<>();
            java.util.Set<String> seen = new HashSet<>();
            for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
                apps.add(new String[]{String.valueOf(ri.loadLabel(pm)), pkg, ri.activityInfo.name});
            }
            java.text.Collator co = java.text.Collator.getInstance(Locale.forLanguageTag(I18n.code()));
            apps.sort((a, b) -> co.compare(a[0], b[0]));
            return () -> {
                ShelfView.Menu m = new ShelfView.Menu(t(S.EMU_PICK_APP), null);
                m.parent = parent;
                for (String[] a : apps) m.add(a[0], false, () -> pickStartStyle(item, a, m)).hint(a[1]);
                shelf.showMenu(m);
            };
        });
    }

    private void pickStartStyle(Object item, String[] app, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.EMU_HOW_START), app[0]);
        m.parent = parent;
        for (String[] st : Library.startStyles()) {
            String label = st[0].isEmpty() ? t(S.EMU_STYLE_GENERIC) : I18n.f(S.EMU_STYLE, st[0]);
            m.add(label, false, () -> {
                String cmd = st[1].replace("PKG", app[1]).replace("ACTIVITY", app[2]);
                if (!Library.knownPackage(app[1])) {
                    Library.nameApp(app[1], app[0]);
                    prefs.edit().putString("appname:" + app[1], app[0]).apply();
                }
                onChoose(item, cmd);
                Toast.makeText(this, app[0] + "  ·  " + label, Toast.LENGTH_SHORT).show();
                shelf.closeMenu();
            }).hint(t(S.H_EMU_STYLE));
        }
        shelf.showMenu(m);
    }

    /** A console whose emulator is not installed: the installed ones to switch to, and the ones that would work. */
    private void showEmulatorFix(ShelfView.Menu parent, Library.Platform p) {
        ShelfView.Menu m = new ShelfView.Menu(p.title(), Library.emulatorLabel(platformCmd(p)) + "  ✕");
        m.parent = parent;
        android.content.pm.PackageManager pm = getPackageManager();
        for (String[] o : Library.options(p, pm))
            m.add(o[0] + "  ·  " + t(S.EMU_INSTALLED), false, () -> {
                onChoose(p, o[1]);
                Toast.makeText(this, p.title() + "  ·  " + o[0], Toast.LENGTH_SHORT).show();
                if (parent.parent != null && parent.parent.reopen != null) parent.parent.reopen.run(); else shelf.closeMenu();
            });
        int known = 0;
        // an emulator with a free and a paid build (or two ways to start it) is one row here
        Set<String> listed = new HashSet<>();
        for (String[] o : Library.knownOptions(p.system)) if (Library.installed(pm, o[2])) listed.add(o[0].replaceAll(" \\(.*\\)$", ""));
        for (String[] o : Library.knownOptions(p.system)) {
            String name = o[0].replaceAll(" \\(.*\\)$", "");
            if (Library.installed(pm, o[2]) || !listed.add(name)) continue;
            m.add(name + "  ·  " + t(S.EMU_TO_INSTALL), false, null);
            known++;
        }
        if (known == 0 && m.labels.isEmpty()) m.add(t(S.EMU_NONE_KNOWN), false, null);
        m.add(t(S.OPEN_CONSOLE), false, () -> { shelf.closeMenu(); shelf.openByName(p.name, 0); });
        shelf.showMenu(m);
    }

    private static List<Library.Game> findDuplicates(Library lib) {
        java.util.Map<String, List<Library.Game>> groups = new java.util.LinkedHashMap<>();
        java.util.Set<Library.Game> seen = new HashSet<>();
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom()) continue;
            for (Library.Game g : p.games) {
                if (!seen.add(g) || g.path == null) continue;
                String norm = g.title.replaceAll("[\\(\\[（【][^\\)\\]）】]*[\\)\\]）】]", "").replaceAll("[\\s\\p{Punct}·：:！!]", "").toLowerCase(Locale.ROOT);
                String k = p.system + "|" + g.path.length() + "|" + norm;
                groups.computeIfAbsent(k, x -> new ArrayList<>()).add(g);
            }
        }
        List<Library.Game> out = new ArrayList<>();
        for (List<Library.Game> gs : groups.values()) if (gs.size() > 1) out.addAll(gs);
        return out;
    }

    private void showDiagnostics() {
        ShelfView.Menu m = new ShelfView.Menu(t(S.DIAGNOSTICS), "Duo Launcher " + versionName());
        m.parent = shelfState.menu;
        int games = 0;
        if (lib != null) for (Library.Platform p : lib.platforms) if (!p.isCustom()) games += p.games.size();
        m.add(I18n.f(S.PLATFORMS_COUNT, lib == null ? 0 : lib.platforms.size()) + "  ·  " + I18n.f(S.GAMES_COUNT, games), false, null);
        m.add("Scan: " + lastScanMs + " ms  ·  cache " + (new File(getFilesDir(), "library.cache").length() >> 10) + " KB", false, null);
        m.add("Icons: " + (dirSize(new File(getCacheDir(), "icons")) >> 10) + " KB", false, null);
        for (File v : volumeRoots()) m.add(v.getAbsolutePath() + "  ·  " + (v.getFreeSpace() >> 30) + " GB free / " + (v.getTotalSpace() >> 30) + " GB", false, null);
        String themeName = Theme.packDir() != null ? Theme.packDir().getName() : prefs.getString("theme", "");
        m.add("Theme: " + (themeName.isEmpty() ? "default" : themeName) + "  ·  Android " + android.os.Build.VERSION.RELEASE, false, null);
        shelf.showMenu(m);
    }

    private static long dirSize(File d) {
        File[] fs = d.listFiles();
        long n = 0;
        if (fs != null) for (File f : fs) n += f.isDirectory() ? dirSize(f) : f.length();
        return n;
    }

    private long lastScanMs, lastScanAt;
    /** Run once the scan under way (or the next one) is finished and on screen. */
    private final List<Runnable> afterLoad = new ArrayList<>();
    private int cardRetries;

    /** True when games of {@code prev} lived on a storage volume that is not there now (and the new scan has none from it). */
    private static boolean volumeMissing(Library prev, Library now) {
        java.util.Set<String> had = new HashSet<>(), have = new HashSet<>();
        for (Library.Platform p : prev.platforms) for (Library.Game g : p.games) if (g.path != null) had.add(volumeOf(g.path));
        for (Library.Platform p : now.platforms) for (Library.Game g : p.games) if (g.path != null) have.add(volumeOf(g.path));
        // a volume that had games and now gives none: not mounted, or mounted but not readable yet (seen at boot, when the
        // card's folders list but the scan still finds nothing); after a few tries the new scan is taken as it is
        // Not mounted at all is always waited for; mounted but empty only in the first minutes after the device starts,
        // so games deleted or a folder removed later show at once instead of the old list staying for two minutes
        boolean boot = SystemClock.elapsedRealtime() < 6 * 60_000;
        for (String v : had) {
            if (have.contains(v)) continue;
            String state;
            try { state = android.os.Environment.getExternalStorageState(new File(v)); } catch (RuntimeException e) { state = null; }
            if (boot || !android.os.Environment.MEDIA_MOUNTED.equals(state) && !android.os.Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)) return true;
        }
        return false;
    }
    /**
     * Cards mounted since start-up, and how many had when the scan on screen began (-1: the saved list is on screen).
     * When they differ, the next finished scan replaces the list even if it found the same games.
     */
    private int mountSeq, libSeq = -1;
    /** The next scan was not asked for: no "found N games" message. */
    private boolean quietScan;
    private static final long RESCAN_MS = 10 * 60_000;

    private void showButtonsMenu(int settingsRow) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.BUTTONS), null);
        m.parent = shelfState.menu;
        for (String[] o : new String[][]{{"swapAB", t(S.SWAP_AB)}, {"swapXY", t(S.SWAP_XY)}}) {
            boolean on = prefs.getBoolean(o[0], false);
            m.add(o[1] + "  ·  " + t(on ? S.ON : S.OFF), on, () -> {
                prefs.edit().putBoolean(o[0], !on).apply();
                reopenSettingsAt(settingsRow);
                showButtonsMenu(settingsRow);
            });
        }
        // START in a game list: start the game (as before), the game's menu, or Settings as on home
        S[] what = {S.PLAY, S.GAME_MENU, S.SETTINGS};
        int sk = Math.max(0, Math.min(2, shelfState.startKey));
        m.add(t(S.START_KEY) + "  ·  " + t(what[sk]), false, () -> {
            ShelfView.Menu pick = new ShelfView.Menu(t(S.START_KEY), t(S.H_START_KEY));
            pick.parent = m;
            for (int i = 0; i < what.length; i++) {
                int k = i;
                pick.add(t(what[i]), i == sk, () -> {
                    shelfState.startKey = k;
                    prefs.edit().putInt("startKey", k).apply();
                    reopenSettingsAt(settingsRow);
                    showButtonsMenu(settingsRow);
                });
            }
            shelf.showMenu(pick);
        }).hint(t(S.H_START_KEY));
        // L/R inside a console: change console (as before) or turn a page, with L2/R2 then changing console
        m.add(t(S.LR_IN_LIST) + "  ·  " + t(shelfState.lrPage ? S.LR_PAGE : S.LR_SWITCH), false, () -> {
            ShelfView.Menu pick = new ShelfView.Menu(t(S.LR_IN_LIST), t(S.H_LR_IN_LIST));
            pick.parent = m;
            for (int i = 0; i < 2; i++) {
                boolean page = i == 1;
                pick.add(t(page ? S.LR_PAGE : S.LR_SWITCH), page == shelfState.lrPage, () -> {
                    shelfState.lrPage = page;
                    prefs.edit().putBoolean("lrPage", page).apply();
                    reopenSettingsAt(settingsRow);
                    showButtonsMenu(settingsRow);
                });
            }
            shelf.showMenu(pick);
        }).hint(t(S.H_LR_IN_LIST));
        shelf.showMenu(m);
    }

    /** Shows Settings again (labels changed) with the cursor back on {@code row}. */
    private void reopenSettingsAt(int row) {
        onSettings();
    }

    /**
     * Every permission the launcher uses, with its state; picking one opens the system page for it.
     * Shown once after the first-run language choice and kept under Settings.
     */
    private void showPermissionsMenu(ShelfView.Menu parent) {
        if (shelf == null) return;
        boolean first = parent == null;
        ShelfView.Menu m = new ShelfView.Menu(t(S.PERMISSIONS), first ? t(S.PERM_INTRO) : null);
        m.parent = parent;
        boolean files = Environment.isExternalStorageManager(), usage = hasUsageAccess();
        m.add(t(S.PERM_FILES) + (files ? "  ·  " + t(S.PERM_ALLOWED) : ""), files, () -> {
            if (!files) startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName())));
        });
        m.add(t(S.PERM_USAGE) + (usage ? "  ·  " + t(S.PERM_ALLOWED) : ""), usage, () -> {
            if (usage) return;
            pendingPermissions = true;
            try {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            }
        });
        m.add(t(S.SET_HOME) + "  ·  " + t(S.OPTIONAL), false, () -> {
            try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } catch (Exception ignored) { }
        });
        // in the welcome guide: on to what was found, or out of the guide
        m.add(first ? t(S.NEXT) : t(S.DONE), false, () -> { pendingPermissions = false; if (first) showGuide(G_FOUND); else backToSettings(parent); });
        if (first) m.add(t(S.GUIDE_SKIP), false, () -> { pendingPermissions = false; endGuide(); });
        shelf.showMenu(m);
    }

    // ---- Duo Lite: one switch for less work on every screen ----

    /** A colour's name for the menus: a swatch by name, a month colour by its month, anything else as #RRGGBB. */
    private String colorName(int c) {
        String[] names = t(S.COLOR_NAMES).split("\\|");
        for (int i = 0; i < Theme.SWATCHES.length && i < names.length; i++) if (Theme.SWATCHES[i] == c) return names[i];
        for (int i = 0; i < ShelfView.MONTH_COLORS.length; i++) if (ShelfView.MONTH_COLORS[i] == c) {
            String month = android.icu.text.DateFormatSymbols.getInstance(Locale.forLanguageTag(I18n.code()))
                    .getMonths(android.icu.text.DateFormatSymbols.STANDALONE, android.icu.text.DateFormatSymbols.WIDE)[i];
            return String.format(t(S.COLOR_OF_MONTH), month);
        }
        return String.format(Locale.ROOT, "#%06X", c & 0xFFFFFF);
    }

    /** Cross menu background: one colour (and which), a colour per month, or the platform's. */
    private void showCrossBgMenu(ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.CROSS_BG), null);
        m.parent = parent;
        S[] names = {S.CROSS_BG_FIXED, S.CROSS_BG_MONTH, S.CROSS_BG_FOLLOW}, hints = {S.H_CROSS_BG_FIXED, S.H_CROSS_BG_MONTH, S.H_CROSS_BG_FOLLOW};
        for (int k = 0; k < 3; k++) {
            int mode = k;
            m.add(t(names[k]), ShelfView.crossBgMode == k, () -> {
                ShelfView.crossBgMode = mode;
                prefs.edit().putInt("crossBg", mode).apply();
                shelf.invalidate();
                showCrossBgMenu(parent);
            }).hint(t(hints[k]));
        }
        if (ShelfView.crossBgMode == 0) {
            // the month colours, then the usual swatches
            java.util.LinkedHashSet<Integer> cols = new java.util.LinkedHashSet<>();
            for (int c : ShelfView.MONTH_COLORS) cols.add(c);
            for (int c : Theme.SWATCHES) cols.add(c);
            int row = 3;
            for (int c : cols) {
                if (c == ShelfView.crossBgColor) m.sel = row;
                row++;
                m.add(colorName(c), c == ShelfView.crossBgColor, c, null, () -> {
                    ShelfView.crossBgColor = c;
                    prefs.edit().putInt("crossColor", c).apply();
                    shelf.invalidate();
                    showCrossBgMenu(parent);
                });
            }
        }
        if (ShelfView.crossBgMode != 0 || m.sel < 3) m.sel = ShelfView.crossBgMode;
        shelf.showMenu(m);
    }

    /** "" (folders), "pages" (channel pages), "cross" (cross menu), "handheld" (handheld home) or "glass" (Duo Launcher 3). */
    private void setHomeStyle(String style) {
        CrashGuard.styleChanged(prefs);
        if (style.isEmpty()) prefs.edit().remove("homeStyle").apply();
        else prefs.edit().putString("homeStyle", style).apply();
        ShelfView.pages = style.equals("pages") || style.equals("handheld") || style.equals("glass");
        ShelfView.handheld = style.equals("handheld");
        WiiLook.liquid = style.equals("glass");
        ShelfView.cross = style.equals("cross");
        loadFooter();
        if (shelf != null) shelf.relayout();
        onSettings();
    }

    private void applyLite() {
        boolean lite = prefs.getBoolean("lite", false);
        ShelfView.lite = lite;
        String hs = prefs.getString("homeStyle", "");
        ShelfView.pages = hs.equals("pages") || hs.equals("handheld") || hs.equals("glass");
        ShelfView.handheld = hs.equals("handheld");
        WiiLook.liquid = hs.equals("glass");
        loadFooter();
        WiiLook.clear = prefs.getBoolean("glassClear", false);
        WiiLook.clearIcons = prefs.getBoolean("glassClearIcons", true);
        WiiLook.flow = prefs.getBoolean("glassFlow", true);
        WiiLook.widgets = prefs.getBoolean("glassWidgets", true);
        ShelfView.cross = prefs.getString("homeStyle", "").equals("cross");
        ShelfView.crossBgMode = prefs.getInt("crossBg", 0);
        ShelfView.crossBgColor = prefs.getInt("crossColor", 0xFF2F6FD0);
        ShelfView.crossWhite = prefs.getBoolean("crossWhite", true);
        ShelfView.crossGameArt = prefs.getBoolean("crossGameArt", false);
        TopView.crossWindow = prefs.getBoolean("crossWindow", true);
        ShelfView.pagesTint = prefs.getBoolean("pagesTint", false);
        TopView.lite = lite;
        if (top != null) top.applyMotion(true);
        TopView.videoEnabled = prefs.getBoolean("videoPreview", true) && !lite;
    }

    // ---- where the launcher keeps its own data, and a copy of the settings and records ----

    private String dataHomeName() {
        switch (Storage.mode) {
            case Storage.CARD: return t(S.CARD_STORAGE);
            case Storage.INTERNAL: return t(S.INTERNAL_STORAGE);
            default: return t(S.HOME_AUTO);
        }
    }

    /** Settings → Saves, transfer, sharing → Where launcher data lives: the place, moving, and the copy. */
    private void showDataHome(int sel) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.DATA_HOME), Storage.general(volumeRoots()).getAbsolutePath());
        m.parent = settingsPage;
        m.onBack = () -> { shelf.closeMenu(); onSettings(); };
        String[][] modes = {{Storage.AUTO, t(S.HOME_AUTO), t(S.H_HOME_AUTO)},
                {Storage.CARD, t(S.CARD_STORAGE), Storage.card() == null ? t(S.NO_CARD) : t(S.H_HOME_CARD)},
                {Storage.INTERNAL, t(S.INTERNAL_STORAGE), t(S.H_HOME_INTERNAL)}};
        for (String[] md : modes) {
            int row = m.labels.size();
            m.add(md[1], md[0].equals(Storage.mode), () -> {
                prefs.edit().putString("dataHome", md[0]).apply();
                Storage.mode = md[0];
                showDataHome(row);
            }).hint(md[2]);
        }
        if (!Storage.mode.equals(Storage.AUTO)) m.add(t(S.MOVE_DATA), false, this::confirmMoveData).hint(t(S.H_MOVE_DATA));
        boolean auto = prefs.getBoolean("copy.auto", true);
        int autoRow = m.labels.size();
        m.add(t(S.AUTO_COPY) + "  ·  " + t(auto ? S.ON : S.OFF), false, () -> {
            prefs.edit().putBoolean("copy.auto", !auto).apply();
            showDataHome(autoRow);
        }).hint(t(S.H_AUTO_COPY));
        if (auto) {
            boolean keys = prefs.getBoolean("copy.keys", false);
            int keyRow = m.labels.size();
            m.add(t(S.AUTO_COPY_KEYS) + "  ·  " + t(keys ? S.ON : S.OFF), false, () -> {
                prefs.edit().putBoolean("copy.keys", !keys).apply();
                copyDirty = true;
                showDataHome(keyRow);
            }).hint(t(S.H_AUTO_COPY_KEYS));
            long last = prefs.getLong("copy.last", 0);
            String when = last == 0 ? t(S.COPY_NONE) : I18n.f(S.COPY_LAST,
                    android.text.format.DateFormat.getMediumDateFormat(this).format(new java.util.Date(last)) + " "
                            + android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date(last)));
            int nowRow = m.labels.size();
            m.add(t(S.COPY_NOW) + "  ·  " + when, false, () -> saveCopy(() -> {
                Toast.makeText(this, t(S.COPY_SAVED), Toast.LENGTH_SHORT).show();
                if (shelf != null && shelfState.menu != null && t(S.DATA_HOME).equals(shelfState.menu.title)) showDataHome(nowRow);
            }));
        }
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** Asks before moving the DuoLauncher folders of the other storages to the chosen one (size worked out first). */
    private void confirmMoveData() {
        Storage.init(this);   // a card put in since the launcher came to the front
        File target = Storage.root(null);
        List<File> from = Storage.others(volumeRoots(), target);
        runInBackground(() -> {
            long size = Storage.movable(from);
            return () -> {
                if (shelf == null) return;
                if (from.isEmpty() || size == 0) { Toast.makeText(this, t(S.NOTHING_TO_MOVE), Toast.LENGTH_LONG).show(); return; }
                ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.MOVE_CONFIRM, gb(size)), target.getAbsolutePath());
                m.parent = shelfState.menu;
                m.add(t(S.CANCEL), false, () -> showDataHome(3));
                m.add(t(S.GO), false, () -> {
                    ShelfView.Menu wait = new ShelfView.Menu(t(S.MOVE_DATA), target.getAbsolutePath());
                    wait.add(t(S.MOVING), false, null);
                    shelf.showMenu(wait);
                    new Thread(() -> {
                        int moved = 0, left = 0;
                        for (File f : from) { int[] n = Storage.move(f, target); moved += n[0]; left += n[1]; }
                        int mv = moved, lf = left;
                        main.post(() -> {
                            Toast.makeText(this, I18n.f(S.MOVE_DONE, mv) + (lf > 0 ? "\n" + I18n.f(S.MOVE_LEFT, lf) : ""), Toast.LENGTH_LONG).show();
                            if (shelf != null && shelfState.menu == wait) showDataHome(3);
                            quietScan = true;
                            load();
                        });
                    }, "move-data").start();
                });
                shelf.showMenu(m);
            };
        });
    }

    /** Something worth copying changed since the last copy. */
    private volatile boolean copyDirty;
    private final SharedPreferences.OnSharedPreferenceChangeListener copyWatch = (p, k) -> {
        if (k != null && !k.startsWith("copy.") && Config.part(k) != null) copyDirty = true;
    };
    /** While the launcher is on screen, a changed setting or record is copied within about a minute. */
    private final Runnable copyTick = new Runnable() {
        @Override public void run() {
            // the first copy is made without waiting for a change, so existing setups get one too; never on a fresh
            // install before the welcome guide has asked about restoring, or the earlier install's copy would be replaced
            if (prefs.contains("lang") && (copyDirty || prefs.getLong("copy.last", 0) == 0) && prefs.getBoolean("copy.auto", true)) saveCopy(null);
            main.postDelayed(this, 60_000);
        }
    };

    /** Writes the copy of settings and records to DuoLauncher/profile/ (keys only when asked), keeping the newest three. */
    private void saveCopy(Runnable then) {
        java.util.Set<Config.Part> parts = java.util.EnumSet.of(Config.Part.SETTINGS, Config.Part.PLAY, Config.Part.NOTES, Config.Part.AI);
        if (prefs.getBoolean("copy.keys", false)) parts.add(Config.Part.KEYS);
        File dir = new File(Storage.general(volumeRoots()), "profile"), files = getFilesDir();
        copyDirty = false;
        new Thread(() -> {
            try {
                File out = Config.export(prefs, Theme.dir, files, new ArrayList<>(), parts, dir);
                // the newest three are kept; with keys switched off, no older copy keeps them either
                boolean keys = parts.contains(Config.Part.KEYS);
                List<File> all = Backups.list(dir);
                for (int i = 0; i < all.size(); i++) {
                    File f = all.get(i);
                    if (f.equals(out)) continue;
                    if (i >= 3 || (!keys && Config.partsIn(f).contains(Config.Part.KEYS))) f.delete();
                }
                prefs.edit().putLong("copy.last", System.currentTimeMillis()).apply();
            } catch (Exception e) {
                copyDirty = true;   // tried again later
            }
            if (then != null) main.post(then);
        }, "copy").start();
    }

    /** The newest copy of settings and records on any storage, or null. */
    private File findCopy() {
        File best = null;
        for (File v : volumeRoots())
            for (File f : Backups.list(new File(v, "DuoLauncher/profile")))
                if (Config.isConfig(f) && (best == null || f.lastModified() > best.lastModified())) best = f;
        return best;
    }

    private boolean restoreAsked;

    /** First start with a copy found: bring it back (choosing what), or start fresh with the guide. */
    private void showRestore(File copy) {
        top.showMessage(t(S.WELCOME));
        java.text.DateFormat df = android.text.format.DateFormat.getMediumDateFormat(this);
        ShelfView.Menu m = new ShelfView.Menu(t(S.RESTORE_FOUND), I18n.f(S.RESTORE_FROM, df.format(new java.util.Date(copy.lastModified()))));
        m.add(t(S.RESTORE_YES), false, () -> {
            java.util.Set<Config.Part> has = Config.partsIn(copy);
            if (has.isEmpty()) has = java.util.EnumSet.copyOf(Config.SHARE);
            showImportPartsMenu(m, copy, has, java.util.EnumSet.copyOf(has), 0);
        });
        m.add(t(S.RESTORE_NO), false, () -> showGuide(G_LANG));
        shelf.showMenu(m);
    }

    // ---- the welcome guide: language, permissions, what was found, the optional AI, the buttons ----

    private static final int G_LANG = 0, G_SCREENS = 1, G_PERMS = 2, G_FOUND = 3, G_AI = 4, G_KEYS = 5;
    /** The guide page on screen, or -1. */
    private int guideStep = -1;

    /** Shows one page of the guide: the choices below, what they mean on the upper screen; B goes a page back. */
    private void showGuide(int step) {
        if (shelf == null) return;
        guideStep = step;
        if (step == G_LANG) {
            // a fresh install with a copy of earlier settings on a storage: offer it back first
            if (!prefs.contains("lang") && !restoreAsked) {
                File copy = findCopy();
                if (copy != null) { restoreAsked = true; showRestore(copy); return; }
            }
            showLanguageMenu(null, true);
            return;
        }
        if (step == G_SCREENS) {
            // only with two screens; the question is asked once in the guide, on every handheld
            if (pres == null) { showGuide(G_PERMS); return; }
            showScreensQuestion(true);
            return;
        }
        if (step == G_PERMS) {
            top.showMessage(t(S.WELCOME));
            showPermissionsMenu(null);
            if (shelfState.menu != null) shelfState.menu.onBack = () -> showGuide(pres != null ? G_SCREENS : G_LANG);   // B: a page back, as on every page
            return;
        }
        ShelfView.Menu m;
        if (step == G_FOUND) {
            m = new ShelfView.Menu(t(S.GUIDE_FOUND), null);
            if (lib == null || loading) top.showText(t(S.GUIDE_SCANNING));
            else {
                int platforms = 0, games = 0;
                for (Library.Platform p : lib.platforms) {
                    if (p.isCustom() || p.system.equals("ANDROID") || p.system.equals("APPS") || p.system.equals("SHORTCUTS") || Library.UNSORTED.equals(p.system) || p.games.isEmpty()) continue;
                    platforms++;
                    games += p.games.size();
                }
                top.showText(games == 0 ? t(S.GUIDE_NONE_TEXT) : I18n.f(S.GUIDE_FOUND_TEXT, platforms, games));
                // nothing found: the folder picker right here, not three menus away
                if (games == 0) m.add(t(S.ADD_FOLDER), false,
                        () -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER));
            }
            m.add(t(S.NEXT), false, () -> showGuide(G_AI));
            m.add(t(S.PROBLEMS), false, () -> showProblems(m)).hint(t(S.H_PROBLEMS));
        } else if (step == G_AI) {
            m = new ShelfView.Menu(t(S.GUIDE_AI), null);
            top.showText(t(S.GUIDE_AI_TEXT));
            m.add(t(S.LATER), false, () -> showGuide(G_KEYS));
            m.add(t(S.GUIDE_AI_PHONE), false, this::showWifiMenu);
            m.add(t(S.GUIDE_AI_HERE), false, () -> showAiServices(m, 0));
        } else {
            m = new ShelfView.Menu(t(S.GUIDE_KEYS), null);
            top.showText(t(S.GUIDE_KEYS_TEXT));
            m.add(t(S.GUIDE_START), false, this::endGuide);
        }
        if (step != G_KEYS) m.add(t(S.GUIDE_SKIP), false, this::endGuide);
        m.reopen = () -> showGuide(step);
        m.onBack = () -> showGuide(step - 1);
        shelf.showMenu(m);
    }

    private void endGuide() {
        guideStep = -1;
        if (!prefs.contains("lang")) prefs.edit().putString("lang", I18n.code()).apply();
        shelf.closeMenu();
    }

    // ---- one-time tips: a line above the key legend the first time a feature is in reach ----

    /** Where the cursor was last time, so going back home from a folder can be noticed. */
    private boolean focusWasInFolder;

    private void maybeTip(Object item) {
        if (shelf == null) return;
        boolean inFolder = shelfState.current != null;
        if (!inFolder) {
            if (!tipOnce("home", S.TIP_HOME) && focusWasInFolder) tipOnce("homeSelect", S.TIP_HOME_SELECT);
        } else if (Library.UNSORTED.equals(shelfState.current.system)) {
            tipOnce("unsorted", S.TIP_UNSORTED);
        } else if (item instanceof Library.Game && shelf.canReorder()) {
            tipOnce("game", S.TIP_GAME);
        }
        focusWasInFolder = inFolder;
    }

    /** Shows a tip once ever (prefs "tip." + id), with tips on and nothing else in the way; false when it did not. */
    private boolean tipOnce(String id, S text) {
        if (!prefs.getBoolean("tips", true) || shelfState.menu != null || shelf.tipShowing() || prefs.getBoolean("tip." + id, false)) return false;
        prefs.edit().putBoolean("tip." + id, true).apply();
        shelf.showTip(t(text));
        return true;
    }

    private boolean anyTipSeen() {
        for (String k : prefs.getAll().keySet()) if (k.startsWith("tip.")) return true;
        return false;
    }

    /** Back from a system permission page: show the permission list again with the new state. */
    private boolean pendingPermissions;

    private void showLanguageMenu(ShelfView.Menu parent, boolean firstRun) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(firstRun ? t(S.WELCOME) : t(S.LANGUAGE), firstRun ? t(S.LANGUAGE) : null);
        m.parent = parent;
        for (int i = 0; i < I18n.CODES.length; i++) {
            String code = I18n.CODES[i];
            m.add(I18n.NAMES[i], i == I18n.index(), () -> {
                boolean zhBefore = I18n.code().equals("zh-CN");
                I18n.set(code);
                prefs.edit().putString("lang", code).apply();
                // arcade games are named in Chinese only in Simplified Chinese: name them again, quietly
                if (!firstRun && lib != null && zhBefore != code.equals("zh-CN")) { quietScan = true; load(); }
                if (firstRun) showGuide(G_SCREENS); else onSettings();
                if (shelfState.menu != null && !firstRun) onFocus(shelf.selected());
            });
        }
        if (firstRun) m.add(t(S.GUIDE_SKIP), false, this::endGuide);
        if (firstRun) top.showMessage(t(S.WELCOME));
        shelf.showMenu(m);
    }

    private void showAppsMenu(ShelfView.Menu parent, int sel) {
        if (shelf == null) return;
        Set<String> chosen = new HashSet<>(prefs.getStringSet("apps", new HashSet<>()));
        Set<String> moved = new HashSet<>(prefs.getStringSet("asGame", new HashSet<>()));
        ShelfView.Menu m = new ShelfView.Menu(t(S.CHOOSE_APPS), t(S.APPS));
        m.parent = parent;
        List<String[]> apps = Library.launchableApps(this);
        for (int i = 0; i < apps.size(); i++) {
            String pkg = apps.get(i)[1];
            int idx = i;
            // one moved to Android games stays ticked and says where it went; unticking it takes it off the shelf
            boolean inGames = moved.contains(pkg);
            m.add(apps.get(i)[0] + (inGames ? "  ·  " + t(S.ANDROID_GAMES) : ""), inGames || chosen.contains(pkg), () -> {
                if (inGames) { moved.remove(pkg); chosen.remove(pkg); }
                else if (!chosen.remove(pkg)) chosen.add(pkg);
                prefs.edit().putStringSet("apps", chosen).putStringSet("asGame", moved).apply();
                showAppsMenu(parent, idx);
                load();
            });
        }
        m.sel = Math.max(0, Math.min(sel, apps.size() - 1));
        shelf.showMenu(m);
    }

    // ---- tidier names for games that only have their file name ----

    /** A built-in example per rule, for a library that has no name the rule would change. */
    private static final java.util.Map<String, String> NAME_SAMPLES = new java.util.HashMap<>();
    static {
        NAME_SAMPLES.put(NameClean.REGION, "Metroid Fusion (USA, Europe)");
        NAME_SAMPLES.put(NameClean.TAGS, "Super Mario World (Rev 1) [!]");
        NAME_SAMPLES.put(NameClean.NUMBER, "0153 - Golden Sun");
        NAME_SAMPLES.put(NameClean.SPACES, "Final_Fantasy_Tactics");
        NAME_SAMPLES.put(NameClean.ARTICLE, "Legend of Zelda, The - The Minish Cap");
        NAME_SAMPLES.put(NameClean.BRACKETS, "Advance Wars (Europe) (En,Fr,De) [b1]");
    }

    /** File-name titles of the library (the names these rules work on). */
    private List<String> fileTitles() {
        List<String> out = new ArrayList<>();
        if (lib == null) return out;
        Set<String> rules = NameClean.on;
        for (Library.Platform p : lib.platforms)
            for (Library.Game g : p.games) {
                if (g.pkg != null || g.path == null) continue;
                String n = g.path.getName(), ext = Library.extension(n);
                String base = ext.isEmpty() ? n : n.substring(0, n.length() - ext.length() - 1);
                String[] disc = Library.discTag(base);
                String b = disc != null ? disc[0] : base;
                // a game shown under its file name, tidied or not (names from Pegasus, ES-DE or the player stay out)
                if (g.title.equals(b) || g.title.equals(NameClean.apply(b, rules))) out.add(b);
            }
        return out;
    }

    /**
     * The online collections for covers and cheats, each one on or off, and the way files are fetched (GitHub, the
     * jsDelivr mirror, or GitHub then the mirror). Only collections the launcher knows how to read are listed.
     */
    private void showSourcesMenu(ShelfView.Menu parent, int sel) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.SOURCES), t(S.H_SOURCES_DEDUPE));
        m.parent = parent;
        m.onBack = this::onSettings;
        String route = Sources.route();
        S routeName = route.equals("github") ? S.ROUTE_GITHUB : route.equals("cdn") ? S.ROUTE_CDN : S.ROUTE_AUTO;
        m.add(t(S.SRC_ROUTE) + "  ·  " + t(routeName), false, () -> {
            ShelfView.Menu rm = new ShelfView.Menu(t(S.SRC_ROUTE), null);
            rm.parent = m;
            String[] ids = {"auto", "github", "cdn"};
            S[] names = {S.ROUTE_AUTO, S.ROUTE_GITHUB, S.ROUTE_CDN}, hints = {S.H_ROUTE_AUTO, S.H_ROUTE_GITHUB, S.H_ROUTE_CDN};
            for (int i = 0; i < ids.length; i++) {
                String id = ids[i];
                rm.add(t(names[i]), id.equals(route), () -> {
                    if (id.equals("auto")) prefs.edit().remove("srcRoute").apply();
                    else prefs.edit().putString("srcRoute", id).apply();
                    showSourcesMenu(parent, 0);
                }).hint(t(hints[i]));
                if (id.equals(route)) rm.sel = i;
            }
            shelf.showMenu(rm);
        }).hint(t(route.equals("github") ? S.H_ROUTE_GITHUB : route.equals("cdn") ? S.H_ROUTE_CDN : S.H_ROUTE_AUTO));
        String[] ids = {Sources.BOXART, Sources.TITLES, Sources.LOGOS, Sources.LOCAL, Sources.LIBRETRO_CHT, Sources.SHARKIVE,
                Sources.MEGANTR, Sources.SUPERFW, Sources.CWCHEAT};
        S[] labels = {S.SRC_BOXART, S.SRC_TITLES, S.SRC_LOGOS, S.SRC_LOCAL, S.SRC_LIBRETRO, S.SRC_SHARKIVE, S.SRC_MEGANTR,
                S.SRC_SUPERFW, S.SRC_CWCHEAT};
        S[] hints = {S.H_SRC_BOXART, S.H_SRC_TITLES, S.H_SRC_LOGOS, S.H_SRC_LOCAL, S.H_SRC_LIBRETRO, S.H_SRC_SHARKIVE,
                S.H_SRC_MEGANTR, S.H_SRC_SUPERFW, S.H_SRC_CWCHEAT};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            int row = i + 1;
            boolean on = Sources.on(id);
            m.toggle(t(labels[i]), on, () -> {
                Sources.set(id, !on);
                showSourcesMenu(parent, row);
            }).hint(t(hints[i]));
        }
        m.sel = Math.min(sel, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    private void showNameCleanMenu(ShelfView.Menu parent, int sel, boolean[] changed) {
        if (shelf == null) return;
        Set<String> on = new HashSet<>(prefs.getStringSet("nameClean", new HashSet<>()));
        List<String> names = fileTitles();
        int differ = 0;
        for (String n : names) if (!NameClean.apply(n, on).equals(n)) differ++;
        ShelfView.Menu m = new ShelfView.Menu(t(S.NAME_CLEAN), I18n.f(S.NAME_CLEAN_COUNT, differ, names.size()));
        m.parent = parent;
        S[] labels = {S.NC_REGION, S.NC_TAGS, S.NC_NUMBER, S.NC_SPACES, S.NC_ARTICLE, S.NC_BRACKETS};
        for (int i = 0; i < NameClean.RULES.size(); i++) {
            String rule = NameClean.RULES.get(i);
            int idx = i;
            boolean isOn = on.contains(rule);
            m.toggle(t(labels[i]), isOn, () -> {
                if (isOn) on.remove(rule); else on.add(rule);
                prefs.edit().putStringSet("nameClean", new HashSet<>(on)).apply();
                changed[0] = true;
                showNameCleanMenu(parent, idx, changed);
            });
            // live preview: the first of the player's own names this rule changes, with the other rules as they are
            Set<String> with = new HashSet<>(on);
            with.add(rule);
            Set<String> without = new HashSet<>(on);
            without.remove(rule);
            String example = null;
            for (String n : names)
                if (!NameClean.apply(n, with).equals(NameClean.apply(n, without))) { example = n; break; }
            if (example == null) example = NAME_SAMPLES.get(rule);
            m.hint(example + "  →  " + NameClean.apply(example, with));
        }
        boolean arc = prefs.getBoolean("arcadeNames", true);
        int arcRow = m.labels.size();
        m.toggle(t(S.ARCADE_NAMES), arc, () -> {
            prefs.edit().putBoolean("arcadeNames", !arc).apply();
            changed[0] = true;
            showNameCleanMenu(parent, arcRow, changed);
        }).hint("sf2  →  Street Fighter II: The World Warrior");
        boolean zh = prefs.getBoolean("zhNames", true);
        int zhRow = m.labels.size();
        m.toggle(t(S.ZH_NAMES), zh, () -> {
            prefs.edit().putBoolean("zhNames", !zh).apply();
            changed[0] = true;
            showNameCleanMenu(parent, zhRow, changed);
        }).hint(t(S.H_ZH_NAMES));
        int changes = differ;
        if (changes > 0) m.add(I18n.f(S.NC_SHOW_ALL, changes), false, () -> {
            ShelfView.Menu all = new ShelfView.Menu(I18n.f(S.NC_SHOW_ALL, changes), null);
            all.parent = m;
            for (String n : names) {
                String after = NameClean.apply(n, on);
                if (!after.equals(n)) all.add(after, false, null).hint(n);
            }
            shelf.showMenu(all);
        }).hint(t(S.H_NC_SHOW_ALL));
        m.sel = Math.min(sel, m.labels.size() - 1);
        // the names are given during the scan: look again once the player leaves, if anything changed
        m.onBack = () -> {
            shelf.closeMenu();
            if (changed[0]) { new File(getFilesDir(), "library.cache").delete(); load(); }
            onSettings();
        };
        shelf.showMenu(m);
    }

    private void showFoldersMenu(ShelfView.Menu parent) {
        if (shelf == null) return;
        boolean auto = prefs.getBoolean("autoFind", true);
        ShelfView.Menu m = new ShelfView.Menu(t(S.GAME_FOLDERS), null);
        m.parent = parent;
        m.add(t(S.AUTO_FIND) + "  ·  " + t(auto ? S.ON : S.OFF), false, () -> {
            prefs.edit().putBoolean("autoFind", !auto).apply();
            showFoldersMenu(parent);
            load();
        }).hint(t(S.H_AUTO_FIND));
        for (String f : folders()) m.add("▸ " + f, false, () -> showFolderMenu(m, f));
        m.add(t(S.ADD_FOLDER), false, () -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER));
        m.add(t(S.RESCAN), false, () -> {
            shelf.closeMenu();
            load();
        });
        shelf.showMenu(m);
    }

    private void showFolderMenu(ShelfView.Menu parent, String folder) {
        ShelfView.Menu m = new ShelfView.Menu(new java.io.File(folder).getName(), folder);
        m.parent = parent;
        m.add(t(S.REMOVE_FOLDER), false, () -> {
            List<String> fs = folders();
            fs.remove(folder);
            setFolders(fs);
            showFoldersMenu(parent.parent);
            load();
        });
        shelf.showMenu(m);
    }

    /** Turns a document-tree id such as "4A21-0000:Roms/GBA" or "primary:Games" into a file path. */
    private static String treeToPath(Uri tree) {
        String id = DocumentsContract.getTreeDocumentId(tree);
        int c = id.indexOf(':');
        if (c < 0) return null;
        String vol = id.substring(0, c), rel = id.substring(c + 1);
        String root = vol.equals("primary") ? Environment.getExternalStorageDirectory().getAbsolutePath() : "/storage/" + vol;
        return rel.isEmpty() ? root : root + "/" + rel;
    }

    private void showAppearanceMenu(ShelfView.Menu parent) {
        if (shelf == null || lib == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.APPEARANCE), null);
        m.parent = parent;
        for (Library.Platform p : lib.platforms) m.add(p.title(), false, () -> showPlatformLookMenu(m, p));
        shelf.showMenu(m);
    }

    private void showPlatformLookMenu(ShelfView.Menu parent, Library.Platform p) {
        if (shelf == null) return;
        boolean customConsole = Theme.isCustom(p.name, Theme.CONSOLE), customBg = Theme.isCustom(p.name, Theme.BACKGROUND);
        String state = t(S.CONSOLE_IMAGE) + ": " + t(customConsole ? S.CUSTOM : S.DEFAULT)
                + "   " + t(S.BACKGROUND_IMAGE) + ": " + t(customBg ? S.CUSTOM : S.DEFAULT);
        ShelfView.Menu m = new ShelfView.Menu(p.title(), state);
        m.parent = parent;
        m.add(t(S.CONSOLE_IMAGE) + " · " + t(S.PICK_IMAGE), false, () -> pickImage(p, Theme.CONSOLE));
        m.add(t(S.CONSOLE_IMAGE) + " · " + t(S.BUILTIN_ICONS), false, () -> showBuiltinIcons(m, p, () -> {
            top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
            showPlatformLookMenu(parent, p);
        }));
        if (customConsole) m.add(t(S.CONSOLE_IMAGE) + " · " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(p.name, Theme.CONSOLE);
            top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
            showPlatformLookMenu(parent, p);
        });
        m.add(t(S.CONSOLE_IMAGE) + " · ✦ " + t(S.AI_MAKE), false, () -> aiPicture(p, Theme.CONSOLE, () -> showPlatformLookMenu(parent, p)));
        boolean customDark = Theme.isCustom(p.name, Theme.BACKGROUND_DARK);
        m.add(t(S.BACKGROUND_LIGHT) + " · " + t(S.PICK_IMAGE), false, () -> pickImage(p, Theme.BACKGROUND));
        m.add(t(S.BACKGROUND_LIGHT) + " · ✦ " + t(S.AI_MAKE), false, () -> aiPicture(p, Theme.BACKGROUND, () -> showPlatformLookMenu(parent, p)));
        if (customBg) m.add(t(S.BACKGROUND_LIGHT) + " · " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(p.name, Theme.BACKGROUND);
            top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
            showPlatformLookMenu(parent, p);
        });
        m.add(t(S.BACKGROUND_DARK) + " · " + t(S.PICK_IMAGE), false, () -> pickImage(p, Theme.BACKGROUND_DARK));
        m.add(t(S.BACKGROUND_DARK) + " · ✦ " + t(S.AI_FROM_LIGHT), false,
                () -> aiDarkCut(p.name, Theme.lightBackdrop(p.name, p.backdropType()), () -> showPlatformLookMenu(parent, p)));
        if (customDark) m.add(t(S.BACKGROUND_DARK) + " · " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(p.name, Theme.BACKGROUND_DARK);
            top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
            showPlatformLookMenu(parent, p);
        });
        if (!p.isCustom()) m.add(t(S.COLOR), false, p.accent(), null, () -> showPlatformColors(m, p));
        shelf.showMenu(m);
        // preview this platform on the upper screen while its look is being edited
        top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
    }

    /** Folder colour of a platform; stored as "pcolor:<name>", 0 = the theme's or built-in colour. */
    private void showPlatformColors(ShelfView.Menu parent, Library.Platform p) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.COLOR), p.title());
        m.parent = parent;
        int cur = prefs.getInt("pcolor:" + p.name, 0);
        m.add(t(S.RESET_DEFAULT), cur == 0, () -> setPlatformColor(p, 0, parent));
        for (int c : Theme.SWATCHES) m.add(colorName(c), c == cur, c, null, () -> setPlatformColor(p, c, parent));
        shelf.showMenu(m);
    }

    private void setPlatformColor(Library.Platform p, int c, ShelfView.Menu parent) {
        if (c == 0) prefs.edit().remove("pcolor:" + p.name).apply(); else prefs.edit().putInt("pcolor:" + p.name, c).apply();
        p.color = c;
        top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
        showPlatformLookMenu(parent.parent, p);
    }

    /** Settings → Look: the player's own picture behind the lower screen, light and dark. */
    private void showLowerBgMenu(ShelfView.Menu parent) {
        if (shelf == null) return;
        Library.Platform lp = new Library.Platform();
        lp.name = Theme.LOWER;
        lp.system = "CUSTOM";
        lp.label = t(S.LOWER_BG);
        ShelfView.Menu m = new ShelfView.Menu(t(S.LOWER_BG), t(S.H_LOWER_BG));
        m.parent = parent;
        Runnable changed = () -> { Theme.forgetPlatform(Theme.LOWER); if (shelf != null) { shelf.invalidate(); reopenLowerBg(); } };
        m.add(t(S.BACKGROUND_LIGHT) + "  ·  " + t(S.PICK_IMAGE), false, () -> pickImage(lp, Theme.BACKGROUND));
        m.add(t(S.BACKGROUND_LIGHT) + "  ·  ✦ " + t(S.AI_MAKE), false, () -> { shelf.closeMenu(); aiPicture(lp, Theme.BACKGROUND, changed); });
        if (Theme.isCustom(Theme.LOWER, Theme.BACKGROUND)) m.add(t(S.BACKGROUND_LIGHT) + "  ·  " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(Theme.LOWER, Theme.BACKGROUND);
            changed.run();
        });
        m.add(t(S.BACKGROUND_DARK) + "  ·  " + t(S.PICK_IMAGE), false, () -> pickImage(lp, Theme.BACKGROUND_DARK));
        Bitmap light = Theme.lower(false);
        if (light != null) m.add(t(S.BACKGROUND_DARK) + "  ·  ✦ " + t(S.AI_FROM_LIGHT), false, () -> { shelf.closeMenu(); aiDarkCut(Theme.LOWER, light, changed); });
        if (Theme.isCustom(Theme.LOWER, Theme.BACKGROUND_DARK)) m.add(t(S.BACKGROUND_DARK) + "  ·  " + t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(Theme.LOWER, Theme.BACKGROUND_DARK);
            changed.run();
        });
        shelf.showMenu(m);
    }

    /** Settings → Look: the launcher's logo, the player's own picture or one drawn by the image service. */
    private void showLogoMenu(ShelfView.Menu parent) {
        if (shelf == null) return;
        Library.Platform lp = new Library.Platform();
        lp.name = Theme.LOGO;
        lp.system = "CUSTOM";
        lp.label = t(S.OWN_LOGO);
        ShelfView.Menu m = new ShelfView.Menu(t(S.OWN_LOGO), t(S.H_OWN_LOGO));
        m.parent = parent;
        Runnable changed = () -> { Theme.forgetPlatform(Theme.LOGO); reopenLogo(); };
        // the built-in logo: the current one or the first (cute) one; the player's own picture still comes first
        m.add(t(S.LOGO_BUILTIN) + "  ·  " + t(Theme.classicLogo ? S.LOGO_CLASSIC : S.LOGO_NEW), false, () -> {
            Theme.classicLogo = !Theme.classicLogo;
            prefs.edit().putBoolean("classicLogo", Theme.classicLogo).apply();
            changed.run();
        });
        // the icon on Android's own home screen and app drawer: current or first; the launcher shows the new one soon after
        m.add(t(S.APP_ICON) + "  ·  " + t(classicAppIcon() ? S.LOGO_CLASSIC : S.LOGO_NEW), false, () -> {
            askClassicAppIcon(!classicAppIcon());
        });
        m.add(t(S.PICK_IMAGE), false, () -> pickImage(lp, Theme.CONSOLE));
        m.add("✦ " + t(S.AI_MAKE), false, () -> { shelf.closeMenu(); aiPicture(lp, Theme.CONSOLE, changed); });
        if (Theme.isCustom(Theme.LOGO, Theme.CONSOLE)) m.add(t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(Theme.LOGO, Theme.CONSOLE);
            changed.run();
        });
        shelf.showMenu(m);
        top.showMessage(settingsStatus());
    }

    /** Whether the app-drawer entry with the first app icon is the one turned on (AndroidManifest: .IconClassic). */
    private boolean classicAppIcon() {
        return getPackageManager().getComponentEnabledSetting(new android.content.ComponentName(this, getPackageName() + ".IconClassic"))
                == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    /**
     * The app icon is switched from a fresh start: Android closes every page that was opened through the entry being
     * turned off (from the app drawer that is .IconNew or .IconClassic), so the launcher first starts again as itself,
     * then switches (applyAppIcon) and comes back to this menu.
     */
    private void askClassicAppIcon(boolean classic) {
        if (!openedFromAppDrawer()) {   // opened as the home app: nothing of ours is closed, so switch at once
            setClassicAppIcon(classic);
            reopenLogo();
            return;
        }
        prefs.edit().putString("appIconWant", classic ? "classic" : "new").commit();
        // the old task goes first: Android would keep reusing it (its root is the entry being turned off) and close it again
        android.content.Context app = getApplicationContext();
        finishAndRemoveTask();
        app.startActivity(new Intent(app, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Whether this task was started from an app-drawer entry (.IconNew / .IconClassic) rather than as the home app. */
    private boolean openedFromAppDrawer() {
        try {
            for (android.app.ActivityManager.AppTask t : ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getAppTasks()) {
                android.content.ComponentName c = t.getTaskInfo().baseIntent.getComponent();
                if (c != null && c.getClassName().contains(".Icon")) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /** A switch asked for before the restart: done now, and the logo menu opens again once the shelf is up. */
    private void applyAppIcon() {
        String want = prefs.getString("appIconWant", null);
        if (want == null) return;
        prefs.edit().remove("appIconWant").apply();
        setClassicAppIcon(want.equals("classic"));
        reopenLogoAtStart = true;
    }

    private boolean reopenLogoAtStart;

    private void maybeReopenLogo() {
        if (!reopenLogoAtStart || pres == null || shelf == null || guideStep >= 0) return;
        reopenLogoAtStart = false;
        reopenLogo();
    }

    /** Turns on the entry with the wanted icon first, then the other off, so the app never leaves the app drawer. */
    private void setClassicAppIcon(boolean classic) {
        android.content.pm.PackageManager pm = getPackageManager();
        String on = classic ? ".IconClassic" : ".IconNew", off = classic ? ".IconNew" : ".IconClassic";
        try {
            pm.setComponentEnabledSetting(new android.content.ComponentName(this, getPackageName() + on),
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED, android.content.pm.PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(new android.content.ComponentName(this, getPackageName() + off),
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.DONT_KILL_APP);
        } catch (Exception ignored) {
        }
    }

    private void reopenLogo() {
        onSettings();
        showLogoMenu(shelfState.menu);
    }

    /** Settings again (its row says whether a picture is set), then the lower-screen picture menu on top. */
    private void reopenLowerBg() {
        onSettings();
        showLowerBgMenu(shelfState.menu);
    }

    private void pickImage(Library.Platform p, String kind) {
        pickPlatform = p.name;
        pickKind = kind;
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        startActivityForResult(it, PICK_IMAGE);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == PICK_SHORTCUT) { if (res == RESULT_OK && data != null) tookShortcut(data); return; }
        if (req == PICK_FOLDER && res == RESULT_OK && data != null && data.getData() != null) {
            String path = treeToPath(data.getData());
            List<String> fs = folders();
            if (path != null && !fs.contains(path)) {
                fs.add(path);
                setFolders(fs);
            }
            final ShelfView.Menu parent = shelfState.menu != null ? shelfState.menu.parent : null;
            // from the welcome guide: back to its page, which shows the new count once the scan is done
            if (guideStep == G_FOUND) main.post(() -> showGuide(G_FOUND));
            else main.post(() -> showFoldersMenu(parent));
            load();
            return;
        }
        if (req != PICK_IMAGE || res != RESULT_OK || data == null || data.getData() == null || pickPlatform == null) return;
        boolean ok = false;
        try (InputStream in = getContentResolver().openInputStream(data.getData())) {
            ok = in != null && Theme.save(pickPlatform, pickKind, in);
            if (ok) Theme.forgetPlatform(pickPlatform);
        } catch (Exception ignored) {
        }
        Toast.makeText(this, ok ? t(S.SAVED) : t(S.IMAGE_FAILED), Toast.LENGTH_SHORT).show();
        Library.Platform p = null;
        if (lib != null) for (Library.Platform x : lib.platforms) if (x.name.equals(pickPlatform)) p = x;
        final Library.Platform fp = p;
        final ShelfView.Menu parent = shelfState.menu != null ? shelfState.menu.parent : null;
        // the shelf is recreated in onResume; rebuild the menu once it is back
        if (fp != null && fp.isCustom()) {
            Theme.forgetPlatform(fp.name);
            main.post(() -> { foldersChanged(); Library.Platform f = folder(idOf(fp)); if (f != null) onEditFolder(f); });
        } else if (fp != null) {
            main.post(() -> showPlatformLookMenu(parent, fp));
        } else if (Theme.LOGO.equals(pickPlatform)) {
            main.post(this::reopenLogo);
        } else if (Theme.LOWER.equals(pickPlatform)) {
            main.post(() -> { if (shelf != null) { shelf.invalidate(); reopenLowerBg(); } });
        }
    }

    private String versionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "";
        }
    }

    // ---- search ----

    /** Platform the search is limited to (opened from inside a platform), or null for all platforms. */
    private Library.Platform searchScope;

    /** The gamepad keyboard on the upper screen while searching, else null. */
    private PadKeyboard kb;
    /** What the search is for: typed text and a genre (either may be empty). */
    private String searchText = "", searchGenre;

    @Override public void onSearch() {
        if (lib == null || top == null) return;
        closeChat();
        TopView.extra.clear();
        Library.Platform cur = shelfState.current;
        if (cur != shelfState.results) searchScope = cur == null || cur == shelfState.recent || shelf.isPseudo(cur) ? null : cur;
        if (cur != shelfState.results) { searchText = ""; searchGenre = null; }
        prepareSearchIndex();
        java.util.Set<String> have = new HashSet<>();
        for (Library.Game g : lib.byKey.values()) if (g.genre != null) have.add(g.genre);
        List<String> genres = new ArrayList<>();
        for (String id : Genres.IDS) if (have.contains(id)) genres.add(id);
        kb = new PadKeyboard(this, searchText, searchGenre, searchHistory(), genres, new PadKeyboard.Host() {
            @Override public void onQuery(String text, String genre) {
                searchText = text;
                searchGenre = genre;
                search(text);
            }
            @Override public void onClose() { closeKeyboard(); }
            @Override public void onSystemKeyboard(String text) {
                closeKeyboard();
                systemSearch();
            }
            @Override public void onCue(int cue) { MainActivity.this.onCue(cue); }
            @Override public void onForget(String search) {
                List<String> h = searchHistory();
                h.remove(search);
                prefs.edit().putString("searchHistory", String.join("\n", h)).apply();
            }
            @Override public int resultCount() { return shelfState.results.games.size(); }
        });
        top.setOverlay(kb);
        shelfState.typing = true;
        if (shelf != null) shelf.invalidate();
        if (!searchText.isEmpty() || searchGenre != null) search(searchText);
    }

    private void closeKeyboard() {
        if (kb == null) return;
        rememberSearch(searchText.trim());
        kb = null;
        shelfState.typing = false;
        if (shelf != null) shelf.invalidate();
        stopRepeat();
        if (top != null) top.setOverlay(null);
        if (shelf != null) onFocus(shelf.selected());
    }

    /** The system's own keyboard (for typing Chinese characters), in a dialog on the upper screen. */
    private void systemSearch() {
        if (lib == null) return;
        int theme = Palette.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        android.content.Context dc = new android.view.ContextThemeWrapper(this, theme);
        EditText field = new EditText(dc);
        field.setSingleLine(true);
        // keep the dialog visible above the keyboard instead of the full-screen landscape editor
        field.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_ACTION_DONE);
        field.setHint(t(S.SEARCH_HINT));
        field.setText(searchText);
        field.setSelection(field.getText().length());
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { searchText = s.toString(); search(searchText); }
        });
        // recent searches as one tappable row under the field
        android.widget.LinearLayout box = new android.widget.LinearLayout(dc);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(field);
        List<String> history = searchHistory();
        if (!history.isEmpty()) {
            android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(dc);
            android.widget.LinearLayout row = new android.widget.LinearLayout(dc);
            for (String h : history) row.addView(chip(dc, h, () -> field.setText(h)));
            row.addView(chip(dc, "✕ " + t(S.CLEAR_HISTORY), () -> {
                prefs.edit().remove("searchHistory").apply();
                hs.setVisibility(android.view.View.GONE);
            }));
            hs.addView(row);
            box.addView(hs);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this, theme)
                .setTitle(searchScope == null ? t(S.SEARCH) : t(S.SEARCH_IN) + "  " + searchScope.title())
                .setView(box)
                .setPositiveButton(t(S.DONE), null);
        if (searchScope != null) b.setNeutralButton(t(S.ALL_PLATFORMS), null);
        AlertDialog d = b.create();
        padKeys(d);
        d.setOnShowListener(x -> {
            field.requestFocus();
            d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            if (searchScope != null) d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                searchScope = null;
                d.setTitle(t(S.SEARCH));
                v.setVisibility(android.view.View.GONE);
                search(field.getText().toString());
            });
        });
        d.setOnDismissListener(x -> rememberSearch(field.getText().toString().trim()));
        field.setOnEditorActionListener((v, action, ev) -> {
            if (ev != null && ev.getAction() != KeyEvent.ACTION_DOWN) return true;   // a hardware Enter calls this on down and up
            d.dismiss();
            return true;
        });
        d.show();
        prepareSearchIndex();
    }

    private android.widget.TextView chip(android.content.Context c, String s, Runnable onTap) {
        android.widget.TextView v = new android.widget.TextView(c);
        float dp = getResources().getDisplayMetrics().density;
        v.setText(s);
        v.setTextSize(14);
        v.setPadding(Math.round(12 * dp), Math.round(6 * dp), Math.round(12 * dp), Math.round(6 * dp));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(16 * dp);
        bg.setColor(Palette.dark ? 0x33FFFFFF : 0x14000000);
        v.setBackground(bg);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(0, Math.round(8 * dp), Math.round(8 * dp), 0);
        v.setLayoutParams(lp);
        v.setOnClickListener(x -> onTap.run());
        return v;
    }

    private List<String> searchHistory() {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString("searchHistory", "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private void rememberSearch(String q) {
        if (q.isEmpty() || shelfState.results.games.isEmpty()) return;
        List<String> h = searchHistory();
        h.remove(q);
        h.add(0, q);
        while (h.size() > 8) h.remove(h.size() - 1);
        prefs.edit().putString("searchHistory", String.join("\n", h)).apply();
    }

    /** Pinyin of every title ("koudaiyaoguai") and its initials ("kdyg"), built once in the background. */
    private final java.util.Map<Library.Game, String[]> pinyin = new java.util.concurrent.ConcurrentHashMap<>();
    private boolean indexing;

    private void prepareSearchIndex() {
        if (indexing || lib == null) return;
        indexing = true;
        List<Library.Game> all = new ArrayList<>(lib.byKey.values());
        new Thread(() -> {
            android.icu.text.Transliterator tr = android.icu.text.Transliterator.getInstance("Han-Latin; Latin-ASCII; Lower");
            for (Library.Game g : all) {
                if (pinyin.containsKey(g)) continue;
                String full = tr.transliterate(g.title);
                StringBuilder ini = new StringBuilder(), joined = new StringBuilder(), words = new StringBuilder();
                for (String w : full.split("[^a-z0-9]+")) {
                    if (w.isEmpty()) continue;
                    ini.append(w.charAt(0));
                    joined.append(w);
                    words.append(w).append(' ');
                }
                pinyin.put(g, new String[]{joined.toString(), ini.toString(), words.toString().trim()});
            }
            main.post(() -> { indexing = false; if (shelfState.current == shelfState.results && shelfState.listTitle == null
                    && (!searchText.isEmpty() || searchGenre != null)) search(searchText); });   // an AI pick is no search: kept
        }, "pinyin").start();
    }

    /** True when q is the beginnings of consecutive syllables (or words): "mlao", "malao", "mla" all find "ma li ao". */
    private static boolean syllablePrefixes(String q, String[] syl) {
        for (int start = 0; start < syl.length; start++) if (prefixesFrom(q, 0, syl, start)) return true;
        return false;
    }

    private static boolean prefixesFrom(String q, int qi, String[] syl, int si) {
        if (qi == q.length()) return true;
        if (si >= syl.length) return false;
        String s = syl[si];
        for (int len = Math.min(s.length(), q.length() - qi); len >= 1; len--)
            if (s.regionMatches(0, q, qi, len) && prefixesFrom(q, qi + len, syl, si + 1)) return true;
        return false;
    }

    private void search(String q) {
        if (shelf == null || lib == null) return;
        String needle = q.trim().toLowerCase(Locale.ROOT);
        String genre = searchGenre;
        String label = genre == null ? q.trim() : Genres.name(genre) + (needle.isEmpty() ? "" : " · " + q.trim());
        if (needle.isEmpty() && genre == null) {
            shelf.showResults("", new ArrayList<>());
            return;
        }
        String compact = needle.replaceAll("[^a-z0-9]", "");
        boolean latin = compact.length() == needle.replace(" ", "").length();
        java.util.LinkedHashSet<Library.Game> hits = new java.util.LinkedHashSet<>();
        List<Library.Platform> where = new ArrayList<>();
        if (searchScope != null) where.add(searchScope); else where.addAll(lib.platforms);
        for (Library.Platform p : where)
            for (Library.Game g : p.games) {
                if (genre != null && !genre.equals(g.genre)) continue;
                if (needle.isEmpty()) { hits.add(g); continue; }
                if (g.title.toLowerCase(Locale.ROOT).contains(needle) || g.file.toLowerCase(Locale.ROOT).contains(needle)
                        || g.original != null && g.original.toLowerCase(Locale.ROOT).contains(needle)) { hits.add(g); continue; }
                // Latin letters also match Chinese titles by pinyin: "kdyg" or "koudai" finds 口袋妖怪
                String[] py = latin && !compact.isEmpty() ? pinyin.get(g) : null;
                if (py != null && (py[1].startsWith(compact) || py[1].contains(compact) && compact.length() >= 2 || py[0].contains(compact)
                        || compact.length() >= 2 && syllablePrefixes(compact, py[2].split(" ")))) hits.add(g);
            }
        shelf.showResults(label, new ArrayList<>(hits));
    }

    // ---- custom folders: stored as cf.ids = "id,id" and cf.<id>.name|color|art|bg|items ----

    private static final int[] FOLDER_COLORS = {0xFF6C5CE7, 0xFFE8463E, 0xFFF2A93B, 0xFF2E9E5B, 0xFF1FA99B,
            0xFF2F8BFF, 0xFF3A4FA3, 0xFFD6458F, 0xFF6D8299, 0xFF37474F};
    private static final String[] ART = {"folder", "favorites", "recent", "android", "apps", "search", "settings",
            "3ds", "nds", "gba", "gbc", "gb", "nes", "snes", "n64", "gc", "wii", "md", "ps1", "ps2", "ps3", "ps4", "ps5",
            "psp", "psv", "switch", "xbox", "xbox360", "xboxsx"};

    private List<String> folderIds() {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString("cf.ids", "").split(",")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private static String fk(String id, String k) { return "cf." + id + "." + k; }

    private static String idOf(Library.Platform p) { return p.name.substring("custom-".length()); }

    private List<String> folderItems(String id) {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString(fk(id, "items"), "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    /** Puts the user's folders (from prefs) at the front of the platform list. */
    private void applyCustomFolders() {
        if (lib == null) return;
        lib.platforms.removeIf(Library.Platform::isCustom);
        int at = 0;
        for (String id : folderIds()) {
            Library.Platform p = new Library.Platform();
            p.name = "custom-" + id;
            p.system = "CUSTOM";
            p.label = prefs.getString(fk(id, "name"), t(S.MY_FOLDER));
            p.color = prefs.getInt(fk(id, "color"), FOLDER_COLORS[0]);
            p.art = folderArt(id);
            p.bgArt = prefs.getString(fk(id, "bg"), "custom");
            p.smart = prefs.getString(fk(id, "smart"), null);
            // a smart folder still called by its default name (in whatever language it was made) follows the UI language
            if (p.smart != null && I18n.anyLanguage(smartKey(p.smart), p.label)) p.label = smartName(p.smart);
            if (p.smart != null) p.games.addAll(smartGames(p.smart));
            else for (String k : folderItems(id)) {
                Library.Game g = lib.byKey.get(k);
                if (g != null && !hiddenGames.contains(k)) p.games.add(g);
            }
            lib.platforms.add(at++, p);
        }
    }

    /** A folder's icon by name; "custom" is the plain folder (its picture with a plus now means "new" only). */
    private String folderArt(String id) {
        String a = prefs.getString(fk(id, "art"), "custom");
        return a.equals("custom") ? "folder" : a;
    }

    private Library.Platform folder(String id) {
        if (lib != null) for (Library.Platform p : lib.platforms) if (p.name.equals("custom-" + id)) return p;
        return null;
    }

    private void foldersChanged() {
        applyCustomFolders();
        if (shelf != null) shelf.refresh();
    }

    /** A dialog's field, lined up with the dialog's title instead of touching its edges. */
    private android.view.View inset(android.view.View field) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(field.getContext());
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(field);
        return box;
    }

    /** Text input on the upper screen. */
    private void askText(String title, String initial, java.util.function.Consumer<String> done) {
        int theme = Palette.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        // the field takes its text colour from the dialog's theme, not the launcher's (which made it pale on a light dialog)
        EditText field = new EditText(new android.view.ContextThemeWrapper(this, theme));
        field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_ACTION_DONE);
        field.setText(initial);
        field.selectAll();
        AlertDialog d = new AlertDialog.Builder(this, theme).setTitle(title).setView(inset(field))
                .setPositiveButton(t(S.DONE), (x, w) -> {
                    String s = field.getText().toString().trim();
                    if (!s.isEmpty()) done.accept(s);
                }).create();
        d.setOnShowListener(x -> {
            field.requestFocus();
            d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        });
        field.setOnEditorActionListener((v, a, e) -> {
            // a hardware Enter (keyboard, pad, adb) calls this on key down and again on key up: answer once, or a
            // chat question went out twice
            if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
            d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
        d.setOnDismissListener(x -> { if (askDialog == d) askDialog = null; });
        askDialog = d;
        padKeys(d);
        d.show();
    }

    /**
     * The text prompt open now. It opens on the launcher's own screen, while the gamepad may still be sending its keys
     * to the other one (where the menu was): there B closes it and A confirms it, and the menu behind stays put.
     */
    private AlertDialog askDialog;

    private boolean askDialogKey(int code, KeyEvent e) {
        AlertDialog d = askDialog;
        if (d == null || !d.isShowing()) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            if (code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE) d.dismiss();
            else if (code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_DPAD_CENTER) {
                android.widget.Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE);
                if (ok != null) ok.performClick();
            }
        }
        return true;
    }

    /**
     * Gamepad keys inside a text prompt. The prompt is a window of its own, so the keys pressed while it is open reach
     * it and never this activity: B left it standing on the upper screen. B (or Esc) closes it, A confirms it.
     */
    private void padKeys(AlertDialog d) {
        d.setOnKeyListener((di, code, e) -> {
            int k = remap(code);
            boolean back = k == KeyEvent.KEYCODE_BUTTON_B || k == KeyEvent.KEYCODE_ESCAPE, ok = k == KeyEvent.KEYCODE_BUTTON_A;
            if (!back && !ok) return false;
            // A confirms only from the text field; on a list row or a button it is that row's or button's own press
            if (ok && d.getCurrentFocus() != null && !(d.getCurrentFocus() instanceof EditText)) return false;
            if (e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() > 0) return true;
            if (back) { di.cancel(); return true; }
            android.widget.Button b = d.getButton(AlertDialog.BUTTON_POSITIVE);
            if (b != null && b.getVisibility() == android.view.View.VISIBLE) b.performClick(); else di.dismiss();
            return true;
        });
    }

    private String createFolder(String name) {
        String id = Long.toString(System.currentTimeMillis(), 36);
        List<String> ids = folderIds();
        ids.add(id);
        prefs.edit().putString("cf.ids", String.join(",", ids)).putString(fk(id, "name"), name)
                .putInt(fk(id, "color"), FOLDER_COLORS[(ids.size() - 1) % FOLDER_COLORS.length]).apply();
        return id;
    }

    /** The home page's New tile: a folder, or a shortcut that goes straight onto the home page. */
    @Override public void onAddFolder() {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.NEW_ITEM), null);
        m.add(t(S.NEW_FOLDER) + "  ›", false, () -> showNewFolderMenu(m)).hint(t(S.H_NEW_FOLDER));
        m.add(t(S.NEW_CUT_HOME) + "  ›", false, () -> { pinNextShortcut = true; showShortcutMakers(m); }).hint(t(S.H_NEW_CUT_HOME));
        shelf.showMenu(m);
    }

    /** Set while a shortcut is being made from the New tile: once it is in the library it is put on the home page too. */
    private boolean pinNextShortcut;
    private Set<String> cutsBefore;

    @Override public void onPinHome(Library.Game g, boolean pin) {
        shelfState.homePins.remove(g.key());
        if (pin) shelfState.homePins.add(g.key());
        prefs.edit().putString("homePins", String.join("\n", shelfState.homePins)).apply();
        if (pin) Toast.makeText(this, I18n.f(S.ADDED_TO, t(S.HOME)), Toast.LENGTH_SHORT).show();
        if (shelf != null) shelf.refresh();
    }

    /** The shortcuts in the library now, by key. */
    private Set<String> cutGameKeys(Library l) {
        Set<String> out = new HashSet<>();
        if (l != null) for (Library.Platform p : l.platforms) if ("SHORTCUTS".equals(p.system)) for (Library.Game g : p.games) out.add(g.key());
        return out;
    }

    private void showNewFolderMenu(ShelfView.Menu parent) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.NEW_FOLDER), t(S.SMART_HINT));
        m.parent = parent;
        m.add(t(S.PLAIN_FOLDER), false, this::addPlainFolder);
        String[] kinds = {"new", "unplayed", "most", "playing", "wish", "done", "top"};
        for (String k : kinds) m.add(smartName(k), false, () -> {
            String id = createFolder(smartName(k));
            prefs.edit().putString(fk(id, "smart"), k).putString(fk(id, "art"), k.equals("most") ? "recent" : "custom").apply();
            shelf.closeMenu();
            foldersChanged();
            Library.Platform p = folder(id);
            if (p != null) shelf.select(p);
        });
        shelf.showMenu(m);
    }

    private static String smartName(String kind) { return t(smartKey(kind)); }

    private static S smartKey(String kind) {
        switch (kind) {
            case "new": return S.SMART_NEW;
            case "unplayed": return S.SMART_UNPLAYED;
            case "playing": return S.STATUS_PLAYING;
            case "wish": return S.STATUS_WISH;
            case "done": return S.STATUS_DONE;
            case "top": return S.SMART_TOP;
            default: return S.SMART_MOST;
        }
    }

    /** Games for a smart folder: added in the last 30 days, never played, or the most played. */
    private List<Library.Game> smartGames(String kind) {
        List<Library.Game> out = new ArrayList<>();
        java.util.Set<Library.Game> seen = new HashSet<>();
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom()) continue;
            for (Library.Game g : p.games) if (g.pkg == null && seen.add(g)) out.add(g);
        }
        long now = System.currentTimeMillis();
        switch (kind) {
            case "new": {
                java.util.Map<String, Long> first = firstSeen();
                out.removeIf(g -> { Long t0 = first.get(g.key()); return t0 == null || now - t0 > 30L * 86_400_000L; });
                out.sort((a, b) -> Long.compare(first.get(b.key()), first.get(a.key())));
                break;
            }
            case "unplayed":
                out.removeIf(g -> prefs.getLong("time:" + g.key(), 0) > 0 || prefs.getLong("last:" + g.key(), 0) > 0);
                break;
            case "playing":
            case "wish":
            case "done":
                out.removeIf(g -> !kind.equals(prefs.getString("status:" + g.key(), "")));
                out.sort((a, b) -> Long.compare(prefs.getLong("last:" + b.key(), 0), prefs.getLong("last:" + a.key(), 0)));
                break;
            case "top":
                out.removeIf(g -> prefs.getInt("rating:" + g.key(), 0) < 4);
                out.sort((a, b) -> Integer.compare(prefs.getInt("rating:" + b.key(), 0), prefs.getInt("rating:" + a.key(), 0)));
                break;
            default:
                out.removeIf(g -> prefs.getLong("time:" + g.key(), 0) < 60_000);
                out.sort((a, b) -> Long.compare(prefs.getLong("time:" + b.key(), 0), prefs.getLong("time:" + a.key(), 0)));
                while (out.size() > 30) out.remove(out.size() - 1);
        }
        return out;
    }

    // ---- when each game was first seen, for "recently added" ----

    private java.util.Map<String, Long> firstSeenCache;

    private java.util.Map<String, Long> firstSeen() {
        if (firstSeenCache != null) return firstSeenCache;
        java.util.Map<String, Long> m = new java.util.HashMap<>();
        File f = new File(getFilesDir(), "firstseen.txt");
        if (f.isFile()) {
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), java.nio.charset.StandardCharsets.UTF_8))) {
                for (String line; (line = r.readLine()) != null; ) {
                    int tab = line.lastIndexOf('\t');
                    if (tab > 0) try { m.put(line.substring(0, tab), Long.parseLong(line.substring(tab + 1))); } catch (NumberFormatException ignored) { }
                }
            } catch (java.io.IOException ignored) {
            }
        }
        return firstSeenCache = m;
    }

    /** Notes games the launcher has not seen before: now, or on the very first run the file's own date. */
    private void noteNewGames() {
        if (lib == null) return;
        java.util.Map<String, Long> m = firstSeen();
        boolean firstRun = m.isEmpty();
        long now = System.currentTimeMillis();
        StringBuilder add = new StringBuilder();
        for (Library.Game g : lib.byKey.values()) {
            if (g.pkg != null) continue;
            Long seen = m.get(g.key());
            if (seen != null) { g.added = seen; continue; }
            long t0 = now;
            if (firstRun) t0 = g.path != null && g.path.lastModified() > 0 ? Math.min(now, g.path.lastModified()) : 0;
            m.put(g.key(), t0);
            g.added = t0;
            if (!firstRun) newGames.add(g);
            add.append(g.key()).append('\t').append(t0).append('\n');
        }
        if (add.length() == 0) return;
        try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(new File(getFilesDir(), "firstseen.txt"), true), java.nio.charset.StandardCharsets.UTF_8)) {
            w.write(add.toString());
        } catch (java.io.IOException ignored) {
        }
    }

    private void addPlainFolder() {
        askText(t(S.NEW_FOLDER), t(S.MY_FOLDER), name -> {
            String id = createFolder(name);
            foldersChanged();
            Library.Platform p = folder(id);
            if (p != null) {
                shelf.select(p);
                onEditFolder(p);
            }
        });
    }

    @Override public void onEditFolder(Library.Platform pl) {
        if (shelf == null) return;
        String id = idOf(pl);
        ShelfView.Menu m = new ShelfView.Menu(t(S.EDIT_FOLDER), pl.title());
        if (pl.smart != null) m.add(t(S.SMART_RULE) + "  ·  " + smartName(pl.smart), false, null);
        List<Library.Game> fresh = shelf.newIn(pl);
        if (!fresh.isEmpty()) m.add(I18n.f(S.MARK_ALL_SEEN, fresh.size()), false, () -> { shelf.closeMenu(); onMarkSeen(fresh); });
        m.add(t(S.RENAME), false, () -> askText(t(S.FOLDER_NAME), pl.title(), name -> {
            prefs.edit().putString(fk(id, "name"), name).apply();
            foldersChanged();
            Library.Platform p = folder(id);
            if (p != null) onEditFolder(p);
        }));
        m.add(t(S.COLOR), false, pl.color, null, () -> showFolderColors(m, id));
        m.add(t(S.ICON), false, null, Theme.console(pl), () -> showFolderArt(m, id, true, 0));
        m.add(t(S.BACKGROUND_IMAGE), false, null, Theme.background(pl), () -> showFolderArt(m, id, false, 0));
        m.add(t(S.DELETE_FOLDER), false, () -> {
            ShelfView.Menu sure = new ShelfView.Menu(t(S.DELETE_FOLDER), pl.title());
            sure.parent = m;
            sure.add("✕  " + t(S.DELETE_FOLDER), false, () -> {
                List<String> ids = folderIds();
                ids.remove(id);
                SharedPreferences.Editor e = prefs.edit().putString("cf.ids", String.join(",", ids));
                for (String k : new String[]{"name", "color", "art", "bg", "items", "smart"}) e.remove(fk(id, k));
                e.apply();
                Theme.reset(pl.name, Theme.CONSOLE);
                Theme.reset(pl.name, Theme.BACKGROUND);
                shelf.closeMenu();
                foldersChanged();
            });
            sure.add(t(S.BACK), false, () -> onEditFolder(pl));
            shelf.showMenu(sure);
        });
        shelf.showMenu(m);
    }

    private void showFolderColors(ShelfView.Menu parent, String id) {
        int cur = prefs.getInt(fk(id, "color"), FOLDER_COLORS[0]);
        ShelfView.Menu m = new ShelfView.Menu(t(S.COLOR), null);
        m.parent = parent;
        for (int col : FOLDER_COLORS) {
            m.add(String.format(Locale.ROOT, "#%06X", col & 0xFFFFFF), col == cur, col, null, () -> {
                prefs.edit().putInt(fk(id, "color"), col).apply();
                foldersChanged();
                Library.Platform p = folder(id);
                if (p != null) onEditFolder(p);
            });
        }
        shelf.showMenu(m);
    }

    private static String artLabel(String art) {
        switch (art) {
            case "custom": case "folder": return t(S.MY_FOLDER);
            case "favorites": return t(S.FAVORITES);
            case "recent": return t(S.RECENT);
            case "android": return t(S.ANDROID_GAMES);
            case "apps": return t(S.APPS);
            case "search": return t(S.SEARCH);
            case "settings": return t(S.SETTINGS);
            case "xboxsx": return "Xbox Series X";
            default: return Library.platformTitle(art.toUpperCase(Locale.ROOT));
        }
    }

    /** Pick the folder's icon ({@code icon}) or backdrop from the bundled art, or an own picture. */
    private void showFolderArt(ShelfView.Menu parent, String id, boolean icon, int sel) {
        Library.Platform pl = folder(id);
        if (pl == null) return;
        String key = icon ? "art" : "bg", cur = icon ? folderArt(id) : prefs.getString(fk(id, key), "custom").replace("custom", "folder");
        String kind = icon ? Theme.CONSOLE : Theme.BACKGROUND;
        boolean own = Theme.isCustom(pl.name, kind);
        ShelfView.Menu m = new ShelfView.Menu(icon ? t(S.ICON) : t(S.BACKGROUND_IMAGE), pl.title());
        m.parent = parent;
        m.add(t(S.PICK_IMAGE), own, () -> pickImage(pl, kind));
        m.add(t(S.AI_MAKE), false, () -> aiPicture(pl, kind, () -> { foldersChanged(); showFolderArt(parent, id, icon, 0); }));
        if (own) m.add(t(S.RESET_DEFAULT), false, () -> {
            Theme.reset(pl.name, kind);
            foldersChanged();
            showFolderArt(parent, id, icon, 1);
        });
        for (String art : ART) {
            if (!icon && art.equals("favorites")) continue;   // the folders' backdrop, already in the list
            Bitmap pic = icon ? Theme.toolIcon(art) : Theme.toolBackground(art);
            int idx = m.labels.size();
            m.add(artLabel(art), !own && art.equals(cur), null, pic, () -> {
                prefs.edit().putString(fk(id, key), art).apply();
                Theme.forgetPlatform(pl.name);
                foldersChanged();
                showFolderArt(parent, id, icon, idx);
            });
        }
        if (sel > 0) m.sel = Math.min(sel, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    @Override public void onAddToFolder(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.ADD_TO_FOLDER), g.title);
        m.parent = parent;
        for (String id : folderIds()) {
            if (prefs.contains(fk(id, "smart"))) continue;
            List<String> items = folderItems(id);
            boolean in = items.contains(g.key());
            m.add(prefs.getString(fk(id, "name"), t(S.MY_FOLDER)), in, prefs.getInt(fk(id, "color"), FOLDER_COLORS[0]), null, () -> {
                List<String> now = folderItems(id);
                if (!now.remove(g.key())) {
                    now.add(g.key());
                    Toast.makeText(this, I18n.f(S.ADDED_TO, prefs.getString(fk(id, "name"), "")), Toast.LENGTH_SHORT).show();
                }
                prefs.edit().putString(fk(id, "items"), String.join("\n", now)).apply();
                foldersChanged();
                onAddToFolder(g, parent);
            });
        }
        m.add(t(S.NEW_FOLDER), false, () -> askText(t(S.NEW_FOLDER), t(S.MY_FOLDER), name -> {
            String id = createFolder(name);
            prefs.edit().putString(fk(id, "items"), g.key()).apply();
            Toast.makeText(this, I18n.f(S.ADDED_TO, name), Toast.LENGTH_SHORT).show();
            foldersChanged();
            onAddToFolder(g, parent);
        }));
        shelf.showMenu(m);
    }

    @Override public void onHideFolder(Library.Platform folder) {
        shelfState.hidden.add(folder.name);
        prefs.edit().putStringSet("hidden", new HashSet<>(shelfState.hidden)).apply();
        if (shelf != null) shelf.refresh();
    }

    /** Settings list of platform folders; ✓ = hidden, picking one toggles it. */
    private void showHiddenMenu(ShelfView.Menu parent, int sel) {
        if (shelf == null || lib == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.HIDDEN_FOLDERS), null);
        m.parent = parent;
        List<Library.Platform> ps = new ArrayList<>();
        for (Library.Platform p : lib.platforms) if (!p.isCustom()) ps.add(p);
        for (int i = 0; i < ps.size(); i++) {
            Library.Platform p = ps.get(i);
            int idx = i;
            m.add(p.title(), shelfState.hidden.contains(p.name), p.accent(), null, () -> {
                if (!shelfState.hidden.remove(p.name)) shelfState.hidden.add(p.name);
                prefs.edit().putStringSet("hidden", new HashSet<>(shelfState.hidden)).apply();
                shelf.refresh();
                showHiddenMenu(parent, idx);
            });
        }
        // the built-in home tiles, after the platforms
        String[] ids = {"continue", "recent", "favorites", "add", "search", "stats", "storage", "random", "settings", "desktop"};
        S[] names = {S.CONTINUE, S.RECENT, S.FAVORITES, S.NEW_ITEM, S.SEARCH, S.STATS, S.STORAGE, S.RANDOM_GAME, S.SETTINGS, S.ANDROID_DESKTOP};
        for (int i = 0; i < ids.length; i++) {
            String key = "tool:" + ids[i];
            int idx = ps.size() + i;
            m.add(ShelfView.toolName(ids[i], t(names[i])), shelfState.hidden.contains(key), null, null, () -> {
                if (!shelfState.hidden.remove(key)) shelfState.hidden.add(key);
                prefs.edit().putStringSet("hidden", new HashSet<>(shelfState.hidden)).apply();
                shelf.refresh();
                showHiddenMenu(parent, idx);
            });
        }
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    @Override public void onRemoveFromFolder(Library.Platform folder, Library.Game g) {
        String id = idOf(folder);
        List<String> items = folderItems(id);
        items.remove(g.key());
        prefs.edit().putString(fk(id, "items"), String.join("\n", items)).apply();
        foldersChanged();
    }

    // ---- shelf callbacks ----

    // ---- 3DS banner music: the game's own HOME-menu tune, once, shortly after it is selected ----

    private android.media.AudioTrack bannerTrack;
    private int bannerSeq;
    private Sfx sfx;

    /** (Re)creates UI sounds and music for the active theme. */
    private void loadSounds() {
        if (sfx != null) sfx.release();
        sfx = new Sfx(this, Theme.packDir());
        sfx.enabled = prefs.getBoolean("sounds", true);
        sfx.musicEnabled = prefs.getBoolean("music", true);
    }

    private static final S[] PRESET_NAMES = {S.THEME_BLUE, S.THEME_RED, S.THEME_GREEN, S.THEME_PURPLE, S.THEME_ORANGE, S.THEME_PINK, S.THEME_GRAY};

    /** Default look, built-in colour themes, own colours, then theme packs from DuoLauncher/themes. */
    private void showThemeMenu(ShelfView.Menu parent, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.THEME), null);
        m.parent = parent;
        String cur = prefs.getString("theme", "");
        m.add(t(S.DEFAULT), cur.isEmpty(), 0xFF2F8BFF, null, () -> applyTheme("", 0));
        for (int i = 0; i < Theme.PRESETS.length; i++) {
            String id = "preset:" + i;
            int row = m.labels.size();
            m.add(t(PRESET_NAMES[i]), cur.equals(id), Theme.PRESETS[i][0], null, () -> applyTheme(id, row));
        }
        int customRow = m.labels.size();
        m.add(t(S.CUSTOM_COLORS), cur.equals("custom"), prefs.getInt("custom.accent", Theme.PRESETS[0][0]), null,
                () -> showCustomColors(customRow));
        for (File f : Theme.packs(this)) {
            int row = m.labels.size();
            m.add(Theme.packName(f), f.getName().equals(cur), () -> applyTheme(f.getName(), row));
            // a whole look (its own console pictures and backdrops), not only colours
            if (Theme.isBuiltIn(this, f)) m.hint(t(S.THEME_SET_HINT));
        }
        // fine-tuning any colour theme: how much colour reaches the backgrounds, and how light or deep they are
        if (Theme.derived()) {
            S[] tints = {S.TINT_NONE, S.TINT_LIGHT, S.TINT_NORMAL, S.TINT_STRONG}, depths = {S.DEPTH_LIGHTER, S.TINT_NORMAL, S.DEPTH_DEEPER, S.DEPTH_DEEPEST};
            int tint = prefs.getInt("theme.tint", 2), depth = prefs.getInt("theme.depth", 1);
            m.add(t(S.THEME_TINT) + "  ·  " + t(tints[tint]), false, () -> pickThemeLevel("theme.tint", t(S.THEME_TINT), t(S.H_THEME_TINT), tints, 2, m))
                    .hint(t(S.H_THEME_TINT));
            m.add(t(S.THEME_DEPTH) + "  ·  " + t(depths[depth]), false, () -> pickThemeLevel("theme.depth", t(S.THEME_DEPTH), t(S.H_THEME_DEPTH), depths, 1, m))
                    .hint(t(S.H_THEME_DEPTH));
        }
        if (sel >= 0) m.sel = Math.min(sel, m.labels.size() - 1);
        shelf.showMenu(m);
    }

    /** One of the colour fine-tunings: each step is applied at once, so moving the cursor shows how it looks. */
    private void pickThemeLevel(String key, String title, String hint, S[] names, int normal, ShelfView.Menu themeMenu) {
        ShelfView.Menu m = new ShelfView.Menu(title, hint);
        m.parent = themeMenu;
        int cur = prefs.getInt(key, normal), themeRow = themeMenu.sel;
        for (int i = 0; i < names.length; i++) {
            int v = i;
            m.add(t(names[i]), i == cur, () -> {
                prefs.edit().putInt(key, v).apply();
                applyTheme(prefs.getString("theme", ""), themeRow);
            });
        }
        m.sel = cur;
        shelf.showMenu(m);
    }

    private void showThemeMenu(ShelfView.Menu parent) { showThemeMenu(parent, -1); }

    private static String presetName(String id) {
        try { return t(PRESET_NAMES[Integer.parseInt(id.substring(7))]); } catch (RuntimeException e) { return t(S.DEFAULT); }
    }

    /** Own colour theme: a main colour (selection, buttons) and a background colour (both screens). */
    private void showCustomColors(int themeRow) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.CUSTOM_COLORS), null);
        int accent = prefs.getInt("custom.accent", Theme.PRESETS[0][0]), base = prefs.getInt("custom.base", Theme.PRESETS[0][1]);
        m.add(t(S.MAIN_COLOR), false, accent, null, () -> pickCustomColor("custom.accent", t(S.MAIN_COLOR), themeRow));
        m.add(t(S.BASE_COLOR), false, base, null, () -> pickCustomColor("custom.base", t(S.BASE_COLOR), themeRow));
        m.parent = shelfState.menu;
        shelf.showMenu(m);
    }

    private void pickCustomColor(String key, String title, int themeRow) {
        ShelfView.Menu m = new ShelfView.Menu(title, null);
        m.parent = shelfState.menu;
        int cur = prefs.getInt(key, key.equals("custom.accent") ? Theme.PRESETS[0][0] : Theme.PRESETS[0][1]);
        for (int c : Theme.SWATCHES) {
            m.add(colorName(c), c == cur, c, null, () -> {
                prefs.edit().putInt(key, c).apply();
                applyTheme("custom", themeRow);
                showCustomColors(themeRow);
            });
        }
        shelf.showMenu(m);
    }

    private void applyTheme(String name, int row) {
        prefs.edit().putString("theme", name).apply();
        Theme.init(this);
        loadSounds();
        sfx.resumeMusic();
        onSettings();
        showThemeMenu(shelfState.menu, row);
        if (shelf != null) onFocus(shelf.selected());
        if (top != null) top.invalidate();
    }

    private void stopBanner() {
        bannerSeq++;
        if (bannerTrack != null) {
            try { bannerTrack.stop(); } catch (IllegalStateException ignored) { }
            bannerTrack.release();
            bannerTrack = null;
        }
    }

    private void playBanner(Library.Game g) {
        String e = g.path == null ? "" : g.ext();
        if (!prefs.getBoolean("bannerMusic", true) || prefs.getBoolean("lite", false) || !(e.equals("3ds") || e.equals("cci") || e.equals("cxi") || e.equals("app") || e.equals("bcci") || e.equals("bcxi"))) return;
        if (TopView.wantsVideo(g)) return; // the video brings its own sound
        if (chat != null) return;          // the AI chat is open: its spoken reply must be heard
        int seq = bannerSeq;
        main.postDelayed(() -> {
            if (seq != bannerSeq || chat != null) return;
            new Thread(() -> {
                // the video may not have been looked for yet: look now, off the screen's thread; it brings its own sound
                g.asset("video");
                if (TopView.wantsVideo(g)) return;
                BannerSound s = BannerSound.load(g.path);
                if (s != null) main.post(() -> {
                    if (seq == bannerSeq && pres != null) {
                        try { bannerTrack = s.play(); } catch (RuntimeException ignored) { }
                    }
                });
            }, "banner").start();
        }, 450);
    }

    @Override public void onFocus(Object item) {
        stopBanner();
        if (item == ShelfView.CONTINUE && WiiLook.liquid && WiiLook.widgets && ShelfView.pages && !ShelfView.handheld && !ShelfView.cross) {
            // the glass style: Apple-like widgets on the upper screen
            top.showWidgets(homeWidgets());
            maybeTip(item);
            return;
        }
        if (item == ShelfView.CONTINUE) item = shelfState.recent.games.isEmpty() ? null : shelfState.recent.games.get(0);
        if (item instanceof Library.Game) playBanner((Library.Game) item);
        if (item == ShelfView.STATS) {
            top.showStats(collectStats());
        } else if (item == ShelfView.STORAGE) {
            TopView.storageInfo = storageLines();
            top.showTool(item);
        } else if (item == ShelfView.SETTINGS || item == ShelfView.ADD || item == ShelfView.SEARCH || item == ShelfView.DESKTOP || item == ShelfView.RANDOM) {
            top.showTool(item);
        } else if (item == ShelfView.ADD_CUT) {
            top.showAddShortcut();
        } else if (item == shelfState.tools) {
            top.showToolbox(item, shelf.crossToolNames());
        } else if (item instanceof Library.Game) {
            Library.Game g = (Library.Game) item;
            String emu = g.pkg != null ? null : Library.emulatorLabel(gameCmd(g));
            top.shelfOrder = shelfState.items;   // the order on screen, for loading the next covers ahead
            top.showGame(g, emu, playedTags(g));
            lookUpLastShot(g);
        } else if (item instanceof Library.Platform) {
            Library.Platform p = (Library.Platform) item;
            if (ShelfView.pages) plazaFor(p);
            if (ShelfView.isGenre(p)) top.showPlatform(p, playTimeOf(p.games), "genre");
            else top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)),
                    p == shelfState.recent ? "recent" : p == shelfState.favorites ? "favorites" : p == shelfState.results ? "search" : null);
        } else if (item == null && shelfState.current == shelfState.results) {
            // a search that found nothing: the search page, not the game that was on the upper screen before
            top.showTool(ShelfView.SEARCH);
        }
        maybeTip(item);
    }

    // ---- files no folder name or content could place: the player says which console they are for ----

    private void loadChosenSystems() {
        java.util.Map<String, String> m = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, ?> e : prefs.getAll().entrySet())
            if (e.getKey().startsWith("sysOf:") && e.getValue() instanceof String) m.put(e.getKey().substring(6), (String) e.getValue());
        Library.chosenSystems = m;
    }

    @Override public void onPickSystem(Library.Game g) {
        if (shelf == null || g.path == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.PICK_SYSTEM), g.path.getName());
        String cur = prefs.getString("sysOf:" + g.path.getAbsolutePath(), null);
        for (String key : Library.systemKeys())
            m.add(Library.platformTitle(key), key.equals(cur), () -> {
                prefs.edit().putString("sysOf:" + g.path.getAbsolutePath(), key).apply();
                shelf.closeMenu();
                Toast.makeText(this, I18n.f(S.SYSTEM_PICKED, Library.platformTitle(key)), Toast.LENGTH_SHORT).show();
                new File(getFilesDir(), "library.cache").delete();
                load();
            });
        if (cur != null) m.add(t(S.RESET_DEFAULT), false, () -> {
            prefs.edit().remove("sysOf:" + g.path.getAbsolutePath()).apply();
            shelf.closeMenu();
            new File(getFilesDir(), "library.cache").delete();
            load();
        });
        shelf.showMenu(m);
    }

    @Override public void onActivate(Library.Game g) {
        if (Library.UNSORTED.equals(g.platform.system)) { onPickSystem(g); return; }   // no console yet: say which first
        String cut = g.shortcutId();
        if (cut != null) {
            // a pinned shortcut (a Winlator game, say): Android opens it for us, on this window's screen
            int d = hereDisplayId();
            if (Shortcuts.start(this, g.pkg, cut, d)) addRecent(g);
            else Toast.makeText(this, t(S.SHORTCUT_GONE), Toast.LENGTH_LONG).show();
            return;
        }
        if (g.pkg == null && !g.discs.isEmpty() && prefs.getBoolean("askDisc", true) && shelf != null) { onPickDisc(g, null); return; }
        startGame(g, prefs.getString("disc:" + g.key(), g.file));
    }

    /** Which of its discs or files a game starts from; the one started last is marked and under the cursor. */
    @Override public void onPickDisc(Library.Game g, ShelfView.Menu from) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.PICK_DISC), g.title);
        m.parent = from;
        String last = prefs.getString("disc:" + g.key(), null);
        List<String> files = g.startFiles();
        boolean oneKind = true;   // the ending says nothing when every file has the same one
        for (String f : files) oneKind &= Library.extension(f).equals(g.ext());
        int cut = oneKind && !g.ext().isEmpty() ? g.ext().length() + 1 : 0;
        for (String f : files) m.add(new File(f).getName().substring(0, new File(f).getName().length() - cut), f.equals(last), () -> {
            prefs.edit().putString("disc:" + g.key(), f).apply();
            shelf.closeMenu();
            startGame(g, f);
        }).hint(t(S.H_PICK_DISC));
        shelf.showMenu(m);
    }

    /** Starts a game; file is the disc to start from (one no longer there means the first). */
    private void startGame(Library.Game g, String file) {
        Library.Game run = g.startingWith(file);
        try {
            Intent it;
            String pkg;
            if (g.pkg != null) {
                it = getPackageManager().getLaunchIntentForPackage(g.pkg);
                if (it == null) return;
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                pkg = g.pkg;
            } else {
                String cmd = effectiveCmd(g);
                if (cmd == null || cmd.isEmpty()) {
                    Toast.makeText(this, t(S.NO_EMULATOR), Toast.LENGTH_LONG).show();
                    return;
                }
                if (run.path != null && !run.path.exists()) {
                    Toast.makeText(this, I18n.f(S.FILE_MISSING, run.path.getAbsolutePath()), Toast.LENGTH_LONG).show();
                    return;
                }
                // a cheat list from an older version may not have reached DraStic yet: loading it hands it over
                if (NdsCheats.isDrastic(cmd) && g.path != null && NdsCheats.library(g).isFile()) NdsCheats.store(this, g).load();
                if (Library.isBundle(run)) {
                    cmd = Library.bundleCmd(runnableCmd(cmd, g.platform == null ? null : g.platform.system), getPackageManager());
                    if (cmd == null) {
                        Toast.makeText(this, t(S.AZAHAR_TOO_OLD), Toast.LENGTH_LONG).show();
                        return;
                    }
                } else {
                    cmd = Library.encryptedCmd(run, cmd, getPackageManager());
                }
                it = Launch.build(cmd, run);
                pkg = it.getComponent() != null ? it.getComponent().getPackageName() : it.getPackage() != null ? it.getPackage() : "";
                if (!pkg.isEmpty()) {
                    try {
                        getPackageManager().getPackageInfo(pkg, 0);
                    } catch (android.content.pm.PackageManager.NameNotFoundException nf) {
                        // the emulator under another package name (a fork, a translated build) starts the same way
                        String fork = runnableCmd(cmd, g.platform == null ? null : g.platform.system);
                        if (fork.equals(cmd)) fork = null;
                        if (fork == null) {
                            Toast.makeText(this, I18n.f(S.EMULATOR_MISSING, Library.emulatorLabel(cmd), pkg), Toast.LENGTH_LONG).show();
                            return;
                        }
                        it = Launch.build(fork, run);
                        pkg = Library.packageOf(fork);
                    }
                }
            }
            Launch.useGrantedTree(this, it, run);
            String noAccess = Launch.missingAccess(this, it, run);
            if (noAccess != null) Toast.makeText(this, I18n.f(S.EMU_NO_FOLDER, Library.appName(pkg) != null ? Library.appName(pkg) : pkg, noAccess), Toast.LENGTH_LONG).show();
            if (gameElsewhere) {
                // the game on the other screen is still running: this opens here, beside it, and is not timed
                startActivity(it, ActivityOptions.makeBasic().setLaunchDisplayId(hereDisplayId()).toBundle());
                return;
            }
            if (!readyRetroArch(it, pkg)) return;
            addRecent(g);
            darkSince = -1;
            darkTotal = 0;
            prefs.edit().putString("running", g.key() + "\n" + System.currentTimeMillis() + "\n" + pkg)
                    .putString("runningUp", bootCount() + ":" + android.os.SystemClock.uptimeMillis()).apply();
            // the screen chosen for it: this window's screen as always, or the second window's, taken down for the game
            // the second screen even when its window is not back yet (A pressed right after a game there closed):
            // without it the game opened on this screen instead of the one chosen
            Display second = pres != null ? pres.getDisplay() : secondDisplay();
            String want = second == null ? null : chosenScreen(g);
            boolean other = want != null && want.equals("upper") != mainIsUpper();
            int onDisplay = Display.DEFAULT_DISPLAY;
            if (other) {
                onDisplay = second.getDisplayId();
                elsewhereGame = g;
                enterGameElsewhere(want.equals("upper"));
            }
            deviceRaConfig(it, onDisplay);
            borderRaConfig(it, onDisplay, g);
            ActivityOptions o = ActivityOptions.makeBasic().setLaunchDisplayId(onDisplay);
            // the game on this window's screen while the other one should show the guide or the launcher: this window
            // is covered then (and its second window with it), so a page on the other screen takes the content over
            boolean companionCase = !other && second != null && wantsCompanion(g, want);
            if (companionCase) {
                Intent game = it;
                elsewhereGame = g;
                Runnable then = () -> {
                    enterGameElsewhere(mainIsUpper());
                    openOnHost(game, o);
                };
                companionThen = then;
                try {
                    startActivity(new Intent(this, Companion.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION),
                            ActivityOptions.makeBasic().setLaunchDisplayId(second.getDisplayId()).toBundle());
                    // a handheld whose other screen takes no pages: Android says yes but the page never comes, and the
                    // game would never open; after a few seconds it opens as it did before the companion page
                    main.postDelayed(() -> {
                        if (companionThen != then) return;
                        companionThen = null;
                        try { startActivity(game, o.toBundle()); } catch (RuntimeException ignored) { prefs.edit().remove("running").apply(); }
                    }, 4000);
                } catch (RuntimeException e) {
                    companionThen = null;   // no page there: the game opens as before
                    startActivity(it, o.toBundle());
                }
            } else if (other) openOnHost(it, o);
            else startActivity(it, o.toBundle());
        } catch (android.content.ActivityNotFoundException e) {
            prefs.edit().remove("running").apply();
            Toast.makeText(this, t(S.EMULATOR_CANT_OPEN), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            prefs.edit().remove("running").apply();
            Toast.makeText(this, I18n.f(S.LAUNCH_FAILED, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    /** The game still open in an older RetroArch after "game ended" was pressed for it, or null. */
    private Library.Game raLeft;
    /**
     * That RetroArch is still in front on the other screen (under the launcher's second window), so it cannot be closed
     * before a page covers it. Not known after the launcher itself was restarted, so taken for granted once.
     */
    private boolean raInSight = true;

    /**
     * RetroArch before 1.22 ignores a game handed to it while it still runs in the background: it comes back with the
     * game that was open (or with the error page of one that did not start), whatever was chosen here. So when another
     * game or core is wanted, the RetroArch left behind is closed first and starts afresh; it writes save files every
     * ten seconds by itself. The same game again goes back to where it was. From Android 14 on no app may close another
     * one, so there the player is asked to quit it. Only clearing its task is no way out: it then hangs on a black screen.
     * @return false when the start has to wait for the player
     */
    private boolean readyRetroArch(Intent it, String pkg) {
        if (it.getComponent() == null || !it.getComponent().getClassName().endsWith(".RetroActivityFuture")) return true;
        String now = it.getStringExtra("ROM") + "\n" + it.getStringExtra("LIBRETRO");
        boolean other = !now.equals(prefs.getString("lastRa", null));
        if (other && keepsOldGame(pkg)) {
            if (android.os.Build.VERSION.SDK_INT < 34) {
                getSystemService(android.app.ActivityManager.class).killBackgroundProcesses(pkg);
                SystemClock.sleep(250);   // gone before it is asked for again
                it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
            } else if (raLeft != null && shelf != null) {
                Library.Game open = raLeft;
                raLeft = null;   // asked once: a player who has quit it meanwhile just starts the game again
                ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.RA_STILL_OPEN, open.title), null);
                m.add(t(S.RA_GO_QUIT), false, () -> {
                    shelf.closeMenu();
                    startGame(open, prefs.getString("disc:" + open.key(), open.file));
                }).hint(t(S.H_RA_GO_QUIT));
                shelf.showMenu(m);
                return false;
            }
        }
        raLeft = null;
        prefs.edit().putString("lastRa", now).apply();
        return true;
    }

    /** RetroArch older than 1.22 (see {@link #readyRetroArch}); an unreadable version counts as new. */
    private boolean keepsOldGame(String pkg) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\.(\\d+)").matcher(getPackageManager().getPackageInfo(pkg, 0).versionName);
            if (!m.find()) return false;
            int major = Integer.parseInt(m.group(1)), minor = Integer.parseInt(m.group(2));
            return major < 1 || major == 1 && minor < 22;
        } catch (Exception e) {
            return false;
        }
    }

    /** Opens the game from a stand-in page on its screen, which is back in front the moment the game closes. */
    private void openOnHost(Intent it, ActivityOptions o) {
        GameHost.hand(it);
        boolean ra = it.getComponent() != null && it.getComponent().getClassName().endsWith(".RetroActivityFuture");
        GameHost.closeFirst = ra && raInSight && (it.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TASK) != 0 ? it.getComponent().getPackageName() : null;
        if (ra) raInSight = false;
        GameHost.onDone = () -> main.post(this::leaveGameElsewhere);
        GameHost.onFailed = () -> main.post(() -> {
            prefs.edit().remove("running").apply();
            leaveGameElsewhere();
            Toast.makeText(this, t(S.EMULATOR_CANT_OPEN), Toast.LENGTH_LONG).show();
        });
        try {
            startActivity(new Intent(this, GameHost.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION), o.toBundle());
        } catch (RuntimeException e) {
            prefs.edit().remove("running").apply();
            leaveGameElsewhere();
            throw e;
        }
    }

    /**
     * Whether a game opening on this window's screen gets the other screen as its companion: only when that screen is
     * meant to show the guide or the launcher, and not for a DS or 3DS left on the default screen (their emulators may
     * draw the second screen there themselves).
     */
    private boolean wantsCompanion(Library.Game g, String want) {
        String mode = elsewhereMode();
        if (!mode.equals("guide") && !mode.equals("launcher")) return false;
        String sys = g.platform == null ? "" : g.platform.system;
        return want != null || !(sys.equals("NDS") || sys.equals("3DS"));
    }

    // ---- the companion page on the other screen (Companion) ----

    /** The page on the other screen holding this window's content while the game covers this one, or null. */
    private Companion companion;
    /** What to do once that page is up: lay the content out there, then open the game. */
    private Runnable companionThen;

    /** The page is up: this window's content moves there and the game opens. False: nothing asked for it. */
    boolean companionReady(Companion c) {
        if (companionThen == null) return false;
        companion = c;
        if (host.getParent() != null) ((android.view.ViewGroup) host.getParent()).removeView(host);
        c.setContentView(host);
        Runnable r = companionThen;
        companionThen = null;
        try {
            r.run();
        } catch (RuntimeException e) {
            giveHostBack();
            Toast.makeText(this, I18n.f(S.LAUNCH_FAILED, e.getMessage()), Toast.LENGTH_LONG).show();
        }
        return true;
    }

    /** The page went (closed by Android, say): the content comes back here. */
    void companionGone(Companion c) {
        if (companion == c) giveHostBack();
    }

    boolean companionKey(KeyEvent e) { return handleKey(e); }

    boolean companionMotion(MotionEvent e) { return handleMotion(e); }

    boolean companionTouch(MotionEvent e) { return noteActivity(e); }

    /** This window's content back from the companion page, which closes. */
    private void giveHostBack() {
        Companion c = companion;
        companion = null;
        if (host.getParent() != null && c != null) ((android.view.ViewGroup) host.getParent()).removeView(host);
        if (host.getParent() == null) setContentView(host);
        if (c != null && !c.isFinishing()) c.finish();
    }

    /** The screen apps opened from here go to: the companion page's while it is up, else this window's. */
    private int hereDisplayId() {
        if (companion != null && companion.getDisplay() != null) return companion.getDisplay().getDisplayId();
        Display d = windowDisplay();
        return d != null ? d.getDisplayId() : Display.DEFAULT_DISPLAY;
    }

    /** Where pages for the screen the player looks at are built: the companion page while it is up. */
    private android.content.Context hereContext() { return companion != null ? companion : this; }

    /**
     * The command that really starts a game here: the one set when its emulator is installed, else a fork of it, else
     * another installed emulator for the system (a handheld that came with its own set). Shown on the upper screen
     * too, so it names the app that will open (Lime3DS rather than AzaharPlus, say).
     */
    private String runnableCmd(String cmd, String system) {
        if (cmd == null || cmd.isEmpty()) return cmd;
        String pkg = Library.packageOf(cmd);
        android.content.pm.PackageManager pm = getPackageManager();
        if (pkg == null || pkg.equals(Library.PKG_PEANUTS) || Library.installed(pm, pkg)) return cmd;   // no other app opens Peanuts Native's files
        String sibling = Library.installedSibling(cmd, system, pm);   // the official build before a fork
        if (sibling != null) return sibling;
        String fork = Library.installedFork(cmd, pm);
        if (fork != null) return fork;
        String other = Library.installedOption(system, pm);
        return other != null ? other : cmd;
    }

    /** runnableCmd for one game: a 3DS bundle goes to an Azahar new enough to open it, when there is one. */
    private String gameCmd(Library.Game g) {
        String cmd = runnableCmd(effectiveCmd(g), g.platform == null ? null : g.platform.system);
        String b = cmd == null ? null : Library.isBundle(g) ? Library.bundleCmd(cmd, getPackageManager())
                : Library.encryptedCmd(g, cmd, getPackageManager());
        return b != null ? b : cmd;
    }

    /** The shortcuts in the library's Shortcuts folder, and those pinned now: they differ after "Add to home screen". */
    private static Set<String> shortcutKeys(Library l) {
        Set<String> out = new HashSet<>();
        for (Library.Platform p : l.platforms) if ("SHORTCUTS".equals(p.system)) for (Library.Game g : p.games) out.add(g.file);
        return out;
    }

    private Set<String> pinnedKeys() { return Shortcuts.keys(this); }

    /** Settings › add a shortcut from an app: the apps that can make one; picking one opens its own chooser. */
    private void showShortcutMakers(ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.ADD_SHORTCUT), null);
        m.parent = parent;
        List<String[]> makers = Shortcuts.makers(this);
        if (makers.isEmpty()) m.add(t(S.NO_SHORTCUT_APPS), false, null);
        for (String[] mk : makers)
            m.add(mk[0], false, () -> {
                pickShortcutPkg = mk[1];
                try {
                    startActivityForResult(new Intent(Intent.ACTION_CREATE_SHORTCUT).setClassName(mk[1], mk[2]), PICK_SHORTCUT);
                } catch (RuntimeException e) {
                    Toast.makeText(this, t(S.SHORTCUT_FAILED), Toast.LENGTH_LONG).show();
                }
            }).hint(t(pinNextShortcut ? S.H_NEW_CUT_HOME : S.H_ADD_SHORTCUT));
        shelf.showMenu(m);
    }

    private static final int PICK_SHORTCUT = 7311;
    private String pickShortcutPkg;

    /** What an app's "create shortcut" screen handed back: a shortcut to pin (newer apps) or an intent to keep (older). */
    @SuppressWarnings("deprecation")
    private void tookShortcut(Intent data) {
        String added = null;
        boolean needsHome = false;
        try {
            android.content.pm.LauncherApps la = getSystemService(android.content.pm.LauncherApps.class);
            android.content.pm.LauncherApps.PinItemRequest r = la == null ? null : la.getPinItemRequest(data);
            if (r != null && r.isValid()) {
                if (Shortcuts.allowed(this) && r.accept()) added = r.getShortcutInfo() != null && r.getShortcutInfo().getShortLabel() != null ? r.getShortcutInfo().getShortLabel().toString() : "";
                else needsHome = true;
            }
        } catch (RuntimeException e) {
            needsHome = !Shortcuts.allowed(this);
        }
        if (added == null && !needsHome) {
            Intent target = data.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT);
            String name = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME);
            android.graphics.Bitmap icon = data.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON);
            if (icon == null) {
                Intent.ShortcutIconResource res = data.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE);
                if (res != null) try {
                    android.content.res.Resources rs = getPackageManager().getResourcesForApplication(res.packageName);
                    android.graphics.drawable.Drawable d = rs.getDrawable(rs.getIdentifier(res.resourceName, null, null), null);
                    icon = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888);
                    d.setBounds(0, 0, 192, 192);
                    d.draw(new android.graphics.Canvas(icon));
                } catch (Exception ignored) { icon = null; }
            }
            if (target != null && Shortcuts.addOwn(this, pickShortcutPkg != null ? pickShortcutPkg : "", name, target, icon)) added = name == null ? "" : name;
        }
        if (added != null) {
            Toast.makeText(this, I18n.f(S.SHORTCUT_ADDED, added), Toast.LENGTH_SHORT).show();
            if (pinNextShortcut) cutsBefore = cutGameKeys(lib);
            pinNextShortcut = false;
            quietScan = true;
            load();
        } else Toast.makeText(this, t(needsHome ? S.SHORTCUT_NEEDS_HOME : S.SHORTCUT_FAILED), Toast.LENGTH_LONG).show();
    }

    @Override public void onMoveApp(Library.Game g, boolean toGames) {
        Set<String> games = new HashSet<>(prefs.getStringSet("asGame", new HashSet<>()));
        Set<String> appsOnly = new HashSet<>(prefs.getStringSet("asApp", new HashSet<>()));
        Set<String> shown = new HashSet<>(prefs.getStringSet("apps", new HashSet<>()));
        // only what differs from the app's own marking is kept, so moving back leaves nothing behind
        boolean marked = Library.markedGame(this, g.pkg);
        games.remove(g.pkg);
        appsOnly.remove(g.pkg);
        // an emulator or frontend is left out of Android games even when marked as a game, so it is always kept in the list
        if (toGames) { if (!marked || Library.hiddenApp(g.pkg, getPackageManager())) games.add(g.pkg); shown.remove(g.pkg); }
        else if (marked) appsOnly.add(g.pkg);
        else shown.add(g.pkg);
        prefs.edit().putStringSet("asGame", games).putStringSet("asApp", appsOnly).putStringSet("apps", shown).apply();
        shelf.closeMenu();
        Toast.makeText(this, I18n.f(S.ADDED_TO, toGames ? t(S.ANDROID_GAMES) : t(S.APPS)), Toast.LENGTH_SHORT).show();
        quietScan = true;
        load();
    }

    @Override public void onAddShortcut() { pinNextShortcut = false; showShortcutMakers(null); }

    @Override public void onRemoveShortcut(Library.Game g) {
        String id = g.shortcutId();
        if (id == null) return;
        Shortcuts.remove(this, g.pkg, id);
        if (shelfState.homePins.remove(g.key())) prefs.edit().putString("homePins", String.join(String.valueOf((char) 10), shelfState.homePins)).apply();
        shelf.closeMenu();
        quietScan = true;
        load();
    }

    private void addRecent(Library.Game g) {
        List<String> keys = new ArrayList<>();
        keys.add(g.key());
        for (String k : prefs.getString("recent", "").split("\n"))
            if (!k.isEmpty() && !k.equals(g.key()) && keys.size() < MAX_RECENT) keys.add(k);
        prefs.edit().putString("recent", String.join("\n", keys)).apply();
    }

    private List<Library.Game> recentGames() {
        List<Library.Game> out = new ArrayList<>();
        if (lib == null) return out;
        for (String k : prefs.getString("recent", "").split("\n")) {
            Library.Game g = lib.byKey.get(k);
            if (g != null && !hiddenGames.contains(k)) out.add(g);
        }
        return out;
    }

    // ---- play statistics ----

    private StatsView.Stats collectStats() {
        StatsView.Stats s = new StatsView.Stats();
        List<Library.Game> played = new ArrayList<>();
        java.util.Map<Library.Platform, Long> perPlatform = new java.util.LinkedHashMap<>();
        if (lib != null) {
            java.util.Set<Library.Game> seen = new HashSet<>();
            for (Library.Platform p : lib.platforms) {
                if (p.isCustom()) continue;
                for (Library.Game g : p.games) {
                    if (!seen.add(g)) continue;
                    long ms = prefs.getLong("time:" + g.key(), 0);
                    if (ms <= 0) continue;
                    s.total += ms;
                    played.add(g);
                    Long cur = perPlatform.get(p);
                    perPlatform.put(p, (cur == null ? 0 : cur) + ms);
                }
            }
        }
        played.sort((a, b) -> Long.compare(prefs.getLong("time:" + b.key(), 0), prefs.getLong("time:" + a.key(), 0)));
        for (int i = 0; i < Math.min(5, played.size()); i++) {
            s.top.add(played.get(i));
            s.topTimes.add(prefs.getLong("time:" + played.get(i).key(), 0));
        }
        List<java.util.Map.Entry<Library.Platform, Long>> ps = new ArrayList<>(perPlatform.entrySet());
        ps.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        for (java.util.Map.Entry<Library.Platform, Long> e : ps) {
            s.platformNames.add(e.getKey().title());
            s.platformTimes.add(e.getValue());
            s.platformColors.add(e.getKey().accent());
        }
        java.util.Calendar cal = java.util.Calendar.getInstance();
        java.text.SimpleDateFormat key = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        java.text.SimpleDateFormat label = new java.text.SimpleDateFormat("EEE", Locale.forLanguageTag(I18n.code()));
        cal.add(java.util.Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            s.week[i] = prefs.getLong("day:" + key.format(cal.getTime()), 0);
            s.weekLabels[i] = label.format(cal.getTime());
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }
        return s;
    }

    /** A on the statistics tile: every played game, most played first. */
    /**
     * A game to play: from every platform except Android apps, games never started from here three times as
     * likely, and not one of the last ten played.
     */
    @Override public void onRandom() {
        if (lib == null) return;
        java.util.Set<Library.Game> recentSet = new java.util.HashSet<>();
        for (int i = 0; i < Math.min(10, shelfState.recent.games.size()); i++) recentSet.add(shelfState.recent.games.get(i));
        List<Library.Game> pool = new ArrayList<>();
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || shelfState.hidden.contains(p.name)) continue;
            for (Library.Game g : p.games) {
                if (g.pkg != null || recentSet.contains(g) || hiddenGames.contains(g.key())) continue;
                pool.add(g);
                if (prefs.getLong("time:" + g.key(), 0) == 0) { pool.add(g); pool.add(g); }
            }
        }
        if (pool.isEmpty()) return;
        Library.Game g = pool.get(new java.util.Random().nextInt(pool.size()));
        shelf.reveal(g);
    }

    @Override public char initial(Library.Game g) {
        String[] py = pinyin.get(g);
        String s = py != null && !py[1].isEmpty() ? py[1] : g.title.trim();
        char c = s.isEmpty() ? '#' : Character.toUpperCase(s.charAt(0));
        return c >= 'A' && c <= 'Z' ? c : '#';
    }

    @Override public void onGameOrder(String platform, String order) {
        if (order.isEmpty()) prefs.edit().remove("order:" + platform).apply();
        else prefs.edit().putString("order:" + platform, order).apply();
    }

    @Override public void onHomeOrder(String order) {
        prefs.edit().putString("homeOrder", order).apply();
    }

    @Override public void onHomeMode(int mode) {
        prefs.edit().putInt("homeMode", mode).remove("homeByGenre").apply();
        if (mode == 0) { Toast.makeText(this, t(S.HOME_BY_PLATFORM), Toast.LENGTH_SHORT).show(); return; }
        boolean any = mode == 1 ? !shelfState.genres.isEmpty() && lib != null && hasGenres() : !shelfState.series.isEmpty();
        Toast.makeText(this, any ? t(mode == 1 ? S.HOME_BY_GENRE : S.HOME_BY_SERIES) : t(mode == 1 ? S.GENRES_EMPTY : S.SERIES_EMPTY),
                any ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
    }

    private boolean hasGenres() {
        for (Library.Game g : lib.byKey.values()) if (g.genre != null) return true;
        return false;
    }

    /** Y → Genre on a game: pick one of the genres by hand. */
    @Override public void onPickGenre(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.GENRE), g.title);
        m.parent = parent;
        List<String> ids = new ArrayList<>(java.util.Arrays.asList(Genres.IDS));
        ids.add(null);
        for (String id : ids) {
            m.add(Genres.name(id), java.util.Objects.equals(id, g.genre), Genres.color(id), null, () -> {
                if (!Genres.set(g, id)) {
                    Toast.makeText(this, t(S.IMAGE_FAILED), Toast.LENGTH_SHORT).show();
                    return;
                }
                shelf.closeMenu();
                shelf.refresh();
                Toast.makeText(this, t(S.GENRE) + " · " + Genres.name(id), Toast.LENGTH_SHORT).show();
            });
        }
        shelf.showMenu(m);
    }

    /** Total play time of these games ("played 12 h 5 min"), or null when none was played. */
    /** Channel pages: notes and games to float round a platform on the upper screen. */
    private void plazaFor(Library.Platform p) {
        // the player's own picks first, in the order they were added
        List<Library.Game> row = new ArrayList<>();
        Map<String, Library.Game> byKey = new HashMap<>();
        for (Library.Game g : p.games) byKey.put(g.key(), g);
        for (String k : pickKeys(p)) { Library.Game g = byKey.get(k); if (g != null && !row.contains(g) && row.size() < 12) row.add(g); }
        int mineN = row.size();
        boolean only = prefs.getBoolean("picksOnly:" + p.name, false);
        List<Library.Game> played = new ArrayList<>();
        if (!only && prefs.getBoolean("plazaRecent", true))
            for (Library.Game g : p.games) if (!row.contains(g) && prefs.getLong("last:" + g.key(), 0) > 0) played.add(g);
        played.sort((a, b) -> Long.compare(prefs.getLong("last:" + b.key(), 0), prefs.getLong("last:" + a.key(), 0)));
        int playedN = Math.min(played.size(), 12 - row.size());
        row.addAll(played.subList(0, playedN));
        int ownN = row.size();
        boolean fill = !only && prefs.getBoolean("plazaFill", true), other = prefs.getBoolean("plazaOther", true);
        // the row is always full: picks the player has not tried yet, from this platform first, then the
        // whole library; a new set each day, the same set all day
        java.util.Random rnd = new java.util.Random(System.currentTimeMillis() / 86_400_000L * 31 + p.name.hashCode());
        List<Library.Game> pool = new ArrayList<>();
        for (Library.Game g : p.games) if (!row.contains(g) && g.pkg == null) pool.add(g);
        java.util.Collections.shuffle(pool, rnd);
        if (fill) for (Library.Game g : pool) { if (row.size() >= 12) break; row.add(g); }
        if (fill && other && row.size() < 12 && shelfState.lib != null) {
            List<Library.Game> more = new ArrayList<>();
            for (Library.Platform q : shelfState.lib.platforms) if (q != p) for (Library.Game g : q.games) if (g.pkg == null && prefs.getLong("last:" + g.key(), 0) == 0) more.add(g);
            java.util.Collections.shuffle(more, rnd);
            for (Library.Game g : more) { if (row.size() >= 12) break; if (!row.contains(g)) row.add(g); }
        }
        List<String> parts = new ArrayList<>();
        if (mineN > 0) parts.add(t(S.PLAZA_MINE));
        if (playedN > 0) parts.add(t(S.RECENT));
        if (row.size() > ownN) parts.add(t(S.PLAZA_PICKS));
        String label = parts.isEmpty() ? t(S.PLAZA_PICKS) : String.join("  ·  ", parts);
        top.setPlazaExtras(new String[]{playTimeOf(p.games), label}, row);
    }

    /** What the glass style's upper-screen widgets show. */
    private TopView.Widgets homeWidgets() {
        TopView.Widgets w = new TopView.Widgets();
        List<Library.Game> rec = shelfState.recent.games;
        w.cont = rec.isEmpty() ? null : rec.get(0);
        if (w.cont != null) {
            w.contPlatform = w.cont.platform == null ? null : w.cont.platform.title();
            long min = prefs.getLong("time:" + w.cont.key(), 0) / 60_000;
            if (min > 0) w.contPlayed = min >= 60 ? I18n.f(S.PLAYED_HM, min / 60, min % 60) : I18n.f(S.PLAYED_M, min);
        }
        // the recent ones after the one to continue, or from the start when there are too few
        int from = rec.size() >= 5 ? 1 : 0;
        for (int i = from; i < rec.size() && w.recent.size() < 4; i++) w.recent.add(rec.get(i));
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.add(java.util.Calendar.DAY_OF_YEAR, -6);
        java.text.SimpleDateFormat key = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT),
                name = new java.text.SimpleDateFormat("EEEEE", Locale.forLanguageTag(I18n.code()));
        long sum = 0;
        for (int i = 0; i < 7; i++) {
            w.week[i] = prefs.getLong("day:" + key.format(cal.getTime()), 0);
            w.days[i] = name.format(cal.getTime());
            sum += w.week[i];
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }
        long min = sum / 60_000;
        w.weekTotal = min >= 60 ? I18n.f(S.PLAYED_HM, min / 60, min % 60) : I18n.f(S.PLAYED_M, min);
        return w;
    }

    private String playTimeOf(List<Library.Game> games) {
        long ms = 0;
        for (Library.Game g : games) ms += prefs.getLong("time:" + g.key(), 0);
        if (ms < 60_000) return null;
        long min = ms / 60_000;
        return min >= 60 ? I18n.f(S.PLAYED_HM, min / 60, min % 60) : I18n.f(S.PLAYED_M, min);
    }

    @Override public void onStorageTile() { showStorage(); }

    /** Free space of every volume that holds games, one line each; also sets how full the card is for the tile. */
    private String[] storageLines() {
        java.util.Set<String> vols = new java.util.LinkedHashSet<>();
        if (lib != null) for (Library.Game g : lib.byKey.values()) if (g.pkg == null && g.path != null) vols.add(volumeOf(g.path));
        List<String> out = new ArrayList<>();
        for (String v : vols) {
            try {
                android.os.StatFs fs = new android.os.StatFs(v);
                out.add(I18n.f(S.STORAGE_FREE, v.startsWith("/storage/emulated") ? t(S.INTERNAL_STORAGE) : t(S.CARD_STORAGE),
                        gb(fs.getAvailableBytes()), gb(fs.getTotalBytes())));
                if (!v.startsWith("/storage/emulated") && fs.getTotalBytes() > 0)
                    ShelfView.storageUsed = 1f - (float) fs.getAvailableBytes() / fs.getTotalBytes();
            } catch (Exception ignored) {
            }
        }
        return out.toArray(new String[0]);
    }

    @Override public void onStats() {
        if (shelf == null || lib == null) return;
        boolean mo = prefs.getBoolean("report.month", true), yr = prefs.getBoolean("report.year", true);
        if (!mo && !yr) { showPlayedGames(); return; }
        java.util.Calendar now = java.util.Calendar.getInstance(), prev = java.util.Calendar.getInstance();
        prev.add(java.util.Calendar.MONTH, -1);
        Locale loc = Locale.forLanguageTag(I18n.code());
        ShelfView.Menu m = new ShelfView.Menu(t(S.REPORTS), null);
        int y = now.get(java.util.Calendar.YEAR), mo0 = now.get(java.util.Calendar.MONTH);
        if (mo) {
            m.add(t(S.REPORT_THIS_MONTH) + "  ·  " + PlayReport.title(loc, y, mo0), false, () -> showReport(y, mo0, m, 0));
            int py = prev.get(java.util.Calendar.YEAR), pm = prev.get(java.util.Calendar.MONTH);
            m.add(t(S.REPORT_LAST_MONTH) + "  ·  " + PlayReport.title(loc, py, pm), false, () -> showReport(py, pm, m, 0));
        }
        if (yr) m.add(t(S.REPORT_THIS_YEAR) + "  ·  " + PlayReport.title(loc, y, -1), false, () -> showReport(y, -1, m, 0));
        m.add(door(t(S.REPORT_EARLIER)), false, () -> showReportPicker(m));
        m.add(t(S.REPORT_ALL_PLAYED), false, this::showPlayedGames);
        shelf.showMenu(m);
    }

    /** Every played game, most played first (A on the statistics tile when the reports are off). */
    private void showPlayedGames() {
        if (shelf == null || lib == null) return;
        List<Library.Game> played = new ArrayList<>();
        java.util.Set<Library.Game> seen = new HashSet<>();
        for (Library.Platform p : lib.platforms)
            for (Library.Game g : p.games) if (seen.add(g) && prefs.getLong("time:" + g.key(), 0) > 0) played.add(g);
        played.sort((a, b) -> Long.compare(prefs.getLong("time:" + b.key(), 0), prefs.getLong("time:" + a.key(), 0)));
        shelf.showList(t(S.TOP_GAMES), played);
    }

    // ---- favorites: game keys in prefs "favorites", newest first ----

    private List<String> favoriteKeys() {
        List<String> out = new ArrayList<>();
        for (String s : prefs.getString("favorites", "").split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private void applyFavorites() {
        shelfState.favorites.games.clear();
        if (lib == null) return;
        for (String k : favoriteKeys()) {
            Library.Game g = lib.byKey.get(k);
            if (g != null && !hiddenGames.contains(k)) shelfState.favorites.games.add(g);
        }
    }

    private List<String> pickKeys(Library.Platform p) {
        List<String> out = new ArrayList<>();
        for (String k : prefs.getString("picks:" + p.name, "").split("\n")) if (!k.isEmpty()) out.add(k);
        return out;
    }

    @Override public boolean isPick(Library.Game g) { return g.platform != null && pickKeys(g.platform).contains(g.key()); }

    @Override public void onTogglePick(Library.Game g) {
        if (g.platform == null) return;
        List<String> keys = pickKeys(g.platform);
        boolean add = !keys.remove(g.key());
        if (add) keys.add(g.key());
        prefs.edit().putString("picks:" + g.platform.name, String.join("\n", keys)).apply();
        Toast.makeText(this, t(add ? S.PICK_ADDED : S.PICK_REMOVED), Toast.LENGTH_SHORT).show();
    }

    @Override public void onPlatformLook(Library.Platform p, ShelfView.Menu parent) {
        showPlatformLookMenu(parent, p);
    }

    @Override public void onPlatformPicks(Library.Platform p, ShelfView.Menu parent) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.PLAZA_PICKS), t(S.H_PLATFORM_PICKS));
        m.parent = parent;
        boolean only = prefs.getBoolean("picksOnly:" + p.name, false);
        m.toggle(t(S.PICKS_ONLY), only, () -> {
            if (only) prefs.edit().remove("picksOnly:" + p.name).apply(); else prefs.edit().putBoolean("picksOnly:" + p.name, true).apply();
            plazaFor(p);
            top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
            onPlatformPicks(p, parent);
        }).hint(t(S.H_PICKS_ONLY));
        int n = pickKeys(p).size();
        if (n > 0) m.add(I18n.f(S.PICKS_CLEAR_N, n), false, () -> {
            prefs.edit().remove("picks:" + p.name).apply();
            plazaFor(p);
            top.showPlatform(p, Library.emulatorLabel(runnableCmd(platformCmd(p), p.system)), null);
            onPlatformPicks(p, parent);
        });
        shelf.showMenu(m);
    }

    /** Settings → Look → Picks: what fills the row of games on the upper screen of a platform. */
    private void showPicksMenu(ShelfView.Menu parent) {
        if (shelf == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.PLAZA_PICKS), t(S.H_PICKS_SETTINGS));
        m.parent = parent;
        boolean recent = prefs.getBoolean("plazaRecent", true), fill = prefs.getBoolean("plazaFill", true), other = prefs.getBoolean("plazaOther", true);
        m.toggle(t(S.PICKS_RECENT), recent, () -> { prefs.edit().putBoolean("plazaRecent", !recent).apply(); reopenPicks(m); }).hint(t(S.H_PICKS_RECENT));
        m.toggle(t(S.PICKS_FILL), fill, () -> { prefs.edit().putBoolean("plazaFill", !fill).apply(); reopenPicks(m); }).hint(t(S.H_PICKS_FILL));
        if (fill) m.toggle(t(S.PICKS_OTHER), other, () -> { prefs.edit().putBoolean("plazaOther", !other).apply(); reopenPicks(m); }).hint(t(S.H_PICKS_OTHER));
        int n = 0;
        for (String k : prefs.getAll().keySet()) if (k.startsWith("picks:") || k.startsWith("picksOnly:")) n++;
        if (n > 0) m.add(t(S.PICKS_CLEAR_ALL), false, () -> {
            SharedPreferences.Editor e = prefs.edit();
            for (String k : new ArrayList<>(prefs.getAll().keySet())) if (k.startsWith("picks:") || k.startsWith("picksOnly:")) e.remove(k);
            e.apply();
            reopenPicks(m);
        });
        shelf.showMenu(m);
    }

    private void reopenPicks(ShelfView.Menu m) {
        int sel = m.sel;
        showPicksMenu(m.parent);
        if (shelfState.menu != null) { shelfState.menu.sel = Math.min(sel, shelfState.menu.labels.size() - 1); shelf.invalidate(); }
    }

    @Override public boolean isFavorite(Library.Game g) { return favoriteKeys().contains(g.key()); }

    @Override public void onToggleFavorite(Library.Game g) {
        List<String> keys = favoriteKeys();
        if (!keys.remove(g.key())) keys.add(0, g.key());
        prefs.edit().putString("favorites", String.join("\n", keys)).apply();
        applyFavorites();
        // only the home page (the favourites folder) and the favourites page itself change; rebuilding any other page
        // put the cursor back to where the page was opened, so the player was thrown off the game they were on
        if (shelf != null) {
            if (shelfState.current == null || shelfState.current == shelfState.favorites) shelf.refresh();
            else shelf.fireFocus();
        }
    }

    @Override public long sortValue(Library.Game g, int mode) {
        return prefs.getLong((mode == ShelfView.SORT_PLAYTIME ? "time:" : "last:") + g.key(), 0);
    }

    @Override public void onCue(int cue) {
        if (chat != null || (speaker != null && speaker.speaking())) return;   // keep the spoken AI reply clear
        if (sfx != null) sfx.play(cue);
    }

    // ---- hidden games: keys in prefs "hiddenGames"; each platform keeps its full list for unhiding ----

    private void applyHiddenGames() {
        if (lib == null) return;
        unmerge();
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom()) continue;
            List<Library.Game> all = fullLists.computeIfAbsent(p, k -> new ArrayList<>(k.games));
            p.games.clear();
            for (Library.Game g : all) if (!hiddenGames.contains(g.key())) p.games.add(g);
        }
        applyMerges();
    }

    private void hiddenGamesChanged() {
        prefs.edit().putStringSet("hiddenGames", new HashSet<>(hiddenGames)).apply();
        applyHiddenGames();
        applyCustomFolders();
        applyFavorites();
        if (shelf != null) {
            shelf.setRecent(recentGames());
            shelf.refresh();
        }
    }

    // ---- 3DS cheats, shared by Azahar and Citra ----

    @Override public void onCheats(Library.Game g) {
        ShelfView.Menu parent = shelfState.menu;
        String cmd = effectiveCmd(g);
        if (PspCheats.isPpsspp(cmd) && g.path != null) {
            runInBackground(() -> {
                String id = PspId.of(g.path);
                Cheats.Store st = id == null ? null : PspCheats.store(this, g, id);
                List<Cheats.Cheat> list = st == null ? null : st.load();
                return () -> {
                    if (st == null) { Toast.makeText(this, t(S.NO_TITLE_ID), Toast.LENGTH_LONG).show(); return; }
                    showCheats(g, st, list, parent, 0);
                };
            });
            return;
        }
        if (NdsCheats.isDrastic(cmd) && g.path != null) {
            Cheats.Store st = NdsCheats.store(this, g);
            runInBackground(() -> {
                List<Cheats.Cheat> list = st.load();
                return () -> showCheats(g, st, list, parent, 0);
            });
            return;
        }
        if (!g.platform.system.equals("3DS")) {
            if (!RaCheats.isRetroArch(cmd)) { Toast.makeText(this, t(S.CHEATS_RETROARCH_ONLY), Toast.LENGTH_LONG).show(); return; }
            Cheats.Store st = RaCheats.store(this, g, cmd);
            runInBackground(() -> {
                List<Cheats.Cheat> list = st.load();
                return () -> showCheats(g, st, list, parent, 0);
            });
            return;
        }
        runInBackground(() -> {
            String tid = Cheats.titleId(g);
            List<Cheats.Cheat> list = tid == null ? null : Cheats.load(tid);
            return () -> {
                if (tid == null) { Toast.makeText(this, t(S.NO_TITLE_ID), Toast.LENGTH_LONG).show(); return; }
                if (Cheats.dirs().isEmpty()) { Toast.makeText(this, t(S.NO_CHEAT_EMULATOR), Toast.LENGTH_LONG).show(); return; }
                showCheats(g, Cheats.citra(tid), list, parent, 0);
            };
        });
    }

    private void showCheats(Library.Game g, Cheats.Store st, List<Cheats.Cheat> list, ShelfView.Menu parent, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.CHEATS), g.title);
        m.parent = parent;
        String note = list.isEmpty() ? st.note() : null;   // the row, then after a line break what to do (the hint line)
        int br = note == null ? -1 : note.indexOf('\n');
        if (list.isEmpty()) m.add(note == null ? t(S.NO_CHEATS) : br < 0 ? note : note.substring(0, br), false, null).hint(br < 0 ? null : note.substring(br + 1));
        for (int i = 0; i < list.size(); i++) {
            Cheats.Cheat c = list.get(i);
            int row = i;
            boolean code = c.props.containsKey("code");
            for (String l : c.lines) if (!l.startsWith("*")) { code = true; break; }
            if (!code) { m.add("— " + c.name + " —", false, null); continue; }   // a heading in the file
            m.add(c.name, c.enabled, () -> {
                c.enabled = !c.enabled;
                if (!st.save(list)) {
                    c.enabled = !c.enabled;
                    Toast.makeText(this, t(S.CHEATS_TOO_MANY), Toast.LENGTH_LONG).show();
                }
                showCheats(g, st, list, parent, row);
            });
        }
        String lang = Translate.target();
        Ai ai = Ai.from(prefs);
        boolean english = false, translatedBefore = false;
        for (Cheats.Cheat c : list) {
            if (Cheats.untranslated(c)) english = true;
            if (Cheats.original(c) != null) translatedBefore = true;
        }
        // with an AI service, names translated before by the free services can be translated again
        if (lang != null && (english || (ai != null && translatedBefore)))
            m.add("文 " + t(ai != null ? S.AI_TRANSLATE_CHEATS : S.TRANSLATE_CHEATS), false, () -> runInBackground(() -> {
            Translate tr = new Translate(new java.io.File(getFilesDir(), "translations.tsv"), lang, ai);
            tr.context = g.title;
            int[] r = Cheats.translate(st, tr);
            List<Cheats.Cheat> fresh = st.load();
            String err = tr.aiError();
            return () -> {
                Toast.makeText(this, I18n.f(S.TRANSLATED, r[0]) + (r[1] > 0 ? "  ·  " + I18n.f(S.NOT_TRANSLATED, r[1]) : "")
                        + (err != null ? "\n" + I18n.f(S.AI_FAILED, err) : ""), Toast.LENGTH_LONG).show();
                showCheats(g, st, fresh, parent, 0);
            };
        }));
        if (!list.isEmpty()) m.add(t(S.EDIT_CHEATS), false, () -> showCheatEditor(g, st, list, parent, 0));
        m.add(t(S.NEW_CHEAT), false, () -> askText(t(S.CHEAT_NAME), "", name -> askCodes(st.strictCodes(), codes -> {
            Cheats.Cheat c = st.newCheat(name, codes);
            list.add(c);
            st.save(list);
            showCheats(g, st, list, parent, list.size() - 1);
        })));
        if (!list.isEmpty()) m.add(t(S.DELETE_ALL_CHEATS), false, () -> {
            ShelfView.Menu sure = new ShelfView.Menu(I18n.f(S.DELETE_ALL_SURE, list.size()), g.title);
            sure.parent = shelfState.menu;
            sure.add(t(S.CANCEL), false, () -> showCheats(g, st, list, parent, 0));
            sure.add(t(S.DELETE_ALL_CHEATS), false, () -> {
                st.save(new ArrayList<>());
                Toast.makeText(this, t(S.DELETED), Toast.LENGTH_SHORT).show();
                showCheats(g, st, st.load(), parent, 0);
            });
            shelf.showMenu(sure);
        });
        m.add("⇣ " + t(S.DOWNLOAD_CHEATS), false, () -> runInBackground(() -> {
            // the store adds what it found; take those back out and let the user choose which to keep
            List<Cheats.Cheat> before = st.load();
            Cheats.netFailed = false;
            Sources.origin.clear();
            int n = st.download();
            boolean offline = Cheats.netFailed;
            // nothing new and a download failed (no network): say so, rather than "0 added" as if the game had none
            if (n <= 0) return () -> Toast.makeText(this, n == -2 ? t(S.WRITE_FAILED) : n < 0 || offline ? t(offline ? S.CHEATS_NET_FAILED : S.CHEATS_NOT_IN_DB)
                    : I18n.f(S.CHEATS_ADDED, 0), Toast.LENGTH_LONG).show();
            java.util.Set<String> had = new java.util.HashSet<>();
            for (Cheats.Cheat c : before) had.add(c.name);
            List<Cheats.Cheat> found = new ArrayList<>();
            for (Cheats.Cheat c : st.load()) {
                boolean code = c.props.containsKey("code");
                for (String l : c.lines) if (!l.startsWith("*")) { code = true; break; }
                if (code && !had.contains(c.name)) { c.enabled = false; found.add(c); }
            }
            st.save(before);
            CheatPick pick = new CheatPick(g, st, before, found, parent);
            return () -> { showCheatPick(pick, 0); if (prefs.getBoolean("pickTranslate", false)) translatePick(pick); };
        }));
        if (!st.strictCodes()) m.add(t(S.RETROARCH_CHEAT_HINT), false, null);
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** Cheats just downloaded, waiting for the user to choose which to import; names shown translated when possible. */
    private static final class CheatPick {
        final Library.Game g;
        final Cheats.Store st;
        final List<Cheats.Cheat> have, found;
        final ShelfView.Menu parent;
        final String[] shown;
        final boolean[] picked;
        ShelfView.Menu menu;
        boolean translating;
        /** Collections the cheats came from, in order; each one's cheats (indexes into found); which are opened. */
        final List<String> groups = new ArrayList<>();
        final List<List<Integer>> members = new ArrayList<>();
        final java.util.Set<String> open = new java.util.HashSet<>();

        CheatPick(Library.Game g, Cheats.Store st, List<Cheats.Cheat> have, List<Cheats.Cheat> found, ShelfView.Menu parent) {
            this.g = g;
            this.st = st;
            this.have = have;
            this.found = found;
            this.parent = parent;
            shown = new String[found.size()];
            picked = new boolean[found.size()];
            for (int i = 0; i < found.size(); i++)
                for (String src : Sources.originOf(found.get(i))) {
                    int k = groups.indexOf(src);
                    if (k < 0) { groups.add(src); members.add(new ArrayList<>()); k = groups.size() - 1; }
                    members.get(k).add(i);
                }
            // cheats whose collection is not known (a file written by hand) form a group of their own
            java.util.Set<Integer> placed = new java.util.HashSet<>();
            for (List<Integer> mem : members) placed.addAll(mem);
            List<Integer> rest = new ArrayList<>();
            for (int i = 0; i < found.size(); i++) if (!placed.contains(i)) rest.add(i);
            if (!rest.isEmpty() && !groups.isEmpty()) { groups.add("?"); members.add(rest); }
            // a single short collection is open from the start; otherwise the player sees a few collections, not a
            // thousand lines
            if (groups.size() == 1 && found.size() <= 30) open.add(groups.get(0));
        }

        /** The list is folded by collection whenever the collections are known, even when there is only one. */
        boolean grouped() { return !groups.isEmpty(); }

        int count() { int n = 0; for (boolean b : picked) if (b) n++; return n; }
    }


    private void showCheatPick(CheatPick p, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.PICK_CHEATS), p.g.title + "  ·  " + I18n.f(S.PICKED, p.count(), p.found.size())
                + (p.translating ? "  ·  " + t(S.TRANSLATING) : ""));
        m.parent = p.parent;
        // ticking looks like switching cheats on, so going back with some ticked imports them instead of dropping them
        m.onBack = () -> { if (p.count() > 0) importPicked(p); else showCheats(p.g, p.st, p.st.load(), p.parent, 0); };
        m.add("⇣ " + I18n.f(S.IMPORT_PICKED, p.count()), false, () -> {
            if (p.count() == 0) return;
            importPicked(p);
        });
        int commonRow = m.labels.size();
        List<Integer> common = commonCheats(p);
        if (!common.isEmpty()) m.add("★ " + I18n.f(S.PICK_COMMON, common.size()), false, () -> {
            for (int i : common) p.picked[i] = true;
            showCheatPick(p, commonRow);
        }).hint(t(S.H_PICK_COMMON));
        if (Ai.from(prefs) != null && p.found.size() > 3) {
            int aiRow = m.labels.size();
            m.add("✦ " + t(S.PICK_AI), false, () -> aiPickCheats(p, aiRow)).hint(t(S.H_PICK_AI));
        }
        if (Translate.target() != null) {
            boolean tr = prefs.getBoolean("pickTranslate", false);
            int trRow = m.labels.size();
            m.add("文 " + t(S.PICK_TRANSLATE), tr, () -> {
                prefs.edit().putBoolean("pickTranslate", !tr).apply();
                if (!tr) translatePick(p);
                showCheatPick(p, trRow);
            }).hint(t(S.H_PICK_TRANSLATE));
        }
        int allRow0 = m.labels.size();
        m.add("☑ " + t(S.SELECT_ALL), false, () -> { java.util.Arrays.fill(p.picked, true); showCheatPick(p, allRow0); });
        m.add("☐ " + t(S.SELECT_NONE), false, () -> { java.util.Arrays.fill(p.picked, false); showCheatPick(p, allRow0 + 1); });
        if (!p.grouped()) {
            for (int i = 0; i < p.found.size(); i++) {
                int idx = i, row = m.labels.size();
                m.add(p.shown[i] != null ? p.shown[i] : p.found.get(i).name, p.picked[i], () -> {
                    p.picked[idx] = !p.picked[idx];
                    showCheatPick(p, row);
                });
            }
        } else {
            // one folding group per collection: its header opens it, then "tick all of it", then its cheats
            for (int k = 0; k < p.groups.size(); k++) {
                String src = p.groups.get(k);
                List<Integer> idx = p.members.get(k);
                String label = src.equals("?") ? t(S.PICK_OTHER) : src;
                int on = 0;
                for (int i : idx) if (p.picked[i]) on++;
                boolean opened = p.open.contains(src);
                int headRow = m.labels.size();
                m.add((opened ? "▾ " : "▸ ") + I18n.f(S.PICK_FROM, label, on, idx.size()), on == idx.size(), () -> {
                    if (!p.open.remove(src)) {
                        p.open.add(src);
                        if (prefs.getBoolean("pickTranslate", false)) translatePick(p);   // the names just opened
                    }
                    showCheatPick(p, headRow);
                }).hint(t(S.H_PICK_FROM));
                if (!opened) continue;
                boolean all = on == idx.size();
                int allRow = m.labels.size();
                m.add("    " + (all ? "☐ " + t(S.SELECT_NONE) : "☑ " + I18n.f(S.PICK_ALL_FROM, label)), false, () -> {
                    for (int i : idx) p.picked[i] = !all;
                    showCheatPick(p, allRow);
                });
                for (int i : idx) {
                    int row = m.labels.size();
                    m.add("    " + (p.shown[i] != null ? p.shown[i] : p.found.get(i).name), p.picked[i], () -> {
                        p.picked[i] = !p.picked[i];
                        showCheatPick(p, row);
                    });
                    List<String> also = new ArrayList<>(Sources.originOf(p.found.get(i)));
                    also.remove(src);
                    if (!also.isEmpty()) m.hint(I18n.f(S.PICK_ALSO_IN, String.join(", ", also)));
                }
            }
        }
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        if (p.menu != null && shelfState.menu == p.menu) m.top = p.menu.top;   // a refresh keeps the scroll position
        p.menu = m;
        shelf.showMenu(m);
    }

    /** Words that mark the cheats most players want: endless health, money, items, max stats, everything unlocked. */
    private static final java.util.regex.Pattern COMMON_CHEAT = java.util.regex.Pattern.compile(
            "(?i)(infinite|unlimited|\\binf\\b|max(imum)?\\b|\\bmax |never die|invinc|god ?mode|one.?hit|all (items|weapons|cards|"
            + "spells|skills|equipment|characters)|unlock (all|everything)|\\b(hp|health|money|gold|cash|exp|rupees?)\\b.*(99|max|full|inf)"
            + "|无限|無限|最大|满值|滿值|无敌|無敵|秒杀|秒殺|全道具|全物品|全部道具|全解锁|全解鎖|金钱|金錢|金币|金幣|经验|經驗|満タン|全アイテム)");

    /** The common cheats among the found ones (at most 25, in list order). */
    private static List<Integer> commonCheats(CheatPick p) {
        List<Integer> r = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < p.found.size() && r.size() < 25; i++) {
            String n = p.found.get(i).name, z = p.shown[i];
            if (!COMMON_CHEAT.matcher(n).find() && (z == null || !COMMON_CHEAT.matcher(z).find())) continue;
            if (seen.add(n.toLowerCase(java.util.Locale.ROOT))) r.add(i);
        }
        return r;
    }

    /** The AI ticks the cheats most players want for this game (it sees only the names). */
    private void aiPickCheats(CheatPick p, int row) {
        Ai ai = Ai.from(prefs);
        if (ai == null) return;
        Toast.makeText(this, t(S.THINKING), Toast.LENGTH_SHORT).show();
        StringBuilder list = new StringBuilder();
        int n = Math.min(p.found.size(), 600);
        for (int i = 0; i < n; i++) list.append(i).append(": ").append(p.found.get(i).name).append('\n');
        String game = p.g.title + ", " + platformName(p.g);
        new Thread(() -> {
            String a = ai.chat("From a list of cheat codes for a video game, choose the 10 to 20 that most players would want to "
                    + "switch on (endless health or lives, money, items, experience, max stats, unlocks). Leave out joker/button "
                    + "codes, debug and region fixes, and near-duplicates. Reply with the chosen numbers only, separated by commas.",
                    "Game: " + game + "\nCheats:\n" + list, 400);
            String err = ai.error;
            main.post(() -> {
                if (a == null) { Toast.makeText(this, I18n.f(S.AI_FAILED, err), Toast.LENGTH_LONG).show(); return; }
                int got = 0;
                java.util.regex.Matcher mm = java.util.regex.Pattern.compile("\\d+").matcher(a);
                while (mm.find()) {
                    try {
                        int i = Integer.parseInt(mm.group());
                        if (i < n && !p.picked[i]) { p.picked[i] = true; got++; }
                    } catch (NumberFormatException ignored) { }
                }
                // open the collections the ticks are in, so the player sees what was chosen
                for (int k = 0; k < p.groups.size(); k++)
                    for (int i : p.members.get(k)) if (p.picked[i]) { p.open.add(p.groups.get(k)); break; }
                Toast.makeText(this, I18n.f(S.PICK_AI_DONE, got), Toast.LENGTH_SHORT).show();
                if (p.menu != null && shelfState.menu == p.menu) showCheatPick(p, row);
            });
        }, "ai-pick").start();
    }

    private void importPicked(CheatPick p) {
        List<Cheats.Cheat> list = new ArrayList<>(p.have);
        for (int i = 0; i < p.found.size(); i++) {
            if (!p.picked[i]) continue;
            Cheats.Cheat c = p.found.get(i);
            if (p.shown[i] != null && !p.shown[i].equals(c.name)) {
                c.lines.add(0, "*" + c.name);   // the original name stays as a note
                c.name = p.shown[i];
            }
            list.add(c);
        }
        st(p).save(list);
        Toast.makeText(this, I18n.f(S.CHEATS_ADDED, p.count()), Toast.LENGTH_LONG).show();
        p.menu = null;
        showCheats(p.g, p.st, p.st.load(), p.parent, p.have.size());
    }

    private static Cheats.Store st(CheatPick p) { return p.st; }

    /** Translates the found names into the interface language in the background, refreshing the list as they come. */
    private void translatePick(CheatPick p) {
        String lang = Translate.target();
        if (lang == null) return;
        if (p.translating) return;
        // only what the player can see: the opened collections (or the whole short list)
        java.util.Set<Integer> want = new java.util.TreeSet<>();
        if (!p.grouped()) for (int i = 0; i < p.found.size(); i++) want.add(i);
        else for (int k = 0; k < p.groups.size(); k++) if (p.open.contains(p.groups.get(k))) want.addAll(p.members.get(k));
        List<String> names = new ArrayList<>();
        for (int i : want) if (p.shown[i] == null && Translate.needs(p.found.get(i).name)) names.add(p.found.get(i).name);
        if (names.isEmpty()) return;
        p.translating = true;
        refreshPick(p);
        new Thread(() -> {
            Translate tr = new Translate(new File(getFilesDir(), "translations.tsv"), lang, Ai.from(prefs));
            tr.context = p.g.title;
            tr.prefetch(names);   // with an AI service: all of them in a few requests
            int done = 0;
            for (int i : want) {
                String n = p.found.get(i).name;
                if (p.shown[i] != null || !Translate.needs(n)) continue;
                String z = tr.translate(n);
                if (z != null) p.shown[i] = z;
                if (++done % 12 == 0) main.post(() -> refreshPick(p));
            }
            p.translating = false;
            String err = tr.aiError();
            main.post(() -> {
                refreshPick(p);
                if (err != null) Toast.makeText(this, I18n.f(S.AI_FAILED, err), Toast.LENGTH_LONG).show();
            });
        }, "pick-translate").start();
    }

    /** Redraws the picker with new names if it is still the menu on screen, keeping the cursor where it is. */
    private void refreshPick(CheatPick p) {
        if (p.menu == null || shelf == null || shelfState.menu != p.menu) return;
        showCheatPick(p, p.menu.sel);
    }

    /** Rename or delete single cheats. */
    private void showCheatEditor(Library.Game g, Cheats.Store st, List<Cheats.Cheat> list, ShelfView.Menu parent, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.EDIT_CHEATS), g.title);
        m.parent = parent;
        m.onBack = () -> showCheats(g, st, list, parent, 0);   // back to the cheat list, with the new names
        for (int i = 0; i < list.size(); i++) {
            Cheats.Cheat c = list.get(i);
            int row = i;
            m.add(c.name, false, () -> {
                ShelfView.Menu one = new ShelfView.Menu(c.name, g.title);
                one.parent = shelfState.menu;
                one.add(t(S.RENAME), false, () -> askText(t(S.CHEAT_NAME), c.name, name -> {
                    c.name = name;
                    st.save(list);
                    showCheatEditor(g, st, list, parent, row);
                }));
                one.add(t(S.DELETE_CHEAT), false, () -> {
                    list.remove(c);
                    st.save(list);
                    showCheatEditor(g, st, list, parent, Math.max(0, row - 1));
                });
                shelf.showMenu(one);
            });
        }
        m.sel = Math.max(0, Math.min(sel, m.labels.size() - 1));
        shelf.showMenu(m);
    }

    /** Several lines of cheat code, "XXXXXXXX YYYYYYYY" each; anything else is refused with a hint. */
    private void askCodes(boolean strict, java.util.function.Consumer<List<String>> done) {
        int theme = Palette.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        EditText field = new EditText(new android.view.ContextThemeWrapper(this, theme));
        field.setSingleLine(false);
        field.setMinLines(4);
        field.setHint(strict ? "12345678 0000FFFF" : "82025F42 0063");
        field.setTypeface(android.graphics.Typeface.MONOSPACE);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        AlertDialog d = new AlertDialog.Builder(this, theme).setTitle(t(S.CHEAT_CODES)).setView(inset(field))
                .setPositiveButton(t(S.DONE), null).setNegativeButton(t(S.CANCEL), null).create();
        d.setOnShowListener(x -> {
            field.requestFocus();
            d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                List<String> lines = new ArrayList<>();
                for (String l : field.getText().toString().toUpperCase(Locale.ROOT).split("\\n")) {
                    String c = l.trim().replaceAll("\\s+", " ");
                    if (c.isEmpty()) continue;
                    if (strict && !c.matches("[0-9A-F]{8} [0-9A-F]{8}")) { field.setError(t(S.BAD_CODES)); return; }
                    lines.add(c);
                }
                if (lines.isEmpty()) { field.setError(t(S.BAD_CODES)); return; }
                d.dismiss();
                done.accept(lines);
            });
        });
        padKeys(d);
        d.show();
    }

    // ---- picture sources: the order between Pegasus packs, ES-DE and RetroArch, overall and per game ----

    private void loadArtSources() {
        Library.artOrder = Library.parseArtOrder(prefs.getString("artOrder", null));
        java.util.Map<String, String> m = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, ?> e : prefs.getAll().entrySet())
            if (e.getKey().startsWith("artSrc:") && e.getValue() instanceof String) m.put(e.getKey().substring(7), (String) e.getValue());
        Library.artChoice = m;
    }

    private static String sourceName(String src) {
        return src.equals(Library.PEGASUS) ? t(S.SRC_PEGASUS) : src.equals(Library.ESDE) ? "ES-DE" : src.equals(Library.SAMENAME) ? t(S.SRC_SAMENAME) : "RetroArch";
    }

    private String artOrderLine() {
        StringBuilder b = new StringBuilder();
        for (String s : Library.artOrder) b.append(b.length() == 0 ? "" : " › ").append(sourceName(s));
        return b.toString();
    }

    /** Every game looks for its pictures again and the screens redraw (the source order changed). */
    private void artSourcesChanged() {
        if (lib != null) for (Library.Platform p : lib.platforms) for (Library.Game g : p.games) g.forgetArt();
        icons.forgetTiles();
        top.reset();
        shelf.invalidate();
    }

    private String artOrderLabel() { return t(S.ART_ORDER) + "  ·  " + artOrderLine(); }

    /** The order as a list; A moves a source to the top. {@code row} is the settings row that shows the order. */
    private void showArtOrderMenu(ShelfView.Menu parent, int row) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.ART_ORDER), null);
        m.parent = parent;
        String[] order = Library.artOrder;
        for (int i = 0; i < order.length; i++) {
            String src = order[i];
            m.add((i + 1) + ".  " + sourceName(src), i == 0, () -> {
                java.util.List<String> l = new java.util.ArrayList<>(java.util.Arrays.asList(Library.artOrder));
                l.remove(src);
                l.add(0, src);
                Library.artOrder = l.toArray(new String[0]);
                prefs.edit().putString("artOrder", String.join(",", l)).apply();
                artSourcesChanged();
                if (row >= 0 && row < parent.labels.size()) parent.labels.set(row, artOrderLabel());
                showArtOrderMenu(parent, row);
            }).hint(t(S.H_ART_ORDER));
        }
        m.sel = 0;
        shelf.showMenu(m);
    }

    @Override public String artSourceLine(Library.Game g) {
        String c = Library.artChoice.get(g.key());
        return c == null ? t(S.ART_FOLLOW) : sourceName(c);
    }

    /** What one source has for this game: "Cover, Logo, Video", or "no pictures". */
    private String sourceHas(Library.Game g, String src) {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (String kind : new String[]{"box_front", "background", "logo"}) if (g.fromSource(src, kind) != null) l.add(picNoun(kind));
        if (g.fromSource(src, "video") != null) l.add(t(S.DISPLAY_VIDEO));
        return l.isEmpty() ? t(S.ART_NOTHING) : String.join(I18n.code().startsWith("zh") || I18n.code().equals("ja") ? "、" : ", ", l);
    }

    @Override public void onArtSource(Library.Game g, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.ART_SOURCE), g.title);
        m.parent = parent;
        String now = Library.artChoice.get(g.key());
        m.add(t(S.ART_FOLLOW) + "  ·  " + artOrderLine(), now == null, () -> setArtSource(g, null)).hint(t(S.H_ART_SOURCE));
        for (String src : Library.ART_SOURCES)
            m.add(sourceName(src) + "  ·  " + sourceHas(g, src), src.equals(now), () -> setArtSource(g, src)).hint(t(S.H_ART_SOURCE));
        shelf.showMenu(m);
    }

    private void setArtSource(Library.Game g, String src) {
        java.util.Map<String, String> m = new java.util.HashMap<>(Library.artChoice);
        if (src == null) { m.remove(g.key()); prefs.edit().remove("artSrc:" + g.key()).apply(); }
        else { m.put(g.key(), src); prefs.edit().putString("artSrc:" + g.key(), src).apply(); }
        Library.artChoice = m;
        g.forgetArt();
        icons.forget(g, null);
        shelf.closeMenu();
        top.reset();
        shelf.invalidate();
        onFocus(g);
    }

    @Override public void onDisplayModeChanged(Library.Game g) {
        top.reset();
        onFocus(shelf.selected());
    }

    // ---- NEW badges: games marked as seen are kept in files/seennew.txt (one key per line) ----

    private void loadSeenNew() {
        ShelfView.newBadges = prefs.getBoolean("newBadges", true);
        ShelfView.seenNew.clear();
        File f = new File(getFilesDir(), "seennew.txt");
        if (!f.isFile()) return;
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), java.nio.charset.StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) if (!line.isEmpty()) ShelfView.seenNew.add(line);
        } catch (java.io.IOException ignored) {
        }
    }

    @Override public void onMarkSeen(List<Library.Game> games) {
        StringBuilder add = new StringBuilder();
        int n = 0;
        for (Library.Game g : games) if (ShelfView.seenNew.add(g.key())) { add.append(g.key()).append('\n'); n++; }
        if (add.length() > 0) {
            try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(new File(getFilesDir(), "seennew.txt"), true), java.nio.charset.StandardCharsets.UTF_8)) {
                w.write(add.toString());
            } catch (java.io.IOException ignored) {
            }
        }
        Toast.makeText(this, I18n.f(S.MARKED_SEEN, n), Toast.LENGTH_SHORT).show();
        if (shelf != null) shelf.invalidate();
        if (top != null && shelf != null) { top.reset(); onFocus(shelf.selected()); }
    }

    /** Every game that shows a NEW badge right now. */
    private List<Library.Game> allNewGames() {
        List<Library.Game> out = new ArrayList<>();
        if (lib == null || shelf == null) return out;
        for (Library.Game g : lib.byKey.values()) if (g.pkg == null && shelf.isNew(g)) out.add(g);
        return out;
    }

    @Override public void onHideGame(Library.Game g) {
        hiddenGames.add(g.key());
        hiddenGamesChanged();
    }

    /** Settings list of hidden games and apps; picking one shows it again. */
    private void showHiddenGamesMenu(ShelfView.Menu parent, int sel) {
        if (shelf == null || lib == null) return;
        ShelfView.Menu m = new ShelfView.Menu(t(S.HIDDEN_GAMES), null);
        m.parent = parent;
        List<String> keys = new ArrayList<>();
        for (String k : hiddenGames) if (lib.byKey.containsKey(k)) keys.add(k);
        keys.sort((a, b) -> lib.byKey.get(a).title.compareTo(lib.byKey.get(b).title));
        for (int i = 0; i < keys.size(); i++) {
            String k = keys.get(i);
            Library.Game g = lib.byKey.get(k);
            int idx = i;
            m.add(g.title + "  ·  " + g.platform.title(), true, () -> {
                hiddenGames.remove(k);
                hiddenGamesChanged();
                if (hiddenGames.isEmpty()) onSettings(); else showHiddenGamesMenu(parent, idx);
            });
        }
        m.sel = Math.max(0, Math.min(sel, keys.size() - 1));
        shelf.showMenu(m);
    }

    // ---- play time ----

    private boolean hasUsageAccess() {
        AppOpsManager ops = getSystemService(AppOpsManager.class);
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    /** Time {@code pkg} spent in the foreground between two moments, from the system's usage events. */
    private long foregroundTime(String pkg, long from, long to) {
        UsageStatsManager um = getSystemService(UsageStatsManager.class);
        UsageEvents events = um.queryEvents(from, to);
        UsageEvents.Event e = new UsageEvents.Event();
        long total = 0, since = -1;
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            if (!pkg.equals(e.getPackageName())) continue;
            int type = e.getEventType();
            if (type == UsageEvents.Event.ACTIVITY_RESUMED) {
                if (since < 0) since = e.getTimeStamp();
            } else if ((type == UsageEvents.Event.ACTIVITY_PAUSED || type == UsageEvents.Event.ACTIVITY_STOPPED) && since >= 0) {
                total += e.getTimeStamp() - since;
                since = -1;
            }
        }
        if (since >= 0) total += to - since;
        return total;
    }

    /** How often the handheld was started: tells whether two uptimes belong together. */
    private int bootCount() {
        return android.provider.Settings.Global.getInt(getContentResolver(), android.provider.Settings.Global.BOOT_COUNT, 0);
    }

    /** Called when we come back to the front: adds the finished session to the game's play time. */
    private void finishPlaySession() { finishPlaySession(true); }

    /** {@code quitNote}: say so when the game was over within seconds (off when the player left it running). */
    private void finishPlaySession(boolean quitNote) {
        String running = prefs.getString("running", null);
        if (running == null) return;
        prefs.edit().remove("running").apply();
        String[] parts = running.split("\n");
        if (parts.length < 3) return;
        long start, now = System.currentTimeMillis();
        try { start = Long.parseLong(parts[1]); } catch (NumberFormatException e) { return; }
        long spent = now - start;
        Library.Game ran = lib != null ? lib.byKey.get(parts[0]) : null;
        if (quitNote && spent < 6000 && spent >= 0 && ran != null && ran.pkg == null) {
            // back within a few seconds: the emulator most likely could not open the game
            Toast.makeText(this, t(S.QUIT_AT_ONCE), Toast.LENGTH_LONG).show();
        }
        if (hasUsageAccess() && !parts[2].isEmpty()) {
            try { spent = foregroundTime(parts[2], start, now); } catch (Exception ignored) { }
        } else {
            // without usage access the clock is all there is: leave out the time the handheld slept meanwhile
            String[] up = prefs.getString("runningUp", "").split(":");
            long awake = android.os.SystemClock.uptimeMillis();
            long dark = darkTotal + (darkSince >= 0 ? awake - darkSince : 0);
            if (up.length == 2 && up[0].equals(String.valueOf(bootCount())))
                try { spent = Math.min(spent, awake - Long.parseLong(up[1]) - dark); } catch (NumberFormatException ignored) { }
        }
        spent = Math.max(0, Math.min(spent, MAX_SESSION));
        String key = parts[0];
        // per-day totals feed the "this week" chart on the statistics page
        String day = "day:" + new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date(now));
        // the game's own day totals (its play history chart) and how often it was played
        java.util.TreeMap<String, Long> gdays = gameDays(key);
        gdays.merge(day.substring(4), spent, Long::sum);
        while (gdays.size() > 60) gdays.pollFirstEntry();
        List<String> ses = new ArrayList<>(java.util.Arrays.asList(prefs.getString("sessions:" + key, "").split(",")));
        ses.removeIf(String::isEmpty);
        int plays = prefs.getInt("plays:" + key, ses.size()) + 1;
        prefs.edit().putLong("time:" + key, prefs.getLong("time:" + key, 0) + spent).putLong("last:" + key, now)
                .putLong(day, prefs.getLong(day, 0) + spent).putString("gday:" + key, joinDays(gdays)).putInt("plays:" + key, plays).apply();
        // the last sessions' times, so screenshots taken while the game ran can be found again; "~" the time played
        ses.add(start + "-" + now + "~" + spent);
        PlayLog.Entry logged = new PlayLog.Entry(start, now, spent, key, ran != null ? ran.title : key, ran != null ? ran.platform.title() : "");
        File logDir = getFilesDir();
        java.util.Map<String, Library.Game> logKeys = lib != null ? lib.byKey : null;
        long logStart = start;
        PlayLog.later(() -> {
            PlayLog.backfill(logDir, prefs, logKeys, key, logStart);
            PlayLog.add(logDir, logged);
        });
        while (ses.size() > 40) ses.remove(0);
        prefs.edit().putString("sessions:" + key, String.join(",", ses)).apply();
        int restHours = prefs.getInt("restHours", 2);
        if (restHours > 0 && spent >= restHours * 3_600_000L) {
            long min = spent / 60_000;
            Toast.makeText(this, I18n.f(S.REST_REMIND, min / 60, min % 60), Toast.LENGTH_LONG).show();
        }
        lastShots.remove(parts[0]);
        // play time since the last save backup, for the reminder
        long unbacked = prefs.getLong("unbackedPlay", 0) + spent;
        prefs.edit().putLong("unbackedPlay", unbacked).apply();
        if (unbacked >= BACKUP_REMIND_MS && spent > 0) {
            String mode = prefs.getString("backupRemind", "ask");
            if (mode.equals("auto")) autoBackup();
            else if (mode.equals("ask")) askBackup = true;
        }
        playedCache.clear();
        if (lib != null) applyCustomFolders();   // smart folders: played / most played changed
    }

    // ---- save backup reminder: after some hours of play without a backup, offer one (or make it) ----

    private static final long BACKUP_REMIND_MS = 3 * 3_600_000L;
    private boolean askBackup;

    private void autoBackup() {
        List<File> roots = volumeRoots();
        new Thread(() -> {
            try {
                File dir = Backups.folder(roots);
                Backups.backup(dir, Backups.AUTO);
                // automatic backups keep the newest ten of their own; backups made by hand are never removed here
                List<File> all = Backups.list(dir);
                all.removeIf(f -> !f.getName().startsWith(Backups.AUTO));
                for (int i = 10; i < all.size(); i++) all.get(i).delete();
                prefs.edit().putLong("unbackedPlay", 0).apply();
                main.post(() -> Toast.makeText(this, t(S.AUTO_BACKUP_DONE), Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                main.post(() -> Toast.makeText(this, I18n.f(S.AI_FAILED, String.valueOf(e.getMessage())), Toast.LENGTH_LONG).show());
            }
        }, "backup").start();
    }

    private void showBackupReminder() {
        askBackup = false;
        if (shelf == null) return;
        long h = prefs.getLong("unbackedPlay", 0) / 3_600_000L;
        ShelfView.Menu m = new ShelfView.Menu(t(S.BACKUP_SAVES), I18n.f(S.BACKUP_REMIND, h));
        m.add(t(S.BACKUP_NOW), false, () -> { shelf.closeMenu(); autoBackup(); });
        m.add(t(S.BACKUP_ALWAYS), false, () -> {
            prefs.edit().putString("backupRemind", "auto").apply();
            shelf.closeMenu();
            autoBackup();
        });
        m.add(t(S.BACKUP_LATER), false, () -> { prefs.edit().putLong("unbackedPlay", 0).apply(); shelf.closeMenu(); });
        m.add(t(S.BACKUP_NEVER), false, () -> { prefs.edit().putString("backupRemind", "off").apply(); shelf.closeMenu(); });
        shelf.showMenu(m);
    }

    private String backupRemindLabel() {
        String mode = prefs.getString("backupRemind", "ask");
        return t(mode.equals("auto") ? S.BACKUP_AUTO : mode.equals("off") ? S.OFF : S.BACKUP_ASK);
    }

    private void showBackupRemindMenu(ShelfView.Menu tools) {
        String mode = prefs.getString("backupRemind", "ask");
        ShelfView.Menu m = new ShelfView.Menu(t(S.BACKUP_REMINDER), t(S.BACKUP_REMINDER_HINT));
        m.parent = tools;
        String[] modes = {"ask", "auto", "off"};
        S[] names = {S.BACKUP_ASK, S.BACKUP_AUTO, S.OFF};
        for (int i = 0; i < modes.length; i++) {
            String md = modes[i];
            m.add(t(names[i]), md.equals(mode), () -> {
                prefs.edit().putString("backupRemind", md).apply();
                Toast.makeText(this, t(S.SAVED), Toast.LENGTH_SHORT).show();
                shelf.closeMenu();
            });
        }
        shelf.showMenu(m);
    }

    // ---- game details and screenshots ----

    private static final String[] SHOT_DIRS = {"Pictures/Screenshots", "DCIM/Screenshots", "RetroArch/screenshots", "azahar/screenshots",
            "citra-emu/screenshots", "DraStic/screenshots", "PSP/SCREENSHOT", "dolphin-mmjr/ScreenShots", "dolphin-emu/ScreenShots",
            "duckstation/screenshots", "ARMSX2/snaps", "Pictures/RetroArch"};

    /** Screenshots of a game: named after its file, or taken while it was running (by the recorded play sessions). */
    private List<File> screenshots(Library.Game g) {
        List<long[]> ses = new ArrayList<>();
        for (String s : prefs.getString("sessions:" + g.key(), "").split(",")) {
            int d = s.indexOf('-');
            if (d <= 0) continue;
            int e = s.indexOf('~');
            try { ses.add(new long[]{Long.parseLong(s.substring(0, d)), Long.parseLong(s.substring(d + 1, e < 0 ? s.length() : e)) + 60_000}); } catch (NumberFormatException ignored) { }
        }
        String base = (g.mediaBase != null ? g.mediaBase : new File(g.baseName()).getName()).toLowerCase(Locale.ROOT);
        List<File> out = new ArrayList<>();
        File prim = android.os.Environment.getExternalStorageDirectory();
        java.util.ArrayDeque<File[]> todo = new java.util.ArrayDeque<>();
        for (String d : SHOT_DIRS) todo.add(new File[]{new File(prim, d)});
        int dirs = 0;
        while (!todo.isEmpty() && dirs < 200) {
            File dir = todo.poll()[0];
            File[] fs = dir.listFiles();
            if (fs == null) continue;
            dirs++;
            for (File f : fs) {
                if (f.isDirectory()) { todo.add(new File[]{f}); continue; }
                String n = f.getName().toLowerCase(Locale.ROOT);
                if (!(n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp"))) continue;
                boolean mine = base.length() >= 3 && n.contains(base);
                long t = f.lastModified();
                for (long[] s : ses) if (t >= s[0] && t <= s[1]) { mine = true; break; }
                if (mine) out.add(f);
            }
        }
        out.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    @Override public void onDeleteGame(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        if (!deletable(g)) { Toast.makeText(this, t(S.DELETE_FAILED), Toast.LENGTH_SHORT).show(); return; }
        List<File> files = gameFiles(g);
        long size = 0;
        for (File f : files) size += f.length();
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.DELETE_GAME_Q, g.title), I18n.f(S.DELETE_GAME_HINT, gb(size)));
        m.parent = parent;
        // Cancel first, so a quick double press of A does not delete anything
        m.add(t(S.CANCEL), false, () -> shelf.showMenu(parent));
        m.add(t(S.DELETE_GAME), false, () -> {
            shelf.closeMenu();
            new Thread(() -> {
                boolean ok = true;
                for (File f : files) ok &= deleteTree(f);
                boolean done = ok;
                main.post(() -> {
                    Toast.makeText(this, done ? I18n.f(S.GAME_DELETED, g.title) : t(S.DELETE_FAILED), Toast.LENGTH_SHORT).show();
                    sizes.remove(g);
                    // a list opened from the problem centre (duplicates) loses the game at once
                    if (shelf != null && shelfState.current == shelfState.results && shelfState.listTitle != null
                            && shelfState.results.games.contains(g)) {
                        List<Library.Game> rest = new ArrayList<>(shelfState.results.games);
                        rest.remove(g);
                        shelf.showList(shelfState.listTitle, rest, shelfState.listBack);
                    }
                    load();
                });
            }, "delete").start();
        });
        shelf.showMenu(m);
    }

    /** Y → Game info → AI pictures for this game: each kind with whether it has one; a new one replaces it. */
    @Override public void onAiGamePictures(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        if (AiImage.from(prefs) == null) { askImageKey(); return; }
        ShelfView.Menu m = new ShelfView.Menu(t(S.AI_GAME_PICTURES), g.title);
        m.parent = parent;
        for (String kind : PIC_KINDS) {
            boolean has = g.asset(kind) != null;
            String label = picName(kind) + "  ·  " + t(has ? S.PIC_HAVE : S.PIC_NONE);
            if (kind.equals("logo") && (g.original == null || g.original.trim().isEmpty())) {
                m.add(label, false, null).hint(t(S.LOGO_NEEDS_NAME));
                continue;
            }
            PicJob job = picJobs.get(g.key() + "|" + kind);
            if (job != null) label += "  ·  " + t(job.result != null ? S.AI_PIC_WAITING : S.AI_PIC_DRAWING);
            m.add(label, has, () -> aiOneGame(g, kind, m)).hint(job != null ? null : has ? t(S.PIC_REPLACE) : null);
        }
        m.sel = 0;
        shelf.showMenu(m);
    }

    /** Whether a game's name or description still wants the AI (not in this language, empty, or no English name). */
    private static boolean needsText(Library.Game g) {
        String lang = I18n.code();
        return GameText.foreign(g.title, lang) || GameText.foreign(g.description, lang) || g.description.trim().isEmpty()
                || g.original == null || g.original.trim().isEmpty();
    }

    @Override public void onAiGameText(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        Ai ai = Ai.from(prefs);
        if (ai == null) { Toast.makeText(this, t(S.FILL_NEEDS_TEXT_AI), Toast.LENGTH_LONG).show(); showAiMenu(parent, 0); return; }
        Toast.makeText(this, t(S.AI_DRAWING_TEXT), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int n = GameText.translate(ai, g.platform, java.util.Collections.singletonList(g), I18n.code(), k -> { });
            String err = n == 0 ? (ai.error != null ? ai.error : "") : null;
            main.post(() -> {
                Toast.makeText(this, err == null ? t(S.FILL_STEP_DONE) + "  ·  " + g.title : I18n.f(S.AI_FAILED, err), Toast.LENGTH_LONG).show();
                if (err == null) { quietScan = true; load(); }
            });
        }, "game-text-one").start();
    }

    /** Set by the Stop row of a one-game fill. */
    private volatile boolean fillStop;

    /**
     * Y → AI helper → fill in this game: a checklist of what it has and what it lacks (name and description, cover,
     * backdrop, logo). Start fills the gaps one after another, each row saying how it went as it goes: the cover is
     * looked for online first and drawn only when none is found; nothing it already has is touched.
     */
    @Override public void onAiFillGame(Library.Game g, ShelfView.Menu parent) {
        if (shelf == null) return;
        Ai ai = Ai.from(prefs);
        AiImage img = AiImage.from(prefs);
        ShelfView.Menu m = new ShelfView.Menu(t(S.FILL_GAME), g.title);
        m.parent = parent;
        m.reopen = () -> onAiFillGame(g, parent);
        boolean text = needsText(g);
        boolean[] pic = new boolean[PIC_KINDS.length];
        boolean any = text;
        m.add(t(S.FILL_TEXT) + "  ·  " + (!text ? t(S.PIC_HAVE) : ai != null ? t(S.FILL_TODO) : t(S.FILL_NEEDS_TEXT_AI)), !text,
                ai == null && text ? () -> showAiMenu(m, 0) : null);
        for (int i = 0; i < PIC_KINDS.length; i++) {
            String kind = PIC_KINDS[i];
            pic[i] = g.asset(kind) == null;
            String how = !pic[i] ? t(S.PIC_HAVE) : img != null ? t(S.FILL_TODO)
                    : kind.equals("box_front") ? t(S.FILL_ONLINE_ONLY) : t(S.FILL_NEEDS_IMG_AI);
            boolean can = pic[i] && (img != null || kind.equals("box_front"));
            any |= can || (text && ai != null);
            m.add(picNoun(kind) + "  ·  " + how, !pic[i], pic[i] && img == null ? () -> { imageMenuBack = () -> onAiFillGame(g, parent); showImageAiMenu(m, 0); } : null);
        }
        boolean todo = (text && ai != null) || (pic[0]) || (img != null && (pic[1] || pic[2]));
        if (!todo) m.add(t(S.FILL_NOTHING), false, null);
        else m.add(t(S.FILL_START), false, () -> runFillGame(g, m, text && ai != null, pic, ai, img)).hint(t(S.H_FILL_GAME));
        m.sel = todo ? m.labels.size() - 1 : 0;
        shelf.showMenu(m);
    }

    private void runFillGame(Library.Game g, ShelfView.Menu m, boolean text, boolean[] pic, Ai ai, AiImage img) {
        fillStop = false;
        int startRow = m.labels.size() - 1;
        m.labels.set(startRow, t(S.STOP));
        m.actions.set(startRow, () -> fillStop = true);
        m.onBack = () -> { fillStop = true; shelf.showMenu(m.parent); };
        shelf.invalidate();
        // row i of the checklist gets "name · state" while it runs
        java.util.function.BiConsumer<Integer, String> say = (row, state) -> main.post(() -> {
            if (shelf == null || row >= m.labels.size()) return;
            String l = m.labels.get(row);
            int cut = l.indexOf("  ·  ");
            m.labels.set(row, (cut < 0 ? l : l.substring(0, cut)) + "  ·  " + state);
            if (shelfState.menu == m) shelf.invalidate();
        });
        new Thread(() -> {
            int done = 0;
            if (text && !fillStop) {
                say.accept(0, t(S.FILL_DOING));
                int n = GameText.translate(ai, g.platform, java.util.Collections.singletonList(g), I18n.code(), k -> { });
                if (n > 0) { done++; say.accept(0, t(S.FILL_STEP_DONE)); }
                else say.accept(0, I18n.f(S.FILL_STEP_FAILED, ai.error != null ? ai.error : "?"));
            }
            for (int i = 0; i < PIC_KINDS.length && !fillStop; i++) {
                String kind = PIC_KINDS[i];
                if (!pic[i]) continue;
                int row = i + 1;
                if (kind.equals("box_front")) {
                    say.accept(row, t(S.FILL_ONLINE));
                    Covers.Report r = Covers.fetch(this, java.util.Collections.singletonList(g), (d, n, w) -> { }, new Covers.Report());
                    if (!r.got.isEmpty()) { done++; say.accept(row, t(S.FILL_STEP_DONE_ONLINE)); continue; }
                }
                if (img == null) { say.accept(row, kind.equals("box_front") ? t(S.FILL_NOT_ONLINE) : t(S.FILL_NEEDS_IMG_AI)); continue; }
                if (kind.equals("logo") && (g.original == null || g.original.trim().isEmpty())) { say.accept(row, t(S.LOGO_NEEDS_NAME)); continue; }
                say.accept(row, t(S.FILL_DRAWING));
                android.graphics.Bitmap b = drawGamePicture(img, g, kind);
                boolean ok = false;
                if (b != null) {
                    File dir = ownMediaDir(g);
                    dir.mkdirs();
                    try (java.io.FileOutputStream o = new java.io.FileOutputStream(new File(dir, picFile(kind)))) {
                        o.write(AiImage.png(b));
                        ok = true;
                    } catch (IOException e) {
                        img.error = e.getMessage();
                    }
                }
                if (ok) { done++; say.accept(row, t(S.FILL_STEP_DONE)); }
                else say.accept(row, I18n.f(S.FILL_STEP_FAILED, img.error != null ? img.error.split("\n")[0] : "?"));
            }
            int made = done;
            boolean stopped = fillStop;
            main.post(() -> {
                if (shelf == null) return;
                m.labels.set(startRow, stopped ? t(S.COVERS_STOPPED) : I18n.f(S.FILL_ALL_DONE, made));
                m.actions.set(startRow, null);
                m.onBack = null;
                if (shelfState.menu == m) shelf.invalidate();
                else Toast.makeText(this, I18n.f(S.FILL_ALL_DONE, made) + "  ·  " + g.title, Toast.LENGTH_LONG).show();
                if (made > 0) { newPictures(java.util.Collections.singletonList(g)); quietScan = true; load(); }
            });
        }, "fill-game").start();
    }

    /**
     * These games have new pictures in their own folders. A scan alone does not show them when a game had such a folder
     * already (a backdrop but no cover, say): the games found are the same, so the library on screen is kept.
     */
    private void newPictures(List<Library.Game> gs) {
        for (Library.Game g : gs) {
            // the same two places a scan looks in: under the file's name, then (several discs) under the shared name
            File dir = new File(GameText.ownDir(g.platform, g), "media/" + new File(g.baseName()).getName());
            if (!dir.isDirectory()) dir = ownMediaDir(g);
            g.useOwnMedia(dir);
            icons.forget(g, dir);
        }
        top.reset();
        if (shelf == null) return;
        shelf.invalidate();
        if (shelfState.menu == null) onFocus(shelf.selected());   // under a menu, closing it does that
    }

    /** Draws one picture of a game (a logo comes back cut out), or null with the reason in ai.error. */
    private static android.graphics.Bitmap drawGamePicture(AiImage ai, Library.Game g, String kind) {
        String platform = Library.platformTitle(g.platform.system.isEmpty() ? g.platform.name : g.platform.system);
        if (kind.equals("box_front")) return ai.generate(AiImage.coverPrompt(g.title, g.original, platform), "1024x1536");
        if (kind.equals("background")) return ai.generate(AiImage.gameBackdropPrompt(g.title, g.original, platform), "1536x1024");
        android.graphics.Bitmap b = ai.generate(AiImage.logoPrompt(g.original.trim()), "1536x1024", true);
        return b == null ? null : AiImage.cutOut(b);
    }

    private static String picFile(String kind) {
        return kind.equals("box_front") ? "cover.png" : kind.equals("background") ? "background.png" : "logo.png";
    }

    /** One game's picture being drawn, then waiting for the player to take it or not. */
    private static final class PicJob {
        final Library.Game g;
        final String kind, id;
        final long start = System.currentTimeMillis();
        volatile boolean cancelled;
        File result;
        ShelfView.Menu menu;

        PicJob(Library.Game g, String kind) { this.g = g; this.kind = kind; id = g.key() + "|" + kind; }
    }

    /** Running or finished-but-not-decided pictures, by game key and kind. */
    private final java.util.Map<String, PicJob> picJobs = new java.util.HashMap<>();

    /**
     * A new picture for one game: a page that counts the seconds while it is drawn (it can go on in the background
     * or be cancelled), then the picture on the top screen to take, draw again or throw away. Nothing is replaced
     * until the player says so.
     */
    private void aiOneGame(Library.Game g, String kind, ShelfView.Menu parent) {
        PicJob have = picJobs.get(g.key() + "|" + kind);
        if (have != null) {
            if (have.result != null) showPicReady(have, parent); else showPicMaking(have, parent);
            return;
        }
        AiImage ai = AiImage.from(prefs);
        if (ai == null) { askImageKey(); return; }
        PicJob j = new PicJob(g, kind);
        picJobs.put(j.id, j);
        File tmp = new File(getCacheDir(), "ai-picture-" + Integer.toHexString(j.id.hashCode()) + "-" + j.start + ".png");   // a cancelled run finishing late must not touch the next one's file
        new Thread(() -> {
            android.graphics.Bitmap b = drawGamePicture(ai, g, kind);
            boolean ok = false;
            if (b != null && !j.cancelled) {
                try (java.io.FileOutputStream o = new java.io.FileOutputStream(tmp)) {
                    o.write(AiImage.png(b));
                    ok = true;
                } catch (IOException e) {
                    ai.error = e.getMessage();
                }
            }
            boolean made = ok;
            String err = ai.error;
            main.post(() -> {
                if (j.cancelled) { tmp.delete(); return; }
                boolean watching = shelf != null && j.menu != null && shelfState.menu == j.menu;
                if (!made) {
                    picJobs.remove(j.id);
                    Toast.makeText(this, I18n.f(S.AI_IMG_FAILED, err), Toast.LENGTH_LONG).show();
                    if (watching) shelf.showMenu(parent);
                    return;
                }
                j.result = tmp;
                if (watching) showPicReady(j, parent);
                else Toast.makeText(this, I18n.f(S.AI_PIC_READY_LATER, picNoun(kind), g.title, t(S.AI_GAME_PICTURES)), Toast.LENGTH_LONG).show();
            });
        }, "ai-one-picture").start();
        showPicMaking(j, parent);
    }

    /** The picture's plain name for sentences ("cover", not the menu's "make a cover with AI"). */
    private static String picNoun(String kind) {
        return t(kind.equals("box_front") ? S.DISPLAY_COVER : kind.equals("background") ? S.BACKGROUND_IMAGE : S.DISPLAY_LOGO);
    }

    private String picElapsed(PicJob j) {
        return I18n.f(S.AI_PIC_ELAPSED, (System.currentTimeMillis() - j.start) / 1000);
    }

    private void showPicMaking(PicJob j, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.AI_PIC_MAKING, picNoun(j.kind)), j.g.title);
        m.parent = parent;
        m.add(picElapsed(j), false, null);
        // going back (or this row) leaves it drawing; a message says when it is done
        m.add(t(S.AI_PIC_BACKGROUND), false, () -> shelf.showMenu(parent));
        m.add(t(S.AI_PIC_CANCEL), false, () -> {
            j.cancelled = true;
            picJobs.remove(j.id);
            Toast.makeText(this, t(S.AI_PIC_CANCELLED), Toast.LENGTH_SHORT).show();
            shelf.showMenu(parent);
        }).hint(t(S.AI_PIC_CANCEL_HINT));
        m.sel = 1;
        j.menu = m;
        shelf.showMenu(m);
        Runnable tick = new Runnable() {
            @Override public void run() {
                if (shelf == null || shelfState.menu != m || j.result != null || j.cancelled) return;
                m.labels.set(0, picElapsed(j));
                shelf.invalidate();
                main.postDelayed(this, 1000);
            }
        };
        main.postDelayed(tick, 1000);
    }

    private void showPicReady(PicJob j, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(I18n.f(S.AI_PIC_READY, picNoun(j.kind)), j.g.title);
        m.parent = parent;
        m.add(t(S.AI_PIC_USE), false, () -> {
            File dir = ownMediaDir(j.g);
            dir.mkdirs();
            boolean ok;
            try (java.io.InputStream in = new java.io.FileInputStream(j.result);
                 java.io.FileOutputStream o = new java.io.FileOutputStream(new File(dir, picFile(j.kind)))) {
                Backups.copy(in, o);
                ok = true;
            } catch (IOException e) {
                ok = false;
            }
            picJobs.remove(j.id);
            j.result.delete();
            if (!ok) { Toast.makeText(this, I18n.f(S.AI_FAILED, ""), Toast.LENGTH_LONG).show(); return; }
            j.g.useOwnMedia(dir);
            if (j.kind.equals("box_front")) {
                try { new File(dir, Library.COVER_ON_TILE).createNewFile(); } catch (IOException ignored) { }
            }
            icons.forget(j.g, dir);
            Toast.makeText(this, t(S.SAVED), Toast.LENGTH_SHORT).show();
            onAiGamePictures(j.g, parent.parent);
            shelf.invalidate();
            onFocus(j.g);
        });
        m.add(t(S.AI_PIC_AGAIN), false, () -> {
            picJobs.remove(j.id);
            j.result.delete();
            aiOneGame(j.g, j.kind, parent);
        });
        m.add(t(S.AI_PIC_DISCARD), false, () -> {
            picJobs.remove(j.id);
            j.result.delete();
            shelf.showMenu(parent);
            onFocus(j.g);
        });
        // back keeps the picture waiting; the game's picture menu offers it again
        m.onBack = () -> { shelf.showMenu(parent); onFocus(j.g); };
        j.menu = m;
        shelf.showMenu(m);
        top.showPicture(j.result, j.g.title + "  ·  " + picNoun(j.kind));
    }

    @Override public void onDetails(Library.Game g) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.DETAILS), g.title);
        m.parent = shelfState.menu;
        m.add(t(S.PLATFORM) + "  ·  " + g.platform.title(), false, null);
        String about = g.description == null ? "" : g.description.replace("\\n", "\n").trim();   // Pegasus files can carry a written-out \n
        if (!about.isEmpty()) {
            String head = about.replace('\n', ' ');
            if (head.length() > 18) head = head.substring(0, 18) + "…";
            m.add(door(t(S.DESC_ROW) + "  ·  " + head), false, () -> showDescription(g, about, m)).hint(t(S.H_DESC_ROW));
        }
        if (g.original != null && !g.original.isEmpty()) m.add(t(S.ORIGINAL_NAME) + "  ·  " + g.original, false, null);
        m.add(t(S.FILE) + "  ·  " + g.path.getName(), false, null);
        long size = g.path.length();
        for (String d : g.discs) size += new File(g.dir, d).length();
        String sz = size >= 1L << 30 ? String.format(Locale.ROOT, "%.2f GB", size / (double) (1L << 30)) : size >= 1L << 20 ? (size >> 20) + " MB" : Math.max(1, size >> 10) + " KB";
        m.add(t(S.SIZE) + "  ·  " + sz + (g.discs.isEmpty() ? "" : "  ·  " + I18n.f(S.DISCS, g.discs.size() + 1)), false, null);
        m.add(t(S.LOCATION) + "  ·  " + g.path.getParent(), false, null);
        m.add(t(S.EMULATOR) + "  ·  " + Library.emulatorLabel(gameCmd(g)), false, null);
        for (String s : playedTags(g)) if (s != null) m.add(s, false, null);
        int shotRow = m.labels.size();
        m.add(t(S.SCREENSHOTS) + "  ·  …", false, null);
        shelf.showMenu(m);
        new Thread(() -> {
            List<File> shots = screenshots(g);
            main.post(() -> {
                if (shelfState.menu != m) return;
                m.labels.set(shotRow, t(S.SCREENSHOTS) + "  ·  " + shots.size());
                if (!shots.isEmpty()) m.actions.set(shotRow, () -> showScreenshots(g, shots, m, 0));
                if (shelf != null) shelf.invalidate();
            });
        }, "shots").start();
    }

    /** The whole description on the upper screen, scrolled with up and down. */
    private void showDescription(Library.Game g, String about, ShelfView.Menu parent) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.DESC_ROW), g.title);
        m.parent = parent;
        m.add(t(S.DESC_SCROLL), false, null);
        m.onScroll = dir -> { if (top.scrollText(dir)) onCue(Sfx.MOVE); };
        m.onBack = () -> { shelf.showMenu(parent); onFocus(g); };
        shelf.showMenu(m);
        top.showLongText(g.title + "\n\n" + about);
    }

    private void showScreenshots(Library.Game g, List<File> shots, ShelfView.Menu parent, int sel) {
        ShelfView.Menu m = new ShelfView.Menu(t(S.SCREENSHOTS), g.title + "  ·  " + shots.size());
        m.parent = parent;
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag(I18n.code()));
        for (File f : shots) m.add(df.format(new Date(f.lastModified())), false, null);
        m.onSelect = i -> top.showPicture(shots.get(i), g.title + "  ·  " + df.format(new Date(shots.get(i).lastModified())));
        m.onBack = () -> { shelf.showMenu(parent); onFocus(g); };
        m.sel = sel;
        shelf.showMenu(m);
        m.onSelect.accept(sel);
    }

    /** Play time and last-played text per game, worked out at most once a minute (list rows ask on every frame). */
    private final java.util.Map<String, String[]> playedCache = new java.util.HashMap<>();
    private long playedCacheAt;

    private String[] playedTags(Library.Game g) {
        long now = SystemClock.uptimeMillis();
        if (now - playedCacheAt > 60_000) { playedCache.clear(); playedCacheAt = now; }
        String[] t = playedCache.get(g.key());
        if (t == null) playedCache.put(g.key(), t = computePlayedTags(g));
        return t;
    }

    private String[] computePlayedTags(Library.Game g) {
        long ms = prefs.getLong("time:" + g.key(), 0), last = prefs.getLong("last:" + g.key(), 0);
        String played = null, when = null;
        if (ms >= 60_000) {
            long min = ms / 60_000;
            played = "⏱ " + (min >= 60 ? I18n.f(S.PLAYED_HM, min / 60, min % 60) : I18n.f(S.PLAYED_M, min));
        }
        if (last > 0) {
            String d = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.forLanguageTag(I18n.code())).format(new Date(last));
            when = I18n.f(S.LAST_PLAYED, d);
        }
        Achievements.Game a = Achievements.find(prefs, g);
        String trophies = a != null && a.total > 0 ? "🏆 " + a.got + " / " + a.total : null;
        return new String[]{played, when, trophies, statusTag(g)};
    }

    // ---- input: gamepad keys and the left stick drive the lower-screen shelf, whichever window has focus ----

    /** The key last pressed down on the "game on the other screen" page, or -1. */
    private int noteKeyDown = -1;

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (gameElsewhere) {
            // the dark note: A (or Start) says the game is over; nothing else moves the hidden shelf
            int c = e.getKeyCode();
            if (c == KeyEvent.KEYCODE_VOLUME_UP || c == KeyEvent.KEYCODE_VOLUME_DOWN || c == KeyEvent.KEYCODE_HOME) return super.dispatchKeyEvent(e);
            if (elsewhereNote == null) { lastInput = SystemClock.uptimeMillis(); return handleKey(e) || super.dispatchKeyEvent(e); }
            // the guide page is used by touch: typing a question goes to its text box, and a pad key that lands here
            // after a tap (meant for the game) does nothing; only its Done button ends the game
            android.view.View focus = getCurrentFocus();
            if (focus instanceof EditText) return super.dispatchKeyEvent(e);
            if (elsewhereMode().equals("guide")) {
                if (e.getAction() == KeyEvent.ACTION_UP && elsewhereText != null) wakeNote(elsewhereText);
                return super.dispatchKeyEvent(e) || true;
            }
            // only a key pressed while this page is up counts: the release of the A that started the game lands
            // here a moment later, and taken as "the game is over" it closed the game before it could open
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) noteKeyDown = c;
            if (e.getAction() == KeyEvent.ACTION_UP && noteKeyDown != c) return true;
            if (e.getAction() == KeyEvent.ACTION_UP) {
                noteKeyDown = -1;
                boolean ok = c == KeyEvent.KEYCODE_BUTTON_A || c == KeyEvent.KEYCODE_BUTTON_START || c == KeyEvent.KEYCODE_ENTER || c == KeyEvent.KEYCODE_DPAD_CENTER;
                if (!ok || elsewhereText.getAlpha() < 0.5f) wakeNote(elsewhereText);
                else if (elsewhereMode().equals("launcher")) hideElsewhereNote();
                else leaveGameElsewhere();
            }
            return true;
        }
        return handleKey(e) || super.dispatchKeyEvent(e);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        lastTouchAt = SystemClock.uptimeMillis();
        if (gameElsewhere) { lastInput = lastTouchAt; return super.dispatchTouchEvent(e); }
        if (swapped && noteActivity(e)) return true;
        return super.dispatchTouchEvent(e);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return handleMotion(e) || super.dispatchGenericMotionEvent(e);
    }

    private boolean handleKey(KeyEvent e) {
        if (shelf == null || lib == null) return false;
        int code = e.getKeyCode();
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_HOME) return false;
        if (noteActivity(e)) return true; // the key only woke the screensaver
        code = remap(code);
        if (askDialogKey(code, e)) return true;
        if (voiceTo != null && voice == null && SystemClock.uptimeMillis() - voiceToAt > 30_000) voiceTo = null;
        if (holdCode != 0 && code == holdCode) return holdKey(code, e);
        if ((code == KeyEvent.KEYCODE_BUTTON_L1 && (kb != null || voiceTo != null))
                || (code == KeyEvent.KEYCODE_BUTTON_R1 && voiceTo != null)) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) startVoice();
            else if (e.getAction() == KeyEvent.ACTION_UP) stopVoice();
            return true;
        }
        if ((code == KeyEvent.KEYCODE_BUTTON_L1 || code == KeyEvent.KEYCODE_BUTTON_R1)
                && e.getAction() == KeyEvent.ACTION_DOWN && !shelf.menuOpen()) return holdKey(code, e);
        if (chat != null && e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0 && chatKey(code)) return true;
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (e.getRepeatCount() > 0 && shelf.holdingA()) return true;   // holding A to lift a home tile
            if (isDirection(code)) {
                if (e.getRepeatCount() > 0) return true;   // our own repeat runs instead, at a steady pace
                startRepeat(code);
            }
            return nav(code);
        }
        if (e.getAction() == KeyEvent.ACTION_UP && isDirection(code) && code == repeatCode) stopRepeat();
        if (e.getAction() == KeyEvent.ACTION_UP && kb != null) return true;
        if (e.getAction() == KeyEvent.ACTION_UP && shelf.onKeyUp(code)) return true;
        return e.getAction() == KeyEvent.ACTION_UP && code != KeyEvent.KEYCODE_POWER;
    }

    // ---- hold L to search by voice, hold R to chat with the AI; a short press keeps its old job ----

    /** The L or R key being held (0 = none), and whether holding it has started listening. */
    private int holdCode;
    private boolean holdListening;
    /** The hold reached its long-press job (even one that only typed or warned), so letting go must not also page. */
    private boolean holdDone;
    private final Runnable holdFired = () -> {
        if (holdCode == 0 || shelf == null) return;
        holdDone = true;
        if (holdCode == KeyEvent.KEYCODE_BUTTON_L1) {
            // the search keyboard opens and the words go into it
            closeChat();
            if (kb == null) onSearch();
            if (AiImage.from(prefs) == null) { Toast.makeText(this, t(S.VOICE_NEEDS_KEY), Toast.LENGTH_LONG).show(); return; }
            holdListening = true;
            startVoice();
            if (voice == null) holdListening = false;
            return;
        }
        if (!openChat()) return;
        stopSpeaking();
        if (AiImage.from(prefs) == null) { askText(t(S.CHAT_TITLE), "", this::chatSend); return; }   // no speech-to-text: type
        holdListening = true;
        voiceTo = this::chatSend;
        voiceToAt = SystemClock.uptimeMillis();
        startVoice();
        if (voice == null) { holdListening = false; voiceTo = null; }
        else if (this.chat != null) this.chat.setStatus(t(S.R_LISTENING));
    };

    private boolean holdKey(int code, KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (e.getRepeatCount() == 0 && holdCode == 0) {
                holdCode = code;
                holdDone = false;
                main.postDelayed(holdFired, 450);
            }
            return true;
        }
        if (e.getAction() == KeyEvent.ACTION_UP && holdCode == code) {
            holdCode = 0;
            main.removeCallbacks(holdFired);
            if (holdListening) {
                holdListening = false;
                if (chat != null && voice != null) chat.setStatus(t(S.TRANSCRIBING));
                stopVoice();
            } else if (!holdDone && voice == null) nav(code);   // a short press: previous / next platform, as before
            holdDone = false;
        }
        return true;
    }

    // ---- the AI chat on the upper screen ----

    private ChatPanel chat;
    private final List<ChatPanel.Msg> chatMsgs = new ArrayList<>();
    private long chatAt;
    /** The saved file of the conversation on screen (null until its first message is saved). */
    private String chatId;
    /** Bumped whenever the conversation on screen is replaced or deleted, so a reply still on its way is dropped. */
    private int chatSeq;

    /** Empties the chat on screen (a new conversation, or the one shown was deleted). */
    private void resetChat() {
        stopSpeaking();
        chatSeq++;
        chatMsgs.clear();
        chatId = null;
        if (chat != null) { chat.setStatus(null); chat.invalidate(); }
    }

    private boolean chatSaving() { return prefs.getBoolean("chat.save", true); }

    private void saveChat() {
        if (!chatSaving() || chatMsgs.isEmpty()) return;
        if (chatId == null) chatId = String.valueOf(System.currentTimeMillis());
        List<ChatPanel.Msg> copy = new ArrayList<>(chatMsgs);
        String id = chatId;
        File dir = getFilesDir();
        ChatHistory.WRITER.execute(() -> ChatHistory.save(dir, id, copy));
    }

    /** X in the chat: put this conversation away (it stays in the history) and start a fresh one. */
    private void newChat() {
        boolean kept = chatSaving() && !chatMsgs.isEmpty();
        resetChat();
        Toast.makeText(this, t(kept ? S.CHAT_NEW_STARTED : S.CHAT_NEW_ONLY), Toast.LENGTH_SHORT).show();
    }

    /** The saved conversations on the lower screen; picking one opens it in the chat. */
    private void showChatHistory(ShelfView.Menu parent) {
        if (shelf == null) return;
        List<ChatHistory.Entry> all = ChatHistory.list(getFilesDir());
        ShelfView.Menu m = new ShelfView.Menu(t(S.CHAT_HISTORY), t(S.CHAT_HISTORY_HINT));
        m.parent = parent;
        if (all.isEmpty()) m.add(t(S.CHAT_NO_HISTORY), false, null);
        java.text.DateFormat df = android.text.format.DateFormat.getMediumDateFormat(this), tf = android.text.format.DateFormat.getTimeFormat(this);
        for (ChatHistory.Entry e : all) {
            java.util.Date d = new java.util.Date(e.updated);
            String when = df.format(d) + " " + tf.format(d);
            m.add(e.title + "  ·  " + when, e.id.equals(chatId), () -> {
                ShelfView.Menu one = new ShelfView.Menu(e.title, when);
                one.parent = m;
                one.add(t(S.OPEN), false, () -> {
                    shelf.closeMenu();
                    if (!openChat()) return;
                    resetChat();
                    chatMsgs.addAll(ChatHistory.load(getFilesDir(), e.id));
                    chatId = e.id;
                    chatAt = SystemClock.uptimeMillis();
                    if (chat != null) { chat.setStatus(null); chat.invalidate(); }
                });
                one.add("✕  " + t(S.CHAT_DELETE), false, () -> {
                    ChatHistory.delete(getFilesDir(), e.id);
                    if (e.id.equals(chatId)) resetChat();   // or the next message would save it again
                    showChatHistory(parent);
                });
                shelf.showMenu(one);
            });
        }
        // whether new conversations are kept (was a switch on the AI page)
        boolean saving = chatSaving();
        int saveRow = m.labels.size();
        m.add(t(S.CHAT_SAVE) + "  ·  " + t(saving ? S.ON : S.OFF), false, () -> {
            prefs.edit().putBoolean("chat.save", !saving).apply();
            showChatHistory(parent);
            if (shelfState.menu != null) shelfState.menu.sel = saveRow;
        });
        if (!all.isEmpty()) m.add("✕  " + t(S.CHAT_CLEAR_ALL), false, () -> {
            ShelfView.Menu sure = new ShelfView.Menu(t(S.CHAT_CLEAR_ALL), I18n.f(S.CHAT_CLEAR_SURE, all.size()));
            sure.parent = m;
            sure.add("✕  " + t(S.CHAT_CLEAR_ALL), false, () -> {
                ChatHistory.clearAll(getFilesDir());
                if (chatId != null) resetChat();
                Toast.makeText(this, t(S.DELETED), Toast.LENGTH_SHORT).show();
                showChatHistory(parent);
            });
            sure.add(t(S.BACK), false, () -> showChatHistory(parent));
            shelf.showMenu(sure);
        });
        shelf.showMenu(m);
    }

    /** Opens the chat (carrying on a conversation from the last half hour); false with a setup help when there is no AI key. */
    private boolean openChat() {
        if (Ai.from(prefs) == null) {
            showTextDialog(t(S.AI_SETUP_TITLE), t(S.AI_SETUP_HELP), t(S.OPEN_WIFI), this::showWifiMenu);
            return false;
        }
        if (shelf != null) shelf.closeMenu();
        closeKeyboard();
        if (SystemClock.uptimeMillis() - chatAt > 30 * 60_000L) { chatMsgs.clear(); chatId = null; chatSeq++; }
        if (chat == null) {
            chat = new ChatPanel(this, chatMsgs, AiImage.from(prefs) != null);
            top.setOverlay(chat);
            // the chat covers the upper screen: no video sound or banner tune under the spoken replies
            stopBanner();
            top.setQuiet(true);
        }
        return true;
    }

    private void closeChat() {
        stopSpeaking();
        if (chat == null) return;
        chat = null;
        // a failed voice message leaves R aimed at the chat (to try again); once it is closed, R opens it anew
        if (voice == null) voiceTo = null;
        if (top != null) {
            top.setOverlay(null);
            top.setQuiet(false);
            top.reset();   // so the selected game is drawn again and its video can start
        }
        if (shelf != null) onFocus(shelf.selected());
    }

    /** Keys of the chat; everything else drives the lower screen, where its games are. */
    private boolean chatKey(int code) {
        if (shelf != null && shelf.menuOpen()) return false;   // the history list on the lower screen has the keys
        switch (code) {
            case KeyEvent.KEYCODE_BUTTON_B: closeChat(); return true;
            case KeyEvent.KEYCODE_BUTTON_Y: askText(t(S.CHAT_TITLE), "", this::chatSend); return true;
            case KeyEvent.KEYCODE_BUTTON_X: newChat(); return true;
            case KeyEvent.KEYCODE_BUTTON_SELECT: showChatHistory(null); return true;
            case KeyEvent.KEYCODE_BUTTON_L2: chat.scrollBy(-1); return true;
            case KeyEvent.KEYCODE_BUTTON_R2: chat.scrollBy(1); return true;
            default: return false;
        }
    }

    /** One message to the AI: it answers in the chat, and the games it picks or searches for fill the lower screen. */
    private void chatSend(String text) {
        Ai ai = Ai.from(prefs);
        if (ai == null || lib == null) return;
        if (chat == null && !openChat()) return;
        stopSpeaking();
        chatAt = SystemClock.uptimeMillis();
        chatMsgs.add(new ChatPanel.Msg(true, text, null));
        saveChat();
        if (chat != null) chat.setStatus(t(S.THINKING));
        List<Library.Game> all = new ArrayList<>();
        for (Library.Game g : lib.byKey.values()) if (g.pkg == null && g.path != null) all.add(g);
        StringBuilder cat = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            Library.Game g = all.get(i);
            cat.append(i).append('|').append(g.title).append('|').append(platformName(g)).append('|').append(g.genre == null ? "" : g.genre)
                    .append('|').append(prefs.getLong("time:" + g.key(), 0) / 60_000).append('|').append(prefs.getString("status:" + g.key(), "")).append('\n');
        }
        // the conversation so far, newest last
        StringBuilder convo = new StringBuilder();
        for (int i = Math.max(0, chatMsgs.size() - 20); i < chatMsgs.size(); i++) {
            ChatPanel.Msg m = chatMsgs.get(i);
            convo.append(m.me ? "User: " : "AI: ").append(m.text);
            if (!m.games.isEmpty()) convo.append(" [shown games: ").append(String.join("; ", m.games)).append(']');
            convo.append('\n');
        }
        // "this game" means the one selected on screen
        Object sel = shelf == null ? null : shelf.selected();
        String here = "";
        if (sel instanceof Library.Game && ((Library.Game) sel).pkg == null) {
            Library.Game g = (Library.Game) sel;
            here = "\nThe game selected on screen now (\"this game\"): " + g.title + " · " + platformName(g)
                    + (g.original == null || g.original.isEmpty() ? "" : " (" + g.original + ")");
        }
        String lang = I18n.name(), context = here;
        int seq = chatSeq;
        new Thread(() -> {
            String a = ai.chat("You are a friendly, knowledgeable game companion on the user's retro handheld, chatting with them. "
                    + "Their own game library is listed below. Answer the latest message of the conversation in " + lang
                    + ", in plain text without markdown. Talk about anything they bring up: what to play, walkthroughs and tips, "
                    + "stories, characters, game history, or just chat; keep answers to about eight sentences unless they ask for "
                    + "more. When they want something to play, pick up to 6 fitting games from the library, each with a short "
                    + "reason, preferring games they have not finished or dropped. When they ask to find or show games in their "
                    + "library by name or series, put a short search word (a title fragment as it is written in the library) in "
                    + "\"search\". Otherwise leave picks empty and search empty. Answer only with JSON: "
                    + "{\"reply\": string, \"picks\": [{\"i\": index, \"why\": string}], \"search\": string}.",
                    "Library (index|title|platform|genre|minutes played|status):\n" + cat + context + "\nConversation:\n" + convo, 1800);
            String reply = null, find = "";
            List<Library.Game> picks = new ArrayList<>();
            java.util.Map<Library.Game, String> whys = new java.util.HashMap<>();
            if (a != null) {
                int x = a.indexOf('{'), y = a.lastIndexOf('}');
                try {
                    org.json.JSONObject o = new org.json.JSONObject(a.substring(x, y + 1));
                    reply = o.optString("reply", "");
                    find = o.optString("search", "").trim();
                    org.json.JSONArray arr = o.optJSONArray("picks");
                    for (int j = 0; arr != null && j < arr.length(); j++) {
                        org.json.JSONObject pk = arr.getJSONObject(j);
                        int i = pk.optInt("i", -1);
                        if (i < 0 || i >= all.size() || picks.contains(all.get(i))) continue;
                        picks.add(all.get(i));
                        whys.put(all.get(i), pk.optString("why", ""));
                    }
                } catch (Exception ignored) {
                    if (x < 0) reply = a.trim();   // a model that answered in plain text
                }
            }
            String said = reply, err = ai.error, look = find;
            main.post(() -> {
                if (seq != chatSeq) return;   // the conversation was replaced or deleted meanwhile
                if (chat != null) chat.setStatus(null);
                if (said == null) {
                    chatMsgs.add(new ChatPanel.Msg(false, I18n.f(S.AI_FAILED, err != null ? err : "unexpected answer"), null));
                    if (chat != null) chat.invalidate();
                    return;
                }
                List<String> names = new ArrayList<>();
                String answer = said;
                if (!picks.isEmpty()) {
                    for (Library.Game g : picks) names.add(g.title + " · " + platformName(g));
                    TopView.extra.clear();
                    TopView.extra.putAll(whys);
                    searchText = "";
                    searchGenre = null;
                    if (shelf != null) shelf.showResults(t(S.CHAT_TITLE), picks);
                } else if (!look.isEmpty() && shelf != null) {
                    TopView.extra.clear();
                    searchScope = null;
                    searchGenre = null;
                    searchText = look;
                    prepareSearchIndex();
                    search(look);
                    answer = said + "\n\n" + I18n.f(S.CHAT_FOUND, shelfState.results.games.size());
                }
                chatAt = SystemClock.uptimeMillis();
                if (chat != null && Speaker.ready(prefs))
                    speaker().say(said, I18n.code(), e -> Toast.makeText(this, I18n.f(S.TTS_FAILED, String.valueOf(e)), Toast.LENGTH_LONG).show());
                ChatPanel.Msg m = new ChatPanel.Msg(false, answer, names);
                if (chat != null) chat.add(m);
                else chatMsgs.add(m);
                saveChat();
            });
        }, "ai-chat").start();
    }

    /** A key goes to the gamepad keyboard while it is open, else to the lower screen. */
    private boolean nav(int code) {
        if (kb != null) return kb.onKey(code);
        return shelf != null && shelf.onKey(code);
    }

    /** Button layout from Settings → Buttons: A/B and X/Y can be swapped (e.g. for a Japanese-style confirm). */
    private int remap(int code) {
        if (prefs.getBoolean("swapAB", false)) {
            if (code == KeyEvent.KEYCODE_BUTTON_A) return KeyEvent.KEYCODE_BUTTON_B;
            if (code == KeyEvent.KEYCODE_BUTTON_B) return KeyEvent.KEYCODE_BUTTON_A;
        }
        if (prefs.getBoolean("swapXY", false)) {
            if (code == KeyEvent.KEYCODE_BUTTON_X) return KeyEvent.KEYCODE_BUTTON_Y;
            if (code == KeyEvent.KEYCODE_BUTTON_Y) return KeyEvent.KEYCODE_BUTTON_X;
        }
        return code;
    }

    @Override public String playedLine(Library.Game g) {
        String[] t = playedTags(g);
        if (t[0] == null && t[1] == null) return null;
        return t[0] == null ? t[1] : t[1] == null ? t[0] : t[0] + "  ·  " + t[1];
    }

    // ---- screensaver: after some idle minutes the upper screen cycles covers and the lower one dims ----

    private long lastInput = SystemClock.uptimeMillis();
    private boolean saving;
    private final Runnable idleCheck = new Runnable() {
        @Override public void run() {
            int min = prefs.getInt("screensaver", 5);
            long idle = SystemClock.uptimeMillis() - lastInput;
            if (min > 0 && !saving && pres != null && idle > min * 60_000L) startSaver();
            // the screensaver runs for a while, then the system may turn the screen off as usual
            keepAwake(min > 0 && idle < (min + SAVER_RUN_MIN) * 60_000L);
            main.postDelayed(this, 15_000);
        }
    };

    private static final int SAVER_RUN_MIN = 10;
    private boolean awake;

    /** The system's own screen timeout is usually shorter than the screensaver delay, so hold the screen on meanwhile. */
    private void keepAwake(boolean on) {
        if (on == awake) return;
        awake = on;
        if (on) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void startSaver() {
        List<Library.Game> pool = new ArrayList<>();
        if (lib != null) for (Library.Platform p : lib.platforms) for (Library.Game g : p.games) if (g.pkg == null) pool.add(g);
        if (pool.isEmpty()) return;
        saving = true;
        stopBanner();
        top.startSaver(pool);
        if (shelf != null) shelf.setDimmed(true);
    }

    private void stopSaver() {
        saving = false;
        top.stopSaver();
        if (shelf != null) {
            shelf.setDimmed(false);
            onFocus(shelf.selected());
        }
    }

    /** Records input for the screensaver; true when the event only ended the screensaver. */
    private boolean noteActivity(android.view.InputEvent e) {
        lastInput = SystemClock.uptimeMillis();
        if (!awake && prefs.getInt("screensaver", 5) > 0) keepAwake(true);
        if (!saving) return false;
        if (e instanceof KeyEvent && ((KeyEvent) e).getAction() == KeyEvent.ACTION_DOWN) stopSaver();
        return true;
    }

    private boolean handleMotion(MotionEvent e) {
        if (shelf == null || (e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK
                || e.getAction() != MotionEvent.ACTION_MOVE) return false;
        if (saving) {
            if (axis(e.getAxisValue(MotionEvent.AXIS_X)) != 0 || axis(e.getAxisValue(MotionEvent.AXIS_Y)) != 0) stopSaver();
            return true;
        }
        int x = axis(e.getAxisValue(MotionEvent.AXIS_X)), y = axis(e.getAxisValue(MotionEvent.AXIS_Y));
        if (x == 0) x = axis(e.getAxisValue(MotionEvent.AXIS_HAT_X));
        if (y == 0) y = axis(e.getAxisValue(MotionEvent.AXIS_HAT_Y));
        if (x != 0 || y != 0) lastInput = SystemClock.uptimeMillis();   // resting stick noise is not activity
        // the right stick scrolls the description on the upper screen, a line at a time while held
        int ry = axis(e.getAxisValue(MotionEvent.AXIS_RZ));
        if (ry == 0) ry = axis(e.getAxisValue(MotionEvent.AXIS_RY));
        if (ry != rStickY) {
            rStickY = ry;
            main.removeCallbacks(rStickRepeat);
            if (ry != 0) { lastInput = SystemClock.uptimeMillis(); rStickRepeat.run(); }
        }
        if (x != stickX && x != 0) {
            int k = x < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
            nav(k);
            startRepeat(k);
        }
        if (y != stickY && y != 0) {
            int k = y < 0 ? KeyEvent.KEYCODE_DPAD_UP : KeyEvent.KEYCODE_DPAD_DOWN;
            nav(k);
            startRepeat(k);
        }
        if (x == 0 && y == 0 && (stickX != 0 || stickY != 0)) stopRepeat();
        else if ((stickX != 0 || stickY != 0) && repeatCode != 0) {
            boolean vert = repeatCode == KeyEvent.KEYCODE_DPAD_UP || repeatCode == KeyEvent.KEYCODE_DPAD_DOWN;
            if (vert ? y == 0 : x == 0) {
                stopRepeat();
                if (vert && x != 0) startRepeat(x < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT);
                else if (!vert && y != 0) startRepeat(y < 0 ? KeyEvent.KEYCODE_DPAD_UP : KeyEvent.KEYCODE_DPAD_DOWN);
            }
        }
        stickX = x;
        stickY = y;
        return true;
    }

    // ---- holding a direction (d-pad key, hat or stick) keeps moving: a pause, then steady steps that speed up ----

    private static final long REPEAT_DELAY = 380, REPEAT_STEP = 95, REPEAT_FAST = 45;
    private int repeatCode;
    private long repeatStart;

    private static boolean isDirection(int code) {
        return code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private final Runnable repeater = new Runnable() {
        @Override public void run() {
            if (repeatCode == 0 || shelf == null) return;
            lastInput = SystemClock.uptimeMillis();
            nav(repeatCode);
            boolean fast = SystemClock.uptimeMillis() - repeatStart > 1500;   // after a while, faster
            main.postDelayed(this, fast ? REPEAT_FAST : REPEAT_STEP);
        }
    };

    private void startRepeat(int code) {
        main.removeCallbacks(repeater);
        repeatCode = code;
        repeatStart = SystemClock.uptimeMillis();
        main.postDelayed(repeater, REPEAT_DELAY);
    }

    private void stopRepeat() {
        main.removeCallbacks(repeater);
        repeatCode = 0;
    }

    private static int axis(float v) { return v > 0.6f ? 1 : v < -0.6f ? -1 : 0; }

    /** RetroArch's plain config file, the one our own RetroArch commands pass. */
    private static final String RA_PLAIN_CFG = "/storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg";

    /**
     * Retroid handhelds keep a full RetroArch setup per screen size (RetroArch/retroarch1920x1080.cfg for the upper
     * screen, retroarch1280x960.cfg for the lower one), with the maker's borders and shaders for each core. A game
     * started with our plain config gets none of that, so the file for the screen it opens on is used instead.
     * Only our own command's plain config is swapped; a config chosen by a game pack is left as it is.
     */
    private void deviceRaConfig(Intent it, int displayId) {
        if (!raDeviceLook || it.getComponent() == null || !it.getComponent().getPackageName().startsWith("com.retroarch")) return;
        String cfg = it.getStringExtra("CONFIGFILE");
        if (cfg != null && !cfg.equals(RA_PLAIN_CFG)) return;
        Display d = ((DisplayManager) getSystemService(DISPLAY_SERVICE)).getDisplay(displayId);
        if (d == null) return;
        android.graphics.Point size = new android.graphics.Point();
        d.getRealSize(size);
        File own = new File("/storage/emulated/0/RetroArch/retroarch" + Math.max(size.x, size.y) + "x" + Math.min(size.x, size.y) + ".cfg");
        if (own.isFile() && own.length() > 1000) it.putExtra("CONFIGFILE", own.getPath());
    }

    /**
     * Settings › Play › Console borders: a RetroArch game on a wide screen gets its console's border, the game placed
     * in the border's window. Only works over a config file we can read (the handheld's own per-screen one); the first
     * time a console is played its border is fetched for the next game.
     */
    /**
     * Our console shells made ready for each wide screen in the background after a scan, so starting a game does not
     * wait a second or two the first time a console is played (the picture work is too much for the main thread).
     */
    private void prepareShells(Library l) {
        if (!prefs.getBoolean("raBorders", false) || prefs.getInt("borderStyle", 0) == 1) return;
        java.util.List<int[]> sizes = new ArrayList<>();
        for (Display d : ((DisplayManager) getSystemService(DISPLAY_SERVICE)).getDisplays()) {
            android.graphics.Point size = new android.graphics.Point();
            d.getRealSize(size);
            int w = Math.max(size.x, size.y), h = Math.min(size.x, size.y);
            if (h > 0 && w * 10 >= h * 16) sizes.add(new int[]{w, h});
        }
        if (sizes.isEmpty()) return;
        java.util.Set<String> systems = new HashSet<>();
        for (Library.Platform p : l.platforms) if (p.system != null && Border.ownArt(p.system) != null) systems.add(p.system);
        android.content.Context app = getApplicationContext();
        new Thread(() -> {
            for (String sys : systems) for (int[] s : sizes) Border.own(app, sys, s[0], s[1]);
        }, "shells").start();
    }

    private void borderRaConfig(Intent it, int displayId, Library.Game g) {
        if (!prefs.getBoolean("raBorders", false) || it.getComponent() == null || !it.getComponent().getPackageName().startsWith("com.retroarch")) return;
        String cfg = it.getStringExtra("CONFIGFILE");
        if (cfg == null || cfg.equals(RA_PLAIN_CFG)) return;
        File base = new File(cfg);
        if (!base.isFile()) return;
        String name = Border.borderName(g.platform.system, I18n.index() <= 1 || I18n.code().equals("ja"));
        Display d = ((DisplayManager) getSystemService(DISPLAY_SERVICE)).getDisplay(displayId);
        if (d == null) return;
        android.graphics.Point size = new android.graphics.Point();
        d.getRealSize(size);
        int w = Math.max(size.x, size.y), h = Math.min(size.x, size.y);
        if (w * 10 < h * 16) return;   // a 4:3 screen: the game fills it already
        float shape = Border.pictureShape(g.platform.system);
        // our own shell when there is one for this console, before the downloaded libretro border
        String mine = prefs.getInt("borderStyle", 0) == 1 ? null : Border.own(this, g.platform.system, w, h);
        if (mine != null) {
            Border.Ready o = Border.ready(mine, w, h);
            if (o != null && o.h >= h * 0.97f) {
                File own = Border.config(base, mine, o, prefs.getBoolean("borderGuard", true));
                if (own != null) { it.putExtra("CONFIGFILE", own.getPath()); return; }
            }
        }
        Border.Ready r = name == null || prefs.getInt("borderStyle", 0) == 1 ? null : Border.ready(name, w, h);
        if (r == null && name != null && prefs.getInt("borderStyle", 0) == 0) {
            // not here yet: fetched for next time, ambient light this time
            Toast.makeText(this, t(S.BORDER_FETCHING), Toast.LENGTH_SHORT).show();
            new Thread(() -> Border.fetch(name, w, h), "border").start();
        }
        // a border must never make the game smaller than it is without one (full height): a border whose window is
        // shorter (the handhelds', drawn as the whole console), a console with no border, or the ambient style all
        // give the full-size game with ambient light beside it
        File own = r == null || r.h < h * 0.97f ? Border.ambientConfig(base, w, h, shape)
                : Border.config(base, name, r, prefs.getBoolean("borderGuard", true));
        if (own != null) it.putExtra("CONFIGFILE", own.getPath());
    }

    /** Fetches the borders of every console in the library that has one, for each wide screen, in the background. */
    private void fetchBorders() {
        if (lib == null) return;
        boolean fam = I18n.index() <= 1 || I18n.code().equals("ja");
        java.util.Set<String> names = new java.util.LinkedHashSet<>();
        for (Library.Platform p : lib.platforms) {
            if (Border.ownArt(p.system) != null) continue;   // wears one of our own shells: nothing to download
            String n = Border.borderName(p.system, fam);
            if (n != null) names.add(n);
        }
        java.util.List<int[]> sizes = new ArrayList<>();
        for (Display d : ((DisplayManager) getSystemService(DISPLAY_SERVICE)).getDisplays()) {
            android.graphics.Point s = new android.graphics.Point();
            d.getRealSize(s);
            int w = Math.max(s.x, s.y), h = Math.min(s.x, s.y);
            if (w * 10 >= h * 16) sizes.add(new int[]{w, h});
        }
        if (names.isEmpty() || sizes.isEmpty()) return;
        Toast.makeText(this, I18n.f(S.BORDERS_DOWNLOADING, names.size()), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int ok = 0;
            for (String n : names) {
                boolean all = true;
                for (int[] s : sizes) all &= Border.fetch(n, s[0], s[1]);
                if (all) ok++;
            }
            int got = ok, want = names.size();
            main.post(() -> Toast.makeText(this, I18n.f(S.BORDERS_DONE, got, want), Toast.LENGTH_LONG).show());
        }, "borders").start();
    }

    /** The handheld came with RetroArch set up per screen size (a Retroid one does). */
    private static boolean hasDeviceRaSetup() {
        String[] names = new File("/storage/emulated/0/RetroArch").list();
        if (names != null) for (String n : names) if (n.matches("retroarch\\d+x\\d+\\.cfg")) return true;
        return false;
    }

    /** Settings › Play: use the handheld's own RetroArch setup (borders, shaders) for the screen a game opens on. */
    static boolean raDeviceLook = true;

}
