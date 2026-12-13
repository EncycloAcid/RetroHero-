# Crop every GameCube layer identically, scale to 720 wide, stack the lid frames into a strip.
import numpy as np, json, colorsys
from PIL import Image
D = '/home/user/RetroHero-/app/src/main/res/drawable-nodpi/'
names = ['gc_full', 'gc_body', 'gc_closed'] + [f'gc_lid_{a}' for a in (-100, -83, -67, -50, -33, -17, 0)]
ims = {n: Image.open(n + '.png').convert('RGBA') for n in names}
def bbox(im): return Image.fromarray((np.array(im)[..., 3] > 8).astype(np.uint8) * 255).getbbox()
bs = [bbox(ims[n]) for n in ['gc_full', 'gc_body', 'gc_closed']]
x0 = min(b[0] for b in bs) - 6; y0 = min(b[1] for b in bs) - 6; x1 = max(b[2] for b in bs) + 6; y1 = max(b[3] for b in bs) + 6
k = 720 / (x1 - x0); H = round((y1 - y0) * k)
print('crop', (x0, y0, x1, y1), 'scale', k, 'size 720x', H)
out = {n: ims[n].crop((x0, y0, x1, y1)).resize((720, H), Image.LANCZOS) for n in names}
for n, dst in [('gc_full', 'console_gc'), ('gc_body', 'console_gc_body'), ('gc_closed', 'console_gc_closed')]:
    out[n].save(D + dst + '.webp', quality=88, method=6)
lids = [out[f'gc_lid_{a}'] for a in (-100, -83, -67, -50, -33, -17, 0)]
lb = [bbox(l) for l in lids]
lx0 = min(b[0] for b in lb); ly0 = min(b[1] for b in lb); lx1 = max(b[2] for b in lb); ly1 = max(b[3] for b in lb)
fw, fh = lx1 - lx0, ly1 - ly0
strip = Image.new('RGBA', (fw, fh * 7))
for i, l in enumerate(lids): strip.paste(l.crop((lx0, ly0, lx1, ly1)), (0, i * fh))
strip.save(D + 'console_gc_lid.webp', quality=88, method=6)
print('LID_FRAMES x', lx0, 'y', ly0, 'w', fw, 'h', fh)
# map points from render pixels to 720 space
P = lambda x, y: ((x - x0) * k, (y - y0) * k)
cx, cy = P(599.5, (800.05 + 1055.7) / 2); rx = 200.6 * k; ry = 127.8 * k
print('bay frac cy', cy / H, 'rx', rx / 720, 'ry', ry / H, 'cx', cx / 720)
a = np.array(out['gc_closed']).reshape(-1, 4).astype(float) / 255
m = (a[:, 3] > 0.9) & (a[:, 2] > a[:, 1] + 0.15)
hs = [colorsys.rgb_to_hsv(*p[:3])[0] * 360 for p in a[m][::7]]
print('median hue', np.median(hs))
json.dump({'crop': [x0, y0, x1, y1], 'k': k, 'H': H}, open('work/gc_pack.json', 'w'))
