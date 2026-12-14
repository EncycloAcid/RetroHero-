# Real console model -> compact mesh for the app's real-time 3D viewer (Console3dMeshEngine).
# python(bpy) mesh/export.py X.blend OUT   (env below)
#   TRIS=16000        triangle budget (split over parts by their size)
#   TEX=1024          baked albedo atlas size (OUT.webp, plus OUT.bin)
#   PARTS="1=a,b;3=c" objects that move (1 lid, 2 tray, 3 flap); everything else is the body
#   PARTFILE=1=@names.txt   same, names one per line
#   JOINTS="1:x:pivY:pivZ:openDeg[:closedDeg]"   hinge along world X through (y, z), Blender world units
#   LED="x,y,z,#rrggbb"     power lamp, world units; or LEDPX="px,py,#rrggbb" ray-cast from the blend's camera
#   ELEV=22 YAW=-26         default view
#   SKIP="name,..."         objects to leave out entirely
import bpy, bmesh, os, sys, math, struct, json
import numpy as np
from mathutils import Vector, Matrix

a = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else sys.argv[1:]
BLEND, OUT = a[0], a[1]
bpy.ops.wm.open_mainfile(filepath=os.path.abspath(BLEND))
sc = bpy.context.scene
TRIS = int(os.environ.get('TRIS', '16000')); TEX = int(os.environ.get('TEX', '1024'))
skip = set(filter(None, os.environ.get('SKIP', '').split(',')))

# ---- which objects make the console --------------------------------------------------------------
def is_studio(o):
    if getattr(o, 'is_shadow_catcher', False) or not o.visible_camera: return True
    return any(m and m.name == 'sweep' for m in o.data.materials)
def shader_of(m):
    if not m or not m.use_nodes: return None
    for n in m.node_tree.nodes:
        if n.type == 'BSDF_PRINCIPLED': return n
    return None
def inp(b, *names):
    for n in names:
        if n in b.inputs: return b.inputs[n]
    return None
def is_glass(m):
    b = shader_of(m)
    if not b: return False
    t = inp(b, 'Transmission Weight', 'Transmission')
    al = inp(b, 'Alpha')
    if t is not None and not t.links and t.default_value > 0.5: return True
    if al is not None and not al.links and al.default_value < 0.5: return True
    return m.name.lower().find('glass') >= 0 and al is not None and al.links
objs = [o for o in sc.objects if o.type in ('MESH', 'FONT', 'CURVE') and not o.hide_render and not o.is_holdout
        and o.name not in skip and not (o.type == 'MESH' and is_studio(o))]
part_of = {}
spec = os.environ.get('PARTS', '')
for grp in filter(None, spec.split(';')):
    pid, names = grp.split('=', 1)
    for n in names.split(','): part_of[n.strip()] = int(pid)
for grp in filter(None, os.environ.get('PARTFILE', '').split(';')):
    pid, f = grp.split('=', 1)
    for n in open(f.lstrip('@')).read().split('\n'):
        if n.strip(): part_of[n.strip()] = int(pid)
print('OBJS', len(objs), 'parts', {k: v for k, v in part_of.items() if k in [o.name for o in objs]})

# ---- bake source (HI): every surface, world space, glass left out so what's under it bakes ---------
dg = bpy.context.evaluated_depsgraph_get()
def world_mesh(o):
    eo = o.evaluated_get(dg); me = bpy.data.meshes.new_from_object(eo, preserve_all_data_layers=True, depsgraph=dg)
    me.transform(o.matrix_world); return me
def new_obj(name, me):
    ob = bpy.data.objects.new(name, me); sc.collection.objects.link(ob); return ob

hi_parts = []   # (object, part id)
glass_mats = set()
for o in objs:
    me = world_mesh(o)
    if len(me.polygons) == 0: continue
    # leave out glass faces
    gl = [i for i, m in enumerate(me.materials) if m and is_glass(m)]
    for i in gl: glass_mats.add(me.materials[i].name)
    if gl:
        bm = bmesh.new(); bm.from_mesh(me)
        bmesh.ops.delete(bm, geom=[f for f in bm.faces if f.material_index in gl], context='FACES'); bm.to_mesh(me); bm.free()
        if len(me.polygons) == 0: continue
    hi_parts.append((new_obj('HI_' + o.name, me), part_of.get(o.name, 0), o.name))
