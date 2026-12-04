#!/usr/bin/env python3
"""Genereaza vestele tactice FlowCity (3 trepte x culori + uniforme): texturile modelului 3D, iconitele, modelele de item,
traducerile si clasa Java cu geometria (TacLayouts). Totul e desenat de la zero (pixel-art original).
Rulare:  python3 tools/gen_tacvests.py   (din radacina repo-ului)"""
import json, os, random
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), "..")
RES = os.path.join(ROOT, "mod/src/main/resources/assets/flowcitycore")
JAVA = os.path.join(ROOT, "mod/src/main/java/ro/solarstudios/flowcity/gear/TacLayouts.java")
TEX = 128

# (part, kind, x, y, z, w, h, d, inflate)
LIGHT = [
    ("body", "shell", -4, 0, -2, 8, 12, 4, 0.30),
    ("body", "strap", -3.5, -0.7, -2.5, 2, 1, 5, 0.10),
    ("body", "strap", 1.5, -0.7, -2.5, 2, 1, 5, 0.10),
    ("body", "pouch", -3.5, 5.5, -3.1, 3, 4, 1, 0.10),
    ("body", "pouch", 0.5, 5.5, -3.1, 3, 4, 1, 0.10),
]
MEDIUM = [
    ("body", "shell", -4, 0, -2, 8, 12, 4, 0.45),
    ("body", "cumm", -4, 7.5, -2, 8, 3, 4, 0.70),
    ("body", "plate", -3, 1, -3, 6, 7, 1, 0.10),
    ("body", "plate", -3, 1, 2, 6, 7, 1, 0.10),
    ("body", "pouch", -3.6, 7.8, -3.3, 2, 3, 1, 0.10),
    ("body", "pouch", -1, 7.8, -3.3, 2, 3, 1, 0.10),
    ("body", "pouch", 1.6, 7.8, -3.3, 2, 3, 1, 0.10),
    ("body", "strap", -3.5, -0.9, -2.6, 2, 1, 5, 0.10),
    ("body", "strap", 1.5, -0.9, -2.6, 2, 1, 5, 0.10),
]
HEAVY = [
    ("body", "shell", -4, 0, -2, 8, 12, 4, 0.60),
    ("body", "cumm", -4, 7, -2, 8, 4, 4, 0.85),
    ("body", "plate", -3.5, 0.5, -3.4, 7, 8, 1, 0.15),
    ("body", "plate", -3.5, 0.5, 2.4, 7, 8, 1, 0.15),
    ("body", "collar", -3, -1.4, -2.5, 6, 2, 5, 0.20),
    ("body", "cumm", -2.5, 11, -3.0, 5, 3, 1, 0.10),
    ("body", "pouch", -3.8, 8.2, -3.8, 2, 3, 1, 0.10),
    ("body", "pouch", -1.7, 8.2, -3.8, 2, 3, 1, 0.10),
    ("body", "pouch", 0.4, 8.2, -3.8, 2, 3, 1, 0.10),
    ("body", "pouch", 2.5, 8.2, -3.8, 2, 3, 1, 0.10),
    ("body", "radio", -2, 2, 3, 4, 5, 1, 0.10),
    ("right_arm", "pad", -3.6, -3.0, -2.7, 5, 2, 5, 0.30),
    ("left_arm", "pad", -1.4, -3.0, -2.7, 5, 2, 5, 0.30),
]
TIERS = [LIGHT, MEDIUM, HEAVY]
TIER_NAME = ["usoara", "medie", "grea"]
TIER_EN = ["Light", "Medium", "Heavy"]

FABRIC = {"black": (58, 64, 74), "olive": (76, 86, 58), "tan": (152, 130, 94), "police": (30, 46, 82), "smurd": (196, 70, 16)}
COLOR_RO = {"black": "neagra", "olive": "verde", "tan": "nisip", "police": "Politie", "smurd": "SMURD"}
COLOR_EN = {"black": "black", "olive": "olive", "tan": "tan", "police": "Police", "smurd": "EMS"}
PLATE = (50, 54, 62)

# (id, tier, colorway)
VARIANTS = [("vest_%s_%s" % (t, c), i, c) for i, t in enumerate(["light", "medium", "heavy"]) for c in ("black", "olive", "tan")]
VARIANTS += [("vest_%s_police" % t, i, "police") for i, t in enumerate(["light", "medium", "heavy"])]
VARIANTS += [("vest_%s_smurd" % t, i, "smurd") for i, t in enumerate(["light", "medium"])]


