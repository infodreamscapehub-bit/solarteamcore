package ro.solarstudios.flowcity.fvehicle.client.handler;

import ro.solarstudios.flowcity.fvehicle.client.handler.FuelingHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.SprayCanHandler;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.VehicleRenderRegistry;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Optional;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.fvehicle.compat.SupermanFlightPlayerAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.GrapplingHookPlayerAnimator;

public class PlayerModelHandler {
    public static <T extends Entity> void onPreRender(Player player, PoseStack matrixStack, float partialTicks) {
        Entity ridingEntity = player.getVehicle();
        if (ridingEntity instanceof VehicleEntity) {
            VehicleEntity vehicle = (VehicleEntity)ridingEntity;
            PlayerModelHandler.applyPassengerTransformations(vehicle, player, matrixStack, partialTicks);
            PlayerModelHandler.applyWheelieTransformations(vehicle, player, matrixStack, partialTicks);
        } else {
            GrapplingHookPlayerAnimator.applyPreRenderPoseStack((Player)player, (PoseStack)matrixStack, (float)partialTicks);
            SupermanFlightPlayerAnimator.applyPreRenderPoseStack((Player)player, (PoseStack)matrixStack, (float)partialTicks);
        }
    }

    public static void applyPassengerTransformations(VehicleEntity vehicle, Player player, PoseStack matrixStack, float partialTicks) {
        AbstractVehicleRenderer<?> render;
        float riderScale = vehicle.getProperties().getRiderScale();
        if (riderScale > 0.0f && riderScale != 1.0f) {
            matrixStack.translate(0.0, 0.75, 0.0);
            matrixStack.scale(riderScale, riderScale, riderScale);
            matrixStack.translate(0.0, -0.75, 0.0);
        }
        if ((render = VehicleRenderRegistry.getRenderer(vehicle.getType())) != null) {
            render.applyPlayerRender(vehicle, player, partialTicks, matrixStack);
        }
    }

    public static void applyWheelieTransformations(VehicleEntity vehicle, Player player, PoseStack matrixStack, float partialTicks) {
        if (!(vehicle instanceof LandVehicleEntity)) {
            return;
        }
        LandVehicleEntity landVehicle = (LandVehicleEntity)vehicle;
        if (!landVehicle.canWheelie()) {
            return;
        }
        int seatIndex = vehicle.getSeatTracker().getSeatIndex(player.getUUID());
        if (seatIndex == -1) {
            return;
        }
        VehicleProperties properties = landVehicle.getProperties();
        if (properties.getRearAxelVec() == null) {
            return;
        }
        Seat seat = properties.getSeats().get(seatIndex);
        Vec3 seatVec = seat.getPosition().add(0.0, (double)(properties.getAxleOffset() + properties.getWheelOffset()), 0.0).scale(properties.getBodyPosition().getScale()).scale(0.0625);
        double vehicleScale = properties.getBodyPosition().getScale();
        double playerScale = 1.0666666666666667;
        double offsetX = -(seatVec.x * playerScale);
        double offsetY = (seatVec.y + player.getMyRidingOffset()) * playerScale + 1.5 - (double)properties.getWheelOffset() * 0.0625 * vehicleScale;
        double offsetZ = seatVec.z * playerScale - properties.getRearAxelVec().z * 0.0625 * vehicleScale;
        matrixStack.translate(offsetX, offsetY, offsetZ);
        float wheelieProgress = Mth.lerp((float)partialTicks, (float)landVehicle.prevWheelieCount, (float)landVehicle.wheelieCount) / 4.0f;
        wheelieProgress = (float)(1.0 - Math.pow(1.0 - (double)wheelieProgress, 2.0));
        matrixStack.mulPose(Axis.XP.rotationDegrees(-30.0f * wheelieProgress));
        matrixStack.translate(-offsetX, -offsetY, -offsetZ);
    }

    public static void onSetupAngles(Player player, PlayerModel<Player> model, float partialTick) {
        if (player.equals(Minecraft.getInstance().player) && Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON && Minecraft.getInstance().screen == null) {
            return;
        }
        if (((Optional)ModDataKeys.GAS_PUMP.getValue((Entity)player)).isPresent()) {
            FuelingHandler.applyFuelingPose(player, model);
            return;
        }
        SprayCanHandler.applySprayCanPose(player, model);
        PlayerModelHandler.applyPassengerPose(player, model, partialTick);
    }

    private static void applyPassengerPose(Player player, PlayerModel model, float partialTicks) {
        Entity ridingEntity = player.getVehicle();
        if (!(ridingEntity instanceof VehicleEntity)) {
            return;
        }
        VehicleEntity vehicle = (VehicleEntity)ridingEntity;
        AbstractVehicleRenderer<?> render = VehicleRenderRegistry.getRenderer(vehicle.getType());
        if (render != null) {
            render.applyPlayerModel(vehicle, player, (PlayerModel<AbstractClientPlayer>)model, partialTicks);
        }
    }
}
