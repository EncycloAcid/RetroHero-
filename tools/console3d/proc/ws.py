# Bandai WonderSwan (1999), skeleton black. 12.1 x 7.4 x 2.4 cm, lying face up (+y = top edge).
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
smoke = mat('smoke', srgb('#1e1e21'), 0.2, coat=0.6)
silver = mat('silver', srgb('#a9aaad'), 0.38, metal=0.4)
lcd = mat('lcd', srgb('#6b6e6c'), 0.5)
key = mat('key', srgb('#cfcfcf'), 0.35, coat=0.2)
hole = mat('hole', srgb('#08080a'), 0.85)
ink = mat('ink', srgb('#3a3a3e'), 0.45)
T = 2.3
W2, Y0, Y1 = 6.05, -3.7, 3.7
prism('body', rrect(-W2, W2, Y0, Y1, 1.7, 2.0, 1.5, 1.5, steps=20), 0.0, T, smoke, bevel=0.6, segs=6, angle=30)
# Silver bezel with the cut lower-left corner, and the screen.
bz = [(-2.95, -2.2), (-2.15, -3.0), (3.55, -3.0), (3.75, -2.8), (3.75, 2.95), (3.45, 3.25), (-2.65, 3.25), (-2.95, 2.95)]
prism('bezel', bz, T - 0.2, T + 0.04, silver, bevel=0.05, segs=2)
prism('lcd', rrect(-2.3, 3.2, -1.85, 2.55, 0.08), T + 0.04, T + 0.05, lcd)
lg = topdecal('WonderSwan', 1.75, 2.9, T + 0.045, 0.42, ink, kind='black', width=2.6); lg.data.shear = 0.25
# SOUND and START pills on the bezel, with their slanted labels.
for n, (name, x) in enumerate((('SOUND', -1.55), ('START', -0.35))):
    o = cyl('p' + name, 0.32, 0.22, (x, -2.6, T + 0.1), key, bevel=0.08, verts=32); o.scale = (1.45, 0.75, 1)
    t = topdecal(name, x - 0.25, -2.05, T + 0.045, 0.22, ink, kind='bold', rot=-35)
# Two diamond clusters of four rounded-triangle keys (X and Y) on the left.
def tri(name, x, y, rot):
    o = cyl(name, 0.5, 0.28, (x, y, T + 0.1), key, bevel=0.22, verts=3); o.rotation_euler = (0, 0, math.radians(rot)); return o
for c, cy_ in (('X', 1.75), ('Y', -1.0)):
    cx_ = -4.55
    for k, (dx, dy, r) in enumerate(((0, 0.62, 90), (0.62, 0, 0), (0, -0.62, -90), (-0.62, 0, 180))):
        tri(f'{c}{k}', cx_ + dx, cy_ + dy, r)
# A and B at the bottom right.
tri('A', 5.0, -1.85, 30); tri('B', 4.05, -2.6, 30)
for n, (x, y) in (('A', (5.35, -1.35)), ('B', (3.55, -2.25))):
    topdecal(n, x, y, T + 0.005, 0.25, ink, kind='bold')
# Speaker at the top right: a dark disc with slits.
cyl('spk', 0.95, 0.05, (4.85, 1.2, T - 0.02), hole, bevel=0.02, verts=64)
for i in range(5):
    box(f'slit{i}', (0.9, 0.08, 0.04), (5.0, 0.9 + i * 0.18, T + 0.02), mat('slit', srgb('#2a2a2c'), 0.4), bevel=0)
box('slot', (4.6, 0.45, 0.9), (0.6, Y1 + 0.02, T / 2), hole, bevel=0.05)
finish(target=(0, 0, 1.2), default_out='ws.png')
