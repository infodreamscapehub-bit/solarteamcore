#!/usr/bin/env python3
# INLOCUIT de tools/gen_cars.py (pastrat doar ca referinta).
"""Masini sport/lux fVehicle ca modele proprii din cuburi (in locul modelelor GeckoLib EGK, care existau doar criptat).

Rulare: python3 tools/gen_sport.py
  -> assets/fvehicle/models/vehicle/sport/<id>.json, textures/vehicle/sport/sport.png,
     vehicles/<id>.json (proprietatile, rescalate daca modelul n-ar incapea in -16..32).

Forme originale, fara sigle de marca. Caroseria (tintindex 0) ia culoarea masinii.
Coordonate: unitati de model fVehicle, fata spre +z, centrul in x=8, z=8; rotile vin din proprietati.
Proprietatile originale sunt in tools/sport_props_orig/ (generatorul porneste mereu de la ele).
"""
import json, math, os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, '..', 'mod', 'src', 'main', 'resources', 'assets', 'fvehicle')
ORIG = os.path.join(HERE, 'sport_props_orig')

# ------------------------------------------------------------------ textura comuna 64x64 (regiuni 16x16)
REG = {'paint': (0, 0), 'glass': (1, 0), 'black': (2, 0), 'chrome': (3, 0),
       'head': (0, 1), 'tail': (1, 1), 'carbon': (2, 1), 'amber': (3, 1),
       'mesh': (0, 2), 'vent': (1, 2), 'drl': (2, 2), 'interior': (3, 2)}