def pack(cubes):
    """Pozitioneaza regiunile UV ale cuburilor pe textura (raft simplu)."""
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
    assert y + rowh <= TEX
    return out


def mul(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def paint(img, u, v, kind, w, h, d, fabric, color, seed):
    rnd = random.Random(seed)
    base = {"shell": fabric, "strap": mul(fabric, 0.85), "pad": mul(fabric, 1.05), "collar": mul(fabric, 0.8),
            "cumm": mul(fabric, 0.75), "pouch": mul(fabric, 0.9), "plate": PLATE, "radio": (42, 46, 54)}[kind]
    faces = {  # nume: (x0, y0, fw, fh, luminozitate)
        "top": (u + d, v, w, d, 1.15), "bottom": (u + d + w, v, w, d, 0.7),
        "right": (u, v + d, d, h, 0.85), "front": (u + d, v + d, w, h, 1.0),
        "left": (u + d + w, v + d, d, h, 0.85), "back": (u + 2 * d + w, v + d, w, h, 0.93)}
    for name, (x0, y0, fw, fh, lum) in faces.items():
        for yy in range(fh):
            for xx in range(fw):
                col = mul(base, lum * (1 + rnd.uniform(-0.05, 0.05)))
                if xx == fw - 1 or yy == fh - 1:
                    col = mul(col, 0.82)  # muchie jos/dreapta: adancime
                if kind == "plate" and (xx == 0 or yy == 0 or xx == fw - 1 or yy == fh - 1):
                    col = mul(PLATE, 0.62)
                img.putpixel((x0 + xx, y0 + yy), col + (255,))
        if name in ("front", "back"):
            detail(img, x0, y0, fw, fh, kind, name, fabric, color, rnd)


def detail(img, x0, y0, fw, fh, kind, face, fabric, color, rnd):
    def px(x, y, col):
        if 0 <= x < fw and 0 <= y < fh:
            img.putpixel((x0 + x, y0 + y), col + (255,))
    if kind == "shell":
        for fy in range(2, fh - 1, 3):  # banda MOLLE
            for fx in range(1, fw - 1):
                if fx % 4 < 2:
                    px(fx, fy, mul(fabric, 0.7))
        if color == "police" and face == "front":
            px(fw - 3, 2, (232, 192, 62)); px(fw - 2, 2, (232, 192, 62)); px(fw - 3, 3, (232, 192, 62)); px(fw - 2, 3, (232, 192, 62))
        if color == "smurd":
            for fx in range(0, fw):
                for fy in (5, 6, 9, 10):
                    px(fx, fy, (244, 232, 140))
    elif kind == "plate":
        px(1, 1, mul(PLATE, 1.5)); px(fw - 2, 1, mul(PLATE, 1.5)); px(1, fh - 2, mul(PLATE, 1.5)); px(fw - 2, fh - 2, mul(PLATE, 1.5))
        for k in range(1, fw - 1):
            px(k, 1, mul(PLATE, 1.25))
    elif kind == "pouch" and face == "front":
        for fx in range(fw):
            px(fx, 1, mul(fabric, 0.55))
        px(fw // 2, 2 if fh > 2 else 1, (172, 176, 182))
    elif kind == "pad":
        for fx in range(0, fw, 2):
            px(fx, 0, mul(fabric, 1.3))
    elif kind == "cumm":
        for fx in range(fw):
            px(fx, 0, mul(fabric, 0.6)); px(fx, fh - 1, mul(fabric, 0.6))
    elif kind == "radio":
        px(1, 1, (190, 60, 50)); px(fw - 2, 1, (70, 200, 110))


S = 8  # PNG-ul e de S ori mai mare decat TEX: UV-urile sunt normalizate, deci decalurile (logo, text) ies clare
LOGO = os.path.join(RES, "textures/gui/logo.png")
FONT = ["/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]
TXT = {"police": "POLITIE", "smurd": "SMURD"}


def _font(px):
    for f in FONT:
        if os.path.exists(f):
            return ImageFont.truetype(f, px)
    return ImageFont.load_default()


def put_text(img, text, fx, fy, fw, fh, col):
    """Scrie text centrat intr-un dreptunghi (texeli), potrivit pe latime."""
    px = fh
    while px > 4:
        f = _font(px)
        bb = f.getbbox(text)
        if bb[2] - bb[0] <= fw and bb[3] - bb[1] <= fh:
            break
        px -= 1
    bb = f.getbbox(text)
    d = ImageDraw.Draw(img)
    x = fx + (fw - (bb[2] - bb[0])) // 2 - bb[0]
    y = fy + (fh - (bb[3] - bb[1])) // 2 - bb[1]
    d.text((x, y), text, font=f, fill=col + (255,), stroke_width=max(1, S // 6), stroke_fill=(10, 12, 16, 255))
    d.text((x, y), text, font=f, fill=col + (255,))


def put_logo(img, fx, fy, side):
    lg = Image.open(LOGO).convert("RGBA")
    lg = lg.crop(lg.getbbox()).resize((side, side), Image.LANCZOS)
    img.alpha_composite(lg, (int(fx), int(fy)))


def decals(img, tier, color, cubes, pos):
    """Logo FlowCity pe piept (+ text Politie/SMURD) si text/logo pe spate, pe placa (trepte 1-2) sau pe vesta (treapta 0)."""
    fi = next(i for i, c in enumerate(cubes) if c[1] == ("plate" if tier else "shell") and c[4] < 0)
    bi = next(i for i, c in enumerate(cubes) if c[1] == ("plate" if tier else "shell") and (c[4] > 0 if tier else c[1] == "shell"))
    txt = TXT.get(color)
    for idx, back in ((fi, False), (bi, True)):
        c = cubes[idx]
        u, v = pos[idx]
        w, h, d = int(c[5]), int(c[6]), int(c[7])
        x0 = (u + d + (w + d if back else 0)) * S
        y0 = (v + d) * S
        fw, fh = w * S, h * S
        # light: pe vesta sunt buzunare intre y 5.5 si 9.5 -> logo sus, text jos
        if tier == 0:
            top, bot = 0.9, 10.0
            if not back:
                side = int(4.0 * S)
                put_logo(img, x0 + (fw - side) // 2, y0 + int(top * S), side)
                if txt:
                    put_text(img, txt, x0 + S, y0 + int(bot * S), fw - 2 * S, int(1.6 * S), (244, 244, 244))
            else:
                if txt:
                    put_text(img, txt, x0 + S // 2, y0 + int(3.2 * S), fw - S, int(2.6 * S), (244, 244, 244))
                else:
                    side = int(4.2 * S)
                    put_logo(img, x0 + (fw - side) // 2, y0 + int(2.4 * S), side)
            continue
        if not back:
            side = int(min(fw / S - 1.6, fh / S * 0.6) * S)
            put_logo(img, x0 + (fw - side) // 2, y0 + int(0.7 * S), side)
            if txt:
                put_text(img, txt, x0 + int(0.6 * S), y0 + int(0.7 * S) + side + int(0.5 * S), fw - int(1.2 * S), int(1.3 * S), (244, 244, 244))
        else:
            if txt:
                put_text(img, txt, x0 + int(0.4 * S), y0 + int(fh / S * 0.28 * S), fw - int(0.8 * S), int(fh / S * 0.34 * S), (244, 244, 244))
            else:
                side = int(min(fw / S - 1.4, fh / S * 0.6) * S)
                put_logo(img, x0 + (fw - side) // 2, y0 + int(1.0 * S), side)


def build_texture(tier, color):
    cubes = TIERS[tier]
    img = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    pos = pack(cubes)
    for i, (c, (u, v)) in enumerate(zip(cubes, pos)):
        paint(img, u, v, c[1], int(c[5]), int(c[6]), int(c[7]), FABRIC[color], color, i * 131 + tier)
    img = img.resize((TEX * S, TEX * S), Image.NEAREST)
    decals(img, tier, color, cubes, pos)
    return img


def build_icon(tier, color):
    f = FABRIC[color]
    dk = mul(f, 0.55)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    x0, x1 = (4, 11) if tier == 0 else ((3, 12) if tier == 1 else (3, 12))
    d.rectangle([x0, 4, x1, 14], fill=dk + (255,))
    d.rectangle([x0 + 1, 5, x1 - 1, 13], fill=f + (255,))
    for sx in (x0 + 1, x1 - 2):  # bretele
        d.rectangle([sx, 2, sx + 1, 5], fill=dk + (255,))
        d.rectangle([sx, 3, sx + 1, 5], fill=mul(f, 1.1) + (255,))
    d.rectangle([x0 + 3, 2, x1 - 3, 4], fill=(0, 0, 0, 0))  # decolteu
    if tier >= 1:
        d.rectangle([x0 + 2, 5, x1 - 2, 10], fill=PLATE + (255,))
        d.rectangle([x0 + 2, 5, x1 - 2, 5], fill=mul(PLATE, 1.4) + (255,))
        for k in range(3):
            d.rectangle([x0 + 1 + k * 2 + (1 if tier == 1 else 0), 11, x0 + 2 + k * 2 + (1 if tier == 1 else 0), 13], fill=mul(f, 0.8) + (255,))
    else:
        d.rectangle([x0 + 1, 9, x0 + 2, 11], fill=mul(f, 0.75) + (255,))
        d.rectangle([x1 - 2, 9, x1 - 1, 11], fill=mul(f, 0.75) + (255,))
    if tier == 2:
        for sx in (1, 11):
            d.rectangle([sx, 1, sx + 3, 3], fill=mul(f, 1.15) + (255,), outline=dk + (255,))
    if color == "police":
        d.rectangle([x1 - 3, 6, x1 - 2, 7], fill=(232, 192, 62, 255))
    if color == "smurd":
        d.rectangle([x0 + 1, 8, x1 - 1, 8], fill=(244, 232, 140, 255))
    return img


def java_layouts():
    lines = ["package ro.solarstudios.flowcity.gear;", "",
             "/** GENERAT de tools/gen_tacvests.py - nu edita de mana. Geometria 3D a vestelor tactice (cuburi + regiuni UV). */",
             "final class TacLayouts {", "    private TacLayouts() {}", "",
             "    record Cube(String part, int u, int v, float x, float y, float z, int w, int h, int d, float infl) {}", "",
             "    static final int TEX = %d;" % TEX, "", "    static final Cube[][] TIERS = {"]
    for cubes in TIERS:
        lines.append("        {")
        for c, (u, v) in zip(cubes, pack(cubes)):
            lines.append('            new Cube("%s", %d, %d, %sf, %sf, %sf, %d, %d, %d, %sf),' % (c[0], u, v, c[2], c[3], c[4], int(c[5]), int(c[6]), int(c[7]), c[8]))
        lines.append("        },")
    lines.append("    };")
    lines.append("")
    lines.append("    /** id, treapta (0 usoara, 1 medie, 2 grea). */")
    lines.append("    static final Object[][] ITEMS = {")
    for vid, tier, color in VARIANTS:
        lines.append('        {"%s", %d},' % (vid, tier))
    lines.append("    };")
    lines.append("}")
    return "\n".join(lines) + "\n"


def lang(path, names):
    t = open(path, encoding="utf-8").read().rstrip()
    assert t.endswith("}")
    t = t[:-1].rstrip()
    t = "\n".join(l for l in t.split("\n") if '"item.flowcitycore.vest_' not in l)
    t = t.rstrip().rstrip(",")
    add = ",\n".join('  "item.flowcitycore.%s": "%s"' % (k, v) for k, v in names.items())
    open(path, "w", encoding="utf-8").write(t + ",\n" + add + "\n}\n")


def main():
    for sub in ("textures/models/armor", "textures/item", "models/item"):
        os.makedirs(os.path.join(RES, sub), exist_ok=True)
    ro, en = {}, {}
    for vid, tier, color in VARIANTS:
        build_texture(tier, color).save(os.path.join(RES, "textures/models/armor", vid + ".png"))
        build_icon(tier, color).save(os.path.join(RES, "textures/item", vid + ".png"))
        json.dump({"parent": "item/generated", "textures": {"layer0": "flowcitycore:item/" + vid}},
                  open(os.path.join(RES, "models/item", vid + ".json"), "w"), indent=2)
        tn = TIER_NAME[tier]
        label = COLOR_RO[color]
        ro[vid] = "Vesta tactica %s (%s)" % (tn, label)
        en[vid] = "%s tactical vest (%s)" % (TIER_EN[tier], COLOR_EN[color])
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    open(JAVA, "w", encoding="utf-8").write(java_layouts())
    lang(os.path.join(RES, "lang/ro_ro.json"), ro)
    lang(os.path.join(RES, "lang/en_us.json"), en)
    print("ok:", len(VARIANTS), "variante")


if __name__ == "__main__":
    main()
