package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public class VehicleData {
    public UUID getGarageId() { return new UUID(0, 0); }
    public CompoundTag getVehicleTag() { return null; }
    public UUID getEntityUUID() { return null; }
    public boolean isStored() { return true; }
    public boolean isLocked() { return false; }
    public String getPlate() { return ""; }
    public String getCustomName() { return ""; }
}
