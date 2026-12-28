package com.duo.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The game library. Folders are scanned directly: platforms are recognised from folder names and
 * file extensions. A folder that contains a Pegasus {@code metadata.pegasus.txt} is read through it
 * instead, so its titles, artwork and launch commands are kept.
 */
final class Library {

    static final class Platform {
        String name = "", sortBy = "", launch = "", system = "";
        boolean scanned;             // built by scanning folders rather than from Pegasus metadata
        final List<Game> games = new ArrayList<>();
        final Set<String> listedFiles = new HashSet<>(); // every file a Pegasus metadata file names, incl. extra discs
        // user-made folders: own name, colour, icon art and backdrop art
        String label, art, bgArt;
        int color;
        /** For a smart folder, its rule ("new", "unplayed", "most"); its games are chosen, not added. */
        String smart;
        /** A genre folder with its own picture, drawn as a folder instead of fanned covers. */
        boolean ownIcon;
        /** Console folders shown inside this one; their games keep their own platform. */
        final List<Platform> mergedFrom = new ArrayList<>();

        String title() { return label != null ? label : platformTitle(name); }
        String type() {
            if (art != null) return art;
            // an arcade folder a pack calls "合金弹头系列" gets that series' picture rather than the plain cabinet
            if (system.equals("ARCADE")) { String k = artByName(name); if (k != null && !k.equals("android")) return k; }
            if (system.equals("NES") && "fds".equals(artByName(name))) return "fds";   // runs as a NES, looks like its own
            return consoleType(system.isEmpty() ? name : system);
        }
        String backdropType() { return bgArt != null ? bgArt : type(); }
        int accent() {
            if (color != 0) return color;
            // shortcuts share the Apps picture, so a colour of their own tells the two folders apart
            if ("SHORTCUTS".equals(system)) return Palette.folder("shortcuts", 0xFFB45FA8);
            if ("xbox".equals(type())) return Palette.folder("xbox", Palette.folder("xboxsx", platformColor("xbox")));   // older themes colour it as the Series X
            return Palette.folder(type(), platformColor(type()));
        }
        boolean isCustom() { return system.equals("CUSTOM"); }
        /** The page a scan makes for a Famicom Disk System folder; it runs in the NES emulators. */
        boolean isDiskPage() { return scanned && name.equals("FDS") && system.equals("NES"); }
        /** The folder its covers and texts are kept in; the disks' stay where they were on the NES page. */
        String ownFolder() { return isDiskPage() ? "NES" : name; }
    }

    static final class Game {
        String title, file, developer = "", description = "", launch;
        String pkg;                  // set for installed Android games and apps instead of a ROM file
        File path, dir;              // dir: folder that relative asset and file paths are based on
        String volumeId = "primary", relDir = "";
        String treeDir;              // folder the emulator was granted, when it is above relDir (installed titles)
        String titleId;              // 3DS program ID as 16 hex digits, for installed titles
        /** Further discs of a multi-disc game (file names in the same folder), in order; empty for one disc. */
        final List<String> discs = new ArrayList<>();
        /** Official English title, when the launcher's own metadata knows it ("original:"). */
        String original;
        /** One of {@link Genres#IDS}, or null when not sorted yet. */
        String genre;
        /** Series (English and Chinese name, or Series.NONE for both), or null when not looked at yet. */
        String series, seriesZh;
        /** When the launcher first saw the game (ms), 0 when unknown. */
        long added;
        /** Name of the game without the disc tag, for its media folder ("Tales DiscA" → "Tales"). */
        String mediaBase;
        File ownMedia;               // DuoLauncher/<platform>/media/<name>/, looked at before anything else
        Platform platform;
        final Map<String, String> assets = new HashMap<>();
        /** Pictures already looked up, NO_FILE for "there is none"; read without the lock, so the screen never waits on it. */
        private final Map<String, File> resolved = new java.util.concurrent.ConcurrentHashMap<>();
        private static final File NO_FILE = new File("");

        /** Stable id for settings and recents; scanned games include their folder since names may repeat. */
        /** For an entry in the Shortcuts folder: the shortcut's id (its file is "package/id"). */
        String shortcutId() {
            return platform != null && "SHORTCUTS".equals(platform.system) && pkg != null && file != null && file.startsWith(pkg + "/") ? file.substring(pkg.length() + 1) : null;
        }

        String key() {
            if (!scanned) return platform.name + "/" + file;
            // disk games were on the NES page before they had their own: hours, favourites and choices stay with them
            return (platform.isDiskPage() ? "NES" : platform.name) + "/" + relDir + "/" + file;
        }

        boolean scanned;             // found by scanning rather than listed in Pegasus metadata

        String ext() { return extension(file); }

        /** Every file the game can start from: its first disc, then the others. */
        List<String> startFiles() {
            List<String> fs = new ArrayList<>();
            if (file != null) fs.add(file);
            fs.addAll(discs);
            return fs;
        }

        /**
         * The game as it starts from another of its files: that one first, then the discs after it and round to the
         * ones before it, so "next disc" in the emulator still goes on in order. This game itself is not changed.
         */
        Game startingWith(String f) {
            List<String> fs = startFiles();
            int at = fs.indexOf(f);
            if (at <= 0 || path == null) return this;
            Game g = new Game();
            g.title = title; g.launch = launch; g.platform = platform; g.scanned = scanned;
            g.dir = dir; g.volumeId = volumeId; g.relDir = relDir; g.treeDir = treeDir; g.titleId = titleId;
            g.mediaBase = mediaBase; g.ownMedia = ownMedia;
            g.file = f;
            g.path = new File(dir, f);
            for (int i = 1; i < fs.size(); i++) g.discs.add(fs.get((at + i) % fs.size()));
            return g;
        }

        /** A picture was just added to the game's own media folder (from the library page): look there, and look again. */
        synchronized void useOwnMedia(File dir) { ownMedia = dir; resolved.clear(); }

        String baseName() {
            int i = file.lastIndexOf('.');
            return i < 0 ? file : file.substring(0, i);
        }

        /**
         * Artwork lookup, first hit wins: the player's own pictures (chosen by hand, AI, fetched online), then the
         * sources in the order chosen for this game or in Settings (Pegasus pack, ES-DE, RetroArch, and a picture
         * named like the game beside it or in covers|images|boxart/).
         */
        /** True when these kinds of picture were already looked up, so asking for them reads no folder. */
        boolean known(String... kinds) {
            for (String k : kinds) if (!resolved.containsKey(k)) return false;
            return true;
        }

        File asset(String kind) {
            File c = resolved.get(kind);
            if (c != null) return c == NO_FILE ? null : c;
            return lookUp(kind);
        }

        private synchronized File lookUp(String kind) {
            File c = resolved.get(kind);
            if (c != null) return c == NO_FILE ? null : c;
            File f = null;
            try {
                f = ownMedia == null ? null : findImage(ownMedia, aliases(kind));
                if (f != null && Covers.isStub(f)) f = null;   // a saved link, not a picture: missing, so it can be fetched
                if (f == null && dir != null) {
                    f = explicit(OWN, kind);
                    // Y › picture source picked one source for this very game; otherwise Settings › picture sources
                    String picked = artChoice.get(key());
                    if (f == null && picked != null && !picked.equals(OWN)) f = fromSource(picked, kind);
                    for (String src : artOrder(this)) {
                        if (f != null) break;
                        f = fromSource(src, kind);
                    }
                }
            } catch (RuntimeException e) {
                // a card read that failed (card pulled, folder not allowed): taken as "none" so the screen does not
                // ask again on every redraw; a rescan or a new picture looks again
                f = null;
            }
            resolved.put(kind, f == null ? NO_FILE : f);
            return f;
        }

        /** A picture of one kind from one source only (Settings › picture sources, Y › picture source). */
        synchronized File fromSource(String src, String kind) {
            if (dir == null) return null;
            switch (src) {
                case PEGASUS: {
                    File f = explicit("", kind);
                    if (f == null) f = findImage(new File(dir, "media/" + baseName()), aliases(kind));
                    if (f == null && mediaBase != null) f = findImage(new File(dir, "media/" + mediaBase), aliases(kind));
                    return f;
                }
                case ESDE: {
                    File f = explicit(ES, kind);
                    return f != null ? f : esdeArt(this, kind);
                }
                case RETROARCH: return raArt(this, kind);
                case SAMENAME: {
                    // "Zelda.gba" with "Zelda.png" beside it, or in a covers / images / boxart folder next to it
                    if (!kind.equals("box_front")) return null;
                    String base = new File(baseName()).getName();
                    File f = exact(dir, base);
                    for (String sub : new String[]{"covers", "images", "boxart"}) {
                        if (f != null) break;
                        f = exact(new File(dir, sub), base, base + "-image", base + "-thumb");
                    }
                    return f;
                }
                default: return null;
            }
        }

        /** An assets.* entry: plain keys from Pegasus metadata, "es:" from gamelist.xml, "own:" from the library page. */
        private File explicit(String prefix, String kind) {
            String a = assets.get(prefix + kind);
            if (a == null) return null;
            File x = a.startsWith("/") ? new File(a) : new File(dir, a);
            return x.isFile() ? x : null;
        }

        /** Forgets the pictures found so far (the source order changed). */
        synchronized void forgetArt() { resolved.clear(); }

        /** Forgets only "there is none", keeping pictures found (the memory card has just come up). */
        void forgetMissingArt() { resolved.values().removeIf(f -> f == NO_FILE); }
    }

    // ---- where pictures come from: the order between the frontends a pack or the card has art for ----

    static final String PEGASUS = "pegasus", ESDE = "esde", RETROARCH = "retroarch", SAMENAME = "samename";
    static final String ES = "es:", OWN = "own:";
    static final String[] ART_SOURCES = {PEGASUS, ESDE, RETROARCH, SAMENAME};
    /** Settings › picture sources, first one wins. */
    static volatile String[] artOrder = ART_SOURCES.clone();
    /** Per game (key): the one source to look at first. */
    static volatile Map<String, String> artChoice = new HashMap<>();

    static String[] artOrder(Game g) {
        String first = artChoice.get(g.key());
        String[] order = artOrder;
        if (first == null) return order;
        List<String> l = new ArrayList<>();
        l.add(first);
        for (String s : order) if (!s.equals(first)) l.add(s);
        return l.toArray(new String[0]);
    }

    /** "pegasus,esde,retroarch,samename" from the settings, with any missing source added at the end. */
    static String[] parseArtOrder(String saved) {
        List<String> l = new ArrayList<>();
        if (saved != null) for (String s : saved.split(",")) if (Arrays.asList(ART_SOURCES).contains(s) && !l.contains(s)) l.add(s);
        for (String s : ART_SOURCES) if (!l.contains(s)) l.add(s);
        return l.toArray(new String[0]);
    }

    /**
     * Left in a game's own media folder when the player chose its cover by hand (taken from an AI drawing, or put in on
     * the library page): the tile then shows that cover instead of the icon inside the ROM. Covers drawn for many
     * games at once leave the ROM icons alone.
     */
    static final String COVER_ON_TILE = ".cover-on-tile";

    final List<Platform> platforms = new ArrayList<>();
    final Map<String, Game> byKey = new HashMap<>();

    // ---- systems ----

    /** key, folder-name aliases, extensions recognised without a folder hint. */
    private static final String[][] SYSTEMS = {
            {"3DS", "3ds n3ds nintendo3ds", "3ds cci cxi cia 3dsx zcci zcxi zcia z3dsx bcci bcxi bcia"},   // z…: Azahar's compressed files, b…: its bundles (game and update in one)
            {"NDS", "nds ds nintendods", "nds dsi"},
            {"GBA", "gba gameboyadvance mgba gpsp", "gba"},
            {"GBC", "gbc gameboycolor", "gbc"},
            {"GB", "gb gameboy sgb supergameboy", "gb"},
            {"NES", "nes fc famicom fchd fchack neshack fds nintendoentertainmentsystem nestopia", "nes fds unf"},
            {"SNES", "snes sfc superfamicom supernintendo sfchack sfcmsu1 sneshack snesmsu1 snesna supernintendoentertainmentsystem supa msu1", "sfc smc"},
            {"N64", "n64 nintendo64", "n64 z64 v64"},
            {"NGC", "ngc gc gamecube nintendogamecube", "gcm gcz rvz ciso wia"},
            {"WII", "wii nintendowii wiiware", "wbfs wad rvz gcz ciso wia"},
            {"MD", "md genesis megadrive segagenesis mdhack mdhackpicodrive genesishack megadrivejp msumd", "md gen smd"},
            {"PS1", "ps1 psx playstation ps playstation1", "pbp"},
            {"PS2", "ps2 playstation2", ""},
            {"PSP", "psp", "cso"},
            {"PSV", "psv psvita vita", "vpk psvita"},
            {"PS3", "ps3 playstation3", ""},
            {"PS4", "ps4 playstation4", ""},
            {"PS5", "ps5 playstation5", ""},
            {"SWITCH", "switch ns nintendoswitch", "nsp xci nsz xcz nutshell nup"},
            {"XBOX", "xbox microsoftxbox xboxoriginal", "xiso"},
            {"XBOX360", "xbox360 x360 microsoftxbox360", "xex"},
            // the rest of the Pegasus G pack, with the folder names Pegasus, ES-DE and RetroArch use
            {"VB", "vb virtualboy nintendovirtualboy", "vb vboy"},
            {"SMS", "sms mastersystem segamastersystem ms", "sms"},
            {"GG", "gg gamegear segagamegear", "gg"},
            {"32X", "32x sega32x md32x mega32x thirtytwox", "32x"},
            {"SEGACD", "segacd megacd mdcd segamegacd", ""},
            {"SATURN", "saturn ss segasaturn", ""},
            {"DC", "dc dreamcast segadreamcast", "cdi gdi"},
            {"NAOMI", "naomi naomi2 atomiswave", ""},
            {"PCE", "pce pcengine tg16 turbografx16 turbografx supergrafx sgfx", "pce"},
            {"PCECD", "pcecd pcenginecd tgcd turbografxcd", ""},
            {"PCFX", "pcfx", ""},
            {"NEOGEOCD", "neogeocd ngcd neocd", ""},
            {"NGPC", "ngpc ngp neogeopocket neogeopocketcolor", "ngp ngc"},
            {"WS", "ws wonderswan wswan", "ws"},
            {"WSC", "wsc wonderswancolor wswanc", "wsc"},
            {"POKEMINI", "pokemini pokemonmini poke pkm", "min"},
            {"LYNX", "lynx atarilynx", "lnx"},
            {"ATARI", "atari atari2600 a2600 2600", "a26"},
            {"GW", "gw gameandwatch gamewatch", "mgw"},
            {"3DO", "3do panasonic3do", ""},
            {"DOS", "dos msdos pc dosbox", "dosz"},
            {"ARCADE", "arcade mame fbneo fba neogeo cps fbn mame2003plus mame2000 fba2012 hbmame pgm2 varcade", ""},
            // arcade boards with folders of their own, each its own platform
            {"CPS1", "cps1 cpsi capcomcps1 capcomplaysystem1", ""},
            {"CPS2", "cps2 cpsii capcomcps2 capcomplaysystem2", ""},
            {"CPS3", "cps3 cpsiii capcomcps3 capcomplaysystem3", ""},
            {"MODEL2", "model2 segamodel2 m2emulator", ""},
            {"MODEL3", "model3 segamodel3 supermodel", ""},
            // more of what Pegasus packs carry; Chinese folder and collection names are matched by artByName
            {"WIIU", "wiiu nintendowiiu", "wud wux wua rpx"},
            {"PICO8", "pico8 pico p8 fake08", "p8 p8.png"},
            {"J2ME", "j2me javame java", "jar jad"},
            {"EASYRPG", "easyrpg rpgmaker rpgmaker2000 rpgmaker2003", "easyrpg"},
            {"ATARI5200", "atari5200 a5200 5200 fiftytwohundred", "a52"},
            {"ATARI7800", "atari7800 a7800 7800 seventyeighthundred", "a78"},
            {"SYMBIAN", "symbian ngage nokiangage", ""},
            {"FLASH", "flash adobeflash swf", "swf"},
            {"BBK", "bbk bubugao", ""},
            {"DINGOO", "dingoo dingux a320", ""},
            {"MSX", "msx msx1 msx2 msx2plus msxturbor", "mx1 mx2 rom dsk cas"},
            {"OPENBOR", "openbor bor", "pak"},
            // home computers and early consoles; an fds folder stays with the NES, whose emulators run it
            {"PC98", "pc98 pc9801 pc9821 pc98x1", "d88 88d d98 98d fdi fdd hdi hdm nhd hdd"},
            {"X68000", "x68000 x68k x68 sharpx68000", "dim xdf hdf 2hd"},
            {"AMIGA", "amiga amiga500 amiga600 amiga1200 a500 commodoreamiga", "adf adz dms ipf lha"},
            {"C64", "c64 commodore64 commodorec64", "d64 d71 d81 g64 t64 crt prg"},
            {"ZX", "zx zxspectrum spectrum sinclairzxspectrum", "tzx tap z80 sna szx trd scl"},
            {"SCUMMVM", "scummvm scumm", "scummvm svm"},
            {"NEOGEOAES", "neogeoaes aes", ""},
            {"COLECO", "coleco colecovision", "col"},
            {"INTELLIVISION", "intellivision intv mattelintellivision", "int itv"},
            {"JAGUAR", "jaguar atarijaguar", "j64 jag"},
            {"SG1000", "sg1000 sc3000 segasg1000", "sg sc"},
    };
    /** Extensions of one system that still need its folder: a tool .jar or a stray .swf elsewhere is no game. */
    private static final Set<String> FOLDER_ONLY = new HashSet<>(Arrays.asList("jar", "jad", "swf", "easyrpg", "rom", "dsk", "cas", "pak", "xex",
            "fdi", "fdd", "hdi", "hdm", "nhd", "hdd", "dim", "xdf", "hdf", "2hd", "lha", "crt", "prg", "tap", "z80", "sna", "scl", "trd", "svm", "col", "int", "itv", "jag", "sg", "sc"));
    /** Of those, the ones that say nothing about an archive they are found in either. */
    private static final Set<String> LOOSE = new HashSet<>(Arrays.asList("fdi", "fdd", "hdi", "hdm", "nhd", "hdd", "dim", "xdf", "hdf", "2hd", "lha",
            "crt", "prg", "tap", "z80", "sna", "scl", "trd", "svm", "col", "int", "itv", "jag", "sg", "sc"));
    /** Extensions accepted only when the folder name tells the system. */
    private static final Set<String> GENERIC = new HashSet<>(Arrays.asList("zip", "7z", "chd", "cue", "iso", "m3u"));
    private static final Set<String> SKIP_DIRS = new HashSet<>(Arrays.asList(
            "media", "images", "videos", "covers", "boxart", "screenshots", "manuals", "marquees", "wheel",
            "saves", "states", "savestates", "bios", "system", "cheats", "downloaded_media"));

