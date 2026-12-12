package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.WheelValveClientRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.HondaCbrRrCockpit;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.KawasakiZ900Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.PosedMotorcycleRenderer;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class HondaCbrRrRenderer
extends PosedMotorcycleRenderer<HondaCbrRrEntity> {
    private static final ResourceLocation BODY = HondaCbrRrRenderer.geometry("body");
    private static final ResourceLocation ELEMENTS = HondaCbrRrRenderer.geometry("elements");
    private static final ResourceLocation FACTORY_LIVERY = HondaCbrRrRenderer.geometry("factory_livery");
    private static final ResourceLocation PLAIN_FLANKS = HondaCbrRrRenderer.geometry("plain_flanks");
    private static final ResourceLocation LIGHTS = HondaCbrRrRenderer.geometry("lights");
    private static final ResourceLocation FENDER = HondaCbrRrRenderer.geometry("fender");
    private static final ResourceLocation FORK = HondaCbrRrRenderer.geometry("fork");
    private static final ResourceLocation FRONT_DISCS = HondaCbrRrRenderer.geometry("front_discs");
    private static final ResourceLocation REAR_SPROCKET = HondaCbrRrRenderer.geometry("rear_sprocket");
    private static final ResourceLocation STOCK_WHEEL = HondaCbrRrRenderer.geometry("wheel");
    private static final ResourceLocation STOCK_WHEEL_FLAT = HondaCbrRrRenderer.geometry("wheel_flat");
    private static final ResourceLocation STOCK_WHEEL_RIM = HondaCbrRrRenderer.geometry("wheel_rim");
    private static final ResourceLocation PAINT = HondaCbrRrRenderer.texture("body");
    private static final ResourceLocation TRIM = HondaCbrRrRenderer.texture("elements");
    private static final List<SpecialLivery> STANDARD_WRAP_LIVERIES = List.of(new SpecialLivery(HondaCbrRrRenderer.geometry("redbull_body"), HondaCbrRrRenderer.geometry("redbull_fender"), HondaCbrRrRenderer.texture("redbull")), new SpecialLivery(HondaCbrRrRenderer.geometry("hrc_body"), HondaCbrRrRenderer.geometry("hrc_fender"), HondaCbrRrRenderer.texture("hrc")), new SpecialLivery(HondaCbrRrRenderer.geometry("egk_body"), HondaCbrRrRenderer.geometry("egk_fender"), HondaCbrRrRenderer.texture("egk")), new SpecialLivery(HondaCbrRrRenderer.geometry("r1_body"), HondaCbrRrRenderer.geometry("r1_fender"), HondaCbrRrRenderer.texture("r1")), new SpecialLivery(HondaCbrRrRenderer.geometry("shark_body"), HondaCbrRrRenderer.geometry("shark_fender"), HondaCbrRrRenderer.texture("shark")), new SpecialLivery(HondaCbrRrRenderer.geometry("monster_body"), HondaCbrRrRenderer.geometry("monster_fender"), HondaCbrRrRenderer.texture("monster")), new SpecialLivery(HondaCbrRrRenderer.geometry("hell_body"), HondaCbrRrRenderer.geometry("hell_fender"), HondaCbrRrRenderer.texture("hell")));
    private static final Map<Integer, SpecialLivery> SPECIAL_LIVERIES = Map.of(1320989, new SpecialLivery(HondaCbrRrRenderer.geometry("christmas_body"), HondaCbrRrRenderer.geometry("christmas_fender"), HondaCbrRrRenderer.texture("christmas")), 663117, STANDARD_WRAP_LIVERIES.get(0), 1706766, STANDARD_WRAP_LIVERIES.get(1), 2497285, STANDARD_WRAP_LIVERIES.get(2), 2361611, STANDARD_WRAP_LIVERIES.get(3), 1968140, STANDARD_WRAP_LIVERIES.get(4), 665104, STANDARD_WRAP_LIVERIES.get(5), 2819851, STANDARD_WRAP_LIVERIES.get(6));

    @Nullable
    private ResourceLocation resolveWrapGeometry(SpecialLivery livery, boolean standardWrap, boolean bodyPart) {
        ResourceLocation preferred;
        ResourceLocation resourceLocation = preferred = bodyPart ? livery.body() : livery.fender();
        if (this.GEO_RENDERER.hasBakedModel(preferred)) {
            return preferred;
        }
        if (standardWrap) {
            for (SpecialLivery candidate : STANDARD_WRAP_LIVERIES) {
                ResourceLocation alt = bodyPart ? candidate.body() : candidate.fender();
                if (!this.GEO_RENDERER.hasBakedModel(alt)) continue;
                return alt;
            }
        }
        return null;
    }

    public HondaCbrRrRenderer(Supplier<VehicleProperties> properties) {
        super(properties, KawasakiZ900Kinematics.Posture.SUPERSPORT);
    }

    private static ResourceLocation geometry(String part) {
        return new ResourceLocation("fvehicle", "geo/motociclete/honda_cbr_rr_" + part + ".geo.json");
    }

    private static ResourceLocation texture(String part) {
        return new ResourceLocation("fvehicle", "textures/entity/motociclete/honda_cbr_rr_" + part + ".png");
    }

    @Override
    protected void render(@Nullable HondaCbrRrEntity vehicle, PoseStack stack, MultiBufferSource buffer, float partialTicks, int light) {
        boolean renderedSpecialFender;
        boolean renderedSpecialBody;
        int paint;
        int n = paint = vehicle == null ? ((Integer)this.colorProperty.get(null)).intValue() : vehicle.getColor();
        if (vehicle == null && paint == -1) {
            paint = 15603239;
        }
        int lampLight = vehicle != null && vehicle.isEnginePowered() ? 0xF000F0 : light;
        stack.pushPose();
        if (vehicle != null && GeoDebugValues.DEBUG_MODE) {
            GeoDebugValues.sync(vehicle.getUUID(), 0.0, this.getGeoTranslateY(), 0.0, 1.0f);
            if (GeoDebugValues.isTarget(vehicle.getUUID())) {
                stack.translate(GeoDebugValues.x, GeoDebugValues.y - this.getGeoTranslateY(), GeoDebugValues.z);
                stack.scale(GeoDebugValues.scale, GeoDebugValues.scale, GeoDebugValues.scale);
            }
        }
        int rgbPaint = paint & 0xFFFFFF;
        SpecialLivery specialLivery = SPECIAL_LIVERIES.get(rgbPaint);
        boolean standardWrap = rgbPaint != 1320989;
        ResourceLocation wrapBody = specialLivery != null ? this.resolveWrapGeometry(specialLivery, standardWrap, true) : null;
        stack.pushPose();
        stack.translate(0.0, this.getGeoTranslateY(), 0.0);
        boolean bl = renderedSpecialBody = wrapBody != null && this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, wrapBody, specialLivery.texture(), -1);
        if (!renderedSpecialBody) {
            this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, BODY, PAINT, paint);
        }
        this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, ELEMENTS, TRIM, -1);
        if (!renderedSpecialBody) {
            if (rgbPaint == 15603239) {
                this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, FACTORY_LIVERY, TRIM, -1);
            } else {
                this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, PLAIN_FLANKS, PAINT, paint);
            }
        }
        this.GEO_RENDERER.render(vehicle, stack, buffer, lampLight, OverlayTexture.NO_OVERLAY, LIGHTS, TRIM, -1);
        this.renderHub(vehicle, stack, buffer, partialTicks, light, ((VehicleProperties)this.vehiclePropertiesProperty.get(vehicle)).getFirstRearWheel());
        stack.popPose();
        stack.pushPose();
        if (vehicle != null) {
            float pivotZ = HondaCbrRrCockpit.STEM_Z / 16.0f;
            stack.translate(0.0f, 0.0f, pivotZ);
            stack.mulPose(HondaCbrRrCockpit.steeringRotation(this.driverSteeringAngle(vehicle, partialTicks)));
            stack.translate(0.0f, 0.0f, -pivotZ);
        }
        stack.pushPose();
        stack.translate(0.0, this.getGeoTranslateY(), 0.0);
        ResourceLocation wrapFender = specialLivery != null ? this.resolveWrapGeometry(specialLivery, standardWrap, false) : null;
        boolean bl2 = renderedSpecialFender = wrapFender != null && this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, wrapFender, specialLivery.texture(), -1);
        if (!renderedSpecialFender) {
            this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, FENDER, PAINT, paint);
        }
        this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, FORK, TRIM, -1);
        this.renderHub(vehicle, stack, buffer, partialTicks, light, ((VehicleProperties)this.vehiclePropertiesProperty.get(vehicle)).getFirstFrontWheel());
        stack.popPose();
        Wheel frontWheel = ((VehicleProperties)this.vehiclePropertiesProperty.get(vehicle)).getFirstFrontWheel();
        if (!HondaCbrRrRenderer.usesStockWheel(this.wheelFor(vehicle, frontWheel))) {
            this.renderForkWheel(vehicle, stack, buffer, partialTicks, light);
        }
        stack.popPose();
        stack.popPose();
        this.renderTrunkHandle(vehicle, stack, buffer, light);
    }

    @Override
    protected float driverSteeringAngle(HondaCbrRrEntity vehicle, float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)vehicle.prevWheelAngle, (float)vehicle.wheelAngle);
    }

    @Override
    protected void applyArms(HondaCbrRrEntity vehicle, Player player, PlayerModel<AbstractClientPlayer> model, KawasakiZ900Kinematics.RiderPose pose, int seatIndex, boolean slim, float partialTicks) {
        Vector3f left;
        Vector3f right;
        List<Seat> seats = vehicle.getProperties().getSeats();
        Vec3 driverSeat = seats.get(0).getPosition();
        Vec3 seat = seats.get(seatIndex).getPosition();
        if (seatIndex == 0) {
            Quaternionf steering = HondaCbrRrCockpit.steeringRotation(this.driverSteeringAngle(vehicle, partialTicks));
            right = HondaCbrRrCockpit.grip(true, steering);
            left = HondaCbrRrCockpit.grip(false, steering);
        } else {
            if (vehicle.getControllingPassenger() == null) {
                super.applyArms(vehicle, player, model, pose, seatIndex, slim, partialTicks);
                return;
            }
            right = HondaCbrRrCockpit.waistHold(true, driverSeat);
            left = HondaCbrRrCockpit.waistHold(false, driverSeat);
        }
        HondaCbrRrRenderer.placeHand(model.rightArm, model.rightSleeve, true, slim, seat, player.getMyRidingOffset(), right);
        HondaCbrRrRenderer.placeHand(model.leftArm, model.leftSleeve, false, slim, seat, player.getMyRidingOffset(), left);
    }

    @Override
    protected float resolveAppliedElbowBend(PlayerModel<AbstractClientPlayer> model, HondaCbrRrEntity vehicle, Player player, boolean right, int seatIndex, boolean slim, float partialTicks, float defaultBend) {
        Vector3f target;
        List<Seat> seats = vehicle.getProperties().getSeats();
        if (seatIndex >= seats.size()) {
            return defaultBend;
        }
        Vec3 driverSeat = seats.get(0).getPosition();
        Vec3 seat = seats.get(seatIndex).getPosition();
        if (seatIndex == 0) {
            Quaternionf steering = HondaCbrRrCockpit.steeringRotation(this.driverSteeringAngle(vehicle, partialTicks));
            target = HondaCbrRrCockpit.grip(right, steering);
        } else {
            if (vehicle.getControllingPassenger() == null) {
                return defaultBend;
            }
            target = HondaCbrRrCockpit.waistHold(right, driverSeat);
        }
        ModelPart arm = right ? model.rightArm : model.leftArm;
        return HondaCbrRrCockpit.reach(right, slim, arm.x, arm.y, arm.z, seat, player.getMyRidingOffset(), target).elbow();
    }

    private static void placeHand(ModelPart arm, ModelPart sleeve, boolean right, boolean slim, Vec3 seat, double ridingOffset, Vector3f target) {
        HondaCbrRrCockpit.ArmAngles angles = HondaCbrRrCockpit.reach(right, slim, arm.x, arm.y, arm.z, seat, ridingOffset, target);
        HondaCbrRrRenderer.setArmRotation(arm, sleeve, angles.pitch(), 0.0f, angles.roll(), angles.elbow());
    }

    private void renderHub(@Nullable HondaCbrRrEntity vehicle, PoseStack stack, MultiBufferSource buffer, float partialTicks, int light, @Nullable Wheel wheel) {
        float width;
        ItemStack wheelStack = this.wheelFor(vehicle, wheel);
        if (wheel == null || wheelStack.isEmpty()) {
            return;
        }
        boolean front = wheel.getPosition() == Wheel.Position.FRONT;
        boolean stock = HondaCbrRrRenderer.usesStockWheel(wheelStack);
        boolean damaged = vehicle != null && vehicle.isWheelDamaged(vehicle.getProperties().getWheels().indexOf(wheel));
        stack.pushPose();
        stack.translate(0.0, (double)wheel.getOffsetY() / 16.0, (double)wheel.getOffsetZ() / 16.0);
        if (stock && damaged) {
            width = front ? 0.9f : 1.04f;
            stack.translate(0.0, -1.1283783783783783 * (double)wheel.getScaleY() / 16.0, 0.0);
            stack.pushPose();
            stack.scale(width * wheel.getScaleX(), wheel.getScaleY() / 1.48f, wheel.getScaleZ() / 1.48f);
            this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, STOCK_WHEEL_FLAT, TRIM, -1);
            stack.popPose();
        }
        if (vehicle != null && (stock || vehicle.isMoving())) {
            stack.mulPose(Axis.XP.rotationDegrees(-wheel.getWheelRotation(vehicle, partialTicks)));
        }
        this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, front ? FRONT_DISCS : REAR_SPROCKET, TRIM, -1);
        if (stock) {
            width = front ? 0.9f : 1.04f;
            float rimScaleX = width * wheel.getScaleX();
            float rimScaleY = wheel.getScaleY() / 1.48f;
            float rimScaleZ = wheel.getScaleZ() / 1.48f;
            stack.scale(rimScaleX, rimScaleY, rimScaleZ);
            this.GEO_RENDERER.render(vehicle, stack, buffer, light, OverlayTexture.NO_OVERLAY, damaged ? STOCK_WHEEL_RIM : STOCK_WHEEL, TRIM, -1);
            if (vehicle != null && damaged) {
                int slot = vehicle.getProperties().getWheels().indexOf(wheel);
                float bodyScale = (float)vehicle.getProperties().getBodyPosition().getScale();
                WheelValveClientRenderer.renderInCurrentRimFrame(vehicle, slot, WheelValveAnchor.RimProfile.HONDA_CBR_RR_CAST, 1, rimScaleX * bodyScale, rimScaleY * bodyScale, rimScaleZ * bodyScale, stack, buffer, light, partialTicks);
            }
        }
        stack.popPose();
    }

    @Override
    protected boolean renderDamagedHub(@Nullable HondaCbrRrEntity vehicle, Wheel wheel, PoseStack pose, MultiBufferSource buffers, float t, int light) {
        if (HondaCbrRrRenderer.usesStockWheel(this.wheelFor(vehicle, wheel))) {
            return true;
        }
        return super.renderDamagedHub(vehicle, wheel, pose, buffers, t, light);
    }

    private static boolean usesStockWheel(ItemStack stack) {
        return stack.is((Item)ModItems.STANDARD_WHEEL.get()) && !((IDyeable)stack.getItem()).hasColor(stack);
    }

    @Override
    protected void renderWheel(@Nullable HondaCbrRrEntity vehicle, Wheel wheel, ItemStack item, BakedModel model, float partialTicks, PoseStack stack, MultiBufferSource buffer, int light) {
        if (!HondaCbrRrRenderer.usesStockWheel(item)) {
            super.renderWheel(vehicle, wheel, item, model, partialTicks, stack, buffer, light);
        }
    }

    @Override
    public double getGeoTranslateY() {
        return -0.5;
    }

    @Override
    public ResourceLocation getGeoModelLocation() {
        return BODY;
    }

    @Override
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.HONDA_CBR_RR.get()), SpecialModels.SMALL_FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.HONDA_CBR_RR.get()), parts, transforms);
        };
    }

    private record SpecialLivery(ResourceLocation body, ResourceLocation fender, ResourceLocation texture) {
    }
}
