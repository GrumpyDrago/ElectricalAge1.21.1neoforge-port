"""Builds the sub-main board models (200 V, 50 V and 800 V) in Blender, with their textures and pivots.

The three share one mesh and differ in colour and in the voltage printed on them, as the breaker boxes do (whose
texture and geometry helpers, in breakerbox.py, this uses). Parts, as SubMainBoardDescriptor draws them:

    case                 the enclosure, the dead-front panel, the three breakers' bodies, the plates and the glands
    isolator             the isolator's lever, turned about y at its pivot: up is on
    handle0..2           each way's breaker handle, turned about y at its pivot: up is on, half way tripped
    led0..2              each way's trip lamp, lit when it has tripped

Laid out as it hangs on a wall: h runs to the viewer's right, v up, x out of the wall (mod frame x = x, y = -h,
z = -v; Blender X = -z, Y = y, Z = x). The feeder comes in at the top (the part's front), the ways leave on the left,
at the bottom and on the right as you face it: way 1 is the left breaker.

In Blender (scene 'ELN SMDB', made if missing), from the root of the repository:

    build()          # the model in the scene, every variant's .png and .txt into its folder
    save_blend()     # model/smdb/smdb.blend
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/smdb/smdb.blend
    variants()       # the 50 V and 800 V .obj and .mtl, from the 200 V one
    python script/expansion_models.py --approve smdb50 smdb800

The same board as a cabinet two blocks tall standing on the floor (SubMainCabinetDescriptor), with the same parts:

    build_tall()     # beside the boards in the scene; each variant's .png (its board's) and .txt
    save_tall()      # model/smdbtall/smdbtall.blend
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/smdbtall/smdbtall.blend
    tall_variants()  # the 50 V and 800 V cabinets
    python script/expansion_models.py --approve smdbtall50 smdbtall800

The main board (MainBoardDescriptor), a cabinet two blocks tall with four lines' breakers and a main breaker, its
parts named as the boards' (the main breaker's handle is 'isolator'):

    build_mdb(); save_mdb()
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/mdb/mdb.blend
    mdb_variants()
    python script/expansion_models.py --approve mdb50 mdb800

The unit substation (UnitSubstationDescriptor), two blocks wide and two tall, the main board's parts and the high
voltage switch's lever ('hvhandle') and the low side's lamp ('lamp'):

    build_unit(); save_unit()
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/unitsubstation/unitsubstation.blend
    unit_variants()  # 800 to 200 V and 200 to 50 V, from the 3200 to 800 V one
    python script/expansion_models.py --approve unitsubstation200 unitsubstation50
"""
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_bb = {'__file__': os.path.join(_here, 'breakerbox.py'), '__name__': 'breakerbox_helpers'}
exec(compile(open(_bb['__file__'], encoding='utf-8').read(), _bb['__file__'], 'exec'), _bb)
Canvas, Part, material, text, text_width, shade, ink_on, FONT, TEX, mod = (
    _bb[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'shade', 'ink_on', 'FONT', 'TEX', 'mod'))
FONT.update({'S': ['111', '100', '111', '001', '111'], 'M': ['10001', '11011', '10101', '10001', '10001'],
             'D': ['110', '101', '101', '101', '110'], 'B': ['110', '101', '110', '101', '110'],
             '5': ['111', '100', '111', '001', '111']})

MAIN = 'smdb'
WAYS = 3
WAY_H = (-0.27, 0.0, 0.27)       # way 1 on the left
BREAKER_V = -0.10                # the breakers' middle
HANDLE_X = 0.33                  # the handles' pivots, on the breakers' noses
ISOLATOR = (0.0, 0.24, 0.27)     # the isolator's pivot
WHITE = (232, 232, 228)
PORT = {'supply': (240, 140, 20), 'loads': (60, 200, 70)}
VARIANTS = {
    # folder: voltage, enclosure colour, label colour (as the breaker boxes)
    'smdb': ('200V', (190, 192, 196), WHITE),
    'smdb50': ('50V', (206, 214, 222), (60, 200, 70)),
    'smdb800': ('800V', (72, 76, 82), (235, 110, 20)),
}
MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))


