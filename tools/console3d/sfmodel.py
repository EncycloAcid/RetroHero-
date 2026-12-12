# sfmodel.py: render a downloaded glTF console model through the kit's studio/camera pipeline.
# env: GLTF=path, SCALE=sx,sy,sz (after normalising), ROTZ=deg, plus the usual kit env (CAM, FIT, OUT, S, RX, RY...)
import os, sys, math; sys.path.insert(0, '.')
from kit import *
from mathutils import Vector
sc = reset()
bpy.ops.import_scene.gltf(filepath=os.environ['GLTF'])
ms = [o for o in sc.objects if o.type == 'MESH']
for pat in filter(None, os.environ.get('HIDE', '').split(',')):
    for o in ms:
        if pat in o.name: o.hide_render = True
ms = [o for o in ms if not o.hide_render]
# RECOLOR=mat:hex[:rough],... replaces a material's base colour (texture unlinked)
for spec in filter(None, os.environ.get('RECOLOR', '').split(',')):
    p = spec.split(':'); m = bpy.data.materials.get(p[0])
    if not m: print('no material', p[0]); continue
    b_ = m.node_tree.nodes.get('Principled BSDF')
    for l in list(m.node_tree.links):
        if l.to_socket == b_.inputs['Base Color']: m.node_tree.links.remove(l)
    b_.inputs['Base Color'].default_value = (*srgb(p[1]), 1)
    if len(p) > 2: 
        for l in list(m.node_tree.links):
            if l.to_socket == b_.inputs['Roughness']: m.node_tree.links.remove(l)
        b_.inputs['Roughness'].default_value = float(p[2])
# CUTOBJ=name:axis:gt|lt:value,...  deletes a mesh's vertices past a plane (import coords).
# ROTOBJ=name:px:py:pz:axis:deg[:axis:gt|lt:val],... rotates a mesh (or only its verts past a plane) about a hinge through (px,py,pz).
import bmesh
from mathutils import Matrix
def _bake(o):
    if o.get('_baked'): return
    o.data = o.data.copy(); o.data.transform(o.matrix_world)
    o.parent = None; o.matrix_world = Matrix.Identity(4); o['_baked'] = 1
def _find(name):
    return [o for o in sc.objects if o.type == 'MESH' and name == o.name.split('_')[0] + '_' + o.name.split('_')[1]] or [o for o in sc.objects if o.type == 'MESH' and o.name.startswith(name)]
for spec in filter(None, os.environ.get('CUTOBJ', '').split(',')):
    n, ax, op, val = spec.split(':'); i = 'xyz'.index(ax); val = float(val)
    for o in _find(n):
        _bake(o); bm = bmesh.new(); bm.from_mesh(o.data)
        dead = [v for v in bm.verts if (v.co[i] > val if op == 'gt' else v.co[i] < val)]
        bmesh.ops.delete(bm, geom=dead, context='VERTS'); bm.to_mesh(o.data); bm.free()
for spec in filter(None, os.environ.get('ROTOBJ', '').split(',')):
    q = spec.split(':'); n, px, py, pz, ax, deg = q[:6]; P = Vector((float(px), float(py), float(pz)))
    M = Matrix.Translation(P) @ Matrix.Rotation(math.radians(float(deg)), 4, ax.upper()) @ Matrix.Translation(-P)
    flt = None if len(q) < 9 else ('xyz'.index(q[6]), q[7], float(q[8]))   # optional: only verts past a plane
    for o in _find(n):
        _bake(o)
        for v in o.data.vertices:
            if flt is None or (v.co[flt[0]] > flt[2] if flt[1] == 'gt' else v.co[flt[0]] < flt[2]):
                v.co = M @ v.co
        o.data.update()
bpy.context.view_layer.update()
root = bpy.data.objects.new('root', None); sc.collection.objects.link(root)
tops = [o for o in sc.objects if o.parent is None and o is not root]
for o in tops: o.parent = root
for i, spec in enumerate(filter(None, os.environ.get('ADDBOX', '').split(','))):   # x0:x1:y0:y1:z0:z1:hex in import coords
    v = spec.split(':'); x0, x1, y0, y1, z0, z1 = map(float, v[:6])
    o = box(f'addbox{i}', (x1 - x0, y1 - y0, z1 - z0), ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2), mat(f'addm{i}', srgb(v[6]), 0.7), bevel=0)
    o.parent = root
root.rotation_euler = (0, 0, math.radians(float(os.environ.get('ROTZ', '0'))))
bpy.context.view_layer.update()
pts = [o.matrix_world @ Vector(c) for o in ms for c in o.bound_box]
mn = Vector([min(p[i] for p in pts) for i in range(3)]); mx = Vector([max(p[i] for p in pts) for i in range(3)])
print('BBOX', tuple(round(v, 3) for v in (mx - mn)))
s = [float(v) for v in os.environ.get('SCALE', '1,1,1').split(',')]
k = float(os.environ.get('UNIT', '1'))
root.scale = (k * s[0], k * s[1], k * s[2])
root.location = (-(mn.x + mx.x) / 2 * k * s[0], -(mn.y + mx.y) / 2 * k * s[1], -mn.z * k * s[2])
print('ROOT', tuple(root.location), tuple(root.scale))
bpy.context.view_layer.update()
_TARGET = tuple(float(v) for v in os.environ.get('TARGET', '0,0,3').split(','))
studio(sc, target=_TARGET, cam_dist=80, cam_elev=30, cam_az=25, lens=80, samples=int(os.environ.get('S', '32')))
if os.environ.get('FIT'): fit_camera(sc, _TARGET, os.environ['FIT'], lens=float(os.environ.get('LENS', '80')))
render(sc, os.path.abspath(os.environ.get('OUT', 'sf.png')))
