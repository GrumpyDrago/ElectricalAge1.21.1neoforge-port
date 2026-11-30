"""Builds the diesel generator sets (small and large) in Blender, with their textures and screen coordinates.

The model, in the mod's frame (GeneratorSetRender turns it with front.glRotateXnRef): the node block at the front,
x from -0.5; the set runs back to x = 2.5 over two more blocks, y from -0.5 (the floor) to 1.5, z within +-0.5.
Parts, as GeneratorSetDescriptor draws them:

    main    the set
    lamp    the running lamp on the control panel, lit while running
    screen  the control panel's display, dark: its corners are in the .txt (screenX, screenY0/Y1, screenZ0/Z1) for
            code to draw on, looking at it from the front (-x): up is +y, right is +z

Placed in Blender as X = -z, Y = y, Z = x (the importer with forward Y, up X); the demo stands them upright.

In Blender (scene 'ELN Generator Sets', made if missing), from the root of the repository:

    build()                    # both sets, their textures and .txt into their folders, upright copies to look at
    save_blend('gensetsmall'); save_blend('gensetlarge')
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/gensetsmall/gensetsmall.blend src/main/resources/assets/eln/model/gensetlarge/gensetlarge.blend
"""
import math
import os

import bmesh
import bpy
from mathutils import Vector

TEX = 128
VARIANTS = {
    # folder: body colour, rating on the plate, exhaust stacks
    'gensetsmall': ((220, 175, 30), '10KW', 1),
    'gensetlarge': ((46, 110, 62), '60KW', 2),
}
PORT = {'loads': (60, 200, 70), 'signal_in': (240, 240, 240), 'signal_out': (90, 220, 230)}
SCREEN = dict(x=-0.456, y0=0.72, y1=1.0, z0=-0.27, z1=0.05)
MODEL_ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(globals().get('__file__', '.'))), '..', '..',
                                          'src', 'main', 'resources', 'assets', 'eln', 'model'))


def to_blender(p):
    return Vector((-p[2], p[1], p[0]))


# ---------------------------------------------------------------- texture

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[0, 0, 0, 255] for _ in range(w * h)]
        self.seed = 99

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
    '6': ['111', '100', '111', '101', '111'], 'K': ['101', '101', '110', '101', '101'],
    'W': ['10001', '10001', '10101', '10101', '01010'],
}


def text(c, x, y, s, colour):
    for ch in s:
        for row, bits in enumerate(FONT[ch]):
            for col, b in enumerate(bits):
                if b == '1':
                    c.set(x + col, y + row, colour)
        x += len(FONT[ch][0]) + 1


def shade(c, k):
    return tuple(max(0, min(255, v * k)) for v in c)


