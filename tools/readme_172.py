"""README changes for 1.7.2: picture source order, cover fit, NDS/3DS tiles, video preview volume, SeedlessDS and
WatermelonDS.

    python tools/readme_172.py        (edits all 11 READMEs in place)

Each change is anchored to a line every language has (the NDS emulator row, the SMDH line, the 7th picture source,
the line before the "167 MB" one); the new sentences are written per language.
"""
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')

T = {
    'README.md': dict(
        icon=" Settings → Look and sound → NDS / 3DS tiles chooses what those tiles show: the icon inside the game (the default) or the box art, for collections that came with covers.",
        fit=" Settings → Look and sound → Cover fit decides what happens to a cover that is not square. Auto, the default, stretches covers that are nearly square, such as NDS and 3DS boxes, so the console strip along their edge stays whole, and crops the rest; Crop edges, Stretch and Whole cover (the full cover over a blurred copy of itself) use one rule for everything.",
        src="When a game has pictures from more than one frontend, Settings → Home and library → Picture sources decides which comes first: Pegasus, ES-DE or RetroArch thumbnails, in the order above until you change it. One game can use another source: Y → Game info → Picture source, which also lists what each source has for that game. Pictures in your own `DuoLauncher` folder always come first.",
        video=" Previews play at the clip's own volume, as in ES-DE; Settings → Look and sound → Video preview volume turns them down to Low (the level used before 1.7.2) or Off.",
        nds="  SeedlessDS, WatermelonDS and the standalone melonDS are handed the game directly. They only open games inside a folder added to their own library, so add your NDS folder there once; otherwise they show a message instead of the game.",
    ),
    'README.zh-CN.md': dict(
        icon="「设置 → 外观与声音 → NDS / 3DS 方块」可以选方块上显示什么：游戏自带图标（默认），或者封面——游戏包里本来就带封面的话会更好看。",
        fit="「设置 → 外观与声音 → 封面放法」决定不是正方形的封面怎么放进方块：默认「自动」会把接近正方形的封面（比如 NDS、3DS 的盒子）拉伸铺满，边上那条主机标志不会被切掉，其他封面照旧裁边；也可以统一选「裁掉边缘」「拉伸」或「完整显示」（完整封面放在它自己的模糊底图上）。",
        src="一个游戏同时有几个前端的图片时，「设置 → 主页与游戏库 → 图片来源顺序」决定谁优先：天马（Pegasus）、ES-DE 或 RetroArch 缩略图，不改的话就是上面的顺序。单个游戏也可以另选：Y → 游戏资料 → 图片来源，菜单里还会列出每个来源对这个游戏有哪些图。`DuoLauncher` 文件夹里你自己放的图永远最优先。",
        video="视频预览按视频本身的音量播放，和 ES-DE 一样；觉得吵可以在「设置 → 外观与声音 → 视频预览音量」里调成「小」（1.7.2 以前的音量）或者「关」。",
        nds="  SeedlessDS、WatermelonDS（西瓜NDS）和单独安装的 melonDS 会直接收到游戏文件。它们只肯打开自己游戏库里的文件夹中的游戏，所以要先在模拟器里把 NDS 文件夹加一次，不然会弹提示，不进游戏。",
    ),
    'README.zh-TW.md': dict(
        icon="「設定 → 外觀與聲音 → NDS / 3DS 方塊」可以選方塊上顯示什麼：遊戲內建圖示（預設），或是封面——遊戲包裡本來就附封面的話會更好看。",
        fit="「設定 → 外觀與聲音 → 封面放法」決定不是正方形的封面怎麼放進方塊：預設「自動」會把接近正方形的封面（例如 NDS、3DS 的盒子）拉伸填滿，邊上那條主機標誌不會被切掉，其他封面照舊裁邊；也可以統一選「裁掉邊緣」「拉伸」或「完整顯示」（完整封面放在它自己的模糊底圖上）。",
        src="一個遊戲同時有幾個前端的圖片時，「設定 → 主頁與遊戲庫 → 圖片來源順序」決定誰優先：天馬（Pegasus）、ES-DE 或 RetroArch 縮圖，不改的話就是上面的順序。單一遊戲也可以另選：Y → 遊戲資料 → 圖片來源，選單裡還會列出每個來源對這個遊戲有哪些圖。`DuoLauncher` 資料夾裡你自己放的圖永遠最優先。",
        video="影片預覽依影片本身的音量播放，和 ES-DE 一樣；覺得吵可以在「設定 → 外觀與聲音 → 影片預覽音量」調成「小」（1.7.2 以前的音量）或「關」。",
        nds="  SeedlessDS、WatermelonDS（西瓜NDS）和單獨安裝的 melonDS 會直接收到遊戲檔案。它們只願意開啟自己遊戲庫裡的資料夾中的遊戲，所以要先在模擬器裡把 NDS 資料夾加一次，不然會跳出提示，不會進遊戲。",
    ),
    'README.ja.md': dict(
        icon="「設定 → 外観とサウンド → NDS / 3DS のタイル」で、タイルに出すものを選べます。ゲーム内のアイコン（標準）か、カバー画像か。カバー付きのコレクションならカバーのほうが映えます。",
        fit="「設定 → 外観とサウンド → カバーの収め方」で、正方形でないカバーの扱いを決めます。標準の「自動」は、NDS や 3DS の箱のように正方形に近いカバーを引き伸ばして端の機種ロゴを残し、それ以外は端を切ります。「端を切る」「引き伸ばす」「全体を表示」（ぼかした同じ画像の上にカバー全体）を選ぶと、すべてに同じルールが使われます。",
        src="ひとつのゲームに複数のフロントエンドの画像があるときは、「設定 → ホームとライブラリ → 画像の取得元」でどれを優先するか決めます。Pegasus、ES-DE、RetroArch のサムネイルの順で、変えなければ上の順番どおりです。ゲームごとに別の取得元も選べます（Y → ゲーム情報 → 画像の取得元）。そこでは、取得元ごとにそのゲームの画像が何あるかも分かります。自分の `DuoLauncher` フォルダーの画像は、いつも最優先です。",
        video="プレビューは ES-DE と同じく動画そのものの音量で流れます。「設定 → 外観とサウンド → 動画プレビューの音量」で「小」（1.7.2 より前の音量）や「オフ」にできます。",
        nds="  SeedlessDS、WatermelonDS、単体の melonDS にはゲームを直接渡します。どれも自分のライブラリに追加したフォルダーの中のゲームしか開かないので、先に NDS のフォルダーを一度追加してください。追加していないと、ゲームの代わりにメッセージが出ます。",
    ),
    'README.ko.md': dict(
        icon=" 설정 → 화면과 소리 → NDS / 3DS 타일에서 이 타일에 무엇을 보일지 고릅니다. 게임 내장 아이콘(기본값)이나 표지 그림인데, 표지가 함께 들어 있는 컬렉션이라면 표지가 더 잘 어울립니다.",
        fit=" 설정 → 화면과 소리 → 표지 맞춤은 정사각형이 아닌 표지를 어떻게 넣을지 정합니다. 기본값인 자동은 NDS·3DS 케이스처럼 거의 정사각형인 표지를 늘여서 가장자리의 기기 로고 띠를 살리고, 나머지는 가장자리를 자릅니다. 가장자리 자르기, 늘이기, 전체 표시(흐리게 깐 같은 그림 위에 표지 전체)를 고르면 모든 표지에 같은 방식이 쓰입니다.",
        src="한 게임에 여러 프런트엔드의 그림이 있을 때는 설정 → 홈과 라이브러리 → 이미지 출처 순서에서 무엇을 먼저 쓸지 정합니다. Pegasus, ES-DE, RetroArch 썸네일이며, 바꾸지 않으면 위의 순서 그대로입니다. 게임 하나만 다른 출처를 쓰게 할 수도 있습니다: Y → 게임 정보 → 이미지 출처. 여기서 출처마다 그 게임의 그림이 무엇이 있는지도 보여 줍니다. 직접 만든 `DuoLauncher` 폴더의 그림은 언제나 가장 먼저입니다.",
        video=" 미리보기는 ES-DE처럼 영상 자체의 음량으로 나옵니다. 설정 → 화면과 소리 → 동영상 미리보기 음량에서 작게(1.7.2 이전의 음량)나 꺼짐으로 바꿀 수 있습니다.",
        nds="  SeedlessDS, WatermelonDS, 따로 설치한 melonDS에는 게임을 바로 넘깁니다. 이 앱들은 자기 라이브러리에 추가된 폴더 안의 게임만 열기 때문에, 먼저 NDS 폴더를 한 번 추가해 두세요. 그렇지 않으면 게임 대신 안내 메시지가 뜹니다.",
    ),
    'README.fr.md': dict(
        icon=" « Paramètres → Apparence et son → Vignettes NDS / 3DS » choisit ce qu'affichent ces vignettes : l'icône du jeu (par défaut) ou la jaquette, pour les collections livrées avec leurs jaquettes.",
        fit=" « Paramètres → Apparence et son → Ajustement des jaquettes » règle le sort des jaquettes qui ne sont pas carrées. Auto, le réglage par défaut, étire celles qui le sont presque, comme les boîtiers NDS et 3DS, pour garder entière la bande de la console sur le bord, et rogne les autres ; Rogner les bords, Étirer et Jaquette entière (toute la jaquette sur une copie floutée d'elle-même) appliquent une seule règle à toutes.",
        src="Quand un jeu a des images de plusieurs frontends, « Paramètres → Accueil et bibliothèque → Sources des images » fixe laquelle passe en premier : Pegasus, ES-DE ou les miniatures RetroArch, dans l'ordre ci-dessus tant que vous n'y touchez pas. Un jeu peut en utiliser une autre : Y → Infos du jeu → Source des images, qui indique aussi ce que chaque source a pour ce jeu. Les images de votre propre dossier `DuoLauncher` passent toujours avant.",
        video=" Les aperçus sont joués au volume de la vidéo elle-même, comme dans ES-DE ; « Paramètres → Apparence et son → Volume des aperçus vidéo » les baisse à Faible (le niveau d'avant la 1.7.2) ou les coupe.",
        nds="  SeedlessDS, WatermelonDS et melonDS installé seul reçoivent le jeu directement. Ils n'ouvrent que les jeux d'un dossier ajouté à leur propre bibliothèque : ajoutez-y une fois votre dossier NDS, sinon ils affichent un message au lieu du jeu.",
    ),
    'README.es.md': dict(
        icon=" «Ajustes → Aspecto y sonido → Mosaicos de NDS / 3DS» elige qué muestran esas casillas: el icono del juego (por defecto) o la portada, para colecciones que ya traen portadas.",
        fit=" «Ajustes → Aspecto y sonido → Ajuste de portadas» decide qué pasa con una portada que no es cuadrada. Automático, el valor por defecto, estira las que casi lo son, como las cajas de NDS y 3DS, para que la franja de la consola del borde quede entera, y recorta las demás; Recortar bordes, Estirar y Portada completa (la portada entera sobre una copia difuminada de sí misma) aplican una sola regla a todas.",
        src="Cuando un juego tiene imágenes de más de un frontend, «Ajustes → Inicio y biblioteca → Origen de las imágenes» decide cuál va primero: Pegasus, ES-DE o las miniaturas de RetroArch, en el orden de arriba mientras no lo cambies. Un juego puede usar otro origen: Y → Información del juego → Origen de las imágenes, que además muestra qué tiene cada origen para ese juego. Las imágenes de tu propia carpeta `DuoLauncher` siempre van primero.",
        video=" Los vídeos suenan al volumen del propio clip, como en ES-DE; «Ajustes → Aspecto y sonido → Volumen de los vídeos» los baja a Bajo (el nivel de antes de la 1.7.2) o los silencia.",
        nds="  SeedlessDS, WatermelonDS y melonDS por separado reciben el juego directamente. Solo abren juegos de una carpeta añadida a su propia biblioteca, así que añade allí tu carpeta de NDS una vez; si no, muestran un aviso en lugar del juego.",
    ),
    'README.de.md': dict(
        icon=" „Einstellungen“ → „Aussehen und Ton“ → „NDS-/3DS-Kacheln“ legt fest, was diese Kacheln zeigen: das Symbol aus dem Spiel (Standard) oder das Cover, für Sammlungen, die ihre Cover schon mitbringen.",
        fit=" „Einstellungen“ → „Aussehen und Ton“ → „Cover-Anpassung“ bestimmt, was mit einem nicht quadratischen Cover passiert. „Automatisch“, der Standard, streckt fast quadratische Cover wie die NDS- und 3DS-Hüllen, damit der Konsolenstreifen am Rand ganz bleibt, und beschneidet die übrigen; „Ränder abschneiden“, „Strecken“ und „Ganzes Cover“ (das ganze Cover auf einer unscharfen Kopie seiner selbst) wenden eine Regel auf alle an.",
        src="Hat ein Spiel Bilder aus mehreren Frontends, legt „Einstellungen“ → „Start und Bibliothek“ → „Bildquellen“ fest, welche zuerst kommt: Pegasus, ES-DE oder RetroArch-Vorschaubilder, in der Reihenfolge oben, solange Sie nichts ändern. Ein einzelnes Spiel kann eine andere Quelle nehmen: Y → „Spielinfos“ → „Bildquelle“; dort steht auch, was jede Quelle für dieses Spiel hat. Bilder aus Ihrem eigenen `DuoLauncher`-Ordner kommen immer zuerst.",
        video=" Vorschauen laufen in der Lautstärke des Videos selbst, wie in ES-DE; „Einstellungen“ → „Aussehen und Ton“ → „Lautstärke der Videovorschau“ stellt sie auf „Leise“ (die Lautstärke vor 1.7.2) oder „Aus“.",
        nds="  SeedlessDS, WatermelonDS und das eigenständige melonDS bekommen das Spiel direkt übergeben. Sie öffnen nur Spiele aus einem Ordner, der in ihrer eigenen Bibliothek eingetragen ist; tragen Sie Ihren NDS-Ordner dort also einmal ein, sonst zeigen sie eine Meldung statt des Spiels.",
    ),
    'README.it.md': dict(
        icon=" «Impostazioni → Aspetto e suono → Riquadri NDS / 3DS» sceglie cosa mostrano questi riquadri: l'icona del gioco (predefinita) o la copertina, per le raccolte che arrivano già con le copertine.",
        fit=" «Impostazioni → Aspetto e suono → Adattamento copertine» decide cosa succede a una copertina non quadrata. Automatico, il predefinito, allunga quelle quasi quadrate, come le custodie NDS e 3DS, così la striscia della console sul bordo resta intera, e ritaglia le altre; Ritaglia i bordi, Allunga e Copertina intera (la copertina completa sopra una sua copia sfocata) applicano una sola regola a tutte.",
        src="Quando un gioco ha immagini da più frontend, «Impostazioni → Home e libreria → Fonti delle immagini» decide quale viene prima: Pegasus, ES-DE o le miniature di RetroArch, nell'ordine qui sopra finché non lo cambi. Un singolo gioco può usare un'altra fonte: Y → Info sul gioco → Fonte delle immagini, che mostra anche cosa ha ogni fonte per quel gioco. Le immagini della tua cartella `DuoLauncher` vengono sempre prima.",
        video=" Le anteprime suonano al volume del video stesso, come in ES-DE; «Impostazioni → Aspetto e suono → Volume delle anteprime video» le abbassa a Basso (il livello di prima della 1.7.2) o le spegne.",
        nds="  SeedlessDS, WatermelonDS e melonDS installato a parte ricevono il gioco direttamente. Aprono solo giochi di una cartella aggiunta alla loro libreria, quindi aggiungi lì la tua cartella NDS una volta; altrimenti mostrano un messaggio invece del gioco.",
    ),
    'README.pt.md': dict(
        icon=" Configurações → Aparência e som → Blocos de NDS / 3DS escolhe o que esses blocos mostram: o ícone do jogo (padrão) ou a capa, para coleções que já vêm com capas.",
        fit=" Configurações → Aparência e som → Ajuste das capas decide o que acontece com uma capa que não é quadrada. Automático, o padrão, estica as que são quase quadradas, como as caixas de NDS e 3DS, para a faixa do console na borda ficar inteira, e corta as demais; Cortar bordas, Esticar e Capa inteira (a capa toda sobre uma cópia desfocada dela mesma) usam uma só regra para todas.",
        src="Quando um jogo tem imagens de mais de um frontend, Configurações → Início e biblioteca → Fontes das imagens decide qual vem primeiro: Pegasus, ES-DE ou miniaturas do RetroArch, na ordem acima enquanto você não mudar. Um jogo pode usar outra fonte: Y → Informações do jogo → Fonte das imagens, que também mostra o que cada fonte tem para aquele jogo. As imagens da sua própria pasta `DuoLauncher` vêm sempre primeiro.",
        video=" As prévias tocam no volume do próprio vídeo, como no ES-DE; Configurações → Aparência e som → Volume das prévias de vídeo abaixa para Baixo (o nível de antes da 1.7.2) ou Desligado.",
        nds="  SeedlessDS, WatermelonDS e o melonDS avulso recebem o jogo direto. Eles só abrem jogos de uma pasta adicionada à própria biblioteca, então adicione sua pasta de NDS lá uma vez; senão aparece um aviso no lugar do jogo.",
    ),
    'README.ru.md': dict(
        icon=" «Настройки» → «Вид и звук» → «Плитки NDS / 3DS» выбирает, что показывают эти плитки: значок из игры (по умолчанию) или обложку — для коллекций, которые пришли уже с обложками.",
        fit=" «Настройки» → «Вид и звук» → «Подгонка обложек» решает, что делать с неквадратной обложкой. «Авто», вариант по умолчанию, растягивает почти квадратные обложки, как у коробок NDS и 3DS, чтобы полоса с названием консоли по краю осталась целой, а остальные обрезает; «Обрезать края», «Растянуть» и «Целиком» (вся обложка поверх своей размытой копии) применяют одно правило ко всем.",
        src="Если у игры есть картинки от нескольких фронтендов, «Настройки» → «Главная и библиотека» → «Источники картинок» задаёт, какой из них первый: Pegasus, ES-DE или миниатюры RetroArch — в порядке выше, пока вы его не поменяете. Для одной игры можно выбрать другой: Y → «Об игре» → «Источник картинок»; там же видно, что есть у каждого источника для этой игры. Картинки из вашей папки `DuoLauncher` всегда идут первыми.",
        video=" Превью играют с громкостью самого ролика, как в ES-DE; «Настройки» → «Вид и звук» → «Громкость видеопревью» убавляет её до «Тихо» (уровень до 1.7.2) или выключает.",
        nds="  SeedlessDS, WatermelonDS и отдельный melonDS получают игру напрямую. Они открывают только игры из папки, добавленной в их собственную библиотеку, поэтому один раз добавьте туда папку с NDS; иначе вместо игры появится сообщение.",
    ),
}


