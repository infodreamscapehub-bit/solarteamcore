package ro.solarstudios.flowcity.fvehicle.entity.evehentity;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public abstract class SportCarEntity
extends LandVehicleEntity {
    public SportCarEntity(EntityType<?> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxUpStep(1.0f);
    }
}
