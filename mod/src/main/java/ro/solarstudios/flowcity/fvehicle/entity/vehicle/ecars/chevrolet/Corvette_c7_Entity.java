package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.chevrolet;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Corvette_c7_Entity
extends SportCarEntity {
    public Corvette_c7_Entity(EntityType<? extends Corvette_c7_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(2.02f);
        this.setMaxSpeed(85.0f);
        this.setFuelCapacity(29000.0f);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.SPORT_MOTOR.get();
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
    public int getTrunkRows() {
        return 1;
    }
}
