"""Small modelling kit for console replicas. Units: centimetres. X = width (left-right),
Y = depth (front is -Y), Z = up."""
import bpy, math, bmesh, os
from mathutils import Vector

def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    sc.unit_settings.system = 'METRIC'
    return sc

_mats = {}
def mat(name, rgb, rough=0.45, metal=0.0, coat=0.0, trans=0.0, ior=1.49, emit=None, emit_strength=0.0, alpha=1.0):
    key = name
    if key in _mats: return _mats[key]
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (*rgb, 1)
    b.inputs['Roughness'].default_value = rough
    b.inputs['Metallic'].default_value = metal
    b.inputs['Coat Weight'].default_value = coat
    b.inputs['Transmission Weight'].default_value = trans
    b.inputs['IOR'].default_value = ior
    if emit:
        b.inputs['Emission Color'].default_value = (*emit, 1)
        b.inputs['Emission Strength'].default_value = emit_strength
    if alpha < 1:
        b.inputs['Alpha'].default_value = alpha
    _mats[key] = m
    return m

def srgb(h):
    h = h.lstrip('#')
    c = [int(h[i:i+2], 16) / 255 for i in (0, 2, 4)]
    return tuple(((v + 0.055) / 1.055) ** 2.4 if v > 0.04045 else v / 12.92 for v in c)

def box(name, size, loc, material, bevel=0.15, segs=4, parent=None):
    """Axis-aligned box: size=(w,d,h), loc = centre."""
    bpy.ops.mesh.primitive_cube_add(size=1, location=loc)
    o = bpy.context.active_object
    o.name = name
    o.scale = size
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    if bevel > 0:
        m = o.modifiers.new('bevel', 'BEVEL'); m.width = bevel; m.segments = segs; m.limit_method = 'ANGLE'; m.harden_normals = False
    o.data.materials.append(material)
    for p in o.data.polygons: p.use_smooth = True
    if parent: o.parent = parent
    return o

def cyl(name, r, h, loc, material, rot=(0, 0, 0), bevel=0.03, verts=48):
    bpy.ops.mesh.primitive_cylinder_add(radius=r, depth=h, location=loc, rotation=rot, vertices=verts)
    o = bpy.context.active_object; o.name = name
    if bevel > 0:
        m = o.modifiers.new('bevel', 'BEVEL'); m.width = bevel; m.segments = 3; m.limit_method = 'ANGLE'
    o.data.materials.append(material)
    for p in o.data.polygons: p.use_smooth = True
    return o

def cut(target, cutter, keep=False):
    """Boolean-difference cutter from target (before bevel is applied the modifier stack keeps order)."""
    m = target.modifiers.new('cut_' + cutter.name, 'BOOLEAN')
    m.operation = 'DIFFERENCE'; m.object = cutter; m.solver = 'EXACT'
    # Booleans before the bevel so the cut edges get rounded too.
    while target.modifiers[0].name != m.name:
        bpy.ops.object.select_all(action='DESELECT')
        bpy.context.view_layer.objects.active = target
        bpy.ops.object.modifier_move_up(modifier=m.name)
    cutter.hide_render = True; cutter.hide_viewport = True
    if keep: cutter.hide_render = False
    return m

def text(s, loc, size, material, rot=(math.radians(90), 0, 0), font_bold=True, align='CENTER', extrude=0.004, italic=False):
    bpy.ops.object.text_add(location=loc, rotation=rot)
    o = bpy.context.active_object
    o.data.body = s
    o.data.size = size
    o.data.align_x = align
    o.data.align_y = 'CENTER'
    o.data.extrude = extrude
    if italic: o.data.shear = 0.2
    o.data.materials.append(material)
    return o

