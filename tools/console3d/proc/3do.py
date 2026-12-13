# Panasonic 3DO FZ-1 R.E.A.L. (1993). About 38 x 31 x 9 cm. Built from Evan-Amos's photo; no usable model exists.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
blk = mat('blk', srgb('#2a2a2d'), 0.55, coat=0.1)
lid = checkmat('lid', '#353538', '#2c2c2f', 14.0, rough=0.6, coat=0.05)
emb = mat('emb', srgb('#45454a'), 0.45)
hole = mat('hole', srgb('#070707'), 0.9)
gloss = mat('gloss', srgb('#121214'), 0.2, coat=0.4)
gold = mat('gold', srgb('#d6a640'), 0.4, metal=0.3)
copper = mat('copper', srgb('#b98a68'), 0.35, metal=0.6)
ink = mat('ink', srgb('#9a9a9e'), 0.5)
W2, D2 = 19.0, 15.5
# Base, the upper body and the big square lid on top.
prism('base', rrect(-W2 + 1.0, W2 - 1.0, -D2 + 0.6, D2 - 0.6, 2.5), 0.0, 6.2, blk, bevel=0.35, segs=4)
prism('upper', rrect(-16.8, 16.8, -14.6, 14.6, 3.0), 6.0, 7.2, blk, bevel=0.4, segs=4)
prism('lid', rrect(-15.6, 15.6, -13.4, 13.8, 2.2), 7.0, 8.7, lid, bevel=0.7, segs=6)
topdecal('Panasonic', 0, 2.0, 8.705, 2.6, emb, kind='bold', width=17.0)
topdecal('R·E·A·L', 0, -1.4, 8.705, 1.0, emb, kind='regular', width=6.5, spacing=1.6)
topdecal('3DO INTERACTIVE MULTIPLAYER', 0, -2.5, 8.705, 0.35, emb, kind='regular', width=6.5)
# The four ribbed corner pillars, each with a copper strip on its front.
for sx in (-1, 1):
    for sy in (-1, 1):
        x, y = sx * (W2 - 2.2), sy * (D2 - 2.0)
        cyl(f'pil{sx}{sy}', 2.9, 7.0, (x, y, 3.5), blk, bevel=0.5, verts=64)
        for k in range(5):
            cyl(f'rib{sx}{sy}{k}', 2.93, 0.1, (x, y, 1.2 + k * 1.15), mat('ribm', srgb('#17171a'), 0.6), bevel=0, verts=64)
        if sy < 0: box(f'cu{sx}', (2.0, 0.3, 0.45), (x, y - 2.8, 4.7), copper, bevel=0.1, segs=2)
# Front: the disc tray with its gold Panasonic badge, the slot above it, LEDs and the controller port.
FY = -D2 + 0.55
box('tray', (17.0, 0.6, 2.0), (0, FY - 0.15, 4.2), gloss, bevel=0.15, segs=3)
frontdecal('Panasonic', 0, FY - 0.47, 4.0, 1.0, gold, kind='bold', width=6.2)
box('slot', (17.4, 0.4, 0.25), (0, FY - 0.05, 5.45), hole, bevel=0.03)
frontdecal('R·E·A·L  3DO INTERACTIVE MULTIPLAYER  FZ-1', 0, FY - 0.02, 2.3, 0.35, ink, kind='regular', width=8.5)
box('ready', (0.5, 0.2, 0.25), (-12.3, FY - 0.05, 4.6), mat('led', srgb('#1a3a1a'), 0.3), bevel=0.03)
frontdecal('READY', -12.3, FY - 0.02, 4.0, 0.3, ink, kind='regular')
box('port', (2.2, 0.4, 1.0), (12.0, FY - 0.05, 2.2), hole, bevel=0.1)
box('eject', (1.2, 0.3, 0.5), (12.0, FY - 0.1, 4.5), gloss, bevel=0.1)
finish(target=(0, 0, 3.5), default_out='3do.png')
