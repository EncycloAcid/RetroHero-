# PlayStation 2 SCPH-3000x "fat", measured from Evan-Amos photos (horizontal FL, vertical set).
import os, sys, math; sys.path.insert(0, '.')
from kit import *
sc = reset()
W, D, H = 30.1, 18.2, 7.8
fy = -D / 2
ZB = 2.72                       # top of the recessed base; fins above
shell = mat('shell', srgb('#242529'), 0.6)
finedge = mat('finedge', srgb('#26272C'), 0.38, coat=0.2)
groove = mat('groove', srgb('#060607'), 0.9)
base_m = mat('base', srgb('#18191C'), 0.55)
blue = mat('blue', srgb('#2457C8'), 0.4)
slotm = mat('slotm', srgb('#0B0B0D'), 0.7)
grey = mat('grey', srgb('#8A8D96'), 0.5)
cyan = mat('cyan', srgb('#3FC3C8'), 0.4, emit=(0.25, 0.8, 0.82), emit_strength=1.5)
bluei = mat('bluei', srgb('#3C78E8'), 0.4, emit=(0.25, 0.47, 0.95), emit_strength=1.5)
# Base: set back ~1 cm at front and back, 1 cm left, 1.7 cm right.
BX0, BX1 = -14.4, 12.6
ZL = -0.9                      # the base reaches lower than the fin stack suggests (photo fit)
bz = lambda z: ZL + z * (ZB - ZL) / ZB
box('base', (BX1 - BX0, D - 1.8, ZB + 0.1 - ZL), ((BX0 + BX1) / 2, 0, (ZB + 0.1 + ZL) / 2), base_m, bevel=0.1)
# Six fin layers 0.75 cm, separated by deep grooves that run all the way round.
LH, G = (H - ZB) / 6, 0.13
layers = []
for i in range(6):
    z0 = ZB + i * LH
    t = LH - (G if i < 5 else 0)
    zc = z0 + (G if i < 5 else 0) + t / 2 if i < 5 else z0 + t / 2
    z0b = ZB + i * LH + (G if i > 0 else 0)
    th = LH - (G if i > 0 else 0)
    o = box(f'fin{i}', (W, D, th), (0, 0, z0b + th / 2), finedge if i < 5 else shell, bevel=0.09 if i < 5 else 0.12)
    layers.append((z0b, z0b + th))
# Groove cores (dark, recessed 0.8 cm) fill the gaps.
for i in range(1, 6):
    z = ZB + i * LH + G / 2
    box(f'core{i}', (W - 1.6, D - 1.6, G + 0.02), (0, 0, z), groove, bevel=0)
box('core0', (W - 1.6, D - 1.6, 0.2), (0, 0, ZB + 0.05), groove, bevel=0)
def zc(i): a, b = layers[5 - i]; return (a + b) / 2       # layer centre, counted from the top (0 = top slab)
FY = fy - 0.01
# Memory card slots (stepping down to the right) and the controller ports under them.
for n, (x0, x1) in enumerate([(-12.1, -8.6), (-6.65, -3.1)]):
    cx = (x0 + x1) / 2
    box(f'mc{n}', (x1 - x0, 0.1, 0.3), (cx, FY - 0.03, 6.1), slotm, bevel=0.03)
    box(f'mcrim{n}', (x1 - x0 + 0.15, 0.05, 0.42), (cx, FY, 6.1), mat('rim', srgb('#3A3B42'), 0.4), bevel=0.02)
    label(str(n + 1), (cx - 0.15, FY - 0.03, 6.38), 0.32, grey, kind='regular')
    t = label('MEMORY CARD', (cx, FY - 0.03, 5.62), 0.24, grey, kind='regular', spacing=1.1); fit_width(t, 2.1)
for n, gx in enumerate([(-12.55, -11.3, -10.05), (-7.6, -6.35, -5.1)]):
    for g, g0 in enumerate(gx):
        plate(f'port{n}{g}', outline(1.05, 0.5, (0.24,) * 4), 0.1, (g0 + 0.525, FY - 0.12, 4.08), slotm, bevel=0.03, segs=2)
        for p in range(3):
            cyl(f'pin{n}{g}{p}', 0.075, 0.04, (g0 + 0.2 + p * 0.325, FY - 0.13, 4.08), mat('pin', srgb('#4A4B52'), 0.4), rot=(math.radians(90), 0, 0), bevel=0)
t = label('MAGICGATE', (-7.95, FY - 0.03, 6.42), 0.2, grey, kind='bold', spacing=1.1); fit_width(t, 1.35)
# Disc tray: seams through the lower fins, and the PlayStation mark under it.
TX0, TX1 = -2.0, 12.1
for x in (TX0, TX1):
    box(f'tseam{x}', (0.06, 0.05, LH * 3.0), (x, FY - 0.02, ZB + LH * 1.5), groove, bevel=0)