def studio(sc, target=(0, 0, 3), cam_dist=62, cam_elev=28, cam_az=-32, lens=85, res=None, samples=96):
    sc.render.engine = 'CYCLES'
    sc.cycles.device = 'CPU'
    sc.cycles.samples = samples
    sc.cycles.use_denoising = True
    sc.render.film_transparent = True
    import os
    res = res or (int(os.environ.get('RX', '1440')), int(os.environ.get('RY', '1080')))
    sc.render.resolution_x, sc.render.resolution_y = res
    sc.view_settings.view_transform = 'AgX'
    sc.view_settings.look = 'AgX - Medium High Contrast'
    # World: soft grey studio.
    w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True
    w.node_tree.nodes['Background'].inputs['Color'].default_value = (0.55, 0.56, 0.58, 1)
    w.node_tree.nodes['Background'].inputs['Strength'].default_value = float(os.environ.get('WORLD', '0.6'))
    # Camera.
    az, el = math.radians(cam_az), math.radians(cam_elev)
    t = Vector(target)
    pos = t + Vector((math.sin(az) * math.cos(el), -math.cos(az) * math.cos(el), math.sin(el))) * cam_dist
    bpy.ops.object.camera_add(location=pos)
    cam = bpy.context.active_object; cam.data.lens = lens
    d = t - pos; cam.rotation_euler = d.to_track_quat('-Z', 'Y').to_euler()
    sc.camera = cam
    # Key softbox above-front-left, fill right, rim behind.
    def area(name, loc, size, power, color=(1, 1, 1)):
        bpy.ops.object.light_add(type='AREA', location=loc)
        l = bpy.context.active_object; l.name = name
        _lm = dict((k, float(v)) for k, v in (p.split(':') for p in filter(None, os.environ.get('LIGHTMUL', '').split(','))))
        l.data.size = size; l.data.energy = power * _lm.get(name, 1.0); l.data.color = color   # LIGHTMUL=key:1.2,fill:0.4
        dd = t - Vector(loc); l.rotation_euler = dd.to_track_quat('-Z', 'Y').to_euler()
        return l
    tl = float(os.environ.get('TOPLIT', '0'))      # 0..1: move light from the front softboxes to overhead
    area('key', (-30, -30, 45), 40, 16000 * max(0.0, 1 - tl))
    area('fill', (40, -25, 18), 40, 9000 * max(0.0, 1 - tl))
    area('rim', (10, 40, 35), 30, 9000)
    area('top', (0, 0, 60), 50, 9000 * (1 + 2.0 * tl))
    if os.environ.get('FRONT'): area('front', (-15, -70, 22), 50, float(os.environ['FRONT']))
    # Floor shadow catcher.
    bpy.ops.mesh.primitive_plane_add(size=400, location=(0, 0, 0))
    fl = bpy.context.active_object; fl.is_shadow_catcher = True
    if os.environ.get('NOFLOOR'): fl.hide_render = True
    if os.environ.get('SWEEP'):   # white studio sweep in front: seen only in reflections (photo-style glossy front faces)
        bpy.ops.mesh.primitive_plane_add(size=300, location=(0, -160, -0.05))
        sw = bpy.context.active_object; sw.visible_camera = False; sw.visible_shadow = False
        m = bpy.data.materials.new('sweep'); m.use_nodes = True; nt = m.node_tree; nt.nodes.clear()
        e = nt.nodes.new('ShaderNodeEmission'); e.inputs['Strength'].default_value = float(os.environ['SWEEP'])
        o = nt.nodes.new('ShaderNodeOutputMaterial'); nt.links.new(e.outputs[0], o.inputs[0]); sw.data.materials.append(m)
    return cam

def render(sc, path):
    import os
    if os.environ.get('RIGSAVE'):   # rig extraction: save the finished scene + its camera projection, no render
        import json, numpy as np
        dg = bpy.context.evaluated_depsgraph_get(); cam = sc.camera
        W_, H_ = sc.render.resolution_x, sc.render.resolution_y
        P = np.array(cam.calc_matrix_camera(dg, x=W_, y=H_)) @ np.array(cam.matrix_world.inverted())
        json.dump({'P': P.tolist(), 'w': W_, 'h': H_}, open(os.environ['RIGSAVE'] + '.json', 'w'))
        bpy.ops.wm.save_as_mainfile(filepath=os.path.abspath(os.environ['RIGSAVE']))
        return
    sc.render.filepath = path
    sc.render.image_settings.file_format = 'PNG'
    sc.render.image_settings.color_mode = 'RGBA'
    bpy.ops.render.render(write_still=True)

FONTS = {
    'bold': '/usr/share/fonts/opentype/inter/Inter-Bold.otf',
    'bolditalic': '/usr/share/fonts/opentype/inter/Inter-BoldItalic.otf',
    'italic': '/usr/share/fonts/opentype/inter/Inter-SemiBoldItalic.otf',
    'regular': '/usr/share/fonts/opentype/inter/Inter-Medium.otf',
    'wide': os.path.join(os.environ.get('FONTS_DIR', 'fonts'), 'Michroma-Regular.ttf'),
    'jost': os.path.join(os.environ.get('FONTS_DIR', 'fonts'), 'Jost[wght].ttf'),
    'jostitalic': os.path.join(os.environ.get('FONTS_DIR', 'fonts'), 'Jost-Italic[wght].ttf'),
    'slab': os.path.join(os.environ.get('FONTS_DIR', 'fonts'), 'ZillaSlab-Bold.ttf'),
    'black': os.path.join(os.environ.get('FONTS_DIR', 'fonts'), 'ArchivoBlack-Regular.ttf'),
}
_fonts = {}
def font(kind):
    import os
    p = FONTS[kind]
    if not os.path.exists(p):
        return None
    if kind not in _fonts:
        _fonts[kind] = bpy.data.fonts.load(p)
    return _fonts[kind]

