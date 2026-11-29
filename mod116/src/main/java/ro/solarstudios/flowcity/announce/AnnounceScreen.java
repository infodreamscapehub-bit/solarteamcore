package ro.solarstudios.flowcity.announce;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Modulul FAdmin "Anunțuri": bara laterala cu sectiunile (Live Stream, Știri oficiale, Evenimente, Update-uri, Mentenanță, Urgențe,
 * Social Media), Programate, Istoric si Setări. In fiecare sectiune alegi tipul, completezi formularul lui si vezi previzualizarea
 * exact ca pe ecranul jucatorilor, apoi publici (cu confirmare). Drepturile, validarea, programarea, Discord-ul si detectarea automata
 * sunt ale serverului; aici doar se cere si se afiseaza.
 */
final class AnnounceScreen extends FScreen {
    private static final String[] SENDER = {"SELF", "INSTITUTION", "FOUNDERS"};

    /** Pagina curenta: id de sectiune (LIVE, NEWS, ...) sau SCHEDULED / HISTORY / SETTINGS. */
    private String page = "LIVE";
    private String kindSel = "";
    private String lastKind = "";
    private int cat;
    private int sender;
    private boolean closable = true;
    private boolean sound = true;
    private boolean confirmed;
    private boolean toMc = true;
    private boolean toDiscord;
    private int scroll;
    private int ticks;
    private final Set<String> seeded = new HashSet<>();

    AnnounceScreen() {
        super("Anunțuri", 780, 470);
        setText("secs", "12");
        setText("delay", "0");
        setText("rep", "1");
        setText("every", "10");
    }

    void result(boolean ok, String msg) {
        if (!msg.isEmpty()) toast(msg, !ok);
        if (ok && !page.equals("SETTINGS")) {
            setText("title", "");
            setText("text", "");
            setText("desc", "");
            setText("url", "");
            setText("thumb", "");
            setText("game", "");
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % 100 == 0) AnnounceClient.act("info");
    }

    // ------------------------------------------------------------------ date de la server

    private JsonObject info() {
        return AnnounceClient.info;
    }

    private boolean bool(String k) {
        return JsonClientModule.bool(info(), k, false);
    }

    private static JsonObject obj(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : new JsonObject();
    }

