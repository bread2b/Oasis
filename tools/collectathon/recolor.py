#!/usr/bin/env python3
"""Recolour the reused C-style assets into the tropical retro palette (slot-by-slot, palette_tropical.OLD_TO_NEW).

Inputs (never modified): core/assets/trees_c, buildings_c, player_c, ui_c, tilesets/oasis_terrain.png
Outputs:                 core/assets/collectathon/{trees,buildings,player,ui}/...  (+ returns terrain source tiles for gen_terrain)
Usage: python3 recolor.py
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kit                      # noqa: E402
from kit import PT              # noqa: E402

OLD_PAL = list(PT.OLD_TO_NEW.keys())
OLD_A = np.array(OLD_PAL, float)


def _map_colour(c, extra=None):
    c = tuple(int(v) for v in c)
    if extra and c in extra: return extra[c]
    if c in PT.OLD_TO_NEW: return PT.OLD_TO_NEW[c]
    d = (((OLD_A - np.array(c, float)) ** 2) * np.array([3., 4., 2.])).sum(1)
    return PT.OLD_TO_NEW[OLD_PAL[int(d.argmin())]]


def recolor(im, extra=None):
    """old C-style colours -> tropical slot colours; alpha kept (0/96/255); shadow pixels -> tropical shadow"""
    a = np.array(im.convert('RGBA'))
    h, w = a.shape[:2]
    cache = {}
    for y in range(h):
        for x in range(w):
            al = a[y, x, 3]
            if al == 0: continue
            if al < 200:
                a[y, x] = tuple(kit.SHADOW) + (96,)
                continue
            k = tuple(a[y, x, :3])
            if k not in cache: cache[k] = _map_colour(k, extra)
            a[y, x, :3] = cache[k]
            a[y, x, 3] = 255
    return Image.fromarray(a, 'RGBA')


def crop_bbox(im, pad=0):
    bb = im.getbbox()
    if not bb: return im
    x0, y0, x1, y1 = bb
    return im.crop((max(0, x0 - pad), max(0, y0 - pad), min(im.width, x1 + pad), im.height))   # keep the base row


def terrain_cell(atlas, idx):
    c, r = idx % 16, idx // 16
    return atlas.crop((c * 16, r * 16, c * 16 + 16, r * 16 + 16))


def build(verbose=True):
    out = []

    def put(im, rel):
        out.append(kit.save(im, rel))

    L = kit.load_asset
    # vegetation (trees_c): only the grown states are used; harvested/stump states stay untouched in trees_c
    put(recolor(L('trees_c/coconuttree.png')), 'collectathon/trees/palm.png')
    put(recolor(L('trees_c/mangotree.png')), 'collectathon/trees/mango.png')
    put(crop_bbox(recolor(L('trees_c/bananatree_2.png'))), 'collectathon/trees/banana.png')
    # buildings_c
    put(recolor(L('buildings_c/house_day.png')), 'collectathon/buildings/house_day.png')
    put(recolor(L('buildings_c/house.png')), 'collectathon/buildings/house_night.png')
    for n in ('cart', 'crate', 'barrel', 'sacks', 'bucket', 'woodpile'):
        put(recolor(L('buildings_c/%s.png' % n)), 'collectathon/buildings/%s.png' % n)
    # player_c (16 frames)
    for d in ('down', 'up', 'left', 'right'):
        for i in range(4):
            put(recolor(L('player_c/player%s%d.png' % (d, i))), 'collectathon/player/player%s%d.png' % (d, i))
    # ui_c: toolbar + selection frame
    for n in ('toolbar', 'slot_select'):
        put(recolor(L('ui_c/%s.png' % n)), 'collectathon/ui/%s.png' % n)
    if verbose: print('recolor: %d files' % len(out))
    return out


def terrain_sources():
    """recoloured source tiles from tilesets/oasis_terrain.png (see oasis_terrain.md for ids)"""
    atlas = recolor(L_terrain())
    cell = lambda i: terrain_cell(atlas, i)
    return {
        'sand': [cell(i) for i in (0, 1, 2, 3)],
        'sand_pebble': [cell(5)],
        'wet_sand': [cell(i) for i in (6, 7, 8)],
        'grass': [cell(i) for i in (16, 17, 18, 19)],
        'grass_flower': [cell(20), cell(21)],
        'grass_clover': [cell(22), cell(23)],
        'path': [cell(i) for i in (24, 25, 26, 27)],
        'rock': [cell(208 + i) for i in range(5)],
        'pebbles': [cell(213 + i) for i in range(4)],
        'flower': [cell(i) for i in range(226, 232)],
        'shrub': [cell(i) for i in range(234, 237)],
    }


def L_terrain():
    return kit.load_asset('tilesets/oasis_terrain.png')


if __name__ == '__main__':
    build()
