package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.entity.LandVehicleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Vehicul terestru generic FlowCity (ambulanta, politie, taxi, sedan, pompieri): fizica si locurile vin din proprietatile JSON ale fiecarui tip. */
public class CityVehicleEntity extends LandVehicleEntity {
    public CityVehicleEntity(EntityType<? extends LandVehicleEntity> type, Level level) {
        super(type, level);
    }
}