def make_texture():
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 255))
    d = ImageDraw.Draw(im)

    def reg(n):
        x, y = REG[n]
        return x * 16, y * 16

    x, y = reg('paint')
    for j in range(16):
        c = 250 - j * 2
        d.line([(x, y + j), (x + 15, y + j)], fill=(c, c, c, 255))
    x, y = reg('glass')
    d.rectangle([x, y, x + 15, y + 15], fill=(20, 26, 34, 255))
    for k in range(16):
        if 3 <= (k + 4) % 16 <= 5:
            d.line([(x + k, y), (x + max(0, k - 6), y + 15)], fill=(70, 86, 104, 255))
    x, y = reg('black')
    d.rectangle([x, y, x + 15, y + 15], fill=(20, 22, 25, 255))
    x, y = reg('chrome')
    for j in range(16):
        c = 210 - abs(8 - j) * 8
        d.line([(x, y + j), (x + 15, y + j)], fill=(c, c, c + 6, 255))
    x, y = reg('head')
    d.rectangle([x, y, x + 15, y + 15], fill=(200, 215, 235, 255))
    d.rectangle([x + 2, y + 4, x + 13, y + 11], fill=(250, 252, 255, 255))
    x, y = reg('tail')
    d.rectangle([x, y, x + 15, y + 15], fill=(170, 18, 24, 255))
    d.rectangle([x + 2, y + 5, x + 13, y + 10], fill=(240, 50, 50, 255))
    x, y = reg('carbon')
    for j in range(16):
        for i in range(16):
            c = 30 if ((i // 2 + j // 2) % 2) else 42
            im.putpixel((x + i, y + j), (c, c, c + 4, 255))
    x, y = reg('amber')
    d.rectangle([x, y, x + 15, y + 15], fill=(235, 140, 20, 255))
    x, y = reg('mesh')
    d.rectangle([x, y, x + 15, y + 15], fill=(14, 15, 17, 255))
    for i in range(0, 16, 3):
        d.line([(x + i, y), (x + i, y + 15)], fill=(48, 50, 54, 255))
        d.line([(x, y + i), (x + 15, y + i)], fill=(48, 50, 54, 255))
    x, y = reg('vent')
    d.rectangle([x, y, x + 15, y + 15], fill=(18, 19, 22, 255))
    for j in range(1, 16, 3):
        d.line([(x, y + j), (x + 15, y + j)], fill=(60, 62, 66, 255))
    x, y = reg('drl')
    d.rectangle([x, y, x + 15, y + 15], fill=(255, 255, 255, 255))
    x, y = reg('interior')
    d.rectangle([x, y, x + 15, y + 15], fill=(36, 34, 33, 255))
    os.makedirs(os.path.join(A, 'textures', 'vehicle', 'sport'), exist_ok=True)
    im.save(os.path.join(A, 'textures', 'vehicle', 'sport', 'sport.png'))


def uv(mat):
    x, y = REG[mat]
    return [x * 4 + 0.25, y * 4 + 0.25, x * 4 + 3.75, y * 4 + 3.75]


DIRS = ('north', 'south', 'east', 'west', 'up', 'down')


class Car:
    def __init__(self):
        self.els = []

    def box(self, f, t, mat='paint', faces=None, name=None, rot=None):
        """mat: material pentru toate fetele; faces: dict dir -> material (None = fara fata)."""
        if t[0] - f[0] < 0.01 and t[1] - f[1] < 0.01:
            return
        fs = {}
        for d in DIRS:
            m = (faces or {}).get(d, mat) if faces is not None and d in faces else mat
            if faces is not None and d in faces and faces[d] is None:
                continue
            if m is None:
                continue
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
    """Interpolare liniara pe o lista [(z, v), ...] sortata."""
    if z <= pts[0][0]:
        return pts[0][1]
    for (z1, v1), (z2, v2) in zip(pts, pts[1:]):
        if z1 <= z <= z2:
            return v1 + (v2 - v1) * (z - z1) / (z2 - z1 or 1)
    return pts[-1][1]


def build(spec, wheels):
    """spec: forma masinii relativ la roti (unitati de model)."""
    c = Car()
    zf_w, zr_w, wy, r, wx = wheels
    zF = 8 + zf_w + r + spec['front_oh']
    zR = 8 + zr_w - r - spec['rear_oh']
    hw = spec['hw']
    bottom = wy - r * spec.get('sill', 0.45)
    # profilul de sus al caroseriei (capota / portbagaj), in fractii pe lungime 0 = spate, 1 = fata
    L = zF - zR
    top_pts = [(zR + f * L, wy + h) for f, h in spec['top']]
    cab = spec['cabin']           # (f_ws, f_roof_front, f_roof_rear, f_rear_base, roof_h, hw_cabin)
    zws, zrf, zrr, zrb = [zR + f * L for f in cab[:4]]
    yroof = wy + cab[4]
    hwc = cab[5]
    taper = spec.get('taper', 1.5)
    step = 1.0
    z = zR
    while z < zF - 1e-6:
        z2 = min(zF, z + step)
        zm = (z + z2) / 2
        top = lerp(top_pts, zm)
        # ingustare spre capete (colturi rotunjite in vedere de sus)
        e = min(zm - zR, zF - zm)
        h = hw - max(0.0, taper - e * 0.6) if e < taper / 0.6 else hw
        bot = bottom
        for zw in (8 + zf_w, 8 + zr_w):
            dz = abs(zm - zw)
            ra = r + 0.8
            if dz < ra:
                bot = max(bot, wy + math.sqrt(ra * ra - dz * dz) * 0.92)
        if bot > top - 0.6:
            bot = top - 0.6
        c.box([8 - h, bot, z], [8 + h, top, z2], 'paint', name='caroserie')
        # sub praguri: partea dintre roti (praguri negre)
        if bot > bottom + 0.2 and (zm < 8 + zf_w - r - 1 and zm > 8 + zr_w + r + 1):
            pass
        # cabina
        if zrb <= zm <= zws:
            if zm > zrf:     # parbriz (fata cabinei)
                ct = lerp([(zrf, yroof), (zws, top)], zm)
                region = 'ws'
            elif zm >= zrr:  # plafon
                ct = yroof
                region = 'roof'
            else:            # luneta / spate
                ct = lerp([(zrb, top), (zrr, yroof)], zm)
                region = 'rear'
            ch = hwc - (0.6 if region != 'roof' else 0.0)
            if ct > top + 0.2:
                up = 'glass' if region == 'ws' or (region == 'rear' and spec.get('rear_glass', True)) else 'paint'
                c.box([8 - ch, top, z], [8 + ch, ct, z2], 'paint',
                      faces={'east': 'glass', 'west': 'glass', 'up': up,
                             'south': 'glass' if region == 'ws' else 'paint',
                             'north': 'glass' if region == 'rear' and spec.get('rear_glass', True) else 'paint',
                             'down': None}, name='cabina')
        z = z2
    # stalpi A (vopsiti) si plafon peste geamuri laterale
    c.box([8 - hwc - 0.05, yroof - 0.35, zrr], [8 + hwc + 0.05, yroof + 0.05, zrf], 'paint', faces={'down': None}, name='plafon')
    # faruri
    zf_top = lerp(top_pts, zF - 0.5)
    hl = spec.get('head', (0.9, 3.0, 1.0))    # (inaltime sub capota, latime, inaltime)
    for s in (-1, 1):
        x0 = 8 + s * (hw - 0.6 - hl[1])
        x1 = 8 + s * (hw - 0.6)
        c.box([min(x0, x1), zf_top - hl[0] - hl[2], zF - 0.8], [max(x0, x1), zf_top - hl[0], zF + 0.05], 'head',
              faces={'down': None}, name='far')
        c.box([min(x0, x1), zf_top - hl[0] - hl[2] - 0.3, zF - 0.2], [max(x0, x1), zf_top - hl[0] - hl[2], zF + 0.08], 'drl', name='drl')
    # grila / prize de aer fata
    gw = spec.get('grille_w', 6.0)
    gh = spec.get('grille_h', 1.6)
    gy = bottom + spec.get('grille_y', 1.0)
    c.box([8 - gw / 2, gy, zF - 0.6], [8 + gw / 2, gy + gh, zF + 0.06], 'mesh', name='grila')
    if spec.get('horseshoe'):
        c.box([7.0, gy + gh * 0.2, zF - 0.4], [9.0, zf_top - 0.6, zF + 0.1], 'chrome', name='grila_centrala')
        c.box([7.3, gy + gh * 0.3, zF - 0.3], [8.7, zf_top - 0.9, zF + 0.12], 'mesh', name='grila_centrala_plasa')
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * (gw / 2 + 0.6), 8 + s * (hw - 0.8)))
        c.box([x0, bottom + 0.3, zF - 0.5], [x1, bottom + 0.3 + spec.get('side_intake_h', 1.4), zF + 0.06], 'mesh', name='priza_fata')
    # buza fata (splitter)
    c.box([8 - hw + 0.4, bottom - 0.25, zF - 2.0], [8 + hw - 0.4, bottom, zF + 0.3], 'carbon', name='splitter')
    # stopuri
    zr_top = lerp(top_pts, zR + 0.5)
    tl = spec.get('tail', (0.6, 3.2, 0.8, False))   # (sub portbagaj, latime, inaltime, bara continua)
    if tl[3]:
        c.box([8 - hw + 0.5, zr_top - tl[0] - tl[2], zR - 0.06], [8 + hw - 0.5, zr_top - tl[0], zR + 0.6], 'tail', faces={'up': None, 'down': None}, name='stop_bara')
    else:
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw - 0.6 - tl[1]), 8 + s * (hw - 0.6)))
            c.box([x0, zr_top - tl[0] - tl[2], zR - 0.06], [x1, zr_top - tl[0], zR + 0.6], 'tail', faces={'up': None, 'down': None}, name='stop')
    # difuzor + evacuari
    c.box([8 - hw + 1.0, bottom - 0.2, zR - 0.08], [8 + hw - 1.0, bottom + spec.get('diff_h', 1.6), zR + 1.4], 'vent', name='difuzor')
    for x in spec.get('exhaust', [6.6, 9.4]):
        c.box([x - 0.55, bottom + 0.5, zR - 0.4], [x + 0.55, bottom + 1.4, zR + 0.4], 'chrome', name='evacuare')
    # oglinzi
    yb = lerp(top_pts, zws)
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * hwc, 8 + s * (hwc + 1.7)))
        c.box([x0, yb + 0.6, zws - 1.4], [x1, yb + 1.6, zws - 0.4], 'paint', faces={'north': 'glass'}, name='oglinda')
    # manere usi
    zd = (zws + zrr) / 2
    for s in (-1, 1):
        x0, x1 = sorted((8 + s * hw, 8 + s * (hw + 0.12)))
        c.box([x0, yb - 1.0, zd - 1.2], [x1, yb - 0.6, zd], 'black', name='maner')
    # prize laterale (motor central)
    if spec.get('side_intake'):
        zi1, zi2 = zR + spec['side_intake'][0] * L, zR + spec['side_intake'][1] * L
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw - 0.3), 8 + s * (hw + 0.06)))
            c.box([x0, bottom + 1.2, zi1], [x1, lerp(top_pts, (zi1 + zi2) / 2) - 0.8, zi2], 'mesh', name='priza_laterala')
    # banda laterala decorativa (de ex. arcul lateral la hypercar)
    if spec.get('side_arc'):
        za, zb = zR + spec['side_arc'][0] * L, zR + spec['side_arc'][1] * L
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * (hw - 0.1), 8 + s * (hw + 0.1)))
            c.box([x0, bottom + 0.6, za], [x1, yb - 0.2, za + 0.9], 'chrome', name='arc')
            c.box([x0, yb - 1.0, za], [x1, yb - 0.2, zb], 'chrome', name='arc_sus')
    # capac motor cu fante (motor spate)
    if spec.get('engine_vents'):
        z1, z2 = zR + spec['engine_vents'][0] * L, zR + spec['engine_vents'][1] * L
        y = lerp(top_pts, (z1 + z2) / 2)
        c.box([8 - hwc + 0.6, y, z1], [8 + hwc - 0.6, y + 0.12, z2], 'vent', faces={'down': None}, name='fante_motor')
    # prize pe capota
    if spec.get('hood_vents'):
        z1, z2 = zR + spec['hood_vents'][0] * L, zR + spec['hood_vents'][1] * L
        y = lerp(top_pts, (z1 + z2) / 2)
        for s in (-1, 1):
            x0, x1 = sorted((8 + s * 1.2, 8 + s * 4.0))
            c.box([x0, y, z1], [x1, y + 0.1, z2], 'vent', faces={'down': None}, name='fante_capota')
    # aripa spate
    w = spec.get('wing')
    if w:
        kind, hgt, chord, width = w
        zw1 = zR + 0.3
        y0 = lerp(top_pts, zR + 2.5)
        if kind == 'lip':
            c.box([8 - width / 2, y0, zR + 0.1], [8 + width / 2, y0 + hgt, zR + 0.1 + chord], 'paint', name='eleron')
        else:
            for x in (8 - width * 0.28, 8 + width * 0.28):
                c.box([x - 0.35, y0, zw1 + chord * 0.3], [x + 0.35, y0 + hgt, zw1 + chord * 0.6], 'carbon', name='suport_eleron')
            mat = 'carbon' if kind == 'race' else 'paint'
            c.box([8 - width / 2, y0 + hgt, zw1], [8 + width / 2, y0 + hgt + 0.6, zw1 + chord], mat, name='eleron')
            for s in (-1, 1):
                x0, x1 = sorted((8 + s * width / 2, 8 + s * (width / 2 - 0.3)))
                c.box([x0, y0 + hgt - 0.8, zw1 - 0.3], [x1, y0 + hgt + 1.4, zw1 + chord + 0.3], 'carbon', name='placa_eleron')
            if kind == 'whale':
                c.box([8 - width / 2 + 0.3, y0 + hgt + 0.6, zw1 + chord - 0.6], [8 + width / 2 - 0.3, y0 + hgt + 1.1, zw1 + chord], 'black', name='buza_eleron')
    # aripioara pe plafon (hypercar)
    if spec.get('roof_fin'):
        c.box([7.6, yroof, zrr - 0.5], [8.4, yroof + 1.6, zrf - 1.0], 'paint', name='aripioara')
        c.box([7.0, yroof, zrf - 2.6], [9.0, yroof + 1.0, zrf - 0.6], 'black', name='priza_plafon')
    # interior (vazut prin cabina de la sofer): bord
    c.box([8 - hwc + 0.4, yb - 1.5, zws - 2.2], [8 + hwc - 0.4, yb + 0.2, zws - 0.6], 'interior', faces={'south': None}, name='bord')
    return c, (zR, zF)


