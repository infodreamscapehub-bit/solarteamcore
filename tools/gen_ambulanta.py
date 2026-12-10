#!/usr/bin/env python3
"""Genereaza modelul ORIGINAL "Ambulanta SMURD" (furgon sanitar, cuburi procedurale + textura de paleta + text SMURD).
Fara asset-uri din alte moduri, fara sigle de marca (grila e generica). Referinta: plansa cu 6 vederi trimisa de proprietar.
Rulare: python3 tools/gen_ambulanta.py   (scrie in addon-vehicles/src/main/resources/assets/flowcityvehicles/...)"""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "addon-vehicles", "src", "main", "resources", "assets", "flowcityvehicles")
MODELS = os.path.join(ROOT, "models", "vehicle", "ambulanta")
TEX = os.path.join(ROOT, "textures", "vehicle")
os.makedirs(MODELS, exist_ok=True); os.makedirs(TEX, exist_ok=True)

NAMES = "body low black glass grey red blue lamp redhot bluehot amber dark plate stripe coal silver".split()
PAL = ["#f1f4f8", "#c9ced6", "#0c0e12", "#0f151e", "#9aa3ad", "#d62020", "#2a6bff", "#ffe9a0",
       "#ff2a2a", "#1f4fd8", "#e8c040", "#2b2f38", "#f2f2f2", "#d62020", "#0a0a0a", "#c8ccd2"]
C = {n: i for i, n in enumerate(NAMES)}


def rgb(h):
    return tuple(int(h[k:k + 2], 16) for k in (1, 3, 5)) + (255,)