box('tray_gap', (TX1 - TX0, 0.05, 0.05), ((TX0 + TX1) / 2, FY - 0.02, zc(2) - LH / 2 + 0.02), groove, bevel=0)
# Right end column: vertical seam, RESET (power), eject, SONY.
box('rseam', (0.06, 0.05, H - ZB), (12.45, FY - 0.02, ZB + (H - ZB) / 2), groove, bevel=0)
box('reset', (0.95, 0.12, 1.0), (13.5, FY - 0.04, 7.25), mat('btnf', srgb('#232428'), 0.3, coat=0.4), bevel=0.05)
ring = cyl('pw_ring', 0.2, 0.03, (13.5, FY - 0.11, 7.45), cyan, rot=(math.radians(90), 0, 0), bevel=0)
cut(ring, cyl('pw_hole', 0.15, 0.2, (13.5, FY - 0.11, 7.45), cyan, rot=(math.radians(90), 0, 0), bevel=0))
cut(ring, box('pw_gap', (0.16, 0.2, 0.2), (13.5, FY - 0.11, 7.62), cyan, bevel=0))
box('pw_bar', (0.045, 0.03, 0.24), (13.5, FY - 0.115, 7.55), cyan, bevel=0)
t = label('RESET', (13.5, FY - 0.11, 6.98), 0.2, cyan, kind='regular'); fit_width(t, 0.62)
box('eject', (0.95, 0.12, 1.0), (13.5, FY - 0.04, 4.1), mat('btnf', srgb('#232428'), 0.3), bevel=0.05)
plate('ej_tri', [(-0.2, 0), (0.2, 0), (0, 0.22)], 0.03, (13.4, FY - 0.13, 4.1), bluei, bevel=0)
box('ej_bar', (0.4, 0.03, 0.07), (13.4, FY - 0.115, 4.0), bluei, bevel=0)
# Base front: blue USB / i.LINK block and the long vent grille.
BFY = fy + 0.9 - 0.01
box('usbblk', (3.6, 0.1, 2.7 * (ZB - ZL) / ZB), (-12.15, BFY - 0.03, bz(1.75)), blue, bevel=0.05)
for k in range(2):
    box(f'usb{k}', (1.35, 0.1, 0.55), (-12.85, BFY - 0.08, bz(2.08 - k * 0.68)), mat('usbmetal', srgb('#A4A7AE'), 0.3, metal=0.8), bevel=0.02)
    box(f'usbi{k}', (1.15, 0.1, 0.32), (-12.85, BFY - 0.1, bz(2.06 - k * 0.68)), slotm, bevel=0.01)
box('ilinkf', (0.62, 0.1, 0.72), (-11.35, BFY - 0.07, bz(1.9)), mat('usbmetal', srgb('#A4A7AE'), 0.3, metal=0.8), bevel=0.04)
box('ilink', (0.44, 0.1, 0.5), (-11.35, BFY - 0.1, bz(1.92)), slotm, bevel=0.03)
GX0, GX1 = -8.75, 9.4
box('grille_bg', (GX1 - GX0, 0.05, 2.3 * (ZB - ZL) / ZB), ((GX0 + GX1) / 2, BFY - 0.01, bz(1.7)), groove, bevel=0)
for k in range(7):
    box(f'slat{k}', (GX1 - GX0, 0.12, 0.13), ((GX0 + GX1) / 2, BFY - 0.05, bz(0.6 + k * 0.36)), base_m, bevel=0)
for k in range(15):
    box(f'div{k}', (0.12, 0.14, 2.3 * (ZB - ZL) / ZB), (GX0 + k * (GX1 - GX0) / 14, BFY - 0.06, bz(1.7)), base_m, bevel=0)
# Top: PS2 line logo (reads along the depth so it is upright when the console stands) and the name.
def mixc(a, b, t):
    ca, cb = srgb(a), srgb(b); return tuple(ca[i] + (cb[i] - ca[i]) * t for i in range(3))
LW = 0.13
ZT = H + 0.006
# Squash to the proportions the photos show (fitted on corner points): depth x0.965, height x0.804.
SY, SZ = 0.965, 0.804
root = bpy.data.objects.new('root', None); bpy.context.collection.objects.link(root)
for o in list(sc.objects):
    if o is not root and o.parent is None and o.type in ('MESH', 'FONT', 'CURVE'): o.parent = root
root.scale = (1, SY, SZ)
ZO = -ZL * SZ                   # lift so the base still stands on z=0
root.location.z = ZO
# Printing lifted from the photo (world coordinates, after the squash).
ZTOP, FYW = 7.8 * SZ + ZO + 0.011, fy * SY - 0.012
def dtop(n, x0, x1, y0, y1, ink=None): decal(n, [(x0, y1, ZTOP), (x1, y1, ZTOP), (x1, y0, ZTOP), (x0, y0, ZTOP)], os.path.abspath(f'decals/ps2_{n}.png'), ink=ink, rough=0.3)
def dfront(n, x0, x1, z0, z1, ink=None): z0 += ZO; z1 += ZO; decal(n, [(x0, FYW, z1), (x1, FYW, z1), (x1, FYW, z0), (x0, FYW, z0)], os.path.abspath(f'decals/ps2_{n}.png'), ink=ink)
dtop('logo', 0.6, 3.2, -6.0, 6.5)
dtop('name', -0.9, 0.3, -2.9, 3.3, ink='#0A0A0C')
dfront('sony', 14.1, 14.6, 3.4, 5.75, ink='#C9CBD2')
dfront('ps', 5.4, 6.85, 3.75, 5.0)
EL, AZ = float(os.environ.get('EL', '36')), float(os.environ.get('AZ', '15'))
_TARGET = (0, 0, 3.6)
studio(sc, target=(0, 0, 3.6), cam_dist=float(os.environ.get('DIST', '104')), cam_elev=EL, cam_az=AZ, lens=80, samples=int(os.environ.get('S', '64')))
if os.environ.get('FIT'): fit_camera(sc, _TARGET, os.environ['FIT'], lens=float(os.environ.get('LENS', '80')))
render(sc, os.path.abspath(os.environ.get('OUT', 'ps2.png')))
