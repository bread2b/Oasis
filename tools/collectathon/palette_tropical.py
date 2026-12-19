#!/usr/bin/env python3
"""Oasis collectathon (batch 6) - TROPICAL RETRO palette.

Derived from the C-style tool chain instead of starting over:
  * the authored BASE_RAMPS of tools/oasis_palette_c.py are re-graded with a bright tropical grade
    (no dusk tint, greener + more saturated grass, teal water, lighter sand) -> same ramp names / slot counts,
    so every C-style sprite (trees_c, buildings_c, player_c, ui_c, oasis_terrain) can be recoloured slot-by-slot
    with OLD_TO_NEW (see recolor.py);
  * extra ramps for the collectathon: lagoon/deep water, jungle, cliff stone, chrome, beige 90s plastic,
    charcoal plastic, hazard orange, signal red, 90s teal/purple/pink, LCD green, brass, patina, emerald, glow.

Usage: python3 palette_tropical.py [out_dir]      (default: this directory)
Writes palette_tropical.txt (hex per line), .gpl (named), .png (swatch sheet).  Importable: RAMPS, K, PAL, OLD_TO_NEW.
"""
import colorsys
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
TOOLS = os.path.dirname(HERE)
sys.path.insert(0, TOOLS)
_argv = sys.argv
sys.argv = sys.argv[:1]
import oasis_palette_c as PC          # noqa: E402  (BASE_RAMPS + the published dusk-graded RAMPS)
sys.argv = _argv

# ------------------------------------------------------------------ 1. tropical grade of the C-style base ramps
# dh = hue shift (deg), smul = saturation multiplier, vmul = value multiplier (fades out for very bright slots)
TROPICAL_GRADE = {
    'grass': dict(dh=+14, smul=1.18, vmul=1.06),   # lime-olive -> lush tropical green
    'water': dict(dh=-22, smul=1.12, vmul=1.10),   # navy -> teal
    'sand':  dict(dh=+4, smul=.82, vmul=1.04),     # orange dusk sand -> pale coral sand
    'stone': dict(smul=.9),
    'steel': dict(dh=-6, smul=1.05),
    'roof':  dict(dh=-4, smul=1.08),
}
SAT_CAP = 0.88
FLOOR_LUM = 34     # darkest permitted opaque colour (outlines); no pure black


def _rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def _hex(c): return '%02X%02X%02X' % tuple(int(round(v)) for v in c)
def luma(c): return .299 * c[0] + .587 * c[1] + .114 * c[2]


def tropical(ramp, hexcol):
    c = _rgb(hexcol)
    p = TROPICAL_GRADE.get(ramp, {})
    h, s, v = colorsys.rgb_to_hsv(*(x / 255. for x in c))
    h = (h * 360 + p.get('dh', 0)) % 360 / 360
    w = max(0., min(1., (v - .70) / .25))          # bright slots keep their value
    vm = p.get('vmul', 1.)
    s = min(SAT_CAP, s * p.get('smul', 1.))
    v = min(1., v * (vm + (1 - vm) * w))
    c = tuple(x * 255 for x in colorsys.hsv_to_rgb(h, s, v))
    if luma(c) < FLOOR_LUM:
        k = FLOOR_LUM / max(1., luma(c))
        c = tuple(min(255., x * k) for x in c)
    return _hex(c)


GRADED_BASE = [(name, [tropical(name, h) for h in hs]) for name, hs in PC.BASE_RAMPS]

# ------------------------------------------------------------------ 2. collectathon ramps (authored, light -> dark)
EXTRA_RAMPS = [
    ('lagoon', ['B8F5EA', '86E6DC', '5CD2D0', '3BB8C4', '2C9CB6', '2381A4']),        # shallow water (sand shows through)
    ('deep',   ['2A8AB0', '1F6F9A', '1A5B86', '164A72', '123A5E', '0F2C4A']),       # deep water / outer sea
    ('jungle', ['9ADB62', '6CC24E', '45A443', '2E8640', '226A37', '1A522E', '143E25']),
    ('cliff',  ['E6D7BE', 'CDB797', 'AE9677', '8C765D', '6C5A49', '514338', '3D332D']),
    ('chrome', ['F4F7F8', 'CBD5DB', 'A0AEB8', '76838F', '545F6B', '3C444F']),
    ('beige',  ['F6F0DF', 'E6DCC2', 'CFC2A2', 'B0A283', '8C7F64', '6A604C']),         # 90s plastic housings
    ('char',   ['6E6E78', '55555F', '43434C', '34343C', '29292F']),                  # charcoal plastic / rubber
    ('hazard', ['FFF08A', 'FFD23F', 'FFAE2B', 'F2821E', 'C95A16', '8F3D12']),
    ('red',    ['FF9C88', 'F45B4B', 'CC3636', '962630', '6A1E28']),
    ('teal',   ['A6F2DE', '5ED8BC', '2DB39A', '1F8676', '175E55']),                  # 90s teal accent
    ('purple', ['D9B8FF', 'AE84F0', '8358CC', '5E3C9E', '432B70']),
    ('pink',   ['FFC6DE', 'FF86B6', 'E0508E', 'A8346A']),
    ('blue',   ['BFE0FF', '7DB6FF', '4C86E8', '3459B8', '2A3F84']),
    ('lcd',    ['DCEFA8', 'B4D27E', '86A85C', '5C7A44', '3E5432']),
    ('brass',  ['FFF2B0', 'F9D768', 'E3AE3C', 'BC8628', '8A5E1E', '5E3E16']),
    ('bronze', ['F2C69A', 'D49A66', 'AE7446', '825334', '5C3A26']),
    ('patina', ['B8E8C8', '7CC6A4', '52A084', '3A7864', '2A5649']),
    ('emerald', ['D2FFE0', '7FF2A8', '2ED27A', '1A9C5A', '12693E']),
    ('glow',   ['FFFDF0', 'FFF2C4', 'FFE08A']),
    ('pearl',  ['FFFFFA', 'F1ECE6', 'DCD3CF', 'BDB2B4']),
]

