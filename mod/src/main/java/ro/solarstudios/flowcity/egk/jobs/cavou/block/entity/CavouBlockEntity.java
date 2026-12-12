package ro.solarstudios.flowcity.egk.jobs.cavou.block.entity;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlockEntities;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModEntities;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.CavouBlock;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.GhostEntity;
import ro.solarstudios.flowcity.egk.jobs.cavou.item.CavouMenu;
import ro.solarstudios.flowcity.egk.jobs.cavou.world.CavouSavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CavouBlockEntity
extends BaseContainerBlockEntity
implements WorldlyContainer {
    private static final int[] SLOTS_EMPTY = new int[0];
    private NonNullList<ItemStack> items = NonNullList.withSize((int)27, (Object)ItemStack.EMPTY);
    private int pryProgress = 0;
    private UUID spawnedGhostUUID = null;
    private boolean ghostDefeated = false;
    private long lastPryTime = 0L;
    private long lastLootedTime = 0L;
    private boolean lootGenerated = false;

    public CavouBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModBlockEntities.CAVOU_BLOCK_ENTITY.get(), pos, state);
    }

    public void onLoad() {
        super.onLoad();
        this.checkPendingUnlock();
        if (this.level != null && !this.level.isClientSide()) {
            this.checkCooldownReset(this.level, this.worldPosition, this.getBlockState());
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CavouBlockEntity cavouBE) {
        if ((cavouBE.lastLootedTime > 0L || state.hasProperty((Property)CavouBlock.CRACKED) && ((Boolean)state.getValue((Property)CavouBlock.CRACKED)).booleanValue()) && level.getGameTime() % 20L == 0L) {
            cavouBE.checkCooldownReset(level, pos, state);
        }
    }

    public void checkCooldownReset(Level level, BlockPos pos, BlockState state) {
        if (level == null || level.isClientSide() || !(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel)level;
        if (this.lastLootedTime <= 0L) {
            if (state.hasProperty((Property)CavouBlock.CRACKED) && ((Boolean)state.getValue((Property)CavouBlock.CRACKED)).booleanValue()) {
                this.resetToClosed(serverLevel, pos, state);
            }
            return;
        }
        long currentTicks = serverLevel.getGameTime();
        if (currentTicks < this.lastLootedTime) {
            this.lastLootedTime = currentTicks;
            this.setChanged();
            return;
        }
        long timePassedTicks = currentTicks - this.lastLootedTime;
        long cooldownMinutes = ((Integer)ModCommonConfigs.COOLDOWN_MINUTES.get()).intValue();
        long cooldownTicks = cooldownMinutes * 60L * 20L;
        if (timePassedTicks >= cooldownTicks) {
            this.resetToClosed(serverLevel, pos, state);
        }
    }

    public void resetToClosed(ServerLevel serverLevel, BlockPos pos, BlockState state) {
        this.setGhostDefeated(false);
        this.setSpawnedGhostUUID(null);
        this.refreshLoot();
        this.setLootGenerated(true);
        this.setLastLootedTime(0L);
        this.setChanged();
        BlockState currentFootState = serverLevel.getBlockState(pos);
        if (currentFootState.is((Block)ModBlocks.CAVOU_BLOCK.get()) && currentFootState.hasProperty((Property)CavouBlock.CRACKED)) {
            BlockState neighborState;
            BlockPos neighborPos;
            if (((Boolean)currentFootState.getValue((Property)CavouBlock.CRACKED)).booleanValue()) {
                serverLevel.setBlock(pos, (BlockState)currentFootState.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(false)), 3);
            }
            if (serverLevel.hasChunkAt(neighborPos = pos.relative((Direction)currentFootState.getValue((Property)CavouBlock.FACING))) && (neighborState = serverLevel.getBlockState(neighborPos)).is((Block)ModBlocks.CAVOU_BLOCK.get()) && neighborState.hasProperty((Property)CavouBlock.CRACKED) && ((Boolean)neighborState.getValue((Property)CavouBlock.CRACKED)).booleanValue()) {
                serverLevel.setBlock(neighborPos, (BlockState)neighborState.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(false)), 3);
            }
        }
    }

    public void checkPendingUnlock() {
        Level level;
        if (this.level != null && !this.level.isClientSide() && (level = this.level) instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            CavouSavedData data = CavouSavedData.get(serverLevel);
            if (data.isDefeatPending(this.worldPosition)) {
                this.setGhostDefeated(true);
                this.setSpawnedGhostUUID(null);
                this.setLastLootedTime(serverLevel.getGameTime());
                this.setChanged();
                this.dropLootInWorld();
                BlockState state = serverLevel.getBlockState(this.worldPosition);
                if (state.is((Block)ModBlocks.CAVOU_BLOCK.get()) && state.hasProperty((Property)CavouBlock.CRACKED)) {
                    serverLevel.setBlock(this.worldPosition, (BlockState)state.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(true)), 3);
                    BlockPos neighborPos = this.worldPosition.relative((Direction)state.getValue((Property)CavouBlock.FACING));
                    BlockState neighborState = serverLevel.getBlockState(neighborPos);
                    if (neighborState.is((Block)ModBlocks.CAVOU_BLOCK.get()) && neighborState.hasProperty((Property)CavouBlock.CRACKED)) {
                        serverLevel.setBlock(neighborPos, (BlockState)neighborState.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(true)), 3);
                    }
                }
                data.clearPending(this.worldPosition);
            } else if (data.isUnlockPending(this.worldPosition)) {
                this.setSpawnedGhostUUID(null);
                this.setChanged();
                data.clearPending(this.worldPosition);
            }
        }
    }

    public boolean isGhostActive() {
        if (this.spawnedGhostUUID == null) {
            return false;
        }
        Level level = this.level;
        if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            CavouSavedData data = CavouSavedData.get(serverLevel);
            if (data.isUnlockPending(this.worldPosition) || data.isDefeatPending(this.worldPosition)) {
                this.checkPendingUnlock();
                return false;
            }
            Entity entity = serverLevel.getEntity(this.spawnedGhostUUID);
            if (entity != null && entity.isAlive()) {
                return true;
            }
            this.setSpawnedGhostUUID(null);
            this.setChanged();
            return false;
        }
        return false;
    }

    protected Component getDefaultName() {
        return Component.translatable((String)"container.cavou");
    }

    protected AbstractContainerMenu createMenu(int id, Inventory playerInventory) {
        return new CavouMenu(id, playerInventory, (Container)this);
    }

    public int getContainerSize() {
        return 27;
    }

    public boolean isEmpty() {
        for (ItemStack itemstack : this.items) {
            if (itemstack.isEmpty()) continue;
            return false;
        }
        return true;
    }

    public ItemStack getItem(int index) {
        return (ItemStack)this.items.get(index);
    }

    public ItemStack removeItem(int index, int count) {
        ItemStack itemstack = ContainerHelper.removeItem(this.items, (int)index, (int)count);
        if (!itemstack.isEmpty()) {
            this.setChanged();
        }
        return itemstack;
    }

    public ItemStack removeItemNoUpdate(int index) {
        return ContainerHelper.takeItem(this.items, (int)index);
    }

    public void setItem(int index, ItemStack stack) {
        this.items.set(index, (Object)stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Items")) {
            this.items = NonNullList.withSize((int)this.getContainerSize(), (Object)ItemStack.EMPTY);
            ContainerHelper.loadAllItems((CompoundTag)tag, this.items);
        }
        this.pryProgress = tag.getInt("PryProgress");
        this.ghostDefeated = tag.getBoolean("GhostDefeated");
        this.lootGenerated = tag.getBoolean("LootGenerated");
        this.lastPryTime = tag.getLong("LastPryTime");
        this.lastLootedTime = tag.getLong("LastLootedTime");
        this.spawnedGhostUUID = tag.hasUUID("SpawnedGhostUUID") ? tag.getUUID("SpawnedGhostUUID") : null;
    }

    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems((CompoundTag)tag, this.items);
        tag.putInt("PryProgress", this.pryProgress);
        tag.putBoolean("GhostDefeated", this.ghostDefeated);
        tag.putBoolean("LootGenerated", this.lootGenerated);
        tag.putLong("LastPryTime", this.lastPryTime);
        tag.putLong("LastLootedTime", this.lastLootedTime);
        if (this.spawnedGhostUUID != null) {
            tag.putUUID("SpawnedGhostUUID", this.spawnedGhostUUID);
        }
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create((BlockEntity)this);
    }

    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag);
        tag.remove("Items");
        return tag;
    }

    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity((BlockEntity)this, (Player)player);
    }

    public void clearContent() {
        this.items.clear();
    }

    public NonNullList<ItemStack> getItems() {
        return this.items;
    }

    public int[] getSlotsForFace(Direction side) {
        return SLOTS_EMPTY;
    }

    public boolean canPlaceItemThroughFace(int index, ItemStack itemStack, @Nullable Direction direction) {
        return false;
    }

    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return false;
    }

    public boolean canPlaceItem(int index, ItemStack stack) {
        return false;
    }

    private int getRandomEmptySlot(RandomSource random) {
        int[] emptySlots = new int[27];
        int count = 0;
        for (int i = 0; i < 27; ++i) {
            if (!((ItemStack)this.items.get(i)).isEmpty()) continue;
            emptySlots[count++] = i;
        }
        if (count == 0) {
            return -1;
        }
        return emptySlots[random.nextInt(count)];
    }

    private void tryPlaceLootItem(RandomSource random, ItemStack stack) {
        int slot = this.getRandomEmptySlot(random);
        if (slot != -1) {
            this.setItem(slot, stack);
        }
    }

    public void refreshLoot() {
        int count;
        this.items.clear();
        RandomSource rand = this.level.getRandom();
        ModCommonConfigs.LootConfigSnapshot cfg = ModCommonConfigs.getLootSnapshot();
        if ((double)rand.nextFloat() < cfg.bronzeChance()) {
            count = cfg.bronzeMin() >= cfg.bronzeMax() ? cfg.bronzeMin() : rand.nextInt(cfg.bronzeMax() - cfg.bronzeMin() + 1) + cfg.bronzeMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.ANCIENT_BRONZE_COIN.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.silverChance()) {
            count = cfg.silverMin() >= cfg.silverMax() ? cfg.silverMin() : rand.nextInt(cfg.silverMax() - cfg.silverMin() + 1) + cfg.silverMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.ANCIENT_SILVER_COIN.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.goldChance()) {
            count = cfg.goldMin() >= cfg.goldMax() ? cfg.goldMin() : rand.nextInt(cfg.goldMax() - cfg.goldMin() + 1) + cfg.goldMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.ANCIENT_GOLD_COIN.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.daggerChance()) {
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.GOLDEN_DAGGER.get(), 1));
        }
        if ((double)rand.nextFloat() < cfg.goldChainChance()) {
            count = cfg.goldChainMin() >= cfg.goldChainMax() ? cfg.goldChainMin() : rand.nextInt(cfg.goldChainMax() - cfg.goldChainMin() + 1) + cfg.goldChainMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.GOLD_CHAIN.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.goldRingChance()) {
            count = cfg.goldRingMin() >= cfg.goldRingMax() ? cfg.goldRingMin() : rand.nextInt(cfg.goldRingMax() - cfg.goldRingMin() + 1) + cfg.goldRingMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.GOLD_RING.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.royalCrownChance()) {
            count = cfg.royalCrownMin() >= cfg.royalCrownMax() ? cfg.royalCrownMin() : rand.nextInt(cfg.royalCrownMax() - cfg.royalCrownMin() + 1) + cfg.royalCrownMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.ROYAL_CROWN.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.silverChainChance()) {
            count = cfg.silverChainMin() >= cfg.silverChainMax() ? cfg.silverChainMin() : rand.nextInt(cfg.silverChainMax() - cfg.silverChainMin() + 1) + cfg.silverChainMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.SILVER_CHAIN.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.silverRingChance()) {
            count = cfg.silverRingMin() >= cfg.silverRingMax() ? cfg.silverRingMin() : rand.nextInt(cfg.silverRingMax() - cfg.silverRingMin() + 1) + cfg.silverRingMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.SILVER_RING.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.aluminumTeethChance()) {
            count = cfg.aluminumTeethMin() >= cfg.aluminumTeethMax() ? cfg.aluminumTeethMin() : rand.nextInt(cfg.aluminumTeethMax() - cfg.aluminumTeethMin() + 1) + cfg.aluminumTeethMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.ALUMINUM_TEETH.get(), count));
        }
        if ((double)rand.nextFloat() < cfg.aluminumDogTagChance()) {
            count = cfg.aluminumDogTagMin() >= cfg.aluminumDogTagMax() ? cfg.aluminumDogTagMin() : rand.nextInt(cfg.aluminumDogTagMax() - cfg.aluminumDogTagMin() + 1) + cfg.aluminumDogTagMin();
            this.tryPlaceLootItem(rand, new ItemStack((ItemLike)ModItems.ALUMINUM_DOG_TAG.get(), count));
        }
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    public void dropLootInWorld() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        BlockPos pos = this.worldPosition;
        for (int i = 0; i < this.items.size(); ++i) {
            ItemStack stack = (ItemStack)this.items.get(i);
            if (stack.isEmpty()) continue;
            ItemEntity itemEntity = new ItemEntity(this.level, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, stack);
            itemEntity.setDeltaMovement(((double)this.level.getRandom().nextFloat() - 0.5) * 0.2, 0.0, ((double)this.level.getRandom().nextFloat() - 0.5) * 0.2);
            this.level.addFreshEntity((Entity)itemEntity);
        }
        this.items.clear();
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    public boolean isLootGenerated() {
        return this.lootGenerated;
    }

    public void completeMinigame(ServerPlayer player) {
        this.completeMinigame(player, 5);
    }

    public void completeMinigame(ServerPlayer player, int crowbarDamage) {
        ServerLevel serverLevel = (ServerLevel)this.level;
        if (serverLevel == null) {
            return;
        }
        InteractionHand hand = null;
        if (player.getItemInHand(InteractionHand.MAIN_HAND).is((Item)ModItems.CROWBAR.get())) {
            hand = InteractionHand.MAIN_HAND;
        } else if (player.getItemInHand(InteractionHand.OFF_HAND).is((Item)ModItems.CROWBAR.get())) {
            hand = InteractionHand.OFF_HAND;
        }
        if (hand == null) {
            return;
        }
        InteractionHand finalHand = hand;
        ItemStack crowbarStack = player.getItemInHand(hand);
        int damageToApply = Math.max(1, Math.min(crowbarDamage, 20));
        crowbarStack.hurtAndBreak(damageToApply, (LivingEntity)player, p -> p.broadcastBreakEvent(finalHand));
        if (serverLevel.getRandom().nextFloat() < 0.7f) {
            GhostEntity ghost = (GhostEntity)((EntityType)ModEntities.GHOST.get()).create((Level)serverLevel);
            if (ghost != null) {
                ghost.moveTo((double)this.worldPosition.getX() + 0.5, (double)this.worldPosition.getY() + 1.0, (double)this.worldPosition.getZ() + 0.5, 0.0f, 0.0f);
                ghost.setNoAi(true);
                ghost.setFreezeTicks(20);
                ghost.setCavouPos(this.worldPosition);
                ghost.finalizeSpawn((ServerLevelAccessor)serverLevel, serverLevel.getCurrentDifficultyAt(this.worldPosition), MobSpawnType.EVENT, null, null);
                serverLevel.addFreshEntity((Entity)ghost);
                this.setSpawnedGhostUUID(ghost.getUUID());
                this.setLastPryTime(serverLevel.getGameTime());
                this.setChanged();
                serverLevel.playSound(null, this.worldPosition, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 0.7f, 0.8f);
            }
        } else {
            this.setGhostDefeated(true);
            this.setLastLootedTime(serverLevel.getGameTime());
            this.setChanged();
            this.dropLootInWorld();
            serverLevel.playSound(null, this.worldPosition, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.7f);
            BlockState blockState = serverLevel.getBlockState(this.worldPosition);
            if (blockState.is((Block)ModBlocks.CAVOU_BLOCK.get()) && blockState.hasProperty((Property)CavouBlock.CRACKED)) {
                serverLevel.setBlock(this.worldPosition, (BlockState)blockState.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(true)), 3);
                BlockPos neighborPos = this.worldPosition.relative((Direction)blockState.getValue((Property)CavouBlock.FACING));
                BlockState neighborState = serverLevel.getBlockState(neighborPos);
                if (neighborState.is((Block)ModBlocks.CAVOU_BLOCK.get()) && neighborState.hasProperty((Property)CavouBlock.CRACKED)) {
                    serverLevel.setBlock(neighborPos, (BlockState)neighborState.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(true)), 3);
                }
            }
        }
    }

    public void setLootGenerated(boolean lootGenerated) {
        this.lootGenerated = lootGenerated;
    }

    public int getPryProgress() {
        return this.pryProgress;
    }

    public void setPryProgress(int pryProgress) {
        this.pryProgress = pryProgress;
    }

    public UUID getSpawnedGhostUUID() {
        return this.spawnedGhostUUID;
    }

    public void setSpawnedGhostUUID(UUID spawnedGhostUUID) {
        this.spawnedGhostUUID = spawnedGhostUUID;
    }

    public boolean isGhostDefeated() {
        return this.ghostDefeated;
    }

    public void setGhostDefeated(boolean ghostDefeated) {
        this.ghostDefeated = ghostDefeated;
    }

    public long getLastPryTime() {
        return this.lastPryTime;
    }

    public void setLastPryTime(long lastPryTime) {
        this.lastPryTime = lastPryTime;
    }

    public long getLastLootedTime() {
        return this.lastLootedTime;
    }

    public void setLastLootedTime(long lastLootedTime) {
        this.lastLootedTime = lastLootedTime;
    }

    @NotNull
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }
}
