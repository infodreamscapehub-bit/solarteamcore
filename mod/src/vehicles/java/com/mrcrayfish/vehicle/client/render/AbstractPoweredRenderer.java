// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.client.render;

import com.mrcrayfish.vehicle.entity.PoweredVehicleEntity;
import com.mrcrayfish.vehicle.entity.properties.VehicleProperties;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;

public abstract class AbstractPoweredRenderer<T extends PoweredVehicleEntity> extends AbstractVehicleRenderer<T> {
    public AbstractPoweredRenderer(EntityType<T> type, Supplier<VehicleProperties> properties) { super(type, properties); }
}
