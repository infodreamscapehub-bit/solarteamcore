package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.HondaCbrStatueDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrStatueVariant;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HondaCbrStatueBlock
extends HorizontalDirectionalBlock {
    public static final BooleanProperty STAND = BooleanProperty.create((String)"stand");
    private static final Map<Direction, VoxelShape> CENTER_KICKSTAND = HondaCbrStatueBlock.rotateAll(Shapes.or((VoxelShape)HondaCbrStatueBlock.box((double)1.2, (double)0.0, (double)0.0, (double)14.0, (double)16.0, (double)16.0), (VoxelShape)HondaCbrStatueBlock.box((double)3.0, (double)16.0, (double)0.0, (double)13.0, (double)23.0, (double)14.0)));
    private static final Map<Direction, VoxelShape> CENTER_STAND = HondaCbrStatueBlock.rotateAll(Shapes.or((VoxelShape)HondaCbrStatueBlock.box((double)1.5, (double)0.0, (double)0.0, (double)14.5, (double)16.0, (double)16.0), (VoxelShape)HondaCbrStatueBlock.box((double)3.0, (double)16.0, (double)0.0, (double)13.0, (double)24.0, (double)14.0)));
    private static final Map<Direction, VoxelShape> FRONT_KICKSTAND = HondaCbrStatueBlock.rotateAll(Shapes.or((VoxelShape)HondaCbrStatueBlock.box((double)2.5, (double)0.0, (double)4.5, (double)13.5, (double)16.0, (double)16.0), (VoxelShape)HondaCbrStatueBlock.box((double)3.5, (double)16.0, (double)8.0, (double)12.5, (double)22.5, (double)16.0)));
    private static final Map<Direction, VoxelShape> FRONT_STAND = HondaCbrStatueBlock.rotateAll(Shapes.or((VoxelShape)HondaCbrStatueBlock.box((double)2.0, (double)0.0, (double)0.5, (double)14.0, (double)16.0, (double)16.0), (VoxelShape)HondaCbrStatueBlock.box((double)3.5, (double)16.0, (double)8.0, (double)12.5, (double)24.0, (double)16.0)));
    private static final Map<Direction, VoxelShape> REAR_KICKSTAND = HondaCbrStatueBlock.rotateAll(Shapes.or((VoxelShape)HondaCbrStatueBlock.box((double)3.0, (double)0.0, (double)0.0, (double)13.0, (double)16.0, (double)10.5), (VoxelShape)HondaCbrStatueBlock.box((double)4.5, (double)16.0, (double)0.0, (double)11.5, (double)21.5, (double)6.5)));
    private static final Map<Direction, VoxelShape> REAR_STAND = HondaCbrStatueBlock.rotateAll(Shapes.or((VoxelShape)HondaCbrStatueBlock.box((double)2.0, (double)0.0, (double)0.0, (double)14.0, (double)16.0, (double)16.0), (VoxelShape)HondaCbrStatueBlock.box((double)4.5, (double)16.0, (double)0.0, (double)11.5, (double)23.5, (double)6.5)));
    private final HondaCbrStatueVariant variant;

    public HondaCbrStatueBlock(HondaCbrStatueVariant variant) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.variant = variant;
        this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH)).setValue((Property)STAND, (Comparable)Boolean.valueOf(false)));
    }

    public HondaCbrStatueVariant getVariant() {
        return this.variant;
    }

    public static Map<Direction, VoxelShape> rotateAll(VoxelShape northShape) {
        EnumMap<Direction, VoxelShape> map = new EnumMap<Direction, VoxelShape>(Direction.class);
        Direction dir = Direction.NORTH;
        VoxelShape current = northShape;
        map.put(dir, current);
        int i = 1;
        while (i < 4) {
            VoxelShape rotated = Shapes.empty();
            for (AABB box : current.toAabbs()) {
                rotated = Shapes.or((VoxelShape)rotated, (VoxelShape)Shapes.box((double)(1.0 - box.maxZ), (double)box.minY, (double)box.minX, (double)(1.0 - box.minZ), (double)box.maxY, (double)box.maxX));
            }
            current = rotated;
            dir = dir.getClockWise();
            map.put(dir, current);
            ++i;
        }
        return map;
    }

    public static VoxelShape shapeForDummy(Part part, Direction facing, boolean stand) {
        return switch (part) {
            default -> throw new IncompatibleClassChangeError();
            case FRONT -> (stand ? FRONT_STAND : FRONT_KICKSTAND).get(facing);
            case REAR -> (stand ? REAR_STAND : REAR_KICKSTAND).get(facing);
        };
    }

    public static BlockPos resolvePartPos(BlockPos anchorPos, Direction facing, Part part) {
        return anchorPos.relative(facing, part.forwardOffset());
    }

    public static boolean toggleStand(Level level, BlockPos anchorPos) {
        BlockState coreState = level.getBlockState(anchorPos);
        if (!(coreState.getBlock() instanceof HondaCbrStatueBlock)) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        boolean nextStand = (Boolean)coreState.getValue((Property)STAND) == false;
        Direction facing = (Direction)coreState.getValue((Property)FACING);
        level.setBlock(anchorPos, (BlockState)coreState.setValue((Property)STAND, (Comparable)Boolean.valueOf(nextStand)), 3);
        Block dummyBlock = (Block)ModBlocks.HONDA_CBR_STATUE_DUMMY.get();
        for (Part part : Part.values()) {
            BlockPos partPos = HondaCbrStatueBlock.resolvePartPos(anchorPos, facing, part);
            BlockState dummyState = level.getBlockState(partPos);
            if (!dummyState.is(dummyBlock)) continue;
            level.setBlock(partPos, (BlockState)dummyState.setValue((Property)STAND, (Comparable)Boolean.valueOf(nextStand)), 3);
        }
        level.playSound(null, anchorPos, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 0.7f, nextStand ? 1.05f : 0.85f);
        return true;
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING, STAND});
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ((Boolean)state.getValue((Property)STAND) != false ? CENTER_STAND : CENTER_KICKSTAND).get(state.getValue((Property)FACING));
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

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos anchorPos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!level.isInWorldBounds(anchorPos)) {
            return null;
        }
        Part[] partArray = Part.values();
        int n = partArray.length;
        int n2 = 0;
        while (n2 < n) {
            Part part = partArray[n2];
            BlockPos partPos = HondaCbrStatueBlock.resolvePartPos(anchorPos, facing, part);
            if (!level.isInWorldBounds(partPos) || !level.getBlockState(partPos).canBeReplaced(context)) {
                return null;
            }
            ++n2;
        }
        return (BlockState)((BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)facing)).setValue((Property)STAND, (Comparable)Boolean.valueOf(false));
    }

    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) {
            return;
        }
        Direction facing = (Direction)state.getValue((Property)FACING);
        boolean stand = (Boolean)state.getValue((Property)STAND);
        Block dummyBlock = (Block)ModBlocks.HONDA_CBR_STATUE_DUMMY.get();
        Part[] partArray = Part.values();
        int n = partArray.length;
        int n2 = 0;
        while (n2 < n) {
            Part part = partArray[n2];
            BlockPos partPos = HondaCbrStatueBlock.resolvePartPos(pos, facing, part);
            BlockState dummyState = (BlockState)((BlockState)((BlockState)dummyBlock.defaultBlockState().setValue((Property)FACING, (Comparable)facing)).setValue((Property)STAND, (Comparable)Boolean.valueOf(stand))).setValue(HondaCbrStatueDummyBlock.PART, (Comparable)(part));
            level.setBlock(partPos, dummyState, 3);
            ++n2;
        }
        return;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        HondaCbrStatueBlock.toggleStand(level, pos);
        return InteractionResult.sidedSuccess((boolean)level.isClientSide());
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            Direction facing = (Direction)state.getValue((Property)FACING);
            Block dummyBlock = (Block)ModBlocks.HONDA_CBR_STATUE_DUMMY.get();
            for (Part part : Part.values()) {
                BlockPos dummyPos = HondaCbrStatueBlock.resolvePartPos(pos, facing, part);
                if (!level.getBlockState(dummyPos).is(dummyBlock)) continue;
                level.setBlock(dummyPos, Blocks.AIR.defaultBlockState(), 35);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"tooltip.vehicle.honda_cbr_statue.size").withStyle(ChatFormatting.GRAY));
        tooltip.add((Component)Component.translatable((String)"tooltip.vehicle.honda_cbr_statue.stand").withStyle(ChatFormatting.YELLOW));
    }

    public static enum Part implements StringRepresentable
    {
        FRONT("front", 1),
        REAR("rear", -1);

        private final String serializedName;
        private final int forwardOffset;

        private Part(String serializedName, int forwardOffset) {
            this.serializedName = serializedName;
            this.forwardOffset = forwardOffset;
        }

        public String getSerializedName() {
            return this.serializedName;
        }

        public int forwardOffset() {
            return this.forwardOffset;
        }
    }
}
