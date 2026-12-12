# Pictura: livery-uri proiectate (fata, spate, laterale, sus) + materiale + decaluri.
import math, random
from PIL import Image, ImageDraw, ImageFont, ImageFilter

PX = 8  # pixeli de textura pe unitate de model (scara reala)
FONT_B = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
FONT_C = '/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf'

WHITE = (241, 243, 246)
RED = (206, 30, 38)
NAVY = (14, 38, 104)
BLUE = (20, 72, 186)
DARK = (28, 33, 40)
BUMPER = (40, 45, 52)
BLACK = (14, 16, 19)
GLASS = (18, 22, 29)
AMBER = (240, 150, 30)
LGREY = (200, 205, 212)

# limitele lumii pictate (scara reala)
XMIN, XMAX = -6.0, 22.0
YMIN, YMAX = 0.0, 32.0
ZMIN, ZMAX = -22.0, 38.0


def noise(img, amt=3, seed=1):
    rnd = random.Random(seed)
    px = img.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            p = px[x, y]
            d = rnd.randint(-amt, amt)
            if len(p) == 4:
                px[x, y] = (max(0, min(255, p[0] + d)), max(0, min(255, p[1] + d)), max(0, min(255, p[2] + d)), p[3])
            else:
                px[x, y] = tuple(max(0, min(255, c + d)) for c in p)
    return img


def text_img(txt, color, height_px, font=FONT_B, max_w=None, outline=None):
    """Text curat la inaltimea data (pixeli), cu alfa binar ca sa arate a pixel-art."""
    big = 160
    f = ImageFont.truetype(font, big)
    l, t, r, b = f.getbbox(txt)
    pad = 12
    im = Image.new('L', (r - l + 2 * pad, b - t + 2 * pad), 0)
    ImageDraw.Draw(im).text((pad - l, pad - t), txt, font=f, fill=255)
    w = im.width * height_px / im.height
    if max_w and w > max_w:
        height_px = height_px * max_w / w
        w = max_w
    W, H = max(1, round(w)), max(1, round(height_px))
    a = im.resize((W, H), Image.LANCZOS).point(lambda v: 255 if v > 110 else 0)
    out = Image.new('RGBA', (W, H), color + (255,))
    out.putalpha(a)
    if outline:
        o = a.filter(ImageFilter.MaxFilter(3))
        base = Image.new('RGBA', (W, H), outline + (255,))
        base.putalpha(o)
        base.alpha_composite(out)
        out = base
    return out


def star_of_life(size_px, blue=BLUE, white=(255, 255, 255)):
    """Steaua vietii (simbol medical universal), desenata de la zero."""
    S = 400
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c = S / 2

    def bar(w, l, ang, col):
        a = math.radians(ang)
        ux, uy = math.cos(a), math.sin(a)
        vx, vy = -uy, ux
        pts = [(c + ux * l / 2 + vx * w / 2, c + uy * l / 2 + vy * w / 2),
               (c + ux * l / 2 - vx * w / 2, c + uy * l / 2 - vy * w / 2),
               (c - ux * l / 2 - vx * w / 2, c - uy * l / 2 - vy * w / 2),
               (c - ux * l / 2 + vx * w / 2, c - uy * l / 2 + vy * w / 2)]
        d.polygon(pts, fill=col)

    for ang in (90, 30, 150):
        bar(S * 0.36, S * 0.98, ang, white)
    for ang in (90, 30, 150):
        bar(S * 0.30, S * 0.92, ang, blue)
    # toiagul lui Asclepios cu sarpele
    d.rectangle([c - S * 0.018, c - S * 0.36, c + S * 0.018, c + S * 0.40], fill=white)
    pts = []
    for i in range(60):
        t = i / 59
        y = c + S * 0.30 - t * S * 0.58
        x = c + math.sin(t * math.pi * 3.2) * S * 0.07
        pts.append((x, y))
    d.line(pts, fill=white, width=max(2, int(S * 0.03)))
    d.ellipse([c - S * 0.05, c - S * 0.36, c + S * 0.05, c - S * 0.28], fill=white)
    out = im.resize((size_px, size_px), Image.LANCZOS)
    a = out.split()[3].point(lambda v: 255 if v > 100 else 0)
    out.putalpha(a)
    return out


