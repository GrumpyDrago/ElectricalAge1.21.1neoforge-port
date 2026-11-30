"""Builds the energy exporter's model in Blender: an OBJ block model (NeoForge's OBJ loader), round, not boxes.

The energy exporter takes the mod's power on one face, its front (towards whoever placed it), and gives FE out of the
face opposite, its back, to the machine there. Every style here runs along that axis, from the input on the north
face (z 0, copper) to the output on the south face (z 1, a lit FE port).

Each part is an object with one of six materials, flat colours from a small palette texture; the glow material is lit
(its ambient colour, with the loader's emissive_ambient), so it glows in the dark. Shapes are made in Minecraft's
block frame (x east, y up, z south, the block from 0 to 1), facing north; the block state turns the model to its
facing. In Blender X = x, Y = -z, Z = y.

There are two sets: the classic one, free standing along the axis, and the modern one, soft rounded forms standing on
a base (which only fit a block that faces sideways).

In Blender, from the root of the repository:

    gallery()          # the classic set side by side, numbered (scene 'ELN Energy Exporter')
    gallery('modern')  # the modern set, on bases (scene 'ELN Energy Exporter Modern')
    build(key)         # one style at the origin
    export(key)        # that style to src/main/resources/assets/eln/models/block/energy_exporter.obj and .mtl

The block's model JSON (written by the data generator, ElnDataGenerator) points the OBJ loader at it.
"""
import math
import os
import re
import struct
import zlib

import bmesh
import bpy
from mathutils import Euler, Matrix

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
ASSETS = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln'))
OBJ = os.path.join(ASSETS, 'models', 'block', 'energy_exporter.obj')
PALETTE = os.path.join(ASSETS, 'textures', 'block', 'energy_exporter_palette.png')
LF = chr(10)
SCENE = 'ELN Energy Exporter'

# Material: colour, its place on the palette (4 x 4 pixel swatches), lit.
MATERIALS = {
    'hull': ((62, 68, 80), (0, 0), False),
    'coil': ((200, 118, 58), (1, 0), False),
    'glow': ((90, 235, 255), (2, 0), True),
    'dark': ((30, 34, 40), (3, 0), False),
    'lug': ((222, 142, 74), (0, 1), False),
    'white': ((228, 230, 222), (1, 1), False),
    # The industrial set's.
    'wood': ((150, 108, 62), (2, 1), False),
    'plank': ((98, 68, 40), (3, 1), False),
    'iron': ((142, 146, 150), (0, 2), False),
    'brass': ((204, 168, 72), (1, 2), False),
    'brick': ((152, 72, 52), (2, 2), False),
    'amber': ((255, 176, 64), (3, 2), True),
    'stone': ((120, 118, 112), (0, 3), False),
    'soot': ((44, 40, 38), (1, 3), False),
}

# Minecraft's frame to Blender's.
MC = Matrix(((1, 0, 0, 0), (0, 0, -1, 0), (0, 1, 0, 0), (0, 0, 0, 1)))


# ---------------------------------------------------------------- the palette and materials

def write_palette(path=PALETTE):
    px = [[(0, 0, 0, 255)] * 16 for _ in range(16)]
    for colour, (sx, sy), _ in MATERIALS.values():
        for y in range(sy * 4, sy * 4 + 4):
            for x in range(sx * 4, sx * 4 + 4):
                px[y][x] = tuple(colour) + (255,)
    raw = b''.join(b'\x00' + bytes(c for p in row for c in p) for row in px)

    def chunk(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0)) +
                           chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))
    return path


def materials():
    img = bpy.data.images.load(PALETTE, check_existing=True)
    img.reload()
    out = {}
    for name, (_, _, lit) in MATERIALS.items():
        mat = bpy.data.materials.get('ee_' + name) or bpy.data.materials.new('ee_' + name)
        mat.use_nodes = True
        nt = mat.node_tree
        nt.nodes.clear()
        o = nt.nodes.new('ShaderNodeOutputMaterial')
        bsdf = nt.nodes.new('ShaderNodeBsdfPrincipled')
        bsdf.inputs['Roughness'].default_value = 0.45 if name in ('hull', 'dark', 'white') else 0.3
        bsdf.inputs['Metallic'].default_value = 0.6 if name in ('coil', 'lug', 'hull') else 0.0
        tex = nt.nodes.new('ShaderNodeTexImage')
        tex.image = img
        tex.interpolation = 'Closest'
        nt.links.new(tex.outputs['Color'], bsdf.inputs['Base Color'])
        if lit:
            nt.links.new(tex.outputs['Color'], bsdf.inputs['Emission Color'])
            bsdf.inputs['Emission Strength'].default_value = 1.5
        nt.links.new(bsdf.outputs['BSDF'], o.inputs['Surface'])
        out[name] = mat
    return out


# ---------------------------------------------------------------- shapes, in Minecraft's frame, along z