    private static String norm(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }

    static String extension(String f) {
        if (f.toLowerCase(Locale.ROOT).endsWith(".p8.png")) return "p8.png";   // PICO-8 carts are pictures
        int i = f.lastIndexOf('.');
        return i < 0 ? "" : f.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /** Folders the player said are of a platform (normalised folder name → system id), from the "folderSys" setting. */
    static Map<String, String> userFolders = new HashMap<>();

    static String folderKey(String folderName) { return norm(folderName); }

    /** Every platform id with its shown name, sorted by name: for "this folder is …". */
    static List<String[]> systemChoices() {
        List<String[]> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String[] s : SYSTEMS) if (seen.add(s[0]) && !s[0].equals("CUSTOM")) out.add(new String[]{s[0], platformTitle(s[0])});
        out.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
        return out;
    }

    private static String systemForFolder(String folderName) {
        String own = userFolders.get(norm(folderName));
        if (own != null) return own;
        String sys = systemForAlias(norm(folderName));
        if (sys != null) return sys;
        // MinUI / NextUI: "Game Boy Advance (GBA)", only the tag counts
        int open = folderName.lastIndexOf('('), close = folderName.lastIndexOf(')');
        if (open >= 0 && close > open) {
            sys = systemForAlias(norm(folderName.substring(open + 1, close)));
            if (sys != null) return sys;
        }
        // "Nintendo Game Boy Advance", "Sony PlayStation", "Sega Dreamcast"
        String n = norm(folderName);
        for (String maker : new String[]{"nintendo", "sega", "sony", "nec", "snk", "bandai", "microsoft", "panasonic"}) {
            if (n.startsWith(maker) && n.length() > maker.length()) {
                sys = systemForAlias(n.substring(maker.length()));
                if (sys != null) return sys;
            }
        }
        return null;
    }

    private static String systemForAlias(String n) {
        if (n.isEmpty()) return null;
        for (String[] s : SYSTEMS) for (String a : s[1].split(" ")) if (n.equals(a)) return s[0];
        return null;
    }

    /** Names other frontends give the folder that holds the system folders (ES-DE, Batocera, Onion, MinUI, muOS …). */
    private static boolean romsFolderName(String name) {
        String n = norm(name);
        return n.equals("roms") || n.equals("roms2");
    }

    /** The folders in d named after a system ("gba", "FC", "Game Boy (GB)" …). */
    private static List<File> systemFolders(File d) {
        List<File> out = new ArrayList<>();
        File[] kids = d.listFiles();
        if (kids != null) for (File k : kids) if (k.isDirectory() && !k.isHidden() && systemForFolder(k.getName()) != null) out.add(k);
        return out;
    }

    private static String systemForFile(String ext, String hint) {
        if (hint != null && (GENERIC.contains(ext) || matchesExt(hint, ext))) return hint;
        if (hint != null && hint.equals("PS1") && ext.equals("bin")) return null; // cue/bin pairs: list the .cue only
        if (ext.isEmpty() || FOLDER_ONLY.contains(ext)) return null;
        for (String[] s : SYSTEMS) for (String e : s[2].split(" ")) if (e.equals(ext)) return s[0];
        return null;
    }

    /** The short name on a home tile for folder keys that read badly as they are ("POKEMINI"); others unchanged. */
    static String shortLabel(String name) {
        switch (name) {
            case "SEGACD": return "MEGA-CD";
            case "PCECD": return "PCE-CD";
            case "PCFX": return "PC-FX";
            case "NEOGEOCD": return "NEOGEO CD";
            case "POKEMINI": return "POKÉ MINI";
            case "ATARI": return "2600";
            case "GW": return "G&W";
            case "ARCADE": return platformTitle(name);
            case "ATARI5200": return "5200";
            case "ATARI7800": return "7800";
            case "PICO8": return "PICO-8";
            case "WIIU": return "Wii U";
            case "EASYRPG": return "EasyRPG";
            case "PC98": return "PC-98";
            case "ZX": return "Spectrum";
            case "SCUMMVM": return "ScummVM";
            case "AMIGA": return "Amiga";
            case "NEOGEOAES": return "NEO GEO";
            case "COLECO": return "Coleco";
            case "INTELLIVISION": return "INTV";
            case "JAGUAR": return "Jaguar";
            case "SG1000": return "SG-1000";
            case "CPS1": return "CPS1";
            case "CPS2": return "CPS2";
            case "CPS3": return "CPS3";
            case "MODEL2": return "Model 2";
            case "MODEL3": return "Model 3";
            case "SYMBIAN": case "BBK": return platformTitle(name);
            case "OPENBOR": return "OpenBOR";
            case "XBOX360": return "XBOX 360";
            default: return name;
        }
    }

    /** The system an extension belongs to when only one system uses it, else null. */
    static String systemForExtension(String ext) {
        if (ext.isEmpty() || GENERIC.contains(ext) || SHARED.contains(ext) || LOOSE.contains(ext)) return null;
        for (String[] s : SYSTEMS) for (String e : s[2].split(" ")) if (e.equals(ext)) return s[0];
        return null;
    }

    /** Extensions of more than one console, told apart by looking inside the file when the folder does not say. */
    private static final Set<String> SHARED = new HashSet<>(Arrays.asList("rvz", "gcz", "ciso", "wia"));

    /** The key of the folder for files no folder name or content could place; Y on one of them picks its console. */
    static final String UNSORTED = "UNSORTED";

    /** Consoles the player picked for single files (absolute path -> system key), from Settings. */
    static volatile Map<String, String> chosenSystems = new HashMap<>();

    /** Every console a file can be given by hand, in the order of the table. */
    static List<String> systemKeys() {
        List<String> out = new ArrayList<>();
        for (String[] s : SYSTEMS) out.add(s[0]);
        return out;
    }

    /**
     * The console of a file in a folder whose name says nothing (or says something that does not fit): the
     * player's own choice, then the extension, then the file's contents.
     */
    private static String systemOf(File f, String ext, String hint) {
        String chosen = chosenSystems.get(f.getAbsolutePath());
        if (chosen != null) return chosen;
        if (hint == null && SHARED.contains(ext)) {
            String s = Sniff.system(f, ext);
            if (s != null) return s;
        }
        String sys = systemForFile(ext, hint);
        if (sys == null && hint == null && GENERIC.contains(ext)) {
            sys = Sniff.system(f, ext);
            if (sys == null && !ext.equals("m3u")) sys = UNSORTED;
        }
        return sys;
    }

    private static boolean matchesExt(String system, String ext) {
        if (ext.isEmpty()) return false;
        for (String[] s : SYSTEMS) if (s[0].equals(system)) for (String e : s[2].split(" ")) if (e.equals(ext)) return true;
        return false;
    }

    // ---- artwork from other frontends ----

    /** ES-DE folders (with gamelists/ and downloaded_media/) and RetroArch thumbnail folders. */
    private static volatile List<File> esdeRoots = new ArrayList<>(), raThumbRoots = new ArrayList<>();

    private static void findFrontendFolders(Context ctx) {
        List<File> esde = new ArrayList<>(), ra = new ArrayList<>();
        List<File> volumes = new ArrayList<>();
        StorageManager sm = ctx.getSystemService(StorageManager.class);
        for (StorageVolume v : sm.getStorageVolumes()) if (v.getDirectory() != null) volumes.add(v.getDirectory());
        for (File vol : volumes) {
            for (String n : new String[]{"ES-DE", "ES-DE/ES-DE", "EmulationStation"}) {
                File d = new File(vol, n);
                if (new File(d, "downloaded_media").isDirectory() || new File(d, "gamelists").isDirectory()) esde.add(d);
            }
            File t = new File(vol, "RetroArch/thumbnails");
            if (t.isDirectory()) ra.add(t);
        }
        esdeRoots = esde;
        raThumbRoots = ra;
    }

    /** RetroArch playlist (and thumbnail folder) name for a system. */
    private static String raPlaylist(String system) {
        switch (system) {
            case "3DS": return "Nintendo - Nintendo 3DS";
            case "NDS": return "Nintendo - Nintendo DS";
            case "GBA": return "Nintendo - Game Boy Advance";
            case "GBC": return "Nintendo - Game Boy Color";
            case "GB": return "Nintendo - Game Boy";
            case "NES": return "Nintendo - Nintendo Entertainment System";
            case "SNES": return "Nintendo - Super Nintendo Entertainment System";
            case "N64": return "Nintendo - Nintendo 64";
            case "NGC": return "Nintendo - GameCube";
            case "WII": return "Nintendo - Wii";
            case "MD": return "Sega - Mega Drive - Genesis";
            case "PS1": return "Sony - PlayStation";
            case "PS2": return "Sony - PlayStation 2";
            case "PSP": return "Sony - PlayStation Portable";
            case "VB": return "Nintendo - Virtual Boy";
            case "SMS": return "Sega - Master System - Mark III";
            case "GG": return "Sega - Game Gear";
            case "32X": return "Sega - 32X";
            case "SEGACD": return "Sega - Mega-CD - Sega CD";
            case "SATURN": return "Sega - Saturn";
            case "DC": return "Sega - Dreamcast";
            case "NAOMI": return "Sega - Naomi";
            case "PCE": return "NEC - PC Engine - TurboGrafx 16";
            case "PCECD": return "NEC - PC Engine CD - TurboGrafx-CD";
            case "PCFX": return "NEC - PC-FX";
            case "NEOGEOCD": return "SNK - Neo Geo CD";
            case "NGPC": return "SNK - Neo Geo Pocket Color";
            case "WS": return "Bandai - WonderSwan";
            case "WSC": return "Bandai - WonderSwan Color";
            case "POKEMINI": return "Nintendo - Pokemon Mini";
            case "LYNX": return "Atari - Lynx";
            case "ATARI": return "Atari - 2600";
            case "GW": return "Handheld Electronic Game";
            case "3DO": return "The 3DO Company - 3DO";
            case "DOS": return "DOS";
            case "ARCADE": case "CPS1": case "CPS2": case "CPS3": return "FBNeo - Arcade Games";
            case "ATARI5200": return "Atari - 5200";
            case "ATARI7800": return "Atari - 7800";
            case "WIIU": return "Nintendo - Wii U";
            case "PICO8": return "PICO-8";
            case "EASYRPG": return "RPG Maker";
            case "MSX": return "Microsoft - MSX2";
            case "NEOGEOAES": return "FBNeo - Arcade Games";
            case "PC98": return "NEC - PC-98";
            case "X68000": return "Sharp - X68000";
            case "AMIGA": return "Commodore - Amiga";
            case "C64": return "Commodore - 64";
            case "ZX": return "Sinclair - ZX Spectrum";
            case "SCUMMVM": return "ScummVM";
            case "COLECO": return "Coleco - ColecoVision";
            case "INTELLIVISION": return "Mattel - Intellivision";
            case "JAGUAR": return "Atari - Jaguar";
            case "SG1000": return "Sega - SG-1000";
            default: return null;
        }
    }

    private static File esdeArt(Game g, String kind) { return externalArt(g, kind, true); }

    private static File raArt(Game g, String kind) { return externalArt(g, kind, false); }

    private static File externalArt(Game g, String kind, boolean esde) {
        if (esde ? esdeRoots.isEmpty() : raThumbRoots.isEmpty()) return null;
        String base = new File(g.baseName()).getName(), folder = g.dir.getName();
        String[] es, ra;
        switch (kind) {
            case "box_front": es = new String[]{"covers", "3dboxes", "miximages"}; ra = new String[]{"Named_Boxarts"}; break;
            case "logo": es = new String[]{"marquees"}; ra = new String[0]; break;
            case "background": es = new String[]{"fanart", "screenshots", "titlescreens"}; ra = new String[]{"Named_Snaps", "Named_Titles"}; break;
            case "video": es = new String[]{"videos"}; ra = new String[0]; break;
            default: return null;
        }
        if (esde) {
            for (File root : esdeRoots)
                for (String s : es) {
                    File f = exact(new File(root, "downloaded_media/" + folder + "/" + s), base);
                    if (f != null) return f;
                }
            return null;
        }
        String pl = raPlaylist(g.platform.system);
        if (pl != null) {
            String name = base.replaceAll("[&*/:`<>?\\\\|]", "_");
            for (File root : raThumbRoots)
                for (String s : ra) {
                    File f = exact(new File(root, pl + "/" + s), name);
                    if (f != null) return f;
                }
        }
        return null;
    }

    /** {@code folder/<name>.png|jpg|jpeg|webp} for the first name that exists. */
    private static File exact(File folder, String... names) {
        if (!folder.isDirectory()) return null;
        for (String n : names)
            for (String ext : new String[]{".png", ".jpg", ".jpeg", ".webp"}) {
                File f = new File(folder, n + ext);
                if (f.isFile()) return f;
            }
        return null;
    }

