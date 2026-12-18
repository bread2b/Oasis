"""Batch2 element generator (C style, downgraded): house + props, player recolour, crops, item icons, UI recolour.
Trees live in gen_trees_c.py.  Everything is quantised to tools/oasis_palette_c.txt (only exception: ground shadows,
palette colour at alpha 96).  Outlines are role_outline (c_sprite_kit: fixed role colours, luma 45-70), never black.
Usage: python3 tools/gen_elements_c.py [--out core/assets] [--preview-out <batch2 dir>]   (no -I: imports sibling modules)"""
import os, sys, math, random, argparse
from c_sprite_kit import *
import gen_trees_c as GT

ap = argparse.ArgumentParser()
REPO = os.path.dirname(HERE)
ap.add_argument('--out', default=os.path.join(REPO, 'core/assets'))
ap.add_argument('--preview-out', default=os.path.expanduser('~/workspace/goals/oasis/files/map-styles/batch2'))
ARGS = ap.parse_args() if __name__ == '__main__' else ap.parse_args([])

G = [K['grass%d' % i] for i in range(9)]
E = [K['earth%d' % i] for i in range(8)]
S = [K['sand%d' % i] for i in range(7)]
R = [K['roof%d' % i] for i in range(3)]
GOLD = [K['gold%d' % i] for i in range(3)]
ST = [K['stone%d' % i] for i in range(4)]
STEEL = [K['steel%d' % i] for i in range(3)]
A = [K['accent%d' % i] for i in range(7)]       # cream, glow, glowd, orange, pink, white, blue
W = [K['water%d' % i] for i in range(9)]
DUST = [K['dust0'], K['dust1']]


def sphere(cv, cx, cy, rx, ry, ramp, light=(-0.55, -0.6)):
    """banded lambert shading, ramp = lit -> dark colours"""
    n = len(ramp)
    for y in range(int(cy-ry-1), int(cy+ry+2)):
        for x in range(int(cx-rx-1), int(cx+rx+2)):
            u, v = (x-cx)/rx, (y-cy)/ry
            if u*u + v*v <= 1.0:
                z = math.sqrt(max(0, 1-u*u-v*v))
                l = (u*light[0] + v*light[1] + z*.75)           # -.. +
                t = clamp(1 - (l + .35)/1.25, 0, .999)
                cv.px(x, y, ramp[int(t*n)])


