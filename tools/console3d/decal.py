# Lift printed artwork off a reference photo onto a flat decal, using the fitted camera.
# usage: decal.py render_cam.json align_xf.json photo out.png outW outH key "x,y,z" x4 (TL TR BR BL)
# key: red | dark | light | blue | any:<hex> (keep pixels near that colour)
import sys, json, numpy as np
from PIL import Image
camj, xfj, photo, out, ow, oh, key = sys.argv[1:8]
ow, oh = int(ow), int(oh)
pts3 = [list(map(float, p.split(','))) for p in sys.argv[8:12]]
C = json.load(open(camj)); P = np.array(C['P']); W, H = C['w'], C['h']
X = json.load(open(xfj)); rb, pb = X['rb'], X['pb']; pw, ph = X['photo']
im = Image.open(photo).convert('RGB'); fx, fy = im.width / pw, im.height / ph
def proj(p):
    v = P @ np.array([*p, 1.0]); nx, ny = v[0] / v[3], v[1] / v[3]
    rx, ry = (nx + 1) / 2 * W, (1 - ny) / 2 * H
    sx = (pb[2] - pb[0]) / (rb[2] - rb[0]); sy = (pb[3] - pb[1]) / (rb[3] - rb[1])
    return ((pb[0] + (rx - rb[0]) * sx) * fx, (pb[1] + (ry - rb[1]) * sy) * fy)
src = [proj(p) for p in pts3]
dst = [(0, 0), (ow, 0), (ow, oh), (0, oh)]
A, B = [], []
for (x, y), (u, v) in zip(src, dst):
    A.append([u, v, 1, 0, 0, 0, -x * u, -x * v]); B.append(x)
    A.append([0, 0, 0, u, v, 1, -y * u, -y * v]); B.append(y)
coef = np.linalg.solve(np.array(A), np.array(B))
flat = im.transform((ow, oh), Image.PERSPECTIVE, tuple(coef), Image.BICUBIC)
a = np.asarray(flat).astype(float); r, g, b = a[..., 0], a[..., 1], a[..., 2]
if key == 'red': s = (r - np.maximum(g, b)); alpha = np.clip((s - 25) / 50, 0, 1)
elif key == 'blue': s = (b - np.maximum(r, g)); alpha = np.clip((s - 15) / 40, 0, 1)
elif key == 'dark':
    l = a.mean(2); bgv = np.median(l); alpha = np.clip((bgv - l - 25) / 50, 0, 1)
elif key == 'light':
    l = a.mean(2); bgv = np.median(l); alpha = np.clip((l - bgv - 25) / 50, 0, 1)
else:
    c = np.array([int(key[4:][i:i + 2], 16) for i in (0, 2, 4)]); d = np.abs(a - c).sum(2); alpha = np.clip((120 - d) / 60, 0, 1)
import os
crisp = int(os.environ.get('CRISP', '3'))
if crisp > 1:
    sig = {'red': (r - np.maximum(g, b)), 'blue': (b - np.maximum(r, g)), 'dark': -a.mean(2), 'light': a.mean(2)}.get(key)
    if sig is None: sig = -np.abs(a - c).sum(2)
    sim = Image.fromarray(sig.astype(np.float32), 'F').resize((ow * crisp, oh * crisp), Image.BICUBIC)
    sg = np.asarray(sim); lo_, hi_ = np.percentile(sg, 50), np.percentile(sg, 99.7)
    thr = lo_ + (hi_ - lo_) * float(os.environ.get('THR', '0.45'))
    alpha = np.clip((sg - thr) / ((hi_ - lo_) * 0.06) + 0.5, 0, 1)
    a = np.asarray(flat.resize((ow * crisp, oh * crisp), Image.BICUBIC)).astype(float)
rgba = np.dstack([a, alpha * 255]).astype(np.uint8)
Image.fromarray(rgba, 'RGBA').save(out)
Image.fromarray(np.asarray(flat)).save(out.replace('.png', '_flat.jpg'))
print('src', [tuple(round(v) for v in p) for p in src], 'coverage', round(alpha.mean(), 3))