    /** Titles, descriptions and art from an EmulationStation / ES-DE gamelist.xml for games in {@code dir}. */
    private static void applyGamelists(File dir, List<Game> games) {
        if (games.isEmpty()) return;
        List<File> lists = new ArrayList<>();
        List<String> prefixes = new ArrayList<>();
        lists.add(new File(dir, "gamelist.xml"));
        prefixes.add("");
        for (File root : esdeRoots) {
            lists.add(new File(root, "gamelists/" + dir.getName() + "/gamelist.xml"));
            prefixes.add("");
        }
        // a gamelist one or two folders up names games in sub folders as "./msx/game.zip"
        String sub = dir.getName() + "/";
        for (File up = dir.getParentFile(); up != null && prefixes.size() < 20 && sub.split("/").length <= 2; up = up.getParentFile()) {
            lists.add(new File(up, "gamelist.xml"));
            prefixes.add(sub);
            sub = up.getName() + "/" + sub;
        }
        for (int li = 0; li < lists.size(); li++) {
            File gl = lists.get(li);
            if (!gl.isFile()) continue;
            Map<String, Game> byFile = new HashMap<>();
            for (Game g : games) byFile.put(prefixes.get(li) + g.file, g);
            // a copy in a sub folder that the list does not name takes the entry of the same file one level up
            if (!prefixes.get(li).isEmpty()) for (Game g : games) byFile.putIfAbsent(g.file, g);
            try (FileInputStream in = new FileInputStream(gl)) {
                XmlPullParser x = Xml.newPullParser();
                x.setInput(in, null);
                Map<String, String> cur = null;
                String tag = null;
                for (int ev = x.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = x.next()) {
                    if (ev == XmlPullParser.START_TAG) {
                        tag = x.getName();
                        if (tag.equals("game")) cur = new HashMap<>();
                    } else if (ev == XmlPullParser.TEXT && cur != null && tag != null) {
                        String t = x.getText().trim();
                        if (!t.isEmpty()) cur.put(tag, cur.containsKey(tag) ? cur.get(tag) + t : t);
                    } else if (ev == XmlPullParser.END_TAG) {
                        if (x.getName().equals("game") && cur != null) {
                            String path = cur.get("path");
                            Game g = path == null ? null : byFile.get(dotSlash(path));
                            if (g != null) {
                                if (cur.containsKey("name")) g.title = cur.get("name");
                                if (cur.containsKey("desc")) g.description = cur.get("desc");
                                File base = gl.getParentFile();
                                String img = cur.containsKey("image") ? cur.get("image") : cur.get("thumbnail");
                                if (img != null) g.assets.put(ES + "box_front", new File(base, dotSlash(img)).getAbsolutePath());
                                if (cur.containsKey("marquee")) g.assets.put(ES + "logo", new File(base, dotSlash(cur.get("marquee"))).getAbsolutePath());
                                if (cur.containsKey("video")) g.assets.put(ES + "video", new File(base, dotSlash(cur.get("video"))).getAbsolutePath());
                            }
                            cur = null;
                        }
                        tag = null;
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    // ---- loading ----

    /**
     * @param folders  folders chosen by the user
     * @param autoFind also look for a "Roms" folder at the top of every storage volume
     */
    static Library load(Context ctx, List<String> folders, boolean autoFind, Set<String> shownApps) {
        Library lib = new Library();
        // asked once: Android answers it over IPC, and on a slow handheld asking per game took a third of the scan
        primaryPath = Environment.getExternalStorageDirectory().getAbsolutePath();
        scanFolder = null;
        scanGames = 0;
        findFrontendFolders(ctx);
        Map<String, Platform> raw = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        List<File> roots = new ArrayList<>();
        if (autoFind) {
            StorageManager sm = ctx.getSystemService(StorageManager.class);
            for (StorageVolume v : sm.getStorageVolumes()) {
                File root = v.getDirectory();
                File[] top = root == null ? null : root.listFiles();
                if (top == null) continue;
                List<File> found = new ArrayList<>();
                for (File d : top) {
                    if (!d.isDirectory() || d.isHidden() || d.getName().equals("Android")) continue;
                    if (romsFolderName(d.getName())) { found.add(d); continue; }
                    File[] inner = d.listFiles();
                    if (inner != null) for (File e : inner) if (e.isDirectory() && romsFolderName(e.getName())) found.add(e);
                }
                if (found.isEmpty()) {
                    // no Roms folder: system folders right at the top of the card (the Anbernic RG DS and other
                    // handhelds sold with games), or in one folder at the top. Several are needed, so an emulator's
                    // own "PSP" or "3DS" data folder in the internal storage is not mistaken for games
                    List<File> systems = systemFolders(root);
                    if (systems.size() >= 5) found.addAll(systems);
                    else for (File d : top) {
                        if (!d.isDirectory() || d.isHidden() || d.getName().equals("Android")) continue;
                        List<File> inner = systemFolders(d);
                        if (inner.size() >= 5) found.addAll(inner);
                    }
                }
                roots.addAll(found);
            }
        }
        for (String f : folders) roots.add(new File(f));
        for (File r : roots) lib.scan(r, systemForFolder(r.getName()), raw, seen, 0);
        scanFolder = "";   // found everything: sorting it out now
        // two Pegasus folders that call themselves the same collection ("PS1" and a "PS1 hack" folder that says
        // "collection: PS1"): the one whose folder has another name is shown under its folder name
        Map<String, Integer> named = new HashMap<>();
        for (Platform p : lib.platforms) named.merge(p.name.toLowerCase(Locale.ROOT), 1, Integer::sum);
        for (Platform p : lib.platforms) {
            if (named.get(p.name.toLowerCase(Locale.ROOT)) < 2 || p.games.isEmpty() || p.games.get(0).dir == null) continue;
            String folder = p.games.get(0).dir.getName();
            if (folder.equalsIgnoreCase(p.name)) continue;
            if (p.system.isEmpty()) {
                String sys = systemForFolder(p.name);
                if (sys != null) p.system = sys;
            }
            p.name = folder;
        }
        addInstalled3ds(lib, raw);

        // scanned games join a Pegasus collection of the same name instead of making a second folder
        Collator col = Collator.getInstance(Locale.forLanguageTag(I18n.code()));
        for (Platform p : raw.values()) {
            p.games.sort((a, b) -> col.compare(a.title, b.title));
            Platform same = null;
            for (Platform q : lib.platforms) if (q.name.equalsIgnoreCase(p.name)) same = q;
            if (same == null) {
                lib.platforms.add(p);
            } else {
                for (Game g : p.games) g.platform = same;
                same.games.addAll(p.games);
            }
        }
        lib.platforms.removeIf(p -> p.games.isEmpty());
        lib.platforms.sort((a, b) -> {
            int c = Integer.compare(order(a), order(b));
            if (c != 0) return c;
            c = a.sortBy.compareTo(b.sortBy);
            return c != 0 ? c : a.name.compareTo(b.name);
        });
        addAndroid(ctx, lib, shownApps, col);
        for (Platform p : lib.platforms) mergeDiscs(p);
        applyOwnMetadata(ctx, lib);
        Arcade.apply(ctx, lib);
        GameDb.apply(ctx, lib);
        ZhNames.apply(ctx, lib);
        if (!NameClean.on.isEmpty()) {
            NameClean.apply(lib);
            // tidier names sort differently ("0153 - Zelda" was under 0); Pegasus collections keep their own order
            for (Platform p : lib.platforms) if (p.scanned) p.games.sort((a, b) -> col.compare(a.title, b.title));
        }
        for (Platform p : lib.platforms) for (Game g : p.games) lib.byKey.put(g.key(), g);
        lib.signature = lib.computeSignature();
        return lib;
    }

    // ---- multi-disc games: "Name Disc A" + "Name Disc B" (or Disc 1/2, CD1/CD2) become one entry ----

    private static final java.util.regex.Pattern DISC = java.util.regex.Pattern.compile(
            "(?i)^(.*?)[\\s_.-]*[(\\[]?\\s*(?:disc|disk|cd)\\s*([0-9]{1,2}|[a-f])(?![a-z0-9])(?:\\s*of\\s*\\d+)?\\s*[)\\]]?(.*)$");

    /** {name without the tag, disc number from 1}, or null when the name carries no disc tag. */
    static String[] discTag(String base) {
        java.util.regex.Matcher m = DISC.matcher(base);
        if (!m.matches() || m.group(1).trim().isEmpty()) return null;
        String d = m.group(2).toLowerCase(Locale.ROOT);
        int n = Character.isDigit(d.charAt(0)) ? Integer.parseInt(d) : d.charAt(0) - 'a' + 1;
        String rest = m.group(3).trim();
        return new String[]{(m.group(1).trim() + (rest.isEmpty() ? "" : " " + rest)).trim(), String.valueOf(n)};
    }

    private static void mergeDiscs(Platform p) {
        Map<String, List<Game>> groups = new java.util.LinkedHashMap<>();
        for (Game g : p.games) {
            if (g.file == null || g.dir == null || g.pkg != null || !g.discs.isEmpty()) continue;
            String[] t = discTag(g.baseName());
            if (t == null) continue;
            groups.computeIfAbsent(g.dir.getPath() + "\u0001" + t[0].toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(g);
        }
        for (List<Game> grp : groups.values()) {
            if (grp.size() < 2) continue;
            grp.sort((a, b) -> Integer.compare(Integer.parseInt(discTag(a.baseName())[1]), Integer.parseInt(discTag(b.baseName())[1])));
            Game first = grp.get(0);
            String[] t = discTag(first.baseName());
            first.mediaBase = t[0];
            String[] tt = discTag(first.title);
            if (tt != null) first.title = tt[0];
            for (int i = 1; i < grp.size(); i++) {
                first.discs.add(grp.get(i).file);
                if (first.description.isEmpty()) first.description = grp.get(i).description;
                p.games.remove(grp.get(i));
            }
        }
    }

    // ---- start-up cache: the last scan, so the launcher can show it before scanning again ----

    /** Changes whenever a game, its name, description or pictures change; compared to skip needless redraws. */
    String signature = "";
    private static final int CACHE_VERSION = 6;

    private String computeSignature() {
        long h = 1125899906842597L;
        for (Platform p : platforms) {
            h = 31 * h + p.name.hashCode() + p.launch.hashCode();
            for (Game g : p.games) {
                h = 31 * h + g.key().hashCode();
                h = 31 * h + (g.title + "\u0001" + g.description + "\u0001" + g.assets + "\u0001" + g.ownMedia + "\u0001" + g.launch + "\u0001" + g.discs + "\u0001" + g.genre + "\u0001" + g.series).hashCode();
            }
        }
        return Long.toHexString(h);
    }

    private static void str(java.io.DataOutputStream o, String s) throws IOException {
        o.writeBoolean(s != null);
        if (s != null) o.writeUTF(s);
    }

    private static String str(java.io.DataInputStream in) throws IOException { return in.readBoolean() ? in.readUTF() : null; }

    private static void file(java.io.DataOutputStream o, File f) throws IOException { str(o, f == null ? null : f.getPath()); }

    private static File file(java.io.DataInputStream in) throws IOException {
        String s = str(in);
        return s == null ? null : new File(s);
    }

    static void writeCache(File out, Library lib) {
        File tmp = new File(out.getPath() + ".tmp");
        try (java.io.DataOutputStream o = new java.io.DataOutputStream(new java.io.BufferedOutputStream(
                new java.util.zip.GZIPOutputStream(new java.io.FileOutputStream(tmp))))) {
            o.writeInt(CACHE_VERSION);
            o.writeUTF(lib.signature);
            o.writeInt(lib.platforms.size());
            for (Platform p : lib.platforms) {
                str(o, p.name); str(o, p.sortBy); str(o, p.launch); str(o, p.system);
                o.writeBoolean(p.scanned);
                o.writeInt(p.games.size());
                for (Game g : p.games) {
                    str(o, g.title); str(o, g.file); str(o, g.developer); str(o, g.description); str(o, g.launch); str(o, g.pkg);
                    file(o, g.path); file(o, g.dir); file(o, g.ownMedia);
                    str(o, g.volumeId); str(o, g.relDir); str(o, g.treeDir); str(o, g.titleId);
                    o.writeBoolean(g.scanned);
                    str(o, g.mediaBase);
                    str(o, g.original); str(o, g.genre); str(o, g.series); str(o, g.seriesZh);
                    o.writeInt(g.discs.size());
                    for (String d : g.discs) str(o, d);
                    o.writeInt(g.assets.size());
                    for (Map.Entry<String, String> a : g.assets.entrySet()) { str(o, a.getKey()); str(o, a.getValue()); }
                }
            }
        } catch (IOException e) {
            tmp.delete();
            return;
        }
        tmp.renameTo(out);
    }

    static Library readCache(File in) {
        if (!in.isFile()) return null;
        try (java.io.DataInputStream d = new java.io.DataInputStream(new java.io.BufferedInputStream(
                new java.util.zip.GZIPInputStream(new FileInputStream(in))))) {
            if (d.readInt() != CACHE_VERSION) return null;
            Library lib = new Library();
            lib.signature = d.readUTF();
            for (int i = d.readInt(); i > 0; i--) {
                Platform p = new Platform();
                p.name = str(d); p.sortBy = str(d); p.launch = forDevice(str(d)); p.system = str(d);
                p.scanned = d.readBoolean();
                for (int j = d.readInt(); j > 0; j--) {
                    Game g = new Game();
                    g.title = str(d); g.file = str(d); g.developer = str(d); g.description = str(d); g.launch = forDevice(str(d)); g.pkg = str(d);
                    g.path = file(d); g.dir = file(d); g.ownMedia = file(d);
                    g.volumeId = str(d); g.relDir = str(d); g.treeDir = str(d); g.titleId = str(d);
                    g.scanned = d.readBoolean();
                    g.mediaBase = str(d);
                    g.original = str(d); g.genre = str(d); g.series = str(d); g.seriesZh = str(d);
                    for (int k = d.readInt(); k > 0; k--) g.discs.add(str(d));
                    for (int k = d.readInt(); k > 0; k--) g.assets.put(str(d), str(d));
                    g.platform = p;
                    p.games.add(g);
                }
                lib.platforms.add(p);
            }
            for (Platform p : lib.platforms) for (Game g : p.games) lib.byKey.put(g.key(), g);
            return lib;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    // ---- the launcher's own metadata: <volume>/DuoLauncher/<platform>/ ----

    /**
     * Additions and corrections kept apart from other frontends' files, in Pegasus syntax:
     * DuoLauncher/<platform>/metadata.txt (entries matched by "file:" name or "titleid:") and
     * DuoLauncher/<platform>/media/<file name without extension>/logo|cover|background.png.
     * Whatever is set here wins over Pegasus, ES-DE and the game's own data.
     */
    private static void applyOwnMetadata(Context ctx, Library lib) {
        List<File> roots = new ArrayList<>();
        StorageManager sm = ctx.getSystemService(StorageManager.class);
        for (StorageVolume v : sm.getStorageVolumes()) {
            File r = v.getDirectory() == null ? null : new File(v.getDirectory(), "DuoLauncher");
            if (r != null && r.isDirectory()) roots.add(r);
        }
        if (roots.isEmpty()) return;
        for (Platform p : lib.platforms) {
            if (p.isCustom() || p.games.isEmpty()) continue;
            for (File root : roots) {
                File dir = new File(root, p.ownFolder());
                if (!dir.isDirectory() && !p.system.isEmpty()) dir = new File(root, p.system);
                if (!dir.isDirectory()) continue;
                Map<String, Game> byFile = new HashMap<>(), byId = new HashMap<>();
                for (Game g : p.games) {
                    if (g.path != null) byFile.put(g.path.getName(), g);
                    if (g.titleId != null) byId.put(g.titleId, g);
                    if (g.path != null) {
                        File m = new File(dir, "media/" + new File(g.baseName()).getName());
                        if (!m.isDirectory() && g.mediaBase != null) m = new File(dir, "media/" + g.mediaBase);
                        if (m.isDirectory()) { g.ownMedia = m; g.resolved.clear(); }
                    }
                }
                Map<String, String> genres = Genres.read(dir);
                for (Game g : p.games) {
                    String k = Genres.key(g), id = k == null ? null : genres.get(k);
                    if (id != null) g.genre = id;
                }
                Map<String, String[]> series = Series.read(dir);
                for (Game g : p.games) {
                    String k = Genres.key(g);
                    String[] s = k == null ? null : series.get(k);
                    if (s != null) { g.series = s[0]; g.seriesZh = s[1]; }
                }
                File meta = new File(dir, "metadata.txt");
                if (!meta.isFile()) continue;
                try {
                    for (Game e : parsePegasus(meta).games) {
                        Game g = e.titleId != null ? byId.get(e.titleId.toUpperCase(Locale.ROOT)) : null;
                        if (g == null && e.file != null) g = byFile.get(new File(e.file).getName());
                        if (g == null) continue;
                        // "-": an entry from the library page that sets nothing in this language
                        if (e.title != null && !e.title.isEmpty() && !e.title.equals("-")) g.title = e.title;
                        if (e.description.equals("-")) g.description = "";
                        else if (!e.description.isEmpty()) g.description = e.description;
                        if (!e.developer.isEmpty()) g.developer = e.developer;
                        if (e.original != null) g.original = e.original;
                        if (e.genre != null && g.genre == null) g.genre = e.genre;
                        for (Map.Entry<String, String> a : e.assets.entrySet())
                            g.assets.put(OWN + a.getKey(), new File(dir, a.getValue()).getAbsolutePath());
                        if (!e.assets.isEmpty()) g.resolved.clear();
                        // media/<own title>/ also works, handy for installed titles whose file is just 00000000.app
                        File m = new File(dir, "media/" + g.title);
                        if (g.ownMedia == null && m.isDirectory()) { g.ownMedia = m; g.resolved.clear(); }
                    }
                } catch (IOException ignored) {
                }
            }
        }
    }

    // ---- 3DS titles installed into an emulator (from .cia files) ----

    /** Emulator user folders on internal storage, and how to start a title installed there. */
    private static final String[][] CTR_HOMES = {
            {"azahar", "io.github.azaharplus.android"}, {"azahar-rf", "io.github.rfandango.azahar"}, {"citra-emu", "org.citra.emu"}};

    /**
     * Adds installed games (title/00040000/<id>/content/*.app) to the 3DS page. Titles that are also on the
     * card as a ROM file are left out; updates and DLC live under other title types and are skipped.
     */
    private static void addInstalled3ds(Library lib, Map<String, Platform> raw) {
        File prim = Environment.getExternalStorageDirectory();
        Platform p = raw.get("3DS");
        Set<Long> have = new HashSet<>();
        List<Game> known = new ArrayList<>();
        if (p != null) known.addAll(p.games);
        for (Platform q : lib.platforms) if ("3DS".equals(q.system)) known.addAll(q.games);
        for (Game g : known) {
            Object[] info = g.path == null ? null : Icons.ctrInfo(g.path);
            if (info != null) have.add((Long) info[0]);
        }
        for (String[] home : CTR_HOMES) {
            File[] id0s = new File(prim, home[0] + "/sdmc/Nintendo 3DS").listFiles(File::isDirectory);
            if (id0s == null) continue;
            for (File id0 : id0s) {
                File[] id1s = id0.listFiles(File::isDirectory);
                if (id1s == null) continue;
                for (File id1 : id1s) {
                    File[] titles = new File(id1, "title/00040000").listFiles(File::isDirectory);
                    if (titles == null) continue;
                    for (File t : titles) {
                        File content = new File(t, "content");
                        File[] apps = content.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".app"));
                        if (apps == null || apps.length == 0) continue;
                        File main = apps[0];
                        for (File a : apps) if (a.length() > main.length()) main = a;
                        Object[] info = Icons.ctrInfo(main);
                        // a title whose name could not be read is still listed (by its title ID) rather than left out
                        if (info == null || !have.add((Long) info[0])) continue;
                        if (p == null) {
                            p = new Platform();
                            p.name = p.system = "3DS";
                            p.scanned = true;
                            p.launch = defaultLaunch("3DS");
                            raw.put("3DS", p);
                        }
                        Game g = new Game();
                        g.file = main.getName();
                        g.title = info[1] != null ? (String) info[1] : String.format(Locale.ROOT, "%016X", (Long) info[0]);
                        g.platform = p;
                        g.scanned = true;
                        g.titleId = String.format(Locale.ROOT, "%016X", (Long) info[0]);
                        place(g, content);
                        if (home[1].equals(PKG_CITRA)) {
                            g.launch = CITRA;
                        } else {
                            g.treeDir = home[0]; // the emulator holds access to its whole user folder
                            g.launch = azahar(home[1]);
                        }
                        p.games.add(g);
                    }
                }
            }
        }
    }

    // ---- installed Android games and apps ----

    /** Emulators and launchers are not listed as games or apps. */
    private static final Set<String> HIDDEN_APPS = new HashSet<>(Arrays.asList(
            "io.github.azaharplus.android", "org.azahar_emu.azahar", "org.citra.emu", "com.antutu.ABenchMark", "com.dsemu.drastic",
            "com.retroarch.aarch64", "com.retroarch", "org.pegasus_frontend.android", "me.magnum.melonds", "me.magnum.melondualds", "com.seedlessds.app",
            "org.ppsspp.ppsspp", "org.ppsspp.ppssppgold", "xyz.aethersx2.android", "com.github.stenzek.duckstation",
            "org.vita3k.emulator", "com.retroidpocket.gamelauncher", "com.android.launcher3", "com.teslacoilsw.launcher",
            "com.armsx2", "dev.eden.eden_emulator", "com.flycast.emulator", "org.dolphinemu.mmjr", "org.dolphinemu.dolphinemu",
            "org.mupen64plusae.v3.fzurita.pro", "org.mupen64plusae.v3.fzurita",
            // emulators and frontends other handhelds come with (Anbernic, Retroid, AYN) or people add
            "io.github.lime3ds.android", "org.citra.citra_emu", "org.citra.citra_emu.canary", "io.github.mandarine3ds.mandarine",
            "io.github.borked3ds.android", "com.explusalpha.GbaEmu", "com.explusalpha.GbcEmu", "com.explusalpha.NesEmu",
            "com.explusalpha.Snes9xPlus", "com.explusalpha.MdEmu", "com.explusalpha.NgpEmu", "com.explusalpha.NeoEmu",
            "com.explusalpha.MsxEmu", "com.explusalpha.Saturn", "com.explusalpha.C64Emu", "com.explusalpha.SwanEmu",
            "com.explusalpha.LynxEmu", "com.explusalpha.A2600Emu", "com.explusalpha.PceEmu", "com.PceEmu", "com.explusalpha.SaturnEmu",
            "io.recompiled.redream", "org.devmiyax.yabasanshioro2.pro", "org.devmiyax.yabasanshioro2", "org.easyrpg.player",
            "xyz.aethersx2.android", "xyz.nethersx2.android", "org.yuzu.yuzu_emu", "org.sudachi.sudachi_emu", "org.citron.citron_emu",
            "skyline.emu", "com.winlator", "com.magneticchen.daijishou", "org.es_de.frontend", "com.ylm.launcher", "com.ylm.game",
            "com.odin2.gameassistant", "com.ayn.launcher"));

    /** An emulator: one the launcher knows, or a build of one found by its game screen (a fork, a translated build). */
    static boolean hiddenApp(String pkg, PackageManager pm) {
        if (HIDDEN_APPS.contains(pkg) || MORE_PKGS.contains(pkg)) return true;
        java.util.Map<Integer, List<String[]>> f = forks(pm);
        if (f != null) for (List<String[]> list : f.values()) for (String[] fork : list) if (fork[0].equals(pkg)) return true;
        return false;
    }

    private static boolean isGame(ApplicationInfo ai) {
        if (asGame.contains(ai.packageName)) return true;
        if (asApp.contains(ai.packageName)) return false;
        return ownGame(ai);
    }

    /** Whether the app itself says it is a game, whatever the player moved. */
    static boolean markedGame(Context ctx, String pkg) {
        try {
            return ownGame(ctx.getPackageManager().getApplicationInfo(pkg, 0));
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Guess games that don't say so (many Chinese releases leave the game category out): off in settings if it guesses wrong. */
    static volatile boolean guessGames = true;

    private static boolean ownGame(ApplicationInfo ai) {
        if (ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0) return true;
        return guessGames && looksLikeGame(ai);
    }

    // package names that only game studios use
    private static final String[] GAME_PKG = {"com.tencent.tmgp.", "com.mihoyo.", "com.miHoYo.", "com.hypergryph.", "com.supercell.",
            "com.mojang.", "com.gameloft.", "com.kurogame.", "com.papegames.", "com.yostar.", "com.sunborn.", "com.lilithgame.",
            "com.lilithgames.", "com.ea.game.", "com.ea.games.", "com.rockstargames.", "com.square_enix.", "com.netease.l", "com.netease.g",
            "com.netease.dwrg", "com.netease.mrzh", "com.netease.onmyoji", "com.netease.sky", "com.tencent.ig", "com.pubg.", "com.garena.game", "com.galalab."};
    // files only game engines ship (Unity, Unreal, Cocos, Godot, libGDX, GameMaker, Ren'Py, LÖVE, SDL, FMOD sound, Lua game scripting, APKVision ports)
    private static final String[] GAME_LIBS = {"libunity.so", "libil2cpp.so", "libUE4.so", "libUnreal.so", "libcocos2dcpp.so",
            "libcocos2djs.so", "libcocos2dlua.so", "libcocos.so", "libgodot_android.so", "libgdx.so", "libyoyo.so", "librenpython.so",
            "libfmod.so", "libfmodex.so", "libfmodstudio.so", "libxlua.so", "libtolua.so", "libslua.so", "libSDL2.so", "libSDL3.so", "liblove.so",
            "libAPKVISION.so", "libapkvisionorg.so"};
    private static final java.util.Map<String, Boolean> guessed = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean looksLikeGame(ApplicationInfo ai) {
        if ((ai.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) return false;
        String key = ai.packageName + "|" + ai.sourceDir;  // the path changes when the app is updated
        Boolean known = guessed.get(key);
        if (known != null) return known;
        boolean r = guessGame(ai);
        guessed.put(key, r);
        return r;
    }

    private static boolean guessGame(ApplicationInfo ai) {
        String pkg = ai.packageName;
        for (String p : GAME_PKG) if (pkg.startsWith(p)) return true;
        for (String part : pkg.split("\\.")) if (part.equals("game") || part.equals("games")) return true;
        Set<String> libs = new HashSet<>(Arrays.asList(GAME_LIBS));
        if (ai.nativeLibraryDir != null) {
            String[] names = new File(ai.nativeLibraryDir).list();
            if (names != null) for (String n : names) if (libs.contains(n)) return true;
        }
        List<String> apks = new ArrayList<>();
        if (ai.sourceDir != null) apks.add(ai.sourceDir);
        if (ai.splitSourceDirs != null) apks.addAll(Arrays.asList(ai.splitSourceDirs));
        for (String apk : apks) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(apk)) {
                java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
                while (en.hasMoreElements()) {
                    String n = en.nextElement().getName();
                    if (n.startsWith("assets/bin/Data/")) return true;  // Unity's game data
                    if (n.startsWith("lib/") && libs.contains(n.substring(n.lastIndexOf('/') + 1))) return true;
                }
            } catch (Exception ignored) { }
        }
        return false;
    }

    /** The player's word over the app's own: apps moved into Android games, and games moved out to Apps. */
    static volatile Set<String> asGame = new HashSet<>(), asApp = new HashSet<>();

    /** Every launchable package with its version, to notice an app installed, updated or removed while away. */
    static String appsStamp(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<String> out = new ArrayList<>();
        for (ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String pkg = ri.activityInfo.packageName;
            long t = 0;
            try { t = pm.getPackageInfo(pkg, 0).lastUpdateTime; } catch (PackageManager.NameNotFoundException ignored) { }
            out.add(pkg + ":" + t);
        }
        java.util.Collections.sort(out);
        return String.join(",", out);
    }

    /** Launchable apps that are not games, for the "choose apps" setting: {label, package}. */
    static List<String[]> launchableApps(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<String[]> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            // emulators and other frontends (Pegasus/TianMa G, ES-DE …) never show up by themselves, but can be picked here
            if ((isGame(ai) && !hiddenApp(ai.packageName, pm)) || ai.packageName.equals(ctx.getPackageName())) continue;
            if (seen.add(ai.packageName)) out.add(new String[]{ri.loadLabel(pm).toString(), ai.packageName});
        }
        Collator col = Collator.getInstance(Locale.forLanguageTag(I18n.code()));
        out.sort((a, b) -> col.compare(a[0], b[0]));
        return out;
    }

    private static void addAndroid(Context ctx, Library lib, Set<String> shownApps, Collator col) {
        PackageManager pm = ctx.getPackageManager();
        Platform games = new Platform(), apps = new Platform();
        games.name = games.system = "ANDROID";
        apps.name = apps.system = "APPS";
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            String pkg = ai.packageName;
            if (pkg.equals(ctx.getPackageName()) || !seen.add(pkg)) continue;
            // moved to Android games by the player: shown there, even an emulator or frontend that is otherwise left out
            boolean moved = asGame.contains(pkg);
            boolean picked = shownApps.contains(pkg) || asApp.contains(pkg) || moved;
            // an emulator or another frontend is left out unless the player picked it for Apps or Android games
            if (hiddenApp(pkg, pm) && !picked) continue;
            Platform target = moved ? games : picked && hiddenApp(pkg, pm) ? apps : isGame(ai) ? games : picked ? apps : null;
            if (target == null) continue;
            Game g = new Game();
            g.pkg = pkg;
            g.file = pkg;
            g.title = ri.loadLabel(pm).toString();
            g.platform = target;
            target.games.add(g);
        }
        for (Platform p : new Platform[]{games, apps}) {
            p.games.sort((a, b) -> col.compare(a.title, b.title));
            if (!p.games.isEmpty()) lib.platforms.add(p);
        }
        // shortcuts other apps pinned here (Winlator, DroidDeck…), newest first; only while this is the home screen
        Platform cuts = new Platform();
        cuts.name = cuts.system = "SHORTCUTS";
        for (android.content.pm.ShortcutInfo s : Shortcuts.pinned(ctx)) {
            Game g = new Game();
            g.pkg = s.getPackage();
            g.file = s.getPackage() + "/" + s.getId();
            CharSequence label = s.getShortLabel() != null ? s.getShortLabel() : s.getLongLabel();
            g.title = label != null ? label.toString() : s.getId();
            g.platform = cuts;
            cuts.games.add(g);
        }
        for (String[] f : Shortcuts.own(ctx)) {
            Game g = new Game();
            g.pkg = f[1];
            g.file = f[1] + "/" + Shortcuts.OWN + f[0];
            g.title = f[2];
            g.platform = cuts;
            cuts.games.add(g);
        }
        if (!cuts.games.isEmpty()) lib.platforms.add(cuts);
    }

    /** Display order: by system, Pegasus collections next to the system they belong to. */
    private static int order(Platform p) {
        String sys = p.system.isEmpty() ? systemForFolder(p.name.split(" ")[0]) : p.system;
        for (int i = 0; i < SYSTEMS.length; i++) if (SYSTEMS[i][0].equals(sys)) return i;
        return SYSTEMS.length;
    }

    /** Set while a game runs: a scan under way waits, so it does not compete with the emulator for the card. */
    static volatile boolean paused;

    /** How far the scan has got, for the loading screen: the folder being read ("" once sorting) and the games found so far. */
    static volatile String scanFolder;
    static volatile int scanGames;
    private static volatile String primaryPath;

    private void scan(File dir, String hint, Map<String, Platform> raw, Set<String> seen, int depth) {
        while (paused) {
            try { Thread.sleep(500); } catch (InterruptedException e) { return; }
        }
        scanFolder = dir.getName();
        String canon;
        try { canon = dir.getCanonicalPath(); } catch (IOException e) { canon = dir.getAbsolutePath(); }
        if (!seen.add(canon)) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;

        File meta = new File(dir, "metadata.pegasus.txt");
        if (meta.isFile()) {
            try {
                Platform p = parsePegasus(meta);
                p.system = hint != null ? hint : systemFromGames(p);
                for (Game g : p.games) {
                    place(g, dir);
                    useExistingFile(g, dir);
                }
                p.games.removeIf(g -> g.file == null || !g.path.isFile());
                // games copied in later without a metadata entry still show up
                Set<String> listed = new HashSet<>(p.listedFiles);
                for (Game g : p.games) listed.add(g.file);   // incl. an "x.cci" entry found as "x.zcci"
                List<Game> extra = new ArrayList<>();
                for (File f : fs) {
                    String n = f.getName();
                    if (f.isDirectory() || n.startsWith(".") || listed.contains(n)) continue;
                    if (systemForFile(extension(n), p.system.isEmpty() ? hint : p.system) == null) continue;
                    Game g = new Game();
                    g.file = n;
                    g.title = n.substring(0, n.length() - extension(n).length() - (extension(n).isEmpty() ? 0 : 1));
                    g.platform = p;
                    peanuts(g);
                    g.scanned = true;
                    place(g, dir);
                    extra.add(g);
                }
                if (!extra.isEmpty()) {
                    applyGamelists(dir, extra);
                    p.games.addAll(extra);
                }
                // a collection named in words ("光枪街机", "PICO-8") whose files say nothing: the system from its name, set
                // only now so it adds no stray archives above, and an emulator to start with when the metadata has none
                if (p.system.isEmpty()) p.system = systemByName(p.name);
                if ((p.launch == null || p.launch.isEmpty()) && !p.system.isEmpty()) p.launch = defaultLaunch(p.system);
                if (!p.games.isEmpty()) platforms.add(p);
            } catch (IOException ignored) {
            }
            return;
        }

        List<Game> here = new ArrayList<>();
        for (File f : fs) {
            String n = f.getName();
            if (n.startsWith(".")) continue;
            if (f.isDirectory()) {
                if (depth < 3 && !SKIP_DIRS.contains(n.toLowerCase(Locale.ROOT))) {
                    String sub = systemForFolder(n);
                    scan(f, sub != null ? sub : hint, raw, seen, depth + 1);
                }
                continue;
            }
            String sys = systemOf(f, extension(n), hint);
            if (sys == null) continue;
            String page = sys.equals("NES") && diskFolder(dir) ? "FDS" : sys;
            Platform p = raw.get(page);
            if (p == null) {
                p = new Platform();
                p.name = page;
                if (!page.equals(sys)) p.sortBy = "~";   // right after the NES
                p.system = sys;
                p.scanned = true;
                p.launch = defaultLaunch(sys);
                raw.put(page, p);
            }
            Game g = new Game();
            g.file = n;
            g.title = n.substring(0, n.length() - extension(n).length() - (extension(n).isEmpty() ? 0 : 1));
            // an unpacked Xbox 360 game starts from default.xex in a folder named after the game
            if (g.title.equalsIgnoreCase("default") && "xex".equals(extension(n)) && systemForFolder(dir.getName()) == null) g.title = dir.getName();
            g.platform = p;
            peanuts(g);
            g.scanned = true;
            place(g, dir);
            p.games.add(g);
            here.add(g);
        }
        applyGamelists(dir, here);
    }

    /** A Famicom Disk System folder, or a folder per game inside one. */
    private static boolean diskFolder(File dir) {
        File up = dir.getParentFile();
        return "fds".equals(artByName(dir.getName())) || up != null && "fds".equals(artByName(up.getName()));
    }

    /**
     * A Pegasus "files:" list may name the same game in several formats ("x.iso" and "x.cso") of which only one was
     * copied: the first file that exists is used, and listed files that are not there are no extra discs.
     */
    private static void useExistingFile(Game g, File dir) {
        if (g.file != null && !g.path.isFile()) {
            // a 3DS game compressed by Azahar after the pack was made: "x.cci" is now "x.zcci", same game
            String ext = extension(g.file);
            if (ext.equals("cci") || ext.equals("cxi") || ext.equals("cia") || ext.equals("3dsx")) {
                String z = g.file.substring(0, g.file.length() - ext.length()) + "z" + ext;
                if (new File(dir, z).isFile()) {
                    g.file = z;
                    g.path = new File(dir, z);
                }
            }
        }
        if (g.file == null || g.discs.isEmpty()) return;
        g.discs.removeIf(d -> !new File(dir, d).isFile());
        if (g.path.isFile() || g.discs.isEmpty()) return;
        g.file = g.discs.remove(0);
        g.path = new File(dir, g.file);
    }

    /** "./x.png" as gamelist.xml writes it, without the "./" (no regular expression: this runs for every picture). */
    private static String dotSlash(String s) { return s.startsWith("./") ? s.substring(2) : s; }

    /** Ties a game to the folder it lives in (for relative paths and content URIs). */
    private static void place(Game g, File dir) {
        g.dir = dir;
        if (g.file != null) g.path = new File(dir, g.file);
        scanGames++;
        String prim = primaryPath != null ? primaryPath : Environment.getExternalStorageDirectory().getAbsolutePath();
        String abs = dir.getAbsolutePath();
        if (abs.startsWith(prim + "/") || abs.equals(prim)) {
            g.volumeId = "primary";
            g.relDir = abs.length() > prim.length() ? abs.substring(prim.length() + 1) : "";
        } else if (abs.startsWith("/storage/")) {
            String rest = abs.substring(9);
            int s = rest.indexOf('/');
            g.volumeId = s < 0 ? rest : rest.substring(0, s);
            g.relDir = s < 0 ? "" : rest.substring(s + 1);
        }
    }

    private static String systemFromGames(Platform p) {
        for (Game g : p.games) {
            if (g.file == null) continue;
            String s = systemForFile(extension(g.file), null);
            if (s != null) return s;
        }
        return "";
    }

    // ---- Pegasus metadata ----

    static Platform parsePegasus(File meta) throws IOException {
        List<String[]> pairs = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(meta), StandardCharsets.UTF_8))) {
            String line, key = null;
            StringBuilder val = new StringBuilder();
            boolean first = true;
            while ((line = r.readLine()) != null) {
                if (first) {
                    if (line.startsWith("﻿")) line = line.substring(1);
                    first = false;
                }
                if (line.startsWith("#")) continue;
                if (!line.isEmpty() && Character.isWhitespace(line.charAt(0))) {
                    String t = line.trim();
                    if (key != null && !t.isEmpty()) {
                        if (val.length() > 0) val.append('\n');
                        val.append(t.equals(".") ? "" : t);
                    }
                    continue;
                }
                if (key != null) {
                    pairs.add(new String[]{key, val.toString()});
                    key = null;
                }
                int c = line.indexOf(':');
                if (line.trim().isEmpty() || c < 0) continue;
                key = line.substring(0, c).trim().toLowerCase(Locale.ROOT);
                val.setLength(0);
                val.append(line.substring(c + 1).trim());
            }
            if (key != null) pairs.add(new String[]{key, val.toString()});
        }

        Platform p = new Platform();
        p.name = meta.getParentFile().getName();
        boolean named = false;
        Game g = null;
        for (String[] kv : pairs) {
            String k = kv[0], v = kv[1];
            switch (k) {
                case "collection":
                    if (g == null && !named) { p.name = v; named = true; }
                    break;
                case "game":
                    g = new Game();
                    g.title = v;
                    g.platform = p;
                    p.games.add(g);
                    break;
                case "file":
                case "files":
                    for (String f : v.split("\n")) if (!f.trim().isEmpty()) p.listedFiles.add(new File(f.trim()).getName());
                    if (g != null && g.file == null) {
                        String f = firstLine(v);
                        if (!f.isEmpty()) g.file = f;
                        for (String more : v.split("\n")) {
                            String m = more.trim();
                            if (!m.isEmpty() && !m.equals(f)) g.discs.add(m);
                        }
                    }
                    break;
                case "titleid":
                case "title-id":
                    if (g != null) g.titleId = v.trim().toUpperCase(Locale.ROOT);
                    break;
                case "launch":
                case "command":
                    if (g == null) p.launch = forDevice(v); else g.launch = forDevice(v);
                    break;
                case "sort-by":
                case "sort_by":
                    if (g == null) p.sortBy = v;
                    break;
                case "original":
                    if (g != null) g.original = v.trim();
                    break;
                case "genre":
                case "genres":
                    if (g != null && g.genre == null) g.genre = Genres.fromText(firstLine(v));
                    break;
                case "developer":
                case "developers":
                    if (g != null) g.developer = v;
                    break;
                case "description":
                case "summary":
                    if (g != null && (g.description.isEmpty() || k.equals("description"))) g.description = v;
                    break;
                default:
                    if (g != null && k.startsWith("assets.")) g.assets.put(k.substring(7), firstLine(v));
                    // name.en / description.en ... : used instead when the launcher runs in that language
                    else if (g != null && (k.startsWith("name.") || k.startsWith("game.") || k.startsWith("description.")) && forThisLanguage(k)) {
                        if (k.startsWith("description.")) g.description = v; else g.title = firstLine(v);
                    }
            }
        }
        return p;
    }

    /** "name.en", "description.zh-tw", "name.zh" (either Chinese) ... against the current interface language. */
    private static boolean forThisLanguage(String key) {
        String lang = key.substring(key.indexOf('.') + 1), cur = I18n.code().toLowerCase(Locale.ROOT);
        return lang.equals(cur) || cur.startsWith(lang + "-");
    }

    private static String firstLine(String v) {
        for (String s : v.split("\n")) if (!s.trim().isEmpty()) return s.trim();
        return "";
    }

    private static File findImage(File folder, String[] names) {
        File[] fs = folder.listFiles();
        if (fs == null) return null;
        for (String want : names) {
            for (File x : fs) {
                String n = x.getName();
                int d = n.lastIndexOf('.');
                if (d > 0 && n.substring(0, d).equalsIgnoreCase(want) && isImage(n)) return x;
            }
        }
        return null;
    }

    private static String[] aliases(String kind) {
        switch (kind) {
            case "box_front": return new String[]{"boxFront", "box_front", "boxart", "cover"};
            case "logo": return new String[]{"logo", "wheel", "marquee"};
            case "background": return new String[]{"background", "fanart", "screenshot"};
            default: return new String[]{kind};
        }
    }

    /** Pictures, and video snaps for the "video" kind (an image name never ends in a video extension). */
    private static boolean isImage(String n) {
        String s = n.toLowerCase(Locale.ROOT);
        return s.endsWith(".png") || s.endsWith(".jpg") || s.endsWith(".jpeg") || s.endsWith(".webp")
                || s.endsWith(".mp4") || s.endsWith(".webm") || s.endsWith(".mkv");
    }

    // ---- presentation ----

    static String platformTitle(String n) {
        switch (n.toUpperCase(Locale.ROOT)) {
            case "3DS": return I18n.t(I18n.S.T_3DS);
            case "NDS": return I18n.t(I18n.S.T_NDS);
            case "GBA": return "Game Boy Advance";
            case "GBA HACK": return I18n.t(I18n.S.T_GBA_HACK);
            case "GBA VIB": return I18n.t(I18n.S.T_GBA_VIB);
            case "GBC": return "Game Boy Color";
            case "GB": return "Game Boy";
            case "NES": return "NES / Famicom";
            case "FDS": return "Famicom Disk System";
            case "SNES": return "Super Nintendo";
            case "N64": return "Nintendo 64";
            case "NGC": case "GC": case "GAMECUBE": return "GameCube";
            case "WII": return "Wii";
            case "MD": return "Mega Drive / Genesis";
            case "PS1": return "PlayStation";
            case "PS2": return "PlayStation 2";
            case "PS3": return "PlayStation 3";
            case "PS4": return "PlayStation 4";
            case "PS5": return "PlayStation 5";
            case "PSP": return "PlayStation Portable";
            case "PSV": return "PlayStation Vita";
            case "SWITCH": return "Nintendo Switch";
            case "VB": return "Virtual Boy";
            case "SMS": return "Master System";
            case "GG": return "Game Gear";
            case "32X": return "Mega Drive 32X";
            case "SEGACD": return "Mega-CD / Sega CD";
            case "SATURN": return "Sega Saturn";
            case "DC": return "Dreamcast";
            case "NAOMI": return "NAOMI";
            case "PCE": return "PC Engine";
            case "PCECD": return "PC Engine CD";
            case "PCFX": return "PC-FX";
            case "NEOGEOCD": return "Neo Geo CD";
            case "NGPC": return "Neo Geo Pocket Color";
            case "WS": return "WonderSwan";
            case "WSC": return "WonderSwan Color";
            case "POKEMINI": return "Pokémon Mini";
            case "LYNX": return "Atari Lynx";
            case "ATARI": return "Atari 2600";
            case "GW": return "Game & Watch";
            case "3DO": return "3DO";
            case "DOS": return "DOS";
            case "ARCADE": return I18n.t(I18n.S.T_ARCADE);
            case "WIIU": return "Wii U";
            case "PICO8": return "PICO-8";
            case "J2ME": return "J2ME";
            case "EASYRPG": return "EasyRPG";
            case "ATARI5200": return "Atari 5200";
            case "ATARI7800": return "Atari 7800";
            case "SYMBIAN": return I18n.t(I18n.S.T_SYMBIAN);
            case "CPS1": return "Capcom CPS-1";
            case "CPS2": return "Capcom CPS-2";
            case "CPS3": return "Capcom CPS-3";
            case "MODEL2": return "Sega Model 2";
            case "MODEL3": return "Sega Model 3";
            case "FLASH": return "Flash";
            case "BBK": return I18n.t(I18n.S.T_BBK);
            case "DINGOO": return "Dingoo";
            case "MSX": return "MSX";
            case "OPENBOR": return "OpenBOR";
            case "PC98": return "NEC PC-98";
            case "X68000": return "Sharp X68000";
            case "AMIGA": return "Amiga";
            case "C64": return "Commodore 64";
            case "ZX": return "ZX Spectrum";
            case "SCUMMVM": return "ScummVM";
            case "NEOGEOAES": return "Neo Geo AES";
            case "COLECO": return "ColecoVision";
            case "INTELLIVISION": return "Intellivision";
            case "JAGUAR": return "Atari Jaguar";
            case "SG1000": return "Sega SG-1000";
            case UNSORTED: return I18n.t(I18n.S.T_UNSORTED);
            case "XBOX360": return "Xbox 360";
            case "XBOX": return "Xbox";
            case "ANDROID": return I18n.t(I18n.S.ANDROID_GAMES);
            case "APPS": return I18n.t(I18n.S.APPS);
            case "SHORTCUTS": return I18n.t(I18n.S.SHORTCUTS);
            default: return n;
        }
    }

    /**
     * Pictures for platforms named in words rather than by a known folder: Pegasus collections and folders such as
     * "光枪街机", "合金弹头系列" or "竖版飞机". Arcade series come before the general arcade kinds ("街霸街机" is
     * Street Fighter, not just any arcade); null when nothing matches.
     */
    static String artByName(String name) {
        if (name == null) return null;
        String k = name.toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-·.()（）\\[\\]【】]", "");
        if (k.isEmpty()) return null;
        if (has(k, "街霸", "streetfighter") || k.equals("sf") || k.startsWith("sf2") || k.startsWith("sfa")) return "sf";
        if (has(k, "合金弹头", "metalslug", "mslug")) return "mslug";
        if (has(k, "拳皇", "kingoffighters") || k.equals("kof") || k.startsWith("kof9") || k.startsWith("kof2")) return "kof";
        if (has(k, "光枪", "lightgun") || k.equals("gun") || k.startsWith("gun街机")) return "arcadegun";
        if (has(k, "飞机", "竖版", "纵版", "弹幕", "shmup", "shootemup") || k.equals("stg")) return "shmup";
        if (has(k, "塞班", "symbian", "nokiangage") || k.startsWith("ngage")) return "symbian";
        if (has(k, "步步高", "bbk")) return "bbk";
        if (has(k, "丁果", "dingoo")) return "dingoo";
        if (has(k, "j2me", "java")) return "j2me";
        if (has(k, "pico8")) return "pico8";
        if (has(k, "easyrpg", "rpgmaker")) return "easyrpg";
        if (has(k, "flash")) return "flash";
        if (has(k, "cps1", "cpsi") && !has(k, "cpsii")) return "cps1";
        if (has(k, "cps2", "cpsii") && !has(k, "cpsiii")) return "cps2";
        if (has(k, "cps3", "cpsiii")) return "cps3";
        if (has(k, "model2")) return "model2";
        if (has(k, "model3")) return "model3";
        if (has(k, "wiiu")) return "wiiu";
        if (has(k, "atari5200") || k.equals("5200")) return "atari5200";
        if (has(k, "atari7800") || k.equals("7800")) return "atari7800";
        if (has(k, "pc98")) return "pc98";
        if (has(k, "x68000", "x68k")) return "x68000";
        if (has(k, "amiga")) return "amiga";
        if (has(k, "commodore64") || k.startsWith("c64")) return "c64";
        if (has(k, "zxspectrum") || k.equals("spectrum") || k.equals("zx")) return "zx";
        if (has(k, "scumm")) return "scummvm";
        if (has(k, "neogeoaes") || k.equals("aes")) return "neogeoaes";
        if (has(k, "famicomdisk", "磁碟机", "磁碟機") || k.equals("fds")) return "fds";
        if (has(k, "colecovision") || k.equals("coleco")) return "coleco";
        if (has(k, "intellivision") || k.equals("intv")) return "intellivision";
        if (has(k, "jaguar")) return "jaguar";
        if (has(k, "sg1000")) return "sg1000";
        if (has(k, "原生", "安卓游戏") || k.equals("native") || k.startsWith("androidnative")) return "android";
        return null;
    }

    /** The system a platform named in words belongs to, as far as its name tells; "" when it does not. */
    static String systemByName(String name) {
        String k = artByName(name);
        if (k == null || k.equals("android")) return "";
        switch (k) {
            case "arcadegun": case "shmup": case "sf": case "mslug": case "kof": return "ARCADE";
            case "fds": return "NES";
            default:
                String u = k.toUpperCase(Locale.ROOT);
                for (String[] sys : SYSTEMS) if (sys[0].equals(u)) return u;
                return "";
        }
    }

    private static boolean has(String k, String... words) {
        for (String w : words) if (k.contains(w)) return true;
        return false;
    }

    static String consoleType(String n) {
        String u = n.toUpperCase(Locale.ROOT).replace(" ", "");
        if (u.startsWith("GBA")) return "gba";
        switch (u) {
            case "3DS": return "3ds";
            case "NDS": return "nds";
            case "GBC": return "gbc";
            case "GB": return "gb";
            case "NGC": case "GC": case "GAMECUBE": return "gc";
            case "WII": return "wii";
            case "XBOX360": case "X360": return "xbox360";
            case "XBOX": return "xbox";
            case "XBOXSERIES": case "XBOXSERIESX": case "XSX": return "xboxsx";
            case "ANDROID": return "android";
            case "APPS": return "apps";
            case "SHORTCUTS": return "shortcuts";
            case "NES": case "SNES": case "N64": case "MD": case "PS1": case "PS2": case "PS3": case "PS4": case "PS5":
            case "PSP": case "PSV": case "SWITCH":
                return u.toLowerCase(Locale.ROOT);
            case "VB": case "SMS": case "GG": case "32X": case "SEGACD": case "SATURN": case "DC": case "NAOMI": case "PCE":
            case "PCECD": case "PCFX": case "NEOGEOCD": case "NGPC": case "WS": case "WSC": case "POKEMINI": case "LYNX":
            case "ATARI": case "GW": case "3DO": case "DOS": case "ARCADE":
            case "WIIU": case "PICO8": case "J2ME": case "EASYRPG": case "ATARI5200": case "ATARI7800": case "SYMBIAN":
            case "CPS1": case "CPS2": case "CPS3": case "MODEL2": case "MODEL3": case "FLASH": case "BBK": case "DINGOO": case "MSX": case "OPENBOR":
            case "PC98": case "X68000": case "AMIGA": case "C64": case "ZX": case "SCUMMVM": case "NEOGEOAES": case "COLECO": case "INTELLIVISION":
            case "JAGUAR": case "SG1000":
                return u.toLowerCase(Locale.ROOT);
            default: {
                String k = artByName(n);
                if (k != null) return k;
                // "FBNeo 合集": no system of its own, but plainly an arcade set
                return has(n.toLowerCase(Locale.ROOT), "街机", "街機", "arcade", "fbneo", "fba", "mame") ? "arcade" : "generic";
            }
        }
    }

    static int platformColor(String type) {
        switch (type) {
            case "3ds": return 0xFFE8463E;
            case "nds": return 0xFF8E9EB0;
            case "gba": return 0xFF5B4BC4;
            case "gbc": return 0xFF1FA99B;
            case "gb": return 0xFF8E9A3A;
            case "nes": return 0xFFC0392B;
            case "snes": return 0xFF7D5BA6;
            case "n64": return 0xFF2E7D32;
            case "gc": return 0xFF5A4FCF;
            case "wii": return 0xFF3BA9D9;
            case "md": return 0xFF263238;
            case "ps1": return 0xFF607D8B;
            case "ps2": return 0xFF2D3C8F;
            case "ps3": return 0xFF1F2A44;
            case "wiiu": return 0xFF1E9BD7;
            case "pico8": return 0xFFE0405E;
            case "j2me": return 0xFFE07B28;
            case "easyrpg": return 0xFF3F8F5A;
            case "atari5200": return 0xFF5D4037;
            case "atari7800": return 0xFF37474F;
            case "symbian": return 0xFF2F6FB0;
            case "model2": case "model3": return 0xFF2A5DA8;
            case "cps1": return 0xFFE0861A;
            case "cps2": return 0xFF3F4BB8;
            case "cps3": return 0xFF6A3DB8;
            case "flash": return 0xFFC62828;
            case "bbk": return 0xFF1565C0;
            case "dingoo": return 0xFF455A64;
            case "msx": return 0xFF3E4A5C;
            case "openbor": return 0xFF8E3B2E;
            case "pc98": return 0xFF8A7A62;
            case "x68000": return 0xFF3F4452;
            case "amiga": return 0xFFB5523B;
            case "c64": return 0xFF8A6246;
            case "zx": return 0xFF2F7F86;
            case "scummvm": return 0xFF9A6B1F;
            case "neogeoaes": return 0xFFA67C1E;
            case "fds": return 0xFF9C2740;
            case "coleco": return 0xFF4B5A6B;
            case "intellivision": return 0xFF7A4A2A;
            case "jaguar": return 0xFFB3261E;
            case "sg1000": return 0xFF2F6DB5;
            case "arcadegun": return 0xFF6D4C41;
            case "shmup": return 0xFF3949AB;
            case "sf": return 0xFFD84315;
            case "mslug": return 0xFF6B7B3A;
            case "kof": return 0xFFB71C1C;
            case "ps4": return 0xFF1E4FA3;
            case "ps5": return 0xFF3A6FD8;
            case "psp": return 0xFF37474F;
            case "psv": return 0xFF29486B;
            case "switch": return 0xFFE4002B;
            case "vb": return 0xFFB71C1C;
            case "sms": return 0xFF1E3A8A;
            case "gg": return 0xFF374151;
            case "32x": return 0xFF4B5563;
            case "segacd": return 0xFF1F2937;
            case "saturn": return 0xFF4A4E69;
            case "dc": return 0xFFE8742E;
            case "naomi": return 0xFF0E7490;
            case "pce": return 0xFFD97706;
            case "pcecd": return 0xFFB45309;
            case "pcfx": return 0xFF6D28D9;
            case "neogeocd": return 0xFF9A3412;
            case "ngpc": return 0xFF0F766E;
            case "ws": return 0xFF64748B;
            case "wsc": return 0xFF0EA5E9;
            case "pokemini": return 0xFFE11D48;
            case "lynx": return 0xFF475569;
            case "atari": return 0xFF92400E;
            case "gw": return 0xFFCA8A04;
            case "3do": return 0xFF991B1B;
            case "dos": return 0xFF1D4ED8;
            case "arcade": return 0xFFDB2777;
            case "xbox360": return 0xFF6BB233;
            case "xbox": case "xboxsx": return 0xFF107C10;
            case "android": return 0xFF2E9E5B;
            case "apps": return 0xFF4A6FD9;
            default: return 0xFF4A90D9;
        }
    }

    // ---- emulators ----

    static final String PKG_AZAHAR_PLUS = "io.github.azaharplus.android", PKG_AZAHAR = "org.azahar_emu.azahar", PKG_AZAHAR_RF = "io.github.rfandango.azahar",
            PKG_CITRA = "org.citra.emu", PKG_CITRA_PERF = "com.antutu.ABenchMark", PKG_DRASTIC = "com.dsemu.drastic", PKG_RETROARCH = "com.retroarch.aarch64",
            PKG_ARMSX2 = "com.armsx2", PKG_AETHERSX2 = "xyz.aethersx2.android", PKG_VITA3K = "org.vita3k.emulator",
            PKG_EDEN = "dev.eden.eden_emulator", PKG_PPSSPP = "org.ppsspp.ppsspp",
            PKG_DUCKSTATION = "com.github.stenzek.duckstation", PKG_MUPEN = "org.mupen64plusae.v3.fzurita.pro",
            PKG_DOLPHIN_MMJR = "org.dolphinemu.mmjr", PKG_DOLPHIN = "org.dolphinemu.dolphinemu",
            PKG_SEEDLESS = "com.seedlessds.app", PKG_WATERMELON = "me.magnum.melondualds", PKG_MELONDS = "me.magnum.melonds";

    /**
     * SeedlessDS takes the game's path in "rom_path". It only opens games inside a folder that was added to its own
     * library, and says so in a dialog otherwise.
     */
    static final String SEEDLESS = "am start --user 0 -n com.seedlessds.app/com.seedlessds.app.emu.EmulatorActivity"
            + " -a android.intent.action.VIEW -e rom_path \"{file.path}\"";

    /**
     * melonDS and its builds (WatermelonDS, "西瓜NDS", is one under another package) start a game given by path in
     * "PATH". The activity is named in full: the builds keep melonDS's class names under their own package.
     */
    private static String melonDS(String pkg) {
        return "am start --user 0 -n " + pkg + "/me.magnum.melonds.ui.emulator.EmulatorActivity"
                + " -a me.magnum.melonds.LAUNCH_ROM -e PATH \"{file.path}\" --activity-clear-top";
    }

    // standalone emulators that take a content link get the game through RomProvider
    static final String ARMSX2 = "am start --user 0 -n com.armsx2/.MainActivity -a android.intent.action.VIEW -d {file.provider} --activity-clear-top";
    static final String AETHERSX2 = "am start --user 0 -n xyz.aethersx2.android/.EmulationActivity -a android.intent.action.MAIN -e bootPath {file.provider}";
    static final String VITA3K = "am start --user 0 -n org.vita3k.emulator/.Emulator -a android.intent.action.MAIN --esa AppStartParameters \"-r,{vita.titleid}\"";
    static final String PKG_PEANUTS = "dev.nxnative.android.peanuts";
    /** Peanuts Native: Switch games built into Android code. It takes only its own files (see {@link #peanuts}). */
    static final String PEANUTS = "am start --user 0 -n " + PKG_PEANUTS + "/" + PKG_PEANUTS + ".Launch -e game \"{file.path}\"";
    private static final Pattern TITLE_ID = Pattern.compile("\\s*\\[[0-9A-Fa-f]{16}\\]\\s*$");

    /**
     * "Name [title ID].nutshell" (written by Peanuts Native into its frontend folder for each game it has built) and
     * .nup files open only in Peanuts Native, whatever starts the other Switch games. The title ID leaves the title.
     */
    private static void peanuts(Game g) {
        String e = extension(g.file);
        if (!e.equals("nutshell") && !e.equals("nup")) return;
        g.launch = PEANUTS;
        String t = TITLE_ID.matcher(g.title).replaceFirst("");
        if (!t.isEmpty()) g.title = t;
    }

    static final String EDEN = "am start --user 0 -n dev.eden.eden_emulator/org.yuzu.yuzu_emu.activities.EmulationActivity -a android.intent.action.VIEW -d {file.provider} --activity-clear-task";
    static final String PPSSPP = "am start --user 0 -n org.ppsspp.ppsspp/.PpssppActivity -a android.intent.action.VIEW -d {file.provider} --activity-clear-task";
    static final String DUCKSTATION = "am start --user 0 -n com.github.stenzek.duckstation/.EmulationActivity -a android.intent.action.MAIN -e bootPath {file.path}";
    static final String MUPEN = "am start --user 0 -n org.mupen64plusae.v3.fzurita.pro/paulscode.android.mupen64plusae.SplashActivity -a android.intent.action.VIEW -d {file.provider}";

    /** Dolphin starts a game given by path through its main activity ("AutoStartFile"). */
    private static String dolphin(String pkg) {
        return "am start --user 0 -n " + pkg + "/org.dolphinemu.dolphinemu.ui.main.MainActivity"
                + " -a android.intent.action.VIEW --es AutoStartFile \"{file.path}\" --activity-clear-top";
    }

    private static String azahar(String pkg) {
        return "am start --user 0 -n " + pkg + "/org.citra.citra_emu.activities.EmulationActivity"
                + " --activity-clear-task --activity-clear-top -d \"{file.uri}\"";
    }

    static final String CITRA = "am start --user 0 -n org.citra.emu/org.citra.emu.ui.EmulationActivity"
            + " -a android.intent.action.VIEW -e GamePath {file.path} --activity-clear-top";
    /**
     * The same Citra MMJ build repackaged under the AnTuTu benchmark's package name, which many Android builds run
     * at full CPU/GPU clocks.
     */
    static final String CITRA_PERF = CITRA.replace("-n org.citra.emu/", "-n " + "com.antutu.ABenchMark" + "/");
    /** The DraStic build shipped for Retroid handhelds expects the path behind a "/sf" prefix. */
    static final String DRASTIC_SF = "am start --user 0 -n com.dsemu.drastic/.DraSticActivity -a android.intent.action.MAIN -e GAMEPATH \"/sf{file.path}\"";
    static final String DRASTIC = "am start --user 0 -n com.dsemu.drastic/.DraSticActivity -a android.intent.action.MAIN -e GAMEPATH \"{file.path}\"";

    /**
     * A Retroid handheld (the Duo, Pocket 5, Flip ...): its DraStic wants the "/sf" path. Other handhelds (Anbernic,
     * AYN, AYANEO) ship or install the stock DraStic, which cannot open a "/sf" path and stops at its own menu.
     */
    static boolean retroid = has(android.os.Build.MANUFACTURER) || has(android.os.Build.BRAND) || has(android.os.Build.MODEL);

    private static boolean has(String s) { return s != null && s.toLowerCase(Locale.ROOT).contains("retroid"); }

    /** Also counts a device with Retroid's own launcher installed, whatever its build calls itself. */
    static void detectDevice(Context c) {
        if (retroid) return;
        try {
            c.getPackageManager().getApplicationInfo("com.retroidpocket.gamelauncher", 0);
            retroid = true;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
    }

    /** A DraStic command as this device needs it: away from Retroid handhelds the "/sf" prefix is dropped. */
    static String forDevice(String cmd) {
        if (cmd == null || retroid || !cmd.contains("com.dsemu.drastic")) return cmd;
        return cmd.replace("\"/sf{file.path}\"", "\"{file.path}\"");
    }

    static String retroArch(String core) {
        return "am start --user 0 -n com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture"
                + " -e ROM {file.path} -e LIBRETRO /data/data/com.retroarch.aarch64/cores/" + core + "_libretro_android.so"
                + " -e CONFIGFILE /storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg";
    }

    // ---- builds of an emulator under another package name (forks, translated or modded builds) ----

    /**
     * Emulators whose builds keep the activity that starts a game, whatever their package is called: the text that
     * marks a launch command as that emulator's, and the activity a fork must have. A fork is any installed app with
     * that activity under another package, so "Azahar RF" or a DraStic with a changed package is offered like the
     * original, started the same way.
     */
    private static final String[][] FAMILIES = {
            {"org.citra.citra_emu.activities.EmulationActivity", "org.citra.citra_emu.activities.EmulationActivity"},
            {"org.citra.emu.ui.EmulationActivity", "org.citra.emu.ui.EmulationActivity"},
            {".DraSticActivity", "com.dsemu.drastic.DraSticActivity"},
            {"org.dolphinemu.dolphinemu.ui.main.MainActivity", "org.dolphinemu.dolphinemu.ui.main.MainActivity"},
            {"org.yuzu.yuzu_emu.activities.EmulationActivity", "org.yuzu.yuzu_emu.activities.EmulationActivity"},
            {".PpssppActivity", "org.ppsspp.ppsspp.PpssppActivity"},
            {"duckstation/.EmulationActivity", "com.github.stenzek.duckstation.EmulationActivity"},
            {"RetroActivityFuture", "com.retroarch.browser.retroactivity.RetroActivityFuture"},
            {"me.magnum.melonds.ui.emulator.EmulatorActivity", "me.magnum.melonds.ui.emulator.EmulatorActivity"},
            {"com.seedlessds.app.emu.EmulatorActivity", "com.seedlessds.app.emu.EmulatorActivity"},
    };
    /** What a fork is a build of, as people call it (AzaharPlus and Azahar are one family: "Azahar"). */
    private static final String[] FAMILY_NAMES = {"Azahar", "Citra MMJ", "DraStic", "Dolphin", "Eden / yuzu", "PPSSPP", "DuckStation", "RetroArch", "melonDS", "SeedlessDS"};

    /** Installed forks by family index: {package, app name}. Filled by scanForks, read from any thread. */
    private static volatile java.util.Map<Integer, List<String[]>> forks;
    private static volatile long forksAt;
    /** App names of forks and of apps chosen by hand, for the emulator's name in menus. */
    private static final java.util.Map<String, String> appNames = new java.util.concurrent.ConcurrentHashMap<>();

    private static volatile boolean forksScanning;

    /** Looks at every app on the launcher list for the activity of a known emulator under another package. */
    static synchronized void scanForks(PackageManager pm) {
        try {
            scanForksNow(pm);
        } catch (RuntimeException e) {
            // the package manager can fail (it may be restarting); keep what was known
            if (forks == null) forks = new java.util.HashMap<>();
        }
    }

    private static void scanForksNow(PackageManager pm) {
        java.util.Set<String> known = new java.util.HashSet<>();
        java.util.Collections.addAll(known, PKG_AZAHAR_PLUS, PKG_AZAHAR, PKG_CITRA, PKG_CITRA_PERF, PKG_DRASTIC, PKG_RETROARCH, PKG_ARMSX2,
                PKG_AETHERSX2, PKG_VITA3K, PKG_EDEN, PKG_PPSSPP, PKG_DUCKSTATION, PKG_MUPEN, PKG_DOLPHIN_MMJR, PKG_DOLPHIN,
                PKG_SEEDLESS, PKG_WATERMELON, PKG_MELONDS);
        java.util.Map<Integer, List<String[]>> found = new java.util.HashMap<>();
        android.content.Intent main = new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (!seen.add(pkg) || known.contains(pkg)) continue;
            // a single game wrapped in an emulator (APKVision's Celeste, Hades…) opens straight into its game: not a fork
            if (ri.activityInfo.name.startsWith("com.apkvision.")) continue;
            for (int f = 0; f < FAMILIES.length; f++) {
                try {
                    pm.getActivityInfo(new android.content.ComponentName(pkg, FAMILIES[f][1]), 0);
                } catch (PackageManager.NameNotFoundException e) {
                    continue;
                }
                String name = String.valueOf(ri.loadLabel(pm));
                appNames.put(pkg, name);
                found.computeIfAbsent(f, k -> new ArrayList<>()).add(new String[]{pkg, name});
            }
        }
        forks = found;
        forksAt = System.currentTimeMillis();
    }

    /**
     * The forks found. Only the very first call waits for a scan (onResume normally runs one in the background before);
     * after that an old result is returned at once while a fresh one is made in the background, so a menu never stalls.
     */
    private static java.util.Map<Integer, List<String[]>> forks(PackageManager pm) {
        if (forks == null) scanForks(pm);
        else if (System.currentTimeMillis() - forksAt > 60_000 && !forksScanning) {
            forksScanning = true;
            new Thread(() -> { try { scanForks(pm); } finally { forksScanning = false; } }, "forks").start();
        }
        return forks;
    }

    /** Whether the Azahar builds looked at open bundle files, by "package@install time". */
    private static final java.util.Map<String, Boolean> bundleReaders = new java.util.concurrent.ConcurrentHashMap<>();

    private static final java.util.Map<String, Boolean> bundleFiles = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * A 3DS game packed together with its update and DLC (.bcci …), which only Azahar 2127 and later can open. One that
     * took over the name of the plain game it replaced (.cci …) is told by its contents, looked up once for each file.
     */
    static boolean isBundle(Game g) {
        String e = g.path == null ? "" : g.ext();
        if (e.equals("bcci") || e.equals("bcxi") || e.equals("bcia")) return true;
        if (!e.equals("cci") && !e.equals("3ds") && !e.equals("cxi")) return false;
        String key = g.path.getPath() + "@" + g.path.length();
        Boolean known = bundleFiles.get(key);
        if (known != null) return known;
        try {
            boolean b = Icons.ctrBundle(g.path);
            bundleFiles.put(key, b);
            return b;
        } catch (IOException x) {
            return false;
        }
    }

    /**
     * Whether an Azahar build opens bundle files. Its version name is no help (a fork's is often just a commit), but
     * each build lists the file types it opens in its own code, so that is looked up, once for each installed version.
     */
    private static boolean opensBundles(PackageManager pm, String pkg) {
        try {
            android.content.pm.PackageInfo pi = pm.getPackageInfo(pkg, 0);
            String key = pkg + "@" + pi.lastUpdateTime;
            Boolean known = bundleReaders.get(key);
            if (known != null) return known;
            boolean found = false;
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(pi.applicationInfo.sourceDir)) {
                java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
                while (!found && en.hasMoreElements()) {
                    java.util.zip.ZipEntry ze = en.nextElement();
                    if (ze.getName().startsWith("classes") && ze.getName().endsWith(".dex")) found = contains(z.getInputStream(ze), "bcci");
                }
            }
            bundleReaders.put(key, found);
            return found;
        } catch (PackageManager.NameNotFoundException | IOException e) {
            return false;
        }
    }

