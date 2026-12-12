#!/usr/bin/env python3
"""Repara modelele JSON pe care Minecraft 1.20.1 refuza sa le incarce (apar roz-negru / invizibile).

Rulare: python3 tools/fix_models.py mod/src/main/resources

- display.scale/rotation/translation scrise ca numar -> lista [v, v, v];
- rotatii de element in afara {-45, -22.5, 0, 22.5, 45}: multiplii de 90 se "coc" in geometrie
  (cubul se roteste exact, fetele si UV-urile se muta), restul se rotunjeste la cel mai apropiat unghi permis.
"""
import json, glob, sys

ROOT = sys.argv[1]
ALLOWED = (-45.0, -22.5, 0.0, 22.5, 45.0)
AX = {'x': 0, 'y': 1, 'z': 2}
N = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
RIGHT = {'north': (-1, 0, 0), 'south': (1, 0, 0), 'west': (0, 0, 1), 'east': (0, 0, -1), 'up': (1, 0, 0), 'down': (1, 0, 0)}
DOWN = {'north': (0, -1, 0), 'south': (0, -1, 0), 'west': (0, -1, 0), 'east': (0, -1, 0), 'up': (0, 0, 1), 'down': (0, 0, -1)}


def rot90(v, axis, k):
    """Rotatie dreapta (ca in FaceBakery) cu k*90 grade in jurul axei."""
    x, y, z = v
    for _ in range(k % 4):
        if axis == 'x':
            y, z = -z, y
        elif axis == 'y':
            x, z = z, -x
        else:
            x, y = -y, x
    return (x, y, z)


def neg(v):
    return tuple(-c for c in v)


def bake(e, axis, k, origin):
    o = origin
    a = [c - oc for c, oc in zip(e['from'], o)]
    b = [c - oc for c, oc in zip(e['to'], o)]
    ra, rb = rot90(a, axis, k), rot90(b, axis, k)
    e['from'] = [round(min(p, q) + oc, 5) for p, q, oc in zip(ra, rb, o)]
    e['to'] = [round(max(p, q) + oc, 5) for p, q, oc in zip(ra, rb, o)]
    faces = {}
    for d, f in (e.get('faces') or {}).items():
        nd = next(n for n, vec in N.items() if vec == rot90(N[d], axis, k))
        r = rot90(RIGHT[d], axis, k)
        if r == RIGHT[nd]:
            extra = 0
        elif r == DOWN[nd]:
            extra = 90
        elif r == neg(RIGHT[nd]):
            extra = 180
        else:
            extra = 270
        f = dict(f)
        rr = (f.get('rotation', 0) + extra) % 360
        if rr:
            f['rotation'] = rr
        else:
            f.pop('rotation', None)
        f.pop('cullface', None)
        faces[nd] = f
    e['faces'] = faces


def fix(path):
    try:
        j = json.load(open(path))
    except Exception:
        return False
    if not isinstance(j, dict):
        return False
    changed = False
    for d in (j.get('display') or {}).values():
        for key in ('scale', 'rotation', 'translation'):
            if key in d and not isinstance(d[key], list):
                d[key] = [d[key]] * 3
                changed = True
    for e in j.get('elements') or []:
        r = e.get('rotation')
        if not r or float(r.get('angle', 0)) in ALLOWED:
            continue
        ang = float(r['angle'])
        k = round(ang / 90.0)
        rest = ang - k * 90
        if k % 4:
            bake(e, r.get('axis', 'y'), k, r.get('origin', [8, 8, 8]))
        r['angle'] = min(ALLOWED, key=lambda a: abs(a - rest))
        changed = True
    if changed:
        json.dump(j, open(path, 'w'), indent=1)
    return changed


n = 0
for p in glob.glob(ROOT + '/assets/*/models/**/*.json', recursive=True):
    if fix(p):
        n += 1
        print('reparat', p.split('/assets/')[1])
print(n, 'modele reparate')
