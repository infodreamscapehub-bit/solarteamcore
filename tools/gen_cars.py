#!/usr/bin/env python3
"""Masini fVehicle ca modele Blockbench (JSON vanilla) proprii, CU INTERIOR, in locul modelelor GeckoLib EGK
(care existau doar criptat). Include si cele 10 masini sport (inainte in gen_sport.py, fara interior).

Rulare: python3 tools/gen_cars.py
  -> assets/fvehicle/models/vehicle/flowrp/<id>.json, textures/vehicle/flowrp/cars.png,
     vehicles/<id>.json (proprietatile, pornind mereu de la tools/cars_props_orig/<id>.json; rescalate daca
     modelul n-ar incapea in -16..32; busonul de benzina e lipit automat pe caroserie).

Forme originale, fara sigle de marca. Fetele 'paint' au tintindex 0 (iau culoarea masinii).
Coordonate: unitati de model fVehicle, fata spre +z, centrul in x=8, z=8; rotile vin din proprietati.
Geamurile laterale sunt deschise (randarea vehiculelor e cutout, fara transparenta), ca sa se vada interiorul:
scaune puse exact pe pozitiile locurilor din proprietati, bord, consola, tapiterie, plafon.
"""
import json, math, os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, '..', 'mod', 'src', 'main', 'resources', 'assets', 'fvehicle')
ORIG = os.path.join(HERE, 'cars_props_orig')
TEX = 'fvehicle:vehicle/flowrp/cars'

# ------------------------------------------------------------------ textura 64x64, celule 8x8 px (2x2 unitati UV)
CELLS = ['paint', 'glass', 'black', 'chrome', 'head', 'tail', 'carbon', 'amber',
         'mesh', 'vent', 'drl', 'interior', 'seat', 'carpet', 'dash', 'white',
         'red', 'blue', 'rubber', 'wood', 'ribbed', 'orange', 'yellow', 'shark',
         'belly', 'teeth', 'eye', 'gauge', 'green', 'steel', 'stripe', 'plate']


def cell(n):
    i = CELLS.index(n)
    return (i % 8) * 8, (i // 8) * 8


def make_texture():
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 255))
    d = ImageDraw.Draw(im)

    def fill(n, c):
        x, y = cell(n)
        d.rectangle([x, y, x + 7, y + 7], fill=c)
        return x, y

    x, y = cell('paint')
    for j in range(8):
        c = 250 - j * 3
        d.line([(x, y + j), (x + 7, y + j)], fill=(c, c, c, 255))
    x, y = fill('glass', (22, 28, 36, 255))
    d.line([(x + 5, y), (x + 1, y + 7)], fill=(70, 86, 104, 255))
    fill('black', (20, 22, 25, 255))
    x, y = cell('chrome')
    for j in range(8):
        c = 214 - abs(4 - j) * 14
        d.line([(x, y + j), (x + 7, y + j)], fill=(c, c, c + 6, 255))
    x, y = fill('head', (200, 215, 235, 255)); d.rectangle([x + 1, y + 2, x + 6, y + 5], fill=(252, 253, 255, 255))
    x, y = fill('tail', (165, 16, 22, 255)); d.rectangle([x + 1, y + 2, x + 6, y + 5], fill=(240, 50, 50, 255))
    x, y = cell('carbon')
    for j in range(8):
        for i in range(8):
            c = 30 if ((i + j) % 2) else 42
            im.putpixel((x + i, y + j), (c, c, c + 4, 255))
    fill('amber', (235, 140, 20, 255))
    x, y = fill('mesh', (14, 15, 17, 255))
    for i in range(0, 8, 2):
        d.line([(x + i, y), (x + i, y + 7)], fill=(50, 52, 56, 255))
    x, y = fill('vent', (18, 19, 22, 255))
    for j in range(1, 8, 2):
        d.line([(x, y + j), (x + 7, y + j)], fill=(62, 64, 68, 255))
    fill('drl', (255, 255, 255, 255))
    fill('interior', (44, 42, 40, 255))
    x, y = fill('seat', (58, 56, 54, 255))
    d.line([(x, y + 3), (x + 7, y + 3)], fill=(40, 38, 37, 255)); d.line([(x + 3, y), (x + 3, y + 7)], fill=(40, 38, 37, 255))
    x, y = fill('carpet', (34, 33, 32, 255))
    for i in range(0, 8, 2):
        im.putpixel((x + i, y + (i * 3) % 8), (44, 43, 42, 255))
    x, y = fill('dash', (30, 30, 32, 255))
    fill('white', (236, 238, 240, 255))
    fill('red', (196, 24, 30, 255))
    x, y = fill('blue', (30, 80, 230, 255)); d.rectangle([x + 2, y + 2, x + 5, y + 5], fill=(120, 170, 255, 255))
    fill('rubber', (16, 16, 18, 255))
    x, y = fill('wood', (120, 84, 50, 255))
    for j in (2, 5):
        d.line([(x, y + j), (x + 7, y + j)], fill=(96, 66, 40, 255))
    x, y = fill('ribbed', (178, 64, 34, 255))
    for i in range(0, 8, 2):
        d.line([(x + i, y), (x + i, y + 7)], fill=(140, 48, 24, 255))
    fill('orange', (240, 120, 20, 255))
    fill('yellow', (240, 200, 30, 255))
    x, y = fill('shark', (104, 118, 132, 255))
    for i in range(0, 8, 3):
        im.putpixel((x + i, y + 1), (116, 130, 144, 255))
    fill('belly', (226, 228, 222, 255))
    x, y = fill('teeth', (150, 20, 30, 255))
    for i in range(0, 8, 2):
        d.polygon([(x + i, y), (x + i + 1, y), (x + i + 0.5, y + 4)], fill=(250, 250, 245, 255))
        d.polygon([(x + i + 1, y + 7), (x + i + 2, y + 7), (x + i + 1.5, y + 3)], fill=(250, 250, 245, 255))
    x, y = fill('eye', (250, 250, 250, 255)); d.rectangle([x + 2, y + 2, x + 5, y + 5], fill=(10, 10, 12, 255))
    x, y = fill('gauge', (16, 16, 18, 255))
    d.ellipse([x, y + 1, x + 3, y + 4], outline=(90, 200, 255, 255)); d.ellipse([x + 4, y + 1, x + 7, y + 4], outline=(90, 200, 255, 255))
    fill('green', (40, 140, 70, 255))
    x, y = cell('steel')
    for j in range(8):
        c = 150 - j * 4
        d.line([(x, y + j), (x + 7, y + j)], fill=(c, c + 2, c + 6, 255))
    x, y = fill('stripe', (196, 24, 30, 255)); d.rectangle([x, y + 3, x + 7, y + 4], fill=(240, 200, 30, 255))
    x, y = fill('plate', (240, 240, 236, 255)); d.rectangle([x, y, x + 1, y + 7], fill=(30, 60, 170, 255))
    os.makedirs(os.path.join(A, 'textures', 'vehicle', 'flowrp'), exist_ok=True)
    im.save(os.path.join(A, 'textures', 'vehicle', 'flowrp', 'cars.png'))


def uv(mat):
    x, y = cell(mat)
    u, v = x / 4, y / 4
    return [u + 0.2, v + 0.2, u + 1.8, v + 1.8]


DIRS = ('north', 'south', 'east', 'west', 'up', 'down')


class Car:
    def __init__(self, paint='paint'):
        self.els = []
        self.paint = paint   # materialul caroseriei ('paint' = colorabil)

    def box(self, f, t, mat=None, faces=None, name=None, rot=None):
        mat = mat or self.paint
        if t[0] - f[0] < 0.01 or t[1] - f[1] < 0.01 or t[2] - f[2] < 0.01:
            return
        fs = {}
        for d in DIRS:
            m = faces[d] if faces is not None and d in faces else mat
            if m is None:
                continue
            if m == 'P':
                m = self.paint
            fc = {'uv': uv(m), 'texture': '#0'}
            if m == 'paint':
                fc['tintindex'] = 0
            fs[d] = fc
        e = {'from': [round(v, 3) for v in f], 'to': [round(v, 3) for v in t], 'faces': fs}
        if name:
            e['name'] = name
        if rot:
            e['rotation'] = rot
        self.els.append(e)


