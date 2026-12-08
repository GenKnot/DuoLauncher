"""README change for 1.7.4: the first scan (nothing cached yet) shows its progress. python tools/readme_174.py"""
import glob, os

ADD = {
    'README.md': " The very first scan, or the one after a config import, has nothing cached to show, so the loading screen says which folder is being read and how many games have been found – a big card on a slower handheld never looks stuck.",
    'README.zh-CN.md': "第一次扫描（或导入配置之后的那次）没有缓存可以先显示，读取画面会写出正在读哪个文件夹、已经找到多少个游戏，卡再大、机器再慢，也不会看起来像卡住了。",
    'README.zh-TW.md': "第一次掃描（或匯入設定之後的那次）沒有快取可以先顯示，讀取畫面會寫出正在讀哪個資料夾、已經找到多少款遊戲，卡再大、機器再慢，也不會看起來像當機。",
    'README.ja.md': "最初のスキャン（または設定を読み込んだ直後）は先に見せる記録がないので、読み込み画面にいま読んでいるフォルダーと見つかったゲームの数が出ます。大きなカードや遅めの本体でも、止まっているようには見えません。",
    'README.ko.md': " 처음 검색할 때(또는 설정을 가져온 직후)는 먼저 보여 줄 기록이 없어서, 불러오기 화면에 지금 읽는 폴더와 찾은 게임 수가 나옵니다. 카드가 크고 기기가 느려도 멈춘 것처럼 보이지 않습니다.",
    'README.fr.md': " La toute première analyse, ou celle qui suit l'import d'une configuration, n'a rien en cache à montrer : l'écran de chargement indique alors le dossier lu et le nombre de jeux trouvés, pour qu'une grosse carte sur une console plus lente n'ait jamais l'air bloquée.",
    'README.es.md': " El primer escaneo, o el que sigue a importar una configuración, no tiene nada en caché que mostrar, así que la pantalla de carga dice qué carpeta se está leyendo y cuántos juegos lleva encontrados: una tarjeta grande en una consola más lenta nunca parece colgada.",
    'README.de.md': " Beim allerersten Scan oder nach dem Import einer Konfiguration gibt es noch nichts Zwischengespeichertes; dann zeigt der Ladebildschirm, welcher Ordner gerade gelesen wird und wie viele Spiele schon gefunden sind – so wirkt eine große Karte auf einem langsameren Handheld nie hängengeblieben.",
    'README.it.md': " La primissima scansione, o quella dopo l'importazione di una configurazione, non ha nulla in memoria da mostrare: la schermata di caricamento dice allora quale cartella sta leggendo e quanti giochi ha trovato, così una scheda grande su una console più lenta non sembra mai bloccata.",
    'README.pt.md': " A primeira busca, ou a que vem depois de importar uma configuração, não tem nada em cache para mostrar; por isso a tela de carregamento diz qual pasta está sendo lida e quantos jogos já foram encontrados – um cartão grande num portátil mais lento nunca parece travado.",
    'README.ru.md': " При самом первом сканировании или после импорта настроек показать ещё нечего, поэтому на экране загрузки видно, какая папка читается и сколько игр уже найдено: большая карта на медленной консоли не выглядит зависшей.",
}
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
for name, add in ADD.items():
    p = os.path.join(root, name)
    raw = open(p, encoding='utf-8', newline='').read()
    eol = '\r\n' if '\r\n' in raw else '\n'
    L = raw.replace('\r\n', '\n').split('\n')
    heads = [i for i, s in enumerate(L) if s.startswith('## ')]
    i = next(i for i in range(heads[5], heads[6]) if L[i].startswith('- **'))
    if add.strip()[:15] in L[i]:
        continue
    L[i] += add
    open(p, 'w', encoding='utf-8', newline='').write(eol.join(L))
    print(name, 'ok')