print('glass left out:', sorted(glass_mats))
for o in objs: o.hide_render = True; o.hide_viewport = True

# ---- materials: one engine material per Blender material ------------------------------------------
def lin2srgb(c): return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055
def mat_params(m):
    b = shader_of(m)
    col = (0.6, 0.6, 0.6); rough = 0.45; metal = 0.0; coat = 0.1; emit = 0.0; textured = True
    if b:
        bc = inp(b, 'Base Color')
        if bc.links:
            node = bc.links[0].from_node
            img = getattr(node, 'image', None)
            if img and img.size[0] > 0:
                px = np.array(img.pixels[:]).reshape(-1, 4)[::97, :3]; col = tuple(px.mean(0))
        else:
            col = tuple(bc.default_value[:3])
        r = inp(b, 'Roughness'); rough = r.default_value if not r.links else 0.5
        mt = inp(b, 'Metallic'); metal = mt.default_value if not mt.links else 0.0
        cw = inp(b, 'Coat Weight', 'Clearcoat'); coat = cw.default_value if cw is not None and not cw.links else 0.1
        es = inp(b, 'Emission Strength'); ec = inp(b, 'Emission Color', 'Emission')
        if es is not None and ec is not None:
            e = es.default_value * (max(ec.default_value[:3]) if not ec.links else 1.0)
            emit = min(1.0, e)
    srgb = tuple(lin2srgb(max(0.0, min(1.0, c))) for c in col)
    return dict(rgb=srgb, rough=float(rough), metal=float(metal), coat=float(coat), emit=float(emit), textured=textured)

# ---- low poly (LO): decimate each part, keep the original material per face ----------------------
PLANAR = float(os.environ.get('PLANAR', '0'))   # degrees: merge near-flat faces first (dense CAD-like shells)
def planar_copy(o):
    me = o.data.copy()
    if PLANAR <= 0 or len(me.polygons) <= 40: return me
    tmp = new_obj('PL_tmp', me)
    d = tmp.modifiers.new('pl', 'DECIMATE'); d.decimate_type = 'DISSOLVE'; d.angle_limit = math.radians(PLANAR)
    d.delimit = {'MATERIAL'}
    bpy.context.view_layer.update()
    nm = bpy.data.meshes.new_from_object(tmp.evaluated_get(bpy.context.evaluated_depsgraph_get()))
    bm = bmesh.new(); bm.from_mesh(nm); bmesh.ops.triangulate(bm, faces=bm.faces[:]); bm.to_mesh(nm); bm.free()
    bpy.data.objects.remove(tmp)
    return nm
lo_src = {id(o): planar_copy(o) for o, _, _ in hi_parts}
total_hi = sum(len(o.data.polygons) for o, _, _ in hi_parts)
tri_hi = sum(sum(len(p.vertices) - 2 for p in lo_src[id(o)].polygons) for o, _, _ in hi_parts)
ratio = min(1.0, TRIS / max(1, tri_hi))
for n_, src_ in sorted(((len(lo_src[id(o)].polygons), s_) for o, _, s_ in hi_parts), reverse=True)[:12]: print('  part', src_, n_)
# BUDGET=sqrt: parts get triangles ~ sqrt(their count), so one dense part can't starve the shell
part_ratio = {}
NODEC = set(filter(None, os.environ.get('NODEC', '').split(',')))   # parts kept at full (planar) detail
if os.environ.get('BUDGET') == 'sqrt' and tri_hi > TRIS:
    ns = {id(o): max(1, len(lo_src[id(o)].polygons)) for o, _, _ in hi_parts}
    lo_k, hi_k = 0.0, float(TRIS)
    for _ in range(60):
        k = (lo_k + hi_k) / 2
        if sum(min(n, k * math.sqrt(n)) for n in ns.values()) > TRIS: hi_k = k
        else: lo_k = k
    part_ratio = {i: min(1.0, lo_k * math.sqrt(n) / n) for i, n in ns.items()}
    print('sqrt budget k', round(lo_k, 2))
