package ro.solarstudios.flowcity.egk.jobs.hoteon.block;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CustomShapeBlock
extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final Map<Direction, VoxelShape> shapesByDirection = new EnumMap<Direction, VoxelShape>(Direction.class);

    public CustomShapeBlock(BlockBehaviour.Properties properties, VoxelShape northShape) {
        super(properties.noOcclusion());
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH));
        for (Direction direction : Direction.values()) {
            if (direction.getAxis().isHorizontal()) {
                this.shapesByDirection.put(direction, CustomShapeBlock.rotateShape(Direction.NORTH, direction, northShape));
                continue;
            }
            this.shapesByDirection.put(direction, northShape);
        }
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapesByDirection.getOrDefault(state.getValue((Property)FACING), this.shapesByDirection.get(Direction.NORTH));
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)context.getHorizontalDirection().getOpposite());
    }

    public BlockState rotate(BlockState state, Rotation rotation) {
        return (BlockState)state.setValue((Property)FACING, (Comparable)rotation.rotate((Direction)state.getValue((Property)FACING)));
    }

    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation((Direction)state.getValue((Property)FACING)));
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    private static VoxelShape rotateShape(Direction from, Direction to, VoxelShape shape) {
        VoxelShape[] buffer = new VoxelShape[]{Shapes.empty()};
        int times = (to.get2DDataValue() - from.get2DDataValue() + 4) % 4;
        if (times == 0) {
            return shape;
        }
        shape.toAabbs().forEach(aabb -> {
            double minX = aabb.minX;
            double minY = aabb.minY;
            double minZ = aabb.minZ;
            double maxX = aabb.maxX;
            double maxY = aabb.maxY;
            double maxZ = aabb.maxZ;
            for (int i = 0; i < times; ++i) {
                double tempMinX = minX - 0.5;
                double tempMinZ = minZ - 0.5;
                double tempMaxX = maxX - 0.5;
                double tempMaxZ = maxZ - 0.5;
                double rotatedMinX = -tempMaxZ + 0.5;
                double rotatedMaxX = -tempMinZ + 0.5;
                double rotatedMinZ = tempMinX + 0.5;
                double rotatedMaxZ = tempMaxX + 0.5;
                minX = rotatedMinX;
                minZ = rotatedMinZ;
                maxX = rotatedMaxX;
                maxZ = rotatedMaxZ;
            }
            buffer[0] = Shapes.or((VoxelShape)buffer[0], (VoxelShape)Block.box((double)((double)Math.round(minX * 16.0 * 100.0) / 100.0), (double)((double)Math.round(minY * 16.0 * 100.0) / 100.0), (double)((double)Math.round(minZ * 16.0 * 100.0) / 100.0), (double)((double)Math.round(maxX * 16.0 * 100.0) / 100.0), (double)((double)Math.round(maxY * 16.0 * 100.0) / 100.0), (double)((double)Math.round(maxZ * 16.0 * 100.0) / 100.0)));
        });
        return buffer[0];
    }
}
