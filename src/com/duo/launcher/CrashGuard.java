package com.duo.launcher;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * When the launcher closes by itself. A style that breaks on one handheld (it happened on the AYN Thor) should not
 * lock the player out: if the last run ended in a crash soon after starting, or soon after the home style was
 * changed, the home style goes back to the default. What went wrong is written to a small text file the Wi-Fi page
 * offers for download, so a player without a computer and adb can still send it.
 */
final class CrashGuard {
    private CrashGuard() { }

    private static final String JAVA_TRACE = "crash-last.txt";
    /** A crash this soon after the start, or after the home style was changed, counts against the style. */
    private static final long EARLY_MS = 90_000;

    private static File filesDir, outFolder;

    /** Keeps the Java stack of a crash, which Android's own exit record does not hold. */
    static void install(Context ctx) {
        filesDir = ctx.getFilesDir();
        Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            note(e);
            if (prev != null) prev.uncaughtException(t, e);
        });
    }

    /** Writes a stack trace where the next start looks for it (also for errors caught and worked around). */
    static void note(Throwable e) {
        if (filesDir == null) return;
        try (FileOutputStream o = new FileOutputStream(new File(filesDir, JAVA_TRACE))) {
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            o.write(sw.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
        }
    }

    /** What the start found: a report file written, and whether the home style was put back. */
    static final class Result {
        File report;
        boolean styleReset;
    }

    /**
     * Run once at start, before the home style is applied. Looks at how the last run ended; on a crash writes the
     * report into {@code outDir} and, when the crash came early, resets a non-default home style.
     */
    static Result check(Context ctx, SharedPreferences prefs, File outDir) {
        Result res = new Result();
        outFolder = outDir;
        long now = System.currentTimeMillis(), lastStart = prefs.getLong("cgStart", 0), seen = prefs.getLong("cgSeen", 0);
        prefs.edit().putLong("cgStart", now).commit();
        try {
            // the last few exits, oldest first: a crash followed by a normal close is still reported
            List<ApplicationExitInfo> l = new java.util.ArrayList<>(ctx.getSystemService(ActivityManager.class)
                    .getHistoricalProcessExitReasons(ctx.getPackageName(), 0, 10));
            java.util.Collections.reverse(l);
            boolean early = false;
            String style = prefs.getString("homeStyle", "");
            for (ApplicationExitInfo x : l) {
            int r = x.getReason();
            if (x.getTimestamp() <= seen) continue;
            prefs.edit().putLong("cgSeen", x.getTimestamp()).apply();
            // killed for memory while on screen looks to the player just like a crash
            boolean lowMem = r == ApplicationExitInfo.REASON_LOW_MEMORY
                    && x.getImportance() <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
            if (r != ApplicationExitInfo.REASON_CRASH && r != ApplicationExitInfo.REASON_CRASH_NATIVE && r != ApplicationExitInfo.REASON_ANR && !lowMem) continue;
            long styleAt = prefs.getLong("cgStyleAt", 0);
            // an older crash, from before the last start, says nothing about the style now
            long sinceStart = x.getTimestamp() - lastStart, sinceStyle = x.getTimestamp() - styleAt;
            // a memory kill soon after a start is Android making room (a big game on the other screen), not the
            // style failing: it is reported but never puts the player's style back
            boolean soon = sinceStart >= 0 && sinceStart < EARLY_MS || sinceStyle >= 0 && sinceStyle < EARLY_MS;
            if (soon && !lowMem) early = true;
            StringBuilder sb = new StringBuilder();
            String ver = "?";
            try { ver = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName; } catch (Exception ignored) { }
            sb.append("Duo Launcher ").append(ver).append('\n')
                    .append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE)
                    .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                    .append("When: ").append(new Date(x.getTimestamp())).append('\n')
                    .append("Reason: ").append(r == ApplicationExitInfo.REASON_CRASH ? "crash" : r == ApplicationExitInfo.REASON_ANR ? "not responding" : lowMem ? "closed by Android: low memory" : "native crash")
                    .append(x.getDescription() == null ? "" : " · " + x.getDescription()).append('\n')
                    .append("Home style: ").append(style.isEmpty() ? "default" : style).append(soon ? " (early)" : "").append('\n');
            // how much the launcher itself held when it ended, and how much the device has: tells a launcher that grew
            // too big from a device simply out of room
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            ctx.getSystemService(ActivityManager.class).getMemoryInfo(mi);
            sb.append("Launcher memory: ").append(x.getPss() / 1024).append(" MB (PSS), ").append(x.getRss() / 1024).append(" MB (RSS)")
                    .append(" · device RAM ").append(mi.totalMem >> 20).append(" MB\n\n");
            File jt = new File(ctx.getFilesDir(), JAVA_TRACE);
            if (jt.isFile() && Math.abs(jt.lastModified() - x.getTimestamp()) < 120_000) {
                sb.append(new String(java.nio.file.Files.readAllBytes(jt.toPath()), StandardCharsets.UTF_8)).append('\n');
            }
            if (r == ApplicationExitInfo.REASON_CRASH_NATIVE || r == ApplicationExitInfo.REASON_ANR) {
                try (InputStream in = x.getTraceInputStream()) {
                    if (in != null) {
                        byte[] buf = new byte[200_000];
                        int n = 0, k;
                        while (n < buf.length && (k = in.read(buf, n, buf.length - n)) > 0) n += k;
                        sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
                    }
                } catch (Throwable ignored) {
                }
            }
            String name = "crash-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date(x.getTimestamp())) + ".txt";
            byte[] text = sb.toString().getBytes(StandardCharsets.UTF_8);
            for (File dir : new File[]{outDir, ctx.getFilesDir()}) {
                if (dir == null) continue;
                try {
                    dir.mkdirs();
                    File f = new File(dir, name);
                    try (FileOutputStream o = new FileOutputStream(f)) { o.write(text); }
                    res.report = f;
                    break;  // the app's own folder only when the card could not be written
                } catch (Throwable ignored) {
                }
            }
            }
            if (early && !style.isEmpty()) {
                prefs.edit().remove("homeStyle").commit();
                res.styleReset = true;
            }
        } catch (Throwable ignored) {
        }
        return res;
    }

    /**
     * An error the launcher caught and worked around (a drawing that failed and was replaced by a plainer one): kept
     * in the same folder as crash reports, once per run, so it can be sent too.
     */
    static void caught(Throwable e) {
        note(e);
        if (caughtOnce || outFolder == null) return;
        caughtOnce = true;
        try {
            outFolder.mkdirs();
            StringWriter sw = new StringWriter();
            sw.append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE).append("\n\n");
            e.printStackTrace(new PrintWriter(sw));
            File f = new File(outFolder, "problem-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()) + ".txt");
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(sw.toString().getBytes(StandardCharsets.UTF_8)); }
        } catch (Throwable ignored) {
        }
    }

    private static boolean caughtOnce;

    /** Remembers when the home style was changed, so a crash right after counts against it. */
    static void styleChanged(SharedPreferences prefs) {
        prefs.edit().putLong("cgStyleAt", System.currentTimeMillis()).commit();
    }
}
