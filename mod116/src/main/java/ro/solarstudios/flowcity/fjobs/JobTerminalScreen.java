package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Terminal general al joburilor de colectare: rang si XP, venituri, o statistica, informatii si butoane (decontare, navigare, predare). Cod propriu, machetare dupa terminalele EGK. */
public final class JobTerminalScreen extends FlowScreen {
    private static final int SLATE = 0xFF94A3B8;
    private static final int SLATE_D = 0xFF64748B;
    private static final int GOLD = 0xFFFFA500;
    private static JobTerminalScreen current;
    private String title = "Terminal";
    private String stat2Label = "";
    private String stat2Value = "";
    private int level;
    private long xp;
    private long xpNeed = 100;
    private double earned;
    private final java.util.List<String[]> infos = new java.util.ArrayList<>();
    private final java.util.List<Object[]> buttons = new java.util.ArrayList<>();

    public JobTerminalScreen(JsonObject d) {
        super("Terminal", 560, 300);
        apply(d);
    }

    private static String str(JsonObject d, String k, String def) {
        return d.has(k) && !d.get(k).isJsonNull() ? d.get(k).getAsString() : def;
    }

    private static double dd(JsonObject d, String k) {
        return d.has(k) ? d.get(k).getAsDouble() : 0;
    }

    private void apply(JsonObject d) {
        title = str(d, "title", "Terminal");
        stat2Label = str(d, "stat2Label", "");
        stat2Value = str(d, "stat2Value", "");
        level = (int) dd(d, "level");
        xp = (long) dd(d, "xp");
        xpNeed = Math.max(1, (long) dd(d, "xpNeed"));
        earned = dd(d, "earned");
        infos.clear();
        buttons.clear();
        if (d.has("infos") && d.get("infos").isJsonArray()) {
            for (JsonElement e : d.getAsJsonArray("infos")) {
                if (e.isJsonObject()) infos.add(new String[] {str(e.getAsJsonObject(), "h", ""), str(e.getAsJsonObject(), "b", "")});
            }
        }
        if (d.has("buttons") && d.get("buttons").isJsonArray()) {
            for (JsonElement e : d.getAsJsonArray("buttons")) {
                if (!e.isJsonObject()) continue;
                JsonObject b = e.getAsJsonObject();
                buttons.add(new Object[] {str(b, "act", ""), str(b, "label", ""), !b.has("on") || b.get("on").getAsBoolean()});
            }
        }
    }

