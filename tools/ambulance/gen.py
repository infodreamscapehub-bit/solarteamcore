# Generatorul ambulantei FlowCity: geometrie (scara reala) -> modele JSON fVehicle, atlase PNG, .bbmodel
import json, math, os, sys, uuid, base64, io
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import paint as P

OUT = sys.argv[1] if len(sys.argv) > 1 else '/home/claude/amb/out'
S = 7.0 / 6.0          # scara corpului din proprietati (modelul JSON e micsorat ca sa incapa in -16..32)
DIRS = ('north', 'south', 'east', 'west', 'up', 'down')


class Box:
    def __init__(self, name, group, frm, to, faces, model='body'):
        self.name, self.group, self.frm, self.to, self.model = name, group, list(frm), list(to), model
        if isinstance(faces, str):
            faces = {d: faces for d in DIRS}
        self.faces = faces   # dir -> 'L' (livery) | material | ('glass', poly) | None


BOXES = []


def box(name, group, frm, to, faces='L', model='body'):
    BOXES.append(Box(name, group, frm, to, faces, model))


def only(dirs, mat):
    return {d: mat for d in dirs}


# ------------------------------------------------------------------ caroseria
box('caroserie', 'Caroserie', (-2, 3, -18), (18, 28, 20))
steps = [(20, 21, 27.2), (21, 22, 25.8), (22, 23, 24.3), (23, 24, 22.9), (24, 25, 21.4), (25, 26, 19.9)]
for i, (z1, z2, t) in enumerate(steps):
    box('parbriz_%d' % (i + 1), 'Caroserie/Parbriz', (-2, 3, z1), (18, t, z2))
for i, (z1, z2, t) in enumerate([(26, 28.6, 19.2), (28.6, 31.2, 18.7), (31.2, 33.4, 18.1)]):
    box('capota_%d' % (i + 1), 'Caroserie/Capota', (-2, 3, z1), (18, t, z2))
box('fata', 'Caroserie/Fata', (-1.6, 3, 33.4), (17.6, 17.8, 34))
box('plafon', 'Caroserie', (-1, 28, -17.4), (17, 29, 19.6))
box('bara_fata', 'Fata', (-2.4, 3, 34), (18.4, 8.6, 36))
box('bara_spate', 'Spate', (-2.4, 3, -20), (18.4, 7, -18))

# ------------------------------------------------------------------ fata
box('grila', 'Fata', (2.6, 9.0, 34), (13.4, 14.6, 34.4))
box('far_dreapta', 'Fata/Faruri', (-1.8, 11.0, 34), (2.6, 15.0, 34.3))
box('far_stanga', 'Fata/Faruri', (13.4, 11.0, 34), (17.8, 15.0, 34.3))
box('stergator_1', 'Fata', (1.0, 19.9, 25.2), (7.6, 20.1, 25.7), 'trim')
box('stergator_2', 'Fata', (8.6, 19.9, 25.2), (15.2, 20.1, 25.7), 'trim')
# oglinzi
box('oglinda_stanga_brat', 'Oglinzi', (18, 20.4, 19.6), (19.4, 21.0, 20.2), 'trim')
box('oglinda_stanga', 'Oglinzi', (19.2, 19.2, 19.4), (21.0, 24.4, 20.6), 'mirror')
box('oglinda_dreapta_brat', 'Oglinzi', (-3.4, 20.4, 19.6), (-2, 21.0, 20.2), 'trim')
box('oglinda_dreapta', 'Oglinzi', (-5.0, 19.2, 19.4), (-3.2, 24.4, 20.6), 'mirror')

# ------------------------------------------------------------------ spate
box('stop_dreapta', 'Spate', (-2, 8, -18.3), (-0.6, 19.6, -18))
box('stop_stanga', 'Spate', (16.6, 8, -18.3), (18, 19.6, -18))
box('maner_spate', 'Spate', (8.6, 12.0, -18.15), (10.2, 12.5, -18), 'chrome')

# ------------------------------------------------------------------ plafon + girofar
box('aer_conditionat', 'Plafon', (3, 29, -15.6), (13, 30.4, -9.2), 'roofunit')
box('antena', 'Plafon', (12, 29, 11.8), (12.4, 30.8, 12.2), 'trim')
box('rampa_baza', 'Girofar', (-0.6, 29, 14.6), (16.6, 29.5, 17.4), 'trim')
LB = [(-0.4, 3.8, 'blue'), (3.8, 7.6, 'blue'), (7.6, 8.4, 'white'), (8.4, 12.2, 'red'), (12.2, 16.4, 'red')]
for i, (x1, x2, c) in enumerate(LB):
    box('rampa_%d_%s' % (i + 1, c), 'Girofar', (x1, 29.5, 14.8), (x2, 30.5, 17.2), 'lens_%s_off' % c)
