#!/usr/bin/env python3
"""Importa masinile din pachetul EGK (assets ale unui mod MrCrayfish Vehicle modificat) in FlowCityCore.

Rulare: python3 tools/import_egk.py <folder "vehicle" din arhiva>

Pachetul are pentru fiecare masina modelul (models/vehicle/<x>.json), texturile (textures/vehicle/egk/...) si proprietatile
ORIGINALE in schema veche 1.16 (vehicles/<x>.json: axles / general / position / seats / wheels). Le rescriem in schema portului:
  axles.offsetToGround -> offsetToGround, lengthToFront/Rear -> frontAxleOffset/rearAxleOffset,
  position.body -> bodyTransform, fuelPort -> fuelFillerTransform, keyPort -> ignitionTransform,
  wheels.position -> axle, general.canBeColored -> canBePainted, cameraDistance -> camera.distance.
Pozitiile rotilor/locurilor raman cele originale (nu sunt estimate). Texturile se muta din namespace-ul "vehicle"
(al modului MrCrayfish, ca sa nu-i suprascriem fisierele) in flowcityvehicles:vehicle/egk/...
Masinile din pachet fara model (Audi, Mercedes, Porsche, Bugatti, VW Polo, camioane) NU se pot importa.
"""
import json, os, shutil, sys

SRC = sys.argv[1] if len(sys.argv) > 1 else '/tmp/vrar3/vehicle'
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'mod', 'src', 'main', 'resources')
JAVA = os.path.join(HERE, '..', 'mod', 'src', 'vehicles', 'java', 'ro', 'solarstudios', 'flowcity', 'vehicles')
NS = 'flowcityvehicles'

# id: (model, proprietati, nume, tip)
CARS = {
    'duster': ('duster_body', 'duster', 'Dacia Duster', 'suv'),
    'duster_police': ('duster_police', 'duster_police', 'Dacia Duster Poliție', 'police'),
    'duster_jandarmerie': ('duster_jandarmerie', 'duster_jandarmerie', 'Dacia Duster Jandarmerie', 'police'),
    'dacia_logan': ('dacialogan_body', 'dacia_logan', 'Dacia Logan', 'sedan'),
    'dacia_logan_pd': ('dacia_logan_police_body', 'dacia_logan_police', 'Dacia Logan Poliție (EGK)', 'police'),
    'golf3': ('golf3_body', 'golf3', 'VW Golf 3', 'sedan'),
    'golf3_police': ('golf_police_body', 'golf_police', 'VW Golf 3 Poliție', 'police'),
    'gclass': ('gclass', 'gclass', 'Mercedes G-Class', 'suv'),
    'gclass_offroad': ('gclass_offroad', 'gclass_offroader', 'Mercedes G-Class Off-road', 'suv'),
    'jeep': ('jeep_body', 'jeep', 'Jeep', 'suv'),
    'mecanic': ('mecanic', 'mecanic', 'Dubă Mecanic', 'van'),
    'mini_cooper': ('mini_copper', 'minicoper', 'Mini Cooper', 'sedan'),
    'police_classic': ('policeclassic_body', 'police_classic', 'Poliție Clasic', 'police'),
    'ravex': ('ravex_body', 'ravex', 'Ravex', 'sedan'),
    'salvora': ('salvora_body', 'salvora', 'Salvora', 'sedan'),
    'amazon': ('amazon_body', 'amazon', 'Dubă Curierat', 'van'),
    'beti': ('beti_body', 'beti', 'Beti', 'sedan'),
    'bmw_m8': ('bmw_m8_body', 'bmw_m8', 'BMW M8', 'sport'),
    'bmwm3': ('bmwm3_body', 'bmwm3', 'BMW M3', 'sport'),
    'brabus': ('brabus_body', 'brabus', 'Mercedes Brabus', 'suv'),
    'duba_police': ('duba_police', 'duba_police', 'Dubă Poliție', 'van'),
    'duba_primarie': ('duba_primarie', 'duba_primarie', 'Dubă Primărie', 'van'),
    'fiat': ('fiat_body', 'fiat', 'Fiat', 'old'),
    'formula1': ('formula1', 'formula1', 'Formula 1', 'race'),
}
POWER = {'sedan': 16.0, 'suv': 18.0, 'police': 19.0, 'van': 12.0, 'old': 11.0, 'sport': 22.0, 'race': 30.0}

copied = {}


def map_tex(ref):
    ns, _, path = ref.rpartition(':')
    if ns in ('', 'minecraft'):
        return ref
    cands = [path, path.replace('bmw_8/', 'bmw_m8/')]
    src = next((f'{SRC}/textures/{c}.png' for c in cands if os.path.exists(f'{SRC}/textures/{c}.png')), None)
    if src is None:
        raise SystemExit(f'textura lipsa: {ref}')
    rel = os.path.relpath(src, f'{SRC}/textures')[:-4]
    rel = rel[len('vehicle/'):] if rel.startswith('vehicle/') else rel
    dst_rel = 'vehicle/egk/' + rel if not rel.startswith('egk/') else 'vehicle/' + rel
    if dst_rel not in copied:
        dst = f'{RES}/assets/{NS}/textures/{dst_rel}.png'
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(src, dst)
        if os.path.exists(src + '.mcmeta'):
            shutil.copyfile(src + '.mcmeta', dst + '.mcmeta')
        copied[dst_rel] = src
    return f'{NS}:{dst_rel}'


