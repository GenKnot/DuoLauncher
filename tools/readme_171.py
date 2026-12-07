"""README changes for 1.7.1: Azahar's compressed 3DS files, CPS1/CPS2/CPS3 as consoles of their own, Model 2 and Model 3.

    python tools/readme_171.py        (edits all 11 READMEs in place)

The parts that are the same in every language (file types, folder names, emulator names) are edited by pattern; the
note under the folder table is written per language.
"""
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')

NOTE = {
    'README.md': "Azahar's compressed 3DS files (`.zcci`, `.zcxi`, `.zcia` and `.z3dsx`, made with its *Compress ROM File* tool) are listed like any other 3DS game. Their icon and banner tune sit inside the compression, so they take their cover from the online collections instead. CPS1, CPS2 and CPS3 folders each become a console of their own, with their own picture and colour, instead of being folded into one Arcade folder, and so do Model 2 and Model 3 folders. No Android emulator runs Model 3 yet; MAME runs part of the Model 2 games, and *Another app…* lets you pick anything else.",
    'README.fr.md': "Les fichiers 3DS compressés par Azahar (`.zcci`, `.zcxi`, `.zcia` et `.z3dsx`, créés avec son outil *Compress ROM File*) apparaissent comme n'importe quel jeu 3DS. Leur icône et leur musique de bannière restent dans la compression : ils prennent donc leur jaquette dans les collections en ligne. Les dossiers CPS1, CPS2 et CPS3 deviennent chacun une console à part, avec leur propre image et leur propre couleur, au lieu d'être regroupés dans un seul dossier Arcade ; il en va de même pour Model 2 et Model 3. Aucun émulateur Android ne fait encore tourner le Model 3 ; MAME lance une partie des jeux Model 2, et *Une autre application…* permet d'en choisir un autre.",
    'README.zh-CN.md': "Azahar 压缩过的 3DS 文件（`.zcci`、`.zcxi`、`.zcia`、`.z3dsx`，用它的「压缩 ROM 文件」工具做出来的）会和普通 3DS 游戏一样列出来。图标和横幅音乐在压缩包里读不到，所以这类游戏的封面从在线图库下载。CPS1、CPS2、CPS3 文件夹各自是一个独立的平台，有自己的图片和颜色，不再全部合进一个「街机」；Model 2 和 Model 3 文件夹也一样。安卓上目前还没有能跑 Model 3 的模拟器；Model 2 可以用 MAME 跑一部分，也可以用「其他应用…」自己选。",
    'README.zh-TW.md': "Azahar 壓縮過的 3DS 檔案（`.zcci`、`.zcxi`、`.zcia`、`.z3dsx`，用它的「壓縮 ROM 檔案」工具做出來的）會和一般 3DS 遊戲一樣列出來。圖示和橫幅音樂在壓縮檔裡讀不到，所以這類遊戲的封面改從線上圖庫下載。CPS1、CPS2、CPS3 資料夾各自是一個獨立的平台，有自己的圖片和顏色，不再全部併進一個「街機」；Model 2 和 Model 3 資料夾也一樣。Android 上目前還沒有能跑 Model 3 的模擬器；Model 2 可以用 MAME 跑一部分，也可以用「其他應用程式…」自己選。",
    'README.ja.md': "Azahar で圧縮した 3DS ファイル（`.zcci`、`.zcxi`、`.zcia`、`.z3dsx`。Azahar の「ROM ファイルを圧縮」で作ったもの）も、ふつうの 3DS ゲームと同じように並びます。アイコンとバナー曲は圧縮の中にあって読めないため、カバーはオンラインのコレクションから取ってきます。CPS1・CPS2・CPS3 のフォルダーは、ひとつの「アーケード」にまとめず、それぞれ専用の画像と色を持つ独立した機種になります。Model 2 と Model 3 のフォルダーも同じです。Model 3 を動かせる Android エミュレーターはまだありません。Model 2 は MAME で一部のゲームが動き、「ほかのアプリ…」から好きなものを選ぶこともできます。",
    'README.ko.md': "Azahar로 압축한 3DS 파일(`.zcci`, `.zcxi`, `.zcia`, `.z3dsx` — Azahar의 *ROM 파일 압축* 도구로 만든 것)도 일반 3DS 게임처럼 목록에 나옵니다. 아이콘과 배너 음악은 압축 안에 있어 읽을 수 없으므로, 커버는 온라인 컬렉션에서 가져옵니다. CPS1, CPS2, CPS3 폴더는 하나의 아케이드 폴더로 합쳐지지 않고 각각 자기 그림과 색을 가진 독립된 기기가 되며, Model 2와 Model 3 폴더도 마찬가지입니다. Model 3를 돌리는 Android 에뮬레이터는 아직 없습니다. Model 2는 MAME으로 일부 게임이 돌아가고, *다른 앱…*에서 원하는 것을 고를 수도 있습니다.",
    'README.es.md': "Los archivos de 3DS comprimidos por Azahar (`.zcci`, `.zcxi`, `.zcia` y `.z3dsx`, hechos con su herramienta *Compress ROM File*) aparecen como cualquier otro juego de 3DS. Su icono y su música de banner quedan dentro de la compresión, así que toman la portada de las colecciones en línea. Las carpetas CPS1, CPS2 y CPS3 pasan a ser cada una una consola propia, con su imagen y su color, en lugar de juntarse en una sola carpeta Arcade; lo mismo ocurre con Model 2 y Model 3. Todavía no hay ningún emulador de Android que mueva Model 3; MAME ejecuta parte de los juegos de Model 2, y *Otra aplicación…* te deja elegir cualquier otro.",
    'README.de.md': "Von Azahar komprimierte 3DS-Dateien (`.zcci`, `.zcxi`, `.zcia` und `.z3dsx`, erstellt mit dessen Werkzeug *Compress ROM File*) erscheinen wie jedes andere 3DS-Spiel. Symbol und Bannermusik stecken in der Kompression, deshalb holen sie ihr Cover aus den Online-Sammlungen. Die Ordner CPS1, CPS2 und CPS3 werden jeweils eine eigene Konsole mit eigenem Bild und eigener Farbe, statt in einem einzigen Arcade-Ordner zu landen; dasselbe gilt für Model 2 und Model 3. Für Model 3 gibt es noch keinen Android-Emulator; MAME spielt einen Teil der Model-2-Spiele, und über *Andere App…* lässt sich jeder andere wählen.",
    'README.it.md': "I file 3DS compressi da Azahar (`.zcci`, `.zcxi`, `.zcia` e `.z3dsx`, creati con il suo strumento *Compress ROM File*) compaiono come qualsiasi altro gioco 3DS. Icona e musica del banner restano dentro la compressione, quindi la copertina arriva dalle raccolte online. Le cartelle CPS1, CPS2 e CPS3 diventano ciascuna una console a sé, con la propria immagine e il proprio colore, invece di finire tutte in un'unica cartella Arcade; lo stesso vale per Model 2 e Model 3. Nessun emulatore Android fa ancora girare Model 3; MAME avvia una parte dei giochi Model 2, e *Un'altra app…* ti lascia sceglierne un altro.",
    'README.pt.md': "Os arquivos de 3DS comprimidos pelo Azahar (`.zcci`, `.zcxi`, `.zcia` e `.z3dsx`, feitos com a ferramenta *Compress ROM File*) aparecem como qualquer outro jogo de 3DS. O ícone e a música do banner ficam dentro da compressão, por isso a capa vem das coleções online. As pastas CPS1, CPS2 e CPS3 viram cada uma um console próprio, com imagem e cor próprias, em vez de irem todas para uma única pasta Arcade; o mesmo vale para Model 2 e Model 3. Ainda não existe emulador Android que rode Model 3; o MAME roda parte dos jogos de Model 2, e *Outro app…* deixa você escolher qualquer outro.",
    'README.ru.md': "Сжатые в Azahar файлы 3DS (`.zcci`, `.zcxi`, `.zcia` и `.z3dsx`, сделанные его инструментом *Compress ROM File*) показываются как обычные игры 3DS. Значок и музыка баннера остаются внутри сжатия, поэтому обложка для них берётся из онлайн-коллекций. Папки CPS1, CPS2 и CPS3 становятся отдельными консолями со своей картинкой и цветом, а не сливаются в одну папку «Аркады»; так же и с Model 2 и Model 3. Эмулятора Model 3 для Android пока нет; MAME запускает часть игр Model 2, а через *Другое приложение…* можно выбрать любой другой.",
}


