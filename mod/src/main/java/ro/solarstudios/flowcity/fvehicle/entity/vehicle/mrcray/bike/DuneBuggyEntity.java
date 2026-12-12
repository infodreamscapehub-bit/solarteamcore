package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class DuneBuggyEntity
extends LandVehicleEntity {
    public DuneBuggyEntity(EntityType<? extends DuneBuggyEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(20.0f);
        this.setMaxUpStep(0.5f);
        this.setFuelCapacity(5000.0f);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.set(COLOR, 15905046);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_BUMPER_CAR_ENGINE.get();
    }

    @Override
    public boolean isLockable() {
        return false;
    }
}
