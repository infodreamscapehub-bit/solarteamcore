package ro.solarstudios.flowcity.cars;

/**
 * Regulile pure ale incarcarii (fara clase Minecraft, ca sa poata fi testate): viteza de incarcare, lungimea cablului,
 * cand se deconecteaza cablul si cat se livreaza intr-un tick.
 *
 * <p>Unitatea de energie e cea a modului de vehicule: 1 "kWh" afisat = 1000 de unitati (aceeasi conventie ca la benzina:
 * 1 litru = 1000 de unitati). Timpul e scalat: un secund real poate reprezenta {@code timeScale} secunde de incarcare,
 * ca un incarcator de 22 kW sa nu dureze ore intregi in joc.
 */
public final class ChargeRules {
    private ChargeRules() {}

    /** Lungimea maxima a cablului, in blocuri, masurata de la suportul stecherului pana la caroseria vehiculului. */
    public static final double MAX_CABLE = 7.0;
    /** Peste aceasta viteza orizontala (blocuri/tick) vehiculul "pleaca" si cablul se smulge. */
    public static final double MAX_SPEED = 0.12;
    /** Cat de departe poate fi jucatorul de incarcator in timpul incarcarii. */
    public static final double MAX_PLAYER = 32.0;

    /** Unitati de energie livrate pe secund real, pentru un incarcator de {@code powerKw} kW. */
    public static double unitsPerSecond(double powerKw, double timeScale) {
        if (powerKw <= 0 || timeScale <= 0) return 0;
        return powerKw * 1000.0 / 3600.0 * timeScale;
    }

    /** Unitati pe tick (20 de tick-uri pe secund). */
    public static float unitsPerTick(double unitsPerSecond) {
        return (float) (Math.max(0, unitsPerSecond) / 20.0);
    }

    /** Cat se livreaza acum: cel mult cat a ramas din ce s-a platit, cat incape in baterie si cat da incarcatorul intr-un tick. */
    public static float increment(float bought, float delivered, float free, float perTick) {
        float left = bought - delivered;
        float inc = Math.min(left, perTick);
        return Math.max(0f, Math.min(inc, free));
    }

    /** Cablul ajunge la vehicul? */
    public static boolean cableOk(double distance) {
        return distance >= 0 && distance <= MAX_CABLE;
    }

    /** Un vehicul poate fi conectat doar daca sta pe loc (sau aproape) si e in raza cablului. */
    public static boolean canConnect(double distance, double speed) {
        return cableOk(distance) && speed <= MAX_SPEED;
    }

    /**
     * Motivul deconectarii sau null daca incarcarea continua.
     *
     * @param alive vehiculul exista inca
     * @param blockOk incarcatorul exista inca
     * @param cableDistance distanta de la suport la caroserie
     * @param speed viteza orizontala a vehiculului (blocuri/tick)
     * @param playerDistance distanta jucator - incarcator
     */
    public static String disconnectReason(boolean alive, boolean blockOk, double cableDistance, double speed, double playerDistance) {
        if (!blockOk) return "Incarcatorul a fost distrus: incarcarea s-a oprit.";
        if (!alive) return "Vehiculul a disparut: incarcarea s-a oprit.";
        if (speed > MAX_SPEED) return "Vehiculul a pornit: cablul s-a deconectat.";
        if (!cableOk(cableDistance)) return "Vehiculul s-a indepartat: cablul s-a deconectat.";
        if (playerDistance > MAX_PLAYER) return "Te-ai indepartat prea mult: incarcarea s-a oprit.";
        return null;
    }

    /** Cea mai apropiata distanta intre un punct si o caseta aliniata la axe (0 daca punctul e in interior). */
    public static double distanceToBox(double px, double py, double pz,
                                       double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double dx = Math.max(Math.max(minX - px, 0), px - maxX);
        double dy = Math.max(Math.max(minY - py, 0), py - maxY);
        double dz = Math.max(Math.max(minZ - pz, 0), pz - maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
