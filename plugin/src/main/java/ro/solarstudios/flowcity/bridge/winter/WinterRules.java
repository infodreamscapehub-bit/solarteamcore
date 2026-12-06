package ro.solarstudios.flowcity.bridge.winter;

import java.time.LocalDate;

/** Reguli pure pentru Winter (testabile fara Bukkit): ninsoare, incalzire, calendar de advent. */
public final class WinterRules {
    private WinterRules() {}

    /** Ziua din calendarul de advent (1-24 decembrie), altfel 0. */
    public static int adventDay(LocalDate d) {
        return d.getMonthValue() == 12 && d.getDayOfMonth() <= 24 ? d.getDayOfMonth() : 0;
    }

    /** null = poate fi deschisa; altfel motivul refuzului. */
    public static String claimCheck(int day, int today, boolean catchUp, boolean claimed) {
        if (day < 1 || day > 24) return "Zi invalida.";
        if (today == 0) return "Calendarul de advent este activ doar intre 1 si 24 decembrie.";
        if (claimed) return "Ai deschis deja aceasta usa.";
        if (day > today) return "Aceasta usa se deschide pe " + day + " decembrie.";
        if (day < today && !catchUp) return "Ziua a trecut: usile se deschid doar in ziua lor.";
        return null;
    }

    /** Ninsoare: mode = on / off / auto (auto = decembrie, ianuarie, februarie). */
    public static boolean snowOn(String mode, LocalDate d) {
        if ("on".equalsIgnoreCase(mode)) return true;
        if ("off".equalsIgnoreCase(mode)) return false;
        int m = d.getMonthValue();
        return m == 12 || m == 1 || m == 2;
    }

    /**
     * Urmatoarea valoare a "caldurii" (0-100). Scade doar cand e frig, afara, fara sursa de caldura si fara ceai cald;
     * fiecare piesa de imbracaminte calduroasa (0-4) reduce scaderea cu 20%, dar nu sub 20% din ea. Altfel se incalzeste.
     */
    public static double nextWarmth(double w, boolean cold, boolean outdoors, boolean nearHeat, boolean tea, int pieces, double drain, double regen) {
        double n;
        if (!cold || !outdoors || nearHeat || tea) {
            n = w + Math.max(0, regen);
        } else {
            double f = Math.max(0.2, 1.0 - 0.2 * Math.max(0, Math.min(4, pieces)));
            n = w - Math.max(0, drain) * f;
        }
        return Math.max(0, Math.min(100, n));
    }
}
