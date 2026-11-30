#!/usr/bin/env python3
"""Textura incarcatorului EV (original, generata procedural): paleta 16x16 folosita de modelul block/incarcator_ev."""
from PIL import Image
import os
out = os.path.join(os.path.dirname(__file__), "..", "mod", "src", "main", "resources", "assets", "flowcitycore", "textures", "block")
os.makedirs(out, exist_ok=True)
im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
def fill(x0, y0, x1, y1, c):
    for x in range(x0, x1):
        for y in range(y0, y1):
            im.putpixel((x, y), c)
fill(0, 0, 8, 8, (236, 240, 244, 255))   # corp alb
fill(0, 0, 8, 1, (214, 220, 228, 255))
fill(8, 0, 16, 8, (38, 42, 52, 255))     # soclu / negru
fill(0, 8, 8, 16, (18, 30, 44, 255))     # ecran
fill(2, 10, 6, 12, (46, 214, 130, 255))
fill(8, 8, 12, 12, (46, 214, 130, 255))  # LED verde
fill(12, 8, 16, 12, (170, 178, 190, 255))  # metal conector
fill(8, 12, 12, 16, (0, 120, 255, 255))  # accent albastru
fill(12, 12, 16, 16, (250, 190, 40, 255))  # accent galben
im.save(os.path.join(out, "incarcator_ev.png"))
