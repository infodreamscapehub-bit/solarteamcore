package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.block.FuelDrumBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.FuelDrumTileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class IndustrialFuelDrumTileEntity
extends FuelDrumTileEntity {
    public IndustrialFuelDrumTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.INDUSTRIAL_FUEL_DRUM.get(), pos, state, ((FuelDrumBlock)(ModBlocks.INDUSTRIAL_FUEL_DRUM.get())).getCapacity());
    }
}
