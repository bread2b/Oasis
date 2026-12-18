#!/usr/bin/env python3
"""Per-plant share (%) of each grass-ramp step G0..G8 among all green pixels (+ non-green share).  Usage: python3 -B plants_hist.py <assets_dir>"""
import os, sys, json
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
PAL = [tuple(int(l.strip().lstrip('#')[i:i+2], 16) for i in (0, 2, 4)) for l in open(os.path.join(HERE, 'oasis_palette_c.txt')) if l.strip()]
GREEN = PAL[18:27]
src = sys.argv[1]
def tile(name):
    for b in (src, os.path.join(src, 'tilesets')):
        p = os.path.join(b, 'oasis_terrain.png')
        if os.path.exists(p): break
    ids = json.load(open(os.path.join(os.path.dirname(p), 'oasis_terrain.json')))['tiles']
    i = ids[name]['id']; return Image.open(p).convert('RGBA').crop(((i % 16)*16, (i//16)*16, (i % 16)*16+16, (i//16)*16+16))
items = [(n, Image.open(os.path.join(src, 'trees_c', n + '.png'))) for n in ('coconuttree', 'mangotree', 'bananatree_1', 'bananatree_2')]
items += [(n, Image.open(os.path.join(src, 'crops_c', n + '.png'))) for n in ('wheat_0', 'wheat_1', 'wheat_2', 'corn_0', 'corn_1', 'corn_2')]
items += [('shrub_0', tile('shrub_0')), ('shrub_2', tile('shrub_2')), ('cactus_0', tile('cactus_0')), ('cactus_tall', tile('cactus_tall_top')), ('clover_0', tile('clover_0'))]
print('%-13s %s  nongreen%%' % ('', ' '.join('G%d' % i + '  ' for i in range(9))))
for n, im in items:
    a = np.array(im.convert('RGBA')); a = a[a[..., 3] == 255][:, :3]
    cnt = [sum(1 for p in a if tuple(p) == g) for g in GREEN]; tot = max(1, sum(cnt))
    print('%-13s %s  %3d' % (n, ' '.join('%3d ' % (100*c//tot) for c in cnt), 100*(len(a)-sum(cnt))//max(1, len(a))))