def lerp(pts, z):
    if z <= pts[0][0]:
        return pts[0][1]
    for (z1, v1), (z2, v2) in zip(pts, pts[1:]):
        if z1 <= z <= z2:
            return v1 + (v2 - v1) * (z - z1) / (z2 - z1 or 1)
    return pts[-1][1]


def seat_geo(c, x, z, ytop, w=2.2, back=6.0, mat='seat', bench=False):
    """Scaun cu fata spre +z; ytop = partea de sus a sezutului (unde sta jucatorul)."""
    y0 = ytop - 1.3
    c.box([x - w, y0, z - 2.0], [x + w, ytop, z + 2.2], mat, name='sezut')
    c.box([x - w, y0, z - 3.0], [x + w, ytop + back, z - 2.0], mat, name='spatar')
    if not bench:
        c.box([x - w * 0.55, ytop + back, z - 2.9], [x + w * 0.55, ytop + back + 1.5, z - 2.1], mat, name='tetiera')


# ------------------------------------------------------------------ autoturism generic (sedan/hatch/suv/van/pickup/coupe)
def build(spec, wh, seats):
    c = Car(spec.get('paint', 'paint'))
    P = c.paint
    zf_w, zr_w, wy, r = wh['zf'], wh['zr'], wh['wy'], wh['r']
    wheel_z = wh['all_z']
    zF = 8 + zf_w + r + spec['front_oh']
    zR = 8 + zr_w - r - spec['rear_oh']
    hw = spec['hw']
    bottom = wy - r * spec.get('sill', 0.45)
    L = zF - zR
    top_pts = [(zR + f * L, wy + h) for f, h in spec['top']]
    cab = spec['cabin']           # (f_parbriz_baza, f_plafon_fata, f_plafon_spate, f_luneta_baza, inaltime_plafon, semi-latime)
    zws, zrf, zrr, zrb = [zR + f * L for f in cab[:4]]
    yroof = wy + cab[4]
    hwc = cab[5]
    taper = spec.get('taper', 1.5)
    wall = 0.7
    bed = spec.get('bed')          # pickup: bena in spatele cabinei
    utv = spec.get('utv')
    floor_y = bottom + 0.9
    yb_ws = lerp(top_pts, zws)
    # podea: sub cel mai jos scaun
    if seats:
        floor_y = min(floor_y, min(s[1] for s in seats) - 1.6)
    z = zR
    while z < zF - 1e-6:
        z2 = min(zF, z + 1.0)
        zm = (z + z2) / 2
        top = lerp(top_pts, zm)
        e = min(zm - zR, zF - zm)
        h = hw - max(0.0, taper - e * 0.6) if e < taper / 0.6 else hw
        bot = bottom
        for zw in wheel_z:
            dz = abs(zm - (8 + zw))
            ra = r + 0.8
            if dz < ra:
                bot = max(bot, wy + math.sqrt(ra * ra - dz * dz) * 0.92)
        if bot > top - 0.6:
            bot = top - 0.6
        in_cab = zrb - 0.01 <= zm <= zws - 0.6 and not spec.get('closed_cabin')
        in_bed = bed and zm < zrb - 0.6 and zm > zR + 0.8
        if in_cab or in_bed:
            # pereti laterali (usi) + podea: interiorul se vede prin geamurile deschise
            fy = floor_y if in_cab else wy + r * 0.55
            fy = max(fy, bot + 0.1) if bot > fy else fy
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * h, 8 + s * (h - wall)))
                c.box([x0, bot, z], [x1, top, z2], P,
                      faces={('west' if s > 0 else 'east'): 'interior' if in_cab else P, 'up': P}, name='usa' if in_cab else 'perete_bena')
            c.box([8 - h + wall, bot, z], [8 + h - wall, fy, z2], P,
                  faces={'up': 'carpet' if in_cab else ('wood' if bed == 'wood' else 'black')}, name='podea')
        else:
            c.box([8 - h, bot, z], [8 + h, top, z2], P, name='caroserie')
        # cabina (geamuri)
        if zrb <= zm <= zws and not utv:
            if zm > zrf:
                ct = lerp([(zrf, yroof), (zws, top)], zm); region = 'ws'
            elif zm >= zrr:
                ct = yroof; region = 'roof'
            else:
                ct = lerp([(zrb, top), (zrr, yroof)], zm); region = 'rear'
            ch = hwc - (0.5 if region != 'roof' else 0.0)
            if region != 'roof' and ct > top + 0.2:
                rg = spec.get('rear_glass', True)
                g = 'glass' if region == 'ws' or rg else P
                c.box([8 - ch, top, z], [8 + ch, ct, z2], P,
                      faces={'east': P, 'west': P, 'up': g,
                             'south': g if region == 'ws' else P, 'north': g if region == 'rear' else 'interior',
                             'down': 'interior'}, name='parbriz' if region == 'ws' else 'luneta')
        z = z2
    if not utv:
        # plafon + stalpi B/C
        c.box([8 - hwc - 0.05, yroof - 0.4, zrr], [8 + hwc + 0.05, yroof, zrf], P, faces={'down': 'interior'}, name='plafon')
        for pf in spec.get('pillars', [0.5]):
            zp = zrr + (zrf - zrr) * pf
            yb = lerp(top_pts, zp)
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * (hwc + 0.05), 8 + s * (hwc - 0.55)))
                c.box([x0, yb, zp - 0.45], [x1, yroof - 0.4, zp + 0.45], P, name='stalp')
        if spec.get('closed_cabin'):
            # dubita de marfa: geamuri doar la cabina sofer; restul plin
            zc = spec['closed_cabin']
            zcut = zR + zc * L
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * (hwc + 0.06), 8 + s * (hwc - 0.5)))
                c.box([x0, lerp(top_pts, zcut) - 0.1, zrr], [x1, yroof - 0.35, zcut], P, faces={'west' if s > 0 else 'east': 'interior'}, name='panou_marfa')
    else:
        # UTV: cadru tubular (ruloul) in loc de caroserie inchisa
        yb = lerp(top_pts, zws)
        for zp in (zrf, zrr):
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * hwc, 8 + s * (hwc - 0.7)))
                c.box([x0, lerp(top_pts, zp), zp - 0.35], [x1, yroof, zp + 0.35], 'black', name='rulou')
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * hwc, 8 + s * (hwc - 0.7)))
            c.box([x0, yroof - 0.7, zrr], [x1, yroof, zrf], 'black', name='rulou')
        c.box([8 - hwc, yroof - 0.7, zrf - 0.7], [8 + hwc, yroof, zrf], 'black', name='rulou')
        c.box([8 - hwc, yroof - 0.7, zrr], [8 + hwc, yroof, zrr + 0.7], 'black', name='rulou')
        c.box([8 - hwc + 0.4, yroof - 0.3, zrr + 0.6], [8 + hwc - 0.4, yroof, zrf - 0.6], 'black', faces={'down': 'interior'}, name='acoperis')
        c.box([8 - hwc + 0.6, yb, zws - 0.6], [8 + hwc - 0.6, yb + 3.0, zws], 'mesh', name='plasa_fata')
    # ------------------------------------------------ interior
    if not spec.get('no_interior'):
        yb = lerp(top_pts, zws)
        dash_top = yb + (0.5 if not utv else 1.5)
        c.box([8 - hwc + 0.6, floor_y, zws - 2.6], [8 + hwc - 0.6, dash_top, zws - 0.2], 'dash',
              faces={'up': 'dash', 'north': 'dash', 'south': None, 'down': None}, name='bord')
        c.box([8 - hwc + 1.0, dash_top - 1.4, zws - 2.65], [8 - hwc + 4.6, dash_top - 0.4, zws - 2.6], 'gauge', name='ceasuri')
        c.box([8 + hwc - 4.6, dash_top - 1.4, zws - 2.65], [8 + hwc - 1.0, dash_top - 0.4, zws - 2.6], 'gauge', name='ceasuri')
        front = [s for s in seats if s[2] >= max(q[2] for q in seats) - 1.5] if seats else []
        if front:
            fz = front[0][2]
            c.box([7.2, floor_y, fz - 1.0], [8.8, min(front[0][1], dash_top) - 0.2, zws - 2.6], 'interior', name='consola')
            c.box([7.8, min(front[0][1], dash_top) - 0.2, fz + 2.0], [8.2, min(front[0][1], dash_top) + 1.0, fz + 2.4], 'chrome', name='schimbator')
        for (sx, sy, sz) in seats:
            zz = max(zrb + 3.2, min(zws - 4.0, sz)) if not bed else sz
            if bed and sz < zrb:      # loc in bena: bancheta simpla
                seat_geo(c, sx, sz, sy, w=2.0, back=2.5, mat='seat', bench=True)
                continue
            seat_geo(c, sx, zz, sy, w=min(2.4, hwc / 2 - 0.4), back=min(6.0, (yroof - sy) - 2.2) if not utv else 5.0)
        # peretele din spatele locurilor (portbagaj / bena)
        if not spec.get('van'):
            c.box([8 - hw + wall, floor_y, zrb - 0.6], [8 + hw - wall, lerp(top_pts, zrb), zrb + 0.1], 'interior',
                  faces={'north': P if bed else 'interior'}, name='perete_spate')
    # ------------------------------------------------ exterior: faruri, grila, stopuri, oglinzi
    zf_top = lerp(top_pts, zF - 0.5)
    hl = spec.get('head', (0.9, 3.0, 1.0))
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * (hw - 0.6 - hl[1]), 8 + s * (hw - 0.6)))
        c.box([x0, zf_top - hl[0] - hl[2], zF - 0.8], [x1, zf_top - hl[0], zF + 0.05], 'head', faces={'down': None}, name='far')
        c.box([x0, zf_top - hl[0] - hl[2] - 0.3, zF - 0.2], [x1, zf_top - hl[0] - hl[2], zF + 0.08], 'drl', name='drl')
    gw, gh = spec.get('grille_w', 6.0), spec.get('grille_h', 1.6)
    gy = bottom + spec.get('grille_y', 1.0)
    c.box([8 - gw / 2, gy, zF - 0.6], [8 + gw / 2, gy + gh, zF + 0.06], spec.get('grille_mat', 'mesh'), name='grila')
    if spec.get('horseshoe'):
        c.box([7.0, gy + gh * 0.2, zF - 0.4], [9.0, zf_top - 0.6, zF + 0.1], 'chrome', name='grila_centrala')
    c.box([8 - hw + 0.4, bottom - 0.25, zF - 2.0], [8 + hw - 0.4, bottom, zF + 0.3], spec.get('lip', 'carbon'), name='buza')
    zr_top = lerp(top_pts, zR + 0.5)
    tl = spec.get('tail', (0.6, 3.2, 0.8, False))
    if tl[3]:
        c.box([8 - hw + 0.5, zr_top - tl[0] - tl[2], zR - 0.06], [8 + hw - 0.5, zr_top - tl[0], zR + 0.6], 'tail', faces={'up': None, 'down': None}, name='stop_bara')
    else:
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw - 0.6 - tl[1]), 8 + s * (hw - 0.6)))
            c.box([x0, zr_top - tl[0] - tl[2], zR - 0.06], [x1, zr_top - tl[0], zR + 0.6], 'tail', faces={'up': None, 'down': None}, name='stop')
    c.box([8 - hw + 1.0, bottom - 0.2, zR - 0.08], [8 + hw - 1.0, bottom + spec.get('diff_h', 1.2), zR + 1.4], spec.get('rear_bumper', 'vent'), name='bara_spate')
    c.box([8 - 1.6, bottom + spec.get('diff_h', 1.2) + 0.3, zR - 0.1], [8 + 1.6, bottom + spec.get('diff_h', 1.2) + 1.3, zR], 'plate', name='numar')
    for x in spec.get('exhaust', [6.0]):
        c.box([x - 0.5, bottom + 0.4, zR - 0.4], [x + 0.5, bottom + 1.2, zR + 0.4], 'chrome', name='evacuare')
    if not utv:
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * hwc, 8 + s * (hwc + 1.6)))
            c.box([x0, yb_ws + 0.6, zws - 1.4], [x1, yb_ws + 1.6, zws - 0.4], P, faces={'north': 'glass'}, name='oglinda')
    # ------------------------------------------------ extra pe tip
    if spec.get('wing'):
        kind, hgt, chord, width = spec['wing']
        y0 = lerp(top_pts, zR + 2.5)
        if kind == 'lip':
            c.box([8 - width / 2, y0, zR + 0.1], [8 + width / 2, y0 + hgt, zR + 0.1 + chord], P, name='eleron')
        else:
            for x in (8 - width * 0.28, 8 + width * 0.28):
                c.box([x - 0.35, y0, zR + 0.3 + chord * 0.3], [x + 0.35, y0 + hgt, zR + 0.3 + chord * 0.6], 'carbon', name='suport_eleron')
            c.box([8 - width / 2, y0 + hgt, zR + 0.3], [8 + width / 2, y0 + hgt + 0.6, zR + 0.3 + chord], 'carbon' if kind == 'race' else P, name='eleron')
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * width / 2, 8 + s * (width / 2 - 0.3)))
                c.box([x0, y0 + hgt - 0.8, zR], [x1, y0 + hgt + 1.4, zR + chord + 0.6], 'carbon', name='placa_eleron')
    if spec.get('side_intake'):
        zi1, zi2 = zR + spec['side_intake'][0] * L, zR + spec['side_intake'][1] * L
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw - 0.3), 8 + s * (hw + 0.06)))
            c.box([x0, bottom + 1.2, zi1], [x1, lerp(top_pts, (zi1 + zi2) / 2) - 0.8, zi2], 'mesh', name='priza_laterala')
    if spec.get('engine_vents'):
        z1, z2 = zR + spec['engine_vents'][0] * L, zR + spec['engine_vents'][1] * L
        y = lerp(top_pts, (z1 + z2) / 2)
        c.box([8 - hwc + 0.6, y, z1], [8 + hwc - 0.6, y + 0.12, z2], 'vent', faces={'down': None}, name='fante_motor')
    if spec.get('hood_vents'):
        z1, z2 = zR + spec['hood_vents'][0] * L, zR + spec['hood_vents'][1] * L
        y = lerp(top_pts, (z1 + z2) / 2)
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * 1.2, 8 + s * 4.0))
            c.box([x0, y, z1], [x1, y + 0.1, z2], 'vent', faces={'down': None}, name='fante_capota')
    if spec.get('roof_fin'):
        c.box([7.6, yroof, zrr - 0.5], [8.4, yroof + 1.6, zrf - 1.0], P, name='aripioara')
    if spec.get('spare'):
        y = (bottom + lerp(top_pts, zR + 0.5)) / 2 + 1
        c.box([8 - 3.2, y - 3.2, zR - 1.6], [8 + 3.2, y + 3.2, zR - 0.06], 'rubber', name='roata_rezerva')
        c.box([8 - 1.6, y - 1.6, zR - 1.7], [8 + 1.6, y + 1.6, zR - 1.6], 'steel', name='janta_rezerva')
    if spec.get('roof_rack'):
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hwc - 0.3), 8 + s * (hwc - 1.0)))
            c.box([x0, yroof, zrr + 0.5], [x1, yroof + 0.7, zrf - 0.5], 'black', name='bare_plafon')
    if spec.get('lightbar'):
        lb = spec['lightbar']
        c.box([8 - hwc + 1.2, yroof, zrf - 3.2], [8, yroof + 1.0, zrf - 1.6], lb[0], name='girofar')
        c.box([8, yroof, zrf - 3.2], [8 + hwc - 1.2, yroof + 1.0, zrf - 1.6], lb[1], name='girofar')
    if spec.get('side_stripe'):
        mat, yfrac = spec['side_stripe']
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * hw, 8 + s * (hw + 0.06)))
            y = bottom + (lerp(top_pts, 8) - bottom) * yfrac
            c.box([x0, y, zR + 1], [x1, y + 1.0, zF - 1], mat, name='banda')
    if spec.get('shark'):
        # aripioara dorsala, coada, dinti, ochi, branhii
        zc = (zrf + zrr) / 2
        for k in range(6):
            c.box([7.5, yroof + k * 0.9, zc - 3.0 + k * 0.7], [8.5, yroof + (k + 1) * 0.9, zc + 1.6 - k * 0.45], 'shark', name='aripioara_dorsala')
        yt = lerp(top_pts, zR + 1)
        for k in range(5):
            c.box([7.5, yt + k * 0.9, zR - 0.8 - k * 0.6], [8.5, yt + (k + 1) * 0.9, zR + 1.2 - k * 0.6], 'shark', name='coada')
        c.box([8 - gw / 2 - 1, gy - 0.2, zF - 0.5], [8 + gw / 2 + 1, gy + gh + 0.4, zF + 0.1], 'teeth', name='dinti')
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw - 0.4), 8 + s * (hw + 0.05)))
            c.box([x0, zf_top - 2.2, zF - 4.0], [x1, zf_top - 1.0, zF - 2.8], 'eye', name='ochi')
            for k in range(3):
                c.box([x0, zf_top - 3.0, zF - 6.5 - k * 0.9], [x1, zf_top - 0.8, zF - 6.2 - k * 0.9], 'black', name='branhie')
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * hw, 8 + s * (hw + 2.4)))
            c.box([x0, bottom + 1.0, zws - 3.0], [x1, bottom + 1.6, zws + 1.0], 'shark', name='aripioara_laterala')
    return c, (zR, zF, top_pts, bottom, hw)


