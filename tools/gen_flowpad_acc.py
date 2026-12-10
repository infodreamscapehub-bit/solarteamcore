#!/usr/bin/env python3
"""Genereaza accesoriile FlowPad (husa, stand, tastatura, stylus): modele din cuburi + texturi 16x16 originale + nume in lang.
Rulare: python3 tools/gen_flowpad_acc.py   (scrie in mod/src/main/resources/assets/flowcitycore/...)"""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "mod", "src", "main", "resources", "assets", "flowcitycore")
TEX = os.path.join(ROOT, "textures", "item")
MOD = os.path.join(ROOT, "models", "item")
LANG = os.path.join(ROOT, "lang")


def rgb(h):
    return tuple(int(h[k:k + 2], 16) for k in (1, 3, 5)) + (255,)


def tex(name, fn):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c: im.putpixel((x, y), rgb(c))
    im.save(os.path.join(TEX, name + ".png"))


VIOLET, VIOLET_D, NAVY = "#6d4bd1", "#3b2a7a", "#171b2c"
# --- husa: fata (buzunar cu rama), spate (cu inel), cant
tex("flowpad_case_a", lambda x, y: VIOLET if min(x, y, 15 - x, 15 - y) == 0 else (VIOLET_D if min(x, y, 15 - x, 15 - y) == 1 else ("#0c0e14" if 3 <= x <= 12 and 3 <= y <= 12 else NAVY)))
tex("flowpad_case_b", lambda x, y: (("#c9b8ff" if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 9 and (x - 7.5) ** 2 + (y - 7.5) ** 2 >= 3 else VIOLET) if min(x, y, 15 - x, 15 - y) > 0 else VIOLET_D))
tex("flowpad_case_e", lambda x, y: VIOLET_D if (x + y) % 5 else VIOLET)
# --- stand: metal periat
tex("flowpad_stand_a", lambda x, y: "#b9c0cc" if y % 4 else "#9aa3b2")
tex("flowpad_stand_e", lambda x, y: "#6f7787" if x % 5 else "#5a6170")
# --- tastatura: grila de taste
def kb(x, y):
    if x in (0, 15) or y in (0, 15): return "#1a1d26"
    if x % 3 == 0 or y % 3 == 0: return "#262a36"
    return "#dfe3ea" if (x * 3 + y) % 7 else "#c3c9d4"
tex("flowpad_kb_a", kb)
tex("flowpad_kb_e", lambda x, y: "#2b303d" if y % 3 else "#3a4050")
# --- stylus: alb cu banda violet
tex("flowpad_sty_a", lambda x, y: VIOLET if 5 <= x <= 7 else ("#f3f5f8" if y % 8 else "#dfe3ea"))
tex("flowpad_sty_e", lambda x, y: "#20232c")

ALL = ["#a", "#b", "#e"]


def face(t, uv=(0, 0, 16, 16)):
    return {"uv": list(uv), "texture": t}


def cube(a, b, up, down, side, rot=None):
    e = {"from": a, "to": b, "faces": {"up": face(up), "down": face(down), "north": face(side), "south": face(side), "east": face(side), "west": face(side)}}
    if rot: e["rotation"] = rot
    return e


def model(name, textures, els):
    json.dump({"parent": "minecraft:block/block", "textures": dict(textures, particle=list(textures.values())[0]),
               "elements": els}, open(os.path.join(MOD, name + ".json"), "w"), indent=1)


P = "flowcitycore:item/"
model("flowpad_case", {"a": P + "flowpad_case_a", "b": P + "flowpad_case_b", "e": P + "flowpad_case_e"},
      [cube([1.5, 6.4, 3], [14.5, 8.4, 13], "#a", "#b", "#e")])
model("flowpad_stand", {"a": P + "flowpad_stand_a", "e": P + "flowpad_stand_e"},
      [cube([3, 0, 4], [13, 1.2, 12], "#a", "#e", "#e"),
       cube([4, 1.0, 8.2], [12, 10, 9.4], "#a", "#e", "#e", {"axis": "x", "angle": -22.5, "origin": [8, 1, 8.8]}),
       cube([4, 1.2, 4.6], [12, 2.8, 5.8], "#a", "#e", "#e")])
model("flowpad_keyboard", {"a": P + "flowpad_kb_a", "e": P + "flowpad_kb_e"},
      [cube([1.5, 4, 4], [14.5, 5.6, 12], "#a", "#e", "#e"), cube([1.5, 5.6, 11], [14.5, 6.4, 12], "#e", "#e", "#e")])
model("flowpad_stylus", {"a": P + "flowpad_sty_a", "e": P + "flowpad_sty_e"},
      [cube([2, 6, 7.4], [13, 7.2, 8.6], "#a", "#a", "#a"), cube([13, 6.2, 7.7], [14.8, 7.0, 8.3], "#e", "#e", "#e"),
       cube([2.4, 5.9, 7.3], [4.0, 7.3, 8.7], "#e", "#e", "#e")])

NAMES = {"flowpad_case": ("Husă FlowPad", "FlowPad Case"), "flowpad_stand": ("Stand FlowPad", "FlowPad Stand"),
         "flowpad_keyboard": ("Tastatură FlowPad", "FlowPad Keyboard"), "flowpad_stylus": ("Stylus FlowPad", "FlowPad Stylus")}
for i, lang in enumerate(("ro_ro", "en_us")):
    f = os.path.join(LANG, lang + ".json")
    d = json.load(open(f, encoding="utf-8"))
    for k, v in NAMES.items(): d["item.flowcitycore." + k] = v[i]
    json.dump(d, open(f, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
print("ok")