def paint(voltage, body, label, name='SMDB'):
    """The texture of one variant, and the pixel rect of each swatch or printed area (the same for every variant)."""
    c = Canvas(TEX, TEX)
    r = {}
    steel = (150, 155, 160)
    swatch = [
        ('plate', shade(body, 0.86), 5), ('body', body, 4), ('bezel', shade(body, 0.93), 3),
        ('front', shade(body, 1.06), 3), ('dark', (28, 30, 33), 2), ('mccb', (58, 60, 64), 3),
        ('mccbside', (46, 48, 52), 2), ('handle', (24, 24, 28), 3), ('led', (205, 40, 35), 0),
        ('screw', steel, 6), ('gland', (60, 62, 66), 4), ('isobase', (232, 196, 36), 3),
        ('isohandle', (200, 30, 28), 3), ('label', label, 1), ('rail', (130, 134, 140), 4),
    ]
    for i, (key, colour, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, colour, noise)
        r[key] = (x + 1, y + 1, x + 7, y + 7)
    for i, (port, colour) in enumerate(PORT.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, colour)
        r['port_' + port] = (x + 1, y + 1, x + 7, y + 7)
    # The feeder conduit's line colours (red, yellow, blue, white), for a main board's line tags.
    for i, colour in enumerate(((210, 40, 35), (230, 200, 26), (51, 102, 230), (240, 240, 240))):
        x, y = i * 8, 8
        c.rect(x, y, x + 8, y + 8, colour)
        r['line%d' % i] = (x + 1, y + 1, x + 7, y + 7)

    # A breaker's nose, 24 x 40, top = up the wall: the trip lamp window, I over the handle slot, O under it.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 24, y0 + 40, (70, 72, 76), 2)
    c.frame(x0, y0, x0 + 24, y0 + 40, (40, 42, 46))
    c.rect(x0 + 7, y0 + 2, x0 + 17, y0 + 7, (30, 31, 34))
    text(c, x0 + 11, y0 + 9, 'I', (230, 230, 226))
    c.rect(x0 + 7, y0 + 15, x0 + 17, y0 + 31, (36, 37, 40))
    c.rect(x0 + 9, y0 + 17, x0 + 15, y0 + 29, (22, 22, 25))
    text(c, x0 + 10, y0 + 33, 'O', (230, 230, 226))
    r['face'] = (x0, y0, x0 + 24, y0 + 40)

    # The voltage plate, 48 x 16, in the label colour, and the name plate.
    for (x0, y0), words, key in (((32, 32), voltage, 'voltage'), ((32, 48), name, 'name')):
        colour = label if key == 'voltage' else (40, 42, 46)
        c.rect(x0, y0, x0 + 48, y0 + 16, colour, 1)
        c.frame(x0, y0, x0 + 48, y0 + 16, shade(colour, 0.6))
        w = text_width(words, 2)
        text(c, x0 + (48 - w) // 2, y0 + 3, words, ink_on(colour) if key == 'voltage' else (236, 236, 230), 2)
        r[key] = (x0, y0, x0 + 48, y0 + 16)

    # The warning label: yellow with a black flash.
    x0, y0 = 80, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, (235, 200, 40), 2)
    c.frame(x0, y0, x0 + 16, y0 + 16, (30, 30, 30))
    for a, b in ((8, 3), (7, 5), (6, 7), (7, 8), (9, 8), (8, 10), (7, 12)):
        c.rect(x0 + a, y0 + b, x0 + a + 2, y0 + b + 2, (25, 25, 25))
    r['warning'] = (x0 + 1, y0 + 1, x0 + 15, y0 + 15)

    # The way numbers, 8 x 8 each, white on dark.
    for i in range(4):
        x0, y0 = 96 + i * 8, 32
        c.rect(x0, y0, x0 + 8, y0 + 8, (240, 240, 236))
        text(c, x0 + 2, y0 + 2, str(i + 1), (24, 24, 24))
        r['way%d' % i] = (x0, y0, x0 + 8, y0 + 8)
    return c, r


