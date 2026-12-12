package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.bmw;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Bmw_m3_competition_Entity
extends SportCarEntity {
    public Bmw_m3_competition_Entity(EntityType<? extends Bmw_m3_competition_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(1.8f);
        this.setMaxSpeed(90.0f);
        this.setFuelCapacity(25000.0f);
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
        return 2;
    }
}
