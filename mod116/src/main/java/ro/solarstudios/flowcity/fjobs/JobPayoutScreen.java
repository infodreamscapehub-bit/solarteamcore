package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Decontare generala pentru joburile de colectare: bani de incasat, XP-ul turei, un contor, randuri de detaliu si butoanele cash / banca. Cod propriu, machetare dupa terminalele EGK. */
public final class JobPayoutScreen extends FlowScreen {
    private static final int SLATE = 0xFF94A3B8;
    private static final int SLATE_D = 0xFF64748B;
    private static final int GREEN = 0xFF34D399;
    private static final int BLUE = 0xFF60A5FA;
    private static final int AMBER = 0xFFFBBF24;
    private static JobPayoutScreen current;
    private String title = "Decontare";
    private String countLabel = "Elemente";
    private double money;
    private long xp;
    private long count;
    private final java.util.List<String[]> rows = new java.util.ArrayList<>();
    private double shown;

    public JobPayoutScreen(JsonObject d) {
        super("Decontare", 480, 250);
        apply(d);
    }

    private static String str(JsonObject d, String k, String def) {
        return d.has(k) && !d.get(k).isJsonNull() ? d.get(k).getAsString() : def;
    }

    private void apply(JsonObject d) {
        title = str(d, "title", "Decontare");
        countLabel = str(d, "countLabel", "Elemente");
        money = d.has("money") ? d.get("money").getAsDouble() : 0;
        xp = d.has("xp") ? d.get("xp").getAsLong() : 0;
        count = d.has("count") ? d.get("count").getAsLong() : 0;
        rows.clear();
        if (d.has("rows") && d.get("rows").isJsonArray()) {
            JsonArray a = d.getAsJsonArray("rows");
            for (JsonElement e : a) {
                if (!e.isJsonObject()) continue;
                JsonObject r = e.getAsJsonObject();
                rows.add(new String[] {str(r, "l", ""), str(r, "v", ""), str(r, "c", "")});
            }
        }
    }

