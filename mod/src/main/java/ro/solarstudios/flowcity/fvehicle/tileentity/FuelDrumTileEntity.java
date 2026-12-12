package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.block.FuelDrumBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.TileFluidHandlerSynced;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class FuelDrumTileEntity
extends TileFluidHandlerSynced {
    public FuelDrumTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.FUEL_DRUM.get(), pos, state, ((FuelDrumBlock)(ModBlocks.FUEL_DRUM.get())).getCapacity());
    }

    public FuelDrumTileEntity(BlockEntityType<?> tileEntityType, BlockPos pos, BlockState state, int capacity) {
        super(tileEntityType, pos, state, capacity);
    }

    public boolean hasFluid() {
        return !this.tank.getFluid().isEmpty();
    }

    public int getAmount() {
        return this.tank.getFluidAmount();
    }

    public int getCapacity() {
        return this.tank.getCapacity();
    }
}
