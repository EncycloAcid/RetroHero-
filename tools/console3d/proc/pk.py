"""Helpers for consoles built from scratch (no downloadable model). cm, front = -y, z up.
Each build script: `from pk import *`, build geometry, then finish(target_z)."""
import os, sys, math
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from kit import *
import bmesh as _bm
sc = reset()

def prism(name, pts, z0, z1, material, bevel=0.0, segs=4, angle=40):
    """Extrude a 2D outline (x, y) from z0 to z1."""
    b = _bm.new(); vs = [b.verts.new((x, y, z0)) for x, y in pts]; f = b.faces.new(vs)
    ext = _bm.ops.extrude_face_region(b, geom=[f])
    _bm.ops.translate(b, verts=[e for e in ext['geom'] if isinstance(e, _bm.types.BMVert)], vec=(0, 0, z1 - z0))
    _bm.ops.recalc_face_normals(b, faces=b.faces)
    me = bpy.data.meshes.new(name); b.to_mesh(me); b.free()
    o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o)
    if bevel > 0:
        m = o.modifiers.new('bevel', 'BEVEL'); m.width = bevel; m.segments = segs; m.limit_method = 'ANGLE'; m.angle_limit = math.radians(angle)
    o.data.materials.append(material)
    for p in o.data.polygons: p.use_smooth = True
    return o

def loft(name, sections, material, bevel=0.0, segs=4, cap=True):
    """Skin a list of (z, [(x, y)...]) outlines with the same point count."""
    b = _bm.new(); rings = []
    for z, pts in sections: rings.append([b.verts.new((x, y, z)) for x, y in pts])
    n = len(rings[0])
    for r0, r1 in zip(rings, rings[1:]):
        for i in range(n): b.faces.new((r0[i], r0[(i + 1) % n], r1[(i + 1) % n], r1[i]))
    if cap: b.faces.new(rings[0][::-1]); b.faces.new(rings[-1])
    _bm.ops.recalc_face_normals(b, faces=b.faces)
    me = bpy.data.meshes.new(name); b.to_mesh(me); b.free()
    o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o)
    if bevel > 0:
        m = o.modifiers.new('bevel', 'BEVEL'); m.width = bevel; m.segments = segs; m.limit_method = 'ANGLE'; m.angle_limit = math.radians(30)
    o.data.materials.append(material)
    for p in o.data.polygons: p.use_smooth = True
    return o

def rrect(x0, x1, y0, y1, r_fl, r_fr=None, r_br=None, r_bl=None, steps=12):
    r_fr = r_fl if r_fr is None else r_fr; r_br = r_fl if r_br is None else r_br; r_bl = r_fl if r_bl is None else r_bl
    pts = outline(x1 - x0, y1 - y0, (r_fl, r_fr, r_br, r_bl), steps)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    return [(cx + x, cy + y) for x, y in pts]

def resample(pts, n):
    """Resample a closed polyline to n points evenly by length (for lofting)."""
    import numpy as np
    P = np.array(pts + [pts[0]], float); d = np.r_[0, np.cumsum(np.hypot(*np.diff(P, axis=0).T))]
    t = np.linspace(0, d[-1], n, endpoint=False)
    return list(zip(np.interp(t, d, P[:, 0]), np.interp(t, d, P[:, 1])))

def inset(pts, k, cx=0.0, cy=0.0):
    """Scale an outline about (cx, cy) by k (cheap offset for lofts)."""
    return [(cx + (x - cx) * k, cy + (y - cy) * k) for x, y in pts]

def topdecal(s, x, y, z, size, material, kind='bold', rot=0.0, spacing=1.0, width=None, align='CENTER'):
    o = label(s, (x, y, z), size, material, rot=(0, 0, math.radians(rot)), kind=kind, extrude=0.0, spacing=spacing, align=align)
    if width: fit_width(o, width)
    return o

def frontdecal(s, x, y, z, size, material, kind='bold', spacing=1.0, width=None, align='CENTER'):
    o = label(s, (x, y, z), size, material, kind=kind, extrude=0.0, spacing=spacing, align=align)
    if width: fit_width(o, width)
    return o

def finish(target=(0, 0, 2), default_out='out.png'):
    studio(sc, target=target, cam_dist=100, cam_elev=35, cam_az=20, lens=float(os.environ.get('LENS', '50')), samples=int(os.environ.get('S', '64')))
    if os.environ.get('FIT'): fit_camera(sc, target, os.environ['FIT'], lens=float(os.environ.get('LENS', '50')))
    render(sc, os.path.abspath(os.environ.get('OUT', default_out)))

