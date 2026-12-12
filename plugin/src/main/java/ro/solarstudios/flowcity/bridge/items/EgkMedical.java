package ro.solarstudios.flowcity.bridge.items;

import org.bukkit.entity.Player;

/**
 * Sistemul medical EGK din modul FlowCityCore (spital, la pamant, targa, defibrilator) inlocuieste partea medicala
 * din plugin. Modul anunta asta prin proprietatea JVM flowcity.egk.medical=true (setata la incarcare).
 * Cand e activ: pluginul nu mai doboara jucatorii, nu mai trateaza geanta/defibrilatorul si nu mai porneste modulul medical.
 */
public final class EgkMedical {
    private EgkMedical() {}

    public static boolean active() {
        return "true".equals(System.getProperty("flowcity.egk.medical"));
    }

    /** "BLEEDING" daca modul a pus jucatorul la pamant (eticheta flowcity.downed), altfel "". */
    public static String downedState(Player p) {
        return p != null && p.getScoreboardTags().contains("flowcity.downed") ? "BLEEDING" : "";
    }
}
