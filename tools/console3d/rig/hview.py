# python3 hview.py hm.png : colourise heightmap with grid labels in world units
import sys, numpy as np
from PIL import Image, ImageDraw
H = np.load(sys.argv[1] + '.npy'); x0, x1, y0, y1 = map(float, open(sys.argv[1] + '.ext').read().split())
v = H[~np.isnan(H)]; lo, hi = np.percentile(v, 1), v.max()
g = np.clip((H - lo) / (hi - lo + 1e-9), 0, 1); g[np.isnan(H)] = 0
rgb = np.stack([np.clip(1.5 - abs(4 * g - 3), 0, 1), np.clip(1.5 - abs(4 * g - 2), 0, 1), np.clip(1.5 - abs(4 * g - 1), 0, 1)], -1)
rgb = (rgb * 255).astype(np.uint8); rgb[np.isnan(H)] = 0
im = Image.fromarray(rgb).resize((H.shape[1] * 2, H.shape[0] * 2), Image.NEAREST); d = ImageDraw.Draw(im)
W, Hh = im.size
def tick(a, b, n):
    import math; s = 10 ** math.floor(math.log10(abs(b - a) / 6)); return [s * k for k in range(math.ceil(min(a, b) / s), math.floor(max(a, b) / s) + 1)]
for t in tick(x0, x1, 6): px = (t - x0) / (x1 - x0) * W; d.line([(px, 0), (px, Hh)], fill=(255, 255, 255)); d.text((px + 2, 2), '%g' % t, fill=(255, 255, 255))
for t in tick(y0, y1, 6): py = (y1 - t) / (y1 - y0) * Hh; d.line([(0, py), (W, py)], fill=(255, 255, 255)); d.text((2, py + 2), '%g' % t, fill=(255, 255, 255))
d.text((W - 160, Hh - 14), 'h %.2f..%.2f' % (lo, hi), fill=(255, 255, 255))
im.save(sys.argv[1])
