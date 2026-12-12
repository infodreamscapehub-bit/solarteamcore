package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public enum VehiclePanelGestureType {
    DOOR_SWING,
    HOOD,
    TRUNK,
    SLIDING_DOOR,
    REAR_DOORS;

    private static final float MAX_COORD_BOUND = 12.0f;

    public int defaultDurationTicks(boolean opening, boolean exitPush, boolean seatedInside) {
        if (exitPush) {
            return 10;
        }
        if (seatedInside) {
            return 13;
        }
        return switch (this) {
            default -> throw new IncompatibleClassChangeError();
            case DOOR_SWING -> {
                if (opening) {
                    yield 14;
                }
                yield 13;
            }
            case HOOD, TRUNK, REAR_DOORS -> {
                if (opening) {
                    yield 16;
                }
                yield 15;
            }
            case SLIDING_DOOR -> opening ? 17 : 16;
        };
    }

    public boolean prefersTwoHands() {
        return this == HOOD || this == TRUNK || this == SLIDING_DOOR || this == REAR_DOORS;
    }

    public static Vec3 clampLocalTarget(Vec3 local) {
        if (local != null && Double.isFinite(local.x) && Double.isFinite(local.y) && Double.isFinite(local.z)) {
            return new Vec3(Mth.clamp((double)local.x, (double)-12.0, (double)12.0), Mth.clamp((double)local.y, (double)-12.0, (double)12.0), Mth.clamp((double)local.z, (double)-12.0, (double)12.0));
        }
        return Vec3.ZERO;
    }

    public static Vec3 resolveArticulatedDoorTarget(ArticulatedVehicleSpec spec, ArticulatedVehicleSpec.DoorSpec door, boolean opening, boolean seatedInside) {
        if (seatedInside) {
            Vec3 handle = door.innerHandleBox().getCenter();
            return VehiclePanelGestureType.clampLocalTarget(opening ? handle : VehiclePanelGestureType.rotateAroundDoorHinge(spec, door, handle, 0.55f));
        }
        AABB box = door.doorBox();
        double hingeZ = spec.bodyScale() * ((double)door.hingeZGeo() * 0.0625);
        double distMin = Math.abs(box.minZ - hingeZ);
        double distMax = Math.abs(box.maxZ - hingeZ);
        double latchZ = distMax >= distMin ? Mth.lerp((double)0.82, (double)box.minZ, (double)box.maxZ) : Mth.lerp((double)0.18, (double)box.minZ, (double)box.maxZ);
        double sideX = door.leftSide() ? box.maxX : box.minX;
        double handleY = Mth.lerp((double)0.6, (double)box.minY, (double)box.maxY);
        Vec3 closedHandle = new Vec3(sideX, handleY, latchZ);
        return VehiclePanelGestureType.clampLocalTarget(opening ? closedHandle : VehiclePanelGestureType.rotateAroundDoorHinge(spec, door, closedHandle, 0.65f));
    }

    public static Vec3 resolveArticulatedPanelTarget(ArticulatedVehicleSpec spec, ArticulatedVehicleSpec.HingedPanelSpec panel, boolean opening) {
        AABB box = panel.panelBox();
        double hingeY = spec.bodyScale() * (((double)panel.hingeYGeo() + spec.wheelOffset()) * 0.0625);
        double hingeZ = spec.bodyScale() * ((double)panel.hingeZGeo() * 0.0625);
        double distMin = Math.abs(box.minZ - hingeZ);
        double distMax = Math.abs(box.maxZ - hingeZ);
        double gripZ = distMax >= distMin ? Mth.lerp((double)0.86, (double)box.minZ, (double)box.maxZ) : Mth.lerp((double)0.14, (double)box.minZ, (double)box.maxZ);
        double centerX = (box.minX + box.maxX) * 0.5;
        double gripY = Mth.lerp((double)0.42, (double)box.minY, (double)box.maxY);
        if (opening) {
            return VehiclePanelGestureType.clampLocalTarget(new Vec3(centerX, gripY, gripZ));
        }
        double dir = panel.positivePitchToOpen() ? 1.0 : -1.0;
        double angleRad = Math.toRadians(dir * (double)panel.maxOpenDeg() * 0.6);
        double dy = gripY - hingeY;
        double dz = gripZ - hingeZ;
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        double rotY = hingeY + (dy * cos - dz * sin);
        double rotZ = hingeZ + (dy * sin + dz * cos);
        return VehiclePanelGestureType.clampLocalTarget(new Vec3(centerX, rotY, rotZ));
    }

    public static VehiclePanelGestureType forAmbulanceControl(AmbulanceControl part) {
        return switch (part) {
            case HOOD -> HOOD;
            case SLIDER -> SLIDING_DOOR;
            case REAR_LEFT, REAR_RIGHT -> REAR_DOORS;
            default -> DOOR_SWING;
        };
    }

    public static Vec3 resolveAmbulancePanelTarget(AmbulanceControl part, AABB box, boolean opening) {
        Vec3 base;
        double cx = (box.minX + box.maxX) * 0.5;
        double cy = Mth.lerp((double)0.45, (double)box.minY, (double)box.maxY);
        double cz = (box.minZ + box.maxZ) * 0.5;
        switch (part) {
            case CAB_LEFT: {
                Vec3 vec3 = new Vec3(box.maxX, Mth.lerp((double)0.55, (double)box.minY, (double)box.maxY), Mth.lerp((double)0.22, (double)box.minZ, (double)box.maxZ));
                break;
            }
            case CAB_RIGHT: {
                Vec3 vec3 = new Vec3(box.minX, Mth.lerp((double)0.55, (double)box.minY, (double)box.maxY), Mth.lerp((double)0.22, (double)box.minZ, (double)box.maxZ));
                break;
            }
            case SLIDER: {
                Vec3 vec3 = new Vec3(box.minX, Mth.lerp((double)0.52, (double)box.minY, (double)box.maxY), Mth.lerp((double)0.75, (double)box.minZ, (double)box.maxZ));
                break;
            }
            case REAR_LEFT: {
                Vec3 vec3 = new Vec3(Mth.lerp((double)0.18, (double)box.minX, (double)box.maxX), Mth.lerp((double)0.48, (double)box.minY, (double)box.maxY), box.minZ);
                break;
            }
            case REAR_RIGHT: {
                Vec3 vec3 = new Vec3(Mth.lerp((double)0.82, (double)box.minX, (double)box.maxX), Mth.lerp((double)0.48, (double)box.minY, (double)box.maxY), box.minZ);
                break;
            }
            case HOOD: {
                Vec3 vec3 = new Vec3(cx, cy, Mth.lerp((double)0.85, (double)box.minZ, (double)box.maxZ));
                break;
            }
            default: {
                Vec3 vec3 = base = new Vec3(cx, cy, cz);
            }
        }
        if (opening) {
            return VehiclePanelGestureType.clampLocalTarget(base);
        }
        if (part == AmbulanceControl.SLIDER) {
            return VehiclePanelGestureType.clampLocalTarget(base.add(0.0, 0.0, -0.95));
        }
        if (part == AmbulanceControl.HOOD) {
            return VehiclePanelGestureType.clampLocalTarget(base.add(0.0, 0.55, -0.25));
        }
        if (part == AmbulanceControl.CAB_LEFT || part == AmbulanceControl.CAB_RIGHT) {
            double sideSign = part == AmbulanceControl.CAB_LEFT ? 1.0 : -1.0;
            return VehiclePanelGestureType.clampLocalTarget(base.add(sideSign * 0.55, 0.0, -0.2));
        }
        if (part != AmbulanceControl.REAR_LEFT && part != AmbulanceControl.REAR_RIGHT) {
            return VehiclePanelGestureType.clampLocalTarget(base);
        }
        double sideSign = part == AmbulanceControl.REAR_LEFT ? 1.0 : -1.0;
        return VehiclePanelGestureType.clampLocalTarget(base.add(sideSign * 0.55, 0.0, -0.45));
    }

    private static Vec3 rotateAroundDoorHinge(ArticulatedVehicleSpec spec, ArticulatedVehicleSpec.DoorSpec door, Vec3 point, float fraction) {
        double hx = spec.bodyScale() * ((double)(-door.hingeXGeo()) * 0.0625);
        double hz = spec.bodyScale() * ((double)door.hingeZGeo() * 0.0625);
        double yawRad = Math.toRadians((door.leftSide() ? -1.0 : 1.0) * (double)door.maxOpenDeg() * (double)fraction);
        double dx = point.x - hx;
        double dz = point.z - hz;
        double cos = Math.cos(yawRad);
        double sin = Math.sin(yawRad);
        return new Vec3(hx + dx * cos + dz * sin, point.y, hz - dx * sin + dz * cos);
    }
}
