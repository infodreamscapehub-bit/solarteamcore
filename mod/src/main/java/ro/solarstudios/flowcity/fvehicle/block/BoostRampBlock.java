package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.RotatedObjectBlock;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.tileentity.BoostTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.StateHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

public class BoostRampBlock
extends RotatedObjectBlock {
    public static final BooleanProperty STACKED = BooleanProperty.create((String)"stacked");
    public static final BooleanProperty LEFT = BooleanProperty.create((String)"left");
    public static final BooleanProperty RIGHT = BooleanProperty.create((String)"right");

    public BoostRampBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0f));
    }

    public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
        Direction facing;
        if (entity instanceof PoweredVehicleEntity && entity.getControllingPassenger() != null && (facing = (Direction)state.getValue((Property)DIRECTION)) == entity.getDirection()) {
            PoweredVehicleEntity poweredVehicle;
            float speedMultiplier = 0.0f;
            BlockEntity tileEntity = world.getBlockEntity(pos);
            if (tileEntity instanceof BoostTileEntity) {
                speedMultiplier = ((BoostTileEntity)tileEntity).getSpeedMultiplier();
            }
            if (!(poweredVehicle = (PoweredVehicleEntity)entity).isBoosting()) {
                world.playSound(null, pos, (SoundEvent)ModSounds.BLOCK_BOOST_PAD_BOOST.get(), SoundSource.BLOCKS, 2.0f, 0.5f);
            }
            poweredVehicle.setBoosting(true);
            poweredVehicle.setLaunching(2);
            poweredVehicle.currentSpeed = poweredVehicle.getActualMaxSpeed();
            poweredVehicle.speedMultiplier = speedMultiplier;
            Vec3 motion = poweredVehicle.getDeltaMovement();
            poweredVehicle.setDeltaMovement(new Vec3(motion.x, (double)poweredVehicle.currentSpeed * 0.5 / 72.0 + 0.1, motion.z));
        }
    }

    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState, LevelAccessor world, BlockPos pos, BlockPos neighbourPos) {
        return this.getRampState(state, world, pos, (Direction)state.getValue((Property)DIRECTION));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.getRampState(this.defaultBlockState(), (LevelAccessor)context.getLevel(), context.getClickedPos(), context.getHorizontalDirection());
    }

    private BlockState getRampState(BlockState state, LevelAccessor world, BlockPos pos, Direction facing) {
        state = (BlockState)state.setValue((Property)LEFT, (Comparable)Boolean.valueOf(false));
        state = (BlockState)state.setValue((Property)RIGHT, (Comparable)Boolean.valueOf(false));
        if (StateHelper.getBlock((LevelReader)world, pos, facing, StateHelper.RelativeDirection.LEFT) == this && StateHelper.getRotation((LevelReader)world, pos, facing, StateHelper.RelativeDirection.LEFT) == StateHelper.RelativeDirection.DOWN) {
            state = (BlockState)state.setValue((Property)RIGHT, (Comparable)Boolean.valueOf(true));
        }
        if (StateHelper.getBlock((LevelReader)world, pos, facing, StateHelper.RelativeDirection.RIGHT) == this && StateHelper.getRotation((LevelReader)world, pos, facing, StateHelper.RelativeDirection.RIGHT) == StateHelper.RelativeDirection.DOWN) {
            state = (BlockState)state.setValue((Property)LEFT, (Comparable)Boolean.valueOf(true));
        }
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{STACKED});
        builder.add(new Property[]{LEFT});
        builder.add(new Property[]{RIGHT});
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoostTileEntity(pos, state, 1.0f);
    }
}
