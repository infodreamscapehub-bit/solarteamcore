// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.common;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public class VehicleRegistry {
    public static synchronized void registerVehicle(Entry<?> entry) {}
    public record Entry<T extends EntityType<?>>(ResourceLocation name, Supplier<T> entityType) {}
}
