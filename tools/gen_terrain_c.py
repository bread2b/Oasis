#!/usr/bin/env python3
"""Oasis C-style (downgraded) terrain tileset generator, batch1.

Usage:  python3 -I tools/gen_terrain_c.py [--tiles-out core/assets/tilesets] [--preview-out <dir>]
Outputs
  <tiles-out>/oasis_terrain.png        256x256 atlas (16px tiles, 16 cols x 16 rows)
  <tiles-out>/oasis_terrain.tsx        Tiled tileset (tile classes, water animations, corner wangset)
  <tiles-out>/oasis_terrain.json       machine readable: name -> id, wang rules, layout
  <tiles-out>/oasis_terrain.md         human readable tile map
  <preview-out>/preview-scene*.png/gif, terrain-atlas-preview.png, terrain-demo-blobs.png
Every pixel is an exact colour of tools/oasis_palette_c.txt (only exception: decor ground shadows, palette
colour at alpha 96).  Edges use CK.role_outline (fixed role colours), never pure black.
Transitions are corner-wang (Tiled 'corner' type): each tile = 4 corners, each corner one of two terrains; the
edge shape is a bilinear field + smooth periodic noise, so every compatible tile pair shares its border path.
"""
import os, sys, math, random, json, argparse
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(HERE)
ap = argparse.ArgumentParser()
ap.add_argument('--tiles-out', default=os.path.join(REPO, 'core/assets/tilesets'))
ap.add_argument('--preview-out', default=os.path.expanduser('~/workspace/goals/oasis/files/map-styles/batch1'))
ap.add_argument('--palette', default=os.path.join(HERE, 'oasis_palette_c.txt'))
ARGS = ap.parse_args()
T = 16

# ------------------------------------------------------------------ palette / colours
def hex2rgb(s):
    s = s.strip().lstrip('#')
    return tuple(int(s[i:i+2], 16) for i in (0, 2, 4))

PAL = [hex2rgb(l) for l in open(ARGS.palette) if l.strip()]
PALA = np.array(PAL, float)
def lum(c): return 0.299*c[0] + 0.587*c[1] + 0.114*c[2]
_nc = {}
def near(c):
    k = tuple(int(round(v)) for v in c[:3])
    if k not in _nc:
        d = (((PALA - np.array(k, float))**2)*np.array([3., 4., 2.])).sum(1)
        _nc[k] = PAL[int(d.argmin())]
    return _nc[k]
def shade(c, f): return near(tuple(min(255, v*f) for v in c))

sys.path.insert(0, HERE)
sys.argv, _argv = sys.argv[:1], sys.argv
import oasis_palette_c as PC          # ramp names -> same hex as palette file
sys.argv = _argv
K = {}
for n, hs in PC.RAMPS:
    for i, h in enumerate(hs): K['%s%d' % (n, i)] = hex2rgb(h)
assert all(v in PAL for v in K.values()), 'palette file out of sync with oasis_palette_c.py'
S0, S1, S2, S3, S4, S5, S6 = (K['sand%d' % i] for i in range(7))
E0, E1, E2, E3, E4, E5, E6, E7 = (K['earth%d' % i] for i in range(8))
G0, G1, G2, G3, G4, G5, G6, G7, G8 = (K['grass%d' % i] for i in range(9))
W0, W1, W2, W3, W4, W5, W6, W7, W8 = (K['water%d' % i] for i in range(9))
GL0, GL1 = K['glint0'], K['glint1']
ST0, ST1, ST2, ST3 = (K['stone%d' % i] for i in range(4))
GD0, GD1, GD2 = (K['gold%d' % i] for i in range(3))
A_CREAM, A_GLOW, A_GLOWD, A_ORG, A_PINK, A_WHITE, A_BLUE = (K['accent%d' % i] for i in range(7))
import c_sprite_kit as CK            # shared plant spec: finish_plant (outline + sparks + shadow), ramp roles

def hh(a, b=0, c=0):
    n = (a*374761393 + b*668265263 + c*2147483647) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return (n ^ (n >> 16)) & 0xffff

# ------------------------------------------------------------------ low level tile helpers
def fill(c):
    a = np.zeros((T, T, 4), np.uint8); a[..., :3] = c; a[..., 3] = 255; return a
def px(a, x, y, c): a[y % T, x % T, :3] = c; a[y % T, x % T, 3] = 255
def hline(a, x, y, l, c):
    for i in range(l): px(a, x+i, y, c)

def periodic_noise(seed, cell=4, amp=1.0):
    """smooth value noise, periodic over the 16px tile -> returns (16,16) in [-amp, amp]"""
    r = random.Random(seed); n = T//cell
    lat = [[r.uniform(-1, 1) for _ in range(n)] for _ in range(n)]
    out = np.zeros((T, T))
    for y in range(T):
        for x in range(T):
            fx, fy = (x+.5)/cell - .5, (y+.5)/cell - .5
            x0, y0 = math.floor(fx), math.floor(fy); tx, ty = fx-x0, fy-y0
            tx, ty = tx*tx*(3-2*tx), ty*ty*(3-2*ty)
            g = lambda i, j: lat[j % n][i % n]
            out[y, x] = ((g(x0, y0)*(1-tx) + g(x0+1, y0)*tx)*(1-ty) + (g(x0, y0+1)*(1-tx) + g(x0+1, y0+1)*tx)*ty)*amp
    return out

def flower_px(c):
    """shared flower pattern, head centre at (0,0): petals lit top/left, shade right, gold eye, G4 stem with G2 / G4 leaves, G6 base."""
    eye = A_ORG if c == GD0 else GD0
    return [(0, -1, c), (-1, 0, c), (1, 0, shade(c, .78)), (0, 0, eye), (0, 1, G4), (0, 2, G4), (-1, 2, G2), (1, 3, G4), (0, 3, G5), (0, 4, G6)]
def clover_px():
    """shared trefoil: three 2x2 leaves, upper-left px G1 -> lower-right px G4, G5 stem, G6 base."""
    out = []
    for ox, oy in ((0, 0), (2, 0), (1, 2)):
        for dx, dy, c in ((0, 0, G1), (1, 0, G2), (0, 1, G3), (1, 1, G4)): out.append((ox+dx, oy+dy, c))
    return out + [(2, 4, G5), (2, 5, G6)]
def tuft(a, x, y, h, dark, mid, light):
    for i in range(h):
        px(a, x, y-i, light if i == h-1 else mid)
    px(a, x, y, dark)

# ------------------------------------------------------------------ flat terrain textures
def sand_tile(v):
    r = random.Random(100+v); a = fill(S1); pn = periodic_noise(100+v, 4)
    for y in range(T):
        for x in range(T):
            if pn[y, x] > .62: px(a, x, y, S0)
            elif pn[y, x] < -.7: px(a, x, y, S2)
            q = r.random()
            if q < .06: px(a, x, y, S0)
            elif q < .12: px(a, x, y, S2)
            elif q < .135: px(a, x, y, S3)
    for _ in range(4 if v == 4 else 1):                        # ripple marks (wrapped)
        x, y, l = r.randrange(T), r.randrange(T), r.randrange(3, 6)
        hline(a, x, y, l, S2); hline(a, x+1, y-1, l-1, S0)
    if v == 5:                                                    # pebbles
        for _ in range(3):
            x, y = r.randrange(T), r.randrange(T)
            px(a, x, y, S4); px(a, x+1, y, S3); px(a, x, y-1, S0)
    return a

