#!/usr/bin/env python3
"""Genereaza modelul ORIGINAL Logan PD (cuburi procedurale + textura de paleta + text POLITIA). Fara asset-uri din alte moduri.
Rulare: python3 tools/gen_loganpd.py   (scrie in addon-vehicles/src/main/resources/assets/flowcityvehicles/...)"""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "addon-vehicles", "src", "main", "resources", "assets", "flowcityvehicles")
MODELS = os.path.join(ROOT, "models", "vehicle", "loganpd")
TEX = os.path.join(ROOT, "textures", "vehicle")
os.makedirs(MODELS, exist_ok=True); os.makedirs(TEX, exist_ok=True)

# ---- textura 64x64: paleta 4x4 celule de 4x4 px (sus-stanga) + banda de text POLITIA la (0,40)
PAL = ["#f4f6f8", "#0b2a6b", "#16181c", "#1c2a3a", "#9aa3ad", "#d62020", "#2a6bff", "#ffe9a0",
       "#ff2a2a", "#1f4fd8", "#e8c040", "#3a3d44", "#ffffff", "#ff8a00", "#0a0a0a", "#c8ccd2"]
C = {n: i for i, n in enumerate("white navy black glass grey red blue lamp redhot bluehot amber dark plate orange coal silver".split())}
img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
for i, col in enumerate(PAL):
    x, y = (i % 4) * 4, (i // 4) * 4
    for dx in range(4):
        for dy in range(4):
            img.putpixel((x + dx, y + dy), tuple(int(col[k:k + 2], 16) for k in (1, 3, 5)) + (255,))
G = {  # font 5x7 pentru P O L I T A
    "P": ["1111.", "1...1", "1...1", "1111.", "1....", "1....", "1...."],
    "O": [".111.", "1...1", "1...1", "1...1", "1...1", "1...1", ".111."],
    "L": ["1....", "1....", "1....", "1....", "1....", "1....", "11111"],
    "I": ["11111", "..1..", "..1..", "..1..", "..1..", "..1..", "11111"],
    "T": ["11111", "..1..", "..1..", "..1..", "..1..", "..1..", "..1.."],
    "A": [".111.", "1...1", "1...1", "11111", "1...1", "1...1", "1...1"]}
for y in range(9):
    for x in range(46):
        img.putpixel((x, 40 + y), (11, 42, 107, 255))
word = "POLITIA"
for k, ch in enumerate(word):
    for r, row in enumerate(G[ch]):
        for c, v in enumerate(row):
            if v == "1": img.putpixel((2 + k * 6 + c, 41 + r), (255, 255, 255, 255))
img.save(os.path.join(TEX, "loganpd.png"))

def cell(name):
    i = C[name]; x, y = (i % 4) * 4 + 1, (i // 4) * 4 + 1
    return [x, y, x + 2, y + 2]

def cube(a, b, col, faces=None, rot=None, text=None):
    f = {}
    for side in (faces or ["north", "south", "east", "west", "up", "down"]):
        f[side] = {"uv": cell(col), "texture": "#0"}
    if text:  # panou de text pe east/west
        for side, uv in text.items():
            f[side] = {"uv": uv, "texture": "#0"}
    e = {"from": a, "to": b, "faces": f}
    if rot: e["rotation"] = rot
    return e

def save(name, els):
    json.dump({"textures": {"0": "flowcitycore:vehicle/loganpd", "particle": "flowcitycore:vehicle/loganpd"}, "texture_size": [64, 64], "elements": els},
              open(os.path.join(MODELS, name + ".json"), "w"), indent=1)

# Spatiu model: centru X=8, Z=8; fata = +Z; sol ~ y=0 (roti la y=3 prin properties)
E = []
E += [cube([-1, 2, -12], [17, 9, 28], "white")]                            # caroserie jos
E += [cube([0, 9, -5], [16, 16, 15], "white")]                             # habitaclu
E += [cube([-0.2, 10, -3.5], [16.2, 14.6, 13], "glass", ["north", "south", "east", "west"])]   # geamuri laterale
E += [cube([0.5, 9.2, 13.4], [15.5, 16, 14.4], "glass", ["north", "south", "up"], {"axis": "x", "angle": -22.5, "origin": [8, 9, 14]})]   # parbriz
E += [cube([0.5, 9.2, -5.9], [15.5, 16, -4.9], "glass", ["north", "south", "up"], {"axis": "x", "angle": 22.5, "origin": [8, 9, -5]})]    # luneta
E += [cube([-1.05, 3.4, -12], [-1, 5.6, 28], "navy", ["west"])]            # dunga albastra stanga
E += [cube([17, 3.4, -12], [17.05, 5.6, 28], "navy", ["east"])]
E += [cube([-1.06, 6, 0], [-1, 8.6, 16], "navy", ["west"], text={"west": [46.0, 40.0, 0.0, 49.0]})]   # POLITIA stanga (oglindit corect)
E += [cube([17, 6, 0], [17.06, 8.6, 16], "navy", ["east"], text={"east": [0.0, 40.0, 46.0, 49.0]})]   # POLITIA dreapta
E += [cube([-1.6, 2, 28], [17.6, 5.2, 29.6], "dark")]                       # bara fata
E += [cube([-1.6, 2, -13.6], [17.6, 5.2, -12], "dark")]                     # bara spate
E += [cube([2, 5.2, 28], [14, 7.4, 28.4], "coal", ["south"])]               # grila
E += [cube([-0.5, 7.4, 28], [3.5, 9, 28.3], "lamp", ["south"]), cube([12.5, 7.4, 28], [16.5, 9, 28.3], "lamp", ["south"])]   # faruri
E += [cube([-0.5, 7.4, -12.3], [3.5, 9, -12], "redhot", ["north"]), cube([12.5, 7.4, -12.3], [16.5, 9, -12], "redhot", ["north"])]   # stopuri
E += [cube([5, 5.4, -12.3], [11, 7.4, -12], "plate", ["north"])]            # numar spate
E += [cube([5, 5.4, 28], [11, 7.4, 28.3], "plate", ["south"])]              # numar fata
E += [cube([-2, 11.5, 11], [-1, 13, 13], "dark"), cube([16, 11.5, 11], [17, 13, 13], "dark")]   # oglinzi
E += [cube([1, 16, 1], [15, 16.6, 8], "coal")]                              # baza girofar
save("body", E)
# lentile girofar (emisive la randare): A = albastru stanga/rosu dreapta, B = invers
save("lights_a", [cube([1, 16.6, 1], [8, 17.6, 8], "bluehot"), cube([8, 16.6, 1], [15, 17.6, 8], "redhot")])
save("lights_b", [cube([1, 16.6, 1], [8, 17.6, 8], "redhot"), cube([8, 16.6, 1], [15, 17.6, 8], "bluehot")])
# far lumina alba spate (marsarier) - nefolosit inca; faze aprinse fata
save("headlights", [cube([-0.6, 7.3, 28.3], [3.6, 9.1, 28.5], "orange", ["south"]), cube([12.4, 7.3, 28.3], [16.6, 9.1, 28.5], "orange", ["south"])])
print("ok")
