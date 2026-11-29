package ro.solarstudios.flowcity.notify;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.HudLayout;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Managerul de notificari de pe ecran: primeste notificarile (de la server sau locale), le pune in {@link NotifyQueue}
 * (prioritati, grupare, coada, limita) si le deseneaza pe cele 5 pozitii (TOP, RIGHT, LEFT, CENTER, COMPACT), fiecare
 * categorie cu animatia si sunetul ei. Totul ruleaza pe thread-ul clientului; o eroare de desenare nu da crash jocului.
 */
public final class NotifyManager {
    private NotifyManager() {}

    private static final long EXIT_MS = 320;
    private static final String[] POSITIONS = {"TOP", "RIGHT", "LEFT", "CENTER", "COMPACT"};

    /** Un card: continutul din coada plus starea lui grafica. */
    static final class Card extends NotifyQueue.Item {
        NotifyCatalog.Cat category;
        long id;
        int color;
        String icon = "info";
        String anim = "SLIDE";
        String big;
        String actLabel = "";
        String actKind = "";
        boolean slim;
        boolean soundDone;
        String sound;
        List<String> lines = new ArrayList<>();
        float w;
        float h;
        float y = Float.NaN;
    }

    static final NotifyQueue QUEUE = new NotifyQueue(20_000, EXIT_MS, 24);
    private static long lastSoundAt;
    private static boolean failed;

    // ------------------------------------------------------------------ primire

    /** Notificare locala (generata de client, fara rand in istoric): tip vechi INFO/OK/WARN/BAD/MONEY/JOB/NEWS/PAYDAY. */
    public static void local(String legacyType, String title, String text, String sound) {
        show(NotifyCatalog.legacy(legacyType).id, -1, title, text, "", 1, 0, "", "", false, sound);
    }

    public static void show(String catId, int prio, String title, String text, String key, int cnt, long id,
                            String actLabel, String actKind, boolean update, String soundOverride) {
        NotifyCatalog.Cat cat = NotifyCatalog.get(catId);
        if (!cat.enabled && !cat.mandatory) return;
        if (!NotifyPrefsState.wants(cat)) return;
        Card c = new Card();
        c.category = cat;
        c.cat = cat.id;
        c.id = id;
        c.color = cat.argb();
        c.icon = cat.icon;
        c.anim = cat.anim;
        c.prio = prio >= 0 ? prio : cat.prio;
        c.pos = NotifyPrefsState.positionOf(cat);
        c.key = key == null ? "" : key;
        c.cnt = Math.max(1, cnt);
        c.dur = Math.max(1500L, (long) (cat.ms * NotifyPrefsState.dur));
        if (c.prio >= NotifyQueue.CRITICAL) c.dur = Math.max(c.dur, 7000L);
        c.actLabel = actLabel == null ? "" : actLabel;
        c.actKind = actKind == null ? "" : actKind;
        c.sound = soundOverride != null && !soundOverride.isEmpty() ? soundOverride : cat.snd;
        c.slim = NotifyPrefsState.compact && c.prio <= NotifyQueue.NORMAL && (c.pos.equals("RIGHT") || c.pos.equals("LEFT")) && c.actLabel.isEmpty();
        String t = title == null ? "" : title;
        String x = text == null ? "" : text;
        if (x.indexOf('|') > 0 && c.cat.contains("PAYDAY")) {
            int i = x.indexOf('|');
            c.big = x.substring(0, i).trim();
            x = x.substring(i + 1).replace('|', '\n');
        }
        c.title = t;
        c.text = x;
        measure(c);
        long now = System.currentTimeMillis();
        if (update && QUEUE.setCount(c, c.cnt, now)) return;
        QUEUE.offer(c, now);
    }

