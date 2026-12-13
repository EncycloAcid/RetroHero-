# Disc rigs for the PS1 / GameCube lid layers that were packed earlier (same crops as their drawables).
import os as _os
REPO = _os.environ.get('REPO', _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), '..', '..', '..'))
import json, math, numpy as np, sys
sys.path.insert(0, 'lidr')
from PIL import Image
D = REPO + '/app/src/main/res/drawable-nodpi/'
def rrect(x0, x1, y0, y1, r, n=6):
    cs = [(x1 - r, y1 - r, 0), (x0 + r, y1 - r, 90), (x0 + r, y0 + r, 180), (x1 - r, y0 + r, 270)]
    return [(cx + r * math.cos(math.radians(a0 + 90 * i / n)), cy + r * math.sin(math.radians(a0 + 90 * i / n))) for cx, cy, a0 in cs for i in range(n + 1)]
def circ(cx, cy, r, n=32): return [(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n)) for i in range(n)]
gx, gy, gz = -0.029943108558654785, -1.0144782066345215, -0.4722093343734741
SPEC = {
    'ps1': dict(cam='ps1_full.png.cam.json', crop=(178, 25, 1263, 1055), lid=(151, 3, 419, 578), seat=(-0.1, 0.1, 5.13), R=6.0 / 1.11,
                rim=circ(0, 0.025, 7.45), rimz=4.91, over=38 / 78, led=(96.5, 582)),
    'gc': dict(cam='gc_full.png.cam.json', crop=(236, 38, 964, 1462), lid=(77, 6, 566, 972), seat=(gx + 6 * 0.005, gy - 6 * 0.105, gz + 6 * 1.125), R=0.40 * 6,
               rim=rrect(gx - 6 * 0.60, gx + 6 * 0.61, gy - 6 * 0.56, gy + 6 * 0.80, 0.3), rimz=gz + 6 * 1.2, over=40 / 100, led=(100, 714)),
}
out = []
for id, sp in SPEC.items():
    im = Image.open(D + f'console_{id}.webp'); H = im.size[1]
    x0, y0, x1, y1 = sp['crop']; k = 720 / (x1 - x0)
    cam = json.load(open(sp['cam'])); P = np.array(cam['P']); W, Hh = cam['w'], cam['h']
    M = np.stack([k * (W / 2 * P[0] + (W / 2 - x0) * P[3]), k * (-Hh / 2 * P[1] + (Hh / 2 - y0) * P[3]), P[3]]); M = M / M[2, 3]
    v = M @ np.array([*sp['seat'], 1.0]); print(id, 'H', H, 'seat px', v[:2] / v[2])
    f = lambda v: f'{v:.6g}f'
    rim = ', '.join(f'{f(x)}, {f(y)}' for x, y in sp['rim'])
    out.append(f'''        "{id}" -> DiscRig(
            open = R.drawable.console_{id}, body = R.drawable.console_{id}_body, lid = R.drawable.console_{id}_lid,
            imgH = {H}f, lidFrame = floatArrayOf({', '.join(f(v) for v in sp['lid'])}),
            m = floatArrayOf({', '.join(f(v) for v in M.flatten())}),
            seat = floatArrayOf({', '.join(f(v) for v in sp['seat'])}), radius = {f(sp['R'])},
            rim = floatArrayOf({rim}), rimZ = {f(sp['rimz'])},
            lidOver = {f(sp['over'])}, led = floatArrayOf({f(sp['led'][0] / 720)}, {f(sp['led'][1] / H)}),
        )''')
open('lidr/rigs_old.kt.txt', 'w').write('\n'.join(out) + '\n')
