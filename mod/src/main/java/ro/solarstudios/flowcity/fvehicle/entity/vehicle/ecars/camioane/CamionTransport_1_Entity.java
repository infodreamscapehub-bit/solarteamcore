package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.camioane;

import ro.solarstudios.flowcity.fvehicle.entity.evehentity.SportCarEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class CamionTransport_1_Entity
extends SportCarEntity {
    private static final EntityDataAccessor<Integer> CONTAINER_TYPE = SynchedEntityData.defineId(CamionTransport_1_Entity.class, (EntityDataSerializer)EntityDataSerializers.INT);

    public CamionTransport_1_Entity(EntityType<? extends CamionTransport_1_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(0.75f);
        this.setMaxSpeed(45.0f);
        this.setFuelCapacity(25000.0f);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CONTAINER_TYPE, 0);
    }

    public int getContainerType() {
        return (Integer)this.entityData.get(CONTAINER_TYPE);
    }

    public void setContainerType(int type) {
        this.entityData.set(CONTAINER_TYPE, type);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("ContainerType")) {
            this.setContainerType(compound.getInt("ContainerType"));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("ContainerType", this.getContainerType());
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
}
