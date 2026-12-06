"""Adds new strings to I18n.java in every language.

    python tools/i18n_add.py strings.json

strings.json: {"KEY": {"zh-CN": "...", "zh-TW": "...", "en": "...", ... all 11 languages}, ...}, in the order to add.
New keys go on a new line at the end of enum S, and their strings on a new line at the end of each language's block,
so the two stay in step. Keys that already exist are refused.
"""
import json, sys

P = 'src/com/duo/launcher/I18n.java'
CODES = ["zh-CN", "zh-TW", "en", "ja", "ko", "fr", "es", "de", "it", "pt", "ru"]


def java(v):
    return '"' + v.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n') + '"'


def main():
    new = json.load(open(sys.argv[1], encoding='utf-8'))
    s = open(P, encoding='utf-8').read()
    e0 = s.index('enum S {') + len('enum S {')
    e1 = s.index('\n    }', e0)
    names = [n.strip() for n in s[e0:e1].replace('\n', ' ').split(',') if n.strip()]
    for k, v in new.items():
        if k in names: raise SystemExit(f'{k} already exists')
        missing = [c for c in CODES if c not in v]
        if missing: raise SystemExit(f'{k} lacks {missing}')
    head = s[:e1].rstrip()
    if not head.endswith(','): head += ','   # the last group may end without a comma
    s = head + '\n        ' + ', '.join(new) + ',' + s[e1:]
    for code in CODES:
        i = s.index('{ // ' + code + '\n')
        j = s.index('\n        },', i)
        before = s[:j].rstrip()
        if not before.endswith(','): before += ','
        s = before + '\n            ' + ', '.join(java(v[code]) for v in new.values()) + ',' + s[j:]
    open(P, 'w', encoding='utf-8').write(s)
    print('added', len(new))


if __name__ == '__main__':
    main()
