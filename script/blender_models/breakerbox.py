"""Builds the breaker box models (200 V, 50 V and 800 V) in Blender, with their textures and pivots.

The three share one mesh and differ in colour and in the voltage printed on them. To make them again, in a Blender
whose scene 'ELN Breaker Box' exists (or pass scene_name), run this file and then, from the root of the repository:

    build(MODEL_ROOT)        # the model in the scene, every variant's .png and .txt into its folder
    save_blend(MODEL_ROOT)   # model/breakerbox/breakerbox.blend
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/breakerbox/breakerbox.blend
    variants(MODEL_ROOT)     # the 50 V and 800 V .obj and .mtl, from the 200 V one
    python script/expansion_models.py --approve breakerbox50 breakerbox800

Laid out as it hangs on a wall: h runs to the viewer's right, v up, x out of the wall. In the mod's frame that is
x = x, y = -h, z = -v (on a wall the code faces six-node parts so that -z is up and +y is to the left), and in Blender
X = -z, Y = y, Z = x, which is what the importer gives with forward Y, up X.

The code (BreakerBoxDescriptor.draw) turns handle N about y at its pivot, a positive angle tipping it up (on), and the
door about z on its hinge, a positive angle swinging it out.
"""
import os

import bmesh
import bpy
from mathutils import Matrix, Vector

TEX = 128
LINES = 8
LINE_H = [-0.385 + i * 0.11 for i in range(LINES)]   # line 1 on the left
HANDLE_V = -0.01
HINGE_H = -0.455
LINE_DYES = [0, 1, 14, 11, 2, 4, 5, 15]
DYES = [(51, 51, 51), (255, 13, 13), (51, 128, 26), (77, 51, 26), (51, 51, 255), (179, 13, 255), (51, 179, 230),
        (179, 179, 179), (102, 102, 102), (255, 128, 128), (13, 255, 13), (230, 204, 26), (102, 128, 255),
        (230, 77, 230), (255, 153, 77), (255, 255, 255)]
PORT = {'supply': (240, 140, 20), 'loads': (60, 200, 70)}
WHITE = (232, 232, 228)
VARIANTS = {
    # folder: voltage, enclosure colour, label colour
    'breakerbox': ('200V', (190, 192, 196), WHITE),
    'breakerbox50': ('50V', (206, 214, 222), (60, 200, 70)),
    'breakerbox800': ('800V', (72, 76, 82), (235, 110, 20)),
}


def mod(h, v, x):
    return (x, -h, -v)


def to_blender(p):
    return Vector((-p[2], p[1], p[0]))


# ---------------------------------------------------------------- texture

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[0, 0, 0, 255] for _ in range(w * h)]
        self.seed = 12345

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
        if img is None or img.size[0] != self.w:
            if img:
                bpy.data.images.remove(img)
            img = bpy.data.images.new(name, self.w, self.h, alpha=True)
        flat = []
        for y in range(self.h - 1, -1, -1):  # Blender stores rows bottom first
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
    '4': ['101', '101', '111', '001', '001'], '5': ['111', '100', '111', '001', '111'],
    '6': ['111', '100', '111', '101', '111'], '7': ['111', '001', '010', '010', '010'],
    '8': ['111', '101', '111', '101', '111'], '9': ['111', '101', '111', '001', '111'],
    'C': ['111', '100', '100', '100', '111'], 'V': ['10001', '10001', '01010', '01010', '00100'],
    'I': ['1', '1', '1', '1', '1'], 'O': ['111', '101', '101', '101', '111'],
}


def text_width(s, scale=1):
    return sum((len(FONT[ch][0]) + 1) * scale for ch in s) - scale


def text(c, x, y, s, colour, scale=1):
    for ch in s:
        glyph = FONT[ch]
        for row, bits in enumerate(glyph):
            for col, b in enumerate(bits):
                if b == '1':
                    c.rect(x + col * scale, y + row * scale, x + (col + 1) * scale, y + (row + 1) * scale, colour)
        x += (len(glyph[0]) + 1) * scale


def shade(c, k):
    return tuple(max(0, min(255, v * k)) for v in c)


