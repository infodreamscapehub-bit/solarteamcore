#!/usr/bin/env python3
"""Generator iconite GPS COLORATE (v3): desenele sunt in gps_icons_art.py + gps_icons_set1..4.py.

Refoloseste verificarile/iesirile din gps_icons.py, dar cu forme colorate ("c" pe fiecare forma) si insemn de harta cu disc deschis.
Genereaza: GpsIconLib.java (mod116), GpsCatalog.java (plugin), tools/gps-icons-preview.html (+ cai extra).
Folosire: python3 tools/gps_icons_color.py [preview_extra.html]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gps_icons as gi
import gps_icons_art as art
import gps_icons_set1, gps_icons_set2, gps_icons_set3  # noqa: F401
import gps_icons_set4 as s4


def _area(pts):
    a = 0.0
    n = len(pts) // 2
    for i in range(n):
        j = (i + 1) % n
        a += pts[2 * i] * pts[2 * j + 1] - pts[2 * j] * pts[2 * i + 1]
    return abs(a) / 2


def clean(shapes):
    out = []
    for s in shapes:
        t, p = s["t"], s["p"]
        if t == "poly" and (len(p) < 6 or _area(p) < 1e-3):
            continue
        if t == "rect" and (p[2] <= 0.005 or p[3] <= 0.005):
            continue
        if t == "line" and (s["w"] <= 0.005 or (abs(p[0] - p[2]) + abs(p[1] - p[3])) < 0.005):
            continue
        if t == "circle" and s["r"] <= 0.005:
            continue
        if t == "ring" and (s["r"] <= 0.005 or s["w"] <= 0.005):
            continue
        out.append(s)
    return out


ICONS = [(i, n, g, clean(sh)) for (i, n, g, sh) in art.ICONS]
gi.ICONS = ICONS
gi.GROUPS = art.GROUPS
gi.GROUP_COLOR = dict(art.GROUPS)
gi.CATS = list(gi.CATS) + list(s4.NEW_CATS)
NEW_IDS = [c[0] for c in s4.NEW_CATS]


def lum(h):
    return gi.lum(h)


def svg_shape(s, u, cx, cy, col=None, cut=None):
    c = s["c"]
    p, t = s["p"], s["t"]
    if t == "poly":
        pts = " ".join("%.2f,%.2f" % (cx + p[i] * u, cy + p[i + 1] * u) for i in range(0, len(p) - 1, 2))
        return '<polygon points="%s" fill="%s"/>' % (pts, c)
    if t == "line":
        return '<line x1="%.2f" y1="%.2f" x2="%.2f" y2="%.2f" stroke="%s" stroke-width="%.2f"/>' % (
            cx + p[0] * u, cy + p[1] * u, cx + p[2] * u, cy + p[3] * u, c, max(0.8, s["w"] * u))
    if t == "circle":
        return '<circle cx="%.2f" cy="%.2f" r="%.2f" fill="%s"/>' % (cx + p[0] * u, cy + p[1] * u, max(0.4, s["r"] * u), c)
    if t == "ring":
        return '<circle cx="%.2f" cy="%.2f" r="%.2f" fill="none" stroke="%s" stroke-width="%.2f"/>' % (
            cx + p[0] * u, cy + p[1] * u, s["r"] * u, c, max(0.8, s["w"] * u))
    return '<rect x="%.2f" y="%.2f" width="%.2f" height="%.2f" fill="%s"/>' % (cx + p[0] * u, cy + p[1] * u, p[2] * u, p[3] * u, c)


def marker_svg(shapes, color, size):
    """Insemn de harta: disc deschis, inel in culoarea categoriei, pictograma colorata in interior."""
    r = size / 2 - 0.6
    cx = cy = size / 2
    ring = max(1.3, size * 0.09)
    ri = r - ring
    u = ri * 0.9
    o = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (size, size, size, size)]
    o.append('<circle cx="%.2f" cy="%.2f" r="%.2f" fill="#0B0D10" fill-opacity="0.55"/>' % (cx, cy + 0.4, r + 0.5))
    o.append('<circle cx="%.2f" cy="%.2f" r="%.2f" fill="%s"/>' % (cx, cy, r, color))
    o.append('<circle cx="%.2f" cy="%.2f" r="%.2f" fill="#CFD8E3"/>' % (cx, cy, ri))
    for s in shapes:
        o.append(svg_shape(s, u, cx, cy))
    o.append("</svg>")
    return "".join(o)


def list_svg(shapes, color, size, bg):
    cx = cy = size / 2
    u = size * 0.46
    o = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (size, size, size, size)]
    for s in shapes:
        o.append(svg_shape(s, u, cx, cy))
    o.append("</svg>")
    return "".join(o)


gi.svg_shape, gi.marker_svg, gi.list_svg = svg_shape, marker_svg, list_svg

_gen_java = gi.gen_java


def gen_java():
    j = _gen_java()
    return j.replace("Forme normalizate -1..1, aceleasi primitive ca GpsIcons.custom: poly, line, circle, ring, rect; dark = decupaj.",
                     "Ilustratii colorate plate: forme normalizate -1..1 cu culoare proprie (\\\"c\\\"), primitive poly/line/circle/ring/rect.")


_gen_plugin = gi.gen_plugin


def gen_plugin():
    out = _gen_plugin().replace("marker .spec-cats-v2", "markere .spec-cats-v2 / .spec-cats-v3")
    cc = gi.cat_colors()
    add = ["", "    /** Categoriile adaugate la iconitele colorate (v3): {ID, nume, grup, iconita, culoare, activa}. Se adauga doar cele lipsa. */",
           "    static final String[][] NEW_V3 = {"]
    for (cid, name, grp, icon, en) in s4.NEW_CATS:
        add.append("        {%s, %s, %s, %s, %s, %s}," % (gi.jstr(cid), gi.jstr(name), gi.jstr(grp), gi.jstr(icon), gi.jstr(cc[cid]), gi.jstr("true" if en else "false")))
    add.append("    };")
    idx = out.rstrip().rfind("}")
    return out[:idx] + "\n".join(add) + "\n}\n"


gi.gen_java, gi.gen_plugin = gen_java, gen_plugin

_gen_html = gi.gen_html


def gen_html():
    h = _gen_html()
    h = h.replace(".map-dark .cell{background:#2A3A2E}.map-light .cell{background:#C9D3C2}", ".map-dark .cell{background:#2A3A2E}.map-light .cell{background:#D5DCCB}")
    h = h.replace("forme vectoriale originale, aceleași primitive ca în joc", "ilustrații colorate plate, originale, aceleași primitive ca în joc")
    return h


gi.gen_html = gen_html

if __name__ == "__main__":
    gi.main()
