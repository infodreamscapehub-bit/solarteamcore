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
                return "\u00a7cRadioul din mana nu e inregistrat de server. Cere unui admin sa ti-l dea (/fcitem give) sau cumpara unul din magazin.";
            case REVOKED:
                return "\u00a7cRadioul tau a fost revocat. Cere unui admin unul nou sau cumpara din magazin.";
            case FORGED:
                return "\u00a7cRadio neautorizat (neemis de server). Cere unui admin sa ti-l dea sau cumpara din magazin.";
            default:
                return "\u00a7cNu ai un radio la tine. Cumpara unul din magazin sau cere unui admin sa ti-l dea.";
        }
    }
}
