# Switch laser scan (one mesh, one texture): tint the Joy-Con shells neon blue / neon red by x position,
# and make the front glass glossy. Thresholds are in import coords (mm), mapped through root.
_k = root.scale[0]; _ox = root.location[0]
_L = -54.6 * _k + _ox; _R = 118.7 * _k + _ox
_FRONT = 0.4 * root.scale[1] + root.location[1]
for _o in [o for o in bpy.context.scene.objects if o.type == 'MESH' and o.data.materials]:
    for _m in _o.data.materials:
        nt = _m.node_tree; b = nt.nodes.get('Principled BSDF')
        texs = [n for n in nt.nodes if n.type == 'TEX_IMAGE']
        if b is None or not texs: continue
        tex = texs[0]
        N = nt.nodes.new; Lk = nt.links.new
        geo = N('ShaderNodeNewGeometry'); sep = N('ShaderNodeSeparateXYZ'); Lk(geo.outputs['Position'], sep.inputs[0])
        def cmp(op, a, v):
            m = N('ShaderNodeMath'); m.operation = op; Lk(a, m.inputs[0]); m.inputs[1].default_value = v; return m.outputs[0]
        left = cmp('LESS_THAN', sep.outputs['X'], _L); right = cmp('GREATER_THAN', sep.outputs['X'], _R)
        bw = N('ShaderNodeRGBToBW'); Lk(tex.outputs['Color'], bw.inputs[0])
        mr = N('ShaderNodeMapRange'); Lk(bw.outputs[0], mr.inputs['Value']); mr.inputs['From Min'].default_value = 0.014; mr.inputs['From Max'].default_value = 0.024
        flat = cmp('GREATER_THAN', sep.outputs['Y'], -0.2 * root.scale[1] + root.location[1])   # sticks/buttons stick out in front
        shm = N('ShaderNodeMath'); shm.operation = 'MULTIPLY'; Lk(mr.outputs['Result'], shm.inputs[0]); Lk(flat, shm.inputs[1])
        shell = shm.outputs[0]
        gain = cmp('MULTIPLY', bw.outputs[0], 1 / 0.040)
        def tint(rgb, mask):
            c = N('ShaderNodeRGB'); c.outputs[0].default_value = (*rgb, 1)
            mul = N('ShaderNodeMixRGB'); mul.blend_type = 'MULTIPLY'; mul.inputs[0].default_value = 1
            Lk(c.outputs[0], mul.inputs[1]); g = N('ShaderNodeCombineXYZ')
            for i in range(3): Lk(gain, g.inputs[i])
            Lk(g.outputs[0], mul.inputs[2])
            mm = N('ShaderNodeMath'); mm.operation = 'MULTIPLY'; Lk(mask, mm.inputs[0]); Lk(shell, mm.inputs[1])
            return mul.outputs[0], mm.outputs[0]
        # neon blue #00C3E3 and neon red #FF4554 (linear)
        bcol, bm = tint((0.0, 0.55, 0.77), left); rcol, rm = tint((1.0, 0.06, 0.09), right)
        m1 = N('ShaderNodeMixRGB'); Lk(bm, m1.inputs[0]); Lk(tex.outputs['Color'], m1.inputs[1]); Lk(bcol, m1.inputs[2])
        m2 = N('ShaderNodeMixRGB'); Lk(rm, m2.inputs[0]); Lk(m1.outputs[0], m2.inputs[1]); Lk(rcol, m2.inputs[2])
        dk = N('ShaderNodeMixRGB'); dk.blend_type = 'MULTIPLY'; dk.inputs[2].default_value = (0.45, 0.45, 0.47, 1)
        Lk(m2.outputs[0], dk.inputs[1])
        Lk(dk.outputs[0], b.inputs['Base Color'])
        # glossy front glass: normal facing -Y, between the Joy-Cons
        nsep = N('ShaderNodeSeparateXYZ'); Lk(geo.outputs['Normal'], nsep.inputs[0])
        facing = cmp('LESS_THAN', nsep.outputs['Y'], -0.85)
        inx = N('ShaderNodeMath'); inx.operation = 'MULTIPLY'
        Lk(cmp('GREATER_THAN', sep.outputs['X'], _L + 0.05), inx.inputs[0]); Lk(cmp('LESS_THAN', sep.outputs['X'], _R - 0.05), inx.inputs[1])
        glass = N('ShaderNodeMath'); glass.operation = 'MULTIPLY'; Lk(facing, glass.inputs[0]); Lk(inx.outputs[0], glass.inputs[1])
        rough = N('ShaderNodeMapRange'); Lk(glass.outputs[0], rough.inputs['Value']); rough.inputs['To Min'].default_value = 0.55; rough.inputs['To Max'].default_value = 0.04
        Lk(rough.outputs['Result'], b.inputs['Roughness'])
        Lk(glass.outputs[0], dk.inputs[0])   # darker black glass
