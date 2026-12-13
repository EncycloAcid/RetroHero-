# Neo Geo AES (SNK, 1990). 32.5 x 23.7 x 6 cm, black. Built from photos; no downloadable model exists.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
W, D = 32.5, 23.7
X0, X1, FY, BY = -W/2, W/2, -D/2, D/2
blk = mat('blk', srgb('#232326'), 0.5, coat=0.08)
blk2 = mat('blk2', srgb('#161618'), 0.62)
gloss = mat('gloss', srgb('#121214'), 0.25, coat=0.3)
hole = mat('hole', srgb('#050505'), 0.9)
gold = mat('gold', srgb('#C9A44E'), 0.35, metal=0.7)
ink = mat('ink', srgb('#bdbdbd'), 0.5)
metal = mat('metal', srgb('#a0a2a6'), 0.3, metal=0.9)
ZF, SLOT_Y, ZS = 3.3, 3.2, 5.0          # front height, slot line, height at the slot
ang = math.degrees(math.atan2(ZS - ZF, SLOT_Y - FY))
# Body: sloped front deck rising to the slot, then the flat rear block.
body = xprism('body', [(FY, 0), (BY, 0), (BY, 5.6), (SLOT_Y + 1.2, 5.6), (SLOT_Y, ZS), (FY, ZF)], X0, X1, blk, bevel=0.35, segs=5)
# Rear hood: the raised arch around the cartridge slot.
hood = prism('hood', rrect(-12.8, 12.8, SLOT_Y - 1.6, BY - 3.2, 3.2, 3.2, 1.6, 1.6), 5.0, 6.15, blk2, bevel=0.55, segs=6)
cut(hood, box('c_slotcut', (19.4, 1.7, 3.0), (0, SLOT_Y + 0.5, 6.2), blk, bevel=0))
box('slot_in', (19.4, 1.7, 0.1), (0, SLOT_Y + 0.5, 5.15), hole, bevel=0)
# Vents on the rear block, right.
for i in range(8):
    box(f'vent{i}', (0.32, 1.9, 0.1), (2.0 + i * 1.2, BY - 1.6, 5.62), hole, bevel=0.0)
# Front deck seams: the panel line across, and the memory card section at the right.
tilt = (math.radians(-ang), 0, 0)
def on_slope(y): return ZF + (y - FY) * math.tan(math.radians(ang))
for x in (-11.0, 12.2):
    o = box(f'seam{x}', (0.06, SLOT_Y - FY - 0.6, 0.05), (x, (FY + SLOT_Y) / 2 + 0.3, on_slope((FY + SLOT_Y) / 2 + 0.3) + 0.01), hole, bevel=0); o.rotation_euler = (math.radians(ang), 0, 0)
# Power knob at the left, on the deck.
yk = -4.5
cyl('knob_base', 1.65, 0.12, (-13.6, yk, on_slope(yk) + 0.02), blk2, rot=(math.radians(ang), 0, 0), bevel=0.04, verts=64)
cyl('knob', 1.15, 0.45, (-13.6, yk, on_slope(yk) + 0.22), gloss, rot=(math.radians(ang), 0, 0), bevel=0.15, verts=64)
# Logo and lines.
ly = -3.4
slopedecal('NEO·GEO', -1.0, ly, on_slope(ly) + 0.012, 1.4, gold, ang, kind='slab', width=6.8, spacing=1.05)
slopedecal('MAX 330 MEGA', 0.2, ly - 1.0, on_slope(ly - 1.0) + 0.012, 0.42, ink, ang, kind='bold', width=2.7)
slopedecal('PRO-GEAR SPEC', 0.2, ly - 1.55, on_slope(ly - 1.55) + 0.012, 0.42, ink, ang, kind='regular', width=3.0)
slopedecal('ADVANCED  ENTERTAINMENT  SYSTEM', -0.9, ly - 2.1, on_slope(ly - 2.1) + 0.012, 0.42, ink, ang, kind='regular', width=8.4)
slopedecal('MEMORY CARD IN', 14.3, FY + 2.0, on_slope(FY + 2.0) + 0.012, 0.34, ink, ang, kind='bold', width=3.0)
topdecal('SNK', -13.7, BY - 1.3, 5.6 + 0.01, 0.8, ink, kind='black', width=2.2)
# Front face: two controller ports, memory card slot, headphone jack, volume slider.
for i, x in enumerate((-12.0, 3.8)):
    box(f'port{i}', (2.6, 0.25, 1.1), (x, FY - 0.08, 1.55), blk2, bevel=0.1)
    box(f'porti{i}', (2.1, 0.3, 0.65), (x, FY - 0.12, 1.55), hole, bevel=0.06)
box('mc_slot', (4.6, 0.2, 0.3), (13.4, FY - 0.06, 1.0), hole, bevel=0.03)
cyl('phone', 0.3, 0.2, (-6.8, FY - 0.06, 1.6), hole, rot=(math.radians(90), 0, 0), bevel=0)
box('vol', (2.2, 0.2, 0.25), (-3.0, FY - 0.05, 1.2), hole, bevel=0.03)
box('vol_k', (0.5, 0.35, 0.22), (-3.4, FY - 0.12, 1.2), metal, bevel=0.04)
finish(target=(0, 0, 2.5), default_out='neogeo.png')
