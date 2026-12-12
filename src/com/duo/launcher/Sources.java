package com.duo.launcher;

import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The online picture and cheat collections the launcher reads, each one switchable in Settings → Library →
 * Online sources, and the way files are fetched from them: straight from GitHub, through the jsDelivr mirror
 * (often faster or the only way through in mainland China), or GitHub first and the mirror when it does not answer.
 */
final class Sources {
    static SharedPreferences prefs;

    /** Box art, title screens (used as backgrounds) and logos from libretro-thumbnails. */
    static final String BOXART = "boxart", TITLES = "titles", LOGOS = "logos";
    /** Cheats: 3DS Sharkive and MegaNTR, libretro-database (RetroArch platforms and NDS), SuperFW (GBA), CWCheat (PSP). */
    static final String SHARKIVE = "sharkive", MEGANTR = "megantr", LIBRETRO_CHT = "libretro_cht", SUPERFW = "superfw",
            CWCHEAT = "cwcheat";
    /** Cheats already on the device: the Chinese packs, other RetroArch cores' folders, PPSSPP's own cheat.db. */
    static final String LOCAL = "local";

    static final String[] ALL = {BOXART, TITLES, LOGOS, LOCAL, SHARKIVE, MEGANTR, LIBRETRO_CHT, SUPERFW, CWCHEAT};

    static boolean on(String id) { return prefs == null || prefs.getBoolean("src." + id, true); }

    static void set(String id, boolean v) {
        if (v) prefs.edit().remove("src." + id).apply();
        else prefs.edit().putBoolean("src." + id, false).apply();
    }

    static int countOn() {
        int n = 0;
        for (String id : ALL) if (on(id)) n++;
        return n;
    }

    /** "auto" (GitHub, then the mirror), "github" or "cdn". */
    static String route() { return prefs == null ? "auto" : prefs.getString("srcRoute", "auto"); }

    private static final String RAW = "https://raw.githubusercontent.com/";

    /** raw.githubusercontent.com/owner/repo/branch/path → cdn.jsdelivr.net/gh/owner/repo@branch/path. */
    static String mirror(String raw) {
        if (!raw.startsWith(RAW)) return null;
        String[] p = raw.substring(RAW.length()).split("/", 4);
        return p.length < 4 ? null : "https://cdn.jsdelivr.net/gh/" + p[0] + "/" + p[1] + "@" + p[2] + "/" + p[3];
    }

    /**
     * jsDelivr's other official addresses, tried after its main one: in mainland China cdn.jsdelivr.net is often
     * unreachable while one of these still answers (GitHub's own address is blocked there most of the time).
     */
    private static final String[] MIRROR_HOSTS = {"fastly.jsdelivr.net", "gcore.jsdelivr.net", "testingcf.jsdelivr.net"};

    /** Hosts that just failed to answer, until when they are skipped: a blocked network then fails in seconds, not minutes. */
    private static final java.util.Map<String, Long> deadUntil = new java.util.concurrent.ConcurrentHashMap<>();
    /** The host that answered last: asked first next time. */
    private static volatile String lastGood;

    private static String host(String url) {
        int a = url.indexOf("://") + 3, b = url.indexOf('/', a);
        return b < 0 ? url.substring(a) : url.substring(a, b);
    }

    private static void dead(String url) { deadUntil.put(host(url), System.currentTimeMillis() + 5 * 60_000L); }

    private static void good(String url) { String h = host(url); deadUntil.remove(h); lastGood = h; }

    private static List<String> ways(String raw) {
        List<String> all = new ArrayList<>();
        String cdn = mirror(raw);
        String r = route();
        if (!r.equals("cdn") || cdn == null) all.add(raw);
        if (!r.equals("github") && cdn != null) {
            all.add(cdn);
            for (String h : MIRROR_HOSTS) all.add(cdn.replace("://cdn.jsdelivr.net/", "://" + h + "/"));
        }
        long now = System.currentTimeMillis();
        List<String> out = new ArrayList<>();
        for (String u : all) {
            Long until = deadUntil.get(host(u));
            if (until != null && until > now) continue;
            if (host(u).equals(lastGood)) out.add(0, u); else out.add(u);
        }
        return out;
    }

    /** What one fetch brought: the bytes, or why not (the file is not there, or the network failed). */
    static final class Got {
        byte[] body;
        boolean missing, netFailed;

        String text() {
            try { return body == null ? null : new String(body, "UTF-8"); } catch (IOException e) { return null; }
        }
    }

