#!/usr/bin/env python3
"""Tropical retro buildings / landmarks (replacing the batch1-4 colour-block placeholders).

Writes core/assets/collectathon/buildings/{shed,watchtower,radio_mast,shipwreck,plane_wreck}.png.
Draw offsets used in the game (prop tile origin -> sprite bottom-left, libGDX y-up) live in island/PropArt.java:
  shed 48x44 @ (0,0) | watchtower 80x112 @ (-16,0) (ladder rails at sprite x 3/11, platform top 64px above base)
  radio_mast 24x72 @ (-4,0) | shipwreck 104x60 @ (-4,-4) | plane_wreck 76x28 @ (-6,-6)
The house, cart and crates are recoloured from buildings_c by recolor.py.
Usage: python3 gen_buildings.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kit                       # noqa: E402
from kit import Canvas, R, hh    # noqa: E402

ER, CH, BG, HZ, CL = R['earth'], R['chrome'], R['beige'], R['hazard'], R['cliff']


def shed():
    W, H = 48, 44
    cv = Canvas(W, H)
    b = H - 1
    # plank walls (pastel teal boards = Caribbean shack) on a concrete footing
    for x in range(1, 47):
        c = R['teal'][1] if (x // 6) % 2 == 0 else R['teal'][2]
        cv.rect(x, b - 26, x, b - 3, c)
        if x % 6 == 5: cv.rect(x, b - 26, x, b - 3, R['teal'][3])
    cv.rect(1, b - 26, 2, b - 3, R['teal'][0])
    kit.box(cv, 0, b - 2, 47, b, CL, base=3)
    # door (open, dark inside) with hazard frame
    cv.rect(17, b - 20, 30, b - 3, R['char'][3])
    cv.rect(17, b - 21, 30, b - 21, HZ[2])
    for y in range(b - 20, b - 2):
        c = HZ[2] if ((y // 2) % 2 == 0) else R['char'][1]
        cv.px(16, y, c); cv.px(31, y, c)
    cv.rect(19, b - 9, 25, b - 6, R['char'][1])           # detector box silhouette inside
    cv.rect(20, b - 8, 24, b - 8, HZ[1])
    # corrugated tin roof
    for x in range(-1, 50):
        for y in range(b - 38, b - 26):
            yy = y + (x // 1) * 0
            c = CH[1] if (x % 4) < 2 else CH[2]
            if y > b - 29: c = CH[3] if (x % 4) < 2 else CH[4]
            cv.px(x, yy, c)
    for x in range(0, 48, 7): cv.px(x + 3, b - 34, R['red'][2])      # rust dots
    cv.rect(0, b - 39, 47, b - 39, CH[0])
    # 90s hazard sign + a little window
    kit.box(cv, 35, b - 21, 43, b - 14, HZ, base=1)
    cv.rect(38, b - 20, 39, b - 17, R['char'][3]); cv.px(38, b - 15, R['char'][3]); cv.px(39, b - 15, R['char'][3])
    kit.box(cv, 5, b - 22, 12, b - 15, CH, base=3)
    cv.rect(6, b - 21, 11, b - 16, R['lagoon'][1]); cv.px(7, b - 20, R['glow'][0])
    im = kit.finish(cv)
    return kit.ground_shadow(im, 26, b, 24, 2)


def watchtower():
    W, H = 80, 112
    cv = Canvas(W, H)
    b = H - 1
    ox = 16                                  # tower footprint starts at sprite x 16 (48 px wide)
    # stone footing
    for x in range(ox, ox + 48):
        for y in range(b - 13, b + 1):
            c = CL[2] if ((x // 6 + y // 4) % 2 == 0) else CL[3]
            if y % 4 == 0 or (x + (y // 4) * 3) % 6 == 0: c = CL[4]
            cv.px(x, y, c)
    cv.rect(ox, b - 13, ox + 47, b - 13, CL[1])
    # legs (weathered timber) + cross-bracing
    for lx in (ox + 5, ox + 39):
        kit.cyl_v(cv, lx, b - 66, lx + 3, b - 14, ER, lo=1, hi=5)
    for y0, y1 in ((b - 16, b - 40), (b - 40, b - 64)):
        cv.line(ox + 8, y0, ox + 39, y1, ER[3]); cv.line(ox + 39, y0, ox + 8, y1, ER[4])
    cv.rect(ox + 8, b - 40, ox + 39, b - 39, ER[3])
    # platform (top surface 64 px above base) + railing
    kit.box(cv, ox - 4, b - 69, ox + 51, b - 64, ER, base=2)
    cv.rect(ox - 4, b - 63, ox + 51, b - 62, ER[5])
    for x in range(ox - 4, ox + 52, 6):
        cv.rect(x, b - 80, x + 1, b - 70, ER[2])
    cv.rect(ox - 4, b - 81, ox + 51, b - 80, ER[1])
    cv.rect(ox - 4, b - 75, ox + 51, b - 75, ER[3])
    # roof posts + corrugated roof with hazard trim
    for x in (ox - 2, ox + 48):
        cv.rect(x, b - 96, x + 1, b - 82, ER[3])
    for y in range(b - 104, b - 96):
        w = (y - (b - 104)) * 3
        cv.rect(ox + 24 - 10 - w, y, ox + 24 + 10 + w, y, CH[1] if y % 2 else CH[2])
    for x in range(ox - 6, ox + 54):
        cv.px(x, b - 96, HZ[2] if (x // 3) % 2 == 0 else R['char'][2])
    cv.rect(ox + 22, b - 110, ox + 23, b - 104, CH[3])      # antenna
    cv.px(ox + 22, b - 111, R['red'][1])
    # crate under the tower (diving gear + 3 collectibles) -> hazard-taped
    kit.box(cv, ox + 18, b - 20, ox + 29, b - 13, ER, base=1)
    cv.line(ox + 18, b - 20, ox + 29, b - 13, HZ[2])
    # ladder on the west side, top three rungs broken (fixed with the climbing rope in batch 4)
    for rx in (3, 11):
        kit.cyl_v(cv, rx, b - 64, rx + 1, b, ER, lo=2, hi=5)
    for i in range(9):
        y = b - 4 - i * 6
        if i >= 6:
            cv.px(5, y, ER[3]); cv.px(10, y + 1, ER[4])      # broken stubs
            continue
        cv.rect(5, y - 1, 10, y, ER[2])
    im = kit.finish(cv)
    return kit.ground_shadow(im, 44, b, 30, 2)


def radio_mast():
    W, H = 24, 72
    cv = Canvas(W, H)
    b = H - 1
    kit.box(cv, 4, b - 4, 19, b, BG, base=3)
    # lattice mast, aviation orange/white bands
    for i in range(8):
        y0, y1 = b - 5 - (i + 1) * 7, b - 5 - i * 7
        c = HZ[3] if i % 2 == 0 else R['pearl'][1]
        cv.rect(9, y0, 10, y1, c); cv.rect(13, y0, 14, y1, c)
        cv.line(10, y1, 13, y0, kit.step(c, 1)); cv.line(13, y1, 10, y0, kit.step(c, 2))
    # dish (beige 90s satcom) + whip antennas + beacon
    kit.sphere(cv, 6, b - 40, 5, 6, BG, lo=0, hi=4, spec=False)
    cv.rect(4, b - 44, 6, b - 36, BG[3]); cv.line(6, b - 40, 11, b - 40, CH[3])
    cv.rect(11, b - 68, 12, b - 61, CH[3])
    cv.line(16, b - 48, 21, b - 58, CH[2])
    cv.rect(10, b - 70, 13, b - 68, R['red'][1]); cv.px(11, b - 70, R['red'][0])
    im = kit.finish(cv)
    return kit.ground_shadow(im, 13, b, 9, 1.5)


def shipwreck():
    W, H = 104, 60
    cv = Canvas(W, H)
    b = H - 1
    tilt = lambda x: int((x - 4) * 0.08)        # listing to starboard
    # hull: dark tarred planks, copper patina below the waterline
    for x in range(4, 100):
        top = b - 30 - tilt(x) + (0 if 12 < x < 92 else abs(52 - x) // 6 - 6)
        for y in range(top, b - 3):
            band = (y - top) // 4
            c = ER[3] if band % 2 == 0 else ER[4]
            if y > b - 12: c = R['patina'][3] if (hh(x, y, 5) & 0xff) > 90 else R['patina'][2]
            cv.px(x, y, c)
        cv.px(x, top, ER[1])
    for x in range(14, 92, 10):                  # ribs showing through a breach
        cv.rect(x, b - 26 - tilt(x), x + 1, b - 14 - tilt(x), ER[5])
    cv.rect(40, b - 22, 60, b - 12, ER[6])
    for x in range(42, 60, 5): cv.rect(x, b - 22, x + 1, b - 12, ER[3])
    # deck house + snapped mast + torn sail
    kit.box(cv, 64, b - 40, 84, b - 30, ER, base=2)
    cv.rect(68, b - 37, 71, b - 34, R['lagoon'][2]); cv.rect(76, b - 37, 79, b - 34, R['char'][3])
    kit.cyl_v(cv, 44, b - 56, 46, b - 30, ER, lo=1, hi=5)
    cv.line(46, b - 56, 58, b - 46, ER[3])
    cv.poly([(47, b - 54), (60, b - 48), (52, b - 38), (47, b - 40)], R['pearl'][2])
    cv.line(48, b - 52, 56, b - 44, R['pearl'][3])
    # name board (brass) + barnacles
    kit.box(cv, 18, b - 26, 34, b - 22, R['brass'], base=2)
    for x in range(8, 96, 9): cv.px(x, b - 8 - (hh(x, 3) % 4), R['pearl'][1])
    im = kit.finish(cv)
    return im


def plane_wreck():
    W, H = 76, 28
    cv = Canvas(W, H)
    b = H - 1
    # front fuselage (aluminium) with red stripe, broken off tail section
    kit.cyl_h(cv, 6, b - 15, 46, b - 5, CH, lo=0, hi=4)
    kit.sphere(cv, 7, b - 10, 4, 5, CH, lo=0, hi=4, spec=False)
    cv.rect(10, b - 9, 44, b - 8, R['red'][2])
    for x in (12, 20, 28): kit.box(cv, x, b - 13, x + 4, b - 11, R['blue'], base=2)
    cv.rect(45, b - 15, 47, b - 5, R['char'][3])                   # torn edge
    for y in range(b - 15, b - 5, 2): cv.px(48, y, CH[3])
    kit.cyl_h(cv, 52, b - 12, 70, b - 5, CH, lo=1, hi=4)          # tail section
    cv.poly([(64, b - 12), (70, b - 24), (73, b - 24), (71, b - 12)], CH[1])
    cv.rect(66, b - 20, 71, b - 18, R['red'][2])
    cv.poly([(16, b - 16), (40, b - 23), (44, b - 21), (24, b - 15)], CH[2])   # wing tilted up
    cv.line(16, b - 16, 40, b - 23, CH[0])
    cv.rect(2, b - 12, 3, b - 7, CH[4])                            # bent prop hub
    im = kit.finish(cv)
    # scorch shadow under it
    return kit.ground_shadow(im, 38, b - 1, 36, 2.5)


def build():
    out = []
    for n, f in (('shed', shed), ('watchtower', watchtower), ('radio_mast', radio_mast),
                 ('shipwreck', shipwreck), ('plane_wreck', plane_wreck)):
        out.append(kit.save(f(), 'collectathon/buildings/%s.png' % n))
    print('buildings: %d files' % len(out))
    return out


if __name__ == '__main__':
    build()
