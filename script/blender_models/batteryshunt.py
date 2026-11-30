"""Builds the battery shunt monitor in Blender, with its texture.

A six-node part drawn by BatteryShuntDescriptor (one part, case), in the mod's frame for a part on a surface: x out of
the surface; on a wall (wallFront Left) +y is up and -z is to the viewer's right. The battery comes in at the front
(-z), the loads and the charger leave at the back (+z), the state of charge signal at the left (-y). The texture and
geometry helpers are the inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN Battery Shunt', made if missing), from the root of the repository:

    build(); save_blend()
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/batteryshunt/batteryshunt.blend
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_inv = {'__file__': os.path.join(_here, 'inverters.py'), '__name__': 'inverters_helpers'}
exec(compile(open(_inv['__file__'], encoding='utf-8').read(), _inv['__file__'], 'exec'), _inv)
Canvas, Part, material, text, text_width, shade, FONT, TEX = (
    _inv[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'shade', 'FONT', 'TEX'))
FONT.update({'S': ['011', '100', '010', '001', '110'],'O': ['111', '101', '101', '101', '111'],
             'C': ['111', '100', '100', '100', '111'], '7': ['111', '001', '010', '010', '010'],
             '%': ['101', '001', '010', '100', '101'], ' ': ['0', '0', '0', '0', '0']})

FOLDER = 'batteryshunt'
MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))
PORT = {'battery': (210, 40, 35), 'loads': (60, 200, 70), 'signal_out': (90, 220, 230)}
HALF_Z = 0.36


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [('base', (40, 42, 46), 3), ('brass', (196, 158, 74), 8), ('brassdark', (150, 118, 52), 6),
              ('bronze', (176, 110, 62), 8), ('bolt', (170, 172, 176), 5), ('case', (34, 36, 40), 3),
              ('bezel', (24, 26, 30), 2), ('button', (70, 74, 80), 3), ('led', (60, 200, 70), 0)]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = i * 8, 0
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, col) in enumerate(PORT.items()):
        x, y = i * 8, 8
        c.rect(x, y, x + 8, y + 8, col)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)
    # The LCD, 48 x 20: dark, BatteryShuntRender writes the bank's charge and power on it.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 48, y0 + 20, (24, 40, 28), 2)
    r['lcd'] = (x0, y0, x0 + 48, y0 + 20)
    return c, r


def make_parts(col, mat, r):
    m = Part('case')
    # The insulating base on the surface.
    m.box((0.0, -0.3, -HALF_Z), (0.03, 0.3, HALF_Z), r['base'])
    # The shunt: brass terminal blocks at both ends with their bolts, the bronze strips between them.
    for z0, z1 in ((-0.33, -0.21), (0.21, 0.33)):
        m.box((0.03, -0.24, z0), (0.11, -0.04, z1), r['brass'], faces='XyYzZ', rects={'X': r['brassdark']})
        m.box((0.11, -0.16, (z0 + z1) / 2 - 0.03), (0.125, -0.12, (z0 + z1) / 2 + 0.03), r['bolt'], faces='XyYzZ')
    for k in range(4):
        y = -0.22 + k * 0.05
        m.box((0.05, y, -0.21), (0.08, y + 0.03, 0.21), r['bronze'], faces='XyYzZ')
    # The monitor above it: a case, the LCD in its bezel, two buttons and the LED.
    m.box((0.03, 0.0, -0.3), (0.13, 0.28, 0.3), r['case'], faces='XyYzZ')
    m.box((0.13, 0.09, -0.26), (0.135, 0.25, 0.2), r['bezel'], faces='XyYzZ')
    face = [(0.136, 0.11, -0.24), (0.136, 0.23, -0.24), (0.136, 0.23, 0.18), (0.136, 0.11, 0.18)]
    m.quad(face, r['lcd'], (1, 0, 0), (0, 0, -1), (0, 1, 0))
    for z in (-0.2, -0.1):
        m.box((0.13, 0.03, z - 0.03), (0.14, 0.07, z + 0.03), r['button'], faces='XyYzZ')
    m.box((0.13, 0.035, 0.18), (0.138, 0.065, 0.21), r['led'], faces='XyYzZ')
    # The brass lugs where the cables come in, and the port tabs, as before.
    m.box((0.0, -0.06, -HALF_Z - 0.1), (0.07, 0.06, -HALF_Z), r['brass'])
    m.box((0.0, -0.06, HALF_Z), (0.07, 0.06, HALF_Z + 0.1), r['brass'])
    m.box((0.07, -0.06, -HALF_Z - 0.1), (0.085, 0.06, -HALF_Z), r['port_battery'])
    m.box((0.07, -0.06, HALF_Z), (0.085, 0.06, HALF_Z + 0.1), r['port_loads'])
    m.box((0.0, -0.5, -0.06), (0.085, -0.4, 0.06), r['port_signal_out'])
    m.finish(col, mat)


def fresh_collection(scene, name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    col = bpy.data.collections.new(name)
    scene.collection.children.link(col)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Battery Shunt'):
    from mathutils import Matrix
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    os.makedirs(os.path.join(out_dir, FOLDER), exist_ok=True)
    img = canvas.save(FOLDER + '.png', os.path.join(out_dir, FOLDER, FOLDER + '.png'))
    mat = material('shunt_main', img)
    col = fresh_collection(scene, FOLDER + '_parts')
    make_parts(col, mat, r)
    col.hide_viewport = True
    demo = fresh_collection(scene, 'shunt_demo')
    # As on a wall: the mod's x toward the viewer (-Y), +y up, -z to the right (+X). Blender's raw coordinates of a
    # mod point are (-z, y, x), so that is (X, -Z, Y) of them.
    view = Matrix(((1, 0, 0), (0, 0, -1), (0, 1, 0)))
    for o in col.objects:
        d = bpy.data.objects.new('demo_' + o['part'], o.data)
        demo.objects.link(d)
        d.matrix_world = Matrix.Translation((0, 0, 0.6)) @ view.to_4x4()
    return {'triangles': sum(len(p.vertices) - 2 for o in col.objects for p in o.data.polygons)}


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


def save_blend(model_root=MODEL_ROOT):
    col = bpy.data.collections[FOLDER + '_parts']
    tmp = bpy.data.scenes.new(FOLDER)
    tmp.collection.children.link(col)
    path = os.path.join(model_root, FOLDER, FOLDER + '.blend')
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
