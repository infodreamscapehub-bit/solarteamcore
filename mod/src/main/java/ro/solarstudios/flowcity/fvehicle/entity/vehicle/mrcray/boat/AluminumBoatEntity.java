package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.boat;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.BoatEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class AluminumBoatEntity
extends BoatEntity {
    public AluminumBoatEntity(EntityType<? extends AluminumBoatEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(35.0f);
        this.setTurnSensitivity(5);
        this.setMaxTurnAngle(20);
        this.setFuelCapacity(25000.0f);
        this.setFuelConsumption(0.5f);
    }

    @Override
    public boolean isLockable() {
        return false;
    }

    @Override
    public void createParticles() {
        if (this.state == BoatEntity.State.IN_WATER && this.getAcceleration() == PoweredVehicleEntity.AccelerationDirection.FORWARD) {
            int i;
            for (i = 0; i < 5; ++i) {
                this.level().addParticle((ParticleOptions)ParticleTypes.SPLASH, this.getX() + ((double)this.random.nextFloat() - 0.5) * (double)this.getBbWidth(), this.getBoundingBox().minY + 0.1, this.getZ() + ((double)this.random.nextFloat() - 0.5) * (double)this.getBbWidth(), -this.getDeltaMovement().x * 4.0, 1.5, -this.getDeltaMovement().z * 4.0);
            }
            for (i = 0; i < 5; ++i) {
                this.level().addParticle((ParticleOptions)ParticleTypes.BUBBLE, this.getX() + ((double)this.random.nextFloat() - 0.5) * (double)this.getBbWidth(), this.getBoundingBox().minY + 0.1, this.getZ() + ((double)this.random.nextFloat() - 0.5) * (double)this.getBbWidth(), -this.getDeltaMovement().x * 2.0, 0.0, -this.getDeltaMovement().z * 2.0);
            }
        }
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
        return 1.5f;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    public boolean canMountTrailer() {
        return false;
    }
}
