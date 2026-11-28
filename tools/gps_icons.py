#!/usr/bin/env python3
"""Biblioteca de iconite GPS FlowCity (sursa unica).

Fiecare iconita e o lista de forme in coordonate normalizate -1..1 (y in jos), cu aceleasi
primitive pe care le deseneaza modul (GpsIcons.custom): poly (umplut, triangulat in joc),
line (grosime w), circle (raza r), ring (raza r, grosime w), rect (x, y, w, h).
"dark": true = decupaj (in joc ia culoarea fundalului insemnului).

Genereaza:
  mod116/.../gps/GpsIconLib.java            datele pentru mod (apoi port in mod/ cu port116to120.py)
  plugin/.../bridge/gps/GpsCatalog.java      categoriile implicite (grup, iconita, culoare) pentru server
  tools/gps-icons-preview.html               plansa de previzualizare (aceleasi forme, randate ca SVG)

Folosire: python3 tools/gps_icons.py [cale_extra_pentru_preview.html]
Toate formele sunt desenate de mana aici (originale FlowCity), fara asset-uri externe.
"""
import colorsys
import json
import math
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W = 0.22  # grosimea standard a liniei (aceeasi peste tot = stil coerent)


# ------------------------------------------------------------------ primitive

def P(*pts, dark=False):
    flat = []
    for p in pts:
        flat += [round(p[0], 3), round(p[1], 3)]
    s = {"t": "poly", "p": flat}
    if dark:
        s["dark"] = True
    return s


def R(x, y, w, h, dark=False):
    s = {"t": "rect", "p": [round(x, 3), round(y, 3), round(w, 3), round(h, 3)]}
    if dark:
        s["dark"] = True
    return s


def C(x, y, r, dark=False):
    s = {"t": "circle", "p": [round(x, 3), round(y, 3)], "r": round(r, 3)}
    if dark:
        s["dark"] = True
    return s


def O(x, y, r, w=W, dark=False):
    s = {"t": "ring", "p": [round(x, 3), round(y, 3)], "r": round(r, 3), "w": round(w, 3)}
    if dark:
        s["dark"] = True
    return s


def L(x0, y0, x1, y1, w=W, dark=False):
    s = {"t": "line", "p": [round(x0, 3), round(y0, 3), round(x1, 3), round(y1, 3)], "w": round(w, 3)}
    if dark:
        s["dark"] = True
    return s


def arc_pts(cx, cy, r, a0, a1, n=12):
    """Puncte pe un arc (grade, 0 = dreapta, sens orar pe ecran)."""
    out = []
    for i in range(n + 1):
        a = math.radians(a0 + (a1 - a0) * i / n)
        out.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    return out


def half(cx, cy, r, up=True, dark=False, n=14):
    """Semidisc (cupola) cu baza orizontala la cy."""
    pts = arc_pts(cx, cy, r, 180, 360, n) if up else arc_pts(cx, cy, r, 0, 180, n)
    return P(*pts, dark=dark)


def band(cx, cy, r0, r1, a0, a1, dark=False, n=12):
    """Arc gros (felie de inel) intre r0 si r1."""
    outer = arc_pts(cx, cy, r1, a0, a1, n)
    inner = arc_pts(cx, cy, r0, a1, a0, n)
    return P(*(outer + inner), dark=dark)


def ellipse(cx, cy, rx, ry, dark=False, n=20):
    pts = [(cx + math.cos(2 * math.pi * i / n) * rx, cy + math.sin(2 * math.pi * i / n) * ry) for i in range(n)]
    return P(*pts, dark=dark)


def star(cx, cy, ro, ri, n=5, rot=-90, dark=False):
    pts = []
    for i in range(n * 2):
        r = ro if i % 2 == 0 else ri
        a = math.radians(rot + 180.0 / n * i)
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    return P(*pts, dark=dark)


def heart(cx, cy, s, dark=False):
    pts = []
    for i in range(28):
        t = 2 * math.pi * i / 28
        x = 16 * math.sin(t) ** 3
        y = -(13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))
        pts.append((cx + x / 17.0 * s, cy + y / 17.0 * s + 0.05 * s))
    return P(*pts, dark=dark)


def car(dy=0.0, s=1.0):
    """Masina din profil (de la stanga la dreapta), centrata pe 0."""
    k = lambda x, y: (x * s, y * s + dy)
    return [
        P(k(-0.95, 0.42), k(-0.95, 0.0), k(-0.6, -0.08), k(-0.34, -0.48), k(0.36, -0.48), k(0.62, -0.08), k(0.95, 0.02), k(0.95, 0.42)),
        P(k(-0.44, -0.1), k(-0.27, -0.38), k(-0.04, -0.38), k(-0.04, -0.1), dark=True),
        P(k(0.05, -0.1), k(0.05, -0.38), k(0.3, -0.38), k(0.46, -0.1), dark=True),
        C(*k(-0.5, 0.44), 0.27 * s, dark=True),
        C(*k(0.5, 0.44), 0.27 * s, dark=True),
        C(*k(-0.5, 0.44), 0.13 * s),
        C(*k(0.5, 0.44), 0.13 * s),
    ]


def house(dark_door=True):
    out = [
        P((-0.95, -0.05), (0.0, -0.9), (0.95, -0.05), (0.72, -0.05), (0.72, 0.88), (-0.72, 0.88), (-0.72, -0.05)),
    ]
    if dark_door:
        out.append(R(-0.2, 0.3, 0.4, 0.58, dark=True))
    return out


def person(cx, cy, s):
    return [C(cx, cy - 0.42 * s, 0.3 * s), half(cx, cy + 0.42 * s, 0.55 * s)]


# ------------------------------------------------------------------ iconitele
# (id, nume, grup, forme) — id-urile vechi (police, hospital, ...) se pastreaza pentru compatibilitate.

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

# --- INSTITUTII
I("police", "Poliție", G_INST, [
    P((-0.78, -0.88), (0.78, -0.88), (0.78, 0.12), (0.0, 0.95), (-0.78, 0.12)),
    star(0, -0.06, 0.42, 0.18, dark=True),
])
I("hospital", "Spital", G_INST, [R(-0.27, -0.9, 0.54, 1.8), R(-0.9, -0.27, 1.8, 0.54)])
I("fire", "Pompieri", G_INST, [
    P((0.0, -0.98), (0.42, -0.42), (0.55, -0.62), (0.82, -0.05), (0.78, 0.45), (0.42, 0.88), (-0.42, 0.88), (-0.8, 0.45), (-0.8, -0.1), (-0.45, -0.5)),
    P((0.0, -0.12), (0.32, 0.3), (0.28, 0.62), (0.0, 0.78), (-0.28, 0.62), (-0.32, 0.3), dark=True),
])
I("city_hall", "Primărie", G_INST, [
    L(0, -0.98, 0, -0.62, 0.12),
    half(0, -0.2, 0.44),
    R(-0.8, -0.2, 1.6, 0.12),
    R(-0.72, -0.08, 1.44, 0.82),
    R(-0.5, 0.05, 0.18, 0.5, dark=True), R(0.32, 0.05, 0.18, 0.5, dark=True), R(-0.13, 0.22, 0.26, 0.52, dark=True),
    R(-0.92, 0.74, 1.84, 0.18),
])
I("court", "Tribunal", G_INST, [
    L(0, -0.9, 0, 0.66, W),
    R(-0.48, 0.66, 0.96, 0.22),
    L(-0.78, -0.58, 0.78, -0.58, W),
    C(0, -0.72, 0.14),
    L(-0.72, -0.58, -0.95, 0.02, 0.1), L(-0.72, -0.58, -0.49, 0.02, 0.1),
    L(0.72, -0.58, 0.49, 0.02, 0.1), L(0.72, -0.58, 0.95, 0.02, 0.1),
    half(-0.72, 0.0, 0.26, up=False), half(0.72, 0.0, 0.26, up=False),
])
I("prison", "Închisoare", G_INST, [
    R(-0.85, -0.85, 1.7, 1.7),
    R(-0.66, -0.66, 1.32, 1.32, dark=True),
    R(-0.5, -0.66, 0.16, 1.32), R(-0.08, -0.66, 0.16, 1.32), R(0.34, -0.66, 0.16, 1.32),
    R(-0.66, -0.1, 1.32, 0.14),
])
I("embassy", "Ambasadă", G_INST, [
    L(-0.62, -0.95, -0.62, 0.55, 0.14),
    P((-0.55, -0.92), (0.55, -0.92), (0.38, -0.66), (0.55, -0.4), (-0.55, -0.4)),
    R(-0.95, 0.2, 1.9, 0.12),
    R(-0.82, 0.32, 1.64, 0.4),
    R(-0.6, 0.38, 0.16, 0.34, dark=True), R(-0.08, 0.38, 0.16, 0.34, dark=True), R(0.44, 0.38, 0.16, 0.34, dark=True),
    R(-0.95, 0.72, 1.9, 0.18),
])
I("army", "Armată", G_INST, [
    P((-0.85, -0.25), (0.0, -0.9), (0.85, -0.25), (0.85, 0.1), (0.0, -0.55), (-0.85, 0.1)),
    P((-0.85, 0.3), (0.0, -0.35), (0.85, 0.3), (0.85, 0.65), (0.0, 0.0), (-0.85, 0.65)),
    star(0, 0.62, 0.3, 0.13),
])
I("border", "Vamă", G_INST, [
    R(-0.95, -0.12, 0.3, 1.0),
    P((-0.65, -0.32), (0.95, -0.62), (0.95, -0.32), (-0.65, -0.02)),
    P((-0.25, -0.38), (0.05, -0.43), (0.05, -0.13), (-0.25, -0.08), dark=True),
    P((0.38, -0.5), (0.65, -0.55), (0.65, -0.25), (0.38, -0.2), dark=True),
    R(-1.0, 0.78, 0.4, 0.12),
])