def label(s, loc, size, material, rot=(math.radians(90), 0, 0), kind='bold', align='CENTER', extrude=0.003, spacing=1.0, weight=0.0):
    o = text(s, loc, size, material, rot=rot, align=align, extrude=extrude)
    o.data.offset = weight
    f = font(kind)
    if f: o.data.font = f
    o.data.space_character = spacing
    return o

def outline(w, h, radii, steps=10):
    """Rounded rectangle outline centred on 0, radii = (bottom-left, bottom-right, top-right, top-left)."""
    bl, br, tr, tl = radii
    pts = []
    def arc(cx, cy, r, a0, a1):
        for i in range(steps + 1):
            a = math.radians(a0 + (a1 - a0) * i / steps)
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    x0, x1, y0, y1 = -w / 2, w / 2, -h / 2, h / 2
    arc(x0 + bl, y0 + bl, bl, 180, 270)
    arc(x1 - br, y0 + br, br, 270, 360)
    arc(x1 - tr, y1 - tr, tr, 0, 90)
    arc(x0 + tl, y1 - tl, tl, 90, 180)
    return pts

def plate(name, pts, thick, loc, material, bevel=0.12, segs=4, facing='front'):
    """Extrudes a 2D outline (x, up) into a slab `thick` deep, facing -Y (front) or +Z (up)."""
    bm = bmesh.new()
    vs = [bm.verts.new((x, 0, z)) for x, z in pts]
    f = bm.faces.new(vs)
    ext = bmesh.ops.extrude_face_region(bm, geom=[f])
    moved = [e for e in ext['geom'] if isinstance(e, bmesh.types.BMVert)]
    bmesh.ops.translate(bm, verts=moved, vec=(0, thick, 0))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    me = bpy.data.meshes.new(name); bm.to_mesh(me); bm.free()
    o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o)
    o.location = loc
    if facing == 'up':
        o.rotation_euler = (math.radians(-90), 0, 0)
    if bevel > 0:
        m = o.modifiers.new('bevel', 'BEVEL'); m.width = bevel; m.segments = segs; m.limit_method = 'ANGLE'
    o.data.materials.append(material)
    for p in o.data.polygons: p.use_smooth = True
    o.data.shade_auto_smooth() if hasattr(o.data, 'shade_auto_smooth') else None
    return o

def fit_width(o, w):
    """Scale a text object so its width is w cm."""
    bpy.context.view_layer.update()
    if o.dimensions.x > 0:
        s = w / o.dimensions.x
        o.scale = (o.scale[0] * s, o.scale[1] * s, o.scale[2] * s)
    return o

def fit_box(o, w, h):
    """Scale a text object to w cm wide and h cm tall (its own x/y)."""
    bpy.context.view_layer.update()
    dx, dy = o.dimensions.x, o.dimensions.y
    if dx > 0 and dy > 0:
        o.scale = (o.scale[0] * w / dx, o.scale[1] * h / dy, o.scale[2])
    return o

# ---------- Camera fitting against a reference photo silhouette ----------
def place_cam(cam, target, az, el, dist):
    az, el = math.radians(az), math.radians(el)
    t = Vector(target)
    cam.location = t + Vector((math.sin(az) * math.cos(el), -math.cos(az) * math.cos(el), math.sin(el))) * dist
    cam.rotation_euler = (t - cam.location).to_track_quat('-Z', 'Y').to_euler()

def _norm(m, n=128):
    import numpy as np
    ys, xs = np.nonzero(m)
    if len(ys) == 0: return np.zeros((n, n), bool), None
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    c = m[y0:y1, x0:x1]; s = max(c.shape)
    sq = np.zeros((s, s), bool); oy, ox = (s - c.shape[0]) // 2, (s - c.shape[1]) // 2
    sq[oy:oy + c.shape[0], ox:ox + c.shape[1]] = c
    idx = (np.arange(n) * s / n).astype(int)
    return sq[np.ix_(idx, idx)], (y0, y1, x0, x1)

