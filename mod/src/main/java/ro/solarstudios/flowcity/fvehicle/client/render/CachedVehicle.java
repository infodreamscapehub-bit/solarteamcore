package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.VehicleRenderRegistry;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import net.minecraft.world.entity.EntityType;

public class CachedVehicle {
    private final EntityType<?> type;
    private final VehicleProperties properties;
    private final AbstractVehicleRenderer<?> renderer;

    public CachedVehicle(EntityType<?> type) {
        this.type = type;
        this.properties = VehicleProperties.get(type);
        this.renderer = VehicleRenderRegistry.getRendererFunction(type);
    }

    public EntityType<?> getType() {
        return this.type;
    }

    public VehicleProperties getProperties() {
        return this.properties;
    }

    public AbstractVehicleRenderer<?> getRenderer() {
        return this.renderer;
    }
}
