package com.duo.launcher;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Updates the launcher from inside itself. GitHub is often unreachable in mainland China, so the release is looked up
 * and downloaded straight from GitHub first and then through public GitHub download mirrors, a broken download
 * carrying on (from where it stopped) on the next one. The file is checked against the SHA-256 in the release notes
 * and handed to Android's installer, which asks the player to confirm; Android only accepts an update signed like the
 * installed launcher, so a mirror cannot slip in anything else.
 */
final class Updater {
    private static final String API = "https://api.github.com/repos/GenKnot/DuoLauncher/releases/latest";
    /** GitHub itself (empty prefix), then mirrors that put the GitHub address after their own. */
    private static final String[] WAYS = {"", "https://gh-proxy.com/", "https://ghfast.top/", "https://gh-proxy.org/", "https://ghproxy.net/"};
    /** The mirrors that also pass the API through. */
    private static final String[] API_WAYS = {"", "https://gh-proxy.com/", "https://gh-proxy.org/"};
    static final String ACTION_DONE = "com.duo.launcher.UPDATE_INSTALLED";

    static final class Release {
        String version, sha256, apkUrl;
    }

    /** The latest release, or null when no way through answered. */
    static Release latest() {
        for (String w : API_WAYS) {
            HttpURLConnection con = null;
            try {
                con = open(w + API, 8000, 15000);
                con.setRequestProperty("Accept", "application/vnd.github+json");
                if (con.getResponseCode() != 200) continue;
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                try (InputStream in = con.getInputStream()) { Backups.copy(in, b); }
                org.json.JSONObject o = new org.json.JSONObject(b.toString("UTF-8"));
                Release r = new Release();
                r.version = o.optString("tag_name", "").replaceFirst("^[vV]", "");
                if (r.version.isEmpty()) continue;
                Matcher m = Pattern.compile("SHA-256:\\s*`?([0-9a-fA-F]{64})").matcher(o.optString("body", ""));
                if (m.find()) r.sha256 = m.group(1).toLowerCase(java.util.Locale.ROOT);
                org.json.JSONArray as = o.optJSONArray("assets");
                if (as != null) for (int i = 0; i < as.length(); i++) {
                    org.json.JSONObject a = as.getJSONObject(i);
                    if (a.optString("name").endsWith(".apk")) { r.apkUrl = a.optString("browser_download_url"); break; }
                }
                if (r.apkUrl == null || r.apkUrl.isEmpty())
                    r.apkUrl = "https://github.com/GenKnot/DuoLauncher/releases/download/v" + r.version + "/DuoLauncher.apk";
                return r;
            } catch (Exception ignored) {
            } finally {
                if (con != null) con.disconnect();
            }
        }
        return null;
    }

    interface Progress { void at(long done, long total, String via); }

    /** A download in progress (one at a time). */
    static volatile boolean busy;
    static volatile boolean cancel;

    /** Where the update for this version is kept while it downloads (and after, until installed). */
    static File file(Context c, String version) {
        File dir = c.getExternalCacheDir() != null ? c.getExternalCacheDir() : c.getCacheDir();
        return new File(dir, "update-" + version + ".apk");
    }

    /**
     * Downloads the release, carrying on through the next mirror whenever one stalls or refuses, until the file is
     * complete; then checks it. Returns the file, or throws with what went wrong.
     */
    static File download(Context c, Release r, Progress p) throws IOException {
        File f = file(c, r.version);
        File dir = f.getParentFile();
        String[] old = dir.list();
        if (old != null) for (String n : old) if (n.startsWith("update-") && !n.equals(f.getName())) new File(dir, n).delete();
        if (f.isFile() && r.sha256 != null && r.sha256.equals(sha256(f))) return f;
        long total = -1;
        int startAt = 0;
        for (int round = 0; round < 3 && !cancel; round++) {
            boolean moved = false;
            for (int k = 0; k < WAYS.length && !cancel; k++) {
                String w = WAYS[(startAt + k) % WAYS.length];
                String via = w.isEmpty() ? "github.com" : host(w);
                long have = f.isFile() ? f.length() : 0;
                if (total > 0 && have >= total) break;
                HttpURLConnection con = null;
                try {
                    con = open(w + r.apkUrl, 8000, 15000);
                    if (have > 0) con.setRequestProperty("Range", "bytes=" + have + "-");
                    int code = con.getResponseCode();
                    boolean append = code == 206;
                    if (code != 200 && code != 206) continue;
                    long len = con.getContentLengthLong();
                    if (append) {
                        String cr = con.getHeaderField("Content-Range");
                        if (cr != null && cr.contains("/")) try { total = Long.parseLong(cr.substring(cr.lastIndexOf('/') + 1).trim()); } catch (NumberFormatException ignored) { }
                    } else {
                        have = 0;   // this mirror sends the whole file again
                        if (len > 0) total = len;
                    }
                    try (InputStream in = con.getInputStream(); OutputStream out = new FileOutputStream(f, append)) {
                        byte[] buf = new byte[64 * 1024];
                        long done = have;
                        long shown = 0;
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            if (cancel) throw new IOException("cancelled");
                            out.write(buf, 0, n);
                            done += n;
                            moved = true;
                            long now = android.os.SystemClock.uptimeMillis();
                            if (now - shown > 400) { shown = now; p.at(done, total, via); }
                        }
                        p.at(done, total, via);
                    }
                    if (total <= 0 || f.length() >= total) { startAt = (startAt + k) % WAYS.length; break; }
                } catch (IOException e) {
                    // stalled or cut off: what arrived stays, the next way carries on from there
                    if (cancel) throw e;
                } finally {
                    if (con != null) con.disconnect();
                }
            }
            if (total > 0 && f.length() >= total) break;
            if (!moved && round > 0) break;
        }
        if (cancel) throw new IOException("cancelled");
        if (!f.isFile() || (total > 0 && f.length() < total)) throw new IOException("unreachable");
        if (r.sha256 != null && !r.sha256.equals(sha256(f))) {
            f.delete();
            throw new IOException("checksum");
        }
        return f;
    }

    /** Hands the file to Android's installer; the player confirms on the screen it shows. */
    static void install(Activity a, File f) throws IOException {
        PackageInstaller pi = a.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        sp.setAppPackageName(a.getPackageName());
        if (android.os.Build.VERSION.SDK_INT >= 31) sp.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("base.apk", 0, f.length())) {
                byte[] buf = new byte[256 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out);
            }
            Intent done = new Intent(ACTION_DONE).setPackage(a.getPackageName());
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getBroadcast(a, 7, done, flags).getIntentSender());
        }
    }

    static String sha256(File f) {
        try (InputStream in = new FileInputStream(f)) {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static HttpURLConnection open(String url, int connect, int read) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(connect);
        con.setReadTimeout(read);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("User-Agent", "DuoLauncher");
        return con;
    }

    private static String host(String url) {
        int a = url.indexOf("://") + 3, b = url.indexOf('/', a);
        return b < 0 ? url.substring(a) : url.substring(a, b);
    }

    private Updater() { }
}
