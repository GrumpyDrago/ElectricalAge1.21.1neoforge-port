"""Builds the battery container model in Blender, with its texture, model type and screen coordinates.

One model for every battery container (16 variants): a battery model of type B, as BatteryDescriptor draws it, in
the mod's frame (BatteryRender turns it with front.glRotateXnRef): the node block at the front, x from -0.5; the
container runs back to x = 3.5, y from -0.5 (the floor) to 1.5, z within +-0.5. Parts:

    main                  the container
    plugPlus, plugMinus   the + and - terminals, on the -z and +z sides by the front
    battery_container     the band of its chemistry along both sides (LiFePO4), and battery_container_leadacid,
    _nicd, _liion         the others: the code draws the one of the container's chemistry
    screen                the door's display, dark: its corners are in the .txt (screenX, screenY0/Y1, screenZ0/Z1)
                          for code to draw on, looking at it from the front (-x): up is +y, right is +z

Placed in Blender as X = -z, Y = y, Z = x (the importer with forward Y, up X); the demo stands it upright.

In Blender (scene 'ELN Battery Container', made if missing), from the root of the repository:

    build()          # the model, its texture and .txt into model/batterycontainer, an upright copy to look at
    save_blend()     # model/batterycontainer/batterycontainer.blend
    blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/batterycontainer/batterycontainer.blend
"""
import math
import os

import bmesh
import bpy
from mathutils import Vector

TEX = 128
FOLDER = 'batterycontainer'
SCREEN = dict(x=-0.473, y0=0.64, y1=0.96, z0=-0.34, z1=-0.13)   # in the left door's panel, between bars
CHEMISTRIES = {
    # part: band colour
    'battery_container': (60, 200, 70),             # LiFePO4
    'battery_container_leadacid': (120, 124, 130),
    'battery_container_nicd': (230, 190, 40),
    'battery_container_liion': (235, 120, 40),
}
MODEL_ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(globals().get('__file__', '.'))), '..', '..',
                                          'src', 'main', 'resources', 'assets', 'eln', 'model'))
WHITE = (226, 229, 231)


def to_blender(p):
    return Vector((-p[2], p[1], p[0]))


# ---------------------------------------------------------------- texture

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[0, 0, 0, 255] for _ in range(w * h)]
        self.seed = 31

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


def shade(c, k):
    return tuple(max(0, min(255, v * k)) for v in c)


