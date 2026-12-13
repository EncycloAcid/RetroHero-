# Nintendo Pokémon mini (2001), Wooper Blue, lying flat. 7.4 x 5.8 x 2.3 cm. Built from photos.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
shell = mat('shell', srgb('#8fc3e6'), 0.25, coat=0.5)
shell2 = mat('shell2', srgb('#7ab0d6'), 0.3, coat=0.4)
bez = mat('bez', srgb('#111114'), 0.25, coat=0.3)
lcd = mat('lcd', srgb('#9aa58e'), 0.45)
lime = mat('lime', srgb('#9ad43a'), 0.3, coat=0.4)
ink = mat('ink', srgb('#f2f2f2'), 0.5)
dk = mat('dk', srgb('#3a5a7a'), 0.4)
N = 96
def blob(k, dy=0.0):
    # wider at the top, rounded bottom corners, a slight waist on the sides
    pts = rrect(-2.9 * k, 2.9 * k, -3.7 * k + dy, 3.7 * k + dy, 2.2 * k, 2.2 * k, 1.6 * k, 1.6 * k, steps=16)
    return resample(pts, N)
loft('body', [(0.0, blob(0.92)), (0.4, blob(0.99)), (1.6, blob(1.0)), (2.1, blob(0.95)), (2.3, blob(0.86))], shell, bevel=0.0)
# Oval screen surround with the Nintendo plate, then the buttons.
import math
def oval(cx, cy, rx, ry, n=64): return [(cx + rx * math.cos(2 * math.pi * i / n), cy + ry * math.sin(2 * math.pi * i / n)) for i in range(n)]
prism('bezel', oval(0, 1.15, 2.35, 1.85), 2.2, 2.32, bez, bevel=0.05, segs=2)
prism('lcd', rrect(-1.45, 1.45, 0.35, 2.15, 0.1), 2.32, 2.33, lcd)
topdecal('Nintendo', 0, 2.55, 2.33, 0.26, ink, kind='bold', width=1.3)
topdecal('Pokémon mini', 0, -0.4, 2.33, 0.28, ink, kind='bold', width=1.9)
cx, cy = -1.4, -2.0
box('dh', (1.5, 0.5, 0.35), (cx, cy, 2.3), lime, bevel=0.12, segs=3)
box('dv', (0.5, 1.5, 0.35), (cx, cy, 2.3), lime, bevel=0.12, segs=3)
cyl('pwr', 0.22, 0.2, (0.15, -1.6, 2.28), shell2, bevel=0.06, verts=32)
for n, (x, y) in (('A', (1.75, -1.3)), ('B', (1.1, -2.3)), ('C', (2.05, -2.45))):
    cyl('b' + n, 0.38 if n != 'C' else 0.28, 0.3, (x, y, 2.3), lime, bevel=0.1, verts=40)
cyl('rumble', 0.25, 0.1, (0.15, -2.6, 2.23), dk, bevel=0.03, verts=32)
box('slot', (2.2, 0.3, 0.9), (0, 3.85, 1.15), mat('hole', srgb('#1a2a3a'), 0.9), bevel=0.05)
finish(target=(0, 0, 1.2), default_out='pokemini.png')