def flow_logo(size_px):
    """Logo FlowCity (original): cerc navy, 'FC' alb, puls ECG rosu."""
    S = 512
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([8, 8, S - 8, S - 8], fill=(255, 255, 255))
    d.ellipse([28, 28, S - 28, S - 28], fill=NAVY)
    f = ImageFont.truetype(FONT_B, 220)
    l, t, r, b = f.getbbox('FC')
    d.text(((S - (r - l)) / 2 - l, S * 0.43 - (b - t) / 2 - t), 'FC', font=f, fill=(255, 255, 255))
    y0 = S * 0.74
    pts = [(70, y0), (190, y0), (220, y0 - 40), (250, y0 + 45), (285, y0 - 90), (320, y0 + 30), (345, y0), (442, y0)]
    d.line(pts, fill=RED, width=22, joint='curve')
    return im.resize((size_px, size_px), Image.LANCZOS)


class Canvas:
    """O vedere proiectata. u(h) si v(vert) din coordonate reale."""

    def __init__(self, hmin, hmax, flip):
        self.hmin, self.hmax, self.flip = hmin, hmax, flip
        self.w = round((hmax - hmin) * PX)
        self.h = round((YMAX - YMIN) * PX)
        self.img = Image.new('RGBA', (self.w, self.h), WHITE + (255,))
        self.d = ImageDraw.Draw(self.img)
        self.vmin, self.vmax = YMIN, YMAX

    def U(self, a):
        return (self.hmax - a) * PX if self.flip else (a - self.hmin) * PX

    def V(self, b):
        return (self.vmax - b) * PX

    def rect(self, a1, a2, b1, b2, col):
        u1, u2 = sorted((self.U(a1), self.U(a2)))
        v1, v2 = sorted((self.V(b1), self.V(b2)))
        self.d.rectangle([round(u1), round(v1), round(u2) - 1, round(v2) - 1], fill=col)

    def poly(self, pts, col):
        self.d.polygon([(self.U(a), self.V(b)) for a, b in pts], fill=col)

    def line(self, pts, col, w=0.25):
        self.d.line([(self.U(a), self.V(b)) for a, b in pts], fill=col, width=max(1, round(w * PX)))

    def paste(self, im, ac, bc):
        u = round(self.U(ac) - im.width / 2)
        v = round(self.V(bc) - im.height / 2)
        self.img.alpha_composite(im, (u, v))

    def crop(self, a1, a2, b1, b2):
        u1, u2 = sorted((self.U(a1), self.U(a2)))
        v1, v2 = sorted((self.V(b1), self.V(b2)))
        u1, u2 = int(math.floor(u1 + 0.001)), int(math.ceil(u2 - 0.001))
        v1, v2 = int(math.floor(v1 + 0.001)), int(math.ceil(v2 - 0.001))
        if u2 <= u1: u2 = u1 + 1
        if v2 <= v1: v2 = v1 + 1
        return self.img.crop((u1, v1, u2, v2))


class TopCanvas(Canvas):
    """Vedere de sus: orizontal x, vertical z (sus = spate, -z)."""

    def __init__(self, down=False):
        self.hmin, self.hmax, self.flip = XMIN, XMAX, False
        self.down = down
        self.w = round((XMAX - XMIN) * PX)
        self.h = round((ZMAX - ZMIN) * PX)
        self.img = Image.new('RGBA', (self.w, self.h), WHITE + (255,))
        self.d = ImageDraw.Draw(self.img)

    def V(self, z):
        return (ZMAX - z) * PX if self.down else (z - ZMIN) * PX


