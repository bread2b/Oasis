#!/usr/bin/env python3
"""Batch 6 asset check (read-only; exit code 1 on any failure).

  1. all 30 collectibles in CollectibleCatalog.java have collectibles/<id>.png (32x32) + collectibles/world/<id>.png (16x16),
     large ones also collectibles/large/<id>.png; iconPath in the catalog points at collectibles/<id>.png
  2. every path ArtPaths.java names exists (terrain atlas, trees, buildings, ui, 16 player frames, 5 tool icons 24x24)
  3. every Gdx.files.internal("...") literal in core/ + lwjgl3/ sources exists under core/assets
  4. TileArt.java cell constants == gen_terrain.LAYOUT (and terrain.json), atlas is 16 x TileArt.ROWS cells
  5. generated art is on the tropical palette with alpha only 0 / 96 / 255
  6. old assets the art was recoloured from are still there (trees_c, buildings_c, player_c, ui_c, tilesets/oasis_terrain.png)

Usage: python3 tools/collectathon/check_assets.py
"""
import glob
import json
import os
import re
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(REPO, 'core', 'assets')
SRC = os.path.join(REPO, 'core', 'src', 'main', 'java', 'com', 'WOA', 'Oasis')
sys.path.insert(0, HERE)

fails = []
checked = 0


def ok(cond, msg):
    global checked
    checked += 1
    if not cond:
        fails.append(msg)
    return cond


def read(p):
    with open(p, encoding='utf-8') as f:
        return f.read()


def asset(rel, size=None):
    p = os.path.join(ASSETS, rel)
    if not ok(os.path.isfile(p) and os.path.getsize(p) > 0, 'missing/empty asset: ' + rel):
        return None
    im = Image.open(p)
    if size is not None:
        ok(im.size == size, '%s is %dx%d, expected %dx%d' % ((rel,) + im.size + size))
    return im


# ---- 1. collectibles -------------------------------------------------------------------------------------------------
cat = read(os.path.join(SRC, 'collect', 'CollectibleCatalog.java'))
ids = re.findall(r'new CollectibleDef\.Builder\("([a-z0-9_]+)"', cat)
ok(len(ids) == 30 and len(set(ids)) == 30, 'catalog should list 30 unique ids, found %d' % len(set(ids)))
large = set()
for block in re.split(r'(?=new CollectibleDef\.Builder\()', cat)[1:]:
    m = re.match(r'new CollectibleDef\.Builder\("([a-z0-9_]+)"', block)
    if m and '.large()' in block.split('.build()')[0]:
        large.add(m.group(1))
ok(len(large) == 5, 'expected 5 large collectibles, found %s' % sorted(large))
defsrc = read(os.path.join(SRC, 'collect', 'CollectibleDef.java'))
ok('"collectibles/" + ' in defsrc and '".png"' in defsrc, 'CollectibleDef.iconPath should be collectibles/<id>.png')
for i in ids:
    asset('collectibles/%s.png' % i, (32, 32))
    asset('collectibles/world/%s.png' % i, (16, 16))
    if i in large:
        asset('collectibles/large/%s.png' % i)
extra = {os.path.basename(p)[:-4] for p in glob.glob(os.path.join(ASSETS, 'collectibles', '*.png'))} - set(ids)
ok(not extra, 'stray collectible icons not in catalog: %s' % sorted(extra))

# ---- 2. ArtPaths ------------------------------------------------------------------------------------------------------
ap = read(os.path.join(SRC, 'art', 'ArtPaths.java'))
root = re.search(r'ROOT = "([^"]+)"', ap).group(1)
for name, rel in re.findall(r'public static final String (\w+) = ROOT \+ "([^"]+)"', ap):
    asset(root + rel)
for d in ('down', 'up', 'left', 'right'):
    for f in range(4):
        asset('%splayer/player%s%d.png' % (root, d, f), (32, 32))
tool_src = read(os.path.join(SRC, 'tools', 'ToolType.java'))
tools = re.findall(r'^\s{4}([A-Z_]+)\(', tool_src, re.M)
ok(len(tools) == 5, 'expected 5 tools, found %s' % tools)
for t in tools:
    asset('%stools/%s.png' % (root, t.lower()), (24, 24))

