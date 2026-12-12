# grid.py face.jpg out.jpg x0 x1 z0 z1 [step]: overlay a cm grid on a rectified face image (top = z1).
import sys
from PIL import Image, ImageDraw
f, out, x0, x1, z0, z1 = sys.argv[1], sys.argv[2], *map(float, sys.argv[3:7])
st = float(sys.argv[7]) if len(sys.argv) > 7 else 1.0
im = Image.open(f).convert('RGB'); d = ImageDraw.Draw(im); w, h = im.size
import math
x = math.ceil(x0 / st) * st
while x <= x1:
    u = (x - x0) / (x1 - x0) * w; d.line([(u, 0), (u, h)], fill=(0, 200, 255) if abs(x) > 1e-6 else (255, 0, 0), width=1); d.text((u + 2, 2), f'{x:g}', fill=(0, 120, 255)); x += st
z = math.ceil(z0 / st) * st
while z <= z1:
    v = (z1 - z) / (z1 - z0) * h; d.line([(0, v), (w, v)], fill=(0, 200, 255) if abs(z) > 1e-6 else (255, 0, 0), width=1); d.text((2, v + 2), f'{z:g}', fill=(0, 120, 255)); z += st
im.save(out, quality=92)
