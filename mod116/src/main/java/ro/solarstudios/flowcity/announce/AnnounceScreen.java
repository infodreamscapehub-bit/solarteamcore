package ro.solarstudios.flowcity.announce;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.compat.GuiGraphics;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Modulul FAdmin "Live Announcements": compune (categorie, titlu, mesaj, expeditor, prioritate, durată, programare/repetare, sunet),
 * previzualizare live, trimite LIVE, oprește anunțul activ, istoric cu cine a trimis. Drepturile (view/create/broadcast/manage), categoriile
 * permise, limitele si validarea sunt ale serverului; aici doar se cere si se afiseaza.
 */
final class AnnounceScreen extends FScreen {
    private static final String[] PRIO = {"INFO", "IMPORTANT", "URGENT"};
    private static final String[] PRIO_RO = {"Info", "Important", "Urgent"};

    private int tab;
    private int cat;
    private int sender;
    private boolean closable = true;
    private int prio;
    private boolean sound = true;
    private int scroll;
    private int ticks;
    private String pendingErr = "";

    AnnounceScreen() {
        super("Anunțuri LIVE", 600, 400);
        setText("secs", "8");
        setText("delay", "0");
        setText("rep", "1");
        setText("every", "10");
    }

    void result(boolean ok, String msg) {
        if (!msg.isEmpty()) toast(msg, !ok);
        if (ok) {
            setText("title", "");
            setText("text", "");
            tab = 1;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % 100 == 0) AnnounceClient.act("info");
    }

    private JsonObject info() {
        return AnnounceClient.info;
    }

    private static int lim(JsonObject info, String k, int def) {
        JsonObject l = info.has("limits") && info.get("limits").isJsonObject() ? info.getAsJsonObject("limits") : new JsonObject();
        return JsonClientModule.integer(l, k, def);
    }

