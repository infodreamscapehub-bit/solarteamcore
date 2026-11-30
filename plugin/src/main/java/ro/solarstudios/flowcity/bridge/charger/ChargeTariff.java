package ro.solarstudios.flowcity.bridge.charger;

/** Regulile pure ale tarifului de incarcare (fara Bukkit): preturi, costuri, rotunjiri si returnarea diferentei. */
public final class ChargeTariff {
    private ChargeTariff() {}

    /** Banii se rotunjesc la 2 zecimale (bani). */
    public static double money(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** Energia se cumpara in pasi de 0.1 kWh. */
    public static double kwh(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    /** Costul pentru {@code kwh} kWh la {@code pricePerKwh}. */
    public static double cost(double kwh, double pricePerKwh) {
        return money(Math.max(0, kwh) * Math.max(0, pricePerKwh));
    }

    /** Tariful cerut de admin, adus in limitele configurate. */
    public static double clampPrice(double wanted, double min, double max) {
        if (Double.isNaN(wanted)) return min;
        return Math.max(min, Math.min(max, money(wanted)));
    }

    /** Puterea ceruta de admin (kW), adusa in limite. */
    public static double clampPower(double wanted, double min, double max) {
        if (Double.isNaN(wanted)) return min;
        return Math.max(min, Math.min(max, Math.round(wanted * 10.0) / 10.0));
    }

    /** Cat se poate cumpara: cerut, plafonat de maximul per sesiune si de ce incape in baterie. */
    public static double buyable(double wantedKwh, double maxKwh, double freeKwh) {
        return kwh(Math.max(0, Math.min(wantedKwh, Math.min(maxKwh, freeKwh))));
    }

    /** Ce se returneaza: banii platiti minus energia efectiv livrata la tariful din momentul platii. */
    public static double refund(double paid, double deliveredKwh, double pricePerKwh) {
        double used = Math.min(paid, cost(deliveredKwh, pricePerKwh));
        return Math.max(0, money(paid - used));
    }

    /** Unitati de energie ale modului pe secund real: kW * 1000 / 3600 * scara de timp (1 kWh = 1000 unitati). */
    public static int unitsPerSecond(double powerKw, double timeScale) {
        if (powerKw <= 0 || timeScale <= 0) return 1;
        return Math.max(1, (int) Math.round(powerKw * 1000.0 / 3600.0 * timeScale));
    }

    /** Procentul bateriei dupa livrare (0..100). */
    public static int batteryPercent(double capUnits, double curUnits, double deliveredUnits) {
        if (capUnits <= 0) return 0;
        return (int) Math.max(0, Math.min(100, Math.round((curUnits + deliveredUnits) * 100.0 / capUnits)));
    }
}
