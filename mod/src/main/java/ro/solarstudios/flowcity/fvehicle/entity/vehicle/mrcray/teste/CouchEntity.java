package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.teste;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class CouchEntity
extends LandVehicleEntity {
    public CouchEntity(EntityType<? extends CouchEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(30.0f);
        this.entityData.set(COLOR, 11546150);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_ATV_ENGINE.get();
    }

    @Override
    public boolean isLockable() {
        return false;
    }
}