def paint():
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('wall', WHITE, 4), ('walllight', shade(WHITE, 1.04), 3), ('walldark', shade(WHITE, 0.82), 4),
        ('post', (70, 74, 80), 4), ('casting', (52, 54, 58), 4), ('roof', shade(WHITE, 0.94), 3),
        ('door', shade(WHITE, 0.97), 3), ('bar', (150, 154, 158), 6), ('handle', (40, 42, 46), 2),
        ('dark', (28, 30, 33), 2), ('hvac', (100, 104, 110), 4), ('fan', (36, 38, 42), 2),
        ('plus', (205, 40, 35), 2), ('minus', (40, 40, 44), 2), ('gland', (90, 94, 100), 4),
        ('lamp', (60, 200, 70), 0), ('louvre', shade(WHITE, 0.6), 3), ('pocket', (40, 42, 46), 2),
        ('bezel', (54, 58, 62), 3),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (part, col) in enumerate(CHEMISTRIES.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, col, 2)
        r[part] = (x + 1, y + 1, x + 7, y + 7)
    # Corrugation, 16 x 16: vertical ribs in light and shade.
    x0, y0 = 0, 32
    for k in range(16):
        col = (WHITE, shade(WHITE, 1.05), shade(WHITE, 0.9), shade(WHITE, 0.8))[k % 4]
        c.rect(x0 + k, y0, x0 + k + 1, y0 + 16, col, 3)
    r['corrugated'] = (x0, y0, x0 + 16, y0 + 16)
    # Louvres, 16 x 16.
    x0, y0 = 16, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, shade(WHITE, 0.7), 2)
    for k in range(0, 16, 3):
        c.rect(x0, y0 + k, x0 + 16, y0 + k + 1, shade(WHITE, 1.02))
        c.rect(x0, y0 + k + 1, x0 + 16, y0 + k + 2, shade(WHITE, 0.4))
    r['louvres'] = (x0, y0, x0 + 16, y0 + 16)
    # A fan grille, 16 x 16: rings and spokes.
    x0, y0 = 32, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, (90, 94, 100), 2)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 7.5 and (int(d) % 2 == 0 or x in (7, 8) or y in (7, 8)):
                c.set(x0 + x, y0 + y, (30, 32, 36))
    r['fangrille'] = (x0, y0, x0 + 16, y0 + 16)
    # The class 9 placard: a white diamond, black stripes on its top half.
    x0, y0 = 48, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, WHITE, 1)
    for y in range(16):
        for x in range(16):
            if abs(x - 7.5) + abs(y - 7.5) > 7.6:
                c.set(x0 + x, y0 + y, shade(WHITE, 0.97))
            elif abs(x - 7.5) + abs(y - 7.5) > 6.6:
                c.set(x0 + x, y0 + y, (20, 20, 20))
            elif y < 8 and x % 3 == 0:
                c.set(x0 + x, y0 + y, (20, 20, 20))
    for x in range(5, 11):
        c.set(x0 + x, y0 + 11, (20, 20, 20))
    r['class9'] = (x0, y0, x0 + 16, y0 + 16)
    # The high voltage sign: a yellow triangle with a black flash.
    x0, y0 = 64, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, WHITE, 1)
    for y in range(2, 15):
        half = (y - 2) * 0.55
        for x in range(16):
            if abs(x - 7.5) <= half:
                c.set(x0 + x, y0 + y, (20, 20, 20) if abs(x - 7.5) > half - 1 else (240, 200, 40))
    for a, b in ((8, 6), (7, 8), (8, 9), (7, 11)):
        c.rect(x0 + a, y0 + b, x0 + a + 1, y0 + b + 2, (20, 20, 20))
    r['hv'] = (x0, y0, x0 + 16, y0 + 16)
    # The screen, 32 x 32: dark, with a faint inner line; code draws on it when it works.
    x0, y0 = 80, 32
    c.rect(x0, y0, x0 + 32, y0 + 32, (12, 22, 16), 1)
    c.frame(x0, y0, x0 + 32, y0 + 32, (30, 44, 34))
    r['screenface'] = (x0, y0, x0 + 32, y0 + 32)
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

    def box(self, lo, hi, rect, faces='xXyYzZ', rects=None, tile=None):
        """tile: repeat the rect along the face's u every this many blocks (corrugation)."""
        (x0, y0, z0), (x1, y1, z1) = lo, hi
        rects = rects or {}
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
            if tile and f in 'zZ':
                # Cut the face along x into pieces of [tile], each spread over the whole rect.
                xs = [x0]
                while xs[-1] + tile < x1 - 1e-6:
                    xs.append(xs[-1] + tile)
                xs.append(x1)
                zf = z0 if f == 'z' else z1
                for a, b in zip(xs, xs[1:]):
                    self.quad([(a, y0, zf), (b, y0, zf), (b, y1, zf), (a, y1, zf)], rects.get(f, rect), n, u, v)
            else:
                self.quad(corners, rects.get(f, rect), n, u, v)

    def cylinder_x(self, center, radius, x0, x1, rect, cap_rect, sides=8):
        """A fan: an octagon facing +x from x0 to x1."""
        cy, cz = center
        pts = [(cy + radius * math.cos(2 * math.pi * (k + 0.5) / sides),
                cz + radius * math.sin(2 * math.pi * (k + 0.5) / sides)) for k in range(sides)]
        for k in range(sides):
            (ya, za), (yb, zb) = pts[k], pts[(k + 1) % sides]
            mid = 2 * math.pi * (k + 1) / sides
            self.quad([(x0, ya, za), (x0, yb, zb), (x1, yb, zb), (x1, ya, za)], rect,
                      (0, math.cos(mid), math.sin(mid)), (1, 0, 0), (0, -math.sin(mid), math.cos(mid)))
        self.quad([(x1, y, z) for y, z in pts], cap_rect, (1, 0, 0), (0, 0, -1), (0, 1, 0))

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


X0, X1, Y0, Y1, ZW = -0.46, 3.46, -0.5, 1.42, 0.47
POST = 0.07          # corner posts: square, flush with the walls' outer plane
RAIL = 0.08          # the bottom rails
ROOF = 0.06          # the top rails
BARS = (-0.40, -0.07, 0.07, 0.40)   # the doors' locking bars, at their edges and by the seam


