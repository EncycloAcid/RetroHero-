# facedecal.py face.jpg S fx0 fz1 out.png key x0 x1 z0 z1 : cut printed artwork from a rectified face image (cm box), key it.
# key: red | blue | dark | light | any:<hex>
import sys, os, numpy as np
from PIL import Image
f, S, fx0, fz1, out, key = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]), float(sys.argv[4]), sys.argv[5], sys.argv[6]
x0, x1, z0, z1 = map(float, sys.argv[7:11])
im = Image.open(f).convert('RGB')
flat = im.crop((round((x0 - fx0) * S), round((fz1 - z1) * S), round((x1 - fx0) * S), round((fz1 - z0) * S)))
crisp = int(os.environ.get('CRISP', '2'))
ow, oh = flat.size
from PIL import ImageFilter
up = flat.resize((ow * crisp, oh * crisp), Image.LANCZOS)
bl = float(os.environ.get('BLUR', '0'))
a = np.asarray(up.filter(ImageFilter.GaussianBlur(bl * crisp)) if bl else up).astype(float)
r, g, b = a[..., 0], a[..., 1], a[..., 2]
if key == 'red': sig = r - np.maximum(g, b)
elif key == 'blue': sig = b - np.maximum(r, g)
elif key == 'dark': sig = -a.mean(2)
elif key == 'light': sig = a.mean(2)
elif key == 'sat': sig = a.max(2) - a.min(2) + 0.3 * a.mean(2)
else:
    c = np.array([int(key[4:][i:i + 2], 16) for i in (0, 2, 4)]); sig = -np.abs(a - c).sum(2)
lo_, hi_ = np.percentile(sig, float(os.environ.get('PLO', '50'))), np.percentile(sig, 99.7)
thr = lo_ + (hi_ - lo_) * float(os.environ.get('THR', '0.45'))
alpha = np.clip((sig - thr) / ((hi_ - lo_) * 0.06) + 0.5, 0, 1)
Image.fromarray(np.dstack([a, alpha * 255]).astype(np.uint8), 'RGBA').save(out)
Image.fromarray((alpha * 255).astype(np.uint8)).save(out.replace('.png', '_a.png'))
print(out, 'coverage', round(alpha.mean(), 3))
