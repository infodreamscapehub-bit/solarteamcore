#!/usr/bin/env python3
"""Genereaza vestele tactice integrate in FlowCityCore (pachetul gear): logo-uri originale pe facțiuni (piept / spate / maneca / insigna), texturile
modelelor 3D, iconitele, modelele de item, traducerile, catalogul Java (geometria fiecarei veste) si vests.yml pentru plugin.
Tot ce e aici e desenat de la zero (nimic copiat din alte moduri/organizatii).
Rulare:  python3 tools/gen_tactical.py   (din radacina repo-ului)"""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
CORE = os.path.join(ROOT, "mod/src/main")
RES = os.path.join(CORE, "resources/assets/flowcitycore")
JAVA = os.path.join(CORE, "java/ro/solarstudios/flowcity/gear/TacCatalog.java")
PLUGIN_YML = os.path.join(ROOT, "plugin/src/main/resources/vests.yml")
FC_LOGO = os.path.join(ROOT, "mod/src/main/resources/assets/flowcitycore/textures/gui/logo.png")
TEX, S = 128, 8
FONTS = ["/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]

def font(px):
    for f in FONTS:
        if os.path.exists(f):
            return ImageFont.truetype(f, px)
    return ImageFont.load_default()

def mul(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3])

# ----------------------------------------------------------------------------------------------- logo-uri
GOLD, SILVER = (222, 178, 70), (206, 212, 222)
FACTIONS = {  # nume afisat pe emblema, culori
    "police": dict(word="POLICE", fill=(22, 36, 74), edge=SILVER, glow=GOLD),
    "ems": dict(word="PARAMEDIC", fill=(24, 28, 36), edge=(240, 240, 244), glow=(206, 34, 44)),
    "fire": dict(word="FIRE RESCUE", fill=(20, 20, 24), edge=(232, 112, 24), glow=(250, 190, 40)),
    "security": dict(word="SECURITY", fill=(16, 16, 20), edge=GOLD, glow=GOLD),
    "mechanic": dict(word="MECHANIC", fill=(40, 46, 56), edge=(232, 132, 30), glow=(200, 206, 214)),
    "civil": dict(word="FLOWCITY", fill=(30, 34, 42), edge=SILVER, glow=SILVER),
}

def shield(d, W, fill, edge):
    pts = [(0.16, 0.06), (0.84, 0.06), (0.86, 0.50), (0.5, 0.95), (0.14, 0.50)]
    P = [(x * W, y * W) for x, y in pts]
    d.polygon(P, fill=edge)
    cx, cy = W * 0.5, W * 0.5
    inner = [((x - 0.5) * 0.90 + 0.5, (y - 0.5) * 0.90 + 0.5 + 0.002) for x, y in pts]
    d.polygon([(x * W, y * W) for x, y in inner], fill=fill)

def star(d, cx, cy, r, col, n=5):
    P = []
    for i in range(n * 2):
        a = -math.pi / 2 + i * math.pi / n
        rr = r if i % 2 == 0 else r * 0.42
        P.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    d.polygon(P, fill=col)

def rot_rect(d, cx, cy, w, h, ang, col):
    a = math.radians(ang)
    c, s = math.cos(a), math.sin(a)
    P = [(cx + x * c - y * s, cy + x * s + y * c) for x, y in [(-w / 2, -h / 2), (w / 2, -h / 2), (w / 2, h / 2), (-w / 2, h / 2)]]
    d.polygon(P, fill=col)

