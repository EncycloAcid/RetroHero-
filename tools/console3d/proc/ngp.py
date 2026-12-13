# Neo Geo Pocket Color (SNK, 1999), carbon black. 13 x 8.7 x 3 cm, lying face up (+y = top edge, cartridge side).
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
carbon = checkmat('carbon', '#2a2c30', '#17181a', 9.0, rough=0.42, coat=0.2)
bez = mat('bez', srgb('#070708'), 0.25, coat=0.3)
lcd = mat('lcd', srgb('#5a5e5c'), 0.5)
btn = mat('btn', srgb('#111112'), 0.3, coat=0.4)
hole = mat('hole', srgb('#050505'), 0.9)
grey = mat('grey', srgb('#8c8c90'), 0.45)
white = mat('white', srgb('#e6e6e6'), 0.45)
orange = mat('orange', srgb('#e2551c'), 0.4)
T = 2.5
W2, Y0, Y1 = 6.5, -4.35, 4.35
prism('body', rrect(-W2, W2, Y0, Y1, 2.0, 2.0, 1.4, 1.4, steps=20), 0.0, T, carbon, bevel=0.55, segs=6, angle=30)
# Screen in its black bezel.
prism('bezel', rrect(-3.3, 3.5, -3.3, 3.75, 0.35), T - 0.2, T + 0.05, bez, bevel=0.04, segs=2)
prism('lcd', rrect(-2.85, 3.05, -2.45, 3.35, 0.1), T + 0.05, T + 0.06, lcd)
topdecal('NEOGEO', -0.05, -2.9, T + 0.055, 0.3, white, kind='regular', width=1.15)
topdecal('POCKET', 1.3, -2.9, T + 0.055, 0.3, orange, kind='regular', width=1.2)
# Joystick in its round well, power button and LED.
cyl('jwell', 1.25, 0.1, (-4.85, 1.85, T - 0.02), hole, bevel=0.03, verts=64)
cyl('jring', 1.0, 0.25, (-4.85, 1.85, T + 0.05), btn, bevel=0.08, verts=64)
cyl('jcap', 0.62, 0.45, (-4.85, 1.85, T + 0.2), btn, bevel=0.15, verts=64)
o = box('power', (0.9, 0.45, 0.2), (-5.1, 3.55, T + 0.05), btn, bevel=0.1)
cyl('led', 0.12, 0.03, (-4.15, 3.5, T + 0.01), mat('ledoff', srgb('#2a1010'), 0.3), bevel=0, verts=24)
# Speaker holes.
for i in range(-2, 3):
    for j in range(-2, 3):
        if abs(i) + abs(j) > 3: continue
        cyl(f'spk{i}{j}', 0.07, 0.01, (-5.0 + i * 0.25, -0.35 + j * 0.25, T + 0.004), hole, bevel=0, verts=10)
# A, B and OPTION.
for n, (x, y) in (('A', (4.15, -0.75)), ('B', (5.55, -0.25))):
    cyl('b' + n, 0.62, 0.4, (x, y, T + 0.12), btn, bevel=0.17, verts=64)
    topdecal(n, x - 0.05, y + 0.95, T + 0.005, 0.3, grey, kind='bold')
cyl('opt', 0.33, 0.3, (5.6, 1.85, T + 0.08), btn, bevel=0.1, verts=48)
topdecal('OPTION', 4.9, 2.55, T + 0.005, 0.22, grey, kind='bold', width=0.95)
# SNK embossed under the screen; cartridge slot on the top edge.
topdecal('SNK', -1.2, -3.85, T + 0.004, 0.45, mat('emb', srgb('#3a3c40'), 0.35), kind='black', width=1.3)
box('slot', (5.0, 0.5, 0.9), (0.4, Y1 + 0.02, T / 2), hole, bevel=0.05)
finish(target=(0, 0, 1.4), default_out='ngp.png')