box('girofar_spate_dreapta', 'Girofar', (-1.0, 29, -17.4), (1.2, 30.2, -15.8), 'lens_blue_off')
box('girofar_spate_stanga', 'Girofar', (14.8, 29, -17.4), (17.0, 30.2, -15.8), 'lens_red_off')

# ------------------------------------------------------------------ aripi (arcade roti)
for zc, nm in ((29, 'fata'), (-11, 'spate')):
    for ang in (35, 60, 90, 120, 145, 168):
        if zc > 0 and ang < 40:
            continue
        a = math.radians(ang)
        z = zc + 7.4 * math.cos(a)
        y = 4 + 7.4 * math.sin(a)
        hz, hy = 1.25, 1.1
        z1, z2 = max(-20, z - hz), min(36, z + hz)
        for sx, (x1, x2) in (('d', (-2.6, -2.0)), ('s', (18.0, 18.6))):
            box('aripa_%s_%s_%d' % (nm, sx, ang), 'Arcade', (x1, max(3.0, y - hy), z1), (x2, y + hy, z2), 'arch')

# ------------------------------------------------------------------ detalii laterale
box('maner_usa_d', 'Detalii', (-2.2, 17.0, 14.0), (-2, 17.6, 15.6), 'chrome')
box('maner_usa_s', 'Detalii', (18, 17.0, 14.0), (18.2, 17.6, 15.6), 'chrome')
box('maner_culisanta', 'Detalii', (-2.2, 16.6, 10.0), (-2, 17.2, 11.4), 'chrome')
box('treapta_culisanta', 'Detalii', (-2.8, 3.4, -1.8), (-2, 4.2, 11.6), 'trim')
box('sina_culisanta', 'Detalii', (-2.12, 26.6, -2.6), (-2, 26.9, 12.3), 'trim')

# ------------------------------------------------------------------ geamuri (o singura fata, sticla)
cab = [(13.2, 19.4), (24.4, 19.4), (19.3, 26.6), (13.2, 26.6)]
poly_w = [((z - 13.2) / 11.2, (26.6 - y) / 7.2) for z, y in cab]
poly_e = [((24.4 - z) / 11.2, (26.6 - y) / 7.2) for z, y in cab]
box('geam_cabina_dreapta', 'Geamuri', (-2.03, 19.4, 13.2), (-2.03, 26.6, 24.4), {'west': ('glass', poly_w)})
box('geam_cabina_stanga', 'Geamuri', (18.03, 19.4, 13.2), (18.03, 26.6, 24.4), {'east': ('glass', poly_e)})
box('geam_spate_1', 'Geamuri', (-0.6, 22.0, -18.03), (6.8, 26.4, -18.03), {'north': ('glass', None)})
box('geam_spate_2', 'Geamuri', (9.2, 22.0, -18.03), (16.6, 26.4, -18.03), {'north': ('glass', None)})

# ------------------------------------------------------------------ interior
box('podea', 'Interior', (-1.4, 4.4, -17.4), (17.4, 4.6, 19.4), only(['up'], 'floor'))
box('tavan', 'Interior', (-1.4, 27.4, -17.4), (17.4, 27.6, 12.4), only(['down'], 'ceiling'))
box('perete_d', 'Interior/Compartiment', (-1.6, 4.6, -17.4), (-1.4, 27.4, 12.4), only(['east'], 'wall'))
box('perete_s', 'Interior/Compartiment', (17.4, 4.6, -17.4), (17.6, 27.4, 12.4), only(['west'], 'wall'))
box('usi_spate_interior', 'Interior/Compartiment', (-1.4, 4.6, -17.6), (17.4, 27.4, -17.4), only(['south'], 'wall'))
box('panou_usa_d', 'Interior/Cabina', (-1.6, 4.6, 12.8), (-1.4, 19.2, 20), only(['east'], 'door_panel'))
box('panou_usa_s', 'Interior/Cabina', (17.4, 4.6, 12.8), (17.6, 19.2, 20), only(['west'], 'door_panel'))
box('perete_despartitor', 'Interior', (-1.4, 4.6, 12.4), (17.4, 27.4, 12.8), only(['north', 'south'], 'partition'))
box('bord', 'Interior/Cabina', (-1.4, 13.2, 18.6), (17.4, 17.6, 21.6), {'north': 'dash', 'up': 'dash', 'down': 'dash'})
box('bord_ceasuri', 'Interior/Cabina', (12.0, 17.6, 19.0), (17.0, 18.6, 20.4), {'north': 'dash', 'up': 'dash', 'east': 'dash', 'west': 'dash'})
for nm, x1, x2 in (('sofer', 11.6, 17.0), ('pasager', -1.0, 4.4)):
    box('scaun_%s_sezut' % nm, 'Interior/Scaune', (x1, 5.4, 14.4), (x2, 7.4, 19.0), 'seat')
    box('scaun_%s_spatar' % nm, 'Interior/Scaune', (x1, 7.4, 13.2), (x2, 17.4, 14.4), 'seat')
    box('scaun_%s_tetiera' % nm, 'Interior/Scaune', (x1 + 1.0, 17.4, 13.4), (x2 - 1.0, 19.8, 14.2), 'seat')
