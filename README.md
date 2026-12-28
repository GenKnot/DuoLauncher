<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png"><img src="docs/logo.png" alt="Duo Launcher" width="520"></picture></p>

# Duo Launcher

<p align="center"><b>English</b> · <a href="README.fr.md">Français</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.ja.md">日本語</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.de.md">Deutsch</a> · <a href="README.it.md">Italiano</a> · <a href="README.pt.md">Português</a> · <a href="README.ru.md">Русский</a></p>

A dual-screen game launcher for the **Retroid Pocket Duo**, **AYN Thor**, **Anbernic RG DS** and other Android handhelds with a second display, in the spirit of the 3DS home menu.
Point it at your ROM folders and it finds the games, sorts them by console, genre and series, shows them on the lower screen with the artwork on the upper one, and starts each game in the emulator you choose.
Cheats are built in as well: when a game has none on the handheld, it downloads them from the big community cheat databases (Sharkive, libretro, CWCheat), lets you tick the ones you want, translates their names into your interface language in one tap, and writes them where the emulator reads them, so they work as soon as the game starts.

**Download:** the latest APK is on the [Releases page](https://github.com/GenKnot/DuoLauncher/releases/latest) (Android 11 or newer). Installing a new version over the old one keeps every setting and your play time.

## Why another launcher?

Duo Launcher started as one player's launcher for one handheld, and it still grows from how that handheld is actually used. It is built on four promises:

1. **It works with the library you already have** – whichever frontend you set it up with, nothing has to be redone. Pegasus and ES-DE are read today; more frontends are on the way.
2. **AI when you want it, the way you want it** – any of several services, your own key, a cost you can see, and every AI feature optional.
3. **The chores are done for you** – cheats, artwork, translations, copying files over, tidying up.
4. **Everything is yours to shape** – a choice for nearly every detail, and anything that shows something can be switched off.

On top of finding your games and starting them, this is what those promises add up to:

- **Cheats, from download to the first frame.** When a game has no cheats on the handheld, it fetches them from the big community databases – Sharkive for 3DS, libretro for NDS and GBA, CWCheat for PSP – lets you tick only the ones you want, translates their names into your language in one tap (and, with an AI key, even with the game's official names for characters and items), and writes them into each emulator's own cheat files: Azahar and Citra, DraStic, PPSSPP and RetroArch. See [Cheats](#cheats).
- **An AI that knows your library.** Hold R and ask what to play next, how to get past a boss, or what a story is about – it answers from the games you actually have. The same AI translates game names and descriptions, files every game under a genre and a series, and draws missing covers, logos and backdrops. It runs on the service *you* choose with your own key, and every request is counted in Settings with an estimated cost. See [Your AI companion](#your-ai-companion) and [AI](#ai).
- **Set up from your phone.** Turn on Wi-Fi transfer and a QR code appears on the upper screen. Scan it, and a page in your phone's language lets you send games, type API keys on a real keyboard, import and export configs, and download backups – no cables, no file manager. See [Handy tools](#handy-tools).
- **Your collection, on show.** Duo Library opens your whole library in a browser on a computer or phone, in three looks – the handheld's own, a dark store, and a museum with a hall for each console, framed covers and plaques – and lets you rename, sort, rate, take notes, swap covers by dragging a picture in, or change a whole batch of games at once. Every edit is saved on the handheld. See [Duo Library](#duo-library-your-games-in-a-browser).
- **Your play, told back to you.** Each month and each year becomes a few good-looking pages: the total against the month before, a calendar of the days you played, your favourite games, consoles and genres, and whether you are an early bird or a night owl – saved as one picture to share if you like. Every game also has its own 30-day history. See [Playing](#playing).
- **One place for everything that needs a look.** The Problem centre gathers files it could not recognise, consoles without an emulator, games without a cover and duplicates, and fixes most of them on the spot. See [Handy tools](#handy-tools).
- **Every frontend's data, used and left alone.** It reads Pegasus and ES-DE metadata and pictures side by side, keeps its own additions in its own `DuoLauncher` folder, and never rewrites another frontend's files, so they can all share one card. See [Where names, pictures and details come from](#where-names-pictures-and-details-come-from).
- **Five interfaces in one launcher.** *Duo Launcher 1* is the colourful folder wall it started with. *Duo Launcher 2* pages through big tiles under a row of round tool buttons, while the upper screen shows the console, your recent games and a few suggestions over slowly flowing waves. *Duo Launcher 3* is frosted glass: a tablet-like home with a dock on the lower screen and widgets on the upper one. *PSP style* puts the consoles in a row with their games hanging below, over a ribbon of light, and lets a game's video fade into that background with its logo beneath. *Handheld home* is plain and white, like a handheld's own home menu: the chosen cover or console alone in the middle of the upper screen, slow S-shaped waves behind it. Switch any time in Settings → Look and sound → Interface style – your folders, games and settings stay as they are. See [Look and feel](#look-and-feel).
- **Yours to shape, down to the details.** Five interface styles, colour themes with their own tint and depth, shareable theme packs (a pixel-art one is built in), light and dark mode, your own picture and colour for any tile, text size, cover margins, rules for tidying names, your own game order, where its data is kept, and Duo Lite for less work on every screen. Your whole setup can be exported as one file and handed to a friend – without your keys or your play history. See [Look and feel](#look-and-feel) and [Themes](#themes).
- **Sorted by series, not just by console.** Ys, Castlevania, Super Robot Wars … every game is grouped with the rest of its series and filed under one of 14 genres, by the built-in game table or by the AI. See [Genres and series](#genres-and-series).

And a few ideas that run through all of it:

- **Two screens are two jobs.** The lower screen is for choosing: big folders, a grid, a list, menus. The upper screen is for looking: the console on its own illustrated backdrop, a game's logo over its cover, a video preview, how long you have played, a note to yourself, or a conversation with the AI. Nothing has to share space with anything else.
- **The gamepad comes first.** Every feature works without touching the screen: a keyboard made for the d-pad, held directions that keep scrolling, L / R that turn pages, hold L to search by voice, hold R to talk to the AI. Touch works too, it just isn't required.

### Alongside other frontends

| | Duo Launcher | Other frontends |
|---|:-:|:-:|
| Cheats downloaded, chosen, translated and set up for each emulator | ✅ | seldom |
| Built-in AI that knows your library | ✅ | seldom |
| Set up from a phone over Wi-Fi, with a QR code | ✅ | seldom |
| Whole library in a browser, in three looks, editable | ✅ | seldom |
| Monthly and yearly play reports, saved as a picture | ✅ | seldom |
| Problem centre | ✅ | seldom |
| Pegasus and ES-DE data read side by side | ✅ | seldom |
| Grouped by series | ✅ | seldom |
| Grouped by genre | ✅ | often |
| Game list and artwork on two screens | ✅ | often |
| Play time and RetroAchievements | ✅ | often |

A rough picture, from what other frontends offered in November 2026. Many of them are excellent at what they focus on; Duo Launcher simply puts its effort into the things above. If something here is out of date, please say so on the [issue tracker](https://github.com/GenKnot/DuoLauncher/issues).

Suggestions and bug reports are welcome on the [issue tracker](https://github.com/GenKnot/DuoLauncher/issues).

## Highlights

- **Cheats, ready to use** – thousands of cheats for 3DS, NDS, PSP, GBA and every RetroArch system, from the handheld itself or, when a game has none, downloaded from the big cheat databases (Sharkive and MegaNTR for 3DS, libretro, SuperFW for GBA, CWCheat for PSP), where you tick only the ones you want. Names are translated into your language in one tap, every cheat can be edited, and they go straight into the emulator's own cheat files, so they work as soon as the game starts.
- **An AI companion** – hold R anywhere and talk: it recommends from your own library, explains how to get past a part of a game, tells you about a story, or just chats. The answers can be read aloud.
- **Duo Library in your browser** – the whole library on a computer or phone in three looks (Duo, store, museum), with names, genres, status, ratings, notes and pictures edited right there and saved on the handheld.
- **Two screens, one launcher** – choose on the lower screen; see logos, cover art, video previews, play time and descriptions on the upper one.
- **Five interface styles** – Duo Launcher 1 (coloured folders), Duo Launcher 2 (big tiles, a console stage on the upper screen, flowing waves), Duo Launcher 3 (frosted glass, a dock and upper-screen widgets), PSP style (consoles in a row, games below) and Handheld home (plain white cards, one cover in the middle, slow S-shaped waves). One setting, and the same library looks completely different.
- **Every emulator in one place** – 3DS, NDS, GBA, GB/GBC, NES, SNES, N64, GameCube, Wii, Mega Drive, PS1, PS2, PSP, PS Vita and Switch, plus more than 30 older consoles and platforms (Master System to Dreamcast, PC Engine, Neo Geo, WonderSwan, Atari, DOS, PICO-8, J2ME, EasyRPG, PS3, Xbox, Xbox 360, Wii U, Symbian, MSX, OpenBOR, PC-98, Amiga, C64, ScummVM …), with arcade split into light-gun, shoot 'em up, Street Fighter, Metal Slug and King of Fighters folders, with the emulator chosen per console or per game. Multi-disc games show as one.
- **Sorted for you** – every game filed under one of 14 genres and under its series (Ys, Castlevania, Super Robot Wars …). The home page shows your library by console, genre or series, and smart folders keep "recently added", "playing", "want to play", "finished" and "top rated" up to date.
- **Not only the Duo** – it also runs on other Android dual-screen handhelds such as the AYN Thor, Anbernic RG DS and RG DDS. The lower screen scales with its width, so a squarer or narrower screen still fits; an upper screen taller than 16:9 (the RG DS's 4:3) shows the artwork and words larger and centred instead of bunched at the top. If the two screens come up the wrong way round, *Swap screens* fixes it, and one-screen games can open on whichever screen you like.
- **Fills in what is missing** – real box art from the libretro thumbnail sets, official English titles, and AI-drawn covers, logos and backdrops in the launcher's own style. One tap fills in everything a single game lacks; every online collection can be switched off, and downloads can go through the jsDelivr mirror where GitHub is slow or blocked.
- **Made for a handheld** – OLED-safe screensaver, Wi-Fi transfer from a browser, save backups, play statistics with monthly and yearly reports, RetroAchievements progress, a storage overview, and a home screen that is up in a second.
- **Yours to change** – five interface styles, colour themes and theme packs, light and dark mode, text size, cover margins, a settings page like a console's, and configs you can export and share. 11 interface languages.

## Screenshots

<p align="center"><img src="docs/screenshots/light-dark.png" alt="Light and dark mode"></p>

### Interface styles

<table>
  <tr>
    <th>Duo Launcher 2</th>
    <th>Duo Launcher 2 in dark mode</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style2.png" alt="Duo Launcher 2"></td>
    <td><img src="docs/screenshots/zh_style2_dark.png" alt="Duo Launcher 2 in dark mode"></td>
  </tr>
  <tr>
    <th>Duo Launcher 2: a game</th>
    <th>Settings → Interface style</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style2_game.png" alt="Duo Launcher 2: a game"></td>
    <td><img src="docs/screenshots/zh_style_settings.png" alt="Settings → Interface style"></td>
  </tr>
  <tr>
    <th>PSP style</th>
    <th>PSP style: a game</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style_psp.png" alt="PSP style"></td>
    <td><img src="docs/screenshots/zh_style_psp_game.png" alt="PSP style: a game"></td>
  </tr>
</table>

### Duo Library

Open it from a computer or phone on the same Wi-Fi. Three looks, the same library: the handheld's own style, a dark store and a museum. See [Duo Library](#duo-library-your-games-in-a-browser).

<table>
  <tr>
    <th>Duo look: the console on its own backdrop</th>
    <th>Store look: dark, big covers, play time on record</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_duo.png" alt="Duo look: the console on its own backdrop"></td>
    <td><img src="docs/screenshots/zh_web_store.png" alt="Store look: dark, big covers, play time on record"></td>
  </tr>
  <tr>
    <th>Museum look: your most played on pedestals</th>
    <th>One hall per console, framed covers and plaques</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_museum.png" alt="Museum look: your most played on pedestals"></td>
    <td><img src="docs/screenshots/zh_web_hall.png" alt="One hall per console, framed covers and plaques"></td>
  </tr>
  <tr>
    <th>Every game: details, edit, swap pictures</th>
    <th>On a phone</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_detail.png" alt="Every game: details, edit, swap pictures"></td>
    <td><img src="docs/screenshots/zh_web_phone.png" alt="On a phone"></td>
  </tr>
</table>

### Monthly and yearly play reports

<table>
  <tr>
    <th>The month at a glance, and your favourite</th>
    <th>Every day of the month</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_report.png" alt="The month at a glance, and your favourite"></td>
    <td><img src="docs/screenshots/zh_report_days.png" alt="Every day of the month"></td>
  </tr>
  <tr>
    <th>Consoles and genres</th>
    <th>How you play: morning or night owl</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_report_consoles.png" alt="Consoles and genres"></td>
    <td><img src="docs/screenshots/zh_report_habits.png" alt="How you play: morning or night owl"></td>
  </tr>
  <tr>
    <th colspan="2">Saved as one picture, ready to share</th>
  </tr>
  <tr>
    <td colspan="2" align="center"><img src="docs/screenshots/zh_report_share.jpg" width="38%" alt="Saved as one picture, ready to share"></td>
  </tr>
</table>

### Cheats, from download to the first frame

<table>
  <tr>
    <th>Choose cheats before importing, names translated</th>
    <th>3DS cheats, translated in one tap</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheat_pick.png" alt="Choosing cheats"></td>
    <td><img src="docs/screenshots/zh_cheats.png" alt="3DS cheats"></td>
  </tr>
  <tr>
    <th>NDS cheats for DraStic, Chinese database</th>
    <th>RetroArch cheats (GBA)</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheats_nds.png" alt="NDS cheats"></td>
    <td><img src="docs/screenshots/zh_cheats_gba.png" alt="GBA cheats"></td>
  </tr>
  <tr>
    <th>Edit, add, download</th>
    <th>Rename or delete a cheat</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheat_menu.png" alt="Cheat menu"></td>
    <td><img src="docs/screenshots/zh_cheat_edit.png" alt="Edit a cheat"></td>
  </tr>
</table>

### Play history, Problem centre, Wi-Fi and your data

<table>
  <tr>
    <th>One game's last 30 days, times played, longest session</th>
    <th>Problem centre: everything that needs a look</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_play_history.png" alt="One game's last 30 days, times played, longest session"></td>
    <td><img src="docs/screenshots/zh_problems.png" alt="Problem centre: everything that needs a look"></td>
  </tr>
  <tr>
    <th>Wi-Fi: scan the code with a phone</th>
    <th>Where launcher data lives, with an automatic copy</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_wifi_qr.png" alt="Wi-Fi: scan the code with a phone"></td>
    <td><img src="docs/screenshots/zh_data_home.png" alt="Where launcher data lives, with an automatic copy"></td>
  </tr>
</table>

### More

<table>
  <tr>
    <th>Settings, 3DS-style</th>
    <th>Settings in dark mode</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_settings.png" alt="Settings, 3DS-style"></td>
    <td><img src="docs/screenshots/en_settings_dark.png" alt="Settings in dark mode"></td>
  </tr>
  <tr>
    <th>AI usage and cost</th>
    <th>Export and import your config</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_ai_usage.png" alt="AI usage and cost"></td>
    <td><img src="docs/screenshots/en_config.png" alt="Export and import your config"></td>
  </tr>
  <tr>
    <th colspan="2">Hand-drawn dark backdrops</th>
  </tr>
  <tr>
    <td colspan="2" align="center"><img src="docs/screenshots/en_dark_home.png" width="50%" alt="Hand-drawn dark backdrops"></td>
  </tr>
  <tr>
    <th>Home by genre, with clay genre icons</th>
    <th>Home by series</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_genres.png" alt="Home by genre, with clay genre icons"></td>
    <td><img src="docs/screenshots/zh_series.png" alt="Home by series"></td>
  </tr>
  <tr>
    <th>Genre and series on the game page</th>
    <th>Note, Ask AI, status, how to play, saves</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_game_series.png" alt="Genre and series on the game page"></td>
    <td><img src="docs/screenshots/zh_game_menu.png" alt="Note, Ask AI, status, how to play, saves"></td>
  </tr>
  <tr>
    <th>Gamepad keyboard; English titles match too</th>
    <th>Ask the AI what to play</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_keyboard.png" alt="Gamepad keyboard; English titles match too"></td>
    <td><img src="docs/screenshots/zh_ai_chat.png" alt="Ask the AI what to play"></td>
  </tr>
  <tr>
    <th>AI tools: series, picks, storage, break reminder</th>
    <th>Storage: size per console, unplayed big games</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_tools_ai.png" alt="AI tools: series, picks, storage, break reminder"></td>
    <td><img src="docs/screenshots/zh_storage.png" alt="Storage: size per console, unplayed big games"></td>
  </tr>
  <tr>
    <th>Game page with video preview</th>
    <th>Logo, cover or video, per game</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_game.png" alt="Game page"></td>
    <td><img src="docs/screenshots/en_menu.png" alt="Game menu"></td>
  </tr>
  <tr>
    <th>List view</th>
    <th>Play statistics</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_list.png" alt="List view"></td>
    <td><img src="docs/screenshots/en_stats.png" alt="Play statistics"></td>
  </tr>
  <tr>
    <th>Colour themes</th>
    <th>Theme colours reach the backdrops</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_themes.png" alt="Theme menu"></td>
    <td><img src="docs/screenshots/en_pink.png" alt="Pink theme"></td>
  </tr>
  <tr>
    <th>Dark mode</th>
    <th>Dark mode</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_d3ds.png" alt="Dark mode, 3DS"></td>
    <td><img src="docs/screenshots/en_dstats.png" alt="Dark mode, statistics"></td>
  </tr>
  <tr>
    <th>Wi-Fi transfer</th>
    <th>Tidy-up tools</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_wifi.png" alt="Wi-Fi transfer"></td>
    <td><img src="docs/screenshots/en_tools.png" alt="Tools"></td>
  </tr>
  <tr>
    <th>GameCube, with Dolphin</th>
    <th>Hold A to move a folder</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_gamecube.png" alt="GameCube"></td>
    <td><img src="docs/screenshots/zh_move.png" alt="Moving a folder"></td>
  </tr>
  <tr>
    <th>Game details: size, discs, screenshots</th>
    <th>Translate every cheat at once</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_details.png" alt="Game details"></td>
    <td><img src="docs/screenshots/zh_tools.png" alt="Tools"></td>
  </tr>
  <tr>
    <th>Screensaver (OLED-safe)</th>
    <th>11 languages</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_saver.png" alt="Screensaver"></td>
    <td><img src="docs/screenshots/en_lang.png" alt="Languages"></td>
  </tr>
</table>

## Getting started

1. **Install the APK** from the [Releases page](https://github.com/GenKnot/DuoLauncher/releases/latest) and open it.
2. **Follow the welcome guide.** On the first start a short guide walks through the setup, one page at a time:
   - **Your earlier settings and records were found** – shown first, and only when the launcher's automatic copy turns up on a storage (after a reinstall, or on a new handheld with the same card). *Bring them back* lets you pick which parts to restore, as in Import a config; *Start fresh* carries on with the guide as usual. See [Settings and sharing](#settings-and-sharing).
   - **Language.**
   - **Permissions**, all on one page: file access (to find your games), usage access (so play time counts only the time a game is really on screen) and the home screen role, marked optional. This page is also under Settings → System → Permissions.
   - **What was found** – how many consoles and games the scan turned up, and where it looked: the `Roms` folder at the top of every storage, plus any folders you added. If the scan is still running, the page says so and fills in when it is done. A door leads to the [Problem centre](#handy-tools) for anything it could not place.
   - **AI (optional)** – what the AI features do, and that you pay the service you choose for what you use. Then *Type the keys on a phone (Wi-Fi)*, *Set up on the handheld*, or *Later*.
   - **The buttons** – what each one does, on one page.

   Every page has *Skip the guide*, and B goes back a page. Settings → System → Show the welcome guide again runs it once more.
   *Why:* the first few minutes decide whether the launcher makes sense, and a new player should not have to read this page to get there. Seeing the number of games found right away also answers the first question everyone has ("did it find my games?"). Someone who already knows what they are doing can skip it from any page.
3. **Let it find your games.** Any `Roms` folder on internal storage or an SD card is picked up by itself. Other folders can be added under Settings → Home and library → Game folders. Consoles are recognised from folder names (`gba`, `Nintendo DS`, `psx` …) and file extensions.
4. **Choose emulators** where you want something other than the default: press Y on a console folder for the whole console, or on a game for that game only. Only emulators that are installed are offered.
5. **Optional: add an AI key** under Settings → AI and voice → AI services and keys – on the handheld, or more comfortably from a computer or phone over Wi-Fi (Settings → Saves, transfer, sharing → Wi-Fi transfer, or *Enter on a computer or phone* in the same menu). Everything except the AI features works without one.
6. **Optional: make it your home screen** (Settings → System → Set as home screen) so it starts when the handheld does. The Android home tile always leads back to the system home screen.

## The basics

**The home page** (lower screen) holds your console folders and a few built-in tiles: Continue (jump straight back into the last game), Recently played, Favorites, New folder, Search, Play statistics, Storage, What to play?, Settings and Android home. SELECT switches the home page between consoles, genres and series.

**A folder** shows its games as a grid of covers. X makes the covers smaller, and once more turns the grid into a list with names, play time and when you last played. SELECT sorts (default order, name, recently played, most played) and can show only Simplified Chinese, Traditional Chinese or English releases. L2 / R2 jump to the previous or next first letter – Chinese titles count by their pinyin initial. Settings → Look and sound → Game grid sets how many games sit in a row (1 to 12, or the list), how many rows fill the screen (automatic, or 3 to 7) and whether each game's name is shown under its picture, in every style; the size X picks is kept as well, and from a size X does not step through, X carries on from the nearest one. *Home tiles per row* does the same for the home page: *Auto* keeps the style's own layout, and fewer tiles a row make them bigger. *Why:* some players want big covers, others as many games as fit on one screen, and the Duo Launcher 1 style had no names under its covers. Players with weaker eyes asked for bigger home tiles.

**The upper screen** follows whatever is selected: a console on its backdrop with its game count and emulator; a game's logo over its blurred cover art with its console, genre · series, emulator, play time and a short description, a video preview after a moment, or the picture of where you left off. Y → Game info → *Description* shows the whole description on the upper screen; up/down or the stick scrolls it.

**Y** is the menu for whatever is selected. On a game it is short, with the rarer things one door further in: emulator, favorite, add to / remove from a folder, Cheats ›, AI help › (ask AI, how to play), Game info › (details, genre, status and rating, play history, note, what the upper screen shows, AI pictures for this game) and More › (saves, mark as seen, hide, delete the game file). On a console folder: default emulator, rename, Merge folders ›, mark all as seen, hide. On a built-in tile: name, colour, icon and backdrop. The selected row explains itself in one line at the bottom of the menu.

*Why:* a menu with fifteen rows is hard to read on a handheld. Doors keep the everyday rows in front, and the one-line hint means nobody has to guess what a row does before pressing it.

**Delete the game file** (Y → More) asks first, showing the size and that saves are kept, and the cursor starts on Cancel, so pressing A twice too quickly deletes nothing. A multi-disc game loses all its files at once, and a game deleted from a Problem centre list (Duplicate games, say) drops off that list straight away.

*Why:* duplicates and games you are done with can be cleared away without a computer.

**One-time tips.** The first time a feature is within reach, one line appears just above the button legend on the lower screen. It shows once, and fades after about nine seconds or when you press a key (not in its first two seconds or so, so it is not gone before you can read it; the key still does its job). For now there are four:

- on the home page: hold A to pick up a tile and move it, Y for that tile's options;
- back on the home page after leaving a folder: SELECT shows the home page by console, by genre or by series;
- on a game in a console folder, in the default order: hold A to move the game where you want it, Y for emulator, cheats, saves and more;
- in the Not recognised folder: press A on a file to say which console it is for.

Settings → System → Tips for new features turns them off, and Show all tips again brings back the ones you have already seen.
*Why:* hold A to move, or SELECT on the home page, are easy to miss and hard to guess. A line at the moment you can use it is easier to remember than a manual, and once is enough: a tip that keeps coming back turns into noise.

**What's new, once.** The first time you open a new version, the launcher asks whether you want a quick look at what's new; the list has one line per change, and the line under it says where to find the one you are on. *Skip* or B closes it, and it does not ask again for that version. Settings → System → *What's new after updates* turns the question off, and *What's new* in the same place opens the list again at any time.

### Controls

| Button | Action |
|---|---|
| D-pad / left stick | Move; hold to keep moving |
| Left / right, L / R in a list or menu | A page at a time |
| A | Open / play; hold A on a home folder, or on a game inside a console folder, to pick it up and move it; while moving, X picks up more tiles to move together |
| B | Back |
| L / R | On the home page: a page at a time (in the PSP style: the next console). Inside a console: previous / next console (in Settings: category); in a game list they can turn pages instead (Settings → Playing → Buttons → L/R in a game list → Turn a page), and L2 / R2 then change console |
| Hold L | Search by voice |
| Hold R | Talk to the AI (letting go never switches console) |
| L2 / R2 | On the home page: the first / last tile. In a game list: previous / next first letter |
| X | Cover size, then list view |
| Y | Menu for the selected game, folder or tile |
| START | Settings (from anywhere on the home page, even with the Settings tile hidden); in a game list it starts the game, opens its menu or opens Settings, as chosen in Settings → Playing → Buttons; in a menu, the same as A |
| SELECT | On the home page: consoles / genres / series; in a folder: sort and language filter |
| R3 | Search |
| In the search keyboard | A types, B deletes, X space, Y system keyboard, SELECT clears, START or R3 done, hold L to speak |
| In the AI chat | Hold R to speak, Y to type, X for a new conversation, SELECT for the history, L2 / R2 to scroll back, B to close; the d-pad and A pick from the games below |

Everything also works by touch: tap to select, tap again to open, flick to scroll, and tap the pills along the top instead of L, R, X, SELECT or Search. A/B and X/Y can be swapped for Nintendo- or Xbox-style confirm buttons (Settings → Playing → Buttons).

## Your library

- **Finds your games by itself.** Internal storage and SD cards are searched for `Roms` folders; more can be added under Settings → Home and library → Game folders. The last scan is cached, so the home screen is up in a second and the next scan runs quietly in the background. The very first scan, or the one after a config import, has nothing cached to show, so the loading screen says which folder is being read and how many games have been found – a big card on a slower handheld never looks stuck.
- **Consoles** – 3DS, NDS, GBA (and GBA rumble and hack folders), GBC, GB, NES, SNES, N64, GameCube, Wii, Mega Drive, PlayStation 1/2/3, PSP, PS Vita and Switch, with artwork for PS4, PS5, Xbox 360 and Xbox Series too. Every other console of the Pegasus G pack is recognised as well: Virtual Boy, Master System, Game Gear, 32X, Mega-CD, Saturn, Dreamcast, NAOMI, PC Engine and its CD, PC-FX, Neo Geo CD, Neo Geo Pocket Color, WonderSwan and WonderSwan Color, Pokémon Mini, Atari Lynx, Atari 2600, Game & Watch, 3DO, DOS and arcade.
- **Multi-disc games as one.** `Disc A/B`, `Disc 1/2`, `CD1/CD2`, `(Disc 2 of 3)` in one folder, or a Pegasus `files:` list, become a single entry. RetroArch and DuckStation get an `.m3u` playlist of the discs so you can change discs in-game.
- **Android games and apps** – installed games get their own folder automatically; any other apps (video, browser …) can be added to an Apps folder. Many games, Chinese releases especially, never say they are games and used to land among the apps. *Spot Android games automatically* (Settings → Home and library, on by default) recognises them by their game engine (Unity, Unreal, Cocos, Godot, SDL and others) or their studio and puts them in Android games. When it gets one wrong, Y → *Move to Apps* or *Move to Android games* puts it right, and that choice is kept. Emulators and other frontends (Pegasus G, ES-DE, Daijishou …) stay out of both folders by themselves, since their games are already here – but Settings → Home and library → Choose apps to show lists them too, for anyone who still wants to open one from the launcher.
- **Shortcuts** – games without a file of their own (Steam and Windows games in Winlator, PC games streamed with DroidDeck or Moonlight, a web page) can be added as shortcuts, and they gather in a Shortcuts folder. The *New* tile (*New shortcut*), the *Add shortcut* tile inside the folder, or Settings → Home and library → *Add a shortcut from an app* list the apps that can make one. With Duo Launcher as the default home screen, *Add to home screen* inside those apps lands here too. Y → *Remove this shortcut* takes one away. *Why:* these games used to start only from inside their own app; now they sit with everything else.
- **Games on the home page** – Y → *Put on the home page* adds a tile for one game to the home page, next to the consoles, that starts it straight away (in the by-console view). Hold A to move it; the game stays in its console as well.
- **Works with what you already have.** It reads Pegasus `metadata.pegasus.txt`, ES-DE / EmulationStation `gamelist.xml` and `downloaded_media`, RetroArch thumbnails, and `media/`, `covers/` and `images/` folders next to the games. Nothing of theirs is changed; the launcher's own additions go into its own `DuoLauncher` folder (see [Your own game info](#your-own-game-info)).
- **Notices new games.** Copy games to the card and the next scan finds them; they carry a NEW badge for a week (until played) and are offered for sorting into genres and series. The question can be turned off. Y → Mark as seen takes the badge off one game; Mark all as seen (Y on a console or folder, or Settings → Home and library) clears many at once, and the NEW badges switch there turns them off entirely.
- **Merge folders.** Two folders of the same console from different places (two PS1 folders, say) can be shown as one: Y → Merge folders on a console. Each game keeps its own emulator, folders with the same name merge by themselves, and "Split off" undoes it.
- **Your own folders.** The New folder tile makes a folder with its own name, colour, icon and backdrop. Add any game or app to it with Y, and take it out again with Y → Remove from this folder.
- **Smart folders** fill themselves: recently added (the last 30 days), not played yet, most played, playing, want to play, finished and top rated. Y on one shows its rule.
- **Continue and favorites.** The first home tile jumps straight back into the last game. Star games with Y to collect them in a Favorites folder.
- **Hide what you don't play** – a console folder, or a single game or app (Y → Hide); bring them back under Settings → Home and library.
- **Tidy up game names.** Names taken straight from ROM files often read like `0153 - Legend of Zelda, The - The Minish Cap (USA) [!]`. Settings → Home and library → Tidy up game names has six switches, all off to begin with: drop region and language tags, drop version and dump tags, drop leading numbers, turn underscores and dots into spaces, move a trailing ", The" to the front, and drop everything in brackets. Next to each switch is an example from your own library showing the name before and after, and See every change lists every game that would be renamed. *Why:* only the name on screen changes. The files on the card stay exactly as they are, so emulators, saves and other frontends are not affected. Titles from Pegasus, ES-DE or your own edits are left alone, because someone already chose them. Tags that tell games apart, such as `(Beta)` or `(Hack)`, are kept unless you turn on the brackets switch.
- **Chinese file names, recognised.** Many packs name their ROMs in Chinese (`逆转裁判2.gba`), which no cover database understands. The launcher looks such names up in [rom-name-cn](https://github.com/yingw/rom-name-cn), a list of about 32,000 Chinese game names kept by Yin Guo Wei, finds the English title the game was released under and fills it in as its original name; box art is then found online without asking the AI. With the interface in Simplified Chinese, arcade games show their Chinese names too (`kof98` → 拳皇98). Only empty English titles and names still equal to the file name are filled; switch it off under Settings → Home and library → Tidy up game names → Chinese game name list. Why: about a third of the Chinese file names in a typical pack are found this way, offline and in an instant.
- **Put games in your own order.** Inside a console folder, hold A on a game (or long-press it) to pick it up, move it with the d-pad, and let go to drop it. The order is kept for that console, survives rescans and is part of a full backup. Games added later keep their usual place. Y on the console → Back to the original game order undoes it. Moving only works in the normal sort with no language filter, since in a sort by name or play time your order would mean nothing. *Why:* the games you play right now, or a series in release order, belong together at the top, and no automatic sort can know that.
- **Your catalogue.** After every scan the whole library is written to `DuoLauncher/catalog.tsv` (console, file, title, English title, genre, series, play time, status, rating) – for spreadsheets, other tools, or the AI.

### Genres and series

Browsing two thousand games by console alone gets tiring, so every game also gets one of 14 genres (role-playing, action, adventure, platformer, tactics, strategy, shooter, puzzle, racing, sports, fighting, simulation, party and music, other) and its series.

- **Built-in knowledge first.** A table inside the launcher (`assets/gamedb.tsv`, 3,860 file names covering every game in the Pegasus G pack lists for these consoles, with both the `.iso` and `.cso` names where a pack has both) already knows the genre, series and official English title of common ROM sets by console and file name. Games it knows need no AI and no internet at all.
- **AI for the rest.** Settings → AI and voice → Let AI tidy the library → AI: sort into genres / AI: find game series files the remaining games, and the results are kept in `DuoLauncher/<console>/genres.txt` and `series.txt` on the card, so it is done once and survives reinstalls. Genres already written by Pegasus or ES-DE ("Action RPG", "角色扮演" …) are mapped onto the 14 genres.
- **By hand** – Y → Genre on any game.
- **On screen.** The upper screen shows a game's genre · series, and SELECT on the home page turns the folders into genres or series. Series names follow the interface language.

### Search

R3, the Search tile, or the search button opens a keyboard on the upper screen that is made for the d-pad, with your recent searches and a row of genre chips above it; results fill the lower screen as you type. Chinese titles match their pinyin, its initials and the start of each syllable (`kdyg`, `mlao` → 马里奥), and every game also matches its official English title, so `zelda` finds 塞尔达传说. Opened from inside a console it searches only that console, with an "All platforms" button to widen it. Hold L to say a name instead of typing it.

### Pictures that fill themselves in

- **Real box art** – Settings → Tidy up → Fetch missing covers (also in the Problem centre, under Games without covers) downloads covers from the libretro thumbnail sets. NDS and GBA games are matched by the game code inside the ROM (zipped ROMs too, with title screens), so translated and renamed files still find their pictures; PlayStation 1/2, PSP, N64, GameCube, Wii, 3DS, GB/GBC, NES, SNES and Mega Drive games are matched by their English title. A game counts as missing a cover only when it has no box art – a logo or backdrop alone doesn't count – so the Problem centre, Fetch missing covers and the AI pictures menu all give the same number.
- **Icons straight from the ROMs** – NDS banner icons and 3DS SMDH icons; installed 3DS titles show their name in the interface language. Settings → Look and sound → NDS / 3DS tiles chooses what those tiles show: the icon inside the game (the default) or the box art, for collections that came with covers.
- **Covers that look alike** – covers fill their tiles, or all sit with the same small, medium or large margin (Settings → Look and sound → Cover margin); white frames baked into cover pictures are trimmed. Settings → Look and sound → Cover fit decides what happens to a cover that is not square. Auto, the default, stretches covers that are nearly square, such as NDS and 3DS boxes, so the console strip along their edge stays whole, and crops the rest; Crop edges, Stretch and Whole cover (the full cover over a blurred copy of itself) use one rule for everything.
- **AI pictures** – with an image key, AI draws a cover, a backdrop and a title logo. For one game: Y → Game info → AI pictures for this game, which says whether the game already has each; a new picture replaces the current one, and the title logo needs the English title (AI: game names and descriptions finds it). For many games: Settings → AI and voice → Let AI tidy the library → AI: draw missing game pictures, which says how many games lack each kind; its console list starts with All platforms, and two consoles with the same name show their folder name (a GBA hack folder, say). See [AI](#ai).
- **Fill in everything missing** (Y → AI help → Fill in everything missing) – a checklist for one game: name and description, cover, backdrop and logo, each marked as there or missing. Start fills the gaps one after another and says on each row how it went. The cover is looked for online first and drawn with AI only when none is found; nothing the game already has is touched. Without an AI key only the online cover is tried, and the list says which key the rest would need.
  *Why:* one game with a gap used to mean three menus. Now it is one row, and it only spends AI money on what the internet cannot provide.
- **Fetching covers, step by step** – Fetch missing covers shows which console it is on, how many games it has checked and how many covers it found, and can be stopped. At the end, *Cover results* lists what was found, what is not online and what failed. Games it could not match because their English title is unknown get one more row: find their English names with AI, then try again.
- **Online art and cheat sources** (Settings → Home and library → Online art and cheat sources) – every collection the launcher downloads from has its own switch: box art, title screens (used as backgrounds) and game logos; cheats already on the handheld, the libretro database, Sharkive and MegaNTR for 3DS, SuperFW for GBA and CWCheat Database Plus for PSP. *Download route* chooses how files are fetched: *Automatic* (GitHub first, the jsDelivr mirror when GitHub does not answer), *GitHub only*, or *jsDelivr mirror only* (for when GitHub will not open; its files may lag up to half a day).
  *Why:* in some places GitHub is slow or blocked, and the mirror gets the same files through. And which sources are used is your call, not ours.

## Playing

- **Emulator per game or per console** (Y). Only installed emulators are offered:

  | Console | Emulators (the first is the default) |
  |---|---|
  | 3DS | AzaharPlus, Azahar, Citra MMJ, Citra MMJ (performance mode) |
  | NDS | DraStic, DraStic (plain path), SeedlessDS, WatermelonDS, melonDS, RetroArch · melonDS DS |
  | GB / GBC | RetroArch · Gambatte, mGBA |
  | GBA | RetroArch · mGBA, gpSP, gpSP Rumble |
  | NES | RetroArch · FCEUmm, Mesen |
  | SNES | RetroArch · Snes9x |
  | Mega Drive | RetroArch · Genesis Plus GX, PicoDrive |
  | N64 | RetroArch · Mupen64Plus-Next, Mupen64Plus FZ |
  | GameCube / Wii | Dolphin MMJR, Dolphin |
  | PS1 | RetroArch · PCSX ReARMed, SwanStation, DuckStation |
  | PS2 | ARMSX2, AetherSX2 |
  | PSP | PPSSPP, RetroArch · PPSSPP |
  | PS Vita | Vita3K (by title ID, e.g. a file named `PCSE00000.psvita` or a name containing it) |
  | Switch | Eden, Peanuts Native |
  | Virtual Boy | RetroArch · Beetle VB |
  | Master System / Game Gear | RetroArch · Genesis Plus GX, PicoDrive |
  | 32X | RetroArch · PicoDrive |
  | Mega-CD | RetroArch · Genesis Plus GX, PicoDrive |
  | Saturn | RetroArch · Yaba Sanshiro, Yabause, Yaba Sanshiro 2 (Pro) |
  | Dreamcast / NAOMI | RetroArch · Flycast |
  | PC Engine / PC Engine CD | RetroArch · Beetle PCE Fast, Beetle PCE |
  | PC-FX | RetroArch · Beetle PC-FX |
  | Neo Geo CD | RetroArch · NeoCD |
  | Neo Geo Pocket Color | RetroArch · Beetle NeoPop, RACE |
  | WonderSwan / Color | RetroArch · Beetle Cygne |
  | Pokémon Mini | RetroArch · PokeMini |
  | Atari Lynx | RetroArch · Handy, Beetle Lynx |
  | Atari 2600 | RetroArch · Stella |
  | Game & Watch | RetroArch · Game & Watch |
  | 3DO | RetroArch · Opera |
  | DOS | RetroArch · DOSBox Pure |
  | Arcade | RetroArch · FinalBurn Neo, MAME 2003-Plus |
  | CPS1 / CPS2 | RetroArch · FinalBurn Neo, MAME 2003-Plus |
  | CPS3 | RetroArch · FinalBurn Neo |
  | Model 2 | RetroArch · MAME |
  | Atari 5200 | RetroArch · a5200, Atari800 |
  | Atari 7800 | RetroArch · ProSystem |
  | PICO-8 | RetroArch · FAKE-08, Retro8 |
  | J2ME | RetroArch · FreeJ2ME |
  | EasyRPG | RetroArch · EasyRPG |
  | MSX | MSX.emu, RetroArch · blueMSX, fMSX |
  | PC-98 | RetroArch · Neko Project II Kai, Neko Project II |
  | Sharp X68000 | RetroArch · PX68k |
  | Amiga | RetroArch · PUAE, PUAE 2021 |
  | Commodore 64 | RetroArch · VICE x64, VICE x64sc, C64.emu |
  | ZX Spectrum | RetroArch · Fuse |
  | ScummVM | RetroArch · ScummVM |
  | Neo Geo AES | RetroArch · FinalBurn Neo, Geolith, NEO.emu |
  | ColecoVision | RetroArch · Gearcoleco, blueMSX |
  | Intellivision | RetroArch · FreeIntv |
  | Atari Jaguar | RetroArch · Virtual Jaguar |
  | Sega SG-1000 | RetroArch · Gearsystem, Genesis Plus GX, blueMSX |

  A Pegasus `metadata.pegasus.txt` usually brings its own launch line for each console; that is used first, and the cores above are offered next to it. *RetroArch: other core…* in the same menu plays with any RetroArch core: it lists every core that runs the console, or takes a core's name typed in. Download the core in RetroArch first (Main Menu › Load Core › Download a Core).

  SeedlessDS, WatermelonDS and the standalone melonDS are handed the game directly. They only open games inside a folder added to their own library, so add your NDS folder there once; otherwise they show a message instead of the game.

  Many standalone emulators are known as well and appear in the same menu once installed: aPS3e for PS3, aX360e and XenDroid for Xbox 360, X1 BOX and hakuX for the original Xbox, Cemu for Wii U, EKA2L1 for Symbian, J2ME Loader for J2ME, MAME4droid for arcade, CPS and Model 2/3, Ruffle for Flash, OpenBOR, NetherSX2 and Play! for PS2, ePSXe and FPse for PS1, My Boy!, Pizza Boy, Linkboy and SkyEmu for the Game Boy family, NooDS and melonDS Nightly for NDS, and others. How each one is started comes from ES-DE's list of Android emulators. *Why:* most players already have an emulator they like, and using it should not take "Another app…" and a guess at how it wants to be started.

- **Forks and renamed builds are recognised** – a fork such as Azahar RF, or a translated or modded DraStic, has a different package name, but it keeps the original's screen that starts a game. The launcher spots that, lists it in the emulator menu ("Azahar RF · build of Azahar") and starts it the same way. When a game's emulator is missing but a fork of it is installed, the fork opens the game instead of an "install it" message. This works for Azahar, Citra MMJ, DraStic, Dolphin, Eden / yuzu, PPSSPP, DuckStation and RetroArch builds.
- **Anything else: "Another app…"** – the last row of the emulator menu lists every app on the handheld; pick one, then how to start it: like Azahar, DraStic, Dolphin, PPSSPP and the others, or the general "hand it the game file". Your own builds, and platforms without a default emulator, are set up this way. Why: new forks keep appearing, and the launcher cannot ship an update for each one, so the choice is yours.

- **Citra MMJ (performance mode)** – the same Citra MMJ build repackaged under the AnTuTu benchmark's package name, which many Android systems run at full clocks. It is offered only when that package really is Citra.
- **Play time and statistics** – how long and when you last played each game, Switch-style; with usage access granted it counts only the time the game was really on screen. The Play statistics tile shows the total, this week day by day, time per console and the most played games. For one game, Y → Game info → Play history shows its last 30 days day by day, how often you played it, your longest session and when you last played, and can clear that game's record (Cancel comes first). The statistics page, a game's play history and the reports take the look of your home style – the glass of Duo Launcher 3, the handheld style, the PSP style; the picture you save keeps its plain paper look.
- **Monthly and yearly play reports** – A on the Play statistics tile opens this month, last month, this year and every earlier month or year you played in. Each report is five pages on the upper screen, turned by moving the cursor: the total with the change against the month or year before and your favourite game; a calendar (or the twelve months) with your biggest day; your five most played games; consoles as a ring and genres as bars; and how you play – morning, afternoon, evening or late night, your longest session and the games you tried for the first time. *Save as a picture* puts all pages in one image in Pictures/DuoLauncher, ready to share. At the start of each month the launcher says once that last month's report is ready. Settings → Playing → Play reports switches the monthly and yearly reports and that reminder on or off; with both reports off, the tile goes straight to the list of played games. *Why:* the play time is already counted, so it may as well tell a story you can look back on – and only when you want it.
- **Where you left off** – a played game's newest screenshot or save-state picture becomes its upper-screen background.
- **Status, rating and notes** – mark a game as playing, want to play, finished or dropped and give it one to five stars (Y → Status); write or say a line about where you are and what to do next (Y → Note). All of it shows on the upper screen next time you pick the game up.
- **Game details** (Y → Details) – file, size, discs, folder, emulator, play time, the official English title, and the game's screenshots on the upper screen.
- **Video previews and sounds** – a game's video snap starts on the upper screen after a moment (or choose logo or cover per game: Y → Top screen). Soft interface sounds and each 3DS game's own banner tune can be switched off. Previews play at the clip's own volume, as in ES-DE; Settings → Look and sound → Video preview volume turns them down to Low (the level used before 1.7.2) or Off.
- **Out of the way while you play.** Once a game starts, the lower screen is handed to the emulator and video, music and banner tunes stop. The launcher also lets go of the pictures it holds in memory (measured: about 167 MB down to 109 MB), holds back a card scan that is under way until you return so it does not compete with the emulator for the card, and stops the upper screen's clock refresh and motion. Back in the launcher, the covers are on screen again within a second.
  *Why:* the emulator gets the memory and the card to itself.
- **Which screen a game opens on** – a game that uses one screen (GBA, PSP, PS1, Switch …) can open on the upper or the lower screen. Settings → Look and sound → One-screen games open on sets it for every console; Y → Game opens on sets it for one console or one game, and that choice wins. Android games and apps can be set the same way, one app at a time or for the whole Android games or Apps folder. While the game runs on the other screen, the launcher's screen shows a short note and then goes black, goes black at once, or stays in use (Settings → Look and sound → Other screen during a one-screen game). When it stays in use, the gamepad goes to whichever screen you touched last: tap the launcher's screen to use it, and tap the game's screen to get back to playing – the launcher says so the first few times. When the game closes, the launcher comes back on that screen by itself.
  *Why:* the upper screen is bigger, the lower one is the one you can touch, and which suits a game depends on the game. And a game opened on the second screen used to leave Android's own second home behind when it closed. The gamepad hint is there because players thought the launcher had frozen.
  A fourth choice for the other screen is the **game companion**: how the game is played, guides on the web, and an AI you can ask by typing or speaking, dimming by itself after a while so an OLED screen is not marked. When Duo Launcher is the default home and a one-screen game is started at boot, the lower screen shows a page of the launcher instead of Android's second home.
  The companion and *Keep using it* also work the other way round: when a game opens on the launcher's own screen, the companion (or the launcher itself) moves to the other screen for as long as the game runs. The companion takes the launcher's colours, light or dark, and its buttons are big enough to hit without aiming; *Screen off* turns it black at once, and a tap brings it back. *Why:* before, the free screen only had this page when the game went to the other screen, and a black or dark-blue page looked out of place next to a light launcher.
- **Console borders** (Settings → Playing → Console borders) – on a wide screen, a RetroArch game leaves bars at either side. The launcher can fill them with a console shell drawn for it, without text or logos. The game always keeps its full height: where a shell would make it smaller, the sides take the game's own colours instead (*Ambient light*), and you can choose ambient light everywhere. *Burn-in protection* (on by default) slowly turns the whole shell through every colour, brighter and dimmer, and drifts it a little, so no part of the screen stays lit the same way. *Why:* black bars waste half a wide screen, but a border that shrinks the game is a bad trade, and a fixed picture would mark an OLED screen over long sessions.
- **Guides on the web** (Y → AI help → Guides on the web) – searches for a guide to the game on YouTube, Google or GameFAQs (Bilibili, Baidu or Google when the interface is in Chinese) and opens it in the browser.
- **When a game does not start** – a missing file, an emulator that is not installed, one that cannot open that kind of file, or a game that closes at once each get a message saying what to do. The [Problem centre](#handy-tools) lists consoles whose emulator is not installed before you run into it.
- **If the launcher itself closes** – the next start says so. When it happened soon after starting, or right after the home style was changed, the style goes back to Duo Launcher 1, so a style that misbehaves on one handheld never locks you out. A short report (handheld, Android version, what went wrong) is saved as `crash-….txt` in `DuoLauncher/exports` and offered on the Wi-Fi transfer page for download. Settings → System → Crash reports lists them to read on the upper screen and clears them.
  *Why:* a launcher that closes at every start leaves nothing to tap but reinstalling, and without a computer there was no way to see why. Now the report can simply be sent along.
- **Break reminder** (Settings → Playing) – after one, two or three hours in a game, the launcher suggests a break when you come back.
- **RetroAchievements** – with your user name and Web API key, recently played games with their achievement progress, and a 🏆 tag on games that have achievements.

## Your AI companion

All of this is optional and uses the AI service you choose with your own key (see [AI](#ai)).

- **Talk to it anywhere.** Hold R on the home page, in a folder or in the search keyboard and speak – or press Y to type. The conversation fills the upper screen; the games it recommends or finds fill the lower one, ready to start with A. Ask what to play ("a relaxed RPG, not too long"), narrow it down ("something with more action"), ask how to get past the part of the game you have selected, about a story or a character, or just chat. It remembers the conversation for half an hour.
  *Why:* the lower screen is where games are chosen, so the AI's picks land there; the upper screen is free for reading. And on a handheld, holding a shoulder button and talking is quicker than any menu.
- **New conversation, saved history.** X in the chat starts a new conversation; SELECT lists the earlier ones, newest first, to open again, delete one by one or clear all (also Settings → AI and voice → AI chat history). While the chat is open, video previews, 3DS banner tunes and click sounds stay quiet, and spoken answers play at media volume.
  *Why:* a new question should not drag the old topic along, an answer worth keeping should not vanish with a restart, and a spoken reply is no use when a game trailer plays over it. The history is left out of *Share with others*, goes into the automatic copy in `DuoLauncher/profile/` so a reinstall does not lose it, and the Save AI chats switch inside AI chat history turns it off.
- **Answers read aloud** – Settings → AI and voice → AI services and keys → AI voice replies: Soniox (its own key) or OpenAI (the image key), with a choice of voice and pace and a test button. Off unless you turn it on.
- **What to play today** – Y on the What to play? tile has the AI pick six games from your library to match your taste, with a reason for each. A plain press of the tile picks one at random, favouring games you have never played.
- **Ask about a game** (Y → Ask AI) – a question about the selected game, typed or spoken, answered on the upper screen.
- **How to play** (Y → How to play) – the controls (including the swapped confirm / cancel buttons of Japanese releases) and the basics a newcomer needs, written once per game and kept.
- **No key yet?** Holding R explains how to add one – on the handheld, or from a computer over Wi-Fi.

## Cheats

Y → Cheats on a game lists its cheats; A switches one on or off.

| | 3DS (Azahar, Citra) | NDS (DraStic) | PSP (PPSSPP) | RetroArch (GBA, GB, GBC, NES, SNES, N64, MD, PS1, …) |
|---|---|---|---|---|
| Where they live | `azahar/cheats/` and `citra-emu/cheats/`, `<title ID>.txt` – written for both, so switching emulators keeps them | the whole list in `DuoLauncher/cheats/NDS/`; the ones switched on go to DraStic's own custom cheats (`DraStic/cheats/<game file name>.cht`), which work for translated ROMs too | `PSP/Cheats/<game ID>.ini`, PPSSPP's own cheat files; the game ID is read from the ISO, CSO or EBOOT.PBP | `RetroArch/cheats/<core>/<game file name>.cht`, loaded by RetroArch when the game starts |
| Already on the device | – | DraStic's `usrcheat.dat` (Chinese on Retroid handhelds), matched by the game code only, so patched and translated ROMs find their cheats even where DraStic itself shows none | PPSSPP's `cheat.db`, and on Retroid handhelds Chinese cheat files for about 4,300 games | Retroid ships Chinese cheats for hundreds of games (`000 中文金手指` and the core folders); a game without its own file gets a copy, matched by name |
| Download | [Sharkive](https://github.com/FlagBrew/Sharkive), about 650 games, by title ID read from the ROM, plus MegaNTR, a 3DS collection that is still updated and adds what Sharkive lacks | [libretro-database](https://github.com/libretro/libretro-database), about 4,200 games, by the game code in the ROM header | [CWCheat-Database-Plus+](https://github.com/Saramagrean/CWCheat-Database-Plus-), about 4,300 games, by game ID | [libretro-database](https://github.com/libretro/libretro-database) for GBA, by the game code in the ROM header, plus SuperFW: tidied codes for about 130 well-known GBA games, matched by the game code whatever the file is called |

- **Choose before importing** – a download first lists what it found, already translated, with Select all / Select none; only the ticked ones are added. When several collections have cheats for the game, the list is grouped by collection (A opens or closes one), and a cheat found in two of them is added once. *Let the AI pick the usual ones* ticks the cheats most players want (money, health, items) for you, and *Translate names* can be switched off to keep the original names. *Why:* a database can hold dozens of codes per game, and most players want three of them.
- **When nothing is found** – the message says whether the online database simply has nothing for that game yet (try another release of the ROM, or add a cheat yourself) or the network failed.
- **Translate** – English cheat names become your interface language in one tap, for one game or for every game at once (Settings → Tidy up). Common cheats come from a built-in glossary (无限血量, 金钱最大, 主代码 …); the rest go to the free MyMemory service, with Google's free endpoint as a second try. Version tags (`v1.2`) and button hints (`(START+L)`) are kept, and the original English name stays in the file as a note.
- **Translate with AI** – with an AI key, a game's cheats go to the model together with the game's name, so it uses the official names of characters and items (鬼神林克, 心之容器 …).
- **Edit** – rename or delete any cheat, delete all of a game's cheats at once, or add your own with its codes (3DS, NDS and PSP codes are checked as `XXXXXXXX YYYYYYYY`).
- **Safe for DraStic** – flash-cart patches (anti-piracy bypasses, overlay and Wi-Fi fixes) are left out of NDS downloads because DraStic crashes with them switched on, and at most 256 code lines can be on at once, the most DraStic can load. Cheats beyond that, switched off, stay in the launcher's own list and the cheat menu says how many; switch one on and it is handed to DraStic.
- **Safe for your files** – the first time a hand-written 3DS cheat file is changed, the original is kept as `.txt.bak`.
- **RetroArch, once** – switch on Quick Menu → Cheats → "Auto-Apply Cheats During Game Load" in RetroArch once, and the cheats you turn on here are active from the moment a game starts.

## Look and feel

- **Interface style** (Settings → Look and sound → Interface style) – five ways to show the same library:
  - *Duo Launcher 1* – coloured folders scrolled up and down; the most games and consoles on screen at once.
  - *Duo Launcher 2* – big framed tiles paged left and right, the tools as a row of round buttons along the top, and the name of what you picked in a bubble above it. The upper screen shows the console large, with a ring of light under it, its game count and emulator, and a strip of covers: the games you played last, topped up with suggestions from the same console so the row is always full. A game gets its screenshot or video in a frame, its genre, play time and emulator as pills, and a Start button. Waves flow slowly across both screens, in light and dark mode. *Background follows the platform colour* tints both screens in the chosen console's colour; it is off by default, so the colour stays calm as you move around. On a game, *Game page layout* chooses how the upper screen is laid out: *Picture on the left* with the name, facts and description beside it; *Full-screen picture*, with the words over its darkened lower part; or *Cover in the middle*, the box art whole with its name under it. A description longer than its space scrolls with the right stick, and a thin bar shows how far you are.
  - *Duo Launcher 3* – frosted glass, in the manner of a tablet's home screen. The lower screen pages through rounded icons (a set drawn for this style) with a dock of tools along the bottom; the key bar is hidden by default to leave the icons more room. The upper screen holds widgets: the clock, the game to continue, recently played, play time this week and the battery. The background flows slowly behind the glass. *Upper-screen widgets* can be turned off to show the game page instead. With *Clear glass* on, *Clear icons too* makes the plates behind the home icons clear glass as well; turned off, they are white (grey in dark mode). *Why:* players asked for a look closer to the phones and tablets they use every day, and Duo Launcher 2 was already the colourful one.
  - *PSP style* – console icons in a row with the games hanging below: left and right change console, up and down pick a game, over one background colour with a flowing ribbon of light. *PSP style background* is one colour of your choice, a colour for each month, or the chosen console's colour; *PSP style icons* are all white or in their own colours. The tools (new folder, search, statistics …) have their own place at the end of the row, and the statistics page takes the same look. When a game is chosen, *Game picture up top* decides the upper screen: *Blended* keeps the PSP background and ribbon, fades the game's video or picture in at the top and puts its logo and description centred below; a game with only a logo has logo and text together in the middle, and a dark logo gets a soft light glow so it stays readable. *Full screen* lets the video or picture fill the upper screen instead. *Why:* a picture laid edge to edge hid the very background that makes the style what it is.
  - *Handheld home* – clean and white (graphite in dark mode), like the home menu of a handheld console. The upper screen shows only what is chosen: a console on a round stand, or a game's cover on a white card in the middle with its name and facts under it, over slow S-shaped ribbons of colour. The lower screen keeps the pages of Duo Launcher 2, every tile on the same plain card so the pictures do the talking. The covers either side of the chosen game are loaded ahead, so moving along never shows a small picture that jumps to full size. *Why:* some players wanted something calmer than the stage and waves of Duo Launcher 2 – a home that looks like the handheld's own.

  Folders, their order, hidden tiles, themes and every other setting are shared, so you can switch back and forth freely. In Duo Lite the waves and the ribbon stand still. The settings page on the upper screen mentions Interface style, so it is easy to find.
  *Why:* players arrive with different habits – a wall of folders, a console-style home, a cross menu – and the launcher should feel like home to each of them rather than make everyone learn one layout.
- **Swap screens** (Settings → Look and sound) – on some dual-screen handhelds Android's main screen is the lower one, so the launcher would come up upside down. The welcome guide asks which way round the screens are; later the switch is in Settings. After a swap the upper screen asks *Right now?* and switches back by itself after 12 seconds unless you pick *Keep*.
  *Why:* if a swap goes wrong you may have nothing readable left to tap, so it undoes itself unless you confirm it.
  With the screens swapped on a Duo, the large screen lays the launcher out by its height, so lists and menus no longer run off the bottom, and the small screen keeps its text the size it had on the upper screen instead of making it bigger.
- **The upper screen (1920×1080)** – each console on its own paper-cut backdrop, or the selected game's logo over its blurred cover art, with tags and a short description; the clock and battery sit in the corner.
- **Clock, Wi-Fi and battery** (Settings → Look and sound → Battery) – the battery can be *Classic*, *Bars (3DS style)*, a *Ring* or the *Percentage only*, in the style's colour or one you pick, with the percentage on either side or hidden, or switched off altogether. A Wi-Fi signal can sit left or right of the clock, or be left out. In Duo Launcher 2 the pill behind them is exactly as wide as what it holds. *Why:* players coming from a 3DS or a PSP asked for the corner they were used to, and anything on screen should be yours to turn off.
- **The lower screen (1280×960)** – its background can be a picture of your own (Settings → Look and sound → Lower screen picture). Console folders, a zoomable cover grid and a list view, with key hints along the bottom that stay short and leave out what does not fit when the text is large.
- **Key bar** (Settings → Look and sound → Key bar) – the hints along the bottom of the lower screen can go as a whole, giving the games that room, or one at a time (A, B, Y, SELECT, X, R, L, *hold A to move*). The buttons work the same either way, and the settings page keeps its bar. *Key hints on the upper screen* turns off the A / Y hints up there. *Why:* once you know the buttons, the hints are only clutter.
- **Themes** – seven colour schemes, custom colours, and theme packs with console art, backdrops, a font, sounds and music; a pixel-art pack is built in. A theme also colours the line-art backdrops on the upper screen, and how much colour reaches the backgrounds, and how light or deep they are, can be set. See [Themes](#themes).
- **Light and dark mode** – follows the system or set it yourself, with a separate set of backdrops drawn for each.
- **Everything on the home page is yours.** Every built-in tile and every console folder can be renamed, recoloured, given its own icon (a picture of yours, one of the icons built into the launcher, or one drawn by the image service in the launcher's clay style), moved (hold A, or long-press) or hidden, and brought back under Settings → Home and library → Hidden folders. Built-in tiles such as Play statistics, Storage and What to play? can have their own upper-screen backdrop too. The built-in console, tool and genre icons are realistic renders now; Settings → Look and sound → Console icons switches between Realistic (new) and Cute (classic). When you pick a built-in icon yourself, they come in groups – Realistic (new), Cute (classic), Earlier icons (the ones used before 1.8.0) and the Icon library – and the one you pick is copied, so it stays the same whatever set is in use later. Players updating from an older version get the new icons and are told once how to switch back. *Why:* tastes differ, and a picture someone liked should never be lost just because the set changed.
- **Launcher logo** (Settings → Look and sound → Launcher logo) – the logo on the upper screen can be the current one, the first, cuter one (*Built-in logo*), a picture of your own, or one drawn by AI. *App icon* switches the icon on Android's home screen and app list between the current and the first one as well. *Why:* some players had grown fond of the first logo and asked for it back. After updating to 1.8.5, a Duo Launcher shortcut you had put on Android's own home screen may disappear; drag it out of the app list again.
- **Console look** – each console's picture, light and dark backdrop and folder colour can be replaced (Settings → Look and sound → Platform look). A dark backdrop can be redrawn by the image service from the light one, so the two always match.
- **Text size** – four sizes for both screens.
- **Screensaver** – after a few idle minutes the upper screen shows your covers with a clock and the lower screen goes black. The text changes corner with every picture and drifts slowly, so nothing burns into an OLED panel.
- **Duo Lite** (Settings → Look and sound, the first row) – one switch that turns off video previews and 3DS banner music, the blurred artwork behind a game, the drifting dots on the upper screen and the gentle tilt and bob of the console picture, the entrance animation and the pulsing selection frame. While it is on, the Video previews and 3DS banner music switches read off and say why when pressed; your own choices come back when Duo Lite goes off. Measured on the Duo, idle on the home page: the upper screen normally redraws about 600 frames in 5 seconds, and none at all in Duo Lite.
  *Why:* for long sessions on battery, or when you would simply rather have a still screen.

## Settings and sharing

- **A settings page like a console's.** START opens one page: the categories on the left (Look and sound, Home and library, Playing, AI and voice, Saves, transfer, sharing, Tidy up, System), the rows of one on the right with their current values and switches, and the upper screen showing the version, the free space on each drive and which AI services are on. L / R change category.
  Some rows are doors to a smaller menu (AI services and keys, Let AI tidy the library, Problem centre …). While the cursor is on one, a line at the bottom of the card says what is behind it, and B from inside comes back to the same row with its values already updated.
  *Why:* a category with a dozen rows reads like a wall on a 1280×960 screen. Grouping the rarer settings behind a door keeps each category short, and the one-line note means you know what a door holds before you go through it.
- **Back up or share your setup.** Settings → Saves, transfer, sharing → Export my config asks what to put in: settings and your own pictures, the play record, game status / ratings / notes, keys and accounts, AI usage and chats, and the game data in the `DuoLauncher` folders – or one of two shortcuts, *Share with others* (settings and pictures only) and *Full backup* (everything). Import a config picks one up from `DuoLauncher/exports` or the Download folder – sent over Wi-Fi, a chat app or a card – and shows what it holds, so you can untick what should stay as it is. On the Wi-Fi page, sending a file to *Configs to import* puts it straight into `DuoLauncher/exports`, so it is waiting there in Import a config.
  *Why:* a config handed to a friend must never carry your keys or your history, while a backup of your own should bring back exactly the same launcher on a new handheld or after a reinstall. A full backup holds your keys, so the export warns you to keep it to yourself, and a key of yours is never pointed at an address that came from someone else's config.
- **Where launcher data lives** (Settings → Saves, transfer, sharing) – where the `DuoLauncher` folder goes: each console's genres, series and AI-written names, fetched and AI-drawn pictures, save backups, exports, themes and the settings copy below. *Next to the games* is the default and the way it always worked: each console's data on the storage its games are on, backups on the card. *Card* puts everything on the TF card, so it travels with the card to another handheld (with no card in, internal storage stands in for the time being). *Internal* keeps it all on the handheld when you swap cards. Whatever was written before a change is still read where it is. With Card or Internal chosen, *Move existing data here* shows how much there is and then moves the `DuoLauncher` folders over from the other storages; files already in place are kept, and the NDS cheat lists and multi-disc playlists stay where the emulators expect them.
  *Why:* where your data lives is your decision; nothing about it is hard-coded.
- **An automatic copy of settings and records.** *Keep a copy of settings and records* (same menu, on by default) copies your settings, own pictures, play time, status / ratings / notes, game order, AI usage and chats to `DuoLauncher/profile/` on the chosen storage – the first time within a minute, after that whenever something has changed. It checks about once a minute while the launcher is on screen, never while a game runs, and keeps only the newest copy. API keys stay out unless *Include API keys in the copy* is switched on, which warns that anyone with the card could read them. *Save a copy now* makes one straight away and shows when the last one was made. After a reinstall, or on a new handheld with the same card, the welcome guide opens with *Your earlier settings and records were found*: *Bring them back* lets you choose which parts, as in Import a config, and *Start fresh* leaves them alone.
  *Why:* uninstalling or a factory reset used to take your play time, notes and settings with it, unless you had remembered to export them by hand.
- **11 languages** – 简体中文, 繁體中文, English, 日本語, 한국어, Français, Español, Deutsch, Italiano, Português, Русский.

## Handy tools

- **Problem centre** – the first row of Settings → Tidy up. It checks the library in the background each time you open it and gathers everything that may need a look, with a count on each row:
  - **Missing permissions** – opens the permissions page.
  - **Files not recognised** – opens the Not recognised folder, where A on a file picks its console.
  - **Consoles whose emulator isn't installed** – pick a console to see the emulators that are installed (A switches to one) and the ones the launcher knows would work once installed, plus *Open this console*.
  - **Files that can't be opened** – empty files, and files that a Pegasus or ES-DE game list names but that are not on the card.
  - **Games without covers** – a small menu: See which N games, Fetch missing covers (it runs right there with a *Looking for covers online…* line, then the menu comes back with the new count and how many were found, or says none were found online), and Draw covers for these N games with AI.
  - **Duplicate games** – the same console, the same name and the same size, most likely one game copied twice.

  The first row says that none of this stops the launcher from working, and only the problems that are actually there are listed. The welcome guide's *What was found* page leads here too. B on a list opened from here (Games without covers, Duplicate games, Files that can't be opened) goes back to the Problem centre, not the home page.
  *Why:* these checks used to be scattered across Settings, and a missing emulator only showed up when a game would not start. One place that is checked when you go there, and never pops up on its own, means you can tidy up when you feel like it and ignore the rest.
- **Wi-Fi transfer** – Settings → Saves, transfer, sharing → Wi-Fi transfer shows the page's address on the upper screen with a QR code next to it, the admin password (six random digits, or your own), and a short list of what the page is for. Scan the code with a phone camera, or type the address in a browser on the same network. The QR code is made on the handheld, so no internet connection is needed. B on the Wi-Fi menu goes back to wherever you opened it from.
  The page follows the phone's or computer's light or dark mode, and is in the first language the browser prefers among the launcher's eleven (Traditional Chinese for Taiwan, Hong Kong and Macau), or in English if none of them fits. Everything on it is translated, with the same names as in the app. Before it is unlocked it asks only for the admin password and says what you can do there. Once unlocked (a reload does not send the password again) it has:
  - **Send files** – pick a folder and drop files in: ROMs into any console folder, theme packs, or a config into *Configs to import*, which puts it in `DuoLauncher/exports` so it shows up in Settings → Import a config.
  - **AI translation, AI pictures, AI voice replies and RetroAchievements settings**, so long keys can be pasted from a computer. Saved keys are never shown in full.
  - **Downloads** – every exported config, exported theme and save backup, newest first, with size and date.

  The handheld's screen stays on while the transfer runs, because the page cannot be reached once the screen is off.
  *Why:* typing an address on a phone is the fiddly part, and a camera does it in a second. Downloads sit behind the password because a full backup can hold your API keys, and a page anyone on the same Wi-Fi can open should not hand those out.
- **Storage** – a home tile shows how full the card is, and the free space of every drive on the upper screen. Inside: the size of each console's games, the biggest games never played, and deleting a game's files (all discs, and the files a `.cue` or `.m3u` names) after a confirmation.
- **Save backups** – back up and restore the saves of DraStic, RetroArch, PPSSPP, AetherSX2, DuckStation, Mupen64Plus FZ, Azahar and Citra in one zip, kept in `DuoLauncher/backups` on the SD card (internal storage when there is no card). After three hours of play without a backup the launcher reminds you, or makes one by itself if you prefer (the newest ten automatic backups are kept; yours are never removed). A restore replaces each save only once its copy is complete. Y → Saves backs up and restores one game on its own.
- **Tidy up** – the Problem centre, Storage, Fetch missing covers, Translate all cheats, and a Diagnostics page. Duplicate games and Games without covers now live inside the Problem centre. The AI ones (names and descriptions for a whole console, genres, series, genre icons, pictures for missing art) are under AI and voice → Let AI tidy the library.
- **Updates** – Settings → System → About checks for a new version once a day, and its Download and install row fetches the update and installs it without leaving the launcher. If GitHub can't be reached (common in mainland China), it moves to download mirrors by itself, and a download that gets cut off carries on from where it stopped; before installing, the file is checked against the SHA-256 in the release notes. The first time, Android asks whether Duo Launcher may install apps – allow it, come back, and the install carries on by itself. Once it is installed, Android closes the launcher, so just open it again. *Why:* many players couldn't reach GitHub at all and had to wait for someone to put a copy on a cloud drive.
- **Home screen** – set it as the default home app so it starts with the handheld; the Android home tile (or Settings → System → Exit to Android home) leads back to the system home screen, and Settings → System → Android settings opens the system's own settings.


## Duo Library: your games in a browser

Settings → Saves, transfer, sharing → Wi-Fi transfer, then open the page on a computer or phone (scan the QR code on the upper screen) and enter the password shown on the handheld. The **Game library** card opens Duo Library: every game with its cover, play time and status, on a screen big enough to look at it all.

- **Three looks, one library.** Switch at the top right; the browser remembers your choice.
  - **Duo** – the handheld's own style: the clay console icons in the list, and above the games the selected console on its illustrated backdrop, gently floating, like the upper screen. Follows the computer's light or dark mode.
  - **Store** – dark, with big portrait covers that lift and glow under the pointer, a banner for the game you are playing, and the time on record under each game.
  - **Museum** – an entrance with your three most played games on lit pedestals, then a hall for each console ("Game Boy Advance Hall · 582 exhibits"), every cover in a gold frame on a wooden shelf with a small plaque.
- **Find anything.** Search by name (the English title and series match too), filter by console, genre and status, sort by name, play time, last played, recently added or rating.
- **Every game, every detail.** Click a game for its cover and backdrop, description, play time, last played and file size. Change its name, genre, status, rating, note and description there, and drag a picture onto Cover, Backdrop or Title logo to replace it. Only what you changed is saved, straight into the launcher's own files, so the handheld shows it at once and it survives rescans. A name you give is used in the language you gave it in; other languages keep theirs.
- **Many games at once.** Select several, then set their genre or status in one go.
- **Fits a phone.** On a narrow screen the consoles become a row of chips you swipe through, and the filters sit side by side.
- **Quick, and only yours.** The library is prepared the moment Wi-Fi transfer starts, so the page opens in a moment even with thousands of games. Like the settings and downloads, it needs the password shown on the handheld.

*Why:* a handheld screen is the right place to play, not to tidy two thousand games. And a collection people spent years building deserves to be looked at – on a big screen, in a style that fits it.
## AI

Everything here is optional and uses your own account. Keys are kept in the launcher's settings on the handheld and sent only to the service you chose. Enter them in Settings → AI and voice → AI services and keys, or on the Wi-Fi page from a computer or phone.

Settings → AI and voice has six rows:

- **Ask AI what to play** and **AI: what to play today** – the chat and the six picks (see [Your AI companion](#your-ai-companion)).
- **AI services and keys** – AI translation, AI pictures and AI voice replies, each with its service and key, and *Enter on a computer or phone (Wi-Fi page)*.
- **Let AI tidy the library** – AI: game names and descriptions, AI: sort into genres, AI: find game series, AI: genre folder icons, and AI: draw missing game pictures.
- **AI chat history** – earlier conversations, and the Save AI chats switch.
- **AI usage and cost.**

*Why:* this category used to have thirteen rows in one list, mixing things you use every day with keys you enter once. Now the two things people come for are on top, the one-time setup is behind one door, and the jobs that work through the whole library are behind another.

- **AI translation** – DeepSeek, Qwen, OpenAI, Claude, Gemini or any OpenAI-compatible address. This key does the talking: the chat, game picks, "Ask AI", "How to play", genres and series, cheat names (a whole game in one request), and game names and descriptions in your language (written into the launcher's own metadata together with the official English title, so a library of Chinese titles reads naturally in English and the other way round). Without a key, cheats are translated by free services.
- **AI pictures** – an OpenAI image key (the newest image model the key can use is chosen automatically). Covers, title logos, backgrounds, console pictures, folder and tile icons and backdrops, all in the same clay-icon and paper-cut style as the built-in art; icons are drawn with a transparent background so their white parts stay. A picture takes about half a minute. *Test it* draws one small picture (a few cents) to check the key, and when a picture fails the message says why: no credit left, a wrong key, a model the key cannot use, the network, or the safety filter. The same key turns your voice into text (`/audio/transcriptions`), since the handheld has no speech recognizer of its own.
- **AI voice replies** – Soniox with its own key, or OpenAI with the image key; voice and pace (normal, brisk, fast – brisk by default, as both read Chinese slowly).
- **AI usage and cost** – every request the launcher makes is counted on the handheld: requests, tokens, pictures and minutes of speech, with an estimated cost for today, this week, this month and all time. The estimate uses the services' published prices for what you use; each price can be set to your own (another model, a reseller, a discount). Your provider's bill is what counts.

## How it finds your games

You don't need a metadata file, a scraper or a particular folder layout to start: copy the games to the card and the launcher works out the rest. This section explains exactly how, so you know where to put things and why a game shows up where it does.

### Where it looks

- **Every `Roms` folder at the top of a storage** – internal storage and each SD card. Capital letters don't matter (`ROMs`, `roms`). Turn this off under Settings → Home and library → Game folders → Find Roms folders automatically.
- **Any folder you add** under Settings → Home and library → Game folders, for games kept somewhere else.
- **Up to three folder levels down** from there. Folders that hold pictures or emulator files are skipped: `media`, `images`, `videos`, `covers`, `boxart`, `screenshots`, `manuals`, `marquees`, `wheel`, `saves`, `states`, `savestates`, `bios`, `system`, `cheats`, `downloaded_media`.
- **3DS games installed into Azahar or Citra** (from their `sdmc` folder) and **Android games** are added as well.

The result of a scan is kept, so the home screen is there in a second; games copied in later are found by the next scan.

*Why:* most people already have a `Roms` folder from another frontend or a ROM pack. Starting from it means nothing has to be moved, renamed or set up first.

### Recommended layout

One folder per console, named after the console:

```
Roms/
  3DS/      NDS/      GBA/      GBC/      GB/
  NES/      SNES/     N64/      NGC/      WII/
  MD/       PS1/      PS2/      PSP/      PSV/
  SWITCH/   SATURN/   DC/       PCE/      ARCADE/  …
```

Folder names are matched loosely (spaces, dashes and capitals are ignored), and the usual names from Pegasus, ES-DE and RetroArch work too:

| Console | Folder names it understands | File types it recognises anywhere |
|---|---|---|
| Nintendo 3DS | `3ds`, `n3ds`, `nintendo3ds` | `.3ds` `.cci` `.cxi` `.cia` `.3dsx` `.zcci` `.zcxi` `.zcia` `.z3dsx` `.bcci` `.bcxi` `.bcia` |
| Nintendo DS | `nds`, `ds`, `nintendods` | `.nds` `.dsi` |
| Game Boy Advance | `gba`, `gameboyadvance` | `.gba` |
| Game Boy Color | `gbc`, `gameboycolor` | `.gbc` |
| Game Boy | `gb`, `gameboy` | `.gb` |
| NES / Famicom | `nes`, `fc`, `famicom`, `fds` | `.nes` `.fds` `.unf` |
| SNES / Super Famicom | `snes`, `sfc`, `superfamicom`, `supernintendo` | `.sfc` `.smc` |
| Nintendo 64 | `n64`, `nintendo64` | `.n64` `.z64` `.v64` |
| GameCube | `ngc`, `gc`, `gamecube`, `nintendogamecube` | `.gcm` `.gcz` `.rvz` `.ciso` |
| Wii | `wii`, `nintendowii` | `.wbfs` `.wad` |
| Mega Drive / Genesis | `md`, `genesis`, `megadrive`, `segagenesis` | `.md` `.gen` `.smd` |
| PlayStation | `ps1`, `psx`, `playstation` | `.pbp` |
| PlayStation 2 | `ps2`, `playstation2` | – (needs its folder) |
| PSP | `psp` | `.cso` |
| PS Vita | `psv`, `psvita`, `vita` | `.vpk` |
| Switch | `switch`, `ns`, `nintendoswitch` | `.nsp` `.xci` `.nsz` `.xcz` |
| Virtual Boy | `vb`, `virtualboy` | `.vb` `.vboy` |
| Master System | `sms`, `mastersystem` | `.sms` |
| Game Gear | `gg`, `gamegear` | `.gg` |
| 32X | `32x`, `sega32x`, `md32x` | `.32x` |
| Mega-CD / Sega CD | `segacd`, `megacd`, `mdcd` | – (by content) |
| Saturn | `saturn`, `ss`, `segasaturn` | – (by content) |
| Dreamcast | `dc`, `dreamcast` | `.cdi` `.gdi` |
| NAOMI / Atomiswave | `naomi`, `naomi2`, `atomiswave` | – (needs its folder) |
| PC Engine / TurboGrafx-16 | `pce`, `pcengine`, `tg16` | `.pce` |
| PC Engine CD | `pcecd`, `pcenginecd`, `tgcd` | – (needs its folder) |
| PC-FX | `pcfx` | – (needs its folder) |
| Neo Geo CD | `neogeocd`, `ngcd` | – (needs its folder) |
| Neo Geo Pocket Color | `ngpc`, `ngp`, `neogeopocket` | `.ngp` `.ngc` |
| WonderSwan | `ws`, `wonderswan` | `.ws` |
| WonderSwan Color | `wsc`, `wonderswancolor` | `.wsc` |
| Pokémon Mini | `pokemini` | `.min` |
| Atari Lynx | `lynx`, `atarilynx` | `.lnx` |
| Atari 2600 | `atari`, `atari2600`, `2600` | `.a26` |
| Game & Watch | `gw`, `gameandwatch` | `.mgw` |
| 3DO | `3do` | – (by content) |
| DOS | `dos`, `msdos`, `pc` | `.dosz` |
| Arcade | `arcade`, `mame`, `fbneo`, `fba`, `neogeo` | – (needs its folder) |
| Capcom CPS-1 | `cps1`, `capcomcps1` | – (needs its folder) |
| Capcom CPS-2 | `cps2`, `capcomcps2` | – (needs its folder) |
| Capcom CPS-3 | `cps3`, `capcomcps3` | – (needs its folder) |
| Sega Model 2 | `model2`, `segamodel2` | – (needs its folder) |
| Sega Model 3 | `model3`, `segamodel3`, `supermodel` | – (needs its folder) |
| Wii U | `wiiu` | `.wud` `.wux` `.wua` `.rpx` |
| PICO-8 | `pico8` | `.p8` `.p8.png` |
| J2ME | `j2me`, `java`, `javame` | – (needs its folder) |
| EasyRPG / RPG Maker | `easyrpg`, `rpgmaker` | – (needs its folder) |
| Atari 5200 | `atari5200`, `a5200`, `5200` | `.a52` |
| Atari 7800 | `atari7800`, `a7800`, `7800` | `.a78` |
| Symbian / N-Gage | `symbian`, `ngage` | – (needs its folder) |
| Flash | `flash`, `swf` | – (needs its folder) |
| BBK | `bbk`, `bubugao` | – (needs its folder) |
| Dingoo | `dingoo`, `a320` | – (needs its folder) |
| MSX | `msx`, `msx1`, `msx2`, `msx2plus`, `msxturbor` | `.mx1` `.mx2` (`.rom` `.dsk` `.cas` need the folder) |
| OpenBOR | `openbor`, `bor` | – (needs its folder) |
| PC-98 | `pc98`, `pc9801`, `pc9821` | `.d88` `.d98` (`.hdi` `.fdi` `.hdm` `.nhd` need the folder) |
| Sharp X68000 | `x68000`, `x68k` | `.dim` `.xdf` `.hdf` need the folder |
| Amiga | `amiga`, `amiga500`, `amiga1200` | `.adf` `.adz` `.dms` `.ipf` (`.lha` need the folder) |
| Commodore 64 | `c64`, `commodore64` | `.d64` `.d71` `.d81` `.g64` `.t64` (`.crt` `.prg` need the folder) |
| ZX Spectrum | `zx`, `zxspectrum`, `spectrum` | `.tzx` `.szx` (`.tap` `.z80` `.sna` `.trd` need the folder) |
| ScummVM | `scummvm` | `.scummvm` (`.svm` need the folder) |
| Neo Geo AES | `aes`, `neogeoaes` | – (needs its folder) |
| ColecoVision | `coleco`, `colecovision` | `.col` need the folder |
| Intellivision | `intellivision`, `intv` | `.int` `.itv` need the folder |
| Atari Jaguar | `jaguar`, `atarijaguar` | `.j64` (`.jag` need the folder) |
| Sega SG-1000 | `sg1000`, `sc3000` | `.sg` `.sc` need the folder |

Azahar's compressed 3DS files (`.zcci`, `.zcxi`, `.zcia` and `.z3dsx`, made with its *Compress ROM File* tool) are listed like any other 3DS game. Their icon and banner tune sit inside the compression, so they take their cover from the online collections instead. CPS1, CPS2 and CPS3 folders each become a console of their own, with their own picture and colour, instead of being folded into one Arcade folder, and so do Model 2 and Model 3 folders. No Android emulator runs Model 3 yet; MAME runs part of the Model 2 games, and *Another app…* lets you pick anything else.

**3DS bundles** (`.bcci`, `.bcxi`, `.bcia`: a game together with its update and DLC in one file) need Azahar 2127 or newer. The launcher checks which of the installed Azahar builds can open them and uses that one, or tells you to update when none can. **Encrypted 3DS games** open only in AzaharPlus, so they start there when it is installed, whatever the pack's list says. A `fds` folder becomes a page of its own, *Famicom Disk System*, right after the NES; it uses the NES emulators, and play time and favourites from the NES page carry over. **Peanuts Native** (Switch): put the `.nutshell` files it writes for its games, or `.nup` files, into the `switch` folder; they start in Peanuts, while every other Switch game keeps your usual emulator.

Packs such as Pegasus G often name their collections in Chinese: 光枪街机 (light-gun arcade), 竖版飞机 (vertical shooters), 街霸 (Street Fighter), 合金弹头 (Metal Slug), 拳皇 (King of Fighters), 塞班 (Symbian), 步步高 (BBK), 原生 (native Android games). A collection whose name contains one of these words, or its English counterpart, gets the matching icon and backdrop; when the collection brings no launch line, it also gets a default emulator from its name (FinalBurn Neo for the arcade kinds).

### Mixed folders, and what needs its own folder

You can also drop everything into one folder. For each file the launcher asks, in this order:

1. **Did you say which console it is for?** (see the last point below)
2. **Does its folder name say?**
3. **Does its file type belong to one console only?** (the right-hand column above)
4. **What does the file itself say?** For file types several consoles share, it reads a few bytes from the start of the file – fast even on a big card:
   - `.iso` – GameCube, Wii, PSP, PlayStation, Saturn, Mega-CD and 3DO discs each mark themselves; a PlayStation disc over 900 MB counts as PS2.
   - `.rvz`, `.wia`, `.ciso` – the disc header tells GameCube from Wii. (`.gcz` cannot be told apart and is counted as GameCube.)
   - `.cue` – the first track of the `.bin` it names: PlayStation, Saturn, Mega-CD or 3DO.
   - `.chd` – a Dreamcast GD-ROM or a PS2 DVD; CD images of other consoles need their folder.
   - `.zip` – one game inside (up to four files) whose type belongs to one console, such as a `.gba` in a `.zip`. Arcade sets, with many parts, need an arcade folder.
   - `.m3u` – whatever its first disc is.

Whatever is still unknown after that (a `.7z`, say, or a `.zip` of an arcade game outside an arcade folder) is not dropped: it goes into a **Not recognised** folder on the home page. Press A or Y on such a game and pick its console once; the choice is remembered, survives rescans, and can be undone with Y → Which console is this for? → Reset to default. For PlayStation `.cue` + `.bin` pairs, only the `.cue` is listed. The [Problem centre](#handy-tools) counts these files under Files not recognised and opens the folder for you.

*Why:* guessing wrong is worse than not guessing – a PS2 game counted as PSP would not start. So the launcher only decides when the folder, the file type or the file's own header gives a clear answer, and asks you about the rest instead of hiding it.

### Where names, pictures and details come from

For each game, the first source that has something wins:

1. **The launcher's own folder `DuoLauncher/`** (see below) – your corrections, AI translations, genres and series. Nothing overrides it.
2. **Pegasus** – a `metadata.pegasus.txt` in the game folder, with its titles, descriptions, pictures, launch lines and multi-disc lists. Games copied in later without an entry still show up.
3. **ES-DE / EmulationStation** – `gamelist.xml` next to the games or in `ES-DE/gamelists/`, and pictures in `downloaded_media/`.
4. **Pictures next to the games** – `media/<file name without extension>/`, or a picture with the same name in `covers/`, `images/` or `boxart/`.
5. **RetroArch thumbnails.**
6. **The built-in game table** (3,860 well-known file names) – official English title, genre and series.
7. **The file name** itself.

When a game has pictures from more than one frontend, Settings → Home and library → Picture sources decides which comes first: Pegasus, ES-DE or RetroArch thumbnails, in the order above until you change it. One game can use another source: Y → Game info → Picture source, which also lists what each source has for that game. Pictures in your own `DuoLauncher` folder always come first. A fourth source, *Picture named like the game*, uses `Zelda.png` next to `Zelda.gba`, or in a `covers`, `images` or `boxart` folder beside it, as the cover.

Other frontends' files are only read, never changed, so Pegasus, ES-DE and Duo Launcher can share the same card.

*Why:* your own edits should always win, but everything you or another frontend already gathered should be used, not thrown away.

### What the `DuoLauncher` folder holds

The launcher keeps its own files in a `DuoLauncher` folder at the root of a storage. By default, what belongs to a console sits on the storage that holds its games (usually the SD card); Settings → Saves, transfer, sharing → Where launcher data lives can put all of it on the card or on internal storage instead (see [Settings and sharing](#settings-and-sharing)). Cheat lists and disc lists always sit on internal storage:

| Path | What it is |
|---|---|
| `DuoLauncher/<console>/metadata.txt` | Names, descriptions and English titles you or the AI added (Pegasus format, see [Your own game info](#your-own-game-info)) |
| `DuoLauncher/<console>/media/<file name without extension>/` | Your own or downloaded logo, cover and background pictures |
| `DuoLauncher/<console>/genres.txt`, `series.txt` | Genre and series of each game |
| `DuoLauncher/cheats/NDS/` | The full NDS cheat lists (internal storage) |
| `DuoLauncher/m3u/` | Disc lists for multi-disc games (internal storage) |
| `DuoLauncher/themes/` | Theme packs (on any storage) |
| `DuoLauncher/backups/` | Save backups (on the SD card when it has a `DuoLauncher` folder) |
| `DuoLauncher/exports/` | Exported configs and themes |
| `DuoLauncher/profile/` | The automatic copy of your settings and records (on the storage chosen under Where launcher data lives) |
| `DuoLauncher/catalog.tsv` | A list of your whole library, written for your own use |

Settings such as the home layout, folders, emulator choices and play time are kept inside the app, with a copy in `DuoLauncher/profile/` that is kept up to date by itself; Settings → Saves, transfer, sharing → Export my config can save them, together with everything above, to one file (see [Settings and sharing](#settings-and-sharing)).

## Your own game info

Put a `DuoLauncher` folder at the root of the SD card (or internal storage) to add or correct names, descriptions and pictures without touching other frontends' files. Anything here wins over Pegasus, ES-DE and the game's own data.

```
DuoLauncher/
  3DS/metadata.txt
  3DS/media/<file name without extension>/logo.png   (also cover.png, background.png)
  NDS/metadata.txt
```

`metadata.txt` uses the Pegasus format. Entries are matched by `file:`, or by `titleid:` for 3DS games installed into an emulator:

```
game: 勇者派遣会社
titleid: 0004000000065600
description: …
```

Names and descriptions can be given per language with `name.<language>:` and `description.<language>:` (`en`, `zh-CN`, `zh-TW`, `ja`, `ko`, `fr`, `es`, `de`, `it`, `pt`, `ru`; `zh` covers both Chinese). They are used while the launcher runs in that language, so one folder can serve players of several languages:

```
game: 塞尔达传说 姆祖拉的假面
file: 塞尔达传说 姆祖拉的假面 汉化版.cci
name.en: The Legend of Zelda: Majora's Mask 3D
description.en: Link has three days before the moon falls on Termina…
```

## Themes

Settings → Look and sound → Theme offers seven built-in colour themes (blue, red, green, purple, orange, pink, graphite), **custom colours** (pick a main colour and a background colour; every shade for light and dark mode is worked out from them), and any installed theme packs. A theme colours both screens, including the line-art backdrops on the upper screen. For the colour themes, *Background tint* (None, Subtle, Normal, Strong) sets how much of the colour reaches backgrounds and cards – *None* keeps menus and buttons in the colour over a neutral background – and *Background depth* makes them lighter or deeper, in light and dark mode. The built-in **Pixel** pack is a whole look of its own: pixel-art consoles and pixel-sky backdrops.

A theme pack is a folder (or a `.zip` of one, unpacked on first use) in `DuoLauncher/themes/` on the SD card or internal storage. Everything is optional; whatever a theme leaves out comes from the built-in look, so a theme can be as small as a few colours.

```
DuoLauncher/themes/my-theme/
  theme.txt                      name, author, colours (see below)
  consoles/<type>.png            console pictures      (3ds, nds, gba, ..., recent, search, settings, custom, folder, favorites, shortcuts, toolbox)
  backgrounds/<type>.jpg         upper-screen backdrops
  backgrounds/dark/<type>.jpg    backdrops for dark mode
  logo.png
  font.ttf, font-bold.ttf
  sounds/move|open|back|launch.ogg   (or .wav / .mp3)
  music.ogg (or music.mp3)       loops on the home screen (Settings → Background music appears when a theme has music)
```

`theme.txt` uses `key: value` lines: `color.<name>` for light mode and `dark.color.<name>` for dark mode, with names such as `accent`, `shelf-top`, `shelf-bottom`, `card`, `text`, `pill`, `footer`, `backdrop-paper` / `backdrop-ink` (the upper-screen line art) and `folder.<type>` for the home folders. `base-color: #RRGGBB` alone is enough for a complete colour scheme. [themes/sakura](themes/sakura/theme.txt) is a complete example with every key explained. Settings → Saves, transfer, sharing → Export current theme saves whatever you have set up as a zip in `DuoLauncher/exports/` that others can drop into their own `themes/` folder; your own pictures go along under `own/`.

## Building

No Android Studio or Gradle needed – only the Android SDK command-line tools (build-tools 35, platform android-35) and JDK 17 or newer:

```powershell
powershell -File build.ps1            # builds DuoLauncher.apk
powershell -File build.ps1 -Install   # also installs over adb, grants file access and starts it
```

A debug signing key (`debug.keystore`) is generated on the first build and is not committed. `shot.ps1` sends key presses over adb and saves screenshots of both screens, which is handy while working on the interface.

## Artwork

`assets/consoles/<type>.png` (the realistic console, tile and genre icons), `assets/consoles_classic/` (the earlier cute ones, as WebP), `assets/consoles_old/` (the icons used before 1.8.0) and `assets/backgrounds/<type>.jpg` (paper-cut line-art backdrops, with their own dark-mode versions in `backgrounds/dark/`) were made for this project. The backdrops are greyscale, so a colour theme can tint them. Consoles without a picture fall back to a drawn console.

## Launch notes

- AzaharPlus only accepts a tree URI under a folder it already has access to:
  `content://com.android.externalstorage.documents/tree/<volume>%3ARoms%2F3DS/document/<volume>%3ARoms%2F3DS%2F<file>`
- Citra MMJ: `org.citra.emu/org.citra.emu.ui.EmulationActivity` with `-e GamePath <path>`.
- Citra MMJ (performance mode) is the same build repackaged as `com.antutu.ABenchMark`; many Android builds run that package name at full CPU/GPU clocks. It is only offered when that package really contains Citra.
- DraStic as shipped on Retroid handhelds wants `-e GAMEPATH "/sf<path>"`; a "plain path" variant is offered for stock builds.
- RetroArch: `com.retroarch.aarch64/...RetroActivityFuture` with `-e ROM`, `-e LIBRETRO <core>` and `-e CONFIGFILE`. The config file named in the launch line is kept: on the Duo, RetroArch's own `retroarch.cfg` shows Retroid's per-system frames at full size, while Retroid's per-screen `retroarch1920x1080.cfg` draws games small inside a TV frame.
- Dolphin (MMJR and official): `.../ui.main.MainActivity` with `--es AutoStartFile <path>`.
- ARMSX2, AetherSX2, Eden, PPSSPP and Mupen64Plus FZ get the game as a read-only `content://com.duo.launcher.rom/...` link with a one-time read grant, so they need no folder access of their own.
- Vita3K: `org.vita3k.emulator/.Emulator` with the string array extra `AppStartParameters = ["-r", "<title ID>"]`.
- Launch lines in Pegasus metadata are used unchanged.

### Citra MMJ on a dual-screen handheld

Citra MMJ puts the touch screen on the upper display by default. To get the main picture on top and hide the on-screen buttons, close Citra and set in `/sdcard/citra-emu/config/config-mmj.ini`:

```ini
[Controls]
input_overlay_hide = True
[Layout]
landscape_swap_screen = True
```

## Feedback

Duo Launcher is shaped by how it gets used. If something is missing, confusing or broken – or you have made a theme worth sharing – open an [issue](https://github.com/GenKnot/DuoLauncher/issues).

## License

[MIT](LICENSE)