    /**
     * Fetches one file. A 404 means the collection has no such file, so the mirror is not asked again; anything else
     * (no answer, refused, rate-limited) tries the next way.
     */
    static Got get(String raw, int readTimeoutMs) {
        Got g = new Got();
        g.netFailed = true;   // stays so when every way is skipped as unreachable
        for (String url : ways(raw)) {
            HttpURLConnection con = null;
            boolean answered = false;
            try {
                con = (HttpURLConnection) new URL(url).openConnection();
                con.setConnectTimeout(15000);
                con.setReadTimeout(readTimeoutMs);
                con.setRequestProperty("User-Agent", "DuoLauncher");
                int rc = con.getResponseCode();
                answered = true;
                if (rc == 200) {
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    try (InputStream in = con.getInputStream()) { Backups.copy(in, b); }
                    g.body = b.toByteArray();
                    g.missing = g.netFailed = false;
                    good(url);
                    return g;
                }
                if (Cheats.missing(rc)) { g.missing = true; g.netFailed = false; good(url); return g; }
                android.util.Log.w("Sources", url + ": HTTP " + rc);
                g.netFailed = true;
            } catch (IOException e) {
                android.util.Log.w("Sources", url + ": " + e);
                if (!answered) dead(url);   // a slow download that timed out halfway: the host is there, just slow
                g.netFailed = true;
            } finally {
                if (con != null) con.disconnect();
            }
        }
        return g;
    }

    /** The file as text, or null; a network failure is noted for the "check your connection" message. */
    static String text(String raw) {
        Got g = get(raw, 30000);
        if (g.netFailed) Cheats.netFailed = true;
        return g.text();
    }

    /** Saves the file (through a .part file, so a broken download never replaces a good one). */
    static boolean save(String raw, File out, int readTimeoutMs) { return saved(raw, out, readTimeoutMs) == SAVED; }

    static final int SAVED = 1, MISSING = 0, NET_FAILED = -1;

    /** The same, saying why not: the collection has no such file (MISSING), or no way to it answered (NET_FAILED). */
    static int saved(String raw, File out, int readTimeoutMs) {
        for (String url : ways(raw)) {
            HttpURLConnection con = null;
            boolean answered = false;
            try {
                con = (HttpURLConnection) new URL(url).openConnection();
                con.setConnectTimeout(15000);
                con.setReadTimeout(readTimeoutMs);
                con.setRequestProperty("User-Agent", "DuoLauncher");
                int rc = con.getResponseCode();
                answered = true;
                if (Cheats.missing(rc)) { good(url); return MISSING; }
                if (rc != 200) continue;
                File parent = out.getParentFile();
                if (parent != null) parent.mkdirs();
                File tmp = new File(out.getPath() + ".part");
                try (InputStream in = con.getInputStream(); OutputStream o = new FileOutputStream(tmp)) { Backups.copy(in, o); }
                if (tmp.length() == 0) { tmp.delete(); continue; }
                if (tmp.renameTo(out) || (out.delete() && tmp.renameTo(out))) { good(url); return SAVED; }
            } catch (IOException e) {
                android.util.Log.w("Sources", url + ": " + e);
                if (!answered) dead(url);   // a slow download that timed out halfway: the host is there, just slow
            } finally {
                if (con != null) con.disconnect();
            }
        }
        return NET_FAILED;
    }

    // ---- several collections for one game: the same cheat is only added once ----

    /** A cheat's codes without spacing, case or separators: two collections writing the same code match. */
    static String codeKey(Cheats.Cheat c) {
        StringBuilder b = new StringBuilder();
        for (String l : c.lines) if (!l.startsWith("*")) b.append(l);
        String code = c.props.get("code");
        if (code != null) b.append(code);
        // PSP lines are "_L 0x2001 0x0064": the prefixes are the same for every line
        return b.toString().toUpperCase(Locale.ROOT).replace("_L", "").replace("0X", "").replaceAll("[^0-9A-Z]", "");
    }

    /**
     * Adds the found cheats that are new to the list (switched off): one with the same codes as a cheat already
     * there is left out, whatever it is called; one with a taken name but other codes is kept, its name marked with
     * where it came from. Returns how many were added.
     */
    /**
     * Which collections the cheats of the last download came from, by their codes: the import list groups them by
     * collection, and a cheat two collections share shows in both groups (ticking it once ticks it in both).
     */
    static final java.util.Map<String, List<String>> origin = new java.util.concurrent.ConcurrentHashMap<>();

    static List<String> originOf(Cheats.Cheat c) {
        List<String> o = origin.get(codeKey(c));
        return o != null ? o : new ArrayList<>();
    }

    static int merge(List<Cheats.Cheat> have, List<Cheats.Cheat> found, String from) {
        for (Cheats.Cheat c : found) {
            List<String> o = origin.computeIfAbsent(codeKey(c), k -> new java.util.concurrent.CopyOnWriteArrayList<>());
            if (!o.contains(from)) o.add(from);
        }
        java.util.Set<String> names = new java.util.HashSet<>(), codes = new java.util.HashSet<>();
        for (Cheats.Cheat c : have) { names.add(c.name.toLowerCase(Locale.ROOT)); codes.add(codeKey(c)); }
        int added = 0;
        for (Cheats.Cheat c : found) {
            String k = codeKey(c);
            if (k.isEmpty() || !codes.add(k)) continue;
            if (!names.add(c.name.toLowerCase(Locale.ROOT))) {
                String alt = c.name + " · " + from;
                if (!names.add(alt.toLowerCase(Locale.ROOT))) continue;
                c.name = alt;
            }
            c.enabled = false;
            have.add(c);
            added++;
        }
        return added;
    }
}
