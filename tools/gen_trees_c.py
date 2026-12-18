"""Batch2 trees (C style): coconut 48x64, mango 48x48, banana 80x80 -- same sizes / state files as core/assets/trees.
Plant spec (shared with crops / decor, see c_sprite_kit "plant spec"): greens G0..G7 only (G0 = sparks added by add_sparks,
G7/G6 = outline), depth tiers shift the ramp one step, outline via plant_outline, ground shadow alpha 96.
Foliage is built from real structure (palm: rib + pinnate leaflets lit/shaded per side; banana: veined blade with rib,
lateral veins and tears; mango: clustered leaf strokes with rim light and dark gaps), cast shadow on the ground,
selout outline.  Light comes from the upper left (warm), shadow falls lower right."""
import math, random
from c_sprite_kit import *

G = [K['grass%d' % i] for i in range(9)]
E = [K['earth%d' % i] for i in range(8)]
S = [K['sand%d' % i] for i in range(7)]
GOLD = [K['gold%d' % i] for i in range(3)]
ACC = [K['accent%d' % i] for i in range(7)]   # cream, glow, glowd, orange, pink, white, blue
LIGHT = (-0.55, -0.83)


def bez(p0, p1, p2, t):
    u = 1-t
    return (u*u*p0[0] + 2*u*t*p1[0] + t*t*p2[0], u*u*p0[1] + 2*u*t*p1[1] + t*t*p2[1])


# --------------------------------------------------------------------------------------------- palm frond
def palm_frond(cv, cx, cy, ang, L, droop, ll, cols, rng, step=1.35, gap=0.0):
    """pinnate frond: curved rib, leaflets both sides (lit side towards the light), tapering to the tip."""
    lit, mid, dark, rib = cols
    a = math.radians(ang)
    ex, ey = cx + math.cos(a)*L, cy - math.sin(a)*L
    # control point: bulge up for upright fronds so the tip droops
    c1 = (cx + math.cos(a)*L*.55, cy - math.sin(a)*L*.55 - droop*.8)
    n = int(L/step)
    pts = [bez((cx, cy), c1, (ex, ey + droop*.5), i/n) for i in range(n+1)]
    for i in range(1, n+1):
        t = i/n
        x0, y0 = pts[i-1]; x1, y1 = pts[i]
        tx, ty = x1-x0, y1-y0
        m = math.hypot(tx, ty) or 1
        tx, ty = tx/m, ty/m
        env = math.sin(math.pi*clamp(0.12 + 0.88*t**0.8, 0, 1))
        ln = max(1.5, ll*(0.35 + 0.75*env)*(1 - 0.25*t) + rng.uniform(-.6, .6))
        for side in (-1, 1):
            nx, ny = -ty*side, tx*side
            dx, dy = nx*0.85 + tx*0.45, ny*0.85 + 0.75 + ty*0.25     # pointed forward, drooping
            m2 = math.hypot(dx, dy)
            dx, dy = dx/m2, dy/m2
            ex2, ey2 = x1 + dx*ln, y1 + dy*ln + ln*0.18
            litness = -(dx*LIGHT[0]*-1 + dy*LIGHT[1]*-1)
            top = (dx*LIGHT[0] + dy*LIGHT[1]) < -0.15
            col = mid if top else dark
            if top and rng.random() < .6: col = lit
            if (not top) and t > 0.6 and rng.random() < .3: col = G[6]
            cv.line(x1, y1, ex2, ey2, col)
            # leaflet tip shading
            if top and rng.random() < .35: cv.px(ex2, ey2, mid)
    for i, (x, y) in enumerate(pts):
        cv.px(x, y, rib)


