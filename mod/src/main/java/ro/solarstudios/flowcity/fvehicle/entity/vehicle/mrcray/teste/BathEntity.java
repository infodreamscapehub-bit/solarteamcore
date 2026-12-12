package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.teste;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PlaneEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class BathEntity
extends PlaneEntity {
    public BathEntity(EntityType<? extends BathEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(30.0f);
        this.setFuelConsumption(0.0f);
    }

    @Override
    public SoundEvent getEngineSound() {
        return null;
    }

    @Override
    public void updateVehicle() {
        if (this.isFlying() && this.getControllingPassenger() != null) {
            for (int i = 0; i < 4; ++i) {
                this.level().addParticle((ParticleOptions)ParticleTypes.DRIPPING_WATER, this.getX() - 0.25 + 0.5 * this.random.nextGaussian(), this.getY() + 0.5 * this.random.nextGaussian(), this.getZ() - 0.25 + 0.5 * this.random.nextGaussian(), 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public boolean canBeColored() {
        return false;
    }

    @Override
    public boolean isLockable() {
        return false;
    }
}
