#!/usr/bin/env python3
"""Colour-region statistics (hue-class masks: water / grass / sand / dirt-wood / red roof) of any image, for comparing a scene render
with the C concept art.  Usage: python3 -B tools/style_concept_ref.py <image> [<image> ...]   (images are box-downscaled to 480x320)"""
import sys, colorsys
import numpy as np
from PIL import Image


def load(p, sz=(480, 320)):
    im = Image.open(p).convert('RGB').resize(sz, Image.BOX)
    return np.array(im).reshape(-1, 3)/255.


def regions(px):
    hls = np.array([colorsys.rgb_to_hls(*p) for p in px])
    h = hls[:, 0]*360; l = hls[:, 1]; s = hls[:, 2]
    cls = {'water': (h > 185) & (h < 250) & (s > 0.25), 'grass': (h >= 60) & (h <= 165) & (s > 0.15), 'sand': (h >= 25) & (h < 60) & (l > 0.55),
           'dirt/wood': (h >= 8) & (h < 40) & (l <= 0.5), 'roof/red': ((h < 25) | (h > 330)) & (s > 0.3) & (l > 0.4)}
    out = {}
    for k, m in cls.items():
        if m.sum() < 50: continue
        rgb = px[m].mean(0)
        hh, ll, ss = colorsys.rgb_to_hls(*rgb)
        out[k] = dict(area=float(m.mean()), rgb=[int(v*255) for v in rgb], H=hh*360, S=ss, L=ll, Lsd=float(l[m].std()))
    return out


if __name__ == '__main__':
    for p in sys.argv[1:]:
        print('==', p)
        for k, v in regions(load(p)).items():
            print('  %-10s %5.1f%% area  RGB=%s  H%3.0f S%.2f L%.2f  sd(L)=%.2f' % (k, 100*v['area'], tuple(v['rgb']), v['H'], v['S'], v['L'], v['Lsd']))