def emblem(fac, word=True):
    """Emblema (RGBA 512) a facțiunii. Totul vectorial, supraesantionat 2x."""
    if fac == "civil":
        lg = Image.open(FC_LOGO).convert("RGBA")
        lg = lg.crop(lg.getbbox())
        out = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
        lg = lg.resize((480, int(480 * lg.height / lg.width)), Image.LANCZOS)
        out.alpha_composite(lg, (16, (512 - lg.height) // 2))
        return out
    W = 1024
    im = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    f = FACTIONS[fac]
    if fac == "ems":
        d.regular_polygon((W / 2, W / 2, W * 0.47), 6, rotation=0, fill=f["edge"])
        d.regular_polygon((W / 2, W / 2, W * 0.42), 6, rotation=0, fill=f["fill"])
        for a in (0, 60, 120):
            rot_rect(d, W / 2, W * 0.44, W * 0.62, W * 0.15, a, (250, 250, 252))
        for a in (0, 60, 120):
            rot_rect(d, W / 2, W * 0.44, W * 0.58, W * 0.11, a, f["glow"])
    elif fac == "mechanic":
        d.ellipse((W * 0.06, W * 0.06, W * 0.94, W * 0.94), fill=f["edge"])
        d.ellipse((W * 0.10, W * 0.10, W * 0.90, W * 0.90), fill=f["fill"])
        cx = cy = W * 0.5
        for k in range(10):
            rot_rect(d, cx + math.cos(math.radians(k * 36)) * W * 0.28, cy * 0.9 + math.sin(math.radians(k * 36)) * W * 0.28 * 0.9, W * 0.09, W * 0.13, k * 36 + 90, f["edge"])
        d.ellipse((cx - W * 0.25, cy * 0.9 - W * 0.25, cx + W * 0.25, cy * 0.9 + W * 0.25), fill=f["edge"])
        d.ellipse((cx - W * 0.12, cy * 0.9 - W * 0.12, cx + W * 0.12, cy * 0.9 + W * 0.12), fill=f["fill"])
        rot_rect(d, cx, cy * 0.9, W * 0.62, W * 0.08, 40, f["glow"])
        rot_rect(d, cx, cy * 0.9, W * 0.62, W * 0.08, -40, f["glow"])
    else:
        shield(d, W, f["fill"], f["edge"])
        if fac == "police":
            star(d, W * 0.5, W * 0.27, W * 0.15, f["glow"])
            for i, (x, h) in enumerate([(0.28, 0.10), (0.36, 0.17), (0.44, 0.12), (0.52, 0.2), (0.60, 0.14), (0.68, 0.09)]):
                d.rectangle((W * x, W * (0.60 - h), W * (x + 0.07), W * 0.60), fill=mul(f["fill"], 2.0))
        elif fac == "fire":
            fl = [(0.5, 0.12), (0.64, 0.32), (0.70, 0.46), (0.62, 0.60), (0.5, 0.66), (0.38, 0.60), (0.30, 0.46), (0.38, 0.34), (0.43, 0.42), (0.46, 0.28)]
            d.polygon([(x * W, y * W) for x, y in fl], fill=f["edge"])
            fl2 = [(0.5, 0.34), (0.58, 0.48), (0.54, 0.60), (0.5, 0.62), (0.44, 0.55), (0.46, 0.45)]
            d.polygon([(x * W, y * W) for x, y in fl2], fill=f["glow"])
            rot_rect(d, W * 0.5, W * 0.56, W * 0.62, W * 0.045, 28, (176, 182, 190))
            rot_rect(d, W * 0.5, W * 0.56, W * 0.62, W * 0.045, -28, (176, 182, 190))
        elif fac == "security":
            star(d, W * 0.5, W * 0.30, W * 0.14, f["glow"], 6)
            for k, w in enumerate((0.30, 0.22, 0.14)):
                d.polygon([(W * (0.5 - w), W * (0.46 + k * 0.07)), (W * 0.5, W * (0.52 + k * 0.07)), (W * (0.5 + w), W * (0.46 + k * 0.07)),
                           (W * (0.5 + w), W * (0.50 + k * 0.07)), (W * 0.5, W * (0.56 + k * 0.07)), (W * (0.5 - w), W * (0.50 + k * 0.07))], fill=f["glow"])
    if word:
        txt = f["word"]
        px = int(W * (0.115 if len(txt) <= 7 else 0.085))
        ft = font(px)
        bb = ft.getbbox(txt)
        y = W * (0.675 if fac in ("police", "security") else (0.70 if fac == "fire" else 0.80))
        d.text((W / 2 - (bb[2] - bb[0]) / 2 - bb[0], y), txt, font=ft, fill=(244, 244, 246), stroke_width=4, stroke_fill=(8, 8, 12))
    return im.resize((512, 512), Image.LANCZOS)

def save_logos():
    for sub in ("logos", "patches", "badges"):
        os.makedirs(os.path.join(RES, "textures", sub), exist_ok=True)
    em = {}
    for fac in FACTIONS:
        e = emblem(fac)
        em[fac] = e
        e.resize((128, 128), Image.LANCZOS).save(os.path.join(RES, "textures/logos/%s_chest.png" % fac))
        e.resize((256, 256), Image.LANCZOS).save(os.path.join(RES, "textures/logos/%s_back.png" % fac))
        e.resize((48, 48), Image.LANCZOS).save(os.path.join(RES, "textures/patches/%s_sleeve.png" % fac))
        b = emblem(fac, word=False).resize((64, 64), Image.LANCZOS)
        # insigna metalica: emblema fara text pe un disc de metal
        disc = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        ImageDraw.Draw(disc).ellipse((1, 1, 62, 62), fill=(168, 150, 96, 255), outline=(236, 214, 140, 255), width=2)
        disc.alpha_composite(b.resize((44, 44), Image.LANCZOS), (10, 10))
        disc.save(os.path.join(RES, "textures/badges/%s_badge.png" % fac))
    return em

# ----------------------------------------------------------------------------------------------- catalog
# id, factiune, tip (nume RO), nume EN, categorie gameplay, forma, tesatura, accent, titlu spate, subtitlu, culoare text
def shp(plates="none", cumm=False, pouches=0, radio=False, collar=False, pads=False, badge=True, sleeve=True, groin=False, cargo=False, hivis=False, buckle=False):
    return dict(plates=plates, cumm=cumm, pouches=pouches, radio=radio, collar=collar, pads=pads, badge=badge, sleeve=sleeve, groin=groin, cargo=cargo, hivis=hivis, buckle=buckle)

BLK, NAVY, RED, ORG, KHK, OLV, GRY = (30, 32, 38), (26, 38, 70), (150, 26, 32), (214, 104, 22), (124, 112, 80), (62, 76, 52), (92, 96, 104)
V = [
    ("police_patrol", "police", "Vesta Poliție Patrulă", "Police Patrol Vest", "STANDARD", shp("small", False, 2, True, hivis=True, buckle=True), BLK, NAVY, "POLICE", "PATROL UNIT", (240, 240, 244)),
    ("police_officer", "police", "Vesta Poliție Ofițer", "Police Officer Vest", "STANDARD", shp("small", True, 3, True), BLK, NAVY, "POLICE", "OFFICER", (240, 240, 244)),
    ("police_tactical", "police", "Vesta Poliție Tactical", "Police Tactical Vest", "STANDARD", shp("small", True, 4, True, True), (26, 28, 32), (44, 52, 70), "POLICE", "TACTICAL", (240, 240, 244)),
    ("police_swat", "police", "Vesta Poliție SWAT", "Police SWAT Vest", "HEAVY", shp("big", True, 4, True, True, True, groin=True), (22, 24, 28), (44, 48, 56), "SWAT", "FLOWCITY SWAT", (240, 240, 244)),
    ("police_traffic", "police", "Vesta Poliție Trafic", "Police Traffic Vest", "LIGHT", shp("none", False, 2, True, hivis=True, buckle=True), (34, 44, 74), (240, 200, 40), "POLICE", "TRAFFIC UNIT", (250, 214, 60)),
    ("police_command", "police", "Vesta Poliție Comandă", "Police Command Vest", "SPECIAL", shp("small", True, 2, True, collar=True), (20, 22, 28), (200, 160, 62), "COMMAND", "FLOWCITY COMMAND", (226, 188, 84)),
    ("ems_basic", "ems", "Vesta EMS Basic", "EMS Basic Vest", "LIGHT", shp("none", True, 3, False, hivis=True), RED, BLK, "EMS", "FLOWCITY EMS", (244, 244, 246)),
    ("ems_paramedic", "ems", "Vesta EMS Paramedic", "EMS Paramedic Vest", "STANDARD", shp("none", True, 4, True, hivis=True), (26, 28, 34), RED, "PARAMEDIC", "FLOWCITY EMS", (244, 244, 246)),
    ("ems_advanced", "ems", "Vesta EMS Advanced", "EMS Advanced Vest", "STANDARD", shp("none", True, 2, True, hivis=True, cargo=True), (36, 24, 28), (190, 34, 44), "EMS", "ADVANCED", (244, 244, 246)),
    ("ems_command", "ems", "Vesta EMS Comandă", "EMS Command Vest", "SPECIAL", shp("none", True, 2, True, collar=True, hivis=True), (22, 22, 28), (170, 30, 40), "EMS COMMAND", "FLOWCITY EMS", (226, 188, 84)),
    ("fire_firefighter", "fire", "Vesta Pompier", "Firefighter Vest", "STANDARD", shp("none", True, 3, False, hivis=True), (32, 30, 32), ORG, "FIREFIGHTER", "FLOWCITY FIRE", (246, 140, 40)),
    ("fire_rescue", "fire", "Vesta Pompieri Rescue", "Fire Rescue Vest", "STANDARD", shp("none", True, 2, True, hivis=True), ORG, BLK, "FIRE RESCUE", "FLOWCITY FIRE", (24, 24, 28)),
    ("fire_command", "fire", "Vesta Pompieri Comandă", "Fire Command Vest", "SPECIAL", shp("none", True, 2, True, collar=True, hivis=True), (24, 22, 24), ORG, "FIRE COMMAND", "FLOWCITY FIRE", (226, 188, 84)),
    ("security_vest", "security", "Vesta Security", "Security Vest", "STANDARD", shp("small", True, 3, True), (22, 22, 26), GOLD, "SECURITY", "FLOWCITY", (226, 188, 84)),
    ("security_private", "security", "Vesta Private Security", "Private Security Vest", "LIGHT", shp("none", False, 2, False), (30, 32, 38), (120, 124, 132), "SECURITY", "PRIVATE", (240, 240, 244)),
    ("security_supervisor", "security", "Vesta Security Supervisor", "Security Supervisor Vest", "SPECIAL", shp("small", True, 2, True, collar=True), (18, 18, 22), GOLD, "SUPERVISOR", "FLOWCITY SECURITY", (226, 188, 84)),
    ("civil_tactical", "civil", "Vesta Tactical Black", "Tactical Black Vest", "STANDARD", shp("small", True, 3, False, badge=False, sleeve=False), (26, 28, 32), (46, 50, 58), "FLOWCITY", "TACTICAL", (200, 206, 214)),
    ("civil_urban", "civil", "Vesta Urban", "Urban Vest", "LIGHT", shp("none", False, 0, False, badge=False, sleeve=False, cargo=True), GRY, (60, 64, 72), "FLOWCITY", "URBAN", (230, 232, 238)),
    ("civil_utility", "civil", "Vesta Utility", "Utility Vest", "STANDARD", shp("none", True, 2, False, badge=False, sleeve=False, cargo=True), KHK, (86, 76, 52), "FLOWCITY", "UTILITY", (40, 36, 26)),
    ("civil_outdoor", "civil", "Vesta Outdoor", "Outdoor Vest", "LIGHT", shp("none", False, 1, False, badge=False, sleeve=False, cargo=True), OLV, (44, 56, 38), "FLOWCITY", "OUTDOOR", (226, 230, 210)),
]
V = [("vest_" + v[0],) + v[1:] for v in V]  # id-ul itemului: flowcitycore:vest_<nume>
# Vesta reflectorizanta a joburilor/kiturilor: id-ul vechi (flowcity:vesta_reflect) ramane, dar se poarta in 3D. Modelul/icoana itemului vin din gen_items3d.py.
V.append(("vesta_reflect", "civil", "Vesta reflectorizanta", "Hi-Vis Vest", "LIGHT", shp("none", False, 0, False, badge=False, sleeve=False, hivis=True),
          (236, 190, 24), (206, 210, 216), "FLOWCITY", "HI-VIS", (40, 36, 26)))
KEEP_ITEM = {"vesta_reflect"}  # nu rescrie icoana/modelul itemului
TIERS = ["LIGHT", "STANDARD", "HEAVY", "SPECIAL"]
SHELL_INFL = {"LIGHT": 0.30, "STANDARD": 0.42, "HEAVY": 0.58, "SPECIAL": 0.48}

def cubes_for(tier, sh):
    infl = SHELL_INFL[tier]
    C = [("body", "shell", -4, 0, -2, 8, 12, 4, infl)]
    C += [("body", "strap", -3.5, -0.8, -2.5, 2, 1, 5, 0.10), ("body", "strap", 1.5, -0.8, -2.5, 2, 1, 5, 0.10)]
    front = -(2 + infl)
    back = 2 + infl
    if sh["plates"] != "none":
        big = sh["plates"] == "big"
        w, h, y = (7, 8, 0.5) if big else (6, 7, 1)
        x = -w / 2
        pf = -3.4 if big else -3.0
        pb = 2.4 if big else 2.0
        pi = 0.15 if big else 0.10
        C += [("body", "plate", x, y, pf, w, h, 1, pi), ("body", "plate", x, y, pb, w, h, 1, pi)]
        front = pf - pi
        back = pb + 1 + pi
    if sh["cumm"]:
        C.append(("body", "cumm", -4, 7.2, -2, 8, 4, 4, infl + 0.28))
    if sh["collar"]:
        C.append(("body", "collar", -3, -1.4, -2.5, 6, 2, 5, 0.20))
    n = sh["pouches"]
    if n:
        xs = {1: [-1], 2: [-3, 1], 3: [-3.6, -1, 1.6], 4: [-3.8, -1.7, 0.4, 2.5]}[n]
        py = 7.8 if (sh["cumm"] or sh["plates"] != "none") else 5.8
        for x in xs:
            C.append(("body", "pouch", x, py, front - 0.3, 2, 3, 1, 0.10))
    if sh["cargo"]:
        C += [("body", "cargo", -4.2, 5.8, front - 0.9, 3, 4, 2, 0.0), ("body", "cargo", 1.2, 5.8, front - 0.9, 3, 4, 2, 0.0)]
    if sh["buckle"] and n <= 2 and not sh["cargo"]:
        C.append(("body", "buckle", -1, 8.2, front - 0.7, 2, 1, 1, 0.0))
    if sh["badge"]:
        C.append(("body", "badge", 1.6, 1.4, front - 0.55, 2, 2, 1, -0.35))
    if sh["radio"]:
        C.append(("body", "radio", 1, 8.6, back - 0.4, 2, 3, 1, 0.10))
    if sh["groin"]:
        C.append(("body", "cumm", -2.5, 11, front + 0.2, 5, 3, 1, 0.10))
    if sh["pads"]:
        C += [("right_arm", "pad", -3.6, -3.0, -2.7, 5, 2, 5, 0.30), ("left_arm", "pad", -1.4, -3.0, -2.7, 5, 2, 5, 0.30)]
    if sh["sleeve"]:
        C += [("right_arm", "patch", -3.6, 0.4, -1.5, 1, 3, 3, 0.0), ("left_arm", "patch", 2.6, 0.4, -1.5, 1, 3, 3, 0.0)]
    return C

def pack(cubes):
    x = y = rowh = 0
    out = []
    for c in cubes:
        w, h, d = int(c[5]), int(c[6]), int(c[7])
        rw, rh = 2 * d + 2 * w, d + h
        if x + rw > TEX:
            x, y, rowh = 0, y + rowh, 0
        out.append((x, y))
        x += rw
        rowh = max(rowh, rh)
    assert y + rowh <= TEX, "atlas plin"
    return out

# ----------------------------------------------------------------------------------------------- texturi
PLATE = (46, 50, 58)

def kind_color(kind, fabric, accent):
    return {"shell": fabric, "strap": mul(fabric, 0.85), "pad": mul(fabric, 1.1), "collar": mul(fabric, 0.8), "cumm": mul(fabric, 0.78),
            "pouch": mul(fabric, 0.92), "plate": PLATE, "radio": (40, 44, 52), "badge": (200, 180, 110), "buckle": (150, 154, 160),
            "cargo": mul(fabric, 0.95), "patch": mul(accent, 0.9)}[kind]

def paint(img, u, v, kind, w, h, d, fabric, accent, hivis, seed):
    rnd = random.Random(seed)
    base = kind_color(kind, fabric, accent)
    faces = {"top": (u + d, v, w, d, 1.15), "bottom": (u + d + w, v, w, d, 0.7), "right": (u, v + d, d, h, 0.85),
             "front": (u + d, v + d, w, h, 1.0), "left": (u + d + w, v + d, d, h, 0.85), "back": (u + 2 * d + w, v + d, w, h, 0.93)}
    for name, (x0, y0, fw, fh, lum) in faces.items():
        for yy in range(fh):
            for xx in range(fw):
                col = mul(base, lum * (1 + rnd.uniform(-0.05, 0.05)))
                edge = xx == fw - 1 or yy == fh - 1
                if edge:
                    col = mul(col, 0.82)
                if kind == "shell" and name in ("front", "back"):
                    if yy % 3 == 2 and xx % 4 < 2 and 0 < xx < fw - 1:
                        col = mul(col, 0.74)  # banda MOLLE
                    if hivis and yy in (8, 9, 10) and xx not in (0, fw - 1):
                        col = (206, 212, 150) if yy != 9 else (190, 196, 206)
                if kind == "plate" and edge:
                    col = mul(PLATE, 0.62)
                if kind == "cargo" and name == "front" and yy == 0:
                    col = mul(base, 0.6)
                if kind == "pouch" and name == "front" and yy == 0:
                    col = mul(base, 0.55)
                if kind == "cumm" and (yy == 0 or yy == fh - 1):
                    col = mul(col, 0.8)
                if kind == "pad" and name == "top" and xx % 2 == 0:
                    col = mul(col, 1.15)
                img.putpixel((x0 + xx, y0 + yy), col + (255,))

def put_text(img, text, fx, fy, fw, fh, col):
    px = fh
    while px > 4:
        f = font(px)
        bb = f.getbbox(text)
        if bb[2] - bb[0] <= fw and bb[3] - bb[1] <= fh:
            break
        px -= 1
    f = font(px)
    bb = f.getbbox(text)
    d = ImageDraw.Draw(img)
    x = fx + (fw - (bb[2] - bb[0])) // 2 - bb[0]
    y = fy + (fh - (bb[3] - bb[1])) // 2 - bb[1]
    d.text((x, y), text, font=f, fill=col + (255,), stroke_width=max(1, S // 6), stroke_fill=(8, 10, 14, 255))
    d.text((x, y), text, font=f, fill=col + (255,))

def put_img(img, src, fx, fy, side):
    im = src.resize((side, side), Image.LANCZOS)
    img.alpha_composite(im, (int(fx), int(fy)))

def face_xy(c, pos, face):
    u, v = pos
    w, h, d = int(c[5]), int(c[6]), int(c[7])
    x0 = {"front": u + d, "back": u + 2 * d + w, "right": u, "left": u + d + w}[face]
    fw = d if face in ("right", "left") else w
    return x0 * S, (v + d) * S, fw * S, h * S

def build_texture(vest, em):
    vid, fac, _, _, tier, sh, fabric, accent, title, sub, ink = vest
    cubes = cubes_for(tier, sh)
    pos = pack(cubes)
    img = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    for i, (c, p) in enumerate(zip(cubes, pos)):
        paint(img, p[0], p[1], c[1], int(c[5]), int(c[6]), int(c[7]), fabric, accent, sh["hivis"], i * 131 + len(vid))
    img = img.resize((TEX * S, TEX * S), Image.NEAREST)
    plated = sh["plates"] != "none"
    kind = "plate" if plated else "shell"
    fi = next(i for i, c in enumerate(cubes) if c[1] == kind and c[4] < 0)
    bi = next(i for i, c in enumerate(cubes) if c[1] == kind and (c[4] > 0 if plated else i == 0))
    e = em[fac]
    # fata: emblema pe piept (+ subtitlu)
    x0, y0, fw, fh = face_xy(cubes[fi], pos[fi], "front")
    side = int(min(fw / S - 1.4, fh / S * (0.58 if plated else 0.34)) * S)
    put_img(img, e, x0 + (fw - side) // 2, y0 + int(0.7 * S), side)
    if plated:
        put_text(img, sub, x0 + int(0.5 * S), y0 + int(0.7 * S) + side + int(0.5 * S), fw - S, int(1.1 * S), ink)
    # spate: emblema mica + titlu mare + subtitlu
    x0, y0, fw, fh = face_xy(cubes[bi], pos[bi], "back")
    hh = fh / S
    side = int(min(fw / S - 1.5, hh * 0.32) * S)
    put_img(img, e, x0 + (fw - side) // 2, y0 + int(0.5 * S), side)
    put_text(img, title, x0 + int(0.35 * S), y0 + int((0.5 + side / S + 0.4) * S), fw - int(0.7 * S), int(hh * 0.22 * S), ink)
    put_text(img, sub, x0 + int(0.5 * S), y0 + int((0.5 + side / S + 0.4 + hh * 0.22 + 0.4) * S), fw - S, int(hh * 0.13 * S), mul(ink, 0.85))
    # maneci + insigna
    for i, c in enumerate(cubes):
        if c[1] == "patch":
            x0, y0, fw, fh = face_xy(c, pos[i], "left" if c[0] == "left_arm" else "right")
            put_img(img, e, x0 + int(0.3 * S), y0 + int(0.15 * S), min(fw, fh) - int(0.6 * S))
        if c[1] == "badge":
            x0, y0, fw, fh = face_xy(c, pos[i], "front")
            bd = Image.open(os.path.join(RES, "textures/badges/%s_badge.png" % fac))
            put_img(img, bd, x0, y0, min(fw, fh))
    return img

def build_icon(vest, em):
    vid, fac, _, _, tier, sh, fabric, accent, *_ = vest
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    dk = mul(fabric, 0.55)
    x0, x1 = (4, 11) if tier == "LIGHT" else (3, 12)
    d.rectangle([x0, 4, x1, 14], fill=dk + (255,))
    d.rectangle([x0 + 1, 5, x1 - 1, 13], fill=mul(fabric, 1.15) + (255,))
    for sx in (x0 + 1, x1 - 2):
        d.rectangle([sx, 2, sx + 1, 5], fill=dk + (255,))
    d.rectangle([x0 + 3, 2, x1 - 3, 4], fill=(0, 0, 0, 0))
    d.rectangle([x0 + 1, 12, x1 - 1, 12], fill=accent + (255,))
    if sh["plates"] != "none":
        d.rectangle([x0 + 2, 5, x1 - 2, 8], fill=PLATE + (255,))
    em_small = em[fac].resize((6, 6), Image.LANCZOS)
    img.alpha_composite(em_small, ((x0 + x1) // 2 - 2, 6 if sh["plates"] != "none" else 6))
    return img

# ----------------------------------------------------------------------------------------------- iesiri
def jstr(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"') + '"'

def java(cat):
    L = ["package ro.solarstudios.flowcity.gear;", "",
         "/** GENERAT de tools/gen_tactical.py - nu edita de mana. Geometria 3D a fiecarei veste (cuburi pe partile corpului). */",
         "public final class TacCatalog {", "    private TacCatalog() {}", "",
         "    public static final int TEX = %d;" % TEX, "",
         "    public record Cube(String part, int u, int v, float x, float y, float z, int w, int h, int d, float infl) {}", "",
         "    public record Vest(String id, String faction, String tier, String nameRo, String nameEn, Cube[] cubes) {}", "",
         "    public static final Vest[] VESTS = {"]
    for vest in cat:
        vid, fac, ro, en, tier, sh = vest[:6]
        cubes = cubes_for(tier, sh)
        pos = pack(cubes)
        L.append("        new Vest(%s, %s, %s, %s, %s, new Cube[] {" % (jstr(vid), jstr(fac), jstr(tier), jstr(ro), jstr(en)))
        for c, p in zip(cubes, pos):
            L.append("            new Cube(%s, %d, %d, %sf, %sf, %sf, %d, %d, %d, %sf)," % (jstr(c[0]), p[0], p[1], c[2], c[3], c[4], int(c[5]), int(c[6]), int(c[7]), c[8]))
        L.append("        }),")
    L += ["    };", "}", ""]
    open(JAVA, "w", encoding="utf-8").write("\n".join(L))

def lang(ro, en):
    for code, d in (("ro_ro", ro), ("en_us", en)):
        p = os.path.join(RES, "lang/%s.json" % code)
        cur = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {}
        cur = {k: v for k, v in cur.items() if not k.startswith("item.flowcitycore.vest_")}
        cur.update(d)
        json.dump(cur, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
        open(p, "a").write("\n")

def yml(cat):
    L = ["# FlowCity Tactical Gear - vestele si accesul la ele (generat de tools/gen_tactical.py, apoi editezi liber).",
         "# Un fisier existent pe server NU se suprascrie; sterge-l ca sa primesti unul nou.",
         "#",
         "# faction:  etichetă. min-rank: gradul MDT minim (1 Recrut, 2-3 Ofițer, 4-5 Supervizor, 6 Comandă); 0 = fără cerință. permissions: oricare dintre ele deschide vesta. jobs: id-uri FlowCity Jobs (în tură).",
         "# Lista goală = vesta liberă pentru oricine (vestele civile).",
         "# enabled: false ascunde vesta din /tgear si o scoate de pe jucator.", "", "vests:"]
    perms = {"police": ["flowcity.politie.officer"], "ems": ["flowcity.ems.officer"], "fire": ["flowcity.fire.officer"], "security": ["flowcity.security"], "mechanic": ["flowcity.mechanic"], "civil": []}
    jobs = {"police": ["police"], "ems": ["doctor"], "fire": ["firefighter"], "security": [], "mechanic": ["mechanic"], "civil": []}
    extra = {"police_command": ["flowcity.tactical.command"], "police_swat": ["flowcity.tactical.swat"], "ems_command": ["flowcity.tactical.command"],
             "fire_command": ["flowcity.tactical.command"], "security_supervisor": ["flowcity.tactical.supervisor"],
             "ems_paramedic": ["flowcity.tactical.paramedic"], "ems_advanced": ["flowcity.tactical.paramedic"]}
    # grad MDT minim (1 Recrut .. 6 Comanda), doar la vestele de politie; 0 = fara cerinta
    rank = {"police_patrol": 1, "police_traffic": 1, "police_officer": 2, "police_tactical": 4, "police_command": 6}
    for vest in cat:
        vid, fac, ro, en, tier = vest[:5]
        L.append("  %s:" % vid)
        L.append("    enabled: true")
        L.append("    faction: %s" % fac)
        L.append("    tier: %s" % tier)
        key = vid[5:]
        pm = extra.get(key) or perms[fac]
        L.append("    min-rank: %d" % rank.get(key, 0))
        L.append("    permissions: [%s]" % ", ".join(pm))
        L.append("    jobs: [%s]" % ", ".join(jobs[fac] if key not in extra else []))
    L.append("")
    open(PLUGIN_YML, "w", encoding="utf-8").write("\n".join(L))

def main():
    for sub in ("textures/models/armor", "textures/item", "models/item", "lang"):
        os.makedirs(os.path.join(RES, sub), exist_ok=True)
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    em = save_logos()
    ro, en = {}, {}
    for vest in V:
        vid = vest[0]
        build_texture(vest, em).save(os.path.join(RES, "textures/models/armor", vid + ".png"))
        if vid not in KEEP_ITEM:
            build_icon(vest, em).save(os.path.join(RES, "textures/item", vid + ".png"))
            json.dump({"parent": "item/generated", "textures": {"layer0": "flowcitycore:item/" + vid}}, open(os.path.join(RES, "models/item", vid + ".json"), "w"), indent=2)
        ro["item.flowcitycore." + vid] = vest[2]
        en["item.flowcitycore." + vid] = vest[3]
    lang(ro, en)
    java(V)
    yml(V)
    print("ok:", len(V), "veste")

if __name__ == "__main__":
    main()
