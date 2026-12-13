# Sega Game Gear (1990). 21 x 11.3 x 3.8 cm, lying face up (+y is the top edge, where the cartridge goes).
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
blk = mat('blk', srgb('#252528'), 0.5, coat=0.1)
gloss = mat('gloss', srgb('#060607'), 0.22, coat=0.25)
lcd = mat('lcd', srgb('#596055'), 0.55)
lcdrim = mat('lcdrim', srgb('#3b3d3a'), 0.4)
btn = mat('btn', srgb('#151516'), 0.25, coat=0.5)
blue = mat('blue', srgb('#2c4fc8'), 0.25, coat=0.5)
hole = mat('hole', srgb('#050505'), 0.9)
white = mat('white', srgb('#f2f2f2'), 0.45)
teal = mat('teal', srgb('#3aa88c'), 0.45)
R, G, B = mat('r', srgb('#e0302a'), 0.3), mat('g', srgb('#2aa84a'), 0.3), mat('b', srgb('#2a5ad8'), 0.3)
grey = mat('grey', srgb('#9a9a9a'), 0.45)
T = 3.2
W2, Y0, Y1 = 10.5, -5.4, 5.6
body = prism('body', rrect(-W2, W2, Y0, Y1, 4.6, 4.6, 3.6, 3.6, steps=24), 0.0, T, blk, bevel=1.0, segs=8, angle=30)
# Glossy bezel: wide at the top, narrowing with rounded lower corners.
bz = [(-6.3, Y1 - 0.05), (6.3, Y1 - 0.05)]
for i in range(13):
    a = math.radians(i * 90 / 12); bz.append((6.3 - 0.0 * i, Y1 - 0.05))
bez = []
top, bot = Y1 - 0.8, -4.6
for x, y in [(6.4, top), (5.7, -1.6)]: bez.append((x, y))
for i in range(13):
    a = math.radians(i * 90 / 12); bez.append((3.6 + 1.6 * math.cos(a), -3.0 - 1.6 * math.sin(a)))
for i in range(13):
    a = math.radians(90 + i * 90 / 12); bez.append((-3.6 + 1.6 * math.cos(a), -3.0 - 1.6 * math.sin(a)))
bez += [(-5.7, -1.6), (-6.4, top)]
prism('bezel', bez, T - 0.4, T + 0.06, gloss, bevel=0.06, segs=3)
# Screen: grey LCD in a lighter frame.
prism('lcdframe', rrect(-3.7, 3.7, -3.3, 3.3, 0.35), T + 0.06, T + 0.075, lcdrim)
prism('lcd', rrect(-3.4, 3.4, -3.0, 3.0, 0.2), T + 0.075, T + 0.085, lcd)
# Left: D-pad in a round well; speaker grille below it.
cyl('dwell', 1.75, 0.1, (-8.0, 1.0, T + 0.0), hole, bevel=0.03, verts=64)
for ang_ in (0, 90):
    o = box(f'dpad{ang_}', (2.6, 0.95, 0.45), (-8.0, 1.0, T + 0.2), btn, bevel=0.15); o.rotation_euler = (0, 0, math.radians(ang_))
cyl('dcen', 0.5, 0.48, (-8.0, 1.0, T + 0.21), btn, bevel=0.15, verts=48)
for i in range(7):
    for j in range(5):
        if (i in (0, 6)) and (j in (0, 4)): continue
        cyl(f'spk{i}{j}', 0.12, 0.01, (-8.4 + i * 0.42, -2.0 - j * 0.42, T + 0.004), hole, bevel=0, verts=12)
# Right: START (blue) and buttons 1 and 2, with the printed bracket.
o = cyl('start', 0.6, 0.35, (7.1, 2.5, T + 0.1), blue, bevel=0.12, verts=48); o.scale = (1.0, 0.8, 1.0)
topdecal('START', 8.6, 2.5, T + 0.02, 0.45, white, kind='bold', width=1.4)
for n, (x, y) in enumerate(((7.4, -1.3), (9.0, 0.0))):
    cyl(f'b{n + 1}', 0.85, 0.45, (x, y, T + 0.15), btn, bevel=0.2, verts=64)
    topdecal(str(n + 1), x - 1.15 if n == 0 else x + 0.1, y + 1.05, T + 0.02, 0.4, grey, kind='bold')
# Bezel printing.
Z = T + 0.07
for k, m_ in enumerate((R, G, B)): cyl(f'dot{k}', 0.2, 0.01, (-5.6 + k * 0.55, 4.3, Z), m_, bevel=0, verts=24)
topdecal('GAME', -5.0, 3.55, Z, 0.55, white, kind='black', width=1.6)
topdecal('GEAR', -5.0, 2.85, Z, 0.55, white, kind='black', width=1.6)
topdecal('POWER', -5.0, 1.55, Z, 0.25, white, kind='bold', width=0.85)
cyl('led', 0.14, 0.02, (-5.0, 2.05, Z), mat('ledoff', srgb('#3a1010'), 0.3), bevel=0, verts=24)
topdecal('SEGA', 5.0, 3.6, Z, 0.7, white, kind='black', width=1.7)
for k, line in enumerate(('PORTABLE', 'VIDEO GAME', 'SYSTEM')):
    topdecal(line, 4.35, 2.85 - k * 0.48, Z, 0.36, teal, kind='regular', align='LEFT')
# Cartridge slot along the top edge (back).
box('slot', (7.0, 0.6, 1.2), (0.0, Y1 + 0.02, T / 2), hole, bevel=0.05)
finish(target=(0, 0, 1.6), default_out='gg.png')
