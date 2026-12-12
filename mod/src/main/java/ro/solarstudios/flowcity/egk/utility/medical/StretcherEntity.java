package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalFleet;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalHospital;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;

public final class StretcherEntity
extends Entity {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ENTITY_TYPES, (String)"eutility");
    public static final RegistryObject<EntityType<StretcherEntity>> TYPE = TYPES.register("stretcher", () -> EntityType.Builder.of(StretcherEntity::new, (MobCategory)MobCategory.MISC).sized(1.0f, 0.78f).clientTrackingRange(10).updateInterval(1).build("eutility:stretcher"));
    private static final EntityDataAccessor<Optional<UUID>> HANDLE = SynchedEntityData.defineId(StretcherEntity.class, (EntityDataSerializer)EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MEDIC = SynchedEntityData.defineId(StretcherEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PATIENT = SynchedEntityData.defineId(StretcherEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(StretcherEntity.class, (EntityDataSerializer)EntityDataSerializers.LONG);
    static final int LIFT_TICKS = 32;
    private static final EntityDataAccessor<Integer> DOCK = SynchedEntityData.defineId(StretcherEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CONTACT = SynchedEntityData.defineId(StretcherEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private Vec3 lastHolder;
    UUID ambulance;
    private UUID loader;
    private UUID loadingPatient;
    Vec3 patientStart;
    Vec3 medicStart;
    public static final double HANDLE_Z = -1.1722499999999998;
    public static final double HANDLE_HEIGHT = 0.53475;
    public static final double HAND_REACH = 0.3;
    public static final double GRIP_HALF_WIDTH = 0.15;
    private static final Direction.Axis[] SLIDE_ORDER = new Direction.Axis[]{Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z};

    public boolean obstructed() {
        return (Boolean)this.entityData.get(CONTACT);
    }

    public int dockingVehicle() {
        return (Integer)this.entityData.get(DOCK);
    }

    public float dockPhase(float partial) {
        return Mth.clamp((float)(((float)(this.level().getGameTime() - (Long)this.entityData.get(START)) + partial) / 16.0f), (float)0.0f, (float)1.0f);
    }

    void dock(ServerPlayer p, AmbulanceEntity van) {
        this.brake();
        this.loader = p.getUUID();
        this.loadingPatient = MedicalTransport.uuid(this, "MedicalOccupant");
        this.entityData.set(START, this.level().getGameTime());
        this.entityData.set(DOCK, van.getId());
    }

    public StretcherEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.setMaxUpStep(0.5f);
    }

    protected void defineSynchedData() {
        this.entityData.define(CONTACT, false);
        this.entityData.define(DOCK, -1);
        this.entityData.define(HANDLE, Optional.empty());
        this.entityData.define(MEDIC, -1);
        this.entityData.define(PATIENT, -1);
        this.entityData.define(START, 0L);
    }

    public UUID handle() {
        return ((Optional)this.entityData.get(HANDLE)).orElse(null);
    }

    public int medic() {
        return (Integer)this.entityData.get(MEDIC);
    }

    public int patient() {
        return (Integer)this.entityData.get(PATIENT);
    }

    public float progress(float partial) {
        return Mth.clamp((float)(((float)(this.level().getGameTime() - (Long)this.entityData.get(START)) + partial) / 32.0f), (float)0.0f, (float)1.0f);
    }

    public static Vec3 heldCenter(Vec3 feet, float yaw) {
        return feet.add(new Vec3(0.0, 0.0, 1.4722499999999998).yRot(-yaw * ((float)Math.PI / 180)));
    }

    private void alignWithHandle(ServerPlayer holder) {
        float yaw = holder.getYRot();
        Vec3 target = StretcherEntity.heldCenter(holder.position(), yaw);
        Vec3 delta = target.subtract(this.position());
        float turn = Mth.wrapDegrees((float)(yaw - this.getYRot()));
        int steps = Math.max(1, (int)Math.ceil(Math.max(delta.length() / 0.12, (double)Math.abs(turn) / 7.5)));
        Vec3 step = delta.scale(1.0 / (double)steps);
        float angleStep = turn / (float)steps;
        Vec3 pos = this.position();
        float angle = this.getYRot();
        double overlap = this.penetration(pos, angle, 0.0);
        for (int i = 0; i < steps; ++i) {
            Vec3 next = pos.add(step);
            double nextOverlap = this.penetration(next, angle + angleStep, 0.0);
            if (nextOverlap == 0.0 || nextOverlap < overlap) {
                pos = next;
                angle += angleStep;
                overlap = nextOverlap;
                continue;
            }
            double rotated = this.penetration(pos, angle + angleStep, 0.0);
            if (rotated == 0.0 || rotated < overlap) {
                angle += angleStep;
                overlap = rotated;
            }
            for (Direction.Axis axis : SLIDE_ORDER) {
                double amount = step.get(axis);
                if (amount == 0.0 || (nextOverlap = this.penetration(next = pos.with(axis, pos.get(axis) + amount), angle, 0.0)) != 0.0 && !(nextOverlap < overlap)) continue;
                pos = next;
                overlap = nextOverlap;
            }
        }
        boolean blocked = pos.distanceToSqr(target) > 1.0E-6 || (double)Math.abs(Mth.wrapDegrees((float)(yaw - angle))) > 0.01;
        this.setPos(blocked ? pos : target);
        this.setYRot(blocked ? angle : yaw);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(CONTACT, blocked);
        MedicalTransport.wallDrag(holder, blocked || this.penetration(pos, angle, 0.025) > 0.0);
        if (blocked && this.lastHolder != null && holder.distanceToSqr((Entity)this) > 9.0 && this.lastHolder.distanceToSqr(pos) < holder.distanceToSqr((Entity)this)) {
            holder.connection.teleport(this.lastHolder.x, this.lastHolder.y, this.lastHolder.z, yaw, holder.getXRot());
        }
        this.lastHolder = holder.position();
    }

    private double penetration(Vec3 pos, float yaw, double margin) {
        AABB bounds = MedicalTransport.footprint(pos, yaw).inflate(margin * 1.42, 0.0, margin * 1.42);
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        double width = 0.34 + margin;
        double length = 1.18 + margin;
        double total = 0.0;
        for (VoxelShape shape : this.level().getBlockCollisions((Entity)this, bounds)) {
            for (AABB box : shape.toAabbs()) {
                if (!box.intersects(bounds)) continue;
                double dx = box.getCenter().x - pos.x;
                double dz = box.getCenter().z - pos.z;
                double hx = box.getXsize() / 2.0;
                double hz = box.getZsize() / 2.0;
                double x = hx + width * Math.abs(cos) + length * Math.abs(sin) - Math.abs(dx);
                double z = hz + width * Math.abs(sin) + length * Math.abs(cos) - Math.abs(dz);
                double across = width + hx * Math.abs(cos) + hz * Math.abs(sin) - Math.abs(dx * cos + dz * sin);
                double along = length + hz * Math.abs(cos) + hx * Math.abs(sin) - Math.abs(dz * cos - dx * sin);
                double y = Math.min(box.maxY - bounds.minY, bounds.maxY - box.minY);
                total += Math.max(0.0, Math.min(y, Math.min(Math.min(x, z), Math.min(across, along))));
            }
        }
        return total;
    }

    void brake() {
        Player player;
        if (this.handle() != null && (player = this.level().getPlayerByUUID(this.handle())) instanceof ServerPlayer) {
            ServerPlayer p = (ServerPlayer)player;
            MedicalTransport.wallDrag(p, false);
        }
        this.entityData.set(HANDLE, Optional.empty());
        this.entityData.set(CONTACT, false);
        this.lastHolder = null;
    }

    public void onRemovedFromWorld() {
        if (!this.level().isClientSide) {
            this.brake();
        }
        super.onRemovedFromWorld();
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer) {
            ServerPlayer p = (ServerPlayer)player;
            if (MedicalTransport.carryingPatient((Player)p)) {
                MedicalTransport.startPlaceOnStretcher(p, this);
            } else if (p.isCrouching()) {
                MedicalTransport.tryDockFromWorld(p, this);
            } else if (!this.setHandle(p, !p.getUUID().equals(this.handle())) && !MedicalTransport.canTransport(p)) {
                p.displayClientMessage((Component)Component.literal((String)"Trebuie sa fii medic in tura (Transport) sau admin.").withStyle(ChatFormatting.RED), true);
            }
        }
        return InteractionResult.sidedSuccess((boolean)this.level().isClientSide);
    }

    boolean canHandle(ServerPlayer p, boolean pull) {
        if (!pull) {
            return p.getUUID().equals(this.handle());
        }
        if (!MedicalTransport.canTransport(p) || p.isVehicle() || this.medic() >= 0 || this.dockingVehicle() >= 0 || p.isPassenger() || p.level() != this.level() || this.distanceToSqr((Entity)p) > 9.0) {
            return false;
        }
        return this.handle() == null && p.hasLineOfSight((Entity)this) && this.level().getEntitiesOfClass(StretcherEntity.class, p.getBoundingBox().inflate(6.0), other -> p.getUUID().equals(other.handle())).isEmpty();
    }

    boolean setHandle(ServerPlayer p, boolean pull) {
        if (!this.canHandle(p, pull)) {
            return false;
        }
        if (pull) {
            this.entityData.set(HANDLE, Optional.of(p.getUUID()));
            this.alignWithHandle(p);
        } else {
            this.brake();
        }
        return true;
    }

    boolean canLift(ServerPlayer p, ServerPlayer victim) {
        return this.canLift(p, victim, false);
    }

    private boolean canLift(ServerPlayer p, ServerPlayer victim, boolean allowHeldByActor) {
        UUID holder = this.handle();
        return p != null && victim != null && p != victim && p.level() == this.level() && victim.level() == this.level() && MedicalTransport.canTransport(p) && !HandcuffManager.isHandcuffed((Player)p) && !p.isPassenger() && !p.isVehicle() && p.distanceToSqr((Entity)this) <= 9.0 && this.dockingVehicle() < 0 && (holder == null || allowHeldByActor && p.getUUID().equals(holder)) && !MedicalTransport.occupied(this) && !victim.isPassenger() && !victim.getPersistentData().hasUUID("MedicalSupport") && !MedicalHospital.recovering(victim) && victim.isAlive() && DownedManager.isDowned((Player)victim) && this.distanceToSqr((Entity)victim) <= 4.0 && p.distanceToSqr((Entity)victim) <= 6.25 && p.hasLineOfSight((Entity)victim) && p.hasLineOfSight((Entity)this) && !DownedManager.isBeingHelped(victim.getId()) && !MedicalTransport.isInCarryTransition((Player)p, (Player)victim);
    }

    private boolean hasConflictingLift(ServerPlayer p, ServerPlayer victim) {
        return !this.level().getEntitiesOfClass(StretcherEntity.class, this.getBoundingBox().inflate(8.0), s -> s.patient() == victim.getId() || s.medic() == p.getId()).isEmpty();
    }

    boolean startLift(ServerPlayer p, ServerPlayer victim) {
        return this.startLift(p, victim, false);
    }

    boolean startLift(ServerPlayer p, ServerPlayer victim, boolean allowHeldByActor) {
        if (this.medic() >= 0 || !this.canLift(p, victim, allowHeldByActor) || this.hasConflictingLift(p, victim)) {
            return false;
        }
        if (allowHeldByActor && p.getUUID().equals(this.handle())) {
            this.brake();
        }
        for (StretcherEntity held : this.level().getEntitiesOfClass(StretcherEntity.class, p.getBoundingBox().inflate(6.0), s -> s != this && p.getUUID().equals(s.handle()))) {
            held.brake();
        }
        this.medicStart = p.position();
        this.patientStart = victim.position();
        this.entityData.set(MEDIC, p.getId());
        this.entityData.set(PATIENT, victim.getId());
        this.entityData.set(START, this.level().getGameTime());
        return true;
    }

    void cancelLift() {
        this.entityData.set(MEDIC, -1);
        this.entityData.set(PATIENT, -1);
    }

    /*
     * Unable to fully structure code
     */
    public void tick() {
        block14: {
            super.tick();
            if (this.level().isClientSide) {
                return;
            }
            if (this.tickCount % 20 == 0 && (var2_1 = this.level()) instanceof ServerLevel) {
                serverLevel = (ServerLevel)var2_1;
                if (this.ambulance == null || !this.getUUID().equals(MedicalData.get((MinecraftServer)serverLevel.getServer()).fleet.deployed.get(this.ambulance))) {
                    this.discard();
                    return;
                }
                MedicalFleet.observe(this);
            }
            if (this.dockingVehicle() >= 0) {
                actor = this.level().getPlayerByUUID(this.loader);
                if (actor instanceof ServerPlayer) {
                    p = (ServerPlayer)actor;
                    var4_3 = this.level().getEntity(this.dockingVehicle());
                    if (var4_3 instanceof AmbulanceEntity && MedicalTransport.canContinueDock(p, van = (AmbulanceEntity)var4_3, this) && Objects.equals(this.loadingPatient, MedicalTransport.uuid(this, "MedicalOccupant"))) {
                        if (this.dockPhase(0.0f) < 1.0f) {
                            return;
                        }
                        MedicalTransport.finishDock(p, van, this);
                    }
                }
                this.entityData.set(StretcherEntity.DOCK, -1);
                this.loader = null;
                if (this.isRemoved()) {
                    return;
                }
            }
            if (this.medic() < 0) break block14;
            var3_4 = this.level().getEntity(this.medic());
            if (!(var3_4 instanceof ServerPlayer)) ** GOTO lbl-1000
            m = (ServerPlayer)var3_4;
            var3_4 = this.level().getEntity(this.patient());
            if (!(var3_4 instanceof ServerPlayer) || !this.canLift(m, v = (ServerPlayer)var3_4) || m.position().distanceToSqr(this.medicStart) > 0.16 || v.position().distanceToSqr(this.patientStart) > 0.16) lbl-1000:
            // 2 sources

            {
                this.cancelLift();
            } else if (this.progress(0.0f) >= 1.0f) {
                if (MedicalTransport.attach(v, this)) {
                    this.positionRider((Entity)v);
                    MedicalTransport.record(m, v, "Ridicare pe targa");
                }
                this.cancelLift();
            }
        }
        if (this.handle() != null) {
            actor = this.level().getPlayerByUUID(this.handle());
            if (actor instanceof ServerPlayer && MedicalTransport.canTransport(p = (ServerPlayer)actor) && !p.isPassenger() && !p.isVehicle() && this.distanceToSqr((Entity)p) <= 64.0) {
                this.alignWithHandle(p);
                return;
            }
            this.brake();
        }
        movement = new Vec3(0.0, Math.max(-0.5, this.getDeltaMovement().y - 0.08), 0.0);
        this.move(MoverType.SELF, movement);
        this.setDeltaMovement(0.0, this.onGround() != false ? 0.0 : movement.y, 0.0);
    }

    public boolean shouldRiderSit() {
        return false;
    }

    protected void positionRider(Entity rider, Entity.MoveFunction move) {
        if (this.hasPassenger(rider)) {
            move.accept(rider, this.getX(), this.getY() + 0.62, this.getZ());
            rider.setYBodyRot(this.getYRot() + 180.0f);
        }
    }

    public boolean isPickable() {
        return true;
    }

    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && MedicalTransport.authorized(passenger, this);
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket((Entity)this);
    }

    protected void addAdditionalSaveData(CompoundTag t) {
        if (this.ambulance != null) {
            t.putUUID("Ambulance", this.ambulance);
        }
    }

    protected void readAdditionalSaveData(CompoundTag t) {
        this.ambulance = t.hasUUID("Ambulance") ? t.getUUID("Ambulance") : null;
    }
}