def glass_fill(cv, pts, seed=3):
    """Geam fumuriu cu reflexii diagonale, in poligonul dat."""
    cv.poly(pts, GLASS + (255,))
    mask = Image.new('L', cv.img.size, 0)
    ImageDraw.Draw(mask).polygon([(cv.U(a), cv.V(b)) for a, b in pts], fill=255)
    refl = Image.new('RGBA', cv.img.size, (0, 0, 0, 0))
    rd = ImageDraw.Draw(refl)
    xs = [cv.U(a) for a, b in pts]
    ys = [cv.V(b) for a, b in pts]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    span = x1 - x0
    for k, (off, wdt, al) in enumerate([(0.18, 0.10, 70), (0.34, 0.04, 50), (0.68, 0.07, 45)]):
        cx = x0 + span * off
        hh = y1 - y0
        rd.polygon([(cx, y1), (cx + span * wdt, y1), (cx + span * wdt + hh * 0.6, y0), (cx + hh * 0.6, y0)], fill=(120, 140, 165, al))
    refl.putalpha(Image.composite(refl.split()[3], Image.new('L', cv.img.size, 0), mask))
    cv.img.alpha_composite(refl)
    cv.d = ImageDraw.Draw(cv.img)


# ---------------------------------------------------------------- laterale
def side(west):
    # west = partea dreapta a dubei (usa culisanta), fata in dreapta imaginii
    cv = Canvas(ZMIN, ZMAX, flip=not west)
    R = cv.rect
    R(ZMIN, ZMAX, YMIN, YMAX, WHITE + (255,))
    noise(cv.img, 2, 11 if west else 12)
    cv.d = ImageDraw.Draw(cv.img)
    # bara fata / spate si zona din afara caroseriei
    R(34, ZMAX, YMIN, YMAX, BUMPER + (255,))
    R(ZMIN, -18, YMIN, YMAX, BUMPER + (255,))
    R(-18.4, -18, 8.0, 19.6, (190, 20, 26, 255))      # stopurile pe colt
    R(-18.4, -18, 12.6, 14.0, (240, 150, 30, 255))
    # plastic jos
    R(-18, 34, YMIN, 5.4, (24, 30, 40, 255))
    R(-18, 34, 5.4, 5.7, (60, 66, 74, 255))
    # banda rosie lata + linia subtire de sus
    R(-18, 33.4, 8.6, 11.8, RED + (255,))
    R(-18, 33.4, 8.2, 8.6, NAVY + (255,))
    R(-18, 12.6, 25.6, 26.2, RED + (255,))
    # accent rosu pe aripa fata
    cv.poly([(27.0, 11.8), (33.4, 11.8), (33.4, 15.2), (30.6, 15.2)], RED + (255,))
    # A-stalp / cadrul parbrizului (negru)
    cv.poly([(24.4, 19.4), (26.2, 19.4), (26.2, 19.9), (20.2, 28.0), (19.3, 28.0), (19.3, 26.6)], BLACK + (255,))
    # geamul usii sofer/pasager (geamul real e un element separat cu textura de sticla)
    win = [(13.2, 19.4), (24.4, 19.4), (19.3, 26.6), (13.2, 26.6)]
    cv.poly([(12.8, 19.0), (24.9, 19.0), (19.5, 27.0), (12.8, 27.0)], BLACK + (255,))
    glass_fill(cv, win)
    # imbinari usa cabina
    seam = (150, 156, 164, 255)
    cv.line([(12.7, 5.6), (12.7, 27.6)], seam, 0.2)
    cv.line([(25.6, 5.6), (25.2, 19.0)], seam, 0.2)
    # numar pe usa cabinei
    cv.paste(text_img('FC-MED-001', NAVY, 1.3 * PX, FONT_C), 19.0, 16.2)
    # panoul compartimentului medical
    if west:
        cv.line([(-2.6, 5.6), (-2.6, 27.6)], seam, 0.2)      # usa culisanta
        cv.line([(12.3, 5.6), (12.3, 27.6)], seam, 0.2)
        cv.line([(-2.6, 20.35), (12.3, 20.35)], (205, 210, 216, 255), 0.12)
    cv.line([(-16.6, 15.4), (11.8, 15.4), (11.8, 25.0), (-16.6, 25.0), (-16.6, 15.4)], (205, 210, 216, 255), 0.18)
    cv.paste(star_of_life(round(7.6 * PX)), -10.2, 20.2)
    t = text_img('AMBULANȚĂ', NAVY, 3.0 * PX, FONT_B, max_w=15.6 * PX)
    cv.paste(t, 3.2, 20.3)
    cv.paste(text_img('☎112', RED, 2.6 * PX, FONT_B), -10.2, 13.6)
    cv.paste(text_img('FLOWCITY MEDICAL', NAVY, 1.5 * PX, FONT_C, max_w=13.0 * PX), 3.4, 13.7)
    cv.paste(flow_logo(round(2.6 * PX)), 19.0, 13.4)
    # lampi laterale chihlimbar
    R(-17.2, -16.4, 6.2, 7.0, AMBER + (255,))
    R(31.0, 31.8, 7.4, 8.2, AMBER + (255,))
    # partea laterala a fetei (aripa) alba deja; plafonul
    R(-18, 20, 28.0, 29.2, WHITE + (255,))
    return cv


