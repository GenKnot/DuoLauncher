"""Finds the lines in a README that the 1.7.3 changes hang on (the 11 READMEs share one layout, but not line numbers)."""
def find(L):
    a = {}
    dl1 = [i for i, s in enumerate(L) if s.startswith('- **') and 'Duo Launcher 1' in s]
    a['why'], a['hl'] = dl1[0], dl1[1]
    heads = [i for i, s in enumerate(L) if s.startswith('## ')]
    a['yours'] = max(i for i in range(a['hl'], next(h for h in heads if h > a['hl'])) if L[i].startswith('- **'))
    sub1 = next(i for i, s in enumerate(L) if s.startswith('  - ') and 'Duo Launcher 1' in s)
    a['style'], a['dl2'], a['psp'] = sub1 - 1, sub1 + 1, sub1 + 2
    a['upper'] = next(i for i in range(sub1, len(L)) if L[i].startswith('- **') and '1920×1080' in L[i])
    a['lower'] = next(i for i in range(sub1, len(L)) if L[i].startswith('- **') and '1280×960' in L[i])
    lib = heads[5]
    bullets = [i for i in range(lib, next(h for h in heads if h > lib)) if L[i].startswith('- **')]
    a['android'] = bullets[3]
    a['basics_upper'] = [i for i in range(heads[4], heads[5]) if L[i].startswith('**')][2]   # the upper screen paragraph
    a['ra'] = next(i for i, s in enumerate(L) if s.startswith('  ') and 'metadata.pegasus.txt' in s)
    a['src'] = next(i for i, s in enumerate(L) if i > 700 and not s.startswith(('-', '|', ' ', '#')) and 'ES-DE' in s and 'RetroArch' in s and 'DuoLauncher' in s)
    return a
if __name__ == '__main__':
    import glob, os
    for f in sorted(glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'README*.md'))):
        L = open(f, encoding='utf-8').read().split('\n')
        print('==', os.path.basename(f))
        for k, i in find(L).items(): print(f'  {k:13} {i+1:4} {L[i][:60]}')