def coconut_tree(fruit=True, seed=3):
    rng = random.Random(seed)
    W, H = 48, 64
    cv = Canvas(W, H)
    base = (23, 63)
    top = (27.5, 23)
    # trunk: curved, tapering, ringed, lit from the left
    ctrl = (21.5, 42)
    n = 90
    for i in range(n+1):
        t = i/n
        x, y = bez(base, ctrl, top, t)
        wd = 2.9 - 1.1*t + (1.3 if t < .09 else 0)
        yy = int(round(y))
        ring = (yy // 2) % 2
        for xx in range(int(round(x-wd)), int(round(x+wd))+1):
            u = (xx - x)/wd
            if u < -0.35: c = E[1] if ring == 0 else E[2]
            elif u < 0.35: c = E[2] if ring == 0 else E[3]
            else: c = E[3] if ring == 0 else E[4]
            cv.px(xx, yy, c)
    # root flare + soil pile
    for dx, c in ((-4, E[2]), (-3, E[2]), (3, E[3]), (4, E[4])):
        cv.px(base[0]+dx, 63, c)
    for dx in range(-3, 4): cv.px(base[0]+dx, 62, E[2] if dx < 1 else E[3])
    # crown shadow knob
    cv.disc(top[0], top[1], 3.2, 2.6, E[3])
    cv.disc(top[0]-1, top[1]-1, 1.6, 1.2, E[2])
    cx, cy = top[0], top[1]-1
    # depth tiers (lit, mid, dark, rib): back = one step darker, front = one step lighter; every tier spans lit/mid/dark = 3 ramp steps
    palette_back = (G[4], G[5], G[6], G[4])
    palette_mid = (G[2], G[3], G[5], G[2])
    palette_front = (G[1], G[2], G[4], G[1])
    # (angle, length, droop, leaflet length, palette)  -- back layer: fronds going up/away, darker
    back = [(105, 17, 6, 5.5, palette_back), (75, 17, 6, 5.5, palette_back), (150, 22, 14, 6, palette_back), (30, 22, 14, 6, palette_back)]
    mid = [(172, 24, 20, 6.5, palette_mid), (8, 24, 20, 6.5, palette_mid), (125, 22, 12, 6, palette_mid), (55, 22, 12, 6, palette_mid)]
    front = [(198, 21, 22, 6, palette_front), (-18, 21, 22, 6, palette_front), (92, 15, 5, 5, palette_front)]
    for ang, L, dr, ll, cols in back + mid + front:
        aj = ang + rng.uniform(-3, 3); Lj = L*rng.uniform(.95, 1.05)
        palm_frond(cv, cx, cy, aj, Lj, dr, ll, cols, rng, step=2.0)
        banana_leaf(cv, cx, cy, aj, Lj*.92, 2.2, dr*.9, (cols[0], cols[1], cols[2], cols[3], cols[0]), rng, tears=False)
    # coconuts under the crown
    if fruit:
        for (ox, oy, r) in ((-3.4, 4.2, 2.8), (2.4, 4.6, 2.8), (-0.4, 6.6, 2.8)):
            cv.disc(cx+ox, cy+oy, r, r, E[4])
            cv.disc(cx+ox-.5, cy+oy-.5, r*.7, r*.7, E[2])
            cv.px(cx+ox-1.5, cy+oy-1.5, E[0])
            cv.px(cx+ox-1, cy+oy-1, S[2])
            cv.px(cx+ox+1, cy+oy+1, E[5])
    return finish_plant(cv, shadow=(27, 62, 13, 2.8))


def stump(W, H, cx, base, w, h, seed, canopy_hint=False):
    cv = Canvas(W, H)
    rng = random.Random(seed)
    top = base - h
    for y in range(top, base+1):
        flare = 1 if y > base-3 else 0
        for x in range(int(cx-w/2-flare), int(cx+w/2+flare)+1):
            u = (x-cx)/(w/2+flare)
            c = E[1] if u < -.45 else E[2] if u < .2 else E[3] if u < .65 else E[4]
            if (y + int(u*2)) % 5 == 0 and rng.random() < .5: c = shade(c, .85)
            cv.px(x, y, c)
    # sawn top face: ellipse with growth rings
    cv.disc(cx, top, w/2+0.5, 2.8, S[2])
    cv.disc(cx, top, w/2-1.2, 1.8, S[1])
    cv.disc(cx, top, w/2-3, 0.9, S[3])
    cv.px(cx-1, top-1, S[0]); cv.px(cx, top-1, S[0])
    # roots
    for dx, c in ((-w//2-2, E[2]), (-w//2-1, E[2]), (w//2+2, E[4]), (w//2+1, E[3])):
        cv.px(cx+dx, base, c)
    # a few bark lines + new sprout
    return cv


def coconut_stump():
    cv = stump(48, 64, 24, 63, 11, 11, 5)
    # tiny sprouts of new palm
    for x, y, c in ((20, 50, G[2]), (21, 49, G[1]), (22, 50, G[3]), (27, 50, G[2]), (26, 49, G[1])):
        pass
    return finish_plant(cv, shadow=(27, 63, 11, 2.2), spark=False)


# --------------------------------------------------------------------------------------------- mango
def mango_tree(fruit=True, seed=11):
    rng = random.Random(seed)
    W, H = 48, 48
    cv = Canvas(W, H)
    # trunk + forks
    for y in range(47, 28, -1):
        t = (47-y)/19
        wd = 3.1 - 1.0*t + (1.4 if y > 44 else 0)
        cx = 24 + math.sin(t*2.2)*.8
        for x in range(int(round(cx-wd)), int(round(cx+wd))+1):
            u = (x-cx)/wd
            c = E[1] if u < -.45 else E[2] if u < .15 else E[3] if u < .6 else E[4]
            if (y*3 + x) % 7 == 0: c = shade(c, .82)
            cv.px(x, y, c)
    for (x0, y0, x1, y1) in ((24, 34, 15, 25), (24, 33, 33, 24), (24, 31, 24, 21)):
        for i in range(14):
            t = i/13
            x, y = x0+(x1-x0)*t, y0+(y1-y0)*t
            cv.px(x, y, E[2]); cv.px(x+1, y, E[3])
    # canopy: lumpy cluster layout, painted back->front (by y) with lit crescents
    centers = []
    for (cx, cy, r) in ((24, 15, 8.5), (14, 20, 7), (33, 20, 7.5), (19, 12, 6.5), (30, 12, 6.5), (24, 22, 7.5), (9, 25, 5), (39, 26, 5.3),
                        (16, 27, 6), (31, 28, 6), (24, 8, 5.5), (12, 15, 5)):
        centers.append((cx + rng.uniform(-1, 1), cy + rng.uniform(-1, 1), r))
    centers.sort(key=lambda c: c[1] + c[2]*.1)
    for (cx, cy, r) in centers:
        # full 6-step ramp per leaf cluster, shifted towards the light: shade G5 > half-shade G4 > base G3 > light G2 > high G1
        cv.disc(cx, cy, r, r*.88, G[5])
        cv.disc(cx-r*.1, cy-r*.12, r*.93, r*.78, G[4])
        cv.disc(cx-r*.18, cy-r*.2, r*.84, r*.68, G[3])
        cv.disc(cx-r*.3, cy-r*.35, r*.58, r*.46, G[2])
        cv.disc(cx-r*.4, cy-r*.48, r*.3, r*.22, G[1])
        # leaf strokes: drooping 2px dabs on the lit rim
        for k in range(int(r*1.6)):
            ang = rng.uniform(math.pi*.95, math.pi*1.75)     # upper-left arc (screen y up = negative)
            rr = r*rng.uniform(.5, .95)
            x, y = cx + math.cos(ang)*rr, cy + math.sin(ang)*rr*.85
            col = G[1] if rng.random() < .5 else G[2]
            cv.px(x, y, col); cv.px(x+1, y+1, G[3])
        # dark leaf-gap marks on the shaded lower right
        for k in range(int(r*1.2)):
            ang = rng.uniform(-.15, math.pi*.75)
            rr = r*rng.uniform(.45, .92)
            x, y = cx + math.cos(ang)*rr, cy + math.sin(ang)*rr*.85
            cv.px(x, y, G[6]); cv.px(x-1, y, G[5])
    # ragged lower edge: dangling leaf tips
    for x in range(6, 42):
        for y in range(40, 24, -1):
            if cv.opaque(x, y):
                if hh(x, y, seed) % 3 == 0 and not cv.opaque(x, y+1) and y < 36:
                    cv.px(x, y+1, G[5]); cv.px(x, y+2, G[6]) if hh(x, 2, seed) % 2 else None
                break
    if fruit:
        for (x, y) in ((11, 27), (19, 31), (29, 31), (36, 27), (25, 25), (15, 21)):
            cv.px(x, y-1, E[3]); cv.px(x, y-2, E[3])
            # mango: 3x4 oval, orange->red gradient
            for dy in range(4):
                for dx in range(3):
                    if (dx, dy) in ((0, 0), (2, 3)): continue
                    c = ACC[3] if dy < 2 else K['roof1']
                    if (dx, dy) == (0, 1): c = K['gold1']
                    if (dx, dy) == (1, 1): c = ACC[3]
                    cv.px(x-1+dx, y+dy, c)
            cv.px(x-1, y+1, K['gold0'])
    return finish_plant(cv, shadow=(28, 46, 15, 2.6))


def mango_stump():
    cv = stump(48, 48, 24, 47, 9, 9, 8)
    return finish_plant(cv, shadow=(27, 47, 10, 2), spark=False)


# --------------------------------------------------------------------------------------------- banana
def banana_leaf(cv, bx, by, ang, L, wmax, droop, cols, rng, tears=True):
    """broad blade: curved midrib, blade edge = width envelope, lateral veins angled to the tip, torn slits."""
    lit, mid, dark, rib, vein = cols
    a = math.radians(ang)
    ex, ey = bx + math.cos(a)*L, by - math.sin(a)*L
    c1 = (bx + math.cos(a)*L*.5, by - math.sin(a)*L*.5 - droop)
    n = int(L*1.2)
    pts = [bez((bx, by), c1, (ex, ey + droop*.6), i/n) for i in range(n+1)]
    # blade as stacked cross-sections so we can colour by side and vein
    for i in range(1, n+1):
        t = i/n
        x0, y0 = pts[i-1]; x1, y1 = pts[i]
        tx, ty = x1-x0, y1-y0
        m = math.hypot(tx, ty) or 1
        tx, ty = tx/m, ty/m
        nx, ny = -ty, tx
        w = wmax*math.sin(math.pi*clamp(t**0.75, 0, 1))**0.8
        w = max(w, 0.0)
        steps = int(w*2+1)
        for s in range(-steps, steps+1):
            f = s/ max(steps, 1)
            x, y = x1 + nx*w*f, y1 + ny*w*f
            # the side facing light is lit
            sidelit = (nx*f*LIGHT[0] + ny*f*LIGHT[1]) < 0
            c = mid if sidelit else dark
            if abs(f) > .78: c = dark if not sidelit else mid
            elif sidelit and abs(f) < .5: c = mid
            if sidelit and abs(f) > .15 and abs(f) < .45 and i % 4 in (0, 1): c = lit
            cv.px(x, y, c)
            cv.px(x+.5, y, c)
        # lateral veins every 3rd step: light line toward the edge
        if i % 3 == 0 and w > 1.5:
            for side in (-1, 1):
                vx = x1 + (nx*side*.8 + tx*.55)*w
                vy = y1 + (ny*side*.8 + ty*.55)*w
                litv = (nx*side*LIGHT[0] + ny*side*LIGHT[1]) < 0
                cv.line(x1, y1, vx, vy, vein if litv else ramp_down(dark))
    for (x, y) in pts:
        cv.px(x, y, rib)
    # tears: erase small slits from the edge toward the rib on larger leaves
    if tears:
        for k in range(3):
            i = rng.randrange(int(n*.3), int(n*.85))
            x1, y1 = pts[i]
            x0, y0 = pts[i-1]
            tx, ty = x1-x0, y1-y0
            m = math.hypot(tx, ty) or 1
            nx, ny = -ty/m, tx/m
            side = rng.choice((-1, 1))
            w = wmax*math.sin(math.pi*clamp((i/n)**0.75, 0, 1))**0.8
            for j in range(int(w*.45), int(w)+2):
                xx, yy = x1 + nx*side*j + tx/m*0.6*j*.3, y1 + ny*side*j
                cv.px(xx, yy, (0, 0, 0), 0)


def bunch(cv, x, y, big=True):
    """hanging banana bunch: stalk, 3 hands of curved bananas (2px wide), purple bud at the end."""
    for j in range(4): cv.px(x, y-j+1, E[3]); cv.px(x+1, y-j+1, E[4])
    ys = y + 3
    for h in range(3):
        n = 5 if h < 2 else 4
        for k in range(n):
            bx = x - 5 + k*2 + (h % 2)
            for j in range(6):
                off = 1 if j >= 4 else 0
                col = GOLD[0] if k == 0 else GOLD[1]
                if k == n-1: col = GOLD[2]
                if j == 0: col = G[2]
                if j == 5: col = E[3]
                cv.px(bx+off, ys+j, col)
                if k < n-1 and j in (1, 2, 3): cv.px(bx+off+1, ys+j, GOLD[1] if k == 0 else GOLD[2])
        ys += 4
    for (dx, dy, c) in ((0, 0, K['accent4']), (1, 0, K['accent4']), (-1, 1, K['roof2']), (0, 1, K['accent4']), (1, 1, K['roof2']), (0, 2, K['roof2']), (1, 2, K['roof2'])):
        cv.px(x+dx, ys+dy, c)


def banana_tree(state, seed=21):
    rng = random.Random(seed + (sum(map(ord, state)) % 8))
    W, H = 80, 80
    cv = Canvas(W, H)
    cx, base = 40, 79
    leaf_pal = [(G[1], G[2], G[4], G[1], G[1]), (G[2], G[3], G[5], G[1], G[2]), (G[4], G[5], G[6], G[3], G[3])]   # (lit, mid, dark, rib, vein): front / mid / back tier
    def pseudostem(top_y, wd):
        for y in range(top_y, base+1):
            t = (y-top_y)/max(1, base-top_y)
            w = wd + (1.2*t)
            for x in range(int(round(cx-w)), int(round(cx+w))+1):
                u = (x-cx)/w
                c = G[1] if u < -.5 else G[2] if u < 0 else G[3] if u < .4 else G[4] if u < .8 else G[5]
                # layered leaf sheaths: darker bands
                if (y + (3 if u > 0 else 0)) % 7 == 0: c = ramp_down(c, 2)
                cv.px(x, y, c)
        cv.px(cx+int(wd)+1, base, G[6])
    if state == 'stump':
        # cut pseudostem + pup shoot
        pseudostem(base-12, 5)
        cv.disc(cx, base-12, 5.8, 2.6, G[1]); cv.disc(cx, base-12, 3.8, 1.5, S[0]); cv.px(cx, base-12, S[1])
        # pup
        for i in range(10):
            cv.px(cx+9, base-i, G[2]); cv.px(cx+10, base-i, G[4])
        palm = leaf_pal[0]
        banana_leaf(cv, cx+9, base-10, 50, 11, 3.4, 3, palm, rng, tears=False)
        banana_leaf(cv, cx+9, base-10, 125, 10, 3.2, 3, leaf_pal[1], rng, tears=False)
        return finish_plant(cv, shadow=(cx+5, base-1, 14, 2.4))
    if state == 'sapling':
        pseudostem(base-17, 2.2)
        spec = [(60, 17, 4.5, 5), (120, 17, 4.5, 5), (92, 15, 4, 3), (28, 15, 3.8, 7), (152, 15, 3.8, 7)]
        for ang, L, w, dr in spec:
            banana_leaf(cv, cx, base-17, ang + rng.uniform(-4, 4), L, w, dr, leaf_pal[rng.choice([0, 1])], rng, tears=False)
        return finish_plant(cv, shadow=(cx+4, base-1, 11, 2.2))
    # adult / harvested
    top = 46
    for ang, L, w, dr, k in ((88, 24, 3.4, 3, 2), (122, 24, 3.8, 10, 2), (58, 24, 3.8, 10, 2)):
        banana_leaf(cv, cx, top, ang + rng.uniform(-3, 3), L, w, dr, leaf_pal[k], rng)
    pseudostem(top, 4.0)
    if state == 'adult':
        bunch(cv, cx+3, top+3)
    else:
        cv.line(cx+3, top+1, cx+3, top+8, E[3]); cv.px(cx+4, top+8, E[4]); cv.px(cx+3, top+9, K['roof2']); cv.px(cx+3, top+10, K['roof2'])
    for ang, L, w, dr, k in ((178, 34, 4.8, 22, 1), (2, 34, 4.8, 22, 1), (140, 30, 4.4, 16, 0), (40, 30, 4.4, 16, 0), (100, 22, 3.8, 6, 0)):
        banana_leaf(cv, cx, top-1, ang + rng.uniform(-3, 3), L, w, dr, leaf_pal[k], rng)
    return finish_plant(cv, shadow=(cx+6, base-1, 17, 3))


if __name__ == '__main__':
    import os, sys
    out = os.path.expanduser('~/workspace/goals/oasis/files/map-styles/batch2/_work')
    os.makedirs(out, exist_ok=True)
    items = [coconut_tree(True), coconut_tree(False), coconut_stump(), mango_tree(True), mango_tree(False), mango_stump(),
             banana_tree('stump'), banana_tree('sapling'), banana_tree('adult'), banana_tree('harvested')]
    rows=[items[:6],items[6:]]
    sheet = Image.new('RGBA', (6*84+8, 2*84+8), (110, 130, 90, 255))
    for r,row in enumerate(rows):
        x=4
        for im in row:
            sheet.alpha_composite(im, (x, r*84+84-im.height)); x += im.width+4
    sheet = sheet.resize((sheet.width*4, sheet.height*4), Image.NEAREST)
    sheet.save(os.path.join(out, 'trees_dev.png'))
