package ro.solarstudios.flowcity.egk.utility.medical;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HospitalBedBlock
extends BedBlock {
    private static final VoxelShape[][] SHAPES = new VoxelShape[2][4];

    public HospitalBedBlock() {
        super(DyeColor.CYAN, BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.METAL).pushReaction(PushReaction.DESTROY).noOcclusion());
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[((BedPart)state.getValue(PART)).ordinal()][((Direction)state.getValue(FACING)).get2DDataValue()];
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage((Component)Component.literal((String)"Pentru internare, adu targa langa pat si apasa pe pacient cu mana libera."), true);
        }
        return InteractionResult.sidedSuccess((boolean)level.isClientSide);
    }

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (BedPart part : BedPart.values()) {
                boolean head = part == BedPart.HEAD;
                Direction end = head ? facing : facing.getOpposite();
                int top = head ? 18 : 12;
                VoxelShape frame = switch (end) {
                    case Direction.NORTH -> Block.box((double)0.0, (double)2.0, (double)0.0, (double)16.0, (double)top, (double)1.5);
                    case Direction.SOUTH -> Block.box((double)0.0, (double)2.0, (double)14.5, (double)16.0, (double)top, (double)16.0);
                    case Direction.WEST -> Block.box((double)0.0, (double)2.0, (double)0.0, (double)1.5, (double)top, (double)16.0);
                    default -> Block.box((double)14.5, (double)2.0, (double)0.0, (double)16.0, (double)top, (double)16.0);
                };
                VoxelShape shape = Shapes.or((VoxelShape)Block.box((double)0.5, (double)3.0, (double)0.5, (double)15.5, (double)9.0, (double)15.5), (VoxelShape)frame);
                if (head && facing.getAxis() == Direction.Axis.Z) {
                    shape = Shapes.or((VoxelShape)shape, (VoxelShape[])new VoxelShape[]{Block.box((double)0.0, (double)6.0, (double)1.5, (double)1.0, (double)13.0, (double)15.0), Block.box((double)15.0, (double)6.0, (double)1.5, (double)16.0, (double)13.0, (double)15.0)});
                } else if (head) {
                    shape = Shapes.or((VoxelShape)shape, (VoxelShape[])new VoxelShape[]{Block.box((double)1.5, (double)6.0, (double)0.0, (double)15.0, (double)13.0, (double)1.0), Block.box((double)1.5, (double)6.0, (double)15.0, (double)15.0, (double)13.0, (double)16.0)});
                }
                HospitalBedBlock.SHAPES[part.ordinal()][facing.get2DDataValue()] = shape.optimize();
            }
        }
    }
}
