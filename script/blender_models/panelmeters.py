"""Builds the panel voltmeter and ammeter in Blender, with their dials.

Six-node parts drawn by PanelMeterDescriptor (parts case and needle), in the mod's frame for a part on a surface:
x out of the surface; the dial's top is +z and its right is +y, seen from the front (on a wall the meters face so that is upright,
PanelMeterDescriptor.wallFront). The needle pivots at (0.05, 0, -0.2) and turns about x, 48 degrees either side.
The cable comes in at the front (-z); the ammeter's leaves at the back (+z). The texture and geometry helpers are
the inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN Panel Meters', made if missing), from the root of the repository:

    build(); save_blend('panelvoltmeter'); save_blend('panelammeter')
    blender --background --python script/blender_export.py -- <each model/<f>/<f>.blend>
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_inv = {'__file__': os.path.join(_here, 'inverters.py'), '__name__': 'inverters_helpers'}
exec(compile(open(_inv['__file__'], encoding='utf-8').read(), _inv['__file__'], 'exec'), _inv)
Canvas, Part, material, shade, TEX = (_inv[k] for k in ('Canvas', 'Part', 'material', 'shade', 'TEX'))

MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))
VARIANTS = {'panelvoltmeter': ('V', False), 'panelammeter': ('A', True)}
FOLDERS = list(VARIANTS)
PORT = {'supply': (240, 140, 20), 'loads': (60, 200, 70)}
PIVOT = (0.05, 0.0, -0.2)
FACE_X, HALF = 0.044, 0.26          # the dial's face, and its half size (y and z)
LETTERS = {'V': ['X...X', 'X...X', '.X.X.', '.X.X.', '..X..'], 'A': ['..X..', '.X.X.', 'X...X', 'XXXXX', 'X...X']}


def paint(letter):
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [('flange', (30, 32, 36), 3), ('rim', (48, 50, 56), 3), ('screw', (160, 164, 168), 5),
              ('needle', (20, 20, 22), 0), ('tip', (210, 40, 35), 0), ('cap', (60, 62, 66), 3)]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = i * 8, 0
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, col) in enumerate(PORT.items()):
        x, y = i * 8, 8
        c.rect(x, y, x + 8, y + 8, col)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)
    # The dial, 64 x 64, drawn upright: its pivot at (32, 55), the scale an arc of radius 40 over +-48 degrees.
    x0, y0, size = 0, 32, 64
    c.rect(x0, y0, x0 + size, y0 + size, (240, 238, 228), 2)
    px, py = x0 + 32, y0 + 55

    def ray(angle, r0, r1, col, width=1):
        a = math.radians(angle)
        for t10 in range(int(r0 * 10), int(r1 * 10)):
            t = t10 / 10
            for w in range(width):
                c.set(round(px + t * math.sin(a) + w * math.cos(a)), round(py - t * math.cos(a) + w * math.sin(a)), col)

    for k in range(240):                                   # the zones: green, then red at the top end
        a = -48 + 96 * k / 239
        col = (70, 170, 80) if a < 28 else (210, 50, 45)
        ray(a, 41, 44, col)
    for k in range(21):                                    # ticks: long every fifth
        a = -48 + 96 * k / 20
        ray(a, 33 if k % 5 == 0 else 36, 41, (28, 28, 28), 2 if k % 5 == 0 else 1)
    for dy, row in enumerate(LETTERS[letter]):             # the unit, big, under the scale
        for dx, ch in enumerate(row):
            if ch == 'X':
                c.rect(px - 5 + dx * 2, y0 + 30 + dy * 2, px - 3 + dx * 2, y0 + 32 + dy * 2, (28, 28, 28))
    c.frame(x0, y0, x0 + size, y0 + size, (190, 188, 178))
    r['dial'] = (x0, y0, x0 + size, y0 + size)
    return c, r


def make_parts(col, mat, r, ammeter):
    case = Part('case')
    # The flange against the surface, the raised rim round the dial's window, four screws and a zero adjust.
    case.box((0.0, -0.32, -0.32), (FACE_X, 0.32, 0.32), r['flange'], faces='xXyYzZ')
    for (y0, y1, z0, z1) in ((-0.3, 0.3, HALF, 0.3), (-0.3, 0.3, -0.3, -HALF), (HALF, 0.3, -HALF, HALF),
                             (-0.3, -HALF, -HALF, HALF)):
        case.box((FACE_X, y0, z0), (0.072, y1, z1), r['rim'], faces='XyYzZ')
    for y, z in ((-0.29, -0.29), (-0.29, 0.29), (0.29, -0.29), (0.29, 0.29)):
        case.box((0.072, y - 0.012, z - 0.012), (0.078, y + 0.012, z + 0.012), r['screw'], faces='XyYzZ')
    case.box((0.072, -0.015, -0.293), (0.078, 0.015, -0.268), r['screw'], faces='XyYzZ')
    # The dial: its image upright, top along +z, right along +y (seen from the front, +x: the needle's empty end, at
    # +48 degrees about x, is at -y, its full scale at +y).
    face = [(FACE_X, -HALF, -HALF), (FACE_X, HALF, -HALF), (FACE_X, HALF, HALF), (FACE_X, -HALF, HALF)]
    case.quad(face, r['dial'], (1, 0, 0), (0, 1, 0), (0, 0, 1))
    # The ports, as before: the cable in at the front, and out at the back on the ammeter.
    case.box((0.07, -0.06, -0.42), (0.085, 0.06, -0.32), r['port_supply'])
    if ammeter:
        case.box((0.07, -0.06, 0.32), (0.085, 0.06, 0.42), r['port_loads'])
    case.finish(col, mat)
    n = Part('needle')
    # A slim pointer with a red tip, a counterweight behind the pivot and a cap on it.
    n.box((0.047, -0.004, PIVOT[2] - 0.05), (0.051, 0.004, PIVOT[2] + 0.33), r['needle'], faces='XyYzZ')
    n.box((0.047, -0.004, PIVOT[2] + 0.33), (0.051, 0.004, PIVOT[2] + 0.38), r['tip'], faces='XyYzZ')
    n.box((0.047, -0.012, PIVOT[2] - 0.07), (0.052, 0.012, PIVOT[2] - 0.04), r['needle'], faces='XyYzZ')
    n.box((0.051, -0.018, PIVOT[2] - 0.018), (0.056, 0.018, PIVOT[2] + 0.018), r['cap'], faces='XyYzZ')
    n.finish(col, mat)


def write_txt(path):
    lines = ['# The needle\'s pivot, made by script/blender_models/panelmeters.py', 'o needle',
             'f originX %.4f' % PIVOT[0], 'f originY %.4f' % PIVOT[1], 'f originZ %.4f' % PIVOT[2]]
    open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def fresh_collection(scene, name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    col = bpy.data.collections.new(name)
    scene.collection.children.link(col)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Panel Meters'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    demo = fresh_collection(scene, 'panelmeters_demo')
    out = {}
    for k, (folder, (letter, ammeter)) in enumerate(VARIANTS.items()):
        canvas, r = paint(letter)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        write_txt(os.path.join(out_dir, folder, folder + '.txt'))
        mat = material('meter_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        make_parts(col, mat, r, ammeter)
        col.hide_viewport = True
        for o in col.objects:
            # As on a wall, the dial upright: the mod's z up, x out toward the viewer.
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.rotation_euler = (math.radians(90), 0, math.radians(90))
            d.location = (k * 0.9, 0, 0.6)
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
