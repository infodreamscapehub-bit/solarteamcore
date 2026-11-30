package ro.solarstudios.flowcity.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Stirile din panoul COMMUNITY NEWS: doar surse reale. (1) config/flowcity-news.json, scris de administrator;
 * (2) MOTD-ul serverului din ultimul ping; (3) notele ultimului update FlowCity. Fara surse = panoul spune asta.
 */
public final class NewsSource {
    private NewsSource() {}

    public static final class Item {
        public final String title;
        public final String date;
        public final String text;
        public final String source;

        public Item(String title, String date, String text, String source) {
            this.title = title == null ? "" : title;
            this.date = date == null ? "" : date;
            this.text = text == null ? "" : text;
            this.source = source == null ? "" : source;
        }
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    /** Accepta o lista [..] sau un obiect {"items":[..]}; elementele au title, date (optional), text (optional). */
    public static List<Item> parseJson(String json) {
        List<Item> out = new ArrayList<>();
        try {
            JsonElement root = new JsonParser().parse(json);
            JsonElement arr = root;
            if (root.isJsonObject()) arr = root.getAsJsonObject().get("items");
            if (arr == null || !arr.isJsonArray()) return out;
            for (JsonElement e : arr.getAsJsonArray()) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                String title = str(o, "title");
                String text = str(o, "text");
                if (title.isEmpty() && text.isEmpty()) continue;
                out.add(new Item(title, str(o, "date"), text, "news.json"));
            }
        } catch (RuntimeException ignored) {
            // fisier invalid: fara stiri locale
        }
        return out;
    }

    public static Item fromMotd(String motd) {
        String line = StatusParse.motdLine(motd);
        return line.isEmpty() ? null : new Item("Mesaj de la server", "", line, "MOTD");
    }

    public static Item fromUpdate(int build, List<String> notes) {
        if (build <= 0 || notes == null || notes.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (String s : notes) {
            if (s == null || s.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(s.trim());
            if (++n >= 4) break;
        }
        return sb.length() == 0 ? null : new Item("Update #" + build, "", sb.toString(), "update");
    }

    /** Ordinea: stirile admin, MOTD, update. */
    public static List<Item> merge(List<Item> local, Item motd, Item update) {
        List<Item> out = new ArrayList<>(local);
        if (motd != null) out.add(motd);
        if (update != null) out.add(update);
        return out;
    }
}
