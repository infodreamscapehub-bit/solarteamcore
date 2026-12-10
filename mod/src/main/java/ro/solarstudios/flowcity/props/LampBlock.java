package ro.solarstudios.flowcity.props;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** Lampa de operatie: click dreapta o aprinde / stinge (lumina + modelul cu panou luminos). Porneste aprinsa. */
public class LampBlock extends PropBlock {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public LampBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).noOcclusion().lightLevel(s -> s.getValue(LIT) ? 14 : 0),
            new double[]{2.6, 0, 0.1, 13.4, 14, 12}, null);
        registerDefaultState(defaultBlockState().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide) {
            boolean on = !state.getValue(LIT);
            world.setBlock(pos, state.setValue(LIT, on), Block.UPDATE_ALL);
            world.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, on ? 1.2F : 0.9F);
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
}
