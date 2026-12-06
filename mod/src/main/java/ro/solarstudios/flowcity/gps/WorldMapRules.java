package ro.solarstudios.flowcity.gps;

import java.util.Arrays;
import java.util.List;

/** Reguli pure pentru World Map: categoriile de waypoint-uri (derivate din iconita, deci compatibile cu waypoint-urile vechi) si zoom. */
final class WorldMapRules {
    private WorldMapRules() {}

    static final String[] CAT_IDS = {"personal", "police", "smurd", "hospital", "shop", "other"};
    static final String[] CAT_NAMES = {"Personal", "Poliție", "SMURD", "Spital", "Magazine", "Altele"};
    static final int[] CAT_COLORS = {0xFFE6B94A, 0xFF4C7FD6, 0xFFD64C4C, 0xFFE0707A, 0xFF5FB36B, 0xFF9AA7B8};

    /** Iconitele oferite pentru fiecare categorie (ids din biblioteca de iconite GPS). */
    static final String[][] CAT_ICONS = {
        {"pin", "flag", "star", "favorite", "my_home", "my_car", "meetup", "home", "event", "danger", "info", "spawn"},
        {"police", "army", "prison", "court", "border", "radar"},
        {"ambulance", "fire"},
        {"hospital", "pharmacy", "dentist", "vet"},
        {"shop", "mall", "supermarket", "clothes", "jewelry", "electronics", "furniture", "market", "bakery"},
        {"bank", "fuel", "garage", "repair", "parking", "jobs", "taxi", "restaurant", "bar", "park", "airport", "hotel", "church", "school"}
    };

    static int indexOf(String catId) {
        for (int i = 0; i < CAT_IDS.length; i++) if (CAT_IDS[i].equals(catId)) return i;
        return 0;
    }

    /** Categoria unui waypoint dupa iconita; iconitele necunoscute (importuri, "pin") sunt Personal. */
    static String catOfIcon(String icon) {
        if (icon == null) return "personal";
        for (int c = 1; c < CAT_IDS.length; c++) {
            List<String> l = Arrays.asList(CAT_ICONS[c]);
            if (l.contains(icon)) return CAT_IDS[c];
        }
        return "personal";
    }

    /** Categoria legendei pentru o locatie a serverului. layer = GpsData.locLayer (police/hospital/shop/other). */
    static String catOfLoc(String catField, String icon, String layer) {
        String c = catField == null ? "" : catField.toUpperCase(java.util.Locale.ROOT);
        if (c.contains("SMURD") || "ambulance".equals(icon) || "fire".equals(icon)) return "smurd";
        if ("police".equals(layer) || "hospital".equals(layer) || "shop".equals(layer)) return layer;
        return "other";
    }

    static float clampZoom(float z) {
        return Math.max(0.12f, Math.min(6f, z));
    }

    /** Parseaza o coordonata din camp; null daca nu e numar sau e in afara lumii. */
    static Double parseCoord(String s) {
        if (s == null) return null;
        String t = s.trim().replace(',', '.');
        if (t.isEmpty()) return null;
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v) || Math.abs(v) > 30_000_000d) return null;
            return v;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
