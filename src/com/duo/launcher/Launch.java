package com.duo.launcher;

import android.content.ClipData;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a Pegasus-style "am start ..." launch line into an Intent. */
final class Launch {

    static List<String> tokenize(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inTok = false;
        char q = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (q != 0) {
                if (c == q) q = 0; else cur.append(c);
                continue;
            }
            if (c == '"' || c == '\'') { q = c; inTok = true; continue; }
            if (Character.isWhitespace(c)) {
                if (inTok) { out.add(cur.toString()); cur.setLength(0); inTok = false; }
                continue;
            }
            cur.append(c);
            inTok = true;
        }
        if (inTok) out.add(cur.toString());
        return out;
    }


    static String subst(String t, Library.Game g) { return subst(t, g, g.path); }

    /**
     * A multi-disc game for an emulator that reads .m3u playlists (RetroArch, DuckStation): a playlist of its
     * discs in DuoLauncher/m3u/, so the emulator can change discs; others get the first disc.
     */
    static java.io.File launchFile(String cmd, Library.Game g) {
        if (g.discs.isEmpty() || g.path == null || !(cmd.contains("retroarch") || cmd.contains("duckstation"))) return g.path;
        // only discs of the same kind go together: a hard disk image or an archive listed beside floppies starts alone
        String kind = discKind(g.file);
        List<String> same = new ArrayList<>();
        if (kind != null) for (String d : g.discs) if (kind.equals(discKind(d))) same.add(d);
        if (same.isEmpty()) return g.path;
        java.io.File dir = new java.io.File(android.os.Environment.getExternalStorageDirectory(), "DuoLauncher/m3u");
        dir.mkdirs();
        java.io.File m3u = new java.io.File(dir, (g.mediaBase != null ? g.mediaBase : g.title).replaceAll("[\\\\/:*?\"<>|]", "_") + ".m3u");
        StringBuilder sb = new StringBuilder(g.path.getAbsolutePath()).append('\n');
        for (String d : same) sb.append(new java.io.File(g.dir, d).getAbsolutePath()).append('\n');
        try (java.io.OutputStream o = new java.io.FileOutputStream(m3u)) {
            o.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            return m3u;
        } catch (IOException e) {
            return g.path;
        }
    }

    /**
     * "cd" for any disc image, the extension for floppies and tapes, null for everything else: several .zip, .gba or
     * .nes files of one game are versions of it, and a cartridge core handed a playlist opens nothing.
     */
    private static String discKind(String f) {
        int i = f.lastIndexOf('.');
        String e = i < 0 ? "" : f.substring(i + 1).toLowerCase(Locale.ROOT);
        switch (e) {
            case "cue": case "chd": case "iso": case "bin": case "img": case "ccd": case "pbp": case "mds": case "toc": case "gdi": case "cdi": case "cso": case "ecm": return "cd";
            case "d88": case "88d": case "d98": case "98d": case "fdi": case "fdd": case "xdf": case "hdm": case "2hd": case "dup": case "tfd": case "dim": case "dcp": case "dcu": case "flp": case "nfd":
            case "dsk": case "adf": case "adz": case "dms": case "ipf": case "st": case "stx": case "msa": case "d64": case "d71": case "d81": case "g64": case "t64": case "tap": case "cdt": case "cas": case "atr": case "woz": case "nib": return e;
            default: return null;
        }
    }

    static String subst(String t, Library.Game g, java.io.File path) {
        if (t.indexOf('{') < 0) return t;
        String rel = g.relDir.isEmpty() ? g.file : g.relDir + "/" + g.file;
        String tree = g.treeDir != null ? g.treeDir : g.relDir;
        String uri = "content://com.android.externalstorage.documents/tree/" + Uri.encode(g.volumeId + ":" + tree)
                + "/document/" + Uri.encode(g.volumeId + ":" + rel);
        return t.replace("{file.path}", path.getAbsolutePath())
                .replace("{file.provider}", RomProvider.uriFor(g.path).toString())
                .replace("{vita.titleid}", vitaTitleId(g))
                .replace("{file.fileuri}", Uri.fromFile(path).toString())
                .replace("{file.uri}", uri)
                .replace("{file.documenturi}", uri)
                .replace("{file.name}", g.path.getName())
                .replace("{file.basename}", g.baseName())
                .replace("{file.dir}", g.path.getParent());
    }

    private static final Pattern VITA_ID = Pattern.compile("[A-Z]{4}\\d{5}");

    /**
     * Vita3K starts installed games by title ID (PCSE00000). It is taken from the file name, or from the
     * file itself for ES-DE style .psvita stubs that only hold the ID.
     */
    static String vitaTitleId(Library.Game g) {
        Matcher m = VITA_ID.matcher(g.path.getName().toUpperCase(Locale.ROOT));
        if (m.find()) return m.group();
        if (g.path.length() < 64) {
            try (FileInputStream in = new FileInputStream(g.path)) {
                byte[] b = new byte[64];
                int n = in.read(b);
                if (n > 0) {
                    m = VITA_ID.matcher(new String(b, 0, n, StandardCharsets.US_ASCII).toUpperCase(Locale.ROOT));
                    if (m.find()) return m.group();
                }
            } catch (IOException ignored) {
            }
        }
        return g.baseName();
    }

    static Intent build(String cmd, Library.Game g) {
        cmd = Library.forDevice(cmd);
        List<String> t = tokenize(cmd);
        java.io.File path = g.path == null ? null : launchFile(cmd, g);
        Intent it = new Intent();
        String data = null, type = null;
        int flags = Intent.FLAG_ACTIVITY_NEW_TASK;
        for (int i = 0; i < t.size(); i++) {
            String a = t.get(i);
            switch (a) {
                case "--user": i++; break;
                case "-n": it.setComponent(ComponentName.unflattenFromString(subst(t.get(++i), g, path))); break;
                case "-a": it.setAction(t.get(++i)); break;
                case "-c": it.addCategory(t.get(++i)); break;
                case "-d": data = subst(t.get(++i), g, path); break;
                case "-t": type = t.get(++i); break;
                case "-e":
                case "--es": { String k = t.get(++i); it.putExtra(k, subst(t.get(++i), g, path)); break; }
                case "--esa": { String k = t.get(++i); it.putExtra(k, subst(t.get(++i), g, path).split(",")); break; }
                case "--ez": { String k = t.get(++i); it.putExtra(k, Boolean.parseBoolean(t.get(++i))); break; }
                case "--ei": { String k = t.get(++i); it.putExtra(k, Integer.parseInt(t.get(++i))); break; }
                case "--el": { String k = t.get(++i); it.putExtra(k, Long.parseLong(t.get(++i))); break; }
                case "--activity-clear-task": flags |= Intent.FLAG_ACTIVITY_CLEAR_TASK; break;
                case "--activity-clear-top": flags |= Intent.FLAG_ACTIVITY_CLEAR_TOP; break;
                case "--activity-single-top": flags |= Intent.FLAG_ACTIVITY_SINGLE_TOP; break;
                case "--activity-no-history": flags |= Intent.FLAG_ACTIVITY_NO_HISTORY; break;
                case "--activity-reorder-to-front": flags |= Intent.FLAG_ACTIVITY_REORDER_TO_FRONT; break;
                case "--activity-exclude-from-recents": flags |= Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS; break;
                default: break; // "am", "start" and unknown switches
            }
        }
        if (data != null) {
            if (type != null) it.setDataAndType(Uri.parse(data), type); else it.setData(Uri.parse(data));
        } else if (type != null) {
            it.setType(type);
        }
        if (cmd.contains("{file.provider}")) {
            // the emulator gets read access to this one file only, through the link in data or an extra
            Uri rom = RomProvider.uriFor(g.path);
            it.setClipData(ClipData.newRawUri("", rom));
            flags |= Intent.FLAG_GRANT_READ_URI_PERMISSION;
        }
        it.addFlags(flags);
        return it;
    }

    /**
     * A folder link ("content://…externalstorage…/tree/X/document/X/game.cci") only opens in an emulator that was
     * given folder X, or a folder above it, in its own settings. Azahar builds take nothing else (a one-file link
     * makes them crash), so a build that was given another folder (Azahar RF pointed at a different games folder)
     * cannot open the game: the folder it needs, to tell the player, or null when access is there or unknown.
     */
    /**
     * The emulator may hold a folder above the game's own (the whole Roms folder or card), or the game may sit in a
     * subfolder of the one it was given; the link has to name that granted folder exactly, or it opens nothing. Looks
     * from the game's folder up to the card's root for the folder the emulator holds and points the link at it.
     */
    static void useGrantedTree(android.content.Context c, Intent it, Library.Game g) {
        Uri data = it.getData();
        ComponentName cn = it.getComponent();
        if (data == null || cn == null || g.path == null || g.volumeId == null
                || !"com.android.externalstorage.documents".equals(data.getAuthority())) return;
        try {
            int uid = c.getPackageManager().getApplicationInfo(cn.getPackageName(), 0).uid;
            if (granted(c, data, uid)) return;
            String rel = g.relDir.isEmpty() ? g.file : g.relDir + "/" + g.file;
            String doc = "/document/" + Uri.encode(g.volumeId + ":" + rel);
            String dir = g.relDir;
            while (true) {
                Uri u = Uri.parse("content://com.android.externalstorage.documents/tree/" + Uri.encode(g.volumeId + ":" + dir) + doc);
                if (granted(c, u, uid)) {
                    it.setDataAndType(u, it.getType());
                    return;
                }
                if (dir.isEmpty()) return;
                int cut = dir.lastIndexOf('/');
                dir = cut < 0 ? "" : dir.substring(0, cut);
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean granted(android.content.Context c, Uri u, int uid) {
        return c.checkUriPermission(u, 0, uid, Intent.FLAG_GRANT_READ_URI_PERMISSION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    static String missingAccess(android.content.Context c, Intent it, Library.Game g) {
        Uri data = it.getData();
        ComponentName cn = it.getComponent();
        if (data == null || cn == null || g.path == null || !"com.android.externalstorage.documents".equals(data.getAuthority())) return null;
        try {
            int uid = c.getPackageManager().getApplicationInfo(cn.getPackageName(), 0).uid;
            int r = c.checkUriPermission(data, 0, uid, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (r == android.content.pm.PackageManager.PERMISSION_GRANTED) return null;
        } catch (Exception e) {
            return null;
        }
        return g.path.getParent();
    }
}