# --- SERVICII
I("bank", "Bancă", G_SERV, [
    P((-0.98, -0.32), (0.0, -0.95), (0.98, -0.32)),
    R(-0.88, -0.32, 1.76, 0.14),
    R(-0.72, -0.1, 0.24, 0.74), R(-0.12, -0.1, 0.24, 0.74), R(0.48, -0.1, 0.24, 0.74),
    R(-0.95, 0.66, 1.9, 0.24),
])
I("atm", "ATM", G_SERV, [
    R(-0.72, -0.92, 1.44, 1.84),
    R(-0.54, -0.74, 1.08, 0.62, dark=True),
    L(-0.3, -0.43, 0.3, -0.43, 0.1),
    R(-0.48, 0.04, 0.24, 0.18, dark=True), R(-0.12, 0.04, 0.24, 0.18, dark=True), R(0.24, 0.04, 0.24, 0.18, dark=True),
    R(-0.48, 0.32, 0.24, 0.18, dark=True), R(-0.12, 0.32, 0.24, 0.18, dark=True), R(0.24, 0.32, 0.24, 0.18, dark=True),
    R(-0.5, 0.64, 1.0, 0.1, dark=True),
])
I("post", "Poștă", G_SERV, [
    R(-0.92, -0.62, 1.84, 1.24),
    L(-0.86, -0.56, 0.0, 0.12, 0.16, dark=True), L(0.86, -0.56, 0.0, 0.12, 0.16, dark=True),
    L(-0.86, 0.56, -0.25, -0.05, 0.12, dark=True), L(0.86, 0.56, 0.25, -0.05, 0.12, dark=True),
])
I("fuel", "Benzinărie", G_SERV, [
    R(-0.75, -0.92, 1.0, 1.72),
    R(-0.58, -0.74, 0.66, 0.5, dark=True),
    R(-0.92, 0.72, 1.34, 0.2),
    L(0.25, -0.5, 0.62, -0.28, 0.16), L(0.62, -0.28, 0.62, 0.45, 0.16), L(0.62, 0.45, 0.82, 0.45, 0.16),
    L(0.82, 0.45, 0.82, -0.52, 0.16), R(0.72, -0.72, 0.22, 0.22),
])
I("ev_charge", "Încărcare EV", G_SERV, [
    R(-0.5, -0.92, 0.18, 0.4), R(0.32, -0.92, 0.18, 0.4),
    P((-0.7, -0.55), (0.7, -0.55), (0.7, -0.05), (0.38, 0.32), (-0.38, 0.32), (-0.7, -0.05)),
    P((0.1, -0.48), (-0.22, -0.08), (0.0, -0.08), (-0.12, 0.22), (0.24, -0.18), (0.02, -0.18), (0.16, -0.48), dark=True),
    R(-0.11, 0.32, 0.22, 0.35), L(0.0, 0.62, 0.0, 0.95, 0.14),
])
I("repair", "Service auto", G_SERV, [
    L(-0.62, 0.62, 0.3, -0.3, 0.3),
    C(0.46, -0.46, 0.42),
    P((0.3, -0.62), (0.62, -0.94), (0.94, -0.62), (0.62, -0.3), dark=True),
    C(-0.66, 0.66, 0.24),
    C(-0.66, 0.66, 0.1, dark=True),
])
I("tuning", "Tuning", G_SERV, [
    L(-0.72, 0.72, 0.72, -0.72, 0.24), L(-0.72, -0.72, 0.72, 0.72, 0.24),
    C(0.74, -0.74, 0.28), C(-0.74, -0.74, 0.28),
    C(0.74, -0.74, 0.12, dark=True), C(-0.74, -0.74, 0.12, dark=True),
    C(0.74, 0.74, 0.2), C(-0.74, 0.74, 0.2),
])
I("carwash", "Spălătorie", G_SERV, car(0.32, 0.92) + [
    P((-0.45, -0.95), (-0.32, -0.7), (-0.45, -0.58), (-0.58, -0.7)),
    P((0.0, -0.98), (0.13, -0.73), (0.0, -0.61), (-0.13, -0.73)),
    P((0.45, -0.95), (0.58, -0.7), (0.45, -0.58), (0.32, -0.7)),
])
I("parking", "Parcare", G_SERV, [
    R(-0.85, -0.9, 1.7, 1.8),
    P((-0.42, -0.62), (0.18, -0.62), (0.46, -0.42), (0.46, -0.05), (0.18, 0.15), (-0.14, 0.15), (-0.14, 0.62), (-0.42, 0.62), dark=True),
    R(-0.14, -0.38, 0.32, 0.3),
])
I("garage", "Garaj", G_SERV, [
    P((-0.98, -0.2), (0.0, -0.92), (0.98, -0.2), (0.78, -0.2), (0.78, 0.9), (-0.78, 0.9), (-0.78, -0.2)),
    R(-0.54, 0.02, 1.08, 0.88, dark=True),
    R(-0.54, 0.2, 1.08, 0.1), R(-0.54, 0.42, 1.08, 0.1), R(-0.54, 0.64, 1.08, 0.1),
])
I("pound", "Depozit / Pound", G_SERV, [
    R(-0.7, -0.95, 1.4, 0.22),
    L(0.0, -0.75, 0.0, 0.1, W),
    band(0.0, 0.4, 0.2, 0.4, -10, 200),
    P((0.36, 0.26), (0.58, 0.12), (0.52, 0.42)),
])
I("dealer", "Dealership", G_SERV, car(0.25) + [
    P((0.25, -0.98), (0.75, -0.98), (0.95, -0.78), (0.75, -0.58), (0.25, -0.58)),
    C(0.38, -0.78, 0.07, dark=True),
])
I("rental", "Închirieri", G_SERV, [
    O(-0.45, 0.0, 0.34, 0.22),
    L(-0.12, 0.0, 0.92, 0.0, W),
    R(0.45, 0.0, 0.16, 0.36), R(0.74, 0.0, 0.16, 0.26),
])

