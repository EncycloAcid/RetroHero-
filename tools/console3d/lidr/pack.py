# Crop each disc console's lid layers alike, scale to 720 wide, write drawables + Kotlin rig numbers.
# python3 lidr/pack.py id [id...]
import os as _os
REPO = _os.environ.get('REPO', _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), '..', '..', '..'))
import sys, json, math, numpy as np
from PIL import Image
D = REPO + '/app/src/main/res/drawable-nodpi/'
# seat (world), disc radius (world), rim polygon (world xy outline + z), lid swap (lidOpen below which the lid is drawn over the disc), old LED (720 px of console_X.webp)
def rrect(x0, x1, y0, y1, r, n=6):
    cs = [(x1 - r, y1 - r, 0), (x0 + r, y1 - r, 90), (x0 + r, y0 + r, 180), (x1 - r, y0 + r, 270)]
    pts = []
    for cx, cy, a0 in cs:
        for i in range(n + 1):
            a = math.radians(a0 + 90 * i / n); pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts
def circ(cx, cy, r, n=32): return [(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n)) for i in range(n)]
SPEC = {
    'saturn': dict(seat=(0, -0.8, 5.3), R=6.0 / 1.14, rim=rrect(-7.0, 6.95, -7.15, 5.55, 2.5), rimz=6.0, el=40, led=(165, 298)),
    'dc': dict(seat=(0, 0.33, 9.25), R=6.0 / 0.71, rim=circ(0, 0.3, 11.5), rimz=9.5, el=40, led=(238, 338)),
    'segacd': dict(seat=(14.05, 0.95, 4.3), R=6.0, rim=rrect(6.85, 21.25, -6.85, 8.75, 1.1), rimz=5.05, el=34, led=(422, 251)),
}
def bbox(a): return Image.fromarray((np.array(a)[..., 3] > 8).astype(np.uint8) * 255).getbbox()
out = []
for id in sys.argv[1:]:
    sp = SPEC[id]
    ims = {n: Image.open(f'lidr/{id}_{n}.png').convert('RGBA') for n in ['open', 'body'] + [f'lid{i}' for i in range(7)]}
    closed = ims['body'].copy(); closed.alpha_composite(ims['lid6'])
    bs = [bbox(ims[n]) for n in ims]
    x0 = min(b[0] for b in bs) - 6; y0 = min(b[1] for b in bs) - 6; x1 = max(b[2] for b in bs) + 6; y1 = max(b[3] for b in bs) + 6
    k = 720 / (x1 - x0); H = round((y1 - y0) * k)
    cr = {n: im.crop((x0, y0, x1, y1)).resize((720, H), Image.LANCZOS) for n, im in ims.items()}
    cr['open'].save(D + f'console_{id}_open.webp', quality=88, method=6)
    cr['body'].save(D + f'console_{id}_body.webp', quality=88, method=6)
    lids = [cr[f'lid{i}'] for i in range(7)]
    lb = [bbox(l) for l in lids]
    lx0 = min(b[0] for b in lb); ly0 = min(b[1] for b in lb); lx1 = max(b[2] for b in lb); ly1 = max(b[3] for b in lb)
    fw, fh = lx1 - lx0, ly1 - ly0
    strip = Image.new('RGBA', (fw, fh * 7))
    for i, l in enumerate(lids): strip.paste(l.crop((lx0, ly0, lx1, ly1)), (0, i * fh))
    strip.save(D + f'console_{id}_lid.webp', quality=88, method=6)
    cam = json.load(open(f'lidr/{id}_open.png.cam.json')); P = np.array(cam['P']); W, Hh = cam['w'], cam['h']
    M = np.stack([k * (W / 2 * P[0] + (W / 2 - x0) * P[3]), k * (-Hh / 2 * P[1] + (Hh / 2 - y0) * P[3]), P[3]]); M = M / M[2, 3]
    # LED: closed composite vs old console_X.webp are the same view, so map by alpha bbox
    cc = closed.crop((x0, y0, x1, y1)).resize((720, H), Image.LANCZOS)
    nb = bbox(cc); old = Image.open(D + f'console_{id}.webp').convert('RGBA'); ob = bbox(old)
    sc = (nb[2] - nb[0]) / (ob[2] - ob[0])
    led = ((sp['led'][0] - ob[0]) * sc + nb[0], (sp['led'][1] - ob[1]) * sc + nb[1])
    cc.save(f'lidr/{id}_closed720.png')
    def proj(p):
        v = M @ np.array([p[0], p[1], p[2], 1.0]); return v[:2] / v[2]
    print(id, 'crop', (x0, y0, x1, y1), 'H', H, 'lid', (lx0, ly0, fw, fh), 'seat px', proj(sp['seat']), 'led', led, 'oldscale', sc)
    f = lambda v: f'{v:.6g}f'
    rim = ', '.join(f'{f(x)}, {f(y)}' for x, y in sp['rim'])
    out.append(f'''        "{id}" -> DiscRig(
            open = R.drawable.console_{id}_open, body = R.drawable.console_{id}_body, lid = R.drawable.console_{id}_lid,
            imgH = {H}f, lidFrame = floatArrayOf({lx0}f, {ly0}f, {fw}f, {fh}f),
            m = floatArrayOf({', '.join(f(v) for v in M.flatten())}),
            seat = floatArrayOf({', '.join(f(v) for v in sp['seat'])}), radius = {f(sp['R'])},
            rim = floatArrayOf({rim}), rimZ = {f(sp['rimz'])},
            lidOver = {f(sp['el'] / 75)}, led = floatArrayOf({f(led[0] / 720)}, {f(led[1] / H)}),
        )''')
open('lidr/rigs.kt.txt', 'w').write('\n'.join(out) + '\n')