    public static void open(JsonObject d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof JobTerminalScreen && current != null) {
            current.apply(d);
            return;
        }
        if (mc.screen == null) {
            current = new JobTerminalScreen(d);
            mc.setScreen(current);
        }
    }

    @Override
    public void onClose() {
        current = null;
        super.onClose();
    }

    @Override
    protected boolean framed() {
        return false;
    }

    private static void op(String act) {
        JsonObject o = new JsonObject();
        o.addProperty("act", act);
        FJobsClient.requestOp(o);
    }

    private static void border(GuiGraphics ms, float x, float y, float w, float h, int c) {
        Gfx.rrect(ms, x, y, w, 1, 0, c);
        Gfx.rrect(ms, x, y + h - 1, w, 1, 0, c);
        Gfx.rrect(ms, x, y, 1, h, 0, c);
        Gfx.rrect(ms, x + w - 1, y, 1, h, 0, c);
    }

    private static void t(GuiGraphics ms, String s, float x, float y, float scale, int color, int align) {
        Gfx.text(ms, s, x, y + scale * 9f, scale * 13f, color, align);
    }

    private static String rank(int lv) {
        return lv >= 20 ? "Maistru" : lv >= 10 ? "Specialist" : lv >= 5 ? "Experimentat" : "Incepator";
    }

    private static String lei(double v) {
        return String.format(java.util.Locale.US, "%,.2f", v).replace(',', 'X').replace('.', ',').replace('X', '.') + " Lei";
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        Ui.rect(ms, 0, 0, width, height, 0xA0050A14);
        float x = px;
        float y = py;
        Gfx.rrect(ms, x, y, pw, ph, 8, 0xEE0F172A, 0xFA050A1A);
        border(ms, x, y, pw, ph, 0x22FFFFFF);
        Gfx.rrect(ms, x + 12, y + 8, 28, 28, 7, 0x1AFFA500);
        border(ms, x + 12, y + 8, 28, 28, 0x33F59E0B);
        Gfx.rrect(ms, x + 19, y + 15, 14, 14, 2, 0xFFF59E0B);
        Gfx.rrect(ms, x + 25, y + 15, 2, 14, 0, 0xFF3A2A08);
        t(ms, "SISTEM TERMINAL JOB", x + 46, y + 11, 0.44f, GOLD, 0);
        t(ms, title, x + 46, y + 21, 0.85f, 0xFFFFFFFF, 0);
        boolean hc = Ui.in(mx, my, (int) (x + pw - 56), (int) (y + 12), 44, 24);
        Gfx.rrect(ms, x + pw - 56, y + 12, 44, 24, 5, hc ? 0x33EF4444 : 0x140F172A);
        border(ms, x + pw - 56, y + 12, 44, 24, hc ? 0x40EF4444 : 0x1AFFFFFF);
        t(ms, "x", x + pw - 34, y + 15, 1.3f, hc ? 0xFFF87171 : SLATE, 1);
        hit((int) (x + pw - 56), (int) (y + 12), 44, 24, this::onClose);
        Gfx.rrect(ms, x + 12, y + 44, pw - 24, 1, 0, 0x221E293B);
        float bx = x + 12;
        float by = y + 50;
        Gfx.rrect(ms, bx, by, 312, 66, 6, 0x14FFFFFF);
        border(ms, bx, by, 312, 66, 0x0DFFFFFF);
        t(ms, "Rang si Experienta", bx + 10, by + 6, 0.65f, SLATE, 0);
        t(ms, "(" + rank(level) + ")", bx + 10, by + 18, 0.85f, GOLD, 0);
        t(ms, "NIVEL " + level, bx + 302, by + 8, 0.8f, 0xFFFFFFFF, 2);
        t(ms, xp + " / " + xpNeed + " XP", bx + 302, by + 20, 0.5f, SLATE_D, 2);
        Gfx.rrect(ms, bx + 10, by + 44, 292, 8, 4, 0xFF020617);
        float f = Math.min(1f, xp / (float) xpNeed);
        if (f > 0.01f) Gfx.rrect(ms, bx + 10, by + 44, 292 * f, 8, 4, 0xFFF59E0B, 0xFFFFA500);
        stat(ms, bx, y + 124, "DE DECONTAT", lei(earned), "Banii strans in tura", 0xFF10B981, 0xFF34D399);
        stat(ms, bx + 160, y + 124, stat2Label, stat2Value, "In tura asta", 0xFFF59E0B, 0xFFFBBF24);
        Gfx.rrect(ms, bx, y + 180, 312, 108, 6, 0x14FFFFFF);
        border(ms, bx, y + 180, 312, 108, 0x0DFFFFFF);
        Gfx.rrect(ms, bx + 10, y + 188, 12, 14, 2, 0xFF8B5CF6);
        t(ms, "INFORMATII & ATRIBUTII JOB", bx + 26, y + 190, 0.58f, GOLD, 0);
        float iy = y + 208;
        for (int i = 0; i < infos.size() && i < 3; i++) {
            Gfx.disc(ms, bx + 13, iy + 5, 2, 0xFF8B5CF6);
            t(ms, infos.get(i)[0], bx + 20, iy, 0.5f, 0xFFE2E8F0, 0);
            t(ms, infos.get(i)[1], bx + 20, iy + 10, 0.44f, SLATE, 0);
            iy += 23;
        }
        float cx = x + 336;
        float cy = y + 50;
        Gfx.rrect(ms, cx, cy, 212, 136, 6, 0x221E293B);
        border(ms, cx, cy, 212, 136, 0x1AFFFFFF);
        Gfx.rrect(ms, cx + 10, cy + 8, 12, 12, 3, 0xFF3B82F6);
        t(ms, "PANOU CONTROL OPERATIV", cx + 26, cy + 8, 0.85f, 0xFF60A5FA, 0);
        t(ms, "Gestionare Tura Lucru", cx + 10, cy + 25, 0.5f, SLATE, 0);
        button(ms, cx + 10, cy + 36, 192, 20, "TERMINA TURA", true, 0xFFE11D48, 0xFFEF4444, 0xFFF87171, mx, my, () -> {
            FJobsClient.request("end", new JsonObject());
            onClose();
        });
        Gfx.rrect(ms, cx + 10, cy + 64, 192, 64, 5, 0x40020617);
        border(ms, cx + 10, cy + 64, 192, 64, 0x0DFFFFFF);
        t(ms, "Banii se plătesc la decontare;", cx + 18, cy + 72, 0.46f, SLATE, 0);
        t(ms, "la sfarsitul turei, automat in cont.", cx + 18, cy + 82, 0.46f, SLATE, 0);
        float byy = y + 196;
        for (int i = 0; i < buttons.size() && i < 2; i++) {
            Object[] b = buttons.get(i);
            final String act = (String) b[0];
            button(ms, cx, byy, 212, 24, (String) b[1], (Boolean) b[2], i == 0 ? 0xFF1E3A8A : 0xFF1E3A8A, i == 0 ? 0xFF2563EB : 0xFF2563EB, 0xFF60A5FA, mx, my, () -> op(act));
            byy += 32;
        }
        button(ms, cx, byy, 212, 24, "DECONTARE", true, 0xFF059669, 0xFF0D9488, 0xFF34D399, mx, my, () -> op("payout"));
        t(ms, "JOB SYSTEM • SECURED TERMINAL", cx + 106, y + 280, 0.4f, SLATE_D, 1);
    }

    private void stat(GuiGraphics ms, float x, float y, String label, String value, String sub, int accent, int text) {
        Gfx.rrect(ms, x, y, 152, 48, 6, 0x22000000 | (accent & 0x00FFFFFF), 0x14FFFFFF);
        border(ms, x, y, 152, 48, (accent & 0x00FFFFFF) | 0x33000000);
        Gfx.rrect(ms, x, y, 3, 48, 1, accent);
        t(ms, label, x + 76, y + 6, 0.6f, SLATE, 1);
        t(ms, value, x + 76, y + 17, 0.95f, text, 1);
        t(ms, sub, x + 76, y + 36, 0.46f, SLATE_D, 1);
    }

    private void button(GuiGraphics ms, float x, float y, float w, float h, String label, boolean on, int c1, int c2, int edge, int mx, int my, Runnable r) {
        boolean hot = on && Ui.in(mx, my, (int) x, (int) y, (int) w, (int) h);
        if (on) {
            Gfx.rrect(ms, x, y, w, h, 5, hot ? c1 : (c1 & 0x00FFFFFF) | 0xCC000000, hot ? c2 : (c2 & 0x00FFFFFF) | 0xCC000000);
            border(ms, x, y, w, h, edge);
        } else {
            Gfx.rrect(ms, x, y, w, h, 5, 0x1F1E293B);
            border(ms, x, y, w, h, 0x12FFFFFF);
        }
        t(ms, label, x + w / 2, y + h / 2 - 4, 0.56f, on ? 0xFFFFFFFF : SLATE_D, 1);
        if (on) hit((int) x, (int) y, (int) w, (int) h, r);
    }
}