# --- COMERT
I("shop", "Magazin", G_COM, [
    O(0.0, -0.4, 0.34, 0.15),
    P((-0.8, -0.3), (0.8, -0.3), (0.68, 0.9), (-0.68, 0.9)),
    C(-0.34, -0.1, 0.08, dark=True), C(0.34, -0.1, 0.08, dark=True),
])
I("mall", "Mall", G_COM, [
    R(-0.95, -0.25, 1.9, 1.15),
    P((-0.95, -0.25), (-0.6, -0.8), (0.6, -0.8), (0.95, -0.25)),
    R(-0.8, -0.05, 0.4, 0.3, dark=True), R(-0.2, -0.05, 0.4, 0.3, dark=True), R(0.4, -0.05, 0.4, 0.3, dark=True),
    R(-0.25, 0.45, 0.5, 0.45, dark=True),
])
I("supermarket", "Supermarket", G_COM, [
    L(-0.98, -0.75, -0.66, -0.75, 0.16),
    L(-0.66, -0.75, -0.42, 0.32, 0.16),
    P((-0.6, -0.5), (0.95, -0.5), (0.78, 0.2), (-0.45, 0.2)),
    L(-0.42, 0.42, 0.7, 0.42, 0.14),
    C(-0.3, 0.72, 0.17), C(0.58, 0.72, 0.17),
])
I("clothes", "Haine", G_COM, [
    P((-0.35, -0.85), (0.0, -0.6), (0.35, -0.85), (0.95, -0.45), (0.7, -0.05), (0.48, -0.2), (0.48, 0.88), (-0.48, 0.88), (-0.48, -0.2), (-0.7, -0.05), (-0.95, -0.45)),
])
I("jewelry", "Bijuterii", G_COM, [
    P((-0.92, -0.3), (-0.5, -0.8), (0.5, -0.8), (0.92, -0.3), (0.0, 0.92)),
    L(-0.88, -0.3, 0.88, -0.3, 0.09, dark=True),
    L(-0.22, -0.78, -0.32, -0.3, 0.08, dark=True), L(0.22, -0.78, 0.32, -0.3, 0.08, dark=True),
    L(-0.32, -0.3, 0.0, 0.85, 0.08, dark=True), L(0.32, -0.3, 0.0, 0.85, 0.08, dark=True),
])
I("gunshop", "Armurier", G_COM, [
    P((-0.92, -0.55), (0.9, -0.55), (0.9, -0.2), (-0.15, -0.2), (-0.05, 0.85), (-0.55, 0.85), (-0.6, -0.2), (-0.92, -0.2)),
    R(0.62, -0.68, 0.14, 0.14),
    band(0.1, -0.2, 0.12, 0.24, 0, 180),
])
I("electronics", "Electronice", G_COM, [
    R(-0.92, -0.78, 1.84, 1.2),
    R(-0.76, -0.62, 1.52, 0.88, dark=True),
    R(-0.1, 0.42, 0.2, 0.28),
    R(-0.48, 0.68, 0.96, 0.16),
])
I("furniture", "Mobilă", G_COM, [
    R(-0.66, -0.6, 1.32, 0.62),
    R(-0.98, -0.25, 0.34, 0.85), R(0.64, -0.25, 0.34, 0.85),
    R(-0.66, 0.02, 1.32, 0.42),
    R(-0.9, 0.6, 0.18, 0.3), R(0.72, 0.6, 0.18, 0.3),
])
I("pharmacy", "Farmacie", G_COM, [
    L(-0.45, 0.45, 0.45, -0.45, 0.62),
    C(-0.45, 0.45, 0.31), C(0.45, -0.45, 0.31),
    L(-0.3, -0.3, 0.3, 0.3, 0.1, dark=True),
    L(-0.62, 0.38, -0.38, 0.62, 0.08),
])
I("barber", "Frizer", G_COM, [
    O(-0.48, 0.55, 0.26, 0.17), O(0.48, 0.55, 0.26, 0.17),
    L(-0.3, 0.36, 0.55, -0.9, 0.2), L(0.3, 0.36, -0.55, -0.9, 0.2),
    C(0.0, -0.08, 0.09, dark=True),
])
I("tattoo", "Tatuaje", G_COM, [
    L(0.9, -0.9, 0.3, -0.3, 0.38),
    L(0.3, -0.3, -0.2, 0.2, 0.14),
    P((-0.45, 0.25), (-0.18, 0.62), (-0.45, 0.95), (-0.72, 0.62)),
])
I("market", "Piață", G_COM, [
    R(-0.95, -0.85, 1.9, 0.42),
    R(-0.57, -0.85, 0.38, 0.42, dark=True), R(0.19, -0.85, 0.38, 0.42, dark=True),
    L(-0.82, -0.43, -0.82, 0.9, 0.14), L(0.82, -0.43, 0.82, 0.9, 0.14),
    R(-0.95, 0.15, 1.9, 0.28),
    C(-0.42, 0.0, 0.15), C(0.0, -0.02, 0.15), C(0.42, 0.0, 0.15),
])

# --- MANCARE
I("restaurant", "Restaurant", G_FOOD, [
    L(-0.55, -0.92, -0.55, 0.92, 0.18),
    L(-0.85, -0.92, -0.85, -0.25, 0.12), L(-0.25, -0.92, -0.25, -0.25, 0.12),
    P((-0.92, -0.32), (-0.18, -0.32), (-0.3, -0.1), (-0.8, -0.1)),
    L(0.55, -0.1, 0.55, 0.92, 0.18),
    P((0.45, -0.92), (0.88, -0.6), (0.88, 0.05), (0.45, 0.05)),
])
I("fastfood", "Fast-food", G_FOOD, [
    half(0.0, -0.12, 0.88),
    R(-0.95, 0.0, 1.9, 0.14),
    R(-0.9, 0.2, 1.8, 0.22),
    P((-0.88, 0.52), (0.88, 0.52), (0.76, 0.82), (-0.76, 0.82)),
    C(-0.35, -0.48, 0.06, dark=True), C(0.05, -0.62, 0.06, dark=True), C(0.4, -0.42, 0.06, dark=True),
])
I("cafe", "Cafenea", G_FOOD, [
    P((-0.75, -0.3), (0.45, -0.3), (0.35, 0.62), (-0.65, 0.62)),
    O(0.5, 0.08, 0.24, 0.14),
    R(-0.92, 0.72, 1.6, 0.14),
    L(-0.35, -0.95, -0.35, -0.48, 0.12), L(0.05, -0.95, 0.05, -0.48, 0.12),
])
I("bar", "Bar", G_FOOD, [
    P((-0.85, -0.8), (0.85, -0.8), (0.0, 0.08)),
    P((-0.6, -0.55), (0.6, -0.55), (0.0, 0.0), dark=True),
    L(0.0, 0.05, 0.0, 0.72, 0.14),
    R(-0.45, 0.72, 0.9, 0.16),
    C(-0.12, -0.38, 0.14),
    L(0.25, -0.95, 0.5, -0.55, 0.08),
])
I("club", "Club", G_FOOD, [
    C(0.0, 0.12, 0.8),
    L(-0.8, 0.12, 0.8, 0.12, 0.08, dark=True),
    ellipse(0.0, 0.12, 0.38, 0.8, dark=True),
    ellipse(0.0, 0.12, 0.26, 0.68),
    L(-0.7, -0.28, 0.7, -0.28, 0.08, dark=True), L(-0.7, 0.52, 0.7, 0.52, 0.08, dark=True),
    L(0.0, -0.68, 0.0, -0.98, 0.1),
])
I("pizza", "Pizzerie", G_FOOD, [
    R(-0.92, -0.9, 1.84, 0.3),
    P((-0.82, -0.6), (0.82, -0.6), (0.0, 0.95)),
    C(-0.3, -0.32, 0.15, dark=True), C(0.28, -0.3, 0.13, dark=True), C(0.0, 0.18, 0.13, dark=True),
])

