"""Builds the SCADA monitor and the SCADA transmitter in Blender, with their textures.

Two six-node parts, drawn from named parts by ScadaMonitorDescriptor and ScadaTransmitterDescriptor, in the mod's
frame for a part on a surface: x out of the surface, and on a wall (wallFront Left) +y up and -z to the viewer's
right. Parts:

    scadamonitor       case; screen (the one-line diagram, lit while devices are linked); ledok, ledalarm
    scadatransmitter   case; antenna; led (blinks while it reports)

The texture and geometry helpers are the inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN SCADA', made if missing), from the root of the repository:

    build(); save_blend('scadamonitor'); save_blend('scadatransmitter')
    blender --background --python script/blender_export.py -- <model/scadamonitor/scadamonitor.blend> <...transmitter>
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_inv = {'__file__': os.path.join(_here, 'inverters.py'), '__name__': 'inverters_helpers'}
exec(compile(open(_inv['__file__'], encoding='utf-8').read(), _inv['__file__'], 'exec'), _inv)
Canvas, Part, material, text, text_width, shade, FONT, TEX = (
    _inv[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'shade', 'FONT', 'TEX'))
FONT.update({
    'S': ['111', '100', '111', '001', '111'], 'C': ['111', '100', '100', '100', '111'],
    'A': ['111', '101', '111', '101', '101'], 'D': ['110', '101', '101', '101', '110'],
    'R': ['110', '101', '110', '101', '101'], 'T': ['111', '010', '010', '010', '010'],
    'U': ['101', '101', '101', '101', '111'], 'O': ['111', '101', '101', '101', '111'],
    'K': ['101', '101', '110', '101', '101'], 'L': ['100', '100', '100', '100', '111'],
    'M': ['10001', '11011', '10101', '10001', '10001'], ' ': ['0', '0', '0', '0', '0'],
})

MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))
FOLDERS = ('scadamonitor', 'scadatransmitter')
CASE = (46, 50, 56)
GREEN, RED, AMBER = (90, 220, 120), (230, 60, 50), (240, 200, 60)


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('case', CASE, 4), ('caselight', shade(CASE, 1.25), 3), ('bezel', (24, 26, 30), 2),
        ('plate', (90, 94, 100), 4), ('steel', (160, 164, 168), 5), ('white', (232, 232, 228), 1),
        ('ledok', (60, 200, 70), 0), ('ledalarm', (205, 40, 35), 0), ('button', (70, 74, 80), 3),
        ('coil', (40, 40, 44), 2), ('gland', (60, 62, 66), 3), ('seam', (26, 28, 32), 2), ('hinge', (110, 114, 118), 4),
        ('lcd', (40, 70, 45), 2),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    # The monitor's screen, 96 x 64: a header, a one-line diagram, an alarm strip.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 96, y0 + 64, (8, 18, 24))
    c.rect(x0, y0, x0 + 96, y0 + 8, (24, 50, 70))
    text(c, x0 + 3, y0 + 2, 'SCADA', (200, 230, 240))
    for k in range(5):
        c.rect(x0 + 60 + k * 7, y0 + 3, x0 + 64 + k * 7, y0 + 5, GREEN if k < 4 else AMBER)
    # The incomer: a transformer (two rings) feeding the busbar.
    cx, cy = x0 + 48, y0 + 14
    for ry in (0, 5):
        for a in range(0, 360, 20):
            px = cx + round(3 * math.cos(math.radians(a)))
            py = cy + ry + round(3 * math.sin(math.radians(a)))
            c.set(px, py, GREEN)
    c.rect(cx, cy + 8, cx + 1, cy + 14, GREEN)
    c.rect(x0 + 8, y0 + 28, x0 + 88, y0 + 30, GREEN)                       # the busbar
    for k, (fx, closed) in enumerate(((16, True), (32, True), (48, False), (64, True), (80, True))):
        fx += x0
        c.rect(fx, y0 + 30, fx + 1, y0 + 36, GREEN)
        c.rect(fx - 2, y0 + 36, fx + 3, y0 + 41, RED if closed else GREEN)  # a breaker: red closed, green open
        c.rect(fx, y0 + 41, fx + 1, y0 + 48, GREEN if closed else (60, 90, 70))
        c.rect(fx - 1, y0 + 48, fx + 2, y0 + 50, AMBER)                     # the load
    c.rect(x0, y0 + 54, x0 + 96, y0 + 64, (60, 20, 18))
    text(c, x0 + 3, y0 + 56, 'ALARM', (240, 180, 170))
    c.rect(x0 + 30, y0 + 58, x0 + 90, y0 + 59, (150, 70, 60))
    r['screenface'] = (x0, y0, x0 + 96, y0 + 64)
    # Badges, 24 x 8: SCADA on the monitor's bezel, RTU on the transmitter.
    for name, word, x0, y0 in (('badge', 'SCADA', 96, 32), ('rtu', 'RTU', 96, 40)):
        c.rect(x0, y0, x0 + 24, y0 + 8, (24, 26, 30))
        text(c, x0 + (24 - text_width(word)) // 2, y0 + 2, word, (170, 180, 190))
        r[name] = (x0, y0, x0 + 24, y0 + 8)
    # The transmitter's little display, 16 x 8: signal bars.
    x0, y0 = 96, 48
    c.rect(x0, y0, x0 + 16, y0 + 8, (40, 70, 45))
    for k in range(4):
        c.rect(x0 + 2 + k * 3, y0 + 6 - k, x0 + 4 + k * 3, y0 + 7, (150, 230, 150))
    r['bars'] = (x0, y0, x0 + 16, y0 + 8)
    return c, r


def monitor(col, mat, r):
    case = Part('case')
    # The wall plate and the arm that holds the display off the wall.
    case.box((0.0, -0.13, -0.13), (0.015, 0.13, 0.13), r['plate'], faces='XyYzZ')
    case.box((0.015, -0.05, -0.05), (0.05, 0.05, 0.05), r['steel'], faces='yYzZ')
    # The display: a slim body, and a bezel round the screen with the lamps, buttons and badge on its bottom edge.
    case.box((0.05, -0.33, -0.46), (0.1, 0.33, 0.46), r['case'], faces='xyYzZ')
    for (y0, y1, z0, z1) in ((-0.33, -0.25, -0.46, 0.46), (0.3, 0.33, -0.46, 0.46), (-0.25, 0.3, -0.46, -0.43),
                             (-0.25, 0.3, 0.43, 0.46)):
        case.box((0.1, y0, z0), (0.112, y1, z1), r['bezel'], faces='XyYzZ')
    case.box((0.1, -0.25, -0.43), (0.104, 0.3, 0.43), r['bezel'], faces='X')
    case.box((0.112, -0.31, 0.24), (0.113, -0.27, 0.42), r['badge'], faces='X')
    for z in (-0.38, -0.32, -0.26):
        case.box((0.112, -0.305, z - 0.02), (0.118, -0.275, z + 0.02), r['button'], faces='XyYzZ')
    case.finish(col, mat)
    sc = Part('screen')
    sc.box((0.104, -0.25, -0.43), (0.106, 0.3, 0.43), r['screenface'], faces='X')
    sc.finish(col, mat)
    for name, z in (('ledok', 0.0), ('ledalarm', 0.06)):
        p = Part(name)
        p.box((0.112, -0.302, z - 0.018), (0.118, -0.278, z + 0.018), r[name], faces='XyYzZ')
        p.finish(col, mat)


def transmitter(col, mat, r):
    case = Part('case')
    # The box: a door seam, hinges on the left, the badge, a little display, a gland under it.
    case.box((0.0, -0.17, -0.17), (0.14, 0.17, 0.17), r['case'], faces='XyYzZ', rects={'X': r['caselight']})
    case.box((0.14, -0.16, -0.16), (0.141, 0.16, -0.155), r['seam'], faces='X')
    for y in (-0.1, 0.1):
        case.box((0.1, y - 0.03, 0.17), (0.14, y + 0.03, 0.18), r['hinge'], faces='XyYZ')
    case.box((0.141, 0.08, -0.12), (0.142, 0.13, 0.04), r['rtu'], faces='X')
    case.box((0.141, -0.06, -0.12), (0.142, 0.03, 0.04), r['bars'], faces='X')
    case.box((0.04, -0.22, -0.035), (0.1, -0.17, 0.035), r['gland'], faces='xXyzZ')
    case.finish(col, mat)
    a = Part('antenna')
    # The connector, a coil spring base, the whip and its tip.
    a.box((0.045, 0.17, -0.03), (0.105, 0.2, 0.03), r['steel'], faces='xXYzZ')
    a.box((0.06, 0.2, -0.018), (0.09, 0.26, 0.018), r['coil'], faces='xXYzZ')
    a.box((0.07, 0.26, -0.006), (0.08, 0.47, 0.006), r['steel'], faces='xXzZ')
    a.box((0.065, 0.47, -0.011), (0.085, 0.49, 0.011), r['white'], faces='xXyYzZ')
    a.finish(col, mat)
    led = Part('led')
    led.box((0.14, -0.01, 0.08), (0.148, 0.04, 0.13), r['ledok'], faces='XyYzZ')
    led.finish(col, mat)


def fresh_collection(scene, name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    col = bpy.data.collections.new(name)
    scene.collection.children.link(col)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN SCADA'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    demo = fresh_collection(scene, 'scada_demo')
    out = {}
    for k, (folder, maker) in enumerate((('scadamonitor', monitor), ('scadatransmitter', transmitter))):
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        mat = material('scada_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        maker(col, mat, r)
        col.hide_viewport = True
        for o in col.objects:
            # As on a wall: the mod's x (Blender Z) out of the wall, which here stands up along -Y; +y up.
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.rotation_euler = (math.radians(90), 0, 0)
            d.location = (k * 1.3, 0, 0.6)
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
