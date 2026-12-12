package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehiclePanelGestureType;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_VehiclePanelGesturePacket;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.NetworkHooks;
import ro.solarstudios.flowcity.fvehicle.compat.CementCarryManager;
import ro.solarstudios.flowcity.fvehicle.compat.ModItems;
import ro.solarstudios.flowcity.fvehicle.compat.DownedManager;
import ro.solarstudios.flowcity.fvehicle.compat.BloodBagItem;
import ro.solarstudios.flowcity.fvehicle.compat.IvStandItem;
import ro.solarstudios.flowcity.fvehicle.compat.MedicalFleet;
import ro.solarstudios.flowcity.fvehicle.compat.MedicalRoster;
import ro.solarstudios.flowcity.fvehicle.compat.MedicalService;
import ro.solarstudios.flowcity.fvehicle.compat.MedicalTransport;
import ro.solarstudios.flowcity.fvehicle.compat.ModNetwork;
import ro.solarstudios.flowcity.fvehicle.compat.S2C_SyncDownedState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class AmbulanceEntity
extends LandVehicleEntity {
    private static final EntityDataAccessor<Integer> SWITCHES = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> STRETCHER_OUT = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OPEN_DRAWERS = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IV_STAND_INSTALLED = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IV_STAND_HAS_BAG = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> IV_STAND_BLOOD_TICKS = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IV_STAND_TRANSFUSING = SynchedEntityData.defineId(AmbulanceEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final int SAVED_SWITCHES = (1 << AmbulanceControl.PANEL_COUNT) - 1 | 1 << AmbulanceControl.HEADLIGHTS.ordinal() | 1 << AmbulanceControl.BEACONS.ordinal();
    private static final String LAST_USE = "vehicle.ambulanceUse";
    private static final String TAG_HEADLIGHT_LIGHTS = "HeadlightLightPositions";
    private static final int HEADLIGHT_UPDATE_INTERVAL = 3;
    private static final double BUMPER_FORWARD_OFFSET = 2.75;
    private static final double HEADLIGHT_ORIGIN_Y = 1.05;
    private static final double NEAR_LIGHT_DISTANCE = 3.0;
    private static final double FAR_LIGHT_DISTANCE = 7.0;
    private static final double MAX_LIGHT_RAY_DISTANCE = 10.0;
    private static final int DRAWER_STORAGE_ROWS = 4;
    private static final double DRAWER_INTERACT_RANGE_SQ = 36.0;
    private final float[] previous = new float[AmbulanceControl.PANEL_COUNT];
    private final float[] current = new float[AmbulanceControl.PANEL_COUNT];
    private float[] prevDrawerProgress = new float[AmbulanceControl.DRAWER_COUNT];
    private float[] drawerProgress = new float[AmbulanceControl.DRAWER_COUNT];
    private Map<UUID, Integer> activeDrawerByPlayer;
    private Map<UUID, Integer> pendingDrawerOpenByPlayer;
    private List<BlockPos> activeLightPositions;
    private List<Integer> activeLightLevels;
    private List<BlockPos> pendingCleanupLightPositions;
    private int lightUpdateCooldown;
    private int ivStandBloodTicks;

    public boolean stretcherOut() {
        return (Boolean)this.entityData.get(STRETCHER_OUT);
    }

    public void setStretcherOut(boolean out) {
        this.entityData.set(STRETCHER_OUT, out);
    }

    public boolean isIvStandInstalled() {
        return (Boolean)this.entityData.get(IV_STAND_INSTALLED);
    }

    public boolean isIvStandHasBag() {
        return this.isIvStandInstalled() && (Boolean)this.entityData.get(IV_STAND_HAS_BAG) != false && this.getIvStandBloodTicks() > 0;
    }

    public int getIvStandBloodTicks() {
        return (Integer)this.entityData.get(IV_STAND_BLOOD_TICKS);
    }

    public boolean isIvStandTransfusing() {
        return this.isIvStandHasBag() && (Boolean)this.entityData.get(IV_STAND_TRANSFUSING) != false;
    }

    public void setIvStandState(boolean installed, boolean hasBag, int bloodTicks) {
        int clamped = installed && hasBag ? Mth.clamp((int)bloodTicks, (int)0, (int)3600) : 0;
        boolean validBag = installed && hasBag && clamped > 0;
        this.ivStandBloodTicks = clamped;
        this.entityData.set(IV_STAND_INSTALLED, installed);
        this.entityData.set(IV_STAND_HAS_BAG, validBag);
        this.entityData.set(IV_STAND_BLOOD_TICKS, clamped);
        if (!validBag) {
            this.entityData.set(IV_STAND_TRANSFUSING, false);
        }
    }

    public AmbulanceEntity(EntityType<? extends AmbulanceEntity> type, Level level) {
        super(type, level);
        this.setAccelerationSpeed(0.92f);
        this.setMaxSpeed(59.0f);
        this.setMaxTurnAngle(32);
        this.setFuelCapacity(25000.0f);
        this.setFuelConsumption(0.4f);
        this.setMaxUpStep(1.0f);
        this.setColor(0xFFFFFF);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SWITCHES, 0);
        this.entityData.define(STRETCHER_OUT, false);
        this.entityData.define(OPEN_DRAWERS, 0);
        this.entityData.define(IV_STAND_INSTALLED, false);
        this.entityData.define(IV_STAND_HAS_BAG, false);
        this.entityData.define(IV_STAND_BLOOD_TICKS, 0);
        this.entityData.define(IV_STAND_TRANSFUSING, false);
    }

    @Override
    public Vec3 localHub(int slot) {
        return super.localHub(slot).multiply(-1.0, 1.0, 1.0);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_MINI_BUS_ENGINE.get();
    }

    @Override
    public SoundEvent getSirenSound() {
        return (SoundEvent)ModSounds.ENTITY_SIRENA_MONO.get();
    }

    @Override
    public boolean canOperateSiren(Player player) {
        return player != null && player.getVehicle() == this;
    }

    @Override
    public void setSirenFromToggle(boolean activated) {
        this.setSiren(activated);
        this.setActive(AmbulanceControl.BEACONS, activated);
    }

    @Override
    public boolean shouldRenderEngine() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(2.85, 0.35, 2.85);
    }

    @Override
    public boolean canMountTrailer() {
        return false;
    }

    @Override
    public boolean canBeColored() {
        return false;
    }

    @Override
    public int getTrunkRows() {
        return 4;
    }

    @Override
    public boolean hasTrunk() {
        return true;
    }

    @Override
    public Component getStorageName() {
        Component vehicleName = this.hasCustomName() ? this.getCustomName() : this.getType().getDescription();
        return Component.literal((String)("Sertare - " + vehicleName.getString()));
    }

    @Override
    public void startOpen(Player player) {
        if (this.level() == null || this.level().isClientSide() || player == null) {
            return;
        }
        Integer requested = this.pendingDrawerOpenByPlayer != null ? this.pendingDrawerOpenByPlayer.remove(player.getUUID()) : null;
        int drawerIdx = requested != null && requested >= 0 && requested < AmbulanceControl.DRAWER_COUNT ? requested : 0;
        this.ensureActiveDrawers().put(player.getUUID(), drawerIdx);
        this.refreshOpenDrawersMask();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 0.55f, 1.25f);
    }

    @Override
    public void stopOpen(Player player) {
        if (this.level() == null || this.level().isClientSide()) {
            return;
        }
        if (player != null && this.activeDrawerByPlayer != null && this.activeDrawerByPlayer.remove(player.getUUID()) != null) {
            this.refreshOpenDrawersMask();
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 0.55f, 1.25f);
        }
        this.syncTrunkToGarage();
    }

    public boolean isDrawerOpen(int drawerIndex) {
        if (drawerIndex < 0 || drawerIndex >= AmbulanceControl.DRAWER_COUNT) {
            return false;
        }
        return ((Integer)this.entityData.get(OPEN_DRAWERS) & 1 << drawerIndex) != 0;
    }

    public boolean active(AmbulanceControl part) {
        if (part == AmbulanceControl.SIREN) {
            return this.getSiren();
        }
        return ((Integer)this.entityData.get(SWITCHES) & 1 << part.ordinal()) != 0;
    }

    public boolean setMedicalRearDoors(ServerPlayer p, boolean open) {
        if (!MedicalTransport.atRear((ServerPlayer)p, (AmbulanceEntity)this)) {
            return false;
        }
        this.setActive(AmbulanceControl.REAR_LEFT, open);
        this.setActive(AmbulanceControl.REAR_RIGHT, open);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.54f, 1.14f);
        return true;
    }

    private void setActive(AmbulanceControl part, boolean enabled) {
        if (part == AmbulanceControl.SIREN) {
            this.setSiren(enabled);
            return;
        }
        int bit = 1 << part.ordinal();
        int switches = (Integer)this.entityData.get(SWITCHES);
        this.entityData.set(SWITCHES, (enabled ? switches | bit : switches & ~bit));
    }

    @Override
    public void tick() {
        int i;
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.tickCount % 20 == 0) {
                MedicalFleet.observe((Entity)this);
            }
            this.tickHeadlightLightBlocks();
            this.pruneClosedDrawerViewers();
            this.tickAmbulanceIvTransfusion();
        }
        for (i = 0; i < this.current.length; ++i) {
            this.previous[i] = this.current[i];
            boolean open = ((Integer)this.entityData.get(SWITCHES) & 1 << i) != 0;
            this.current[i] = Mth.approach((float)this.current[i], (float)(open ? 1.0f : 0.0f), (float)(i == AmbulanceControl.SLIDER.ordinal() ? 0.09f : 0.14f));
        }
        this.ensureDrawerProgressArrays();
        i = 0;
        while (i < this.drawerProgress.length) {
            this.prevDrawerProgress[i] = this.drawerProgress[i];
            this.drawerProgress[i] = Mth.approach((float)this.drawerProgress[i], (float)(this.isDrawerOpen(i) ? 1.0f : 0.0f), (float)0.18f);
            ++i;
        }
        return;
    }

    public float progress(AmbulanceControl part, float partialTick) {
        if (part.isDrawer()) {
            this.ensureDrawerProgressArrays();
            int idx = part.drawerIndex();
            float t = Mth.lerp((float)partialTick, (float)this.prevDrawerProgress[idx], (float)this.drawerProgress[idx]);
            return t * t * (3.0f - 2.0f * t);
        }
        int i = part.ordinal();
        if (i >= 0 && i < this.current.length) {
            float t = Mth.lerp((float)partialTick, (float)this.previous[i], (float)this.current[i]);
            return t * t * (3.0f - 2.0f * t);
        }
        return 0.0f;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        long[] saved;
        super.readAdditionalSaveData(tag);
        this.setStretcherOut(tag.getBoolean("StretcherOut"));
        boolean ivInstalled = tag.getBoolean("IvStandInstalled");
        boolean ivHasBag = tag.getBoolean("IvStandHasBag");
        int ivTicks = tag.contains("IvStandBloodTicks") ? tag.getInt("IvStandBloodTicks") : (ivHasBag ? 3600 : 0);
        this.setIvStandState(ivInstalled, ivHasBag, ivTicks);
        this.entityData.set(SWITCHES, (tag.getInt("AmbulanceSwitches") & SAVED_SWITCHES));
        for (int i = 0; i < this.current.length; ++i) {
            this.previous[i] = ((Integer)this.entityData.get(SWITCHES) & 1 << i) != 0 ? 1.0f : 0.0f;
            this.current[i] = this.previous[i];
        }
        this.clearTrackedLightLists();
        if (tag.contains(TAG_HEADLIGHT_LIGHTS) && (saved = tag.getLongArray(TAG_HEADLIGHT_LIGHTS)).length > 0) {
            List<BlockPos> pending = this.ensurePendingCleanup();
            for (long packed : saved) {
                pending.add(BlockPos.of((long)packed));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StretcherOut", this.stretcherOut());
        tag.putBoolean("IvStandInstalled", this.isIvStandInstalled());
        tag.putBoolean("IvStandHasBag", this.isIvStandHasBag());
        tag.putInt("IvStandBloodTicks", this.ivStandBloodTicks);
        tag.putInt("AmbulanceSwitches", ((Integer)this.entityData.get(SWITCHES)).intValue());
        if (this.activeLightPositions != null && !this.activeLightPositions.isEmpty()) {
            long[] packed = new long[this.activeLightPositions.size()];
            for (int i = 0; i < this.activeLightPositions.size(); ++i) {
                packed[i] = this.activeLightPositions.get(i).asLong();
            }
            tag.putLongArray(TAG_HEADLIGHT_LIGHTS, packed);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack item = player.getItemInHand(hand);
        if (item.is((Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.KEY1.get()) || this.getVehicle() instanceof EntityJack && (item.is((Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.WRENCH.get()) || item.is((Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.HAMMER.get()))) {
            return super.interact(player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void applyYawToEntity(Entity passenger) {
        int seat = this.getSeatTracker().getSeatIndex(passenger.getUUID());
        if (seat >= 2 && seat < this.getProperties().getSeats().size()) {
            float facing = this.getModifiedRotationYaw() + this.getProperties().getSeats().get(seat).getYawOffset();
            passenger.setYBodyRot(facing);
            float relative = Mth.wrapDegrees((float)(passenger.getYRot() - facing));
            float delta = Mth.clamp((float)relative, (float)-80.0f, (float)80.0f) - relative;
            passenger.yRotO += delta;
            passenger.setYRot(passenger.getYRot() + delta);
            passenger.setYHeadRot(passenger.getYRot());
            return;
        }
        super.applyYawToEntity(passenger);
    }

    public boolean canSelect(Player player, AmbulanceControl part) {
        if (part == AmbulanceControl.STRETCHER) {
            return false;
        }
        if (part == AmbulanceControl.IV_STAND) {
            if (player == null || this.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)this)) {
                return false;
            }
            if (!this.isIvStandInstalled() && !player.getMainHandItem().is((Item)ModItems.TREPIED_TRANSFUZII.get())) {
                return false;
            }
            if (player.isPassenger()) {
                return player.getVehicle() == this && this.getSeatTracker().getSeatIndex(player.getUUID()) == AmbulanceControl.ATTENDANT.seatIndex();
            }
            if (!(this.active(AmbulanceControl.SLIDER) || this.active(AmbulanceControl.REAR_LEFT) || this.active(AmbulanceControl.REAR_RIGHT))) {
                return AmbulanceControl.isInsideRearCabin(this, this.localEye(player));
            }
            return true;
        }
        if (part.isDrawer()) {
            if (player == null) {
                return false;
            }
            if (player.isPassenger()) {
                return player.getVehicle() == this && this.getSeatTracker().getSeatIndex(player.getUUID()) == AmbulanceControl.ATTENDANT.seatIndex();
            }
            if (!(this.active(AmbulanceControl.SLIDER) || this.active(AmbulanceControl.REAR_LEFT) || this.active(AmbulanceControl.REAR_RIGHT))) {
                return AmbulanceControl.isInsideRearCabin(this, this.localEye(player));
            }
            return true;
        }
        if (part.isSeat()) {
            return !player.isPassenger() && part.doorOpen(this) && this.getSeatTracker().isSeatAvailable(part.seatIndex());
        }
        if (part.isPanel()) {
            return !player.isPassenger() || player.getVehicle() == this;
        }
        if (player.getVehicle() != this) {
            return false;
        }
        int seat = this.getSeatTracker().getSeatIndex(player.getUUID());
        return seat == AmbulanceControl.DRIVER.seatIndex() || seat == AmbulanceControl.PASSENGER.seatIndex();
    }

    public boolean canAccessDrawerStorage(Player player) {
        ServerPlayer serverPlayer;
        if (!this.isAlive() || this.isRemoved() || this.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)this)) {
            return false;
        }
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
            return false;
        }
        if (player.isPassenger() && (player.getVehicle() != this || this.getSeatTracker().getSeatIndex(player.getUUID()) != AmbulanceControl.ATTENDANT.seatIndex())) {
            return false;
        }
        if (this.distanceToSqr((Entity)player) > 36.0) {
            return false;
        }
        return !(player instanceof ServerPlayer) || this.hasVehicleLockAccess(serverPlayer = (ServerPlayer)player);
    }

    public boolean canSelectStretcherExtract(Player player) {
        return player != null && !player.isPassenger() && !this.stretcherOut() && AmbulanceControl.STRETCHER.doorOpen(this);
    }

    public boolean canSelectStretcherDock(Player player) {
        return player != null && !player.isPassenger() && this.stretcherOut() && AmbulanceControl.STRETCHER.doorOpen(this);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void useControl(ServerPlayer player, AmbulanceControl part, boolean enabled) {
        boolean cabHeadlightsShortcut;
        if (!this.isAlive() || this.isRemoved() || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (part.isDrawer()) {
            if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
                return;
            }
            if (CementCarryManager.hasCementBag((Player)player)) {
                player.displayClientMessage((Component)Component.literal((String)"[Santier] Nu poti accesa sertarele cat timp cari sacul de ciment!"), true);
                return;
            }
            if (this.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)this)) {
                return;
            }
            if (!this.canSelect((Player)player, part)) {
                return;
            }
            if (!this.hasVehicleLockAccess(player)) {
                player.displayClientMessage((Component)Component.literal((String)"[eGarages] Acest vehicul este incuiat!").withStyle(ChatFormatting.RED), true);
                return;
            }
            long tick = this.level().getGameTime();
            CompoundTag data = player.getPersistentData();
            if (data.contains(LAST_USE) && tick >= data.getLong(LAST_USE) && tick - data.getLong(LAST_USE) < 3L) {
                return;
            }
            if (!this.canReachControl(player, part)) {
                return;
            }
            MenuProvider provider = this.getStorageContainerProvider();
            if (provider == null) {
                return;
            }
            if (this.getInventory() != null) {
                StorageContainer.wipeConstructorItems((Container)this.getInventory());
            }
            this.ensurePendingDrawers().put(player.getUUID(), part.drawerIndex());
            try {
                NetworkHooks.openScreen((ServerPlayer)player, (MenuProvider)provider, buf -> buf.writeVarInt(this.getId()));
            }
            finally {
                if (this.pendingDrawerOpenByPlayer != null) {
                    this.pendingDrawerOpenByPlayer.remove(player.getUUID());
                }
            }
            data.putLong(LAST_USE, tick);
            return;
        }
        if (part == AmbulanceControl.IV_STAND) {
            this.handleIvStandControl(player, enabled);
            return;
        }
        if (part == AmbulanceControl.STRETCHER && (!enabled || this.stretcherOut())) {
            if (player.getVehicle() == this || !this.canReachControl(player, part)) {
                return;
            }
            long tick = this.level().getGameTime();
            CompoundTag data = player.getPersistentData();
            if (data.contains(LAST_USE) && tick >= data.getLong(LAST_USE) && tick - data.getLong(LAST_USE) < 3L) {
                return;
            }
            if (!enabled) {
                MedicalTransport.tryExtractFromWorld((ServerPlayer)player, (AmbulanceEntity)this);
            } else {
                MedicalTransport.tryDockFromVehicle((ServerPlayer)player, (AmbulanceEntity)this);
            }
            data.putLong(LAST_USE, tick);
            return;
        }
        if (this.isAdminLocked() || !this.canSelect((Player)player, part) || !this.canRide((Entity)player) || GarageManager.isVehiclePendingDespawn((Entity)this) || player.getVehicle() != this && !this.hasVehicleLockAccess(player)) {
            return;
        }
        long tick = this.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (data.contains(LAST_USE) && tick >= data.getLong(LAST_USE) && tick - data.getLong(LAST_USE) < 3L) {
            return;
        }
        boolean bl = cabHeadlightsShortcut = part == AmbulanceControl.HEADLIGHTS && player.getVehicle() == this;
        if (!cabHeadlightsShortcut && !this.canReachControl(player, part)) {
            return;
        }
        if (part.isSeat()) {
            if (!enabled || !player.startRiding((Entity)this)) {
                return;
            }
            this.getSeatTracker().setSeatIndex(part.seatIndex(), player.getUUID());
        } else {
            if (this.active(part) == enabled) {
                return;
            }
            this.setActive(part, enabled);
            SoundEvent sound = part.isPanel() ? (enabled ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE) : SoundEvents.STONE_BUTTON_CLICK_ON;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.PLAYERS, 0.54f, 1.14f);
            if (part == AmbulanceControl.HEADLIGHTS) {
                player.displayClientMessage((Component)Component.literal((String)(enabled ? "[Ambulanta 112] Farurile au fost pornite." : "[Ambulanta 112] Farurile au fost oprite.")).withStyle(enabled ? ChatFormatting.YELLOW : ChatFormatting.GRAY), true);
                if (!this.level().isClientSide()) {
                    if (enabled) {
                        this.lightUpdateCooldown = 0;
                        this.tickHeadlightLightBlocks();
                    } else {
                        this.clearHeadlightLightBlocks();
                    }
                }
            } else if (part.isPanel()) {
                S2C_VehiclePanelGesturePacket.broadcast(player, this, VehiclePanelGestureType.forAmbulanceControl(part), enabled, false, player.getVehicle() == this, VehiclePanelGestureType.resolveAmbulancePanelTarget(part, part.entityBox(this), enabled));
            }
        }
        data.putLong(LAST_USE, tick);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        int dismountSeat = passenger != null ? this.getSeatTracker().getSeatIndex(passenger.getUUID()) : -1;
        super.removePassenger(passenger);
        if (!this.level().isClientSide() && this.isAlive() && !this.isRemoved() && dismountSeat >= 0) {
            AmbulanceControl exitDoor;
            switch (dismountSeat) {
                case 0: {
                    AmbulanceControl ambulanceControl = AmbulanceControl.CAB_LEFT;
                    break;
                }
                case 1: {
                    AmbulanceControl ambulanceControl = AmbulanceControl.CAB_RIGHT;
                    break;
                }
                default: {
                    AmbulanceControl ambulanceControl = this.active(AmbulanceControl.SLIDER) ? AmbulanceControl.SLIDER : (this.active(AmbulanceControl.REAR_LEFT) ? AmbulanceControl.REAR_LEFT : (exitDoor = this.active(AmbulanceControl.REAR_RIGHT) ? AmbulanceControl.REAR_RIGHT : AmbulanceControl.SLIDER));
                }
            }
            if (!this.active(exitDoor)) {
                this.setActive(exitDoor, true);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 0.54f, 1.14f);
                if (passenger instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)passenger;
                    S2C_VehiclePanelGesturePacket.broadcast(serverPlayer, this, VehiclePanelGestureType.forAmbulanceControl(exitDoor), true, true, false, VehiclePanelGestureType.resolveAmbulancePanelTarget(exitDoor, exitDoor.entityBox(this), true));
                }
            }
        }
    }

    private boolean canReachControl(ServerPlayer player, AmbulanceControl part) {
        Optional hit;
        Vec3 eye = player.getEyePosition();
        if (player.getVehicle() == this) {
            eye = eye.subtract(0.0, (double)(1.0f - this.getProperties().getRiderScale()) * 0.75, 0.0);
        }
        double reach = Math.max(player.getAttributeValue((Attribute)ForgeMod.ENTITY_REACH.get()), player.getAttributeValue((Attribute)ForgeMod.BLOCK_REACH.get()));
        Vec3 end = eye.add(player.getLookAngle().scale(reach));
        BlockHitResult block = this.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        float yaw = this.getYRot() * ((float)Math.PI / 180);
        Vec3 a = eye.subtract(this.position()).yRot(yaw);
        Vec3 b = end.subtract(this.position()).yRot(yaw);
        AABB box = part == AmbulanceControl.STRETCHER && this.stretcherOut() ? part.dockEntityBox(this) : part.entityBox(this);
        AABB target = box.inflate(0.035);
        if (part.isPanel() || part.isDrawer()) {
            Matrix4f inverse = part.entityMotion(this, 1.0f).invert();
            a = AmbulanceEntity.transform(inverse, a);
            b = AmbulanceEntity.transform(inverse, b);
        }
        if ((hit = target.clip(a, b)).isEmpty() && !target.contains(a)) {
            return false;
        }
        return part.accessible(this, a, hit.orElse(a));
    }

    @Override
    public void setRemoved(Entity.RemovalReason reason) {
        if (this.level() != null && !this.level().isClientSide()) {
            if (this.activeDrawerByPlayer != null && !this.activeDrawerByPlayer.isEmpty()) {
                this.activeDrawerByPlayer.clear();
                this.refreshOpenDrawersMask();
            }
            if (this.pendingDrawerOpenByPlayer != null) {
                this.pendingDrawerOpenByPlayer.clear();
            }
            if (reason != Entity.RemovalReason.UNLOADED_TO_CHUNK) {
                this.clearHeadlightLightBlocks();
            }
        }
        super.setRemoved(reason);
    }

    private Vec3 localEye(Player player) {
        Vec3 eye = player.getEyePosition();
        if (player.getVehicle() == this) {
            eye = eye.subtract(0.0, (double)(1.0f - this.getProperties().getRiderScale()) * 0.75, 0.0);
        }
        return eye.subtract(this.position()).yRot(this.getYRot() * ((float)Math.PI / 180));
    }

    private void ensureDrawerProgressArrays() {
        if (this.prevDrawerProgress == null) {
            this.prevDrawerProgress = new float[AmbulanceControl.DRAWER_COUNT];
        }
        if (this.drawerProgress == null) {
            this.drawerProgress = new float[AmbulanceControl.DRAWER_COUNT];
        }
    }

    private Map<UUID, Integer> ensureActiveDrawers() {
        if (this.activeDrawerByPlayer == null) {
            this.activeDrawerByPlayer = new HashMap<UUID, Integer>();
        }
        return this.activeDrawerByPlayer;
    }

    private Map<UUID, Integer> ensurePendingDrawers() {
        if (this.pendingDrawerOpenByPlayer == null) {
            this.pendingDrawerOpenByPlayer = new HashMap<UUID, Integer>();
        }
        return this.pendingDrawerOpenByPlayer;
    }

    private void refreshOpenDrawersMask() {
        int mask = 0;
        if (this.activeDrawerByPlayer != null) {
            for (int idx : this.activeDrawerByPlayer.values()) {
                if (idx < 0 || idx >= AmbulanceControl.DRAWER_COUNT) continue;
                mask |= 1 << idx;
            }
        }
        this.entityData.set(OPEN_DRAWERS, mask);
    }

    private void pruneClosedDrawerViewers() {
        if (this.activeDrawerByPlayer == null || this.activeDrawerByPlayer.isEmpty() || this.level().getServer() == null) {
            return;
        }
        boolean changed = false;
        Iterator<Map.Entry<UUID, Integer>> it = this.activeDrawerByPlayer.entrySet().iterator();
        while (it.hasNext()) {
            StorageContainer container;
            AbstractContainerMenu abstractContainerMenu;
            Map.Entry<UUID, Integer> entry = it.next();
            ServerPlayer viewer = this.level().getServer().getPlayerList().getPlayer(entry.getKey());
            if (viewer != null && !viewer.isRemoved() && viewer.isAlive() && (abstractContainerMenu = viewer.containerMenu) instanceof StorageContainer && (container = (StorageContainer)abstractContainerMenu).getStorageInventory() == this) continue;
            it.remove();
            changed = true;
        }
        if (changed) {
            this.refreshOpenDrawersMask();
        }
    }

    public Vec3 headlightForwardVector() {
        float yawRad = this.getModifiedRotationYaw() * ((float)Math.PI / 180);
        return new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
    }

    public static List<LightAnchor> planHeadlightLightAnchors(Vec3 vehiclePos, Vec3 forward, double unobstructedDistance) {
        Vec3 origin = vehiclePos.add(forward.scale(2.75)).add(0.0, 1.05, 0.0);
        ArrayList<LightAnchor> anchors = new ArrayList<LightAnchor>(2);
        if (unobstructedDistance >= 0.8) {
            double nearDist = Math.min(3.0, unobstructedDistance);
            anchors.add(new LightAnchor(origin.add(forward.scale(nearDist)), 15));
        }
        if (unobstructedDistance >= 5.0) {
            double farDist = Math.min(7.0, unobstructedDistance);
            anchors.add(new LightAnchor(origin.add(forward.scale(farDist)), 12));
        }
        return anchors;
    }

    private void tickHeadlightLightBlocks() {
        boolean shouldProject;
        this.flushPendingLightCleanup();
        boolean bl = shouldProject = this.isAlive() && !this.isRemoved() && this.active(AmbulanceControl.HEADLIGHTS) && !(this.getVehicle() instanceof EntityJack);
        if (!shouldProject) {
            this.clearHeadlightLightBlocks();
            return;
        }
        List<BlockPos> tracked = this.activeLightPositions;
        if (this.lightUpdateCooldown > 0 && tracked != null && !tracked.isEmpty()) {
            --this.lightUpdateCooldown;
            return;
        }
        this.lightUpdateCooldown = 2;
        if (this.level().getChunkSource() == null) {
            return;
        }
        Vec3 forward = this.headlightForwardVector();
        Vec3 origin = this.position().add(forward.scale(2.75)).add(0.0, 1.05, 0.0);
        Vec3 maxEnd = origin.add(forward.scale(10.0));
        BlockHitResult hit = this.level().clip(new ClipContext(origin, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)this));
        double maxDist = hit.getType() != HitResult.Type.MISS ? Math.max(0.0, hit.getLocation().distanceTo(origin) - 0.6) : 10.0;
        ArrayList<BlockPos> desiredPositions = new ArrayList<BlockPos>(2);
        ArrayList<Integer> desiredLevels = new ArrayList<Integer>(2);
        Iterator<LightAnchor> iterator = AmbulanceEntity.planHeadlightLightAnchors(this.position(), forward, maxDist).iterator();
        while (true) {
            if (!iterator.hasNext()) {
                this.applyHeadlightLightBlocks(desiredPositions, desiredLevels);
                return;
            }
            LightAnchor anchor = iterator.next();
            BlockPos resolved = this.resolveReplaceableLightPos(anchor.point());
            if (resolved == null || desiredPositions.contains(resolved)) continue;
            desiredPositions.add(resolved);
            desiredLevels.add(anchor.level());
        }
    }

    private BlockPos resolveReplaceableLightPos(Vec3 point) {
        BlockPos base = BlockPos.containing((Position)point);
        if (this.canPlaceTrackedLightAt(base)) {
            return base;
        }
        BlockPos above = base.above();
        return this.canPlaceTrackedLightAt(above) ? above : null;
    }

    private boolean canPlaceTrackedLightAt(BlockPos pos) {
        if (!this.isChunkLoadedSafe(pos)) {
            return false;
        }
        BlockState state = this.level().getBlockState(pos);
        return state.isAir() || state.is(Blocks.LIGHT) && this.activeLightPositions != null && this.activeLightPositions.contains(pos);
    }

    private void applyHeadlightLightBlocks(List<BlockPos> desiredPositions, List<Integer> desiredLevels) {
        int i;
        List<BlockPos> currentPos = this.ensureActiveLightPositions();
        List<Integer> currentLvl = this.ensureActiveLightLevels();
        for (i = 0; i < currentPos.size(); ++i) {
            BlockPos oldPos = currentPos.get(i);
            if (desiredPositions.contains(oldPos)) continue;
            this.removeOwnedLightBlock(oldPos);
        }
        i = 0;
        while (true) {
            BlockState state;
            if (i >= desiredPositions.size()) {
                currentPos.clear();
                currentPos.addAll(desiredPositions);
                currentLvl.clear();
                currentLvl.addAll(desiredLevels);
                return;
            }
            BlockPos pos = desiredPositions.get(i);
            int targetLevel = desiredLevels.get(i);
            int existingIdx = currentPos.indexOf(pos);
            if (!(existingIdx >= 0 && currentLvl.get(existingIdx) == targetLevel && this.isChunkLoadedSafe(pos) && this.level().getBlockState(pos).is(Blocks.LIGHT) || !this.isChunkLoadedSafe(pos) || !(state = this.level().getBlockState(pos)).isAir() && !state.is(Blocks.LIGHT))) {
                this.level().setBlock(pos, (BlockState)Blocks.LIGHT.defaultBlockState().setValue((Property)LightBlock.LEVEL, (Comparable)Integer.valueOf(targetLevel)), 3);
            }
            ++i;
        }
    }

    public void clearHeadlightLightBlocks() {
        this.flushPendingLightCleanup();
        if (this.activeLightPositions != null) {
            for (BlockPos pos : this.activeLightPositions) {
                this.removeOwnedLightBlock(pos);
            }
        }
        this.clearTrackedLightLists();
        this.lightUpdateCooldown = 0;
    }

    private void flushPendingLightCleanup() {
        if (this.pendingCleanupLightPositions == null || this.pendingCleanupLightPositions.isEmpty()) {
            return;
        }
        if (this.level().getChunkSource() == null) {
            return;
        }
        int i = this.pendingCleanupLightPositions.size() - 1;
        while (i >= 0) {
            BlockPos pos = this.pendingCleanupLightPositions.get(i);
            if (this.isChunkLoadedSafe(pos)) {
                if (this.level().getBlockState(pos).is(Blocks.LIGHT)) {
                    this.level().removeBlock(pos, false);
                }
                this.pendingCleanupLightPositions.remove(i);
            }
            --i;
        }
        return;
    }

    private void removeOwnedLightBlock(BlockPos pos) {
        if (this.isChunkLoadedSafe(pos) && this.level().getBlockState(pos).is(Blocks.LIGHT)) {
            this.level().removeBlock(pos, false);
        }
    }

    private boolean isChunkLoadedSafe(BlockPos pos) {
        return this.level() != null && this.level().getChunkSource() != null && this.level().isLoaded(pos);
    }

    private void clearTrackedLightLists() {
        if (this.activeLightPositions != null) {
            this.activeLightPositions.clear();
        }
        if (this.activeLightLevels != null) {
            this.activeLightLevels.clear();
        }
    }

    private List<BlockPos> ensureActiveLightPositions() {
        if (this.activeLightPositions == null) {
            this.activeLightPositions = new ArrayList<BlockPos>(2);
        }
        return this.activeLightPositions;
    }

    private List<Integer> ensureActiveLightLevels() {
        if (this.activeLightLevels == null) {
            this.activeLightLevels = new ArrayList<Integer>(2);
        }
        return this.activeLightLevels;
    }

    private List<BlockPos> ensurePendingCleanup() {
        if (this.pendingCleanupLightPositions == null) {
            this.pendingCleanupLightPositions = new ArrayList<BlockPos>(2);
        }
        return this.pendingCleanupLightPositions;
    }

    private static Vec3 transform(Matrix4f matrix, Vec3 p) {
        Vector3f v = matrix.transformPosition((float)p.x, (float)p.y, (float)p.z, new Vector3f());
        return new Vec3((double)v.x, (double)v.y, (double)v.z);
    }

    private void handleIvStandControl(ServerPlayer player, boolean enabled) {
        boolean authorizedMedic;
        if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
            return;
        }
        if (this.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)this)) {
            return;
        }
        if (player.isPassenger() && (player.getVehicle() != this || this.getSeatTracker().getSeatIndex(player.getUUID()) != AmbulanceControl.ATTENDANT.seatIndex())) {
            return;
        }
        if (!this.hasVehicleLockAccess(player)) {
            player.displayClientMessage((Component)Component.literal((String)"[eGarages] Acest vehicul este incuiat!").withStyle(ChatFormatting.RED), true);
            return;
        }
        boolean bl = authorizedMedic = player.hasPermissions(2) || MedicalService.working((ServerPlayer)player, (MedicalRoster.Right)MedicalRoster.Right.TREAT) || MedicalService.working((ServerPlayer)player, (MedicalRoster.Right)MedicalRoster.Right.TRANSPORT);
        if (!authorizedMedic) {
            player.displayClientMessage((Component)Component.literal((String)"Trebuie sa fii medic in tura (sau admin) pentru trepiedul de transfuzii.").withStyle(ChatFormatting.RED), true);
            return;
        }
        long tick = this.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (data.contains(LAST_USE) && tick >= data.getLong(LAST_USE) && tick - data.getLong(LAST_USE) < 3L) {
            return;
        }
        if (!this.canReachControl(player, AmbulanceControl.IV_STAND)) {
            return;
        }
        if (!enabled) {
            if (!this.isIvStandInstalled()) {
                return;
            }
            ItemStack picked = IvStandItem.createStack((boolean)this.isIvStandHasBag(), (int)this.ivStandBloodTicks);
            if (!player.getInventory().add(picked)) {
                player.drop(picked, false);
            }
            this.setIvStandState(false, false, 0);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65f, 1.05f);
            player.displayClientMessage((Component)Component.literal((String)"Ai demontat trepiedul de transfuzii din ambulanta.").withStyle(ChatFormatting.AQUA), true);
            data.putLong(LAST_USE, tick);
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!this.isIvStandInstalled()) {
            int bagTicks;
            if (!held.is((Item)ModItems.TREPIED_TRANSFUZII.get())) {
                return;
            }
            boolean hasBag = IvStandItem.hasBloodBag((ItemStack)held);
            int n = bagTicks = hasBag ? IvStandItem.getBloodTicks((ItemStack)held) : 0;
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            this.setIvStandState(true, hasBag, bagTicks);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LANTERN_PLACE, SoundSource.PLAYERS, 0.7f, 1.05f);
            player.displayClientMessage((Component)Component.literal((String)(hasBag ? "Ai montat trepiedul cu punga de sange (" + BloodBagItem.getBloodPercent((int)bagTicks) + "%)." : "Ai montat trepiedul de transfuzii in ambulanta.")).withStyle(ChatFormatting.GREEN), true);
            data.putLong(LAST_USE, tick);
            return;
        }
        if (held.is((Item)ModItems.PUNGA_SANGE.get())) {
            if (this.isIvStandHasBag()) {
                player.displayClientMessage((Component)Component.literal((String)"Trepiedul din ambulanta are deja o punga de sange montata.").withStyle(ChatFormatting.YELLOW), true);
                data.putLong(LAST_USE, tick);
                return;
            }
            int bagTicks = BloodBagItem.getBloodTicks((ItemStack)held);
            if (bagTicks <= 0) {
                player.displayClientMessage((Component)Component.literal((String)"Aceasta punga de sange este goala.").withStyle(ChatFormatting.RED), true);
                data.putLong(LAST_USE, tick);
                return;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            this.setIvStandState(true, true, bagTicks);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.PLAYERS, 0.7f, 1.2f);
            player.displayClientMessage((Component)Component.literal((String)("Ai atasat punga de sange pe trepied (" + BloodBagItem.getBloodPercent((int)bagTicks) + "%).")).withStyle(ChatFormatting.GREEN), true);
            data.putLong(LAST_USE, tick);
            return;
        }
        if (held.isEmpty() && this.isIvStandHasBag()) {
            int remaining = this.ivStandBloodTicks;
            ItemStack removedBag = BloodBagItem.createWithTicks((int)remaining);
            if (!player.getInventory().add(removedBag)) {
                player.drop(removedBag, false);
            }
            this.setIvStandState(true, false, 0);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.1f);
            player.displayClientMessage((Component)Component.literal((String)("Ai scos punga de sange (" + BloodBagItem.getBloodPercent((int)remaining) + "%).")).withStyle(ChatFormatting.AQUA), true);
            data.putLong(LAST_USE, tick);
            return;
        }
        if (this.isIvStandHasBag()) {
            int pct = BloodBagItem.getBloodPercent((int)this.ivStandBloodTicks);
            player.displayClientMessage((Component)Component.literal((String)("Transfuzie: " + pct + "% | Mana goala: scoate punga | Shift+Click: demonteaza trepied")).withStyle(ChatFormatting.GRAY), true);
        } else {
            player.displayClientMessage((Component)Component.literal((String)"Trepied gol | Click cu Punga de Sange: ataseaza | Shift+Click: demonteaza").withStyle(ChatFormatting.GRAY), true);
        }
        data.putLong(LAST_USE, tick);
    }

    private void tickAmbulanceIvTransfusion() {
        if (!this.isIvStandInstalled() || !((Boolean)this.entityData.get(IV_STAND_HAS_BAG)).booleanValue() || this.ivStandBloodTicks <= 0) {
            if (((Boolean)this.entityData.get(IV_STAND_TRANSFUSING)).booleanValue()) {
                this.entityData.set(IV_STAND_TRANSFUSING, false);
            }
            return;
        }
        ServerPlayer patient = this.findDownedStretcherPatient();
        if (patient == null) {
            if (((Boolean)this.entityData.get(IV_STAND_TRANSFUSING)).booleanValue()) {
                this.entityData.set(IV_STAND_TRANSFUSING, false);
            }
            return;
        }
        if (!((Boolean)this.entityData.get(IV_STAND_TRANSFUSING)).booleanValue()) {
            this.entityData.set(IV_STAND_TRANSFUSING, true);
        }
        CompoundTag pData = patient.getPersistentData();
        boolean wasStabilized = pData.getBoolean("eutility.is_stabilized");
        int currentStab = pData.getInt("eutility.stabilization_time");
        if (!wasStabilized || this.tickCount % 20 == 0 && currentStab < 5) {
            pData.putBoolean("eutility.is_stabilized", true);
            pData.putInt("eutility.stabilization_time", Math.max(currentStab, 5));
            ModNetwork.sendToAllTracking(new S2C_SyncDownedState(patient), (Entity)patient);
            if (!wasStabilized) {
                patient.displayClientMessage((Component)Component.literal((String)"[Transfuzie IV] Sangerarea este stabilizata in ambulanta.").withStyle(ChatFormatting.GREEN), true);
            }
        }
        --this.ivStandBloodTicks;
        if (this.ivStandBloodTicks <= 0) {
            this.setIvStandState(true, false, 0);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.55f, 1.0f);
            for (Entity passenger : this.getPassengers()) {
                if (!(passenger instanceof ServerPlayer)) continue;
                ServerPlayer sp = (ServerPlayer)passenger;
                sp.displayClientMessage((Component)Component.literal((String)"[Transfuzie IV] Punga de sange s-a consumat.").withStyle(ChatFormatting.YELLOW), true);
            }
        } else if (this.ivStandBloodTicks % 20 == 0) {
            this.entityData.set(IV_STAND_BLOOD_TICKS, this.ivStandBloodTicks);
        }
    }

    @Nullable
    private ServerPlayer findDownedStretcherPatient() {
        ServerPlayer sp;
        int stretcherSeat = AmbulanceControl.STRETCHER.seatIndex();
        Iterator iterator = this.getPassengers().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                return null;
            }
            Entity passenger = (Entity)iterator.next();
            if (!(passenger instanceof ServerPlayer)) continue;
            sp = (ServerPlayer)passenger;
            if (this.getSeatTracker().getSeatIndex(sp.getUUID()) == stretcherSeat && DownedManager.isDowned((Player)sp)) break;
        }
        return sp;
    }

    public record LightAnchor(Vec3 point, int level) {
    }
}
