package ro.solarstudios.flowcity.bridge.social;

/** Reguli pure pentru Social (testabile fara Bukkit). */
public final class SocialRules {
    private SocialRules() {}

    /** Scoate caracterele de control si codurile de culoare, taie la lungime. */
    public static String clean(String s, int max) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '\u00a7' || Character.isISOControl(c)) continue;
            b.append(c);
        }
        String t = b.toString().trim();
        return t.length() > max ? t.substring(0, max) : t;
    }
}