    private static boolean contains(java.io.InputStream in, String word) throws IOException {
        byte[] w = word.getBytes(StandardCharsets.US_ASCII), b = new byte[1 << 16];
        int at = 0;
        try (java.io.InputStream s = in) {
            for (int n; (n = s.read(b)) > 0; )
                for (int i = 0; i < n; i++) {
                    if (b[i] == w[at]) { if (++at == w.length) return true; }
                    else at = b[i] == w[0] ? 1 : 0;
                }
        }
        return false;
    }

    /**
     * The command for a bundle file: the one given when its Azahar can open bundles (or when it is another kind of
     * emulator, chosen on purpose), else the same for an installed Azahar that can; null when there is none.
     */
    static String bundleCmd(String cmd, PackageManager pm) {
        String pkg = packageOf(cmd);
        if (pkg == null || family(cmd) != 0 || !installed(pm, pkg) || opensBundles(pm, pkg)) return cmd;
        List<String> others = new ArrayList<>(Arrays.asList(PKG_AZAHAR, PKG_AZAHAR_PLUS));
        List<String[]> list = forks(pm).get(0);
        if (list != null) for (String[] f : list) others.add(f[0]);
        for (String o : others) if (!o.equals(pkg) && installed(pm, o) && opensBundles(pm, o)) return azahar(o);
        return null;
    }

