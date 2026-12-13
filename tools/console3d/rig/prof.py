# python3 prof.py hm.png x|y value lo hi : print height profile along a line
import sys, numpy as np
H = np.load(sys.argv[1] + '.npy'); X0, X1, Y0, Y1 = map(float, open(sys.argv[1] + '.ext').read().split())
ny, nx = H.shape; xs = np.linspace(X0, X1, nx); ys = np.linspace(Y1, Y0, ny)
ax, v, lo, hi = sys.argv[2], float(sys.argv[3]), float(sys.argv[4]), float(sys.argv[5])
if ax == 'x': i = np.argmin(abs(xs - v)); pts = [(y, H[j, i]) for j, y in enumerate(ys) if lo <= y <= hi]
else: j = np.argmin(abs(ys - v)); pts = [(x, H[j, i]) for i, x in enumerate(xs) if lo <= x <= hi]
step = max(1, len(pts) // 40)
print(' '.join('%.2f:%.2f' % p for p in pts[::step]))