def tr(old, default_scale=1.0):
    if not old:
        return None
    t = {}
    for k in ('translate', 'rotation', 'scale'):
        if k in old:
            t[k] = old[k]
    return t


def convert(old, kind):
    ax = old.get('axles', {})
    gen = old.get('general', {})
    pos = old.get('position', {})
    p = {
        'offsetToGround': ax.get('offsetToGround', 0.0),
        'bodyTransform': tr(pos.get('body')) or {'scale': 1.0},
        'camera': {'distance': gen.get('cameraDistance', 5.0)},
        'canBePainted': gen.get('canBeColored', False),
        'canChangeWheels': gen.get('canChangeWheels', True),
        'seats': [{**({'driver': True} if s.get('driver') else {}), 'position': s['position']} for s in old.get('seats', [])],
        'wheels': [],
    }
    for w in old.get('wheels', []):
        n = {'axle': w.get('position', 'front'), 'offset': w['offset'], 'scale': w.get('scale', [1, 1, 1]), 'side': w.get('side', 'left')}
        if w.get('particles'):
            n['particles'] = True
        p['wheels'].append(n)
    pw = {
        'energyCapacity': 25000.0, 'enginePower': POWER[kind], 'engineSound': 'vehicle:entity.sports_car.engine',
        'engineType': gen.get('engineType', 'vehicle:large_motor'),
        'frontAxleOffset': ax.get('lengthToFront', 0.0), 'rearAxleOffset': ax.get('lengthToRear', 0.0),
        'maxEnginePitch': 1.4, 'minEnginePitch': 0.85, 'renderEngine': False,
    }
    if pos.get('fuelPort'):
        pw['fuelFillerTransform'] = tr(pos['fuelPort'])
    if pos.get('keyPort'):
        pw['ignitionTransform'] = tr(pos['keyPort'])
    p['extended'] = {'vehicle:powered': pw}
    return p


def main():
    out_models = f'{RES}/assets/{NS}/models/vehicle/egk'
    out_props = f'{RES}/data/{NS}/vehicles/properties'
    os.makedirs(out_models, exist_ok=True)
    catalog, ro, en = [], {}, {}
    for cid, (model, propf, name, kind) in CARS.items():
        m = json.load(open(f'{SRC}/models/vehicle/{model}.json', encoding='utf-8'))
        m['textures'] = {k: map_tex(v) for k, v in m['textures'].items()}
        if 'particle' not in m['textures']:
            m['textures']['particle'] = next(iter(m['textures'].values()))
        for e in m['elements']:
            for c in e['from'] + e['to']:
                assert -16 <= c <= 32, (cid, c)
            r = e.get('rotation')
            assert not r or r.get('angle', 0) in (0, 22.5, -22.5, 45, -45), (cid, r)
            for f in e['faces'].values():
                t = f.get('texture', '')
                if t.startswith('#') and t[1:] not in m['textures']:
                    f['texture'] = '#' + next(k for k in m['textures'] if k != 'particle')
        m.pop('display', None)
        m.pop('groups', None)
        json.dump(m, open(f'{out_models}/{cid}.json', 'w', encoding='utf-8'), separators=(',', ':'))
        old = json.load(open(f'{SRC}/vehicles/{propf}.json', encoding='utf-8'))
        props = convert(old, kind)
        json.dump(props, open(f'{out_props}/{cid}.json', 'w'), indent=2)
        # hitbox din roti (latime) si model (inaltime), la scara caroseriei
        sc = props['bodyTransform'].get('scale', 1.0)
        w0 = props['wheels'][0]
        half = w0['offset'][0] + 4.0 * w0['scale'][0]
        width = round(max(1.2, min(2.4, 2 * half * sc / 16)), 2)
        ymax = max(e['to'][1] for e in m['elements'])
        ground = w0['offset'][1] - props['offsetToGround'] - 4.0 * w0['scale'][1]
        height = round(max(1.0, min(2.6, (ymax - ground) * sc / 16)), 2)
        catalog.append((cid, width, height))
        ro[f'entity.{NS}.{cid}'] = name
        en[f'entity.{NS}.{cid}'] = name.replace('Poliție', 'Police').replace('Dubă', 'Van').replace('Primărie', 'City Hall').replace('Curierat', 'Courier').replace('Mecanic', 'Mechanic').replace('Clasic', 'Classic')
        print(f'{cid:18} cuburi={len(m["elements"]):4} scara={sc} hitbox={width}x{height} locuri={len(props["seats"])}')
    for code, d in (('ro_ro', ro), ('en_us', en)):
        p = f'{RES}/assets/{NS}/lang/{code}.json'
        cur = json.load(open(p, encoding='utf-8')) if os.path.exists(p) else {}
        cur.update(d)
        json.dump(cur, open(p, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
    rows = ',\n'.join(f'        new RylCatalog.Entry("{c}", {w}F, {h}F)' for c, w, h in catalog)
    open(f'{JAVA}/EgkCatalog.java', 'w').write(f'''package ro.solarstudios.flowcity.vehicles;

/** Masinile din pachetul EGK importate de tools/import_egk.py (NU edita de mana). Modele: models/vehicle/egk/<id>. */
public final class EgkCatalog {{
    private EgkCatalog() {{}}

    public static final RylCatalog.Entry[] CARS = {{
{rows}
    }};
}}
''')
    print('texturi copiate:', len(copied))


if __name__ == '__main__':
    main()
