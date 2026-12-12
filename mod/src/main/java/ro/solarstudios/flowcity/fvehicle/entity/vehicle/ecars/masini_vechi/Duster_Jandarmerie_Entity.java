package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.masini_vechi;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Duster_Jandarmerie_Entity
extends LandVehicleEntity {
    public Duster_Jandarmerie_Entity(EntityType<? extends Duster_Jandarmerie_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(1.4f);
        this.setMaxSpeed(68.8f);
        this.setFuelCapacity(25000.0f);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_SPEED_BOAT_ENGINE.get();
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
    public boolean canMountTrailer() {
        return false;
    }

    @Override
    public SoundEvent getSirenSound() {
        return (SoundEvent)ModSounds.ENTITY_SIRENA_MONO.get();
    }
}
