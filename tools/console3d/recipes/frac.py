# frac.py render.png ROOTlx,ly,lz,s x,y,z[:name] ... : project import-coord points into the alpha-cropped render, as fractions
import sys, json, numpy as np
from PIL import Image
im = Image.open(sys.argv[1]); x0, y0, x1, y1 = im.getbbox()
c = json.load(open(sys.argv[1] + '.cam.json')); P = np.array(c['P']); W, H = c['w'], c['h']
lx, ly, lz, s = map(float, sys.argv[2].split(','))
print('crop', (x0, y0, x1, y1), 'aspect H/W', (y1 - y0) / (x1 - x0))
for a in sys.argv[3:]:
    p, _, nm = a.partition(':'); v = list(map(float, p.split(',')))
    q = P @ np.array([v[0] * s + lx, v[1] * s + ly, v[2] * s + lz, 1.0])
    px = (q[0] / q[3] + 1) / 2 * W; py = (1 - q[1] / q[3]) / 2 * H
    print(nm or p, 'frac', round((px - x0) / (x1 - x0), 4), round((py - y0) / (y1 - y0), 4))
