"""Replaces existing strings in I18n.java in every language.

    python tools/i18n_set.py strings.json

strings.json: {"KEY": {"zh-CN": "...", ... all 11 languages}, ...}. Each language's string for KEY is found by its place
in that language's block (as tools/i18n_show.py does) and replaced in place; keys that do not exist are refused.
"""
import json, re, sys

P = 'src/com/duo/launcher/I18n.java'
CODES = ["zh-CN", "zh-TW", "en", "ja", "ko", "fr", "es", "de", "it", "pt", "ru"]
STR = re.compile(r'"((?:[^"\\]|\\.)*)"')


def java(v):
    return '"' + v.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n') + '"'


def main():
    new = json.load(open(sys.argv[1], encoding='utf-8'))
    s = open(P, encoding='utf-8').read()
    e0 = s.index('enum S {') + len('enum S {')
    e1 = s.index('\n    }', e0)
    names = [n.strip() for n in s[e0:e1].replace('\n', ' ').split(',') if n.strip()]
    for key in new:
        if key not in names:
            sys.exit(f'no key {key}')
        if sorted(new[key]) != sorted(CODES):
            sys.exit(f'{key}: needs all of {CODES}')
    for code in CODES:
        a = s.index('{ // ' + code + '\n')
        b = s.index('\n        },', a)
        block = s[a:b]
        matches = list(STR.finditer(block))
        if len(matches) != len(names):
            sys.exit(f'{code}: {len(matches)} strings for {len(names)} keys')
        # replace from the end so earlier positions stay valid
        for key in sorted(new, key=lambda k: -names.index(k)):
            m = matches[names.index(key)]
            block = block[:m.start()] + java(new[key][code]) + block[m.end():]
        s = s[:a] + block + s[b:]
    open(P, 'w', encoding='utf-8').write(s)
    print('set', len(new))


if __name__ == '__main__':
    main()
