# PC Engine (NEC/Hudson, 1987), white. 14 x 14 x 3.8 cm. Built from photos; no downloadable model exists.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
W, H = 14.0, 3.7
white = mat('white', srgb('#ECECE6'), 0.42, coat=0.12)
seam = mat('seam', srgb('#9a9a94'), 0.6)
dark = mat('dark', srgb('#121212'), 0.7)
pcb = mat('pcb', srgb('#2f7a3a'), 0.5)
gold = mat('gold', srgb('#c9a24a'), 0.3, metal=0.8)
green = mat('green', srgb('#1fa64a'), 0.35, coat=0.2)
orange = mat('orange', srgb('#E5502A'), 0.4)
metal = mat('metal', srgb('#9b9ea3'), 0.3, metal=0.9)
ZS = 1.35
lower = prism('lower', rrect(-W/2, W/2, -W/2, W/2, 0.45), 0.0, ZS, white, bevel=0.2)
upper = prism('upper', rrect(-W/2 + 0.03, W/2 - 0.03, -W/2 + 0.03, W/2 - 0.03, 0.45), ZS + 0.04, H, white, bevel=0.55, segs=6)
prism('seamband', rrect(-W/2 + 0.12, W/2 - 0.12, -W/2 + 0.12, W/2 - 0.12, 0.4), ZS - 0.02, ZS + 0.06, seam)
# Card channel down the front middle, with the round thumb scoop, and the slot at its back.
CX = 3.25
ch = box('c_channel', (2 * CX, 9.0, 2.0), (0, -W/2 - 4.5 + 8.0, H - 0.6 + 1.0), white, bevel=0); cut(upper, ch)
sc_ = cyl('c_scoop', 2.25, 2.0, (0, -4.6, H - 1.15 + 1.0), white, bevel=0, verts=64); cut(upper, sc_)
# The HuCard slides flat along the channel floor into a slit in the channel's back wall (y 1.0).
sl = box('c_slot', (6.0, 1.4, 0.36), (0, 1.0 + 0.6, H - 0.6 + 0.17), white, bevel=0); cut(upper, sl)
box('slot_in', (6.0, 0.05, 0.36), (0, 2.25, H - 0.6 + 0.17), dark, bevel=0)
box('slot_floor', (6.0, 1.3, 0.02), (0, 1.6, H - 0.6 + 0.01), dark, bevel=0)
# Vent grilles: one left of the channel, one at the front right.
for i in range(5):
    cut(upper, box(f'c_vl{i}', (2.4, 0.13, 1.0), (-5.1, 0.9 - i * 0.36, H), white, bevel=0))
    cut(upper, box(f'c_vr{i}', (2.4, 0.13, 1.0), (5.1, -1.6 - i * 0.36, H), white, bevel=0))
for sx in (-1, 1): cut(upper, box(f'c_side{sx}', (0.1, 9.4, 1.0), (sx * (CX + 0.55), -2.3, H + 0.42), white, bevel=0))
upper.modifiers.move(upper.modifiers.find('bevel'), len(upper.modifiers) - 1) if 'bevel' in upper.modifiers else None
# Logo: "PC Engine" in orange inside a thin orange oval, at the back.
lg = topdecal('PC', -1.25, 4.3, H + 0.009, 1.15, orange, kind='black', width=1.9); lg.data.shear = 0.25
lg2 = topdecal('Engine', 0.45, 3.3, H + 0.009, 1.0, orange, kind='black', width=4.2); lg2.data.shear = 0.25
ring = cyl('oval_o', 1.0, 0.004, (0, 3.75, H + 0.001), orange, bevel=0, verts=96); ring.scale = (3.3, 1.05, 1)
ring_i = cyl('oval_i', 1.0, 0.006, (0, 3.75, H + 0.0015), white, bevel=0, verts=96); ring_i.scale = (3.15, 0.93, 1)
# Front: green power slider in its slot at the left; controller port right of the middle.
box('pw_slot', (1.25, 0.12, 0.85), (-5.6, -W/2 - 0.01, 0.95), dark, bevel=0.05)
box('pw_knob', (0.75, 0.35, 0.75), (-5.75, -W/2 - 0.12, 0.95), green, bevel=0.08)
cyl('port', 0.55, 0.12, (1.1, -W/2 - 0.02, 0.72), dark, rot=(math.radians(90), 0, 0), bevel=0.04, verts=48)
cyl('port_ring', 0.65, 0.06, (1.1, -W/2 + 0.01, 0.72), seam, rot=(math.radians(90), 0, 0), bevel=0.02, verts=48)
# Right side: AV jack.
cyl('av', 0.42, 0.1, (W/2 + 0.02, 4.4, 2.1), metal, rot=(0, math.radians(90), 0), bevel=0.03)
cyl('av_in', 0.22, 0.12, (W/2 + 0.04, 4.4, 2.1), dark, rot=(0, math.radians(90), 0), bevel=0.0)
finish(target=(0, 0, 1.8), default_out='pce.png')
