#!/usr/bin/env python3
"""Tropical retro terrain atlas: core/assets/collectathon/terrain/terrain.png (+ terrain.json name -> cell index).

16px cells, 16 columns.  Base sand / grass / path / flowers / rocks are RECOLOURED from tilesets/oasis_terrain.png
(recolor.terrain_sources); jungle, teal water, cliff, ruins, interiors, dock and the edge overlays are drawn here.
The cell indices are mirrored in core/.../island/TileArt.java (check_assets.py verifies the two agree).
Usage: python3 gen_terrain.py
"""
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kit                      # noqa: E402
import recolor                  # noqa: E402
from kit import Canvas, R, K, hh    # noqa: E402

T = 16
COLS = 16

# name -> index (row*16 + col).  KEEP IN SYNC WITH TileArt.java
LAYOUT = {}


def _row(r, names):
    for c, n in enumerate(names):
        if n: LAYOUT[n] = r * COLS + c


_row(0, ['sand0', 'sand1', 'sand2', 'sand3', 'sand_shell0', 'sand_shell1', 'sand_pebble', 'wet_sand0', 'wet_sand1', 'wet_sand2'])
_row(1, ['grass0', 'grass1', 'grass2', 'grass3', 'grass_flower0', 'grass_flower1', 'grass_clover',
         'plateau0', 'plateau1', 'plateau2', 'plateau3', 'path0', 'path1', 'path2', 'path3'])
_row(2, ['jungle0', 'jungle1', 'jungle2', 'jungle3', 'jungle_top0', 'jungle_top1', 'jungle_bottom0', 'jungle_bottom1', 'jungle_topbottom'])
_row(3, ['shallow_f0v0', 'shallow_f0v1', 'shallow_f1v0', 'shallow_f1v1', 'deep_f0v0', 'deep_f0v1', 'deep_f1v0', 'deep_f1v1',
         'reef0', 'reef1'])
_row(4, ['cliff_face0', 'cliff_face1', 'cliff_top0', 'cliff_top1', 'cliff_base0', 'cliff_base1', 'cliff_topbase',
         'anchor_f0', 'anchor_f1', 'rock0', 'rock1', 'rock_top'])
_row(5, ['floor0', 'floor1', 'floor_crack', 'wall_face0', 'wall_face1', 'wall_top', 'wood_floor0', 'wood_floor1',
         'house_wall_face', 'house_wall_top', 'cave_entrance', 'cave_floor0', 'cave_floor1', 'cave_gem', 'scorch0', 'scorch1'])
_row(6, ['deck0', 'deck1', 'deck_weed', 'dark_deck', 'hull0', 'hull1', 'hull_top', 'dock0', 'dock1', 'dock_post'])
_row(7, ['grass_edge_n', 'grass_edge_e', 'grass_edge_s', 'grass_edge_w', 'shore_n', 'shore_e', 'shore_s', 'shore_w'])
_row(8, ['d_shell', 'd_starfish', 'd_rock0', 'd_rock1', 'd_pebbles', 'd_flower0', 'd_flower1', 'd_flower2', 'd_flower3',
         'd_fern0', 'd_fern1', 'd_shrub', 'd_mushroom', 'd_crystal', 'd_seaweed', 'd_coral'])
ROWS = 9


def cv16():
    return Canvas(T, T)


def paste(cv, im):
    cv.im.alpha_composite(im.convert('RGBA'))


def noise_fill(cv, cols, seed, weights=None):
    """periodic (tileable) value noise over a ramp slice"""
    for y in range(T):
        for x in range(T):
            v = (math.sin((x + seed) * 2 * math.pi / 16 * 2) + math.sin((y * 2 + seed) * 2 * math.pi / 16)
                 + math.sin((x + y + seed * 3) * 2 * math.pi / 16 * 3) * .6) / 2.6
            v = v * .5 + .5 + ((hh(x, y, seed) & 0xff) / 255 - .5) * .35
            i = min(len(cols) - 1, max(0, int(v * len(cols))))
            cv.px(x, y, cols[i])


# ------------------------------------------------------------------------------------------- jungle
JG = R['jungle']