# ------------------------------------------------------------------------------------------------ house
def house(lit=True):
    Wd, H = 80, 80
    cv = Canvas(Wd, H)
    ROOF_TOP, EAVE, WALL_B = 14, 44, 72
    # foundation stones
    for y in range(WALL_B-3, WALL_B+5):
        for x in range(8, 72):
            c = ST[1] if ((x + (y//3)*5) // 6) % 2 else ST[2]
            if y == WALL_B-3: c = ST[0]
            if y >= WALL_B+3: c = ST[3]
            cv.px(x, y, c)
    # walls: vertical planks
    for y in range(EAVE-2, WALL_B-3):
        for x in range(9, 71):
            k = (x - 9) % 6
            c = E[1] if k < 2 else E[2] if k < 5 else E[3]
            if x < 14: c = shade(c, 1.0)
            if y < EAVE+3: c = shade(c, .72)        # roof shadow on the top of the wall
            if (y + (x-9)//6 * 3) % 11 == 0 and k in (1, 2): c = shade(c, .8)   # wood grain nicks
            cv.px(x, y, c)
    # right side darker (light from the left)
    for y in range(EAVE-2, WALL_B-3):
        for x in range(62, 71): cv.px(x, y, shade(cv.get(x, y)[:3], .8))
    # roof: trapezoid, shingle rows
    def roof_x(y):
        t = (y-ROOF_TOP)/(EAVE-ROOF_TOP)
        return 18 - 17*t, 62 + 17*t
    for y in range(ROOF_TOP, EAVE+1):
        x0, x1 = roof_x(y)
        row = (y-ROOF_TOP)//5
        for x in range(int(round(x0)), int(round(x1))+1):
            off = 4 if row % 2 else 0
            kx = (x + off) % 8
            t = (y-ROOF_TOP)/(EAVE-ROOF_TOP)
            base = R[0] if t < .22 else R[1] if t < .72 else R[2]
            if (y-ROOF_TOP) % 5 == 4: base = shade(base, .72)      # shingle lower edge
            elif kx == 0: base = shade(base, .8)                    # vertical joint
            elif kx in (1, 2) and (y-ROOF_TOP) % 5 == 0: base = shade(base, 1.12)
            if x > 50: base = shade(base, .88)                       # right half in shade
            cv.px(x, y, base)
    # ridge cap + eave shadow line
    for x in range(18, 63): cv.px(x, ROOF_TOP, R[0]); cv.px(x, ROOF_TOP+1, shade(R[0], .95))
    x0, x1 = roof_x(EAVE)
    for x in range(int(x0), int(x1)+1): cv.px(x, EAVE, E[5]); cv.px(x, EAVE+1, E[6])
    # chimney (stone), sits on the right slope, drawn over the roof
    for y in range(2, 30):
        for x in range(53, 62):
            c = ST[1] if (x < 57) else ST[2]
            if (y + (x//3)) % 4 == 0: c = shade(c, .78)
            if x == 53: c = ST[0]
            cv.px(x, y, c)
    for x in range(52, 63): cv.px(x, 2, ST[0]); cv.px(x, 3, ST[2])
    # smoke: soft puffs drifting up-right
    for (sx, sy, r, c) in ((57, -1, 2.2, DUST[0]), (60, -5, 2.6, DUST[0]), (64, -9, 3, ST[0])):
        pass
    # window + door
    def window(x0, y0, w, h):
        for y in range(y0-2, y0+h+2):
            for x in range(x0-2, x0+w+2): cv.px(x, y, E[5])
        for y in range(y0, y0+h):
            for x in range(x0, x0+w):
                if lit:
                    t = (y-y0)/h
                    c = A[1] if t < .35 else A[2] if t < .8 else K['glint1']
                    if x < x0+2 and y < y0+h-2: c = A[1] if t < .6 else A[2]
                else:
                    c = W[5] if (x-x0)+(y-y0) > w-2 else W[4]
                cv.px(x, y, c)
        cv.rect(x0+w//2, y0, x0+w//2, y0+h-1, E[4])      # muntins
        cv.rect(x0, y0+h//2, x0+w-1, y0+h//2, E[4])
        cv.rect(x0-3, y0+h+2, x0+w+2, y0+h+2, E[1])         # sill
        cv.rect(x0-3, y0+h+3, x0+w+2, y0+h+3, E[6])
        cv.rect(x0-2, y0-2, x0+w+1, y0-2, E[3])             # lintel light
    window(15, 52, 10, 9)
    window(55, 52, 10, 9)
    # door with step
    for y in range(56, WALL_B-3):
        for x in range(34, 47):
            k = (x-34) % 4
            c = E[3] if k < 2 else E[4]
            if y < 59: c = E[5]
            cv.px(x, y, c)
    for y in range(55, WALL_B-3): cv.px(33, y, E[6]); cv.px(47, y, E[6])
    cv.rect(33, 55, 47, 55, E[5])
    cv.px(44, 64, GOLD[0]); cv.px(44, 65, GOLD[1])      # handle
    for x in range(31, 50): cv.px(x, WALL_B-3, S[3]); cv.px(x, WALL_B-2, S[4])
    # lantern glow patch by the door
    if lit:
        cv.px(49, 58, A[1]); cv.px(49, 59, A[2]); cv.px(50, 58, A[2])
    im = shadow_small(role_outline(cv), dx=3, reach=3)       # style spec: every standing world sprite casts the E7 alpha-96 shadow
    # smoke after outline (soft, no outline): cream/dust puffs
    p = im.load()
    for (sx, sy, r, c) in ((56, 1, 2.0, ST[0]), (59, -3, 2.6, ST[0]), (63, -7, 3.2, DUST[0])):
        pass
    cv2 = Canvas(Wd, H)
    cv2.im = im; cv2.p = im.load(); cv2.d = ImageDraw.Draw(im)
    return im


def house_with_smoke(lit=True):
    # canvas has no spare rows above the chimney in the 80x80 layout, so smoke is drawn in the lower-alpha overlay
    im = house(lit)
    cv = Canvas(80, 80); cv.im = im; cv.p = im.load(); cv.d = ImageDraw.Draw(im)
    puffs = [(58, 0, 1.6, ST[0]), (60, -2, 1.2, ST[0])]
    return im


# ------------------------------------------------------------------------------------------------ props
def prop_bucket():
    cv = Canvas(16, 16)
    for y in range(5, 14):
        t = (y-5)/8
        hw = 4.2 + 1.2*t
        for x in range(int(round(8-hw)), int(round(8+hw))+1):
            u = (x-8)/hw
            c = E[1] if u < -.4 else E[2] if u < .2 else E[3] if u < .6 else E[4]
            if (x + 1) % 3 == 0: c = shade(c, .85)
            cv.px(x, y, c)
    for y in (7, 11):
        for x in range(3, 14):
            if cv.opaque(x, y): cv.px(x, y, STEEL[0] if x < 9 else STEEL[1])
    for x in range(4, 13): cv.px(x, 5, W[1] if x < 8 else W[3])         # water surface
    for x in range(5, 12): cv.px(x, 4, STEEL[1])
    cv.px(6, 5, W[0]); cv.px(7, 5, A[0])
    cv.px(3, 4, STEEL[1]); cv.px(2, 3, STEEL[1]); cv.px(13, 4, STEEL[1]); cv.px(14, 3, STEEL[1])
    for x in range(5, 12): cv.px(x, 2, STEEL[0] if x < 8 else STEEL[1])   # handle arc
    cv.px(4, 3, STEEL[1]); cv.px(12, 3, STEEL[2])
    im = role_outline(cv)
    return ground_shadow(im, 10, 14, 6, 1.4)


def prop_crate():
    cv = Canvas(16, 16)
    for y in range(3, 15):
        for x in range(2, 14):
            c = E[1] if y < 5 else E[2]
            if x > 10: c = E[3]
            cv.px(x, y, c)
    for i in range(12):                                   # frame
        for (x, y) in ((2+i, 3), (2+i, 14), (2, 3+i), (13, 3+i)):
            cv.px(x, y, E[4] if x > 10 or y == 14 else E[3])
    for i in range(9):                                     # diagonal brace
        cv.px(4+i, 5+i, E[4]); cv.px(5+i, 5+i, E[3])
    for (x, y) in ((3, 4), (12, 4), (3, 13), (12, 13)): cv.px(x, y, STEEL[0])
    for x in range(3, 13): cv.px(x, 4, E[0] if x < 8 else E[1])
    im = role_outline(cv)
    return ground_shadow(im, 9, 15, 7, 1.2)


def prop_barrel():
    cv = Canvas(16, 20)
    for y in range(3, 18):
        t = (y-3)/14
        hw = 4.4 + 2.2*math.sin(math.pi*t)
        for x in range(int(round(8-hw)), int(round(8+hw))+1):
            u = (x-8)/hw
            c = E[1] if u < -.5 else E[2] if u < -.05 else E[3] if u < .5 else E[4]
            if int(x+8) % 4 == 0: c = shade(c, .85)
            cv.px(x, y, c)
    for y in (6, 14):
        for x in range(2, 15):
            if cv.opaque(x, y): cv.px(x, y, STEEL[0] if x < 8 else STEEL[1] if x < 12 else STEEL[2])
            if cv.opaque(x, y+1): cv.px(x, y+1, STEEL[1] if x < 10 else STEEL[2])
    for x in range(5, 12): cv.px(x, 3, E[0] if x < 8 else E[1])
    cv.disc(8, 3, 3.6, 1.5, E[1]); cv.disc(7.5, 3, 2.4, 1, E[0])
    im = role_outline(cv)
    return ground_shadow(im, 10, 18, 8, 1.5)


def prop_cart():
    cv = Canvas(32, 20)
    # tub
    pts = [(5, 5), (24, 5), (21, 13), (8, 13)]
    cv.poly(pts, E[2])
    for y in range(5, 14):
        for x in range(5, 25):
            if cv.get(x, y)[3]:
                t = (y-5)/9
                c = E[1] if y == 5 else E[2] if t < .55 else E[3]
                if x > 20: c = E[3]
                if (x*2 + y) % 6 == 0 and y > 6: c = shade(c, .85)
                cv.px(x, y, c)
    for x in range(5, 25): cv.px(x, 5, E[0]); cv.px(x, 6, E[1])
    # handles + front brace
    cv.line(24, 7, 31, 12, E[3]); cv.line(24, 8, 31, 13, E[4])
    cv.line(8, 13, 5, 16, E[4]); cv.line(21, 13, 24, 16, E[4])
    # wheel (front-left)
    sphere(cv, 9, 15, 4, 4, [STEEL[0], STEEL[1], STEEL[2], E[5]])
    cv.disc(9, 15, 2, 2, E[4]); cv.px(9, 15, STEEL[0]); cv.px(8, 14, E[2])
    # hay/wheat load
    for x in range(7, 23):
        h = 2 + (hh(x, 3) % 3)
        for k in range(h): cv.px(x, 4-k, S[1] if (x+k) % 3 else S[0])
    im = role_outline(cv)
    return ground_shadow(im, 17, 18, 13, 1.6)


def prop_woodpile():
    cv = Canvas(24, 16)
    rows = [(1, 4, 5), (3, 9, 4), (1, 14, 5)]
    pos = []
    for r, y in enumerate((11, 6, 1)):
        n = 5 - r
        for i in range(n):
            pos.append((3 + i*4.4 + (r*2.2), y + 3))
    for (x, y) in pos[::-1]:
        cv.disc(x, y, 2.9, 2.9, E[3])
        cv.disc(x, y, 2.1, 2.1, S[2])
        cv.disc(x, y, 1.1, 1.1, S[3])
        cv.px(x-1, y-1, S[0]); cv.px(x+2, y+1, E[5])
    im = role_outline(cv)
    return ground_shadow(im, 14, 14, 11, 1.5)


def prop_sacks():
    cv = Canvas(16, 16)
    def sack(cx, by, w, h):
        for y in range(by-h, by+1):
            t = (y-(by-h))/h
            hw = w*(.55 + .45*math.sin(math.pi*min(1, t*1.05+.1)*.9)) / 2
            for x in range(int(round(cx-hw)), int(round(cx+hw))+1):
                u = (x-cx)/max(hw, .1)
                c = S[1] if u < -.3 else S[2] if u < .3 else S[3]
                if y < by-h+3: c = S[2] if u < 0 else S[3]
                cv.px(x, y, c)
        for x in range(int(cx-2), int(cx+3)): cv.px(x, by-h, S[4])
        cv.px(cx, by-h-1, S[4]); cv.px(cx-1, by-h-1, S[3]); cv.px(cx+1, by-h-1, S[4])
        cv.line(cx-2, by-h+2, cx+2, by-h+2, E[1])                     # tie
    sack(5, 14, 9, 8)
    sack(11, 14, 8, 7)
    sack(8, 8, 8, 6)
    im = role_outline(cv)
    return ground_shadow(im, 10, 14, 8, 1.3)


# ------------------------------------------------------------------------------------------------ player (recolour of the old 16-colour frames, same skeleton)
OLD_MAP = {
    (0, 0, 0): 'line', (168, 115, 72): 'hair', (139, 90, 54): 'hairD', (247, 217, 196): 'skin', (231, 189, 167): 'skinD',
    (251, 242, 54): 'shirt', (206, 199, 45): 'shirtD', (191, 184, 42): 'shirtD', (203, 219, 252): 'pants',
    (164, 178, 206): 'pantsD', (171, 184, 211): 'pantsD', (156, 169, 196): 'pantsD',
    (143, 86, 59): 'shoe', (102, 57, 49): 'shoeD', (90, 57, 36): 'shoeD', (199, 154, 134): 'skinD',
}
NEW = {'hair': E[3], 'hairD': E[4], 'skin': K['roof0'], 'skinD': K['roof1'], 'shirt': GOLD[1], 'shirtD': GOLD[2],
       'pants': ST[0], 'pantsD': ST[1], 'shoe': E[4], 'shoeD': E[5]}
HILITE = {'hair': E[1], 'skin': S[2], 'shirt': GOLD[0], 'pants': A[5]}


def recolor_player(src):
    a = np.array(Image.open(src).convert('RGBA'))
    h, w = a.shape[:2]
    reg = [[None]*w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            if a[y, x, 3] == 0: continue
            c = tuple(int(v) for v in a[y, x, :3])
            if c not in OLD_MAP:                       # unknown: nearest known
                c = min(OLD_MAP, key=lambda k: sum((k[i]-c[i])**2 for i in range(3)))
            reg[y][x] = OLD_MAP[c]
    out = Canvas(w, h)
    def at(x, y): return reg[y][x] if 0 <= x < w and 0 <= y < h else None
    for y in range(h):
        for x in range(w):
            r = reg[y][x]
            if r is None or r == 'line': continue
            c = NEW[r]
            # rim light: lit region pixel whose upper/left neighbour is outline or empty
            if r in HILITE and (at(x, y-1) in (None, 'line') or at(x-1, y) in (None, 'line')) and at(x, y+1) == r:
                c = HILITE[r]
            out.px(x, y, c)
    # outline = role colours E5 (lit edge) / E6 (shade edge), keeps the old silhouette thickness
    for y in range(h):
        for x in range(w):
            if reg[y][x] != 'line': continue
            best = None
            for dx, dy in ((0, 1), (1, 0), (-1, 0), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
                r = at(x+dx, y+dy)
                if r not in (None, 'line'):
                    c = NEW[r]
                    if best is None or lum(c) < lum(best): best = c
            lit = at(x-1, y) is None or at(x, y-1) is None            # silhouette edge facing the upper-left light
            out.px(x, y, E[5] if lit else E[6])                      # style spec: role outline colours (never black, luma 45-70)
    im = out.im
    # soft contact shadow only on empty pixels under the feet
    ys = np.where(a[..., 3].any(axis=1))[0]
    xs = np.where(a[..., 3].any(axis=0))[0]
    ground_shadow(im, (xs.min()+xs.max())/2 + 1, ys.max()-0.3, 8, 1.5)
    return im


# ------------------------------------------------------------------------------------------------ crops (16x16 wheat, 16x32 corn)
# Plant spec: blades/leaves are 2px thick (left/top pixel lit G2, right/bottom shade G4, root pixel G5, tip G1), upper-left light,
# outline + alpha-96 shadow from finish_plant.  No 1px noise lines: every blade keeps >=1px gap so the outline reads.
def blade(cv, x0, y0, x1, y1, bow=0):
    """1px blade from root (x0,y0) to tip (x1,y1): root G5 > G3 > G2 > tip G1 (one ramp step per third)."""
    n = int(max(abs(x1-x0), abs(y1-y0)))
    for i in range(n+1):
        t = i/max(n, 1)
        x = x0 + (x1-x0)*t + bow*math.sin(math.pi*t)
        y = y0 + (y1-y0)*t
        cv.px(x, y, G[5] if t < .2 else G[3] if t < .5 else G[2] if t < .85 else G[1])


def clump(cv, x0, x1, y):
    """shaded soil-level mass the blades grow from: G4 on top, G5 underneath (lit from the upper left)."""
    for x in range(x0, x1+1):
        cv.px(x, y, G[4] if x < x1 - 1 else G[5]); cv.px(x, y+1, G[5])


def leaf(cv, sx, sy, side, length, lift, droop):
    """corn leaf arching away from the stalk at (sx, sy): rises, then droops.  Upper edge lit (G2 / G1 on the left side), lower edge shade."""
    for i in range(length+1):
        t = i/length
        x = sx + side*(1 + t*length)
        y = sy - lift*t + droop*t*t
        top, bot = (G[1], G[3]) if side < 0 else (G[2], G[4])
        if i == length: bot = None
        cv.px(x, y, top)
        if bot and i > 0: cv.px(x, y+1, bot)


def wheat(stage):
    cv = Canvas(16, 16)
    if stage == 0:                      # sprout: three short blades
        for (x0, x1, y1, bow) in ((5, 3, 9, -.5), (8, 8, 7, 0), (11, 12, 9, .5)):
            blade(cv, x0, 14, x1, y1, bow)
        clump(cv, 4, 12, 14)
    elif stage == 1:                    # green tillers
        for (x0, x1, y1, bow) in ((3, 1, 8, -1), (5, 4, 4, -.5), (8, 8, 2, 0), (10, 11, 4, .5), (12, 14, 8, 1)):
            blade(cv, x0, 14, x1, y1, bow)
        clump(cv, 2, 13, 14)
    else:                               # golden ears on straw stalks, green blades at the foot
        for (x0, x1, ytop) in ((3, 2, 4), (6, 5, 2), (9, 10, 3), (12, 13, 5)):
            for y in range(ytop+4, 15):                  # straw stalk, 1px: lit (S3) upper part, shade (S5) at the foot
                t = (14-y)/max(1, 14-ytop-4)
                cv.px(x0 + (x1-x0)*t, y, S[5] if y > 11 else S[3])
            for k in range(5):                           # ear: 2px wide, left px lit, right px shade, grain notches
                yy = ytop + k
                cv.px(x1, yy, GOLD[0] if k % 2 == 0 else GOLD[1])
                cv.px(x1+1, yy, GOLD[1] if k % 2 == 0 else GOLD[2])
            cv.px(x1, ytop-1, S[1]); cv.px(x1, ytop-2, S[0])   # awn
        blade(cv, 1, 14, 0, 10, -.5); blade(cv, 14, 14, 15, 10, .5)
        clump(cv, 1, 14, 14)
    return finish_plant(cv, shadow='small', spark=stage < 2)


def corn(stage):
    cv = Canvas(16, 32)
    cx = 7
    if stage == 0:                      # sprout
        for (x1, y1, bow) in ((3, 22, -1), (11, 22, 1), (7, 19, 0)):
            blade(cv, cx, 30, x1, y1, bow)
        clump(cv, 5, 10, 30)
    else:
        top = 15 if stage == 1 else 5
        for y in range(top, 31):                         # stalk: lit left px, shade right px, node every 6px
            node = (y - top) % 6 == 5
            cv.px(cx, y, G[1] if node else G[2]); cv.px(cx+1, y, G[3] if node else G[4])
        if stage == 1:
            for (yb, side, ln, lift, dr) in ((29, -1, 6, 8, 10), (26, 1, 6, 8, 10), (22, -1, 6, 8, 9), (19, 1, 5, 8, 9), (16, -1, 4, 6, 6)):
                leaf(cv, cx + (1 if side > 0 else 0), yb, side, ln, lift, dr)
        else:
            for (yb, side, ln, lift, dr) in ((30, -1, 7, 8, 11), (28, 1, 7, 8, 11), (24, -1, 7, 9, 11), (21, 1, 7, 9, 11), (17, -1, 6, 9, 10), (14, 1, 6, 9, 10), (10, -1, 5, 8, 8), (8, 1, 5, 8, 8)):
                leaf(cv, cx + (1 if side > 0 else 0), yb, side, ln, lift, dr)
            for (side, yy) in ((-1, 14), (1, 19)):         # cobs: husk (lit left / shade right), kernels peeking at the tip
                bx = cx - 2 if side < 0 else cx + 3
                for k in range(6):
                    cv.px(bx, yy+k, G[2] if side < 0 else G[3]); cv.px(bx+1, yy+k, G[4] if side < 0 else G[5])
                cv.px(bx, yy-1, GOLD[0]); cv.px(bx+1, yy-1, GOLD[1]); cv.px(bx, yy-2, GOLD[1]); cv.px(bx+1, yy-2, S[1])
            for (dx, dy, c) in ((0, -1, S[0]), (1, -1, S[1]), (-1, 0, S[1]), (2, 0, S[2]), (0, -2, S[0]), (1, -2, S[1]), (0, -3, S[0])):   # tassel
                cv.px(cx+dx, top+dy, c)
        clump(cv, 5, 10, 30)
    return finish_plant(cv, shadow='small')


# ------------------------------------------------------------------------------------------------ item icons (32x32)
def stick(cv, x0, y0, x1, y1, th, cols):
    n = int(max(abs(x1-x0), abs(y1-y0)))
    dx, dy = x1-x0, y1-y0
    m = math.hypot(dx, dy)
    nx, ny = -dy/m, dx/m
    for i in range(n+1):
        t = i/n
        for k in range(th):
            o = k - (th-1)/2
            cv.px(x0+dx*t + nx*o, y0+dy*t + ny*o, cols[min(len(cols)-1, k*len(cols)//th)])


def icon_axe():
    cv = Canvas(32, 32)
    stick(cv, 6, 28, 22, 8, 3, [E[1], E[2], E[3]])
    for x in range(14, 26):
        pass
    cv.poly([(17, 6), (26, 3), (29, 8), (27, 14), (21, 13), (19, 10)], STEEL[1])
    cv.poly([(19, 7), (26, 4), (28, 8), (22, 9)], STEEL[0])
    cv.line(27, 6, 28, 13, ST[0]); cv.line(28, 8, 27, 13, A[5])        # bright cutting edge
    cv.line(20, 11, 24, 12, STEEL[2])
    stick(cv, 4, 31, 6, 28, 3, [E[4], E[5], E[5]])
    return role_outline(cv)


def icon_pick():
    cv = Canvas(32, 32)
    stick(cv, 6, 28, 20, 10, 3, [E[1], E[2], E[3]])
    cv.poly([(6, 8), (12, 4), (20, 3), (27, 6), (30, 12), (26, 9), (20, 7), (14, 8), (8, 12)], STEEL[0])
    cv.poly([(8, 11), (14, 9), (20, 8), (26, 10), (29, 13), (25, 12), (20, 10), (14, 11)], STEEL[2])
    cv.line(7, 8, 20, 4, A[5])
    cv.line(18, 9, 22, 13, E[5]); cv.line(18, 8, 22, 12, STEEL[1])
    return role_outline(cv)


def icon_wood():
    cv = Canvas(32, 32)
    for y in range(9, 26):
        t = (y-9)/16
        for x in range(5, 27):
            c = E[1] if t < .2 else E[2] if t < .55 else E[3] if t < .85 else E[4]
            if (x*2 + y) % 7 == 0: c = shade(c, .85)
            cv.px(x, y, c)
    cv.disc(7, 17, 4, 8.3, E[3])
    cv.disc(6.2, 16.8, 3.6, 7.6, S[2])
    cv.disc(6.2, 16.8, 2.4, 5.2, S[1])
    cv.disc(6.2, 16.8, 1.2, 2.6, S[3])
    cv.px(5, 12, S[0]); cv.px(5, 13, S[0])
    for x in range(14, 25): cv.px(x, 14, E[4]) if x % 3 else None
    return role_outline(cv)


def icon_coconut():
    cv = Canvas(32, 32)
    sphere(cv, 16, 17, 11, 11, [E[1], E[2], E[3], E[4], E[5]])
    for (x, y) in ((11, 11), (15, 9), (13, 15)):
        cv.disc(x, y, 1.5, 1.5, E[6])
    cv.px(10, 10, E[2])
    for i in range(18):                       # husk fibres
        x, y = 8 + (hh(i, 1) % 15), 8 + (hh(i, 2) % 18)
        if cv.opaque(x, y): cv.px(x, y, E[2]); cv.px(x+1, y+1, E[4])
    cv.px(9, 12, S[2]); cv.px(10, 12, S[2]); cv.px(9, 13, S[2])
    return role_outline(cv)


def icon_mango():
    cv = Canvas(32, 32)
    # kidney-ish ellipse with orange -> red -> yellow-green blend, tilted
    for y in range(6, 29):
        for x in range(4, 29):
            u, v = (x-16)/11.5, (y-17.5)/10.8
            # rotate
            ur, vr = u*.9 + v*.35, -u*.35 + v*.9
            if ur*ur + vr*vr*1.15 <= 1:
                t = (u*-.6 + v*-.55)
                l = clamp(.5 - t*.6, 0, 1)
                if l < .18: c = GOLD[0]
                elif l < .35: c = GOLD[1]
                elif l < .55: c = A[3] if l < .45 else K['glint1']
                elif l < .78: c = R[1] if False else A[3]
                else: c = K['roof2']
                if u > .05 and v < -.1: c = G[3] if l < .6 else G[4]      # unripe green shoulder
                cv.px(x, y, c)
    cv.px(10, 10, A[1]); cv.px(11, 10, A[1]); cv.px(10, 11, A[1])
    stick(cv, 18, 7, 20, 3, 2, [E[3], E[4]])
    cv.poly([(20, 4), (27, 2), (28, 6), (22, 6)], G[2]); cv.line(21, 4, 27, 4, G[0])
    return role_outline(cv)


def icon_banana():
    cv = Canvas(32, 32)
    def one(ox, oy, a0, rr):
        pts = []
        for i in range(0, 15):
            ang = math.radians(a0 + i*7)
            pts.append((ox + math.cos(ang)*rr, oy + math.sin(ang)*rr))
        for i, (x, y) in enumerate(pts):
            t = i/14
            w = 2.6*math.sin(math.pi*clamp(t*.95+.03, 0, 1)) + .6
            for k in range(-int(w)-1, int(w)+2):
                if abs(k) > w: continue
                f = k/(w+.01)
                c = GOLD[0] if f < -.3 else GOLD[1] if f < .45 else GOLD[2]
                cv.px(x, y+k, c)
        cv.px(*pts[0], E[4]); cv.px(pts[0][0], pts[0][1]-1, E[4])
        cv.px(*pts[-1], E[5])
    one(12, 4, 40, 20)
    one(8, 2, 35, 20)
    one(16, 6, 45, 19)
    return role_outline(cv)


def icon_wheat():
    cv = Canvas(32, 32)
    for (x0, x1, yt) in ((10, 7, 3), (14, 12, 1), (18, 18, 1), (22, 24, 3), (16, 15, 4)):
        stick(cv, 16, 28, x1, yt+6, 1, [S[1]])
        for k in range(7):
            yy = yt + k*1.6
            cv.px(x1-1, yy+1, GOLD[0]); cv.px(x1, yy, GOLD[1]); cv.px(x1+1, yy+1, GOLD[0] if k % 2 else GOLD[2])
            cv.px(x1, yy+1, GOLD[1])
        cv.line(x1, yt-1, x1, yt-3, S[0])
    cv.poly([(12, 21), (20, 21), (19, 25), (13, 25)], E[2])
    cv.line(12, 22, 20, 22, E[1]); cv.line(13, 24, 19, 24, E[4])
    for x in range(14, 19): cv.px(x, 27, S[3]); cv.px(x, 28, S[4])
    return role_outline(cv)


def icon_corn():
    cv = Canvas(32, 32)
    # cob
    for y in range(3, 25):
        t = (y-3)/21
        hw = 5.2*math.sin(math.pi*clamp(t*.85+.12, 0, 1))**.6 + .8
        for x in range(int(round(15-hw)), int(round(15+hw))+1):
            u = (x-15)/hw
            c = GOLD[0] if u < -.3 else GOLD[1] if u < .35 else GOLD[2]
            if (x + y) % 3 == 0 and abs(u) < .85: c = shade(c, .87)       # kernel grid
            cv.px(x, y, c)
    # husk leaves
    for (side, c0, c1) in ((-1, G[2], G[1]), (1, G[4], G[3])):
        for i in range(24):
            t = i/23
            x = 15 + side*(2 + 8*math.sin(t*1.9))*(.55+t*.6)
            y = 30 - 20*t
            if t < .12: continue
            for k in range(3):
                cv.px(x + side*k*.2, y + k, c1 if k == 0 else c0)
    cv.poly([(11, 26), (19, 26), (18, 31), (12, 31)], G[3])
    cv.line(12, 27, 18, 27, G[1])
    cv.px(15, 2, S[1]); cv.px(14, 1, E[1]); cv.px(16, 1, S[2])
    return role_outline(cv)


def icon_coin():
    cv = Canvas(32, 32)
    sphere(cv, 16, 16, 12.5, 12.5, [GOLD[0], GOLD[1], GOLD[1], GOLD[2]], (-.5, -.55))
    cv.disc(16, 16, 9.8, 9.8, GOLD[1])
    cv.disc(15.3, 15.3, 8.3, 8.3, GOLD[0])
    for x in range(9, 24):
        for y in range(9, 24):
            d = math.hypot(x-16, y-16)
            if 8.5 <= d <= 10: cv.px(x, y, GOLD[2] if (x+y) > 31 else K['gold1'])
    # $ mark
    for (x, y, c) in ((17, 9, GOLD[2]), (16, 9, GOLD[2]), (15, 10, GOLD[2]), (14, 11, GOLD[2]), (14, 12, GOLD[2]), (15, 13, GOLD[2]), (16, 14, GOLD[2]),
                      (17, 15, GOLD[2]), (17, 16, GOLD[2]), (16, 17, GOLD[2]), (15, 18, GOLD[2]), (14, 18, GOLD[2]), (16, 8, GOLD[2]), (16, 19, GOLD[2])):
        cv.px(x, y+1, c)
    cv.px(10, 9, A[0]); cv.px(11, 8, A[0]); cv.px(9, 11, A[0])
    return role_outline(cv)


def icon_seed(kind):
    cv = Canvas(32, 32)
    if kind == 'wheat':
        pts = [(11, 20), (15, 16), (19, 21), (22, 15), (14, 24), (20, 25), (10, 15), (24, 21)]
        for (x, y) in pts:
            for (dx, dy, c) in ((0, 0, GOLD[1]), (1, 0, GOLD[1]), (0, 1, GOLD[2]), (1, 1, GOLD[2]), (-1, 0, GOLD[0]), (0, -1, GOLD[0])):
                cv.px(x+dx, y+dy, c)
    elif kind == 'corn':
        pts = [(10, 21), (15, 17), (19, 22), (22, 16), (13, 25), (20, 26), (9, 16), (24, 22)]
        for (x, y) in pts:
            for dy in range(3):
                for dx in range(3):
                    if (dx, dy) in ((0, 0), (2, 2)): continue
                    cv.px(x+dx, y+dy, GOLD[0] if (dx, dy) in ((0, 1), (1, 0)) else GOLD[1] if dy < 2 else GOLD[2])
            cv.px(x+1, y+3, S[4])
    else:                               # corn seed bag
        cv.poly([(8, 10), (24, 10), (26, 27), (6, 27)], S[2])
        for y in range(10, 28):
            for x in range(6, 27):
                if cv.get(x, y)[3]:
                    u = (x-16)/10
                    cv.px(x, y, S[1] if u < -.35 else S[2] if u < .25 else S[3] if u < .7 else S[4])
        cv.poly([(9, 5), (23, 5), (24, 10), (8, 10)], S[3])
        for x in range(9, 24): cv.px(x, 6, S[1] if x < 16 else S[2]) if x % 2 == 0 else None
        cv.line(8, 10, 24, 10, E[2]); cv.line(8, 11, 24, 11, E[4])
        cv.rect(12, 15, 20, 24, S[0]); cv.rect(12, 15, 20, 15, E[4]); cv.rect(12, 24, 20, 24, E[4])
        cv.rect(12, 15, 12, 24, E[4]); cv.rect(20, 15, 20, 24, E[4])
        for dy in range(7):
            for dx in range(3):
                cv.px(15+dx, 17+dy, GOLD[1] if (dx+dy) % 2 else GOLD[0])
        cv.px(14, 22, G[2]); cv.px(18, 22, G[3])
    return role_outline(cv)


# ------------------------------------------------------------------------------------------------ UI recolour (shapes untouched)
UI_MAP = {
    (206, 203, 143): E[5], (255, 255, 255): A[0], (163, 160, 160): E[3], (251, 242, 54): A[1], (0, 0, 0): E[6], (1, 1, 1): E[6],
    (255, 222, 0): GOLD[1], (155, 173, 183): ST[2], (234, 59, 54): A[3], (162, 39, 41): R[2], (34, 32, 52): GOLD[0],
    (60, 200, 90): G[2],
}


def recolor_ui(src):
    a = np.array(Image.open(src).convert('RGBA'))
    out = a.copy()
    cache = {}
    for y in range(a.shape[0]):
        for x in range(a.shape[1]):
            if a[y, x, 3] == 0: continue
            c = tuple(int(v) for v in a[y, x, :3])
            if c not in cache:
                if c in UI_MAP: cache[c] = UI_MAP[c]
                else:
                    k = min(UI_MAP, key=lambda k: sum((k[i]-c[i])**2 for i in range(3)))
                    # keep relative lightness for ramp pixels (heart shading)
                    cache[c] = near(tuple(UI_MAP[k][i]*(lum(c)/max(lum(k), 1))**.6 for i in range(3)))
            out[y, x, :3] = cache[c]
    return Image.fromarray(out, 'RGBA')


# ------------------------------------------------------------------------------------------------ export
def save(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)
    return path


def build_all(out):
    A_ = {}
    t = {}
    t['coconuttree'] = GT.coconut_tree(True); t['coconuttree_harvested'] = GT.coconut_tree(False); t['coconuttree_stump'] = GT.coconut_stump()
    t['mangotree'] = GT.mango_tree(True); t['mangotree_harvested'] = GT.mango_tree(False); t['mangotree_stump'] = GT.mango_stump()
    t['bananatree_0'] = GT.banana_tree('stump'); t['bananatree_1'] = GT.banana_tree('sapling')
    t['bananatree_2'] = GT.banana_tree('adult'); t['bananatree_3'] = GT.banana_tree('harvested')
    for k, im in t.items(): A_['trees_c/%s.png' % k] = im
    A_['buildings_c/house.png'] = house(True)
    A_['buildings_c/house_day.png'] = house(False)
    for k, f in (('bucket', prop_bucket), ('crate', prop_crate), ('barrel', prop_barrel), ('cart', prop_cart), ('woodpile', prop_woodpile), ('sacks', prop_sacks)):
        A_['buildings_c/%s.png' % k] = f()
    src = os.path.join(out, 'player')
    for d in ('down', 'left', 'right', 'up'):
        for i in range(4):
            A_['player_c/player%s%d.png' % (d, i)] = recolor_player(os.path.join(src, 'player%s%d.png' % (d, i)))
    for i in range(3):
        A_['crops_c/wheat_%d.png' % i] = wheat(i)
        A_['crops_c/corn_%d.png' % i] = corn(i)
    for k, f in (('axe', icon_axe), ('pick', icon_pick), ('wood', icon_wood), ('coconut', icon_coconut), ('mango', icon_mango), ('banana', icon_banana),
                 ('wheat', icon_wheat), ('corn', icon_corn), ('goldcoin', icon_coin)):
        A_['items_c/%s.png' % k] = f()
    for k in ('wheat', 'corn', 'cornbag'):
        A_['items_c/seed/%s.png' % {'wheat': 'wheatseed', 'corn': 'cornseed', 'cornbag': 'cornseedbag'}[k]] = icon_seed(k)
    for f in ('bagbar', 'heart_empty', 'heart_full', 'heart_half', 'plant_overlay', 'slot_select', 'toolbar'):
        A_['ui_c/%s.png' % f] = recolor_ui(os.path.join(out, 'ui', f + '.png'))
    A_['ui_c/hud.png'] = recolor_ui(os.path.join(out, 'textures', 'hud.png'))
    return A_


if __name__ == '__main__':
    assets = build_all(ARGS.out)
    badtot = 0
    for rel, im in assets.items():
        save(im, os.path.join(ARGS.out, rel))
        bad, semi = validate_image(im)
        if rel.startswith('ui_c/plant_overlay'): pass
        badtot += bad
        if bad: print('OFF-PALETTE/alpha issue', rel, bad)
    print('wrote %d files, off-palette/alpha problems: %d' % (len(assets), badtot))
