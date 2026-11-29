package ro.solarstudios.flowcity.bridge.gates;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Cele 7 tipuri de porti. Fiecare are animatie proprie pe client (id-ul e trimis ca "type"), durate implicite si lista de
 * telecomenzi/carduri care o pot comanda. Duratele si limitele de dimensiune se pot suprascrie din gates.yml.
 */
public enum GateType {
    CASA("casa", "Poartă automată de casă", 6000, 6000, 20, 2, 6, 3, EnumSet.of(RemoteKind.CASA, RemoteKind.UNIVERSALA, RemoteKind.CARD)),
    CULISANTA("culisanta", "Poartă culisantă", 7000, 7000, 25, 2, 8, 3, EnumSet.of(RemoteKind.CASA, RemoteKind.GARAJ, RemoteKind.COMERCIALA, RemoteKind.UNIVERSALA, RemoteKind.CARD)),
    BATANTA("batanta", "Poartă batantă", 5000, 5000, 20, 2, 6, 3, EnumSet.of(RemoteKind.CASA, RemoteKind.GARAJ, RemoteKind.COMERCIALA, RemoteKind.UNIVERSALA, RemoteKind.CARD)),
    BARIERA("bariera", "Barieră de parcare", 2500, 2500, 8, 2, 6, 1, EnumSet.of(RemoteKind.BARIERA, RemoteKind.COMERCIALA, RemoteKind.UNIVERSALA, RemoteKind.CARD)),
    INDUSTRIALA("industriala", "Poartă industrială mare", 9000, 9000, 40, 3, 9, 5, EnumSet.of(RemoteKind.INDUSTRIALA, RemoteKind.GARAJ, RemoteKind.COMERCIALA, RemoteKind.UNIVERSALA, RemoteKind.CARD)),
    SECURIZATA("securizata", "Ușă securizată", 4000, 4000, 10, 1, 3, 3, EnumSet.of(RemoteKind.COMERCIALA, RemoteKind.UNIVERSALA, RemoteKind.CARD)),
    FACTIUNE("factiune", "Poartă de facțiune", 8000, 8000, 30, 3, 9, 4, EnumSet.of(RemoteKind.INDUSTRIALA, RemoteKind.UNIVERSALA, RemoteKind.CARD));

    public final String id;
    public final String label;
    public final long openMs;
    public final long closeMs;
    public final int autoCloseSec;
    public final int minW;
    public final int maxW;
    public final int maxH;
    private final Set<RemoteKind> kinds;

    GateType(String id, String label, long openMs, long closeMs, int autoCloseSec, int minW, int maxW, int maxH, Set<RemoteKind> kinds) {
        this.id = id;
        this.label = label;
        this.openMs = openMs;
        this.closeMs = closeMs;
        this.autoCloseSec = autoCloseSec;
        this.minW = minW;
        this.maxW = maxW;
        this.maxH = maxH;
        this.kinds = Collections.unmodifiableSet(kinds);
    }

    public boolean accepts(RemoteKind k) {
        return kinds.contains(k);
    }

    public static GateType parse(String s) {
        if (s == null) return null;
        String x = s.trim().toLowerCase(Locale.ROOT);
        for (GateType t : values()) if (t.id.equals(x) || t.name().equalsIgnoreCase(x)) return t;
        return null;
    }

    public static java.util.List<String> ids() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (GateType t : values()) out.add(t.id);
        return Arrays.asList(out.toArray(new String[0]));
    }
}
