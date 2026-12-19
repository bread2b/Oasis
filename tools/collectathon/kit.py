"""Shared drawing kit for the collectathon (batch 6) generators.

Reuses Canvas / hh from tools/c_sprite_kit.py (C-style tool chain); colours come from palette_tropical.
Conventions (same as the C-style spec, re-stated for the tropical palette):
  * light from the upper-left; lit faces left/top, shade right/bottom
  * 1px outline in the dark end of the touching colour's own ramp, never black (outline())
  * alpha only 0 / 96 (ground shadows) / 255  (quantize() enforces it)
  * every opaque pixel is a palette colour (quantize() snaps to the nearest one)
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TOOLS = os.path.dirname(HERE)
REPO = os.path.dirname(TOOLS)
ASSETS = os.path.join(REPO, 'core', 'assets')
sys.path.insert(0, HERE)
sys.path.insert(0, TOOLS)
_argv = sys.argv
sys.argv = sys.argv[:1]
from c_sprite_kit import Canvas, hh          # noqa: E402,F401  (reused from the C-style kit)
import palette_tropical as PT                # noqa: E402
sys.argv = _argv

K, R, PAL = PT.K, PT.R, PT.PAL
PALA = np.array(PAL, float)
SHADOW = R['earth'][7]
RAMP_OF = {}
for _n, _cs in R.items():
    for _i, _c in enumerate(_cs):
        RAMP_OF[_c] = (_n, _i)


def lum(c): return .299 * c[0] + .587 * c[1] + .114 * c[2]


_nc = {}


def near(c):
    k = tuple(int(round(v)) for v in c[:3])
    if k not in _nc:
        d = (((PALA - np.array(k, float)) ** 2) * np.array([3., 4., 2.])).sum(1)
        _nc[k] = PAL[int(d.argmin())]
    return _nc[k]


def step(c, n=1):
    """n slots darker (n>0) / lighter (n<0) along the colour's own ramp (clamped)"""
    c = tuple(c[:3])
    if c not in RAMP_OF: c = near(c)
    name, i = RAMP_OF[c]
    r = R[name]
    return r[max(0, min(len(r) - 1, i + n))]


def darkest(c):
    c = tuple(c[:3])
    if c not in RAMP_OF: c = near(c)
    return R[RAMP_OF[c][0]][-1]


def mix(a, b, t):
    return near(tuple(a[i] + (b[i] - a[i]) * t for i in range(3)))


def quantize(im):
    a = np.array(im.convert('RGBA'))
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            al = a[y, x, 3]
            if al < 40:
                a[y, x] = (0, 0, 0, 0)
                continue
            a[y, x, :3] = near(a[y, x, :3])
            a[y, x, 3] = 96 if al < 176 else 255
    return Image.fromarray(a, 'RGBA')


def outline(im, lit_step=-1, diag=False):
    """selout: transparent pixel next to opaque -> darkest slot of the darkest touching colour's ramp
    (one slot lighter on the upper-left 'lit' edges).  Shadow pixels (alpha 96) don't count as body."""
    im = im if isinstance(im, Image.Image) else im.im
    p = im.load(); w, h = im.size
    o = im.copy(); po = o.load()
    nb = ((0, 1), (1, 0), (-1, 0), (0, -1)) + (((1, 1), (-1, 1), (1, -1), (-1, -1)) if diag else ())

    def solid(x, y): return 0 <= x < w and 0 <= y < h and p[x, y][3] == 255
    for y in range(h):
        for x in range(w):
            if p[x, y][3] == 255: continue
            best = None
            for dx, dy in nb:
                if solid(x + dx, y + dy):
                    c = p[x + dx, y + dy][:3]
                    if best is None or lum(c) < lum(best): best = c
            if best is None: continue
            # PIL y grows downward: body to the right/below => this pixel is on the upper-left (lit) side
            lit = (solid(x + 1, y) or solid(x, y + 1)) and not (solid(x - 1, y) or solid(x, y - 1))
            d = darkest(best)
            if lit: d = step(d, lit_step)
            if lum(d) > lum(best): d = step(best, 2)
            po[x, y] = tuple(d) + (255,)
    return o


