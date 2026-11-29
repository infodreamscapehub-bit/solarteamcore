package ro.solarstudios.flowcity.vehicles;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;

/**
 * Vehiculele FlowCity (modele si entitati proprii) construite peste modul "vehicle" (MrCrayfish, port neoficial, GPL-3.0).
 * NU copiem cod sau asset-uri din el: ne inregistram entitatile prin API-ul lui public. Daca modul "vehicle" lipseste,
 * clasa asta nu atinge nimic din el (toate referintele sunt in clase separate, incarcate doar cand modul exista).
 */
public final class VehiclesBoot {
    private VehiclesBoot() {}

    public static boolean present() {
        return ModList.get().isLoaded("vehicle");
    }

    public static void init(IEventBus modBus) {
        if (!present()) return;
        FcVehicles.register(modBus);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FcVehiclesClient.register(modBus));
    }
}
