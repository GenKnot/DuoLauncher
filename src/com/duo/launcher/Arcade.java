package com.duo.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Full names of arcade games. Arcade ROMs are named by their short set name ("sf2", "kof98", "mslug"), which says
 * little; the bundled assets/arcade.tsv (built from the FinalBurn Neo and MAME 2003-Plus game lists) gives the title
 * each set stands for. Only names still equal to the file name are changed, so titles from Pegasus, ES-DE or the
 * player stay as they are. Settings → Name clean-up can switch this off.
 */
final class Arcade {
    private Arcade() { }

    /** Off from Settings (set before each scan). */
    static boolean on = true;
    private static Map<String, String> names;

    private static synchronized Map<String, String> table(Context c) {
        if (names != null) return names;
        Map<String, String> m = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("arcade.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.startsWith("#")) continue;
                int t = line.indexOf('\t');
                if (t <= 0) continue;
                int t2 = line.indexOf('\t', t + 1);
                m.put(line.substring(0, t), t2 < 0 ? line.substring(t + 1) : line.substring(t + 1, t2));
            }
        } catch (IOException ignored) {
        }
        return names = m;
    }

    static boolean isArcade(String sys) {
        switch (sys) {
            case "ARCADE": case "NEOGEOAES": case "CPS1": case "CPS2": case "CPS3": case "MODEL2": case "MODEL3": return true;
            default: return false;
        }
    }

    /** "Street Fighter II: The World Warrior (World 910522)" → "Street Fighter II: The World Warrior";
     * of "A / B" only A. */
    static String shortTitle(String full) {
        String s = full;
        int slash = s.indexOf(" / ");   // two names for one set: the first
        if (slash > 0) s = s.substring(0, slash);
        while (s.endsWith(")")) {
            int o = s.lastIndexOf(" (");
            if (o <= 0) break;
            s = s.substring(0, o);
        }
        return s.trim().isEmpty() ? full : s.trim();
    }

    static void apply(Context c, Library lib) {
        if (!on) return;
        Map<String, String> t = null;
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom() || !isArcade(GameDb.sys(p))) continue;
            if (t == null) t = table(c);
            if (t.isEmpty()) return;
            for (Library.Game g : p.games) {
                if (g.pkg != null || g.file == null) continue;
                int dot = g.file.lastIndexOf('.');
                String base = dot > 0 ? g.file.substring(0, dot) : g.file;
                if (!base.equalsIgnoreCase(g.title)) continue;   // a name from elsewhere: kept
                String full = t.get(base.toLowerCase(Locale.ROOT));
                if (full == null) continue;
                // Simplified Chinese: the set's Chinese title where rom-name-cn has one, the English one as original
                String zh = I18n.code().equals("zh-CN") ? ZhNames.arcade(c, base) : null;
                g.title = zh != null ? zh : shortTitle(full);
                if (g.original == null || g.original.isEmpty()) g.original = full;
            }
        }
    }
}
