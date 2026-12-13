# Atari 5200 SuperSystem, four-port model (1982). About 33 x 33 x 8 cm. Built from Evan-Amos's photos.
import os, sys, math; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
blk = mat('blk', srgb('#242426'), 0.5, coat=0.12)
blk2 = mat('blk2', srgb('#18181a'), 0.6)
hole = mat('hole', srgb('#060606'), 0.9)
alu = mat('alu', srgb('#a7a7a9'), 0.35, metal=0.7)
ink = mat('ink', srgb('#2a2a2a'), 0.5)
rain = gradmat('rain', ['#e0a020', '#d04020', '#2060c0', '#20a040'], -11, -7, rough=0.4)
red = mat('red', srgb('#b0201a'), 0.4)
W2, FY, BY = 16.6, -16.0, 16.0
# Wedge: low front lip, top rising toward a flat rear section (the controller storage lid).
Z0, Z1, YS, YE = 4.3, 8.0, FY + 1.6, 3.5
prof = [(FY, 0.0), (BY, 0.0), (BY, Z1), (YE, Z1), (YS, Z0), (FY, Z0 - 0.4)]
xprism('body', prof, -W2, W2, blk, bevel=0.5, segs=4, angle=25)
ang = math.atan2(Z1 - Z0, YE - YS)
def zs(y): return Z0 + (y - YS) * (Z1 - Z0) / (YE - YS)
def onslope(o, y): o.rotation_euler = (ang, 0, 0); return o
# Front vent band: short slots running up the slope, across the width.
for i in range(46):
    x = -14.8 + i * (29.6 / 45)
    onslope(box(f'fv{i}', (0.22, 2.2, 0.12), (x, -12.0, zs(-12.0) + 0.02), hole, bevel=0.03, segs=2), -12.0)
# Brushed band with the Atari 5200 logo.
onslope(box('band', (31.0, 5.2, 0.12), (0, -6.6, zs(-6.6) + 0.04), alu, bevel=0.05, segs=2), -6.6)
o = slopedecal('ATARI 5200', -9.0, -7.5, zs(-7.5) + 0.12, 0.8, rain, math.degrees(ang), kind='bold', width=5.0)
# Rear vent bands either side of the cartridge slot.
for sx in (-1, 1):
    for i in range(16):
        x = sx * (5.6 + i * 0.6)
        onslope(box(f'rv{sx}{i}', (0.24, 3.4, 0.12), (x, -1.2, zs(-1.2) + 0.02), hole, bevel=0.03, segs=2), -1.2)
slot = onslope(box('slotrim', (9.2, 3.6, 0.5), (0, -1.0, zs(-1.0) + 0.15), blk2, bevel=0.15, segs=3), -1.0)
onslope(box('slot', (8.0, 1.2, 0.2), (0, -1.0, zs(-1.0) + 0.42), hole, bevel=0.05), -1.0)
# Power button at the front right.
onslope(box('power', (2.4, 1.3, 0.4), (12.8, -10.4, zs(-10.4) + 0.15), blk2, bevel=0.12, segs=3), -10.4)
slopedecal('POWER ON/OFF', 12.8, -10.3, zs(-10.3) + 0.36, 0.22, red, math.degrees(ang), kind='bold', width=1.8)
# Seam of the storage lid at the back.
box('seam', (31.0, 0.12, 0.05), (0, YE + 0.4, Z1 + 0.01), hole, bevel=0)
# Front: recessed strip with the four controller ports.
box('portbay', (24.0, 0.3, 2.0), (0, FY - 0.1, 1.9), blk2, bevel=0.1)
for i in range(4):
    box(f'port{i}', (3.0, 0.3, 1.0), (-8.7 + i * 5.8, FY - 0.25, 1.9), hole, bevel=0.1)
finish(target=(0, 0, 3.5), default_out='atari5200.png')
