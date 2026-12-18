"""Shared helpers for the batch2 C-style sprite generators: palette lookup, pixel drawing, selout, shadows.
Palette = tools/oasis_palette_c.txt (57 colours, defined by oasis_palette_c.RAMPS)."""
import os, sys, math, random
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
_argv = sys.argv
sys.argv = sys.argv[:1]
import oasis_palette_c as PC
sys.argv = _argv


def hex2rgb(s):
    s = s.strip().lstrip('#')
    return tuple(int(s[i:i+2], 16) for i in (0, 2, 4))


PAL = [hex2rgb(l) for l in open(os.path.join(HERE, 'oasis_palette_c.txt')) if l.strip()]
PALA = np.array(PAL, float)
K = {}
for _n, _hs in PC.RAMPS:
    for _i, _h in enumerate(_hs):
        K['%s%d' % (_n, _i)] = hex2rgb(_h)
assert all(v in PAL for v in K.values())


def lum(c): return 0.299*c[0] + 0.587*c[1] + 0.114*c[2]


_nc = {}
def near(c):
    k = tuple(int(round(v)) for v in c[:3])
    if k not in _nc:
        d = (((PALA - np.array(k, float))**2)*np.array([3., 4., 2.])).sum(1)
        _nc[k] = PAL[int(d.argmin())]
    return _nc[k]


def shade(c, f): return near(tuple(min(255, v*f) for v in c))


def hh(a, b=0, c=0):
    n = (a*374761393 + b*668265263 + c*2147483647) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return (n ^ (n >> 16)) & 0xffff


class Canvas:
    """RGBA pixel canvas with palette-colour drawing primitives (no anti-aliasing)."""
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        self.p = self.im.load()
        self.d = ImageDraw.Draw(self.im)

    def px(self, x, y, c, a=255):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[x, y] = tuple(c[:3]) + (a,)

    def get(self, x, y):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.p[x, y]
        return (0, 0, 0, 0)

    def line(self, x0, y0, x1, y1, c):
        n = int(max(abs(x1-x0), abs(y1-y0))) + 1
        for i in range(n+1):
            t = i/max(n, 1)
            self.px(x0 + (x1-x0)*t, y0 + (y1-y0)*t, c)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(int(y0), int(y1)+1):
            for x in range(int(x0), int(x1)+1):
                self.px(x, y, c)

    def poly(self, pts, c):
        self.d.polygon([(int(round(x)), int(round(y))) for x, y in pts], fill=tuple(c[:3]) + (255,))

    def disc(self, cx, cy, rx, ry, c, mask_fn=None):
        for y in range(int(cy-ry-1), int(cy+ry+2)):
            for x in range(int(cx-rx-1), int(cx+rx+2)):
                if ((x-cx)/max(rx, .1))**2 + ((y-cy)/max(ry, .1))**2 <= 1.0:
                    if mask_fn is None or mask_fn(x, y):
                        self.px(x, y, c)

    def opaque(self, x, y):
        return self.get(x, y)[3] > 0


def selout(cv, ratio=.45, only=None, diag=False):
    """outline: transparent pixel next to opaque -> darker shade of the darkest neighbour colour (never pure black)."""
    im = cv.im if isinstance(cv, Canvas) else cv
    p = im.load(); w, h = im.size; o = im.copy(); po = o.load()
    nbr = ((0, 1), (1, 0), (-1, 0), (0, -1)) + (((1, 1), (-1, 1), (1, -1), (-1, -1)) if diag else ())
    for y in range(h):
        for x in range(w):
            if p[x, y][3]: continue
            best = None
            for dx, dy in nbr:
                nx, ny = x+dx, y+dy
                if 0 <= nx < w and 0 <= ny < h and p[nx, ny][3] == 255:
                    c = p[nx, ny][:3]
                    if best is None or lum(c) < lum(best): best = c
            if best: po[x, y] = shade(best, ratio) + (255,)
    return o


def ground_shadow(im, cx, cy, rx, ry, alpha=96, color=None, under=True):
    """palette-dark ellipse at alpha 96 (same convention as the batch1 decor shadows). Painted only on empty pixels
    when under=True, so the sprite stays on top."""
    color = color or K['earth7']
    p = im.load()
    for y in range(int(cy-ry-1), int(cy+ry+2)):
        for x in range(int(cx-rx-1), int(cx+rx+2)):
            if 0 <= x < im.width and 0 <= y < im.height and ((x-cx)/rx)**2 + ((y-cy)/ry)**2 <= 1:
                if p[x, y][3] == 0 or not under:
                    p[x, y] = tuple(color) + (alpha,)
    return im


# ===================================================================================================== plant spec
# One rule set for EVERY plant sprite (trees, crops, shrubs, flowers, clover, cactus, dry grass).  See
# ~/workspace/goals/oasis/files/map-styles/plants-unify/notes.md for the rationale.
#   greens   G0 spark (<=3% of green px, upper-left rims only) | G1 high light | G2 light | G3 base | G4 half shade
#            | G5 shade | G6 deep (leaf gaps / occlusion / outline on lit edges) | G7 outline on shade edges | G8 NEVER (plants)
#   woods    E0..E4 body, E5 outline on lit edges, E6 outline on shade edges, E7 only inside the alpha-96 ground shadow
#   light    upper-left: lit faces on the left/top, shade on the right/bottom
#   shadow   palette E7 at alpha 96 on empty pixels, offset +2px right / +1px down of the base (trees: ellipse centred right)
#   outline  1px, colour of the object's own hue family (never black); <5px-tall details (flower heads, clover) have no outline
GR = [K['grass%d' % i] for i in range(9)]
ER = [K['earth%d' % i] for i in range(8)]
_GRSET = set(GR)


