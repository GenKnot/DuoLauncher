<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png"><img src="docs/logo.png" alt="Duo Launcher" width="520"></picture></p>

# Duo Launcher

<p align="center"><a href="README.md">English</a> · <a href="README.fr.md">Français</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.ja.md">日本語</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <b>Deutsch</b> · <a href="README.it.md">Italiano</a> · <a href="README.pt.md">Português</a> · <a href="README.ru.md">Русский</a></p>

Ein Spiele-Launcher für zwei Bildschirme, gemacht für den **Retroid Pocket Duo**, **AYN Thor**, **Anbernic RG DS** und andere Android-Handhelds mit zweitem Display – ganz im Geist des 3DS-Hauptmenüs.
Du gibst ihm deine ROM-Ordner, er findet die Spiele, sortiert sie nach Konsole, Genre und Reihe, zeigt sie unten an, die Grafiken dazu oben, und startet jedes Spiel in dem Emulator, den du festlegst.
Cheats sind ebenfalls eingebaut: Hat ein Spiel auf dem Handheld keine, lädt er sie aus den großen Cheat-Datenbanken der Community (Sharkive, libretro, CWCheat), du hakst nur die an, die du willst, die Namen werden mit einem Tippen in deine Menüsprache übersetzt und landen dort, wo der Emulator sie liest – sie wirken also, sobald das Spiel startet.

