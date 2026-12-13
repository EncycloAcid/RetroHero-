# circ.py render.png root cx,cy,z,r [..] : overlay projected circles on the alpha-cropped render (720 wide) -> hh/circ.jpg, print bbox in 720 px
import sys, json, numpy as np
from PIL import Image, ImageDraw
im = Image.open(sys.argv[1]).convert('RGBA'); x0, y0, x1, y1 = im.getbbox()
c = json.load(open(sys.argv[1] + '.cam.json')); P = np.array(c['P']); W, H = c['w'], c['h']
lx, ly, lz, s = map(float, sys.argv[2].split(','))
cr = im.crop((x0, y0, x1, y1)); k = 720 / (x1 - x0); cr = cr.resize((720, round((y1 - y0) * k)))
bg = Image.new('RGB', cr.size, (120, 120, 128)); bg.paste(cr, (0, 0), cr); d = ImageDraw.Draw(bg)
def pr(v):
    q = P @ np.array([v[0] * s + lx, v[1] * s + ly, v[2] * s + lz, 1.0])
    return (((q[0] / q[3] + 1) / 2 * W - x0) * k, ((1 - q[1] / q[3]) / 2 * H - y0) * k)
for a in sys.argv[3:]:
    if a.startswith('p'):
        x, y, z = map(float, a[1:].split(',')); p = pr((x, y, z)); d.ellipse([p[0]-4, p[1]-4, p[0]+4, p[1]+4], outline=(0, 255, 0)); print('pt', a, [round(t, 1) for t in p]); continue
    cx, cy, z, r = map(float, a.split(','))
    pts = [pr((cx + r * np.cos(t), cy + r * np.sin(t), z)) for t in np.linspace(0, 2 * np.pi, 120)]
    d.line(pts + [pts[0]], fill=(255, 0, 0), width=1)
    xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
    print(a, 'bbox', round(min(xs)), round(min(ys)), round(max(xs)), round(max(ys)), 'imgH', bg.size[1])
bg.save('hh/circ.jpg')
