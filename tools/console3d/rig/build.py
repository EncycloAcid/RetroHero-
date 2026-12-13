# Builds per-console insertion rigs: render camera -> drawable pixel matrix, slot frame, media size, path.
# python3 rig/build.py [check]   (run in r3d/)
import os as _os
REPO = _os.environ.get('REPO', _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), '..', '..', '..'))
import json, sys, numpy as np
from PIL import Image, ImageDraw
D = REPO + '/app/src/main/res/drawable-nodpi/'
X, Y, Z = np.eye(3)
def nz(v): v = np.array(v, float); return v / np.linalg.norm(v)
TOP = dict(V=Z, N=-Y)                       # top loader, label to the front
BACKUP = dict(V=Z, N=Y)                     # handheld rear slot, upright, label to the back
EDGE_DOWN = dict(V=Y, N=-Z)                 # face-up handheld, card into the +y edge, label down
# id: render, crop (None = alpha bbox), k = cm per world unit, open = slot opening point, frame, w/th/ins in cm,
#     path = approach offsets of the leading edge (cm, world axes) before it reaches the opening, front/behind
R = {
 'genesis': dict(r='gen_t1.png', crop=(42, 95, 1398, 1005), k=1, open=(0, 3.2, 3.87), **TOP, w=11.0, th=1.5, ins=3.0, path=[(0, -2, 13)], front=1, led=(0.5, 0.69)),
 'snes':    dict(r='snes_f.png', crop=(212, 17, 1227, 902), k=2.0, open=(0, 0.95, 3.64), **TOP, w=13.4, th=2.0, ins=3.5, path=[(0, -2, 12)], front=1, led=(0.099, 0.878)),
 'n64':     dict(r='n64_f.png', crop=(32, 47, 1407, 852), k=2.74, open=(0, 1.05, 1.78), **TOP, w=11.6, th=1.8, ins=3.6, path=[(0, -2, 11)], front=1, led=(0.5, 0.971)),
 'nes':     dict(r='nes_t3.png', crop=(42, 33, 1398, 917), k=1, open=(-2.1, -9.85, 7.6), V=-Y, N=Z, w=12.0, th=2.0, ins=14.3, path=[(0, -11, 0)], front=1, led=(0.151, 0.893)),
 'switch':  dict(r='sw_f.png', crop=(34, 98, 1406, 703), k=1.66, open=(3.8, -0.03, 6.10), **BACKUP, w=2.1, th=0.33, ins=3.1, path=[(0, -1.5, 6)], front=1, led=None),
 'sms':     dict(r='hh/sms_f.png', k=1, open=(6.35, 3.85, 6.9), **TOP, w=9.4, th=1.5, ins=3.0, path=[(0, -2, 10)], front=1, led=(0.115, 0.465)),
 'atari2600': dict(r='hh/a26_f.png', k=1, open=(0, 4.0, 7.35), **TOP, clipn=(0, -0.5, 0.866), w=8.2, th=2.0, ins=4.0, path=[(0, -2, 12)], front=1, led=(0.31, 0.165)),
 'atari7800': dict(r='hh/a78_f.png', k=1, open=(0.6, 0.8, 5.8), **TOP, w=8.2, th=2.0, ins=4.0, path=[(0, -2, 12)], front=1, led=(0.088, 0.477)),
 'coleco':  dict(r='hh/col_f.png', k=1, open=(5.6, -5.1, 5.65), **TOP, w=6.8, th=1.8, ins=4.0, path=[(0, -2, 12)], front=1, led=(0.40, 0.475)),
 'jaguar':  dict(r='hh/jag_f.png', k=1, open=(0, 7.6, 6.0), **TOP, w=10.8, th=1.9, ins=3.5, path=[(0, -2, 12)], front=1, led=(0.337, 0.653)),
 'neogeo':  dict(r='hh/neo_f.png', k=1, open=(0, 3.7, 6.15), **TOP, w=19.0, th=1.6, ins=5.0, path=[(0, -2, 15)], front=1, led=(0.18, 0.32)),
 '32x':     dict(r='hh/x32_f.png', k=1, open=(0, 5.55, 9.2), **TOP, w=11.0, th=1.0, ins=3.0, path=[(0, -2, 12)], front=1, led=(0.186, 0.61)),
 'vb':      dict(r='hh/vb_f.png', k=1, open=(0, -2.8, 12.5), V=-Z, N=-Y, w=7.58, th=0.66, ins=5.3, path=[(0, -3, -7)], front=1, led=(0.092, 0.303)),
 'pce':     dict(r='hh/pce_f.png', k=1, open=(0, 1.0, 3.2), V=-Y, N=Z, flip=1, walls=[((3.25, 0, 3.7), (0, 1, 0))], w=5.4, th=0.2, ins=5.0, path=[(0, -1.5, 4), (0, -0.5, 0.05)], front=1, led=(0.086, 0.655)),
 'gb':      dict(r='hh/gb_f.png', k=1, open=(-0.11, 1.3, 14.8), **BACKUP, w=5.7, th=0.8, ins=4.3, path=[(0, 1.5, 7)], front=0, led=(0.113, 0.249)),
 'gbc':     dict(r='hh/gbc_f.png', k=1, open=(0, 0.27, 13.36), **BACKUP, clipz=11.2, w=5.7, th=0.8, ins=4.3, path=[(0, 1.5, 7)], front=0, led=(0.100, 0.183)),
 'gba':     dict(r='hh/gba_f.png', k=1.09, open=(0, 0.4, 8.83), **BACKUP, w=5.75, th=0.8, ins=2.3, path=[(0, 1.5, 5)], front=0, led=(0.800, 0.290)),
 'nds':     dict(r='hh/nds_f.png', k=1.19, open=(0, 0.51, 0.8), **EDGE_DOWN, w=3.5, th=0.38, ins=3.3, path=[(0, 3, 6), (0, 3, 0)], front=0, led=(0.825, 0.578)),
 '3ds':     dict(r='hh/3ds_g.png', k=1.09, open=(0, 0.83, 3.3), **EDGE_DOWN, w=3.5, th=0.38, ins=3.3, path=[(0, 3, 7), (0, 3, 0)], front=0, led=(0.686, 0.970)),
 'gg':      dict(r='hh/gg_f.png', k=1, open=(0, 5.6, 1.6), **EDGE_DOWN, w=6.6, th=1.0, ins=4.5, path=[(0, 3, 6), (0, 3, 0)], front=0, led=(0.288, 0.277)),
 'ngp':     dict(r='hh/ngp_f.png', k=1, open=(0.4, 4.35, 1.25), **EDGE_DOWN, w=4.6, th=0.8, ins=4.0, path=[(0, 3, 5), (0, 3, 0)], front=0, led=(0.314, 0.094)),
 'ws':      dict(r='hh/ws_f.png', k=1, open=(0.6, 3.7, 1.15), **EDGE_DOWN, w=4.3, th=0.8, ins=3.5, path=[(0, 3, 5), (0, 3, 0)], front=0, led=(0.75, 0.62)),
 'lynx':    dict(r='hh/lynx_f.png', k=1.47, open=(6.2, 3.6, 1.5), V=Y, N=Z, w=5.9, th=0.4, ins=4.5, path=[(0, 3, 6), (0, 3, 0)], front=0, led=(0.31, 0.335)),
 'psp':     dict(r='hh/psp_f.png', k=1.01, open=None, w=6.4, th=0.42, ins=0, front=0, led=(0.966, 0.632)),
}
# PSP: UMD seat in the back door of the leaning (45 deg) body; it comes in from behind.
_up = nz((0, 0.707, 0.707)); _nb = nz((0, 0.707, -0.707)); _c = np.array((0, -0.12, 3.0)) + _nb * 0.45
R['psp'].update(V=_up, N=_nb, edge=_c - _up * 3.25, path=[tuple(_nb * 4 + _up * 10), tuple(_nb * 3 + _up * 1)], noclip=1)
ASPECT = {'genesis': 1.32, 'snes': 1.36, 'n64': 1.24, 'nes': 0.86, 'switch': 0.68, 'sms': 1.57, 'atari2600': 0.86, 'atari7800': 0.86, 'coleco': 0.86,
          'jaguar': 1.22, 'neogeo': 1.30, '32x': 1.32, 'vb': 1.11, 'pce': 0.68, 'gb': 0.88, 'gbc': 0.88, 'gba': 1.56, 'nds': 0.9, '3ds': 0.9,
          'gg': 0.97, 'ngp': 0.88, 'ws': 0.88, 'lynx': 1.03, 'psp': 1.0}