def ink_on(colour):
    return (24, 24, 24) if sum(colour) > 300 else (240, 240, 236)


def paint(voltage, body, label):
    """The texture of one variant, and the pixel rect of each swatch or printed area (the same for every variant)."""
    c = Canvas(TEX, TEX)
    r = {}
    steel = (150, 155, 160)
    swatch = [
        ('plate', shade(body, 0.86), 5), ('body', body, 4), ('bezel', shade(body, 0.93), 3),
        ('cover', shade(body, 1.06), 3), ('dark', (28, 30, 33), 2), ('breaker', (236, 236, 230), 2),
        ('breakerside', (214, 214, 208), 2), ('handle', (32, 32, 36), 3), ('led', (205, 40, 35), 0),
        ('screw', steel, 6), ('door', shade(body, 1.02), 3), ('panel', shade(body, 1.09), 2),
        ('latch', (44, 46, 50), 3), ('hinge', (120, 124, 130), 5), ('gland', (60, 62, 66), 4),
        ('label', label, 1),
    ]
    for i, (name, colour, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, colour, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, d in enumerate(DYES):
        x, y = i * 8, 8
        c.rect(x, y, x + 8, y + 8, d)
        r['dye%d' % i] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, colour) in enumerate(PORT.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, colour)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)

    # The printed face of a breaker's nose, 16 x 40 pixels, top = up the wall.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 16, y0 + 40, (238, 238, 232), 2)
    c.frame(x0, y0, x0 + 16, y0 + 40, (200, 200, 194))
    c.rect(x0 + 3, y0 + 2, x0 + 13, y0 + 8, (40, 42, 46))       # trip lamp window, round the LED
    text(c, x0 + 7, y0 + 10, 'I', (40, 40, 40))                  # I: on, with the handle up
    c.rect(x0 + 4, y0 + 17, x0 + 12, y0 + 30, (52, 54, 58))      # handle slot
    c.rect(x0 + 5, y0 + 18, x0 + 11, y0 + 29, (30, 31, 34))
    text(c, x0 + 6, y0 + 31, 'O', (40, 40, 40))                  # O: off, with the handle down
    r['face'] = (x0, y0, x0 + 16, y0 + 40)

    # The circuit label strip, 128 x 8: the line numbers over the breakers, 1 on the left.
    x0, y0 = 0, 80
    strip = label if label != WHITE else (240, 240, 236)
    c.rect(x0, y0, x0 + 128, y0 + 8, strip, 1)
    c.frame(x0, y0, x0 + 128, y0 + 8, shade(strip, 0.65))
    for i in range(LINES):
        u = (LINE_H[i] + 0.44) / 0.88
        text(c, int(x0 + u * 128) - 1, y0 + 2, str(i + 1), ink_on(strip))
    r['labelstrip'] = (x0, y0, x0 + 128, y0 + 8)

    # The warning label: yellow with a black flash.
    x0, y0 = 32, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, (235, 200, 40), 2)
    c.frame(x0, y0, x0 + 16, y0 + 16, (30, 30, 30))
    for a, b in ((8, 3), (7, 5), (6, 7), (7, 8), (9, 8), (8, 10), (7, 12)):
        c.rect(x0 + a, y0 + b, x0 + a + 2, y0 + b + 2, (25, 25, 25))
    r['warning'] = (x0 + 1, y0 + 1, x0 + 15, y0 + 15)

    # The voltage plate on the door, 48 x 16, in the label colour.
    x0, y0 = 48, 32
    c.rect(x0, y0, x0 + 48, y0 + 16, label, 1)
    c.frame(x0, y0, x0 + 48, y0 + 16, shade(label, 0.6))
    w = text_width(voltage, 2)
    text(c, x0 + (48 - w) // 2, y0 + 3, voltage, ink_on(label), 2)
    r['voltage'] = (x0, y0, x0 + 48, y0 + 16)
    # The same, small, for the cover beside the label strip.
    x0, y0 = 96, 32
    c.rect(x0, y0, x0 + 24, y0 + 8, label, 1)
    w = text_width(voltage)
    text(c, x0 + (24 - w) // 2, y0 + 2, voltage, ink_on(label))
    r['voltagesmall'] = (x0, y0, x0 + 24, y0 + 8)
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
        face = self.bm.faces.new([self.bm.verts.new(to_blender(p)) for p in corners])
        face.normal_update()
        if face.normal.dot(to_blender(normal)) < 0:
            face.normal_flip()
        x0, y0, x1, y1 = rect
        for loop in face.loops:
            p = (loop.vert.co.z, loop.vert.co.y, -loop.vert.co.x)  # back to the mod's frame
            fu = (sum(a * b for a, b in zip(p, u_axis)) - u0) / ((u1 - u0) or 1)
            fv = (sum(a * b for a, b in zip(p, v_axis)) - v0) / ((v1 - v0) or 1)
            loop[self.uv].uv = ((x0 + fu * (x1 - x0)) / TEX, 1 - (y1 - fv * (y1 - y0)) / TEX)

    def box(self, lo, hi, rect, faces='xXhHvV', rects=None):
        """A box between two wall-frame corners (h, v, x). Faces: x/X back/front, h/H left/right, v/V bottom/top."""
        a, b = mod(*lo), mod(*hi)
        x0, x1 = sorted((a[0], b[0]))
        y0, y1 = sorted((a[1], b[1]))
        z0, z1 = sorted((a[2], b[2]))
        rects = rects or {}
        # Wall-frame face: corners, outward normal, u axis (viewer's right = -y), v axis (up = -z), in the mod frame.
        spec = {
            'X': ([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)], (1, 0, 0), (0, -1, 0), (0, 0, -1)),
            'x': ([(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)], (-1, 0, 0), (0, 1, 0), (0, 0, -1)),
            'h': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0), (0, 0, -1), (1, 0, 0)),
            'H': ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0), (0, 0, -1), (1, 0, 0)),
            'V': ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1), (0, -1, 0), (1, 0, 0)),
            'v': ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1), (0, -1, 0), (1, 0, 0)),
        }
        for f in faces:
            corners, n, u, v = spec[f]
            self.quad(corners, rects.get(f, rect), n, u, v)

    def finish(self, collection, material, pivot=None):
        mesh = bpy.data.meshes.get(self.name)
        if mesh is not None:
            bpy.data.meshes.remove(mesh)
        mesh = bpy.data.meshes.new(self.name)
        self.bm.to_mesh(mesh)
        self.bm.free()
        mesh.materials.append(material)
        obj = bpy.data.objects.new(self.name, mesh)
        collection.objects.link(obj)
        if pivot is not None:
            # The object origin on the pivot, so the part can be turned in Blender as the game turns it.
            offset = to_blender(mod(*pivot))
            mesh.transform(Matrix.Translation(-offset))
            obj.location = offset
        return obj


