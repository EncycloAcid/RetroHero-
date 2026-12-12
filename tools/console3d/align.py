# Align a render (RGBA) onto a reference photo by silhouette bbox; write side-by-side, blend and crops.
# usage: python3 align.py photo render.png mask.npy outprefix [crop boxes as x0,y0,x1,y1 fractions of photo...]
import sys, numpy as np
from PIL import Image, ImageDraw
photo, rend, maskp, out = sys.argv[1:5]
crops = [tuple(map(float, c.split(','))) for c in sys.argv[5:]]
P = Image.open(photo).convert('RGB')
m = np.load(maskp); mh, mw = m.shape; sx = P.width / mw; sy = P.height / mh
ys, xs = np.nonzero(m); pb = (xs.min() * sx, ys.min() * sy, (xs.max() + 1) * sx, (ys.max() + 1) * sy)
R = Image.open(rend).convert('RGBA'); a = np.asarray(R)[:, :, 3] > 250
ys, xs = np.nonzero(a); rb = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
rc = R.crop(rb).resize((int(pb[2] - pb[0]), int(pb[3] - pb[1])), Image.LANCZOS)
canvas = Image.new('RGBA', P.size, (255, 255, 255, 255)); canvas.alpha_composite(rc, (int(pb[0]), int(pb[1])))
C = canvas.convert('RGB')
side = Image.new('RGB', (P.width * 2, P.height), 'white'); side.paste(P, (0, 0)); side.paste(C, (P.width, 0))
side.thumbnail((2000, 2000)); side.save(out + '_side.jpg', quality=90)
Image.blend(P, C, 0.5).save(out + '_blend.jpg', quality=90)
tiles = []
for (x0, y0, x1, y1) in crops:
    box = (int(x0 * P.width), int(y0 * P.height), int(x1 * P.width), int(y1 * P.height))
    a_, b_ = P.crop(box), C.crop(box)
    s = 640 / a_.width; a_ = a_.resize((640, int(a_.height * s))); b_ = b_.resize((640, int(b_.height * s)))
    t = Image.new('RGB', (1290, a_.height), 'white'); t.paste(a_, (0, 0)); t.paste(b_, (650, 0)); tiles.append(t)
if tiles:
    H = sum(t.height + 10 for t in tiles); S = Image.new('RGB', (1290, H), (40, 40, 40)); y = 0
    for t in tiles: S.paste(t, (0, y)); y += t.height + 10
    S.save(out + '_crops.jpg', quality=90)
import json
json.dump({'rb': [int(v) for v in rb], 'pb': [float(v) for v in pb], 'photo': [P.width, P.height]}, open(out + '_xf.json', 'w'))
print('ok')
