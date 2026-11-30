"""Builds the power conduit fittings (50 V, 200 V and 800 V) in Blender, with their textures.

A conduit is drawn by code from these parts, placed along each connected side (PowerConduitRender):

    pipe    a galvanised pipe from the middle of the block (z = 0) out to z = 1, stretched to the length of each arm
    band    a ring of tape in the voltage's colour round the pipe, near the middle
    sleeve  a coupling round the pipe, at the middle of a straight run
    box     a junction box, at the middle where the run bends, branches or ends
    hub     where a pipe enters the box: on each connected side of a box
    collar  a white ring, tinted in a line's colour by the code, where a side joins a machine or a cable

The parts are given in the mod's frame for a part on a surface (x out of the surface, the arm along +z), and placed in
Blender as X = -z, Y = y, Z = x, as the importer does with forward Y, up X.

In Blender (scene 'ELN Power Conduit', made if missing), from the root of the repository:

    build()          # the parts, a demo of runs to look at, every variant's .png
    save_blend()     # model/powerconduit/powerconduit.blend: the parts only
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/powerconduit/powerconduit.blend
    variants()       # the 50 V and 800 V .obj and .mtl, from the 200 V one
    python script/expansion_models.py --approve powerconduitlv powerconduithv
"""
import math
import os

import bmesh
import bpy
from mathutils import Matrix, Vector

TEX_W, TEX_H = 64, 32
AXIS = 0.095       # height of the pipe's axis above the surface
R = 0.085          # pipe radius: a pipe about 3 pixels across
COLLAR = (0.2, 0.5 - 3.5 / 16)   # where the code draws the collar of a side joining a machine
VARIANTS = {
    # model folder: voltage colour
    'powerconduitlv': (60, 200, 70),
    'powerconduit': (55, 110, 200),
    'powerconduithv': (235, 110, 20),
}
MODEL_ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(globals().get('__file__', '.'))), '..', '..',
                                          'src', 'main', 'resources', 'assets', 'eln', 'model'))
PARTS = ('pipe', 'band', 'sleeve', 'box', 'hub', 'collar')


def to_blender(p):
    return Vector((-p[2], p[1], p[0]))


# ---------------------------------------------------------------- texture

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[0, 0, 0, 255] for _ in range(w * h)]
        self.seed = 4242

    def rnd(self):
        self.seed = (self.seed * 1103515245 + 12345) & 0x7fffffff
        return self.seed / 0x7fffffff

    def rect(self, x0, y0, x1, y1, c, noise=0):
        for y in range(y0, y1):
            for x in range(x0, x1):
                n = (self.rnd() - 0.5) * 2 * noise
                self.px[y * self.w + x] = [int(max(0, min(255, v + n))) for v in c[:3]] + [255]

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


GALV = (172, 176, 180)


def shade(c, k):
    return tuple(max(0, min(255, v * k)) for v in c)