class Maker:
    """Makes the parts of one style into [col], each with a material of [mats]."""

    def __init__(self, col, mats):
        self.col, self.mats = col, mats

    def finish(self, bm, name, mat, matrix, smooth=True):
        bmesh.ops.transform(bm, matrix=MC @ matrix, verts=bm.verts)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        sx, sy = MATERIALS[mat][1]
        uv = bm.loops.layers.uv.verify()
        for f in bm.faces:
            for loop in f.loops:
                loop[uv].uv = ((sx * 4 + 2) / 16, 1 - (sy * 4 + 2) / 16)
        mesh = bpy.data.meshes.new('ee_' + name)
        bm.to_mesh(mesh)
        bm.free()
        # Smooth where its faces meet at a shallow angle (round parts), sharp where they turn a corner.
        if smooth:
            mesh.shade_smooth()
            mesh.set_sharp_from_angle(angle=math.radians(40))
        else:
            mesh.shade_flat()
        mesh.materials.append(self.mats[mat])
        obj = bpy.data.objects.new(name, mesh)
        self.col.objects.link(obj)
        return obj

    def cyl(self, name, mat, r1, r2, z0, z1, seg=24, cx=0.5, cy=0.5, spin=0.0, up=False, side=False, smooth=None):
        """
        A cylinder or cone along z from [z0] (radius [r1]) to [z1] (radius [r2]); [up], along y instead, [z0] and [z1]
        then heights, [cx] and [cy] its x and z; [side], along x, [z0] and [z1] then x, [cx] and [cy] its y and z.
        """
        bm = bmesh.new()
        bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=seg, radius1=r1, radius2=r2, depth=z1 - z0)
        smooth = seg > 8 if smooth is None else smooth
        m = (z0 + z1) / 2
        if up:
            turn = Matrix.Translation((cx, m, cy)) @ Matrix.Rotation(-math.pi / 2, 4, 'X')
        elif side:
            turn = Matrix.Translation((m, cx, cy)) @ Matrix.Rotation(math.pi / 2, 4, 'Y')
        else:
            turn = Matrix.Translation((cx, cy, m))
        return self.finish(bm, name, mat, turn @ Matrix.Rotation(spin, 4, 'Z'), smooth=smooth)

    def px(self, name, mat, x0, y0, z0, x1, y1, z1):
        """A box from one corner to the other, in pixels (a sixteenth of the block)."""
        return self.box(name, mat, ((x1 - x0) / 16, (y1 - y0) / 16, (z1 - z0) / 16),
                        ((x0 + x1) / 32, (y0 + y1) / 32, (z0 + z1) / 32))

    def tube(self, name, mat, r_out, r_in, z0, z1, seg=32, cx=0.5, cy=0.5):
        """A hollow tube along z."""
        bm = bmesh.new()
        ring = []
        for r, z in ((r_out, z0), (r_out, z1), (r_in, z1), (r_in, z0)):
            ring.append([bm.verts.new((r * math.cos(2 * math.pi * i / seg), r * math.sin(2 * math.pi * i / seg), z))
                         for i in range(seg)])
        for k in range(4):
            a, b = ring[k], ring[(k + 1) % 4]
            for i in range(seg):
                j = (i + 1) % seg
                bm.faces.new((a[i], a[j], b[j], b[i]))
        return self.finish(bm, name, mat, Matrix.Translation((cx, cy, 0)))

    def tor(self, name, mat, big, small, z, seg=32, rings=8, cx=0.5, cy=0.5, rot=None):
        """A torus round the z axis at [z]; [rot], a matrix, turns it about its middle first."""
        bm = bmesh.new()
        rows = []
        for i in range(seg):
            a = 2 * math.pi * i / seg
            row = []
            for j in range(rings):
                b = 2 * math.pi * j / rings
                r = big + small * math.cos(b)
                row.append(bm.verts.new((r * math.cos(a), r * math.sin(a), small * math.sin(b))))
            rows.append(row)
        for i in range(seg):
            for j in range(rings):
                bm.faces.new((rows[i][j], rows[(i + 1) % seg][j], rows[(i + 1) % seg][(j + 1) % rings],
                              rows[i][(j + 1) % rings]))
        return self.finish(bm, name, mat, Matrix.Translation((cx, cy, z)) @ (rot or Matrix.Identity(4)))

    def sph(self, name, mat, r, at, scale=(1, 1, 1), seg=20, rings=10):
        bm = bmesh.new()
        bmesh.ops.create_uvsphere(bm, u_segments=seg, v_segments=rings, radius=r)
        bmesh.ops.scale(bm, vec=scale, verts=bm.verts)
        return self.finish(bm, name, mat, Matrix.Translation(at))

    def box(self, name, mat, size, at, spin=0.0, pitch=0.0):
        """A box of [size] (x, y, z) at [at], turned [pitch] about its own x, then [spin] about z."""
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=size, verts=bm.verts)
        return self.finish(bm, name, mat, Matrix.Translation(at) @ Matrix.Rotation(spin, 4, 'Z') @
                           Matrix.Rotation(pitch, 4, 'X'), smooth=False)

    def rbox(self, name, mat, size, at, r=0.04, seg=3):
        """A box of [size] (x, y, z) at [at], its edges rounded to [r]."""
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.scale(bm, vec=size, verts=bm.verts)
        r = min(r, min(size) * 0.49)
        if r > 0:
            bmesh.ops.bevel(bm, geom=list(bm.verts) + list(bm.edges), offset=r, offset_type='OFFSET', segments=seg,
                            profile=0.5, affect='EDGES', clamp_overlap=True)
        return self.finish(bm, name, mat, Matrix.Translation(at))

    def helix(self, name, mat, big, small, z0, z1, turns, per_turn=24, rings=6, up=False, cx=0.5, cy=0.5):
        """A wire wound round the z axis from [z0] to [z1]; [up], round the y axis, at x [cx] and z [cy]."""
        bm = bmesh.new()
        n = int(turns * per_turn) + 1
        rows = []
        for i in range(n):
            t = i / (n - 1)
            a = 2 * math.pi * turns * t
            z = z0 + (z1 - z0) * t
            row = []
            for j in range(rings):
                b = 2 * math.pi * j / rings
                r = big + small * math.cos(b)
                row.append(bm.verts.new((r * math.cos(a), r * math.sin(a), z + small * math.sin(b))))
            rows.append(row)
        for i in range(n - 1):
            for j in range(rings):
                bm.faces.new((rows[i][j], rows[i + 1][j], rows[i + 1][(j + 1) % rings], rows[i][(j + 1) % rings]))
        bm.faces.new(rows[0][::-1])
        bm.faces.new(rows[-1])
        if up:
            return self.finish(bm, name, mat, Matrix.Translation((cx, 0, cy)) @ Matrix.Rotation(-math.pi / 2, 4, 'X'))
        return self.finish(bm, name, mat, Matrix.Translation((cx, cy, 0)))

    def arc(self, name, mat, big, small, centre, a0, a1, seg=24, rings=10):
        """
        A round bar bent along an arc in the y-z plane round [centre], from angle [a0] to [a1] (0 to the south, pi/2
        up), its ends capped.
        """
        bm = bmesh.new()
        cx, cy, cz = centre
        rows = []
        for i in range(seg + 1):
            t = a0 + (a1 - a0) * i / seg
            ry, rz = math.sin(t), math.cos(t)
            row = []
            for j in range(rings):
                b = 2 * math.pi * j / rings
                d = big + small * math.cos(b)
                row.append(bm.verts.new((cx + small * math.sin(b), cy + d * ry, cz + d * rz)))
            rows.append(row)
        for i in range(seg):
            for j in range(rings):
                bm.faces.new((rows[i][j], rows[i + 1][j], rows[i + 1][(j + 1) % rings], rows[i][(j + 1) % rings]))
        bm.faces.new(rows[0][::-1])
        bm.faces.new(rows[-1])
        return self.finish(bm, name, mat, Matrix.Identity(4))

    # The ends the styles share.

    def input_flange(self, r=0.36, depth=0.05, seg=32):
        """The input on the north face: a copper flange, a terminal boss in its middle."""
        self.cyl('input flange', 'lug', r, r, 0.0, depth, seg)
        self.cyl('input terminal', 'coil', 0.1, 0.1, -0.0, 0.012, 20)

    def output_flange(self, r=0.36, depth=0.05, seg=32, port=0.2):
        """The output on the south face: a dark flange, a lit ring round its port."""
        self.cyl('output flange', 'hull', r, r, 1 - depth, 1.0, seg)
        self.tor('output light', 'glow', port, 0.022, 0.995, 32, 8)
        self.cyl('output port', 'dark', port - 0.04, port - 0.04, 0.988, 1.0, 24)

    def ports(self, h, w=0.34, t=0.05, r=0.05):
        """
        Square ports with rounded corners at height [h]: a copper plate on the north face (the input) with a terminal,
        a dark plate on the south face (the output) with a lit ring round its port.
        """
        self.rbox('input plate', 'lug', (w, w, t), (0.5, h, t / 2), r)
        self.cyl('input terminal', 'coil', 0.07, 0.07, -0.0, 0.01, 20, cy=h)
        self.rbox('output plate', 'hull', (w, w, t), (0.5, h, 1 - t / 2), r)
        self.tor('output light', 'glow', w * 0.36, 0.018, 0.996, 28, 8, cy=h)
        self.cyl('output port', 'dark', w * 0.26, w * 0.26, 0.99, 1.002, 24, cy=h)


# ---------------------------------------------------------------- the classic set

def capsule(k):
    """1 Inline capsule: a shell in three sections, cooling fins, the glowing core between them, chevrons."""
    k.input_flange()
    k.cyl('input neck', 'hull', 0.3, 0.26, 0.05, 0.14, 32)
    k.cyl('core', 'glow', 0.2, 0.2, 0.14, 0.86)
    for z0, z1 in ((0.14, 0.31), (0.37, 0.63), (0.69, 0.86)):
        k.cyl('shell', 'hull', 0.27, 0.27, z0, z1, 32)
    for z in (0.18, 0.225, 0.27, 0.73, 0.775, 0.82):
        k.cyl('fin', 'dark', 0.33, 0.33, z - 0.008, z + 0.008, 32)
    for z in (0.34, 0.66):
        k.tor('energy ring', 'glow', 0.24, 0.02, z)
    for i in range(4):
        a = math.pi / 4 + i * math.pi / 2
        for z in (0.45, 0.53):
            for s in (-1, 1):
                k.box('chevron', 'glow', (0.05, 0.012, 0.016), (0.5 + 0.275 * math.cos(a) - s * 0.018 * math.sin(a),
                      0.5 + 0.275 * math.sin(a) + s * 0.018 * math.cos(a), z), spin=a + math.pi / 2 + s * 0.6)
    k.cyl('output neck', 'hull', 0.26, 0.3, 0.86, 0.95, 32)
    k.output_flange()


def gyro(k):
    """2 Gyro core: a glowing orb held in three crossed rings on an axle between two plates."""
    k.input_flange(0.32)
    k.cyl('axle', 'coil', 0.045, 0.045, 0.05, 0.95, 16)
    k.sph('orb', 'glow', 0.15, (0.5, 0.5, 0.5))
    k.tor('ring', 'hull', 0.29, 0.022, 0.5, 40, 8)
    k.tor('ring', 'white', 0.29, 0.018, 0.5, 40, 8, rot=Matrix.Rotation(math.pi / 2, 4, 'X'))
    k.tor('ring', 'white', 0.29, 0.018, 0.5, 40, 8, rot=Matrix.Rotation(math.pi / 2, 4, 'Y'))
    for z in (0.05, 0.95):
        k.cyl('collar', 'hull', 0.09, 0.09, z - 0.04 if z > 0.5 else z, z if z > 0.5 else z + 0.04, 16)
    k.output_flange(0.32)


