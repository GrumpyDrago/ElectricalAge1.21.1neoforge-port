"""Builds the busway fittings (50 V, 200 V, 800 V and 3200 V bus duct) in Blender, with their textures.

A busway is drawn by code from these parts, placed along each connected side (BuswayRender):

    duct    the steel housing from the middle of the block (z = 0) out to z = 1, stretched to the length of each arm
    joint   a bolted joint pack, its outer face at z = 0: drawn at the end of each arm, so two busways meeting make
            one pack, and one ending in a machine is closed by a flange
    box     a junction box at the middle where the run bends, branches or ends
    boxlabel  the voltage plate on top of the junction box (straight runs show the voltage by the duct's stripe)

The parts are given in the mod's frame for a part on a surface (x out of the surface, the arm along +z), and placed in
Blender as X = -z, Y = y, Z = x, as the importer does with forward Y, up X.

In Blender (scene 'ELN Busway', made if missing), from the root of the repository:

    build()          # the parts, a demo of runs to look at, every variant's .png
    save_blend()     # model/busway800/busway800.blend: the parts only
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/busway800/busway800.blend
    variants()       # the 200 V and 3200 V .obj and .mtl, from the 800 V one
    python script/expansion_models.py --approve busway50 busway200 busway3200
"""
import math
import os

import bmesh
import bpy
from mathutils import Vector

TEX = 64
H = 0.21          # height of the housing
W = 0.20          # half its width
MAIN = 'busway800'
VARIANTS = {
    # model folder: voltage, colour
    'busway50': ('50V', (60, 200, 70)),
    'busway200': ('200V', (55, 110, 200)),
    'busway800': ('800V', (235, 110, 20)),
    'busway3200': ('3200V', (150, 60, 200)),
}
MODEL_ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(globals().get('__file__', '.'))), '..', '..',
                                          'src', 'main', 'resources', 'assets', 'eln', 'model'))


def to_blender(p):
    return Vector((-p[2], p[1], p[0]))


# ---------------------------------------------------------------- texture

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[0, 0, 0, 255] for _ in range(w * h)]
        self.seed = 777

    def rnd(self):
        self.seed = (self.seed * 1103515245 + 12345) & 0x7fffffff
        return self.seed / 0x7fffffff

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y * self.w + x] = [int(c[0]), int(c[1]), int(c[2]), 255]

    def rect(self, x0, y0, x1, y1, c, noise=0):
        for y in range(y0, y1):
            for x in range(x0, x1):
                n = (self.rnd() - 0.5) * 2 * noise
                self.set(x, y, [max(0, min(255, v + n)) for v in c[:3]])

    def frame(self, x0, y0, x1, y1, c):
        for x in range(x0, x1):
            self.set(x, y0, c)
            self.set(x, y1 - 1, c)
        for y in range(y0, y1):
            self.set(x0, y, c)
            self.set(x1 - 1, y, c)

    def save(self, name, path):
        img = bpy.data.images.get(name)
        if img is None:
            img = bpy.data.images.new(name, self.w, self.h, alpha=True)
        elif tuple(img.size) != (self.w, self.h):
            img.scale(self.w, self.h)
        flat = []
        for y in range(self.h - 1, -1, -1):
            for x in range(self.w):
                flat.extend(v / 255.0 for v in self.px[y * self.w + x])
        img.pixels.foreach_set(flat)
        img.filepath_raw = path
        img.file_format = 'PNG'
        img.save()
        return img


