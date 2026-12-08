package com.duo.launcher;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.LauncherApps;
import android.content.pm.ShortcutInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Process;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shortcuts other apps pin to the home screen (a Winlator game, a DroidDeck title, a web page). Android hands them only
 * to the home screen app in use, so they show up here once Duo Launcher is the default home screen.
 */
final class Shortcuts {
    private Shortcuts() {}

    private static LauncherApps apps(Context c) { return c.getSystemService(LauncherApps.class); }

    /** Whether Android lets this app see and open pinned shortcuts (it is the default home screen). */
    static boolean allowed(Context c) {
        try {
            LauncherApps la = apps(c);
            return la != null && la.hasShortcutHostPermission();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The shortcuts pinned to this home screen, newest first; none when it is not the default home screen. */
    static List<ShortcutInfo> pinned(Context c) {
        if (!allowed(c)) return Collections.emptyList();
        try {
            LauncherApps.ShortcutQuery q = new LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED);
            List<ShortcutInfo> l = apps(c).getShortcuts(q, Process.myUserHandle());
            if (l == null) return Collections.emptyList();
            List<ShortcutInfo> out = new ArrayList<>();
            for (ShortcutInfo s : l) if (s.isEnabled() && !c.getPackageName().equals(s.getPackage())) out.add(s);
            out.sort((a, b) -> Long.compare(b.getLastChangedTimestamp(), a.getLastChangedTimestamp()));
            return out;
        } catch (RuntimeException e) {
            return Collections.emptyList();
        }
    }

    /** Opens a pinned shortcut on the given screen; false when Android refused (not the home screen, or it is gone). */
    static boolean start(Context c, String pkg, String id, int display) {
        if (id.startsWith(OWN)) return startOwn(c, id.substring(OWN.length()), display);
        try {
            apps(c).startShortcut(pkg, id, null, ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle(), Process.myUserHandle());
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Unpins one shortcut: the others of the same app stay. */
    static void remove(Context c, String pkg, String id) {
        if (id.startsWith(OWN)) { removeOwn(c, id.substring(OWN.length())); return; }
        try {
            // every other pinned shortcut of the app stays, disabled ones too (they may come back)
            List<String> keep = new ArrayList<>();
            LauncherApps.ShortcutQuery q = new LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED);
            List<ShortcutInfo> all = apps(c).getShortcuts(q, Process.myUserHandle());
            if (all != null) for (ShortcutInfo s : all) if (!s.getId().equals(id)) keep.add(s.getId());
            apps(c).pinShortcuts(pkg, keep, Process.myUserHandle());
        } catch (RuntimeException ignored) {
        }
    }

    /** The shortcut's own icon, or null (the app icon is used then). */
    static Bitmap icon(Context c, String pkg, String id) {
        if (id.startsWith(OWN)) {
            Bitmap own = BitmapFactory.decodeFile(iconFile(c, id.substring(OWN.length())).getPath());
            return own == null ? null : Icons.square(new android.graphics.drawable.BitmapDrawable(c.getResources(), own), 192);
        }
        try {
            for (ShortcutInfo s : pinned(c)) {
                if (!s.getPackage().equals(pkg) || !s.getId().equals(id)) continue;
                Drawable d = apps(c).getShortcutIconDrawable(s, 0);
                return d == null ? null : Icons.square(d, 192);
            }
        } catch (RuntimeException ignored) {
        }
        return null;
    }

    // ---- shortcuts handed over the older way (an app's "create shortcut" screen returning an intent): kept by us ----

    /** Ids of shortcuts we keep ourselves start with this; the rest are pinned with Android. */
    static final String OWN = "own:";

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("duo", Context.MODE_PRIVATE); }

    private static File iconFile(Context c, String id) { return new File(new File(c.getFilesDir(), "shortcuts"), id + ".png"); }

    /** The shortcuts kept by us: {id, package, name, intent uri}. */
    static List<String[]> own(Context c) {
        List<String[]> out = new ArrayList<>();
        for (String line : prefs(c).getString("ownCuts", "").split("\n")) {
            String[] f = line.split("\t", -1);
            if (f.length == 4) out.add(f);
        }
        return out;
    }

    private static void saveOwn(Context c, List<String[]> l) {
        StringBuilder b = new StringBuilder();
        for (String[] f : l) b.append(b.length() == 0 ? "" : "\n").append(String.join("\t", f));
        prefs(c).edit().putString("ownCuts", b.toString()).apply();
    }

    /** Keeps a shortcut an app handed over as an intent; false when it would open something of ours. */
    static boolean addOwn(Context c, String pkg, String name, Intent target, Bitmap icon) {
        String targetPkg = target.getComponent() != null ? target.getComponent().getPackageName() : target.getPackage();
        if (c.getPackageName().equals(targetPkg)) return false;
        String id = Long.toString(System.currentTimeMillis(), 36);
        List<String[]> l = own(c);
        String clean = name == null ? pkg : name.replace('\t', ' ').replace('\n', ' ');
        l.add(0, new String[]{id, pkg, clean, target.toUri(Intent.URI_INTENT_SCHEME)});
        saveOwn(c, l);
        if (icon != null) {
            File f = iconFile(c, id);
            f.getParentFile().mkdirs();
            try (FileOutputStream o = new FileOutputStream(f)) { icon.compress(Bitmap.CompressFormat.PNG, 100, o); } catch (Exception ignored) { }
        }
        return true;
    }

    private static boolean startOwn(Context c, String id, int display) {
        for (String[] f : own(c)) {
            if (!f[0].equals(id)) continue;
            try {
                Intent it = Intent.parseUri(f[3], Intent.URI_INTENT_SCHEME);
                String targetPkg = it.getComponent() != null ? it.getComponent().getPackageName() : it.getPackage();
                if (c.getPackageName().equals(targetPkg)) return false;
                // started as given, but never passing on access to our own files
                it.setSelector(null);
                it.setFlags(it.getFlags() & ~(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION));
                it.setClipData(null);
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(it, ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle());
                return true;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    private static void removeOwn(Context c, String id) {
        List<String[]> l = own(c);
        l.removeIf(f -> f[0].equals(id));
        saveOwn(c, l);
        iconFile(c, id).delete();
    }

    /** Every shortcut in the folder, as "package/id": what the library shows, to notice when it changed. */
    static java.util.Set<String> keys(Context c) {
        java.util.Set<String> out = new java.util.HashSet<>();
        for (ShortcutInfo s : pinned(c)) out.add(s.getPackage() + "/" + s.getId());
        for (String[] f : own(c)) out.add(f[1] + "/" + OWN + f[0]);
        return out;
    }

    /** Apps with a screen that makes a shortcut (DroidDeck, PPSSPP, melonDS…): {label, package, activity}. */
    static List<String[]> makers(Context c) {
        List<String[]> out = new ArrayList<>();
        android.content.pm.PackageManager pm = c.getPackageManager();
        // other home screens (Nova…) offer their own launcher actions here: of no use inside this launcher
        java.util.Set<String> homes = new java.util.HashSet<>();
        for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0))
            // the system's own Settings also answers as a home screen (its fallback page) but its shortcuts are wanted
            if ((ri.activityInfo.applicationInfo.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0) homes.add(ri.activityInfo.packageName);
        for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_CREATE_SHORTCUT), 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(c.getPackageName()) || homes.contains(pkg)) continue;
            CharSequence app = ri.activityInfo.applicationInfo.loadLabel(pm), what = ri.loadLabel(pm);
            String label = what == null || what.toString().equals(app.toString()) ? app.toString() : app + "  ·  " + what;
            out.add(new String[]{label, pkg, ri.activityInfo.name});
        }
        java.text.Collator col = java.text.Collator.getInstance();
        out.sort((a, b) -> col.compare(a[0], b[0]));
        return out;
    }
}