def material(img):
    mat = bpy.data.materials.get('main') or bpy.data.materials.new('main')
    mat.use_nodes = True
    nt = mat.node_tree
    nt.nodes.clear()
    out = nt.nodes.new('ShaderNodeOutputMaterial')
    bsdf = nt.nodes.new('ShaderNodeBsdfPrincipled')
    bsdf.inputs['Roughness'].default_value = 0.6
    tex = nt.nodes.new('ShaderNodeTexImage')
    tex.image = img
    tex.interpolation = 'Closest'
    nt.links.new(tex.outputs['Color'], bsdf.inputs['Base Color'])
    nt.links.new(bsdf.outputs['BSDF'], out.inputs['Surface'])
    return mat


def pivots_txt(path):
    """The pivots the code turns the parts about, in the mod's frame."""
    lines = ['# Pivots of the breaker box parts, made by the Blender build of the model']
    for i, h in enumerate(LINE_H):
        x, y, z = mod(h, HANDLE_V, 0.23)
        lines += ['o handle%d' % i, 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    x, y, z = mod(HINGE_H, 0.0, 0.30)
    lines += ['o door', 'f originX %.4f' % x, 'f originY %.4f' % y, 'f originZ %.4f' % z]
    open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def build(out_dir, collection_name='breakerbox_new', scene_name='ELN Breaker Box', show='breakerbox'):
    """Builds the model into the scene (textured as variant [show]) and writes every variant's texture and pivots."""
    scene = bpy.data.scenes[scene_name]
    original = scene.collection.children.get('breakerbox')
    if original is not None:
        for o in original.objects:
            if not o.name.startswith('old_'):
                o.name = 'old_' + o.name
                o.data.name = 'old_' + o.data.name
            for slot in o.material_slots:
                if slot.material and not slot.material.name.startswith('old_'):
                    slot.material.name = 'old_' + slot.material.name
    old = scene.collection.children.get(collection_name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    collection = bpy.data.collections.new(collection_name)
    scene.collection.children.link(collection)

    images, r = {}, None
    for folder, (voltage, body, label) in VARIANTS.items():
        canvas, r = paint(voltage, body, label)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        images[folder] = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        pivots_txt(os.path.join(out_dir, folder, folder + '.txt'))
    mat = material(images[show])

    case = Part('case')
    # The back plate against the wall, the tub, and the dead-front cover the breakers clip through.
    case.box((-0.47, -0.38, 0.0), (0.47, 0.38, 0.02), r['plate'])
    case.box((-0.455, -0.36, 0.02), (0.455, 0.36, 0.155), r['body'], faces='hHvV')
    case.box((-0.443, -0.345, 0.155), (0.443, 0.345, 0.165), r['cover'], faces='X')
    # The bezel the door closes on.
    t = 0.012
    case.box((-0.455, -0.345, 0.155), (0.455, -0.345 + t, 0.30), r['bezel'])
    case.box((-0.455, 0.345 - t, 0.155), (0.455, 0.345, 0.30), r['bezel'])
    case.box((-0.455, -0.345 + t, 0.155), (-0.455 + t, 0.345 - t, 0.30), r['bezel'])
    case.box((0.455 - t, -0.345 + t, 0.155), (0.455, 0.345 - t, 0.30), r['bezel'])
    # The circuit numbers above the breakers, the voltage beside them, and the colour tags below.
    case.box((-0.44, 0.205, 0.165), (0.44, 0.255, 0.167), r['labelstrip'], faces='X')
    case.box((-0.10, 0.27, 0.165), (0.10, 0.32, 0.167), r['voltagesmall'], faces='X')
    for i, h in enumerate(LINE_H):
        case.box((h - 0.03, -0.235, 0.165), (h + 0.03, -0.205, 0.167), r['dye%d' % LINE_DYES[i]], faces='XhHvV')
    # The breakers: a body with shoulders above and below, a raised nose with the handle and trip lamp, two screws.
    for h in LINE_H:
        case.box((h - 0.0535, -0.17, 0.165), (h + 0.0535, 0.17, 0.20), r['breakerside'], faces='XhHvV',
                 rects={'X': r['breaker']})
        case.box((h - 0.0495, -0.11, 0.20), (h + 0.0495, 0.11, 0.23), r['breakerside'], faces='XhHvV',
                 rects={'X': r['face']})
        for sv in (-0.14, 0.14):
            case.box((h - 0.012, sv - 0.012, 0.20), (h + 0.012, sv + 0.012, 0.204), r['screw'], faces='XhHvV')
    # Cable glands: the supply in at the top, the circuits out at the bottom, in the port colours.
    for sign, kind in ((1, 'supply'), (-1, 'loads')):
        a, b = sorted((0.36 * sign, 0.45 * sign))
        case.box((-0.05, a, 0.02), (0.05, b, 0.12), r['gland'])
        a, b = sorted((0.45 * sign, 0.50 * sign))
        case.box((-0.035, a, 0.035), (0.035, b, 0.105), r['port_' + kind])
    case.finish(collection, mat)

    for i, h in enumerate(LINE_H):
        # The handle: a toggle lever on a hub, turning about its base.
        hd = Part('handle%d' % i)
        v = HANDLE_V
        hd.box((h - 0.03, v - 0.024, 0.226), (h + 0.03, v + 0.024, 0.242), r['handle'])
        hd.box((h - 0.022, v - 0.016, 0.242), (h + 0.022, v + 0.016, 0.288), r['handle'])
        hd.box((h - 0.026, v - 0.02, 0.288), (h + 0.026, v + 0.02, 0.30), r['handle'])
        hd.finish(collection, mat, pivot=(h, HANDLE_V, 0.23))
        led = Part('led%d' % i)
        led.box((h - 0.018, 0.068, 0.23), (h + 0.018, 0.095, 0.237), r['led'], faces='XhHvV')
        led.finish(collection, mat)

    door = Part('door')
    # The door, hinged on its left edge, with a window over the trip lamps.
    for v0, v1 in ((-0.345, 0.055), (0.11, 0.345)):
        door.box((-0.455, v0, 0.30), (0.455, v1, 0.312), r['door'])
    for h0, h1 in ((-0.455, -0.43), (0.43, 0.455)):
        door.box((h0, 0.055, 0.30), (h1, 0.11, 0.312), r['door'])
    # A raised panel with the voltage plate and the warning label, the latch on the free edge, the hinge knuckles.
    door.box((-0.40, -0.31, 0.312), (0.40, 0.02, 0.318), r['panel'], faces='XhHvV')
    door.box((-0.30, -0.12, 0.318), (-0.06, -0.04, 0.319), r['voltage'], faces='X')
    door.box((0.02, -0.14, 0.318), (0.12, -0.04, 0.319), r['warning'], faces='X')
    door.box((0.385, -0.07, 0.312), (0.425, 0.01, 0.33), r['latch'])
    door.box((0.395, -0.05, 0.33), (0.415, -0.01, 0.333), r['screw'], faces='X')
    for hv in (-0.27, 0.0, 0.27):
        door.box((-0.465, hv - 0.04, 0.295), (-0.448, hv + 0.04, 0.312), r['hinge'])
    door.finish(collection, mat, pivot=(HINGE_H, 0.0, 0.30))
    tris = sum(len(p.vertices) - 2 for o in collection.objects for p in o.data.polygons)
    return {'objects': len(collection.objects), 'triangles': tris}


MODEL_ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(globals().get('__file__', '.'))), '..', '..',
                                          'src', 'main', 'resources', 'assets', 'eln', 'model'))