def _hull(pts):
    pts = sorted(set(map(tuple, pts)))
    if len(pts) < 3: return pts
    def cr(o, a, b): return (a[0]-o[0])*(b[1]-o[1]) - (a[1]-o[1])*(b[0]-o[0])
    lo, up = [], []
    for p in pts:
        while len(lo) >= 2 and cr(lo[-2], lo[-1], p) <= 0: lo.pop()
        lo.append(p)
    for p in reversed(pts):
        while len(up) >= 2 and cr(up[-2], up[-1], p) <= 0: up.pop()
        up.append(p)
    return lo[:-1] + up[:-1]

def _poly_mask(poly, h, w):
    import numpy as np
    yy, xx = np.mgrid[0:h, 0:w]
    inside = np.ones((h, w), bool)
    n = len(poly)
    for i in range(n):
        (x0, y0), (x1, y1) = poly[i], poly[(i + 1) % n]
        inside &= ((x1 - x0) * (yy - y0) - (y1 - y0) * (xx - x0)) >= 0
    return inside

_VERTS = None
def _scene_verts(sc):
    import numpy as np
    global _VERTS
    if _VERTS is not None: return _VERTS
    dg = bpy.context.evaluated_depsgraph_get(); out = []
    for o in sc.objects:
        if o.type not in ('MESH', 'FONT') or o.hide_render or getattr(o, 'is_shadow_catcher', False) or not o.visible_camera: continue
        oe = o.evaluated_get(dg)
        try: me = oe.to_mesh()
        except Exception: continue
        if me is None: continue
        co = np.empty(len(me.vertices) * 3); me.vertices.foreach_get('co', co)
        co = co.reshape(-1, 3); mw = np.array(oe.matrix_world)
        co = co @ mw[:3, :3].T + mw[:3, 3]; out.append(co); oe.to_mesh_clear()
    v = np.concatenate(out)
    if len(v) > 60000: v = v[np.random.default_rng(0).choice(len(v), 60000, replace=False)]
    _VERTS = v; return v

def _mask_render(sc, w, h):
    import numpy as np
    sc.render.resolution_x, sc.render.resolution_y = w, h
    cam = sc.camera; dg = bpy.context.evaluated_depsgraph_get()
    P = np.array(cam.calc_matrix_camera(dg, x=w, y=h)) @ np.array(cam.matrix_world.inverted())
    v = _scene_verts(sc); hv = np.c_[v, np.ones(len(v))] @ P.T
    ndc = hv[:, :2] / hv[:, 3:4]
    px = np.c_[(ndc[:, 0] + 1) / 2 * w, (1 - ndc[:, 1]) / 2 * h]
    poly = _hull(np.round(px, 1).tolist())
    return _poly_mask(poly[::-1], h, w) | _poly_mask(poly, h, w)