    private static void measure(Card c) {
        switch (c.pos) {
            case "TOP": {
                c.w = 330;
                c.lines = wrapAll(c.text, 7.8f, c.w - 70, 2);
                c.h = 40 + 9 * c.lines.size() + (c.actLabel.isEmpty() ? 0 : 4);
                break;
            }
            case "CENTER": {
                c.w = 300;
                c.lines = wrapAll(c.text, 8f, c.w - 44, 4);
                c.h = 84 + 10 * c.lines.size() + (c.actLabel.isEmpty() ? 0 : 22) + (c.big == null ? 0 : 20);
                break;
            }
            case "COMPACT": {
                String one = c.text.isEmpty() ? c.title : c.title + "  ·  " + c.text.replace('\n', ' ');
                String cl = NotifyUi.clip(one, 7.8f, 230);
                c.lines = new ArrayList<>();
                c.lines.add(cl);
                c.w = 34 + Gfx.width(cl, 7.8f, false) + (c.cnt > 1 ? 24 : 0);
                c.h = 20;
                break;
            }
            default: {
                c.w = 216;
                int maxLines = c.slim ? 1 : 2;
                c.lines = wrapAll(c.text, 7.6f, c.w - 58, maxLines);
                c.h = c.slim ? 30 + 9 * Math.max(0, c.lines.size() - 1)
                    : 36 + 9 * c.lines.size() + (c.big == null ? 0 : 14) + (c.actLabel.isEmpty() ? 0 : 14);
                break;
            }
        }
    }

    private static List<String> wrapAll(String text, float size, float w, int max) {
        List<String> out = new ArrayList<>();
        for (String part : text.split("\n")) {
            if (part.trim().isEmpty()) continue;
            out.addAll(NotifyUi.wrap(part.trim(), size, w, max));
            if (out.size() >= max) break;
        }
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    public static void clear() {
        QUEUE.clear();
    }

    // ------------------------------------------------------------------ taste

    /** Cardul cu actiune cel mai important, inca vizibil (tasta H). */
    static Card actionCard() {
        Card best = null;
        for (String p : POSITIONS) {
            for (NotifyQueue.Item i : QUEUE.active(p)) {
                Card c = (Card) i;
                if (c.leaving || c.id <= 0 || c.actLabel.isEmpty()) continue;
                if (best == null || c.prio > best.prio || (c.prio == best.prio && c.shownAt > best.shownAt)) best = c;
            }
        }
        return best;
    }

    public static boolean runAction() {
        Card c = actionCard();
        if (c == null) return false;
        QUEUE.dismiss(c.pos, System.currentTimeMillis());
        NotifyClient.act(c.id);
        return true;
    }

    /** Tasta G: inchide notificarea din centru, altfel pe cele de sus/laterale. */
    public static void dismissTop() {
        long now = System.currentTimeMillis();
        if (!QUEUE.active("CENTER").isEmpty()) {
            QUEUE.dismiss("CENTER", now);
            return;
        }
        for (String p : POSITIONS) QUEUE.dismiss(p, now);
    }

    public static boolean hasActionCard() {
        return actionCard() != null;
    }

    // ------------------------------------------------------------------ desenare

    public static void render(GuiGraphics g, int sw, int sh) {
        if (failed) return;
        try {
            doRender(g, sw, sh);
        } catch (RuntimeException ex) {
            failed = true;
            org.apache.logging.log4j.LogManager.getLogger("FlowCity").error("Eroare la desenarea notificarilor", ex);
            QUEUE.clear();
        }
    }

    private static String hudId(String pos) {
        switch (pos) {
            case "TOP": return "notify_top";
            case "LEFT": return "notify_left";
            case "CENTER": return "notify_center";
            case "COMPACT": return "notify_compact";
            default: return "toasts";
        }
    }

    /** Dreptunghiul implicit (x, y, w) al unei pozitii: pentru editorul de HUD si pentru desenare. */
    public static float[] anchor(String pos, int sw, int sh) {
        switch (pos) {
            case "TOP": return new float[] {(sw - 330f) / 2f, 68f, 330f, 50f};
            case "LEFT": return new float[] {10f, Math.max(40f, sh * 0.26f), 216f, 120f};
            case "CENTER": return new float[] {(sw - 300f) / 2f, sh * 0.30f, 300f, 130f};
            case "COMPACT": return new float[] {(sw - 260f) / 2f, sh - 92f, 260f, 24f};
            default: return new float[] {sw - 226f, Math.max(40f, sh * 0.26f), 216f, 120f};
        }
    }

    private static void doRender(GuiGraphics g, int sw, int sh) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        long now = System.currentTimeMillis();
        QUEUE.update(now);
        if (QUEUE.activeCount() == 0) return;
        float scale = Math.max(0.7f, Math.min(1.4f, NotifyPrefsState.scale));
        for (String pos : POSITIONS) {
            List<NotifyQueue.Item> items = QUEUE.active(pos);
            if (items.isEmpty()) continue;
            float[] a = anchor(pos, sw, sh);
            if (!HudLayout.begin(g, hudId(pos), a[0], a[1], a[2], a[3])) continue;
            try {
                g.pose().pushPose();
                float ax = pos.equals("LEFT") ? a[0] : pos.equals("RIGHT") ? a[0] + a[2] : a[0] + a[2] / 2f;
                float ay = pos.equals("COMPACT") ? a[1] + a[3] : pos.equals("CENTER") ? a[1] + a[3] / 2f : a[1];
                g.pose().translate(ax, ay, 0);
                g.pose().scale(scale, scale, 1f);
                g.pose().translate(-ax, -ay, 0);
                drawStack(g, pos, items, a, now);
                g.pose().popPose();
            } finally {
                HudLayout.end(g);
            }
        }
    }

