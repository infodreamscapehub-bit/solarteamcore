package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.entity.LandVehicleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Ambulanta SMURD (original FlowCity). Fizica, motorul, combustibilul, cheia si locurile vin din data/flowcityvehicles/vehicles/properties/ambulanta.json. Girofarul e comandat de claxon. */
public class AmbulantaEntity extends LandVehicleEntity {
    public AmbulantaEntity(EntityType<? extends LandVehicleEntity> type, Level level) {
        super(type, level);
    }
}