    /**
     * The command for an encrypted 3DS file: Azahar and Azahar RF refuse those, AzaharPlus opens them. So a pack whose
     * list names one of the two starts its encrypted games in AzaharPlus when that is installed. Anything else is kept:
     * another build keeps its saves elsewhere, so it is only used where the game would not open at all.
     */
    static String encryptedCmd(Game g, String cmd, PackageManager pm) {
        String pkg = packageOf(cmd);
        if (!PKG_AZAHAR.equals(pkg) && !PKG_AZAHAR_RF.equals(pkg)) return cmd;
        if (!installed(pm, PKG_AZAHAR_PLUS) || !encrypted(g)) return cmd;
        return azahar(PKG_AZAHAR_PLUS);
    }

    private static final java.util.Map<String, Boolean> encryptedFiles = new java.util.concurrent.ConcurrentHashMap<>();

    /** Whether a cartridge image (.cci, .3ds, .cxi) is encrypted; looked up once for each file. */
    private static boolean encrypted(Game g) {
        String e = g.path == null ? "" : g.ext();
        if (!e.equals("cci") && !e.equals("3ds") && !e.equals("cxi")) return false;
        Boolean known = encryptedFiles.get(g.path.getPath());
        if (known != null) return known;
        try {
            boolean enc = Icons.ctrEncrypted(g.path);
            encryptedFiles.put(g.path.getPath(), enc);
            return enc;
        } catch (IOException x) {
            return false;
        }
    }