# ------------------------------------------------------------------ masinile
# top: (fractie lungime, inaltime peste centrul rotii); cabin: (f_parbriz_baza, f_plafon_fata, f_plafon_spate, f_luneta_baza, inaltime_plafon, semi-latime)
SPECS = {
    'bugatti_chiron': dict(front_oh=4.0, rear_oh=3.6, hw=10.2, taper=2.4, horseshoe=True,
        top=[(0, 2.6), (0.08, 3.2), (0.3, 3.4), (0.55, 3.2), (0.8, 2.5), (0.95, 1.6), (1, 0.9)],
        cabin=(0.66, 0.53, 0.4, 0.22, 7.4, 7.0), side_arc=(0.38, 0.62), engine_vents=(0.08, 0.28),
        tail=(0.3, 0, 0.6, True), wing=('lip', 0.35, 1.6, 15.0), exhaust=[7.0, 8.0, 9.0], grille_w=12.0, grille_h=1.8),
    'lamburghini_aventador': dict(front_oh=4.4, rear_oh=4.2, hw=10.4, taper=3.0,
        top=[(0, 2.4), (0.15, 3.0), (0.35, 3.2), (0.6, 3.1), (0.85, 2.0), (1, 0.6)],
        cabin=(0.68, 0.52, 0.36, 0.12, 6.6, 6.6), side_intake=(0.3, 0.45), engine_vents=(0.05, 0.3),
        tail=(0.3, 3.6, 0.6, False), wing=('wing', 0.9, 2.4, 14.0), exhaust=[8.0], grille_w=0.1, side_intake_h=2.0,
        head=(0.6, 3.6, 0.6)),
    'porche_911_turbo_s': dict(front_oh=4.2, rear_oh=5.6, hw=9.8, taper=2.6,
        top=[(0, 3.6), (0.12, 4.2), (0.3, 4.6), (0.55, 4.2), (0.8, 3.4), (1, 2.4)],
        cabin=(0.62, 0.5, 0.36, 0.1, 8.6, 7.4), engine_vents=(0.03, 0.18), rear_glass=True,
        tail=(0.4, 0, 0.6, True), wing=('wing', 0.5, 2.2, 13.0), head=(0.4, 2.6, 1.8), grille_w=4.0),
    'porche_930': dict(front_oh=3.8, rear_oh=5.0, hw=10.0, taper=2.2,
        top=[(0, 3.8), (0.15, 4.4), (0.35, 4.6), (0.55, 4.0), (0.8, 3.4), (1, 2.6)],
        cabin=(0.62, 0.5, 0.36, 0.1, 9.0, 7.0), tail=(0.5, 0, 0.7, True), wing=('whale', 0.8, 3.0, 14.0),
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
        cabin=(0.68, 0.58, 0.26, 0.16, 10.0, 7.6), tail=(0.5, 3.0, 0.9, False), wing=('lip', 0.3, 1.0, 12.0),
        grille_w=4.6, grille_h=3.0, grille_y=1.6, head=(0.6, 3.0, 1.0), exhaust=[6.2, 7.0, 9.0, 9.8]),
    'bmw_m3_gtr': dict(front_oh=4.0, rear_oh=4.6, hw=10.2, taper=2.2,
        top=[(0, 4.6), (0.12, 5.0), (0.3, 5.0), (0.65, 4.6), (0.85, 4.2), (1, 3.2)],
        cabin=(0.66, 0.56, 0.3, 0.2, 9.6, 7.4), tail=(0.5, 2.6, 0.9, False), wing=('race', 2.0, 2.4, 16.0),
        grille_w=4.0, grille_h=2.4, grille_y=1.4, head=(0.6, 3.0, 0.9), exhaust=[9.6]),
    'audi_sport_e1': dict(front_oh=4.0, rear_oh=4.4, hw=9.6, taper=1.4,
        top=[(0, 5.0), (0.1, 5.2), (0.3, 5.2), (0.65, 5.0), (0.85, 4.8), (1, 4.2)],
        cabin=(0.66, 0.56, 0.3, 0.22, 10.6, 7.6), tail=(0.5, 3.2, 1.0, False), wing=('race', 1.4, 2.6, 15.0),
        grille_w=10.0, grille_h=1.8, grille_y=2.2, head=(0.5, 3.0, 1.2), exhaust=[5.6], hood_vents=(0.8, 0.9)),
}