def make_parts(collection, mat, r):
    m = Part('main')
    xa, xb = X0 + POST, X1 - POST
    # The frame: corner posts with their castings, bottom and top rails, all flush on the outside.
    for x0, x1 in ((X0, X0 + POST), (X1 - POST, X1)):
        for z0, z1 in ((-ZW, -ZW + POST), (ZW - POST, ZW)):
            m.box((x0, Y0 + RAIL, z0), (x1, Y1 - ROOF, z1), r['post'])
            m.box((x0, Y0, z0), (x1, Y0 + RAIL, z1), r['casting'])
            m.box((x0, Y1 - ROOF, z0), (x1, Y1, z1), r['casting'])
    m.box((xa, Y0, -ZW), (xb, Y0 + RAIL, ZW), r['post'], faces='yzZ')
    m.box((xa, Y1 - ROOF, -ZW), (xb, Y1, ZW), r['roof'], faces='YzZ')
    # The end rails, front and back, between the posts.
    for x0, x1, f in ((X0, X0 + POST, 'x'), (X1 - POST, X1, 'X')):
        m.box((x0, Y0, -ZW + POST), (x1, Y0 + RAIL, ZW - POST), r['post'], faces=f + 'y')
        m.box((x0, Y1 - ROOF, -ZW + POST), (x1, Y1, ZW - POST), r['roof'], faces=f + 'Y')
    # The corrugated side walls, set just inside the frame.
    inset = 0.012
    m.box((xa, Y0 + RAIL, -ZW + inset), (xb, Y1 - ROOF, ZW - inset), r['corrugated'], faces='zZ', tile=0.25)
    # Forklift pockets in the bottom rails.
    for xc in (0.9, 2.1):
        for f, zf in (('z', -ZW), ('Z', ZW)):
            z0, z1 = sorted((zf, zf + (0.002 if f == 'Z' else -0.002)))
            m.box((xc - 0.2, Y0 + 0.015, z0), (xc + 0.2, Y0 + RAIL - 0.015, z1), r['pocket'], faces=f)
    # Ventilation louvres high on both walls, near each end.
    for xc in (0.45, 2.55):
        for f, zf in (('z', -ZW + inset), ('Z', ZW - inset)):
            z0, z1 = sorted((zf, zf + (0.01 if f == 'Z' else -0.01)))
            m.box((xc - 0.28, 0.98, z0), (xc + 0.28, 1.22, z1), r['louvres'], faces=f + 'yYxX')
    # The front: the doors, set in the frame, with their seam, locking bars and handles.
    m.box((X0, Y0 + RAIL, -ZW + POST), (X0 + 0.02, Y1 - ROOF, ZW - POST), r['door'], faces='x')
    m.box((X0 - 0.002, Y0 + RAIL, -0.005), (X0, Y1 - ROOF, 0.005), r['dark'], faces='x')
    for zc in BARS:
        m.box((X0 - 0.022, Y0 + RAIL + 0.02, zc - 0.011), (X0, Y1 - ROOF - 0.02, zc + 0.011), r['bar'],
              faces='xyYzZ')
        for yc in (Y0 + RAIL + 0.08, Y1 - ROOF - 0.08):    # the bars' guides, top and bottom
            m.box((X0 - 0.03, yc - 0.025, zc - 0.022), (X0, yc + 0.025, zc + 0.022), r['casting'], faces='xyYzZ')
    for zc in (BARS[1], BARS[2]):
        # The handles, on the inner bars.
        m.box((X0 - 0.045, 0.3, zc - 0.012), (X0 - 0.022, 0.36, zc + 0.012), r['handle'], faces='xyYzZ')
        m.box((X0 - 0.06, 0.3, zc - 0.012), (X0 - 0.045, 0.6, zc + 0.012), r['handle'], faces='xyYzZ')
    # The left door's panel: the display in its bezel.
    m.box((X0 - 0.012, SCREEN['y0'] - 0.03, SCREEN['z0'] - 0.03), (X0, SCREEN['y1'] + 0.03, SCREEN['z1'] + 0.03),
          r['bezel'], faces='xyYzZ')
    # The right door's panel: the placards, one above the other.
    m.box((X0 - 0.004, 0.78, 0.13), (X0, 0.98, 0.34), r['hv'], faces='x')
    m.box((X0 - 0.004, 0.48, 0.13), (X0, 0.68, 0.34), r['class9'], faces='x')
    # The back: the end wall, set in the frame, and on it the cooling unit and its fans.
    m.box((X1 - 0.02, Y0 + RAIL, -ZW + POST), (X1, Y1 - ROOF, ZW - POST), r['walldark'], faces='X')
    m.box((X1, Y0 + 0.15, -0.38), (X1 + 0.06, Y1 - 0.15, 0.38), r['hvac'], faces='XyYzZ')
    for yc in (0.15, 0.75):
        m.cylinder_x((yc, 0.0), 0.2, X1 + 0.06, X1 + 0.075, r['fan'], r['fangrille'])
    # The terminal boxes on the sides by the front, each with its gland.
    for zs, f in ((-1, 'z'), (1, 'Z')):
        z0, z1 = sorted((zs * (ZW - inset), zs * (ZW + 0.03)))
        m.box((-0.22, -0.4, z0), (0.22, -0.12, z1), r['gland'], faces='xXyY' + f)
    m.finish(collection, mat)

    pp = Part('plugPlus')
    pp.box((-0.08, -0.34, -0.5), (0.08, -0.18, -ZW - 0.03), r['plus'], faces='xXyYz')
    pp.finish(collection, mat)
    pm = Part('plugMinus')
    pm.box((-0.08, -0.34, ZW + 0.03), (0.08, -0.18, 0.5), r['minus'], faces='xXyYZ')
    pm.finish(collection, mat)

    for part in CHEMISTRIES:
        # The chemistry's band along both walls under the top rail, and a lamp of its colour under the display.
        b = Part(part)
        for f, zf in (('z', -ZW + inset), ('Z', ZW - inset)):
            z0, z1 = sorted((zf, zf + (0.006 if f == 'Z' else -0.006)))
            b.box((xa + 0.05, 1.27, z0), (xb - 0.05, 1.32, z1), r[part], faces=f + 'yY')
        zc = (SCREEN['z0'] + SCREEN['z1']) / 2
        b.box((X0 - 0.01, SCREEN['y0'] - 0.1, zc - 0.03), (X0, SCREEN['y0'] - 0.05, zc + 0.03), r[part],
              faces='xyYzZ')
        b.finish(collection, mat)

    sc = Part('screen')
    sc.box((SCREEN['x'], SCREEN['y0'], SCREEN['z0']), (SCREEN['x'] + 0.001, SCREEN['y1'], SCREEN['z1']),
           r['screenface'], faces='x')
    sc.finish(collection, mat)


