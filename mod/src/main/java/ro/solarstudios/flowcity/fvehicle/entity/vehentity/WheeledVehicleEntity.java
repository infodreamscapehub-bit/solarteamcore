package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.eVehicle;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.IWheelType;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Dacia_1310_v2_Entity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.item.TireRepairKitItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

public abstract class WheeledVehicleEntity
extends PoweredVehicleEntity {
    public static final int WHEEL_INTACT = 0;
    public static final int WHEEL_DEFLATED = 1;
    public static final int WHEEL_BURST = 2;
    public static final float DAMAGED_WHEEL_SPEED_FACTOR = 0.2f;
    protected static final String ROAD_WHEEL_SLOTS = "RoadWheelSlots";
    private static final EntityDataAccessor<CompoundTag> SLOTS = SynchedEntityData.defineId(WheeledVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.COMPOUND_TAG);
    private CompoundTag decodedState;
    private ItemStack[] decodedStacks;

    protected WheeledVehicleEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SLOTS, new CompoundTag());
    }

    @Override
    protected ItemStack getMenuWheel() {
        if (!this.hasServiceableWheels()) {
            return super.getMenuWheel();
        }
        return this.isWheelDamaged(0) || !this.canRecoverWheelParts() ? ItemStack.EMPTY : this.getWheelStack(0);
    }

    @Override
    protected void setMenuWheel(ItemStack stack) {
        if (!this.hasServiceableWheels()) {
            super.setMenuWheel(stack);
        } else {
            this.setWheelStack(0, stack);
        }
    }

    @Override
    protected void dropInstalledWheels() {
        if (!this.hasServiceableWheels()) {
            super.dropInstalledWheels();
            return;
        }
        int i = 0;
        while (true) {
            if (i >= this.wheelCount()) {
                this.setWheelStack(ItemStack.EMPTY);
                return;
            }
            if (this.canRecoverWheelParts() && this.hasWheel(i) && !this.isWheelDamaged(i)) {
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), this.getWheelStack(i).copy());
            }
            ++i;
        }
    }

    public abstract boolean hasVehicleLockAccess(ServerPlayer var1);

    public int wheelCount() {
        return this.getProperties().getWheels().size();
    }

    public boolean hasServiceableWheels() {
        return this.canChangeWheels() && this.wheelCount() > 0;
    }

    private CompoundTag wheelState() {
        return (CompoundTag)this.entityData.get(SLOTS);
    }

    public CompoundTag copyWheelState() {
        return this.wheelState().copy();
    }

    public void restoreWheelState(CompoundTag state) {
        this.entityData.set(SLOTS, state.copy());
        if (!state.isEmpty()) {
            ItemStack summary = ItemStack.EMPTY;
            for (int i = 0; i < this.wheelCount(); ++i) {
                ItemStack slot = this.getWheelStack(i);
                if (slot.isEmpty()) continue;
                summary = slot;
                break;
            }
            super.setWheelStack(summary.copy());
        }
        this.syncMenuWheel();
    }

    @Override
    public void setWheelStack(@Nullable ItemStack stack) {
        super.setWheelStack(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        this.entityData.set(SLOTS, new CompoundTag());
        this.syncMenuWheel();
    }

    public ItemStack getWheelStack(int i) {
        int count = this.wheelCount();
        if (i < 0 || i >= count) {
            return ItemStack.EMPTY;
        }
        CompoundTag state = this.wheelState();
        if (state.isEmpty()) {
            return super.getWheelStack();
        }
        if (state != this.decodedState || this.decodedStacks == null || this.decodedStacks.length != count) {
            this.decodedStacks = new ItemStack[count];
            for (int j = 0; j < count; ++j) {
                this.decodedStacks[j] = ItemStack.of((CompoundTag)state.getCompound(Integer.toString(j)));
            }
            this.decodedState = state;
        }
        return this.decodedStacks[i];
    }

    private CompoundTag editableSlots() {
        if (!this.wheelState().isEmpty()) {
            return this.copyWheelState();
        }
        CompoundTag state = new CompoundTag();
        state.putBoolean("Individual", true);
        ItemStack original = super.getWheelStack();
        if (!original.isEmpty()) {
            for (int i = 0; i < this.wheelCount(); ++i) {
                state.put(Integer.toString(i), (Tag)original.save(new CompoundTag()));
            }
        }
        return state;
    }

    public void setWheelStack(int i, @Nullable ItemStack stack) {
        if (i < 0 || i >= this.wheelCount()) {
            return;
        }
        CompoundTag state = this.editableSlots();
        String key = Integer.toString(i);
        if (stack == null || stack.isEmpty()) {
            state.remove(key);
        } else {
            state.put(key, (Tag)stack.copyWithCount(1).save(new CompoundTag()));
        }
        state.remove("damage" + i);
        this.restoreWheelState(state);
    }

    public boolean hasWheel(int i) {
        return !this.getWheelStack(i).isEmpty();
    }

    public int getWheelDamageState(int i) {
        return Mth.clamp((int)this.wheelState().getByte("damage" + i), (int)0, (int)2);
    }

    public void setWheelDamageState(int i, int value) {
        if (!this.hasWheel(i)) {
            return;
        }
        int next = Mth.clamp((int)value, (int)0, (int)2);
        if (next == this.getWheelDamageState(i)) {
            return;
        }
        CompoundTag state = this.editableSlots();
        if (next == 0) {
            state.remove("damage" + i);
        } else {
            state.putByte("damage" + i, (byte)next);
        }
        this.entityData.set(SLOTS, state);
        this.syncMenuWheel();
    }

    public boolean isWheelDamaged(int i) {
        return this.getWheelDamageState(i) != 0;
    }

    public boolean hasDamagedWheels() {
        return !this.wheelState().isEmpty() && this.getDamagedWheelCount() > 0;
    }

    public int getDamagedWheelCount() {
        int n = 0;
        int i = 0;
        while (i < this.wheelCount()) {
            if (this.isWheelDamaged(i)) {
                ++n;
            }
            ++i;
        }
        return n;
    }

    public int getInstalledWheelCount() {
        if (this.wheelState().isEmpty()) {
            return this.hasWheelStack() ? this.wheelCount() : 0;
        }
        int n = 0;
        int i = 0;
        while (i < this.wheelCount()) {
            if (this.hasWheel(i)) {
                ++n;
            }
            ++i;
        }
        return n;
    }

    public boolean hasAllWheelsInstalled() {
        return this.getInstalledWheelCount() == this.wheelCount();
    }

    public int damageWheel(int i) {
        this.setWheelDamageState(i, Math.min(this.getWheelDamageState(i) + 1, 1));
        return this.getWheelDamageState(i);
    }

    @Override
    public boolean canDrive() {
        return super.canDrive() && (!this.canChangeWheels() || this.hasAllWheelsInstalled());
    }

    @Override
    public float getActualMaxSpeed() {
        return super.getActualMaxSpeed() * (this.hasDamagedWheels() ? 0.2f : 1.0f);
    }

    @Override
    protected float getModifiedAccelerationSpeed() {
        return super.getModifiedAccelerationSpeed() * (this.hasDamagedWheels() ? 0.35f : 1.0f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(ROAD_WHEEL_SLOTS, 10)) {
            this.restoreWheelState(tag.getCompound(ROAD_WHEEL_SLOTS));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!this.wheelState().isEmpty()) {
            tag.put(ROAD_WHEEL_SLOTS, (Tag)this.copyWheelState());
        }
    }

    public Vec3 localHub(int i) {
        Wheel wheel = this.getProperties().getWheels().get(i);
        PartPosition body = this.getProperties().getBodyPosition();
        double x = (wheel.getOffsetX() + wheel.getWidth() * wheel.getScaleX() / 2.0f) * (float)wheel.getSide().getOffset();
        return new Vec3(x, (double)(wheel.getOffsetY() + this.getProperties().getWheelOffset()), (double)wheel.getOffsetZ()).scale(body.getScale() / 16.0).add(body.getX(), body.getY(), body.getZ());
    }

    public Vec3 getWheelWorldPos(int i) {
        return this.localHub(i).yRot(-this.getModifiedRotationYaw() * ((float)Math.PI / 180)).add(this.position());
    }

    public AABB wheelBounds(int i) {
        Wheel wheel = this.getProperties().getWheels().get(i);
        double scale = this.getProperties().getBodyPosition().getScale() / 16.0;
        Vec3 center = this.localHub(i);
        return AABB.ofSize((Vec3)center, (double)Math.max(0.26, ((double)(wheel.getWidth() * wheel.getScaleX()) + 1.5) * scale), (double)Math.max(0.32, 8.5 * (double)wheel.getScaleY() * scale), (double)Math.max(0.32, 8.5 * (double)wheel.getScaleZ() * scale));
    }

    public boolean isHoldingWheelServiceTool(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (main.is((Item)ModItems.WRENCH.get()) || off.is((Item)ModItems.WRENCH.get())) {
            return true;
        }
        if (main.getItem() instanceof WheelItem || off.getItem() instanceof WheelItem) {
            return true;
        }
        if (main.getItem() instanceof TireRepairKitItem || off.getItem() instanceof TireRepairKitItem) {
            return true;
        }
        return TireRepairKitEntity.findCarriedBy(player) != null;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!player.isCrouching() && !(this.getVehicle() instanceof EntityJack) && this.hasServiceableWheels() && this.isHoldingWheelServiceTool(player)) {
            if (!this.level().isClientSide() && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                if (hand == InteractionHand.MAIN_HAND) {
                    serverPlayer.displayClientMessage((Component)Component.literal((String)"Tinteste direct roata pentru a folosi cheia sau kitul de reparatie.").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return super.interact(player, hand);
    }

    public static Vec3 serviceRayEnd(Player player) {
        Vec3 start = player.getEyePosition();
        double reach = player.getAttributeValue((Attribute)ForgeMod.ENTITY_REACH.get());
        Vec3 end = start.add(player.getLookAngle().scale(reach));
        return player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player)).getLocation();
    }

    public void serviceWheel(ServerPlayer player, int slot, boolean install) {
        InteractionHand tool;
        if (this.isRemoved() || player.level() != this.level() || player.isSpectator() || !player.isAlive() || player.isPassenger() || !this.isAlive() || !this.hasServiceableWheels() || slot < 0 || slot >= this.wheelCount() || this.getPersistentData().getBoolean("IsTestDrive") || this.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)this) || !this.hasVehicleLockAccess(player)) {
            return;
        }
        CompoundTag flags = player.getPersistentData();
        if (flags.getBoolean("eutility.is_downed") || flags.getBoolean("eutility.is_handcuffed") || flags.getBoolean("eutility.handcuffed")) {
            return;
        }
        InteractionHand interactionHand = tool = player.getMainHandItem().is((Item)ModItems.WRENCH.get()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (!player.getItemInHand(tool).is((Item)ModItems.WRENCH.get())) {
            return;
        }
        ItemStack part = player.getItemInHand(tool == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (install != (!part.isEmpty() && part.getItem() instanceof WheelItem)) {
            return;
        }
        WheelHit target = this.traceWheel(player.getEyePosition(), WheeledVehicleEntity.serviceRayEnd((Player)player), false);
        if (target == null || target.slot() != slot) {
            return;
        }
        long now = this.level().getGameTime();
        if (flags.contains("LastRoadWheelService") && flags.getLong("LastRoadWheelService") == now) {
            return;
        }
        boolean damaged = this.isWheelDamaged(slot);
        ItemStack returned = this.exchangeWheel(slot, install ? part : ItemStack.EMPTY, player.isCreative());
        if (returned == null) {
            String message = install ? "Roata montata este deja de acest tip si in stare buna." : "Aici lipseste o roata. Tine roata de schimb in cealalta mana.";
            player.displayClientMessage((Component)Component.literal((String)message), true);
            return;
        }
        flags.putLong("LastRoadWheelService", now);
        if (!returned.isEmpty() && !player.getInventory().add(returned)) {
            player.drop(returned, false);
        }
        this.syncCustomStateToGarage(player);
        Vec3 hub = this.getWheelWorldPos(slot);
        this.level().playSound(null, hub.x, hub.y, hub.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.85f, install ? 1.05f : 0.85f);
        player.serverLevel().sendParticles((ParticleOptions)(install ? ParticleTypes.HAPPY_VILLAGER : (damaged ? ParticleTypes.SMOKE : ParticleTypes.CLOUD)), hub.x, hub.y, hub.z, 8, 0.14, 0.12, 0.14, 0.03);
        player.swing(tool, true);
        Object message = install ? "Roata montata." : "Roata demontata.";
        int missing = this.wheelCount() - this.getInstalledWheelCount();
        if (missing > 0) {
            message = (String)message + " Mai ai de montat " + missing + (missing == 1 ? " roata." : " roti.");
        } else if (this.hasDamagedWheels()) {
            message = (String)message + " Mai sunt roti avariate.";
        } else if (damaged) {
            message = (String)message + " Viteza normala a fost restabilita.";
        }
        player.displayClientMessage((Component)Component.literal((String)message), true);
    }

    @Nullable
    private ItemStack exchangeWheel(int slot, ItemStack replacement, boolean creative) {
        if (slot < 0 || slot >= this.wheelCount()) {
            return null;
        }
        ItemStack existing = this.getWheelStack(slot);
        boolean damaged = this.isWheelDamaged(slot);
        if (replacement.isEmpty() && existing.isEmpty()) {
            return null;
        }
        if (!damaged && ItemStack.isSameItemSameTags((ItemStack)existing, (ItemStack)replacement)) {
            return null;
        }
        ItemStack returned = !creative && !damaged && this.canRecoverWheelParts() ? existing.copyWithCount(1) : ItemStack.EMPTY;
        CompoundTag previousSlots = this.wheelState();
        ItemStack previousSummary = this.getWheelStack();
        try {
            this.setWheelStack(slot, replacement);
        }
        catch (RuntimeException ex) {
            super.setWheelStack(previousSummary);
            this.entityData.set(SLOTS, previousSlots);
            this.syncMenuWheel();
            throw ex;
        }
        if (!creative && !replacement.isEmpty()) {
            replacement.shrink(1);
        }
        return returned;
    }

    private boolean canRecoverWheelParts() {
        return !this.getPersistentData().getBoolean("IsJobVehicle") && !this.getPersistentData().getBoolean("IsFarmerMachinery") && !this.getPersistentData().getBoolean("IsTestDrive");
    }

    public WheelHit traceWheel(Vec3 start, Vec3 end, boolean installedOnly) {
        float yaw = this.getModifiedRotationYaw() * ((float)Math.PI / 180);
        Vec3 localStart = start.subtract(this.position()).yRot(yaw);
        Vec3 localEnd = end.subtract(this.position()).yRot(yaw);
        int nearest = -1;
        double distance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < this.wheelCount(); ++i) {
            Optional hit;
            if (installedOnly && !this.hasWheel(i)) continue;
            AABB bounds = this.wheelBounds(i);
            Optional optional = hit = bounds.contains(localStart) ? Optional.of(localStart) : bounds.clip(localStart, localEnd);
            if (!hit.isPresent() || !(localStart.distanceToSqr((Vec3)hit.get()) < distance)) continue;
            distance = localStart.distanceToSqr((Vec3)hit.get());
            nearest = i;
        }
        return nearest < 0 ? null : new WheelHit(nearest, distance);
    }

    @Override
    public Optional<IWheelType> getWheelType() {
        float roadSum = 0.0f;
        float dirtSum = 0.0f;
        float snowSum = 0.0f;
        int count = 0;
        if (this.wheelState().isEmpty()) {
            return super.getWheelType();
        }
        IWheelType singleRef = null;
        boolean allSame = true;
        for (int i = 0; i < this.wheelCount(); ++i) {
            Optional<IWheelType> typeOpt = IWheelType.fromStack(this.getWheelStack(i));
            if (!typeOpt.isPresent()) continue;
            IWheelType wt = typeOpt.get();
            if (singleRef == null) {
                singleRef = wt;
            } else if (singleRef != wt) {
                allSame = false;
            }
            roadSum += wt.getRoadMultiplier();
            dirtSum += wt.getDirtMultiplier();
            snowSum += wt.getSnowMultiplier();
            ++count;
        }
        if (count == 0) {
            return Optional.empty();
        }
        if (allSame) {
            return Optional.of(singleRef);
        }
        final float avgRoad = roadSum / (float)count;
        final float avgDirt = dirtSum / (float)count;
        final float avgSnow = snowSum / (float)count;
        return Optional.of(new IWheelType(){

            @Override
            public float getRoadMultiplier() {
                return avgRoad;
            }

            @Override
            public float getDirtMultiplier() {
                return avgDirt;
            }

            @Override
            public float getSnowMultiplier() {
                return avgSnow;
            }
        });
    }

    public void syncCustomStateToGarage(@Nullable ServerPlayer actingPlayer) {
        if (this.level().isClientSide() || !this.canRecoverWheelParts() || !this.getPersistentData().hasUUID("GarageId")) {
            return;
        }
        try {
            GarageManager.saveVehicleTuning((ServerPlayer)actingPlayer, (Entity)this);
        }
        catch (RuntimeException ex) {
            eVehicle.LOGGER.error("Could not save vehicle {} tuning to its garage", this.getUUID(), ex);
        }
    }

    @Override
    public void onUpdateVehicle() {
        super.onUpdateVehicle();
        if (!this.level().isClientSide() && this.hasServiceableWheels() && !this.hasAllWheelsInstalled()) {
            LivingEntity livingEntity;
            this.currentSpeed = 0.0f;
            if (!(this instanceof Dacia_1310_v2_Entity) && this.tickCount % 45 == 0 && (livingEntity = this.getControllingPassenger()) instanceof ServerPlayer) {
                ServerPlayer driver = (ServerPlayer)livingEntity;
                if (this.getAcceleration() == PoweredVehicleEntity.AccelerationDirection.FORWARD || this.getAcceleration() == PoweredVehicleEntity.AccelerationDirection.REVERSE) {
                    driver.displayClientMessage((Component)Component.literal((String)"Lipsesc roti! Monteaza toate rotile pentru a pleca de pe loc.").withStyle(ChatFormatting.RED), true);
                }
            }
        }
        if (this.hasWheelStack() && this.hasDamagedWheels()) {
            Level level;
            float maxForward = this.getActualMaxSpeed();
            float maxReverse = Math.max(2.6f, maxForward * 0.65f);
            if (this.currentSpeed > maxForward) {
                this.currentSpeed = Math.max(maxForward, this.currentSpeed - 1.5f);
            } else if (this.currentSpeed < -maxReverse) {
                this.currentSpeed = Math.min(-maxReverse, this.currentSpeed + 1.5f);
            }
            if (!this.level().isClientSide() && (level = this.level()) instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                if (Math.abs(this.currentSpeed) > 1.8f && this.tickCount % 3 == 0) {
                    for (int i = 0; i < this.wheelCount(); ++i) {
                        if (!this.hasWheel(i) || !this.isWheelDamaged(i)) continue;
                        Vec3 rimContact = this.getWheelWorldPos(i).add(0.0, -0.35, 0.0);
                        serverLevel.sendParticles((ParticleOptions)ParticleTypes.CRIT, rimContact.x, rimContact.y, rimContact.z, 2, 0.08, 0.04, 0.08, 0.12);
                        if (this.tickCount % 9 != 0) continue;
                        serverLevel.playSound(null, rimContact.x, rimContact.y, rimContact.z, SoundEvents.GRINDSTONE_USE, SoundSource.NEUTRAL, 0.22f, 1.55f + this.random.nextFloat() * 0.25f);
                    }
                }
            }
        }
    }

    public record WheelHit(int slot, double distanceSquared) {
    }
}
