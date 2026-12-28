package com.duo.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

/**
 * Finds games without any picture and fetches box art and a title screen from libretro's thumbnail
 * repositories, matched by the game code in the ROM header (bundled tables assets/covers/*.tsv).
 * Pictures go to <volume>/DuoLauncher/<platform>/media/<file name>/cover.png and background.png.
 */
final class Covers {
    private static final String RAW = "https://raw.githubusercontent.com/libretro-thumbnails/";

    /**
     * Whether a game has box art. "Missing covers" means the same everywhere (problem centre, fetching, AI
     * pictures): a game with only a logo or backdrop still lacks its cover.
     */
    static boolean hasPicture(Library.Game g) {
        return g.pkg != null || g.asset("box_front") != null;
    }

    static List<Library.Game> missing(Library lib) {
        List<Library.Game> out = new ArrayList<>();
        java.util.Set<Library.Game> seen = new java.util.HashSet<>();
        for (Library.Platform p : lib.platforms) {
            if (p.isCustom()) continue;
            for (Library.Game g : p.games) if (seen.add(g) && g.path != null && !hasPicture(g)) out.add(g);
        }
        return out;
    }

    /** 4-character game code from the ROM header: NDS at 0x0C, GBA at 0xAC; null for other files. */
    static String code(Library.Game g) {
        String e = g.ext();
        if (e.equals("zip")) return zipCode(g);
        long off = e.equals("nds") ? 0x0C : e.equals("gba") ? 0xAC : -1;
        if (off < 0) return null;
        try (RandomAccessFile r = new RandomAccessFile(g.path, "r")) {
            byte[] b = new byte[4];
            r.seek(off);
            r.readFully(b);
            String s = new String(b, StandardCharsets.US_ASCII);
            return s.matches("[A-Z0-9]{4}") ? s : null;
        } catch (IOException ex) {
            return null;
        }
    }

    /** The same header read from the first .gba / .nds file inside a zip. */
    private static String zipCode(Library.Game g) {
        // names inside may be GBK or Shift-JIS (Chinese and Japanese packs): read as Latin-1, only the extension matters
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(g.path, StandardCharsets.ISO_8859_1)) {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry ze = en.nextElement();
                String n = ze.getName().toLowerCase(Locale.ROOT);
                int off = n.endsWith(".nds") ? 0x0C : n.endsWith(".gba") ? 0xAC : -1;
                if (off < 0) continue;
                try (InputStream in = z.getInputStream(ze)) {
                    byte[] b = new byte[off + 4];
                    int got = 0;
                    while (got < b.length) {
                        int r = in.read(b, got, b.length - got);
                        if (r < 0) return null;
                        got += r;
                    }
                    String s = new String(b, off, 4, StandardCharsets.US_ASCII);
                    return s.matches("[A-Z0-9]{4}") ? s : null;
                }
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
        return null;
    }

    /**
     * The entry for a 4-character game code; when the last letter (the region) is not listed, the same game in
     * another region: Chinese translations often set it to C, which no database lists. USA first, then Europe, Japan.
     */
    static <V> V byCode(Map<String, V> m, String code) {
        if (code == null) return null;
        V v = m.get(code);
        if (v != null || code.length() != 4) return v;
        String head = code.substring(0, 3);
        for (char r : new char[]{'E', 'P', 'J', 'U', 'X', 'D', 'F', 'S', 'I', 'K'}) {
            v = m.get(head + r);
            if (v != null) return v;
        }
        return null;
    }