def save_blend(model_root, collection_name='breakerbox_new'):
    """Writes the model, at rest, to model/breakerbox/breakerbox.blend, with its texture referenced relatively."""
    col = bpy.data.collections[collection_name]
    saved = {o.name: tuple(o.rotation_euler) for o in col.objects}
    for o in col.objects:
        o.rotation_euler = (0, 0, 0)  # the game turns the parts itself
    tmp = bpy.data.scenes.new('breakerbox')
    tmp.collection.children.link(col)
    path = os.path.join(model_root, 'breakerbox', 'breakerbox.blend')
    try:
        bpy.data.libraries.write(path, {tmp}, path_remap='RELATIVE', fake_user=False, compress=True)
    finally:
        bpy.data.scenes.remove(tmp)
        for o in col.objects:
            o.rotation_euler = saved[o.name]
    return path


def variants(model_root):
    """The 50 V and 800 V boxes: the 200 V box's .obj and .mtl, pointing at their own texture."""
    src = os.path.join(model_root, 'breakerbox', 'breakerbox')
    obj = open(src + '.obj', encoding='utf-8').read()
    mtl = open(src + '.mtl', encoding='utf-8').read()
    for folder in VARIANTS:
        if folder == 'breakerbox':
            continue
        dst = os.path.join(model_root, folder, folder)
        open(dst + '.obj', 'w', encoding='utf-8', newline='\n').write(
            obj.replace('mtllib breakerbox.mtl', 'mtllib %s.mtl' % folder))
        open(dst + '.mtl', 'w', encoding='utf-8', newline='\n').write(
            mtl.replace('map_Kd breakerbox.png', 'map_Kd %s.png' % folder))
    return [f for f in VARIANTS if f != 'breakerbox']
