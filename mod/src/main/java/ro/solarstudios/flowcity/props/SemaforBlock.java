package ro.solarstudios.flowcity.props;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;

/** Semafor cu ciclu automat verde -> galben -> rosu (tick-uri programate, se pastreaza dupa restart). */
public class SemaforBlock extends PropBlock {
    public enum Signal implements StringRepresentable {
        RED("red", 200), YELLOW("yellow", 40), GREEN("green", 160);
        private final String id;
        public final int ticks;
        Signal(String id, int ticks) { this.id = id; this.ticks = ticks; }
        @Override public String getSerializedName() { return id; }
        Signal next() { return this == GREEN ? YELLOW : this == YELLOW ? RED : GREEN; }
    }

    public static final EnumProperty<Signal> SIGNAL = EnumProperty.create("signal", Signal.class);

    public SemaforBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).noOcclusion().lightLevel(s -> 4),
            new double[]{4.5, 0, 4.8, 11.5, 16, 10.2}, false);
        registerDefaultState(defaultBlockState().setValue(SIGNAL, Signal.RED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SIGNAL);
    }

    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        if (!world.isClientSide && !old.is(this)) world.scheduleTick(pos, this, state.getValue(SIGNAL).ticks);
    }

    @Override
    public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rnd) {
        Signal n = state.getValue(SIGNAL).next();
        world.setBlock(pos, state.setValue(SIGNAL, n), Block.UPDATE_CLIENTS);
        world.scheduleTick(pos, this, n.ticks);
    }
}
