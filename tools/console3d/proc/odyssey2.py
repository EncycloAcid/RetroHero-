# Magnavox Odyssey² (1978). About 40 x 30 x 9 cm. Built from Evan-Amos's photo; no usable model exists.
import os, sys, math; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
silver = mat('silver', srgb('#9c9da0'), 0.38, metal=0.35)
blk = mat('blk', srgb('#1c1c1e'), 0.5, coat=0.1)
panel = mat('panel', srgb('#141416'), 0.35, coat=0.2)
key = mat('key', srgb('#dcdcd8'), 0.4)
keyd = mat('keyd', srgb('#3c3c40'), 0.4)
redk = mat('redk', srgb('#c42222'), 0.35)
hole = mat('hole', srgb('#060606'), 0.9)
ink = mat('ink', srgb('#e6e6e6'), 0.5)
dink = mat('dink', srgb('#202020'), 0.5)
rink = mat('rink', srgb('#c42222'), 0.45)
W2, FY, BY = 17.5, -14.0, 14.0
prism('plinth', rrect(-W2 - 0.4, W2 + 0.4, FY - 0.4, BY + 0.2, 1.2), 0.0, 2.2, blk, bevel=0.3, segs=3)
Z0, Z1, YS, YE = 3.6, 8.4, FY + 0.6, 6.0
prof = [(FY, 1.8), (BY, 1.8), (BY, Z1), (YE, Z1), (YS, Z0), (FY, Z0 - 0.3)]
xprism('top', prof, -W2, W2, silver, bevel=0.45, segs=4, angle=25)
ang = math.atan2(Z1 - Z0, YE - YS)
def zs(y): return Z0 + (y - YS) * (Z1 - Z0) / (YE - YS)
def onslope(o): o.rotation_euler = (ang, 0, 0); return o
# Keyboard panel and its keys: numbers, functions, then three alpha rows and the space bar.
onslope(box('kbd', (27.0, 15.0, 0.2), (1.5, -4.0, zs(-4.0) + 0.02), panel, bevel=0.3, segs=3))
rows = [(9.0, 10, key), (6.8, 10, key), (4.4, 10, key), (2.4, 10, key), (0.4, 10, key)]
yk = [1.6, -0.4, -3.0, -5.1, -7.2]
for r, (y, (_, n, m)) in enumerate(zip(yk, rows)):
    for i in range(n):
        x = -10.8 + i * 2.45 + (0.6 if r >= 3 else 0)
        mm = redk if (r == 1 and i == 9) else (keyd if r == 1 and i >= 5 else m)
        onslope(box(f'k{r}{i}', (1.7, 1.15, 0.35), (x, y, zs(y) + 0.25), mm, bevel=0.15, segs=3))
onslope(box('space', (7.5, 1.1, 0.35), (1.5, -9.2, zs(-9.2) + 0.25), key, bevel=0.15, segs=3))
slopedecal('NUMERIC', 4.0, 2.6, zs(2.6) + 0.13, 0.3, ink, math.degrees(ang), kind='regular')
slopedecal('ALPHA', 4.0, -1.9, zs(-1.9) + 0.13, 0.3, ink, math.degrees(ang), kind='regular')
# Logo top left.
slopedecal('ODYSSEY', -12.6, 4.4, zs(4.4) + 0.02, 1.0, dink, math.degrees(ang), kind='regular', width=5.2)
slopedecal('2', -9.4, 4.5, zs(4.5) + 0.02, 1.1, rink, math.degrees(ang), kind='bold')
slopedecal('MICROPROCESSOR', -12.6, 3.4, zs(3.4) + 0.02, 0.35, dink, math.degrees(ang), kind='regular', width=4.0)
# Rear strip: black panel with the cartridge slot, MAGNAVOX and the red power switch.
box('rear', (24.0, 6.0, 0.2), (4.0, 10.0, Z1 + 0.02), panel, bevel=0.3, segs=3)
box('slotrim', (9.0, 2.6, 0.3), (0.0, 10.0, Z1 + 0.12), blk, bevel=0.1)
box('slot', (8.0, 1.0, 0.2), (0.0, 10.0, Z1 + 0.2), hole, bevel=0.05)
for sx in (-1, 1):
    for i in range(10):
        box(f'str{sx}{i}', (0.12, 2.4, 0.05), (sx * (5.4 + i * 0.32), 10.0, Z1 + 0.13), mat('strm', srgb('#7a7a7e'), 0.4), bevel=0)
topdecal('MAGNAVOX', 11.0, 11.3, Z1 + 0.13, 0.6, ink, kind='bold', width=4.2)
box('pwr', (1.1, 1.1, 0.4), (10.9, 9.4, Z1 + 0.2), redk, bevel=0.12, segs=3)
finish(target=(0, 0, 3.5), default_out='odyssey2.png')