def main():
    for name, note in NOTE.items():
        p = os.path.join(ROOT, name)
        s = open(p, encoding='utf-8').read()
        lines = s.split('\r\n') if '\r\n' in s else s.split('\n')

        def find(pred, what):
            hits = [i for i, l in enumerate(lines) if pred(l)]
            if len(hits) != 1:
                raise SystemExit(f'{name}: {len(hits)} lines for {what}')
            return hits[0]

        i = find(lambda l: '`nintendo3ds`' in l and '`.3dsx` |' in l, '3DS row')
        lines[i] = lines[i].replace('`.3dsx` |', '`.3dsx` `.zcci` `.zcxi` `.zcia` `.z3dsx` |')

        i = find(lambda l: '`cps1`/`cps2`/`cps3`' in l, 'arcade row')
        lines[i] = lines[i].replace(', `cps1`/`cps2`/`cps3`', '')
        need = lines[i].rsplit('|', 2)[1].strip()          # "– (needs its folder)" in this language
        rows = [f'| Capcom CPS-1 | `cps1`, `capcomcps1` | {need} |',
                f'| Capcom CPS-2 | `cps2`, `capcomcps2` | {need} |',
                f'| Capcom CPS-3 | `cps3`, `capcomcps3` | {need} |',
                f'| Sega Model 2 | `model2`, `segamodel2` | {need} |',
                f'| Sega Model 3 | `model3`, `segamodel3`, `supermodel` | {need} |']
        lines[i + 1:i + 1] = rows

        j = find(lambda l: l.startswith('| OpenBOR |') and '`openbor`' in l, 'OpenBOR row')
        lines[j + 1:j + 1] = ['', note]

        k = find(lambda l: 'FinalBurn Neo' in l and 'MAME 2003-Plus' in l and l.startswith('  |'), 'emulator row')
        sep = '、' if '、MAME 2003-Plus' in lines[k] else ', '
        lines[k + 1:k + 1] = [f'  | CPS1 / CPS2 | RetroArch · FinalBurn Neo{sep}MAME 2003-Plus |',
                              '  | CPS3 | RetroArch · FinalBurn Neo |',
                              '  | Model 2 | RetroArch · MAME |']

        open(p, 'w', encoding='utf-8', newline='').write('\r\n'.join(lines))
        print(name, 'ok')


if __name__ == '__main__':
    main()
