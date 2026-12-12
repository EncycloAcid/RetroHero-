# NES-001, measured from Evan-Amos reference photos (FL/FR/BL/BR, set, deconstruction).
import os, sys, math; sys.path.insert(0, '.')
from kit import *
sc = reset()
W, D, H = 25.6, 20.3, 9.0
ZS = 4.45                     # shell split, measured on the photo with the fitted camera
fy, by = -D / 2, D / 2
light = mat('light', srgb('#CBCAC5'), 0.42)
mid = mat('mid', srgb('#7F7E7B'), 0.5)
midrec = mat('midrec', srgb('#787773'), 0.55)
black = mat('black', srgb('#1E1E20'), 0.42)
groove = mat('groove', srgb('#0A0A0B'), 0.8)
seam = mat('seam', srgb('#8C8B86'), 0.6)
red = mat('red', srgb('#C42032'), 0.45)
btn = mat('btn', srgb('#8C8A86'), 0.45)
ledm = mat('led', srgb('#3A0C0C'), 0.3)
# Lower shell: trapezoid section, sides slope in toward the bottom.
lo = plate('lower', [(-11.1, 0), (11.1, 0), (W / 2 - 0.1, 2.65), (W / 2 - 0.1, ZS), (-W / 2 + 0.1, ZS), (-W / 2 + 0.1, 2.65)], D - 0.1, (0, fy + 0.05, 0), mid, bevel=0.12)
# Upper shell.
up = box('upper', (W, D, H - ZS), (0, 0, ZS + (H - ZS) / 2), light, bevel=0.3)

# Black band over the right part: front, top caps, back, full height at front and back.
SX0, SX1 = 5.57, 9.5; scx = (SX0 + SX1) / 2; sw = SX1 - SX0
band = box('band', (sw, D + 0.06, H + 0.03), (scx, 0, (H + 0.03) / 2 + 0.0), black, bevel=0.28)
# Lower part of the band is a separate block that stops at the shell split on the sides.
# Ribbed light insert on top between the caps.
CAP = 3.9
cut(band, box('ribcut', (sw + 0.1, D - 2 * CAP, 1.0), (scx, 0, H + 0.03), black, bevel=0))
cut(up, box('ribcut2', (sw + 0.1, D - 2 * CAP, 1.0), (scx, 0, H + 0.03), black, bevel=0))
box('rib_bed', (sw + 0.05, D - 2 * CAP, 0.5), (scx, 0, H - 0.65), mat('ribbed', srgb('#4E4D4A'), 0.7), bevel=0.02)
n = 28; pitch = (D - 2 * CAP - 0.3) / n
for i in range(n):
    y = -(D - 2 * CAP) / 2 + 0.3 + i * pitch
    box(f'gr{i}', (sw - 0.12, pitch * 0.68, 0.45), (scx, y + pitch * 0.5, H - 0.24), mat('ribtop', srgb('#C2C1BC'), 0.45), bevel=0.05, segs=2)
for s in (-1, 1):
    box(f'capgroove{s}', (sw - 0.2, 0.09, 0.05), (scx, s * (D / 2 - CAP / 2), H + 0.03), groove, bevel=0)
    box(f'capend{s}', (sw - 0.2, 0.09, 0.05), (scx, s * (D / 2 - CAP), H + 0.03), groove, bevel=0)
# Front grooves on the black block: at the split and one across the upper part.
box('capfront', (sw - 0.02, 0.14, H - 7.48), (scx, fy - 0.035, 7.48 + (H - 7.48) / 2), black, bevel=0.3)
# Controller ports 1 and 2 (measured off the 3840 px photo): raised frames, black cavities,
# chamfered pin blocks with 4 + 3 holes, a protruding ledge strip above at the shell split.
frame_m = mat('portframe', srgb('#242427'), 0.38)
cav_m = mat('portcav', srgb('#060607'), 0.9)
blk_m = mat('pinblock', srgb('#36363B'), 0.4)
def hexo(w, h, c):
    return [(-w / 2, -h / 2), (w / 2 - c, -h / 2), (w / 2, -h / 2 + c), (w / 2, h / 2 - c), (w / 2 - c, h / 2), (-w / 2, h / 2)]
box('ledge', (sw - 0.02, 0.2, 5.28 - ZS), (scx, fy - 0.07, (ZS + 5.28) / 2), black, bevel=0.08)
box('lowstep', (sw - 0.02, 0.12, 0.9), (scx, fy - 0.03, 0.45), black, bevel=0.05)

PZ = 2.45
for i in range(2):
    px = SX0 + 1.04 + i * 1.83
    box(f'pframe{i}', (1.58, 0.2, 2.66), (px, fy - 0.08, PZ), frame_m, bevel=0.1)
    plate(f'pcav{i}', hexo(1.34, 2.19, 0.42), 0.2, (px, fy - 0.185, PZ - 0.05), cav_m, bevel=0.02, segs=2)
    plate(f'pblk{i}', hexo(0.8, 1.6, 0.26), 0.2, (px + 0.05, fy - 0.235, PZ - 0.05), blk_m, bevel=0.03, segs=2)
    for r in range(4):
        cyl(f'pinL{i}{r}', 0.13, 0.04, (px - 0.15, fy - 0.255, PZ + 0.57 - r * 0.38), cav_m, rot=(math.radians(90), 0, 0), bevel=0)
    for r in range(3):
        cyl(f'pinR{i}{r}', 0.13, 0.04, (px + 0.22, fy - 0.255, PZ + 0.38 - r * 0.38), cav_m, rot=(math.radians(90), 0, 0), bevel=0)
