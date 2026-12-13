# TINT=mat:hue_shift:sat_mul:val_mul,... puts a Hue/Saturation/Value node after a material's base colour.
# MOVEOBJ=name:dx:dy:dz,... moves objects by an offset in import coordinates (exact names).
for _spec in filter(None, os.environ.get('TINT', '').split(',')):
    _n, _h, _s, _v = _spec.split(':'); _m = bpy.data.materials.get(_n)
    if not _m or not _m.use_nodes: print('no tint mat', _n); continue
    _nt = _m.node_tree; _b = _nt.nodes.get('Principled BSDF'); _in = _b.inputs['Base Color']
    if not _in.links: print('no tex', _n); continue
    _src = _in.links[0].from_socket; _hs = _nt.nodes.new('ShaderNodeHueSaturation')
    _hs.inputs['Hue'].default_value = 0.5 + float(_h); _hs.inputs['Saturation'].default_value = float(_s); _hs.inputs['Value'].default_value = float(_v)
    _nt.links.new(_src, _hs.inputs['Color']); _nt.links.new(_hs.outputs['Color'], _in)
_R3 = root.matrix_world.to_3x3()
for _spec in filter(None, os.environ.get('MOVEOBJ', '').split(',')):
    _n, _dx, _dy, _dz = _spec.split(':'); _o = bpy.data.objects.get(_n)
    if not _o: print('no obj', _n); continue
    _o.matrix_world.translation += _R3 @ Vector((float(_dx), float(_dy), float(_dz)))
exec(open('hooks/fix_ior.py').read())
