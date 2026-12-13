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
        if (o.name == pat[1:]) if pat.startswith('=') else (pat in o.name): o.hide_render = True   # '=name' matches exactly
# HIDEOUT=x0:x1:y0:y1:z0:z1 hides meshes whose bounding-box centre (import coords) lies outside the box
_ho = os.environ.get('HIDEOUT')
if _ho:
    b_ = list(map(float, _ho.split(':')))
    for o in ms:
        c_ = sum((o.matrix_world @ Vector(c) for c in o.bound_box), Vector()) / 8
        if not all(b_[2 * i] <= c_[i] <= b_[2 * i + 1] for i in range(3)): o.hide_render = True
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
    ms_ = [o for o in sc.objects if o.type == 'MESH']
    return [o for o in ms_ if o.name == name] or [o for o in ms_ if o.name.startswith(name + '_') or o.name.startswith(name + '.')] or [o for o in ms_ if o.name.startswith(name)]
for spec in filter(None, os.environ.get('CUTOBJ', '').split(',')):
    n, ax, op, val = spec.split(':'); i = 'xyz'.index(ax); val = float(val)
    for o in _find(n):
        _bake(o); bm = bmesh.new(); bm.from_mesh(o.data)
        dead = [v for v in bm.verts if (v.co[i] > val if op == 'gt' else v.co[i] < val)]
        bmesh.ops.delete(bm, geom=dead, context='VERTS'); bm.to_mesh(o.data); bm.free()
# SPLITBOX=name:x0:x1:y0:y1:z0:z1:newname[:cut],... moves a mesh's faces whose centres fall inside the box into a new object.
for spec in filter(None, os.environ.get('SPLITBOX', '').split(',')):
    q = spec.split(':'); n = q[0]; b = list(map(float, q[1:7])); new = q[7]
    for o in _find(n)[:1]:
        _bake(o)
        c = o.copy(); c.data = o.data.copy(); c.name = new; c.data.name = new; sc.collection.objects.link(c)
        inside = lambda f: all(b[2*i] <= f.calc_center_median()[i] <= b[2*i+1] for i in range(3))
        if len(q) > 8 and q[8] == 'cut':   # first slice the mesh along the box's faces, so no face straddles the edge
            bm = bmesh.new(); bm.from_mesh(o.data)
            for i in range(3):
                for val in (b[2*i], b[2*i+1]):
                    no = [0, 0, 0]; no[i] = 1; co = [0, 0, 0]; co[i] = val
                    bmesh.ops.bisect_plane(bm, geom=bm.verts[:] + bm.edges[:] + bm.faces[:], plane_co=co, plane_no=no)
            bm.to_mesh(o.data); bm.free(); c.data = o.data.copy(); c.data.name = new
        for ob, keep_inside in ((o, False), (c, True)):
            bm = bmesh.new(); bm.from_mesh(ob.data)
            dead = [f for f in bm.faces if inside(f) != keep_inside]
            bmesh.ops.delete(bm, geom=dead, context='FACES'); bm.to_mesh(ob.data); bm.free()
        print('SPLITBOX', o.name, '->', new, len(c.data.polygons))
# CUTBOX=name:x0:x1:y0:y1:z0:z1,...  deletes a mesh's faces whose centres fall inside the box (import coords).
for spec in filter(None, os.environ.get('CUTBOX', '').split(',')):
    q = spec.split(':'); n = q[0]; b = list(map(float, q[1:7]))
    for o in _find(n):
        _bake(o); bm = bmesh.new(); bm.from_mesh(o.data)
        dead = [f for f in bm.faces if all(b[2*i] <= f.calc_center_median()[i] <= b[2*i+1] for i in range(3))]
        print('CUTBOX', o.name, len(dead))
        bmesh.ops.delete(bm, geom=dead, context='FACES'); bm.to_mesh(o.data); bm.free()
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
# ADDCYL=x:y:z0:z1:r:hex[:rough],... upright cylinder in import coords.
for i, spec in enumerate(filter(None, os.environ.get('ADDCYL', '').split(','))):
    v = spec.split(':'); cx, cy, z0, z1, r = map(float, v[:5])
    bpy.ops.mesh.primitive_cylinder_add(vertices=96, radius=r, depth=z1 - z0, location=(cx, cy, (z0 + z1) / 2))
    o = bpy.context.active_object; o.name = f'addcyl{i}'
    o.data.materials.append(mat(f'addc{i}', srgb(v[5]), float(v[6]) if len(v) > 6 else 0.5)); o.parent = root
