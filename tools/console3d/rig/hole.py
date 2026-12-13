# python3 hole.py hm.png x0 x1 y0 y1 depth : bbox of cells inside box lower than (local max - depth)
import sys, numpy as np
H = np.load(sys.argv[1] + '.npy'); X0, X1, Y0, Y1 = map(float, open(sys.argv[1] + '.ext').read().split())
bx0, bx1, by0, by1, dep = map(float, sys.argv[2:7])
ny, nx = H.shape; xs = np.linspace(X0, X1, nx); ys = np.linspace(Y1, Y0, ny)
mx = (xs >= bx0) & (xs <= bx1); my = (ys >= by0) & (ys <= by1)
sub = H[np.ix_(my, mx)]; top = np.nanmax(sub)
m = (sub < top - dep) | np.isnan(sub)
yy, xx = np.nonzero(m); sx = xs[mx]; sy = ys[my]
print('top %.3f hole x %.2f..%.2f y %.2f..%.2f  floor %.2f' % (top, sx[xx.min()], sx[xx.max()], sy[yy.max()], sy[yy.min()], np.nanmin(sub)))