def leaf_blob(cv, cx, cy, r, seed, ramp=JG, lo=1, hi=5):
    kit.sphere(cv, cx, cy, r, r * .85, ramp, lo=lo, hi=hi, spec=False)
    for k in range(5):     # leaf tips
        a = (hh(seed, k) % 360) * math.pi / 180
        cv.px(cx + math.cos(a) * (r + .6), cy + math.sin(a) * (r * .85 + .6), ramp[lo + 1])
    cv.px(cx - r * .4, cy - r * .45, ramp[0])


def jungle(seed, top=False, bottom=False, grass=None):
    cv = cv16()
    base = grass or recolor_src['grass'][seed % 4]
    paste(cv, base)
    blobs = []
    # 3 rows of overlapping canopy blobs, tileable horizontally (blobs wrap at the edges)
    for j, yy in enumerate((3, 9, 15)):
        for i in range(3):
            x = (i * 6 + (hh(seed, j, i) % 4) + (j % 2) * 3) % 16
            blobs.append((x, yy + (hh(seed, i, j) % 3) - 1, 4 + (hh(i, j, seed) % 2)))
    for x, y, r in sorted(blobs, key=lambda b: b[1]):
        if top and y < 5: continue
        for dx in (-16, 0, 16):
            leaf_blob(cv, x + dx, y, r, seed + x)
    if top:      # rounded bumps against grass, lit tops
        for x in range(0, 16, 5):
            leaf_blob(cv, x + 2 + (seed % 2), 7, 4, seed + x, lo=0, hi=4)
    if bottom:   # dark understory with trunks + shadow over grass
        for x in range(16):
            for y in range(12, 16):
                if cv.get(x, y)[3]:
                    cv.px(x, y, JG[6] if y > 13 else JG[5])
        for x in (3, 10):
            cv.rect(x + (seed % 2), 12, x + 1 + (seed % 2), 15, R['earth'][4])
            cv.px(x + (seed % 2), 12, R['earth'][3])
    im = cv.im
    if top or bottom:
        # restore grass where canopy does not cover: top rows / bottom rows show the meadow
        g = base.load(); p = im.load()
        for y in range(T):
            for x in range(T):
                if top and y < 3 + (hh(x, seed) % 2): p[x, y] = g[x, y]
    return im


# ------------------------------------------------------------------------------------------- water
LG, DP = R['lagoon'], R['deep']


def shallow(frame, var):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            # sandy bottom showing through: two-level dither + caustic lines
            c = LG[2] if ((hh(x, y, 91 + var) & 0xff) > 60) else LG[3]
            cv.px(x, y, c)
    off = frame * 3
    for k in range(3):
        y0 = (k * 6 + var * 3 + off) % 16
        for x in range(16):
            y = int(y0 + 1.5 * math.sin((x + k * 5 + frame * 4) * 2 * math.pi / 16)) % 16
            cv.px(x, y, LG[1])
            if (x + k + var) % 7 == 0: cv.px(x, y, LG[0])
    return cv.im


def deep(frame, var):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            v = math.sin((x + var * 5) * 2 * math.pi / 16) * .5 + math.sin((y * 2 + var * 3) * 2 * math.pi / 16) * .5
            cv.px(x, y, DP[1] if v > .55 else DP[2] if v > -.4 else DP[3])
    for k in range(2):
        y = (k * 8 + 3 + var * 4 + frame * 2) % 16
        x0 = (k * 7 + var * 5 + frame * 3) % 16
        for i in range(5):
            cv.px((x0 + i) % 16, y, DP[0] if i in (1, 2, 3) else DP[1])
            cv.px((x0 + i + 1) % 16, (y + 1) % 16, DP[3])
    return cv.im


def reef(var):
    im = shallow(0, var).copy()
    cv = Canvas(T, T); cv.im = im; cv.p = im.load()
    from PIL import ImageDraw
    cv.d = ImageDraw.Draw(im)
    for k in range(3):
        x, y = 3 + k * 5 + var, 4 + (hh(k, var) % 9)
        cv.rect(x, y, x + 1, y + 2, R['pink'][1 + k % 2])
        cv.px(x - 1, y, R['pink'][1]); cv.px(x + 2, y + 1, R['hazard'][2])
    return im


