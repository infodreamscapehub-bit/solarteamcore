#!/usr/bin/env python3
"""Importa masinile RYL (modele Blockbench JSON + texturi) in FlowCityCore (pachetul vehicles, namespace flowcityvehicles).

Rulare: python3 tools/import_ryl.py <folder-modele> <folder-texturi>

Ce face pentru fiecare masina:
- uneste caroseria cu usile / capota / portbagajul (aceleasi coordonate) intr-un singur model; varianta "_2_body"
  (capota si usile deschise) NU se foloseste;
- copiaza texturile in assets/flowcityvehicles/textures/vehicle/ryl/... cu nume valide (Minecraft accepta doar
  a-z 0-9 _ - . / in cai: "ryl:supramk4/alt negru" -> "flowcityvehicles:vehicle/ryl/supramk4/alt_negru");
- fetele "#missing" (textura pierduta in Blockbench) primesc textura vecina din acelasi cub, ca sa nu iasa mov-negru;
- scrie proprietatile (roti, locuri, motor) in schema portului, pozitiile fiind in coordonatele modelului:
  roata/loc: x,z = model - 8, y = model (vezi AbstractVehicleRenderer.renderWheels / setupTransformsAndRender);
- genereaza RylCatalog.java (id-uri, hitbox) si limbile.
Pozitiile rotilor sunt citite manual de pe vederile laterale (WHEELS); cele marcate "est" sunt estimate.
"""
import glob, json, os, re, shutil, sys, unicodedata, collections

MODELS = sys.argv[1] if len(sys.argv) > 1 else '/tmp/vrar/x'
TEX = sys.argv[2] if len(sys.argv) > 2 else '/tmp/vrar/t2'
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'mod', 'src', 'main', 'resources')
JAVA = os.path.join(HERE, '..', 'mod', 'src', 'vehicles', 'java', 'ro', 'solarstudios', 'flowcity', 'vehicles')
NS = 'flowcityvehicles'
OUT_MODELS = f'{RES}/assets/{NS}/models/vehicle/ryl'
OUT_TEX = f'{RES}/assets/{NS}/textures/vehicle/ryl'
OUT_PROPS = f'{RES}/data/{NS}/vehicles/properties'
SCALE = 1.4  # bodyTransform: modelele RYL au ~18 px latime; la 1.4 masina are ~1.6 blocuri latime si ~3.8 lungime

# id -> (nume afisat, piese, tip)
CARS = {
    'supramk4': ('Toyota Supra MK4', ['supramk4_body', 'supramk4_fld', 'supramk4_frd', 'supramk4_hood', 'supramk4_trunk'], 'sport2'),
    'rs7': ('Audi RS7', ['rs7_body', 'rs7_fld', 'rs7_frd', 'rs7_bld', 'rs7_brd', 'rs7_hood'], 'sport'),
    'w140': ('Mercedes W140', ['w140_body', 'w140_fld', 'w140_frd', 'w140_bld', 'w140_brd', 'w140_hood', 'w140_trunk'], 'sedan'),
    'sclass': ('Mercedes S-Class', ['sclass_body', 'sclass_fld', 'sclass_frd', 'sclass_bld', 'sclass_brd', 'sclass_hood'], 'sedan'),
    'bmwe36': ('BMW E36', ['bmwe36_body', 'bmwe36_fld', 'bmwe36_frd', 'bmwe36_bld', 'bmwe36_brd', 'bmwe36_hood', 'bmwe36_trunk'], 'sedan'),
    'bmwm2': ('BMW M2', ['bmwm2_body', 'bmwm2_fld', 'bmwm2_frd', 'bmwm2_hood', 'bmwm2_trunk'], 'sport'),
    'bmwm2pd': ('BMW M2 Poliție', ['bmwm2pd_body', 'bmwm2_pd_fld', 'bmwm2_pd_frd', 'bmwm2_pd_hood'], 'police'),
    'challenger': ('Dodge Challenger', ['challenger_body', 'challenger_fld', 'challenger_frd', 'challenger_hood', 'challenger_trunk'], 'sport'),
    'dacia1310': ('Dacia 1310', ['dacia1310_body', 'dacia1310_fld', 'dacia1310_frd', 'dacia1310_bld', 'dacia1310_brd', 'dacia1310_hood', 'dacia1310_trunk'], 'old'),
    'golf': ('VW Golf', ['golf_body', 'golf_fld', 'golf_frd', 'golf_bld', 'golf_brd', 'golf_hood'], 'sedan'),
    'gtrr34': ('Nissan Skyline GT-R R34', ['gtrr34_body', 'gtrr34_fld', 'gtrr34_frd', 'gtrr34_hood', 'gtrr34_trunk'], 'sport'),
    'nissan_gtr': ('Nissan GT-R', ['nissan_gtr_body', 'nissan_gtr_fld', 'nissan_gtr_frd', 'nissan_gtr_hood', 'nissan_gtr_trunk'], 'sport'),
    'silvia': ('Nissan Silvia', ['silvia_body', 'silvia_fld', 'silvia_frd', 'silvia_hood'], 'sport'),
    'lexuspd': ('Lexus Poliție', ['lexuspd_body', 'lexuspd_fld', 'lexuspd_frd', 'lexuspd_bld', 'lexuspd_brd'], 'police'),
    'loganpd_r': ('Dacia Logan Poliție (RYL)', ['loganpd_body', 'loganpd_fld', 'loganpd_frd', 'loganpd_bld', 'loganpd_brd'], 'police'),
    'taxi_r': ('Taxi (RYL)', ['taxi_body', 'taxi_fld', 'taxi_frd', 'taxi_bld', 'taxi_brd'], 'sedan'),
    'mrbean': ('Mini (Mr. Bean)', ['mrbean_body', 'mrbean_fld', 'mrbean_frd', 'mrbean_hood', 'mrbean_trunk'], 'old'),
    'trawk': ('Jeep Trackhawk', ['trawk_body', 'trawk_fld', 'trawk_frd', 'trawk_bld', 'trawk_brd', 'trawk_hood'], 'suv'),
    'riot': ('Dubă Jandarmerie', ['riot_body', 'riot_fld', 'riot_frd', 'riot_bld', 'riot_brd'], 'van'),
    'police': ('Mașină Poliție', ['police_body'], 'police'),
    'sport': ('Mașină Sport', ['sport_body'], 'sport2'),
    'mysterymachine': ('Mystery Machine', ['mysterymachine_body'], 'van'),
    'roaderd': ('Roader (negru)', ['roaderd_body', 'roaderd_fld', 'roaderd_frd'], 'offroad'),
    'roaderp': ('Roader (Poliție)', ['roaderp_body', 'roaderp_fld', 'roaderp_frd'], 'offroad'),
    'roaders': ('Roader (roșu)', ['roaders_body', 'roaders_fld', 'roaders_frd'], 'offroad'),
}

