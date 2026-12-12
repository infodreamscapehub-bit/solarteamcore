package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.AbstractWallPaintingBlock;
import ro.solarstudios.flowcity.fvehicle.block.WallPaintingPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class AbstractWallPaintingDummyBlock<P extends Enum<P>>
extends HorizontalDirectionalBlock {
    protected AbstractWallPaintingDummyBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8f).sound(SoundType.WOOD).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
        this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH)).setValue(this.getPartProperty(), this.getDefaultPart()));
    }

    protected abstract EnumProperty<P> getPartProperty();

    protected abstract P getDefaultPart();

    protected abstract Block getCoreBlock();

    protected abstract Item getPaintingItem();

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, this.getPartProperty()});
    }

    public static BlockPos resolveCorePos(BlockPos pos, Direction facing, WallPaintingPart part) {
        Direction left = facing.getClockWise();
        return pos.relative(left, part.rightOffset()).below(part.upOffset());
    }

    protected BlockPos getCorePosForState(BlockPos pos, BlockState state) {
        return AbstractWallPaintingDummyBlock.resolveCorePos(pos, (Direction)state.getValue((Property)FACING), (WallPaintingPart)(state.getValue(this.getPartProperty())));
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

    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos corePos;
        BlockState coreState;
        if (!level.isClientSide() && (coreState = level.getBlockState(corePos = this.getCorePosForState(pos, state))).is(this.getCoreBlock())) {
            level.destroyBlock(corePos, !player.isCreative());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        BlockPos corePos;
        BlockState coreState;
        if (!state.is(newState.getBlock()) && !level.isClientSide() && (coreState = level.getBlockState(corePos = this.getCorePosForState(pos, state))).is(this.getCoreBlock())) {
            level.setBlock(corePos, Blocks.AIR.defaultBlockState(), 3);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return new ItemStack((ItemLike)this.getPaintingItem());
    }
}