def pivots_txt(path):
    """The pivots the code turns the parts about, in the mod's frame."""
    lines = ['# Pivots of the sub-main board parts, made by the Blender build of the model']
    for i, h in enumerate(WAY_H):
        x, y, z = mod(h, BREAKER_V, HANDLE_X)
        lines += ['o handle%d' % i, 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    x, y, z = mod(*ISOLATOR)
    lines += ['o isolator', 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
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


def build(out_dir=MODEL_ROOT, scene_name='ELN SMDB', show=MAIN):
    """Builds the model into the scene (textured as variant [show]) and writes every variant's texture and pivots."""
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    collection = fresh_collection(scene, 'smdb_new')
    images, r = {}, None
    for folder, (voltage, body, label) in VARIANTS.items():
        canvas, r = paint(voltage, body, label)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        pivots_txt(os.path.join(out_dir, folder, folder + '.txt'))
    mat = material(images[show])

    case = Part('case')
    # The back plate against the wall, the deep tub, and the dead-front panel the breakers come through.
    case.box((-0.47, -0.47, 0.0), (0.47, 0.47, 0.02), r['plate'])
    case.box((-0.45, -0.45, 0.02), (0.45, 0.45, 0.22), r['body'], faces='hHvV')
    case.box((-0.45, -0.45, 0.22), (0.45, 0.45, 0.235), r['bezel'], faces='XhHvV')
    case.box((-0.43, -0.43, 0.235), (0.43, 0.43, 0.24), r['front'], faces='X')
    # The plates along the top: the name, the voltage and the warning, either side of the isolator.
    case.box((-0.40, 0.33, 0.24), (-0.16, 0.41, 0.242), r['name'], faces='X')
    case.box((0.16, 0.33, 0.24), (0.40, 0.41, 0.242), r['voltage'], faces='X')
    case.box((0.20, 0.17, 0.24), (0.28, 0.25, 0.242), r['warning'], faces='X')
    # The isolator's yellow base.
    ih, iv, _ = ISOLATOR
    case.box((ih - 0.09, iv - 0.09, 0.24), (ih + 0.09, iv + 0.09, 0.26), r['isobase'])
    # A DIN rail behind the breakers, then the three moulded-case breakers: a dark body, a raised nose with the
    # handle and the trip lamp, four screws, and the way's number under it.
    case.box((-0.42, BREAKER_V - 0.03, 0.24), (0.42, BREAKER_V + 0.03, 0.25), r['rail'], faces='XvV')
    for i, h in enumerate(WAY_H):
        v = BREAKER_V
        case.box((h - 0.11, v - 0.19, 0.24), (h + 0.11, v + 0.19, 0.29), r['mccbside'], faces='XhHvV',
                 rects={'X': r['mccb']})
        case.box((h - 0.07, v - 0.12, 0.29), (h + 0.07, v + 0.12, 0.33), r['mccbside'], faces='XhHvV',
                 rects={'X': r['face']})
        for sh in (-0.08, 0.08):
            for sv in (-0.155, 0.155):
                case.box((h + sh - 0.012, v + sv - 0.012, 0.29), (h + sh + 0.012, v + sv + 0.012, 0.294), r['screw'],
                         faces='XhHvV')
        case.box((h - 0.03, v - 0.27, 0.24), (h + 0.03, v - 0.21, 0.242), r['way%d' % i], faces='X')
    # Glands: the feeder in at the top, the ways out on the left, at the bottom and on the right.
    case.box((-0.07, 0.45, 0.03), (0.07, 0.48, 0.17), r['gland'])
    case.box((-0.05, 0.48, 0.05), (0.05, 0.50, 0.15), r['port_supply'])
    case.box((-0.48, BREAKER_V - 0.07, 0.03), (-0.45, BREAKER_V + 0.07, 0.17), r['gland'])
    case.box((-0.50, BREAKER_V - 0.05, 0.05), (-0.48, BREAKER_V + 0.05, 0.15), r['port_loads'])
    case.box((0.45, BREAKER_V - 0.07, 0.03), (0.48, BREAKER_V + 0.07, 0.17), r['gland'])
    case.box((0.48, BREAKER_V - 0.05, 0.05), (0.50, BREAKER_V + 0.05, 0.15), r['port_loads'])
    case.box((-0.07, -0.48, 0.03), (0.07, -0.45, 0.17), r['gland'])
    case.box((-0.05, -0.50, 0.05), (0.05, -0.48, 0.15), r['port_loads'])
    case.finish(collection, mat)

    for i, h in enumerate(WAY_H):
        # The handle: a broad toggle on a hub, turning about its base.
        v = BREAKER_V
        hd = Part('handle%d' % i)
        hd.box((h - 0.045, v - 0.03, 0.326), (h + 0.045, v + 0.03, 0.342), r['handle'])
        hd.box((h - 0.035, v - 0.022, 0.342), (h + 0.035, v + 0.022, 0.40), r['handle'])
        hd.box((h - 0.04, v - 0.026, 0.40), (h + 0.04, v + 0.026, 0.414), r['handle'])
        hd.finish(collection, mat, pivot=(h, v, HANDLE_X))
        led = Part('led%d' % i)
        led.box((h - 0.025, v + 0.085, 0.33), (h + 0.025, v + 0.11, 0.336), r['led'], faces='XhHvV')
        led.finish(collection, mat)

    iso = Part('isolator')
    # A red lever on a hub, sticking out of the yellow base.
    iso.box((ih - 0.05, iv - 0.04, 0.26), (ih + 0.05, iv + 0.04, 0.29), r['isohandle'])
    iso.box((ih - 0.025, iv - 0.02, 0.29), (ih + 0.025, iv + 0.02, 0.38), r['isohandle'])
    iso.box((ih - 0.035, iv - 0.03, 0.38), (ih + 0.035, iv + 0.03, 0.40), r['isohandle'])
    iso.finish(collection, mat, pivot=ISOLATOR)
    tris = sum(len(p.vertices) - 2 for o in collection.objects for p in o.data.polygons)
    return {'objects': len(collection.objects), 'triangles': tris}


def save_blend(model_root=MODEL_ROOT, collection_name='smdb_new'):
    """Writes the model, at rest, to model/smdb/smdb.blend, with its texture referenced relatively."""
    col = bpy.data.collections[collection_name]
    saved = {o.name: tuple(o.rotation_euler) for o in col.objects}
    for o in col.objects:
        o.rotation_euler = (0, 0, 0)  # the game turns the parts itself
    tmp = bpy.data.scenes.new('smdb')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, MAIN, MAIN + '.blend')
    try:
        bpy.data.libraries.write(path, {tmp}, path_remap='RELATIVE', fake_user=False, compress=True)
    finally:
        bpy.data.scenes.remove(tmp)
        for o in col.objects:
            o.rotation_euler = saved[o.name]
    return path


def variants(model_root=MODEL_ROOT):
    """The 50 V and 800 V boards: the 200 V board's .obj and .mtl, pointing at their own texture."""
    src = os.path.join(model_root, MAIN, MAIN)
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    done = []
    for folder in VARIANTS:
        if folder == MAIN:
            continue
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(
            obj.replace('mtllib %s.mtl' % MAIN, 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(
            mtl.replace('map_Kd %s.png' % MAIN, 'map_Kd %s.png' % folder))
        done.append(folder)
    return done


# ---------------------------------------------------------------- the cabinet, two blocks tall

TALL = 'smdbtall'
TALL_VARIANTS = {'smdbtall': 'smdb', 'smdbtall50': 'smdb50', 'smdbtall800': 'smdb800'}   # folder: the board's texture
TALL_BREAKER_V = 0.30
TALL_ISOLATOR = (0.0, 1.03, 0.29)
# Built on the wall as the board is (lower block on v = 0, upper on v = 1), then turned into the frame of a machine
# standing on the floor (SubMainCabinetRender: front -x, up +y, the wall behind at x = 0.5, the floor at y = -0.5):
# x = 0.5 - out, y = v, z = h. In Blender, from the wall layout's (X, Y, Z): (Y, X, 0.5 - Z).


def cabinet_frame(h, v, out):
    return (0.5 - out, v, h)


def tall_pivots_txt(path):
    lines = ['# Pivots of the sub-main cabinet parts, made by the Blender build of the model']
    for i, h in enumerate(WAY_H):
        x, y, z = cabinet_frame(h, TALL_BREAKER_V, 0.35)
        lines += ['o handle%d' % i, 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    x, y, z = cabinet_frame(*TALL_ISOLATOR)
    lines += ['o isolator', 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def build_tall(out_dir=MODEL_ROOT, scene_name='ELN SMDB', show='smdb', offset_y=-2.4):
    """The cabinet, in its own collection: parts named as the board's (custom property 'part'), objects 'tall_*'."""
    from mathutils import Matrix
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    collection = fresh_collection(scene, 'smdbtall_new')
    images, r = {}, None
    for folder, (voltage, body, label) in VARIANTS.items():
        canvas, r = paint(voltage, body, label)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
    for folder, board in TALL_VARIANTS.items():
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        # The cabinet wears its board's texture.
        src = os.path.join(out_dir, board, board + '.png')
        open(os.path.join(out_dir, folder, folder + '.png'), 'wb').write(open(src, 'rb').read())
        tall_pivots_txt(os.path.join(out_dir, folder, folder + '.txt'))
    mat = material(images[show])
    parts = []

    case = Part('tall_case')
    case.box((-0.47, -0.47, 0.0), (0.47, 1.47, 0.02), r['plate'])
    case.box((-0.45, -0.45, 0.02), (0.45, 1.45, 0.24), r['body'], faces='hHvV')
    case.box((-0.45, -0.45, 0.24), (0.45, 1.45, 0.255), r['bezel'], faces='XhHvV')
    case.box((-0.43, -0.43, 0.255), (0.43, 1.43, 0.26), r['front'], faces='X')
    # Upper block: the name and voltage plates, the warning, the incoming breaker's base, a busbar chamber.
    case.box((-0.40, 1.30, 0.26), (-0.10, 1.40, 0.262), r['name'], faces='X')
    case.box((0.10, 1.30, 0.26), (0.40, 1.40, 0.262), r['voltage'], faces='X')
    case.box((0.24, 0.98, 0.26), (0.34, 1.08, 0.262), r['warning'], faces='X')
    ih, iv, _ = TALL_ISOLATOR
    case.box((ih - 0.11, iv - 0.11, 0.26), (ih + 0.11, iv + 0.11, 0.28), r['isobase'])
    case.box((-0.40, 0.70, 0.26), (0.40, 0.80, 0.265), r['dark'], faces='XhHvV')
    for h in (-0.25, 0.0, 0.25):
        case.box((h - 0.012, 0.66, 0.26), (h + 0.012, 0.84, 0.27), r['rail'], faces='XhHvV')
    # Lower block: the three ways' breakers on a rail, their numbers, a gland plate at the foot.
    bv = TALL_BREAKER_V
    case.box((-0.42, bv - 0.03, 0.26), (0.42, bv + 0.03, 0.27), r['rail'], faces='XvV')
    for i, h in enumerate(WAY_H):
        case.box((h - 0.11, bv - 0.19, 0.26), (h + 0.11, bv + 0.19, 0.31), r['mccbside'], faces='XhHvV', rects={'X': r['mccb']})
        case.box((h - 0.07, bv - 0.12, 0.31), (h + 0.07, bv + 0.12, 0.35), r['mccbside'], faces='XhHvV', rects={'X': r['face']})
        for sh in (-0.08, 0.08):
            for sv in (-0.155, 0.155):
                case.box((h + sh - 0.012, bv + sv - 0.012, 0.31), (h + sh + 0.012, bv + sv + 0.012, 0.314), r['screw'],
                         faces='XhHvV')
        case.box((h - 0.03, bv - 0.27, 0.26), (h + 0.03, bv - 0.21, 0.262), r['way%d' % i], faces='X')
    case.box((-0.43, -0.43, 0.26), (0.43, -0.20, 0.265), r['bezel'], faces='XhHvV')
    # Glands where its cables meet it along the wall: the feeder down onto its top, the ways out of its lower block on
    # the left and right (across the middle of the block, near the wall) and down from its bottom.
    case.box((-0.12, 1.45, 0.02), (0.12, 1.48, 0.20), r['gland'])
    case.box((-0.09, 1.48, 0.04), (0.09, 1.50, 0.18), r['port_supply'])
    for sign in (-1, 1):
        a, b = sorted((0.45 * sign, 0.48 * sign))
        case.box((a, -0.12, 0.02), (b, 0.12, 0.20), r['gland'])
        a, b = sorted((0.48 * sign, 0.50 * sign))
        case.box((a, -0.09, 0.04), (b, 0.09, 0.18), r['port_loads'])
    case.box((-0.12, -0.48, 0.02), (0.12, -0.45, 0.20), r['gland'])
    case.box((-0.09, -0.50, 0.04), (0.09, -0.48, 0.18), r['port_loads'])
    parts.append((case, 'case'))

    for i, h in enumerate(WAY_H):
        hd = Part('tall_handle%d' % i)
        hd.box((h - 0.045, bv - 0.03, 0.346), (h + 0.045, bv + 0.03, 0.362), r['handle'])
        hd.box((h - 0.035, bv - 0.022, 0.362), (h + 0.035, bv + 0.022, 0.42), r['handle'])
        hd.box((h - 0.04, bv - 0.026, 0.42), (h + 0.04, bv + 0.026, 0.434), r['handle'])
        parts.append((hd, 'handle%d' % i))
        led = Part('tall_led%d' % i)
        led.box((h - 0.025, bv + 0.085, 0.35), (h + 0.025, bv + 0.11, 0.356), r['led'], faces='XhHvV')
        parts.append((led, 'led%d' % i))
    iso = Part('tall_isolator')
    iso.box((ih - 0.06, iv - 0.05, 0.28), (ih + 0.06, iv + 0.05, 0.31), r['isohandle'])
    iso.box((ih - 0.03, iv - 0.025, 0.31), (ih + 0.03, iv + 0.025, 0.41), r['isohandle'])
    iso.box((ih - 0.04, iv - 0.035, 0.41), (ih + 0.04, iv + 0.035, 0.43), r['isohandle'])
    parts.append((iso, 'isolator'))

    turn = Matrix(((0, 1, 0, 0), (1, 0, 0, 0), (0, 0, -1, 0.5), (0, 0, 0, 1)))
    for p, name in parts:
        o = p.finish(collection, mat)
        o.data.transform(turn)
        o['part'] = name
        # Shown standing on the wall beside the boards, to compare (the turn undone); save_tall() puts it back.
        o.matrix_world = Matrix.Translation((0, offset_y, 0)) @ turn.inverted()
    tris = sum(len(p.vertices) - 2 for o in collection.objects for p in o.data.polygons)
    return {'objects': len(collection.objects), 'triangles': tris}


def save_tall(model_root=MODEL_ROOT):
    """Writes the cabinet, at the origin and with its parts' own names, to model/smdbtall/smdbtall.blend."""
    col = bpy.data.collections['smdbtall_new']
    moved = {o.name: o.matrix_world.copy() for o in col.objects}
    undo = []
    for o in col.objects:
        o.matrix_world.identity()
        want = o['part']
        other = bpy.data.objects.get(want)
        if other is not None and other is not o:
            undo.append((other, want))
            other.name = want + '_aside'
        undo.append((o, o.name))
        o.name = want
    tmp = bpy.data.scenes.new('smdbtall')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, TALL, TALL + '.blend')
    try:
        bpy.data.libraries.write(path, {tmp}, path_remap='RELATIVE', fake_user=False, compress=True)
    finally:
        bpy.data.scenes.remove(tmp)
        for o, name in reversed(undo):
            o.name = name + '_tmp'
        for o, name in reversed(undo):
            o.name = name
        for o in col.objects:
            o.matrix_world = moved[o.name]
    return path


def tall_variants(model_root=MODEL_ROOT):
    """
    The cabinets' .obj and .mtl, from the 200 V one, each pointing at its own texture (a copy of its board's): the
    exported .mtl names the board's, as the cabinet is built with the board's material.
    """
    import re
    src = os.path.join(model_root, TALL, TALL)
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    done = []
    for folder in TALL_VARIANTS:
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(obj.replace('mtllib %s.mtl' % TALL, 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(re.sub(r'map_Kd .*', 'map_Kd %s.png' % folder, mtl))
        done.append(folder)
    return done


# ---------------------------------------------------------------- the main board, a cabinet two blocks tall

MDB = 'mdb'
MDB_VARIANTS = {'mdb': 'smdb', 'mdb50': 'smdb50', 'mdb800': 'smdb800'}   # folder: the board whose colours it takes
MDB_LINE_H = (-0.33, -0.11, 0.11, 0.33)    # line 1 on the left
MDB_BREAKER_V = 0.30
MDB_MAIN = (0.0, 0.98, 0.37)               # the main breaker's handle pivot


def mdb_pivots_txt(path):
    lines = ['# Pivots of the main board parts, made by the Blender build of the model']
    for i, h in enumerate(MDB_LINE_H):
        x, y, z = cabinet_frame(h, MDB_BREAKER_V, 0.35)
        lines += ['o handle%d' % i, 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    x, y, z = cabinet_frame(*MDB_MAIN)
    lines += ['o isolator', 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def build_mdb(out_dir=MODEL_ROOT, scene_name='ELN SMDB', show='mdb', offset_y=-3.6):
    """The main board, in its own collection, its parts named as the boards' (custom property 'part')."""
    from mathutils import Matrix
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    collection = fresh_collection(scene, 'mdb_new')
    images, r = {}, None
    for folder, board in MDB_VARIANTS.items():
        voltage, body, label = VARIANTS[board]
        canvas, r = paint(voltage, body, label, 'MDB')
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        mdb_pivots_txt(os.path.join(out_dir, folder, folder + '.txt'))
    # A material of its own: material() reuses the one called 'main', which the boards wear.
    keep = bpy.data.materials.get('main')
    if keep is not None:
        keep.name = 'main_keep'
    try:
        mat = material(images[show])
        mat.name = 'mdb_main'
    finally:
        if keep is not None:
            keep.name = 'main'
    parts = []

    case = Part('mdb_case')
    case.box((-0.47, -0.47, 0.0), (0.47, 1.47, 0.02), r['plate'])
    case.box((-0.45, -0.45, 0.02), (0.45, 1.45, 0.24), r['body'], faces='hHvV')
    case.box((-0.45, -0.45, 0.24), (0.45, 1.45, 0.255), r['bezel'], faces='XhHvV')
    case.box((-0.43, -0.43, 0.255), (0.43, 1.43, 0.26), r['front'], faces='X')
    # Upper block: the name and voltage plates, the warning, and the main breaker, a big moulded-case breaker.
    case.box((-0.40, 1.30, 0.26), (-0.10, 1.40, 0.262), r['name'], faces='X')
    case.box((0.10, 1.30, 0.26), (0.40, 1.40, 0.262), r['voltage'], faces='X')
    case.box((0.27, 1.12, 0.26), (0.37, 1.22, 0.262), r['warning'], faces='X')
    mh, mv, _ = MDB_MAIN
    case.box((mh - 0.17, mv - 0.24, 0.26), (mh + 0.17, mv + 0.24, 0.32), r['mccbside'], faces='XhHvV', rects={'X': r['mccb']})
    case.box((mh - 0.11, mv - 0.15, 0.32), (mh + 0.11, mv + 0.15, 0.36), r['mccbside'], faces='XhHvV', rects={'X': r['face']})
    for sh in (-0.13, 0.13):
        for sv in (-0.20, 0.20):
            case.box((mh + sh - 0.014, mv + sv - 0.014, 0.32), (mh + sh + 0.014, mv + sv + 0.014, 0.324), r['screw'], faces='XhHvV')
    # Busbars down to the lines' breakers, behind a dark window.
    case.box((-0.40, 0.58, 0.26), (0.40, 0.68, 0.265), r['dark'], faces='XhHvV')
    for h in MDB_LINE_H:
        case.box((h - 0.012, 0.54, 0.26), (h + 0.012, 0.72, 0.27), r['rail'], faces='XhHvV')
    # Lower block: the four lines' breakers on a rail, each with its line's colour under it.
    bv = MDB_BREAKER_V
    case.box((-0.43, bv - 0.03, 0.26), (0.43, bv + 0.03, 0.27), r['rail'], faces='XvV')
    for i, h in enumerate(MDB_LINE_H):
        case.box((h - 0.095, bv - 0.18, 0.26), (h + 0.095, bv + 0.18, 0.31), r['mccbside'], faces='XhHvV', rects={'X': r['mccb']})
        case.box((h - 0.06, bv - 0.11, 0.31), (h + 0.06, bv + 0.11, 0.35), r['mccbside'], faces='XhHvV', rects={'X': r['face']})
        case.box((h - 0.04, bv - 0.27, 0.26), (h + 0.04, bv - 0.21, 0.262), r['line%d' % i], faces='XhHvV')
    case.box((-0.43, -0.43, 0.26), (0.43, -0.20, 0.265), r['bezel'], faces='XhHvV')
    # Glands where its cables meet it along the wall: the busway in on the left, the feeder conduit out on the right.
    for sign, port in ((-1, 'port_supply'), (1, 'port_loads')):
        a, b = sorted((0.45 * sign, 0.48 * sign))
        case.box((a, -0.14, 0.02), (b, 0.14, 0.22), r['gland'])
        a, b = sorted((0.48 * sign, 0.50 * sign))
        case.box((a, -0.11, 0.04), (b, 0.11, 0.20), r[port])
    parts.append((case, 'case'))

    for i, h in enumerate(MDB_LINE_H):
        hd = Part('mdb_handle%d' % i)
        hd.box((h - 0.04, bv - 0.03, 0.346), (h + 0.04, bv + 0.03, 0.362), r['handle'])
        hd.box((h - 0.03, bv - 0.022, 0.362), (h + 0.03, bv + 0.022, 0.42), r['handle'])
        hd.box((h - 0.035, bv - 0.026, 0.42), (h + 0.035, bv + 0.026, 0.434), r['handle'])
        parts.append((hd, 'handle%d' % i))
        led = Part('mdb_led%d' % i)
        led.box((h - 0.022, bv + 0.08, 0.35), (h + 0.022, bv + 0.10, 0.356), r['led'], faces='XhHvV')
        parts.append((led, 'led%d' % i))
    main = Part('mdb_isolator')
    # The main breaker's handle: broad and black, as on a big moulded-case breaker.
    main.box((mh - 0.07, mv - 0.04, 0.356), (mh + 0.07, mv + 0.04, 0.376), r['handle'])
    main.box((mh - 0.05, mv - 0.03, 0.376), (mh + 0.05, mv + 0.03, 0.45), r['handle'])
    main.box((mh - 0.06, mv - 0.035, 0.45), (mh + 0.06, mv + 0.035, 0.466), r['handle'])
    parts.append((main, 'isolator'))

    turn = Matrix(((0, 1, 0, 0), (1, 0, 0, 0), (0, 0, -1, 0.5), (0, 0, 0, 1)))
    for p, name in parts:
        o = p.finish(collection, mat)
        o.data.transform(turn)
        o['part'] = name
        o.matrix_world = Matrix.Translation((0, offset_y, 0)) @ turn.inverted()
    tris = sum(len(p.vertices) - 2 for o in collection.objects for p in o.data.polygons)
    return {'objects': len(collection.objects), 'triangles': tris}


def save_mdb(model_root=MODEL_ROOT):
    """Writes the main board, at the origin and with its parts' own names, to model/mdb/mdb.blend."""
    col = bpy.data.collections['mdb_new']
    moved = {o.name: o.matrix_world.copy() for o in col.objects}
    undo = []
    for o in col.objects:
        o.matrix_world.identity()
        want = o['part']
        other = bpy.data.objects.get(want)
        if other is not None and other is not o:
            undo.append((other, want))
            other.name = want + '_aside'
        undo.append((o, o.name))
        o.name = want
    tmp = bpy.data.scenes.new('mdb')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, MDB, MDB + '.blend')
    try:
        bpy.data.libraries.write(path, {tmp}, path_remap='RELATIVE', fake_user=False, compress=True)
    finally:
        bpy.data.scenes.remove(tmp)
        for o, name in reversed(undo):
            o.name = name + '_tmp'
        for o, name in reversed(undo):
            o.name = name
        for o in col.objects:
            o.matrix_world = moved[o.name]
    return path


def mdb_variants(model_root=MODEL_ROOT):
    """The 50 V and 800 V main boards: the 200 V one's .obj and .mtl, pointing at their own texture."""
    src = os.path.join(model_root, MDB, MDB)
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    done = []
    for folder in MDB_VARIANTS:
        if folder == MDB:
            continue
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(obj.replace('mtllib %s.mtl' % MDB, 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(mtl.replace('map_Kd %s.png' % MDB, 'map_Kd %s.png' % folder))
        done.append(folder)
    return done


# ---------------------------------------------------------------- the unit substation, two blocks wide and two tall

UNIT = 'unitsubstation'
UNIT_BODY = (150, 158, 150)                 # a kiosk's green grey
UNIT_LINE_H = (0.64, 0.88, 1.12, 1.36)      # the main board's lines, on the right door
UNIT_BREAKER_V = 0.25
UNIT_MAIN = (1.0, 0.80, 0.93)               # the low voltage main breaker's handle
UNIT_HV = (0.0, 0.30, 0.90)                 # the high voltage switch's lever
UNIT_FRONT = 0.86                           # its doors, out from the wall
PURPLE, ORANGE, BLUE, GREEN = (150, 60, 200), (235, 110, 20), (55, 110, 200), (60, 200, 70)
UNIT_VARIANTS = {
    # folder: its high voltage and the colour of its plate, its low voltage and the colour of its plate
    'unitsubstation': ('3200V', PURPLE, '800V', ORANGE),
    'unitsubstation200': ('800V', ORANGE, '200V', WHITE),
    'unitsubstation50': ('200V', BLUE, '50V', GREEN),
}


def unit_pivots_txt(path):
    lines = ['# Pivots of the unit substation parts, made by the Blender build of the model']
    for i, h in enumerate(UNIT_LINE_H):
        x, y, z = cabinet_frame(h, UNIT_BREAKER_V, 0.93)
        lines += ['o handle%d' % i, 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    for name, p in (('isolator', UNIT_MAIN), ('hvhandle', UNIT_HV)):
        x, y, z = cabinet_frame(*p)
        lines += ['o ' + name, 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def unit_paint(high, high_colour, low, low_colour):
    """The texture of one unit substation: the boards' swatches, its two voltage plates, the louvres and the lamp."""
    FONT.update({'U': ['101', '101', '101', '101', '111']})
    c, r = paint(low, UNIT_BODY, low_colour, 'SUB')
    # The high voltage plate, 48 x 16, in its voltage's colour, and the transformer's louvres, 32 x 16.
    x0, y0 = 32, 64
    c.rect(x0, y0, x0 + 48, y0 + 16, high_colour, 1)
    c.frame(x0, y0, x0 + 48, y0 + 16, shade(high_colour, 0.6))
    text(c, x0 + (48 - text_width(high, 2)) // 2, y0 + 3, high, ink_on(high_colour), 2)
    r['hvplate'] = (x0, y0, x0 + 48, y0 + 16)
    x0, y0 = 0, 80
    for row in range(16):
        c.rect(x0, y0 + row, x0 + 32, y0 + row + 1, (40, 42, 46) if row % 4 < 2 else shade(UNIT_BODY, 0.8))
    r['louvre'] = (x0, y0, x0 + 32, y0 + 16)
    x0, y0 = 32, 80
    c.rect(x0, y0, x0 + 8, y0 + 8, (60, 210, 80))
    r['lamp'] = (x0 + 1, y0 + 1, x0 + 7, y0 + 7)
    c.rect(x0 + 8, y0, x0 + 16, y0 + 8, (90, 92, 98), 3)
    r['plinth'] = (x0 + 9, y0 + 1, x0 + 15, y0 + 7)
    return c, r


def build_unit(out_dir=MODEL_ROOT, scene_name='ELN SMDB', offset_y=-5.4, show=UNIT):
    """The unit substation, in its own collection, its parts named as the code asks (custom property 'part')."""
    from mathutils import Matrix
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    collection = fresh_collection(scene, 'unit_new')
    images, r = {}, None
    for folder, (high, high_colour, low, low_colour) in UNIT_VARIANTS.items():
        c, r = unit_paint(high, high_colour, low, low_colour)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = c.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        unit_pivots_txt(os.path.join(out_dir, folder, folder + '.txt'))
    img = images[show]
    keep = bpy.data.materials.get('main')
    if keep is not None:
        keep.name = 'main_keep'
    try:
        mat = material(img)
        mat.name = 'unit_main'
    finally:
        if keep is not None:
            keep.name = 'main'
    parts = []
    F = UNIT_FRONT

    case = Part('unit_case')
    # Plinth, body, roof with an overhang; two doors with a seam between them.
    case.box((-0.49, -0.5, 0.0), (1.49, -0.42, 0.9), r['plinth'])
    # The body closed all round, behind its doors too (they stop short of its edges): it may stand away from any wall.
    case.box((-0.46, -0.42, 0.0), (1.46, 1.36, F), r['body'], faces='xXhHvV')
    case.box((-0.5, 1.36, 0.0), (1.5, 1.44, 0.92), r['bezel'])
    case.box((-0.44, -0.40, F), (0.48, 1.34, F + 0.01), r['front'], faces='XhHvV')
    case.box((0.52, -0.40, F), (1.44, 1.34, F + 0.01), r['front'], faces='XhHvV')
    case.box((0.48, -0.40, F - 0.005), (0.52, 1.34, F + 0.002), r['dark'], faces='X')
    # Left door, the high voltage side: its plate, the warning, the transformer's louvres, the switch's base.
    case.box((-0.32, 1.14, F + 0.01), (0.0, 1.26, F + 0.012), r['hvplate'], faces='X')
    case.box((0.10, 1.13, F + 0.01), (0.22, 1.25, F + 0.012), r['warning'], faces='X')
    case.box((-0.35, 0.62, F + 0.01), (0.35, 0.98, F + 0.012), r['louvre'], faces='X')
    hh, hv, _ = UNIT_HV
    case.box((hh - 0.11, hv - 0.11, F + 0.01), (hh + 0.11, hv + 0.11, F + 0.03), r['isobase'])
    # Right door, the low voltage side: its plates, the lamp, the main breaker and the four lines' breakers.
    case.box((0.60, 1.14, F + 0.01), (0.92, 1.26, F + 0.012), r['name'], faces='X')
    case.box((1.08, 1.14, F + 0.01), (1.40, 1.26, F + 0.012), r['voltage'], faces='X')
    mh, mv, _ = UNIT_MAIN
    case.box((mh - 0.15, mv - 0.17, F + 0.01), (mh + 0.15, mv + 0.17, F + 0.045), r['mccbside'], faces='XhHvV', rects={'X': r['mccb']})
    case.box((mh - 0.09, mv - 0.11, F + 0.045), (mh + 0.09, mv + 0.11, F + 0.07), r['mccbside'], faces='XhHvV', rects={'X': r['face']})
    bv = UNIT_BREAKER_V
    case.box((0.54, bv - 0.03, F + 0.01), (1.46, bv + 0.03, F + 0.02), r['rail'], faces='XvV')
    for i, h in enumerate(UNIT_LINE_H):
        case.box((h - 0.09, bv - 0.16, F + 0.01), (h + 0.09, bv + 0.16, F + 0.04), r['mccbside'], faces='XhHvV', rects={'X': r['mccb']})
        case.box((h - 0.055, bv - 0.10, F + 0.04), (h + 0.055, bv + 0.10, F + 0.07), r['mccbside'], faces='XhHvV', rects={'X': r['face']})
        case.box((h - 0.04, bv - 0.25, F + 0.01), (h + 0.04, bv - 0.19, F + 0.012), r['line%d' % i], faces='XhHvV')
    # Glands at the floor, where a cable on the floor meets each side (across the middle of the block): the high
    # voltage in on the left, the busway out at the front, the conduit out on the right.
    case.box((-0.498, -0.50, 0.33), (-0.46, -0.28, 0.67), r['gland'])
    case.box((-0.50, -0.48, 0.38), (-0.498, -0.32, 0.62), r['port_supply'])
    case.box((-0.17, -0.50, 0.90), (0.17, -0.28, 0.995), r['gland'])
    case.box((-0.12, -0.48, 0.995), (0.12, -0.32, 1.0), r['port_loads'])
    case.box((1.46, -0.50, 0.33), (1.498, -0.28, 0.67), r['gland'])
    case.box((1.498, -0.48, 0.38), (1.50, -0.32, 0.62), r['port_loads'])
    parts.append((case, 'case'))

    for i, h in enumerate(UNIT_LINE_H):
        hd = Part('unit_handle%d' % i)
        hd.box((h - 0.035, bv - 0.025, F + 0.066), (h + 0.035, bv + 0.025, F + 0.08), r['handle'])
        hd.box((h - 0.026, bv - 0.018, F + 0.08), (h + 0.026, bv + 0.018, F + 0.115), r['handle'])
        parts.append((hd, 'handle%d' % i))
        led = Part('unit_led%d' % i)
        led.box((h - 0.02, bv + 0.075, F + 0.07), (h + 0.02, bv + 0.095, F + 0.075), r['led'], faces='XhHvV')
        parts.append((led, 'led%d' % i))
    main = Part('unit_isolator')
    main.box((mh - 0.06, mv - 0.035, F + 0.066), (mh + 0.06, mv + 0.035, F + 0.082), r['handle'])
    main.box((mh - 0.045, mv - 0.026, F + 0.082), (mh + 0.045, mv + 0.026, F + 0.125), r['handle'])
    parts.append((main, 'isolator'))
    lever = Part('unit_hvhandle')
    lever.box((hh - 0.06, hv - 0.05, F + 0.03), (hh + 0.06, hv + 0.05, F + 0.055), r['isohandle'])
    lever.box((hh - 0.03, hv - 0.025, F + 0.055), (hh + 0.03, hv + 0.025, F + 0.12), r['isohandle'])
    parts.append((lever, 'hvhandle'))
    lamp = Part('unit_lamp')
    lamp.box((0.96, 1.02, F + 0.01), (1.04, 1.08, F + 0.025), r['lamp'], faces='XhHvV')
    parts.append((lamp, 'lamp'))

    turn = Matrix(((0, 1, 0, 0), (1, 0, 0, 0), (0, 0, -1, 0.5), (0, 0, 0, 1)))
    for p, name in parts:
        o = p.finish(collection, mat)
        o.data.transform(turn)
        o['part'] = name
        o.matrix_world = Matrix.Translation((0, offset_y, 0)) @ turn.inverted()
    tris = sum(len(p.vertices) - 2 for o in collection.objects for p in o.data.polygons)
    return {'objects': len(collection.objects), 'triangles': tris}


def save_unit(model_root=MODEL_ROOT):
    """Writes the unit substation, at the origin and with its parts' own names, to model/unitsubstation/."""
    col = bpy.data.collections['unit_new']
    moved = {o.name: o.matrix_world.copy() for o in col.objects}
    undo = []
    for o in col.objects:
        o.matrix_world.identity()
        want = o['part']
        other = bpy.data.objects.get(want)
        if other is not None and other is not o:
            undo.append((other, want))
            other.name = want + '_aside'
        undo.append((o, o.name))
        o.name = want
    tmp = bpy.data.scenes.new('unitsubstation')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, UNIT, UNIT + '.blend')
    try:
        bpy.data.libraries.write(path, {tmp}, path_remap='RELATIVE', fake_user=False, compress=True)
    finally:
        bpy.data.scenes.remove(tmp)
        for o, name in reversed(undo):
            o.name = name + '_tmp'
        for o, name in reversed(undo):
            o.name = name
        for o in col.objects:
            o.matrix_world = moved[o.name]
    return path


def unit_variants(model_root=MODEL_ROOT):
    """The 200 V and 50 V unit substations: the 800 V one's .obj and .mtl, pointing at their own texture."""
    src = os.path.join(model_root, UNIT, UNIT)
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    done = []
    for folder in UNIT_VARIANTS:
        if folder == UNIT:
            continue
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(obj.replace('mtllib %s.mtl' % UNIT, 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(mtl.replace('map_Kd %s.png' % UNIT, 'map_Kd %s.png' % folder))
        done.append(folder)
    return done
