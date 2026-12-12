package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehiclePanelGestureType;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.item.SprayCanItem;
import ro.solarstudios.flowcity.fvehicle.item.SteeringWheelItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_VehiclePanelGesturePacket;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.fvehicle.compat.CementCarryManager;

public abstract class ArticulatedVehicleEntity
extends LandVehicleEntity {
    public static final int DOOR_FL = 0;
    public static final int DOOR_FR = 1;
    public static final int DOOR_RL = 2;
    public static final int DOOR_RR = 3;
    public static final int PANEL_HOOD = 4;
    public static final int PANEL_TRUNK = 5;
    public static final int LIGHT_HIGH_BEAM = 0;
    public static final int LIGHT_HAZARDS = 1;
    public static final int LIGHT_BRAKING = 2;
    public static final int LIGHT_LOW_BEAM = 3;
    public static final int LIGHT_TURN_LEFT = 4;
    public static final int LIGHT_TURN_RIGHT = 5;
    protected static final int ALL_LIGHT_MASK = 63;
    protected static final int PERSISTENT_LIGHT_MASK = 59;
    public static final int WHEEL_FL = 0;
    public static final int WHEEL_FR = 1;
    public static final int WHEEL_RL = 2;
    public static final int WHEEL_RR = 3;
    private static final EntityDataAccessor<Byte> PANEL_MASK = SynchedEntityData.defineId(ArticulatedVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> WINDOW_MASK = SynchedEntityData.defineId(ArticulatedVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> LIGHT_FLAGS = SynchedEntityData.defineId(ArticulatedVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> CARGO_FILL_LEVEL = SynchedEntityData.defineId(ArticulatedVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BYTE);
    protected final float[] prevDoorProgress = new float[4];
    protected final float[] doorProgress = new float[4];
    protected final float[] prevWindowProgress = new float[4];
    protected final float[] windowProgress = new float[4];
    protected float prevHoodProgress;
    protected float hoodProgress;
    protected float prevTrunkProgress;
    protected float trunkProgress;
    protected float prevFanSpinDeg;
    protected float fanSpinDeg;
    protected float prevSuspRollDeg;
    protected float suspRollDeg;
    protected float prevSuspPitchDeg;
    protected float suspPitchDeg;
    protected float lastTickSpeed;
    protected float lastSpeedDelta;
    private long lastEngineRepairTick = -100L;

    protected ArticulatedVehicleEntity(EntityType<?> entityType, Level worldIn) {
        super(entityType, worldIn);
        this.setMaxUpStep(1.0f);
    }

    public abstract ArticulatedVehicleSpec getArticulatedSpec();

    protected String getMissingEngineReminder() {
        return this.getArticulatedSpec().chatPrefix() + " Lipseste motorul! Deschide capota si monteaza un motor.";
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PANEL_MASK, (byte)0);
        this.entityData.define(WINDOW_MASK, (byte)0);
        this.entityData.define(LIGHT_FLAGS, (byte)0);
        this.entityData.define(CARGO_FILL_LEVEL, (byte)0);
    }

    @Override
    public boolean supportsEditInventory() {
        return false;
    }

    @Override
    @Nullable
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player playerEntity) {
        return null;
    }

    @Override
    public boolean shouldRenderEngine() {
        return true;
    }

    @Override
    public boolean shouldShowEngineSmoke() {
        return true;
    }

    @Override
    public Vec3 getEngineSmokePosition() {
        return this.getArticulatedSpec().engineSmokeLocalPos();
    }

    @Override
    public boolean hasTrunk() {
        return this.getArticulatedSpec().hasTrunkPanel() && this.getTrunkRows() > 0;
    }

    public byte getPanelMask() {
        return (Byte)this.entityData.get(PANEL_MASK);
    }

    public void setPanelMask(byte mask) {
        this.entityData.set(PANEL_MASK, ((byte)(mask & 0x3F)));
    }

    public boolean isPanelOpen(int bitIndex) {
        if (bitIndex < 0 || bitIndex > 5) {
            return false;
        }
        return (this.getPanelMask() & 1 << bitIndex) != 0;
    }

    public void setPanelOpen(int bitIndex, boolean open) {
        if (bitIndex < 0 || bitIndex > 5) {
            return;
        }
        int mask = this.getPanelMask() & 0x3F;
        mask = open ? (mask |= 1 << bitIndex) : (mask &= ~(1 << bitIndex));
        this.setPanelMask((byte)mask);
    }

    public boolean isDoorOpen(int doorIndex) {
        return doorIndex >= 0 && doorIndex < 4 && this.isPanelOpen(doorIndex);
    }

    public void setDoorOpen(int doorIndex, boolean open) {
        if (doorIndex >= 0 && doorIndex < 4 && this.getArticulatedSpec().hasDoor(doorIndex)) {
            this.setPanelOpen(doorIndex, open);
        }
    }

    public boolean isHoodOpen() {
        return this.getArticulatedSpec().hasHood() && this.isPanelOpen(4);
    }

    public void setHoodOpen(boolean open) {
        if (this.getArticulatedSpec().hasHood()) {
            this.setPanelOpen(4, open);
        }
    }

    public boolean isTrunkOpen() {
        return this.getArticulatedSpec().hasTrunkPanel() && this.isPanelOpen(5);
    }

    public void setTrunkOpen(boolean open) {
        if (this.getArticulatedSpec().hasTrunkPanel()) {
            this.setPanelOpen(5, open);
        }
    }

    public byte getWindowMask() {
        return (Byte)this.entityData.get(WINDOW_MASK);
    }

    public void setWindowMask(byte mask) {
        this.entityData.set(WINDOW_MASK, ((byte)(mask & 0xF)));
    }

    public boolean isWindowRolledDown(int windowIndex) {
        return windowIndex >= 0 && windowIndex < 4 && (this.getWindowMask() & 1 << windowIndex) != 0;
    }

    public void setWindowRolledDown(int windowIndex, boolean down) {
        if (windowIndex < 0 || windowIndex >= 4 || !this.getArticulatedSpec().hasWindows()) {
            return;
        }
        int mask = this.getWindowMask() & 0xF;
        mask = down ? (mask |= 1 << windowIndex) : (mask &= ~(1 << windowIndex));
        this.setWindowMask((byte)mask);
    }

    public byte getLightFlags() {
        return (Byte)this.entityData.get(LIGHT_FLAGS);
    }

    public void setLightFlags(byte flags) {
        this.entityData.set(LIGHT_FLAGS, ((byte)(flags & 0x3F)));
    }

    public boolean hasLightFlag(int bit) {
        return bit >= 0 && bit <= 5 && (this.getLightFlags() & 1 << bit) != 0;
    }

    public void setLightFlag(int bit, boolean active) {
        if (bit < 0 || bit > 5) {
            return;
        }
        int flags = this.getLightFlags() & 0x3F;
        flags = active ? (flags |= 1 << bit) : (flags &= ~(1 << bit));
        this.setLightFlags((byte)flags);
    }

    public boolean isLowBeamActive() {
        return this.hasLightFlag(3);
    }

    public void setLowBeamActive(boolean active) {
        this.setLightFlag(3, active);
    }

    public boolean isHighBeamActive() {
        return this.hasLightFlag(0);
    }

    public void setHighBeamActive(boolean active) {
        this.setLightFlag(0, active);
    }

    public boolean isTurnLeftActive() {
        return this.hasLightFlag(4);
    }

    public void setTurnLeftActive(boolean active) {
        this.setLightFlag(4, active);
    }

    public boolean isTurnRightActive() {
        return this.hasLightFlag(5);
    }

    public void setTurnRightActive(boolean active) {
        this.setLightFlag(5, active);
    }

    public boolean isHazardsActive() {
        return this.hasLightFlag(1);
    }

    public void setHazardsActive(boolean active) {
        this.setLightFlag(1, active);
    }

    public boolean isBrakingActive() {
        return this.hasLightFlag(2);
    }

    public int getCargoFillLevel() {
        return Mth.clamp((int)((Byte)this.entityData.get(CARGO_FILL_LEVEL)).byteValue(), (int)0, (int)4);
    }

    protected void refreshCargoFillLevel() {
        this.entityData.set(CARGO_FILL_LEVEL, this.computeCargoFillLevel());
    }

    public boolean canApplyEngineRepairNow(long gameTime) {
        if (gameTime - this.lastEngineRepairTick < 8L) {
            return false;
        }
        this.lastEngineRepairTick = gameTime;
        return true;
    }

    public float getDoorOpenProgress(int doorIndex, float partialTicks) {
        if (doorIndex >= 0 && doorIndex < 4) {
            return ArticulatedVehicleEntity.smoothStep(Mth.lerp((float)partialTicks, (float)this.prevDoorProgress[doorIndex], (float)this.doorProgress[doorIndex]));
        }
        return 0.0f;
    }

    public float getWindowDownProgress(int windowIndex, float partialTicks) {
        if (windowIndex >= 0 && windowIndex < 4) {
            return Mth.lerp((float)partialTicks, (float)this.prevWindowProgress[windowIndex], (float)this.windowProgress[windowIndex]);
        }
        return 0.0f;
    }

    public float getHoodOpenProgress(float partialTicks) {
        return ArticulatedVehicleEntity.smoothStep(Mth.lerp((float)partialTicks, (float)this.prevHoodProgress, (float)this.hoodProgress));
    }

    public float getTrunkOpenProgress(float partialTicks) {
        return ArticulatedVehicleEntity.smoothStep(Mth.lerp((float)partialTicks, (float)this.prevTrunkProgress, (float)this.trunkProgress));
    }

    public float getFanSpinDegrees(float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)this.prevFanSpinDeg, (float)this.fanSpinDeg);
    }

    public float getSuspensionRollDegrees(float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)this.prevSuspRollDeg, (float)this.suspRollDeg);
    }

    public float getSuspensionPitchDegrees(float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)this.prevSuspPitchDeg, (float)this.suspPitchDeg);
    }

    protected static float smoothStep(float t) {
        float c = Mth.clamp((float)t, (float)0.0f, (float)1.0f);
        return c * c * (3.0f - 2.0f * c);
    }

    protected static float approach(float current, float target, float maxDelta) {
        if (current < target) {
            return Math.min(target, current + maxDelta);
        }
        if (current > target) {
            return Math.max(target, current - maxDelta);
        }
        return target;
    }

    @Override
    public void tick() {
        super.tick();
        ArticulatedVehicleSpec spec = this.getArticulatedSpec();
        for (int i = 0; i < 4; ++i) {
            this.prevDoorProgress[i] = this.doorProgress[i];
            this.doorProgress[i] = ArticulatedVehicleEntity.approach(this.doorProgress[i], this.isDoorOpen(i) ? 1.0f : 0.0f, 0.14f);
            this.prevWindowProgress[i] = this.windowProgress[i];
            this.windowProgress[i] = ArticulatedVehicleEntity.approach(this.windowProgress[i], this.isWindowRolledDown(i) ? 1.0f : 0.0f, 0.11f);
        }
        this.prevHoodProgress = this.hoodProgress;
        this.hoodProgress = ArticulatedVehicleEntity.approach(this.hoodProgress, this.isHoodOpen() ? 1.0f : 0.0f, 0.11f);
        this.prevTrunkProgress = this.trunkProgress;
        this.trunkProgress = ArticulatedVehicleEntity.approach(this.trunkProgress, this.isTrunkOpen() ? 1.0f : 0.0f, 0.12f);
        this.prevSuspRollDeg = this.suspRollDeg;
        this.prevSuspPitchDeg = this.suspPitchDeg;
        this.prevFanSpinDeg = this.fanSpinDeg;
        if (this.isEnginePowered()) {
            float speedRatio = Math.min(1.5f, Math.abs(this.currentSpeed) / Math.max(1.0f, this.getMaxSpeed()));
            this.fanSpinDeg = (this.fanSpinDeg + 26.0f + 38.0f * speedRatio) % 36000.0f;
        }
        float speedNorm = Mth.clamp((float)(this.currentSpeed / Math.max(1.0f, this.getMaxSpeed())), (float)-1.0f, (float)1.2f);
        float steerNorm = Mth.clamp((float)(this.turnAngle / 45.0f), (float)-1.0f, (float)1.0f);
        float deltaSpeed = this.currentSpeed - this.lastTickSpeed;
        this.lastTickSpeed = this.currentSpeed;
        this.lastSpeedDelta = deltaSpeed;
        if (spec.softSuspension()) {
            float targetRoll = Mth.clamp((float)(-steerNorm * Math.abs(speedNorm) * 4.2f), (float)-3.8f, (float)3.8f);
            float targetPitch = Mth.clamp((float)(-deltaSpeed * 1.45f), (float)-2.5f, (float)2.5f);
            if (!(this.getVehicle() instanceof EntityJack) && (this.hasDamagedWheels() || this.hasWheelStack() && !this.hasAllWheelsInstalled())) {
                float wFL = this.getCornerSagWeight(0);
                float wFR = this.getCornerSagWeight(1);
                float wRL = this.getCornerSagWeight(2);
                float wRR = this.getCornerSagWeight(3);
                targetRoll = Mth.clamp((float)(targetRoll + (wFL + wRL - (wFR + wRR)) * 2.1f), (float)-6.5f, (float)6.5f);
                targetPitch = Mth.clamp((float)(targetPitch + (wFL + wFR - (wRL + wRR)) * 1.6f), (float)-5.0f, (float)5.0f);
            }
            if (this.isBrakingActive() && Math.abs(this.currentSpeed) > 1.5f) {
                targetPitch += this.currentSpeed > 0.0f ? 1.6f : -1.4f;
                targetPitch = Mth.clamp((float)targetPitch, (float)-5.0f, (float)5.0f);
            }
            this.suspRollDeg += (targetRoll - this.suspRollDeg) * 0.24f;
            this.suspPitchDeg += (targetPitch - this.suspPitchDeg) * 0.24f;
        }
        if (!this.level().isClientSide()) {
            Level wFR;
            byte fill;
            boolean brakingNow;
            int mask;
            int windClosable;
            if (Math.abs(this.currentSpeed) > spec.autoCloseSpeedThreshold() && (windClosable = (mask = this.getPanelMask() & 0x3F) & 0x1F) != 0) {
                this.setPanelMask((byte)(mask & 0xFFFFFFE0));
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.65f, 1.18f);
            }
            PoweredVehicleEntity.AccelerationDirection accel = this.getAcceleration();
            boolean bl = brakingNow = this.currentSpeed > 0.8f && accel == PoweredVehicleEntity.AccelerationDirection.REVERSE || this.currentSpeed < -0.8f && accel == PoweredVehicleEntity.AccelerationDirection.FORWARD || Math.abs(this.currentSpeed) > 1.5f && deltaSpeed * Math.signum(this.currentSpeed) < -0.45f;
            if (brakingNow != this.isBrakingActive()) {
                this.setLightFlag(2, brakingNow);
            }
            if (this.tickCount % 10 == 0 && (fill = this.computeCargoFillLevel()) != (Byte)this.entityData.get(CARGO_FILL_LEVEL)) {
                this.entityData.set(CARGO_FILL_LEVEL, fill);
            }
            if (this.getHealth() < this.getMaxHealth() * 0.45f && this.tickCount % 7 == 0 && (wFR = this.level()) instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)wFR;
                Vec3 engineWorld = spec.engineAreaLocalOffset().yRot(-this.getModifiedRotationYaw() * ((float)Math.PI / 180)).add(this.position());
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.CLOUD, engineWorld.x, engineWorld.y, engineWorld.z, 2, 0.14, 0.06, 0.14, 0.015);
                if (this.getHealth() < this.getMaxHealth() * 0.25f) {
                    serverLevel.sendParticles((ParticleOptions)ParticleTypes.CAMPFIRE_COSY_SMOKE, engineWorld.x, engineWorld.y + 0.05, engineWorld.z, 1, 0.08, 0.04, 0.08, 0.01);
                }
            }
        }
    }

    protected byte computeCargoFillLevel() {
        if (this.trunkInventory == null) {
            return 0;
        }
        int occupied = 0;
        for (int i = 0; i < this.trunkInventory.getContainerSize(); ++i) {
            if (this.trunkInventory.getItem(i).isEmpty()) continue;
            ++occupied;
        }
        if (occupied <= 0) {
            return 0;
        }
        if (occupied <= 3) {
            return 1;
        }
        if (occupied <= 10) {
            return 2;
        }
        if (occupied <= 20) {
            return 3;
        }
        return 4;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        ArticulatedVehicleSpec spec;
        ArticulatedVehicleSpec.DoorSpec door;
        int dismountSeat = passenger != null ? this.getSeatTracker().getSeatIndex(passenger.getUUID()) : -1;
        super.removePassenger(passenger);
        if (!this.level().isClientSide() && this.isAlive() && !this.isRemoved() && dismountSeat >= 0 && (door = (spec = this.getArticulatedSpec()).doorForSeat(dismountSeat)) != null && !this.isDoorOpen(door.doorIndex())) {
            this.setDoorOpen(door.doorIndex(), true);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 0.65f, 1.15f);
            if (passenger instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)passenger;
                S2C_VehiclePanelGesturePacket.broadcast(serverPlayer, this, VehiclePanelGestureType.DOOR_SWING, true, true, false, VehiclePanelGestureType.resolveArticulatedDoorTarget(spec, door, true, false));
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.hasPassenger((Entity)player) || player.getVehicle() == this) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof SprayCanItem || stack.getItem() == ModItems.KEY1.get() || this.getVehicle() instanceof EntityJack && stack.getItem() == ModItems.HAMMER.get()) {
            return super.interact(player, hand);
        }
        if (this.isAdminLocked() || player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
            return InteractionResult.PASS;
        }
        if (CementCarryManager.hasCementBag((Player)player)) {
            if (!this.level().isClientSide()) {
                player.displayClientMessage((Component)Component.literal((String)"[Santier] Nu poti accesa vehicule cat timp cari sacul de ciment!"), true);
            }
            return InteractionResult.FAIL;
        }
        ArticulatedVehicleSpec spec = this.getArticulatedSpec();
        if (stack.getItem() == ModItems.WRENCH.get() || stack.getItem() instanceof WheelItem || stack.getItem() instanceof EngineItem || stack.getItem() instanceof SteeringWheelItem || stack.getItem() instanceof HornItem) {
            if (!this.level().isClientSide() && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                if (hand == InteractionHand.MAIN_HAND) {
                    serverPlayer.displayClientMessage((Component)Component.literal((String)(spec.chatPrefix() + " Foloseste cheia (Wrench) direct pe roata, motor (sub capota), volan, claxon sau portbagaj.")).withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        if (!this.level().isClientSide() && hand == InteractionHand.MAIN_HAND) {
            ArticulatedVehicleSpec.DoorSpec door;
            int closestSeat = this.getSeatTracker().getClosestAvailableSeatToPlayer(player);
            ArticulatedVehicleSpec.DoorSpec doorSpec = door = closestSeat >= 0 ? spec.doorForSeat(closestSeat) : null;
            if (door != null) {
                String msg;
                String string = msg = this.isDoorOpen(door.doorIndex()) ? spec.chatPrefix() + " Apasa fizic pe scaun pentru a te urca in masina!" : spec.chatPrefix() + " Deschide mai intai portiera si apoi apasa pe scaun!";
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    serverPlayer.displayClientMessage((Component)Component.literal((String)msg).withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("ArticulatedPanelMask", 1)) {
            this.setPanelMask(compound.getByte("ArticulatedPanelMask"));
        }
        if (compound.contains("ArticulatedWindowMask", 1)) {
            this.setWindowMask(compound.getByte("ArticulatedWindowMask"));
        }
        if (compound.contains("ArticulatedLightFlags", 1)) {
            this.setLightFlags((byte)(compound.getByte("ArticulatedLightFlags") & 0x3B));
        }
        super.readAdditionalSaveData(compound);
        this.refreshCargoFillLevel();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putByte("ArticulatedPanelMask", this.getPanelMask());
        compound.putByte("ArticulatedWindowMask", this.getWindowMask());
        compound.putByte("ArticulatedLightFlags", (byte)(this.getLightFlags() & 0x3B));
        super.addAdditionalSaveData(compound);
    }

    @Override
    public void syncTrunkToGarage() {
        super.syncTrunkToGarage();
        if (!this.level().isClientSide()) {
            this.refreshCargoFillLevel();
        }
    }

    public boolean isOwnerOrTrusted(ServerPlayer player) {
        UUID ownerUuid;
        if (player.hasPermissions(2)) {
            return true;
        }
        String factionName = this.getPersistentData().getString("FactionOwner");
        if (!factionName.isEmpty()) {
            return GarageManager.hasFactionAccess((ServerPlayer)player, (String)factionName);
        }
        UUID uUID = ownerUuid = this.getPersistentData().hasUUID("GarageOwner") ? this.getPersistentData().getUUID("GarageOwner") : this.getOwner();
        if (ownerUuid == null) {
            return true;
        }
        if (player.getUUID().equals(ownerUuid)) {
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

    public boolean hasTrunkLockAccess(ServerPlayer player) {
        UUID garageOwner;
        boolean isLocked;
        boolean bl = isLocked = !this.getPersistentData().contains("IsTrunkLocked") || this.getPersistentData().getBoolean("IsTrunkLocked");
        if (!isLocked) {
            return true;
        }
        if (player.hasPermissions(2)) {
            return true;
        }
        UUID uUID = garageOwner = this.getPersistentData().hasUUID("GarageOwner") ? this.getPersistentData().getUUID("GarageOwner") : this.getOwner();
        if (garageOwner != null && player.getUUID().equals(garageOwner)) {
            return true;
        }
        if (this.getPersistentData().contains("TrustedTrunkPlayers", 9)) {
            ListTag list = this.getPersistentData().getList("TrustedTrunkPlayers", 8);
            for (int i = 0; i < list.size(); ++i) {
                if (!list.getString(i).equalsIgnoreCase(player.getUUID().toString())) continue;
                return true;
            }
        }
        return false;
    }

    @Override
    public int wheelCount() {
        return this.getArticulatedSpec().wheelBoxes().size();
    }

    @Override
    public AABB wheelBounds(int i) {
        List<AABB> boxes = this.getArticulatedSpec().wheelBoxes();
        return i >= 0 && i < boxes.size() ? boxes.get(i) : super.wheelBounds(i);
    }

    @Override
    public Vec3 localHub(int i) {
        List<Vec3> centers = this.getArticulatedSpec().wheelCenters();
        return i >= 0 && i < centers.size() ? centers.get(i) : super.localHub(i);
    }

    protected float getCornerSagWeight(int wheelIndex) {
        if (this.getVehicle() instanceof EntityJack) {
            return 0.0f;
        }
        if (!this.hasWheel(wheelIndex)) {
            return 1.15f;
        }
        return switch (this.getWheelDamageState(wheelIndex)) {
            case 1 -> 0.55f;
            case 2 -> 1.0f;
            default -> 0.0f;
        };
    }

    @Override
    public void onUpdateVehicle() {
        LivingEntity livingEntity;
        super.onUpdateVehicle();
        if (!this.level().isClientSide() && this.tickCount % 45 == 0 && (livingEntity = this.getControllingPassenger()) instanceof ServerPlayer) {
            ServerPlayer driver = (ServerPlayer)livingEntity;
            if (this.getAcceleration() == PoweredVehicleEntity.AccelerationDirection.FORWARD || this.getAcceleration() == PoweredVehicleEntity.AccelerationDirection.REVERSE) {
                if (!this.hasAllWheelsInstalled()) {
                    driver.displayClientMessage((Component)Component.literal((String)(this.getArticulatedSpec().chatPrefix() + " Lipsesc roti! Monteaza toate cele 4 roti pentru a pleca de pe loc.")).withStyle(ChatFormatting.RED), true);
                } else if (!this.hasEngine()) {
                    driver.displayClientMessage((Component)Component.literal((String)this.getMissingEngineReminder()).withStyle(ChatFormatting.RED), true);
                }
            }
        }
    }
}
