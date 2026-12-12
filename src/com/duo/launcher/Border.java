package com.duo.launcher;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Console borders around RetroArch games on a wide screen, from libretro's own overlay-borders collection (MIT
 * licence; Nosh01's plain 16:9 set). A border is downloaded once per console and scaled to the screen; the clear
 * window in it is measured, and the game is placed exactly there. The handheld's RetroArch files are never changed:
 * the game gets a copy of the config it would have used, with the border lines put in.
 */
final class Border {
    private Border() { }

    private static final String BASE = "https://raw.githubusercontent.com/libretro/overlay-borders/master/16x9%20Collections/Nosh01%201440%20Plain/";
    private static final String MIRROR = "https://cdn.jsdelivr.net/gh/libretro/overlay-borders@master/16x9%20Collections/Nosh01%201440%20Plain/";

    /** Handhelds show their own square pixels; the home consoles a 4:3 television picture. */
    static float pictureShape(String system) {
        switch (system) {
            case "GB": case "GBC": case "GBA": case "GG": case "NGP": case "NGPC": case "WS": case "WSC": case "LYNX":
            case "POKEMINI": case "VB": case "NDS": case "PSP": return 0f;
            default: return 4f / 3f;
        }
    }

    /** Our console → the border's name in the collection (the Japanese/Chinese names of the Nintendo consoles where asked). */
    static String borderName(String system, boolean famicom) {
        switch (system) {
            case "GBA": return "Nintendo-Game-Boy-Advance";
            case "GB": return "Nintendo-Game-Boy";
            case "GBC": return "Nintendo-Game-Boy-Color";
            case "NES": return famicom ? "Nintendo-Famicom" : "Nintendo-Entertainment-System";
            case "SNES": return famicom ? "Nintendo-Super-Famicom" : "Super-Nintendo-Entertainment-System";
            case "N64": return "Nintendo-64";
            case "VB": return "Nintendo-Virtual-Boy";
            case "POKEMINI": return "Nintendo-Pokemon-Mini";
            case "MD": return "Sega-Genesis";
            case "SMS": return "Sega-Master-System";
            case "GG": return "Sega-Game-Gear";
            case "32X": return "Sega-32X";
            case "SEGACD": return "Sega-CD";
            case "SATURN": return "Sega-Saturn";
            case "PCE": return "NEC-PC-Engine";
            case "PCECD": return "NEC-PC-Engine-CD";
            case "PCFX": return "NEC-PC-FX";
            case "PS1": return "Sony-Playstation";
            case "NGPC": return "SNK-Neo-Geo-Pocket-Color";
            case "NEOGEOCD": return "SNK-Neo-Geo-CD";
            case "WS": return "Bandai-WonderSwan-Horizontal";
            case "WSC": return "Bandai-WonderSwan-Color-Horizontal";
            case "LYNX": return "Atari-Lynx-Horizontal";
            case "ATARI": return "Atari-2600";
            case "ATARI5200": return "Atari-5200";
            case "ATARI7800": return "Atari-7800";
            case "3DO": return "Panasonic-3DO";
            case "MSX": return "Microsoft-MSX";
            case "DOS": return "MS-DOS";
            case "ARCADE": case "CPS1": case "CPS2": case "CPS3": return "MAME-Horizontal";
            default: return null;
        }
    }

    /** On the internal storage, where RetroArch can always read it. */
    static File dir() { return new File(Storage.internal(), "DuoLauncher/borders"); }

    /** The border image, its overlay file and the clear window's place, made for one screen size. */
    static final class Ready {
        final File overlay;
        final int x, y, w, h, screenW, screenH;
        Ready(File overlay, int x, int y, int w, int h, int screenW, int screenH) {
            this.overlay = overlay; this.x = x; this.y = y; this.w = w; this.h = h; this.screenW = screenW; this.screenH = screenH;
        }
    }

    private static String stem(String name, int w, int h) { return name + "-" + w + "x" + h; }

