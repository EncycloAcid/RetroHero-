# pnp.py points.txt W H [init az,el,dist]: fit a Blender-style camera (az, el, roll, dist, lens, target xyz) to 3D<->pixel pairs.
# points.txt lines: X Y Z px py
import sys, numpy as np
pts = np.array([list(map(float, l.split())) for l in open(sys.argv[1]) if l.strip() and not l.startswith('#')])
W, H = float(sys.argv[2]), float(sys.argv[3])
X3, uv = pts[:, :3], pts[:, 3:5]
def proj(p, X):
    az, el, roll, dist, lens, tx, ty, tz = p
    a, e, r = np.radians([az, el, roll]); T = np.array([tx, ty, tz])
    pos = T + dist * np.array([np.sin(a) * np.cos(e), -np.cos(a) * np.cos(e), np.sin(e)])
    f = T - pos; f /= np.linalg.norm(f)
    rt = np.cross(f, [0, 0, 1]); rt /= np.linalg.norm(rt); up = np.cross(rt, f)
    rt, up = rt * np.cos(r) + up * np.sin(r), -rt * np.sin(r) + up * np.cos(r)
    d = X - pos; xc, yc, zc = d @ rt, d @ up, d @ f
    fp = lens / 36 * max(W, H)
    return np.c_[W / 2 + fp * xc / zc, H / 2 - fp * yc / zc]
import os
FREE = os.environ.get('FREE') == '1'
def res(p):
    if FREE:
        X = X3 * np.array([1, p[8], p[9] if os.environ.get('FREEH','1')=='1' else 1]); return (proj(p[:8], X) - uv).ravel()
    return (proj(p, X3) - uv).ravel()
init = [float(v) for v in (sys.argv[4].split(',') if len(sys.argv) > 4 else '25,30,150'.split(','))]
c = X3.mean(0)
best = None
for lens in (50, 80, 120, 200):
    p = np.array([init[0], init[1], 0, init[2], lens, *c] + ([1, 1] if FREE else []))
    lam = 1e-2
    for it in range(400):
        r = res(p); J = np.zeros((len(r), len(p)))
        for k in range(len(p)):
            dp = np.zeros(len(p)); dp[k] = 1e-4 * max(1, abs(p[k])); J[:, k] = (res(p + dp) - r) / dp[k]
        A = J.T @ J; g = J.T @ r
        step = np.linalg.solve(A + lam * np.diag(np.diag(A) + 1e-9), -g)
        pn = p + step
        if (res(pn) ** 2).sum() < (r ** 2).sum(): p, lam = pn, lam * 0.5
        else: lam *= 4
        if lam > 1e8: break
    e = np.sqrt((res(p) ** 2).reshape(-1, 2).sum(1))
    if best is None or e.mean() < best[1]: best = (p, e.mean(), e)
p, m, e = best
print('rms px %.2f  per-point %s' % (m, np.round(e, 1).tolist()))
print('CAM=' + ','.join('%.4f' % v for v in p))
