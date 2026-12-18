#!/usr/bin/env python3
"""Plant overview sheet: every plant sprite of the C-style set on its natural ground, labelled, nearest-neighbour scaled.
Also prints per-plant stats (colour count, green-ramp usage, lum range, pure-black check) used by the unify spec.
Usage: python3 -B tools/plants_overview.py <assets_dir> <out.png> [--scale 3] [--title TXT]
<assets_dir> must contain trees_c/, crops_c/, oasis_terrain.png (+.json) either directly or under tilesets/."""
import os, sys, json, argparse
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ap = argparse.ArgumentParser()
ap.add_argument('src'); ap.add_argument('out')
ap.add_argument('--scale', type=int, default=3)
ap.add_argument('--title', default='')
ap.add_argument('--stats', action='store_true')
ap.add_argument('--metrics', action='store_true')
A = ap.parse_args()

PAL = [tuple(int(l.strip().lstrip('#')[i:i+2], 16) for i in (0, 2, 4)) for l in open(os.path.join(HERE, 'oasis_palette_c.txt')) if l.strip()]
GREEN = PAL[18:27]          # grass0..8 (BDCB57 ... 1B2B18)
lum = lambda c: .299*c[0] + .587*c[1] + .114*c[2]

def find(*names):
    for base in (A.src, os.path.join(A.src, 'tilesets')):
        for n in names:
            p = os.path.join(base, n)
            if os.path.exists(p): return p
    raise SystemExit('missing ' + names[0])

