# ROOTRX=deg: tip the whole model about x (e.g. -90 lays a handheld whose face points -y onto its back),
# then re-centre it in x/y and put z min back on the floor. Then runs rough.py (ROUGH/VALMUL/TINT...).
import math, os
from mathutils import Vector, Matrix
_rx = float(os.environ.get('ROOTRX', '0'))
if _rx:
    root.matrix_world = Matrix.Rotation(math.radians(_rx), 4, 'X') @ root.matrix_world
    bpy.context.view_layer.update()
    _pts = [o.matrix_world @ Vector(c) for o in ms for c in o.bound_box]
    _mn = Vector([min(p[i] for p in _pts) for i in range(3)]); _mx = Vector([max(p[i] for p in _pts) for i in range(3)])
    root.matrix_world = Matrix.Translation(Vector((-(_mn.x + _mx.x) / 2, -(_mn.y + _mx.y) / 2, -_mn.z))) @ root.matrix_world
    bpy.context.view_layer.update()
    print('ROOTRX', _rx, 'dims', tuple(_mx - _mn), flush=True)
# DARKGLASS=obj1,obj2: give these objects their own near-black glossy screen material.
for _n in filter(None, os.environ.get('DARKGLASS', '').split(',')):
    _o = bpy.data.objects.get(_n)
    if not _o: print('DARKGLASS missing', _n); continue
    _m = bpy.data.materials.new('darkglass'); _m.use_nodes = True
    _b = _m.node_tree.nodes['Principled BSDF']
    _b.inputs['Base Color'].default_value = (0.012, 0.016, 0.014, 1); _b.inputs['Roughness'].default_value = 0.08
    _o.data.materials.clear(); _o.data.materials.append(_m)
exec(open(os.path.join(os.path.dirname(os.environ['PYHOOK']), 'rough.py')).read())
