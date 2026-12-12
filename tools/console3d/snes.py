# Super Nintendo, PAL / Super Famicom shell (the shape the app's console_snes image shows).
# Body 20.0 x 24.2 cm. Feature positions measured on the app image rectified onto the top and front planes.
import os, sys, math; sys.path.insert(0, '.')
from kit import *
sc = reset()
W, D = 20.0, 24.2
fy = -D / 2
TOP = 6.0
body_m = mat('body', srgb(os.environ.get('BODY', '#9E9D9B')), 0.5)
deck_m = mat('deck', srgb('#A2A19F'), 0.55)
band_m = mat('band', srgb('#8A8987'), 0.55)
plinth_m = mat('plinth', srgb('#6A6A6A'), 0.7)
dark_m = mat('dark', srgb('#121213'), 0.8)
portf_m = mat('portf', srgb('#77767A'), 0.5)
hole_m = mat('hole', srgb('#050506'), 0.9)
frame_m = mat('frame', srgb('#DCDBD9'), 0.45)
gap_m = mat('gap', srgb('#4A4A4C'), 0.8)
power_m = mat('power', srgb('#5A4A9C'), 0.35, coat=0.2)
reset_m = mat('reset', srgb('#9586BA'), 0.35, coat=0.2)
eject_m = mat('eject', srgb('#ABA5D2'), 0.35, coat=0.2)
white_m = mat('whiteink', srgb('#EDEDF2'), 0.5)
greyink = mat('greyink', srgb('#5A5A5C'), 0.6)
red_m = mat('led', srgb('#D0201A'), 0.3, emit=(1, 0.1, 0.05), emit_strength=2.0)
parts = []
def add(o): parts.append(o); return o
def flat(o): o.rotation_euler = (0, 0, 0); return o

# Body: lower shell up to the side seam, upper shell with big rounded shoulders, dark plinth under it.
lower = add(plate('lower', outline(W, D, (2.6,) * 4), 3.95 - 1.3, (0, 0, 3.95), body_m, bevel=0.3, segs=4, facing='up'))
upper = add(plate('upper', outline(W, D, (2.6,) * 4), TOP - 3.97, (0, 0, TOP), body_m, bevel=1.35, segs=3, facing='up'))
add(plate('plinth', outline(W - 2.4, D - 2.4, (1.8,) * 4), 1.4, (0, 0, 1.4), plinth_m, bevel=0.1, facing='up'))
# Top deck panel (a shade darker) and the grooves that bound the logo strip in front of it.
deck = add(plate('deck', outline(16.8, 17.2, (0.7, 0.7, 1.5, 1.5)), 0.12, (0, 2.7, TOP + 0.05), deck_m, bevel=0.04, segs=2, facing='up'))
wedge = add(box('wedge', (W + 1, 8.0, 3.0), (0, -6.0 - 4.0, TOP + 1.5), body_m, bevel=0))
wedge.rotation_euler = (math.radians(-5.0), 0, 0)
bpy.context.view_layer.update()
# pivot about the deck's front edge so the strip starts level there and falls toward the front
from mathutils import Matrix
piv = Matrix.Translation((0, -6.0, TOP)) @ Matrix.Rotation(math.radians(5.0), 4, 'X') @ Matrix.Translation((0, 6.0, -TOP))
wedge.rotation_euler = (0, 0, 0); bpy.context.view_layer.update(); wedge.matrix_world = piv @ wedge.matrix_world
cut(upper, wedge)
SL = math.tan(math.radians(5.0))
def zs(y): return TOP + min(0.0, (y + 6.0)) * SL     # height of the sloped strip
for x in (-7.4, 7.4):
    g = add(box(f'stripg{x}', (0.05, 5.4, 0.04), (x, -8.75, zs(-8.75) - 0.005), gap_m, bevel=0)); g.rotation_euler = (math.atan(SL), 0, 0)
# Cartridge slot: raised surround with a deep opening; dark inside, connector at the bottom.
rim = add(plate('backrim', outline(18.2, 1.6, (0.3, 0.3, 0.8, 0.8)), 1.0, (0, 11.25, TOP + 0.55), body_m, bevel=0.3, segs=4, facing='up'))
hump = add(plate('hump', outline(14.4, 9.0, (0.3, 0.3, 0.6, 0.6)), 1.0, (0, 7.6, TOP + 0.55), body_m, bevel=0.25, segs=4, facing='up'))
ang = math.atan2(0.45, 3.3)
ramp = add(box('ramp', (14.4, math.hypot(3.3, 0.45), 0.5), (0, 1.65, TOP + 0.28 - 0.25 / math.cos(ang)), deck_m, bevel=0.1))
ramp.rotation_euler = (ang, 0, 0)
slot = add(box('slotcut', (13.9, 7.9, 4.0), (0, 7.35, TOP), body_m, bevel=0))
for o in (hump, upper, deck, rim): cut(o, slot)
cut(lower, slot)
add(box('slotback', (13.9, 0.1, 2.6), (0, 11.25, TOP - 1.3), dark_m, bevel=0))
add(box('slotfloor', (13.9, 7.9, 0.1), (0, 7.35, 4.02), dark_m, bevel=0))
add(box('slotfront', (13.9, 0.1, 2.6), (0, 3.45, TOP - 1.3), mat('slotwall', srgb('#2A2A2B'), 0.8), bevel=0))
add(box('conn', (11.4, 1.2, 0.5), (0, 7.75, 4.3), mat('connm', srgb('#1E1E20'), 0.6), bevel=0.03))
add(box('connpins', (11.0, 0.35, 0.03), (0, 7.75, 4.56), mat('pins', srgb('#6B6248'), 0.4, metal=0.6), bevel=0))
# Buttons: POWER slider and RESET in light frames, the wide EJECT key between them.
def framed(name, cx, cy, fw, fh, bw, bh, bm, lab):
    add(plate(name + 'frame', outline(fw, fh, (0.38,) * 4), 0.1, (cx, cy, TOP + 0.13), frame_m, bevel=0.04, segs=2, facing='up'))
    add(plate(name + 'gap', outline(fw - 0.3, fh - 0.3, (0.3,) * 4), 0.1, (cx, cy, TOP + 0.135), gap_m, bevel=0, facing='up'))
    add(box(name, (bw, bh, 0.42), (cx, cy, TOP + 0.21), bm, bevel=0.12))
    t = add(flat(label(lab, (cx, cy - bh / 2 + 0.45, TOP + 0.425), 0.38, white_m, kind='regular')))
    fit_width(t, bw * 0.62)
