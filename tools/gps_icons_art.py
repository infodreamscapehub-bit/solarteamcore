#!/usr/bin/env python3
"""Iconitele GPS FlowCity — ilustratii colorate, plate (sursa unica a desenelor).

Fiecare iconita = lista de forme in coordonate normalizate -1..1 (y in jos), desenate in ordine (cele de la urma deasupra).
Fiecare forma are propria culoare ("c": "#RRGGBB"): paleta e proprie fiecarei iconite (3-6 culori plate + o nuanta mai
inchisa pentru umbra), fara contur. Primitive (aceleasi pe care le deseneaza modul, GpsIcons.custom):
  poly (umplut, triangulat in joc), line (grosime w), circle (raza r), ring (raza r, grosime w), rect.
Desenate de mana pentru FlowCity (original), fara asset-uri externe; planse de stil doar ca inspiratie de nivel de detaliu.
"""
import math

# ------------------------------------------------------------------ paleta comuna (nuante plate)
WHITE = "#F6F8FA"
SNOW = "#E3E8EE"
SILVER = "#B8C2CF"
GRAY = "#8693A3"
SLATE = "#566274"
INK = "#2A303A"
BLACK = "#161A20"
RED = "#E5484D"
RED_D = "#B5303B"
ORG = "#F5832B"
ORG_D = "#CC5F14"
YEL = "#FFC93C"
YEL_D = "#E09E17"
GRN = "#4FB357"
GRN_D = "#2F8741"
LIME = "#9BD84F"
TEAL = "#2DB7A7"
TEAL_D = "#1C8A80"
BLU = "#3F7DE8"
BLU_D = "#2A59B3"
SKY = "#8FC8F4"
SKY_D = "#5AA6DE"
PUR = "#8B5FD8"
PUR_D = "#6540AB"
PNK = "#F2709E"
PNK_D = "#C94A7A"
BRN = "#8B5A33"
BRN_D = "#62401F"
TAN = "#EBC896"
TAN_D = "#C79F68"
SKIN = "#F1C27D"
SKIN_D = "#D9A15C"


# ------------------------------------------------------------------ primitive (culoarea e primul argument)

def _r(v):
    return round(v, 3)


def P(c, *pts):
    q = []
    for p in pts:
        p = (_r(p[0]), _r(p[1]))
        if not q or abs(q[-1][0] - p[0]) > 1e-3 or abs(q[-1][1] - p[1]) > 1e-3:
            q.append(p)
    while len(q) > 1 and abs(q[0][0] - q[-1][0]) <= 1e-3 and abs(q[0][1] - q[-1][1]) <= 1e-3:
        q.pop()
    flat = []
    for p in q:
        flat += [p[0], p[1]]
    return {"t": "poly", "p": flat, "c": c}


def R(c, x, y, w, h):
    return {"t": "rect", "p": [_r(x), _r(y), _r(w), _r(h)], "c": c}


def C(c, x, y, r):
    return {"t": "circle", "p": [_r(x), _r(y)], "r": _r(r), "c": c}


def O(c, x, y, r, w=0.16):
    return {"t": "ring", "p": [_r(x), _r(y)], "r": _r(r), "w": _r(w), "c": c}


def L(c, x0, y0, x1, y1, w=0.16):
    return {"t": "line", "p": [_r(x0), _r(y0), _r(x1), _r(y1)], "w": _r(w), "c": c}


def arc_pts(cx, cy, r, a0, a1, n=10):
    """Puncte pe un arc (grade, 0 = dreapta, sens orar pe ecran)."""
    return [(cx + math.cos(math.radians(a0 + (a1 - a0) * i / n)) * r, cy + math.sin(math.radians(a0 + (a1 - a0) * i / n)) * r) for i in range(n + 1)]


def RR(c, x, y, w, h, r=0.1, n=4):
    """Dreptunghi cu colturi rotunjite (poligon)."""
    r = min(r, w / 2, h / 2)
    pts = []
    for (cx, cy, a0) in ((x + w - r, y + r, -90), (x + w - r, y + h - r, 0), (x + r, y + h - r, 90), (x + r, y + r, 180)):
        pts += arc_pts(cx, cy, r, a0, a0 + 90, n)
    return P(c, *pts)


def ELL(c, cx, cy, rx, ry, n=20):
    return P(c, *[(cx + math.cos(2 * math.pi * i / n) * rx, cy + math.sin(2 * math.pi * i / n) * ry) for i in range(n)])


def HALF(c, cx, cy, r, up=True, n=14):
    """Semidisc cu baza orizontala la cy."""
    return P(c, *(arc_pts(cx, cy, r, 180, 360, n) if up else arc_pts(cx, cy, r, 0, 180, n)))


def BAND(c, cx, cy, r0, r1, a0, a1, n=12):
    """Felie de inel intre r0 si r1."""
    return P(c, *(arc_pts(cx, cy, r1, a0, a1, n) + arc_pts(cx, cy, r0, a1, a0, n)))


def STAR(c, cx, cy, ro, ri, n=5, rot=-90):
    pts = []
    for i in range(n * 2):
        r = ro if i % 2 == 0 else ri
        a = math.radians(rot + 180.0 / n * i)
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    return P(c, *pts)


def HEART(c, cx, cy, s):
    pts = []
    for i in range(28):
        t = 2 * math.pi * i / 28
        x = 16 * math.sin(t) ** 3
        y = -(13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))
        pts.append((cx + x / 17.0 * s, cy + y / 17.0 * s + 0.05 * s))
    return P(c, *pts)


