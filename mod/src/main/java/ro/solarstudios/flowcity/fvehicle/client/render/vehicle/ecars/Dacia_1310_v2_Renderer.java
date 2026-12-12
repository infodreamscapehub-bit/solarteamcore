package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractArticulatedVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.Dacia1310V2Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Dacia_1310_v2_Entity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class Dacia_1310_v2_Renderer
extends AbstractArticulatedVehicleRenderer<Dacia_1310_v2_Entity> {
    public static final ResourceLocation BODY_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_body.geo.json");
    public static final ResourceLocation ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_elements.geo.json");
    public static final ResourceLocation GLASS_FIXED_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_glass_fixed.geo.json");
    public static final ResourceLocation[] DOOR_BODY_MODELS = new ResourceLocation[]{new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_fl_body.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_fr_body.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rl_body.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rr_body.geo.json")};
    public static final ResourceLocation[] DOOR_ELEMENTS_MODELS = new ResourceLocation[]{new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_fl_elements.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_fr_elements.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rl_elements.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rr_elements.geo.json")};
    public static final ResourceLocation[] DOOR_GLASS_MODELS = new ResourceLocation[]{new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_fl_glass.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_fr_glass.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rl_glass.geo.json"), new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rr_glass.geo.json")};
    public static final ResourceLocation DOOR_RL_FIXED_GLASS_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rl_fixed_glass.geo.json");
    public static final ResourceLocation DOOR_RR_FIXED_GLASS_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_door_rr_fixed_glass.geo.json");
    public static final ResourceLocation HOOD_BODY_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_hood_body.geo.json");
    public static final ResourceLocation HOOD_ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_hood_elements.geo.json");
    public static final ResourceLocation HOOD_PROP_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_hood_prop.geo.json");
    public static final ResourceLocation ENGINE_FAN_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_engine_fan.geo.json");
    public static final ResourceLocation TRUNK_BODY_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_trunk_body.geo.json");
    public static final ResourceLocation TRUNK_ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_trunk_elements.geo.json");
    public static final ResourceLocation TRUNK_CARGO_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_trunk_cargo.geo.json");
    public static final ResourceLocation ROOF_RACK_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_roof_rack.geo.json");
    public static final ResourceLocation ROOF_LUGGAGE_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_roof_luggage.geo.json");
    public static final ResourceLocation STEERING_WHEEL_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_steering_wheel.geo.json");
    public static final ResourceLocation GEAR_SHIFTER_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_gear_shifter.geo.json");
    public static final ResourceLocation MIRROR_TREE_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_mirror_tree.geo.json");
    public static final ResourceLocation EXHAUST_TIP_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_exhaust_tip.geo.json");
    public static final ResourceLocation WHEEL_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_wheel.geo.json");
    public static final ResourceLocation LIGHTS_LOW_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_low.geo.json");
    public static final ResourceLocation LIGHTS_HIGH_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_high.geo.json");
    public static final ResourceLocation LIGHTS_BRAKE_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_brake.geo.json");
    public static final ResourceLocation LIGHTS_REVERSE_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_reverse.geo.json");
    public static final ResourceLocation LIGHTS_TURN_LEFT_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_turn_left.geo.json");
    public static final ResourceLocation LIGHTS_TURN_RIGHT_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_turn_right.geo.json");
    public static final ResourceLocation LIGHTS_HAZARD_BTN_MODEL = new ResourceLocation("fvehicle", "geo/dacia/dacia_1310_v2_lights_hazard_btn.geo.json");
    public static final ResourceLocation BODY_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/dacia/dacia_1310_v2_body.png");
    public static final ResourceLocation ELEMENTS_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/dacia/dacia_1310_v2_elements.png");
    public static final ResourceLocation GLASS_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/dacia/dacia_1310_v2_glass.png");
    private static final double STEERING_X_MC = 0.33125;
    private static final double STEERING_Y_MC = 0.45;
    private static final double STEERING_Z_MC = 0.353125;
    private static final float STOCK_STEERING_TILT_DEG = 22.0f;
    private static final float CUSTOM_STEERING_TILT_DEG = -68.0f;
    private static final float CUSTOM_STEERING_SCALE = 0.72f;
    private static final double SHIFTER_Y_MC = 0.06875;
    private static final double SHIFTER_Z_MC = 0.25625;
    private static final double MIRROR_TREE_Y_MC = 0.97625;
    private static final double MIRROR_TREE_Z_MC = 0.2325;
    private static final double ENGINE_FAN_Y_MC = 0.25625;
    private static final double ENGINE_FAN_Z_MC = 1.509375;
    private static final double EXHAUST_X_MC = 0.415625;
    private static final double EXHAUST_Y_MC = 0.078125;
    private static final double EXHAUST_Z_MC = -1.6375;
    private static final double WHEEL_TRACK_X_MC = 0.56875;
    private static final double WHEEL_FRONT_Z_MC = 1.05;
    private static final double WHEEL_REAR_Z_MC = -1.0375;

    public static RenderType getGlassRenderType(ResourceLocation texture) {
        return AbstractArticulatedVehicleRenderer.getGlassRenderType(texture);
    }

    public static RenderType createClosedGlassRenderType(ResourceLocation texture) {
        return AbstractArticulatedVehicleRenderer.createClosedGlassRenderType(texture);
    }

    public Dacia_1310_v2_Renderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    public static boolean shouldRenderDedicatedSteelWheels(@Nullable ItemStack wheelStack, @Nullable Item standardWheelItem) {
        return wheelStack != null && !wheelStack.isEmpty() && standardWheelItem != null && wheelStack.getItem() == standardWheelItem;
    }

    public static void applyPoseToPlayerModel(PlayerModel<AbstractClientPlayer> model, Dacia1310V2Kinematics.RiderPose pose) {
        AbstractArticulatedVehicleRenderer.applyPoseToPlayerModel(model, pose);
    }

    @Override
    protected void render(@Nullable Dacia_1310_v2_Entity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        int cargoFill;
        double translateX = this.getGeoTranslateX();
        double translateY = this.getGeoTranslateY();
        double translateZ = this.getGeoTranslateZ();
        float scale = this.getGeoScale();
        if (vehicle != null && GeoDebugValues.DEBUG_MODE) {
            GeoDebugValues.sync(vehicle.getUUID(), this.getGeoTranslateX(), this.getGeoTranslateY(), this.getGeoTranslateZ(), this.getGeoScale());
            if (GeoDebugValues.isTarget(vehicle.getUUID())) {
                translateX = GeoDebugValues.x;
                translateY = GeoDebugValues.y;
                translateZ = GeoDebugValues.z;
                scale = GeoDebugValues.scale;
            }
        }
        int paintColor = this.resolvePaintColor(vehicle, 7772588);
        boolean powered = vehicle != null && vehicle.isEnginePowered();
        float wheelAngle = vehicle != null ? Mth.lerp((float)partialTicks, (float)vehicle.prevWheelAngle, (float)vehicle.wheelAngle) : 0.0f;
        float interpSpeed = vehicle != null ? Mth.lerp((float)partialTicks, (float)vehicle.prevCurrentSpeed, (float)vehicle.currentSpeed) : 0.0f;
        VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
        List<Wheel> propWheels = properties != null ? properties.getWheels() : Collections.emptyList();
        Wheel[] cornerProps = Dacia_1310_v2_Renderer.mapWheelsByCorner(propWheels);
        this.renderDedicatedCornerWheels(vehicle, matrixStack, renderTypeBuffer, light, translateY, scale, partialTicks, properties, cornerProps, 0.56875, 0.56875, 1.05, -1.0375, (Item)ModItems.STANDARD_WHEEL.get(), WheelValveAnchor.RimProfile.DACIA_STEEL, -1.3, WHEEL_MODEL, ELEMENTS_TEXTURE);
        matrixStack.pushPose();
        matrixStack.translate(translateX, translateY, translateZ);
        matrixStack.scale(scale, scale, scale);
        this.applySprungSuspensionPose(vehicle, matrixStack, partialTicks);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, BODY_MODEL, BODY_TEXTURE, paintColor);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, ELEMENTS_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.pushPose();
        matrixStack.translate(0.0, -translateY, 0.0);
        super.renderEngine(vehicle, matrixStack, renderTypeBuffer, light);
        super.renderFuelPort(vehicle, matrixStack, renderTypeBuffer, light);
        matrixStack.popPose();
        for (ArticulatedVehicleSpec.DoorSpec door : Dacia_1310_v2_Entity.SPEC.doors()) {
            int i = door.doorIndex();
            this.renderArticulatedDoor(vehicle, matrixStack, renderTypeBuffer, light, partialTicks, door, DOOR_BODY_MODELS[i], DOOR_ELEMENTS_MODELS[i], BODY_TEXTURE, ELEMENTS_TEXTURE, paintColor);
        }
        ArticulatedVehicleSpec.HingedPanelSpec hoodSpec = Dacia_1310_v2_Entity.SPEC.hood();
        if (hoodSpec != null) {
            float hoodOpen = vehicle != null ? vehicle.getHoodOpenProgress(partialTicks) : 0.0f;
            this.renderArticulatedHingedPanel(vehicle, matrixStack, renderTypeBuffer, light, hoodOpen, hoodSpec, HOOD_BODY_MODEL, HOOD_ELEMENTS_MODEL, null, BODY_TEXTURE, ELEMENTS_TEXTURE, paintColor);
            if (hoodOpen > 0.78f) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, HOOD_PROP_MODEL, ELEMENTS_TEXTURE, -1);
            }
        }
        matrixStack.pushPose();
        matrixStack.translate(0.0, 0.25625, 1.509375);
        if (vehicle != null) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(vehicle.getFanSpinDegrees(partialTicks)));
        }
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, ENGINE_FAN_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.popPose();
        ArticulatedVehicleSpec.HingedPanelSpec trunkSpec = Dacia_1310_v2_Entity.SPEC.trunk();
        if (trunkSpec != null) {
            float trunkOpen = vehicle != null ? vehicle.getTrunkOpenProgress(partialTicks) : 0.0f;
            this.renderArticulatedHingedPanel(vehicle, matrixStack, renderTypeBuffer, light, trunkOpen, trunkSpec, TRUNK_BODY_MODEL, TRUNK_ELEMENTS_MODEL, null, BODY_TEXTURE, ELEMENTS_TEXTURE, paintColor);
        }
        int n = cargoFill = vehicle != null ? vehicle.getCargoFillLevel() : 0;
        if (cargoFill >= 1) {
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, TRUNK_CARGO_MODEL, ELEMENTS_TEXTURE, -1);
        }
        if (vehicle != null && vehicle.hasRoofRack()) {
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, ROOF_RACK_MODEL, ELEMENTS_TEXTURE, -1);
            if (cargoFill >= 3) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, ROOF_LUGGAGE_MODEL, ELEMENTS_TEXTURE, -1);
            }
        }
        ItemStack customSteering = vehicle != null ? vehicle.getSteeringWheelStack() : ItemStack.EMPTY;
        matrixStack.pushPose();
        matrixStack.translate(0.33125, 0.45, 0.353125);
        if (!customSteering.isEmpty()) {
            matrixStack.mulPose(Axis.XP.rotationDegrees(-68.0f));
            matrixStack.mulPose(Axis.YP.rotationDegrees(wheelAngle * 3.2f));
            matrixStack.scale(0.72f, 0.72f, 0.72f);
            RenderUtil.renderColoredModel(RenderUtil.getModel(customSteering), ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, -1, light, OverlayTexture.NO_OVERLAY);
        } else {
            matrixStack.mulPose(Axis.XP.rotationDegrees(22.0f));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-wheelAngle * 3.2f));
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, STEERING_WHEEL_MODEL, ELEMENTS_TEXTURE, -1);
        }
        matrixStack.popPose();
        float shifterPitch = interpSpeed > 0.5f ? -12.0f : (interpSpeed < -0.5f ? 14.0f : 0.0f);
        matrixStack.pushPose();
        matrixStack.translate(0.0, 0.06875, 0.25625);
        if (shifterPitch != 0.0f) {
            matrixStack.mulPose(Axis.XP.rotationDegrees(shifterPitch));
        }
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, GEAR_SHIFTER_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.popPose();
        matrixStack.pushPose();
        matrixStack.translate(0.0, 0.97625, 0.2325);
        if (vehicle != null) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-vehicle.getMirrorTreeRollDegrees(partialTicks)));
            matrixStack.mulPose(Axis.XP.rotationDegrees(vehicle.getMirrorTreePitchDegrees(partialTicks)));
        }
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, MIRROR_TREE_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.popPose();
        matrixStack.pushPose();
        double exhJitterX = 0.0;
        double exhJitterY = 0.0;
        if (powered && vehicle != null) {
            float phase = ((float)vehicle.tickCount + partialTicks) * 2.35f;
            exhJitterX = Math.sin(phase) * 0.0045;
            exhJitterY = Math.cos(phase * 1.7f) * 0.0055;
        }
        matrixStack.translate(0.415625 + exhJitterX, 0.078125 + exhJitterY, -1.6375);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, EXHAUST_TIP_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.popPose();
        if (vehicle != null) {
            boolean blinkOn;
            if (vehicle.isLowBeamActive()) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_LOW_MODEL, ELEMENTS_TEXTURE, -1);
            }
            if (vehicle.isHighBeamActive()) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_HIGH_MODEL, ELEMENTS_TEXTURE, -1);
            }
            if (vehicle.isBrakingActive()) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_BRAKE_MODEL, ELEMENTS_TEXTURE, -1);
            }
            if (powered && interpSpeed < -0.5f) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_REVERSE_MODEL, ELEMENTS_TEXTURE, -1);
            }
            boolean bl = blinkOn = vehicle.tickCount / 6 % 2 == 0;
            if (blinkOn) {
                boolean hazards = vehicle.isHazardsActive();
                if (hazards || vehicle.isTurnLeftActive()) {
                    this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_TURN_LEFT_MODEL, ELEMENTS_TEXTURE, -1);
                }
                if (hazards || vehicle.isTurnRightActive()) {
                    this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_TURN_RIGHT_MODEL, ELEMENTS_TEXTURE, -1);
                }
                if (hazards) {
                    this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, LIGHTS_HAZARD_BTN_MODEL, ELEMENTS_TEXTURE, -1);
                }
            }
        }
        this.glassGeoRenderer.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, GLASS_FIXED_MODEL, GLASS_TEXTURE, -1);
        Iterator<ArticulatedVehicleSpec.DoorSpec> iterator = Dacia_1310_v2_Entity.SPEC.doors().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                matrixStack.popPose();
                this.renderWheelAndEngineServiceOverlay(vehicle, matrixStack, renderTypeBuffer, light, partialTicks, translateY, scale, properties, cornerProps, 0.56875, 0.56875, 1.05, -1.0375, (Item)ModItems.STANDARD_WHEEL.get(), WHEEL_MODEL, ELEMENTS_TEXTURE, -0.32, 0.05, 0.72, 0.32, 0.48, 1.52);
                return;
            }
            ArticulatedVehicleSpec.DoorSpec door = iterator.next();
            int i = door.doorIndex();
            ResourceLocation fixedRearGlass = i == 2 ? DOOR_RL_FIXED_GLASS_MODEL : (i == 3 ? DOOR_RR_FIXED_GLASS_MODEL : null);
            this.renderArticulatedDoorGlass(vehicle, matrixStack, renderTypeBuffer, light, partialTicks, door, DOOR_GLASS_MODELS[i], fixedRearGlass, GLASS_TEXTURE);
        }
    }

    @Override
    public void applyPlayerModel(Dacia_1310_v2_Entity entity, Player player, PlayerModel<AbstractClientPlayer> model, float partialTicks) {
        AbstractClientPlayer acp;
        int seatIndex = entity.getSeatTracker().getSeatIndex(player.getUUID());
        boolean isSlim = player instanceof AbstractClientPlayer && "slim".equals((acp = (AbstractClientPlayer)player).getModelName());
        float wheelAngle = Mth.lerp((float)partialTicks, (float)entity.prevWheelAngle, (float)entity.wheelAngle);
        float turnAngle = Mth.lerp((float)partialTicks, (float)entity.prevTurnAngle, (float)entity.turnAngle);
        float speed = Mth.lerp((float)partialTicks, (float)entity.prevCurrentSpeed, (float)entity.currentSpeed);
        float speedNormal = Mth.clamp((float)(speed / Math.max(1.0f, entity.getMaxSpeed())), (float)-1.0f, (float)1.0f);
        float turnAngleNormal = Mth.clamp((float)(turnAngle / 45.0f), (float)-1.0f, (float)1.0f);
        Dacia1310V2Kinematics.RiderPose pose = seatIndex <= 0 ? Dacia1310V2Kinematics.evaluateDriverPose(isSlim, wheelAngle, speedNormal, turnAngleNormal) : Dacia1310V2Kinematics.evaluatePassengerPose(isSlim, seatIndex, speedNormal, turnAngleNormal);
        Dacia_1310_v2_Renderer.applyPoseToPlayerModel(model, pose);
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.DACIA_1310_V2.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.DACIA_1310_V2.get()), parts, transforms);
        };
    }

    @Override
    public ResourceLocation getGeoModelLocation() {
        return BODY_MODEL;
    }

    @Override
    protected String jsonBodyId() {
        return "dacia_1310_v2";
    }
}