# ------------------------------------------------------------------ camion cu cabina avansata + suprastructura
def build_truck(spec, wh, seats):
    c = Car(spec.get('paint', 'paint'))
    P = c.paint
    zf_w, zr_w, wy, r = wh['zf'], wh['zr'], wh['wy'], wh['r']
    zF = 8 + zf_w + r + spec['front_oh']
    zR = 8 + zr_w - r - spec['rear_oh']
    hw = spec['hw']
    cab_len = spec.get('cab_len', 12.0)
    zcb = zF - cab_len
    ybot = wy - r * 0.2
    ybelt = wy + spec.get('belt', 9.0)
    yroof = wy + spec.get('roof', 16.0)
    # sasiu
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * 3.2, 8 + s * 4.6))
        c.box([x0, wy + r * 0.2, zR + 0.5], [x1, wy + r * 0.2 + 1.6, zcb + 1], 'black', name='sasiu')
    floor_y = min(s[1] for s in seats) - 1.6 if seats else ybot + 2
    # cabina: pereti, podea, bord, plafon, parbriz vertical
    wall = 0.7
    z = zcb
    while z < zF - 1e-6:
        z2 = min(zF, z + 1.0)
        zm = (z + z2) / 2
        bot = ybot
        dz = abs(zm - (8 + zf_w))
        if dz < r + 0.8:
            bot = max(bot, wy + math.sqrt((r + 0.8) ** 2 - dz * dz) * 0.92)
        if zm < zF - 2.6:
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * hw, 8 + s * (hw - wall)))
                c.box([x0, bot, z], [x1, ybelt, z2], P, faces={('west' if s > 0 else 'east'): 'interior'}, name='usa')
            c.box([8 - hw + wall, bot, z], [8 + hw - wall, max(floor_y, bot + 0.1), z2], P, faces={'up': 'carpet'}, name='podea')
        else:
            c.box([8 - hw, bot, z], [8 + hw, ybelt, z2], P, name='fata_cabina')
        z = z2
    c.box([8 - hw + 0.3, ybelt, zF - 0.9], [8 + hw - 0.3, yroof - 0.6, zF - 0.4], 'glass', faces={'east': P, 'west': P, 'north': 'interior'}, name='parbriz')
    c.box([8 - hw, ybelt, zcb], [8 + hw, yroof, zcb + 0.8], P, faces={'south': 'interior'}, name='perete_spate_cabina')
    c.box([8 - hw, yroof - 0.6, zcb], [8 + hw, yroof, zF], P, faces={'down': 'interior'}, name='plafon')
    for zp in (zF - 0.4, zcb + (zF - zcb) * 0.45):
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * hw, 8 + s * (hw - 0.6)))
            c.box([x0, ybelt, zp - 0.7], [x1, yroof - 0.6, zp], P, name='stalp')
    c.box([8 - hw + 0.6, floor_y, zF - 3.2], [8 + hw - 0.6, ybelt + 0.6, zF - 0.9], 'dash', faces={'south': None}, name='bord')
    c.box([8 - hw + 1.2, ybelt - 0.8, zF - 3.25], [8 - hw + 5.0, ybelt + 0.2, zF - 3.2], 'gauge', name='ceasuri')
    for (sx, sy, sz) in seats:
        seat_geo(c, sx, max(zcb + 3.2, min(zF - 4.4, sz)), sy, w=2.3, back=min(6.0, yroof - sy - 2.0))
    # fata: grila, faruri, bara, oglinzi mari, parasolar
    c.box([8 - hw + 1.5, ybot + 1.2, zF - 0.1], [8 + hw - 1.5, ybelt - 1.2, zF + 0.1], 'mesh', name='grila')
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * (hw - 0.4), 8 + s * (hw - 3.4)))
        c.box([x0, ybot + 0.4, zF - 0.4], [x1, ybot + 1.6, zF + 0.15], 'head', name='far')
        x0, x1 = sorted((8 + s * hw, 8 + s * (hw + 2.2)))
        c.box([x0, ybelt + 1.0, zF - 2.0], [x1, ybelt + 1.4, zF - 1.6], 'black', name='brat_oglinda')
        x0, x1 = sorted((8 + s * (hw + 1.8), 8 + s * (hw + 2.6)))
        c.box([x0, ybelt + 0.2, zF - 2.0], [x1, ybelt + 3.6, zF - 1.2], 'black', faces={'north': 'glass'}, name='oglinda')
    c.box([8 - hw - 0.2, ybot - 0.6, zF - 1.0], [8 + hw + 0.2, ybot + 0.4, zF + 0.5], 'steel', name='bara_fata')
    c.box([8 - hw + 0.5, yroof, zF - 1.4], [8 + hw - 0.5, yroof + 0.5, zF + 0.2], 'black', name='parasolar')
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * (hw - 1.0), 8 + s * (hw - 2.6)))
        c.box([x0, yroof, zF - 2.0], [x1, yroof + 0.6, zF - 1.2], 'amber', name='lampa_plafon')
    # suprastructura
    kind = spec['body']
    zb1, zb0 = zcb - 0.6, zR
    ydeck = wy + r + 0.4
    if kind in ('box', 'garbage', 'container'):
        ytop = wy + spec.get('box_h', 17.0)
        mat = {'box': spec.get('box_mat', 'white'), 'garbage': spec.get('box_mat', 'green'), 'container': 'ribbed'}[kind]
        c.box([8 - hw - 0.3, ydeck, zb0], [8 + hw + 0.3, ytop, zb1], mat, name='bena')
        if kind == 'box':
            c.box([7.9, ydeck + 0.6, zb0 - 0.08], [8.1, ytop - 0.6, zb0], 'black', name='usi_spate')
            for y in (ydeck + 2, ytop - 2):
                for s in (-1, 1):
                    x0, x1 = sorted((8 + s * 6.0, 8 + s * 7.0))
                    c.box([x0, y, zb0 - 0.15], [x1, y + 0.6, zb0], 'steel', name='balama')
            c.box([8 - hw - 0.3, ytop, zb0], [8 + hw + 0.3, ytop + 0.3, zb1], 'steel', name='margine')
        elif kind == 'garbage':
            c.box([8 - hw + 0.5, ydeck - 1.4, zb0 - 3.2], [8 + hw - 0.5, ytop - 1.0, zb0], 'steel', name='compactor')
            c.box([8 - hw + 1.5, ydeck + 0.5, zb0 - 3.3], [8 + hw - 1.5, ytop - 4.0, zb0 - 3.2], 'black', name='gura')
            c.box([8 - hw + 0.5, ydeck - 1.0, zb0 - 3.4], [8 + hw - 0.5, ydeck - 0.4, zb0 - 2.8], 'stripe', name='treapta')
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * (hw + 0.3), 8 + s * (hw + 0.36)))
                c.box([x0, ydeck + 2, zb0 + 1], [x1, ydeck + 3, zb1 - 1], 'stripe', name='banda')
        else:
            for zz in (zb0 + 0.6, zb1 - 1.2):
                for s in (-1, 1):
                    x0, x1 = sorted((8 + s * (hw + 0.3), 8 + s * (hw - 0.9)))
                    c.box([x0, ydeck, zz], [x1, ytop, zz + 0.6], 'steel', name='colt_container')
            c.box([8 - hw - 0.5, ydeck - 0.8, zb0], [8 + hw + 0.5, ydeck, zb1], 'black', name='platforma')
    elif kind == 'flatbed':
        c.box([8 - hw - 0.4, ydeck - 0.8, zb0], [8 + hw + 0.4, ydeck, zb1], 'wood', faces={'down': 'black'}, name='platforma')
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw + 0.4), 8 + s * (hw - 0.4)))
            c.box([x0, ydeck, zb0], [x1, ydeck + 1.2, zb1], 'steel', name='parapet')
        c.box([8 - hw - 0.4, ydeck, zb1 - 0.8], [8 + hw + 0.4, ydeck + 6, zb1], 'steel', name='grilaj_cabina')
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * 3.0, 8 + s * 6.0))
            c.box([x0, ydeck - 0.6, zb0 - 4.0], [x1, ydeck - 0.2, zb0], 'steel', name='rampa')
    # spate: stopuri, aripi roti spate
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * (hw - 0.2), 8 + s * (hw - 2.8)))
        c.box([x0, wy + r * 0.2, zR - 0.1], [x1, wy + r * 0.2 + 1.0, zR + 0.4], 'tail', name='stop')
        x0, x1 = sorted((8 + s * (hw - 1.4), 8 + s * (hw + 0.2)))
        zw = 8 + zr_w
        c.box([x0, wy + r + 0.2, zw - r - 1.0], [x1, wy + r + 0.6, zw + r + 1.0], 'black', name='aripa')
    c.box([8 - 1.6, wy + r * 0.2 + 1.2, zR - 0.1], [8 + 1.6, wy + r * 0.2 + 2.2, zR], 'plate', name='numar')
    # rezervor + evacuare verticala
    c.box([8 + 4.6, wy - 1.0, zcb - 6.0], [8 + hw, wy + 2.2, zcb - 1.0], 'steel', name='rezervor')
    c.box([8 - hw + 0.4, ybelt, zcb - 1.2], [8 - hw + 1.2, yroof + 2.0, zcb - 0.4], 'chrome', name='evacuare')
    return c, (zR, zF, None, ybot, hw)


