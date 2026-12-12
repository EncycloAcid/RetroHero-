# backproj.py cam.json xf.json axis value "px,py" ... : photo pixel -> 3D point on plane axis=value (axis x|y|z)
import sys, json, numpy as np
C = json.load(open(sys.argv[1])); P = np.array(C['P']); W, H = C['w'], C['h']
X = json.load(open(sys.argv[2])); rb, pb = X['rb'], X['pb']
ax = 'xyz'.index(sys.argv[3]); val = float(sys.argv[4])
sx = (pb[2] - pb[0]) / (rb[2] - rb[0]); sy = (pb[3] - pb[1]) / (rb[3] - rb[1])
for s in sys.argv[5:]:
    px, py = map(float, s.split(','))
    rx = rb[0] + (px - pb[0]) / sx; ry = rb[1] + (py - pb[1]) / sy
    nx, ny = rx / W * 2 - 1, 1 - ry / H * 2
    A = np.array([P[0] - nx * P[3], P[1] - ny * P[3]])  # 2x4
    row = np.zeros(4); row[ax] = 1; row[3] = -val
    M = np.vstack([A, row]); sol = np.linalg.solve(M[:, :3], -M[:, 3])
    print(s, '->', ', '.join('%.2f' % v for v in sol))
