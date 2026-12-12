package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public enum AmbulanceControl {
    CAB_LEFT(-14.2, 3.0, 5.8, -12.0, 14.2, 21.8),
    CAB_RIGHT(12.0, 3.0, 5.8, 14.2, 14.2, 21.8),
    SLIDER(12.0, 1.0, -14.0, 14.2, 27.1, 5.6),
    REAR_LEFT(-12.1, -0.6, -37.95, -0.08, 29.0, -36.1),
    REAR_RIGHT(0.08, -0.6, -37.95, 12.1, 29.0, -36.1),
    HOOD(-12.1, 8.8, 27.0, 12.1, 13.5, 36.9),
    DRIVER(-10.8, 5.1, 8.2, -2.2, 16.7, 17.0),
    PASSENGER(2.2, 5.1, 8.2, 10.8, 16.7, 17.0),
    STRETCHER(-5.2, 8.1, -33.2, 2.85, 11.0, -2.4),
    ATTENDANT(6.5, 7.1, -28.65, 12.9, 17.9, -20.8),
    HEADLIGHTS(-2.04, 9.62, 18.9, -0.67, 10.76, 19.92),
    BEACONS(-0.58, 9.62, 18.9, 0.77, 10.76, 19.92),
    SIREN(0.86, 9.62, 18.9, 2.23, 10.76, 19.92),
    DRAWER_0_0(-8.1, 1.96, -33.535, -7.45, 6.38, -26.185),
    DRAWER_0_1(-8.1, 6.68, -33.535, -7.45, 11.1, -26.185),
    DRAWER_1_0(-8.1, 1.96, -25.865, -7.45, 6.38, -18.515),
    DRAWER_1_1(-8.1, 6.68, -25.865, -7.45, 11.1, -18.515),
    DRAWER_2_0(-8.1, 1.96, -18.195, -7.45, 6.38, -10.845),
    DRAWER_2_1(-8.1, 6.68, -18.195, -7.45, 11.1, -10.845),
    DRAWER_3_0(-8.1, 1.96, -10.525, -7.45, 6.38, -3.175),
    DRAWER_3_1(-8.1, 6.68, -10.525, -7.45, 11.1, -3.175),
    IV_STAND(3.4, 1.5, -20.2, 10.0, 25.8, -13.4);

    public static final int PANEL_COUNT;
    public static final int DRAWER_COUNT;
    private final AABB box;

    private AmbulanceControl(double x0, double y0, double z0, double x1, double y1, double z1) {
        this.box = new AABB(-x1 / 16.0, y0 / 16.0, z0 / 16.0, -x0 / 16.0, y1 / 16.0, z1 / 16.0);
    }

    public AABB box() {
        return this.box;
    }

    public boolean isPanel() {
        return this.ordinal() < PANEL_COUNT;
    }

    public boolean isSeat() {
        return this.ordinal() >= DRIVER.ordinal() && this.ordinal() <= ATTENDANT.ordinal();
    }

    public int seatIndex() {
        return this.ordinal() - DRIVER.ordinal();
    }

    public boolean isDrawer() {
        return this.ordinal() >= DRAWER_0_0.ordinal() && this.ordinal() <= DRAWER_3_1.ordinal();
    }

    public int drawerIndex() {
        return this.isDrawer() ? this.ordinal() - DRAWER_0_0.ordinal() : -1;
    }

    public String drawerModelPart() {
        int idx = this.drawerIndex();
        if (idx < 0) {
            return "";
        }
        return "drawer_" + idx / 2 + "_" + idx % 2;
    }

    public Matrix4f motion(float t) {
        Matrix4f m = new Matrix4f();
        if (this.isDrawer()) {
            m.translate(-0.05625f * t, 0.0f, 0.0f);
            return m;
        }
        switch (this) {
            case CAB_LEFT: 
            case CAB_RIGHT: {
                float side = this == CAB_LEFT ? 1.0f : -1.0f;
                m.translate(side * 13.2f / 16.0f, 0.0f, 1.375f).rotateY((float)Math.toRadians(-71.0f * side * t)).translate(-side * 13.2f / 16.0f, 0.0f, -1.375f);
                break;
            }
            case REAR_LEFT: 
            case REAR_RIGHT: {
                float side = this == REAR_LEFT ? 1.0f : -1.0f;
                m.translate(side * 0.75f, 0.0f, -2.33125f).rotateY((float)Math.toRadians(-109.0f * side * t)).translate(-side * 0.75f, 0.0f, 2.33125f);
                break;
            }
            case SLIDER: {
                m.translate(-0.109375f * Math.min(1.0f, 5.0f * t), 0.0f, -1.24375f * Math.max(0.0f, (t - 0.13f) / 0.87f));
                break;
            }
            case HOOD: {
                m.translate(0.0f, 0.8175f, 1.68375f).rotateX((float)Math.toRadians(-66.0f * t)).translate(0.0f, -0.8175f, -1.68375f);
                break;
            }
        }
        return m;
    }

    public AABB entityBox(AmbulanceEntity vehicle) {
        float scale = (float)vehicle.getProperties().getBodyPosition().getScale();
        double lift = vehicle.getProperties().getWheelOffset() * scale / 16.0f;
        return new AABB(this.box.minX * (double)scale, this.box.minY * (double)scale + lift, this.box.minZ * (double)scale, this.box.maxX * (double)scale, this.box.maxY * (double)scale + lift, this.box.maxZ * (double)scale);
    }

    public AABB dockEntityBox(AmbulanceEntity vehicle) {
        if (this != STRETCHER) {
            return this.entityBox(vehicle);
        }
        float scale = (float)vehicle.getProperties().getBodyPosition().getScale();
        double lift = vehicle.getProperties().getWheelOffset() * scale / 16.0f;
        return new AABB(this.box.minX * (double)scale, 0.075 * (double)scale + lift, -2.21875 * (double)scale, this.box.maxX * (double)scale, 0.71875 * (double)scale + lift, -0.075 * (double)scale);
    }

    public Matrix4f entityMotion(AmbulanceEntity vehicle, float partialTick) {
        float scale = (float)vehicle.getProperties().getBodyPosition().getScale();
        float lift = vehicle.getProperties().getWheelOffset() * scale / 16.0f;
        return new Matrix4f().translate(0.0f, lift, 0.0f).scale(scale).mul((Matrix4fc)this.motion(vehicle.progress(this, partialTick))).scale(1.0f / scale).translate(0.0f, -lift, 0.0f);
    }

    public boolean doorOpen(AmbulanceEntity vehicle) {
        return switch (this) {
            case DRIVER -> vehicle.active(CAB_LEFT);
            case PASSENGER -> vehicle.active(CAB_RIGHT);
            case STRETCHER, ATTENDANT -> {
                if (vehicle.active(SLIDER) || vehicle.active(REAR_LEFT) || vehicle.active(REAR_RIGHT)) {
                    yield true;
                }
                yield false;
            }
            default -> false;
        };
    }

    public static boolean isInsideRearCabin(AmbulanceEntity vehicle, Vec3 localPos) {
        double unit = vehicle.getProperties().getBodyPosition().getScale() / 16.0;
        double z = localPos.z / unit;
        return Math.abs(localPos.x) < 12.0 * unit && localPos.y > unit * 6.5 && localPos.y < unit * 33.8 && z > -36.5 && z < 5.1;
    }

    public boolean accessible(AmbulanceEntity vehicle, Vec3 start, Vec3 end) {
        boolean cab;
        if (!this.isSeat() && !this.isDrawer() && this != IV_STAND) {
            return true;
        }
        if (this.isSeat() && !this.doorOpen(vehicle)) {
            return false;
        }
        double unit = vehicle.getProperties().getBodyPosition().getScale() / 16.0;
        boolean bl = cab = this == DRIVER || this == PASSENGER;
        if (cab) {
            double z = start.z / unit;
            if (Math.abs(start.x) < 12.0 * unit && start.y > unit * 6.5 && start.y < unit * 33.8 && z > 6.2 && z < 19.5) {
                return true;
            }
        } else if (AmbulanceControl.isInsideRearCabin(vehicle, start)) {
            return true;
        }
        if (this == DRIVER) {
            return AmbulanceControl.through(vehicle, CAB_LEFT, start, end);
        }
        if (this == PASSENGER) {
            return AmbulanceControl.through(vehicle, CAB_RIGHT, start, end);
        }
        return AmbulanceControl.through(vehicle, SLIDER, start, end) || AmbulanceControl.through(vehicle, REAR_LEFT, start, end) || AmbulanceControl.through(vehicle, REAR_RIGHT, start, end);
    }

    private static boolean through(AmbulanceEntity vehicle, AmbulanceControl door, Vec3 start, Vec3 end) {
        if (!vehicle.active(door)) {
            return false;
        }
        AABB portal = door.entityBox(vehicle);
        if (door == CAB_LEFT || door == CAB_RIGHT) {
            portal = portal.expandTowards(0.0, 0.85, 0.0);
        } else if (door == REAR_LEFT || door == REAR_RIGHT) {
            portal = portal.inflate(0.02, 0.0, 0.0);
        }
        return portal.contains(start) || portal.clip(start, end).isPresent();
    }

    static {
        PANEL_COUNT = HOOD.ordinal() + 1;
        DRAWER_COUNT = DRAWER_3_1.ordinal() - DRAWER_0_0.ordinal() + 1;
    }
}
