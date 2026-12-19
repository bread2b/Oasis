#!/usr/bin/env python3
"""30 collectible icons + 5 tool icons (tropical retro / 1990s electronics & industrial look).

Outputs (relative to core/assets):
  collectibles/<id>.png          32x32 icon (codex / display panels; CollectibleDef.iconPath)
  collectibles/world/<id>.png    16x16 in-world / shelf version (box-downsampled from the icon, re-outlined)
  collectibles/large/<id>.png    world sprite for the 5 large items (icon + ground shadow; motorboat has its own 48x24)
  collectathon/tools/<tool>.png  24x24 tool icons (toolbar draws them at 2x)
Icons have no ground shadow (C-style spec: icons and UI: none); world sprites do.
Usage: python3 gen_items.py
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kit                               # noqa: E402
from kit import Canvas, R, hh, box, sphere, cyl_h, cyl_v, ring, thick_line   # noqa: E402

CH, BG, CR, HZ, ER = R['chrome'], R['beige'], R['char'], R['hazard'], R['earth']
BR, GL, PE = R['brass'], R['glow'], R['pearl']

ITEMS = {}
TOOLS = {}


def item(fn):
    ITEMS[fn.__name__] = fn
    return fn


def tool(fn):
    TOOLS[fn.__name__] = fn
    return fn


def C(n=32):
    return Canvas(n, n)


# ============================================================================ electronics
@item
def camcorder_1987():
    cv = C()
    box(cv, 8, 11, 27, 23, CR, base=1)                     # body
    box(cv, 14, 12, 26, 20, BG, base=1)                    # beige side panel
    cv.rect(16, 14, 24, 14, BG[3]); cv.rect(16, 16, 24, 16, BG[3])
    cyl_h(cv, 2, 13, 9, 21, CR, lo=0, hi=3)                # lens barrel
    kit.sphere(cv, 3, 17, 2, 4, R['blue'], lo=0, hi=3)     # glass
    cv.px(2, 15, PE[0])
    box(cv, 10, 6, 21, 10, CR, base=2)                     # viewfinder on top
    cv.rect(21, 7, 24, 9, CR[3])
    cv.rect(12, 7, 13, 8, R['red'][1])                     # REC lamp
    cv.rect(17, 21, 26, 21, HZ[2])                         # stripe
    kit.text_px(cv, 15, 24, 'LV8', BG[1])
    for y in range(12, 23, 2): cv.px(28, y, ER[3])         # hand strap
    cv.rect(28, 11, 29, 23, ER[2]); cv.rect(28, 11, 28, 23, ER[1])
    return cv


@item
def handheld_console():
    cv = C()
    box(cv, 8, 2, 24, 29, BG, base=1)
    cv.rect(23, 26, 24, 29, BG[3]); cv.px(24, 28, BG[4])  # rounded corner hint
    box(cv, 10, 4, 22, 15, CR, base=1)                     # screen bezel
    cv.rect(12, 6, 20, 13, R['lcd'][1])
    for x, y in ((13, 11), (14, 10), (15, 9), (16, 10), (17, 9), (18, 8)): cv.px(x, y, R['lcd'][4])
    cv.rect(12, 6, 20, 6, R['lcd'][0])
    cv.px(11, 5, R['red'][1])                              # power LED
    cv.rect(11, 19, 15, 19, CR[2]); cv.rect(13, 17, 13, 21, CR[2])   # D-pad
    cv.px(13, 19, CR[1])
    sphere(cv, 18, 21, 1.4, 1.4, R['purple'], lo=0, hi=3, spec=False)
    sphere(cv, 21, 19, 1.4, 1.4, R['purple'], lo=0, hi=3, spec=False)
    for x in (17, 19, 21): cv.line(x, 27, x + 2, 25, BG[3])   # speaker slots
    cv.rect(14, 24, 15, 24, BG[3]); cv.rect(11, 24, 12, 24, BG[3])
    return cv


@item
def cassette_player():
    cv = C()
    box(cv, 5, 10, 26, 28, R['blue'], base=2)              # body
    box(cv, 8, 13, 23, 22, CH, base=2)                     # window frame
    cv.rect(9, 14, 22, 21, CR[2])
    for cx in (12, 19):
        ring(cv, cx, 17.5, 1, 2.6, BG[1])
        cv.px(cx, 17, CR[3])
    cv.rect(12, 20, 19, 20, ER[3])                          # tape
    for i, c in enumerate((HZ[2], CR[1], CR[1], CR[1])):    # buttons on top
        cv.rect(7 + i * 4, 8, 9 + i * 4, 9, c)
    cv.rect(8, 24, 23, 25, R['blue'][1])
    kit.text_px(cv, 9, 23, 'WS40', R['blue'][0])
    # orange foam headphones resting on top
    for a in range(0, 181, 6):
        t = math.radians(a)
        cv.px(16 - 10 * math.cos(t), 8 - 6 * math.sin(t), CH[2])
    sphere(cv, 6, 7, 2.6, 3, HZ, lo=1, hi=4, spec=False)
    sphere(cv, 26, 7, 2.6, 3, HZ, lo=1, hi=4, spec=False)
    return cv


@item
def mini_crt_tv():
    cv = C()
    for i in range(6):                                       # rabbit-ear antennas
        cv.px(13 - i * 1.4, 9 - i, CH[2]); cv.px(19 + i * 1.4, 9 - i, CH[2])
    cv.px(5, 3, CH[0]); cv.px(27, 3, CH[0])
    box(cv, 3, 9, 28, 28, BG, base=1)
    box(cv, 5, 11, 21, 25, CR, base=2)
    for y in range(13, 24):                                  # bulging screen with scanlines
        for x in range(7, 20):
            d = ((x - 13) / 7) ** 2 + ((y - 18) / 6) ** 2
            c = R['blue'][1] if d < .35 else R['blue'][2] if d < .8 else R['blue'][3]
            if y % 2: c = kit.step(c, 1)
            cv.px(x, y, c)
    cv.rect(8, 14, 10, 14, PE[0])
    sphere(cv, 25, 14, 1.8, 1.8, CR, lo=0, hi=3, spec=False)
    sphere(cv, 25, 19, 1.8, 1.8, CR, lo=0, hi=3, spec=False)
    for y in (22, 24): cv.rect(23, y, 27, y, BG[3])
    cv.rect(5, 29, 8, 29, BG[4]); cv.rect(23, 29, 26, 29, BG[4])
    return cv


# ============================================================================ vehicles (large)
@item
def vintage_scooter():
    cv = C()
    for cx in (7, 25):                                       # wheels
        sphere(cv, cx, 25, 4, 4, CR, lo=0, hi=4, spec=False)
        sphere(cv, cx, 25, 1.6, 1.6, CH, lo=0, hi=3, spec=False)
    # rear cowl (rounded teal body)
    for y in range(14, 24):
        for x in range(3, 17):
            if ((x - 10) / 7.5) ** 2 + ((y - 23) / 9) ** 2 <= 1:
                cv.px(x, y, R['teal'][1] if x < 9 else R['teal'][2] if y < 21 else R['teal'][3])
    cv.rect(12, 22, 22, 24, R['teal'][2])                    # floorboard
    cv.rect(12, 22, 22, 22, R['teal'][1])
    box(cv, 4, 12, 14, 14, BG, base=1)                       # cream seat
    # leg shield + steering column
    cv.poly([(20, 23), (22, 10), (25, 10), (26, 23)], R['teal'][1])
    cv.line(22, 11, 22, 22, R['teal'][0])
    cv.rect(21, 4, 23, 9, CH[2])
    cv.rect(18, 4, 28, 5, CH[1])                             # handlebar
    sphere(cv, 27, 9, 2, 2, GL, lo=0, hi=2, spec=False)     # headlight
    cv.rect(24, 20, 28, 21, R['teal'][2])                    # front mudguard
    cv.px(5, 19, HZ[2]); cv.px(5, 20, R['red'][1])            # tail light
    return cv


@item
def motorboat():
    cv = C()
    cv.poly([(2, 15), (29, 15), (25, 23), (6, 23)], PE[1])    # hull (white)
    cv.rect(3, 15, 29, 16, PE[0])
    cv.rect(4, 19, 27, 20, R['red'][1])                       # red stripe
    cv.rect(6, 22, 25, 23, R['blue'][3])                      # antifouling
    cv.poly([(14, 15), (17, 9), (22, 9), (23, 15)], R['lagoon'][1])   # windshield
    cv.line(17, 9, 22, 9, CH[1])
    cv.rect(9, 12, 13, 14, BG[2])                             # seat
    box(cv, 0, 12, 3, 22, CR, base=1)                         # outboard motor
    cv.rect(0, 12, 3, 13, HZ[2])
    for x in range(2, 30, 3): cv.px(x, 26 + (x % 2), R['lagoon'][1])   # little splash line
    cv.px(28, 14, R['red'][0])
    return cv


@item
def plane_propeller():
    cv = C()
    for s in (-1, 1):                                         # two broad blades, diagonal
        for i in range(2, 14):
            w = 2.2 + 2.4 * math.sin(min(1, i / 12) * math.pi * .85)
            x, y = 16 + s * i * .9, 16 - s * i * .9
            thick_line(cv, x, y, x + s * .9, y - s * .9, w, ER[1] if i < 7 else ER[2])
        for i in range(3, 13):                                # lit leading edge
            cv.px(16 + s * i * .9 - 1.2, 16 - s * i * .9 - 1.2, ER[0])
        tx, ty = 16 + s * 13, 16 - s * 13
        thick_line(cv, tx - s * 2.5, ty + s * 2.5, tx, ty, 3.6, BR[2])   # brass tips
        cv.px(tx - s * 1.5 - 1, ty + s * 1.5 - 1, BR[0])
    sphere(cv, 16, 16, 4.2, 4.2, CH, lo=0, hi=4)               # spinner hub
    for a in range(0, 360, 90):
        cv.px(16 + 2.4 * math.cos(math.radians(a + 45)), 16 + 2.4 * math.sin(math.radians(a + 45)), CH[4])
    return cv


# ============================================================================ luxury
@item
def mechanical_watch():
    cv = C()
    cv.rect(12, 1, 19, 30, ER[3]); cv.rect(12, 1, 12, 30, ER[2])   # leather strap
    for y in (4, 8, 24, 28): cv.rect(14, y, 17, y, ER[5])
    sphere(cv, 16, 16, 9, 9, CH, lo=0, hi=4, spec=False)        # steel case
    sphere(cv, 16, 16, 7, 7, PE, lo=0, hi=2, spec=False)        # dial
    for a in range(0, 360, 30):
        t = math.radians(a)
        cv.px(16 + 6 * math.cos(t), 16 + 6 * math.sin(t), CH[3] if a % 90 else CR[2])
    cv.line(16, 16, 16, 11, CR[3]); cv.line(16, 16, 20, 17, CR[3])
    cv.line(16, 16, 13, 20, R['red'][2])
    cv.px(16, 16, BR[2])
    cv.rect(25, 15, 26, 17, CH[2])                               # crown
    cv.px(11, 11, PE[0])
    return cv


@item
def pearl_necklace():
    cv = C()
    box(cv, 13, 2, 19, 4, BR, base=1)                            # clasp
    pts = []
    for a in range(0, 360, 13):                                   # full loop of pearls, hanging (wider at the bottom)
        t = math.radians(a)
        y = 14 + 10 * math.sin(t)
        pts.append((16 + (9 + 2 * math.sin(t)) * math.cos(t), y))
    for x, y in sorted(pts, key=lambda p: p[1]):
        sphere(cv, x, y, 1.9, 1.9, PE, lo=0, hi=3)
    cv.line(15, 4, 12, 6, BR[2]); cv.line(17, 4, 20, 6, BR[2])
    cv.rect(16, 24, 16, 25, BR[1])                               # drop pearl
    sphere(cv, 16, 28, 2.6, 2.8, PE, lo=0, hi=3)
    return cv


@item
def limited_sneakers():
    cv = C()
    # high-top, side view
    cv.poly([(4, 24), (6, 9), (14, 7), (17, 15), (28, 19), (29, 24)], PE[1])
    cv.poly([(6, 10), (13, 8), (15, 15), (7, 17)], R['purple'][1])      # ankle panel
    cv.poly([(16, 16), (27, 19), (27, 22), (17, 21)], R['teal'][1])     # toe swoosh-ish panel
    cv.line(8, 18, 24, 21, R['pink'][1])
    cv.rect(3, 24, 30, 26, R['pink'][2])                         # sole
    cv.rect(3, 26, 30, 27, PE[2])
    for i in range(4): cv.px(16 + i * 2, 15 + i, CR[2])            # laces
    cv.rect(5, 6, 9, 8, HZ[2])                                    # pull tab
    for x in range(5, 29, 3): cv.px(x, 27, PE[3])
    return cv


@item
def gold_fountain_pen():
    cv = C()
    for i in range(22):                                           # diagonal body
        x, y = 6 + i, 26 - i
        c = CR[2] if i < 14 else BR[1]
        thick_line(cv, x, y, x + 1, y - 1, 3.2, c)
    thick_line(cv, 6, 26, 19, 13, 1, CR[0])
    for i in range(3): thick_line(cv, 20 + i, 12 - i, 21 + i, 11 - i, 3.6, BR[2])   # gold band
    cv.poly([(27, 5), (30, 1), (29, 6)], BR[1])                   # nib
    cv.line(27, 5, 30, 1, BR[0])
    cv.line(10, 20, 16, 14, BR[1])                                 # clip
    cv.px(9, 22, BR[2])
    return cv


# ============================================================================ antiques
@item
def spanish_coin():
    cv = C()
    for y in range(4, 29):                                        # irregular (cob) disc
        for x in range(4, 29):
            r = 12 + (hh(int(math.degrees(math.atan2(y - 16, x - 16)) // 30), 3) % 3) * .5
            if math.hypot(x - 16, y - 16) <= r:
                d = ((x - 16) * -.6 + (y - 16) * -.7) / 12
                cv.px(x, y, BR[1] if d > .35 else BR[2] if d > -.35 else BR[3])
    ring(cv, 16, 16, 8.2, 9, BR[3])
    cv.rect(15, 9, 17, 23, BR[4]); cv.rect(9, 15, 23, 17, BR[4])  # cross
    cv.rect(15, 9, 15, 23, BR[0]); cv.rect(9, 15, 23, 15, BR[0])
    for x, y in ((11, 11), (21, 11), (11, 21), (21, 21)): cv.px(x, y, BR[4])
    cv.px(9, 8, GL[0])
    return cv


@item
def nautical_chart():
    cv = C()
    cv.rect(3, 7, 25, 25, BG[1])                                  # unrolled parchment
    for y in range(7, 26, 3): cv.px(3 + (y % 5), y, BG[3])
    for x, y in ((6, 20), (8, 17), (10, 15), (13, 14), (15, 11), (12, 9), (8, 10)):   # coastline
        cv.rect(x, y, x + 2, y, R['lagoon'][3])
    cv.rect(5, 18, 8, 23, R['jungle'][3]); cv.rect(6, 12, 11, 16, R['jungle'][3])
    cv.line(13, 19, 20, 12, R['red'][2])                           # route
    cv.line(19, 11, 21, 13, R['red'][1]); cv.line(21, 11, 19, 13, R['red'][1])   # X
    ring(cv, 20, 21, 1, 3, ER[3]); cv.rect(20, 17, 20, 25, ER[3]); cv.rect(16, 21, 24, 21, ER[3])   # compass rose
    cyl_v(cv, 25, 5, 29, 27, BG, lo=0, hi=4)                       # rolled end
    cv.rect(25, 5, 29, 5, BG[0])
    cv.rect(26, 14, 28, 15, R['red'][2])                           # wax ribbon
    return cv


@item
def bronze_statue():
    cv = C()
    box(cv, 8, 25, 24, 30, CR, base=1)                              # plinth
    cv.rect(10, 27, 22, 27, BR[2])
    P = R['patina']
    cyl_v(cv, 13, 13, 19, 24, P, lo=0, hi=3)                        # robe
    cv.poly([(12, 24), (20, 24), (19, 15), (13, 15)], P[1])
    cv.line(13, 15, 12, 24, P[0])
    sphere(cv, 16, 9, 2.8, 3, R['bronze'], lo=0, hi=3)              # head (bronze shows through)
    cv.rect(18, 7, 22, 8, P[2])                                     # arm shading the eyes
    cv.line(19, 12, 18, 8, P[2])
    cv.rect(12, 14, 13, 19, P[2])                                   # other arm
    cv.px(15, 9, P[0])
    for y in range(16, 24, 3): cv.px(17, y, P[3])
    return cv


@item
def brass_astrolabe():
    cv = C()
    sphere(cv, 16, 17, 12, 12, BR, lo=1, hi=4, spec=False)
    ring(cv, 16, 17, 10, 11, BR[3])
    ring(cv, 16, 17, 6.5, 7.2, BR[0])
    for a in range(0, 360, 15):
        t = math.radians(a)
        cv.px(16 + 11.5 * math.cos(t), 17 + 11.5 * math.sin(t), BR[4] if a % 45 else BR[0])
    cv.line(7, 22, 25, 12, BR[4]); cv.line(7, 21, 25, 11, BR[0])    # alidade
    sphere(cv, 16, 17, 1.5, 1.5, CH, lo=0, hi=3, spec=False)
    ring(cv, 16, 3, 1.2, 2.4, BR[2])                                # hanging ring
    cv.rect(15, 4, 17, 6, BR[2])
    cv.px(10, 12, GL[1])
    return cv


# ============================================================================ natural finds
@item
def emerald_crystal():
    cv = C()
    for x in range(5, 28):                                          # rock base
        for y in range(23, 29):
            if ((x - 16) / 11.5) ** 2 + ((y - 27) / 4.5) ** 2 <= 1:
                cv.px(x, y, R['cliff'][3] if (hh(x, y) & 0xff) > 90 else R['cliff'][4])
    E = R['emerald']
    for cx, h, w in ((11, 13, 3), (21, 11, 3), (16, 19, 4)):        # hexagonal prisms
        top = 25 - h
        cv.poly([(cx - w, 25), (cx - w, top + 2), (cx, top - 1), (cx + w, top + 2), (cx + w, 25)], E[2])
        cv.poly([(cx - w, 25), (cx - w, top + 2), (cx, top - 1), (cx, 25)], E[1])
        cv.line(cx, top - 1, cx, 25, E[3])
        cv.line(cx - w + 1, top + 3, cx - w + 1, 21, E[0])
    cv.px(14, 8, GL[0]); cv.px(13, 9, E[0])
    return cv


@item
def ammonite_fossil():
    cv = C()
    sphere(cv, 16, 17, 13, 11, R['cliff'], lo=1, hi=4, spec=False)  # stone slab
    pts = []
    for i in range(160):
        t = i / 160 * 4.2 * math.pi
        r = 1 + t * .78
        pts.append((16 + r * math.cos(t), 17 + r * math.sin(t) * .9))
    for (a, b), (c, d) in zip(pts, pts[1:]): cv.line(a, b, c, d, R['bronze'][1])
    for i in range(0, 160, 8):
        x, y = pts[i]
        cv.line(x, y, 16 + (x - 16) * .82, 17 + (y - 17) * .82, R['bronze'][3])
    cv.px(16, 17, R['bronze'][4])
    return cv


@item
def rare_butterfly():
    cv = C()
    box(cv, 2, 3, 29, 28, ER, base=3, bevel=2)                     # specimen frame
    cv.rect(5, 6, 26, 25, PE[1])
    B = R['blue']
    for s in (-1, 1):                                               # morpho wings
        for y in range(8, 24):
            for x in range(1, 11):
                upper = ((x - 5) / 5.2) ** 2 + ((y - 12) / 4.6) ** 2 <= 1
                lower = ((x - 4) / 3.8) ** 2 + ((y - 19) / 3.6) ** 2 <= 1
                if upper or lower:
                    c = B[2] if (x + y) % 5 else B[1]
                    if upper and x < 4 and y < 13: c = B[0]
                    if x > 8 or y > 21 or (upper and y < 9): c = CR[3]
                    cv.px(16 + s * x, y, c)
    cv.rect(16, 9, 16, 22, CR[3])                                    # body
    cv.line(16, 9, 13, 6, CR[2]); cv.line(16, 9, 19, 6, CR[2])
    cv.px(16, 8, R['red'][1])                                       # pin
    cv.rect(9, 25, 22, 26, BG[1])                                   # label
    return cv


@item
def golden_conch():
    cv = C()
    pts = []
    for i in range(90):
        t = i / 90 * 3.2 * math.pi
        r = 11 - t * .9
        pts.append((15 + r * math.cos(t + 2.4), 13 + r * math.sin(t + 2.4) * .75, max(1, r * .45)))
    for x, y, r in reversed(pts): sphere(cv, x, y, r + 2, r + 1.4, BR, lo=0, hi=4, spec=False)
    cv.poly([(8, 18), (26, 26), (16, 29), (5, 24)], BR[2])          # body whorl / lip
    cv.poly([(10, 20), (22, 26), (14, 27)], R['pink'][0])          # pink aperture
    cv.line(10, 20, 22, 26, BR[0])
    cv.px(22, 7, GL[0]); cv.px(12, 12, GL[1])
    return cv


# ============================================================================ pro gear
@item
def brass_diving_helmet():
    cv = C()
    box(cv, 5, 25, 27, 30, BR, base=3)                              # breastplate
    for x in range(7, 27, 4): cv.px(x, 27, CH[1])                   # bolts
    sphere(cv, 16, 14, 11, 11.5, BR, lo=0, hi=4)                    # dome
    for cx, cy, r in ((16, 15, 5), (6, 15, 2.6), (26, 15, 2.6)):    # portholes
        ring(cv, cx, cy, r - .2, r + 1.2, BR[4])
        sphere(cv, cx, cy, r - .3, r - .3, R['lagoon'], lo=1, hi=5, spec=False)
    for a in (-1, 0, 1): cv.line(12, 15 + a * 3, 20, 15 + a * 3, BR[3])   # grille bars
    cv.px(14, 13, PE[0]); cv.px(13, 12, PE[0])
    cv.rect(14, 2, 18, 3, BR[3])                                    # valve on top
    cv.px(9, 7, GL[0])
    return cv


@item
def night_vision_monocular():
    cv = C()
    cyl_h(cv, 7, 10, 24, 22, CR, lo=0, hi=4)                        # tube
    for x in range(9, 22, 3): cv.rect(x, 10, x, 22, CR[3])          # rubber grip ribs
    box(cv, 24, 8, 29, 24, CR, base=1)                              # objective
    for y in range(10, 23):
        for x in range(26, 29):
            cv.px(x, y, R['lcd'][1] if (x + y) % 3 else R['lcd'][0])
    cyl_h(cv, 2, 12, 7, 20, CR, lo=1, hi=4)                         # eyecup
    cv.rect(12, 6, 18, 9, CR[1]); cv.rect(14, 7, 15, 8, R['red'][1])   # IR emitter
    cv.rect(10, 23, 20, 25, HZ[2])                                  # 90s hazard strap
    kit.text_px(cv, 10, 14, 'NV', CR[0])
    return cv


@item
def sonar_detector():
    cv = C()
    box(cv, 3, 8, 28, 27, HZ, base=1)                               # yellow rugged case
    box(cv, 5, 10, 19, 24, CR, base=2)                              # round CRT bezel
    for y in range(11, 24):
        for x in range(6, 19):
            d = math.hypot(x - 12, y - 17.5)
            if d <= 6.4:
                c = R['lcd'][3]
                if d in (2.0, 4.0) or abs(d - 3) < .5 or abs(d - 5.6) < .5: c = R['lcd'][2]
                ang = math.atan2(y - 17.5, x - 12)
                if -1.2 < ang < -.4: c = R['lcd'][0] if d < 6 else c
                cv.px(x, y, c)
    cv.px(15, 15, GL[0])                                            # blip
    for i, y in enumerate((12, 16, 20)):
        sphere(cv, 23.5, y, 1.6, 1.6, CR, lo=0, hi=3, spec=False)
    cv.rect(21, 23, 26, 24, R['red'][1])
    cv.rect(9, 4, 22, 5, CR[2]); cv.rect(9, 5, 10, 8, CR[2]); cv.rect(21, 5, 22, 8, CR[2])   # handle
    return cv


# ============================================================================ entertainment
@item
def vinyl_record():
    cv = C()
    box(cv, 2, 2, 22, 26, R['purple'], base=2)                      # sleeve behind
    cv.rect(5, 5, 19, 7, R['pink'][1]); cv.rect(5, 9, 14, 10, R['purple'][0])
    sphere(cv, 18, 18, 12, 12, CR, lo=2, hi=4, spec=False)          # disc
    for r in (4.5, 6.5, 8.5, 10.5): ring(cv, 18, 18, r, r + .4, CR[1])
    sphere(cv, 18, 18, 4, 4, R['pink'], lo=0, hi=2, spec=False)     # label
    cv.px(18, 18, CR[4])
    cv.line(10, 12, 14, 9, CR[0])                                   # shine
    return cv


@item
def electric_guitar():
    cv = C()
    for i in range(16):                                              # neck, diagonal
        x, y = 15 + i, 16 - i
        thick_line(cv, x, y, x + 1, y - 1, 2.6, ER[1])
    for i in range(1, 15, 3): cv.px(16 + i, 15 - i, CH[1])           # frets
    box(cv, 27, 0, 31, 4, CR, base=1)                                # headstock
    cv.px(28, 1, CH[0]); cv.px(30, 3, CH[0])
    sphere(cv, 10, 21, 8, 7, R['red'], lo=0, hi=3, spec=False)       # body (double cut)
    sphere(cv, 15, 16, 4, 4, R['red'], lo=0, hi=3, spec=False)
    sphere(cv, 7, 26, 5, 4.5, R['red'], lo=0, hi=3, spec=False)
    cv.poly([(6, 20), (13, 15), (15, 19), (9, 25)], PE[1])           # pickguard
    cv.rect(9, 19, 12, 20, CH[2]); cv.rect(7, 22, 10, 23, CH[2])     # pickups
    cv.rect(4, 27, 6, 28, BR[2])                                    # bridge
    sphere(cv, 13, 26, 1.2, 1.2, BG, lo=0, hi=2, spec=False)
    return cv


@item
def arcade_cabinet():
    cv = C()
    P = R['purple']
    cv.poly([(7, 30), (7, 4), (25, 4), (25, 30)], P[2])             # cabinet
    box(cv, 7, 1, 25, 6, HZ, base=1)                                # marquee
    kit.text_px(cv, 9, 2, 'ZAP', R['red'][2])
    cv.poly([(9, 8), (23, 8), (23, 18), (9, 18)], CR[3])             # screen bezel
    for y in range(9, 18):
        for x in range(10, 23):
            cv.px(x, y, R['blue'][2] if y % 2 else R['blue'][3])
    for x, y, c in ((13, 12, HZ[1]), (14, 12, HZ[1]), (18, 14, R['pink'][1]), (19, 15, R['pink'][1]), (16, 11, R['lcd'][0])):
        cv.px(x, y, c)
    cv.poly([(6, 19), (26, 19), (27, 23), (5, 23)], P[1])            # control panel
    cv.rect(10, 18, 10, 20, CR[2]); sphere(cv, 10, 18, 1.3, 1.3, R['red'], lo=0, hi=2, spec=False)
    for x, c in ((17, R['teal'][1]), (20, HZ[2]), (23, R['pink'][1])): cv.rect(x, 21, x + 1, 21, c)
    cv.rect(13, 25, 18, 27, CR[3]); cv.rect(15, 26, 16, 26, HZ[2])    # coin door
    cv.rect(7, 4, 7, 30, P[1]); cv.rect(25, 4, 25, 30, P[3])
    return cv


@item
def movie_poster_tube():
    cv = C()
    for i in range(20):                                              # tube, diagonal
        x, y = 5 + i, 25 - i
        thick_line(cv, x, y, x + 1, y - 1, 6, ER[1] if i % 5 else ER[2])
    thick_line(cv, 5, 25, 24, 6, 1, ER[0])
    thick_line(cv, 3, 27, 6, 24, 6.6, HZ[3])                         # orange caps
    thick_line(cv, 24, 6, 27, 3, 6.6, HZ[3])
    # poster corner sliding out
    cv.poly([(22, 10), (30, 14), (29, 24), (19, 20)], R['pink'][1])
    cv.poly([(24, 14), (28, 16), (27, 21), (23, 19)], R['blue'][2])
    cv.px(25, 16, GL[0]); cv.line(22, 10, 30, 14, PE[0])
    return cv


# ============================================================================ special
@item
def meteorite_fragment():
    cv = C()
    pts = [(5, 18), (9, 8), (18, 5), (27, 10), (28, 21), (21, 28), (9, 27)]
    cv.poly(pts, CR[2])
    for y in range(4, 30):
        for x in range(4, 30):
            if cv.get(x, y)[3]:
                d = (x - 12) * -.5 + (y - 12) * -.6
                c = CR[1] if d > 2 else CR[2] if d > -6 else CR[3]
                if (hh(x, y, 4) & 0xff) < 30: c = CH[3]                   # metallic flecks
                cv.px(x, y, c)
    for (a, b), (c, d) in (((10, 14), (15, 17)), ((15, 17), (14, 23)), ((15, 17), (22, 15)), ((22, 15), (25, 19))):
        cv.line(a, b, c, d, HZ[2])                                    # glowing fissures
    cv.px(15, 17, GL[1]); cv.px(22, 15, HZ[1])
    for x, y in ((11, 10), (19, 8), (9, 20)): kit.sphere(cv, x, y, 1.2, 1, CR, lo=3, hi=4, spec=False)   # regmaglypts
    return cv


@item
def shipwreck_bell():
    cv = C()
    cv.rect(6, 2, 26, 4, ER[2]); cv.rect(6, 2, 26, 2, ER[1])          # wooden yoke
    cv.rect(15, 4, 17, 7, BR[3])
    for y in range(7, 26):                                             # bell profile
        t = (y - 7) / 18
        w = 5 + 3 * t + (5 * (t - .75) / .25 if t > .75 else 0)
        for x in range(int(16 - w), int(16 + w) + 1):
            u = (x - (16 - w)) / max(1, 2 * w)
            c = BR[1] if u < .25 else BR[2] if u < .6 else BR[3]
            if (hh(x, y, 9) & 0xff) < 28 and t > .2: c = R['patina'][2]
            cv.px(x, y, c)
    cv.rect(6, 25, 26, 26, BR[3]); cv.rect(6, 25, 26, 25, BR[1])      # lip
    cv.rect(11, 14, 21, 15, BR[4])                                     # inscription band
    kit.sphere(cv, 16, 28, 1.6, 1.6, CH, lo=1, hi=4, spec=False)       # clapper
    cv.line(19, 26, 22, 30, BG[3])                                     # bell rope
    cv.px(12, 10, GL[0])
    return cv


@item
def weather_device():
    cv = C()
    cv.line(16, 18, 7, 30, CH[3]); cv.line(16, 18, 25, 30, CH[3]); cv.line(16, 18, 16, 30, CH[2])   # tripod
    cv.rect(15, 5, 16, 18, CH[2])                                      # mast
    box(cv, 9, 13, 23, 21, BG, base=1)                                 # sensor box
    cv.rect(11, 15, 18, 18, R['lcd'][1]); kit.text_px(cv, 12, 14, '27', R['lcd'][4])
    cv.px(21, 15, R['red'][1]); cv.rect(20, 19, 22, 19, HZ[2])
    for a in (0, 120, 240):                                            # anemometer cups
        t = math.radians(a)
        x, y = 16 + 6 * math.cos(t), 5 + 2.4 * math.sin(t)
        cv.line(16, 5, x, y, CH[3])
        sphere(cv, x, y, 1.7, 1.5, HZ, lo=1, hi=3, spec=False)
    cv.poly([(17, 9), (25, 8), (25, 11)], R['red'][2])                 # wind vane
    sphere(cv, 16, 4, 1.2, 1.2, CH, lo=0, hi=2, spec=False)
    return cv


@item
def crystal_skull():
    cv = C()
    Q = R['lagoon']
    sphere(cv, 16, 13, 10, 10, Q, lo=0, hi=3, spec=False)              # cranium (pale glass)
    cv.poly([(9, 17), (23, 17), (21, 26), (11, 26)], Q[1])             # jaw/face
    for cx in (12, 20):                                                 # eye sockets
        sphere(cv, cx, 16, 2.8, 2.5, Q, lo=3, hi=5, spec=False)
        cv.px(cx - 1, 15, PE[0])
    cv.poly([(15, 19), (17, 19), (16, 22)], Q[3])                       # nose
    for x in range(12, 21, 2): cv.rect(x, 24, x, 26, Q[2])              # teeth
    cv.rect(11, 23, 21, 23, Q[3])
    cv.line(9, 8, 13, 5, PE[0]); cv.px(10, 9, GL[0]); cv.px(22, 9, Q[0])   # glass glints
    for x, y in ((14, 10), (18, 8)): cv.px(x, y, R['purple'][0])
    return cv


# ============================================================================ tools (24x24)
@tool
def metal_detector():
    cv = C(24)
    thick_line(cv, 5, 19, 17, 4, 2, CR[2])                              # shaft
    box(cv, 13, 2, 21, 8, BG, base=1)                                  # control box
    cv.rect(14, 3, 18, 5, R['lcd'][1]); cv.px(15, 4, R['lcd'][4]); cv.px(16, 3, R['lcd'][4])
    cv.px(20, 4, R['red'][1]); cv.rect(14, 7, 16, 7, HZ[2])
    cv.rect(19, 9, 21, 12, CR[2])                                      # grip
    for y in range(17, 23):                                             # search coil
        for x in range(1, 13):
            if ((x - 6.5) / 5.5) ** 2 + ((y - 20) / 2.6) ** 2 <= 1:
                cv.px(x, y, CR[2] if ((x - 6.5) / 3.8) ** 2 + ((y - 20) / 1.4) ** 2 > 1 else HZ[2])
    cv.line(2, 19, 10, 19, CR[0])
    return cv


@tool
def climbing_rope():
    cv = C(24)
    for k, r in enumerate((8.5, 6.5, 4.5)):                            # coil
        for a in range(0, 360, 4):
            t = math.radians(a)
            x, y = 11 + r * math.cos(t), 13 + r * .8 * math.sin(t)
            c = BG[1] if (a // 24 + k) % 2 else HZ[3]
            cv.px(x, y, c); cv.px(x, y + 1, kit.step(c, 1))
    cv.line(19, 16, 21, 21, BG[2])                                     # tail
    ring(cv, 20, 6, 2, 3.3, CH[2])                                     # carabiner
    cv.rect(17, 5, 17, 8, HZ[2])
    cv.px(19, 3, CH[0])
    return cv


@tool
def diving_gear():
    cv = C(24)
    cv.rect(1, 9, 3, 12, CR[2]); cv.rect(20, 9, 22, 12, CR[2])          # strap
    box(cv, 3, 6, 19, 16, R['teal'], base=2)                           # mask frame
    for x0 in (5, 12):
        cv.rect(x0, 8, x0 + 5, 13, R['lagoon'][1])
        cv.px(x0 + 1, 9, PE[0]); cv.px(x0 + 2, 9, R['lagoon'][0])
    cv.rect(10, 13, 11, 16, R['teal'][3])                              # nose pocket
    thick_line(cv, 20, 18, 20, 3, 2, HZ[1])                            # snorkel
    cv.rect(18, 18, 21, 20, HZ[2]); cv.rect(19, 2, 22, 3, HZ[2])
    return cv


@tool
def headlamp():
    cv = C(24)
    for a in range(0, 181, 5):                                         # strap arc
        t = math.radians(a)
        cv.px(12 - 10 * math.cos(t), 15 - 6 * math.sin(t) * -1, CR[2])
        cv.px(12 - 10 * math.cos(t), 16 - 6 * math.sin(t) * -1, CR[3])
    box(cv, 6, 7, 17, 16, HZ, base=2)                                 # lamp housing
    sphere(cv, 11.5, 11.5, 3.6, 3.4, GL, lo=0, hi=2, spec=False)       # lens
    cv.px(10, 10, PE[0])
    for i in range(3):                                                 # beam rays
        cv.line(13 + i * 2, 3 + i, 15 + i * 3, 1 + i, GL[1])
    cv.rect(16, 13, 16, 14, R['red'][1])
    return cv


@tool
def camera():
    cv = C(24)
    box(cv, 2, 7, 21, 19, CR, base=1)                                 # body
    box(cv, 2, 7, 8, 19, BG, base=1)                                   # beige grip
    cv.rect(13, 5, 19, 7, CR[2]); cv.rect(14, 5, 17, 6, PE[1])         # flash
    ring(cv, 13, 13, 3.2, 5, CH[2])
    sphere(cv, 13, 13, 3.2, 3.2, R['blue'], lo=0, hi=4, spec=False)    # lens
    cv.px(12, 12, PE[0])
    cv.rect(4, 5, 7, 6, HZ[2])                                         # shutter
    cv.rect(18, 17, 20, 17, R['red'][1])
    return cv


# ============================================================================ build
def icon_image(cv):
    return kit.finish(cv, do_outline=True)


def world_version(icon32):
    """16x16 version for the world / shelves: drop the outline, box-downsample, snap, re-outline"""
    a = icon32.copy()
    # strip 1px outline so the downsample doesn't turn everything dark
    p = a.load(); w, h = a.size
    body = Image.new('RGBA', a.size, (0, 0, 0, 0)); pb = body.load()
    for y in range(h):
        for x in range(w):
            if p[x, y][3] == 255:
                nb = [(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                edge = any(not (0 <= u < w and 0 <= v < h) or p[u, v][3] == 0 for u, v in nb)
                if not edge: pb[x, y] = p[x, y]
    bb = body.getbbox() or (0, 0, w, h)
    body = body.crop(bb)
    s = 14 / max(body.width, body.height)
    nw, nh = max(1, round(body.width * s)), max(1, round(body.height * s))
    small = body.resize((nw, nh), Image.BOX)
    out = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    out.alpha_composite(small, ((16 - nw) // 2, 15 - nh))
    return kit.outline(kit.quantize(out))


def large_world(id_, icon32):
    if id_ == 'motorboat':
        cv = Canvas(48, 24)
        cv.poly([(4, 8), (44, 8), (39, 18), (9, 18)], PE[1])
        cv.rect(5, 8, 44, 9, PE[0]); cv.rect(7, 13, 41, 14, R['red'][1]); cv.rect(9, 17, 39, 18, R['blue'][3])
        cv.poly([(24, 8), (28, 2), (34, 2), (35, 8)], R['lagoon'][1]); cv.line(28, 2, 34, 2, CH[1])
        box(cv, 14, 5, 20, 7, BG, base=2)
        box(cv, 0, 5, 4, 17, CR, base=1); cv.rect(0, 5, 4, 6, HZ[2])
        cv.px(43, 7, R['red'][0])
        im = kit.finish(cv)
        return im
    im = Image.new('RGBA', (32, 34), (0, 0, 0, 0))
    im.alpha_composite(icon32, (0, 0))
    return kit.ground_shadow(im, 17, 31, 12, 2)


LARGE = ('vintage_scooter', 'motorboat', 'plane_propeller', 'bronze_statue', 'arcade_cabinet')


def build():
    out = []
    for id_, fn in ITEMS.items():
        icon = icon_image(fn())
        out.append(kit.save(icon, 'collectibles/%s.png' % id_))
        out.append(kit.save(world_version(icon), 'collectibles/world/%s.png' % id_))
        if id_ in LARGE:
            out.append(kit.save(large_world(id_, icon), 'collectibles/large/%s.png' % id_))
    for name, fn in TOOLS.items():
        out.append(kit.save(icon_image(fn()), 'collectathon/tools/%s.png' % name))
    print('items: %d collectibles, %d tools, %d files' % (len(ITEMS), len(TOOLS), len(out)))
    return out


if __name__ == '__main__':
    build()
