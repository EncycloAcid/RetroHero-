# Some exported models carry absurd IORs (e.g. 1000), which turns plastic into tinted mirror.
for _m in bpy.data.materials:
    if not _m.use_nodes: continue
    _b = _m.node_tree.nodes.get('Principled BSDF')
    if _b and _b.inputs['IOR'].default_value > 3 and 'glas' not in _m.name:
        _b.inputs['IOR'].default_value = 1.5
        _b.inputs['Specular Tint'].default_value = (1, 1, 1, 1)
