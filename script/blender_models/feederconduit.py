"""Builds the feeder conduits (50 V, 200 V and 800 V) in Blender, with their textures.

A feeder conduit is drawn by code from these parts as a busway is (BuswayRender, with FeederConduitDescriptor), so it
has a busway's parts, with the busway builder's helpers (busway.py, in this folder):

    duct      the trunking from the middle of the block (z = 0) out to z = 1, stretched to the length of each arm: flatter
              and wider than a busway, its lid striped with its four lines' colours (red, yellow, blue, white), a band
              in its voltage's colour along each side
    joint     the coupling at the end of each arm, its outer face at z = 0
    box       the junction box at the middle where the run bends, branches or ends
    boxlabel  the voltage plate on the box

In Blender (scene 'ELN Feeder Conduit', made if missing), from the root of the repository:

    build()          # the parts, a demo of runs, every variant's .png
    save_blend()     # model/feederconduit/feederconduit.blend
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/feederconduit/feederconduit.blend
    variants()       # the 50 V and 800 V .obj and .mtl, from the 200 V one
    python script/expansion_models.py --approve feederconduit50 feederconduit800
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_bw = {'__file__': os.path.join(_here, 'busway.py'), '__name__': 'busway_helpers'}
exec(compile(open(_bw['__file__'], encoding='utf-8').read(), _bw['__file__'], 'exec'), _bw)
Canvas, Part, material, text, text_width, shade, fresh_collection, part_names, restore_names, TEX, GREY = (
    _bw[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'shade', 'fresh_collection', 'part_names',
                     'restore_names', 'TEX', 'GREY'))

H = 0.13          # height of the trunking
W = 0.27          # half its width
MAIN = 'feederconduit'
LINES = [(210, 40, 35), (230, 200, 26), (51, 102, 230), (240, 240, 240)]
VARIANTS = {
    # model folder: voltage, colour (as the busways)
    'feederconduit50': ('50V', (60, 200, 70)),
    'feederconduit': ('200V', (55, 110, 200)),
    'feederconduit800': ('800V', (235, 110, 20)),
}
MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))


def paint(voltage, colour):
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('lid', shade(GREY, 1.12), 4), ('side', shade(GREY, 0.95), 4), ('under', shade(GREY, 0.7), 3),
        ('end', shade(GREY, 0.88), 3), ('band', colour, 2), ('joint', (112, 116, 122), 4),
        ('jointtop', (132, 136, 142), 4), ('bolt', (200, 200, 196), 3), ('rail', (70, 72, 76), 3),
        ('box', shade(GREY, 1.0), 4), ('boxtop', shade(GREY, 1.1), 3), ('seam', shade(GREY, 0.8), 2),
    ] + [('line%d' % i, col, 1) for i, col in enumerate(LINES)]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 8) * 8, (i // 8) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    # The voltage plate, 32 x 9, as the busways'.
    x0, y0 = 0, 24
    c.rect(x0, y0, x0 + 32, y0 + 9, colour, 1)
    c.frame(x0, y0, x0 + 32, y0 + 9, shade(colour, 0.6))
    ink = (24, 24, 24) if sum(colour) > 330 else (245, 245, 240)
    text(c, x0 + (32 - text_width(voltage)) // 2, y0 + 2, voltage, ink)
    r['plate'] = (x0, y0, x0 + 32, y0 + 9)
    return c, r


def make_parts(collection, mat, r):
    """In the mod's frame for a part on a surface: x out of it, the arm along +z, y across."""
    d = Part('duct')
    # The trunking: sides, a lid with a seam each side, the lines' stripes on the lid, a voltage band along each side.
    d.box((0.008, -W, 0.0), (H, W, 1.0), r['side'], faces='xyY', rects={'x': r['under']})
    d.box((H - 0.001, -W, 0.0), (H, W, 1.0), r['lid'], faces='X')
    for sy in (-1, 1):
        y0, y1 = sorted((sy * (W - 0.02), sy * W))
        d.box((H, y0, 0.0), (H + 0.004, y1, 1.0), r['seam'], faces='XyY')
        y0, y1 = sorted((sy * W, sy * (W + 0.003)))
        d.box((0.05, y0, 0.0), (0.09, y1, 1.0), r['band'], faces='yY')
    for i, yc in enumerate((-0.15, -0.05, 0.05, 0.15)):
        d.box((H, yc - 0.016, 0.0), (H + 0.003, yc + 0.016, 1.0), r['line%d' % i], faces='XyY')
    d.box((0.0, -0.2, 0.0), (0.008, 0.2, 1.0), r['rail'], faces='yYX')
    d.finish(collection, mat)

    j = Part('joint')
    # The coupling: a collar round the trunking, ending at z = 0, with a bolt each side and two on the lid.
    m = 0.016
    j.box((0.004, -W - m, -0.05), (H + m, W + m, 0.0), r['joint'], rects={'X': r['jointtop'], 'Z': r['end'],
                                                                          'z': r['end']})
    for yc in (-W + 0.06, W - 0.06):
        j.box((H + m, yc - 0.013, -0.038), (H + m + 0.01, yc + 0.013, -0.012), r['bolt'], faces='XyYzZ')
    for sy in (-1, 1):
        y0, y1 = sorted((sy * (W + m), sy * (W + m + 0.01)))
        j.box((H * 0.5 - 0.013, y0, -0.038), (H * 0.5 + 0.013, y1, -0.012), r['bolt'], faces='xXyYzZ')
    j.finish(collection, mat)

    b = Part('box')
    # The junction box: wider than the trunking, with a bolted lid.
    s = 0.31
    b.box((0.0, -s, -s), (H + 0.03, s, s), r['box'], faces='yYzZ')
    b.box((H + 0.03, -s - 0.01, -s - 0.01), (H + 0.045, s + 0.01, s + 0.01), r['boxtop'], rects={'X': r['boxtop']})
    for yc in (-s + 0.035, s - 0.035):
        for zc in (-s + 0.035, s - 0.035):
            b.box((H + 0.045, yc - 0.014, zc - 0.014), (H + 0.055, yc + 0.014, zc + 0.014), r['bolt'], faces='XyYzZ')
    # The lines' colours across the lid, so a box shows what it carries too.
    for i, yc in enumerate((-0.15, -0.05, 0.05, 0.15)):
        b.box((H + 0.045, yc - 0.016, 0.2), (H + 0.048, yc + 0.016, 0.26), r['line%d' % i], faces='X')
    b.finish(collection, mat)

    bl = Part('boxlabel')
    bl.box((H + 0.045, -0.075, -0.17), (H + 0.048, 0.075, 0.17), r['plate'], faces='X')
    bl.finish(collection, mat)


