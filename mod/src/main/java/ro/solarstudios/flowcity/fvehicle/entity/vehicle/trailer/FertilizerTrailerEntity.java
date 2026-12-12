package ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.common.SeatTracker;
import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.cars.TractorEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.StorageTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.item.SprayCanItem;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncInventory;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import com.google.common.collect.HashBiMap;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.fvehicle.compat.ClientAccess;
import ro.solarstudios.flowcity.fvehicle.compat.EconomyConfig;
import ro.solarstudios.flowcity.fvehicle.compat.FarmerLandManager;
import ro.solarstudios.flowcity.fvehicle.compat.FarmerTeamManager;
import ro.solarstudios.flowcity.fvehicle.compat.FarmerVehicleManager;
import ro.solarstudios.flowcity.fvehicle.compat.BattlepassManager;

public class FertilizerTrailerEntity
extends TrailerEntity
implements IStorage {
    private int inventoryTimer;
    private StorageInventory inventory;
    private BlockPos[] lastPos = new BlockPos[3];

    public FertilizerTrailerEntity(EntityType<? extends FertilizerTrailerEntity> type, Level worldIn) {
        super(type, worldIn);
        this.initInventory();
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.getPersistentData().getBoolean("IsJobVehicle")) {
            if (player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                serverPlayer.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Nu poti deschide inventarul fertilizatorului!"));
            }
            return InteractionResult.SUCCESS;
        }
        ItemStack heldItem = player.getItemInHand(hand);
        if ((heldItem.isEmpty() || !(heldItem.getItem() instanceof SprayCanItem)) && player instanceof ServerPlayer) {
            NetworkHooks.openScreen((ServerPlayer)((ServerPlayer)player), (MenuProvider)this.getInventory(), buffer -> buffer.writeVarInt(this.getId()));
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && (Integer)Config.SERVER.trailerInventorySyncCooldown.get() > 0 && this.inventoryTimer++ == (Integer)Config.SERVER.trailerInventorySyncCooldown.get()) {
            this.inventoryTimer = 0;
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new MessageSyncInventory(this.getId(), this.inventory));
        }
    }

    @Override
    public void onUpdateVehicle() {
        ItemStack fertStack;
        Entity map;
        UUID activeUuid;
        block17: {
            boolean isJobVehicle;
            super.onUpdateVehicle();
            boolean bl = isJobVehicle = this.getPersistentData().getBoolean("IsJobVehicle") || this.getPullingEntity() != null && this.getPullingEntity().getPersistentData().getBoolean("IsJobVehicle");
            if (!isJobVehicle) {
                if (!this.level().isClientSide) {
                    ItemStack fertilizer = this.getFertilizer();
                    if (fertilizer.isEmpty() && this.getPullingEntity() instanceof StorageTrailerEntity) {
                        fertilizer = this.getFertilizerFromStorage((StorageTrailerEntity)this.getPullingEntity());
                    }
                    if (!fertilizer.isEmpty()) {
                        Vec3 lookVec = this.getLookAngle();
                        boolean applied = this.applyFertilizerNative(lookVec.yRot((float)Math.toRadians(90.0)), 0);
                        applied |= this.applyFertilizerNative(Vec3.ZERO, 1);
                        if (applied |= this.applyFertilizerNative(lookVec.yRot((float)Math.toRadians(-90.0)), 2)) {
                            fertilizer.shrink(1);
                        }
                    }
                }
                return;
            }
            Entity lookVec = this.getPullingEntity();
            if (!(lookVec instanceof TractorEntity)) {
                return;
            }
            TractorEntity tractor = (TractorEntity)lookVec;
            activeUuid = null;
            for (Entity passenger : tractor.getPassengers()) {
                if (!(passenger instanceof Player)) continue;
                activeUuid = passenger.getUUID();
                break;
            }
            if (activeUuid == null) {
                try {
                    SeatTracker tracker = tractor.getSeatTracker();
                    Field field = SeatTracker.class.getDeclaredField("playerSeatMap");
                    field.setAccessible(true);
                    HashBiMap seatMap = (HashBiMap)field.get(tracker);
                    if (seatMap == null) break block17;
                    for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable)seatMap.entrySet()) {
                        if ((Integer)entry.getValue() != 0) continue;
                        activeUuid = (UUID)entry.getKey();
                        break;
                    }
                }
                catch (Exception tracker) {
                    // empty catch block
                }
            }
        }
        if (activeUuid == null && this.getPersistentData().contains("egk_owner_uuid")) {
            activeUuid = this.getOwnerUuid(this.getPersistentData().getString("egk_owner_uuid"));
        }
        if ((fertStack = this.getFertilizer()).isEmpty() && (map = this.getPullingEntity()) instanceof StorageTrailerEntity) {
            StorageTrailerEntity storage = (StorageTrailerEntity)map;
            fertStack = this.getFertilizerFromStorage(storage);
        }
        if (fertStack.isEmpty()) {
            return;
        }
        Vec3 lookVec = this.getLookAngle();
        Vec3[] offsets = new Vec3[]{lookVec.yRot((float)Math.toRadians(90.0)), Vec3.ZERO, lookVec.yRot((float)Math.toRadians(-90.0))};
        boolean appliedAny = false;
        for (int i = 0; i < offsets.length; ++i) {
            Vec3 offset = offsets[i];
            Vec3 prevPosVec = new Vec3(this.getX(), this.getY() + 0.25, this.getZ());
            prevPosVec = prevPosVec.add(new Vec3(0.0, 0.0, -1.0).yRot(-this.getYRot() * ((float)Math.PI / 180)));
            BlockPos pos = BlockPos.containing((double)(prevPosVec.x + offset.x), (double)prevPosVec.y, (double)(prevPosVec.z + offset.z));
            String world = this.level().dimension().location().toString();
            boolean insideAny = FarmerLandManager.isInsideAnyLand((String)world, (BlockPos)pos);
            boolean hasAccess = this.checkHasAccess(activeUuid, world, pos);
            if (!insideAny || !hasAccess) {
                ServerPlayer player;
                BonemealableBlock bonemealable;
                boolean isViableFertPos;
                if (activeUuid == null || this.level().isClientSide) continue;
                BlockState state = this.level().getBlockState(pos);
                Block block = state.getBlock();
                boolean bl = isViableFertPos = block instanceof BonemealableBlock && (bonemealable = (BonemealableBlock)block).isValidBonemealTarget((LevelReader)this.level(), pos, state, false);
                if (!isViableFertPos || (player = this.level().getServer().getPlayerList().getPlayer(activeUuid)) == null || !FarmerVehicleManager.markWarnedOutside((UUID)activeUuid)) continue;
                String msg = !insideAny ? "Trebuie sa fertilizezi pe un teren de munca!" : "Nu ai acces la acest teren!";
                FarmerVehicleManager.sendRateLimitedNotification((ServerPlayer)player, (String)msg, (boolean)true, (int)100);
                continue;
            }
            if (!this.runControlledFertilizing(pos, i, activeUuid)) continue;
            appliedAny = true;
        }
        if (appliedAny) {
            fertStack.shrink(1);
        }
    }

    private boolean applyFertilizerNative(Vec3 vec, int index) {
        BonemealableBlock growable;
        Vec3 prevPosVec = new Vec3(this.getX(), this.getY() + 0.25, this.getZ());
        prevPosVec = prevPosVec.add(new Vec3(0.0, 0.0, -1.0).yRot(-this.getYRot() * ((float)Math.PI / 180)));
        BlockPos pos = BlockPos.containing((double)(prevPosVec.x + vec.x), (double)prevPosVec.y, (double)(prevPosVec.z + vec.z));
        if (this.lastPos[index] != null && this.lastPos[index].equals(pos)) {
            return false;
        }
        this.lastPos[index] = pos;
        BlockState state = this.level().getBlockState(pos);
        if (state.getBlock() instanceof BonemealableBlock && (growable = (BonemealableBlock)state.getBlock()).isValidBonemealTarget((LevelReader)this.level(), pos, state, false) && growable.isBonemealSuccess(this.level(), this.random, pos, state)) {
            Level level = this.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                growable.performBonemeal(serverLevel, this.random, pos, state);
            }
            this.level().levelEvent(2005, pos, 0);
            return true;
        }
        return false;
    }

    private boolean checkHasAccess(UUID activeUuid, String world, BlockPos pos) {
        if (this.level().isClientSide) {
            String claimedName = ClientAccess.claimedLandName;
            String claimedWorld = ClientAccess.claimedLandWorld;
            if (claimedName == null || claimedName.isEmpty() || claimedWorld == null) {
                return false;
            }
            if (!claimedWorld.equals(world)) {
                return false;
            }
            int px = pos.getX();
            int py = pos.getY();
            int pz = pos.getZ();
            int x1 = Math.min(ClientAccess.claimedLandX1, ClientAccess.claimedLandX2);
            int y1 = Math.min(ClientAccess.claimedLandY1, ClientAccess.claimedLandY2);
            int z1 = Math.min(ClientAccess.claimedLandZ1, ClientAccess.claimedLandZ2);
            int x2 = Math.max(ClientAccess.claimedLandX1, ClientAccess.claimedLandX2);
            int y2 = Math.max(ClientAccess.claimedLandY1, ClientAccess.claimedLandY2);
            int z2 = Math.max(ClientAccess.claimedLandZ1, ClientAccess.claimedLandZ2);
            return px >= x1 && px <= x2 && py >= y1 - 16 && py <= y2 + 16 && pz >= z1 && pz <= z2;
        }
        return activeUuid != null && FarmerTeamManager.hasAccessToLand((UUID)activeUuid, (String)world, (BlockPos)pos);
    }

    private boolean runControlledFertilizing(BlockPos pos, int index, UUID activeUuid) {
        BonemealableBlock bonemealable;
        if (this.lastPos[index] != null && this.lastPos[index].equals(pos)) {
            return false;
        }
        BlockState state = this.level().getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof BonemealableBlock && (bonemealable = (BonemealableBlock)block).isValidBonemealTarget((LevelReader)this.level(), pos, state, this.level().isClientSide)) {
            String world;
            Level level = this.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                if (bonemealable.isBonemealSuccess(this.level(), this.level().random, pos, state)) {
                    if (this.getPersistentData().getBoolean("IsJobVehicle")) {
                        boolean grown = false;
                        Block block2 = state.getBlock();
                        if (block2 instanceof CropBlock) {
                            CropBlock cropBlock = (CropBlock)block2;
                            this.level().setBlock(pos, cropBlock.getStateForAge(cropBlock.getMaxAge()), 2);
                            grown = true;
                        } else {
                            for (Property prop : state.getProperties()) {
                                int maxAge;
                                if (!(prop instanceof IntegerProperty)) continue;
                                IntegerProperty intProp = (IntegerProperty)prop;
                                if (!prop.getName().equals("age") || (maxAge = intProp.getPossibleValues().stream().mapToInt(v -> v).max().orElse(0)) <= 0) continue;
                                this.level().setBlock(pos, (BlockState)state.setValue(intProp, Integer.valueOf(maxAge)), 2);
                                grown = true;
                                break;
                            }
                        }
                        if (!grown) {
                            bonemealable.performBonemeal(serverLevel, this.level().random, pos, state);
                        }
                    } else {
                        bonemealable.performBonemeal(serverLevel, this.level().random, pos, state);
                    }
                }
                this.level().levelEvent(1505, pos, 0);
            }
            this.lastPos[index] = pos;
            if (activeUuid != null && !this.level().isClientSide && FarmerLandManager.isInsideAnyLand((String)(world = this.level().dimension().location().toString()), (BlockPos)pos) && FarmerTeamManager.hasAccessToLand((UUID)activeUuid, (String)world, (BlockPos)pos)) {
                FarmerVehicleManager.clearWarnedOutside((UUID)activeUuid);
                double price = EconomyConfig.getFertilizingPrice();
                double xp = EconomyConfig.getFertilizingUnitXp();
                FarmerTeamManager.addTeamWork((UUID)activeUuid, (int)0, (int)1, (int)0, (double)price, (double)xp);
                ServerPlayer sPlayer = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(activeUuid);
                if (sPlayer != null) {
                    BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"farmer", (String)"FERTILIZE", (String)"minecraft:bone_meal", (int)0, (int)1);
                    BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"farmer", (String)"FERTILIZE", (String)"fertilizer", (int)0, (int)1);
                    BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"custom", (String)"FERTILIZE", (String)"minecraft:bone_meal", (int)0, (int)1);
                }
            }
            return true;
        }
        return false;
    }

    private UUID getOwnerUuid(String uuidStr) {
        if (uuidStr == null || uuidStr.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(uuidStr);
        }
        catch (IllegalArgumentException e) {
            return null;
        }
    }

    private ItemStack getFertilizer() {
        int i = 0;
        while (i < this.inventory.getContainerSize()) {
            ItemStack stack = this.inventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BoneMealItem) {
                return stack;
            }
            ++i;
        }
        return ItemStack.EMPTY;
    }

    private ItemStack getFertilizerFromStorage(StorageTrailerEntity storageTrailer) {
        if (storageTrailer == null) {
            return ItemStack.EMPTY;
        }
        if (storageTrailer.getInventory() != null) {
            StorageInventory storage = storageTrailer.getInventory();
            for (int i = 0; i < storage.getContainerSize(); ++i) {
                ItemStack stack = storage.getItem(i);
                if (stack.isEmpty() || !(stack.getItem() instanceof BoneMealItem)) continue;
                return stack;
            }
            if (storageTrailer.getPullingEntity() instanceof StorageTrailerEntity) {
                return this.getFertilizerFromStorage((StorageTrailerEntity)storageTrailer.getPullingEntity());
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Inventory", 9)) {
            this.initInventory();
            InventoryUtil.readInventoryToNBT(compound, "Inventory", this.inventory);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (this.inventory != null) {
            InventoryUtil.writeInventoryToNBT(compound, "Inventory", (Container)this.inventory);
        }
    }

    private void initInventory() {
        StorageInventory original = this.inventory;
        this.inventory = new StorageInventory(this, 27);
        if (original != null) {
            for (int i = 0; i < original.getContainerSize(); ++i) {
                ItemStack stack = original.getItem(i);
                if (stack.isEmpty()) continue;
                this.inventory.setItem(i, stack.copy());
            }
        }
    }

    @Override
    protected void onVehicleDestroyed(LivingEntity entity) {
        super.onVehicleDestroyed(entity);
        if (this.inventory != null && !this.getPersistentData().getBoolean("IsJobVehicle")) {
            Containers.dropContents((Level)this.level(), (Entity)this, (Container)this.inventory);
        }
    }

    @Override
    public StorageInventory getInventory() {
        return this.inventory;
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        if (this.getPersistentData().getBoolean("IsJobVehicle")) {
            return ItemStack.EMPTY;
        }
        return this.inventory.removeItem(index, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        if (this.getPersistentData().getBoolean("IsJobVehicle")) {
            return ItemStack.EMPTY;
        }
        return this.inventory.removeItemNoUpdate(index);
    }

    @Override
    public double getHitchOffset() {
        return -18.700000000000003;
    }

    @Override
    @Nullable
    public boolean isStorageItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BoneMealItem;
    }

    @Override
    public Component getStorageName() {
        return this.getDisplayName();
    }
}
