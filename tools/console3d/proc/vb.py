# Nintendo Virtual Boy (1995) on its stand. Visor about 21.5 x 11 x 9 cm; the logo face is -y, eyepieces +y.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
red = mat('red', srgb('#c3121b'), 0.3, coat=0.35)
blk = mat('blk', srgb('#18181a'), 0.45, coat=0.1)
rub = mat('rub', srgb('#0e0e0f'), 0.8)
grey = mat('grey', srgb('#8d8e92'), 0.45)
dgrey = mat('dgrey', srgb('#5b5c60'), 0.45)
ink = mat('ink', srgb('#101012'), 0.5)
metal = mat('metal', srgb('#2a2a2c'), 0.35, metal=0.6)
N = 128
VZ = 12.5   # underside of the visor
def sec(z, x, y0, y1, r): return (VZ + z, resample(rrect(-x, x, y0, y1, r), N))
# Black chassis under the red shell, with a dip at the front middle.
prism('chassis', rrect(-10.2, 10.2, -4.2, 5.2, 2.2), VZ + 0.0, VZ + 2.3, blk, bevel=0.35, segs=4)
# Red shell.
shell = loft('shell', [sec(2.0, 10.7, -4.75, 4.4, 2.6), sec(4.2, 10.75, -4.8, 4.45, 2.6), sec(6.6, 10.75, -4.45, 4.45, 2.6), sec(7.7, 10.4, -4.35, 4.2, 2.3),
                       sec(8.25, 9.7, -3.7, 3.9, 1.9), sec(8.4, 9.0, -3.2, 3.5, 1.6)], red)
# Front chin: the black chassis rises into the red in a shallow V at the middle.
chin = []
for x, z in ((-5.0, 2.0), (0.0, 3.3), (5.0, 2.0)): chin.append((x, z))
o = prism('chin', [(-5.0, 1.9), (5.0, 1.9), (0.0, 3.3)], -4.82, -4.55, blk, bevel=0.05)
o.data.transform(__import__('mathutils').Matrix(((1, 0, 0, 0), (0, 0, 1, 0), (0, 1, 0, 0), (0, 0, 0, 1)))); o.location.z = VZ
# Top: grey handle hump with the darker focus slider.
loft('ridge', [sec(8.2, 4.0, -4.5, 4.2, 1.4), sec(8.85, 3.6, -4.1, 3.9, 1.2), sec(9.05, 3.2, -3.7, 3.6, 1.0)], red)
prism('hump', rrect(-2.6, 2.6, -1.6, 3.4, 0.9), VZ + 8.9, VZ + 9.5, grey, bevel=0.25, segs=4)
prism('hump2', rrect(-1.5, 1.5, -0.8, 2.6, 0.5), VZ + 9.45, VZ + 9.62, dgrey, bevel=0.1, segs=3)
for i in range(5):
    box(f'grip{i}', (2.4, 0.12, 0.06), (0, -0.4 + i * 0.6, VZ + 9.64), grey, bevel=0)
# Black rear housing behind the red shell, full width, and the rubber eyeshade.
prism('rear', rrect(-10.35, 10.35, 3.6, 7.2, 0.6, 0.6, 2.4, 2.4), VZ + 0.6, VZ + 8.0, blk, bevel=0.7, segs=5)
hood = prism('hood', rrect(-8.0, 8.0, 7.0, 8.4, 1.2), VZ + 2.0, VZ + 6.8, rub, bevel=0.4, segs=4)
cut(hood, cyl('c_nose', 1.6, 3.0, (0, 7.7, VZ + 2.0), rub, rot=(math.radians(90), 0, 0), bevel=0, verts=48))
# Grey Nintendo badges on the sides of the rear housing.
for sx in (-1, 1):
    o = cyl(f'badge{sx}', 1.0, 0.14, (sx * 10.36, 4.5, VZ + 4.4), grey, rot=(0, math.radians(90), 0), bevel=0.06, verts=48); o.scale = (0.5, 1.5, 1.0)
lg = frontdecal('VIRTUAL BOY', -5.6, -4.625, VZ + 5.6, 1.2, ink, kind='black', width=6.2); lg.scale = (lg.scale.x, lg.scale.y * 1.35, lg.scale.z); lg.rotation_euler.x = math.radians(81.7)
# Under-visor mount and stand: column, clamp with knob, hub, three legs with feet.
box('mount', (4.0, 3.0, 1.4), (0, 0.8, VZ - 0.6), blk, bevel=0.2)
cyl('column', 0.85, 6.2, (0, 0.8, VZ - 4.3), metal, bevel=0.05)
box('clamp', (2.4, 2.4, 1.8), (0, 0.8, VZ - 2.6), blk, bevel=0.3)
cyl('knob', 0.9, 0.8, (1.6, 0.8, VZ - 2.6), blk, rot=(0, math.radians(90), 0), bevel=0.15, verts=8)
o = cyl('hub', 1.6, 1.6, (0, 0.8, VZ - 8.0), blk, bevel=0.3, verts=48); o.scale = (1.0, 0.75, 1.0)
for i, (fx, fy) in enumerate(((-7.5, -5.5), (7.5, -5.5), (0.0, 9.0))):
    tube(f'leg{i}', [(0, 0.8, VZ - 8.0), (fx, fy, 0.35)], 0.32, metal)
    cyl(f'foot{i}', 0.65, 0.35, (fx, fy, 0.18), rub, bevel=0.1, verts=32)
finish(target=(0, 0, 9.0), default_out='vb.png')
