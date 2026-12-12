# Randare software (ortografica) a modelelor JSON exportate, ca verificare + foaie cu 6 vederi.
import json, math, sys, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = sys.argv[1] if len(sys.argv) > 1 else '/home/claude/amb/out'
S = 7.0 / 6.0
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.62, 'west': 0.62}
NORM = {'up': (0, 1, 0), 'down': (0, -1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0)}


def R(p):  # model -> real
    return np.array([8 + (p[0] - 8) * S, p[1] * S, 8 + (p[2] - 8) * S])


def corners(lo, hi, d):
    x1, y1, z1 = lo
    x2, y2, z2 = hi
    # (stanga-sus, dreapta-sus, stanga-jos) privit din exterior, ca la UV-urile vanilla
    return {
        'north': ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1)),
        'south': ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2)),
        'west': ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1)),
        'east': ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2)),
        'up': ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2)),
        'down': ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1)),
    }[d]


def load_quads(name, tex_cache, emissive=False, skip=()):
    m = json.load(open('%s/models/%s.json' % (OUT, name)))
    quads = []
    for e in m['elements']:
        if any(e['name'].startswith(p) for p in skip):
            continue
        lo, hi = R(e['from']), R(e['to'])
        for d, f in e['faces'].items():
            key = f['texture'][1:]
            if key not in tex_cache:
                tex_cache[key] = np.asarray(Image.open('%s/textures/%s.png' % (OUT, key)).convert('RGBA')).astype(np.float32)
            quads.append({'c': [np.array(c, float) for c in corners(lo, hi, d)], 'n': NORM[d], 'tex': tex_cache[key],
                          'uv': f['uv'], 'shade': 1.0 if emissive else SHADE[d], 'emit': emissive})
    return quads


def wheel_quads(zc, side):
    """Roata aproximativa doar pentru previzualizare (in joc rotile vin din fVehicle)."""
    r, yc = 6.4, 4.0
    x_out, x_in = (-6.0, -2.0) if side < 0 else (22.0, 18.0)
    n = 20
    S_ = 64
    disc = Image.new('RGBA', (S_, S_), (0, 0, 0, 0))
    dd = ImageDraw.Draw(disc)
    dd.ellipse([0, 0, S_ - 1, S_ - 1], fill=(18, 18, 20, 255))
    dd.ellipse([12, 12, S_ - 13, S_ - 13], fill=(40, 42, 46, 255))
    for k in range(6):
        a = k * math.pi / 3
        dd.line([(S_ / 2, S_ / 2), (S_ / 2 + 19 * math.cos(a), S_ / 2 + 19 * math.sin(a))], fill=(24, 25, 28, 255), width=4)
    dd.ellipse([26, 26, 38, 38], fill=(70, 72, 78, 255))
    disc = np.asarray(disc).astype(np.float32)
    tread = np.full((4, 4, 4), 255, np.float32)
    tread[..., :3] = 22
    q = []
    lo = (x_out, yc - r, zc - r)
    hi = (x_out, yc + r, zc + r)
    d = 'west' if side < 0 else 'east'
    q.append({'c': [np.array(c, float) for c in corners(lo, hi, d)], 'n': NORM[d], 'tex': disc, 'uv': [0, 0, 16, 16], 'shade': SHADE[d], 'emit': False})
    for k in range(n):
        a1, a2 = 2 * math.pi * k / n, 2 * math.pi * (k + 1) / n
        p1 = (zc + r * math.cos(a1), yc + r * math.sin(a1))
        p2 = (zc + r * math.cos(a2), yc + r * math.sin(a2))
        nm = ((math.cos((a1 + a2) / 2)), math.sin((a1 + a2) / 2))
        c0 = np.array([x_in, p1[1], p1[0]]); c1 = np.array([x_out, p1[1], p1[0]]); c2 = np.array([x_in, p2[1], p2[0]])
        sh = 0.45 + 0.4 * max(0, nm[1])
        q.append({'c': [c0, c1, c2], 'n': (0, nm[1], nm[0]), 'tex': tread, 'uv': [0, 0, 16, 16], 'shade': sh, 'emit': False, 'twoside': True})
    return q


def camera(yaw, pitch):
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    # vector spre camera: yaw 0 = din fata (+z)
    fwd = np.array([-sy * cp, -sp, -cy * cp])        # directia privirii
    right = np.array([cy, 0, -sy])
    up = np.cross(right, fwd)
    return fwd, right, up