# ------------------------------------------------------------------ tractor (UTB): capota ingusta, cabina deschisa pe roti mari
def build_tractor(spec, wh, seats):
    c = Car(spec.get('paint', 'paint'))
    P = c.paint
    zf = 8 + wh['zf']; zr = 8 + wh['zr_raw']
    rf, rr = wh['r'], wh['r_rear']
    wyf, wyr = wh['wy'], wh['wy_rear']
    xr = wh['x_rear']                         # marginea interioara a rotii spate
    hwh = spec.get('hood_hw', 3.6)
    yh0, yh1 = wyf + 0.6, wyr + rr * 0.35     # capota: jos / sus
    zcab = zr + rr * 0.55                     # fata cabinei
    zF = zf + rf + spec.get('front_oh', 1.6)
    # sasiu + capota + grila
    c.box([8 - 2.4, wyf - 0.6, zr - 2], [8 + 2.4, wyf + 1.4, zF - 1], 'black', name='sasiu')
    c.box([8 - hwh, yh0, zcab], [8 + hwh, yh1, zF], P, faces={'south': 'mesh'}, name='capota')
    c.box([8 - hwh - 0.1, yh1 - 1.6, zF - 0.3], [8 + hwh + 0.1, yh1 - 0.4, zF + 0.1], 'head', name='faruri')
    c.box([8 - hwh + 0.4, yh0 + 0.6, zF], [8 + hwh - 0.4, yh1 - 2.0, zF + 0.1], 'mesh', name='grila')
    for s_ in (-1, 1):
        x0, x1 = sorted((8 + s_ * hwh, 8 + s_ * (hwh + 0.06)))
        c.box([x0, yh0 + 1, zcab + 2], [x1, yh1 - 1, zF - 3], 'vent', name='fante')
    c.box([8 + 1.0, yh1, zF - 6], [8 + 2.0, yh1 + 6.0, zF - 5], 'black', name='evacuare')
    c.box([8 - 2.0, wyf - 0.6, zf - 0.8], [8 + 2.0, wyf + 0.6, zf + 0.8], 'black', name='punte_fata')
    c.box([8 - xr, wyr - 0.8, zr - 0.8], [8 + xr, wyr + 0.8, zr + 0.8], 'black', name='punte_spate')
    # platforma cabina, aripi peste rotile mari, cabina deschisa
    yfl = min(sq[1] for sq in seats) - 1.8 if seats else wyr
    zb = zr - rr * 0.9
    c.box([8 - xr, yfl - 0.6, zb], [8 + xr, yfl, zcab], 'steel', faces={'up': 'carpet'}, name='platforma')
    for s_ in (-1, 1):
        x0, x1 = sorted((8 + s_ * (xr - 0.2), 8 + s_ * (xr + wh['w_rear'] + 0.6)))
        c.box([x0, wyr + rr + 0.3, zr - rr - 0.6], [x1, wyr + rr + 0.9, zr + rr * 0.6], P, name='aripa')
        c.box([x0, wyr + rr * 0.3, zr + rr * 0.6 - 0.6], [x1, wyr + rr + 0.9, zr + rr * 0.6], P, name='aripa_fata')
    yroof = yfl + spec.get('cab_h', 17.0)
    for zp in (zb + 0.4, zcab - 0.4):
        for s_ in (-1, 1):
            x0, x1 = sorted((8 + s_ * (xr - 0.2), 8 + s_ * (xr - 0.9)))
            c.box([x0, yfl, zp - 0.35], [x1, yroof, zp + 0.35], 'black', name='stalp_cabina')
    c.box([8 - xr - 0.4, yroof, zb], [8 + xr + 0.4, yroof + 0.6, zcab + 0.6], P, faces={'down': 'interior'}, name='acoperis')
    c.box([8 - xr + 0.4, yfl + 7.5, zcab - 0.3], [8 + xr - 0.4, yroof - 0.4, zcab], 'glass', faces={'north': 'glass'}, name='parbriz')
    c.box([8 - 1.4, yfl, zcab - 3.0], [8 + 1.4, yfl + 5.5, zcab - 0.4], 'dash', name='coloana_volan')
    c.box([8 - 3.0, yfl + 4.5, zcab - 1.6], [8 - 1.4, yfl + 5.5, zcab - 0.4], 'gauge', name='ceasuri')
    for (sx, sy, sz) in seats:
        seat_geo(c, sx, max(zb + 3.2, min(zcab - 3.2, sz)), sy, w=2.4, back=4.5)
    for s_ in (-1, 1):
        x0, x1 = sorted((8 + s_ * (xr + 0.2), 8 + s_ * (xr + wh['w_rear'])))
        c.box([x0, wyr + rr + 0.9, zr - rr], [x1, wyr + rr + 1.4, zr - rr + 1.4], 'amber', name='lampa')
    c.box([8 - 3, wyr - 1.0, zb - 2.6], [8 + 3, wyr + 0.6, zb], 'steel', name='carlig')
    c.box([8 - 1.6, yfl + 1.0, zb - 0.1], [8 + 1.6, yfl + 2.0, zb], 'plate', name='numar')
    return c, (zb, zF, None, wyf, xr)


