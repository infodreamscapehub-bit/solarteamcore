package ro.solarstudios.flowcity.tablet;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import ro.solarstudios.flowcity.client.ui.Gfx;

/** Aplicatiile interne FLOWPAD OS: Calculator, Calendar, Note, Ceas, Vremea, Setari. Starea lor ramane cat timp ruleaza jocul. */
final class FlowPadAppsUi {
    private FlowPadAppsUi() {}

    static final int TEXT = 0xFFEDEFF3;
    static final int MUTED = 0xFF9AA3B0;
    static final int FAINT = 0xFF626B78;
    static final int ACC = 0xFF4DA3FF;
    static final int CARD = 0xFF181D26;
    static final int CARD2 = 0xFF222936;

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ Calculator

    private static String cCur = "0";
    private static String cExpr = "";
    private static double cAcc;
    private static char cOp;
    private static boolean cNew = true;
    private static final List<String> HISTORY = new ArrayList<>();

    private static String fmt(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e12) return String.valueOf((long) d);
        String s = String.format(java.util.Locale.ROOT, "%.8f", d);
        while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static double num(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void apply() {
        double b = num(cCur);
        String left = fmt(cAcc) + " " + cOp + " " + fmt(b);
        switch (cOp) {
            case '+': cAcc += b; break;
            case '-': cAcc -= b; break;
            case 'x': cAcc *= b; break;
            case '/':
                if (b == 0) {
                    cCur = "Eroare";
                    cOp = 0;
                    cExpr = "";
                    cNew = true;
                    cAcc = 0;
                    return;
                }
                cAcc /= b;
                break;
            default: return;
        }
        cCur = fmt(cAcc);
        HISTORY.add(0, left + " = " + cCur);
        while (HISTORY.size() > 8) HISTORY.remove(HISTORY.size() - 1);
    }

    static void calcPress(String k) {
        if ("Eroare".equals(cCur) && !"C".equals(k)) cCur = "0";
        switch (k) {
            case "C":
                cCur = "0";
                cExpr = "";
                cAcc = 0;
                cOp = 0;
                cNew = true;
                return;
            case "+/-":
                if (!"0".equals(cCur)) cCur = cCur.startsWith("-") ? cCur.substring(1) : "-" + cCur;
                return;
            case "%":
                cCur = fmt(num(cCur) / 100.0);
                cNew = true;
                return;
            case "<":
                if (!cNew && cCur.length() > 1) cCur = cCur.substring(0, cCur.length() - 1);
                else cCur = "0";
                if ("-".equals(cCur)) cCur = "0";
                return;
            case ".":
                if (cNew) {
                    cCur = "0.";
                    cNew = false;
                } else if (!cCur.contains(".")) cCur += ".";
                return;
            case "=":
                if (cOp != 0) apply();
                cOp = 0;
                cExpr = "";
                cNew = true;
                return;
            case "+":
            case "-":
            case "x":
            case "/":
                if (cOp != 0 && !cNew) apply();
                else cAcc = num(cCur);
                cOp = k.charAt(0);
                cExpr = fmt(cAcc) + " " + k;
                cNew = true;
                return;
            default:
                if (cNew || "0".equals(cCur)) {
                    cCur = k;
                    cNew = false;
                } else if (cCur.length() < 14) cCur += k;
        }
    }

    static boolean calcChar(char c) {
        if (c >= '0' && c <= '9') calcPress(String.valueOf(c));
        else if (c == '.' || c == ',') calcPress(".");
        else if (c == '+' || c == '-' || c == '/') calcPress(String.valueOf(c));
        else if (c == '*' || c == 'x') calcPress("x");
        else if (c == '=') calcPress("=");
        else if (c == '%') calcPress("%");
        else if (c == 'c' || c == 'C') calcPress("C");
        else return false;
        return true;
    }

    static void calc(FlowPadScreen s, GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        String[][] keys = {{"C", "+/-", "%", "/"}, {"7", "8", "9", "x"}, {"4", "5", "6", "-"}, {"1", "2", "3", "+"}, {"0", ".", "<", "="}};
        int gap = 5;
        int bs = Math.min((h - 60 - gap * 4) / 5, (w * 6 / 10 - gap * 3) / 4);
        bs = Math.max(18, bs);
        int gw = bs * 4 + gap * 3;
        int gx = x + 16;
        int gy = y + h - 12 - (bs * 5 + gap * 4);
        Gfx.text(ms, cExpr, gx + gw, gy - 34, 7.4f, MUTED, 2, false, 0.3f);
        float size = cCur.length() > 10 ? 14f : (cCur.length() > 7 ? 18f : 24f);
        Gfx.text(ms, cCur, gx + gw, gy - 8, size, TEXT, 2, true, 0.4f);
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 4; c++) {
                final String k = keys[r][c];
                int bx = gx + c * (bs + gap);
                int by = gy + r * (bs + gap);
                boolean op = c == 3;
                boolean fn = r == 0 && c < 3;
                int bg = op ? 0xFFFF9F0A : (fn ? 0xFFA5ABB5 : 0xFF2C3240);
                if (in(mx, my, bx, by, bs, bs)) bg = Gfx.mixArgb(bg, 0xFFFFFFFF, 0.14f);
                Gfx.rrect(ms, bx, by, bs, bs, bs / 2f, bg);
                Gfx.text(ms, k, bx + bs / 2f, by + bs / 2f + 3.4f, k.length() > 1 ? 8f : 10f, fn ? 0xFF101216 : TEXT, 1, true, 0.2f);
                s.zone(bx, by, bs, bs, () -> calcPress(k));
            }
        }
        // istoric
        int hx = gx + gw + 24;
        int hw = x + w - 16 - hx;
        if (hw > 80) {
            Gfx.text(ms, "ISTORIC", hx, y + 22, 7f, FAINT, 0, true, 1.2f);
            if (HISTORY.isEmpty()) Gfx.text(ms, "Nicio operatie inca.", hx, y + 40, 7.4f, FAINT, 0, false, 0f);
            for (int i = 0; i < HISTORY.size(); i++) Gfx.text(ms, HISTORY.get(i), hx, y + 40 + i * 14, 7.6f, i == 0 ? TEXT : MUTED, 0, false, 0.1f);
            s.btn(ms, "STERGE ISTORIC", hx, y + h - 30, Math.min(hw, 110), 18, mx, my, !HISTORY.isEmpty(), MUTED, HISTORY::clear);
        }
    }

    // ------------------------------------------------------------------ Calendar

    private static final String[] MONTHS = {"Ianuarie", "Februarie", "Martie", "Aprilie", "Mai", "Iunie", "Iulie", "August", "Septembrie", "Octombrie", "Noiembrie", "Decembrie"};
    private static final String[] DOW = {"Lu", "Ma", "Mi", "Jo", "Vi", "Sa", "Du"};
    private static int calYear = LocalDate.now().getYear();
    private static int calMonth = LocalDate.now().getMonthValue();
    static String selDay = LocalDate.now().toString();

    static void selectDay(String key, FlowPadScreen s) {
        selDay = key;
        String v = FlowPadPrefs.days.getOrDefault(key, "");
        s.dayField.setValue(v);
    }

    static void calendar(FlowPadScreen s, GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        int gw = Math.min(w * 6 / 10, 300);
        int gx = x + 16;
        int cell = Math.max(20, (gw - 4) / 7);
        Gfx.text(ms, MONTHS[calMonth - 1] + " " + calYear, gx, y + 22, 11f, TEXT, 0, true, 0.3f);
        s.btn(ms, "<", gx + cell * 7 - 50, y + 8, 22, 18, mx, my, true, TEXT, () -> {
            calMonth--;
            if (calMonth < 1) {
                calMonth = 12;
                calYear--;
            }
        });
        s.btn(ms, ">", gx + cell * 7 - 24, y + 8, 22, 18, mx, my, true, TEXT, () -> {
            calMonth++;
            if (calMonth > 12) {
                calMonth = 1;
                calYear++;
            }
        });
        for (int i = 0; i < 7; i++) Gfx.text(ms, DOW[i], gx + i * cell + cell / 2f, y + 44, 7f, i >= 5 ? 0xFFE8574D : FAINT, 1, true, 0.6f);
        YearMonth ym = YearMonth.of(calYear, calMonth);
        int first = LocalDate.of(calYear, calMonth, 1).getDayOfWeek().getValue() - 1;
        String today = LocalDate.now().toString();
        for (int d = 1; d <= ym.lengthOfMonth(); d++) {
            int idx = first + d - 1;
            int cx = gx + (idx % 7) * cell;
            int cy = y + 52 + (idx / 7) * (cell - 2);
            final String key = LocalDate.of(calYear, calMonth, d).toString();
            boolean sel = key.equals(selDay);
            boolean td = key.equals(today);
            boolean hv = in(mx, my, cx, cy, cell - 2, cell - 4);
            Gfx.rrect(ms, cx + 1, cy, cell - 2, cell - 4, 6f, sel ? ACC : (hv ? CARD2 : (td ? 0xFF2A3446 : CARD)));
            Gfx.text(ms, String.valueOf(d), cx + cell / 2f, cy + (cell - 4) / 2f + 3f, 8f, sel ? 0xFF0A1220 : (td ? ACC : TEXT), 1, true, 0f);
            String note = FlowPadPrefs.days.get(key);
            if (note != null && !note.isEmpty()) Gfx.disc(ms, cx + cell / 2f, cy + cell - 8, 1.5f, sel ? 0xFF0A1220 : 0xFFF2C94C);
            s.zone(cx + 1, cy, cell - 2, cell - 4, () -> selectDay(key, s));
        }
        // ziua aleasa
        int rx = gx + cell * 7 + 24;
        int rw = x + w - 16 - rx;
        if (rw > 90) {
            LocalDate sd = LocalDate.parse(selDay);
            Gfx.text(ms, sd.getDayOfMonth() + " " + MONTHS[sd.getMonthValue() - 1], rx, y + 22, 11f, TEXT, 0, true, 0.3f);
            Gfx.text(ms, String.valueOf(sd.getYear()), rx, y + 36, 7.4f, MUTED, 0, false, 0.2f);
            Gfx.text(ms, "NOTITA ZILEI", rx, y + 62, 7f, FAINT, 0, true, 1.2f);
            s.fieldBox(ms, s.dayField, rx, y + 68, rw, 18, mx, my);
            Gfx.text(ms, "Se salveaza automat pe acest calculator.", rx, y + 100, 6.6f, FAINT, 0, false, 0f);
            s.btn(ms, "AZI", rx, y + h - 30, 60, 18, mx, my, true, ACC, () -> {
                LocalDate n = LocalDate.now();
                calYear = n.getYear();
                calMonth = n.getMonthValue();
                selectDay(n.toString(), s);
            });
        }
    }

    // ------------------------------------------------------------------ Note

    static void addNote(FlowPadScreen s) {
        String t = s.noteField.getValue().trim();
        if (t.isEmpty()) return;
        if (FlowPadPrefs.notes.size() >= 40) {
            s.say("Maxim 40 de notite.");
            return;
        }
        FlowPadPrefs.notes.add(0, t);
        FlowPadPrefs.touch();
        s.noteField.setValue("");
    }

    static void notes(FlowPadScreen s, GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        int fw = w - 32 - 84;
        s.fieldBox(ms, s.noteField, x + 16, y + 12, fw, 20, mx, my);
        s.btn(ms, "ADAUGA", x + 16 + fw + 8, y + 12, 76, 20, mx, my, true, ACC, () -> addNote(s));
        Gfx.text(ms, FlowPadPrefs.notes.size() + " notite", x + 16, y + 50, 7f, FAINT, 0, true, 1f);
        int ry = y + 58;
        int rh = 22;
        int rows = Math.max(1, (y + h - 8 - ry) / (rh + 3));
        s.notesScroll = Math.max(0, Math.min(s.notesScroll, Math.max(0, FlowPadPrefs.notes.size() - rows)));
        if (FlowPadPrefs.notes.isEmpty()) Gfx.text(ms, "Scrie ceva mai sus si apasa Enter.", x + 16, ry + 14, 7.6f, FAINT, 0, false, 0f);
        for (int i = 0; i < rows && i + s.notesScroll < FlowPadPrefs.notes.size(); i++) {
            final int idx = i + s.notesScroll;
            int yy = ry + i * (rh + 3);
            Gfx.rrect(ms, x + 16, yy, w - 32, rh, 7f, CARD);
            Gfx.rrect(ms, x + 16, yy + 4, 3, rh - 8, 1.5f, 0xFFF2C94C);
            Gfx.text(ms, s.clip(FlowPadPrefs.notes.get(idx), 7.8f, w - 32 - 50), x + 28, yy + 14.5f, 7.8f, TEXT, 0, false, 0f);
            boolean hv = in(mx, my, x + w - 16 - 24, yy, 24, rh);
            Gfx.text(ms, "x", x + w - 16 - 12, yy + 14.5f, 9f, hv ? 0xFFE8574D : FAINT, 1, true, 0f);
            s.zone(x + w - 16 - 24, yy, 24, rh, () -> {
                FlowPadPrefs.notes.remove(idx);
                FlowPadPrefs.touch();
            });
        }
    }

    // ------------------------------------------------------------------ Ceas

    private static boolean swRun;
    private static long swStart;
    private static long swAcc;
    private static boolean tmRun;
    private static long tmEnd;
    private static long tmSet = 60_000L;
    private static boolean tmDone;

    private static String mmss(long ms, boolean cs) {
        long t = Math.max(0, ms);
        String b = String.format("%02d:%02d", t / 60000, (t / 1000) % 60);
        return cs ? b + String.format(".%02d", (t % 1000) / 10) : b;
    }

    static void clock(FlowPadScreen s, GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        long now = System.currentTimeMillis();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        String t = String.format("%02d:%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE), cal.get(java.util.Calendar.SECOND));
        int lw = w / 2 - 24;
        Gfx.text(ms, t, x + 20, y + 52, 34f, TEXT, 0, true, 0.6f);
        Gfx.text(ms, FlowPadScreen.dateStr(false), x + 22, y + 70, 8.4f, MUTED, 0, false, 0.3f);
        Minecraft mc = Minecraft.getInstance();
        Gfx.text(ms, "ORA DIN JOC  " + FlowPadScreen.gameTime(mc), x + 22, y + 92, 8f, ACC, 0, true, 0.8f);
        // cronometru
        long sw = swAcc + (swRun ? now - swStart : 0);
        int cy = y + 112;
        Gfx.rrect(ms, x + 16, cy, lw, 88, 12f, CARD);
        Gfx.text(ms, "CRONOMETRU", x + 28, cy + 16, 7f, FAINT, 0, true, 1.2f);
        Gfx.text(ms, mmss(sw, true), x + 28, cy + 48, 22f, TEXT, 0, true, 0.4f);
        int bw = (lw - 36) / 2;
        s.btn(ms, swRun ? "OPRESTE" : "PORNESTE", x + 28, cy + 60, bw, 20, mx, my, true, swRun ? 0xFFE8574D : 0xFF34C759, () -> {
            if (swRun) {
                swAcc += System.currentTimeMillis() - swStart;
                swRun = false;
            } else {
                swStart = System.currentTimeMillis();
                swRun = true;
            }
        });
        s.btn(ms, "RESETEAZA", x + 28 + bw + 8, cy + 60, bw, 20, mx, my, true, MUTED, () -> {
            swRun = false;
            swAcc = 0;
        });
        // temporizator
        int tx = x + 16 + lw + 16;
        int tw = x + w - 16 - tx;
        if (tmRun && now >= tmEnd) {
            tmRun = false;
            tmDone = true;
            FlowSounds.play("notify", 1.0F);
        }
        long left = tmRun ? tmEnd - now : tmSet;
        Gfx.rrect(ms, tx, y + 20, tw, 180, 12f, CARD);
        Gfx.text(ms, "TEMPORIZATOR", tx + 14, y + 36, 7f, FAINT, 0, true, 1.2f);
        Gfx.text(ms, tmDone ? "Timp expirat!" : mmss(left, false), tx + 14, y + 72, tmDone ? 18f : 26f, tmDone ? 0xFFE8574D : TEXT, 0, true, 0.4f);
        int pw2 = (tw - 28 - 12) / 3;
        long[] pre = {60_000L, 300_000L, 600_000L};
        String[] pl = {"1 min", "5 min", "10 min"};
        for (int i = 0; i < 3; i++) {
            final long v = pre[i];
            s.btn(ms, pl[i], tx + 14 + i * (pw2 + 6), y + 88, pw2, 18, mx, my, !tmRun, TEXT, () -> {
                tmSet = v;
                tmDone = false;
            });
        }
        s.btn(ms, tmRun ? "OPRESTE" : "PORNESTE", tx + 14, y + 116, tw - 28, 22, mx, my, true, tmRun ? 0xFFE8574D : 0xFF34C759, () -> {
            if (tmRun) {
                tmSet = Math.max(1000, tmEnd - System.currentTimeMillis());
                tmRun = false;
            } else {
                tmDone = false;
                tmEnd = System.currentTimeMillis() + tmSet;
                tmRun = true;
            }
        });
        Gfx.text(ms, "Alarma se aude doar cat tableta este deschisa.", tx + 14, y + 156, 6.2f, FAINT, 0, false, 0f);
    }

    // ------------------------------------------------------------------ Vremea

    static int weatherCond(Minecraft mc) {
        if (mc.level == null) return 0;
        if (mc.level.isThundering()) return 3;
        if (mc.level.isRaining()) {
            net.minecraft.world.level.biome.Biome b = mc.player == null ? null : mc.level.getBiome(mc.player.blockPosition()).value();
            if (b != null && b.getPrecipitationAt(mc.player.blockPosition()) == net.minecraft.world.level.biome.Biome.Precipitation.SNOW) return 4;
            return 2;
        }
        long t = mc.level.getDayTime() % 24000L;
        return t >= 13000L && t < 23000L ? 1 : 0;
    }

    static final String[] COND = {"Senin", "Noapte senina", "Ploaie", "Furtuna", "Ninsoare"};

    static void weatherGlyph(GuiGraphics ms, float cx, float cy, int cond, float k) {
        int white = 0xFFF2F6FB;
        if (cond == 0) {
            Gfx.disc(ms, cx, cy, 11f * k, 0xFFFFC83D);
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(i * 45);
                Gfx.line(ms, cx + (float) Math.cos(a) * 15f * k, cy + (float) Math.sin(a) * 15f * k, cx + (float) Math.cos(a) * 19f * k, cy + (float) Math.sin(a) * 19f * k, 2f * k, 0xFFFFC83D);
            }
            return;
        }
        if (cond == 1) {
            Gfx.disc(ms, cx, cy, 12f * k, 0xFFE9EDF5);
            Gfx.disc(ms, cx + 6f * k, cy - 3f * k, 10f * k, 0xFF141B2B);
            return;
        }
        int cc = cond == 3 ? 0xFF8B94A6 : (cond == 2 ? 0xFFB8C2D2 : white);
        Gfx.rrect(ms, cx - 16f * k, cy - 4f * k, 32f * k, 14f * k, 7f * k, cc);
        Gfx.disc(ms, cx - 5f * k, cy - 7f * k, 9f * k, cc);
        Gfx.disc(ms, cx + 5f * k, cy - 5f * k, 7f * k, cc);
        if (cond == 2 || cond == 3) for (int i = 0; i < 3; i++) Gfx.line(ms, cx - 9f * k + i * 9f * k, cy + 13f * k, cx - 11f * k + i * 9f * k, cy + 20f * k, 1.8f * k, 0xFF5AB0F5);
        if (cond == 3) Gfx.poly(ms, new float[] {cx + 1f * k, cy + 10f * k, cx - 4f * k, cy + 19f * k, cx + 0.5f * k, cy + 19f * k, cx - 2f * k, cy + 26f * k, cx + 6f * k, cy + 15f * k, cx + 1.5f * k, cy + 15f * k}, 0xFFFFD84D);
        if (cond == 4) for (int i = 0; i < 3; i++) Gfx.disc(ms, cx - 9f * k + i * 9f * k, cy + 16f * k + (i % 2) * 4f * k, 1.8f * k, white);
    }

    static void weather(FlowPadScreen s, GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        int cond = weatherCond(mc);
        int top = new int[] {0xFF3C93E6, 0xFF101A33, 0xFF4A5666, 0xFF2A303C, 0xFF7E96B0}[cond];
        int bot = new int[] {0xFF1B5FB5, 0xFF080C1A, 0xFF2B323F, 0xFF14171E, 0xFF485B73}[cond];
        int bw = Math.min(w - 32, 420);
        int bx = x + (w - bw) / 2;
        Gfx.rrect(ms, bx, y + 10, bw, h - 22, 16f, top, bot);
        weatherGlyph(ms, bx + 62, y + 70, cond, 2.2f);
        Gfx.text(ms, COND[cond], bx + 120, y + 62, 18f, TEXT, 0, true, 0.3f);
        Gfx.text(ms, "Ora din joc  " + FlowPadScreen.gameTime(mc), bx + 121, y + 80, 8.4f, 0xCCFFFFFF, 0, false, 0.3f);
        String biome = "-";
        if (mc.level != null && mc.player != null) {
            java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>> k = mc.level.getBiome(mc.player.blockPosition()).unwrapKey();
            if (k.isPresent()) biome = k.get().location().getPath().replace('_', ' ');
        }
        long day = mc.level == null ? 0 : mc.level.getDayTime() / 24000L + 1;
        String[] rows = {"Biom", biome, "Ziua din joc", String.valueOf(day), "Faza lunii", mc.level == null ? "-" : (mc.level.getMoonPhase() + 1) + " / 8"};
        for (int i = 0; i < 3; i++) {
            int ry = y + 112 + i * 34;
            Gfx.rrect(ms, bx + 14, ry, bw - 28, 28, 9f, 0x33000000);
            Gfx.text(ms, rows[i * 2], bx + 26, ry + 18, 8f, 0xCCFFFFFF, 0, false, 0.2f);
            Gfx.text(ms, rows[i * 2 + 1], bx + bw - 26, ry + 18, 8.4f, TEXT, 2, true, 0.2f);
        }
    }

    // ------------------------------------------------------------------ Setari

    static void settings(FlowPadScreen s, GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        int lw = Math.min(w / 2 - 24, 250);
        Gfx.text(ms, "FUNDAL", x + 16, y + 20, 7f, FAINT, 0, true, 1.2f);
        int th = 54;
        int tw = (lw - 8) / 2;
        for (int i = 0; i < 6; i++) {
            final int wi = i;
            int tx = x + 16 + (i % 2) * (tw + 8);
            int ty = y + 28 + (i / 2) * (th + 8);
            boolean sel = FlowPadPrefs.wall == i;
            Gfx.rrect(ms, tx - 1.5f, ty - 1.5f, tw + 3, th + 3, 9f, sel ? ACC : 0xFF2B323D);
            FlowPadScreen.paintWall(ms, i, tx, ty, tw, th, 7f);
            Gfx.text(ms, FlowPadScreen.WALL_NAMES[i], tx + 8, ty + th - 8, 7f, TEXT, 0, true, 0.3f);
            s.zone(tx, ty, tw, th, () -> {
                FlowPadPrefs.wall = wi;
                FlowPadPrefs.touch();
            });
        }
        int rx = x + 16 + lw + 24;
        int rw = x + w - 16 - rx;
        if (rw < 100) return;
        Gfx.text(ms, "AFISAJ SI SUNET", rx, y + 20, 7f, FAINT, 0, true, 1.2f);
        Gfx.text(ms, "Luminozitate", rx, y + 42, 8f, TEXT, 0, false, 0.2f);
        s.slider(ms, 0, rx, y + 50, rw, mx, my);
        Gfx.text(ms, "Volum sunete", rx, y + 78, 8f, TEXT, 0, false, 0.2f);
        s.slider(ms, 1, rx, y + 86, rw, mx, my);
        s.toggle(ms, "Iconite mari", rx, y + 108, rw, FlowPadPrefs.bigIcons, mx, my, () -> {
            FlowPadPrefs.bigIcons = !FlowPadPrefs.bigIcons;
            FlowPadPrefs.touch();
        });
        s.toggle(ms, "Widget-uri pe ecranul principal", rx, y + 132, rw, FlowPadPrefs.widgets, mx, my, () -> {
            FlowPadPrefs.widgets = !FlowPadPrefs.widgets;
            FlowPadPrefs.touch();
        });
        s.btn(ms, "RESETEAZA ARANJAREA", rx, y + 160, rw, 20, mx, my, true, MUTED, () -> {
            FlowPadPrefs.order.clear();
            FlowPadPrefs.dock.clear();
            FlowPadPrefs.touch();
            s.say("Aranjarea a fost resetata.");
        });
        Gfx.text(ms, "FLOWPAD OS 1.0  -  setarile se salveaza pe acest calculator", rx, y + h - 14, 6.4f, FAINT, 0, false, 0f);
    }
}