framed('power', -5.33, -2.5, 2.95, 4.2, 2.5, 3.4, power_m, 'POWER')
framed('reset', 5.25, -2.5, 2.9, 4.2, 2.5, 3.5, reset_m, 'RESET')
add(box('ejectwell', (6.0, 4.35, 0.1), (0, -2.4, TOP + 0.06), gap_m, bevel=0.05))
add(box('eject', (5.8, 4.15, 0.45), (0, -2.4, TOP + 0.24), eject_m, bevel=0.22))
t = add(flat(label('EJECT', (0, -2.6, TOP + 0.47), 0.38, white_m, kind='regular'))); fit_width(t, 1.35)
t = add(flat(label('POWER', (-7.65, -1.75, TOP + 0.175), 0.22, greyink, kind='regular'))); fit_width(t, 1.15)
t = add(flat(label('ON', (-7.65, -2.15, TOP + 0.175), 0.22, greyink, kind='regular'))); fit_width(t, 0.42)
add(cyl('powerled', 0.12, 0.08, (-7.62, -2.95, TOP + 0.17), red_m, bevel=0.02))
# Power lamp window on the strip.
t = add(flat(label('POWER', (5.5, -8.55, zs(-8.55) + 0.006), 0.22, greyink, kind='regular'))); fit_width(t, 1.15)
add(plate('lampwin', outline(1.0, 0.42, (0.2,) * 4), 0.08, (5.5, -9.25, zs(-9.25) + 0.03), mat('lamp', srgb('#2A2A2C'), 0.3, coat=0.4), bevel=0.02, facing='up'))
# Front: recessed port band with the two controller sockets.
add(plate('bandrim', outline(15.0, 3.15, (1.55,) * 4), 0.3, (0, fy - 0.01, 3.72), gap_m, bevel=0.02, facing='front'))
add(plate('band', outline(14.8, 2.95, (1.45,) * 4), 0.3, (0, fy - 0.03, 3.72), band_m, bevel=0.05, facing='front'))
def port(cx, flip):
    r = (0.62, 0.12, 0.12, 0.62) if not flip else (0.12, 0.62, 0.62, 0.12)
    add(plate(f'portf{cx}', outline(3.6, 1.3, r), 0.15, (cx, fy - 0.08, 3.9), portf_m, bevel=0.05, segs=2))
    xs = [-1.45, -1.05, -0.35, 0.05, 0.45, 0.85] if not flip else [-0.85, -0.45, -0.05, 0.35, 1.05, 1.45]
    for k, dx in enumerate(xs):
        add(cyl(f'pin{cx}_{k}', 0.15, 0.1, (cx + dx, fy - 0.11, 3.9), hole_m, rot=(math.radians(90), 0, 0), bevel=0, verts=20))
    # divider between the round and square halves
    add(box(f'pdiv{cx}', (0.08, 0.05, 1.0), (cx + (-0.72 if not flip else 0.72), fy - 0.11, 3.9), mat('pdiv', srgb('#45454A'), 0.5), bevel=0))
port(-3.4, False)
port(3.4, True)
t = add(label('MADE IN JAPAN', (6.05, fy - 0.08, 2.82), 0.2, mat('madein', srgb('#2A2A2C'), 0.6), kind='bold')); fit_width(t, 1.7)
# Printed logo lifted from the app image.
def dtop(n, x0, x1, y0, y1, ink=None):
    a, b = zs(y1) + 0.012, zs(y0) + 0.012
    add(decal(n, [(x0, y1, a), (x1, y1, a), (x1, y0, b), (x0, y0, b)], os.path.abspath(f'decals/snes_{n}.png'), ink=ink))
dtop('logo', -6.8, -1.0, -10.05, -6.55, ink='#4A4A4E')
_TARGET = (0, 0, 3.5)
os.environ.setdefault('WORLD', '0.2'); os.environ.setdefault('TOPLIT', '0.7')
studio(sc, target=_TARGET, cam_dist=70, cam_elev=31, cam_az=0, lens=50, samples=int(os.environ.get('S', '64')))
if os.environ.get('FIT'): fit_camera(sc, _TARGET, os.environ['FIT'], dist0=float(os.environ.get('DIST0', '100')), lens=float(os.environ.get('LENS', '80')))
render(sc, os.path.abspath(os.environ.get('OUT', 'snes.png')))
