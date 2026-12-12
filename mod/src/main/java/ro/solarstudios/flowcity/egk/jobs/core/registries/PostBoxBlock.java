package ro.solarstudios.flowcity.egk.jobs.core.registries;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierDeliveryListener;

public class PostBoxBlock
extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape BASE_SHAPE = Shapes.or((VoxelShape)Block.box((double)1.0, (double)0.0, (double)1.0, (double)3.0, (double)16.0, (double)3.0), (VoxelShape[])new VoxelShape[]{Block.box((double)13.0, (double)0.0, (double)1.0, (double)15.0, (double)16.0, (double)3.0), Block.box((double)13.0, (double)0.0, (double)13.0, (double)15.0, (double)16.0, (double)15.0), Block.box((double)1.0, (double)0.0, (double)13.0, (double)3.0, (double)16.0, (double)15.0), Block.box((double)1.0, (double)16.0, (double)1.0, (double)3.0, (double)19.0, (double)3.0), Block.box((double)13.0, (double)16.0, (double)1.0, (double)15.0, (double)19.0, (double)3.0), Block.box((double)13.0, (double)16.0, (double)13.0, (double)15.0, (double)19.0, (double)15.0), Block.box((double)1.0, (double)16.0, (double)13.0, (double)3.0, (double)19.0, (double)15.0), Block.box((double)1.0, (double)19.0, (double)1.0, (double)15.0, (double)24.657, (double)3.0), Block.box((double)1.0, (double)19.0, (double)13.0, (double)3.0, (double)24.657, (double)15.0), Block.box((double)13.0, (double)19.0, (double)13.0, (double)15.0, (double)24.657, (double)15.0), Block.box((double)1.0, (double)21.0, (double)5.0, (double)3.0, (double)23.0, (double)11.0), Block.box((double)2.0, (double)8.0, (double)2.0, (double)14.0, (double)16.0, (double)14.0), Block.box((double)2.0, (double)16.0, (double)3.0, (double)2.99, (double)21.0, (double)13.0), Block.box((double)13.01, (double)16.0, (double)3.0, (double)14.0, (double)21.0, (double)13.0), Block.box((double)3.0, (double)17.0, (double)7.0, (double)5.0, (double)22.0, (double)8.0), Block.box((double)3.0, (double)13.0, (double)7.0, (double)13.0, (double)16.0, (double)13.0), Block.box((double)11.0, (double)17.0, (double)7.0, (double)13.0, (double)22.0, (double)8.0), Block.box((double)5.0, (double)17.0, (double)7.0, (double)11.0, (double)19.0, (double)8.0), Block.box((double)5.0, (double)20.0, (double)7.0, (double)11.0, (double)22.0, (double)8.0), Block.box((double)5.0, (double)18.0, (double)7.0, (double)11.0, (double)20.0, (double)7.5), Block.box((double)2.0, (double)6.0, (double)2.0, (double)14.0, (double)8.0, (double)14.0), Block.box((double)3.0, (double)6.0, (double)14.0, (double)13.0, (double)8.0, (double)15.0), Block.box((double)3.0, (double)6.0, (double)1.0, (double)13.0, (double)19.0, (double)2.0), Block.box((double)1.0, (double)6.0, (double)3.0, (double)2.0, (double)8.0, (double)13.0), Block.box((double)14.0, (double)6.0, (double)3.0, (double)15.0, (double)8.0, (double)13.0), Block.box((double)1.99, (double)11.0, (double)4.0, (double)14.01, (double)19.0, (double)12.0), Block.box((double)13.0, (double)21.0, (double)5.0, (double)15.0, (double)23.0, (double)11.0), Block.box((double)3.0, (double)21.0, (double)5.0, (double)13.0, (double)23.0, (double)8.0), Block.box((double)3.0, (double)22.0, (double)8.0, (double)13.0, (double)23.0, (double)10.0), Block.box((double)3.0, (double)13.0, (double)13.0, (double)13.0, (double)16.0, (double)14.0)});
    private static final Map<Direction, VoxelShape> SHAPES = Maps.newEnumMap(Direction.class);

    public PostBoxBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH));
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue((Property)FACING), BASE_SHAPE);
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)context.getHorizontalDirection().getOpposite());
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() == ModItems.COURIER_PACKAGE.get()) {
            if (!level.isClientSide) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                boolean delivered = CourierDeliveryListener.tryDeliverPackage(serverPlayer, stack, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
                if (delivered) {
                    stack.shrink(1);
                    return InteractionResult.SUCCESS;
                }
            } else {
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    public static VoxelShape rotateShape(Direction from, Direction to, VoxelShape shape) {
        VoxelShape[] buffer = new VoxelShape[]{shape, Shapes.empty()};
        int times = (to.get2DDataValue() - from.get2DDataValue() + 4) % 4;
        for (int i = 0; i < times; ++i) {
            buffer[0].forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
                buffer[1] = Shapes.or((VoxelShape)buffer[1], (VoxelShape)Block.box((double)(16.0 * (1.0 - maxZ)), (double)(16.0 * minY), (double)(16.0 * minX), (double)(16.0 * (1.0 - minZ)), (double)(16.0 * maxY), (double)(16.0 * maxX)));
            });
            buffer[0] = buffer[1];
            buffer[1] = Shapes.empty();
        }
        return buffer[0];
    }

    static {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            SHAPES.put(dir, PostBoxBlock.rotateShape(Direction.SOUTH, dir, BASE_SHAPE));
        }
    }
}