# Roti, in coordonatele modelului: (z fata, z spate, y centru, raza). Citite de pe vederea laterala; "est" = arcada nu se vede, estimat.
WHEELS = {
    'supramk4': (21, -6, 0, 3.2), 'rs7': (18, -6, 0, 3.2), 'w140': (21, -3.5, 0.3, 3.1), 'sclass': (20.5, -7, 0, 3.2),
    'bmwe36': (21, -7, 0, 3.0),  # est
    'bmwm2': (19, -5, 0.5, 3.4), 'bmwm2pd': (19, -5, 0.5, 3.4),
    'challenger': (21, -6, 0, 3.2),  # est
    'dacia1310': (20, -4, -0.5, 2.9), 'golf': (18.5, -6.5, 0.5, 3.4), 'gtrr34': (21, -6.5, 0, 3.3), 'nissan_gtr': (21, -5, 0, 3.2),
    'silvia': (20, -6, 0.3, 3.2),
    'lexuspd': (20, -6, 0, 3.1),  # est
    'loganpd_r': (20.5, -2.5, 0, 3.0),  # est
    'taxi_r': (22, -6, 0, 3.1),  # est
    'mrbean': (17.5, -5, -0.5, 2.8),  # est
    'trawk': (20.5, -4.5, 0.5, 3.9), 'riot': (24, -7, 0, 3.4), 'police': (21, -6, 0, 3.0), 'sport': (22, -6, 0.5, 3.6),
    'mysterymachine': (15.5, -4.5, -1, 3.0),
    'roaderd': (22, -8, 1, 5.5), 'roaderp': (22, -8, 1, 5.5), 'roaders': (22, -8, 1, 5.5),
}

# tip -> (putere, rezervor, motor, sunet, locuri)
KIND = {
    'sport2': (24.0, 20000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 2),
    'sport': (21.0, 22000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 4),
    'sedan': (16.0, 25000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 4),
    'old': (11.0, 20000.0, 'vehicle:small_motor', 'vehicle:entity.sports_car.engine', 4),
    'police': (19.0, 25000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 4),
    'suv': (18.0, 30000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 4),
    'van': (12.0, 35000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 6),
    'offroad': (15.0, 30000.0, 'vehicle:large_motor', 'vehicle:entity.sports_car.engine', 2),
}

# ------------------------------------------------------------------ texturi

_index = None


def tex_index():
    global _index
    if _index is None:
        _index = {}
        for p in glob.glob(TEX + '/**/*.png', recursive=True):
            rel = os.path.relpath(p, TEX)[:-4].replace('\\', '/')
            if rel.startswith(('blips/', 'gui/')):
                continue
            _index.setdefault(rel.lower(), p)
    return _index