# ------------------------------------------------------------------ specificatii
# top: (fractie lungime 0=spate 1=fata, inaltime peste centrul rotii);
# cabin: (f_parbriz_baza, f_plafon_fata, f_plafon_spate, f_luneta_baza, inaltime_plafon, semi-latime cabina)
SPECS = {
    # ---- sport (aceleasi forme ca inainte, acum cu interior)
    'bugatti_chiron': dict(front_oh=4.0, rear_oh=3.6, hw=10.2, taper=2.4, horseshoe=True,
        top=[(0, 2.6), (0.08, 3.2), (0.3, 3.4), (0.55, 3.2), (0.8, 2.5), (0.95, 1.6), (1, 0.9)],
        cabin=(0.66, 0.53, 0.4, 0.22, 7.4, 7.0), engine_vents=(0.08, 0.28),
        tail=(0.3, 0, 0.6, True), wing=('lip', 0.35, 1.6, 15.0), exhaust=[7.0, 8.0, 9.0], grille_w=12.0, grille_h=1.8),
    'lamburghini_aventador': dict(front_oh=4.4, rear_oh=4.2, hw=10.4, taper=3.0,
        top=[(0, 2.4), (0.15, 3.0), (0.35, 3.2), (0.6, 3.1), (0.85, 2.0), (1, 0.6)],
        cabin=(0.68, 0.52, 0.36, 0.12, 6.6, 6.6), side_intake=(0.3, 0.45), engine_vents=(0.05, 0.3),
        tail=(0.3, 3.6, 0.6, False), wing=('wing', 0.9, 2.4, 14.0), exhaust=[8.0], grille_w=0.1, head=(0.6, 3.6, 0.6)),
    'porche_911_turbo_s': dict(front_oh=4.2, rear_oh=5.6, hw=9.8, taper=2.6,
        top=[(0, 3.6), (0.12, 4.2), (0.3, 4.6), (0.55, 4.2), (0.8, 3.4), (1, 2.4)],
        cabin=(0.62, 0.5, 0.36, 0.1, 8.6, 7.4), engine_vents=(0.03, 0.18),
        tail=(0.4, 0, 0.6, True), wing=('wing', 0.5, 2.2, 13.0), head=(0.4, 2.6, 1.8), grille_w=4.0),
    'porche_930': dict(front_oh=3.8, rear_oh=5.0, hw=10.0, taper=2.2,
        top=[(0, 3.8), (0.15, 4.4), (0.35, 4.6), (0.55, 4.0), (0.8, 3.4), (1, 2.6)],
        cabin=(0.62, 0.5, 0.36, 0.1, 9.0, 7.0), tail=(0.5, 0, 0.7, True), wing=('wing', 0.8, 3.0, 14.0),
        head=(0.3, 2.4, 2.4), grille_w=3.0, exhaust=[6.0]),
    'corvette_c7': dict(front_oh=4.6, rear_oh=3.8, hw=10.2, taper=2.6, hood_vents=(0.72, 0.84),
        top=[(0, 3.6), (0.15, 4.0), (0.35, 4.0), (0.55, 3.6), (0.8, 3.0), (1, 2.0)],
        cabin=(0.58, 0.48, 0.34, 0.2, 7.8, 7.2), tail=(0.4, 3.4, 0.7, False), wing=('lip', 0.4, 1.4, 16.0),
        exhaust=[7.0, 7.9, 8.1, 9.0], side_intake=(0.3, 0.38), head=(0.5, 3.6, 0.7)),
    'mercedes_amg_gt': dict(front_oh=4.4, rear_oh=3.6, hw=10.2, taper=2.6, hood_vents=(0.7, 0.86),
        top=[(0, 3.8), (0.15, 4.4), (0.3, 4.4), (0.52, 3.8), (0.8, 3.4), (1, 2.4)],
        cabin=(0.5, 0.42, 0.3, 0.12, 8.0, 7.2), tail=(0.4, 3.0, 0.7, False), wing=('lip', 0.5, 1.2, 15.0),
        grille_w=7.0, grille_h=2.6, head=(0.6, 3.4, 0.8)),
    'mercedes_amg_one': dict(front_oh=4.8, rear_oh=4.6, hw=10.2, taper=2.8, roof_fin=True,
        top=[(0, 2.8), (0.12, 3.4), (0.35, 3.6), (0.6, 3.2), (0.85, 2.2), (1, 1.0)],
        cabin=(0.66, 0.54, 0.4, 0.2, 7.2, 6.8), side_intake=(0.3, 0.42), engine_vents=(0.05, 0.3),
        tail=(0.3, 0, 0.5, True), wing=('race', 1.6, 2.4, 15.0), exhaust=[7.2, 8.8], grille_w=8.0, head=(0.5, 3.0, 0.6)),
    'bmw_m3_competition': dict(front_oh=4.4, rear_oh=5.2, hw=9.6, taper=2.0,
        top=[(0, 5.0), (0.12, 5.4), (0.3, 5.4), (0.65, 5.0), (0.85, 4.6), (1, 3.6)],
        cabin=(0.68, 0.58, 0.26, 0.16, 10.0, 7.6), pillars=[0.45], tail=(0.5, 3.0, 0.9, False), wing=('lip', 0.3, 1.0, 12.0),
        grille_w=4.6, grille_h=3.0, grille_y=1.6, head=(0.6, 3.0, 1.0), exhaust=[6.2, 7.0, 9.0, 9.8]),
    'bmw_m3_gtr': dict(front_oh=4.0, rear_oh=4.6, hw=10.2, taper=2.2,
        top=[(0, 4.6), (0.12, 5.0), (0.3, 5.0), (0.65, 4.6), (0.85, 4.2), (1, 3.2)],
        cabin=(0.66, 0.56, 0.3, 0.2, 9.6, 7.4), tail=(0.5, 2.6, 0.9, False), wing=('race', 2.0, 2.4, 16.0),
        grille_w=4.0, grille_h=2.4, grille_y=1.4, head=(0.6, 3.0, 0.9), exhaust=[9.6]),
    'audi_sport_e1': dict(front_oh=4.0, rear_oh=4.4, hw=9.6, taper=1.4,
        top=[(0, 5.0), (0.1, 5.2), (0.3, 5.2), (0.65, 5.0), (0.85, 4.8), (1, 4.2)],
        cabin=(0.66, 0.56, 0.3, 0.22, 10.6, 7.6), tail=(0.5, 3.2, 1.0, False), wing=('race', 1.4, 2.6, 15.0),
        grille_w=10.0, grille_h=1.8, grille_y=2.2, head=(0.5, 3.0, 1.2), exhaust=[5.6], hood_vents=(0.8, 0.9)),
    # ---- foste GeckoLib
    'dacia_1310': dict(front_oh=4.0, rear_oh=5.0, hw=9.6, taper=1.0, lip='black', rear_bumper='chrome',
        top=[(0, 5.4), (0.2, 5.6), (0.7, 5.4), (1, 4.8)], cabin=(0.68, 0.6, 0.3, 0.22, 11.6, 8.0), pillars=[0.48],
        tail=(0.4, 3.0, 1.4, False), head=(0.6, 2.6, 1.6), grille_w=10.0, grille_h=1.8, grille_y=2.6, grille_mat='chrome', exhaust=[5.0]),
    'dacia_1310_v2': dict(front_oh=3.6, rear_oh=4.6, hw=9.0, taper=1.0, lip='black', rear_bumper='chrome',
        top=[(0, 5.0), (0.2, 5.2), (0.7, 5.0), (1, 4.4)], cabin=(0.68, 0.6, 0.3, 0.22, 11.0, 7.6), pillars=[0.48],
        tail=(0.4, 2.8, 1.4, False), head=(0.6, 2.4, 1.6), grille_w=9.0, grille_h=1.8, grille_y=2.4, grille_mat='chrome', exhaust=[5.0]),
    'vw_polo_9n': dict(front_oh=3.2, rear_oh=2.6, hw=9.4, taper=1.6,
        top=[(0, 6.4), (0.2, 6.2), (0.65, 5.8), (1, 4.6)], cabin=(0.66, 0.56, 0.12, 0.02, 12.0, 8.0), pillars=[0.6],
        tail=(1.0, 2.4, 2.2, False), head=(0.4, 3.0, 1.4), grille_w=7.0, grille_h=1.2, grille_y=2.8, exhaust=[5.4]),
    'mercedes_amg_c63': dict(front_oh=4.6, rear_oh=5.2, hw=9.8, taper=2.0,
        top=[(0, 5.4), (0.15, 5.8), (0.35, 5.8), (0.65, 5.4), (0.85, 5.0), (1, 4.0)],
        cabin=(0.64, 0.55, 0.27, 0.17, 10.8, 7.8), pillars=[0.45], tail=(0.5, 3.4, 1.0, False), wing=('lip', 0.3, 1.0, 12.0),
        grille_w=6.0, grille_h=2.6, grille_y=1.6, head=(0.6, 3.4, 1.0), exhaust=[5.8, 6.8, 9.2, 10.2], hood_vents=(0.75, 0.88)),
    'mercedes_gle_63': dict(front_oh=3.8, rear_oh=3.6, hw=10.0, taper=2.0, sill=0.3, roof_rack=True,
        top=[(0, 7.0), (0.2, 7.2), (0.6, 7.0), (0.85, 6.6), (1, 5.6)],
        cabin=(0.68, 0.58, 0.08, 0.02, 14.0, 8.4), pillars=[0.4, 0.75], tail=(0.6, 3.6, 1.2, False),
        grille_w=7.0, grille_h=3.0, grille_y=2.4, head=(0.6, 3.4, 1.2), exhaust=[5.6, 10.4]),
    'mercedes_amg_g63': dict(front_oh=3.0, rear_oh=3.0, hw=9.8, taper=0.4, sill=0.3, spare=True,
        top=[(0, 7.4), (1, 7.4)], cabin=(0.74, 0.72, 0.02, 0.0, 15.0, 9.0), pillars=[0.36, 0.7],
        tail=(1.0, 2.2, 2.4, False), grille_w=7.0, grille_h=3.4, grille_y=2.6, head=(0.6, 2.6, 2.6), exhaust=[5.2, 10.8],
        lip='black'),
    'mercedes_amg_6x6': dict(front_oh=3.0, rear_oh=3.6, hw=10.4, taper=0.4, sill=0.25, bed='black',
        top=[(0, 7.6), (1, 7.6)], cabin=(0.82, 0.8, 0.5, 0.48, 15.0, 9.4), pillars=[0.5],
        tail=(1.0, 2.2, 2.4, False), grille_w=7.0, grille_h=3.4, grille_y=2.6, head=(0.6, 2.6, 2.6), exhaust=[5.2],
        lip='black', roof_rack=True),
    'sodayo': dict(front_oh=3.6, rear_oh=3.4, hw=10.0, taper=1.0, sill=0.3, bed='wood',
        top=[(0, 6.4), (0.6, 6.4), (0.8, 6.6), (1, 5.6)], cabin=(0.74, 0.66, 0.45, 0.42, 13.4, 8.6), pillars=[0.5],
        tail=(0.8, 1.6, 3.0, False), grille_w=9.0, grille_h=2.6, grille_y=2.2, grille_mat='chrome', head=(0.6, 3.0, 1.6), exhaust=[5.0]),
    'van_transport': dict(front_oh=2.4, rear_oh=2.0, hw=10.0, taper=1.0, sill=0.3, van=True,
        top=[(0, 8.0), (0.8, 8.0), (0.9, 7.4), (1, 6.4)], cabin=(0.86, 0.78, 0.02, 0.0, 16.0, 9.6), pillars=[0.3, 0.55, 0.8],
        tail=(1.0, 1.6, 4.0, False), grille_w=8.0, grille_h=2.4, grille_y=2.6, head=(0.6, 3.0, 1.6), exhaust=[5.0]),
    'van_marfa': dict(front_oh=2.4, rear_oh=2.0, hw=10.0, taper=1.0, sill=0.3, van=True, closed_cabin=0.72,
        top=[(0, 8.0), (0.8, 8.0), (0.9, 7.4), (1, 6.4)], cabin=(0.86, 0.78, 0.02, 0.0, 16.0, 9.6), pillars=[0.72],
        rear_glass=False, tail=(1.0, 1.6, 4.0, False), grille_w=8.0, grille_h=2.4, grille_y=2.6, head=(0.6, 3.0, 1.6), exhaust=[5.0]),
    'ambulanta': dict(front_oh=2.6, rear_oh=2.2, hw=10.4, taper=1.0, sill=0.3, van=True, paint='white', closed_cabin=0.74,
        top=[(0, 8.4), (0.8, 8.4), (0.9, 7.8), (1, 6.8)], cabin=(0.86, 0.78, 0.02, 0.0, 17.0, 10.0), pillars=[0.74],
        rear_glass=False, lightbar=('blue', 'red'), side_stripe=('red', 0.55),
        tail=(1.0, 1.6, 4.0, False), grille_w=8.0, grille_h=2.4, grille_y=2.6, head=(0.6, 3.0, 1.6), exhaust=[5.0]),
    'utb': dict(tractor=True, paint='red', hood_hw=3.6, cab_h=17.0, front_oh=1.6),
    'shark_car': dict(front_oh=4.4, rear_oh=4.0, hw=9.6, taper=2.8, paint='shark', shark=True, lip='belly',
        top=[(0, 4.2), (0.2, 4.6), (0.55, 4.8), (0.8, 4.2), (1, 3.0)], cabin=(0.62, 0.52, 0.32, 0.2, 9.4, 7.4),
        tail=(0.4, 2.6, 0.8, False), grille_w=7.0, grille_h=1.4, grille_y=1.2, head=(0.6, 2.6, 0.8), exhaust=[8.0]),
    'bmw_m8': dict(front_oh=4.0, rear_oh=4.4, hw=9.8, taper=2.4,
        top=[(0, 4.4), (0.15, 4.8), (0.35, 4.8), (0.6, 4.4), (0.85, 3.8), (1, 2.8)],
        cabin=(0.62, 0.52, 0.32, 0.16, 9.2, 7.4), tail=(0.4, 3.6, 0.8, False), wing=('lip', 0.3, 1.0, 13.0),
        grille_w=5.0, grille_h=2.0, grille_y=1.4, head=(0.5, 3.6, 0.8), exhaust=[6.0, 7.0, 9.0, 10.0]),
    # ---- camioane
    'camion_transport': dict(truck=True, body='flatbed', front_oh=2.6, rear_oh=2.0, hw=9.6, cab_len=12.0, belt=9.0, roof=17.0, paint='paint'),
    'camion_transport_1': dict(truck=True, body='box', front_oh=2.6, rear_oh=2.0, hw=9.6, cab_len=12.0, belt=9.0, roof=17.0, box_h=19.0),
    'garbage': dict(truck=True, body='garbage', front_oh=2.6, rear_oh=1.0, hw=9.6, cab_len=12.0, belt=9.0, roof=17.0, box_h=19.0, paint='orange'),
    'portcontainer': dict(truck=True, body='container', front_oh=2.6, rear_oh=2.0, hw=9.6, cab_len=12.0, belt=9.0, roof=17.0, box_h=20.0),
}