def wet_sand_tile(v):
    r = random.Random(150+v); a = fill(S2); pn = periodic_noise(150+v, 4)
    for y in range(T):
        for x in range(T):
            if pn[y, x] > .6: px(a, x, y, S1)
            elif pn[y, x] < -.6: px(a, x, y, S3)
            q = r.random()
            if q < .08: px(a, x, y, S3)
            elif q < .13: px(a, x, y, S1)
            elif q < .145: px(a, x, y, S4)
    for _ in range(2):
        x, y, l = r.randrange(T), r.randrange(T), r.randrange(3, 5); hline(a, x, y, l, S3); hline(a, x+1, y-1, l-1, S1)
    return a

def dune_tile(v):
    """shaded dune flank: diagonal ripple bands (period 8 -> tileable) over a darker sand"""
    r = random.Random(170+v); a = fill(S3); pn = periodic_noise(170+v, 4)
    for y in range(T):
        for x in range(T):
            band = ((x + 2*y + int(pn[y, x]*2.2)) % 8)
            if band in (0, 1): px(a, x, y, S4)
            elif band == 4: px(a, x, y, S2)
            q = r.random()
            if q < .05: px(a, x, y, S5)
            elif q < .09: px(a, x, y, S2)
    return a

def grass_tile(v):
    """style spec (value hierarchy): the ground plane sits ONE ramp step darker than object foliage (base G4, not G3), so trees / crops /
    shrubs (G1-G5 body) read against it, like the concept art (ground L~.2, canopy L~.3-.4)"""
    r = random.Random(200+v); a = fill(G4); pn = periodic_noise(200+v, 8)
    for y in range(T):
        for x in range(T):
            if pn[y, x] > .3: px(a, x, y, G3)
            elif pn[y, x] < -.3: px(a, x, y, G5)
            q = r.random()
            if q < .14: px(a, x, y, G5)
            elif q < .26: px(a, x, y, G3)
            elif q < .30: px(a, x, y, G2)
            elif q < .34: px(a, x, y, G6)
    for _ in range(4):
        tuft(a, r.randrange(T), r.randrange(T), 3, G7, G5, G2)
    if v in (4, 5):                                               # flowers: same pixel pattern as the decor flowers
        for col in ((A_PINK, GD0, A_WHITE) if v == 4 else (A_BLUE, A_ORG, GD0)):
            x, y = r.randrange(1, 15), r.randrange(2, 12)
            for dx, dy, c in flower_px(col): px(a, x+dx, y+dy, c)
    if v in (6, 7):                                               # clover patches: same trefoil as the decor clover
        for _ in range(3):
            x, y = r.randrange(T), r.randrange(T-6)
            for dx, dy, c in clover_px(): px(a, x+dx, y+dy, c)
    return a

def dirt_tile(v):
    r = random.Random(400+v); a = fill(E2); pn = periodic_noise(400+v, 8)
    for y in range(T):
        for x in range(T):
            if pn[y, x] > .3: px(a, x, y, E1)
            elif pn[y, x] < -.3: px(a, x, y, E3)
            q = r.random()
            if q < .11: px(a, x, y, E1)
            elif q < .22: px(a, x, y, E3)
            elif q < .235: px(a, x, y, E0)
            elif q < .245: px(a, x, y, ST1)
    return a

def farm_tile(wet, furrow, v):
    r = random.Random(500 + v + (10 if wet else 0) + (20 if furrow else 0))
    base, ridge, groove, spot = (E4, E3, E5, E6) if wet else (E3, E2, E4, E5)
    a = fill(base)
    for y in range(T):
        for x in range(T):
            if furrow:
                m = x % 4
                px(a, x, y, ridge if m == 1 else base if m == 2 else groove if m == 0 else base)
                if m == 1 and r.random() < .25: px(a, x, y, E1 if not wet else E2)
            q = r.random()
            if q < .08: px(a, x, y, spot)
            elif q < .12: px(a, x, y, ridge)
    return a

def water_frames(v):
    """2 animation frames of a water tile; ripple rows slide 3px + glints move (wraps -> tileable)"""
    r = random.Random(300+v)
    ripples = [(r.randrange(T), r.randrange(T), r.randrange(3, 7), W4 if i % 3 else W3) for i in range(8)]
    darks = [(r.randrange(T), r.randrange(T), r.randrange(3, 6)) for _ in range(5)]
    sky = [(r.randrange(T), r.randrange(T)) for _ in range(3)]
    glints = [[(r.randrange(T), r.randrange(T)) for _ in range(1 if v else 0)] + ([(r.randrange(T), r.randrange(T))] if r.random() < .6 else []) for _ in range(2)]
    pn = periodic_noise(300+v, 8)
    out = []
    for f in range(2):
        a = fill(W5)
        for x, y, l, c in ripples: hline(a, x+3*f, y+f, l, c)
        for x, y, l in darks: hline(a, x-2*f, y, l, W6)
        for x, y in sky: px(a, x+2*f, y, W2)
        for x, y in glints[f]: px(a, x, y, GL0)
        out.append(a)
    return out

# ------------------------------------------------------------------ corner-wang transitions
NOISE0 = periodic_noise(7, 4, 0.17)           # shared by every transition tile -> borders line up

def hi_mask(bits, variant):
    """bool mask (T+4 x T+4, 2px margin) True = 'hi' terrain.  bits: NW=1 NE=2 SE=4 SW=8"""
    nw, ne, se, sw = bits & 1, (bits >> 1) & 1, (bits >> 2) & 1, (bits >> 3) & 1
    nv = periodic_noise(900+variant, 2, 0.10)
    m = np.zeros((T+4, T+4), bool)
    for yy in range(-2, T+2):
        for xx in range(-2, T+2):
            u = min(1, max(0, (xx+.5)/T)); v = min(1, max(0, (yy+.5)/T))
            f = (1-v)*((1-u)*nw + u*ne) + v*((1-u)*sw + u*se)
            n = NOISE0[yy % T, xx % T]
            if variant and 0 <= xx < T and 0 <= yy < T:
                n += nv[yy, xx]*(math.sin(math.pi*u)*math.sin(math.pi*v))**2
            m[yy+2, xx+2] = f + n > .5
    return m

def rings(m):
    """ring index (1 or 2) of each pixel measured to the nearest pixel of the other class, 4-neighbourhood."""
    h, w = m.shape; r1 = np.zeros_like(m); r2 = np.zeros_like(m)
    other = ~m
    def nb(mask):
        o = np.zeros_like(mask)
        o[1:, :] |= mask[:-1, :]; o[:-1, :] |= mask[1:, :]; o[:, 1:] |= mask[:, :-1]; o[:, :-1] |= mask[:, 1:]
        return o
    # for hi pixels: neighbours that are lo
    hi_r1 = m & nb(~m); hi_r2 = m & ~hi_r1 & nb(hi_r1)
    lo_r1 = ~m & nb(m); lo_r2 = ~m & ~lo_r1 & nb(lo_r1)
    return hi_r1, hi_r2, lo_r1, lo_r2