def clean(s):
    s = unicodedata.normalize('NFKD', s).encode('ascii', 'ignore').decode()
    s = s.lower().replace(' ', '_')
    s = re.sub(r'[^a-z0-9_./-]', '_', s)
    return re.sub(r'_+', '_', s).strip('_') or 'x'


copied = {}


def map_tex(ref):
    """ryl:supramk4/alt negru -> flowcityvehicles:vehicle/ryl/supramk4/alt_negru (copiaza PNG-ul). Vanilla ramane neschimbat."""
    ns, _, path = ref.rpartition(':')
    if ns in ('', 'minecraft'):
        return ref
    src = tex_index().get(path.lower())
    if src is None:
        return None
    dst_rel = '/'.join(clean(part) for part in path.split('/'))
    if dst_rel not in copied:
        dst = f'{OUT_TEX}/{dst_rel}.png'
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(src, dst)
        if os.path.exists(src + '.mcmeta'):
            shutil.copyfile(src + '.mcmeta', dst + '.mcmeta')
        copied[dst_rel] = src
    return f'{NS}:vehicle/ryl/{dst_rel}'


# ------------------------------------------------------------------ modele

def merge(cid, parts):
    textures = {}
    elements = []
    stats = collections.Counter()
    particle = None
    for i, part in enumerate(parts):
        m = json.load(open(f'{MODELS}/{part}.json', encoding='utf-8'))
        keymap = {}
        for k, ref in m.get('textures', {}).items():
            new = map_tex(ref)
            if new is None:
                stats['textura lipsa'] += 1
                continue
            if k == 'particle':
                particle = particle or new
                continue
            nk = f'p{i}_{clean(k)}'
            textures[nk] = new
            keymap['#' + k] = '#' + nk
        used = collections.Counter(keymap[f['texture']] for e in m['elements'] for f in e['faces'].values()
                                   if f.get('texture') in keymap)
        fallback = used.most_common(1)[0][0] if used else None
        for e in m['elements']:
            for c in e['from'] + e['to']:
                assert -16 <= c <= 32, (cid, part, c)
            r = e.get('rotation')
            if r and r.get('angle', 0) not in (0, 22.5, -22.5, 45, -45):
                raise SystemExit(f'{cid}/{part}: rotatie invalida {r}')
            good = [keymap[f['texture']] for f in e['faces'].values() if f.get('texture') in keymap]
            for name, f in list(e['faces'].items()):
                t = f.get('texture')
                if t in keymap:
                    f['texture'] = keymap[t]
                    continue
                # textura pierduta: luam una din acelasi cub (sau cea mai folosita in piesa)
                rep = collections.Counter(good).most_common(1)[0][0] if good else fallback
                if rep is None:
                    del e['faces'][name]
                    stats['fete scoase'] += 1
                else:
                    f['texture'] = rep
                    stats['fete #missing reparate'] += 1
            e.pop('name', None)
            elements.append(e)
    out = {'textures': dict(textures, particle=particle or next(iter(textures.values())))}
    out['elements'] = elements
    return out, stats


def half_width(model):
    xs = []
    for e in model['elements']:
        if e.get('rotation', {}).get('angle', 0):
            continue
        xs.append(max(abs(e['from'][0] - 8), abs(e['to'][0] - 8)))
    xs.sort()
    return xs[int(len(xs) * 0.97)] if xs else 9.0


def has_tint(model):
    return any('tintindex' in f for e in model['elements'] for f in e['faces'].values())