if os.environ.get('COUNTONLY'): sys.exit(0)
print('HI tris', tri_hi, 'ratio', round(ratio, 4))
lo_list = hi_parts
if os.environ.get('JOIN') == '1':
    # scans split into many chunks: weld them into one surface so decimation doesn't tear the seams
    _js = [new_obj('J_' + src, lo_src[id(o)].copy()) for o, pid, src in hi_parts if pid == 0]
    bpy.ops.object.select_all(action='DESELECT')
    for j in _js: j.select_set(True)
    bpy.context.view_layer.objects.active = _js[0]; bpy.ops.object.join()
    J = bpy.context.view_layer.objects.active
    _bb = np.array([v.co[:] for v in J.data.vertices]); _sz = float((_bb.max(0) - _bb.min(0)).max())
    bm = bmesh.new(); bm.from_mesh(J.data); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=_sz * 2e-4); bm.to_mesh(J.data); bm.free()
    _jm = J.data; bpy.data.objects.remove(J)
    _jo = type('JoinedPart', (), {'data': _jm})()
    lo_src[id(_jo)] = _jm
    lo_list = [(_jo, 0, 'joined')] + [t for t in hi_parts if t[1] != 0]
    print('JOIN', len(_js), 'chunks ->', len(_jm.polygons), 'faces', flush=True)
lo_objs = []
all_mats = []
for o, pid, src in lo_list:
    if src.startswith('decal') and len(o.data.polygons) <= 2: continue     # printed decal planes: bake only
    me = lo_src[id(o)]; lo = new_obj('LO_' + src, me)
    bpy.context.view_layer.objects.active = lo
    r_ = part_ratio.get(id(o), ratio)
    if src in NODEC: r_ = 1.0
    if r_ < 0.999 and len(me.polygons) > 40:
        d = lo.modifiers.new('dec', 'DECIMATE'); d.ratio = r_; d.use_collapse_triangulate = True
        bpy.context.view_layer.update()
        nm = bpy.data.meshes.new_from_object(lo.evaluated_get(bpy.context.evaluated_depsgraph_get()))
        lo.modifiers.clear(); lo.data = nm
    me = lo.data
    # remap material slots to a global list, store the global index per face
    gidx = []
    for m in me.materials:
        if m is None: gidx.append(-1); continue
        if m not in all_mats: all_mats.append(m)
        gidx.append(all_mats.index(m))
    attr_m = me.attributes.new('emat', 'INT', 'FACE'); attr_p = me.attributes.new('epart', 'INT', 'FACE')
    for p in me.polygons:
        attr_m.data[p.index].value = gidx[p.material_index] if p.material_index < len(gidx) else -1
        attr_p.data[p.index].value = pid
    lo_objs.append(lo)
bpy.ops.object.select_all(action='DESELECT')
for lo in lo_objs: lo.select_set(True)
bpy.context.view_layer.objects.active = lo_objs[0]
bpy.ops.object.join()
LO = bpy.context.view_layer.objects.active; LO.name = 'LO'
me = LO.data
bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.triangulate(bm, faces=bm.faces[:]); bm.to_mesh(me); bm.free()
for p in me.polygons: p.use_smooth = True
me.set_sharp_from_angle(angle=math.radians(38))
print('LO tris', len(me.polygons), 'mats', len(all_mats))
# normals from the full model, so the decimated surface shades like the original
hall = []
for o, _, _ in hi_parts:
    c = o.copy(); c.data = o.data.copy(); sc.collection.objects.link(c); hall.append(c)
