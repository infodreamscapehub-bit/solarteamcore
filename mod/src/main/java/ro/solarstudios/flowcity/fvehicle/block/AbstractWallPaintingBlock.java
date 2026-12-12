package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.WallPaintingPart;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class AbstractWallPaintingBlock<P extends Enum<P>>
extends HorizontalDirectionalBlock {
    protected static final VoxelShape SHAPE_NORTH = Block.box((double)0.0, (double)0.0, (double)14.25, (double)16.0, (double)16.0, (double)16.0);
    protected static final VoxelShape SHAPE_SOUTH = Block.box((double)0.0, (double)0.0, (double)0.0, (double)16.0, (double)16.0, (double)1.75);
    protected static final VoxelShape SHAPE_EAST = Block.box((double)0.0, (double)0.0, (double)0.0, (double)1.75, (double)16.0, (double)16.0);
    protected static final VoxelShape SHAPE_WEST = Block.box((double)14.25, (double)0.0, (double)0.0, (double)16.0, (double)16.0, (double)16.0);

    protected AbstractWallPaintingBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8f).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH));
    }

    protected abstract P[] getDummyParts();

    protected abstract Block getDummyBlock();

    protected abstract EnumProperty<P> getDummyPartProperty();

    protected abstract String getSizeTooltipKey();

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    public static VoxelShape shapeForFacing(Direction facing) {
        return switch (facing) {
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AbstractWallPaintingBlock.shapeForFacing((Direction)state.getValue((Property)FACING));
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AbstractWallPaintingBlock.shapeForFacing((Direction)state.getValue((Property)FACING));
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    public static BlockPos resolvePartPos(BlockPos anchorPos, Direction facing, WallPaintingPart part) {
        Direction right = facing.getCounterClockWise();
        return anchorPos.relative(right, part.rightOffset()).above(part.upOffset());
    }

    public static boolean hasWallSupport(LevelReader level, BlockPos anchorPos, Direction facing) {
        BlockPos supportPos = anchorPos.relative(facing.getOpposite());
        BlockState supportState = level.getBlockState(supportPos);
        if (supportState.isFaceSturdy((BlockGetter)level, supportPos, facing)) {
            return true;
        }
        if (!(supportState.getBlock() instanceof HalfTransparentBlock) && !supportState.is(BlockTags.IMPERMEABLE)) {
            return supportState.getBlock() instanceof IronBarsBlock;
        }
        return true;
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing;
        Level level = context.getLevel();
        BlockPos anchorPos = context.getClickedPos();
        Direction clickedFace = context.getClickedFace();
        Direction direction = facing = clickedFace.getAxis().isHorizontal() ? clickedFace : context.getHorizontalDirection().getOpposite();
        if (!level.isInWorldBounds(anchorPos) || !AbstractWallPaintingBlock.hasWallSupport((LevelReader)level, anchorPos, facing)) {
            return null;
        }
        Enum[] enumArray = this.getDummyParts();
        int n = enumArray.length;
        int n2 = 0;
        while (n2 < n) {
            Enum part = enumArray[n2];
            BlockPos partPos = AbstractWallPaintingBlock.resolvePartPos(anchorPos, facing, (WallPaintingPart)(part));
            if (!level.isInWorldBounds(partPos) || !level.getBlockState(partPos).canBeReplaced(context)) {
                return null;
            }
            ++n2;
        }
        return (BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)facing);
    }

    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) {
            return;
        }
        Direction facing = (Direction)state.getValue((Property)FACING);
        Block dummyBlock = this.getDummyBlock();
        EnumProperty<P> partProp = this.getDummyPartProperty();
        Enum[] enumArray = this.getDummyParts();
        int n = enumArray.length;
        int n2 = 0;
        while (n2 < n) {
            Enum part = enumArray[n2];
            BlockPos dummyPos = AbstractWallPaintingBlock.resolvePartPos(pos, facing, (WallPaintingPart)(part));
            BlockState dummyState = (BlockState)((BlockState)dummyBlock.defaultBlockState().setValue((Property)HorizontalDirectionalBlock.FACING, (Comparable)facing)).setValue(partProp, (Comparable)(part));
            level.setBlock(dummyPos, dummyState, 3);
            ++n2;
        }
        return;
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            Direction facing = (Direction)state.getValue((Property)FACING);
            Block dummyBlock = this.getDummyBlock();
            for (Enum part : this.getDummyParts()) {
                BlockPos dummyPos = AbstractWallPaintingBlock.resolvePartPos(pos, facing, (WallPaintingPart)(part));
                if (!level.getBlockState(dummyPos).is(dummyBlock)) continue;
                level.setBlock(dummyPos, Blocks.AIR.defaultBlockState(), 35);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)this.getSizeTooltipKey()).withStyle(ChatFormatting.GRAY));
    }
}