# per pair: (lo, hi, edge style fn(kind, ring, x, y) -> colour|None)
def par(x, y): return (x+y) % 2 == 0
def st_sand_grass(side, ring, x, y):
    if side == 'hi': return G6 if ring == 1 else (G4 if par(x, y) else None)
    return S3 if ring == 1 else (S2 if par(x, y) else None)
def st_grass_water(side, ring, x, y):
    if side == 'hi': return E3 if ring == 1 else (G6 if ring == 2 else None)
    return W6 if ring == 1 else (W5 if par(x, y) else None)
def st_sand_water(side, ring, x, y):
    if side == 'hi': return S4 if ring == 1 else S3
    if ring == 1: return W1 if par(x, y) else W2
    return W3 if par(x, y) else None
def st_sand_dune(side, ring, x, y):
    if side == 'hi': return S4 if ring == 1 else (S3 if par(x, y) else None)
    return S0 if ring == 1 else None
def st_path(side, ring, x, y):
    if side == 'hi': return E4 if ring == 1 else (E3 if par(x, y) else None)
    return None
def st_grass_dirt(side, ring, x, y):
    if side == 'hi': return E3 if ring == 1 else None
    return G6 if ring == 1 else (G4 if par(x, y) else None)
def st_sand_dirt(side, ring, x, y):
    if side == 'hi': return E3 if ring == 1 else None
    return S3 if ring == 1 else (S2 if par(x, y) else None)

TERRAIN_ID = dict(sand=1, grass=2, water=3, dune=4)
PAIRS = [  # name, lo, hi, style, variants, animated
    ('sand_grass', 'sand', 'grass', st_sand_grass, 2, False),
    ('grass_water', 'water', 'grass', st_grass_water, 1, True),
    ('sand_water', 'water', 'sand', st_sand_water, 1, True),
    ('sand_dune', 'sand', 'dune', st_sand_dune, 1, False),
]
PATH_PAIR = ('path_edge', None, 'dirt', st_path, 1, False)   # alpha overlay: dirt over anything
FLAT = {}      # terrain -> list of arrays (water handled separately)
WATER = []     # [variant][frame]
def build_flats():
    FLAT['sand'] = [sand_tile(v) for v in range(6)]
    FLAT['wet_sand'] = [wet_sand_tile(v) for v in range(3)]
    FLAT['dune'] = [dune_tile(v) for v in range(4)]
    FLAT['grass'] = [grass_tile(v) for v in range(8)]
    FLAT['dirt'] = [dirt_tile(v) for v in range(4)]
    for v in range(2): WATER.append(water_frames(v))

def tex(name, v, frame=0):
    if name == 'water': return WATER[v % 2][frame]
    if name == 'grass': return FLAT['grass'][v % 4]
    return FLAT[name][v % len(FLAT[name])]

MASKS = {}    # (pair, bits, variant) -> bool mask (T x T), for seam test
def transition_tile(pair, bits, variant, frame=0):
    name, lo, hi, style, nvar, anim = pair
    m = hi_mask(bits, variant); h1, h2, l1, l2 = rings(m)
    A_lo = tex(lo, variant, frame) if lo else None
    A_hi = tex('dirt' if hi == 'dirt' else hi, variant, frame)
    out = np.zeros((T, T, 4), np.uint8)
    for y in range(T):
        for x in range(T):
            ix, iy = x+2, y+2
            if m[iy, ix]:
                c = tuple(A_hi[y, x, :3]); ring = 1 if h1[iy, ix] else 2 if h2[iy, ix] else 0
                if ring:
                    e = style('hi', ring, x, y)
                    if e is not None: c = e
            elif A_lo is None:
                continue
            else:
                c = tuple(A_lo[y, x, :3]); ring = 1 if l1[iy, ix] else 2 if l2[iy, ix] else 0
                if ring:
                    e = style('lo', ring, x, y)
                    if e is not None: c = e
            out[y, x, :3] = c; out[y, x, 3] = 255
    MASKS[(name, bits, variant)] = m[2:-2, 2:-2].copy()
    return out

# ------------------------------------------------------------------ farmland edge pieces (alpha overlay on grass)
FARM_PIECES = ['c', 'n', 'ne', 'e', 'se', 's', 'sw', 'w', 'nw', 'in_ne', 'in_se', 'in_sw', 'in_nw']
def farm_piece(kind, wet):
    base = farm_tile(wet, False, 1)
    m = np.ones((T, T), bool); M = 2
    sides = {'n': 'N', 'ne': 'NE', 'e': 'E', 'se': 'SE', 's': 'S', 'sw': 'SW', 'w': 'W', 'nw': 'NW'}.get(kind, '')
    if 'N' in sides: m[:M, :] = False
    if 'S' in sides: m[T-M:, :] = False
    if 'W' in sides: m[:, :M] = False
    if 'E' in sides: m[:, T-M:] = False
    if len(sides) == 2:
        yy = M if 'N' in sides else T-1-M; xx = M if 'W' in sides else T-1-M
        m[yy, xx] = False
    if kind.startswith('in_'):
        d = kind[3:]
        ys = slice(0, M+1) if 'n' in d else slice(T-M-1, T); xs = slice(0, M+1) if 'w' in d else slice(T-M-1, T)
        m[ys, xs] = False
    out = np.zeros((T, T, 4), np.uint8); rim = E6 if not wet else E7      # overlay rim: dark role colours (E7 lum>=42 after the dusk grade)
    pad = np.pad(m, 1, constant_values=True)
    for y in range(T):
        for x in range(T):
            if not m[y, x]: continue
            c = tuple(base[y, x, :3])
            edge = not (pad[y, x+1] and pad[y+2, x+1] and pad[y+1, x] and pad[y+1, x+2])
            if edge: c = rim
            out[y, x, :3] = c; out[y, x, 3] = 255
    return out

# ------------------------------------------------------------------ decor sprites (16x16, alpha)
def newspr(): return Image.new('RGBA', (T, T), (0, 0, 0, 0))
def selout(img):
    p = img.load(); w, h = img.size; o = img.copy(); po = o.load()
    for y in range(h):
        for x in range(w):
            if p[x, y][3]: continue
            best = None
            for dx, dy in ((0, 1), (1, 0), (-1, 0), (0, -1)):
                nx, ny = x+dx, y+dy
                if 0 <= nx < w and 0 <= ny < h and p[nx, ny][3]:
                    c = p[nx, ny][:3]
                    if best is None or lum(c) < lum(best): best = c
            if best: po[x, y] = shade(best, .42) + (255,)
    return o