    private static JsonArray arr(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private static int lim(JsonObject info, String k, int def) {
        return JsonClientModule.integer(obj(info, "limits"), k, def);
    }

    private int parse(String id, int def) {
        try {
            return Integer.parseInt(text(id).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private List<JsonObject> kindsOf(String section, boolean onlyAllowed) {
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement e : arr(info(), "kinds")) {
            if (!e.isJsonObject()) continue;
            JsonObject k = e.getAsJsonObject();
            if (!section.equals(JsonClientModule.str(k, "section", ""))) continue;
            if (onlyAllowed && !JsonClientModule.bool(k, "allowed", false)) continue;
            out.add(k);
        }
        return out;
    }

    private JsonObject kindInfo(String id) {
        for (JsonElement e : arr(info(), "kinds")) {
            if (e.isJsonObject() && id.equals(JsonClientModule.str(e.getAsJsonObject(), "id", ""))) return e.getAsJsonObject();
        }
        return null;
    }

    private String kindLabel(String id) {
        JsonObject k = kindInfo(id);
        return k == null ? id : JsonClientModule.str(k, "label", id);
    }

    private List<JsonObject> sections() {
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement e : arr(info(), "sections")) {
            if (!e.isJsonObject()) continue;
            JsonObject s = e.getAsJsonObject();
            if (!kindsOf(JsonClientModule.str(s, "id", ""), true).isEmpty() || bool("view")) out.add(s);
        }
        return out;
    }

    private boolean sectionDiscord(String sec) {
        for (JsonElement e : arr(info(), "sections")) {
            if (e.isJsonObject() && sec.equals(JsonClientModule.str(e.getAsJsonObject(), "id", ""))) return JsonClientModule.bool(e.getAsJsonObject(), "discord", false);
        }
        return false;
    }

    private List<String> allowedCats() {
        List<String> out = new ArrayList<>();
        for (JsonElement e : arr(info(), "cats")) {
            if (!e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            if (JsonClientModule.bool(o, "allowed", false)) out.add(JsonClientModule.str(o, "id", "GENERAL"));
        }
        if (out.isEmpty()) out.add("GENERAL");
        return out;
    }

    private String curCat() {
        List<String> l = allowedCats();
        return l.get(Math.floorMod(cat, l.size()));
    }

    private List<String> senders() {
        List<String> out = new ArrayList<>();
        out.add("SELF");
        out.add("INSTITUTION");
        if (bool("founder")) out.add("FOUNDERS");
        return out;
    }

    private String curSender() {
        List<String> l = senders();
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

    private static String prioOf(String kind) {
        switch (kind) {
            case "EMERGENCY":
                return "URGENT";
            case "MAINTENANCE":
            case "EVENT_STARTING":
            case "IMPORTANT_NEWS":
            case "FOUNDER":
            case "YOUTUBE_LIVE":
            case "TIKTOK_LIVE":
            case "TWITCH_LIVE":
            case "KICK_LIVE":
                return "IMPORTANT";
            default:
                return "INFO";
        }
    }

    // ------------------------------------------------------------------ previzualizare

    private AnnounceHud.Banner draft(JsonObject kind) {
        String kid = JsonClientModule.str(kind, "id", "");
        boolean live = JsonClientModule.bool(kind, "live", false);
        AnnounceHud.Banner b = new AnnounceHud.Banner();
        b.kind = kid;
        b.platform = JsonClientModule.str(kind, "platform", "");
        b.creator = text("creator").isEmpty() ? (live ? "Numele creatorului" : "") : text("creator");
        b.game = text("game");
        b.url = text("url");
        b.live = live && confirmed;
        b.anim = JsonClientModule.bool(info(), "animations", true);
        b.timeStr = new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date());
        b.title = text("title").isEmpty() ? (live ? "Titlul transmisiunii" : "Titlul anunțului") : text("title");
        if (!text("text").isEmpty()) b.text = text("text");
        else b.text = live ? b.creator + " transmite acum. Intră în stream!" : "Mesajul tău apare aici, exact cum îl vor vedea jucătorii.";
        String snd = "FOUNDER".equals(kid) ? "FOUNDERS" : live ? "SELF" : curSender();
        b.from = "FOUNDERS".equals(snd) ? JsonClientModule.str(info(), "founders", "Fondatorii FlowCity")
            : "INSTITUTION".equals(snd) ? AnnounceHud.catLabel(effectiveCat(kind)) : JsonClientModule.str(info(), "name", "");
        b.cat = effectiveCat(kind);
        b.prio = prioOf(kid);
        b.closable = closable;
        b.secs = Math.max(3, parse("secs", 12));
        return b;
    }

    private String effectiveCat(JsonObject kind) {
        if (JsonClientModule.bool(kind, "catFree", false)) return curCat();
        return JsonClientModule.str(kind, "cat", "GENERAL");
    }

    // ------------------------------------------------------------------ desen

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        FTheme.accent = AnnounceHud.ORANGE;
        top(g, "ANUNȚURI", "Tipuri oficiale, transmisiuni LIVE, programare și istoric", mx, my);
        if (AnnounceClient.infoAt == 0) {
            if (ticks > 40) FUi.empty(g, "search", "Serverul nu răspunde", "Pluginul FlowCityBridge lipsește sau e vechi.", px + pw / 2f, py + ph / 2f - 10, pw - 60);
            else FUi.empty(g, "clock", "Se încarcă...", "", px + pw / 2f, py + ph / 2f - 10, pw - 60);
            return;
        }
        if (!bool("view")) {
            FUi.empty(g, "lock", "Fără acces", "Ai nevoie de flowcity.announcements.view (sau create/broadcast/manage) în LuckPerms.", px + pw / 2f, py + ph / 2f - 10, pw - 80);
            return;
        }
        drawSidebar(g, mx, my);
        float x0 = px + 148;
        if (page.equals("HISTORY")) drawHistory(g, x0, py + 62, false, mx, my);
        else if (page.equals("SCHEDULED")) drawHistory(g, x0, py + 62, true, mx, my);
        else if (page.equals("SETTINGS")) drawSettings(g, x0, py + 62, mx, my);
        else if (!bool("broadcast")) FUi.empty(g, "lock", "Doar vizualizare", "Pentru a trimite ai nevoie de flowcity.announcements.broadcast.", x0 + (pw - 148) / 2f, py + ph / 2f, pw - 200);
        else drawCompose(g, x0, py + 62, mx, my);
        drawModal(g, "Publică anunțul", modalText(), "Publică", "Anulează", false, mx, my);
    }

    private String modalText() {
        JsonObject k = kindInfo(kindSel);
        String s = "Anunțul ajunge acum la jucătorii conectați (sau la ora programată).";
        if (k != null && JsonClientModule.bool(k, "live", false)) {
            s = confirmed ? "Anunțul spune că transmisiunea este LIVE. Confirmi că rulează chiar acum?"
                : "Anunțul NU va afirma că transmisiunea este LIVE (neconfirmat).";
            if (toDiscord) s += " Se postează și pe Discord.";
        }
        return s;
    }

    private void drawSidebar(GuiGraphics g, int mx, int my) {
        float sx = px + 14;
        float sw = 124f;
        float y = py + 62;
        FTheme.divider(g, sx + sw + 5, py + 58, ph - 74);
        t(g, "TIPURI", sx + 4, y + 4, 5.6f, FTheme.FAINT);
        y += 9;
        for (JsonObject s : sections()) {
            final String id = JsonClientModule.str(s, "id", "");
            sideItem(g, "an-s-" + id, JsonClientModule.str(s, "label", id), sx, y, sw, page.equals(id), mx, my);
            hit((int) sx, (int) y, (int) sw, 22, () -> go(id));
            y += 25;
        }
        y += 6;
        t(g, "GESTIONARE", sx + 4, y + 4, 5.6f, FTheme.FAINT);
        y += 9;
        sideItem(g, "an-s-sch", "Programate", sx, y, sw, page.equals("SCHEDULED"), mx, my);
        hit((int) sx, (int) y, (int) sw, 22, () -> go("SCHEDULED"));
        y += 25;
        sideItem(g, "an-s-his", "Istoric", sx, y, sw, page.equals("HISTORY"), mx, my);
        hit((int) sx, (int) y, (int) sw, 22, () -> go("HISTORY"));
        y += 25;
        if (bool("manage")) {
            sideItem(g, "an-s-set", "Setări", sx, y, sw, page.equals("SETTINGS"), mx, my);
            hit((int) sx, (int) y, (int) sw, 22, () -> go("SETTINGS"));
        }
    }

    private boolean sideItem(GuiGraphics g, String id, String label, float x, float y, float w, boolean sel, int mx, int my) {
        boolean hov = inr(mx, my, x, y, w, 22);
        if (sel) Gfx.rrect(g, x, y, w, 22, 7, (0x40 << 24) | (AnnounceHud.ORANGE & 0xFFFFFF));
        else if (hov) Gfx.rrect(g, x, y, w, 22, 7, 0x18FFFFFF);
        if (sel) Gfx.rrect(g, x, y + 5, 2.4f, 12, 1.2f, AnnounceHud.ORANGE);
        tx(g, clip(label, w - 20, 7.4f, true), x + 10, y + 14.5f, 7.4f, sel ? FTheme.TEXT : FTheme.MUTED);
        return hov;
    }

    private void go(String p) {
        page = p;
        scroll = 0;
        seeded.clear();
        if (!p.equals("HISTORY") && !p.equals("SCHEDULED") && !p.equals("SETTINGS")) kindSel = "";
        AnnounceClient.act("info");
    }

    private float field(GuiGraphics g, String id, String label, String hint, float x, float y, float w, int max, int mx, int my) {
        t(g, label, x, y + 6, 6.2f, FTheme.FAINT);
        input(g, id, hint, x, y + 9, w, 20, max, mx, my);
        return 36f;
    }

    private void drawCompose(GuiGraphics g, float x, float y, int mx, int my) {
        JsonObject inf = info();
        List<JsonObject> kinds = kindsOf(page, true);
        if (kinds.isEmpty()) {
            FUi.empty(g, "lock", "Niciun tip disponibil", "Nu ai dreptul pe tipurile din această secțiune sau platforma e dezactivată.", x + (pw - 148) / 2f, py + ph / 2f, pw - 220);
            return;
        }
        JsonObject kind = null;
        for (JsonObject k : kinds) if (JsonClientModule.str(k, "id", "").equals(kindSel)) kind = k;
        if (kind == null) {
            kind = kinds.get(0);
            kindSel = JsonClientModule.str(kind, "id", "");
        }
        final String kid = kindSel;
        if (!kid.equals(lastKind)) {
            lastKind = kid;
            setText("secs", String.valueOf(JsonClientModule.integer(kind, "secs", 12)));
            sound = JsonClientModule.bool(kind, "sound", true);
            confirmed = false;
            toDiscord = false;
        }
        boolean live = JsonClientModule.bool(kind, "live", false);
        boolean link = JsonClientModule.bool(kind, "link", false);
        float lw = 282f;

        // tipul
        float cx = x;
        if (kinds.size() > 1) {
            for (JsonObject k : kinds) {
                final String id = JsonClientModule.str(k, "id", "");
                cx += chipAt(g, "an-k-" + id, JsonClientModule.str(k, "label", id), cx, y, 18, id.equals(kid), mx, my, () -> kindSel = id);
            }
        } else {
            t(g, JsonClientModule.str(kind, "label", kid), x, y + 12, 8f, FTheme.TEXT);
        }
        y += 26;
        float fy = y;
        if (live) {
            fy += field(g, "creator", "Creator", "Numele canalului / streamerului", x, fy, lw, 60, mx, my);
            fy += field(g, "title", "Titlul transmisiunii (" + text("title").length() + "/" + lim(inf, "titleMax", 48) + ")", "Titlul stream-ului", x, fy, lw, 200, mx, my);
            fy += field(g, "url", "Link către transmisiune (https)", "https://...", x, fy, lw, 500, mx, my);
            fy += field(g, "thumb", "Link thumbnail (https, opțional)", "https://.../imagine.png", x, fy, lw, 500, mx, my);
            fy += field(g, "desc", "Descriere (opțional)", "Despre ce e transmisiunea", x, fy, lw, 300, mx, my);
            fy += field(g, "text", "Mesajul anunțului (gol = mesaj implicit)", "Ex.: Intră acum în stream!", x, fy, lw, lim(inf, "textMax", 240), mx, my);
            float hw = (lw - 6) / 2f;
            t(g, "Joc / categorie", x, fy + 6, 6.2f, FTheme.FAINT);
            t(g, "Durată (sec)", x + hw + 6, fy + 6, 6.2f, FTheme.FAINT);
            input(g, "game", "Opțional", x, fy + 9, hw, 20, 60, mx, my);
            input(g, "secs", "20", x + hw + 6, fy + 9, hw, 20, 3, mx, my);
            fy += 36;
        } else {
            boolean showFrom = !"FOUNDER".equals(kid);
            if (showFrom || JsonClientModule.bool(kind, "catFree", false)) {
                float rx = x;
                if (showFrom) {
                    t(g, "Expeditor", rx, fy + 6, 6.2f, FTheme.FAINT);
                    chipAt(g, "an-snd0", senderLabel(curSender()), rx, fy + 9, 18, true, mx, my, () -> sender++);
                }
                if (JsonClientModule.bool(kind, "catFree", false)) {
                    t(g, "Categorie", x + lw / 2f + 3, fy + 6, 6.2f, FTheme.FAINT);
                    chipAt(g, "an-cat", AnnounceHud.catLabel(curCat()), x + lw / 2f + 3, fy + 9, 18, true, mx, my, () -> cat++);
                }
                fy += 36;
            }
            fy += field(g, "title", "Titlu (" + text("title").length() + "/" + lim(inf, "titleMax", 48) + ")", "Ex.: Restart programat", x, fy, lw, lim(inf, "titleMax", 48), mx, my);
            fy += field(g, "text", "Mesaj (" + text("text").length() + "/" + lim(inf, "textMax", 240) + ")", "Mesajul anunțului", x, fy, lw, lim(inf, "textMax", 240), mx, my);
            if (link) {
                fy += field(g, "creator", "Platformă / cont", "Ex.: Instagram @flowcity", x, fy, lw, 60, mx, my);
                fy += field(g, "url", "Link (https, pe domeniile permise)", "https://...", x, fy, lw, 500, mx, my);
            }
            float hw = (lw - 6) / 2f;
            t(g, "Durată (sec)", x, fy + 6, 6.2f, FTheme.FAINT);
            input(g, "secs", "12", x, fy + 9, hw, 20, 3, mx, my);
            fy += 36;
        }
        // comutatoare
        float tx = x;
        if (live) tx += chipAt(g, "an-conf", confirmed ? "LIVE confirmat" : "LIVE neconfirmat", tx, fy + 2, 18, confirmed, mx, my, () -> confirmed = !confirmed);
        tx += chipAt(g, "an-snd", sound ? "Sunet: ON" : "Sunet: OFF", tx, fy + 2, 18, sound, mx, my, () -> sound = !sound);
        if (live) {
            tx += chipAt(g, "an-mc", toMc ? "Minecraft: ON" : "Minecraft: OFF", tx, fy + 2, 18, toMc, mx, my, () -> toMc = !toMc);
            final boolean dOk = sectionDiscord(JsonClientModule.str(kind, "section", ""));
            chipAt(g, "an-dc", toDiscord ? "Discord: ON" : "Discord: OFF", tx, fy + 2, 18, toDiscord, mx, my, () -> {
                if (!dOk) toast("Discord nu e configurat (webhook în announcements.yml).", true);
                else toDiscord = !toDiscord;
            });
        } else {
            chipAt(g, "an-cl", closable ? "Închidere: da" : "Închidere: nu", tx, fy + 2, 18, closable, mx, my, () -> closable = !closable);
        }
        if (live && !confirmed) t(g, "Fără confirmare, banda arată STREAM, nu LIVE.", x, fy + 32, 6f, FTheme.WARN);

        // dreapta: previzualizare + programare + butoane
        float rx = x + lw + 20;
        float rw = px + pw - 16 - rx;
        float bw0 = 540f;
        float scale = Math.min(0.62f, rw / bw0);
        AnnounceHud.Banner b = draft(kind);
        float bh = b.height();
        t(g, "Previzualizare", rx, y + 8, 6.4f, FTheme.FAINT);
        float cardH = bh * scale + 14;
        card(g, rx - 4, y + 14, rw + 8, cardH);
        g.pose().pushPose();
        g.pose().translate(rx + (rw - bw0 * scale) / 2f, y + 21, 0);
        g.pose().scale(scale, scale, 1f);
        AnnounceHud.draw(g, b, 0, 0, bw0, 1f, 0.35f, System.currentTimeMillis() / 1000.0);
        g.pose().popPose();
        float sy = y + 14 + cardH + 12;
        float cw3 = (rw - 12) / 3f;
        t(g, "Peste (min)", rx, sy + 6, 6.2f, FTheme.FAINT);
        t(g, "Repetări", rx + cw3 + 6, sy + 6, 6.2f, FTheme.FAINT);
        input(g, "delay", "0", rx, sy + 9, cw3, 20, 4, mx, my);
        input(g, "rep", "1", rx + cw3 + 6, sy + 9, cw3, 20, 2, mx, my);
        if (parse("rep", 1) > 1) {
            t(g, "La fiecare (min)", rx + 2 * (cw3 + 6), sy + 6, 6.2f, FTheme.FAINT);
            input(g, "every", "10", rx + 2 * (cw3 + 6), sy + 9, cw3, 20, 4, mx, my);
        }
        drawActive(g, rx - 4, sy + 40, rw + 8, mx, my);
        float by = py + ph - 62;
        btn(g, "an-prev", "Arată pe ecranul meu", "eye", rx - 4, by, rw + 8, 22, FUi.GHOST, true, mx, my, () -> {
            AnnounceHud.Banner pb = draft(kindInfo(kindSel) == null ? new JsonObject() : kindInfo(kindSel));
            pb.secs = Math.min(pb.secs, 6);
            pb.id = -1;
            AnnounceHud.show(pb);
        });
        boolean ready = live ? !text("creator").isEmpty() && !text("title").isEmpty() && !text("url").isEmpty() : !text("title").isEmpty() && !text("text").isEmpty();
        final JsonObject kf = kind;
        btn(g, "an-send", live ? "PUBLICĂ TRANSMISIUNEA" : "PUBLICĂ LIVE", "bell", rx - 4, by + 28, rw + 8, 24, FUi.PRIMARY, ready, mx, my, () -> {
            int secs = parse("secs", 12);
            if (secs < lim(inf, "secsMin", 3) || secs > lim(inf, "secsMax", 60)) {
                toast("Durata: " + lim(inf, "secsMin", 3) + "–" + lim(inf, "secsMax", 60) + " secunde.", true);
                return;
            }
            openModal(() -> AnnounceClient.act("send", payload(kf)));
        });
        int rep = parse("rep", 1);
        int delay = parse("delay", 0);
        String when = delay > 0 ? "Se publică peste " + delay + " min" : "Se publică imediat";
        if (rep > 1) when += ", de " + rep + " ori";
        t(g, clip(when, rw + 8, 6.4f, false), rx - 4, by - 6, 6.4f, FTheme.MUTED);
    }

    private JsonObject payload(JsonObject kind) {
        String kid = JsonClientModule.str(kind, "id", "");
        boolean live = JsonClientModule.bool(kind, "live", false);
        JsonObject o = new JsonObject();
        o.addProperty("kind", kid);
        o.addProperty("title", text("title"));
        o.addProperty("text", text("text"));
        o.addProperty("sender", "FOUNDER".equals(kid) ? "FOUNDERS" : live ? "SELF" : curSender());
        o.addProperty("cat", effectiveCat(kind));
        o.addProperty("closable", closable);
        o.addProperty("prio", prioOf(kid));
        o.addProperty("secs", parse("secs", 12));
        o.addProperty("sound", sound);
        o.addProperty("delay", Math.max(0, parse("delay", 0)));
        int rep = Math.max(1, parse("rep", 1));
        o.addProperty("repeat", rep);
        o.addProperty("every", rep > 1 ? parse("every", 10) : 0);
        o.addProperty("creator", text("creator"));
        o.addProperty("desc", text("desc"));
        o.addProperty("game", text("game"));
        o.addProperty("url", text("url"));
        o.addProperty("thumb", text("thumb"));
        o.addProperty("confirmed", live && confirmed);
        o.addProperty("mc", !live || toMc);
        o.addProperty("discord", live && toDiscord);
        return o;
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

    // ------------------------------------------------------------------ programate / istoric

    private void drawHistory(GuiGraphics g, float x, float y, boolean scheduled, int mx, int my) {
        List<JsonObject> rows = new ArrayList<>();
        for (JsonElement e : arr(info(), "history")) {
            if (!e.isJsonObject()) continue;
            JsonObject r = e.getAsJsonObject();
            boolean sch = "SCHEDULED".equals(JsonClientModule.str(r, "status", ""));
            if (sch == scheduled) rows.add(r);
        }
        float w = px + pw - 16 - x;
        float rowH = 40f;
        float avail = ph - (y - py) - 14;
        int per = Math.max(1, (int) (avail / (rowH + 4)));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - per)));
        if (rows.isEmpty()) {
            FUi.empty(g, "clock", scheduled ? "Nimic programat" : "Niciun anunț încă", scheduled ? "Anunțurile programate apar aici." : "Anunțurile trimise apar aici.", x + w / 2f, y + 70, w);
            return;
        }
        float ry = y;
        for (int i = scroll; i < Math.min(rows.size(), scroll + per); i++) {
            JsonObject r = rows.get(i);
            card(g, x, ry, w, rowH);
            long ts = (long) JsonClientModule.num(r, "ts", 0);
            String when = new java.text.SimpleDateFormat("dd.MM HH:mm").format(new java.util.Date(scheduled ? (long) JsonClientModule.num(r, "nextAt", ts) : ts));
            t(g, when, x + 10, ry + 15, 6.6f, FTheme.FAINT);
            String kind = JsonClientModule.str(r, "kind", "");
            String lab = kind.isEmpty() ? AnnounceHud.catLabel(JsonClientModule.str(r, "cat", "GENERAL")) : kindLabel(kind);
            tx(g, clip(JsonClientModule.str(r, "title", ""), w - 300, 8f, true), x + 66, ry + 15, 8f, FTheme.TEXT);
            String sub = lab + " · " + JsonClientModule.str(r, "by", "");
            if (!kind.isEmpty() && !JsonClientModule.str(r, "creator", "").isEmpty()) sub += " · " + JsonClientModule.str(r, "creator", "");
            if (JsonClientModule.bool(r, "auto", false)) sub += " · auto";
            String ds = JsonClientModule.str(r, "discordStatus", "");
            if (!ds.isEmpty()) sub += " · Discord: " + ds;
            t(g, clip(sub, w - 200, 6.4f, false), x + 66, ry + 28, 6.4f, FTheme.MUTED);
            String st = JsonClientModule.str(r, "status", "");
            int col = "SENT".equals(st) || "DISCORD".equals(st) ? FTheme.OK : "CANCELLED".equals(st) || "STOPPED".equals(st) || "ENDED".equals(st) ? FTheme.FAINT : FTheme.WARN;
            String sl = "SENT".equals(st) ? "TRIMIS" : "DISCORD".equals(st) ? "DISCORD" : "CANCELLED".equals(st) ? "ANULAT" : "STOPPED".equals(st) ? "OPRIT" : "ENDED".equals(st) ? "ÎNCHEIAT" : "PROGRAMAT";
            float pwid = Gfx.width(sl, 6.4f, true) + 10f;
            pill(g, sl, x + w - 10 - pwid, ry + 7, col);
            final long id = (long) JsonClientModule.num(r, "id", -1);
            if ("SCHEDULED".equals(st)) {
                btn(g, "an-c" + id, "Anulează", null, x + w - 78, ry + 21, 68, 14, FUi.DANGER, true, mx, my, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    AnnounceClient.act("cancel", o);
                });
            } else if (!kind.isEmpty() && !"ENDED".equals(st) && !"CANCELLED".equals(st) && !"STOPPED".equals(st)) {
                btn(g, "an-e" + id, "Încheie", null, x + w - 78, ry + 21, 68, 14, FUi.GHOST, true, mx, my, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    AnnounceClient.act("end", o);
                });
            }
            ry += rowH + 4;
        }
        if (rows.size() > per) FUi.scrollbar(g, x + w + 3, y, avail, rows.size(), per, scroll);
    }

    // ------------------------------------------------------------------ setari

    private void set(String k, String v) {
        JsonObject o = new JsonObject();
        o.addProperty("k", k);
        o.addProperty("v", v);
        AnnounceClient.act("set", o);
    }

    private void drawSettings(GuiGraphics g, float x, float y, int mx, int my) {
        JsonObject st = obj(info(), "settings");
        JsonObject pls = obj(st, "platforms");
        float w = px + pw - 16 - x;
        t(g, "Detectare automată (doar prin API-uri oficiale; Kick și TikTok rămân manuale)", x, y + 8, 6.6f, FTheme.MUTED);
        final boolean det = JsonClientModule.bool(st, "detect", false);
        chipAt(g, "an-det", det ? "Detectare: ON" : "Detectare: OFF", x, y + 14, 18, det, mx, my, () -> set("detect", String.valueOf(!det)));
        float ry = y + 42;
        for (String pf : new String[] {"YOUTUBE", "TIKTOK", "TWITCH", "KICK"}) {
            JsonObject p = obj(pls, pf);
            card(g, x, ry, w, 66);
            String label = JsonClientModule.str(p, "label", pf);
            tx(g, label, x + 12, ry + 18, 9f, FTheme.TEXT);
            boolean autoSup = JsonClientModule.bool(p, "autoSupported", false);
            boolean autoReady = JsonClientModule.bool(p, "autoReady", false);
            String stat = !autoSup ? "Doar manual (fără API oficial verificat)" : autoReady ? "Detectare automată disponibilă" : "Lipsesc cheile API din announcements.yml";
            t(g, stat, x + 12, ry + 30, 6.2f, autoReady ? FTheme.OK : FTheme.MUTED);
            t(g, JsonClientModule.bool(p, "hasIcon", false) ? "Icon oficial încărcat" : "Icon generic (pune PNG în announce-icons/)", x + 12, ry + 41, 6.0f, FTheme.FAINT);
            final boolean en = JsonClientModule.bool(p, "enabled", true);
            final boolean dc = JsonClientModule.bool(p, "discord", false);
            chipAt(g, "an-en-" + pf, en ? "Activ" : "Dezactivat", x + 12, ry + 45, 16, en, mx, my, () -> set("platform." + pf + ".enabled", String.valueOf(!en)));
            chipAt(g, "an-dd-" + pf, dc ? "Discord: ON" : "Discord: OFF", x + 70, ry + 45, 16, dc, mx, my, () -> set("platform." + pf + ".discord", String.valueOf(!dc)));
            String aid = "acc-" + pf;
            if (seeded.add(aid) && !focused(aid)) setText(aid, JsonClientModule.str(p, "account", ""));
            float ax = x + w - 230;
            t(g, autoSup ? (pf.equals("YOUTUBE") ? "ID canal (UC...)" : "Utilizator") : "Cont (opțional)", ax, ry + 18, 6.0f, FTheme.FAINT);
            input(g, aid, "cont", ax, ry + 22, 150, 20, 64, mx, my);
            btn(g, "an-sv-" + pf, "Salvează", null, ax + 156, ry + 22, 64, 20, FUi.GHOST, true, mx, my, () -> set("platform." + pf + ".account", text(aid).trim()));
            ry += 72;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, scroll - (int) Math.signum(delta));
        return true;
    }
}
