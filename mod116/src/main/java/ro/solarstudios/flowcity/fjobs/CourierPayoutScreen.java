package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Decontare curier: banii livrarilor din tura se ridica in cont sau cash. Suma e doar afisata aici; serverul o plateste si o reinnoieste. */
public final class CourierPayoutScreen extends FlowScreen {
    private static CourierPayoutScreen current;
    private double money;
    private int delivered;
    private long total;
    private long refused;
    private double base;
    private double per100;
    private double shown;

    public CourierPayoutScreen(JsonObject d) {
        super("Decontare", 360, 240);
        apply(d);
        shown = 0;
    }

    private void apply(JsonObject d) {
        money = d.has("money") ? d.get("money").getAsDouble() : 0;
        delivered = d.has("delivered") ? d.get("delivered").getAsInt() : 0;
        total = d.has("total") ? d.get("total").getAsLong() : 0;
        refused = d.has("refused") ? d.get("refused").getAsLong() : 0;
        base = d.has("base") ? d.get("base").getAsDouble() : 0;
        per100 = d.has("per100") ? d.get("per100").getAsDouble() : 0;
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

    private void claim(String act) {
        if (money <= 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("act", act);
        FJobsClient.requestOp(o);
    }

    @Override
    public void onClose() {
        current = null;
        super.onClose();
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        header(ms, "DECONTARE · CURIER", "Dispecerat", mx, my);
        shown += (money - shown) * 0.18;
        if (Math.abs(money - shown) < 0.01) shown = money;
        int cx = px + pw / 2;
        Gfx.rrect(ms, px + 16, py + 44, pw - 32, 76, 12, Theme.PANEL_2);
        Ui.textCenter(ms, "DE RIDICAT", cx, py + 54, Theme.MUTED);
        Ui.textCenter(ms, Ui.money(shown), cx, py + 76, money > 0 ? Theme.ACCENT : Theme.FAINT);
        Ui.textCenter(ms, delivered + " colete livrate in tura asta", cx, py + 100, Theme.MUTED);
        // statistici
        int y = py + 132;
        row(ms, "Total colete livrate", String.valueOf(total), y);
        row(ms, "Refuzate (destinatar gresit)", String.valueOf(refused), y + 14);
        row(ms, "Tarif", Ui.money(base) + " + " + Ui.money(per100) + " / 100 m", y + 28);
        // butoane
        int bw = (pw - 48) / 2;
        button(ms, "IN CONT", px + 16, py + ph - 44, bw, 28, money > 0, true, mx, my, () -> claim("claim_bank"));
        button(ms, "CASH", px + 32 + bw, py + ph - 44, bw, 28, money > 0, false, mx, my, () -> claim("claim_cash"));
        Ui.textCenter(ms, "La sfarsitul turei, ce ramane se plateste automat in cont.", cx, py + ph - 12, Theme.FAINT);
    }

    private void row(GuiGraphics ms, String l, String v, int y) {
        Ui.text(ms, l, px + 24, y, Theme.MUTED);
        Ui.textRight(ms, v, px + pw - 24, y, Theme.TEXT);
    }

    private void button(GuiGraphics ms, String label, int x, int y, int w, int h, boolean on, boolean filled, int mx, int my, Runnable r) {
        boolean hot = on && Ui.in(mx, my, x, y, w, h);
        int bg = !on ? Theme.DISABLED : filled ? (hot ? 0xFFF2B863 : Theme.ACCENT) : (hot ? Theme.PANEL_3 : Theme.PANEL_2);
        Gfx.rrect(ms, x, y, w, h, 8, bg);
        Ui.textCenter(ms, label, x + w / 2, y + 10, !on ? Theme.FAINT : filled ? 0xFF17130A : Theme.TEXT);
        if (on) hit(x, y, w, h, r);
    }
}