    public static void open(JsonObject d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof JobPayoutScreen && current != null) {
            current.apply(d);
            return;
        }
        if (mc.screen == null) {
            current = new JobPayoutScreen(d);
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

    private void claim(String act) {
        if (money <= 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("act", act);
        FJobsClient.requestOp(o);
    }

    private static String lei(double v) {
        return String.format(java.util.Locale.US, "%,.2f", v).replace(',', 'X').replace('.', ',').replace('X', '.') + " Lei";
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

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        Ui.rect(ms, 0, 0, width, height, 0xA0050A14);
        shown += (money - shown) * 0.15;
        if (Math.abs(money - shown) < 0.01) shown = money;
        float x = px;
        float y = py;
        Gfx.rrect(ms, x, y, pw, ph, 8, 0xEE0D172E, 0xFA050A1A);
        border(ms, x, y, pw, ph, 0x22FFFFFF);
        Gfx.rrect(ms, x + 12, y + 8, 28, 28, 7, 0x1AFFA500);
        border(ms, x + 12, y + 8, 28, 28, 0x33FBBF24);
        Gfx.rrect(ms, x + 20, y + 14, 12, 16, 2, 0xFFFBBF24);
        for (int i = 0; i < 3; i++) Gfx.rrect(ms, x + 22, y + 18 + i * 4, 8, 1.4f, 0.5f, 0xFF3A2A08);
        t(ms, "TERMINAL DECONTARE", x + 46, y + 10, 0.44f, 0xFFFFA500, 0);
        t(ms, title, x + 46, y + 19, 0.85f, 0xFFFFFFFF, 0);
        boolean hc = Ui.in(mx, my, (int) (x + pw - 28), (int) (y + 8), 20, 20);
        Gfx.rrect(ms, x + pw - 28, y + 8, 20, 20, 5, hc ? 0x33EF4444 : 0x140F172A);
        border(ms, x + pw - 28, y + 8, 20, 20, hc ? 0x40EF4444 : 0x1AFFFFFF);
        t(ms, "x", x + pw - 18, y + 11, 1.1f, hc ? 0xFFF87171 : SLATE, 1);
        hit((int) (x + pw - 28), (int) (y + 8), 20, 20, this::onClose);
        float lx = x + 12;
        float ly = y + 48;
        Gfx.rrect(ms, lx, ly, 168, 154, 6, 0x22020617);
        border(ms, lx, ly, 168, 154, 0x1F8B5CF6);
        Gfx.rrect(ms, lx + 8, ly + 6, 10, 10, 2, 0x338B5CF6);
        t(ms, "DETALII TURA", lx + 24, ly + 8, 0.58f, SLATE, 0);
        float ry = ly + 24;
        for (int i = 0; i < rows.size() && i < 5; i++) {
            String[] r = rows.get(i);
            t(ms, r[0] + ":", lx + 8, ry, 0.54f, SLATE, 0);
            t(ms, r[1], lx + 160, ry, 0.54f, "good".equals(r[2]) ? GREEN : 0xFFE2E8F0, 2);
            ry += 14;
        }
        Gfx.rrect(ms, lx + 8, ly + 98, 152, 1, 0, 0x0DFFFFFF);
        t(ms, "VALOARE DECONTATA", lx + 8, ly + 106, 0.44f, SLATE_D, 0);
        t(ms, lei(shown), lx + 8, ly + 117, 0.75f, 0xFFFFFFFF, 0);
        Gfx.rrect(ms, lx + 114, ly + 134, 46, 11, 3, 0x2210B981);
        border(ms, lx + 114, ly + 134, 46, 11, 0x3334D399);
        t(ms, "VERIFICAT", lx + 137, ly + 137, 0.42f, GREEN, 1);
        float cx = x + 192;
        card(ms, cx, y + 48, "Bani de Incasat", lei(shown), 0xFF10B981, GREEN, 0x2410B981, 0);
        card(ms, cx, y + 48 + 54, "Experienta de Primit", String.format(java.util.Locale.US, "%,d XP", xp), 0xFF3B82F6, BLUE, 0x243B82F6, 1);
        card(ms, cx, y + 48 + 108, countLabel, String.valueOf(count), 0xFFF59E0B, AMBER, 0x24F59E0B, 2);
        Gfx.rrect(ms, x + 12, y + 210, pw - 24, 1, 0, 0x12FFFFFF);
        t(ms, "Prin decontare, sumele sunt transferate instant.", x + 12, y + 218, 0.48f, SLATE, 0);
        t(ms, "La sfarsitul turei, ce ramane se plateste automat in cont.", x + 12, y + 230, 0.42f, SLATE_D, 0);
        boolean on = money > 0;
        button(ms, x + pw - 12 - 120 - 8 - 120, y + 218, 120, 22, on ? "PLATA CASH (LEI)" : "NIMIC DE INCASAT", on, 0xFF059669, 0xFF0D9488, 0xFF34D399, mx, my, () -> claim("claim_cash"));
        button(ms, x + pw - 12 - 120, y + 218, 120, 22, on ? "DEPUNERE BANCA" : "NIMIC DE INCASAT", on, 0xFFD97706, 0xFFB45309, 0xFFFBBF24, mx, my, () -> claim("claim_bank"));
    }

    private void card(GuiGraphics ms, float x, float y, String label, String value, int accent, int text, int bg, int icon) {
        Gfx.rrect(ms, x, y, 276, 46, 6, bg, bg & 0x00FFFFFF | 0x14000000);
        border(ms, x, y, 276, 46, (accent & 0x00FFFFFF) | 0x3A000000);
        Gfx.rrect(ms, x, y, 3, 46, 1, accent);
        t(ms, label, x + 12, y + 7, 0.5f, SLATE, 0);
        t(ms, value, x + 12, y + 18, 1.0f, text, 0);
        float ix = x + 276 - 38;
        float iy = y + 8;
        Gfx.rrect(ms, ix, iy, 30, 30, 7, (accent & 0x00FFFFFF) | 0x33000000);
        border(ms, ix, iy, 30, 30, (text & 0x00FFFFFF) | 0x66000000);
        if (icon == 0) {
            Gfx.disc(ms, ix + 15, iy + 15, 8, text);
            t(ms, "L", ix + 15, iy + 9, 0.7f, 0xFF052E22, 1);
        } else if (icon == 1) {
            Gfx.poly(ms, new float[] {ix + 15, iy + 6, ix + 18.5f, iy + 12.5f, ix + 25, iy + 13.5f, ix + 20, iy + 18.5f, ix + 21.5f, iy + 25, ix + 15, iy + 21.5f, ix + 8.5f, iy + 25, ix + 10, iy + 18.5f, ix + 5, iy + 13.5f, ix + 11.5f, iy + 12.5f}, text);
        } else {
            Gfx.rrect(ms, ix + 7, iy + 9, 16, 13, 2, text);
            Gfx.rrect(ms, ix + 14, iy + 9, 2, 13, 0, 0xFF3A2A08);
        }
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
        t(ms, label, x + w / 2, y + 7, 0.52f, on ? 0xFFFFFFFF : SLATE_D, 1);
        if (on) hit((int) x, (int) y, (int) w, (int) h, r);
    }
}
