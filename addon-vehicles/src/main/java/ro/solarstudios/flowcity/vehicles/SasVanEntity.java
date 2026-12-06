package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.entity.LandVehicleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Duba S.A.S. - furgon de interventie (original FlowCity). Fizica, motorul, combustibilul, cheia si locurile vin din
 * modulul "vehicle" prin data/flowcityvehicles/vehicles/properties/sasvan.json. Girofarul e comandat de claxon.
 */
public class SasVanEntity extends LandVehicleEntity {
    public SasVanEntity(EntityType<? extends LandVehicleEntity> type, Level level) {
        super(type, level);
    }
}
