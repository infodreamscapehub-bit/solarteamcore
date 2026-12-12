package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Porche_911_turbo_s_Entity
extends SportCarEntity {
    public Porche_911_turbo_s_Entity(EntityType<? extends Porche_911_turbo_s_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(1.9f);
        this.setMaxSpeed(86.8f);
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
        return 1;
    }
}