def hexcell(k):
    """3 Hex cell: a six sided body, lit seams round it, hexagonal end caps."""
    spin = math.pi / 6
    k.cyl('input cap', 'lug', 0.4, 0.4, 0.0, 0.07, 6, spin=spin)
    k.cyl('input terminal', 'coil', 0.1, 0.1, 0.0, 0.012, 6, spin=spin)
    k.cyl('body', 'hull', 0.33, 0.33, 0.07, 0.93, 6, spin=spin)
    for z in (0.28, 0.5, 0.72):
        k.cyl('seam', 'glow', 0.345, 0.345, z - 0.015, z + 0.015, 6, spin=spin)
    for z in (0.12, 0.88):
        k.cyl('band', 'dark', 0.36, 0.36, z - 0.03, z + 0.03, 6, spin=spin)
    k.cyl('output cap', 'hull', 0.4, 0.4, 0.93, 1.0, 6, spin=spin)
    k.cyl('output light', 'glow', 0.2, 0.2, 0.99, 1.002, 6, spin=spin)
    k.cyl('output port', 'dark', 0.15, 0.15, 0.992, 1.004, 6, spin=spin)


def funnel(k):
    """4 Funnel: a wide copper mouth narrowing, ribbed, to a glowing nozzle on the output."""
    k.input_flange(0.42, 0.04)
    k.cyl('horn', 'hull', 0.4, 0.13, 0.04, 0.78, 32)
    for z, r in ((0.16, 0.36), (0.3, 0.31), (0.44, 0.26), (0.58, 0.21)):
        k.tor('rib', 'glow' if z == 0.44 else 'dark', r + 0.005, 0.016, z)
    k.cyl('nozzle', 'glow', 0.12, 0.12, 0.78, 0.9, 20)
    k.cyl('nozzle collar', 'dark', 0.15, 0.15, 0.76, 0.8, 24)
    k.output_flange(0.24, 0.1, 24, port=0.14)


def twin(k):
    """5 Twin conduit: two tubes between the flanges, clamps round them, a lit bar between them."""
    k.input_flange()
    for dx in (-0.16, 0.16):
        k.cyl('tube', 'hull', 0.1, 0.1, 0.05, 0.95, 20, cx=0.5 + dx)
        for z in (0.3, 0.7):
            k.tor('tube light', 'glow', 0.1, 0.014, z, 24, 6, cx=0.5 + dx)
    for z in (0.18, 0.5, 0.82):
        k.box('clamp', 'dark', (0.56, 0.1, 0.05), (0.5, 0.5, z))
    k.box('bar', 'glow', (0.06, 0.05, 0.6), (0.5, 0.5, 0.5))
    k.output_flange()


def coil(k):
    """6 Coil: copper wire wound round a glowing rod, spacer discs at its ends."""
    k.input_flange(0.34)
    k.cyl('rod', 'glow', 0.07, 0.07, 0.05, 0.95, 16)
    k.helix('winding', 'coil', 0.2, 0.032, 0.16, 0.84, 6.5)
    for z in (0.1, 0.9):
        k.cyl('spacer', 'dark', 0.27, 0.27, z - 0.03, z + 0.03, 32)
    for i in range(3):
        a = i * 2 * math.pi / 3
        k.cyl('tie rod', 'white', 0.02, 0.02, 0.07, 0.93, 8, cx=0.5 + 0.28 * math.cos(a), cy=0.5 + 0.28 * math.sin(a))
    k.output_flange(0.34)


def lantern(k):
    """7 Lantern: a glowing egg in a cage of rings, a capped base at each end."""
    k.input_flange(0.3)
    k.cyl('input base', 'hull', 0.25, 0.18, 0.05, 0.16, 28)
    k.sph('egg', 'glow', 0.17, (0.5, 0.5, 0.5), scale=(1, 1, 1.75))
    for z in (0.24, 0.37, 0.5, 0.63, 0.76):
        r = 0.2 * math.sqrt(max(0.0, 1 - ((z - 0.5) / 0.33) ** 2)) + 0.03
        k.tor('cage ring', 'hull', r, 0.014, z, 32, 6)
    for i in range(6):
        a = i * math.pi / 3
        k.box('cage bar', 'hull', (0.02, 0.02, 0.62), (0.5 + 0.22 * math.cos(a), 0.5 + 0.22 * math.sin(a), 0.5), spin=a)
    k.cyl('output base', 'hull', 0.18, 0.25, 0.84, 0.95, 28)
    k.output_flange(0.3)


def hourglass(k):
    """8 Hourglass: a stack of heat sink discs, narrowest at a glowing waist."""
    k.input_flange()
    k.cyl('spine', 'dark', 0.12, 0.12, 0.05, 0.95, 20)
    n = 13
    for i in range(n):
        z = 0.09 + 0.82 * i / (n - 1)
        if abs(z - 0.5) < 0.05:
            continue
        r = 0.16 + 0.17 * abs(z - 0.5) / 0.41
        k.cyl('disc', 'hull' if i % 2 else 'white', r, r, z - 0.012, z + 0.012, 32)
    k.tor('waist light', 'glow', 0.14, 0.03, 0.5, 32, 8)
    k.output_flange()


def ring(k):
    """9 Ring reactor: a hub through the block, a big glowing ring round it on spokes."""
    k.input_flange(0.3)
    k.cyl('hub', 'hull', 0.12, 0.12, 0.05, 0.95, 24)
    k.cyl('hub band', 'coil', 0.14, 0.14, 0.44, 0.56, 24)
    k.tor('ring', 'glow', 0.35, 0.04, 0.5, 48, 10)
    for i in range(4):
        a = math.pi / 4 + i * math.pi / 2
        k.box('spoke', 'hull', (0.22, 0.04, 0.05), (0.5 + 0.24 * math.cos(a), 0.5 + 0.24 * math.sin(a), 0.5), spin=a)
        k.box('clamp', 'dark', (0.05, 0.11, 0.11), (0.5 + 0.35 * math.cos(a), 0.5 + 0.35 * math.sin(a), 0.5), spin=a)
    k.output_flange(0.3)


def crystal(k):
    """10 Crystal: a glowing six sided crystal held between two sets of prongs."""
    k.input_flange(0.32)
    k.cyl('crystal', 'glow', 0.0, 0.17, 0.2, 0.5, 6)
    k.cyl('crystal', 'glow', 0.17, 0.0, 0.5, 0.8, 6)
    for z0, z1, zp in ((0.05, 0.12, 0.12), (0.88, 0.95, 0.88)):
        k.cyl('mount', 'hull', 0.2, 0.2, z0, z1, 24)
        for i in range(3):
            a = i * 2 * math.pi / 3 + (0 if zp < 0.5 else math.pi / 3)
            zm = 0.25 if zp < 0.5 else 0.75
            k.cyl('prong', 'white', 0.025, 0.025, min(zp, zm), max(zp, zm), 8,
                  cx=0.5 + 0.16 * math.cos(a), cy=0.5 + 0.16 * math.sin(a))
            k.sph('prong tip', 'coil', 0.035, (0.5 + 0.16 * math.cos(a), 0.5 + 0.16 * math.sin(a), zm), seg=10, rings=6)
    k.output_flange(0.32)


def cell(k):
    """11 Cell: a big round battery cell, a plus terminal on the input, a lit charge gauge down its side."""
    k.cyl('cap', 'lug', 0.36, 0.36, 0.0, 0.06, 32)
    k.cyl('plus terminal', 'coil', 0.13, 0.13, -0.0, 0.015, 24)
    k.cyl('body', 'hull', 0.33, 0.33, 0.06, 0.94, 32)
    k.cyl('wrap', 'white', 0.335, 0.335, 0.1, 0.2, 32)
    for i in range(4):
        a = i * math.pi / 2
        for j in range(4):
            z = 0.32 + j * 0.13
            k.box('gauge', 'glow', (0.012, 0.14, 0.09), (0.5 + 0.335 * math.cos(a), 0.5 + 0.335 * math.sin(a), z), spin=a)
    k.output_flange(0.36, 0.06)


def turbine(k):
    """12 Turbine: a shrouded fan on a copper hub, a glowing nose in its middle."""
    k.input_flange()
    k.cyl('hub', 'coil', 0.09, 0.09, 0.05, 0.95, 20)
    k.tube('shroud', 'hull', 0.4, 0.36, 0.25, 0.75, 40)
    k.tor('shroud lip', 'dark', 0.38, 0.022, 0.25, 40, 6)
    k.tor('shroud lip', 'dark', 0.38, 0.022, 0.75, 40, 6)
    for i in range(8):
        a = i * math.pi / 4
        k.box('blade', 'white', (0.26, 0.02, 0.14), (0.5 + 0.22 * math.cos(a), 0.5 + 0.22 * math.sin(a), 0.5),
              spin=a, pitch=0.6)
    k.sph('nose', 'glow', 0.11, (0.5, 0.5, 0.5), scale=(1, 1, 1.4))
    for z in (0.12, 0.88):
        k.cyl('strut ring', 'hull', 0.2, 0.2, z - 0.02, z + 0.02, 24)
    k.output_flange()