box('targa_cadru', 'Interior/Medical', (3.0, 4.6, -16.0), (9.4, 8.2, 2.0), 'chrome')
box('targa_saltea', 'Interior/Medical', (3.2, 8.2, -15.8), (9.2, 9.4, 1.8), 'mattress')
box('targa_perna', 'Interior/Medical', (3.6, 9.4, -0.6), (8.8, 10.0, 1.4), 'pillow')
box('scaun_medic_sezut', 'Interior/Medical', (3.4, 5.4, 4.6), (8.6, 7.4, 8.4), 'seat')
box('scaun_medic_spatar', 'Interior/Medical', (3.4, 7.4, 8.4), (8.6, 16.4, 9.4), 'seat')
box('dulapuri', 'Interior/Medical', (13.4, 4.6, -17.4), (17.4, 26.8, 6.0), {'west': 'cabinet', 'up': 'cabinet', 'north': 'cabinet', 'south': 'cabinet'})
box('blat', 'Interior/Medical', (12.4, 11.4, -6.0), (13.4, 12.0, 6.0), {'west': 'counter', 'up': 'counter', 'down': 'counter'})
box('monitor', 'Interior/Medical', (12.8, 12.0, -3.0), (13.4, 15.6, 0.0), {'west': 'monitor', 'up': 'monitor', 'north': 'monitor', 'south': 'monitor'})
box('oxigen_1', 'Interior/Medical', (-1.2, 4.6, -12.0), (0.6, 15.0, -10.2), {'east': 'oxygen', 'up': 'oxygen', 'north': 'oxygen', 'south': 'oxygen'})
box('oxigen_2', 'Interior/Medical', (-1.2, 4.6, -9.6), (0.6, 15.0, -7.8), {'east': 'oxygen', 'up': 'oxygen', 'north': 'oxygen', 'south': 'oxygen'})
box('geanta_medicala', 'Interior/Medical', (-1.2, 4.6, -6.6), (1.8, 7.4, -2.6), 'bag')

# ------------------------------------------------------------------ girofaruri aprinse (modele separate)
INF = 0.05
for i, (x1, x2, c) in enumerate(LB):
    if c == 'white':
        continue
    m = 'lights_a' if c == 'blue' else 'lights_b'
    box('rampa_%d_%s_on' % (i + 1, c), 'Girofar', (x1 - INF, 29.5 - INF, 14.8 - INF), (x2 + INF, 30.5 + INF, 17.2 + INF), 'lens_%s_on' % c, m)
box('spate_d_on', 'Girofar', (-1.0 - INF, 29 - INF, -17.4 - INF), (1.2 + INF, 30.2 + INF, -15.8 + INF), 'lens_blue_on', 'lights_a')
box('spate_s_on', 'Girofar', (14.8 - INF, 29 - INF, -17.4 - INF), (17.0 + INF, 30.2 + INF, -15.8 + INF), 'lens_red_on', 'lights_b')
box('grila_d_on', 'Girofar', (3.2, 9.5, 34.4), (5.0, 10.6, 34.5), only(['south', 'east', 'west', 'up'], 'lens_blue_on'), 'lights_a')
box('grila_s_on', 'Girofar', (11.0, 9.5, 34.4), (12.8, 10.6, 34.5), only(['south', 'east', 'west', 'up'], 'lens_blue_on'), 'lights_b')


# ------------------------------------------------------------------ pictura fetelor
CV = {'west': P.side(True), 'east': P.side(False), 'south': P.front(), 'north': P.rear(), 'up': P.top(), 'down': P.bottom()}


def face_rect(b, d):
    (x1, y1, z1), (x2, y2, z2) = b.frm, b.to
    if d in ('west', 'east'):
        return CV[d].crop(z1, z2, y1, y2)
    if d in ('north', 'south'):
        return CV[d].crop(x1, x2, y1, y2)
    return CV[d].crop(x1, x2, z1, z2)


