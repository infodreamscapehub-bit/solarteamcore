package ro.solarstudios.flowcity.vehicles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrcrayfish.vehicle.client.raytrace.RayTraceTransforms;
import com.mrcrayfish.vehicle.client.render.AbstractLandVehicleRenderer;
import com.mrcrayfish.vehicle.entity.properties.VehicleProperties;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;

/** Randarea Logan PD: caroserie, farurile, girofar albastru/rosu alternant (+ claxon = sirena), roti de la modulul de baza. */
public class LoganPdRenderer extends AbstractLandVehicleRenderer<LoganPdEntity> {
    private static final int FULLBRIGHT = 0xF000F0;

    public LoganPdRenderer(EntityType<LoganPdEntity> type) {
        super(type, () -> VehicleProperties.get(type));
    }

    @Override
    protected void render(LoganPdEntity e, PoseStack ms, MultiBufferSource buf, float pt, int light) {
        this.renderDamagedPart(e, FcVehiclesClient.LOGAN_BODY, ms, buf, light, pt);
        boolean driven = e.getControllingPassenger() != null;
        if (driven) this.renderDamagedPart(e, FcVehiclesClient.LOGAN_HEADLIGHTS, ms, buf, FULLBRIGHT, pt);
        if (e.getHorn()) {
            boolean phase = (e.tickCount / 4) % 2 == 0;   // ~5 Hz, alternanta albastru/rosu
            this.renderDamagedPart(e, phase ? FcVehiclesClient.LOGAN_LIGHTS_A : FcVehiclesClient.LOGAN_LIGHTS_B, ms, buf, FULLBRIGHT, pt);
        }
    }

    @Override
    public RayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {};
    }
}
