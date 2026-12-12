package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.ArticulatedVehicleRayTraceHandler;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractPoweredRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.WheelValveClientRenderer;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import ro.solarstudios.flowcity.fvehicle.item.SpoilerItem;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractLandVehicleRenderer<T extends LandVehicleEntity>
extends AbstractPoweredRenderer<T> {
    protected final AbstractVehicleRenderer.PropertyFunction<T, Float> wheelAngleProperty = new AbstractVehicleRenderer.PropertyFunction<>(t -> Float.valueOf(t.wheelAngle), Float.valueOf(0.0f));
    protected final AbstractVehicleRenderer.PropertyFunction<T, Float> prevWheelAngleProperty = new AbstractVehicleRenderer.PropertyFunction<>(t -> Float.valueOf(t.prevWheelAngle), Float.valueOf(0.0f));
    protected static final ResourceLocation WHEEL_FLAT_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_wheel_flat.geo.json");
    protected static final ResourceLocation WHEEL_RIM_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_wheel_rim.geo.json");
    private static final ResourceLocation WHEEL_DAMAGE_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/dacia/dacia_1310_v2_elements.png");

    public AbstractLandVehicleRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    @Override
    public void setupTransformsAndRender(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        matrixStack.pushPose();
        VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
        if (vehicle != null) {
            matrixStack.pushPose();
            float additionalYaw = ((LandVehicleEntity)vehicle).prevAdditionalYaw + (((LandVehicleEntity)vehicle).additionalYaw - ((LandVehicleEntity)vehicle).prevAdditionalYaw) * partialTicks;
            matrixStack.mulPose(Axis.YP.rotationDegrees(additionalYaw));
            this.renderWheelServiceHighlight(vehicle, matrixStack, renderTypeBuffer, partialTicks);
            matrixStack.popPose();
        }
        PartPosition bodyPosition = properties.getBodyPosition();
        matrixStack.mulPose(Axis.XP.rotationDegrees((float)bodyPosition.getRotX()));
        matrixStack.mulPose(Axis.YP.rotationDegrees((float)bodyPosition.getRotY()));
        matrixStack.mulPose(Axis.ZP.rotationDegrees((float)bodyPosition.getRotZ()));
        if (vehicle != null) {
            float additionalYaw = ((LandVehicleEntity)vehicle).prevAdditionalYaw + (((LandVehicleEntity)vehicle).additionalYaw - ((LandVehicleEntity)vehicle).prevAdditionalYaw) * partialTicks;
            matrixStack.mulPose(Axis.YP.rotationDegrees(additionalYaw));
        }
        matrixStack.translate(bodyPosition.getX(), bodyPosition.getY(), bodyPosition.getZ());
        if (((Boolean)this.towTrailerProperty.get(vehicle)).booleanValue()) {
            matrixStack.pushPose();
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
            Vec3 towBarOffset = properties.getTowBarPosition();
            matrixStack.translate(towBarOffset.x * 0.0625, towBarOffset.y * 0.0625 + 0.5, -towBarOffset.z * 0.0625);
            RenderUtil.renderColoredModel(this.getTowBarModel().getModel(), ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, -1, light, OverlayTexture.NO_OVERLAY);
            matrixStack.popPose();
        }
        matrixStack.scale((float)bodyPosition.getScale(), (float)bodyPosition.getScale(), (float)bodyPosition.getScale());
        matrixStack.translate(0.0, 0.5, 0.0);
        matrixStack.translate(0.0, (double)properties.getAxleOffset() * 0.0625, 0.0);
        matrixStack.translate(0.0, (double)properties.getWheelOffset() * 0.0625, 0.0);
        if (vehicle != null && ((LandVehicleEntity)vehicle).canWheelie()) {
            if (properties.getRearAxelVec() == null) {
                return;
            }
            matrixStack.translate(0.0, -0.5, 0.0);
            matrixStack.translate(0.0, (double)(-properties.getAxleOffset()) * 0.0625, 0.0);
            matrixStack.translate(0.0, 0.0, properties.getRearAxelVec().z * 0.0625);
            float wheelieProgress = Mth.lerp((float)partialTicks, (float)((LandVehicleEntity)vehicle).prevWheelieCount, (float)((LandVehicleEntity)vehicle).wheelieCount) / 4.0f;
            wheelieProgress = (float)(1.0 - Math.pow(1.0 - (double)wheelieProgress, 2.0));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-30.0f * wheelieProgress));
            matrixStack.translate(0.0, 0.0, -properties.getRearAxelVec().z * 0.0625);
            matrixStack.translate(0.0, (double)properties.getAxleOffset() * 0.0625, 0.0);
            matrixStack.translate(0.0, 0.5, 0.0);
        }
        matrixStack.pushPose();
        this.applyDamagedWheelChassisSag(vehicle, properties, matrixStack);
        String jsonBody = this.jsonBodyId();
        if (ro.solarstudios.flowcity.fvehicle.flowcars.SportBodies.has(jsonBody)) {
            this.GEO_RENDERER.skip = true;
            this.renderDamagedPart(vehicle, ro.solarstudios.flowcity.fvehicle.flowcars.SportBodies.model(jsonBody), matrixStack, renderTypeBuffer, light);
        }
        this.render(vehicle, matrixStack, renderTypeBuffer, partialTicks, light);
        this.renderEngine(vehicle, matrixStack, renderTypeBuffer, light);
        this.renderFuelPort(vehicle, matrixStack, renderTypeBuffer, light);
        this.renderKeyPort(vehicle, matrixStack, renderTypeBuffer, light);
        this.renderTrunkHandle(vehicle, matrixStack, renderTypeBuffer, light);
        this.renderSpoiler(vehicle, matrixStack, renderTypeBuffer, light, partialTicks);
        matrixStack.popPose();
        this.renderRoadWheels(vehicle, properties, matrixStack, renderTypeBuffer, partialTicks, light);
        this.renderSteeringDebug(matrixStack, properties, vehicle);
        matrixStack.popPose();
    }

    protected void applyDamagedWheelChassisSag(@Nullable T vehicle, VehicleProperties properties, PoseStack matrixStack) {
        if (vehicle == null || vehicle instanceof ArticulatedVehicleEntity || vehicle.getVehicle() instanceof EntityJack) {
            return;
        }
        if (!((WheeledVehicleEntity)vehicle).hasServiceableWheels() || !((WheeledVehicleEntity)vehicle).hasDamagedWheels() && ((WheeledVehicleEntity)vehicle).hasAllWheelsInstalled()) {
            return;
        }
        PartPosition body = properties.getBodyPosition();
        float roll = 0.0f;
        float pitch = 0.0f;
        float drop = 0.0f;
        int count = ((WheeledVehicleEntity)vehicle).wheelCount();
        for (int i = 0; i < count; ++i) {
            float weight;
            weight = !((WheeledVehicleEntity)vehicle).hasWheel(i) ? 1.0f : (((WheeledVehicleEntity)vehicle).isWheelDamaged(i) ? 0.55f : 0.0f);
            if (weight <= 0.0f) continue;
            Vec3 hub = ((WheeledVehicleEntity)vehicle).localHub(i).subtract(body.getX(), body.getY(), body.getZ());
            if (!(vehicle instanceof MotorcycleEntity)) {
                roll = Math.abs(hub.x) > 0.05 ? (roll += (hub.x > 0.0 ? -1.0f : 1.0f) * weight * 1.45f) : (roll += weight * 1.8f);
            }
            if (Math.abs(hub.z) > 0.05) {
                pitch += (hub.z > 0.0 ? 1.0f : -1.0f) * weight * 0.95f;
            }
            drop += weight * (0.018f / (float)Math.max(1, count));
        }
        roll = Mth.clamp((float)roll, (float)-3.2f, (float)3.2f);
        pitch = Mth.clamp((float)pitch, (float)-2.2f, (float)2.2f);
        if (drop > 1.0E-4f) {
            matrixStack.translate(0.0, (double)(-drop), 0.0);
        }
        if (Math.abs(roll) > 1.0E-4f) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(roll));
        }
        if (Math.abs(pitch) > 1.0E-4f) {
            matrixStack.mulPose(Axis.XP.rotationDegrees(pitch));
        }
    }

    protected void renderWheelServiceHighlight(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks) {
        boolean usingTireKit;
        if (vehicle == null || vehicle instanceof ArticulatedVehicleEntity || !((WheeledVehicleEntity)vehicle).hasServiceableWheels()) {
            return;
        }
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null || localPlayer.getVehicle() == vehicle || localPlayer.distanceToSqr(vehicle) > 144.0) {
            return;
        }
        ItemStack heldWheel = ArticulatedVehicleRayTraceHandler.getHeldWheelComboStack((Player)localPlayer);
        boolean holdingWrench = localPlayer.isHolding((Item)ModItems.WRENCH.get());
        boolean wrenchRemove = holdingWrench && heldWheel == null;
        boolean bl = usingTireKit = TireRepairKitEntity.findCarriedBy((Player)localPlayer) != null || localPlayer.isHolding((Item)ModItems.TIRE_REPAIR_KIT.get());
        if (heldWheel == null && !wrenchRemove && !usingTireKit) {
            return;
        }
        int targetSlot = -1;
        WheeledVehicleEntity.WheelHit hit = ((WheeledVehicleEntity)vehicle).traceWheel(localPlayer.getEyePosition(), WheeledVehicleEntity.serviceRayEnd((Player)localPlayer), wrenchRemove || usingTireKit);
        if (hit != null) {
            int candidate = hit.slot();
            if (!usingTireKit || ((WheeledVehicleEntity)vehicle).hasWheel(candidate) && ((WheeledVehicleEntity)vehicle).isWheelDamaged(candidate)) {
                targetSlot = candidate;
            }
        }
        if (targetSlot >= 0 && targetSlot < ((WheeledVehicleEntity)vehicle).wheelCount()) {
            AABB box = ((WheeledVehicleEntity)vehicle).wheelBounds(targetSlot).inflate(0.02);
            float pulse = 0.5f + 0.5f * Mth.sin((float)(((float)((LandVehicleEntity)vehicle).tickCount + partialTicks) * 0.3f));
            VertexConsumer lineBuf = renderTypeBuffer.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox((PoseStack)matrixStack, (VertexConsumer)lineBuf, (double)box.minX, (double)box.minY, (double)box.minZ, (double)box.maxX, (double)box.maxY, (double)box.maxZ, (float)0.15f, (float)0.95f, (float)0.55f, (float)(0.65f + 0.3f * pulse));
            return;
        }
    }

    protected void renderSteeringDebug(PoseStack matrixStack, VehicleProperties properties, @Nullable T vehicle) {
        if (vehicle == null) {
            return;
        }
        if (((Boolean)Config.CLIENT.renderSteeringDebug.get()).booleanValue() && properties.getFrontAxelVec() != null && properties.getRearAxelVec() != null) {
            matrixStack.pushPose();
            matrixStack.translate(0.0, -0.5, 0.0);
            matrixStack.translate(0.0, (double)(-properties.getAxleOffset()) * 0.0625, 0.0);
            matrixStack.translate(0.0, (double)(-properties.getWheelOffset()) * 0.0625, 0.0);
            matrixStack.pushPose();
            Vec3 frontAxelVec = properties.getFrontAxelVec();
            frontAxelVec = frontAxelVec.scale(0.0625);
            matrixStack.translate(frontAxelVec.x, 0.0, frontAxelVec.z);
            this.renderSteeringLine(matrixStack, 0xFFFFFF);
            matrixStack.popPose();
            matrixStack.pushPose();
            frontAxelVec = properties.getFrontAxelVec();
            frontAxelVec = frontAxelVec.scale(0.0625);
            Vec3 nextFrontAxelVec = new Vec3(0.0, 0.0, (double)(((PoweredVehicleEntity)vehicle).getSpeed() / 72.0f)).yRot(((LandVehicleEntity)vehicle).renderWheelAngle * ((float)Math.PI / 180));
            frontAxelVec = frontAxelVec.add(nextFrontAxelVec);
            matrixStack.translate(frontAxelVec.x, 0.0, frontAxelVec.z);
            this.renderSteeringLine(matrixStack, 0xFFDD00);
            matrixStack.popPose();
            matrixStack.pushPose();
            Vec3 rearAxelVec = properties.getRearAxelVec();
            rearAxelVec = rearAxelVec.scale(0.0625);
            matrixStack.translate(rearAxelVec.x, 0.0, rearAxelVec.z);
            this.renderSteeringLine(matrixStack, 0xFFFFFF);
            matrixStack.popPose();
            matrixStack.pushPose();
            frontAxelVec = properties.getFrontAxelVec();
            frontAxelVec = frontAxelVec.scale(0.0625);
            nextFrontAxelVec = new Vec3(0.0, 0.0, (double)(((PoweredVehicleEntity)vehicle).getSpeed() / 72.0f)).yRot(((LandVehicleEntity)vehicle).renderWheelAngle * ((float)Math.PI / 180));
            frontAxelVec = frontAxelVec.add(nextFrontAxelVec);
            Vec3 rearAxelVec2 = properties.getRearAxelVec();
            rearAxelVec2 = rearAxelVec2.scale(0.0625);
            double deltaYaw = Math.toDegrees(Math.atan2(rearAxelVec2.z - frontAxelVec.z, rearAxelVec2.x - frontAxelVec.x)) + 90.0;
            if (((LandVehicleEntity)vehicle).isRearWheelSteering()) {
                deltaYaw += 180.0;
            }
            rearAxelVec2 = rearAxelVec2.add(Vec3.directionFromRotation((float)0.0f, (float)((float)deltaYaw)).scale((double)(((PoweredVehicleEntity)vehicle).getSpeed() / 72.0f)));
            matrixStack.translate(rearAxelVec2.x, 0.0, rearAxelVec2.z);
            this.renderSteeringLine(matrixStack, 0xFFDD00);
            matrixStack.popPose();
            matrixStack.pushPose();
            Vec3 nextFrontAxelVec2 = new Vec3(0.0, 0.0, (double)(((PoweredVehicleEntity)vehicle).getSpeed() / 72.0f)).yRot(((LandVehicleEntity)vehicle).wheelAngle * ((float)Math.PI / 180));
            nextFrontAxelVec2 = nextFrontAxelVec2.add(properties.getFrontAxelVec().scale(0.0625));
            Vec3 nextRearAxelVec = new Vec3(0.0, 0.0, (double)(((PoweredVehicleEntity)vehicle).getSpeed() / 72.0f));
            nextRearAxelVec = nextRearAxelVec.add(properties.getRearAxelVec().scale(0.0625));
            Vec3 nextVehicleVec = nextFrontAxelVec2.add(nextRearAxelVec).scale(0.5);
            nextVehicleVec = nextVehicleVec.subtract(properties.getFrontAxelVec().add(properties.getRearAxelVec()).scale(0.0625).scale(0.5));
            matrixStack.pushPose();
            this.renderSteeringLine(matrixStack, 0xFFFFFF);
            matrixStack.popPose();
            matrixStack.pushPose();
            matrixStack.translate(nextVehicleVec.x, 0.0, nextVehicleVec.z);
            this.renderSteeringLine(matrixStack, 0xFFDD00);
            matrixStack.popPose();
            matrixStack.popPose();
            matrixStack.popPose();
        }
    }

    private void renderSteeringLine(PoseStack stack, int color) {
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        RenderSystem.lineWidth((float)Math.max(2.0f, (float)Minecraft.getInstance().getWindow().getWidth() / 1920.0f * 2.0f));
        RenderSystem.enableDepthTest();
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR);
        buffer.vertex(stack.last().pose(), 0.0f, 0.0f, 0.0f).color(red, green, blue, 1.0f).endVertex();
        buffer.vertex(stack.last().pose(), 0.0f, 2.0f, 0.0f).color(red, green, blue, 1.0f).endVertex();
        tessellator.end();
        RenderSystem.disableDepthTest();
    }

    protected ItemStack wheelFor(@Nullable T vehicle, Wheel wheel) {
        if (wheel == null) {
            return ItemStack.EMPTY;
        }
        if (vehicle == null) {
            return (ItemStack)this.wheelStackProperty.get(null);
        }
        return ((WheeledVehicleEntity)vehicle).getWheelStack(((VehicleEntity)(vehicle)).getProperties().getWheels().indexOf(wheel));
    }

    protected void renderRoadWheels(@Nullable T vehicle, VehicleProperties properties, PoseStack pose, MultiBufferSource buffers, float t, int light) {
        this.renderRoadWheelsDefault(vehicle, properties, pose, buffers, t, light);
    }

    protected final void renderRoadWheelsDefault(@Nullable T vehicle, VehicleProperties properties, PoseStack pose, MultiBufferSource buffers, float t, int light) {
        pose.pushPose();
        pose.translate(0.0, -0.5 - (double)properties.getAxleOffset() / 16.0, 0.0);
        List<Wheel> wheels = properties.getWheels();
        int slot = 0;
        while (true) {
            if (slot >= wheels.size()) {
                pose.popPose();
                return;
            }
            Wheel wheel = wheels.get(slot);
            if (wheel.shouldRender()) {
                ItemStack stack;
                ItemStack itemStack = stack = vehicle == null ? (ItemStack)this.wheelStackProperty.get(null) : ((WheeledVehicleEntity)vehicle).getWheelStack(slot);
                if (!stack.isEmpty()) {
                    if (vehicle != null && ((WheeledVehicleEntity)vehicle).isWheelDamaged(slot)) {
                        PartPosition body = properties.getBodyPosition();
                        double x = (((WheeledVehicleEntity)vehicle).localHub((int)slot).x - body.getX()) / body.getScale();
                        pose.pushPose();
                        pose.translate(x, (double)wheel.getOffsetY() / 16.0, (double)wheel.getOffsetZ() / 16.0);
                        if (wheel.getPosition() == Wheel.Position.FRONT) {
                            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp((float)t, (float)((LandVehicleEntity)vehicle).prevWheelAngle, (float)((LandVehicleEntity)vehicle).wheelAngle)));
                        }
                        this.renderDamagedHub(vehicle, wheel, pose, buffers, t, light);
                        pose.popPose();
                    } else {
                        this.renderWheel(vehicle, wheel, stack, RenderUtil.getModel(stack), t, pose, buffers, light);
                    }
                }
            }
            ++slot;
        }
    }

    protected void renderForkTire(@Nullable T vehicle, Wheel wheel, PoseStack pose, MultiBufferSource buffers, float partialTicks, int light, boolean flip) {
        ItemStack stack = this.wheelFor(vehicle, wheel);
        if (stack.isEmpty() || this.renderDamagedHub(vehicle, wheel, pose, buffers, partialTicks, light, flip)) {
            return;
        }
        if (vehicle != null && ((PoweredVehicleEntity)vehicle).isMoving()) {
            pose.mulPose(Axis.XP.rotationDegrees(-wheel.getWheelRotation((LandVehicleEntity)vehicle, partialTicks)));
        }
        pose.scale(wheel.getScaleX(), wheel.getScaleY(), wheel.getScaleZ());
        if (flip) {
            pose.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        RenderUtil.renderColoredModel(RenderUtil.getModel(stack), ItemDisplayContext.NONE, false, pose, buffers, IDyeable.getColorFromStack(stack), light, OverlayTexture.NO_OVERLAY);
    }

    protected boolean renderDamagedHub(@Nullable T vehicle, Wheel wheel, PoseStack pose, MultiBufferSource buffers, float t, int light) {
        return this.renderDamagedHub(vehicle, wheel, pose, buffers, t, light, this.wheelSideOffset(wheel) > 0);
    }

    protected boolean renderDamagedHub(@Nullable T vehicle, Wheel wheel, PoseStack pose, MultiBufferSource buffers, float t, int light, boolean flipY180) {
        if (vehicle == null) {
            return false;
        }
        int slot = ((VehicleEntity)(vehicle)).getProperties().getWheels().indexOf(wheel);
        int damage = ((WheeledVehicleEntity)vehicle).getWheelDamageState(slot);
        if (damage == 0) {
            return false;
        }
        ItemStack stack = ((WheeledVehicleEntity)vehicle).getWheelStack(slot);
        float spin = ((PoweredVehicleEntity)vehicle).isMoving() ? wheel.getWheelRotation((LandVehicleEntity)vehicle, t) : 0.0f;
        float bodyScale = (float)((VehicleEntity)(vehicle)).getProperties().getBodyPosition().getScale();
        int outwardSign = WheelValveAnchor.resolveOutwardSign(vehicle, slot);
        if (!stack.isEmpty()) {
            pose.pushPose();
            pose.scale(wheel.getScaleX(), wheel.getScaleY(), wheel.getScaleZ());
            if (RenderUtil.renderDamagedWheelModel(RenderUtil.getModel(stack), pose, buffers, IDyeable.getColorFromStack(stack), light, OverlayTexture.NO_OVERLAY, -spin, flipY180)) {
                WheelValveClientRenderer.renderForItemWheelHub(vehicle, wheel, slot, outwardSign, -spin, pose, buffers, light, t);
                pose.popPose();
                return true;
            }
            pose.popPose();
        }
        boolean geoFlip = wheel.getSide() == Wheel.Side.NONE ? flipY180 : ((WheeledVehicleEntity)vehicle).localHub((int)slot).x < ((VehicleEntity)(vehicle)).getProperties().getBodyPosition().getX();
        float rimScaleX = wheel.getScaleX() * wheel.getWidth() / 5.2f;
        float rimScaleY = wheel.getScaleY() / 1.3f;
        float rimScaleZ = wheel.getScaleZ() / 1.3f;
        pose.pushPose();
        pose.scale(rimScaleX, rimScaleY, rimScaleZ);
        pose.translate(0.0, -0.08125, 0.0);
        if (geoFlip) {
            pose.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        this.renderDamagedRubber(vehicle, pose, buffers, light, damage, geoFlip ? spin : -spin);
        int outwardInPose = geoFlip ? -outwardSign : outwardSign;
        WheelValveClientRenderer.renderInCurrentRimFrame(vehicle, slot, WheelValveAnchor.RimProfile.GEO_FALLBACK_STEEL, outwardInPose, rimScaleX * bodyScale, rimScaleY * bodyScale, rimScaleZ * bodyScale, pose, buffers, light, t);
        pose.popPose();
        return true;
    }

    protected void renderDamagedRubber(T vehicle, PoseStack pose, MultiBufferSource buffers, int light, int damage, float spin) {
        this.GEO_RENDERER.render(vehicle, pose, buffers, light, OverlayTexture.NO_OVERLAY, WHEEL_FLAT_MODEL, WHEEL_DAMAGE_TEXTURE, -1);
        if (spin != 0.0f) {
            pose.mulPose(Axis.XP.rotationDegrees(spin));
        }
        this.GEO_RENDERER.render(vehicle, pose, buffers, light, OverlayTexture.NO_OVERLAY, WHEEL_RIM_MODEL, WHEEL_DAMAGE_TEXTURE, -1);
    }

    protected int wheelSideOffset(Wheel wheel) {
        return wheel.getSide().getOffset();
    }

    protected void renderWheel(@Nullable T vehicle, Wheel wheel, ItemStack stack, BakedModel model, float partialTicks, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        if (!wheel.shouldRender()) {
            return;
        }
        matrixStack.pushPose();
        int side = this.wheelSideOffset(wheel);
        matrixStack.translate((double)wheel.getOffsetX() * 0.0625 * (double)side, (double)wheel.getOffsetY() * 0.0625, (double)wheel.getOffsetZ() * 0.0625);
        if (wheel.getPosition() == Wheel.Position.FRONT) {
            float wheelAngle = Mth.lerp((float)partialTicks, (float)this.prevWheelAngleProperty.get(vehicle).floatValue(), (float)this.wheelAngleProperty.get(vehicle).floatValue());
            matrixStack.mulPose(Axis.YP.rotationDegrees(wheelAngle));
        }
        if (vehicle != null && ((PoweredVehicleEntity)vehicle).isMoving()) {
            matrixStack.mulPose(Axis.XP.rotationDegrees(-wheel.getWheelRotation((LandVehicleEntity)vehicle, partialTicks)));
        }
        matrixStack.translate((double)(wheel.getWidth() * wheel.getScaleX() / 2.0f) * 0.0625 * (double)side, 0.0, 0.0);
        matrixStack.scale(wheel.getScaleX(), wheel.getScaleY(), wheel.getScaleZ());
        if (side > 0) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        int wheelColor = IDyeable.getColorFromStack(stack);
        RenderUtil.renderColoredModel(model, ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, wheelColor, light, OverlayTexture.NO_OVERLAY);
        matrixStack.popPose();
    }

    protected void renderSteeringWheel(@Nullable T vehicle, BakedModel defaultModel, PoseStack matrixStack, MultiBufferSource buffer, int light, float partialTicks) {
        ItemStack steeringWheelStack;
        VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
        PartPosition position = properties.getSteeringWheelPosition();
        if (position == null) {
            return;
        }
        BakedModel model = defaultModel;
        if (vehicle instanceof PoweredVehicleEntity && !(steeringWheelStack = ((PoweredVehicleEntity)vehicle).getSteeringWheelStack()).isEmpty()) {
            model = RenderUtil.getModel(steeringWheelStack);
        }
        matrixStack.pushPose();
        matrixStack.translate(position.getX() * 0.0625, position.getY() * 0.0625, position.getZ() * 0.0625);
        matrixStack.mulPose(Axis.XP.rotationDegrees((float)position.getRotX()));
        matrixStack.mulPose(Axis.YP.rotationDegrees((float)position.getRotY()));
        matrixStack.mulPose(Axis.ZP.rotationDegrees((float)position.getRotZ()));
        matrixStack.scale((float)position.getScale(), (float)position.getScale(), (float)position.getScale());
        if (vehicle != null) {
            float wheelAngle = ((LandVehicleEntity)vehicle).prevWheelAngle + (((LandVehicleEntity)vehicle).wheelAngle - ((LandVehicleEntity)vehicle).prevWheelAngle) * partialTicks;
            float wheelAngleNormal = wheelAngle / 45.0f;
            float turnRotation = wheelAngleNormal * 25.0f;
            matrixStack.mulPose(Axis.YP.rotationDegrees(turnRotation));
        }
        RenderUtil.renderColoredModel(model, ItemDisplayContext.NONE, false, matrixStack, buffer, -1, light, OverlayTexture.NO_OVERLAY);
        matrixStack.popPose();
    }

    protected void renderSpoiler(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource buffer, int light, float partialTicks) {
        VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
        PartPosition position = properties.getSpoilerPosition();
        if (position == null) {
            return;
        }
        ItemStack spoilerStack = ItemStack.EMPTY;
        if (vehicle instanceof PoweredVehicleEntity) {
            spoilerStack = ((PoweredVehicleEntity)vehicle).getSpoilerStack();
        }
        if (spoilerStack.isEmpty() || !(spoilerStack.getItem() instanceof SpoilerItem)) {
            return;
        }
        SpoilerItem spoilerItem = (SpoilerItem)spoilerStack.getItem();
        ResourceLocation model = spoilerItem.getModelResource();
        ResourceLocation texture = spoilerItem.getTextureResource();
        matrixStack.pushPose();
        matrixStack.translate(position.getX() * 0.0625, position.getY() * 0.0625, position.getZ() * 0.0625);
        matrixStack.mulPose(Axis.XP.rotationDegrees((float)position.getRotX()));
        matrixStack.mulPose(Axis.YP.rotationDegrees((float)position.getRotY()));
        matrixStack.mulPose(Axis.ZP.rotationDegrees((float)position.getRotZ()));
        matrixStack.scale((float)position.getScale(), (float)position.getScale(), (float)position.getScale());
        int color = -1;
        if (vehicle != null) {
            color = (Integer)this.colorProperty.get(vehicle);
        }
        if (this.GEO_RENDERER.hasBakedModel(model)) {
            this.GEO_RENDERER.render(vehicle, matrixStack, buffer, light, OverlayTexture.NO_OVERLAY, model, texture, color);
        } else {
            // modelele GeckoLib EGK pentru spoilere nu exista (erau criptate): folosim modelul JSON al itemului
            RenderUtil.renderColoredModel(RenderUtil.getModel(spoilerStack), ItemDisplayContext.NONE, false, matrixStack, buffer, color, light, OverlayTexture.NO_OVERLAY);
        }
        matrixStack.popPose();
    }
}