def dims(b, d):
    (x1, y1, z1), (x2, y2, z2) = b.frm, b.to
    w = {'west': z2 - z1, 'east': z2 - z1, 'north': x2 - x1, 'south': x2 - x1, 'up': x2 - x1, 'down': x2 - x1}[d]
    h = {'west': y2 - y1, 'east': y2 - y1, 'north': y2 - y1, 'south': y2 - y1, 'up': z2 - z1, 'down': z2 - z1}[d]
    return w, h


def category(spec, d):
    if spec == 'L':
        return {'south': 'front', 'north': 'rear'}.get(d, 'body')
    if isinstance(spec, tuple):
        return 'glass'
    if spec.startswith('lens_'):
        return 'lights'
    if spec in ('trim', 'arch', 'chrome', 'mirror', 'roofunit'):
        return 'trim'
    return 'interior'


def render_face(b, d, spec):
    if spec == 'L':
        return face_rect(b, d)
    w, h = dims(b, d)
    dens = 4 if category(spec, d) == 'interior' else P.PX
    W, H = max(2, round(w * dens)), max(2, round(h * dens))
    if isinstance(spec, tuple):
        return P.glass_pane(W, H, spec[1], seed=hash(b.name) & 0xff)
    return P.material(spec, W, H, d)


PAD = 2


def pack(items, width):
    """Rafturi simple; intoarce pozitiile si inaltimea totala (putere a lui 2)."""
    items = sorted(items, key=lambda it: -it['img'].height)
    x = y = row = 0
    for it in items:
        w, h = it['img'].width + 2 * PAD, it['img'].height + 2 * PAD
        if x + w > width:
            x, y, row = 0, y + row, 0
        it['pos'] = (x + PAD, y + PAD)
        x += w
        row = max(row, h)
    total = y + row
    H = 16
    while H < total:
        H *= 2
    return H


def bleed(atlas, img, pos):
    x, y = pos
    atlas.paste(img, (x, y))
    w, h = img.size
    for k in range(1, PAD + 1):
        atlas.paste(img.crop((0, 0, w, 1)), (x, y - k))
        atlas.paste(img.crop((0, h - 1, w, h)), (x, y + h - 1 + k))
        atlas.paste(img.crop((0, 0, 1, h)), (x - k, y))
        atlas.paste(img.crop((w - 1, 0, w, h)), (x + w - 1 + k, y))
    for cx, cy, sx, sy in ((0, 0, -1, -1), (w - 1, 0, 1, -1), (0, h - 1, -1, 1), (w - 1, h - 1, 1, 1)):
        c = img.getpixel((cx, cy))
        for i in range(1, PAD + 1):
            for j in range(1, PAD + 1):
                atlas.putpixel((x + cx + sx * i, y + cy + sy * j), c)


faces = []
for b in BOXES:
    for d, spec in b.faces.items():
        if spec is None:
            continue
        img = render_face(b, d, spec).convert('RGBA')
        faces.append({'box': b, 'dir': d, 'spec': spec, 'cat': category(spec, d), 'img': img})

CATS = ['body', 'front', 'rear', 'glass', 'lights', 'trim', 'interior']
ATLAS = {}
os.makedirs(OUT + '/textures', exist_ok=True)
for c in CATS:
    its = [f for f in faces if f['cat'] == c]
    if not its:
        continue
    W = 1024 if c in ('body',) else 512
    while max(f['img'].width for f in its) + 2 * PAD > W:
        W *= 2
    H = pack(its, W)
    atlas = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    for f in its:
        bleed(atlas, f['img'], f['pos'])
        x, y = f['pos']
        f['uv'] = [x * 16 / W, y * 16 / H, (x + f['img'].width) * 16 / W, (y + f['img'].height) * 16 / H]
    ATLAS[c] = atlas
    atlas.save('%s/textures/%s.png' % (OUT, c))

# logo separat (livrabil)
P.flow_logo(256).save(OUT + '/textures/logo.png')
P.star_of_life(256).save(OUT + '/textures/star_of_life.png')


def M(p):
    """scara reala -> coordonate model (pivot 8,0,8)."""
    return [round(8 + (p[0] - 8) / S, 4), round(p[1] / S, 4), round(8 + (p[2] - 8) / S, 4)]


TEX_ID = {c: 'fvehicle:vehicle/flow/ambulance/%s' % c for c in CATS}


