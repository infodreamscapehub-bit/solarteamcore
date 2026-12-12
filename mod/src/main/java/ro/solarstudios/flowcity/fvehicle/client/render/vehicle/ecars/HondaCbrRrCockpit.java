package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public final class HondaCbrRrCockpit {
    private static final double RAKE = Math.toRadians(20.0);
    private static final float STEM_Y = 8.0f;
    static final float STEM_Z = (float)(12.8 - 8.0 * Math.tan(RAKE));
    private static final float PLAYER_SCALE = 0.9375f;
    private static final float PLAYER_MODEL_ORIGIN = 24.016f;
    private static final float ELBOW_Y = 4.0f;
    private static final float ELBOW_TO_PALM = 5.5f;

    private HondaCbrRrCockpit() {
    }

    public static Quaternionf steeringRotation(float wheelAngle) {
        return new Quaternionf().rotationAxis((float)Math.toRadians((double)wheelAngle * 25.0 / 45.0), 0.0f, (float)Math.cos(RAKE), (float)(-Math.sin(RAKE)));
    }

    public static Vector3f grip(boolean right, Quaternionf steering) {
        int side = right ? -1 : 1;
        return new Vector3f((float)side * 4.525f, 3.9399996f, 6.92f - STEM_Z).rotate((Quaternionfc)steering).add(0.0f, 8.0f, STEM_Z);
    }

    public static Vector3f waistHold(boolean right, Vec3 driverSeat) {
        return new Vector3f((float)driverSeat.x + (right ? -3.75f : 3.75f), (float)driverSeat.y + 9.0f, (float)driverSeat.z + 1.6f);
    }

    public static ArmAngles reach(boolean right, boolean slim, float shoulderX, float shoulderY, float shoulderZ, Vec3 seat, double ridingOffset, Vector3f target) {
        double dx = ((double)target.x - seat.x) / 0.9375 - (double)shoulderX;
        double dy = (double)24.016f - ((double)target.y - seat.y - 16.0 * ridingOffset) / 0.9375 - (double)shoulderY;
        double dz = (seat.z - (double)target.z) / 0.9375 - (double)shoulderZ;
        double palmX = (double)(right ? -1 : 1) * (slim ? 0.5 : 1.0);
        double yInPlane = Math.sqrt(Math.max(0.0, dx * dx + dy * dy - palmX * palmX));
        double roll = Math.atan2(palmX, yInPlane) - Math.atan2(dx, dy);
        double cosElbow = (yInPlane * yInPlane + dz * dz - 16.0 - 30.25) / 44.0;
        double elbow = -Math.acos(Math.max(-1.0, Math.min(1.0, cosElbow)));
        double pitch = Math.atan2(dz, yInPlane) - Math.atan2(5.5 * Math.sin(elbow), 4.0 + 5.5 * Math.cos(elbow));
        return new ArmAngles((float)pitch, (float)roll, (float)elbow);
    }

    public record ArmAngles(float pitch, float roll, float elbow) {
    }
}
