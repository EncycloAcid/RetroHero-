# GameCube: swing extra objects (the lid's underside plate, added with ADDBOX) with the lid.
exec(open('hooks/fix_ior.py').read())
_deg = float(os.environ.get('LIDDEG', '0'))
if _deg:
    _P = Vector((0.0, 0.80, 1.29))
    _M = Matrix.Translation(_P) @ Matrix.Rotation(math.radians(_deg), 4, 'X') @ Matrix.Translation(-_P)
    for _n in filter(None, os.environ.get('LIDEXTRA', '').split(',')):
        _o = bpy.data.objects.get(_n)
        if _o is None: print('no lid extra', _n); continue
        _Bm = _o.matrix_basis.copy(); _T = _Bm.inverted() @ _M @ _Bm   # mesh-local <-> import coords
        for _v in _o.data.vertices: _v.co = _T @ _v.co
        _o.data.update()
