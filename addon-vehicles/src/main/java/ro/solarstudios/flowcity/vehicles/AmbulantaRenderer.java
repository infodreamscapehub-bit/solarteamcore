package ro.solarstudios.flowcity.vehicles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrcrayfish.vehicle.client.raytrace.RayTraceTransforms;
import com.mrcrayfish.vehicle.client.render.AbstractLandVehicleRenderer;
import com.mrcrayfish.vehicle.entity.properties.VehicleProperties;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;

/** Randarea ambulantei SMURD: caroserie, farurile, girofar albastru/rosu alternant (+ claxon = sirena), roti de la modulul de baza. */
public class AmbulantaRenderer extends AbstractLandVehicleRenderer<AmbulantaEntity> {
    private static final int FULLBRIGHT = 0xF000F0;

    public AmbulantaRenderer(EntityType<AmbulantaEntity> type) {
        super(type, () -> VehicleProperties.get(type));
    }

    @Override
    protected void render(AmbulantaEntity e, PoseStack ms, MultiBufferSource buf, float pt, int light) {
        this.renderDamagedPart(e, FcVehiclesClient.AMB_BODY, ms, buf, light, pt);
        boolean driven = e.getControllingPassenger() != null;
        if (driven) this.renderDamagedPart(e, FcVehiclesClient.AMB_HEADLIGHTS, ms, buf, FULLBRIGHT, pt);
        if (e.getHorn()) {
            boolean phase = (e.tickCount / 4) % 2 == 0;   // ~5 Hz, alternanta albastru/rosu
            this.renderDamagedPart(e, phase ? FcVehiclesClient.AMB_LIGHTS_A : FcVehiclesClient.AMB_LIGHTS_B, ms, buf, FULLBRIGHT, pt);
        }
    }

    @Override
    public RayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {};
    }
}
