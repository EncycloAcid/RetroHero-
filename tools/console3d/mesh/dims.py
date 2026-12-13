# Proportion check: exported mesh bbox vs published console dimensions (W x D x H mm).
import sys, struct, numpy as np, json, os
REF = {'n64': (259.8, 190, 72.9), 'wii': (44, 215.4, 157), 'wiiu': (172, 268.5, 46), 'gc': (150, 161, 110),
       'dc': (190, 195.8, 75.5), 'saturn': (260, 230, 83), 'nes': (256, 203.2, 88.9), 'snes': (200, 242, 72),
       'psvita': (182, 83.5, 18.6), 'c64': (404, 216, 75), 'intellivision': (394, 229, 70), 'vectrex': (250, 300, 365)}
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out')
for id, (W, Dp, H) in REF.items():
    f = f'{D}/{id}.bin'
    if not os.path.exists(f): continue
    d = open(f, 'rb').read(); nv = struct.unpack_from('<i', d, 4)[0]; nm, nj, nl = struct.unpack_from('<3i', d, 12)
    o = 4 + 20 + 16 + nm * struct.calcsize('<IBffffB') + nj * struct.calcsize('<B3f2f') + nl * struct.calcsize('<3fI')
    P = np.frombuffer(d, '<i2', nv * 3 + 0, o) if False else np.frombuffer(d, np.dtype([('p', '<i2', 3), ('r', 'V9')]), nv, o)['p'] / 32767.0
    ext = P.max(0) - P.min(0)        # engine x width, y height, z depth
    m = np.array([ext[0], ext[2], ext[1]]); r = np.array([W, Dp, H])
    s = (m / m[0]) / (r / r[0])
    print(f'{id:7s} model W:D:H = 1 : {m[1]/m[0]:.3f} : {m[2]/m[0]:.3f}   real 1 : {Dp/W:.3f} : {H/W:.3f}   depth {100*(s[1]-1):+.0f}%  height {100*(s[2]-1):+.0f}%')
