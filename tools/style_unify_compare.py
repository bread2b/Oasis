#!/usr/bin/env python3
"""BEFORE / AFTER overview of every asset category, side by side (left = before, right = after), nearest-neighbour upscaled.
Usage: python3 -B tools/style_unify_compare.py <before_assets> <after_assets> <out.png> [--scene-before img --scene-after img --scene-out out.png]
<*_assets> = `core/assets` folders.  Terrain atlases are compared in full (x3) at the top."""
import os, sys, json, argparse
from PIL import Image, ImageDraw, ImageFont

ap = argparse.ArgumentParser()
ap.add_argument('before'); ap.add_argument('after'); ap.add_argument('out')
ap.add_argument('--scene-before'); ap.add_argument('--scene-after'); ap.add_argument('--scene-out')
A = ap.parse_args()
NS = Image.NEAREST
BG = (38, 33, 29); PANEL = (52, 45, 39); TXT = (238, 224, 198); HEAD = (255, 210, 122); DIM = (170, 154, 128)
FH = ImageFont.load_default(22); FT = ImageFont.load_default(15); FS = ImageFont.load_default(11)


def ld(root, rel): return Image.open(os.path.join(root, rel)).convert('RGBA')


def tile(root, i):
    at = ld(root, 'tilesets/oasis_terrain.png'); x, y = (i % 16)*16, (i//16)*16
    return at.crop((x, y, x+16, y+16))


def ids(root): return json.load(open(os.path.join(root, 'tilesets/oasis_terrain.json')))['tiles']


def sections(root):
    """[(title, scale, [(label, image)])] for one asset root"""
    T = ids(root)
    def t(n): return tile(root, T[n]['id'])
    def stack(a, b):
        im = Image.new('RGBA', (16, 32)); im.paste(a, (0, 0)); im.paste(b, (0, 16)); return im
    S = []
    S.append(('TERRAIN ground / water', 5, [(n, t(n)) for n in ('sand_0', 'sand_4', 'wet_sand_0', 'dune_0', 'grass_0', 'grass_flower_0', 'path_0', 'farm_dry_furrow_0', 'farm_wet_furrow_0', 'water_0_f0')]))
    S.append(('TERRAIN transitions / overlays', 4, [(n, t(n)) for n in ('sand_grass_0_06', 'grass_water_0f0_06', 'sand_water_0f0_06', 'sand_dune_0_06', 'path_edge_06') + tuple(k for k in T if k.startswith('farm') and 'edge' in k)[1:3] if n in T]))
    S.append(('TREES', 3, [(n, ld(root, 'trees_c/%s.png' % n)) for n in ('coconuttree', 'mangotree', 'bananatree_2', 'coconuttree_stump')]))
    S.append(('CROPS', 5, [(n, ld(root, 'crops_c/%s.png' % n)) for n in ('wheat_0', 'wheat_2', 'corn_0', 'corn_2')]))
    dec = [('rock_0', t('rock_0')) if 'rock_0' in T else ('rock', t([k for k in T if k.startswith('rock')][0]))]
    dec += [(n, t(n)) for n in ('cactus_0', 'dry_tuft_0', 'shrub_0', 'flower_pink', 'clover_0') if n in T]
    dec += [('cactus_tall', stack(t('cactus_tall_top'), t('cactus_tall_bottom'))), ('fence_h', t([k for k in T if k.startswith('fence')][0]))]
    S.append(('DECOR', 5, dec))
    S.append(('HOUSE (lit / day)', 3, [('house', ld(root, 'buildings_c/house.png')), ('house_day', ld(root, 'buildings_c/house_day.png'))]))
    S.append(('PROPS', 5, [(n, ld(root, 'buildings_c/%s.png' % n)) for n in ('bucket', 'crate', 'barrel', 'cart', 'woodpile', 'sacks')]))
    S.append(('PLAYER', 4, [(n, ld(root, 'player_c/%s.png' % n)) for n in ('playerdown0', 'playerleft1', 'playerright2', 'playerup3')]))
    S.append(('ITEMS', 3, [(n, ld(root, 'items_c/%s.png' % n)) for n in ('axe', 'pick', 'wood', 'goldcoin', 'coconut', 'mango', 'banana', 'wheat', 'corn')] + [('cornseedbag', ld(root, 'items_c/seed/cornseedbag.png'))]))
    S.append(('UI', 2, [('toolbar', ld(root, 'ui_c/toolbar.png')), ('heart_full', ld(root, 'ui_c/heart_full.png')), ('heart_empty', ld(root, 'ui_c/heart_empty.png')), ('slot_select', ld(root, 'ui_c/slot_select.png'))]))
    return S


def checker(w, h, sq=8):
    im = Image.new('RGB', (w, h), (58, 50, 43)); d = ImageDraw.Draw(im)
    for y in range(0, h, sq):
        for x in range(0, w, sq):
            if (x//sq + y//sq) % 2: d.rectangle((x, y, x+sq-1, y+sq-1), fill=(68, 59, 50))
    return im


def sec_width(items, s, pad=10):
    return sum(max(im.width*s, 50) + pad for _, im in items) + pad


def draw_sec(cv, x, y, items, s, ground=None, pad=10):
    d = ImageDraw.Draw(cv); rowh = 0
    for lab, im in items:
        w = im.width*s; h = im.height*s
        slot = max(w, 50)
        bg = checker(w, h, max(8, s*4))
        cv.paste(bg, (x + (slot - w)//2, y))
        big = im.resize((w, h), NS)
        cv.paste(big, (x + (slot - w)//2, y), big)
        d.text((x + slot//2 - int(d.textlength(lab, font=FS))//2, y + h + 3), lab, fill=DIM, font=FS)
        x += slot + pad; rowh = max(rowh, h + 18)
    return rowh


def main():
    SB, SA = sections(A.before), sections(A.after)
    # full atlases (x3) on top
    ab, aa = ld(A.before, 'tilesets/oasis_terrain.png'), ld(A.after, 'tilesets/oasis_terrain.png')
    S_AT = 3
    pad = 14
    colw = max(max(sec_width(i, s) for _, s, i in SB), max(sec_width(i, s) for _, s, i in SA), ab.width*S_AT) + pad
    W = pad + colw*2 + pad
    heights = []
    for (tb, s, ib), (ta, s2, ia) in zip(SB, SA):
        heights.append(34 + max(max(im.height for _, im in ib), max(im.height for _, im in ia))*s + 24)
    H = 60 + 34 + ab.height*S_AT + 20 + sum(heights) + 20
    cv = Image.new('RGB', (W, H), BG); d = ImageDraw.Draw(cv)
    d.text((pad, 12), 'All assets: BEFORE (left) vs AFTER (right), nearest-neighbour', fill=HEAD, font=FH)
    d.text((pad, 40), 'BEFORE', fill=(230, 150, 120), font=FT); d.text((pad + colw, 40), 'AFTER', fill=(150, 220, 140), font=FT)
    y = 64
    d.text((pad, y), 'Terrain atlas oasis_terrain.png (x3)', fill=HEAD, font=FT); y += 26
    for k, at in enumerate((ab, aa)):
        x = pad + k*colw
        cv.paste(checker(at.width*S_AT, at.height*S_AT, 12), (x, y))
        big = at.resize((at.width*S_AT, at.height*S_AT), NS); cv.paste(big, (x, y), big)
    y += ab.height*S_AT + 16
    for (tb, s, ib), (ta, s2, ia), hgt in zip(SB, SA, heights):
        d.line((pad, y, W - pad, y), fill=(90, 76, 60))
        d.text((pad, y + 6), tb, fill=HEAD, font=FT)
        draw_sec(cv, pad, y + 30, ib, s); draw_sec(cv, pad + colw, y + 30, ia, s)
        d.line((pad + colw - 6, y + 4, pad + colw - 6, y + hgt - 4), fill=(90, 76, 60))
        y += hgt
    cv.crop((0, 0, W, y + 10)).save(A.out)
    print('saved', A.out, cv.size)
    if A.scene_before and A.scene_after and A.scene_out:
        a = Image.open(A.scene_before).convert('RGB'); b = Image.open(A.scene_after).convert('RGB')
        out = Image.new('RGB', (a.width, a.height*2 + 70), BG); dd = ImageDraw.Draw(out)
        dd.text((12, 8), 'BEFORE', fill=(230, 150, 120), font=FH); out.paste(a, (0, 36))
        dd.text((12, a.height + 42), 'AFTER', fill=(150, 220, 140), font=FH); out.paste(b, (0, a.height + 70))
        out.save(A.scene_out); print('saved', A.scene_out, out.size)


main()
