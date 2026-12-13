# Builds a Sega CD Model 2 (base unit + CD drive) around the Genesis Model 2 model, in cm, front = -y.
# Run with GLTF=genesis_2 UNIT=0.0448 HIDE="Cap 1,Cap 2". Genesis is shifted left and lifted onto the base plate.
import bmesh as _bm
GX, BASEZ = -6.35, 1.6   # Genesis spans x -17.3..4.6
root.location.x += GX; root.location.z += BASEZ
bpy.context.view_layer.update()
print('ROOT2', tuple(root.location), tuple(root.scale))

def prism(name, pts, z0, z1, material, bevel=0.0, segs=4, angle=40):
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

def rrect(x0, x1, y0, y1, r_fl, r_fr, r_br, r_bl, steps=12):
    w, h = x1 - x0, y1 - y0
    pts = outline(w, h, (r_fl, r_fr, r_br, r_bl), steps)   # (bottom-left, bottom-right, top-right, top-left) = front-left, front-right, back-right, back-left
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    return [(cx + x, cy + y) for x, y in pts]

blk = mat('scd_black', srgb('#1a1a1c'), 0.36, coat=0.15)
lidm = mat('scd_lid', srgb('#141416'), 0.3, coat=0.25)
grey = mat('scd_grey', srgb('#4c4d52'), 0.26, metal=0.25, coat=0.3)
dark = mat('scd_dark', srgb('#08080a'), 0.6)
ink = mat('scd_ink', srgb('#e8e8ea'), 0.5)
oval = mat('scd_oval', srgb('#3b3c40'), 0.3, coat=0.3)
led = mat('scd_led', srgb('#3a0d0d'), 0.25, coat=0.5)

# Base plate under both units, with a soft front lip.
prism('scd_base', rrect(-17.7, 23.7, -11.6, 10.8, 1.0, 6.0, 1.2, 1.0), 0.0, BASEZ + 0.05, blk, bevel=0.55)
# CD drive: grey lower front band and black upper shell.
X0, X1, Y0, Y1 = 4.95, 23.1, -10.6, 10.6
prism('scd_band', rrect(X0, X1, Y0, Y1, 0.8, 5.4, 1.0, 0.6), BASEZ, 3.3, grey, bevel=0.35)
prism('scd_shell', rrect(X0 + 0.05, X1 - 0.05, Y0 + 0.12, Y1, 0.8, 5.3, 1.0, 0.6), 3.25, 5.05, blk, bevel=0.85, segs=6)
if os.environ.get('SCDWELL'):   # open-lid renders: the disc well under the lid
    _w = prism('scd_wellcut', rrect(6.85, 21.25, -6.85, 8.75, 1.1, 3.0, 1.1, 1.1), 3.9, 6.0, dark)
    cut(bpy.data.objects['scd_shell'], _w); _w.hide_render = True; _w.hide_viewport = True
# Lid and its grip.
prism('scd_lid', rrect(6.5, 21.6, -7.2, 9.1, 1.4, 3.4, 1.4, 1.4), 5.0, 5.2, lidm, bevel=0.08, segs=3)
g = cyl('scd_grip', 1.0, 0.16, (16.2, -5.0, 5.2), oval, bevel=0.06, verts=64); g.scale = (2.7, 1.15, 1.0)
# Back vent grille across the CD drive.
for i in range(54):
    box(f'scd_vent{i}', (0.13, 0.85, 0.12), (6.2 + i * 0.3, 10.05, 5.02), dark, bevel=0.02, segs=1)
# Lid printing: SEGA CD logo at the back, compact disc mark, small type on the band.
label('SEGA', (16.6, 7.75, 5.212), 0.95, ink, rot=(0, 0, 0), kind='black', extrude=0.0, spacing=1.1)
fr = prism('scd_logobox', rrect(14.65, 18.55, 7.25, 8.65, 0.25, 0.25, 0.25, 0.25), 5.2, 5.205, ink)
fr2 = prism('scd_logohole', rrect(14.75, 18.45, 7.35, 8.55, 0.2, 0.2, 0.2, 0.2), 5.2, 5.207, lidm)
cdo = cyl('scd_cdo', 0.62, 0.006, (19.6, 7.95, 5.205), ink, bevel=0, verts=48)
label('CD', (19.6, 7.69, 5.212), 0.6, lidm, rot=(0, 0, 0), kind='black', extrude=0.0)
label('disc', (9.6, -0.6, 5.21), 0.75, ink, rot=(0, 0, 0), kind='slab', extrude=0.0)
label('COMPACT', (9.6, 0.25, 5.21), 0.32, ink, rot=(0, 0, 0), kind='bold', extrude=0.0)
# Front: ACCESS lamp and OPEN button on the grey band.
cyl('scd_access', 0.16, 0.12, (7.1, Y0 - 0.02, 2.4), led, rot=(math.radians(90), 0, 0), bevel=0.02, verts=32)
label('ACCESS', (8.55, Y0 - 0.03, 2.22), 0.34, ink, kind='bold', extrude=0.0, spacing=1.2)
box('scd_open', (1.5, 0.35, 0.75), (17.4, Y0 - 0.05, 2.4), dark, bevel=0.15, segs=3)
label('OPEN', (17.4, Y0 - 0.06, 1.82), 0.3, ink, kind='bold', extrude=0.0, spacing=1.2)
for o in [o for o in bpy.data.objects if o.name.startswith('scd_') or o.type == 'FONT']:
    o.parent = None
exec(open('hooks/fix_ior.py').read())
