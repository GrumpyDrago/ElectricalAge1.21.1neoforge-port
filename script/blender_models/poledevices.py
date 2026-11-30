"""Builds the devices hung on utility poles in Blender: the recloser, the fuse cutout and the fault indicator.

Each is drawn by SectionalizerDescriptor after the utility pole (model/powerpole/utilitypole), in the pole's frame: the
shaft within x -0.15..0.15, z -0.16..0.14, up to y 2.93; the crossarm at y 3.43..3.87 along z. The devices hang on the
pole's +x side. Parts:

    polerecloser        body; lampclosed (green), lampopen (red): on its control cabinet, lower down the pole
    polecutout          body; tube, turned about z at its bottom hinge by alphaOpen when the fuse blows (in the .txt)
    polefaultindicator  body; lens (dark) and lamp (red, flashing after a fault), in the same place

The texture and geometry helpers are the inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN Pole Devices', made if missing), from the root of the repository:

    build(); for f in FOLDERS: save_blend(f)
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
FOLDERS = ('polerecloser', 'polecutout', 'polefaultindicator')
POLE_X, POLE_Z = 0.151, (-0.162, 0.138)     # the shaft's +x face, and its z extent
HINGE = (0.545, 2.68, 0.0)                  # the cutout's tube hinge, as before
ALPHA_OPEN = -55


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('tank', (150, 156, 162), 5), ('tanktop', (170, 176, 182), 4), ('tankdark', (110, 116, 122), 4),
        ('steel', (95, 100, 106), 5), ('steellight', (150, 154, 160), 5), ('galv', (172, 176, 180), 5),
        ('porcelain', (120, 70, 45), 5), ('porcelaindark', (92, 52, 34), 4), ('polymer', (90, 96, 92), 4),
        ('yellow', (235, 200, 40), 3), ('cabinet', (130, 136, 142), 4), ('cable', (30, 30, 34), 2),
        ('green', (60, 200, 70), 0), ('red', (205, 40, 35), 0), ('lens', (90, 20, 18), 2),
        ('tube', (200, 190, 150), 5), ('tubedark', (160, 150, 112), 4), ('ferrule', (184, 150, 70), 6),
        ('housing', (165, 170, 175), 5), ('seam', (60, 64, 68), 2),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    return c, r


def cylinder(part, center, radius, y0, y1, side, cap, sides=8, caps='ab'):
    """An upright octagonal cylinder from y0 to y1, about (x, z) = center."""
    cx, cz = center
    pts = [(cx + radius * math.cos(2 * math.pi * (k + 0.5) / sides),
            cz + radius * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)]
    for k in range(sides):
        (xa, za), (xb, zb) = pts[k], pts[(k + 1) % sides]
        mid = 2 * math.pi * (k + 1) / sides
        part.quad([(xa, y0, za), (xb, y0, zb), (xb, y1, zb), (xa, y1, za)], side,
                  (math.cos(mid), 0, math.sin(mid)), (-math.sin(mid), 0, math.cos(mid)), (0, 1, 0))
    if 'b' in caps:
        part.quad([(x, y1, z) for x, z in pts], cap, (0, 1, 0), (1, 0, 0), (0, 0, -1))
    if 'a' in caps:
        part.quad([(x, y0, z) for x, z in pts], cap, (0, -1, 0), (1, 0, 0), (0, 0, 1))


def insulator(part, center, y0, y1, r, sheds=3, body='porcelain', shed='porcelaindark'):
    """A post insulator: a core with sheds (wider discs) along it."""
    cylinder(part, center, 0.028, y0, y1, r[body], r[body])
    step = (y1 - y0) / (sheds + 1)
    for k in range(sheds):
        y = y0 + step * (k + 0.7)
        cylinder(part, center, 0.055, y, y + 0.02, r[shed], r[body])


POLE_CENTER, POLE_R = (0.001, -0.012), 0.152   # the shaft is a twelve-sided prism


def pole_clamp(part, y, r):
    """A band hugging the pole at height y: a twelve-sided ring just outside its faces."""
    # Its faces clear the pole's corners (radius 0.152) by a little: closer, they would hide in the pole.
    cylinder(part, POLE_CENTER, POLE_R + 0.02, y, y + 0.04, r['steel'], r['steel'], sides=12, caps='')


def recloser(col, mat, r):
    b = Part('body')
    # Two clamps round the pole and a channel bracket between them, carrying the tank.
    for y in (2.55, 2.98):
        pole_clamp(b, y, r)
    b.box((POLE_X + 0.012, 2.5, -0.05), (POLE_X + 0.06, 3.06, 0.05), r['steel'], faces='XyYzZ')
    # The tank, with a lighter lid and a manual trip ring under it.
    b.box((0.22, 2.56, -0.2), (0.52, 2.92, 0.2), r['tank'], faces='xXyzZ')
    b.box((0.21, 2.92, -0.21), (0.53, 2.95, 0.21), r['tanktop'])
    b.box((0.21, 2.6, -0.2), (0.22, 2.9, 0.2), r['tankdark'], faces='xyYzZ')
    b.box((0.36, 2.5, -0.03), (0.44, 2.56, 0.03), r['yellow'], faces='xXyzZ')
    b.box((0.38, 2.46, -0.015), (0.42, 2.5, 0.015), r['yellow'], faces='xXyzZ')
    # Two bushings on top, with their terminals.
    for z in (-0.11, 0.11):
        insulator(b, (0.37, z), 2.95, 3.28, r, sheds=3, body='polymer', shed='polymer')
        cylinder(b, (0.37, z), 0.035, 3.28, 3.32, r['galv'], r['galv'])
    # The control cabinet lower on the pole, with its cable up to the tank.
    pole_clamp(b, 1.62, r)
    b.box((POLE_X + 0.012, 1.45, -0.15), (0.34, 1.95, 0.15), r['cabinet'], faces='XyYzZ')
    b.box((0.34, 1.47, -0.002), (0.341, 1.93, 0.002), r['seam'], faces='X')
    b.box((0.34, 1.6, 0.1), (0.36, 1.7, 0.13), r['steel'], faces='XyYzZ')
    b.box((POLE_X + 0.012, 1.95, -0.012), (POLE_X + 0.03, 2.56, 0.012), r['cable'], faces='XzZ')
    b.finish(col, mat)
    for name, colour, y in (('lampclosed', 'green', 1.84), ('lampopen', 'red', 1.74)):
        p = Part(name)
        p.box((0.34, y, -0.08), (0.355, y + 0.06, -0.02), r[colour], faces='XyYzZ')
        p.finish(col, mat)


def cutout(col, mat, r):
    b = Part('body')
    # A bracket arm off the pole to the insulator, a band round the pole.
    pole_clamp(b, 2.86, r)
    b.box((POLE_X + 0.012, 2.87, -0.03), (0.43, 2.93, 0.03), r['steel'], faces='XyYzZ')
    # The insulator, with the top contact over the tube's top and the hinge bracket under its bottom.
    insulator(b, (0.45, 0.0), 2.62, 3.15, r, sheds=4)
    b.box((0.45, 3.1, -0.03), (0.585, 3.15, 0.03), r['steellight'], faces='xXyYzZ')
    b.box((0.45, 2.63, -0.04), (0.57, 2.68, 0.04), r['steellight'], faces='xXyYzZ')
    b.box((0.52, 2.62, -0.05), (0.57, 2.66, -0.04), r['steellight'], faces='xXyYzZ')
    b.box((0.52, 2.62, 0.04), (0.57, 2.66, 0.05), r['steellight'], faces='xXyYzZ')
    b.finish(col, mat)
    t = Part('tube')
    # The fuse tube from the hinge up to the top contact, its ferrules, and the pull ring for the hook stick.
    hx, hy, _ = HINGE
    cylinder(t, (hx, 0.0), 0.024, hy + 0.04, 3.06, r['tube'], r['tubedark'])
    for y0, y1 in ((hy, hy + 0.05), (3.04, 3.1)):
        cylinder(t, (hx, 0.0), 0.032, y0, y1, r['ferrule'], r['ferrule'])
    t.box((hx + 0.03, 3.02, -0.005), (hx + 0.075, 3.06, 0.005), r['steellight'], faces='xXyYzZ')
    t.box((hx + 0.06, 2.98, -0.005), (hx + 0.075, 3.02, 0.005), r['steellight'], faces='xXyYzZ')
    t.finish(col, mat)


def fault_indicator(col, mat, r):
    b = Part('body')
    # A bracket under the crossarm on the +x side, a hanger, and the indicator's housing.
    b.box((0.1, 3.4, -0.04), (0.33, 3.43, 0.04), r['steel'], faces='XyYzZ')
    b.box((0.3, 3.33, -0.01), (0.32, 3.4, 0.01), r['steel'], faces='xXzZ')
    cylinder(b, (0.31, 0.0), 0.065, 3.14, 3.33, r['housing'], r['housing'])
    cylinder(b, (0.31, 0.0), 0.07, 3.3, 3.33, r['seam'], r['housing'])
    b.finish(col, mat)
    for name, rect in (('lens', 'lens'), ('lamp', 'red')):
        p = Part(name)
        cylinder(p, (0.31, 0.0), 0.06, 3.08, 3.14, r[rect], r[rect])
        p.finish(col, mat)


BUILDERS = {'polerecloser': recloser, 'polecutout': cutout, 'polefaultindicator': fault_indicator}


def write_txt(folder, path):
    if folder == 'polecutout':
        lines = ['# The fuse tube\'s hinge, and how far it swings when the fuse blows.', 'o tube',
                 'f originX %.4f' % HINGE[0], 'f originY %.4f' % HINGE[1], 'f originZ %.4f' % HINGE[2],
                 'f alphaOpen %d' % ALPHA_OPEN]
    else:
        lines = ['# Made by script/blender_models/poledevices.py']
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


def build(out_dir=MODEL_ROOT, scene_name='ELN Pole Devices', pole_obj=None):
    """Each device, with the utility pole it hangs on (imported from model/powerpole, to look at only)."""
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    demo = fresh_collection(scene, 'poledevices_demo')
    pole_path = pole_obj or os.path.join(MODEL_ROOT, 'powerpole', 'utilitypole.obj')
    out = {}
    for k, folder in enumerate(FOLDERS):
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        write_txt(folder, os.path.join(out_dir, folder, folder + '.txt'))
        mat = material('pole_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        BUILDERS[folder](col, mat, r)
        col.hide_viewport = True
        for o in col.objects:
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.rotation_euler = (math.radians(90), 0, 0)
            d.location = (k * 3.0, 0, 0.5)
        out[folder] = sum(len(p.vertices) - 2 for o in col.objects for p in o.data.polygons)
    # The poles themselves, imported the way the export puts models back.
    before = set(bpy.data.objects)
    layer = bpy.context.view_layer.layer_collection.children.get(demo.name)
    bpy.context.view_layer.active_layer_collection = layer
    for k in range(len(FOLDERS)):
        new_before = set(bpy.data.objects)
        bpy.ops.wm.obj_import(filepath=pole_path, forward_axis='Y', up_axis='X')
        for o in set(bpy.data.objects) - new_before:
            if o.name.split('.')[0] in ('main', 'foot', 'p0', 'g0'):
                o.matrix_world = __import__('mathutils').Matrix.Translation((k * 3.0, 0, 0.5)) @ \
                    __import__('mathutils').Matrix.Rotation(math.radians(90), 4, 'X') @ o.matrix_world
            else:
                bpy.data.objects.remove(o, do_unlink=True)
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
