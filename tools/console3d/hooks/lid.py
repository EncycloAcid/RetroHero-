# Swingable top lid for disc consoles (Saturn, Dreamcast, Sega CD), in world units after ROOT.
# PREHOOK=file      : model hook to run first (fix_ior.py, rough.py, segacd.py ...)
# LIDSPLIT=obj,...  : meshes whose faces inside LIDRECT (world x0:x1:y0:y1:r:zmin) move into 'xlid'
# LIDGRAB=x0:x1:y0:y1:zmin : objects lying inside this box (world) join the lid
# LIDOBJ=name,...   : whole objects that are the lid
# LIDHINGE=y:z      : hinge axis along x; LIDDEG=deg (negative opens toward the back)
# LIDBAY=cx:cy:z:r[:x0:x1:y0:y1:corner] : disc well floor + spindle under the lid (rect floor if given)
import os, math, bpy, bmesh
from mathutils import Matrix, Vector
if os.environ.get('PREHOOK'): exec(open(os.environ['PREHOOK']).read())
bpy.context.view_layer.update()
_lid = []
def _bake_world(o):
    o.data = o.data.copy(); mw = o.matrix_world.copy(); o.parent = None; o.matrix_world = Matrix.Identity(4)
    o.data.transform(mw); o.data.update()
_rr = os.environ.get('LIDRECT')
for _n in filter(None, os.environ.get('LIDSPLIT', '').split(',')):
    o = bpy.data.objects.get(_n)
    if not o: print('LIDSPLIT missing', _n); continue
    x0, x1, y0, y1, r, zmin = map(float, _rr.split(':'))
    def _inside(c):
        if c.z < zmin or not (x0 <= c.x <= x1 and y0 <= c.y <= y1): return False
        dx = max(x0 + r - c.x, 0, c.x - (x1 - r)); dy = max(y0 + r - c.y, 0, c.y - (y1 - r))
        return dx * dx + dy * dy <= r * r
    _bake_world(o)
    c = o.copy(); c.data = o.data.copy(); c.name = 'xlid_' + _n; bpy.context.scene.collection.objects.link(c)
    for ob, keep in ((o, False), (c, True)):
        bm = bmesh.new(); bm.from_mesh(ob.data)
        dead = [f for f in bm.faces if _inside(f.calc_center_median()) != keep]
        bmesh.ops.delete(bm, geom=dead, context='FACES'); bm.to_mesh(ob.data); bm.free()
    print('LIDSPLIT', _n, len(c.data.polygons)); _lid.append(c)
for _n in filter(None, os.environ.get('LIDOBJ', '').split(',')):
    o = bpy.data.objects.get(_n)
    if o: _bake_world(o); _lid.append(o)
if os.environ.get('LIDGRAB'):
    x0, x1, y0, y1, zmin = map(float, os.environ['LIDGRAB'].split(':'))
    for o in list(bpy.context.scene.objects):
        if o.type not in ('MESH', 'FONT', 'CURVE') or o in _lid or o.hide_render: continue
        p = [o.matrix_world @ Vector(c) for c in o.bound_box]
        if min(q.z for q in p) >= zmin - 1e-3 and min(q.x for q in p) >= x0 - 1e-3 and max(q.x for q in p) <= x1 + 1e-3 \
           and min(q.y for q in p) >= y0 - 1e-3 and max(q.y for q in p) <= y1 + 1e-3:
            _lid.append(o)
    print('LIDGRAB', [o.name for o in _lid])
if os.environ.get('LIDBAY'):
    v = list(map(float, os.environ['LIDBAY'].split(':'))); cx, cy, z, r = v[:4]
    dark = mat('bay', srgb('#1b1c20'), 0.55); metal = mat('baymetal', srgb('#9a9ea6'), 0.3, metal=0.8); lens = mat('baylens', srgb('#3a4a8a'), 0.1)
    if len(v) > 4:
        x0, x1, y0, y1, cr = v[4:9]
        box('bay_floor', (x1 - x0, y1 - y0, 0.6), ((x0 + x1) / 2, (y0 + y1) / 2, z - 0.3), dark, bevel=min(cr, 0.29))
        bpy.ops.mesh.primitive_cylinder_add(vertices=96, radius=r, depth=0.05, location=(cx, cy, z + 0.01)); bpy.context.active_object.name = 'bay_ring'
        bpy.context.active_object.data.materials.append(mat('bayring', srgb('#2a2b30'), 0.45))
    else:
        bpy.ops.mesh.primitive_cylinder_add(vertices=96, radius=r, depth=0.4, location=(cx, cy, z - 0.2)); bpy.context.active_object.name = 'bay_floor'
        bpy.context.active_object.data.materials.append(dark)
    bpy.ops.mesh.primitive_cylinder_add(vertices=48, radius=r * 0.16, depth=0.5, location=(cx, cy, z + 0.05)); s_ = bpy.context.active_object; s_.name = 'bay_spindle'; s_.data.materials.append(metal)
    bpy.ops.mesh.primitive_cylinder_add(vertices=32, radius=r * 0.07, depth=0.2, location=(cx, cy - r * 0.55, z + 0.02)); l_ = bpy.context.active_object; l_.name = 'bay_lens'; l_.data.materials.append(lens)
_h = os.environ.get('LIDHINGE')
if _h and _lid:
    hy, hz = map(float, _h.split(':')); a = math.radians(float(os.environ.get('LIDDEG', '0')))
    M = Matrix.Translation((0, hy, hz)) @ Matrix.Rotation(a, 4, 'X') @ Matrix.Translation((0, -hy, -hz))
    for o in _lid: o.matrix_world = M @ o.matrix_world
open(os.environ.get('LIDNAMES', '/dev/null'), 'w').write('\n'.join(o.name for o in _lid))
bpy.context.view_layer.update()
