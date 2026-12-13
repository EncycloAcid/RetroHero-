# Shade meshes smooth by angle (hides low-poly facets on flat-shaded downloads). SMOOTHSUB=name,... also subdivides those.
_ang = math.radians(float(os.environ.get('SMOOTHDEG', '40')))
_sub = set(filter(None, os.environ.get('SMOOTHSUB', '').split(',')))
for _o in [o for o in bpy.data.objects if o.type == 'MESH' and o.name != 'root']:
    _d = _o.data
    if _d.has_custom_normals:
        bpy.context.view_layer.objects.active = _o
        with bpy.context.temp_override(object=_o, active_object=_o): bpy.ops.mesh.customdata_custom_splitnormals_clear()
    for _p in _d.polygons: _p.use_smooth = True
    try: _d.set_sharp_from_angle(angle=_ang)
    except Exception as _e: print('smooth', _o.name, _e)
    if _o.name in _sub:
        _m = _o.modifiers.new('sub', 'SUBSURF'); _m.levels = _m.render_levels = int(os.environ.get('SUBLV', '2'))
