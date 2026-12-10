package ro.solarstudios.flowcity.props;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Prop 3D de oras (model JSON): orientat dupa jucator, cu forma rotita dupa directie si, optional, o actiune la click. */
public class PropBlock extends HorizontalDirectionalBlock {
    private final VoxelShape[] shapes = new VoxelShape[4];
    private final String action;

    /** @param box x1,y1,z1,x2,y2,z2 in pixeli (16 = un bloc), pentru directia NORTH; celelalte se rotesc. */
    public PropBlock(double[] box, int light, String action) {
        this(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).noOcclusion().lightLevel(s -> light), box, action);
    }

    protected PropBlock(BlockBehaviour.Properties props, double[] box, String action) {
        super(props);
        this.action = action;
        double x1 = box[0], z1 = box[2], x2 = box[3], z2 = box[5];
        for (int k = 0; k < 4; k++) {
            shapes[k] = Block.box(x1, box[1], z1, x2, box[4], z2);
            double nx1 = 16 - z2, nx2 = 16 - z1, nz1 = x1, nz2 = x2;
            x1 = nx1; x2 = nx2; z1 = nz1; z2 = nz2;
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
        // ordinea rotirilor: NORTH, EAST, SOUTH, WEST (ca in blockstate: y 0/90/180/270)
        int k = switch (state.getValue(FACING)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        return shapes[k];
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (action == null) return InteractionResult.PASS;
        if (world.isClientSide) {
            final String a = action;
            if (a.equals("flowpay")) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ro.solarstudios.flowcity.client.ClientHooks::openFlowPay);
            else if (a.startsWith("med:")) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ro.solarstudios.flowcity.medical.MedicalClient.openTab(a.substring(4)));
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
}
