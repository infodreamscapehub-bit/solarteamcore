package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.entity.LandVehicleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Logan PD - berlina de politie (original FlowCity). Fizica, motorul, combustibilul, cheia, locurile vin din modulul
 * "vehicle" prin proprietatile din data/flowcityvehicles/vehicles/properties/loganpd.json. Girofarul/sirena sunt
 * comandate de claxon (starea HORN e deja sincronizata de modul).
 */
public class LoganPdEntity extends LandVehicleEntity {
    public LoganPdEntity(EntityType<? extends LandVehicleEntity> type, Level level) {
        super(type, level);
    }
}
