package ro.solarstudios.flowcity.vehicles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrcrayfish.vehicle.client.model.ComponentModel;
import com.mrcrayfish.vehicle.client.raytrace.RayTraceTransforms;
import com.mrcrayfish.vehicle.client.render.AbstractLandVehicleRenderer;
import com.mrcrayfish.vehicle.entity.properties.VehicleProperties;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;

/** Randarea vehiculelor din pachetul FlowCity (caroserie dintr-un singur model; roti si piese de la modulul de baza). */
public class CityVehicleRenderer extends AbstractLandVehicleRenderer<CityVehicleEntity> {
    private final ComponentModel body;

    public CityVehicleRenderer(EntityType<CityVehicleEntity> type, ComponentModel body) {
        super(type, () -> VehicleProperties.get(type));
        this.body = body;
    }

    @Override
    protected void render(CityVehicleEntity e, PoseStack ms, MultiBufferSource buf, float pt, int light) {
        this.renderDamagedPart(e, body, ms, buf, light, pt);
    }

    @Override
    public RayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {};
    }
}