# --- JOBURI
I("jobs", "Job", G_JOB, [
    R(-0.95, -0.42, 1.9, 1.32),
    O(0.0, -0.5, 0.32, 0.15),
    R(-0.95, 0.08, 1.9, 0.12, dark=True),
    R(-0.16, -0.02, 0.32, 0.32),
])
I("taxi", "Taxi", G_JOB, car(0.25) + [R(-0.32, -0.88, 0.64, 0.3), R(-0.2, -0.82, 0.4, 0.18, dark=True)])
I("mechanic", "Mecanic", G_JOB, [
    C(0.0, 0.0, 0.62),
    L(0, -0.95, 0, 0.95, 0.34), L(-0.95, 0, 0.95, 0, 0.34),
    L(-0.67, -0.67, 0.67, 0.67, 0.34), L(-0.67, 0.67, 0.67, -0.67, 0.34),
    C(0.0, 0.0, 0.26, dark=True),
])
I("electrician", "Electrician", G_JOB, [
    P((0.25, -0.98), (-0.62, 0.12), (-0.05, 0.12), (-0.28, 0.98), (0.65, -0.18), (0.08, -0.18)),
])
I("gardener", "Grădinar", G_JOB, [
    L(0.0, 0.95, 0.0, -0.1, 0.16),
    P((0.0, -0.05), (-0.25, -0.55), (-0.85, -0.65), (-0.62, -0.18)),
    P((0.0, 0.25), (0.28, -0.3), (0.88, -0.42), (0.65, 0.08)),
    R(-0.55, 0.72, 1.1, 0.22),
])
I("garbage", "Gunoier", G_JOB, [
    R(-0.8, -0.72, 1.6, 0.18),
    R(-0.2, -0.92, 0.4, 0.2),
    P((-0.7, -0.45), (0.7, -0.45), (0.55, 0.92), (-0.55, 0.92)),
    L(-0.3, -0.25, -0.24, 0.72, 0.1, dark=True), L(0.0, -0.25, 0.0, 0.72, 0.1, dark=True), L(0.3, -0.25, 0.24, 0.72, 0.1, dark=True),
])
I("courier", "Curier", G_JOB, [
    P((-0.9, -0.42), (0.0, -0.9), (0.9, -0.42), (0.0, 0.06)),
    P((-0.9, -0.3), (-0.06, 0.16), (-0.06, 0.95), (-0.9, 0.48)),
    P((0.9, -0.3), (0.06, 0.16), (0.06, 0.95), (0.9, 0.48)),
    P((-0.45, -0.66), (0.42, -0.18), (0.42, 0.08), (-0.45, -0.4), dark=True),
])
I("fisher", "Pescar", G_JOB, [
    ellipse(-0.1, 0.0, 0.62, 0.38),
    P((0.4, 0.0), (0.95, -0.42), (0.95, 0.42)),
    C(-0.42, -0.08, 0.08, dark=True),
    L(-0.05, -0.32, 0.12, 0.32, 0.07, dark=True),
])
I("fishing", "Pescuit", G_JOB, [
    L(0.25, -0.95, 0.25, 0.3, 0.16),
    band(-0.08, 0.3, 0.2, 0.36, -10, 190),
    P((-0.5, 0.25), (-0.38, 0.0), (-0.25, 0.25)),
    C(0.25, -0.95, 0.14),
])
I("bait", "Momeală", G_JOB, [
    ellipse(0.0, -0.3, 0.7, 0.34),
    P((0.6, -0.3), (0.95, -0.6), (0.95, 0.0)),
    C(-0.38, -0.38, 0.08, dark=True),
    L(-0.05, 0.04, -0.05, 0.5, 0.12),
    band(-0.3, 0.52, 0.12, 0.26, -10, 190, n=10),
])
I("miner", "Miner", G_JOB, [
    L(-0.7, 0.85, 0.35, -0.2, 0.18),
    band(0.0, 0.62, 0.95, 1.18, 218, 322, n=14),
])
I("lumberjack", "Tăietor lemne", G_JOB, [
    L(-0.6, 0.92, 0.42, -0.55, 0.17),
    P((0.12, -0.72), (0.52, -0.98), (0.95, -0.42), (0.62, -0.18)),
])
I("farmer", "Fermier", G_JOB, [
    L(0.0, 0.95, 0.0, -0.95, 0.12),
    ellipse(-0.24, -0.55, 0.17, 0.25), ellipse(0.24, -0.55, 0.17, 0.25),
    ellipse(-0.24, -0.08, 0.17, 0.25), ellipse(0.24, -0.08, 0.17, 0.25),
    ellipse(-0.24, 0.39, 0.17, 0.25), ellipse(0.24, 0.39, 0.17, 0.25),
    ellipse(0.0, -0.88, 0.12, 0.2),
])
I("trucker", "Șofer TIR", G_JOB, [
    R(-0.98, -0.7, 1.22, 1.1),
    P((0.3, -0.35), (0.7, -0.35), (0.98, 0.0), (0.98, 0.4), (0.3, 0.4)),
    P((0.42, -0.22), (0.66, -0.22), (0.82, 0.0), (0.42, 0.0), dark=True),
    C(-0.62, 0.52, 0.22, dark=True), C(-0.12, 0.52, 0.22, dark=True), C(0.62, 0.52, 0.22, dark=True),
    C(-0.62, 0.52, 0.1), C(-0.12, 0.52, 0.1), C(0.62, 0.52, 0.1),
])
I("construction", "Construcții", G_JOB, [
    half(0.0, 0.25, 0.75),
    R(-0.95, 0.25, 1.9, 0.24),
    R(-0.1, -0.55, 0.2, 0.8, dark=True),
    R(-0.92, 0.62, 1.84, 0.12, dark=True),
])
I("docks", "Port / Docuri", G_JOB, [
    O(0.0, -0.72, 0.18, 0.13),
    L(0.0, -0.55, 0.0, 0.88, 0.17),
    L(-0.45, -0.3, 0.45, -0.3, 0.15),
    band(0.0, 0.18, 0.62, 0.8, 20, 160, n=14),
    P((-0.88, 0.32), (-0.55, 0.15), (-0.72, 0.52)),
    P((0.88, 0.32), (0.55, 0.15), (0.72, 0.52)),
])
I("instructor", "Instructor auto/zbor", G_JOB, [
    O(0.0, 0.0, 0.76, 0.2),
    C(0.0, 0.0, 0.22),
    L(-0.72, 0.0, -0.2, 0.0, 0.16), L(0.2, 0.0, 0.72, 0.0, 0.16), L(0.0, 0.2, 0.0, 0.72, 0.16),
])
I("news", "CNN / Știri", G_JOB, [
    R(-0.92, -0.78, 1.84, 1.56),
    R(-0.74, -0.6, 0.66, 0.5, dark=True),
    L(0.06, -0.5, 0.74, -0.5, 0.1, dark=True), L(0.06, -0.25, 0.74, -0.25, 0.1, dark=True),
    L(-0.74, 0.06, 0.74, 0.06, 0.1, dark=True), L(-0.74, 0.3, 0.74, 0.3, 0.1, dark=True), L(-0.74, 0.54, 0.3, 0.54, 0.1, dark=True),
])

# --- TRANSPORT
I("airport", "Aeroport", G_TRANS, [
    P((-0.12, -0.75), (0.0, -0.98), (0.12, -0.75), (0.12, 0.62), (-0.12, 0.62)),
    P((-0.12, -0.2), (-0.95, 0.22), (-0.95, 0.4), (-0.12, 0.18)),
    P((0.12, -0.2), (0.95, 0.22), (0.95, 0.4), (0.12, 0.18)),
    P((-0.1, 0.55), (-0.42, 0.85), (-0.42, 0.98), (0.0, 0.85), (0.42, 0.98), (0.42, 0.85), (0.1, 0.55)),
])
I("heliport", "Heliport", G_TRANS, [
    O(0.0, 0.0, 0.8, 0.16),
    R(-0.42, -0.45, 0.2, 0.9), R(0.22, -0.45, 0.2, 0.9), R(-0.22, -0.08, 0.44, 0.16),
])
I("train", "Gară", G_TRANS, [
    P((-0.62, -0.62), (-0.42, -0.9), (0.42, -0.9), (0.62, -0.62), (0.62, 0.55), (-0.62, 0.55)),
    R(-0.46, -0.62, 0.92, 0.48, dark=True),
    C(-0.32, 0.25, 0.1, dark=True), C(0.32, 0.25, 0.1, dark=True),
    L(-0.42, 0.58, -0.7, 0.95, 0.14), L(0.42, 0.58, 0.7, 0.95, 0.14),
])
I("bus", "Stație autobuz", G_TRANS, [
    R(-0.72, -0.9, 1.44, 1.52),
    R(-0.56, -0.72, 1.12, 0.62, dark=True),
    R(-0.56, 0.16, 0.3, 0.16, dark=True), R(0.26, 0.16, 0.3, 0.16, dark=True),
    R(-0.6, 0.62, 0.26, 0.3), R(0.34, 0.62, 0.26, 0.3),
])
I("ferry", "Port / Feribot", G_TRANS, [
    P((-0.95, 0.05), (0.95, 0.05), (0.65, 0.55), (-0.65, 0.55)),
    R(-0.48, -0.45, 0.9, 0.5),
    R(-0.32, -0.33, 0.18, 0.16, dark=True), R(0.0, -0.33, 0.18, 0.16, dark=True),
    R(0.08, -0.85, 0.22, 0.42),
    L(-0.9, 0.82, 0.9, 0.82, 0.12),
])
I("metro", "Metrou", G_TRANS, [
    L(-0.68, 0.85, -0.68, -0.8, 0.26), L(-0.68, -0.8, 0.0, 0.25, 0.26),
    L(0.0, 0.25, 0.68, -0.8, 0.26), L(0.68, -0.8, 0.68, 0.85, 0.26),
])