def ground_shadow(im, cx, cy, rx, ry):
    p = im.load()
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            if 0 <= x < im.width and 0 <= y < im.height and ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1:
                if p[x, y][3] == 0:
                    p[x, y] = tuple(SHADOW) + (96,)
    return im


# ------------------------------------------------------------------------------------------- shaded primitives
def box(cv, x0, y0, x1, y1, ramp, base=2, bevel=1, hi=None, lo=None):
    """filled rectangle with a bevel: top/left edge 1 slot lighter, bottom/right 1 slot darker"""
    r = R[ramp] if isinstance(ramp, str) else ramp
    b = r[base]
    hi = hi if hi is not None else r[max(0, base - 1)]
    lo = lo if lo is not None else r[min(len(r) - 1, base + 1)]
    cv.rect(x0, y0, x1, y1, b)
    for k in range(bevel):
        cv.rect(x0 + k, y0 + k, x1 - k, y0 + k, hi)
        cv.rect(x0 + k, y0 + k, x0 + k, y1 - k, hi)
        cv.rect(x0 + k, y1 - k, x1 - k, y1 - k, lo)
        cv.rect(x1 - k, y0 + k, x1 - k, y1 - k, lo)


def sphere(cv, cx, cy, rx, ry, ramp, light=(-0.6, -0.65), spec=True, lo=0, hi=None):
    """ellipse shaded with a lambert term along the ramp (ramp[lo] = lit .. ramp[hi] = shade)"""
    r = R[ramp] if isinstance(ramp, str) else ramp
    hi = len(r) - 2 if hi is None else hi
    lx, ly = light
    ln = math.hypot(lx, ly) or 1
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            nx, ny = (x - cx) / max(rx, .1), (y - cy) / max(ry, .1)
            d2 = nx * nx + ny * ny
            if d2 > 1.0: continue
            nz = math.sqrt(max(0., 1 - d2))
            dot = (nx * lx + ny * ly) / ln * .75 + nz * .45
            t = 1 - max(0., min(1., (dot + .2) / 1.1))
            idx = lo + int(round(t * (hi - lo)))
            cv.px(x, y, r[idx])
    if spec:
        cv.px(cx - rx * .45, cy - ry * .5, r[0])


def cyl_h(cv, x0, y0, x1, y1, ramp, lo=0, hi=None):
    """horizontal cylinder (shading varies with y): lit at the top"""
    r = R[ramp] if isinstance(ramp, str) else ramp
    hi = len(r) - 2 if hi is None else hi
    n = max(1, y1 - y0)
    for y in range(int(y0), int(y1) + 1):
        t = (y - y0) / n
        k = .25 + .75 * abs(t - .3) / .7 if t > .3 else .25 * (1 - t / .3) + .0
        idx = lo + int(round(min(1, k) * (hi - lo)))
        cv.rect(x0, y, x1, y, r[idx])


def cyl_v(cv, x0, y0, x1, y1, ramp, lo=0, hi=None):
    """vertical cylinder (shading varies with x): lit on the left third"""
    r = R[ramp] if isinstance(ramp, str) else ramp
    hi = len(r) - 2 if hi is None else hi
    n = max(1, x1 - x0)
    for x in range(int(x0), int(x1) + 1):
        t = (x - x0) / n
        k = abs(t - .3) / .7 if t > .3 else (.3 - t) / .3 * .35
        idx = lo + int(round(min(1, k) * (hi - lo)))
        cv.rect(x, y0, x, y1, r[idx])