def shadow(img, dx=2, dy=1):
    """palette-colour ground shadow at alpha 96 (the only semi transparent pixels in the atlas)"""
    p = img.load(); w, h = img.size; o = img.copy(); po = o.load()
    for y in range(h):
        for x in range(w):
            if p[x, y][3] == 255:
                for k in range(1, dx+1):
                    sx, sy = x+k, y+(dy if k > 1 else 0)
                    if 0 <= sx < w and 0 <= sy < h and p[sx, sy][3] == 0 and po[sx, sy][3] == 0 and y >= h//2 - 3:
                        po[sx, sy] = E7 + (96,)
    return o
def arr(img): return np.array(img.convert('RGBA'))

def rock(w, h, seed):
    im = newspr(); d = ImageDraw.Draw(im); r = random.Random(seed)
    x0, y0 = (T-w)//2, T-3-h
    lt, md, dk, cr = (E1, E2, E3, E5) if seed % 2 else (ST1, ST2, ST3, E4)     # red-brown vs grey-brown stones
    d.rounded_rectangle((x0, y0, x0+w-1, y0+h-1), max(2, h//3), fill=md)
    d.rounded_rectangle((x0+1, y0+1, x0+int(w*.6), y0+int(h*.45)), max(1, h//4), fill=lt)
    d.rectangle((x0+1, y0+int(h*.7), x0+w-2, y0+h-1), fill=dk)
    if w > 8: d.line([(x0+int(w*.62), y0+2), (x0+int(w*.5), y0+int(h*.55))], fill=cr)
    for _ in range(max(1, w//5)): d.point((x0+r.randrange(1, max(2, w-2)), y0+r.randrange(1, max(2, h-2))), fill=dk)
    return arr(CK.finish_object(im, 'small', dx=2))        # style spec: role outline + cast shadow, same as every standing sprite
def pebbles(seed):
    im = newspr(); d = ImageDraw.Draw(im); r = random.Random(seed)
    for _ in range(3):
        x, y = r.randrange(2, 12), r.randrange(4, 12)
        d.rectangle((x, y, x+1, y), fill=E1); d.point((x, y), fill=E0); d.point((x+1, y+1), fill=E3)
    return arr(CK.finish_object(im, 'small', dx=1, reach=4))
def cactus_small(kind):
    im = newspr(); d = ImageDraw.Draw(im)
    if kind == 0:
        d.rounded_rectangle((5, 5, 9, 12), 2, fill=G3); d.line([(6, 6), (6, 11)], fill=G2); d.line([(8, 7), (8, 11)], fill=G4); d.line([(9, 7), (9, 11)], fill=G5)
        d.point((6, 6), fill=G1); d.point((7, 4), fill=GD0)
    elif kind == 1:
        d.rounded_rectangle((6, 3, 9, 12), 1, fill=G3); d.line([(7, 4), (7, 11)], fill=G2); d.line([(8, 5), (8, 11)], fill=G4); d.line([(9, 5), (9, 11)], fill=G5)
        d.rectangle((3, 7, 6, 8), fill=G3); d.rectangle((3, 5, 4, 8), fill=G3); d.line([(3, 5), (3, 7)], fill=G2); d.point((3, 5), fill=G1)
        d.rectangle((9, 9, 11, 10), fill=G4); d.rectangle((11, 7, 11, 10), fill=G5); d.point((9, 9), fill=G3)
    else:
        for cx, hh_ in ((4, 6), (8, 9), (11, 5)):
            d.rounded_rectangle((cx-1, 12-hh_, cx+1, 12), 1, fill=G3); d.line([(cx-1, 13-hh_), (cx-1, 11)], fill=G2); d.line([(cx+1, 13-hh_), (cx+1, 11)], fill=G5)
            d.point((cx-1, 13-hh_), fill=G1)
            d.point((cx, 11-hh_), fill=A_PINK if cx == 8 else G2)
    return arr(CK.finish_plant(im, shadow='small'))
def cactus_tall():
    im = Image.new('RGBA', (T, 2*T), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rounded_rectangle((5, 4, 10, 29), 2, fill=G3); d.line([(6, 6), (6, 28)], fill=G2); d.line([(8, 6), (8, 28)], fill=G4); d.line([(10, 8), (10, 28)], fill=G5)
    d.point((6, 6), fill=G1); d.line([(6, 7), (6, 9)], fill=G1)
    d.rectangle((1, 14, 5, 16), fill=G3); d.rectangle((1, 9, 3, 16), fill=G3); d.line([(1, 10), (1, 15)], fill=G2); d.point((1, 9), fill=G1); d.line([(3, 10), (3, 16)], fill=G4)
    d.rectangle((10, 19, 14, 21), fill=G4); d.rectangle((13, 13, 14, 21), fill=G4); d.line([(13, 14), (13, 20)], fill=G3); d.line([(14, 14), (14, 21)], fill=G5)
    for y in (8, 14, 20, 25): d.point((8, y), fill=G2)
    d.point((8, 3), fill=A_PINK)
    o = CK.finish_plant(im, shadow='small')
    a = arr(o); return a[:T], a[T:]
def dry_tuft(kind):
    """dead grass: straw ramp S3 lit / S4 / S5 / S6 shade (left-leaning blades lit, right-leaning shade), same outline + shadow as every plant"""
    S = (S0, S1, S2, S3, S4, S5, S6); cv = CK.Canvas(T, T)
    tips = [(3, 5), (7, 3), (12, 6)], [(2, 7), (6, 4), (9, 3), (13, 6)], [(4, 4), (8, 6), (12, 4)], [(3, 6), (7, 4), (10, 7), (13, 4)]
    for i, (tx, ty) in enumerate(tips[kind]):
        base_x = 5 + i*(6 / max(1, len(tips[kind])-1))
        n = 12 - ty
        for k in range(n+1):
            t = k/n
            x = base_x + (tx-base_x)*t**1.3; y = 12 - k
            lit = tx < base_x - 1; shd = tx > base_x + 1
            c = (S[3] if lit else S[5] if shd else S[4]) if t > .35 else (S[5] if lit else S[6] if shd else S[5])
            if k == n and lit: c = S[2]
            cv.px(x, y, c)
    return arr(CK.finish_plant(cv, shadow='small', spark=False))
def flower(kind):
    im = newspr()
    blooms = [(A_PINK,), (GD0,), (A_WHITE,), (A_BLUE,), (A_ORG,), (A_PINK, GD0, A_WHITE)][kind]
    spots = [(8, 6)] if len(blooms) == 1 else [(4, 8), (8, 5), (12, 8)]
    for (x, y), c in zip(spots, (blooms*3)[:len(spots)]):
        for dx, dy, col in flower_px(c): im.putpixel((x+dx, y+dy), col + (255,))
    return arr(CK.shadow_small(im, reach=1))
def clover(kind):
    im = newspr()
    for x, y in ((3, 4), (9, 3), (6, 9)) if kind == 0 else ((7, 3), (2, 8), (10, 8)):
        for dx, dy, c in clover_px(): im.putpixel((x+dx, y+dy), c + (255,))
    return arr(CK.shadow_small(im, reach=1))
def shrub(kind):
    """3-4 overlapping leaf lumps, each with the full ramp G5 > G4 > G3 > G2 > G1 shifted to the upper-left; outline + shadow from the plant spec"""
    cv = CK.Canvas(T, T); r = random.Random(60+kind)
    lobes = [[(8, 9, 5.2, 4.4), (12, 10, 3.2, 3.0), (4, 11, 3.2, 2.8)],
             [(8, 8.5, 5.4, 4.6), (4, 11, 3.2, 2.8), (12, 11, 3.2, 2.8)],
             [(5, 10, 3.8, 3.2), (11, 10, 4.2, 3.4), (8, 8, 4.2, 3.4)]][kind]
    for (cx, cy, rx, ry) in sorted(lobes, key=lambda l: l[1]):
        cv.disc(cx, cy, rx, ry, G5); cv.disc(cx-.3, cy-.4, rx*.94, ry*.84, G4); cv.disc(cx-.8, cy-.9, rx*.8, ry*.68, G3)
        cv.disc(cx-1.3, cy-1.5, rx*.5, ry*.42, G2); cv.px(cx-2, cy-2, G1)
    for _ in range(5):                                            # leaf-gap marks on the shade side
        x, y = r.randrange(7, 13), r.randrange(9, 13)
        if cv.opaque(x, y): cv.px(x, y, G6)
    if kind == 1:                                                 # blossoms: lit px + shade px
        for x, y in ((9, 7), (6, 10), (11, 10)):
            cv.px(x, y, A_PINK); cv.px(x+1, y+1, K['accent3'] if False else CK.K['roof1'])
    return arr(CK.finish_plant(cv, shadow='small'))
def fence(kind):
    im = newspr(); d = ImageDraw.Draw(im)
    if kind == 'h':
        d.rectangle((0, 6, 15, 7), fill=E1); d.line([(0, 8), (15, 8)], fill=E3)
        d.rectangle((0, 11, 15, 12), fill=E1); d.line([(0, 13), (15, 13)], fill=E3)
        d.line([(0, 5), (15, 5)], fill=E5); d.line([(0, 14), (15, 14)], fill=E5)
    elif kind == 'v':
        d.rectangle((7, 0, 8, 15), fill=E1); d.line([(9, 0), (9, 15)], fill=E3); d.line([(6, 0), (6, 15)], fill=E5)
    if kind in ('h', 'post'):
        d.rectangle((6, 3, 9, 14), fill=E2); d.line([(6, 3), (6, 14)], fill=E1); d.line([(9, 3), (9, 14)], fill=E3)
        d.line([(6, 3), (9, 3)], fill=E0)
        d.line([(5, 2), (10, 2)], fill=E5); d.line([(5, 3), (5, 15)], fill=E5); d.line([(10, 3), (10, 15)], fill=E5)
    return arr(CK.shadow_small(im, dx=2, reach=16))         # fences cast the same alpha-96 shadow

# ------------------------------------------------------------------ atlas assembly
TILES = []      # list of dict(name, type, arr, props, prob)
IDX = {}
def add(name, ttype, a, **props):
    IDX[name] = len(TILES)
    TILES.append(dict(name=name, type=ttype, arr=a, props=props))
    return IDX[name]
def row_pad():
    while len(TILES) % 16: TILES.append(None)

WANG = []       # (tile id, wangid list)  -> wangset 'terrain'
WANG_PATH = []  # wangset 'path' (alpha overlay)
def wangid(c_nw, c_ne, c_se, c_sw): return [0, c_ne, 0, c_se, 0, c_sw, 0, c_nw]
ANIM = {}       # tile id -> [(tileid, ms)]
ROWS = []       # description for md

def build_atlas():
    build_flats()
    # row 0: sand / wet sand / dune
    for v in range(6): add('sand_%d' % v, 'sand', FLAT['sand'][v], terrain='sand')
    for v in range(3): add('wet_sand_%d' % v, 'wet_sand', FLAT['wet_sand'][v], terrain='sand')
    for v in range(4): add('dune_%d' % v, 'dune', FLAT['dune'][v], terrain='dune')
    row_pad()
    # row 1: grass / dirt path / dry farm
    for v in range(4): add('grass_%d' % v, 'grass', FLAT['grass'][v], terrain='grass')
    for v in range(2): add('grass_flower_%d' % v, 'grass', FLAT['grass'][4+v], terrain='grass')
    for v in range(2): add('grass_clover_%d' % v, 'grass', FLAT['grass'][6+v], terrain='grass')
    for v in range(4): add('path_%d' % v, 'path', FLAT['dirt'][v], terrain='dirt')
    add('farm_dry_0', 'farm_dry', farm_tile(False, False, 0), soil='dry')
    add('farm_dry_1', 'farm_dry', farm_tile(False, False, 1), soil='dry')
    add('farm_dry_furrow_0', 'farm_dry', farm_tile(False, True, 0), soil='dry', furrow=True)
    add('farm_dry_furrow_1', 'farm_dry', farm_tile(False, True, 1), soil='dry', furrow=True)
    # row 2: wet farm / water frames
    add('farm_wet_0', 'farm_wet', farm_tile(True, False, 0), soil='wet')
    add('farm_wet_1', 'farm_wet', farm_tile(True, False, 1), soil='wet')
    add('farm_wet_furrow_0', 'farm_wet', farm_tile(True, True, 0), soil='wet', furrow=True)
    add('farm_wet_furrow_1', 'farm_wet', farm_tile(True, True, 1), soil='wet', furrow=True)
    for v in range(2):
        a = add('water_%d_f0' % v, 'water', WATER[v][0], terrain='water', solid=True, anim='frame0')
        b = add('water_%d_f1' % v, 'water', WATER[v][1], terrain='water', solid=True, anim='frame1')
        ANIM[a] = [(a, 450), (b, 450)]
    row_pad()
    # transitions: one row per (pair, variant, frame); column index = bits (NW=1,NE=2,SE=4,SW=8)
    for pair in PAIRS:
        name, lo, hi, style, nvar, animated = pair
        for variant in range(nvar):
            for frame in range(2 if animated else 1):
                for bits in range(16):
                    if bits in (0, 15):
                        TILES.append(None); continue
                    a = transition_tile(pair, bits, variant, frame)
                    tn = '%s_%d%s_%02d' % (name, variant, 'f%d' % frame if animated else '', bits)
                    cl = [TERRAIN_ID[hi] if bits & b else TERRAIN_ID[lo] for b in (1, 2, 4, 8)]
                    kw = dict(corners='%d,%d,%d,%d' % tuple(cl), bits=bits, pair=name)
                    if 'water' in (lo, hi): kw['water_corners'] = sum(1 for c in cl if c == 3); kw['solid'] = False
                    if animated: kw['anim'] = 'frame%d' % frame
                    t = add(tn, 'trans_' + name, a, **kw)
                    if frame == 0 and variant < nvar:
                        WANG.append((t, wangid(*cl)))
                    if animated and frame == 1: ANIM[t-0] = None
    # path overlay row (alpha): corner 1 = dirt, 0 = empty
    for bits in range(16):
        if bits in (0, 15):
            TILES.append(None); continue
        a = transition_tile(PATH_PAIR, bits, 0)
        cl = [1 if bits & b else 0 for b in (1, 2, 4, 8)]
        t = add('path_edge_%02d' % bits, 'trans_path_edge', a, corners='%d,%d,%d,%d' % tuple(cl), bits=bits, overlay=True)
        WANG_PATH.append((t, wangid(*cl)))
    # animation for transitions: frame0 tile -> frame1 tile (same bits)
    for pair in PAIRS:
        name, lo, hi, style, nvar, animated = pair
        if not animated: continue
        for variant in range(nvar):
            for bits in range(1, 15):
                f0 = IDX['%s_%d%s_%02d' % (name, variant, 'f0', bits)]; f1 = IDX['%s_%d%s_%02d' % (name, variant, 'f1', bits)]
                ANIM[f0] = [(f0, 450), (f1, 450)]
    for k in [k for k, v in ANIM.items() if v is None]: del ANIM[k]
    # flat wang tiles
    for t in TILES:
        if t and t['type'] == 'path':
            WANG_PATH.append((IDX[t['name']], wangid(1, 1, 1, 1)))
        elif t and 'terrain' in t['props'] and t['type'] in ('sand', 'grass', 'water', 'dune'):
            tid = TERRAIN_ID[t['props']['terrain']]
            if t['type'] == 'water' and t['props'].get('anim') != 'frame0': continue
            WANG.append((IDX[t['name']], wangid(tid, tid, tid, tid)))
    # farm edges
    for wet in (False, True):
        for k in FARM_PIECES:
            add('farm_%s_edge_%s' % ('wet' if wet else 'dry', k), 'farm_edge', farm_piece(k, wet), soil='wet' if wet else 'dry', piece=k)
        row_pad()
    # decor
    decor = []
    for i, (w, h) in enumerate(((12, 9), (9, 7), (7, 5), (14, 10), (5, 4))): decor.append(('rock_%d' % i, rock(w, h, i+1)))
    for i in range(4): decor.append(('pebbles_%d' % i, pebbles(10+i)))
    for i in range(3): decor.append(('cactus_%d' % i, cactus_small(i)))
    top, bot = cactus_tall(); decor += [('cactus_tall_top', top), ('cactus_tall_bottom', bot)]
    for i in range(4): decor.append(('dry_tuft_%d' % i, dry_tuft(i)))
    for i, n in enumerate(('pink', 'yellow', 'white', 'blue', 'orange', 'mixed')): decor.append(('flower_%s' % n, flower(i)))
    for i in range(2): decor.append(('clover_%d' % i, clover(i)))
    for i in range(3): decor.append(('shrub_%d' % i, shrub(i)))
    decor += [('fence_h', fence('h')), ('fence_v', fence('v')), ('fence_post', fence('post'))]
    for n, a in decor: add(n, 'decor', a, layer='decor')
    row_pad()

def atlas_image(rows=16):
    im = Image.new('RGBA', (16*T, rows*T), (0, 0, 0, 0))
    for i, t in enumerate(TILES):
        if t: im.paste(Image.fromarray(t['arr'], 'RGBA'), ((i % 16)*T, (i//16)*T))
    return im

# ------------------------------------------------------------------ tsx / json / md
def write_tsx(path, rows):
    names = {1: 'sand', 2: 'grass', 3: 'water', 4: 'dune'}
    colors = {1: '#f2c072', 2: '#6f8430', 3: '#274a70', 4: '#d4904a'}
    L = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<tileset version="1.10" tiledversion="1.11.2" name="oasis_terrain" tilewidth="16" tileheight="16" tilecount="%d" columns="16">' % (rows*16),
         ' <properties>',
         '  <property name="palette" value="oasis_palette_c (57 colours)"/>',
         '  <property name="note" value="Water-pair transition tiles have a baked 2-frame animation; water corners are opaque (no under-layer needed). decor tiles are alpha sprites: put them on an upper layer."/>',
         ' </properties>',
         ' <image source="oasis_terrain.png" width="%d" height="%d"/>' % (16*T, rows*T)]
    for i, t in enumerate(TILES):
        if not t: continue
        props = dict(t['props']); anim = ANIM.get(i)
        attrs = ' type="%s"' % t['type']
        body = []
        for k, v in props.items():
            if k == 'anim': continue
            tp = 'bool' if isinstance(v, bool) else 'int' if isinstance(v, int) else 'string'
            body.append('   <property name="%s"%s value="%s"/>' % (k, '' if tp == 'string' else ' type="%s"' % tp, str(v).lower() if tp == 'bool' else v))
        body.insert(0, '   <property name="name" value="%s"/>' % t['name'])
        prob = {'grass_flower': .25, 'grass_clover': .35, 'sand_4': .5, 'sand_5': .35}.get(t['name'].rsplit('_', 1)[0] if t['name'].startswith('grass_') else t['name'])
        pa = ' probability="%s"' % prob if prob else ''
        L.append(' <tile id="%d"%s%s>' % (i, attrs, pa))
        L.append('  <properties>'); L += body; L.append('  </properties>')
        if anim:
            L.append('  <animation>')
            for tid, ms in anim: L.append('   <frame tileid="%d" duration="%d"/>' % (tid, ms))
            L.append('  </animation>')
        L.append(' </tile>')
    L.append(' <wangsets>')
    L.append('  <wangset name="terrain" type="corner" tile="%d">' % IDX['grass_0'])
    for k, n in names.items(): L.append('   <wangcolor name="%s" color="%s" tile="%d" probability="1"/>' % (n, colors[k], {1: IDX['sand_0'], 2: IDX['grass_0'], 3: IDX['water_0_f0'], 4: IDX['dune_0']}[k]))
    for tid, w in sorted(WANG): L.append('   <wangtile tileid="%d" wangid="%s"/>' % (tid, ','.join(map(str, w))))
    L.append('  </wangset>')
    L.append('  <wangset name="path" type="corner" tile="%d">' % IDX['path_0'])
    L.append('   <wangcolor name="dirt" color="#8c532f" tile="%d" probability="1"/>' % IDX['path_0'])
    for tid, w in sorted(WANG_PATH): L.append('   <wangtile tileid="%d" wangid="%s"/>' % (tid, ','.join(map(str, w))))
    L.append('  </wangset>')
    L.append(' </wangsets>')
    L.append('</tileset>')
    open(path, 'w').write('\n'.join(L) + '\n')

def write_json_md(jpath, mpath, rows):
    d = dict(image='oasis_terrain.png', tile=16, columns=16, rows=rows,
             wang=dict(type='corner', note='wangid = [top,topright,right,bottomright,bottom,bottomleft,left,topleft]; only odd (corner) slots used. Row bits: NW=1 NE=2 SE=4 SW=8 = corner is the HI terrain of the pair.',
                       colors={'1': 'sand', '2': 'grass', '3': 'water', '4': 'dune'},
                       path_wangset='second corner wangset "path": 1 colour (dirt), 0 = empty; alpha overlay tiles path_edge_XX + path_0..3, draw on a layer above ground',
                       pairs={p[0]: dict(lo=p[1], hi=p[2], variants=p[4], animated=p[5]) for p in PAIRS},
                       legal_corner_sets=['sand+grass', 'grass+water', 'sand+water', 'sand+dune']),
             tiles={t['name']: dict(id=i, type=t['type'], **{k: v for k, v in t['props'].items()}) for i, t in enumerate(TILES) if t},
             animations={str(k): [dict(tileid=a, duration=b) for a, b in v] for k, v in ANIM.items()})
    json.dump(d, open(jpath, 'w'), indent=1, ensure_ascii=False)
    L = ['# oasis_terrain 图集说明（批1 地形）', '',
         '16px 瓦片，16 列 × %d 行（%dx%d px）。色板 oasis_palette_c（57 色）。每格含义、wangset 规则见下。' % (rows, 16*T, rows*T), '',
         '## 行布局（id = 行×16 + 列）', '',
         '| 行 | id 范围 | 内容 |', '|---|---|---|']
    def rng(prefix):
        ids = [IDX[n] for n in IDX if n.startswith(prefix)]
        return (min(ids), max(ids)) if ids else None
    L += ['| 0 | 0–5 | sand_0..5 干沙（4=波纹多，5=石子） |', '| 0 | 6–8 | wet_sand_0..2 湿沙 |', '| 0 | 9–12 | dune_0..3 沙丘背阴面（斜向条纹） |',
          '| 1 | 16–19 | grass_0..3 草 |', '| 1 | 20–21 | grass_flower_0..1 花草 |', '| 1 | 22–23 | grass_clover_0..1 三叶草 |',
          '| 1 | 24–27 | path_0..3 泥路（不透明整格，wangset "path" 的“全泥”格） |', '| 1 | 28–31 | farm_dry_0/1 + farm_dry_furrow_0/1 干耕地/犁沟 |',
          '| 2 | 32–35 | farm_wet_0/1 + farm_wet_furrow_0/1 湿耕地/犁沟 |', '| 2 | 36–39 | water_0_f0,water_0_f1,water_1_f0,water_1_f1 水 2 帧动画 ×2 变体 |']
    r = 3
    for p in PAIRS:
        for v in range(p[4]):
            for f in range(2 if p[5] else 1):
                L.append('| %d | %d–%d | %s v%d%s 过渡（列号 = bits，1..14；0/15 留空） |' % (r, r*16, r*16+15, p[0], v, ' 帧%d' % f if p[5] else '')); r += 1
    L.append('| %d | %d–%d | path_edge_01..14：泥路 alpha 叠加过渡（wangset "path"，盖在沙/草上，列号 = bits） |' % (r, r*16, r*16+15)); r += 1
    L.append('| %d | %d–%d | farm_dry_edge_*（13 件：c n ne e se s sw w nw + 内角 in_ne in_se in_sw in_nw），alpha 叠加层 |' % (r, r*16, r*16+15)); r += 1
    L.append('| %d | %d–%d | farm_wet_edge_*（同上，湿土） |' % (r, r*16, r*16+15)); r += 1
    L.append('| %d–%d | %d–%d | decor：rock_0..4、pebbles_0..3、cactus_0..2、cactus_tall_top/bottom（2 格叠放）、dry_tuft_0..3、flower_*×6、clover_0..1、shrub_0..2、fence_h/v/post（均为 alpha 精灵，放上层） |' % (r, r+1, r*16, r*16+31))
    L += ['', '## Wangset “terrain”（Tiled corner 类型）', '',
          '- 颜色：1 sand、2 grass、3 water、4 dune（沙丘背阴面）。泥路不在这个 wangset 里（见下方 “path”）。',
          '- 一格 = 4 个角，每个角是 2 种地形之一；合法组合（只提供这些，其余 Tiled 会选最接近）：**sand+grass、grass+water、sand+water、sand+dune**。',
          '- 不允许一格出现 3 种地形（例如沙+草+水）；铺图时让“水—沙”“水—草”之间留一圈过渡，沙丘与草/水之间隔一圈沙，泥路用独立叠加层，不受此限制（但不要铺到水/沙丘面上）。',
          '- 泥路 wangset “path”：单颜色 dirt（corner=1 泥，0 空）。path_edge_XX 是 alpha 叠加件，必须放在 ground 之上的独立层，盖在沙/草任意组合上，所以路可以自由跨过沙草边界。',
          '- 过渡行里 bits：NW=1 NE=2 SE=4 SW=8，置位 = 该角是 pair 里的“上层”地形（hi：草盖沙、草盖水、沙盖水、沙丘盖沙、泥盖草/沙）。例如 grass_water_0f0_03 = 北侧两角是草、南侧两角是水（北岸线）。',
          '- 内角/外角：单角（bits=1,2,4,8）= 水塘的内凹角或草地的外凸角，三角（7,11,13,14）反之；对角（5,10）为鞍形。岸线靠 noise 偏移 + 同 pair 共用的 NOISE0，相邻瓦片边缘路径衔接。',
          '- sand_grass 有 2 个变体行（长边不重复）。水相关过渡（grass_water、sand_water）带 2 帧动画（450ms/帧）：f0 行进 wangset，f1 行仅作为动画帧。',
          '- 水相关过渡的水面是不透明烘焙的，不需要垫水层；每格属性 water_corners 给出水角数（0–4），可用来推碰撞（≥1 即贴水，≥3 基本不可走）。water_* 平铺格带 solid=true。',
          '- 每格有 `type`（Tiled class）：sand / wet_sand / dune / grass / path / farm_dry / farm_wet / farm_edge / water / trans_<pair> / decor，及 `name` 属性。',
          '- 农田：farm_*_edge 是 alpha 叠加件，放在草地层之上；中心用 farm_dry/wet(_furrow)。湿土边件与干土边件各一套。',
          '- 半透明像素：仅 decor 的地面投影（调色板中最暗暖色，alpha 96）；其余全部 alpha 0/255。', '']
    open(mpath, 'w').write('\n'.join(L))

# ------------------------------------------------------------------ scene engine
def tile_img(i): return Image.fromarray(TILES[i]['arr'], 'RGBA')

WEIGHTS = dict(sand=[5, 5, 4, 4, 2, 1], dune=[3, 3, 3, 3], dirt=[4, 4, 3, 3], grass=['g0', 'g1', 'g2', 'g3', 'f0', 'f1', 'c0', 'c1'], water=[1, 1])
def pick_flat(t, tx, ty, wet=False):
    h = hh(tx, ty, 11)
    if t == 'S':
        if wet: return IDX['wet_sand_%d' % (h % 3)]
        w = WEIGHTS['sand']; k = h % sum(w); i = 0
        while k >= w[i]: k -= w[i]; i += 1
        return IDX['sand_%d' % i]
    if t == 'D': return IDX['dune_%d' % (h % 4)]
    if t == 'G':
        k = h % 100
        if k < 8: return IDX['grass_flower_%d' % (h % 2)]
        if k < 20: return IDX['grass_clover_%d' % (h % 2)]
        return IDX['grass_%d' % (h % 4)]
    if t == 'W': return IDX['water_%d_f0' % (h % 2)]
PAIRMAP = {frozenset(('S', 'G')): ('sand_grass', 'S', 'G'), frozenset(('G', 'W')): ('grass_water', 'W', 'G'),
           frozenset(('S', 'W')): ('sand_water', 'W', 'S'), frozenset(('S', 'D')): ('sand_dune', 'S', 'D')}
def corners(V, tx, ty): return V[ty][tx], V[ty][tx+1], V[ty+1][tx+1], V[ty+1][tx]
def trans_tile_id(V, tx, ty, frame=0):
    c = corners(V, tx, ty)
    s = frozenset(c)
    if len(s) == 1: return None
    name, lo, hi = PAIRMAP[s]
    bits = sum(b for b, k in zip((1, 2, 4, 8), c) if k == hi)
    var = hh(tx, ty, 3) % 2 if name == 'sand_grass' else 0
    pair = [p for p in PAIRS if p[0] == name][0]
    return IDX['%s_%d%s_%02d' % (name, var, 'f%d' % frame if pair[5] else '', bits)]

def fix_vertices(V, protect=None):
    """make every tile a legal (<=2 terrain, supported pair) corner set"""
    H, W = len(V), len(V[0])
    rules = [({'S', 'G', 'W'}, 'G', 'S'), ({'W', 'D'}, 'D', 'S'), ({'G', 'D'}, 'D', 'S')]
    for _ in range(60):
        bad = False
        for ty in range(H-1):
            for tx in range(W-1):
                s = set(corners(V, tx, ty))
                if len(s) == 1 or frozenset(s) in PAIRMAP: continue
                bad = True
                for cond, src, dst in rules:
                    if cond <= s:
                        for (vx, vy) in ((tx, ty), (tx+1, ty), (tx+1, ty+1), (tx, ty+1)):
                            if V[vy][vx] == src: V[vy][vx] = dst
                        break
                else:
                    for (vx, vy) in ((tx, ty), (tx+1, ty), (tx+1, ty+1), (tx, ty+1)):
                        if V[vy][vx] not in ('S', 'G'): V[vy][vx] = 'S'
        if not bad: return True
    return False

def compose(V, GW, GH, overlays=(), frame=0, wetcheck=False):
    """ground layer from vertex grid -> RGBA image GWxGH tiles"""
    im = Image.new('RGBA', (GW*T, GH*T), (0, 0, 0, 0)); ids = [[None]*GW for _ in range(GH)]
    for ty in range(GH):
        for tx in range(GW):
            c = corners(V, tx, ty)
            tid = trans_tile_id(V, tx, ty, frame)
            if tid is None:
                t = c[0]
                if t == 'W': tid = IDX['water_%d_f%d' % (hh(tx, ty, 11) % 2, frame)]
                else:
                    wet = False
                    if t == 'S' and wetcheck:
                        for dy in (-1, 0, 1):
                            for dx in (-1, 0, 1):
                                x2, y2 = tx+dx, ty+dy
                                if 0 <= x2 < GW and 0 <= y2 < GH and set(corners(V, x2, y2)) == {'S', 'W'} and hh(tx, ty, 5) % 10 < 7: wet = True
                    tid = pick_flat(t, tx, ty, wet)
            ids[ty][tx] = tid
            im.paste(tile_img(tid), (tx*T, ty*T))
    return im, ids

# ------------------------------------------------------------------ main
def main():
    os.makedirs(ARGS.tiles_out, exist_ok=True); os.makedirs(ARGS.preview_out, exist_ok=True)
    build_atlas()
    rows = math.ceil(len(TILES)/16)
    atlas = atlas_image(rows)
    atlas.save(os.path.join(ARGS.tiles_out, 'oasis_terrain.png'))
    write_tsx(os.path.join(ARGS.tiles_out, 'oasis_terrain.tsx'), rows)
    write_json_md(os.path.join(ARGS.tiles_out, 'oasis_terrain.json'), os.path.join(ARGS.tiles_out, 'oasis_terrain.md'), rows)
    print('atlas %dx%d, %d tiles used / %d cells, %d wang tiles, %d animated' % (atlas.width, atlas.height, sum(1 for t in TILES if t), rows*16, len(WANG), len(ANIM)))
    validate(atlas)
    seam_test()
    import terrain_preview_c as preview
    preview.run(sys.modules[__name__])

def validate(atlas):
    a = np.array(atlas); op = a[..., 3] > 0
    off = 0; semi = 0; cols = set()
    for y, x in zip(*np.nonzero(op)):
        c = tuple(int(v) for v in a[y, x, :3]); cols.add(c)
        if c not in PAL: off += 1
        if a[y, x, 3] not in (0, 255):
            semi += 1
            if a[y, x, 3] != 96: off += 1
    print('palette check: %d colours used of %d, off-palette px = %d, semi-alpha(96) px = %d' % (len(cols), len(PAL), off, semi))
    black = sum(1 for c in cols if lum(c) < 12)
    print('near-pure-black colours used:', black)

def seam_test():
    """for every pair and every compatible tile adjacency, compare the hi/lo mask on the shared border."""
    bad = tot = 0
    for pair in PAIRS:
        name, nvar = pair[0], pair[4]
        for va in range(nvar):
            for vb in range(nvar):
                for a in range(1, 15):
                    for b in range(1, 15):
                        # A east edge corners (NE=2, SE=4) == B west edge corners (NW=1, SW=8)
                        if ((a >> 1) & 1, (a >> 2) & 1) == (b & 1, (b >> 3) & 1):
                            ma, mb = MASKS[(name, a, va)], MASKS[(name, b, vb)]
                            tot += T; bad += int((ma[:, T-1] != mb[:, 0]).sum())
                        # A south edge corners (SW=8, SE=4) == B north edge (NW=1, NE=2)
                        if ((a >> 3) & 1, (a >> 2) & 1) == (b & 1, (b >> 1) & 1):
                            ma, mb = MASKS[(name, a, va)], MASKS[(name, b, vb)]
                            tot += T; bad += int((ma[T-1, :] != mb[0, :]).sum())
    print('seam test: %d border pixels compared, %d class mismatches (%.2f%%)' % (tot, bad, 100*bad/max(tot, 1)))
    # worst single border (max mismatching pixels out of 16) tells whether the shore can visibly step
    worst = 0
    for pair in PAIRS:
        name, nvar = pair[0], pair[4]
        for va in range(nvar):
            for vb in range(nvar):
                for a in range(1, 15):
                    for b in range(1, 15):
                        if ((a >> 1) & 1, (a >> 2) & 1) == (b & 1, (b >> 3) & 1):
                            worst = max(worst, int((MASKS[(name, a, va)][:, T-1] != MASKS[(name, b, vb)][:, 0]).sum()))
    print('seam test: worst single east/west border has %d/16 mismatching pixels' % worst)

if __name__ == '__main__':
    main()