def paint(band):
    c = Canvas(TEX_W, TEX_H)
    r = {}
    swatch = [
        # Galvanised steel, lit from above: the faces of a pipe take the shade of the way they face.
        ('galv_top', shade(GALV, 1.18), 5), ('galv_up', shade(GALV, 1.06), 5), ('galv_side', GALV, 5),
        ('galv_down', shade(GALV, 0.82), 4), ('galv_bottom', shade(GALV, 0.66), 3),
        ('band_top', shade(band, 1.12), 2), ('band', band, 2), ('band_dark', shade(band, 0.75), 2),
        ('strap', (150, 154, 158), 6), ('screw', (110, 114, 118), 3), ('box', (160, 164, 168), 5),
        ('lid', (184, 188, 192), 4), ('dark', (60, 62, 66), 2), ('collar', (236, 236, 236), 2),
        ('collar_dark', (190, 190, 190), 2), ('sleeve', (196, 198, 202), 5),
    ]
    for i, (name, colour, noise) in enumerate(swatch):
        x, y = (i % 8) * 8, (i // 8) * 8
        c.rect(x, y, x + 8, y + 8, colour, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    return c, r


# ---------------------------------------------------------------- geometry

class Part:
    def __init__(self, name):
        self.name = name
        self.bm = bmesh.new()
        self.uv = self.bm.loops.layers.uv.new('UVMap')
        self.turn = 0  # degrees about the surface normal (the mod's x), applied to what is drawn

    def _turned(self, p):
        a = math.radians(self.turn)
        x, y, z = p
        return (x, y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a))

    def face(self, corners, rect, normal):
        corners = [self._turned(p) for p in corners]
        normal = self._turned(normal)
        verts = [self.bm.verts.new(to_blender(p)) for p in corners]
        f = self.bm.faces.new(verts)
        f.normal_update()
        if f.normal.dot(to_blender(normal)) < 0:
            f.normal_flip()
        x0, y0, x1, y1 = rect
        # The swatches are flat colour: spread each face over its swatch.
        n = len(f.loops)
        for k, loop in enumerate(f.loops):
            u = x0 + (x1 - x0) * (0.2 + 0.6 * (k in (1, 2)))
            v = y0 + (y1 - y0) * (0.2 + 0.6 * (k in (2, 3)))
            loop[self.uv].uv = (u / TEX_W, 1 - v / TEX_H)

    def box(self, lo, hi, rect, faces='xXyYzZ', rects=None):
        (x0, y0, z0), (x1, y1, z1) = lo, hi
        rects = rects or {}
        spec = {
            'X': ([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)], (1, 0, 0)),
            'x': ([(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)], (-1, 0, 0)),
            'Y': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0)),
            'y': ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0)),
            'Z': ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1)),
            'z': ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1)),
        }
        for f in faces:
            corners, n = spec[f]
            self.face(corners, rects.get(f, rect), n)

    def tube(self, radius, z0, z1, rects, ends=False, end_rect=None, sides=8):
        """An octagonal tube round the pipe's axis from z0 to z1. rects: shade name -> rect, by the way a face looks."""
        pts = []
        for k in range(sides):
            a = 2 * math.pi * (k + 0.5) / sides
            pts.append((AXIS + radius * math.cos(a), radius * math.sin(a)))
        for k in range(sides):
            (xa, ya), (xb, yb) = pts[k], pts[(k + 1) % sides]
            mid = 2 * math.pi * (k + 1) / sides
            up = math.cos(mid)   # 1 facing straight out of the surface, -1 facing it
            shade_name = ('top' if up > 0.8 else 'up' if up > 0.3 else 'side' if up > -0.3 else
                          'down' if up > -0.8 else 'bottom')
            self.face([(xa, ya, z0), (xb, yb, z0), (xb, yb, z1), (xa, ya, z1)], rects[shade_name],
                      (math.cos(mid), math.sin(mid), 0))
        if ends:
            for z, n in ((z0, -1), (z1, 1)):
                self.face([(x, y, z) for x, y in pts], end_rect, (0, 0, n))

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
    bsdf.inputs['Roughness'].default_value = 0.45
    bsdf.inputs['Metallic'].default_value = 0.3
    tex = nt.nodes.new('ShaderNodeTexImage')
    tex.image = img
    tex.interpolation = 'Closest'
    nt.links.new(tex.outputs['Color'], bsdf.inputs['Base Color'])
    nt.links.new(bsdf.outputs['BSDF'], out.inputs['Surface'])
    return mat