def xprism(name, yz, x0, x1, material, bevel=0.0, segs=4, angle=40):
    """Extrude a side profile [(y, z)...] across x from x0 to x1."""
    from mathutils import Matrix
    o = prism(name, yz, x0, x1, material, bevel=bevel, segs=segs, angle=angle)
    # local (a, b, c) = (y, z, x)
    M = Matrix(((0, 0, 1, 0), (1, 0, 0, 0), (0, 1, 0, 0), (0, 0, 0, 1)))
    o.data.transform(M); o.data.update()
    return o

def slopedecal(s, x, y, z, size, material, angle_deg, kind='bold', spacing=1.0, width=None, align='CENTER'):
    """Text lying on a surface tilted up toward the back by angle_deg (reads from the front)."""
    o = label(s, (x, y, z), size, material, rot=(math.radians(angle_deg), 0, 0), kind=kind, extrude=0.0, spacing=spacing, align=align)
    if width: fit_width(o, width)
    return o

def gradmat(name, stops, axis_from, axis_to, rough=0.4, metal=0.0):
    """Material whose colour runs through hex `stops` along world x from axis_from to axis_to."""
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree
    b = nt.nodes['Principled BSDF']; b.inputs['Roughness'].default_value = rough; b.inputs['Metallic'].default_value = metal
    tc = nt.nodes.new('ShaderNodeTexCoord'); sep = nt.nodes.new('ShaderNodeSeparateXYZ')
    mr = nt.nodes.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = axis_from; mr.inputs['From Max'].default_value = axis_to
    cr = nt.nodes.new('ShaderNodeValToRGB'); el = cr.color_ramp.elements
    while len(el) < len(stops): el.new(0.5)
    for i, h in enumerate(stops): el[i].position = i / (len(stops) - 1); el[i].color = (*srgb(h), 1)
    nt.links.new(tc.outputs['Object'], sep.inputs[0]); nt.links.new(sep.outputs['X'], mr.inputs['Value'])
    nt.links.new(mr.outputs['Result'], cr.inputs['Fac']); nt.links.new(cr.outputs['Color'], b.inputs['Base Color'])
    return m

def tube(name, pts, r, material, segs=8):
    """Round tube along a list of (x, y, z) points (cables, coiled cords)."""
    cu = bpy.data.curves.new(name, 'CURVE'); cu.dimensions = '3D'; cu.bevel_depth = r; cu.bevel_resolution = 3
    sp = cu.splines.new('POLY'); sp.points.add(len(pts) - 1)
    for p, q in zip(sp.points, pts): p.co = (*q, 1)
    o = bpy.data.objects.new(name, cu); bpy.context.collection.objects.link(o); cu.materials.append(material)
    return o

def grille(prefix, x0, x1, y0, y1, z, n, material, along='x', depth=0.1, slot=0.22):
    """n dark slots across a rectangle (along='x': slots run along x, stacked in y)."""
    for i in range(n):
        t = (i + 0.5) / n
        if along == 'x': box(f'{prefix}{i}', (x1 - x0, slot, depth), ((x0 + x1) / 2, y0 + (y1 - y0) * t, z), material, bevel=0.03, segs=2)
        else: box(f'{prefix}{i}', (slot, y1 - y0, depth), (x0 + (x1 - x0) * t, (y0 + y1) / 2, z), material, bevel=0.03, segs=2)

def checkmat(name, a, b, scale, rough=0.45, coat=0.1):
    """Two-colour fine checker (carbon / dotted plastic look), scale = cells per object unit."""
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree
    bs = nt.nodes['Principled BSDF']; bs.inputs['Roughness'].default_value = rough; bs.inputs['Coat Weight'].default_value = coat
    tc = nt.nodes.new('ShaderNodeTexCoord'); ck = nt.nodes.new('ShaderNodeTexChecker'); ck.inputs['Scale'].default_value = scale
    ck.inputs['Color1'].default_value = (*srgb(a), 1); ck.inputs['Color2'].default_value = (*srgb(b), 1)
    nt.links.new(tc.outputs['Object'], ck.inputs['Vector']); nt.links.new(ck.outputs['Color'], bs.inputs['Base Color'])
    return m