    private static void drawStack(GuiGraphics g, String pos, List<NotifyQueue.Item> items, float[] a, long now) {
        float cursor = 0;
        boolean up = pos.equals("COMPACT");
        for (NotifyQueue.Item it : items) {
            Card c = (Card) it;
            if (!c.soundDone && c.active) {
                c.soundDone = true;
                playSound(c, now);
            }
            float slot = c.leaving ? 0 : c.h + (pos.equals("COMPACT") ? 4f : 6f);
            float target = up ? a[1] - cursor : a[1] + cursor;
            if (c.leaving && !Float.isNaN(c.y)) target = c.y;
            if (Float.isNaN(c.y)) c.y = target;
            else c.y += (target - c.y) * 0.22f;
            if (!c.leaving) cursor += slot;
            float x;
            switch (pos) {
                case "TOP":
                case "COMPACT":
                case "CENTER":
                    x = a[0] + (a[2] - c.w) / 2f;
                    break;
                case "LEFT":
                    x = a[0];
                    break;
                default:
                    x = a[0] + a[2] - c.w;
                    break;
            }
            drawCard(g, c, x, up ? c.y - c.h : c.y, now);
        }
    }

    private static void playSound(Card c, long now) {
        if (now - lastSoundAt < 130 && c.prio < NotifyQueue.CRITICAL) return;
        lastSoundAt = now;
        float v = NotifyPrefsState.volumeOf(c.category) * 0.8f;
        if (v <= 0.01f) return;
        FlowSounds.play(c.sound, Math.min(1.2f, v), c.category.pitch);
    }

    // ------------------------------------------------------------------ animatii

    private static float clamp(float t) {
        return Math.max(0f, Math.min(1f, t));
    }

    private static float easeOut(float t) {
        float u = 1f - clamp(t);
        return 1f - u * u * u;
    }