def paint(body, rating):
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('body', body, 5), ('bodylight', shade(body, 1.1), 4), ('bodydark', shade(body, 0.78), 4),
        ('roof', shade(body, 0.92), 4), ('skid', (52, 54, 58), 4), ('tank', (70, 72, 76), 4),
        ('steel', (160, 164, 168), 6), ('dark', (28, 30, 33), 2), ('seam', shade(body, 0.55), 2),
        ('louvre', shade(body, 0.6), 3), ('grille', (60, 62, 66), 3), ('rust', (96, 64, 44), 8),
        ('exhaust', (70, 66, 62), 6), ('panel', (44, 48, 52), 3), ('lamp', (60, 200, 70), 0),
        ('estop', (210, 30, 30), 2), ('estopbase', (230, 200, 40), 2), ('handle', (30, 30, 32), 2),
        ('screen', (14, 26, 20), 2),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, col) in enumerate(PORT.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, col)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)
    # Louvre panel, 16 x 16: slats.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, shade(body, 0.7), 3)
    for k in range(0, 16, 3):
        c.rect(x0, y0 + k, x0 + 16, y0 + k + 1, shade(body, 1.05))
        c.rect(x0, y0 + k + 1, x0 + 16, y0 + k + 2, shade(body, 0.4))
    r['louvres'] = (x0, y0, x0 + 16, y0 + 16)
    # Radiator grille, 16 x 16: a mesh.
    x0, y0 = 16, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, (40, 42, 46), 2)
    for k in range(0, 16, 2):
        c.rect(x0 + k, y0, x0 + k + 1, y0 + 16, (78, 80, 86))
        c.rect(x0, y0 + k, x0 + 16, y0 + k + 1, (66, 68, 72))
    r['radiator'] = (x0, y0, x0 + 16, y0 + 16)
    # Rating plate, 24 x 9.
    x0, y0 = 32, 32
    c.rect(x0, y0, x0 + 24, y0 + 9, (230, 230, 226), 1)
    c.frame(x0, y0, x0 + 24, y0 + 9, (120, 120, 116))
    text(c, x0 + 3, y0 + 2, rating, (24, 24, 24))
    r['plate'] = (x0, y0, x0 + 24, y0 + 9)
    # The screen, 32 x 24: dark, with a faint bezel line; code draws on it when it works.
    x0, y0 = 64, 32
    c.rect(x0, y0, x0 + 32, y0 + 24, (12, 22, 16), 1)
    c.frame(x0, y0, x0 + 32, y0 + 24, (30, 44, 34))
    r['screenface'] = (x0, y0, x0 + 32, y0 + 24)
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
        # u x v = the outward normal on every face, so printed areas read the right way round; v is up (+y)
        # on the sides and ends.
        spec = {
            'x': ([(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)], (-1, 0, 0), (0, 0, 1), (0, 1, 0)),
            'X': ([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)], (1, 0, 0), (0, 0, -1), (0, 1, 0)),
            'z': ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1), (-1, 0, 0), (0, 1, 0)),
            'Z': ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1), (1, 0, 0), (0, 1, 0)),
            'Y': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0), (1, 0, 0), (0, 0, -1)),
            'y': ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0), (1, 0, 0), (0, 0, 1)),
        }
        for f in faces:
            corners, n, u, v = spec[f]
            self.quad(corners, rects.get(f, rect), n, u, v)

    def cylinder(self, center, radius, y0, y1, rect, cap_rect, sides=8):
        """An upright (along y) octagonal cylinder."""
        cx, cz = center
        pts = [(cx + radius * math.cos(2 * math.pi * (k + 0.5) / sides),
                cz + radius * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)]
        for k in range(sides):
            (xa, za), (xb, zb) = pts[k], pts[(k + 1) % sides]
            mid = 2 * math.pi * (k + 1) / sides
            self.quad([(xa, y0, za), (xb, y0, zb), (xb, y1, zb), (xa, y1, za)], rect,
                      (math.cos(mid), 0, math.sin(mid)), (-math.sin(mid), 0, math.cos(mid)), (0, 1, 0))
        self.quad([(x, y1, z) for x, z in pts], cap_rect, (0, 1, 0), (1, 0, 0), (0, 0, -1))

    def finish(self, collection, material):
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


