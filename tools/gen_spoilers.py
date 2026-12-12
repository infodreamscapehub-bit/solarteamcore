#!/usr/bin/env python3
"""Spoilere fVehicle ca modele JSON (in locul modelelor GeckoLib EGK, care existau doar criptat).
Rulare: python3 tools/gen_spoilers.py   -> models/item/spoiler_*.json + textures/model/spoiler.png
Baza spoilerului e in (8, 8, 8) (acolo il pune pozitia "spoiler" din proprietatile masinii); aripa se intinde pe x 0..16.
Fetele aripii au tintindex 0, deci iau culoarea masinii; suportii sunt negri.
"""
import json, os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, '..', 'mod', 'src', 'main', 'resources', 'assets', 'fvehicle')

# textura 32x32: stanga-sus vopsea (alb, se coloreaza), dreapta-sus carbon, jos metal
im = Image.new('RGBA', (32, 32), (235, 236, 238, 255))
d = ImageDraw.Draw(im)
d.rectangle([0, 0, 15, 15], fill=(236, 238, 241, 255))
d.line([(0, 15), (15, 15)], fill=(200, 203, 208, 255))
for y in range(0, 16):
    for x in range(16, 32):
        c = 22 if ((x // 2 + y // 2) % 2) else 30
        im.putpixel((x, y), (c, c, c + 3, 255))
d.rectangle([0, 16, 31, 31], fill=(70, 74, 80, 255))
d.line([(0, 16), (31, 16)], fill=(120, 124, 130, 255))
os.makedirs(os.path.join(A, 'textures', 'model'), exist_ok=True)
im.save(os.path.join(A, 'textures', 'model', 'spoiler.png'))

PAINT, CARBON, METAL = [0, 0, 8, 8], [8, 0, 16, 8], [0, 8, 16, 16]


def box(f, t, uv, tint=False, rot=None):
    faces = {}
    for d_ in ('north', 'south', 'east', 'west', 'up', 'down'):
        fc = {'uv': uv, 'texture': '#0'}
        if tint:
            fc['tintindex'] = 0
        faces[d_] = fc
    e = {'from': f, 'to': t, 'faces': faces}
    if rot:
        e['rotation'] = rot
    return e


def strut(x, top):
    return box([x, 8, 7.4], [x + 0.9, top, 8.6], METAL)


def endplates(y1, y2, z1, z2):
    return [box([0, y1, z1], [0.5, y2, z2], CARBON), box([15.5, y1, z1], [16, y2, z2], CARBON)]


S = {}
S['spoiler_standard'] = [strut(3.5, 10.6), strut(11.6, 10.6), box([0, 10.6, 6.0], [16, 11.4, 10.0], PAINT, True)] + endplates(10.2, 11.9, 6.0, 10.0)
S['spoiler_1'] = [box([1, 8, 6.0], [15, 8.9, 10.0], PAINT, True), box([1, 8.9, 8.4], [15, 9.6, 10.0], PAINT, True), box([1, 9.6, 9.3], [15, 9.9, 10.0], CARBON)]
S['spoiler_2'] = [strut(3.6, 12.6), strut(11.5, 12.6), box([0, 12.6, 5.6], [16, 13.3, 10.4], CARBON),
                  box([0.5, 13.3, 9.0], [15.5, 13.9, 10.4], PAINT, True)] + endplates(11.8, 14.3, 5.2, 10.8)
S['spoiler_3'] = [strut(3.5, 10.4), strut(11.6, 10.4), box([0, 10.4, 6.2], [16, 11.0, 9.8], PAINT, True),
                  box([0, 12.0, 6.0], [16, 12.6, 10.0], PAINT, True)] + endplates(10.0, 13.2, 5.8, 10.2)
S['spoiler_4'] = [strut(2.8, 11.8), strut(12.3, 11.8),
                  box([0, 11.6, 5.4], [16, 12.3, 10.6], PAINT, True, {'angle': -22.5, 'axis': 'x', 'origin': [8, 12, 8]})] + endplates(10.6, 13.6, 5.0, 11.0)

DISPLAY = {
    'gui': {'rotation': [25, 215, 0], 'translation': [0, -2.5, 0], 'scale': [0.85, 0.85, 0.85]},
    'ground': {'translation': [0, -1, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'translation': [0, -2, 0], 'scale': [0.8, 0.8, 0.8]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 0, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -1, 0], 'scale': [0.4, 0.4, 0.4]},
}
for name, els in S.items():
    m = {'credit': 'FlowCity - spoiler (model propriu)', 'textures': {'0': 'fvehicle:model/spoiler', 'particle': 'fvehicle:model/spoiler'},
         'elements': els, 'display': DISPLAY}
    json.dump(m, open(os.path.join(A, 'models', 'item', name + '.json'), 'w'), indent=1)
    print('scris', name)
