package ro.solarstudios.flowcity.fvehicle.entity;

import ro.solarstudios.flowcity.fvehicle.client.audio.TireRepairKitClientHelper;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.item.TireRepairKitItem;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkHooks;

public class TireRepairKitEntity
extends Entity {
    public static final int MAX_USES = 4;
    public static final int STATE_IDLE = 0;
    public static final int STATE_CARRYING_PLUG = 1;
    public static final int STATE_INFLATING = 2;
    public static final int STATE_CLOSING = 3;
    public static final int STATE_SETUP = 4;
    public static final int STATE_PICKUP = 5;
    public static final int SETUP_DURATION_TICKS = 64;
    public static final int SETUP_OPEN_LID_TICK = 14;
    public static final int SETUP_GRAB_PLUG_TICK = 30;
    public static final int PICKUP_DURATION_TICKS = 26;
    public static final int INFLATE_DURATION_TICKS = 180;
    public static final int CLOSING_DURATION_TICKS = 14;
    public static final float MAX_HOSE_DISTANCE = 6.0f;
    private static final double MAX_CARRIER_DIST_SQ = 36.0;
    private static final double MAX_VEHICLE_MOVE_SQ = 0.25;
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> REMAINING_USES = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CARRIER_ENTITY_ID = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_VEHICLE_ID = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_WHEEL_INDEX = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INFLATE_TICKS = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_TICKS = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LID_OPEN = SynchedEntityData.defineId(TireRepairKitEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private Vec3 anchorVehiclePos = Vec3.ZERO;
    private boolean consumedStackItem = true;
    private int closingTicks = 0;
    private float lidProgress = 0.0f;
    private float prevLidProgress = 0.0f;
    private int lastClientTrackedState = -1;
    private float prevClientActionTicks = 0.0f;
    private float clientActionTicks = 0.0f;
    private float prevClientInflateTicks = 0.0f;
    private float clientInflateTicks = 0.0f;

    public TireRepairKitEntity(EntityType<? extends TireRepairKitEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public TireRepairKitEntity(Level level, double x, double y, double z, float placerYaw, UUID ownerUuid, int remainingUses) {
        this((EntityType<? extends TireRepairKitEntity>)((EntityType)ModEntities.TIRE_REPAIR_KIT.get()), level);
        this.setPos(x, y, z);
        float facingYaw = Mth.wrapDegrees((float)(placerYaw + 180.0f));
        this.setYRot(facingYaw);
        this.yRotO = facingYaw;
        this.setOwnerUuid(ownerUuid);
        this.setRemainingUses(Mth.clamp((int)remainingUses, (int)1, (int)4));
        this.setLidOpen(true);
        this.setState(0);
    }

    public static AABB createPlacementBox(Vec3 pos) {
        return new AABB(pos.x - 0.17, pos.y, pos.z - 0.17, pos.x + 0.17, pos.y + 0.24, pos.z + 0.17);
    }

    protected void defineSynchedData() {
        this.entityData.define(OWNER_UUID, Optional.empty());
        this.entityData.define(REMAINING_USES, 4);
        this.entityData.define(STATE, 0);
        this.entityData.define(CARRIER_ENTITY_ID, -1);
        this.entityData.define(TARGET_VEHICLE_ID, -1);
        this.entityData.define(TARGET_WHEEL_INDEX, -1);
        this.entityData.define(INFLATE_TICKS, 0);
        this.entityData.define(ACTION_TICKS, 0);
        this.entityData.define(LID_OPEN, true);
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket((Entity)this);
    }

    public boolean isPickable() {
        return true;
    }

    public boolean isPushable() {
        return false;
    }

    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.discard();
            return true;
        }
        return false;
    }

    public ItemStack getPickResult() {
        ItemStack stack = new ItemStack((ItemLike)ModItems.TIRE_REPAIR_KIT.get());
        stack.setDamageValue(Mth.clamp((int)(4 - this.getRemainingUses()), (int)0, (int)3));
        return stack;
    }

    public AABB getBoundingBoxForCulling() {
        int state = this.getState();
        if (state != 1 && state != 2 && state != 4 && state != 5) {
            return super.getBoundingBoxForCulling();
        }
        return this.getBoundingBox().inflate(7.5);
    }

    public void tick() {
        super.tick();
        if (!this.isNoGravity()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.6, this.onGround() ? 0.0 : Math.max(-0.4, motion.y - 0.06), motion.z * 0.6);
            this.move(MoverType.SELF, this.getDeltaMovement());
            if (this.onGround()) {
                this.setDeltaMovement(Vec3.ZERO);
            }
        }
        if (this.level().isClientSide() && this.tickCount == 1 && this.getState() == 0 && this.isLidOpen()) {
            this.lidProgress = 1.0f;
        }
        this.prevLidProgress = this.lidProgress;
        float targetLid = this.isLidOpen() ? 1.0f : 0.0f;
        this.lidProgress = Mth.clamp((float)(this.lidProgress + (targetLid > this.lidProgress ? 0.11f : -0.11f)), (float)0.0f, (float)1.0f);
        if (this.level().isClientSide()) {
            this.updateClientSmoothActionTimers();
            if (this.isInflating()) {
                DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> TireRepairKitClientHelper.ensurePumpSound(this));
            }
            return;
        }
        int state = this.getState();
        if (state == 4) {
            this.tickSetup();
        } else if (state == 5) {
            this.tickPickup();
        } else if (state == 1) {
            this.tickCarryingPlug();
        } else if (state == 2) {
            this.tickInflating();
        } else if (state == 3) {
            ++this.closingTicks;
            if (this.closingTicks >= 14) {
                this.discard();
            }
        }
    }

    private void tickSetup() {
        Player actor = this.getCarrierPlayer();
        WheeledVehicleEntity vehicle = this.getTargetVehicle();
        int wheelIdx = this.getTargetWheelIndex();
        if (actor == null || !actor.isAlive() || actor.isRemoved() || actor.isSpectator() || actor.getVehicle() != null || TireRepairKitEntity.isPlayerIncapacitated(actor) || actor.distanceToSqr((Entity)this) > 20.0) {
            this.cancelSetup(actor, null);
            return;
        }
        if (actor.isShiftKeyDown()) {
            this.cancelSetup(actor, (Component)Component.literal((String)"[Kit Roti] Reparatie anulata.").withStyle(ChatFormatting.YELLOW));
            return;
        }
        if (vehicle == null || !vehicle.isAlive() || vehicle.isRemoved() || wheelIdx < 0 || wheelIdx >= vehicle.wheelCount() || !vehicle.hasWheel(wheelIdx) || !vehicle.isWheelDamaged(wheelIdx) || vehicle.position().distanceToSqr(this.anchorVehiclePos) > 0.25) {
            this.cancelSetup(actor, (Component)Component.literal((String)"[Kit Roti] Reparatia a fost intrerupta!").withStyle(ChatFormatting.RED));
            return;
        }
        int nextTicks = this.getActionTicks() + 1;
        this.setActionTicks(nextTicks);
        if (nextTicks == 14) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.55f, 0.95f);
            this.setLidOpen(true);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_OPEN.get(), SoundSource.PLAYERS, 0.85f, 1.0f);
        } else if (nextTicks == 30) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_PLUG.get(), SoundSource.PLAYERS, 0.8f, 1.08f);
        } else if (nextTicks >= 64) {
            Vec3 wheelPos = vehicle.getWheelWorldPos(wheelIdx);
            this.setState(2);
            this.setCarrierEntityId(-1);
            this.setActionTicks(0);
            this.setInflateTicks(0);
            this.level().playSound(null, wheelPos.x, wheelPos.y, wheelPos.z, (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_PLUG.get(), SoundSource.PLAYERS, 0.9f, 0.95f);
            if (actor instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)actor;
                sp.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Mufa conectata! Pompa electrica umfla roata (~9s)...").withStyle(ChatFormatting.GREEN), true);
            }
        }
    }

    private void cancelSetup(@Nullable Player actor, @Nullable Component message) {
        if (this.consumedStackItem) {
            ItemStack returned = this.getPickResult();
            if (actor != null && actor.isAlive() && !actor.isRemoved()) {
                if (!actor.getInventory().add(returned)) {
                    this.spawnAtLocation(returned, 0.1f);
                }
            } else {
                this.spawnAtLocation(returned, 0.1f);
            }
        }
        if (message != null && actor instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)actor;
            sp.displayClientMessage(message, true);
        }
        this.discard();
    }

    private void tickPickup() {
        Player actor = this.getCarrierPlayer();
        if (actor == null || !actor.isAlive() || actor.isRemoved() || actor.isSpectator() || actor.getVehicle() != null || TireRepairKitEntity.isPlayerIncapacitated(actor) || actor.distanceToSqr((Entity)this) > 16.0) {
            this.setLidOpen(true);
            this.setState(0);
            this.setCarrierEntityId(-1);
            this.setActionTicks(0);
            return;
        }
        int nextTicks = this.getActionTicks() + 1;
        this.setActionTicks(nextTicks);
        if (nextTicks >= 26) {
            this.pickupToPlayer(actor);
        }
    }

    private void tickCarryingPlug() {
        Player carrier = this.getCarrierPlayer();
        if (carrier == null || !carrier.isAlive() || carrier.isRemoved() || carrier.isSpectator() || carrier.getVehicle() != null || carrier.distanceToSqr((Entity)this) > 36.0) {
            if (carrier instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)carrier;
                if (carrier.distanceToSqr((Entity)this) > 36.0) {
                    sp.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Mufa s-a intors in kit (distanta maxima 6m depasita).").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            this.resetToIdle(true);
        }
    }

    private void tickInflating() {
        Level level;
        WheeledVehicleEntity vehicle = this.getTargetVehicle();
        int wheelIdx = this.getTargetWheelIndex();
        if (vehicle == null || !vehicle.isAlive() || vehicle.isRemoved() || wheelIdx < 0 || wheelIdx >= vehicle.wheelCount() || !vehicle.hasWheel(wheelIdx) || !vehicle.isWheelDamaged(wheelIdx)) {
            this.resetToIdle(true);
            return;
        }
        Vec3 wheelPos = vehicle.getWheelWorldPos(wheelIdx);
        double maxWheelDist = 6.5;
        if (vehicle.position().distanceToSqr(this.anchorVehiclePos) > 0.25 || wheelPos.distanceToSqr(this.position()) > maxWheelDist * maxWheelDist) {
            this.notifyNearby((Component)Component.literal((String)"[Kit Roti] Umflarea a fost intrerupta! Masina s-a miscat sau furtunul s-a intins prea mult.").withStyle(ChatFormatting.RED));
            this.resetToIdle(true);
            return;
        }
        int nextTicks = this.getInflateTicks() + 1;
        this.setInflateTicks(nextTicks);
        if (nextTicks % 10 == 0 && (level = this.level()) instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            Vec3 valvePos = WheelValveAnchor.computeWorldValveSeatPos(vehicle, wheelIdx, 1.0f);
            serverLevel.sendParticles((ParticleOptions)ParticleTypes.CLOUD, valvePos.x, valvePos.y, valvePos.z, 2, 0.05, 0.05, 0.05, 0.012);
        }
        if (nextTicks >= 180) {
            this.completeWheelRepair(vehicle, wheelIdx, wheelPos);
        }
    }

    private void completeWheelRepair(WheeledVehicleEntity vehicle, int wheelIdx, Vec3 wheelPos) {
        Vec3 valvePos = WheelValveAnchor.computeWorldValveSeatPos(vehicle, wheelIdx, 1.0f);
        vehicle.setWheelDamageState(wheelIdx, 0);
        vehicle.syncCustomStateToGarage(null);
        this.level().playSound(null, wheelPos.x, wheelPos.y, wheelPos.z, (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_COMPLETE.get(), SoundSource.PLAYERS, 0.9f, 1.0f);
        Level level = this.level();
        if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            serverLevel.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, wheelPos.x, wheelPos.y, wheelPos.z, 12, 0.2, 0.2, 0.2, 0.04);
            serverLevel.sendParticles((ParticleOptions)ParticleTypes.CLOUD, valvePos.x, valvePos.y, valvePos.z, 6, 0.1, 0.08, 0.1, 0.02);
        }
        int nextUses = this.getRemainingUses() - 1;
        this.setRemainingUses(Math.max(0, nextUses));
        if (nextUses <= 0) {
            this.notifyNearby((Component)Component.literal((String)"[Kit Roti] Roata reparata! Kitul s-a consumat complet.").withStyle(ChatFormatting.GREEN));
            this.setState(3);
            this.setCarrierEntityId(-1);
            this.setTargetVehicleId(-1);
            this.setTargetWheelIndex(-1);
            this.setInflateTicks(0);
            this.setLidOpen(false);
            this.closingTicks = 0;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_OPEN.get(), SoundSource.PLAYERS, 0.7f, 0.85f);
        } else {
            this.notifyNearby((Component)Component.literal((String)("[Kit Roti] Roata reparata! Utilizari ramase in kit: " + nextUses + "/4.")).withStyle(ChatFormatting.GREEN));
            this.resetToIdle(false);
        }
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int state = this.getState();
        if (state == 3 || state == 5 || state == 4) {
            return InteractionResult.PASS;
        }
        if (state == 2) {
            if (player.isShiftKeyDown()) {
                this.resetToIdle(true);
                player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Ai deconectat mufa din roata (utilizare neconsumata).").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }
            int pct = Math.round(this.getInflationProgress(1.0f) * 100.0f);
            player.displayClientMessage((Component)Component.literal((String)("[Kit Roti] Pompa umfla roata... " + pct + "% (Shift+Click pe kit pentru anulare)")).withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (state == 1) {
            if (this.isCarriedBy(player)) {
                this.resetToIdle(true);
                player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Mufa a fost pusa inapoi in kit.").withStyle(ChatFormatting.YELLOW), true);
            } else {
                player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Mufa acestui kit este deja tinuta de alt jucator!").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.CONSUME;
        }
        if (state != 0) {
            return InteractionResult.PASS;
        }
        UUID owner = this.getOwnerUuid();
        if (!(owner == null || owner.equals(player.getUUID()) || player.hasPermissions(2) || player.isCreative())) {
            player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Doar cel care a plasat kitul il poate ridica de pe jos!").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (TireRepairKitEntity.findActiveActorKit(player) != null) {
            return InteractionResult.CONSUME;
        }
        this.setState(5);
        this.setCarrierEntityId(player.getId());
        this.setActionTicks(0);
        this.setLidOpen(false);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_OPEN.get(), SoundSource.PLAYERS, 0.75f, 0.85f);
        return InteractionResult.CONSUME;
    }

    public static boolean startRepairSequence(ServerPlayer player, ItemStack stack, WheeledVehicleEntity vehicle, int wheelIndex, @Nullable Vec3 preferredClickPos) {
        if (stack.isEmpty() || !(stack.getItem() instanceof TireRepairKitItem)) {
            return false;
        }
        if (vehicle.isRemoved() || !vehicle.isAlive() || player.level() != vehicle.level() || player.isSpectator() || !player.isAlive() || player.isPassenger() || TireRepairKitEntity.isPlayerIncapacitated((Player)player) || TireRepairKitEntity.findActiveActorKit((Player)player) != null || !vehicle.hasServiceableWheels() || wheelIndex < 0 || wheelIndex >= vehicle.wheelCount() || vehicle.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)vehicle) || !vehicle.hasWheel(wheelIndex)) {
            return false;
        }
        if (!vehicle.isWheelDamaged(wheelIndex)) {
            player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Aceasta roata este deja intacta! Alege o roata avariata.").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        Vec3 wheelPos = vehicle.getWheelWorldPos(wheelIndex);
        if (wheelPos.distanceToSqr(player.position()) > 25.0) {
            player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Apropie-te mai mult de roata sparta!").withStyle(ChatFormatting.RED), true);
            return false;
        }
        Vec3 spawnPos = TireRepairKitEntity.resolvePlacementPos(player.serverLevel(), (Player)player, vehicle, wheelIndex, wheelPos, preferredClickPos);
        if (spawnPos == null) {
            player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Nu este loc liber pe jos langa roata pentru a aseza kitul!").withStyle(ChatFormatting.RED), true);
            return false;
        }
        int remainingUses = Math.max(1, stack.getMaxDamage() - stack.getDamageValue());
        float facingYaw = Mth.wrapDegrees((float)((float)Math.toDegrees(Math.atan2(-(player.getX() - spawnPos.x), player.getZ() - spawnPos.z))));
        TireRepairKitEntity kit = new TireRepairKitEntity(player.level(), spawnPos.x, spawnPos.y, spawnPos.z, facingYaw, player.getUUID(), remainingUses);
        kit.setYRot(facingYaw);
        kit.yRotO = facingYaw;
        kit.setLidOpen(false);
        kit.lidProgress = 0.0f;
        kit.prevLidProgress = 0.0f;
        kit.setState(4);
        kit.setCarrierEntityId(player.getId());
        kit.setTargetVehicleId(vehicle.getId());
        kit.setTargetWheelIndex(wheelIndex);
        kit.setActionTicks(0);
        kit.anchorVehiclePos = vehicle.position();
        kit.consumedStackItem = !player.getAbilities().instabuild;
        player.level().addFreshEntity((Entity)kit);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Montezi kitul si conectezi furtunul... (Shift pentru anulare)").withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    @Nullable
    private static Vec3 resolvePlacementPos(ServerLevel level, Player player, WheeledVehicleEntity vehicle, int wheelIndex, Vec3 wheelPos, @Nullable Vec3 preferredClickPos) {
        Vec3 cand;
        Vec3 snapped;
        Vec3 hub = vehicle.localHub(wheelIndex);
        double signX = hub.x >= 0.0 ? 1.0 : -1.0;
        Vec3 outward = new Vec3(signX, 0.0, 0.0).yRot(-vehicle.getModifiedRotationYaw() * ((float)Math.PI / 180)).normalize();
        Vec3 toPlayer = new Vec3(player.getX() - wheelPos.x, 0.0, player.getZ() - wheelPos.z);
        Vec3 toPlayerDir = toPlayer.lengthSqr() > 1.0E-4 ? toPlayer.normalize() : outward;
        Vec3 lateral = new Vec3(-outward.z, 0.0, outward.x);
        ArrayList<Vec3> candidates = new ArrayList<Vec3>();
        if (preferredClickPos != null && preferredClickPos.distanceToSqr(wheelPos) <= 4.0) {
            candidates.add(preferredClickPos);
        }
        candidates.add(wheelPos.add(outward.scale(0.6)).add(toPlayerDir.scale(0.2)));
        candidates.add(wheelPos.add(outward.scale(0.54)).add(lateral.scale(0.38)));
        candidates.add(wheelPos.add(outward.scale(0.54)).add(lateral.scale(-0.38)));
        candidates.add(wheelPos.add(toPlayerDir.scale(0.75)));
        candidates.add(player.position());
        double maxDistSq = 36.0;
        Iterator iterator = candidates.iterator();
        do {
            if (iterator.hasNext()) continue;
            return null;
        } while (!((snapped = TireRepairKitEntity.snapToGround(level, cand = (Vec3)iterator.next(), wheelPos.y, player.getY())).distanceToSqr(wheelPos) <= maxDistSq) || !level.noCollision(TireRepairKitEntity.createPlacementBox(snapped)));
        return snapped;
    }

    private static Vec3 snapToGround(ServerLevel level, Vec3 pos, double wheelY, double playerY) {
        Vec3 bottom;
        Vec3 top = new Vec3(pos.x, Math.max(wheelY + 0.8, playerY + 0.8), pos.z);
        BlockHitResult hit = level.clip(new ClipContext(top, bottom = new Vec3(pos.x, Math.min(wheelY, playerY) - 1.5, pos.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        double y = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().y + 0.01 : playerY;
        return new Vec3(pos.x, y, pos.z);
    }

    private static boolean isPlayerIncapacitated(Player player) {
        CompoundTag flags = player.getPersistentData();
        return flags.getBoolean("eutility.is_downed") || flags.getBoolean("eutility.is_handcuffed") || flags.getBoolean("eutility.handcuffed");
    }

    public boolean beginInflation(ServerPlayer player, WheeledVehicleEntity vehicle, int wheelIndex) {
        if (!this.isCarryingPlug() || !this.isCarriedBy((Player)player)) {
            return false;
        }
        if (vehicle.isRemoved() || !vehicle.isAlive() || player.level() != vehicle.level() || player.isSpectator() || !player.isAlive() || player.isPassenger() || !vehicle.hasServiceableWheels() || wheelIndex < 0 || wheelIndex >= vehicle.wheelCount() || vehicle.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)vehicle)) {
            return false;
        }
        CompoundTag flags = player.getPersistentData();
        if (flags.getBoolean("eutility.is_downed") || flags.getBoolean("eutility.is_handcuffed") || flags.getBoolean("eutility.handcuffed")) {
            return false;
        }
        if (!vehicle.hasWheel(wheelIndex)) {
            return false;
        }
        WheeledVehicleEntity.WheelHit target = vehicle.traceWheel(player.getEyePosition(), WheeledVehicleEntity.serviceRayEnd((Player)player), true);
        if (target == null || target.slot() != wheelIndex) {
            return false;
        }
        if (!vehicle.isWheelDamaged(wheelIndex)) {
            player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Aceasta roata este deja intacta! Alege o roata avariata.").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        Vec3 wheelPos = vehicle.getWheelWorldPos(wheelIndex);
        double maxDist = 6.5;
        if (wheelPos.distanceToSqr(this.position()) > maxDist * maxDist) {
            player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Roata este prea departe de kit (max 6m)! Apropie kitul de roata.").withStyle(ChatFormatting.RED), true);
            return false;
        }
        this.anchorVehiclePos = vehicle.position();
        this.setCarrierEntityId(-1);
        this.setTargetVehicleId(vehicle.getId());
        this.setTargetWheelIndex(wheelIndex);
        this.setInflateTicks(0);
        this.setState(2);
        this.level().playSound(null, wheelPos.x, wheelPos.y, wheelPos.z, (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_PLUG.get(), SoundSource.PLAYERS, 0.9f, 0.95f);
        player.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Mufa conectata! Pompa electrica umfla roata (~9s)...").withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    private void pickupToPlayer(Player player) {
        ItemStack returned = this.getPickResult();
        if (!player.getInventory().add(returned)) {
            this.spawnAtLocation(returned, 0.1f);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_PICK_UP.get(), SoundSource.PLAYERS, 0.8f, 1.05f);
        this.discard();
    }

    public void resetToIdle(boolean playSound) {
        this.setState(0);
        this.setCarrierEntityId(-1);
        this.setTargetVehicleId(-1);
        this.setTargetWheelIndex(-1);
        this.setInflateTicks(0);
        this.setActionTicks(0);
        if (playSound && !this.level().isClientSide()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_PLUG.get(), SoundSource.PLAYERS, 0.7f, 0.9f);
        }
    }

    private void notifyNearby(Component msg) {
        Level level = this.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel)level;
        List players = serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(10.0));
        Iterator iterator = players.iterator();
        while (iterator.hasNext()) {
            ServerPlayer sp = (ServerPlayer)iterator.next();
            sp.displayClientMessage(msg, true);
        }
        return;
    }

    @Nullable
    public static TireRepairKitEntity findCarriedBy(@Nullable Player player) {
        if (player == null || player.level() == null || player.getVehicle() != null) {
            return null;
        }
        List kits = player.level().getEntitiesOfClass(TireRepairKitEntity.class, player.getBoundingBox().inflate(8.5), k -> k.isAlive() && k.isCarriedBy(player));
        return kits.isEmpty() ? null : (TireRepairKitEntity)(kits.get(0));
    }

    @Nullable
    public static TireRepairKitEntity findActiveActorKit(@Nullable Player player) {
        if (player == null || player.level() == null) {
            return null;
        }
        List kits = player.level().getEntitiesOfClass(TireRepairKitEntity.class, player.getBoundingBox().inflate(8.5), k -> k.isAlive() && (k.isSetupBy(player) || k.isPickupBy(player)));
        return kits.isEmpty() ? null : (TireRepairKitEntity)(kits.get(0));
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("OwnerUUID")) {
            this.setOwnerUuid(tag.getUUID("OwnerUUID"));
        }
        if (tag.contains("RemainingUses")) {
            this.setRemainingUses(Mth.clamp((int)tag.getInt("RemainingUses"), (int)1, (int)4));
        }
        if (tag.contains("LidOpen")) {
            this.setLidOpen(tag.getBoolean("LidOpen"));
        } else {
            this.setLidOpen(true);
        }
        this.setState(0);
        this.setLidOpen(true);
        this.lidProgress = 1.0f;
        this.prevLidProgress = 1.0f;
        this.setCarrierEntityId(-1);
        this.setTargetVehicleId(-1);
        this.setTargetWheelIndex(-1);
        this.setInflateTicks(0);
        this.setActionTicks(0);
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        UUID owner = this.getOwnerUuid();
        if (owner != null) {
            tag.putUUID("OwnerUUID", owner);
        }
        tag.putInt("RemainingUses", this.getRemainingUses());
        tag.putBoolean("LidOpen", this.isLidOpen());
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ((Optional)this.entityData.get(OWNER_UUID)).orElse(null);
    }

    public void setOwnerUuid(@Nullable UUID uuid) {
        this.entityData.set(OWNER_UUID, Optional.ofNullable(uuid));
    }

    public int getRemainingUses() {
        return (Integer)this.entityData.get(REMAINING_USES);
    }

    public void setRemainingUses(int uses) {
        this.entityData.set(REMAINING_USES, Mth.clamp((int)uses, (int)0, (int)4));
    }

    public int getState() {
        return (Integer)this.entityData.get(STATE);
    }

    public void setState(int state) {
        this.entityData.set(STATE, state);
    }

    public boolean isCarryingPlug() {
        return this.getState() == 1;
    }

    public boolean isInflating() {
        return this.getState() == 2;
    }

    public boolean isSettingUp() {
        return this.getState() == 4;
    }

    public boolean isPickingUp() {
        return this.getState() == 5;
    }

    public int getCarrierEntityId() {
        return (Integer)this.entityData.get(CARRIER_ENTITY_ID);
    }

    public void setCarrierEntityId(int entityId) {
        this.entityData.set(CARRIER_ENTITY_ID, entityId);
    }

    public boolean isCarriedBy(@Nullable Player player) {
        return player != null && this.isCarryingPlug() && this.getCarrierEntityId() == player.getId();
    }

    public boolean isSetupBy(@Nullable Player player) {
        return player != null && this.isSettingUp() && this.getCarrierEntityId() == player.getId();
    }

    public boolean isPickupBy(@Nullable Player player) {
        return player != null && this.isPickingUp() && this.getCarrierEntityId() == player.getId();
    }

    @Nullable
    public Player getCarrierPlayer() {
        Player p;
        int id = this.getCarrierEntityId();
        if (id < 0) {
            return null;
        }
        Entity e = this.level().getEntity(id);
        return e instanceof Player ? (p = (Player)e) : null;
    }

    public int getTargetVehicleId() {
        return (Integer)this.entityData.get(TARGET_VEHICLE_ID);
    }

    public void setTargetVehicleId(int entityId) {
        this.entityData.set(TARGET_VEHICLE_ID, entityId);
    }

    @Nullable
    public WheeledVehicleEntity getTargetVehicle() {
        WheeledVehicleEntity vehicle;
        int id = this.getTargetVehicleId();
        if (id < 0) {
            return null;
        }
        Entity e = this.level().getEntity(id);
        return e instanceof WheeledVehicleEntity ? (vehicle = (WheeledVehicleEntity)e) : null;
    }

    public int getTargetWheelIndex() {
        return (Integer)this.entityData.get(TARGET_WHEEL_INDEX);
    }

    public void setTargetWheelIndex(int wheelIndex) {
        this.entityData.set(TARGET_WHEEL_INDEX, wheelIndex);
    }

    public int getInflateTicks() {
        return (Integer)this.entityData.get(INFLATE_TICKS);
    }

    public void setInflateTicks(int ticks) {
        this.entityData.set(INFLATE_TICKS, Math.max(0, ticks));
    }

    private void updateClientSmoothActionTimers() {
        int state = this.getState();
        int serverAction = this.getActionTicks();
        int serverInflate = this.getInflateTicks();
        if (state != this.lastClientTrackedState) {
            this.lastClientTrackedState = state;
            this.prevClientActionTicks = this.clientActionTicks = state == 4 || state == 5 ? (float)serverAction : 0.0f;
            this.prevClientInflateTicks = this.clientInflateTicks = state == 2 ? (float)serverInflate : 0.0f;
            return;
        }
        this.prevClientActionTicks = this.clientActionTicks;
        if (state == 4 || state == 5) {
            float maxTicks = state == 4 ? 64.0f : 26.0f;
            float next = this.clientActionTicks + 1.0f;
            float diff = (float)serverAction - next;
            if (Math.abs(diff) > 3.5f) {
                next = serverAction;
            } else if (diff > 0.25f) {
                next += diff * 0.25f;
            }
            this.clientActionTicks = Mth.clamp((float)next, (float)0.0f, (float)maxTicks);
        } else {
            this.clientActionTicks = 0.0f;
        }
        this.prevClientInflateTicks = this.clientInflateTicks;
        if (state == 2) {
            float nextInf = this.clientInflateTicks + 1.0f;
            float diffInf = (float)serverInflate - nextInf;
            if (Math.abs(diffInf) > 4.0f) {
                nextInf = serverInflate;
            } else if (diffInf > 0.25f) {
                nextInf += diffInf * 0.25f;
            }
            this.clientInflateTicks = Mth.clamp((float)nextInf, (float)0.0f, (float)180.0f);
        } else {
            this.clientInflateTicks = 0.0f;
        }
    }

    public float getInflationProgress(float partialTicks) {
        if (!this.isInflating()) {
            return 0.0f;
        }
        float pt = Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f);
        if (this.level().isClientSide() && this.lastClientTrackedState == 2) {
            return Mth.clamp((float)(Mth.lerp((float)pt, (float)this.prevClientInflateTicks, (float)this.clientInflateTicks) / 180.0f), (float)0.0f, (float)1.0f);
        }
        return Mth.clamp((float)(((float)this.getInflateTicks() + pt) / 180.0f), (float)0.0f, (float)1.0f);
    }

    public int getActionTicks() {
        return (Integer)this.entityData.get(ACTION_TICKS);
    }

    public void setActionTicks(int ticks) {
        this.entityData.set(ACTION_TICKS, Math.max(0, ticks));
    }

    public float getSetupProgress(float partialTicks) {
        if (!this.isSettingUp()) {
            return 0.0f;
        }
        float pt = Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f);
        if (this.level().isClientSide() && this.lastClientTrackedState == 4) {
            return Mth.clamp((float)(Mth.lerp((float)pt, (float)this.prevClientActionTicks, (float)this.clientActionTicks) / 64.0f), (float)0.0f, (float)1.0f);
        }
        return Mth.clamp((float)(((float)this.getActionTicks() + pt) / 64.0f), (float)0.0f, (float)1.0f);
    }

    public float getPickupProgress(float partialTicks) {
        if (!this.isPickingUp()) {
            return 0.0f;
        }
        float pt = Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f);
        if (this.level().isClientSide() && this.lastClientTrackedState == 5) {
            return Mth.clamp((float)(Mth.lerp((float)pt, (float)this.prevClientActionTicks, (float)this.clientActionTicks) / 26.0f), (float)0.0f, (float)1.0f);
        }
        return Mth.clamp((float)(((float)this.getActionTicks() + pt) / 26.0f), (float)0.0f, (float)1.0f);
    }

    public boolean isLidOpen() {
        return (Boolean)this.entityData.get(LID_OPEN);
    }

    public void setLidOpen(boolean open) {
        this.entityData.set(LID_OPEN, open);
    }

    public float getLidProgress(float partialTicks) {
        if (this.isSettingUp()) {
            float u = this.getSetupProgress(partialTicks);
            return TireRepairKitEntity.smoothStep01((u - 0.22f) / 0.22f);
        }
        if (this.isPickingUp()) {
            float u = this.getPickupProgress(partialTicks);
            return 1.0f - TireRepairKitEntity.smoothStep01((u - 0.06f) / 0.44f);
        }
        float linear = Mth.lerp((float)Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f), (float)this.prevLidProgress, (float)this.lidProgress);
        float inv = 1.0f - linear;
        return 1.0f - inv * inv * inv;
    }

    private static float smoothStep01(float x) {
        float t = Mth.clamp((float)x, (float)0.0f, (float)1.0f);
        return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
    }
}
