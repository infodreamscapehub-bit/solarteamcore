package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.TileFluidHandlerSynced;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class GasPumpTankTileEntity
extends TileFluidHandlerSynced {
    public GasPumpTankTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.GAS_PUMP_TANK.get(), pos, state, (Integer)Config.SERVER.gasPumpCapacity.get());
    }
}
