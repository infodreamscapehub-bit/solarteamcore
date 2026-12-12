package ro.solarstudios.flowcity.fvehicle.tileentity;

import net.minecraft.nbt.CompoundTag;

public interface IFluidTankWriter {
    public void writeTanks(CompoundTag var1);

    public boolean areTanksEmpty();
}
