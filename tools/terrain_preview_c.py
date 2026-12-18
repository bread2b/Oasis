"""Preview renderers for gen_terrain_c.py (atlas sheet, wang blob demos, 32x20 scene). Imported by the generator."""
import os, math, random, importlib.util
import numpy as np
from PIL import Image, ImageDraw, ImageFont

T = 16


def label_font(sz=13):
    return ImageFont.load_default(sz)


# ---------------------------------------------------------------- noise helpers (smooth, deterministic)
def vnoise(G, x, y, scale, seed):
    fx, fy = x/scale, y/scale
    x0, y0 = math.floor(fx), math.floor(fy)
    tx, ty = fx-x0, fy-y0
    tx, ty = tx*tx*(3-2*tx), ty*ty*(3-2*ty)
    g = lambda i, j: (G.hh(i, j, seed) % 2000)/1000 - 1
    return ((g(x0, y0)*(1-tx) + g(x0+1, y0)*tx)*(1-ty) + (g(x0, y0+1)*(1-tx) + g(x0+1, y0+1)*tx)*ty)


def ellipse_f(x, y, cx, cy, rx, ry):
    return ((x-cx)/rx)**2 + ((y-cy)/ry)**2


def grid(W, H, t='S'):
    return [[t]*(W+1) for _ in range(H+1)]


def dist_to_set(V, x, y, types, R=2):
    H, W = len(V), len(V[0])
    best = 99
    for dy in range(-R, R+1):
        for dx in range(-R, R+1):
            xx, yy = x+dx, y+dy
            if 0 <= xx < W and 0 <= yy < H and V[yy][xx] in types:
                best = min(best, max(abs(dx), abs(dy)))
    return best


def seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx-ax, by-ay
    t = max(0, min(1, ((px-ax)*dx + (py-ay)*dy)/(dx*dx + dy*dy)))
    return math.hypot(px-ax-t*dx, py-ay-t*dy)