def matrix(r, crop, Hd):
    c = json.load(open(r + '.cam.json')); P = np.array(c['P']); W, H = c['w'], c['h']
    if crop is None: crop = Image.open(r).getbbox()
    x0, y0, x1, y1 = crop; kx = 720 / (x1 - x0); ky = Hd / (y1 - y0)
    M = np.stack([kx * (W / 2 * P[0] + (W / 2 - x0) * P[3]), ky * (-H / 2 * P[1] + (H / 2 - y0) * P[3]), P[3]])
    return M / M[2, 3], crop

def rig(id_):
    s = R[id_]; d = Image.open(D + 'console_%s.webp' % id_); Hd = d.height
    M, crop = matrix(s['r'], s.get('crop'), Hd)
    k = s['k']; V = nz(s['V']); N = nz(s['N']); U = np.cross(V, N)
    if s.get('open') is not None:
        o = np.array(s['open'], float); edge = o - V * s['ins'] / k
        cp, cn = o, (nz(s['clipn']) if 'clipn' in s else V)
        if 'clipz' in s: cp, cn = np.array((o[0], o[1], s['clipz'])), Z
    else:
        edge = np.array(s['edge']); cp, cn = edge, V
    path = [np.array(p, float) / k for p in s['path']]
    # Extra clip planes: each wall's top edge seen from the camera hides what lies under its sight plane.
    c = json.load(open(s['r'] + '.cam.json')); P = np.array(c['P']); C = np.linalg.svd(P[[0, 1, 3]])[2][-1]; C = C[:3] / C[3]
    planes = [(np.array(cp, float), np.array(cn, float))]
    for e0, dd in s.get('walls', []):
        e0 = np.array(e0, float); n = nz(np.cross(np.array(dd, float), C - e0))
        if np.dot(n, Z) < 0: n = -n
        planes.append((e0, n))
    if s.get('open') is not None: path = [p + V * s['ins'] / k for p in path] + [V * s['ins'] / k]   # offsets of the leading edge from its seat
    return dict(id=id_, M=M, H=Hd, k=k, U=U, V=V, N=N, edge=edge, clipP=np.array(cp), clipN=np.array(cn), planes=planes, path=path, s=s, crop=crop, C=C)

