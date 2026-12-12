package ro.solarstudios.flowcity.fvehicle.util;

import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Dacia_1310_v2_Entity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public final class WheelValveAnchor {
    public static final float VALVE_STEM_TILT_DEG = 18.0f;
    public static final double VALVE_CHUCK_SEAT_OFFSET = 0.0575;
    private static final double COS_TILT = Math.cos(Math.toRadians(18.0));
    private static final double SIN_TILT = Math.sin(Math.toRadians(18.0));
    private static final double HONDA_RAKE_RAD = Math.toRadians(20.0);
    private static final double HONDA_STEM_Z_BLOCKS = (12.8 - 8.0 * Math.tan(HONDA_RAKE_RAD)) / 16.0;

    private WheelValveAnchor() {
    }

    public static RimProfile resolveProfile(WheeledVehicleEntity vehicle, int wheelIndex, boolean canSplitItemWheel) {
        boolean standardWheel;
        ItemStack stack = vehicle.getWheelStack(wheelIndex);
        boolean bl = standardWheel = ModItems.STANDARD_WHEEL.isPresent() && stack.is((Item)ModItems.STANDARD_WHEEL.get());
        if (vehicle instanceof AmbulanceEntity && standardWheel) {
            return RimProfile.AMBULANTA_ALLOY;
        }
        if (vehicle instanceof Dacia_1310_v2_Entity && standardWheel) {
            return RimProfile.DACIA_STEEL;
        }
        if (vehicle instanceof HondaCbrRrEntity && WheelValveAnchor.isUncoloredStandardWheel(stack)) {
            return RimProfile.HONDA_CBR_RR_CAST;
        }
        return canSplitItemWheel ? RimProfile.ITEM_WHEEL : RimProfile.GEO_FALLBACK_STEEL;
    }

    public static boolean isUncoloredStandardWheel(ItemStack stack) {
        IDyeable dyeable;
        Item item;
        return ModItems.STANDARD_WHEEL.isPresent() && stack.is((Item)ModItems.STANDARD_WHEEL.get()) && (item = stack.getItem()) instanceof IDyeable && !(dyeable = (IDyeable)item).hasColor(stack);
    }

    public static int resolveOutwardSign(WheeledVehicleEntity vehicle, int wheelIndex) {
        PartPosition body = vehicle.getProperties().getBodyPosition();
        return vehicle.localHub((int)wheelIndex).x >= body.getX() ? 1 : -1;
    }

    public static ValvePose computeLocalValvePose(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks, boolean canSplitItemWheel) {
        float steerDeg;
        double rx;
        VehicleProperties props = vehicle.getProperties();
        List<Wheel> wheels = props.getWheels();
        if (wheelIndex < 0 || wheelIndex >= wheels.size()) {
            return new ValvePose(Vec3.ZERO, Vec3.ZERO, new Vec3(1.0, 0.0, 0.0));
        }
        Wheel wheel = wheels.get(wheelIndex);
        PartPosition body = props.getBodyPosition();
        double bodyScale = body.getScale();
        RimProfile profile = WheelValveAnchor.resolveProfile(vehicle, wheelIndex, canSplitItemWheel);
        Vec3 hubLocal = WheelValveAnchor.resolveRenderedHubLocal(vehicle, props, wheel, wheelIndex, profile);
        int outwardSign = hubLocal.x >= body.getX() ? 1 : -1;
        double ry = switch (profile) {
            case AMBULANTA_ALLOY -> {
                rx = (double)wheel.getScaleX() / 1.4 * bodyScale;
                yield (double)wheel.getScaleY() / 1.4 * bodyScale;
            }
            case DACIA_STEEL -> {
                rx = bodyScale;
                yield bodyScale;
            }
            case HONDA_CBR_RR_CAST -> {
                double widthFactor = wheel.getPosition() == Wheel.Position.FRONT ? 0.9 : 1.04;
                rx = widthFactor * (double)wheel.getScaleX() * bodyScale;
                yield (double)wheel.getScaleY() / 1.48 * bodyScale;
            }
            case GEO_FALLBACK_STEEL -> {
                rx = (double)wheel.getScaleX() * ((double)wheel.getWidth() / 5.2) * bodyScale;
                yield (double)wheel.getScaleY() / 1.3 * bodyScale;
            }
            case ITEM_WHEEL -> {
                rx = (double)wheel.getScaleX() * bodyScale;
                yield (double)wheel.getScaleY() * bodyScale;
            }
            default -> {
                rx = bodyScale;
                yield bodyScale;
            }
        };
        double dropY = profile.dropUnits() / 16.0 * ry;
        Vec3 rimCenter = new Vec3(hubLocal.x, hubLocal.y + dropY, hubLocal.z);
        Vec3 radialOffset = new Vec3((double)outwardSign * (profile.rimFaceXUnits() / 16.0) * rx, -(profile.rimRadiusUnits() / 16.0) * ry, 0.0);
        Vec3 dirLocal = new Vec3((double)outwardSign * COS_TILT, SIN_TILT, 0.0).normalize();
        float spinDeg = WheelValveAnchor.resolveSpinDegrees(vehicle, wheel, profile, partialTicks);
        if (Math.abs(spinDeg) > 1.0E-4f) {
            float spinRad = -spinDeg * ((float)Math.PI / 180);
            radialOffset = radialOffset.xRot(spinRad);
            dirLocal = dirLocal.xRot(spinRad).normalize();
        }
        Vec3 seatLocal = rimCenter.add(radialOffset);
        if (wheel.getPosition() == Wheel.Position.FRONT && Math.abs(steerDeg = Mth.lerp((float)partialTicks, (float)vehicle.prevWheelAngle, (float)vehicle.wheelAngle)) > 1.0E-4f) {
            if (vehicle instanceof HondaCbrRrEntity) {
                Quaternionf steerQ = new Quaternionf().rotationAxis((float)Math.toRadians((double)steerDeg * 25.0 / 45.0), 0.0f, (float)Math.cos(HONDA_RAKE_RAD), (float)(-Math.sin(HONDA_RAKE_RAD)));
                Vector3f relSeat = new Vector3f((float)seatLocal.x, (float)seatLocal.y, (float)(seatLocal.z - HONDA_STEM_Z_BLOCKS)).rotate((Quaternionfc)steerQ);
                seatLocal = new Vec3((double)relSeat.x(), (double)relSeat.y(), (double)relSeat.z() + HONDA_STEM_Z_BLOCKS);
                Vector3f rotDir = new Vector3f((float)dirLocal.x, (float)dirLocal.y, (float)dirLocal.z).rotate((Quaternionfc)steerQ);
                dirLocal = new Vec3((double)rotDir.x(), (double)rotDir.y(), (double)rotDir.z()).normalize();
            } else {
                float steerRad = steerDeg * ((float)Math.PI / 180);
                seatLocal = seatLocal.subtract(hubLocal).yRot(steerRad).add(hubLocal);
                dirLocal = dirLocal.yRot(steerRad).normalize();
            }
        }
        Vec3 chuckLocal = seatLocal.add(dirLocal.scale(0.0575));
        return new ValvePose(seatLocal, chuckLocal, dirLocal);
    }

    public static ValvePose computeWorldValvePose(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks, boolean canSplitItemWheel) {
        ValvePose local = WheelValveAnchor.computeLocalValvePose(vehicle, wheelIndex, partialTicks, canSplitItemWheel);
        float yawDeg = WheelValveAnchor.interpolateModifiedYaw(vehicle, partialTicks);
        float yawRad = -yawDeg * ((float)Math.PI / 180);
        Vec3 vehiclePos = vehicle.getPosition(partialTicks);
        return new ValvePose(local.seatPos().yRot(yawRad).add(vehiclePos), local.chuckPos().yRot(yawRad).add(vehiclePos), local.outwardDir().yRot(yawRad).normalize());
    }

    public static Vec3 computeWorldValveSeatPos(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks) {
        return WheelValveAnchor.computeWorldValvePose(vehicle, wheelIndex, partialTicks, true).seatPos();
    }

    private static float interpolateModifiedYaw(WheeledVehicleEntity vehicle, float partialTicks) {
        float yRot = Mth.lerp((float)partialTicks, (float)vehicle.yRotO, (float)vehicle.getYRot());
        if (vehicle instanceof LandVehicleEntity) {
            LandVehicleEntity land = (LandVehicleEntity)vehicle;
            return yRot - Mth.lerp((float)partialTicks, (float)land.prevAdditionalYaw, (float)land.additionalYaw);
        }
        return yRot;
    }

    private static Vec3 resolveRenderedHubLocal(WheeledVehicleEntity vehicle, VehicleProperties props, Wheel wheel, int wheelIndex, RimProfile profile) {
        if (vehicle instanceof Dacia_1310_v2_Entity && profile != RimProfile.DACIA_STEEL) {
            Wheel matched = WheelValveAnchor.findDaciaCornerWheel(props.getWheels(), wheelIndex);
            Wheel target = matched != null ? matched : wheel;
            PartPosition body = props.getBodyPosition();
            double x = ((double)target.getOffsetX() + (double)(target.getWidth() * target.getScaleX()) / 2.0) * (double)target.getSide().getOffset();
            return new Vec3(x, (double)(target.getOffsetY() + props.getWheelOffset()), (double)target.getOffsetZ()).scale(body.getScale() / 16.0).add(body.getX(), body.getY(), body.getZ());
        }
        return vehicle.localHub(wheelIndex);
    }

    @Nullable
    private static Wheel findDaciaCornerWheel(List<Wheel> propWheels, int cornerIdx) {
        boolean isLeftSide;
        Wheel w;
        boolean isFront;
        int idx;
        Iterator<Wheel> iterator = propWheels.iterator();
        do {
            if (!iterator.hasNext()) {
                return null;
            }
            w = iterator.next();
            isLeftSide = (double)(w.getOffsetX() * (float)w.getSide().getOffset()) >= 0.0;
        } while ((idx = ((isFront = w.getPosition() == Wheel.Position.FRONT) ? 0 : 2) + (isLeftSide ? 0 : 1)) != cornerIdx);
        return w;
    }

    private static float resolveSpinDegrees(WheeledVehicleEntity vehicle, Wheel wheel, RimProfile profile, float partialTicks) {
        if (vehicle instanceof LandVehicleEntity) {
            boolean alwaysSpin;
            LandVehicleEntity land = (LandVehicleEntity)vehicle;
            boolean bl = alwaysSpin = profile == RimProfile.HONDA_CBR_RR_CAST;
            if (alwaysSpin || land.isMoving()) {
                float rot = wheel.getPosition() == Wheel.Position.REAR ? Mth.lerp((float)partialTicks, (float)land.prevRearWheelRotation, (float)land.rearWheelRotation) : Mth.lerp((float)partialTicks, (float)land.prevFrontWheelRotation, (float)land.frontWheelRotation);
                return -rot;
            }
        }
        return 0.0f;
    }

    public static enum RimProfile {
        AMBULANTA_ALLOY(1.56, 3.34, -1.3875),
        DACIA_STEEL(1.32, 3.05, -1.3),
        HONDA_CBR_RR_CAST(1.38, 3.12, 0.0),
        GEO_FALLBACK_STEEL(1.32, 3.05, -1.3),
        ITEM_WHEEL(1.62, 2.45, -0.95);

        private final double rimFaceXUnits;
        private final double rimRadiusUnits;
        private final double dropUnits;

        private RimProfile(double rimFaceXUnits, double rimRadiusUnits, double dropUnits) {
            this.rimFaceXUnits = rimFaceXUnits;
            this.rimRadiusUnits = rimRadiusUnits;
            this.dropUnits = dropUnits;
        }

        public double rimFaceXUnits() {
            return this.rimFaceXUnits;
        }

        public double rimRadiusUnits() {
            return this.rimRadiusUnits;
        }

        public double dropUnits() {
            return this.dropUnits;
        }
    }

    public record ValvePose(Vec3 seatPos, Vec3 chuckPos, Vec3 outwardDir) {
    }
}