def make_parts(collection, mat, r, stacks):
    m = Part('main')
    # The skid: two steel channels and cross members, the fuel tank between them with its filler.
    for z0, z1 in ((-0.47, -0.36), (0.36, 0.47)):
        m.box((-0.48, -0.5, z0), (2.48, -0.36, z1), r['skid'])
    m.box((-0.4, -0.5, -0.36), (2.4, -0.38, 0.36), r['skid'], faces='Yy')
    m.box((-0.4, -0.48, -0.355), (2.3, -0.22, 0.355), r['tank'], faces='xXzZY')
    m.box((1.9, -0.22, 0.2), (2.0, -0.19, 0.3), r['steel'], faces='xXzZY')
    # The canopy, with a roof that overhangs a little.
    m.box((-0.42, -0.22, -0.44), (2.3, 1.24, 0.44), r['body'], faces='xzZ', rects={'x': r['bodylight']})
    m.box((-0.45, 1.24, -0.465), (2.33, 1.3, 0.465), r['roof'])
    # Door seams and handles on both sides: three doors a side.
    for side, f in ((-0.441, 'z'), (0.441, 'Z')):
        z0, z1 = sorted((side, side + (0.006 if side > 0 else -0.006)))
        for xs in (0.45, 1.35):
            m.box((xs - 0.008, -0.2, z0), (xs + 0.008, 1.22, z1), r['seam'], faces=f)
        for xh in (0.33, 1.23, 2.1):
            m.box((xh - 0.06, 0.48, min(z0, z1) - (0.012 if side < 0 else 0)),
                  (xh + 0.06, 0.53, max(z0, z1) + (0.012 if side > 0 else 0)), r['handle'], faces=f + 'yY')
        # The air intake louvres by the front, the hot air out by the radiator.
        m.box((-0.3, 0.15, z0), (0.3, 1.05, z1), r['louvres'], faces=f)
        m.box((1.55, 0.15, z0), (2.2, 1.05, z1), r['louvres'], faces=f)
        # The rating plate.
        m.box((0.6, 0.85, z0), (0.95, 0.98, z1), r['plate'], faces=f)
    # The radiator at the back: a frame and the grille.
    m.box((2.3, -0.22, -0.44), (2.4, 1.24, 0.44), r['bodydark'], faces='yYzZ')
    m.box((2.4, -0.15, -0.38), (2.42, 1.16, 0.38), r['radiator'], faces='X')
    for z0, z1 in ((-0.44, -0.38), (0.38, 0.44)):
        m.box((2.3, -0.22, z0), (2.43, 1.24, z1), r['bodydark'], faces='X')
    m.box((2.3, -0.22, -0.38), (2.43, -0.15, 0.38), r['bodydark'], faces='XY')
    m.box((2.3, 1.16, -0.38), (2.43, 1.24, 0.38), r['bodydark'], faces='Xy')
    # On the roof: lifting eyes at the corners, the silencer, the exhaust stacks with rain caps.
    for x in (-0.3, 2.15):
        for z in (-0.36, 0.36):
            m.box((x - 0.03, 1.3, z - 0.01), (x + 0.03, 1.37, z + 0.01), r['steel'], faces='xXzZY')
    m.box((1.2, 1.3, -0.16), (1.95, 1.42, 0.16), r['exhaust'], faces='xXzZY')
    for k in range(stacks):
        z = 0.0 if stacks == 1 else (-0.12 if k == 0 else 0.12)
        m.cylinder((1.75, z), 0.055, 1.42, 1.5 if stacks == 1 else 1.49, r['rust'], r['dark'])
        m.box((1.68, 1.5 if stacks == 1 else 1.49, z - 0.07), (1.82, 1.5 if stacks == 1 else 1.49 + 0.01, z + 0.07),
              r['exhaust'], faces='xXzZYy')
    # The control panel at the front, recessed into the canopy: a screen, the lamp, an emergency stop, a key.
    m.box((-0.45, 0.3, -0.33), (-0.42, 1.1, 0.33), r['panel'], faces='xyYzZ')
    m.box((-0.454, SCREEN['y0'] - 0.02, SCREEN['z0'] - 0.02), (-0.45, SCREEN['y1'] + 0.02, SCREEN['z1'] + 0.02),
          r['dark'], faces='xyYzZ')
    m.box((-0.47, 0.42, 0.14), (-0.45, 0.56, 0.28), r['estopbase'], faces='xyYzZ')
    m.box((-0.49, 0.45, 0.17), (-0.47, 0.53, 0.25), r['estop'], faces='xyYzZ')
    m.box((-0.46, 0.45, -0.2), (-0.45, 0.53, -0.12), r['steel'], faces='xyYzZ')
    # The ports, in their colours: power at the front, the signals on the sides.
    m.box((-0.47, -0.36, -0.12), (-0.42, -0.2, 0.12), r['port_loads'])
    m.box((-0.3, -0.36, -0.47), (-0.1, -0.22, -0.44), r['port_signal_in'])
    m.box((-0.3, -0.36, 0.44), (-0.1, -0.22, 0.47), r['port_signal_out'])
    m.finish(collection, mat)

    lp = Part('lamp')
    lp.box((-0.47, 0.75, 0.12), (-0.456, 0.85, 0.22), r['lamp'], faces='xyYzZ')
    lp.finish(collection, mat)

    sc = Part('screen')
    sc.box((SCREEN['x'], SCREEN['y0'], SCREEN['z0']), (SCREEN['x'] + 0.001, SCREEN['y1'], SCREEN['z1']),
           r['screenface'], faces='x')
    sc.finish(collection, mat)


def write_txt(path):
    lines = ['# The generator set\'s screen, for code to draw on: the face at x (facing -x), y and z its extent.',
             'o screen'] + ['f screen%s %.4f' % (k, SCREEN[v]) for k, v in
                            (('X', 'x'), ('Y0', 'y0'), ('Y1', 'y1'), ('Z0', 'z0'), ('Z1', 'z1'))]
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


def build(out_dir=MODEL_ROOT, scene_name='ELN Generator Sets'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    demo = fresh_collection(scene, 'genset_demo')
    out = {}
    for k, (folder, (body, rating, stacks)) in enumerate(VARIANTS.items()):
        canvas, r = paint(body, rating)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        write_txt(os.path.join(out_dir, folder, folder + '.txt'))
        mat = material('genset_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        make_parts(col, mat, r, stacks)
        col.hide_viewport = True
        for o in col.objects:
            # Upright copies to look at: the mod's y (Blender Y) turned to Blender's Z.
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.rotation_euler = (math.radians(90), 0, 0)
            d.location = (k * 1.6, 0, 0.5)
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
    """Writes one set's parts to model/<folder>/<folder>.blend."""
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
