package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class Bugatti_chiron_Entity
extends SportCarEntity {
    public Bugatti_chiron_Entity(EntityType<? extends Bugatti_chiron_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(2.05f);
        this.setMaxSpeed(90.0f);
        this.setFuelCapacity(25000.0f);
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
        return 1;
    }
}
