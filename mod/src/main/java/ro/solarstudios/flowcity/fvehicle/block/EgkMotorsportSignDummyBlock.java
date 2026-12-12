package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EgkMotorsportSignDummyBlock
extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final EnumProperty<Part> PART = EnumProperty.create((String)"part", Part.class);

    public EgkMotorsportSignDummyBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0f, 6.0f).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.hasProperty((Property)LIT) && (Boolean)state.getValue((Property)LIT) != false ? 14 : 0));
        this.registerDefaultState((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH)).setValue((Property)LIT, (Comparable)Boolean.valueOf(true))).setValue(PART, (Comparable)(Part.BOTTOM_LEFT_2)));
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, LIT, PART});
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    public static BlockPos getControllerPos(BlockPos dummyPos, BlockState state) {
        return EgkMotorsportSignDummyBlock.getControllerPos(dummyPos, (Direction)state.getValue((Property)FACING), (Part)(state.getValue(PART)));
    }

    public static BlockPos getControllerPos(BlockPos dummyPos, Direction facing, Part part) {
        Direction right = EgkMotorsportSignBlock.screenRight(facing);
        return dummyPos.below(part.dy()).relative(right, -part.dx());
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return EgkMotorsportSignBlock.shapeForFacing((Direction)state.getValue((Property)FACING));
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return new ItemStack((ItemLike)ModItems.EGK_MOTORSPORT_SIGN.get());
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos controllerPos = EgkMotorsportSignDummyBlock.getControllerPos(pos, state);
        if (level.getBlockState(controllerPos).getBlock() instanceof EgkMotorsportSignBlock) {
            EgkMotorsportSignBlock.toggleLights(level, controllerPos);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos controllerPos;
        if (!level.isClientSide() && level.getBlockState(controllerPos = EgkMotorsportSignDummyBlock.getControllerPos(pos, state)).getBlock() instanceof EgkMotorsportSignBlock) {
            level.destroyBlock(controllerPos, !player.isCreative());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        BlockPos controllerPos;
        if (!level.isClientSide() && !state.is(newState.getBlock()) && level.getBlockState(controllerPos = EgkMotorsportSignDummyBlock.getControllerPos(pos, state)).getBlock() instanceof EgkMotorsportSignBlock) {
            level.destroyBlock(controllerPos, false);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public static enum Part implements StringRepresentable
    {
        BOTTOM_LEFT_2("bottom_left_2", -2, 0),
        BOTTOM_LEFT_1("bottom_left_1", -1, 0),
        BOTTOM_RIGHT_1("bottom_right_1", 1, 0),
        BOTTOM_RIGHT_2("bottom_right_2", 2, 0),
        BOTTOM_RIGHT_3("bottom_right_3", 3, 0),
        TOP_LEFT_2("top_left_2", -2, 1),
        TOP_LEFT_1("top_left_1", -1, 1),
        TOP_CENTER("top_center", 0, 1),
        TOP_RIGHT_1("top_right_1", 1, 1),
        TOP_RIGHT_2("top_right_2", 2, 1),
        TOP_RIGHT_3("top_right_3", 3, 1);

        private final String serializedName;
        private final int dx;
        private final int dy;

        private Part(String serializedName, int dx, int dy) {
            this.serializedName = serializedName;
            this.dx = dx;
            this.dy = dy;
        }

        public int dx() {
            return this.dx;
        }

        public int dy() {
            return this.dy;
        }

        public String getSerializedName() {
            return this.serializedName;
        }
    }
}
