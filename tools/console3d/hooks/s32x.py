# Builds a Sega 32X sitting in the cartridge slot of the Genesis Model 2 model, in world cm, front = -y.
# Run with GLTF=genesis_2 UNIT=0.0448 HIDE="Cap 1,Cap 2". The slot is at about (0, 3.2), top of case z 3.84.
import sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(os.environ['PYHOOK'])), '..', 'proc'))
import bmesh as _bm
exec(open(os.path.join(os.path.dirname(os.path.abspath(os.environ['PYHOOK'])), '..', 'proc', 'pk.py')).read().split('sc = reset()')[1].split('def finish')[0])
SX, SY = 0.0, 3.2
blk = mat('x_blk', srgb('#141416'), 0.34, coat=0.25)
blk2 = mat('x_blk2', srgb('#0c0c0d'), 0.55)
hole = mat('x_hole', srgb('#040404'), 0.9)
white = mat('x_white', srgb('#f0f0f0'), 0.4)
red = mat('x_red', srgb('#d8202a'), 0.4)
silver = mat('x_silver', srgb('#b8b9bc'), 0.3, metal=0.7)
# Stem down into the slot.
prism('x_stem', rrect(SX - 5.6, SX + 5.6, SY - 1.0, SY + 1.0, 0.4), 2.9, 6.4, blk2, bevel=0.15)
# Cap: lofted so its underside sweeps in to the stem (the mushroom).
N = 96
def sec(z, x, y0, y1, r): return (z, resample(rrect(SX - x, SX + x, y0, y1, r), N))
cap = loft('x_cap', [sec(5.0, 6.2, SY - 1.6, SY + 1.8, 1.0), sec(5.5, 9.2, SY - 5.4, SY + 4.0, 2.8), sec(6.1, 10.4, SY - 6.4, SY + 4.6, 3.4),
                     sec(7.9, 10.5, SY - 6.5, SY + 4.7, 3.4), sec(8.4, 10.0, SY - 6.0, SY + 4.3, 3.0), sec(8.6, 9.3, SY - 5.4, SY + 3.9, 2.6)], blk, bevel=0.12)
# Raised centre ridge on the top, sloping down at the front, with the cartridge slot at the back.
ridge = loft('x_ridge', [(8.5, resample(rrect(SX - 6.4, SX + 6.4, SY - 5.2, SY + 3.8, 1.6, 1.6, 0.8, 0.8), N)),
                         (9.05, resample(rrect(SX - 6.0, SX + 6.0, SY - 3.6, SY + 3.6, 1.2, 1.2, 0.6, 0.6), N)),
                         (9.2, resample(rrect(SX - 5.8, SX + 5.8, SY - 3.3, SY + 3.45, 1.0, 1.0, 0.5, 0.5), N))], blk, bevel=0.1)
cut(ridge, box('x_c_slot', (10.4, 1.1, 2.0), (SX, SY + 2.35, 10.0), blk, bevel=0))
box('x_slot_in', (10.4, 1.1, 0.1), (SX, SY + 2.35, 8.7), hole, bevel=0)
# Vent slats at the back of the right flank.
for i in range(7):
    box(f'x_vent{i}', (0.5, 0.14, 1.1), (SX + 8.6 - i * 0.0, SY + 4.6, 7.0), hole, bevel=0.03, segs=1) if False else None
# Logo plate at the front of the ridge: SEGA over a big 32X with a red X.
prism('x_plate', rrect(SX - 3.0, SX + 3.0, SY - 2.9, SY + 0.9, 1.2), 9.2, 9.215, blk2)
topdecal('GENESIS', SX + 0.3, SY + 0.05, 9.225, 0.4, white, kind='wide', width=2.6, spacing=1.3)
topdecal('32X', SX, SY - 1.4, 9.225, 1.4, white, kind='wide', width=3.6)
for o in [o for o in bpy.data.objects if o.name.startswith('x_') or o.type == 'FONT']:
    o.parent = None
exec(open(os.path.join(os.path.dirname(os.path.abspath(os.environ['PYHOOK'])), 'fix_ior.py')).read())
