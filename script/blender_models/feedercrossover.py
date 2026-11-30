"""Builds the feeder crossover's housing in Blender, with its texture.

The feeder crossover (FeederCrossoverRender) draws each of its lines as the busway's duct, or as a cable for a supply
cable, out to the sides it joins, and this housing where they meet: a square box low enough for one line to pass
straight through it, with a raised bridge across its top carrying the other one over, and a plate on the bridge with
the crossover symbol of a wiring diagram (one line hopping over the other). Its parts, in the mod's frame for a part on
a surface (x out of the surface; the left-right line along z, the down-up one along y), as busway.py's are:

    housing   the box and its bridge
    plate     the crossover symbol on the bridge

With only supply cables crossing, the code draws it smaller. The texture and geometry helpers are the busway builder's.

In Blender (scene 'ELN Feeder Crossover', made if missing), from the root of the repository:

    build()          # the parts, a demo of two busway runs crossing (with the busway's parts, if built), the .png
    save_blend()     # model/feedercrossover/feedercrossover.blend
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/feedercrossover/feedercrossover.blend
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_bw = {'__file__': os.path.join(_here, 'busway.py'), '__name__': 'busway_helpers'}
exec(compile(open(_bw['__file__'], encoding='utf-8').read(), _bw['__file__'], 'exec'), _bw)
Canvas, Part, material, shade, fresh_collection, part_names, restore_names, TEX, GREY = (
    _bw[k] for k in ('Canvas', 'Part', 'material', 'shade', 'fresh_collection', 'part_names', 'restore_names', 'TEX', 'GREY'))
BUS_H, BUS_W = _bw['H'], _bw['W']

MAIN = 'feedercrossover'
S = 0.30            # half the housing's side
BASE = BUS_H + 0.05  # the box's top, over the busway's duct
BRIDGE = 0.13       # half the bridge's width
HUMP = 0.11         # how far the bridge stands over the box
MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    dark = (78, 82, 90)
    swatch = [
        ('box', shade(GREY, 0.95), 4), ('boxtop', shade(GREY, 1.08), 3), ('under', shade(GREY, 0.7), 3),
        ('bridge', dark, 3), ('bridgetop', shade(dark, 1.15), 3), ('bolt', (200, 200, 196), 3),
        ('flange', (112, 116, 122), 4), ('stripe', (235, 200, 40), 2), ('stripedark', (30, 30, 30), 1),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 8) * 8, (i // 8) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    # The plate, 24 x 24: white, a black line across and one down it, hopping over the first in a half circle.
    x0, y0 = 0, 24
    c.rect(x0, y0, x0 + 24, y0 + 24, (236, 236, 230), 1)
    c.frame(x0, y0, x0 + 24, y0 + 24, (60, 60, 60))
    ink = (24, 24, 24)
    c.rect(x0 + 3, y0 + 11, x0 + 21, y0 + 13, ink)          # the line straight across
    c.rect(x0 + 11, y0 + 3, x0 + 13, y0 + 7, ink)           # the other, down to its hop
    c.rect(x0 + 11, y0 + 17, x0 + 13, y0 + 21, ink)         # and on below it
    for a in range(0, 181, 6):                              # the hop: a half circle over the first line
        t = math.radians(a)
        px, py = x0 + 12 + round(5 * math.sin(t)) - 1, y0 + 12 - round(5 * math.cos(t))
        c.rect(px, py, px + 2, py + 1, ink)
    r['plate'] = (x0, y0, x0 + 24, y0 + 24)
    # Hazard stripes for the bridge's ends, 16 x 8.
    x0, y0 = 24, 24
    for i in range(16):
        for j in range(8):
            c.set(x0 + i, y0 + j, (235, 200, 40) if ((i + j) // 3) % 2 == 0 else (30, 30, 30))
    r['hazard'] = (x0, y0, x0 + 16, y0 + 8)
    return c, r


def make_parts(collection, mat, r):
    h = Part('housing')
    # The box, square, its top over the busway's duct, a flange round its foot.
    h.box((0.0, -S, -S), (BASE, S, S), r['box'], faces='yYzZ')
    h.box((BASE - 0.001, -S, -S), (BASE, S, S), r['boxtop'], faces='X')
    h.box((0.0, -S - 0.02, -S - 0.02), (0.02, S + 0.02, S + 0.02), r['flange'], faces='XyYzZ')
    # The bridge across the top, along y (the down-up line), standing [HUMP] over the box, sloped down at each end,
    # with hazard stripes on its ends.
    top = BASE + HUMP
    h.box((BASE, -S + 0.06, -BRIDGE), (top, S - 0.06, BRIDGE), r['bridge'], faces='zZ',
          rects={'z': r['bridge'], 'Z': r['bridge']})
    h.box((top - 0.001, -S + 0.06, -BRIDGE), (top, S - 0.06, BRIDGE), r['bridgetop'], faces='X')
    for sy in (-1, 1):
        y0, y1 = sorted((sy * (S - 0.06), sy * (S - 0.06 + 0.005)))
        h.box((BASE, y0, -BRIDGE), (top, y1, BRIDGE), r['hazard'], faces='yY')
    # Bolts at the box's corners and along the bridge.
    for yc in (-S + 0.035, S - 0.035):
        for zc in (-S + 0.035, S - 0.035):
            h.box((BASE, yc - 0.014, zc - 0.014), (BASE + 0.01, yc + 0.014, zc + 0.014), r['bolt'], faces='XyYzZ')
    for yc in (-S + 0.10, S - 0.10):
        for zc in (-BRIDGE + 0.03, BRIDGE - 0.03):
            h.box((top, yc - 0.012, zc - 0.012), (top + 0.008, yc + 0.012, zc + 0.012), r['bolt'], faces='XyYzZ')
    h.finish(collection, mat)

    p = Part('plate')
    p.box((BASE + HUMP, -0.09, -0.09), (BASE + HUMP + 0.003, 0.09, 0.09), r['plate'], faces='X')
    p.finish(collection, mat)


def demo(scene, parts, mat):
    """The housing where two busway runs cross, with the busway's own parts if busway.py built them here."""
    col = fresh_collection(scene, 'feedercrossover_demo')
    for name in ('housing', 'plate'):
        o = bpy.data.objects.new('demo_' + name, parts[name].data)
        col.objects.link(o)
    busway = {o.get('part'): o for o in bpy.data.objects if o.get('part') in ('duct', 'joint')
              and o.users_collection and o.users_collection[0].name == 'busway_parts'}
    if len(busway) == 2:
        # The arms, as BuswayRender places them: along +z turned about x, here about Blender's Z.
        for rot in (0, 90, 180, 270):
            o = bpy.data.objects.new('demo_duct', busway['duct'].data)
            col.objects.link(o)
            o.rotation_euler = (0, 0, math.radians(rot))
            o.scale = (0.5, 1, 1)
            j = bpy.data.objects.new('demo_joint', busway['joint'].data)
            col.objects.link(j)
            j.rotation_euler = (0, 0, math.radians(rot))
            j.location = (-0.5 * math.cos(math.radians(rot)), -0.5 * math.sin(math.radians(rot)), 0)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Feeder Crossover'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    os.makedirs(os.path.join(out_dir, MAIN), exist_ok=True)
    img = canvas.save(MAIN + '.png', os.path.join(out_dir, MAIN, MAIN + '.png'))
    mat = material('feedercrossover_main', img)
    parts_col = fresh_collection(scene, 'feedercrossover_parts')
    make_parts(parts_col, mat, r)
    parts = {o['part']: o for o in parts_col.objects}
    demo(scene, parts, mat)
    parts_col.hide_viewport = True
    tris = sum(len(p.vertices) - 2 for o in parts_col.objects for p in o.data.polygons)
    return {'parts': sorted(parts), 'triangles': tris}


def save_blend(model_root=MODEL_ROOT):
    """Writes the parts to model/feedercrossover/feedercrossover.blend."""
    col = bpy.data.collections['feedercrossover_parts']
    tmp = bpy.data.scenes.new('feedercrossover')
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
