# rectfix.py in.jpg out.jpg S x0 z1 "u,v"x4 "x,z"x4 : warp so 4 source pixels land on 4 target cm points (output same frame).
import sys, numpy as np
from PIL import Image
f, out, S, x0, z1 = sys.argv[1], sys.argv[2], *map(float, sys.argv[3:6])
src = [tuple(map(float, p.split(','))) for p in sys.argv[6:10]]
tgt = [tuple(map(float, p.split(','))) for p in sys.argv[10:14]]
dst = [((x - x0) * S, (z1 - z) * S) for x, z in tgt]
A, B = [], []
for (x, y), (u, v) in zip(src, dst):
    A.append([u, v, 1, 0, 0, 0, -x * u, -x * v]); B.append(x)
    A.append([0, 0, 0, u, v, 1, -y * u, -y * v]); B.append(y)
coef = np.linalg.solve(np.array(A), np.array(B))
im = Image.open(f).convert('RGB')
im.transform(im.size, Image.PERSPECTIVE, tuple(coef), Image.BICUBIC, fillcolor=(255, 255, 255)).save(out, quality=95)
