# Game Boy DMG-01, positions measured from Evan-Amos straight-on and 3/4 photos.
import os, sys, math; sys.path.insert(0, '.')
from kit import *
sc = reset()
W, H, D = 9.0, 14.8, 3.2
fy = -D / 2
body_m = mat('body', srgb('#C9C5C3'), 0.5)
bezel_m = mat('bezel', srgb('#6A686F'), 0.45)
lcd_m = mat('lcd', srgb('#3E4C00'), 0.4, coat=0.08)
black = mat('black', srgb('#1A1A1C'), 0.4)
mag = mat('mag', srgb('#8A0048'), 0.3, coat=0.3)
navy = mat('navy', srgb('#24237E'), 0.5)
lineblue = mat('lineblue', srgb('#2E2F7E'), 0.5)
linemag = mat('linemag', srgb('#9A2060'), 0.5)
white = mat('white', srgb('#ECECEE'), 0.5)
pill_m = mat('pill', srgb('#6E6C72'), 0.55)
slot = mat('slot', srgb('#3C3C40'), 0.85)
seam = mat('seam', srgb('#8E8D88'), 0.7)
led = mat('led', srgb('#0E0D0F'), 0.5)
parts = []
def add(o): parts.append(o); return o
def rot_y(o, deg): o.rotation_euler = (0, math.radians(deg), 0); return o
body = add(plate('body', outline(W, H, (0.55, 2.4, 0.55, 0.55)), D, (0, fy, 0), body_m, bevel=0.3, segs=5))
# Every position below was measured on the straight-on photo after rectifying it onto the face plane (cm).
def dec(name, x0, x1, z0, z1, ink=None, y=None):
    return add(decal(name, [(x0, fy - 0.012 if y is None else y, z1), (x1, fy - 0.012 if y is None else y, z1), (x1, fy - 0.012 if y is None else y, z0), (x0, fy - 0.012 if y is None else y, z0)], os.path.abspath(f'decals/gb_{name}.png'), ink=ink))
# Top strip: a shadow seam where the top cap overhangs, end notches and the embossed OFF/ON oval.
add(plate('topcap', outline(9.0, 1.4, (0.04, 0.04, 0.55, 0.55)), 0.1, (0.0, fy - 0.06, 6.9), body_m, bevel=0.03, segs=3))
add(box('groove', (8.8, 0.05, 0.03), (0.0, fy - 0.015, 6.2), seam, bevel=0))
add(box('vseamL', (0.035, 0.05, 0.3), (-4.08, fy - 0.015, 6.43), seam, bevel=0))
add(box('vseamR', (0.035, 0.05, 0.85), (3.18, fy - 0.015, 6.68), seam, bevel=0))
add(plate('offon', outline(1.62, 0.36, (0.18, 0.18, 0.18, 0.18)), 0.03, (-2.65, fy - 0.085, 6.72), mat('emboss', srgb('#BDBCB7'), 0.55), bevel=0.012, segs=2))
add(label('◀OFF•ON▶', (-2.65, fy - 0.1, 6.62), 0.24, mat('emboss2', srgb('#A9A8A3'), 0.55), kind='regular', spacing=1.0)).scale = (1.0, 1.0, 1.0)
# Screen bezel (7.14 x 5.59, sits left of centre), coloured lines, LCD, battery light.
BX, BZ = -0.33, 3.075
add(plate('bezel', outline(7.14, 5.87, (0.25, 1.7, 0.25, 0.25)), 0.05, (BX, fy - 0.035, BZ), bezel_m, bevel=0.015, segs=2))
for z, m in ((5.56, linemag), (5.44, lineblue)):
    add(box('lnL', (1.9, 0.02, 0.05), (-2.6, fy - 0.05, z), m, bevel=0))
    add(box('lnR', (0.8, 0.02, 0.05), (2.55, fy - 0.05, z - 0.04), m, bevel=0))
dec('dot', -1.6, 2.08, 5.3, 5.7, ink='#E4E3E6', y=fy - 0.062)
add(plate('lcd', outline(4.53, 4.5, (0.05, 0.05, 0.05, 0.05)), 0.02, (-0.285, fy - 0.05, 3.04), lcd_m, bevel=0.005, segs=1))
add(cyl('led', 0.12, 0.04, (-3.33, fy - 0.05, 3.82), led, rot=(math.radians(90), 0, 0), bevel=0))
dec('batt', -3.7, -2.7, 3.2, 3.6, ink='#D8D7DA', y=fy - 0.062)
# Logo lifted from the photo.
dec('nin', -4.1, -2.0, -0.5, 0.0, ink='#24237E')
dec('gameboy', -2.0, 0.72, -0.5, 0.15, ink='#24237E')
t = add(label('TM', (0.74, fy - 0.01, -0.4), 0.16, navy, kind='bold', align='LEFT')); fit_width(t, 0.2)
# Embossed PHONES oval on the bottom edge.
add(plate('phones', outline(1.36, 0.4, (0.2, 0.2, 0.2, 0.2)), 0.03, (-0.74, fy - 0.02, -6.76), mat('emboss', srgb('#BDBCB7'), 0.55), bevel=0.012, segs=2))
add(label('PHONES', (-0.66, fy - 0.035, -6.86), 0.2, mat('emboss2', srgb('#ABAAA5'), 0.55), kind='regular'))
# D-pad.
DX, DZ = -2.77, -2.64
a_, b_ = 1.06, 0.41
add(plate('dpad', [(-a_, -b_), (-b_, -b_), (-b_, -a_), (b_, -a_), (b_, -b_), (a_, -b_), (a_, b_), (b_, b_), (b_, a_), (-b_, a_), (-b_, b_), (-a_, b_)], 0.36, (DX, fy - 0.34, DZ), black, bevel=0.08, segs=3))
add(cyl('dpad_c', 0.27, 0.012, (DX, fy - 0.346, DZ), mat('dpc', srgb('#242427'), 0.18), rot=(math.radians(90), 0, 0), bevel=0.004))
for k in range(3):  # grip ridges on each arm
    for sx, sz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        o = 0.72 + k * 0.12
        if sx: add(box('dr', (0.035, 0.03, 0.55), (DX + sx * o, fy - 0.34, DZ), mat('dr', srgb('#0E0E10'), 0.5), bevel=0))
        else: add(box('dr', (0.55, 0.03, 0.035), (DX, fy - 0.34, DZ + sz * o), mat('dr', srgb('#0E0E10'), 0.5), bevel=0))
