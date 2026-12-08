"""README changes for 1.7.3: the Handheld home style, game page layouts and the scrolling description, clock / Wi-Fi /
battery options, the key bar, Android games spotted automatically, shortcuts, games on the home page, RetroArch's
other cores and the picture named like the game.

    python tools/readme_173.py        (edits all 11 READMEs in place)

The lines it changes are found by tools/readme_anchors.py; the new text is written per language.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from readme_anchors import find  # noqa: E402

ROOT = os.path.join(HERE, '..')

T = {
    'README.md': dict(
        why=("Three interfaces in one launcher", "Four interfaces in one launcher"),
        why_sent=" *Handheld home* is plain and white, like a handheld's own home menu: the chosen cover or console alone in the middle of the upper screen, slow S-shaped waves behind it.",
        hl="- **Four interface styles** – Duo Launcher 1 (coloured folders), Duo Launcher 2 (big tiles, a console stage on the upper screen, flowing waves), PSP style (consoles in a row, games below) and Handheld home (plain white cards, one cover in the middle, slow S-shaped waves). One setting, and the same library looks completely different.",
        style="- **Interface style** (Settings → Look and sound → Interface style) – four ways to show the same library:",
        yours=("three interface styles", "four interface styles"),
        dl2=" On a game, *Game page layout* chooses how the upper screen is laid out: *Picture on the left* with the name, facts and description beside it; *Full-screen picture*, with the words over its darkened lower part; or *Cover in the middle*, the box art whole with its name under it. A description longer than its space scrolls with the right stick, and a thin bar shows how far you are.",
        handheld="  - *Handheld home* – clean and white (graphite in dark mode), like the home menu of a handheld console. The upper screen shows only what is chosen: a console on a round stand, or a game's cover on a white card in the middle with its name and facts under it, over slow S-shaped ribbons of colour. The lower screen keeps the pages of Duo Launcher 2, every tile on the same plain card so the pictures do the talking. The covers either side of the chosen game are loaded ahead, so moving along never shows a small picture that jumps to full size. *Why:* some players wanted something calmer than the stage and waves of Duo Launcher 2 – a home that looks like the handheld's own.",
        status="- **Clock, Wi-Fi and battery** (Settings → Look and sound → Battery) – the battery can be *Classic*, *Bars (3DS style)*, a *Ring* or the *Percentage only*, in the style's colour or one you pick, with the percentage on either side or hidden, or switched off altogether. A Wi-Fi signal can sit left or right of the clock, or be left out. In Duo Launcher 2 the pill behind them is exactly as wide as what it holds. *Why:* players coming from a 3DS or a PSP asked for the corner they were used to, and anything on screen should be yours to turn off.",
        keybar="- **Key bar** (Settings → Look and sound → Key bar) – the hints along the bottom of the lower screen can go as a whole, giving the games that room, or one at a time (A, B, Y, SELECT, X, R, L, *hold A to move*). The buttons work the same either way, and the settings page keeps its bar. *Key hints on the upper screen* turns off the A / Y hints up there. *Why:* once you know the buttons, the hints are only clutter.",
        android=" Many games, Chinese releases especially, never say they are games and used to land among the apps. *Spot Android games automatically* (Settings → Home and library, on by default) recognises them by their game engine (Unity, Unreal, Cocos, Godot, SDL and others) or their studio and puts them in Android games. When it gets one wrong, Y → *Move to Apps* or *Move to Android games* puts it right, and that choice is kept.",
        cuts="- **Shortcuts** – games without a file of their own (Steam and Windows games in Winlator, PC games streamed with DroidDeck or Moonlight, a web page) can be added as shortcuts, and they gather in a Shortcuts folder. The *New* tile (*New shortcut*), the *Add shortcut* tile inside the folder, or Settings → Home and library → *Add a shortcut from an app* list the apps that can make one. With Duo Launcher as the default home screen, *Add to home screen* inside those apps lands here too. Y → *Remove this shortcut* takes one away. *Why:* these games used to start only from inside their own app; now they sit with everything else.",
        pins="- **Games on the home page** – Y → *Put on the home page* adds a tile for one game to the home page, next to the consoles, that starts it straight away (in the by-console view). Hold A to move it; the game stays in its console as well.",
        desc=" Y → Game info → *Description* shows the whole description on the upper screen; up/down or the stick scrolls it.",
        ra=" *RetroArch: other core…* in the same menu plays with any RetroArch core: it lists every core that runs the console, or takes a core's name typed in. Download the core in RetroArch first (Main Menu › Load Core › Download a Core).",
        src=" A fourth source, *Picture named like the game*, uses `Zelda.png` next to `Zelda.gba`, or in a `covers`, `images` or `boxart` folder beside it, as the cover.",
    ),
    'README.zh-CN.md': dict(
        why=("一个启动器，三种界面。", "一个启动器，四种界面。"),
        why_sent="「掌机主页风」白净简单，像掌机自己的主页：上屏正中只放选中的封面或主机，后面是慢慢飘的 S 形波浪。",
        hl="- **四种界面风格**：Duo Launcher 1（彩色文件夹）、Duo Launcher 2（大方块翻页，上屏像展台一样摆着主机，背景波浪流动）、PSP 风格（主机横排，游戏挂在下面）和掌机主页风（白色卡片，上屏正中一张封面，S 形波浪慢慢飘）。改一个设置，同一个游戏库就完全换了个样子。",
        style="- **界面风格**（「设置 → 外观与声音 → 界面风格」）：同一个游戏库，四种样子：",
        yours=("三种界面风格", "四种界面风格"),
        dl2="选中游戏时，「游戏页版式」决定上屏怎么排：「图在左边」，名字、信息和简介放在右边；「图铺满」，字压在图下半部分的暗影上；「封面居中」，整张封面放中间，名字在下面。简介比地方长时，用右摇杆滚动，旁边一根细条告诉你看到哪儿了。",
        handheld="  - 「掌机主页风」：白净简单（深色模式是石墨灰），像掌机自己的主页。上屏只放选中的东西：主机站在一个圆台上，或者游戏封面放在正中一张白卡片上，下面是名字和信息，背后是慢慢飘的 S 形彩色波浪。下屏沿用 Duo Launcher 2 的翻页方块，每个格子都是同样的素色卡片，让图片自己说话。选中游戏左右几个的封面会提前加载，往旁边走时不会先闪一张小图再拉大。*为什么：* 有玩家觉得 Duo Launcher 2 的展台和波浪太热闹，想要一个看起来像掌机原生主页的安静样子。",
        status="- **时间、WiFi 和电量**（「设置 → 外观与声音 → 电量显示」）：电量可以是「经典」「分格（3DS 风）」「圆环」或「只显示百分比」，颜色跟随风格或自己挑，百分比放左边、右边或不显示，也可以整个关掉。WiFi 信号可以放在时间左边或右边，也可以不显示。在 Duo Launcher 2 里，后面那块胶囊的宽度正好包住里面的东西。*为什么：* 从 3DS、PSP 过来的玩家想要熟悉的右上角，而且屏幕上显示的东西都应该能关。",
        keybar="- **底部按键栏**（「设置 → 外观与声音 → 底部按键栏」）：下屏最下面那条按键提示可以整条隐藏，把地方让给游戏；也可以一项一项关（A、B、Y、SELECT、X、R、L、「按住 A 移动」）。按键照常能用，设置页里仍然显示按键栏。「上屏按键提示」可以关掉上屏的 A、Y 提示。*为什么：* 按键记熟以后，这些提示就只是占地方。",
        android="很多游戏（尤其国内版）没在安装包里写自己是游戏，以前会跑到应用里。「自动认出安卓游戏」（「设置 → 主页与游戏库」，默认打开）会按游戏引擎（Unity、Unreal、Cocos、Godot、SDL 等）或开发商认出它们，放进安卓游戏。认错了的话，Y →「移到应用」或「移到安卓游戏」就能挪过去，并且会记住。",
        cuts="- **快捷方式**：没有游戏文件的游戏（Winlator 里的 Steam、Windows 游戏，DroidDeck、Moonlight 串流的电脑游戏，一个网页）可以做成快捷方式，统一放在「快捷方式」文件夹里。「新建」格子（「新建快捷方式」）、文件夹里的「添加快捷方式」格子，或「设置 → 主页与游戏库 → 从应用添加快捷方式」都会列出能做快捷方式的应用。把 Duo Launcher 设为默认桌面后，在这些应用里点「添加到桌面」也会出现在这里。Y →「移除这个快捷方式」可以删掉。*为什么：* 这些游戏以前只能先打开它们的应用再找；现在和其他游戏放在一起。",
        pins="- **把游戏放到主页**：Y →「放到主页」会在主页上加一个格子，和主机并排，点一下直接开这个游戏（按主机显示时）。按住 A 可以挪位置；游戏本身还留在原来的主机里。",
        desc="Y → 游戏资料 →「简介」可以在上屏看完整的简介，上下键或摇杆滚动。",
        ra="同一个菜单里的「RetroArch 其他核心…」可以用 RetroArch 的任意核心来玩：列出能跑这个主机的全部核心，也可以自己输入核心名。核心要先在 RetroArch 里下载（主菜单 › 加载核心 › 下载核心）。",
        src="还有第四个来源「游戏旁的同名图片」：`Zelda.gba` 旁边的 `Zelda.png`，或者它旁边 `covers`、`images`、`boxart` 文件夹里的同名图片，会被用作封面。",
    ),
    'README.zh-TW.md': dict(
        why=("一個啟動器，三種介面。", "一個啟動器，四種介面。"),
        why_sent="「掌機主頁風」乾淨簡單，像掌機自己的主頁：上螢幕正中只放選到的封面或主機，背後是緩緩飄動的 S 形波浪。",
        hl="- **四種介面風格**：Duo Launcher 1（彩色資料夾）、Duo Launcher 2（大方塊翻頁，上螢幕像展示台一樣擺著主機，背景波浪流動）、PSP 風格（主機橫排，遊戲掛在下面）和掌機主頁風（白色卡片，上螢幕正中一張封面，S 形波浪緩緩飄動）。只改一個設定，同一個遊戲庫就整個換了樣子。",
        style="- **介面風格**（「設定 → 外觀與聲音 → 介面風格」）：同一個遊戲庫，四種樣子：",
        yours=("三種介面風格", "四種介面風格"),
        dl2="選到遊戲時，「遊戲頁版式」決定上螢幕怎麼排：「圖在左邊」，名稱、資訊和簡介放在右邊；「圖鋪滿」，文字壓在圖片下半部的暗影上；「封面置中」，整張封面放中間，名稱在下面。簡介比空間長時，用右搖桿捲動，旁邊一條細條顯示看到哪裡。",
        handheld="  - 「掌機主頁風」：乾淨的白色（深色模式是石墨灰），像掌機自己的主頁。上螢幕只放選到的東西：主機站在圓台上，或遊戲封面放在正中一張白卡片上，下面是名稱和資訊，背後是緩緩飄動的 S 形彩色波浪。下螢幕沿用 Duo Launcher 2 的翻頁方塊，每個格子都是同樣的素色卡片，讓圖片自己說話。選到的遊戲左右幾款的封面會先載入，往旁邊移動時不會先閃一張小圖再放大。*為什麼：* 有玩家覺得 Duo Launcher 2 的展示台和波浪太熱鬧，想要一個像掌機原生主頁的安靜樣子。",
        status="- **時間、WiFi 和電量**（「設定 → 外觀與聲音 → 電量顯示」）：電量可以是「經典」「分格（3DS 風）」「圓環」或「只顯示百分比」，顏色跟隨風格或自己挑，百分比放左邊、右邊或不顯示，也可以整個關掉。WiFi 訊號可以放在時間左邊或右邊，也可以不顯示。在 Duo Launcher 2 裡，後面那塊膠囊的寬度剛好包住裡面的東西。*為什麼：* 從 3DS、PSP 過來的玩家想要熟悉的右上角，而且螢幕上顯示的東西都應該能關。",
        keybar="- **底部按鍵列**（「設定 → 外觀與聲音 → 底部按鍵列」）：下螢幕最下面那條按鍵提示可以整條隱藏，把空間讓給遊戲；也可以一項一項關（A、B、Y、SELECT、X、R、L、「按住 A 移動」）。按鍵照常能用，設定頁仍然顯示按鍵列。「上螢幕按鍵提示」可以關掉上螢幕的 A、Y 提示。*為什麼：* 按鍵記熟以後，這些提示就只是佔空間。",
        android="很多遊戲（尤其中國大陸版）沒在安裝包裡標明自己是遊戲，以前會跑到應用程式裡。「自動認出 Android 遊戲」（「設定 → 主頁與遊戲庫」，預設開啟）會依遊戲引擎（Unity、Unreal、Cocos、Godot、SDL 等）或開發商認出它們，放進 Android 遊戲。認錯的話，Y →「移到應用程式」或「移到安卓遊戲」就能移過去，而且會記住。",
        cuts="- **捷徑**：沒有遊戲檔案的遊戲（Winlator 裡的 Steam、Windows 遊戲，DroidDeck、Moonlight 串流的電腦遊戲，一個網頁）可以做成捷徑，統一放在「捷徑」資料夾。「新增」格子（「新增捷徑」）、資料夾裡的「新增捷徑」格子，或「設定 → 主頁與遊戲庫 → 從應用程式新增捷徑」都會列出能建立捷徑的應用程式。把 Duo Launcher 設為預設桌面後，在這些應用程式裡點「加到主畫面」也會出現在這裡。Y →「移除這個捷徑」可以刪掉。*為什麼：* 這些遊戲以前只能先開它們的應用程式再找；現在和其他遊戲放在一起。",
        pins="- **把遊戲放到主頁**：Y →「放到主頁」會在主頁加一個格子，和主機並排，點一下直接開這款遊戲（依主機顯示時）。按住 A 可以移動位置；遊戲本身仍留在原來的主機裡。",
        desc="Y → 遊戲資料 →「簡介」可以在上螢幕看完整簡介，上下鍵或搖桿捲動。",
        ra="同一個選單裡的「RetroArch 其他核心…」可以用 RetroArch 的任何核心來玩：列出能跑這台主機的全部核心，也可以自己輸入核心名稱。核心要先在 RetroArch 裡下載（主選單 › 載入核心 › 下載核心）。",
        src="還有第四個來源「遊戲旁的同名圖片」：`Zelda.gba` 旁邊的 `Zelda.png`，或旁邊 `covers`、`images`、`boxart` 資料夾裡的同名圖片，會被當作封面。",
    ),
    'README.ja.md': dict(
        why=("1 つのランチャーで、3 つの見た目。", "1 つのランチャーで、4 つの見た目。"),
        why_sent="「携帯機ホーム風」は白くすっきりした、携帯ゲーム機そのもののホーム画面のような見た目で、上画面の中央には選んだパッケージか機種だけが置かれ、後ろを S 字の波がゆっくり流れます。",
        hl="- **4 つの画面のスタイル** — Duo Launcher 1（カラフルなフォルダー）、Duo Launcher 2（大きなタイル、機種を飾る上画面のステージ、流れる波）、PSP 風（機種が横一列、ゲームはその下）、携帯機ホーム風（白いカード、中央に 1 枚のパッケージ、ゆっくり流れる S 字の波）。設定を 1 つ変えるだけで、同じライブラリがまるで別物に見えます。",
        style="- **画面のスタイル**（「設定 → 外観とサウンド → 画面のスタイル」） — 同じライブラリを 4 通りに見せます。",
        yours=("3 つの画面のスタイル", "4 つの画面のスタイル"),
        dl2="ゲームを選んだときの上画面は「ゲームページのレイアウト」で選べます。「画像を左に」は名前・情報・紹介文を右側に、「画像を全面に」は暗くした画像の下半分に文字を重ね、「パッケージを中央に」はパッケージ全体を中央に置いて名前をその下に表示します。紹介文が収まらないときは右スティックでスクロールでき、細いバーでどこまで読んだか分かります。",
        handheld="  - 「携帯機ホーム風」 — 白くすっきりした（ダークモードではグラファイト）、携帯ゲーム機のホーム画面のような見た目。上画面には選んだものだけ：丸い台に乗った機種か、中央の白いカードに載ったゲームのパッケージと、その下の名前と情報。後ろでは色の付いた S 字のリボンがゆっくり流れます。下画面は Duo Launcher 2 のページ送りのタイルのままで、どのタイルも同じ無地のカードなので、絵がそのまま目に入ります。選んだゲームの前後のパッケージは先に読み込むので、隣へ移るときに小さな絵がぱっと大きくなることはありません。*理由：* Duo Launcher 2 のステージと波はにぎやかすぎる、本体のホームのような落ち着いた画面がほしい、という声があったからです。",
        status="- **時計、Wi-Fi、バッテリー**（「設定 → 外観とサウンド → バッテリー表示」） — バッテリーは「クラシック」「目盛り（3DS 風）」「リング」「パーセントのみ」から選べ、色はスタイルに合わせるか自分で選びます。パーセントは左右どちらかに置くか隠せ、バッテリー表示ごと消すこともできます。Wi-Fi の電波は時計の左右どちらかに置くか、表示しないこともできます。Duo Launcher 2 では、後ろのカプセルが中身にぴったりの幅になります。*理由：* 3DS や PSP から来た人は見慣れた右上がほしいし、画面に出るものはすべて消せるべきだからです。",
        keybar="- **下部のキーバー**（「設定 → 外観とサウンド → 下部のキーバー」） — 下画面の一番下にあるボタンガイドは、まるごと隠してゲームに場所を譲ることも、1 つずつ消すこともできます（A、B、Y、SELECT、X、R、L、「A 長押しで移動」）。ボタンはどちらでも同じように使え、設定画面ではキーバーが出たままです。「上画面のキー案内」で上画面の A・Y の案内も消せます。*理由：* ボタンを覚えてしまえば、案内はただの飾りになるからです。",
        android="多くのゲーム（特に中国向け版）は自分がゲームだと名乗っておらず、以前はアプリの中に紛れていました。「Android ゲームを自動で見分ける」（「設定 → ホームとライブラリ」、初期設定はオン）は、ゲームエンジン（Unity、Unreal、Cocos、Godot、SDL など）や開発会社からそれを見分け、Android ゲームに入れます。間違えたときは Y →「アプリへ移動」か「Android ゲームへ移動」で直せ、その選択は記憶されます。",
        cuts="- **ショートカット** — 自分のファイルを持たないゲーム（Winlator の Steam や Windows のゲーム、DroidDeck や Moonlight でストリーミングする PC ゲーム、Web ページ）はショートカットとして追加でき、「ショートカット」フォルダーにまとまります。「新規作成」タイル（「新しいショートカット」）、フォルダー内の「ショートカットを追加」タイル、または「設定 → ホームとライブラリ → アプリからショートカットを追加」で、ショートカットを作れるアプリが並びます。Duo Launcher を既定のホームアプリにしておけば、それらのアプリの「ホーム画面に追加」もここに入ります。Y →「このショートカットを削除」で消せます。*理由：* こうしたゲームは、これまでアプリを開いてからでないと始められませんでした。今はほかのゲームと同じ場所に並びます。",
        pins="- **ゲームをホームに置く** — Y →「ホームに置く」で、そのゲームをすぐ起動するタイルがホームの機種の隣に加わります（機種別表示のとき）。A 長押しで動かせ、ゲームは元の機種フォルダーにも残ります。",
        desc="Y → ゲーム情報 →「紹介文」で、紹介文全体を上画面で読めます。上下キーかスティックでスクロールします。",
        ra="同じメニューの「RetroArch：ほかのコア…」では、RetroArch のどのコアでも遊べます。その機種を動かせるコアを全部並べるほか、コア名を入力することもできます。コアは先に RetroArch でダウンロードしておいてください（メインメニュー › コアをロード › コアをダウンロード）。",
        src="4 つ目の取得元「ゲームと同じ名前の画像」では、`Zelda.gba` の隣の `Zelda.png`、または隣の `covers`、`images`、`boxart` フォルダーにある同名の画像がパッケージとして使われます。",
    ),
    'README.ko.md': dict(
        why=("런처는 하나, 모습은 세 가지.", "런처는 하나, 모습은 네 가지."),
        why_sent=" 휴대기 홈 스타일은 휴대용 게임기 자체의 홈 화면처럼 하얗고 깔끔합니다. 위 화면 한가운데에는 고른 표지나 기기만 놓이고, 뒤로 S자 물결이 천천히 흐릅니다.",
        hl="- **화면 스타일 네 가지** – Duo Launcher 1(색색의 폴더), Duo Launcher 2(큰 타일, 무대처럼 기기를 세워 두는 위 화면, 흐르는 물결), PSP 스타일(기기는 가로 한 줄, 게임은 그 아래), 휴대기 홈 스타일(하얀 카드, 가운데 표지 한 장, 천천히 흐르는 S자 물결). 설정 하나만 바꾸면 같은 라이브러리가 완전히 달라 보입니다.",
        style="- **화면 스타일**(설정 → 화면과 소리 → 화면 스타일) – 같은 라이브러리를 네 가지 모습으로 보여 줍니다.",
        yours=("화면 스타일 세 가지", "화면 스타일 네 가지"),
        dl2=" 게임을 고르면 위 화면 배치는 '게임 페이지 레이아웃'에서 정합니다. '왼쪽에 그림'은 이름, 정보, 소개를 오른쪽에 두고, '전체 화면 그림'은 어둡게 깐 그림 아래쪽에 글자를 얹으며, '가운데 표지'는 표지 전체를 가운데 두고 이름을 그 아래에 씁니다. 소개가 자리보다 길면 오른쪽 스틱으로 스크롤하고, 가는 막대로 어디까지 읽었는지 보여 줍니다.",
        handheld="  - 휴대기 홈 스타일 – 하얗고 깔끔한(다크 모드에서는 그래파이트) 휴대용 게임기 홈 화면 같은 모습. 위 화면에는 고른 것만 나옵니다. 둥근 받침대 위의 기기, 또는 가운데 하얀 카드에 놓인 게임 표지와 그 아래 이름과 정보. 뒤로는 색이 든 S자 리본이 천천히 흐릅니다. 아래 화면은 Duo Launcher 2의 페이지 타일을 그대로 쓰되 모든 타일이 같은 무늬 없는 카드라서 그림이 먼저 눈에 들어옵니다. 고른 게임 양옆의 표지는 미리 읽어 두므로, 옆으로 옮길 때 작은 그림이 갑자기 커지는 일이 없습니다. *이유:* Duo Launcher 2의 무대와 물결이 너무 화려하다며 게임기 자체 홈처럼 차분한 화면을 원한 분들이 있었습니다.",
        status="- **시계, Wi-Fi, 배터리**(설정 → 화면과 소리 → 배터리 표시) – 배터리는 클래식, 칸 (3DS 스타일), 링, 퍼센트만 중에서 고르고, 색은 스타일을 따르거나 직접 고릅니다. 퍼센트는 왼쪽이나 오른쪽에 두거나 숨길 수 있고, 배터리 표시를 아예 끌 수도 있습니다. Wi-Fi 신호는 시계 왼쪽이나 오른쪽에 두거나 빼 둘 수 있습니다. Duo Launcher 2에서는 뒤의 알약 모양이 안에 든 것만큼 딱 맞는 폭이 됩니다. *이유:* 3DS나 PSP에서 온 분들은 익숙한 오른쪽 위 모습을 원했고, 화면에 나오는 것은 무엇이든 끌 수 있어야 하니까요.",
        keybar="- **하단 키 막대**(설정 → 화면과 소리 → 하단 키 막대) – 아래 화면 맨 아래의 버튼 안내는 통째로 숨겨 그 자리를 게임에 줄 수도, 하나씩 끌 수도 있습니다(A, B, Y, SELECT, X, R, L, 'A 길게 눌러 이동'). 어느 쪽이든 버튼은 그대로 쓰이고, 설정 화면에는 키 막대가 남습니다. '위 화면 키 안내'로 위 화면의 A·Y 안내도 끌 수 있습니다. *이유:* 버튼을 다 외우고 나면 안내는 자리만 차지하니까요.",
        android=" 많은 게임, 특히 중국판은 스스로 게임이라고 밝히지 않아서 전에는 앱 사이에 섞였습니다. 'Android 게임 자동 인식'(설정 → 홈과 라이브러리, 기본값 켜짐)은 게임 엔진(Unity, Unreal, Cocos, Godot, SDL 등)이나 개발사를 보고 알아내 Android 게임에 넣습니다. 잘못 고른 게임은 Y → '앱으로 이동' 또는 'Android 게임으로 이동'으로 옮기면 되고, 그 선택은 기억됩니다.",
        cuts="- **바로 가기** – 자기 파일이 없는 게임(Winlator의 Steam·Windows 게임, DroidDeck이나 Moonlight로 스트리밍하는 PC 게임, 웹 페이지)은 바로 가기로 추가해 '바로 가기' 폴더에 모을 수 있습니다. '새로 만들기' 타일('새 바로 가기'), 폴더 안의 '바로 가기 추가' 타일, 또는 설정 → 홈과 라이브러리 → '앱에서 바로 가기 추가'에 바로 가기를 만들 수 있는 앱이 나옵니다. Duo Launcher를 기본 홈 앱으로 두면, 그 앱들의 '홈 화면에 추가'도 여기로 들어옵니다. Y → '이 바로 가기 삭제'로 지웁니다. *이유:* 이런 게임은 예전에는 그 앱을 열어야만 시작할 수 있었지만, 이제 다른 게임과 나란히 있습니다.",
        pins="- **게임을 홈에 놓기** – Y → '홈에 놓기'를 하면 그 게임을 바로 실행하는 타일이 홈의 기기 옆에 생깁니다(기기별 보기일 때). A를 길게 눌러 옮길 수 있고, 게임은 원래 기기 폴더에도 그대로 있습니다.",
        desc=" Y → 게임 정보 → '소개'에서 소개 전체를 위 화면에서 읽을 수 있고, 위아래 키나 스틱으로 스크롤합니다.",
        ra=" 같은 메뉴의 'RetroArch 다른 코어…'로 RetroArch의 어떤 코어로든 할 수 있습니다. 그 기기를 돌리는 코어를 모두 보여 주고, 코어 이름을 직접 입력할 수도 있습니다. 코어는 먼저 RetroArch에서 내려받아 두세요(메인 메뉴 › 코어 불러오기 › 코어 다운로드).",
        src=" 네 번째 출처인 '게임과 같은 이름의 이미지'는 `Zelda.gba` 옆의 `Zelda.png`나, 옆에 있는 `covers`, `images`, `boxart` 폴더의 같은 이름 그림을 표지로 씁니다.",
    ),
    'README.fr.md': dict(
        why=("Trois interfaces dans un seul launcher.", "Quatre interfaces dans un seul launcher."),
        why_sent=" L'*Accueil console portable* est sobre et blanc, comme le menu d'accueil d'une console portable : seule la jaquette ou la console choisie au milieu de l'écran du haut, et derrière, des vagues en S qui ondulent lentement.",
        hl="- **Quatre styles d'interface** – Duo Launcher 1 (dossiers colorés), Duo Launcher 2 (grandes tuiles, la console mise en scène sur l'écran du haut, des vagues qui ondulent), Style PSP (consoles en rangée, jeux en dessous) et Accueil console portable (cartes blanches, une seule jaquette au centre, de lentes vagues en S). Un seul réglage, et la même bibliothèque change complètement de visage.",
        style="- **Style de l'interface** (« Paramètres → Apparence et son → Style de l'interface ») – quatre façons d'afficher la même bibliothèque :",
        yours=("trois styles d'interface", "quatre styles d'interface"),
        dl2=" Sur un jeu, *Mise en page du jeu* choisit la disposition de l'écran du haut : *Image à gauche*, avec le nom, les infos et la description à côté ; *Image plein écran*, le texte posé sur sa moitié basse assombrie ; ou *Jaquette au centre*, la jaquette entière avec son nom dessous. Une description trop longue défile au stick droit, et une fine barre montre où vous en êtes.",
        handheld="  - *Accueil console portable* – sobre et blanc (graphite en mode sombre), comme le menu d'accueil d'une console portable. L'écran du haut ne montre que ce qui est choisi : une console sur un socle rond, ou la jaquette d'un jeu sur une carte blanche au centre, avec son nom et ses infos dessous, devant de lents rubans colorés en S. L'écran du bas garde les pages de Duo Launcher 2, chaque tuile sur la même carte unie, pour laisser parler les images. Les jaquettes des jeux voisins sont chargées d'avance : en passant de l'un à l'autre, on ne voit plus une petite image grossir d'un coup. *Pourquoi :* certains voulaient plus calme que la scène et les vagues de Duo Launcher 2 – un accueil qui ressemble à celui de la console.",
        status="- **Horloge, Wi-Fi et batterie** (« Paramètres → Apparence et son → Batterie ») – la batterie peut être *Classique*, en *Barres (style 3DS)*, en *Anneau* ou en *Pourcentage seul*, dans la couleur du style ou celle de votre choix, le pourcentage d'un côté, de l'autre ou masqué ; elle peut aussi disparaître complètement. Le signal Wi-Fi se place à gauche ou à droite de l'heure, ou pas du tout. Dans Duo Launcher 2, la pastille derrière fait exactement la largeur de son contenu. *Pourquoi :* ceux qui viennent de la 3DS ou de la PSP voulaient retrouver leur coin d'écran, et tout ce qui s'affiche doit pouvoir s'enlever.",
        keybar="- **Barre des touches** (« Paramètres → Apparence et son → Barre des touches ») – les indications en bas de l'écran du bas peuvent disparaître d'un bloc, ce qui laisse la place aux jeux, ou une par une (A, B, Y, SELECT, X, R, L, *maintenir A pour déplacer*). Les touches marchent pareil, et la page des paramètres garde sa barre. *Touches sur l'écran du haut* enlève aussi les indications A / Y du haut. *Pourquoi :* une fois les touches connues, ces indications ne font qu'encombrer.",
        android=" Beaucoup de jeux, surtout les versions chinoises, ne se déclarent pas comme jeux et se retrouvaient parmi les applis. *Repérer les jeux Android automatiquement* (« Paramètres → Accueil et bibliothèque », activé par défaut) les reconnaît à leur moteur (Unity, Unreal, Cocos, Godot, SDL …) ou à leur studio et les range dans Jeux Android. S'il se trompe, Y → *Déplacer vers Applis* ou *Déplacer vers Jeux Android* corrige, et ce choix est retenu.",
        cuts="- **Raccourcis** – les jeux sans fichier à eux (jeux Steam et Windows dans Winlator, jeux PC diffusés avec DroidDeck ou Moonlight, une page web) s'ajoutent en raccourcis et se rangent dans un dossier Raccourcis. La tuile *Nouveau* (*Nouveau raccourci*), la tuile *Ajouter un raccourci* dans le dossier, ou « Paramètres → Accueil et bibliothèque → Ajouter un raccourci depuis une appli » listent les applis capables d'en créer. Si Duo Launcher est l'écran d'accueil par défaut, *Ajouter à l'écran d'accueil* dans ces applis arrive ici aussi. Y → *Retirer ce raccourci* en supprime un. *Pourquoi :* ces jeux ne se lançaient que depuis leur propre appli ; ils sont maintenant rangés avec le reste.",
        pins="- **Des jeux sur l'accueil** – Y → *Mettre sur l'accueil* ajoute sur l'accueil, à côté des consoles, une tuile qui lance ce jeu directement (dans l'affichage par console). Maintenez A pour la déplacer ; le jeu reste aussi dans sa console.",
        desc=" Y → Infos du jeu → *Description* affiche la description entière sur l'écran du haut ; haut/bas ou le stick la font défiler.",
        ra=" Dans le même menu, *RetroArch : autre cœur…* permet de jouer avec n'importe quel cœur RetroArch : il liste tous les cœurs qui font tourner la console, ou accepte un nom tapé. Téléchargez d'abord le cœur dans RetroArch (Menu principal › Charger un cœur › Télécharger un cœur).",
        src=" Une quatrième source, *Image au nom du jeu*, prend comme jaquette `Zelda.png` posé à côté de `Zelda.gba`, ou rangé dans un dossier `covers`, `images` ou `boxart` voisin.",
    ),
    'README.es.md': dict(
        why=("Tres interfaces en un solo launcher.", "Cuatro interfaces en un solo launcher."),
        why_sent=" El *Inicio de portátil* es limpio y blanco, como el menú de inicio de una consola portátil: solo la portada o la consola elegida en el centro de la pantalla de arriba, con olas en forma de S que se mueven despacio detrás.",
        hl="- **Cuatro estilos de interfaz**: Duo Launcher 1 (carpetas de colores), Duo Launcher 2 (casillas grandes, la consola en escena en la pantalla de arriba y olas en movimiento), Estilo PSP (consolas en fila, juegos debajo) e Inicio de portátil (tarjetas blancas, una sola portada en el centro, olas lentas en S). Un solo ajuste y la misma biblioteca cambia por completo.",
        style="- **Estilo de la interfaz** («Ajustes → Aspecto y sonido → Estilo de la interfaz»): cuatro maneras de mostrar la misma biblioteca:",
        yours=("tres estilos de interfaz", "cuatro estilos de interfaz"),
        dl2=" En un juego, «Diseño de la página del juego» elige cómo se reparte la pantalla de arriba: «Imagen a la izquierda», con el nombre, los datos y la descripción al lado; «Imagen a pantalla completa», con el texto sobre su mitad inferior oscurecida; o «Portada en el centro», la portada entera con el nombre debajo. Si la descripción no cabe, el stick derecho la desplaza y una barra fina indica por dónde vas.",
        handheld="  - *Inicio de portátil*: limpio y blanco (grafito en modo oscuro), como el menú de inicio de una consola portátil. La pantalla de arriba muestra solo lo elegido: una consola sobre una peana redonda, o la portada de un juego en una tarjeta blanca en el centro, con su nombre y sus datos debajo, ante unas cintas de color en S que se mueven despacio. La pantalla de abajo conserva las páginas de Duo Launcher 2, con todas las casillas en la misma tarjeta lisa para que hablen las imágenes. Las portadas de los juegos de al lado se cargan antes, así que al moverte ya no ves una imagen pequeña que de golpe se agranda. *Por qué:* algunos jugadores querían algo más tranquilo que el escenario y las olas de Duo Launcher 2: un inicio que pareciera el de la propia consola.",
        status="- **Reloj, Wi-Fi y batería** («Ajustes → Aspecto y sonido → Batería»): la batería puede ser «Clásica», «Barras (estilo 3DS)», «Anillo» o «Solo porcentaje», en el color del estilo o en uno que elijas, con el porcentaje a un lado, al otro u oculto; también se puede quitar del todo. La señal Wi-Fi va a la izquierda o a la derecha de la hora, o no aparece. En Duo Launcher 2, la píldora de detrás mide justo lo que contiene. *Por qué:* quien viene de una 3DS o una PSP quería la esquina de siempre, y todo lo que sale en pantalla debe poder quitarse.",
        keybar="- **Barra de botones** («Ajustes → Aspecto y sonido → Barra de botones»): las indicaciones del borde inferior de la pantalla de abajo pueden desaparecer de una vez, dejando ese sitio a los juegos, o una a una (A, B, Y, SELECT, X, R, L, «mantén A para mover»). Los botones funcionan igual, y la página de ajustes conserva su barra. «Botones en la pantalla superior» quita también las indicaciones A / Y de arriba. *Por qué:* cuando ya te sabes los botones, las indicaciones solo estorban.",
        android=" Muchos juegos, sobre todo las versiones chinas, no dicen que son juegos y acababan entre las aplicaciones. «Detectar juegos de Android automáticamente» («Ajustes → Inicio y biblioteca», activado de serie) los reconoce por su motor (Unity, Unreal, Cocos, Godot, SDL y otros) o por su estudio y los pone en Juegos Android. Si se equivoca, Y → «Mover a Apps» o «Mover a Juegos Android» lo corrige, y la elección se recuerda.",
        cuts="- **Accesos directos**: los juegos sin archivo propio (juegos de Steam y Windows en Winlator, juegos de PC por streaming con DroidDeck o Moonlight, una página web) se añaden como accesos directos y se reúnen en una carpeta Accesos directos. La casilla «Nuevo» («Nuevo acceso directo»), la casilla «Añadir acceso directo» dentro de la carpeta, o «Ajustes → Inicio y biblioteca → Añadir un acceso directo desde una app» muestran las apps que pueden crearlos. Con Duo Launcher como pantalla de inicio predeterminada, «Añadir a la pantalla de inicio» en esas apps también llega aquí. Y → «Quitar este acceso directo» borra uno. *Por qué:* antes estos juegos solo se abrían desde su propia app; ahora están con todo lo demás.",
        pins="- **Juegos en el inicio**: Y → «Poner en el inicio» añade al inicio, junto a las consolas, una casilla que abre ese juego directamente (en la vista por consolas). Mantén A para moverla; el juego sigue también en su consola.",
        desc=" Y → Información del juego → «Descripción» muestra la descripción entera en la pantalla de arriba; arriba/abajo o el stick la desplazan.",
        ra=" En el mismo menú, «RetroArch: otro núcleo…» permite jugar con cualquier núcleo de RetroArch: lista todos los que ejecutan la consola o acepta un nombre escrito. Descarga antes el núcleo en RetroArch (Menú principal › Cargar núcleo › Descargar núcleo).",
        src=" Una cuarta fuente, «Imagen con el nombre del juego», usa como portada `Zelda.png` junto a `Zelda.gba`, o en una carpeta `covers`, `images` o `boxart` al lado.",
    ),
    'README.de.md': dict(
        why=("Drei Oberflächen in einem Launcher.", "Vier Oberflächen in einem Launcher."),
        why_sent=" Die *Handheld-Startseite* ist schlicht und weiß wie das Startmenü eines Handhelds: nur das gewählte Cover oder die Konsole in der Mitte des oberen Bildschirms, dahinter langsame S-förmige Wellen.",
        hl="- **Vier Oberflächen-Stile** – Duo Launcher 1 (bunte Ordner), Duo Launcher 2 (große Kacheln, eine Bühne für die Konsole auf dem oberen Bildschirm, fließende Wellen), PSP-Stil (Konsolen in einer Reihe, Spiele darunter) und Handheld-Startseite (weiße Karten, ein einziges Cover in der Mitte, langsame S-Wellen). Eine Einstellung, und dieselbe Bibliothek sieht völlig anders aus.",
        style="- **Oberflächen-Stil** („Einstellungen“ → „Aussehen und Ton“ → „Oberflächen-Stil“) – vier Arten, dieselbe Bibliothek zu zeigen:",
        yours=("drei Oberflächen-Stile", "vier Oberflächen-Stile"),
        dl2=" Bei einem Spiel legt *Layout der Spielseite* fest, wie der obere Bildschirm aufgeteilt ist: *Bild links* mit Name, Angaben und Beschreibung daneben; *Bild bildschirmfüllend*, der Text auf der abgedunkelten unteren Hälfte; oder *Cover in der Mitte*, das ganze Cover mit dem Namen darunter. Ist die Beschreibung länger als der Platz, scrollt sie mit dem rechten Stick, und ein schmaler Balken zeigt, wo du bist.",
        handheld="  - *Handheld-Startseite* – schlicht und weiß (graphitgrau im dunklen Modus), wie das Startmenü eines Handhelds. Der obere Bildschirm zeigt nur das Gewählte: eine Konsole auf einem runden Sockel oder das Cover eines Spiels auf einer weißen Karte in der Mitte, Name und Angaben darunter, vor langsam ziehenden S-förmigen Farbbändern. Unten bleiben die Seiten von Duo Launcher 2, jede Kachel auf derselben schlichten Karte, damit die Bilder sprechen. Die Cover der Nachbarspiele werden vorab geladen; beim Weiterblättern springt kein kleines Bild mehr plötzlich auf volle Größe. *Warum:* Manchen war die Bühne mit den Wellen von Duo Launcher 2 zu unruhig – sie wollten eine Startseite, die wie die des Handhelds selbst aussieht.",
        status="- **Uhr, WLAN und Akku** („Einstellungen“ → „Aussehen und Ton“ → „Akku“) – der Akku kann *Klassisch*, *Balken (3DS-Stil)*, ein *Ring* oder *Nur Prozent* sein, in der Farbe des Stils oder einer eigenen, die Prozentzahl links, rechts oder gar nicht; er lässt sich auch ganz ausblenden. Das WLAN-Signal steht links oder rechts der Uhr oder fehlt. In Duo Launcher 2 ist die Pille dahinter genau so breit wie ihr Inhalt. *Warum:* Wer vom 3DS oder der PSP kommt, wollte die gewohnte Ecke – und alles, was auf dem Bildschirm steht, soll sich abschalten lassen.",
        keybar="- **Tastenleiste** („Einstellungen“ → „Aussehen und Ton“ → „Tastenleiste“) – die Hinweise am unteren Rand des unteren Bildschirms lassen sich ganz ausblenden, dann haben die Spiele den Platz, oder einzeln (A, B, Y, SELECT, X, R, L, *A halten zum Verschieben*). Die Tasten funktionieren genauso, und die Einstellungsseite behält ihre Leiste. *Tastenhinweise oben* schaltet auch die A-/Y-Hinweise auf dem oberen Bildschirm ab. *Warum:* Wer die Tasten kennt, braucht die Hinweise nicht mehr.",
        android=" Viele Spiele, vor allem chinesische Ausgaben, geben sich nicht als Spiel zu erkennen und landeten bisher bei den Apps. *Android-Spiele automatisch erkennen* („Einstellungen“ → „Start und Bibliothek“, standardmäßig an) erkennt sie an ihrer Engine (Unity, Unreal, Cocos, Godot, SDL und andere) oder am Studio und legt sie zu den Android-Spielen. Liegt es daneben, korrigiert Y → *Zu Apps verschieben* oder *Zu Android-Spiele verschieben* das, und die Wahl bleibt gespeichert.",
        cuts="- **Verknüpfungen** – Spiele ohne eigene Datei (Steam- und Windows-Spiele in Winlator, per DroidDeck oder Moonlight gestreamte PC-Spiele, eine Webseite) lassen sich als Verknüpfung hinzufügen und sammeln sich im Ordner Verknüpfungen. Die Kachel *Neu* (*Neue Verknüpfung*), die Kachel *Verknüpfung hinzufügen* im Ordner oder „Einstellungen“ → „Start und Bibliothek“ → *Verknüpfung aus einer App hinzufügen* listen die Apps, die eine anlegen können. Ist Duo Launcher die Standard-Startseite, landet auch *Zum Startbildschirm hinzufügen* aus diesen Apps hier. Y → *Diese Verknüpfung entfernen* löscht eine. *Warum:* Diese Spiele ließen sich bisher nur aus ihrer eigenen App starten; jetzt stehen sie bei allem anderen.",
        pins="- **Spiele auf der Startseite** – Y → *Auf die Startseite legen* setzt eine Kachel neben die Konsolen, die das Spiel sofort startet (in der Ansicht nach Konsolen). Mit gehaltenem A lässt sie sich verschieben; das Spiel bleibt auch in seiner Konsole.",
        desc=" Y → „Spielinfos“ → *Beschreibung* zeigt die ganze Beschreibung auf dem oberen Bildschirm; hoch/runter oder der Stick scrollen.",
        ra=" Im selben Menü spielt *RetroArch: anderer Core…* mit jedem beliebigen RetroArch-Core: Es listet alle Cores, die die Konsole ausführen, oder nimmt einen eingetippten Namen. Den Core vorher in RetroArch herunterladen (Hauptmenü › Core laden › Core herunterladen).",
        src=" Eine vierte Quelle, *Bild mit dem Spielnamen*, nimmt `Zelda.png` neben `Zelda.gba` oder in einem Ordner `covers`, `images` oder `boxart` daneben als Cover.",
    ),
    'README.it.md': dict(
        why=("Tre interfacce in un solo launcher.", "Quattro interfacce in un solo launcher."),
        why_sent=" La *Home da portatile* è pulita e bianca come il menu iniziale di una console portatile: solo la copertina o la console scelta al centro dello schermo superiore, e dietro onde a S che scorrono lente.",
        hl="- **Quattro stili dell'interfaccia**: Duo Launcher 1 (cartelle colorate), Duo Launcher 2 (grandi riquadri, la console in primo piano sullo schermo superiore, onde che scorrono), Stile PSP (console in fila, giochi sotto) e Home da portatile (schede bianche, una sola copertina al centro, lente onde a S). Basta un'impostazione e la stessa libreria cambia completamente faccia.",
        style="- **Stile dell'interfaccia** («Impostazioni → Aspetto e suono → Stile dell'interfaccia»): quattro modi di mostrare la stessa libreria:",
        yours=("tre stili dell'interfaccia", "quattro stili dell'interfaccia"),
        dl2=" Su un gioco, «Layout della pagina del gioco» sceglie come è disposto lo schermo superiore: «Immagine a sinistra», con nome, dati e descrizione accanto; «Immagine a schermo intero», con il testo sulla metà inferiore scurita; oppure «Copertina al centro», la copertina intera con il nome sotto. Se la descrizione non ci sta, scorre con lo stick destro e una barra sottile mostra dove sei arrivato.",
        handheld="  - *Home da portatile*: pulita e bianca (grafite in modalità scura), come il menu iniziale di una console portatile. Lo schermo superiore mostra solo ciò che hai scelto: una console su un piedistallo rotondo, oppure la copertina di un gioco su una scheda bianca al centro, con nome e dati sotto, davanti a lenti nastri colorati a S. Lo schermo inferiore tiene le pagine di Duo Launcher 2, ogni riquadro sulla stessa scheda semplice, così parlano le immagini. Le copertine dei giochi vicini vengono caricate in anticipo: spostandoti non vedi più un'immagine piccola che di colpo si ingrandisce. *Perché:* alcuni volevano qualcosa di più calmo del palco e delle onde di Duo Launcher 2, una home simile a quella della console stessa.",
        status="- **Orologio, Wi-Fi e batteria** («Impostazioni → Aspetto e suono → Batteria»): la batteria può essere «Classica», «Tacche (stile 3DS)», «Anello» o «Solo percentuale», nel colore dello stile o in uno scelto da te, con la percentuale a sinistra, a destra o nascosta; si può anche togliere del tutto. Il segnale Wi-Fi sta a sinistra o a destra dell'ora, oppure non compare. In Duo Launcher 2 la pillola dietro è larga esattamente quanto il suo contenuto. *Perché:* chi arriva da 3DS o PSP voleva l'angolo a cui era abituato, e tutto quello che appare sullo schermo deve potersi spegnere.",
        keybar="- **Barra dei tasti** («Impostazioni → Aspetto e suono → Barra dei tasti»): le indicazioni in fondo allo schermo inferiore si possono nascondere tutte insieme, lasciando lo spazio ai giochi, o una alla volta (A, B, Y, SELECT, X, R, L, «tieni premuto A per spostare»). I tasti funzionano lo stesso, e la pagina delle impostazioni mantiene la sua barra. «Tasti sullo schermo superiore» toglie anche le indicazioni A / Y lassù. *Perché:* quando conosci i tasti, le indicazioni sono solo ingombro.",
        android=" Molti giochi, soprattutto le versioni cinesi, non si dichiarano giochi e finivano tra le app. «Riconosci i giochi Android in automatico» («Impostazioni → Home e libreria», attivo di serie) li riconosce dal motore (Unity, Unreal, Cocos, Godot, SDL e altri) o dallo studio e li mette in Giochi Android. Se sbaglia, Y → «Sposta in App» o «Sposta in Giochi Android» rimedia, e la scelta viene ricordata.",
        cuts="- **Scorciatoie**: i giochi senza un file proprio (giochi Steam e Windows in Winlator, giochi PC in streaming con DroidDeck o Moonlight, una pagina web) si aggiungono come scorciatoie e finiscono in una cartella Scorciatoie. Il riquadro «Nuovo» («Nuova scorciatoia»), il riquadro «Aggiungi scorciatoia» dentro la cartella o «Impostazioni → Home e libreria → Aggiungi una scorciatoia da un'app» elencano le app che sanno crearne. Con Duo Launcher come schermata home predefinita, anche «Aggiungi alla schermata Home» da quelle app arriva qui. Y → «Rimuovi questa scorciatoia» ne toglie una. *Perché:* prima questi giochi partivano solo dalla loro app; ora stanno insieme a tutto il resto.",
        pins="- **Giochi nella home**: Y → «Metti nella home» aggiunge nella home, accanto alle console, un riquadro che avvia subito quel gioco (nella vista per console). Tieni premuto A per spostarlo; il gioco resta anche nella sua console.",
        desc=" Y → Info sul gioco → «Descrizione» mostra la descrizione intera sullo schermo superiore; su/giù o lo stick la fanno scorrere.",
        ra=" Nello stesso menu, «RetroArch: altro core…» fa giocare con qualsiasi core di RetroArch: elenca tutti i core che fanno girare la console, oppure accetta un nome scritto. Scarica prima il core in RetroArch (Menu principale › Carica core › Scarica un core).",
        src=" Una quarta fonte, «Immagine col nome del gioco», usa come copertina `Zelda.png` accanto a `Zelda.gba`, oppure in una cartella `covers`, `images` o `boxart` vicina.",
    ),
    'README.pt.md': dict(
        why=("Três interfaces num só launcher.", "Quatro interfaces num só launcher."),
        why_sent=" O *Início de portátil* é limpo e branco, como o menu inicial de um console portátil: só a capa ou o console escolhido no meio da tela de cima, com ondas em S passando devagar atrás.",
        hl="- **Quatro estilos de interface** – Duo Launcher 1 (pastas coloridas), Duo Launcher 2 (blocos grandes, um palco para o console na tela de cima, ondas correndo), Estilo PSP (consoles em fila, jogos embaixo) e Início de portátil (cartões brancos, uma só capa no meio, ondas lentas em S). Uma configuração, e a mesma biblioteca fica com outra cara.",
        style="- **Estilo da interface** (Configurações → Aparência e som → Estilo da interface) – quatro jeitos de mostrar a mesma biblioteca:",
        yours=("três estilos de interface", "quatro estilos de interface"),
        dl2=" Num jogo, *Layout da página do jogo* escolhe como a tela de cima é dividida: *Imagem à esquerda*, com nome, dados e descrição ao lado; *Imagem em tela cheia*, com o texto sobre a metade de baixo escurecida; ou *Capa no centro*, a capa inteira com o nome embaixo. Se a descrição não couber, o analógico direito a rola, e uma barra fina mostra onde você está.",
        handheld="  - *Início de portátil* – limpo e branco (grafite no modo escuro), como o menu inicial de um console portátil. A tela de cima mostra só o que foi escolhido: um console sobre um pedestal redondo, ou a capa de um jogo num cartão branco no meio, com nome e dados embaixo, na frente de faixas coloridas em S que passam devagar. A tela de baixo mantém as páginas do Duo Launcher 2, cada bloco no mesmo cartão liso, para as imagens falarem por si. As capas dos jogos vizinhos são carregadas antes, então ao andar para o lado não aparece mais uma imagem pequena que de repente cresce. *Por quê:* alguns jogadores queriam algo mais calmo que o palco e as ondas do Duo Launcher 2 – um início com cara de console de verdade.",
        status="- **Relógio, Wi-Fi e bateria** (Configurações → Aparência e som → Bateria) – a bateria pode ser *Clássica*, *Barras (estilo 3DS)*, *Anel* ou *Só a percentagem*, na cor do estilo ou numa que você escolher, com a percentagem de um lado, do outro ou escondida; também dá para tirá-la de vez. O sinal de Wi-Fi fica à esquerda ou à direita da hora, ou não aparece. No Duo Launcher 2, a pílula atrás tem exatamente a largura do que leva. *Por quê:* quem vem do 3DS ou do PSP queria o canto de sempre, e tudo o que aparece na tela deve poder ser desligado.",
        keybar="- **Barra de botões** (Configurações → Aparência e som → Barra de botões) – as dicas na borda de baixo da tela de baixo podem sumir de uma vez, deixando o espaço para os jogos, ou uma a uma (A, B, Y, SELECT, X, R, L, *segure A para mover*). Os botões funcionam igual, e a página de configurações continua com a barra. *Dicas de botões na tela de cima* tira também as dicas A / Y de lá. *Por quê:* depois que você conhece os botões, as dicas só atrapalham.",
        android=" Muitos jogos, principalmente versões chinesas, não dizem que são jogos e acabavam no meio dos apps. *Detectar jogos Android automaticamente* (Configurações → Início e biblioteca, ligado por padrão) reconhece-os pelo motor do jogo (Unity, Unreal, Cocos, Godot, SDL e outros) ou pelo estúdio e põe-nos em Jogos Android. Se errar, Y → *Mover para Apps* ou *Mover para Jogos Android* corrige, e a escolha fica guardada.",
        cuts="- **Atalhos** – jogos sem arquivo próprio (jogos Steam e Windows no Winlator, jogos de PC por streaming com DroidDeck ou Moonlight, uma página web) podem ser adicionados como atalhos e ficam juntos numa pasta Atalhos. O bloco *Novo* (*Novo atalho*), o bloco *Adicionar atalho* dentro da pasta ou Configurações → Início e biblioteca → *Adicionar atalho de um app* listam os apps que sabem criar um. Com o Duo Launcher como tela inicial padrão, *Adicionar à tela inicial* nesses apps também cai aqui. Y → *Remover este atalho* tira um. *Por quê:* antes esses jogos só abriam de dentro do próprio app; agora ficam junto com o resto.",
        pins="- **Jogos na tela inicial** – Y → *Pôr no início* põe na tela inicial, ao lado dos consoles, um bloco que abre esse jogo direto (na visão por console). Segure A para mudá-lo de lugar; o jogo continua também no console dele.",
        desc=" Y → Informações do jogo → *Descrição* mostra a descrição inteira na tela de cima; cima/baixo ou o analógico rolam o texto.",
        ra=" No mesmo menu, *RetroArch: outro núcleo…* deixa jogar com qualquer núcleo do RetroArch: lista todos os que rodam o console, ou aceita um nome digitado. Baixe o núcleo no RetroArch antes (Menu principal › Carregar núcleo › Baixar núcleo).",
        src=" Uma quarta fonte, *Imagem com o nome do jogo*, usa como capa o `Zelda.png` ao lado do `Zelda.gba`, ou numa pasta `covers`, `images` ou `boxart` vizinha.",
    ),
    'README.ru.md': dict(
        why=("Три интерфейса в одном лаунчере.", "Четыре интерфейса в одном лаунчере."),
        why_sent=" *Главный экран портативки* – чистый и белый, как домашнее меню самой портативной консоли: в центре верхнего экрана только выбранная обложка или консоль, а за ней медленно плывут S-образные волны.",
        hl="- **Четыре стиля интерфейса** – Duo Launcher 1 (цветные папки), Duo Launcher 2 (крупные плитки, сцена с консолью на верхнем экране, текущие волны), стиль PSP (консоли в ряд, игры под ними) и главный экран портативки (белые карточки, одна обложка в центре, медленные S-образные волны). Одна настройка – и та же библиотека выглядит совсем по-другому.",
        style="- **Стиль интерфейса** («Настройки» → «Вид и звук» → «Стиль интерфейса») – четыре способа показать одну и ту же библиотеку:",
        yours=("три стиля интерфейса", "четыре стиля интерфейса"),
        dl2=" Для игры «Макет страницы игры» выбирает, как устроен верхний экран: «Картинка слева» – название, сведения и описание рядом; «Картинка на весь экран» – текст поверх затемнённой нижней части; «Обложка по центру» – обложка целиком, под ней название. Если описание не помещается, его прокручивает правый стик, а тонкая полоска показывает, где вы сейчас.",
        handheld="  - *Главный экран портативки* – чистый и белый (графитовый в тёмном режиме), как домашнее меню портативной консоли. Верхний экран показывает только выбранное: консоль на круглой подставке или обложку игры на белой карточке в центре, под ней название и сведения, а позади медленно плывут цветные S-образные ленты. Нижний экран сохраняет страницы Duo Launcher 2, только все плитки на одинаковых простых карточках – говорят картинки. Обложки соседних игр загружаются заранее, поэтому при переходе больше не видно, как маленькая картинка вдруг вырастает. *Зачем:* некоторым сцена и волны Duo Launcher 2 казались слишком шумными – хотелось спокойного экрана, как у самой консоли.",
        status="- **Часы, Wi-Fi и батарея** («Настройки» → «Вид и звук» → «Батарея») – батарея может быть «Классика», «Деления (как на 3DS)», «Кольцо» или «Только проценты», в цвете стиля или в своём, проценты слева, справа или скрыты; её можно и вовсе убрать. Значок Wi-Fi стоит слева или справа от часов либо не показывается. В Duo Launcher 2 «таблетка» позади ровно по ширине содержимого. *Зачем:* пришедшие с 3DS или PSP хотели привычный угол, а всё, что видно на экране, должно отключаться.",
        keybar="- **Панель кнопок** («Настройки» → «Вид и звук» → «Панель кнопок») – подсказки внизу нижнего экрана можно убрать целиком, отдав место играм, или по одной (A, B, Y, SELECT, X, R, L, «удерживайте A, чтобы переместить»). Кнопки работают как прежде, а на странице настроек панель остаётся. «Подсказки кнопок наверху» убирают и подсказки A / Y на верхнем экране. *Зачем:* когда кнопки уже знакомы, подсказки только мешают.",
        android=" Многие игры, особенно китайские версии, не называют себя играми и раньше оказывались среди приложений. «Автоматически находить игры Android» («Настройки» → «Главная и библиотека», включено по умолчанию) узнаёт их по игровому движку (Unity, Unreal, Cocos, Godot, SDL и другие) или по студии и кладёт в «Игры Android». Если ошибётся, Y → «Переместить в «Приложения»» или «Переместить в «Игры Android»» исправит, и выбор запомнится.",
        cuts="- **Ярлыки** – игры без собственного файла (игры Steam и Windows в Winlator, ПК-игры по стримингу через DroidDeck или Moonlight, веб-страница) добавляются как ярлыки и собираются в папке «Ярлыки». Плитка «Создать» («Новый ярлык»), плитка «Добавить ярлык» внутри папки или «Настройки» → «Главная и библиотека» → «Добавить ярлык из приложения» показывают приложения, которые умеют их делать. Если Duo Launcher – главный экран по умолчанию, «Добавить на главный экран» в этих приложениях тоже попадает сюда. Y → «Удалить ярлык» убирает ярлык. *Зачем:* раньше такие игры запускались только из своего приложения; теперь они стоят рядом со всем остальным.",
        pins="- **Игры на главной** – Y → «На главный экран» добавляет на главную, рядом с консолями, плитку, которая сразу запускает игру (в виде по консолям). Удерживайте A, чтобы её передвинуть; игра остаётся и в своей консоли.",
        desc=" Y → «Об игре» → «Описание» показывает описание целиком на верхнем экране; вверх/вниз или стик прокручивают его.",
        ra=" В том же меню «RetroArch: другое ядро…» позволяет играть с любым ядром RetroArch: показывает все ядра, которые запускают эту консоль, или принимает введённое имя. Ядро сначала скачайте в RetroArch (Главное меню › Загрузить ядро › Скачать ядро).",
        src=" Четвёртый источник, «Картинка с именем игры», берёт обложкой `Zelda.png` рядом с `Zelda.gba` или из соседней папки `covers`, `images` или `boxart`.",
    ),
}


def sentence_end(s, start):
    """Index just after the first sentence that ends at or after {@code start}."""
    best = None
    for mark in ('. ', '。', '! '):
        i = s.find(mark, start)
        if i >= 0 and (best is None or i < best[0]):
            best = (i, len(mark.rstrip()))
    if best is None:
        return len(s)
    return best[0] + best[1]


def apply(name, t):
    p = os.path.join(ROOT, name)
    raw = open(p, encoding='utf-8', newline='').read()
    eol = '\r\n' if '\r\n' in raw else '\n'
    L = raw.replace('\r\n', '\n').split('\n')
    a = find(L)
    if any(t['handheld'][:20] in s for s in L):
        print(name, 'already done')
        return
    # the "why" bullet: four, and one sentence about the new style after the PSP one
    old, new = t['why']
    assert old in L[a['why']], (name, 'why')
    s = L[a['why']].replace(old, new, 1)
    cut = sentence_end(s, s.index('PSP', s.index('Duo Launcher 2')))
    L[a['why']] = s[:cut] + t['why_sent'] + s[cut:]
    L[a['hl']] = t['hl']
    old, new = t['yours']
    assert old in L[a['yours']], (name, 'yours')
    L[a['yours']] = L[a['yours']].replace(old, new, 1)
    L[a['style']] = t['style']
    L[a['dl2']] += t['dl2']
    L[a['basics_upper']] += t['desc']
    L[a['ra']] += t['ra']
    L[a['src']] += t['src']
    L[a['android']] += t['android']
    # insertions, from the bottom up so the earlier line numbers stay right
    ins = [(a['lower'], [t['keybar']]), (a['upper'], [t['status']]), (a['psp'], [t['handheld']]),
           (a['android'], [t['cuts'], t['pins']])]
    for i, lines in sorted(ins, key=lambda x: -x[0]):
        L[i + 1:i + 1] = lines
    open(p, 'w', encoding='utf-8', newline='').write(eol.join(L))
    print(name, 'ok')


if __name__ == '__main__':
    for n, t in T.items():
        apply(n, t)