    private static Map<String, String[]> table(Context c, String sys) {
        Map<String, String[]> m = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("covers/" + sys + ".tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = line.split("\t");
                if (f.length == 3) m.put(f[0], new String[]{f[1], f[2]});
            }
        } catch (IOException ignored) {
        }
        return m;
    }

    /**
     * Downloads one picture of a set. Games that share a picture are links in these sets, and a link arrives as a line
     * of text naming the other file ("Legend of Zelda, The (Europe).png"): followed here, otherwise that line would be
     * saved as the picture and the game would count as having one it cannot show.
     */
    private static int picture(String repoId, String folder, String name, File out) throws IOException {
        for (int hop = 0; hop < 4; hop++) {
            int got = Sources.saved(art(repoId, folder, name), out, 30000);
            if (got != Sources.SAVED || !isStub(out)) return got;
            String to = new String(java.nio.file.Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8).trim();
            out.delete();
            if (!to.endsWith(".png") || to.indexOf('\n') >= 0) return Sources.MISSING;
            String[] way = to.split("/");   // "Name.png" or "../Named_Titles/Name.png"
            if (way.length > 1 && way[way.length - 2].startsWith("Named_")) folder = way[way.length - 2];
            name = way[way.length - 1].substring(0, way[way.length - 1].length() - 4);
        }
        return Sources.MISSING;
    }

    /** No picture there: no file, an empty one, or the text of a link, which versions before 1.8.9 saved as a picture. */
    static boolean isStub(File f) {
        long n = f.length();
        if (n >= 256) return false;
        if (n == 0) return true;
        try (InputStream in = new java.io.FileInputStream(f)) {
            int b = in.read();
            return b >= 0x20 && b < 0x7F && b != 'G' && b != 'R' && b != 'B' || b == 'G' && in.read() != 'I'
                    || b == 'R' && in.read() != 'I' || b == 'B' && in.read() != 'M';   // tiny GIF, WebP and BMP are pictures
        } catch (IOException e) {
            return true;
        }
    }

    /** Most sets keep their pictures on the master branch; a few newer ones use main. */
    private static String branch(String repoId) { return repoId.startsWith("Sega_-_Naomi") ? "main" : "master"; }

    private static String art(String repoId, String folder, String name) throws IOException {
        return RAW + repoId + "/" + branch(repoId) + "/" + folder + "/" + URLEncoder.encode(name + ".png", "UTF-8").replace("+", "%20");
    }

    /**
     * Box art, then (when switched on and the game has none yet) the title screen as its background and the logo.
     * Returns whether the box art came; the other two are extras that many games lack.
     */
    private static boolean fetchArt(String repoId, String name, File dir) throws IOException {
        return artFrom(repoId, name, dir) == Sources.SAVED;
    }

    /** fetchArt, saying why the box art did not come: Sources.MISSING (not in the set) or NET_FAILED. */
    private static int artFrom(String repoId, String name, File dir) throws IOException {
        int got = picture(repoId, "Named_Boxarts", name, new File(dir, "cover.png"));
        if (got != Sources.SAVED) return got;
        if (Sources.on(Sources.TITLES) && isStub(new File(dir, "background.png")))
            picture(repoId, "Named_Titles", name, new File(dir, "background.png"));
        if (Sources.on(Sources.LOGOS) && isStub(new File(dir, "logo.png")))
            picture(repoId, "Named_Logos", name, new File(dir, "logo.png"));
        return Sources.SAVED;
    }

    /** The DuoLauncher folder for this game's pictures (where the player chose; by default next to the game). */
    private static File ownRoot(Library.Game g) { return Storage.root(Storage.volumeOf(g.path)); }

    /** What one run of fetching found, game by game, so the player sees what was filled and what was not. */
    static final class Report {
        final List<Library.Game> got = new ArrayList<>(), notFound = new ArrayList<>(), noSource = new ArrayList<>(), failed = new ArrayList<>();
        /** Platforms that have no online picture set at all (their games are in noSource). */
        final java.util.Set<String> noSourcePlatforms = new java.util.LinkedHashSet<>();
        /** GitHub turned the cover lists away for now (60 lists an hour per network without an account). */
        volatile boolean limited;
        /** Box art is switched off in Settings → Online sources: nothing was fetched. */
        boolean off;
    }

    /** Where a run is: games looked at so far, of how many, and what it is doing now (a game, or a list it reads). */
    interface Progress {
        void at(int done, int total, String what);

        /** True once the player asked to stop: the games not looked at yet are left out of the report. */
        default boolean stopped() { return false; }
    }

    /**
     * Fetches box art for every game without one: NDS and GBA by the game code in the ROM header, everything else
     * by name from libretro's thumbnail sets. Every game ends up in one of the report's lists.
     */
    static Report fetchMissing(Context c, Library lib, Progress progress, Report rep) {
        return fetch(c, missing(lib), progress, rep);
    }

    /** The same for the given games (one game, from its own menu). */
    static Report fetch(Context c, List<Library.Game> todo, Progress progress, Report rep) {
        Map<String, Map<String, String[]>> tables = new HashMap<>();
        tables.put("NDS", table(c, "NDS"));
        tables.put("GBA", table(c, "GBA"));
        Map<String, Map<String, List<String>>> sets = new HashMap<>();
        if (!Sources.on(Sources.BOXART)) { rep.off = true; progress.at(todo.size(), todo.size(), null); return rep; }
        int done = 0;
        for (Library.Game g : todo) {
            if (progress.stopped()) break;
            progress.at(done++, todo.size(), g.title);
            String sys = (g.platform.system.isEmpty() ? g.platform.name : g.platform.system).toUpperCase(Locale.ROOT);
            String base = new File(g.baseName()).getName();
            File dir = new File(ownRoot(g), g.platform.ownFolder() + "/media/" + base);
            // 1. the game code in the header: exact, whatever the file is called
            if (tables.containsKey(sys)) {
                String code = code(g);
                String[] hit = code == null ? null : byCode(tables.get(sys), code);
                if (hit != null) {
                    String repo = sys.equals("NDS") ? "Nintendo_-_Nintendo_DS" : "Nintendo_-_Game_Boy_Advance";
                    int got = Sources.NET_FAILED;
                    try {
                        got = artFrom(repo, hit[0], dir);
                    } catch (IOException ignored) {
                    }
                    if (got == Sources.SAVED) { rep.got.add(g); continue; }
                    // the cartridge was recognised but its picture could not be downloaded: that is the network, and a
                    // search by a (often Chinese) file name would only call it "not found online"
                    if (got == Sources.NET_FAILED) { rep.failed.add(g); continue; }
                }
            }
            // 2. by name
            String[] repos = repoNames(sys);
            if (repos == null) {
                rep.noSource.add(g);
                rep.noSourcePlatforms.add(g.platform.title());
                continue;
            }
            String key = String.join("|", repos);
            Map<String, List<String>> byKey = sets.get(key);
            if (byKey == null) {
                progress.at(done - 1, todo.size(), g.platform.title());
                byKey = new HashMap<>();
                for (String repo : repos)
                    for (String f : listing(c, repo, rep)) {
                        String n = f.substring(0, f.length() - 4);
                        byKey.computeIfAbsent(nameKey(n), k -> new ArrayList<>()).add(repoId(repo) + "\t" + n);
                    }
                sets.put(key, byKey);
            }
            if (byKey.isEmpty()) { rep.failed.add(g); continue; }   // the list could not be read: no network
            String hit = pick(byKey, g.original);
            if (hit == null && base.matches("[\\x20-\\x7E]+")) hit = pick(byKey, base);
            if (hit == null && g.title.matches("[\\x20-\\x7E]+")) hit = pick(byKey, g.title);
            if (hit == null) { rep.notFound.add(g); continue; }
            String[] rn = hit.split("\t", 2);
            try {
                if (fetchArt(rn[0], rn[1], dir)) rep.got.add(g);
                else rep.failed.add(g);
            } catch (IOException e) {
                rep.failed.add(g);
            }
        }
        progress.at(todo.size(), todo.size(), null);
        return rep;
    }

    // ---- box art by name, for platforms without a game-code table (PlayStation, Nintendo 64, GameCube…) ----

    private static final String TREE = "https://api.github.com/repos/libretro-thumbnails/%s/git/trees/%s?recursive=1";

    /** The libretro thumbnail sets for a platform, or null when there is none. */
    private static String[] repoNames(String sys) {
        switch (sys) {
            case "PS1": return new String[]{"Sony - PlayStation"};
            case "PS2": return new String[]{"Sony - PlayStation 2"};
            case "PS3": return new String[]{"Sony - PlayStation 3"};
            case "PSP": return new String[]{"Sony - PlayStation Portable"};
            case "PSV": return new String[]{"Sony - PlayStation Vita"};
            case "N64": return new String[]{"Nintendo - Nintendo 64"};
            case "NGC": case "GC": case "GAMECUBE": return new String[]{"Nintendo - GameCube"};
            case "WII": return new String[]{"Nintendo - Wii"};
            case "WIIU": return new String[]{"Nintendo - Wii U"};
            case "3DS": return new String[]{"Nintendo - Nintendo 3DS"};
            case "NDS": return new String[]{"Nintendo - Nintendo DS"};
            case "GBA": return new String[]{"Nintendo - Game Boy Advance"};
            case "GBC": return new String[]{"Nintendo - Game Boy Color"};
            case "GB": return new String[]{"Nintendo - Game Boy"};
            case "SNES": return new String[]{"Nintendo - Super Nintendo Entertainment System"};
            case "NES": return new String[]{"Nintendo - Nintendo Entertainment System", "Nintendo - Family Computer Disk System"};
            case "VB": return new String[]{"Nintendo - Virtual Boy"};
            case "POKEMINI": return new String[]{"Nintendo - Pokemon Mini"};
            case "MD": return new String[]{"Sega - Mega Drive - Genesis"};
            case "SMS": return new String[]{"Sega - Master System - Mark III"};
            case "GG": return new String[]{"Sega - Game Gear"};
            case "32X": return new String[]{"Sega - 32X"};
            case "SEGACD": return new String[]{"Sega - Mega-CD - Sega CD"};
            case "SATURN": return new String[]{"Sega - Saturn"};
            case "DC": return new String[]{"Sega - Dreamcast"};
            case "NAOMI": return new String[]{"Sega - Naomi", "Sega - Naomi 2", "Atomiswave"};
            case "PCE": return new String[]{"NEC - PC Engine - TurboGrafx 16", "NEC - PC Engine SuperGrafx"};
            case "PCECD": return new String[]{"NEC - PC Engine CD - TurboGrafx-CD"};
            case "PCFX": return new String[]{"NEC - PC-FX"};
            case "NEOGEOCD": return new String[]{"SNK - Neo Geo CD"};
            case "NGPC": return new String[]{"SNK - Neo Geo Pocket Color", "SNK - Neo Geo Pocket"};
            case "WS": return new String[]{"Bandai - WonderSwan"};
            case "WSC": return new String[]{"Bandai - WonderSwan Color"};
            case "LYNX": return new String[]{"Atari - Lynx"};
            case "ATARI": return new String[]{"Atari - 2600"};
            case "ATARI5200": return new String[]{"Atari - 5200"};
            case "ATARI7800": return new String[]{"Atari - 7800"};
            case "3DO": return new String[]{"The 3DO Company - 3DO"};
            case "DOS": return new String[]{"DOS"};
            case "NEOGEOAES": return new String[]{"SNK - Neo Geo", "FBNeo - Arcade Games"};
            case "PC98": return new String[]{"NEC - PC-98"};
            case "X68000": return new String[]{"Sharp - X68000"};
            case "AMIGA": return new String[]{"Commodore - Amiga"};
            case "C64": return new String[]{"Commodore - 64"};
            case "ZX": return new String[]{"Sinclair - ZX Spectrum"};
            case "SCUMMVM": return new String[]{"ScummVM"};
            case "COLECO": return new String[]{"Coleco - ColecoVision"};
            case "INTELLIVISION": return new String[]{"Mattel - Intellivision"};
            case "JAGUAR": return new String[]{"Atari - Jaguar"};
            case "SG1000": return new String[]{"Sega - SG-1000"};
            case "MSX": return new String[]{"Microsoft - MSX", "Microsoft - MSX2"};
            case "ARCADE": case "CPS1": case "CPS2": case "CPS3": return new String[]{"FBNeo - Arcade Games"};
            case "MODEL2": case "MODEL3": return new String[]{"MAME"};
            case "GW": return new String[]{"Handheld Electronic Game"};
            default: return null;
        }
    }

    /** "Final Fantasy X (USA) (Disc 1)" → "finalfantasyx": what names are matched by. */
    static String nameKey(String s) {
        String t = s.toLowerCase(Locale.ROOT).replaceAll("\\([^)]*\\)|\\[[^\\]]*\\]", " ").replace("&amp;", "and").replace("&", "and");
        t = t.replaceAll("^the\\s+|,\\s*the\\b", " ");
        return t.replaceAll("[^a-z0-9]+", "");
    }

    /** The GitHub repository of a thumbnail set: "Sony - PlayStation 2" → Sony_-_PlayStation_2. */
    private static String repoId(String repo) { return repo.replace(' ', '_'); }

    /**
     * Every box-art file name of one libretro thumbnail set, or empty. The list is kept for 30 days in the app's
     * cache, so running this again does not ask GitHub again (it allows 60 lists an hour per network).
     */
    private static List<String> listing(Context c, String repo, Report rep) {
        File cache = new File(c.getCacheDir(), "cover-lists/" + repoId(repo) + ".txt");
        if (!cache.isFile()) {
            // shipped with the app (assets/covers/names, made from the same sets): no request to GitHub's list API
            List<String> out = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new java.util.zip.GZIPInputStream(
                    c.getAssets().open("covers/names/" + repoId(repo) + ".txt.gz")), StandardCharsets.UTF_8))) {
                for (String line; (line = r.readLine()) != null; ) if (!line.isEmpty()) out.add(line);
            } catch (IOException ignored) {
            }
            if (!out.isEmpty()) return out;
        }
        if (cache.isFile() && System.currentTimeMillis() - cache.lastModified() < 30L * 24 * 3600 * 1000) {
            List<String> out = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(new java.io.FileInputStream(cache), StandardCharsets.UTF_8))) {
                for (String line; (line = r.readLine()) != null; ) if (!line.isEmpty()) out.add(line);
            } catch (IOException ignored) {
            }
            if (!out.isEmpty()) return out;
        }
        List<String> out = new ArrayList<>();
        for (int attempt = 0; attempt < 2 && out.isEmpty() && !rep.limited; attempt++) out = fetchListing(repo, rep);
        if (!out.isEmpty()) {
            cache.getParentFile().mkdirs();
            try (java.io.Writer w = new java.io.OutputStreamWriter(new FileOutputStream(cache), StandardCharsets.UTF_8)) {
                for (String f : out) w.write(f + "\n");
            } catch (IOException ignored) {
            }
        }
        return out;
    }

    private static List<String> fetchListing(String repo, Report rep) {
        List<String> out = new ArrayList<>();
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(String.format(Locale.ROOT, TREE, repoId(repo), branch(repoId(repo)))).openConnection();
            con.setConnectTimeout(15000);
            con.setReadTimeout(90000);
            con.setRequestProperty("User-Agent", "DuoLauncher");
            con.setRequestProperty("Accept", "application/vnd.github+json");
            int code = con.getResponseCode();
            if (code == 403 || code == 429) rep.limited = true;
            if (code != 200) {
                android.util.Log.w("Covers", repo + ": HTTP " + code);
                return out;
            }
            // read piece by piece: the list of a big set is around 10 MB
            java.util.regex.Pattern path = java.util.regex.Pattern.compile("\"path\"\\s*:\\s*\"Named_Boxarts/([^\"]+\\.png)\"");
            try (BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8), 65536)) {
                StringBuilder part = new StringBuilder();
                char[] buf = new char[65536];
                for (int n; (n = r.read(buf)) > 0; ) {
                    part.append(buf, 0, n);
                    java.util.regex.Matcher m = path.matcher(part);
                    int end = 0;
                    while (m.find()) { out.add(m.group(1)); end = m.end(); }
                    // keep the unfinished tail (an entry may be cut between two reads)
                    int keep = Math.max(end, part.length() - 4096);
                    part.delete(0, keep);
                }
            }
        } catch (IOException | RuntimeException e) {
            android.util.Log.w("Covers", repo + ": " + e);
            out.clear();
        } finally {
            if (con != null) con.disconnect();
        }
        return out;
    }

    /** The best box-art file for a name: the same title, USA first, then Europe, then any. */
    private static String pick(Map<String, List<String>> byKey, String name) {
        if (name == null) return null;
        List<String> hits = byKey.get(nameKey(name));
        if (hits == null || hits.isEmpty()) return null;
        for (String region : new String[]{"(USA", "(World", "(Europe", "(Japan"})   // entries are "repo<TAB>name"
            for (String h : hits) if (h.contains(region) && !h.contains("(Beta") && !h.contains("(Demo")) return h;
        return hits.get(0);
    }
}
