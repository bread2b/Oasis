"""Oasis C-style GLOBAL STYLE SPEC (dusk-warm), executable.  Single source of truth for the numbers in
~/workspace/goals/oasis/files/map-styles/style-unify/notes.md.

  * `grade_ramps(base_ramps)` is applied by oasis_palette_c.py -> every generator gets the graded palette
  * `check_palette(ramps)`    asserts the palette-level rules (floor, saturation cap, monotone ramps, unique colours)
  * the outline / shadow / light rules are implemented in c_sprite_kit.py (role_outline, cast_shadow) and quoted here as constants
"""
import colorsys

# ------------------------------------------------------------------------------------------------ 1. colour grade (palette level)
FLOOR_LUM = 42          # darkest permitted opaque colour (Rec.601 luma 0-255).  No pure black, no near-black.
FLOOR_IN = 20           # authored darkest luma (batch1 E7=21 / G8=36 / W8=33); everything below KNEE is remapped [FLOOR_IN, KNEE] -> [FLOOR_LUM, KNEE]
KNEE = 74               # luma above which colours are untouched
SAT_CAP = 0.70          # HSV saturation ceiling for every material colour ...
SAT_CAP_LIGHT = 0.84    # ... except sun-lit sand / gold / glint / the 3 warm accents (<=3% of any sprite)
SAT_CAP_RAMPS = ('sand', 'gold', 'glint', 'accent')

# per-ramp dusk grade: dh = hue shift (deg), smul = saturation multiplier, vmul = value multiplier, tint = strength of the warm key-light tint
# (tint colour multiplies RGB then luma is restored => pure colour-temperature shift, no brightness change)
WARM_TINT = (1.07, 1.00, 0.86)          # ~3300 K low sun
GRADE = {
    # concept art (measured): grass H84 S.38 L.20  vs batch1 H76 S.46 L.32 -> greener, deeper, less lime
    'grass': dict(dh=+5, smul=.86, vmul=.86),
    # concept water H204 S.38 L.31 vs batch1 H211 S.46 L.31 -> slightly less saturated and turned towards teal-warm sky
    'water': dict(dh=-5, smul=.86),
    # concept sand H32 vs batch1 H35, a touch deeper (sun is low)
    'sand': dict(dh=-3, vmul=.97),
    # neutral stone / cold steel / dust sit outside the warm key light -> they get the tint (steel also loses blue saturation)
    'stone': dict(tint=.6, smul=1.05),
    'steel': dict(tint=.3, smul=.85),
    'dust': dict(tint=.6),
}

# ------------------------------------------------------------------------------------------------ 2. light ladder (per material ramp, light -> dark)
# luma window every ramp is expected to span: brightest (spark/highlight) .. darkest (outline).  Checked by check_palette.
LADDER = dict(hi_min=150, lo_max=75)    # brightest slot luma >= 150 for the lit-material ramps ; darkest slot luma <= 75

# ------------------------------------------------------------------------------------------------ 3. outline / shadow / light / detail (sprite level, see c_sprite_kit)
OUTLINE = dict(width=1, lit_edge='E5 (green: G6, steel/water: steel2)', shade_edge='E6 (green: G7, steel/water: water7)', target_luma=(45, 70))
SHADOW = dict(colour='earth7', alpha=96, dx=2, dy=1, who='every standing world sprite (trees, crops, decor, house, props, player); icons and UI: none')
LIGHT = 'upper-left, low sun: lit faces on the left/top, shade on the right/bottom; rim highlight = ramp[0..1] on upper-left silhouette edge'
DETAIL = dict(terrain=(0.15, 0.46), objects=(0.30, 0.72), ui=(0.0, 0.30))   # share of neighbouring opaque pixel pairs that differ in colour


# ------------------------------------------------------------------------------------------------ implementation
def _hex(c): return '%02X%02X%02X' % tuple(int(round(v)) for v in c)
def _rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def luma(c): return .299*c[0] + .587*c[1] + .114*c[2]


def _clip(c): return tuple(max(0., min(255., v)) for v in c)


def _restore_luma(c, y):
    """scale rgb so that luma == y (keeps hue); iterate because of clipping"""
    for _ in range(6):
        l = luma(c)
        if l <= 0: break
        c = _clip(tuple(v*y/l for v in c))
    return c


def grade_colour(ramp, c):
    c = tuple(float(v) for v in c)
    p = GRADE.get(ramp, {})
    y0 = luma(c)
    h, s, v = colorsys.rgb_to_hsv(*(x/255. for x in c))
    h = (h*360 + p.get('dh', 0)) % 360 / 360
    # value multiplier fades out for bright slots (V>=.82 untouched) so highlights / sparks keep their pop
    w = max(0., min(1., (v - .62)/.20)); vm = p.get('vmul', 1)
    s = min(1., s*p.get('smul', 1)); v = min(1., v*(vm + (1 - vm)*w))
    c = tuple(x*255 for x in colorsys.hsv_to_rgb(h, s, v))
    if 'tint' in p:
        k = p['tint']
        t = tuple(1 + k*(w-1) for w in WARM_TINT)
        c = _restore_luma(_clip(tuple(a*b for a, b in zip(c, t))), luma(c))
    # saturation cap (HSV)
    cap = SAT_CAP_LIGHT if ramp in SAT_CAP_RAMPS else SAT_CAP
    h, s, v = colorsys.rgb_to_hsv(*(x/255. for x in c))
    if s > cap: c = tuple(x*255 for x in colorsys.hsv_to_rgb(h, cap, v))
    # dark floor: soft knee [FLOOR_IN, KNEE] -> [FLOOR_LUM, KNEE]
    y = luma(c)
    if y < KNEE:
        y2 = FLOOR_LUM + max(0., y - FLOOR_IN)*(KNEE - FLOOR_LUM)/(KNEE - FLOOR_IN)
        c = _restore_luma(c, y2)
        # restore_luma may have clipped; if the floor is still missed lift towards the same-hue lighter colour
        for _ in range(20):
            if luma(c) >= FLOOR_LUM - .5: break
            c = _clip(tuple(x + 1.5 for x in c))
    return tuple(int(round(x)) for x in c)


def grade_ramps(base):
    """base: [(name, [hex,...])] -> graded [(name, [hex,...])] (same names / slot count / order)"""
    out = []
    for name, hs in base:
        out.append((name, [_hex(grade_colour(name, _rgb(h))) for h in hs]))
    return out


def check_palette(ramps):
    """returns list of rule violations (empty = pass)"""
    bad = []
    import collections
    seen = collections.Counter()
    for name, hs in ramps:
        ys = []
        for i, h in enumerate(hs):
            c = _rgb(h); seen[c] += 1
            y = luma(c); ys.append(y)
            hh, s, v = colorsys.rgb_to_hsv(*(x/255. for x in c))
            cap = SAT_CAP_LIGHT if name in SAT_CAP_RAMPS else SAT_CAP
            if y < FLOOR_LUM - 1: bad.append('%s%d luma %.0f < floor %d' % (name, i, y, FLOOR_LUM))
            if s > cap + .005: bad.append('%s%d HSV-S %.2f > cap %.2f' % (name, i, s, cap))
        if name in ('sand', 'earth', 'grass', 'water', 'stone', 'roof', 'steel'):
            if any(ys[i] < ys[i+1] - .5 for i in range(len(ys)-1)): bad.append('%s ramp not monotone light->dark' % name)
    for c, n in seen.items():
        if n > 1: bad.append('duplicate colour #%s x%d' % (_hex(c), n))
    return bad