atlas = Image.open(find('oasis_terrain.png')).convert('RGBA')
ids = json.load(open(find('oasis_terrain.json')))['tiles']
def tile(name):
    i = ids[name]['id']; x, y = (i % 16)*16, (i // 16)*16
    return atlas.crop((x, y, x+16, y+16))
def load(rel): return Image.open(os.path.join(A.src, rel)).convert('RGBA')

grass, sand, farm = tile('grass_0'), tile('sand_0'), tile('farm_dry_0')
def ground(w, h, base):
    im = Image.new('RGBA', (w, h))
    for y in range(0, h, 16):
        for x in range(0, w, 16): im.paste(base, (x, y))
    return im

groups = [
    ('TREES  coconut / mango', [('coconuttree', 'trees_c/coconuttree.png'), ('coconut harv', 'trees_c/coconuttree_harvested.png'), ('coconut stump', 'trees_c/coconuttree_stump.png'),
                              ('mango', 'trees_c/mangotree.png'), ('mango harv', 'trees_c/mangotree_harvested.png'), ('mango stump', 'trees_c/mangotree_stump.png')], grass),
    ('TREES  banana 0-3', [('banana 0 stump', 'trees_c/bananatree_0.png'), ('banana 1 sapling', 'trees_c/bananatree_1.png'), ('banana 2 adult', 'trees_c/bananatree_2.png'), ('banana 3 harv', 'trees_c/bananatree_3.png')], grass),
    ('CROPS  wheat 0-2 / corn 0-2', [('wheat 0', 'crops_c/wheat_0.png'), ('wheat 1', 'crops_c/wheat_1.png'), ('wheat 2', 'crops_c/wheat_2.png'),
                                   ('corn 0', 'crops_c/corn_0.png'), ('corn 1', 'crops_c/corn_1.png'), ('corn 2', 'crops_c/corn_2.png')], farm),
    ('GROUND COVER  shrub / flower / clover', [('shrub_%d' % i, i) for i in range(3)] + [('flower_' + n, n) for n in ('pink', 'yellow', 'white', 'blue', 'orange', 'mixed')] + [('clover_0', 0), ('clover_1', 1)], grass),
    ('DESERT  cactus / dry tuft', [('cactus_0', 0), ('cactus_1', 1), ('cactus_2', 2), ('cactus_tall', 3)] + [('dry_tuft_%d' % i, i) for i in range(4)], sand),
    ('GRASS TILES (tufts / flowers / clover baked in)', [('grass_%d' % i, i) for i in range(4)] + [('flower_0', 4), ('flower_1', 5), ('clover_0', 6), ('clover_1', 7)], None),
]

def sprite(item):
    lab, src = item
    if isinstance(src, str) and src.endswith('.png'): return load(src)
    if lab.startswith('shrub'): return tile('shrub_%d' % src)
    if lab.startswith('flower_'): return tile(lab)
    if lab.startswith('clover'): return tile('clover_%d' % src)
    if lab.startswith('cactus_tall'):
        im = Image.new('RGBA', (16, 32)); im.paste(tile('cactus_tall_top'), (0, 0)); im.paste(tile('cactus_tall_bottom'), (0, 16)); return im
    if lab.startswith('cactus'): return tile('cactus_%d' % src)
    if lab.startswith('dry_tuft'): return tile(lab)
    if lab.startswith('grass_') or lab.startswith('flower_') or lab.startswith('clover'):
        return tile(['grass_0', 'grass_1', 'grass_2', 'grass_3', 'grass_flower_0', 'grass_flower_1', 'grass_clover_0', 'grass_clover_1'][src])

def sprite_for(grpidx, item):
    lab, src = item
    if grpidx == 5:
        return tile(['grass_0', 'grass_1', 'grass_2', 'grass_3', 'grass_flower_0', 'grass_flower_1', 'grass_clover_0', 'grass_clover_1'][src])
    return sprite(item)

S = A.scale
try: FT = ImageFont.load_default(13)
except Exception: FT = ImageFont.load_default()
pad, gap, lab_h, head_h = 10, 14, 18, 26
rows = []
for gi, (title, items, bg) in enumerate(groups):
    sp = [(it[0], sprite_for(gi, it)) for it in items]
    rows.append((title, sp, bg))
W = max(sum(s.width*S + gap for _, s in sp) + pad*2 for _, sp, _ in rows)
H = (A.title != '') * 30 + sum(head_h + max(s.height for _, s in sp)*S + lab_h + 12 for _, sp, _ in rows) + pad
sheet = Image.new('RGBA', (W, H), (34, 30, 28, 255)); d = ImageDraw.Draw(sheet)
y = pad
if A.title:
    d.text((pad, y), A.title, fill=(250, 235, 200), font=FT); y += 30
for title, sp, bg in rows:
    d.text((pad, y), title, fill=(210, 190, 150), font=FT); y += head_h
    rh = max(s.height for _, s in sp)*S
    x = pad
    for lab, s in sp:
        cell = Image.new('RGBA', (s.width, s.height))
        if bg is not None:
            cell = ground(s.width, s.height, bg)
        cell.alpha_composite(s)
        sheet.paste(cell.resize((s.width*S, s.height*S), Image.NEAREST), (x, y + rh - s.height*S))
        d.text((x, y + rh + 2), lab, fill=(190, 180, 160), font=ImageFont.load_default(10))
        x += s.width*S + gap
    y += rh + lab_h + 12
sheet.convert('RGB').save(A.out)
print('saved', A.out, sheet.size)

# ---- stats
def stats(name, im):
    a = np.array(im.convert('RGBA')); m = a[..., 3] == 255
    px = [tuple(int(v) for v in p) for p in a[m][:, :3]]
    greens = [p for p in px if p in GREEN]
    used = sorted({GREEN.index(p) for p in greens})
    ls = [lum(p) for p in px]
    print('%-26s px=%4d colours=%2d green_px=%3d (%2d%%) ramp=%s lum=%3.0f..%3.0f' % (name, len(px), len(set(px)), len(greens), 100*len(greens)//max(1, len(px)), ''.join(map(str, used)), min(ls) if ls else 0, max(ls) if ls else 0))
if A.stats:
    for gi, (title, items, bg) in enumerate(groups):
        for it in items: stats(it[0] if gi != 5 else 'tile ' + it[0], sprite_for(gi, it))
    allc = set()
    for gi, (title, items, bg) in enumerate(groups):
        for it in items:
            a = np.array(sprite_for(gi, it)); allc |= {tuple(int(v) for v in p) for p in a[a[..., 3] == 255][:, :3]}
    print('distinct colours across all plants:', len(allc), '| min lum: %.1f' % min(lum(c) for c in allc), '| pure black (0,0,0):', (0, 0, 0) in allc,
          '| lum<12:', sum(lum(c) < 12 for c in allc))


# ---- audit metrics (--metrics): body lum / saturation, outline lum, light bias, shadow px, detail density
import colorsys
def _neighbours_transparent(a):
    H_, W_ = a.shape[:2]; t = a[..., 3] == 0; e = np.zeros((H_, W_), bool)
    e[1:, :] |= t[:-1, :]; e[:-1, :] |= t[1:, :]; e[:, 1:] |= t[:, :-1]; e[:, :-1] |= t[:, 1:]
    e[0, :] = e[-1, :] = e[:, 0] = e[:, -1] = False
    return e

def metrics(name, im):
    a = np.array(im.convert('RGBA')); H_, W_ = a.shape[:2]
    op = a[..., 3] == 255
    if not op.any(): return
    edge = op & _neighbours_transparent(a)
    body = op & ~edge
    if not body.any(): body = op
    Lm = np.zeros((H_, W_));
    for y, x in zip(*np.nonzero(op)): Lm[y, x] = lum(tuple(int(v) for v in a[y, x, :3]))
    ys, xs = np.nonzero(body); cx, cy = (xs.min()+xs.max())/2, (ys.min()+ys.max())/2
    mean = lambda sel: float(np.mean([Lm[y, x] for y, x in zip(ys, xs) if sel(x, y)] or [0]))
    sat = np.mean([colorsys.rgb_to_hsv(*(np.array(a[y, x, :3])/255.))[1] for y, x in zip(ys, xs)])
    ol = np.mean([Lm[y, x] for y, x in zip(*np.nonzero(edge))] or [0])
    ch = tot = 0
    for y, x in zip(ys, xs):
        for dy, dx in ((0, 1), (1, 0)):
            if y+dy < H_ and x+dx < W_ and body[y+dy, x+dx]:
                tot += 1; ch += int(tuple(a[y, x, :3]) != tuple(a[y+dy, x+dx, :3]))
    print('%-14s bodyL=%3.0f S=%.2f | outlineL=%3.0f (%2.0f%%px) | L-R=%+4.0f T-B=%+4.0f | shadow=%3d | detail=%.2f' % (
        name, mean(lambda x, y: True), sat, ol, 100*edge.sum()/op.sum(), mean(lambda x, y: x < cx) - mean(lambda x, y: x >= cx),
        mean(lambda x, y: y < cy) - mean(lambda x, y: y >= cy), int((a[..., 3] == 96).sum()), ch/max(tot, 1)))
if A.metrics:
    print('name           body lum / saturation | outline lum | light bias (L-R>0 = lit from left, T-B>0 = lit from top) | shadow px | detail density')
    for gi, (title, items, bg) in enumerate(groups):
        if gi == 5: continue
        for it in items: metrics(it[0], sprite_for(gi, it))
