package ro.solarstudios.flowcity.gates;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.material.Material;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;

/**
 * Corpul unei porti (o celula). NU se vede: poarta se deseneaza animat pe client (GatesClient), iar acest bloc doar tine ciocnirea pe SERVER:
 * "open=false" = solid, "open=true" = se poate trece. Pluginul (autoritatea) schimba starea prin comanda fcgatemod; nu exista teleportare de blocuri.
 */
public class PoartaBlock extends Block {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public PoartaBlock() {
        super(AbstractBlock.Properties.of(Material.METAL).strength(5.0F, 1200.0F).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext ctx) {
        return VoxelShapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext ctx) {
        return state.getValue(OPEN) ? VoxelShapes.empty() : VoxelShapes.block();
    }
}
