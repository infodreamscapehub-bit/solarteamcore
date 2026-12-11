#!/usr/bin/env python3
"""Importa pachetul "flowcity-vehicles" (modele Blockbench pentru MrCrayfish Vehicle) in FlowCityCore (pachetul vehicles, namespace flowcityvehicles).
- copiaza modelele body in assets/flowcityvehicles/models/vehicle/<id>/body.json si corecteaza rotatiile invalide
  (vanilla accepta doar -45/-22.5/0/22.5/45; altfel modelul nu se incarca);
- genereaza proprietatile in schema portului (seats / wheels / extended), cu pozitiile luate din elementele modelului
  (axele roti, scaunele, bancheta), NU din schema veche general/axles/position.
Rulare: python3 tools/import_flowcity_pack.py [calea/flowcity-vehicles]"""
import json, os, shutil, sys
PACK = sys.argv[1] if len(sys.argv) > 1 else '/tmp/fv/flowcity-vehicles'
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'mod', 'src', 'main', 'resources')
MODELS = ROOT + '/assets/flowcityvehicles/models/vehicle'
PROPS = ROOT + '/data/flowcityvehicles/vehicles/properties'
BB = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'vehicles-blockbench')
# id: (nume sursa, textura caroseriei, motor, putere, rezervor, camera, scara roata, raza roata (pt y))
VEH = {
  'ambulance':  ('ambulance',  'white_body',     'vehicle:large_motor', 13.0, 30000.0, 5.5, 1.4, 3.5, False),
  'police_car': ('police_car', 'white_body',     'vehicle:large_motor', 17.0, 20000.0, 5.0, 1.4, 3.5, False),
  'taxi':       ('taxi',       'yellow_body',    'vehicle:small_motor', 13.0, 20000.0, 5.0, 1.4, 3.5, False),
  'city_sedan': ('city_sedan', 'paintable_body', 'vehicle:large_motor', 14.0, 20000.0, 5.0, 1.4, 3.5, True),
  'fire_truck': ('fire_truck', 'red_body',       'vehicle:large_motor', 11.0, 40000.0, 6.5, 1.8, 4.5, False),
}
VALID = (-45, -22.5, 0, 22.5, 45)
def snap(a):
    return min(VALID, key=lambda v: abs(v - a))
def center(e, i): return (e['from'][i] + e['to'][i]) / 2
def make(vid, src, bodytex, engine, power, tank, cam, wscale, wy, paint):
    m = json.load(open(f'{PACK}/assets/flowcity_vehicles/models/vehicle/{src}_body.json'))
    fixed = []
    for e in m['elements']:
        r = e.get('rotation')
        if r and r['angle'] not in VALID:
            fixed.append((e.get('name'), r['angle'], snap(r['angle']))); r['angle'] = snap(r['angle'])
        for i in range(3):
            assert -16 <= e['from'][i] and e['to'][i] <= 32, (vid, e.get('name'))
    os.makedirs(f'{MODELS}/{vid}', exist_ok=True)
    json.dump(m, open(f'{MODELS}/{vid}/body.json', 'w'), indent=1)
    els = m['elements']
    by = {e.get('name'): e for e in els}
    big = [e for e in els if any(f['texture'] == '#' + bodytex for f in e['faces'].values())]
    hw = max(max(e['to'][0] for e in big) - 8, 8 - min(e['from'][0] for e in big))
    fz, rz = center(by['front_axle'], 2), center(by['rear_axle'], 2)
    wx = round(hw + 1.0, 1)
    wheels = []
    for side in ('left', 'right'):
        wheels.append({'axle': 'front', 'offset': [wx, wy, round(fz - 8, 2)], 'scale': [1.0, wscale, wscale], 'side': side})
    for side in ('left', 'right'):
        wheels.append({'axle': 'rear', 'offset': [wx, wy, round(rz - 8, 2)], 'particles': True, 'scale': [1.0, wscale, wscale], 'side': side})
    seats = []
    def seat(e, dx=None, dz=None, driver=False):
        x = (center(e, 0) - 8) if dx is None else dx
        z = (center(e, 2) if dz is None else dz) - 8  # coordonatele locurilor/rotilor: model - 8 (centrul modelului)
        s = {'position': [round(x, 2), round(e['from'][1] + 1.8 - 5, 2), round(z, 2)]}
        if driver: s = {'driver': True, **s}
        seats.append(s)
    names = set(by)
    if 'driver_seat_base' in names:   # ambulanta
        seat(by['driver_seat_base'], driver=True); seat(by['pass_seat_base'])
        b = by['medic_bench']; seat(b, dz=b['to'][2] - 5); seat(b, dz=b['from'][2] + 5)
    elif 'cab_seat_left' in names:    # pompieri
        seat(by['cab_seat_left'], driver=True); seat(by['cab_seat_right'])
    else:                             # civile / politie / taxi
        l = by.get('front_seat_base_left') or by['front_seat_left']; r = by.get('front_seat_base_right') or by['front_seat_right']
        seat(l, driver=True); seat(r)
        b = by['rear_bench']; seat(b, dx=(b['from'][0] - 8) + 4.2); seat(b, dx=(b['to'][0] - 8) - 4.2)
        seats[-2]['position'][2] = seats[-1]['position'][2] = round(center(b, 2) - 8, 2)
    dash = by.get('dashboard'); dz = center(dash, 2) if dash else fz + 4; dy = (dash['to'][1] if dash else 9) + 1
    props = {
        'camera': {'distance': cam}, 'canBePainted': paint, 'canChangeWheels': True, 'seats': seats, 'wheels': wheels,
        'extended': {'vehicle:powered': {
            'energyCapacity': tank, 'enginePower': power, 'engineSound': 'vehicle:entity.sports_car.engine', 'engineType': engine,
            'frontAxleOffset': round(fz - 8, 2), 'rearAxleOffset': round(rz - 8, 2), 'maxEnginePitch': 1.3, 'minEnginePitch': 0.8, 'renderEngine': False,
            'fuelFillerTransform': {'rotation': [0.0, -90.0, 0.0], 'scale': 0.5, 'translate': [-(round(hw) + 5.0), 12.0, round(rz - 18, 1)]},
            'ignitionTransform': {'rotation': [0.0, 0.0, 90.0], 'scale': 0.3, 'translate': [-6.0, round(dy, 1), round(dz - 8, 1)]}}}}
    os.makedirs(PROPS, exist_ok=True)
    json.dump(props, open(f'{PROPS}/{vid}.json', 'w'), indent=2)
    print(vid, 'elemente', len(els), 'roti x', wx, 'z', round(fz, 1), round(rz, 1), 'locuri', len(seats), 'rotatii corectate', fixed)
if __name__ == '__main__':
    for vid, v in VEH.items(): make(vid, *v)
    os.makedirs(BB, exist_ok=True)
    for f in os.listdir(f'{PACK}/bbmodels'): shutil.copy(f'{PACK}/bbmodels/{f}', BB)