def rescale_props(p, k):
    r = lambda v: round(v, 4)
    body = p['position'].setdefault('body', {})
    body['scale'] = r(body.get('scale', 1.0) * k)
    ax = p.get('axles', {})
    for key in ('lengthToFront', 'lengthToRear'):
        if key in ax:
            ax[key] = r(ax[key] / k)
    for w in p['wheels']:
        w['offset'] = [r(c / k) for c in w['offset']]
        w['scale'] = [r(c / k) for c in w['scale']] if isinstance(w['scale'], list) else r(w['scale'] / k)
    for s in p['seats']:
        if 'position' in s:
            s['position'] = [r(c / k) for c in s['position']]
        else:
            for a in ('x', 'y', 'z'):
                if a in s:
                    s[a] = r(s[a] / k)
    for key in ('fuelPort', 'keyPort', 'steeringWheel', 'engine', 'exhaustFumes', 'hook', 'trailer', 'ignition', 'spoiler', 'trunk'):
        q = p['position'].get(key)
        if not q or 'translate' not in q:
            continue
        t = q['translate']
        q['translate'] = [r(t[0] / k), r((t[1] + 8) / k - 8), r(t[2] / k)]
        if 'scale' in q:
            q['scale'] = r(q['scale'] / k) if not isinstance(q['scale'], list) else [r(v / k) for v in q['scale']]
    for key in ('towBar',):
        if key in p['position'] and isinstance(p['position'][key], list):
            p['position'][key] = [r(v / k) for v in p['position'][key]]
    return p