bpy.ops.object.select_all(action='DESELECT')
for c in hall: c.select_set(True)
bpy.context.view_layer.objects.active = hall[0]; bpy.ops.object.join(); HIALL = bpy.context.view_layer.objects.active
bpy.ops.object.select_all(action='DESELECT'); LO.select_set(True); bpy.context.view_layer.objects.active = LO
# sample the full model's own corner normals (custom normals included) at each decimated corner
from mathutils.bvhtree import BVHTree
from mathutils import Vector
hm = HIALL.data; hm.calc_loop_triangles()
hlt = hm.loop_triangles
hpos = np.array([v.co[:] for v in hm.vertices])
htri = np.array([t.vertices[:] for t in hlt])
hsn = np.array([[n[:] for n in t.split_normals] for t in hlt])
bvh = BVHTree.FromPolygons([Vector(p) for p in hpos], [tuple(t) for t in htri], epsilon=0.0)
lo_cn = np.zeros((len(me.loops), 3))
for poly in me.polygons:
    fc = poly.center; fn = np.array(poly.normal[:])
    for li in poly.loop_indices:
        vco = me.vertices[me.loops[li].vertex_index].co
        q = vco + (fc - vco) * 0.08              # step into the face: picks the right side of a crease
        loc, _, ti, _ = bvh.find_nearest(q)
        if ti is None: lo_cn[li] = fn; continue
        A, B, Cc = hpos[htri[ti]]
        v0, v1, v2 = B - A, Cc - A, np.array(loc[:]) - A
        d00, d01, d11, d20, d21 = v0 @ v0, v0 @ v1, v1 @ v1, v2 @ v0, v2 @ v1
        den = d00 * d11 - d01 * d01
        if abs(den) < 1e-18: w = np.array([1 / 3, 1 / 3, 1 / 3])
        else:
            wv = (d11 * d20 - d01 * d21) / den; ww = (d00 * d21 - d01 * d20) / den; w = np.array([1 - wv - ww, wv, ww])
        n = w @ hsn[ti]; n /= max(1e-9, np.linalg.norm(n))
        lo_cn[li] = n if n @ fn > 0.15 else fn
# merge nearly-equal corner normals per vertex (keeps creases, avoids splitting smooth vertices)
from collections import defaultdict
by_v = defaultdict(list)
for l in me.loops: by_v[l.vertex_index].append(l.index)
for vi, ls in by_v.items():
    groups = []
    for li in ls:
        for g in groups:
            if lo_cn[g[0]] @ lo_cn[li] > 0.93: g.append(li); break
        else: groups.append([li])
    for g in groups:
        if len(g) > 1:
            m = lo_cn[g].mean(0); lo_cn[g] = m / max(1e-9, np.linalg.norm(m))
HIALL.hide_render = True; HIALL.hide_viewport = True
me = LO.data

# ---- UV atlas + bakes ----------------------------------------------------------------------------
while len(me.uv_layers): me.uv_layers.remove(me.uv_layers[0])     # (Blender allows 8; the source may use them all)
uv = me.uv_layers.new(name='bake'); me.uv_layers.active = uv
bpy.ops.object.select_all(action='DESELECT'); LO.select_set(True); bpy.context.view_layer.objects.active = LO
bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT')
bpy.ops.uv.smart_project(angle_limit=math.radians(55), island_margin=0.004, area_weight=0.0, scale_to_bounds=True)
bpy.ops.uv.pack_islands(margin=0.003, rotate=True)
bpy.ops.object.mode_set(mode='OBJECT')
keep_mats = list(me.materials)
me.materials.clear()
bm_mat = bpy.data.materials.new('bakemat'); bm_mat.use_nodes = True
img = bpy.data.images.new('albedo', TEX, TEX, alpha=False, float_buffer=True)
tn = bm_mat.node_tree.nodes.new('ShaderNodeTexImage'); tn.image = img; bm_mat.node_tree.nodes.active = tn
me.materials.append(bm_mat)
for p in me.polygons: p.material_index = 0
params = [mat_params(m) for m in all_mats]   # (before the bake changes them)
for m_ in all_mats:
    b_ = shader_of(m_)
    if b_:
        mt_ = inp(b_, 'Metallic')
        if mt_ is not None:
            for l_ in list(mt_.links): m_.node_tree.links.remove(l_)
            mt_.default_value = 0.0
