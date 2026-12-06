package ro.solarstudios.flowcity.medical;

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

/** Obiect medical 3D (model din JSON): click dreapta deschide ecranul Spital direct pe fila potrivita. */
public class MedicalBlock extends HorizontalDirectionalBlock {
    private final String tab;
    private final VoxelShape shape;

    public MedicalBlock(String tab, VoxelShape shape, int light) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.0F, 6.0F).noOcclusion().lightLevel(s -> light));
        this.tab = tab;
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static MedicalBlock chair() {
        return new MedicalBlock("DONARE", Block.box(1, 0, 0, 15, 16, 14), 0);
    }

    public static MedicalBlock bed() {
        return new MedicalBlock("PROGRAMARI", Block.box(0, 0, 0, 16, 16, 16), 0);
    }

    public static MedicalBlock cabinet() {
        return new MedicalBlock("FARMACIE", Block.box(1, 0, 2, 15, 16, 14), 0);
    }

    public static MedicalBlock emergency() {
        return new MedicalBlock("URGENTA", Block.box(4, 0, 4, 12, 14, 12), 9);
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

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (world.isClientSide) {
            final String t = tab;
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MedicalClient.openTab(t));
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
}
