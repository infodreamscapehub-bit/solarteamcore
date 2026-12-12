package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.cars;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class MiniBusEntity
extends LandVehicleEntity {
    public MiniBusEntity(EntityType<? extends MiniBusEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(39.0f);
        this.setTurnSensitivity(4);
        this.setFuelCapacity(30000.0f);
        this.setFuelConsumption(0.375f);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_MINI_BUS_ENGINE.get();
    }

    @Override
    public float getMinEnginePitch() {
        return 0.75f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.25f;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    public boolean canTowTrailer() {
        return true;
    }
}
