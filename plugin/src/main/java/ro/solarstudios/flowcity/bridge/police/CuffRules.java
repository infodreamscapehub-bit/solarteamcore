package ro.solarstudios.flowcity.bridge.police;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Reguli pure pentru catuse: escortare, eliberare, locuri in vehicul. Fara Bukkit, deci testabile. */
public final class CuffRules {
    private CuffRules() {}

    /** Un politist poate escorta cel mult {@code max} suspecti in acelasi timp (max &lt;= 0 inseamna 1). */
    public static boolean canStartEscort(int alreadyEscorted, int max) {
        return alreadyEscorted < Math.max(1, max);
    }

    /**
     * Eliberarea e permisa cu dreptul de eliberare SAU cu o cheie valida; personalul poate interveni doar daca configuratia o permite.
     * Fara niciuna dintre ele: refuzat.
     */
    public static boolean releaseAllowed(boolean hasReleaseRight, boolean holdsValidKey, boolean isStaff, boolean staffOverride) {
        return hasReleaseRight || holdsValidKey || (isStaff && staffOverride);
    }

    /**
     * Alege locul de pasager pentru suspect: primul loc liber, NICIODATA locul 0 (soferul). Intoarce -1 daca vehiculul are un singur loc
     * sau toate locurile de pasager sunt ocupate.
     */
    public static int pickSeat(int seats, Collection<Integer> occupied) {
        for (int i = 1; i < seats; i++) if (!occupied.contains(i)) return i;
        return -1;
    }

    /** Tipul vehiculului e permis daca lista e goala (orice vehicul real) sau contine un fragment din id-ul de registru. */
    public static boolean vehicleAllowed(String typeId, List<String> patterns) {
        if (patterns == null || patterns.isEmpty()) return true;
        if (typeId == null) return false;
        String t = typeId.toLowerCase(Locale.ROOT);
        for (String p : patterns) if (p != null && !p.isEmpty() && t.contains(p.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    /** Distanta maxima fata de vehicul pentru urcare/coborare (blocuri, la patrat). */
    public static boolean inRange(double distSq, double range) {
        return distSq <= range * range;
    }
}