# --- RECREERE
I("park", "Parc", G_REC, [
    C(0.0, -0.45, 0.48), C(-0.42, -0.05, 0.4), C(0.42, -0.05, 0.4),
    R(-0.11, 0.1, 0.22, 0.82),
    R(-0.55, 0.82, 1.1, 0.12),
])
I("beach", "Plajă", G_REC, [
    half(0.0, -0.12, 0.9),
    P((-0.9, -0.12), (-0.3, -0.12), (-0.6, -0.3), dark=True), P((0.3, -0.12), (0.9, -0.12), (0.6, -0.3), dark=True),
    L(0.0, -0.15, 0.0, 0.85, 0.14),
    L(-0.95, 0.85, 0.95, 0.85, 0.14),
])
I("stadium", "Stadion", G_REC, [
    ellipse(0.0, 0.0, 0.95, 0.68),
    ellipse(0.0, 0.0, 0.7, 0.45, dark=True),
    ellipse(0.0, 0.0, 0.52, 0.3),
    L(0.0, -0.3, 0.0, 0.3, 0.07, dark=True),
])
I("gym", "Sală fitness", G_REC, [
    L(-0.6, 0.0, 0.6, 0.0, 0.16),
    R(-0.82, -0.52, 0.2, 1.04), R(0.62, -0.52, 0.2, 1.04),
    R(-0.98, -0.32, 0.16, 0.64), R(0.82, -0.32, 0.16, 0.64),
])
I("cinema", "Cinema", G_REC, [
    R(-0.9, -0.25, 1.8, 1.1),
    P((-0.92, -0.42), (0.82, -0.82), (0.9, -0.52), (-0.84, -0.12)),
    P((-0.6, -0.48), (-0.32, -0.55), (-0.5, -0.22), dark=True),
    P((-0.05, -0.6), (0.23, -0.66), (0.05, -0.34), dark=True),
    P((0.48, -0.72), (0.76, -0.78), (0.58, -0.46), dark=True),
])
I("casino", "Cazino", G_REC, [
    R(-0.85, -0.85, 1.7, 1.7),
    C(-0.45, -0.45, 0.15, dark=True), C(0.45, -0.45, 0.15, dark=True), C(0.0, 0.0, 0.15, dark=True),
    C(-0.45, 0.45, 0.15, dark=True), C(0.45, 0.45, 0.15, dark=True),
])
I("hotel", "Hotel", G_REC, [
    R(-0.95, -0.7, 0.2, 1.6),
    R(-0.75, 0.05, 1.7, 0.5),
    R(0.75, 0.55, 0.2, 0.35),
    R(-0.66, -0.25, 0.5, 0.25),
    R(-0.1, -0.35, 1.05, 0.35),
])
I("church", "Biserică", G_REC, [
    L(0.0, -0.98, 0.0, -0.48, 0.14), L(-0.2, -0.78, 0.2, -0.78, 0.14),
    P((-0.7, -0.05), (0.0, -0.55), (0.7, -0.05), (0.7, 0.92), (-0.7, 0.92)),
    half(0.0, 0.6, 0.22, dark=True), R(-0.22, 0.6, 0.44, 0.32, dark=True),
])
I("school", "Școală / Universitate", G_REC, [
    P((-0.98, -0.3), (0.0, -0.75), (0.98, -0.3), (0.0, 0.15)),
    P((-0.55, -0.05), (0.0, 0.22), (0.55, -0.05), (0.55, 0.42), (0.0, 0.65), (-0.55, 0.42)),
    L(0.82, -0.28, 0.82, 0.5, 0.08), C(0.82, 0.55, 0.1),
])
I("museum", "Muzeu", G_REC, [
    R(-0.92, -0.8, 1.84, 1.6),
    R(-0.74, -0.62, 1.48, 1.24, dark=True),
    P((-0.74, 0.62), (-0.25, -0.05), (0.05, 0.3), (0.3, 0.05), (0.74, 0.62)),
    C(0.38, -0.3, 0.14),
])
I("event", "Eveniment", G_EVT, [
    P((0.0, -1.0), (0.26, -0.26), (1.0, 0.0), (0.26, 0.26), (0.0, 1.0), (-0.26, 0.26), (-1.0, 0.0), (-0.26, -0.26)),
])

# --- LOCUINTE
I("home", "Casă", G_HOME, house())
I("apartment", "Apartament", G_HOME, [
    R(-0.62, -0.95, 1.24, 1.9),
    R(-0.42, -0.75, 0.26, 0.24, dark=True), R(0.16, -0.75, 0.26, 0.24, dark=True),
    R(-0.42, -0.36, 0.26, 0.24, dark=True), R(0.16, -0.36, 0.26, 0.24, dark=True),
    R(-0.42, 0.03, 0.26, 0.24, dark=True), R(0.16, 0.03, 0.26, 0.24, dark=True),
    R(-0.15, 0.48, 0.3, 0.47, dark=True),
])
I("villa", "Vilă", G_HOME, [
    P((-0.98, -0.12), (-0.35, -0.68), (0.35, -0.68), (0.98, -0.12)),
    R(0.42, -0.92, 0.18, 0.4),
    R(-0.82, -0.12, 1.64, 0.98),
    R(-0.62, 0.06, 0.4, 0.28, dark=True), R(0.22, 0.06, 0.4, 0.28, dark=True),
    R(-0.16, 0.42, 0.32, 0.44, dark=True),
])
I("motel", "Hotel / Motel", G_HOME, [
    P((-0.98, 0.0), (-0.5, -0.5), (-0.02, 0.0), (-0.12, 0.0), (-0.12, 0.85), (-0.88, 0.85), (-0.88, 0.0)),
    P((0.02, 0.0), (0.5, -0.5), (0.98, 0.0), (0.88, 0.0), (0.88, 0.85), (0.12, 0.85), (0.12, 0.0)),
    R(-0.62, 0.38, 0.24, 0.47, dark=True), R(0.38, 0.38, 0.24, 0.47, dark=True),
    star(0.0, -0.75, 0.22, 0.09),
])

# --- EVENIMENTE
I("race", "Cursă", G_EVT, [
    L(-0.78, -0.95, -0.78, 0.95, 0.14),
    R(-0.7, -0.9, 1.6, 1.0),
    R(-0.7, -0.9, 0.4, 0.33, dark=True), R(0.1, -0.9, 0.4, 0.33, dark=True),
    R(-0.3, -0.57, 0.4, 0.33, dark=True), R(0.5, -0.57, 0.4, 0.33, dark=True),
    R(-0.7, -0.24, 0.4, 0.34, dark=True), R(0.1, -0.24, 0.4, 0.34, dark=True),
])
I("concert", "Concert", G_EVT, [
    C(0.18, -0.55, 0.38),
    L(-0.05, -0.28, -0.72, 0.72, 0.22),
    L(0.05, -0.85, 0.45, -0.3, 0.06, dark=True), L(-0.15, -0.7, 0.3, -0.18, 0.06, dark=True),
    C(-0.72, 0.72, 0.15),
])
I("spawn", "Spawn", G_EVT, [
    O(0.0, 0.0, 0.66, 0.18),
    C(0.0, 0.0, 0.22),
    L(0, -0.98, 0, -0.5, 0.16), L(0, 0.5, 0, 0.98, 0.16), L(-0.98, 0, -0.5, 0, 0.16), L(0.5, 0, 0.98, 0, 0.16),
])
I("info", "Info", G_EVT, [
    C(0.0, -0.62, 0.2),
    R(-0.3, -0.28, 0.44, 0.18),
    R(-0.14, -0.28, 0.3, 1.02),
    R(-0.36, 0.62, 0.72, 0.16),
])
I("danger", "Pericol / Zonă roșie", G_EVT, [
    P((0.0, -0.95), (0.98, 0.82), (-0.98, 0.82)),
    R(-0.1, -0.38, 0.2, 0.68, dark=True),
    C(0.0, 0.55, 0.12, dark=True),
])
I("illegal", "Ilegal", G_EVT, [
    C(0.0, -0.18, 0.72),
    R(-0.42, 0.3, 0.84, 0.5),
    C(-0.28, -0.2, 0.2, dark=True), C(0.28, -0.2, 0.2, dark=True),
    P((0.0, 0.08), (0.1, 0.28), (-0.1, 0.28), dark=True),
    R(-0.2, 0.55, 0.1, 0.25, dark=True), R(0.1, 0.55, 0.1, 0.25, dark=True),
])