def main():
    for name, t in T.items():
        p = os.path.join(ROOT, name)
        raw = open(p, encoding='utf-8', newline='').read()
        nl = '\r\n' if '\r\n' in raw else '\n'
        lines = raw.split(nl)
        if any('SeedlessDS' in l for l in lines):
            print(name, 'already done'); continue

        def find(pred, what, start=0):
            hits = [i for i, l in enumerate(lines) if i >= start and pred(l)]
            if not hits:
                raise SystemExit(f'{name}: no line for {what}')
            return hits[0]

        def one(pred, what):
            hits = [i for i, l in enumerate(lines) if pred(l)]
            if len(hits) != 1:
                raise SystemExit(f'{name}: {len(hits)} lines for {what}')
            return hits[0]

        # NDS emulators
        i = one(lambda l: l.startswith('  | NDS |') and 'RetroArch · melonDS DS' in l, 'NDS row')
        sep = '、' if '、' in lines[i] else ', '
        lines[i] = lines[i].replace('RetroArch · melonDS DS', sep.join(['SeedlessDS', 'WatermelonDS', 'melonDS', 'RetroArch · melonDS DS']))
        j = find(lambda l: l.startswith('  ') and 'metadata.pegasus.txt' in l, 'launch line note', i)
        lines[j + 1:j + 1] = ['', t['nds']]

        # NDS / 3DS tiles, cover fit
        i = one(lambda l: 'SMDH' in l, 'SMDH line')
        lines[i] += t['icon']
        lines[i + 1] += t['fit']

        # picture source order
        k = one(lambda l: l.startswith('3. ') and 'downloaded_media' in l, 'ES-DE source')
        k = find(lambda l: l.startswith('7. '), 'last source', k)
        lines[k + 1:k + 1] = ['', t['src']]

        # video preview volume
        v = find(lambda l: '167' in l, '167 MB line') - 1
        lines[v] += t['video']

        open(p, 'w', encoding='utf-8', newline='').write(nl.join(lines))
        print(name, 'ok')


if __name__ == '__main__':
    main()
