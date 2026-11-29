package ro.solarstudios.flowcity.bridge.payday;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Regulile PayDay fara nicio dependenta de Bukkit (testabile): praguri de jucatori, trepte, calculul sumei, impozit,
 * limitele platii manuale si randarea mesajului din chat.
 */
public final class PaydayRules {
    private PaydayRules() {}

    /** O treapta: de la {@code min} jucatori activi in sus salariul se inmulteste cu {@code mult} si primeste {@code flat} lei in plus. */
    public static final class Tier {
        public final int min;
        public final double mult;
        public final int flat;
        public final String label;

        public Tier(int min, double mult, int flat, String label) {
            this.min = min;
            this.mult = mult;
            this.flat = flat;
            this.label = label == null ? "" : label;
        }
    }

    /** Citeste treptele din config (lista de mape). Intrarile invalide se ignora; rezultatul e sortat crescator dupa prag. */
    public static List<Tier> parseTiers(List<? extends Map<?, ?>> raw) {
        List<Tier> out = new ArrayList<>();
        if (raw == null) return out;
        for (Map<?, ?> m : raw) {
            if (m == null) continue;
            int min = (int) num(m.get("players"), -1);
            double mult = num(m.get("multiplier"), 1.0);
            int flat = (int) num(m.get("flat"), 0);
            Object lab = m.get("label");
            if (min < 1 || mult < 0 || mult > 20 || flat < 0 || flat > 1_000_000) continue;
            boolean dup = false;
            for (Tier t : out) if (t.min == min) dup = true;
            if (dup) continue;
            out.add(new Tier(min, mult, flat, lab == null ? "" : String.valueOf(lab)));
        }
        out.sort(Comparator.comparingInt(t -> t.min));
        return out;
    }

    private static double num(Object o, double def) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o == null) return def;
        try {
            return Double.parseDouble(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** Payday-ul automat ruleaza doar cu cel putin {@code minPlayers} jucatori activi (AFK nu se numara). */
    public static boolean shouldRun(int activePlayers, int minPlayers) {
        return activePlayers >= Math.max(1, minPlayers);
    }

    /** Cea mai mare treapta cu prag <= jucatori activi; daca nu exista niciuna, treapta de baza (x1, fara sporuri). */
    public static Tier tierFor(int activePlayers, List<Tier> tiers) {
        Tier best = null;
        if (tiers != null) {
            for (Tier t : tiers) if (t.min <= activePlayers && (best == null || t.min > best.min)) best = t;
        }
        return best != null ? best : new Tier(0, 1.0, 0, "");
    }

    /** Salariul brut al unei plati automate: baza x multiplicator + suma fixa a treptei. */
    public static int automatic(int base, Tier t) {
        if (t == null) return Math.max(0, base);
        long v = Math.round(Math.max(0, base) * t.mult) + t.flat;
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE / 2, v));
    }

    public static int tax(int gross, double percent) {
        if (percent <= 0 || gross <= 0) return 0;
        return (int) Math.min(gross, Math.round(gross * Math.min(100.0, percent) / 100.0));
    }

    /**
     * Valideaza o plata manuala (server-side). Intoarce un mesaj de eroare, sau null daca e in regula.
     * {@code perPlayer} e cea mai mare suma individuala din plata, {@code total} totalul.
     */
    public static String checkManual(long perPlayer, long total, int recipients, long maxPer, long maxTotal) {
        if (recipients <= 0) return "Nu exista niciun destinatar online.";
        if (perPlayer <= 0) return "Suma trebuie sa fie pozitiva.";
        if (maxPer > 0 && perPlayer > maxPer) return "Suma pe jucator depaseste limita (" + money(maxPer) + " lei).";
        if (maxTotal > 0 && total > maxTotal) return "Totalul depaseste limita (" + money(maxTotal) + " lei).";
        return null;
    }

    /** Elimina codurile de culoare si caracterele de control din textul liber (motivul platii manuale). */
    public static String cleanReason(String s, int max) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length() && b.length() < max; i++) {
            char c = s.charAt(i);
            if (c == '§' || c == '&' || c == '|' || c < 32 || c == 127) continue;
            b.append(c);
        }
        return b.toString().trim();
    }

    /**
     * Randeaza liniile mesajului din chat: inlocuieste {placeholder}-ele si transforma '&' in cod de culoare. O linie care
     * foloseste un placeholder gol (ex. {reason} fara motiv) este omisa.
     */
    public static List<String> chatLines(List<String> template, Map<String, String> vars) {
        List<String> out = new ArrayList<>();
        if (template == null) return out;
        for (String line : template) {
            if (line == null) continue;
            boolean skip = false;
            String r = line;
            for (Map.Entry<String, String> e : vars.entrySet()) {
                String key = "{" + e.getKey() + "}";
                if (!r.contains(key)) continue;
                String v = e.getValue() == null ? "" : e.getValue();
                if (v.isEmpty()) skip = true;
                r = r.replace(key, v);
            }
            if (skip) continue;
            out.add(r.replace('&', '§'));
        }
        return out;
    }

    public static long clamp(long v, long lo, long hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Multiplicator ajustat in sutimi (delta=5 -> +0.05), limitat la 0..20. */
    public static double stepMult(double mult, int hundredths) {
        return clamp(Math.round(mult * 100) + hundredths, 0, 2000) / 100.0;
    }

    /** 12 345 (spatiu ca separator de mii). */
    public static String money(double v) {
        long n = Math.round(v);
        String s = String.valueOf(Math.abs(n));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) b.append(' ');
            b.append(s.charAt(i));
        }
        return (n < 0 ? "-" : "") + b;
    }

    public static String mult(double m) {
        return String.format(Locale.ROOT, "x%.2f", m).replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
