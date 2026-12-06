package ro.solarstudios.flowcity.winter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;

/** Calendar de advent: 24 de usi, se deschide doar usa zilei (sau si cele trecute, daca serverul permite). Adminii au si setari de iarna. */
final class WinterScreen extends FlowScreen {
    private int sel = 0;

    WinterScreen() {
        super("Calendar de advent", 540, 350);
    }

    private static JsonObject S() {
        return WinterClient.state;
    }

    private static int num(JsonObject o, String k) {
        return o != null && o.has(k) ? (int) o.get(k).getAsDouble() : 0;
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        header(ms, "CALENDAR DE ADVENT", "FlowCity Winter", mx, my);
        int today = num(S(), "today");
        boolean catchUp = S().has("catchUp") && S().get("catchUp").getAsBoolean();
        boolean on = !S().has("enabled") || S().get("enabled").getAsBoolean();
        Set<Integer> claimed = new HashSet<>();
        JsonArray ca = S().has("claimed") && S().get("claimed").isJsonArray() ? S().getAsJsonArray("claimed") : new JsonArray();
        for (JsonElement e : ca) claimed.add(e.getAsInt());
        int x = px + 14;
        int y = py + HEAD + 10;
        if (!on) {
            Ui.text(ms, "Calendarul de advent este oprit pe acest server.", x, y, Theme.MUTED);
        } else if (today == 0) {
            Ui.text(ms, "Calendarul de advent este activ doar intre 1 si 24 decembrie.", x, y, Theme.MUTED);
        } else {
            Ui.text(ms, "Azi este " + today + " decembrie. Deschide usa zilei!", x, y, Theme.TEXT);
        }
        y += 16;
        JsonArray days = S().has("days") && S().get("days").isJsonArray() ? S().getAsJsonArray("days") : new JsonArray();
        int cw = 82;
        int ch = 50;
        for (int d = 1; d <= 24; d++) {
            final int day = d;
            int cx = x + ((d - 1) % 6) * (cw + 6);
            int cy = y + ((d - 1) / 6) * (ch + 6);
            boolean done = claimed.contains(d);
            boolean open = today > 0 && on && !done && (d == today || (catchUp && d < today));
            int bg = done ? Theme.PANEL_3 : (open ? 0xFF7A2A2A : Theme.PANEL_2);
            Ui.round(ms, cx, cy, cw, ch, bg);
            if (d == sel) Ui.frame(ms, cx, cy, cw, ch, bg, Theme.ACCENT);
            Ui.text(ms, String.valueOf(d), cx + 6, cy + 5, Theme.TEXT);
            Ui.textCenter(ms, done ? "deschis" : (open ? "DESCHIDE" : (today > 0 && d > today ? "inca nu" : "-")), cx + cw / 2, cy + 30, done ? Theme.OK : (open ? Theme.ACCENT : Theme.FAINT));
            hit(cx, cy, cw, ch, () -> sel = day);
        }
        int dy = y + 4 * (ch + 6) + 4;
        if (sel >= 1 && sel <= days.size()) {
            JsonObject r = days.get(sel - 1).getAsJsonObject();
            String label = r.has("label") ? r.get("label").getAsString() : "";
            int money = num(r, "money");
            Ui.text(ms, "Ziua " + sel + ": " + (label.isEmpty() ? "recompensa" : label) + (money > 0 ? "  (+" + money + "$)" : ""), x, dy + 4, Theme.TEXT);
            boolean can = on && today > 0 && !claimed.contains(sel) && (sel == today || (catchUp && sel < today));
            final int d = sel;
            button(ms, "DESCHIDE USA", px + pw - 150, dy, 136, 18, mx, my, can, Theme.ACCENT, () -> {
                JsonObject o = new JsonObject();
                o.addProperty("day", d);
                WinterClient.act("claim", o);
            });
        }
        if (S().has("admin") && S().get("admin").getAsBoolean()) {
            int ay = py + ph - 24;
            Ui.text(ms, "ADMIN  ninsoare:", x, ay + 4, Theme.MUTED);
            String mode = S().has("snowMode") ? S().get("snowMode").getAsString() : "auto";
            int cx = x + 100;
            for (String m : new String[] {"auto", "on", "off"}) {
                final String mm = m;
                chip(ms, m.toUpperCase(), cx, ay, 44, 16, mx, my, m.equals(mode), Theme.ACCENT, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("mode", mm);
                    WinterClient.act("snow_mode", o);
                });
                cx += 46;
            }
            boolean coldOn = !S().has("coldOn") || S().get("coldOn").getAsBoolean();
            button(ms, coldOn ? "FRIG: PORNIT" : "FRIG: OPRIT", cx + 10, ay, 110, 16, mx, my, true, coldOn ? Theme.PANEL_3 : Theme.BAD,
                () -> WinterClient.act("cold_toggle", new JsonObject()));
            Ui.text(ms, "Recompense: winter.yml", cx + 130, ay + 4, Theme.FAINT);
        }
    }
}