# ---------------------------------------------------------------- fata
def front():
    cv = Canvas(XMIN, XMAX, flip=False)
    R = cv.rect
    noise(cv.img, 2, 21)
    cv.d = ImageDraw.Draw(cv.img)
    # bara
    R(XMIN, XMAX, YMIN, 8.6, BUMPER + (255,))
    R(-2.4, 18.4, 3.0, 3.6, (24, 28, 33, 255))
    R(3.0, 13.0, 6.5, 7.9, BLACK + (255,))
    for x in (-0.9, 14.5):
        R(x, x + 2.4, 4.4, 5.8, (26, 30, 36, 255))
        R(x + 0.3, x + 2.1, 4.7, 5.5, (235, 238, 225, 255))
    # numar de inmatriculare
    R(4.3, 11.7, 3.9, 6.3, (20, 20, 20, 255))
    R(4.4, 11.6, 4.0, 6.2, (246, 246, 246, 255))
    R(4.4, 5.3, 4.0, 6.2, (16, 52, 160, 255))
    cv.paste(text_img('RO', (255, 255, 255), 0.55 * PX, FONT_C), 4.85, 4.45)
    cv.paste(text_img('FC-MED-001', (12, 12, 12), 1.45 * PX, FONT_C, max_w=6.0 * PX), 8.45, 5.1)
    # accente rosii pe colturi
    R(-2.0, -0.4, 8.6, 11.8, RED + (255,))
    R(16.4, 18.0, 8.6, 11.8, RED + (255,))
    # grila
    R(2.6, 13.4, 9.0, 14.6, (18, 20, 24, 255))
    for yb in (10.9, 12.5):
        R(2.8, 13.2, yb, yb + 0.35, (150, 156, 166, 255))
    R(2.6, 13.4, 14.3, 14.6, (170, 176, 186, 255))
    # girofaruri in grila (stinse)
    R(3.2, 5.0, 9.5, 10.6, (30, 60, 150, 255))
    R(11.0, 12.8, 9.5, 10.6, (30, 60, 150, 255))
    # emblema FlowCity (originala) in centrul grilei
    em = Image.new('RGBA', (round(2.4 * PX), round(2.4 * PX)), (0, 0, 0, 0))
    ed = ImageDraw.Draw(em)
    ed.ellipse([0, 0, em.width - 1, em.height - 1], fill=(205, 210, 218, 255))
    ed.ellipse([2, 2, em.width - 3, em.height - 3], fill=(18, 20, 24, 255))
    em.alpha_composite(text_img('F', (215, 220, 228), round(1.5 * PX), FONT_B), (round(em.width / 2 - 0.42 * PX), round(em.height / 2 - 0.75 * PX)))
    cv.paste(em, 8.0, 11.8)
    # faruri
    for side_ in (-1, 1):
        if side_ < 0:
            outer, inner = -1.8, 2.6
        else:
            outer, inner = 17.8, 13.4
        poly = [(outer, 11.0), (inner, 12.0), (inner, 14.2), (outer, 15.0)]
        cv.poly(poly, (36, 44, 56, 255))
        # lentila + proiector
        lx0, lx1 = sorted((outer + (0.4 if side_ < 0 else -0.4), inner + (-0.3 if side_ < 0 else 0.3)))
        R(lx0, lx1, 12.2, 13.9, (120, 150, 196, 255))
        cx = (lx0 + lx1) / 2 + (0.8 * side_)
        R(cx - 0.7, cx + 0.7, 12.4, 13.7, (220, 235, 255, 255))
        # bara DRL LED
        cv.line([(outer, 14.6), (inner, 13.9)], (235, 245, 255, 255), 0.35)
    # textul AMBULANȚĂ deasupra grilei
    cv.paste(text_img('AMBULANȚĂ', NAVY, 2.5 * PX, FONT_B, max_w=17.0 * PX), 8.0, 16.3)
    # capota (marginea), grila de ventilatie, parbriz
    R(XMIN, XMAX, 18.0, 19.2, WHITE + (255,))
    R(-2.0, 18.0, 19.2, 19.9, BLACK + (255,))
    R(-2.0, 18.0, 19.9, 28.0, BLACK + (255,))
    glass_fill(cv, [(-1.2, 19.9), (17.2, 19.9), (17.2, 27.2), (-1.2, 27.2)])
    R(-2.0, 18.0, 28.0, YMAX, WHITE + (255,))
    R(-1.0, 17.0, 28.0, 28.25, RED + (255,))
    return cv


