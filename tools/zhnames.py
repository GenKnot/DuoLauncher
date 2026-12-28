"""Builds assets/zhnames.tsv.gz from rom-name-cn (https://github.com/yingw/rom-name-cn) by Yin Guo Wei.

The translations are the work of rom-name-cn and its contributors. Its terms: no commercial use, name the source,
keep its copyright notice. Duo Launcher is free; the source is named in the file header, the README and the app.

Usage: python -I tools/zhnames.py <folder with the rom-name-cn CSV files>

Output lines:
    <system>\t<Chinese name key>\t<English title>     consoles: a Chinese file name -> the No-Intro / Redump title
    ARC\t<MAME set>\t<Chinese title>                  arcade: a set name -> its Chinese title
"""
import csv
import gzip
import io
import os
import re
import sys
import unicodedata

# rom-name-cn file -> Duo Launcher system key(s)
FILES = {
    'Nintendo - Game Boy Advance': ['GBA'],
    'Nintendo - Game Boy Color': ['GBC', 'GB'],
    'Nintendo - Game Boy': ['GB', 'GBC'],
    'Nintendo - Nintendo DS': ['NDS'],
    'Nintendo - Nintendo 3DS': ['3DS'],
    'Nintendo - New Nintendo 3DS': ['3DS'],
    'Nintendo - Nintendo 64': ['N64'],
    'Nintendo - GameCube': ['NGC'],
    'Nintendo - Wii': ['WII'],
    'Nintendo - Wii U': ['WIIU'],
    'Nintendo - Nintendo Entertainment System': ['NES'],
    'Nintendo - Family Computer Disk System': ['NES'],
    'Nintendo - Super Nintendo Entertainment System': ['SNES'],
    'Nintendo - Virtual Boy': ['VB'],
    'Nintendo - Pokemon Mini': ['POKEMINI'],
    'Nintendo - Game & Watch': ['GW'],
    'Sega - Mega Drive - Genesis': ['MD'],
    'Sega - Master System - Mark III': ['SMS'],
    'Sega - Game Gear': ['GG'],
    'Sega - 32X': ['32X'],
    'Sega - Mega CD & Sega CD': ['SEGACD'],
    'Sega - Saturn': ['SATURN'],
    'Sega - Dreamcast': ['DC'],
    'Sony - PlayStation': ['PS1'],
    'Sony - PlayStation Portable': ['PSP'],
    'NEC - PC Engine - TurboGrafx-16': ['PCE'],
    'NEC - PC Engine SuperGrafx': ['PCE'],
    'NEC - PC Engine CD & TurboGrafx CD': ['PCECD'],
    'SNK - NeoGeo Pocket Color': ['NGPC'],
    'SNK - NeoGeo Pocket': ['NGPC'],
    'Bandai - WonderSwan': ['WS', 'WSC'],
    'Bandai - WonderSwan Color': ['WSC', 'WS'],
    'Atari - Atari 2600': ['ATARI'],
    'Atari - Atari 5200': ['ATARI5200'],
    'Atari - Atari 7800': ['ATARI7800'],
    'Microsoft - MSX': ['MSX'],
    'Microsoft - MSX2': ['MSX'],
    'Panasonic - 3DO Interactive Multiplayer': ['3DO'],
}
ARCADE = ['Arcade - CPS1', 'Arcade - CPS2', 'Arcade - CPS3', 'Arcade - NEOGEO']
HAN = re.compile(r'[\u4e00-\u9fff]')
REGIONS = ['(USA', '(World', '(Europe', '(Japan']


def key(s):
    """Must match ZhNames.key in Java."""
    s = unicodedata.normalize('NFKC', s).lower()
    s = re.sub(r'\([^)]*\)|\[[^\]]*\]|【[^】]*】', '', s)
    s = re.sub(r'^\d{3,4}\s*[-_. ]\s*', '', s.strip())
    s = re.sub(r'(简体|繁体)?(中文版|汉化版|中文|汉化)\s*$', '', s.strip())
    return re.sub(r'[\W_]+', '', s)


def short(en):
    s = re.sub(r'\s*\([^)]*\)|\s*\[[^\]]*\]', '', en).strip()
    m = re.match(r"^(.*?), (The|A|An|La|Le|Les|El|Il|Die|Der|Das)( - .*)?$", s)   # "Legend of Zelda, The - X" -> "The Legend of Zelda - X"
    if m:
        s = m[2] + ' ' + m[1] + (m[3] or '')
    return s


def rank(en):
    for i, r in enumerate(REGIONS):
        if r in en:
            return i
    return len(REGIONS)


def rows(path):
    with io.open(path, encoding='utf-8-sig', newline='') as f:
        yield from csv.reader(f)


def main(src):
    best = {}
    for name, systems in FILES.items():
        path = os.path.join(src, name + '.csv')
        if not os.path.isfile(path):
            print('missing', name)
            continue
        for r in rows(path):
            if len(r) < 2 or not HAN.search(r[1]) or r[0] == 'Name EN':
                continue
            en = r[0].strip()
            if re.search(r'\((Beta|Proto|Demo|Sample|Kiosk)', en):
                continue
            k = key(r[1])
            if len(k) < 2:
                continue
            for s in systems:
                old = best.get((s, k))
                if old is None or rank(en) < rank(old):
                    best[(s, k)] = en
    arc = {}
    for name in ARCADE:
        for r in rows(os.path.join(src, name + '.csv')):
            if len(r) >= 3 and HAN.search(r[2]) and re.fullmatch(r'[a-z0-9_]+', r[0].strip()):
                zh = r[2].strip()
                while True:   # "街头霸王 II - 天下斗士（910522 世界版）" -> "街头霸王 II - 天下斗士": the version stays in the English original
                    cut = re.sub(r'\s*[（(][^（）()]*[）)]\s*$', '', zh)
                    if cut == zh or not HAN.search(cut):
                        break
                    zh = cut
                arc[r[0].strip()] = zh
    out = ['# Chinese game names from rom-name-cn by Yin Guo Wei, https://github.com/yingw/rom-name-cn',
           '# (no commercial use, name the source, keep this notice). Built by tools/zhnames.py.']
    out += [f'{s}\t{k}\t{short(en)}' for (s, k), en in sorted(best.items())]
    out += [f'ARC\t{s}\t{zh}' for s, zh in sorted(arc.items())]
    data = ('\n'.join(out) + '\n').encode('utf-8')
    dst = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets', 'zhnames.tsv.gz')
    with gzip.GzipFile(dst, 'wb', compresslevel=9, mtime=0) as f:
        f.write(data)
    print(len(best), 'console names,', len(arc), 'arcade names,', len(data) // 1024, 'KB ->', os.path.getsize(dst) // 1024, 'KB')


if __name__ == '__main__':
    main(sys.argv[1])
