# python probe.py X.blend [objs[:filter]] [ray ox,oy,oz,dx,dy,dz ...]
import bpy, sys
from mathutils import Vector
a = sys.argv[1:]; bpy.ops.wm.open_mainfile(filepath=a[0]); sc = bpy.context.scene
R = bpy.data.objects.get('root')
def under(o):
    while o is not None:
        if o == R: return True
        o = o.parent
    return False
for o in sc.objects:
    if o.type == 'MESH' and (o.hide_render or o.is_holdout or (R and not under(o))): o.hide_viewport = True
bpy.context.view_layer.update(); dg = bpy.context.evaluated_depsgraph_get()
for s in a[1:]:
    if s.startswith('objs'):
        f = s[5:]
        for o in sc.objects:
            if o.type == 'MESH' and not o.hide_viewport and f in o.name:
                p = [o.matrix_world @ Vector(c) for c in o.bound_box]
                print('OBJ %-30s' % o.name[:30], ' '.join('%.2f..%.2f' % (min(q[i] for q in p), max(q[i] for q in p)) for i in range(3)))
    else:
        v = list(map(float, s.split(','))); hit, loc, n, *_ = sc.ray_cast(dg, Vector(v[:3]), Vector(v[3:]))
        print('RAY', s, '->', ('%.3f,%.3f,%.3f n %.2f,%.2f,%.2f' % (*loc, *n)) if hit else 'miss')