# ---------------------------------------------------------------- spate
def rear():
    cv = Canvas(XMIN, XMAX, flip=True)   # privit din spate: +x in stanga
    R = cv.rect
    noise(cv.img, 2, 31)
    cv.d = ImageDraw.Draw(cv.img)
    R(XMIN, XMAX, YMIN, 7.0, BUMPER + (255,))
    R(-2.4, 18.4, 6.6, 7.0, (60, 66, 74, 255))
    for x in range(0, 16, 2):
        R(x + 0.3, x + 1.3, 6.0, 6.4, (70, 76, 84, 255))
    R(4.3, 11.7, 3.7, 6.0, (20, 20, 20, 255))
    R(4.4, 11.6, 3.8, 5.9, (246, 246, 246, 255))
    R(11.6, 10.7, 3.8, 5.9, (16, 52, 160, 255))   # banda RO in stanga privitorului (x mare)
    cv.paste(text_img('RO', (255, 255, 255), 0.55 * PX, FONT_C), 11.15, 4.25)
    cv.paste(text_img('FC-MED-001', (12, 12, 12), 1.45 * PX, FONT_C, max_w=6.0 * PX), 7.55, 4.85)
    # usile
    seam = (150, 156, 164, 255)
    cv.line([(8.0, 7.2), (8.0, 27.6)], seam, 0.18)
    cv.line([(-1.5, 7.2), (-1.5, 27.6)], seam, 0.15)
    cv.line([(17.5, 7.2), (17.5, 27.6)], seam, 0.15)
    # banda de avertizare rosu/alb in diagonala
    band = Image.new('RGBA', (round(19.0 * PX), round(1.6 * PX)), WHITE + (255,))
    bd = ImageDraw.Draw(band)
    for i in range(-4, 40):
        x = i * 1.4 * PX
        bd.polygon([(x, band.height), (x + 0.7 * PX, band.height), (x + 0.7 * PX + band.height, 0), (x + band.height, 0)], fill=RED + (255,))
    cv.paste(band, 8.0, 7.9)
    # geamuri spate (separate, cu textura de sticla) + cadru
    for x0, x1 in ((-0.6, 6.8), (9.2, 16.6)):
        R(x0 - 0.3, x1 + 0.3, 21.7, 26.7, BLACK + (255,))
        glass_fill(cv, [(x0, 22.0), (x1, 22.0), (x1, 26.4), (x0, 26.4)])
    for xc in (3.1, 12.9):
        cv.paste(star_of_life(round(5.6 * PX)), xc, 18.2)
    cv.paste(text_img('AMBULANȚĂ', NAVY, 2.2 * PX, FONT_B, max_w=15.2 * PX), 8.0, 14.1)
    cv.paste(text_img('☎112', RED, 2.4 * PX, FONT_B), 6.4, 10.4)
    # stopuri (pe elementele in relief)
    for x0, x1 in ((-2.0, -0.6), (16.6, 18.0)):
        R(x0, x1, 8.0, 19.6, (190, 20, 26, 255))
        R(x0, x1, 12.6, 14.0, AMBER + (255,))
        R(x0, x1, 8.0, 9.4, (235, 235, 235, 255))
        R(x0, x1, 15.4, 15.6, (120, 10, 14, 255))
        R(x0, x1, 17.6, 17.8, (120, 10, 14, 255))
    R(-2.0, 18.0, 27.6, 28.0, RED + (255,))
    R(6.6, 9.4, 27.0, 27.6, (150, 16, 20, 255))
    return cv


