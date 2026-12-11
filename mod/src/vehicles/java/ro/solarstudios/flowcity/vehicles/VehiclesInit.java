package ro.solarstudios.flowcity.vehicles;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;

/**
 * Vehiculele FlowCity (Logan PD, Duba S.A.S., pachetul FlowCity, masinile RYL), construite peste modul "vehicle"
 * (MrCrayfish, port neoficial 1.20.1). Apelat din FlowCity DOAR daca modul "vehicle" e instalat: fara el, nicio clasa
 * din acest pachet nu se incarca si FlowCityCore porneste normal.
 * Id-urile raman "flowcityvehicles:<nume>" (ca in fostul addon), ca garajele si comenzile /summon sa mearga la fel.
 */
public final class VehiclesInit {
    public static final String NS = "flowcityvehicles";

    private VehiclesInit() {}

    public static void init(IEventBus modBus) {
        FcVehicles.register(modBus);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FcVehiclesClient.register(modBus));
    }
}
