// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public abstract class PoweredVehicleEntity extends VehicleEntity {
    protected PoweredVehicleEntity(EntityType<?> type, Level level) { super(type, level); }
    public boolean getHorn() { return false; }
}
