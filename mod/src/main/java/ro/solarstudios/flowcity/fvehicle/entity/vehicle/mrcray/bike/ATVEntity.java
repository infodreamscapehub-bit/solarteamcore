package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class ATVEntity
extends LandVehicleEntity {
    public ATVEntity(EntityType<? extends ATVEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(41.0f);
        this.setFuelCapacity(20000.0f);
    }

    @Override
    public PoweredVehicleEntity.FuelPortType getFuelPortType() {
        return PoweredVehicleEntity.FuelPortType.SMALL;
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_ATV_ENGINE.get();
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