def model_json(model):
    used = sorted({f['cat'] for f in faces if f['box'].model == model}, key=CATS.index)
    els = []
    for b in BOXES:
        if b.model != model:
            continue
        fs = {}
        for f in faces:
            if f['box'] is b:
                fs[f['dir']] = {'uv': [round(v, 5) for v in f['uv']], 'texture': '#' + f['cat']}
        lo, hi = M(b.frm), M(b.to)
        for k in range(3):
            assert -16 <= lo[k] <= 32 and -16 <= hi[k] <= 32, (b.name, lo, hi)
        els.append({'name': b.name, 'from': lo, 'to': hi, 'faces': fs})
    tex = {c: TEX_ID[c] for c in used}
    tex['particle'] = TEX_ID['body']
    return {'credit': 'FlowCity Roleplay - Ambulanta FC-MED-001 (generat)', 'textures': tex, 'elements': els}


os.makedirs(OUT + '/models', exist_ok=True)
for m, fn in (('body', 'ambulance'), ('lights_a', 'ambulance_lights_a'), ('lights_b', 'ambulance_lights_b')):
    json.dump(model_json(m), open('%s/models/%s.json' % (OUT, fn), 'w'), indent=1)


# ------------------------------------------------------------------ Blockbench
def bbmodel(model, name):
    used = [c for c in CATS if c in ATLAS and any(f['cat'] == c and f['box'].model == model for f in faces)]
    tex = []
    for i, c in enumerate(used):
        buf = io.BytesIO()
        ATLAS[c].save(buf, 'PNG')
        tex.append({'path': '', 'name': c + '.png', 'folder': 'vehicle/flow/ambulance', 'namespace': 'fvehicle', 'id': str(i),
                    'width': ATLAS[c].width, 'height': ATLAS[c].height, 'uv_width': 16, 'uv_height': 16,
                    'particle': c == 'body', 'render_mode': 'default', 'render_sides': 'auto', 'visible': True,
                    'mode': 'bitmap', 'saved': True, 'uuid': str(uuid.uuid4()),
                    'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()})
    els, groups = [], {}
    for b in BOXES:
        if b.model != model:
            continue
        u = str(uuid.uuid4())
        fs = {}
        for d in DIRS:
            f = next((f for f in faces if f['box'] is b and f['dir'] == d), None)
            fs[d] = {'uv': [round(v, 5) for v in f['uv']], 'texture': used.index(f['cat'])} if f else {'uv': [0, 0, 0, 0], 'texture': None}
        els.append({'name': b.name, 'box_uv': False, 'rescale': False, 'locked': False, 'render_order': 'default',
                    'allow_mirror_modeling': True, 'from': M(b.frm), 'to': M(b.to), 'autouv': 0, 'color': 0,
                    'origin': [8, 0, 8], 'faces': fs, 'type': 'cube', 'uuid': u})
        groups.setdefault(b.group, []).append(u)
    # arbore de grupuri ("A/B")
    root = []
    nodes = {}

    def node(path):
        if path in nodes:
            return nodes[path]
        n = {'name': path.split('/')[-1], 'origin': [8, 0, 8], 'color': 0, 'uuid': str(uuid.uuid4()), 'export': True,
             'mirror_uv': False, 'isOpen': False, 'locked': False, 'visibility': True, 'autouv': 0, 'children': []}
        nodes[path] = n
        if '/' in path:
            node(path.rsplit('/', 1)[0])['children'].append(n)
        else:
            root.append(n)
        return n
    for g, us in groups.items():
        node(g)['children'].extend(us)
    return {'meta': {'format_version': '4.10', 'model_format': 'java_block', 'box_uv': False},
            'name': name, 'model_identifier': '', 'parent': '', 'ambientocclusion': False, 'front_gui_light': False,
            'visible_box': [1, 1, 0], 'variable_placeholders': '', 'variable_placeholder_buttons': [],
            'unhandled_root_fields': {}, 'resolution': {'width': 16, 'height': 16},
            'elements': els, 'outliner': root, 'textures': tex}


os.makedirs(OUT + '/blockbench', exist_ok=True)
json.dump(bbmodel('body', 'FlowCity_Ambulance'), open(OUT + '/blockbench/FlowCity_Ambulance.bbmodel', 'w'))
json.dump(bbmodel('lights_a', 'FlowCity_Ambulance_lights_a'), open(OUT + '/blockbench/FlowCity_Ambulance_lights_a.bbmodel', 'w'))
json.dump(bbmodel('lights_b', 'FlowCity_Ambulance_lights_b'), open(OUT + '/blockbench/FlowCity_Ambulance_lights_b.bbmodel', 'w'))
print('elements', sum(1 for b in BOXES if b.model == 'body'), 'faces', len(faces), {c: ATLAS[c].size for c in ATLAS})
