package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.audio.SportExhaustProfile;
import ro.solarstudios.flowcity.fvehicle.block.VehicleCrateBlock;
import ro.solarstudios.flowcity.fvehicle.client.VehicleHelper;
import ro.solarstudios.flowcity.fvehicle.client.audio.MovingSoundSiren;
import ro.solarstudios.flowcity.fvehicle.common.ItemLookup;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.common.SurfaceHelper;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.entity.EngineType;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineTier;
import ro.solarstudios.flowcity.fvehicle.entity.IWheelType;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.inventory.container.EditVehicleContainer;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.item.JerryCanItem;
import ro.solarstudios.flowcity.fvehicle.item.SpoilerItem;
import ro.solarstudios.flowcity.fvehicle.item.SteeringWheelItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAccelerating;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageHorn;
import ro.solarstudios.flowcity.fvehicle.network.message.MessagePower;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTurnAngle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTurnDirection;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTankTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.CommonUtils;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import ro.solarstudios.flowcity.fvehicle.compat.FactionGarageManager;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.fvehicle.compat.VehicleData;
import ro.solarstudios.flowcity.fvehicle.compat.BattlepassManager;

public abstract class PoweredVehicleEntity
extends VehicleEntity
implements ContainerListener,
MenuProvider,
IStorage {
    protected static final EntityDataAccessor<Float> CURRENT_SPEED = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Float> MAX_SPEED = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Float> ACCELERATION_SPEED = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> TURN_DIRECTION = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Float> TARGET_TURN_ANGLE = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> TURN_SENSITIVITY = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> MAX_TURN_ANGLE = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> ACCELERATION_DIRECTION = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> HORN = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Boolean> SIREN = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Boolean> REQUIRES_FUEL = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Float> CURRENT_FUEL = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Float> FUEL_CAPACITY = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Boolean> NEEDS_KEY = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<ItemStack> KEY_STACK = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.ITEM_STACK);
    protected static final EntityDataAccessor<ItemStack> ENGINE_STACK = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.ITEM_STACK);
    protected static final EntityDataAccessor<ItemStack> WHEEL_STACK = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.ITEM_STACK);
    protected static final EntityDataAccessor<ItemStack> STEERING_WHEEL_STACK = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.ITEM_STACK);
    protected static final EntityDataAccessor<ItemStack> SPOILER_STACK = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.ITEM_STACK);
    protected static final EntityDataAccessor<ItemStack> HORN_STACK = SynchedEntityData.defineId(PoweredVehicleEntity.class, (EntityDataSerializer)EntityDataSerializers.ITEM_STACK);
    public static final float KMH_TO_BPS = 0.2777778f;
    public float prevCurrentSpeed;
    public float currentSpeed;
    public float speedMultiplier;
    public boolean boosting;
    public int boostTimer;
    public boolean launching;
    public int launchingTimer;
    public boolean disableFallDamage;
    public float fuelConsumption = 0.25f;
    protected boolean charging;
    protected AccelerationDirection prevAcceleration;
    public int hornCooldown = 0;
    public boolean prevHornPressed = false;
    @OnlyIn(value=Dist.CLIENT)
    private MovingSoundSiren sirenSound;
    protected double[] wheelPositions;
    protected boolean wheelsOnGround = true;
    public float turnAngle;
    public float prevTurnAngle;
    public float deltaYaw;
    public float wheelAngle;
    public float prevWheelAngle;
    @OnlyIn(value=Dist.CLIENT)
    public float targetWheelAngle;
    @OnlyIn(value=Dist.CLIENT)
    public float renderWheelAngle;
    @OnlyIn(value=Dist.CLIENT)
    public float prevRenderWheelAngle;
    @OnlyIn(value=Dist.CLIENT)
    public int wheelieCount;
    @OnlyIn(value=Dist.CLIENT)
    public int prevWheelieCount;
    public float vehicleMotionX;
    public float vehicleMotionY;
    public float vehicleMotionZ;
    private UUID owner;
    private SimpleContainer vehicleInventory;
    private boolean syncingMenuWheel;
    private FuelPortType fuelPortType;
    private boolean fueling;
    protected StorageInventory trunkInventory;

    protected PoweredVehicleEntity(EntityType<?> entityType, Level worldIn) {
        super(entityType, worldIn);
        this.setMaxUpStep(1.0f);
    }

    public PoweredVehicleEntity(EntityType<?> entityType, Level worldIn, double posX, double posY, double posZ) {
        this(entityType, worldIn);
        this.setPos(posX, posY, posZ);
    }

    @Override
    public void defineSynchedData() {
        String path;
        super.defineSynchedData();
        this.entityData.define(CURRENT_SPEED, Float.valueOf(0.0f));
        this.entityData.define(MAX_SPEED, Float.valueOf(10.0f));
        float defaultAcc = 1.8f;
        String className = this.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        ResourceLocation regLoc = ForgeRegistries.ENTITY_TYPES.getKey(this.getType());
        String string = path = regLoc != null ? regLoc.getPath().toLowerCase(Locale.ROOT) : "";
        if (className.contains("formula1") || path.contains("amg") || className.contains("sport") || path.contains("formula") || path.contains("mercedes_amg")) {
            defaultAcc = 2.0f;
        } else if (className.contains("brabus") || className.contains("bmwm3") || className.contains("gclass") || className.contains("ravex") || path.contains("brabus") || path.contains("m3") || path.contains("gclass") || path.contains("ravex")) {
            defaultAcc = 1.8f;
        } else if (className.contains("duster") || className.contains("jeep") || className.contains("offroader") || className.contains("atv") || path.contains("duster") || path.contains("jeep") || path.contains("off_roader") || path.contains("atv")) {
            defaultAcc = 1.6f;
        } else if (className.contains("logan") || className.contains("fiat") || className.contains("golf") || className.contains("minicoper") || className.contains("smartcar") || path.contains("logan") || path.contains("fiat") || path.contains("golf") || path.contains("smart") || path.contains("coper")) {
            defaultAcc = 1.4f;
        } else if (className.contains("duba") || className.contains("bus") || className.contains("van") || path.contains("duba") || path.contains("bus") || path.contains("van")) {
            defaultAcc = 1.2f;
        } else if (className.contains("tractor") || className.contains("mower") || path.contains("tractor") || path.contains("mower")) {
            defaultAcc = 0.8f;
        }
        this.entityData.define(ACCELERATION_SPEED, Float.valueOf(defaultAcc));
        this.entityData.define(POWER, Float.valueOf(1.0f));
        this.entityData.define(TURN_DIRECTION, TurnDirection.FORWARD.ordinal());
        this.entityData.define(TARGET_TURN_ANGLE, Float.valueOf(0.0f));
        this.entityData.define(TURN_SENSITIVITY, 6);
        this.entityData.define(MAX_TURN_ANGLE, 35);
        this.entityData.define(ACCELERATION_DIRECTION, AccelerationDirection.NONE.ordinal());
        this.entityData.define(HORN, false);
        this.entityData.define(SIREN, false);
        this.entityData.define(REQUIRES_FUEL, ((Boolean)Config.SERVER.fuelEnabled.get()));
        this.entityData.define(CURRENT_FUEL, Float.valueOf(0.0f));
        this.entityData.define(FUEL_CAPACITY, Float.valueOf(15000.0f));
        this.entityData.define(NEEDS_KEY, false);
        this.entityData.define(KEY_STACK, ItemStack.EMPTY);
        this.entityData.define(ENGINE_STACK, ItemStack.EMPTY);
        this.entityData.define(WHEEL_STACK, ItemStack.EMPTY);
        this.entityData.define(STEERING_WHEEL_STACK, ItemStack.EMPTY);
        this.entityData.define(SPOILER_STACK, ItemStack.EMPTY);
        this.entityData.define(HORN_STACK, ItemStack.EMPTY);
        List<Wheel> wheels = this.getProperties().getWheels();
        if (wheels != null && wheels.size() > 0) {
            this.wheelPositions = new double[wheels.size() * 3];
        }
    }

    public abstract SoundEvent getEngineSound();

    /**
     * Sunetul de motor folosit efectiv. Profilele noi (EngineSounds) sunt dezactivate la cererea jucatorilor:
     * se foloseste sunetul original al vehiculului. Pentru a le reactiva, returneaza EngineSounds.forVehicle(this)
     * cand nu e null.
     */
    public SoundEvent resolveEngineSound() {
        return this.getEngineSound();
    }

    @Nullable
    public SportExhaustProfile getSportExhaustProfile() {
        return null;
    }

    public SoundEvent getHornSound() {
        ItemStack hornStack = this.getHornStack();
        if (!hornStack.isEmpty() && hornStack.getItem() instanceof HornItem) {
            return ((HornItem)hornStack.getItem()).getSound();
        }
        return (SoundEvent)ModSounds.ENTITY_VEHICLE_HORN.get();
    }

    public boolean canOperateSiren(Player player) {
        return player != null && player.getVehicle() == this;
    }

    public void setSirenFromToggle(boolean activated) {
        this.setSiren(activated);
    }

    @Nullable
    public SoundEvent getSirenSound() {
        return null;
    }

    public void playFuelPortOpenSound() {
        if (!this.fueling) {
            this.fuelPortType.playOpenSound();
            this.fueling = true;
        }
    }

    public void playFuelPortCloseSound() {
        if (this.fueling) {
            this.fuelPortType.playCloseSound();
            this.fueling = false;
        }
    }

    public float getMinEnginePitch() {
        return 0.5f;
    }

    public float getMaxEnginePitch() {
        return 1.2f;
    }

    public boolean isPickable() {
        return true;
    }

    @Override
    public void onClientInit() {
        super.onClientInit();
        this.setFuelPortType(FuelPortType.DEFAULT);
    }

    protected void setFuelPortType(FuelPortType fuelPortType) {
        this.fuelPortType = fuelPortType;
    }

    public void fuelVehicle(Player player, InteractionHand hand) {
        if (((Optional)ModDataKeys.GAS_PUMP.getValue(player)).isPresent()) {
            BlockPos pos = (BlockPos)((Optional)ModDataKeys.GAS_PUMP.getValue(player)).get();
            BlockEntity tileEntity = this.level().getBlockEntity(pos);
            if (!(tileEntity instanceof GasPumpTileEntity)) {
                return;
            }
            GasPumpTileEntity gasPump = (GasPumpTileEntity)tileEntity;
            tileEntity = this.level().getBlockEntity(pos.below());
            if (!(tileEntity instanceof GasPumpTankTileEntity)) {
                return;
            }
            GasPumpTankTileEntity gasPumpTank = (GasPumpTankTileEntity)tileEntity;
            FluidTank tank = gasPumpTank.getFluidTank();
            FluidStack stack = tank.getFluid();
            if (stack.isEmpty() || !((List)Config.SERVER.validFuels.get()).contains(ForgeRegistries.FLUIDS.getKey(stack.getFluid()).toString())) {
                return;
            }
            double pricePerLiter = gasPump.getFuelPrice();
            double pricePerMB = pricePerLiter / 1000.0;
            double availableMoney = gasPump.getDepositedMoney();
            int affordableMB = (int)Math.floor(availableMoney / pricePerMB);
            if (affordableMB <= 0) {
                gasPump.setFuelingEntity(null);
                player.level().playSound(null, pos, (SoundEvent)ModSounds.BLOCK_GAS_PUMP_NOZZLE_PUT_DOWN.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cSold insuficient in pompa pentru a alimenta!"));
                return;
            }
            int spaceInVehicle = (int)Math.ceil(this.getFuelCapacity() - this.getCurrentFuel());
            if (spaceInVehicle <= 0) {
                return;
            }
            int amountToFuel = Math.min(200, affordableMB);
            if ((amountToFuel = Math.min(amountToFuel, spaceInVehicle)) <= 0) {
                return;
            }
            if (!gasPump.isInfinite()) {
                stack = tank.drain(amountToFuel, IFluidHandler.FluidAction.EXECUTE);
                if (stack.isEmpty()) {
                    return;
                }
                amountToFuel = stack.getAmount();
            }
            double actualCost = (double)amountToFuel * pricePerMB;
            gasPump.setDepositedMoney(gasPump.getDepositedMoney() - actualCost);
            gasPump.setAccumulatedEarnings(gasPump.getAccumulatedEarnings() + actualCost);
            gasPump.syncToClient();
            this.addFuel(amountToFuel);
            if (player instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)player;
                try {
                    int liters = (int)Math.max(1.0, (double)amountToFuel / 1000.0);
                    BattlepassManager.onJobAction((ServerPlayer)sp, (String)"fvehicle", (String)"REFUEL", (String)"liters", (int)0, (int)liters);
                    BattlepassManager.onJobAction((ServerPlayer)sp, (String)"custom", (String)"REFUEL", (String)"liters", (int)0, (int)liters);
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof JerryCanItem)) {
            return;
        }
        JerryCanItem jerryCan = (JerryCanItem)stack.getItem();
        var optional = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
        if (!optional.isPresent()) {
            return;
        }
        IFluidHandlerItem handler = (IFluidHandlerItem)optional.get();
        FluidStack fluidStack = handler.getFluidInTank(0);
        if (!fluidStack.isEmpty() && ((List)Config.SERVER.validFuels.get()).contains(ForgeRegistries.FLUIDS.getKey(fluidStack.getFluid()).toString())) {
            int transferAmount = Math.min(handler.getFluidInTank(0).getAmount(), jerryCan.getFillRate());
            transferAmount = (int)Math.min(Math.floor(this.getFuelCapacity() - this.getCurrentFuel()), (double)transferAmount);
            handler.drain(transferAmount, IFluidHandler.FluidAction.EXECUTE);
            this.addFuel(transferAmount);
            return;
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!this.level().isClientSide) {
            if (this.owner == null) {
                this.owner = player.getUUID();
            }
            if (stack.getItem() == ModItems.KEY1.get()) {
                if (!this.owner.equals(player.getUUID())) {
                    CommonUtils.sendInfoMessage(player, "vehicle.status.invalid_owner");
                    return InteractionResult.FAIL;
                }
                if (!this.isLockable()) {
                    CommonUtils.sendInfoMessage(player, "vehicle.status.not_lockable");
                    return InteractionResult.FAIL;
                }
                CompoundTag tag = CommonUtils.getOrCreateStackTag(stack);
                if (!tag.hasUUID("VehicleId") || this.getUUID().equals(tag.getUUID("VehicleId"))) {
                    tag.putUUID("VehicleId", this.getUUID());
                    if (!this.isKeyNeeded()) {
                        this.setKeyNeeded(true);
                        CommonUtils.sendInfoMessage(player, "vehicle.status.key_added");
                    } else {
                        CommonUtils.sendInfoMessage(player, "vehicle.status.key_created");
                    }
                    return InteractionResult.SUCCESS;
                }
            } else if (stack.getItem() == ModItems.WRENCH.get() && this.getVehicle() instanceof EntityJack) {
                if (!this.supportsEditInventory()) {
                    return InteractionResult.PASS;
                }
                if (player.getUUID().equals(this.owner)) {
                    this.openEditInventory(player);
                } else {
                    CommonUtils.sendInfoMessage(player, "vehicle.status.invalid_owner");
                }
                return InteractionResult.SUCCESS;
            }
        }
        if (!player.isCrouching() && !(this.getVehicle() instanceof EntityJack) && (Integer)ModDataKeys.TRAILER.getValue(player) == -1 && this.shouldPreventMountWhileFueling(player)) {
            if (!this.level().isClientSide && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                if (hand == InteractionHand.MAIN_HAND) {
                    serverPlayer.displayClientMessage((Component)Component.literal((String)"Tinteste spre capacul rezervorului pentru a alimenta.").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return super.interact(player, hand);
    }

    public static boolean isFilledJerryCan(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof JerryCanItem)) {
            return false;
        }
        var optional = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
        if (optional.isEmpty()) {
            return false;
        }
        FluidStack fluidStack = ((IFluidHandlerItem)optional.get()).getFluidInTank(0);
        if (fluidStack.isEmpty()) {
            return false;
        }
        ResourceLocation fluidKey = ForgeRegistries.FLUIDS.getKey(fluidStack.getFluid());
        return fluidKey != null && ((List)Config.SERVER.validFuels.get()).contains(fluidKey.toString());
    }

    public static boolean hasAnyFuelSource(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        if (((Optional)ModDataKeys.GAS_PUMP.getValue(player)).isPresent()) {
            return true;
        }
        return PoweredVehicleEntity.isFilledJerryCan(player.getMainHandItem()) || PoweredVehicleEntity.isFilledJerryCan(player.getOffhandItem());
    }

    public boolean shouldPreventMountWhileFueling(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        if (((Optional)ModDataKeys.GAS_PUMP.getValue(player)).isPresent()) {
            return true;
        }
        return this.requiresFuel() && PoweredVehicleEntity.isFilledJerryCan(player.getMainHandItem());
    }

    @Override
    public void onUpdateVehicle() {
        VehicleProperties properties;
        boolean isRemoteObserver;
        this.prevCurrentSpeed = this.currentSpeed;
        this.prevTurnAngle = this.turnAngle;
        this.prevWheelAngle = this.wheelAngle;
        if (this.level().isClientSide) {
            this.onClientUpdate();
        } else {
            if (this.getPassengers().isEmpty() && this.onGround()) {
                Vec3 velocity = this.getDeltaMovement();
                if (Math.abs(velocity.x) < 0.01 && Math.abs(velocity.z) < 0.01 && (double)Math.abs(this.vehicleMotionX) < 0.01 && (double)Math.abs(this.vehicleMotionZ) < 0.01) {
                    this.setDeltaMovement(Vec3.ZERO);
                    this.vehicleMotionX = 0.0f;
                    this.vehicleMotionY = 0.0f;
                    this.vehicleMotionZ = 0.0f;
                    this.currentSpeed = 0.0f;
                    this.setSpeed(0.0f);
                    if (this.hornCooldown > 0) {
                        --this.hornCooldown;
                    }
                    if (this.getHorn()) {
                        this.setHorn(false);
                    }
                    this.checkInsideBlocks();
                    return;
                }
            }
            if (this.hornCooldown > 0) {
                --this.hornCooldown;
            }
            if (this.getHorn() && this.getControllingPassenger() == null) {
                this.setHorn(false);
            }
        }
        LivingEntity controllingPassenger = this.getControllingPassenger();
        boolean bl = isRemoteObserver = this.level().isClientSide() && !this.isControlledByLocalInstance();
        if (isRemoteObserver) {
            this.updateRemoteObserverVehicle((Entity)controllingPassenger);
            return;
        }
        if (controllingPassenger != null) {
            this.createParticles();
        }
        if (this.charging && this.prevAcceleration == AccelerationDirection.CHARGING && this.getAcceleration() != this.prevAcceleration && this.getRealSpeed() > 0.95f) {
            this.releaseCharge();
        }
        this.updateGroundState();
        this.updateSpeed();
        this.updateTurning();
        this.updateVehicle();
        if (!this.level().isClientSide()) {
            this.setSpeed(this.currentSpeed);
        }
        if ((properties = this.getProperties()).getFrontAxelVec() == null || properties.getRearAxelVec() == null) {
            this.setYRot(this.getYRot() - this.deltaYaw);
        }
        this.updateVehicleMotion();
        this.setRot(this.getYRot(), this.getXRot());
        this.wrapPrevYaw();
        this.updateWheelPositions();
        this.move(MoverType.SELF, this.getDeltaMovement().add((double)this.vehicleMotionX, (double)this.vehicleMotionY, (double)this.vehicleMotionZ));
        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 0.98, 0.8));
        } else {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.98, 0.98, 0.98));
        }
        if (this.boostTimer > 0) {
            --this.boostTimer;
        } else {
            this.boosting = false;
            this.speedMultiplier = (float)((double)this.speedMultiplier * 0.85);
        }
        if (this.launchingTimer > 0) {
            this.disableFallDamage = true;
            --this.launchingTimer;
        } else {
            this.launching = false;
        }
        this.checkInsideBlocks();
        this.checkVehicleCollisions();
        if (this.requiresFuel() && controllingPassenger instanceof Player && !((Player)controllingPassenger).isCreative() && this.isEnginePowered()) {
            float currentSpeed = Math.abs(Math.min(this.getSpeed(), this.getMaxSpeed()));
            float normalSpeed = Math.max(0.05f, currentSpeed / this.getMaxSpeed());
            float currentFuel = this.getCurrentFuel();
            if ((currentFuel = (float)((double)currentFuel - (double)(this.fuelConsumption * normalSpeed) * (Double)Config.SERVER.fuelConsumptionFactor.get())) < 0.0f) {
                currentFuel = 0.0f;
            }
            this.setCurrentFuel(currentFuel);
        }
        this.prevAcceleration = this.getAcceleration();
    }

    public void updateVehicle() {
    }

    public static float resolveRemoteObserverSpeed(float syncedSpeed, double dx, double dz, float yRotDeg, float actualMaxSpeed) {
        if (!Float.isFinite(syncedSpeed)) {
            syncedSpeed = 0.0f;
        }
        double horizDist = Math.hypot(dx, dz);
        float observedSpeedMag = (float)(horizDist * 72.0);
        float maxPlausibleSpeed = Math.max(500.0f, Math.abs(actualMaxSpeed) * 2.5f);
        if (!Double.isFinite(horizDist) || observedSpeedMag > maxPlausibleSpeed) {
            return syncedSpeed;
        }
        float yawRad = yRotDeg * ((float)Math.PI / 180);
        double forwardDot = dx * (double)(-Mth.sin((float)yawRad)) + dz * (double)Mth.cos((float)yawRad);
        float sign = Math.abs(syncedSpeed) > 0.5f ? Math.signum(syncedSpeed) : (forwardDot >= 0.0 ? 1.0f : -1.0f);
        float observedSpeed = observedSpeedMag * sign;
        if (!(Math.abs(observedSpeed) > Math.abs(syncedSpeed))) {
            return syncedSpeed;
        }
        if (Math.abs(syncedSpeed) < 0.05f && observedSpeedMag < 0.25f) {
            return 0.0f;
        }
        return observedSpeed;
    }

    private void updateRemoteObserverVehicle(@Nullable Entity controllingPassenger) {
        this.updateGroundState();
        this.currentSpeed = PoweredVehicleEntity.resolveRemoteObserverSpeed(((Float)this.entityData.get(CURRENT_SPEED)).floatValue(), this.getX() - this.xo, this.getZ() - this.zo, this.getYRot(), this.getActualMaxSpeed());
        AccelerationDirection acceleration = this.getAcceleration();
        if (acceleration != AccelerationDirection.CHARGING) {
            this.charging = false;
        } else if (controllingPassenger != null && this.canDrive() && this.canCharge() && Math.abs(this.currentSpeed) < 1.8f) {
            this.charging = true;
        }
        if (controllingPassenger != null) {
            this.createParticles();
        }
        this.updateTurning();
        this.updateVehicle();
        this.wrapPrevYaw();
        this.updateWheelPositions();
        this.prevAcceleration = acceleration;
    }

    private void wrapPrevYaw() {
        double deltaRot = this.yRotO - this.getYRot();
        if (deltaRot < -180.0) {
            this.yRotO += 360.0f;
        } else if (deltaRot >= 180.0) {
            this.yRotO -= 360.0f;
        }
    }

    public abstract void updateVehicleMotion();

    public FuelPortType getFuelPortType() {
        return FuelPortType.DEFAULT;
    }

    protected void checkVehicleCollisions() {
        if (!this.isAlive()) {
            return;
        }
        AABB searchBox = this.getBoundingBox().inflate(0.12);
        var collidedVehicles = this.level().getEntitiesOfClass(VehicleEntity.class, searchBox, other -> other != this && this.canCollideWith((Entity)other));
        if (collidedVehicles.isEmpty()) {
            return;
        }
        for (VehicleEntity other2 : (Iterable<VehicleEntity>)(Iterable)collidedVehicles) {
            boolean isHardImpact;
            double otherFwdZ;
            PoweredVehicleEntity poweredOther;
            double effectiveMoveTowards;
            double dz;
            double dx;
            double distSq;
            if (!this.getBoundingBox().inflate(0.06).intersects(other2.getBoundingBox()) || (distSq = (dx = other2.getX() - this.getX()) * dx + (dz = other2.getZ() - this.getZ()) * dz) < 1.0E-6) continue;
            double dist = Math.sqrt(distSq);
            double nx = dx / dist;
            double nz = dz / dist;
            float yawRad = this.getYRot() * ((float)Math.PI / 180);
            double fwdX = -Mth.sin((float)yawRad);
            double fwdZ = Mth.cos((float)yawRad);
            double fwdDot = fwdX * nx + fwdZ * nz;
            double d = effectiveMoveTowards = this.currentSpeed >= 0.0f ? fwdDot : -fwdDot;
            if (!(Math.abs(this.currentSpeed) > 0.1f) || !(effectiveMoveTowards > 0.1)) continue;
            boolean isOtherStationary = true;
            if (other2 instanceof PoweredVehicleEntity) {
                poweredOther = (PoweredVehicleEntity)other2;
                boolean bl = isOtherStationary = Math.abs(poweredOther.getSpeed()) < 0.5f;
            }
            if (isOtherStationary) {
                this.currentSpeed = 0.0f;
                this.setSpeed(0.0f);
                this.vehicleMotionX = 0.0f;
                this.vehicleMotionY = 0.0f;
                this.vehicleMotionZ = 0.0f;
                this.setDeltaMovement(Vec3.ZERO);
                break;
            }
            if (!(other2 instanceof PoweredVehicleEntity)) continue;
            poweredOther = (PoweredVehicleEntity)other2;
            float otherYawRad = poweredOther.getYRot() * ((float)Math.PI / 180);
            double otherFwdX = -Mth.sin((float)otherYawRad);
            double dotHeadings = fwdX * otherFwdX + fwdZ * (otherFwdZ = (double)Mth.cos((float)otherYawRad));
            boolean bl = isHardImpact = dotHeadings < -0.3 || effectiveMoveTowards > 0.65;
            if (isHardImpact) {
                this.currentSpeed *= 0.25f;
                this.setSpeed(this.currentSpeed);
                poweredOther.currentSpeed *= 0.25f;
                poweredOther.setSpeed(poweredOther.currentSpeed);
                double bounce = 0.12;
                this.setDeltaMovement(this.getDeltaMovement().add(-nx * bounce, 0.0, -nz * bounce));
                poweredOther.setDeltaMovement(poweredOther.getDeltaMovement().add(nx * bounce, 0.0, nz * bounce));
                break;
            }
            this.currentSpeed *= 0.75f;
            this.setSpeed(this.currentSpeed);
            poweredOther.currentSpeed *= 0.85f;
            poweredOther.setSpeed(poweredOther.currentSpeed);
            break;
        }
    }

    public boolean isBlockedByStationaryVehicle(boolean forward) {
        AABB checkArea = this.getBoundingBox().inflate(0.1);
        var nearby = this.level().getEntitiesOfClass(VehicleEntity.class, checkArea, other -> other != this && this.canCollideWith((Entity)other));
        if (nearby.isEmpty()) {
            return false;
        }
        float yawRad = this.getYRot() * ((float)Math.PI / 180);
        double fwdX = -Mth.sin((float)yawRad);
        double fwdZ = Mth.cos((float)yawRad);
        var iterator = nearby.iterator();
        while (true) {
            if (!iterator.hasNext()) {
                return false;
            }
            VehicleEntity other2 = (VehicleEntity)(iterator.next());
            if (!this.getBoundingBox().inflate(0.06).intersects(other2.getBoundingBox())) continue;
            double dx = other2.getX() - this.getX();
            double dz = other2.getZ() - this.getZ();
            double dot = fwdX * dx + fwdZ * dz;
            boolean bl = forward ? dot > 0.1 : dot < -0.1;
            boolean isInDirection = bl;
            if (!isInDirection) continue;
            boolean stationary = true;
            if (other2 instanceof PoweredVehicleEntity) {
                PoweredVehicleEntity p = (PoweredVehicleEntity)other2;
                boolean bl2 = stationary = Math.abs(p.getSpeed()) < 0.5f;
            }
            if (stationary) break;
        }
        return true;
    }

    protected void updateSpeed() {
        float friction;
        float intendedMove;
        float surfaceModifier = SurfaceHelper.getSurfaceModifier(this);
        this.currentSpeed = this.getSpeed();
        boolean isHardCollision = false;
        if (this.horizontalCollision && Math.abs(this.currentSpeed) > 1.0f && (intendedMove = Math.abs(this.currentSpeed) / 72.0f) > 0.01f) {
            float f1 = Mth.sin((float)(this.getYRot() * ((float)Math.PI / 180)));
            float f2 = Mth.cos((float)(this.getYRot() * ((float)Math.PI / 180)));
            double actualForward = (this.getX() - this.xo) * (double)(-f1) + (this.getZ() - this.zo) * (double)f2;
            double ratio = actualForward / (double)(this.currentSpeed / 72.0f);
            if (ratio < 0.6) {
                this.currentSpeed *= 0.2f;
                isHardCollision = true;
            } else {
                this.currentSpeed *= 0.95f;
            }
        }
        Optional<IEngineTier> optional = this.getEngineTier();
        AccelerationDirection acceleration = this.getAcceleration();
        if (acceleration != AccelerationDirection.CHARGING) {
            this.charging = false;
        }
        if (this.getControllingPassenger() != null && optional.isPresent()) {
            if (this.canDrive()) {
                boolean charging;
                boolean bl = charging = this.canCharge() && acceleration == AccelerationDirection.CHARGING && Math.abs(this.currentSpeed) < 1.8f;
                if (acceleration == AccelerationDirection.FORWARD || charging || this.charging) {
                    if (!this.charging) {
                        this.charging = charging;
                    }
                    if (this.wheelsOnGround || this.onGround() || this.canAccelerateInAir()) {
                        if (this.isBlockedByStationaryVehicle(true)) {
                            this.currentSpeed = 0.0f;
                            return;
                        }
                        Optional<IWheelType> wheelType = this.getWheelType();
                        float roadMultiplier = wheelType.isPresent() ? wheelType.get().getRoadMultiplier() : 1.0f;
                        float maxSpeed = this.getActualMaxSpeed() * (surfaceModifier / roadMultiplier) * this.getPower();
                        if (isHardCollision) {
                            maxSpeed = Math.min(maxSpeed, 15.0f);
                        }
                        if (this.currentSpeed < maxSpeed) {
                            IEngineTier engineTier = optional.get();
                            this.currentSpeed += this.getModifiedAccelerationSpeed() * engineTier.getAccelerationMultiplier() * this.getAccelerationTierMultiplier();
                            if (this.currentSpeed > maxSpeed) {
                                this.currentSpeed = maxSpeed;
                            }
                        }
                        if (this.currentSpeed > maxSpeed) {
                            this.currentSpeed *= 0.975f;
                        }
                        return;
                    }
                } else if (acceleration == AccelerationDirection.REVERSE && (this.wheelsOnGround || this.onGround() || this.canAccelerateInAir())) {
                    IEngineTier engineTier = optional.get();
                    if (this.currentSpeed > 0.1f) {
                        this.currentSpeed -= this.getModifiedAccelerationSpeed() * engineTier.getAccelerationMultiplier() * 2.0f;
                        if (this.currentSpeed < 0.0f) {
                            this.currentSpeed = 0.0f;
                        }
                        return;
                    }
                    if (this.isBlockedByStationaryVehicle(false)) {
                        this.currentSpeed = 0.0f;
                        return;
                    }
                    float maxSpeed = -(14.4f + engineTier.getAdditionalMaxSpeed() / 2.0f) * surfaceModifier * this.getPower();
                    if (isHardCollision) {
                        maxSpeed = Math.max(maxSpeed, -15.0f);
                    }
                    if (this.currentSpeed > maxSpeed) {
                        this.currentSpeed -= this.getModifiedAccelerationSpeed() * engineTier.getAccelerationMultiplier() * this.getAccelerationTierMultiplier();
                        if (this.currentSpeed < maxSpeed) {
                            this.currentSpeed = maxSpeed;
                        }
                    }
                    if (this.currentSpeed < maxSpeed) {
                        this.currentSpeed *= 0.975f;
                    }
                    return;
                }
            }
            if (this.wheelsOnGround || this.onGround() || this.canAccelerateInAir()) {
                friction = Math.abs(this.getKilometersPreHour()) < 5.0 ? 0.95f : 0.975f;
                this.currentSpeed *= friction;
            } else {
                this.currentSpeed *= 0.995f;
            }
        } else if (this.wheelsOnGround || this.onGround()) {
            friction = Math.abs(this.getKilometersPreHour()) < 5.0 ? 0.925f : 0.9625f;
            this.currentSpeed *= friction;
        } else {
            this.currentSpeed *= 0.995f;
        }
    }

    protected float getAccelerationTierMultiplier() {
        float speed = Math.abs(this.currentSpeed);
        if (speed <= 30.0f) {
            return 0.5f;
        }
        if (speed <= 60.0f) {
            return 0.25f;
        }
        if (speed <= 90.0f) {
            return 0.12f;
        }
        return 0.04f;
    }

    protected void updateTurning() {
        this.turnAngle = this.getTargetTurnAngle();
        float speed = Math.abs(this.currentSpeed);
        float steeringScale = speed <= 39.6f ? 1.0f - speed / 72.0f : 0.45f / (1.0f + (speed - 39.6f) / 40.0f);
        this.wheelAngle = this.turnAngle * steeringScale;
        this.deltaYaw = this.wheelAngle * (this.currentSpeed / 108.0f) / 2.0f;
        if (this.level().isClientSide) {
            this.renderWheelAngle = this.wheelAngle;
        }
    }

    public void createParticles() {
        VehicleProperties properties;
        if ((this.getAcceleration() == AccelerationDirection.FORWARD || this.charging) && (properties = this.getProperties()).getWheels() != null) {
            List<Wheel> wheels = properties.getWheels();
            for (int i = 0; i < wheels.size(); ++i) {
                Wheel wheel = wheels.get(i);
                if (!wheel.shouldSpawnParticles() || (this.tickCount + i) % 4 != 0) continue;
                double wheelX = this.wheelPositions[i * 3];
                double wheelY = this.wheelPositions[i * 3 + 1];
                double wheelZ = this.wheelPositions[i * 3 + 2];
                int x = Mth.floor((double)(this.getX() + wheelX));
                int y = Mth.floor((double)(this.getY() + wheelY - 0.2));
                int z = Mth.floor((double)(this.getZ() + wheelZ));
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = this.level().getBlockState(pos);
                if (state.isAir() || !state.isSolid()) continue;
                Vec3 dirVec = this.calculateViewVector(this.getXRot(), this.getModifiedRotationYaw() + 180.0f).add(0.0, 0.5, 0.0);
                if (this.charging) {
                    dirVec = dirVec.scale((double)(this.currentSpeed / 3.0f));
                }
                if (!this.level().isClientSide()) continue;
                VehicleHelper.spawnWheelParticle(pos, state, this.getX() + wheelX, this.getY() + wheelY, this.getZ() + wheelZ, dirVec);
            }
        }
        if (this.shouldShowEngineSmoke() && this.canDrive() && this.tickCount % 8 == 0) {
            Vec3 smokePosition = this.getEngineSmokePosition().yRot(-this.getModifiedRotationYaw() * ((float)Math.PI / 180));
            this.level().addParticle((ParticleOptions)ParticleTypes.SMOKE, this.getX() + smokePosition.x, this.getY() + smokePosition.y, this.getZ() + smokePosition.z, -this.getDeltaMovement().x, 0.0, -this.getDeltaMovement().z);
            if (this.charging && this.getRealSpeed() > 0.95f) {
                this.level().addParticle((ParticleOptions)ParticleTypes.CRIT, this.getX() + smokePosition.x, this.getY() + smokePosition.y, this.getZ() + smokePosition.z, -this.getDeltaMovement().x, 0.0, -this.getDeltaMovement().z);
            }
        }
    }

    @OnlyIn(value=Dist.CLIENT)
    public void onClientUpdate() {
        LivingEntity entity;
        this.prevRenderWheelAngle = this.renderWheelAngle;
        this.prevWheelieCount = this.wheelieCount;
        if (this.getSirenSound() != null && this.getSiren() && (this.sirenSound == null || this.sirenSound.isStopped() || !Minecraft.getInstance().getSoundManager().isActive((SoundInstance)this.sirenSound))) {
            this.sirenSound = new MovingSoundSiren(this);
            Minecraft.getInstance().getSoundManager().play((SoundInstance)this.sirenSound);
        }
        if ((entity = this.getControllingPassenger()) instanceof LivingEntity && entity.equals(Minecraft.getInstance().player)) {
            boolean hasCustomHorn;
            LivingEntity livingEntity = entity;
            float power = VehicleHelper.getPower(this);
            if (power != this.getPower()) {
                this.setPower(power);
                PacketHandler.instance.sendToServer(new MessagePower(power));
            }
            AccelerationDirection acceleration = VehicleHelper.getAccelerationDirection(livingEntity);
            if (this.getAcceleration() != acceleration) {
                this.setAcceleration(acceleration);
                PacketHandler.instance.sendToServer(new MessageAccelerating(acceleration));
            }
            boolean horn = VehicleHelper.isHonking(this);
            boolean bl = hasCustomHorn = !this.getHornStack().isEmpty() && this.getHornStack().getItem() instanceof HornItem;
            if (!hasCustomHorn) {
                this.setHorn(horn);
            }
            PacketHandler.instance.sendToServer(new MessageHorn(horn));
            TurnDirection direction = VehicleHelper.getTurnDirection(livingEntity);
            if (this.getTurnDirection() != direction) {
                this.setTurnDirection(direction);
                PacketHandler.instance.sendToServer(new MessageTurnDirection(direction));
            }
            float targetTurnAngle = VehicleHelper.getTargetTurnAngle(this, false);
            this.setTargetTurnAngle(targetTurnAngle);
            PacketHandler.instance.sendToServer(new MessageTurnAngle(targetTurnAngle));
        }
        if (this.isBoosting() && this.getControllingPassenger() != null) {
            if (this.wheelieCount < 4) {
                ++this.wheelieCount;
            }
        } else if (this.wheelieCount > 0) {
            --this.wheelieCount;
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Owner", 10)) {
            this.owner = compound.getUUID("Owner");
        }
        this.setEngineStack(compound.contains("EngineStack", 10) ? ItemStack.of((CompoundTag)compound.getCompound("EngineStack")) : ItemStack.EMPTY);
        this.setWheelStack(compound.contains("WheelStack", 10) ? ItemStack.of((CompoundTag)compound.getCompound("WheelStack")) : ItemStack.EMPTY);
        this.setSteeringWheelStack(compound.contains("SteeringWheelStack", 10) ? ItemStack.of((CompoundTag)compound.getCompound("SteeringWheelStack")) : ItemStack.EMPTY);
        this.setSpoilerStack(compound.contains("SpoilerStack", 10) ? ItemStack.of((CompoundTag)compound.getCompound("SpoilerStack")) : ItemStack.EMPTY);
        this.setHornStack(compound.contains("HornStack", 10) ? ItemStack.of((CompoundTag)compound.getCompound("HornStack")) : ItemStack.EMPTY);
        if (compound.contains("MaxSpeed", 5)) {
            this.setMaxSpeed(compound.getFloat("MaxSpeed"));
        }
        if (compound.contains("AccelerationSpeed", 5)) {
            this.setAccelerationSpeed(compound.getFloat("AccelerationSpeed"));
        }
        if (compound.contains("TurnSensitivity", 3)) {
            this.setTurnSensitivity(compound.getInt("TurnSensitivity"));
        }
        if (compound.contains("MaxTurnAngle", 3)) {
            this.setMaxTurnAngle(compound.getInt("MaxTurnAngle"));
        }
        if (compound.contains("StepHeight", 5)) {
            this.setMaxUpStep(compound.getFloat("StepHeight"));
        }
        if (compound.contains("RequiresFuel", 1)) {
            this.setRequiresFuel(compound.getBoolean("RequiresFuel"));
        }
        if (compound.contains("CurrentFuel", 5)) {
            this.setCurrentFuel(compound.getFloat("CurrentFuel"));
        }
        if (compound.contains("FuelCapacity", 3)) {
            this.setFuelCapacity(compound.getInt("FuelCapacity"));
        }
        if (compound.contains("KeyNeeded", 1)) {
            this.setKeyNeeded(compound.getBoolean("KeyNeeded"));
        }
        this.setKeyStack(CommonUtils.readItemStackFromTag(compound, "KeyStack"));
        if (compound.contains("Siren", 1)) {
            this.setSiren(compound.getBoolean("Siren"));
        }
        if (compound.contains("TrunkInventory", 9)) {
            this.initTrunkInventory();
            InventoryUtil.readInventoryToNBT(compound, "TrunkInventory", this.getTrunkInventory());
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (this.owner != null) {
            compound.putUUID("Owner", this.owner);
        }
        compound.putBoolean("HasEngine", this.hasEngine());
        CommonUtils.writeItemStackToTag(compound, "EngineStack", this.getEngineStack());
        CommonUtils.writeItemStackToTag(compound, "WheelStack", this.getWheelStack());
        CommonUtils.writeItemStackToTag(compound, "SteeringWheelStack", this.getSteeringWheelStack());
        CommonUtils.writeItemStackToTag(compound, "SpoilerStack", this.getSpoilerStack());
        CommonUtils.writeItemStackToTag(compound, "HornStack", this.getHornStack());
        compound.putFloat("MaxSpeed", this.getMaxSpeed());
        compound.putFloat("AccelerationSpeed", this.getAccelerationSpeed());
        compound.putInt("TurnSensitivity", this.getTurnSensitivity());
        compound.putInt("MaxTurnAngle", this.getMaxTurnAngle());
        compound.putFloat("StepHeight", this.maxUpStep());
        compound.putBoolean("RequiresFuel", this.requiresFuel());
        compound.putFloat("CurrentFuel", this.getCurrentFuel());
        compound.putFloat("FuelCapacity", this.getFuelCapacity());
        compound.putBoolean("KeyNeeded", this.isKeyNeeded());
        CommonUtils.writeItemStackToTag(compound, "KeyStack", this.getKeyStack());
        compound.putBoolean("Siren", this.getSiren());
        if (this.trunkInventory != null) {
            InventoryUtil.writeInventoryToNBT(compound, "TrunkInventory", (Container)this.trunkInventory);
        }
    }

    public int getTrunkRows() {
        VehicleProperties properties = VehicleProperties.get(this.getType());
        return properties != null && properties.getTrunkPosition() != null ? 3 : 0;
    }

    public boolean hasTrunk() {
        VehicleProperties properties = VehicleProperties.get(this.getType());
        return this.getTrunkRows() > 0 && properties != null && properties.getTrunkPosition() != null;
    }

    @Override
    public StorageInventory getInventory() {
        return this.getTrunkInventory();
    }

    public StorageInventory getTrunkInventory() {
        if (this.trunkInventory == null) {
            this.initTrunkInventory();
        }
        return this.trunkInventory;
    }

    protected void initTrunkInventory() {
        int rows = Math.max(1, Math.min(6, this.getTrunkRows()));
        int size = rows * 9;
        StorageInventory original = this.trunkInventory;
        this.trunkInventory = new StorageInventory(this, size);
        if (original != null) {
            for (int i = 0; i < Math.min(original.getContainerSize(), this.trunkInventory.getContainerSize()); ++i) {
                ItemStack stack = original.getItem(i);
                if (stack.isEmpty()) continue;
                this.trunkInventory.setItem(i, stack.copy());
            }
        }
    }

    @Override
    public Component getStorageName() {
        Component vehicleName = this.hasCustomName() ? this.getCustomName() : this.getType().getDescription();
        return Component.translatable((String)"container.fvehicle.trunk", (Object[])new Object[]{vehicleName});
    }

    @Override
    public void startOpen(Player player) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.75f, 1.0f);
    }

    @Override
    public void stopOpen(Player player) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.75f, 1.0f);
        if (!this.level().isClientSide()) {
            this.syncTrunkToGarage();
        }
    }

    @Override
    public MenuProvider getStorageContainerProvider() {
        if (!(this.getPersistentData().getBoolean("IsJobVehicle") || this.getPersistentData().getBoolean("IsFarmerMachinery") || this.getPersistentData().getBoolean("IsTestDrive"))) {
            return IStorage.super.getStorageContainerProvider();
        }
        return null;
    }

    public void syncTrunkToGarage() {
        block8: {
            if (this.level().isClientSide() || this.trunkInventory == null) {
                return;
            }
            if (this.getPersistentData().getBoolean("IsJobVehicle") || this.getPersistentData().getBoolean("IsFarmerMachinery") || this.getPersistentData().getBoolean("IsTestDrive")) {
                return;
            }
            try {
                String faction;
                ListTag tag = this.trunkInventory.createTag();
                UUID garageOwner = this.getPersistentData().hasUUID("GarageOwner") ? this.getPersistentData().getUUID("GarageOwner") : this.owner;
                UUID garageId = this.getPersistentData().hasUUID("GarageId") ? this.getPersistentData().getUUID("GarageId") : null;
                String string = faction = this.getPersistentData().contains("FactionOwner") ? this.getPersistentData().getString("FactionOwner") : null;
                if (garageId == null || this.getServer() == null) break block8;
                if (faction != null && !faction.isEmpty()) {
                    var list = FactionGarageManager.getFactionVehicles((String)faction);
                    for (VehicleData vd : (Iterable<VehicleData>)(Iterable)list) {
                        if (!vd.getGarageId().equals(garageId)) continue;
                        if (vd.getVehicleTag() != null) {
                            vd.getVehicleTag().put("TrunkInventory", (Tag)tag);
                            FactionGarageManager.save();
                        }
                        break block8;
                    }
                    break block8;
                }
                if (garageOwner != null) {
                    GarageManager.executeWithGarage((MinecraftServer)this.getServer(), (UUID)garageOwner, garage -> {
                        VehicleData vd = garage.getVehicle(garageId);
                        if (vd != null && vd.getVehicleTag() != null) {
                            vd.getVehicleTag().put("TrunkInventory", (Tag)tag);
                        }
                    });
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    @Nullable
    public LivingEntity getControllingPassenger() {
        int seatIndex;
        Entity passenger;
        if (this.getPassengers().isEmpty()) {
            return null;
        }
        VehicleProperties properties = this.getProperties();
        var iterator = this.getPassengers().iterator();
        do {
            if (iterator.hasNext()) continue;
            return null;
        } while (!((passenger = (Entity)iterator.next()) instanceof LivingEntity) || (seatIndex = this.getSeatTracker().getSeatIndex(passenger.getUUID())) == -1 || !properties.getSeats().get(seatIndex).isDriverSeat());
        return (LivingEntity)passenger;
    }

    @Override
    public void updatePassengerPosition(Entity passenger, Entity.MoveFunction moveFunction) {
        int seatIndex;
        if (this.hasPassenger(passenger) && (seatIndex = this.getSeatTracker().getSeatIndex(passenger.getUUID())) != -1) {
            VehicleProperties properties = this.getProperties();
            if (seatIndex >= 0 && seatIndex < properties.getSeats().size()) {
                Seat seat = properties.getSeats().get(seatIndex);
                Vec3 seatVec = seat.getPosition().add(0.0, (double)(properties.getAxleOffset() + properties.getWheelOffset()), 0.0).scale(properties.getBodyPosition().getScale()).multiply(-1.0, 1.0, 1.0).scale(0.0625).yRot(-(this.getModifiedRotationYaw() + 180.0f) * ((float)Math.PI / 180));
                moveFunction.accept(passenger, this.getX() - seatVec.x, this.getY() + seatVec.y + passenger.getMyRidingOffset(), this.getZ() - seatVec.z);
                if (this.level().isClientSide() && VehicleHelper.canApplyVehicleYaw(passenger)) {
                    passenger.setYRot(passenger.getYRot() - this.deltaYaw);
                    passenger.setYHeadRot(passenger.getYRot());
                }
                this.applyYawToEntity(passenger);
            }
        }
    }

    public boolean isMoving() {
        return this.currentSpeed != 0.0f;
    }

    public void setMaxSpeed(float maxSpeed) {
        this.entityData.set(MAX_SPEED, Float.valueOf(maxSpeed));
    }

    public float getMaxSpeed() {
        return ((Float)this.entityData.get(MAX_SPEED)).floatValue();
    }

    public float getActualMaxSpeed() {
        Optional<IWheelType> wheelType;
        float maxSpeed = ((Float)this.entityData.get(MAX_SPEED)).floatValue();
        Optional<IEngineTier> engineTier = this.getEngineTier();
        if (engineTier.isPresent()) {
            maxSpeed += engineTier.get().getAdditionalMaxSpeed();
        }
        if ((wheelType = this.getWheelType()).isPresent()) {
            maxSpeed *= wheelType.get().getRoadMultiplier();
        }
        return maxSpeed;
    }

    public float getRealSpeed() {
        Optional<IWheelType> wheelType = this.getWheelType();
        float roadMultiplier = wheelType.isPresent() ? wheelType.get().getRoadMultiplier() : 1.0f;
        float surfaceModifier = SurfaceHelper.getSurfaceModifier(this);
        return this.currentSpeed / (this.getActualMaxSpeed() * (surfaceModifier / roadMultiplier) * this.getPower());
    }

    public void setSpeed(float speed) {
        this.entityData.set(CURRENT_SPEED, Float.valueOf(speed));
    }

    public float getSpeed() {
        return this.currentSpeed;
    }

    public float getNormalSpeed() {
        return this.currentSpeed / this.getMaxSpeed();
    }

    public float getActualSpeed() {
        return (this.currentSpeed + this.currentSpeed * this.speedMultiplier) / this.getActualMaxSpeed();
    }

    public void setAccelerationSpeed(float speed) {
        this.entityData.set(ACCELERATION_SPEED, Float.valueOf(speed));
    }

    public float getAccelerationSpeed() {
        return ((Float)this.entityData.get(ACCELERATION_SPEED)).floatValue();
    }

    protected float getModifiedAccelerationSpeed() {
        return ((Float)this.entityData.get(ACCELERATION_SPEED)).floatValue();
    }

    public double getKilometersPreHour() {
        return Math.sqrt(Math.pow(this.getX() - this.xo, 2.0) + Math.pow(this.getY() - this.yo, 2.0) + Math.pow(this.getZ() - this.zo, 2.0)) * 72.0;
    }

    public void setTurnDirection(TurnDirection turnDirection) {
        this.entityData.set(TURN_DIRECTION, turnDirection.ordinal());
    }

    public TurnDirection getTurnDirection() {
        return TurnDirection.values()[(Integer)this.entityData.get(TURN_DIRECTION)];
    }

    public void setTargetTurnAngle(float targetTurnAngle) {
        this.entityData.set(TARGET_TURN_ANGLE, Float.valueOf(targetTurnAngle));
    }

    public float getTargetTurnAngle() {
        return ((Float)this.entityData.get(TARGET_TURN_ANGLE)).floatValue();
    }

    public void setAcceleration(AccelerationDirection direction) {
        this.entityData.set(ACCELERATION_DIRECTION, direction.ordinal());
    }

    public AccelerationDirection getAcceleration() {
        return AccelerationDirection.values()[(Integer)this.entityData.get(ACCELERATION_DIRECTION)];
    }

    public void setPower(float power) {
        this.entityData.set(POWER, Float.valueOf(Mth.clamp((float)power, (float)0.0f, (float)1.0f)));
    }

    public float getPower() {
        return ((Float)this.entityData.get(POWER)).floatValue();
    }

    public void setTurnSensitivity(int sensitivity) {
        this.entityData.set(TURN_SENSITIVITY, sensitivity);
    }

    public int getTurnSensitivity() {
        return (Integer)this.entityData.get(TURN_SENSITIVITY);
    }

    public void setMaxTurnAngle(int turnAngle) {
        this.entityData.set(MAX_TURN_ANGLE, turnAngle);
    }

    public int getMaxTurnAngle() {
        return (Integer)this.entityData.get(MAX_TURN_ANGLE);
    }

    public float getTurnReturnDecay() {
        return 0.85f;
    }

    public float getCounterSteerMultiplier() {
        return 1.0f;
    }

    public float getTurnSpeedScaleFloor() {
        return 0.65f;
    }

    public float getTurnInputSpeedScale(float speed) {
        return Math.max(this.getTurnSpeedScaleFloor(), 1.0f - Math.abs(speed / 72.0f));
    }

    public boolean hasEngine() {
        return !this.getEngineStack().isEmpty();
    }

    public void setEngineStack(ItemStack engine) {
        this.entityData.set(ENGINE_STACK, engine);
    }

    public ItemStack getEngineStack() {
        return (ItemStack)this.entityData.get(ENGINE_STACK);
    }

    public Optional<IEngineTier> getEngineTier() {
        return IEngineTier.fromStack(this.getEngineStack());
    }

    @OnlyIn(value=Dist.CLIENT)
    public boolean shouldRenderEngine() {
        return false;
    }

    @OnlyIn(value=Dist.CLIENT)
    public boolean shouldRenderFuelPort() {
        return true;
    }

    public Vec3 getEngineSmokePosition() {
        return new Vec3(0.0, 0.0, 0.0);
    }

    public boolean shouldShowEngineSmoke() {
        return false;
    }

    public void setHorn(boolean activated) {
        this.entityData.set(HORN, activated);
    }

    public boolean getHorn() {
        return (Boolean)this.entityData.get(HORN);
    }

    public void setSiren(boolean activated) {
        this.entityData.set(SIREN, activated);
    }

    public boolean getSiren() {
        return (Boolean)this.entityData.get(SIREN);
    }

    public void setBoosting(boolean boosting) {
        this.boosting = boosting;
        this.boostTimer = 10;
    }

    public boolean isBoosting() {
        return this.boosting;
    }

    public void setLaunching(int hold) {
        this.launching = true;
        this.launchingTimer = hold;
        this.disableFallDamage = true;
    }

    public boolean isLaunching() {
        return this.launching;
    }

    public boolean requiresFuel() {
        return (Boolean)Config.SERVER.fuelEnabled.get() != false && (Boolean)this.entityData.get(REQUIRES_FUEL) != false;
    }

    public void setRequiresFuel(boolean requiresFuel) {
        this.entityData.set(REQUIRES_FUEL, ((Boolean)Config.SERVER.fuelEnabled.get() != false && requiresFuel));
    }

    public boolean isFueled() {
        return !this.requiresFuel() || this.isControllingPassengerCreative() || this.getCurrentFuel() > 0.0f;
    }

    public void setCurrentFuel(float fuel) {
        this.entityData.set(CURRENT_FUEL, Float.valueOf(fuel));
    }

    public float getCurrentFuel() {
        return ((Float)this.entityData.get(CURRENT_FUEL)).floatValue();
    }

    public void setFuelCapacity(float capacity) {
        this.entityData.set(FUEL_CAPACITY, Float.valueOf(capacity));
    }

    public float getFuelCapacity() {
        return ((Float)this.entityData.get(FUEL_CAPACITY)).floatValue();
    }

    public void setFuelConsumption(float consumption) {
        this.fuelConsumption = consumption;
    }

    public float getFuelConsumption() {
        return this.fuelConsumption;
    }

    public int addFuel(int fuel) {
        if (!this.requiresFuel()) {
            return fuel;
        }
        float currentFuel = this.getCurrentFuel();
        int remaining = Math.max(0, Math.round((currentFuel += (float)fuel) - this.getFuelCapacity()));
        currentFuel = Math.min(currentFuel, this.getFuelCapacity());
        this.setCurrentFuel(currentFuel);
        return remaining;
    }

    public void setKeyNeeded(boolean needsKey) {
        this.entityData.set(NEEDS_KEY, needsKey);
    }

    public boolean isKeyNeeded() {
        return (Boolean)this.entityData.get(NEEDS_KEY);
    }

    public void setKeyStack(ItemStack stack) {
        this.entityData.set(KEY_STACK, stack);
    }

    public ItemStack getKeyStack() {
        return (ItemStack)this.entityData.get(KEY_STACK);
    }

    public void ejectKey() {
        if (!this.getKeyStack().isEmpty()) {
            Vec3 keyHole = this.getPartPositionAbsoluteVec(this.getProperties().getKeyPortPosition(), 1.0f);
            this.level().addFreshEntity((Entity)new ItemEntity(this.level(), keyHole.x, keyHole.y, keyHole.z, this.getKeyStack()));
            this.setKeyStack(ItemStack.EMPTY);
        }
    }

    public boolean isLockable() {
        return true;
    }

    public boolean isEnginePowered() {
        return !(this.getProperties().getEngineType() != EngineType.NONE && !this.hasEngine() || !this.isControllingPassengerCreative() && !this.isFueled() || this.getDestroyedStage() >= 9 || this.isKeyNeeded() && this.getKeyStack().isEmpty());
    }

    public boolean canDrive() {
        return (!this.canChangeWheels() || this.hasWheelStack()) && this.isEnginePowered();
    }

    public boolean isOwner(Player player) {
        return this.owner == null || player.getUUID().equals(this.owner);
    }

    public UUID getOwner() {
        return this.owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public boolean hasWheelStack() {
        return !this.getWheelStack().isEmpty();
    }

    public void setWheelStack(ItemStack wheels) {
        this.entityData.set(WHEEL_STACK, wheels);
    }

    public ItemStack getWheelStack() {
        return (ItemStack)this.entityData.get(WHEEL_STACK);
    }

    public Optional<IWheelType> getWheelType() {
        return IWheelType.fromStack((ItemStack)this.entityData.get(WHEEL_STACK));
    }

    public boolean hasSteeringWheelStack() {
        return !this.getSteeringWheelStack().isEmpty();
    }

    public void setSteeringWheelStack(ItemStack steeringWheel) {
        this.entityData.set(STEERING_WHEEL_STACK, steeringWheel);
    }

    public ItemStack getSteeringWheelStack() {
        return (ItemStack)this.entityData.get(STEERING_WHEEL_STACK);
    }

    public void setSpoilerStack(ItemStack spoiler) {
        this.entityData.set(SPOILER_STACK, spoiler);
    }

    public ItemStack getSpoilerStack() {
        return (ItemStack)this.entityData.get(SPOILER_STACK);
    }

    public void setHornStack(ItemStack horn) {
        this.entityData.set(HORN_STACK, horn);
    }

    public ItemStack getHornStack() {
        return (ItemStack)this.entityData.get(HORN_STACK);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (this.level().isClientSide) {
            float synced;
            if (CURRENT_SPEED.equals(key) && !this.isControlledByLocalInstance() && Float.isFinite(synced = ((Float)this.entityData.get(CURRENT_SPEED)).floatValue()) && Math.abs(synced) > Math.abs(this.currentSpeed)) {
                this.currentSpeed = synced;
            }
            if (COLOR.equals(key)) {
                // empty if block
            }
        }
    }

    @Override
    public void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (passenger instanceof Player && this.level().isClientSide()) {
            VehicleHelper.playVehicleSound((Player)passenger, this);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, DamageSource source) {
        if (!this.disableFallDamage) {
            super.causeFallDamage(distance, damageMultiplier, source);
        }
        if (this.launchingTimer <= 0 && distance > 3.0f) {
            this.disableFallDamage = false;
        }
        return true;
    }

    private boolean isControllingPassengerCreative() {
        LivingEntity entity = this.getControllingPassenger();
        if (entity instanceof Player) {
            return ((Player)entity).isCreative();
        }
        return false;
    }

    public boolean supportsEditInventory() {
        return true;
    }

    private void openEditInventory(Player player) {
        if (player instanceof ServerPlayer && this.supportsEditInventory()) {
            NetworkHooks.openScreen((ServerPlayer)((ServerPlayer)player), (MenuProvider)this, buffer -> buffer.writeInt(this.getId()));
        }
    }

    public SimpleContainer getVehicleInventory() {
        if (this.vehicleInventory == null) {
            this.initVehicleInventory();
        }
        return this.vehicleInventory;
    }

    protected void initVehicleInventory() {
        ItemStack horn;
        ItemStack spoiler;
        ItemStack steeringWheel;
        this.vehicleInventory = new SimpleContainer(5);
        ItemStack engine = this.getEngineStack();
        if (this.getProperties().getEngineType() != EngineType.NONE & !engine.isEmpty()) {
            this.vehicleInventory.setItem(0, engine.copy());
        }
        ItemStack wheel = this.getMenuWheel();
        if (this.canChangeWheels() && !wheel.isEmpty()) {
            this.vehicleInventory.setItem(1, wheel.copy());
        }
        if (!(steeringWheel = this.getSteeringWheelStack()).isEmpty()) {
            this.vehicleInventory.setItem(2, steeringWheel.copy());
        }
        if (!(spoiler = this.getSpoilerStack()).isEmpty()) {
            this.vehicleInventory.setItem(3, spoiler.copy());
        }
        if (!(horn = this.getHornStack()).isEmpty()) {
            this.vehicleInventory.setItem(4, horn.copy());
        }
        this.vehicleInventory.addListener((ContainerListener)this);
    }

    private void updateSlots() {
        if (!this.level().isClientSide()) {
            ItemStack horn;
            ItemStack spoiler;
            ItemStack steeringWheel;
            ItemStack engine = this.vehicleInventory.getItem(0);
            if (engine.getItem() instanceof EngineItem) {
                EngineItem item = (EngineItem)engine.getItem();
                if (item.getEngineType() == this.getProperties().getEngineType()) {
                    if (!ItemStack.matches((ItemStack)engine, (ItemStack)this.getEngineStack())) {
                        this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 1.1f);
                        this.setEngineStack(engine.copy());
                    }
                } else if (this.hasEngine()) {
                    this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                    this.setEngineStack(ItemStack.EMPTY);
                }
            } else if (this.getProperties().getEngineType() != EngineType.NONE && this.hasEngine()) {
                this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                this.setEngineStack(ItemStack.EMPTY);
            }
            ItemStack wheel = this.vehicleInventory.getItem(1);
            if (this.canChangeWheels()) {
                if (wheel.getItem() instanceof WheelItem) {
                    if (!ItemStack.matches((ItemStack)wheel, (ItemStack)this.getMenuWheel())) {
                        this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 1.1f);
                        this.setMenuWheel(wheel.copy());
                    }
                } else if (!this.getMenuWheel().isEmpty()) {
                    this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                    this.setMenuWheel(ItemStack.EMPTY);
                }
            }
            if ((steeringWheel = this.vehicleInventory.getItem(2)).getItem() instanceof SteeringWheelItem) {
                if (!ItemStack.matches((ItemStack)steeringWheel, (ItemStack)this.getSteeringWheelStack())) {
                    this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 1.1f);
                    this.setSteeringWheelStack(steeringWheel.copy());
                }
            } else if (!this.getSteeringWheelStack().isEmpty()) {
                this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                this.setSteeringWheelStack(ItemStack.EMPTY);
            }
            if ((spoiler = this.vehicleInventory.getItem(3)).getItem() instanceof SpoilerItem) {
                if (!ItemStack.matches((ItemStack)spoiler, (ItemStack)this.getSpoilerStack())) {
                    this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 1.1f);
                    this.setSpoilerStack(spoiler.copy());
                }
            } else if (!this.getSpoilerStack().isEmpty()) {
                this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                this.setSpoilerStack(ItemStack.EMPTY);
            }
            if ((horn = this.vehicleInventory.getItem(4)).getItem() instanceof HornItem) {
                if (!ItemStack.matches((ItemStack)horn, (ItemStack)this.getHornStack())) {
                    this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 1.1f);
                    this.setHornStack(horn.copy());
                }
            } else if (!this.getHornStack().isEmpty()) {
                this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
                this.setHornStack(ItemStack.EMPTY);
            }
        }
    }

    public void containerChanged(Container inventory) {
        if (!this.syncingMenuWheel) {
            this.updateSlots();
        }
    }

    @Override
    protected void onVehicleDestroyed(LivingEntity entity) {
        boolean isCreativeMode;
        super.onVehicleDestroyed(entity);
        this.syncTrunkToGarage();
        boolean bl = isCreativeMode = entity instanceof Player && ((Player)entity).isCreative();
        if (!isCreativeMode && this.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            ItemStack spoiler;
            ItemStack horn;
            ItemStack key;
            ItemStack engine = ItemLookup.getEngine(this);
            if (this.getProperties().getEngineType() != EngineType.NONE && !engine.isEmpty()) {
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), engine);
            }
            if (!(key = this.getKeyStack().copy()).isEmpty()) {
                CommonUtils.getOrCreateStackTag(key).remove("VehicleId");
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), key);
            }
            this.dropInstalledWheels();
            ItemStack steeringWheel = this.getSteeringWheelStack();
            if (!steeringWheel.isEmpty()) {
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), steeringWheel.copy());
            }
            if (!(horn = this.getHornStack()).isEmpty()) {
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), horn.copy());
            }
            if (!(spoiler = this.getSpoilerStack()).isEmpty()) {
                InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), spoiler.copy());
            }
        }
    }

    protected void dropInstalledWheels() {
        ItemStack wheel = this.getWheelStack();
        if (this.canChangeWheels() && !wheel.isEmpty()) {
            InventoryUtil.spawnItemStack(this.level(), this.getX(), this.getY(), this.getZ(), wheel.copy());
        }
    }

    protected ItemStack getMenuWheel() {
        return this.getWheelStack();
    }

    protected void setMenuWheel(ItemStack stack) {
        this.setWheelStack(stack);
    }

    protected void syncMenuWheel() {
        if (this.vehicleInventory == null || this.level().isClientSide()) {
            return;
        }
        ItemStack wheel = this.getMenuWheel();
        if (ItemStack.matches((ItemStack)wheel, (ItemStack)this.vehicleInventory.getItem(1))) {
            return;
        }
        this.syncingMenuWheel = true;
        try {
            this.vehicleInventory.setItem(1, wheel.copy());
        }
        finally {
            this.syncingMenuWheel = false;
        }
    }

    public boolean canChangeWheels() {
        return true;
    }

    private void updateWheelPositions() {
        VehicleProperties properties = this.getProperties();
        if (properties.getWheels() != null) {
            List<Wheel> wheels = properties.getWheels();
            for (int i = 0; i < wheels.size(); ++i) {
                Wheel wheel = wheels.get(i);
                PartPosition bodyPosition = properties.getBodyPosition();
                double wheelX = bodyPosition.getX();
                double wheelY = bodyPosition.getY();
                double wheelZ = bodyPosition.getZ();
                double scale = bodyPosition.getScale();
                wheelY += (double)(properties.getWheelOffset() * 0.0625f) * scale;
                wheelX += (double)wheel.getOffsetX() * 0.0625 * (double)wheel.getSide().getOffset() * scale;
                wheelY += (double)wheel.getOffsetY() * 0.0625 * scale;
                Vec3 wheelVec = new Vec3(wheelX += (double)(wheel.getWidth() * wheel.getScaleX() / 2.0f) * 0.0625 * (double)wheel.getSide().getOffset() * scale, wheelY -= 0.25 * scale * (double)wheel.getScaleY(), wheelZ += (double)wheel.getOffsetZ() * 0.0625 * scale).yRot(-this.getModifiedRotationYaw() * ((float)Math.PI / 180));
                this.wheelPositions[i * 3] = wheelVec.x;
                this.wheelPositions[i * 3 + 1] = wheelVec.y;
                this.wheelPositions[i * 3 + 2] = wheelVec.z;
            }
        }
    }

    protected void updateGroundState() {
        VehicleProperties properties;
        List<Wheel> wheels;
        if (this.onGround()) {
            this.wheelsOnGround = true;
            return;
        }
        if (this.hasWheelStack() && (wheels = (properties = this.getProperties()).getWheels()) != null) {
            for (int i = 0; i < wheels.size(); ++i) {
                int baseY;
                double wheelX = this.wheelPositions[i * 3];
                double wheelY = this.wheelPositions[i * 3 + 1];
                double wheelZ = this.wheelPositions[i * 3 + 2];
                int x = Mth.floor((double)(this.getX() + wheelX));
                int z = Mth.floor((double)(this.getZ() + wheelZ));
                for (int y = baseY = Mth.floor((double)(this.getY() + wheelY)); y >= baseY - 1; --y) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = this.level().getBlockState(pos);
                    if (state.getCollisionShape((BlockGetter)this.level(), pos).isEmpty()) continue;
                    this.wheelsOnGround = true;
                    return;
                }
            }
        }
        this.wheelsOnGround = false;
    }

    protected boolean canAccelerateInAir() {
        return false;
    }

    protected boolean canCharge() {
        return false;
    }

    protected void releaseCharge() {
        this.boosting = true;
        this.boostTimer = 20;
        this.speedMultiplier = 0.5f;
    }

    @Override
    public ItemStack getPickedResult(HitResult target) {
        ResourceLocation entityId;
        ItemStack engine = ItemStack.EMPTY;
        if (this.hasEngine()) {
            engine = this.getEngineStack();
        }
        ItemStack wheel = ItemStack.EMPTY;
        if (this.hasWheelStack()) {
            wheel = this.getWheelStack();
        }
        if ((entityId = ForgeRegistries.ENTITY_TYPES.getKey(this.getType())) != null) {
            return VehicleCrateBlock.create(entityId, this.getColor(), engine, wheel);
        }
        return ItemStack.EMPTY;
    }

    public Component getDisplayName() {
        return this.getName();
    }

    @Nullable
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player playerEntity) {
        if (!this.supportsEditInventory()) {
            return null;
        }
        return new EditVehicleContainer(windowId, (Container)this.getVehicleInventory(), this, playerEntity, playerInventory);
    }

    public double[] getWheelPositions() {
        return this.wheelPositions;
    }

    public static enum TurnDirection {
        LEFT(1),
        FORWARD(0),
        RIGHT(-1);

        final int dir;

        private TurnDirection(int dir) {
            this.dir = dir;
        }

        public int getDir() {
            return this.dir;
        }
    }

    public static enum AccelerationDirection {
        FORWARD,
        NONE,
        REVERSE,
        CHARGING;


        public static AccelerationDirection fromEntity(LivingEntity entity) {
            if (entity.zza > 0.0f) {
                return FORWARD;
            }
            if (entity.zza < 0.0f) {
                return REVERSE;
            }
            return NONE;
        }
    }

    public static enum FuelPortType {
        DEFAULT((SoundEvent)ModSounds.ENTITY_VEHICLE_FUEL_PORT_LARGE_OPEN.get(), 0.25f, 0.6f, (SoundEvent)ModSounds.ENTITY_VEHICLE_FUEL_PORT_LARGE_CLOSE.get(), 0.12f, 0.6f),
        SMALL((SoundEvent)ModSounds.ENTITY_VEHICLE_FUEL_PORT_SMALL_OPEN.get(), 0.4f, 0.6f, (SoundEvent)ModSounds.ENTITY_VEHICLE_FUEL_PORT_SMALL_CLOSE.get(), 0.3f, 0.6f);

        private SoundEvent openSound;
        private SoundEvent closeSound;
        private float openVolume;
        private float closeVolume;
        private float openPitch;
        private float closePitch;

        private FuelPortType(SoundEvent openSound, float openVolume, float openPitch, SoundEvent closeCount, float closeVolume, float closePitch) {
            this.openSound = openSound;
            this.openVolume = openVolume;
            this.openPitch = openPitch;
            this.closeSound = closeCount;
            this.closeVolume = closeVolume;
            this.closePitch = closePitch;
        }

        public SoundEvent getOpenSound() {
            return this.openSound;
        }

        public SoundEvent getCloseSound() {
            return this.closeSound;
        }

        public float getOpenVolume() {
            return this.openVolume;
        }

        public float getCloseVolume() {
            return this.closeVolume;
        }

        public float getOpenPitch() {
            return this.openPitch;
        }

        public float getClosePitch() {
            return this.closePitch;
        }

        @OnlyIn(value=Dist.CLIENT)
        public void playOpenSound() {
            VehicleHelper.playSound(this.openSound, this.openVolume, this.openPitch);
        }

        @OnlyIn(value=Dist.CLIENT)
        public void playCloseSound() {
            VehicleHelper.playSound(this.closeSound, this.closeVolume, this.closePitch);
        }
    }
}
