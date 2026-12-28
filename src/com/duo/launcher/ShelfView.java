package com.duo.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.OverScroller;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.duo.launcher.I18n.S;
import static com.duo.launcher.I18n.t;

/** Lower screen: home folders and the zoomable icon grid, driven by touch or gamepad. */
final class ShelfView extends View {

    interface Listener {
        void onFocus(Object item);
        void onDisplayModeChanged(Library.Game g);
        void onArtSource(Library.Game g, Menu parent);
        String artSourceLine(Library.Game g);
        void onCheats(Library.Game g);
        void onActivate(Library.Game g);
        /** A game of several discs or files: choose which one to start. */
        void onPickDisc(Library.Game g, Menu from);
        void onChoose(Object item, String cmd);
        /** Any installed app as the emulator, for builds the launcher does not recognise. */
        void onPickEmulatorApp(Object item, Menu parent);
        void onPickCore(Object item, String system, Menu parent);
        /** Y on an entry of the Shortcuts folder › remove: unpins it. */
        void onRemoveShortcut(Library.Game g);
        /** Y on an installed app › move between Android games and Apps. */
        void onMoveApp(Library.Game g, boolean toGames);
        /** The "add shortcut" tile at the end of the Shortcuts folder. */
        void onAddShortcut();
        /** Puts a game on the home page as a tile of its own, or takes it off. */
        void onPinHome(Library.Game g, boolean pin);
        String chosenCmd(Object item);
        /** Which screen a game (or a console's games) opens on, for its menu row; null with only one screen. */
        String screenLabel(Object item);
        void onPickScreen(Object item, Menu parent);
        void onSettings();
        void onSearch();
        void onAddFolder();
        void onEditFolder(Library.Platform folder);
        void onAddToFolder(Library.Game g, Menu parent);
        void onRemoveFromFolder(Library.Platform folder, Library.Game g);
        void onHideFolder(Library.Platform folder);
        void onHideGame(Library.Game g);
        /** Takes the NEW badge off these games. */
        void onMarkSeen(List<Library.Game> games);
        /** Lets the player say which console a file is for. */
        void onPickSystem(Library.Game g);
        boolean isFavorite(Library.Game g);
        /** Whether the player put this game in its platform's picks (the row of games on the upper screen). */
        boolean isPick(Library.Game g);
        void onTogglePick(Library.Game g);
        /** Y on a platform → Picks: only the player's own, or clear them. */
        void onPlatformPicks(Library.Platform p, Menu parent);
        /** Its icon, colour and backgrounds. */
        void onPlatformLook(Library.Platform p, Menu parent);
        void onToggleFavorite(Library.Game g);
        /** Last-played time (mode SORT_RECENT) or total play time (SORT_PLAYTIME), for sorting. */
        long sortValue(Library.Game g, int mode);
        /** Sound cue for a UI action, see {@link Sfx}. */
        void onCue(int cue);
        boolean isDefaultHome();
        void onOpenDesktop();
        /** Y on a built-in home tile: rename, recolour or hide it. */
        void onEditTool(String id, String label, int color);
        void onRenamePlatform(Library.Platform p);
        void onStats();
        /** The storage tile: free space and what takes it. */
        void onStorageTile();
        /** The "what to play today" tile: pick a game and show it. */
        void onRandom();
        /** Y → Details on a game: file, size, play time, screenshots. */
        void onDetails(Library.Game g);
        /** Play time and last-played text for the list view, or null. */
        String playedLine(Library.Game g);
        /** First letter of a game for quick jumps: A–Z (Chinese titles by their pinyin), or '#'. */
        char initial(Library.Game g);
        /** The home page order changed (keys from {@link ShelfView#homeKey}, one per line). */
        void onHomeOrder(String order);
        /** The player's own order of a folder's games changed (game keys, one per line; empty for the default). */
        void onGameOrder(String platform, String order);
        /** The home page switched between platforms and genres. */
        void onHomeMode(int mode);
        /** A game's note, or null. */
        String noteOf(Library.Game g);
        /** Y → Note on a game. */
        void onNote(Library.Game g, Menu parent);
        /** Y → Ask AI on a game. */
        void onAskAi(Library.Game g, Menu parent);
        /** Y → Status on a game (playing, done…) and its rating. */
        void onStatus(Library.Game g, Menu parent);
        /** Y → Game info → Play history: the game's play time on the upper screen, and clearing it. */
        void onPlayHistory(Library.Game g, Menu parent);
        String playLine(Library.Game g);
        /** The status row's label, e.g. "Playing · ★★★★☆". */
        String statusLine(Library.Game g);
        /** Y → How to play. */
        void onHowTo(Library.Game g);
        /** Guides for the game on the web: a short list of sites, then the browser. */
        void onWebGuide(Library.Game g, Menu parent);
        /** Whether a platform is one folder the player can say the platform of. */
        boolean canPickFolderSystem(Library.Platform p);
        void onPickFolderSystem(Library.Platform p, Menu parent);
        /** Y → Saves of one game. */
        void onSaves(Library.Game g, Menu parent);
        /** Y → Genre on a game. */
        void onPickGenre(Library.Game g, Menu parent);
        /** Y → Merge on a console folder. */
        void onMergePlatform(Library.Platform p, Menu parent);
        /** Y on a genre folder: its picture. */
        void onEditGenre(Library.Platform p);
        /** Y → More → Delete the game file: asks first. */
        void onDeleteGame(Library.Game g, Menu parent);
        /** Y → Game info → AI pictures for this game: cover, backdrop, title logo. */
        void onAiGamePictures(Library.Game g, Menu parent);

        /** Y → AI helper → fill in everything this game lacks (name and description, cover, backdrop, logo). */
        void onAiFillGame(Library.Game g, Menu parent);

        /** Y → AI helper → the official English name, name and description for this one game. */
        void onAiGameText(Library.Game g, Menu parent);
    }

    /** The user's own names and colours for the built-in home tiles, by tool id; filled from Settings. */
    static final Map<String, String> TOOL_NAMES = new HashMap<>();
    static final Map<String, Integer> TOOL_COLORS = new HashMap<>();

    /** Id of a built-in home tile ("continue", "recent", "favorites", "add", "search", "settings", "desktop"), else null. */
    String toolId(Object o) {
        if (o == CONTINUE) return "continue";
        if (o == st.recent) return "recent";
        if (o == st.favorites) return "favorites";
        if (o == ADD) return "add";
        if (o == SEARCH) return "search";
        if (o == SETTINGS) return "settings";
        if (o == DESKTOP) return "desktop";
        if (o == STATS) return "stats";
        if (o == RANDOM) return "random";
        if (o == STORAGE) return "storage";
        return null;
    }

    static String toolName(String id, String def) {
        String s = TOOL_NAMES.get(id);
        return s != null ? s : def;
    }

    /** Own colour, else the theme's "folder.<id>" colour, else the built-in one. */
    static int toolColor(String id, int def) {
        Integer c = TOOL_COLORS.get(id);
        return c != null ? c : Palette.folder(id.equals("add") ? "custom" : id, def);
    }

    /** Marker items for the Search, Settings, "new folder" and "continue playing" tiles on the home page. */
    static final Object SETTINGS = new Object(), SEARCH = new Object(), ADD = new Object(), CONTINUE = new Object(),
            DESKTOP = new Object(), STATS = new Object(), RANDOM = new Object(), STORAGE = new Object();
    /** Last tile of the Shortcuts folder: makes another shortcut. */
    static final Object ADD_CUT = new Object();

    static final int SORT_DEFAULT = 0, SORT_NAME = 1, SORT_RECENT = 2, SORT_PLAYTIME = 3;
    /** Language tags in game names that the filter understands. */
    static final String[] LANG_TAGS = {"简", "繁", "英"};

    /** A list overlay; each entry runs its action when picked. B goes back to the parent menu. */
    static final class Menu {
        final String title, subtitle;
        final List<String> labels = new ArrayList<>();
        final List<Boolean> marks = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        final List<Integer> swatches = new ArrayList<>();   // optional colour dot per row
        final List<Bitmap> images = new ArrayList<>();      // optional picture per row
        /** What a row does, shown under the list while the cursor is on it. */
        final Map<Integer, String> hints = new HashMap<>();
        Menu parent;
        /** Instead of returning to the parent as it was, B runs this (to show a refreshed parent). */
        Runnable onBack;
        /** Shows this menu again with fresh labels (a door menu whose submenus change what its rows say). */
        Runnable reopen;
        /** Called with the new row whenever the cursor moves (e.g. to preview a picture on the upper screen). */
        java.util.function.IntConsumer onSelect;
        /** Up and down (d-pad or stick) go here instead of moving the cursor, e.g. to scroll a text on the upper screen. */
        java.util.function.IntConsumer onScroll;
        int sel, top;
        /** A full-screen page of categories (Settings): their names on the left, the rows of one on the right. */
        final List<Menu> tabs = new ArrayList<>();
        /** The category shown, and whether the cursor is in its rows (else in the category list). */
        int tab;
        boolean inRows;
        /** For a category: the page it belongs to. */
        Menu page;
        /** For a page: called with the category whenever it changes. */
        java.util.function.IntConsumer onTab;
        /** For a category: its colour dot on the settings page. */
        int color = 0xFF6D8299;
        /** Rows that switch something on or off, drawn as a switch (its state is the row's mark). */
        final java.util.Set<Integer> toggles = new java.util.HashSet<>();

        Menu toggle(String label, boolean on, Runnable action) {
            toggles.add(labels.size());
            labels.add(label);
            marks.add(on);
            actions.add(action);
            swatches.add(null);
            images.add(null);
            return this;
        }

        Menu(String title, String subtitle) {
            this.title = title;
            this.subtitle = subtitle;
        }

        boolean isPage() { return !tabs.isEmpty(); }

        /** Adds a category to this page. */
        Menu tab(String name, int color) {
            Menu t = new Menu(name, null);
            t.page = this;
            t.color = color;
            tabs.add(t);
            return t;
        }

        Menu add(String label, boolean mark, Runnable action) { return add(label, mark, null, null, action); }

        /** Explains the row added last. */
        Menu hint(String h) {
            if (!labels.isEmpty() && h != null) hints.put(labels.size() - 1, h);
            return this;
        }

        Menu add(String label, boolean mark, Integer swatch, Bitmap image, Runnable action) {
            labels.add(label);
            marks.add(mark);
            actions.add(action);
            swatches.add(swatch);
            images.add(image);
            if (mark && marks.indexOf(true) == marks.size() - 1) sel = marks.size() - 1;
            return this;
        }
    }

    /** Survives the view being recreated each time the presentation is shown. */
    static final class State {
        Library lib;
        final Library.Platform recent = new Library.Platform();
        Library.Platform current;
        final List<Object> items = new ArrayList<>();
        final Map<String, Integer> lastSel = new HashMap<>();
        int sel, zoom = 2;
        int sortMode = SORT_DEFAULT;
        String langFilter;           // one of LANG_TAGS, or null for all
        /** Games the user starred, shown as their own folder on the home page. */
        final Library.Platform favorites = new Library.Platform();
        float scroll, scrollTarget;
        Menu menu;
        String message;

        /** Search results are shown as a pseudo-platform. */
        final Library.Platform results = new Library.Platform();
        /** Cross menu: the tools gathered into one category of their own. */
        final Library.Platform tools = new Library.Platform();
        /** The cross menu's tools category; kept here so a rebuilt shelf (screens swapped) still has it. */
        final List<Object> crossTools = new ArrayList<>();
        String query = "";
        /** Title of the results page when it shows a list instead of a search. */
        String listTitle;
        /** B on a list opened from a menu (the problem centre): back to that menu instead of the home page. */
        Runnable listBack;
        /** Names of platform folders the user hid from the home page. */
        final java.util.Set<String> hidden = new java.util.HashSet<>();
        /** The user's own order of the home tiles, by {@link ShelfView#homeKey}; empty for the built-in order. */
        final List<String> homeOrder = new ArrayList<>();
        /** Games and shortcuts the player put on the home page as tiles of their own (game keys, in the order added). */
        final List<String> homePins = new ArrayList<>();
        /** Index the lifted tile came from while it is being moved, or -1. */
        int moveFrom = -1;
        /** How many tiles are lifted together: the one at sel and the ones after it (X adds the next). */
        int moveCount = 1;
        /** The player's own order of games per folder (folder name -> game keys), over the Pegasus or file order. */
        final Map<String, List<String>> gameOrder = new HashMap<>();
        /** Home page by genre instead of by platform. */
        int homeMode;
        /** Space around a game's picture in its tile: 0 fills the tile, 1-3 leave a small, medium or large margin. */
        int tilePad;
        /** The key bar along the bottom is hidden (Settings › Look and sound), giving its room to the games. */
        boolean footerOff;
        /** What START does inside a game list: 0 start the game, 1 the game's menu (like Y), 2 Settings (like on home). */
        int startKey;
        /** L/R in a console's game list turn a page (L2/R2 then change console) instead of changing console. */
        boolean lrPage;
        /** A small note in a corner while games are being read again (or the card is awaited); null when idle. */
        String busy;
        /** Hints left out of the key bar, as FOOT_* bits. */
        int footerHide;
        /** An AI key is set, so holding R asks the AI (shown in the footer). */
        boolean askAi;
        /** One folder per series with at least two games. */
        final List<Library.Platform> series = new ArrayList<>();
        /** The search keyboard is open on the top screen. */
        boolean typing;
        /** One folder per genre (and one for games without a genre), rebuilt with the library. */
        final List<Library.Platform> genres = new ArrayList<>();

        State() {
            recent.name = "recent";
            results.name = "search";
            favorites.name = "favorites";
        }
    }

    /** Columns per zoom step; the last step (0 columns) is the list view. */
    static final int[] ZOOM = {3, 4, 5, 6, 7, 8, 0};
    /** Index of 5 per row, the size before the player picks one. */
    static final int ZOOM_DEFAULT = 2;
    /**
     * Settings → Game grid: rows per screen in a console's games (0: as many as fit, square cells; else the cells are
     * stretched or squashed to fit exactly that many, the pictures staying square in their middle), and the game's name
     * under each picture. Every style with a grid of games uses these; the PSP style is a list and has no grid.
     */
    static int gridRows;
    static boolean gameNames;
    /**
     * Settings: tiles per row on the home page (0: the style's own number) and games per row in a console when the
     * player picked one X does not step through (1, 2, 9-12; 0: X's size). X in a console clears the second.
     */
    static int homeCols, gameCols;
    private static final int BLUE = 0xFF2F8BFF;
    private static final int MENU_ROWS = 8;

    final State st;
    private final Icons icons;
    private final Listener listener;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF(), r2 = new RectF();
    private final Rect src = new Rect();
    private final Path path = new Path();
    private final GestureDetector gd;
    private final OverScroller scroller;
    private final RectF hitHome = new RectF(), hitL = new RectF(), hitR = new RectF(), hitZoom = new RectF(), hitSort = new RectF(),
            hitSearch = new RectF(), hitPrev = new RectF(), hitNext = new RectF();
    private final Runnable redraw = this::invalidate;