def fit_camera(sc, target, mask_path, az0=0, el0=30, dist0=100, lens=80):
    """Grid-search az/el/dist so the model's silhouette matches the photo's (scale/position free)."""
    import numpy as np
    ref = np.load(mask_path); h, w = ref.shape
    s = 320 / max(w, h); W_, H_ = int(w * s), int(h * s)
    ys, xs = np.nonzero(ref); hp = _hull(np.c_[xs, ys].tolist()); ref = _poly_mask(hp, h, w) | _poly_mask(hp[::-1], h, w)
    R, _ = _norm(ref)
    cam = sc.camera; cam.data.lens = lens
    import os
    if os.environ.get('CAM'):
        v = list(map(float, os.environ['CAM'].split(',')))
        if len(v) == 8:   # full pose from pnp.py: az, el, roll, dist, lens, target xyz (render at photo size, no reframing)
            a, e, r, d, lens_, tx, ty, tz = v
            place_cam(cam, (tx, ty, tz), a, e, d)
            from mathutils import Quaternion
            q = cam.rotation_euler.to_quaternion() @ Quaternion((0, 0, 1), math.radians(-r))
            cam.rotation_euler = q.to_euler(); cam.data.lens = lens_; cam.data.shift_x = cam.data.shift_y = 0
            cam.data.sensor_fit = 'AUTO'; cam.data.sensor_width = 36
            _dump_cam(sc); return (0, a, e, d)
        a, e, d = v
        place_cam(cam, target, a, e, d); frame_tight(sc, w, h); _dump_cam(sc)
        return (0, a, e, d)
    eng = sc.render.engine
    hidden = [o for o in sc.objects if o.type == 'MESH' and getattr(o, 'is_shadow_catcher', False)]
    for o in hidden: o.hide_render = True
    def score(az, el, dist):
        place_cam(cam, target, az, el, dist)
        M, _ = _norm(_mask_render(sc, W_, H_))
        return (M & R).sum() / max(1, (M | R).sum())
    best = (-1, az0, el0, dist0)
    a0, a1 = map(int, os.environ.get('AZR', '-70,70').split(','))
    e0, e1 = map(int, os.environ.get('ELR', '0,65').split(','))
    for az in range(a0, a1 + 1, max(1, (a1 - a0) // 20)):
        for el in range(e0, e1 + 1, max(1, (e1 - e0) // 11)):
            v = score(az, el, dist0)
            if v > best[0]: best = (v, az, el, dist0)
    for step in (3, 1.2, 0.5):
        improved = True
        while improved:
            improved = False
            _, a, e, d = best
            for da, de, dd in ((step, 0, 0), (-step, 0, 0), (0, step, 0), (0, -step, 0), (0, 0, step * 12), (0, 0, -step * 12)):
                if not (a0 - 2 <= a + da <= a1 + 2 and e0 - 2 <= e + de <= e1 + 2): continue
                v = score(a + da, e + de, max(30, d + dd))
                if v > best[0] + 1e-4: best = (v, a + da, e + de, max(30, d + dd)); improved = True
    for o in hidden: o.hide_render = False
    sc.render.engine = eng
    place_cam(cam, target, best[1], best[2], best[3])
    frame_tight(sc, w, h); _dump_cam(sc)
    print('FIT iou=%.4f az=%.2f el=%.2f dist=%.1f' % best, flush=True)
    return best

def frame_tight(sc, w, h, fill=0.94):
    """Zoom (focal length) and lens-shift so the model fills the frame; perspective is unchanged."""
    import numpy as np
    cam = sc.camera; cam.data.shift_x = cam.data.shift_y = 0
    for _ in range(6):
        m = _mask_render(sc, w, h); ys, xs = np.nonzero(m)
        bw, bh = (xs.max() - xs.min()) / w, (ys.max() - ys.min()) / h
        k = fill / max(bw, bh)
        cx, cy = (xs.max() + xs.min()) / 2 / w - 0.5, (ys.max() + ys.min()) / 2 / h - 0.5
        cam.data.lens *= k
        a = max(w, h)
        cam.data.shift_x += cx * w / a * k
        cam.data.shift_y -= cy * h / a * k

def _dump_cam(sc):
    """Save the final camera projection (for the render resolution) next to the output, for decal lifting."""
    import json, os, numpy as np
    W_, H_ = int(os.environ.get('RX', '1440')), int(os.environ.get('RY', '1080'))
    sc.render.resolution_x, sc.render.resolution_y = W_, H_
    dg = bpy.context.evaluated_depsgraph_get(); cam = sc.camera
    P = np.array(cam.calc_matrix_camera(dg, x=W_, y=H_)) @ np.array(cam.matrix_world.inverted())
    out = os.path.abspath(os.environ.get('OUT', 'out.png')) + '.cam.json'
    json.dump({'P': P.tolist(), 'w': W_, 'h': H_}, open(out, 'w'))

def decal(name, corners, png, ink=None, rough=0.4, push=0.004):
    """Quad through 4 world corners (TL, TR, BR, BL) textured with an RGBA decal; ink = flat colour (hex) or None to use the texture colour."""
    import os
    if not os.path.exists(png): return None
    c = [Vector(p) for p in corners]
    n = (c[1] - c[0]).cross(c[3] - c[0]).normalized()
    c = [p + n * push for p in c]
    me = bpy.data.meshes.new(name); me.from_pydata([tuple(p) for p in c], [], [(0, 3, 2, 1)])
    uv = me.uv_layers.new(); 
    for li, (u, v) in zip(range(4), [(0, 1), (0, 0), (1, 0), (1, 1)]): uv.data[li].uv = (u, v)
    o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o)
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree
    b = nt.nodes['Principled BSDF']; b.inputs['Roughness'].default_value = rough
    tex = nt.nodes.new('ShaderNodeTexImage'); tex.image = bpy.data.images.load(png); tex.extension = 'CLIP'
    tex.interpolation = 'Cubic'
    nt.links.new(tex.outputs['Alpha'], b.inputs['Alpha'])
    if ink: b.inputs['Base Color'].default_value = (*srgb(ink), 1)
    else: nt.links.new(tex.outputs['Color'], b.inputs['Base Color'])
    me.materials.append(m)
    return o
