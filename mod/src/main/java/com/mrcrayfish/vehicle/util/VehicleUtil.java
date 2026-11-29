// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.util;

import com.mrcrayfish.vehicle.client.render.AbstractVehicleRenderer;
import com.mrcrayfish.vehicle.entity.VehicleEntity;
import java.util.function.Function;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;

public class VehicleUtil {
    public static <T extends VehicleEntity> void registerVehicleRenderer(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type,
                                                                          Function<EntityType<T>, AbstractVehicleRenderer<T>> factory) {}
}
