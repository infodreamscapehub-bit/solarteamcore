package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Terminal de decontare curier: panou 480x250 cu detalii acumulate (stanga), trei carduri (bani, XP, colete) si doua butoane de incasare
 * (cash / banca). Sumele sunt doar afisate; serverul le plateste si le reinnoieste. Machetare dupa terminalul EGK, desenata cu codul nostru.
 */
public final class CourierPayoutScreen extends FlowScreen {
    private static final int SLATE = 0xFF94A3B8;
    private static final int SLATE_D = 0xFF64748B;
    private static final int GREEN = 0xFF34D399;
    private static final int GREEN_D = 0xFF10B981;
    private static final int BLUE = 0xFF60A5FA;
    private static final int AMBER = 0xFFFBBF24;
    private static CourierPayoutScreen current;
    private double money;
    private double basePay;
    private double fastBonus;
    private double qualBonus;
    private double boost;
    private long xp;
    private int delivered;
    private double shown;

    public CourierPayoutScreen(JsonObject d) {
        super("Decontare Curier", 480, 250);
        apply(d);
    }

    private static double dd(JsonObject d, String k) {
        return d.has(k) ? d.get(k).getAsDouble() : 0;
    }

    private void apply(JsonObject d) {
        money = dd(d, "money");
        basePay = dd(d, "basePay");
        fastBonus = dd(d, "fastBonus");
        qualBonus = dd(d, "qualBonus");
        boost = dd(d, "boost");
        xp = (long) dd(d, "xp");
        delivered = (int) dd(d, "delivered");
    }

    public static void open(JsonObject d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CourierPayoutScreen && current != null) {
            current.apply(d);
            return;
        }
        if (mc.screen == null) {
            current = new CourierPayoutScreen(d);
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
        // panou
        Gfx.rrect(ms, x, y, pw, ph, 8, 0xEE0D172E, 0xFA050A1A);
        border(ms, x, y, pw, ph, 0x22FFFFFF);
        // antet: pictograma (document), titlu, inchidere
        Gfx.rrect(ms, x + 12, y + 8, 28, 28, 7, 0x1AFFA500);
        border(ms, x + 12, y + 8, 28, 28, 0x33FBBF24);
        Gfx.rrect(ms, x + 20, y + 14, 12, 16, 2, 0xFFFBBF24);
        for (int i = 0; i < 3; i++) Gfx.rrect(ms, x + 22, y + 18 + i * 4, 8, 1.4f, 0.5f, 0xFF3A2A08);
        t(ms, "TERMINAL DECONTARE CURIERAT", x + 46, y + 10, 0.44f, 0xFFFFA500, 0);
        t(ms, "Decontare Curier", x + 46, y + 19, 0.85f, 0xFFFFFFFF, 0);
        boolean hc = Ui.in(mx, my, (int) (x + pw - 32 - 8 + 8), (int) (y + 8), 20, 20);
        Gfx.rrect(ms, x + pw - 28, y + 8, 20, 20, 5, hc ? 0x33EF4444 : 0x140F172A);
        border(ms, x + pw - 28, y + 8, 20, 20, hc ? 0x40EF4444 : 0x1AFFFFFF);
        t(ms, "x", x + pw - 18, y + 11, 1.1f, hc ? 0xFFF87171 : SLATE, 1);
        hit((int) (x + pw - 28), (int) (y + 8), 20, 20, this::onClose);
        // stanga: detalii sume acumulate
        float lx = x + 12;
        float ly = y + 48;
        Gfx.rrect(ms, lx, ly, 168, 154, 6, 0x22020617);
        border(ms, lx, ly, 168, 154, 0x1F8B5CF6);
        t(ms, "DETALII SUME ACUMULATE", lx + 24, ly + 8, 0.58f, SLATE, 0);
        Gfx.rrect(ms, lx + 8, ly + 6, 10, 10, 2, 0x338B5CF6);
        row(ms, "Salariu de baza:", lei(basePay), lx, ly + 22, 0xFFE2E8F0);
        row(ms, "Bonus Livrare:", fastBonus > 0 ? "+" + lei(fastBonus) : lei(0), lx, ly + 22 + 14, GREEN);
        row(ms, "Bonus Calitate:", qualBonus > 0 ? "+" + lei(qualBonus) : lei(0), lx, ly + 22 + 28, GREEN);
        row(ms, "Job Boost:", boost > 0 ? "+" + lei(boost) : "Inactiv (0%)", lx, ly + 22 + 42, boost > 0 ? GREEN : SLATE_D);
        Gfx.rrect(ms, lx + 8, ly + 98, 152, 1, 0, 0x0DFFFFFF);
        t(ms, "VALOARE BRUTA DECONTATA", lx + 8, ly + 106, 0.44f, SLATE_D, 0);
        t(ms, lei(shown), lx + 8, ly + 117, 0.75f, 0xFFFFFFFF, 0);
        Gfx.rrect(ms, lx + 114, ly + 134, 46, 11, 3, 0x2210B981);
        border(ms, lx + 114, ly + 134, 46, 11, 0x3334D399);
        t(ms, "VERIFICAT", lx + 137, ly + 137, 0.42f, GREEN, 1);
        // dreapta: trei carduri
        float cx = x + 192;
        card(ms, cx, y + 48, "Bani de Incasat", lei(shown), 0xFF10B981, GREEN, 0x2410B981, 0);
        card(ms, cx, y + 48 + 54, "Experienta de Primit", String.format(java.util.Locale.US, "%,d XP", xp), 0xFF3B82F6, BLUE, 0x243B82F6, 1);
        card(ms, cx, y + 48 + 108, "Colete Livrate in Sesiune", delivered + " unitati", 0xFFF59E0B, AMBER, 0x24F59E0B, 2);
        // jos: notita + butoane
        Gfx.rrect(ms, x + 12, y + 210, pw - 24, 1, 0, 0x12FFFFFF);
        t(ms, "Prin decontare, sumele sunt transferate instant.", x + 12, y + 218, 0.48f, SLATE, 0);
        t(ms, "ID Tranzactie Securizata: TR-8291-C", x + 12, y + 230, 0.42f, SLATE_D, 0);
        boolean on = money > 0;
        button(ms, x + pw - 12 - 120 - 8 - 120, y + 210 + 8, 120, 22, on ? "PLATA CASH (LEI)" : "NIMIC DE INCASAT", on, 0xFF059669, 0xFF0D9488, 0xFF34D399, mx, my, () -> claim("claim_cash"));
        button(ms, x + pw - 12 - 120, y + 210 + 8, 120, 22, on ? "DEPUNERE BANCA" : "NIMIC DE INCASAT", on, 0xFFD97706, 0xFFB45309, 0xFFFBBF24, mx, my, () -> claim("claim_bank"));
    }

    private void row(GuiGraphics ms, String l, String v, float x, float y, int vc) {
        t(ms, l, x + 8, y, 0.54f, SLATE, 0);
        t(ms, v, x + 152, y, 0.54f, vc, 2);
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

    private void button(GuiGraphics ms, String label, float x, float y, float w, float h, boolean on, int c1, int c2, int edge, int mx, int my, Runnable r) {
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