def normalize(p):
    """Formatul de proprietati variaza intre fisiere (scale numar, locuri x/y/z): aduce totul la liste."""
    for w in p['wheels']:
        s = w.get('scale', 1.0)
        if not isinstance(s, list):
            s = [s, s, s]
        if w.get('autoScale') or s[1] == 0:
            s = [s[0], s[0], s[0]]
            w.pop('autoScale', None)
        w['scale'] = s
    for s in p['seats']:
        if 'position' not in s:
            s['position'] = [s.pop('x', 0.0), s.pop('y', 0.0), s.pop('z', 0.0)]
    p['position'].setdefault('body', {}).setdefault('scale', 1.0)
    return p


def snap_fuel(p, els):
    fp = p['position'].get('fuelPort')
    if not fp:
        return
    t = fp['translate']; s = fp.get('scale', 1)
    x, y, z = t[0] + 8, t[1] + 8 * s, t[2] + 8
    bx = [([min(e['from'][i], e['to'][i]) for i in range(3)], [max(e['from'][i], e['to'][i]) for i in range(3)])
          for e in els if e.get('name') in ('caroserie', 'usa', 'perete_bena', 'bena', 'fata_cabina', 'capota')]
    ys = [v for lo, hi in bx for v in (lo[1], hi[1])]
    y = min(ys) + 0.4 * (max(ys) - min(ys))
    left = x < 8
    best = None
    for dz in [0, 1, -1, 2, -2, 3, -3, 4, -4, 6, -6, 8, -8, 10, -10]:
        for dy in [0, -1, 1, -2, 2, -3]:
            xs = [(lo[0] if left else hi[0]) for lo, hi in bx if lo[1] <= y + dy <= hi[1] and lo[2] <= z + dz <= hi[2]]
            if xs:
                best = ((min(xs) if left else max(xs)), y + dy, z + dz); break
        if best:
            break
    if not best:
        return
    sx, ny, nz = best
    fp['translate'] = [round((sx - 0.2 if left else sx + 0.2) - 8, 3), round(ny - 8 * s, 3), round(nz - 8, 3)]
    fp['rotation'] = [0.0, -90.0 if left else 90.0, 0.0]