# --- PERSONAL
I("my_home", "Casa mea", G_PERS, house(dark_door=False) + [heart(0.0, 0.4, 0.42, dark=True)])
I("favorite", "Favorit", G_PERS, [heart(0.0, 0.0, 0.95)])
I("pin", "Waypoint", G_PERS, [
    C(0.0, -0.28, 0.66),
    P((-0.56, 0.06), (0.56, 0.06), (0.0, 0.98)),
    C(0.0, -0.28, 0.26, dark=True),
])
I("flag", "Steag", G_PERS, [
    L(-0.7, -0.95, -0.7, 0.95, 0.16),
    P((-0.62, -0.9), (0.92, -0.62), (-0.62, -0.1)),
])
I("star", "Stea", G_PERS, [star(0.0, 0.06, 0.98, 0.42)])
I("my_car", "Mașina mea", G_PERS, car(0.15))
I("meetup", "Punct de întâlnire", G_PERS, person(-0.42, 0.12, 0.75) + person(0.42, 0.12, 0.75) + [
    L(-0.98, 0.9, 0.98, 0.9, 0.08),
])


# ------------------------------------------------------------------ categorii implicite (server)
# (ID, nume, grup, iconita, activa) — culorile se calculeaza din grup (nuante in grup).
CATS = [
    ("POLITIE", "Poliție", G_INST, "police", True),
    ("SPITAL", "Spital", G_INST, "hospital", True),
    ("POMPIERI", "Pompieri", G_INST, "fire", True),
    ("PRIMARIE", "Primărie", G_INST, "city_hall", True),
    ("TRIBUNAL", "Tribunal", G_INST, "court", True),
    ("INCHISOARE", "Închisoare", G_INST, "prison", True),
    ("AMBASADA", "Ambasadă", G_INST, "embassy", True),
    ("ARMATA", "Armată", G_INST, "army", True),
    ("BANCA", "Bancă", G_SERV, "bank", True),
    ("ATM", "ATM", G_SERV, "atm", True),
    ("POSTA", "Poștă", G_SERV, "post", True),
    ("BENZINARIE", "Benzinărie", G_SERV, "fuel", True),
    ("INCARCARE_EV", "Încărcare EV", G_SERV, "ev_charge", True),
    ("SERVICE", "Service auto", G_SERV, "repair", True),
    ("SPALATORIE", "Spălătorie", G_SERV, "carwash", True),
    ("PARCARE", "Parcare", G_SERV, "parking", True),
    ("GARAJ", "Garaj", G_SERV, "garage", True),
    ("POUND", "Depozit / Pound", G_SERV, "pound", True),
    ("DEALERSHIP", "Dealership", G_SERV, "dealer", True),
    ("INCHIRIERI", "Închirieri", G_SERV, "rental", True),
    ("MAGAZIN", "Magazin", G_COM, "shop", True),
    ("SUPERMARKET", "Supermarket", G_COM, "supermarket", True),
    ("HAINE", "Haine", G_COM, "clothes", True),
    ("BIJUTERII", "Bijuterii", G_COM, "jewelry", True),
    ("ARMURIER", "Armurier", G_COM, "gunshop", True),
    ("ELECTRONICE", "Electronice", G_COM, "electronics", True),
    ("MOBILA", "Mobilă", G_COM, "furniture", True),
    ("FARMACIE", "Farmacie", G_COM, "pharmacy", True),
    ("FRIZER", "Frizer", G_COM, "barber", True),
    ("TATUAJE", "Tatuaje", G_COM, "tattoo", True),
    ("PIATA", "Piață", G_COM, "market", True),
    ("RESTAURANT", "Restaurant", G_FOOD, "restaurant", True),
    ("FASTFOOD", "Fast-food", G_FOOD, "fastfood", True),
    ("CAFENEA", "Cafenea", G_FOOD, "cafe", True),
    ("BAR", "Bar", G_FOOD, "bar", True),
    ("CLUB", "Club", G_FOOD, "club", True),
    ("PIZZERIE", "Pizzerie", G_FOOD, "pizza", True),
    ("TAXI", "Taxi", G_JOB, "taxi", True),
    ("MECANIC", "Mecanic", G_JOB, "mechanic", True),
    ("ELECTRICIAN", "Electrician", G_JOB, "electrician", True),
    ("GRADINAR", "Grădinar", G_JOB, "gardener", True),
    ("GUNOIER", "Gunoier", G_JOB, "garbage", True),
    ("CURIER", "Curier", G_JOB, "courier", True),
    ("PESCAR", "Pescar", G_JOB, "fisher", True),
    ("MINER", "Miner", G_JOB, "miner", True),
    ("TAIETOR", "Tăietor lemne", G_JOB, "lumberjack", True),
    ("FERMIER", "Fermier", G_JOB, "farmer", True),
    ("SOFER_TIR", "Șofer TIR", G_JOB, "trucker", True),
    ("CONSTRUCTII", "Construcții", G_JOB, "construction", True),
    ("DOCURI", "Port / Docuri", G_JOB, "docks", True),
    ("INSTRUCTOR", "Instructor auto/zbor", G_JOB, "instructor", True),
    ("STIRI", "CNN / Știri", G_JOB, "news", True),
    ("AEROPORT", "Aeroport", G_TRANS, "airport", True),
    ("HELIPORT", "Heliport", G_TRANS, "heliport", True),
    ("GARA", "Gară", G_TRANS, "train", True),
    ("AUTOBUZ", "Stație autobuz", G_TRANS, "bus", True),
    ("FERIBOT", "Port / Feribot", G_TRANS, "ferry", True),
    ("METROU", "Metrou", G_TRANS, "metro", True),
    ("PARC", "Parc", G_REC, "park", True),
    ("PLAJA", "Plajă", G_REC, "beach", True),
    ("STADION", "Stadion", G_REC, "stadium", True),
    ("FITNESS", "Sală fitness", G_REC, "gym", True),
    ("CINEMA", "Cinema", G_REC, "cinema", True),
    ("CAZINO", "Cazino", G_REC, "casino", True),
    ("HOTEL", "Hotel", G_REC, "hotel", True),
    ("BISERICA", "Biserică", G_REC, "church", True),
    ("SCOALA", "Școală / Universitate", G_REC, "school", True),
    ("MUZEU", "Muzeu", G_REC, "museum", True),
    ("CASA", "Casă", G_HOME, "home", True),
    ("APARTAMENT", "Apartament", G_HOME, "apartment", True),
    ("VILA", "Vilă", G_HOME, "villa", True),
    ("MOTEL", "Hotel / Motel", G_HOME, "motel", True),
    ("EVENIMENT", "Eveniment", G_EVT, "event", True),
    ("CURSA", "Cursă", G_EVT, "race", True),
    ("CONCERT", "Concert", G_EVT, "concert", True),
    ("SPAWN", "Spawn", G_EVT, "spawn", True),
    ("INFO", "Info", G_EVT, "info", True),
    ("PERICOL", "Pericol / Zonă roșie", G_EVT, "danger", True),
    # ascunsa implicit: adminul o activeaza din EDITOR HARTA daca vrea sa apara pe harta
    ("ILEGAL", "Ilegal", G_EVT, "illegal", False),
]