# ---------------------------------------------------------------- sus / jos
def top():
    cv = TopCanvas(False)
    R = cv.rect
    noise(cv.img, 2, 41)
    cv.d = ImageDraw.Draw(cv.img)
    R(XMIN, XMAX, ZMIN, -18, BUMPER + (255,))
    for x in range(-2, 18, 2):
        R(x + 0.3, x + 1.3, -19.8, -18.2, (70, 76, 84, 255))
    R(XMIN, XMAX, 34, ZMAX, BUMPER + (255,))
    # nervuri plafon
    for z in range(-16, 12, 3):
        R(-0.6, 16.6, z, z + 0.25, (222, 226, 231, 255))
    R(-1.0, -0.4, -17.4, 19.6, RED + (255,))
    R(16.4, 17.0, -17.4, 19.6, RED + (255,))
    # steaua mare + numarul pe plafon
    st = star_of_life(round(13 * PX))
    cv.paste(st, 8.0, -1.0)
    t = text_img('FC-MED-001', NAVY, 2.2 * PX, FONT_C, max_w=14 * PX)
    cv.paste(t, 8.0, 8.4)
    # parbriz (treptele)
    R(-2, 18, 20, 26, BLACK + (255,))
    glass_fill(cv, [(-1.2, 20.0), (17.2, 20.0), (17.2, 26.0), (-1.2, 26.0)])
    # capota
    R(-2, 18, 26, 26.3, (30, 34, 40, 255))
    cv.line([(3.0, 26.4), (3.0, 33.2)], (222, 226, 231, 255), 0.15)
    cv.line([(13.0, 26.4), (13.0, 33.2)], (222, 226, 231, 255), 0.15)
    cv.paste(flow_logo(round(2.6 * PX)), 8.0, 30.6)
    return cv


def bottom():
    cv = TopCanvas(True)
    cv.rect(XMIN, XMAX, ZMIN, ZMAX, (20, 23, 28, 255))
    noise(cv.img, 3, 51)
    return cv


