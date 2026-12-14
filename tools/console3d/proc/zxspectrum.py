# Sinclair ZX Spectrum 48K (1982). 23.3 x 14.4 x 3.0 cm wedge, black case, grey-blue rubber keys,
# black printed keyboard plate with the rainbow stripe. Built from scratch: the downloadable scan's keys
# fall apart when decimated.
import os, sys, math; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
case = mat('case', srgb('#151517'), 0.45, coat=0.1)
plate = mat('plate', srgb('#1d1d20'), 0.3, metal=0.4)
rub = mat('rub', srgb('#8d93a3'), 0.62)
wht = mat('wht', srgb('#ececec'), 0.5)
red = mat('red', srgb('#d23a2a'), 0.5)
grn = mat('grn', srgb('#3fae4a'), 0.5)
stripes = [mat('s0', srgb('#d8202a'), 0.4), mat('s1', srgb('#f0c020'), 0.4),
           mat('s2', srgb('#3aa04a'), 0.4), mat('s3', srgb('#2a9ad8'), 0.4)]
W2, FY, BY = 11.65, -7.2, 7.2
ZF, ZB = 1.7, 2.9
ang = math.atan2(ZB - ZF, BY - FY)
ca, sa = math.cos(ang), math.sin(ang)
Z00 = ZF + (0 - FY) * math.tan(ang)          # top surface height at y = 0

def place(o, x=0.0, y=0.0, h=0.0):
    """Put an object built in the slope's own frame (top surface = z 0 at y 0) onto the tilted top."""
    o.rotation_euler = (ang, 0, 0)
    o.location = (x, y * ca - h * sa, Z00 + y * sa + h * ca)
    return o

def sbox(name, size, x, y, h, m, bevel=0.0, segs=3):
    return place(box(name, size, (0, 0, 0), m, bevel=bevel, segs=segs), x, y, h)

def stext(s, x, y, size, m, kind='bold', width=None, align='CENTER'):
    o = label(s, (0, 0, 0), size, m, rot=(0, 0, 0), kind=kind, extrude=0.0, align=align)
    if width: fit_width(o, width)
    return place(o, x, y, 0.13)

# Case: a wedge with rounded corners, thin at the front, plus a slight lip under the plate.
prof = [(FY, 0.0), (BY, 0.0), (BY, ZB), (FY, ZF)]
xprism('case', prof, -W2, W2, case, bevel=0.35, segs=4, angle=30)
# Keyboard plate: inset sheet covering most of the top.
PX0, PX1, PY0, PY1 = -10.9, 10.9, -6.75, 4.6
place(prism('plate', rrect(PX0, PX1, PY0, PY1, 0.25), 0.0, 0.1, plate, bevel=0.04, segs=2))
# Rear ridge behind the plate.
place(prism('ridge', rrect(-W2 + 0.4, W2 - 0.4, PY1 + 0.5, BY - 0.35, 0.3), 0.0, 0.12, case, bevel=0.06, segs=2))

# Keys: 4 rows of 10, staggered as on the real machine.
labels = ['1234567890', 'QWERTYUIOP', 'ASDFGHJKLe', 'cZXCVBNMsS']
rowy = [2.15, -0.15, -2.45, -4.75]
offs = [-0.55, 0.0, 0.42, -0.2]
P = 1.9
for r, (row, y) in enumerate(zip(labels, rowy)):
    for i, ch in enumerate(row):
        x = -8.55 + offs[r] + i * P
        sbox(f'k{r}{i}', (1.3, 0.95, 0.45), x, y, 0.33, rub, bevel=0.2, segs=3)
        txt = {'e': 'ENTER', 'c': 'CAPS', 's': 'SYM', 'S': 'SPACE'}.get(ch, ch)
        o = label(txt, (0, 0, 0), 0.42 if len(txt) == 1 else 0.17, wht, kind='bold', extrude=0.0)
        place(o, x - (0.18 if len(txt) == 1 else 0.0), y - 0.12, 0.56)
        # Keyword printed in white above each key on the plate, red one below.
        sbox(f'ka{r}{i}', (0.9, 0.11, 0.02), x, y + 0.72, 0.11, grn if r == 0 else wht, bevel=0)
        sbox(f'kb{r}{i}', (0.75, 0.11, 0.02), x, y - 0.7, 0.11, red, bevel=0)
cols = ['BLUE', 'RED', 'MAGENTA', 'GREEN', 'CYAN', 'YELLOW', 'WHITE', '', '', 'BLACK']
for i, c in enumerate(cols):
    if c: stext(c, -8.55 + offs[0] + i * P, 3.1, 0.2, wht, kind='regular', width=1.2)

# Logo top left, model name and rainbow bottom right.
stext('sinclair', PX0 + 0.5, 3.95, 0.55, wht, kind='bold', width=3.4, align='LEFT')
stext('ZX Spectrum', 5.2, -6.05, 0.5, wht, kind='regular', width=3.6)
for k, m in enumerate(stripes):
    c, y0, y1 = 7.3 + k * 0.5, PY0 + 0.12, PY0 + 1.55
    pts = [(c, y0), (c + 0.45, y0), (c + 0.45 + (y1 - y0), y1), (c + (y1 - y0), y1)]
    place(prism(f'rb{k}', pts, 0.1, 0.12, m))
finish(target=(0, 0, 2.0), default_out='zxspectrum.png')