# ------------------------------------------------------------------------------------------- cliff / rock
CL = R['cliff']


def cliff_face(var):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            band = (y + (1 if (x + var * 3) % 8 < 4 else 0)) // 4
            c = CL[3] if band % 2 == 0 else CL[4]
            if (hh(x, y, 31 + var) & 0xff) < 30: c = CL[2]
            cv.px(x, y, c)
    for k in range(3):            # strata cracks
        y = (k * 5 + 2 + var) % 16
        for x in range(16):
            if (x + k) % 11 < 8: cv.px(x, y, CL[5])
        cv.px((k * 6 + var) % 16, y - 1, CL[2])
    for k in range(2):            # vertical fissures
        x = (5 + k * 8 + var * 2) % 16
        for y in range(16):
            if (y + k * 3) % 9 < 5: cv.px(x, y, CL[6] if y % 2 else CL[5])
    return cv.im


def cliff_top(var, base=False):
    im = cliff_face(var)
    cv = Canvas(T, T); cv.im = im.copy(); cv.p = cv.im.load()
    from PIL import ImageDraw
    cv.d = ImageDraw.Draw(cv.im)
    g = recolor_src['grass'][var % 4].load()
    lip = [4 + (hh(x, var, 3) % 2) for x in range(16)]
    for x in range(16):
        for y in range(lip[x]):
            cv.px(x, y, g[x, y][:3])
        cv.px(x, lip[x], CL[0])
        cv.px(x, lip[x] + 1, CL[1])
        if hh(x, var, 4) % 5 == 0: cv.px(x, lip[x], R['grass'][2])       # hanging grass
    if base:
        _base(cv, var)
    return cv.im


def _base(cv, var):
    for x in range(16):
        for y in range(12, 16):
            cv.px(x, y, CL[5] if y < 14 else CL[6])
        if hh(x, var, 9) % 4 == 0: cv.px(x, 12, CL[3])
    for k in range(3):    # rubble
        x = (k * 5 + 1 + var * 2) % 14
        cv.rect(x, 13, x + 2, 14, CL[2]); cv.px(x, 13, CL[1])


def cliff_base(var):
    im = cliff_face(var)
    cv = Canvas(T, T); cv.im = im.copy(); cv.p = cv.im.load()
    _base(cv, var)
    return cv.im


