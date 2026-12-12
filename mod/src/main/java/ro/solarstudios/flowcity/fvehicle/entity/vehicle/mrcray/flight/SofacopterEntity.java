package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.flight;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.HelicopterEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class SofacopterEntity
extends HelicopterEntity {
    public SofacopterEntity(EntityType<? extends SofacopterEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setFuelCapacity(40000.0f);
        this.setFuelConsumption(0.5f);
        this.entityData.set(COLOR, 11546150);
        this.setMaxSpeed(50.0f);
    }

    @Override
    public boolean canBeColored() {
        return false;
    }
}
