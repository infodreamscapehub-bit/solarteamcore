// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public abstract class LandVehicleEntity extends PoweredVehicleEntity {
    public LandVehicleEntity(EntityType<?> type, Level level) { super(type, level); }
}
