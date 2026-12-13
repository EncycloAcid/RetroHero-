# Copy exported meshes into the app: assets/console3d/<id>.bin + <id>.webp + <id>_mask.png
#   python3 mesh/install.py id [id...]
# The mask marks the texels of shell-plastic faces (material roles PRIMARY/SECONDARY_SHELL): editions
# recolour only those, so screens, labels and buttons keep their colours.
import sys, os, shutil, struct, numpy as np
from PIL import Image, ImageDraw, ImageFilter
REPO = os.environ.get('REPO', os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..'))
D = os.path.join(REPO, 'app/src/main/assets/console3d'); os.makedirs(D, exist_ok=True)
SRC = os.environ.get('MESH_OUT', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out'))
def shell_mask(binf, W, H):
    d = open(binf, 'rb').read(); o = 4
    nv, nt, nm, nj, nl = struct.unpack_from('<5i', d, o); o += 36
    roles = []
    for i in range(nm):
        roles.append(struct.unpack_from('<IBffffB', d, o)[1]); o += struct.calcsize('<IBffffB')
    o += nj * struct.calcsize('<B3f2f') + nl * struct.calcsize('<3fI')
    V = np.frombuffer(d, np.dtype([('p', '<i2', 3), ('n', 'i1', 3), ('uv', '<u2', 2), ('ao', 'u1'), ('part', 'u1')]), nv, o); o += nv * V.dtype.itemsize
    T = np.frombuffer(d, np.dtype([('i', '<u4' if nv > 65535 else '<u2', 3), ('m', 'u1'), ('pt', 'u1')]), nt, o)
    uv = V['uv'] / 65535.0
    im = Image.new('L', (W, H), 0); dr = ImageDraw.Draw(im)
    for (a, b, c), m in zip(T['i'], T['m']):
        if roles[m] in (0, 1):
            dr.polygon([(uv[k][0] * W, uv[k][1] * H) for k in (a, b, c)], fill=255)
    return im.filter(ImageFilter.MaxFilter(5))
LIFT = {'vectrex': 22, 'channelf': 12, 'zxspectrum': 16}
for id in sys.argv[1:]:
    shutil.copy(f'{SRC}/{id}.bin', f'{D}/{id}.bin')
    tex = np.load(f'{SRC}/{id}_tex.npy')
    if id in LIFT:   # pure-black sources would render as a hole: lift the black level to dark plastic
        tex = (LIFT[id] + tex.astype(np.float32) * (255 - LIFT[id]) / 255).astype(np.uint8)
    Image.fromarray(tex).save(f'{D}/{id}.webp', quality=86, method=6)
    m = shell_mask(f'{SRC}/{id}.bin', tex.shape[1], tex.shape[0])
    m.convert('1').save(f'{D}/{id}_mask.png', optimize=True)
    print(id, os.path.getsize(f'{D}/{id}.bin') // 1024, 'KB +', os.path.getsize(f'{D}/{id}.webp') // 1024, 'KB + mask',
          os.path.getsize(f'{D}/{id}_mask.png') // 1024, 'KB', f'shell {np.mean(np.asarray(m) > 0):.2f}')
