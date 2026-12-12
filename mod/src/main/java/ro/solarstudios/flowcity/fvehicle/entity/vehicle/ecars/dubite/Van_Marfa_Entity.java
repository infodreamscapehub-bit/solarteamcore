package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.dubite;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Van_Marfa_Entity
extends SportCarEntity {
    public Van_Marfa_Entity(EntityType<? extends Van_Marfa_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(1.1f);
        this.setMaxSpeed(50.0f);
        this.setFuelCapacity(35000.0f);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_MINI_BUS_ENGINE.get();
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
        return 6;
    }
}
