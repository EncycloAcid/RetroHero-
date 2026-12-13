# square up a model that was saved at an angle. The biggest mesh's thinnest axis becomes +z
# (the side its small parts sit on), its middle axis y (PCAUP=x,y,z hints the top edge, PCAFACE the face, PCABODY names the mesh).
# Then re-centres on the floor and runs rough.py.
import math, os, numpy as np
from mathutils import Vector, Matrix
bpy.context.view_layer.update()
_bn = os.environ.get('PCABODY')
_bodies = ms if _bn == '*' else [bpy.data.objects[_bn] if _bn else max(ms, key=lambda o: len(o.data.vertices))]
_body = _bodies[0]
_P = np.array([tuple(b.matrix_world @ v.co) for b in _bodies for v in list(b.data.vertices)[::max(1, len(_bodies) // 4)]])
_c = _P.mean(0); _w, _V = np.linalg.eigh(np.cov((_P - _c).T))
e3, e2 = _V[:, 0], _V[:, 1]
_hf = os.environ.get('PCAFACE')   # rough direction the face points in import coords
if _hf: _sgn = np.dot(e3, list(map(float, _hf.split(','))))
else:
    _oc = np.mean([tuple(sum((o.matrix_world @ Vector(c) for c in o.bound_box), Vector()) / 8) for o in ms if o is not _body], 0)
    _sgn = np.dot(_oc - _c, e3)
if _sgn < 0: e3 = -e3
_hu = os.environ.get('PCAUP')     # rough direction of the top edge (becomes +y, away from the viewer)
if _hu and np.dot(e2, list(map(float, _hu.split(',')))) < 0: e2 = -e2
if os.environ.get('PCAFLIP') == '1': e2 = -e2
e1 = np.cross(e2, e3)
R = Matrix(((*e1, 0), (*e2, 0), (*e3, 0), (0, 0, 0, 1)))
root.matrix_world = R @ root.matrix_world
bpy.context.view_layer.update()
_pts = [o.matrix_world @ v.co for o in ms if not o.hide_render for v in o.data.vertices]
_mn = Vector([min(p[i] for p in _pts) for i in range(3)]); _mx = Vector([max(p[i] for p in _pts) for i in range(3)])
root.matrix_world = Matrix.Translation(Vector((-(_mn.x + _mx.x) / 2, -(_mn.y + _mx.y) / 2, -_mn.z))) @ root.matrix_world
bpy.context.view_layer.update()
print('PCA dims', tuple(round(v, 3) for v in (_mx - _mn)), flush=True)
exec(open(os.path.join(os.path.dirname(os.environ['PYHOOK']), 'rough.py')).read())
