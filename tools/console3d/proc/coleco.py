# ColecoVision (Coleco, 1982). About 36 x 21 x 6.5 cm. Built from photos; no downloadable model exists.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
W, D, H = 36.0, 21.0, 5.6
X0, X1, FY, BY = -W/2, W/2, -D/2, D/2
blk = mat('blk', srgb('#0f0f10'), 0.32, coat=0.3)
matte = mat('matte', srgb('#1a1a1b'), 0.85)
hole = mat('hole', srgb('#060606'), 0.9)
silver = mat('silver', srgb('#cfd0d0'), 0.3, metal=0.6)
ink = mat('ink', srgb('#222224'), 0.5)
white = mat('wht', srgb('#ededed'), 0.45)
key = mat('key', srgb('#151515'), 0.3, coat=0.3)
body = prism('body', rrect(X0, X1, FY, BY, 0.5), 0.0, H, blk, bevel=0.35, segs=5)
# Controller bay at the back left.
BX0, BX1, BY0 = X0 + 1.0, -0.8, -3.6
cut(body, box('c_bay', (BX1 - BX0, BY - 1.0 - BY0, 4.0), ((BX0 + BX1) / 2, (BY0 + BY - 1.0) / 2, H + 0.5), blk, bevel=0))
box('bay_floor', (BX1 - BX0, BY - 1.0 - BY0, 0.1), ((BX0 + BX1) / 2, (BY0 + BY - 1.0) / 2, H - 1.45), matte, bevel=0)
grille('bayv', BX0 + 0.5, BX0 + 4.5, BY0 + 0.4, BY - 1.6, H - 1.4, 9, hole, along='x')
# Right lid panel (textured) and its rear grille.
prism('lid', rrect(1.0, X1 - 1.0, BY0, BY - 1.0, 0.4), H - 0.05, H + 0.12, matte, bevel=0.06)
grille('rv', 1.6, X1 - 1.6, BY - 3.9, BY - 1.5, H + 0.13, 8, hole, along='x', slot=0.18)
# Front left grille.
grille('fv', X0 + 1.2, -6.5, FY + 3.0, BY0 - 0.6, H + 0.002, 7, hole, along='x', slot=0.2)
# Cartridge label plate with the slot.
prism('cplate', rrect(0.0, 10.8, FY + 1.6, BY0 - 0.5, 0.15), H - 0.02, H + 0.04, silver, bevel=0.02)
box('cslot', (6.6, 0.9, 0.06), (5.6, BY0 - 1.5, H + 0.05), hole, bevel=0.02)
topdecal('INSERT CARTRIDGE HERE', 6.3, FY + 3.0, H + 0.045, 0.32, ink, kind='bold', width=4.4)
topdecal('ON', 1.1, FY + 4.6, H + 0.045, 0.32, ink, kind='bold', width=0.55)
topdecal('OFF', 1.15, FY + 2.0, H + 0.045, 0.32, ink, kind='bold', width=0.7)
topdecal('RESET', 9.8, FY + 2.0, H + 0.045, 0.3, ink, kind='bold', width=1.0)
box('power', (1.0, 1.6, 0.5), (-1.3, FY + 3.4, H + 0.15), key, bevel=0.1)
box('reset', (1.3, 1.0, 0.35), (13.4, FY + 2.6, H + 0.1), key, bevel=0.12)
# Front face: silver band with the rainbow name, expansion door at the right.
prism('fband', [(X0 + 0.35, FY - 0.03), (X1 - 0.35, FY - 0.03), (X1 - 0.35, FY + 0.05), (X0 + 0.35, FY + 0.05)], 3.0, 4.5, silver)
cols = ['#e83a2a', '#f08a1c', '#f2c81c', '#3ab04a', '#2a9ad8', '#3a5ad0', '#8a3ab0', '#e83a2a', '#f08a1c', '#f2c81c', '#3ab04a', '#2a9ad8']
x = X0 + 1.2
for ch, c in zip('COLECOVISION', cols):
    o = frontdecal(ch, x, FY - 0.05, 3.42, 1.3, mat('rb' + ch + c, srgb(c), 0.4), kind='wide', align='LEFT')
    bpy.context.view_layer.update(); x += o.dimensions.x + 0.06
frontdecal('VIDEO GAME SYSTEM', x + 3.4, FY - 0.05, 3.25, 0.45, ink, kind='slab', width=5.0)
box('xdoor', (10.0, 1.4, 2.9), (9.6, FY - 0.5, 1.45), blk, bevel=0.2)
box('xdoor_l', (9.0, 0.06, 0.5), (9.6, FY - 1.22, 1.7), hole, bevel=0.02)
frontdecal('EXPANSION MODULE INTERFACE', 9.6, FY - 0.06, 4.1, 0.3, ink, kind='slab', width=4.6)
prism('logotag', rrect(14.2, 16.6, FY - 0.08, FY - 0.04, 0.05), 2.8, 3.4, hole)
# Controller in the bay: keypad toward the front, joystick at the back, coiled cord to the back corner.
CZ = H - 1.4
cx0, cx1, cy0, cy1 = -11.2, -4.0, BY0 + 0.6, BY - 1.8
prism('ctrl', rrect(cx0, cx1, cy0, cy1, 0.5), CZ, CZ + 1.9, blk, bevel=0.3)
for r in range(4):
    for c in range(3):
        k = 1 + r * 3 + c; lab = {10: '*', 11: '0', 12: '#'}.get(k, str(k))
        kx, ky = cx0 + 1.7 + c * 1.95, cy0 + 1.0 + (3 - r) * 1.35
        box(f'k{r}{c}', (1.5, 1.0, 0.35), (kx, ky, CZ + 2.0), key, bevel=0.12)
        topdecal(lab, kx, ky, CZ + 2.18, 0.62, white, kind='bold')
jy = cy1 - 2.6; jx = (cx0 + cx1) / 2
cyl('jbase', 1.6, 0.3, (jx, jy, CZ + 2.0), key, bevel=0.1, verts=48)
cyl('jstick', 0.32, 1.3, (jx, jy, CZ + 2.65), key, bevel=0.05)
cyl('jknob', 1.0, 0.45, (jx, jy, CZ + 3.4), key, bevel=0.15, verts=48)
cyl('jtop', 0.85, 0.05, (jx, jy, CZ + 3.63), white, bevel=0.02, verts=48)
pts = []
sx, sy, ex, ey = cx0 + 0.6, cy1 - 0.3, BX0 + 0.6, BY - 1.6
for i in range(400):
    t = i / 399; a = t * 2 * math.pi * 22
    px, py = sx + (ex - sx) * t, sy + (ey - sy) * t + 2.0 * math.sin(math.pi * t)
    pts.append((px + 0.45 * math.cos(a) * 0.3, py + 0.45 * math.sin(a), CZ + 0.6 + 0.45 * math.cos(a)))
tube('cord', pts, 0.11, key)
finish(target=(0, 0, 2.8), default_out='coleco.png')
