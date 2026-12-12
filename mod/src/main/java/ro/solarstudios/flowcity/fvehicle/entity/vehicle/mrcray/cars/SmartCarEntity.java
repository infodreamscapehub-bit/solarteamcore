package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.cars;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class SmartCarEntity
extends LandVehicleEntity {
    public SmartCarEntity(EntityType<? extends SmartCarEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(40.0f);
        this.setMaxUpStep(1.0f);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_BUMPER_CAR_ENGINE.get();
    }

    @Override
    public float getMinEnginePitch() {
        return 0.8f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.6f;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    public boolean canTowTrailer() {
        return true;
    }

    @Override
    public boolean canMountTrailer() {
        return false;
    }

    @Override
    public boolean isLockable() {
        return false;
    }
}
