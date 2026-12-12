package ro.solarstudios.flowcity.fvehicle.common;

import ro.solarstudios.flowcity.fvehicle.entity.IWheelType;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

public class SurfaceHelper {
    public static SurfaceType getSurfaceTypeForMaterial(BlockState state) {
        if (state.is(BlockTags.DIRT) || state.is(Tags.Blocks.GRAVEL) || state.is(BlockTags.SAND) || state.is(BlockTags.WOOL) || state.is(Blocks.SPONGE)) {
            return SurfaceType.DIRT;
        }
        if (state.isSolid() || state.is(Tags.Blocks.STONE) || state.is(BlockTags.SHULKER_BOXES) || state.is(Tags.Blocks.GLASS)) {
            return SurfaceType.SOLID;
        }
        if (!(state.is(BlockTags.SNOW) || state.is(BlockTags.ICE) || state.is(BlockTags.LEAVES))) {
            return SurfaceType.NONE;
        }
        return SurfaceType.SNOW;
    }

    public static float getSurfaceModifier(PoweredVehicleEntity vehicle) {
        VehicleProperties properties = vehicle.getProperties();
        List<Wheel> wheels = properties.getWheels();
        if (!vehicle.hasWheelStack() || wheels.isEmpty()) {
            return 1.0f;
        }
        Optional<IWheelType> optional = vehicle.getWheelType();
        if (!optional.isPresent()) {
            return 1.0f;
        }
        int wheelCount = 0;
        float surfaceModifier = 0.0f;
        int i = 0;
        while (i < wheels.size()) {
            double wheelX = vehicle.getWheelPositions()[i * 3];
            double wheelY = vehicle.getWheelPositions()[i * 3 + 1];
            double wheelZ = vehicle.getWheelPositions()[i * 3 + 2];
            int x = Mth.floor((double)(vehicle.getX() + wheelX));
            int y = Mth.floor((double)(vehicle.getY() + wheelY - 0.2));
            int z = Mth.floor((double)(vehicle.getZ() + wheelZ));
            BlockState state = vehicle.level().getBlockState(new BlockPos(x, y, z));
            SurfaceType surfaceType = SurfaceHelper.getSurfaceTypeForMaterial(state);
            if (surfaceType != SurfaceType.NONE) {
                IWheelType wheelType = optional.get();
                surfaceModifier += 1.0f - surfaceType.wheelFunction.apply(wheelType).floatValue();
                ++wheelCount;
            }
            ++i;
        }
        return 1.0f - surfaceModifier / Math.max(1.0f, (float)wheelCount);
    }

    public static enum SurfaceType {
        SOLID(IWheelType::getRoadMultiplier),
        DIRT(IWheelType::getDirtMultiplier),
        SNOW(IWheelType::getSnowMultiplier),
        NONE(type -> Float.valueOf(0.0f));

        private Function<IWheelType, Float> wheelFunction;

        private SurfaceType(Function<IWheelType, Float> wheelFunction) {
            this.wheelFunction = wheelFunction;
        }
    }
}