    private static float easeOutBack(float t) {
        t = clamp(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    private static float bounce(float t) {
        t = clamp(t);
        if (t < 1 / 2.75f) return 7.5625f * t * t;
        if (t < 2 / 2.75f) { t -= 1.5f / 2.75f; return 7.5625f * t * t + 0.75f; }
        if (t < 2.5f / 2.75f) { t -= 2.25f / 2.75f; return 7.5625f * t * t + 0.9375f; }
        t -= 2.625f / 2.75f;
        return 7.5625f * t * t + 0.984375f;
    }

    private static long inMs(String anim) {
        switch (anim) {
            case "SNAP": case "SIREN": return 240;
            case "POP": case "STAR": return 340;
            case "DROP": return 560;
            case "RISE": return 520;
            default: return 400;
        }
    }

    /** Directia de intrare a pozitiei: laturile intra dinspre margine, TOP de sus, COMPACT de jos. */
    private static float[] dir(String pos) {
        switch (pos) {
            case "LEFT": return new float[] {-1, 0};
            case "TOP": return new float[] {0, -1};
            case "COMPACT": return new float[] {0, 1};
            case "CENTER": return new float[] {0, 0};
            default: return new float[] {1, 0};
        }
    }

    private static void drawCard(GuiGraphics g, Card c, float x, float y, long now) {
        long age = now - c.shownAt;
        if (age < 0) age = 0;
        boolean anim = NotifyPrefsState.anim;
        long in = anim ? inMs(c.anim) : 140;
        float t = clamp(age / (float) in);
        float q = c.leaving ? clamp((now - c.leaveAt) / (float) EXIT_MS) : 0f;
        float[] d = dir(c.pos);
        float dist = (Math.abs(d[0]) > 0 ? c.w + 16f : c.h + 22f);
        float dx = 0;
        float dy = 0;
        float sc = 1f;
        float al = Math.min(1f, age / 150f);
        float flash = 0f;
        if (anim) {
            switch (c.anim) {
                case "POP":
                case "STAR": {
                    sc = 0.6f + 0.4f * easeOutBack(t);
                    dx = d[0] * 14 * (1 - easeOut(t));
                    dy = d[1] * 14 * (1 - easeOut(t));
                    break;
                }
                case "RISE": {
                    dy = 18f * (1 - easeOut(t));
                    al = Math.min(1f, age / 320f);
                    break;
                }
                case "DROP": {
                    float k = 1 - bounce(t);
                    float base = d[1] != 0 ? d[1] : -1;
                    dy = base * dist * k;
                    dx = d[0] * dist * k;
                    break;
                }
                case "SNAP":
                case "SIREN": {
                    float k = 1 - easeOut(t);
                    dx = d[0] * dist * k;
                    dy = d[1] * dist * k;
                    float sh = (float) Math.sin(age * 0.085) * 3.2f * (1 - clamp(age / 520f));
                    if (d[0] != 0) dy += sh; else dx += sh;
                    break;
                }
                default: {
                    float k = 1 - easeOut(t);
                    dx = d[0] * dist * k;
                    dy = d[1] * dist * k;
                    if (c.pos.equals("CENTER")) sc = 0.9f + 0.1f * easeOut(t);
                    break;
                }
            }
            if ("FLASH".equals(c.anim) && age < 900) flash = 0.5f * Math.abs((float) Math.sin(age / 95.0)) * (1 - age / 900f);
            if (q > 0) {
                float k = q * q;
                if (c.pos.equals("CENTER")) {
                    sc *= 1f - 0.06f * k;
                } else {
                    dx += d[0] * dist * k;
                    dy += d[1] * dist * k;
                }
            }
        }
        al *= 1f - q;
        if (al <= 0.01f) return;

        g.pose().pushPose();
        float cx = x + c.w / 2f + dx;
        float cy = y + c.h / 2f + dy;
        g.pose().translate(cx, cy, 0);
        g.pose().scale(sc, sc, 1f);
        g.pose().translate(-c.w / 2f, -c.h / 2f, 0);
        try {
            switch (c.pos) {
                case "COMPACT": drawPill(g, c, age, al); break;
                case "CENTER": drawCenter(g, c, age, al, flash); break;
                case "TOP": drawBanner(g, c, age, al, flash); break;
                default: drawSide(g, c, age, al, flash); break;
            }
        } finally {
            g.pose().popPose();
        }
    }

    // ------------------------------------------------------------------ carduri

    private static final int BG_TOP = 0xFF22252C;
    private static final int BG_BOT = 0xFF14161A;
    private static final int TXT = 0xFFF4F1EA;
    private static final int MUTED = 0xFFA19F98;

    /** Fundalul comun: umbra, cadru subtire colorat, gradient, eventual puls de cadru (SIREN / LIVE / FLASH). */
    private static void frame(GuiGraphics g, Card c, float w, float h, float r, long age, float a, float flash) {
        int col = c.color;
        int edge = Gfx.mixArgb(0xFF2A2E36, col, 0.38f);
        if ("SIREN".equals(c.anim)) {
            boolean red = ((age / 280) & 1) == 0;
            edge = red ? 0xFFE5484D : 0xFF3B82F6;
        } else if ("LIVE".equals(c.anim)) {
            edge = Gfx.mixArgb(edge, col, 0.5f + 0.4f * (float) Math.sin(age / 260.0));
        }
        if (flash > 0f) edge = Gfx.mixArgb(edge, 0xFFFFFFFF, flash);
        Gfx.rrect(g, -1, 2, w + 2, h + 2, r + 1, Gfx.fade(0x55000000, a));
        Gfx.rrect(g, 0, 0, w, h, r, Gfx.fade(edge, a));
        Gfx.rrect(g, 1, 1, w - 2, h - 2, r - 1, Gfx.fade(BG_TOP, a), Gfx.fade(BG_BOT, a));
    }

    private static void badge(GuiGraphics g, Card c, float bx, float by, float r, long age, float a) {
        float pop = age < 420 ? 0.55f + 0.45f * easeOutBack(age / 420f) : 1f;
        if (age < 800) {
            float rp = easeOut(age / 800f);
            Gfx.ring(g, bx, by, r + 1 + rp * r, r + 2.6f + rp * r, Gfx.fade(c.color, a * (1f - rp) * 0.55f), Gfx.fade(c.color, 0f));
        }
        NotifyIcons.badge(g, c.icon, bx, by, r * pop, c.color, a);
        if ("STAR".equals(c.anim) && age < 1100) {
            float p = easeOut(age / 1100f);
            for (int i = 0; i < 4; i++) {
                double ang = i * Math.PI / 2 + 0.6;
                float rr = r * (1.2f + 1.3f * p);
                NotifyIcons.sparkle(g, bx + (float) Math.cos(ang) * rr, by + (float) Math.sin(ang) * rr, 3.2f * (1f - p) + 0.6f, Gfx.fade(0xFFFFE9A6, a * (1f - p)));
            }
        }
    }

    private static void countPill(GuiGraphics g, Card c, float rx, float ty, float a) {
        if (c.cnt <= 1) return;
        String s = "x" + Math.min(99, c.cnt);
        float tw = Gfx.width(s, 6.6f, false) + 8;
        Gfx.rrect(g, rx - tw, ty, tw, 11, 5, Gfx.fade(Gfx.mixArgb(0xFF1A1C21, c.color, 0.35f), a));
        Gfx.text(g, s, rx - tw / 2f, ty + 8, 6.6f, Gfx.fade(0xFFFFFFFF, a), 1);
    }

    private static void timeBar(GuiGraphics g, Card c, float x, float y, float w, long age, float a) {
        float left = Math.max(0f, 1f - age / (float) c.dur);
        Gfx.bar(g, x, y, w, 2f, left, Gfx.fade(0x22FFFFFF, a), Gfx.fade(c.color, a * 0.85f));
    }

    private static void actionChip(GuiGraphics g, Card c, float x, float y, float a) {
        String lab = "[H] " + c.actLabel;
        float tw = Gfx.width(lab, 6.6f, false) + 12;
        Gfx.rrect(g, x, y, tw, 11, 5, Gfx.fade(Gfx.mixArgb(0xFF1A1C21, c.color, 0.5f), a));
        Gfx.text(g, lab, x + tw / 2f, y + 8, 6.6f, Gfx.fade(0xFFFFFFFF, a), 1);
    }

    private static void drawSide(GuiGraphics g, Card c, long age, float a, float flash) {
        frame(g, c, c.w, c.h, 12, age, a, flash);
        Gfx.scrim(g, 25, c.h / 2f, 28, c.h / 2f - 3, Gfx.fade(Gfx.fade(c.color, 0.16f), a));
        if (age < 760) {
            float p = easeOut(age / 760f);
            float sx = 8 + (c.w - 30) * p;
            float x1 = Math.min(c.w - 8, sx + 14);
            float x0 = Math.max(8, sx);
            if (x1 > x0) Gfx.poly(g, new float[] {x0, 5, x1, 5, Math.max(8, x1 - 6), c.h - 5, Math.max(8, x0 - 6), c.h - 5}, Gfx.fade(0x14FFFFFF, a * (1f - p)));
        }
        float r = c.slim ? 9f : 11f;
        badge(g, c, 25, c.slim ? c.h / 2f : 21f, r, age, a);
        float tx = 46;
        Gfx.text(g, NotifyUi.clip(c.title, 8.8f, c.w - tx - 12 - (c.cnt > 1 ? 26 : 0)), tx, c.slim ? 13 : 16, 8.8f, Gfx.fade(TXT, a), 0);
        float ty = c.slim ? 23 : 27;
        if (c.big != null) {
            float pp = Math.min(1f, age / 520f);
            Gfx.text(g, c.big, tx, ty + 12, 15f * (0.86f + 0.14f * easeOutBack(pp)), Gfx.fade(c.color, a), 0, true, 0);
            ty += 14;
        }
        for (String l : c.lines) {
            Gfx.text(g, l, tx, ty, 7.6f, Gfx.fade(MUTED, a), 0);
            ty += 9;
        }
        countPill(g, c, c.w - 9, 6, a);
        if (!c.actLabel.isEmpty()) actionChip(g, c, tx, c.h - 19, a);
        timeBar(g, c, 14, c.h - 6, c.w - 28, age, a);
    }

    private static void drawBanner(GuiGraphics g, Card c, long age, float a, float flash) {
        frame(g, c, c.w, c.h, 14, age, a, flash);
        Gfx.rrect(g, 9, 9, 3, c.h - 18, 1, Gfx.fade(c.color, a));
        badge(g, c, 34, c.h / 2f, 13f, age, a);
        float tx = 58;
        Gfx.text(g, NotifyUi.clip(c.title, 10f, c.w - tx - 18), tx, 18, 10f, Gfx.fade(TXT, a), 0, true, 0f);
        float ty = 29;
        for (String l : c.lines) {
            Gfx.text(g, l, tx, ty, 7.8f, Gfx.fade(MUTED, a), 0);
            ty += 9;
        }
        if (!c.actLabel.isEmpty()) actionChip(g, c, c.w - 14 - (Gfx.width("[H] " + c.actLabel, 6.6f, false) + 12), 9, a);
        countPill(g, c, c.w - 10, c.h - 17, a);
        timeBar(g, c, 16, c.h - 6, c.w - 32, age, a);
    }

    private static void drawCenter(GuiGraphics g, Card c, long age, float a, float flash) {
        Gfx.rrect(g, -6000, -6000, 12000, 12000, 0, Gfx.fade(0x33000000, a * 0.6f));
        frame(g, c, c.w, c.h, 16, age, a, flash);
        Gfx.scrim(g, c.w / 2f, 38, 70, 36, Gfx.fade(Gfx.fade(c.color, 0.20f), a));
        badge(g, c, c.w / 2f, 38, 20f, age, a);
        Gfx.text(g, NotifyUi.clip(c.title, 12f, c.w - 36), c.w / 2f, 78, 12f, Gfx.fade(TXT, a), 1, true, 0f);
        float ty = 92;
        if (c.big != null) {
            Gfx.text(g, c.big, c.w / 2f, ty + 12, 17f, Gfx.fade(c.color, a), 1, true, 0);
            ty += 20;
        }
        for (String l : c.lines) {
            Gfx.text(g, l, c.w / 2f, ty, 8f, Gfx.fade(MUTED, a), 1);
            ty += 10;
        }
        if (!c.actLabel.isEmpty()) {
            String lab = "[H] " + c.actLabel;
            float tw = Gfx.width(lab, 7f, false) + 18;
            Gfx.rrect(g, c.w / 2f - tw - 4, c.h - 26, tw, 14, 6, Gfx.fade(Gfx.mixArgb(0xFF1A1C21, c.color, 0.55f), a));
            Gfx.text(g, lab, c.w / 2f - tw / 2f - 4, c.h - 16, 7f, Gfx.fade(0xFFFFFFFF, a), 1);
            Gfx.rrect(g, c.w / 2f + 4, c.h - 26, 56, 14, 6, Gfx.fade(0xFF2A2E36, a));
            Gfx.text(g, "[G] ÎNCHIDE", c.w / 2f + 32, c.h - 16, 7f, Gfx.fade(MUTED, a), 1);
        } else {
            Gfx.text(g, "[G] ÎNCHIDE", c.w / 2f, c.h - 12, 6.6f, Gfx.fade(0xFF6D6B66, a), 1);
        }
        countPill(g, c, c.w - 12, 10, a);
        timeBar(g, c, 22, c.h - 5, c.w - 44, age, a);
    }

    private static void drawPill(GuiGraphics g, Card c, long age, float a) {
        frame(g, c, c.w, c.h, 10, age, a, 0f);
        badge(g, c, 12, c.h / 2f, 7f, age, a);
        Gfx.text(g, c.lines.isEmpty() ? c.title : c.lines.get(0), 24, 13.2f, 7.8f, Gfx.fade(TXT, a), 0);
        countPill(g, c, c.w - 6, 4.5f, a);
    }
}
