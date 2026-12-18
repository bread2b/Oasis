#!/usr/bin/env python3
"""Cross-category style audit for the C-style asset set (terrain / trees / buildings / props / player / crops / items / ui / decor).
Measures per category: pixel-weighted mean hue / saturation / lightness (HSL), warm-cast, shadow hue-shift, p95 saturation,
outline lum / hue / coverage, light direction (L-R, T-B), detail density, ground-shadow presence, darkest opaque lum,
off-palette pixels and near-black pixels.  Pure measurement, no side effects except the optional report files.
Usage: python3 -B tools/style_audit.py <assets_dir> [--json out.json] [--md out.md] [--chart out.png] [--title TXT]
<assets_dir> = a `core/assets` folder (or a copy)."""
import os, sys, json, argparse, colorsys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ap = argparse.ArgumentParser()
ap.add_argument('assets')
ap.add_argument('--json'); ap.add_argument('--md'); ap.add_argument('--chart'); ap.add_argument('--title', default='')
A = ap.parse_args()
AS = os.path.abspath(A.assets)


def hex2rgb(s): s = s.strip().lstrip('#'); return tuple(int(s[i:i+2], 16) for i in (0, 2, 4))


def read_palette():
    """audit against the palette that ships WITH the audited checkout (tools/ sibling of core/), falling back to this one"""
    for base in (os.path.join(AS, '..', '..', 'tools'), HERE):
        p = os.path.join(base, 'oasis_palette_c.txt')
        if os.path.exists(p): return {hex2rgb(l) for l in open(p) if l.strip()}
PAL = read_palette()
lum = lambda c: .299*c[0] + .587*c[1] + .114*c[2]


def hsl(c):
    """(hue deg, HSV saturation, luma 0-1).  Name kept for history: 'lightness' is Rec.601 luma, saturation is HSV S"""
    h, s, v = colorsys.rgb_to_hsv(*(x/255. for x in c))
    return h*360, s, lum(c)/255.


def load(rel): return np.array(Image.open(os.path.join(AS, rel)).convert('RGBA'))