def GEAR(c, cx, cy, ro, ri, teeth=8, hole=None, hole_c=None):
    """Roata dintata (poligon cu dinti) + gaura optionala."""
    pts = []
    for i in range(teeth):
        a = 2 * math.pi * i / teeth
        w = math.pi / teeth * 0.55
        for da, r in ((-w * 1.35, ri), (-w * 0.8, ro), (w * 0.8, ro), (w * 1.35, ri)):
            pts.append((cx + math.cos(a + da) * r, cy + math.sin(a + da) * r))
    out = [P(c, *pts)]
    if hole:
        out.append(C(hole_c or "#00000000", cx, cy, hole))
    return out


# ------------------------------------------------------------------ transformari (rotire/scalare/mutare a unui grup de forme)

def xf(shapes, rot=0.0, s=1.0, dx=0.0, dy=0.0, cx=0.0, cy=0.0):
    """Roteste (grade) in jurul (cx, cy), scaleaza cu s si muta cu (dx, dy). Dreptunghiurile devin poligoane."""
    a = math.radians(rot)
    ca, sa = math.cos(a), math.sin(a)

    def pt(x, y):
        x -= cx
        y -= cy
        return (cx + (x * ca - y * sa) * s + dx, cy + (x * sa + y * ca) * s + dy)

    out = []
    for sh in shapes:
        t = sh["t"]
        n = dict(sh)
        p = sh["p"]
        if t == "poly":
            q = []
            for i in range(0, len(p), 2):
                x, y = pt(p[i], p[i + 1])
                q += [_r(x), _r(y)]
            n["p"] = q
        elif t == "rect":
            x, y, w, h = p
            pts = [pt(x, y), pt(x + w, y), pt(x + w, y + h), pt(x, y + h)]
            n = P(sh["c"], *pts)
        elif t == "line":
            x0, y0 = pt(p[0], p[1])
            x1, y1 = pt(p[2], p[3])
            n["p"] = [_r(x0), _r(y0), _r(x1), _r(y1)]
            n["w"] = _r(sh["w"] * s)
        else:  # circle / ring
            x, y = pt(p[0], p[1])
            n["p"] = [_r(x), _r(y)]
            n["r"] = _r(sh["r"] * s)
            if t == "ring":
                n["w"] = _r(sh["w"] * s)
        out.append(n)
    return out


# ------------------------------------------------------------------ piese comune

def wheel(x, y, r, rim=SILVER):
    return [C(INK, x, y, r), C(rim, x, y, r * 0.5)]


def man(cx, cy, s, shirt, skin=SKIN, hat=None, hat_h=0.0):
    """Om (bust): cap + umeri."""
    out = [HALF(shirt, cx, cy + 0.5 * s, 0.6 * s), C(skin, cx, cy - 0.12 * s, 0.34 * s)]
    if hat:
        out.append(HALF(hat, cx, cy - 0.2 * s, 0.38 * s))
        out.append(R(hat, cx - 0.46 * s, cy - 0.22 * s, 0.92 * s, 0.1 * s))
    return out


def car(body, dy=0.0, s=1.0, glass=SKY, roof=None):
    """Masina din profil, centrata pe 0. body = culoarea caroseriei."""
    k = lambda x, y: (x * s, y * s + dy)
    top = roof or body
    return [
        P(body, k(-0.95, 0.42), k(-0.95, 0.02), k(-0.62, -0.06), k(-0.36, -0.46), k(0.36, -0.46), k(0.62, -0.06), k(0.95, 0.04), k(0.95, 0.42)),
        P(top, k(-0.36, -0.46), k(0.36, -0.46), k(0.5, -0.2), k(-0.5, -0.2)) if roof else P(body, k(-0.36, -0.46), k(0.36, -0.46), k(0.5, -0.2), k(-0.5, -0.2)),
        P(glass, k(-0.46, -0.1), k(-0.28, -0.38), k(-0.04, -0.38), k(-0.04, -0.1)),
        P(glass, k(0.05, -0.1), k(0.05, -0.38), k(0.3, -0.38), k(0.46, -0.1)),
        R(YEL, 0.84 * s, 0.1 * s + dy, 0.11 * s, 0.1 * s),
        R(RED, -0.95 * s, 0.1 * s + dy, 0.1 * s, 0.1 * s),
        *wheel(-0.5 * s, 0.44 * s + dy, 0.27 * s),
        *wheel(0.5 * s, 0.44 * s + dy, 0.27 * s),
    ]


def window(x, y, w, h, c=SKY):
    return R(c, x, y, w, h)


def dollar(cx, cy, s, c):
    """Semnul $ (S din doua arce + bara verticala)."""
    return [
        BAND(c, cx, cy - 0.2 * s, 0.1 * s, 0.26 * s, -30, 260),
        BAND(c, cx, cy + 0.2 * s, 0.1 * s, 0.26 * s, 150, 440),
        L(c, cx, cy - 0.62 * s, cx, cy + 0.62 * s, 0.1 * s),
    ]


# ------------------------------------------------------------------ registru

ICONS = []


def I(id_, name, group, shapes):
    ICONS.append((id_, name, group, shapes))


G_INST, G_SERV, G_COM, G_FOOD, G_JOB, G_TRANS, G_REC, G_HOME, G_EVT, G_PERS = (
    "INSTITUȚII", "SERVICII", "COMERȚ", "MÂNCARE", "JOBURI", "TRANSPORT", "RECREERE", "LOCUINȚE", "EVENIMENTE", "PERSONAL")

GROUPS = [
    (G_INST, "#4C7DFF"),
    (G_SERV, "#22B8A6"),
    (G_COM, "#A970FF"),
    (G_FOOD, "#FF7A45"),
    (G_JOB, "#F5A524"),
    (G_TRANS, "#38BDF8"),
    (G_REC, "#4CC970"),
    (G_HOME, "#D9B27C"),
    (G_EVT, "#F0446A"),
    (G_PERS, "#FFD24A"),
]