img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
for i, col in enumerate(PAL):
    x, y = (i % 4) * 4, (i // 4) * 4
    for dx in range(4):
        for dy in range(4):
            img.putpixel((x + dx, y + dy), rgb(col))

G = {  # font 5x7
    "S": [".1111", "1....", "1....", ".111.", "....1", "....1", "1111."],
    "M": ["1...1", "11.11", "1.1.1", "1...1", "1...1", "1...1", "1...1"],
    "U": ["1...1", "1...1", "1...1", "1...1", "1...1", "1...1", ".111."],
    "R": ["1111.", "1...1", "1...1", "1111.", "1.1..", "1..1.", "1...1"],
    "D": ["1111.", "1...1", "1...1", "1...1", "1...1", "1...1", "1111."]}
WORD = "SMURD"
TXT_W, TXT_H, TXT_Y = 29, 9, 40
for y in range(TXT_H):
    for x in range(TXT_W):
        img.putpixel((x, TXT_Y + y), rgb(PAL[0]))
cx = 1
for ch in WORD:
    rows = G[ch]
    for r, row in enumerate(rows):
        for c, v in enumerate(row):
            if v == "1": img.putpixel((cx + c, TXT_Y + 1 + r), rgb("#d62020"))
    cx += len(rows[0]) + 1
# stema: cruce alba pe patrat rosu cu contur
SH = ["rrrrrrrrrr", "rrrwwwwrrr", "rrrwwwwrrr", "rwwwwwwwwr", "rwwwwwwwwr", "rrrwwwwrrr", "rrrwwwwrrr", "rrrrrrrrrr", "rrrrrrrrrr", "rrrrrrrrrr"]
SX, SY = 34, 40
for r, row in enumerate(SH):
    for c, v in enumerate(row):
        img.putpixel((SX + c, SY + r), rgb("#d62020" if v == "r" else "#f8f8f8"))
img.save(os.path.join(TEX, "ambulanta.png"))

TEXT_E = [0.0, TXT_Y, float(TXT_W), TXT_Y + TXT_H]
TEXT_W = [float(TXT_W), TXT_Y, 0.0, TXT_Y + TXT_H]
CREST = [SX, SY, SX + 10, SY + 10]


def cell(name):
    i = C[name]; x, y = (i % 4) * 4 + 1, (i // 4) * 4 + 1
    return [x, y, x + 2, y + 2]


def cube(a, b, col, faces=None, rot=None, uv=None):
    f = {}
    for side in (faces or ["north", "south", "east", "west", "up", "down"]):
        f[side] = {"uv": cell(col), "texture": "#0"}
    for side, u in (uv or {}).items():
        f[side] = {"uv": u, "texture": "#0"}
    e = {"from": a, "to": b, "faces": f}
    if rot: e["rotation"] = rot
    return e


def save(name, els):
    json.dump({"textures": {"0": "flowcityvehicles:vehicle/ambulanta", "particle": "flowcityvehicles:vehicle/ambulanta"},
               "texture_size": [64, 64], "elements": els}, open(os.path.join(MODELS, name + ".json"), "w"), indent=1)


# Spatiu model: centru X=8, Z=8; fata = +Z; latime 20 (x -2..18), lungime 56 (z -20..36), sol ~ y=3 pentru caroserie.
X0, X1 = -2.0, 18.0
E = []
E += [cube([X0, 3, -18], [X1, 14, 34], "low")]                                   # caroserie jos
E += [cube([X0 + 0.2, 14, -18], [X1 - 0.2, 28, 22], "body")]                     # cutie inalta (cabina + zona marfa)
E += [cube([X0 + 0.2, 14, 22], [X1 - 0.2, 19, 34], "body")]                      # capota
E += [cube([X0 + 0.2, 19, 22], [X1 - 0.2, 23, 28], "body")]                      # bord / sub parbriz
E += [cube([0, 19, 26.4], [16, 28, 27.4], "glass", ["north", "south", "up"], {"axis": "x", "angle": -30, "origin": [8, 19, 27]})]   # parbriz
# geamuri laterale (cabina + 2 la marfa), ambele parti
for (z0, z1) in [(13.0, 21.5), (1.0, 9.5), (-11.0, -1.5)]:
    E += [cube([X0 - 0.05, 20, z0], [X0 + 0.2, 26, z1], "glass", ["west"]), cube([X1 - 0.2, 20, z0], [X1 + 0.05, 26, z1], "glass", ["east"])]
# dunga rosie pe ambele parti
E += [cube([X0 - 0.06, 14.4, -18], [X0 + 0.1, 15.4, 22], "stripe", ["west"]), cube([X1 - 0.1, 14.4, -18], [X1 + 0.06, 15.4, 22], "stripe", ["east"])]
# text SMURD pe usi (stanga = east, dreapta = west, ca la Logan PD) + stema
E += [cube([X0 - 0.07, 16, -5], [X0 + 0.1, 20, 8], "body", ["west"], uv={"west": TEXT_W})]
E += [cube([X1 - 0.1, 16, -5], [X1 + 0.07, 20, 8], "body", ["east"], uv={"east": TEXT_E})]
E += [cube([X0 - 0.07, 16, 12], [X0 + 0.1, 21, 17], "body", ["west"], uv={"west": CREST})]
E += [cube([X1 - 0.1, 16, 12], [X1 + 0.07, 21, 17], "body", ["east"], uv={"east": CREST})]
E += [cube([3, 19.0, 24.5], [13, 19.06, 32.5], "body", ["up"], uv={"up": [0.0, TXT_Y, float(TXT_W), TXT_Y + TXT_H]})]   # SMURD pe capota
E += [cube([3, 15, -18.08], [13, 20, -18], "body", ["north"], uv={"north": [0.0, TXT_Y, float(TXT_W), TXT_Y + TXT_H]})]   # SMURD pe usile din spate
# bare
E += [cube([X0 - 0.6, 3, 34], [X1 + 0.6, 8, 36], "dark"), cube([X0 - 0.6, 3, -20], [X1 + 0.6, 8, -18], "dark")]
# grila generica + faruri
E += [cube([3, 8, 36], [13, 12.5, 36.2], "coal", ["south"])]
E += [cube([-1.2, 9, 34], [3, 12.4, 34.3], "lamp", ["south"]), cube([13, 9, 34], [17.2, 12.4, 34.3], "lamp", ["south"])]
E += [cube([3.5, 8.4, 36.1], [5, 9.6, 36.3], "bluehot", ["south"]), cube([11, 8.4, 36.1], [12.5, 9.6, 36.3], "bluehot", ["south"])]
# spate: stopuri verticale, geamuri usi, numar
E += [cube([X0 + 0.1, 12, -18.3], [X0 + 2.2, 23, -18], "redhot", ["north"]), cube([X1 - 2.2, 12, -18.3], [X1 - 0.1, 23, -18], "redhot", ["north"])]
E += [cube([2, 21, -18.1], [7.6, 27, -18], "glass", ["north"]), cube([8.4, 21, -18.1], [14, 27, -18], "glass", ["north"])]
E += [cube([5.5, 5, -20.1], [10.5, 7, -20], "plate", ["north"])]
E += [cube([5.5, 5, 36.0], [10.5, 7, 36.1], "plate", ["south"])]
# oglinzi
E += [cube([X0 - 2.2, 19, 19.5], [X0 - 0.2, 23, 21.2], "dark"), cube([X1 + 0.2, 19, 19.5], [X1 + 2.2, 23, 21.2], "dark")]
# bara girofar fata + portbagaj de plafon
E += [cube([2, 28, 14], [14, 29, 19], "coal")]
for z in (-14, -8, -2, 4, 10):
    E += [cube([1, 28, z], [15, 28.8, z + 0.8], "coal")]
E += [cube([1, 28, -14], [1.8, 28.8, 10.8], "coal"), cube([14.2, 28, -14], [15, 28.8, 10.8], "coal")]
save("body", E)

# lentile girofar (A = stanga aprins / dreapta stins, B = invers) + lumini albastre in grila, emisive la randare
L_A = [cube([2.2, 29, 14.2], [8, 30, 18.8], "bluehot"), cube([8, 29, 14.2], [13.8, 30, 18.8], "body"),
       cube([3.5, 8.4, 36.2], [5, 9.6, 36.4], "blue", ["south"])]
L_B = [cube([2.2, 29, 14.2], [8, 30, 18.8], "body"), cube([8, 29, 14.2], [13.8, 30, 18.8], "bluehot"),
       cube([11, 8.4, 36.2], [12.5, 9.6, 36.4], "blue", ["south"])]
save("lights_a", L_A)
save("lights_b", L_B)
save("headlights", [cube([-1.4, 8.9, 34.3], [3.2, 12.6, 34.5], "amber", ["south"]), cube([12.8, 8.9, 34.3], [17.4, 12.6, 34.5], "amber", ["south"])])
print("ok", len(E), "elemente")