def orb(k):
    """13 Split sphere: a sphere parted by a glowing seam, short necks to the flanges."""
    k.cyl('input neck', 'lug', 0.22, 0.22, 0.0, 0.16, 28)
    k.cyl('input terminal', 'coil', 0.1, 0.1, -0.0, 0.012, 20)
    k.sph('sphere', 'hull', 0.35, (0.5, 0.5, 0.5), seg=32, rings=16)
    k.tor('seam', 'glow', 0.345, 0.024, 0.5, 48, 8)
    for z in (0.3, 0.7):
        r = math.sqrt(0.35 ** 2 - (z - 0.5) ** 2)
        k.tor('band', 'dark', r, 0.014, z, 40, 6)
    k.cyl('output neck', 'hull', 0.22, 0.22, 0.84, 1.0, 28)
    k.tor('output light', 'glow', 0.14, 0.02, 0.995, 32, 8)
    k.cyl('output port', 'dark', 0.1, 0.1, 0.988, 1.0, 20)


def arcgap(k):
    """14 Arc gap: two copper electrodes almost meeting, a glowing spark between, white posts round them."""
    k.input_flange(0.36)
    k.cyl('electrode', 'coil', 0.2, 0.05, 0.05, 0.42, 28)
    k.cyl('electrode', 'hull', 0.05, 0.2, 0.58, 0.95, 28)
    k.sph('spark', 'glow', 0.08, (0.5, 0.5, 0.5), scale=(1, 1, 1.3))
    k.tor('spark halo', 'glow', 0.13, 0.01, 0.5, 32, 6)
    for i in range(4):
        a = math.pi / 4 + i * math.pi / 2
        x, y = 0.5 + 0.3 * math.cos(a), 0.5 + 0.3 * math.sin(a)
        k.cyl('post', 'white', 0.03, 0.03, 0.05, 0.95, 12, cx=x, cy=y)
        for z in (0.3, 0.5, 0.7):
            k.cyl('shed', 'white', 0.055, 0.055, z - 0.012, z + 0.012, 14, cx=x, cy=y)
    k.output_flange(0.36)


def bank(k):
    """15 Cell bank: six capacitors in a ring round a glowing column, end plates holding them."""
    k.input_flange(0.4, 0.05, 6)
    k.cyl('column', 'glow', 0.09, 0.09, 0.05, 0.95, 16)
    for i in range(6):
        a = i * math.pi / 3
        x, y = 0.5 + 0.25 * math.cos(a), 0.5 + 0.25 * math.sin(a)
        k.cyl('capacitor', 'hull', 0.08, 0.08, 0.1, 0.9, 16, cx=x, cy=y)
        k.cyl('capacitor band', 'white', 0.085, 0.085, 0.16, 0.24, 16, cx=x, cy=y)
        k.cyl('capacitor cap', 'coil', 0.06, 0.06, 0.9, 0.92, 16, cx=x, cy=y)
    for z in (0.08, 0.92):
        k.cyl('plate', 'dark', 0.36, 0.36, z - 0.025, z + 0.025, 6)
    k.output_flange(0.4, 0.05, 6)


STYLES = {f.__name__: f for f in (capsule, gyro, hexcell, funnel, twin, coil, lantern, hourglass, ring, crystal, cell,
                                  turbine, orb, arcgap, bank)}


# ---------------------------------------------------------------- the modern set: on a base, soft rounded forms

def pod(k):
    """1 Pod: a soft white pod on a slim stem and foot, a light strip along its top."""
    k.rbox('foot', 'dark', (0.36, 0.04, 0.56), (0.5, 0.02, 0.5), 0.02)
    k.rbox('stem', 'hull', (0.1, 0.16, 0.3), (0.5, 0.12, 0.5), 0.04)
    k.rbox('body', 'white', (0.6, 0.34, 0.78), (0.5, 0.45, 0.5), 0.15, 5)
    k.rbox('light strip', 'glow', (0.05, 0.012, 0.56), (0.5, 0.621, 0.5), 0.005)
    k.rbox('seam', 'hull', (0.606, 0.02, 0.784), (0.5, 0.36, 0.5), 0.01)
    k.ports(0.45, 0.28)


def arch(k):
    """2 Arch: a white arch over the block from the input to the output, a line of light along its back, on two pads."""
    k.arc('arch', 'white', 0.3, 0.075, (0.5, 0.16, 0.5), 0.0, math.pi, 32, 14)
    k.arc('arch light', 'glow', 0.375, 0.012, (0.5, 0.16, 0.5), 0.3, math.pi - 0.3, 32, 6)
    for z in (0.2, 0.8):
        k.rbox('pad', 'dark', (0.24, 0.05, 0.16), (0.5, 0.025, z), 0.02)
        k.cyl('neck', 'hull', 0.075, 0.075, 0.0 if z < 0.5 else 0.8, 0.2 if z < 0.5 else 1.0, 20, cy=0.16)
    k.ports(0.16, 0.26, r=0.06)


def monolith(k):
    """3 Monolith: a graphite pillar on a plinth, lines of light down its sides and round its crown."""
    k.rbox('plinth', 'dark', (0.62, 0.05, 0.62), (0.5, 0.025, 0.5), 0.03)
    k.rbox('pillar', 'hull', (0.36, 0.86, 0.44), (0.5, 0.48, 0.5), 0.1, 4)
    for x in (0.5 - 0.181, 0.5 + 0.181):
        k.rbox('side light', 'glow', (0.01, 0.6, 0.03), (x, 0.42, 0.5), 0.004)
    k.rbox('crown', 'glow', (0.3, 0.02, 0.38), (0.5, 0.86, 0.5), 0.05)
    k.rbox('crown cap', 'hull', (0.33, 0.04, 0.41), (0.5, 0.89, 0.5), 0.02)
    for z0, z1 in ((0.04, 0.28), (0.72, 0.96)):
        k.rbox('neck', 'dark', (0.2, 0.2, z1 - z0), (0.5, 0.45, (z0 + z1) / 2), 0.05)
    k.ports(0.45, 0.3)


def console(k):
    """4 Console: a low rounded slab on four feet, a glowing panel set in its top."""
    for x in (0.2, 0.8):
        for z in (0.2, 0.8):
            k.cyl('foot', 'dark', 0.045, 0.04, 0.0, 0.05, 16, cx=x, cy=z, up=True)
    k.rbox('slab', 'white', (0.82, 0.2, 0.8), (0.5, 0.15, 0.5), 0.08, 4)
    k.rbox('panel', 'glow', (0.56, 0.01, 0.5), (0.5, 0.25, 0.5), 0.06)
    k.rbox('panel frame', 'hull', (0.62, 0.006, 0.56), (0.5, 0.248, 0.5), 0.07)
    k.ports(0.15, 0.22, 0.05, 0.04)


def globe(k):
    """5 Globe: a white sphere on a cone stand, a ring of light round it facing the way the energy goes."""
    k.cyl('base', 'dark', 0.24, 0.22, 0.0, 0.04, 32, up=True)
    k.cyl('stand', 'hull', 0.09, 0.05, 0.04, 0.26, 20, up=True)
    k.sph('sphere', 'white', 0.3, (0.5, 0.54, 0.5), seg=32, rings=16)
    k.tor('ring', 'glow', 0.3, 0.018, 0.5, 48, 8, cy=0.54)
    k.tor('visor', 'hull', 0.25, 0.02, 0.3, 40, 6, cy=0.54)
    k.tor('visor', 'hull', 0.25, 0.02, 0.7, 40, 6, cy=0.54)
    for z0, z1 in ((0.04, 0.24), (0.76, 0.96)):
        k.cyl('neck', 'hull', 0.09, 0.09, z0, z1, 20, cy=0.54)
    k.ports(0.54, 0.26, r=0.06)


def heatsink(k):
    """6 Heat sink: a white body crowned with thin graphite fins, a light under them, on a plinth."""
    k.rbox('plinth', 'dark', (0.6, 0.05, 0.74), (0.5, 0.025, 0.5), 0.03)
    k.rbox('body', 'white', (0.5, 0.42, 0.66), (0.5, 0.26, 0.5), 0.07, 4)
    k.rbox('light', 'glow', (0.46, 0.016, 0.62), (0.5, 0.476, 0.5), 0.02)
    for i in range(11):
        z = 0.22 + 0.56 * i / 10
        k.rbox('fin', 'hull', (0.44, 0.26, 0.022), (0.5, 0.61, z), 0.008, 2)
    k.ports(0.27, 0.28)


