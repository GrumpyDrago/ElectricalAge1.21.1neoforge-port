"""Builds the recombiner box in Blender, with its texture and the pivots of its breaker handles.

One model, as RecombinerDescriptor draws it, in the mod's frame (the render turns it with front.glRotateXnRef; the
front is -x, left -z, up +y, the block's floor at y = -0.5). It is two blocks wide: its node block, and a ghost block
to its right (+z, from z = 0.5 to 1.5). Parts:

    main                 the box
    lamp0..lamp3         each input's lamp, lit while its breaker is closed
    handle0..handle3     each breaker's handle, turned about z at its pivot (in the .txt): up when closed

Four string combiner boxes come in, at the left and back of the node block and the back and right of the ghost block,
and leave together at the front of the node block: the port tabs stay there. The texture and geometry helpers are the
inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN Recombiner', made if missing), from the root of the repository:

    build(); save_blend()
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/recombiner/recombiner.blend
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

FOLDER = 'recombiner'
PORT = {'loads': (60, 200, 70), 'solar': (235, 205, 40)}
BODY = (150, 162, 180)           # blue-grey, darker than the string combiner's light grey
LINES_Z = (-0.12, 0.2, 0.52, 0.84)   # the four breakers, input 0 on the left (-z)
PIVOT_X, PIVOT_Y = -0.272, -0.04
XD = -0.30                       # the front face of the box
Z0, Z1 = -0.4, 1.4               # the box's ends
RZ0, RZ1 = -0.3, 1.02            # the viewing recess
MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('body', BODY, 4), ('bodylight', shade(BODY, 1.06), 3), ('plinth', (60, 62, 66), 3),
        ('hood', shade(BODY, 0.9), 3), ('recess', (40, 42, 46), 2), ('rail', (120, 124, 130), 4),
        ('breaker', (236, 236, 230), 2), ('handle', (32, 32, 36), 2), ('lamp', (60, 200, 70), 0),
        ('latch', (60, 62, 66), 3), ('isolator', (235, 200, 40), 2), ('knob', (205, 40, 35), 2),
        ('gland', (70, 72, 76), 3), ('frame', shade(BODY, 0.84), 3), ('vent', (52, 56, 62), 2),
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
    # A plinth along both blocks, the box, a rain hood over it.
    m.box((-0.32, -0.5, Z0 - 0.02), (0.32, -0.42, Z1 + 0.02), r['plinth'])
    m.box((XD, -0.42, Z0), (0.3, 0.34, Z1), r['body'], faces='XyzZ')
    m.box((-0.34, 0.34, Z0 - 0.04), (0.34, 0.4, Z1 + 0.04), r['hood'])
    # The front: a face round a viewing recess with the four breakers on their rail, the isolator to their right.
    for (y0, y1, z0, z1) in ((-0.42, -0.2, Z0, Z1), (0.1, 0.34, Z0, Z1), (-0.2, 0.1, Z0, RZ0),
                             (-0.2, 0.1, RZ1, Z1)):
        m.box((XD, y0, z0), (XD + 0.02, y1, z1), r['bodylight'], faces='x')
    m.box((XD, -0.2, RZ0), (XD + 0.05, -0.2, RZ1), r['frame'], faces='Y')
    m.box((XD, 0.1, RZ0), (XD + 0.05, 0.1, RZ1), r['frame'], faces='y')
    m.box((XD, -0.2, RZ0), (XD + 0.05, 0.1, RZ0), r['frame'], faces='Z')
    m.box((XD, -0.2, RZ1), (XD + 0.05, 0.1, RZ1), r['frame'], faces='z')
    m.box((XD + 0.05, -0.2, RZ0), (XD + 0.05, 0.1, RZ1), r['recess'], faces='x')
    m.box((XD + 0.04, -0.07, RZ0 + 0.01), (XD + 0.05, -0.05, RZ1 - 0.01), r['rail'], faces='xyY')
    for z in LINES_Z:
        # A DC breaker, bigger than a string's: its body and its raised front, the handle turning in it.
        m.box((PIVOT_X + 0.002, -0.19, z - 0.07), (XD + 0.05, 0.08, z + 0.07), r['breaker'], faces='xyYzZ')
        m.box((PIVOT_X - 0.004, -0.12, z - 0.055), (PIVOT_X + 0.002, 0.02, z + 0.055), r['breaker'],
              faces='xyYzZ')
    # The warning strip over the breakers, a latch at each end of the door.
    m.box((XD - 0.006, 0.17, 0.12), (XD, 0.27, 0.6), r['warning'], faces='x')
    for z in (Z0 + 0.04, Z1 - 0.08):
        m.box((XD - 0.03, -0.1, z), (XD, 0.0, z + 0.04), r['latch'], faces='xyYzZ')
    # The main DC isolator on the front, to the right of the recess.
    m.box((XD - 0.01, -0.14, 1.08), (XD, 0.06, 1.32), r['isolator'], faces='x')
    m.box((XD - 0.05, -0.06, 1.17), (XD - 0.01, -0.02, 1.23), r['knob'], faces='xyYzZ')
    m.box((XD - 0.05, -0.12, 1.19), (XD - 0.01, 0.04, 1.21), r['knob'], faces='xyYzZ')
    # Vents high on the back.
    for z in (0.0, 0.5, 1.0):
        m.box((0.3, 0.16, z - 0.15), (0.31, 0.26, z + 0.15), r['vent'], faces='X')
    # Glands to the four inputs (left, back, back, right) and a big one to the output at the front.
    for lo, hi in (((-0.07, -0.34, Z0 - 0.035), (0.07, -0.23, Z0)), ((0.3, -0.34, -0.07), (0.335, -0.23, 0.07)),
                   ((0.3, -0.34, 0.93), (0.335, -0.23, 1.07)), ((-0.07, -0.34, Z1), (0.07, -0.23, Z1 + 0.035))):
        m.box(lo, hi, r['gland'])
    m.box((XD - 0.035, -0.38, -0.1), (XD, -0.2, 0.1), r['gland'])
    # The port tabs, where the code connects them.
    m.box((-0.5, -0.5, -0.09), (-0.32, -0.36, 0.09), r['port_loads'])
    m.box((-0.08, -0.5, -0.5), (0.08, -0.36, Z0 - 0.02), r['port_solar'])
    m.box((0.32, -0.5, -0.08), (0.5, -0.36, 0.08), r['port_solar'])
    m.box((0.32, -0.5, 0.92), (0.5, -0.36, 1.08), r['port_solar'])
    m.box((-0.08, -0.5, Z1 + 0.02), (0.08, -0.36, 1.5), r['port_solar'])
    m.finish(collection, mat)

    for i, z in enumerate(LINES_Z):
        lp = Part('lamp%d' % i)
        lp.box((XD - 0.012, 0.115, z - 0.03), (XD, 0.145, z + 0.03), r['lamp'], faces='xyYzZ')
        lp.finish(collection, mat)
        hd = Part('handle%d' % i)
        # The handle stands out of the breaker's front, along -x; the code turns it about z at its pivot.
        hd.box((PIVOT_X - 0.06, PIVOT_Y - 0.014, z - 0.024), (PIVOT_X, PIVOT_Y + 0.014, z + 0.024), r['handle'],
               faces='xyYzZ')
        hd.finish(collection, mat)


def write_txt(path):
    lines = ['# The pivots of the breaker handles, made by script/blender_models/recombiner.py']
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


def build(out_dir=MODEL_ROOT, scene_name='ELN Recombiner'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    os.makedirs(os.path.join(out_dir, FOLDER), exist_ok=True)
    img = canvas.save(FOLDER + '.png', os.path.join(out_dir, FOLDER, FOLDER + '.png'))
    write_txt(os.path.join(out_dir, FOLDER, FOLDER + '.txt'))
    mat = material('recombiner_main', img)
    col = fresh_collection(scene, FOLDER + '_parts')
    make_parts(col, mat, r)
    col.hide_viewport = True
    demo = fresh_collection(scene, 'recombiner_demo')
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
