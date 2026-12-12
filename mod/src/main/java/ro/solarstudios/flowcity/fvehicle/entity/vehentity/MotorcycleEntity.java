package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.item.MotorcycleStandSetItem;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_MotorcycleMountAnimPacket;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_MotorcycleStandAnimPacket;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.fvehicle.compat.CementCarryManager;

public abstract class MotorcycleEntity
extends LandVehicleEntity {
    public static final int STAND_ANIM_DURATION_TICKS = 76;
    public static final int MOUNT_ANIM_DURATION_TICKS = 28;
    public static final int KICKSTAND_ANIM_TICKS = 15;
    public static final int DRIVER_SEQUENCE_TICKS = 43;
    public static final float KICKSTAND_LEAN_DEG = 8.5f;
    private static final float DISMOUNT_STOP_SPEED_THRESHOLD = 0.35f;
    private static final EntityDataAccessor<Boolean> ON_PADDOCK_STANDS = SynchedEntityData.defineId(MotorcycleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> KICKSTAND_DOWN = SynchedEntityData.defineId(MotorcycleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final String TAG_ON_PADDOCK_STANDS = "OnPaddockStands";
    private static final String TAG_STAND_ITEM_ESCROWED = "StandItemEscrowed";
    public float prevLeanAngle;
    public float leanAngle;
    private byte standAnimMode = 0;
    private int standAnimTick = 0;
    private int standAnimSideSign = 1;
    @Nullable
    private UUID standAnimActorUuid;
    private float standActorLastHealth = 0.0f;
    private boolean standItemEscrowed = false;
    private final Map<UUID, RiderTransitionState> riderTransitions = new HashMap<UUID, RiderTransitionState>();

    public MotorcycleEntity(EntityType<?> entityType, Level worldIn) {
        super(entityType, worldIn);
        HandlingProfile profile = this.getHandlingProfile();
        if (profile != null) {
            this.setTurnSensitivity(profile.turnSensitivity());
            this.setMaxTurnAngle(profile.maxTurnAngle());
        }
    }

    @Nullable
    protected HandlingProfile getHandlingProfile() {
        return null;
    }

    @Override
    protected float computeSteeringScale(float speed) {
        HandlingProfile profile = this.getHandlingProfile();
        return profile != null ? profile.computeSteeringScale(speed) : super.computeSteeringScale(speed);
    }

    @Override
    public float getTurnReturnDecay() {
        HandlingProfile profile = this.getHandlingProfile();
        return profile != null ? profile.turnReturnDecay() : super.getTurnReturnDecay();
    }

    @Override
    public float getCounterSteerMultiplier() {
        HandlingProfile profile = this.getHandlingProfile();
        return profile != null ? profile.counterSteerMultiplier() : super.getCounterSteerMultiplier();
    }

    @Override
    public float getTurnSpeedScaleFloor() {
        HandlingProfile profile = this.getHandlingProfile();
        return profile != null ? profile.highSpeedInputFloor() : super.getTurnSpeedScaleFloor();
    }

    @Override
    public float getTurnInputSpeedScale(float speed) {
        HandlingProfile profile = this.getHandlingProfile();
        return profile != null ? profile.computeTurnInputScale(speed) : super.getTurnInputSpeedScale(speed);
    }

    public float getMaxVisualLeanDegrees() {
        HandlingProfile profile = this.getHandlingProfile();
        return profile != null ? profile.maxVisualLeanDegrees() : 20.0f;
    }

    public boolean supportsPaddockStands() {
        return false;
    }

    public boolean supportsMountDismountAnimation() {
        return false;
    }

    public boolean isRiderMountAnimating(@Nullable UUID uuid) {
        return uuid != null && this.riderTransitions.containsKey(uuid);
    }

    public boolean isDriverMountAnimating() {
        RiderTransitionState state;
        RiderTransitionState state2;
        if (this.riderTransitions.isEmpty()) {
            return false;
        }
        LivingEntity driver = this.getControllingPassenger();
        if (driver != null && (state2 = this.riderTransitions.get(driver.getUUID())) != null && !state2.completingDismount) {
            return true;
        }
        Iterator<RiderTransitionState> iterator = this.riderTransitions.values().iterator();
        do {
            if (!iterator.hasNext()) {
                return false;
            }
            state = iterator.next();
        } while (state.seatIndex != 0 || state.completingDismount);
        return true;
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ON_PADDOCK_STANDS, false);
        this.entityData.define(KICKSTAND_DOWN, this.supportsMountDismountAnimation());
    }

    public boolean isKickstandDown() {
        return (Boolean)this.entityData.get(KICKSTAND_DOWN);
    }

    public void setKickstandDown(boolean down) {
        this.entityData.set(KICKSTAND_DOWN, down);
    }

    public boolean isOnPaddockStands() {
        return (Boolean)this.entityData.get(ON_PADDOCK_STANDS);
    }

    public void setOnPaddockStands(boolean onStands) {
        this.entityData.set(ON_PADDOCK_STANDS, onStands);
    }

    public boolean isPaddockStandAnimating() {
        return this.standAnimMode != 0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setOnPaddockStands(compound.getBoolean(TAG_ON_PADDOCK_STANDS));
        this.standItemEscrowed = compound.getBoolean(TAG_STAND_ITEM_ESCROWED);
        HandlingProfile profile = this.getHandlingProfile();
        if (profile != null) {
            if (this.getTurnSensitivity() < profile.turnSensitivity()) {
                this.setTurnSensitivity(profile.turnSensitivity());
            }
            if (this.getMaxTurnAngle() < profile.maxTurnAngle()) {
                this.setMaxTurnAngle(profile.maxTurnAngle());
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (this.isOnPaddockStands()) {
            compound.putBoolean(TAG_ON_PADDOCK_STANDS, true);
        }
        if (this.standItemEscrowed) {
            compound.putBoolean(TAG_STAND_ITEM_ESCROWED, true);
        }
    }

    @Override
    public void tick() {
        this.prevLeanAngle = this.leanAngle;
        super.tick();
        if (!this.level().isClientSide()) {
            this.tickPaddockStandSequence();
            this.tickMountDismountSequences();
            this.syncParkedKickstandState();
        }
        if (this.isOnPaddockStands() || this.isPaddockStandAnimating()) {
            this.lockMotorcycleForStands();
            this.leanAngle = 0.0f;
        } else {
            this.leanAngle = this.turnAngle / (float)this.getMaxTurnAngle();
        }
    }

    private void lockMotorcycleForStands() {
        this.currentSpeed = 0.0f;
        this.prevCurrentSpeed = 0.0f;
        this.turnAngle = 0.0f;
        this.prevTurnAngle = 0.0f;
        this.wheelAngle = 0.0f;
        this.prevWheelAngle = 0.0f;
        this.vehicleMotionX = 0.0f;
        this.vehicleMotionZ = 0.0f;
    }

    @Override
    public void updateWheels() {
        if (!this.isOnPaddockStands() && !this.isPaddockStandAnimating()) {
            super.updateWheels();
            return;
        }
    }

    @Override
    public void updateTurning() {
        if (!this.isOnPaddockStands() && !this.isPaddockStandAnimating()) {
            super.updateTurning();
            return;
        }
        this.turnAngle = 0.0f;
        this.wheelAngle = 0.0f;
    }

    @Override
    public void updateVehicleMotion() {
        if (!this.isOnPaddockStands() && !this.isPaddockStandAnimating()) {
            super.updateVehicleMotion();
            return;
        }
        this.vehicleMotionX = 0.0f;
        this.vehicleMotionZ = 0.0f;
        this.currentSpeed = 0.0f;
        if (!this.launching) {
            this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y) - 0.08, 0.0);
        }
    }

    @Override
    public boolean isEnginePowered() {
        if (!this.isOnPaddockStands() && !this.isPaddockStandAnimating()) {
            return super.isEnginePowered();
        }
        return false;
    }

    @Override
    protected boolean canRide(Entity entityIn) {
        if (!this.isOnPaddockStands() && !this.isPaddockStandAnimating()) {
            return super.canRide(entityIn);
        }
        if (entityIn instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)entityIn;
            sp.displayClientMessage((Component)Component.literal((String)"Motocicleta este pe standere! Foloseste Shift + Click dreapta cu mana goala pentru a o da jos.").withStyle(ChatFormatting.YELLOW), true);
        }
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (!this.isOnPaddockStands() && !this.isPaddockStandAnimating()) {
            return super.canAddPassenger(passenger);
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        int seatIndex;
        ServerPlayer sp;
        if (this.supportsPaddockStands() && !this.isAdminLocked() && !(this.getVehicle() instanceof EntityJack) && player != null && !MotorcycleEntity.isPlayerIncapacitated(player)) {
            ItemStack held = player.getItemInHand(hand);
            if (!player.isCrouching() && held.getItem() instanceof MotorcycleStandSetItem) {
                if (!this.level().isClientSide() && player instanceof ServerPlayer) {
                    ServerPlayer sp2 = (ServerPlayer)player;
                    this.tryStartInstallPaddockStands(sp2, hand);
                }
                return InteractionResult.SUCCESS;
            }
            if (hand == InteractionHand.MAIN_HAND && player.isCrouching() && player.getMainHandItem().isEmpty() && this.isOnPaddockStands()) {
                if (!this.level().isClientSide() && player instanceof ServerPlayer) {
                    ServerPlayer sp3 = (ServerPlayer)player;
                    this.tryStartRemovePaddockStands(sp3);
                }
                return InteractionResult.SUCCESS;
            }
            if (this.isPaddockStandAnimating()) {
                return InteractionResult.CONSUME;
            }
        }
        int preMountSideSign = player != null ? this.chooseSideSign(player) : 1;
        Vec3 preMountPos = player != null ? player.position() : this.position();
        boolean wasPassenger = player != null && player.getVehicle() == this;
        InteractionResult result = super.interact(player, hand);
        if (result == InteractionResult.SUCCESS && !wasPassenger && !this.level().isClientSide() && this.supportsMountDismountAnimation() && player instanceof ServerPlayer && (sp = (ServerPlayer)player).getVehicle() == this && (seatIndex = this.getSeatTracker().getSeatIndex(sp.getUUID())) >= 0) {
            this.beginMountAnimation(sp, seatIndex, preMountSideSign, preMountPos);
        }
        return result;
    }

    private static boolean isPlayerIncapacitated(Player player) {
        CompoundTag flags = player.getPersistentData();
        return flags.getBoolean("eutility.is_downed") || flags.getBoolean("eutility.is_handcuffed") || flags.getBoolean("eutility.handcuffed") || CementCarryManager.hasCementBag((Player)player);
    }

    private boolean canManipulateStands(ServerPlayer player) {
        if (!this.supportsPaddockStands() || this.isRemoved() || !this.isAlive() || this.isAdminLocked() || this.getVehicle() instanceof EntityJack || GarageManager.isVehiclePendingDespawn((Entity)this) || this.getPersistentData().getBoolean("IsTestDrive")) {
            return false;
        }
        if (player.isSpectator() || !player.isAlive() || player.isPassenger() || MotorcycleEntity.isPlayerIncapacitated((Player)player)) {
            return false;
        }
        if (!this.hasVehicleLockAccess(player)) {
            player.displayClientMessage((Component)Component.literal((String)"Nu ai permisiune sa modifici standerele acestei motociclete.").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!this.getPassengers().isEmpty()) {
            player.displayClientMessage((Component)Component.literal((String)"Motocicleta trebuie sa fie goala pentru a folosi standerele.").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!(Math.abs(this.currentSpeed) > 0.2f) && !(this.getDeltaMovement().horizontalDistanceSqr() > 0.004)) {
            return true;
        }
        player.displayClientMessage((Component)Component.literal((String)"Opreste complet motocicleta inainte de a folosi standerele.").withStyle(ChatFormatting.YELLOW), true);
        return false;
    }

    private void tryStartInstallPaddockStands(ServerPlayer player, InteractionHand hand) {
        if (this.isOnPaddockStands() || this.isPaddockStandAnimating()) {
            return;
        }
        if (!this.canManipulateStands(player)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof MotorcycleStandSetItem)) {
            return;
        }
        if (!player.isCreative()) {
            stack.shrink(1);
            this.standItemEscrowed = true;
        } else {
            this.standItemEscrowed = false;
        }
        this.beginStandAnimation(player, (byte)1);
    }

    private void tryStartRemovePaddockStands(ServerPlayer player) {
        if (!this.isOnPaddockStands() || this.isPaddockStandAnimating()) {
            return;
        }
        if (!this.canManipulateStands(player)) {
            return;
        }
        this.beginStandAnimation(player, (byte)2);
    }

    private void beginStandAnimation(ServerPlayer player, byte mode) {
        this.standAnimMode = mode;
        this.standAnimTick = 0;
        this.standAnimSideSign = this.chooseSideSign((Player)player);
        this.standAnimActorUuid = player.getUUID();
        this.standActorLastHealth = player.getHealth();
        this.lockMotorcycleForStands();
        S2C_MotorcycleStandAnimPacket.broadcast(player, this, mode, this.standAnimSideSign, 76);
    }

    private int chooseSideSign(Player player) {
        double yawRad = Math.toRadians(this.getYRot());
        Vec3 leftDir = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad));
        Vec3 toPlayer = player.position().subtract(this.position());
        double sideProj = toPlayer.x * leftDir.x + toPlayer.z * leftDir.z;
        return sideProj >= 0.0 ? 1 : -1;
    }

    private void tickPaddockStandSequence() {
        ServerPlayer actor;
        if (this.standAnimMode == 0 && this.standItemEscrowed) {
            this.standItemEscrowed = false;
            InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY() + 0.3, this.getZ(), new ItemStack((ItemLike)ModItems.MOTORCYCLE_STAND_SET.get()));
        }
        if (this.standAnimMode == 0) {
            return;
        }
        Level level = this.level();
        if (!(level instanceof ServerLevel)) {
            this.abortPaddockStandSequence(null);
            return;
        }
        ServerLevel serverLevel = (ServerLevel)level;
        ServerPlayer serverPlayer = actor = this.standAnimActorUuid != null ? serverLevel.getServer().getPlayerList().getPlayer(this.standAnimActorUuid) : null;
        if (actor == null || actor.level() != this.level() || !actor.isAlive() || actor.isSpectator() || actor.isPassenger() || MotorcycleEntity.isPlayerIncapacitated((Player)actor) || actor.getHealth() < this.standActorLastHealth - 0.01f || actor.distanceToSqr((Entity)this) > 42.25 || !this.getPassengers().isEmpty() || this.getVehicle() instanceof EntityJack) {
            this.abortPaddockStandSequence(actor);
            return;
        }
        this.standActorLastHealth = actor.getHealth();
        ++this.standAnimTick;
        this.playStandKeyframeSound(this.standAnimMode, this.standAnimTick);
        if (this.standAnimTick >= 76) {
            if (this.standAnimMode == 1) {
                this.setOnPaddockStands(true);
                this.standItemEscrowed = false;
            } else if (this.standAnimMode == 2) {
                this.setOnPaddockStands(false);
                if (!actor.isCreative()) {
                    this.returnStandItemToPlayer(actor);
                }
            }
            this.standAnimMode = 0;
            this.standAnimTick = 0;
            this.standAnimActorUuid = null;
            S2C_MotorcycleStandAnimPacket.broadcast(actor, this, (byte)0, this.standAnimSideSign, 0);
        }
    }

    private void playStandKeyframeSound(byte mode, int tick) {
        if (mode == 1) {
            if (tick == 10 || tick == 48) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.7f, 1.15f);
            } else if (tick == 26 || tick == 66) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.BLOCK_JACK_HEAD_UP.get(), SoundSource.BLOCKS, 0.75f, 1.15f);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25f, 1.45f);
            }
        } else if (mode == 2) {
            if (tick == 12 || tick == 48) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.BLOCK_JACK_HEAD_DOWN.get(), SoundSource.BLOCKS, 0.75f, 1.15f);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.65f, 1.0f);
            } else if (tick == 68) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_PICK_UP.get(), SoundSource.PLAYERS, 0.65f, 1.15f);
            }
        }
    }

    private void abortPaddockStandSequence(@Nullable ServerPlayer actor) {
        if (this.standItemEscrowed) {
            this.standItemEscrowed = false;
            if (actor != null && actor.level() == this.level() && actor.isAlive()) {
                this.returnStandItemToPlayer(actor);
            } else {
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY() + 0.3, this.getZ(), new ItemStack((ItemLike)ModItems.MOTORCYCLE_STAND_SET.get()));
            }
        }
        this.standAnimMode = 0;
        this.standAnimTick = 0;
        this.standAnimActorUuid = null;
        S2C_MotorcycleStandAnimPacket.broadcast(actor, this, (byte)0, this.standAnimSideSign, 0);
    }

    private void returnStandItemToPlayer(ServerPlayer player) {
        ItemStack returned = new ItemStack((ItemLike)ModItems.MOTORCYCLE_STAND_SET.get());
        if (!player.getInventory().add(returned)) {
            player.drop(returned, false);
        } else {
            player.containerMenu.broadcastChanges();
        }
    }

    @Override
    protected void onVehicleDestroyed(LivingEntity entity) {
        Player p;
        boolean isCreativeMode;
        super.onVehicleDestroyed(entity);
        boolean bl = isCreativeMode = entity instanceof Player && (p = (Player)entity).isCreative();
        if (!this.level().isClientSide() && !isCreativeMode && this.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS) && (this.isOnPaddockStands() || this.standItemEscrowed)) {
            InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY() + 0.25, this.getZ(), new ItemStack((ItemLike)ModItems.MOTORCYCLE_STAND_SET.get()));
        }
        this.setOnPaddockStands(false);
        this.standItemEscrowed = false;
        this.standAnimMode = 0;
        this.clearAllMountDismountTransitions();
    }

    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide() && reason != Entity.RemovalReason.UNLOADED_TO_CHUNK && reason != Entity.RemovalReason.UNLOADED_WITH_PLAYER && this.standItemEscrowed) {
            this.standItemEscrowed = false;
            InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY() + 0.25, this.getZ(), new ItemStack((ItemLike)ModItems.MOTORCYCLE_STAND_SET.get()));
        }
        this.clearAllMountDismountTransitions();
        super.remove(reason);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        RiderTransitionState removed;
        if (!this.level().isClientSide() && passenger != null && (removed = this.riderTransitions.remove(passenger.getUUID())) != null && !removed.completingDismount && passenger instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)passenger;
            S2C_MotorcycleMountAnimPacket.broadcast(sp, this, (byte)0, removed.seatIndex, removed.sideSign, 0, removed.targetLocalLeft, removed.targetLocalUp, removed.targetLocalFwd);
        }
        super.removePassenger(passenger);
    }

    @Override
    public void setAcceleration(PoweredVehicleEntity.AccelerationDirection direction) {
        if (!this.level().isClientSide() && this.supportsMountDismountAnimation() && this.isDriverMountAnimating()) {
            super.setAcceleration(PoweredVehicleEntity.AccelerationDirection.NONE);
            return;
        }
        super.setAcceleration(direction);
    }

    @Override
    public void setTurnDirection(PoweredVehicleEntity.TurnDirection turnDirection) {
        if (!this.level().isClientSide() && this.supportsMountDismountAnimation() && this.isDriverMountAnimating()) {
            super.setTurnDirection(PoweredVehicleEntity.TurnDirection.FORWARD);
            return;
        }
        super.setTurnDirection(turnDirection);
    }

    @Override
    public void setTargetTurnAngle(float targetTurnAngle) {
        if (!this.level().isClientSide() && this.supportsMountDismountAnimation() && this.isDriverMountAnimating()) {
            super.setTargetTurnAngle(0.0f);
            return;
        }
        super.setTargetTurnAngle(targetTurnAngle);
    }

    @Override
    public void setPower(float power) {
        if (!this.level().isClientSide() && this.supportsMountDismountAnimation() && this.isDriverMountAnimating()) {
            super.setPower(0.0f);
            return;
        }
        super.setPower(power);
    }

    @Override
    public void setDrifting(boolean drifting) {
        if (!this.level().isClientSide() && this.supportsMountDismountAnimation() && this.isDriverMountAnimating()) {
            super.setDrifting(false);
            return;
        }
        super.setDrifting(drifting);
    }

    public boolean handleServerDismountAttempt(ServerPlayer player) {
        boolean forced;
        if (!this.supportsMountDismountAnimation() || player == null) {
            return true;
        }
        RiderTransitionState existing = this.riderTransitions.get(player.getUUID());
        if (existing != null && existing.completingDismount) {
            return true;
        }
        boolean bl = forced = !this.isAlive() || this.isRemoved() || !player.isAlive() || player.isRemoved() || player.isSpectator() || player.hasDisconnected() || MotorcycleEntity.isPlayerIncapacitated((Player)player) || GarageManager.isVehiclePendingDespawn((Entity)this) || this.getVehicle() instanceof EntityJack;
        if (forced) {
            if (existing != null) {
                this.riderTransitions.remove(player.getUUID());
                S2C_MotorcycleMountAnimPacket.broadcast(player, this, (byte)0, existing.seatIndex, existing.sideSign, 0, existing.targetLocalLeft, existing.targetLocalUp, existing.targetLocalFwd);
            }
            return true;
        }
        if (existing != null) {
            return false;
        }
        this.beginDismountAnimation(player);
        return false;
    }

    public void abortMountDismountForLogout(ServerPlayer player) {
        if (player == null) {
            return;
        }
        RiderTransitionState state = this.riderTransitions.remove(player.getUUID());
        if (state != null && !this.level().isClientSide()) {
            S2C_MotorcycleMountAnimPacket.broadcast(player, this, (byte)0, state.seatIndex, state.sideSign, 0, state.targetLocalLeft, state.targetLocalUp, state.targetLocalFwd);
        }
    }

    private float[] worldToBikeLocal(Vec3 worldPos) {
        double yawRad = Math.toRadians(this.getModifiedRotationYaw());
        double sinY = Math.sin(yawRad);
        double cosY = Math.cos(yawRad);
        Vec3 forward = new Vec3(-sinY, 0.0, cosY);
        Vec3 left = new Vec3(cosY, 0.0, sinY);
        Vec3 rel = worldPos.subtract(this.position());
        float localLeft = (float)(rel.x * left.x + rel.z * left.z);
        float localUp = (float)rel.y;
        float localFwd = (float)(rel.x * forward.x + rel.z * forward.z);
        return new float[]{localLeft, localUp, localFwd};
    }

    private void beginMountAnimation(ServerPlayer player, int seatIndex, int sideSign, Vec3 preMountPos) {
        int duration;
        int clampedSeat = Math.max(0, Math.min(1, seatIndex));
        int normalizedSide = sideSign < 0 ? -1 : 1;
        float[] localStart = this.worldToBikeLocal(preMountPos);
        int n = duration = clampedSeat == 0 ? 43 : 28;
        if (clampedSeat == 0) {
            this.setKickstandDown(true);
            this.resetDriverInputsForTransition();
        }
        this.riderTransitions.put(player.getUUID(), new RiderTransitionState((byte)1, clampedSeat, normalizedSide, localStart[0], localStart[1], localStart[2]));
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.28f, 1.05f);
        S2C_MotorcycleMountAnimPacket.broadcast(player, this, (byte)1, clampedSeat, normalizedSide, duration, localStart[0], localStart[1], localStart[2]);
    }

    private void beginDismountAnimation(ServerPlayer player) {
        int seatIndex = Math.max(0, Math.min(1, this.getSeatTracker().getSeatIndex(player.getUUID())));
        if (seatIndex == 0 && Math.abs(this.currentSpeed) > 0.35f) {
            this.resetDriverInputsForTransition();
            this.riderTransitions.put(player.getUUID(), new RiderTransitionState((byte)4, 0, 1, 0.0f, 0.0f, 0.0f));
            S2C_MotorcycleMountAnimPacket.broadcast(player, this, (byte)4, 0, 1, 0, 0.0f, 0.0f, 0.0f);
            return;
        }
        this.startDismountSequenceNow(player, seatIndex, null);
    }

    private void startDismountSequenceNow(ServerPlayer player, int seatIndex, @Nullable RiderTransitionState reuseState) {
        int duration;
        float[] fArray;
        Vec3 dismountLoc = this.resolveDismountLocationSafely(player);
        if (dismountLoc != null) {
            fArray = this.worldToBikeLocal(dismountLoc);
        } else {
            float[] fArray2 = new float[3];
            fArray2[0] = 1.15f;
            fArray2[1] = 0.0f;
            fArray = fArray2;
            fArray2[2] = 0.0f;
        }
        float[] localEnd = fArray;
        int sideSign = Math.abs(localEnd[0]) > 0.1f ? (localEnd[0] >= 0.0f ? 1 : -1) : 1;
        int n = duration = seatIndex == 0 ? 43 : 28;
        if (reuseState != null) {
            reuseState.mode = (byte)2;
            reuseState.seatIndex = seatIndex;
            reuseState.sideSign = sideSign;
            reuseState.targetLocalLeft = localEnd[0];
            reuseState.targetLocalUp = localEnd[1];
            reuseState.targetLocalFwd = localEnd[2];
            reuseState.tick = 0;
        } else {
            this.riderTransitions.put(player.getUUID(), new RiderTransitionState((byte)2, seatIndex, sideSign, localEnd[0], localEnd[1], localEnd[2]));
        }
        if (seatIndex == 0) {
            this.resetDriverInputsForTransition();
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.26f, 0.95f);
        S2C_MotorcycleMountAnimPacket.broadcast(player, this, (byte)2, seatIndex, sideSign, duration, localEnd[0], localEnd[1], localEnd[2]);
    }

    @Nullable
    private Vec3 resolveDismountLocationSafely(ServerPlayer player) {
        Pose prevPose = player.getPose();
        Vec3 dismountLoc = this.getDismountLocationForPassenger((LivingEntity)player);
        if (player.getPose() != prevPose) {
            player.setPose(prevPose);
        }
        return dismountLoc;
    }

    private void resetDriverInputsForTransition() {
        super.setAcceleration(PoweredVehicleEntity.AccelerationDirection.NONE);
        super.setTurnDirection(PoweredVehicleEntity.TurnDirection.FORWARD);
        super.setTargetTurnAngle(0.0f);
        super.setPower(0.0f);
        super.setDrifting(false);
    }

    private void tickMountDismountSequences() {
        if (this.riderTransitions.isEmpty()) {
            return;
        }
        Object object = this.level();
        if (!(object instanceof ServerLevel)) {
            this.riderTransitions.clear();
            return;
        }
        ServerLevel serverLevel = (ServerLevel)object;
        Iterator<?> riderIt = List.copyOf(this.riderTransitions.entrySet()).iterator();
        while (riderIt.hasNext()) {
            Map.Entry entry = (Map.Entry)riderIt.next();
            UUID uuid = (UUID)entry.getKey();
            RiderTransitionState state = (RiderTransitionState)entry.getValue();
            if (!this.riderTransitions.containsKey(uuid)) continue;
            ServerPlayer actor = serverLevel.getServer().getPlayerList().getPlayer(uuid);
            if (actor == null || actor.getVehicle() != this || !this.hasPassenger((Entity)actor)) {
                this.riderTransitions.remove(uuid);
                if (actor == null) continue;
                S2C_MotorcycleMountAnimPacket.broadcast(actor, this, (byte)0, state.seatIndex, state.sideSign, 0, state.targetLocalLeft, state.targetLocalUp, state.targetLocalFwd);
                continue;
            }
            if (!actor.isAlive() || actor.isRemoved() || actor.isSpectator() || actor.hasDisconnected() || MotorcycleEntity.isPlayerIncapacitated((Player)actor) || GarageManager.isVehiclePendingDespawn((Entity)this) || this.getVehicle() instanceof EntityJack) {
                if (state.mode == 2) {
                    state.completingDismount = true;
                    S2C_MotorcycleMountAnimPacket.broadcast(actor, this, (byte)0, state.seatIndex, state.sideSign, 0, state.targetLocalLeft, state.targetLocalUp, state.targetLocalFwd);
                    actor.stopRiding();
                } else {
                    S2C_MotorcycleMountAnimPacket.broadcast(actor, this, (byte)0, state.seatIndex, state.sideSign, 0, state.targetLocalLeft, state.targetLocalUp, state.targetLocalFwd);
                }
                this.riderTransitions.remove(uuid);
                continue;
            }
            int currentSeat = this.getSeatTracker().getSeatIndex(uuid);
            if (currentSeat >= 0) {
                state.seatIndex = Math.min(1, currentSeat);
            }
            if (state.seatIndex == 0) {
                this.resetDriverInputsForTransition();
            }
            if (state.mode == 4) {
                this.currentSpeed *= 0.62f;
                if (!(Math.abs(this.currentSpeed) <= 0.35f)) continue;
                this.currentSpeed = 0.0f;
                this.vehicleMotionX = 0.0f;
                this.vehicleMotionZ = 0.0f;
                this.startDismountSequenceNow(actor, 0, state);
                continue;
            }
            if (state.mode == 2 && state.seatIndex == 0) {
                this.currentSpeed *= 0.5f;
                if (Math.abs(this.currentSpeed) < 0.05f) {
                    this.currentSpeed = 0.0f;
                }
            }
            int duration = state.seatIndex == 0 ? 43 : 28;
            ++state.tick;
            if (state.mode == 1) {
                if (state.tick == 18) {
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_THUD.get(), SoundSource.PLAYERS, 0.16f, 1.35f);
                }
                if (state.seatIndex == 0 && state.tick == 38) {
                    this.setKickstandDown(false);
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.36f, 1.45f);
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.16f, 1.55f);
                }
            } else if (state.mode == 2) {
                if (state.seatIndex == 0) {
                    if (state.tick == 8) {
                        this.setKickstandDown(true);
                        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.36f, 1.15f);
                        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.16f, 1.35f);
                    } else if (state.tick == 36) {
                        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.2f, 0.88f);
                        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_THUD.get(), SoundSource.PLAYERS, 0.14f, 1.45f);
                    }
                } else if (state.tick == 21) {
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.2f, 0.88f);
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_THUD.get(), SoundSource.PLAYERS, 0.14f, 1.45f);
                }
            }
            if (state.tick < duration) continue;
            if (state.mode == 1) {
                this.riderTransitions.remove(uuid);
                S2C_MotorcycleMountAnimPacket.broadcast(actor, this, (byte)3, state.seatIndex, state.sideSign, 0, state.targetLocalLeft, state.targetLocalUp, state.targetLocalFwd);
                continue;
            }
            state.completingDismount = true;
            S2C_MotorcycleMountAnimPacket.broadcast(actor, this, (byte)3, state.seatIndex, state.sideSign, 0, state.targetLocalLeft, state.targetLocalUp, state.targetLocalFwd);
            actor.stopRiding();
            this.riderTransitions.remove(uuid);
        }
        return;
    }

    private void syncParkedKickstandState() {
        boolean desiredDown;
        if (!this.supportsMountDismountAnimation()) {
            return;
        }
        if (this.isOnPaddockStands() || this.isPaddockStandAnimating()) {
            if (this.isKickstandDown()) {
                this.setKickstandDown(false);
            }
            return;
        }
        if (this.isDriverMountAnimating()) {
            return;
        }
        boolean bl = desiredDown = this.getControllingPassenger() == null;
        if (this.isKickstandDown() != desiredDown) {
            this.setKickstandDown(desiredDown);
        }
    }

    private void clearAllMountDismountTransitions() {
        if (this.riderTransitions.isEmpty()) {
            return;
        }
        Level level = this.level();
        if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            for (Map.Entry entry : List.copyOf(this.riderTransitions.entrySet())) {
                ServerPlayer actor = serverLevel.getServer().getPlayerList().getPlayer((UUID)entry.getKey());
                if (actor == null) continue;
                RiderTransitionState st = (RiderTransitionState)entry.getValue();
                S2C_MotorcycleMountAnimPacket.broadcast(actor, this, (byte)0, st.seatIndex, st.sideSign, 0, st.targetLocalLeft, st.targetLocalUp, st.targetLocalFwd);
            }
        }
        this.riderTransitions.clear();
    }

    public record HandlingProfile(int turnSensitivity, int maxTurnAngle, float turnReturnDecay, float counterSteerMultiplier, float highSpeedInputFloor, float lowSpeedDivisor, float highSpeedSlope, float minSteeringScale, float maxVisualLeanDegrees, float veryHighSpeedKnee, float veryHighSpeedSteeringSlope, float veryHighSpeedInputSlope, float veryHighSpeedInputFloor) {
        public HandlingProfile(int turnSensitivity, int maxTurnAngle, float turnReturnDecay, float counterSteerMultiplier, float highSpeedInputFloor, float lowSpeedDivisor, float highSpeedSlope, float minSteeringScale, float maxVisualLeanDegrees) {
            this(turnSensitivity, maxTurnAngle, turnReturnDecay, counterSteerMultiplier, highSpeedInputFloor, lowSpeedDivisor, highSpeedSlope, minSteeringScale, maxVisualLeanDegrees, Float.POSITIVE_INFINITY, 1.0f, 1.0f, highSpeedInputFloor);
        }

        public float computeSteeringScale(float speed) {
            float absSpeed = Math.abs(speed);
            if (absSpeed <= 39.6f) {
                return Math.max(this.minSteeringScale, 1.0f - absSpeed / this.lowSpeedDivisor);
            }
            float kneeScale = 1.0f - 39.6f / this.lowSpeedDivisor;
            float highSpeedScale = kneeScale / (1.0f + (absSpeed - 39.6f) / this.highSpeedSlope);
            if (absSpeed > this.veryHighSpeedKnee) {
                highSpeedScale /= 1.0f + (absSpeed - this.veryHighSpeedKnee) / this.veryHighSpeedSteeringSlope;
            }
            return Math.max(this.minSteeringScale, highSpeedScale);
        }

        public float computeTurnInputScale(float speed) {
            float absSpeed = Math.abs(speed);
            float baseScale = Math.max(this.highSpeedInputFloor, 1.0f - absSpeed / 72.0f);
            if (absSpeed <= this.veryHighSpeedKnee) {
                return baseScale;
            }
            float dampedScale = baseScale / (1.0f + (absSpeed - this.veryHighSpeedKnee) / this.veryHighSpeedInputSlope);
            return Math.max(this.veryHighSpeedInputFloor, dampedScale);
        }
    }

    private static final class RiderTransitionState {
        byte mode;
        int seatIndex;
        int sideSign;
        float targetLocalLeft;
        float targetLocalUp;
        float targetLocalFwd;
        int tick;
        boolean completingDismount;

        RiderTransitionState(byte mode, int seatIndex, int sideSign, float targetLocalLeft, float targetLocalUp, float targetLocalFwd) {
            this.mode = mode;
            this.seatIndex = seatIndex;
            this.sideSign = sideSign;
            this.targetLocalLeft = targetLocalLeft;
            this.targetLocalUp = targetLocalUp;
            this.targetLocalFwd = targetLocalFwd;
        }
    }
}
