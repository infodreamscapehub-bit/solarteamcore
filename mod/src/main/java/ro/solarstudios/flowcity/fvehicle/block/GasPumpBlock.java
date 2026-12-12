package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.RotatedObjectBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModFluids;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTankTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.VoxelShapeHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.NetworkHooks;

public class GasPumpBlock
extends RotatedObjectBlock {
    public static final BooleanProperty TOP = BooleanProperty.create((String)"top");
    private static final Map<BlockState, VoxelShape> SHAPES = new HashMap<BlockState, VoxelShape>();

    public GasPumpBlock() {
        super(BlockBehaviour.Properties.of().pushReaction(PushReaction.BLOCK).mapColor(MapColor.METAL).strength(1.0f));
        this.registerDefaultState((BlockState)((BlockState)((BlockState)this.getStateDefinition().any()).setValue((Property)DIRECTION, (Comparable)Direction.NORTH)).setValue((Property)TOP, (Comparable)Boolean.valueOf(false)));
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    private VoxelShape getShape(BlockState state) {
        if (SHAPES.containsKey(state)) {
            return SHAPES.get(state);
        }
        Direction direction = (Direction)state.getValue((Property)DIRECTION);
        boolean top = (Boolean)state.getValue((Property)TOP);
        ArrayList<VoxelShape> shapes = new ArrayList<VoxelShape>();
        if (top) {
            shapes.add(VoxelShapeHelper.getRotatedShapes(VoxelShapeHelper.rotate(Block.box((double)3.0, (double)-16.0, (double)0.0, (double)13.0, (double)15.0, (double)16.0), Direction.EAST))[direction.get2DDataValue()]);
        } else {
            shapes.add(VoxelShapeHelper.getRotatedShapes(VoxelShapeHelper.rotate(Block.box((double)3.0, (double)0.0, (double)0.0, (double)13.0, (double)31.0, (double)16.0), Direction.EAST))[direction.get2DDataValue()]);
        }
        VoxelShape shape = VoxelShapeHelper.combineAll(shapes);
        SHAPES.put(state, shape);
        return shape;
    }

    public VoxelShape getShape(BlockState state, BlockGetter reader, BlockPos pos, CollisionContext context) {
        return this.getShape(state);
    }

    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player playerEntity, InteractionHand hand, BlockHitResult result) {
        boolean isFluidContainer;
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (((Boolean)state.getValue((Property)TOP)).booleanValue()) {
            BlockEntity tileEntity = world.getBlockEntity(pos);
            if (!(tileEntity instanceof GasPumpTileEntity)) {
                return InteractionResult.SUCCESS;
            }
            GasPumpTileEntity gasPump = (GasPumpTileEntity)tileEntity;
            if (gasPump.getFuelingEntity() != null && gasPump.getFuelingEntity().getId() == playerEntity.getId()) {
                gasPump.setFuelingEntity(null);
                world.playSound(null, pos, (SoundEvent)ModSounds.BLOCK_GAS_PUMP_NOZZLE_PUT_DOWN.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                return InteractionResult.SUCCESS;
            }
            if (((Direction)state.getValue((Property)DIRECTION)).getClockWise().equals(result.getDirection())) {
                gasPump.setFuelingEntity(playerEntity);
                world.playSound(null, pos, (SoundEvent)ModSounds.BLOCK_GAS_PUMP_NOZZLE_PICK_UP.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                return InteractionResult.SUCCESS;
            }
            if (gasPump.getFuelingEntity() != null) {
                playerEntity.displayClientMessage((Component)Component.literal((String)"\u00a7cPompa este deja in uz!"), true);
                return InteractionResult.SUCCESS;
            }
            NetworkHooks.openScreen((ServerPlayer)((ServerPlayer)playerEntity), (MenuProvider)gasPump, (BlockPos)pos);
            return InteractionResult.SUCCESS;
        }
        ItemStack heldItem = playerEntity.getItemInHand(hand);
        boolean bl = isFluidContainer = heldItem.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent() || heldItem.getItem() == Items.BUCKET || heldItem.getItem() == Items.LAVA_BUCKET || heldItem.getItem() == Items.WATER_BUCKET;
        if (isFluidContainer) {
            BlockEntity tileEntity;
            ItemStack stack;
            if (playerEntity.isCreative() && (stack = playerEntity.getItemInHand(hand)).getItem() == ModItems.FUELIUM_BUCKET.get() && (tileEntity = world.getBlockEntity(pos)) != null) {
                tileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, result.getDirection()).ifPresent(handler -> handler.fill(new FluidStack((Fluid)ModFluids.FUELIUM.get(), handler.getTankCapacity(0)), IFluidHandler.FluidAction.EXECUTE));
                BlockEntity topTile = world.getBlockEntity(pos.above());
                if (topTile instanceof GasPumpTileEntity) {
                    ((GasPumpTileEntity)topTile).setInfinite(true);
                    ((GasPumpTileEntity)topTile).syncToClient();
                }
                return InteractionResult.SUCCESS;
            }
            if (FluidUtil.interactWithFluidHandler((Player)playerEntity, (InteractionHand)hand, (Level)world, (BlockPos)pos, (Direction)result.getDirection())) {
                return InteractionResult.CONSUME;
            }
        } else {
            BlockEntity topTile = world.getBlockEntity(pos.above());
            if (topTile instanceof GasPumpTileEntity) {
                GasPumpTileEntity gasPump = (GasPumpTileEntity)topTile;
                if (gasPump.getFuelingEntity() != null) {
                    playerEntity.displayClientMessage((Component)Component.literal((String)"\u00a7cPompa este deja in uz!"), true);
                    return InteractionResult.SUCCESS;
                }
                NetworkHooks.openScreen((ServerPlayer)((ServerPlayer)playerEntity), (MenuProvider)gasPump, (BlockPos)pos.above());
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.FAIL;
    }

    public boolean canSurvive(BlockState state, LevelReader reader, BlockPos pos) {
        return reader.isEmptyBlock(pos) && reader.isEmptyBlock(pos.above());
    }

    public void setPlacedBy(Level worldIn, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        BlockEntity topTile;
        worldIn.setBlockAndUpdate(pos.above(), (BlockState)state.setValue((Property)TOP, (Comparable)Boolean.valueOf(true)));
        if (placer instanceof Player && (topTile = worldIn.getBlockEntity(pos.above())) instanceof GasPumpTileEntity) {
            ((GasPumpTileEntity)topTile).setOwnerUuid(placer.getUUID());
            ((GasPumpTileEntity)topTile).syncToClient();
        }
    }

    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        boolean top;
        BlockPos blockpos;
        BlockState blockstate;
        if (!world.isClientSide() && (blockstate = world.getBlockState(blockpos = pos.relative((top = ((Boolean)state.getValue((Property)TOP)).booleanValue()) ? Direction.DOWN : Direction.UP))).getBlock() == state.getBlock() && (Boolean)blockstate.getValue((Property)TOP) != top) {
            world.setBlock(blockpos, Blocks.AIR.defaultBlockState(), 35);
            world.levelEvent(player, 2001, blockpos, Block.getId((BlockState)blockstate));
        }
        super.playerWillDestroy(world, pos, state, player);
    }

    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        Vec3 origin;
        if (((Boolean)state.getValue((Property)TOP)).booleanValue() && (origin = (Vec3)builder.getOptionalParameter(LootContextParams.ORIGIN)) != null) {
            BlockPos pos = BlockPos.containing((Position)origin);
            BlockEntity tileEntity = builder.getLevel().getBlockEntity(pos.below());
            if (tileEntity != null) {
                builder = builder.withParameter(LootContextParams.BLOCK_ENTITY, tileEntity);
            }
        }
        return super.getDrops(state, builder);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{TOP});
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (((Boolean)state.getValue((Property)TOP)).booleanValue()) {
            return new GasPumpTileEntity(pos, state);
        }
        return new GasPumpTankTileEntity(pos, state);
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (Boolean)state.getValue((Property)TOP) != false ? GasPumpBlock.createTickerHelper(type, (BlockEntityType)((BlockEntityType)ModTileEntities.GAS_PUMP.get()), GasPumpTileEntity::tick) : null;
    }
}
