#!/usr/bin/env python3
"""Targa medicala (model Blockbench propriu) in locul modelului GeckoLib EGK criptat.
Iesire: assets/eutility/models/entity/stretcher.json (textura comuna fvehicle:vehicle/flowrp/cars).
Coordonate: centrul rotilor (CASTER_CENTER) in x=8, z=8; lungimea pe axa z."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_cars import Car, TEX
c = Car('white')
L0, L1 = -7.0, 23.0          # lungime 30
X0, X1 = 2.0, 14.0           # latime 12
# roti (4) + picioare
for x in (X0 + 0.6, X1 - 1.6):
    for z in (L0 + 1.0, L1 - 2.0):
        c.box([x, 0, z], [x + 1.0, 1.6, z + 1.0], 'rubber', name='rotita')
        c.box([x + 0.25, 1.6, z + 0.25], [x + 0.75, 7.0, z + 0.75], 'chrome', name='picior')
# cadru
c.box([X0, 1.8, L0 + 1.2], [X1, 2.4, L0 + 1.8], 'steel', name='bara_jos')
c.box([X0, 1.8, L1 - 1.8], [X1, 2.4, L1 - 1.2], 'steel', name='bara_jos')
c.box([X0, 7.0, L0], [X1, 8.0, L1], 'steel', name='cadru')
for s in (X0, X1 - 0.5):
    c.box([s, 8.0, L0 + 2], [s + 0.5, 10.0, L1 - 2], 'chrome', name='balustrada')
# saltea + perna, partea de cap ridicata putin
c.box([X0 + 0.6, 8.0, L0 + 0.4], [X1 - 0.6, 9.4, L1 - 0.4], 'blue', faces={'up': 'blue'}, name='saltea')
c.box([X0 + 1.6, 9.4, L1 - 5.0], [X1 - 1.6, 10.2, L1 - 1.0], 'white', name='perna')
c.box([X0 + 0.8, 9.4, L0 + 1.0], [X1 - 0.8, 9.7, L0 + 9.0], 'white', name='patura')
# manere la capete
for z in (L0 - 1.2, L1):
    c.box([X0 + 1, 7.2, z], [X1 - 1, 7.8, z + 1.2], 'black', name='maner')
m = {'credit': 'FlowRP - targa medicala (model propriu)', 'textures': {'0': TEX, 'particle': TEX}, 'elements': c.els}
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'mod', 'src', 'main', 'resources', 'assets', 'eutility', 'models', 'entity', 'stretcher.json')
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(m, open(out, 'w'), indent=1)
print(out, len(c.els))