def make_parts(collection, mat, r):
    galv = {k: r['galv_' + k] for k in ('top', 'up', 'side', 'down', 'bottom')}
    p = Part('pipe')
    p.tube(R, 0.0, 1.0, galv)
    p.finish(collection, mat)

    b = Part('band')
    b.tube(R + 0.004, 0.21, 0.245, {'top': r['band_top'], 'up': r['band_top'], 'side': r['band'],
                                    'down': r['band_dark'], 'bottom': r['band_dark']}, ends=True, end_rect=r['band'])
    b.finish(collection, mat)

    sl = Part('sleeve')
    sleeve = {k: r['sleeve'] for k in ('top', 'up', 'side')}
    sleeve.update({'down': r['galv_down'], 'bottom': r['galv_bottom']})
    sl.tube(R + 0.012, -0.05, 0.05, sleeve, ends=True, end_rect=r['sleeve'])
    sl.box((AXIS + R + 0.012, -0.012, -0.012), (AXIS + R + 0.022, 0.012, 0.012), r['screw'], faces='XyYzZ')
    sl.finish(collection, mat)

    bx = Part('box')
    # A cast junction box with a screwed lid, a hub on each side for the pipes.
    h = 0.15
    bx.box((0.0, -h, -h), (0.20, h, h), r['box'], faces='XyYzZ')
    bx.box((0.20, -h + 0.01, -h + 0.01), (0.215, h - 0.01, h - 0.01), r['lid'], faces='XyYzZ')
    for sy in (-1, 1):
        for sz in (-1, 1):
            y, z = sy * (h - 0.03), sz * (h - 0.03)
            bx.box((0.215, y - 0.012, z - 0.012), (0.222, y + 0.012, z + 0.012), r['screw'], faces='XyYzZ')
    bx.finish(collection, mat)

    hb = Part('hub')
    # A threaded hub on the box, where a pipe enters it: drawn on each side that has one.
    hub = {k: r['box'] for k in ('top', 'up', 'side', 'down', 'bottom')}
    hb.tube(R + 0.016, h, h + 0.035, hub, ends=False)
    hb.finish(collection, mat)

    c = Part('collar')
    col = {'top': r['collar'], 'up': r['collar'], 'side': r['collar'], 'down': r['collar_dark'],
           'bottom': r['collar_dark']}
    c.tube(R + 0.01, COLLAR[0], COLLAR[1], col, ends=True, end_rect=r['collar'])
    c.finish(collection, mat)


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
    col = fresh_collection(scene, 'powerconduit_demo')
    turn = {'R': 0, 'U': -90, 'L': 180, 'D': 90}   # about the surface normal (Blender Z), from the +z arm

    def place(part, block, rot, mat, length=None):
        o = bpy.data.objects.new('demo_' + part, parts[part].data)
        col.objects.link(o)
        gy, gz = block
        o.location = (-gz, gy, 0)
        o.rotation_euler = (0, 0, math.radians(rot))
        if length is not None:
            o.scale = (length, 1, 1)
        o.material_slots[0].link = 'OBJECT'
        o.material_slots[0].material = mat
        return o

    def block(pos, sides, mat, joins=()):
        straight = sorted(sides) in (['L', 'R'], ['D', 'U'])
        for s in sides:
            place('pipe', pos, turn[s], mat, 0.5)
            place('band', pos, turn[s], mat)
            if not straight:
                place('hub', pos, turn[s], mat)
        if straight:
            place('sleeve', pos, turn[sides[0]], mat)
        else:
            place('box', pos, 0, mat)
        for s in joins:
            place('collar', pos, turn[s], mat)   # white here: the code tints it in the line's colour

    mv, lv, hv = mats['powerconduit'], mats['powerconduitlv'], mats['powerconduithv']
    # 200 V: an end, a straight block, a tee feeding a machine above, a bend down, and an end below it.
    block((0, 0), 'R', mv)
    block((0, 1), 'LR', mv)
    block((0, 2), 'LRU', mv, joins='U')
    block((0, 3), 'LD', mv)
    block((-1, 3), 'U', mv)
    # 50 V and 800 V: straight runs beside it.
    for gy, m in ((-1.5, lv), (-2.5, hv)):
        block((gy, 0), 'R', m)
        block((gy, 1), 'LR', m)
        block((gy, 2), 'L', m)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Power Conduit', show='powerconduit'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    images, r = {}, None
    for folder, band in VARIANTS.items():
        canvas, r = paint(band)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
    mats = {f: material('conduit_' + f, img) for f, img in images.items()}
    parts_col = fresh_collection(scene, 'powerconduit_parts')
    make_parts(parts_col, mats[show], r)
    parts = {o['part']: o for o in parts_col.objects}
    demo(scene, parts, mats)
    parts_col.hide_viewport = True   # the parts sit at the origin; the demo shows them in use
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
    """Writes the parts to model/powerconduit/powerconduit.blend."""
    col = bpy.data.collections['powerconduit_parts']
    tmp = bpy.data.scenes.new('powerconduit')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, 'powerconduit', 'powerconduit.blend')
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
    """The 50 V and 800 V fittings: the 200 V .obj and .mtl, pointing at their own texture."""
    src = os.path.join(model_root, 'powerconduit', 'powerconduit')
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    done = []
    for folder in VARIANTS:
        if folder == 'powerconduit':
            continue
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(
            obj.replace('mtllib powerconduit.mtl', 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(
            mtl.replace('map_Kd powerconduit.png', 'map_Kd %s.png' % folder))
        done.append(folder)
    return done
