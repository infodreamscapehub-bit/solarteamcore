package ro.solarstudios.flowcity.fvehicle.compat;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class EconomyConfig {
    private EconomyConfig() {}
    public static double getFertilizingPrice() { return 0; }
    public static double getFertilizingUnitXp() { return 0; }
    public static double getPlantingPrice() { return 0; }
    public static double getPlantingUnitXp() { return 0; }
}