    ShelfView(Context c, State st, Icons icons, Listener l) {
        super(c);
        this.st = st;
        this.icons = icons;
        this.listener = l;
        scroller = new OverScroller(c);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { scroller.forceFinished(true); return true; }

            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (st.menu != null) return true;
                if (cross) {
                    float step = crossStep();
                    st.scroll = st.scrollTarget = Math.max(-step / 2, Math.min(maxScroll() + step / 2, st.scroll + (st.current == null ? dx : dy)));
                    swiping = true;
                    invalidate();
                    return true;
                }
                if (paged()) {
                    st.scroll = st.scrollTarget = Math.max(-80 * u(), Math.min(maxScroll() + 80 * u(), st.scroll + dx));
                    swiping = true;
                    invalidate();
                    return true;
                }
                st.scroll = st.scrollTarget = clamp(st.scroll + dy);
                invalidate();
                return true;
            }

            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (st.menu != null) return true;
                if (cross) {
                    swiping = false;
                    crossSnap(st.scroll - (st.current == null ? vx : vy) * 0.2f);
                    return true;
                }
                if (paged()) {
                    swiping = false;
                    int from = Math.round(st.scroll / getWidth());
                    if (Math.abs(vx) > Math.abs(vy)) turnTo(vx < 0 ? (int) Math.floor(st.scroll / getWidth()) + 1 : (int) Math.ceil(st.scroll / getWidth()) - 1);
                    else turnTo(from);
                    return true;
                }
                scroller.fling(0, (int) st.scroll, 0, (int) -vy, 0, 0, 0, (int) maxScroll());
                postInvalidateOnAnimation();
                return true;
            }

            @Override public boolean onSingleTapUp(MotionEvent e) { tap(e.getX(), e.getY()); return true; }

            @Override public void onLongPress(MotionEvent e) { longPress(e.getX(), e.getY()); }
        });
        // the library may have arrived before this view existed (start-up, or back from a game)
        if (st.lib != null && st.genres.isEmpty()) rebuildGenres();
    }

    // ---- state changes ----

    void setLibrary(Library lib, List<Library.Game> recent) {
        st.lib = lib;
        st.message = null;
        rebuildGenres();
        if (st.current != null && isGenre(st.current) && !st.genres.contains(st.current) && !st.series.contains(st.current)) st.current = null;
        // the list read again behind the one already shown (a fresh scan after the saved copy): the player may have
        // moved on meanwhile, so the selection stays on the same platform or tool rather than jumping back
        String was = st.current == null ? homeKey(selected()) : null;
        setRecent(recent);
        if (st.current == null) {
            goHome();
            if (was != null) for (int i = 0; i < st.items.size(); i++) {
                if (!was.equals(homeKey(st.items.get(i)))) continue;
                if (i != st.sel) { st.sel = i; jumpTo(); fireFocus(); }
                break;
            }
        } else fireFocus();
    }


    void setRecent(List<Library.Game> recent) {
        st.recent.games.clear();
        st.recent.games.addAll(recent);
        if (st.current == null && st.lib != null) {
            Object keep = selected();
            rebuildHome();
            st.sel = Math.max(0, st.items.indexOf(keep));
            invalidate();
        }
    }

    private void addTool(Object o) {
        if (!st.hidden.contains("tool:" + toolId(o))) st.items.add(o);
    }

    /** True for the pages that are lists of games from several platforms rather than a platform. */
    boolean isPseudo(Library.Platform p) { return p == st.recent || p == st.results || p == st.favorites || p == st.tools || isGenre(p); }

    static boolean isGenre(Library.Platform p) { return p != null && p.system.equals("GENRE"); }

    /** Sorts every game of the library into the genre folders (after the library or a genre changed). */
    void rebuildGenres() {
        st.genres.clear();
        if (st.lib == null) return;
        Map<String, Library.Platform> by = new HashMap<>();
        List<String> ids = new ArrayList<>(java.util.Arrays.asList(Genres.IDS));
        ids.add("none");
        for (String id : ids) {
            Library.Platform g = new Library.Platform();
            g.name = "genre-" + id;
            g.system = "GENRE";
            g.label = Genres.name(id);
            g.color = Genres.color(id);
            g.art = "folder";
            g.bgArt = "custom";
            // a bundled clay icon for the genre, unless the user picked their own
            if (Theme.asset("consoles/genre-" + id + ".png") != null) g.art = "genre-" + id;
            g.ownIcon = !g.art.equals("folder") || Theme.isCustom(g.name, Theme.CONSOLE);
            by.put(id, g);
            st.genres.add(g);
        }
        java.util.Set<Library.Game> seen = new java.util.HashSet<>();
        for (Library.Platform p : st.lib.platforms) {
            if (p.isCustom() || isNative(p)) continue;
            for (Library.Game g : p.games) if (seen.add(g)) by.get(g.genre == null || Genres.index(g.genre) < 0 ? "none" : g.genre).games.add(g);
        }
        st.genres.removeIf(g -> g.games.isEmpty());
        rebuildSeries();
        if (st.current != null && isGenre(st.current)) {
            for (Library.Platform g : st.genres) if (g.name.equals(st.current.name)) { st.current = g; return; }
            for (Library.Platform g : st.series) if (g.name.equals(st.current.name)) { st.current = g; return; }
        }
    }

    /** Groups the games of every platform by series (a folder needs two games or more). */
    private void rebuildSeries() {
        st.series.clear();
        Map<String, Library.Platform> by = new java.util.LinkedHashMap<>();
        boolean zh = I18n.code().startsWith("zh");
        java.util.Set<Library.Game> seen = new java.util.HashSet<>();
        for (Library.Platform p : st.lib.platforms) {
            if (p.isCustom() || isNative(p)) continue;
            for (Library.Game g : p.games) {
                if (g.series == null || g.series.equals(Series.NONE) || !seen.add(g)) continue;
                String k = Series.norm(g.series);
                if (k.isEmpty()) continue;
                Library.Platform s = by.get(k);
                if (s == null) {
                    s = new Library.Platform();
                    s.name = "series-" + k;
                    s.system = "GENRE";
                    s.label = zh && g.seriesZh != null && !g.seriesZh.equals(Series.NONE) ? g.seriesZh : g.series;
                    s.color = Genres.COLORS[Math.floorMod(k.hashCode(), Genres.COLORS.length)];
                    s.art = "folder";
                    s.bgArt = "custom";
                    s.ownIcon = Theme.isCustom(s.name, Theme.CONSOLE);
                    by.put(k, s);
                }
                s.games.add(g);
            }
        }
        for (Library.Platform s : by.values()) if (s.games.size() >= 2) st.series.add(s);
        st.series.sort((a, b) -> b.games.size() != a.games.size() ? b.games.size() - a.games.size() : a.label.compareTo(b.label));
    }

    /** The folders the home page shows, in its own order: platforms, or genres in genre mode. */
    private List<Library.Platform> homePlatforms() {
        List<Library.Platform> out = new ArrayList<>();
        if (st.lib == null) return out;
        if (st.homeMode == 0) {
            for (Library.Platform p : st.lib.platforms) if (!st.hidden.contains(p.name)) out.add(p);
            return out;
        }
        for (Library.Platform p : st.lib.platforms) if (p.isCustom() && !st.hidden.contains(p.name)) out.add(p);
        for (Library.Platform p : st.homeMode == 2 ? st.series : st.genres) if (!st.hidden.contains(p.name)) out.add(p);
        for (Library.Platform p : st.lib.platforms) if (isNative(p) && !st.hidden.contains(p.name)) out.add(p);
        return out;
    }

    /** The games put on the home page, found in their own platforms (a removed one is simply left out). */
    private List<Library.Game> pinnedGames() {
        List<Library.Game> out = new ArrayList<>();
        if (st.lib == null || st.homePins.isEmpty()) return out;
        Map<String, Library.Game> byKey = new HashMap<>();
        for (Library.Platform p : st.lib.platforms) {
            if (p.isCustom()) continue;
            for (Library.Game g : p.games) if (st.homePins.contains(g.key())) byKey.putIfAbsent(g.key(), g);
        }
        for (String k : st.homePins) { Library.Game g = byKey.get(k); if (g != null) out.add(g); }
        return out;
    }

    boolean isPinned(Library.Game g) { return st.homePins.contains(g.key()); }

    /** SELECT on the home page: platforms ⇄ genres. */
    void toggleHomeMode() {
        st.homeMode = (st.homeMode + 1) % 3;
        if (st.homeMode != 0 && st.genres.isEmpty()) rebuildGenres();
        st.lastSel.remove("#home");
        listener.onHomeMode(st.homeMode);
        goHome();
    }

    private void rebuildHome() {
        st.items.clear();
        // every built-in tile can be hidden (hidden set holds "tool:<id>"); START still opens Settings
        if (!st.recent.games.isEmpty()) {
            addTool(CONTINUE);
            addTool(st.recent);
        }
        if (!st.favorites.games.isEmpty()) addTool(st.favorites);
        st.items.addAll(homePlatforms());
        if (st.homeMode == 0) st.items.addAll(pinnedGames());
        addTool(ADD);
        addTool(SEARCH);
        addTool(STATS);
        addTool(STORAGE);
        addTool(RANDOM);
        addTool(SETTINGS);
        addTool(DESKTOP);
        List<Object> ordered = inHomeOrder(st.items);
        st.items.clear();
        st.items.addAll(ordered);
        st.crossTools.clear();
        if (cross) {
            // cross menu: the tools become one category at the end of the row, as on the handheld
            for (Object o : ordered) if (isDockTool(o)) st.crossTools.add(o);
            st.items.removeAll(st.crossTools);
            if (!st.crossTools.isEmpty()) st.items.add(st.tools);
        } else if (pages) {
            // channel pages: the tools go to the dock after the grid, in their own order
            List<Object> dock = new ArrayList<>();
            for (Object o : ordered) if (isDockTool(o)) dock.add(o);
            st.items.removeAll(dock);
            st.items.addAll(dock);
        }
    }

    /** Stable key of a home tile: "tool:<id>" for the built-in ones, "p:<name>" for platforms and folders. */
    String homeKey(Object o) {
        String id = toolId(o);
        if (id != null) return "tool:" + id;
        if (o instanceof Library.Game) return "g:" + ((Library.Game) o).key();
        return o instanceof Library.Platform ? "p:" + ((Library.Platform) o).name : null;
    }

    /** The tiles in the user's order; tiles it does not mention yet (a new folder) keep their built-in place. */
    private List<Object> inHomeOrder(List<Object> def) {
        if (st.homeOrder.isEmpty()) return new ArrayList<>(def);
        Map<String, Object> byKey = new HashMap<>();
        for (Object o : def) byKey.put(homeKey(o), o);
        List<Object> out = new ArrayList<>();
        for (String k : st.homeOrder) {
            Object o = byKey.remove(k);
            if (o != null) out.add(o);
        }
        for (int i = 0; i < def.size(); i++) {
            Object o = def.get(i);
            if (byKey.containsKey(homeKey(o))) out.add(Math.min(i, out.size()), o);
        }
        return out;
    }

    // ---- moving home tiles: hold A (or long-press) to lift a tile, move it, A or release to drop, B to cancel ----

    private static final long HOLD_MS = 550;
    private boolean aHeld;
    private List<Object> beforeMove;
    private final Runnable lift = () -> { if (aHeld) startMove(); };

    boolean moving() { return st.moveFrom >= 0; }

    /** A tile lifted along with the selected one (not the selected one itself). */
    private boolean inBlock(int i) { return moving() && i > st.sel && i < st.sel + st.moveCount; }

    /** X while moving: the next tile joins the lifted ones, so a run of tiles moves together. */
    private void growBlock() {
        int end = docked() ? (st.sel < gridN() ? gridN() : st.items.size()) : st.items.size();   // the grid and the dock stay apart
        if (st.sel + st.moveCount >= end || st.items.get(st.sel + st.moveCount) == ADD_CUT) return;
        st.moveCount++;
        listener.onCue(Sfx.OPEN);
        invalidate();
    }

    private void startMove() {
        if ((st.current != null && !canReorder()) || st.menu != null || selected() == null || selected() == ADD_CUT) return;
        st.moveFrom = st.sel;
        st.moveCount = 1;
        beforeMove = new ArrayList<>(st.items);
        listener.onCue(Sfx.OPEN);
        invalidate();
    }

    /** Moves the lifted tile to index {@code to}, the others close up around it. */
    private void moveTileTo(int to) {
        to = clampSel(to);
        int n = Math.max(1, st.moveCount);
        if (docked()) { int gn = gridN(); to = st.sel < gn ? Math.min(to, gn - n) : Math.max(to, gn); }
        if (n > 1) to = Math.max(0, Math.min(to, st.items.size() - n));   // the whole run stays on the list
        if (to == st.sel) return;
        List<Object> run = new ArrayList<>(st.items.subList(st.sel, st.sel + n));
        st.items.subList(st.sel, st.sel + n).clear();
        st.items.addAll(to, run);
        st.sel = to;
        listener.onCue(Sfx.MOVE);
        ensureVisible();
        invalidate();
    }

    private void endMove(boolean keep) {
        if (!moving()) return;
        Object o = selected();
        if (!keep && beforeMove != null) {
            st.items.clear();
            st.items.addAll(beforeMove);
            st.sel = clampSel(st.items.indexOf(o));
        }
        st.moveFrom = -1;
        st.moveCount = 1;
        beforeMove = null;
        listener.onCue(keep ? Sfx.OPEN : Sfx.BACK);
        if (keep && st.current != null) {
            // a folder's games: the whole order is kept, by game key
            List<String> order = new ArrayList<>();
            for (Object it : st.items) if (it instanceof Library.Game) order.add(((Library.Game) it).key());
            st.gameOrder.put(st.current.name, order);
            listener.onGameOrder(st.current.name, String.join("\n", order));
        } else if (keep) {
            // visible tiles in their new order, then the hidden or absent ones where they were
            List<String> order = new ArrayList<>();
            for (Object it : st.items) order.add(homeKey(it));
            for (String k : st.homeOrder) if (!order.contains(k)) order.add(k);
            st.homeOrder.clear();
            st.homeOrder.addAll(order);
            listener.onHomeOrder(String.join("\n", order));
        }
        ensureVisible();
        fireFocus();
    }

    /** A key released: on the home page A opens on release, so that holding it can lift the tile instead. */
    boolean onKeyUp(int code) {
        if (code != KeyEvent.KEYCODE_BUTTON_A && code != KeyEvent.KEYCODE_ENTER && code != KeyEvent.KEYCODE_DPAD_CENTER) return false;
        if (!aHeld) return false;
        aHeld = false;
        removeCallbacks(lift);
        if (!moving()) activate();
        return true;
    }

    /** True while A is held down on the home page (its key repeats are swallowed). */
    boolean holdingA() { return aHeld; }

    void goHome() {
        if (st.lib == null) return;
        Library.Platform was = st.current;
        if (st.current != null) st.lastSel.put(st.current.name, st.sel);
        st.current = null;
        rebuildHome();
        // cross menu: back on the row at the platform that was open (L/R may have moved on from the one opened)
        if (cross && was != null && st.items.contains(was)) st.lastSel.put("#home", st.items.indexOf(was));
        rowItems.clear();
        rowItems.addAll(st.items);
        previewOf = null;
        Integer s = st.lastSel.get("#home");
        st.sel = clampSel(s != null ? s : 0);
        jumpTo();
        fireFocus();
    }

    void open(Library.Platform pl) {
        st.lastSel.put(st.current == null ? "#home" : st.current.name, st.sel);
        st.current = pl;
        st.items.clear();
        if (pl == st.tools) st.items.addAll(st.crossTools); else st.items.addAll(arranged(pl));
        if ("SHORTCUTS".equals(pl.system) && !cross) st.items.add(ADD_CUT);
        Integer s = st.lastSel.get(pl.name);
        st.sel = clampSel(s != null ? s : 0);
        jumpTo();
        fireFocus();
    }

    /** Opens the platform with this name (after the library was replaced), cursor at {@code sel}. */
    void openByName(String name, int sel) {
        for (Library.Platform p : st.lib.platforms) {
            if (!p.name.equals(name)) continue;
            open(p);
            st.sel = clampSel(sel);
            jumpTo();
            fireFocus();
            return;
        }
    }

    /** The platform's games after the language filter and the chosen sort order. */
    private List<Library.Game> arranged(Library.Platform pl) {
        List<Library.Game> gs = new ArrayList<>();
        for (Library.Game g : pl.games) if (st.langFilter == null || pl == st.recent || langOf(g).equals(st.langFilter)) gs.add(g);
        if (pl == st.recent || pl == st.results) return gs;
        switch (st.sortMode) {
            case SORT_NAME: {
                Collator col = Collator.getInstance(Locale.forLanguageTag(I18n.code()));
                gs.sort((a, b) -> col.compare(a.title, b.title));
                break;
            }
            case SORT_RECENT:
            case SORT_PLAYTIME: {
                Map<Library.Game, Long> v = new HashMap<>();
                for (Library.Game g : gs) v.put(g, listener.sortValue(g, st.sortMode));
                gs.sort((a, b) -> Long.compare(v.get(b), v.get(a))); // stable: unplayed keep their order
                break;
            }
            default:
                List<String> own = st.gameOrder.get(pl.name);
                if (own != null && !own.isEmpty()) return inOwnOrder(gs, own);
                break;
        }
        return gs;
    }

    /** Games in the player's order; games it does not mention yet (copied in later) keep their place among the rest. */
    private static List<Library.Game> inOwnOrder(List<Library.Game> def, List<String> order) {
        Map<String, Library.Game> byKey = new HashMap<>();
        for (Library.Game g : def) byKey.putIfAbsent(g.key(), g);
        List<Library.Game> out = new ArrayList<>();
        // by identity: two games can share a key (the same file on two storages), and neither may get lost
        java.util.Set<Library.Game> placed = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (String k : order) {
            Library.Game g = byKey.remove(k);
            if (g != null) { out.add(g); placed.add(g); }
        }
        for (int i = 0; i < def.size(); i++) {
            Library.Game g = def.get(i);
            if (!placed.contains(g)) out.add(Math.min(i, out.size()), g);
        }
        return out;
    }

    /** Whether the open folder's games can be put in the player's own order (its default order, nothing filtered). */
    boolean canReorder() {
        Library.Platform pl = st.current;
        return pl != null && !isPseudo(pl) && st.sortMode == SORT_DEFAULT && st.langFilter == null && st.items.size() > 1;
    }

    /** Whether the folder has an order of the player's own. */
    boolean hasOwnOrder(Library.Platform pl) {
        List<String> o = st.gameOrder.get(pl.name);
        return o != null && !o.isEmpty();
    }

    /** Back to the folder's own order (Pegasus or file names). */
    void resetGameOrder(Library.Platform pl) {
        st.gameOrder.remove(pl.name);
        listener.onGameOrder(pl.name, "");
        if (st.current == pl) reopenKeeping();
    }

    /** "简", "繁" or "英" from a tag in the title or file name such as "(简)" or "汉化", else "". */
    static String langOf(Library.Game g) {
        String s = g.title + " " + (g.file == null ? "" : g.file);
        if (s.contains("(简)") || s.contains("（简）") || s.contains("[简]") || s.contains("汉化") || s.contains("中文")) return "简";
        if (s.contains("(繁)") || s.contains("（繁）") || s.contains("[繁]") || s.contains("漢化")) return "繁";
        if (s.contains("(英)") || s.contains("（英）") || s.contains("[英]")) return "英";
        return "";
    }

    private void cycle(int d) {
        if (st.lib == null || st.lib.platforms.isEmpty()) return;
        List<Object> all = new ArrayList<>(homePlatforms());
        List<Library.Platform> ps = new ArrayList<>();
        for (Object o : inHomeOrder(all)) ps.add((Library.Platform) o);
        if (ps.isEmpty()) return;
        int i = st.current == null ? -1 : ps.indexOf(st.current);
        int n = i + d;
        if (n < -1) n = ps.size() - 1;
        if (n >= ps.size()) n = -1;
        if (n == -1) goHome(); else open(ps.get(n));
    }

    private boolean listView() { return st.current != null && ZOOM[st.zoom] == 0; }

    private int cols() {
        if (cross) return st.current == null ? Math.max(1, st.items.size()) : 1;
        // a wide screen (the large one, swapped) takes five folders a row, so more than one row and a half shows
        if (st.current == null) return homeCols > 0 ? homeCols : autoHomeCols();
        return listView() ? 1 : gameCols > 0 ? gameCols : ZOOM[st.zoom];
    }

    /** The style's own number of home tiles a row (Settings › Game grid › Home tiles per row: Auto). */
    private int autoHomeCols() { return pages || getWidth() >= getHeight() * 1.6f ? (getWidth() >= getHeight() * 1.25f ? 5 : 4) : 3; }

    private int clampSel(int i) { return Math.max(0, Math.min(i, st.items.size() - 1)); }

    Object selected() { return st.sel >= 0 && st.sel < st.items.size() ? st.items.get(st.sel) : null; }

    boolean menuOpen() { return st.menu != null; }

    private void setSel(int i) {
        i = clampSel(i);
        if (i == st.sel) return;
        listener.onCue(Sfx.MOVE);
        st.sel = i;
        ensureVisible();
        fireFocus();
    }

    private void move(int dx, int dy) {
        if (st.items.isEmpty()) return;
        if (cross) { crossMove(dx, dy); return; }
        if (listView() && dx != 0) {
            // one column: left/right turn a page
            int page = Math.max(1, (int) (viewH() / cellH()));
            setSel(st.sel + dx * page);
            return;
        }
        if (paged()) { movePaged(dx, dy); return; }
        int c = cols(), n = st.items.size(), i = st.sel + dx;
        if (dy != 0) {
            int ni = i + dy * c;
            if (ni >= n) ni = (i / c < (n - 1) / c) ? n - 1 : i; // partial last row
            if (ni < 0) ni = i;
            i = ni;
        }
        setSel(i);
    }

    private void movePaged(int dx, int dy) {
        int gn = gridN();
        if (docked() && st.sel >= gn) {
            // in the dock: along it, or up into the grid where we left it
            if (dx != 0) { int ni = st.sel + dx; if (ni >= gn && ni < st.items.size()) setSel(ni); }
            else if ((ios() ? dy < 0 : dy > 0) && gn > 0) {
                int pg = Math.round(st.scroll / getWidth());
                int back = pageOf(lastGridSel) == pg ? lastGridSel : Math.min(gn - 1, pg * perPage());
                setSel(back);
            }
            return;
        }
        int c = cols(), per = perPage(), n = gn;
        int pg = pageOf(st.sel), k = st.sel % per, col = k % c, row = k / c;
        if (dx != 0) {
            col += dx;
            if (col < 0) { if (pg == 0) return; pg--; col = c - 1; }
            else if (col >= c) { if ((pg + 1) * per >= n) return; pg++; col = 0; }
        }
        if (dy != 0) {
            row += dy;
            if (ios() && dy > 0 && (row >= pageRowsN() || pg * per + row * c + col >= n)) {
                // down off the grid: the nearest tool in the dock
                if (n >= st.items.size()) return;
                lastGridSel = st.sel;
                tileRect(st.sel, r);
                float x = r.centerX();
                int best = n;
                for (int i = n; i < st.items.size(); i++) {
                    dockRect(i, r2);
                    dockRect(best, r);
                    if (Math.abs(r2.centerX() - x) < Math.abs(r.centerX() - x)) best = i;
                }
                setSel(best);
                return;
            }
            if (row >= pageRowsN() || (dy > 0 && pg * per + row * c + col >= n)) return;
            if (row < 0 && ios()) return;
            if (row < 0) {
                // up off the grid: the nearest tool button along the top
                if (!docked() || n >= st.items.size()) return;
                lastGridSel = st.sel;
                tileRect(st.sel, r);
                float x = r.centerX();
                int best = n;
                for (int i = n; i < st.items.size(); i++) {
                    dockRect(i, r2);
                    dockRect(best, r);
                    if (Math.abs(r2.centerX() - x) < Math.abs(r.centerX() - x)) best = i;
                }
                setSel(best);
                return;
            }
        }
        int ni = pg * per + row * c + col;
        if (ni >= n) {
            // an empty slot on the last page: the last tile, unless that is where we already are
            if (dy > 0) return;
            ni = n - 1;
        }
        setSel(ni);
    }

    /** Pages: turn one page (L/R on the touch screen's arrows, or a swipe). */
    private void turnPage(int d) {
        int pg = Math.max(0, Math.min(pageCount() - 1, pageOf(st.sel) + d));
        if (pg == pageOf(st.sel)) { st.scrollTarget = clamp(pg * (float) getWidth()); invalidate(); return; }
        int k = st.sel % perPage();
        setSel(Math.min(gridN() - 1, pg * perPage() + k));
    }

    private void activate() {
        Object o = selected();
        listener.onCue(o instanceof Library.Game || o == CONTINUE ? Sfx.LAUNCH : Sfx.OPEN);
        if (o == CONTINUE) { if (!st.recent.games.isEmpty()) listener.onActivate(st.recent.games.get(0)); }
        else if (o == SETTINGS) listener.onSettings();
        else if (o == DESKTOP) listener.onOpenDesktop();
        else if (o == STATS) listener.onStats();
        else if (o == STORAGE) listener.onStorageTile();
        else if (o == RANDOM) listener.onRandom();
        else if (o == SEARCH) listener.onSearch();
        else if (o == ADD) listener.onAddFolder();
        else if (o == ADD_CUT) listener.onAddShortcut();
        else if (o instanceof Library.Platform) open((Library.Platform) o);
        else if (o instanceof Library.Game) listener.onActivate((Library.Game) o);
    }

    private void zoom() {
        if (st.current == null || cross) return;
        if (gameCols > 0) {
            // from a size picked in Settings, X goes on from the nearest of its own steps
            gameCols = 0;
            getContext().getSharedPreferences("duo", android.content.Context.MODE_PRIVATE).edit().putInt("gridCols", 0).apply();
        }
        st.zoom = (st.zoom + 1) % ZOOM.length;
        // kept, so the launcher opens with the size last picked
        getContext().getSharedPreferences("duo", android.content.Context.MODE_PRIVATE).edit().putInt("gridZoom", st.zoom).apply();
        jumpTo();
        invalidate();
    }

    /** "5 per row", or the list view. */
    static String zoomName(int z) {
        if (gameCols > 0 && ZOOM[z] != 0) return I18n.f(S.PER_ROW, gameCols);
        return ZOOM[z] == 0 ? t(S.LIST_VIEW) : I18n.f(S.PER_ROW, ZOOM[z]);
    }

    private static final S[] SORT_LABELS = {S.SORT_DEFAULT, S.SORT_NAME, S.SORT_RECENT, S.SORT_PLAYTIME};

    /** SELECT: sort order (applies to every platform) and language filter. */

    private char shownLetter;
    private long letterUntil;
    private final Runnable hideLetter = this::invalidate;

    /**
     * L2 / R2: in a list sorted by name, the next (or previous) first letter; otherwise a page. A letter is looked
     * for along the list, never wherever it falls: in any other order the same letter is scattered, and jumping to
     * it sent the selection back and forth.
     */
    private void shoulderJump(int dir) {
        if (st.current != null && st.sortMode == 1) { jumpLetter(dir); return; }
        if (st.items.isEmpty()) return;
        if (paged()) { turnPage(dir); return; }
        if (st.current != null) setSel(clampSel(st.sel + dir * listPage()));
    }

    /**
     * The home page's shoulder buttons scroll it: L/R a page, L2/R2 to the first or last tile. They used to open the
     * first or last console whatever tile was chosen, which players took for a mistake. In the PSP style L/R step
     * along its row of categories, one at a time like left and right, and L2/R2 go to the ends of that row.
     */
    private boolean homeShoulders() { return st.current == null && !cross; }

    private void homePage(int dir) {
        if (st.items.isEmpty()) return;
        if (paged()) { turnPage(dir); return; }
        int to = clampSel(st.sel + dir * Math.max(cols(), perPage()));
        if (to != st.sel) { listener.onCue(Sfx.MOVE); setSel(to); }
    }

    private void homeEnd(int dir) {
        if (st.items.isEmpty()) return;
        // the last console, not the last button of a dock under the grid
        int to = dir < 0 ? 0 : Math.max(0, (cross ? st.items.size() : gridN()) - 1);
        if (to != st.sel) { listener.onCue(Sfx.MOVE); setSel(to); }
    }

    /** The player chose L/R to turn pages in a console's game list (the home page keeps L/R for consoles). */
    private boolean pageKeys() { return st.lrPage && st.current != null; }

    /** One page of a game list, by the page dots in the paged styles or by a screenful of rows. */
    private void turnListPage(int dir) {
        if (st.items.isEmpty()) return;
        if (paged()) turnPage(dir);
        else setSel(clampSel(st.sel + dir * listPage()));
    }

    /** Games in one screenful of a scrolled list: in the PSP style's column, as many as its spacing fits. */
    private int listPage() { return cross ? Math.max(1, (int) (viewH() / crossStep())) : perPage(); }

    private void jumpLetter(int dir) {
        if (st.current == null || st.items.isEmpty()) return;
        Object cur = selected();
        if (!(cur instanceof Library.Game)) return;
        char here = listener.initial((Library.Game) cur);
        int n = st.items.size(), at = -1;
        if (dir > 0) {
            // the first game after this letter's run; past the end, back to the first game
            for (int i = st.sel + 1; i < n && at < 0; i++)
                if (st.items.get(i) instanceof Library.Game && listener.initial((Library.Game) st.items.get(i)) != here) at = i;
            for (int i = 0; i < n && at < 0; i++) if (st.items.get(i) instanceof Library.Game) at = i;
        } else {
            // the start of the run before this letter's run (or of this run, when not at its start yet)
            int i = st.sel;
            while (i - 1 >= 0 && st.items.get(i - 1) instanceof Library.Game && listener.initial((Library.Game) st.items.get(i - 1)) == here) i--;
            if (i == st.sel || i < 0) {
                int j = i - 1;
                if (j < 0 || !(st.items.get(j) instanceof Library.Game)) j = n - 1;   // before the first: the last run
                if (!(st.items.get(j) instanceof Library.Game)) return;
                char c = listener.initial((Library.Game) st.items.get(j));
                while (j - 1 >= 0 && st.items.get(j - 1) instanceof Library.Game && listener.initial((Library.Game) st.items.get(j - 1)) == c) j--;
                i = j;
            }
            at = i;
        }
        if (at < 0) return;
        char best = listener.initial((Library.Game) st.items.get(at));
        setSel(at);
        shownLetter = best;
        letterUntil = SystemClock.uptimeMillis() + 700;
        removeCallbacks(hideLetter);
        postDelayed(hideLetter, 720);
        invalidate();
    }

    /** The letter just jumped to, big in the middle of the grid for a moment. */
    private void drawLetter(Canvas c) {
        if (shownLetter == 0 || SystemClock.uptimeMillis() > letterUntil) return;
        float u = u(), s = 150 * u, cx = getWidth() / 2f, cy = headerH() + viewH() / 2;
        r2.set(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
        p.setColor(0xB0202A36);
        c.drawRoundRect(r2, 30 * u, 30 * u, p);
        text(c, String.valueOf(shownLetter), cx, cy + 34 * u, 96 * u, 0xFFFFFFFF, true, Paint.Align.CENTER);
    }

    private void sort() {
        if (st.current == null) { toggleHomeMode(); return; }
        if (st.current == st.recent) return;
        Menu m = new Menu(t(S.SORT_FILTER), null);
        for (int i = 0; i < SORT_LABELS.length; i++) {
            int mode = i;
            m.add(t(S.SORT) + " · " + t(SORT_LABELS[i]), st.sortMode == i, () -> { st.sortMode = mode; reopenKeeping(); });
        }
        m.add(t(S.LANGUAGE) + " · " + t(S.ALL), st.langFilter == null, () -> { st.langFilter = null; reopenKeeping(); });
        for (int i = 0; i < LANG_TAGS.length; i++) {
            String tag = LANG_TAGS[i];
            m.add(t(S.LANGUAGE) + " · " + tag + "  " + I18n.NAMES[i], tag.equals(st.langFilter), () -> { st.langFilter = tag; reopenKeeping(); });
        }
        m.sel = st.sortMode;
        showMenu(m);
    }

    /** Rebuilds the current page after a sort/filter change, keeping the selected game when it is still there. */
    private void reopenKeeping() {
        Object keep = selected();
        Library.Platform cur = st.current;
        st.menu = null;
        st.lastSel.put(cur.name, 0);
        st.current = null;
        open(cur);
        int i = st.items.indexOf(keep);
        if (i >= 0) { st.sel = i; jumpTo(); }
        fireFocus();
    }

    // ---- menus ----

    void showMenu(Menu m) {
        if (m.page != null) m = m.page;   // a category is shown as its page
        st.menu = m;
        menuScrollToSel();
        invalidate();
    }

    void closeMenu() {
        st.menu = null;
        fireFocus();
    }

    private void menuBack() {
        if (st.menu.onBack != null) { st.menu.onBack.run(); return; }
        Menu up = st.menu.parent;
        if (up != null && up.page != null) up = up.page;   // back from a submenu lands on its settings page
        st.menu = up;
        if (st.menu == null) fireFocus(); else invalidate();
    }

    private void menuPick() {
        Menu m = st.menu;
        if (m.isPage()) {
            if (!m.inRows) { if (!m.tabs.get(m.tab).labels.isEmpty()) m.inRows = true; invalidate(); return; }
            m = m.tabs.get(m.tab);
            if (m.labels.isEmpty()) return;
        }
        Runnable a = m.actions.get(m.sel);
        if (a != null) a.run();
        invalidate();
    }

    private void menuScrollToSel() {
        Menu m = st.menu;
        if (m == null) return;
        if (m.isPage()) {
            Menu t = m.tabs.get(m.tab);
            int rows = pageRows();
            if (t.sel < t.top) t.top = t.sel;
            if (t.sel >= t.top + rows) t.top = t.sel - rows + 1;
            return;
        }
        if (m.sel < m.top) m.top = m.sel;
        if (m.sel >= m.top + MENU_ROWS) m.top = m.sel - MENU_ROWS + 1;
    }

    /** Keys on a settings page: the category list on the left, its rows on the right. */
    private boolean pageKey(int code) {
        Menu m = st.menu;
        Menu t = m.tabs.get(m.tab);
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN: {
                int d = code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1;
                if (m.inRows) {
                    int n = Math.max(0, Math.min(t.labels.size() - 1, t.sel + d));
                    if (n != t.sel) listener.onCue(Sfx.MOVE);
                    t.sel = n;
                } else {
                    setTab(m, m.tab + d);
                }
                menuScrollToSel();
                invalidate();
                return true;
            }
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_BUTTON_R1:
                setTab(m, m.tab + (code == KeyEvent.KEYCODE_BUTTON_L1 ? -1 : 1));
                menuScrollToSel();
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (!m.inRows && !t.labels.isEmpty()) { m.inRows = true; listener.onCue(Sfx.MOVE); invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (m.inRows) { m.inRows = false; listener.onCue(Sfx.MOVE); invalidate(); }
                return true;
            case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_BUTTON_START:
                listener.onCue(Sfx.OPEN);
                menuPick();
                return true;
            case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE:
                listener.onCue(Sfx.BACK);
                if (m.inRows) { m.inRows = false; invalidate(); } else menuBack();
                return true;
            default:
                return true;
        }
    }

    private void setTab(Menu m, int i) {
        int n = Math.max(0, Math.min(m.tabs.size() - 1, i));
        if (n == m.tab) return;
        listener.onCue(Sfx.MOVE);
        m.tab = n;
        if (m.onTab != null) m.onTab.accept(n);
    }

    /** Rows of a category that fit on the page. */
    private int pageRows() {
        RectF a = new RectF();
        pageRowsArea(a);
        return Math.max(1, (int) (a.height() / menuRowH()));
    }

    private void pageRowsArea(RectF out) {
        float u = u();
        out.set(pageSplit() + 18 * u, 128 * u, getWidth() - 40 * u, getHeight() - footerH() - 28 * u);
        // a category with explained rows keeps a line at the bottom of its card for the explanation
        Menu m = st.menu;
        if (m != null && m.isPage() && !m.tabs.get(m.tab).hints.isEmpty()) out.bottom -= 88 * u;
    }

    private float pageSplit() { return 40 * u() + 340 * u(); }

    /** Settings: the categories on a card at the left, the rows of one on a card at the right, on the home backdrop. */
    /** The settings page lays the start page's glass faintly behind its cards. */
    static boolean pageGlass = true;

    private void drawPage(Canvas c) {
        float u = u(), w = getWidth(), h = getHeight();
        Menu m = st.menu;
        p.setAlpha(255);   // the paint still has the last colour of the frame before, which may be see-through
        p.setShader(new LinearGradient(0, 0, 0, h, Palette.shelfTop(), Palette.shelfBottom(), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        // the start page's glass, very faint, so the cards keep the eye (switch: settings glass)
        Bitmap glass = pageGlass ? Theme.toolBackground("launcher") : null;
        if (glass != null) {
            float k = Math.max(w / glass.getWidth(), h / glass.getHeight());
            float gw = glass.getWidth() * k, gh = glass.getHeight() * k;
            src.set(0, 0, glass.getWidth(), glass.getHeight());
            RectF gr = new RectF((w - gw) / 2, (h - gh) / 2, (w + gw) / 2, (h + gh) / 2);
            p.setAlpha(Palette.dark ? 110 : 140);
            p.setFilterBitmap(true);
            c.drawBitmap(glass, src, gr, p);
            p.setAlpha(255);
        }
        Menu t = m.tabs.get(m.tab);
        // title: "Settings" and the category shown
        text(c, m.title, 44 * u, 74 * u, 38 * u, Palette.text(), true, Paint.Align.LEFT);
        float tx = 44 * u + measure(m.title, 38 * u) + 22 * u;
        p.setColor(t.color);
        c.drawCircle(tx + 9 * u, 61 * u, 9 * u, p);
        text(c, ellipsize(t.title, w * 0.45f, 28 * u), tx + 28 * u, 72 * u, 28 * u, Palette.text2(), true, Paint.Align.LEFT);
        if (m.subtitle != null)
            text(c, m.subtitle, w - 44 * u, 72 * u, 22 * u, Palette.text3(), false, Paint.Align.RIGHT);

        float rowH = menuRowH(), split = pageSplit(), bottom = h - footerH() - 20 * u;
        // the categories
        RectF left = new RectF(28 * u, 112 * u, split, bottom);
        card(c, left, 26 * u, Palette.card());
        for (int i = 0; i < m.tabs.size(); i++) {
            Menu tb = m.tabs.get(i);
            float y = left.top + 14 * u + i * rowH;
            r2.set(left.left + 12 * u, y, left.right - 12 * u, y + rowH - 8 * u);
            boolean on = i == m.tab;
            if (on) {
                p.setColor(m.inRows ? (tb.color & 0x00FFFFFF) | 0x2A000000 : tb.color);
                c.drawRoundRect(r2, 18 * u, 18 * u, p);
            }
            p.setColor(on && !m.inRows ? 0xFFFFFFFF : tb.color);
            c.drawCircle(r2.left + 30 * u, r2.centerY(), 10 * u, p);
            int fg = on && !m.inRows ? 0xFFFFFFFF : Palette.text();
            text(c, ellipsize(tb.title, r2.width() - 70 * u, 27 * u), r2.left + 56 * u, r2.centerY() + 10 * u, 27 * u, fg, on, Paint.Align.LEFT);
        }
        // the rows, as one card with lines between them
        RectF area = new RectF();
        pageRowsArea(area);
        int rows = Math.min(pageRows(), t.labels.size() - t.top);
        RectF right = new RectF(area.left - 6 * u, left.top, area.right + 12 * u, bottom);
        card(c, right, 26 * u, Palette.card());
        for (int k = 0; k < rows; k++) {
            int i = t.top + k;
            float y = area.top + k * rowH - 2 * u;
            r2.set(area.left + 6 * u, y, area.right, y + rowH - 8 * u);
            boolean on = m.inRows && i == t.sel;
            if (on) {
                p.setColor(Palette.accent());
                c.drawRoundRect(r2, 18 * u, 18 * u, p);
            } else if (k > 0 && !(m.inRows && i - 1 == t.sel)) {
                p.setColor(Palette.footerLine());
                c.drawRect(r2.left + 20 * u, y - 5 * u, r2.right - 20 * u, y - 3 * u, p);
            }
            String label = t.labels.get(i), value = null;
            int dot = label.indexOf("  ·  ");
            if (dot > 0) { value = label.substring(dot + 5); label = label.substring(0, dot); }
            int fg = on ? 0xFFFFFFFF : Palette.text();
            float lx = r2.left + 26 * u, rx = r2.right - 24 * u;
            if (t.toggles.contains(i)) {
                // a switch instead of "On ✓"
                boolean v = t.marks.get(i);
                float sw = 64 * u, sh = 36 * u;
                RectF tr = new RectF(rx - sw, r2.centerY() - sh / 2, rx, r2.centerY() + sh / 2);
                p.setColor(v ? (on ? 0xFFFFFFFF : Palette.accent()) : on ? 0x66FFFFFF : Palette.footerLine());
                c.drawRoundRect(tr, sh / 2, sh / 2, p);
                p.setColor(v ? (on ? Palette.accent() : 0xFFFFFFFF) : 0xFFFFFFFF);
                c.drawCircle(v ? tr.right - sh / 2 : tr.left + sh / 2, tr.centerY(), sh / 2 - 5 * u, p);
                rx = tr.left - 18 * u;
                value = null;
            } else if (t.marks.get(i)) {
                text(c, "✓", rx, r2.centerY() + 11 * u, 28 * u, on ? 0xFFFFFFFF : Palette.accent(), true, Paint.Align.RIGHT);
                rx -= 40 * u;
            } else if (t.actions.get(i) != null) {
                text(c, "›", rx, r2.centerY() + 12 * u, 36 * u, on ? 0xFFFFFFFF : Palette.text3(), false, Paint.Align.RIGHT);
                rx -= 34 * u;
            }
            float lw = Math.min(measure(label, 27 * u), (rx - lx) * (value == null ? 1f : 0.6f));
            text(c, ellipsize(label, lw + 1, 27 * u), lx, r2.centerY() + 10 * u, 27 * u, fg, on, Paint.Align.LEFT);
            if (value != null)
                text(c, ellipsize(value, rx - lx - lw - 30 * u, 24 * u), rx, r2.centerY() + 9 * u, 24 * u, on ? 0xDDFFFFFF : Palette.text3(), false, Paint.Align.RIGHT);
        }
        if (t.top > 0) text(c, "▲", (area.left + area.right) / 2, right.top + 14 * u, 16 * u, Palette.text3(), false, Paint.Align.CENTER);
        if (t.top + rows < t.labels.size()) text(c, "▼", (area.left + area.right) / 2, t.hints.isEmpty() ? right.bottom - 4 * u : area.bottom + 16 * u, 16 * u, Palette.text3(), false, Paint.Align.CENTER);
        // what the row under the cursor does, at the bottom of the card
        if (!t.hints.isEmpty()) {
            String hint = m.inRows ? t.hints.get(t.sel) : null;
            p.setColor(Palette.footerLine());
            c.drawRect(area.left + 20 * u, area.bottom + 22 * u, area.right - 8 * u, area.bottom + 24 * u, p);
            if (hint != null) {
                List<String> ls = wrap(hint, area.width() - 40 * u, 22 * u, 2);
                for (int k = 0; k < ls.size(); k++)
                    text(c, ls.get(k), area.left + 26 * u, area.bottom + 56 * u + k * 29 * u, 22 * u, Palette.text3(), false, Paint.Align.LEFT);
            }
        }
        // the keys, like the home footer
        float top = h - footerH(), cy = top + footerH() / 2, x = pad();
        p.setColor(Palette.footer());
        c.drawRect(0, top, w, h, p);
        p.setColor(Palette.footerLine());
        c.drawRect(0, top, w, top + 2 * u, p);
        x = hintItem(c, x, cy, "A", t(S.OPEN));
        x = hintItem(c, x, cy, "B", t(S.BACK));
        hintItem(c, x, cy, "L/R", t(S.PAGE_TABS));
    }

    /** Y: emulator choice (and folder actions) for a game, emulator default for a platform, or edit a custom folder. */
    void openEmulatorMenu() {
        Object o = selected();
        String tool = st.current == null || st.current == st.tools ? toolId(o) : null;
        if (tool != null) {
            String label = o == st.recent ? toolName(tool, t(S.RECENT)) : o == st.favorites ? toolName(tool, t(S.FAVORITES))
                    : o == CONTINUE ? toolName(tool, t(S.CONTINUE)) : o == ADD ? toolName(tool, t(S.NEW_ITEM))
                    : o == SEARCH ? toolName(tool, t(S.SEARCH)) : o == SETTINGS ? toolName(tool, t(S.SETTINGS))
                    : o == STATS ? toolName(tool, t(S.STATS)) : o == RANDOM ? toolName(tool, t(S.RANDOM_GAME))
                    : o == STORAGE ? toolName(tool, t(S.STORAGE)) : toolName(tool, t(S.ANDROID_DESKTOP));
            int def = o == st.recent ? RECENT_COLOR : o == st.favorites ? FAVORITES_COLOR : o == CONTINUE ? CONTINUE_COLOR
                    : o == ADD ? ADD_COLOR : o == SEARCH ? SEARCH_COLOR : o == SETTINGS ? SETTINGS_COLOR : o == STATS ? STATS_COLOR : o == RANDOM ? RANDOM_COLOR : o == STORAGE ? STORAGE_COLOR : DESKTOP_COLOR;
            listener.onEditTool(tool, label, toolColor(tool, def));
            return;
        }
        if (o instanceof Library.Platform) {
            Library.Platform pl = (Library.Platform) o;
            if (pl.isCustom()) { listener.onEditFolder(pl); return; }
            if (isGenre(pl)) { listener.onEditGenre(pl); return; }
            if (isPseudo(pl)) return;
            Menu m = new Menu(pl.title(), isNative(pl) ? null : I18n.f(S.GAMES_COUNT, pl.games.size()));
            if (!isNative(pl)) {
                String cur = listener.chosenCmd(o);
                m.add(door(t(S.PLATFORM_EMULATOR) + "  ·  " + Library.emulatorLabel(cur == null ? pl.launch : cur)), false, () -> {
                    Menu em = new Menu(t(S.CHOOSE_EMULATOR), I18n.f(S.PLATFORM_DEFAULT, pl.name));
                    em.parent = m;
                    em.add(I18n.f(S.PEGASUS_DEFAULT, Library.emulatorLabel(pl.launch)), cur == null, () -> { listener.onChoose(o, null); closeMenu(); });
                    List<String[]> opts = Library.options(pl, getContext().getPackageManager());
                    for (String[] opt : opts)
                        em.add(opt[0], opt[1].equals(cur), () -> { listener.onChoose(o, opt[1]); closeMenu(); });
                    addCoreRows(em, o, pl.system, cur, opts);
                    em.add(door(t(S.EMU_OTHER_APP)), false, () -> listener.onPickEmulatorApp(o, em)).hint(t(S.H_EMU_OTHER_APP));
                    showMenu(em);
                }).hint(t(S.H_PLATFORM_EMULATOR));
            }
            if (!pl.system.equals("SHORTCUTS")) {
                // Android games and apps open on a chosen screen too (a video app below, a game above)
                String scr = listener.screenLabel(pl);
                if (scr != null) m.add(door(t(S.GAME_SCREEN) + "  ·  " + scr), false, () -> listener.onPickScreen(pl, m)).hint(t(S.H_GAME_SCREEN));
            }
            if (listener.canPickFolderSystem(pl))
                m.add(door(t(S.FOLDER_SYSTEM) + "  ·  " + (pl.system.isEmpty() ? t(S.FOLDER_SYSTEM_NONE) : Library.platformTitle(pl.system))), false,
                        () -> listener.onPickFolderSystem(pl, m)).hint(t(S.H_FOLDER_SYSTEM));
            if (pages && !pl.isCustom() && !isPseudo(pl)) m.add(door(t(S.PLAZA_PICKS)), false, () -> listener.onPlatformPicks(pl, m)).hint(t(S.H_PLATFORM_PICKS));
            m.add(door(t(S.APPEARANCE)), false, () -> listener.onPlatformLook(pl, m)).hint(t(S.H_PLATFORM_LOOK));
            m.add(t(S.RENAME), false, () -> listener.onRenamePlatform(pl)).hint(t(S.H_RENAME_PLATFORM));
            if (!isNative(pl)) m.add(door(t(S.MERGE_FOLDER)), false, () -> listener.onMergePlatform(pl, m)).hint(t(S.H_MERGE));
            if (hasOwnOrder(pl)) m.add(t(S.RESET_ORDER), false, () -> { closeMenu(); resetGameOrder(pl); }).hint(t(S.H_RESET_ORDER));
            List<Library.Game> fresh = newIn(pl);
            if (!fresh.isEmpty()) m.add(I18n.f(S.MARK_ALL_SEEN, fresh.size()), false, () -> { closeMenu(); listener.onMarkSeen(fresh); }).hint(t(S.H_MARK_ALL_SEEN));
            m.add(t(S.HIDE_FOLDER), false, () -> { closeMenu(); listener.onHideFolder(pl); }).hint(t(S.H_HIDE_FOLDER));
            showMenu(m);
            return;
        }
        if (!(o instanceof Library.Game)) return;
        showGameMenu((Library.Game) o);
    }

    /**
     * RetroArch with a core of the player's own: the one picked earlier (when it isn't one of the listed choices) stays
     * as a ticked row, and Another core… lists every core for the system or takes a typed name.
     */
    private void addCoreRows(Menu em, Object item, String system, String cur, List<String[]> opts) {
        boolean listed = false;
        for (String[] opt : opts) listed |= opt[1].equals(cur);
        if (cur != null && !listed && cur.contains("RetroActivityFuture"))
            em.add(Library.emulatorLabel(cur), true, () -> closeMenu());
        if (Library.installed(getContext().getPackageManager(), Library.PKG_RETROARCH))
            em.add(door(t(S.RA_OTHER_CORE)), false, () -> listener.onPickCore(item, system, em)).hint(t(S.H_RA_OTHER_CORE));
    }

    /** A row that opens a submenu ends with an arrow. */
    private static String door(String label) { return label + "  ›"; }

    /**
     * Y on a game: a handful of doors instead of one long list – emulator, favourite, folder, cheats, AI, the game's
     * details, and more – each with a line under the list saying what it leads to.
     */
    void showGameMenu(Library.Game g) {
        boolean emulated = g.pkg == null;
        Menu m = new Menu(g.title, g.platform.title());
        boolean unsorted = Library.UNSORTED.equals(g.platform.system);
        if (g.shortcutId() != null) m.add(t(S.REMOVE_SHORTCUT), false, () -> listener.onRemoveShortcut(g)).hint(t(S.H_REMOVE_SHORTCUT));
        if (g.pkg != null && g.shortcutId() == null && "APPS".equals(g.platform.system))
            m.add(t(S.MOVE_TO_GAMES), false, () -> listener.onMoveApp(g, true)).hint(t(S.H_MOVE_TO_GAMES));
        if (g.pkg != null && g.shortcutId() == null && "ANDROID".equals(g.platform.system))
            m.add(t(S.MOVE_TO_APPS), false, () -> listener.onMoveApp(g, false)).hint(t(S.H_MOVE_TO_APPS));
        if (g.path != null && (unsorted || Library.chosenSystems.containsKey(g.path.getAbsolutePath())))
            m.add(door(t(S.PICK_SYSTEM)), false, () -> listener.onPickSystem(g)).hint(t(S.H_PICK_SYSTEM));
        if (emulated && !unsorted) {
            String cur = listener.chosenCmd(g);
            m.add(door(t(S.EMULATOR) + "  ·  " + (cur == null ? t(S.FOLLOW_PLATFORM) : Library.emulatorLabel(cur))), false, () -> {
                Menu em = new Menu(t(S.CHOOSE_EMULATOR), g.title);
                em.parent = m;
                em.add(t(S.FOLLOW_PLATFORM), cur == null, () -> { listener.onChoose(g, null); closeMenu(); }).hint(t(S.H_FOLLOW_PLATFORM));
                List<String[]> opts = Library.options(g.platform, getContext().getPackageManager());
                for (String[] opt : opts)
                    em.add(opt[0], opt[1].equals(cur), () -> { listener.onChoose(g, opt[1]); closeMenu(); });
                addCoreRows(em, g, g.platform.system, cur, opts);
                em.add(door(t(S.EMU_OTHER_APP)), false, () -> listener.onPickEmulatorApp(g, em)).hint(t(S.H_EMU_OTHER_APP));
                showMenu(em);
            }).hint(t(S.H_EMULATOR));
            if (!g.discs.isEmpty()) m.add(door(t(S.DISC_ROW) + "  ·  " + (g.discs.size() + 1)), false, () -> listener.onPickDisc(g, m)).hint(t(S.H_DISC_ROW));
        }
        if (!unsorted && g.shortcutId() == null) {
            String scr = listener.screenLabel(g);
            if (scr != null) m.add(door(t(S.GAME_SCREEN) + "  ·  " + scr), false, () -> listener.onPickScreen(g, m)).hint(t(S.H_GAME_SCREEN));
        }
        boolean pinned = isPinned(g);
        m.add(t(pinned ? S.UNPIN_HOME : S.PIN_HOME), false, () -> { closeMenu(); listener.onPinHome(g, !pinned); }).hint(t(S.H_PIN_HOME));
        boolean fav = listener.isFavorite(g);
        m.add(t(fav ? S.REMOVE_FAVORITE : S.ADD_FAVORITE), false, () -> { closeMenu(); listener.onToggleFavorite(g); }).hint(t(S.H_FAVORITE));
        if (pages && g.platform != null && !g.platform.isCustom()) {
            boolean pick = listener.isPick(g);
            m.add(t(pick ? S.PICK_REMOVE : S.PICK_ADD), false, () -> { closeMenu(); listener.onTogglePick(g); }).hint(t(S.H_PICK));
        }
        m.add(door(t(S.ADD_TO_FOLDER)), false, () -> listener.onAddToFolder(g, m)).hint(t(S.H_FOLDER));
        Library.Platform here = st.current;
        if (here != null && here.isCustom() && here.smart == null)
            m.add(t(S.REMOVE_FROM_FOLDER), false, () -> { closeMenu(); listener.onRemoveFromFolder(here, g); }).hint(t(S.H_REMOVE_FOLDER));
        if (emulated) m.add(door(t(S.CHEATS)), false, () -> listener.onCheats(g)).hint(t(S.H_CHEATS));
        if (g.path != null) m.add(door(t(S.GROUP_AI)), false, () -> {
            Menu am = new Menu(t(S.GROUP_AI), g.title);
            am.parent = m;
            am.add(door(t(S.ASK_AI)), false, () -> listener.onAskAi(g, am)).hint(t(S.H_ASK_AI));
            am.add(t(S.HOW_TO), false, () -> listener.onHowTo(g)).hint(t(S.H_HOW_TO));
            am.add(door(t(S.WEB_GUIDE)), false, () -> listener.onWebGuide(g, am)).hint(t(S.H_WEB_GUIDE));
            // the same as in Game info: more than one way in, so it is found where it is looked for
            am.add(door(t(S.FILL_GAME)), false, () -> listener.onAiFillGame(g, am)).hint(t(S.H_FILL_GAME));
            am.add(t(S.AI_GAME_TEXT_ONE), false, () -> listener.onAiGameText(g, am)).hint(t(S.H_AI_GAME_TEXT_ONE));
            am.add(door(t(S.AI_GAME_PICTURES)), false, () -> listener.onAiGamePictures(g, am)).hint(t(S.H_AI_GAME_PICTURES));
            showMenu(am);
        }).hint(t(S.H_AI));
        m.add(door(t(S.GROUP_INFO)), false, () -> showInfoMenu(g, m)).hint(t(S.H_INFO));
        m.add(door(t(S.GROUP_MORE)), false, () -> {
            Menu mm = new Menu(t(S.GROUP_MORE), g.title);
            mm.parent = m;
            if (emulated && g.path != null) mm.add(door(t(S.SAVES)), false, () -> listener.onSaves(g, mm)).hint(t(S.H_SAVES));
            if (isNew(g)) mm.add(t(S.MARK_SEEN), false, () -> { closeMenu(); listener.onMarkSeen(java.util.Collections.singletonList(g)); }).hint(t(S.H_MARK_SEEN));
            mm.add(t(S.HIDE_GAME), false, () -> { closeMenu(); listener.onHideGame(g); }).hint(t(S.H_HIDE_GAME));
            if (emulated && g.path != null) mm.add(t(S.DELETE_GAME), false, () -> listener.onDeleteGame(g, mm)).hint(t(S.H_DELETE_GAME));
            showMenu(mm);
        }).hint(t(S.H_MORE));
        showMenu(m);
    }

    /** The game's own information: details, genre, status, note, and what the upper screen shows for it. */
    private void showInfoMenu(Library.Game g, Menu parent) {
        Menu im = new Menu(t(S.GROUP_INFO), g.title);
        im.parent = parent;
        im.reopen = () -> showInfoMenu(g, parent);
        if (g.path != null) {
            im.add(door(t(S.DETAILS)), false, () -> listener.onDetails(g)).hint(t(S.H_DETAILS));
            im.add(door(t(S.GENRE) + "  ·  " + Genres.name(g.genre)), false, () -> listener.onPickGenre(g, im)).hint(t(S.H_GENRE));
            im.add(door(t(S.STATUS) + "  ·  " + listener.statusLine(g)), false, () -> listener.onStatus(g, im)).hint(t(S.H_STATUS));
            im.add(door(t(S.PLAY_HISTORY) + "  ·  " + listener.playLine(g)), false, () -> listener.onPlayHistory(g, im)).hint(t(S.H_PLAY_HISTORY));
            String note = listener.noteOf(g);
            im.add(door(t(S.NOTE) + (note == null ? "" : "  ·  " + note)), false, () -> listener.onNote(g, im)).hint(t(S.H_NOTE));
            im.add(door(t(S.AI_GAME_PICTURES)), false, () -> listener.onAiGamePictures(g, im)).hint(t(S.H_AI_GAME_PICTURES));
        }
        String[] modes = {"auto", "logo", "cover", "video"};
        S[] modeNames = {S.DISPLAY_AUTO, S.DISPLAY_LOGO, S.DISPLAY_COVER, S.DISPLAY_VIDEO};
        String mode = TopView.displayMode(g);
        int mi = java.util.Arrays.asList(modes).indexOf(mode);
        im.add(door(t(S.TOP_DISPLAY) + "  ·  " + t(modeNames[Math.max(0, mi)])), false, () -> {
            Menu dm = new Menu(t(S.TOP_DISPLAY), g.title);
            dm.parent = im;
            for (int i = 0; i < modes.length; i++) {
                String md = modes[i];
                dm.add(t(modeNames[i]), md.equals(mode), () -> {
                    if (TopView.prefs != null) {
                        if (md.equals("auto")) TopView.prefs.edit().remove("show:" + g.key()).apply();
                        else TopView.prefs.edit().putString("show:" + g.key(), md).apply();
                    }
                    closeMenu();
                    listener.onDisplayModeChanged(g);
                });
            }
            showMenu(dm);
        }).hint(t(S.H_TOP_DISPLAY));
        if (g.path != null)
            im.add(door(t(S.ART_SOURCE) + "  ·  " + listener.artSourceLine(g)), false, () -> listener.onArtSource(g, im)).hint(t(S.H_ART_SOURCE));
        showMenu(im);
    }

    /** Custom folders are rebuilt as new objects on every change; find them again by name. */
    private int indexOfName(String name) {
        for (int i = 0; i < st.items.size(); i++)
            if (st.items.get(i) instanceof Library.Platform && ((Library.Platform) st.items.get(i)).name.equals(name)) return i;
        return -1;
    }

    /** Moves the selection to an item on the current page, if it is there. */
    void select(Object item) {
        int i = st.items.indexOf(item);
        if (i < 0) return;
        st.sel = i;
        ensureVisible();
        fireFocus();
    }

    /** Rebuilds the current page after folders were created, edited or deleted. */
    void refresh() {
        if (st.lib == null) return;
        rebuildGenres();
        if (st.current != null && isGenre(st.current) && !st.genres.contains(st.current) && !st.series.contains(st.current)) { goHome(); return; }
        if (st.current == null) {
            Object keep = selected();
            rebuildHome();
            int i = keep instanceof Library.Platform && ((Library.Platform) keep).isCustom()
                    ? indexOfName(((Library.Platform) keep).name) : st.items.indexOf(keep);
            st.sel = clampSel(i >= 0 ? i : st.sel);
        } else if (st.current.isCustom()) {
            Library.Platform cur = st.current;
            Library.Platform fresh = null;
            for (Library.Platform p : st.lib.platforms) if (p.name.equals(cur.name)) fresh = p;
            if (fresh == null) { goHome(); return; }
            int sel = st.sel;
            st.current = null;
            open(fresh);
            st.sel = clampSel(sel);
        } else if (st.current != st.recent && st.current != st.results) {
            // a game on this page was hidden: rebuild the page, keeping the cursor near where it was
            Library.Platform cur = st.current;
            int sel = st.sel;
            st.current = null;
            open(cur);
            st.sel = clampSel(sel);
        } else if (st.current == st.recent) {
            st.items.clear();
            st.items.addAll(st.recent.games);
            st.sel = clampSel(st.sel);
        }
        fireFocus();
    }

    void fireFocus() {
        listener.onFocus(selected());
        invalidate();
    }

    boolean onKey(int code) {
        if (st.lib == null) return false;
        // a tip that has been read for a moment goes with the next key
        if (tip != null && SystemClock.uptimeMillis() - tipShown > TIP_MIN_MS) { tip = null; invalidate(); }
        if (st.menu != null && st.menu.isPage()) return pageKey(code);
        if (st.menu != null) {
            Menu m = st.menu;
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_DOWN: {
                    if (m.onScroll != null) { m.onScroll.accept(code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1); return true; }
                    int n = code == KeyEvent.KEYCODE_DPAD_UP ? Math.max(0, m.sel - 1) : Math.min(m.labels.size() - 1, m.sel + 1);
                    if (n != m.sel) listener.onCue(Sfx.MOVE);
                    m.sel = n;
                    if (m.onSelect != null) m.onSelect.accept(n);
                    menuScrollToSel();
                    invalidate();
                    return true;
                }
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_BUTTON_L1:
                case KeyEvent.KEYCODE_BUTTON_R1: {
                    // a page at a time through long lists (hundreds of cheats)
                    boolean back = code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_BUTTON_L1;
                    int n = Math.max(0, Math.min(m.labels.size() - 1, m.sel + (back ? -MENU_ROWS : MENU_ROWS)));
                    if (n != m.sel) listener.onCue(Sfx.MOVE);
                    m.sel = n;
                    if (m.onSelect != null) m.onSelect.accept(n);
                    menuScrollToSel();
                    invalidate();
                    return true;
                }
                case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_BUTTON_START:
                    listener.onCue(Sfx.OPEN);
                    menuPick(); return true;
                case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE:
                    listener.onCue(Sfx.BACK);
                    menuBack(); return true;
                default: return true;
            }
        }
        if (moving()) {
            int c = cols();
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_LEFT: moveTileTo(st.sel - 1); return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT: moveTileTo(st.sel + 1); return true;
                case KeyEvent.KEYCODE_DPAD_UP: if (st.sel - c >= 0) moveTileTo(st.sel - c); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: moveTileTo(Math.min(st.sel + c, st.items.size() - 1)); return true;
                case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_BUTTON_START:
                    endMove(true); return true;
                case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE:
                    endMove(false); return true;
                case KeyEvent.KEYCODE_BUTTON_X: growBlock(); return true;
                default: return true;
            }
        }
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT: move(-1, 0); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: move(1, 0); return true;
            case KeyEvent.KEYCODE_DPAD_UP: move(0, -1); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: move(0, 1); return true;
            case KeyEvent.KEYCODE_BUTTON_START:
                // START on the home page always reaches Settings, even with its tile hidden
                if (st.current == null || (st.startKey == 2 && !(selected() instanceof Library.Platform))) { listener.onCue(Sfx.OPEN); listener.onSettings(); }
                else if (st.startKey == 1 && selected() instanceof Library.Game) openEmulatorMenu();
                else activate();
                return true;
            case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER:
                if (st.current == null || canReorder()) {
                    // home page and folders: open on release; held long enough, the tile lifts to be moved
                    aHeld = true;
                    removeCallbacks(lift);
                    postDelayed(lift, HOLD_MS);
                } else activate();
                return true;
            case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE:
                if (st.current != null) {
                    listener.onCue(Sfx.BACK);
                    Runnable back = st.current == st.results ? st.listBack : null;
                    st.listBack = null;
                    goHome();
                    if (back != null) back.run();
                }
                return true;
            case KeyEvent.KEYCODE_BUTTON_X: zoom(); return true;
            case KeyEvent.KEYCODE_BUTTON_Y: openEmulatorMenu(); return true;
            case KeyEvent.KEYCODE_BUTTON_L1: case KeyEvent.KEYCODE_PAGE_UP:
                if (homeShoulders()) homePage(-1); else if (pageKeys()) turnListPage(-1); else if (cross) crossMove(-1, 0); else cycle(-1);
                return true;
            case KeyEvent.KEYCODE_BUTTON_R1: case KeyEvent.KEYCODE_PAGE_DOWN:
                if (homeShoulders()) homePage(1); else if (pageKeys()) turnListPage(1); else if (cross) crossMove(1, 0); else cycle(1);
                return true;
            case KeyEvent.KEYCODE_BUTTON_SELECT: sort(); return true;
            case KeyEvent.KEYCODE_BUTTON_L2: if (st.current == null) homeEnd(-1); else if (pageKeys()) cycle(-1); else shoulderJump(-1); return true;
            case KeyEvent.KEYCODE_BUTTON_R2: if (st.current == null) homeEnd(1); else if (pageKeys()) cycle(1); else shoulderJump(1); return true;
            case KeyEvent.KEYCODE_BUTTON_THUMBR: case KeyEvent.KEYCODE_SEARCH: listener.onSearch(); return true;
            default: return false;
        }
    }

    // ---- geometry (designed on a 1280x960 canvas) ----

    /**
     * The size unit, laid out for the Duo's 1280x960 lower screen. On a screen wider than that (the large screen when
     * the player swaps them) the height decides, or everything comes out too tall and the lists and menus run off it.
     */
    private float u() { return Math.min(getWidth() / 1280f, getHeight() > 0 ? getHeight() / 960f : Float.MAX_VALUE); }
    private float headerH() { return ios() ? 58 * u() : 96 * u(); }
    /** The glass style's home: an iPad's, app icons with their names under them and the tools in a dock along the bottom. */
    private boolean ios() { return WiiLook.liquid && !handheld && !cross && docked(); }
    /** Set while a glass-style home icon's picture is drawn: the picture fills the square evenly. */
    private boolean icon;
    /** The key bar; none when it is switched off, except on the settings page, which needs its keys. */
    private float footerH() { return st.footerOff && (st.menu == null || !st.menu.isPage()) ? 0 : 76 * u(); }

    /** Hints in the home and folder key bar that can be left out one by one. */
    static final int FOOT_A = 1, FOOT_B = 2, FOOT_Y = 4, FOOT_SEL = 8, FOOT_X = 16, FOOT_R = 32, FOOT_L = 64, FOOT_MOVE = 128;

    private boolean shows(int bit) { return (st.footerHide & bit) == 0; }
    private float pad() { return (paged() ? 58 : 30) * u(); }
    private float cellW() { return (getWidth() - 2 * pad()) / cols(); }
    private float cellH() {
        // one or two to a row would make a tile taller than the screen: it is held to one screenful
        if (st.current == null) {
            float k = ios() ? 0.95f : pages ? 1f : 0.8f, h = cellW() * k;
            // paged styles, fewer a row than usual: the rows share the page's height (two at least), so the icons grow
            // with the wider cells and a page is never a single row
            if (homeCols > 0 && paged() && homeCols < autoHomeCols()) {
                float area = viewH() - dotsH();
                h = area / Math.max(2, (int) (area / h));
            }
            return Math.min(h, rowsArea());
        }
        if (listView()) return 116 * u() * Palette.textScale;
        if (gridRows > 0 && gameGrid()) return rowsArea() / gridRows;
        return Math.min(cellW() + nameH(), rowsArea());
    }
    /** A console's games as a grid (not the list view, not the PSP style's cross). */
    private boolean gameGrid() { return st.current != null && !cross && !listView(); }
    /** The line under each game picture for its name, when names are on. */
    private float nameH() { return gameGrid() && gameNames ? 36 * u() * Palette.textScale : 0; }
    /** Height a fixed number of rows share: above the page dots, or the scrolled area less its margins. */
    private float rowsArea() { return paged() ? viewH() - dotsH() : viewH() - 58 * u(); }
    /**
     * A game's square picture in its cell (x, y the cell's corner): as wide as the cell when the cells are square, else
     * centred in the space above the name line.
     */
    private void gameSquare(float x, float y, float gap, RectF out) {
        float cw = cellW(), ch = cellH() - nameH(), side = Math.max(1, Math.min(cw, ch)), g = side * gap;
        float x0 = x + (cw - side) / 2, y0 = y + (ch - side) / 2;
        out.set(x0 + g, y0 + g, x0 + side - g, y0 + side - g);
    }
    private float viewH() { return getHeight() - headerH() - footerH(); }
    private float contentH() { int rows = (st.items.size() + cols() - 1) / cols(); return rows * cellH() + 40 * u(); }
    private float maxScroll() { if (cross) return Math.max(0, (st.items.size() - 1) * crossStep()); return paged() ? (pageCount() - 1) * getWidth() : Math.max(0, contentH() - viewH()); }

    // pages: rows that fit above the page dots, the grid centred in what is left
    private float dotsH() { return 56 * u() + dockH(); }
    private int pageRowsN() { return gameGrid() && gridRows > 0 ? gridRows : Math.max(1, (int) ((viewH() - dotsH()) / cellH())); }
    private int perPage() { return cols() * pageRowsN(); }
    private int pageCount() { return Math.max(1, (gridN() + perPage() - 1) / perPage()); }
    private int pageOf(int i) { return Math.min(i, Math.max(0, gridN() - 1)) / perPage(); }
    private float gridTop() { return headerH() + (viewH() - dotsH() - pageRowsN() * cellH()) / 2; }

    // pages on the home page: the tools sit in a dock of round buttons along the bottom, the rest in the grid

    private static boolean isDockTool(Object o) {
        return o == SEARCH || o == STATS || o == STORAGE || o == RANDOM || o == SETTINGS || o == DESKTOP || o == ADD;
    }
    private boolean docked() { return paged() && st.current == null; }
    private float dockH() { return ios() && gridN() < st.items.size() ? 140 * u() : 0; }
    /** Pages home: the tools sit as round buttons along the top, where the tabs are elsewhere. */
    private boolean topDock() { return docked() && !ios() && gridN() < st.items.size(); }
    /** Items in the grid; those after it are in the dock. */
    private int gridN() {
        if (!docked()) return st.items.size();
        int n = 0;
        for (Object o : st.items) if (!isDockTool(o)) n++;
        return n;
    }
    private int lastGridSel;

    /** Slot i of the paged grid, whether or not anything is in it. */
    private void slotRect(int i, RectF out) {
        int per = perPage(), k = i % per, col = k % cols(), row = k / cols();
        float x = (i / per) * getWidth() - st.scroll + pad() + col * cellW(), y = gridTop() + row * cellH();
        if (gameGrid()) { gameSquare(x, y, 0.06f, out); return; }
        float g = cellW() * 0.06f;
        out.set(x + g, y + g, x + cellW() - g, y + cellH() - g);
    }

    /** The rest of the last page: empty slots, faintly, as on the console's menu. */
    private void emptySlots(Canvas c) {
        int n = gridN(), per = perPage(), end = pageCount() * per;
        float u = u();
        for (int i = n; i < end; i++) {
            slotRect(i, r);
            if (r.right < 0 || r.left > getWidth()) continue;
            float rad = r.width() * 0.11f;
            p.setColor(Palette.dark ? 0x14FFFFFF : 0x0D1F2A36);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * u);
            p.setColor(Palette.dark ? 0x22FFFFFF : 0x1A1F2A36);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** The dock: a light bar along the bottom with the tools as round buttons. */
    private void drawDock(Canvas c) {
        int gn = gridN();
        if (gn >= st.items.size()) return;
        if (ios()) {
            RectF a = new RectF(), b = new RectF();
            dockRect(gn, a);
            dockRect(st.items.size() - 1, b);
            a.union(b);
            float m = 18 * u();
            a.inset(-m * 1.4f, -m);
            if (WiiLook.clearGlass()) WiiLook.clearPane(c, p, a, 40 * u(), u());
            else WiiLook.pane(c, p, a, 40 * u(), u());
        } else if (WiiLook.clearGlass()) {
            // Apple-like: one clear slab holding all the tools, as a dock does
            RectF a = new RectF(), b = new RectF();
            dockRect(gn, a);
            dockRect(st.items.size() - 1, b);
            a.union(b);
            float m = 8 * u();
            a.inset(-m, -m);
            WiiLook.clearPane(c, p, a, a.height() / 2, u());
        }
        for (int i = gn; i < st.items.size(); i++) drawItem(c, i, i == st.sel && st.menu == null);
    }

    private void dockButton(Canvas c, Object o, boolean selected) {
        float u = u(), cx = r.centerX(), cy = r.centerY(), rad = r.width() / 2;
        String id = toolId(o);
        if (moving() && selected) { c.save(); c.scale(1.15f, 1.15f, cx, cy); }
        String pic = id == null ? "apps" : id;
        String glyph = id == null ? "apps" : id.equals("add") ? "folder-add" : id.equals("random") ? "dice" : id.equals("desktop") ? "phone" : id;
        if (WiiLook.liquid && AppleIcons.has(id)) {
            // the glass style: app icons in Apple's manner, the chosen one lifted a little
            boolean lift = selected && !moving();
            if (lift) { c.save(); c.scale(1.1f, 1.1f, cx, cy); }
            if (Theme.isCustom("tool-" + id, Theme.CONSOLE)) AppleIcons.drawPicture(c, p, Theme.toolIcon(pic), r, Palette.dark);
            else AppleIcons.draw(c, p, id, r, Palette.dark);
            if (selected) selRing(c, r);
            if (lift) c.restore();
            if (moving() && selected) c.restore();
            return;
        }
        // one set of line icons along the top, so they read as a family (own pictures still show elsewhere)
        if (WiiLook.clearGlass() && WiiLook.icon(glyph) != null) {
            // bare on the dock's glass; the chosen one gets a small clear bubble of its own
            if (selected) WiiLook.clearPane(c, p, r, rad, u, true);
            RectF in = new RectF(r);
            in.inset(rad * 0.44f, rad * 0.44f);
            WiiLook.drawIcon(c, p, glyph, in, Palette.dark ? 0xFFFFFFFF : 0xFF2A2E45);
        } else if (WiiLook.icon(glyph) != null) WiiLook.roundButton(c, p, r, glyph, u);
        else {
            // the player's own picture for this tool, or no line icon yet: the picture on the round button
            WiiLook.roundButton(c, p, r, "none", u);
            Bitmap b = Theme.toolIcon(pic);
            ConsoleDrawable d = new ConsoleDrawable("apps", b != null ? b : Theme.toolIcon("apps"), false);
            float in = rad * 0.3f;
            d.setBounds((int) (r.left + in), (int) (r.top + in), (int) (r.right - in), (int) (r.bottom - in));
            d.draw(c);
        }
        if (selected) {
            float a = lite ? 1f : 0.75f + 0.25f * (float) Math.sin(SystemClock.uptimeMillis() / 220.0);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6 * u);
            boolean cg = WiiLook.clearGlass();
            p.setColor(cg ? 0xFFFFFFFF : WiiLook.accent());
            if (cg) p.setStrokeWidth(3 * u);
            p.setAlpha((int) (255 * a));
            p.setShadowLayer(12 * u, 0, 0, cg ? 0xCCFFFFFF : WiiLook.accent());
            c.drawCircle(cx, cy, rad + (cg ? 2 : 6) * u, p);
            p.clearShadowLayer();
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            if (!dimmed && !lite) postInvalidateDelayed(40);
        }
        if (moving() && selected) c.restore();
    }

    /** The glass style's selection: a white glowing ring round an icon's rounded square, gently pulsing. */
    private void selRing(Canvas c, RectF sq) {
        float u = u(), a = lite ? 1f : 0.7f + 0.3f * (float) Math.sin(SystemClock.uptimeMillis() / 220.0);
        float rr = sq.width() * 0.235f + 3 * u;
        p.setStyle(Paint.Style.STROKE);
        // white on dark glass; on light glass white would vanish against the white icons, so the accent colour
        int col = Palette.dark ? 0xFFFFFFFF : WiiLook.accent();
        p.setStrokeWidth(4 * u);
        p.setColor(col);
        p.setAlpha((int) (255 * a));
        p.setShadowLayer(14 * u, 0, 0, Palette.dark ? 0xCCFFFFFF : (col & 0x00FFFFFF) | 0xAA000000);
        RectF ring = new RectF(sq);
        ring.inset(-4 * u, -4 * u);
        c.drawRoundRect(ring, rr, rr, p);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
        if (!dimmed && !lite) postInvalidateDelayed(40);
    }

    private void dockRect(int i, RectF out) {
        int k = i - gridN(), n = st.items.size() - gridN();
        if (ios()) {
            // centred along the bottom, above the key bar, as an iPad's dock
            float u = u(), d = 92 * u, gap = 30 * u, x0 = (getWidth() - n * d - (n - 1) * gap) / 2;
            float cy = getHeight() - footerH() - dockH() / 2 - (footerH() == 0 ? 14 : 4) * u;
            out.set(x0 + k * (d + gap), cy - d / 2, x0 + k * (d + gap) + d, cy + d / 2);
            return;
        }
        float u = u(), d = 66 * u, gap = 20 * u, x0 = pad();
        float cy = 22 * u + 31 * u;
        out.set(x0 + k * (d + gap), cy - d / 2, x0 + k * (d + gap) + d, cy + d / 2);
    }
    private float clamp(float s) { return Math.max(0, Math.min(maxScroll(), s)); }

    private void tileRect(int i, RectF out) {
        if (cross) { crossRect(i, out); return; }
        if (docked() && i >= gridN()) { dockRect(i, out); return; }
        if (paged()) { slotRect(i, out); return; }
        int c = i % cols(), row = i / cols();
        float x = pad() + c * cellW(), y = headerH() + 18 * u() + row * cellH() - st.scroll;
        if (gameGrid()) { gameSquare(x, y, 0.07f, out); return; }
        float g = listView() ? 8 * u() : cellW() * (st.current == null ? 0.04f : 0.07f);
        out.set(x + g, y + g, x + cellW() - g, y + cellH() - g);
    }

    private void ensureVisible() {
        if (getWidth() == 0) return;
        if (cross) {
            st.scrollTarget = clamp(st.sel * crossStep());
            postInvalidateOnAnimation();
            return;
        }
        if (paged()) {
            if (docked() && st.sel >= gridN()) return;   // the dock stays put under every page
            st.scrollTarget = clamp(pageOf(st.sel) * (float) getWidth());
            postInvalidateOnAnimation();
            return;
        }
        float top = (st.sel / cols()) * cellH(), bottom = top + cellH() + 40 * u();
        float t = st.scrollTarget;
        if (top < t) t = top;
        if (bottom > t + viewH()) t = bottom - viewH();
        st.scrollTarget = clamp(t);
        postInvalidateOnAnimation();
    }

    private void jumpTo() {
        st.scrollTarget = st.scroll = 0;
        ensureVisible();
        st.scroll = st.scrollTarget;
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { jumpTo(); }

    /** After the home style changed: the same selection, shown the new way. */
    void relayout() {
        // the tools category exists only in the cross menu: leaving that style while in it goes back home
        if (st.lib != null && st.current == st.tools && !cross) { goHome(); return; }
        if (st.lib != null && st.current == null) { Object o = selected(); rebuildHome(); st.sel = clampSel(st.items.indexOf(o)); }
        rowItems.clear();
        jumpTo();
        fireFocus();
    }

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            st.scroll = st.scrollTarget = clamp(scroller.getCurrY());
            postInvalidateOnAnimation();
        }
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas c) {
        try {
            drawAll(c);
        } catch (RuntimeException e) {
            // the handheld style failed to draw here (seen once on an AYN Thor): keep going as Duo Launcher 2 for
            // this run instead of closing, and keep the error so it can be sent
            if (!handheld) throw e;
            CrashGuard.caught(e);
            handheld = false;
            p.setShader(null);
            p.clearShadowLayer();
            p.setStyle(Paint.Style.FILL);
            invalidate();
        }
    }

    private final Rect ownSrc = new Rect();
    private final RectF ownDst = new RectF();

    /** The player's own lower-screen picture, filling the screen, softened so tiles and text stay readable. */
    private void ownBackground(Canvas c, Bitmap b, float w, float h) {
        float k = Math.max(w / b.getWidth(), h / b.getHeight());
        float sw = w / k, sh = h / k;
        int sx = Math.round((b.getWidth() - sw) / 2), sy = Math.round((b.getHeight() - sh) / 2);
        ownSrc.set(sx, sy, sx + Math.round(sw), sy + Math.round(sh));
        ownDst.set(0, 0, w, h);
        p.setFilterBitmap(true);
        p.setAlpha(255);
        c.drawBitmap(b, ownSrc, ownDst, p);
        p.setColor(Palette.dark ? 0x80000000 : 0x66FFFFFF);
        c.drawRect(0, 0, w, h, p);
    }

    private void drawAll(Canvas c) {
        float u = u(), w = getWidth(), h = getHeight();
        p.setAlpha(255);   // the paint still has the last colour of the frame before, which may be see-through
        p.setShader(new LinearGradient(0, 0, 0, h, Palette.shelfTop(), Palette.shelfBottom(), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        Bitmap own = Theme.lower(Palette.dark);
        if (own != null) ownBackground(c, own, w, h);
        else if (pages) pagesBackground(c, w, h);
        else if (cross) crossBackground(c, w, h);

        if (st.lib == null || st.message != null) {
            String m = st.message != null ? st.message : t(S.LOADING);
            float y = h / 2;
            for (String line : m.split("\n")) {
                text(c, line, w / 2, y, 30 * u, Palette.text2(), false, Paint.Align.CENTER);
                y += 46 * u;
            }
            if (st.menu != null) drawMenu(c);
            return;
        }

        if (Math.abs(st.scroll - st.scrollTarget) > 0.5f) {
            st.scroll += (st.scrollTarget - st.scroll) * 0.28f;
            postInvalidateOnAnimation();
        } else {
            st.scroll = st.scrollTarget;
        }

        if (cross) drawCross(c);
        else {
        c.save();
        c.clipRect(0, headerH(), w, h - footerH());
        int c0 = cols();
        if (paged()) {
            int per = perPage(), p0 = (int) Math.max(0, Math.floor(st.scroll / w)), p1 = (int) Math.ceil(st.scroll / w);
            emptySlots(c);
            for (int i = p0 * per; i < Math.min(gridN(), (p1 + 1) * per); i++) if (i != st.sel) drawItem(c, i, inBlock(i));
        } else {
            int firstRow = (int) Math.max(0, (st.scroll - 18 * u) / cellH()), lastRow = (int) ((st.scroll + viewH()) / cellH()) + 1;
            for (int i = firstRow * c0; i < Math.min(st.items.size(), (lastRow + 1) * c0); i++) {
                if (i != st.sel) drawItem(c, i, inBlock(i));
            }
        }
        if (st.sel < st.items.size() && !(docked() && st.sel >= gridN())) drawItem(c, st.sel, st.menu == null);
        c.restore();
        if (docked()) drawDock(c);
        }
        if (paged()) { drawPageDots(c); if (st.menu == null && !moving()) drawBubble(c); }
        if (st.lib.platforms.isEmpty() || (st.current == st.results && st.items.isEmpty())) {
            // explain why the page is empty
            float y = headerH() + (st.items.isEmpty() ? 160 * u : cellH() + 90 * u);
            String msg = st.current == st.results ? t(S.NO_RESULTS) : t(S.NO_GAMES);
            for (String line : msg.split("\n")) {
                text(c, line, w / 2, y, 28 * u, Palette.text2(), false, Paint.Align.CENTER);
                y += 44 * u;
            }
        }

        drawLetter(c);
        if (!cross) drawHeader(c);
        else if (st.menu == null || !st.menu.isPage()) crossClock(c);
        drawFooter(c);
        drawTip(c);
        if (st.busy != null) drawBusy(c);
        if (st.menu != null) drawMenu(c);
        if (dimmed) c.drawColor(0xFF000000); // screensaver: pure black, so the OLED pixels are off and nothing burns in
    }

    /**
     * Games being read again with the old list still shown: a small pill above the footer on the right, with a bar
     * sliding through it, so a list that is short for a moment is not taken for games gone missing.
     */
    private void drawBusy(Canvas c) {
        float u = u(), fs = 20 * u, h = 40 * u;
        String s = st.busy;
        float tw = measure(s, fs), w = tw + 44 * u;
        float right = getWidth() - pad(), bottom = getHeight() - footerH() - 12 * u;
        r2.set(right - w, bottom - h, right, bottom);
        p.setColor(Palette.dark ? 0xD0202530 : 0xE6FFFFFF);
        c.drawRoundRect(r2, h / 2, h / 2, p);
        text(c, s, r2.centerX(), r2.top + h * 0.58f, fs, Palette.text2(), false, Paint.Align.CENTER);
        // the sliding bar along the pill's bottom
        float bl = r2.left + h / 2, br = r2.right - h / 2, by = r2.bottom - 7 * u, seg = (br - bl) * 0.3f;
        float t = (android.os.SystemClock.uptimeMillis() % 1400) / 1400f;
        float x0 = bl - seg + (br - bl + seg) * t;
        p.setColor(Palette.dark ? 0x33FFFFFF : 0x1F222B36);
        c.drawRect(bl, by, br, by + 3 * u, p);
        p.setColor(Palette.accent());
        c.drawRect(Math.max(bl, x0), by, Math.min(br, x0 + seg), by + 3 * u, p);
        if (!dimmed) postInvalidateDelayed(lite ? 200 : 40);   // the screensaver's black needs no redrawing
    }

    private boolean dimmed;
    /** Duo Lite (set from Settings): no pulsing selection frame. */
    static boolean lite;

    /**
     * Settings → Look → Home style "channels": pages of framed tiles turned left and right (like a console's channel
     * menu) instead of one long grid scrolled up and down. The list view of a folder stays a scrolled list.
     */
    static boolean pages;
    /** Home style "handheld": the pages, plain white or graphite like a handheld's own home (pages is on with it). */
    static boolean handheld;
    /** Pages style: the backdrop takes the chosen platform's colour (off: one fixed colour). */
    static boolean pagesTint;

    private boolean paged() { return pages && !listView(); }

    // ---- home style "cross": a modern take on the handheld cross menu. Categories float in a row across; the
    // chosen one's games hang in a column below it (the one before it above the row); the background takes the
    // colour of the chosen platform, with a glowing ribbon of fine lines drifting through it ----

    /** Settings → Look → Home style "cross menu". */
    static boolean cross;
    /** Cross menu background: 0 one colour, 1 a colour per month, 2 the chosen platform's colour. */
    static int crossBgMode;
    static int crossBgColor = 0xFF2F6FD0;
    /** Cross menu icons all in white (one family), or in their own colours. */
    static boolean crossWhite = true;
    /** A colour for each month, January to December. */
    static final int[] MONTH_COLORS = {0xFFA9AEB6, 0xFFC9A43A, 0xFF8DB93E, 0xFFE58FB0, 0xFF3E9F4B, 0xFF9B5FC0,
            0xFF2FA9B8, 0xFF2F6FD0, 0xFF6A4CB8, 0xFFD98C2B, 0xFF9B6A3E, 0xFFC23B3B};
    /** The tools that sit in the cross menu's tools category. */

    /** The home row as it was last shown, so the row stays put over a platform's games. */
    private final List<Object> rowItems = new ArrayList<>();
    /** Touch: the row's icons as drawn, and what they are. */
    private final List<RectF> barHits = new ArrayList<>();
    private final List<Object> shownBar = new ArrayList<>();
    /** Position of the row in items (animated), and of the background colour. */
    private float rowPos = -1;
    private int bgFrom = 0;
    /** Home: the chosen folder's games, sorted as they will be when it opens. */
    private Library.Platform previewOf;
    private final List<Library.Game> preview = new ArrayList<>();

    private float crossStep() { return (st.current == null ? 178 : 116) * u(); }
    private float crossAnchor() { return 250 * u(); }
    private float rowY() { return 196 * u(); }
    private float focusY() { return 418 * u(); }

    private List<Object> rowList() {
        if (st.current == null) return st.items;
        if (rowItems.isEmpty()) {
            List<Object> keep = new ArrayList<>(st.items);
            Library.Platform cur = st.current;
            st.current = null;
            rebuildHome();
            rowItems.addAll(st.items);
            st.current = cur;
            st.items.clear();
            st.items.addAll(keep);
        }
        return rowItems;
    }

    private void crossMove(int dx, int dy) {
        if (st.current == null) {
            if (dx != 0) setSel(st.sel + dx);
            else if (dy > 0 && selected() instanceof Library.Platform) { listener.onCue(Sfx.OPEN); open((Library.Platform) selected()); }
            return;
        }
        if (dy != 0) {
            // up from the first game: back onto the row
            if (dy < 0 && st.sel == 0) {
                listener.onCue(Sfx.BACK);
                Runnable back = st.current == st.results ? st.listBack : null;
                st.listBack = null;
                goHome();
                if (back != null) back.run();
            }
            else setSel(st.sel + dy);
            return;
        }
        // left / right: the next thing on the row, a platform's games or a tool
        List<Object> row = rowList();
        int at = row.indexOf(st.current);
        if (at < 0) return;
        int k = at + dx;
        if (k < 0 || k >= row.size()) return;
        Object o = row.get(k);
        listener.onCue(Sfx.MOVE);
        if (o instanceof Library.Platform) open((Library.Platform) o);
        else { goHome(); st.sel = clampSel(st.items.indexOf(o)); jumpTo(); fireFocus(); }
    }

    /** After a swipe: the item nearest to where the row or column stopped. */
    private void crossSnap(float pos) {
        int i = clampSel(Math.round(pos / crossStep()));
        if (i != st.sel) {
            st.sel = i;
            listener.onCue(Sfx.MOVE);
            fireFocus();
        }
        ensureVisible();
    }

    /** Where item i is now (home: its icon on the row; in a platform: its line in the column). */
    private void crossRect(int i, RectF out) {
        float u = u(), a = crossAnchor();
        if (st.current == null) {
            float d = i - st.scroll / crossStep(), k = Math.max(0, 1 - Math.abs(d)), s = 112 * u + 52 * u * k;
            float x = a + d * crossStep() + Math.max(-1, Math.min(1, d)) * 26 * u;
            out.set(x - s / 2, rowY() - s / 2, x + s / 2, rowY() + s / 2);
            return;
        }
        float d = i - st.scroll / crossStep();
        float cy = columnY(d), s = 92 * u + 58 * u * Math.max(0, 1 - Math.abs(d));
        out.set(a - 75 * u, cy - s / 2, getWidth() - pad(), cy + s / 2);
    }

    /** Centre line of a game d places after the chosen one; the one before sits above the row. */
    private float columnY(float d) {
        float u = u(), f = focusY(), above = rowY() - 152 * u;
        if (d >= 0) return f + d * 112 * u + (st.current != null ? Math.min(1, d) * 36 * u : 0);
        if (d >= -1) return f + (f - above) * d;
        return above + (d + 1) * 112 * u;
    }

    private int crossColor(Object o) {
        if (o == st.recent) return toolColor("recent", RECENT_COLOR);
        if (o == st.favorites) return toolColor("favorites", FAVORITES_COLOR);
        if (o == st.results) return toolColor("search", SEARCH_COLOR);
        if (o == st.tools) return toolColor("settings", SETTINGS_COLOR);
        if (o instanceof Library.Platform) return ((Library.Platform) o).accent();
        String id = toolId(o);
        if (id == null) return SEARCH_COLOR;
        switch (id) {
            case "continue": return toolColor(id, CONTINUE_COLOR);
            case "add": return toolColor(id, ADD_COLOR);
            case "settings": return toolColor(id, SETTINGS_COLOR);
            case "desktop": return toolColor(id, DESKTOP_COLOR);
            case "stats": return toolColor(id, STATS_COLOR);
            case "random": return toolColor(id, RANDOM_COLOR);
            case "storage": return toolColor(id, STORAGE_COLOR);
            default: return toolColor(id, SEARCH_COLOR);
        }
    }


    /** Pages style: the moving backdrop of the upper screen, in the chosen platform's colour (easing to a new one). */
    private void pagesBackground(Canvas c, float w, float h) {
        if (handheld) { HandheldLook.backdrop(c, p, path, w, h, 0, 0, u(), false); return; }
        Object focus = st.current == null ? selected() : st.current;
        int target = pagesTint && focus instanceof Library.Platform && focus != st.tools ? ((Library.Platform) focus).accent() : WiiLook.CYAN;
        bgFrom = lite || bgFrom == 0 ? target : CrossLook.toward(bgFrom, target, 0.12f);
        if (bgFrom != target) postInvalidateOnAnimation();
        WiiLook.backdrop(c, p, path, w, h, lite ? 0 : android.os.SystemClock.uptimeMillis() / 1000f, bgFrom, u(), 12);
        if (!lite && !dimmed) postInvalidateDelayed(50);
    }

    /**
     * The background colour (moving gently to a new one), and the ribbon of light over it. On a game with a picture of
     * its own, that picture fills the screen soft and darkened instead, as the PSP's menu did: the upper screen shows
     * the same picture or video full size, so the two screens read as one.
     */
    private void crossBackground(Canvas c, float w, float h) {
        Object focus = st.current == null ? selected() : st.current;
        int target = CrossLook.target(crossColor(focus));
        bgFrom = lite ? target : CrossLook.toward(bgFrom, target, 0.12f);
        if (bgFrom != target) postInvalidateOnAnimation();
        CrossLook.background(c, p, w, h, bgFrom);
        Object sel = st.current != null ? selected() : null;
        Bitmap wash = crossGameArt && sel instanceof Library.Game ? gameWash((Library.Game) sel) : null;
        if (wash != washShown) { washBefore = washShown; washShown = wash; washAt = SystemClock.uptimeMillis(); }
        float k = lite ? 1f : Math.min(1f, (SystemClock.uptimeMillis() - washAt) / 280f);
        if (washBefore != null && k < 1f) drawWash(c, washBefore, w, h, 1f - k);
        if (washShown != null) drawWash(c, washShown, w, h, k);
        if (k < 1f) postInvalidateOnAnimation();
        // the ribbon gives way to a game's own picture
        float ribbon = washShown == null ? (washBefore == null ? 1f : k) : 1f - k;
        if (ribbon > 0f) {
            int layer = ribbon < 1f ? c.saveLayerAlpha(0, 0, w, h, Math.round(255 * ribbon)) : -1;
            CrossLook.ribbon(c, p, path, w, h, u(), h * 0.6f, h * 0.09f);
            if (layer >= 0) c.restoreToCount(layer);
        }
        if (!lite && !dimmed) postInvalidateDelayed(50);
    }

    /** PSP style: games with a picture show it soft behind the menu (Settings can turn it off). */
    static boolean crossGameArt = false;
    private Bitmap washShown, washBefore;
    private long washAt;
    private final Paint washPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private static final java.util.concurrent.ExecutorService washLoad = java.util.concurrent.Executors.newSingleThreadExecutor();
    private final Map<Library.Game, Bitmap> washes = new java.util.LinkedHashMap<Library.Game, Bitmap>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Library.Game, Bitmap> e) { return size() > 24; }
    };
    private final java.util.Set<Library.Game> washLooking = new java.util.HashSet<>();
    private static final Bitmap NO_WASH = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);

    /** A tiny copy of the game's background picture (drawn large, it is soft by itself), found off the main thread. */
    private Bitmap gameWash(Library.Game g) {
        Bitmap b = washes.get(g);
        if (b != null) return b == NO_WASH ? null : b;
        if (washLooking.add(g)) washLoad.execute(() -> {
            Bitmap out = null;
            java.io.File f = g.asset("background");
            if (f != null) {
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeFile(f.getPath(), o);
                int sample = 1;
                while (o.outWidth / (sample * 2) >= 96) sample *= 2;
                o.inJustDecodeBounds = false;
                o.inSampleSize = sample;
                Bitmap full = android.graphics.BitmapFactory.decodeFile(f.getPath(), o);
                if (full != null) {
                    // down to a few dozen pixels and back up when drawn: a soft wash with no blur pass
                    int sw = 40, sh = Math.max(1, Math.round(40f * full.getHeight() / full.getWidth()));
                    out = Bitmap.createScaledBitmap(full, sw, sh, true);
                    if (out != full) full.recycle();
                }
            }
            if (out == null) {
                // only a video (the upper screen plays it full-screen): a frame a few seconds in, so both screens match
                java.io.File v = g.asset("video");
                if (v != null) {
                    android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
                    try {
                        r.setDataSource(v.getPath());
                        // videos often fade in from black: the first frame that is not dark, a few seconds apart
                        for (long t : new long[]{4, 9, 15, 24, 2}) {
                            Bitmap fr = r.getFrameAtTime(t * 1_000_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                            if (fr == null) continue;
                            Bitmap small = Bitmap.createScaledBitmap(fr, 40, Math.max(1, Math.round(40f * fr.getHeight() / fr.getWidth())), true);
                            if (small != fr) fr.recycle();
                            if (out != null) out.recycle();
                            out = small;
                            if (brightness(small) > 40) break;
                        }
                    } catch (RuntimeException ignored) {
                    } finally {
                        try { r.release(); } catch (Exception ignored) { }
                    }
                }
            }
            Bitmap done = out == null ? NO_WASH : out;
            post(() -> { washes.put(g, done); washLooking.remove(g); invalidate(); });
        });
        return null;
    }

    /** Average brightness of a small picture, 0 to 255. */
    private static int brightness(Bitmap b) {
        int[] px = new int[b.getWidth() * b.getHeight()];
        b.getPixels(px, 0, b.getWidth(), 0, 0, b.getWidth(), b.getHeight());
        long sum = 0;
        for (int c : px) sum += ((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255);
        return (int) (sum / 10 / Math.max(1, px.length));
    }

    private void drawWash(Canvas c, Bitmap b, float w, float h, float alpha) {
        // fill the screen, cropping the picture's longer side
        float s = Math.max(w / b.getWidth(), h / b.getHeight());
        float bw = b.getWidth() * s, bh = b.getHeight() * s;
        washPaint.setAlpha(Math.round(255 * alpha));
        c.drawBitmap(b, null, new RectF((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2), washPaint);
        p.setColor(0xFF000000);
        p.setAlpha(Math.round((Palette.dark ? 130 : 95) * alpha));
        c.drawRect(0, 0, w, h, p);
        p.setAlpha(255);
    }

    /** White text with a soft shadow, readable on any of the colours. */
    private void glowText(Canvas c, String s, float x, float y, float size, int alpha, boolean bold, Paint.Align a) {
        tp.setShadowLayer(5 * u(), 0, 2 * u(), 0x55000000);
        text(c, s, x, y, size, (alpha << 24) | 0xFFFFFF, bold, a);
        tp.clearShadowLayer();
    }

    /** The icon of a row item: a console, a tool's picture, or the last game for "continue". */
    private void rowIcon(Canvas c, Object o, RectF box) {
        if (o == CONTINUE && !st.recent.games.isEmpty() && !crossWhite) {
            r2.set(box);
            r2.inset(box.width() * 0.12f, box.height() * 0.12f);
            gameIcon(c, st.recent.games.get(0), r2);
            // a play mark on its corner
            float br = r2.width() * 0.2f, bx = r2.right - br * 0.6f, by = r2.bottom - br * 0.6f;
            p.setColor(0xFFFFFFFF);
            p.setShadowLayer(4 * u(), 0, 2 * u(), 0x44000000);
            c.drawCircle(bx, by, br, p);
            p.clearShadowLayer();
            p.setColor(toolColor("continue", CONTINUE_COLOR));
            path.reset();
            path.moveTo(bx - br * 0.32f, by - br * 0.45f);
            path.lineTo(bx + br * 0.5f, by);
            path.lineTo(bx - br * 0.32f, by + br * 0.45f);
            path.close();
            c.drawPath(path, p);
            return;
        }
        ConsoleDrawable d;
        if (crossWhite && !(o instanceof Library.Platform && o != st.recent && o != st.favorites && o != st.results && o != st.tools)) {
            // the cross menu's own white icons, drawn for it (not a recoloured picture)
            Bitmap w = CrossLook.icon(o == st.results ? "search" : o == st.favorites ? "favorites" : o == st.recent ? "recent"
                    : o == st.tools ? "toolbox" : o == CONTINUE ? "continue" : toolId(o));
            if (w != null) {
                d = new ConsoleDrawable("apps", w, false);   // white icons float on the wave, no shadow under them
                d.setBounds((int) box.left, (int) box.top, (int) box.right, (int) box.bottom);
                d.draw(c);
                return;
            }
        }
        if (o instanceof Library.Platform && o != st.recent && o != st.favorites && o != st.results && o != st.tools) {
            Bitmap w = CrossLook.icon((Library.Platform) o);
            if (w != null) {
                d = new ConsoleDrawable("apps", w, false);   // white icons float on the wave, no shadow under them
                d.setBounds((int) box.left, (int) box.top, (int) box.right, (int) box.bottom);
                d.draw(c);
                return;
            }
            d = ConsoleDrawable.of((Library.Platform) o, !crossWhite);
        }
        else {
            String id = o == st.results ? "search" : o == st.favorites ? "favorites" : o == st.tools ? "toolbox" : toolId(o);
            String pic = id == null ? "apps" : id;
            Bitmap b = Theme.toolIcon(pic);
            d = new ConsoleDrawable("apps", b != null ? b : Theme.toolIcon("apps"), !crossWhite);
        }
        d.setBounds((int) box.left, (int) box.top, (int) box.right, (int) box.bottom);
        if (!crossWhite) { d.draw(c); return; }
        // one family: every icon turned to soft white porcelain, its own shading kept as light grey
        int save = c.saveLayer(box.left - 8 * u(), box.top - 8 * u(), box.right + 8 * u(), box.bottom + 12 * u(), whitePaint());
        d.draw(c);
        c.restoreToCount(save);
    }

    private Paint whiteP;
    private Paint whitePaint() {
        if (whiteP == null) {
            whiteP = new Paint();
            whiteP.setColorFilter(CrossLook.white());
        }
        return whiteP;
    }

    /** The names of the tools in the cross menu's tools category, joined for one line. */
    String crossToolNames() {
        StringBuilder b = new StringBuilder();
        for (Object o : st.crossTools) {
            String n = rowLabel(o);
            if (n.isEmpty()) continue;
            if (b.length() > 0) b.append("  ·  ");
            b.append(n);
        }
        return b.toString();
    }

    private String rowLabel(Object o) {
        if (o == ADD_CUT) return t(S.CUT_ADD);
        if (o == CONTINUE) return toolName("continue", t(S.CONTINUE));
        if (o == st.recent) return toolName("recent", t(S.RECENT));
        if (o == st.favorites) return toolName("favorites", t(S.FAVORITES));
        if (o == st.tools) return t(S.CROSS_TOOLS);
        if (o == st.results) return st.listTitle != null ? st.listTitle : I18n.f(S.SEARCH_RESULTS, st.query);
        if (o instanceof Library.Platform) return ((Library.Platform) o).title();
        String id = toolId(o);
        if (id == null) return "";
        switch (id) {
            case "add": return toolName(id, t(S.NEW_ITEM));
            case "search": return toolName(id, t(S.SEARCH));
            case "settings": return toolName(id, t(S.SETTINGS));
            case "desktop": return toolName(id, t(S.ANDROID_DESKTOP));
            case "stats": return toolName(id, t(S.STATS));
            case "random": return toolName(id, t(S.RANDOM_GAME));
            case "storage": return toolName(id, t(S.STORAGE));
            default: return "";
        }
    }

    /** A game's picture with rounded corners, or its coloured card with the first letters. */
    private void gameIcon(Canvas c, Library.Game g, RectF box) {
        float rad = box.width() * 0.14f;
        p.setShadowLayer(8 * u(), 0, 3 * u(), 0x40000000);
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(box, rad, rad, p);
        p.clearShadowLayer();
        c.save();
        path.reset();
        path.addRoundRect(box, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        Bitmap b = icons.tile(g, redraw);
        if (b != null) {
            src.set(0, 0, b.getWidth(), b.getHeight());
            c.drawBitmap(b, src, box, p);
        } else {
            nameTile(c, g, box);
        }
        c.restore();
    }

    private void drawCross(Canvas c) {
        float u = u(), w = getWidth(), h = getHeight(), a = crossAnchor();
        if (w < 2 || h < 2) return;   // the glow below is a gradient, whose radius must be above zero (Android 13)
        List<Object> row = rowList();
        Object chosen = st.current == null ? selected() : st.current;
        int at = row.indexOf(chosen);
        float target = st.current == null ? st.scroll / crossStep() : at;
        if (rowPos < 0 || st.current == null) rowPos = target;
        else if (Math.abs(rowPos - target) > 0.01f) { rowPos += (target - rowPos) * 0.28f; postInvalidateOnAnimation(); }
        else rowPos = target;
        float step = 178 * u;

        c.save();
        c.clipRect(0, 0, w, h - footerH());
        // the column first, so the row's icons sit over games scrolling up past it
        List<?> col = st.current != null ? st.items : chosen == st.tools ? st.crossTools : chosen instanceof Library.Platform ? previewFor((Library.Platform) chosen) : null;
        if (col != null) {
            float pos = st.current != null ? st.scroll / crossStep() : 0;
            int f = (int) Math.floor(pos);
            for (int i = Math.max(0, f - 2); i < Math.min(col.size(), f + 7); i++) {
                Object o = col.get(i);
                if (o instanceof Library.Game) crossLine(c, (Library.Game) o, i - pos, st.current != null && i == st.sel);
                else crossToolLine(c, o, i - pos, st.current != null && i == st.sel);
            }
            if (st.current == null && !col.isEmpty())
                glowText(c, t(S.CROSS_OPEN_HINT), a - 46 * u, columnY(Math.min(col.size(), 6)) - 10 * u, 22 * u, 170, false, Paint.Align.LEFT);
        } else if (st.current == null && chosen == CONTINUE && !st.recent.games.isEmpty()) {
            crossLine(c, st.recent.games.get(0), 0, false);
        }

        // the row
        barHits.clear();
        shownBar.clear();
        if (at < 0 && st.current != null) {
            // a list of its own (search results): its own icon alone
            r.set(a - 82 * u, rowY() - 82 * u, a + 82 * u, rowY() + 82 * u);
            rowIcon(c, st.current, r);
            glowText(c, ellipsize(rowLabel(st.current), w * 0.5f, 30 * u), a, rowY() + 118 * u, 30 * u, 255, true, Paint.Align.CENTER);
        } else {
            int i0 = Math.max(0, (int) rowPos - 2), i1 = Math.min(row.size() - 1, (int) rowPos + 8);
            for (int i = i0; i <= i1; i++) {
                float d = i - rowPos, k = Math.max(0, 1 - Math.abs(d)), s = 112 * u + 52 * u * k;
                float x = a + d * step + Math.max(-1, Math.min(1, d)) * 26 * u;
                if (x + s / 2 < 0 || x - s / 2 > w) continue;
                r.set(x - s / 2, rowY() - s / 2, x + s / 2, rowY() + s / 2);
                barHits.add(new RectF(r));
                shownBar.add(row.get(i));
                if (k > 0.5f) {
                    // a soft light behind the chosen one
                    p.setShader(new android.graphics.RadialGradient(x, rowY(), s * 0.75f, 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                    c.drawCircle(x, rowY(), s * 0.75f, p);
                    p.setShader(null);
                }
                int alpha = (int) (185 + 70 * k);
                int save = alpha < 255 ? c.saveLayerAlpha(r.left - 4 * u, r.top - 4 * u, r.right + 4 * u, r.bottom + 4 * u, alpha) : -1;
                RectF box = new RectF(r);
                rowIcon(c, row.get(i), box);
                if (save >= 0) c.restoreToCount(save);
            }
            if (at >= 0 || st.current == null) {
                Object o = st.current == null ? selected() : st.current;
                String label = rowLabel(o);
                if (o instanceof Library.Platform && o != st.results && o != st.tools) label += "   " + ((Library.Platform) o).games.size();
                glowText(c, ellipsize(label, w * 0.5f, 30 * u), a, rowY() + 118 * u, 30 * u, 255, true, Paint.Align.CENTER);
            }
        }
        c.restore();
    }

    /** Home: the chosen folder's games as they will be listed once it opens. */
    private List<Library.Game> previewFor(Library.Platform pl) {
        if (pl != previewOf) {
            previewOf = pl;
            preview.clear();
            List<Library.Game> all = pl == st.recent || pl == st.favorites ? pl.games : arranged(pl);
            preview.addAll(all.subList(0, Math.min(8, all.size())));
        }
        return preview;
    }

    /** One game in the column, d places from the chosen line. */
    private void crossLine(Canvas c, Library.Game g, float d, boolean chosen) {
        float u = u(), a = crossAnchor(), cy = columnY(d);
        if (cy < -80 * u || cy > getHeight()) return;
        float k = Math.max(0, 1 - Math.abs(d)), big = st.current != null ? k : 0;
        float s = 92 * u + 58 * u * big;
        float fade = d < -0.5f ? 0.55f : 1f;
        int save = fade < 1 ? c.saveLayerAlpha(0, cy - s, getWidth(), cy + s, (int) (255 * fade)) : -1;
        if (chosen && st.menu == null) {
            // a frosted band behind the chosen game, breathing gently
            float pulse = lite ? 1f : 0.8f + 0.2f * (float) Math.sin(SystemClock.uptimeMillis() / 300.0);
            r2.set(a - s / 2 - 18 * u, cy - s / 2 - 12 * u, getWidth() - pad(), cy + s / 2 + 12 * u);
            p.setColor(0xFFFFFFFF);
            p.setAlpha((int) ((Palette.dark ? 34 : 50) * pulse));
            c.drawRoundRect(r2, 26 * u, 26 * u, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * u);
            p.setAlpha((int) (150 * pulse));
            c.drawRoundRect(r2, 26 * u, 26 * u, p);
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            if (!dimmed && !lite) postInvalidateDelayed(40);
        }
        RectF box = new RectF(a - s / 2, cy - s / 2, a + s / 2, cy + s / 2);
        gameIcon(c, g, box);
        float tx = a + 75 * u + 34 * u, maxW = getWidth() - pad() - tx - 20 * u;
        if (chosen) {
            glowText(c, ellipsize(g.title, maxW, 36 * u), tx, cy - 4 * u, 36 * u, 255, true, Paint.Align.LEFT);
            String sub = (isNew(g) ? "● NEW  ·  " : "") + g.platform.title();
            String played = listener.playedLine(g);
            if (played != null && !played.isEmpty()) sub += "  ·  " + played;
            glowText(c, ellipsize(sub, maxW, 23 * u), tx, cy + 34 * u, 23 * u, 215, false, Paint.Align.LEFT);
        } else {
            glowText(c, ellipsize(g.title, maxW, 29 * u), tx, cy + 10 * u, 29 * u, st.current != null ? 225 : 240, false, Paint.Align.LEFT);
        }
        if (save >= 0) c.restoreToCount(save);
    }

    /** A tool in the tools category: its icon and its name. */
    private void crossToolLine(Canvas c, Object o, float d, boolean chosen) {
        float u = u(), a = crossAnchor(), cy = columnY(d);
        if (cy < -80 * u || cy > getHeight()) return;
        float k = Math.max(0, 1 - Math.abs(d)), big = st.current != null ? k : 0, s = 92 * u + 40 * u * big;
        int save = d < -0.5f ? c.saveLayerAlpha(0, cy - s, getWidth(), cy + s, 140) : -1;
        if (chosen && st.menu == null) {
            float pulse = lite ? 1f : 0.8f + 0.2f * (float) Math.sin(SystemClock.uptimeMillis() / 300.0);
            r2.set(a - s / 2 - 18 * u, cy - s / 2 - 8 * u, getWidth() - pad(), cy + s / 2 + 8 * u);
            p.setColor(0xFFFFFFFF);
            p.setAlpha((int) ((Palette.dark ? 34 : 50) * pulse));
            c.drawRoundRect(r2, 26 * u, 26 * u, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * u);
            p.setAlpha((int) (150 * pulse));
            c.drawRoundRect(r2, 26 * u, 26 * u, p);
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            if (!dimmed && !lite) postInvalidateDelayed(40);
        }
        RectF box = new RectF(a - s / 2, cy - s / 2, a + s / 2, cy + s / 2);
        rowIcon(c, o, box);
        glowText(c, rowLabel(o), a + 75 * u + 34 * u, cy + 11 * u, chosen ? 34 * u : 29 * u, 255, chosen, Paint.Align.LEFT);
        if (save >= 0) c.restoreToCount(save);
    }

    /** No header on the cross menu (the date and time are on the upper screen): its touch areas go too. */
    private void crossClock(Canvas c) {
        hitHome.setEmpty(); hitL.setEmpty(); hitR.setEmpty(); hitSearch.setEmpty();
    }

    void setDimmed(boolean d) { dimmed = d; invalidate(); }

    // ---- a one-time tip: one line above the key legend, gone after a while or with a key press ----

    private String tip;
    private long tipShown;
    private static final long TIP_MS = 9000, TIP_MIN_MS = 2500;

    void showTip(String s) {
        tip = s;
        tipShown = SystemClock.uptimeMillis();
        invalidate();
        postDelayed(this::invalidate, TIP_MS + 50);
    }

    boolean tipShowing() { return tip != null && SystemClock.uptimeMillis() - tipShown < TIP_MS; }

    private void drawTip(Canvas c) {
        if (!tipShowing() || st.menu != null || moving()) return;
        float u = u(), size = 23 * u, h = 58 * u, maxW = getWidth() - 2 * pad();
        String s = ellipsize(tip, maxW - 90 * u, size);
        float w = Math.min(maxW, measure(s, size) + 96 * u);
        // fades in over the first fifth of a second
        float a = Math.min(1f, (SystemClock.uptimeMillis() - tipShown) / 200f);
        if (a < 1f) postInvalidateOnAnimation();
        RectF tr = new RectF((getWidth() - w) / 2, getHeight() - footerH() - h - 14 * u, (getWidth() + w) / 2, getHeight() - footerH() - 14 * u);
        int save = c.saveLayerAlpha(tr.left - 20 * u, tr.top - 20 * u, tr.right + 20 * u, tr.bottom + 20 * u, (int) (255 * a));
        card(c, tr, h / 2, Palette.card());
        p.setColor(Palette.accent());
        c.drawCircle(tr.left + h / 2 + 4 * u, tr.centerY(), 15 * u, p);
        text(c, "i", tr.left + h / 2 + 4 * u, tr.centerY() + 8 * u, 21 * u, 0xFFFFFFFF, true, Paint.Align.CENTER);
        text(c, s, tr.left + h + 16 * u, tr.centerY() + 8 * u, size, Palette.text(), false, Paint.Align.LEFT);
        c.restoreToCount(save);
    }

    private void drawItem(Canvas c, int i, boolean selected) {
        tileRect(i, r);
        boolean dock = docked() && i >= gridN();
        if (!dock && r.bottom < headerH() || r.top > getHeight() - footerH() || r.right < 0 || r.left > getWidth()) return;
        drawItemAt(c, st.items.get(i), selected);
    }

    /** One tile drawn into {@link #r}. */
    private void drawItemAt(Canvas c, Object o, boolean selected) {
        if (docked() && isDockTool(o) && !cross) { dockButton(c, o, selected); return; }
        c.save();
        boolean row = listView() && o instanceof Library.Game;
        boolean lifted = selected && moving();
        if (lifted) {
            // lifted: bigger, gently wobbling, until it is dropped
            c.scale(1.13f, 1.13f, r.centerX(), r.centerY());
            c.rotate(2.2f * (float) Math.sin(SystemClock.uptimeMillis() / 110.0), r.centerX(), r.centerY());
        } else if (selected) c.scale(row ? 1.015f : 1.07f, row ? 1.015f : 1.07f, r.centerX(), r.centerY());
        float rad = row ? 18 * u() : r.width() * (st.current == null ? 0.07f : 0.16f);
        RectF outer = null;
        RectF cellR = null;
        if (ios()) {
            // an app icon: the picture on a white (dark: graphite) rounded square, its name below
            cellR = new RectF(r);
            float u = u(), s = Math.min(r.width() * 0.8f, r.height() - 46 * u);
            float top = r.top + (r.height() - s - 40 * u) / 2;
            r.set(r.centerX() - s / 2, top, r.centerX() + s / 2, top + s);
            if (WiiLook.clearGlass() && WiiLook.clearIcons) WiiLook.clearPane(c, p, r, s * 0.235f, u, selected);
            else AppleIcons.drawPicture(c, p, null, r, Palette.dark);
            rad = s * 0.235f;
            bare = true;
            icon = true;
        } else if (paged()) {
            outer = new RectF(r);
            rad = r.width() * 0.15f;
            // the frame: white in light mode, slate in dark mode, softly raised
            WiiLook.raised(c, p, r, rad, handheld ? HandheldLook.frame() : WiiLook.surface(), u());
            float f = r.width() * 0.04f;
            r.inset(f, f);
            rad = Math.max(4 * u(), rad - f * 0.8f);
            bare = st.current == null;
        }
        if (o == st.recent) drawFan(c, rad, st.recent, toolColor("recent", RECENT_COLOR), toolName("recent", t(S.RECENT)));
        else if (o == st.favorites) drawFan(c, rad, st.favorites, toolColor("favorites", FAVORITES_COLOR), toolName("favorites", t(S.FAVORITES)));
        else if (o == CONTINUE) drawContinue(c, rad);
        else if (o == SETTINGS) drawSettings(c, rad);
        else if (o == STATS) drawStatsTile(c, rad);
        else if (o == STORAGE) drawStorageTile(c, rad);
        else if (o == RANDOM) drawRandomTile(c, rad);
        else if (o == DESKTOP) {
            folderShape(c, rad, toolColor("desktop", DESKTOP_COLOR));
            Bitmap ic = Theme.toolIcon("desktop");
            folderContent(c, ic != null ? ic : Theme.toolIcon("apps"), "apps", toolName("desktop", t(S.ANDROID_DESKTOP)), null);
        }
        else if (o == SEARCH) drawSearchTile(c, rad);
        else if (o == ADD) drawAddTile(c, rad);
        else if (o instanceof Library.Platform && (isGenre((Library.Platform) o) && !((Library.Platform) o).ownIcon || ((Library.Platform) o).smart != null && !((Library.Platform) o).games.isEmpty()
                || "SHORTCUTS".equals(((Library.Platform) o).system) && !((Library.Platform) o).ownIcon))
            drawFan(c, rad, (Library.Platform) o, ((Library.Platform) o).accent(), ((Library.Platform) o).title());
        else if (o instanceof Library.Platform) drawFolder(c, (Library.Platform) o, rad);
        else if (o == ADD_CUT) drawAddCut(c, rad);
        else if (listView()) drawRow(c, (Library.Game) o);
        else drawGame(c, (Library.Game) o, rad);
        if (gameNames && gameGrid() && o instanceof Library.Game)
            gameName(c, ((Library.Game) o).title, r.centerX(), outer != null ? outer.bottom : r.bottom, selected);
        if (cellR != null) {
            bare = false;
            icon = false;
            if (selected && !moving()) selRing(c, r);
            String name = o instanceof Library.Platform && o != st.recent && o != st.favorites ? homeLabel((Library.Platform) o) : rowLabel(o);
            if (o == CONTINUE && !st.recent.games.isEmpty()) name = st.recent.games.get(0).title;
            float u = u(), ts = 22 * u;
            p.setShadowLayer(6 * u, 0, 1 * u, Palette.dark ? 0x99000000 : 0x66FFFFFF);
            text(c, ellipsize(name, cellR.width() * 0.92f, ts), r.centerX(), r.bottom + 32 * u, ts, WiiLook.ink(), selected, Paint.Align.CENTER);
            p.clearShadowLayer();
            r.set(cellR);
            c.restore();
            return;
        }
        // the selected tile's name is in the bubble over it; drawn here as well, its top half would peek out above the bubble
        // (only once the page has settled: while it slides the bubble is not drawn, and the tile keeps its own name)
        if (bare && selected && st.menu == null && !moving() && Math.abs(st.scroll - st.scrollTarget) <= 2) bare = false;
        if (bare) {
            bare = false;
            String name = o instanceof Library.Platform && o != st.recent && o != st.favorites ? homeLabel((Library.Platform) o) : rowLabel(o);
            float h = r.height();
            text(c, ellipsize(name, r.width() * 0.88f, h * 0.14f), r.centerX(), r.bottom - h * 0.08f, h * 0.14f, WiiLook.tileText(), true, Paint.Align.CENTER);
        }
        bare = false;
        if (outer != null) { r.set(outer); rad = r.width() * 0.15f; }
        if (selected && paged()) {
            // pages: a bright glow round the frame instead of the pulsing line
            float a = lite ? 1f : 0.8f + 0.2f * (float) Math.sin(SystemClock.uptimeMillis() / 220.0);
            WiiLook.glow(c, p, r, rad, u(), a);
            if (!dimmed && !lite) postInvalidateDelayed(40);
            selected = false;
        }
        if (selected) {
            // Duo Lite: a steady frame instead of a pulse, so an idle screen is not redrawn 25 times a second
            float a = lite ? 1f : 0.65f + 0.35f * (float) Math.sin(SystemClock.uptimeMillis() / 180.0);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6 * u());
            p.setColor(Palette.accent());
            p.setAlpha((int) (255 * a));
            r2.set(r);
            r2.inset(-4 * u(), -4 * u());
            c.drawRoundRect(r2, rad + 4 * u(), rad + 4 * u(), p);
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            if (!dimmed && !lite) postInvalidateDelayed(40);   // the pulse stops under the screensaver
        }
        c.restore();
    }

    /** Set while a pages home tile is drawn: its words are left out, the bubble names it. */
    private boolean bare;

    /** Selection glow of the pages style. */

    /** Pages style background: fine diagonal lines over the usual gradient. */
    private void stripes(Canvas c, float w, float h) {
        float u = u(), gap = 22 * u;
        p.setColor(Palette.text());
        p.setAlpha(Palette.dark ? 10 : 9);
        p.setStrokeWidth(2 * u);
        for (float x = -h; x < w; x += gap) c.drawLine(x, h, x + h, 0, p);
        p.setAlpha(255);
    }

    /** Page dots (or "3 / 12" when there are many) and the arrows to turn pages by touch. */
    private void drawPageDots(Canvas c) {
        float u = u(), w = getWidth(), y = getHeight() - footerH() - dockH() - 28 * u;
        int n = pageCount(), cur = Math.max(0, Math.min(n - 1, Math.round(st.scroll / w)));
        hitPrev.setEmpty();
        hitNext.setEmpty();
        if (n <= 1) return;
        if (n <= 14) {
            float gap = 30 * u, x0 = w / 2 - (n - 1) * gap / 2;
            for (int i = 0; i < n; i++) {
                p.setColor(i == cur ? WiiLook.accent() : Palette.text3());
                c.drawCircle(x0 + i * gap, y, (i == cur ? 9 : 6) * u, p);
            }
        } else {
            text(c, (cur + 1) + " / " + n, w / 2, y + 9 * u, 26 * u, Palette.text2(), true, Paint.Align.CENTER);
        }
        // round arrows at the sides, half over the edge like page tabs
        float ay = gridTop() + pageRowsN() * cellH() / 2, ar = 30 * u;
        for (int d = -1; d <= 1; d += 2) {
            boolean can = d < 0 ? cur > 0 : cur < n - 1;
            if (!can) continue;
            float ax = d < 0 ? ar * 0.6f : w - ar * 0.6f;
            RectF hit = d < 0 ? hitPrev : hitNext;
            hit.set(ax - ar * 1.6f, ay - ar * 2, ax + ar * 1.6f, ay + ar * 2);
            p.setColor(Palette.card());
            p.setShadowLayer(6 * u, 0, 2 * u, Palette.shadow());
            c.drawCircle(ax, ay, ar, p);
            p.clearShadowLayer();
            p.setColor(Palette.text2());
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(5 * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            path.reset();
            float k = ar * 0.32f, cx = ax + (d < 0 ? ar * 0.18f : -ar * 0.18f);
            path.moveTo(cx - d * k * 0.2f + (d < 0 ? 0 : 0), ay - k);
            path.lineTo(cx + d * k * 0.8f, ay);
            path.lineTo(cx - d * k * 0.2f, ay + k);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            p.setStrokeCap(Paint.Cap.BUTT);
        }
    }

    /** Pages style: the selected game's name in a speech bubble above its tile (the tiles carry no names). */
    private void drawBubble(Canvas c) {
        Object o = selected();
        boolean tool = docked() && st.sel >= gridN(), home = st.current == null;
        if (ios() && !tool) return;   // the icons carry their names under them
        if (gameNames && gameGrid() && !tool) return;   // so do the games, with names on
        if (!(o instanceof Library.Game) && !tool && !home || o == null || Math.abs(st.scroll - st.scrollTarget) > 2) return;
        String name = tool || !(o instanceof Library.Game) ? rowLabel(o) : ((Library.Game) o).title;
        if (home && o instanceof Library.Platform && o != st.tools) name += "  ·  " + ((Library.Platform) o).games.size();
        if (o == CONTINUE && !st.recent.games.isEmpty()) name += "  ·  " + st.recent.games.get(0).title;
        float u = u(), size = 24 * u;
        tileRect(st.sel, r);
        String s = ellipsize(name, getWidth() * 0.6f, size);
        float bw = measure(s, size) + 44 * u, bh = 50 * u;
        if (ios()) {
            // over the dock, pointing down at the tool
            float cx = Math.max(pad() + bw / 2, Math.min(getWidth() - pad() - bw / 2, r.centerX()));
            r2.set(cx - bw / 2, r.top - bh - 24 * u, cx + bw / 2, r.top - 24 * u);
            WiiLook.bubble(c, p, path, r2, r.centerX(), false, u);
            text(c, s, r2.centerX(), r2.centerY() + 8 * u, size, WiiLook.ink(), true, Paint.Align.CENTER);
            return;
        }
        boolean below = tool || r.top - bh - 22 * u < headerH();
        float cx = Math.max(pad() + bw / 2, Math.min(getWidth() - pad() - bw / 2, r.centerX()));
        // no room above (top row of a tight grid): sit on the tile's own lower edge
        // rather than hanging over the tile underneath
        // home tiles carry their own names: the bubble sits on the chosen tile's top edge so it never hides the name
        // of the tile above
        boolean onEdge = home && !tool && !below;
        float top = tool ? r.bottom + 20 * u : below ? r.bottom - bh * 0.7f : onEdge ? r.top - bh * 0.45f : r.top - bh - 20 * u;
        r2.set(cx - bw / 2, top, cx + bw / 2, top + bh);
        if (onEdge) WiiLook.raised(c, p, r2, bh / 2, WiiLook.surface(), u);
        else if (!below || tool) WiiLook.bubble(c, p, path, r2, r.centerX(), tool, u);
        else WiiLook.raised(c, p, r2, bh / 2, WiiLook.surface(), u);
        text(c, s, r2.centerX(), r2.centerY() + 8 * u, size, WiiLook.ink(), true, Paint.Align.CENTER);
    }

    private void card(Canvas c, RectF rr, float rad, int color) {
        p.setColor(color);
        p.setShadowLayer(10 * u(), 0, 4 * u(), Palette.shadow());
        c.drawRoundRect(rr, rad, rad, p);
        p.clearShadowLayer();
    }

    /** A game's name under its picture (Settings → Game grid → names), shadowed so it reads over any backdrop. */
    private void gameName(Canvas c, String name, float cx, float bottom, boolean selected) {
        float u = u(), ts = Math.min(21 * u * Palette.textScale, cellW() * 0.125f);
        p.setShadowLayer(5 * u, 0, 1 * u, Palette.dark ? 0x99000000 : 0x88FFFFFF);
        int ink = handheld ? HandheldLook.ink() : paged() ? WiiLook.ink() : Palette.text();
        text(c, ellipsize(name, cellW() * 0.94f, ts), cx, bottom + nameH() * 0.62f, ts, ink, selected, Paint.Align.CENTER);
        p.clearShadowLayer();
    }

    /** A game without a picture: a card in a colour of its own with the title on it, in up to three lines. */
    private void nameTile(Canvas c, Library.Game g, RectF box) {
        p.setColor(0xFF000000 | (g.title.hashCode() & 0x7F7F7F) | 0x404040);
        c.drawRect(box, p);
        boolean small = g.title.length() > 4;
        float size = box.height() * (small ? 0.16f : 0.2f), step = size * Palette.textScale * 1.25f;
        List<String> lines = small ? wrap(g.title, box.width() * 0.84f, size, 3) : java.util.Collections.singletonList(g.title);
        float y = box.centerY() + size * Palette.textScale * 0.36f - (lines.size() - 1) * step / 2;
        for (String line : lines) {
            text(c, line, box.centerX(), y, size, 0xFFFFFFFF, true, Paint.Align.CENTER);
            y += step;
        }
    }

    private void drawGame(Canvas c, Library.Game g, float rad) {
        card(c, r, rad, Palette.card());
        Bitmap b = icons.tile(g, redraw);
        path.reset();
        path.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(path);
        if (b != null) {
            r2.set(r);
            // every picture the same way, by the setting (not by whether the file format has transparency)
            float f = TILE_PAD[Math.max(0, Math.min(3, st.tilePad))];
            if (f > 0) r2.inset(r.width() * f, r.height() * f);
            src.set(0, 0, b.getWidth(), b.getHeight());
            c.drawBitmap(b, src, r2, p);
        } else {
            nameTile(c, g, r);
        }
        c.restore();
        if (isNew(g)) newBadge(c);
    }

    private static final long NEW_MS = 7L * 24 * 3600_000;
    /** Margin around game pictures for Settings → Cover margin (fill, small, medium, large). */
    static final float[] TILE_PAD = {0f, 0.05f, 0.09f, 0.13f};

    /** Settings → NEW badges; and the games the player marked as seen. */
    static boolean newBadges = true;
    static final java.util.Set<String> seenNew = new java.util.HashSet<>();

    /** Added in the last week, not played yet and not marked as seen. */
    boolean isNew(Library.Game g) {
        return newBadges && g.added > 0 && System.currentTimeMillis() - g.added < NEW_MS && !seenNew.contains(g.key())
                && listener.playedLine(g) == null;
    }

    /** The games of a folder that still show a NEW badge. */
    List<Library.Game> newIn(Library.Platform pl) {
        List<Library.Game> out = new ArrayList<>();
        for (Library.Game g : pl.games) if (isNew(g)) out.add(g);
        return out;
    }

    private void newBadge(Canvas c) {
        float u = u(), h = 30 * u, w = 68 * u;
        r2.set(r.left + 8 * u, r.top + 8 * u, r.left + 8 * u + w, r.top + 8 * u + h);
        p.setShadowLayer(4 * u, 0, 2 * u, 0x44000000);
        p.setColor(0xFFE8463E);
        c.drawRoundRect(r2, h / 2, h / 2, p);
        p.clearShadowLayer();
        text(c, "NEW", r2.centerX(), r2.centerY() + 7 * u, 19 * u, 0xFFFFFFFF, true, Paint.Align.CENTER);
    }

    /** List view row: icon, name, platform and play time. */
    private void drawRow(Canvas c, Library.Game g) {
        float u = u(), h = r.height(), rad = 18 * u;
        card(c, r, rad, Palette.card());
        float s = h - 20 * u;
        r2.set(r.left + 10 * u, r.top + 10 * u, r.left + 10 * u + s, r.top + 10 * u + s);
        Bitmap b = icons.tile(g, redraw);
        c.save();
        path.reset();
        path.addRoundRect(r2, 12 * u, 12 * u, Path.Direction.CW);
        c.clipPath(path);
        if (b != null) {
            src.set(0, 0, b.getWidth(), b.getHeight());
            c.drawBitmap(b, src, r2, p);
        } else {
            p.setColor(Palette.cardSoft());
            c.drawRect(r2, p);
        }
        c.restore();
        float tx = r2.right + 24 * u, maxW = r.right - tx - 24 * u;
        text(c, ellipsize(g.title, maxW, 30 * u), tx, r.top + h * 0.45f, 30 * u, Palette.text(), true, Paint.Align.LEFT);
        String sub = (isNew(g) ? "● NEW  ·  " : "") + g.platform.title();
        String played = listener.playedLine(g);
        if (played != null && !played.isEmpty()) sub += "  ·  " + played;
        text(c, ellipsize(sub, maxW, 22 * u), tx, r.top + h * 0.78f, 22 * u, Palette.text2(), false, Paint.Align.LEFT);
    }

    /** Colours of the home-page tool folders. */
    static final int RECENT_COLOR = 0xFFF0943A, SEARCH_COLOR = 0xFF2F8BFF, SETTINGS_COLOR = 0xFF5E7186, ADD_COLOR = 0xFF9B7BE0,
            FAVORITES_COLOR = 0xFFE8B52E, CONTINUE_COLOR = 0xFF2BAE66, DESKTOP_COLOR = 0xFF3D8B8B, STATS_COLOR = 0xFF6366F1, RANDOM_COLOR = 0xFFE07A3F, STORAGE_COLOR = 0xFF14A38B;

    /** Folder body (tab + front) in {@code color}, drawn into {@link #r}. */
    private void folderShape(Canvas c, float rad, int color) {
        float w = r.width(), h = r.height();
        if (icon) return;
        if (paged()) {
            // handheld home: every tile the same plain card, the picture says what it is
            if (handheld) HandheldLook.tileFill(c, p, r, rad);
            else WiiLook.tileFill(c, p, r, rad, color);
            return;
        }
        r2.set(r.left, r.top, r.left + w * 0.42f, r.top + h * 0.3f);
        p.setColor(mul(color, 0.72f));
        c.drawRoundRect(r2, rad, rad, p);
        r2.set(r.left, r.top + h * 0.12f, r.right, r.bottom);
        p.setShadowLayer(10 * u(), 0, 4 * u(), Palette.shadow());
        p.setShader(new LinearGradient(0, r2.top, 0, r2.bottom, lighten(color), color, Shader.TileMode.CLAMP));
        c.drawRoundRect(r2, rad, rad, p);
        p.setShader(null);
        p.clearShadowLayer();
    }

    /** Picture in the folder's top-right area, label bottom-left, small note bottom-right. */
    private void folderContent(Canvas c, Bitmap pic, String fallback, String label, String note) {
        float w = r.width(), h = r.height();
        ConsoleDrawable d = new ConsoleDrawable(fallback, pic, false);
        if (icon) d.setBounds((int) (r.left + w * 0.16f), (int) (r.top + h * 0.16f), (int) (r.right - w * 0.16f), (int) (r.bottom - h * 0.16f));
        else if (bare) d.setBounds((int) (r.left + w * 0.2f), (int) (r.top + h * 0.12f), (int) (r.right - w * 0.2f), (int) (r.bottom - h * 0.3f));
        else if (paged()) d.setBounds((int) (r.left + w * 0.18f), (int) (r.top + h * 0.1f), (int) (r.right - w * 0.18f), (int) (r.bottom - h * 0.3f));
        else d.setBounds((int) (r.left + w * 0.4f), (int) (r.top + h * 0.18f), (int) (r.right - w * 0.05f), (int) (r.bottom - h * 0.28f));
        d.draw(c);
        text(c, ellipsize(label, w * 0.7f, h * 0.16f), r.left + w * 0.07f, r.bottom - h * 0.12f, h * 0.16f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        if (note != null)
            text(c, note, r.right - w * 0.07f, r.bottom - h * 0.12f, h * 0.12f, 0xDDFFFFFF, true, Paint.Align.RIGHT);
    }

    /** A platform's name on its tile: the short one ("GBA") unless it has a name of its own. */
    private String homeLabel(Library.Platform pl) {
        return pl.label != null || isNative(pl) || pl.isCustom() || Library.UNSORTED.equals(pl.name) ? pl.title() : Library.shortLabel(pl.name);
    }

    private void drawFolder(Canvas c, Library.Platform pl, float rad) {
        folderShape(c, rad, pl.accent());
        float w = r.width(), h = r.height();
        ConsoleDrawable d = ConsoleDrawable.of(pl, false);
        if (icon) d.setBounds((int) (r.left + w * 0.1f), (int) (r.top + h * 0.1f), (int) (r.right - w * 0.1f), (int) (r.bottom - h * 0.1f));
        else if (bare) d.setBounds((int) (r.left + w * 0.12f), (int) (r.top + h * 0.07f), (int) (r.right - w * 0.12f), (int) (r.bottom - h * 0.25f));
        else if (paged()) d.setBounds((int) (r.left + w * 0.14f), (int) (r.top + h * 0.08f), (int) (r.right - w * 0.14f), (int) (r.bottom - h * 0.28f));
        else d.setBounds((int) (r.left + w * 0.4f), (int) (r.top + h * 0.18f), (int) (r.right - w * 0.05f), (int) (r.bottom - h * 0.28f));
        d.draw(c);
        String label = homeLabel(pl);
        text(c, ellipsize(label, w * 0.7f, h * 0.16f), r.left + w * 0.07f, r.bottom - h * 0.12f, h * 0.16f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        text(c, String.valueOf(pl.games.size()), r.right - w * 0.07f, r.bottom - h * 0.12f, h * 0.12f, 0xDDFFFFFF, true, Paint.Align.RIGHT);
    }

    /** The last game played, large, with a play mark: A jumps straight back into it. */
    private void drawContinue(Canvas c, float rad) {
        folderShape(c, rad, toolColor("continue", CONTINUE_COLOR));
        if (st.recent.games.isEmpty()) return;
        Library.Game g = st.recent.games.get(0);
        float w = r.width(), h = r.height(), s = h * (icon ? 0.66f : bare ? 0.54f : 0.44f);
        float my = r.top + h * (icon ? 0.5f : 0.42f);
        if (bare) r2.set(r.centerX() - s / 2, my - s / 2, r.centerX() + s / 2, my + s / 2);
        else r2.set(r.right - w * 0.07f - s, r.top + h * 0.19f, r.right - w * 0.07f, r.top + h * 0.19f + s);
        p.setColor(0xFFFFFFFF);
        p.setShadowLayer(6 * u(), 0, 3 * u(), 0x40000000);
        c.drawRoundRect(r2, s * 0.16f, s * 0.16f, p);
        p.clearShadowLayer();
        Bitmap b = icons.tile(g, redraw);
        if (b != null) {
            c.save();
            path.reset();
            path.addRoundRect(r2, s * 0.16f, s * 0.16f, Path.Direction.CW);
            c.clipPath(path);
            RectF ir = new RectF(r2);
            if (b.hasAlpha()) ir.inset(s * 0.1f, s * 0.1f);
            src.set(0, 0, b.getWidth(), b.getHeight());
            c.drawBitmap(b, src, ir, p);
            c.restore();
        } else if (icons.tileMissing(g)) {
            c.save();
            path.reset();
            path.addRoundRect(r2, s * 0.16f, s * 0.16f, Path.Direction.CW);
            c.clipPath(path);
            nameTile(c, g, r2);
            c.restore();
        }
        // play icon in front of the label, on its own line below the picture
        float br = h * (bare ? 0.1f : 0.075f), bx = bare ? r2.right - br * 0.4f : r.left + w * 0.07f + br, by = bare ? r2.bottom - br * 0.4f : r.bottom - h * 0.12f - h * 0.055f;
        p.setColor(0xFFFFFFFF);
        c.drawCircle(bx, by, br, p);
        p.setColor(toolColor("continue", CONTINUE_COLOR));
        path.reset();
        path.moveTo(bx - br * 0.32f, by - br * 0.45f);
        path.lineTo(bx + br * 0.5f, by);
        path.lineTo(bx - br * 0.32f, by + br * 0.45f);
        path.close();
        c.drawPath(path, p);
        float lx = bx + br + w * 0.03f;
        text(c, ellipsize(toolName("continue", t(S.CONTINUE)), r.right - w * 0.07f - lx, h * 0.15f), lx, r.bottom - h * 0.12f, h * 0.15f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        text(c, ellipsize(g.title, r2.left - r.left - w * 0.12f, h * 0.09f), r.left + w * 0.07f, r.top + h * 0.3f, h * 0.09f, 0xDDFFFFFF, true, Paint.Align.LEFT);
    }

    private void drawFan(Canvas c, float rad, Library.Platform pl, int color, String label) {
        folderShape(c, rad, color);
        float w = r.width(), h = r.height();
        // the first three games with a picture fanned out in the picture area (games just copied over often have no
        // cover yet, and three blank cards made the folder look empty); without enough pictures the first games as they are
        java.util.List<Library.Game> fan = new java.util.ArrayList<>(3);
        for (int i = 0; i < Math.min(24, pl.games.size()) && fan.size() < 3; i++)
            if (!icons.tileMissing(pl.games.get(i))) fan.add(pl.games.get(i));
        for (int i = 0; i < pl.games.size() && fan.size() < 3; i++) if (!fan.contains(pl.games.get(i))) fan.add(pl.games.get(i));
        int n = fan.size();
        float s = h * (bare ? 0.42f : 0.36f), cx = r.left + w * (paged() ? 0.5f : 0.66f), cy = r.top + h * (icon ? 0.5f : bare ? 0.44f : 0.42f);
        float[] dx = {-0.42f, 0.42f, 0f}, rot = {-12, 12, 0};
        int[] order = n == 3 ? new int[]{2, 1, 0} : n == 2 ? new int[]{1, 0} : new int[]{0};
        for (int i : order) {
            Bitmap b = icons.tile(fan.get(i), redraw);
            int slot = n == 1 ? 2 : i == 0 ? 2 : i == 1 ? 0 : 1;
            c.save();
            c.translate(cx + dx[slot] * s, cy);
            c.rotate(rot[slot]);
            r2.set(-s / 2, -s / 2, s / 2, s / 2);
            p.setColor(0xFFFFFFFF);
            p.setShadowLayer(6 * u(), 0, 3 * u(), 0x40000000);
            c.drawRoundRect(r2, s * 0.16f, s * 0.16f, p);
            p.clearShadowLayer();
            if (b != null) {
                path.reset();
                path.addRoundRect(r2, s * 0.16f, s * 0.16f, Path.Direction.CW);
                c.clipPath(path);
                float f = TILE_PAD[Math.max(0, Math.min(3, st.tilePad))];
                if (f > 0) r2.inset(s * f, s * f);
                src.set(0, 0, b.getWidth(), b.getHeight());
                c.drawBitmap(b, src, r2, p);
            } else {
                // no picture: the same coloured card with the title as in the game grid
                Library.Game g = fan.get(i);
                path.reset();
                path.addRoundRect(r2, s * 0.16f, s * 0.16f, Path.Direction.CW);
                c.clipPath(path);
                nameTile(c, g, r2);
            }
            c.restore();
        }
        text(c, ellipsize(label, w * 0.7f, h * 0.16f), r.left + w * 0.07f, r.bottom - h * 0.12f, h * 0.16f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        text(c, String.valueOf(pl.games.size()), r.right - w * 0.07f, r.bottom - h * 0.12f, h * 0.12f, 0xDDFFFFFF, true, Paint.Align.RIGHT);
    }

    /** Statistics tile: three rising bars drawn in white. */
    private void drawRandomTile(Canvas c, float rad) {
        folderShape(c, rad, toolColor("random", RANDOM_COLOR));
        Bitmap ic = Theme.toolIcon("random");
        if (ic != null) {
            folderContent(c, ic, "apps", toolName("random", t(S.RANDOM_GAME)), null);
            return;
        }
        // a white die showing five
        float w = r.width(), h = r.height(), s = h * 0.36f, x = r.right - w * 0.1f - s, y = r.top + h * 0.2f;
        r2.set(x, y, x + s, y + s);
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(r2, s * 0.2f, s * 0.2f, p);
        p.setColor(toolColor("random", RANDOM_COLOR));
        float d = s * 0.09f;
        float[][] pips = {{0.27f, 0.27f}, {0.73f, 0.27f}, {0.5f, 0.5f}, {0.27f, 0.73f}, {0.73f, 0.73f}};
        for (float[] q : pips) c.drawCircle(x + s * q[0], y + s * q[1], d, p);
        text(c, ellipsize(toolName("random", t(S.RANDOM_GAME)), w * 0.7f, h * 0.16f), r.left + w * 0.07f, r.bottom - h * 0.12f, h * 0.16f, 0xFFFFFFFF, true, Paint.Align.LEFT);
    }

    /** Opens the game's platform with the cursor on it. */
    void reveal(Library.Game g) {
        if (g == null || g.platform == null) return;
        open(g.platform);
        int i = st.items.indexOf(g);
        if (i >= 0) {
            st.sel = i;
            jumpTo();
            fireFocus();
        }
    }

    /** The storage tile: its picture, or a drawn gauge of how full the card is. */
    private void drawStorageTile(Canvas c, float rad) {
        folderShape(c, rad, toolColor("storage", STORAGE_COLOR));
        Bitmap ic = Theme.toolIcon("storage");
        String name = toolName("storage", t(S.STORAGE));
        if (ic != null) {
            folderContent(c, ic, "apps", name, null);
            return;
        }
        float w = r.width(), h = r.height();
        r2.set(r.left + w * 0.5f, r.top + h * 0.3f, r.right - w * 0.1f, r.top + h * 0.44f);
        p.setColor(0x55FFFFFF);
        c.drawRoundRect(r2, r2.height() / 2, r2.height() / 2, p);
        float used = storageUsed < 0 ? 0.6f : storageUsed;
        r2.right = r2.left + r2.width() * Math.max(0.08f, Math.min(1f, used));
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(r2, r2.height() / 2, r2.height() / 2, p);
        text(c, ellipsize(name, w * 0.7f, h * 0.16f), r.left + w * 0.07f, r.bottom - h * 0.12f, h * 0.16f, 0xFFFFFFFF, true, Paint.Align.LEFT);
    }

    /** How full the games' card is (0-1), for the drawn storage gauge; negative while unknown. */
    static float storageUsed = -1;

    private void drawStatsTile(Canvas c, float rad) {
        folderShape(c, rad, toolColor("stats", STATS_COLOR));
        Bitmap ic = Theme.toolIcon("stats");
        if (ic != null) {
            folderContent(c, ic, "apps", toolName("stats", t(S.STATS)), null);
            return;
        }
        float w = r.width(), h = r.height(), bw = w * 0.085f, gap = w * 0.045f, base = r.top + h * 0.66f;
        float x = r.right - w * 0.1f - 3 * bw - 2 * gap;
        float[] hs = {0.18f, 0.3f, 0.42f};
        for (int i = 0; i < 3; i++) {
            r2.set(x, base - h * hs[i], x + bw, base);
            p.setColor(i == 2 ? 0xFFFFFFFF : 0xCCFFFFFF);
            p.setShadowLayer(5 * u(), 0, 2 * u(), 0x33000000);
            c.drawRoundRect(r2, bw * 0.3f, bw * 0.3f, p);
            p.clearShadowLayer();
            x += bw + gap;
        }
        text(c, ellipsize(toolName("stats", t(S.STATS)), w * 0.7f, h * 0.16f), r.left + w * 0.07f, r.bottom - h * 0.12f, h * 0.16f, 0xFFFFFFFF, true, Paint.Align.LEFT);
    }

    private void drawSettings(Canvas c, float rad) {
        folderShape(c, rad, toolColor("settings", SETTINGS_COLOR));
        folderContent(c, Theme.toolIcon("settings"), "gear", toolName("settings", t(S.SETTINGS)), null);
    }

    private void drawAddTile(Canvas c, float rad) {
        folderShape(c, rad, toolColor("add", ADD_COLOR));
        // dashed inner outline, so it reads as "make a new one"
        float inset = 8 * u();
        r2.set(r.left + inset, r.top + r.height() * 0.12f + inset, r.right - inset, r.bottom - inset);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * u());
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{12 * u(), 9 * u()}, 0));
        p.setColor(0x99FFFFFF);
        c.drawRoundRect(r2, rad * 0.8f, rad * 0.8f, p);
        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
        folderContent(c, Theme.toolIcon("add"), "apps", toolName("add", t(S.NEW_ITEM)), "+");
    }

    /** The Shortcuts folder's last tile: a dashed card with a plus, like the "new folder" one. */
    private void drawAddCut(Canvas c, float rad) {
        boolean row = listView();
        float rr = row ? 18 * u() : rad;
        card(c, r, rr, Palette.cardSoft());
        float inset = 6 * u();
        r2.set(r.left + inset, r.top + inset, r.right - inset, r.bottom - inset);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * u());
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{12 * u(), 9 * u()}, 0));
        p.setColor(Palette.text3());
        c.drawRoundRect(r2, rr * 0.8f, rr * 0.8f, p);
        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
        float h = r.height();
        if (row) {
            text(c, "+  " + t(S.CUT_ADD), r.left + 28 * u(), r.centerY() + h * 0.12f, h * 0.32f, Palette.text2(), true, Paint.Align.LEFT);
            return;
        }
        text(c, "+", r.centerX(), r.centerY() + h * 0.06f, h * 0.36f, Palette.text2(), false, Paint.Align.CENTER);
        text(c, ellipsize(t(S.CUT_ADD), r.width() * 0.86f, h * 0.11f), r.centerX(), r.bottom - h * 0.12f, h * 0.11f, Palette.text2(), true, Paint.Align.CENTER);
    }

    /** Installed Android games and apps, which run without an emulator. */
    private static boolean isNative(Library.Platform p) { return p.system.equals("ANDROID") || p.system.equals("APPS") || p.system.equals("SHORTCUTS"); }

    private void drawSearchTile(Canvas c, float rad) {
        folderShape(c, rad, toolColor("search", SEARCH_COLOR));
        folderContent(c, Theme.toolIcon("search"), "search", toolName("search", t(S.SEARCH)), "R3");
    }

    /** A list of games under its own title (e.g. most played), shown on the results page. */
    void showList(String title, List<Library.Game> games) { showList(title, games, null); }

    /** @param back what B does on the list instead of going home, or null */
    void showList(String title, List<Library.Game> games, Runnable back) {
        showResults("", games);
        st.listTitle = title;
        st.listBack = back;
        invalidate();
    }

    /** Shows search results as their own page; called again as the query changes. */
    void showResults(String query, List<Library.Game> games) {
        st.listTitle = null;
        st.listBack = null;
        st.query = query;
        st.results.games.clear();
        st.results.games.addAll(games);
        if (st.current != st.results) {
            open(st.results);
        } else {
            // the same page again (typing, or the pinyin index finished after a rescan): stay on the game that was picked
            Object was = st.sel >= 0 && st.sel < st.items.size() ? st.items.get(st.sel) : null;
            st.items.clear();
            st.items.addAll(games);
            int keep = was == null ? -1 : st.items.indexOf(was);
            if (keep < 0 && was instanceof Library.Game) {
                String k = ((Library.Game) was).key();
                for (int i = 0; i < st.items.size(); i++)
                    if (st.items.get(i) instanceof Library.Game && k.equals(((Library.Game) st.items.get(i)).key())) { keep = i; break; }
            }
            st.sel = clampSel(Math.max(0, keep));
            jumpTo();
            fireFocus();
        }
    }

    private void pill(Canvas c, RectF rr, String s, boolean on) {
        p.setColor(on ? Palette.accent() : Palette.pill());
        p.setShadowLayer(6 * u(), 0, 2 * u(), 0x22000000);
        c.drawRoundRect(rr, rr.height() / 2, rr.height() / 2, p);
        p.clearShadowLayer();
        text(c, s, rr.centerX(), rr.centerY() + rr.height() * 0.17f, rr.height() * 0.45f, on ? 0xFFFFFFFF : Palette.pillText(), true, Paint.Align.CENTER);
    }

    private void drawHeader(Canvas c) {
        float u = u(), y = 22 * u, hh = 52 * u, x = pad();
        if (ios()) {
            hitL.setEmpty(); hitR.setEmpty(); hitHome.setEmpty(); hitSearch.setEmpty();
            int shown = homePlatforms().size();
            String right = I18n.f(st.homeMode == 1 ? S.GENRES_COUNT : st.homeMode == 2 ? S.SERIES_COUNT : S.PLATFORMS_COUNT, shown);
            text(c, right, getWidth() - pad(), 42 * u, 24 * u, WiiLook.ink2(), true, Paint.Align.RIGHT);
            return;
        }
        if (topDock()) {
            hitL.setEmpty(); hitR.setEmpty(); hitHome.setEmpty(); hitSearch.setEmpty();
            int shown = homePlatforms().size();
            String right = I18n.f(st.homeMode == 1 ? S.GENRES_COUNT : st.homeMode == 2 ? S.SERIES_COUNT : S.PLATFORMS_COUNT, shown);
            float tw = measure(right, hh * 0.42f);
            text(c, right, getWidth() - pad(), y + hh * 0.68f, hh * 0.42f, WiiLook.ink(), true, Paint.Align.RIGHT);
            p.setColor(Palette.dark ? 0x26FFFFFF : 0x1F222B36);
            c.drawRect(getWidth() - pad() - tw - 30 * u, y + 8 * u, getWidth() - pad() - tw - 28 * u, y + hh - 8 * u, p);
            c.drawRect(pad() * 0.5f, headerH() - 2 * u, getWidth() - pad() * 0.5f, headerH() - u, p);
            return;
        }
        if (pages) { pagesHeader(c); return; }
        // on the home page L/R scroll it (see homeShoulders), so the tab bar's L/R marks show inside a console only
        boolean tabsLR = st.current != null;
        if (tabsLR) {
            hitL.set(x, y + 6 * u, x + 54 * u, y + hh - 6 * u);
            pill(c, hitL, "L", false);
            x = hitL.right + 14 * u;
        } else hitL.setEmpty();
        String home = "⌂ " + t(S.HOME);
        hitHome.set(x, y, x + Math.max(150 * u, measure(home, hh * 0.45f) + 60 * u), y + hh);
        pill(c, hitHome, home, st.current == null);
        x = hitHome.right + 14 * u;
        if (st.current != null) {
            String s = st.current == st.recent ? t(S.RECENT) : st.current == st.favorites ? t(S.FAVORITES)
                    : st.current == st.results ? (st.listTitle != null ? st.listTitle : I18n.f(S.SEARCH_RESULTS, st.query)) : st.current.title();
            s = ellipsize(s, 420 * u, hh * 0.45f);
            r2.set(x, y, x + measure(s, hh * 0.45f) + 60 * u, y + hh);
            pill(c, r2, s, true);
            x = r2.right + 14 * u;
        }
        if (tabsLR) {
            hitR.set(x, y + 6 * u, x + 54 * u, y + hh - 6 * u);
            pill(c, hitR, "R", false);
        } else hitR.setEmpty();
        // search button at the right edge, count just left of it
        float sw = measure("⌕ " + t(S.SEARCH), hh * 0.45f) + 50 * u;
        hitSearch.set(getWidth() - pad() - sw, y, getWidth() - pad(), y + hh);
        pill(c, hitSearch, "⌕ " + t(S.SEARCH), false);
        int shown = homePlatforms().size();
        String right = st.current == null ? I18n.f(st.homeMode == 1 ? S.GENRES_COUNT : st.homeMode == 2 ? S.SERIES_COUNT : S.PLATFORMS_COUNT, shown) : I18n.f(S.GAMES_COUNT, st.items.size() - (st.items.contains(ADD_CUT) ? 1 : 0));
        float rx = hitSearch.left - 20 * u;
        if (rx - measure(right, hh * 0.42f) > hitR.right + 10 * u)
            text(c, right, rx, y + hh * 0.68f, hh * 0.42f, Palette.text2(), true, Paint.Align.RIGHT);
    }

    /** Channel pages inside a folder: a round home button, the path in a white pill, the count on the right. */
    private void pagesHeader(Canvas c) {
        float u = u(), y = 18 * u, d = 60 * u, x = pad();
        hitL.setEmpty(); hitR.setEmpty();
        hitHome.set(x, y, x + d, y + d);
        WiiLook.roundButton(c, p, hitHome, "home", u);
        String where = st.current == st.recent ? t(S.RECENT) : st.current == st.favorites ? t(S.FAVORITES)
                : st.current == st.results ? (st.listTitle != null ? st.listTitle : I18n.f(S.SEARCH_RESULTS, st.query)) : st.current.title();
        String home = t(S.HOME);
        float size = 25 * u, gap = 16 * u, sep = measure("›", size);
        String count = I18n.f(S.GAMES_COUNT, st.items.size() - (st.items.contains(ADD_CUT) ? 1 : 0));
        float cw = measure(count, size), sw = d;
        hitSearch.set(getWidth() - pad() - sw, y, getWidth() - pad(), y + d);
        WiiLook.roundButton(c, p, hitSearch, "search", u);
        float right = hitSearch.left - 28 * u;
        text(c, count, right, y + d * 0.62f, size, WiiLook.ink(), true, Paint.Align.RIGHT);
        float maxW = right - cw - 40 * u - (hitHome.right + 16 * u) - 2 * 28 * u - measure(home, size) - sep - 2 * gap;
        where = ellipsize(where, Math.max(80 * u, maxW), size);
        float pw = 28 * u + measure(home, size) + gap + sep + gap + measure(where, size) + 28 * u;
        r2.set(hitHome.right + 16 * u, y + 4 * u, hitHome.right + 16 * u + pw, y + d - 4 * u);
        WiiLook.glass(c, p, r2, r2.height() / 2, u);
        float tx = r2.left + 28 * u, ty = r2.centerY() + 9 * u;
        text(c, home, tx, ty, size, WiiLook.ink2(), false, Paint.Align.LEFT);
        tx += measure(home, size) + gap;
        text(c, "›", tx, ty, size, WiiLook.ink2(), false, Paint.Align.LEFT);
        tx += sep + gap;
        text(c, where, tx, ty, size, WiiLook.link(), true, Paint.Align.LEFT);
        p.setColor(Palette.dark ? 0x26FFFFFF : 0x1F222B36);
        c.drawRect(pad() * 0.5f, headerH() - 2 * u, getWidth() - pad() * 0.5f, headerH() - u, p);
    }

    private void drawFooter(Canvas c) {
        if (footerH() <= 0) {
            hitZoom.setEmpty();
            hitSort.setEmpty();
            return;
        }
        float u = u(), top = getHeight() - footerH(), cy = top + footerH() / 2;
        if (cross) {
            // cross menu: a dark veil over the colour instead of a white bar
            p.setColor(Palette.dark ? 0x66000000 : 0x40000000);
            c.drawRect(0, top, getWidth(), getHeight(), p);
        } else if (pages) {
            r2.set(pad() * 0.5f, top + 6 * u, getWidth() - pad() * 0.5f, getHeight() - 8 * u);
            WiiLook.glass(c, p, r2, r2.height() / 2, u);
        } else {
            p.setColor(Palette.footer());
            c.drawRect(0, top, getWidth(), getHeight(), p);
            p.setColor(Palette.footerLine());
            c.drawRect(0, top, getWidth(), top + 2 * u, p);
        }
        float x = pad();
        Object sel = selected();
        if (moving()) {
            x = hintItem(c, x, cy, "✥", t(S.MOVE_TILE));
            x = hintItem(c, x, cy, "A", t(S.DROP_TILE));
            x = hintItem(c, x, cy, "B", t(S.CANCEL));
            hintItem(c, x, cy, "X", st.moveCount > 1 ? I18n.f(S.MOVE_MORE_N, st.moveCount) : t(S.MOVE_MORE));
            hitZoom.setEmpty();
            hitSort.setEmpty();
            return;
        }
        if (st.typing) {
            x = hintItem(c, x, cy, "A", t(S.KB_TYPE));
            x = hintItem(c, x, cy, "B", t(S.KB_DELETE));
            x = hintItem(c, x, cy, "X", t(S.SPACE_KEY));
            x = hintItem(c, x, cy, "Y", t(S.SYSTEM_KEYBOARD));
            x = hintItem(c, x, cy, "L", t(S.VOICE));
            x = hintItem(c, x, cy, "START", t(S.KB_DONE));
            askHint(c, x, cy);
            hitZoom.setEmpty();
            hitSort.setEmpty();
            return;
        }
        if (shows(FOOT_A)) x = hintItem(c, x, cy, "A", sel instanceof Library.Game ? t(S.PLAY) : t(S.OPEN));
        if (st.current != null && shows(FOOT_B)) x = hintItem(c, x, cy, "B", t(S.BACK));
        if (!shows(FOOT_Y)) {
            // menu hint left out
        } else if (st.current == null && toolId(sel) != null) {
            x = hintItem(c, x, cy, "Y", t(S.EDIT_FOLDER));
        } else if (sel instanceof Library.Game) {
            x = hintItem(c, x, cy, "Y", t(S.GAME_MENU));
        } else if (sel instanceof Library.Platform && ((Library.Platform) sel).isCustom()) {
            x = hintItem(c, x, cy, "Y", t(S.EDIT_FOLDER));
        } else if (sel instanceof Library.Platform && isGenre((Library.Platform) sel)) {
            x = hintItem(c, x, cy, "Y", t(S.ICON));
        } else if (sel instanceof Library.Platform && !isPseudo((Library.Platform) sel)) {
            x = hintItem(c, x, cy, "Y", t(S.GAME_MENU));
        }
        hitZoom.setEmpty();
        hitSort.setEmpty();
        if (st.current == null && shows(FOOT_SEL)) {
            float x0 = x;
            x = hintItem(c, x, cy, "SEL", st.homeMode == 0 ? t(S.HOME_BY_GENRE) : st.homeMode == 1 ? t(S.HOME_BY_SERIES) : t(S.HOME_BY_PLATFORM));
            hitSort.set(x0, top, x, getHeight());
        }
        if (st.current != null && !cross) {
            float x0 = x;
            if (shows(FOOT_X)) {
                x = hintItem(c, x, cy, "X", t(S.SIZE) + " · " + zoomName(st.zoom));
                hitZoom.set(x0, top, x, getHeight());
            }
            if (st.current != st.recent && shows(FOOT_SEL)) {
                x0 = x;
                x = hintItem(c, x, cy, "SEL", t(S.SORT) + " · " + t(SORT_LABELS[st.sortMode]) + (st.langFilter == null ? "" : " · " + st.langFilter));
                hitSort.set(x0, top, x, getHeight());
            }
        }
        x = askHint(c, x, cy);
        if (st.current == null && shows(FOOT_MOVE)) hintItem(c, x, cy, "A", t(S.HOLD_TO_MOVE));   // the first to go when space runs out
    }

    /** "R  Hold: ask AI" at the end of the footer, when an AI key is set and it fits. */
    private float askHint(Canvas c, float x, float cy) {
        if (!st.askAi) return x;
        if (st.typing || shows(FOOT_R)) x = hintItem(c, x, cy, "R", t(S.R_ASK_AI));
        if (!st.typing && shows(FOOT_L)) x = hintItem(c, x, cy, "L", t(S.L_VOICE_SEARCH));
        return x;
    }

    /** One key and what it does; left out (with all after it) when it would run past the edge, as with large text. */
    private float hintItem(Canvas c, float x, float cy, String key, String label) {
        float u = u(), rad = 17 * u, kw = key.length() > 1 ? 56 * u : rad * 2;
        // light keys on the cross menu's coloured veil; settings pages keep their own light bar
        boolean veil = cross && (st.menu == null || !st.menu.isPage());
        if (x + kw + 10 * u + measure(label, 25 * u) > getWidth() - pad()) return getWidth();
        r2.set(x, cy - rad, x + kw, cy + rad);
        p.setColor(veil ? 0xEEFFFFFF : Palette.key());
        c.drawRoundRect(r2, rad, rad, p);
        text(c, key, r2.centerX(), cy + 7 * u, key.length() > 1 ? 16 * u : 20 * u, veil ? 0xFF2A3340 : Palette.keyText(), true, Paint.Align.CENTER);
        float tx = r2.right + 10 * u;
        text(c, label, tx, cy + 9 * u, 25 * u, veil ? 0xF0FFFFFF : Palette.pillText(), false, Paint.Align.LEFT);
        return tx + measure(label, 25 * u) + 34 * u;
    }

    private float menuRowH() { return 74 * u(); }

    private void menuCard(RectF out) {
        float u = u(), mw = 860 * u;
        int rows = Math.min(MENU_ROWS, st.menu.labels.size());
        // room for the longest explanation of any row, so the card does not jump while the cursor moves
        int lines = 0;
        for (int i = 0; i < st.menu.labels.size(); i++) {
            String h = menuNote(st.menu, i, mw);
            if (h != null) lines = Math.max(lines, wrap(h, mw - 72 * u, 24 * u, 3).size());
        }
        float mh = 110 * u + rows * menuRowH() + 24 * u + (lines == 0 ? 0 : 58 * u + (lines - 1) * 32 * u);
        out.set((getWidth() - mw) / 2, (getHeight() - mh) / 2, (getWidth() + mw) / 2, (getHeight() + mh) / 2);
    }

    private void drawMenu(Canvas c) {
        if (st.menu.isPage()) { drawPage(c); return; }
        float u = u();
        Menu m = st.menu;
        // a menu opened from the settings page stays on top of it
        Menu base = m.parent;
        while (base != null && !base.isPage()) base = base.page != null ? base.page : base.parent;
        if (base != null) {
            st.menu = base;
            drawPage(c);
            st.menu = m;
        }
        p.setColor(0x88000000);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        RectF cardR = new RectF();
        menuCard(cardR);
        card(c, cardR, 28 * u, Palette.card());
        // the title first; the grey note gets what is left of the line (none when the title fills it)
        String title = ellipsize(m.title, cardR.width() - 72 * u, 32 * u);
        text(c, title, cardR.left + 36 * u, cardR.top + 56 * u, 32 * u, Palette.text(), true, Paint.Align.LEFT);
        float room = Math.min(cardR.width() * 0.45f, cardR.width() - 72 * u - measure(title, 32 * u) - 28 * u);
        if (m.subtitle != null && room > 90 * u)
            text(c, ellipsize(m.subtitle, room, 23 * u), cardR.right - 36 * u, cardR.top + 56 * u, 23 * u, Palette.text3(), false, Paint.Align.RIGHT);
        int rows = Math.min(MENU_ROWS, m.labels.size());
        // a list that got shorter (a group folded up) must not keep a scroll position past its end
        m.top = Math.max(0, Math.min(m.top, m.labels.size() - rows));
        for (int k = 0; k < rows; k++) {
            int i = m.top + k;
            float y = cardR.top + 94 * u + k * menuRowH();
            r2.set(cardR.left + 20 * u, y, cardR.right - 20 * u, y + menuRowH() - 8 * u);
            boolean on = i == m.sel;
            if (on) {
                p.setColor(Palette.accent());
                c.drawRoundRect(r2, 16 * u, 16 * u, p);
            }
            int fg = on ? 0xFFFFFFFF : Palette.text();
            float tx = r2.left + 28 * u;
            Integer sw = m.swatches.get(i);
            Bitmap img = m.images.get(i);
            if (sw != null) {
                p.setColor(sw);
                c.drawCircle(tx + 18 * u, r2.centerY(), 18 * u, p);
                // white ring, so the dot stays visible on a highlight of the same colour
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * u);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(tx + 18 * u, r2.centerY(), 18 * u, p);
                p.setStyle(Paint.Style.FILL);
                tx += 52 * u;
            }
            if (img != null) {
                // every picture in the same slot, so the names line up whatever its shape
                float box = menuRowH() - 22 * u, slot = box * 1.5f;
                float fit = Math.min(slot / img.getWidth(), box / img.getHeight()), iw = img.getWidth() * fit, ih = img.getHeight() * fit;
                float ix = tx + (slot - iw) / 2;
                RectF ir = new RectF(ix, r2.centerY() - ih / 2, ix + iw, r2.centerY() + ih / 2);
                src.set(0, 0, img.getWidth(), img.getHeight());
                c.drawBitmap(img, src, ir, p);
                tx += slot + 16 * u;
            }
            text(c, ellipsize(m.labels.get(i), r2.right - tx - 110 * u, 27 * u), tx, r2.centerY() + 10 * u, 27 * u, fg, on, Paint.Align.LEFT);
            if (m.toggles.contains(i)) {
                // a switch, so a row that is off still shows it can be turned on (a bare "✓" leaves an off row blank)
                boolean v = m.marks.get(i);
                float swW = 64 * u, sh = 36 * u, rx = r2.right - 24 * u;
                RectF tr = new RectF(rx - swW, r2.centerY() - sh / 2, rx, r2.centerY() + sh / 2);
                p.setColor(v ? (on ? 0xFFFFFFFF : Palette.accent()) : on ? 0x66FFFFFF : Palette.footerLine());
                c.drawRoundRect(tr, sh / 2, sh / 2, p);
                p.setColor(v ? (on ? Palette.accent() : 0xFFFFFFFF) : 0xFFFFFFFF);
                c.drawCircle(v ? tr.right - sh / 2 : tr.left + sh / 2, tr.centerY(), sh / 2 - 5 * u, p);
            } else if (m.marks.get(i)) text(c, "✓", r2.right - 28 * u, r2.centerY() + 11 * u, 30 * u, on ? 0xFFFFFFFF : Palette.accent(), true, Paint.Align.RIGHT);
        }
        if (m.top > 0) text(c, "▲", cardR.centerX(), cardR.top + 92 * u, 18 * u, 0xFF8090A0, false, Paint.Align.CENTER);
        float listEnd = cardR.top + 94 * u + rows * menuRowH();
        if (m.top + rows < m.labels.size()) text(c, "▼", cardR.centerX(), listEnd + 10 * u, 18 * u, 0xFF8090A0, false, Paint.Align.CENTER);
        String h = menuNote(m, m.sel, cardR.width());
        if (h != null) {
            p.setColor(Palette.text3());
            c.drawRect(cardR.left + 36 * u, listEnd + 18 * u, cardR.right - 36 * u, listEnd + 19.5f * u, p);
            List<String> ls = wrap(h, cardR.width() - 72 * u, 24 * u, 3);
            for (int k = 0; k < ls.size(); k++)
                text(c, ls.get(k), cardR.left + 36 * u, listEnd + 52 * u + k * 32 * u, 24 * u, Palette.text3(), false, Paint.Align.LEFT);
        }
    }

    /**
     * What the bottom of a popup menu says for a row: its explanation, led by the row's full text when the row itself
     * is too long to show whole (a long note such as "First time: in RetroArch's quick menu …" is never cut short).
     */
    private String menuNote(Menu m, int i, float cardW) {
        if (i < 0 || i >= m.labels.size()) return null;
        float u = u();
        String h = m.hints.get(i), label = m.labels.get(i);
        float tx = 20 * u + 28 * u + (m.swatches.get(i) != null ? 52 * u : 0) + (m.images.get(i) != null ? 90 * u : 0);
        boolean cut = measure(label, 27 * u) > cardW - 20 * u - tx - 80 * u;
        if (!cut) return h;
        return h == null ? label : label + "\n" + h;
    }

    /** Text broken into at most maxLines lines of width maxW (between words, or anywhere in Chinese); the last is cut. */
    private List<String> wrap(String s, float maxW, float size, int maxLines) {
        List<String> out = new ArrayList<>();
        tp.setTextSize(size * Palette.textScale);
        tp.setTypeface(Theme.font(false));
        for (String para : s.split("\n")) {
            String rest = para;
            while (!rest.isEmpty()) {
                if (out.size() == maxLines - 1 || tp.measureText(rest) <= maxW) {
                    out.add(out.size() == maxLines - 1 ? ellipsize(rest, maxW, size) : rest);
                    rest = "";
                    break;
                }
                int n = tp.breakText(rest, true, maxW, null);
                // prefer to break after a space or punctuation in the last part of the line
                int cut = n;
                for (int k = n; k > n * 0.6; k--) {
                    char ch = rest.charAt(k - 1);
                    if (ch == ' ' || ch == '，' || ch == '。' || ch == '、' || ch == '；' || ch == ',' || ch == ';' || ch == '：') { cut = k; break; }
                }
                out.add(rest.substring(0, cut).trim());
                rest = rest.substring(cut).trim();
            }
            if (out.size() >= maxLines) break;
        }
        return out;
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, boolean bold, Paint.Align a) {
        if (bare) return;
        tp.setTextSize(size * Palette.textScale);
        tp.setColor(color);
        tp.setTypeface(Theme.font(bold));
        tp.setTextAlign(a);
        c.drawText(s, x, y, tp);
    }

    private float measure(String s, float size) {
        tp.setTextSize(size * Palette.textScale);
        tp.setTypeface(Theme.font(true));
        return tp.measureText(s);
    }

    private String ellipsize(String s, float maxW, float size) {
        tp.setTextSize(size * Palette.textScale);
        tp.setTypeface(Theme.font(true));
        if (tp.measureText(s) <= maxW) return s;
        while (s.length() > 1 && tp.measureText(s + "…") > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    private static int mul(int c, float f) {
        return 0xFF000000 | (int) (((c >> 16) & 255) * f) << 16 | (int) (((c >> 8) & 255) * f) << 8 | (int) ((c & 255) * f);
    }

    private static int lighten(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return 0xFF000000 | (r + (255 - r) / 4) << 16 | (g + (255 - g) / 4) << 8 | (b + (255 - b) / 4);
    }

    // ---- touch ----

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (moving() && touchMoving) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_MOVE: {
                    int i = tileAt(e.getX(), e.getY());
                    if (i >= 0) moveTileTo(i);
                    // near the top or bottom edge the page scrolls along
                    float edge = 60 * u();
                    if (e.getY() < headerH() + edge) { st.scrollTarget = clamp(st.scrollTarget - 12 * u()); invalidate(); }
                    else if (e.getY() > getHeight() - footerH() - edge) { st.scrollTarget = clamp(st.scrollTarget + 12 * u()); invalidate(); }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    touchMoving = false;
                    endMove(true);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    touchMoving = false;
                    endMove(false);
                    return true;
                default:
                    return true;
            }
        }
        boolean used = gd.onTouchEvent(e);
        // a slow swipe let go between two pages settles on the nearer one
        if (e.getActionMasked() == MotionEvent.ACTION_UP && swiping) {
            swiping = false;
            if (cross) crossSnap(st.scroll); else turnTo(Math.round(st.scroll / getWidth()));
        }
        return used || super.onTouchEvent(e);
    }

    private boolean swiping;

    /** Shows a page; the selection moves onto it (same place on the page) so keys go on from there. */
    private void turnTo(int pg) {
        pg = Math.max(0, Math.min(pageCount() - 1, pg));
        st.scrollTarget = pg * (float) getWidth();
        if (pageOf(st.sel) != pg) {
            int k = st.sel % perPage();
            st.sel = Math.max(0, Math.min(gridN() - 1, pg * perPage() + k));
            listener.onCue(Sfx.MOVE);
            fireFocus();
        }
        invalidate();
    }

    private boolean touchMoving;

    /** Index of the tile under a point of the grid, or -1. */
    private int tileAt(float x, float y) {
        if (y < headerH() || y > getHeight() - footerH()) return -1;
        for (int i = 0; i < st.items.size(); i++) {
            tileRect(i, r);
            if (r.contains(x, y)) return i;
        }
        return -1;
    }

    private void longPress(float x, float y) {
        if (st.menu != null || st.lib == null || (st.current != null && !canReorder()) || moving()) return;
        int i = tileAt(x, y);
        if (i < 0) return;
        st.sel = i;
        fireFocus();
        startMove();
        touchMoving = true;
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
    }

    private void tap(float x, float y) {
        if (st.menu != null && st.menu.isPage()) {
            Menu m = st.menu;
            float u = u(), rowH = menuRowH();
            if (y > getHeight() - footerH()) { menuBack(); return; }
            if (x < pageSplit()) {
                int i = (int) ((y - 126 * u) / rowH);
                if (y >= 126 * u && i < m.tabs.size()) { setTab(m, i); m.inRows = false; invalidate(); }
                return;
            }
            RectF a = new RectF();
            pageRowsArea(a);
            Menu t = m.tabs.get(m.tab);
            int k = (int) ((y - a.top) / rowH), i = t.top + k;
            if (y >= a.top && k < pageRows() && i < t.labels.size()) { m.inRows = true; t.sel = i; menuPick(); }
            return;
        }
        if (st.menu != null) {
            RectF cardR = new RectF();
            menuCard(cardR);
            if (!cardR.contains(x, y)) { menuBack(); return; }
            int k = (int) ((y - cardR.top - 94 * u()) / menuRowH());
            int i = st.menu.top + k;
            if (k >= 0 && k < MENU_ROWS && i < st.menu.labels.size()) { st.menu.sel = i; menuPick(); }
            return;
        }
        if (st.lib == null) return;
        if (hitHome.contains(x, y)) { goHome(); return; }
        if (hitL.contains(x, y)) { cycle(-1); return; }
        if (hitR.contains(x, y)) { cycle(1); return; }
        if (hitZoom.contains(x, y)) { zoom(); return; }
        if (hitSort.contains(x, y)) { sort(); return; }
        if (hitSearch.contains(x, y)) { listener.onSearch(); return; }
        if (paged() && hitPrev.contains(x, y)) { turnPage(-1); return; }
        if (paged() && hitNext.contains(x, y)) { turnPage(1); return; }
        if (topDock() && y < headerH()) {
            // the round tool buttons along the top of the channel pages
            for (int i = gridN(); i < st.items.size(); i++) {
                dockRect(i, r);
                r.inset(-10 * u(), -10 * u());
                if (r.contains(x, y)) { if (st.sel == i) activate(); else setSel(i); return; }
            }
            return;
        }
        if (ios() && y > getHeight() - footerH() - dockH() && y < getHeight() - footerH()) {
            for (int i = gridN(); i < st.items.size(); i++) {
                dockRect(i, r);
                r.inset(-12 * u(), -12 * u());
                if (r.contains(x, y)) { if (st.sel == i) activate(); else setSel(i); return; }
            }
            return;
        }
        if (y < headerH() || y > getHeight() - footerH()) return;
        if (cross && st.current != null) {
            if (y < rowY() + 90 * u()) for (int k = 0; k < barHits.size(); k++) {
                if (!barHits.get(k).contains(x, y)) continue;
                Object o = shownBar.get(k);
                if (o == st.current) return;
                listener.onCue(Sfx.OPEN);
                if (o instanceof Library.Platform) open((Library.Platform) o);
                else { goHome(); st.sel = clampSel(st.items.indexOf(o)); jumpTo(); fireFocus(); }
                return;
            }
        }
        for (int i = 0; i < st.items.size(); i++) {
            tileRect(i, r);
            if (r.contains(x, y)) {
                if (i == st.sel) activate(); else setSel(i);
                return;
            }
        }
    }
}