def proj(M, p): q = M @ np.append(p, 1); return q[:2] / q[2]

def box(r, off, aspect):
    s = r['s']; k = r['k']; w = s['w'] / k; h = w / aspect; t = s['th'] / k
    e = r['edge'] + off
    pts = []
    for a in (-1, 1):
        for b in (0, 1):
            for c in (-1, 1): pts.append(e + r['U'] * a * w / 2 + r['V'] * b * h + r['N'] * c * t / 2)
    return pts

def check(ids):
    tiles = []
    for i in ids:
        r = rig(i); d = Image.open(D + 'console_%s.webp' % i).convert('RGBA')
        bg = Image.new('RGBA', (d.width, d.height + 300), (90, 90, 100, 255)); bg.alpha_composite(d, (0, 300)); dr = ImageDraw.Draw(bg)
        def P(p): x, y = proj(r['M'], p); return (x, y + 300)
        for off, col in ((np.zeros(3), (0, 255, 0)), (r['path'][0], (255, 60, 60))) + tuple((p, (255, 200, 0)) for p in r['path'][1:-1]):
            b = box(r, off, ASPECT[i]); q = [P(p) for p in b]
            for a_, b_ in ((0, 1), (2, 3), (4, 5), (6, 7), (0, 2), (1, 3), (4, 6), (5, 7), (0, 4), (1, 5), (2, 6), (3, 7)): dr.line([q[a_], q[b_]], fill=col, width=2)
            # label-face marker: top edge of front face
            fa = r['edge'] + off + r['N'] * r['s']['th'] / r['k'] / 2
            dr.ellipse([P(fa)[0] - 4, P(fa)[1] - 4, P(fa)[0] + 4, P(fa)[1] + 4], fill=col)
        c = P(r['clipP']); dr.ellipse([c[0] - 5, c[1] - 5, c[0] + 5, c[1] + 5], outline=(0, 200, 255), width=2)
        dr.text((6, 6), i, fill=(255, 255, 255)); tiles.append(bg.resize((360, round(bg.height / 2))))
    W = 4; rows = [tiles[j:j + W] for j in range(0, len(tiles), W)]
    Ht = [max(t.height for t in row) for row in rows]
    sheet = Image.new('RGB', (360 * W, sum(Ht)), (40, 40, 44)); y = 0
    for row, h in zip(rows, Ht):
        for j, t in enumerate(row): sheet.paste(t, (j * 360, y))
        y += h
    sheet.save('rig/check.jpg', quality=85)

if __name__ == '__main__':
    ids = sys.argv[2].split(',') if len(sys.argv) > 2 else list(R)
    if sys.argv[1] == 'check': check(ids)

RES = {'genesis': 'console_genesis'}
def kt(ids):
    f = lambda v: ', '.join('%.6gf' % x for x in np.ravel(v))
    out = ['// Generated by tools/console3d/rig/build.py from the renders\' cameras. Do not edit by hand.',
           'package com.retrohero.app.ui.components', '',
           'internal object MediaRigs {', '    fun of(console: String): MediaRig? = when (console) {']
    for i in ids:
        r = rig(i); s = r['s']; led = s.get('led')
        pl = ', '.join('floatArrayOf(%s, %s)' % (f(p), f(n)) for p, n in r['planes']) if not s.get('noclip') else ''
        out.append('        "%s" -> MediaRig(' % i)
        out.append('            imgH = %df, m = floatArrayOf(%s),' % (r['H'], f(r['M'])))
        out.append('            k = %gf, u = floatArrayOf(%s), v = floatArrayOf(%s), n = floatArrayOf(%s),' % (r['k'], f(r['U']), f(r['V']), f(r['N'])))
        out.append('            edge = floatArrayOf(%s), path = listOf(%s),' % (f(r['edge']), ', '.join('floatArrayOf(%s)' % f(p) for p in r['path'])))
        out.append('            clip = listOf(%s),' % pl)
        out.append('            widthCm = %gf, thickCm = %gf, front = %s, flipLabel = %s, led = %s,' % (s['w'], s['th'], 'true' if s['front'] else 'false',
                   'true' if s.get('flip') else 'false', ('floatArrayOf(%gf, %gf)' % tuple(led)) if led else 'null'))
        out.append('        )')
    out += ['        else -> null', '    }', '}', '']
    open(REPO + '/app/src/main/java/com/retrohero/app/ui/components/MediaRigs.kt', 'w').write('\n'.join(out))
if __name__ == '__main__' and sys.argv[1] == 'kt': kt([i for i in R if i != 'psp'])
