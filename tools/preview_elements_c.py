"""Batch2 previews: elements overview sheet, old-vs-new comparison, UI recolour preview, and the scene (batch1 terrain + batch2 sprites).
Usage: python3 tools/preview_elements_c.py   (run gen_elements_c.py first)"""
import os, sys, glob, random
from c_sprite_kit import *
from PIL import ImageFont

REPO = os.path.dirname(HERE)
AS = os.path.join(REPO, 'core/assets')
OUT = os.path.expanduser('~/workspace/goals/oasis/files/map-styles/batch2')
BG = K['earth7']
FT = ImageFont.load_default(14)
FT2 = ImageFont.load_default(18)


def ld(rel): return Image.open(os.path.join(AS, rel)).convert('RGBA')


def tile_bg(w, h, S=1):
    im = Image.new('RGBA', (w, h), K['grass3'] + (255,))
    d = ImageDraw.Draw(im)
    for y in range(0, h, 16*S):
        for x in range(0, w, 16*S):
            if ((x//(16*S)) + (y//(16*S))) % 2: d.rectangle((x, y, x+16*S-1, y+16*S-1), fill=K['grass4'] + (255,))
    return im


class Sheet:
    def __init__(self, w, bg=None):
        self.w = w; self.items = []
    def section(self, title, entries, scale, maxw=None, cell_pad=8, ground=True):
        self.items.append((title, entries, scale, ground))


def draw_section(canvas, y, title, entries, scale, width, ground=True):
    d = ImageDraw.Draw(canvas)
    d.text((10, y), title, fill=(245, 225, 190), font=FT2)
    y += 28
    x = 10; rowh = 0; rows = []
    cur = []
    for name, im in entries:
        w = im.width*scale
        if x + w + 10 > width and cur:
            rows.append((cur, rowh)); cur = []; x = 10; rowh = 0
        cur.append((name, im, x)); x += w + 14; rowh = max(rowh, im.height*scale)
    if cur: rows.append((cur, rowh))
    for row, rh in rows:
        strip_h = rh + 20
        if ground:
            bgc = tile_bg(width - 12, strip_h, 1)
            # soft sand/grass backdrop so alpha shadows read
            canvas.paste(bgc, (6, y))
        for name, im, x in row:
            big = im.resize((im.width*scale, im.height*scale), Image.NEAREST)
            canvas.alpha_composite(big, (x, y + rh - big.height + 4))
            d.text((x, y + rh + 4), name, fill=(240, 225, 200), font=FT)
        y += strip_h + 8
    return y + 6


def overview():
    secs = []
    trees = [(n, ld('trees_c/%s.png' % n)) for n in ('coconuttree', 'coconuttree_harvested', 'coconuttree_stump', 'mangotree', 'mangotree_harvested', 'mangotree_stump')]
    banana = [(n, ld('trees_c/%s.png' % n)) for n in ('bananatree_0', 'bananatree_1', 'bananatree_2', 'bananatree_3')]
    houses = [(n, ld('buildings_c/%s.png' % n)) for n in ('house', 'house_day', 'bucket', 'crate', 'barrel', 'cart', 'woodpile', 'sacks')]
    player = [(('%s%d' % (d, i)), ld('player_c/player%s%d.png' % (d, i))) for d in ('down', 'left', 'right', 'up') for i in range(4)]
    crops = [(n, ld('crops_c/%s.png' % n)) for n in ('wheat_0', 'wheat_1', 'wheat_2', 'corn_0', 'corn_1', 'corn_2')]
    items = [(os.path.basename(f)[:-4], Image.open(f).convert('RGBA')) for f in sorted(glob.glob(os.path.join(AS, 'items_c/*.png')) + glob.glob(os.path.join(AS, 'items_c/seed/*.png')))]
    W_ = 1500
    canvas = Image.new('RGBA', (W_, 3000), BG + (255,))
    y = 10
    y = draw_section(canvas, y, 'Trees (coconut 48x64 / mango 48x48) x3', trees, 3, W_)
    y = draw_section(canvas, y, 'Banana tree 80x80  (code: _0 stump, _1 sapling, _2 adult w/ fruit, _3 harvested)', banana, 3, W_)
    y = draw_section(canvas, y, 'Buildings + props', houses, 3, W_)
    y = draw_section(canvas, y, 'Player 32x32, 4 dirs x 4 frames', player, 3, W_)
    y = draw_section(canvas, y, 'Crops (wheat 16x16, corn 16x32)', crops, 6, W_)
    y = draw_section(canvas, y, 'Item icons 32x32', items, 3, W_, ground=False)
    canvas = canvas.crop((0, 0, W_, y))
    canvas.convert('RGB').save(os.path.join(OUT, 'elements-overview.png'))


def compare_old_new():
    pairs = [('coconuttree', 'trees'), ('mangotree', 'trees'), ('bananatree_2', 'trees'), ('playerdown1', 'player'), ('playerleft2', 'player'), ('wheat_2', 'crops'), ('corn_2', 'crops')]
    pairs[3] = ('playerdown1', 'player'); pairs[4] = ('playerleft2', 'player')
    newdir = {'trees': 'trees_c', 'player': 'player_c', 'crops': 'crops_c'}
    row_items = []
    for n, d in pairs:
        row_items.append((n, ld('%s/%s.png' % (d, n)), ld('%s/%s.png' % (newdir[d], n))))
    for n in ('axe', 'mango', 'coconut', 'goldcoin'):
        row_items.append((n, ld('items/%s.png' % n), ld('items_c/%s.png' % n)))
    S_ = 3
    Wd = 1500
    canvas = Image.new('RGBA', (Wd, 560), BG + (255,))
    d = ImageDraw.Draw(canvas)
    d.text((10, 6), 'old (top)  vs  C style batch2 (bottom)', fill=(245, 225, 190), font=FT2)
    x = 10
    for n, old, new in row_items:
        sc = 2 if old.width > 60 else 3
        w = max(old.width, new.width)*sc
        if x + w > Wd: break
        for k, im in enumerate((old, new)):
            band = Image.new('RGBA', (w+6, 250), K['grass3'] + (255,))
            canvas.paste(band, (x-3, 34 + k*260))
            big = im.resize((im.width*sc, im.height*sc), Image.NEAREST)
            canvas.alpha_composite(big, (x, 34 + k*260 + 250 - big.height - 4))
        d.text((x, 540), n, fill=(240, 225, 200), font=FT)
        x += w + 14
    canvas.convert('RGB').save(os.path.join(OUT, 'compare-old-vs-new.png'))


def ui_preview():
    names = ['toolbar', 'bagbar', 'heart_full', 'heart_half', 'heart_empty', 'slot_select', 'hud', 'plant_overlay']
    canvas = Image.new('RGBA', (900, 700), K['grass4'] + (255,))
    d = ImageDraw.Draw(canvas)
    y = 8
    for lab, src in (('old', 'ui'), ('new (ui_c)', 'ui_c')):
        d.text((8, y), lab, fill=(245, 235, 210), font=FT2); y += 24
        x = 8; rowh = 0
        for n in names:
            p = os.path.join(AS, src, n + '.png')
            if n == 'hud' and src == 'ui': p = os.path.join(AS, 'textures/hud.png')
            im = Image.open(p).convert('RGBA')
            sc = 2 if im.width > 100 else 3
            big = im.resize((im.width*sc, im.height*sc), Image.NEAREST)
            if x + big.width > 890: x = 8; y += rowh + 8; rowh = 0
            canvas.alpha_composite(big, (x, y)); x += big.width + 10; rowh = max(rowh, big.height)
        y += rowh + 20
    canvas.crop((0, 0, 900, y)).convert('RGB').save(os.path.join(OUT, 'ui-recolor-preview.png'))


# ---------------------------------------------------------------- scene = batch1 terrain + batch2 sprites
def scene():
    import importlib
    sys.argv = sys.argv[:1] + ['--preview-out', os.path.join(OUT, '_work')]
    import gen_terrain_c as G
    import terrain_preview_c as TP
    G.build_atlas()
    out = {}
    for frame in (0, 1):
        base, V, ok = TP.scene(G, frame, None)
        im = base.copy()
        items = []
        T_ = 16
        rng = random.Random(4)
        def spr(rel): return ld(rel if rel.endswith('.png') else rel + '.png')
        wheat = [spr('crops_c/wheat_%d' % i) for i in range(3)]
        corn = [spr('crops_c/corn_%d' % i) for i in range(3)]
        # crops on the furrows (field A wheat, B corn), mixed stages
        for (x, y) in sorted(TP.FIELD):
            if 10 <= y <= 14:
                if (x, y) in TP.FIELD_A and 3 <= x <= 5:
                    st = 2 if y % 2 == 0 else 1
                    items.append((y*T_+15, wheat[st], x*T_, y*T_))
                if (x, y) in TP.FIELD_B and 9 <= x <= 10:
                    st = (x + y) % 3
                    items.append((y*T_+15, corn[st], x*T_, y*T_ - 16))
        hs = spr('buildings_c/house.png')
        hx, hy = TP.HOUSE_PX[0] - 0, TP.HOUSE_PX[1] + 74 - 80 + 3
        items.append((hy + 80 - 10, hs, hx, hy))
        # props around the house
        props = [('barrel', 244, 225), ('bucket', 236, 233), ('crate', 340, 226), ('sacks', 352, 232), ('woodpile', 326, 208), ('cart', 96, 262)]
        for n, x, y in props:
            p_ = spr('buildings_c/%s.png' % n)
            items.append((y + p_.height, p_, x, y))
        # trees: (name, foot x, foot y)
        trees = [('bananatree_2', 48, 124), ('bananatree_2', 96, 122), ('coconuttree', 30, 98), ('coconuttree', 372, 192), ('coconuttree', 218, 318),
                 ('bananatree_1', 124, 136), ('mangotree', 236, 150), ('mangotree_harvested', 336, 124), ('coconuttree_stump', 392, 236),
                 ('bananatree_3', 214, 200), ('mangotree', 30, 300), ('bananatree_0', 150, 280)]
        for n, fx, fy in trees:
            t_ = spr('trees_c/%s.png' % n)
            items.append((fy, t_, fx - t_.width//2, fy - t_.height))
        pl = spr('player_c/playerdown0.png')
        items.append((254, pl, 288, 254 - 31))
        for _, s_, x, y in sorted(items, key=lambda t: t[0]):
            im.alpha_composite(s_, (x, y))
        out[frame] = im
    return out


T_ = 16
T = 16

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    overview(); compare_old_new(); ui_preview()
    sc = scene()
    f0, f1 = sc[0], sc[1]
    f0.save(os.path.join(OUT, 'scene-preview_1x.png'))
    S3 = 3
    b0 = f0.resize((f0.width*S3, f0.height*S3), Image.NEAREST)
    b1 = f1.resize((f1.width*S3, f1.height*S3), Image.NEAREST)
    b0.save(os.path.join(OUT, 'scene-preview.png'))
    b0.convert('RGB').save(os.path.join(OUT, 'scene-preview_anim.gif'), save_all=True, append_images=[b1.convert('RGB')], duration=450, loop=0)
    # scene colour check
    a = np.array(f0); cols = set(map(tuple, a.reshape(-1, 4)[:, :3].tolist()))
    print('scene colours', len(cols), 'off-palette', sum(1 for c in cols if c not in PAL))