def anchor(frame):
    cv = cv16()
    hz = R['hazard']
    for x in range(1, 15):            # hazard stripe band
        c = hz[2] if ((x + frame * 2) // 2) % 2 == 0 else R['char'][2]
        cv.rect(x, 11, x, 12, c)
    cv.rect(1, 10, 14, 10, hz[1]); cv.rect(1, 13, 14, 13, hz[4])
    kit.ring(cv, 8, 6, 2.2, 3.4, R['chrome'][3])           # iron ring
    cv.px(6, 4, R['chrome'][1]); cv.px(7, 3, R['chrome'][1])
    cv.rect(7, 8, 8, 10, R['chrome'][4])                    # bolt plate
    cv.px(8, 9, R['chrome'][2])
    return cv.im


def rock(var):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            cv.px(x, y, CL[4] if (hh(x, y, 61 + var) & 0xff) > 70 else CL[5])
    for k in range(3):
        x, y = (k * 6 + var * 3) % 13, (k * 5 + 2) % 12
        kit.sphere(cv, x + 2, y + 2, 2.5, 2, CL, lo=1, hi=5, spec=False)
    return cv.im


def rock_top():
    cv = cv16()
    paste(cv, rock(0))
    for x in range(16):
        h = 3 + (hh(x, 7) % 2)
        for y in range(h): cv.px(x, y, CL[2] if y < h - 1 else CL[1])
    return cv.im


# ------------------------------------------------------------------------------------------- ruins / interiors
CH = R['chrome']; BG = R['beige']; HZ = R['hazard']; ER = R['earth']


def floor(var, crack=False):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            cv.px(x, y, BG[3] if (hh(x, y, 70 + var) & 0xff) > 40 else BG[4])
    cv.rect(0, 15, 15, 15, BG[4]); cv.rect(15, 0, 15, 15, BG[4])    # slab joints
    cv.rect(0, 0, 15, 0, BG[2])
    if var: cv.rect(2, 3, 4, 4, R['jungle'][5]); cv.px(3, 2, R['jungle'][4])   # moss
    if crack:
        pts = [(2, 2), (5, 5), (6, 9), (10, 11), (13, 14)]
        for (a, b), (c, d) in zip(pts, pts[1:]): cv.line(a, b, c, d, BG[5])
    return cv.im


def wall_face(var):
    cv = cv16()
    kit.box(cv, 0, 0, 15, 15, CH, base=3)
    for y in (5, 10):
        cv.rect(0, y, 15, y, CH[4])
    for x in ((3, 11) if var == 0 else (7,)):
        cv.rect(x, 0, x, 4, CH[4]); cv.rect(x + 4 if x + 4 < 16 else x - 4, 6, x + 4 if x + 4 < 16 else x - 4, 9, CH[4])
    for x in range(16):                         # hazard skirting
        cv.rect(x, 12, x, 14, HZ[2] if (x // 2) % 2 == 0 else R['char'][2])
    cv.rect(0, 15, 15, 15, R['char'][3])
    if var: cv.rect(10, 2, 13, 3, R['jungle'][4]); cv.px(11, 4, R['jungle'][4])
    return cv.im


def wall_top():
    cv = cv16()
    kit.box(cv, 0, 0, 15, 15, CH, base=2)
    cv.rect(0, 13, 15, 15, CH[4])
    for x in range(1, 15, 4): cv.px(x, 6, CH[3])
    return cv.im


def wood_floor(var):
    cv = cv16()
    for y in range(T):
        plank = (y // 4)
        for x in range(T):
            c = ER[1] if plank % 2 == 0 else ER[2]
            if (hh(x, y, 80 + var) & 0xff) < 25: c = ER[2] if c == ER[1] else ER[3]
            cv.px(x, y, c)
        if y % 4 == 3: cv.rect(0, y, 15, y, ER[4])
    off = 5 + var * 6
    for k in range(4): cv.px((off + k * 7) % 16, k * 4 + 1, ER[4])
    return cv.im


def house_wall_face():
    cv = cv16()
    for y in range(T):
        for x in range(T):
            cv.px(x, y, R['teal'][1] if y < 11 else ER[3])     # 90s teal wallpaper + wainscot
    for x in range(0, 16, 4):
        cv.rect(x, 0, x, 10, R['teal'][2])
    cv.rect(0, 11, 15, 11, ER[1]); cv.rect(0, 15, 15, 15, ER[5])
    return cv.im


def house_wall_top():
    cv = cv16()
    kit.box(cv, 0, 0, 15, 15, ER, base=4)
    cv.rect(0, 14, 15, 15, ER[6])
    return cv.im


def cave_entrance():
    cv = cv16()
    paste(cv, rock(1))
    for y in range(3, 16):
        w = int(6 * math.sqrt(max(0, 1 - ((y - 16) / 13) ** 2)))
        cv.rect(8 - w, y, 7 + w, y, R['char'][4])
    cv.rect(3, 4, 12, 4, CL[2])
    return cv.im


def cave_floor(var, gem=False):
    cv = cv16()
    pc = R['purple']
    for y in range(T):
        for x in range(T):
            cv.px(x, y, R['char'][1] if (hh(x, y, 100 + var) & 0xff) > 60 else R['char'][2])
    for k in range(3):
        x, y = (k * 5 + var * 3) % 14, (k * 6 + 3) % 14
        cv.rect(x, y, x + 2, y, R['char'][0]); cv.rect(x, y + 1, x + 2, y + 1, R['char'][3])
    if gem:
        cv.rect(6, 7, 7, 9, R['teal'][1]); cv.px(6, 7, R['teal'][0]); cv.px(8, 9, pc[1]); cv.px(5, 9, R['teal'][2])
    return cv.im


def scorch(var):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            v = hh(x, y, 120 + var) & 0xff
            cv.px(x, y, R['char'][2] if v > 150 else R['char'][1] if v > 60 else ER[5])
    cv.px(4 + var * 5, 6, HZ[3]); cv.px(11 - var * 3, 11, HZ[4])
    return cv.im


def deck(var, weed=False):
    cv = cv16()
    for x in range(T):
        plank = x // 4
        for y in range(T):
            c = ER[2] if plank % 2 == 0 else ER[3]
            if (hh(x, y, 140 + var) & 0xff) < 30: c = R['patina'][3]
            cv.px(x, y, c)
        if x % 4 == 3: cv.rect(x, 0, x, 15, ER[5])
    cv.px(1 + var * 8, 5, R['brass'][3]); cv.px(1 + var * 8, 12, R['brass'][3])
    if weed:
        for k in range(3):
            x = 3 + k * 4
            cv.line(x, 15, x + (k % 2), 9 + k, R['patina'][2]); cv.px(x + (k % 2), 9 + k, R['patina'][1])
    return cv.im


def dark_deck():
    cv = cv16()
    for x in range(T):
        for y in range(T):
            cv.px(x, y, ER[5] if (x // 4) % 2 == 0 else ER[6])
        if x % 4 == 3: cv.rect(x, 0, x, 15, R['char'][4])
    return cv.im


def hull(var, top=False):
    cv = cv16()
    for y in range(T):
        for x in range(T):
            cv.px(x, y, ER[4] if (y // 5 + var) % 2 == 0 else ER[5])
    for y in (4, 9, 14): cv.rect(0, y, 15, y, ER[6])
    for x in (3, 11): cv.px(x, 2, R['brass'][3]); cv.px(x, 7, R['brass'][4])
    if top:
        cv.rect(0, 0, 15, 2, ER[2]); cv.rect(0, 3, 15, 3, ER[6])
    return cv.im


def dock(var):
    cv = cv16()
    for x in range(T):
        plank = x // 4
        for y in range(T):
            c = ER[1] if plank % 2 == var else ER[2]
            if (hh(x, y, 160 + var) & 0xff) < 20: c = ER[3]
            cv.px(x, y, c)
        if x % 4 == 3: cv.rect(x, 0, x, 15, ER[4])
    for x in (1, 9): cv.px(x + var * 2, 3, CH[3]); cv.px(x + var * 2, 12, CH[3])
    return cv.im


def dock_post():
    cv = Canvas(T, T)
    kit.cyl_v(cv, 5, 3, 10, 14, ER, lo=1, hi=5)
    cv.rect(5, 2, 10, 3, ER[0])
    kit.cyl_h(cv, 4, 7, 11, 9, BG, lo=0, hi=3)     # rope wrap
    return kit.outline(kit.quantize(cv.im))


# ------------------------------------------------------------------------------------------- overlays
def grass_edge(side):
    """fringe of grass hanging onto a neighbour tile from `side` (n/e/s/w); alpha overlay"""
    cv = Canvas(T, T)
    g = R['grass']
    for i in range(16):
        d = 2 + (hh(i, 5, ord(side)) % 3)
        for k in range(d):
            c = g[2] if k < d - 1 else g[4]
            if side == 'n': cv.px(i, k, c)
            elif side == 's': cv.px(i, 15 - k, c)
            elif side == 'w': cv.px(k, i, c)
            else: cv.px(15 - k, i, c)
        if hh(i, 6, ord(side)) % 4 == 0:     # blade tips
            if side == 'n': cv.px(i, d, g[3])
            elif side == 's': cv.px(i, 15 - d, g[1])
    return cv.im


def shore(side):
    """wet-sand band along a sand tile edge that touches water"""
    cv = Canvas(T, T)
    s = R['sand']
    for i in range(16):
        d = 3 + (hh(i, 8, ord(side)) % 2)
        for k in range(d):
            c = s[3] if k < 2 else s[2]
            if side == 'n': cv.px(i, k, c)
            elif side == 's': cv.px(i, 15 - k, c)
            elif side == 'w': cv.px(k, i, c)
            else: cv.px(15 - k, i, c)
    return cv.im


# ------------------------------------------------------------------------------------------- decor (alpha sprites)
def decor_shell():
    cv = Canvas(T, T)
    kit.sphere(cv, 8, 9, 3.5, 2.6, R['pink'], lo=0, hi=2, spec=False)
    for k in range(3): cv.line(8, 11, 6 + k * 2, 7, R['pink'][2])
    cv.px(7, 7, R['pearl'][0])
    return kit.outline(kit.quantize(cv.im))


def decor_starfish():
    cv = Canvas(T, T)
    for k in range(5):
        a = -math.pi / 2 + k * 2 * math.pi / 5
        kit.thick_line(cv, 8, 9, 8 + math.cos(a) * 5, 9 + math.sin(a) * 5, 2, HZ[3])
    cv.px(8, 9, HZ[1]); cv.px(7, 7, HZ[1])
    return kit.outline(kit.quantize(cv.im))


def decor_fern(var):
    cv = Canvas(T, T)
    g = R['jungle']
    for k in range(5):
        a = math.pi * (1.15 + k * .175) + var * .1
        x1, y1 = 8 + math.cos(a) * 7, 14 + math.sin(a) * 9
        cv.line(8, 14, x1, y1, g[2 + (k % 2)])
        cv.px(x1, y1, g[1])
    return kit.outline(kit.quantize(cv.im))


def decor_mushroom():
    cv = Canvas(T, T)
    cv.rect(7, 9, 8, 13, R['beige'][1])
    kit.sphere(cv, 8, 8, 4, 2.4, R['teal'], lo=0, hi=3, spec=False)
    cv.px(6, 7, R['glow'][1]); cv.px(10, 8, R['glow'][1])
    return kit.outline(kit.quantize(cv.im))


def decor_crystal():
    cv = Canvas(T, T)
    for dx, h, c in ((5, 8, R['purple']), (8, 11, R['teal']), (11, 6, R['purple'])):
        cv.poly([(dx - 2, 14), (dx, 14 - h), (dx + 2, 14)], c[1])
        cv.line(dx - 1, 13, dx, 15 - h, c[0])
    return kit.outline(kit.quantize(cv.im))


def decor_seaweed():
    cv = Canvas(T, T)
    for k in range(3):
        x0 = 5 + k * 3
        for y in range(4 + k * 2, 15):
            cv.px(x0 + round(math.sin(y * .7 + k)), y, R['patina'][1 + (y % 2)])
    return kit.outline(kit.quantize(cv.im))


def decor_coral():
    cv = Canvas(T, T)
    for x0, a in ((8, 0), (5, -.6), (11, .6)):
        kit.thick_line(cv, 8, 14, x0 + a * 4, 6 + abs(a) * 3, 2, R['pink'][1])
        cv.px(x0 + a * 4, 6 + abs(a) * 3, R['pink'][0])
    return kit.outline(kit.quantize(cv.im))


recolor_src = None


def build():
    global recolor_src
    recolor_src = recolor.terrain_sources()
    src = recolor_src
    cells = {}
    for i in range(4): cells['sand%d' % i] = src['sand'][i]
    # sand with a shell / starfish baked in
    for i, f in enumerate((decor_shell, decor_starfish)):
        im = src['sand'][i].copy(); im.alpha_composite(f()); cells['sand_shell%d' % i] = im
    cells['sand_pebble'] = src['sand_pebble'][0]
    for i in range(3): cells['wet_sand%d' % i] = src['wet_sand'][i]
    for i in range(4): cells['grass%d' % i] = src['grass'][i]
    cells['grass_flower0'], cells['grass_flower1'] = src['grass_flower']
    cells['grass_clover'] = src['grass_clover'][0]
    # plateau = high meadow: grass shifted one slot lighter + small stones
    for i in range(4):
        im = src['grass'][i].copy()
        p = im.load()
        for y in range(T):
            for x in range(T):
                c = p[x, y][:3]
                if c in kit.RAMP_OF and kit.RAMP_OF[c][0] == 'grass':
                    p[x, y] = kit.step(c, -1) + (255,)
        if i % 2:
            cv = Canvas(T, T); cv.im = im; cv.p = im.load()
            cv.rect(4 + i, 9, 6 + i, 10, CL[2]); cv.px(4 + i, 9, CL[1])
        cells['plateau%d' % i] = im
    for i in range(4): cells['path%d' % i] = src['path'][i]
    for i in range(4): cells['jungle%d' % i] = jungle(i)
    cells['jungle_top0'], cells['jungle_top1'] = jungle(0, top=True), jungle(1, top=True)
    cells['jungle_bottom0'], cells['jungle_bottom1'] = jungle(2, bottom=True), jungle(3, bottom=True)
    cells['jungle_topbottom'] = jungle(1, top=True, bottom=True)
    for f in (0, 1):
        for v in (0, 1):
            cells['shallow_f%dv%d' % (f, v)] = shallow(f, v)
            cells['deep_f%dv%d' % (f, v)] = deep(f, v)
    cells['reef0'], cells['reef1'] = reef(0), reef(1)
    cells['cliff_face0'], cells['cliff_face1'] = cliff_face(0), cliff_face(1)
    cells['cliff_top0'], cells['cliff_top1'] = cliff_top(0), cliff_top(1)
    cells['cliff_base0'], cells['cliff_base1'] = cliff_base(0), cliff_base(1)
    cells['cliff_topbase'] = cliff_top(0, base=True)
    cells['anchor_f0'], cells['anchor_f1'] = anchor(0), anchor(1)
    cells['rock0'], cells['rock1'] = rock(0), rock(1)
    cells['rock_top'] = rock_top()
    cells['floor0'], cells['floor1'], cells['floor_crack'] = floor(0), floor(1), floor(0, crack=True)
    cells['wall_face0'], cells['wall_face1'], cells['wall_top'] = wall_face(0), wall_face(1), wall_top()
    cells['wood_floor0'], cells['wood_floor1'] = wood_floor(0), wood_floor(1)
    cells['house_wall_face'], cells['house_wall_top'] = house_wall_face(), house_wall_top()
    cells['cave_entrance'] = cave_entrance()
    cells['cave_floor0'], cells['cave_floor1'], cells['cave_gem'] = cave_floor(0), cave_floor(1), cave_floor(0, gem=True)
    cells['scorch0'], cells['scorch1'] = scorch(0), scorch(1)
    cells['deck0'], cells['deck1'], cells['deck_weed'] = deck(0), deck(1), deck(0, weed=True)
    cells['dark_deck'] = dark_deck()
    cells['hull0'], cells['hull1'], cells['hull_top'] = hull(0), hull(1), hull(0, top=True)
    cells['dock0'], cells['dock1'], cells['dock_post'] = dock(0), dock(1), dock_post()
    for s in 'nesw':
        cells['grass_edge_' + s] = grass_edge(s)
        cells['shore_' + s] = shore(s)
    cells['d_shell'], cells['d_starfish'] = decor_shell(), decor_starfish()
    cells['d_rock0'], cells['d_rock1'] = src['rock'][0], src['rock'][2]
    cells['d_pebbles'] = src['pebbles'][1]
    for i in range(4): cells['d_flower%d' % i] = src['flower'][(0, 1, 3, 4)[i]]
    cells['d_fern0'], cells['d_fern1'] = decor_fern(0), decor_fern(1)
    cells['d_shrub'] = src['shrub'][1]
    cells['d_mushroom'], cells['d_crystal'] = decor_mushroom(), decor_crystal()
    cells['d_seaweed'], cells['d_coral'] = decor_seaweed(), decor_coral()

    missing = set(LAYOUT) - set(cells)
    assert not missing, missing
    atlas = Image.new('RGBA', (COLS * T, ROWS * T), (0, 0, 0, 0))
    for n, idx in LAYOUT.items():
        im = kit.quantize(cells[n])
        atlas.paste(im, ((idx % COLS) * T, (idx // COLS) * T))
    p = kit.save(atlas, 'collectathon/terrain/terrain.png')
    with open(os.path.join(kit.ASSETS, 'collectathon/terrain/terrain.json'), 'w') as f:
        json.dump({'tile': T, 'columns': COLS, 'rows': ROWS, 'cells': dict(sorted(LAYOUT.items(), key=lambda kv: kv[1]))}, f, indent=1)
    print('terrain atlas:', p, '%d cells' % len(LAYOUT))
    return atlas


if __name__ == '__main__':
    build()