FONT = {
    '0': ['111', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
    '2': ['111', '001', '111', '100', '111'], '3': ['111', '001', '011', '001', '111'],
    '5': ['111', '100', '111', '001', '111'],
    '8': ['111', '101', '111', '101', '111'], 'V': ['10001', '10001', '01010', '01010', '00100'],
}


def text_width(s):
    return sum(len(FONT[ch][0]) + 1 for ch in s) - 1


def text(c, x, y, s, colour):
    for ch in s:
        for row, bits in enumerate(FONT[ch]):
            for col, b in enumerate(bits):
                if b == '1':
                    c.set(x + col, y + row, colour)
        x += len(FONT[ch][0]) + 1


def shade(c, k):
    return tuple(max(0, min(255, v * k)) for v in c)


GREY = (150, 154, 160)


def paint(voltage, colour):
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('top', shade(GREY, 1.15), 4), ('side', GREY, 4), ('under', shade(GREY, 0.7), 3), ('rib', shade(GREY, 1.05), 3),
        ('end', shade(GREY, 0.9), 3), ('stripe', colour, 2), ('joint', (112, 116, 122), 4),
        ('jointtop', (132, 136, 142), 4), ('bolt', (200, 200, 196), 3), ('rail', (70, 72, 76), 3),
        ('box', shade(GREY, 1.0), 4), ('boxtop', shade(GREY, 1.12), 3), ('dark', (40, 42, 46), 2),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 8) * 8, (i // 8) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    # The voltage plate, 32 x 9: white text on the voltage's colour.
    x0, y0 = 0, 24
    c.rect(x0, y0, x0 + 32, y0 + 9, colour, 1)
    c.frame(x0, y0, x0 + 32, y0 + 9, shade(colour, 0.6))
    ink = (24, 24, 24) if sum(colour) > 330 else (245, 245, 240)
    text(c, x0 + (32 - text_width(voltage)) // 2, y0 + 2, voltage, ink)
    r['plate'] = (x0, y0, x0 + 32, y0 + 9)
    return c, r


# ---------------------------------------------------------------- geometry

class Part:
    def __init__(self, name):
        self.name = name
        self.bm = bmesh.new()
        self.uv = self.bm.loops.layers.uv.new('UVMap')

    def quad(self, corners, rect, normal, u_axis, v_axis):
        us = [sum(a * b for a, b in zip(p, u_axis)) for p in corners]
        vs = [sum(a * b for a, b in zip(p, v_axis)) for p in corners]
        u0, u1, v0, v1 = min(us), max(us), min(vs), max(vs)
        f = self.bm.faces.new([self.bm.verts.new(to_blender(p)) for p in corners])
        f.normal_update()
        if f.normal.dot(to_blender(normal)) < 0:
            f.normal_flip()
        x0, y0, x1, y1 = rect
        for loop in f.loops:
            p = (loop.vert.co.z, loop.vert.co.y, -loop.vert.co.x)
            fu = (sum(a * b for a, b in zip(p, u_axis)) - u0) / ((u1 - u0) or 1)
            fv = (sum(a * b for a, b in zip(p, v_axis)) - v0) / ((v1 - v0) or 1)
            loop[self.uv].uv = ((x0 + fu * (x1 - x0)) / TEX, 1 - (y1 - fv * (y1 - y0)) / TEX)

    def box(self, lo, hi, rect, faces='xXyYzZ', rects=None):
        (x0, y0, z0), (x1, y1, z1) = lo, hi
        rects = rects or {}
        spec = {
            # The top (X) reads along the run: u along +z, v across, toward -y (u x v = +x, so not mirrored).
            'X': ([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)], (1, 0, 0), (0, 0, 1), (0, -1, 0)),
            'x': ([(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)], (-1, 0, 0), (0, 0, 1), (0, 1, 0)),
            'Y': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0), (0, 0, 1), (1, 0, 0)),
            'y': ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0), (0, 0, -1), (1, 0, 0)),
            'Z': ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1), (0, 1, 0), (1, 0, 0)),
            'z': ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1), (0, -1, 0), (1, 0, 0)),
        }
        for f in faces:
            corners, n, u, v = spec[f]
            self.quad(corners, rects.get(f, rect), n, u, v)

    def finish(self, collection, material):
        mesh = bpy.data.meshes.get(self.name)
        if mesh is not None and mesh.users == 0:
            bpy.data.meshes.remove(mesh)
        mesh = bpy.data.meshes.new(self.name)
        self.bm.to_mesh(mesh)
        self.bm.free()
        mesh.materials.append(material)
        obj = bpy.data.objects.new(self.name, mesh)
        # Another model in the file may have a part of this name: Blender then calls this one name.001.
        # The part's own name is kept here, and given back while the .blend is written (save_blend).
        obj['part'] = self.name
        collection.objects.link(obj)
        return obj


def material(name, img):
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    mat.use_nodes = True
    nt = mat.node_tree
    nt.nodes.clear()
    out = nt.nodes.new('ShaderNodeOutputMaterial')
    bsdf = nt.nodes.new('ShaderNodeBsdfPrincipled')
    bsdf.inputs['Roughness'].default_value = 0.55
    tex = nt.nodes.new('ShaderNodeTexImage')
    tex.image = img
    tex.interpolation = 'Closest'
    nt.links.new(tex.outputs['Color'], bsdf.inputs['Base Color'])
    nt.links.new(bsdf.outputs['BSDF'], out.inputs['Surface'])
    return mat


