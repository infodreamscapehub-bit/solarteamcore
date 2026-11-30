package ro.solarstudios.flowcity.cars.client;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;

/**
 * Terminalul statiei de incarcare EV: alegi metoda de plata si cati kWh vrei, vezi tariful si totalul, apoi confirmi.
 * In timpul incarcarii arata bateria, energia livrata si costul, cu buton de oprire. Adminii (permisiune pe server) au si
 * un panou pentru tarif si putere. Toate verificarile sunt pe server; ecranul doar cere si arata.
 */
public final class ChargerScreen extends FlowScreen {
    private static final int W = 320;
    private static final int H = 212;
    private static final int BG = 0xFF14161B;
    private static final int PANEL = 0xFF1C1F26;
    private static final int LINE = 0x14FFFFFF;
    private static final int TXT = 0xFFF2F0EA;
    private static final int MUTED = 0xFF8C8A84;
    private static final int FAINT = 0xFF63615D;
    private static final int ACC = 0xFF3FD6A0;
    private static final int OKC = 0xFF5BC47F;
    private static final int BADC = 0xFFE2453F;
    private static final int CARDC = 0xFF4DA3FF;

    private final String key;
    private final String vehicle;
    private final boolean electric;
    private final boolean hasVehicle;
    private final double cap;
    private double cur;
    private double price;
    private double kw;
    private final double max;
    private final double cash;
    private final double bank;
    private final boolean hasCard;
    private final boolean cashOk;
    private final boolean cardOk;
    private final boolean admin;
    private final double pmin;
    private final double pmax;

    private boolean card;
    private double kwh;
    private boolean waiting;
    private boolean charging;
    private boolean adminOpen;
    private double bought;
    private double done;
    private double spent;
    private int batt;
    private double editPrice;
    private double editKw;
    private String status = "";
    private int statusKind;
    private final long born = System.currentTimeMillis();

    public ChargerScreen(JsonObject d) {
        super("Incarcator EV", W, H);
        key = ChargerClient.str(d, "key", "");
        hasVehicle = ChargerClient.integer(d, "entity", -1) >= 0;
        vehicle = ChargerClient.str(d, "vehicle", "-");
        electric = ChargerClient.bool(d, "electric", false);
        cap = ChargerClient.num(d, "capKwh", 0);
        cur = ChargerClient.num(d, "curKwh", 0);
        price = ChargerClient.num(d, "price", 0);
        kw = ChargerClient.num(d, "kw", 22);
        max = ChargerClient.num(d, "max", 100);
        cash = ChargerClient.num(d, "cash", 0);
        bank = ChargerClient.num(d, "bank", 0);
        hasCard = ChargerClient.bool(d, "card", false);
        cashOk = ChargerClient.bool(d, "cashOk", true);
        cardOk = ChargerClient.bool(d, "cardOk", true);
        admin = ChargerClient.bool(d, "admin", false);
        pmin = ChargerClient.num(d, "pmin", 0.1);
        pmax = ChargerClient.num(d, "pmax", 50);
        charging = ChargerClient.bool(d, "active", false);
        bought = ChargerClient.num(d, "bought", 0);
        done = ChargerClient.num(d, "done", 0);
        batt = ChargerClient.integer(d, "batt", -1);
        spent = done * price;
        card = !cashOk && cardOk;
        editPrice = price;
        editKw = kw;
        if (!hasVehicle) {
            status = "Nu e niciun vehicul langa incarcator.";
            statusKind = 2;
        } else if (!electric && !charging) {
            status = "Vehiculul nu este electric.";
            statusKind = 2;
        }
    }

    @Override
    protected boolean framed() {
        return false;
    }

    // ------------------------------------------------------------------ date de la server

    void result(JsonObject d) {
        boolean ok = ChargerClient.bool(d, "ok", false);
        boolean end = ChargerClient.bool(d, "end", false);
        waiting = false;
        status = ChargerClient.str(d, "msg", "");
        statusKind = ok ? 1 : 2;
        if (d.has("price")) {
            price = ChargerClient.num(d, "price", price);
            kw = ChargerClient.num(d, "kw", kw);
            editPrice = price;
            editKw = kw;
        }
        if (ok && end) {
            charging = false;
            done = ChargerClient.num(d, "kwh", done);
            spent = ChargerClient.num(d, "cost", spent);
        } else if (ok && d.has("kwh")) {
            charging = true;
            bought = ChargerClient.num(d, "kwh", 0);
            done = 0;
            spent = 0;
            kwh = 0;
        }
    }

