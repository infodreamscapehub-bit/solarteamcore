package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.ArticulatedVehicleRayTraceHandler;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.VehicleGeoRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.WheelValveClientRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.Dacia1310V2Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;
import software.bernie.geckolib.cache.object.BakedGeoModel;

@OnlyIn(value=Dist.CLIENT)
public abstract class AbstractArticulatedVehicleRenderer<T extends ArticulatedVehicleEntity>
extends AbstractLandVehicleRenderer<T> {
    private static final Map<ResourceLocation, RenderType> GLASS_TRANSLUCENT_TYPES = new ConcurrentHashMap<ResourceLocation, RenderType>();
    protected final VehicleGeoRenderer<T> glassGeoRenderer = new VehicleGeoRenderer<T>(){

        @Override
        public RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
            return AbstractArticulatedVehicleRenderer.getGlassRenderType(texture);
        }
    };
    protected final GhostWheelGeoRenderer<T> ghostWheelGeoRenderer = new GhostWheelGeoRenderer();

    public static RenderType getGlassRenderType(ResourceLocation texture) {
        return GLASS_TRANSLUCENT_TYPES.computeIfAbsent(texture, key -> TranslucentRenderTypes.createNoDepthWrite(key, false));
    }

    public static RenderType createClosedGlassRenderType(ResourceLocation texture) {
        return TranslucentRenderTypes.createNoDepthWrite(texture, true);
    }

    protected AbstractArticulatedVehicleRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    protected int resolvePaintColor(@Nullable T vehicle, int fallbackDefaultColor) {
        if (vehicle != null) {
            return (Integer)this.colorProperty.get(vehicle);
        }
        int previewColor = (Integer)this.colorProperty.get(null);
        return previewColor != -1 ? previewColor : fallbackDefaultColor;
    }

    protected static Wheel[] mapWheelsByCorner(List<Wheel> propWheels) {
        Wheel[] cornerProps = new Wheel[4];
        Iterator<Wheel> iterator = propWheels.iterator();
        while (iterator.hasNext()) {
            Wheel w = iterator.next();
            boolean isLeftSide = (double)(w.getOffsetX() * (float)w.getSide().getOffset()) >= 0.0;
            boolean isFront = w.getPosition() == Wheel.Position.FRONT;
            int idx = (isFront ? 0 : 2) + (isLeftSide ? 0 : 1);
            if (idx < 0 || idx >= 4) continue;
            cornerProps[idx] = w;
        }
        return cornerProps;
    }

    protected void applySprungSuspensionPose(@Nullable T vehicle, PoseStack matrixStack, float partialTicks) {
        if (vehicle == null) {
            return;
        }
        float suspRoll = ((ArticulatedVehicleEntity)vehicle).getSuspensionRollDegrees(partialTicks);
        float suspPitch = ((ArticulatedVehicleEntity)vehicle).getSuspensionPitchDegrees(partialTicks);
        if (Math.abs(suspRoll) > 1.0E-4f) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-suspRoll));
        }
        if (Math.abs(suspPitch) > 1.0E-4f) {
            matrixStack.mulPose(Axis.XP.rotationDegrees(suspPitch));
        }
    }

    protected void renderDedicatedCornerWheels(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, double translateY, float scale, float partialTicks, @Nullable VehicleProperties properties, Wheel[] cornerProps, double frontTrackXMc, double rearTrackXMc, double frontZMc, double rearZMc, Item standardWheelItem, WheelValveAnchor.RimProfile rimProfile, double damagedDropUnits, ResourceLocation standardWheelModel, ResourceLocation standardWheelTexture) {
        float wheelAngle = vehicle != null ? Mth.lerp((float)partialTicks, (float)((ArticulatedVehicleEntity)vehicle).prevWheelAngle, (float)((ArticulatedVehicleEntity)vehicle).wheelAngle) : 0.0f;
        float frontSpin = vehicle != null && ((PoweredVehicleEntity)vehicle).isMoving() ? Mth.lerp((float)partialTicks, (float)((ArticulatedVehicleEntity)vehicle).prevFrontWheelRotation, (float)((ArticulatedVehicleEntity)vehicle).frontWheelRotation) : 0.0f;
        float rearSpin = vehicle != null && ((PoweredVehicleEntity)vehicle).isMoving() ? Mth.lerp((float)partialTicks, (float)((ArticulatedVehicleEntity)vehicle).prevRearWheelRotation, (float)((ArticulatedVehicleEntity)vehicle).rearWheelRotation) : 0.0f;
        float bodyScale = properties != null ? (float)properties.getBodyPosition().getScale() : 1.0f;
        int i = 0;
        while (i < 4) {
            ItemStack cornerWheel;
            ItemStack itemStack = cornerWheel = vehicle != null ? ((WheeledVehicleEntity)vehicle).getWheelStack(i) : (ItemStack)this.wheelStackProperty.get(null);
            if (cornerWheel != null && !cornerWheel.isEmpty()) {
                int dmgState;
                boolean isLeftSide = i % 2 == 0;
                boolean isFront = i < 2;
                double trackX = isFront ? frontTrackXMc : rearTrackXMc;
                double hubX = isLeftSide ? trackX : -trackX;
                double hubZ = isFront ? frontZMc : rearZMc;
                float steerDeg = isFront ? wheelAngle : 0.0f;
                float spinDeg = isFront ? frontSpin : rearSpin;
                int n = dmgState = vehicle != null ? ((WheeledVehicleEntity)vehicle).getWheelDamageState(i) : 0;
                if (this.isDedicatedStandardWheel(cornerWheel, standardWheelItem)) {
                    this.renderDedicatedStockWheelSlot(vehicle, matrixStack, renderTypeBuffer, light, translateY, scale, bodyScale, i, partialTicks, hubX, hubZ, isLeftSide, steerDeg, spinDeg, dmgState, rimProfile, damagedDropUnits, standardWheelModel, standardWheelTexture);
                } else if (cornerWheel.getItem() instanceof WheelItem && cornerProps[i] != null) {
                    matrixStack.pushPose();
                    double axleOffset = properties != null ? (double)properties.getAxleOffset() * 0.0625 : 0.0;
                    matrixStack.translate(0.0, translateY - axleOffset, 0.0);
                    BakedModel cornerModel = RenderUtil.getModel(cornerWheel);
                    if (dmgState != 0) {
                        Wheel w = cornerProps[i];
                        int side = this.wheelSideOffset(w);
                        matrixStack.translate((double)w.getOffsetX() * 0.0625 * (double)side, (double)w.getOffsetY() * 0.0625, (double)w.getOffsetZ() * 0.0625);
                        if (w.getPosition() == Wheel.Position.FRONT) {
                            matrixStack.mulPose(Axis.YP.rotationDegrees(steerDeg));
                        }
                        matrixStack.translate((double)(w.getWidth() * w.getScaleX()) / 2.0 * 0.0625 * (double)side, 0.0, 0.0);
                        matrixStack.scale(w.getScaleX(), w.getScaleY(), w.getScaleZ());
                        if (!RenderUtil.renderDamagedWheelModel(cornerModel, matrixStack, renderTypeBuffer, IDyeable.getColorFromStack(cornerWheel), light, OverlayTexture.NO_OVERLAY, -spinDeg, side > 0)) {
                            if (side > 0) {
                                matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
                            }
                            RenderUtil.renderColoredModel(cornerModel, ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, IDyeable.getColorFromStack(cornerWheel), light, OverlayTexture.NO_OVERLAY);
                        } else if (vehicle != null) {
                            WheelValveClientRenderer.renderForItemWheelHub(vehicle, w, i, isLeftSide ? 1 : -1, -spinDeg, matrixStack, renderTypeBuffer, light, partialTicks);
                        }
                    } else {
                        super.renderWheel(vehicle, cornerProps[i], cornerWheel, cornerModel, partialTicks, matrixStack, renderTypeBuffer, light);
                    }
                    matrixStack.popPose();
                }
            }
            ++i;
        }
        return;
    }

    protected boolean isDedicatedStandardWheel(@Nullable ItemStack stack, Item standardWheelItem) {
        return stack != null && !stack.isEmpty() && stack.getItem() == standardWheelItem;
    }

    protected void renderDedicatedStockWheelSlot(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, double translateY, float scale, float bodyScale, int wheelSlot, float partialTicks, double hubX, double hubZ, boolean isLeftSide, float steerAngleDeg, float wheelSpinDeg, int damageState, WheelValveAnchor.RimProfile rimProfile, double damagedDropUnits, ResourceLocation wheelModel, ResourceLocation wheelTexture) {
        double dropUnits = damageState != 0 ? damagedDropUnits : 0.0;
        matrixStack.pushPose();
        matrixStack.translate(hubX, translateY + dropUnits * 0.0625 * (double)scale, hubZ);
        matrixStack.scale(scale, scale, scale);
        if (Math.abs(steerAngleDeg) > 1.0E-4f) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(steerAngleDeg));
        }
        if (!isLeftSide) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        if (damageState != 0) {
            this.renderDedicatedDamagedWheelRubber(vehicle, wheelSlot, matrixStack, renderTypeBuffer, light, damageState, isLeftSide ? -wheelSpinDeg : wheelSpinDeg);
            WheelValveClientRenderer.renderInCurrentRimFrame(vehicle, wheelSlot, rimProfile, 1, bodyScale * scale, bodyScale * scale, bodyScale * scale, matrixStack, renderTypeBuffer, light, partialTicks);
        } else {
            if (Math.abs(wheelSpinDeg) > 1.0E-4f) {
                matrixStack.mulPose(Axis.XP.rotationDegrees(isLeftSide ? -wheelSpinDeg : wheelSpinDeg));
            }
            this.renderDedicatedIntactWheelGeo(vehicle, wheelSlot, matrixStack, renderTypeBuffer, light, wheelModel, wheelTexture);
        }
        matrixStack.popPose();
    }

    protected void renderDedicatedDamagedWheelRubber(@Nullable T vehicle, int wheelSlot, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, int damageState, float spinDeg) {
        this.renderDamagedRubber(vehicle, matrixStack, renderTypeBuffer, light, damageState, spinDeg);
    }

    protected void renderDedicatedIntactWheelGeo(@Nullable T vehicle, int wheelSlot, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, ResourceLocation wheelModel, ResourceLocation wheelTexture) {
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, wheelModel, wheelTexture, -1);
    }

    protected void renderArticulatedDoor(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, float partialTicks, ArticulatedVehicleSpec.DoorSpec door, ResourceLocation doorBodyModel, ResourceLocation doorElementsModel, ResourceLocation bodyTexture, ResourceLocation elementsTexture, int paintColor) {
        float doorOpen = vehicle != null ? ((ArticulatedVehicleEntity)vehicle).getDoorOpenProgress(door.doorIndex(), partialTicks) : 0.0f;
        double hx = (double)(-door.hingeXGeo()) * 0.0625;
        double hz = (double)door.hingeZGeo() * 0.0625;
        float yawDeg = (door.leftSide() ? -1.0f : 1.0f) * doorOpen * door.maxOpenDeg();
        matrixStack.pushPose();
        if (Math.abs(yawDeg) > 0.001f) {
            matrixStack.translate(hx, 0.0, hz);
            matrixStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
            matrixStack.translate(-hx, 0.0, -hz);
        }
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, doorBodyModel, bodyTexture, paintColor);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, doorElementsModel, elementsTexture, -1);
        matrixStack.popPose();
    }

    protected void renderArticulatedDoorGlass(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, float partialTicks, ArticulatedVehicleSpec.DoorSpec door, ResourceLocation doorGlassModel, @Nullable ResourceLocation fixedDoorGlassModel, ResourceLocation glassTexture) {
        float visible;
        float doorOpen = vehicle != null ? ((ArticulatedVehicleEntity)vehicle).getDoorOpenProgress(door.doorIndex(), partialTicks) : 0.0f;
        float winDown = vehicle != null ? ((ArticulatedVehicleEntity)vehicle).getWindowDownProgress(door.doorIndex(), partialTicks) : 0.0f;
        double hx = (double)(-door.hingeXGeo()) * 0.0625;
        double hz = (double)door.hingeZGeo() * 0.0625;
        float yawDeg = (door.leftSide() ? -1.0f : 1.0f) * doorOpen * door.maxOpenDeg();
        matrixStack.pushPose();
        if (Math.abs(yawDeg) > 0.001f) {
            matrixStack.translate(hx, 0.0, hz);
            matrixStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
            matrixStack.translate(-hx, 0.0, -hz);
        }
        if (fixedDoorGlassModel != null) {
            this.glassGeoRenderer.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, fixedDoorGlassModel, glassTexture, -1);
        }
        if ((visible = 1.0f - Mth.clamp((float)winDown, (float)0.0f, (float)1.0f)) > 1.0E-4f) {
            double sillX = -door.sillXGeo() * 0.0625;
            double sillY = door.sillYGeo() * 0.0625;
            matrixStack.translate(sillX, sillY, 0.0);
            matrixStack.scale(visible, visible, 1.0f);
            matrixStack.translate(-sillX, -sillY, 0.0);
            this.glassGeoRenderer.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, doorGlassModel, glassTexture, -1);
        }
        matrixStack.popPose();
    }

    protected void renderArticulatedHingedPanel(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, float progress, ArticulatedVehicleSpec.HingedPanelSpec panel, ResourceLocation panelBodyModel, @Nullable ResourceLocation panelElementsModel, @Nullable ResourceLocation propModel, ResourceLocation bodyTexture, ResourceLocation elementsTexture, int paintColor) {
        double hy = (double)panel.hingeYGeo() * 0.0625;
        double hz = (double)panel.hingeZGeo() * 0.0625;
        float sign = panel.positivePitchToOpen() ? 1.0f : -1.0f;
        float pitchDeg = sign * progress * panel.maxOpenDeg();
        matrixStack.pushPose();
        if (Math.abs(pitchDeg) > 0.001f) {
            matrixStack.translate(0.0, hy, hz);
            matrixStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));
            matrixStack.translate(0.0, -hy, -hz);
        }
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, panelBodyModel, bodyTexture, paintColor);
        if (panelElementsModel != null) {
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, panelElementsModel, elementsTexture, -1);
        }
        matrixStack.popPose();
        if (propModel != null && progress > 0.25f) {
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, propModel, elementsTexture, -1);
        }
    }

    protected void renderWheelAndEngineServiceOverlay(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, float partialTicks, double translateY, float scale, @Nullable VehicleProperties properties, Wheel[] cornerProps, double frontTrackXMc, double rearTrackXMc, double frontZMc, double rearZMc, Item standardWheelItem, ResourceLocation standardWheelModel, ResourceLocation standardWheelTexture, double engineBoxMinX, double engineBoxMinY, double engineBoxMinZ, double engineBoxMaxX, double engineBoxMaxY, double engineBoxMaxZ) {
        int targetedDamaged;
        if (vehicle == null) {
            return;
        }
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null || localPlayer.getVehicle() == vehicle || localPlayer.distanceToSqr(vehicle) > 144.0) {
            return;
        }
        float wheelAngle = Mth.lerp((float)partialTicks, (float)((ArticulatedVehicleEntity)vehicle).prevWheelAngle, (float)((ArticulatedVehicleEntity)vehicle).wheelAngle);
        ItemStack heldComboWheel = ArticulatedVehicleRayTraceHandler.getHeldWheelComboStack((Player)localPlayer);
        if (heldComboWheel != null) {
            int targetedWheel = ArticulatedVehicleRayTraceHandler.findTargetedWheelIndex(vehicle, (Player)localPlayer);
            this.renderCustomWheelPlacementGhosts(vehicle, matrixStack, renderTypeBuffer, partialTicks, translateY, scale, wheelAngle, targetedWheel, heldComboWheel, properties, cornerProps, frontTrackXMc, rearTrackXMc, frontZMc, rearZMc, standardWheelItem, standardWheelModel, standardWheelTexture);
        } else if (ArticulatedVehicleRayTraceHandler.isCarryingTireRepairPlug((Player)localPlayer) && ((WheeledVehicleEntity)vehicle).hasDamagedWheels() && (targetedDamaged = ArticulatedVehicleRayTraceHandler.findTargetedDamagedWheelIndex(vehicle, (Player)localPlayer)) >= 0) {
            Vec3 center = ((ArticulatedVehicleEntity)vehicle).localHub(targetedDamaged);
            float pulse = 0.5f + 0.5f * Mth.sin((float)(((float)((ArticulatedVehicleEntity)vehicle).tickCount + partialTicks) * 0.3f));
            VertexConsumer lineBuf = renderTypeBuffer.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox((PoseStack)matrixStack, (VertexConsumer)lineBuf, (double)(center.x - 0.24), (double)(center.y - 0.38), (double)(center.z - 0.38), (double)(center.x + 0.24), (double)(center.y + 0.38), (double)(center.z + 0.38), (float)0.15f, (float)0.95f, (float)0.55f, (float)(0.65f + 0.3f * pulse));
        }
        if (((ArticulatedVehicleEntity)vehicle).isHoodOpen() && ArticulatedVehicleRayTraceHandler.isEngineInstallCombo(localPlayer.getMainHandItem(), localPlayer.getOffhandItem())) {
            float pulse = 0.5f + 0.5f * Mth.sin((float)(((float)((ArticulatedVehicleEntity)vehicle).tickCount + partialTicks) * 0.25f));
            VertexConsumer lineBuf = renderTypeBuffer.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox((PoseStack)matrixStack, (VertexConsumer)lineBuf, (double)engineBoxMinX, (double)(translateY + engineBoxMinY), (double)engineBoxMinZ, (double)engineBoxMaxX, (double)(translateY + engineBoxMaxY), (double)engineBoxMaxZ, (float)0.18f, (float)1.0f, (float)0.42f, (float)(0.65f + 0.3f * pulse));
        }
    }

    protected void renderCustomWheelPlacementGhosts(T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, double translateY, float scale, float wheelAngle, int targetedWheel, ItemStack heldWheelStack, @Nullable VehicleProperties properties, Wheel[] cornerProps, double frontTrackXMc, double rearTrackXMc, double frontZMc, double rearZMc, Item standardWheelItem, ResourceLocation standardWheelModel, ResourceLocation standardWheelTexture) {
        ItemStack heldSingle = heldWheelStack.copyWithCount(1);
        boolean isHeldStandard = this.isDedicatedStandardWheel(heldSingle, standardWheelItem);
        int i = 0;
        while (i < 4) {
            boolean isDifferentForTarget;
            ItemStack currentSlot = ((WheeledVehicleEntity)vehicle).getWheelStack(i);
            boolean emptySlot = currentSlot.isEmpty();
            boolean damagedSlot = ((WheeledVehicleEntity)vehicle).isWheelDamaged(i);
            boolean isTarget = i == targetedWheel;
            boolean bl = isDifferentForTarget = isTarget && !ItemStack.isSameItemSameTags((ItemStack)currentSlot, (ItemStack)heldSingle);
            if (emptySlot || damagedSlot || isDifferentForTarget) {
                boolean isLeft = i % 2 == 0;
                boolean isFront = i < 2;
                double trackX = isFront ? frontTrackXMc : rearTrackXMc;
                double hubX = isLeft ? trackX : -trackX;
                double hubZ = isFront ? frontZMc : rearZMc;
                float steer = isFront ? wheelAngle : 0.0f;
                float pulse = 0.5f + 0.5f * Mth.sin((float)(((float)((ArticulatedVehicleEntity)vehicle).tickCount + partialTicks) * 0.25f + (float)i * 0.85f));
                float red = isTarget ? 0.18f : 0.12f;
                float green = isTarget ? 1.0f : 0.84f;
                float blue = isTarget ? 0.38f : 1.0f;
                float alpha = isTarget ? 0.58f + 0.18f * pulse : 0.36f + 0.16f * pulse;
                float ghostScale = scale * (isTarget ? 1.03f + 0.025f * pulse : 1.015f);
                matrixStack.pushPose();
                matrixStack.translate(hubX, translateY, hubZ);
                if (Math.abs(steer) > 1.0E-4f) {
                    matrixStack.mulPose(Axis.YP.rotationDegrees(steer));
                }
                VertexConsumer lineBuf = renderTypeBuffer.getBuffer(RenderType.lines());
                LevelRenderer.renderLineBox((PoseStack)matrixStack, (VertexConsumer)lineBuf, (double)-0.12, (double)-0.34, (double)-0.34, (double)0.12, (double)0.34, (double)0.34, (float)red, (float)green, (float)blue, (float)(isTarget ? 0.95f : 0.65f));
                if (!emptySlot) {
                    LevelRenderer.renderLineBox((PoseStack)matrixStack, (VertexConsumer)lineBuf, (double)-0.16, (double)-0.36, (double)-0.36, (double)0.16, (double)0.36, (double)0.36, (float)red, (float)green, (float)blue, (float)(isTarget ? 0.85f : 0.45f));
                }
                if (isHeldStandard) {
                    matrixStack.scale(ghostScale, ghostScale, ghostScale);
                    if (!isLeft) {
                        matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
                    }
                    this.ghostWheelGeoRenderer.renderGhost(vehicle, matrixStack, renderTypeBuffer, standardWheelModel, standardWheelTexture, red, green, blue, alpha);
                }
                matrixStack.popPose();
                if (!isHeldStandard && emptySlot && cornerProps[i] != null) {
                    matrixStack.pushPose();
                    double axleOffset = properties != null ? (double)properties.getAxleOffset() * 0.0625 : 0.0;
                    matrixStack.translate(0.0, translateY - axleOffset, 0.0);
                    Wheel w = cornerProps[i];
                    matrixStack.translate((double)w.getOffsetX() * 0.0625 * (double)w.getSide().getOffset(), (double)w.getOffsetY() * 0.0625, (double)w.getOffsetZ() * 0.0625);
                    if (Math.abs(steer) > 1.0E-4f) {
                        matrixStack.mulPose(Axis.YP.rotationDegrees(steer));
                    }
                    matrixStack.translate((double)(w.getWidth() * w.getScaleX()) / 2.0 * 0.0625 * (double)w.getSide().getOffset(), 0.0, 0.0);
                    float rimGhostScale = 0.96f + 0.03f * pulse;
                    matrixStack.scale(w.getScaleX() * rimGhostScale, w.getScaleY() * rimGhostScale, w.getScaleZ() * rimGhostScale);
                    if (w.getSide() == Wheel.Side.RIGHT) {
                        matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
                    }
                    int wheelColor = IDyeable.getColorFromStack(heldSingle);
                    RenderUtil.renderColoredModel(RenderUtil.getModel(heldSingle), ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, wheelColor, 0xF000F0, OverlayTexture.NO_OVERLAY);
                    matrixStack.popPose();
                }
            }
            ++i;
        }
        return;
    }

    public static void applyPoseToPlayerModel(PlayerModel<AbstractClientPlayer> model, Dacia1310V2Kinematics.RiderPose pose) {
        model.body.x = pose.bodyX();
        model.body.y = pose.bodyY();
        model.body.z = pose.bodyZ();
        model.body.xRot = pose.bodyXRot();
        model.body.yRot = pose.bodyYRot();
        model.body.zRot = pose.bodyZRot();
        model.jacket.copyFrom(model.body);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.body, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.jacket, (float)0.0f, (float)0.0f);
        model.head.x = pose.headX();
        model.head.y = pose.headY();
        model.head.z = pose.headZ();
        model.head.zRot = pose.headZRot();
        model.hat.copyFrom(model.head);
        model.rightArm.x = pose.rightArmX();
        model.rightArm.y = pose.rightArmY();
        model.rightArm.z = pose.rightArmZ();
        model.rightArm.xRot = pose.rightArmXRot();
        model.rightArm.yRot = pose.rightArmYRot();
        model.rightArm.zRot = pose.rightArmZRot();
        model.rightSleeve.copyFrom(model.rightArm);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)pose.rightElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightSleeve, (float)0.0f, (float)pose.rightElbowBend());
        model.leftArm.x = pose.leftArmX();
        model.leftArm.y = pose.leftArmY();
        model.leftArm.z = pose.leftArmZ();
        model.leftArm.xRot = pose.leftArmXRot();
        model.leftArm.yRot = pose.leftArmYRot();
        model.leftArm.zRot = pose.leftArmZRot();
        model.leftSleeve.copyFrom(model.leftArm);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)pose.leftElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftSleeve, (float)0.0f, (float)pose.leftElbowBend());
        model.rightLeg.x = pose.rightLegX();
        model.rightLeg.y = pose.rightLegY();
        model.rightLeg.z = pose.rightLegZ();
        model.rightLeg.xRot = pose.rightLegXRot();
        model.rightLeg.yRot = pose.rightLegYRot();
        model.rightLeg.zRot = pose.rightLegZRot();
        model.rightPants.copyFrom(model.rightLeg);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightLeg, (float)0.0f, (float)pose.rightKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightPants, (float)0.0f, (float)pose.rightKneeBend());
        model.leftLeg.x = pose.leftLegX();
        model.leftLeg.y = pose.leftLegY();
        model.leftLeg.z = pose.leftLegZ();
        model.leftLeg.xRot = pose.leftLegXRot();
        model.leftLeg.yRot = pose.leftLegYRot();
        model.leftLeg.zRot = pose.leftLegZRot();
        model.leftPants.copyFrom(model.leftLeg);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftLeg, (float)0.0f, (float)pose.leftKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftPants, (float)0.0f, (float)pose.leftKneeBend());
    }

    @Override
    public void applyPlayerRender(T entity, Player player, float partialTicks, PoseStack matrixStack) {
        int index = ((VehicleEntity)(entity)).getSeatTracker().getSeatIndex(player.getUUID());
        if (index < 0) {
            return;
        }
        VehicleProperties properties = ((VehicleEntity)(entity)).getProperties();
        if (index >= properties.getSeats().size()) {
            return;
        }
        float suspRoll = ((ArticulatedVehicleEntity)entity).getSuspensionRollDegrees(partialTicks);
        float suspPitch = ((ArticulatedVehicleEntity)entity).getSuspensionPitchDegrees(partialTicks);
        if (Math.abs(suspRoll) < 1.0E-4f && Math.abs(suspPitch) < 1.0E-4f) {
            return;
        }
        Seat seat = properties.getSeats().get(index);
        Vec3 seatVec = seat.getPosition().add(0.0, (double)(properties.getAxleOffset() + properties.getWheelOffset()), 0.0).scale(properties.getBodyPosition().getScale()).scale(0.0625);
        double riderScale = Math.max(0.5, (double)properties.getRiderScale());
        double scale = 1.0666666666666667 / riderScale;
        double offsetX = seatVec.x * scale;
        double offsetY = (seatVec.y + player.getMyRidingOffset()) * scale + 1.5;
        double offsetZ = -seatVec.z * scale;
        matrixStack.translate(offsetX, offsetY, offsetZ);
        matrixStack.mulPose(Axis.ZP.rotationDegrees(suspRoll));
        matrixStack.mulPose(Axis.XP.rotationDegrees(-suspPitch));
        matrixStack.translate(-offsetX, -offsetY, -offsetZ);
    }

    @Override
    protected void renderRoadWheels(@Nullable T vehicle, VehicleProperties properties, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        if (this.jsonBodyId() != null) {
            this.renderRoadWheelsDefault(vehicle, properties, matrixStack, renderTypeBuffer, partialTicks, light);
        }
    }

    @Override
    protected void renderEngine(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
    }

    @Override
    protected void renderFuelPort(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        if (this.jsonBodyId() != null) {
            super.renderFuelPort(vehicle, matrixStack, renderTypeBuffer, light);
        }
    }

    @Override
    protected void renderTrunkHandle(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
    }

    @Override
    public double getGeoTranslateX() {
        return 0.0;
    }

    @Override
    public double getGeoTranslateY() {
        return -0.5;
    }

    @Override
    public double getGeoTranslateZ() {
        return 0.0;
    }

    @Override
    public float getGeoScale() {
        return 1.0f;
    }

    private static abstract class TranslucentRenderTypes
    extends RenderType {
        private TranslucentRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
            super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
        }

        static RenderType createNoDepthWrite(ResourceLocation texture, boolean cull) {
            return TranslucentRenderTypes.create((String)"articulated_vehicle_glass_translucent", (VertexFormat)DefaultVertexFormat.NEW_ENTITY, (VertexFormat.Mode)VertexFormat.Mode.QUADS, (int)256, (boolean)true, (boolean)true, (RenderType.CompositeState)RenderType.CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER).setTextureState((RenderStateShard.EmptyTextureStateShard)new RenderStateShard.TextureStateShard(texture, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(cull ? CULL : NO_CULL).setWriteMaskState(COLOR_WRITE).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(true));
        }
    }

    protected static final class GhostWheelGeoRenderer<V extends ArticulatedVehicleEntity>
    extends VehicleGeoRenderer<V> {
        private float ghostRed = 0.2f;
        private float ghostGreen = 1.0f;
        private float ghostBlue = 0.4f;
        private float ghostAlpha = 0.5f;

        protected GhostWheelGeoRenderer() {
        }

        public void renderGhost(@Nullable V vehicle, PoseStack poseStack, MultiBufferSource bufferSource, ResourceLocation model, ResourceLocation texture, float red, float green, float blue, float alpha) {
            this.ghostRed = red;
            this.ghostGreen = green;
            this.ghostBlue = blue;
            this.ghostAlpha = alpha;
            this.render(vehicle, poseStack, bufferSource, 0xF000F0, OverlayTexture.NO_OVERLAY, model, texture, -1);
        }

        @Override
        public RenderType getRenderType(V animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
            return AbstractArticulatedVehicleRenderer.getGlassRenderType(texture);
        }

        @Override
        public void actuallyRender(PoseStack poseStack, V animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, 0xF000F0, OverlayTexture.NO_OVERLAY, this.ghostRed, this.ghostGreen, this.ghostBlue, this.ghostAlpha);
        }
    }
}
