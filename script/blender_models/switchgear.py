"""Builds the DIN rail switchgear and the oscilloscope in Blender, with their textures.

Six-node parts in the mod's frame for a part on a surface: x out of the surface; on a wall (wallFront Left) +y is up
and -z is to the viewer's right, so a printed front (the X face of a box) reads upright there. The cables come in on
brass lugs at the z ends (front -z, back +z) and on tabs at the sides (left -y, right +y), where they were before.

    protectionrelay          a three pole breaker (its toggle, lever, flips up for on) and the relay head
    transferswitch           a changeover switch (its rotary handle points at I, 0 or II) and its controller
    mpptcontroller           a five module charge controller with a heatsink
    solarinverter            the same, white with an orange band; its back port goes to the grid
    solarinverteroffgrid     the same, white with a green band; its back port feeds the loads
    oscilloscope             a wall scope: the screen (where Oscilloscope.kt draws the traces), knobs and probe jacks

The texture and geometry helpers are the inverter builder's (inverters.py, in this folder).

In Blender (scene 'ELN Switchgear', made if missing), from the root of the repository:

    build(); for f in FOLDERS: save_blend(f)
    blender --background --python script/blender_export.py -- <each model/<f>/<f>.blend>
"""
import math
import os

import bpy

_here = os.path.dirname(os.path.abspath(globals().get('__file__', '.')))
_inv = {'__file__': os.path.join(_here, 'inverters.py'), '__name__': 'inverters_helpers'}
exec(compile(open(_inv['__file__'], encoding='utf-8').read(), _inv['__file__'], 'exec'), _inv)
Canvas, Part, material, text, text_width, FONT, TEX = (
    _inv[k] for k in ('Canvas', 'Part', 'material', 'text', 'text_width', 'FONT', 'TEX'))
FONT.update({
    'A': ['111', '101', '111', '101', '101'], 'C': ['111', '100', '100', '100', '111'],
    'D': ['110', '101', '101', '101', '110'], 'E': ['111', '100', '110', '100', '111'],
    'F': ['111', '100', '110', '100', '100'], 'G': ['111', '100', '101', '101', '111'],
    'H': ['101', '101', '111', '101', '101'], 'I': ['111', '010', '010', '010', '111'],
    'L': ['100', '100', '100', '100', '111'], 'M': ['10001', '11011', '10101', '10001', '10001'],
    'N': ['1001', '1101', '1011', '1001', '1001'], 'O': ['111', '101', '101', '101', '111'],
    'P': ['111', '101', '111', '100', '100'], 'R': ['110', '101', '110', '101', '101'],
    'S': ['011', '100', '010', '001', '110'], 'T': ['111', '010', '010', '010', '010'],
    'Y': ['101', '101', '010', '010', '010'], 'U': ['101', '101', '101', '101', '111'], '1':['010', '110', '010', '010', '111'],
    '6': ['111', '100', '111', '101', '111'], ' ': ['0', '0', '0', '0', '0'],
})

MODEL_ROOT = os.path.abspath(os.path.join(_here, '..', '..', 'src', 'main', 'resources', 'assets', 'eln', 'model'))
FOLDERS = ['protectionrelay', 'transferswitch', 'mpptcontroller', 'solarinverter', 'solarinverteroffgrid',
           'oscilloscope']
PORT = {'supply': (240, 140, 20), 'loads': (60, 200, 70), 'grid': (55, 110, 220), 'solar': (235, 205, 40),
        'battery': (210, 40, 35), 'negative': (40, 40, 44), 'signal_in': (240, 240, 240),
        'signal_out': (90, 220, 230)}
MPPT = {  # body, band, LCD words, back port
    'mpptcontroller': ((40, 95, 170), (225, 228, 232), 'MPPT', 'battery'),
    'solarinverter': ((226, 228, 230), (240, 140, 20), 'GRID TIE', 'grid'),
    'solarinverteroffgrid': ((226, 228, 230), (60, 200, 70), 'OFF GRID', 'loads'),
}
# The oscilloscope's screen; Oscilloscope.kt draws the traces on it with the same numbers.
SCOPE = dict(x=0.2605, y0=-0.2, y1=0.24, z0=-0.15, z1=0.4)
LCD, INK = (40, 70, 45), (160, 235, 160)
LCD_OFF = (24, 40, 28)          # an LCD code writes on: darker, so the lit text stands out


