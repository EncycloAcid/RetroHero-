import json, math, numpy as np, sys
c = json.load(open('gc_full.png.cam.json')); P = np.array(c['P'])
R = json.load(open('work/gc_cam.json'))['root']
def pr(p):
    w = np.array([R[1][i]*p[i] + R[0][i] for i in range(3)] + [1.0])
    q = P @ w; return (q[0]/q[3]+1)/2*1200, (1-q[1]/q[3])/2*1500
pts = [pr((0.005 + 0.47*math.cos(t), -0.105 + 0.47*math.sin(t), 1.075)) for t in np.linspace(0, 2*math.pi, 73)]
xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
print('bay x', min(xs), max(xs), 'y', min(ys), max(ys), 'centre', pr((0.005, -0.105, 1.075)))
for n, p in [('spindle', (0.005, -0.105, 1.125))] + [(a, tuple(map(float, a.split(',')))) for a in sys.argv[1:]]:
    print(n, pr(p))