**Download:** Die aktuelle APK gibt es auf der [Releases-Seite](https://github.com/GenKnot/DuoLauncher/releases/latest) (ab Android 11). Wenn du eine neue Version über die alte installierst, bleiben alle Einstellungen und deine Spielzeit erhalten.

## Warum noch ein Launcher?

Duo Launcher war anfangs der Launcher eines einzelnen Spielers für einen einzelnen Handheld, und er wächst bis heute aus der Art, wie dieser Handheld tatsächlich benutzt wird. Er steht auf vier Versprechen:

1. **Er nimmt deine Bibliothek, wie sie schon ist** – egal, mit welchem Frontend du sie eingerichtet hast, nichts muss neu gemacht werden. Pegasus und ES-DE liest er heute schon, weitere Frontends folgen.
2. **KI, wenn du willst und wie du willst** – mehrere Dienste zur Auswahl, dein eigener Schlüssel, Kosten, die du siehst, und jede KI-Funktion ist optional.
3. **Die lästige Arbeit nimmt er dir ab** – Cheats, Grafiken, Übersetzungen, Dateien rüberkopieren, Aufräumen.
4. **Alles lässt sich nach deinem Geschmack einrichten** – für fast jedes Detail gibt es eine Wahl, und alles, was etwas anzeigt, lässt sich abschalten.

Über das Finden und Starten deiner Spiele hinaus ergibt sich aus diesen Versprechen Folgendes:

- **Cheats, vom Download bis zum ersten Bild.** Hat ein Spiel auf dem Handheld keine Cheats, holt er sie aus den großen Datenbanken der Community – Sharkive für 3DS, libretro für NDS und GBA, CWCheat für PSP – und lässt dich nur die anhaken, die du willst. Die Namen übersetzt er mit einem Tippen in deine Sprache (mit einem KI-Schlüssel sogar mit den offiziellen Namen der Figuren und Gegenstände aus dem Spiel) und schreibt alles in die Cheat-Dateien des jeweiligen Emulators: Azahar und Citra, DraStic, PPSSPP und RetroArch. Mehr unter [Cheats](#cheats).
- **Eine KI, die deine Bibliothek kennt.** Halt R gedrückt und frag, was du als Nächstes spielen sollst, wie du an einem Boss vorbeikommst oder worum es in einer Geschichte geht – die Antwort kommt aus den Spielen, die du wirklich hast. Dieselbe KI übersetzt Spielnamen und Beschreibungen, ordnet jedes Spiel einem Genre und einer Reihe zu und zeichnet fehlende Cover, Logos und Hintergründe. Sie läuft über den Dienst, den *du* auswählst, mit deinem eigenen Schlüssel, und jede Anfrage wird in den Einstellungen mitgezählt, samt geschätzter Kosten. Mehr unter [Dein KI-Begleiter](#dein-ki-begleiter) und [KI](#ki).
- **Einrichten vom Handy aus.** Schalte die WLAN-Übertragung ein, und auf dem oberen Bildschirm erscheint ein QR-Code. Scannst du ihn, öffnet sich eine Seite in der Sprache deines Handys: Dort schickst du Spiele rüber, tippst API-Schlüssel auf einer richtigen Tastatur, importierst und exportierst Konfigurationen und lädst Sicherungen herunter – ohne Kabel, ohne Dateimanager. Mehr unter [Nützliche Werkzeuge](#nützliche-werkzeuge).
- **Deine Sammlung, schön ausgestellt.** Duo Library öffnet deine ganze Bibliothek im Browser auf Computer oder Handy, in drei Stilen – dem des Handhelds, einem dunklen Shop und einem Museum mit einem Saal pro Konsole, gerahmten Covern und Schildchen – und lässt dich umbenennen, sortieren, bewerten, Notizen schreiben, Cover austauschen, indem du einfach ein Bild hineinziehst, oder gleich einen ganzen Schwung Spiele auf einmal ändern. Jede Änderung wird auf dem Handheld gespeichert. Mehr unter [Duo Library](#duo-library-deine-spiele-im-browser).
- **Dein Spielen, nacherzählt.** Aus jedem Monat und jedem Jahr werden ein paar schön gestaltete Seiten: die Gesamtzeit im Vergleich zum Vormonat, ein Kalender der Tage, an denen du gespielt hast, deine Lieblingsspiele, -konsolen und -genres und ob du eher Frühaufsteher oder Nachteule bist – auf Wunsch als ein Bild zum Teilen gespeichert. Dazu hat jedes Spiel seinen eigenen Verlauf über 30 Tage. Mehr unter [Spielen](#spielen).
- **Ein Ort für alles, was einen Blick braucht.** Die Problemübersicht sammelt Dateien, die er nicht erkennen konnte, Konsolen ohne Emulator, Spiele ohne Cover und doppelte Spiele, und das meiste lässt sich dort gleich beheben. Mehr unter [Nützliche Werkzeuge](#nützliche-werkzeuge).
- **Die Daten jedes Frontends: genutzt und in Ruhe gelassen.** Er liest Metadaten und Bilder von Pegasus und ES-DE nebeneinander, legt seine eigenen Ergänzungen in einem eigenen Ordner `DuoLauncher` ab und schreibt nie in die Dateien eines anderen Frontends – so können sich alle eine Speicherkarte teilen. Mehr unter [Woher Namen, Bilder und Details kommen](#woher-namen-bilder-und-details-kommen).
- **Fünf Oberflächen in einem Launcher.** *Duo Launcher 1* ist die bunte Ordnerwand, mit der alles angefangen hat. *Duo Launcher 2* blättert durch große Kacheln unter einer Reihe runder Werkzeug-Knöpfe, während der obere Bildschirm die Konsole, deine zuletzt gespielten Spiele und ein paar Vorschläge über langsam fließenden Wellen zeigt. *Duo Launcher 3* ist aus Milchglas: eine Startseite wie auf einem Tablet, mit einem Dock auf dem unteren Bildschirm und Widgets auf dem oberen. Der *PSP-Stil* reiht die Konsolen nebeneinander auf und hängt ihre Spiele darunter, alles über einem schimmernden Lichtband, und lässt das Video eines Spiels in diesen Hintergrund überblenden, das Logo darunter. Die *Handheld-Startseite* ist schlicht und weiß wie das Startmenü eines Handhelds: nur das gewählte Cover oder die Konsole in der Mitte des oberen Bildschirms, dahinter langsame S-förmige Wellen. Wechseln kannst du jederzeit unter „Einstellungen“ → „Aussehen und Ton“ → „Oberflächen-Stil“ – deine Ordner, Spiele und Einstellungen bleiben, wie sie sind. Mehr unter [Optik und Bedienung](#optik-und-bedienung).
- **Nach deinem Geschmack, bis ins Detail.** Fünf Oberflächen-Stile, Farbdesigns mit eigener Tönung und Tiefe, Design-Pakete zum Teilen (eins in Pixel-Art ist schon dabei), heller und dunkler Modus, ein eigenes Bild und eine eigene Farbe für jede Kachel, Schriftgröße, Rand um die Cover, Regeln zum Aufräumen von Namen, deine eigene Reihenfolge der Spiele, der Speicherort seiner Daten und Duo Lite, das jedem Bildschirm Arbeit abnimmt. Deine ganze Einrichtung lässt sich als eine Datei exportieren und an Freunde weitergeben – ohne deine Schlüssel und ohne deinen Spielverlauf. Mehr unter [Optik und Bedienung](#optik-und-bedienung) und [Designs](#designs).
- **Nach Reihen sortiert, nicht nur nach Konsolen.** Ys, Castlevania, Super Robot Wars … jedes Spiel landet bei den übrigen Teilen seiner Reihe und in einem von 14 Genres – über die eingebaute Spieletabelle oder per KI. Mehr unter [Genres und Reihen](#genres-und-reihen).

Und ein paar Grundgedanken, die sich durch alles ziehen:

- **Zwei Bildschirme, zwei Aufgaben.** Unten wird ausgewählt: große Ordner, ein Raster, eine Liste, Menüs. Oben wird geschaut: die Konsole vor ihrem eigenen gezeichneten Hintergrund, das Logo eines Spiels über seinem Cover, eine Videovorschau, deine bisherige Spielzeit, eine Notiz an dich selbst oder ein Gespräch mit der KI. Nichts muss sich den Platz mit etwas anderem teilen.
- **Das Gamepad hat Vorrang.** Jede Funktion geht ohne den Bildschirm anzufassen: eine Tastatur fürs Steuerkreuz, gehaltene Richtungen, die weiterscrollen, L / R zum Blättern, L halten für die Sprachsuche, R halten, um mit der KI zu reden. Touch geht auch, ist aber nie nötig.

### Neben anderen Frontends

| | Duo Launcher | Andere Frontends |
|---|:-:|:-:|
| Cheats heruntergeladen, ausgewählt, übersetzt und für jeden Emulator eingerichtet | ✅ | selten |
| Eingebaute KI, die deine Bibliothek kennt | ✅ | selten |
| Einrichtung vom Handy aus über WLAN, per QR-Code | ✅ | selten |
| Ganze Bibliothek im Browser, in drei Stilen, bearbeitbar | ✅ | selten |
| Spielberichte für Monat und Jahr, als Bild gespeichert | ✅ | selten |
| Problemübersicht | ✅ | selten |
| Daten von Pegasus und ES-DE nebeneinander gelesen | ✅ | selten |
| Nach Reihen gruppiert | ✅ | selten |
| Nach Genres gruppiert | ✅ | häufig |
| Spieleliste und Grafiken auf zwei Bildschirmen | ✅ | häufig |
| Spielzeit und RetroAchievements | ✅ | häufig |

Ein grobes Bild davon, was andere Frontends im November 2026 boten. Viele von ihnen sind hervorragend in dem, worauf sie sich konzentrieren; Duo Launcher steckt seine Mühe einfach in die Punkte oben. Ist hier etwas veraltet, sag bitte im [Issue-Tracker](https://github.com/GenKnot/DuoLauncher/issues) Bescheid.

Vorschläge und Fehlerberichte sind im [Issue-Tracker](https://github.com/GenKnot/DuoLauncher/issues) willkommen.

## Das Wichtigste im Überblick

- **Cheats, sofort nutzbar** – Tausende Cheats für 3DS, NDS, PSP, GBA und jedes RetroArch-System, vom Handheld selbst oder, wenn ein Spiel keine hat, aus den großen Cheat-Datenbanken (Sharkive und MegaNTR für 3DS, libretro, SuperFW für GBA, CWCheat für PSP) geladen, wobei du nur die anhakst, die du willst. Die Namen werden mit einem Tippen in deine Sprache übersetzt, jeder Cheat lässt sich bearbeiten, und alles landet direkt in den Cheat-Dateien des Emulators, damit es ab dem Spielstart wirkt.
- **Ein KI-Begleiter** – halte überall R gedrückt und sprich: Er empfiehlt Spiele aus deiner eigenen Bibliothek, erklärt, wie du an einer Stelle weiterkommst, erzählt dir etwas über eine Geschichte oder plaudert einfach. Die Antworten können vorgelesen werden.
- **Duo Library im Browser** – die ganze Bibliothek auf Computer oder Handy in drei Stilen (Duo, Shop, Museum); Namen, Genres, Status, Bewertungen, Notizen und Bilder bearbeitest du direkt dort, gespeichert wird auf dem Handheld.
- **Zwei Bildschirme, ein Launcher** – unten auswählen, oben Logos, Cover, Videovorschauen, Spielzeit und Beschreibungen sehen.
- **Fünf Oberflächen-Stile** – Duo Launcher 1 (bunte Ordner), Duo Launcher 2 (große Kacheln, eine Bühne für die Konsole auf dem oberen Bildschirm, fließende Wellen), Duo Launcher 3 (Milchglas, ein Dock und Widgets auf dem oberen Bildschirm), PSP-Stil (Konsolen in einer Reihe, Spiele darunter) und Handheld-Startseite (weiße Karten, ein einziges Cover in der Mitte, langsame S-Wellen). Eine Einstellung, und dieselbe Bibliothek sieht völlig anders aus.
- **Alle Emulatoren an einem Ort** – 3DS, NDS, GBA, GB/GBC, NES, SNES, N64, GameCube, Wii, Mega Drive, PS1, PS2, PSP, PS Vita und Switch, dazu über 30 ältere Konsolen und Plattformen (von Master System bis Dreamcast, PC Engine, Neo Geo, WonderSwan, Atari, DOS, PICO-8, J2ME, EasyRPG, PS3, Xbox, Xbox 360, Wii U, Symbian, MSX, OpenBOR, PC-98, Amiga, C64, ScummVM …), Arcade aufgeteilt in Ordner für Lightgun, Shoot 'em up, Street Fighter, Metal Slug und King of Fighters, der Emulator wahlweise pro Konsole oder pro Spiel. Spiele mit mehreren Discs erscheinen als ein Eintrag.
- **Schon sortiert** – jedes Spiel landet in einem von 14 Genres und in seiner Reihe (Ys, Castlevania, Super Robot Wars …). Die Startseite zeigt deine Bibliothek nach Konsole, Genre oder Reihe, und intelligente Ordner halten „Neu hinzugefügt“, „Spiele ich“, „Möchte ich spielen“, „Durchgespielt“ und „Am besten bewertet“ von selbst aktuell.
- **Nicht nur für den Duo** – er läuft auch auf anderen Android-Handhelds mit zwei Bildschirmen wie dem AYN Thor, dem Anbernic RG DS und dem RG DDS. Der untere Bildschirm skaliert mit seiner Breite, sodass auch ein quadratischerer oder schmalerer Bildschirm passt; ist der obere Bildschirm höher als 16:9 (beim RG DS 4:3), erscheinen Bilder und Texte größer und mittig, statt sich oben zu drängen. Kommen die beiden Bildschirme falsch herum hoch, rückt „Bildschirme tauschen“ das gerade, und Spiele für einen Bildschirm starten auf dem, den du willst.
- **Ergänzt, was fehlt** – echte Cover aus den libretro-Thumbnail-Sammlungen, offizielle englische Titel und von der KI gezeichnete Cover, Logos und Hintergründe im Stil des Launchers. Ein Tippen ergänzt alles, was einem einzelnen Spiel fehlt; jede Online-Sammlung lässt sich abschalten, und wo GitHub langsam oder gesperrt ist, können Downloads über den jsDelivr-Spiegel laufen.
- **Gemacht für einen Handheld** – OLED-schonender Bildschirmschoner, WLAN-Übertragung aus dem Browser, Sicherung der Spielstände, Spielstatistik mit Monats- und Jahresberichten, RetroAchievements-Fortschritt, eine Speicherübersicht und eine Startseite, die in einer Sekunde da ist.
- **Ganz nach deinem Geschmack** – fünf Oberflächen-Stile, Farbdesigns und Design-Pakete, heller und dunkler Modus, Schriftgröße, Rand um die Cover, eine Einstellungsseite wie bei einer Konsole und Konfigurationen, die du exportieren und teilen kannst. 11 Sprachen für die Oberfläche.

## Screenshots

<p align="center"><img src="docs/screenshots/light-dark.png" alt="Light and dark mode"></p>

### Oberflächen-Stile

<table>
  <tr>
    <th>Duo Launcher 2</th>
    <th>Duo Launcher 2 im dunklen Modus</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style2.png" alt="Duo Launcher 2"></td>
    <td><img src="docs/screenshots/zh_style2_dark.png" alt="Duo Launcher 2 im dunklen Modus"></td>
  </tr>
  <tr>
    <th>Duo Launcher 2: ein Spiel</th>
    <th>Einstellungen → Oberflächen-Stil</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style2_game.png" alt="Duo Launcher 2: ein Spiel"></td>
    <td><img src="docs/screenshots/zh_style_settings.png" alt="Einstellungen → Oberflächen-Stil"></td>
  </tr>
  <tr>
    <th>PSP-Stil</th>
    <th>PSP-Stil: ein Spiel</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style_psp.png" alt="PSP-Stil"></td>
    <td><img src="docs/screenshots/zh_style_psp_game.png" alt="PSP-Stil: ein Spiel"></td>
  </tr>
</table>

### Duo Library

Öffne sie auf einem Computer oder Handy im selben WLAN. Drei Stile, dieselbe Bibliothek: der Stil des Handhelds, ein dunkler Shop und ein Museum. Mehr unter [Duo Library](#duo-library-deine-spiele-im-browser).

<table>
  <tr>
    <th>Stil „Duo“: die Konsole vor ihrem eigenen Hintergrund</th>
    <th>Stil „Shop“: dunkel, große Cover, erfasste Spielzeit</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_duo.png" alt="Stil „Duo“: die Konsole vor ihrem eigenen Hintergrund"></td>
    <td><img src="docs/screenshots/zh_web_store.png" alt="Stil „Shop“: dunkel, große Cover, erfasste Spielzeit"></td>
  </tr>
  <tr>
    <th>Stil „Museum“: deine meistgespielten Spiele auf Sockeln</th>
    <th>Ein Saal pro Konsole, gerahmte Cover und Schildchen</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_museum.png" alt="Stil „Museum“: deine meistgespielten Spiele auf Sockeln"></td>
    <td><img src="docs/screenshots/zh_web_hall.png" alt="Ein Saal pro Konsole, gerahmte Cover und Schildchen"></td>
  </tr>
  <tr>
    <th>Jedes Spiel: Details, Bearbeiten, Bilder austauschen</th>
    <th>Auf dem Handy</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_detail.png" alt="Jedes Spiel: Details, Bearbeiten, Bilder austauschen"></td>
    <td><img src="docs/screenshots/zh_web_phone.png" alt="Auf dem Handy"></td>
  </tr>
</table>

### Spielberichte für Monat und Jahr

<table>
  <tr>
    <th>Der Monat auf einen Blick, mit deinem Lieblingsspiel</th>
    <th>Jeder Tag des Monats</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_report.png" alt="Der Monat auf einen Blick, mit deinem Lieblingsspiel"></td>
    <td><img src="docs/screenshots/zh_report_days.png" alt="Jeder Tag des Monats"></td>
  </tr>
  <tr>
    <th>Konsolen und Genres</th>
    <th>Wie du spielst: Frühaufsteher oder Nachteule</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_report_consoles.png" alt="Konsolen und Genres"></td>
    <td><img src="docs/screenshots/zh_report_habits.png" alt="Wie du spielst: Frühaufsteher oder Nachteule"></td>
  </tr>
  <tr>
    <th colspan="2">Als ein Bild gespeichert, fertig zum Teilen</th>
  </tr>
  <tr>
    <td colspan="2" align="center"><img src="docs/screenshots/zh_report_share.jpg" width="38%" alt="Als ein Bild gespeichert, fertig zum Teilen"></td>
  </tr>
</table>

### Cheats, vom Download bis zum ersten Bild

<table>
  <tr>
    <th>Cheats vor dem Import auswählen, Namen schon übersetzt</th>
    <th>3DS-Cheats, mit einem Tippen übersetzt</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheat_pick.png" alt="Choosing cheats"></td>
    <td><img src="docs/screenshots/zh_cheats.png" alt="3DS cheats"></td>
  </tr>
  <tr>
    <th>NDS-Cheats für DraStic, chinesische Datenbank</th>
    <th>RetroArch-Cheats (GBA)</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheats_nds.png" alt="NDS cheats"></td>
    <td><img src="docs/screenshots/zh_cheats_gba.png" alt="GBA cheats"></td>
  </tr>
  <tr>
    <th>Bearbeiten, hinzufügen, herunterladen</th>
    <th>Einen Cheat umbenennen oder löschen</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheat_menu.png" alt="Cheat menu"></td>
    <td><img src="docs/screenshots/zh_cheat_edit.png" alt="Edit a cheat"></td>
  </tr>
</table>

### Spielverlauf, Problemübersicht, WLAN und deine Daten

<table>
  <tr>
    <th>Die letzten 30 Tage eines Spiels, wie oft gespielt, längste Sitzung</th>
    <th>Problemübersicht: alles, was einen Blick braucht</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_play_history.png" alt="Die letzten 30 Tage eines Spiels, wie oft gespielt, längste Sitzung"></td>
    <td><img src="docs/screenshots/zh_problems.png" alt="Problemübersicht: alles, was einen Blick braucht"></td>
  </tr>
  <tr>
    <th>WLAN: den Code mit dem Handy scannen</th>
    <th>Wo die Daten des Launchers liegen, mit automatischer Kopie</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_wifi_qr.png" alt="WLAN: den Code mit dem Handy scannen"></td>
    <td><img src="docs/screenshots/zh_data_home.png" alt="Wo die Daten des Launchers liegen, mit automatischer Kopie"></td>
  </tr>
</table>

### Mehr

<table>
  <tr>
    <th>Einstellungen im 3DS-Stil</th>
    <th>Einstellungen im dunklen Modus</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_settings.png" alt="Einstellungen im 3DS-Stil"></td>
    <td><img src="docs/screenshots/en_settings_dark.png" alt="Einstellungen im dunklen Modus"></td>
  </tr>
  <tr>
    <th>KI-Nutzung und Kosten</th>
    <th>Konfiguration exportieren und importieren</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_ai_usage.png" alt="KI-Nutzung und Kosten"></td>
    <td><img src="docs/screenshots/en_config.png" alt="Konfiguration exportieren und importieren"></td>
  </tr>
  <tr>
    <th colspan="2">Handgezeichnete Hintergründe für den dunklen Modus</th>
  </tr>
  <tr>
    <td colspan="2" align="center"><img src="docs/screenshots/en_dark_home.png" width="50%" alt="Handgezeichnete Hintergründe für den dunklen Modus"></td>
  </tr>
  <tr>
    <th>Startseite nach Genre, mit Genre-Symbolen im Knetlook</th>
    <th>Startseite nach Reihe</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_genres.png" alt="Home by genre, with clay genre icons"></td>
    <td><img src="docs/screenshots/zh_series.png" alt="Home by series"></td>
  </tr>
  <tr>
    <th>Genre und Reihe auf der Spielseite</th>
    <th>Notiz, KI fragen, Status, So wird gespielt, Spielstände</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_game_series.png" alt="Genre and series on the game page"></td>
    <td><img src="docs/screenshots/zh_game_menu.png" alt="Note, Ask AI, status, how to play, saves"></td>
  </tr>
  <tr>
    <th>Gamepad-Tastatur; englische Titel werden auch gefunden</th>
    <th>Die KI fragen, was man spielen soll</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_keyboard.png" alt="Gamepad keyboard; English titles match too"></td>
    <td><img src="docs/screenshots/zh_ai_chat.png" alt="Ask the AI what to play"></td>
  </tr>
  <tr>
    <th>KI-Werkzeuge: Reihen, Empfehlungen, Speicher, Pausen-Erinnerung</th>
    <th>Speicher: Größe pro Konsole, große ungespielte Spiele</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_tools_ai.png" alt="AI tools: series, picks, storage, break reminder"></td>
    <td><img src="docs/screenshots/zh_storage.png" alt="Storage: size per console, unplayed big games"></td>
  </tr>
  <tr>
    <th>Spielseite mit Videovorschau</th>
    <th>Logo, Cover oder Video, pro Spiel</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_game.png" alt="Game page"></td>
    <td><img src="docs/screenshots/en_menu.png" alt="Game menu"></td>
  </tr>
  <tr>
    <th>Listenansicht</th>
    <th>Spielstatistik</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_list.png" alt="List view"></td>
    <td><img src="docs/screenshots/en_stats.png" alt="Play statistics"></td>
  </tr>
  <tr>
    <th>Farbdesigns</th>
    <th>Die Designfarben färben auch die Hintergründe</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_themes.png" alt="Theme menu"></td>
    <td><img src="docs/screenshots/en_pink.png" alt="Pink theme"></td>
  </tr>
  <tr>
    <th>Dunkler Modus</th>
    <th>Dunkler Modus</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_d3ds.png" alt="Dark mode, 3DS"></td>
    <td><img src="docs/screenshots/en_dstats.png" alt="Dark mode, statistics"></td>
  </tr>
  <tr>
    <th>WLAN-Übertragung</th>
    <th>Werkzeuge zum Aufräumen</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_wifi.png" alt="Wi-Fi transfer"></td>
    <td><img src="docs/screenshots/en_tools.png" alt="Tools"></td>
  </tr>
  <tr>
    <th>GameCube, mit Dolphin</th>
    <th>A halten, um einen Ordner zu verschieben</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_gamecube.png" alt="GameCube"></td>
    <td><img src="docs/screenshots/zh_move.png" alt="Moving a folder"></td>
  </tr>
  <tr>
    <th>Spieldetails: Größe, Discs, Screenshots</th>
    <th>Alle Cheats auf einmal übersetzen</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_details.png" alt="Game details"></td>
    <td><img src="docs/screenshots/zh_tools.png" alt="Tools"></td>
  </tr>
  <tr>
    <th>Bildschirmschoner (OLED-schonend)</th>
    <th>11 Sprachen</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_saver.png" alt="Screensaver"></td>
    <td><img src="docs/screenshots/en_lang.png" alt="Languages"></td>
  </tr>
</table>

## Erste Schritte

1. **Installiere die APK** von der [Releases-Seite](https://github.com/GenKnot/DuoLauncher/releases/latest) und öffne sie.
2. **Folge dem Willkommens-Rundgang.** Beim ersten Start führt dich ein kurzer Rundgang Seite für Seite durch die Einrichtung:
   - **„Deine früheren Einstellungen und dein Verlauf wurden gefunden“** – kommt als Erstes, und nur dann, wenn die automatische Kopie des Launchers auf einem Speicher liegt (nach einer Neuinstallation oder auf einem neuen Handheld mit derselben Karte). „Zurückholen“ lässt dich wie bei „Konfiguration importieren“ auswählen, welche Teile zurückkommen; „Neu anfangen“ macht ganz normal mit dem Rundgang weiter. Siehe [Einstellungen und Teilen](#einstellungen-und-teilen).
   - **Sprache.**
   - **Berechtigungen**, alle auf einer Seite: Dateizugriff (damit deine Spiele gefunden werden), Nutzungsdatenzugriff (damit als Spielzeit nur die Zeit zählt, in der ein Spiel wirklich auf dem Bildschirm ist) und die Rolle als Startbildschirm, als „optional“ markiert. Diese Seite findest du auch unter „Einstellungen“ → „System“ → „Berechtigungen“.
   - **Was gefunden wurde** – wie viele Konsolen und Spiele der Scan entdeckt hat und wo er gesucht hat: im Ordner `Roms` ganz oben auf jedem Speicher und in allen Ordnern, die du hinzugefügt hast. Läuft der Scan noch, steht das auf der Seite, und sie füllt sich, sobald er fertig ist. Eine Tür führt zur [Problemübersicht](#nützliche-werkzeuge) für alles, was er nicht zuordnen konnte.
   - **KI (optional)** – was die KI-Funktionen tun, und dass du den Dienst, den du wählst, für das bezahlst, was du nutzt. Danach *Schlüssel am Handy eingeben (WLAN)*, *Am Handheld einrichten* oder *Später*.
   - **Die Tasten** – was jede einzelne tut, auf einer Seite.

   Jede Seite hat *Rundgang überspringen*, und B geht eine Seite zurück. „Einstellungen“ → „System“ → „Willkommens-Rundgang erneut zeigen“ spielt ihn noch einmal ab.
   *Warum:* Die ersten Minuten entscheiden, ob der Launcher Sinn ergibt, und dafür sollte niemand erst diese Seite lesen müssen. Gleich zu sehen, wie viele Spiele gefunden wurden, beantwortet außerdem die erste Frage, die sich jeder stellt („Hat er meine Spiele gefunden?“). Wer schon weiß, was er tut, kann den Rundgang auf jeder Seite überspringen.
3. **Lass ihn deine Spiele finden.** Jeder Ordner `Roms` im internen Speicher oder auf einer SD-Karte wird von selbst erkannt. Weitere Ordner fügst du unter „Einstellungen“ → „Start und Bibliothek“ → „Spielordner“ hinzu. Die Konsolen werden an den Ordnernamen (`gba`, `Nintendo DS`, `psx` …) und an den Dateiendungen erkannt.
4. **Wähle Emulatoren**, wo du etwas anderes als den Standard willst: Drücke Y auf einem Konsolenordner für die ganze Konsole oder auf einem Spiel nur für dieses Spiel. Angeboten werden nur Emulatoren, die auch installiert sind.
5. **Optional: Trag einen KI-Schlüssel ein** unter „Einstellungen“ → „KI und Sprache“ → „KI-Dienste und Schlüssel“ – direkt auf dem Handheld oder bequemer vom Computer oder Handy aus übers WLAN („Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „WLAN-Übertragung“ oder „Am Computer oder Handy eingeben“ im selben Menü). Alles außer den KI-Funktionen funktioniert auch ohne.
6. **Optional: Mach ihn zu deinem Startbildschirm** („Einstellungen“ → „System“ → „Als Startbildschirm festlegen“), dann startet er zusammen mit dem Handheld. Die Kachel „Android-Startbildschirm“ führt immer zurück zum Startbildschirm des Systems.

## Die Grundlagen

**Die Startseite** (unterer Bildschirm) enthält deine Konsolenordner und ein paar eingebaute Kacheln: „Weiterspielen“ (direkt zurück ins zuletzt gespielte Spiel), „Zuletzt gespielt“, „Favoriten“, „Neuer Ordner“, „Suchen“, „Spielstatistik“, „Speicher“, „Was spielen?“, „Einstellungen“ und „Android-Startbildschirm“. Mit SELECT schaltest du die Startseite zwischen Konsolen, Genres und Reihen um.

**Ein Ordner** zeigt seine Spiele als Raster aus Covern. X macht die Cover kleiner und verwandelt das Raster beim nächsten Mal in eine Liste mit Namen, Spielzeit und dem Zeitpunkt, an dem du zuletzt gespielt hast. SELECT sortiert („Standard“, „Name“, „Zuletzt gespielt“, „Meistgespielt“) und kann auf Veröffentlichungen in vereinfachtem Chinesisch, traditionellem Chinesisch oder Englisch filtern. L2 / R2 springen zum vorherigen oder nächsten Anfangsbuchstaben – chinesische Titel zählen dabei nach dem Anfangsbuchstaben ihres Pinyins. Unter „Einstellungen“ → „Aussehen und Ton“ → „Spieleraster“ legst du fest, wie viele Spiele in einer Reihe stehen (1 bis 12 oder die Liste), wie viele Reihen einen Bildschirm füllen (automatisch oder 3 bis 7) und ob unter jedem Bild der Spielname steht – in jedem Stil; die mit X gewählte Größe bleibt ebenfalls erhalten, und ist eine Größe eingestellt, die X nicht durchschaltet, macht X bei der nächstliegenden weiter. „Kacheln pro Zeile (Start)“ macht dasselbe für die Startseite: „Auto“ behält die Anordnung des Stils, und je weniger Kacheln in einer Zeile stehen, desto größer werden sie. *Warum:* Manche wollen große Cover, andere möglichst viele Spiele auf einem Bildschirm, und der Stil Duo Launcher 1 zeigte unter seinen Covern keine Namen. Spieler, die schlechter sehen, haben sich größere Kacheln auf der Startseite gewünscht.

**Der obere Bildschirm** folgt dem, was gerade ausgewählt ist: eine Konsole vor ihrem Hintergrund mit Spieleanzahl und Emulator; das Logo eines Spiels über seinem unscharfen Cover mit Konsole, Genre · Reihe, Emulator, Spielzeit und einer kurzen Beschreibung, nach einem Moment eine Videovorschau oder das Bild der Stelle, an der du aufgehört hast. Y → „Spielinfos“ → *Beschreibung* zeigt die ganze Beschreibung auf dem oberen Bildschirm; hoch/runter oder der Stick scrollen.

**Y** öffnet das Menü für das, was ausgewählt ist. Bei einem Spiel ist es kurz, und was man seltener braucht, liegt eine Tür weiter drinnen: Emulator, Favorit, zu einem Ordner hinzufügen / aus einem Ordner entfernen, Cheats ›, KI-Hilfe › (KI fragen, So wird gespielt), Spielinfos › (Details, Genre, Status und Wertung, Spielverlauf, Notiz, was der obere Bildschirm zeigt, KI-Bilder für dieses Spiel) und Mehr › (Spielstände, Als gesehen markieren, Ausblenden, Spieldatei löschen). Bei einem Konsolenordner: Standard-Emulator, Umbenennen, Ordner zusammenführen ›, Alle als gesehen markieren, Ausblenden. Bei einer eingebauten Kachel: Name, Farbe, Symbol und Hintergrund. Die ausgewählte Zeile erklärt sich unten im Menü in einer Zeile selbst.

*Warum:* Ein Menü mit fünfzehn Zeilen ist auf einem Handheld schwer zu überblicken. Die Türen halten die alltäglichen Zeilen vorne, und dank des einzeiligen Hinweises muss niemand raten, was eine Zeile tut, bevor er sie drückt.

**Spieldatei löschen** (Y → Mehr) fragt erst nach, mit der Größe und dem Hinweis, dass Spielstände erhalten bleiben; der Cursor steht zuerst auf „Abbrechen“, ein versehentlich schnelles doppeltes A löscht also nichts. Bei Spielen mit mehreren Discs gehen alle Dateien, und ein Spiel, das aus einer Liste der Problemübersicht (etwa „Doppelte Spiele“) gelöscht wird, fällt sofort aus dieser Liste heraus.

*Warum:* Doppelte und durchgespielte Spiele lassen sich ohne Computer wegräumen.

**Einmalige Tipps.** Sobald eine Funktion zum ersten Mal in Reichweite ist, erscheint auf dem unteren Bildschirm direkt über den Tastenhinweisen eine Zeile. Sie kommt nur einmal und verschwindet nach etwa neun Sekunden oder wenn du eine Taste drückst (nicht in den ersten zwei Sekunden oder so, damit sie nicht weg ist, bevor du sie lesen kannst; die Taste tut trotzdem, was sie soll). Bisher gibt es vier:

- auf der Startseite: A halten, um eine Kachel aufzunehmen und zu verschieben, Y für die Optionen dieser Kachel;
- zurück auf der Startseite, nachdem du einen Ordner verlassen hast: SELECT zeigt die Startseite nach Konsolen, Genres oder Reihen;
- auf einem Spiel in einem Konsolenordner, in der Sortierung „Standard“: A halten, um das Spiel dorthin zu schieben, wo du es haben willst, Y für Emulator, Cheats, Spielstände und mehr;
- im Ordner „Nicht erkannt“: A auf einer Datei, um anzugeben, für welche Konsole sie ist.

„Einstellungen“ → „System“ → „Tipps zu neuen Funktionen“ schaltet sie ab, und „Alle Tipps wieder zeigen“ holt die zurück, die du schon gesehen hast.
*Warum:* A halten zum Verschieben oder SELECT auf der Startseite übersieht man leicht und errät man kaum. Eine Zeile genau in dem Moment, in dem du sie brauchen kannst, merkt man sich besser als ein Handbuch, und einmal reicht: Ein Tipp, der immer wiederkommt, wird zu Rauschen.

**Neuerungen, einmal.** Wenn du eine neue Version zum ersten Mal öffnest, fragt der Launcher, ob du kurz sehen willst, was neu ist; die Liste hat eine Zeile pro Änderung, und die Zeile darunter sagt, wo du die gerade gewählte findest. „Überspringen“ oder B schließt sie, und für diese Version fragt er nicht noch einmal. „Einstellungen“ → „System“ → „Neuerungen nach Updates“ schaltet die Frage ab, und „Neu in dieser Version“ an derselben Stelle öffnet die Liste jederzeit wieder.

### Steuerung

| Taste | Funktion |
|---|---|
| Steuerkreuz / linker Stick | Bewegen; halten, um weiterzulaufen |
| Links / rechts, L / R in einer Liste oder einem Menü | Seitenweise blättern |
| A | Öffnen / spielen; A halten, um einen Ordner der Startseite oder ein Spiel in einem Konsolenordner aufzunehmen und zu verschieben; beim Verschieben nimmt X weitere Kacheln dazu, die mitwandern |
| B | Zurück |
| L / R | Auf der Startseite: eine Seite weiter (im PSP-Stil: die nächste Konsole). In einer Konsole: vorherige / nächste Konsole (in den Einstellungen: Kategorie); in einer Spieleliste können sie stattdessen blättern („Einstellungen“ → „Spielen“ → „Tasten“ → „L/R in einer Spieleliste“ → „Seite blättern“), dann wechseln L2 / R2 die Konsole |
| L halten | Sprachsuche |
| R halten | Mit der KI sprechen (beim Loslassen wird nie die Konsole gewechselt) |
| L2 / R2 | Auf der Startseite: erste / letzte Kachel. In einer Spieleliste: vorheriger / nächster Anfangsbuchstabe |
| X | Covergröße, danach Listenansicht |
| Y | Menü für das ausgewählte Spiel, den Ordner oder die Kachel |
| START | Einstellungen (von überall auf der Startseite, auch wenn die Kachel „Einstellungen“ ausgeblendet ist); in einer Spieleliste startet es das Spiel, öffnet sein Menü oder die Einstellungen, je nachdem, was unter „Einstellungen“ → „Spielen“ → „Tasten“ gewählt ist; in einem Menü wie A |
| SELECT | Auf der Startseite: Konsolen / Genres / Reihen; in einem Ordner: Sortierung und Sprachfilter |
| R3 | Suchen |
| In der Suchtastatur | A tippt, B löscht, X Leerzeichen, Y System-Tastatur, SELECT leert, START oder R3 fertig, L halten zum Sprechen |
| Im KI-Chat | R halten zum Sprechen, Y zum Tippen, X für ein neues Gespräch, SELECT für den Verlauf, L2 / R2 zum Zurückblättern, B zum Schließen; mit Steuerkreuz und A wählst du aus den Spielen darunter |

Alles geht auch per Touch: antippen zum Auswählen, noch mal antippen zum Öffnen, wischen zum Scrollen, und statt L, R, X, SELECT oder Suche tippst du einfach die Schaltflächen am oberen Rand an. A/B und X/Y lassen sich tauschen, je nachdem, ob du die Bestätigungstaste von Nintendo oder von Xbox gewohnt bist („Einstellungen“ → „Spielen“ → „Tasten“).

## Deine Bibliothek

- **Findet deine Spiele von selbst.** Interner Speicher und SD-Karten werden nach Ordnern namens `Roms` durchsucht; weitere fügst du unter „Einstellungen“ → „Start und Bibliothek“ → „Spielordner“ hinzu. Der letzte Scan wird zwischengespeichert, deshalb ist die Startseite in einer Sekunde da, und der nächste Scan läuft still im Hintergrund. Beim allerersten Scan oder nach dem Import einer Konfiguration gibt es noch nichts Zwischengespeichertes; dann zeigt der Ladebildschirm, welcher Ordner gerade gelesen wird und wie viele Spiele schon gefunden sind – so wirkt eine große Karte auf einem langsameren Handheld nie hängengeblieben.
- **Konsolen** – 3DS, NDS, GBA (inklusive der Ordner für GBA mit Rumble und GBA-Hacks), GBC, GB, NES, SNES, N64, GameCube, Wii, Mega Drive, PlayStation 1/2/3, PSP, PS Vita und Switch, dazu Grafiken für PS4, PS5, Xbox 360 und Xbox Series. Auch alle übrigen Konsolen aus dem Pegasus-G-Paket werden erkannt: Virtual Boy, Master System, Game Gear, 32X, Mega-CD, Saturn, Dreamcast, NAOMI, PC Engine samt CD-Variante, PC-FX, Neo Geo CD, Neo Geo Pocket Color, WonderSwan und WonderSwan Color, Pokémon Mini, Atari Lynx, Atari 2600, Game & Watch, 3DO, DOS und Arcade.
- **Mehrere Discs als ein Spiel.** `Disc A/B`, `Disc 1/2`, `CD1/CD2`, `(Disc 2 of 3)` im selben Ordner oder eine Pegasus-Liste `files:` werden zu einem einzigen Eintrag. RetroArch und DuckStation bekommen eine `.m3u`-Playlist der Discs, damit du im Spiel die Disc wechseln kannst.
- **Android-Spiele und Apps** – installierte Spiele bekommen automatisch einen eigenen Ordner; andere Apps (Video, Browser …) kannst du in einen Ordner „Apps“ aufnehmen. Viele Spiele, vor allem chinesische Ausgaben, geben sich nicht als Spiel zu erkennen und landeten bisher bei den Apps. *Android-Spiele automatisch erkennen* („Einstellungen“ → „Start und Bibliothek“, standardmäßig an) erkennt sie an ihrer Engine (Unity, Unreal, Cocos, Godot, SDL und andere) oder am Studio und legt sie zu den Android-Spielen. Liegt es daneben, korrigiert Y → *Zu Apps verschieben* oder *Zu Android-Spiele verschieben* das, und die Wahl bleibt gespeichert. Emulatoren und andere Frontends (Pegasus G, ES-DE, Daijishou …) landen von selbst in keinem der beiden Ordner, denn ihre Spiele sind ja schon hier; unter Einstellungen → Start und Bibliothek → Angezeigte Apps wählen stehen sie aber auch, falls du einen davon trotzdem aus dem Launcher öffnen willst.
- **Verknüpfungen** – Spiele ohne eigene Datei (Steam- und Windows-Spiele in Winlator, per DroidDeck oder Moonlight gestreamte PC-Spiele, eine Webseite) lassen sich als Verknüpfung hinzufügen und sammeln sich im Ordner Verknüpfungen. Die Kachel *Neu* (*Neue Verknüpfung*), die Kachel *Verknüpfung hinzufügen* im Ordner oder „Einstellungen“ → „Start und Bibliothek“ → *Verknüpfung aus einer App hinzufügen* listen die Apps, die eine anlegen können. Ist Duo Launcher die Standard-Startseite, landet auch *Zum Startbildschirm hinzufügen* aus diesen Apps hier. Y → *Diese Verknüpfung entfernen* löscht eine. *Warum:* Diese Spiele ließen sich bisher nur aus ihrer eigenen App starten; jetzt stehen sie bei allem anderen.
- **Spiele auf der Startseite** – Y → *Auf die Startseite legen* setzt eine Kachel neben die Konsolen, die das Spiel sofort startet (in der Ansicht nach Konsolen). Mit gehaltenem A lässt sie sich verschieben; das Spiel bleibt auch in seiner Konsole.
- **Arbeitet mit dem, was du schon hast.** Er liest Pegasus-`metadata.pegasus.txt`, `gamelist.xml` und `downloaded_media` von ES-DE / EmulationStation, RetroArch-Thumbnails sowie Ordner `media/`, `covers/` und `images/` neben den Spielen. An deren Dateien wird nichts verändert; die eigenen Ergänzungen des Launchers kommen in seinen eigenen Ordner `DuoLauncher` (siehe [Deine eigenen Spielinfos](#deine-eigenen-spielinfos)).
- **Bemerkt neue Spiele.** Kopiere Spiele auf die Karte, und der nächste Scan findet sie; sie tragen eine Woche lang (oder bis du sie spielst) ein NEU-Abzeichen, und du wirst gefragt, ob sie in Genres und Reihen einsortiert werden sollen. Diese Frage lässt sich abschalten. Y → „Als gesehen markieren“ nimmt das Abzeichen von einem Spiel; „Alle als gesehen markieren“ (Y auf einer Konsole oder einem Ordner, oder „Einstellungen“ → „Start und Bibliothek“) von vielen auf einmal, und der Schalter „NEW-Markierung“ dort schaltet es ganz ab.
- **Ordner zusammenführen.** Zwei Ordner derselben Konsole von verschiedenen Orten (etwa zwei PS1-Ordner) lassen sich als einer anzeigen: Y → „Ordner zusammenführen“ auf einer Konsole. Jedes Spiel behält seinen eigenen Emulator, Ordner mit demselben Namen werden von selbst zusammengeführt, und „… abtrennen“ macht es wieder rückgängig.
- **Eigene Ordner.** Die Kachel „Neuer Ordner“ legt einen Ordner mit eigenem Namen, eigener Farbe, eigenem Symbol und Hintergrund an. Mit Y fügst du ihm beliebige Spiele oder Apps hinzu, mit Y → „Aus diesem Ordner entfernen“ nimmst du sie wieder heraus.
- **Intelligente Ordner** füllen sich selbst: „Neu hinzugefügt“ (die letzten 30 Tage), „Noch nicht gespielt“, „Meistgespielt“, „Spiele ich“, „Möchte ich spielen“, „Durchgespielt“ und „Am besten bewertet“. Y auf einem davon zeigt seine Regel.
- **Weiterspielen und Favoriten.** Die erste Kachel der Startseite bringt dich direkt zurück ins letzte Spiel. Markiere Spiele mit Y → „Zu Favoriten“, um sie im Ordner „Favoriten“ zu sammeln.
- **Blende aus, was du nicht spielst** – einen Konsolenordner oder ein einzelnes Spiel bzw. eine App (Y → „Dieses Spiel ausblenden“); zurückholen kannst du sie unter „Einstellungen“ → „Start und Bibliothek“.
- **Räum die Spielnamen auf.** Namen, die direkt aus ROM-Dateien stammen, sehen oft so aus: `0153 - Legend of Zelda, The - The Minish Cap (USA) [!]`. „Einstellungen“ → „Start und Bibliothek“ → „Spielnamen aufräumen“ hat sechs Schalter, die anfangs alle aus sind: „Region und Sprachen weglassen“, „Versions- und Dump-Marken weglassen“, „Nummer am Anfang weglassen“, „Unterstriche und Punkte werden Leerzeichen“, „‚Zelda, The‘ wird ‚The Zelda‘“ und „Alles in Klammern weglassen“. Neben jedem Schalter zeigt ein Beispiel aus deiner eigenen Bibliothek den Namen vorher und nachher, und „Alle Änderungen ansehen“ listet jedes Spiel auf, das umbenannt würde. *Warum:* Nur der Name auf dem Bildschirm ändert sich. Die Dateien auf der Karte bleiben genau so, wie sie sind, Emulatoren, Spielstände und andere Frontends bekommen davon also nichts mit. Titel aus Pegasus, ES-DE oder deinen eigenen Änderungen bleiben unangetastet, denn die hat schon jemand bewusst gewählt. Markierungen, die Spiele voneinander unterscheiden, etwa `(Beta)` oder `(Hack)`, bleiben erhalten, solange du den Klammer-Schalter nicht einschaltest.
- **Chinesische Dateinamen werden erkannt.** Viele Pakete benennen ihre ROMs auf Chinesisch (`逆转裁判2.gba`), was keine Cover-Datenbank versteht. Der Launcher schlägt solche Namen in [rom-name-cn](https://github.com/yingw/rom-name-cn) nach, einer Liste von rund 32.000 chinesischen Spielnamen von Yin Guo Wei, findet den englischen Titel, unter dem das Spiel erschien, und trägt ihn als Originalnamen ein; das Cover wird dann online gefunden, ohne die KI zu fragen. Ist die Oberfläche auf vereinfachtem Chinesisch, zeigen auch Arcade-Spiele ihren chinesischen Namen (`kof98` → 拳皇98). Gefüllt werden nur leere englische Titel und Namen, die noch dem Dateinamen entsprechen; abschalten unter Einstellungen → Startseite und Bibliothek → Spielnamen aufräumen → Liste chinesischer Spielnamen. Warum: In einem üblichen Paket wird so etwa ein Drittel der chinesischen Dateinamen erkannt – offline und sofort.
- **Bring Spiele in deine eigene Reihenfolge.** In einem Konsolenordner hältst du A auf einem Spiel (oder tippst lange darauf), um es aufzunehmen, schiebst es mit dem Steuerkreuz an seinen Platz und lässt los, um es abzulegen. Die Reihenfolge wird für diese Konsole gespeichert, übersteht neue Scans und gehört zur vollständigen Sicherung. Später hinzugefügte Spiele landen an ihrem gewohnten Platz. Y auf der Konsole → „Ursprüngliche Reihenfolge“ macht alles rückgängig. Verschieben geht nur in der Sortierung „Standard“ und ohne Sprachfilter, denn bei einer Sortierung nach Name oder Spielzeit hätte deine Reihenfolge keine Bedeutung. *Warum:* Die Spiele, die du gerade spielst, oder eine Reihe, geordnet nach Erscheinungsdatum, gehören zusammen nach oben – und das kann keine automatische Sortierung wissen.
- **Dein Katalog.** Nach jedem Scan wird die ganze Bibliothek in `DuoLauncher/catalog.tsv` geschrieben (Konsole, Datei, Titel, englischer Titel, Genre, Reihe, Spielzeit, Status, Wertung) – für Tabellenkalkulationen, andere Werkzeuge oder die KI.

### Genres und Reihen

Zweitausend Spiele nur nach Konsole durchzublättern wird schnell mühsam, deshalb bekommt jedes Spiel zusätzlich eines von 14 Genres (Rollenspiel, Action, Adventure, Jump 'n' Run, Taktik, Strategie, Shooter, Puzzle, Rennspiel, Sport, Kampfspiel, Simulation, Party & Musik, Sonstige) und seine Reihe.

- **Zuerst das eingebaute Wissen.** Eine Tabelle im Launcher (`assets/gamedb.tsv`, 3.860 Dateinamen, die alle Spiele der Pegasus-G-Paketlisten für diese Konsolen abdecken – mit dem `.iso`- und dem `.cso`-Namen, wo ein Paket beide hat) kennt Genre, Reihe und offiziellen englischen Titel gängiger ROM-Sets schon anhand von Konsole und Dateiname. Für Spiele, die sie kennt, braucht es weder KI noch Internet.
- **KI für den Rest.** „Einstellungen“ → „KI und Sprache“ → „Bibliothek von der KI aufräumen lassen“ → „KI: nach Genre ordnen“ / „KI: Spielreihen finden“ ordnet die übrigen Spiele ein. Die Ergebnisse werden in `DuoLauncher/<console>/genres.txt` und `series.txt` auf der Karte gespeichert – das passiert also nur einmal und übersteht auch eine Neuinstallation. Genres, die Pegasus oder ES-DE schon eingetragen haben („Action RPG“, „角色扮演“ …), werden auf die 14 Genres abgebildet.
- **Von Hand** – Y → „Genre“ bei jedem Spiel.
- **Auf dem Bildschirm.** Der obere Bildschirm zeigt Genre · Reihe eines Spiels, und SELECT auf der Startseite macht aus den Ordnern Genres oder Reihen. Die Namen der Reihen folgen der Sprache der Oberfläche.

### Suche

R3, die Kachel „Suchen“ oder die Suchschaltfläche öffnet oben eine Tastatur, die fürs Steuerkreuz gemacht ist, darüber deine letzten Suchen und eine Reihe Genre-Chips; die Treffer füllen schon beim Tippen den unteren Bildschirm. Chinesische Titel passen auf ihr Pinyin, dessen Anfangsbuchstaben und den Anfang jeder Silbe (`kdyg`, `mlao` → 马里奥), und jedes Spiel passt außerdem auf seinen offiziellen englischen Titel, sodass `zelda` auch 塞尔达传说 findet. Öffnest du die Suche aus einer Konsole heraus, sucht sie nur in dieser Konsole; die Schaltfläche „Alle Plattformen“ erweitert sie. Halte L, um einen Namen zu sagen, statt ihn zu tippen.

### Bilder, die sich selbst ergänzen

- **Echte Cover** – „Einstellungen“ → „Aufräumen“ → „Cover herunterladen“ (auch in der Problemübersicht unter „Spiele ohne Cover“) lädt Cover aus den libretro-Thumbnail-Sammlungen. NDS- und GBA-Spiele werden über den Spielcode im ROM zugeordnet (auch gezippte ROMs, mit Titelbildschirmen), so finden auch übersetzte und umbenannte Dateien ihre Bilder; Spiele für PlayStation 1/2, PSP, N64, GameCube, Wii, 3DS, GB/GBC, NES, SNES und Mega Drive werden über ihren englischen Titel zugeordnet. „Ohne Cover“ heißt überall dasselbe: Dem Spiel fehlt das Box-Cover (ein Logo oder Hintergrund allein zählt nicht), deshalb zeigen die Problemübersicht, „Cover herunterladen“ und das Menü für KI-Bilder dieselbe Zahl.
- **Symbole direkt aus den ROMs** – NDS-Banner-Symbole und 3DS-SMDH-Symbole; installierte 3DS-Titel zeigen ihren Namen in der Sprache der Oberfläche. „Einstellungen“ → „Aussehen und Ton“ → „NDS-/3DS-Kacheln“ legt fest, was diese Kacheln zeigen: das Symbol aus dem Spiel (Standard) oder das Cover, für Sammlungen, die ihre Cover schon mitbringen.
- **Cover, die zusammenpassen** – die Cover füllen ihre Kacheln oder sitzen alle mit demselben kleinen, mittleren oder großen Rand („Einstellungen“ → „Aussehen und Ton“ → „Rand um Cover“); weiße Rahmen, die fest im Coverbild stecken, werden abgeschnitten. „Einstellungen“ → „Aussehen und Ton“ → „Cover-Anpassung“ bestimmt, was mit einem nicht quadratischen Cover passiert. „Automatisch“, der Standard, streckt fast quadratische Cover wie die NDS- und 3DS-Hüllen, damit der Konsolenstreifen am Rand ganz bleibt, und beschneidet die übrigen; „Ränder abschneiden“, „Strecken“ und „Ganzes Cover“ (das ganze Cover auf einer unscharfen Kopie seiner selbst) wenden eine Regel auf alle an.
- **KI-Bilder** – mit einem Bild-Schlüssel zeichnet die KI Cover, Hintergrund und Titel-Logo. Für ein Spiel: Y → „Spielinfos“ → „KI-Bilder für dieses Spiel“; dort steht bei jedem Bild, ob das Spiel schon eins hat, ein neues ersetzt das bisherige, und das Titel-Logo braucht den englischen Titel (den findet „KI: Spielnamen und Beschreibungen“). Für viele Spiele: „Einstellungen“ → „KI und Sprache“ → „Bibliothek von der KI aufräumen lassen“ → „KI: fehlende Spielbilder zeichnen“; dort steht bei jeder Bildart, wie vielen Spielen sie fehlt, die Konsolenliste beginnt mit „Alle Plattformen“, und zwei Konsolen mit demselben Namen zeigen ihren Ordnernamen (etwa ein Ordner mit GBA-Hacks). Siehe [KI](#ki).
- **Alles Fehlende ergänzen** (Y → „KI-Hilfe“ → „Alles Fehlende ergänzen“) – eine Checkliste für ein Spiel: Name und Beschreibung, Cover, Hintergrund und Logo, jeweils als vorhanden oder fehlend markiert. „Starten“ füllt die Lücken nacheinander und schreibt in jede Zeile, wie es gelaufen ist. Das Cover wird zuerst online gesucht und nur dann von der KI gezeichnet, wenn sich keins findet; was das Spiel schon hat, bleibt unangetastet. Ohne KI-Schlüssel wird nur das Online-Cover versucht, und die Liste sagt, welchen Schlüssel der Rest bräuchte.
  *Warum:* Eine Lücke bei einem Spiel hieß bisher: drei Menüs. Jetzt ist es eine Zeile, und Geld für die KI fließt nur in das, was das Internet nicht hergibt.
- **Cover laden, Schritt für Schritt** – „Cover herunterladen“ zeigt, bei welcher Konsole es gerade ist, wie viele Spiele es schon geprüft und wie viele Cover es gefunden hat, und lässt sich abbrechen. Am Ende listet das *Cover-Ergebnis* auf, was gefunden wurde, was es online nicht gibt und was schiefging. Für Spiele, die sich nicht zuordnen ließen, weil ihr englischer Titel unbekannt ist, gibt es noch eine Zeile: ihre englischen Namen per KI finden und dann noch einmal suchen.
- **Online-Quellen für Bilder und Cheats** („Einstellungen“ → „Start und Bibliothek“ → „Online-Quellen für Bilder und Cheats“) – jede Sammlung, aus der der Launcher lädt, hat ihren eigenen Schalter: Cover, Titelbilder (als Hintergründe genutzt) und Spiel-Logos; Cheats, die schon auf dem Handheld liegen, die libretro-Datenbank, Sharkive und MegaNTR für 3DS, SuperFW für GBA und CWCheat Database Plus für PSP. Der *Download-Weg* legt fest, wie Dateien geholt werden: *Automatisch* (erst GitHub, der jsDelivr-Spiegel, wenn GitHub nicht antwortet), *Nur GitHub* oder *Nur jsDelivr-Spiegel* (für den Fall, dass GitHub gar nicht aufgeht; die Dateien dort können bis zu einem halben Tag hinterherhinken).
  *Warum:* Mancherorts ist GitHub langsam oder gesperrt, über den Spiegel kommen dieselben Dateien trotzdem an. Und welche Quellen genutzt werden, entscheidest du, nicht wir.

## Spielen

- **Emulator pro Spiel oder pro Konsole** (Y). Angeboten werden nur installierte Emulatoren:

  | Konsole | Emulatoren (der erste ist der Standard) |
  |---|---|
  | 3DS | AzaharPlus, Azahar, Citra MMJ, Citra MMJ (Leistungsmodus) |
  | NDS | DraStic, DraStic (einfacher Pfad), SeedlessDS, WatermelonDS, melonDS, RetroArch · melonDS DS |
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
  | PS Vita | Vita3K (über die Title-ID, z. B. eine Datei namens `PCSE00000.psvita` oder ein Name, der sie enthält) |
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

  Eine `metadata.pegasus.txt` von Pegasus bringt meist schon eine eigene Startzeile für jede Konsole mit; die wird zuerst verwendet, die Cores oben stehen daneben zur Auswahl. Im selben Menü spielt *RetroArch: anderer Core…* mit jedem beliebigen RetroArch-Core: Es listet alle Cores, die die Konsole ausführen, oder nimmt einen eingetippten Namen. Den Core vorher in RetroArch herunterladen (Hauptmenü › Core laden › Core herunterladen).

  SeedlessDS, WatermelonDS und das eigenständige melonDS bekommen das Spiel direkt übergeben. Sie öffnen nur Spiele aus einem Ordner, der in ihrer eigenen Bibliothek eingetragen ist; tragen Sie Ihren NDS-Ordner dort also einmal ein, sonst zeigen sie eine Meldung statt des Spiels.

  Dazu kennt der Launcher viele eigenständige Emulatoren, die nach der Installation im selben Menü stehen: aPS3e für PS3, aX360e und XenDroid für Xbox 360, X1 BOX und hakuX für die erste Xbox, Cemu für Wii U, EKA2L1 für Symbian, J2ME Loader für J2ME, MAME4droid für Arcade, CPS und Model 2/3, Ruffle für Flash, OpenBOR, NetherSX2 und Play! für PS2, ePSXe und FPse für PS1, My Boy!, Pizza Boy, Linkboy und SkyEmu für die Game-Boy-Familie, NooDS und melonDS Nightly für NDS und weitere. Wie jeder gestartet wird, stammt aus der Android-Emulatorliste von ES-DE. *Warum:* Die meisten haben schon einen Lieblingsemulator, und den zu nutzen soll nicht „Andere App…“ und Raten beim Startweg erfordern.

- **Forks und umbenannte Builds werden erkannt** – ein Fork wie Azahar RF oder ein übersetztes oder gemoddetes DraStic hat einen anderen Paketnamen, behält aber den Bildschirm des Originals, der ein Spiel startet. Der Launcher erkennt das, führt ihn im Emulator-Menü auf („Azahar RF · Variante von Azahar“) und startet ihn genauso. Fehlt der Emulator eines Spiels, ist aber ein Fork davon installiert, öffnet der Fork das Spiel, statt dass eine „Bitte installieren“-Meldung kommt. Das klappt mit Builds von Azahar, Citra MMJ, DraStic, Dolphin, Eden / yuzu, PPSSPP, DuckStation und RetroArch.
- **Alles andere: „Andere App…“** – die letzte Zeile im Emulator-Menü listet alle Apps auf dem Handheld; wähl eine aus und dann, wie sie gestartet wird: wie Azahar, DraStic, Dolphin, PPSSPP und die anderen oder allgemein „Spieldatei übergeben“. Eigene Builds und Plattformen ohne Standard-Emulator richtest du so ein. *Warum:* Es tauchen ständig neue Forks auf, und der Launcher kann nicht für jeden ein Update nachschieben – also entscheidest du.

- **Citra MMJ (Leistungsmodus)** – derselbe Citra-MMJ-Build, neu verpackt unter dem Paketnamen des Benchmarks AnTuTu, den viele Android-Systeme mit vollem Takt laufen lassen. Er wird nur angeboten, wenn hinter diesem Paket wirklich Citra steckt.
- **Spielzeit und Statistik** – wie lange und wann du jedes Spiel zuletzt gespielt hast, wie bei der Switch; mit Nutzungsdatenzugriff zählt nur die Zeit, in der das Spiel wirklich auf dem Bildschirm war. Die Kachel „Spielstatistik“ zeigt die Gesamtzeit, diese Woche Tag für Tag, die Zeit pro Konsole und die meistgespielten Spiele. Für ein einzelnes Spiel zeigt Y → „Spielinfos“ → „Spielverlauf“ die letzten 30 Tage Tag für Tag, wie oft du es gespielt hast, deine längste Sitzung und wann du zuletzt gespielt hast; dort lässt sich auch der Verlauf dieses Spiels löschen („Abbrechen“ steht an erster Stelle). Die Statistikseite, der Spielverlauf eines Spiels und die Rückblicke nehmen das Aussehen deines Startbildschirm-Stils an – das Glas von Duo Launcher 3, den Handheld-Stil, den PSP-Stil; das gespeicherte Bild behält sein schlichtes Papier-Aussehen.
- **Spielberichte für Monat und Jahr** – A auf der Kachel „Spielstatistik“ öffnet diesen Monat, den letzten Monat, dieses Jahr und jeden früheren Monat und jedes frühere Jahr, in dem du gespielt hast. Jeder Bericht hat fünf Seiten auf dem oberen Bildschirm, durch die du mit dem Cursor blätterst: die Gesamtzeit mit dem Vergleich zum Vormonat oder Vorjahr und dein Lieblingsspiel; ein Kalender (oder die zwölf Monate) mit deinem stärksten Tag; deine fünf meistgespielten Spiele; Konsolen als Ring und Genres als Balken; und wie du spielst – eher morgens, nachmittags, abends oder spät in der Nacht, deine längste Sitzung und die Spiele, die du zum ersten Mal ausprobiert hast. „Als Bild speichern“ legt alle Seiten als ein Bild in Pictures/DuoLauncher ab, fertig zum Teilen. Am Anfang jedes Monats sagt der Launcher einmal Bescheid, dass der Bericht für den letzten Monat fertig ist. Unter „Einstellungen“ → „Spielen“ → „Spielberichte“ schaltest du die Monats- und Jahresberichte und diesen Hinweis ein oder aus; sind beide Berichte aus, führt die Kachel direkt zur Liste der gespielten Spiele. *Warum:* Die Spielzeit wird ohnehin gezählt, da kann sie auch gleich eine Geschichte erzählen, auf die man gern zurückblickt – aber nur, wenn du das willst.
- **Wo du aufgehört hast** – der neueste Screenshot oder das Bild des neuesten Savestates eines gespielten Spiels wird zu seinem Hintergrund auf dem oberen Bildschirm.
- **Status, Wertung und Notizen** – markiere ein Spiel als „Spiele ich“, „Möchte ich spielen“, „Durchgespielt“ oder „Abgebrochen“ und gib ihm ein bis fünf Sterne (Y → „Status“); schreib oder sprich eine Zeile dazu, wo du gerade bist und was als Nächstes ansteht (Y → „Notiz“). All das steht beim nächsten Mal, wenn du das Spiel auswählst, auf dem oberen Bildschirm.
- **Spieldetails** (Y → „Details“) – Datei, Größe, Discs, Ordner, Emulator, Spielzeit, der offizielle englische Titel und die Screenshots des Spiels auf dem oberen Bildschirm.
- **Videovorschauen und Sounds** – nach einem Moment startet oben das Video eines Spiels (oder du wählst pro Spiel Logo oder Cover: Y → „Oberer Bildschirm“). Die dezenten Klänge der Oberfläche und die eigene Banner-Melodie jedes 3DS-Spiels lassen sich abschalten. Vorschauen laufen in der Lautstärke des Videos selbst, wie in ES-DE; „Einstellungen“ → „Aussehen und Ton“ → „Lautstärke der Videovorschau“ stellt sie auf „Leise“ (die Lautstärke vor 1.7.2) oder „Aus“.
- **Aus dem Weg, solange du spielst.** Sobald ein Spiel startet, gehört der untere Bildschirm dem Emulator, und Video, Musik und Banner-Melodien verstummen. Außerdem gibt der Launcher die Bilder frei, die er im Speicher hält (gemessen: etwa 167 MB → 109 MB), lässt eine laufende Suche auf der Karte warten, bis du zurück bist, damit sie dem Emulator die Karte nicht streitig macht, und hält die Uhr-Aktualisierung und die Bewegung auf dem oberen Bildschirm an. Zurück im Launcher sind die Cover in unter einer Sekunde wieder da.
  *Warum:* Der Emulator hat den Arbeitsspeicher und die Karte für sich allein.
- **Auf welchem Bildschirm ein Spiel startet** – ein Spiel, das nur einen Bildschirm nutzt (GBA, PSP, PS1, Switch …), kann oben oder unten laufen. „Einstellungen“ → „Aussehen und Ton“ → „Ein-Bildschirm-Spiele starten auf“ legt das für alle Konsolen fest; Y → „Spiel auf Bildschirm“ für eine Konsole oder ein einzelnes Spiel, und diese Wahl hat Vorrang. Android-Spiele und Apps lassen sich jetzt genauso einstellen, App für App oder gleich für den ganzen Ordner „Android-Spiele“ bzw. „Apps“. Solange das Spiel auf dem anderen Bildschirm läuft, zeigt der Bildschirm des Launchers kurz einen Hinweis und wird dann schwarz, wird sofort schwarz oder bleibt nutzbar („Einstellungen“ → „Aussehen und Ton“ → „Anderer Bildschirm bei Ein-Bildschirm-Spielen“). Bleibt er nutzbar, gehört das Gamepad dem Bildschirm, den du zuletzt berührt hast: Tippe auf den Bildschirm des Launchers, um ihn zu bedienen, und auf den des Spiels, um weiterzuspielen – die ersten paar Male erinnert der Launcher daran. Wird das Spiel beendet, kommt der Launcher auf diesem Bildschirm von selbst zurück.
  *Warum:* Der obere Bildschirm ist größer, der untere ist der, den man antippen kann – was besser passt, hängt vom Spiel ab. Und ein Spiel auf dem zweiten Bildschirm hat beim Beenden bisher Androids eigenen zweiten Startbildschirm zurückgelassen. Den Gamepad-Hinweis gibt es, weil manche dachten, der Launcher sei eingefroren.
  Eine vierte Wahl für den anderen Bildschirm ist der **Spielbegleiter**: wie das Spiel gespielt wird, Komplettlösungen im Netz und eine KI, die du per Tippen oder Sprechen fragen kannst; nach einer Weile dunkelt er sich selbst ab, damit sich nichts in einen OLED-Bildschirm einbrennt. Ist Duo Launcher die Standard-Startseite und wird beim Hochfahren ein Ein-Bildschirm-Spiel gestartet, zeigt der untere Bildschirm eine Seite des Launchers statt Androids zweitem Startbildschirm.
  Der Begleiter und „Weiter benutzen“ funktionieren auch andersherum: Öffnet sich ein Spiel auf dem Bildschirm des Launchers selbst, wandert der Begleiter (oder der Launcher) für die Dauer des Spiels auf den anderen Bildschirm. Der Begleiter übernimmt die Farben des Launchers, hell oder dunkel, und seine Knöpfe sind so groß, dass man sie ohne Zielen trifft; „Bildschirm aus“ schaltet ihn sofort schwarz, ein Tippen holt ihn zurück. *Warum:* Bisher gab es diese Seite auf dem freien Bildschirm nur, wenn das Spiel auf den anderen ging, und eine schwarze oder dunkelblaue Seite wirkte neben einem hellen Launcher fehl am Platz.
- **Konsolenrahmen** („Einstellungen“ → „Spielen“ → „Konsolenrahmen“) – auf einem breiten Bildschirm lässt ein RetroArch-Spiel links und rechts Balken frei. Der Launcher kann sie mit einem eigens dafür gezeichneten Konsolengehäuse füllen, ohne Schrift und Logos. Das Spiel behält immer seine volle Höhe: Wo ein Gehäuse es kleiner machen würde, nehmen die Seiten stattdessen die Farben des Spiels an (*Umgebungslicht*), und du kannst Umgebungslicht auch überall wählen. *Einbrennschutz* (standardmäßig an) lässt das ganze Gehäuse langsam durch alle Farben laufen, heller und dunkler, und verschiebt es ein wenig, damit keine Stelle des Bildschirms immer gleich leuchtet. *Warum:* Schwarze Balken verschenken die Hälfte eines breiten Bildschirms, aber ein Rahmen, der das Spiel verkleinert, ist ein schlechter Tausch – und ein starres Bild würde sich bei langen Sitzungen in einen OLED-Bildschirm einbrennen.
- **Komplettlösungen im Netz** (Y → „KI-Hilfe“ → „Komplettlösungen im Netz“) – sucht auf YouTube, Google oder GameFAQs nach einer Lösung für das Spiel (auf Bilibili, Baidu oder Google, wenn die Oberfläche auf Chinesisch ist) und öffnet sie im Browser.
- **Wenn ein Spiel nicht startet** – eine fehlende Datei, ein nicht installierter Emulator, einer, der diese Art Datei nicht öffnen kann, oder ein Spiel, das sich sofort wieder schließt: Für jeden Fall gibt es eine Meldung, die sagt, was zu tun ist. Die [Problemübersicht](#nützliche-werkzeuge) listet Konsolen ohne installierten Emulator auf, bevor du darüber stolperst.
- **Wenn sich der Launcher selbst schließt** – der nächste Start sagt es. Geschah es kurz nach dem Start oder gleich nach einem Wechsel des Startseiten-Stils, gilt wieder Duo Launcher 1; ein Stil, der auf einem Handheld nicht läuft, sperrt dich also nie aus. Ein kurzer Bericht (Handheld, Android-Version, was schiefging) wird als `crash-….txt` in `DuoLauncher/exports` gespeichert und auf der Seite der WLAN-Übertragung zum Herunterladen angeboten. Einstellungen → System → Absturzberichte zeigt sie auf dem oberen Bildschirm und löscht sie.
  *Warum:* Bei einem Launcher, der sich bei jedem Start schließt, blieb nur Neuinstallieren, und ohne Computer war der Grund nicht zu sehen. Jetzt genügt es, den Bericht zu schicken.
- **Pausen-Erinnerung** („Einstellungen“ → „Spielen“) – nach einer, zwei oder drei Stunden in einem Spiel schlägt der Launcher eine Pause vor, wenn du zurückkommst.
- **RetroAchievements** – mit deinem Benutzernamen und Web-API-Schlüssel siehst du zuletzt gespielte Spiele mit ihrem Erfolgsfortschritt, und Spiele mit Erfolgen bekommen ein 🏆.

## Dein KI-Begleiter

All das ist optional und nutzt den KI-Dienst, den du mit deinem eigenen Schlüssel auswählst (siehe [KI](#ki)).

- **Sprich überall mit ihm.** Halte R auf der Startseite, in einem Ordner oder in der Suchtastatur und sprich – oder drück Y zum Tippen. Das Gespräch füllt den oberen Bildschirm; die Spiele, die er empfiehlt oder findet, füllen den unteren und lassen sich direkt mit A starten. Frag, was du spielen sollst („ein entspanntes RPG, nicht zu lang“), grenz es weiter ein („etwas mit mehr Action“), frag, wie du an der Stelle im ausgewählten Spiel weiterkommst, nach einer Geschichte oder einer Figur, oder plaudere einfach. Er merkt sich das Gespräch eine halbe Stunde lang.
  *Warum:* Unten werden Spiele ausgewählt, also landen die Vorschläge der KI dort; oben ist Platz zum Lesen. Und auf einem Handheld geht eine Schultertaste halten und reden schneller als jedes Menü.
- **Neues Gespräch, gespeicherter Verlauf.** X im Chat beginnt ein neues Gespräch; SELECT listet die früheren auf, die neuesten oben – zum erneuten Öffnen, einzeln Löschen oder alle Löschen (auch unter „Einstellungen“ → „KI und Sprache“ → „KI-Gesprächsverlauf“). Solange der Chat offen ist, schweigen Videovorschauen, 3DS-Bannermelodien und Klickgeräusche, und gesprochene Antworten laufen mit Medienlautstärke.
  *Warum:* Eine neue Frage soll nicht das alte Thema mitschleppen, eine gute Antwort soll nicht mit einem Neustart verschwinden, und eine vorgelesene Antwort nützt nichts, wenn ein Spieltrailer darüber läuft. Der Verlauf kommt nie in eine Konfiguration, die du mit *Teilen* exportierst; in der automatischen Kopie unter `DuoLauncher/profile/` steckt er aber mit drin, sodass er eine Neuinstallation übersteht. Und der Schalter „KI-Gespräche speichern“ in „KI-Gesprächsverlauf“ schaltet ihn ab.
- **Antworten zum Vorlesen** – „Einstellungen“ → „KI und Sprache“ → „KI-Dienste und Schlüssel“ → „KI-Sprachantworten“: Soniox (mit eigenem Schlüssel) oder OpenAI (mit dem Bild-Schlüssel), mit Auswahl von Stimme und Sprechtempo und einer Schaltfläche zum Anhören. Aus, solange du es nicht einschaltest.
- **Was spiele ich heute** – Y auf der Kachel „Was spielen?“ lässt die KI sechs Spiele aus deiner Bibliothek aussuchen, die zu deinem Geschmack passen, jeweils mit Begründung. Ein einfacher Druck auf die Kachel wählt ein zufälliges Spiel, bevorzugt eines, das du noch nie gespielt hast.
- **Nach einem Spiel fragen** (Y → „KI fragen“) – eine Frage zum ausgewählten Spiel, getippt oder gesprochen, beantwortet auf dem oberen Bildschirm.
- **So wird gespielt** (Y → „So wird gespielt“) – die Steuerung (inklusive der vertauschten Bestätigen- und Abbrechen-Tasten japanischer Versionen) und die Grundlagen, die Neulinge brauchen, einmal pro Spiel geschrieben und aufbewahrt.
- **Noch kein Schlüssel?** Wenn du R hältst, wird erklärt, wie du einen einträgst – auf dem Handheld oder vom Computer übers WLAN.

## Cheats

Y → „Cheats“ bei einem Spiel listet seine Cheats auf; A schaltet einen an oder aus.

| | 3DS (Azahar, Citra) | NDS (DraStic) | PSP (PPSSPP) | RetroArch (GBA, GB, GBC, NES, SNES, N64, MD, PS1, …) |
|---|---|---|---|---|
| Wo sie liegen | `azahar/cheats/` und `citra-emu/cheats/`, `<title ID>.txt` – für beide geschrieben, ein Emulatorwechsel behält sie also | die ganze Liste in `DuoLauncher/cheats/NDS/`; die eingeschalteten landen in DraStics eigenen benutzerdefinierten Cheats (`DraStic/cheats/<game file name>.cht`), die auch bei übersetzten ROMs funktionieren | `PSP/Cheats/<game ID>.ini`, die eigenen Cheat-Dateien von PPSSPP; die Spiel-ID wird aus der ISO, CSO oder EBOOT.PBP gelesen | `RetroArch/cheats/<core>/<game file name>.cht`, von RetroArch beim Spielstart geladen |
| Schon auf dem Gerät | – | DraStics `usrcheat.dat` (auf Retroid-Handhelds auf Chinesisch), nur über den Spielcode zugeordnet – so finden gepatchte und übersetzte ROMs ihre Cheats auch dort, wo DraStic selbst keine zeigt | PPSSPPs `cheat.db` und auf Retroid-Handhelds chinesische Cheat-Dateien für rund 4.300 Spiele | Retroid liefert chinesische Cheats für Hunderte Spiele mit (`000 中文金手指` und die Core-Ordner); ein Spiel ohne eigene Datei bekommt eine Kopie, über den Namen zugeordnet |
| Download | [Sharkive](https://github.com/FlagBrew/Sharkive), rund 650 Spiele, über die aus dem ROM gelesene Title-ID, dazu MegaNTR, eine 3DS-Sammlung, die noch gepflegt wird und ergänzt, was Sharkive fehlt | [libretro-database](https://github.com/libretro/libretro-database), rund 4.200 Spiele, über den Spielcode im ROM-Header | [CWCheat-Database-Plus+](https://github.com/Saramagrean/CWCheat-Database-Plus-), rund 4.300 Spiele, über die Spiel-ID | [libretro-database](https://github.com/libretro/libretro-database) für GBA, über den Spielcode im ROM-Header, dazu SuperFW: aufgeräumte Codes für rund 130 bekannte GBA-Spiele, zugeordnet über den Spielcode, egal wie die Datei heißt |

- **Vor dem Import auswählen** – ein Download listet zuerst auf, was er gefunden hat, schon übersetzt, mit „Alle wählen“ / „Keine wählen“; hinzugefügt werden nur die angehakten. Haben mehrere Sammlungen Cheats für das Spiel, ist die Liste nach Sammlung gruppiert (A klappt eine auf oder zu), und ein Cheat, der in zweien steht, wird nur einmal hinzugefügt. *Die KI wählt die üblichen* hakt für dich die Cheats an, die die meisten wollen (Geld, Leben, Gegenstände), und *Namen übersetzen* lässt sich abschalten, wenn du die Originalnamen behalten willst. *Warum:* Eine Datenbank kann Dutzende Codes pro Spiel enthalten, und die meisten Spieler wollen drei davon.
- **Wenn nichts gefunden wird** – die Meldung sagt, ob die Online-Datenbank für dieses Spiel einfach noch nichts hat (probier eine andere Fassung des ROMs oder leg selbst einen Cheat an) oder ob das Netz versagt hat.
- **Übersetzen** – englische Cheat-Namen werden mit einem Tippen in die Sprache der Oberfläche übertragen, für ein Spiel oder für alle Spiele auf einmal („Einstellungen“ → „Aufräumen“). Gängige Cheats kommen aus einem eingebauten Glossar (无限血量, 金钱最大, 主代码 …); der Rest geht an den kostenlosen Dienst MyMemory, mit Googles kostenlosem Endpunkt als zweitem Versuch. Versionskennungen (`v1.2`) und Tastenhinweise (`(START+L)`) bleiben erhalten, und der ursprüngliche englische Name bleibt als Kommentar in der Datei.
- **Mit KI übersetzen** – mit einem KI-Schlüssel gehen die Cheats eines Spiels zusammen mit dem Spielnamen ans Modell, sodass es die offiziellen Namen von Figuren und Gegenständen verwendet (鬼神林克, 心之容器 …).
- **Bearbeiten** – jeden Cheat umbenennen oder löschen, alle Cheats eines Spiels auf einmal löschen oder eigene mit ihren Codes hinzufügen (3DS-, NDS- und PSP-Codes werden auf das Format `XXXXXXXX YYYYYYYY` geprüft).
- **Sicher für DraStic** – Flashcart-Patches (Umgehungen des Kopierschutzes, Overlay- und WLAN-Fixes) werden bei NDS-Downloads weggelassen, weil DraStic abstürzt, wenn sie eingeschaltet sind, und es können höchstens 256 Codezeilen gleichzeitig aktiv sein – mehr kann DraStic nicht laden. Was darüber hinausgeht, bleibt ausgeschaltet in der eigenen Liste des Launchers, und das Cheat-Menü sagt, wie viele das sind; schaltest du einen davon ein, wird er an DraStic übergeben.
- **Sicher für deine Dateien** – wenn eine von Hand geschriebene 3DS-Cheat-Datei zum ersten Mal geändert wird, bleibt das Original als `.txt.bak` erhalten.
- **RetroArch, einmalig** – schalte in RetroArch einmal „Schnellmenü“ → „Cheats“ → „Beim Laden automatisch anwenden“ („Auto-Apply Cheats During Game Load“) ein, dann sind die Cheats, die du hier einschaltest, ab dem Moment aktiv, in dem ein Spiel startet.

## Optik und Bedienung

- **Oberflächen-Stil** („Einstellungen“ → „Aussehen und Ton“ → „Oberflächen-Stil“) – fünf Arten, dieselbe Bibliothek zu zeigen:
  - *Duo Launcher 1* – bunte Ordner, durch die du nach oben und unten scrollst; so passen die meisten Spiele und Konsolen auf einmal auf den Bildschirm.
  - *Duo Launcher 2* – große, gerahmte Kacheln, die nach links und rechts blättern, die Werkzeuge als Reihe runder Knöpfe am oberen Rand und darüber in einer Sprechblase der Name dessen, was du gewählt hast. Der obere Bildschirm zeigt die Konsole groß, mit einem Lichtring darunter, der Zahl ihrer Spiele und ihrem Emulator, dazu eine Reihe Cover: die zuletzt gespielten Spiele, aufgefüllt mit Vorschlägen von derselben Konsole, damit die Reihe immer voll ist. Ein Spiel bekommt seinen Screenshot oder sein Video in einem Rahmen, Genre, Spielzeit und Emulator als kleine Etiketten und einen Start-Knopf. Über beide Bildschirme ziehen langsam Wellen, im hellen wie im dunklen Modus. *Hintergrund in der Farbe der Plattform* färbt beide Bildschirme in der Farbe der gewählten Konsole; das ist standardmäßig aus, damit die Farben beim Herumwandern ruhig bleiben. Bei einem Spiel legt *Layout der Spielseite* fest, wie der obere Bildschirm aufgeteilt ist: *Bild links* mit Name, Angaben und Beschreibung daneben; *Bild bildschirmfüllend*, der Text auf der abgedunkelten unteren Hälfte; oder *Cover in der Mitte*, das ganze Cover mit dem Namen darunter. Ist die Beschreibung länger als der Platz, scrollt sie mit dem rechten Stick, und ein schmaler Balken zeigt, wo du bist.
  - *Duo Launcher 3* – Milchglas, in der Art des Startbildschirms eines Tablets. Der untere Bildschirm blättert durch abgerundete Symbole (eigens für diesen Stil gezeichnet), mit einem Dock voller Werkzeuge am unteren Rand; die Tastenleiste ist standardmäßig ausgeblendet, damit die Symbole mehr Platz haben. Der obere Bildschirm zeigt Widgets: die Uhr, das Spiel zum Weiterspielen, zuletzt gespielte Spiele, die Spielzeit dieser Woche und den Akku. Hinter dem Glas fließt langsam der Hintergrund. *Widgets oben* lässt sich abschalten, dann zeigt er stattdessen die Spielseite. Ist *Klares Glas* an, macht *Symbole auch klar* auch die Unterlagen der Startsymbole zu klarem Glas; ausgeschaltet sind sie weiß (im Dunkelmodus grau). *Warum:* Spieler wollten einen Look, der näher an den Handys und Tablets ist, die sie jeden Tag benutzen – und Duo Launcher 2 war schon der bunte.
  - *PSP-Stil* – Konsolensymbole in einer Reihe, die Spiele hängen darunter: Links und rechts wechseln die Konsole, oben und unten wählen ein Spiel, alles vor einer einzigen Hintergrundfarbe mit einem fließenden Lichtband. Der *Hintergrund im PSP-Stil* ist eine Farbe deiner Wahl, jeden Monat eine andere oder die Farbe der gewählten Konsole; die *Symbole im PSP-Stil* sind alle weiß oder in ihren eigenen Farben. Die Werkzeuge (neuer Ordner, Suche, Statistik …) haben ihren eigenen Platz am Ende der Reihe, und die Statistikseite übernimmt denselben Look. Ist ein Spiel gewählt, entscheidet *Spielbild oben* über den oberen Bildschirm: *Eingeblendet* behält Hintergrund und Lichtband des PSP-Stils, blendet Video oder Bild des Spiels oben weich ein und setzt Logo und Beschreibung mittig darunter; hat ein Spiel nur ein Logo, stehen Logo und Text zusammen in der Mitte, und ein dunkles Logo bekommt einen sanften hellen Schein, damit es lesbar bleibt. Bei *Vollbild* füllt das Video oder Bild stattdessen den ganzen oberen Bildschirm. *Warum:* Ein Bild von Rand zu Rand hat genau den Hintergrund verdeckt, der den Stil ausmacht.
  - *Handheld-Startseite* – schlicht und weiß (graphitgrau im dunklen Modus), wie das Startmenü eines Handhelds. Der obere Bildschirm zeigt nur das Gewählte: eine Konsole auf einem runden Sockel oder das Cover eines Spiels auf einer weißen Karte in der Mitte, Name und Angaben darunter, vor langsam ziehenden S-förmigen Farbbändern. Unten bleiben die Seiten von Duo Launcher 2, jede Kachel auf derselben schlichten Karte, damit die Bilder sprechen. Die Cover der Nachbarspiele werden vorab geladen; beim Weiterblättern springt kein kleines Bild mehr plötzlich auf volle Größe. *Warum:* Manchen war die Bühne mit den Wellen von Duo Launcher 2 zu unruhig – sie wollten eine Startseite, die wie die des Handhelds selbst aussieht.

  Ordner, ihre Reihenfolge, ausgeblendete Kacheln, Designs und alle anderen Einstellungen gelten für jeden Stil, du kannst also nach Belieben hin- und herwechseln. Mit Duo Lite stehen Wellen und Lichtband still. Die Einstellungsseite auf dem oberen Bildschirm weist auf den Oberflächen-Stil hin, damit man ihn leicht findet.
  *Warum:* Jeder bringt seine eigenen Gewohnheiten mit – eine Wand aus Ordnern, einen Startbildschirm wie bei einer Konsole, ein Kreuzmenü –, und der Launcher soll sich für alle wie zu Hause anfühlen, statt jedem dasselbe Layout beizubringen.
- **Bildschirme tauschen** („Einstellungen“ → „Aussehen und Ton“) – auf manchen Handhelds mit zwei Bildschirmen ist für Android der untere der Hauptbildschirm, und der Launcher käme verkehrt herum hoch. Der Willkommens-Rundgang fragt, wie herum die Bildschirme sind; später findest du den Schalter in den Einstellungen. Nach dem Tauschen fragt der obere Bildschirm *Stimmt es jetzt?* und tauscht nach 12 Sekunden von selbst zurück, wenn du nicht *Behalten* wählst.
  *Warum:* Geht ein Tausch schief, ist womöglich nichts Lesbares mehr zum Antippen da – deshalb macht er sich selbst rückgängig, solange du ihn nicht bestätigst.
  Sind die Bildschirme auf dem Duo getauscht, richtet der große Bildschirm den Launcher nach seiner Höhe aus, sodass Listen und Menüs nicht mehr unten herauslaufen, und der kleine behält die Textgröße, die er oben hatte, statt sie zu vergrößern.
- **Der obere Bildschirm (1920×1080)** – jede Konsole vor ihrem eigenen Scherenschnitt-Hintergrund, oder das Logo des ausgewählten Spiels über seinem unscharfen Cover, mit Tags und einer kurzen Beschreibung; Uhrzeit und Akku sitzen in der Ecke.
- **Uhr, WLAN und Akku** („Einstellungen“ → „Aussehen und Ton“ → „Akku“) – der Akku kann *Klassisch*, *Balken (3DS-Stil)*, ein *Ring* oder *Nur Prozent* sein, in der Farbe des Stils oder einer eigenen, die Prozentzahl links, rechts oder gar nicht; er lässt sich auch ganz ausblenden. Das WLAN-Signal steht links oder rechts der Uhr oder fehlt. In Duo Launcher 2 ist die Pille dahinter genau so breit wie ihr Inhalt. *Warum:* Wer vom 3DS oder der PSP kommt, wollte die gewohnte Ecke – und alles, was auf dem Bildschirm steht, soll sich abschalten lassen.
- **Der untere Bildschirm (1280×960)** – sein Hintergrund kann ein eigenes Bild sein („Einstellungen“ → „Aussehen und Ton“ → „Bild für den unteren Bildschirm“). Konsolenordner, ein zoombares Cover-Raster und eine Listenansicht, mit Tastenhinweisen am unteren Rand, die kurz bleiben und weglassen, was bei großer Schrift nicht mehr passt.
- **Tastenleiste** („Einstellungen“ → „Aussehen und Ton“ → „Tastenleiste“) – die Hinweise am unteren Rand des unteren Bildschirms lassen sich ganz ausblenden, dann haben die Spiele den Platz, oder einzeln (A, B, Y, SELECT, X, R, L, *A halten zum Verschieben*). Die Tasten funktionieren genauso, und die Einstellungsseite behält ihre Leiste. *Tastenhinweise oben* schaltet auch die A-/Y-Hinweise auf dem oberen Bildschirm ab. *Warum:* Wer die Tasten kennt, braucht die Hinweise nicht mehr.
- **Designs** – sieben Farbschemata, eigene Farben und Design-Pakete mit Konsolenbildern, Hintergründen, einer Schrift, Klängen und Musik; ein Pixel-Art-Paket ist schon eingebaut. Ein Design färbt auch die Strichzeichnungen im Hintergrund des oberen Bildschirms, und wie viel Farbe in die Hintergründe fließt und wie hell oder tief sie wirken, lässt sich einstellen. Siehe [Designs](#designs).
- **Heller und dunkler Modus** – folgt dem System oder wird von dir festgelegt, mit eigens gezeichneten Hintergründen für jeden Modus.
- **Alles auf der Startseite gehört dir.** Jede eingebaute Kachel und jeder Konsolenordner lässt sich umbenennen, umfärben, mit eigenem Symbol versehen (ein eigenes Bild, eines der im Launcher mitgelieferten Symbole oder eines, das der Bilddienst im Knetstil des Launchers zeichnet), verschieben (A halten oder lange antippen) oder ausblenden und unter „Einstellungen“ → „Start und Bibliothek“ → „Ausgeblendete Ordner“ wieder zurückholen. Eingebaute Kacheln wie „Spielstatistik“, „Speicher“ und „Was spielen?“ können auch einen eigenen Hintergrund für den oberen Bildschirm bekommen. Die mitgelieferten Konsolen-, Werkzeug- und Genre-Symbole sind jetzt realistisch gerendert; „Einstellungen“ → „Aussehen und Ton“ → „Konsolen-Symbole“ wechselt zwischen „Realistisch (neu)“ und „Niedlich (alt)“. Wählst du selbst ein mitgeliefertes Symbol aus, sind sie gruppiert: Realistisch (neu), Niedlich (alt), Ältere Symbole (die vor 1.8.0) und die Symbolbibliothek. Ein gewähltes Symbol wird kopiert und bleibt so, egal welcher Satz später aktiv ist. Wer aktualisiert, bekommt die neuen Symbole und erfährt einmal, wie man zurückwechselt. *Warum:* Geschmäcker sind verschieden, und ein Bild, das jemand mochte, soll nicht verloren gehen, nur weil der Satz gewechselt hat.
- **Launcher-Logo** („Einstellungen“ → „Aussehen und Ton“ → „Launcher-Logo“) – das Logo auf dem oberen Bildschirm kann das aktuelle sein, das erste, niedlichere („Eingebautes Logo“), ein eigenes Bild oder eines, das die KI zeichnet. „App-Symbol“ wechselt außerdem das Symbol auf Androids Startbildschirm und in der App-Liste zwischen dem aktuellen und dem ersten. *Warum:* Manche Spieler hatten das erste Logo liebgewonnen und wollten es zurück. Nach dem Update auf 1.8.5 kann eine Duo-Launcher-Verknüpfung verschwinden, die du auf Androids eigenen Startbildschirm gelegt hattest; zieh sie einfach noch einmal aus der App-Liste heraus.
- **Aussehen der Konsolen** – Bild, heller und dunkler Hintergrund sowie Ordnerfarbe jeder Konsole lassen sich ersetzen („Einstellungen“ → „Aussehen und Ton“ → „Plattform-Aussehen“). Ein dunkler Hintergrund kann vom Bilddienst aus dem hellen neu gezeichnet werden, damit die beiden immer zusammenpassen.
- **Schriftgröße** – vier Größen für beide Bildschirme.
- **Bildschirmschoner** – nach ein paar Minuten ohne Eingabe zeigt der obere Bildschirm deine Cover mit einer Uhr, und der untere wird schwarz. Der Text wechselt mit jedem Bild die Ecke und wandert langsam, damit sich nichts in ein OLED-Panel einbrennt.
- **Duo Lite** („Einstellungen“ → „Aussehen und Ton“, erste Zeile) – ein einziger Schalter, der Videovorschau und 3DS-Bannermusik abschaltet, dazu das unscharfe Artwork hinter einem Spiel, die treibenden Punkte auf dem oberen Bildschirm, das sanfte Kippen und Wippen des Konsolenbilds, die Eingangsanimation und den pulsierenden Auswahlrahmen. Solange er an ist, stehen die Schalter „Videovorschau“ und „3DS-Bannermusik“ auf aus und sagen beim Drücken, warum; deine eigene Wahl ist wieder da, sobald Duo Lite aus ist. Auf dem Duo gemessen, im Leerlauf auf der Startseite: Der obere Bildschirm zeichnet normalerweise rund 600 Bilder in 5 Sekunden neu, mit Duo Lite kein einziges.
  *Warum:* für lange Runden im Akkubetrieb, oder wenn dir ein ruhiges Bild einfach lieber ist.

## Einstellungen und Teilen

- **Eine Einstellungsseite wie bei einer Konsole.** START öffnet eine einzige Seite: links die Kategorien („Aussehen und Ton“, „Start und Bibliothek“, „Spielen“, „KI und Sprache“, „Spielstände, Übertragung, Teilen“, „Aufräumen“, „System“), rechts die Zeilen der gewählten Kategorie mit ihren aktuellen Werten und Schaltern, und oben die Version, der freie Platz auf jedem Laufwerk und welche KI-Dienste aktiv sind. L / R wechseln die Kategorie.
  Manche Zeilen sind Türen zu einem kleineren Menü („KI-Dienste und Schlüssel“, „Bibliothek von der KI aufräumen lassen“, „Problemübersicht“ …). Steht der Cursor auf einer davon, sagt eine Zeile unten auf der Karte, was dahinter liegt, und B bringt dich von drinnen zurück auf dieselbe Zeile, mit schon aktualisierten Werten.
  *Warum:* Eine Kategorie mit einem Dutzend Zeilen wirkt auf einem 1280×960-Bildschirm wie eine Wand. Die selteneren Einstellungen hinter einer Tür zu sammeln hält jede Kategorie kurz, und dank der einzeiligen Notiz weißt du, was hinter einer Tür steckt, bevor du hindurchgehst.
- **Sichere oder teile deine Einrichtung.** „Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „Meine Konfiguration exportieren“ fragt, was hinein soll: Einstellungen und eigene Bilder, der Spielverlauf, Spielstatus, Bewertungen und Notizen, Schlüssel und Konten, KI-Nutzung und Gespräche sowie die Spieldaten in den Ordnern `DuoLauncher` – oder eine von zwei Abkürzungen, *Teilen* (nur Einstellungen und Bilder) und *Vollständige Sicherung* (alles). „Konfiguration importieren“ holt eine aus `DuoLauncher/exports` oder dem Download-Ordner – egal ob per WLAN, Chat-App oder Speicherkarte geschickt – und zeigt, was sie enthält, sodass du abwählen kannst, was so bleiben soll, wie es ist. Schickst du auf der WLAN-Seite eine Datei an *Konfigurationen zum Importieren*, landet sie direkt in `DuoLauncher/exports` und wartet dort schon in „Konfiguration importieren“.
  *Warum:* Eine Konfiguration für einen Freund darf nie deine Schlüssel oder deinen Verlauf enthalten, während eine eigene Sicherung auf einem neuen Handheld oder nach einer Neuinstallation genau denselben Launcher zurückbringen soll. Eine vollständige Sicherung enthält deine Schlüssel, deshalb erinnert dich der Export daran, sie für dich zu behalten, und ein Schlüssel von dir wird nie an eine Adresse geschickt, die aus der Konfiguration von jemand anderem stammt.
- **Speicherort der Daten** („Einstellungen“ → „Spielstände, Übertragung, Teilen“) – wohin der Ordner `DuoLauncher` kommt: Genres, Serien und KI-Namen jeder Konsole, geladene und von der KI gezeichnete Bilder, Sicherungen der Spielstände, Exporte, Designs und die unten beschriebene Kopie der Einstellungen. „Bei den Spielen“ ist die Voreinstellung und das bisherige Verhalten: die Daten jeder Konsole auf dem Speicher, auf dem ihre Spiele liegen, die Sicherungen auf der Karte. „Karte“ legt alles auf die TF-Karte, sodass deine Daten mit der Karte zu einem anderen Handheld wandern (steckt keine Karte, springt vorerst der interne Speicher ein). „Intern“ behält alles auf dem Handheld, auch wenn du Karten tauschst. Was vor einem Wechsel geschrieben wurde, wird weiter dort gelesen, wo es liegt. Ist „Karte“ oder „Intern“ gewählt, zeigt „Vorhandene Daten hierher verschieben“ erst die Größe und holt dann die `DuoLauncher`-Ordner von den anderen Speichern herüber; Dateien, die schon da sind, bleiben erhalten, und die NDS-Cheat-Listen und Playlists für Spiele mit mehreren Discs bleiben dort, wo die Emulatoren sie erwarten.
  *Warum:* Wo deine Daten liegen, entscheidest du; fest eingebaut ist dabei nichts.
- **Eine automatische Kopie von Einstellungen und Verlauf.** „Kopie von Einstellungen und Verlauf behalten“ (im selben Menü, von Haus aus an) kopiert Einstellungen, eigene Bilder, Spielzeit, Status, Bewertungen und Notizen, die Reihenfolge der Spiele, KI-Nutzung und Gespräche nach `DuoLauncher/profile/` auf dem gewählten Speicher – das erste Mal innerhalb einer Minute, danach immer, wenn sich etwas geändert hat. Geprüft wird etwa einmal pro Minute, solange der Launcher zu sehen ist, nie während ein Spiel läuft, und behalten wird nur die neueste Kopie. API-Schlüssel bleiben draußen, es sei denn, „API-Schlüssel in die Kopie aufnehmen“ ist an – mit dem Hinweis, dass jeder mit der Karte sie lesen könnte. „Jetzt eine Kopie speichern“ legt sofort eine an und zeigt, wann die letzte entstanden ist. Nach einer Neuinstallation oder auf einem neuen Handheld mit derselben Karte beginnt der Willkommens-Rundgang mit „Deine früheren Einstellungen und dein Verlauf wurden gefunden“: „Zurückholen“ lässt dich wie bei „Konfiguration importieren“ die Teile auswählen, „Neu anfangen“ lässt sie liegen.
  *Warum:* Bisher nahmen eine Deinstallation oder ein Zurücksetzen auf Werkseinstellungen Spielzeit, Notizen und Einstellungen mit, wenn du nicht daran gedacht hattest, sie von Hand zu exportieren.
- **11 Sprachen** – 简体中文, 繁體中文, English, 日本語, 한국어, Français, Español, Deutsch, Italiano, Português, Русский.

## Nützliche Werkzeuge

- **Problemübersicht** – die erste Zeile von „Einstellungen“ → „Aufräumen“. Sie prüft die Bibliothek jedes Mal im Hintergrund, wenn du sie öffnest, und sammelt alles, was einen Blick wert sein könnte, mit einer Zahl an jeder Zeile:
  - **Fehlende Berechtigungen** – öffnet die Seite mit den Berechtigungen.
  - **Nicht erkannte Dateien** – öffnet den Ordner „Nicht erkannt“, wo A auf einer Datei ihre Konsole festlegt.
  - **Konsolen ohne installierten Emulator** – wähl eine Konsole, um die installierten Emulatoren zu sehen (A wechselt zu einem davon) und die, von denen der Launcher weiß, dass sie nach der Installation funktionieren würden, dazu *Diese Konsole öffnen*.
  - **Dateien, die nicht aufgehen** – leere Dateien und Dateien, die in einer Spieleliste von Pegasus oder ES-DE stehen, aber nicht auf der Karte liegen.
  - **Spiele ohne Cover** – ein kleines Menü: „Diese N Spiele ansehen“, „Cover herunterladen“ (läuft direkt dort mit der Zeile „Suche Cover online…“, danach kommt das Menü mit der neuen Zahl zurück und sagt, wie viele gefunden wurden – oder dass online keine zu finden waren) und „Cover für diese N Spiele mit KI zeichnen“.
  - **Doppelte Spiele** – dieselbe Konsole, derselbe Name und dieselbe Größe, also höchstwahrscheinlich ein Spiel, das zweimal kopiert wurde.

  Die erste Zeile stellt klar, dass nichts davon den Launcher am Laufen hindert, und aufgeführt werden nur die Probleme, die es wirklich gibt. Auch die Seite *Was gefunden wurde* im Willkommens-Rundgang führt hierher. B in einer Liste, die von hier aus geöffnet wurde (Spiele ohne Cover, Doppelte Spiele, Dateien, die nicht aufgehen), führt zurück in die Problemübersicht statt auf die Startseite.
  *Warum:* Diese Prüfungen waren früher über die Einstellungen verstreut, und ein fehlender Emulator fiel erst auf, wenn ein Spiel nicht startete. Ein einziger Ort, der geprüft wird, wenn du hingehst, und der sich nie von selbst meldet, heißt: Du räumst auf, wenn dir danach ist, und ignorierst den Rest.
- **WLAN-Übertragung** – „Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „WLAN-Übertragung“ zeigt auf dem oberen Bildschirm die Adresse der Seite mit einem QR-Code daneben, das Admin-Passwort (sechs zufällige Ziffern oder ein eigenes) und eine kurze Liste, wofür die Seite gut ist. Scanne den Code mit der Handykamera oder tipp die Adresse in einen Browser im selben Netzwerk. Der QR-Code wird auf dem Handheld erzeugt, eine Internetverbindung braucht es also nicht. B im WLAN-Menü führt dorthin zurück, wo du es geöffnet hast.
  Die Seite folgt dem hellen oder dunklen Modus von Handy oder Computer und erscheint in der ersten bevorzugten Sprache des Browsers, die der Launcher unter seinen elf Sprachen hat (traditionelles Chinesisch für Taiwan, Hongkong und Macau), sonst auf Englisch. Alles darauf ist übersetzt, mit denselben Namen wie in der App. Bevor sie entsperrt ist, fragt sie nur nach dem Admin-Passwort und sagt, was du dort tun kannst. Einmal entsperrt (ein Neuladen schickt das Passwort nicht erneut) bietet sie:
  - **Dateien senden** – einen Ordner wählen und Dateien hineinziehen: ROMs in einen beliebigen Konsolenordner, Design-Pakete oder eine Konfiguration nach *Konfigurationen zum Importieren*, die sie in `DuoLauncher/exports` ablegt, sodass sie unter „Einstellungen“ → „Konfiguration importieren“ auftaucht.
  - **Die Einstellungen für KI-Übersetzung, KI-Bilder, KI-Sprachantworten und RetroAchievements**, damit du lange Schlüssel am Computer einfügen kannst. Gespeicherte Schlüssel werden nie vollständig angezeigt.
  - **Downloads** – jede exportierte Konfiguration, jedes exportierte Design und jede Spielstand-Sicherung, die neuesten zuerst, mit Größe und Datum.

  Der Bildschirm des Handhelds bleibt an, solange die Übertragung läuft, denn bei ausgeschaltetem Bildschirm ist die Seite nicht erreichbar.
  *Warum:* Eine Adresse auf dem Handy abzutippen ist das Fummelige daran, und eine Kamera erledigt das in einer Sekunde. Die Downloads liegen hinter dem Passwort, weil eine vollständige Sicherung deine API-Schlüssel enthalten kann, und eine Seite, die jeder im selben WLAN öffnen kann, soll die nicht herausgeben.
- **Speicher** – eine Kachel auf der Startseite zeigt, wie voll die Karte ist, und oben den freien Platz jedes Laufwerks. Darin: die Größe der Spiele jeder Konsole, die größten nie gespielten Spiele und das Löschen der Dateien eines Spiels (alle Discs und die Dateien, die eine `.cue` oder `.m3u` nennt) nach einer Rückfrage.
- **Sicherung der Spielstände** – sichere und stelle die Spielstände von DraStic, RetroArch, PPSSPP, AetherSX2, DuckStation, Mupen64Plus FZ, Azahar und Citra in einem einzigen Zip wieder her, abgelegt in `DuoLauncher/backups` auf der SD-Karte (im internen Speicher, wenn keine Karte drin ist). Nach drei Stunden Spielzeit ohne Sicherung erinnert dich der Launcher daran oder legt, wenn du willst, selbst eine an (die zehn neuesten automatischen Sicherungen bleiben erhalten; deine eigenen werden nie entfernt). Beim Wiederherstellen wird jeder Spielstand erst ersetzt, wenn seine Kopie vollständig ist. Y → „Spielstände“ sichert und stellt ein einzelnes Spiel für sich wieder her.
- **Aufräumen** – die Problemübersicht, „Speicher“, „Cover herunterladen“, „Alle Cheats übersetzen“ und eine Seite „Diagnose“. „Doppelte Spiele“ und „Spiele ohne Cover“ wohnen jetzt in der Problemübersicht. Die KI-Werkzeuge (Namen und Beschreibungen für eine ganze Konsole, Genres, Reihen, Genre-Symbole, Bilder für fehlende Grafiken) findest du unter „KI und Sprache“ → „Bibliothek von der KI aufräumen lassen“.
- **Updates** – „Einstellungen“ → „System“ → „Info“ sucht einmal am Tag nach einer neuen Version, und die Zeile „… herunterladen und installieren“ lädt das Update herunter und installiert es direkt im Launcher. Ist GitHub nicht erreichbar (in Festlandchina häufig), weicht er von selbst auf Download-Spiegel aus, und ein abgebrochener Download macht dort weiter, wo er aufgehört hat; vor der Installation wird die Datei mit der SHA-256-Prüfsumme aus den Release-Notizen abgeglichen. Beim ersten Mal fragt Android, ob Duo Launcher Apps installieren darf – erlauben, zurückkehren, und die Installation läuft von selbst weiter. Danach schließt Android den Launcher; einfach wieder öffnen. *Warum:* Viele kamen nicht an GitHub heran und mussten warten, bis jemand eine Kopie in einen Cloud-Speicher legte.
- **Startbildschirm** – leg ihn als Standard-Startbildschirm-App fest, dann startet er mit dem Handheld; die Kachel „Android-Startbildschirm“ (oder „Einstellungen“ → „System“ → „Zum Android-Startbildschirm“) führt zurück zum Startbildschirm des Systems, und „Einstellungen“ → „System“ → „Android-Einstellungen“ öffnet die Einstellungen des Systems selbst.

## Duo Library: deine Spiele im Browser

Öffne „Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „WLAN-Übertragung“, ruf die Seite auf einem Computer oder Handy auf (scann den QR-Code auf dem oberen Bildschirm) und gib das Passwort ein, das der Handheld anzeigt. Die Karte „Spielebibliothek“ öffnet Duo Library: jedes Spiel mit Cover, Spielzeit und Status, auf einem Bildschirm, der groß genug ist, um alles zu überblicken.

- **Drei Stile, eine Bibliothek.** Umgeschaltet wird oben rechts; der Browser merkt sich deine Wahl.
  - **Duo** – der Stil des Handhelds selbst: die Konsolensymbole aus Ton in der Liste und über den Spielen die ausgewählte Konsole vor ihrem gezeichneten Hintergrund, sanft schwebend wie auf dem oberen Bildschirm. Folgt dem hellen oder dunklen Modus des Computers.
  - **Shop** – dunkel, mit großen Covern im Hochformat, die sich unter dem Mauszeiger anheben und leuchten, einem Banner für das Spiel, das du gerade spielst, und der erfassten Spielzeit unter jedem Spiel.
  - **Museum** – ein Eingang mit deinen drei meistgespielten Spielen auf beleuchteten Sockeln, danach ein Saal für jede Konsole („Game Boy Advance-Saal · 582 Exponate“), jedes Cover in einem Goldrahmen auf einem Holzregal, mit einem kleinen Schild davor.
- **Alles schnell gefunden.** Such nach Namen (auch der englische Titel und die Reihe zählen), filtere nach Konsole, Genre und Status und sortiere nach Name, Spielzeit, zuletzt gespielt, zuletzt hinzugefügt oder Bewertung.
- **Jedes Spiel bis ins Detail.** Ein Klick auf ein Spiel zeigt Cover und Hintergrund, Beschreibung, Spielzeit, wann du es zuletzt gespielt hast und die Dateigröße. Dort änderst du Name, Genre, Status, Bewertung, Notiz und Beschreibung, und ein Bild, das du auf „Cover“, „Hintergrund“ oder „Titel-Logo“ ziehst, ersetzt das bisherige. Gespeichert wird nur, was du geändert hast, und zwar direkt in den eigenen Dateien des Launchers – der Handheld zeigt es sofort, und es übersteht jeden neuen Scan. Ein Name, den du vergibst, gilt in der Sprache, in der du ihn eingegeben hast; die anderen Sprachen behalten ihren.
- **Viele Spiele auf einmal.** Wähle mehrere aus und setze Genre oder Status in einem Rutsch.
- **Passt aufs Handy.** Auf einem schmalen Bildschirm werden die Konsolen zu einer Reihe von Chips, durch die du wischst, und die Filter rücken nebeneinander.
- **Schnell und nur für dich.** Die Bibliothek wird vorbereitet, sobald die WLAN-Übertragung startet, darum ist die Seite auch bei Tausenden Spielen im Nu offen. Wie die Einstellungen und Downloads ist sie durch das Passwort geschützt, das der Handheld anzeigt.

*Warum:* Auf dem Bildschirm eines Handhelds spielt man – zweitausend Spiele räumt man dort nicht gern auf. Und eine Sammlung, an der jemand jahrelang gebaut hat, verdient es, angeschaut zu werden: auf einem großen Bildschirm, in einem Stil, der zu ihr passt.

## KI

Alles hier ist optional und läuft über dein eigenes Konto. Die Schlüssel liegen in den Einstellungen des Launchers auf dem Handheld und werden nur an den Dienst geschickt, den du ausgewählt hast. Eintragen kannst du sie unter „Einstellungen“ → „KI und Sprache“ → „KI-Dienste und Schlüssel“ oder auf der WLAN-Seite vom Computer oder Handy aus.

„Einstellungen“ → „KI und Sprache“ hat sechs Zeilen:

- **„Mit der KI aussuchen“** und **„KI: Was spiele ich heute“** – der Chat und die sechs Vorschläge (siehe [Dein KI-Begleiter](#dein-ki-begleiter)).
- **„KI-Dienste und Schlüssel“** – „KI-Übersetzung“, „KI-Bilder“ und „KI-Sprachantworten“, jeweils mit Dienst und Schlüssel, dazu *Am Computer oder Handy eingeben (WLAN-Seite)*.
- **„Bibliothek von der KI aufräumen lassen“** – „KI: Spielnamen und Beschreibungen“, „KI: nach Genre ordnen“, „KI: Spielreihen finden“, „KI: Genre-Symbole“ und „KI: fehlende Spielbilder zeichnen“.
- **„KI-Gesprächsverlauf“** – frühere Gespräche und der Schalter „KI-Gespräche speichern“.
- **„KI-Nutzung und Kosten“.**

*Warum:* Diese Kategorie hatte früher dreizehn Zeilen in einer Liste, in der sich Alltägliches mit Schlüsseln mischte, die man einmal einträgt. Jetzt stehen die beiden Dinge, für die man herkommt, ganz oben, die einmalige Einrichtung liegt hinter einer Tür und die Aufgaben, die sich durch die ganze Bibliothek arbeiten, hinter einer anderen.

- **KI-Übersetzung** – DeepSeek, Qwen, OpenAI, Claude, Gemini oder eine beliebige OpenAI-kompatible Adresse. Dieser Schlüssel übernimmt alles, was mit Text zu tun hat: den Chat, die Spielvorschläge, „KI fragen“, „So wird gespielt“, Genres und Reihen, Cheat-Namen (ein ganzes Spiel in einer Anfrage) sowie Spielnamen und Beschreibungen in deiner Sprache (in die eigenen Metadaten des Launchers geschrieben, zusammen mit dem offiziellen englischen Titel – so liest sich eine Bibliothek voller chinesischer Titel ganz natürlich auf Englisch und umgekehrt). Ohne Schlüssel werden Cheats über kostenlose Dienste übersetzt.
- **KI-Bilder** – ein OpenAI-Bild-Schlüssel (das neueste Bildmodell, das der Schlüssel nutzen darf, wird automatisch gewählt). Cover, Titel-Logos, Hintergründe, Konsolenbilder, Ordner- und Kachelsymbole sowie Hintergründe, alle im selben Knet- und Scherenschnitt-Stil wie die eingebauten Grafiken; Symbole werden mit transparentem Hintergrund gezeichnet, damit ihre weißen Stellen erhalten bleiben. Ein Bild dauert etwa eine halbe Minute. *Testen* zeichnet ein kleines Bild (ein paar Cent), um den Schlüssel zu prüfen, und schlägt ein Bild fehl, sagt die Meldung, woran es lag: kein Guthaben mehr, ein falscher Schlüssel, ein Modell, das der Schlüssel nicht nutzen darf, das Netz oder der Sicherheitsfilter. Derselbe Schlüssel verwandelt deine Stimme in Text (`/audio/transcriptions`), weil der Handheld keine eigene Spracherkennung hat.
- **KI-Sprachantworten** – Soniox mit eigenem Schlüssel oder OpenAI mit dem Bild-Schlüssel; Stimme und Sprechtempo („Normal“, „Zügig“, „Schnell“ – standardmäßig „Zügig“, da beide Chinesisch recht langsam vorlesen).
- **KI-Nutzung und Kosten** – jede Anfrage des Launchers wird auf dem Handheld gezählt: Anfragen, Tokens, Bilder und Sprechminuten, mit geschätzten Kosten für heute, diese Woche, diesen Monat und insgesamt. Die Schätzung nutzt die veröffentlichten Preise der Dienste für das, was du verwendest; jeder Preis lässt sich auf deinen eigenen setzen (ein anderes Modell, ein Wiederverkäufer, ein Rabatt). Maßgeblich ist die Rechnung deines Anbieters.

## Wie der Launcher deine Spiele findet

Für den Anfang brauchst du weder eine Metadaten-Datei noch einen Scraper noch eine bestimmte Ordnerstruktur: Kopiere die Spiele auf die Karte, den Rest erledigt der Launcher. Dieser Abschnitt erklärt genau, wie das funktioniert – damit du weißt, wohin was gehört und warum ein Spiel dort auftaucht, wo es auftaucht.

### Wo er sucht

- **Jeder Ordner `Roms` auf oberster Ebene eines Speichers** – im internen Speicher und auf jeder SD-Karte. Groß- und Kleinschreibung spielt keine Rolle (`ROMs`, `roms`). Abschalten lässt sich das unter „Einstellungen“ → „Start und Bibliothek“ → „Spielordner“ → „Roms-Ordner automatisch finden“.
- **Jeder Ordner, den du hinzufügst**, unter „Einstellungen“ → „Start und Bibliothek“ → „Spielordner“ – für Spiele, die woanders liegen.
- **Bis zu drei Ordnerebenen tiefer** von dort aus. Ordner mit Bildern oder Emulatordateien werden übersprungen: `media`, `images`, `videos`, `covers`, `boxart`, `screenshots`, `manuals`, `marquees`, `wheel`, `saves`, `states`, `savestates`, `bios`, `system`, `cheats`, `downloaded_media`.
- **In Azahar oder Citra installierte 3DS-Spiele** (aus deren Ordner `sdmc`) und **Android-Spiele** kommen ebenfalls hinzu.

Das Ergebnis eines Scans wird gespeichert, deshalb ist die Startseite in einer Sekunde da; später kopierte Spiele findet der nächste Scan.

*Warum:* Die meisten haben schon einen Ordner `Roms` von einem anderen Frontend oder aus einem ROM-Paket. Wer dort ansetzt, muss vorher nichts verschieben, umbenennen oder einrichten.

### Empfohlene Ordnerstruktur

Ein Ordner pro Konsole, benannt nach der Konsole:

```
Roms/
  3DS/      NDS/      GBA/      GBC/      GB/
  NES/      SNES/     N64/      NGC/      WII/
  MD/       PS1/      PS2/      PSP/      PSV/
  SWITCH/   SATURN/   DC/       PCE/      ARCADE/  …
```

Ordnernamen werden großzügig abgeglichen (Leerzeichen, Bindestriche und Großbuchstaben werden ignoriert), und die üblichen Namen aus Pegasus, ES-DE und RetroArch funktionieren ebenfalls:

| Konsole | Ordnernamen, die er versteht | Dateitypen, die er überall erkennt |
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
| PlayStation 2 | `ps2`, `playstation2` | – (braucht seinen Ordner) |
| PSP | `psp` | `.cso` |
| PS Vita | `psv`, `psvita`, `vita` | `.vpk` |
| Switch | `switch`, `ns`, `nintendoswitch` | `.nsp` `.xci` `.nsz` `.xcz` |
| Virtual Boy | `vb`, `virtualboy` | `.vb` `.vboy` |
| Master System | `sms`, `mastersystem` | `.sms` |
| Game Gear | `gg`, `gamegear` | `.gg` |
| 32X | `32x`, `sega32x`, `md32x` | `.32x` |
| Mega-CD / Sega CD | `segacd`, `megacd`, `mdcd` | – (am Inhalt erkannt) |
| Saturn | `saturn`, `ss`, `segasaturn` | – (am Inhalt erkannt) |
| Dreamcast | `dc`, `dreamcast` | `.cdi` `.gdi` |
| NAOMI / Atomiswave | `naomi`, `naomi2`, `atomiswave` | – (braucht seinen Ordner) |
| PC Engine / TurboGrafx-16 | `pce`, `pcengine`, `tg16` | `.pce` |
| PC Engine CD | `pcecd`, `pcenginecd`, `tgcd` | – (braucht seinen Ordner) |
| PC-FX | `pcfx` | – (braucht seinen Ordner) |
| Neo Geo CD | `neogeocd`, `ngcd` | – (braucht seinen Ordner) |
| Neo Geo Pocket Color | `ngpc`, `ngp`, `neogeopocket` | `.ngp` `.ngc` |
| WonderSwan | `ws`, `wonderswan` | `.ws` |
| WonderSwan Color | `wsc`, `wonderswancolor` | `.wsc` |
| Pokémon Mini | `pokemini` | `.min` |
| Atari Lynx | `lynx`, `atarilynx` | `.lnx` |
| Atari 2600 | `atari`, `atari2600`, `2600` | `.a26` |
| Game & Watch | `gw`, `gameandwatch` | `.mgw` |
| 3DO | `3do` | – (am Inhalt erkannt) |
| DOS | `dos`, `msdos`, `pc` | `.dosz` |
| Arcade | `arcade`, `mame`, `fbneo`, `fba`, `neogeo` | – (braucht seinen Ordner) |
| Capcom CPS-1 | `cps1`, `capcomcps1` | – (braucht seinen Ordner) |
| Capcom CPS-2 | `cps2`, `capcomcps2` | – (braucht seinen Ordner) |
| Capcom CPS-3 | `cps3`, `capcomcps3` | – (braucht seinen Ordner) |
| Sega Model 2 | `model2`, `segamodel2` | – (braucht seinen Ordner) |
| Sega Model 3 | `model3`, `segamodel3`, `supermodel` | – (braucht seinen Ordner) |
| Wii U | `wiiu` | `.wud` `.wux` `.wua` `.rpx` |
| PICO-8 | `pico8` | `.p8` `.p8.png` |
| J2ME | `j2me`, `java`, `javame` | – (braucht seinen Ordner) |
| EasyRPG / RPG Maker | `easyrpg`, `rpgmaker` | – (braucht seinen Ordner) |
| Atari 5200 | `atari5200`, `a5200`, `5200` | `.a52` |
| Atari 7800 | `atari7800`, `a7800`, `7800` | `.a78` |
| Symbian / N-Gage | `symbian`, `ngage` | – (braucht seinen Ordner) |
| Flash | `flash`, `swf` | – (braucht seinen Ordner) |
| BBK | `bbk`, `bubugao` | – (braucht seinen Ordner) |
| Dingoo | `dingoo`, `a320` | – (braucht seinen Ordner) |
| MSX | `msx`, `msx1`, `msx2`, `msx2plus`, `msxturbor` | `.mx1` `.mx2` (`.rom` `.dsk` `.cas` brauchen den Ordner) |
| OpenBOR | `openbor`, `bor` | – (braucht seinen Ordner) |
| PC-98 | `pc98`, `pc9801`, `pc9821` | `.d88` `.d98` (`.hdi` `.fdi` `.hdm` `.nhd` brauchen den Ordner) |
| Sharp X68000 | `x68000`, `x68k` | `.dim` `.xdf` `.hdf` brauchen den Ordner |
| Amiga | `amiga`, `amiga500`, `amiga1200` | `.adf` `.adz` `.dms` `.ipf` (`.lha` brauchen den Ordner) |
| Commodore 64 | `c64`, `commodore64` | `.d64` `.d71` `.d81` `.g64` `.t64` (`.crt` `.prg` brauchen den Ordner) |
| ZX Spectrum | `zx`, `zxspectrum`, `spectrum` | `.tzx` `.szx` (`.tap` `.z80` `.sna` `.trd` brauchen den Ordner) |
| ScummVM | `scummvm` | `.scummvm` (`.svm` brauchen den Ordner) |
| Neo Geo AES | `aes`, `neogeoaes` | – (braucht seinen Ordner) |
| ColecoVision | `coleco`, `colecovision` | `.col` brauchen den Ordner |
| Intellivision | `intellivision`, `intv` | `.int` `.itv` brauchen den Ordner |
| Atari Jaguar | `jaguar`, `atarijaguar` | `.j64` (`.jag` brauchen den Ordner) |
| Sega SG-1000 | `sg1000`, `sc3000` | `.sg` `.sc` brauchen den Ordner |

Von Azahar komprimierte 3DS-Dateien (`.zcci`, `.zcxi`, `.zcia` und `.z3dsx`, erstellt mit dessen Werkzeug *Compress ROM File*) erscheinen wie jedes andere 3DS-Spiel. Symbol und Bannermusik stecken in der Kompression, deshalb holen sie ihr Cover aus den Online-Sammlungen. Die Ordner CPS1, CPS2 und CPS3 werden jeweils eine eigene Konsole mit eigenem Bild und eigener Farbe, statt in einem einzigen Arcade-Ordner zu landen; dasselbe gilt für Model 2 und Model 3. Für Model 3 gibt es noch keinen Android-Emulator; MAME spielt einen Teil der Model-2-Spiele, und über *Andere App…* lässt sich jeder andere wählen.

**3DS-Pakete** (`.bcci`, `.bcxi`, `.bcia`: ein Spiel mit Update und DLC in einer Datei) brauchen Azahar 2127 oder neuer. Der Launcher prüft, welches der installierten Azahar sie öffnen kann, und nimmt dieses; kann es keines, bittet er um ein Update. **Verschlüsselte 3DS-Spiele** öffnet nur AzaharPlus; ist es installiert, starten sie also dort, egal was in der Liste des Packs steht. Ein `fds`-Ordner wird zu einer eigenen Seite, *Famicom Disk System*, direkt nach dem NES; er nutzt die NES-Emulatoren, und Spielzeit und Favoriten von der NES-Seite bleiben erhalten. **Peanuts Native** (Switch): Lege die `.nutshell`-Dateien, die es für seine Spiele anlegt, oder `.nup`-Dateien in den Ordner `switch`; sie öffnen in Peanuts, alle anderen Switch-Spiele behalten deinen üblichen Emulator.

Pakete wie Pegasus G benennen ihre Sammlungen oft auf Chinesisch: 光枪街机 (Lightgun-Arcade), 竖版飞机 (vertikale Shoot 'em ups), 街霸 (Street Fighter), 合金弹头 (Metal Slug), 拳皇 (King of Fighters), 塞班 (Symbian), 步步高 (BBK), 原生 (native Android-Spiele). Eine Sammlung, deren Name eines dieser Wörter oder sein englisches Gegenstück enthält, bekommt das passende Symbol und den passenden Hintergrund; bringt sie keine Startzeile mit, bekommt sie anhand des Namens auch einen Standard-Emulator (FinalBurn Neo für die Arcade-Arten).

### Gemischte Ordner – und was einen eigenen Ordner braucht

Du kannst auch alles in einen einzigen Ordner werfen. Für jede Datei fragt der Launcher der Reihe nach:

1. **Hast du selbst gesagt, für welche Konsole sie ist?** (siehe den letzten Absatz unten)
2. **Verrät es der Ordnername?**
3. **Gehört der Dateityp nur zu einer Konsole?** (rechte Spalte oben)
4. **Was sagt die Datei selbst?** Bei Dateitypen, die sich mehrere Konsolen teilen, liest er ein paar Bytes am Anfang der Datei – das geht auch auf einer großen Karte schnell:
   - `.iso` – Discs für GameCube, Wii, PSP, PlayStation, Saturn, Mega-CD und 3DO tragen jeweils ihre eigene Kennung; eine PlayStation-Disc über 900 MB zählt als PS2.
   - `.rvz`, `.wia`, `.ciso` – der Disc-Header unterscheidet GameCube von Wii. (`.gcz` lässt sich nicht unterscheiden und zählt als GameCube.)
   - `.cue` – der erste Track der `.bin`, auf die sie verweist: PlayStation, Saturn, Mega-CD oder 3DO.
   - `.chd` – eine GD-ROM für Dreamcast oder eine PS2-DVD; CD-Images anderer Konsolen brauchen ihren Ordner.
   - `.zip` – ein einzelnes Spiel darin (bis zu vier Dateien), dessen Dateityp zu nur einer Konsole gehört, etwa eine `.gba` in einer `.zip`. Arcade-Sets aus vielen Teilen brauchen einen Arcade-Ordner.
   - `.m3u` – das, was ihre erste Disc ist.

Was danach immer noch unklar ist (etwa eine `.7z` oder die `.zip` eines Arcade-Spiels außerhalb eines Arcade-Ordners), fällt nicht einfach weg, sondern landet auf der Startseite in einem Ordner **Nicht erkannt**. Drück dort bei einem Spiel A oder Y und wähl einmal seine Konsole; die Wahl wird gespeichert, übersteht jeden neuen Scan und lässt sich mit Y → Für welche Konsole? → Zurücksetzen wieder aufheben. Bei PlayStation-Paaren aus `.cue` + `.bin` wird nur die `.cue` aufgeführt. Die [Problemübersicht](#nützliche-werkzeuge) zählt diese Dateien unter „Nicht erkannte Dateien“ und öffnet dir den Ordner.

*Warum:* Falsch raten ist schlimmer als gar nicht raten – ein PS2-Spiel, das als PSP-Spiel gilt, würde nicht starten. Deshalb entscheidet der Launcher nur, wenn Ordner, Dateityp oder der Header der Datei eine klare Antwort geben, und fragt dich beim Rest, statt ihn zu verstecken.

### Woher Namen, Bilder und Details kommen

Für jedes Spiel gewinnt die erste Quelle, die etwas zu bieten hat:

1. **Der eigene Ordner des Launchers `DuoLauncher/`** (siehe unten) – deine Korrekturen, KI-Übersetzungen, Genres und Reihen. Nichts hat Vorrang davor.
2. **Pegasus** – eine `metadata.pegasus.txt` im Spieleordner mit ihren Titeln, Beschreibungen, Bildern, Startzeilen und Disc-Listen. Später hinzukopierte Spiele ohne Eintrag erscheinen trotzdem.
3. **ES-DE / EmulationStation** – `gamelist.xml` neben den Spielen oder in `ES-DE/gamelists/` und Bilder in `downloaded_media/`.
4. **Bilder neben den Spielen** – `media/<file name without extension>/` oder ein gleichnamiges Bild in `covers/`, `images/` oder `boxart/`.
5. **RetroArch-Thumbnails.**
6. **Die eingebaute Spieltabelle** (3.860 bekannte Dateinamen) – offizieller englischer Titel, Genre und Reihe.
7. **Der Dateiname** selbst.

Hat ein Spiel Bilder aus mehreren Frontends, legt „Einstellungen“ → „Start und Bibliothek“ → „Bildquellen“ fest, welche zuerst kommt: Pegasus, ES-DE oder RetroArch-Vorschaubilder, in der Reihenfolge oben, solange Sie nichts ändern. Ein einzelnes Spiel kann eine andere Quelle nehmen: Y → „Spielinfos“ → „Bildquelle“; dort steht auch, was jede Quelle für dieses Spiel hat. Bilder aus Ihrem eigenen `DuoLauncher`-Ordner kommen immer zuerst. Eine vierte Quelle, *Bild mit dem Spielnamen*, nimmt `Zelda.png` neben `Zelda.gba` oder in einem Ordner `covers`, `images` oder `boxart` daneben als Cover.

Die Dateien anderer Frontends werden nur gelesen, nie verändert, sodass sich Pegasus, ES-DE und Duo Launcher dieselbe Karte teilen können.

*Warum:* Deine eigenen Änderungen sollen immer gewinnen – aber alles, was du oder ein anderes Frontend schon gesammelt habt, soll genutzt und nicht weggeworfen werden.

### Was im Ordner `DuoLauncher` liegt

Der Launcher legt seine eigenen Dateien in einem Ordner `DuoLauncher` im Hauptverzeichnis eines Speichers ab. Was zu einer Konsole gehört, liegt standardmäßig auf dem Speicher mit ihren Spielen (meist der SD-Karte); unter „Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „Speicherort der Daten“ lässt sich stattdessen alles auf die Karte oder in den internen Speicher legen (siehe [Einstellungen und Teilen](#einstellungen-und-teilen)). Cheat-Listen und Disc-Listen liegen immer im internen Speicher:

| Pfad | Was es ist |
|---|---|
| `DuoLauncher/<console>/metadata.txt` | Namen, Beschreibungen und englische Titel, die du oder die KI hinzugefügt habt (Pegasus-Format, siehe [Deine eigenen Spielinfos](#deine-eigenen-spielinfos)) |
| `DuoLauncher/<console>/media/<file name without extension>/` | Eigene oder heruntergeladene Logos, Cover und Hintergrundbilder |
| `DuoLauncher/<console>/genres.txt`, `series.txt` | Genre und Reihe jedes Spiels |
| `DuoLauncher/cheats/NDS/` | Die vollständigen NDS-Cheat-Listen (interner Speicher) |
| `DuoLauncher/m3u/` | Disc-Listen für Spiele mit mehreren Discs (interner Speicher) |
| `DuoLauncher/themes/` | Design-Pakete (auf jedem Speicher) |
| `DuoLauncher/backups/` | Sicherungen der Spielstände (auf der SD-Karte, wenn sie einen Ordner `DuoLauncher` hat) |
| `DuoLauncher/exports/` | Exportierte Konfigurationen und Designs |
| `DuoLauncher/profile/` | Die automatische Kopie deiner Einstellungen und deines Verlaufs (auf dem unter „Speicherort der Daten“ gewählten Speicher) |
| `DuoLauncher/catalog.tsv` | Eine Liste deiner ganzen Bibliothek, für deinen eigenen Gebrauch geschrieben |

Einstellungen wie der Aufbau der Startseite, Ordner, Emulatorwahl und Spielzeit werden in der App gespeichert, und eine Kopie davon hält sich in `DuoLauncher/profile/` von selbst auf dem neuesten Stand; „Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „Meine Konfiguration exportieren“ kann sie zusammen mit allem oben Genannten in einer Datei sichern (siehe [Einstellungen und Teilen](#einstellungen-und-teilen)).

## Deine eigenen Spielinfos

Leg einen Ordner `DuoLauncher` im Hauptverzeichnis der SD-Karte (oder des internen Speichers) an, um Namen, Beschreibungen und Bilder zu ergänzen oder zu korrigieren, ohne die Dateien anderer Frontends anzufassen. Was hier steht, hat Vorrang vor Pegasus, ES-DE und den Daten des Spiels selbst.

```
DuoLauncher/
  3DS/metadata.txt
  3DS/media/<file name without extension>/logo.png   (also cover.png, background.png)
  NDS/metadata.txt
```

`metadata.txt` verwendet das Pegasus-Format. Einträge werden über `file:` zugeordnet, bei in einen Emulator installierten 3DS-Spielen über `titleid:`:

```
game: 勇者派遣会社
titleid: 0004000000065600
description: …
```

Namen und Beschreibungen kannst du pro Sprache mit `name.<language>:` und `description.<language>:` angeben (`en`, `zh-CN`, `zh-TW`, `ja`, `ko`, `fr`, `es`, `de`, `it`, `pt`, `ru`; `zh` gilt für beide Chinesisch-Varianten). Sie werden verwendet, solange der Launcher in dieser Sprache läuft, sodass ein Ordner Spielern mehrerer Sprachen dienen kann:

```
game: 塞尔达传说 姆祖拉的假面
file: 塞尔达传说 姆祖拉的假面 汉化版.cci
name.en: The Legend of Zelda: Majora's Mask 3D
description.en: Link has three days before the moon falls on Termina…
```

## Designs

„Einstellungen“ → „Aussehen und Ton“ → „Design“ bietet sieben eingebaute Farbdesigns („Himmelblau“, „Kirschrot“, „Mintgrün“, „Traubenlila“, „Mandarine“, „Sakura-Rosa“, „Graphit“), **eigene Farben** (wähl eine Hauptfarbe und eine Hintergrundfarbe; alle Abstufungen für hellen und dunklen Modus werden daraus berechnet) und alle installierten Design-Pakete. Ein Design färbt beide Bildschirme, auch die Strichzeichnungen im Hintergrund des oberen Bildschirms. Bei den Farbdesigns bestimmt „Hintergrund-Tönung“ („Keine“, „Dezent“, „Normal“, „Kräftig“), wie viel der Farbe in Hintergründe und Karten fließt – bei „Keine“ bleiben Menüs und Knöpfe farbig, der Hintergrund aber neutral –, und „Hintergrund-Tiefe“ macht sie heller oder tiefer, im hellen wie im dunklen Modus. Das eingebaute Paket **Pixel** ist ein ganz eigener Look: Konsolen in Pixel-Art und Hintergründe mit Pixel-Himmel.

Ein Design-Paket ist ein Ordner (oder ein `.zip` davon, das beim ersten Gebrauch entpackt wird) in `DuoLauncher/themes/` auf der SD-Karte oder im internen Speicher. Alles darin ist optional; was ein Design weglässt, kommt aus dem eingebauten Aussehen – ein Design kann also auch nur aus ein paar Farben bestehen.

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

Zur Baumstruktur oben: `theme.txt` enthält Name, Autor und Farben; `consoles/` die Konsolenbilder, `backgrounds/` die Hintergründe für den oberen Bildschirm und `backgrounds/dark/` die für den dunklen Modus. `music.ogg` läuft in Schleife auf der Startseite (die Einstellung „Hintergrundmusik“ erscheint, sobald ein Design Musik hat).

`theme.txt` besteht aus Zeilen der Form `key: value`: `color.<name>` für den hellen und `dark.color.<name>` für den dunklen Modus, mit Namen wie `accent`, `shelf-top`, `shelf-bottom`, `card`, `text`, `pill`, `footer`, `backdrop-paper` / `backdrop-ink` (die Strichzeichnungen oben) und `folder.<type>` für die Ordner der Startseite. `base-color: #RRGGBB` allein reicht schon für ein komplettes Farbschema. [themes/sakura](themes/sakura/theme.txt) ist ein vollständiges Beispiel, in dem jeder Schlüssel erklärt wird. „Einstellungen“ → „Spielstände, Übertragung, Teilen“ → „Aktuelles Design exportieren“ speichert alles, was du eingestellt hast, als Zip in `DuoLauncher/exports/`, das andere einfach in ihren eigenen Ordner `themes/` legen können; deine eigenen Bilder kommen unter `own/` mit.

## Selbst bauen

Kein Android Studio und kein Gradle nötig – nur die Kommandozeilen-Tools des Android SDK (build-tools 35, Plattform android-35) und JDK 17 oder neuer:

```powershell
powershell -File build.ps1            # builds DuoLauncher.apk
powershell -File build.ps1 -Install   # also installs over adb, grants file access and starts it
```

Die erste Zeile baut `DuoLauncher.apk`; mit `-Install` wird sie zusätzlich per adb installiert, bekommt Dateizugriff und wird gestartet. Ein Debug-Signaturschlüssel (`debug.keystore`) wird beim ersten Build erzeugt und nicht eingecheckt. `shot.ps1` schickt Tastendrücke über adb und speichert Screenshots beider Bildschirme – praktisch, wenn man an der Oberfläche arbeitet.

## Grafiken

`assets/consoles/<type>.png` (realistische Konsolen-, Kachel- und Genre-Symbole), `assets/consoles_classic/` (die früheren niedlichen Symbole, als WebP), `assets/consoles_old/` (die Symbole von vor 1.8.0) und `assets/backgrounds/<type>.jpg` (Scherenschnitt-Hintergründe in Strichzeichnung, mit eigenen Versionen für den dunklen Modus in `backgrounds/dark/`) wurden für dieses Projekt gemacht. Die Hintergründe sind in Graustufen gehalten, damit ein Farbdesign sie einfärben kann. Konsolen ohne eigenes Bild bekommen stattdessen eine gezeichnete Konsole.

## Hinweise zum Start der Emulatoren

- AzaharPlus akzeptiert nur eine Tree-URI unterhalb eines Ordners, auf den es schon Zugriff hat:
  `content://com.android.externalstorage.documents/tree/<volume>%3ARoms%2F3DS/document/<volume>%3ARoms%2F3DS%2F<file>`
- Citra MMJ: `org.citra.emu/org.citra.emu.ui.EmulationActivity` mit `-e GamePath <path>`.
- Citra MMJ (Leistungsmodus) ist derselbe Build, neu verpackt als `com.antutu.ABenchMark`; viele Android-Builds lassen diesen Paketnamen mit vollem CPU-/GPU-Takt laufen. Er wird nur angeboten, wenn dieses Paket wirklich Citra enthält.
- DraStic in der Fassung, die auf Retroid-Handhelds mitgeliefert wird, erwartet `-e GAMEPATH "/sf<path>"`; für unveränderte Builds gibt es die Variante „einfacher Pfad“.
- RetroArch: `com.retroarch.aarch64/...RetroActivityFuture` mit `-e ROM`, `-e LIBRETRO <core>` und `-e CONFIGFILE`. Die in der Startzeile genannte Konfigurationsdatei wird beibehalten: Auf dem Duo zeigt RetroArchs eigene `retroarch.cfg` Retroids Rahmen pro System in voller Größe, während Retroids bildschirmspezifische `retroarch1920x1080.cfg` die Spiele klein in einem TV-Rahmen darstellt.
- Dolphin (MMJR und offiziell): `.../ui.main.MainActivity` mit `--es AutoStartFile <path>`.
- ARMSX2, AetherSX2, Eden, PPSSPP und Mupen64Plus FZ bekommen das Spiel als schreibgeschützten Link `content://com.duo.launcher.rom/...` mit einer einmaligen Leseberechtigung und brauchen deshalb keinen eigenen Ordnerzugriff.
- Vita3K: `org.vita3k.emulator/.Emulator` mit dem String-Array-Extra `AppStartParameters = ["-r", "<title ID>"]`.
- Startzeilen aus Pegasus-Metadaten werden unverändert übernommen.

### Citra MMJ auf einem Handheld mit zwei Bildschirmen

Citra MMJ legt den Touchscreen standardmäßig auf das obere Display. Damit das Hauptbild oben liegt und die Bildschirmtasten verschwinden, beende Citra und trage in `/sdcard/citra-emu/config/config-mmj.ini` Folgendes ein:

```ini
[Controls]
input_overlay_hide = True
[Layout]
landscape_swap_screen = True
```

## Feedback

Duo Launcher entwickelt sich danach, wie er benutzt wird. Wenn etwas fehlt, unklar ist oder nicht funktioniert – oder wenn du ein Design gebaut hast, das sich zu teilen lohnt –, eröffne ein [Issue](https://github.com/GenKnot/DuoLauncher/issues).

## Lizenz

[MIT](LICENSE)