def ring(cv, cx, cy, r0, r1, c):
    for y in range(int(cy - r1 - 1), int(cy + r1 + 2)):
        for x in range(int(cx - r1 - 1), int(cx + r1 + 2)):
            d = math.hypot(x - cx, y - cy)
            if r0 <= d <= r1: cv.px(x, y, c)


def thick_line(cv, x0, y0, x1, y1, w, c):
    n = int(max(abs(x1 - x0), abs(y1 - y0))) * 2 + 1
    for i in range(n + 1):
        t = i / n
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        cv.rect(x - w / 2 + .5, y - w / 2 + .5, x + w / 2 - .5, y + w / 2 - .5, c)


def dither_rect(cv, x0, y0, x1, y1, a, b, seed=0, density=.5):
    for y in range(int(y0), int(y1) + 1):
        for x in range(int(x0), int(x1) + 1):
            cv.px(x, y, b if (hh(x, y, seed) & 0xff) / 255 < density else a)


def text_px(cv, x, y, s, c):
    """3x5 pixel font for labels on devices (digits + a few capitals)"""
    for ch in s:
        g = FONT3x5.get(ch.upper())
        if g:
            for j, row in enumerate(g):
                for i, bit in enumerate(row):
                    if bit == '1': cv.px(x + i, y + j, c)
        x += 4


FONT3x5 = {
    '0': ['111', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
    '2': ['111', '001', '111', '100', '111'], '3': ['111', '001', '011', '001', '111'],
    '4': ['101', '101', '111', '001', '001'], '5': ['111', '100', '111', '001', '111'],
    '6': ['111', '100', '111', '101', '111'], '7': ['111', '001', '010', '010', '010'],
    '8': ['111', '101', '111', '101', '111'], '9': ['111', '101', '111', '001', '111'],
    'A': ['010', '101', '111', '101', '101'], 'B': ['110', '101', '110', '101', '110'],
    'C': ['011', '100', '100', '100', '011'], 'D': ['110', '101', '101', '101', '110'],
    'E': ['111', '100', '110', '100', '111'], 'F': ['111', '100', '110', '100', '100'],
    'H': ['101', '101', '111', '101', '101'], 'I': ['111', '010', '010', '010', '111'],
    'K': ['101', '110', '100', '110', '101'], 'L': ['100', '100', '100', '100', '111'],
    'M': ['101', '111', '111', '101', '101'], 'N': ['110', '101', '101', '101', '101'],
    'O': ['010', '101', '101', '101', '010'], 'P': ['110', '101', '110', '100', '100'],
    'R': ['110', '101', '110', '101', '101'], 'S': ['011', '100', '010', '001', '110'],
    'T': ['111', '010', '010', '010', '010'], 'V': ['101', '101', '101', '101', '010'],
    'X': ['101', '101', '010', '101', '101'], 'Y': ['101', '101', '010', '010', '010'],
    'Z': ['111', '001', '010', '100', '111'], 'W': ['101', '101', '111', '111', '101'],
    '-': ['000', '000', '111', '000', '000'], '.': ['000', '000', '000', '000', '010'],
}


# ------------------------------------------------------------------------------------------- io
def finish(cv, do_outline=True, shadow=None):
    im = cv.im if isinstance(cv, Canvas) else cv
    im = quantize(im)
    if do_outline: im = outline(im)
    if shadow: ground_shadow(im, *shadow)
    return im


def save(im, rel):
    """rel = path relative to core/assets"""
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path, optimize=True)
    return path


def load_asset(rel):
    return Image.open(os.path.join(ASSETS, rel)).convert('RGBA')


def validate(im):
    """(off-palette pixels, bad-alpha pixels)"""
    a = np.array(im.convert('RGBA'))
    pal = set(PAL)
    off = bad = 0
    for y, x in zip(*np.nonzero(a[..., 3] > 0)):
        if tuple(int(v) for v in a[y, x, :3]) not in pal: off += 1
        if a[y, x, 3] not in (96, 255): bad += 1
    return off, bad
