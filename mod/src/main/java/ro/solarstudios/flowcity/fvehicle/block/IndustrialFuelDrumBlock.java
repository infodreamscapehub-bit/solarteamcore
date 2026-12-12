package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.block.FuelDrumBlock;
import ro.solarstudios.flowcity.fvehicle.tileentity.IndustrialFuelDrumTileEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class IndustrialFuelDrumBlock
extends FuelDrumBlock {
    @Override
    public int getCapacity() {
        return (Integer)Config.SERVER.industrialFuelDrumCapacity.get();
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IndustrialFuelDrumTileEntity(pos, state);
    }
}
