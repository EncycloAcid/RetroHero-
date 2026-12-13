# Reference software render of an RHM1 file: python3 viewbin.py X.bin out.png [yawdeg] [elevdeg] [mode n|l|ao]
import sys, struct, numpy as np, math
from PIL import Image
d = open(sys.argv[1], 'rb').read(); o = 4
nv, nt, nm, nj, nl = struct.unpack_from('<5i', d, o); o += 20; o += 16
o += nm * struct.calcsize('<IBffffB') + nj * struct.calcsize('<B3f2f') + nl * struct.calcsize('<3fI')
V = np.frombuffer(d, np.dtype([('p', '<i2', 3), ('n', 'i1', 3), ('uv', '<u2', 2), ('ao', 'u1'), ('part', 'u1')]), nv, o); o += nv * V.dtype.itemsize
it = np.dtype([('i', '<u4' if nv > 65535 else '<u2', 3), ('m', 'u1'), ('pt', 'u1')])
T = np.frombuffer(d, it, nt, o)
P = V['p'] / 32767.0; N = V['n'] / 127.0; AO = V['ao'] / 255.0
yaw = math.radians(float(sys.argv[3]) if len(sys.argv) > 3 else -26); el = math.radians(float(sys.argv[4]) if len(sys.argv) > 4 else 22)
mode = sys.argv[5] if len(sys.argv) > 5 else 'l'
import os; CULL = os.environ.get('CULL') == '1'
Ry = np.array([[math.cos(yaw), 0, math.sin(yaw)], [0, 1, 0], [-math.sin(yaw), 0, math.cos(yaw)]])
Rx = np.array([[1, 0, 0], [0, math.cos(el), -math.sin(el)], [0, math.sin(el), math.cos(el)]])
UV = V['uv'] / 65535.0
if mode == 't':
    TEX = np.load(sys.argv[1].replace('.bin', '_tex.npy')) / 255.0; TH, TW = TEX.shape[:2]
M = Rx @ Ry; Q = P @ M.T; NN = N @ M.T
S = 640; sx = (Q[:, 0] * 0.45 + 0.5) * S; sy = (0.5 - Q[:, 1] * 0.45) * S; z = Q[:, 2]
img = np.zeros((S, S, 3)); zb = np.full((S, S), -9.0)
L = np.array([-0.4, 0.6, 0.7]); L /= np.linalg.norm(L)
for a, b, c in T['i']:
    xs = np.array([sx[a], sx[b], sx[c]]); ys = np.array([sy[a], sy[b], sy[c]])
    x0, x1 = int(max(0, xs.min())), int(min(S - 1, xs.max())) + 1; y0, y1 = int(max(0, ys.min())), int(min(S - 1, ys.max())) + 1
    if x1 <= x0 or y1 <= y0: continue
    den = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
    if abs(den) < 1e-9: continue
    if CULL and den > 0: continue
    gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
    w0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / den
    w1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / den
    w2 = 1 - w0 - w1
    m = (w0 >= 0) & (w1 >= 0) & (w2 >= 0)
    if not m.any(): continue
    zz = w0 * z[a] + w1 * z[b] + w2 * z[c]
    sub = zb[y0:y1, x0:x1]; m &= zz > sub
    n = w0[..., None] * NN[a] + w1[..., None] * NN[b] + w2[..., None] * NN[c]
    n /= np.linalg.norm(n, axis=-1, keepdims=True) + 1e-9
    if mode == 'n': col = n * 0.5 + 0.5
    elif mode == 't':
        uvv = w0[..., None] * UV[a] + w1[..., None] * UV[b] + w2[..., None] * UV[c]
        tx = np.clip((uvv[..., 0] * TW).astype(int), 0, TW - 1); ty = np.clip((uvv[..., 1] * TH).astype(int), 0, TH - 1)
        col = TEX[ty, tx] * (0.35 + 0.65 * np.clip(n @ L, 0, 1))[..., None]
    elif mode == 'ao': col = np.repeat((w0 * AO[a] + w1 * AO[b] + w2 * AO[c])[..., None], 3, -1)
    else: col = np.repeat((0.15 + 0.85 * np.clip(n @ L, 0, 1))[..., None], 3, -1)
    sub[m] = zz[m]; img[y0:y1, x0:x1][m] = col[m]
Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).save(sys.argv[2])