def halo(k):
    """7 Halo: a standing ring of light round a hub through the block, on a slim plinth."""
    k.rbox('plinth', 'dark', (0.5, 0.05, 0.36), (0.5, 0.025, 0.5), 0.025)
    for x in (0.33, 0.67):
        k.rbox('upright', 'hull', (0.06, 0.18, 0.08), (x, 0.12, 0.5), 0.02)
    k.tor('halo', 'white', 0.34, 0.05, 0.5, 56, 12, cy=0.54)
    k.tor('halo light', 'glow', 0.285, 0.016, 0.5, 56, 8, cy=0.54)
    k.cyl('hub', 'hull', 0.1, 0.1, 0.0, 1.0, 24, cy=0.54)
    k.cyl('hub band', 'glow', 0.105, 0.105, 0.47, 0.53, 24, cy=0.54)
    for i in range(3):
        a = math.pi / 2 + i * 2 * math.pi / 3
        k.box('spoke', 'hull', (0.2, 0.025, 0.03), (0.5 + 0.2 * math.cos(a), 0.54 + 0.2 * math.sin(a), 0.5), spin=a)
    k.ports(0.54, 0.3, r=0.07)


def cradle(k):
    """8 Cradle: a white capsule lying in two saddles on a dark base, rings of light round its middle."""
    k.rbox('base', 'dark', (0.5, 0.06, 0.8), (0.5, 0.03, 0.5), 0.03)
    for z in (0.28, 0.72):
        k.rbox('saddle', 'hull', (0.46, 0.2, 0.08), (0.5, 0.14, z), 0.03)
    k.cyl('capsule', 'white', 0.22, 0.22, 0.14, 0.86, 40, cy=0.4)
    for z in (0.14, 0.86):
        k.sph('end', 'white', 0.22, (0.5, 0.4, z), scale=(1, 1, 0.45), seg=40, rings=12)
    for z in (0.45, 0.55):
        k.tor('ring', 'glow', 0.222, 0.012, z, 48, 6, cy=0.4)
    k.cyl('neck', 'hull', 0.08, 0.08, 0.02, 0.1, 20, cy=0.4)
    k.cyl('neck', 'hull', 0.08, 0.08, 0.9, 0.98, 20, cy=0.4)
    k.ports(0.4, 0.26, r=0.06)


def terrace(k):
    """9 Terrace: rounded tiers stepping up, lines of light between them."""
    for i, w in enumerate((0.84, 0.7, 0.56, 0.42)):
        k.rbox('tier', 'white' if i % 2 == 0 else 'hull', (w, 0.1, w), (0.5, 0.05 + i * 0.115, 0.5), 0.04)
        if i < 3:
            k.rbox('tier light', 'glow', (w - 0.1, 0.015, w - 0.1), (0.5, 0.1075 + i * 0.115, 0.5), 0.04)
    k.cyl('top light', 'glow', 0.08, 0.08, 0.44, 0.46, 24, up=True)
    k.ports(0.17, 0.26, 0.06)


def frame(k):
    """10 Frame: two posts on a base plate, joined by three bars of light."""
    k.rbox('base plate', 'dark', (0.6, 0.04, 0.96), (0.5, 0.02, 0.5), 0.02)
    k.rbox('input post', 'hull', (0.4, 0.66, 0.1), (0.5, 0.37, 0.1), 0.05)
    k.rbox('output post', 'hull', (0.4, 0.66, 0.1), (0.5, 0.37, 0.9), 0.05)
    for y in (0.27, 0.42, 0.57):
        k.cyl('bar', 'glow', 0.022, 0.022, 0.15, 0.85, 12, cy=y)
        for z in (0.15, 0.85):
            k.cyl('collar', 'white', 0.04, 0.04, z - 0.02, z + 0.02, 16, cy=y)
    k.ports(0.42, 0.3)


def speaker(k):
    """11 Speaker: a stack of three soft pucks, glowing gaps between them, the ports out of the middle one."""
    for i, (h0, h1) in enumerate(((0.0, 0.24), (0.27, 0.58), (0.61, 0.82))):
        k.cyl('puck', 'white' if i != 1 else 'hull', 0.36 if i else 0.38, 0.36 if i != 2 else 0.3, h0, h1, 48, up=True)
    for h in (0.255, 0.595):
        k.cyl('gap light', 'glow', 0.33, 0.33, h - 0.015, h + 0.015, 48, up=True)
    k.cyl('top light', 'glow', 0.12, 0.12, 0.82, 0.83, 32, up=True)
    for z0, z1 in ((0.04, 0.16), (0.84, 0.96)):
        k.rbox('neck', 'dark', (0.18, 0.16, z1 - z0), (0.5, 0.42, (z0 + z1) / 2), 0.04)
    k.ports(0.42, 0.26)


def sleeve(k):
    """12 Sleeve: an open graphite sleeve on a stand, a glowing core running through it."""
    k.rbox('stand', 'dark', (0.4, 0.05, 0.6), (0.5, 0.025, 0.5), 0.025)
    k.rbox('stand neck', 'hull', (0.14, 0.12, 0.4), (0.5, 0.1, 0.5), 0.04)
    k.tube('sleeve', 'hull', 0.3, 0.26, 0.12, 0.88, 48, cy=0.48)
    k.tor('sleeve lip', 'white', 0.28, 0.02, 0.12, 48, 6, cy=0.48)
    k.tor('sleeve lip', 'white', 0.28, 0.02, 0.88, 48, 6, cy=0.48)
    k.cyl('core', 'glow', 0.11, 0.11, 0.05, 0.95, 24, cy=0.48)
    for z in (0.3, 0.5, 0.7):
        k.tor('core ring', 'white', 0.13, 0.018, z, 32, 6, cy=0.48)
    for i in range(4):
        a = math.pi / 4 + i * math.pi / 2
        k.box('strut', 'dark', (0.14, 0.02, 0.02), (0.5 + 0.19 * math.cos(a), 0.48 + 0.19 * math.sin(a), 0.5), spin=a)
    k.ports(0.48, 0.3, r=0.07)


MODERN = {f.__name__: f for f in (pod, arch, monolith, console, globe, heatsink, halo, cradle, terrace, frame, speaker,
                                  sleeve)}


# ---------------------------------------------------------------- the industrial set: wood, iron and brass, on the
# block's pixel grid, flat shaded, its round parts of few sides, as Minecraft draws things

P = 1 / 16


def iports(k, h, w=8):
    """
    The ports at [h] pixels up: a copper plate [w] pixels square on the north face (the input) with a dark terminal,
    an iron plate on the south face (the output) with a brass framed amber window.
    """
    a, b = 8 - w / 2, 8 + w / 2
    # Kept inside the block, the terminal and the window flush with its faces.
    k.px('input plate', 'lug', a, h - w / 2, 0.15, b, h + w / 2, 1)
    k.px('input terminal', 'soot', 7, h - 1, 0, 9, h + 1, 0.2)
    for x in (a + 0.5, b - 1.5):
        for y in (h - w / 2 + 0.5, h + w / 2 - 1.5):
            k.px('bolt', 'brass', x, y, 1, x + 1, y + 1, 1.4)
    k.px('output plate', 'iron', a, h - w / 2, 15, b, h + w / 2, 15.8)
    # Each plate on a foot down to the floor, and a neck into the body behind it.
    if h - w / 2 > 0.01:
        k.px('input foot', 'plank', a + 1, 0, 0, b - 1, h - w / 2, 1)
        k.px('output foot', 'plank', a + 1, 0, 15, b - 1, h - w / 2, 16)
    k.px('input neck', 'iron', 6.5, h - 1.5, 1, 9.5, h + 1.5, 3.5)
    k.px('output neck', 'iron', 6.5, h - 1.5, 12.5, 9.5, h + 1.5, 15)
    k.px('output frame', 'brass', 6, h - 2, 15.75, 10, h + 2, 15.92)
    k.px('output window', 'amber', 6.75, h - 1.25, 15.85, 9.25, h + 1.25, 16.0)