    void progress(double b, double dn, double cost, int bt, boolean end) {
        bought = b;
        done = dn;
        spent = cost;
        if (bt >= 0) batt = bt;
        if (end) charging = false;
        else charging = true;
    }

    // ------------------------------------------------------------------ actiuni

    private double free() {
        return Math.max(0, cap - cur);
    }

    private double cost() {
        return Math.round(kwh * price * 100) / 100.0;
    }

    private void add(double v) {
        kwh = Math.max(0, Math.min(Math.min(max, free()), kwh + v));
        kwh = Math.round(kwh * 10) / 10.0;
    }

    private void buy() {
        if (waiting || charging || kwh < 0.1) return;
        if (card && !hasCard) {
            status = "Nu detii un card bancar valid.";
            statusKind = 2;
            return;
        }
        waiting = true;
        status = "Se proceseaza plata...";
        statusKind = 0;
        JsonObject o = new JsonObject();
        o.addProperty("key", key);
        o.addProperty("kwh", kwh);
        o.addProperty("method", card ? "card" : "cash");
        ChargerClient.request("buy", o);
    }

    private void stop() {
        ChargerClient.request("stop", new JsonObject());
        status = "Se opreste incarcarea...";
        statusKind = 0;
    }

    private void saveTariff() {
        JsonObject o = new JsonObject();
        o.addProperty("key", key);
        o.addProperty("price", editPrice);
        o.addProperty("kw", editKw);
        ChargerClient.request("set_tariff", o);
    }

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float u = 1f - t;
        return 1f - u * u * u;
    }

    // ------------------------------------------------------------------ desen

    @Override
    protected void draw(GuiGraphics g, int mx, int my) {
        long now = System.currentTimeMillis();
        float open = ease((now - born) / 260f);
        Gfx.rrect(g, 0, 0, width, height, 0, Gfx.fade(0xAA05060A, open));
        int x = (width - W) / 2;
        int y = (height - H) / 2 + Math.round((1f - open) * 10);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        Gfx.rrect(g, -3, 3, W + 6, H + 4, 18, Gfx.fade(0x66000000, open));
        Gfx.rrect(g, 0, 0, W, H, 16, Gfx.fade(PANEL, open), Gfx.fade(BG, open));
        Gfx.rrect(g, 0.5f, 0.5f, W - 1, 1, 0, Gfx.fade(LINE, open));

        // antet
        Gfx.disc(g, 22, 22, 8, Gfx.fade(0x223FD6A0, open));
        Gfx.rrect(g, 19, 17, 6, 10, 2, Gfx.fade(ACC, open));
        Gfx.rrect(g, 21, 14, 2, 4, 0, Gfx.fade(ACC, open));
        Gfx.text(g, "FLOWCITY EV CHARGE", 38, 21, 10.5f, Gfx.fade(TXT, open), 0, true, 1.1f);
        Gfx.text(g, String.format("%.1f kW  ·  %.2f lei / kWh  ·  %s", kw, price, hasVehicle ? vehicle : "fara vehicul"), 38, 32, 8f, Gfx.fade(MUTED, open), 0);
        boolean ch = Ui.in(mx, my, x + W - 30, y + 10, 20, 20);
        Gfx.rrect(g, W - 30, 10, 20, 20, 10, Gfx.fade(ch ? 0xFF2E333C : 0xFF212429, open));
        Gfx.line(g, W - 24, 16, W - 16, 24, 1.4f, Gfx.fade(ch ? TXT : MUTED, open));
        Gfx.line(g, W - 16, 16, W - 24, 24, 1.4f, Gfx.fade(ch ? TXT : MUTED, open));
        hit(x + W - 30, y + 10, 20, 20, this::onClose);
        if (admin) {
            boolean gh = Ui.in(mx, my, x + W - 56, y + 10, 22, 20);
            Gfx.rrect(g, W - 56, 10, 22, 20, 10, Gfx.fade(adminOpen ? 0xFF2F4A41 : (gh ? 0xFF2E333C : 0xFF212429), open));
            Gfx.text(g, "ADM", W - 45, 23, 6.4f, Gfx.fade(adminOpen ? ACC : MUTED, open), 1, true, 0.4f);
            hit(x + W - 56, y + 10, 22, 20, () -> adminOpen = !adminOpen);
        }
        Gfx.rrect(g, 16, 42, W - 32, 1, 0, Gfx.fade(LINE, open));

        battery(g, open, now);
        float dx = 80;
        float dw = W - dx - 16;
        if (adminOpen) adminView(g, x, y, dx, dw, mx, my, open);
        else if (charging || (!waiting && statusKind == 1 && kwh < 0.1 && done > 0)) chargingView(g, x, y, dx, dw, mx, my, open, now);
        else buyView(g, x, y, dx, dw, mx, my, open);

        if (!status.isEmpty()) {
            int c = statusKind == 1 ? OKC : (statusKind == 2 ? BADC : MUTED);
            Gfx.text(g, status, dx, H - 11, 8.2f, Gfx.fade(c, open), 0);
        }
        g.pose().popPose();
    }

    private void battery(GuiGraphics g, float open, long now) {
        float bx = 20;
        float by = 54;
        float bw = 38;
        float bh = 116;
        float level = charging && batt >= 0 ? batt / 100f : (cap <= 0 ? 0 : (float) Math.min(1, cur / cap));
        float add = charging ? 0 : (cap <= 0 ? 0 : (float) Math.min(1 - level, kwh / cap));
        Gfx.rrect(g, bx + 11, by - 4, bw - 22, 5, 2, Gfx.fade(0xFF2A2E36, open));
        Gfx.rrect(g, bx, by, bw, bh, 10, Gfx.fade(0xFF0C0E12, open));
        float hn = (bh - 6) * level;
        float ha = (bh - 6) * add;
        int col = level < 0.15f ? BADC : OKC;
        if (hn > 1) Gfx.rrect(g, bx + 3, by + bh - 3 - hn, bw - 6, hn, 7, Gfx.fade(col, open));
        if (ha > 1) {
            float pulse = 0.5f + 0.3f * (float) Math.sin(now / 180.0);
            Gfx.rrect(g, bx + 3, by + bh - 3 - hn - ha, bw - 6, ha, 7, Gfx.fade(ACC, open * pulse));
        }
        if (charging) {
            for (int i = 0; i < 5; i++) {
                float ph = (float) ((now / 650.0 + i * 0.2) % 1.0);
                Gfx.disc(g, bx + 9 + (i * 7) % (bw - 16), by + bh - 6 - ph * Math.max(10, hn), 1.4f, Gfx.fade(0x99FFFFFF, open * (1 - ph)));
            }
        }
        Gfx.text(g, "BATERIE", bx + bw / 2, by + bh + 11, 6.6f, Gfx.fade(FAINT, open), 1, false, 0.8f);
        String s = charging && batt >= 0 ? batt + "%" : String.format("%.0f / %.0f kWh", cur, cap);
        Gfx.text(g, s, bx + bw / 2, by + bh + 21, 7.4f, Gfx.fade(MUTED, open), 1);
    }

    private void display(GuiGraphics g, float x, float y, float w, String label, String value, int color, float open) {
        Gfx.rrect(g, x, y, w, 34, 11, Gfx.fade(0xFF0C0E12, open));
        Gfx.text(g, label, x + 10, y + 12, 6.6f, Gfx.fade(FAINT, open), 0, false, 0.8f);
        Gfx.text(g, value, x + 10, y + 27, 11.5f, Gfx.fade(color, open), 0, true, 0);
    }

    private void buyView(GuiGraphics g, int x, int y, float dx, float dw, int mx, int my, float open) {
        float half = (dw - 8) / 2;
        method(g, x, y, dx, 50, half, mx, my, open, false, "CASH", String.format("%.0f lei", cash), cashOk);
        method(g, x, y, dx + half + 8, 50, half, mx, my, open, true, "CARD BANCAR", hasCard ? String.format("%.0f lei", bank) : "fara card", cardOk && hasCard);
        display(g, dx, 92, half, "ENERGIE", String.format("%.1f kWh", kwh), TXT, open);
        display(g, dx + half + 8, 92, half, "DE PLATA", String.format("%.2f lei", cost()), ACC, open);
        Gfx.text(g, String.format("%.2f lei / kWh  ·  liber %.1f kWh", price, free()), dx, 131, 7.6f, Gfx.fade(FAINT, open), 0);
        String[] labels = {"+5", "+10", "+20", "PLIN", "-1", "+1"};
        float bw = (dw - 5 * 5) / 6;
        for (int i = 0; i < 6; i++) {
            final int k = i;
            float bx = dx + i * (bw + 5);
            float by = 140;
            boolean h = Ui.in(mx, my, (int) (x + bx), (int) (y + by), (int) bw, 21);
            Gfx.rrect(g, bx, by, bw, 21, 9, Gfx.fade(h ? 0xFF3A404A : 0xFF2A2E36, open));
            Gfx.rrect(g, bx + 1, by + 1, bw - 2, 19, 8, Gfx.fade(h ? 0xFF272C34 : 0xFF1A1D23, open));
            Gfx.text(g, labels[k], bx + bw / 2, by + 14, 8.6f, Gfx.fade(h ? TXT : MUTED, open), 1, true, 0);
            hit((int) (x + bx), (int) (y + by), (int) bw, 21, () -> {
                if (k == 3) kwh = Math.round(Math.min(max, free()) * 10) / 10.0;
                else if (k == 4) add(-1);
                else if (k == 5) add(1);
                else add(k == 0 ? 5 : (k == 1 ? 10 : 20));
            });
        }
        boolean can = !waiting && hasVehicle && electric && kwh >= 0.1 && (card ? (cardOk && hasCard) : cashOk);
        String label = waiting ? "Se proceseaza..." : (kwh >= 0.1 ? String.format("CONFIRMA  ·  %.2f lei  ·  %s", cost(), card ? "card" : "cash") : "Alege cati kWh");
        float py = 169;
        boolean ph = can && Ui.in(mx, my, (int) (x + dx), (int) (y + py), (int) dw, 26);
        if (ph) Gfx.rrect(g, dx - 3, py - 3, dw + 6, 32, 15, Gfx.fade(0x403FD6A0, open));
        Gfx.rrect(g, dx, py, dw, 26, 13, Gfx.fade(can ? (ph ? 0xFF6BE6BC : ACC) : 0xFF2A2E36, open), Gfx.fade(can ? (ph ? 0xFF35C494 : 0xFF2BB589) : 0xFF22252B, open));
        Gfx.text(g, label, dx + dw / 2, py + 17, 10, Gfx.fade(can ? 0xFF10231C : FAINT, open), 1, true, 0);
        if (can) hit((int) (x + dx), (int) (y + py), (int) dw, 26, this::buy);
        if (kwh >= 0.1 && !waiting) {
            Gfx.text(g, "Reseteaza", dx + dw, H - 11, 7.6f, Gfx.fade(FAINT, open), 2);
            hit((int) (x + dx + dw - 44), (int) (y + H - 15), 44, 12, () -> kwh = 0);
        }
    }

    private void method(GuiGraphics g, int x, int y, float bx, float by, float bw, int mx, int my, float open, boolean isCard, String name, String sub, boolean usable) {
        boolean sel = card == isCard;
        boolean h = Ui.in(mx, my, (int) (x + bx), (int) (y + by), (int) bw, 34);
        int acc = isCard ? CARDC : OKC;
        Gfx.rrect(g, bx, by, bw, 34, 11, Gfx.fade(sel ? Gfx.mixArgb(0xFF2A2E36, acc, 0.45f) : (h ? 0xFF2E333C : 0xFF24272E), open));
        Gfx.rrect(g, bx + 1, by + 1, bw - 2, 32, 10, Gfx.fade(sel ? 0xFF1E232B : 0xFF181B21, open));
        Gfx.rrect(g, bx + 7, by + 11, 18, 12, 2.5f, Gfx.fade(usable ? acc : 0xFF4A4D55, open));
        Gfx.text(g, name, bx + 30, by + 14, 8.4f, Gfx.fade(usable ? TXT : FAINT, open), 0, true, 0.3f);
        Gfx.text(g, sub, bx + 30, by + 25, 7.4f, Gfx.fade(usable ? MUTED : FAINT, open), 0);
        if (usable) hit((int) (x + bx), (int) (y + by), (int) bw, 34, () -> {
            card = isCard;
            if (statusKind == 2) status = "";
        });
    }

    private void chargingView(GuiGraphics g, int x, int y, float dx, float dw, int mx, int my, float open, long now) {
        float half = (dw - 8) / 2;
        display(g, dx, 50, half, "INCARCAT", String.format("%.1f kWh", done), OKC, open);
        display(g, dx + half + 8, 50, half, "COST", String.format("%.2f lei", charging ? spent : spent), ACC, open);
        float p = bought <= 0 ? 1f : (float) Math.min(1, done / bought);
        Gfx.text(g, charging ? "Cablul este conectat..." : "Incarcare incheiata", dx, 104, 8.4f, Gfx.fade(charging ? MUTED : OKC, open), 0);
        Gfx.text(g, String.format("%.1f / %.1f kWh", done, bought), dx + dw, 104, 8.4f, Gfx.fade(MUTED, open), 2);
        Gfx.rrect(g, dx, 118, dw, 10, 5, Gfx.fade(0xFF0C0E12, open));
        if (p > 0.01f) Gfx.rrect(g, dx + 1.5f, 119.5f, (dw - 3) * p, 7, 3.5f, Gfx.fade(ACC, open), Gfx.fade(0xFF2BB589, open));
        Gfx.text(g, charging ? "Nu pleca cu vehiculul: cablul se deconecteaza, iar restul banilor se returneaza."
            : "Poti inchide terminalul.", dx, 140, 7.6f, Gfx.fade(FAINT, open), 0);
        float py = 160;
        if (charging) {
            boolean ph = Ui.in(mx, my, (int) (x + dx), (int) (y + py), (int) dw, 26);
            Gfx.rrect(g, dx, py, dw, 26, 13, Gfx.fade(ph ? 0xFFEF6A64 : BADC, open), Gfx.fade(ph ? 0xFFD9453F : 0xFFB8362F, open));
            Gfx.text(g, "OPRESTE INCARCAREA", dx + dw / 2, py + 17, 10, Gfx.fade(0xFFFFFFFF, open), 1, true, 0);
            hit((int) (x + dx), (int) (y + py), (int) dw, 26, this::stop);
        } else {
            boolean ph = Ui.in(mx, my, (int) (x + dx), (int) (y + py), (int) dw, 26);
            Gfx.rrect(g, dx, py, dw, 26, 13, Gfx.fade(ph ? 0xFF6BE6BC : ACC, open), Gfx.fade(ph ? 0xFF35C494 : 0xFF2BB589, open));
            Gfx.text(g, "GATA", dx + dw / 2, py + 17, 10, Gfx.fade(0xFF10231C, open), 1, true, 0);
            hit((int) (x + dx), (int) (py + y), (int) dw, 26, this::onClose);
        }
    }

    private void adminView(GuiGraphics g, int x, int y, float dx, float dw, int mx, int my, float open) {
        Gfx.text(g, "ADMIN: TARIFUL ACESTEI STATII", dx, 58, 8.4f, Gfx.fade(MUTED, open), 0, true, 0.6f);
        stepper(g, x, y, dx, 70, dw, mx, my, open, "PRET LEI / kWh", String.format("%.2f", editPrice), -1, -0.1, 0.1, 1, true);
        stepper(g, x, y, dx, 114, dw, mx, my, open, "PUTERE kW", String.format("%.1f", editKw), -10, -1, 1, 10, false);
        float py = 160;
        boolean ph = Ui.in(mx, my, (int) (x + dx), (int) (y + py), (int) dw, 26);
        Gfx.rrect(g, dx, py, dw, 26, 13, Gfx.fade(ph ? 0xFF6BE6BC : ACC, open), Gfx.fade(ph ? 0xFF35C494 : 0xFF2BB589, open));
        Gfx.text(g, "SALVEAZA", dx + dw / 2, py + 17, 10, Gfx.fade(0xFF10231C, open), 1, true, 0);
        hit((int) (x + dx), (int) (y + py), (int) dw, 26, this::saveTariff);
    }

    private void stepper(GuiGraphics g, int x, int y, float dx, float by, float dw, int mx, int my, float open, String label, String value,
                         double a, double b, double c, double d, boolean isPrice) {
        Gfx.rrect(g, dx, by, dw, 38, 11, Gfx.fade(0xFF0C0E12, open));
        Gfx.text(g, label, dx + 10, by + 12, 6.6f, Gfx.fade(FAINT, open), 0, false, 0.8f);
        Gfx.text(g, value, dx + dw / 2, by + 30, 12, Gfx.fade(TXT, open), 1, true, 0);
        double[] steps = {a, b, c, d};
        String[] names = {"--", "-", "+", "++"};
        for (int i = 0; i < 4; i++) {
            final double st = steps[i];
            float bx = i < 2 ? dx + 8 + i * 26 : dx + dw - 8 - (4 - i) * 26 + 2;
            float yy = by + 17;
            boolean h = Ui.in(mx, my, (int) (x + bx), (int) (y + yy), 22, 17);
            Gfx.rrect(g, bx, yy, 22, 17, 7, Gfx.fade(h ? 0xFF3A404A : 0xFF2A2E36, open));
            Gfx.text(g, names[i], bx + 11, yy + 12, 8.6f, Gfx.fade(h ? TXT : MUTED, open), 1, true, 0);
            hit((int) (x + bx), (int) (y + yy), 22, 17, () -> {
                if (isPrice) editPrice = Math.max(pmin, Math.min(pmax, Math.round((editPrice + st) * 100) / 100.0));
                else editKw = Math.max(3.7, Math.min(150, Math.round((editKw + st) * 10) / 10.0));
            });
        }
    }
}
