package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.TileEntitySynced;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class BoostTileEntity
extends TileEntitySynced {
    private float speedMultiplier;

    public BoostTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.BOOST.get(), pos, state);
    }

    public BoostTileEntity(BlockPos pos, BlockState state, float defaultSpeedMultiplier) {
        super((BlockEntityType)ModTileEntities.BOOST.get(), pos, state);
        this.speedMultiplier = defaultSpeedMultiplier;
    }

    public float getSpeedMultiplier() {
        return this.speedMultiplier;
    }

    public void load(CompoundTag compound) {
        super.load(compound);
        if (compound.contains("SpeedMultiplier", 5)) {
            this.speedMultiplier = compound.getFloat("SpeedMultiplier");
        }
    }

    public void saveAdditional(CompoundTag compound) {
        super.saveAdditional(compound);
        compound.putFloat("SpeedMultiplier", this.speedMultiplier);
    }
}