sc.render.engine = 'CYCLES'; sc.cycles.samples = 4; sc.cycles.device = 'CPU'
sc.render.bake.use_selected_to_active = True
size = max(LO.dimensions); sc.render.bake.cage_extrusion = size * 0.012; sc.render.bake.max_ray_distance = size * 0.05
sc.render.bake.margin = 6
bpy.ops.object.select_all(action='DESELECT')
for o, _, _ in hi_parts: o.select_set(True)
LO.select_set(True); bpy.context.view_layer.objects.active = LO
bpy.ops.object.bake(type='DIFFUSE', pass_filter={'COLOR'}, use_selected_to_active=True, target='IMAGE_TEXTURES')
alb = np.array(img.pixels[:]).reshape(TEX, TEX, 4)[..., :3].copy()
# emissive surfaces (screens, lamps) bake black as diffuse: add their emission
img.pixels.foreach_set(np.zeros(TEX * TEX * 4, np.float32))
bpy.ops.object.bake(type='EMIT', use_selected_to_active=True, target='IMAGE_TEXTURES')
em = np.array(img.pixels[:]).reshape(TEX, TEX, 4)[..., :3]
alb = np.clip(alb + np.clip(em, 0, 1) * 0.85, 0, 1)
# ambient occlusion per vertex, rays from the decimated surface against the full model (smooth, no facets)
nv = len(me.vertices); vn = np.zeros((nv, 3))
lv = np.array([l.vertex_index for l in me.loops])
np.add.at(vn, lv, lo_cn); vn /= np.maximum(1e-9, np.linalg.norm(vn, axis=1))[:, None]
rng = np.random.default_rng(7); NR = int(os.environ.get('AORAYS', '40'))
dirs = rng.normal(size=(NR, 3)); dirs /= np.linalg.norm(dirs, axis=1)[:, None]
dist = size * 0.07; eps = size * 0.002; dmin = size * 0.012   # hits closer than dmin: stacked/coincident shells, not shadow
ao_v = np.ones(nv)
for i, v in enumerate(me.vertices):
    # decimation pulls convex edges inside the full surface: start the rays from the full surface
    loc, hn, _, _ = bvh.find_nearest(v.co)
    n = vn[i]
    if loc is None: loc = Vector(v.co)
    elif float(np.dot(n, hn[:])) < 0.3: n = np.array(hn[:])
    o = loc + Vector(n * eps); occ = 0.0; tot = 0.0
    for d in dirs:
        c = float(np.dot(d, n))
        if c <= 0: d = -d; c = -c
        hit = bvh.ray_cast(o, Vector(d), dist)
        tot += c
        # (a hit on a surface's back is a shell stacked over this one, not something casting shadow)
        if hit[0] is not None and hit[3] > dmin and float(np.dot(d, hit[1][:])) < 0: occ += c * (1 - hit[3] / dist) ** 0.5
    ao_v[i] = 1 - occ / max(tot, 1e-9)
print('ao mean', round(float(ao_v.mean()), 3), 'min', round(float(ao_v.min()), 3))
ao_corner = ao_v[lv].astype(np.float32)

def srgb_arr(c): return np.where(c <= 0.0031308, 12.92 * c, 1.055 * np.power(np.clip(c, 0, 1), 1 / 2.4) - 0.055)
tex = (srgb_arr(alb)[::-1] * 255 + 0.5).astype(np.uint8)   # Blender pixels start at the bottom row
np.save(OUT + '_tex.npy', tex)

