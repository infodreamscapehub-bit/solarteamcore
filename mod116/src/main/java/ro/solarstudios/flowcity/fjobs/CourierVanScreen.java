package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Compartiment de marfa al dubei: cate colete sunt in duba / in inventar, incarcare, descarcare si raportare colet pierdut. Machetare dupa EGK, cod propriu. */
public final class CourierVanScreen extends FlowScreen {
    private static final int SLATE = 0xFF94A3B8;
    private static final int SLATE_D = 0xFF64748B;
    private static CourierVanScreen current;
    private int inVan;
    private int inInv;
    private int cap = 20;
    private boolean atDepot;
    private boolean confirmLost;

    public CourierVanScreen(JsonObject d) {
        super("Compartiment Marfa", 340, 220);
        apply(d);
    }

    private void apply(JsonObject d) {
        inVan = d.has("inVan") ? d.get("inVan").getAsInt() : 0;
        inInv = d.has("inInv") ? d.get("inInv").getAsInt() : 0;
        cap = d.has("cap") ? Math.max(1, d.get("cap").getAsInt()) : 20;
        atDepot = d.has("atDepot") && d.get("atDepot").getAsBoolean();
    }

    public static void open(JsonObject d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CourierVanScreen && current != null) {
            current.apply(d);
            return;
        }
        if (mc.screen == null) {
            current = new CourierVanScreen(d);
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

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        Ui.rect(ms, 0, 0, width, height, 0xA0050A14);
        float x = px;
        float y = py;
        Gfx.rrect(ms, x, y, pw, ph, 8, 0xEE0F172A, 0xFA050A1A);
        border(ms, x, y, pw, ph, 0x22FFFFFF);
        Gfx.rrect(ms, x + 10, y + 8, 24, 24, 6, 0x1AFFA500);
        border(ms, x + 10, y + 8, 24, 24, 0x33F59E0B);
        Gfx.rrect(ms, x + 16, y + 14, 12, 12, 2, 0xFFF59E0B);
        t(ms, "COMPARTIMENT MARFA", x + 40, y + 10, 0.44f, 0xFFFFA500, 0);
        t(ms, "Vehicul Curierat Cargo", x + 40, y + 20, 0.8f, 0xFFFFFFFF, 0);
        // stare depozit/tranzit
        boolean dep = atDepot;
        Gfx.rrect(ms, x + pw - 40 - 8 - 75, y + 14, 75, 16, 8, dep ? 0x2210B981 : 0x2294A3B8);
        border(ms, x + pw - 40 - 8 - 75, y + 14, 75, 16, dep ? 0x3334D399 : 0x3394A3B8);
        t(ms, dep ? "DEPOZIT" : "TRANZIT", x + pw - 40 - 8 - 37, y + 18, 0.55f, dep ? 0xFF34D399 : SLATE, 1);
        boolean hc = Ui.in(mx, my, (int) (x + pw - 40), (int) (y + 10), 30, 22);
        Gfx.rrect(ms, x + pw - 40, y + 10, 30, 22, 5, hc ? 0x33EF4444 : 0x140F172A);
        border(ms, x + pw - 40, y + 10, 30, 22, hc ? 0x40EF4444 : 0x1AFFFFFF);
        t(ms, "x", x + pw - 25, y + 12, 1.3f, hc ? 0xFFF87171 : SLATE, 1);
        hit((int) (x + pw - 40), (int) (y + 10), 30, 22, this::onClose);
        Gfx.rrect(ms, x + 10, y + 40, pw - 20, 1, 0, 0x221E293B);
        // doua contoare
        Gfx.rrect(ms, x + 10, y + 50, pw - 20, 48, 6, 0x14FFFFFF);
        border(ms, x + 10, y + 50, pw - 20, 48, 0x0DFFFFFF);
        Gfx.rrect(ms, x + 15, y + 62, 16, 16, 3, 0xFFF59E0B);
        t(ms, "Colete in duba:", x + 38, y + 56, 0.58f, SLATE, 0);
        t(ms, inVan + " / " + cap, x + 38, y + 68, 0.9f, 0xFFFFFFFF, 0);
        Gfx.disc(ms, x + 183, y + 70, 8, 0xFF60A5FA);
        t(ms, "Colete in inventar:", x + 198, y + 56, 0.58f, SLATE, 0);
        t(ms, String.valueOf(inInv), x + 198, y + 68, 0.9f, 0xFFFFFFFF, 0);
        // bara de umplere
        Gfx.rrect(ms, x + 10, y + 108, pw - 20, 8, 4, 0xFF020617);
        float f = Math.min(1f, inVan / (float) cap);
        if (f > 0.01f) Gfx.rrect(ms, x + 10, y + 108, (pw - 20) * f, 8, 4, 0xFFF59E0B, 0xFFFFA500);
        // butoane
        boolean canLoad = inInv > 0 && !confirmLost;
        boolean canUnload = inVan > 0 && !confirmLost;
        action(ms, x + 20, y + 130, 145, 24, "Incarca Colet", canLoad, 0xFF10B981, 0xFF059669, mx, my, () -> op("LOAD_PACKAGE"));
        action(ms, x + 175, y + 130, 145, 24, "Descarca Colet", canUnload, 0xFF3B82F6, 0xFF2563EB, mx, my, () -> op("UNLOAD_PACKAGE"));
        action(ms, x + 20, y + 164, 300, 22, "Colet Pierdut", inInv + inVan > 0 && !confirmLost, 0xFFEF4444, 0xFFDC2626, mx, my, () -> confirmLost = true);
        t(ms, "COURIER SYSTEM • SECURED TERMINAL", x + pw / 2, y + ph - 18, 0.4f, SLATE_D, 1);
        if (confirmLost) {
            Gfx.rrect(ms, x, y, pw, ph, 8, 0xCC050A1A);
            float mx0 = x + (pw - 200) / 2f;
            float my0 = y + (ph - 90) / 2f;
            Gfx.rrect(ms, mx0, my0, 200, 90, 8, 0xFF1E293B, 0xFF0F172A);
            border(ms, mx0, my0, 200, 90, 0xFFEF4444);
            t(ms, "RAPORTARE COLET PIERDUT", mx0 + 100, my0 + 12, 0.65f, 0xFFEF4444, 1);
            t(ms, "Confirmi pierderea coletului?", mx0 + 100, my0 + 28, 0.75f, 0xFFFFFFFF, 1);
            t(ms, "(Vei fi penalizat la plata)", mx0 + 100, my0 + 40, 0.6f, SLATE, 1);
            action(ms, mx0 + 18, my0 + 60, 58, 20, "Da", true, 0xFFEF4444, 0xFFDC2626, mx, my, () -> {
                confirmLost = false;
                op("REPORT_LOST");
            });
            action(ms, mx0 + 124, my0 + 60, 58, 20, "Nu", true, 0xFF475569, 0xFF334155, mx, my, () -> confirmLost = false);
        }
    }

    private void action(GuiGraphics ms, float x, float y, float w, float h, String label, boolean on, int c1, int c2, int mx, int my, Runnable r) {
        boolean hot = on && Ui.in(mx, my, (int) x, (int) y, (int) w, (int) h);
        if (on) {
            Gfx.rrect(ms, x, y, w, h, 5, hot ? c1 : (c1 & 0x00FFFFFF) | 0xCC000000, hot ? c2 : (c2 & 0x00FFFFFF) | 0xCC000000);
            border(ms, x, y, w, h, 0x33FFFFFF);
        } else {
            Gfx.rrect(ms, x, y, w, h, 5, 0x1F1E293B);
            border(ms, x, y, w, h, 0x12FFFFFF);
        }
        t(ms, label, x + w / 2, y + h / 2 - 4, 0.58f, on ? 0xFFFFFFFF : SLATE_D, 1);
        if (on) hit((int) x, (int) y, (int) w, (int) h, r);
    }
}
