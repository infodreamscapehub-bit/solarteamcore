package ro.solarstudios.flowcity.phone.apps;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;

/** Aplicatia Social: feed cu postari de maxim 140 de caractere, like-uri si stergere (autor sau moderator). */
final class SocialScreen extends FlowScreen {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(ZoneId.systemDefault());
    private static final int PER = 6;
    private final EditBox text = field("Ce se intampla in oras?", 140, null);
    private int page;

    SocialScreen() {
        super("Social", 420, 330);
    }

    @Override
    protected List<EditBox> fields() {
        return Collections.singletonList(text);
    }

    @Override
    protected void onEnter(EditBox f) {
        post();
    }

    private void post() {
        String t = text.getValue().trim();
        if (t.isEmpty()) return;
        JsonObject o = new JsonObject();
        o.addProperty("text", t);
        SocialClient.act("post", o);
        text.setValue("");
        page = 0;
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        header(ms, "SOCIAL", "FlowCity", mx, my);
        int x = px + 12;
        int w = pw - 24;
        int y = py + HEAD + 10;
        drawField(ms, text, x, y, w - 76, 18, mx, my);
        button(ms, "POSTEAZA", x + w - 70, y, 70, 18, mx, my, !text.getValue().trim().isEmpty(), Theme.ACCENT, this::post);
        y += 28;
        List<JsonObject> list = new ArrayList<>();
        for (JsonElement e : SocialClient.posts) if (e.isJsonObject()) list.add(e.getAsJsonObject());
        int pages = Math.max(1, (list.size() + PER - 1) / PER);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = page * PER; i < Math.min(list.size(), (page + 1) * PER); i++) {
            JsonObject p = list.get(i);
            int yy = y + (i - page * PER) * 38;
            Ui.round(ms, x, yy, w, 34, Theme.PANEL_2);
            Ui.text(ms, p.get("name").getAsString(), x + 8, yy + 4, Theme.ACCENT);
            Ui.textRight(ms, DT.format(Instant.ofEpochMilli(p.get("ts").getAsLong())), x + w - 8, yy + 4, Theme.FAINT);
            Ui.text(ms, Ui.clip(p.get("text").getAsString(), w - 120), x + 8, yy + 17, Theme.TEXT);
            final long id = p.get("id").getAsLong();
            boolean liked = p.get("liked").getAsBoolean();
            ghost(ms, (liked ? "<3 " : "+ ") + p.get("likes").getAsInt(), x + w - 100, yy + 16, 44, 14, mx, my, () -> {
                JsonObject o = new JsonObject();
                o.addProperty("id", id);
                SocialClient.act("like", o);
            });
            if (p.get("mine").getAsBoolean() || SocialClient.mod) {
                ghost(ms, "STERGE", x + w - 52, yy + 16, 46, 14, mx, my, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    SocialClient.act("delete", o);
                });
            }
        }
        if (list.isEmpty()) Ui.text(ms, "Nicio postare inca. Fii primul!", x, y, Theme.FAINT);
        int by = py + ph - 26;
        ghost(ms, "<", x, by, 30, 16, mx, my, () -> page = Math.max(0, page - 1));
        ghost(ms, ">", x + 34, by, 30, 16, mx, my, () -> page = Math.min(pages - 1, page + 1));
        Ui.text(ms, (page + 1) + " / " + pages, x + 72, by + 4, Theme.MUTED);
    }
}
