package ro.solarstudios.flowcity.bridge.police;

import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * Permisiunile politiei. Nodurile noi {@code flowcity.police.*} sunt ECHIVALENTE cu cele vechi ({@code flowcity.politie.officer},
 * {@code flowcity.ems.officer}, {@code flowcity.mdt.admin}): cine are nodul vechi are si dreptul nou, ca kiturile si grupurile existente sa nu se strice.
 */
public final class PolicePerms {
    public static final String BODYCAM = "bodycam";
    public static final String BODYCAM_VIEW = "bodycam.view";
    public static final String BODYCAM_MANAGE = "bodycam.manage";
    public static final String CUFFS = "handcuffs";
    public static final String ESCORT = "handcuffs.escort";
    public static final String RELEASE = "handcuffs.release";
    public static final String EVIDENCE_VIEW = "evidence.view";

    private PolicePerms() {}

    /** Echivalentele vechi ale unui drept nou (oricare dintre ele il acorda). */
    public static String[] legacy(String right) {
        switch (right) {
            case BODYCAM:
                return new String[] {"flowcity.politie.officer", "flowcity.ems.officer"};
            case CUFFS:
            case ESCORT:
            case RELEASE:
                return new String[] {"flowcity.politie.officer"};
            case BODYCAM_VIEW:
                return new String[] {"flowcity.politie.officer", "flowcity.ems.officer"};
            case BODYCAM_MANAGE:
            case EVIDENCE_VIEW:
                return new String[] {"flowcity.mdt.admin", "flowcity.politie.admin"};
            default:
                return new String[0];
        }
    }

    /** Pur: dreptul e acordat daca nodul nou sau unul vechi e prezent. */
    public static boolean has(Predicate<String> perm, String right) {
        return granted(perm, right);
    }

    /** Aceeasi verificare, cu nume unic (fara suprascriere cu {@link #has(Player, String)}), pentru teste fara Bukkit. */
    public static boolean granted(Predicate<String> perm, String right) {
        if (perm.test("flowcity.police." + right) || perm.test("flowcity.police.*")) return true;
        for (String l : legacy(right)) if (perm.test(l)) return true;
        return false;
    }

    public static boolean has(Player p, String right) {
        return p != null && (p.isOp() || has(p::hasPermission, right));
    }
}
