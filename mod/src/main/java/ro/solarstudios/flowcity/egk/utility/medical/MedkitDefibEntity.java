package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import java.util.ArrayList;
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
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalClaimBridge;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitBackAnchor;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_MedkitShockEffect;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_OpenMedicalMinigame;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncInteractionState;

public class MedkitDefibEntity
extends Entity {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ENTITY_TYPES, (String)"eutility");
    public static final RegistryObject<EntityType<MedkitDefibEntity>> TYPE = TYPES.register("medkit_defib", () -> EntityType.Builder.<MedkitDefibEntity>of((t, l) -> new MedkitDefibEntity(t, l), MobCategory.MISC).sized(0.36f, 0.2f).clientTrackingRange(12).updateInterval(1).build("eutility:medkit_defib"));
    public static final int STATE_SETUP = 0;
    public static final int STATE_MINIGAME = 1;
    public static final int STATE_DETACH = 2;
    public static final int STATE_IDLE = 3;
    public static final int STATE_PICKUP = 4;
    public static final int SETUP_DURATION_TICKS = 58;
    public static final int SETUP_OPEN_LID_TICK = 14;
    public static final int SETUP_GRAB_PADS_TICK = 28;
    public static final int SETUP_ATTACH_PADS_TICK = 54;
    public static final int DETACH_DURATION_TICKS = 14;
    public static final int PICKUP_DURATION_TICKS = 22;
    public static final int USED_DESPAWN_TICKS = 600;
    public static final int UNUSED_DESPAWN_TICKS = 1200;
    public static final int SHOCK_VISUAL_TICKS = 12;
    public static final double MAX_RANGE_SQ = 6.25;
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MEDIC_ENTITY_ID = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PATIENT_ENTITY_ID = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_TICKS = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LID_OPEN = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CONSUMED = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SHOCK_SEQ = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LAST_SHOCK_HIT = SynchedEntityData.defineId(MedkitDefibEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private boolean itemEscrowed = false;
    private boolean pickupCompleted = false;
    private long treatmentToken = 0L;
    private int idleTicks = 0;
    private long lastShockServerTick = -100L;
    private int shockPulseCount = 0;
    private float lidProgress = 0.0f;
    private float prevLidProgress = 0.0f;
    private int lastClientTrackedState = -1;
    private float prevClientActionTicks = 0.0f;
    private float clientActionTicks = 0.0f;
    private int lastClientShockSeq = 0;
    private float clientShockTicksRemaining = 0.0f;
    private boolean clientLastShockHit = true;

    public MedkitDefibEntity(EntityType<? extends MedkitDefibEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    private MedkitDefibEntity(Level level, Vec3 pos, float yaw, UUID ownerUuid, int tier, int medicId, int patientId, long token, boolean escrowed) {
        this((EntityType<? extends MedkitDefibEntity>)((EntityType)TYPE.get()), level);
        this.setPos(pos.x, pos.y, pos.z);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setOwnerUuid(ownerUuid);
        this.setTier(Mth.clamp((int)tier, (int)1, (int)4));
        this.setState(0);
        this.setMedicEntityId(medicId);
        this.setPatientEntityId(patientId);
        this.setActionTicks(0);
        this.setLidOpen(false);
        this.setConsumed(false);
        this.treatmentToken = token;
        this.itemEscrowed = escrowed;
    }

    public static AABB createPlacementBox(Vec3 pos) {
        return new AABB(pos.x - 0.18, pos.y, pos.z - 0.18, pos.x + 0.18, pos.y + 0.2, pos.z + 0.18);
    }

    protected void defineSynchedData() {
        this.entityData.define(OWNER_UUID, Optional.empty());
        this.entityData.define(TIER, 4);
        this.entityData.define(STATE, 3);
        this.entityData.define(MEDIC_ENTITY_ID, -1);
        this.entityData.define(PATIENT_ENTITY_ID, -1);
        this.entityData.define(ACTION_TICKS, 0);
        this.entityData.define(LID_OPEN, false);
        this.entityData.define(CONSUMED, false);
        this.entityData.define(SHOCK_SEQ, 0);
        this.entityData.define(LAST_SHOCK_HIT, true);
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

    public AABB getBoundingBoxForCulling() {
        int state = this.getState();
        if (state == 0 || state == 1 || state == 2 || state == 4) {
            return this.getBoundingBox().inflate(4.5);
        }
        return super.getBoundingBoxForCulling();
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
        if (this.level().isClientSide() && this.tickCount == 1 && this.getState() == 3 && this.isLidOpen()) {
            this.lidProgress = 1.0f;
        }
        this.prevLidProgress = this.lidProgress;
        float targetLid = this.isLidOpen() ? 1.0f : 0.0f;
        this.lidProgress = Mth.clamp((float)(this.lidProgress + (targetLid > this.lidProgress ? 0.12f : -0.12f)), (float)0.0f, (float)1.0f);
        if (this.level().isClientSide()) {
            this.updateClientSmoothActionTimers();
            this.syncClientShockPulseFromEntityData();
            return;
        }
        int state = this.getState();
        if (state == 0) {
            this.tickSetup();
        } else if (state == 1) {
            this.tickMinigame();
        } else if (state == 2) {
            this.tickDetach();
        } else if (state == 3) {
            this.tickIdle();
        } else if (state == 4) {
            this.tickPickup();
        }
    }

    private void tickSetup() {
        ServerPlayer sPatient;
        ServerPlayer sMedic;
        block14: {
            Player patient;
            Player medic;
            block13: {
                medic = this.getMedicPlayer();
                patient = this.getPatientPlayer();
                if (!(medic instanceof ServerPlayer)) break block13;
                sMedic = (ServerPlayer)medic;
                if (!(patient instanceof ServerPlayer)) break block13;
                sPatient = (ServerPlayer)patient;
                if (sMedic.isAlive() && !sMedic.isSpectator() && sMedic.level() == this.level() && sPatient.isAlive() && DownedManager.isDowned((Player)sPatient) && !sPatient.isPassenger() && !MedkitDefibEntity.isPlayerIncapacitated((Player)sMedic) && DownedManager.isHelpInteractor(sPatient.getId(), sMedic.getUUID()) && MedicalCare.matches(sPatient.getId(), this.treatmentToken) && !(sMedic.distanceToSqr((Entity)sPatient) > 6.25) && !(sMedic.distanceToSqr((Entity)this) > 6.25)) break block14;
            }
            this.cancelSetup(medic, patient, null);
            return;
        }
        if (sMedic.isShiftKeyDown()) {
            this.cancelSetup((Player)sMedic, (Player)sPatient, (Component)Component.literal((String)"[Medkit] Pregatirea resuscitarii a fost anulata.").withStyle(ChatFormatting.YELLOW));
            return;
        }
        int nextTicks = this.getActionTicks() + 1;
        this.setActionTicks(nextTicks);
        if (nextTicks == 7) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.45f, 1.15f);
        } else if (nextTicks == 14) {
            this.setLidOpen(true);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_OPEN.get(), SoundSource.PLAYERS, 0.7f, 1.05f);
        } else if (nextTicks == 28) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_PLUG.get(), SoundSource.PLAYERS, 0.55f, 1.25f);
        } else if (nextTicks == 54) {
            this.level().playSound(null, sPatient.getX(), sPatient.getY() + 0.35, sPatient.getZ(), (SoundEvent)ro.solarstudios.flowcity.egk.utility.medical.MedicalSounds.CHARGER_CONNECT.get(), SoundSource.PLAYERS, 0.75f, 1.15f);
        } else if (nextTicks >= 58) {
            this.setState(1);
            this.setActionTicks(0);
            this.setLidOpen(true);
            DownedManager.refreshHelpInteraction(sPatient.getId());
            ModNetwork.sendToPlayer(new S2C_OpenMedicalMinigame(sPatient.getId(), true, this.getTier(), this.treatmentToken, this.getId()), sMedic);
        }
    }

    private void cancelSetup(@Nullable Player medic, @Nullable Player patient, @Nullable Component message) {
        if (patient != null) {
            DownedManager.stopHelpInteraction(patient.getId());
            if (patient instanceof ServerPlayer) {
                ServerPlayer sPatient = (ServerPlayer)patient;
                ModNetwork.sendToPlayer(new S2C_SyncInteractionState(false), sPatient);
            }
        }
        if (this.itemEscrowed) {
            this.itemEscrowed = false;
            ItemStack returned = MedkitDefibEntity.createMedkitStack(this.getTier());
            if (medic != null && medic.isAlive() && !medic.isRemoved()) {
                if (!medic.getInventory().add(returned)) {
                    this.spawnAtLocation(returned, 0.1f);
                }
            } else {
                this.spawnAtLocation(returned, 0.1f);
            }
        }
        if (message != null && medic instanceof ServerPlayer) {
            ServerPlayer sMedic = (ServerPlayer)medic;
            sMedic.displayClientMessage(message, true);
        }
        this.discard();
    }

    private void tickMinigame() {
        block3: {
            block2: {
                Player medic = this.getMedicPlayer();
                Player patient = this.getPatientPlayer();
                if (!(medic instanceof ServerPlayer)) break block2;
                ServerPlayer sMedic = (ServerPlayer)medic;
                if (!(patient instanceof ServerPlayer)) break block2;
                ServerPlayer sPatient = (ServerPlayer)patient;
                if (sMedic.isAlive() && !sMedic.isSpectator() && sMedic.level() == this.level() && sPatient.isAlive() && DownedManager.isDowned((Player)sPatient) && !sPatient.isPassenger() && !MedkitDefibEntity.isPlayerIncapacitated((Player)sMedic) && DownedManager.isHelpInteractor(sPatient.getId(), sMedic.getUUID()) && MedicalCare.matches(sPatient.getId(), this.treatmentToken) && !(sMedic.distanceToSqr((Entity)sPatient) > 6.25)) break block3;
            }
            this.finishMinigame(false, true);
            return;
        }
    }

    private void tickDetach() {
        int nextTicks = this.getActionTicks() + 1;
        this.setActionTicks(nextTicks);
        if (nextTicks >= 14) {
            this.setState(3);
            this.setMedicEntityId(-1);
            this.setPatientEntityId(-1);
            this.setActionTicks(0);
            this.idleTicks = 0;
            this.setLidOpen(!this.isConsumed());
        }
    }

    private void tickIdle() {
        int maxTicks;
        ++this.idleTicks;
        maxTicks = this.isConsumed() ? 600 : 1200;
        if (this.idleTicks < maxTicks) {
            return;
        }
        if (!this.isConsumed() && this.itemEscrowed) {
            ServerPlayer sOwner;
            this.itemEscrowed = false;
            ItemStack returned = MedkitDefibEntity.createMedkitStack(this.getTier());
            Player owner = this.findOwnerOnline();
            if (owner instanceof ServerPlayer && (sOwner = (ServerPlayer)owner).isAlive() && !sOwner.isRemoved()) {
                if (!sOwner.getInventory().add(returned)) {
                    this.spawnAtLocation(returned, 0.1f);
                } else {
                    sOwner.displayClientMessage((Component)Component.literal((String)"[Medkit] Trusa nefolosita a revenit in inventar.").withStyle(ChatFormatting.YELLOW), true);
                }
            } else {
                this.spawnAtLocation(returned, 0.1f);
            }
        }
        this.discard();
    }

    private void tickPickup() {
        Player actor = this.getMedicPlayer();
        if (actor == null || !actor.isAlive() || actor.isRemoved() || actor.isSpectator() || actor.getVehicle() != null || MedkitDefibEntity.isPlayerIncapacitated(actor) || actor.distanceToSqr((Entity)this) > 16.0) {
            this.setLidOpen(!this.isConsumed());
            this.setState(3);
            this.setMedicEntityId(-1);
            this.setActionTicks(0);
            return;
        }
        int nextTicks = this.getActionTicks() + 1;
        this.setActionTicks(nextTicks);
        if (nextTicks >= 22) {
            this.pickupToPlayer(actor);
        }
    }

    private void pickupToPlayer(Player actor) {
        if (this.isRemoved() || this.pickupCompleted) {
            return;
        }
        this.pickupCompleted = true;
        if (!this.isConsumed() && this.itemEscrowed) {
            this.itemEscrowed = false;
            ItemStack returned = MedkitDefibEntity.createMedkitStack(this.getTier());
            if (!actor.getInventory().add(returned)) {
                this.spawnAtLocation(returned, 0.1f);
            }
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_PICK_UP.get(), SoundSource.PLAYERS, 0.65f, 1.15f);
        this.discard();
    }

    public void finishMinigame(boolean success, boolean aborted) {
        if (this.level().isClientSide() || this.isRemoved()) {
            return;
        }
        int state = this.getState();
        if (state == 2 || state == 3 || state == 4) {
            return;
        }
        if (aborted) {
            this.setConsumed(false);
        } else {
            this.setConsumed(true);
            this.itemEscrowed = false;
        }
        this.treatmentToken = 0L;
        this.setState(2);
        this.setActionTicks(0);
        this.idleTicks = 0;
        this.setLidOpen(aborted);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ro.solarstudios.flowcity.egk.utility.medical.MedicalSounds.CHARGER_DISCONNECT.get(), SoundSource.PLAYERS, 0.6f, success ? 1.1f : 0.85f);
    }

    public boolean canTriggerShockPulse() {
        long now = this.level().getGameTime();
        return this.getState() == 1 && this.shockPulseCount < 10 && now - this.lastShockServerTick >= 2L;
    }

    public void triggerShockPulse(ServerPlayer patient, boolean hit) {
        if (this.level().isClientSide() || !this.canTriggerShockPulse()) {
            return;
        }
        this.lastShockServerTick = this.level().getGameTime();
        ++this.shockPulseCount;
        int nextSeq = (Integer)this.entityData.get(SHOCK_SEQ) + 1;
        this.entityData.set(LAST_SHOCK_HIT, hit);
        this.entityData.set(SHOCK_SEQ, nextSeq);
        this.level().playSound(null, patient.getX(), patient.getY() + 0.35, patient.getZ(), (SoundEvent)ro.solarstudios.flowcity.egk.utility.medical.MedicalSounds.TASER_SHOCK.get(), SoundSource.PLAYERS, hit ? 0.55f : 0.42f, hit ? 1.25f : 0.78f);
        Level level = this.level();
        if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            MedkitBackAnchor.PadPair pads = MedkitBackAnchor.computeWorldPads((Player)patient, 1.0f, 1.0f, 0.03f, 0.0f);
            int sparks = hit ? 6 : 4;
            serverLevel.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, pads.leftPos().x, pads.leftPos().y + 0.02, pads.leftPos().z, sparks, 0.04, 0.04, 0.04, 0.04);
            serverLevel.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, pads.rightPos().x, pads.rightPos().y + 0.02, pads.rightPos().z, sparks, 0.04, 0.04, 0.04, 0.04);
        }
        ModNetwork.sendToAllTracking(new S2C_MedkitShockEffect(this.getId(), patient.getId(), nextSeq, hit), this);
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (this.getState() != 3) {
            return InteractionResult.PASS;
        }
        UUID owner = this.getOwnerUuid();
        if (!(owner == null || owner.equals(player.getUUID()) || player.hasPermissions(2) || player.isCreative())) {
            player.displayClientMessage((Component)Component.literal((String)"[Medkit] Doar cel care a plasat trusa o poate ridica de pe jos!").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (MedkitDefibEntity.isPlayerIncapacitated(player) || MedkitDefibEntity.findActiveForActor(player) != null) {
            return InteractionResult.CONSUME;
        }
        this.setState(4);
        this.setMedicEntityId(player.getId());
        this.setActionTicks(0);
        this.setLidOpen(false);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_OPEN.get(), SoundSource.PLAYERS, 0.65f, 0.85f);
        player.displayClientMessage((Component)Component.literal((String)(this.isConsumed() ? "[Medkit] Cureti cutia goala de pe jos..." : "[Medkit] Ridici trusa medicala neconsumata...")).withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Nullable
    public static MedkitDefibEntity startSequence(ServerPlayer medic, ServerPlayer patient, ItemStack stack, int tier, long token) {
        boolean added;
        boolean escrowed;
        if (stack.isEmpty() || medic.level() != patient.level() || MedkitDefibEntity.findActiveForActor((Player)medic) != null) {
            return null;
        }
        Vec3 spawnPos = MedkitDefibEntity.resolvePlacementPos(medic.serverLevel(), (Player)medic, (Player)patient);
        if (spawnPos == null) {
            return null;
        }
        MedkitBackAnchor.PadPair pads = MedkitBackAnchor.computeWorldPads((Player)patient, 1.0f, 1.0f, 0.0f, 0.0f);
        Vec3 aimPoint = pads.torsoCenter().lerp(medic.position(), 0.35);
        float facingYaw = Mth.wrapDegrees((float)((float)Math.toDegrees(Math.atan2(-(aimPoint.x - spawnPos.x), aimPoint.z - spawnPos.z))));
        escrowed = !medic.isCreative();
        if (escrowed) {
            stack.shrink(1);
        }
        MedkitDefibEntity entity = new MedkitDefibEntity(medic.level(), spawnPos, facingYaw, medic.getUUID(), tier, medic.getId(), patient.getId(), token, escrowed);
        MedicalClaimBridge.allowEntitySpawn(entity.getUUID());
        try {
            added = medic.level().addFreshEntity((Entity)entity);
        }
        finally {
            MedicalClaimBridge.clearAllowedEntitySpawn(entity.getUUID());
        }
        if (!added) {
            if (escrowed) {
                ItemStack returned = MedkitDefibEntity.createMedkitStack(tier);
                if (!medic.getInventory().add(returned)) {
                    medic.drop(returned, false);
                }
            }
            return null;
        }
        medic.displayClientMessage((Component)Component.literal((String)"[Medkit] Asazi trusa si aplici ventuzele... (Shift pentru anulare)").withStyle(ChatFormatting.AQUA), true);
        return entity;
    }

    @Nullable
    private static Vec3 resolvePlacementPos(ServerLevel level, Player medic, Player patient) {
        MedkitBackAnchor.PadPair pads = MedkitBackAnchor.computeWorldPads(patient, 1.0f, 1.0f, 0.0f, 0.0f);
        Vec3 torso = pads.torsoCenter();
        Vec3 toMedic = new Vec3(medic.getX() - torso.x, 0.0, medic.getZ() - torso.z);
        Vec3 toMedicDir = toMedic.lengthSqr() > 1.0E-4 ? toMedic.normalize() : new Vec3(1.0, 0.0, 0.0);
        double sideSign = medic.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
        Vec3 sideVec = new Vec3(-toMedicDir.z, 0.0, toMedicDir.x).scale(sideSign);
        ArrayList<Vec3> candidates = new ArrayList<Vec3>(6);
        candidates.add(torso.add(toMedicDir.scale(0.44)).add(sideVec.scale(0.42)));
        candidates.add(torso.add(toMedicDir.scale(0.56)).add(sideVec.scale(-0.42)));
        candidates.add(torso.add(toMedicDir.scale(0.58)));
        candidates.add(torso.add(sideVec.scale(0.56)));
        candidates.add(torso.add(sideVec.scale(-0.56)));
        candidates.add(medic.position());
        for (Vec3 cand : candidates) {
            Vec3 snapped = MedkitDefibEntity.snapToGround(level, cand, patient.getY(), medic.getY());
            if (snapped.y < (double)(level.getMinBuildHeight() + 1) || !(snapped.distanceToSqr(torso) <= 6.25) || !(snapped.distanceToSqr(medic.position()) <= 6.25) || !level.noCollision(MedkitDefibEntity.createPlacementBox(snapped))) continue;
            return snapped;
        }
        return null;
    }

    private static Vec3 snapToGround(ServerLevel level, Vec3 pos, double patientY, double medicY) {
        Vec3 bottom;
        Vec3 top = new Vec3(pos.x, Math.max(patientY, medicY) + 0.9, pos.z);
        BlockHitResult hit = level.clip(new ClipContext(top, bottom = new Vec3(pos.x, Math.min(patientY, medicY) - 1.5, pos.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        double y = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().y + 0.01 : patientY;
        return new Vec3(pos.x, y, pos.z);
    }

    public static ItemStack createMedkitStack(int tier) {
        Item item = switch (tier) {
            case 1 -> (Item)ModItems.M_MEDKIT1.get();
            case 2 -> (Item)ModItems.M_MEDKIT2.get();
            case 3 -> (Item)ModItems.M_MEDKIT3.get();
            default -> (Item)ModItems.M_MEDKIT4.get();
        };
        return new ItemStack((ItemLike)item);
    }

    @Nullable
    public static MedkitDefibEntity findActiveForActor(@Nullable Player player) {
        if (player == null || player.level() == null) {
            return null;
        }
        List kits = player.level().getEntitiesOfClass(MedkitDefibEntity.class, player.getBoundingBox().inflate(6.0), k -> k.isAlive() && k.getMedicEntityId() == player.getId() && (k.isSettingUp() || k.isMinigameActive() || k.isDetaching() || k.isPickingUp()));
        return kits.isEmpty() ? null : (MedkitDefibEntity)(kits.get(0));
    }

    private static boolean isPlayerIncapacitated(Player player) {
        CompoundTag flags = player.getPersistentData();
        return flags.getBoolean("eutility.is_downed") || flags.getBoolean("eutility.is_handcuffed") || flags.getBoolean("eutility.handcuffed");
    }

    @Nullable
    private Player findOwnerOnline() {
        UUID owner = this.getOwnerUuid();
        if (owner == null || this.level().getServer() == null) {
            return null;
        }
        return this.level().getServer().getPlayerList().getPlayer(owner);
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("OwnerUUID")) {
            this.setOwnerUuid(tag.getUUID("OwnerUUID"));
        }
        this.setTier(Mth.clamp((int)(tag.contains("Tier") ? tag.getInt("Tier") : 4), (int)1, (int)4));
        this.setConsumed(tag.getBoolean("Consumed"));
        this.itemEscrowed = !this.isConsumed() && tag.getBoolean("ItemEscrowed");
        this.idleTicks = Math.max(0, tag.getInt("IdleTicks"));
        this.setState(3);
        this.setLidOpen(!this.isConsumed());
        this.prevLidProgress = this.lidProgress = this.isLidOpen() ? 1.0f : 0.0f;
        this.setMedicEntityId(-1);
        this.setPatientEntityId(-1);
        this.setActionTicks(0);
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        UUID owner = this.getOwnerUuid();
        if (owner != null) {
            tag.putUUID("OwnerUUID", owner);
        }
        tag.putInt("Tier", this.getTier());
        tag.putBoolean("Consumed", this.isConsumed());
        tag.putBoolean("ItemEscrowed", this.itemEscrowed);
        tag.putInt("IdleTicks", this.idleTicks);
    }

    @Nullable
    public UUID getOwnerUuid() {
        return (UUID)((Optional)this.entityData.get(OWNER_UUID)).orElse(null);
    }

    public void setOwnerUuid(@Nullable UUID uuid) {
        this.entityData.set(OWNER_UUID, Optional.ofNullable(uuid));
    }

    public int getTier() {
        return (Integer)this.entityData.get(TIER);
    }

    public void setTier(int tier) {
        this.entityData.set(TIER, Mth.clamp((int)tier, (int)1, (int)4));
    }

    public int getState() {
        return (Integer)this.entityData.get(STATE);
    }

    public void setState(int state) {
        this.entityData.set(STATE, state);
    }

    public boolean isSettingUp() {
        return this.getState() == 0;
    }

    public boolean isMinigameActive() {
        return this.getState() == 1;
    }

    public boolean canKeepMinigameOpen(double patientDistanceSq) {
        return this.isAlive() && (this.isSettingUp() || this.isMinigameActive()) && patientDistanceSq <= 6.25;
    }

    public boolean isDetaching() {
        return this.getState() == 2;
    }

    public boolean isIdle() {
        return this.getState() == 3;
    }

    public boolean isPickingUp() {
        return this.getState() == 4;
    }

    public int getMedicEntityId() {
        return (Integer)this.entityData.get(MEDIC_ENTITY_ID);
    }

    public void setMedicEntityId(int id) {
        this.entityData.set(MEDIC_ENTITY_ID, id);
    }

    public int getPatientEntityId() {
        return (Integer)this.entityData.get(PATIENT_ENTITY_ID);
    }

    public void setPatientEntityId(int id) {
        this.entityData.set(PATIENT_ENTITY_ID, id);
    }

    @Nullable
    public Player getMedicPlayer() {
        Player p;
        Entity entity;
        int id = this.getMedicEntityId();
        return id >= 0 && (entity = this.level().getEntity(id)) instanceof Player ? (p = (Player)entity) : null;
    }

    @Nullable
    public Player getPatientPlayer() {
        Player p;
        Entity entity;
        int id = this.getPatientEntityId();
        return id >= 0 && (entity = this.level().getEntity(id)) instanceof Player ? (p = (Player)entity) : null;
    }

    public boolean isMinigameActiveFor(@Nullable Player medic, @Nullable Player patient) {
        return this.isAlive() && this.isMinigameActive() && medic != null && this.getMedicEntityId() == medic.getId() && patient != null && this.getPatientEntityId() == patient.getId();
    }

    public boolean isActorInState(@Nullable Player player) {
        if (player == null || this.getMedicEntityId() != player.getId()) {
            return false;
        }
        int s = this.getState();
        return s == 0 || s == 1 || s == 2 || s == 4;
    }

    public int getActionTicks() {
        return (Integer)this.entityData.get(ACTION_TICKS);
    }

    public void setActionTicks(int ticks) {
        this.entityData.set(ACTION_TICKS, Math.max(0, ticks));
    }

    public boolean isLidOpen() {
        return (Boolean)this.entityData.get(LID_OPEN);
    }

    public void setLidOpen(boolean open) {
        this.entityData.set(LID_OPEN, open);
    }

    public boolean isConsumed() {
        return (Boolean)this.entityData.get(CONSUMED);
    }

    public void setConsumed(boolean consumed) {
        this.entityData.set(CONSUMED, consumed);
    }

    public int getShockSeq() {
        return (Integer)this.entityData.get(SHOCK_SEQ);
    }

    private void updateClientSmoothActionTimers() {
        int state = this.getState();
        int serverAction = this.getActionTicks();
        if (state != this.lastClientTrackedState) {
            this.lastClientTrackedState = state;
            this.prevClientActionTicks = this.clientActionTicks = state == 0 || state == 2 || state == 4 ? (float)serverAction : 0.0f;
            return;
        }
        this.prevClientActionTicks = this.clientActionTicks;
        if (state == 0 || state == 2 || state == 4) {
            float maxTicks = state == 0 ? 58.0f : (float)(state == 2 ? 14 : 22);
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
    }

    private void syncClientShockPulseFromEntityData() {
        int seq;
        if (this.clientShockTicksRemaining > 0.0f) {
            this.clientShockTicksRemaining = Math.max(0.0f, this.clientShockTicksRemaining - 1.0f);
        }
        if ((seq = this.getShockSeq()) > this.lastClientShockSeq) {
            this.triggerClientShockPulse(seq, (Boolean)this.entityData.get(LAST_SHOCK_HIT));
        }
    }

    public void triggerClientShockPulse(int seq, boolean hit) {
        if (seq <= this.lastClientShockSeq) {
            return;
        }
        this.lastClientShockSeq = seq;
        this.clientShockTicksRemaining = 12.0f;
        this.clientLastShockHit = hit;
    }

    public float getClientShockProgress(float partialTicks) {
        if (this.clientShockTicksRemaining <= 0.0f) {
            return -1.0f;
        }
        float elapsed = 12.0f - (this.clientShockTicksRemaining - Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f));
        return Mth.clamp((float)(elapsed / 12.0f), (float)0.0f, (float)1.0f);
    }

    public boolean isClientLastShockHit() {
        return this.clientLastShockHit;
    }

    public float getSetupProgress(float partialTicks) {
        return this.getActionProgress(0, 58, partialTicks);
    }

    public float getDetachProgress(float partialTicks) {
        return this.getActionProgress(2, 14, partialTicks);
    }

    public float getPickupProgress(float partialTicks) {
        return this.getActionProgress(4, 22, partialTicks);
    }

    private float getActionProgress(int expectedState, int durationTicks, float partialTicks) {
        if (this.getState() != expectedState) {
            return 0.0f;
        }
        float pt = Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f);
        if (this.level().isClientSide() && this.lastClientTrackedState == expectedState) {
            return Mth.clamp((float)(Mth.lerp((float)pt, (float)this.prevClientActionTicks, (float)this.clientActionTicks) / (float)durationTicks), (float)0.0f, (float)1.0f);
        }
        return Mth.clamp((float)(((float)this.getActionTicks() + pt) / (float)durationTicks), (float)0.0f, (float)1.0f);
    }

    public float getLidProgress(float partialTicks) {
        if (this.isSettingUp()) {
            float u = this.getSetupProgress(partialTicks);
            return MedkitDefibEntity.smoothStep01((u - 0.18f) / 0.2f);
        }
        if (this.isPickingUp()) {
            float u = this.getPickupProgress(partialTicks);
            return 1.0f - MedkitDefibEntity.smoothStep01((u - 0.06f) / 0.44f);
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