# ---------------------------------------------------------------- atlas preview
def atlas_preview(G, path, atlas):
    S = 4
    rows = atlas.height//T
    m = 58
    bg = Image.new('RGB', (atlas.width*S + m, atlas.height*S), G.K['earth7'])
    chk = Image.new('RGB', (atlas.width*S, atlas.height*S))
    d = ImageDraw.Draw(chk)
    for y in range(0, atlas.height*S, 16):
        for x in range(0, atlas.width*S, 16):
            d.rectangle((x, y, x+15, y+15), fill=(70, 55, 48) if (x//16+y//16) % 2 else (84, 66, 56))
    big = atlas.resize((atlas.width*S, atlas.height*S), Image.NEAREST)
    chk.paste(big, (0, 0), big)
    bg.paste(chk, (m, 0))
    d = ImageDraw.Draw(bg)
    f = label_font(12)
    for r in range(rows):
        d.text((4, r*T*S + 22), 'r%d id%d' % (r, r*16), fill=(240, 220, 190), font=f)
        d.line([(m, r*T*S), (m + atlas.width*S, r*T*S)], fill=(40, 28, 22))
    for c in range(17):
        d.line([(m + c*T*S, 0), (m + c*T*S, atlas.height*S)], fill=(40, 28, 22))
    bg.save(path)


# ---------------------------------------------------------------- wang blob demos
def blob_demo(G, path):
    W, H = 14, 9
    panels = []
    specs = [('sand | grass (grass island)', 'G', 'S'), ('grass | water (pond, irregular shore)', 'W', 'G'), ('sand | water (beach pool)', 'W', 'S'),
             ('sand | dune (dune arcs)', 'D', 'S'), ('path overlay | grass (path on grass)', 'P', 'G'), ('path overlay | sand (path on sand)', 'P', 'S')]
    for k, (title, hi, lo) in enumerate(specs):
        V = grid(W, H, lo)
        for y in range(H+1):
            for x in range(W+1):
                if hi == 'P':
                    pass
                elif hi == 'D':
                    if ellipse_f(x, y, 12, -1, 13, 7.5) < 1 and ellipse_f(x, y, 14.5, -2.5, 12.5, 7.8) > 1: V[y][x] = 'D'
                    if ellipse_f(x, y, 0, 11, 8, 6.5) < 1 and ellipse_f(x, y, -2.2, 12.5, 7.8, 6.6) > 1: V[y][x] = 'D'
                else:
                    f = ellipse_f(x, y, 7, 4.6, 5.3, 3.3) + vnoise(G, x, y, 2.5, 40+k)*.35
                    if f < 1: V[y][x] = hi
        G.fix_vertices(V)
        im, _ = G.compose(V, W, H)
        if hi == 'P':
            PVd = [[abs(y - (4.5 + 2.2*math.sin(x/3.0))) < 1.0 for x in range(W+1)] for y in range(H+1)]
            path_overlay(G, PVd, im, W, H)
        panels.append((title, im))
    S = 3
    pw, ph = W*T*S, H*T*S
    out = Image.new('RGB', (pw*2 + 30, (ph + 34)*3 + 6), G.K['earth7'])
    d = ImageDraw.Draw(out)
    f = label_font(15)
    for i, (t, im) in enumerate(panels):
        x, y = 10 + (i % 2)*(pw+10), 6 + (i//2)*(ph+34)
        d.text((x, y+4), t, fill=(245, 225, 190), font=f)
        big = im.resize((pw, ph), Image.NEAREST)
        out.paste(big, (x, y+26), big)
    out.save(path)


# ---------------------------------------------------------------- placeholder sprites from batch0 (not part of batch1)
def load_batch0(G):
    try:
        p = os.path.expanduser('~/workspace/goals/oasis/files/map-styles/batch0/gen_batch0.py')
        spec = importlib.util.spec_from_file_location('gen_batch0', p)
        m = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(m)
        m.init_roles()
        spr = dict(coconut=m.coconut_tree(), banana=m.banana_tree(), house=m.house(), wheat=m.wheat(), sprout=m.sprout())
    except Exception as e:
        print('batch0 sprites unavailable:', e)
        return {}
    out = {}
    for k, im in spr.items():
        a = np.array(im.convert('RGBA'))
        for y in range(a.shape[0]):
            for x in range(a.shape[1]):
                if a[y, x, 3]:
                    a[y, x, :3] = G.near(a[y, x, :3])
        out[k] = Image.fromarray(a, 'RGBA')
    return out


# ---------------------------------------------------------------- the 32x20 scene
GW, GH = 32, 20
FIELD_A = set((x, y) for x in range(2, 7) for y in range(9, 16))
FIELD_B = set((x, y) for x in range(8, 12) for y in range(9, 16))
FIELD = FIELD_A | FIELD_B
WET = set((x, y) for (x, y) in FIELD_B if y >= 12) | set((x, y) for (x, y) in FIELD_A if y == 15)
HOUSE_PX = (256, 240-74)           # top-left, bottom edge at tile row 15 top
PATH = [[(18.2, 15.3), (18.6, 17.6), (19.4, 20.6)], [(18.6, 17.6), (22.5, 18.2), (27.5, 17.4)],
        [(17.5, 15.2), (14.6, 14.6), (12.9, 13.0), (12.4, 12.8)]]


def build_vertices(G):
    V = grid(GW, GH, 'S')
    # oasis grass
    for y in range(GH+1):
        for x in range(GW+1):
            f = ellipse_f(x, y, 10.4, 12.4, 14.0, 9.6) + vnoise(G, x, y, 2.4, 1)*.30 + vnoise(G, x, y, 6.0, 2)*.40
            if f < 1: V[y][x] = 'G'
    # field + house surroundings always grass
    for y in range(7, 19):
        for x in range(0, 15): V[y][x] = 'G'
    for y in range(9, 17):
        for x in range(15, 23): V[y][x] = 'G'
    # pond
    water = set()
    for y in range(GH+1):
        for x in range(GW+1):
            f = min(ellipse_f(x, y, 14.4, 5.3, 6.4, 2.7), ellipse_f(x, y, 10.0, 6.2, 4.4, 1.8), ellipse_f(x, y, 19.0, 5.8, 3.3, 1.8))
            f += vnoise(G, x, y, 2.2, 9)*.28
            if f < 1: water.add((x, y))
    for (x, y) in water: V[y][x] = 'W'
    for y in range(GH+1):                       # grass ring around the pond (every tile touching water needs 2 terrains max)
        for x in range(GW+1):
            if V[y][x] != 'W' and dist_to_set(V, x, y, 'W', 1) <= 1: V[y][x] = 'G'
    # small desert pool in the sand (sand | water, wet-sand shore), no grass ring
    for y in range(GH+1):
        for x in range(GW+1):
            if ellipse_f(x, y, 27.8, 14.0, 2.9, 1.7) + vnoise(G, x, y, 1.6, 13)*.5 < 1 and V[y][x] == 'S': V[y][x] = 'W'
    # dunes (nested crescents, upper right + right edge)
    dune = set()
    for y in range(GH+1):
        for x in range(GW+1):
            a = ellipse_f(x, y, 33, -3.5, 13.5, 13.0) < 1 and ellipse_f(x, y, 36.0, -5.2, 13.5, 13.0) > 1
            b = ellipse_f(x, y, 33, -3.5, 9.3, 9.0) < 1 and ellipse_f(x, y, 35.5, -4.8, 9.3, 9.0) > 1
            c = ellipse_f(x, y, 35.5, 12.5, 10.0, 7.2) < 1 and ellipse_f(x, y, 38.5, 11.5, 10.0, 7.2) > 1
            d = ellipse_f(x, y, 31.5, 19.0, 7.0, 4.5) < 1 and ellipse_f(x, y, 33.5, 18.0, 7.0, 4.5) > 1
            if a or b or c or d: dune.add((x, y))
    for (x, y) in dune:
        if V[y][x] == 'S': V[y][x] = 'D'
    # dunes keep 2 vertices away from grass / water
    for y in range(GH+1):
        for x in range(GW+1):
            if V[y][x] == 'D' and dist_to_set(V, x, y, 'GW', 2) <= 2: V[y][x] = 'S'
    ok = G.fix_vertices(V)
    # path = separate overlay vertex grid (alpha tiles over any ground), never on water/dune
    PV = [[False]*(GW+1) for _ in range(GH+1)]
    for seg in PATH:
        for (ax, ay), (bx, by) in zip(seg, seg[1:]):
            for y in range(GH+1):
                for x in range(GW+1):
                    if seg_dist(x, y, ax, ay, bx, by) < .95 + .15*vnoise(G, x, y, 2.0, 77) and V[y][x] in ('G', 'S'):
                        if dist_to_set(V, x, y, 'WD', 1) > 1: PV[y][x] = True
    for y in range(GH+1):                    # drop isolated path specks
        for x in range(GW+1):
            if PV[y][x] and sum(PV[y+dy][x+dx] for dx in (-1, 0, 1) for dy in (-1, 0, 1) if 0 <= x+dx <= GW and 0 <= y+dy <= GH and (dx or dy)) <= 2:
                PV[y][x] = False
    return V, PV, ok


def path_overlay(G, PV, im, gw=None, gh=None):
    gw, gh = gw or GW, gh or GH
    for ty in range(gh):
        for tx in range(gw):
            c = (PV[ty][tx], PV[ty][tx+1], PV[ty+1][tx+1], PV[ty+1][tx])
            bits = sum(b for b, k in zip((1, 2, 4, 8), c) if k)
            if bits == 0: continue
            name = 'path_%d' % (G.hh(tx, ty, 8) % 4) if bits == 15 else 'path_edge_%02d' % bits
            im.alpha_composite(G.tile_img(G.IDX[name]), (tx*T, ty*T))


def farm_overlay(G):
    ov = {}
    for (x, y) in FIELD:
        wet = (x, y) in WET
        ins = lambda a, b: (x+a, y+b) in FIELD
        n, s, w, e = not ins(0, -1), not ins(0, 1), not ins(-1, 0), not ins(1, 0)
        kind = ('n' if n else '') + ('s' if s else '') + ('e' if e else '') + ('w' if w else '')
        if kind == '':
            for nm, (dx, dy) in (('in_ne', (1, -1)), ('in_se', (1, 1)), ('in_sw', (-1, 1)), ('in_nw', (-1, -1))):
                if not ins(dx, dy): kind = nm
            if kind == '': kind = 'c'
        if kind == 'c' or kind.startswith('in_') and False:
            pass
        name = 'farm_%s_edge_%s' % ('wet' if wet else 'dry', kind)
        if kind == 'c':
            name = 'farm_%s_furrow_%d' % ('wet' if wet else 'dry', G.hh(x, y, 2) % 2)
        ov[(x, y)] = G.IDX[name]
    return ov


def scene(G, frame=0, sprites=None):
    V, PV, ok = build_vertices(G)
    ground, ids = G.compose(V, GW, GH, frame=frame)
    occ = set(FIELD)
    for x in range(1, 13):
        for y in (8, 16): occ.add((x, y))
    for y in range(9, 16): occ.update([(1, y), (12, y)])
    for x in range(15, 23):
        for y in range(9, 16): occ.add((x, y))
    im = ground.copy()
    path_overlay(G, PV, im)
    for (x, y), tid in farm_overlay(G).items():
        im.alpha_composite(G.tile_img(tid), (x*T, y*T))
    paste = lambda name, x, y: im.alpha_composite(G.tile_img(G.IDX[name]), (x*T, y*T))
    # fences
    for x in range(2, 12):
        paste('fence_h', x, 8); paste('fence_h', x, 16)
    for y in range(9, 16):
        if y not in (12, 13):
            paste('fence_v', 1, y); paste('fence_v', 12, y)
        else:
            paste('fence_v', 1, y)
    for (x, y) in ((1, 8), (12, 8), (1, 16), (12, 16), (12, 11), (12, 14)): paste('fence_post', x, y)
    # decor scatter
    rng = random.Random(21)
    def flat(tx, ty, t): return all(c == t for c in G.corners(V, tx, ty))
    def near_trans(tx, ty, R=1):
        for dy in range(-R, R+1):
            for dx in range(-R, R+1):
                x2, y2 = tx+dx, ty+dy
                if 0 <= x2 < GW and 0 <= y2 < GH and len(set(G.corners(V, x2, y2))) > 1 and 'W' not in G.corners(V, x2, y2): return True
        return False
    def free(tx, ty):
        return (tx, ty) not in occ and all((tx+dx, ty+dy) not in occ_d for dx in (-1, 0, 1) for dy in (-1, 0, 1))
    occ_d = set()
    trees = [('banana', 3, 7.6), ('banana', 6.2, 7.3), ('coconut', 2.0, 6.0), ('coconut', 23.0, 12.0), ('coconut', 13.5, 19.8), ('banana', 7.5, 3.6)]
    tree_tiles = set()
    for _, fx, fy in trees:
        tree_tiles.add((int(fx), int(fy)))
        for dx in (-1, 0, 1): tree_tiles.add((int(fx)+dx, int(fy)))
    occ |= tree_tiles
    for ty in range(GH):
        for tx in range(GW):
            if not free(tx, ty): continue
            r = rng.random()
            if flat(tx, ty, 'S') and not any(PV[ty+dy][tx+dx] or PV[ty+dy+1][tx+dx+1] for dx in (-1, 0, 1) for dy in (-1, 0, 1) if 0 <= tx+dx < GW and 0 <= ty+dy < GH) and not any(set(G.corners(V, tx+dx, ty+dy)) & set('WP') for dx in (-1, 0, 1) for dy in (-1, 0, 1) if 0 <= tx+dx < GW and 0 <= ty+dy < GH):
                if r < .05: paste('rock_%d' % rng.choice([0, 0, 1, 1, 2, 3, 4]), tx, ty); occ_d.add((tx, ty))
                elif r < .12: paste('pebbles_%d' % rng.randrange(4), tx, ty); occ_d.add((tx, ty))
                elif r < .21: paste('dry_tuft_%d' % rng.randrange(4), tx, ty); occ_d.add((tx, ty))
                elif r < .235: paste('cactus_%d' % rng.randrange(3), tx, ty); occ_d.add((tx, ty))
                elif r < .26 and ty > 1 and flat(tx, ty-1, 'S'):
                    paste('cactus_tall_top', tx, ty-1); paste('cactus_tall_bottom', tx, ty); occ_d.add((tx, ty)); occ_d.add((tx, ty-1))
            elif flat(tx, ty, 'D'):
                if r < .03: paste('pebbles_%d' % rng.randrange(4), tx, ty); occ_d.add((tx, ty))
            elif flat(tx, ty, 'G'):
                if r < .09: paste('flower_%s' % rng.choice(['pink', 'yellow', 'white', 'blue', 'orange', 'mixed']), tx, ty); occ_d.add((tx, ty))
                elif r < .17: paste('clover_%d' % rng.randrange(2), tx, ty); occ_d.add((tx, ty))
                elif r < .21: paste('shrub_%d' % rng.randrange(3), tx, ty); occ_d.add((tx, ty))
    # sprites (batch0 placeholders) sorted by foot y
    if sprites:
        items = []
        # crops on the furrows
        for (x, y) in sorted(FIELD):
            if (x, y) in FIELD_A and 10 <= y <= 14 and 3 <= x <= 5: items.append((y*T+15, sprites['wheat'] if y % 2 == 0 else sprites['sprout'], x*T, y*T))
            if (x, y) in FIELD_B and 10 <= y <= 14 and 9 <= x <= 10: items.append((y*T+15, sprites['sprout'] if (x+y) % 2 else sprites['wheat'], x*T, y*T))
        items.append((HOUSE_PX[1]+74, sprites['house'], HOUSE_PX[0], HOUSE_PX[1]))
        for name, fx, fy in trees:
            items.append((fy*T, sprites[name], int(fx*T-24), int(fy*T-62)))
        for _, spr, x, y in sorted(items, key=lambda t: t[0]):
            im.alpha_composite(spr, (x, y))
    return im, V, ok


def run(G):
    out = G.ARGS.preview_out
    atlas = Image.open(os.path.join(G.ARGS.tiles_out, 'oasis_terrain.png'))
    atlas_preview(G, os.path.join(out, 'terrain-atlas-preview.png'), atlas)
    blob_demo(G, os.path.join(out, 'terrain-demo-blobs.png'))
    sprites = load_batch0(G)
    f0, V, ok = scene(G, 0, sprites)
    f1, _, _ = scene(G, 1, sprites)
    print('scene vertices legal:', ok)
    f0.save(os.path.join(out, 'preview-scene_1x.png'))
    S = 3
    big0 = f0.resize((f0.width*S, f0.height*S), Image.NEAREST)
    big1 = f1.resize((f1.width*S, f1.height*S), Image.NEAREST)
    big0.save(os.path.join(out, 'preview-scene.png'))
    big0.convert('RGB').save(os.path.join(out, 'preview-scene_anim.gif'), save_all=True, append_images=[big1.convert('RGB')], duration=450, loop=0)
    # side by side with the concept art
    cpath = G.PC.CONCEPT
    if os.path.exists(cpath):
        c = Image.open(cpath).convert('RGB')
        h = big0.height
        c = c.resize((int(c.width*h/c.height), h), Image.LANCZOS)
        cmp = Image.new('RGB', (c.width + big0.width + 20, h + 36), G.K['earth7'])
        cmp.paste(c, (0, 36)); cmp.paste(big0.convert('RGB'), (c.width+20, 36))
        d = ImageDraw.Draw(cmp)
        f = label_font(18)
        d.text((10, 8), 'concept (AI)', fill=(245, 225, 190), font=f)
        d.text((c.width+30, 8), 'batch1 terrain preview 32x20 (trees, house, crops = batch0 placeholders)', fill=(245, 225, 190), font=f)
        cmp.save(os.path.join(out, 'compare-vs-concept.png'))
    # scene stats
    a = np.array(f0)
    cols = set(map(tuple, a.reshape(-1, 4)[:, :3].tolist()))
    print('scene 1x colours:', len(cols), ' off-palette:', sum(1 for c in cols if c not in G.PAL))
