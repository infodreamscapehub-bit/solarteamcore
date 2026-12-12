package ro.solarstudios.flowcity.fvehicle.flowcars;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;

/** Randarea masinilor FlowCity: caroseria dintr-un model JSON, volan, girofaruri (daca are), roti de la fVehicle. */
public class FlowCarRenderer extends AbstractLandVehicleRenderer<FlowCarEntity> {
    private final FlowCars.Spec spec;
    private final ResourceLocation body;
    private final ResourceLocation lightsA;
    private final ResourceLocation lightsB;

    public FlowCarRenderer(FlowCars.Spec spec, Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
        this.spec = spec;
        this.body = bodyModel(spec.id);
        this.lightsA = new ResourceLocation("fvehicle", "vehicle/flow/" + spec.id + "_lights_a");
        this.lightsB = new ResourceLocation("fvehicle", "vehicle/flow/" + spec.id + "_lights_b");
    }

    public static ResourceLocation bodyModel(String id) {
        return new ResourceLocation("fvehicle", "vehicle/flow/" + id);
    }

    private static BakedModel model(ResourceLocation rl) {
        return Minecraft.getInstance().getModelManager().getModel(rl);
    }

    @Override
    protected void render(@Nullable FlowCarEntity vehicle, PoseStack matrixStack, MultiBufferSource buffer, float partialTicks, int light) {
        this.renderDamagedPart(vehicle, model(this.body), matrixStack, buffer, light);
        if (this.spec.lights && vehicle != null && vehicle.getSiren()) {
            // girofarurile alterneaza de doua ori pe secunda cand sirena e pornita
            boolean a = (vehicle.tickCount / 10) % 2 == 0;
            this.renderDamagedPart(vehicle, model(a ? this.lightsA : this.lightsB), matrixStack, buffer, 0xF000F0);
        }
        this.renderSteeringWheel(vehicle, SpecialModels.GO_KART_STEERING_WHEEL.getModel(), matrixStack, buffer, light, partialTicks);
    }

    @Override
    public void applyPlayerModel(FlowCarEntity entity, Player player, PlayerModel<AbstractClientPlayer> model, float partialTicks) {
        model.rightLeg.xRot = (float)Math.toRadians(-80.0);
        model.rightLeg.yRot = (float)Math.toRadians(15.0);
        model.leftLeg.xRot = (float)Math.toRadians(-80.0);
        model.leftLeg.yRot = (float)Math.toRadians(-15.0);
        if (entity.getControllingPassenger() == player) {
            float wheelAngle = entity.prevRenderWheelAngle + (entity.renderWheelAngle - entity.prevRenderWheelAngle) * partialTicks;
            float turnRotation = wheelAngle / 45.0f * 6.0f;
            model.rightArm.xRot = (float)Math.toRadians(-65.0f - turnRotation);
            model.rightArm.yRot = (float)Math.toRadians(-7.0);
            model.leftArm.xRot = (float)Math.toRadians(-65.0f + turnRotation);
            model.leftArm.yRot = (float)Math.toRadians(7.0);
        }
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createTransformListForPart(() -> model(this.body), parts, transforms, new EntityRayTracer.MatrixTransformation[0]);
            EntityRayTracer.createFuelPartTransforms(this.spec.type.get(), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms(this.spec.type.get(), parts, transforms);
        };
    }
}
