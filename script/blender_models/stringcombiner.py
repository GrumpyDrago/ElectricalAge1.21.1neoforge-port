"""Builds the string combiner box in Blender, with its texture and the pivots of its breaker handles.

One model, as StringCombinerDescriptor draws it, in the mod's frame (StringCombinerRender turns it with
front.glRotateXnRef; the front is -x, left -z, up +y, the block's floor at y = -0.5). Parts:

    main                 the box
    lamp0, lamp1, lamp2  each string's lamp, lit while its breaker is closed
    handle0..2           each breaker's handle, turned about z at its pivot (in the .txt): up when closed

The strings come in at the left, back and right, and leave together at the front: the port tabs stay there.
The texture and geometry helpers are the inverter builder's (inverters.py, in this folder).

Placed in Blender as X = -z, Y = y, Z = x (the importer with forward Y, up X); the demo stands it upright.

In Blender (scene 'ELN String Combiner', made if missing), from the root of the repository:

    build(); save_blend()
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/stringcombiner/stringcombiner.blend
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_inv = {'__file__': os.path.join(_here, 'inverters.py'), '__name__': 'inverters_helpers'}
exec(compile(open(_inv['__file__'], encoding='utf-8').read(), _inv['__file__'], 'exec'), _inv)
Canvas, Part, material, text, text_width, shade, FONT, TEX = (
    _inv[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'shade', 'FONT', 'TEX'))
FONT.update({'P': ['111', '101', '111', '100', '100'], 'D': ['110', '101', '101', '101', '110'],
             'C': ['111', '100', '100', '100', '111'], ' ': ['0', '0', '0', '0', '0']})

FOLDER = 'stringcombiner'
PORT = {'loads': (60, 200, 70), 'solar': (235, 205, 40)}
BODY = (196, 200, 204)
LINES_Z = (-0.17, 0.0, 0.17)    # the three breakers, string 0 on the left (-z)
PIVOT_X, PIVOT_Y = -0.262, -0.06
XD = -0.29                       # the front face of the box
MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('body', BODY, 4), ('bodylight', shade(BODY, 1.06), 3), ('plinth', (60, 62, 66), 3),
        ('hood', shade(BODY, 0.92), 3), ('recess', (40, 42, 46), 2), ('rail', (120, 124, 130), 4),
        ('breaker', (236, 236, 230), 2), ('handle', (32, 32, 36), 2), ('lamp', (60, 200, 70), 0),
        ('latch', (60, 62, 66), 3), ('isolator', (235, 200, 40), 2), ('knob', (205, 40, 35), 2),
        ('gland', (70, 72, 76), 3), ('frame', shade(BODY, 0.86), 3),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, col) in enumerate(PORT.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, col)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)
    # The warning strip, 32 x 9: yellow, PV DC in black.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 32, y0 + 9, (235, 205, 40), 1)
    c.frame(x0, y0, x0 + 32, y0 + 9, (150, 130, 30))
    text(c, x0 + (32 - text_width('PV DC')) // 2, y0 + 2, 'PV DC', (24, 24, 24))
    r['warning'] = (x0, y0, x0 + 32, y0 + 9)
    return c, r


def make_parts(collection, mat, r):
    m = Part('main')
    # A plinth, the box, a rain hood over it.
    m.box((-0.31, -0.5, -0.37), (0.31, -0.42, 0.37), r['plinth'])
    m.box((-0.29, -0.42, -0.35), (0.29, 0.3, 0.35), r['body'], faces='XyzZ')
    m.box((-0.33, 0.3, -0.39), (0.33, 0.36, 0.39), r['hood'])
    # The front: a face round a viewing recess with the breakers on their rail, the warning strip, a latch.
    for (y0, y1, z0, z1) in ((-0.42, -0.2, -0.35, 0.35), (0.1, 0.3, -0.35, 0.35), (-0.2, 0.1, -0.35, -0.27),
                             (-0.2, 0.1, 0.27, 0.35)):
        m.box((XD, y0, z0), (XD + 0.02, y1, z1), r['bodylight'], faces='x')
    # The recess: its four sides and its back.
    m.box((XD, -0.2, -0.27), (XD + 0.05, -0.2, 0.27), r['frame'], faces='Y')
    m.box((XD, 0.1, -0.27), (XD + 0.05, 0.1, 0.27), r['frame'], faces='y')
    m.box((XD, -0.2, -0.27), (XD + 0.05, 0.1, -0.27), r['frame'], faces='Z')
    m.box((XD, -0.2, 0.27), (XD + 0.05, 0.1, 0.27), r['frame'], faces='z')
    m.box((XD + 0.05, -0.2, -0.27), (XD + 0.05, 0.1, 0.27), r['recess'], faces='x')
    m.box((XD + 0.04, -0.07, -0.26), (XD + 0.05, -0.05, 0.26), r['rail'], faces='xyY')
    for z in LINES_Z:
        # A DIN breaker: its body and its raised front, the handle turning in it.
        m.box((PIVOT_X + 0.002, -0.18, z - 0.055), (XD + 0.05, 0.07, z + 0.055), r['breaker'], faces='xyYzZ')
        m.box((PIVOT_X - 0.004, -0.12, z - 0.045), (PIVOT_X + 0.002, 0.01, z + 0.045), r['breaker'],
              faces='xyYzZ')
    m.box((XD - 0.006, 0.15, -0.26), (XD, 0.25, 0.26), r['warning'], faces='x')
    m.box((XD - 0.03, -0.1, 0.29), (XD, 0.0, 0.33), r['latch'], faces='xyYzZ')
    # The DC isolator on the right side.
    m.box((-0.12, -0.12, 0.35), (0.12, 0.12, 0.36), r['isolator'], faces='Z')
    m.box((-0.03, -0.1, 0.36), (0.03, 0.1, 0.39), r['knob'], faces='xXyYZ')
    # Glands to the strings at the left, back and right, and a bigger one to the output at the front.
    for lo, hi in (((-0.06, -0.33, -0.385), (0.06, -0.24, -0.35)), ((0.29, -0.33, -0.06), (0.325, -0.24, 0.06)),
                   ((-0.06, -0.33, 0.35), (0.06, -0.24, 0.385))):
        m.box(lo, hi, r['gland'])
    m.box((-0.325, -0.36, -0.08), (-0.29, -0.22, 0.08), r['gland'])
    # The port tabs, where the code connects them.
    m.box((-0.5, -0.5, -0.08), (-0.31, -0.36, 0.08), r['port_loads'])
    m.box((0.31, -0.5, -0.08), (0.5, -0.36, 0.08), r['port_solar'])
    m.box((-0.08, -0.5, -0.5), (0.08, -0.36, -0.37), r['port_solar'])
    m.box((-0.08, -0.5, 0.37), (0.08, -0.36, 0.5), r['port_solar'])
    m.finish(collection, mat)

    for i, z in enumerate(LINES_Z):
        lp = Part('lamp%d' % i)
        lp.box((XD - 0.012, 0.115, z - 0.025), (XD, 0.14, z + 0.025), r['lamp'], faces='xyYzZ')
        lp.finish(collection, mat)
        hd = Part('handle%d' % i)
        # The handle stands out of the breaker's front, along -x; the code turns it about z at its pivot.
        hd.box((PIVOT_X - 0.05, PIVOT_Y - 0.012, z - 0.018), (PIVOT_X, PIVOT_Y + 0.012, z + 0.018), r['handle'],
               faces='xyYzZ')
        hd.finish(collection, mat)


def write_txt(path):
    lines = ['# The pivots of the breaker handles, made by script/blender_models/stringcombiner.py']
    for i, z in enumerate(LINES_Z):
        lines += ['o handle%d' % i, 'f originX %.4f' % PIVOT_X, 'f originY %.4f' % PIVOT_Y, 'f originZ %.4f' % z]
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


def build(out_dir=MODEL_ROOT, scene_name='ELN String Combiner'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    os.makedirs(os.path.join(out_dir, FOLDER), exist_ok=True)
    img = canvas.save(FOLDER + '.png', os.path.join(out_dir, FOLDER, FOLDER + '.png'))
    write_txt(os.path.join(out_dir, FOLDER, FOLDER + '.txt'))
    mat = material('combiner_main', img)
    col = fresh_collection(scene, FOLDER + '_parts')
    make_parts(col, mat, r)
    col.hide_viewport = True
    demo = fresh_collection(scene, 'combiner_demo')
    for o in col.objects:
        d = bpy.data.objects.new('demo_' + o['part'], o.data)
        demo.objects.link(d)
        d.rotation_euler = (math.radians(90), 0, 0)
        d.location = (0, 0, 0.5)
    return {'parts': sorted(o['part'] for o in col.objects),
            'triangles': sum(len(p.vertices) - 2 for o in col.objects for p in o.data.polygons)}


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