# ---------------------------------------------------------------- materiale
def material(name, w, h, face):
    im = Image.new('RGBA', (w, h), (255, 0, 255, 255))
    d = ImageDraw.Draw(im)
    def fill(c, n=2, seed=None):
        d.rectangle([0, 0, w, h], fill=c + (255,))
        noise(im, n, seed or hash((name, face, w, h)) & 0xffff)
    if name == 'trim':
        fill((22, 25, 30))
    elif name == 'arch':
        d.rectangle([0, 0, w, h], fill=(26, 29, 34, 255))
    elif name == 'chrome':
        fill((176, 182, 192), 3)
        d.line([(0, 0), (w, 0)], fill=(230, 234, 240, 255))
    elif name == 'mirror':
        fill((20, 23, 28))
        if face == 'north':
            d.rectangle([1, 1, w - 2, h - 2], fill=(120, 140, 165, 255))
            d.line([(1, h - 2), (w - 2, 1)], fill=(200, 215, 230, 255))
        if face in ('east', 'west'):
            d.rectangle([0, h // 2 - 1, w, h // 2 + 1], fill=AMBER + (255,))
    elif name == 'roofunit':
        fill((214, 218, 224))
        if face == 'up':
            for x in range(2, w - 2, 4):
                d.line([(x, 3), (x, h - 4)], fill=(150, 156, 166, 255), width=2)
    elif name.startswith('lens_'):
        col = {'lens_blue_off': (24, 56, 150), 'lens_red_off': (140, 22, 28), 'lens_blue_on': (70, 150, 255),
               'lens_red_on': (255, 60, 60), 'lens_white_off': (205, 210, 218)}[name]
        d.rectangle([0, 0, w, h], fill=col + (255,))
        on = name.endswith('_on')
        # reflexii/LED-uri in sir
        step = max(3, w // 8)
        for x in range(1, w - 1, step):
            d.rectangle([x, max(0, h // 3), min(w - 1, x + step // 2), min(h - 1, h // 3 + max(1, h // 3))],
                        fill=((255, 255, 255, 255) if on else tuple(min(255, c + 50) for c in col) + (255,)))
    elif name == 'floor':
        fill((84, 90, 98))
        for y in range(0, h, 6):
            for x in range((y // 6) % 2 * 3, w, 6):
                d.point((x, y), fill=(110, 116, 124, 255))
    elif name == 'ceiling':
        fill((226, 229, 233))
        for z in range(h // 6, h, h // 3):
            d.rectangle([w // 4, z, 3 * w // 4, z + 3], fill=(250, 250, 240, 255))
    elif name == 'wall':
        fill((222, 226, 230))
        d.rectangle([0, h * 3 // 5, w, h * 3 // 5 + 2], fill=(46, 120, 200, 255))
    elif name == 'door_panel':
        fill((48, 52, 58))
        d.rectangle([2, h // 3, w - 3, h // 3 + 2], fill=(80, 86, 94, 255))
    elif name == 'partition':
        fill((210, 214, 219))
        if face in ('north', 'south'):
            d.rectangle([w // 4, 2, 3 * w // 4, h // 3], fill=GLASS + (255,))
    elif name == 'dash':
        fill((34, 37, 43))
        if face == 'north':
            # instrumente pe partea soferului (+x apare in stanga privitorului dinspre spate)
            for cx in (w * 0.12, w * 0.24):
                d.ellipse([cx - 5, h * 0.25, cx + 5, h * 0.25 + 10], outline=(210, 215, 222, 255), width=1)
            d.rectangle([w * 0.42, h * 0.2, w * 0.58, h * 0.62], fill=(30, 90, 160, 255))
            d.rectangle([w * 0.44, h * 0.24, w * 0.56, h * 0.36], fill=(160, 210, 255, 255))
    elif name == 'seat':
        fill((42, 46, 54))
        for x in range(3, w, 8):
            d.line([(x, 0), (x, h)], fill=(30, 33, 39, 255))
    elif name == 'cabinet':
        fill((228, 231, 235))
        if face in ('west', 'east'):
            for y in range(4, h - 4, max(10, h // 7)):
                d.rectangle([3, y, w - 4, y + max(8, h // 7) - 3], outline=(170, 176, 184, 255))
                d.rectangle([w // 2 - 4, y + 3, w // 2 + 4, y + 4], fill=(120, 126, 134, 255))
    elif name == 'counter':
        fill((180, 186, 194))
    elif name == 'mattress':
        fill((214, 96, 30))
        d.rectangle([0, h // 2 - 1, w, h // 2 + 1], fill=(30, 30, 30, 255))
    elif name == 'pillow':
        fill((240, 240, 240))
    elif name == 'oxygen':
        fill((40, 140, 80))
        d.rectangle([0, 0, w, max(2, h // 10)], fill=(220, 220, 220, 255))
    elif name == 'monitor':
        fill((40, 44, 50))
        if face == 'west':
            d.rectangle([2, 2, w - 3, h * 2 // 3], fill=(10, 14, 12, 255))
            pts = [(2 + i, h // 3 + (int(8 * math.sin(i / 2)) if i % 12 < 3 else 0)) for i in range(0, w - 4)]
            d.line(pts, fill=(60, 230, 90, 255))
    elif name == 'bag':
        fill((190, 30, 36))
    else:
        fill((128, 128, 128))
    return im


def glass_pane(w, h, poly=None, seed=5):
    """Textura de sticla pentru geamuri; poly (in coordonate 0..1) taie forma prin alfa."""
    im = Image.new('RGBA', (w, h), GLASS + (255,))
    d = ImageDraw.Draw(im)
    for off, wd, al in [(0.16, 0.09, 80), (0.32, 0.035, 60), (0.66, 0.06, 50)]:
        cx = w * off
        lay = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        ImageDraw.Draw(lay).polygon([(cx, h), (cx + w * wd, h), (cx + w * wd + h * 0.6, 0), (cx + h * 0.6, 0)], fill=(130, 150, 175, al))
        im.alpha_composite(lay)
    noise(im, 2, seed)
    if poly:
        m = Image.new('L', (w, h), 0)
        ImageDraw.Draw(m).polygon([(x * w, y * h) for x, y in poly], fill=255)
        im.putalpha(m)
    return im
