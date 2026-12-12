package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignDummyBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.tileentity.EgkMotorsportSignBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class EgkMotorsportSignBlock
extends BaseEntityBlock {
    public static final int MIN_DX = -2;
    public static final int MAX_DX = 3;
    public static final int HEIGHT = 2;
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    protected static final VoxelShape SHAPE_NORTH = Block.box((double)0.0, (double)0.0, (double)9.0, (double)16.0, (double)16.0, (double)16.0);
    protected static final VoxelShape SHAPE_SOUTH = Block.box((double)0.0, (double)0.0, (double)0.0, (double)16.0, (double)16.0, (double)7.0);
    protected static final VoxelShape SHAPE_EAST = Block.box((double)0.0, (double)0.0, (double)0.0, (double)7.0, (double)16.0, (double)16.0);
    protected static final VoxelShape SHAPE_WEST = Block.box((double)9.0, (double)0.0, (double)0.0, (double)16.0, (double)16.0, (double)16.0);

    public EgkMotorsportSignBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0f, 6.0f).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.hasProperty((Property)LIT) && (Boolean)state.getValue((Property)LIT) != false ? 14 : 0));
        this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH)).setValue((Property)LIT, (Comparable)Boolean.valueOf(true)));
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, LIT});
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EgkMotorsportSignBlockEntity(pos, state);
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    public static VoxelShape shapeForFacing(Direction facing) {
        return switch (facing) {
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return EgkMotorsportSignBlock.shapeForFacing((Direction)state.getValue((Property)FACING));
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    public static Direction screenRight(Direction facing) {
        Direction safe = facing != null && facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        return safe.getCounterClockWise();
    }

    public static BlockPos computeCellPos(BlockPos anchorPos, Direction facing, int dx, int dy) {
        return anchorPos.above(dy).relative(EgkMotorsportSignBlock.screenRight(facing), dx);
    }

    public static Direction resolvePlacementFacing(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        return clickedFace.getAxis().isHorizontal() ? clickedFace : context.getHorizontalDirection().getOpposite();
    }

    public static boolean canPlaceSignAt(LevelReader level, BlockPos anchorPos, Direction facing, @Nullable BlockPlaceContext context) {
        if (anchorPos.getY() < level.getMinBuildHeight() || anchorPos.getY() + 1 >= level.getMaxBuildHeight()) {
            return false;
        }
        if (!EgkMotorsportSignBlock.isReplaceable(level, anchorPos, context)) {
            return false;
        }
        EgkMotorsportSignDummyBlock.Part[] partArray = EgkMotorsportSignDummyBlock.Part.values();
        int n = partArray.length;
        int n2 = 0;
        while (n2 < n) {
            EgkMotorsportSignDummyBlock.Part part = partArray[n2];
            BlockPos partPos = EgkMotorsportSignBlock.computeCellPos(anchorPos, facing, part.dx(), part.dy());
            if (!EgkMotorsportSignBlock.isReplaceable(level, partPos, context)) {
                return false;
            }
            ++n2;
        }
        return true;
    }

    private static boolean isReplaceable(LevelReader level, BlockPos pos, @Nullable BlockPlaceContext context) {
        Level world;
        if (level instanceof Level && !(world = (Level)level).getWorldBorder().isWithinBounds(pos)) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (context != null) {
            return existing.canBeReplaced(context);
        }
        return existing.canBeReplaced();
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = EgkMotorsportSignBlock.resolvePlacementFacing(context);
        BlockPos anchorPos = context.getClickedPos();
        if (!EgkMotorsportSignBlock.canPlaceSignAt((LevelReader)context.getLevel(), anchorPos, facing, context)) {
            return null;
        }
        return (BlockState)((BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)facing)).setValue((Property)LIT, (Comparable)Boolean.valueOf(true));
    }

    public void setPlacedBy(Level level, BlockPos controllerPos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, controllerPos, state, placer, stack);
        if (level.isClientSide()) {
            return;
        }
        Direction facing = (Direction)state.getValue((Property)FACING);
        boolean lit = (Boolean)state.getValue((Property)LIT);
        Block dummyBlock = (Block)ModBlocks.EGK_MOTORSPORT_SIGN_DUMMY.get();
        EgkMotorsportSignDummyBlock.Part[] partArray = EgkMotorsportSignDummyBlock.Part.values();
        int n = partArray.length;
        int n2 = 0;
        while (n2 < n) {
            EgkMotorsportSignDummyBlock.Part part = partArray[n2];
            BlockPos target = EgkMotorsportSignBlock.computeCellPos(controllerPos, facing, part.dx(), part.dy());
            BlockState dummyState = (BlockState)((BlockState)((BlockState)dummyBlock.defaultBlockState().setValue((Property)EgkMotorsportSignDummyBlock.FACING, (Comparable)facing)).setValue((Property)EgkMotorsportSignDummyBlock.LIT, (Comparable)Boolean.valueOf(lit))).setValue(EgkMotorsportSignDummyBlock.PART, (Comparable)(part));
            level.setBlock(target, dummyState, 3);
            ++n2;
        }
        return;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        EgkMotorsportSignBlock.toggleLights(level, pos);
        return InteractionResult.CONSUME;
    }

    public static void toggleLights(Level level, BlockPos controllerPos) {
        BlockState state = level.getBlockState(controllerPos);
        if (!(state.getBlock() instanceof EgkMotorsportSignBlock)) {
            return;
        }
        boolean nextLit = (Boolean)state.getValue((Property)LIT) == false;
        Direction facing = (Direction)state.getValue((Property)FACING);
        level.setBlock(controllerPos, (BlockState)state.setValue((Property)LIT, (Comparable)Boolean.valueOf(nextLit)), 3);
        for (EgkMotorsportSignDummyBlock.Part part : EgkMotorsportSignDummyBlock.Part.values()) {
            BlockPos partPos = EgkMotorsportSignBlock.computeCellPos(controllerPos, facing, part.dx(), part.dy());
            BlockState partState = level.getBlockState(partPos);
            if (!(partState.getBlock() instanceof EgkMotorsportSignDummyBlock)) continue;
            level.setBlock(partPos, (BlockState)partState.setValue((Property)EgkMotorsportSignDummyBlock.LIT, (Comparable)Boolean.valueOf(nextLit)), 3);
        }
        level.playSound(null, controllerPos, nextLit ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.75f, nextLit ? 1.15f : 0.85f);
    }

    public void onRemove(BlockState state, Level level, BlockPos controllerPos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide() && !state.is(newState.getBlock())) {
            Direction facing = (Direction)state.getValue((Property)FACING);
            for (EgkMotorsportSignDummyBlock.Part part : EgkMotorsportSignDummyBlock.Part.values()) {
                BlockPos partPos = EgkMotorsportSignBlock.computeCellPos(controllerPos, facing, part.dx(), part.dy());
                if (!(level.getBlockState(partPos).getBlock() instanceof EgkMotorsportSignDummyBlock)) continue;
                level.setBlock(partPos, Blocks.AIR.defaultBlockState(), 35);
            }
        }
        super.onRemove(state, level, controllerPos, newState, isMoving);
    }

    public BlockState rotate(BlockState state, Rotation rotation) {
        return (BlockState)state.setValue((Property)FACING, (Comparable)rotation.rotate((Direction)state.getValue((Property)FACING)));
    }

    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation((Direction)state.getValue((Property)FACING)));
    }

    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"tooltip.vehicle.egk_motorsport_sign.size").withStyle(ChatFormatting.GOLD));
        tooltip.add((Component)Component.translatable((String)"tooltip.vehicle.egk_motorsport_sign.hint").withStyle(ChatFormatting.GRAY));
    }
}
