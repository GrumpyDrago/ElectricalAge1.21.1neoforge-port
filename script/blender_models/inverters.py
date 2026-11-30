"""Builds the inverter models in Blender, with their textures and screen coordinates.

Five models, as PowerInverterDescriptor draws them (parts main, lampgrid, lampisland, and screen), in the mod's frame
(PowerInverterRender turns them with front.glRotateXnRef; the front is -x, left -z, up +y, the node block's floor at
y = -0.5):

    hybridinverter, hybridinverterlarge    a floor cabinet one block wide and two high (200 V and 800 V)
    wallinverter, wallinverterlarge        hung on the wall behind it (at x = 0.5), two blocks high
    centralinverter                        a cabinet two blocks long (to x = 1.5) and two high

The port tabs stay where the code connects them (see PowerInverterDescriptor.wall). Each screen is a part of its own,
dark, with its corners in the .txt (screenX, screenY0/Y1, screenZ0/Z1: facing -x, up +y, right +z) for code to draw
the state, the panels' power, the output and the battery on.

Placed in Blender as X = -z, Y = y, Z = x (the importer with forward Y, up X); the demo stands them upright.

In Blender (scene 'ELN Inverters', made if missing), from the root of the repository:

    build()                         # every model, its texture and .txt into its folder, upright copies to look at
    for f in FOLDERS: save_blend(f)
    blender --background --python script/blender_export.py -- <each model/<f>/<f>.blend>
"""
import math
import os

import bmesh
import bpy
from mathutils import Vector

