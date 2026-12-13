# blender -b X.blend --python rig/hmap.py -- out.png [axis]  : ray-cast heightmap of visible meshes
import bpy, sys, numpy as np
from mathutils import Vector
a = sys.argv[1:]; bpy.ops.wm.open_mainfile(filepath=a[0]); out = a[1]; ax = a[2] if len(a) > 2 else 'z'
sc = bpy.context.scene; dg = bpy.context.evaluated_depsgraph_get()
R = bpy.data.objects.get('root')
def under(o):
    while o is not None:
        if o == R: return True
        o = o.parent
    return False
ms = [o for o in sc.objects if o.type == 'MESH' and not o.hide_render and not o.is_holdout and (under(o) if R else True) and 'floor' not in o.name.lower() and 'sweep' not in o.name.lower()]
pts = [o.matrix_world @ Vector(c) for o in ms for c in o.bound_box]
mn = [min(p[i] for p in pts) for i in range(3)]; mx = [max(p[i] for p in pts) for i in range(3)]
print('WBBOX', [round(v, 3) for v in mn], [round(v, 3) for v in mx])
hide = [o for o in sc.objects if o.type == 'MESH' and o not in ms]
for o in hide: o.hide_viewport = True
bpy.context.view_layer.update(); dg = bpy.context.evaluated_depsgraph_get()
N = 400
if ax == 'z':   # look down
    xs = np.linspace(mn[0], mx[0], N); ys = np.linspace(mx[1], mn[1], int(N * (mx[1] - mn[1]) / (mx[0] - mn[0])))
    H = np.full((len(ys), len(xs)), np.nan)
    for j, y in enumerate(ys):
        for i, x in enumerate(xs):
            hit, loc, *_ = sc.ray_cast(dg, Vector((x, y, mx[2] + 1)), Vector((0, 0, -1)))
            if hit: H[j, i] = loc.z
    ext = (mn[0], mx[0], mn[1], mx[1])
elif ax == 'y':  # look from front (-y) toward +y : depth map
    xs = np.linspace(mn[0], mx[0], N); zs = np.linspace(mx[2], mn[2], int(N * (mx[2] - mn[2]) / (mx[0] - mn[0])))
    H = np.full((len(zs), len(xs)), np.nan)
    for j, z in enumerate(zs):
        for i, x in enumerate(xs):
            hit, loc, *_ = sc.ray_cast(dg, Vector((x, mn[1] - 1, z)), Vector((0, 1, 0)))
            if hit: H[j, i] = loc.y
    ext = (mn[0], mx[0], mn[2], mx[2])
elif ax == 'Y':  # look from back (+y) toward -y
    xs = np.linspace(mx[0], mn[0], N); zs = np.linspace(mx[2], mn[2], int(N * (mx[2] - mn[2]) / (mx[0] - mn[0])))
    H = np.full((len(zs), len(xs)), np.nan)
    for j, z in enumerate(zs):
        for i, x in enumerate(xs):
            hit, loc, *_ = sc.ray_cast(dg, Vector((x, mx[1] + 1, z)), Vector((0, -1, 0)))
            if hit: H[j, i] = -loc.y
    ext = (mx[0], mn[0], mn[2], mx[2])
np.save(out + '.npy', H); open(out + '.ext', 'w').write(' '.join(map(str, ext)))
