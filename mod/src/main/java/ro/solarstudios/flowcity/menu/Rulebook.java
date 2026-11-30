package ro.solarstudios.flowcity.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Regulamentul structurat (categorii, articole, versiune, data ultimei actualizari). Se citeste din
 * config/flowcity-regulament.json; fara el se foloseste regulamentul text existent (config/flowcity-rules.txt).
 * Logica pura: parsare, cautare, conversie in linii.
 */
public final class Rulebook {
    public static final class Article {
        public final String id;
        public final String title;
        public final String text;

        public Article(String id, String title, String text) {
            this.id = id == null ? "" : id;
            this.title = title == null ? "" : title;
            this.text = text == null ? "" : text;
        }
    }

    public static final class Category {
        public final String id;
        public final String title;
        public final List<Article> articles = new ArrayList<>();

        public Category(String id, String title) {
            this.id = id == null ? "" : id;
            this.title = title == null ? "" : title;
        }
    }

    public static final class Hit {
        public final Category category;
        public final Article article;

        Hit(Category c, Article a) {
            this.category = c;
            this.article = a;
        }
    }

    public String version = "";
    public String updated = "";
    public final List<Category> categories = new ArrayList<>();

    public int articleCount() {
        int n = 0;
        for (Category c : categories) n += c.articles.size();
        return n;
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    /** Parseaza JSON-ul; intoarce null daca e invalid sau nu are nicio categorie cu articole. */
    public static Rulebook parse(String json) {
        try {
            JsonElement root = new JsonParser().parse(json);
            if (root == null || !root.isJsonObject()) return null;
            JsonObject o = root.getAsJsonObject();
            Rulebook rb = new Rulebook();
            rb.version = str(o, "version");
            rb.updated = str(o, "updated");
            JsonElement cats = o.get("categories");
            if (cats == null || !cats.isJsonArray()) return null;
            JsonArray ca = cats.getAsJsonArray();
            int ci = 0;
            for (JsonElement ce : ca) {
                if (!ce.isJsonObject()) continue;
                ci++;
                JsonObject co = ce.getAsJsonObject();
                String id = str(co, "id");
                Category c = new Category(id.isEmpty() ? String.valueOf(ci) : id, str(co, "title"));
                JsonElement arts = co.get("articles");
                if (arts != null && arts.isJsonArray()) {
                    int ai = 0;
                    for (JsonElement ae : arts.getAsJsonArray()) {
                        if (!ae.isJsonObject()) continue;
                        ai++;
                        JsonObject ao = ae.getAsJsonObject();
                        String aid = str(ao, "id");
                        String text = str(ao, "text");
                        if (text.isEmpty() && str(ao, "title").isEmpty()) continue;
                        c.articles.add(new Article(aid.isEmpty() ? c.id + "." + ai : aid, str(ao, "title"), text));
                    }
                }
                if (!c.articles.isEmpty()) rb.categories.add(c);
            }
            return rb.categories.isEmpty() ? null : rb;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Din formatul text vechi: "# Titlu" = categorie, restul liniilor = articole numerotate. */
    public static Rulebook fromLines(List<String> lines, String version, String updated) {
        Rulebook rb = new Rulebook();
        rb.version = version == null ? "" : version;
        rb.updated = updated == null ? "" : updated;
        Category cur = null;
        int ci = 0;
        int ai = 0;
        for (String raw : lines) {
            String s = raw.trim();
            if (s.isEmpty()) continue;
            if (s.startsWith("#")) {
                ci++;
                ai = 0;
                cur = new Category(String.valueOf(ci), s.replaceFirst("^#+\\s*", ""));
                rb.categories.add(cur);
            } else {
                if (cur == null) {
                    ci++;
                    cur = new Category(String.valueOf(ci), "General");
                    rb.categories.add(cur);
                }
                ai++;
                cur.articles.add(new Article(cur.id + "." + ai, "", s));
            }
        }
        rb.categories.removeIf(c -> c.articles.isEmpty());
        return rb;
    }

    /** Linii in formatul text vechi (pentru hash-ul de acceptare si pentru RulesScreen). */
    public List<String> toLines() {
        List<String> out = new ArrayList<>();
        for (Category c : categories) {
            out.add("# " + c.title);
            for (Article a : c.articles) out.add(a.title.isEmpty() ? a.text : a.title + ": " + a.text);
        }
        return out;
    }

    /** Minuscule, fara diacritice si fara accente: "Reguli generale" se gaseste cu "generale", "ȘTIRE" cu "stire". */
    public static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (Character.getType(ch) != Character.NON_SPACING_MARK) sb.append(ch);
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    /** Articolele care contin toate cuvintele cautate (in id, titlu, text sau titlul categoriei). Interogare goala = toate. */
    public List<Hit> search(String query) {
        List<Hit> out = new ArrayList<>();
        String q = normalize(query).trim();
        String[] words = q.isEmpty() ? new String[0] : q.split("\\s+");
        for (Category c : categories) {
            String ct = normalize(c.title);
            for (Article a : c.articles) {
                String hay = normalize(a.id + " " + a.title + " " + a.text) + " " + ct;
                boolean ok = true;
                for (String w : words) {
                    if (!hay.contains(w)) {
                        ok = false;
                        break;
                    }
                }
                if (ok) out.add(new Hit(c, a));
            }
        }
        return out;
    }
}
