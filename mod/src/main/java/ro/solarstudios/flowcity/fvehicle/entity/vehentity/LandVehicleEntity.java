package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.client.VehicleHelper;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDrift;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class LandVehicleEntity
extends WheeledVehicleEntity {
    private static final EntityDataAccessor<Boolean> DRIFTING = SynchedEntityData.defineId(LandVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    public float drifting;
    public float additionalYaw;
    public float prevAdditionalYaw;
    public float frontWheelRotation;
    public float prevFrontWheelRotation;
    public float rearWheelRotation;
    public float prevRearWheelRotation;

    public LandVehicleEntity(EntityType<?> entityType, Level worldIn) {
        super(entityType, worldIn);
    }

    @Override
    public boolean hasVehicleLockAccess(ServerPlayer player) {
        UUID ownerUuid;
        boolean isLocked;
        if (this.getPersistentData().getBoolean("IsJobVehicle") || this.getPersistentData().getBoolean("IsFarmerMachinery")) {
            return true;
        }
        boolean bl = isLocked = this.getPersistentData().getBoolean("IsLocked") || this.getTags().contains("GarageLocked");
        if (!isLocked) {
            return true;
        }
        if (player.hasPermissions(2)) {
            return true;
        }
        String factionName = this.getPersistentData().getString("FactionOwner");
        if (!factionName.isEmpty()) {
            String reqPerm;
            if (!GarageManager.hasFactionAccess((ServerPlayer)player, (String)factionName)) {
                return false;
            }
            return !this.getPersistentData().contains("RequiredPermission") || (reqPerm = this.getPersistentData().getString("RequiredPermission")).isEmpty() || GarageManager.checkPermission((ServerPlayer)player, (String)reqPerm);
        }
        UUID uUID = ownerUuid = this.getPersistentData().hasUUID("GarageOwner") ? this.getPersistentData().getUUID("GarageOwner") : this.getOwner();
        if (ownerUuid != null && player.getUUID().equals(ownerUuid)) {
            return true;
        }
        ListTag trustList = this.getPersistentData().getList("TrustedPlayers", 8);
        int i = 0;
        while (i < trustList.size()) {
            if (trustList.getString(i).equalsIgnoreCase(player.getUUID().toString())) {
                return true;
            }
            ++i;
        }
        return false;
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DRIFTING, false);
    }

    @Override
    public void onUpdateVehicle() {
        super.onUpdateVehicle();
        this.updateWheels();
    }

    @Override
    public void updateVehicle() {
        this.prevAdditionalYaw = this.additionalYaw;
        if (Math.abs(this.frontWheelRotation) >= 3600.0f) {
            this.frontWheelRotation %= 360.0f;
        }
        if (Math.abs(this.rearWheelRotation) >= 3600.0f) {
            this.rearWheelRotation %= 360.0f;
        }
        this.prevFrontWheelRotation = this.frontWheelRotation;
        this.prevRearWheelRotation = this.rearWheelRotation;
        this.updateDrifting();
    }

    @Override
    public void onClientUpdate() {
        super.onClientUpdate();
        LivingEntity entity = this.getControllingPassenger();
        if (entity != null && entity.equals(Minecraft.getInstance().player)) {
            boolean drifting = VehicleHelper.isDrifting();
            if (this.isDrifting() != drifting) {
                this.setDrifting(drifting);
                PacketHandler.instance.sendToServer(new MessageDrift(drifting));
            }
        }
    }

    @Override
    public void updateVehicleMotion() {
        float currentSpeed = this.currentSpeed;
        if (this.speedMultiplier > 1.0f) {
            this.speedMultiplier = 1.0f;
        }
        currentSpeed += currentSpeed * this.speedMultiplier;
        VehicleProperties properties = this.getProperties();
        if (properties.getFrontAxelVec() != null && properties.getRearAxelVec() != null) {
            PoweredVehicleEntity.AccelerationDirection acceleration = this.getAcceleration();
            if (acceleration == PoweredVehicleEntity.AccelerationDirection.CHARGING && this.charging) {
                PartPosition bodyPosition = properties.getBodyPosition();
                Vec3 frontAxel = properties.getFrontAxelVec().scale(0.0625).scale(bodyPosition.getScale());
                Vec3 nextFrontAxel = frontAxel.yRot(this.turnAngle / 20.0f * ((float)Math.PI / 180));
                Vec3 deltaAxel = frontAxel.subtract(nextFrontAxel).yRot(-this.getYRot() * ((float)Math.PI / 180));
                double deltaYaw = -this.turnAngle / 20.0f;
                this.setYRot((float)((double)this.getYRot() + deltaYaw));
                this.deltaYaw = (float)(-deltaYaw);
                this.vehicleMotionX = (float)deltaAxel.x();
                if (!this.launching) {
                    this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.08, 0.0));
                }
                this.vehicleMotionZ = (float)deltaAxel.z();
                return;
            }
            PartPosition bodyPosition = properties.getBodyPosition();
            Vec3 nextFrontAxelVec = new Vec3(0.0, 0.0, (double)(currentSpeed / 72.0f)).yRot(this.wheelAngle * ((float)Math.PI / 180));
            nextFrontAxelVec = nextFrontAxelVec.add(properties.getFrontAxelVec().scale(0.0625).scale(bodyPosition.getScale()));
            Vec3 nextRearAxelVec = new Vec3(0.0, 0.0, (double)(currentSpeed / 72.0f));
            nextRearAxelVec = nextRearAxelVec.add(properties.getRearAxelVec().scale(0.0625).scale(bodyPosition.getScale()));
            double deltaYaw = Math.toDegrees(Math.atan2(nextRearAxelVec.z - nextFrontAxelVec.z, nextRearAxelVec.x - nextFrontAxelVec.x)) + 90.0;
            if (this.isRearWheelSteering()) {
                deltaYaw -= 180.0;
            }
            this.setYRot((float)((double)this.getYRot() + deltaYaw));
            this.deltaYaw = (float)(-deltaYaw);
            Vec3 nextVehicleVec = nextFrontAxelVec.add(nextRearAxelVec).scale(0.5);
            nextVehicleVec = nextVehicleVec.subtract(properties.getFrontAxelVec().add(properties.getRearAxelVec()).scale(0.0625).scale(bodyPosition.getScale()).scale(0.5));
            nextVehicleVec = nextVehicleVec.scale(bodyPosition.getScale()).yRot((-this.getYRot() + 90.0f) * ((float)Math.PI / 180));
            float targetRotation = (float)Math.toDegrees(Math.atan2(nextVehicleVec.z, nextVehicleVec.x));
            float f1 = Mth.sin((float)(targetRotation * ((float)Math.PI / 180))) / 72.0f * (float)(currentSpeed > 0.0f ? 1 : -1);
            float f2 = Mth.cos((float)(targetRotation * ((float)Math.PI / 180))) / 72.0f * (float)(currentSpeed > 0.0f ? 1 : -1);
            this.vehicleMotionX = -currentSpeed * f1;
            if (!this.launching) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.08, 0.0));
            }
            this.vehicleMotionZ = currentSpeed * f2;
        } else {
            float f1 = Mth.sin((float)(this.getYRot() * ((float)Math.PI / 180))) / 72.0f;
            float f2 = Mth.cos((float)(this.getYRot() * ((float)Math.PI / 180))) / 72.0f;
            this.vehicleMotionX = -currentSpeed * f1;
            if (!this.launching) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.08, 0.0));
            }
            this.vehicleMotionZ = currentSpeed * f2;
        }
    }

    @Override
    protected void updateTurning() {
        this.turnAngle = this.level().isClientSide() ? VehicleHelper.getTargetTurnAngle(this, this.isDrifting()) : 0.0f;
        float speed = Math.abs(this.currentSpeed);
        float steeringScale = this.computeSteeringScale(speed);
        this.wheelAngle = this.turnAngle * steeringScale;
        VehicleProperties properties = this.getProperties();
        if (properties.getFrontAxelVec() == null || properties.getRearAxelVec() == null) {
            this.deltaYaw = this.wheelAngle * (this.currentSpeed / 108.0f) / 2.0f;
        }
        if (this.level().isClientSide) {
            this.targetWheelAngle = this.isDrifting() ? -35.0f * (this.turnAngle / (float)this.getMaxTurnAngle()) * this.getNormalSpeed() : this.wheelAngle - 35.0f * (this.turnAngle / (float)this.getMaxTurnAngle()) * this.drifting;
            this.renderWheelAngle += (this.targetWheelAngle - this.renderWheelAngle) * (this.isDrifting() ? 0.35f : 0.5f);
        }
    }

    protected float computeSteeringScale(float speed) {
        return speed <= 39.6f ? 1.0f - speed / 72.0f : 0.45f / (1.0f + (speed - 39.6f) / 40.0f);
    }

    private void updateDrifting() {
        PoweredVehicleEntity.TurnDirection turnDirection = this.getTurnDirection();
        if (this.getControllingPassenger() != null && this.isDrifting()) {
            if (turnDirection != PoweredVehicleEntity.TurnDirection.FORWARD) {
                PoweredVehicleEntity.AccelerationDirection acceleration = this.getAcceleration();
                if (acceleration == PoweredVehicleEntity.AccelerationDirection.FORWARD) {
                    this.currentSpeed *= 0.975f;
                }
                this.drifting = Math.min(1.0f, this.drifting + 0.025f);
            }
        } else {
            this.drifting *= 0.95f;
        }
        this.additionalYaw = 25.0f * this.drifting * (this.turnAngle / (float)this.getMaxTurnAngle()) * Math.min(this.getActualMaxSpeed(), this.getActualSpeed() * 2.0f);
        this.deltaYaw = this.wheelAngle * (this.currentSpeed / 108.0f) / (this.isDrifting() ? 1.5f : 2.0f);
    }

    public void updateWheels() {
        Wheel rearWheel;
        VehicleProperties properties = this.getProperties();
        double wheelCircumference = 24.0;
        double vehicleScale = properties.getBodyPosition().getScale();
        double speed = this.getSpeed() * 0.2777778f;
        Wheel frontWheel = properties.getFirstFrontWheel();
        if (frontWheel != null && !this.charging) {
            double frontWheelCircumference = wheelCircumference * vehicleScale * (double)frontWheel.getScaleY();
            double rotation = speed * 16.0 / frontWheelCircumference;
            this.frontWheelRotation = (float)((double)this.frontWheelRotation - rotation * 20.0);
        }
        if ((rearWheel = properties.getFirstRearWheel()) != null) {
            double rearWheelCircumference = wheelCircumference * vehicleScale * (double)rearWheel.getScaleY();
            double rotation = speed * 16.0 / rearWheelCircumference;
            this.rearWheelRotation = (float)((double)this.rearWheelRotation - rotation * 20.0);
        }
    }

    @Override
    public void createParticles() {
        if (this.canDrive()) {
            super.createParticles();
        }
    }

    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (this.getControllingPassenger() == null) {
            this.setYRot(this.getYRot() - this.additionalYaw);
            this.additionalYaw = 0.0f;
            this.drifting = 0.0f;
        }
    }

    public void setDrifting(boolean drifting) {
        this.entityData.set(DRIFTING, drifting);
    }

    public boolean isDrifting() {
        return (Boolean)this.entityData.get(DRIFTING);
    }

    @Override
    protected float getModifiedAccelerationSpeed() {
        if (this.trailer == null) {
            return super.getModifiedAccelerationSpeed();
        }
        if (this.trailer.getPassengers().size() > 0) {
            return super.getModifiedAccelerationSpeed() * 0.5f;
        }
        return super.getModifiedAccelerationSpeed() * 0.8f;
    }

    @Override
    public float getModifiedRotationYaw() {
        return this.getYRot() - this.additionalYaw;
    }

    public boolean isRearWheelSteering() {
        VehicleProperties properties = this.getProperties();
        return properties.getFrontAxelVec() != null && properties.getRearAxelVec() != null && properties.getFrontAxelVec().z < properties.getRearAxelVec().z;
    }

    @Override
    protected boolean canCharge() {
        return true;
    }

    public boolean canWheelie() {
        return true;
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        VehicleProperties properties = this.getProperties();
        List<Seat> seats = properties != null ? properties.getSeats() : null;
        float yaw = this.getModifiedRotationYaw();
        double yawRad = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
        Vec3 left = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad));
        int seatIndex = this.getSeatTracker().getSeatIndex(passenger.getUUID());
        double lateralSide = 1.0;
        double longitudinalOffset = 0.0;
        Vec3 relPos = passenger.position().subtract(this.position());
        double currentLateral = relPos.x * left.x + relPos.z * left.z;
        double currentForward = relPos.x * forward.x + relPos.z * forward.z;
        if (Math.abs(currentLateral) > 0.05) {
            lateralSide = currentLateral > 0.0 ? 1.0 : -1.0;
            longitudinalOffset = currentForward;
        } else if (seatIndex != -1 && seats != null && seatIndex < seats.size()) {
            double scale;
            Seat seat = seats.get(seatIndex);
            Vec3 seatPos = seat.getPosition();
            double d = scale = properties.getBodyPosition() != null ? properties.getBodyPosition().getScale() : 1.0;
            if (seat.isDriverSeat()) {
                lateralSide = 1.0;
            } else if (seatPos.x != 0.0) {
                lateralSide = seatPos.x < 0.0 ? 1.0 : -1.0;
            }
            longitudinalOffset = seatPos.z * scale * 0.0625;
        }
        double halfWidth = (double)this.getBbWidth() / 2.0;
        double baseSideDist = halfWidth + 0.65;
        double extendedSideDist = halfWidth + 1.15;
        double halfLength = Math.max(halfWidth, 1.25);
        ArrayList<Vec3> candidateOffsets = new ArrayList<Vec3>();
        Vec3 fwdOffset = forward.scale(longitudinalOffset);
        candidateOffsets.add(left.scale(lateralSide * baseSideDist).add(fwdOffset));
        candidateOffsets.add(left.scale(lateralSide * extendedSideDist).add(fwdOffset));
        candidateOffsets.add(left.scale(lateralSide * baseSideDist).add(forward.scale(longitudinalOffset + 0.5)));
        candidateOffsets.add(left.scale(lateralSide * baseSideDist).add(forward.scale(longitudinalOffset - 0.5)));
        candidateOffsets.add(left.scale(-lateralSide * baseSideDist).add(fwdOffset));
        candidateOffsets.add(left.scale(-lateralSide * extendedSideDist).add(fwdOffset));
        candidateOffsets.add(left.scale(-lateralSide * baseSideDist).add(forward.scale(longitudinalOffset + 0.5)));
        candidateOffsets.add(left.scale(-lateralSide * baseSideDist).add(forward.scale(longitudinalOffset - 0.5)));
        candidateOffsets.add(forward.scale(-halfLength - 0.65));
        candidateOffsets.add(forward.scale(halfLength + 0.65));
        int vehicleY = BlockPos.containing((double)this.getX(), (double)(this.getY() + 0.5), (double)this.getZ()).getY();
        Iterator iterator = candidateOffsets.iterator();
        block0: while (iterator.hasNext()) {
            Vec3 offset = (Vec3)iterator.next();
            Vec3 candidatePos = this.position().add(offset);
            int[] nArray = new int[]{0, 1, -1, -2, 2};
            int n = nArray.length;
            int n2 = 0;
            while (true) {
                if (n2 >= n) continue block0;
                int dy = nArray[n2];
                BlockPos checkPos = BlockPos.containing((double)candidatePos.x, (double)(vehicleY + dy), (double)candidatePos.z);
                double floorHeight = this.level().getBlockFloorHeight(checkPos);
                if (DismountHelper.isBlockFloorValid((double)floorHeight)) {
                    Vec3 dismountVec = new Vec3(candidatePos.x, (double)checkPos.getY() + floorHeight, candidatePos.z);
                    for (Pose pose : passenger.getDismountPoses()) {
                        AABB playerBox = passenger.getLocalBoundsForPose(pose).move(dismountVec);
                        if (!DismountHelper.canDismountTo((CollisionGetter)this.level(), (Vec3)dismountVec, (LivingEntity)passenger, (Pose)pose) || this.getBoundingBox().intersects(playerBox) || passenger.getType().isBlockDangerous(this.level().getBlockState(checkPos)) || this.level().getBlockState(checkPos).is(BlockTags.INVALID_SPAWN_INSIDE) || this.level().getBlockState(checkPos.above()).is(BlockTags.INVALID_SPAWN_INSIDE)) continue;
                        passenger.setPose(pose);
                        return dismountVec;
                    }
                }
                ++n2;
            }
            break;
        }
        return super.getDismountLocationForPassenger(passenger);
    }
}
