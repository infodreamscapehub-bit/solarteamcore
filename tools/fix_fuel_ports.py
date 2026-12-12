"""Lipeste busonul de benzina (position.fuelPort) pe suprafata caroseriei, la masinile la care pluteste.
Uz: python3 tools/fix_fuel_ports.py <id>=<model> ...   (model ex: fvehicle:vehicle/flow/taxi)"""
import json, sys, os
TARGET_Y = float(os.environ.get('FUEL_Y', '0'))  # ex. 0.42 = la 42% din inaltimea caroseriei
A = os.path.join(os.path.dirname(__file__), '..', 'mod/src/main/resources/assets/fvehicle')

def elements(path):
    while path:
        ns, p = path.split(':')
        d = json.load(open(f'{A}/../{ns}/models/{p}.json'))
        if 'elements' in d: return d['elements']
        path = d.get('parent')

def boxes(els):
    for e in els:
        if e.get('rotation') and abs(e['rotation'].get('angle', 0)) > 0: continue
        yield [min(e['from'][i], e['to'][i]) for i in range(3)], [max(e['from'][i], e['to'][i]) for i in range(3)]

def fix(vid, model):
    f = f'{A}/vehicles/{vid}.json'; d = json.load(open(f))
    fp = d['position']['fuelPort']; t = fp['translate']; s = fp.get('scale', 1)
    x, y, z = t[0] + 8, t[1] + 8 * s, t[2] + 8
    bx = list(boxes(elements(model)))
    left = x < 8
    if TARGET_Y:
        ys=[v for lo,hi in bx for v in (lo[1],hi[1])]; y = min(ys) + TARGET_Y*(max(ys)-min(ys))
    def surface(yy, zz):
        xs = [(lo[0] if left else hi[0]) for lo, hi in bx if lo[1] <= yy <= hi[1] and lo[2] <= zz <= hi[2] and hi[0] - lo[0] > 4]
        return (min(xs) if left else max(xs)) if xs else None
    best = None
    for dy in [0, -1, 1, -2, 2, -3, -4, -5, -6, -8, -10, -12]:
        for dz in [0, 1, -1, 2, -2, 3, -3, 4, -4, 6, -6]:
            sx = surface(y + dy, z + dz)
            if sx is not None: best = (sx, y + dy, z + dz); break
        if best: break
    if not best: print(vid, 'nu am gasit suprafata'); return
    sx, ny, nz = best
    nx = sx - 0.2 if left else sx + 0.2
    fp['translate'] = [round(nx - 8, 3), round(ny - 8 * s, 3), round(nz - 8, 3)]
    rot = fp.get('rotation', [0, 0, 0]); rot = [0.0, -90.0 if left else 90.0, 0.0]; fp['rotation'] = rot
    json.dump(d, open(f, 'w'), indent=2)
    print(f'{vid}: ({x:.1f},{y:.1f},{z:.1f}) -> ({nx:.1f},{ny:.1f},{nz:.1f})')

for a in sys.argv[1:]:
    vid, model = a.split('=', 1); fix(vid, model)
