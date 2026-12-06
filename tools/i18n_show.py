"""Shows strings from I18n.java: python tools/i18n_show.py KEY [KEY...] (every language), or with -l zh-CN,en."""
import re, sys

P = 'src/com/duo/launcher/I18n.java'
CODES = ["zh-CN", "zh-TW", "en", "ja", "ko", "fr", "es", "de", "it", "pt", "ru"]
STR = re.compile(r'"((?:[^"\\]|\\.)*)"')


def main():
    args = sys.argv[1:]
    langs = CODES
    if args and args[0] == '-l':
        langs, args = args[1].split(','), args[2:]
    s = open(P, encoding='utf-8').read()
    e0 = s.index('enum S {') + len('enum S {')
    e1 = s.index('\n    }', e0)
    names = [n.strip() for n in s[e0:e1].replace('\n', ' ').split(',') if n.strip()]
    for code in langs:
        a = s.index('{ // ' + code + '\n')
        b = s.index('\n        },', a)
        strs = STR.findall(s[a:b])
        if len(strs) != len(names):
            print(f'{code}: {len(strs)} strings for {len(names)} keys!')
        for k in args:
            print(f'{code:6} {k} = {strs[names.index(k)]}')


if __name__ == '__main__':
    main()