def make_parts(collection, mat, r):
    d = Part('duct')
    # The housing: sides, top, a seam stripe in the voltage's colour, cooling ribs, and a mounting rail under it.
    d.box((0.012, -W, 0.0), (H, W, 1.0), r['side'], faces='xyY', rects={'x': r['under']})
    d.box((H - 0.001, -W, 0.0), (H, W, 1.0), r['top'], faces='X')
    d.box((H, -0.018, 0.0), (H + 0.003, 0.018, 1.0), r['stripe'], faces='XyY')
    for x0 in (0.055, 0.135):
        for sy in (-1, 1):
            y0, y1 = sorted((sy * W, sy * (W + 0.012)))
            d.box((x0, y0, 0.0), (x0 + 0.03, y1, 1.0), r['rib'], faces='xXyY')
    d.box((0.0, -0.16, 0.0), (0.012, 0.16, 1.0), r['rail'], faces='yYX')
    d.finish(collection, mat)

    j = Part('joint')
    # The joint pack: a flange round the housing, ending at z = 0, with its bolts.
    m = 0.018
    j.box((0.004, -W - m, -0.06), (H + m, W + m, 0.0), r['joint'], rects={'X': r['jointtop'], 'Z': r['end'],
                                                                          'z': r['end']})
    for zc in (-0.03,):
        for yc in (-W + 0.05, 0.0, W - 0.05):
            j.box((H + m, yc - 0.014, zc - 0.014), (H + m + 0.012, yc + 0.014, zc + 0.014), r['bolt'], faces='XyYzZ')
        for sy in (-1, 1):
            y0, y1 = sorted((sy * (W + m), sy * (W + m + 0.012)))
            j.box((H * 0.5 - 0.014, y0, zc - 0.014), (H * 0.5 + 0.014, y1, zc + 0.014), r['bolt'], faces='xXyYzZ')
    j.finish(collection, mat)

    b = Part('box')
    # The junction box: a wider housing with a bolted cover.
    s = 0.26
    b.box((0.0, -s, -s), (H + 0.03, s, s), r['box'], faces='yYzZ')
    b.box((H + 0.03, -s - 0.01, -s - 0.01), (H + 0.045, s + 0.01, s + 0.01), r['boxtop'],
          rects={'X': r['boxtop']})
    for yc in (-s + 0.035, s - 0.035):
        for zc in (-s + 0.035, s - 0.035):
            b.box((H + 0.045, yc - 0.014, zc - 0.014), (H + 0.055, yc + 0.014, zc + 0.014), r['bolt'], faces='XyYzZ')
    b.finish(collection, mat)

    bl = Part('boxlabel')
    bl.box((H + 0.045, -0.075, -0.17), (H + 0.048, 0.075, 0.17), r['plate'], faces='X')
    bl.finish(collection, mat)


def fresh_collection(scene, name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    col = bpy.data.collections.new(name)
    scene.collection.children.link(col)
    return col


def demo(scene, parts, mats):
    """Runs laid out as the code would draw them, to look at: never exported."""
    col = fresh_collection(scene, 'busway_demo')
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
            # Along the arm by [at]: the arm runs along local -X in Blender.
            o.location = (o.location[0] - at * math.cos(math.radians(rot)),
                          o.location[1] - at * math.sin(math.radians(rot)), 0)
        o.material_slots[0].link = 'OBJECT'
        o.material_slots[0].material = mat
        return o

    def block(pos, sides, mat, ends=None):
        """ends: side -> arm length, for a side reaching into a machine (default: the edge)."""
        ends = ends or {}
        straight = sorted(sides) in (['L', 'R'], ['D', 'U'])
        for s in sides:
            length = ends.get(s, 0.5)
            place('duct', pos, turn[s], mat, length)
            place('joint', pos, turn[s], mat, at=length)
        if not straight:
            place('box', pos, 0, mat)
            place('boxlabel', pos, 0, mat)

    m800, m200, m3200, m50 = mats['busway800'], mats['busway200'], mats['busway3200'], mats['busway50']
    # 800 V: into a machine on the left, straight, a tee, a bend down, an end.
    block((0, 0), 'LR', m800, ends={'L': 0.62})
    block((0, 1), 'LR', m800)
    block((0, 2), 'LRU', m800)
    block((0, 3), 'LD', m800)
    block((-1, 3), 'U', m800)
    for gy, m in ((-2.0, m200), (-3.0, m3200), (-4.0, m50)):
        block((gy, 0), 'R', m)
        block((gy, 1), 'LR', m)
        block((gy, 2), 'L', m)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Busway', show=MAIN):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    images, r = {}, None
    for folder, (voltage, colour) in VARIANTS.items():
        canvas, r = paint(voltage, colour)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
    mats = {f: material('busway_' + f, img) for f, img in images.items()}
    parts_col = fresh_collection(scene, 'busway_parts')
    make_parts(parts_col, mats[show], r)
    parts = {o['part']: o for o in parts_col.objects}
    demo(scene, parts, mats)
    parts_col.hide_viewport = True
    tris = sum(len(p.vertices) - 2 for o in parts_col.objects for p in o.data.polygons)
    return {'parts': sorted(parts), 'triangles': tris}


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
    """Writes the parts to model/busway800/busway800.blend."""
    col = bpy.data.collections['busway_parts']
    tmp = bpy.data.scenes.new('busway')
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
    """The other busways: the 800 V .obj and .mtl, pointing at their own texture."""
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
