package ro.solarstudios.flowcity.bridge.items;

/** Decizia pura (fara Bukkit) pentru un radio tinut de jucator: valid, de stampilat (staff) sau respins. */
public final class RadioAccess {
    private RadioAccess() {}

    public enum Verdict { OK, STAMP, UNREGISTERED, REVOKED, FORGED, NONE }

    /**
     * @param hasItemId   itemul are eticheta FlowCity "radio"
     * @param serial      rezultatul validarii serialului (ignorat daca nu are eticheta)
     * @param radioMaterial materialul itemului e cel de radio (ex. luat din tab-ul creativ)
     * @param staff       OP / flowcity.items.admin / flowcity.fadmin / creativ
     * @param single      stiva are exact 1 bucata (altfel n-o stampilam: toate ar primi acelasi serial)
     */
    public static Verdict decide(boolean hasItemId, Serials.Check serial, boolean radioMaterial, boolean staff, boolean single) {
        if (hasItemId) {
            if (serial == Serials.Check.OK) return Verdict.OK;
            if (serial == Serials.Check.REVOKED) return Verdict.REVOKED;
            return Verdict.FORGED;
        }
        if (!radioMaterial) return Verdict.NONE;
        return staff && single ? Verdict.STAMP : Verdict.UNREGISTERED;
    }

    public static String message(Verdict v) {
        switch (v) {
            case UNREGISTERED:
                return "\u00a7cStația din mână nu e înregistrată de server. Cere unui admin să ți-o dea (/fcitem give) sau cumpără una din magazin.";
            case REVOKED:
                return "\u00a7cStația ta a fost revocată. Cere unui admin una nouă sau cumpără din magazin.";
            case FORGED:
                return "\u00a7cStație neautorizată (neemisă de server). Cere unui admin să ți-o dea sau cumpără din magazin.";
            default:
                return "\u00a7cNu ai o stație portabilă la tine. Cumpără una din magazin sau cere unui admin să ți-o dea.";
        }
    }
}