    private int parse(String id, int def) {
        try {
            return Integer.parseInt(text(id).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static final String[] SENDER = {"SELF", "INSTITUTION", "FOUNDERS"};

    private boolean bool(String k) {
        return JsonClientModule.bool(info(), k, false);
    }

    /** Categoriile pe care le poti folosi (campul allowed de la server), in ordinea din meniu. */
    private java.util.List<String> allowedCats() {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (info().has("cats") && info().get("cats").isJsonArray()) {
            for (JsonElement e : info().getAsJsonArray("cats")) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (JsonClientModule.bool(o, "allowed", false)) out.add(JsonClientModule.str(o, "id", "GENERAL"));
            }
        }
        if (out.isEmpty()) out.add("GENERAL");
        return out;
    }

    private String curCat() {
        java.util.List<String> l = allowedCats();
        return l.get(Math.floorMod(cat, l.size()));
    }

    private java.util.List<String> senders() {
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add("SELF");
        out.add("INSTITUTION");
        if (bool("founder")) out.add("FOUNDERS");
        return out;
    }

    private String curSender() {
        java.util.List<String> l = senders();
        return l.get(Math.floorMod(sender, l.size()));
    }

    private String senderLabel(String snd) {
        switch (snd) {
            case "FOUNDERS":
                return JsonClientModule.str(info(), "founders", "Fondatorii FlowCity");
            case "INSTITUTION":
                return "Instituția categoriei";
            default:
                return "Numele meu";
        }
    }

    private AnnounceHud.Banner draft() {
        AnnounceHud.Banner b = new AnnounceHud.Banner();
        b.title = text("title").isEmpty() ? "Titlul anunțului" : text("title");
        b.text = text("text").isEmpty() ? "Mesajul tău apare aici, exact cum îl vor vedea jucătorii." : text("text");
        String snd = curSender();
        b.from = "FOUNDERS".equals(snd) ? JsonClientModule.str(info(), "founders", "Fondatorii FlowCity")
            : "INSTITUTION".equals(snd) ? AnnounceHud.catLabel(curCat()) : JsonClientModule.str(info(), "name", "");
        b.cat = curCat();
        b.prio = "EMERGENCY".equals(b.cat) ? "URGENT" : PRIO[prio];
        b.closable = closable;
        b.secs = Math.max(3, parse("secs", 8));
        return b;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        FTheme.accent = AnnounceHud.ORANGE;
        top(g, "ANUNȚURI LIVE", "Bandă pe ecranul cetățenilor, cu categorie și coadă", mx, my);
        float x0 = px + 16;
        if (AnnounceClient.infoAt == 0) {
            if (ticks > 40) FUi.empty(g, "search", "Serverul nu răspunde", "Pluginul FlowCityBridge lipsește sau e vechi.", px + pw / 2f, py + ph / 2f - 10, pw - 60);
            else FUi.empty(g, "clock", "Se încarcă...", "", px + pw / 2f, py + ph / 2f - 10, pw - 60);
            return;
        }
        if (!bool("view")) {
            FUi.empty(g, "lock", "Fără acces", "Ai nevoie de flowcity.announcements.view (sau create/broadcast/manage) în LuckPerms.", px + pw / 2f, py + ph / 2f - 10, pw - 80);
            return;
        }
        float tx = x0;
        tx += chipAt(g, "an-t0", "Compune", tx, py + 58, 18, tab == 0, mx, my, () -> tab = 0);
        chipAt(g, "an-t1", "Istoric", tx, py + 58, 18, tab == 1, mx, my, () -> {
            tab = 1;
            scroll = 0;
            AnnounceClient.act("info");
        });
        if (tab == 0 && !bool("broadcast")) FUi.empty(g, "lock", "Doar vizualizare", "Pentru a trimite ai nevoie de flowcity.announcements.broadcast.", px + pw / 2f, py + ph / 2f, pw - 80);
        else if (tab == 0) drawCompose(g, x0, py + 86, mx, my);
        else drawHistory(g, x0, py + 86, mx, my);
        drawModal(g, "Trimite anunțul", "Anunțul ajunge acum la jucătorii conectați (sau la ora programată). Îl poți opri din ecran cât timp e activ.", "Trimite", "Anulează", false, mx, my);
    }

    private void drawCompose(GuiGraphics g, float x, float y, int mx, int my) {
        JsonObject inf = info();
        float lw = 310f;
        t(g, "Titlu (" + text("title").length() + "/" + lim(inf, "titleMax", 48) + ")", x, y + 6, 6.2f, FTheme.FAINT);
        input(g, "title", "Ex.: Restart programat", x, y + 9, lw, 20, lim(inf, "titleMax", 48), mx, my);
        y += 38;
        t(g, "Mesaj (" + text("text").length() + "/" + lim(inf, "textMax", 240) + ")", x, y + 6, 6.2f, FTheme.FAINT);
        input(g, "text", "Mesajul anunțului", x, y + 9, lw, 20, lim(inf, "textMax", 240), mx, my);
        y += 38;
        t(g, "Categorie", x, y + 6, 6.2f, FTheme.FAINT);
        t(g, "Expeditor", x + lw / 2f + 3, y + 6, 6.2f, FTheme.FAINT);
        float cx;
        chipAt(g, "an-cat", AnnounceHud.catLabel(curCat()), x, y + 9, 18, true, mx, my, () -> cat++);
        chipAt(g, "an-snd0", senderLabel(curSender()), x + lw / 2f + 3, y + 9, 18, true, mx, my, () -> sender++);
        y += 38;
        t(g, "Prioritate", x, y + 6, 6.2f, FTheme.FAINT);
        cx = x;
        for (int i = 0; i < PRIO.length; i++) {
            final int pi = i;
            cx += chipAt(g, "an-p" + i, PRIO_RO[i], cx, y + 9, 18, prio == i, mx, my, () -> prio = pi);
        }
        cx += 6;
        cx += chipAt(g, "an-snd", sound ? "Sunet: ON" : "Sunet: OFF", cx, y + 9, 18, sound, mx, my, () -> sound = !sound);
        chipAt(g, "an-cl", closable ? "Închidere: da" : "Închidere: nu", cx, y + 9, 18, closable, mx, my, () -> closable = !closable);
        y += 38;
        float cw3 = (lw - 12) / 3f;
        t(g, "Durată (sec)", x, y + 6, 6.2f, FTheme.FAINT);
        t(g, "Peste (min)", x + cw3 + 6, y + 6, 6.2f, FTheme.FAINT);
        t(g, "Repetări", x + 2 * (cw3 + 6), y + 6, 6.2f, FTheme.FAINT);
        input(g, "secs", "8", x, y + 9, cw3, 20, 3, mx, my);
        input(g, "delay", "0", x + cw3 + 6, y + 9, cw3, 20, 4, mx, my);
        input(g, "rep", "1", x + 2 * (cw3 + 6), y + 9, cw3, 20, 2, mx, my);
        y += 38;
        if (parse("rep", 1) > 1) {
            t(g, "La fiecare (min)", x, y + 6, 6.2f, FTheme.FAINT);
            input(g, "every", "10", x, y + 9, cw3, 20, 4, mx, my);
        }

        // previzualizare live (aceeasi banda ca pe ecranul jucatorilor, scalata)
        float rx = x + lw + 22;
        float scale = 0.64f;
        float bw0 = 360f;
        float rw = bw0 * scale;
        t(g, "Previzualizare", rx, py + 98, 6.4f, FTheme.FAINT);
        card(g, rx - 6, py + 106, rw + 12, 58);
        AnnounceHud.Banner b = draft();
        g.pose().pushPose();
        g.pose().translate(rx, py + 112, 0);
        g.pose().scale(scale, scale, 1f);
        AnnounceHud.draw(g, b, 0, 0, bw0, 1f, 0.35f, System.currentTimeMillis() / 1000.0);
        g.pose().popPose();
        drawActive(g, rx - 6, py + 172, rw + 12, mx, my);
        float by = py + ph - 66;
        btn(g, "an-prev", "Arată pe ecranul meu", "eye", rx - 6, by, rw + 12, 22, FUi.GHOST, true, mx, my, () -> {
            AnnounceHud.Banner pb = draft();
            pb.secs = Math.min(pb.secs, 6);
            AnnounceHud.show(pb);
        });
        btn(g, "an-send", "TRIMITE LIVE", "bell", rx - 6, by + 28, rw + 12, 24, FUi.PRIMARY, !text("title").isEmpty() && !text("text").isEmpty(), mx, my, () -> {
            if (parse("secs", 8) < lim(inf, "secsMin", 3) || parse("secs", 8) > lim(inf, "secsMax", 60)) {
                toast("Durata: " + lim(inf, "secsMin", 3) + "–" + lim(inf, "secsMax", 60) + " secunde.", true);
                return;
            }
            openModal(() -> AnnounceClient.act("send", payload()));
        });
        int rep = parse("rep", 1);
        int delay = parse("delay", 0);
        String when = delay > 0 ? "Se trimite peste " + delay + " min" : "Se trimite imediat";
        if (rep > 1) when += ", de " + rep + " ori";
        t(g, clip(when, rw + 12, 6.4f, false), rx - 6, by - 6, 6.4f, FTheme.MUTED);
    }

    /** Anuntul activ acum + coada, cu butoane de oprire (serverul verifica daca ai dreptul). */
    private void drawActive(GuiGraphics g, float x, float y, float w, int mx, int my) {
        JsonObject act = info().has("active") && info().get("active").isJsonObject() ? info().getAsJsonObject("active") : null;
        int queued = JsonClientModule.integer(info(), "queued", 0);
        card(g, x, y, w, 60);
        if (act == null) {
            t(g, "Nimic activ pe ecran", x + 10, y + 16, 6.8f, FTheme.MUTED);
            return;
        }
        t(g, "ACTIV ACUM", x + 10, y + 14, 6.2f, FTheme.FAINT);
        tx(g, clip(JsonClientModule.str(act, "title", ""), w - 20, 8f, true), x + 10, y + 26, 8f, FTheme.TEXT);
        t(g, JsonClientModule.integer(act, "left", 0) + " s · " + JsonClientModule.str(act, "by", "") + (queued > 0 ? " · +" + queued + " în coadă" : ""), x + 10, y + 36, 6.2f, FTheme.MUTED);
        float bw = (w - 26) / 2f;
        btn(g, "an-stop", "Oprește", null, x + 8, y + 41, bw, 15, FUi.DANGER, true, mx, my, () -> AnnounceClient.act("stop"));
        btn(g, "an-stopall", "Oprește tot", null, x + 14 + bw, y + 41, bw, 15, FUi.DANGER, true, mx, my, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("all", true);
            AnnounceClient.act("stop", o);
        });
    }

    private JsonObject payload() {
        JsonObject o = new JsonObject();
        o.addProperty("title", text("title"));
        o.addProperty("text", text("text"));
        o.addProperty("sender", curSender());
        o.addProperty("cat", curCat());
        o.addProperty("closable", closable);
        o.addProperty("prio", PRIO[prio]);
        o.addProperty("secs", parse("secs", 8));
        o.addProperty("sound", sound);
        o.addProperty("delay", Math.max(0, parse("delay", 0)));
        int rep = Math.max(1, parse("rep", 1));
        o.addProperty("repeat", rep);
        o.addProperty("every", rep > 1 ? parse("every", 10) : 0);
        return o;
    }

    private void drawHistory(GuiGraphics g, float x, float y, int mx, int my) {
        JsonArray h = info().has("history") && info().get("history").isJsonArray() ? info().getAsJsonArray("history") : new JsonArray();
        float w = pw - 32;
        float rowH = 36f;
        float avail = ph - (y - py) - 14;
        int per = Math.max(1, (int) (avail / (rowH + 4)));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, h.size() - per)));
        if (h.size() == 0) {
            FUi.empty(g, "clock", "Niciun anunț încă", "Anunțurile trimise apar aici.", x + w / 2f, y + 60, w);
            return;
        }
        float ry = y;
        for (int i = scroll; i < Math.min(h.size(), scroll + per); i++) {
            if (!h.get(i).isJsonObject()) continue;
            JsonObject r = h.get(i).getAsJsonObject();
            card(g, x, ry, w, rowH);
            String when = new java.text.SimpleDateFormat("dd.MM HH:mm").format(new java.util.Date((long) JsonClientModule.num(r, "ts", 0)));
            t(g, when, x + 10, ry + 14, 6.6f, FTheme.FAINT);
            tx(g, clip(JsonClientModule.str(r, "title", ""), w - 260, 8f, true), x + 66, ry + 14, 8f, FTheme.TEXT);
            t(g, clip(AnnounceHud.catLabel(JsonClientModule.str(r, "cat", "GENERAL")) + " · " + JsonClientModule.str(r, "from", "") + " · " + JsonClientModule.str(r, "by", "") + " · " + JsonClientModule.str(r, "text", ""), w - 120, 6.4f, false), x + 66, ry + 27, 6.4f, FTheme.MUTED);
            String st = JsonClientModule.str(r, "status", "");
            int col = "SENT".equals(st) ? FTheme.OK : "CANCELLED".equals(st) || "STOPPED".equals(st) ? FTheme.FAINT : FTheme.WARN;
            String lab = "SENT".equals(st) ? "TRIMIS" : "CANCELLED".equals(st) ? "ANULAT" : "STOPPED".equals(st) ? "OPRIT" : "PROGRAMAT";
            float pwid = ro.solarstudios.flowcity.client.ui.Gfx.width(lab, 6.4f, true) + 10f;
            pill(g, lab, x + w - 10 - pwid, ry + 8, col);
            if ("SCHEDULED".equals(st)) {
                final long id = (long) JsonClientModule.num(r, "id", -1);
                btn(g, "an-c" + id, "Anulează", null, x + w - 78, ry + 18, 68, 14, FUi.DANGER, true, mx, my, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    AnnounceClient.act("cancel", o);
                });
            }
            ry += rowH + 4;
        }
        if (h.size() > per) FUi.scrollbar(g, x + w + 3, y, avail, h.size(), per, scroll);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, scroll - (int) Math.signum(delta));
        return true;
    }
}