def props_for(cid, model, kind):
    fz, rz, cy, r = WHEELS[cid]
    # garda la sol minima (~0.16 blocuri): daca caroseria ar sta prea jos, rotile cresc in jos (varful rotii ramane
    # in arcada), iar masina se ridica odata cu ele (modul pune partea de jos a rotilor pe sol)
    ys = sorted(e['from'][1] for e in model['elements'] if not e.get('rotation', {}).get('angle', 0))
    low = ys[int(len(ys) * 0.03)]
    lack = 0.16 * 16 / SCALE - (low - (cy - r))
    if lack > 0:
        r += lack / 2
        cy -= lack / 2
    power, tank, engine, sound, nseats = KIND[kind]
    hw = half_width(model)
    s = round(r / 4.0, 3)          # diametrul rotii de baza = 8 px
    wx = round(max(4.0, hw - 3.6), 2)  # marginea interioara a rotii; latimea rotii = 4 px
    wheels = []
    for axle, z in (('front', fz), ('rear', rz)):
        for side in ('left', 'right'):
            w = {'axle': axle, 'offset': [wx, cy, round(z - 8, 2)], 'scale': [1.0, s, s], 'side': side}
            if axle == 'rear':
                w['particles'] = True
            wheels.append(w)
    ymin = min(e['from'][1] for e in model['elements'] if not e.get('rotation', {}).get('angle', 0))
    floor = round(max(ymin, cy - r) + 1.0, 2)
    base = fz - 8 - (fz - rz) * 0.62     # locurile din fata, cam la 38% din ampatament de la spate
    sx = round(min(4.4, hw * 0.48), 2)
    seats = [{'driver': True, 'position': [sx, floor, round(base, 2)]}, {'position': [-sx, floor, round(base, 2)]}]
    if nseats >= 4:
        seats += [{'position': [sx, floor, round(base - 8.5, 2)]}, {'position': [-sx, floor, round(base - 8.5, 2)]}]
    if nseats >= 6:
        seats += [{'position': [sx, floor, round(base - 16, 2)]}, {'position': [-sx, floor, round(base - 16, 2)]}]
    props = {
        'bodyTransform': {'scale': SCALE},
        'camera': {'distance': 6.0 if kind not in ('van', 'offroad') else 7.5},
        'canBePainted': has_tint(model),
        'canChangeWheels': True,
        'seats': seats,
        'wheels': wheels,
        'extended': {'vehicle:powered': {
            'energyCapacity': tank, 'enginePower': power, 'engineSound': sound, 'engineType': engine,
            'frontAxleOffset': round(fz - 8, 2), 'rearAxleOffset': round(rz - 8, 2),
            'maxEnginePitch': 1.4, 'minEnginePitch': 0.85, 'renderEngine': False,
            'fuelFillerTransform': {'rotation': [0.0, -90.0, 0.0], 'scale': 0.4,
                                    'translate': [-round(hw + 0.3, 1), round(cy + r + 1.5 - 8, 1), round(rz - 8 + r + 2, 1)]},
            'ignitionTransform': {'rotation': [-45.0, 0.0, 0.0], 'scale': 0.4,
                                  'translate': [-round(sx - 1.5, 1), round(floor + 6 - 8, 1), round(base + 6, 1)]}}},
    }
    width = round(min(2.4, 2 * hw * SCALE / 16), 2)
    ymax = max(e['to'][1] for e in model['elements'] if not e.get('rotation', {}).get('angle', 0))
    height = round(min(2.6, (ymax - (cy - r)) * SCALE / 16), 2)
    return props, width, height, hw


def main():
    os.makedirs(OUT_MODELS, exist_ok=True)
    os.makedirs(OUT_PROPS, exist_ok=True)
    catalog = []
    lang_ro, lang_en = {}, {}
    for cid, (name, parts, kind) in CARS.items():
        model, stats = merge(cid, parts)
        json.dump(model, open(f'{OUT_MODELS}/{cid}.json', 'w', encoding='utf-8'), separators=(',', ':'))
        props, w, h, hw = props_for(cid, model, kind)
        json.dump(props, open(f'{OUT_PROPS}/{cid}.json', 'w'), indent=2)
        catalog.append((cid, w, h))
        lang_ro[f'entity.{NS}.{cid}'] = name
        lang_en[f'entity.{NS}.{cid}'] = name.replace('Poliție', 'Police').replace('Mașină', 'Car').replace('Dubă Jandarmerie', 'Riot Van').replace('negru', 'black').replace('roșu', 'red')
        print(f'{cid:15} cuburi={len(model["elements"]):4} texturi={len(model["textures"]):3} hitbox={w}x{h} jumatate_latime={hw:.1f}', dict(stats))
    # limbile
    for code, d in (('ro_ro', lang_ro), ('en_us', lang_en)):
        p = f'{RES}/assets/{NS}/lang/{code}.json'
        cur = json.load(open(p, encoding='utf-8')) if os.path.exists(p) else {}
        cur.update(d)
        json.dump(cur, open(p, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
    # catalogul Java
    rows = ',\n'.join(f'        new Entry("{c}", {w}F, {h}F)' for c, w, h in catalog)
    java = f'''package ro.solarstudios.flowcity.vehicles;

/** Masinile RYL importate de tools/import_ryl.py (NU edita de mana: ruleaza din nou scriptul). */
public final class RylCatalog {{
    private RylCatalog() {{}}

    public static final class Entry {{
        public final String id;
        public final float width;
        public final float height;

        Entry(String id, float width, float height) {{
            this.id = id;
            this.width = width;
            this.height = height;
        }}
    }}

    public static final Entry[] CARS = {{
{rows}
    }};
}}
'''
    open(f'{JAVA}/RylCatalog.java', 'w').write(java)
    print('texturi copiate:', len(copied))


if __name__ == '__main__':
    main()
