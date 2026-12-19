#!/usr/bin/env python3
"""Regenerate every batch-6 (tropical retro) asset, then run the asset check.

Deterministic: running it twice produces byte-identical PNGs. Inputs (trees_c, buildings_c, player_c, ui_c,
tilesets/oasis_terrain.png) are only read, never modified.

  palette_tropical.py  -> tools/collectathon/palette_tropical.{txt,gpl,png}
  recolor.py           -> core/assets/collectathon/{trees,buildings,player,ui}/   (recoloured C-style assets)
  gen_terrain.py       -> core/assets/collectathon/terrain/terrain.png + terrain.json
  gen_buildings.py     -> core/assets/collectathon/buildings/{shed,watchtower,radio_mast,shipwreck,plane_wreck}.png
  gen_items.py         -> core/assets/collectibles/<id>.png (32x32), world/<id>.png (16x16), large/<id>.png,
                          core/assets/collectathon/tools/<tool>.png (24x24)
  check_assets.py      -> existence / size / palette / layout checks

Previews (need a JDK): tools/collectathon/make_previews.sh [out dir]
Usage: python3 tools/collectathon/gen_all.py
"""
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)


def main():
    subprocess.run([sys.executable, os.path.join(HERE, 'palette_tropical.py'), HERE], check=True)
    import recolor
    import gen_terrain
    import gen_buildings
    import gen_items
    recolor.build()
    gen_terrain.build()
    gen_buildings.build()
    gen_items.build()
    return subprocess.run([sys.executable, os.path.join(HERE, 'check_assets.py')]).returncode


if __name__ == '__main__':
    sys.exit(main())
