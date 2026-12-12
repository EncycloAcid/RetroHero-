# Make a silhouette mask of a photo on a white background: python3 refmask.py photo.jpg out.npy
import sys, numpy as np
from PIL import Image, ImageFilter
from collections import deque
im = Image.open(sys.argv[1]).convert('RGB'); im.thumbnail((640, 640))
a = np.asarray(im).astype(int); h, w, _ = a.shape
bgc = np.median(np.concatenate([a[0], a[-1], a[:, 0], a[:, -1]]), axis=0)
diff = np.abs(a - bgc).sum(2)
tol = int(sys.argv[3]) if len(sys.argv) > 3 else 40
bg = np.zeros((h, w), bool); q = deque()
for y in range(h):
    for x in (0, w - 1): q.append((y, x))
for x in range(w):
    for y in (0, h - 1): q.append((y, x))
while q:
    y, x = q.popleft()
    if bg[y, x] or diff[y, x] > tol: continue
    bg[y, x] = True
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        yy, xx = y + dy, x + dx
        if 0 <= yy < h and 0 <= xx < w and not bg[yy, xx]: q.append((yy, xx))
m = ~bg
np.save(sys.argv[2], m); Image.fromarray((m * 255).astype(np.uint8)).save(sys.argv[2].replace('.npy', '.png'))
print(m.shape, m.mean())