# Categoriile vechi din gps.yml: mutate in grupurile noi DOAR daca grupul/culoarea sunt inca cele implicite vechi.
# (ID, grup_vechi, grup_nou, culoare_veche)
REMAP = [
    ("MALL", "COMERCIALE", G_COM, "#F5A524"),
    ("MOMEALA", "COMERCIALE", G_JOB, "#35C6E0"),
    ("PRIMARIE_1", "INSTITUȚII", G_INST, "#E8F1FF"),
    ("PRIMARIE_2", "INSTITUȚII", G_INST, "#E8F1FF"),
    ("PRIMARIE_3", "INSTITUȚII", G_INST, "#E8F1FF"),
    ("PRIMARIE_4", "INSTITUȚII", G_INST, "#E8F1FF"),
    ("POLITIE", "INSTITUȚII", G_INST, "#4DA3FF"),
    ("POMPIERI", "INSTITUȚII", G_INST, "#F0584C"),
    ("TUNING", "COMERCIALE", G_SERV, "#B7C4D6"),
    ("VAMA_A", "INSTITUȚII", G_INST, "#F5A524"),
    ("VAMA_B", "INSTITUȚII", G_INST, "#F5A524"),
    ("VAMA_C", "INSTITUȚII", G_INST, "#F5A524"),
    ("PESCUIT", "SPECIALE", G_REC, "#35C6E0"),
    ("SPITAL", "INSTITUȚII", G_INST, "#F0584C"),
    ("BANCA", "COMERCIALE", G_SERV, "#62D98F"),
    ("ATM", "PUBLICE", G_SERV, "#62D98F"),
    ("BENZINARIE", "PUBLICE", G_SERV, "#62D98F"),
    ("SERVICE", "COMERCIALE", G_SERV, "#E9A23B"),
    ("MAGAZIN", "COMERCIALE", G_COM, "#C792FF"),
    ("GARAJ", "PUBLICE", G_SERV, "#4DA3FF"),
    ("DEALERSHIP", "COMERCIALE", G_SERV, "#4DA3FF"),
    ("JOBURI", "JOBURI", G_JOB, "#F5A524"),
    ("RESTAURANT", "COMERCIALE", G_FOOD, "#C792FF"),
    ("RECREERE", "PUBLICE", G_REC, "#62D98F"),
    ("EVENIMENTE", "SPECIALE", G_EVT, "#FFC53D"),
    ("INCHISOARE", "INSTITUȚII", G_INST, "#8A97A8"),
]


# ------------------------------------------------------------------ culori

def hex2rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4))


def rgb2hex(r, g, b):
    return "#%02X%02X%02X" % (round(r * 255), round(g * 255), round(b * 255))


def shade(base, i, n):
    """Nuanta i din n in jurul culorii grupului (luminozitate + o mica rotire de nuanta)."""
    r, g, b = hex2rgb(base)
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if n <= 1:
        return base
    t = i / (n - 1) - 0.5
    l2 = max(0.32, min(0.74, l + t * 0.22))
    h2 = (h + t * 0.05) % 1.0
    return rgb2hex(*colorsys.hls_to_rgb(h2, l2, s))


GROUP_COLOR = dict(GROUPS)


def icon_colors():
    by = {}
    for (id_, _, grp, _) in ICONS:
        by.setdefault(grp, []).append(id_)
    out = {}
    for grp, ids in by.items():
        for i, id_ in enumerate(ids):
            out[id_] = shade(GROUP_COLOR[grp], i, len(ids))
    return out


def cat_colors():
    by = {}
    for c in CATS:
        by.setdefault(c[2], []).append(c[0])
    out = {}
    for grp, ids in by.items():
        for i, id_ in enumerate(ids):
            out[id_] = shade(GROUP_COLOR[grp], i, len(ids))
    return out


# ------------------------------------------------------------------ verificari (aceeasi triangulare ca in joc)

def area(xs, zs):
    a = 0.0
    n = len(xs)
    for i in range(n):
        j = (i + 1) % n
        a += xs[i] * zs[j] - xs[j] * zs[i]
    return a / 2.0


def in_tri(ax, az, bx, bz, cx, cz, px, pz):
    d1 = (px - bx) * (az - bz) - (ax - bx) * (pz - bz)
    d2 = (px - cx) * (bz - cz) - (bx - cx) * (pz - cz)
    d3 = (px - ax) * (cz - az) - (cx - ax) * (pz - az)
    neg = d1 < 0 or d2 < 0 or d3 < 0
    pos = d1 > 0 or d2 > 0 or d3 > 0
    return not (neg and pos)


def triangulate(xs, zs):
    n = len(xs)
    if n < 3:
        return []
    ccw = area(xs, zs) > 0
    idx = [i if ccw else n - 1 - i for i in range(n)]
    out = []
    left = n
    guard = 0
    v = 0
    while left > 2 and guard < n * n + 8:
        guard += 1
        a = idx[(v + left - 1) % left]
        b = idx[v % left]
        c = idx[(v + 1) % left]
        cross = (xs[b] - xs[a]) * (zs[c] - zs[a]) - (zs[b] - zs[a]) * (xs[c] - xs[a])
        ear = cross > 1e-6
        if ear:
            for k in range(left):
                p = idx[k]
                if p in (a, b, c):
                    continue
                if in_tri(xs[a], zs[a], xs[b], zs[b], xs[c], zs[c], xs[p], zs[p]):
                    ear = False
                    break
        if ear:
            out.append((a, b, c))
            del idx[v % left]
            left -= 1
            v = v % max(1, left)
            guard = 0
        else:
            v = (v + 1) % left
    return out


def check():
    ids = set()
    bad = []
    for (id_, name, grp, shapes) in ICONS:
        if id_ in ids:
            bad.append("dublura: " + id_)
        ids.add(id_)
        for s in shapes:
            if s["t"] != "poly":
                continue
            xs = s["p"][0::2]
            zs = s["p"][1::2]
            tris = triangulate(xs, zs)
            ta = sum(abs(area([xs[a], xs[b], xs[c]], [zs[a], zs[b], zs[c]])) for a, b, c in tris)
            pa = abs(area(xs, zs))
            if pa > 1e-4 and abs(ta - pa) / pa > 0.02:
                bad.append("triangulare incompleta: %s (%.3f / %.3f)" % (id_, ta, pa))
    for c in CATS:
        if c[3] not in ids:
            bad.append("categoria %s foloseste iconita lipsa %s" % (c[0], c[3]))
    return bad


# ------------------------------------------------------------------ iesiri

def jstr(s):
    return json.dumps(s, ensure_ascii=False)


def gen_java():
    colors = icon_colors()
    lines = []
    lines.append("package ro.solarstudios.flowcity.gps;")
    lines.append("")
    lines.append("/**")
    lines.append(" * Biblioteca de iconite GPS FlowCity (GENERAT de tools/gps_icons.py — nu edita de mana).")
    lines.append(" * Forme normalizate -1..1, aceleasi primitive ca GpsIcons.custom: poly, line, circle, ring, rect; dark = decupaj.")
    lines.append(" * " + str(len(ICONS)) + " iconite in " + str(len(GROUPS)) + " grupuri, desenate original pentru FlowCity.")
    lines.append(" */")
    lines.append("final class GpsIconLib {")
    lines.append("    private GpsIconLib() {}")
    lines.append("")
    lines.append("    /** Grupurile, in ordinea afisarii: {nume, culoare}. */")
    lines.append("    static final String[][] GROUPS = {")
    for g, c in GROUPS:
        lines.append("        {%s, %s}," % (jstr(g), jstr(c)))
    lines.append("    };")
    lines.append("")
    lines.append("    /** {id, nume, grup, culoare implicita}. */")
    lines.append("    static final String[][] META = {")
    for (id_, name, grp, _) in ICONS:
        lines.append("        {%s, %s, %s, %s}," % (jstr(id_), jstr(name), jstr(grp), jstr(colors[id_])))
    lines.append("    };")
    lines.append("")
    lines.append("    /** Formele fiecarei iconite (JSON, acelasi format ca icons.json de pe server), in ordinea din META. */")
    lines.append("    static final String[] SHAPES = {")
    for (id_, name, grp, shapes) in ICONS:
        lines.append("        " + jstr(json.dumps(shapes, separators=(",", ":"))) + ",")
    lines.append("    };")
    lines.append("}")
    return "\n".join(lines) + "\n"


