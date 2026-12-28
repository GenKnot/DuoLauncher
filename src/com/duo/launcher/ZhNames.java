package com.duo.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Chinese game names, from rom-name-cn (https://github.com/yingw/rom-name-cn) by Yin Guo Wei, bundled as
 * assets/zhnames.tsv.gz (built by tools/zhnames.py). Two uses:
 * a Chinese ROM file ("逆转裁判2.gba") gets the English title it was released under, so covers can be found online
 * without asking the AI; an arcade set ("kof98") gets its Chinese title when the interface is Simplified Chinese.
 * Only empty English titles and names still equal to the file name are filled. Settings → Name clean-up switches it off.
 */
final class ZhNames {
    private ZhNames() { }

    /** Off from Settings (set before each scan). */
    static boolean on = true;
    private static Map<String, String> table;

    private static synchronized Map<String, String> table(Context c) {
        if (table != null) return table;
        Map<String, String> m = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new java.util.zip.GZIPInputStream(
                c.getAssets().open("zhnames.tsv.gz")), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.startsWith("#")) continue;
                int t = line.lastIndexOf('\t');
                if (t > 0) m.put(line.substring(0, t), line.substring(t + 1));
            }
        } catch (IOException ignored) {
        }
        return table = m;
    }

    private static final Pattern HAN = Pattern.compile("[\\u4e00-\\u9fff]");
    private static final Pattern BRACKETS = Pattern.compile("\\([^)]*\\)|\\[[^\\]]*\\]|【[^】]*】");
    private static final Pattern NUMBER = Pattern.compile("^\\d{3,4}\\s*[-_. ]\\s*");
    private static final Pattern PATCHED = Pattern.compile("(简体|繁体)?(中文版|汉化版|中文|汉化)\\s*$");
    private static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");

    static boolean hasHan(String s) { return s != null && HAN.matcher(s).find(); }

    /** A Chinese name as a key: "0153 - 逆转裁判 2 (简) 汉化版" → "逆转裁判2". Must match key() in tools/zhnames.py. */
    static String key(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        t = BRACKETS.matcher(t).replaceAll("");
        t = NUMBER.matcher(t.trim()).replaceAll("");
        t = PATCHED.matcher(t.trim()).replaceAll("");
        return NOT_WORD.matcher(t).replaceAll("");
    }

    /** The English title of a Chinese file name on a platform ("GBA"), or null. */
    static String english(Context c, String sys, String name) {
        if (!hasHan(name)) return null;
        String k = key(NameClean.unbundled(name));
        return k.length() < 2 ? null : table(c).get(sys + "\t" + k);
    }

    /** The Chinese title of an arcade set ("kof98"), or null. */
    static String arcade(Context c, String set) {
        return on ? table(c).get("ARC\t" + set.toLowerCase(Locale.ROOT)) : null;
    }

    /** Fills empty English titles of games named in Chinese. */
    static void apply(Context c, Library lib) {
        if (!on) return;
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom()) continue;
            String sys = GameDb.sys(p);
            for (Library.Game g : p.games) {
                if (g.pkg != null || g.file == null || g.original != null && !g.original.isEmpty()) continue;
                String en = english(c, sys, g.title);
                if (en == null) en = english(c, sys, new java.io.File(g.baseName()).getName());
                if (en != null) g.original = en;
            }
        }
    }
}