def boiler(k):
    """1 Boiler: a riveted iron drum on a wooden cradle, brass bands, a gauge and a little stack on top."""
    k.px('floor', 'plank', 2, 0, 2, 14, 1, 14)
    for z in (3, 11):
        k.px('saddle', 'wood', 3, 1, z, 13, 4, z + 2)
    k.cyl('drum', 'iron', 5.5 * P, 5.5 * P, 2 * P, 14 * P, 12, cy=8.5 * P, smooth=False)
    for z in (4, 8, 12):
        k.cyl('band', 'brass', 5.8 * P, 5.8 * P, (z - 0.4) * P, (z + 0.4) * P, 12, cy=8.5 * P, smooth=False)
    for i in range(6):
        k.px('rivet', 'soot', 7.5, 13.9, 3 + i * 2, 8.5, 14.3, 3.6 + i * 2)
    k.cyl('gauge', 'brass', 1.6 * P, 1.6 * P, 13.5 * P, 15 * P, 8, cx=5 * P, cy=6 * P, up=True, smooth=False)
    k.cyl('gauge face', 'white', 1.1 * P, 1.1 * P, 15 * P, 15.2 * P, 8, cx=5 * P, cy=6 * P, up=True, smooth=False)
    k.cyl('stack', 'iron', 1.2 * P, 1.2 * P, 13.5 * P, 16 * P, 8, cx=10 * P, cy=10 * P, up=True, smooth=False)
    k.cyl('stack cap', 'soot', 1.6 * P, 1.6 * P, 15.2 * P, 16 * P, 8, cx=10 * P, cy=10 * P, up=True, smooth=False)
    iports(k, 8.5)


def dynamo(k):
    """2 Dynamo: two field magnets wound in copper on a plank, the armature and its brass commutator between them."""
    k.px('base', 'wood', 1, 0, 1, 15, 2, 15)
    for x0 in (2, 11):
        k.px('field magnet', 'iron', x0, 2, 4, x0 + 3, 12, 12)
        k.px('field winding', 'coil', x0 - 0.5, 4, 5, x0 + 3.5, 9, 11)
    k.px('yoke', 'iron', 2, 12, 4, 14, 14, 12)
    k.cyl('shaft', 'soot', 1 * P, 1 * P, 1 * P, 15 * P, 8, cy=8 * P, smooth=False)
    k.cyl('armature', 'iron', 3 * P, 3 * P, 4 * P, 12 * P, 12, cy=8 * P, smooth=False)
    for z in (5, 7, 9, 11):
        k.cyl('armature winding', 'coil', 3.2 * P, 3.2 * P, (z - 0.5) * P, (z + 0.5) * P, 12, cy=8 * P, smooth=False)
    k.cyl('commutator', 'brass', 2 * P, 2 * P, 12 * P, 14 * P, 8, cy=8 * P, smooth=False)
    for x0 in (5, 10):
        k.px('brush', 'soot', x0, 9.6, 12.5, x0 + 1, 11, 13.5)
    k.px('lamp socket', 'brass', 7, 14, 7, 9, 14.6, 9)
    k.sph('lamp', 'amber', 1.2 * P, (0.5, 15.4 * P, 0.5), seg=8, rings=4)
    iports(k, 8)


def relay(k):
    """3 Relay cabinet: a wooden cabinet, a brass knife switch and a lamp on its lid."""
    k.px('plinth', 'plank', 1.5, 0, 1.5, 14.5, 1, 14.5)
    k.px('cabinet', 'wood', 2, 1, 2, 14, 9, 14)
    k.px('lid', 'plank', 1.5, 9, 1.5, 14.5, 10, 14.5)
    for x, z in ((2, 2), (13, 2), (2, 13), (13, 13)):
        k.px('corner', 'plank', x - 0.3, 1, z - 0.3, x + 1.3, 9, z + 1.3)
    k.px('slate', 'soot', 4, 10, 4, 10, 10.5, 12)
    for z in (5, 10):
        k.px('switch clip', 'brass', 6.5, 10.5, z, 7.5, 12, z + 1)
    k.box('switch blade', 'brass', (P, P * 0.6, 7 * P), (7 * P, 13.2 * P, 8 * P), pitch=-0.5)
    k.box('switch handle', 'soot', (2 * P, 2 * P, P), (7 * P, 14.8 * P, 11 * P))
    k.px('lamp socket', 'brass', 11, 10, 11, 13, 11, 13)
    k.sph('lamp', 'amber', 1.3 * P, (12 * P, 12.2 * P, 12 * P), seg=8, rings=4)
    k.px('label', 'white', 14, 4, 6, 14.2, 6, 10)
    iports(k, 5)


def leyden(k):
    """4 Leyden jars: four foiled glass jars in a wooden tray, their brass rods joined by bus bars."""
    k.px('tray', 'wood', 1, 0, 1, 15, 2, 15)
    for x0, z0, x1, z1 in ((1, 1, 15, 2), (1, 14, 15, 15), (1, 1, 2, 15), (14, 1, 15, 15)):
        k.px('tray rim', 'plank', x0, 2, z0, x1, 3, z1)
    for x in (5, 11):
        for z in (5, 11):
            k.cyl('jar', 'soot', 2.3 * P, 2.3 * P, 2 * P, 11 * P, 10, cx=x * P, cy=z * P, up=True, smooth=False)
            k.cyl('foil', 'iron', 2.4 * P, 2.4 * P, 2 * P, 7 * P, 10, cx=x * P, cy=z * P, up=True, smooth=False)
            k.cyl('stopper', 'plank', 1.6 * P, 1.6 * P, 11 * P, 12 * P, 8, cx=x * P, cy=z * P, up=True, smooth=False)
            k.cyl('rod', 'brass', 0.4 * P, 0.4 * P, 12 * P, 14 * P, 6, cx=x * P, cy=z * P, up=True, smooth=False)
            k.sph('knob', 'brass', 0.9 * P, (x * P, 14.3 * P, z * P), seg=8, rings=4)
    for x in (5, 11):
        k.px('bus bar', 'brass', x - 0.4, 14, 5, x + 0.4, 14.6, 11)
    k.px('bus bar', 'brass', 5, 14, 7.6, 11, 14.6, 8.4)
    k.sph('spark', 'amber', 0.8 * P, (0.5, 15 * P, 0.5), seg=8, rings=4)
    iports(k, 5.5, 7)


def tank(k):
    """5 Oil transformer: an iron tank on a skid, cooling tubes down its sides, white bushings with brass caps."""
    k.px('skid', 'soot', 1, 0, 2, 15, 1, 14)
    k.px('tank', 'iron', 3, 1, 3, 13, 11, 13)
    for z in range(4, 13, 2):
        k.px('cooling tube', 'iron', 1.5, 2, z, 2.6, 10, z + 1)
        k.px('cooling tube', 'iron', 13.4, 2, z, 14.5, 10, z + 1)
    k.px('header', 'stone', 1.5, 9.5, 4, 3, 10.5, 13)
    k.px('header', 'stone', 13, 9.5, 4, 14.5, 10.5, 13)
    k.px('lid', 'soot', 2.5, 11, 2.5, 13.5, 12, 13.5)
    for x in (5, 8, 11):
        k.cyl('bushing', 'white', 0.9 * P, 0.9 * P, 12 * P, 15 * P, 8, cx=x * P, cy=8 * P, up=True, smooth=False)
        for y in (12.8, 13.8):
            k.cyl('shed', 'white', 1.5 * P, 1.5 * P, y * P, (y + 0.5) * P, 8, cx=x * P, cy=8 * P, up=True, smooth=False)
        k.cyl('cap', 'brass', 1.1 * P, 1.1 * P, 15 * P, 16 * P, 8, cx=x * P, cy=8 * P, up=True, smooth=False)
    k.px('nameplate', 'brass', 13.05, 4, 6.5, 13.2, 6, 9.5)
    k.px('input neck', 'iron', 6, 3, 1, 10, 9, 3)
    k.px('output neck', 'iron', 6, 3, 13, 10, 9, 15)
    iports(k, 6, 8)


def tesla(k):
    """6 Tesla coil: a copper wound column on a wooden base, an iron ring on top and an amber spark."""
    k.px('base', 'wood', 2, 0, 2, 14, 2, 14)
    k.px('base trim', 'plank', 1.5, 0, 1.5, 14.5, 0.8, 14.5)
    k.helix('primary', 'brass', 4 * P, 0.4 * P, 2.6 * P, 4.6 * P, 2.5, 12, 4, up=True)
    k.cyl('column', 'white', 2 * P, 2 * P, 2 * P, 11 * P, 8, up=True, smooth=False)
    k.helix('secondary', 'coil', 2.15 * P, 0.25 * P, 3 * P, 10.5 * P, 11, 8, 4, up=True)
    k.tor('top ring', 'iron', 2.6 * P, 0.9 * P, 0.5, 12, 6, cy=12 * P, rot=Matrix.Rotation(-math.pi / 2, 4, 'X'))
    k.sph('spark', 'amber', 1.1 * P, (0.5, 13.6 * P, 0.5), seg=8, rings=4)
    for x, z in ((3, 3), (12, 3), (3, 12), (12, 12)):
        k.px('post', 'plank', x, 2, z, x + 1, 5, z + 1)
    iports(k, 4, 6)