# A and B, with a dark ring where they pass through the shell.
for nm, x, z in (('A', 2.79, -2.15), ('B', 1.45, -2.78)):
    add(cyl('ring' + nm, 0.6, 0.02, (x, fy - 0.005, z), mat('ring', srgb('#2A2A2E'), 0.6), rot=(math.radians(90), 0, 0), bevel=0))
    add(cyl('btn' + nm, 0.53, 0.42, (x, fy - 0.16, z), mag, rot=(math.radians(90), 0, 0), bevel=0.1))
dec('ab', 1.55, 3.4, -3.95, -2.85, ink='#24237E')
# Select and Start pills, tilted up to the right, with their labels.
for nm, x, z in (('SELECT', -1.44, -4.72), ('START', 0.0, -4.64)):
    add(rot_y(plate('well' + nm, outline(1.2, 0.48, (0.23, 0.23, 0.23, 0.23)), 0.1, (x, fy - 0.006, z), mat('well', srgb('#ADACA7'), 0.6), bevel=0.01, segs=1), -26))
    add(rot_y(box('pill' + nm, (1.0, 0.24, 0.3), (x, fy - 0.08, z), pill_m, bevel=0.14), -26))
dec('sel', -2.2, 1.0, -5.55, -4.65, ink='#24237E')
def cyl_slot(name, w, L, loc):
    # A stadium-shaped prism (rounded ends) used to cut a slot through the face.
    return plate(name, outline(w, L, (w / 2 - 0.001,) * 4, steps=6), 1.0, (loc[0], loc[1] - 0.8, loc[2]), body_m, bevel=0)
# Speaker slots: six, leaning "\", measured end to end.
for i, (xa, za, xb, zb) in enumerate([(0.775, -5.625, 1.5, -6.75), (1.2, -5.375, 1.925, -6.525), (1.61, -5.15, 2.325, -6.275),
                                       (2.025, -4.9, 2.725, -6.025), (2.425, -4.65, 3.15, -5.775), (2.84, -4.425, 3.55, -5.575)]):
    L = math.hypot(xb - xa, zb - za); ang = math.degrees(math.atan2(xb - xa, za - zb))
    cutter = add(rot_y(cyl_slot(f'spk{i}', 0.17, L, ((xa + xb) / 2, fy, (za + zb) / 2)), -ang)); cut(body, cutter)
    add(rot_y(box(f'spkc{i}', (0.08, 0.02, L - 0.3), ((xa + xb) / 2 + 0.02, fy + 0.19, (za + zb) / 2), mat('slotcore', srgb('#141416'), 0.9), bevel=0), -ang))
# Side grips: horizontal ridges on both sides, volume wheel right, contrast wheel left.
for i in range(26):
    z = 2.2 - i * 0.24
    add(box(f'gl{i}', (0.06, 1.6, 0.09), (-W / 2 - 0.02, 0.15, z), body_m, bevel=0.02))
    if z > -3.9:
        add(box(f'gr{i}', (0.06, 1.6, 0.09), (W / 2 + 0.02, 0.15, z), body_m, bevel=0.02))
add(cyl('vol', 0.75, 0.32, (W / 2 - 0.55, -0.1, 3.4), mat('wheel', srgb('#6E6D72'), 0.5), rot=(0, math.radians(90), 0), bevel=0.04))
add(cyl('con', 0.75, 0.32, (-W / 2 + 0.55, -0.1, 3.4), mat('wheel', srgb('#6E6D72'), 0.5), rot=(0, math.radians(90), 0), bevel=0.04))
# Stand it up, leaning back a little.
root = bpy.data.objects.new('root', None); bpy.context.collection.objects.link(root)
for o in parts: o.parent = root
tilt = float(os.environ.get('TILT', '12'))
root.rotation_euler = (math.radians(-tilt), 0, 0)
root.location = (0, 0.4, H / 2 + 0.35)
_TARGET = (0, 0, 7.0)
studio(sc, target=(0, 0, 7.0), cam_dist=float(os.environ.get('DIST', '82')), cam_elev=float(os.environ.get('EL', '12')), cam_az=float(os.environ.get('AZ', '-22')), lens=85, samples=int(os.environ.get('S', '64')))
if os.environ.get('FIT'): fit_camera(sc, _TARGET, os.environ['FIT'], lens=float(os.environ.get('LENS', '80')))
render(sc, os.path.abspath(os.environ.get('OUT', 'gb.png')))
