<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png"><img src="docs/logo.png" alt="Duo Launcher" width="520"></picture></p>

# Duo Launcher

<p align="center"><a href="README.md">English</a> · <b>Français</b> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.ja.md">日本語</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.de.md">Deutsch</a> · <a href="README.it.md">Italiano</a> · <a href="README.pt.md">Português</a> · <a href="README.ru.md">Русский</a></p>

Un launcher de jeux à deux écrans pour la **Retroid Pocket Duo**, **AYN Thor**, **Anbernic RG DS** et les autres consoles portables Android dotées d'un second écran, dans l'esprit du menu d'accueil de la 3DS.
Indiquez-lui vos dossiers de ROM : il trouve les jeux, les range par console, par genre et par série, les affiche sur l'écran du bas avec leurs illustrations sur celui du haut, et lance chaque jeu dans l'émulateur de votre choix.
Les codes de triche sont intégrés aussi : quand un jeu n'en a aucun sur la console, il les télécharge depuis les grandes bases communautaires (Sharkive, libretro, CWCheat), vous laisse cocher ceux que vous voulez, traduit leurs noms dans la langue de l'interface d'une pression et les écrit là où l'émulateur les lit, si bien qu'ils fonctionnent dès le lancement du jeu.

**Téléchargement :** le dernier APK se trouve sur la [page des versions](https://github.com/GenKnot/DuoLauncher/releases/latest) (Android 11 ou plus récent). Installer une nouvelle version par-dessus l'ancienne conserve tous les réglages et votre temps de jeu.

## Pourquoi encore un launcher ?

Duo Launcher est né comme le launcher d'un joueur pour une console, et il évolue toujours à partir de la façon dont cette console sert vraiment au quotidien. Il repose sur quatre promesses :

1. **Il s'adapte à la bibliothèque que vous avez déjà** – quel que soit le frontend avec lequel vous l'avez montée, rien n'est à refaire. Pegasus et ES-DE sont lus dès aujourd'hui ; d'autres frontends suivront.
2. **L'IA quand vous le voulez, comme vous le voulez** – plusieurs services au choix, votre propre clé, un coût que vous voyez, et chaque fonction d'IA reste facultative.
3. **Les corvées sont faites pour vous** – codes de triche, illustrations, traductions, copie des fichiers, rangement.
4. **Tout se façonne à votre goût** – un choix pour presque chaque détail, et tout ce qui affiche quelque chose peut être désactivé.

En plus de trouver vos jeux et de les lancer, voici à quoi ces promesses mènent :

- **Les codes de triche, du téléchargement à la première image.** Quand un jeu n'a aucun code sur la console, il va les chercher dans les grandes bases de la communauté – Sharkive pour la 3DS, libretro pour la NDS et la GBA, CWCheat pour la PSP –, vous laisse cocher uniquement ceux que vous voulez, traduit leurs noms dans votre langue en une touche (avec une clé d'IA, il reprend même les noms officiels des personnages et des objets du jeu) et les écrit dans les fichiers de codes propres à chaque émulateur : Azahar et Citra, DraStic, PPSSPP et RetroArch. Voir [Codes de triche](#codes-de-triche).
- **Une IA qui connaît votre bibliothèque.** Maintenez R et demandez à quoi jouer ensuite, comment venir à bout d'un boss ou de quoi parle une histoire : elle répond à partir des jeux que vous avez vraiment. La même IA traduit les noms et les descriptions des jeux, range chacun dans un genre et une série, et dessine les jaquettes, logos et fonds qui manquent. Elle passe par le service que *vous* choisissez, avec votre propre clé, et chaque requête est comptée dans les paramètres avec un coût estimé. Voir [Votre compagnon IA](#votre-compagnon-ia) et [IA](#ia).
- **Tout se règle depuis le téléphone.** Activez le transfert Wi-Fi et un QR code apparaît sur l'écran du haut. Scannez-le : une page dans la langue de votre téléphone vous permet d'envoyer des jeux, de taper les clés d'API sur un vrai clavier, d'importer et d'exporter des configurations et de télécharger des sauvegardes – sans câble ni gestionnaire de fichiers. Voir [Outils pratiques](#outils-pratiques).
- **Votre collection, en vitrine.** Duo Library ouvre toute votre bibliothèque dans un navigateur, sur un ordinateur ou un téléphone, sous trois styles – celui de la console, une boutique sombre, et un musée avec une salle par console, des jaquettes encadrées et leurs cartels – et vous laisse renommer, trier, noter, ajouter des mémos, changer une jaquette en y glissant une image, ou modifier tout un lot de jeux d'un coup. Chaque modification est enregistrée sur la console. Voir [Duo Library](#duo-library--vos-jeux-dans-le-navigateur).
- **Vos parties, racontées.** Chaque mois et chaque année deviennent quelques belles pages : le total comparé au mois précédent, un calendrier des jours où vous avez joué, vos jeux, consoles et genres préférés, et si vous êtes plutôt lève-tôt ou couche-tard – le tout enregistrable en une seule image à partager, si vous le souhaitez. Chaque jeu a aussi son propre historique sur 30 jours. Voir [Jouer](#jouer).
- **Un seul endroit pour tout ce qui mérite un coup d'œil.** « Problèmes détectés » rassemble les fichiers non reconnus, les consoles sans émulateur, les jeux sans jaquette et les doublons, et règle la plupart des cas sur place. Voir [Outils pratiques](#outils-pratiques).
- **Les données de chaque frontend, utilisées sans y toucher.** Il lit côte à côte les métadonnées et les images de Pegasus et d'ES-DE, range ses propres ajouts dans son dossier `DuoLauncher` et ne réécrit jamais les fichiers d'un autre frontend : tous peuvent partager la même carte. Voir [D'où viennent les noms, les images et les détails](#doù-viennent-les-noms-les-images-et-les-détails).
- **Cinq interfaces dans un seul launcher.** *Duo Launcher 1*, c'est le mur de dossiers colorés des débuts. *Duo Launcher 2* fait défiler de grandes tuiles page par page sous une rangée de boutons ronds, pendant que l'écran du haut montre la console, vos derniers jeux et quelques suggestions sur des vagues qui ondulent lentement. *Duo Launcher 3*, c'est du verre dépoli : un accueil façon tablette, avec un dock sur l'écran du bas et des widgets sur celui du haut. Le *Style PSP* aligne les consoles sur une rangée, avec leurs jeux suspendus en dessous, sur un ruban de lumière, et laisse la vidéo d'un jeu se fondre dans ce fond, son logo en dessous. L'*Accueil console portable* est sobre et blanc, comme le menu d'accueil d'une console portable : seule la jaquette ou la console choisie au milieu de l'écran du haut, et derrière, des vagues en S qui ondulent lentement. On change quand on veut dans « Paramètres → Apparence et son → Style de l'interface » – dossiers, jeux et réglages restent tels quels. Voir [Apparence](#apparence).
- **À votre goût, jusque dans les détails.** Cinq styles d'interface, palettes de couleurs avec leur propre teinte et leur propre profondeur, packs de thèmes à partager (dont un en pixel art, fourni d'office), modes clair et sombre, votre propre image et votre couleur pour n'importe quelle tuile, taille du texte, marge des jaquettes, règles pour nettoyer les noms, votre propre ordre des jeux, emplacement des données, et Duo Lite pour alléger chaque écran. Toute votre configuration peut être exportée dans un seul fichier et passée à un ami – sans vos clés ni votre historique de jeu. Voir [Apparence](#apparence) et [Thèmes](#thèmes).
- **Rangé par série, pas seulement par console.** Ys, Castlevania, Super Robot Wars … chaque jeu rejoint le reste de sa série et se voit attribuer l'un des 14 genres, grâce à la table de jeux intégrée ou à l'IA. Voir [Genres et séries](#genres-et-séries).

Et quelques idées qui le traversent de bout en bout :

- **Deux écrans, deux rôles.** L'écran du bas sert à choisir : de grands dossiers, une grille, une liste, des menus. L'écran du haut sert à regarder : la console sur son propre fond illustré, le logo d'un jeu sur sa jaquette, un aperçu vidéo, votre temps de jeu, une note pour vous-même ou une conversation avec l'IA. Rien n'a à partager la place avec autre chose.
- **La manette d'abord.** Tout fonctionne sans toucher l'écran : un clavier pensé pour la croix directionnelle, des directions qu'on maintient pour continuer à défiler, L / R pour tourner les pages, L maintenu pour chercher à la voix, R maintenu pour parler à l'IA. Le tactile marche aussi, mais il n'est jamais obligatoire.
### Aux côtés des autres frontends

| | Duo Launcher | Autres frontends |
|---|:-:|:-:|
| Codes de triche téléchargés, choisis, traduits et installés pour chaque émulateur | ✅ | rare |
| IA intégrée qui connaît votre bibliothèque | ✅ | rare |
| Configuration depuis le téléphone en Wi-Fi, avec un QR code | ✅ | rare |
| Toute la bibliothèque dans un navigateur, sous trois styles, modifiable | ✅ | rare |
| Bilans de jeu mensuels et annuels, enregistrés en image | ✅ | rare |
| « Problèmes détectés » | ✅ | rare |
| Données Pegasus et ES-DE lues côte à côte | ✅ | rare |
| Classement par série | ✅ | rare |
| Classement par genre | ✅ | fréquent |
| Liste des jeux et illustrations sur deux écrans | ✅ | fréquent |
| Temps de jeu et RetroAchievements | ✅ | fréquent |

Un aperçu approximatif, d'après ce que proposaient les autres frontends en novembre 2026. Beaucoup d'entre eux excellent dans ce qu'ils ont choisi de faire ; Duo Launcher met simplement ses efforts sur les points ci-dessus. Si quelque chose ici n'est plus à jour, signalez-le sur le [suivi des tickets](https://github.com/GenKnot/DuoLauncher/issues).

Suggestions et rapports de bugs sont les bienvenus sur le [suivi des tickets](https://github.com/GenKnot/DuoLauncher/issues).

## Points forts

- **Des codes de triche prêts à l'emploi** – des milliers de codes pour la 3DS, la NDS, la PSP, la GBA et tous les systèmes RetroArch, pris sur la console elle-même ou, quand un jeu n'en a pas, téléchargés depuis les grandes bases (Sharkive et MegaNTR pour la 3DS, libretro, SuperFW pour la GBA, CWCheat pour la PSP), où vous ne cochez que ceux qui vous intéressent. Les noms se traduisent dans votre langue d'une pression, chaque code se modifie, et tout est écrit dans les fichiers de triche de l'émulateur, pour fonctionner dès le lancement du jeu.
- **Un compagnon IA** – maintenez R n'importe où et parlez : il vous conseille parmi vos propres jeux, explique comment passer un passage difficile, raconte une histoire ou discute, tout simplement. Les réponses peuvent être lues à voix haute.
- **Duo Library dans votre navigateur** – toute la bibliothèque sur un ordinateur ou un téléphone, sous trois styles (Duo, boutique, musée), avec noms, genres, statut, notes, mémos et images modifiés sur place et enregistrés sur la console.
- **Deux écrans, un seul launcher** – on choisit sur l'écran du bas ; on voit logos, jaquettes, aperçus vidéo, temps de jeu et descriptions sur celui du haut.
- **Cinq styles d'interface** – Duo Launcher 1 (dossiers colorés), Duo Launcher 2 (grandes tuiles, la console mise en scène sur l'écran du haut, des vagues qui ondulent), Duo Launcher 3 (verre dépoli, un dock et des widgets sur l'écran du haut), Style PSP (consoles en rangée, jeux en dessous) et Accueil console portable (cartes blanches, une seule jaquette au centre, de lentes vagues en S). Un seul réglage, et la même bibliothèque change complètement de visage.
- **Tous les émulateurs au même endroit** – 3DS, NDS, GBA, GB/GBC, NES, SNES, N64, GameCube, Wii, Mega Drive, PS1, PS2, PSP, PS Vita et Switch, plus de 30 consoles et plateformes plus anciennes (de la Master System à la Dreamcast, PC Engine, Neo Geo, WonderSwan, Atari, DOS, PICO-8, J2ME, EasyRPG, PS3, Xbox, Xbox 360, Wii U, Symbian, MSX, OpenBOR, PC-98, Amiga, C64, ScummVM…), avec l'arcade répartie en dossiers pistolet optique, shoot 'em up, Street Fighter, Metal Slug et King of Fighters, et un émulateur choisi par console ou par jeu. Les jeux sur plusieurs disques n'apparaissent qu'une fois.
- **Rangé pour vous** – chaque jeu est classé dans l'un des 14 genres et dans sa série (Ys, Castlevania, Super Robot Wars …). L'accueil présente votre bibliothèque par console, par genre ou par série, et des dossiers intelligents tiennent à jour « Ajoutés récemment », « En cours », « À faire », « Terminé » et « Les mieux notés ».
- **Pas seulement la Duo** – il tourne aussi sur d'autres consoles portables Android à deux écrans, comme l'AYN Thor, l'Anbernic RG DS et la RG DDS. L'écran du bas s'adapte à sa largeur, si bien qu'un écran plus carré ou plus étroit garde tout à sa place ; si l'écran du haut est plus haut que du 16:9 (le 4:3 de la RG DS), illustrations et textes s'affichent en plus grand et au centre au lieu de s'entasser en haut. Si les deux écrans s'affichent à l'envers, « Inverser les écrans » remet les choses en ordre, et les jeux à un seul écran peuvent s'ouvrir sur l'écran de votre choix.
- **Complète ce qui manque** – de vraies jaquettes tirées des collections de vignettes libretro, les titres officiels en anglais, et des jaquettes, logos et fonds dessinés par IA dans le style du launcher. Une seule pression complète tout ce qui manque à un jeu ; chaque collection en ligne peut être désactivée, et les téléchargements peuvent passer par le miroir jsDelivr là où GitHub est lent ou bloqué.
- **Pensé pour une console portable** – économiseur d'écran sans risque pour l'OLED, transfert Wi-Fi depuis un navigateur, sauvegarde des parties, statistiques de jeu avec bilans mensuels et annuels, progression RetroAchievements, vue d'ensemble du stockage, et un écran d'accueil prêt en une seconde.
- **À votre goût** – cinq styles d'interface, thèmes de couleurs et packs de thèmes, modes clair et sombre, taille du texte, marge des jaquettes, une page de paramètres comme sur une console, et des configurations à exporter et partager. 11 langues d'interface.

## Captures d'écran

<p align="center"><img src="docs/screenshots/light-dark.png" alt="Light and dark mode"></p>

### Styles d'interface

<table>
  <tr>
    <th>Duo Launcher 2</th>
    <th>Duo Launcher 2 en mode sombre</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style2.png" alt="Duo Launcher 2"></td>
    <td><img src="docs/screenshots/zh_style2_dark.png" alt="Duo Launcher 2 en mode sombre"></td>
  </tr>
  <tr>
    <th>Duo Launcher 2 : un jeu</th>
    <th>Paramètres → Style de l'interface</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style2_game.png" alt="Duo Launcher 2 : un jeu"></td>
    <td><img src="docs/screenshots/zh_style_settings.png" alt="Paramètres → Style de l'interface"></td>
  </tr>
  <tr>
    <th>Style PSP</th>
    <th>Style PSP : un jeu</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_style_psp.png" alt="Style PSP"></td>
    <td><img src="docs/screenshots/zh_style_psp_game.png" alt="Style PSP : un jeu"></td>
  </tr>
</table>

### Duo Library

Elle s'ouvre sur un ordinateur ou un téléphone connecté au même Wi-Fi. Une seule bibliothèque, trois styles : celui de la console, une boutique sombre et un musée. Voir [Duo Library](#duo-library--vos-jeux-dans-le-navigateur).

<table>
  <tr>
    <th>Style Duo : la console sur son propre fond</th>
    <th>Style Boutique : fond sombre, grandes jaquettes, temps de jeu au compteur</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_duo.png" alt="Style Duo : la console sur son propre fond"></td>
    <td><img src="docs/screenshots/zh_web_store.png" alt="Style Boutique : fond sombre, grandes jaquettes, temps de jeu au compteur"></td>
  </tr>
  <tr>
    <th>Style Musée : vos jeux les plus joués sur des socles</th>
    <th>Une salle par console, jaquettes encadrées et cartels</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_museum.png" alt="Style Musée : vos jeux les plus joués sur des socles"></td>
    <td><img src="docs/screenshots/zh_web_hall.png" alt="Une salle par console, jaquettes encadrées et cartels"></td>
  </tr>
  <tr>
    <th>Chaque jeu : détails, modifications, changement d'images</th>
    <th>Sur un téléphone</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_web_detail.png" alt="Chaque jeu : détails, modifications, changement d'images"></td>
    <td><img src="docs/screenshots/zh_web_phone.png" alt="Sur un téléphone"></td>
  </tr>
</table>

### Bilans de jeu mensuels et annuels

<table>
  <tr>
    <th>Le mois en un coup d'œil, et votre jeu préféré</th>
    <th>Chaque jour du mois</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_report.png" alt="Le mois en un coup d'œil, et votre jeu préféré"></td>
    <td><img src="docs/screenshots/zh_report_days.png" alt="Chaque jour du mois"></td>
  </tr>
  <tr>
    <th>Consoles et genres</th>
    <th>Votre façon de jouer : lève-tôt ou couche-tard</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_report_consoles.png" alt="Consoles et genres"></td>
    <td><img src="docs/screenshots/zh_report_habits.png" alt="Votre façon de jouer : lève-tôt ou couche-tard"></td>
  </tr>
  <tr>
    <th colspan="2">Enregistré en une seule image, prête à partager</th>
  </tr>
  <tr>
    <td colspan="2" align="center"><img src="docs/screenshots/zh_report_share.jpg" width="38%" alt="Enregistré en une seule image, prête à partager"></td>
  </tr>
</table>

### Les codes de triche, du téléchargement à la première image

<table>
  <tr>
    <th>Choisir les codes avant l'import, noms traduits</th>
    <th>Codes 3DS, traduits d'une pression</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheat_pick.png" alt="Choosing cheats"></td>
    <td><img src="docs/screenshots/zh_cheats.png" alt="3DS cheats"></td>
  </tr>
  <tr>
    <th>Codes NDS pour DraStic, base de données chinoise</th>
    <th>Codes RetroArch (GBA)</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheats_nds.png" alt="NDS cheats"></td>
    <td><img src="docs/screenshots/zh_cheats_gba.png" alt="GBA cheats"></td>
  </tr>
  <tr>
    <th>Modifier, ajouter, télécharger</th>
    <th>Renommer ou supprimer un code</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_cheat_menu.png" alt="Cheat menu"></td>
    <td><img src="docs/screenshots/zh_cheat_edit.png" alt="Edit a cheat"></td>
  </tr>
</table>

### Historique de jeu, Problèmes détectés, Wi-Fi et vos données

<table>
  <tr>
    <th>Les 30 derniers jours d'un jeu, nombre de parties, plus longue session</th>
    <th>« Problèmes détectés » : tout ce qui mérite un coup d'œil</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_play_history.png" alt="Les 30 derniers jours d'un jeu, nombre de parties, plus longue session"></td>
    <td><img src="docs/screenshots/zh_problems.png" alt="« Problèmes détectés » : tout ce qui mérite un coup d'œil"></td>
  </tr>
  <tr>
    <th>Wi-Fi : scannez le code avec un téléphone</th>
    <th>Où sont rangées les données du launcher, avec une copie automatique</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_wifi_qr.png" alt="Wi-Fi : scannez le code avec un téléphone"></td>
    <td><img src="docs/screenshots/zh_data_home.png" alt="Où sont rangées les données du launcher, avec une copie automatique"></td>
  </tr>
</table>

### Autres captures

<table>
  <tr>
    <th>Réglages façon 3DS</th>
    <th>Réglages en mode sombre</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_settings.png" alt="Réglages façon 3DS"></td>
    <td><img src="docs/screenshots/en_settings_dark.png" alt="Réglages en mode sombre"></td>
  </tr>
  <tr>
    <th>Utilisation et coût de l'IA</th>
    <th>Exporter et importer la configuration</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_ai_usage.png" alt="Utilisation et coût de l'IA"></td>
    <td><img src="docs/screenshots/en_config.png" alt="Exporter et importer la configuration"></td>
  </tr>
  <tr>
    <th colspan="2">Illustrations dessinées pour le mode sombre</th>
  </tr>
  <tr>
    <td colspan="2" align="center"><img src="docs/screenshots/en_dark_home.png" width="50%" alt="Illustrations dessinées pour le mode sombre"></td>
  </tr>
  <tr>
    <th>Accueil par genre, avec les icônes de genre en pâte à modeler</th>
    <th>Accueil par série</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_genres.png" alt="Home by genre, with clay genre icons"></td>
    <td><img src="docs/screenshots/zh_series.png" alt="Home by series"></td>
  </tr>
  <tr>
    <th>Genre et série sur la page du jeu</th>
    <th>Note, Demander à l'IA, statut, comment jouer, sauvegardes</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_game_series.png" alt="Genre and series on the game page"></td>
    <td><img src="docs/screenshots/zh_game_menu.png" alt="Note, Ask AI, status, how to play, saves"></td>
  </tr>
  <tr>
    <th>Clavier à la manette ; les titres anglais marchent aussi</th>
    <th>Demander à l'IA à quoi jouer</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_keyboard.png" alt="Gamepad keyboard; English titles match too"></td>
    <td><img src="docs/screenshots/zh_ai_chat.png" alt="Ask the AI what to play"></td>
  </tr>
  <tr>
    <th>Outils IA : séries, suggestions, stockage, rappel de pause</th>
    <th>Stockage : taille par console, gros jeux jamais lancés</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_tools_ai.png" alt="AI tools: series, picks, storage, break reminder"></td>
    <td><img src="docs/screenshots/zh_storage.png" alt="Storage: size per console, unplayed big games"></td>
  </tr>
  <tr>
    <th>Page du jeu avec aperçu vidéo</th>
    <th>Logo, jaquette ou vidéo, jeu par jeu</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_game.png" alt="Game page"></td>
    <td><img src="docs/screenshots/en_menu.png" alt="Game menu"></td>
  </tr>
  <tr>
    <th>Vue en liste</th>
    <th>Statistiques de jeu</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_list.png" alt="List view"></td>
    <td><img src="docs/screenshots/en_stats.png" alt="Play statistics"></td>
  </tr>
  <tr>
    <th>Thèmes de couleurs</th>
    <th>Les couleurs du thème s'appliquent aux fonds</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_themes.png" alt="Theme menu"></td>
    <td><img src="docs/screenshots/en_pink.png" alt="Pink theme"></td>
  </tr>
  <tr>
    <th>Mode sombre</th>
    <th>Mode sombre</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_d3ds.png" alt="Dark mode, 3DS"></td>
    <td><img src="docs/screenshots/en_dstats.png" alt="Dark mode, statistics"></td>
  </tr>
  <tr>
    <th>Transfert Wi-Fi</th>
    <th>Outils de rangement</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_wifi.png" alt="Wi-Fi transfer"></td>
    <td><img src="docs/screenshots/en_tools.png" alt="Tools"></td>
  </tr>
  <tr>
    <th>GameCube, avec Dolphin</th>
    <th>Maintenir A pour déplacer un dossier</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_gamecube.png" alt="GameCube"></td>
    <td><img src="docs/screenshots/zh_move.png" alt="Moving a folder"></td>
  </tr>
  <tr>
    <th>Détails du jeu : taille, disques, captures</th>
    <th>Traduire tous les codes d'un coup</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/zh_details.png" alt="Game details"></td>
    <td><img src="docs/screenshots/zh_tools.png" alt="Tools"></td>
  </tr>
  <tr>
    <th>Économiseur d'écran (sans risque pour l'OLED)</th>
    <th>11 langues</th>
  </tr>
  <tr>
    <td><img src="docs/screenshots/en_saver.png" alt="Screensaver"></td>
    <td><img src="docs/screenshots/en_lang.png" alt="Languages"></td>
  </tr>
</table>

## Prise en main

1. **Installez l'APK** depuis la [page des versions](https://github.com/GenKnot/DuoLauncher/releases/latest) et ouvrez-le.
2. **Suivez le guide de bienvenue.** Au premier lancement, un court guide vous accompagne dans la configuration, une page à la fois :
   - **« Vos anciens réglages et votre historique ont été trouvés »** – affiché en premier, et seulement quand la copie automatique du launcher se trouve sur un stockage (après une réinstallation, ou sur une nouvelle console avec la même carte). « Les récupérer » vous laisse choisir ce qui revient, comme dans « Importer une configuration » ; « Repartir de zéro » poursuit le guide normalement. Voir [Paramètres et partage](#paramètres-et-partage).
   - **La langue.**
   - **Les autorisations**, toutes sur une seule page : l'accès aux fichiers (pour trouver vos jeux), l'accès aux données d'utilisation (pour que le temps de jeu ne compte que le temps où un jeu est vraiment à l'écran) et le rôle d'écran d'accueil, marqué « facultatif ». Cette page se trouve aussi dans « Paramètres → Système → Autorisations ».
   - **« Ce qui a été trouvé »** – combien de consoles et de jeux l'analyse a repérés, et où elle a cherché : le dossier `Roms` à la racine de chaque support, plus les dossiers que vous avez ajoutés. Si l'analyse n'est pas finie, la page le dit et se complète dès qu'elle l'est. Une porte mène aux [« Problèmes détectés »](#outils-pratiques) pour tout ce qu'elle n'a pas su classer.
   - **« IA (facultatif) »** – ce que font les fonctions d'IA, et le fait que vous payez au service choisi ce que vous utilisez. Ensuite : « Saisir les clés sur un téléphone (Wi-Fi) », « Configurer sur la console » ou « Plus tard ».
   - **« Les boutons »** – à quoi sert chacun, sur une seule page.

   Chaque page propose « Passer le guide », et B revient à la page précédente. « Paramètres → Système → Revoir le guide de bienvenue » le relance.
   *Pourquoi :* les premières minutes décident si le launcher paraît logique, et un nouveau joueur ne devrait pas avoir à lire cette page pour en arriver là. Voir tout de suite le nombre de jeux trouvés répond aussi à la première question que tout le monde se pose (« il a bien trouvé mes jeux ? »). Ceux qui savent déjà ce qu'ils font peuvent le passer depuis n'importe quelle page.
3. **Laissez-le trouver vos jeux.** Tout dossier `Roms` sur le stockage interne ou une carte SD est détecté tout seul. D'autres dossiers s'ajoutent dans « Paramètres → Accueil et bibliothèque → Dossiers de jeux ». Les consoles sont reconnues d'après le nom des dossiers (`gba`, `Nintendo DS`, `psx` …) et l'extension des fichiers.
4. **Choisissez les émulateurs** là où vous voulez autre chose que celui par défaut : appuyez sur Y sur un dossier de console pour toute la console, ou sur un jeu pour ce jeu seulement. Seuls les émulateurs installés sont proposés.
5. **Facultatif : ajoutez une clé d'IA** dans « Paramètres → IA et voix → Services IA et clés » – sur la console, ou plus confortablement depuis un ordinateur ou un téléphone en Wi-Fi (« Paramètres → Sauvegardes, transfert, partage → Transfert Wi-Fi », ou « Saisir sur un ordinateur ou un téléphone (page Wi-Fi) » dans ce même menu). Tout, sauf les fonctions d'IA, marche sans.
6. **Facultatif : faites-en votre écran d'accueil** (« Paramètres → Système → Définir comme écran d'accueil (au démarrage) ») pour qu'il se lance au démarrage de la console. La tuile « Accueil Android » ramène toujours à l'écran d'accueil du système.

## Les bases

**L'accueil** (écran du bas) contient vos dossiers de consoles et quelques tuiles intégrées : « Continuer » (pour reprendre directement le dernier jeu), « Joués récemment », « Favoris », « Nouveau dossier », « Rechercher », « Statistiques », « Stockage », « À quoi jouer ? », « Paramètres » et « Accueil Android ». SELECT fait basculer l'accueil entre consoles, genres et séries.

**Un dossier** affiche ses jeux sous forme de grille de jaquettes. X réduit la taille des jaquettes, et une pression de plus transforme la grille en liste avec les noms, le temps de jeu et la date de la dernière partie. SELECT trie (« Par défaut », « Nom », « Joués récemment », « Les plus joués ») et peut n'afficher que les versions en chinois simplifié, en chinois traditionnel ou en anglais. L2 / R2 sautent à l'initiale précédente ou suivante – les titres chinois comptent selon l'initiale de leur pinyin. « Paramètres → Apparence et son → Grille des jeux » règle le nombre de jeux par ligne (1 à 12, ou la liste), le nombre de lignes par écran (automatique, ou 3 à 7) et l'affichage du nom des jeux sous les images, dans tous les styles ; la taille choisie avec X est elle aussi gardée, et si X ne propose pas cette taille, il repart de la plus proche. « Tuiles par ligne (accueil) » fait de même pour l'accueil : « Auto » garde la disposition propre au style, et moins il y a de tuiles par ligne, plus elles sont grandes. *Pourquoi :* certains veulent de grandes jaquettes, d'autres un maximum de jeux sur un écran, et le style Duo Launcher 1 n'affichait aucun nom sous ses jaquettes. Des joueurs à la vue plus faible demandaient aussi des tuiles plus grandes sur l'accueil.

**L'écran du haut** suit ce qui est sélectionné : une console sur son fond, avec son nombre de jeux et son émulateur ; le logo d'un jeu sur sa jaquette floutée, avec sa console, son genre · sa série, son émulateur, son temps de jeu et une courte description, un aperçu vidéo au bout d'un instant, ou l'image de l'endroit où vous vous étiez arrêté. Y → Infos du jeu → *Description* affiche la description entière sur l'écran du haut ; haut/bas ou le stick la font défiler.

**Y** ouvre le menu de ce qui est sélectionné. Sur un jeu, il reste court, et ce qui sert moins souvent se trouve une porte plus loin : émulateur, favori, ajouter à un dossier / retirer d'un dossier, Codes de triche ›, Aide de l'IA › (demander à l'IA, comment jouer), Infos du jeu › (détails, genre, statut et note sur cinq, Historique de jeu, note, ce que montre l'écran du haut, Images IA pour ce jeu) et Plus › (sauvegardes, marquer comme vu, masquer, supprimer le fichier). Sur un dossier de console : émulateur par défaut, renommer, Fusionner les dossiers ›, tout marquer comme vu, masquer. Sur une tuile intégrée : nom, couleur, icône et fond. La ligne sélectionnée s'explique elle-même en une phrase au bas du menu.

*Pourquoi :* un menu de quinze lignes est difficile à lire sur une console portable. Les portes gardent les lignes de tous les jours au premier plan, et l'aide d'une ligne évite de deviner ce que fait une entrée avant d'appuyer dessus.

**Supprimer le fichier** (Y → Plus) demande d'abord confirmation, avec la taille du jeu et le rappel que les sauvegardes sont conservées ; le curseur part sur « Annuler », si bien que deux appuis trop rapides sur A ne suppriment rien. Un jeu sur plusieurs disques perd tous ses fichiers d'un coup, et un jeu supprimé depuis une liste de « Problèmes détectés » (« Jeux en double », par exemple) disparaît aussitôt de cette liste.

*Pourquoi :* les doublons et les jeux terminés se rangent sans ordinateur.

**Astuces affichées une seule fois.** La première fois qu'une fonction est à portée de main, une ligne apparaît juste au-dessus de la légende des boutons, sur l'écran du bas. Elle ne s'affiche qu'une fois, et s'efface au bout d'environ neuf secondes ou dès que vous appuyez sur une touche (sauf pendant les deux premières secondes environ, pour qu'elle ne disparaisse pas avant que vous ayez pu la lire ; la touche fait quand même son travail). Il y en a quatre pour l'instant :

- sur l'accueil : maintenir A pour prendre une tuile et la déplacer, Y pour les options de cette tuile ;
- de retour sur l'accueil après avoir quitté un dossier : SELECT affiche l'accueil par console, par genre ou par série ;
- sur un jeu dans un dossier de console, avec le tri par défaut : maintenir A pour placer le jeu où vous voulez, Y pour l'émulateur, les codes de triche, les sauvegardes et plus ;
- dans le dossier « Non reconnus » : appuyer sur A sur un fichier pour indiquer sa console.

« Paramètres → Système → Astuces sur les nouveautés » les désactive, et « Revoir toutes les astuces » fait revenir celles que vous avez déjà vues.
*Pourquoi :* maintenir A pour déplacer, ou SELECT sur l'accueil, passent facilement inaperçus et ne se devinent pas. Une ligne au moment où l'on peut s'en servir se retient mieux qu'un manuel, et une fois suffit : une astuce qui revient sans cesse devient du bruit.

**Les nouveautés, une fois.** La première fois que vous ouvrez une nouvelle version, le launcher vous demande si vous voulez jeter un œil aux nouveautés ; la liste tient en une ligne par changement, et la ligne du dessous indique où trouver celui sur lequel vous êtes. « Passer » ou B la ferme, et la question ne revient plus pour cette version. « Paramètres → Système → Nouveautés après mise à jour » désactive la question, et « Nouveautés », au même endroit, rouvre la liste quand vous voulez.

### Commandes

| Bouton | Action |
|---|---|
| Croix / stick gauche | Se déplacer ; maintenir pour continuer |
| Gauche / droite, L / R dans une liste ou un menu | Une page à la fois |
| A | Ouvrir / jouer ; maintenir A sur un dossier de l'accueil, ou sur un jeu dans un dossier de console, pour le prendre et le déplacer ; pendant le déplacement, X prend d'autres tuiles pour les déplacer ensemble |
| B | Retour |
| L / R | Sur l'accueil : une page à la fois (dans le style PSP : la console suivante). Dans une console : console précédente / suivante (dans les paramètres : catégorie) ; dans une liste de jeux, ils peuvent tourner les pages à la place (« Paramètres → Jeu → Boutons → L/R dans une liste → Tourner la page »), L2 / R2 changent alors de console |
| Maintenir L | Recherche vocale |
| Maintenir R | Parler à l'IA (relâcher R ne change jamais de console) |
| L2 / R2 | Sur l'accueil : la première / la dernière tuile. Dans une liste de jeux : initiale précédente / suivante |
| X | Taille des jaquettes, puis vue en liste |
| Y | Menu du jeu, du dossier ou de la tuile sélectionné |
| START | Paramètres (depuis n'importe où sur l'accueil, même si la tuile « Paramètres » est masquée) ; dans une liste de jeux, il lance le jeu, ouvre son menu ou ouvre les paramètres, au choix dans « Paramètres → Jeu → Boutons » ; dans un menu, comme A |
| SELECT | Sur l'accueil : consoles / genres / séries ; dans un dossier : tri et filtre de langue |
| R3 | Recherche |
| Dans le clavier de recherche | A saisit, B efface, X espace, Y clavier système, SELECT vide le champ, START ou R3 valide, maintenir L pour parler |
| Dans la discussion avec l'IA | Maintenir R pour parler, Y pour écrire, X pour une nouvelle discussion, SELECT pour l'historique, L2 / R2 pour remonter, B pour fermer ; la croix et A choisissent parmi les jeux en dessous |

Tout marche aussi au toucher : touchez pour sélectionner, touchez encore pour ouvrir, faites glisser pour défiler, et touchez les pastilles en haut à la place de L, R, X, SELECT ou de la recherche. A/B et X/Y peuvent être inversés pour une validation façon Nintendo ou Xbox (« Paramètres → Jeu → Boutons »).

## Votre bibliothèque

- **Trouve vos jeux tout seul.** Le stockage interne et les cartes SD sont fouillés à la recherche de dossiers `Roms` ; d'autres s'ajoutent dans « Paramètres → Accueil et bibliothèque → Dossiers de jeux ». La dernière analyse est mise en cache : l'accueil est prêt en une seconde, et l'analyse suivante tourne discrètement en arrière-plan. La toute première analyse, ou celle qui suit l'import d'une configuration, n'a rien en cache à montrer : l'écran de chargement indique alors le dossier lu et le nombre de jeux trouvés, pour qu'une grosse carte sur une console plus lente n'ait jamais l'air bloquée.
- **Consoles** – 3DS, NDS, GBA (ainsi que les dossiers GBA vibration et GBA modifiés), GBC, GB, NES, SNES, N64, GameCube, Wii, Mega Drive, PlayStation 1/2/3, PSP, PS Vita et Switch, avec aussi des illustrations pour PS4, PS5, Xbox 360 et Xbox Series. Toutes les autres consoles du pack Pegasus G sont reconnues elles aussi : Virtual Boy, Master System, Game Gear, 32X, Mega-CD, Saturn, Dreamcast, NAOMI, PC Engine et son CD, PC-FX, Neo Geo CD, Neo Geo Pocket Color, WonderSwan et WonderSwan Color, Pokémon Mini, Atari Lynx, Atari 2600, Game & Watch, 3DO, DOS et arcade.
- **Les jeux multi-disques n'en font qu'un.** `Disc A/B`, `Disc 1/2`, `CD1/CD2`, `(Disc 2 of 3)` dans un même dossier, ou une liste `files:` de Pegasus, deviennent une seule entrée. RetroArch et DuckStation reçoivent une playlist `.m3u` des disques, pour changer de disque en cours de partie.
- **Jeux et applications Android** – les jeux installés ont automatiquement leur propre dossier ; les autres applications (vidéo, navigateur …) peuvent être ajoutées à un dossier « Applications ». Beaucoup de jeux, surtout les versions chinoises, ne se déclarent pas comme jeux et se retrouvaient parmi les applis. *Repérer les jeux Android automatiquement* (« Paramètres → Accueil et bibliothèque », activé par défaut) les reconnaît à leur moteur (Unity, Unreal, Cocos, Godot, SDL …) ou à leur studio et les range dans Jeux Android. S'il se trompe, Y → *Déplacer vers Applis* ou *Déplacer vers Jeux Android* corrige, et ce choix est retenu. Les émulateurs et les autres frontends (Pegasus G, ES-DE, Daijishou …) n'entrent dans aucun des deux dossiers d'eux-mêmes, puisque leurs jeux sont déjà ici ; mais Paramètres → Accueil et bibliothèque → Choisir les applications à afficher les liste aussi, pour qui veut quand même les ouvrir depuis le lanceur.
- **Raccourcis** – les jeux sans fichier à eux (jeux Steam et Windows dans Winlator, jeux PC diffusés avec DroidDeck ou Moonlight, une page web) s'ajoutent en raccourcis et se rangent dans un dossier Raccourcis. La tuile *Nouveau* (*Nouveau raccourci*), la tuile *Ajouter un raccourci* dans le dossier, ou « Paramètres → Accueil et bibliothèque → Ajouter un raccourci depuis une appli » listent les applis capables d'en créer. Si Duo Launcher est l'écran d'accueil par défaut, *Ajouter à l'écran d'accueil* dans ces applis arrive ici aussi. Y → *Retirer ce raccourci* en supprime un. *Pourquoi :* ces jeux ne se lançaient que depuis leur propre appli ; ils sont maintenant rangés avec le reste.
- **Des jeux sur l'accueil** – Y → *Mettre sur l'accueil* ajoute sur l'accueil, à côté des consoles, une tuile qui lance ce jeu directement (dans l'affichage par console). Maintenez A pour la déplacer ; le jeu reste aussi dans sa console.
- **Fonctionne avec ce que vous avez déjà.** Il lit le `metadata.pegasus.txt` de Pegasus, le `gamelist.xml` et le `downloaded_media` d'ES-DE / EmulationStation, les vignettes de RetroArch, et les dossiers `media/`, `covers/` et `images/` placés à côté des jeux. Rien chez eux n'est modifié ; les ajouts du launcher vont dans son propre dossier `DuoLauncher` (voir [Vos propres infos de jeu](#vos-propres-infos-de-jeu)).
- **Repère les nouveaux jeux.** Copiez des jeux sur la carte et la prochaine analyse les trouve ; ils portent un badge NEW pendant une semaine (ou jusqu'à ce que vous y jouiez), et le launcher propose de les classer par genre et par série. Cette question peut être désactivée. Y → « Marquer comme vu » retire le badge d'un jeu ; « Tout marquer comme vu » (Y sur une console ou un dossier, ou « Paramètres → Accueil et bibliothèque ») en retire beaucoup d'un coup, et l'interrupteur « Badges NEW » au même endroit les supprime complètement.
- **Fusionner des dossiers.** Deux dossiers de la même console situés à des endroits différents (deux dossiers PS1, par exemple) peuvent s'afficher comme un seul : Y → « Fusionner les dossiers » sur une console. Chaque jeu garde son émulateur, les dossiers de même nom fusionnent d'eux-mêmes, et « Séparer » annule l'opération.
- **Vos propres dossiers.** La tuile « Nouveau dossier » crée un dossier avec son nom, sa couleur, son icône et son fond. Ajoutez-y n'importe quel jeu ou application avec Y, et retirez-le avec Y → « Retirer de ce dossier ».
- **Les dossiers intelligents** se remplissent tout seuls : « Ajoutés récemment » (les 30 derniers jours), « Jamais joués », « Les plus joués », « En cours », « À faire », « Terminé » et « Les mieux notés ». Y sur l'un d'eux affiche sa règle.
- **Continuer et favoris.** La première tuile de l'accueil relance directement le dernier jeu. Ajoutez des jeux aux favoris avec Y pour les retrouver dans un dossier « Favoris ».
- **Masquez ce à quoi vous ne jouez pas** – un dossier de console, ou un seul jeu ou une seule application (Y → « Masquer ce dossier » ou « Masquer ce jeu ») ; faites-les réapparaître dans « Paramètres → Accueil et bibliothèque ».
- **Nettoyez les noms de jeux.** Les noms repris tels quels des fichiers ROM ressemblent souvent à `0153 - Legend of Zelda, The - The Minish Cap (USA) [!]`. « Paramètres → Accueil et bibliothèque → Nettoyer les noms de jeux » propose six interrupteurs, tous désactivés au départ : « Retirer région et langues », « Retirer version et marques de dump », « Retirer le numéro du début », « Tirets bas et points deviennent des espaces », celui qui fait de « Zelda, The » « The Zelda », et « Retirer tout ce qui est entre parenthèses ». À côté de chaque interrupteur, un exemple tiré de votre propre bibliothèque montre le nom avant et après, et « Voir tous les changements » liste tous les jeux qui seraient renommés. *Pourquoi :* seul le nom affiché change. Les fichiers sur la carte restent exactement tels quels, si bien que les émulateurs, les sauvegardes et les autres frontends ne sont pas concernés. Les titres qui viennent de Pegasus, d'ES-DE ou de vos propres modifications ne sont pas touchés, puisque quelqu'un les a déjà choisis. Les mentions qui distinguent un jeu d'un autre, comme `(Beta)` ou `(Hack)`, sont conservées, sauf si vous activez l'interrupteur des parenthèses.
- **Les noms de fichiers chinois, reconnus.** Beaucoup de packs nomment leurs ROM en chinois (`逆转裁判2.gba`), ce qu'aucune base de jaquettes ne comprend. Le lanceur cherche ces noms dans [rom-name-cn](https://github.com/yingw/rom-name-cn), une liste d'environ 32 000 noms de jeux chinois tenue par Yin Guo Wei, trouve le titre anglais sous lequel le jeu est sorti et l'inscrit comme nom d'origine ; la jaquette se trouve alors en ligne sans passer par l'IA. Avec l'interface en chinois simplifié, les jeux d'arcade affichent aussi leur nom chinois (`kof98` → 拳皇98). Seuls les titres anglais vides et les noms encore identiques au fichier sont remplis ; désactivez-le dans Réglages → Accueil et bibliothèque → Nettoyer les noms de jeux → Liste des noms de jeux chinois. Pourquoi : dans un pack courant, environ un tiers des noms de fichiers chinois sont reconnus ainsi, hors ligne et en un instant.
- **Rangez les jeux dans votre propre ordre.** Dans un dossier de console, maintenez A sur un jeu (ou faites un appui long) pour le prendre, déplacez-le avec la croix, puis relâchez pour le poser. L'ordre est mémorisé pour cette console, résiste aux nouvelles analyses et fait partie d'une sauvegarde complète. Les jeux ajoutés plus tard gardent leur place habituelle. Y sur la console → « Revenir à l'ordre d'origine » annule tout. Le déplacement ne fonctionne qu'avec le tri « Par défaut » et sans filtre de langue : dans un tri par nom ou par temps de jeu, votre ordre n'aurait aucun sens. *Pourquoi :* les jeux du moment, ou une série dans l'ordre de sortie, ont leur place ensemble en haut de la liste, et aucun tri automatique ne peut le deviner.
- **Votre catalogue.** Après chaque analyse, toute la bibliothèque est écrite dans `DuoLauncher/catalog.tsv` (console, fichier, titre, titre anglais, genre, série, temps de jeu, statut, note) – pour un tableur, d'autres outils ou l'IA.

### Genres et séries

Parcourir deux mille jeux uniquement par console finit par lasser, alors chaque jeu reçoit aussi l'un des 14 genres (RPG, action, aventure, plateforme, tactique, stratégie, tir, réflexion, course, sport, combat, simulation, party et musique, autres) et sa série.

- **D'abord ce que le launcher sait déjà.** Une table intégrée (`assets/gamedb.tsv`, 3 860 noms de fichiers couvrant tous les jeux des listes des packs G de Pegasus pour ces consoles, avec à la fois les noms `.iso` et `.cso` quand un pack contient les deux) connaît déjà le genre, la série et le titre officiel anglais des sets de ROM courants, d'après la console et le nom de fichier. Les jeux qu'elle connaît n'ont besoin ni d'IA ni d'Internet.
- **L'IA pour le reste.** « Paramètres → IA et voix → Laisser l’IA ranger la bibliothèque → IA : classer par genre » et « IA : séries de jeux » classent les jeux restants, et les résultats sont gardés sur la carte dans `DuoLauncher/<console>/genres.txt` et `series.txt` : c'est fait une fois pour toutes et ça survit aux réinstallations. Les genres déjà écrits par Pegasus ou ES-DE (« Action RPG », « 角色扮演 » …) sont ramenés aux 14 genres.
- **À la main** – Y → « Genre » sur n'importe quel jeu.
- **À l'écran.** L'écran du haut affiche le genre · la série d'un jeu, et SELECT sur l'accueil transforme les dossiers en genres ou en séries. Les noms de séries suivent la langue de l'interface.

### Recherche

R3, la tuile « Rechercher » ou le bouton de recherche ouvre sur l'écran du haut un clavier pensé pour la croix directionnelle, avec vos recherches récentes et une rangée de genres au-dessus ; les résultats remplissent l'écran du bas au fil de la saisie. Les titres chinois se trouvent par leur pinyin, ses initiales et le début de chaque syllabe (`kdyg`, `mlao` → 马里奥), et chaque jeu répond aussi à son titre officiel anglais : `zelda` trouve 塞尔达传说. Ouverte depuis une console, la recherche se limite à cette console, avec un bouton « Toutes les plateformes » pour l'élargir. Maintenez L pour dire un nom au lieu de le taper.

### Des images qui se complètent toutes seules

- **De vraies jaquettes** – « Paramètres → Ranger → Télécharger les jaquettes » (aussi dans « Problèmes détectés », sous « Jeux sans jaquette ») récupère les jaquettes dans les collections de vignettes libretro. Les jeux NDS et GBA sont reconnus grâce au code du jeu inscrit dans la ROM (ROM zippées comprises, avec les écrans titres), si bien que les fichiers traduits ou renommés trouvent quand même leurs images ; les jeux PlayStation 1/2, PSP, N64, GameCube, Wii, 3DS, GB/GBC, NES, SNES et Mega Drive sont reconnus par leur titre anglais. « Sans jaquette » veut dire la même chose partout : le jeu n'a pas de jaquette (un logo ou un fond seul ne compte pas), si bien que « Problèmes détectés », « Télécharger les jaquettes » et le menu des images IA affichent le même nombre.
- **Des icônes tirées directement des ROM** – les icônes de bannière NDS et les icônes SMDH de la 3DS ; les titres 3DS installés affichent leur nom dans la langue de l'interface. « Paramètres → Apparence et son → Vignettes NDS / 3DS » choisit ce qu'affichent ces vignettes : l'icône du jeu (par défaut) ou la jaquette, pour les collections livrées avec leurs jaquettes.
- **Des jaquettes qui s'accordent** – les jaquettes remplissent leurs tuiles, ou ont toutes la même petite, moyenne ou grande marge (« Paramètres → Apparence et son → Marge des jaquettes ») ; les cadres blancs incrustés dans les images de jaquette sont rognés. « Paramètres → Apparence et son → Ajustement des jaquettes » règle le sort des jaquettes qui ne sont pas carrées. Auto, le réglage par défaut, étire celles qui le sont presque, comme les boîtiers NDS et 3DS, pour garder entière la bande de la console sur le bord, et rogne les autres ; Rogner les bords, Étirer et Jaquette entière (toute la jaquette sur une copie floutée d'elle-même) appliquent une seule règle à toutes.
- **Des images par IA** – avec une clé d'image, l'IA dessine une jaquette, un fond et un logo de titre. Pour un jeu : Y → « Infos du jeu » → « Images IA pour ce jeu », qui indique pour chacun si le jeu en a déjà un ; la nouvelle image remplace l'actuelle, et le logo de titre a besoin du titre anglais (« IA : noms et descriptions » le trouve). Pour beaucoup de jeux : « Paramètres → IA et voix → Laisser l’IA ranger la bibliothèque → IA : dessiner les images manquantes », qui indique combien de jeux n'ont pas chaque type d'image ; la liste des consoles commence par « Toutes les plateformes », et deux consoles du même nom affichent leur nom de dossier (un dossier de hacks GBA, par exemple). Voir [IA](#ia).
- **Compléter tout ce qui manque** (Y → « Aide de l'IA » → « Compléter tout ce qui manque ») – une liste de contrôle pour un jeu : nom et description, jaquette, fond et logo, chacun marqué comme présent ou manquant. Une fois lancée, elle comble les manques l'un après l'autre et indique sur chaque ligne comment ça s'est passé. La jaquette est d'abord cherchée en ligne, et n'est dessinée par IA que si rien n'est trouvé ; rien de ce que le jeu a déjà n'est touché. Sans clé d'IA, seule la jaquette en ligne est tentée, et la liste indique quelle clé il faudrait pour le reste.
  *Pourquoi :* un jeu à qui il manquait quelque chose, c'était trois menus à ouvrir. C'est désormais une seule ligne, et l'IA n'est payée que pour ce qu'Internet ne peut pas fournir.
- **Les jaquettes, étape par étape** – « Télécharger les jaquettes » indique la console en cours, le nombre de jeux vérifiés et de jaquettes trouvées, et peut être arrêté. À la fin, « Résultat des jaquettes » liste ce qui a été trouvé, ce qui n'existe pas en ligne et ce qui a échoué. Les jeux restés sans correspondance parce que leur titre anglais est inconnu ont droit à une ligne de plus : trouver leurs noms anglais avec l'IA, puis réessayer.
- **Sources d'images et de codes en ligne** (« Paramètres → Accueil et bibliothèque → Sources d'images et de codes en ligne ») – chaque collection d'où le launcher télécharge a son propre interrupteur : jaquettes, écrans titres (qui servent de fonds) et logos de jeux ; codes déjà présents sur la console, base libretro, Sharkive et MegaNTR pour la 3DS, SuperFW pour la GBA et CWCheat Database Plus pour la PSP. « Voie de téléchargement » décide comment les fichiers sont récupérés : « Automatique » (GitHub d'abord, le miroir jsDelivr si GitHub ne répond pas), « GitHub seulement » ou « Miroir jsDelivr seulement » (pour quand GitHub refuse de s'ouvrir ; ses fichiers peuvent avoir jusqu'à une demi-journée de retard).
  *Pourquoi :* à certains endroits, GitHub est lent ou bloqué, et le miroir fait passer les mêmes fichiers. Et c'est à vous de décider quelles sources sont utilisées, pas à nous.

## Jouer

- **Un émulateur par jeu ou par console** (Y). Seuls les émulateurs installés sont proposés :

  | Console | Émulateurs (le premier est celui par défaut) |
  |---|---|
  | 3DS | AzaharPlus, Azahar, Citra MMJ, Citra MMJ (mode performance) |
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
  | PS Vita | Vita3K (par ID de titre, par exemple un fichier nommé `PCSE00000.psvita` ou dont le nom le contient) |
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

  Un fichier Pegasus `metadata.pegasus.txt` fournit en général sa propre ligne de lancement pour chaque console ; c'est elle qui est utilisée en priorité, et les cores ci-dessus sont proposés à côté. Dans le même menu, *RetroArch : autre cœur…* permet de jouer avec n'importe quel cœur RetroArch : il liste tous les cœurs qui font tourner la console, ou accepte un nom tapé. Téléchargez d'abord le cœur dans RetroArch (Menu principal › Charger un cœur › Télécharger un cœur).

  SeedlessDS, WatermelonDS et melonDS installé seul reçoivent le jeu directement. Ils n'ouvrent que les jeux d'un dossier ajouté à leur propre bibliothèque : ajoutez-y une fois votre dossier NDS, sinon ils affichent un message au lieu du jeu.

  Le lanceur connaît aussi de nombreux émulateurs autonomes, proposés dans le même menu dès qu'ils sont installés : aPS3e pour la PS3, aX360e et XenDroid pour la Xbox 360, X1 BOX et hakuX pour la première Xbox, Cemu pour la Wii U, EKA2L1 pour Symbian, J2ME Loader pour J2ME, MAME4droid pour l'arcade, les CPS et Model 2/3, Ruffle pour Flash, OpenBOR, NetherSX2 et Play! pour la PS2, ePSXe et FPse pour la PS1, My Boy!, Pizza Boy, Linkboy et SkyEmu pour la famille Game Boy, NooDS et melonDS Nightly pour la NDS, entre autres. La façon de lancer chacun vient de la liste d'émulateurs Android d'ES-DE. *Pourquoi :* la plupart des joueurs ont déjà leur émulateur préféré, et s'en servir ne devrait pas demander « Une autre application… » ni de deviner comment il se lance.

- **Forks et versions renommées reconnus** – un fork comme Azahar RF, ou un DraStic traduit ou modifié, porte un autre nom de paquet, mais garde l'écran de l'original qui lance un jeu. Le launcher le repère, l'affiche dans le menu des émulateurs (« Azahar RF · version de Azahar ») et le lance de la même façon. Quand l'émulateur d'un jeu manque mais qu'un de ses forks est installé, c'est le fork qui ouvre le jeu, au lieu d'un message « installez-le ». Cela marche avec les versions d'Azahar, Citra MMJ, DraStic, Dolphin, Eden / yuzu, PPSSPP, DuckStation et RetroArch.
- **Tout le reste : « Une autre application… »** – la dernière ligne du menu des émulateurs liste toutes les applications de la console ; choisissez-en une, puis la façon de la lancer : comme Azahar, DraStic, Dolphin, PPSSPP et les autres, ou de façon générique en « lui passant le fichier du jeu ». Vos propres builds, et les plateformes sans émulateur par défaut, se règlent ainsi. *Pourquoi :* de nouveaux forks apparaissent sans cesse, et le launcher ne peut pas sortir une mise à jour pour chacun ; le choix vous revient donc.

- **Citra MMJ (mode performance)** – la même version de Citra MMJ, réempaquetée sous le nom de paquet du benchmark AnTuTu, que beaucoup de systèmes Android font tourner à pleine fréquence. Elle n'est proposée que si ce paquet est bien Citra.
- **Temps de jeu et statistiques** – combien de temps vous avez joué à chaque jeu et quand pour la dernière fois, à la manière de la Switch ; avec l'accès aux données d'utilisation, seul le temps où le jeu était vraiment à l'écran est compté. La tuile « Statistiques » affiche le total, la semaine en cours jour par jour, le temps par console et les jeux les plus joués. Pour un seul jeu, Y → « Infos du jeu » → « Historique de jeu » montre ses 30 derniers jours jour par jour, le nombre de parties, votre plus longue session et la date de la dernière, et permet d'effacer l'historique de ce jeu (« Annuler » vient en premier). La page de statistiques, l'historique d'un jeu et les bilans prennent l'apparence de votre style d'accueil – le verre de Duo Launcher 3, le style console portable, le style PSP ; l'image enregistrée garde son simple aspect papier.
- **Bilans de jeu mensuels et annuels** – A sur la tuile « Statistiques » ouvre le mois en cours, le mois dernier, l'année en cours et chaque mois ou année où vous avez joué auparavant. Chaque bilan tient en cinq pages sur l'écran du haut, qu'on tourne en déplaçant le curseur : le total, l'évolution par rapport au mois ou à l'année d'avant et votre jeu préféré ; un calendrier (ou les douze mois) avec votre plus grosse journée ; vos cinq jeux les plus joués ; les consoles en anneau et les genres en barres ; et votre façon de jouer – plutôt le matin, l'après-midi, le soir ou tard dans la nuit, votre plus longue session et les jeux essayés pour la première fois. « Enregistrer en image » réunit toutes les pages en une seule image dans Pictures/DuoLauncher, prête à partager. Au début de chaque mois, le launcher signale une fois que le bilan du mois précédent est prêt. « Paramètres → Jeu → Bilans de jeu » active ou désactive les bilans mensuels et annuels ainsi que ce rappel ; si les deux bilans sont désactivés, la tuile mène directement à la liste des jeux joués. *Pourquoi :* le temps de jeu est déjà compté, autant qu'il raconte une histoire sur laquelle revenir – et seulement quand vous en avez envie.
- **Là où vous vous étiez arrêté** – la capture d'écran ou l'image de sauvegarde d'état la plus récente d'un jeu devient son fond sur l'écran du haut.
- **Statut, note et mémo** – indiquez qu'un jeu est « En cours », « À faire », « Terminé » ou « Abandonné » et donnez-lui de une à cinq étoiles (Y → « Statut ») ; écrivez ou dictez une ligne sur l'endroit où vous en êtes et ce qu'il reste à faire (Y → « Note »). Tout cela s'affiche sur l'écran du haut la prochaine fois que vous reprenez le jeu.
- **Détails du jeu** (Y → « Détails ») – fichier, taille, disques, dossier, émulateur, temps de jeu, titre officiel anglais, et les captures d'écran du jeu sur l'écran du haut.
- **Aperçus vidéo et sons** – l'extrait vidéo d'un jeu démarre sur l'écran du haut au bout d'un instant (ou choisissez le logo ou la jaquette jeu par jeu : Y → « Écran du haut »). Les petits sons de l'interface et la musique de bannière propre à chaque jeu 3DS peuvent être coupés. Les aperçus sont joués au volume de la vidéo elle-même, comme dans ES-DE ; « Paramètres → Apparence et son → Volume des aperçus vidéo » les baisse à Faible (le niveau d'avant la 1.7.2) ou les coupe.
- **Il s'efface pendant que vous jouez.** Dès qu'un jeu démarre, l'écran du bas est laissé à l'émulateur, et la vidéo, la musique et les musiques de bannière s'arrêtent. Le launcher libère aussi les images qu'il garde en mémoire (mesuré : d'environ 167 Mo à 109 Mo), met en attente jusqu'à votre retour une analyse de la carte en cours, pour ne pas disputer la carte à l'émulateur, et arrête l'actualisation de l'horloge et les animations de l'écran du haut. Au retour, les jaquettes sont de nouveau à l'écran en moins d'une seconde.
  *Pourquoi :* l'émulateur a la mémoire et la carte pour lui seul.
- **Sur quel écran s'ouvre un jeu** – un jeu qui n'utilise qu'un écran (GBA, PSP, PS1, Switch …) peut s'ouvrir sur l'écran du haut ou sur celui du bas. « Paramètres → Apparence et son → Écran des jeux à un écran » le règle pour toutes les consoles ; Y → « Écran du jeu » le règle pour une console ou un seul jeu, et c'est ce choix qui l'emporte. Les jeux et applications Android se règlent désormais de la même façon, appli par appli ou pour tout le dossier Jeux Android ou Applications. Pendant que le jeu tourne sur l'autre écran, celui du launcher affiche un court message puis passe au noir, passe au noir tout de suite, ou reste utilisable (« Paramètres → Apparence et son → Autre écran pendant un jeu à un écran »). S'il reste utilisable, la manette va à l'écran touché en dernier : touchez l'écran du launcher pour vous en servir, puis celui du jeu pour reprendre la partie – le launcher le rappelle les premières fois. Quand le jeu se ferme, le launcher revient de lui-même sur cet écran.
  *Pourquoi :* l'écran du haut est plus grand, celui du bas est tactile, et le bon choix dépend du jeu. Et un jeu ouvert sur le second écran laissait derrière lui, en se fermant, le second écran d'accueil d'Android. Ce rappel existe parce que des joueurs croyaient le launcher figé.
  Une quatrième possibilité pour l'autre écran, c'est le **compagnon de jeu** : comment se joue le jeu, des guides sur le web, et une IA à qui poser vos questions en tapant ou à voix haute ; il s'assombrit de lui-même au bout d'un moment pour ne pas marquer un écran OLED. Quand Duo Launcher est l'écran d'accueil par défaut et qu'un jeu à un écran est lancé au démarrage, l'écran du bas affiche une page du launcher au lieu du second écran d'accueil d'Android.
  Le compagnon et « Continuer à l'utiliser » marchent aussi dans l'autre sens : quand un jeu s'ouvre sur l'écran même du launcher, le compagnon (ou le launcher lui-même) passe sur l'autre écran le temps de la partie. Le compagnon reprend les couleurs du launcher, en clair comme en sombre, et ses boutons sont assez grands pour qu'on les touche sans viser ; « Éteindre l'écran » le passe tout de suite au noir, et une touche sur l'écran le rallume. *Pourquoi :* jusqu'ici, l'écran libre n'avait cette page que si le jeu partait sur l'autre écran, et une page noire ou bleu foncé détonnait à côté d'un launcher clair.
- **Cadres de console** (« Paramètres → Jeu → Cadres de console ») – sur un écran large, un jeu RetroArch laisse des bandes de chaque côté. Le launcher peut les remplir avec une coque de console dessinée pour lui, sans texte ni logo. Le jeu garde toujours toute sa hauteur : là où une coque le rapetisserait, les côtés prennent plutôt les couleurs du jeu (*Lumière d'ambiance*), et vous pouvez choisir la lumière d'ambiance partout. *Protection anti-marquage* (activée par défaut) fait passer lentement toute la coque par toutes les couleurs, plus claire puis plus sombre, et la décale un peu, pour qu'aucune partie de l'écran ne reste allumée de la même façon. *Pourquoi :* des bandes noires gâchent la moitié d'un écran large, mais un cadre qui rétrécit le jeu n'en vaut pas la peine, et une image fixe finirait par marquer un écran OLED au fil des longues parties.
- **Guides sur le web** (Y → « Aide de l'IA » → « Guides sur le web ») – cherche un guide du jeu sur YouTube, Google ou GameFAQs (Bilibili, Baidu ou Google quand l'interface est en chinois) et l'ouvre dans le navigateur.
- **Quand un jeu ne démarre pas** – fichier manquant, émulateur non installé, émulateur incapable d'ouvrir ce type de fichier, ou jeu qui se ferme aussitôt : chaque cas affiche un message qui dit quoi faire. La page [« Problèmes détectés »](#outils-pratiques) liste les consoles dont l'émulateur n'est pas installé avant que vous tombiez dessus.
- **Si le lanceur se ferme tout seul** – le démarrage suivant le signale. Si c'est arrivé peu après l'ouverture ou juste après un changement de style d'accueil, le style revient à Duo Launcher 1 : un style qui pose problème sur une console ne vous empêche jamais d'entrer. Un court rapport (console, version d'Android, ce qui s'est passé) est enregistré sous `crash-….txt` dans `DuoLauncher/exports` et proposé au téléchargement sur la page du transfert Wi-Fi. Réglages → Système → Rapports de plantage les affiche sur l'écran du haut et les efface.
  *Pourquoi :* un lanceur qui se ferme à chaque ouverture ne laisse que la réinstallation, et sans ordinateur impossible de savoir pourquoi. Il suffit désormais d'envoyer le rapport.
- **Rappel de pause** (« Paramètres → Jeu ») – après une, deux ou trois heures sur un jeu, le launcher vous suggère une pause quand vous revenez.
- **RetroAchievements** – avec votre nom d'utilisateur et votre clé Web API : les jeux joués récemment avec leur progression de succès, et une étiquette 🏆 sur les jeux qui ont des succès.

## Votre compagnon IA

Tout ceci est facultatif et utilise le service d'IA de votre choix avec votre propre clé (voir [IA](#ia)).

- **Parlez-lui n'importe où.** Maintenez R sur l'accueil, dans un dossier ou dans le clavier de recherche et parlez – ou appuyez sur Y pour écrire. La conversation occupe l'écran du haut ; les jeux qu'elle recommande ou trouve remplissent celui du bas, prêts à être lancés avec A. Demandez à quoi jouer (« un RPG tranquille, pas trop long »), affinez (« quelque chose avec plus d'action »), demandez comment passer le passage du jeu sélectionné, posez une question sur une histoire ou un personnage, ou discutez, tout simplement. Elle se souvient de la conversation pendant une demi-heure.
  *Pourquoi :* c'est sur l'écran du bas qu'on choisit ses jeux, donc les suggestions de l'IA y atterrissent ; l'écran du haut reste libre pour la lecture. Et sur une console portable, maintenir une gâchette et parler va plus vite que n'importe quel menu.
- **Nouvelle discussion, historique enregistré.** X dans la discussion en commence une nouvelle ; SELECT liste les précédentes, la plus récente en haut, pour les rouvrir, les supprimer une par une ou toutes d'un coup (aussi dans « Paramètres → IA et voix → Historique des discussions IA »). Tant que la discussion est ouverte, les aperçus vidéo, les musiques de bannière 3DS et les sons des touches se taisent, et les réponses lues passent au volume multimédia.
  *Pourquoi :* une nouvelle question ne doit pas traîner l'ancien sujet, une réponse utile ne doit pas disparaître au redémarrage, et une réponse lue ne sert à rien si la bande-annonce d'un jeu passe par-dessus. L'historique n'entre jamais dans une configuration exportée avec *Partager* ; il fait en revanche partie de la copie automatique dans `DuoLauncher/profile/`, si bien qu'une réinstallation ne l'efface pas. Et l'interrupteur « Enregistrer les discussions IA », dans « Historique des discussions IA », le désactive.
- **Réponses lues à voix haute** – « Paramètres → IA et voix → Services IA et clés → Réponses vocales de l’IA » : Soniox (avec sa propre clé) ou OpenAI (la clé d'image), avec le choix de la voix et du débit, et un bouton pour écouter un essai. Désactivé tant que vous ne l'activez pas.
- **À quoi jouer aujourd'hui** – Y sur la tuile « À quoi jouer ? » demande à l'IA de choisir six jeux de votre bibliothèque selon vos goûts, avec une raison pour chacun. Une simple pression sur la tuile en tire un au hasard, en privilégiant ceux auxquels vous n'avez jamais joué.
- **Poser une question sur un jeu** (Y → « Demander à l'IA ») – une question sur le jeu sélectionné, écrite ou dite à voix haute, avec la réponse sur l'écran du haut.
- **Comment jouer** (Y → « Comment jouer ») – les commandes (y compris les boutons valider / annuler inversés des versions japonaises) et les bases dont un débutant a besoin, rédigées une fois par jeu puis conservées.
- **Pas encore de clé ?** Maintenir R explique comment en ajouter une – sur la console, ou depuis un ordinateur en Wi-Fi.

## Codes de triche

Y → « Codes de triche » sur un jeu affiche la liste de ses codes ; A en active ou désactive un.

| | 3DS (Azahar, Citra) | NDS (DraStic) | PSP (PPSSPP) | RetroArch (GBA, GB, GBC, NES, SNES, N64, MD, PS1, …) |
|---|---|---|---|---|
| Où ils sont rangés | `azahar/cheats/` et `citra-emu/cheats/`, `<title ID>.txt` – écrits pour les deux, donc changer d'émulateur les conserve | la liste complète dans `DuoLauncher/cheats/NDS/` ; ceux qui sont activés vont dans les codes personnalisés de DraStic (`DraStic/cheats/<game file name>.cht`), qui marchent aussi pour les ROM traduites | `PSP/Cheats/<game ID>.ini`, les fichiers de codes de PPSSPP ; l'ID du jeu est lu dans l'ISO, le CSO ou l'EBOOT.PBP | `RetroArch/cheats/<core>/<game file name>.cht`, chargés par RetroArch au lancement du jeu |
| Déjà présents sur l'appareil | – | le `usrcheat.dat` de DraStic (en chinois sur les consoles Retroid), associé par le seul code du jeu, si bien que les ROM patchées ou traduites trouvent leurs codes même là où DraStic n'en affiche aucun | le `cheat.db` de PPSSPP et, sur les consoles Retroid, des fichiers de codes en chinois pour environ 4 300 jeux | Retroid fournit des codes en chinois pour des centaines de jeux (`000 中文金手指` et les dossiers des cores) ; un jeu sans fichier à lui en reçoit une copie, associée par le nom |
| Téléchargement | [Sharkive](https://github.com/FlagBrew/Sharkive), environ 650 jeux, par l'ID de titre lu dans la ROM, plus MegaNTR, une collection 3DS toujours mise à jour qui ajoute ce qui manque à Sharkive | [libretro-database](https://github.com/libretro/libretro-database), environ 4 200 jeux, par le code du jeu dans l'en-tête de la ROM | [CWCheat-Database-Plus+](https://github.com/Saramagrean/CWCheat-Database-Plus-), environ 4 300 jeux, par l'ID du jeu | [libretro-database](https://github.com/libretro/libretro-database) pour la GBA, par le code du jeu dans l'en-tête de la ROM, plus SuperFW : des codes remis au propre pour environ 130 jeux GBA connus, reconnus par le code du jeu quel que soit le nom du fichier |

- **Choisir avant d'importer** – un téléchargement commence par lister ce qu'il a trouvé, déjà traduit, avec « Tout sélectionner » / « Tout désélectionner » ; seuls les codes cochés sont ajoutés. Quand plusieurs collections ont des codes pour le jeu, la liste est groupée par collection (A en ouvre ou en ferme une), et un code présent dans deux d'entre elles n'est ajouté qu'une fois. *L'IA choisit les classiques* coche pour vous les codes que veulent la plupart des joueurs (argent, vie, objets), et *Traduire les noms* peut être désactivé pour garder les noms d'origine. *Pourquoi :* une base peut contenir des dizaines de codes par jeu, alors que la plupart des joueurs n'en veulent que trois.
- **Quand rien n'est trouvé** – le message précise si la base en ligne n'a tout simplement encore rien pour ce jeu (essayez une autre version de la ROM, ou ajoutez un code vous-même) ou si c'est le réseau qui a lâché.
- **Traduire** – les noms de codes en anglais passent dans la langue de l'interface d'une pression, pour un jeu ou pour tous les jeux d'un coup (« Paramètres → Ranger »). Les codes courants viennent d'un glossaire intégré (无限血量, 金钱最大, 主代码 …) ; le reste passe par le service gratuit MyMemory, avec le point d'accès gratuit de Google en second essai. Les mentions de version (`v1.2`) et les indications de boutons (`(START+L)`) sont conservées, et le nom anglais d'origine reste dans le fichier en commentaire.
- **Traduire avec l'IA** – avec une clé d'IA, les codes d'un jeu sont envoyés au modèle avec le nom du jeu, pour qu'il reprenne les noms officiels des personnages et des objets (鬼神林克, 心之容器 …).
- **Modifier** – renommez ou supprimez n'importe quel code, supprimez d'un coup tous les codes d'un jeu, ou ajoutez les vôtres avec leurs lignes de code (les codes 3DS, NDS et PSP sont vérifiés au format `XXXXXXXX YYYYYYYY`).
- **Sans danger pour DraStic** – les patchs pour linkers (contournements anti-piratage, correctifs d'overlay et de Wi-Fi) sont exclus des téléchargements NDS, car DraStic plante quand ils sont activés, et 256 lignes de code au plus peuvent être actives en même temps, le maximum que DraStic sait charger. Les codes en trop, désactivés, restent dans la liste du launcher, et le menu des codes indique leur nombre ; activez-en un et il est transmis à DraStic.
- **Sans danger pour vos fichiers** – la première fois qu'un fichier de codes 3DS écrit à la main est modifié, l'original est conservé sous `.txt.bak`.
- **RetroArch, une fois pour toutes** – activez une seule fois dans RetroArch « Quick Menu → Cheats → Auto-Apply Cheats During Game Load » (en français dans RetroArch : « Menu rapide → Codes de triche », option d'application automatique au chargement du jeu), et les codes que vous activez ici sont actifs dès le démarrage du jeu.

## Apparence

- **Style de l'interface** (« Paramètres → Apparence et son → Style de l'interface ») – cinq façons d'afficher la même bibliothèque :
  - *Duo Launcher 1* – des dossiers colorés qu'on fait défiler de haut en bas ; c'est lui qui montre le plus de jeux et de consoles à la fois.
  - *Duo Launcher 2* – de grandes tuiles encadrées, page par page vers la gauche ou la droite, les outils dans une rangée de boutons ronds en haut, et le nom de ce que vous avez choisi dans une bulle au-dessus. L'écran du haut montre la console en grand, posée sur un anneau de lumière, avec son nombre de jeux, son émulateur et une bande de jaquettes : les derniers jeux auxquels vous avez joué, complétés par des suggestions de la même console pour que la rangée soit toujours pleine. Un jeu a droit à sa capture ou à sa vidéo dans un cadre, à son genre, son temps de jeu et son émulateur en pastilles, et à un bouton pour le lancer. Des vagues ondulent lentement sur les deux écrans, en mode clair comme en mode sombre. « Fond aux couleurs de la plateforme » teinte les deux écrans de la couleur de la console choisie ; c'est désactivé par défaut, pour que les couleurs restent calmes quand on se déplace. Sur un jeu, *Mise en page du jeu* choisit la disposition de l'écran du haut : *Image à gauche*, avec le nom, les infos et la description à côté ; *Image plein écran*, le texte posé sur sa moitié basse assombrie ; ou *Jaquette au centre*, la jaquette entière avec son nom dessous. Une description trop longue défile au stick droit, et une fine barre montre où vous en êtes.
  - *Duo Launcher 3* – du verre dépoli, à la manière de l'écran d'accueil d'une tablette. L'écran du bas fait défiler page par page des icônes arrondies (une série dessinée pour ce style), avec un dock d'outils en bas ; la barre des touches est masquée par défaut pour laisser plus de place aux icônes. L'écran du haut accueille des widgets : l'horloge, le jeu à reprendre, les derniers jeux lancés, le temps de jeu de la semaine et la batterie. Le fond ondule lentement derrière le verre. Les « Widgets écran du haut » peuvent être désactivés pour afficher la page du jeu à la place. Avec « Verre clair » activé, « Icônes transparentes aussi » passe aussi en verre clair le fond des icônes de l'accueil ; désactivé, ce fond est blanc (gris en mode sombre). *Pourquoi :* des joueurs voulaient un style plus proche des téléphones et tablettes de tous les jours, et Duo Launcher 2 était déjà le plus coloré.
  - *Style PSP* – les icônes des consoles en rangée, leurs jeux suspendus en dessous : gauche et droite changent de console, haut et bas choisissent un jeu, sur une seule couleur de fond traversée par un ruban de lumière. « Fond du style PSP » propose « Une couleur » (celle que vous voulez), « Une couleur par mois » ou « Suivre la plateforme » ; les « Icônes du style PSP » sont « Tout blanc » ou gardent « Leurs couleurs ». Les outils (nouveau dossier, recherche, statistiques …) ont leur place au bout de la rangée, et la page des statistiques adopte le même style. Quand un jeu est choisi, « Image du jeu en haut » décide de l'écran du haut : *Fondu* garde le fond et le ruban PSP, fait apparaître en fondu la vidéo ou l'image du jeu en haut, et place son logo et sa description centrés en dessous ; un jeu qui n'a qu'un logo a le logo et le texte ensemble au milieu, et un logo sombre reçoit un léger halo clair pour rester lisible. *Plein écran* laisse plutôt la vidéo ou l'image occuper tout l'écran du haut. *Pourquoi :* une image bord à bord cachait justement le fond qui fait tout le style.
  - *Accueil console portable* – sobre et blanc (graphite en mode sombre), comme le menu d'accueil d'une console portable. L'écran du haut ne montre que ce qui est choisi : une console sur un socle rond, ou la jaquette d'un jeu sur une carte blanche au centre, avec son nom et ses infos dessous, devant de lents rubans colorés en S. L'écran du bas garde les pages de Duo Launcher 2, chaque tuile sur la même carte unie, pour laisser parler les images. Les jaquettes des jeux voisins sont chargées d'avance : en passant de l'un à l'autre, on ne voit plus une petite image grossir d'un coup. *Pourquoi :* certains voulaient plus calme que la scène et les vagues de Duo Launcher 2 – un accueil qui ressemble à celui de la console.

  Les dossiers, leur ordre, les tuiles masquées, les thèmes et tous les autres réglages sont communs à tous les styles : on peut passer de l'un à l'autre sans rien perdre. Avec Duo Lite, les vagues et le ruban restent immobiles. La page des paramètres, sur l'écran du haut, mentionne le style de l'interface pour qu'on le trouve facilement.
  *Pourquoi :* chacun arrive avec ses habitudes – un mur de dossiers, un accueil façon console, un menu en croix – et le launcher doit sembler familier à tous, plutôt qu'obliger tout le monde à apprendre la même disposition.
- **Inverser les écrans** (« Paramètres → Apparence et son ») – sur certaines consoles à deux écrans, l'écran principal d'Android est celui du bas, et le launcher s'afficherait à l'envers. Le guide de bienvenue demande dans quel sens sont les écrans ; ensuite, l'interrupteur se trouve dans les paramètres. Après une inversion, l'écran du haut demande « C'est bon maintenant ? » et revient en arrière de lui-même au bout de 12 secondes, à moins que vous ne choisissiez « Garder ».
  *Pourquoi :* si l'inversion tourne mal, il ne reste peut-être plus rien de lisible sur quoi appuyer ; elle s'annule donc d'elle-même tant que vous ne l'avez pas confirmée.
  Quand les écrans sont inversés sur la Duo, le grand écran organise le launcher d'après sa hauteur, si bien que listes et menus ne débordent plus en bas, et le petit écran garde la taille de texte qu'il avait en haut au lieu de l'agrandir.
- **L'écran du haut (1920×1080)** – chaque console sur son propre fond en papier découpé, ou le logo du jeu sélectionné sur sa jaquette floutée, avec des étiquettes et une courte description ; l'horloge et la batterie sont dans le coin.
- **Horloge, Wi-Fi et batterie** (« Paramètres → Apparence et son → Batterie ») – la batterie peut être *Classique*, en *Barres (style 3DS)*, en *Anneau* ou en *Pourcentage seul*, dans la couleur du style ou celle de votre choix, le pourcentage d'un côté, de l'autre ou masqué ; elle peut aussi disparaître complètement. Le signal Wi-Fi se place à gauche ou à droite de l'heure, ou pas du tout. Dans Duo Launcher 2, la pastille derrière fait exactement la largeur de son contenu. *Pourquoi :* ceux qui viennent de la 3DS ou de la PSP voulaient retrouver leur coin d'écran, et tout ce qui s'affiche doit pouvoir s'enlever.
- **L'écran du bas (1280×960)** – son fond peut être une image à vous (« Paramètres → Apparence et son → Image de l'écran du bas »). Les dossiers de consoles, une grille de jaquettes zoomable et une vue en liste, avec en bas des aides aux touches qui restent courtes et laissent de côté ce qui ne rentre pas quand le texte est grand.
- **Barre des touches** (« Paramètres → Apparence et son → Barre des touches ») – les indications en bas de l'écran du bas peuvent disparaître d'un bloc, ce qui laisse la place aux jeux, ou une par une (A, B, Y, SELECT, X, R, L, *maintenir A pour déplacer*). Les touches marchent pareil, et la page des paramètres garde sa barre. *Touches sur l'écran du haut* enlève aussi les indications A / Y du haut. *Pourquoi :* une fois les touches connues, ces indications ne font qu'encombrer.
- **Thèmes** – sept palettes de couleurs, des couleurs personnalisées, et des packs de thèmes avec illustrations de consoles, fonds, police, sons et musique ; un pack en pixel art est inclus. Un thème colore aussi les fonds en dessin au trait de l'écran du haut, et l'on peut régler la part de couleur qui atteint les fonds, ainsi que leur clarté ou leur profondeur. Voir [Thèmes](#thèmes).
- **Modes clair et sombre** – suit le système ou se règle à la main, avec une série de fonds dessinée pour chacun.
- **Tout sur l'accueil vous appartient.** Chaque tuile intégrée et chaque dossier de console peut être renommé, changer de couleur, recevoir son icône (une image à vous, l'une des icônes intégrées au launcher, ou une icône dessinée par le service d'images dans le style pâte à modeler du launcher), être déplacé (maintenir A, ou appui long) ou masqué, puis réaffiché dans « Paramètres → Accueil et bibliothèque → Dossiers masqués ». Les tuiles intégrées comme « Statistiques », « Stockage » et « À quoi jouer ? » peuvent aussi avoir leur propre fond sur l'écran du haut. Les icônes intégrées des consoles, des outils et des genres sont désormais des rendus réalistes ; « Paramètres → Apparence et son → Icônes des consoles » permet de passer de Réalistes (nouvelles) à Mignonnes (anciennes). Quand vous choisissez parmi les icônes intégrées, elles sont rangées en groupes : Réalistes (nouvelles), Mignonnes (anciennes), Icônes plus anciennes (celles d'avant la 1.8.0) et Bibliothèque d'icônes ; l'icône choisie est copiée, elle reste donc la même quelle que soit la série d'icônes utilisée ensuite. Après la mise à jour, vous avez les nouvelles icônes, et le launcher explique une fois comment revenir aux anciennes. *Pourquoi :* les goûts varient, et une image qu'on aimait ne doit jamais disparaître parce que la série a changé.
- **Logo du lanceur** (« Paramètres → Apparence et son → Logo du lanceur ») – le logo de l'écran du haut peut être l'actuel, le tout premier, plus mignon (« Logo intégré »), une image à vous ou un logo dessiné par l'IA. « Icône de l'app » fait aussi passer l'icône de l'écran d'accueil et de la liste des applications d'Android de l'actuelle à la première, et inversement. *Pourquoi :* certains joueurs s'étaient attachés au premier logo et l'ont redemandé. Après la mise à jour vers la 1.8.5, un raccourci Duo Launcher que vous aviez posé sur l'écran d'accueil d'Android peut disparaître ; faites-le simplement glisser à nouveau depuis la liste des applications.
- **Apparence des consoles** – l'image de chaque console, son fond clair et son fond sombre ainsi que la couleur de son dossier peuvent être remplacés (« Paramètres → Apparence et son → Apparence des plateformes »). Un fond sombre peut être redessiné par le service d'images à partir du fond clair, pour que les deux restent toujours assortis.
- **Taille du texte** – quatre tailles, pour les deux écrans.
- **Économiseur d'écran** – après quelques minutes d'inactivité, l'écran du haut fait défiler vos jaquettes avec une horloge et l'écran du bas passe au noir. Le texte change de coin à chaque image et dérive lentement, pour que rien ne marque une dalle OLED.
- **Duo Lite** (« Paramètres → Apparence et son », première ligne) – un seul interrupteur qui coupe les aperçus vidéo et la musique des bannières 3DS, l'image floutée derrière un jeu, les petits points qui dérivent sur l'écran du haut et le léger balancement de l'image de la console, l'animation d'ouverture et le cadre de sélection qui pulse. Tant qu'il est activé, les interrupteurs « Aperçus vidéo » et « Musique des bannières 3DS » affichent désactivé et expliquent pourquoi quand on appuie dessus ; vos propres choix reviennent quand Duo Lite est coupé. Mesuré sur la Duo, au repos sur l'accueil : l'écran du haut redessine normalement environ 600 images en 5 secondes, et aucune avec Duo Lite.
  *Pourquoi :* pour les longues sessions sur batterie, ou simplement si vous préférez un écran immobile.

## Paramètres et partage

- **Une page de paramètres comme sur une console.** START ouvre une seule page : les catégories à gauche (« Apparence et son », « Accueil et bibliothèque », « Jeu », « IA et voix », « Sauvegardes, transfert, partage », « Ranger », « Système »), les lignes de la catégorie choisie à droite avec leurs valeurs actuelles et leurs interrupteurs, et sur l'écran du haut la version, l'espace libre de chaque support et les services d'IA actifs. L / R changent de catégorie.
  Certaines lignes sont des portes vers un menu plus petit (« Services IA et clés », « Laisser l’IA ranger la bibliothèque », « Problèmes détectés » …). Quand le curseur est sur l'une d'elles, une ligne au bas de la carte dit ce qu'il y a derrière, et B depuis l'intérieur ramène à la même ligne, avec ses valeurs déjà mises à jour.
  *Pourquoi :* une catégorie d'une douzaine de lignes fait l'effet d'un mur sur un écran de 1280×960. Ranger les réglages plus rares derrière une porte garde chaque catégorie courte, et la note d'une ligne vous dit ce que contient une porte avant de la franchir.
- **Sauvegardez ou partagez votre configuration.** « Paramètres → Sauvegardes, transfert, partage → Exporter ma configuration » demande ce qu'il faut y mettre : les réglages et vos propres images, l'historique de jeu, le statut, les notes et les mémos des jeux, les clés et comptes, l'utilisation de l'IA et les discussions, et les données des jeux dans les dossiers `DuoLauncher` – ou l'un des deux raccourcis, *Partager* (réglages et images seulement) et *Sauvegarde complète* (tout). « Importer une configuration » en récupère une dans `DuoLauncher/exports` ou dans le dossier Download – qu'elle soit arrivée par Wi-Fi, par une messagerie ou sur une carte – et montre ce qu'elle contient, pour que vous puissiez décocher ce qui doit rester tel quel. Sur la page Wi-Fi, un fichier envoyé dans « Configurations à importer » atterrit directement dans `DuoLauncher/exports`, et vous attend donc dans « Importer une configuration ».
  *Pourquoi :* une configuration donnée à un ami ne doit jamais emporter vos clés ni votre historique, alors qu'une sauvegarde à vous doit ramener exactement le même launcher sur une nouvelle console ou après une réinstallation. Une sauvegarde complète contient vos clés : l'export vous prévient donc de la garder pour vous, et une de vos clés n'est jamais envoyée vers une adresse venue de la configuration de quelqu'un d'autre.
- **Emplacement des données** (« Paramètres → Sauvegardes, transfert, partage ») – où va le dossier `DuoLauncher` : les genres, séries et noms trouvés par l'IA pour chaque console, les images téléchargées ou dessinées par l'IA, les copies de secours des sauvegardes, les exports, les thèmes et la copie des réglages décrite plus bas. « Avec les jeux » est le choix par défaut et le fonctionnement d'avant : les données de chaque console sur le stockage où sont ses jeux, les copies de secours sur la carte. « Carte » met tout sur la carte TF, qui emporte donc vos données vers une autre console (sans carte, le stockage interne prend le relais en attendant). « Interne » garde tout sur la console quand vous changez de carte. Ce qui a été écrit avant un changement reste lu là où il se trouve. Avec « Carte » ou « Interne », « Déplacer les données existantes ici » indique la taille puis rapatrie les dossiers `DuoLauncher` des autres stockages ; les fichiers déjà présents sont conservés, et les listes de codes NDS et les playlists multidisques restent là où les émulateurs les attendent.
  *Pourquoi :* c'est vous qui décidez où vivent vos données ; rien n'est figé dans le code.
- **Une copie automatique des réglages et de l'historique.** « Garder une copie des réglages et de l'historique » (même menu, activé par défaut) copie vos réglages, vos propres images, le temps de jeu, le statut, les notes et les mémos, l'ordre des jeux, l'utilisation de l'IA et les discussions dans `DuoLauncher/profile/` sur le stockage choisi – la première fois dans la minute, ensuite à chaque changement. La vérification a lieu environ une fois par minute tant que le launcher est à l'écran, jamais pendant une partie, et seule la copie la plus récente est gardée. Les clés API n'y figurent pas, sauf si « Inclure les clés API dans la copie » est activé, avec un avertissement : n'importe qui ayant la carte pourrait les lire. « Enregistrer une copie maintenant » en fait une tout de suite et indique quand la dernière a été faite. Après une réinstallation, ou sur une nouvelle console avec la même carte, le guide de bienvenue commence par « Vos anciens réglages et votre historique ont été trouvés » : « Les récupérer » permet de choisir ce qui revient, comme dans « Importer une configuration », et « Repartir de zéro » les laisse de côté.
  *Pourquoi :* une désinstallation ou une réinitialisation d'usine emportait jusqu'ici le temps de jeu, les mémos et les réglages, à moins d'avoir pensé à tout exporter à la main.
- **11 langues** – 简体中文, 繁體中文, English, 日本語, 한국어, Français, Español, Deutsch, Italiano, Português, Русский.

## Outils pratiques

- **Problèmes détectés** – la première ligne de « Paramètres → Ranger ». À chaque ouverture, la bibliothèque est vérifiée en arrière-plan, et tout ce qui mérite peut-être un coup d'œil est rassemblé ici, avec un compteur sur chaque ligne :
  - **« Autorisations manquantes »** – ouvre la page des autorisations.
  - **« Fichiers non reconnus »** – ouvre le dossier « Non reconnus », où A sur un fichier permet de choisir sa console.
  - **« Consoles sans émulateur installé »** – choisissez une console pour voir les émulateurs déjà installés (A bascule sur l'un d'eux) et ceux dont le launcher sait qu'ils marcheront une fois installés, plus « Ouvrir cette console ».
  - **« Fichiers illisibles »** – les fichiers vides, et ceux qu'une liste de jeux Pegasus ou ES-DE mentionne mais qui ne sont pas sur la carte.
  - **« Jeux sans jaquette »** – un petit menu : « Voir ces N jeux », « Télécharger les jaquettes » (qui se lance sur place avec la ligne « Recherche des jaquettes en ligne… », puis le menu revient avec le nouveau nombre et combien ont été trouvées, ou indique que rien n'a été trouvé en ligne) et « Dessiner les jaquettes de ces N jeux avec l'IA ».
  - **« Jeux en double »** – même console, même nom et même taille : très probablement un jeu copié deux fois.

  La première ligne rappelle que rien de tout cela n'empêche le launcher de fonctionner, et seuls les problèmes réellement présents sont listés. La page « Ce qui a été trouvé » du guide de bienvenue mène ici aussi. B sur une liste ouverte d'ici (« Jeux sans jaquette », « Jeux en double », « Fichiers illisibles ») ramène à « Problèmes détectés », et non à l'accueil.
  *Pourquoi :* ces vérifications étaient éparpillées dans les paramètres, et un émulateur manquant ne se remarquait qu'au moment où un jeu refusait de démarrer. Un seul endroit, vérifié quand vous y allez et qui ne s'affiche jamais de lui-même, vous laisse ranger quand vous en avez envie et ignorer le reste.
- **Transfert Wi-Fi** – « Paramètres → Sauvegardes, transfert, partage → Transfert Wi-Fi » affiche sur l'écran du haut l'adresse de la page avec un QR code à côté, le mot de passe admin (six chiffres aléatoires, ou le vôtre) et une courte liste de ce que permet la page. Scannez le code avec l'appareil photo d'un téléphone, ou tapez l'adresse dans un navigateur sur le même réseau. Le QR code est généré sur la console, sans besoin de connexion Internet. B dans le menu Wi-Fi ramène là d'où vous l'avez ouvert.
  La page suit le mode clair ou sombre du téléphone ou de l'ordinateur ; elle s'affiche dans la première langue préférée du navigateur parmi les onze du launcher (chinois traditionnel pour Taïwan, Hong Kong et Macao), ou en anglais si aucune ne convient. Tout y est traduit, avec les mêmes noms que dans l'application. Tant qu'elle n'est pas déverrouillée, elle ne demande que le mot de passe admin et explique ce qu'on peut y faire. Une fois déverrouillée (recharger la page ne renvoie pas le mot de passe), elle propose :
  - **Envoyer des fichiers** – choisissez un dossier et déposez-y des fichiers : des ROM dans n'importe quel dossier de console, des packs de thèmes, ou une configuration dans « Configurations à importer », qui la range dans `DuoLauncher/exports` pour qu'elle apparaisse dans « Paramètres → Importer une configuration ».
  - **Les réglages Traduction IA, Images IA, Réponses vocales de l’IA et RetroAchievements**, pour coller les longues clés depuis un ordinateur. Les clés enregistrées ne sont jamais affichées en entier.
  - **Téléchargements** – toutes les configurations exportées, les thèmes exportés et les sauvegardes de parties, les plus récents en haut, avec taille et date.

  L'écran de la console reste allumé pendant le transfert, car la page n'est plus joignable une fois l'écran éteint.
  *Pourquoi :* taper une adresse sur un téléphone, c'est la partie pénible, et un appareil photo le fait en une seconde. Les téléchargements sont derrière le mot de passe parce qu'une sauvegarde complète peut contenir vos clés d'API, et une page que n'importe qui sur le même Wi-Fi peut ouvrir ne doit pas les distribuer.
- **Stockage** – une tuile de l'accueil montre le remplissage de la carte, et l'espace libre de chaque support sur l'écran du haut. À l'intérieur : la taille des jeux de chaque console, les plus gros jeux jamais lancés, et la suppression des fichiers d'un jeu (tous les disques, et les fichiers cités par un `.cue` ou un `.m3u`) après confirmation.
- **Sauvegarde des parties** – sauvegardez et restaurez les sauvegardes de DraStic, RetroArch, PPSSPP, AetherSX2, DuckStation, Mupen64Plus FZ, Azahar et Citra dans un seul zip, rangé dans `DuoLauncher/backups` sur la carte SD (sur le stockage interne s'il n'y a pas de carte). Après trois heures de jeu sans copie, le launcher vous le rappelle, ou en fait une tout seul si vous préférez (les dix copies automatiques les plus récentes sont gardées ; les vôtres ne sont jamais supprimées). Une restauration ne remplace chaque sauvegarde qu'une fois sa copie complète. Y → « Sauvegardes » copie et restaure un seul jeu à part.
- **Ranger** – « Problèmes détectés », « Stockage », « Télécharger les jaquettes », « Traduire tous les codes » et une page « Diagnostic ». « Jeux en double » et « Jeux sans jaquette » se trouvent désormais dans « Problèmes détectés ». Les outils d'IA (noms et descriptions de toute une console, genres, séries, icônes des genres, images pour les illustrations manquantes) sont dans « IA et voix → Laisser l’IA ranger la bibliothèque ».
- **Mises à jour** – « Paramètres → Système → À propos » cherche une nouvelle version une fois par jour, et la ligne « Télécharger et installer » la télécharge et l'installe sans quitter le launcher. Si GitHub est injoignable (c'est fréquent en Chine continentale), il passe tout seul par des miroirs de téléchargement, et un téléchargement coupé reprend là où il s'était arrêté ; avant l'installation, le fichier est vérifié avec le SHA-256 indiqué dans les notes de version. La première fois, Android demande d'autoriser Duo Launcher à installer des applications : autorisez, revenez, et l'installation continue d'elle-même. Une fois l'installation faite, Android ferme le launcher ; il suffit de le rouvrir. *Pourquoi :* beaucoup de joueurs n'arrivaient pas à joindre GitHub et devaient attendre qu'une copie soit déposée sur un cloud.
- **Écran d'accueil** – définissez-le comme application d'accueil par défaut pour qu'il démarre avec la console ; la tuile « Accueil Android » (ou « Paramètres → Système → Quitter vers l'accueil Android ») ramène à l'écran d'accueil du système, et « Paramètres → Système → Paramètres Android » ouvre les paramètres du système.

## Duo Library : vos jeux dans le navigateur

« Paramètres → Sauvegardes, transfert, partage → Transfert Wi-Fi », puis ouvrez la page sur un ordinateur ou un téléphone (en scannant le QR code de l'écran du haut) et saisissez le mot de passe affiché sur la console. La carte **« Bibliothèque de jeux »** ouvre Duo Library : chaque jeu avec sa jaquette, son temps de jeu et son statut, sur un écran assez grand pour tout embrasser d'un regard.

- **Trois styles, une seule bibliothèque.** On passe de l'un à l'autre en haut à droite ; le navigateur retient votre choix.
  - **Duo** – le style de la console : les icônes de consoles en pâte à modeler dans la liste et, au-dessus des jeux, la console sélectionnée sur son fond illustré, qui flotte doucement comme sur l'écran du haut. Suit le mode clair ou sombre de l'ordinateur.
  - **Boutique** – un fond sombre, de grandes jaquettes en portrait qui se soulèvent et s'illuminent sous le pointeur, une bannière pour le jeu en cours et le temps de jeu au compteur sous chaque jeu.
  - **Musée** – une entrée où vos trois jeux les plus joués trônent sur des socles éclairés, puis une salle par console (« Salle Game Boy Advance · 582 pièces exposées »), chaque jaquette dans un cadre doré sur une étagère en bois, avec son petit cartel.
- **Tout se retrouve.** Recherche par nom (le titre anglais et la série fonctionnent aussi), filtres par console, genre et statut, tri par nom, temps de jeu, dernière partie, ajout récent ou note.
- **Chaque jeu, dans le détail.** Cliquez sur un jeu pour voir sa jaquette et son fond, sa description, son temps de jeu, sa dernière partie et la taille du fichier. Vous pouvez y changer son nom, son genre, son statut, sa note, son mémo et sa description, et glisser une image sur « Jaquette », « Arrière-plan » ou « Logo du titre » pour la remplacer. Seul ce que vous avez changé est enregistré, directement dans les fichiers du launcher : la console l'affiche aussitôt, et rien ne se perd à la prochaine analyse. Un nom que vous donnez vaut pour la langue dans laquelle vous l'avez saisi ; les autres langues gardent le leur.
- **Plusieurs jeux à la fois.** Sélectionnez-en plusieurs, puis définissez leur genre ou leur statut d'un seul coup.
- **À l'aise sur un téléphone.** Sur un écran étroit, les consoles deviennent une rangée de pastilles qu'on fait défiler du doigt, et les filtres se placent côte à côte.
- **Rapide, et rien qu'à vous.** La bibliothèque est préparée dès que le transfert Wi-Fi démarre : la page s'ouvre en un instant, même avec des milliers de jeux. Comme les réglages et les téléchargements, elle demande le mot de passe affiché sur la console.

*Pourquoi :* l'écran d'une console portable est fait pour jouer, pas pour ranger deux mille jeux. Et une collection qu'on a mis des années à constituer mérite d'être regardée – sur un grand écran, dans un style à sa mesure.

## IA

Tout ce qui suit est facultatif et utilise votre propre compte. Les clés sont gardées dans les réglages du launcher, sur la console, et envoyées uniquement au service choisi. Saisissez-les dans « Paramètres → IA et voix → Services IA et clés », ou sur la page Wi-Fi depuis un ordinateur ou un téléphone.

« Paramètres → IA et voix » compte six lignes :

- **« Choisir avec l'IA »** et **« IA : à quoi jouer »** – la discussion et les six suggestions (voir [Votre compagnon IA](#votre-compagnon-ia)).
- **« Services IA et clés »** – « Traduction IA », « Images IA » et « Réponses vocales de l’IA », chacune avec son service et sa clé, et « Saisir sur un ordinateur ou un téléphone (page Wi-Fi) ».
- **« Laisser l’IA ranger la bibliothèque »** – « IA : noms et descriptions », « IA : classer par genre », « IA : séries de jeux », « IA : icônes des genres » et « IA : dessiner les images manquantes ».
- **« Historique des discussions IA »** – les conversations précédentes, et l'interrupteur « Enregistrer les discussions IA ».
- **« Utilisation et coût de l’IA ».**

*Pourquoi :* cette catégorie comptait autrefois treize lignes dans une seule liste, qui mélangeait ce qu'on utilise tous les jours et des clés qu'on ne saisit qu'une fois. Désormais, les deux choses pour lesquelles on vient sont en haut, la configuration à faire une seule fois est derrière une porte, et les tâches qui passent sur toute la bibliothèque derrière une autre.

- **Traduction IA** – DeepSeek, Qwen, OpenAI, Claude, Gemini ou toute adresse compatible OpenAI. C'est cette clé qui fait parler l'IA : la discussion, les suggestions de jeux, « Demander à l'IA », « Comment jouer », les genres et les séries, les noms de codes (tout un jeu en une requête), et les noms et descriptions de jeux dans votre langue (écrits dans les métadonnées du launcher avec le titre officiel anglais, pour qu'une bibliothèque de titres chinois se lise naturellement en anglais, et inversement). Sans clé, les codes sont traduits par des services gratuits.
- **Images IA** – une clé d'image OpenAI (le modèle d'image le plus récent auquel la clé a accès est choisi automatiquement). Jaquettes, logos de titre, fonds, images de consoles, icônes et fonds des dossiers et des tuiles, le tout dans le même style d'icônes en pâte à modeler et de papier découpé que les illustrations intégrées ; les icônes sont dessinées sur fond transparent pour que leurs parties blanches restent visibles. Une image prend environ une demi-minute. « Tester » dessine une petite image (quelques centimes) pour vérifier la clé, et quand une image échoue, le message dit pourquoi : plus de crédit, clé erronée, modèle auquel la clé n'a pas accès, problème de réseau ou filtre de sécurité. La même clé transforme votre voix en texte (`/audio/transcriptions`), puisque la console n'a pas de reconnaissance vocale à elle.
- **Réponses vocales de l’IA** – Soniox avec sa propre clé, ou OpenAI avec la clé d'image ; voix et débit (« Normal », « Rapide », « Très rapide » – « Rapide » par défaut, car les deux lisent le chinois lentement).
- **Utilisation et coût de l’IA** – chaque requête du launcher est comptée sur la console : requêtes, jetons, images et minutes de voix, avec un coût estimé pour aujourd'hui, cette semaine, ce mois-ci et au total. L'estimation s'appuie sur les tarifs publics des services pour ce que vous utilisez ; chaque prix peut être remplacé par le vôtre (autre modèle, revendeur, remise). C'est la facture de votre fournisseur qui fait foi.

## Comment il trouve vos jeux

Pas besoin de fichier de métadonnées, de scraper ni d'une organisation de dossiers particulière pour commencer : copiez les jeux sur la carte et le launcher se charge du reste. Cette section explique précisément comment, pour que vous sachiez où ranger les choses et pourquoi un jeu apparaît là où il apparaît.

### Où il cherche

- **Chaque dossier `Roms` à la racine d'un stockage** – le stockage interne et chaque carte SD. Les majuscules n'ont pas d'importance (`ROMs`, `roms`). Désactivez cette recherche dans « Paramètres → Accueil et bibliothèque → Dossiers de jeux → Trouver les dossiers Roms automatiquement ».
- **Tout dossier que vous ajoutez** dans « Paramètres → Accueil et bibliothèque → Dossiers de jeux », pour les jeux rangés ailleurs.
- **Jusqu'à trois niveaux de sous-dossiers** à partir de là. Les dossiers qui contiennent des images ou des fichiers d'émulateur sont ignorés : `media`, `images`, `videos`, `covers`, `boxart`, `screenshots`, `manuals`, `marquees`, `wheel`, `saves`, `states`, `savestates`, `bios`, `system`, `cheats`, `downloaded_media`.
- **Les jeux 3DS installés dans Azahar ou Citra** (depuis leur dossier `sdmc`) et **les jeux Android** sont ajoutés eux aussi.

Le résultat d'une analyse est conservé, si bien que l'accueil est prêt en une seconde ; les jeux copiés ensuite sont trouvés par l'analyse suivante.

*Pourquoi :* la plupart des gens ont déjà un dossier `Roms` hérité d'un autre frontend ou d'un pack de ROM. Partir de là évite d'avoir à déplacer, renommer ou configurer quoi que ce soit au préalable.

### Organisation recommandée

Un dossier par console, au nom de la console :

```
Roms/
  3DS/      NDS/      GBA/      GBC/      GB/
  NES/      SNES/     N64/      NGC/      WII/
  MD/       PS1/      PS2/      PSP/      PSV/
  SWITCH/   SATURN/   DC/       PCE/      ARCADE/  …
```

Les noms de dossiers sont comparés avec souplesse (espaces, tirets et majuscules sont ignorés), et les noms habituels de Pegasus, ES-DE et RetroArch fonctionnent aussi :

| Console | Noms de dossiers reconnus | Types de fichiers reconnus partout |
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
| PlayStation 2 | `ps2`, `playstation2` | – (exige son dossier) |
| PSP | `psp` | `.cso` |
| PS Vita | `psv`, `psvita`, `vita` | `.vpk` |
| Switch | `switch`, `ns`, `nintendoswitch` | `.nsp` `.xci` `.nsz` `.xcz` |
| Virtual Boy | `vb`, `virtualboy` | `.vb` `.vboy` |
| Master System | `sms`, `mastersystem` | `.sms` |
| Game Gear | `gg`, `gamegear` | `.gg` |
| 32X | `32x`, `sega32x`, `md32x` | `.32x` |
| Mega-CD / Sega CD | `segacd`, `megacd`, `mdcd` | – (selon le contenu) |
| Saturn | `saturn`, `ss`, `segasaturn` | – (selon le contenu) |
| Dreamcast | `dc`, `dreamcast` | `.cdi` `.gdi` |
| NAOMI / Atomiswave | `naomi`, `naomi2`, `atomiswave` | – (exige son dossier) |
| PC Engine / TurboGrafx-16 | `pce`, `pcengine`, `tg16` | `.pce` |
| PC Engine CD | `pcecd`, `pcenginecd`, `tgcd` | – (exige son dossier) |
| PC-FX | `pcfx` | – (exige son dossier) |
| Neo Geo CD | `neogeocd`, `ngcd` | – (exige son dossier) |
| Neo Geo Pocket Color | `ngpc`, `ngp`, `neogeopocket` | `.ngp` `.ngc` |
| WonderSwan | `ws`, `wonderswan` | `.ws` |
| WonderSwan Color | `wsc`, `wonderswancolor` | `.wsc` |
| Pokémon Mini | `pokemini` | `.min` |
| Atari Lynx | `lynx`, `atarilynx` | `.lnx` |
| Atari 2600 | `atari`, `atari2600`, `2600` | `.a26` |
| Game & Watch | `gw`, `gameandwatch` | `.mgw` |
| 3DO | `3do` | – (selon le contenu) |
| DOS | `dos`, `msdos`, `pc` | `.dosz` |
| Arcade | `arcade`, `mame`, `fbneo`, `fba`, `neogeo` | – (exige son dossier) |
| Capcom CPS-1 | `cps1`, `capcomcps1` | – (exige son dossier) |
| Capcom CPS-2 | `cps2`, `capcomcps2` | – (exige son dossier) |
| Capcom CPS-3 | `cps3`, `capcomcps3` | – (exige son dossier) |
| Sega Model 2 | `model2`, `segamodel2` | – (exige son dossier) |
| Sega Model 3 | `model3`, `segamodel3`, `supermodel` | – (exige son dossier) |
| Wii U | `wiiu` | `.wud` `.wux` `.wua` `.rpx` |
| PICO-8 | `pico8` | `.p8` `.p8.png` |
| J2ME | `j2me`, `java`, `javame` | – (exige son dossier) |
| EasyRPG / RPG Maker | `easyrpg`, `rpgmaker` | – (exige son dossier) |
| Atari 5200 | `atari5200`, `a5200`, `5200` | `.a52` |
| Atari 7800 | `atari7800`, `a7800`, `7800` | `.a78` |
| Symbian / N-Gage | `symbian`, `ngage` | – (exige son dossier) |
| Flash | `flash`, `swf` | – (exige son dossier) |
| BBK | `bbk`, `bubugao` | – (exige son dossier) |
| Dingoo | `dingoo`, `a320` | – (exige son dossier) |
| MSX | `msx`, `msx1`, `msx2`, `msx2plus`, `msxturbor` | `.mx1` `.mx2` (`.rom` `.dsk` `.cas` exigent le dossier) |
| OpenBOR | `openbor`, `bor` | – (exige son dossier) |
| PC-98 | `pc98`, `pc9801`, `pc9821` | `.d88` `.d98` (`.hdi` `.fdi` `.hdm` `.nhd` exigent le dossier) |
| Sharp X68000 | `x68000`, `x68k` | `.dim` `.xdf` `.hdf` exigent le dossier |
| Amiga | `amiga`, `amiga500`, `amiga1200` | `.adf` `.adz` `.dms` `.ipf` (`.lha` exigent le dossier) |
| Commodore 64 | `c64`, `commodore64` | `.d64` `.d71` `.d81` `.g64` `.t64` (`.crt` `.prg` exigent le dossier) |
| ZX Spectrum | `zx`, `zxspectrum`, `spectrum` | `.tzx` `.szx` (`.tap` `.z80` `.sna` `.trd` exigent le dossier) |
| ScummVM | `scummvm` | `.scummvm` (`.svm` exigent le dossier) |
| Neo Geo AES | `aes`, `neogeoaes` | – (exige son dossier) |
| ColecoVision | `coleco`, `colecovision` | `.col` exigent le dossier |
| Intellivision | `intellivision`, `intv` | `.int` `.itv` exigent le dossier |
| Atari Jaguar | `jaguar`, `atarijaguar` | `.j64` (`.jag` exigent le dossier) |
| Sega SG-1000 | `sg1000`, `sc3000` | `.sg` `.sc` exigent le dossier |

Les fichiers 3DS compressés par Azahar (`.zcci`, `.zcxi`, `.zcia` et `.z3dsx`, créés avec son outil *Compress ROM File*) apparaissent comme n'importe quel jeu 3DS. Leur icône et leur musique de bannière restent dans la compression : ils prennent donc leur jaquette dans les collections en ligne. Les dossiers CPS1, CPS2 et CPS3 deviennent chacun une console à part, avec leur propre image et leur propre couleur, au lieu d'être regroupés dans un seul dossier Arcade ; il en va de même pour Model 2 et Model 3. Aucun émulateur Android ne fait encore tourner le Model 3 ; MAME lance une partie des jeux Model 2, et *Une autre application…* permet d'en choisir un autre.

**Les fichiers groupés 3DS** (`.bcci`, `.bcxi`, `.bcia` : un jeu avec sa mise à jour et ses DLC dans un seul fichier) demandent Azahar 2127 ou plus récent. Le launcher cherche parmi les Azahar installés celui qui sait les ouvrir et l'utilise, ou vous invite à faire la mise à jour s'il n'y en a aucun. **Les jeux 3DS chiffrés** ne s'ouvrent que dans AzaharPlus : ils y démarrent donc dès qu'il est installé, quoi que dise la liste du pack. Un dossier `fds` devient une page à part, *Famicom Disk System*, juste après la NES ; il utilise les émulateurs NES, et le temps de jeu comme les favoris de la page NES sont conservés. **Peanuts Native** (Switch) : placez dans le dossier `switch` les fichiers `.nutshell` qu'il crée pour ses jeux, ou des fichiers `.nup` ; ils s'ouvrent dans Peanuts, et les autres jeux Switch gardent votre émulateur habituel.

Les packs comme Pegasus G nomment souvent leurs collections en chinois : 光枪街机 (arcade au pistolet optique), 竖版飞机 (shoot 'em up verticaux), 街霸 (Street Fighter), 合金弹头 (Metal Slug), 拳皇 (King of Fighters), 塞班 (Symbian), 步步高 (BBK), 原生 (jeux Android natifs). Une collection dont le nom contient l'un de ces mots, ou son équivalent anglais, reçoit l'icône et le fond qui vont avec ; si elle n'apporte pas de ligne de lancement, elle reçoit aussi un émulateur par défaut d'après son nom (FinalBurn Neo pour les différents types d'arcade).

### Dossiers mélangés, et ce qui exige son propre dossier

Vous pouvez aussi tout mettre dans un seul dossier. Pour chaque fichier, le launcher se pose ces questions, dans cet ordre :

1. **Avez-vous indiqué à quelle console il appartient ?** (voir le dernier point ci-dessous)
2. **Le nom de son dossier le dit-il ?**
3. **Son type de fichier n'appartient-il qu'à une seule console ?** (colonne de droite ci-dessus)
4. **Que dit le fichier lui-même ?** Pour les types de fichiers partagés par plusieurs consoles, il lit quelques octets au début du fichier – c'est rapide, même sur une grosse carte :
   - `.iso` – les disques GameCube, Wii, PSP, PlayStation, Saturn, Mega-CD et 3DO portent chacun leur propre marque ; un disque PlayStation de plus de 900 Mo est compté comme PS2.
   - `.rvz`, `.wia`, `.ciso` – l'en-tête du disque distingue la GameCube de la Wii. (Le `.gcz` ne permet pas de les distinguer et est compté comme GameCube.)
   - `.cue` – la première piste du `.bin` qu'il cite : PlayStation, Saturn, Mega-CD ou 3DO.
   - `.chd` – un GD-ROM Dreamcast ou un DVD PS2 ; les images CD des autres consoles exigent leur dossier.
   - `.zip` – un seul jeu à l'intérieur (quatre fichiers au plus) dont le type n'appartient qu'à une console, par exemple un `.gba` dans un `.zip`. Les sets d'arcade, composés de nombreuses parties, exigent un dossier d'arcade.
   - `.m3u` – la console de son premier disque.

Ce qui reste inconnu après tout cela (un `.7z`, par exemple, ou le `.zip` d'un jeu d'arcade hors d'un dossier d'arcade) n'est pas écarté : il atterrit dans un dossier **Non reconnus** sur l'accueil. Appuyez sur A ou Y sur un tel jeu et choisissez sa console une bonne fois pour toutes ; le choix est mémorisé, résiste aux nouvelles analyses et s'annule avec Y → Pour quelle console ? → Rétablir par défaut. Pour les paires `.cue` + `.bin` de la PlayStation, seul le `.cue` est listé. La page [« Problèmes détectés »](#outils-pratiques) compte ces fichiers sous « Fichiers non reconnus » et vous ouvrent le dossier.

*Pourquoi :* mal deviner est pire que ne pas deviner – un jeu PS2 pris pour un jeu PSP ne démarrerait pas. Le launcher ne tranche donc que lorsque le dossier, le type de fichier ou l'en-tête du fichier donne une réponse claire, et pour le reste il vous pose la question au lieu de le cacher.

### D'où viennent les noms, les images et les détails

Pour chaque jeu, la première source qui a quelque chose l'emporte :

1. **Le dossier du launcher, `DuoLauncher/`** (voir plus bas) – vos corrections, les traductions de l'IA, les genres et les séries. Rien ne passe avant.
2. **Pegasus** – un `metadata.pegasus.txt` dans le dossier des jeux, avec ses titres, descriptions, images, lignes de lancement et listes multi-disques. Les jeux copiés ensuite sans entrée apparaissent quand même.
3. **ES-DE / EmulationStation** – `gamelist.xml` à côté des jeux ou dans `ES-DE/gamelists/`, et les images dans `downloaded_media/`.
4. **Les images à côté des jeux** – `media/<file name without extension>/`, ou une image du même nom dans `covers/`, `images/` ou `boxart/`.
5. **Les vignettes de RetroArch.**
6. **La table de jeux intégrée** (3 860 noms de fichiers connus) – titre officiel anglais, genre et série.
7. **Le nom du fichier** lui-même.

Quand un jeu a des images de plusieurs frontends, « Paramètres → Accueil et bibliothèque → Sources des images » fixe laquelle passe en premier : Pegasus, ES-DE ou les miniatures RetroArch, dans l'ordre ci-dessus tant que vous n'y touchez pas. Un jeu peut en utiliser une autre : Y → Infos du jeu → Source des images, qui indique aussi ce que chaque source a pour ce jeu. Les images de votre propre dossier `DuoLauncher` passent toujours avant. Une quatrième source, *Image au nom du jeu*, prend comme jaquette `Zelda.png` posé à côté de `Zelda.gba`, ou rangé dans un dossier `covers`, `images` ou `boxart` voisin.

Les fichiers des autres frontends sont seulement lus, jamais modifiés : Pegasus, ES-DE et Duo Launcher peuvent partager la même carte.

*Pourquoi :* vos propres modifications doivent toujours l'emporter, mais tout ce que vous ou un autre frontend avez déjà rassemblé doit servir, pas finir à la poubelle.

### Ce que contient le dossier `DuoLauncher`

Le launcher range ses propres fichiers dans un dossier `DuoLauncher` à la racine d'un stockage. Par défaut, ce qui concerne une console se trouve sur le stockage qui contient ses jeux (en général la carte SD) ; « Paramètres → Sauvegardes, transfert, partage → Emplacement des données » permet de tout mettre sur la carte ou sur le stockage interne (voir [Paramètres et partage](#paramètres-et-partage)). Les listes de codes et les listes de disques restent toujours sur le stockage interne :

| Chemin | Contenu |
|---|---|
| `DuoLauncher/<console>/metadata.txt` | Noms, descriptions et titres anglais ajoutés par vous ou par l'IA (format Pegasus, voir [Vos propres infos de jeu](#vos-propres-infos-de-jeu)) |
| `DuoLauncher/<console>/media/<file name without extension>/` | Vos logos, jaquettes et fonds, faits maison ou téléchargés |
| `DuoLauncher/<console>/genres.txt`, `series.txt` | Le genre et la série de chaque jeu |
| `DuoLauncher/cheats/NDS/` | Les listes complètes de codes NDS (stockage interne) |
| `DuoLauncher/m3u/` | Les listes de disques des jeux multi-disques (stockage interne) |
| `DuoLauncher/themes/` | Les packs de thèmes (sur n'importe quel stockage) |
| `DuoLauncher/backups/` | Les copies de secours des sauvegardes (sur la carte SD quand elle a un dossier `DuoLauncher`) |
| `DuoLauncher/exports/` | Les configurations et thèmes exportés |
| `DuoLauncher/profile/` | La copie automatique de vos réglages et de votre historique (sur le stockage choisi dans « Emplacement des données ») |
| `DuoLauncher/catalog.tsv` | La liste de toute votre bibliothèque, écrite pour votre propre usage |

Les réglages comme la disposition de l'accueil, les dossiers, les choix d'émulateurs et le temps de jeu sont gardés dans l'application, avec une copie tenue à jour toute seule dans `DuoLauncher/profile/` ; « Paramètres → Sauvegardes, transfert, partage → Exporter ma configuration » peut les enregistrer, avec tout ce qui précède, dans un seul fichier (voir [Paramètres et partage](#paramètres-et-partage)).

## Vos propres infos de jeu

Placez un dossier `DuoLauncher` à la racine de la carte SD (ou du stockage interne) pour ajouter ou corriger des noms, des descriptions et des images sans toucher aux fichiers des autres frontends. Ce qui s'y trouve l'emporte sur Pegasus, ES-DE et les données du jeu lui-même.

```
DuoLauncher/
  3DS/metadata.txt
  3DS/media/<file name without extension>/logo.png   (also cover.png, background.png)
  NDS/metadata.txt
```

`metadata.txt` utilise le format Pegasus. Les entrées sont associées par `file:`, ou par `titleid:` pour les jeux 3DS installés dans un émulateur :

```
game: 勇者派遣会社
titleid: 0004000000065600
description: …
```

Les noms et les descriptions peuvent être donnés par langue avec `name.<language>:` et `description.<language>:` (`en`, `zh-CN`, `zh-TW`, `ja`, `ko`, `fr`, `es`, `de`, `it`, `pt`, `ru` ; `zh` couvre les deux chinois). Ils sont utilisés quand le launcher tourne dans cette langue, si bien qu'un même dossier peut servir à des joueurs de plusieurs langues :

```
game: 塞尔达传说 姆祖拉的假面
file: 塞尔达传说 姆祖拉的假面 汉化版.cci
name.en: The Legend of Zelda: Majora's Mask 3D
description.en: Link has three days before the moon falls on Termina…
```

## Thèmes

« Paramètres → Apparence et son → Thème » propose sept thèmes de couleurs intégrés (bleu, rouge, vert, violet, orange, rose, graphite), des **couleurs personnalisées** (choisissez une couleur principale et une couleur de fond ; toutes les nuances des modes clair et sombre en sont déduites), et tous les packs de thèmes installés. Un thème colore les deux écrans, y compris les fonds en dessin au trait de l'écran du haut. Pour les thèmes de couleurs, « Teinte du fond » (« Aucune », « Légère », « Normale », « Forte ») règle la part de couleur qui atteint les fonds et les cartes – « Aucune » garde la couleur dans les menus et les boutons, sur un fond neutre – et « Profondeur du fond » les rend plus clairs ou plus profonds, en mode clair comme en mode sombre. Le pack **Pixel** intégré est un univers à lui seul : des consoles en pixel art et des fonds de ciel pixelisé.

Un pack de thèmes est un dossier (ou le `.zip` d'un dossier, décompressé à la première utilisation) placé dans `DuoLauncher/themes/` sur la carte SD ou le stockage interne. Tout est facultatif ; ce qu'un thème ne fournit pas vient de l'apparence intégrée, si bien qu'un thème peut se limiter à quelques couleurs.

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

`theme.txt` se compose de lignes `key: value` : `color.<name>` pour le mode clair et `dark.color.<name>` pour le mode sombre, avec des noms comme `accent`, `shelf-top`, `shelf-bottom`, `card`, `text`, `pill`, `footer`, `backdrop-paper` / `backdrop-ink` (le dessin au trait de l'écran du haut) et `folder.<type>` pour les dossiers de l'accueil. `base-color: #RRGGBB` suffit à lui seul pour une palette complète. [themes/sakura](themes/sakura/theme.txt) est un exemple complet où chaque clé est expliquée. Le réglage « Musique de fond » n'apparaît dans les paramètres que lorsqu'un thème contient de la musique. « Paramètres → Sauvegardes, transfert, partage → Exporter le thème actuel » enregistre tout ce que vous avez configuré dans un zip placé dans `DuoLauncher/exports/`, que d'autres peuvent déposer dans leur propre dossier `themes/` ; vos propres images l'accompagnent dans `own/`.

## Compilation

Ni Android Studio ni Gradle ne sont nécessaires – seulement les outils en ligne de commande du SDK Android (build-tools 35, plateforme android-35) et un JDK 17 ou plus récent :

```powershell
powershell -File build.ps1            # builds DuoLauncher.apk
powershell -File build.ps1 -Install   # also installs over adb, grants file access and starts it
```

Une clé de signature de débogage (`debug.keystore`) est générée à la première compilation et n'est pas versionnée. `shot.ps1` envoie des pressions de touches via adb et enregistre des captures des deux écrans, ce qui est pratique quand on travaille sur l'interface.

## Illustrations

`assets/consoles/<type>.png` (icônes réalistes des consoles, des tuiles et des genres), `assets/consoles_classic/` (les anciennes icônes mignonnes, en WebP), `assets/consoles_old/` (les icônes d'avant la 1.8.0) et `assets/backgrounds/<type>.jpg` (fonds en papier découpé façon dessin au trait, avec leurs propres versions pour le mode sombre dans `backgrounds/dark/`) ont été créés pour ce projet. Les fonds sont en niveaux de gris, pour qu'un thème de couleurs puisse les teinter. Les consoles sans image se rabattent sur une console dessinée.

## Notes de lancement

- AzaharPlus n'accepte qu'une URI d'arborescence située sous un dossier auquel il a déjà accès :
  `content://com.android.externalstorage.documents/tree/<volume>%3ARoms%2F3DS/document/<volume>%3ARoms%2F3DS%2F<file>`
- Citra MMJ : `org.citra.emu/org.citra.emu.ui.EmulationActivity` avec `-e GamePath <path>`.
- Citra MMJ (mode performance) est la même version réempaquetée sous le nom `com.antutu.ABenchMark` ; beaucoup de versions d'Android font tourner ce nom de paquet à pleine fréquence CPU/GPU. Elle n'est proposée que si ce paquet contient vraiment Citra.
- DraStic, tel qu'il est fourni sur les consoles Retroid, attend `-e GAMEPATH "/sf<path>"` ; une variante « plain path » est proposée pour les versions d'origine.
- RetroArch : `com.retroarch.aarch64/...RetroActivityFuture` avec `-e ROM`, `-e LIBRETRO <core>` et `-e CONFIGFILE`. Le fichier de configuration indiqué dans la ligne de lancement est conservé : sur la Duo, le `retroarch.cfg` de RetroArch affiche en plein format les cadres par système de Retroid, alors que le `retroarch1920x1080.cfg` par écran de Retroid affiche les jeux en petit dans un cadre de télévision.
- Dolphin (MMJR et officiel) : `.../ui.main.MainActivity` avec `--es AutoStartFile <path>`.
- ARMSX2, AetherSX2, Eden, PPSSPP et Mupen64Plus FZ reçoivent le jeu sous forme de lien `content://com.duo.launcher.rom/...` en lecture seule, avec une autorisation de lecture ponctuelle : ils n'ont besoin d'aucun accès aux dossiers de leur côté.
- Vita3K : `org.vita3k.emulator/.Emulator` avec l'extra de type tableau de chaînes `AppStartParameters = ["-r", "<title ID>"]`.
- Les lignes de lancement présentes dans les métadonnées Pegasus sont utilisées telles quelles.

### Citra MMJ sur une console à deux écrans

Par défaut, Citra MMJ met l'écran tactile sur l'écran du haut. Pour avoir l'image principale en haut et masquer les boutons à l'écran, fermez Citra et réglez dans `/sdcard/citra-emu/config/config-mmj.ini` :

```ini
[Controls]
input_overlay_hide = True
[Layout]
landscape_swap_screen = True
```

## Retours

Duo Launcher se façonne selon la manière dont on s'en sert. S'il manque quelque chose, si un point n'est pas clair ou ne marche pas – ou si vous avez créé un thème qui mérite d'être partagé – ouvrez un [ticket](https://github.com/GenKnot/DuoLauncher/issues).

## Licence

[MIT](LICENSE)