# ---- 3. literal asset paths in code ----------------------------------------------------------------------------------
for p in glob.glob(os.path.join(REPO, 'core', 'src', '**', '*.java'), recursive=True) + \
         glob.glob(os.path.join(REPO, 'lwjgl3', 'src', '**', '*.java'), recursive=True):
    if p.endswith('ArtPaths.java'):
        continue   # ROOT-relative paths, covered by section 2
    src = read(p)
    # complete literals ("trees_c/coconuttree.png")
    for lit in re.findall(r'(?<![+\w] )"([a-z][\w/]*/[\w.]+\.(?:png|tmx|tsx|fnt|atlas))"', src):
        ok(os.path.exists(os.path.join(ASSETS, lit)), '%s references missing asset %s' % (os.path.relpath(p, REPO), lit))
    # prefix + ... + suffix ("player_c/player" + dir + i + ".png")
    for pre, suf in re.findall(r'"([a-z][\w/]*/[\w]*)" \+ [^;]*?\+ "(\.\w+)"', src):
        ok(glob.glob(os.path.join(ASSETS, pre + '*' + suf)), '%s: no asset matches %s*%s' % (os.path.relpath(p, REPO), pre, suf))

# ---- 4. terrain atlas layout ------------------------------------------------------------------------------------------
import gen_terrain  # noqa: E402  (importing only builds LAYOUT; nothing is written)
ta = read(os.path.join(SRC, 'art', 'TileArt.java'))
java = dict((k, int(v)) for k, v in re.findall(r'\b([A-Z][A-Z0-9_]*) = (\d+)', ta))
alias = {'SHALLOW0': 'shallow_f0v0', 'DEEP0': 'deep_f0v0', 'COLUMNS': None, 'ROWS': None}
for k, v in java.items():
    name = alias.get(k, k.lower())
    if name is None:
        continue
    ok(gen_terrain.LAYOUT.get(name) == v, 'TileArt.%s = %d but gen_terrain LAYOUT[%s] = %s' % (k, v, name, gen_terrain.LAYOUT.get(name)))
ok(java.get('COLUMNS') == gen_terrain.COLS and java.get('ROWS') == gen_terrain.ROWS, 'TileArt COLUMNS/ROWS != gen_terrain')
atlas = asset('collectathon/terrain/terrain.png', (16 * gen_terrain.COLS, 16 * gen_terrain.ROWS))
js = os.path.join(ASSETS, 'collectathon', 'terrain', 'terrain.json')
if ok(os.path.isfile(js), 'missing terrain.json'):
    ok(json.load(open(js))['cells'] == gen_terrain.LAYOUT, 'terrain.json cells != gen_terrain.LAYOUT (re-run gen_all.py)')

# ---- 5. palette / alpha -----------------------------------------------------------------------------------------------
import kit  # noqa: E402
gen = sorted(glob.glob(os.path.join(ASSETS, 'collectathon', '**', '*.png'), recursive=True) +
             glob.glob(os.path.join(ASSETS, 'collectibles', '**', '*.png'), recursive=True))
for p in gen:
    off, bad = kit.validate(Image.open(p))
    ok(off == 0 and bad == 0, '%s: %d off-palette px, %d bad-alpha px' % (os.path.relpath(p, ASSETS), off, bad))

# ---- 6. reused originals kept ----------------------------------------------------------------------------------------
for d in ('trees_c', 'buildings_c', 'player_c', 'ui_c'):
    ok(len(glob.glob(os.path.join(ASSETS, d, '*.png'))) > 0, 'original asset folder %s is gone' % d)
ok(os.path.isfile(os.path.join(ASSETS, 'tilesets', 'oasis_terrain.png')), 'tilesets/oasis_terrain.png is gone')

print('asset check: %d checks, %d generated images, %d collectibles (%d large), %d tools'
      % (checked, len(gen), len(ids), len(large), len(tools)))
if fails:
    print('FAIL (%d):' % len(fails))
    for f in fails:
        print('  -', f)
    sys.exit(1)
print('PASS')