TEX = 128
PORT = {'loads': (60, 200, 70), 'grid': (55, 110, 220), 'solar': (235, 205, 40), 'battery': (210, 40, 35)}
BLUE, ORANGE, PURPLE = (55, 110, 200), (235, 110, 20), (150, 60, 200)
WHITE, DARK = (226, 228, 230), (80, 84, 90)
VARIANTS = {
    # folder: kind, body colour, band colour, badge
    'hybridinverter': ('hybrid', WHITE, BLUE, '200V'),
    'hybridinverterlarge': ('hybrid', DARK, ORANGE, '800V'),
    'wallinverter': ('wall', WHITE, BLUE, '200V'),
    'wallinverterlarge': ('wall', DARK, ORANGE, '800V'),
    'centralinverter': ('central', (170, 176, 182), PURPLE, '3200V'),
}
FOLDERS = list(VARIANTS)
SCREENS = {
    'hybrid': dict(x=-0.317, y0=0.72, y1=0.98, z0=-0.3, z1=0.08),
    'wall': dict(x=0.197, y0=0.76, y1=1.0, z0=-0.3, z1=0.06),
    'central': dict(x=-0.473, y0=0.78, y1=1.06, z0=-0.36, z1=-0.02),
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
        self.seed = 55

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
    '0': ['111', '101', '101', '101', '111'], '2': ['111', '001', '111', '100', '111'],
    '3': ['111', '001', '011', '001', '111'], '8': ['111', '101', '111', '101', '111'],
    'V': ['10001', '10001', '01010', '01010', '00100'],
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


def paint(body, band, badge):
    c = Canvas(TEX, TEX)
    r = {}
    swatch = [
        ('body', body, 4), ('bodylight', shade(body, 1.07), 3), ('bodydark', shade(body, 0.8), 4),
        ('plinth', (40, 42, 46), 3), ('band', band, 2), ('bezel', (40, 44, 48), 3), ('fin', shade(body, 0.88), 3),
        ('findark', shade(body, 0.62), 3), ('cover', shade(body, 0.92), 3), ('gland', (60, 62, 66), 3),
        ('isolator', (235, 200, 40), 2), ('knob', (205, 40, 35), 2), ('handle', (36, 38, 42), 2),
        ('green', (60, 200, 70), 0), ('orange', (235, 110, 20), 0), ('steel', (160, 164, 168), 5),
        ('bracket', (110, 114, 120), 4), ('conduit', (150, 152, 156), 4), ('fanring', (70, 74, 80), 3),
    ]
    for i, (name, col, noise) in enumerate(swatch):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, col) in enumerate(PORT.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, col)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)
    # Louvres, 16 x 16.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, shade(body, 0.7), 2)
    for k in range(0, 16, 3):
        c.rect(x0, y0 + k, x0 + 16, y0 + k + 1, shade(body, 1.05))
        c.rect(x0, y0 + k + 1, x0 + 16, y0 + k + 2, shade(body, 0.4))
    r['louvres'] = (x0, y0, x0 + 16, y0 + 16)
    # A fan grille, 16 x 16.
    x0, y0 = 16, 32
    c.rect(x0, y0, x0 + 16, y0 + 16, (90, 94, 100), 2)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 7.5 and (int(d) % 2 == 0 or x in (7, 8) or y in (7, 8)):
                c.set(x0 + x, y0 + y, (30, 32, 36))
    r['fangrille'] = (x0, y0, x0 + 16, y0 + 16)
    # The voltage badge, 28 x 9, in the band's colour.
    x0, y0 = 32, 32
    c.rect(x0, y0, x0 + 28, y0 + 9, band, 1)
    c.frame(x0, y0, x0 + 28, y0 + 9, shade(band, 0.6))
    ink = (24, 24, 24) if sum(band) > 330 else (245, 245, 240)
    text(c, x0 + (28 - text_width(badge)) // 2, y0 + 2, badge, ink)
    r['badge'] = (x0, y0, x0 + 28, y0 + 9)
    # The screen, 32 x 24: dark, a faint inner line; code draws on it when it works.
    x0, y0 = 64, 32
    c.rect(x0, y0, x0 + 32, y0 + 24, (10, 20, 28), 1)
    c.frame(x0, y0, x0 + 32, y0 + 24, (28, 42, 54))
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
        # u x v = the outward normal on every face, so printed areas read the right way round; v is up (+y) on the
        # sides and ends.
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

    def fan_up(self, center, radius, y0, y1, rect, cap_rect, sides=8):
        """A round hood on a roof: an octagon from y0 up to y1, its grille on top."""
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


def front_panel(m, lamps, r, s, xf, isolator_at=None):
    """The screen's bezel, a lamp pair to its right and an isolator below: on the face at x = xf (facing -x)."""
    m.box((xf - 0.012, s['y0'] - 0.03, s['z0'] - 0.03), (xf, s['y1'] + 0.03, s['z1'] + 0.03), r['bezel'],
          faces='xyYzZ')
    zl = s['z1'] + 0.1
    g = lamps['lampgrid']
    g.box((xf - 0.014, s['y1'] - 0.1, zl - 0.04), (xf, s['y1'] - 0.02, zl + 0.04), r['green'], faces='xyYzZ')
    o = lamps['lampisland']
    o.box((xf - 0.014, s['y1'] - 0.22, zl - 0.04), (xf, s['y1'] - 0.14, zl + 0.04), r['orange'], faces='xyYzZ')
    if isolator_at is not None:
        yi, zi = isolator_at
        m.box((xf - 0.01, yi - 0.07, zi - 0.07), (xf, yi + 0.07, zi + 0.07), r['isolator'], faces='xyYzZ')
        m.box((xf - 0.035, yi - 0.015, zi - 0.06), (xf - 0.01, yi + 0.015, zi + 0.06), r['knob'], faces='xyYzZ')


def side_fins(m, r, x0, x1, y0, y1, zface, outward, count=6):
    """Heatsink fins standing out of a side face (z = zface, outward = +1 or -1)."""
    step = (x1 - x0) / count
    for k in range(count):
        xa = x0 + step * (k + 0.25)
        za, zb = sorted((zface, zface + outward * 0.03))
        m.box((xa, y0, za), (xa + step * 0.5, y1, zb), r['fin'], faces='xXyY' + ('Z' if outward > 0 else 'z'),
              rects={'x': r['findark'], 'X': r['findark']})


def port_tab(m, r, side, kind, inner, y0=-0.5, y1=-0.36, along=(-0.08, 0.08)):
    a0, a1 = along
    t = r['port_' + kind]
    if side == 'front':
        m.box((-0.5, y0, a0), (-inner, y1, a1), t)
    elif side == 'back':
        m.box((inner, y0, a0), (0.5, y1, a1), t)
    elif side == 'left':
        m.box((a0, y0, -0.5), (a1, y1, -inner), t)
    elif side == 'right':
        m.box((a0, y0, inner), (a1, y1, 0.5), t)


def hybrid(m, lamps, r, s):
    # A plinth, the cabinet, its top band and badge, heatsinks down both sides, a terminal cover at the bottom.
    m.box((-0.3, -0.5, -0.4), (0.38, -0.42, 0.4), r['plinth'])
    m.box((-0.3, -0.42, -0.38), (0.36, 1.38, 0.38), r['body'], faces='xXyYzZ', rects={'x': r['bodylight']})
    m.box((-0.305, 1.24, -0.385), (0.365, 1.3, 0.385), r['band'], faces='xXzZ')
    m.box((-0.306, 1.1, -0.15), (-0.3, 1.18, 0.15), r['badge'], faces='x')
    for zf, out in ((-0.38, -1), (0.38, 1)):
        side_fins(m, r, -0.22, 0.3, 0.05, 1.15, zf, out)
    m.box((-0.312, -0.38, -0.3), (-0.3, 0.12, 0.3), r['cover'], faces='xyYzZ')
    for zc in (-0.18, 0.0, 0.18):
        m.box((-0.33, -0.36, zc - 0.035), (-0.312, -0.29, zc + 0.035), r['gland'], faces='xyYzZ')
    front_panel(m, lamps, r, s, -0.3, isolator_at=(0.45, 0.22))
    port_tab(m, r, 'front', 'loads', 0.3)
    port_tab(m, r, 'back', 'grid', 0.38)
    port_tab(m, r, 'left', 'solar', 0.4)
    port_tab(m, r, 'right', 'battery', 0.4)


def wall(m, lamps, r, s):
    # The mounting bracket on the wall, the unit on it, heatsinks on its sides, an isolator on the right side.
    m.box((0.46, 0.05, -0.3), (0.5, 1.3, 0.3), r['bracket'], faces='xyYzZ')
    m.box((0.21, 0.0, -0.36), (0.46, 1.35, 0.36), r['body'], faces='xyYzZ', rects={'x': r['bodylight']})
    m.box((0.205, 1.2, -0.365), (0.46, 1.26, 0.365), r['band'], faces='xzZ')
    m.box((0.204, 1.07, -0.14), (0.21, 1.15, 0.14), r['badge'], faces='x')
    for zf, out in ((-0.36, -1), (0.36, 1)):
        side_fins(m, r, 0.24, 0.44, 0.1, 1.15, zf, out, count=3)
    m.box((0.202, 0.0, -0.3), (0.21, 0.36, 0.3), r['cover'], faces='xyYzZ')
    for zc in (-0.15, 0.15):
        m.box((0.185, 0.04, zc - 0.03), (0.202, 0.1, zc + 0.03), r['gland'], faces='xyYzZ')
    front_panel(m, lamps, r, s, 0.21)
    m.box((0.3, 0.42, 0.39), (0.4, 0.56, 0.4), r['isolator'], faces='Z')
    m.box((0.33, 0.47, 0.4), (0.37, 0.51, 0.42), r['knob'], faces='xXyYZ')
    # The battery conduit down the wall and out to the front at the floor; the other ports, as before.
    m.box((0.3, -0.5, -0.05), (0.4, 0.0, 0.05), r['conduit'])
    m.box((-0.5, -0.5, -0.06), (0.3, -0.4, 0.06), r['port_battery'])
    m.box((0.3, 1.35, -0.06), (0.44, 1.5, 0.06), r['port_grid'])
    m.box((0.3, 0.95, -0.5), (0.44, 1.09, -0.36), r['port_solar'])
    m.box((0.3, 0.95, 0.36), (0.44, 1.09, 0.5), r['port_loads'])


def central(m, lamps, r, s):
    # A plinth, the cabinet, double doors with handles, louvres low on the doors and down the sides, fans on the roof.
    m.box((-0.46, -0.5, -0.46), (1.46, -0.42, 0.46), r['plinth'])
    m.box((-0.45, -0.42, -0.45), (1.45, 1.3, 0.45), r['body'], faces='xXyYzZ', rects={'x': r['bodylight']})
    m.box((-0.455, 1.18, -0.455), (1.455, 1.24, 0.455), r['band'], faces='xXzZ')
    m.box((-0.456, 1.08, 0.12), (-0.45, 1.16, 0.38), r['badge'], faces='x')
    m.box((-0.452, -0.4, -0.004), (-0.45, 1.16, 0.004), r['handle'], faces='x')
    for zc in (-0.06, 0.06):
        m.box((-0.475, 0.35, zc - 0.012), (-0.45, 0.6, zc + 0.012), r['handle'], faces='xyYzZ')
    for z0, z1 in ((-0.4, -0.08), (0.08, 0.4)):
        m.box((-0.452, -0.3, z0), (-0.45, 0.2, z1), r['louvres'], faces='x')
    for zf, f in ((-0.452, 'z'), (0.452, 'Z')):
        z0, z1 = sorted((zf, zf + (0.002 if f == 'Z' else -0.002)))
        for xc in (0.1, 0.9):
            m.box((xc - 0.3, -0.2, z0), (xc + 0.3, 0.9, z1), r['louvres'], faces=f)
    for xc in (0.1, 0.9):
        m.fan_up((xc, 0.0), 0.22, 1.3, 1.36, r['fanring'], r['fangrille'])
    front_panel(m, lamps, r, s, -0.45)
    port_tab(m, r, 'front', 'grid', 0.45)
    port_tab(m, r, 'left', 'solar', 0.45)
    port_tab(m, r, 'right', 'solar', 0.45)


BUILDERS = {'hybrid': hybrid, 'wall': wall, 'central': central}


def make_parts(collection, mat, r, kind):
    s = SCREENS[kind]
    m = Part('main')
    lamps = {'lampgrid': Part('lampgrid'), 'lampisland': Part('lampisland')}
    BUILDERS[kind](m, lamps, r, s)
    m.finish(collection, mat)
    for p in lamps.values():
        p.finish(collection, mat)
    sc = Part('screen')
    sc.box((s['x'], s['y0'], s['z0']), (s['x'] + 0.001, s['y1'], s['z1']), r['screenface'], faces='x')
    sc.finish(collection, mat)


def write_txt(path, kind):
    s = SCREENS[kind]
    lines = ['# The inverter\'s screen, for code to draw on: the face at x (facing -x), y and z its extent.',
             'o screen'] + ['f screen%s %.4f' % (k, s[v]) for k, v in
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


def build(out_dir=MODEL_ROOT, scene_name='ELN Inverters'):
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    demo = fresh_collection(scene, 'inverters_demo')
    out = {}
    offset = 0.0
    for folder, (kind, body, band, badge) in VARIANTS.items():
        canvas, r = paint(body, band, badge)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = canvas.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        write_txt(os.path.join(out_dir, folder, folder + '.txt'), kind)
        mat = material('inverter_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        make_parts(col, mat, r, kind)
        col.hide_viewport = True
        for o in col.objects:
            # Upright copies to look at, side by side: the mod's y (Blender Y) turned to Blender's Z.
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.rotation_euler = (math.radians(90), 0, 0)
            d.location = (offset, 0, 0.5)
        offset += 1.4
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
