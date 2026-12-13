# ROUGH=mat:mul[:add],... scales a material's roughness (texture or value). VALMUL=mat:mul,... scales its base colour.
for _spec in filter(None, os.environ.get('ROUGH', '').split(',')):
    _q = _spec.split(':'); _m = bpy.data.materials.get(_q[0])
    if not _m or not _m.use_nodes: print('no rough mat', _q[0]); continue
    _nt = _m.node_tree; _b = _nt.nodes.get('Principled BSDF'); _in = _b.inputs['Roughness']
    _mul = float(_q[1]); _add = float(_q[2]) if len(_q) > 2 else 0.0
    if _in.links:
        _src = _in.links[0].from_socket; _mn = _nt.nodes.new('ShaderNodeMath'); _mn.operation = 'MULTIPLY_ADD'
        _mn.inputs[1].default_value = _mul; _mn.inputs[2].default_value = _add
        _nt.links.new(_src, _mn.inputs[0]); _nt.links.new(_mn.outputs[0], _in)
    else:
        _in.default_value = _in.default_value * _mul + _add
for _spec in filter(None, os.environ.get('VALMUL', '').split(',')):
    _n, _v = _spec.split(':'); _m = bpy.data.materials.get(_n)
    _nt = _m.node_tree; _b = _nt.nodes.get('Principled BSDF'); _in = _b.inputs['Base Color']
    if not _in.links: continue
    _src = _in.links[0].from_socket; _hs = _nt.nodes.new('ShaderNodeHueSaturation')
    _hs.inputs['Value'].default_value = float(_v); _nt.links.new(_src, _hs.inputs['Color']); _nt.links.new(_hs.outputs['Color'], _in)
# NOTRANS=mat,... (or *) turns transmission off (some models ship an opaque shell as glass).
for _n in filter(None, os.environ.get('NOTRANS', '').split(',')):
    for _m in [m for m in bpy.data.materials if m.use_nodes and (_n == '*' or m.name == _n)]:
        _b = _m.node_tree.nodes.get('Principled BSDF')
        if not _b: continue
        _in = _b.inputs.get('Transmission Weight') or _b.inputs.get('Transmission')
        for _l in list(_in.links): _m.node_tree.links.remove(_l)
        _in.default_value = 0.0; print('NOTRANS', _m.name)
# NONORMAL=mat,... drops a material's normal map.
for _n in filter(None, os.environ.get('NONORMAL', '').split(',')):
    _m = bpy.data.materials.get(_n); _b = _m.node_tree.nodes.get('Principled BSDF')
    for _l in list(_b.inputs['Normal'].links): _m.node_tree.links.remove(_l)
    print('NONORMAL', _n)
exec(open('hooks/tint.py').read())
