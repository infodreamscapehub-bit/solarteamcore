package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.HondaCbrStatueBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HondaCbrStatueDummyBlock
extends HorizontalDirectionalBlock {
    public static final EnumProperty<HondaCbrStatueBlock.Part> PART = EnumProperty.create((String)"part", HondaCbrStatueBlock.Part.class);
    public static final BooleanProperty STAND = HondaCbrStatueBlock.STAND;

    public HondaCbrStatueDummyBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
        this.registerDefaultState((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH)).setValue((Property)STAND, (Comparable)Boolean.valueOf(false))).setValue(PART, (Comparable)(HondaCbrStatueBlock.Part.FRONT)));
    }

    public static BlockPos getCorePos(BlockPos pos, BlockState state) {
        return pos.relative((Direction)state.getValue((Property)FACING), -((HondaCbrStatueBlock.Part)(state.getValue(PART))).forwardOffset());
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, STAND, PART});
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return HondaCbrStatueBlock.shapeForDummy((HondaCbrStatueBlock.Part)(state.getValue(PART)), (Direction)state.getValue((Property)FACING), (Boolean)state.getValue((Property)STAND));
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos corePos = HondaCbrStatueDummyBlock.getCorePos(pos, state);
        if (HondaCbrStatueBlock.toggleStand(level, corePos)) {
            return InteractionResult.sidedSuccess((boolean)level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos corePos;
        BlockState coreState;
        if (!level.isClientSide() && (coreState = level.getBlockState(corePos = HondaCbrStatueDummyBlock.getCorePos(pos, state))).getBlock() instanceof HondaCbrStatueBlock) {
            level.destroyBlock(corePos, !player.isCreative());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        BlockPos corePos;
        BlockState coreState;
        if (!state.is(newState.getBlock()) && !level.isClientSide() && (coreState = level.getBlockState(corePos = HondaCbrStatueDummyBlock.getCorePos(pos, state))).getBlock() instanceof HondaCbrStatueBlock) {
            level.setBlock(corePos, Blocks.AIR.defaultBlockState(), 3);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        BlockPos corePos = HondaCbrStatueDummyBlock.getCorePos(pos, state);
        BlockState coreState = level.getBlockState(corePos);
        if (coreState.getBlock() instanceof HondaCbrStatueBlock) {
            return new ItemStack((ItemLike)coreState.getBlock());
        }
        return ItemStack.EMPTY;
    }
}
