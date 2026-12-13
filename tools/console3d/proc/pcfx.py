# NEC PC-FX (1994). A tower about 13 x 27 x 25 cm, CD under a top lid. Built from Evan-Amos's photo.
import os, sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pk import *
wht = mat('wht', srgb('#dcdbd5'), 0.45, coat=0.08)
wht2 = mat('wht2', srgb('#cfcec8'), 0.5)
seam = mat('seam', srgb('#8e8d88'), 0.6)
hole = mat('hole', srgb('#1a1a1a'), 0.8)
ink = mat('ink', srgb('#5a5a5c'), 0.5)
W2, D2, H = 6.6, 13.5, 25.0
box('body', (2 * W2, 2 * D2, H), (0, 0, H / 2), wht, bevel=0.5, segs=4)
# Top: the CD lid with its seams and front step.
box('lid', (2 * W2 - 0.8, 2 * D2 - 4.0, 0.6), (0, 1.6, H + 0.2), wht2, bevel=0.25, segs=3)
box('lidseam', (2 * W2 - 0.6, 0.08, 0.7), (0, -0.4, H + 0.2), seam, bevel=0)
for i in range(7): box(f'lr{i}', (2 * W2 - 1.6, 0.08, 0.05), (0, 9.0 + i * 0.45, H + 0.52), seam, bevel=0)
box('topstep', (2 * W2 - 0.6, 3.2, 1.0), (0, -D2 + 1.7, H - 0.4), wht2, bevel=0.3, segs=3)
# Front: the raised column on the left with the PC-FX badge, the memory slot and the pad ports.
box('col', (4.6, 0.8, H - 1.6), (-W2 + 2.6, -D2 - 0.2, (H - 1.6) / 2 + 0.3), wht2, bevel=0.25, segs=3)
frontdecal('PC FX', -W2 + 2.6, -D2 - 0.62, H - 4.0, 0.7, ink, kind='bold')
box('badge', (1.4, 0.15, 1.4), (-W2 + 2.6, -D2 - 0.62, H - 5.8), mat('badge', srgb('#6a4aa0'), 0.35), bevel=0.05)
box('led', (0.3, 0.15, 0.3), (-W2 + 1.6, -D2 - 0.62, H - 8.0), mat('led', srgb('#40c040'), 0.3, emit=srgb('#40c040'), emit_strength=0.5), bevel=0.03)
for i in range(18): box(f'dot{i}', (0.18, 0.1, 0.18), (-W2 + 2.0 + (i % 3) * 0.6, -D2 - 0.62, H - 11.0 - (i // 3) * 0.6), hole, bevel=0)
box('port1', (1.8, 0.2, 1.4), (-W2 + 2.6, -D2 - 0.62, 3.4), hole, bevel=0.1)
box('portbay', (3.6, 0.1, 5.2), (-W2 + 2.6, -D2 - 0.6, 3.6), wht, bevel=0.1)
# Front right panel seam and the side vent grille of small square holes.
box('fseam', (0.08, 0.1, H - 2.0), (-W2 + 5.2, -D2 - 0.02, H / 2), seam, bevel=0)
for r in range(26):
    for c in range(14):
        if (r + c) % 2: continue
        box(f'v{r}_{c}', (0.1, 0.32, 0.32), (W2 + 0.02, -6.5 + c * 0.8, 4.5 + r * 0.6), hole, bevel=0)
box('sseam', (0.1, 0.08, H - 3.0), (W2 + 0.02, -9.0, H / 2), seam, bevel=0)
finish(target=(0, 0, 12), default_out='pcfx.png')
