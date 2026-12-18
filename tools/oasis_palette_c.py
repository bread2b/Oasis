#!/usr/bin/env python3
"""Oasis C-style palette, batch1.  Authored ramps (hue-shifted: warm highlights, redder/cooler shadows),
informed by the concept art, then validated against it.
Usage: python3 oasis_palette_c.py [out_dir] [concept.webp]
Writes oasis_palette_c.txt (hex per line), oasis_palette_c.gpl (named, GIMP/Aseprite), oasis_palette_c.png,
and prints mean concept->palette error vs the batch0 palette (if present).
vs batch0: near-black slots 10 -> 3, water 5 -> 10 steps (+glint, +sky), leaf/grass 8 steps incl. 2 highlights."""
import os, sys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else HERE
CONCEPT = sys.argv[2] if len(sys.argv) > 2 else os.path.expanduser(
    '~/workspace/goals/oasis/files/map-styles/media-generation-oasis-style-ai-c-0-bc1b152a-a606-40fd-92f6-fd2dd0f6b2a8.webp')

BASE_RAMPS = [      # authored batch1 ramps (pre-grade).  Do not edit for style: change style_spec_c.GRADE instead
    ('sand', ['FBD68C', 'F2C072', 'E5A95C', 'D4904A', 'BC7740', '9C5E34', '7C4A2B']),       # lit -> dune shade
    ('earth', ['C9955F', 'A8683C', '8C532F', '73452A', '5C3623', '473020', '2F1D14', '1E120C']),  # dirt/wood/soil/dark
    ('roof', ['C98A62', 'A8603A', '8A4A30']),
    ('grass', ['BDCB57', '9FAC45', '869832', '6F8430', '5B7029', '485E25', '374B21', '293C1E', '1B2B18']),
    ('water', ['9FC3D6', '79A3C0', '5B88AE', '456F98', '345B83', '274A70', '1E3A5C', '162C48', '0F2036']),
    ('steel', ['6A8798', '4A6678', '2E4A5C']),
    ('dust', ['C4A184', 'B9803F']),
    ('glint', ['F4B972', 'E58E4E']),
    ('stone', ['CFC0AE', 'A39688', '786C64', '52463F']),
    ('gold', ['F6DA7A', 'DDAE44', 'A8742A']),
    ('accent', ['FFE2A0', 'FFD27A', 'F0A040', 'D86A3A', 'C86A8A', 'E8E4D8', '6E8AD0']),
]


# batch3 style unify: the published palette = base ramps passed through the global dusk grade (tools/style_spec_c.py)
sys.path.insert(0, HERE)
import style_spec_c as SPEC
RAMPS = SPEC.grade_ramps(BASE_RAMPS)


def hex2rgb(s):
    return tuple(int(s[i:i+2], 16) for i in (0, 2, 4))


def palette():
    out = []
    for name, hs in RAMPS:
        for i, h in enumerate(hs):
            out.append((name, i, hex2rgb(h)))
    return out


def lum(c):
    return 0.299*c[0] + 0.587*c[1] + 0.114*c[2]


def mean_err(img, pal):
    a = np.array(img.convert('RGB').resize((480, 320), Image.BOX)).reshape(-1, 3).astype(float)
    p = np.array(pal, float)
    d = (((a[:, None, :] - p[None, :, :])**2)*np.array([3., 4., 2.])).sum(2)
    return float(np.sqrt(d.min(1) / 9).mean())


if __name__ == '__main__':
    pal = palette()
    cols = [c for _, _, c in pal]
    assert len(set(cols)) == len(cols)
    viol = SPEC.check_palette(RAMPS)
    print('style-spec palette check:', 'PASS' if not viol else viol)
    os.makedirs(OUT, exist_ok=True)
    open(os.path.join(OUT, 'oasis_palette_c.txt'), 'w').write('\n'.join('#%02X%02X%02X' % c for c in cols) + '\n')
    with open(os.path.join(OUT, 'oasis_palette_c.gpl'), 'w') as f:
        f.write('GIMP Palette\nName: oasis_c_batch1\nColumns: 8\n#\n')
        for n, i, c in pal:
            f.write('%3d %3d %3d\t%s_%d\n' % (c + (n, i)))
    w, h, ncol = 96, 56, 8
    rows = math.ceil(len(pal)/ncol)
    img = Image.new('RGB', (ncol*w, rows*h))
    d = ImageDraw.Draw(img)
    ft = ImageFont.load_default(12)
    for k, (n, i, c) in enumerate(pal):
        x, y = (k % ncol)*w, (k//ncol)*h
        d.rectangle((x, y, x+w-1, y+h-1), fill=c)
        d.text((x+5, y+h-32), '%s_%d' % (n, i), fill=(245, 235, 220) if lum(c) < 130 else (30, 20, 15), font=ft)
        d.text((x+5, y+h-18), '#%02X%02X%02X' % c, fill=(245, 235, 220) if lum(c) < 130 else (30, 20, 15), font=ft)
    img.save(os.path.join(OUT, 'oasis_palette_c.png'))
    print(len(cols), 'colours; near-black(lum<30):', sum(lum(c) < 30 for c in cols))
    if os.path.exists(CONCEPT):
        im = Image.open(CONCEPT)
        print('concept mean err  batch1: %.2f' % mean_err(im, cols))
        old = os.path.expanduser('~/workspace/goals/oasis/files/map-styles/batch0/palette.txt')
        if os.path.exists(old):
            oc = [hex2rgb(l.strip().lstrip('#')) for l in open(old) if l.strip()]
            print('concept mean err  batch0: %.2f (%d colours, near-black %d)' % (mean_err(im, oc), len(oc), sum(lum(c) < 30 for c in oc)))
