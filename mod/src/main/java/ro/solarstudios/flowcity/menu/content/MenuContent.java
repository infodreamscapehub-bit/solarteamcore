package ro.solarstudios.flowcity.menu.content;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Continutul meniului (stiri, evenimente, changelog, linkuri), citit din JSON. Campurile publice sunt chiar cheile din
 * fisier, deci acelasi obiect se citeste si se scrie (editorul de continut). Parsarea e tolerant: campuri lipsa = goale.
 */
public final class MenuContent {
    public static final class Post {
        public String id = "";
        public String category = "ANNOUNCEMENT";
        public String title = "";
        public String text = "";
        public String date = "";
        public String image = "";
        public String url = "";
        public boolean pinned;
    }

    public static final class Event {
        public String title = "";
        public String date = "";
        public String time = "";
        public String place = "";
        public String text = "";
    }

    public static final class Release {
        public String version = "";
        public String date = "";
        public String title = "";
        public List<String> added = new ArrayList<>();
        public List<String> improved = new ArrayList<>();
        public List<String> fixed = new ArrayList<>();
        public List<String> removed = new ArrayList<>();
    }

    public static final class Social {
        public String name = "";
        public String url = "";
    }

    /** Categoriile din Community News: eticheta afisata + culoare. */
    public enum Category {
        UPDATE("SERVER UPDATES", 0xFF38C8E8),
        FEATURE("NEW FEATURES", 0xFF8B7BFF),
        ANNOUNCEMENT("COMMUNITY", 0xFF5FD38D),
        EVENT("EVENTS", 0xFFE06BD6),
        MAINTENANCE("MAINTENANCE", 0xFFE9A23B),
        IMPORTANT("IMPORTANT NEWS", 0xFFF0584C);

        public final String label;
        public final int color;

        Category(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public static Category of(String s) {
            if (s == null) return ANNOUNCEMENT;
            String k = s.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
            for (Category c : values()) {
                if (c.name().equals(k) || c.label.replace(' ', '_').equals(k)) return c;
            }
            if (k.startsWith("UPDATE")) return UPDATE;
            if (k.startsWith("FEATURE")) return FEATURE;
            if (k.startsWith("EVENT")) return EVENT;
            if (k.startsWith("MAINT")) return MAINTENANCE;
            if (k.startsWith("IMPORTANT")) return IMPORTANT;
            return ANNOUNCEMENT;
        }
    }

    public int version = 1;
    public String serverVersion = "";
    public String lastUpdate = "";
    public List<Post> news = new ArrayList<>();
    public List<Event> events = new ArrayList<>();
    public List<Release> changelog = new ArrayList<>();
    public List<Social> social = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Citeste continutul; null daca textul nu e un JSON valid de tip obiect. */
    public static MenuContent parse(String json) {
        if (json == null) return null;
        try {
            MenuContent c = GSON.fromJson(json, MenuContent.class);
            if (c == null) return null;
            c.normalize();
            return c;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    private static String s(String v) {
        return v == null ? "" : v.trim();
    }

    private static List<String> strs(List<String> in) {
        List<String> out = new ArrayList<>();
        if (in != null) for (String v : in) if (v != null && !v.trim().isEmpty()) out.add(v.trim());
        return out;
    }

    /** Curata liste nule, elemente goale si ordoneaza: stiri fixate primele apoi dupa data, changelog dupa versiune. */
    public void normalize() {
        if (news == null) news = new ArrayList<>();
        if (events == null) events = new ArrayList<>();
        if (changelog == null) changelog = new ArrayList<>();
        if (social == null) social = new ArrayList<>();
        news.removeIf(p -> p == null || (s(p.title).isEmpty() && s(p.text).isEmpty()));
        for (Post p : news) {
            p.id = s(p.id);
            p.category = Category.of(p.category).name();
            p.title = s(p.title);
            p.text = p.text == null ? "" : p.text.trim();
            p.date = s(p.date);
            p.image = s(p.image);
            p.url = s(p.url);
        }
        Collections.sort(news, Comparator.<Post>comparingInt(p -> p.pinned ? 0 : 1).thenComparing((a, b) -> b.date.compareTo(a.date)));
        events.removeIf(e -> e == null || s(e.title).isEmpty());
        for (Event e : events) {
            e.title = s(e.title);
            e.date = s(e.date);
            e.time = s(e.time);
            e.place = s(e.place);
            e.text = s(e.text);
        }
        Collections.sort(events, (a, b) -> a.date.compareTo(b.date));
        changelog.removeIf(r -> r == null || s(r.version).isEmpty());
        for (Release r : changelog) {
            r.version = s(r.version);
            r.date = s(r.date);
            r.title = s(r.title);
            r.added = strs(r.added);
            r.improved = strs(r.improved);
            r.fixed = strs(r.fixed);
            r.removed = strs(r.removed);
        }
        Collections.sort(changelog, (a, b) -> compareVersions(b.version, a.version));
        social.removeIf(x -> x == null || s(x.url).isEmpty());
        for (Social x : social) {
            x.url = s(x.url);
            x.name = s(x.name).isEmpty() ? x.url : s(x.name);
        }
        serverVersion = s(serverVersion);
        lastUpdate = s(lastUpdate);
    }

    /** Compara "1.10.0" cu "1.9.2" numeric pe segmente; segmentele care nu sunt numere se compara ca text. */
    public static int compareVersions(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            String p = i < x.length ? x[i] : "0";
            String q = i < y.length ? y[i] : "0";
            int c;
            try {
                c = Integer.compare(Integer.parseInt(p.replaceAll("\\D", "")), Integer.parseInt(q.replaceAll("\\D", "")));
            } catch (NumberFormatException e) {
                c = p.compareTo(q);
            }
            if (c != 0) return c;
        }
        return 0;
    }

    /** Linkuri sigure de deschis: doar http(s). */
    public static boolean safeUrl(String u) {
        if (u == null) return false;
        String t = u.trim().toLowerCase(Locale.ROOT);
        return t.startsWith("https://") || t.startsWith("http://");
    }
}
