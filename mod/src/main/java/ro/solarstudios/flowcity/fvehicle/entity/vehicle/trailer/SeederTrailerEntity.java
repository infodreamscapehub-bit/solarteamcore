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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.Tags;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.fvehicle.compat.ClientAccess;
import ro.solarstudios.flowcity.fvehicle.compat.EconomyConfig;
import ro.solarstudios.flowcity.fvehicle.compat.FarmerLandManager;
import ro.solarstudios.flowcity.fvehicle.compat.FarmerTeamManager;
import ro.solarstudios.flowcity.fvehicle.compat.FarmerVehicleManager;
import ro.solarstudios.flowcity.fvehicle.compat.BattlepassManager;

public class SeederTrailerEntity
extends TrailerEntity
implements IStorage {
    private int inventoryTimer;
    private StorageInventory inventory;
    private static final int HARVESTER_COLOR = 0xB22222;
    private static final String HARVESTER_NAME_PREFIX = "Culegator";

    public SeederTrailerEntity(EntityType<? extends SeederTrailerEntity> type, Level worldIn) {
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
                serverPlayer.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Nu poti deschide inventarul semanatoarei!"));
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
        UUID activeUuid;
        block15: {
            boolean isJobVehicle;
            super.onUpdateVehicle();
            boolean bl = isJobVehicle = this.getPersistentData().getBoolean("IsJobVehicle") || this.getPullingEntity() != null && this.getPullingEntity().getPersistentData().getBoolean("IsJobVehicle");
            if (!isJobVehicle) {
                Vec3 lookVec = this.getLookAngle();
                this.plantSeedNative(lookVec.yRot((float)Math.toRadians(90.0)).scale(0.85));
                this.plantSeedNative(Vec3.ZERO);
                this.plantSeedNative(lookVec.yRot((float)Math.toRadians(-90.0)).scale(0.85));
                return;
            }
            Entity entity = this.getPullingEntity();
            if (!(entity instanceof TractorEntity)) {
                return;
            }
            TractorEntity tractor = (TractorEntity)entity;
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
                    HashBiMap map = (HashBiMap)field.get(tracker);
                    if (map == null) break block15;
                    for (Map.Entry entry : map.entrySet()) {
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
        Vec3 lookVec = this.getLookAngle();
        Vec3[] offsets = new Vec3[]{lookVec.yRot((float)Math.toRadians(90.0)).scale(0.85), Vec3.ZERO, lookVec.yRot((float)Math.toRadians(-90.0)).scale(0.85)};
        if (this.isHarvestMode()) {
            if (this.level().isClientSide) {
                return;
            }
            for (Vec3 offset : offsets) {
                this.harvestCrop(offset, activeUuid);
            }
        } else {
            for (Vec3 offset : offsets) {
                BlockPos pos = BlockPos.containing((double)(this.getX() + offset.x), (double)(this.getY() + 0.25), (double)(this.getZ() + offset.z));
                String world = this.level().dimension().location().toString();
                boolean insideAny = FarmerLandManager.isInsideAnyLand((String)world, (BlockPos)pos);
                boolean hasAccess = this.checkHasAccess(activeUuid, world, pos);
                if (!insideAny || !hasAccess) {
                    ServerPlayer player;
                    Entity entity;
                    boolean isViableFarmPos;
                    if (activeUuid == null || this.level().isClientSide) continue;
                    boolean bl = isViableFarmPos = this.level().isEmptyBlock(pos) && this.level().getBlockState(pos.below()).getBlock() instanceof FarmBlock;
                    if (!isViableFarmPos) continue;
                    ItemStack seed = this.getSeed();
                    if (seed.isEmpty() && (entity = this.getPullingEntity()) instanceof StorageTrailerEntity) {
                        StorageTrailerEntity storage = (StorageTrailerEntity)entity;
                        seed = this.getSeedFromStorage(storage);
                    }
                    if (!this.isSeed(seed) || (player = this.level().getServer().getPlayerList().getPlayer(activeUuid)) == null || !FarmerVehicleManager.markWarnedOutside((UUID)activeUuid)) continue;
                    String msg = !insideAny ? "Trebuie sa plantezi pe un teren de munca!" : "Nu ai acces la acest teren!";
                    FarmerVehicleManager.sendRateLimitedNotification((ServerPlayer)player, (String)msg, (boolean)true, (int)100);
                    continue;
                }
                this.runControlledPlanting(offset, activeUuid);
            }
        }
    }

    private void plantSeedNative(Vec3 vec) {
        if (this.level().isClientSide) {
            return;
        }
        BlockPos pos = BlockPos.containing((double)(this.getX() + vec.x), (double)(this.getY() + 0.25), (double)(this.getZ() + vec.z));
        if (this.level().isEmptyBlock(pos) && this.level().getBlockState(pos.below()).getBlock() instanceof FarmBlock) {
            ItemStack seed = this.getSeed();
            if (seed.isEmpty() && this.getPullingEntity() instanceof StorageTrailerEntity) {
                seed = this.getSeedFromStorage((StorageTrailerEntity)this.getPullingEntity());
            }
            if (this.isSeed(seed)) {
                Block seedBlock = ((ItemNameBlockItem)seed.getItem()).getBlock();
                this.level().setBlockAndUpdate(pos, seedBlock.defaultBlockState());
                seed.shrink(1);
            }
        }
    }

    private boolean isHarvestMode() {
        if (this.getPersistentData().getBoolean("IsHarvester")) {
            return true;
        }
        String mode = this.getPersistentData().getString("SeederMode");
        if ("HARVEST".equals(mode)) {
            return true;
        }
        if (this.getColor() == 0xB22222) {
            return true;
        }
        return this.hasCustomName() && this.getCustomName().getString().startsWith(HARVESTER_NAME_PREFIX);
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

    private void runControlledPlanting(Vec3 vec, UUID activeUuid) {
        if (this.level().isClientSide) {
            return;
        }
        BlockPos pos = BlockPos.containing((double)(this.getX() + vec.x), (double)(this.getY() + 0.25), (double)(this.getZ() + vec.z));
        if (this.level().isEmptyBlock(pos) && this.level().getBlockState(pos.below()).getBlock() instanceof FarmBlock) {
            Entity entity;
            ItemStack seed = this.getSeed();
            if (seed.isEmpty() && (entity = this.getPullingEntity()) instanceof StorageTrailerEntity) {
                StorageTrailerEntity storage = (StorageTrailerEntity)entity;
                seed = this.getSeedFromStorage(storage);
            }
            if (this.isSeed(seed)) {
                Item seedItem = seed.getItem();
                Block seedBlock = ((ItemNameBlockItem)seedItem).getBlock();
                if (this.level().setBlockAndUpdate(pos, seedBlock.defaultBlockState())) {
                    String world;
                    seed.shrink(1);
                    if (activeUuid != null && FarmerLandManager.isInsideAnyLand((String)(world = this.level().dimension().location().toString()), (BlockPos)pos) && FarmerTeamManager.hasAccessToLand((UUID)activeUuid, (String)world, (BlockPos)pos)) {
                        FarmerVehicleManager.clearWarnedOutside((UUID)activeUuid);
                        double price = EconomyConfig.getPlantingPrice();
                        double xp = EconomyConfig.getPlantingUnitXp();
                        FarmerTeamManager.addTeamWork((UUID)activeUuid, (int)1, (int)0, (int)0, (double)price, (double)xp);
                        ServerPlayer sPlayer = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(activeUuid);
                        if (sPlayer != null) {
                            ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(seedItem);
                            String targetId = itemKey != null ? itemKey.toString() : "minecraft:wheat_seeds";
                            BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"farmer", (String)"PLANT", (String)targetId, (int)0, (int)1);
                            BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"farmer", (String)"PLANT", (String)"crop", (int)0, (int)1);
                            BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"custom", (String)"PLANT", (String)targetId, (int)0, (int)1);
                        }
                    }
                }
            }
        }
    }

    private boolean isMainCropOrImportant(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.POISONOUS_POTATO) {
            return false;
        }
        return item != Items.WHEAT_SEEDS && item != Items.BEETROOT_SEEDS;
    }

    /*
     * Unable to fully structure code
     */
    private boolean canFitAny(List<ItemStack> drops) {
        if (this.inventory == null) {
            return false;
        }
        if (drops.isEmpty()) {
            return true;
        }
        hasMainCrop = false;
        for (ItemStack drop : drops) {
            if (!this.isMainCropOrImportant(drop)) continue;
            hasMainCrop = true;
            break;
        }
        var3_3 = drops.iterator();
        block1: while (true) {
            if (!var3_3.hasNext()) {
                return false;
            }
            drop = var3_3.next();
            if (drop.isEmpty() || hasMainCrop && !this.isMainCropOrImportant(drop)) continue;
            i = 0;
            while (true) {
                if (i < this.inventory.getContainerSize()) ** break;
                continue block1;
                slot = this.inventory.getItem(i);
                if (slot.isEmpty()) {
                    return true;
                }
                if (ItemStack.isSameItemSameTags((ItemStack)slot, (ItemStack)drop)) {
                    max = Math.min(slot.getMaxStackSize(), this.inventory.getMaxStackSize());
                    if (slot.getCount() < max) {
                        return true;
                    }
                }
                ++i;
            }
            break;
        }
    }

    private void harvestCrop(Vec3 vec, UUID ownerUuid) {
        List drops;
        BlockState state;
        CropBlock cropBlock;
        Vec3 prevPosVec = new Vec3(this.xo, this.yo + 0.25, this.zo);
        prevPosVec = prevPosVec.add(new Vec3(0.0, 0.0, -1.0).yRot(-this.getYRot() * ((float)Math.PI / 180)));
        BlockPos pos = BlockPos.containing((double)(prevPosVec.x + vec.x), (double)prevPosVec.y, (double)(prevPosVec.z + vec.z));
        String world = this.level().dimension().location().toString();
        if (ownerUuid == null || !FarmerLandManager.isInsideAnyLand((String)world, (BlockPos)pos) || !FarmerTeamManager.hasAccessToLand((UUID)ownerUuid, (String)world, (BlockPos)pos)) {
            return;
        }
        Block block = this.level().getBlockState(pos).getBlock();
        if (block instanceof CropBlock && (cropBlock = (CropBlock)block).isMaxAge(state = this.level().getBlockState(pos)) && this.canFitAny(drops = Block.getDrops((BlockState)state, (ServerLevel)((ServerLevel)this.level()), (BlockPos)pos, null))) {
            this.level().destroyBlock(pos, false);
            FarmerTeamManager.addTeamWork((UUID)ownerUuid, (int)0, (int)0, (int)1, (double)0.0, (double)0.0);
            ServerPlayer sPlayer = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(ownerUuid);
            if (sPlayer != null) {
                ResourceLocation cropKey = ForgeRegistries.BLOCKS.getKey(cropBlock);
                String cropId = cropKey != null ? cropKey.toString() : "minecraft:wheat";
                BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"farmer", (String)"HARVEST", (String)cropId, (int)0, (int)1);
                BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"farmer", (String)"HARVEST", (String)"crop", (int)0, (int)1);
                BattlepassManager.onJobAction((ServerPlayer)sPlayer, (String)"custom", (String)"HARVEST", (String)cropId, (int)0, (int)1);
            }
            for (ItemStack drop : drops) {
                ItemStack remaining;
                if (drop.getItem() == Items.POISONOUS_POTATO || (remaining = this.insertIntoInventory(drop)).isEmpty()) continue;
                Block.popResource((Level)this.level(), (BlockPos)pos, (ItemStack)remaining);
            }
        }
    }

    private ItemStack insertIntoInventory(ItemStack stack) {
        if (this.inventory == null) {
            return stack;
        }
        ItemStack copy = stack.copy();
        boolean changed = false;
        for (int i = 0; i < this.inventory.getContainerSize(); ++i) {
            int max;
            int add;
            ItemStack slot = this.inventory.getItem(i);
            if (slot.isEmpty()) {
                this.inventory.setItem(i, copy);
                this.inventory.setChanged();
                return ItemStack.EMPTY;
            }
            if (!ItemStack.isSameItemSameTags((ItemStack)slot, (ItemStack)copy) || (add = Math.min((max = Math.min(slot.getMaxStackSize(), this.inventory.getMaxStackSize())) - slot.getCount(), copy.getCount())) <= 0) continue;
            slot.grow(add);
            copy.shrink(add);
            changed = true;
            if (!copy.isEmpty()) continue;
            this.inventory.setChanged();
            return ItemStack.EMPTY;
        }
        if (changed) {
            this.inventory.setChanged();
        }
        return copy;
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

    private ItemStack getSeed() {
        int i = 0;
        while (i < this.inventory.getContainerSize()) {
            ItemStack stack = this.inventory.getItem(i);
            if (this.isSeed(stack)) {
                return stack;
            }
            ++i;
        }
        return ItemStack.EMPTY;
    }

    private boolean isSeed(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemNameBlockItem && ((ItemNameBlockItem)stack.getItem()).getBlock() instanceof CropBlock;
    }

    private ItemStack getSeedFromStorage(StorageTrailerEntity storageTrailer) {
        if (storageTrailer == null) {
            return ItemStack.EMPTY;
        }
        if (storageTrailer.getInventory() != null) {
            StorageInventory storage = storageTrailer.getInventory();
            for (int i = 0; i < storage.getContainerSize(); ++i) {
                ItemStack stack = storage.getItem(i);
                if (stack.isEmpty() || !(stack.getItem() instanceof IPlantable)) continue;
                return stack;
            }
            if (storageTrailer.getPullingEntity() instanceof StorageTrailerEntity) {
                return this.getSeedFromStorage((StorageTrailerEntity)storageTrailer.getPullingEntity());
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
        return -17.6;
    }

    @Override
    @Nullable
    public boolean isStorageItem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Tags.Items.SEEDS);
    }

    @Override
    public Component getStorageName() {
        return this.getDisplayName();
    }
}
