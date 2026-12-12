package ro.solarstudios.flowcity.egk.jobs.cavou.block;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlockEntities;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.entity.CavouBlockEntity;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenMinigamePacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.world.CavouSavedData;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import org.jetbrains.annotations.Nullable;

public class CavouBlock
extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    public static final BooleanProperty CRACKED = BooleanProperty.create((String)"cracked");

    public CavouBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH)).setValue(PART, (Comparable)BedPart.FOOT)).setValue((Property)CRACKED, (Comparable)Boolean.valueOf(false)));
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, PART, CRACKED});
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection();
        BlockPos pos = context.getClickedPos();
        BlockPos neighborPos = pos.relative(direction);
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(neighborPos).canBeReplaced(context)) {
            return (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)direction)).setValue(PART, (Comparable)BedPart.FOOT)).setValue((Property)CRACKED, (Comparable)Boolean.valueOf(false));
        }
        return null;
    }

    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            BlockPos neighborPos = pos.relative((Direction)state.getValue((Property)FACING));
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.canBeReplaced()) {
                level.setBlock(neighborPos, (BlockState)((BlockState)state.setValue(PART, (Comparable)BedPart.HEAD)).setValue((Property)CRACKED, (Comparable)Boolean.valueOf(false)), 3);
                level.blockUpdated(pos, Blocks.AIR);
                state.updateNeighbourShapes((LevelAccessor)level, pos, 3);
                String name = "Mormant #" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
                String world = level.dimension().location().toString();
                JobDatabase.saveGraveLocation(new JobDatabase.GraveLocationData(name, world, pos.getX(), pos.getY(), pos.getZ()));
            } else {
                level.destroyBlock(pos, true, (Entity)placer);
            }
        }
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean hasCrowbar;
        BlockPos mainPos = state.getValue(PART) == BedPart.FOOT ? pos : pos.relative(((Direction)state.getValue((Property)FACING)).getOpposite());
        BlockEntity blockEntity = level.getBlockEntity(mainPos);
        if (blockEntity instanceof CavouBlockEntity) {
            long lastLooted;
            CavouBlockEntity cavouBE = (CavouBlockEntity)blockEntity;
            if (!level.isClientSide() && !cavouBE.isLootGenerated()) {
                cavouBE.refreshLoot();
                cavouBE.setLootGenerated(true);
            }
            if ((lastLooted = cavouBE.getLastLootedTime()) > 0L) {
                long currentTicks = level.getGameTime();
                if (currentTicks < lastLooted) {
                    if (!level.isClientSide()) {
                        cavouBE.setLastLootedTime(currentTicks);
                        cavouBE.setChanged();
                    }
                    return InteractionResult.sidedSuccess((boolean)level.isClientSide());
                }
                long timePassedTicks = currentTicks - lastLooted;
                long cooldownMinutes = ((Integer)ModCommonConfigs.COOLDOWN_MINUTES.get()).intValue();
                long cooldownTicks = cooldownMinutes * 60L * 20L;
                if (timePassedTicks < cooldownTicks) {
                    return InteractionResult.sidedSuccess((boolean)level.isClientSide());
                }
                if (!level.isClientSide() && level instanceof ServerLevel) {
                    ServerLevel serverLevel = (ServerLevel)level;
                    cavouBE.resetToClosed(serverLevel, mainPos, level.getBlockState(mainPos));
                }
            }
        }
        if (!ModCommonConfigs.isRobberyTime(level)) {
            if (!level.isClientSide() && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                String hoursStr = ModCommonConfigs.getRobberyHoursFormatted();
                String msg = "\u00a7c[Cavou] Cavourile pot fi jefuite doar intre orele " + hoursStr + "!";
                ModNetwork.sendToPlayer(new PacketShowNotification(msg, true), serverPlayer);
            }
            return InteractionResult.sidedSuccess((boolean)level.isClientSide());
        }
        boolean bl = hasCrowbar = player.getItemInHand(InteractionHand.MAIN_HAND).is((Item)ModItems.CROWBAR.get()) || player.getItemInHand(InteractionHand.OFF_HAND).is((Item)ModItems.CROWBAR.get());
        if (!hasCrowbar) {
            return InteractionResult.sidedSuccess((boolean)level.isClientSide());
        }
        if (blockEntity instanceof CavouBlockEntity) {
            CavouBlockEntity cavouBE = (CavouBlockEntity)blockEntity;
            if (cavouBE.isGhostDefeated()) {
                return InteractionResult.sidedSuccess((boolean)level.isClientSide());
            }
            if (cavouBE.getSpawnedGhostUUID() != null) {
                if (!level.isClientSide()) {
                    ServerLevel serverLevel = (ServerLevel)level;
                    UUID ghostUUID = cavouBE.getSpawnedGhostUUID();
                    Entity ghost = serverLevel.getEntity(ghostUUID);
                    if (ghost != null && ghost.isAlive()) {
                        level.playSound(null, mainPos, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.BLOCKS, 0.5f, 0.8f);
                    } else {
                        boolean timeExpired;
                        long currentTime = level.getGameTime();
                        long pryTime = cavouBE.getLastPryTime();
                        boolean bl2 = timeExpired = pryTime > 0L && currentTime - pryTime >= 2400L;
                        if (ghost == null && (level.isLoaded(mainPos) || timeExpired)) {
                            cavouBE.setSpawnedGhostUUID(null);
                            cavouBE.setChanged();
                            if (player instanceof ServerPlayer) {
                                ServerPlayer serverPlayer = (ServerPlayer)player;
                                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7eSpiritul s-a pierdut in umbre... Cavoul a fost sigilat la loc.", true), serverPlayer);
                            }
                        }
                    }
                }
                return InteractionResult.sidedSuccess((boolean)level.isClientSide());
            }
            if (!level.isClientSide() && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                CompoundTag forgeData = serverPlayer.getPersistentData();
                CompoundTag persisted = forgeData.getCompound("PlayerPersisted");
                if (!persisted.getBoolean("IsGraveRobber")) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7cNu esti angajat ca Jefuitor de Morminte!", true), serverPlayer);
                    return InteractionResult.sidedSuccess((boolean)level.isClientSide());
                }
                int minigameType = serverPlayer.getRandom().nextInt(2);
                persisted.putLong("MinigameStartTick", level.getGameTime());
                persisted.putString("MinigameStartPos", mainPos.getX() + "," + mainPos.getY() + "," + mainPos.getZ());
                forgeData.put("PlayerPersisted", (Tag)persisted);
                ModNetwork.sendToPlayer(new ClientboundOpenMinigamePacket(mainPos, minigameType, (List<ItemStack>)cavouBE.getItems()), serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess((boolean)level.isClientSide());
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == BedPart.FOOT ? new CavouBlockEntity(pos, state) : null;
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : CavouBlock.createTickerHelper(type, (BlockEntityType)((BlockEntityType)ModBlockEntities.CAVOU_BLOCK_ENTITY.get()), CavouBlockEntity::serverTick);
    }

    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative()) {
            BlockState otherState;
            BedPart part = (BedPart)state.getValue(PART);
            Direction facing = (Direction)state.getValue((Property)FACING);
            BlockPos otherPos = part == BedPart.FOOT ? pos.relative(facing) : pos.relative(facing.getOpposite());
            BedPart expectedOtherPart = part == BedPart.FOOT ? BedPart.HEAD : BedPart.FOOT;
            BlockPos footPos = part == BedPart.FOOT ? pos : otherPos;
            BlockEntity be = level.getBlockEntity(footPos);
            if (be instanceof CavouBlockEntity) {
                CavouBlockEntity cavouBE = (CavouBlockEntity)be;
                cavouBE.clearContent();
            }
            if ((otherState = level.getBlockState(otherPos)).is((Block)this) && otherState.getValue(PART) == expectedOtherPart) {
                level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, otherPos, Block.getId((BlockState)otherState));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            BedPart part = (BedPart)state.getValue(PART);
            Direction facing = (Direction)state.getValue((Property)FACING);
            if (part == BedPart.FOOT) {
                BlockPos headPos;
                BlockState headState;
                BlockEntity blockEntity;
                if (!level.isClientSide()) {
                    CavouSavedData.get((ServerLevel)level).clearPending(pos);
                    String name = "Mormant #" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
                    JobDatabase.deleteGraveLocation(name);
                }
                if ((blockEntity = level.getBlockEntity(pos)) instanceof CavouBlockEntity) {
                    CavouBlockEntity cavouBE = (CavouBlockEntity)blockEntity;
                    Containers.dropContents((Level)level, (BlockPos)pos, (Container)cavouBE);
                    level.updateNeighbourForOutputSignal(pos, (Block)this);
                }
                if (!(headState = level.getBlockState(headPos = pos.relative(facing))).isAir() && headState.is((Block)this) && headState.getValue(PART) == BedPart.HEAD) {
                    level.setBlock(headPos, Blocks.AIR.defaultBlockState(), 35);
                }
            } else {
                BlockPos footPos = pos.relative(facing.getOpposite());
                BlockState footState = level.getBlockState(footPos);
                if (!footState.isAir() && footState.is((Block)this) && footState.getValue(PART) == BedPart.FOOT) {
                    level.destroyBlock(footPos, true);
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }
}