def demo(scene, parts, mats):
    """Runs laid out as the code would draw them, to look at: never exported."""
    col = fresh_collection(scene, 'feederconduit_demo')
    turn = {'R': 0, 'U': -90, 'L': 180, 'D': 90}

    def place(part, block, rot, mat, length=None, at=None):
        o = bpy.data.objects.new('demo_' + part, parts[part].data)
        col.objects.link(o)
        gy, gz = block
        o.location = (-gz, gy, 0)
        o.rotation_euler = (0, 0, math.radians(rot))
        if length is not None:
            o.scale = (length, 1, 1)
        if at is not None:
            o.location = (o.location[0] - at * math.cos(math.radians(rot)),
                          o.location[1] - at * math.sin(math.radians(rot)), 0)
        o.material_slots[0].link = 'OBJECT'
        o.material_slots[0].material = mat
        return o

    def block(pos, sides, mat):
        straight = sorted(sides) in (['L', 'R'], ['D', 'U'])
        for s in sides:
            place('duct', pos, turn[s], mat, 0.5)
            place('joint', pos, turn[s], mat, at=0.5)
        if not straight:
            place('box', pos, 0, mat)
            place('boxlabel', pos, 0, mat)

    for gy, folder in ((0.0, 'feederconduit'), (-1.6, 'feederconduit50'), (-3.2, 'feederconduit800')):
        m = mats[folder]
        block((gy, 0), 'R', m)
        block((gy, 1), 'LR', m)
        block((gy, 2), 'LRU', m)
        block((gy, 3), 'L', m)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Feeder Conduit', show=MAIN):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    images, r = {}, None
    for folder, (voltage, colour) in VARIANTS.items():
        canvas, r = paint(voltage, colour)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
    mats = {f: material('feederconduit_' + f, img) for f, img in images.items()}
    parts_col = fresh_collection(scene, 'feederconduit_parts')
    make_parts(parts_col, mats[show], r)
    parts = {o['part']: o for o in parts_col.objects}
    demo(scene, parts, mats)
    parts_col.hide_viewport = True
    tris = sum(len(p.vertices) - 2 for o in parts_col.objects for p in o.data.polygons)
    return {'parts': sorted(parts), 'triangles': tris}


def save_blend(model_root=MODEL_ROOT):
    """Writes the parts to model/feederconduit/feederconduit.blend."""
    col = bpy.data.collections['feederconduit_parts']
    tmp = bpy.data.scenes.new('feederconduit')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, MAIN, MAIN + '.blend')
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


def variants(model_root=MODEL_ROOT):
    """The 50 V and 800 V conduits: the 200 V .obj and .mtl, pointing at their own texture."""
    src = os.path.join(model_root, MAIN, MAIN)
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    done = []
    for folder in VARIANTS:
        if folder == MAIN:
            continue
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(obj.replace('mtllib %s.mtl' % MAIN, 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(mtl.replace('map_Kd %s.png' % MAIN, 'map_Kd %s.png' % folder))
        done.append(folder)
    return done