def ramp_down(c, n=1):
    """n steps darker along the grass ramp (greens only, clamps at G6 so G7/G8 stay reserved for outlines)."""
    c = tuple(c[:3])
    return GR[min(6, GR.index(c) + n)] if c in _GRSET else c


_BLUESET = {K['steel%d' % i] for i in range(3)} | {K['water%d' % i] for i in range(9)} | {K['accent6']}


def role_outline(cv, diag=False):
    """THE outline rule for every world sprite (style-unify spec): 1px, never black, fixed role colours by the family of the
    darkest touching body pixel and by facing:
        green            -> G6 (edge facing the light, upper-left) / G7 (other edges)
        steel / water    -> steel2 (lit edge) / water7 (other edges)
        everything else  -> E5 (lit edge) / E6 (other edges)          (wood, stone, sand, skin, cloth, gold, fruit)
    All role colours have luma 45-70 after the dusk grade (style_spec_c.OUTLINE)."""
    im = cv.im if isinstance(cv, Canvas) else cv
    p = im.load(); w, h = im.size; o = im.copy(); po = o.load()
    def solid(x, y): return 0 <= x < w and 0 <= y < h and p[x, y][3] == 255
    nb = ((0, 1), (1, 0), (-1, 0), (0, -1)) + (((1, 1), (-1, 1), (1, -1), (-1, -1)) if diag else ())
    for y in range(h):
        for x in range(w):
            if p[x, y][3]: continue
            best = None
            for dx, dy in nb:
                if solid(x+dx, y+dy):
                    c = p[x+dx, y+dy][:3]
                    if best is None or lum(c) < lum(best): best = c
            if best is None: continue
            lit = (solid(x+1, y) or solid(x, y+1)) and not (solid(x-1, y) or solid(x, y-1))
            best = tuple(best)
            if best in _GRSET: po[x, y] = (GR[6] if lit else GR[7]) + (255,)
            elif best in _BLUESET: po[x, y] = (K['steel2'] if lit else K['water7']) + (255,)
            else: po[x, y] = (ER[5] if lit else ER[6]) + (255,)
    return o


plant_outline = role_outline        # historic name (plants-unify)


def add_sparks(im, frac=0.03, min_px=12):
    """G1 pixels on the upper-left rim (neighbour left/above is much darker or empty) -> G0, at most `frac` of the
    sprite's green pixels, picked by hash so the result is reproducible."""
    p = im.load(); w, h = im.size
    green = [(x, y) for y in range(h) for x in range(w) if p[x, y][3] == 255 and tuple(p[x, y][:3]) in _GRSET]
    if len(green) < min_px: return im
    cand = []
    for (x, y) in green:
        if tuple(p[x, y][:3]) != GR[1]: continue
        ok = False
        for dx, dy in ((-1, 0), (0, -1)):
            nx, ny = x+dx, y+dy
            if not (0 <= nx < w and 0 <= ny < h) or p[nx, ny][3] != 255 or lum(p[nx, ny][:3]) < lum(GR[1]) - 30: ok = True
        if ok: cand.append((hh(x, y, 77), x, y))
    cand.sort()
    for _, x, y in cand[:max(1, int(len(green)*frac))]: p[x, y] = GR[0] + (255,)
    return im


def shadow_small(im, dx=2, reach=8, color=None):
    """cast shadow for small ground-standing sprites: pixels within `reach` rows of the base cast to (+dx, +1) / (+1, 0)."""
    color = color or K['earth7']
    p = im.load(); w, h = im.size
    ys = [y for y in range(h) for x in range(w) if p[x, y][3] == 255]
    if not ys: return im
    base = max(ys)
    o = im.copy(); po = o.load()
    for y in range(h):
        for x in range(w):
            if p[x, y][3] == 255 and y >= base - reach:
                for sx, sy in ((x+1, y), (x+dx, y+1), (x+1, y+1)):
                    if 0 <= sx < w and 0 <= sy < h and p[sx, sy][3] == 0 and po[sx, sy][3] == 0:
                        po[sx, sy] = tuple(color) + (96,)
    return o


def finish_plant(cv, shadow=None, spark=True):
    """outline -> sparks -> shadow.  shadow: None | 'small' | (cx, cy, rx, ry) ellipse (trees)."""
    im = plant_outline(cv)
    if spark: add_sparks(im)
    if shadow == 'small': im = shadow_small(im)
    elif shadow: ground_shadow(im, *shadow)
    return im


def finish_object(im, shadow='small', **kw):
    """outline (role_outline) -> shadow, no sparks.  shadow: None | 'small' | (cx, cy, rx, ry)"""
    im = role_outline(im)
    if shadow == 'small': im = shadow_small(im, **kw)
    elif shadow: ground_shadow(im, *shadow)
    return im


def plant_check(im):
    """returns (off-palette/alpha problems, G8 pixels, pixels with lum<30)"""
    bad, _ = validate_image(im)
    a = np.array(im.convert('RGBA')); m = a[..., 3] == 255
    g8 = sum(1 for p in a[m][:, :3] if tuple(int(v) for v in p) == GR[8])
    dark = sum(1 for p in a[m][:, :3] if lum(tuple(int(v) for v in p)) < 30)      # opaque pixels only (E7 shadow is alpha 96)
    return bad, g8, dark


def validate_image(im, allow_alpha=(0, 255, 96)):
    a = np.array(im.convert('RGBA'))
    bad = 0; semi = 0
    for y, x in zip(*np.nonzero(a[..., 3] > 0)):
        c = tuple(int(v) for v in a[y, x, :3])
        if c not in PAL: bad += 1
        if a[y, x, 3] not in allow_alpha: bad += 1
        if a[y, x, 3] != 255: semi += 1
    return bad, semi


def clamp(v, lo, hi): return max(lo, min(hi, v))