# ---- export: Blender (x, y back, z up) -> engine (x, y up, z front) ------------------------------
me.calc_loop_triangles() if hasattr(me, 'calc_loop_triangles') else None
uv = me.uv_layers['bake']
cn = lo_cn.astype(np.float32)
uvs = np.array([v for d in uv.data for v in d.uv], np.float32).reshape(-1, 2)
co = np.array([v for vv in me.vertices for v in vv.co], np.float32).reshape(-1, 3)
emat = [d.value for d in me.attributes['emat'].data]; epart = [d.value for d in me.attributes['epart'].data]
def eng(p): return (p[0], p[2], -p[1])
P = np.stack([co[:, 0], co[:, 2], -co[:, 1]], 1)
# ENGROTY=deg turns the model about the vertical so its front faces the viewer (+Z)
_ry = math.radians(float(os.environ.get('ENGROTY', '0')))
RY = np.array([[math.cos(_ry), 0, math.sin(_ry)], [0, 1, 0], [-math.sin(_ry), 0, math.cos(_ry)]])
P = P @ RY.T
lo_, hi_ = P.min(0), P.max(0); C = (lo_ + hi_) / 2
R = float(np.sqrt(((P - C) ** 2).sum(1)).max())
# decimation can leave a stray spike: drop triangles reaching outside the full model's box
hlo = hpos.min(0) - size * 0.01; hhi = hpos.max(0) + size * 0.01
inbox = ((co >= hlo) & (co <= hhi)).all(1)
verts = {}; vlist = []; tris = []
for poly in me.polygons:
    if not all(inbox[me.loops[li].vertex_index] for li in poly.loop_indices): continue
    idx = []
    for li in poly.loop_indices:
        vi = me.loops[li].vertex_index; n = cn[li]; t = uvs[li]
        key = (vi, round(float(n[0]), 2), round(float(n[1]), 2), round(float(n[2]), 2), round(float(t[0]), 4), round(float(t[1]), 4), epart[poly.index])
        k = verts.get(key)
        if k is None:
            k = len(vlist); verts[key] = k
            q = (P[vi] - C) / R
            vlist.append((q, tuple(RY @ np.array((n[0], n[2], -n[1]))), (t[0], 1 - t[1]), ao_corner[li], epart[poly.index]))
        idx.append(k)
    tris.append((idx[0], idx[1], idx[2], max(0, emat[poly.index]), epart[poly.index]))
# moving parts (lids, doors) are seen from inside when open: give them a back side
if os.environ.get('TWOSIDED', '1') == '1':
    back = {}
    for t in list(tris):
        if t[4] == 0: continue
        idx = []
        for k in (t[0], t[2], t[1]):
            if k not in back:
                q, n, uvt, aov, pid = vlist[k]
                back[k] = len(vlist); vlist.append((q, (-n[0], -n[1], -n[2]), uvt, aov * 0.6, pid))
            idx.append(back[k])
        tris.append((idx[0], idx[1], idx[2], t[3], t[4]))
    if back: print('two-sided moving parts: +', len(back), 'verts')
# material areas -> roles
area = np.zeros(len(all_mats))
for poly in me.polygons:
    if emat[poly.index] >= 0: area[emat[poly.index]] += poly.area
order = np.argsort(-area)
prim = int(order[0]) if area[order[0]] > 0.4 * area.sum() else next((int(i) for i in order if params[i]['emit'] < 0.2), int(order[0]))
pc = np.array(params[prim]['rgb'])
ROLE = dict(PRIMARY_SHELL=0, SECONDARY_SHELL=1, DARK_TRIM=2, METAL=5, SCREEN_LCD=8, LED=10)
mats = []
for i, pr in enumerate(params):
    if i == prim: role = 'PRIMARY_SHELL'
    elif pr['metal'] > 0.5: role = 'METAL'
    elif pr['emit'] > 0.2: role = 'SCREEN_LCD'
    elif i == prim or np.abs(np.array(pr['rgb']) - pc).max() < 0.06: role = 'PRIMARY_SHELL'
    elif sum(pr['rgb']) / 3 < 0.18: role = 'DARK_TRIM'
    else: role = 'SECONDARY_SHELL'
    mats.append((pr, ROLE[role]))
    print(f'mat {i} {all_mats[i].name[:28]:28s} area {area[i]:8.1f} {role:15s} rgb {tuple(round(c, 2) for c in pr["rgb"])} r{pr["rough"]:.2f} m{pr["metal"]:.2f} tex{int(pr["textured"])}')