# ---------------------------------------------------------------- texture

def disc(c, cx, cy, radius, colour):
    for y in range(int(cy - radius) - 1, int(cy + radius) + 2):
        for x in range(int(cx - radius) - 1, int(cx + radius) + 2):
            if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= radius * radius:
                c.set(x, y, colour)


def centred(c, cx, y, s, colour):
    text(c, cx - text_width(s) // 2, y, s, colour)


def swatches(c, body):
    r = {}
    entries = [
        ('mod', body, 2), ('moddark', tuple(int(v * 0.8) for v in body), 2), ('rail', (180, 184, 188), 4),
        ('railslot', (70, 72, 76), 2), ('screw', (165, 168, 172), 4), ('clip', (90, 94, 98), 3),
        ('brass', (196, 158, 74), 8), ('wire', (36, 38, 42), 2), ('lever', (40, 42, 46), 2), ('red', (205, 40, 35), 0),
        ('green', (60, 200, 70), 0), ('amber', (240, 170, 30), 0), ('blue', (60, 130, 240), 0),
        ('yellow', (240, 210, 40), 0), ('orange', (245, 120, 20), 0), ('fin', (50, 54, 58), 4),
        ('case', (190, 192, 196), 3), ('bezel', (50, 52, 56), 2), ('knob', (30, 30, 34), 2), ('cap', (200, 200, 204), 2),
        ('ch2', (70, 200, 230), 0), ('white', (235, 235, 232), 1),
    ]
    for i, (name, col, noise) in enumerate(entries):
        x, y = (i % 16) * 8, (i // 16) * 8
        c.rect(x, y, x + 8, y + 8, col, noise)
        r[name] = (x + 1, y + 1, x + 7, y + 7)
    for i, (name, col) in enumerate(PORT.items()):
        x, y = i * 8, 16
        c.rect(x, y, x + 8, y + 8, col)
        r['port_' + name] = (x + 1, y + 1, x + 7, y + 7)
    return r


def paint_relay(c, r):
    # The relay head, 56 x 40: an LCD with the trip curve, the LEDs' bezels, a yellow label.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 56, y0 + 40, (70, 78, 88), 3)
    c.frame(x0, y0, x0 + 56, y0 + 40, (100, 108, 118))
    c.rect(x0 + 4, y0 + 4, x0 + 36, y0 + 22, LCD, 2)
    for x in range(5, 35):
        y = 20 - int(14 * math.exp(-(x - 5) / 7.0))
        c.set(x0 + x, y0 + y, INK)
    c.rect(x0 + 5, y0 + 20, x0 + 35, y0 + 21, (90, 140, 95))
    for k in range(3):
        disc(c, x0 + 46, y0 + 8 + k * 10, 4, (30, 32, 36))
    c.rect(x0 + 4, y0 + 27, x0 + 36, y0 + 35, (220, 200, 60))
    centred(c, x0 + 20, y0 + 29, 'RELAY', (30, 30, 30))
    r['relayface'] = (x0, y0, x0 + 56, y0 + 40)
    # The breaker, 56 x 40: three poles, ON and OFF, the toggle's slot, the trip flag's window and its rating.
    x0, y0 = 64, 32
    c.rect(x0, y0, x0 + 56, y0 + 40, (232, 232, 228), 2)
    for px in (19, 37):
        c.rect(x0 + px, y0 + 2, x0 + px + 1, y0 + 38, (200, 200, 196))
    c.rect(x0 + 5, y0 + 15, x0 + 51, y0 + 25, (30, 30, 34))
    centred(c, x0 + 28, y0 + 4, 'ON', (40, 40, 40))
    centred(c, x0 + 28, y0 + 31, 'OFF', (40, 40, 40))
    c.rect(x0 + 43, y0 + 3, x0 + 53, y0 + 11, (40, 40, 44))
    text(c, x0 + 4, y0 + 4, 'C63', (40, 40, 40))
    c.frame(x0, y0, x0 + 56, y0 + 40, (205, 205, 200))
    r['breakerface'] = (x0, y0, x0 + 56, y0 + 40)


def paint_ats(c, r):
    # The changeover switch, 72 x 48: a yellow disc, the marks I, 0, II round the handle's hub (at 36, 28).
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 72, y0 + 48, (232, 232, 228), 2)
    disc(c, x0 + 36, y0 + 28, 17, (230, 200, 40))
    disc(c, x0 + 36, y0 + 28, 15, (215, 185, 35))
    ink = (30, 30, 30)
    centred(c, x0 + 36, y0 + 3, '0', ink)
    centred(c, x0 + 15, y0 + 9, 'I', ink)
    centred(c, x0 + 57, y0 + 9, 'II', ink)
    centred(c, x0 + 36, y0 + 41, 'ATS', ink)
    c.frame(x0, y0, x0 + 72, y0 + 48, (205, 205, 200))
    r['switchface'] = (x0, y0, x0 + 72, y0 + 48)
    # The controller, 40 x 40: an LCD, the LEDs' bezels over I and II.
    x0, y0 = 80, 32
    c.rect(x0, y0, x0 + 40, y0 + 40, (70, 78, 88), 3)
    # The LCD, dark: TransferSwitchRender writes its mode on it.
    c.rect(x0 + 4, y0 + 4, x0 + 36, y0 + 16, LCD_OFF, 2)
    for px in (12, 28):
        disc(c, x0 + px, y0 + 28, 4, (30, 32, 36))
    centred(c, x0 + 12, y0 + 34, 'I', (230, 230, 230))
    centred(c, x0 + 28, y0 + 34, 'II', (230, 230, 230))
    r['controlface'] = (x0, y0, x0 + 40, y0 + 40)


def paint_mppt(c, r, body, band, words):
    # The face, 104 x 40: the LCD with a power curve and its peak, the LEDs' bezels, two buttons, the band.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 104, y0 + 40, body, 3)
    # The LCD, dark: MpptControllerRender writes its output and what it is doing on it. Its name is on the band.
    c.rect(x0 + 5, y0 + 4, x0 + 51, y0 + 28, LCD_OFF, 2)
    for k in range(3):
        disc(c, x0 + 60 + k * 10, y0 + 12, 4, (30, 32, 36))
    for k in range(2):
        c.rect(x0 + 88, y0 + 6 + k * 10, x0 + 98, y0 + 13 + k * 10, (60, 64, 70))
    c.rect(x0, y0 + 32, x0 + 104, y0 + 38, band)
    ink = (250, 250, 250) if sum(band) < 400 else (30, 30, 30)
    text(c, x0 + 6, y0 + 33, words, ink)
    r['mpptface'] = (x0, y0, x0 + 104, y0 + 40)


def paint_scope(c, r):
    # The front, 64 x 48 (0.9 x 0.68 of the case): a dark control strip on the right, labels by the jacks.
    x0, y0 = 0, 32
    c.rect(x0, y0, x0 + 64, y0 + 48, (190, 192, 196), 3)
    c.rect(x0 + 44, y0 + 2, x0 + 62, y0 + 46, (160, 163, 168), 2)
    c.rect(x0 + 2, y0 + 2, x0 + 30, y0 + 4, (60, 130, 240))
    # Under the probe jacks: channel 2 (blue) at z -0.25, channel 1 (yellow) at z -0.36.
    text(c, x0 + 48, y0 + 42, '2', (40, 40, 40))
    text(c, x0 + 56, y0 + 42, '1', (40, 40, 40))
    r['scopefront'] = (x0, y0, x0 + 64, y0 + 48)
    # The screen, 60 x 48: a 10 x 8 graticule, brighter axes.
    x0, y0 = 64, 32
    c.rect(x0, y0, x0 + 60, y0 + 48, (12, 22, 16), 1)
    for k in range(11):
        x = x0 + min(59, k * 6)
        for y in range(y0, y0 + 48, 2):
            c.set(x, y, (60, 110, 70) if k == 5 else (34, 66, 42))
    for k in range(9):
        y = y0 + min(47, k * 6)
        for x in range(x0, x0 + 60, 2):
            c.set(x, y, (60, 110, 70) if k == 4 else (34, 66, 42))
    r['screen'] = (x0, y0, x0 + 60, y0 + 48)


# ---------------------------------------------------------------- geometry

def cylinder(part, axis, base, radius, length, side, cap, sides=10):
    """A cylinder of [sides] along +axis from [base] for [length], capped at its far end."""
    T = {'x': (1, 0, 0), 'y': (0, 1, 0), 'z': (0, 0, 1)}[axis]
    A = {'x': (0, 1, 0), 'y': (0, 0, 1), 'z': (1, 0, 0)}[axis]
    B = {'x': (0, 0, 1), 'y': (1, 0, 0), 'z': (0, 1, 0)}[axis]

    def at(a, b, t):
        return tuple(base[i] + a * A[i] + b * B[i] + t * T[i] for i in range(3))

    pts = [(radius * math.cos(2 * math.pi * (k + 0.5) / sides), radius * math.sin(2 * math.pi * (k + 0.5) / sides))
           for k in range(sides)]
    for k in range(sides):
        (a0, b0), (a1, b1) = pts[k], pts[(k + 1) % sides]
        mid = 2 * math.pi * (k + 1) / sides
        n = tuple(math.cos(mid) * A[i] + math.sin(mid) * B[i] for i in range(3))
        u = tuple(-math.sin(mid) * A[i] + math.cos(mid) * B[i] for i in range(3))
        part.quad([at(a0, b0, 0), at(a1, b1, 0), at(a1, b1, length), at(a0, b0, length)], side, n, u, T)
    part.quad([at(a, b, length) for a, b in pts], cap, T, A, B)


def rail(m, r, z0, z1):
    """A top hat DIN rail along z, its two fixing screws."""
    m.box((0.0, -0.06, z0), (0.005, 0.06, z1), r['rail'], faces='XyYzZ')
    m.box((0.005, -0.035, z0), (0.015, 0.035, z1), r['rail'], faces='XyYzZ')
    for z in (z0 + 0.02, z1 - 0.045):
        m.box((0.015, -0.014, z), (0.018, 0.014, z + 0.025), r['screw'], faces='XyYzZ')


def module(m, r, z0, z1, face, units, face_half=0.1, body='mod'):
    """A DIN rail device from z0 to z1: its body, the shoulders with a terminal screw a pole top and bottom, the
    raised front with [face] printed on it, and the clip under it."""
    m.box((0.015, -0.25, z0), (0.11, 0.25, z1), r[body], faces='XyYzZ')
    m.box((0.11, -0.17, z0 + 0.004), (0.16, 0.17, z1 - 0.004), r[body], faces='XyYzZ')
    m.box((0.16, -face_half, z0 + 0.01), (0.195, face_half, z1 - 0.01), r[body], faces='XyYzZ', rects={'X': face})
    w = (z1 - z0) / units
    for k in range(units):
        zc = z0 + w * (k + 0.5)
        for y in (0.21, -0.21):
            m.box((0.11, y - 0.022, zc - 0.022), (0.114, y + 0.022, zc + 0.022), r['screw'], faces='XyYzZ')
            m.box((0.114, y - 0.004, zc - 0.016), (0.115, y + 0.004, zc + 0.016), r['railslot'], faces='X')
    zc = (z0 + z1) / 2
    m.box((0.02, -0.275, zc - 0.03), (0.06, -0.25, zc + 0.03), r['clip'], faces='xXyzZ')


def lugs(m, r, half_z, ports):
    """The brass lugs at the z ends and the ports' coloured tabs, as before; a cable stub to the side ports."""
    for side, kind in ports.items():
        t = r['port_' + kind]
        if side == 'front':
            m.box((0.0, -0.06, -half_z - 0.1), (0.07, 0.06, -half_z), r['brass'])
            m.box((0.07, -0.06, -half_z - 0.1), (0.085, 0.06, -half_z), t)
        elif side == 'back':
            m.box((0.0, -0.06, half_z), (0.07, 0.06, half_z + 0.1), r['brass'])
            m.box((0.07, -0.06, half_z), (0.085, 0.06, half_z + 0.1), t)
        elif side == 'left':
            m.box((0.0, -0.5, -0.06), (0.085, -0.4, 0.06), t)
            m.box((0.02, -0.4, -0.02), (0.06, -0.25, 0.02), r['wire'], faces='xXzZ')
        else:
            m.box((0.0, 0.4, -0.06), (0.085, 0.5, 0.06), t)
            m.box((0.02, 0.25, -0.02), (0.06, 0.4, 0.02), r['wire'], faces='xXzZ')


def led(part, r, colour, y, z, size=0.03):
    part.box((0.195, y - size / 2, z - size / 2), (0.205, y + size / 2, z + size / 2), r[colour], faces='XyYzZ')


def relay(col, mat, r):
    m = Part('case')
    rail(m, r, -0.33, 0.33)
    module(m, r, -0.31, -0.01, r['breakerface'], 3)
    module(m, r, 0.01, 0.31, r['relayface'], 3, body='moddark')
    lugs(m, r, 0.32, {'front': 'supply', 'back': 'loads', 'left': 'signal_out', 'right': 'signal_in'})
    m.finish(col, mat)
    # The toggle, across the three poles: about z at its pivot, up (+30) when on.
    lever = Part('lever')
    lever.box((0.19, -0.018, -0.26), (0.245, 0.018, -0.06), r['lever'], faces='XyYzZ')
    lever.box((0.245, -0.022, -0.265), (0.255, 0.022, -0.055), r['red'], faces='XyYzZ')
    lever.finish(col, mat)
    flag = Part('flag')
    flag.box((0.195, 0.057, -0.284), (0.197, 0.083, -0.24), r['orange'], faces='X')
    flag.finish(col, mat)
    for name, colour, y in (('ledready', 'green', 0.06), ('ledreclose', 'amber', 0.01), ('ledtrip', 'red', -0.04)):
        p = Part(name)
        led(p, r, colour, y, 0.07)
        p.finish(col, mat)


def ats(col, mat, r):
    m = Part('case')
    rail(m, r, -0.33, 0.33)
    module(m, r, -0.31, 0.07, r['switchface'], 4, face_half=0.12)
    module(m, r, 0.09, 0.31, r['controlface'], 2, body='moddark')
    lugs(m, r, 0.32, {'front': 'loads', 'back': 'grid', 'left': 'supply', 'right': 'signal_out'})
    m.box((0.0, -0.4, -0.06), (0.07, -0.3, 0.06), r['brass'])
    m.finish(col, mat)
    # The rotary handle: a hub and a bar pointing up at 0, turned about x (+45 to I, at the left; -45 to II).
    h = Part('handle')
    cylinder(h, 'x', (0.195, -0.02, -0.12), 0.05, 0.02, r['lever'], r['lever'], sides=12)
    h.box((0.215, -0.07, -0.142), (0.255, 0.07, -0.098), r['red'], faces='XyYzZ')
    h.box((0.255, 0.03, -0.128), (0.256, 0.062, -0.112), r['white'], faces='X')
    h.finish(col, mat)
    for name, colour, z in (('ledprimary', 'blue', 0.24), ('ledbackup', 'yellow', 0.16)):
        p = Part(name)
        led(p, r, colour, -0.04, z)
        p.finish(col, mat)


def mppt(col, mat, r, back):
    m = Part('case')
    rail(m, r, -0.3, 0.3)
    module(m, r, -0.27, 0.27, r['mpptface'], 5)
    # The heatsink along its top.
    for k in range(11):
        z = -0.25 + k * 0.047
        m.box((0.02, 0.25, z), (0.105, 0.3, z + 0.018), r['fin'], faces='xXYzZ')
    lugs(m, r, 0.28, {'front': 'solar', 'back': back, 'left': 'signal_out', 'right': 'negative'})
    m.finish(col, mat)
    for name, colour, z in (('ledsun', 'amber', -0.04), ('ledcharge', 'green', -0.09), ('ledfull', 'blue', -0.14)):
        p = Part(name)
        led(p, r, colour, 0.04, z)
        p.finish(col, mat)


def scope(col, mat, r):
    s = SCOPE
    m = Part('case')
    m.box((0.0, -0.36, -0.48), (0.03, 0.4, 0.48), r['moddark'], faces='XyYzZ')
    m.box((0.03, -0.32, -0.45), (0.25, 0.36, 0.45), r['case'], faces='XyYzZ', rects={'X': r['scopefront']})
    m.box((0.25, s['y0'] - 0.03, s['z0'] - 0.03), (0.258, s['y1'] + 0.03, s['z1'] + 0.03), r['bezel'], faces='XyYzZ')
    m.box((0.258, s['y0'], s['z0']), (0.26, s['y1'], s['z1']), r['screen'], faces='X')
    for z in (-0.25, -0.36):
        for y in (0.2, 0.08, -0.04):
            cylinder(m, 'x', (0.25, y, z), 0.032, 0.035, r['knob'], r['knob'], sides=10)
            m.box((0.285, y + 0.008, z - 0.004), (0.286, y + 0.03, z + 0.004), r['cap'], faces='X')
    cylinder(m, 'x', (0.25, -0.2, -0.36), 0.025, 0.04, r['yellow'], r['knob'], sides=10)
    cylinder(m, 'x', (0.25, -0.2, -0.25), 0.025, 0.04, r['ch2'], r['knob'], sides=10)
    m.box((0.25, 0.28, -0.32), (0.262, 0.32, -0.26), r['cap'], faces='XyYzZ')
    # The probes' lugs, as before: channel 1 at the front (-z), channel 2 at the back.
    m.box((0.0, -0.06, -0.55), (0.07, 0.06, -0.48), r['brass'])
    m.box((0.0, -0.06, 0.48), (0.07, 0.06, 0.55), r['brass'])
    m.finish(col, mat)
    p = Part('ledpower')
    p.box((0.25, 0.285, -0.41), (0.262, 0.315, -0.38), r['green'], faces='XyYzZ')
    p.finish(col, mat)


def write_txt(path, folder):
    head = '# Made by script/blender_models/switchgear.py'
    lines = {
        'protectionrelay': ['o lever', 'f originX 0.1900', 'f originY 0.0000', 'f originZ -0.1600',
                            'f alphaOff -30', 'f alphaOn 30', 'f speed 0.08'],
        'transferswitch': ['o handle', 'f originX 0.1950', 'f originY -0.0200', 'f originZ -0.1200',
                           'f alphaPrimary 45', 'f alphaOff 0', 'f alphaBackup -45', 'f speed 0.06'],
    }.get(folder, [])
    open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join([head] + lines) + '\n')