def furnace(k):
    """7 Brick furnace: a brick body, its firebox glowing through an iron grate, an iron stack."""
    k.px('hearth', 'stone', 1.5, 0, 1.5, 14.5, 1, 14.5)
    k.px('body', 'brick', 2, 1, 2, 14, 10, 14)
    for y in (3.5, 6.5):
        k.px('mortar', 'stone', 1.9, y, 1.9, 14.1, y + 0.4, 14.1)
    k.px('firebox', 'amber', 14, 2, 5, 14.15, 6, 11)
    for z in (6, 8, 10):
        k.px('grate bar', 'soot', 14.1, 2, z - 0.4, 14.5, 6, z + 0.4)
    k.px('grate frame', 'iron', 14.05, 6, 4.5, 14.4, 7, 11.5)
    k.px('top plate', 'iron', 1.5, 10, 1.5, 14.5, 11, 14.5)
    k.cyl('stack', 'iron', 2 * P, 1.6 * P, 11 * P, 16 * P, 8, cx=8 * P, cy=8 * P, up=True, smooth=False)
    k.cyl('stack band', 'brass', 2.1 * P, 2.1 * P, 13 * P, 13.6 * P, 8, cx=8 * P, cy=8 * P, up=True, smooth=False)
    iports(k, 6)


def gear(k, name, mat, r, z0, z1, teeth, cx=0.5, cy=0.5):
    """A gear on the z axis: a disc of [r], [teeth] square teeth round it."""
    k.cyl(name, mat, r, r, z0, z1, max(8, teeth), cx=cx, cy=cy, smooth=False)
    for i in range(teeth):
        a = 2 * math.pi * i / teeth
        k.box(name + ' tooth', mat, (1.4 * P, 1.2 * P, z1 - z0), (cx + (r + 0.5 * P) * math.cos(a),
              cy + (r + 0.5 * P) * math.sin(a), (z0 + z1) / 2), spin=a)


def gearbox(k):
    """8 Gearbox: a shaft through two wooden bearing stands, a brass gear on it driving a small iron one."""
    k.px('base', 'wood', 1, 0, 1, 15, 2, 15)
    for z0 in (3, 11):
        k.px('stand', 'plank', 4, 2, z0, 12, 10, z0 + 2)
        k.px('bearing', 'brass', 6.5, 6.5, z0 - 0.2, 9.5, 9.5, z0 + 2.2)
    k.cyl('shaft', 'iron', 1 * P, 1 * P, 0.5 * P, 15.5 * P, 8, cy=8 * P, smooth=False)
    gear(k, 'big gear', 'brass', 3.6 * P, 6.5 * P, 8 * P, 12, cy=8 * P)
    k.px('stub stand', 'plank', 12, 2, 7.5, 15, 11, 9.5)
    k.cyl('stub shaft', 'iron', 0.7 * P, 0.7 * P, 6 * P, 9.6 * P, 8, cx=13.7 * P, cy=10 * P, smooth=False)
    gear(k, 'small gear', 'iron', 1.8 * P, 6.6 * P, 7.9 * P, 8, cx=13.7 * P, cy=10 * P)
    k.px('lamp socket', 'brass', 13, 11, 8, 14.4, 11.6, 9.4)
    k.sph('lamp', 'amber', 1.1 * P, (13.7 * P, 12.5 * P, 8.7 * P), seg=8, rings=4)
    iports(k, 8)


def pile(k):
    """9 Voltaic pile: a stack of brass and iron discs with felt between, in a wooden frame."""
    k.px('base', 'wood', 2, 0, 2, 14, 2, 14)
    k.px('top', 'wood', 3, 14, 3, 13, 15, 13)
    for x, z in ((3.5, 3.5), (11.5, 3.5), (3.5, 11.5), (11.5, 11.5)):
        k.px('post', 'plank', x, 2, z, x + 1, 14, z + 1)
    y = 2.0
    i = 0
    while y < 13.4:
        mat = ('brass', 'soot', 'iron', 'soot')[i % 4]
        t = 0.8 if mat != 'soot' else 0.4
        k.cyl('disc', mat, 3.4 * P, 3.4 * P, y * P, (y + t) * P, 12, up=True, smooth=False)
        y += t
        i += 1
    k.px('top terminal', 'brass', 7, 15, 7, 9, 15.8, 9)
    k.sph('lamp', 'amber', 0.9 * P, (0.5, 16 * P - 0.9 * P, 0.5), seg=8, rings=4)
    iports(k, 7, 6)


def engine(k):
    """10 Steam engine: an iron cylinder and piston on a plank, a spoked flywheel beside it, a brass governor."""
    k.px('base', 'wood', 1, 0, 1, 15, 2, 15)
    k.px('bed', 'soot', 2, 2, 2, 7, 3, 14)
    k.cyl('cylinder', 'iron', 2.6 * P, 2.6 * P, 3 * P, 9 * P, 10, cx=4.5 * P, cy=6 * P, smooth=False)
    for z in (3, 8.4):
        k.cyl('cylinder cap', 'brass', 2.9 * P, 2.9 * P, z * P, (z + 0.6) * P, 10, cx=4.5 * P, cy=6 * P, smooth=False)
    k.cyl('piston rod', 'iron', 0.4 * P, 0.4 * P, 9 * P, 13 * P, 6, cx=4.5 * P, cy=6 * P, smooth=False)
    k.px('crosshead', 'brass', 3.5, 5, 12, 5.5, 7, 13.5)
    k.px('pillar', 'plank', 9, 2, 9, 11, 8, 11)
    k.cyl('crank shaft', 'iron', 0.6 * P, 0.6 * P, 5 * P, 14 * P, 6, cx=8 * P, cy=10 * P, side=True, smooth=False)
    turn = Matrix.Rotation(math.pi / 2, 4, 'Y')
    k.tor('flywheel', 'iron', 4.6 * P, 0.8 * P, 10 * P, 12, 4, cx=12.5 * P, cy=8 * P, rot=turn)
    for i in range(4):
        k.box('spoke', 'iron', (0.8 * P, 9 * P, 0.8 * P), (12.5 * P, 8 * P, 10 * P), pitch=i * math.pi / 4)
    k.cyl('governor', 'brass', 0.3 * P, 0.3 * P, 3 * P, 13 * P, 6, cx=4.5 * P, cy=11 * P, up=True, smooth=False)
    for x in (3.3, 5.7):
        k.sph('governor ball', 'brass', 0.8 * P, (x * P, 11.5 * P, 11 * P), seg=8, rings=4)
    k.sph('lamp', 'amber', 0.8 * P, (4.5 * P, 13.6 * P, 11 * P), seg=8, rings=4)
    iports(k, 6, 7)


def switchboard(k):
    """11 Switchboard: a slate panel in a wooden frame, brass knife switches and lamps on it, a gauge."""
    k.px('base', 'wood', 1, 0, 2, 15, 2, 14)
    k.px('panel', 'soot', 7, 2, 2.5, 9, 15, 13.5)
    for z0, z1 in ((2, 2.5), (13.5, 14)):
        k.px('frame', 'plank', 6.5, 2, z0, 9.5, 15.5, z1)
    k.px('frame top', 'plank', 6.5, 15, 2, 9.5, 15.5, 14)
    for side, x in ((1, 9), (-1, 7)):
        for z in (5, 11):
            k.px('switch base', 'stone', x if side > 0 else x - 0.6, 6, z - 1.5, x + 0.6 if side > 0 else x, 10, z + 1.5)
            k.px('switch blade', 'brass', x + (0.6 if side > 0 else -1.6), 7.5, z - 0.3, x + (1.6 if side > 0 else -0.6),
                 12, z + 0.3)
            k.px('switch handle', 'plank', x + (0.6 if side > 0 else -2.4), 12, z - 0.6, x + (2.4 if side > 0 else -0.6),
                 13, z + 0.6)
    k.cyl('gauge', 'brass', 1.6 * P, 1.6 * P, 9 * P, 9.6 * P, 10, cx=13 * P, cy=8 * P, side=True, smooth=False)
    k.cyl('gauge face', 'white', 1.2 * P, 1.2 * P, 9.6 * P, 9.75 * P, 10, cx=13 * P, cy=8 * P, side=True, smooth=False)
    for z in (4, 8, 12):
        k.px('lamp socket', 'brass', 7.3, 15.5, z - 0.7, 8.7, 16, z + 0.7)
        k.sph('lamp', 'amber', 0.8 * P, (8 * P, 15.9 * P, z * P), seg=8, rings=4)
    iports(k, 6, 6)


