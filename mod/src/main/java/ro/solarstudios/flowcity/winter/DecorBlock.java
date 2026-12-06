package ro.solarstudios.flowcity.winter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Decor de iarna cu model 3D din JSON (brad, om de zapada). */
public class DecorBlock extends HorizontalDirectionalBlock {
    private final VoxelShape shape;

    public DecorBlock(VoxelShape shape, int light) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.0F, 3.0F).noOcclusion().lightLevel(s -> light));
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static DecorBlock tree() {
        return new DecorBlock(Block.box(3, 0, 3, 13, 16, 13), 8);
    }

    public static DecorBlock snowman() {
        return new DecorBlock(Block.box(3, 0, 3, 13, 16, 13), 0);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return shape;
    }
}
