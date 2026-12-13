# Atari Jaguar (1993). About 25 x 24 x 6.5 cm. Built from photos; no downloadable model exists.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
blk = mat('blk', srgb('#232325'), 0.5, coat=0.12)
blk2 = mat('blk2', srgb('#1a1a1c'), 0.62)
hole = mat('hole', srgb('#060606'), 0.9)
red = mat('red', srgb('#d8202a'), 0.3, coat=0.4)
redink = mat('redink', srgb('#b01818'), 0.45)
ink = mat('ink', srgb('#c8c8c8'), 0.5)
N = 128
W2, FY, BY = 12.4, -12.0, 12.0
def sec(z, x, y0, r_f, r_b=1.2): return (z, resample(rrect(-x, x, y0, BY - (0 if z < 4 else 0.3), r_f, r_f, r_b, r_b), N))
body = loft('body', [sec(0.0, W2, FY, 5.5), sec(1.0, W2, FY, 5.5), sec(1.8, W2 - 0.2, FY + 0.9, 5.3), sec(2.6, W2 - 0.4, FY + 2.9, 5.1),
                     sec(3.4, W2 - 0.7, FY + 5.7, 4.9), sec(4.0, W2 - 1.0, FY + 8.6, 4.6), sec(4.3, W2 - 1.4, FY + 10.4, 4.3)], blk, bevel=0.0)
# Shallow round dish in the middle of the top.
cut(body, cyl('c_dish', 6.3, 2.0, (0, -0.6, 3.45 + 1.0), blk, bevel=0, verts=128))
cyl('dish', 6.3, 0.05, (0, -0.6, 3.47), blk2, bevel=0, verts=128)
# Rear hump with the cartridge slot.
hump = xprism('hump', [(2.4, 3.0), (BY - 0.4, 3.0), (BY - 0.4, 6.1), (4.6, 6.1), (2.4, 4.2)], -6.5, 6.5, blk, bevel=0.4, segs=5)
cut(hump, box('c_slot', (9.6, 4.6, 4.0), (0, 7.6, 6.6), blk, bevel=0))
box('slot_in', (9.6, 4.6, 0.1), (0, 7.6, 3.6), hole, bevel=0)
# Ribbed fins at the back left and right, rising toward the back.
for sx in (-1, 1):
    xa, xb = sx * 6.6, sx * (W2 - 0.2)
    xs = sorted((xa, xb))
    f = xprism(f'fin{sx}', [(-0.6, 3.0), (BY - 0.2, 3.0), (BY - 0.2, 6.3), (BY - 1.4, 6.6), (-0.6, 4.3)], xs[0], xs[1], blk, bevel=0.35, segs=4)
    for i in range(9):
        x = xs[0] + 0.55 + i * (xs[1] - xs[0] - 1.1) / 8
        g = xprism(f'rib{sx}{i}', [(0.4, 4.2), (BY - 1.6, 6.45), (BY - 1.6, 6.75), (0.4, 4.5)], x - 0.09, x + 0.09, hole)
# Front chin: the oval bumper with the red power button and the printing.
chin = loft('chin', [(0.8, resample(rrect(-8.4, 8.4, FY - 0.5, FY + 4.0, 4.0, 4.0, 0.5, 0.5), N)),
                     (2.4, resample(rrect(-8.0, 8.0, FY - 0.35, FY + 3.6, 3.7, 3.7, 0.5, 0.5), N)),
                     (2.75, resample(rrect(-7.4, 7.4, FY + 0.1, FY + 3.4, 3.2, 3.2, 0.5, 0.5), N))], blk2, bevel=0.0)
cyl('pbtn', 0.85, 0.35, (0, FY + 2.45, 2.85), red, bevel=0.12, verts=64)
ang = 10
topdecal('ATARI', 0, FY + 1.15, 2.765, 0.45, ink, kind='bold', width=1.5)
topdecal('64-BIT INTERACTIVE MULTIMEDIA SYSTEM', 0, FY + 0.45, 2.765, 0.3, ink, kind='bold', width=8.6, spacing=1.3)
# JAGUAR logo on the left front slope.
jg = slopedecal('JAGUAR', -7.3, FY + 4.3, 3.36, 1.4, redink, 14, kind='slab', width=6.0); jg.data.shear = 0.35
# Front ports under the chin and the side cartridge-shaped expansion port on the right.
box('av', (1.4, 0.2, 0.6), (2.6, FY - 0.42, 0.55), hole, bevel=0.05)
box('dsp', (0.8, 0.2, 0.5), (-2.6, FY - 0.42, 0.55), hole, bevel=0.05)
box('xport', (0.35, 8.0, 1.1), (W2 + 0.08, 4.0, 1.2), blk2, bevel=0.08)
finish(target=(0, 0, 2.8), default_out='jaguar.png')