def render(quads, yaw, pitch, W, H, scale, center=(8, 14, 8)):
    fwd, right, up = camera(yaw, pitch)
    ctr = np.array(center, float)
    col = np.zeros((H, W, 3), np.float32)
    emit = np.zeros((H, W), np.float32)
    zb = np.full((H, W), np.inf, np.float32)
    mask = np.zeros((H, W), bool)
    for q in quads:
        n = np.array(q['n'], float)
        if not q.get('twoside') and np.dot(n, fwd) >= -1e-6:
            continue
        P = [((c - ctr) @ right * scale + W / 2, -(c - ctr) @ up * scale + H / 2, (c - ctr) @ fwd) for c in q['c']]
        p0, pa, pb = [np.array(p) for p in P]
        ea, eb = pa - p0, pb - p0
        p3 = p0 + ea + eb
        xs = [p0[0], pa[0], pb[0], p3[0]]; ys = [p0[1], pa[1], pb[1], p3[1]]
        x0, x1 = max(0, int(math.floor(min(xs)))), min(W - 1, int(math.ceil(max(xs))))
        y0, y1 = max(0, int(math.floor(min(ys)))), min(H - 1, int(math.ceil(max(ys))))
        if x1 < x0 or y1 < y0:
            continue
        det = ea[0] * eb[1] - ea[1] * eb[0]
        if abs(det) < 1e-9:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
        dx, dy = gx - p0[0], gy - p0[1]
        a = (dx * eb[1] - dy * eb[0]) / det
        b = (ea[0] * dy - ea[1] * dx) / det
        ins = (a >= 0) & (a <= 1) & (b >= 0) & (b <= 1)
        if not ins.any():
            continue
        z = p0[2] + a * ea[2] + b * eb[2]
        tex = q['tex']
        th, tw = tex.shape[:2]
        u1, v1, u2, v2 = q['uv']
        uu = (u1 + (u2 - u1) * a) / 16 * tw
        vv = (v1 + (v2 - v1) * b) / 16 * th
        ui = np.clip(uu.astype(int), 0, tw - 1)
        vi = np.clip(vv.astype(int), 0, th - 1)
        t = tex[vi, ui]
        ok = ins & (t[..., 3] > 25) & (z < zb[y0:y1 + 1, x0:x1 + 1])
        sub = zb[y0:y1 + 1, x0:x1 + 1]
        sub[ok] = z[ok]
        col[y0:y1 + 1, x0:x1 + 1][ok] = t[..., :3][ok] * q['shade']
        emit[y0:y1 + 1, x0:x1 + 1][ok] = 1.0 if q['emit'] else 0.0
        mask[y0:y1 + 1, x0:x1 + 1][ok] = True
    return col, emit, mask


def view(quads, yaw, pitch, W, H, scale, center=(8, 14, 8)):
    ss = 2
    col, emit, mask = render(quads, yaw, pitch, W * ss, H * ss, scale * ss, center)
    img = Image.fromarray(np.clip(col, 0, 255).astype(np.uint8)).resize((W, H), Image.LANCZOS)
    m = Image.fromarray((mask * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS)
    glow_src = Image.fromarray((np.clip(col, 0, 255) * emit[..., None]).astype(np.uint8)).resize((W, H), Image.LANCZOS)
    glow = glow_src.filter(ImageFilter.GaussianBlur(9))
    return img, m, glow


def bg(W, H):
    g = np.linspace(0, 1, H)[:, None]
    top = np.array([52, 62, 84]); bot = np.array([30, 37, 52])
    arr = (top * (1 - g) + bot * g)[:, None, :].repeat(W, 1)[:, :, 0, :] if False else (top[None, None, :] * (1 - g[..., None]) + bot[None, None, :] * g[..., None]).repeat(W, 1)
    return Image.fromarray(arr.astype(np.uint8))


def panel(quads, yaw, pitch, W, H, scale, center=(8, 14, 8)):
    base = bg(W, H).convert('RGBA')
    img, m, glow = view(quads, yaw, pitch, W, H, scale, center)
    # umbra pe sol
    sh = Image.new('L', (W, H), 0)
    ImageDraw.Draw(sh).ellipse([W * 0.12, H * 0.70, W * 0.88, H * 0.86], fill=120)
    sh = sh.filter(ImageFilter.GaussianBlur(14))
    base = Image.composite(Image.new('RGBA', (W, H), (12, 14, 20, 255)), base, sh)
    base.paste(img, (0, 0), m)
    g = np.asarray(glow).astype(np.float32) * 1.6
    b = np.asarray(base.convert('RGB')).astype(np.float32)
    out = np.clip(b + g, 0, 255).astype(np.uint8)
    return Image.fromarray(out)


if __name__ == '__main__':
    cache = {}
    quads = load_quads('ambulance', cache)
    lit = load_quads('ambulance_lights_a', cache, True) + load_quads('ambulance_lights_b', cache, True)
    for zc in (29, -11):
        for s in (-1, 1):
            quads += wheel_quads(zc, s)
    allq = quads + lit
    W, H = 520, 330
    views = [(38, 22, 'Fata-stanga'), (0, 0, 'Fata'), (180, 0, 'Spate'), (90, 89.9, 'Sus'), (90, 0, 'Stanga'), (-90, 0, 'Dreapta')]
    # yaw: unghiul din care vine camera; 180 = privit din fata (+z)
    tiles = []
    for yaw, pitch, nm in views:
        sc = 7.2 if nm in ('Stanga', 'Dreapta', 'Sus') else (8.2 if nm == 'Fata-stanga' else 8.4)
        ctr = (8, 14, 8) if nm != 'Sus' else (8, 14, 8)
        t = panel(allq, yaw, pitch, W, H, sc, ctr)
        tiles.append((t, nm))
        t.save('%s/view_%s.png' % (OUT, nm))
    sheet = Image.new('RGB', (W * 3 + 40, H * 2 + 30 + 150), (26, 31, 44))
    for i, (t, nm) in enumerate(tiles):
        sheet.paste(t, (10 + (i % 3) * (W + 10), 10 + (i // 3) * (H + 10)))
    sheet.save(OUT + '/sheet_raw.png')
    print('ok')
