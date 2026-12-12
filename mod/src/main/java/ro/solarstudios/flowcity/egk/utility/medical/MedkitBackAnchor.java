package ro.solarstudios.flowcity.egk.utility.medical;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.egk.utility.client.ClientDownedState;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;

public final class MedkitBackAnchor {
    public static final float FALL_DURATION_TICKS = 18.0f;
    public static final double SUPINE_GROUND_Y = 0.16;
    public static final double SUPINE_CENTER_Z = -0.82;
    public static final double SUPINE_PITCH_DEG = 90.0;
    public static final double PRONE_GROUND_Y = 0.14;
    public static final double PRONE_CENTER_Z = 0.72;
    public static final double PRONE_PITCH_DEG = -90.0;
    private static final double PLAYER_SCALE = 0.9375;
    private static final double TORSO_BACK_MY = 3.6;
    private static final double TORSO_LATERAL_MX = 1.95;
    private static final double TORSO_BACK_MZ = 2.02;

    private MedkitBackAnchor() {
    }

    public static float buckleProgress(float rawFall) {
        float t = Mth.clamp((float)(rawFall / 0.45f), (float)0.0f, (float)1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public static float collapseProgress(float rawFall, boolean supine) {
        float start = supine ? 0.28f : 0.15f;
        float t = Mth.clamp((float)((rawFall - start) / (1.0f - start)), (float)0.0f, (float)1.0f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    public static boolean isPatientSupine(Player patient) {
        if (patient == null) {
            return true;
        }
        if (patient.level().isClientSide()) {
            return ClientOnly.isSupine(patient);
        }
        return !MedicalCare.conscious(patient);
    }

    public static float computeWallNudgeZ(Player patient, float bodyYawDeg, boolean supine, float collapse) {
        if (patient == null || patient.level() == null || patient.isPassenger() || collapse < 0.25f) {
            return 0.0f;
        }
        Level level = patient.level();
        Vec3 origin = patient.position();
        double yawRad = bodyYawDeg * ((float)Math.PI / 180);
        double zx = Math.sin(yawRad);
        double zz = -Math.cos(yawRad);
        double posExt = supine ? 0.98 : 0.72;
        double negExt = supine ? 0.8 : 1.05;
        double probeY = origin.y + 0.28;
        double posClip = MedkitBackAnchor.measureEndClip(level, origin, zx, zz, probeY, posExt);
        double negClip = MedkitBackAnchor.measureEndClip(level, origin, -zx, -zz, probeY, negExt);
        return Mth.clamp((float)((float)(negClip - posClip)), (float)-0.52f, (float)0.52f) * collapse;
    }

    private static double measureEndClip(Level level, Vec3 origin, double dirX, double dirZ, double probeY, double maxExt) {
        for (double dist = 0.35; dist <= maxExt + 0.01; dist += 0.18) {
            double px = origin.x + dirX * dist;
            double pz = origin.z + dirZ * dist;
            AABB probe = new AABB(px - 0.11, probeY - 0.1, pz - 0.11, px + 0.11, probeY + 0.1, pz + 0.11);
            if (!level.getBlockCollisions(null, probe).iterator().hasNext()) continue;
            return Math.max(0.0, maxExt - Math.max(0.18, dist - 0.12));
        }
        return 0.0;
    }

    public static PadPair computeWorldPads(Player patient, float partialTick, float fallProgress, float chestLiftBlocks, float rollDeg) {
        Vec3 basePos = patient.getPosition(partialTick);
        float bodyYaw = Mth.rotLerp((float)partialTick, (float)patient.yBodyRotO, (float)patient.yBodyRot);
        boolean supine = MedkitBackAnchor.isPatientSupine(patient);
        float collapse = MedkitBackAnchor.collapseProgress(Mth.clamp((float)fallProgress, (float)0.0f, (float)1.0f), supine);
        float wallNudge = MedkitBackAnchor.computeWallNudgeZ(patient, bodyYaw, supine, collapse);
        return MedkitBackAnchor.computeWorldPads(basePos, bodyYaw, fallProgress, chestLiftBlocks, rollDeg, supine, wallNudge);
    }

    public static PadPair computeWorldPads(Vec3 patientPos, float bodyYawDeg, float fallProgress, float chestLiftBlocks, float rollDeg) {
        return MedkitBackAnchor.computeWorldPads(patientPos, bodyYawDeg, fallProgress, chestLiftBlocks, rollDeg, true, 0.0f);
    }

    public static PadPair computeWorldPads(Vec3 patientPos, float bodyYawDeg, float fallProgress, float chestLiftBlocks, float rollDeg, boolean supine, float wallNudgeZ) {
        float rawFall = Mth.clamp((float)fallProgress, (float)0.0f, (float)1.0f);
        float collapse = MedkitBackAnchor.collapseProgress(rawFall, supine);
        double targetPitchDeg = supine ? 90.0 : -90.0;
        double pitchRad = Math.toRadians(targetPitchDeg) * (double)collapse;
        double cosP = Math.cos(pitchRad);
        double sinP = Math.sin(pitchRad);
        double groundY = supine ? 0.16 : 0.14;
        double centerZ = supine ? -0.82 : 0.72;
        double torsoMz = supine ? -2.02 : 2.02;
        double localNormalZ = supine ? -1.0 : 1.0;
        double yawRad = bodyYawDeg * ((float)Math.PI / 180);
        Vec3 localXAxis = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        Vec3 localZAxis = new Vec3(Math.sin(yawRad), 0.0, -Math.cos(yawRad));
        Vec3 localYAxis = new Vec3(0.0, 1.0, 0.0);
        double rollRad = rollDeg * ((float)Math.PI / 180);
        double cosR = Math.cos(rollRad);
        double sinR = Math.sin(rollRad);
        Vec3 leftPos = MedkitBackAnchor.transformModelPoint(patientPos, localXAxis, localYAxis, localZAxis, 1.95, 3.6, torsoMz, collapse, groundY, centerZ, wallNudgeZ, cosP, sinP, chestLiftBlocks, cosR, sinR);
        Vec3 rightPos = MedkitBackAnchor.transformModelPoint(patientPos, localXAxis, localYAxis, localZAxis, -1.95, 3.6, torsoMz, collapse, groundY, centerZ, wallNudgeZ, cosP, sinP, chestLiftBlocks, cosR, sinR);
        Vec3 torsoCenter = MedkitBackAnchor.transformModelPoint(patientPos, localXAxis, localYAxis, localZAxis, 0.0, 3.6, torsoMz, collapse, groundY, centerZ, wallNudgeZ, cosP, sinP, chestLiftBlocks, cosR, sinR);
        double ny = -localNormalZ * sinP;
        double nz = localNormalZ * cosP;
        Vec3 normal = localYAxis.scale(ny).add(localZAxis.scale(nz)).normalize();
        return new PadPair(leftPos, rightPos, normal, torsoCenter);
    }

    private static Vec3 transformModelPoint(Vec3 origin, Vec3 localXAxis, Vec3 localYAxis, Vec3 localZAxis, double mx, double my, double mz, float collapse, double groundY, double centerZ, float wallNudgeZ, double cosP, double sinP, float chestLiftBlocks, double cosR, double sinR) {
        double s = 0.05859375;
        double xRot = -mx * s;
        double yRot = 0.9375 * (1.501 - my / 16.0);
        double zRot = mz * s;
        double yPitch = yRot * cosP - zRot * sinP + groundY * (double)collapse + (double)chestLiftBlocks;
        double zPitch = yRot * sinP + zRot * cosP + centerZ * (double)collapse + (double)wallNudgeZ;
        double xRoll = xRot * cosR - yPitch * sinR * 0.15;
        double yFinal = xRot * sinR + yPitch;
        return origin.add(localXAxis.scale(xRoll)).add(localYAxis.scale(yFinal)).add(localZAxis.scale(zPitch));
    }

    private static final class ClientOnly {
        private ClientOnly() {
        }

        private static boolean isSupine(Player patient) {
            return !ClientDownedState.conscious(patient.getUUID());
        }
    }

    public record PadPair(Vec3 leftPos, Vec3 rightPos, Vec3 outwardNormal, Vec3 torsoCenter) {
    }
}