def tile_arr(atlas, i): x, y = (i % 16)*16, (i//16)*16; return atlas[y:y+16, x:x+16]


# ------------------------------------------------------------------------------------ collect sprites per category
def collect():
    cats = {}
    atlas = np.array(Image.open(os.path.join(AS, 'tilesets/oasis_terrain.png')).convert('RGBA'))
    tiles = json.load(open(os.path.join(AS, 'tilesets/oasis_terrain.json')))['tiles']
    def T(types, exclude=()):
        return [(n, tile_arr(atlas, v['id'])) for n, v in tiles.items() if v['type'] in types and not n.startswith(exclude)]
    cats['terrain_ground'] = T(('sand', 'wet_sand', 'dune', 'grass', 'path', 'farm_dry', 'farm_wet'))
    cats['terrain_water'] = T(('water',))
    cats['terrain_trans'] = T(('trans_sand_grass', 'trans_grass_water', 'trans_sand_water', 'trans_sand_dune'))
    cats['terrain_overlay'] = T(('trans_path_edge', 'farm_edge'))
    decor = T(('decor',))
    pick = lambda *pre: [(n, a) for n, a in decor if n.startswith(pre)]
    cats['decor_rock'] = pick('rock', 'pebbles')
    cats['decor_plant'] = pick('cactus', 'dry_tuft', 'shrub', 'flower', 'clover')
    cats['decor_fence'] = pick('fence')
    def folder(sub, rec=False):
        out = []
        d = os.path.join(AS, sub)
        for root, _, fs in os.walk(d):
            for f in sorted(fs):
                if f.endswith('.png'):
                    out.append((os.path.relpath(os.path.join(root, f), d), load(os.path.relpath(os.path.join(root, f), AS))))
        return out
    cats['trees'] = folder('trees_c')
    b = folder('buildings_c')
    cats['house'] = [x for x in b if x[0].startswith('house')]
    cats['props'] = [x for x in b if not x[0].startswith('house')]
    cats['player'] = folder('player_c')
    cats['crops'] = folder('crops_c')
    cats['items'] = folder('items_c')
    ui = folder('ui_c')
    cats['ui'] = ui
    return cats


# ------------------------------------------------------------------------------------ metrics
def sprite_px(a):
    """returns dict of pixel groups for one RGBA array"""
    op = a[..., 3] > 0
    solid = a[..., 3] == 255
    return op, solid


def edge_mask(a):
    t = a[..., 3] == 0
    e = np.zeros(t.shape, bool)
    e[1:, :] |= t[:-1, :]; e[:-1, :] |= t[1:, :]; e[:, 1:] |= t[:, :-1]; e[:, :-1] |= t[:, 1:]
    e[0, :] = e[-1, :] = e[:, 0] = e[:, -1] = False       # sprite border is not an outline
    return e & (a[..., 3] == 255)


def cat_metrics(items, opaque_tiles=False):
    """aggregate over a list of (name, rgba array)"""
    H = []; S = []; L = []; W = []; warm = []
    edgeL = []; edgeH = []; edgeS = []; edge_frac = []
    lr = []; tb = []; shadow_px = 0; shadow_sprites = 0
    det = []; ncol = []; mindark = 255; black = 0; offpal = 0; nopaque = 0
    lo_h = []; hi_h = []
    for name, a in items:
        solid = a[..., 3] == 255
        if not solid.any(): continue
        px = a[solid][:, :3].astype(int)
        nopaque += len(px)
        hs = np.array([hsl(tuple(p)) for p in px])
        H.append(hs[:, 0]); S.append(hs[:, 1]); L.append(hs[:, 2])
        warm.append((px[:, 0] - px[:, 2]) / 255.)
        ls = np.array([lum(tuple(p)) for p in px])
        mindark = min(mindark, ls.min()); black += int((ls < 30).sum())
        offpal += sum(1 for p in px if tuple(p) not in PAL)
        # shadow hue shift: darkest 25% vs lightest 25% of this sprite, hue difference (signed, deg) around the warm axis
        if len(px) >= 16:
            o = np.argsort(ls); q = max(1, len(o)//4)
            lo_h.append(hs[o[:q], 0]); hi_h.append(hs[o[-q:], 0])
        if (a[..., 3] == 96).any() or ((a[..., 3] > 0) & (a[..., 3] < 255)).any():
            shadow_sprites += 1; shadow_px += int(((a[..., 3] > 0) & (a[..., 3] < 255)).sum())
        if not opaque_tiles:
            em = edge_mask(a)
            if em.any():
                ep = a[em][:, :3].astype(int)
                eh = np.array([hsl(tuple(p)) for p in ep])
                edgeL.append(np.array([lum(tuple(p)) for p in ep])); edgeH.append(eh[:, 0]); edgeS.append(eh[:, 1])
                edge_frac.append(em.sum()/solid.sum())
            # light direction on body (non-edge) pixels
            body = solid & ~em
            if body.sum() > 8:
                ys, xs = np.nonzero(body); cx, cy = (xs.min()+xs.max())/2, (ys.min()+ys.max())/2
                Lm = np.array([lum(tuple(a[y, x, :3])) for y, x in zip(ys, xs)])
                l, r = Lm[xs < cx], Lm[xs >= cx]; t, b = Lm[ys < cy], Lm[ys >= cy]
                if len(l) and len(r): lr.append(l.mean() - r.mean())
                if len(t) and len(b): tb.append(t.mean() - b.mean())
        # detail density: fraction of 4-neighbour pairs with a different colour (inside opaque area)
        sd = solid[:, :-1] & solid[:, 1:]; diff = np.any(a[:, :-1, :3] != a[:, 1:, :3], axis=2)
        sv = solid[:-1, :] & solid[1:, :]; diffv = np.any(a[:-1, :, :3] != a[1:, :, :3], axis=2)
        tot = sd.sum() + sv.sum()
        if tot: det.append(((diff & sd).sum() + (diffv & sv).sum()) / tot)
        ncol.append(len({tuple(p) for p in px}))
    if not H: return None
    cat = lambda xs: np.concatenate(xs) if xs else np.array([])
    h = cat(H); s = cat(S); l = cat(L); w = cat(warm)
    # circular mean hue (only chromatic pixels)
    chroma = s > 0.08
    hm = (math.degrees(math.atan2(np.sin(np.radians(h[chroma])).mean(), np.cos(np.radians(h[chroma])).mean())) % 360) if chroma.any() else float('nan')
    def circ(x):
        return math.degrees(math.atan2(np.sin(np.radians(x)).mean(), np.cos(np.radians(x)).mean())) % 360
    shift = float('nan')
    if lo_h and hi_h:
        d = (circ(cat(lo_h)) - circ(cat(hi_h)) + 180) % 360 - 180
        shift = d      # negative = shadows are redder/warmer than lights (hue goes down towards red); positive = shadows go greener/bluer
    return dict(
        n=len(items), px=nopaque, hue=hm, sat=float(s.mean()), sat_p95=float(np.percentile(s, 95)), sat_max=float(s.max()),
        light=float(l.mean()), light_sd=float(l.std()), warm=float(w.mean()),
        shadow_hue_shift=shift,
        outline_lum=float(np.concatenate(edgeL).mean()) if edgeL else float('nan'),
        outline_lum_sd=float(np.concatenate(edgeL).std()) if edgeL else float('nan'),
        outline_hue=circ(np.concatenate(edgeH)) if edgeH else float('nan'),
        outline_cov=float(np.mean(edge_frac)) if edge_frac else float('nan'),
        lr=float(np.mean(lr)) if lr else float('nan'), tb=float(np.mean(tb)) if tb else float('nan'),
        detail=float(np.mean(det)) if det else float('nan'),
        colours=float(np.mean(ncol)),
        shadow=shadow_sprites/len(items), min_lum=float(mindark), near_black=black, off_palette=offpal)


CAT_LABEL = [
    ('terrain_ground', '地形·地表'), ('terrain_water', '地形·水'), ('terrain_trans', '地形·过渡'), ('terrain_overlay', '地形·叠加边'),
    ('trees', '树'), ('crops', '作物'), ('decor_plant', '装饰·植物'), ('decor_rock', '装饰·石头'), ('decor_fence', '装饰·栅栏'),
    ('house', '房子'), ('props', '杂物'), ('player', '玩家'), ('items', '物品图标'), ('ui', 'UI')]
OPAQUE = {'terrain_ground', 'terrain_water', 'terrain_trans', 'terrain_overlay'}


def run():
    cats = collect()
    res = {}
    for k, _ in CAT_LABEL:
        res[k] = cat_metrics(cats[k], opaque_tiles=k in OPAQUE)
    return res, cats


def table(res):
    lines = ['| 类别 | 精灵数 | 色相° | 饱和S(HSV) | S p95 | 亮度Y | Y标准差 | 暖偏(R-B) | 影色相偏移° | 描边亮度 | 描边色相° | 描边占比 | 左-右 | 上-下 | 细节密度 | 平均色数 | 有投影 | 最暗lum | 近黑px | 色板外px |',
             '|' + '---|'*20]
    f = lambda v, p=2: ('—' if (v is None or (isinstance(v, float) and math.isnan(v))) else ('%.*f' % (p, v)))
    for k, lab in CAT_LABEL:
        m = res[k]
        if m is None: continue
        lines.append('| %s | %d | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %d | %d |' % (
            lab, m['n'], f(m['hue'], 0), f(m['sat']), f(m['sat_p95']), f(m['light']), f(m['light_sd']), f(m['warm'], 2), f(m['shadow_hue_shift'], 0),
            f(m['outline_lum'], 0), f(m['outline_hue'], 0), f(m['outline_cov'], 2), f(m['lr'], 1), f(m['tb'], 1), f(m['detail']), f(m['colours'], 1),
            f(m['shadow'], 2), f(m['min_lum'], 0), m['near_black'], m['off_palette']))
    return '\n'.join(lines)


def chart(res, path, title=''):
    """4 small bar panels: mean lightness, saturation, warm cast, outline lum, per category + a hue/sat/L swatch column"""
    FT = ImageFont.load_default(14); FS = ImageFont.load_default(11); FH = ImageFont.load_default(20)
    cats = [(k, lab) for k, lab in CAT_LABEL if res[k]]
    panels = [('mean luma Y', 'light', (0, 1), '%.2f'), ('mean saturation (HSV)', 'sat', (0, 1), '%.2f'), ('warm cast (R-B)/255', 'warm', (-0.1, 0.6), '%.2f'),
              ('outline luma 0-255', 'outline_lum', (0, 150), '%.0f'), ('detail density', 'detail', (0, 1), '%.2f'), ('shadow coverage', 'shadow', (0, 1), '%.2f')]
    rowh = 22; lw = 110; pw = 200; pad = 12
    W = pad + lw + len(panels)*(pw + pad) + 150
    H = 70 + len(cats)*rowh + 30
    im = Image.new('RGB', (W, H), (36, 31, 27)); d = ImageDraw.Draw(im)
    d.text((pad, 10), title or 'per-category style metrics', fill=(255, 210, 122), font=FH)
    # swatches: mean colour approx from hue/sat/light
    for ci, (k, lab) in enumerate(cats):
        y = 62 + ci*rowh
        d.text((pad, y + 3), k, fill=(235, 220, 195), font=FT)
        m = res[k]
        for pi, (pt, key, (lo, hi), fmt) in enumerate(panels):
            x0 = pad + lw + pi*(pw + pad)
            if ci == 0: d.text((x0, 40), pt, fill=(210, 190, 150), font=FS)
            v = m[key]
            if v is None or (isinstance(v, float) and math.isnan(v)):
                d.text((x0, y + 4), '—', fill=(150, 140, 120), font=FS); continue
            fw = int((min(max(v, lo), hi) - lo)/(hi - lo)*(pw - 40))
            d.rectangle((x0, y + 3, x0 + fw, y + rowh - 5), fill=(222, 160, 70))
            d.text((x0 + fw + 4, y + 4), fmt % v, fill=(235, 220, 195), font=FS)
        c = tuple(int(v*255) for v in colorsys.hsv_to_rgb((m['hue'] if not math.isnan(m['hue']) else 0)/360, m['sat'], min(1, m['light']*1.5)))
        xs = W - 140
        d.rectangle((xs, y + 2, xs + 40, y + rowh - 3), fill=c)
        d.text((xs + 46, y + 4), 'H%3.0f' % (m['hue'] if not math.isnan(m['hue']) else 0), fill=(200, 185, 160), font=FS)
    d.text((W - 140, 40), 'mean colour', fill=(210, 190, 150), font=FS)
    im.save(path)


if __name__ == '__main__':
    res, cats = run()
    t = table(res)
    print(t)
    if A.json: json.dump(res, open(A.json, 'w'), indent=1, ensure_ascii=False)
    if A.md: open(A.md, 'w').write(t + '\n')
    if A.chart: chart(res, A.chart, A.title)
