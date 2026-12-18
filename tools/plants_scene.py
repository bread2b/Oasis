#!/usr/bin/env python3
"""Render the batch scene (terrain + trees + crops + decor) from any checkout of the repo -- used for before/after plant comparisons.
Usage: python3 -B tools/plants_scene.py <repo_root> <out_dir> [name]
  <repo_root>  repo whose tools/ + core/assets are used (current checkout, or a `git archive` of an older commit)
  writes <out_dir>/<name>_1x.png and <name>_3x.png (+ <name>_zoom.png: two 3x crops with plants in close-up)"""
import os, sys
repo, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2])
name = sys.argv[3] if len(sys.argv) > 3 else 'scene'
sys.path.insert(0, os.path.join(repo, 'tools'))
sys.argv = sys.argv[:1]
import preview_elements_c as P
P.AS = os.path.join(repo, 'core/assets')
P.OUT = out
os.makedirs(out, exist_ok=True)
sc = P.scene()[0]
sc.save(os.path.join(out, name + '_1x.png'))
S = 3
sc.resize((sc.width*S, sc.height*S), P.Image.NEAREST).convert('RGB').save(os.path.join(out, name + '_3x.png'))
# close-ups: field + palms / banana grove
a = sc.crop((0, 70, 200, 190)); b = sc.crop((20, 150, 220, 270))
z = P.Image.new('RGB', (a.width*5 + b.width*5 + 10, max(a.height, b.height)*5), (34, 30, 28))
z.paste(a.convert('RGB').resize((a.width*5, a.height*5), P.Image.NEAREST), (0, 0))
z.paste(b.convert('RGB').resize((b.width*5, b.height*5), P.Image.NEAREST), (a.width*5 + 10, 0))
z.save(os.path.join(out, name + '_zoom.png'))
print('scene', sc.size, '->', out)