def rescale_props(p, k):
    """Micsoreaza totul in proprietati cu k si mareste corpul cu k (masina arata la fel, dar modelul incape)."""
    r = lambda v: round(v, 4)
    p['position']['body']['scale'] = r(p['position']['body'].get('scale', 1.0) * k)
    ax = p.get('axles', {})
    for key in ('lengthToFront', 'lengthToRear'):
        if key in ax:
            ax[key] = r(ax[key] / k)
    for w in p['wheels']:
        w['offset'] = [r(c / k) for c in w['offset']]
        w['scale'] = [r(c / k) for c in w['scale']]
    for s in p['seats']:
        s['position'] = [r(c / k) for c in s['position']]
    for key in ('fuelPort', 'keyPort', 'steeringWheel', 'engine', 'exhaustFumes', 'hook', 'trailer', 'ignition', 'spoiler'):
        q = p['position'].get(key)
        if not q or 'translate' not in q:
            continue
        t = q['translate']
        q['translate'] = [r(t[0] / k), r((t[1] + 8) / k - 8), r(t[2] / k)]
        if 'scale' in q:
            q['scale'] = r(q['scale'] / k) if not isinstance(q['scale'], list) else [r(v / k) for v in q['scale']]
    return p


def main():
    make_texture()
    out_models = os.path.join(A, 'models', 'vehicle', 'sport')
    os.makedirs(out_models, exist_ok=True)
    for vid, spec in SPECS.items():
        p = json.load(open(os.path.join(ORIG, vid + '.json')))
        wf = [w for w in p['wheels'] if w.get('position') == 'front'][0]
        wr = [w for w in p['wheels'] if w.get('position') == 'rear'][0]
        r = 4.0 * wf['scale'][1]
        wheels = (wf['offset'][2], wr['offset'][2], wf['offset'][1], r, wf['offset'][0])
        car, (zR, zF) = build(spec, wheels)
        # incape in -16..32? altfel micsoram modelul si proprietatile cu acelasi factor
        lo = min(min(e['from'][i] for e in car.els) for i in range(3))
        hi = max(max(e['to'][i] for e in car.els) for i in range(3))
        k = 1.0
        for e in car.els:
            for v, cen in ((e['from'][0], 8), (e['to'][0], 8), (e['from'][2], 8), (e['to'][2], 8)):
                d = abs(v - cen)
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
                if 'rotation' in e:
                    o = e['rotation']['origin']
                    e['rotation']['origin'] = [round(8 + (o[0] - 8) / k, 3), round(o[1] / k, 3), round(8 + (o[2] - 8) / k, 3)]
            p = rescale_props(p, k)
        p.setdefault('general', {})['canBeColored'] = True
        json.dump(p, open(os.path.join(A, 'vehicles', vid + '.json'), 'w'), indent=2)
        m = {'credit': 'FlowCity - %s (model propriu, fara sigle)' % vid,
             'textures': {'0': 'fvehicle:vehicle/sport/sport', 'particle': 'fvehicle:vehicle/sport/sport'},
             'elements': car.els}
        json.dump(m, open(os.path.join(out_models, vid + '.json'), 'w'), indent=1)
        print('%-24s elemente %3d  scara %.2f' % (vid, len(car.els), k))


if __name__ == '__main__':
    main()
