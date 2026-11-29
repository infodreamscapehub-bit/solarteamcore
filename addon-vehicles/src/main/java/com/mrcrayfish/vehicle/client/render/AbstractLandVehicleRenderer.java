// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.client.render;

import com.mrcrayfish.vehicle.entity.LandVehicleEntity;
import com.mrcrayfish.vehicle.entity.properties.VehicleProperties;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;

public abstract class AbstractLandVehicleRenderer<T extends LandVehicleEntity> extends AbstractPoweredRenderer<T> {
    public AbstractLandVehicleRenderer(EntityType<T> type, Supplier<VehicleProperties> properties) { super(type, properties); }
}
