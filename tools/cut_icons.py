"""Cuts an icon sheet (icons on a transparent background, in rows) into one square PNG per icon.

    python tools/cut_icons.py [--join N] sheet.png outdir name1 name2 ...

--join N treats pieces less than N pixels apart in a row as one icon (a console with its controller beside it).

Icons are found by the empty gaps between them, read row by row, left to right, and named in that order.
Each keeps a margin for its soft shadow, faded out at the edges so no hard square shows.
"""
import sys
import numpy as np
from PIL import Image


def runs(v, least=40, join=0):
    out, start = [], None
    for i, x in enumerate(v):
        if x and start is None:
            start = i
        if not x and start is not None:
            out.append((start, i))
            start = None
    if start is not None:
        out.append((start, len(v)))
    joined = []
    for r in out:
        if joined and r[0] - joined[-1][1] < join:
            joined[-1] = (joined[-1][0], r[1])
        else:
            joined.append(r)
    return [r for r in joined if r[1] - r[0] > least]


def main():
    args = sys.argv[1:]
    join = 0
    if args[0] == '--join':
        join, args = int(args[1]), args[2:]
    sheet, outdir, names = args[0], args[1], args[2:]
    im = Image.open(sheet).convert('RGBA')
    a = np.array(im).astype(np.float32)
    a[a[:, :, 3] < 6, 3] = 0
    mask = a[:, :, 3] > 60
    found = []
    for y0, y1 in runs(mask.any(1)):
        for x0, x1 in runs(mask[y0:y1].any(0), join=join):
            ys = np.where(mask[y0:y1, x0:x1].any(1))[0]
            found.append((x0, y0 + ys[0], x1, y0 + ys[-1] + 1))
    if len(found) != len(names):
        sys.exit('found %d icons, %d names' % (len(found), len(names)))
    for (x0, y0, x1, y1), name in zip(found, names):
        m = 26
        X0, Y0, X1, Y1 = max(0, x0 - m), max(0, y0 - m), min(im.width, x1 + m), min(im.height, y1 + m)
        c = a[Y0:Y1, X0:X1].copy()
        h, w = c.shape[:2]
        yy, xx = np.mgrid[0:h, 0:w]
        d = np.minimum(np.minimum(yy, h - 1 - yy), np.minimum(xx, w - 1 - xx)).astype(np.float32)
        c[:, :, 3] *= np.clip(d / 22.0, 0, 1)
        ic = Image.fromarray(c.clip(0, 255).astype(np.uint8), 'RGBA')
        s = int(max(ic.size) * 1.04)
        out = Image.new('RGBA', (s, s), (0, 0, 0, 0))
        out.paste(ic, ((s - ic.width) // 2, (s - ic.height) // 2))
        out.resize((256, 256), Image.LANCZOS).save('%s/%s.png' % (outdir, name), optimize=True)
        print(name, (x0, y0, x1, y1))


if __name__ == '__main__':
    main()