def write_txt(path):
    lines = ['# A battery model of type B. The door\'s screen, for code to draw on: the face at x (facing -x), y and',
             '# z its extent.', 's type B', 'o screen'] + [
        'f screen%s %.4f' % (k, SCREEN[v]) for k, v in (('X', 'x'), ('Y0', 'y0'), ('Y1', 'y1'), ('Z0', 'z0'),
                                                         ('Z1', 'z1'))]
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


def build(out_dir=MODEL_ROOT, scene_name='ELN Battery Container', show=('battery_container',
                                                                         'battery_container_liion')):
    """[show]: the chemistries the upright copies have (one container each)."""
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    canvas, r = paint()
    os.makedirs(os.path.join(out_dir, FOLDER), exist_ok=True)
    img = canvas.save(FOLDER + '.png', os.path.join(out_dir, FOLDER, FOLDER + '.png'))
    write_txt(os.path.join(out_dir, FOLDER, FOLDER + '.txt'))
    mat = material('batterycontainer_main', img)
    col = fresh_collection(scene, FOLDER + '_parts')
    make_parts(col, mat, r)
    col.hide_viewport = True
    demo = fresh_collection(scene, 'batterycontainer_demo')
    for k, chem in enumerate(show):
        for o in col.objects:
            if o['part'].startswith('battery_') and o['part'] != chem:
                continue
            d = bpy.data.objects.new('demo_%d_%s' % (k, o['part']), o.data)
            demo.objects.link(d)
            d.rotation_euler = (math.radians(90), 0, 0)
            d.location = (k * 1.4, 0, 0.5)
    tris = sum(len(p.vertices) - 2 for o in col.objects for p in o.data.polygons)
    return {'parts': sorted(o['part'] for o in col.objects), 'triangles': tris}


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
