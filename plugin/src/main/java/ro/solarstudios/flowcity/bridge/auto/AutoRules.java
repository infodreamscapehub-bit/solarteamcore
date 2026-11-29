package ro.solarstudios.flowcity.bridge.auto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Regulile pure ale dealerului si ale atelierului (fara Bukkit): pret, taxe, numere de inmatriculare, categorii.
 * Tot ce e bani se rotunjeste la 2 zecimale; serverul recalculeaza mereu, clientul doar afiseaza.
 */
public final class AutoRules {
    private AutoRules() {}

    public static final String[] CATEGORIES = {"SEDANS", "SPORT", "SUPERCARS", "SUV", "OFFROAD", "MOTORCYCLES", "UTILITY", "COMMERCIAL", "SPECIAL"};
    public static final String[] CATEGORY_LABEL = {"SEDANS", "SPORT", "SUPERCARS", "SUV", "OFFROAD", "MOTORCYCLES", "UTILITY", "COMMERCIAL", "SPECIAL VEHICLES"};

    private static final Pattern PLATE = Pattern.compile("[A-Z0-9]{1,3}-[0-9]{2,3}-[A-Z]{3}");
    private static final String LETTERS = "ABCDEFGHJKLMNPRSTUVWXYZ";

    public static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // ------------------------------------------------------------------ numere de inmatriculare

    public static String normPlate(String p) {
        return p == null ? "" : p.trim().toUpperCase(Locale.ROOT).replace(' ', '-');
    }

    /** Format admis pentru numere alese de jucator: PREFIX-NN-AAA (ex. FC-12-ABC). */
    public static boolean validPlate(String p) {
        return PLATE.matcher(normPlate(p)).matches();
    }

    public static String randomPlate(Random r, String prefix) {
        String pre = prefix == null || prefix.isEmpty() ? "FC" : prefix;
        return pre + "-" + (10 + r.nextInt(90)) + "-" + LETTERS.charAt(r.nextInt(LETTERS.length())) + LETTERS.charAt(r.nextInt(LETTERS.length()))
            + LETTERS.charAt(r.nextInt(LETTERS.length()));
    }

    // ------------------------------------------------------------------ pret

    /** Oferta: linii afisate clientului + totaluri. Taxa se aplica doar pe vehicul si optiuni, nu pe taxele fixe. */
    public static final class Quote {
        public double base;
        public double options;
        public double plateFee;
        public double regFee;
        public double tax;
        public double total;
        public final List<String[]> lines = new ArrayList<>();
    }

    public static Quote quote(double base, double options, double taxPct, double regFee, double plateFee) {
        Quote q = new Quote();
        q.base = round(Math.max(0, base));
        q.options = round(Math.max(0, options));
        q.regFee = round(Math.max(0, regFee));
        q.plateFee = round(Math.max(0, plateFee));
        double pct = Math.max(0, Math.min(100, taxPct));
        q.tax = round((q.base + q.options) * pct / 100.0);
        q.total = round(q.base + q.options + q.tax + q.regFee + q.plateFee);
        q.lines.add(new String[] {"Vehicul", Double.toString(q.base)});
        if (q.options > 0) q.lines.add(new String[] {"Optiuni", Double.toString(q.options)});
        if (q.tax > 0) q.lines.add(new String[] {"Taxe (" + (pct == Math.rint(pct) ? Integer.toString((int) pct) : Double.toString(pct)) + "%)", Double.toString(q.tax)});
        if (q.regFee > 0) q.lines.add(new String[] {"Inmatriculare", Double.toString(q.regFee)});
        if (q.plateFee > 0) q.lines.add(new String[] {"Numar personalizat", Double.toString(q.plateFee)});
        return q;
    }

    // ------------------------------------------------------------------ categorii

    public static boolean validCategory(String c) {
        for (String x : CATEGORIES) if (x.equals(c)) return true;
        return false;
    }

    public static String categoryLabel(String c) {
        for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equals(c)) return CATEGORY_LABEL[i];
        return c;
    }

    /** Categoria unui vehicul: cea din config daca e valida, altfel harta dupa numele entitatii, altfel dupa familie. */
    public static String categoryFor(String configured, String entityPath, String family, Map<String, String> byPath) {
        if (configured != null && validCategory(configured.toUpperCase(Locale.ROOT))) return configured.toUpperCase(Locale.ROOT);
        String m = byPath == null ? null : byPath.get(entityPath);
        if (m != null && validCategory(m.toUpperCase(Locale.ROOT))) return m.toUpperCase(Locale.ROOT);
        if ("air".equals(family) || "boat".equals(family)) return "SPECIAL";
        if ("bike".equals(family)) return "MOTORCYCLES";
        return "UTILITY";
    }
}
