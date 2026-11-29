package ro.solarstudios.flowcity.gps;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Sugestia de categorie din ADMIN EDIT: aceleasi reguli ca la import, trimise de server adminilor
 * ({@code cuvant=ID_CATEGORIE}, din gps.yml + cele implicite). Cod pur, fara dependente de joc.
 */
public final class GpsNameRules {
    private GpsNameRules() {}

    /** Litere mici, fara diacritice si fara semne in afara setului latin de baza. */
    static String fold(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        StringBuilder b = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= 32 && c < 127) b.append(Character.toLowerCase(c));
        }
        return b.toString().replaceAll("\\s+", " ").trim();
    }

    /** ID-ul categoriei sugerate pentru {@code name} sau {@code ""} daca nicio regula nu se potriveste. */
    public static String suggest(List<String> rules, String name) {
        String n = fold(name);
        if (n.isEmpty() || rules == null) return "";
        String[] tokens = n.split("[^a-z0-9]+");
        for (String r : rules) {
            int eq = r.lastIndexOf('=');
            if (eq <= 0 || eq >= r.length() - 1) continue;
            String kw = fold(r.substring(0, eq));
            if (kw.isEmpty()) continue;
            String id = r.substring(eq + 1).trim().toUpperCase(Locale.ROOT);
            if (kw.indexOf(' ') >= 0) {
                if (n.contains(kw)) return id;
                continue;
            }
            for (String t : tokens) if (t.startsWith(kw)) return id;
        }
        return "";
    }
}