def valves(k):
    """12 Valve rack: three glowing amber valves on a wooden rack, an iron bus over them."""
    k.px('base', 'wood', 1, 0, 2, 15, 2, 14)
    k.px('rack', 'plank', 4, 2, 2.5, 12, 3, 13.5)
    for z in (4.5, 8, 11.5):
        k.cyl('valve base', 'soot', 1.6 * P, 1.6 * P, 3 * P, 5 * P, 8, cx=8 * P, cy=z * P, up=True, smooth=False)
        k.cyl('valve', 'amber', 1.2 * P, 1.2 * P, 5 * P, 10 * P, 8, cx=8 * P, cy=z * P, up=True, smooth=False)
        k.sph('valve top', 'amber', 1.2 * P, (8 * P, 10 * P, z * P), seg=8, rings=4)
        k.cyl('valve cap', 'brass', 0.5 * P, 0.5 * P, 11 * P, 12 * P, 6, cx=8 * P, cy=z * P, up=True, smooth=False)
    k.px('bus', 'iron', 7.5, 12, 3, 8.5, 12.8, 13)
    for x in (4, 11):
        k.px('upright', 'plank', x, 3, 3, x + 1, 13, 4)
        k.px('upright', 'plank', x, 3, 12, x + 1, 13, 13)
    k.px('top rail', 'plank', 4, 13, 3, 12, 14, 4)
    k.px('top rail', 'plank', 4, 13, 12, 12, 14, 13)
    iports(k, 7, 6)


def rotary(k):
    """13 Rotary converter: an iron drum wound in copper between two wooden pedestals, brass slip rings at its ends."""
    k.px('bed', 'soot', 2, 0, 1, 14, 2, 15)
    for z0 in (2, 12):
        k.px('pedestal', 'wood', 4, 2, z0, 12, 7, z0 + 2)
        k.px('bearing cap', 'brass', 6.5, 7, z0 - 0.2, 9.5, 9.5, z0 + 2.2)
    k.cyl('shaft', 'iron', 0.8 * P, 0.8 * P, 1 * P, 15 * P, 8, cy=8 * P, smooth=False)
    k.cyl('drum', 'iron', 4.5 * P, 4.5 * P, 4.5 * P, 11.5 * P, 12, cy=8 * P, smooth=False)
    for z in (5.5, 7.3, 9.1, 10.9):
        k.cyl('winding', 'coil', 4.7 * P, 4.7 * P, (z - 0.5) * P, (z + 0.5) * P, 12, cy=8 * P, smooth=False)
    for z in (1.4, 14.6):
        for d in (-0.6, 0.0, 0.6):
            k.cyl('slip ring', 'brass', 1.6 * P, 1.6 * P, (z + d - 0.2) * P, (z + d + 0.2) * P, 8, cy=8 * P, smooth=False)
    k.px('brush gear', 'plank', 10, 7, 13.8, 11, 11, 15)
    k.px('lamp socket', 'brass', 7.3, 12.4, 7.3, 8.7, 13, 8.7)
    k.sph('lamp', 'amber', 0.9 * P, (0.5, 13.8 * P, 0.5), seg=8, rings=4)
    iports(k, 8, 5)


INDUSTRIAL = {f.__name__: f for f in (boiler, dynamo, relay, leyden, tank, tesla, furnace, gearbox, pile, engine,
                                      switchboard, valves, rotary)}
ALL = {**STYLES, **MODERN, **INDUSTRIAL}
SETS = {'classic': (SCENE, 'energy_exporter gallery', STYLES),
        'modern': (SCENE + ' Modern', 'energy_exporter modern', MODERN),
        'industrial': (SCENE + ' Industrial', 'energy_exporter industrial', INDUSTRIAL)}


# ---------------------------------------------------------------- in the scene

def _scene(name=SCENE):
    return bpy.data.scenes.get(name) or bpy.data.scenes.new(name)


def _clear(name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for child in list(old.children):
            _clear(child.name)
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)


def _make(key, parent, offset=(0, 0, 0)):
    _clear('ee ' + key)
    col = bpy.data.collections.new('ee ' + key)
    parent.children.link(col)
    ALL[key](Maker(col, materials()))
    for o in col.objects:
        o.location = offset
    return col


def gallery(which='classic', columns=5, spacing=1.7):
    """
    A set's styles side by side, standing in rows of [columns] (along Blender's -Y, rows down Z), numbered on a label
    below each, and the view turned to see them from their output side, the input behind.
    """
    write_palette()
    scene_name, top_name, styles = SETS[which]
    scene = _scene(scene_name)
    bpy.context.window.scene = scene
    _clear(top_name)
    top = bpy.data.collections.new(top_name)
    scene.collection.children.link(top)
    for i, key in enumerate(styles):
        offset = (0, -(columns - 1 - i % columns) * spacing, -(i // columns) * 1.6)
        col = _make(key, top, offset)
        curve = bpy.data.curves.new('label ' + key, 'FONT')
        curve.body = '%d %s' % (i + 1, key)
        curve.size = 0.17
        curve.align_x = 'CENTER'
        label = bpy.data.objects.new('label ' + key, curve)
        label.location = (0.5, offset[1] - 0.5, offset[2] - 0.25)
        label.rotation_euler = (math.radians(90), 0, math.radians(90))
        col.objects.link(label)
    for area in bpy.context.window.screen.areas:
        if area.type == 'VIEW_3D':
            view = area.spaces[0]
            view.shading.type = 'MATERIAL'
            view.overlay.show_floor = False
            view.overlay.show_axis_x = view.overlay.show_axis_y = False
            r3 = view.region_3d
            r3.view_location = (0.5, -3.9, -1.1)
            r3.view_distance = 8.6
            r3.view_rotation = Euler((math.radians(78), 0, math.radians(68))).to_quaternion()
            r3.view_perspective = 'ORTHO'
    tris = sum(len(p.vertices) - 2 for o in top.all_objects if o.type == 'MESH' for p in o.data.polygons)
    return {'styles': len(styles), 'triangles': tris}


def build(key):
    """One style at the origin, in the collection 'energy_exporter'."""
    write_palette()
    scene = _scene()
    _clear('energy_exporter')
    top = bpy.data.collections.new('energy_exporter')
    scene.collection.children.link(top)
    col = _make(key, top)
    return {'objects': len(col.objects), 'triangles': sum(len(p.vertices) - 2 for o in col.objects for p in o.data.polygons)}


def export(key, path=OBJ):
    """
    Builds [key] and writes its .obj, and its .mtl by hand for NeoForge: the palette by its name in the model's JSON
    (#palette), and the glow material's ambient colour white, which the loader lights (emissive_ambient).
    """
    build(key)
    col = bpy.data.collections['ee ' + key]
    scene = _scene()
    bpy.context.window_manager.windows[0].scene = scene
    for o in scene.objects:
        o.select_set(False)
    for o in col.objects:
        o.select_set(True)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    bpy.ops.wm.obj_export(filepath=path, export_selected_objects=True, export_materials=True, export_uv=True,
                          export_normals=True, export_triangulated_mesh=True, apply_modifiers=True,
                          forward_axis='NEGATIVE_Z', up_axis='Y', path_mode='STRIP')
    for o in col.objects:
        o.select_set(False)
    lines = ["# The energy exporter's materials, written by script/blender_models/energyexporter.py"]
    for name, (_, _, lit) in MATERIALS.items():
        ka = '1.0 1.0 1.0' if lit else '0.0 0.0 0.0'
        lines += ['', 'newmtl ee_' + name, 'Ka ' + ka, 'Kd 1.0 1.0 1.0', 'Ks 0.0 0.0 0.0', 'd 1.0', 'map_Kd #palette']
    open(os.path.splitext(path)[0] + '.mtl', 'w', encoding='utf-8', newline=LF).write(LF.join(lines) + LF)
    text = open(path, encoding='utf-8').read()
    text = re.sub(r'^# .*' + LF, '', text, flags=re.M)
    open(path, 'w', encoding='utf-8', newline=LF).write(text)
    return path