decal('portnums', [(SX0, fy - 0.035, 4.45), (SX1, fy - 0.035, 4.45), (SX1, fy - 0.035, 3.8), (SX0, fy - 0.035, 3.8)], os.path.abspath('decals/nes_portnums.png'), ink='#A33A3D')
# Cartridge flap: front face of the upper shell plus a lip onto the top.
FX0, FX1, LIP = -9.5, SX0, 2.6
FZ0 = 5.3   # cartridge door bottom edge; a light strip of upper shell runs below it
box('flap_l', (0.05, 0.08, H - FZ0 + 0.05), (FX0, fy - 0.01, FZ0 + (H - FZ0) / 2), seam, bevel=0)
box('flap_b', (FX1 - FX0, 0.08, 0.045), ((FX0 + FX1) / 2, fy - 0.01, FZ0), seam, bevel=0)
box('flap_lt', (0.05, LIP, 0.05), (FX0, fy + LIP / 2, H + 0.0), seam, bevel=0)
box('flap_back', (FX1 - FX0, 0.05, 0.05), ((FX0 + FX1) / 2, fy + LIP, H + 0.0), seam, bevel=0)
box('flap_grip', (2.6, 0.12, 0.12), (-1.9, fy - 0.04, FZ0 + 0.2), mat('grip', srgb('#E6E5E1'), 0.4), bevel=0.04)
# Logo on the flap front.
decal('logo', [(-9.4, fy - 0.01, 7.8), (1.6, fy - 0.01, 7.8), (1.6, fy - 0.01, 5.4), (-9.4, fy - 0.01, 5.4)], os.path.abspath('decals/nes_logo.png'), ink='#A33A3D')
# Lower front: recessed POWER/RESET panel and the LED.
PX0, PX1 = -10.2, -2.8
pc = box('panelcut', (PX1 - PX0, 0.5, 3.4), ((PX0 + PX1) / 2, fy - 0.05, 2.3), midrec, bevel=0)
cut(lo, pc)
for i, (lab, x0, x1) in enumerate([('POWER', -8.7, -6.15), ('RESET', -5.9, -3.35)]):
    box(f'btn{i}', (x1 - x0, 0.75, 0.88), ((x0 + x1) / 2, fy - 0.125, 2.34), btn, bevel=0.07)
    decal('lab' + lab, [(x0, fy - 0.505, 2.78), (x1, fy - 0.505, 2.78), (x1, fy - 0.505, 1.9), (x0, fy - 0.505, 1.9)], os.path.abspath(f'decals/nes_{lab.lower()}.png'), ink='#A33A3D')
box('ledframe', (0.46, 0.1, 0.46), (-9.4, fy + 0.18, 2.4), mat('ledframe', srgb('#7A7976'), 0.5), bevel=0.03)
box('led', (0.34, 0.1, 0.34), (-9.4, fy + 0.13, 2.4), mat('ledoff', srgb('#1E1818'), 0.3), bevel=0.02)
# Right side: yellow video and red audio jacks.
# Right side (measured by projecting the side into the 3840 px photo): a recessed jack bay with
# AUDIO (red, front) and VIDEO (yellow), printed labels, and a deep dark slot further back.
bay = box('baycut', (2.0, 4.2, 2.5), (12.15 + 1.0, 3.9, 2.85), mid, bevel=0)
cut(lo, bay)
for j, (col, y) in enumerate([('#C42A2A', 3.25), ('#E3B21C', 4.85)]):
    cyl(f'rcab{j}', 0.42, 0.14, (12.15 + 0.07, y, 2.6), mat('rcabase', srgb('#6E6D6A'), 0.5), rot=(0, math.radians(90), 0))
    cyl(f'rca{j}', 0.3, 0.5, (12.15 + 0.25, y, 2.6), mat(f'rca{j}', srgb(col), 0.38), rot=(0, math.radians(90), 0))
    cyl(f'rcah{j}', 0.11, 0.52, (12.15 + 0.27, y, 2.6), groove, rot=(0, math.radians(90), 0), bevel=0)
decal('avlabels', [(12.16, 2.0, 2.15), (12.16, 5.8, 2.15), (12.16, 5.8, 1.75), (12.16, 2.0, 1.75)], os.path.abspath('decals/nes_avlabels.png'), ink='#A33A3D')
slot_ = box('slotcut', (3.2, 2.6, 2.0), (W / 2 + 0.3, 6.9, 2.9), mid, bevel=0)
cut(lo, slot_)
box('slotdark', (0.4, 2.6, 2.0), (11.05, 6.9, 2.9), mat('cavity', srgb('#101011'), 0.9), bevel=0)
# Back: power, RF switch and RF out on the lower back.
for k, (x, w, h) in enumerate([(-11.0, 0.9, 1.0), (-9.2, 0.8, 0.6), (-7.9, 0.7, 0.7)]):
    box(f'back{k}', (w, 0.2, h), (x, by + 0.02, 3.2), groove, bevel=0.05)
EL, AZ = float(os.environ.get('EL', '33')), float(os.environ.get('AZ', '24'))
_TARGET = (0, 0, 3.8)
studio(sc, target=(0, 0, 3.8), cam_dist=float(os.environ.get('DIST', '92')), cam_elev=EL, cam_az=AZ, lens=80, samples=int(os.environ.get('S', '64')))
if os.environ.get('FIT'): fit_camera(sc, _TARGET, os.environ['FIT'], lens=float(os.environ.get('LENS', '80')))
render(sc, os.path.abspath(os.environ.get('OUT', 'nes.png')))