# ---------------------------------------------------------------- Blender

def fresh_collection(scene, name):
    old = bpy.data.collections.get(name)
    if old is not None:
        for o in list(old.objects):
            bpy.data.objects.remove(o, do_unlink=True)
        bpy.data.collections.remove(old)
    col = bpy.data.collections.new(name)
    scene.collection.children.link(col)
    return col


def build(out_dir=MODEL_ROOT, scene_name='ELN Switchgear'):
    from mathutils import Matrix
    scene = bpy.data.scenes.get(scene_name) or bpy.data.scenes.new(scene_name)
    demo = fresh_collection(scene, 'switchgear_demo')
    out = {}
    for k, folder in enumerate(FOLDERS):
        c = Canvas(TEX, TEX)
        body = MPPT[folder][0] if folder in MPPT else (226, 228, 224)
        r = swatches(c, body)
        if folder == 'protectionrelay':
            paint_relay(c, r)
        elif folder == 'transferswitch':
            paint_ats(c, r)
        elif folder in MPPT:
            paint_mppt(c, r, *MPPT[folder][:3])
        else:
            paint_scope(c, r)
        os.makedirs(os.path.join(out_dir, folder), exist_ok=True)
        img = c.save(folder + '.png', os.path.join(out_dir, folder, folder + '.png'))
        write_txt(os.path.join(out_dir, folder, folder + '.txt'), folder)
        mat = material('swg_' + folder, img)
        col = fresh_collection(scene, folder + '_parts')
        if folder == 'protectionrelay':
            relay(col, mat, r)
        elif folder == 'transferswitch':
            ats(col, mat, r)
        elif folder in MPPT:
            mppt(col, mat, r, MPPT[folder][3])
        else:
            scope(col, mat, r)
        col.hide_viewport = True
        # As on a wall: the mod's x toward the viewer (-Y), +y up, -z to the right (+X).
        view = Matrix(((1, 0, 0), (0, 0, -1), (0, 1, 0))).to_4x4()
        for o in col.objects:
            d = bpy.data.objects.new('demo_' + folder + '_' + o['part'], o.data)
            demo.objects.link(d)
            d.matrix_world = Matrix.Translation(((k % 3) * 1.3, 0, 0.6 + (k // 3) * -1.1)) @ view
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
