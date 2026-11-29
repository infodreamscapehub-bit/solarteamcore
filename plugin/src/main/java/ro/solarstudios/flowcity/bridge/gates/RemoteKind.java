package ro.solarstudios.flowcity.bridge.gates;

import java.util.Locale;

/** Cele 6 telecomenzi (+ cardul de acces, care foloseste aceeasi evidenta de asocieri). {@code item} = id-ul itemului emis de server. */
public enum RemoteKind {
    CASA("telecomanda_casa", "Telecomandă casă", false, 30),
    GARAJ("telecomanda_garaj", "Telecomandă garaj", false, 30),
    INDUSTRIALA("telecomanda_industriala", "Telecomandă industrială", false, 60),
    BARIERA("telecomanda_bariera", "Telecomandă barieră", false, 40),
    COMERCIALA("telecomanda_comerciala", "Telecomandă comercială", false, 40),
    UNIVERSALA("telecomanda_universala", "Telecomandă universală (personal autorizat)", true, 50),
    CARD("card_acces", "Card de acces", false, 6);

    public final String item;
    public final String label;
    /** Doar personal autorizat (permisiune flowcity.gates.universal). */
    public final boolean staffOnly;
    /** Raza implicita (blocuri) in care telecomanda cauta porti; configurabila in gates.yml. */
    public final int range;

    RemoteKind(String item, String label, boolean staffOnly, int range) {
        this.item = item;
        this.label = label;
        this.staffOnly = staffOnly;
        this.range = range;
    }

    public boolean isCard() {
        return this == CARD;
    }

    public static RemoteKind ofItem(String itemId) {
        if (itemId == null) return null;
        String x = itemId.toLowerCase(Locale.ROOT);
        for (RemoteKind k : values()) if (k.item.equals(x)) return k;
        return null;
    }

    public static RemoteKind parse(String s) {
        if (s == null) return null;
        for (RemoteKind k : values()) if (k.name().equalsIgnoreCase(s) || k.item.equalsIgnoreCase(s)) return k;
        return null;
    }
}
