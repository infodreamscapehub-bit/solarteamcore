package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.mrcray.boat;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractBoatRenderer;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.boat.AluminumBoatEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class AluminumBoatRenderer
extends AbstractBoatRenderer<AluminumBoatEntity> {
    private final ModelPart noWater;

    public AluminumBoatRenderer(Supplier<VehicleProperties> properties) {
        super(properties);
        MeshDefinition meshDefinition = new MeshDefinition();
        PartDefinition rootPartDefinition = meshDefinition.getRoot();
        rootPartDefinition.addOrReplaceChild("no_water", CubeListBuilder.create().texOffs(0, 0).addBox(-15.0f, -6.0f, -21.0f, 30.0f, 8.0f, 35.0f), PartPose.ZERO);
        this.noWater = rootPartDefinition.bake(128, 64);
    }

    @Override
    protected void render(@Nullable AluminumBoatEntity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        this.renderDamagedPart(vehicle, SpecialModels.ALUMINUM_BOAT_BODY.getModel(), matrixStack, renderTypeBuffer, light);
        VertexConsumer buffer = renderTypeBuffer.getBuffer(RenderType.waterMask());
        this.noWater.render(matrixStack, buffer, light, OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void applyPlayerModel(AluminumBoatEntity entity, Player player, PlayerModel model, float partialTicks) {
        model.rightLeg.xRot = (float)Math.toRadians(-85.0);
        model.rightLeg.yRot = (float)Math.toRadians(20.0);
        model.leftLeg.xRot = (float)Math.toRadians(-85.0);
        model.leftLeg.yRot = (float)Math.toRadians(-20.0);
    }

    @Override
    public void applyPlayerRender(AluminumBoatEntity entity, Player player, float partialTicks, PoseStack matrixStack) {
        int index = entity.getSeatTracker().getSeatIndex(player.getUUID());
        if (index != -1) {
            VehicleProperties properties = entity.getProperties();
            Seat seat = properties.getSeats().get(index);
            Vec3 seatVec = seat.getPosition().add(0.0, (double)(properties.getAxleOffset() + properties.getWheelOffset()), 0.0).scale(properties.getBodyPosition().getScale()).multiply(-1.0, 1.0, 1.0).scale(0.0625);
            double scale = 1.0666666666666667;
            double offsetX = -seatVec.x * scale;
            double offsetY = (seatVec.y + player.getMyRidingOffset()) * scale + 1.5;
            double offsetZ = seatVec.z * scale;
            matrixStack.translate(offsetX, offsetY, offsetZ);
            float currentSpeedNormal = (entity.prevCurrentSpeed + (entity.currentSpeed - entity.prevCurrentSpeed) * partialTicks) / entity.getMaxSpeed();
            float turnAngleNormal = (entity.prevTurnAngle + (entity.turnAngle - entity.prevTurnAngle) * partialTicks) / (float)entity.getMaxTurnAngle();
            matrixStack.mulPose(Axis.XP.rotationDegrees(-8.0f * Math.min(1.0f, currentSpeedNormal)));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(turnAngleNormal * currentSpeedNormal * 15.0f));
            matrixStack.translate(-offsetX, -offsetY, -offsetZ);
            matrixStack.translate(0.0, 0.1, 0.0);
        }
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (entityRayTracer, transforms, parts) -> {
            EntityRayTracer.createTransformListForPart((ISpecialModel)SpecialModels.ALUMINUM_BOAT_BODY, (HashMap<EntityRayTracer.RayTracePart, List<EntityRayTracer.MatrixTransformation>>)parts, (List<EntityRayTracer.MatrixTransformation>)transforms, new EntityRayTracer.MatrixTransformation[0]);
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.ALUMINUM_BOAT.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
        };
    }
}
