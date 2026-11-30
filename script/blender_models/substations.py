"""Builds the substations (distribution and step-up) in Blender, with their textures.

Drawn by the substation's render in the mod's frame: the node block at the middle of the front edge; the substation
spans x -0.5..2.5 (front at -x), z -1.5..1.5, y -0.5..2.5. Parts, as before:

    main                 the substation
    p0, g0, p1, g1       the bushing tips the grid lines hang from: high voltage on the left (-z), low on the right
    lamphv, lamplv       each breaker's lamp, lit green while closed
    triphv, triplv       red, drawn lit when that breaker has tripped

The bushings and those parts stay where they were, so the lines hang from the same points. The texture and geometry
helpers are the inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN Substations', made if missing), from the root of the repository:

    build(); save_blend('substation'); save_blend('substationstepup')
    blender --background --python script/blender_export.py -- <each model/<f>/<f>.blend>
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_inv = {'__file__': os.path.join(_here, 'inverters.py'), '__name__': 'inverters_helpers'}
exec(compile(open(_inv['__file__'], encoding='utf-8').read(), _inv['__file__'], 'exec'), _inv)
Canvas, Part, material, text, text_width, shade, FONT, TEX = (
    _inv[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'shade', 'FONT', 'TEX'))
FONT.update({'D': ['110', '101', '101', '101', '110'], 'A': ['111', '101', '111', '101', '101'],
             'N': ['1001', '1101', '1011', '1001', '1001'], 'G': ['111', '100', '101', '101', '111'],
             'E': ['111', '100', '110', '100', '111'], 'R': ['110', '101', '110', '101', '101']})

MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))
VARIANTS = {'substation': (55, 110, 200), 'substationstepup': (235, 110, 20)}
FOLDERS = list(VARIANTS)
SUPPLY = (240, 140, 20)


def paint(label):
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('tank', (88, 104, 92), 5), ('tanklight', (100, 118, 104), 4), ('tankdark', (70, 84, 74), 4),
        ('porcelain', (120, 70, 45), 5), ('porcelaindark', (92, 52, 34), 4), ('cap', (170, 174, 180), 4),
        ('cabinet', (165, 168, 172), 4), ('cabinetdark', (128, 132, 136), 4), ('seam', (70, 72, 76), 2),
        ('handle', (40, 42, 46), 2), ('green', (60, 200, 70), 0), ('red', (205, 40, 35), 0), ('label', label, 1),
        ('steel', (150, 155, 160), 5), ('steeldark', (95, 100, 106), 5), ('panel', (40, 44, 48), 3),
        ('lcd', (40, 70, 45), 2), ('yellow', (230, 200, 40), 2), ('concrete', (150, 148, 142), 6),
        ('copper', (176, 110, 62), 6), ('supply', SUPPLY, 0), ('polymer', (90, 96, 92), 4),
        ('plate', (220, 220, 214), 2),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    # Gravel, 32 x 32.
    x0, y0 = 0, 32
    for y in range(32):
        for x in range(32):
            v = c.rnd()
            col = (120, 118, 112) if v < 0.3 else (150, 146, 138) if v < 0.7 else (176, 172, 164)
            c.set(x0 + x, y0 + y, [k + int((c.rnd() - 0.5) * 16) for k in col])
    r['gravel'] = (x0, y0, x0 + 32, y0 + 32)
    # Radiator fins, 16 x 16: vertical channels.
    x0, y0 = 32, 32
    for x in range(16):
        col = (82, 98, 86) if x % 4 < 2 else (60, 72, 64)
        c.rect(x0 + x, y0, x0 + x + 1, y0 + 16, col, 3)
    r['radiator'] = (x0, y0, x0 + 16, y0 + 16)
    # Louvres, 16 x 16.
    x0, y0 = 48, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, (110, 114, 118), 2)
    for k in range(0, 16, 3):
        c.rect(x0, y0 + k, x0 + 16, y0 + k + 1, (175, 178, 182))
        c.rect(x0, y0 + k + 1, x0 + 16, y0 + k + 2, (70, 72, 76))
    r['louvres'] = (x0, y0, x0 + 16, y0 + 16)
    # The danger sign, 32 x 16: DANGER in white on red, a black flash under it.
    x0, y0 = 64, 32
    c.rect(x0, y0, x0 + 32, y0 + 16, (240, 240, 236), 1)
    c.rect(x0 + 1, y0 + 1, x0 + 31, y0 + 8, (200, 30, 30))
    text(c, x0 + (32 - text_width('DANGER')) // 2, y0 + 2, 'DANGER', (250, 250, 250))
    for a, b in ((15, 9), (14, 11), (16, 11), (15, 13)):
        c.rect(x0 + a, y0 + b, x0 + a + 2, y0 + b + 2, (20, 20, 20))
    r['danger'] = (x0, y0, x0 + 32, y0 + 16)
    return c, r


def cylinder(part, axis, center, radius, length, side, cap, sides=8, caps='ab'):
    """An octagonal cylinder along y or z from center (its start) for [length]."""
    cx, cy, cz = center
    pts = [(radius * math.cos(2 * math.pi * (k + 0.5) / sides), radius * math.sin(2 * math.pi * (k + 0.5) / sides))
           for k in range(sides)]

    def at(a, b, t):
        if axis == 'y':
            return (cx + a, cy + t, cz + b)
        return (cx + a, cy + b, cz + t)

    for k in range(sides):
        (a0, b0), (a1, b1) = pts[k], pts[(k + 1) % sides]
        mid = 2 * math.pi * (k + 1) / sides
        n = (math.cos(mid), 0, math.sin(mid)) if axis == 'y' else (math.cos(mid), math.sin(mid), 0)
        v_axis = (0, 1, 0) if axis == 'y' else (0, 0, 1)
        u_axis = (-math.sin(mid), 0, math.cos(mid)) if axis == 'y' else (-math.sin(mid), math.cos(mid), 0)
        part.quad([at(a0, b0, 0), at(a1, b1, 0), at(a1, b1, length), at(a0, b0, length)], side, n, u_axis, v_axis)
    if 'b' in caps:
        n = (0, 1, 0) if axis == 'y' else (0, 0, 1)
        part.quad([at(a, b, length) for a, b in pts], cap, n, (1, 0, 0), (0, 0, -1) if axis == 'y' else (0, 1, 0))
    if 'a' in caps:
        n = (0, -1, 0) if axis == 'y' else (0, 0, -1)
        part.quad([at(a, b, 0) for a, b in pts], cap, n, (1, 0, 0), (0, 0, 1) if axis == 'y' else (0, -1, 0))


def make_parts(col, mat, r, stepup):
    m = Part('main')
    parts = {name: Part(name) for name in ('p0', 'g0', 'p1', 'g1', 'lamphv', 'triphv', 'lamplv', 'triplv')}
    # The pad, gravel on top.
    m.box((-0.5, -0.5, -1.5), (2.5, -0.38, 1.5), r['concrete'], faces='xXyzZY', rects={'Y': r['gravel']})
    # The fence: posts, a top and a middle rail round the back and sides, a gate frame at the front, a danger sign.
    posts = [(-0.45, -1.45), (-0.45, 1.38), (2.38, -1.45), (2.38, 1.38), (0.95, -1.45), (0.95, 1.38),
             (2.38, -0.04), (-0.45, -0.6), (-0.45, 0.53)]
    for x, z in posts:
        m.box((x, -0.38, z), (x + 0.07, 1.0, z + 0.07), r['steel'])
    for y in (0.35, 0.95):
        m.box((-0.45, y, -1.45), (2.45, y + 0.04, -1.42), r['steeldark'], faces='xXyYzZ')
        m.box((-0.45, y, 1.42), (2.45, y + 0.04, 1.45), r['steeldark'], faces='xXyYzZ')
        m.box((2.4, y, -1.42), (2.43, y + 0.04, 1.42), r['steeldark'], faces='xXyYzZ')
        for z0, z1 in ((-1.42, -0.6), (0.6, 1.42)):
            m.box((-0.43, y, z0), (-0.4, y + 0.04, z1), r['steeldark'], faces='xXyYzZ')
    m.box((-0.45, 0.95, -0.6), (-0.38, 1.0, 0.6), r['steeldark'], faces='xXyYzZ')        # the gate's header
    for z0, z1 in ((-1.25, -0.7), (0.7, 1.25)):
        # Seen from the front (-x), +z is to the right and +y up.
        sign = [(-0.47, 0.55, z0), (-0.47, 0.55, z1), (-0.47, 0.85, z1), (-0.47, 0.85, z0)]
        m.quad(sign, r['danger'], (-1, 0, 0), (0, 0, 1), (0, 1, 0))
    # The transformer: a base skid, the tank with lifting lugs, a nameplate, a valve and an earthing strap.
    m.box((0.25, -0.38, -0.8), (1.95, -0.3, 0.8), r['steeldark'])
    m.box((0.3, -0.3, -0.75), (1.9, 1.3, 0.75), r['tank'], faces='xXzZY', rects={'x': r['tanklight']})
    for x in (0.4, 1.8):
        for z in (-0.75, 0.75):
            zz = (z - 0.03, z) if z < 0 else (z, z + 0.03)
            m.box((x - 0.04, 1.2, zz[0]), (x + 0.04, 1.3, zz[1]), r['tankdark'], faces='xXyYzZ')
    m.box((0.29, 0.75, -0.3), (0.3, 1.0, 0.3), r['plate'], faces='x')
    m.box((0.27, -0.2, 0.5), (0.3, -0.1, 0.6), r['steel'], faces='xyYzZ')
    m.box((0.29, -0.38, -0.62), (0.3, 0.6, -0.58), r['copper'], faces='x')
    # The on-load tap changer's compartment on the low voltage side, with a vent.
    m.box((0.6, 0.1, 0.75), (1.2, 0.9, 0.9), r['tankdark'], faces='xXyYZ')
    m.box((0.75, 0.4, 0.9), (1.05, 0.65, 0.905), r['louvres'], faces='Z')
    # Radiator banks at the back, with their header pipes.
    for z0 in (-0.62, -0.12, 0.38):
        m.box((1.9, -0.15, z0), (2.28, 1.1, z0 + 0.24), r['radiator'], faces='xXzZ', rects={'x': r['radiator']})
        m.box((1.9, 1.1, z0 + 0.06), (2.28, 1.16, z0 + 0.18), r['tankdark'], faces='XyYzZ')
        m.box((1.9, -0.21, z0 + 0.06), (2.28, -0.15, z0 + 0.18), r['tankdark'], faces='XyYzZ')
    # The conservator on top, on its stand, with its pipe down to the tank.
    cylinder(m, 'z', (1.4, 1.6, -0.6), 0.22, 1.2, r['tank'], r['tankdark'])
    m.box((1.3, 1.3, -0.45), (1.5, 1.4, -0.35), r['tankdark'], faces='xXzZ')
    m.box((1.3, 1.3, 0.35), (1.5, 1.4, 0.45), r['tankdark'], faces='xXzZ')
    m.box((1.36, 1.3, -0.03), (1.42, 1.4, 0.03), r['steeldark'], faces='xXzZ')
    # The control panel at the front, with its screen and the substation's label.
    m.box((-0.4, -0.38, -0.3), (-0.1, 0.9, 0.3), r['cabinet'], faces='xXyYzZ')
    m.box((-0.41, 0.4, -0.22), (-0.4, 0.8, 0.22), r['lcd'], faces='x')
    m.box((-0.41, 0.1, -0.25), (-0.4, 0.2, 0.25), r['label'], faces='x')
    # The breaker cabinets: doors with seams and handles, vents under their roofs.
    for z0, z1 in ((-1.4, -0.95), (0.95, 1.4)):
        m.box((0.2, -0.38, z0), (1.3, 0.9, z1), r['cabinet'], faces='xXyYzZ')
        m.box((0.18, 0.9, z0 - 0.02), (1.32, 0.95, z1 + 0.02), r['cabinetdark'])
        m.box((0.199, -0.3, (z0 + z1) / 2 - 0.003), (0.2, 0.85, (z0 + z1) / 2 + 0.003), r['seam'], faces='x')
        for zh in ((z0 + z1) / 2 - 0.06, (z0 + z1) / 2 + 0.03):
            m.box((0.18, 0.25, zh), (0.2, 0.4, zh + 0.03), r['handle'], faces='xyYzZ')
        zf = z0 - 0.001 if z0 < 0 else z1
        m.box((0.4, 0.6, min(zf, zf + 0.001)), (1.1, 0.8, max(zf, zf + 0.001)), r['louvres'],
              faces='z' if z0 < 0 else 'Z')
    parts['lamphv'].box((0.19, 0.7, -1.3), (0.2, 0.8, -1.2), r['green'], faces='x')
    parts['triphv'].box((0.19, 0.55, -1.3), (0.2, 0.65, -1.2), r['red'], faces='x')
    parts['lamplv'].box((0.19, 0.7, 1.2), (0.2, 0.8, 1.3), r['green'], faces='x')
    parts['triplv'].box((0.19, 0.55, 1.2), (0.2, 0.65, 1.3), r['red'], faces='x')

    # The bushings, as before (the lines hang from their tips), and surge arresters beside the high voltage ones.
    def bushing(x, z, height, tip):
        y = 1.3
        while y < 1.3 + height:
            cylinder(m, 'y', (x, y, z), 0.09, 0.06, r['porcelain'], r['porcelain'])
            cylinder(m, 'y', (x, y + 0.06, z), 0.06, 0.05, r['porcelaindark'], r['porcelain'])
            y += 0.11
        cylinder(m, 'y', (x, y, z), 0.05, 0.05, r['cap'], r['cap'])
        parts[tip].box((x - 0.03, y + 0.05, z - 0.03), (x + 0.03, y + 0.11, z + 0.03), r['cap'])

    bushing(0.7, -0.55, 0.95, 'p0')
    bushing(1.4, -0.55, 0.95, 'g0')
    bushing(0.7, 0.55, 0.5, 'p1')
    bushing(1.4, 0.55, 0.5, 'g1')
    for x in (0.7, 1.4):
        y = 1.3
        while y < 1.9:
            cylinder(m, 'y', (x, y, -0.3), 0.045, 0.04, r['polymer'], r['polymer'])
            cylinder(m, 'y', (x, y + 0.04, -0.3), 0.03, 0.04, r['polymer'], r['polymer'])
            y += 0.08
        cylinder(m, 'y', (x, y, -0.3), 0.03, 0.04, r['cap'], r['cap'])
    if stepup:
        # The feeder bays: a supply terminal at the ground on the three front faces and the three faces down each side.
        for z in (-1, 0, 1):
            m.box((-0.5, -0.5, z - 0.08), (-0.42, -0.34, z + 0.08), r['supply'])
        for x in (0, 1, 2):
            m.box((x - 0.08, -0.5, -1.5), (x + 0.08, -0.34, -1.42), r['supply'])
            m.box((x - 0.08, -0.5, 1.42), (x + 0.08, -0.34, 1.5), r['supply'])
    m.finish(col, mat)
    for p in parts.values():
        p.finish(col, mat)


def fresh_collection(scene, name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    col = bpy.data.collections.new(name)
    scene.collection.children.link(col)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Substations'):
    from mathutils import Matrix
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    demo = fresh_collection(scene, 'substations_demo')
    out = {}
    for k, (folder, label) in enumerate(VARIANTS.items()):
        canvas, r = paint(label)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        mat = material('sub_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        make_parts(col, mat, r, folder == 'substationstepup')
        col.hide_viewport = True
        # Standing up: the mod's y (Blender Y) to Blender Z, the front (-x, Blender -Z) toward the camera (-Y).
        stand = Matrix(((1, 0, 0), (0, 0, -1), (0, 1, 0))).to_4x4()
        for o in col.objects:
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.matrix_world = Matrix.Translation((k * 3.6, 0, 0.5)) @ stand
        out[folder] = sum(len(p.vertices) - 2 for o in col.objects for p in o.data.polygons)
    return {'triangles': out}


def part_names(col):
    """Gives the parts in [col] their own names, moving aside anything else that has them; returns how to undo it."""
    undo = []
    for o in col.objects:
        want = o.get('part', o.name)
        if o.name == want:
            continue
        other = bpy.data.objects.get(want)
        if other is not None:
            undo.append((other, want))
            other.name = want + '_aside'
        undo.append((o, o.name))
        o.name = want
    return undo


def restore_names(undo):
    for o, name in reversed(undo):
        o.name = name + '_tmp'
    for o, name in reversed(undo):
        o.name = name


def save_blend(folder, model_root=MODEL_ROOT):
    col = bpy.data.collections[folder + '_parts']
    tmp = bpy.data.scenes.new(folder)
    tmp.collection.children.link(col)
    path = os.path.join(model_root, folder, folder + '.blend')
    hidden = col.hide_viewport
    col.hide_viewport = False
    renamed = part_names(col)
    try:
        bpy.data.libraries.write(path, {tmp}, path_remap='RELATIVE', fake_user=False, compress=True)
    finally:
        restore_names(renamed)
        col.hide_viewport = hidden
        bpy.data.scenes.remove(tmp)
    return path