    private static int family(String cmd) {
        for (int f = 0; f < FAMILIES.length; f++) if (cmd.contains(FAMILIES[f][0])) return f;
        return -1;
    }

    /** The same launch, started from another package: the activity given in full, the RetroArch folders moved along. */
    static String retarget(String cmd, String from, String to) {
        return cmd.replace("-n " + from + "/.", "-n " + to + "/" + from + ".")
                .replace("-n " + from + "/", "-n " + to + "/")
                .replace("/data/data/" + from + "/", "/data/data/" + to + "/")
                .replace("Android/data/" + from + "/", "Android/data/" + to + "/");
    }

    /** Forks of the emulators known for this system, as menu rows: {label, command}. */
    private static List<String[]> forkOptions(String system, PackageManager pm) {
        List<String[]> out = new ArrayList<>();
        java.util.Set<String> done = new java.util.HashSet<>();
        java.util.Map<Integer, List<String[]>> fs = forks(pm);
        for (String[] o : allOptions(system)) {
            int f = family(o[1]);
            List<String[]> list = f < 0 ? null : fs.get(f);
            if (list == null) continue;
            for (String[] fork : list) {
                String cmd = retarget(o[1], o[2], fork[0]);
                // the family's name, keeping a variant in brackets ("DraStic (plain path)")
                int br = o[0].indexOf(" (");
                String of = o[0].contains("·") ? o[0] : FAMILY_NAMES[f] + (br > 0 ? o[0].substring(br) : "");
                if (done.add(cmd)) out.add(new String[]{fork[1] + "  ·  " + I18n.f(I18n.S.EMU_FORK_OF, of), cmd});
            }
        }
        return out;
    }

    /**
     * When the emulator a command names is not installed but a fork of it is, the same command for the fork (the first
     * one found); otherwise null. So a DraStic installed under another package name just works.
     */
    static String installedFork(String cmd, PackageManager pm) {
        String pkg = packageOf(cmd);
        int f = cmd == null ? -1 : family(cmd);
        if (pkg == null || f < 0) return null;
        List<String[]> list = forks(pm).get(f);
        if (list != null) for (String[] fork : list) if (installed(pm, fork[0])) return retarget(cmd, pkg, fork[0]);
        return null;
    }

    /** Remembers the name of an app chosen by hand as an emulator, for menus. */
    static void nameApp(String pkg, String name) { appNames.put(pkg, name); }

    /** One of the emulators the launcher knows by package; those keep their own labels ("RetroArch · mgba"). */
    static boolean knownPackage(String pkg) {
        return java.util.Arrays.asList(PKG_AZAHAR_PLUS, PKG_AZAHAR, PKG_CITRA, PKG_CITRA_PERF, PKG_DRASTIC, PKG_RETROARCH,
                PKG_ARMSX2, PKG_AETHERSX2, PKG_VITA3K, PKG_EDEN, PKG_PPSSPP, PKG_DUCKSTATION, PKG_MUPEN, PKG_DOLPHIN_MMJR,
                PKG_DOLPHIN, PKG_SEEDLESS, PKG_WATERMELON, PKG_MELONDS).contains(pkg);
    }

    /** A launcher app's name, or null when it is not one we have seen. */
    static String appName(String pkg) { return pkg == null ? null : appNames.get(pkg); }

    /** The ways a hand-picked app can be started, as {label, command with PKG and ACTIVITY to fill in}. */
    static List<String[]> startStyles() {
        List<String[]> s = new ArrayList<>();
        s.add(new String[]{"Azahar / AzaharPlus", azahar("PKG")});
        s.add(new String[]{"Citra MMJ", retarget(CITRA, PKG_CITRA, "PKG")});
        if (retroid) {
            s.add(new String[]{"DraStic", retarget(DRASTIC_SF, PKG_DRASTIC, "PKG")});
            s.add(new String[]{"DraStic (plain path)", retarget(DRASTIC, PKG_DRASTIC, "PKG")});
        } else {
            s.add(new String[]{"DraStic", retarget(DRASTIC, PKG_DRASTIC, "PKG")});
        }
        s.add(new String[]{"Dolphin", dolphin("PKG")});
        s.add(new String[]{"PPSSPP", retarget(PPSSPP, PKG_PPSSPP, "PKG")});
        s.add(new String[]{"Eden / yuzu", retarget(EDEN, PKG_EDEN, "PKG")});
        s.add(new String[]{"DuckStation", retarget(DUCKSTATION, PKG_DUCKSTATION, "PKG")});
        s.add(new String[]{"melonDS / WatermelonDS", melonDS("PKG")});
        s.add(new String[]{"SeedlessDS", retarget(SEEDLESS, PKG_SEEDLESS, "PKG")});
        // anything else: hand the game file to the app's own start screen, the way a file manager opens it
        s.add(new String[]{"", "am start --user 0 -n PKG/ACTIVITY -a android.intent.action.VIEW -d {file.provider}"});
        return s;
    }

    static String defaultLaunch(String system) {
        List<String[]> o = allOptions(system);
        return o.isEmpty() ? "" : o.get(0)[1];
    }

