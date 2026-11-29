#!/usr/bin/env python3
"""Texturi originale (pixel-art generat procedural) pentru sistemul de porti FlowCity.
Rulare: python3 tools/gen_gate_textures.py <resources/assets/flowcitycore>"""
import os, sys
from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
T = (0, 0, 0, 0)
K = (20, 22, 28, 255)


def img(w=16, h=16, c=T):
    return Image.new("RGBA", (w, h), c)


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < im.width and 0 <= y < im.height:
                im.putpixel((x, y), c)


def save(im, *p):
    path = os.path.join(ROOT, *p)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


# ---------- texturi pentru poarta desenata pe client (16x16, repetabile)
def panel(base, dark, light, kind):
    im = img(16, 16, base)
    rect(im, 0, 0, 15, 0, light)
    rect(im, 0, 15, 15, 15, dark)
    if kind == "casa":      # sipci verticale
        for x in range(0, 16, 4):
            rect(im, x, 1, x, 14, dark)
            rect(im, x + 1, 1, x + 1, 14, light)
    elif kind == "culisanta":   # grila orizontala
        for y in range(3, 16, 4):
            rect(im, 0, y, 15, y, dark)
    elif kind == "batanta":     # lemn cu diagonala
        for i in range(16):
            im.putpixel((i, i), dark)
            im.putpixel((i, 15 - i), dark)
    elif kind == "bariera":     # dungi alb-rosu
        for x in range(16):
            c = (225, 50, 50, 255) if (x // 4) % 2 == 0 else (240, 240, 240, 255)
            rect(im, x, 0, x, 15, c)
        rect(im, 0, 0, 15, 0, K)
        rect(im, 0, 15, 15, 15, K)
    elif kind == "industriala":  # tabla ondulata
        for y in range(16):
            c = dark if y % 3 == 0 else (light if y % 3 == 1 else base)
            rect(im, 0, y, 15, y, c)
    elif kind == "securizata":   # plasa de otel + nituri
        for i in range(0, 16, 4):
            rect(im, i, 0, i, 15, dark)
            rect(im, 0, i, 15, i, dark)
        for x in (2, 10):
            for y in (2, 10):
                im.putpixel((x, y), light)
    elif kind == "factiune":     # vopsea cu banda
        rect(im, 0, 6, 15, 9, (255, 255, 255, 255))
        rect(im, 0, 5, 15, 5, dark)
        rect(im, 0, 10, 15, 10, dark)
    return im


TYPES = {
    "casa": ((92, 70, 52, 255), (58, 42, 30, 255), (128, 98, 72, 255)),
    "culisanta": ((70, 78, 92, 255), (40, 46, 58, 255), (112, 122, 140, 255)),
    "batanta": ((120, 86, 52, 255), (74, 52, 30, 255), (156, 118, 76, 255)),
    "bariera": ((240, 240, 240, 255), K, K),
    "industriala": ((120, 128, 138, 255), (74, 80, 90, 255), (170, 178, 190, 255)),
    "securizata": ((52, 58, 68, 255), (26, 30, 38, 255), (150, 160, 176, 255)),
    "factiune": ((60, 64, 74, 255), (30, 32, 40, 255), (110, 116, 130, 255)),
}
for k, (b, d, l) in TYPES.items():
    save(panel(b, d, l, k), "textures", "gate", "gate_%s.png" % k)
save(img(16, 16, (255, 255, 255, 255)), "textures", "gate", "gate_white.png")
post = img(16, 16, (96, 102, 114, 255))
rect(post, 0, 0, 0, 15, (140, 148, 162, 255))
rect(post, 15, 0, 15, 15, (56, 60, 70, 255))
for y in range(2, 16, 5):
    rect(post, 2, y, 13, y, (70, 76, 88, 255))
save(post, "textures", "gate", "gate_post.png")

# ---------- blocuri
inv = img(16, 16, (90, 140, 200, 90))   # poarta_bloc: marcaj in inventar/creativ
rect(inv, 0, 0, 15, 0, (200, 220, 255, 220)); rect(inv, 0, 15, 15, 15, (200, 220, 255, 220))
rect(inv, 0, 0, 0, 15, (200, 220, 255, 220)); rect(inv, 15, 0, 15, 15, (200, 220, 255, 220))
for i in range(16):
    inv.putpixel((i, i), (200, 220, 255, 200)); inv.putpixel((i, 15 - i), (200, 220, 255, 200))
save(inv, "textures", "block", "poarta_bloc.png")

pan = img(16, 16, (44, 50, 62, 255))
rect(pan, 0, 0, 15, 0, (92, 100, 118, 255)); rect(pan, 0, 15, 15, 15, (22, 26, 34, 255))
rect(pan, 3, 2, 12, 6, (20, 36, 28, 255))      # ecran
rect(pan, 4, 3, 11, 5, (53, 208, 127, 255))
rect(pan, 3, 8, 7, 12, (24, 28, 36, 255))      # cititor card
rect(pan, 4, 9, 6, 11, (220, 70, 70, 255))
rect(pan, 9, 8, 12, 12, (24, 28, 36, 255))     # interfon
for x in (10, 11):
    for y in (9, 11):
        pan.putpixel((x, y), (180, 188, 200, 255))
save(pan, "textures", "block", "poarta_panou.png")

# ---------- iteme 16x16
def remote(body, accent, label):
    im = img()
    rect(im, 4, 1, 11, 14, K)
    rect(im, 5, 2, 10, 13, body)
    rect(im, 5, 2, 10, 2, tuple(min(255, v + 40) for v in body[:3]) + (255,))
    rect(im, 6, 3, 9, 4, (30, 34, 44, 255))          # LED/ecran
    im.putpixel((7, 3), accent); im.putpixel((8, 3), accent)
    rect(im, 6, 6, 9, 8, accent)                      # buton mare
    rect(im, 6, 6, 9, 6, tuple(min(255, v + 50) for v in accent[:3]) + (255,))
    rect(im, 6, 10, 7, 11, (200, 205, 215, 255)); rect(im, 8, 10, 9, 11, (150, 156, 170, 255))
    for i, c in enumerate(label):
        if c == "1":
            im.putpixel((6 + i, 12), (255, 255, 255, 255))
    rect(im, 7, 0, 8, 0, K)                           # antena
    return im


R = {
    "telecomanda_casa": ((70, 150, 220, 255), (240, 190, 60, 255), "1000"),
    "telecomanda_garaj": ((90, 96, 108, 255), (60, 190, 110, 255), "0100"),
    "telecomanda_industriala": ((210, 130, 40, 255), (230, 60, 60, 255), "0010"),
    "telecomanda_bariera": ((200, 60, 60, 255), (250, 250, 250, 255), "0001"),
    "telecomanda_comerciala": ((60, 170, 140, 255), (255, 255, 255, 255), "1100"),
    "telecomanda_universala": ((40, 40, 52, 255), (170, 100, 230, 255), "1111"),
}
for n, (b, a, l) in R.items():
    save(remote(b, a, l), "textures", "item", n + ".png")

card = img()
rect(card, 1, 3, 14, 12, K); rect(card, 2, 4, 13, 11, (232, 236, 244, 255))
rect(card, 2, 4, 13, 5, (60, 110, 190, 255))
rect(card, 3, 7, 6, 9, (214, 170, 60, 255)); rect(card, 3, 7, 6, 7, (240, 210, 110, 255))
rect(card, 8, 8, 12, 8, (150, 156, 170, 255)); rect(card, 8, 10, 11, 10, (150, 156, 170, 255))
save(card, "textures", "item", "card_acces.png")

tool = img()
rect(tool, 2, 2, 13, 13, K); rect(tool, 3, 3, 12, 12, (232, 168, 40, 255))
rect(tool, 3, 3, 12, 3, (252, 214, 110, 255))
for i in range(4, 12):
    tool.putpixel(i, 11 - (i - 4)) if False else None
rect(tool, 5, 5, 10, 5, K); rect(tool, 5, 7, 10, 7, K); rect(tool, 5, 9, 10, 9, K)
rect(tool, 5, 5, 5, 10, K); rect(tool, 10, 5, 10, 10, K)
save(tool, "textures", "item", "panou_poarta.png")
