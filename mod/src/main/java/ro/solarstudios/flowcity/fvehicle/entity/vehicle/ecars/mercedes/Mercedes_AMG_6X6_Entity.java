package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.mercedes;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Mercedes_AMG_6X6_Entity
extends SportCarEntity {
    public Mercedes_AMG_6X6_Entity(EntityType<? extends Mercedes_AMG_6X6_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(1.5f);
        this.setMaxSpeed(70.0f);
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
        return 5;
    }
}