    /**
     * More standalone emulators, offered for a system when installed: {system, label, launch command, package}. The
     * packages, activities and intents come from ES-DE's Android find rules and systems (MIT licence), turned into
     * launch lines; an emulator that ships as a free and a paid build has a row for each. Like the ones above, they
     * stay out of Apps unless the player picks them there.
     */
    private static final String[][] MORE = {
            {"XBOX", "X1 BOX", "am start --user 0 -n com.izzy2lost.x1box/.LauncherActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.izzy2lost.x1box"},
            {"XBOX", "hakuX", "am start --user 0 -n com.rfandango.haku_x/.LauncherActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.rfandango.haku_x"},
            {"XBOX", "Xenra", "am start --user 0 -n Ali.Xanite.green/Ali.Xanite.LauncherActivity -d \"{file.uri}\"", "Ali.Xanite.green"},
            {"XBOX", "Xenra", "am start --user 0 -n Ali.Xanite/Ali.Xanite.LauncherActivity -d \"{file.uri}\"", "Ali.Xanite"},
            {"XBOX360", "aX360e", "am start --user 0 -n aenu.ax360e/aenu.ax360e.EmulatorActivity -a aenu.intent.action.AX360E -e game_uri \"{file.uri}\"", "aenu.ax360e"},
            {"XBOX360", "aX360e", "am start --user 0 -n aenu.ax360e.free/aenu.ax360e.EmulatorActivity -a aenu.intent.action.AX360E -e game_uri \"{file.uri}\"", "aenu.ax360e.free"},
            {"XBOX360", "XenDroid", "am start --user 0 -n xendroid.compose/.EmulatorHostActivity -d \"{file.uri}\"", "xendroid.compose"},
            {"XBOX360", "Xenra", "am start --user 0 -n Ali.Xanite.green/Ali.Xanite.LauncherActivity -d \"{file.uri}\"", "Ali.Xanite.green"},
            {"XBOX360", "Xenra", "am start --user 0 -n Ali.Xanite/Ali.Xanite.LauncherActivity -d \"{file.uri}\"", "Ali.Xanite"},
            // the current MAME4droid looks for a set's other files (BIOS, parents) beside the game
            {"ARCADE", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -e cli_params \"-rompath '{file.dir}'\" -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"CPS1", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -e cli_params \"-rompath '{file.dir}'\" -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"CPS2", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -e cli_params \"-rompath '{file.dir}'\" -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"CPS3", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -e cli_params \"-rompath '{file.dir}'\" -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"MODEL2", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -e cli_params \"-rompath '{file.dir}'\" -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"MODEL3", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -e cli_params \"-rompath '{file.dir}'\" -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"3DO", "Real3DOPlayer", "am start --user 0 -n ru.vastness.altmer.real3doplayer/.EmulatorActivity -d \"{file.uri}\"", "ru.vastness.altmer.real3doplayer"},
            {"ARCADE", "MAME4droid", "am start --user 0 -n com.seleuco.mame4droid/.MAME4droid -a android.intent.action.VIEW -d \"{file.provider}\"", "com.seleuco.mame4droid"},
            {"ARCADE", "SUPER3", "am start --user 0 -n com.izzy2lost.super3/com.izzy2lost.super3.MainActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.izzy2lost.super3"},
            {"CPS1", "MAME4droid", "am start --user 0 -n com.seleuco.mame4droid/.MAME4droid -a android.intent.action.VIEW -d \"{file.provider}\"", "com.seleuco.mame4droid"},
            {"CPS2", "MAME4droid", "am start --user 0 -n com.seleuco.mame4droid/.MAME4droid -a android.intent.action.VIEW -d \"{file.provider}\"", "com.seleuco.mame4droid"},
            {"CPS3", "MAME4droid", "am start --user 0 -n com.seleuco.mame4droid/.MAME4droid -a android.intent.action.VIEW -d \"{file.provider}\"", "com.seleuco.mame4droid"},
            {"FLASH", "Ruffle", "am start --user 0 -n rs.ruffle/.PlayerActivity -a android.intent.action.VIEW -d \"{file.provider}\"", "rs.ruffle"},
            {"FLASH", "SWF Player", "am start --user 0 -n com.issess.flashplayerpro/com.issess.flashplayer.player.FlashPlayerActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.issess.flashplayerpro"},
            {"FLASH", "SWF Player", "am start --user 0 -n com.issess.flashplayer/.player.FlashPlayerActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.issess.flashplayer"},
            {"GW", "MAME4droid 2024", "am start --user 0 -n com.seleuco.mame4d2024/com.seleuco.mame4droid.MAME4droid -a android.intent.action.VIEW -d \"{file.provider}\"", "com.seleuco.mame4d2024"},
            {"GG", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscpro/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscpro"},
            {"GG", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscbasic/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscbasic"},
            {"GG", "MasterGear", "am start --user 0 -n com.fms.mg/com.fms.emulib.TVActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fms.mg"},
            {"GB", "SkyEmu", "am start --user 0 -n com.sky.SkyEmu/.EnhancedNativeActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.sky.SkyEmu"},
            {"GB", "My OldBoy!", "am start --user 0 -n com.fastemulator.gbc/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fastemulator.gbc"},
            {"GB", "Linkboy", "am start --user 0 -n com.pixelrespawn.linkboy/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.pixelrespawn.linkboy"},
            {"GB", "Pizza Boy GBC", "am start --user 0 -n it.dbtecno.pizzaboypro/it.dbtecno.pizzaboypro.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboypro"},
            {"GB", "Pizza Boy GBC", "am start --user 0 -n it.dbtecno.pizzaboy/it.dbtecno.pizzaboy.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboy"},
            {"GBA", "NooDS", "am start --user 0 -n com.hydra.noods/.FileBrowser --activity-clear-task --activity-clear-top -e LaunchPath \"{file.path}\"", "com.hydra.noods"},
            {"GBA", "SkyEmu", "am start --user 0 -n com.sky.SkyEmu/.EnhancedNativeActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.sky.SkyEmu"},
            {"GBA", "My Boy!", "am start --user 0 -n com.fastemulator.gba/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fastemulator.gba"},
            {"GBA", "Linkboy", "am start --user 0 -n com.pixelrespawn.linkboy/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.pixelrespawn.linkboy"},
            {"GBA", "Pizza Boy GBA", "am start --user 0 -n it.dbtecno.pizzaboygbapro/it.dbtecno.pizzaboygbapro.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboygbapro"},
            {"GBA", "Pizza Boy GBA", "am start --user 0 -n it.dbtecno.pizzaboygba/it.dbtecno.pizzaboygba.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboygba"},
            {"GBC", "SkyEmu", "am start --user 0 -n com.sky.SkyEmu/.EnhancedNativeActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.sky.SkyEmu"},
            {"GBC", "My OldBoy!", "am start --user 0 -n com.fastemulator.gbc/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fastemulator.gbc"},
            {"GBC", "Linkboy", "am start --user 0 -n com.pixelrespawn.linkboy/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.pixelrespawn.linkboy"},
            {"GBC", "Pizza Boy GBC", "am start --user 0 -n it.dbtecno.pizzaboypro/it.dbtecno.pizzaboypro.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboypro"},
            {"GBC", "Pizza Boy GBC", "am start --user 0 -n it.dbtecno.pizzaboy/it.dbtecno.pizzaboy.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboy"},
            {"NGC", "Dolphin MMJR", "am start --user 0 -n org.mm.jr/org.dolphinemu.dolphinemu.ui.main.MainActivity -a android.intent.action.VIEW -e AutoStartFile \"{file.uri}\"", "org.mm.jr"},
            {"MD", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscpro/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscpro"},
            {"MD", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscbasic/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscbasic"},
            {"J2ME", "J2ME Loader", "am start --user 0 -n ru.playsoftware.j2meloader/.MainActivity --activity-clear-task --activity-clear-top -d \"{file.provider}\"", "ru.playsoftware.j2meloader"},
            {"J2ME", "JL-Mod", "am start --user 0 -n ru.woesss.j2meloader/ru.playsoftware.j2meloader.MainActivity --activity-clear-task --activity-clear-top -d \"{file.provider}\"", "ru.woesss.j2meloader"},
            {"SMS", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscpro/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscpro"},
            {"SMS", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscbasic/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscbasic"},
            {"SMS", "MasterGear", "am start --user 0 -n com.fms.mg/com.fms.emulib.TVActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fms.mg"},
            {"SEGACD", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscpro/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscpro"},
            {"SEGACD", "Pizza Boy SC", "am start --user 0 -n it.dbtecno.pizzaboyscbasic/.MainActivity --activity-clear-task --activity-clear-top -e rom_uri \"{file.uri}\"", "it.dbtecno.pizzaboyscbasic"},
            {"MODEL3", "SUPER3", "am start --user 0 -n com.izzy2lost.super3/com.izzy2lost.super3.MainActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.izzy2lost.super3"},
            {"MSX", "fMSX", "am start --user 0 -n com.fms.fmsx.deluxe/com.fms.emulib.TVActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fms.fmsx.deluxe"},
            {"MSX", "fMSX", "am start --user 0 -n com.fms.fmsx/com.fms.emulib.TVActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fms.fmsx"},
            {"3DS", "Panda3DS", "am start --user 0 -n com.panda3ds.pandroid/.app.MainActivity -d \"{file.provider}\"", "com.panda3ds.pandroid"},
            {"N64", "Mupen64Plus AE", "am start --user 0 -n org.mupen64plusae.v3.alpha/paulscode.android.mupen64plusae.SplashActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "org.mupen64plusae.v3.alpha"},
            {"NDS", "melonDS Nightly", "am start --user 0 -n me.magnum.melonds.nightly/me.magnum.melonds.ui.emulator.EmulatorActivity -a me.magnum.melonds.nightly.LAUNCH_ROM -e uri \"{file.uri}\"", "me.magnum.melonds.nightly"},
            {"NDS", "NooDS", "am start --user 0 -n com.hydra.noods/.FileBrowser --activity-clear-task --activity-clear-top -e LaunchPath \"{file.path}\"", "com.hydra.noods"},
            {"NDS", "SkyEmu", "am start --user 0 -n com.sky.SkyEmu/.EnhancedNativeActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.sky.SkyEmu"},
            {"NES", "iNES", "am start --user 0 -n com.fms.ines.free/com.fms.emulib.TVActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.uri}\"", "com.fms.ines.free"},
            {"NES", "Nesoid", "am start --user 0 -n com.androidemu.nes/.EmulatorActivity -a android.intent.action.VIEW -d \"{file.path}\"", "com.androidemu.nes"},
            {"SYMBIAN", "EKA2L1", "am start --user 0 -n com.github.eka2l1/.emu.EmulatorActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.github.eka2l1"},
            {"OPENBOR", "OpenBOR", "am start --user 0 -n org.openbor.engine/.GameActivity -a android.intent.action.MAIN", "org.openbor.engine"},
            {"PICO8", "PICO-8", "am start --user 0 -n io.wip.pico8/com.godot.game.GodotAppLauncher -d \"{file.uri}\"", "io.wip.pico8"},
            {"PICO8", "Pixl8", "am start --user 0 -n be.codedreams.pixl8/.MainActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "be.codedreams.pixl8"},
            {"PICO8", "Infinity", "am start --user 0 -n me.dt2dev.infinity/.SchemeActivity -a android.intent.action.VIEW -d \"{file.provider}\"", "me.dt2dev.infinity"},
            {"PS2", "NetherSX2-Turnip", "am start --user 0 -n xyz.aethersx2.tturnip/xyz.aethersx2.android.EmulationActivity --activity-clear-task --activity-clear-top -a android.intent.action.MAIN -e bootPath \"{file.uri}\"", "xyz.aethersx2.tturnip"},
            {"PS2", "NetherSX2-Turnip Classic", "am start --user 0 -n xyz.aethersx2.cturnip/xyz.aethersx2.android.EmulationActivity --activity-clear-task --activity-clear-top -a android.intent.action.MAIN -e bootPath \"{file.uri}\"", "xyz.aethersx2.cturnip"},
            {"PS2", "EmuCoreX", "am start --user 0 -n com.sbro.emucorex/.MainActivity --activity-clear-task -a android.intent.action.VIEW -d \"{file.uri}\"", "com.sbro.emucorex"},
            {"PS2", "Play!", "am start --user 0 -n com.virtualapplications.play/.MainActivity -a android.intent.action.VIEW -d \"{file.uri}\"", "com.virtualapplications.play"},
            {"PS3", "aPS3e (ISO)", "am start --user 0 -n aenu.aps3e.premium/aenu.aps3e.EmulatorActivity -a aenu.intent.action.APS3E -e iso_uri \"{file.uri}\"", "aenu.aps3e.premium"},
            {"PS3", "aPS3e (ISO)", "am start --user 0 -n aenu.aps3e/aenu.aps3e.EmulatorActivity -a aenu.intent.action.APS3E -e iso_uri \"{file.uri}\"", "aenu.aps3e"},
            {"PS3", "aPS3e (folder)", "am start --user 0 -n aenu.aps3e.premium/aenu.aps3e.EmulatorActivity -a aenu.intent.action.APS3E -e game_dir \"{file.path}\"", "aenu.aps3e.premium"},
            {"PS3", "aPS3e (folder)", "am start --user 0 -n aenu.aps3e/aenu.aps3e.EmulatorActivity -a aenu.intent.action.APS3E -e game_dir \"{file.path}\"", "aenu.aps3e"},
            {"PS3", "ARMSX3", "am start --user 0 -n com.armsx3/com.armsx2.Main -e path \"{file.path}\"", "com.armsx3"},
            {"PS3", "EmuCoreC", "am start --user 0 -n com.sbro.emucorec/.core.ps3.Emulator -e gamePath \"{file.path}\"", "com.sbro.emucorec"},
            {"PS1", "ARMSX1", "am start --user 0 -n com.nanodata.armsx/com.armsx2.Main -d \"{file.uri}\"", "com.nanodata.armsx"},
            {"PS1", "ePSXe", "am start --user 0 -n com.epsxe.ePSXe/.ePSXe -a android.intent.action.MAIN -e com.epsxe.ePSXe.isoName \"{file.path}\"", "com.epsxe.ePSXe"},
            {"PS1", "FPseNG", "am start --user 0 -n com.emulator.fpse64/.Main -a android.intent.action.VIEW -d \"{file.provider}\"", "com.emulator.fpse64"},
            {"PS1", "FPse", "am start --user 0 -n com.emulator.fpse/.Main -a android.intent.action.VIEW -d \"{file.provider}\"", "com.emulator.fpse"},
            {"SWITCH", "Eden Nightly", "am start --user 0 -n dev.eden.eden_emulator.nightly/org.yuzu.yuzu_emu.activities.EmulationActivity -a android.nfc.action.TECH_DISCOVERED -d \"{file.provider}\"", "dev.eden.eden_emulator.nightly"},
            {"SWITCH", "Eden Nightly", "am start --user 0 -n dev.legacy.eden_emulator.nightly/org.yuzu.yuzu_emu.activities.EmulationActivity -a android.nfc.action.TECH_DISCOVERED -d \"{file.provider}\"", "dev.legacy.eden_emulator.nightly"},
            {"SWITCH", "Kenji-NX", "am start --user 0 -n org.kenjinx.android/.MainActivity -a org.kenjinx.android.LAUNCH_GAME -e bootPath \"{file.uri}\"", "org.kenjinx.android"},
            {"SATURN", "Yaba Sanshiro 2 Pro", "am start --user 0 -n org.devmiyax.yabasanshioro2.pro/org.uoyabause.android.Yabause -a android.intent.action.VIEW -e org.uoyabause.android.FileNameEx \"{file.path}\"", "org.devmiyax.yabasanshioro2.pro"},
            {"SATURN", "Yaba Sanshiro 2", "am start --user 0 -n org.devmiyax.yabasanshioro2/org.uoyabause.android.Yabause -a android.intent.action.VIEW -e org.uoyabause.android.FileNameEx \"{file.path}\"", "org.devmiyax.yabasanshioro2"},
            {"VB", "Virtual Virtual Boy", "am start --user 0 -n com.simongellis.vvb/.MainActivity --activity-clear-task --activity-clear-top -a android.intent.action.VIEW -d \"{file.provider}\"", "com.simongellis.vvb"},
            {"WII", "Dolphin MMJR", "am start --user 0 -n org.mm.jr/org.dolphinemu.dolphinemu.ui.main.MainActivity -a android.intent.action.VIEW -e AutoStartFile \"{file.uri}\"", "org.mm.jr"},
            {"WIIU", "Cemu", "am start --user 0 -n info.cemu.cemu/info.cemu.cemu.emulation.EmulationActivity -d \"{file.uri}\"", "info.cemu.cemu"},
            {"WIIU", "Cemu", "am start --user 0 -n info.cemu.Cemu/info.cemu.Cemu.emulation.EmulationActivity -d \"{file.uri}\"", "info.cemu.Cemu"},
    };
    private static final Set<String> MORE_PKGS = new HashSet<>();
    static { for (String[] m : MORE) MORE_PKGS.add(m[3]); }

    /** Every emulator we know how to start for a system, preferred first: {label, launch command, package}. */
    private static List<String[]> allOptions(String system) {
        List<String[]> o = new ArrayList<>();
        switch (system) {
            case "3DS":
                o.add(new String[]{"AzaharPlus", azahar(PKG_AZAHAR_PLUS), PKG_AZAHAR_PLUS});
                o.add(new String[]{"Azahar", azahar(PKG_AZAHAR), PKG_AZAHAR});
                o.add(new String[]{"Citra MMJ", CITRA, PKG_CITRA});
                o.add(new String[]{"Citra MMJ (" + I18n.t(I18n.S.PERF_MODE) + ")", CITRA_PERF, PKG_CITRA_PERF});
                break;
            case "NDS":
                if (retroid) {
                    o.add(new String[]{"DraStic", DRASTIC_SF, PKG_DRASTIC});
                    o.add(new String[]{"DraStic (plain path)", DRASTIC, PKG_DRASTIC});
                } else {
                    o.add(new String[]{"DraStic", DRASTIC, PKG_DRASTIC});
                }
                o.add(new String[]{"SeedlessDS", SEEDLESS, PKG_SEEDLESS});
                o.add(new String[]{"WatermelonDS", melonDS(PKG_WATERMELON), PKG_WATERMELON});
                o.add(new String[]{"melonDS", melonDS(PKG_MELONDS), PKG_MELONDS});
                o.add(new String[]{"RetroArch · melonDS DS", retroArch("melondsds"), PKG_RETROARCH});
                break;
            case "GB":
            case "GBC":
                o.add(new String[]{"RetroArch · Gambatte", retroArch("gambatte"), PKG_RETROARCH});
                o.add(new String[]{"RetroArch · mGBA", retroArch("mgba"), PKG_RETROARCH});
                ex(o, "GBC.emu", "com.explusalpha.GbcEmu");
                break;
            case "GBA":
                o.add(new String[]{"RetroArch · mGBA", retroArch("mgba"), PKG_RETROARCH});
                o.add(new String[]{"RetroArch · gpSP", retroArch("gpsp"), PKG_RETROARCH});
                o.add(new String[]{"RetroArch · gpSP Rumble", retroArch("gpsp_rumble"), PKG_RETROARCH});
                ex(o, "GBA.emu", "com.explusalpha.GbaEmu");
                break;
            case "NES":
                o.add(new String[]{"RetroArch · FCEUmm", retroArch("fceumm"), PKG_RETROARCH});
                o.add(new String[]{"RetroArch · Mesen", retroArch("mesen"), PKG_RETROARCH});
                ex(o, "NES.emu", "com.explusalpha.NesEmu");
                break;
            case "SNES":
                o.add(new String[]{"RetroArch · Snes9x", retroArch("snes9x"), PKG_RETROARCH});
                ex(o, "Snes9x EX+", "com.explusalpha.Snes9xPlus");
                break;
            case "N64":
                o.add(new String[]{"RetroArch · Mupen64Plus-Next", retroArch("mupen64plus_next_gles3"), PKG_RETROARCH});
                o.add(new String[]{"Mupen64Plus FZ", MUPEN, PKG_MUPEN});
                break;
            case "NGC":
            case "WII":
                o.add(new String[]{"Dolphin MMJR", dolphin(PKG_DOLPHIN_MMJR), PKG_DOLPHIN_MMJR});
                o.add(new String[]{"Dolphin", dolphin(PKG_DOLPHIN), PKG_DOLPHIN});
                break;
            case "MD":
                o.add(new String[]{"RetroArch · Genesis Plus GX", retroArch("genesis_plus_gx"), PKG_RETROARCH});
                o.add(new String[]{"RetroArch · PicoDrive", retroArch("picodrive"), PKG_RETROARCH});
                break;
            case "PS1":
                o.add(new String[]{"RetroArch · PCSX ReARMed", retroArch("pcsx_rearmed"), PKG_RETROARCH});
                o.add(new String[]{"RetroArch · SwanStation", retroArch("swanstation"), PKG_RETROARCH});
                o.add(new String[]{"DuckStation", DUCKSTATION, PKG_DUCKSTATION});
                break;
            case "PS2":
                o.add(new String[]{"ARMSX2", ARMSX2, PKG_ARMSX2});
                o.add(new String[]{"AetherSX2", AETHERSX2, PKG_AETHERSX2});
                break;
            case "PSP":
                o.add(new String[]{"PPSSPP", PPSSPP, PKG_PPSSPP});
                o.add(new String[]{"RetroArch · PPSSPP", retroArch("ppsspp"), PKG_RETROARCH});
                break;
            case "PSV":
                o.add(new String[]{"Vita3K", VITA3K, PKG_VITA3K});
                break;
            case "SWITCH":
                o.add(new String[]{"Eden", EDEN, PKG_EDEN});
                break;
            // RetroArch cores for the rest of the Pegasus G pack (its own metadata usually brings launch lines too)
            case "VB": ra(o, "Beetle VB", "mednafen_vb"); break;
            case "SMS":
            case "GG": ra(o, "Genesis Plus GX", "genesis_plus_gx"); ra(o, "PicoDrive", "picodrive"); ex(o, "MD.emu", "com.explusalpha.MdEmu"); break;
            case "32X": ra(o, "PicoDrive", "picodrive"); break;
            case "SEGACD": ra(o, "Genesis Plus GX", "genesis_plus_gx"); ra(o, "PicoDrive", "picodrive"); ex(o, "MD.emu", "com.explusalpha.MdEmu"); break;
            case "SATURN": ra(o, "Yaba Sanshiro", "yabasanshiro"); ra(o, "Yabause", "yabause"); break;
            case "DC":
            case "NAOMI": ra(o, "Flycast", "flycast"); break;
            case "PCE":
            case "PCECD": ra(o, "Beetle PCE Fast", "mednafen_pce_fast"); ra(o, "Beetle PCE", "mednafen_pce"); ex(o, "PCE.emu", "com.PceEmu"); break;
            case "PCFX": ra(o, "Beetle PC-FX", "mednafen_pcfx"); break;
            case "NEOGEOCD": ra(o, "NeoCD", "neocd"); break;
            case "NGPC": ra(o, "Beetle NeoPop", "mednafen_ngp"); ra(o, "RACE", "race"); ex(o, "NGP.emu", "com.explusalpha.NgpEmu"); break;
            case "WS":
            case "WSC": ra(o, "Beetle Cygne", "mednafen_wswan"); break;
            case "POKEMINI": ra(o, "PokeMini", "pokemini"); break;
            case "LYNX": ra(o, "Handy", "handy"); ra(o, "Beetle Lynx", "mednafen_lynx"); break;
            case "ATARI": ra(o, "Stella", "stella2014"); ra(o, "Stella (newer)", "stella"); break;
            case "GW": ra(o, "Game & Watch", "gw"); break;
            case "3DO": ra(o, "Opera", "opera"); break;
            case "DOS": ra(o, "DOSBox Pure", "dosbox_pure"); break;
            case "ARCADE": ra(o, "FinalBurn Neo", "fbneo"); ra(o, "MAME 2003-Plus", "mame2003_plus"); ex(o, "NEO.emu", "com.explusalpha.NeoEmu"); break;
            case "CPS1": case "CPS2": ra(o, "FinalBurn Neo", "fbneo"); ra(o, "MAME 2003-Plus", "mame2003_plus"); break;
            case "CPS3": ra(o, "FinalBurn Neo", "fbneo"); break;
            // no Android emulator runs Model 3; MAME runs part of Model 2. "Other app…" stays open for both
            case "MODEL2": ra(o, "MAME", "mame"); break;
            case "MSX": ex(o, "MSX.emu", "com.explusalpha.MsxEmu"); ra(o, "blueMSX", "bluemsx"); ra(o, "fMSX", "fmsx"); break;
            case "ATARI5200": ra(o, "a5200", "a5200"); ra(o, "Atari800", "atari800"); break;
            case "ATARI7800": ra(o, "ProSystem", "prosystem"); break;
            case "PICO8": ra(o, "FAKE-08", "fake08"); ra(o, "Retro8", "retro8"); break;
            case "J2ME": ra(o, "FreeJ2ME", "freej2me"); break;
            case "EASYRPG": ra(o, "EasyRPG", "easyrpg"); break;
            case "PC98": ra(o, "Neko Project II Kai", "np2kai"); ra(o, "Neko Project II", "nekop2"); break;
            case "X68000": ra(o, "PX68k", "px68k"); break;
            case "AMIGA": ra(o, "PUAE", "puae"); ra(o, "PUAE 2021", "puae2021"); break;
            case "C64": ra(o, "VICE x64", "vice_x64"); ra(o, "VICE x64sc", "vice_x64sc"); ex(o, "C64.emu", "com.explusalpha.C64Emu"); break;
            case "ZX": ra(o, "Fuse", "fuse"); break;
            case "SCUMMVM": ra(o, "ScummVM", "scummvm"); break;
            case "NEOGEOAES": ra(o, "FinalBurn Neo", "fbneo"); ra(o, "Geolith", "geolith"); ex(o, "NEO.emu", "com.explusalpha.NeoEmu"); break;
            case "COLECO": ra(o, "Gearcoleco", "gearcoleco"); ra(o, "blueMSX", "bluemsx"); break;
            case "INTELLIVISION": ra(o, "FreeIntv", "freeintv"); break;
            case "JAGUAR": ra(o, "Virtual Jaguar", "virtualjaguar"); break;
            case "SG1000": ra(o, "Gearsystem", "gearsystem"); ra(o, "Genesis Plus GX", "genesis_plus_gx"); ra(o, "blueMSX", "bluemsx"); break;
            default:
                break;
        }
        for (String[] m : MORE) if (m[0].equals(system)) o.add(new String[]{m[1], m[2], m[3]});
        return o;
    }

    /** Robert Broglia's EX emulators (GBA.emu, MSX.emu …, preinstalled on Anbernic handhelds) take a file path. */
    private static void ex(List<String[]> o, String label, String pkg) {
        o.add(new String[]{label, "am start --user 0 -n " + pkg + "/com.imagine.BaseActivity -a android.intent.action.VIEW -d \"{file.fileuri}\"", pkg});
    }

    /**
     * Another emulator for the system that is installed, when the one set is not (and no fork of it is): a
     * handheld that came with its own set of emulators (MSX.emu rather than RetroArch, say) still starts the game.
     */
    /** An installed build of the same emulator that the launcher knows by name (Azahar for AzaharPlus), else null. */
    static String installedSibling(String cmd, String system, PackageManager pm) {
        if (system == null || system.isEmpty() || cmd == null) return null;
        int f = family(cmd);
        if (f < 0) return null;
        for (String[] o : allOptions(system)) if (family(o[1]) == f && installed(pm, o[2])) return o[1];
        return null;
    }

    static String installedOption(String system, PackageManager pm) {
        if (system == null || system.isEmpty()) return null;
        for (String[] o : allOptions(system)) if (installed(pm, o[2])) return o[1];
        return null;
    }

    /**
     * The well-known RetroArch cores for each system, shown first under Another core…: "Label:core|Label:core" where core
     * is the file name without "_libretro_android.so". Every other core is in {@link RaCores}, found by searching. Which
     * are downloaded can't be seen (RetroArch keeps them in its private folder), so RetroArch says if one is missing.
     */
    private static final String[][] RA_CORES = {
            {"GB GBC", "Gambatte:gambatte|mGBA:mgba|SameBoy:sameboy|Gearboy:gearboy|TGB Dual:tgbdual|VBA-M:vbam"},
            {"GBA", "mGBA:mgba|gpSP:gpsp|VBA-M:vbam|VBA Next:vba_next|Meteor:meteor"},
            {"NES", "FCEUmm:fceumm|Nestopia:nestopia|Mesen:mesen|QuickNES:quicknes"},
            {"SNES", "Snes9x:snes9x|Snes9x 2010:snes9x2010|Snes9x 2005:snes9x2005|Snes9x 2005 Plus:snes9x2005_plus|bsnes:bsnes"},
            {"N64", "Mupen64Plus-Next:mupen64plus_next_gles3|Mupen64Plus-Next GLES2:mupen64plus_next_gles2|ParaLLEl N64:parallel_n64"},
            {"NDS", "melonDS DS:melondsds|melonDS:melonds|DeSmuME:desmume|DeSmuME 2015:desmume2015"},
            {"MD SMS GG SEGACD 32X", "Genesis Plus GX:genesis_plus_gx|Genesis Plus GX Wide:genesis_plus_gx_wide|PicoDrive:picodrive|BlastEm:blastem|Gearsystem:gearsystem"},
            {"PS1", "PCSX ReARMed:pcsx_rearmed|SwanStation:swanstation|Beetle PSX:mednafen_psx|Beetle PSX HW:mednafen_psx_hw"},
            {"PSP", "PPSSPP:ppsspp"},
            {"NGC WII", "Dolphin:dolphin"},
            {"DC NAOMI", "Flycast:flycast"},
            {"SATURN", "Yaba Sanshiro:yabasanshiro|Yabause:yabause|Beetle Saturn:mednafen_saturn|Kronos:kronos"},
            {"PCE PCECD", "Beetle PCE Fast:mednafen_pce_fast|Beetle PCE:mednafen_pce|Beetle SuperGrafx:mednafen_supergrafx"},
            {"PCFX", "Beetle PC-FX:mednafen_pcfx"},
            {"NEOGEOCD", "NeoCD:neocd|FinalBurn Neo:fbneo"},
            {"NGPC", "Beetle NeoPop:mednafen_ngp|RACE:race"},
            {"WS WSC", "Beetle Cygne:mednafen_wswan"},
            {"VB", "Beetle VB:mednafen_vb"},
            {"POKEMINI", "PokeMini:pokemini"},
            {"LYNX", "Handy:handy|Beetle Lynx:mednafen_lynx"},
            {"ATARI", "Stella 2014:stella2014|Stella:stella"},
            {"ATARI5200", "a5200:a5200|Atari800:atari800"},
            {"ATARI7800", "ProSystem:prosystem"},
            {"GW", "Game & Watch:gw"},
            {"3DO", "Opera:opera"},
            {"DOS", "DOSBox Pure:dosbox_pure|DOSBox-core:dosbox_core|DOSBox-SVN:dosbox_svn"},
            {"ARCADE CPS1 CPS2 CPS3 MODEL2", "FinalBurn Neo:fbneo|MAME 2003-Plus:mame2003_plus|MAME 2003:mame2003|MAME 2010:mame2010|MAME 2000:mame2000|MAME:mame|FB Alpha 2012:fbalpha2012"},
            {"MSX", "blueMSX:bluemsx|fMSX:fmsx"},
            {"PICO8", "FAKE-08:fake08|Retro8:retro8"},
            {"J2ME", "FreeJ2ME:freej2me"},
            {"EASYRPG", "EasyRPG:easyrpg"},
            {"OPENBOR", ""},
            {"PC98", "Neko Project II Kai:np2kai|Neko Project II:nekop2"},
            {"X68000", "PX68k:px68k"},
            {"AMIGA", "PUAE:puae|PUAE 2021:puae2021|Amiberry:amiberry"},
            {"C64", "VICE x64:vice_x64|VICE x64sc:vice_x64sc|Frodo:frodo"},
            {"ZX", "Fuse:fuse"},
            {"SCUMMVM", "ScummVM:scummvm"},
            {"NEOGEOAES", "FinalBurn Neo:fbneo|Geolith:geolith|FB Alpha 2012 Neo Geo:fbalpha2012_neogeo"},
            {"COLECO", "Gearcoleco:gearcoleco|JollyCV:jollycv|blueMSX:bluemsx"},
            {"INTELLIVISION", "FreeIntv:freeintv"},
            {"JAGUAR", "Virtual Jaguar:virtualjaguar"},
            {"SG1000", "Gearsystem:gearsystem|Genesis Plus GX:genesis_plus_gx|blueMSX:bluemsx"},
    };

    /**
     * {label, core} for Another core…: the well-known cores for this system that the Android build of RetroArch
     * offers; the rest are found by searching {@link #allCores}.
     */
    static List<String[]> cores(String system) {
        Set<String> onAndroid = new HashSet<>();
        for (String[] c : RaCores.ALL) onAndroid.add(c[0]);
        List<String[]> out = new ArrayList<>();
        for (String[] row : RA_CORES) {
            if (!(" " + row[0] + " ").contains(" " + system + " ")) continue;
            for (String item : row[1].split("\\|")) {
                int c = item.lastIndexOf(':');
                if (c > 0 && onAndroid.contains(item.substring(c + 1))) out.add(new String[]{item.substring(0, c), item.substring(c + 1)});
            }
        }
        return out;
    }

    /** Every core RetroArch for Android offers, {core, name, systems, what it runs}: this system's first, then the rest. */
    static List<String[]> allCores(String system) {
        List<String[]> mine = new ArrayList<>(), rest = new ArrayList<>();
        for (String[] c : RaCores.ALL) (system != null && (" " + c[2] + " ").contains(" " + system + " ") ? mine : rest).add(c);
        Collator co = Collator.getInstance(Locale.ROOT);
        mine.sort((a, b) -> co.compare(a[1], b[1]));
        rest.sort((a, b) -> co.compare(a[1], b[1]));
        mine.addAll(rest);
        return mine;
    }

    /** A core name typed by hand ("mgba", "mgba_libretro_android.so"), cleaned; null when it can't be one. */
    static String coreName(String typed) {
        String s = typed == null ? "" : typed.trim().toLowerCase(Locale.ROOT).replace(".so", "").replace("_android", "").replace("_libretro", "");
        return s.matches("[a-z0-9_]{2,40}") ? s : null;
    }

    private static void ra(List<String[]> o, String label, String core) {
        o.add(new String[]{"RetroArch · " + label, retroArch(core), PKG_RETROARCH});
    }

    /** Alternatives offered in the emulator menu: only those whose app is installed. {label, command} */
    static List<String[]> options(Platform p, PackageManager pm) {
        List<String[]> out = new ArrayList<>();
        for (String[] o : allOptions(p.system)) if (installed(pm, o[2])) out.add(new String[]{o[0], o[1]});
        out.addAll(forkOptions(p.system, pm));
        return out;
    }

    /** Every emulator the launcher knows for a system, installed or not: {label, command, package}. */
    static List<String[]> knownOptions(String system) { return allOptions(system); }

    /** The app a launch command starts ("-n <package>/…"), or null for a command that names none. */
    static String packageOf(String cmd) {
        if (cmd == null) return null;
        Matcher m = COMPONENT.matcher(cmd);
        return m.find() ? m.group(1) : null;
    }

    /** A game's launch line that only repeats its collection's, written with other spaces or line breaks at most. */
    static boolean sameLine(String a, String b) {
        return a != null && b != null && a.trim().replaceAll("\\s+", " ").equals(b.trim().replaceAll("\\s+", " "));
    }

    static boolean installed(PackageManager pm, String pkg) {
        try {
            pm.getPackageInfo(pkg, 0);
            // the AnTuTu package name only counts when it is really the repackaged Citra build
            if (pkg.equals(PKG_CITRA_PERF))
                pm.getActivityInfo(new android.content.ComponentName(pkg, "org.citra.emu.ui.EmulationActivity"), 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static final Pattern CORE = Pattern.compile("cores/([A-Za-z0-9_]+?)_libretro");
    private static final Pattern COMPONENT = Pattern.compile("-n\\s+([\\w.]+)/");

    private static final Map<String, String> EX_NAMES = new HashMap<>();
    static {
        String[][] ex = {{"com.explusalpha.GbaEmu", "GBA.emu"}, {"com.explusalpha.GbcEmu", "GBC.emu"}, {"com.explusalpha.NesEmu", "NES.emu"},
                {"com.explusalpha.Snes9xPlus", "Snes9x EX+"}, {"com.explusalpha.MdEmu", "MD.emu"}, {"com.explusalpha.NgpEmu", "NGP.emu"},
                {"com.explusalpha.NeoEmu", "NEO.emu"}, {"com.explusalpha.MsxEmu", "MSX.emu"}, {"com.PceEmu", "PCE.emu"}};
        for (String[] e : ex) EX_NAMES.put(e[0], e[1]);
    }

    static String emulatorLabel(String cmd) {
        if (cmd == null || cmd.isEmpty()) return I18n.t(I18n.S.NOT_SET);
        String own = appName(packageOf(cmd));   // a fork, or an app chosen by hand
        if (own != null) {
            Matcher core = CORE.matcher(cmd);
            return own + (cmd.contains("RetroActivityFuture") && core.find() ? " · " + core.group(1) : "");
        }
        // before the names below: "dev.eden.eden_emulator.nightly" holds Eden's package too
        for (String[] m : MORE) if (cmd.equals(m[2])) return m[1];   // the exact line: aPS3e has one for ISOs, one for folders
        for (String[] m : MORE) if (cmd.contains("-n " + m[3] + "/")) return m[1];
        if (cmd.contains(PKG_AZAHAR_PLUS)) return "AzaharPlus";
        if (cmd.contains(PKG_AZAHAR)) return "Azahar";
        if (cmd.contains(PKG_CITRA_PERF)) return "Citra MMJ (" + I18n.t(I18n.S.PERF_MODE) + ")";   // before Citra: same activity name
        if (cmd.contains(PKG_CITRA)) return "Citra MMJ";
        if (cmd.contains("drastic")) return "DraStic";
        if (cmd.contains(PKG_SEEDLESS + "/")) return "SeedlessDS";
        if (cmd.contains(PKG_WATERMELON + "/")) return "WatermelonDS";
        if (cmd.contains(PKG_MELONDS + "/")) return "melonDS";
        if (cmd.contains(PKG_ARMSX2 + "/")) return "ARMSX2";
        if (cmd.contains(PKG_AETHERSX2)) return "AetherSX2";
        if (cmd.contains(PKG_VITA3K)) return "Vita3K";
        if (cmd.contains(PKG_EDEN)) return "Eden";
        if (cmd.contains(PKG_PEANUTS + "/")) return "Peanuts Native";
        if (cmd.contains(PKG_PPSSPP)) return "PPSSPP";
        if (cmd.contains(PKG_DUCKSTATION)) return "DuckStation";
        if (cmd.contains(PKG_MUPEN)) return "Mupen64Plus FZ";
        if (cmd.contains(PKG_DOLPHIN_MMJR + "/")) return "Dolphin MMJR";
        if (cmd.contains(PKG_DOLPHIN + "/")) return "Dolphin";
        String exPkg = packageOf(cmd);
        if (exPkg != null && EX_NAMES.containsKey(exPkg)) return EX_NAMES.get(exPkg);
        if (cmd.contains("retroarch")) {
            Matcher m = CORE.matcher(cmd);
            return "RetroArch" + (m.find() ? " · " + m.group(1) : "");
        }
        Matcher m = COMPONENT.matcher(cmd);
        return m.find() ? m.group(1) : I18n.t(I18n.S.CUSTOM);
    }
}