def gen_plugin():
    cc = cat_colors()
    lines = []
    lines.append("package ro.solarstudios.flowcity.bridge.gps;")
    lines.append("")
    lines.append("/**")
    lines.append(" * Catalogul implicit de categorii GPS (GENERAT de tools/gps_icons.py — nu edita de mana).")
    lines.append(" * Se aplica o singura data pe server (marker .spec-cats-v2), fara sa stearga sau sa mute locatii.")
    lines.append(" */")
    lines.append("final class GpsCatalog {")
    lines.append("    private GpsCatalog() {}")
    lines.append("")
    lines.append("    /** Grupurile noi, in ordinea afisarii. */")
    lines.append("    static final String[] GROUPS = {" + ", ".join(jstr(g) for g, _ in GROUPS if g != G_PERS) + "};")
    lines.append("")
    lines.append("    /** {ID, nume, grup, iconita, culoare, activa(true/false)}. */")
    lines.append("    static final String[][] CATS = {")
    for (cid, name, grp, icon, en) in CATS:
        lines.append("        {%s, %s, %s, %s, %s, %s}," % (jstr(cid), jstr(name), jstr(grp), jstr(icon), jstr(cc[cid]), jstr("true" if en else "false")))
    lines.append("    };")
    lines.append("")
    lines.append("    /** Categoriile vechi: {ID, grup vechi, grup nou, culoare veche} (se muta doar daca nu au fost schimbate de admin). */")
    lines.append("    static final String[][] REMAP = {")
    for (cid, og, ng, oc) in REMAP:
        lines.append("        {%s, %s, %s, %s}," % (jstr(cid), jstr(og), jstr(ng), jstr(oc)))
    lines.append("    };")
    lines.append("}")
    return "\n".join(lines) + "\n"


def svg_shape(s, u, cx, cy, col, cut):
    c = cut if s.get("dark") else col
    p = s["p"]
    t = s["t"]
    if t == "poly":
        pts = " ".join("%.2f,%.2f" % (cx + p[i] * u, cy + p[i + 1] * u) for i in range(0, len(p) - 1, 2))
        return '<polygon points="%s" fill="%s"/>' % (pts, c)
    if t == "line":
        w = max(1.0, s["w"] * u)
        return '<line x1="%.2f" y1="%.2f" x2="%.2f" y2="%.2f" stroke="%s" stroke-width="%.2f" stroke-linecap="butt"/>' % (
            cx + p[0] * u, cy + p[1] * u, cx + p[2] * u, cy + p[3] * u, c, w)
    if t == "circle":
        return '<circle cx="%.2f" cy="%.2f" r="%.2f" fill="%s"/>' % (cx + p[0] * u, cy + p[1] * u, max(0.5, s["r"] * u), c)
    if t == "ring":
        r0 = max(0.0, (s["r"] - s["w"] / 2) * u)
        r1 = (s["r"] + s["w"] / 2) * u
        return '<circle cx="%.2f" cy="%.2f" r="%.2f" fill="none" stroke="%s" stroke-width="%.2f"/>' % (
            cx + p[0] * u, cy + p[1] * u, (r0 + r1) / 2, c, r1 - r0)
    if t == "rect":
        return '<rect x="%.2f" y="%.2f" width="%.2f" height="%.2f" fill="%s"/>' % (cx + p[0] * u, cy + p[1] * u, p[2] * u, p[3] * u, c)
    return ""


def lum(hexc):
    r, g, b = hex2rgb(hexc)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def marker_svg(shapes, color, size):
    """Varianta de harta: disc in culoarea categoriei, contur fin inchis, glifa alba (decupaje = culoarea discului)."""
    r = size / 2 - 1.2
    cx = cy = size / 2
    u = r * 0.58
    out = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (size, size, size, size)]
    out.append('<circle cx="%.2f" cy="%.2f" r="%.2f" fill="#0B0D10" fill-opacity="0.9"/>' % (cx, cy, r + 1.0))
    out.append('<circle cx="%.2f" cy="%.2f" r="%.2f" fill="%s"/>' % (cx, cy, r, color))
    ink = "#14161A" if lum(color) > 0.6 else "#FFFFFF"
    for s in shapes:
        out.append(svg_shape(s, u, cx, cy, ink, color))
    out.append("</svg>")
    return "".join(out)


def list_svg(shapes, color, size, bg):
    """Varianta de lista: glifa in culoarea categoriei pe fundalul randului."""
    cx = cy = size / 2
    u = size * 0.42
    out = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (size, size, size, size)]
    for s in shapes:
        out.append(svg_shape(s, u, cx, cy, color, bg))
    out.append("</svg>")
    return "".join(out)


def gen_html():
    colors = icon_colors()
    groups = [g for g, _ in GROUPS]
    by = {g: [] for g in groups}
    for ic in ICONS:
        by[ic[2]].append(ic)
    parts = []
    parts.append("""<!DOCTYPE html><html lang="ro"><head><meta charset="utf-8"><title>FlowCity GPS — iconițe</title>
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
:root{--bg:#0B0D10;--panel:#111418;--edge:#22272F;--text:#E6E9EE;--muted:#8A93A2;--accent:#FF8A1F}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font:13px/1.4 Inter,Segoe UI,system-ui,sans-serif}
header{padding:20px 24px 12px;border-bottom:1px solid var(--edge);display:flex;gap:24px;align-items:baseline;flex-wrap:wrap}
h1{font-size:16px;letter-spacing:.08em;margin:0}h1 b{color:var(--accent)}
.meta{color:var(--muted)}
.ctl{margin-left:auto;display:flex;gap:6px}
.ctl button{background:var(--panel);color:var(--text);border:1px solid var(--edge);padding:5px 10px;font:inherit;cursor:pointer}
.ctl button.on{border-color:var(--accent);color:var(--accent)}
main{padding:8px 24px 40px}
section{margin-top:18px}
h2{font-size:11px;letter-spacing:.14em;margin:0 0 8px;display:flex;align-items:center;gap:8px;color:var(--muted)}
h2 i{display:inline-block;width:10px;height:10px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(128px,1fr));gap:1px;background:var(--edge);border:1px solid var(--edge)}
.cell{padding:10px 8px 8px;display:flex;flex-direction:column;align-items:center;gap:6px}
.map-dark .cell{background:#2A3A2E}.map-light .cell{background:#C9D3C2}
.row{display:flex;align-items:center;gap:5px;width:100%;background:#0F1216;height:20px;padding-right:6px;border-left:2px solid}
.row span{font-size:10px;letter-spacing:.04em;text-transform:uppercase;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.sizes{display:flex;align-items:center;gap:6px}
.id{font:10px ui-monospace,monospace;color:var(--muted)}
.map-light .id{color:#3A4350}
</style></head><body class="map-dark">
<header><h1>FLOWCITY <b>GPS</b> · ICONIȚE</h1><div class="meta">""" + str(len(ICONS)) + " iconițe · " + str(len(GROUPS)) + """ grupuri · forme vectoriale originale, aceleași primitive ca în joc</div>
<div class="ctl"><button id="bd" class="on">Hartă închisă</button><button id="bl">Hartă deschisă</button></div></header><main>""")
    for g in groups:
        parts.append('<section><h2><i style="background:%s"></i>%s · %d</h2><div class="grid">' % (GROUP_COLOR[g], g, len(by[g])))
        for (id_, name, grp, shapes) in by[g]:
            col = colors[id_]
            parts.append('<div class="cell"><div class="sizes">%s%s%s</div><div class="row" style="border-color:%s">%s<span>%s</span></div><div class="id">%s</div></div>' % (
                marker_svg(shapes, col, 16), marker_svg(shapes, col, 24), marker_svg(shapes, col, 40), col, list_svg(shapes, col, 16, "#0F1216"), name, id_))
        parts.append("</div></section>")
    parts.append("""</main><script>
const b=document.body,d=document.getElementById('bd'),l=document.getElementById('bl');
d.onclick=()=>{b.className='map-dark';d.classList.add('on');l.classList.remove('on')};
l.onclick=()=>{b.className='map-light';l.classList.add('on');d.classList.remove('on')};
</script></body></html>""")
    return "".join(parts)


def main():
    bad = check()
    if bad:
        print("\n".join(bad))
        sys.exit(1)
    java = os.path.join(ROOT, "mod116/src/main/java/ro/solarstudios/flowcity/gps/GpsIconLib.java")
    with open(java, "w", encoding="utf-8") as f:
        f.write(gen_java())
    plug = os.path.join(ROOT, "plugin/src/main/java/ro/solarstudios/flowcity/bridge/gps/GpsCatalog.java")
    with open(plug, "w", encoding="utf-8") as f:
        f.write(gen_plugin())
    html = gen_html()
    with open(os.path.join(ROOT, "tools/gps-icons-preview.html"), "w", encoding="utf-8") as f:
        f.write(html)
    for extra in sys.argv[1:]:
        with open(extra, "w", encoding="utf-8") as f:
            f.write(html)
    print("%d iconite, %d grupuri, %d categorii implicite" % (len(ICONS), len(GROUPS), len(CATS)))


if __name__ == "__main__":
    main()
