# sbs.py photo render out [crop x0,y0,x1,y1 fractions...]: unscaled side-by-side (render already at photo size) + crops
import sys
from PIL import Image
a = Image.open(sys.argv[1]).convert('RGB'); r = Image.open(sys.argv[2]).convert('RGBA')
b = Image.new('RGBA', r.size, (255, 255, 255, 255)); b.alpha_composite(r); b = b.convert('RGB').resize(a.size)
rows = [(0, 0, 1, 1)] + [tuple(map(float, c.split(','))) for c in sys.argv[4:]]
outs = []
for x0, y0, x1, y1 in rows:
    box = (int(x0 * a.width), int(y0 * a.height), int(x1 * a.width), int(y1 * a.height))
    pa, pb = a.crop(box), b.crop(box); s = 1000 / pa.width
    pa = pa.resize((1000, int(pa.height * s))); pb = pb.resize((1000, int(pb.height * s)))
    row = Image.new('RGB', (2010, pa.height), (255, 255, 255)); row.paste(pa, (0, 0)); row.paste(pb, (1010, 0)); outs.append(row)
H = sum(o.height + 10 for o in outs); c = Image.new('RGB', (2010, H), (40, 40, 40)); y = 0
for o in outs: c.paste(o, (0, y)); y += o.height + 10
c.save(sys.argv[3], quality=90)