# joints
joints = []
for j in filter(None, os.environ.get('JOINTS', '').split(';')):
    f = j.split(':'); pid = int(f[0]); ax = f[1]; py, pz = float(f[2]), float(f[3]); od = float(f[4]); cd = float(f[5]) if len(f) > 5 else 0.0
    piv = (np.array(eng((0.0, py, pz))) - C) / R; piv[0] = 0.0
    joints.append((pid, piv, od, cd))
# LEDs
leds = []
if os.environ.get('LEDPX'):
    f = os.environ['LEDPX'].split(','); px, py = float(f[0]), float(f[1]); col = f[2]
    cam = sc.camera; W_, H_ = sc.render.resolution_x, sc.render.resolution_y
    Pm = np.array(cam.calc_matrix_camera(bpy.context.evaluated_depsgraph_get(), x=W_, y=H_)) @ np.array(cam.matrix_world.inverted())
    nd = np.array([px / W_ * 2 - 1, 1 - py / H_ * 2])
    Pinv = np.linalg.inv(Pm)
    def unproj(z):
        v = Pinv @ np.array([nd[0], nd[1], z, 1.0]); return v[:3] / v[3]
    o0 = Vector(unproj(-1.0)); o1 = Vector(unproj(1.0)); d = (o1 - o0).normalized()
    for o in objs: o.hide_viewport = True
    for o, _, _ in hi_parts: o.hide_viewport = True
    LO.hide_viewport = False; bpy.context.view_layer.update()
    hit, loc, *_ = sc.ray_cast(bpy.context.evaluated_depsgraph_get(), o0, d)
    if hit:
        leds.append(((np.array(eng(tuple(loc))) - C) / R, col)); print('LED at', tuple(round(v, 2) for v in loc))
    else: print('LED ray missed')
elif os.environ.get('LED'):
    f = os.environ['LED'].split(','); leds.append(((np.array(eng((float(f[0]), float(f[1]), float(f[2])))) - C) / R, f[3]))

def hexargb(h): h = h.lstrip('#'); return 0xFF000000 | int(h, 16)
nv, nt = len(vlist), len(tris)
b = bytearray(b'RHM1')
b += struct.pack('<5i', nv, nt, len(mats), len(joints), len(leds))
ys = np.array([v[0][1] for v in vlist])
b += struct.pack('<4f', float(os.environ.get('ELEV', '22')), float(os.environ.get('YAW', '-26')), float(ys.min()), float(ys.max()))
for pr, role in mats:
    r, g, bl = (int(max(0, min(1, c)) * 255 + 0.5) for c in pr['rgb'])
    b += struct.pack('<IBffffB', 0xFF000000 | (r << 16) | (g << 8) | bl, role, pr['rough'], pr['metal'], pr['coat'], pr['emit'], 1 if pr['textured'] else 0)
for pid, piv, od, cd in joints:
    b += struct.pack('<B3f2f', pid, float(piv[0]), float(piv[1]), float(piv[2]), od, cd)
for p, col in leds:
    b += struct.pack('<3fI', float(p[0]), float(p[1]), float(p[2]), hexargb(col))
for q, n, t, ao, pid in vlist:
    nn = np.array(n, float); nn /= max(1e-6, np.linalg.norm(nn))
    b += struct.pack('<3h3b2HBB', *(int(round(max(-1, min(1, c)) * 32767)) for c in q), *(int(round(c * 127)) for c in nn),
                     int(round(max(0, min(1, t[0])) * 65535)), int(round(max(0, min(1, t[1])) * 65535)), int(round(max(0, min(1, ao)) * 255)), pid)
wide = nv > 65535
for t in tris:
    b += struct.pack('<3I' if wide else '<3H', t[0], t[1], t[2]) + struct.pack('<BB', t[3], t[4])
open(OUT + '.bin', 'wb').write(bytes(b))
json.dump(dict(nv=nv, nt=nt, R=R, C=[float(c) for c in C], mats=len(mats), joints=len(joints), leds=len(leds)), open(OUT + '.json', 'w'))
print('WROTE', OUT, nv, 'verts', nt, 'tris', len(b) // 1024, 'KB')