# DECAL=png|x,y,z;x,y,z;x,y,z;x,y,z[|rough[|push]]#... : textured quad through TL,TR,BR,BL (import coords).
for i, spec in enumerate(filter(None, os.environ.get('DECAL', '').split('#'))):
    v = spec.split('|'); cs = [tuple(map(float, c.split(','))) for c in v[1].split(';')]
    o = decal(f'decal{i}', cs, v[0], rough=float(v[2]) if len(v) > 2 else 0.4, push=float(v[3]) if len(v) > 3 else 0.004)
    if o: o.parent = root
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
if os.environ.get('PYHOOK'): exec(open(os.environ['PYHOOK']).read())   # model-specific shader tweaks (sees root, ms)
# HIDEPOST=a,b: hide objects made after import (SPLITBOX parts, addboxN, addcylN) by exact name.
for _n in filter(None, os.environ.get('HIDEPOST', '').split(',')):
    if _n in bpy.data.objects: bpy.data.objects[_n].hide_render = True
# ONLY=a b c (or @file): every other visible mesh becomes a holdout (cuts alpha), for layer sprites.
_only = os.environ.get('ONLY', '')
if _only:
    # A file lists one name per line (names may hold spaces); a single line that isn't one object's name is space-separated.
    _ln = [l.strip() for l in open(_only[1:]).read().split('\n') if l.strip()] if _only.startswith('@') else [_only]
    names = set(_ln) if len(_ln) > 1 or (_ln and _ln[0] in bpy.data.objects) else set(' '.join(_ln).split())
    for o in sc.objects:
        if o.type == 'MESH' and o.name != 'root' and not o.hide_render and o.name not in names: o.is_holdout = True
bpy.context.view_layer.update()
_TARGET = tuple(float(v) for v in os.environ.get('TARGET', '0,0,3').split(','))
studio(sc, target=_TARGET, cam_dist=80, cam_elev=30, cam_az=25, lens=80, samples=int(os.environ.get('S', '32')))
import json as _json
if os.environ.get('CAMLOAD'):   # reuse a locked camera so layer renders line up exactly
    _c = _json.load(open(os.environ['CAMLOAD'])); cam = sc.camera
    cam.location = _c['loc']; cam.rotation_euler = _c['rot']; cam.data.lens = _c['lens']
    cam.data.shift_x, cam.data.shift_y = _c['shift']
    if 'root' in _c:   # same model placement too, so a moved part can't shift the framing
        root.location = _c['root'][0]; root.scale = _c['root'][1]; bpy.context.view_layer.update()
    sc.render.resolution_x, sc.render.resolution_y = int(os.environ.get('RX', '1440')), int(os.environ.get('RY', '1080'))
elif os.environ.get('FIT'): fit_camera(sc, _TARGET, os.environ['FIT'], lens=float(os.environ.get('LENS', '80')))
if os.environ.get('CAMSAVE'):
    cam = sc.camera
    _json.dump({'loc': list(cam.location), 'rot': list(cam.rotation_euler), 'lens': cam.data.lens, 'shift': [cam.data.shift_x, cam.data.shift_y], 'root': [list(root.location), list(root.scale)]}, open(os.environ['CAMSAVE'], 'w'))
render(sc, os.path.abspath(os.environ.get('OUT', 'sf.png')))