def main(only=None):
    make_texture()
    out_models = os.path.join(A, 'models', 'vehicle', 'flowrp')
    os.makedirs(out_models, exist_ok=True)
    for vid, spec in SPECS.items():
        if only and vid not in only:
            continue
        raw = json.load(open(os.path.join(ORIG, vid + '.json')))
        p = normalize(json.loads(json.dumps(raw)))
        wf = [w for w in p['wheels'] if w.get('position') == 'front'][0]
        wr = sorted([w for w in p['wheels'] if w.get('position') == 'rear'], key=lambda w: w['offset'][2])[0]
        sgn = lambda w: 1 if w.get('position') == 'front' else -1
        all_z = sorted(set(round(w['offset'][2], 3) for w in p['wheels']))
        r = 4.0 * wf['scale'][1]
        wh = dict(zf=wf['offset'][2], zr=-abs(wr['offset'][2]) if wr['offset'][2] > 0 else wr['offset'][2], wy=wf['offset'][1], r=r, all_z=all_z)
        seats = [(8 + s['position'][0], s['position'][1], 8 + s['position'][2]) for s in p['seats']]
        if spec.get('tractor'):
            wr2 = [w for w in p['wheels'] if w.get('position') == 'rear'][0]
            wh.update(zr_raw=wr2['offset'][2], r_rear=4.0 * wr2['scale'][1], wy_rear=wr2['offset'][1],
                      x_rear=wr2['offset'][0], w_rear=4.0 * wr2['scale'][0])
            car, _ = build_tractor(spec, wh, seats)
        else:
            car, _ = (build_truck if spec.get('truck') else build)(spec, wh, seats)
        p = raw
        k = 1.0
        for e in car.els:
            for v in (e['from'][0], e['to'][0], e['from'][2], e['to'][2]):
                d = abs(v - 8)
                if d > 23.9:
                    k = max(k, d / 23.9)
            for v in (e['from'][1], e['to'][1]):
                if v > 31.9:
                    k = max(k, v / 31.9)
                if v < -15.9:
                    k = max(k, -v / 15.9)
        if k > 1.0:
            k = math.ceil(k * 100) / 100.0
            for e in car.els:
                for key in ('from', 'to'):
                    x, y, z = e[key]
                    e[key] = [round(8 + (x - 8) / k, 3), round(y / k, 3), round(8 + (z - 8) / k, 3)]
            p = rescale_props(p, k)
        snap_fuel(p, car.els)
        p.setdefault('general', {})['canBeColored'] = spec.get('paint', 'paint') == 'paint'
        json.dump(p, open(os.path.join(A, 'vehicles', vid + '.json'), 'w'), indent=2)
        m = {'credit': 'FlowRP - %s (model propriu Blockbench, fara sigle)' % vid,
             'textures': {'0': TEX, 'particle': TEX}, 'elements': car.els}
        json.dump(m, open(os.path.join(out_models, vid + '.json'), 'w'), indent=1)
        print('%-24s elemente %4d  scara %.2f' % (vid, len(car.els), k))


if __name__ == '__main__':
    import sys
    main(set(sys.argv[1:]) or None)