    /** The border for this screen if it was downloaded before, or null. */
    static Ready ready(String name, int w, int h) {
        File meta = new File(dir(), stem(name, w, h) + ".txt"), overlay = new File(dir(), stem(name, w, h) + ".cfg");
        if (!meta.isFile() || !overlay.isFile()) return null;
        try (BufferedReader r = new BufferedReader(new FileReader(meta))) {
            String[] p = r.readLine().trim().split(" ");
            return new Ready(overlay, Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), w, h);
        } catch (Exception e) {
            return null;
        }
    }

    /** Downloads one border, scales it to the screen and measures its window; false when it could not be fetched. */
    static boolean fetch(String name, int w, int h) {
        if (ready(name, w, h) != null) return true;
        // runs on a thread of its own: anything going wrong here (a broken download, too little memory for the
        // big picture) must give "no border", not close the launcher
        try {
            Bitmap src = null;
            for (String base : new String[]{BASE, MIRROR}) {
                src = download(base + name + "-Bezel-16x9-2560x1440.png");
                if (src != null) break;
            }
            return src != null && install(src, name, w, h);
        } catch (RuntimeException | OutOfMemoryError e) {
            return false;
        }
    }

    /**
     * Our own console shells, drawn for Duo Launcher and shipped in assets/borders: no text, no logos, no dark holes
     * or white lines, every part a soft colour, so the burn-in protection can turn all of it slowly through every
     * colour. Each picture is only the two side panels; they are fitted beside a window of the game's own shape at
     * full height. The shell's name, made ready for this screen, or null when the console has none.
     */
    static synchronized String own(android.content.Context c, String system, int w, int h) {
        String art = ownArt(system);
        if (art == null) return null;
        float shape = ownShape(system);
        int win = Math.round(h * shape);
        if (win >= w - 16) return null;   // no room beside the game
        String name = "Duo-" + art + "-v" + OWN_ART_VERSION + "-" + win;
        if (ready(name, w, h) != null) return name;
        try (InputStream in = c.getAssets().open("borders/" + art + ".png")) {
            Bitmap src = BitmapFactory.decodeStream(in);
            if (src == null) return null;
            // the panels: everything left and right of the see-through middle of the picture
            int sw = src.getWidth(), sh = src.getHeight(), mid = sh / 2, a = sw / 2, b = sw / 2;
            while (a > 0 && (src.getPixel(a - 1, mid) >>> 24) < 20) a--;
            while (b < sw - 1 && (src.getPixel(b + 1, mid) >>> 24) < 20) b++;
            int side = (w - win) / 2;
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(out);
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
            // a panel narrower than drawn is cut to its middle rather than squeezed, so the buttons keep their shape
            int right = w - win - side;
            cv.drawBitmap(src, panel(0, a, side * sh / h, sh), new android.graphics.Rect(0, 0, side, h), p);
            cv.drawBitmap(src, panel(b + 1, sw, right * sh / h, sh), new android.graphics.Rect(w - right, 0, w, h), p);
            src.recycle();
            return install(out, name, w, h) ? name : null;
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    /** Raised whenever a shell picture in assets/borders changes, so the copies made for the screen are made again. */
    private static final int OWN_ART_VERSION = 1;

    /** Which of our shells a console wears, or null when it has none. */
    static String ownArt(String system) {
        switch (system) {
            case "GB": case "GBC": case "GG": case "NGP": case "NGPC": return "handheld";
            case "GBA": case "POKEMINI": case "WS": case "WSC": case "LYNX": case "VB": return "handheld-wide";
            default: return pictureShape(system) > 0 && borderName(system, false) != null ? "tv" : null;
        }
    }

    /** The shape of the console's picture (width over height), which the window beside the shell takes. */
    private static float ownShape(String system) {
        switch (system) {
            case "GB": case "GBC": case "GG": return 10f / 9f;
            case "NGP": case "NGPC": return 160f / 152f;
            case "GBA": case "POKEMINI": return 3f / 2f;
            case "WS": case "WSC": return 224f / 144f;
            case "LYNX": return 160f / 102f;
            case "VB": return 384f / 224f;
            default: return 4f / 3f;
        }
    }

    /** The part of a panel from x0 to x1 to draw: its middle, need wide, when the panel is wider than that. */
    private static android.graphics.Rect panel(int x0, int x1, int need, int height) {
        if (x1 - x0 > need) { x0 += (x1 - x0 - need) / 2; x1 = x0 + need; }
        return new android.graphics.Rect(x0, 0, x1, height);
    }

    /** Scales a border picture to the screen, measures its window and keeps it under {@link #dir()}. */
    private static boolean install(Bitmap src, String name, int w, int h) {
        Bitmap b = Bitmap.createScaledBitmap(src, w, h, true);
        if (b != src) src.recycle();
        // the clear window: the box around the see-through pixels
        int[] row = new int[w];
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y++) {
            b.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((row[x] >>> 24) >= 20) continue;
                if (x < x0) x0 = x;
                if (x > x1) x1 = x;
                if (y < y0) y0 = y;
                y1 = y;
            }
        }
        if (x1 < 0 || (x1 - x0) < w / 5 || (y1 - y0) < h / 5) { b.recycle(); return false; }
        File d = dir();
        if (!d.isDirectory() && !d.mkdirs()) { b.recycle(); return false; }
        String st = stem(name, w, h);
        File png = new File(d, st + ".png");
        try (FileOutputStream o = new FileOutputStream(png)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        } catch (Exception e) {
            b.recycle();
            return false;
        }
        b.recycle();
        if (!write(new File(d, st + ".cfg"), "overlays = 1\noverlay0_overlay = \"" + png.getName() + "\"\noverlay0_full_screen = true\noverlay0_descs = 0\n")) return false;
        return write(new File(d, st + ".txt"), x0 + " " + y0 + " " + (x1 - x0 + 1) + " " + (y1 - y0 + 1) + "\n");
    }

    private static Bitmap download(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(30000);
            if (c.getResponseCode() != 200) { c.disconnect(); return null; }
            try (InputStream in = c.getInputStream()) { return BitmapFactory.decodeStream(in); } finally { c.disconnect(); }
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean write(File f, String text) {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write(text);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** The lines that put the border on and the game in its window; the base config's own values for these are dropped. */
    private static Map<String, String> lines(Ready r, File guardPreset) {
        Map<String, String> m = new HashMap<>();
        if (guardPreset != null) {
            // burn-in protection: no overlay; our shader draws the border over the whole screen, slowly changing,
            // and puts the game in the window itself
            m.put("input_overlay_enable", "false");
            m.put("aspect_ratio_index", "23");
            m.put("video_viewport_bias_x", "0.500000");
            m.put("video_viewport_bias_y", "0.500000");
            m.put("custom_viewport_x", "0");
            m.put("custom_viewport_y", "0");
            m.put("custom_viewport_width", String.valueOf(r.screenW));
            m.put("custom_viewport_height", String.valueOf(r.screenH));
            m.put("video_scale_integer", "false");
            m.put("auto_overrides_enable", "false");
            m.put("auto_shaders_enable", "false");
            m.put("video_shader_enable", "true");
            m.put("shader_preset", guardPreset.getPath());
            m.put("video_shader", guardPreset.getPath());
            m.put("skin_cycle_image", "");
            return m;
        }
        m.put("input_overlay", r.overlay.getPath());
        m.put("input_overlay_enable", "true");
        m.put("input_overlay_opacity", "1.000000");
        m.put("input_overlay_scale_landscape", "1.000000");
        m.put("input_overlay_aspect_adjust_landscape", "0.000000");
        m.put("input_overlay_x_offset_landscape", "0.000000");
        m.put("input_overlay_y_offset_landscape", "0.000000");
        m.put("input_overlay_x_separation_landscape", "0.000000");
        m.put("input_overlay_y_separation_landscape", "0.000000");
        m.put("input_overlay_auto_scale", "false");
        m.put("input_overlay_auto_rotate", "false");
        // the built-in gamepad counts as connected: without this the border would never show
        m.put("input_overlay_hide_when_gamepad_connected", "false");
        m.put("input_overlay_behind_menu", "true");
        m.put("aspect_ratio_index", "23");   // custom: the window below
        // RetroArch centres a custom picture (by the viewport bias, kept at the middle) and then moves it by x and y,
        // so these are the window's distance from the centred place
        m.put("video_viewport_bias_x", "0.500000");
        m.put("video_viewport_bias_y", "0.500000");
        m.put("custom_viewport_x", String.valueOf(r.x - (r.screenW - r.w) / 2));
        m.put("custom_viewport_y", String.valueOf(r.y - (r.screenH - r.h) / 2));
        m.put("custom_viewport_width", String.valueOf(r.w));
        m.put("custom_viewport_height", String.valueOf(r.h));
        m.put("video_scale_integer", "false");
        // the handheld's per-core files would put their own frame back over ours
        m.put("auto_overrides_enable", "false");
        // the handheld's shaders draw a frame of their own round the picture, which would sit inside our window
        m.put("video_shader_enable", "false");
        m.put("auto_shaders_enable", "false");
        m.put("skin_cycle_image", "");
        return m;
    }

    /**
     * A copy of {@code base} with the border in, kept under DuoLauncher/borders and passed to RetroArch instead of the
     * base; null when the base cannot be read.
     */
    static File config(File base, String name, Ready r, boolean guard) {
        File preset = guard ? guardPreset(name, r) : null;
        Map<String, String> put = lines(r, preset);
        StringBuilder out = new StringBuilder("# Duo Launcher: a copy of " + base.getPath() + " with a console border (libretro overlay-borders)\n");
        Set<String> skip = new HashSet<>(put.keySet());
        try (BufferedReader in = new BufferedReader(new FileReader(base))) {
            String line;
            while ((line = in.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0 && skip.contains(line.substring(0, eq).trim())) continue;
                out.append(line).append('\n');
            }
        } catch (Exception e) {
            return null;
        }
        for (Map.Entry<String, String> e : put.entrySet()) out.append(e.getKey()).append(" = \"").append(e.getValue()).append("\"\n");
        File f = new File(dir(), "retroarch-" + name.toLowerCase(Locale.ROOT) + "-" + r.w + "x" + r.h + (guard ? "-guard" : "") + ".cfg");
        return write(f, out.toString()) ? f : null;
    }

    /**
     * The burn-in protection shader: the border over the whole screen, the whole shell changing colour together,
     * slowly round the colour wheel (about every 1¾ minutes), its brightness
     * breathing over minutes, and the whole border drifting a few pixels on a slow loop, so no pixel of an OLED screen
     * stays lit the same way for hours. The game in the window is left exactly as it is.
     */
    private static final String GUARD_SHADER = "#version 450\n"
            + "layout(push_constant) uniform Push { vec4 SourceSize; vec4 OutputSize; uint FrameCount; float WX; float WY; float WW; float WH; } params;\n"
            + "#pragma parameter WX \"Window x\" 0.25 0.0 1.0 0.0001\n"
            + "#pragma parameter WY \"Window y\" 0.1 0.0 1.0 0.0001\n"
            + "#pragma parameter WW \"Window width\" 0.5 0.0 1.0 0.0001\n"
            + "#pragma parameter WH \"Window height\" 0.8 0.0 1.0 0.0001\n"
            + "layout(std140, set = 0, binding = 0) uniform UBO { mat4 MVP; } global;\n"
            + "#pragma stage vertex\n"
            + "layout(location = 0) in vec4 Position;\n"
            + "layout(location = 1) in vec2 TexCoord;\n"
            + "layout(location = 0) out vec2 vTexCoord;\n"
            + "void main() { gl_Position = global.MVP * Position; vTexCoord = TexCoord; }\n"
            + "#pragma stage fragment\n"
            + "layout(location = 0) in vec2 vTexCoord;\n"
            + "layout(location = 0) out vec4 FragColor;\n"
            + "layout(set = 0, binding = 2) uniform sampler2D Source;\n"
            + "layout(set = 0, binding = 3) uniform sampler2D BORDER;\n"
            + "vec3 turn(vec3 c, float a) { vec3 k = vec3(0.57735); float ca = cos(a); return c * ca + cross(k, c) * sin(a) + k * dot(k, c) * (1.0 - ca); }\n"
            + "void main() {\n"
            + "  float t = float(params.FrameCount) / 60.0;\n"
            + "  vec2 drift = vec2(sin(t * 0.021), cos(t * 0.017)) * 8.0 * params.OutputSize.zw;\n"
            + "  vec4 b = texture(BORDER, vTexCoord);\n"
            + "  vec4 d = texture(BORDER, vTexCoord + drift);\n"
            + "  if (d.a > 0.99) b.rgb = d.rgb;\n"
            + "  vec2 g = (vTexCoord - vec2(params.WX, params.WY)) / vec2(params.WW, params.WH);\n"
            + "  vec3 game = all(greaterThanEqual(g, vec2(0.0))) && all(lessThanEqual(g, vec2(1.0))) ? texture(Source, g).rgb : vec3(0.0);\n"
            + "  vec3 col = clamp(turn(b.rgb, t * 0.06), 0.0, 1.0);\n"
            + "  col *= 0.62 + 0.18 * sin(t * 0.035);\n"
            + "  FragColor = vec4(mix(game, col, b.a), 1.0);\n"
            + "}\n";

    /** The shader preset for one border with burn-in protection, written next to the border; null if it cannot be. */
    static File guardPreset(String name, Ready r) {
        File sh = new File(dir(), "border-guard.slang");
        if (!write(sh, GUARD_SHADER)) return null;
        String png = stem(name, r.screenW, r.screenH) + ".png";
        Locale l = Locale.ROOT;
        String text = "shaders = \"1\"\n"
                + "shader0 = \"border-guard.slang\"\n"
                + "filter_linear0 = \"false\"\n"
                + "scale_type0 = \"viewport\"\n"
                + "textures = \"BORDER\"\n"
                + "BORDER = \"" + png + "\"\n"
                + "BORDER_linear = \"true\"\n"
                + "parameters = \"WX;WY;WW;WH\"\n"
                + String.format(l, "WX = \"%.5f\"\nWY = \"%.5f\"\nWW = \"%.5f\"\nWH = \"%.5f\"\n",
                        r.x / (float) r.screenW, r.y / (float) r.screenH, r.w / (float) r.screenW, r.h / (float) r.screenH);
        File f = new File(dir(), stem(name, r.screenW, r.screenH) + "-guard.slangp");
        return write(f, text) ? f : null;
    }

    /**
     * Ambient light: the game as large as the screen allows (full height), and the bars beside it lit with the colours
     * at the game's edges, blurred and dimmed, so they follow the game all the time. No border picture is needed, and
     * since the sides change with the game and breathe slowly, nothing stays lit the same way on an OLED screen.
     */
    private static final String VERT = "layout(std140, set = 0, binding = 0) uniform UBO { mat4 MVP; } global;\n"
            + "#pragma stage vertex\n"
            + "layout(location = 0) in vec4 Position;\n"
            + "layout(location = 1) in vec2 TexCoord;\n"
            + "layout(location = 0) out vec2 vTexCoord;\n"
            + "void main() { gl_Position = global.MVP * Position; vTexCoord = TexCoord; }\n"
            + "#pragma stage fragment\n"
            + "layout(location = 0) in vec2 vTexCoord;\n"
            + "layout(location = 0) out vec4 FragColor;\n";

    /** Pass 1 of ambient light: the game shrunk to a few pixels, which spread out make a soft glow. */
    private static final String AMBIENT_DOWN = "#version 450\n"
            + "layout(push_constant) uniform Push { vec4 SourceSize; } params;\n" + VERT
            + "layout(set = 0, binding = 2) uniform sampler2D Source;\n"
            + "void main() {\n"
            + "  vec3 a = vec3(0.0);\n"
            + "  for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++)\n"
            + "    a += texture(Source, vTexCoord + (vec2(float(i), float(j)) - 1.5) * params.SourceSize.zw * 2.0).rgb;\n"
            + "  FragColor = vec4(a / 16.0, 1.0);\n"
            + "}\n";

    /**
     * Ambient light: the game as large as the screen allows (full height), and the bars beside it lit with the colours
     * at the game's edges, softly spread and dimmed, so they follow the game all the time. No border picture is needed,
     * and since the sides change with the game and breathe slowly, nothing stays lit the same way on an OLED screen.
     */
    private static final String AMBIENT_SHADER = "#version 450\n"
            + "layout(push_constant) uniform Push { vec4 SourceSize; vec4 OriginalSize; vec4 OutputSize; uint FrameCount; float AR; } params;\n"
            + "#pragma parameter AR \"Picture shape (0: the core's)\" 0.0 0.0 3.0 0.001\n" + VERT
            + "layout(set = 0, binding = 2) uniform sampler2D Source;\n"
            + "layout(set = 0, binding = 3) uniform sampler2D Original;\n"
            + "void main() {\n"
            + "  float t = float(params.FrameCount) / 60.0;\n"
            + "  vec2 o = params.OutputSize.xy;\n"
            + "  float ar = params.AR > 0.0 ? params.AR : params.OriginalSize.x / params.OriginalSize.y;\n"
            + "  vec2 sz = vec2(o.y * ar / o.x, 1.0);\n"
            + "  if (sz.x > 1.0) sz = vec2(1.0, o.x / ar / o.y);\n"
            + "  vec2 g = (vTexCoord - (1.0 - sz) * 0.5) / sz;\n"
            + "  if (all(greaterThanEqual(g, vec2(0.0))) && all(lessThanEqual(g, vec2(1.0)))) {\n"
            + "    vec2 tc = (floor(g * params.OriginalSize.xy) + 0.5) * params.OriginalSize.zw;\n"
            + "    FragColor = vec4(texture(Original, tc).rgb, 1.0); return; }\n"
            + "  vec2 c = clamp(g, 0.0, 1.0);\n"
            + "  float d = length((g - c) * sz * vec2(o.x / o.y, 1.0));\n"
            + "  vec2 wob = vec2(sin(t * 0.05), cos(t * 0.04)) * 0.04;\n"
            + "  vec3 acc = vec3(0.0);\n"
            + "  for (int i = 0; i < 8; i++) {\n"
            + "    float a = float(i) * 0.7854 + t * 0.02;\n"
            + "    acc += texture(Source, clamp(c + wob + vec2(cos(a), sin(a)) * (0.06 + d * 0.4), vec2(0.0), vec2(1.0))).rgb;\n"
            + "  }\n"
            + "  acc /= 8.0;\n"
            + "  float fade = exp(-d * 3.0);\n"
            + "  float l = dot(acc, vec3(0.299, 0.587, 0.114));\n"
            + "  acc = clamp(mix(vec3(l), acc, 1.45), 0.0, 1.0);\n"
            + "  vec3 col = acc * (0.30 + 0.70 * fade) * (0.9 + 0.1 * sin(t * 0.035));\n"
            + "  FragColor = vec4(col, 1.0);\n"
            + "}\n";

    /** A copy of {@code base} with the game full height and ambient light beside it; null when it cannot be made. */
    static File ambientConfig(File base, int w, int h, float shape) {
        File preset = new File(dir(), shape > 0 ? "ambient-4x3.slangp" : "ambient.slangp");
        if (!dir().isDirectory() && !dir().mkdirs()) return null;
        if (!write(new File(dir(), "ambient.slang"), AMBIENT_SHADER) || !write(new File(dir(), "ambient-down.slang"), AMBIENT_DOWN)) return null;
        if (!write(preset, "shaders = \"2\"\n"
                + "shader0 = \"ambient-down.slang\"\nfilter_linear0 = \"true\"\nscale_type0 = \"absolute\"\nscale_x0 = \"16\"\nscale_y0 = \"16\"\n"
                + "shader1 = \"ambient.slang\"\nfilter_linear1 = \"true\"\nscale_type1 = \"viewport\"\n"
                + "parameters = \"AR\"\nAR = \"" + String.format(Locale.ROOT, "%.4f", shape) + "\"\n")) return null;
        Map<String, String> m = new HashMap<>();
        m.put("input_overlay_enable", "false");
        m.put("aspect_ratio_index", "23");
        m.put("video_viewport_bias_x", "0.500000");
        m.put("video_viewport_bias_y", "0.500000");
        m.put("custom_viewport_x", "0");
        m.put("custom_viewport_y", "0");
        m.put("custom_viewport_width", String.valueOf(w));
        m.put("custom_viewport_height", String.valueOf(h));
        m.put("video_scale_integer", "false");
        m.put("auto_overrides_enable", "false");
        m.put("auto_shaders_enable", "false");
        m.put("video_shader_enable", "true");
        m.put("shader_preset", preset.getPath());
        m.put("video_shader", preset.getPath());
        return copyWith(base, m, new File(dir(), "retroarch-ambient" + (shape > 0 ? "-4x3-" : "-") + w + "x" + h + ".cfg"));
    }

    private static File copyWith(File base, Map<String, String> put, File f) {
        StringBuilder out = new StringBuilder("# Duo Launcher: a copy of " + base.getPath() + "\n");
        try (BufferedReader in = new BufferedReader(new FileReader(base))) {
            String line;
            while ((line = in.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0 && put.containsKey(line.substring(0, eq).trim())) continue;
                out.append(line).append('\n');
            }
        } catch (Exception e) {
            return null;
        }
        for (Map.Entry<String, String> e : put.entrySet()) out.append(e.getKey()).append(" = \"").append(e.getValue()).append("\"\n");
        return write(f, out.toString()) ? f : null;
    }

    /** Removes every downloaded border and config copy (the setting's "clear"). */
    static void clear() {
        File[] fs = dir().listFiles();
        if (fs != null) for (File f : fs) //noinspection ResultOfMethodCallIgnored
            f.delete();
    }

    /** Space the downloaded borders take, in bytes. */
    static long size() {
        long n = 0;
        File[] fs = dir().listFiles();
        if (fs != null) for (File f : fs) n += f.length();
        return n;
    }
}
