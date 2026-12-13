# Atari 7800 ProSystem (1986). About 32 x 24 x 6 cm. Built from photos; no downloadable model exists.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
W, D, H = 32.0, 23.5, 5.8
X0, X1, FY, BY = -W/2, W/2, -D/2, D/2
blk = mat('blk', srgb('#2a2a2c'), 0.55, coat=0.05)
hole = mat('hole', srgb('#060606'), 0.9)
silver = mat('silver', srgb('#d2d3d2'), 0.32, metal=0.55)
ink = mat('ink', srgb('#3a3a3c'), 0.5)
white = mat('wht', srgb('#e6e6e6'), 0.5)
btn = mat('btn', srgb('#202022'), 0.4, coat=0.2)
LIP = 3.4      # front slope depth
ZF = 3.4
body = xprism('body', [(FY, 0.3), (BY, 0.3), (BY, H), (FY + LIP, H), (FY, ZF)], X0, X1, blk, bevel=0.45, segs=5)
prism('foot', rrect(X0 + 0.6, X1 - 0.6, FY + 0.6, BY - 0.6, 0.8), 0.0, 0.35, hole, bevel=0.1)
# Silver band across the top with the rainbow line along its front edge.
B0, B1 = -3.4, 3.0
band = prism('band', [(X0 + 0.25, B0), (X1 - 0.25, B0), (X1 - 0.25, B1), (X0 + 0.25, B1)], H - 0.02, H + 0.02, silver)
rb = gradmat('rainbow', ['#f08a10', '#ea5a14', '#e0301c', '#c02a60', '#7a3aa8', '#3a5ed0', '#2a90d0', '#30b8b0'], X0, X1, rough=0.35)
prism('rainbow', [(X0 + 0.25, B0 + 0.05), (X1 - 0.25, B0 + 0.05), (X1 - 0.25, B0 + 0.22), (X0 + 0.25, B0 + 0.22)], H + 0.02, H + 0.026, rb)
# Cartridge slot through the band.
cut(body, box('c_slot', (8.6, 4.2, 3.0), (0.6, 0.8, H), blk, bevel=0))
cut(band, box('c_slot2', (8.6, 4.2, 3.0), (0.6, 0.8, H), blk, bevel=0))
box('slot_in', (8.6, 4.2, 0.1), (0.6, 0.8, H - 2.4), hole, bevel=0)
box('slot_door', (8.2, 3.6, 0.08), (0.6, 0.6, H - 1.2), hole, bevel=0.02)
# Rear vents.
for i in range(42):
    box(f'vent{i}', (0.22, 1.1, 0.1), (X0 + 2.2 + i * 0.67, BY - 1.25, H - 0.03), hole, bevel=0.03, segs=2)
# Band printing.
topdecal('ATARI', X0 + 3.6, 0.6, H + 0.03, 1.0, ink, kind='bold', width=3.6)
topdecal('7800 PROSYSTEM', X0 + 5.4, -1.3, H + 0.03, 0.9, ink, kind='regular', width=6.8, spacing=1.05)
# Fuji mark (three strokes) before ATARI.
for i, dx in enumerate((-0.32, 0, 0.32)):
    o = box(f'fuji{i}', (0.13, 0.95, 0.01), (X0 + 1.2 + dx, 0.6, H + 0.03), ink, bevel=0)
    o.rotation_euler = (0, 0, math.radians(-14 * (i - 1)))
# Front slope buttons: power and pause at the left, select and reset at the right.
ang = math.degrees(math.atan2(H - ZF, LIP))
def on_slope(y): return ZF + (y - FY) * (H - ZF) / LIP
yb = FY + 1.5
for name, x in (('POWER', X0 + 2.2), ('PAUSE', X0 + 5.2), ('SELECT', X1 - 8.6), ('RESET', X1 - 5.4)):
    o = box('b_' + name, (2.4, 0.9, 0.18), (x, yb, on_slope(yb) + 0.06), btn, bevel=0.06); o.rotation_euler = (math.radians(ang), 0, 0)
    slopedecal(name if name != 'POWER' else '•', x, yb - 0.05, on_slope(yb) + 0.16, 0.36, white, ang, kind='bold', width=None)
finish(target=(0, 0, 2.6), default_out='atari7800.png')