RAMPS = GRADED_BASE + EXTRA_RAMPS


def _dedupe(ramps):
    """nudge exact duplicates by one blue step so every slot is unique"""
    seen = set()
    out = []
    for name, hs in ramps:
        nh = []
        for h in hs:
            c = list(_rgb(h))
            while tuple(c) in seen:
                c[2] = min(255, c[2] + 1) if c[2] < 255 else c[2] - 1
            seen.add(tuple(c))
            nh.append(_hex(c))
        out.append((name, nh))
    return out


RAMPS = _dedupe(RAMPS)
K = {'%s%d' % (n, i): _rgb(h) for n, hs in RAMPS for i, h in enumerate(hs)}
PAL = [_rgb(h) for _, hs in RAMPS for h in hs]
R = {n: [_rgb(h) for h in hs] for n, hs in RAMPS}     # R['jungle'][3]

# old C-style (dusk graded, published) colour -> tropical colour of the same slot
_flat_graded = {(n, i): K['%s%d' % (n, i)] for n, hs in GRADED_BASE for i in range(len(hs))}
OLD_TO_NEW = {}
for n_old, hs_old in PC.RAMPS:
    for i, a in enumerate(hs_old):
        OLD_TO_NEW[_rgb(a)] = _flat_graded[(n_old, i)]


def check():
    bad = []
    if len(set(PAL)) != len(PAL): bad.append('duplicate colours')
    for n, hs in RAMPS:
        ys = [luma(_rgb(h)) for h in hs]
        if n not in ('accent',) and any(ys[i] < ys[i + 1] - .5 for i in range(len(ys) - 1)): bad.append('%s not monotone light->dark' % n)
        if min(ys) < FLOOR_LUM - 1: bad.append('%s below floor luma' % n)
    return bad


if __name__ == '__main__':
    from PIL import Image, ImageDraw, ImageFont
    out = sys.argv[1] if len(sys.argv) > 1 else HERE
    os.makedirs(out, exist_ok=True)
    v = check()
    print('palette check:', 'PASS' if not v else v)
    with open(os.path.join(out, 'palette_tropical.txt'), 'w') as f:
        f.write('\n'.join('#' + _hex(c) for c in PAL) + '\n')
    with open(os.path.join(out, 'palette_tropical.gpl'), 'w') as f:
        f.write('GIMP Palette\nName: oasis_tropical_retro\nColumns: 8\n#\n')
        for n, hs in RAMPS:
            for i, h in enumerate(hs):
                c = _rgb(h)
                f.write('%3d %3d %3d\t%s_%d\n' % (c + (n, i)))
    cw, ch = 64, 40
    ncol = max(len(hs) for _, hs in RAMPS)
    img = Image.new('RGB', (110 + ncol * cw, len(RAMPS) * ch), (30, 28, 34))
    d = ImageDraw.Draw(img)
    ft = ImageFont.load_default()
    for r, (n, hs) in enumerate(RAMPS):
        d.text((6, r * ch + 14), n, fill=(240, 236, 220), font=ft)
        for i, h in enumerate(hs):
            c = _rgb(h)
            x, y = 110 + i * cw, r * ch
            d.rectangle((x, y, x + cw - 2, y + ch - 2), fill=c)
            d.text((x + 4, y + 24), h, fill=(20, 20, 20) if luma(c) > 120 else (240, 240, 240), font=ft)
    img.save(os.path.join(out, 'palette_tropical.png'))
    print(len(PAL), 'colours,', len(RAMPS), 'ramps ->', out)
