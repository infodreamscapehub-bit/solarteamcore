package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.KawasakiZ900Kinematics;

public final class MotorcycleMountKinematics {
    public static final float DEFAULT_STAND_LATERAL_BLOCKS = 1.15f;
    public static final float CLOSE_STANCE_LATERAL_BLOCKS = 0.72f;
    public static final float MAX_MOUNT_STAND_YAW_DEG = 52.0f;
    public static final float MAX_DISMOUNT_TURN_YAW_DEG = 36.0f;
    public static final float MAX_SWING_ARC_BLOCKS = 0.12f;
    public static final float MAX_BIKE_MOUNT_SHIFT_LEAN_DEG = 2.6f;
    public static final float KICKSTAND_LEAN_DEG = 8.5f;
    public static final float MAX_BIKE_SUSPENSION_DIP_BLOCKS = 0.036f;
    public static final float DRIVER_MOUNT_FRACTION = 0.6511628f;
    public static final float DRIVER_MOUNT_VISUAL_END = 0.60465115f;
    public static final float DRIVER_DISMOUNT_KICK_FRACTION = 0.3488372f;
    public static final float DRIVER_DISMOUNT_VISUAL_END = 0.95348835f;
    public static final float PASSENGER_VISUAL_END = 0.9285714f;

    private MotorcycleMountKinematics() {
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    public static float smootherStep(float edge0, float edge1, float x) {
        if (!(edge1 <= edge0)) {
            float t = MotorcycleMountKinematics.clamp((x - edge0) / (edge1 - edge0), 0.0f, 1.0f);
            return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
        }
        return x >= edge1 ? 1.0f : 0.0f;
    }

    public static float bellPulse(float center, float halfWidth, float x) {
        float dist = Math.abs(x - center);
        if (dist >= halfWidth) {
            return 0.0f;
        }
        float t = 1.0f - dist / halfWidth;
        return t * t * (3.0f - 2.0f * t);
    }

    public static MountFrame evaluate(boolean mounting, int seatIndex, int sideSign, float sequenceProgress, float baseKickstandDeploy, float endpointLocalLeft, float endpointLocalUp, float endpointLocalFwd, float seatLocalLeft, float seatLocalUp, float seatLocalFwd, boolean slim, boolean hasDriver, KawasakiZ900Kinematics.Posture posture, KawasakiZ900Kinematics.RiderPose targetPose) {
        int side;
        float rawU = MotorcycleMountKinematics.clamp(sequenceProgress, 0.0f, 1.0f);
        int n = side = sideSign < 0 ? -1 : 1;
        if (seatIndex != 0) {
            float visualU = MotorcycleMountKinematics.clamp(rawU / 0.9285714f, 0.0f, 1.0f);
            MountFrame base = MotorcycleMountKinematics.evaluateMountDismountPhase(mounting, 1, side, visualU, endpointLocalLeft, endpointLocalUp, endpointLocalFwd, seatLocalLeft, seatLocalUp, seatLocalFwd, slim, hasDriver, posture, targetPose);
            float baseLean = 8.5f * MotorcycleMountKinematics.clamp(baseKickstandDeploy, 0.0f, 1.0f);
            return new MountFrame(base.riderPose(), base.localLeftBlocks(), base.localUpBlocks(), base.localFwdBlocks(), base.groundBlend(), base.arcLiftBlocks(), base.bodyYawDeg(), baseLean + base.bikeLeanLeftDeg(), base.bikeSuspensionDipBlocks(), MotorcycleMountKinematics.clamp(baseKickstandDeploy, 0.0f, 1.0f), base.firstPersonCameraPitchDeg(), base.firstPersonCameraRollDeg(), base.firstPersonCameraDipBlocks());
        }
        if (mounting) {
            if (rawU < 0.6511628f) {
                float mountU = MotorcycleMountKinematics.clamp(rawU / 0.60465115f, 0.0f, 1.0f);
                MountFrame mount = MotorcycleMountKinematics.evaluateMountDismountPhase(true, 0, side, mountU, endpointLocalLeft, endpointLocalUp, endpointLocalFwd, seatLocalLeft, seatLocalUp, seatLocalFwd, slim, hasDriver, posture, targetPose);
                return new MountFrame(mount.riderPose(), mount.localLeftBlocks(), mount.localUpBlocks(), mount.localFwdBlocks(), mount.groundBlend(), mount.arcLiftBlocks(), mount.bodyYawDeg(), 8.5f + mount.bikeLeanLeftDeg(), mount.bikeSuspensionDipBlocks(), 1.0f, mount.firstPersonCameraPitchDeg(), mount.firstPersonCameraRollDeg(), mount.firstPersonCameraDipBlocks());
            }
            float kickU = MotorcycleMountKinematics.clamp((rawU - 0.6511628f) / 0.3488372f, 0.0f, 1.0f);
            return MotorcycleMountKinematics.evaluateKickstandPhase(true, kickU, seatLocalLeft, seatLocalUp, seatLocalFwd, targetPose);
        }
        if (rawU < 0.3488372f) {
            float kickU = MotorcycleMountKinematics.clamp(rawU / 0.3488372f, 0.0f, 1.0f);
            return MotorcycleMountKinematics.evaluateKickstandPhase(false, kickU, seatLocalLeft, seatLocalUp, seatLocalFwd, targetPose);
        }
        float dismountU = MotorcycleMountKinematics.clamp((rawU - 0.3488372f) / 0.60465115f, 0.0f, 1.0f);
        MountFrame dismount = MotorcycleMountKinematics.evaluateMountDismountPhase(false, 0, side, dismountU, endpointLocalLeft, endpointLocalUp, endpointLocalFwd, seatLocalLeft, seatLocalUp, seatLocalFwd, slim, hasDriver, posture, targetPose);
        return new MountFrame(dismount.riderPose(), dismount.localLeftBlocks(), dismount.localUpBlocks(), dismount.localFwdBlocks(), dismount.groundBlend(), dismount.arcLiftBlocks(), dismount.bodyYawDeg(), 8.5f + dismount.bikeLeanLeftDeg(), dismount.bikeSuspensionDipBlocks(), 1.0f, dismount.firstPersonCameraPitchDeg(), dismount.firstPersonCameraRollDeg(), dismount.firstPersonCameraDipBlocks());
    }

    private static MountFrame evaluateKickstandPhase(boolean raisingUp, float kickU, float seatLocalLeft, float seatLocalUp, float seatLocalFwd, KawasakiZ900Kinematics.RiderPose targetPose) {
        float u = MotorcycleMountKinematics.clamp(kickU, 0.0f, 1.0f);
        float kickBell = (float)Math.sin(Math.PI * (double)MotorcycleMountKinematics.clamp((u - 0.06f) / 0.88f, 0.0f, 1.0f));
        float kickstandDeploy = raisingUp ? 1.0f - MotorcycleMountKinematics.smootherStep(0.34f, 0.84f, u) : MotorcycleMountKinematics.smootherStep(0.18f, 0.68f, u);
        float bikeLeanLeftDeg = raisingUp ? 8.5f * (1.0f - MotorcycleMountKinematics.smootherStep(0.1f, 0.66f, u)) : 8.5f * MotorcycleMountKinematics.smootherStep(0.44f, 0.96f, u);
        float settleDip = raisingUp ? 0.014f * MotorcycleMountKinematics.bellPulse(0.6f, 0.25f, u) : 0.018f * MotorcycleMountKinematics.bellPulse(0.82f, 0.18f, u);
        float legSweep = raisingUp ? -0.18f * MotorcycleMountKinematics.bellPulse(0.28f, 0.22f, u) + 0.56f * MotorcycleMountKinematics.bellPulse(0.62f, 0.28f, u) : 0.48f * MotorcycleMountKinematics.bellPulse(0.26f, 0.22f, u) - 0.26f * MotorcycleMountKinematics.bellPulse(0.64f, 0.26f, u);
        float kneeLift = 0.78f * kickBell;
        float legAbduct = -0.2f * kickBell;
        float leftLegXRot = targetPose.leftLegXRot() + legSweep;
        float leftLegYRot = targetPose.leftLegYRot() - 0.14f * kickBell;
        float leftLegZRot = targetPose.leftLegZRot() + legAbduct;
        float leftKneeBend = MotorcycleMountKinematics.clamp(targetPose.leftKneeBend() + kneeLift, 0.0f, 1.55f);
        float torsoRoll = 0.06f * kickBell;
        float torsoPitch = 0.04f * kickBell;
        float bodyXRot = targetPose.bodyXRot() + torsoPitch;
        float bodyZRot = targetPose.bodyZRot() + torsoRoll;
        float targetWaistX = 0.5f * (targetPose.leftLegX() + targetPose.rightLegX());
        float targetWaistY = 0.5f * (targetPose.leftLegY() + targetPose.rightLegY());
        float targetWaistZ = 0.5f * (targetPose.leftLegZ() + targetPose.rightLegZ());
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float cosZ = (float)Math.cos(bodyZRot);
        float sinZ = (float)Math.sin(bodyZRot);
        float bodyX = targetWaistX + 12.0f * sinZ;
        float bodyY = targetWaistY - 12.0f * cosX * cosZ;
        float bodyZ = targetWaistZ - 12.0f * sinX;
        KawasakiZ900Kinematics.RiderPose kickedPose = kickBell < 1.0E-5f && Math.abs(legSweep) < 1.0E-5f ? targetPose : new KawasakiZ900Kinematics.RiderPose(bodyX, bodyY, bodyZ, bodyXRot, targetPose.bodyYRot(), bodyZRot, bodyX, bodyY, bodyZ, -bodyZRot * 0.55f, targetPose.rightArmX(), targetPose.rightArmY(), targetPose.rightArmZ(), targetPose.rightArmXRot(), targetPose.rightArmYRot(), targetPose.rightArmZRot(), targetPose.rightElbowBend(), targetPose.leftArmX(), targetPose.leftArmY(), targetPose.leftArmZ(), targetPose.leftArmXRot(), targetPose.leftArmYRot(), targetPose.leftArmZRot(), targetPose.leftElbowBend(), targetPose.rightLegX(), targetPose.rightLegY(), targetPose.rightLegZ(), targetPose.rightLegXRot(), targetPose.rightLegYRot(), targetPose.rightLegZRot(), targetPose.rightKneeBend(), targetPose.leftLegX(), targetPose.leftLegY(), targetPose.leftLegZ(), leftLegXRot, leftLegYRot, leftLegZRot, leftKneeBend);
        float fpPitchDeg = 2.2f * kickBell;
        float fpRollDeg = raisingUp ? 2.8f * kickBell : -2.8f * kickBell;
        float fpDipBlocks = 0.025f * kickBell;
        return new MountFrame(kickedPose, seatLocalLeft, seatLocalUp, seatLocalFwd, 0.0f, 0.0f, 0.0f, bikeLeanLeftDeg, settleDip, kickstandDeploy, fpPitchDeg, fpRollDeg, fpDipBlocks);
    }

    private static MountFrame evaluateMountDismountPhase(boolean mounting, int seatIndex, int side, float visualU, float endpointLocalLeft, float endpointLocalUp, float endpointLocalFwd, float seatLocalLeft, float seatLocalUp, float seatLocalFwd, boolean slim, boolean hasDriver, KawasakiZ900Kinematics.Posture posture, KawasakiZ900Kinematics.RiderPose targetPose) {
        float bodyYawDeg;
        float localFwdBlocks;
        float localLeftBlocks;
        float u = MotorcycleMountKinematics.clamp(visualU, 0.0f, 1.0f);
        float s = mounting ? MotorcycleMountKinematics.smootherStep(0.0f, 1.0f, u) : 1.0f - MotorcycleMountKinematics.smootherStep(0.0f, 1.0f, u);
        float closeLeft = (float)side * 0.72f;
        if (mounting) {
            float approach = MotorcycleMountKinematics.smootherStep(0.0f, 0.3f, u);
            float mountSlide = MotorcycleMountKinematics.smootherStep(0.3f, 0.86f, u);
            localLeftBlocks = MotorcycleMountKinematics.lerp(mountSlide, MotorcycleMountKinematics.lerp(approach, endpointLocalLeft, closeLeft), seatLocalLeft);
            localFwdBlocks = MotorcycleMountKinematics.lerp(mountSlide, MotorcycleMountKinematics.lerp(approach, endpointLocalFwd, seatLocalFwd), seatLocalFwd);
        } else {
            float dismountSlide = MotorcycleMountKinematics.smootherStep(0.14f, 0.7f, u);
            float stepOut = MotorcycleMountKinematics.smootherStep(0.66f, 1.0f, u);
            localLeftBlocks = MotorcycleMountKinematics.lerp(stepOut, MotorcycleMountKinematics.lerp(dismountSlide, seatLocalLeft, closeLeft), endpointLocalLeft);
            localFwdBlocks = MotorcycleMountKinematics.lerp(stepOut, MotorcycleMountKinematics.lerp(dismountSlide, seatLocalFwd, seatLocalFwd), endpointLocalFwd);
        }
        float groundBlend = 1.0f - MotorcycleMountKinematics.smootherStep(0.16f, 0.78f, s);
        float localUpBlocks = MotorcycleMountKinematics.lerp(groundBlend, seatLocalUp, endpointLocalUp);
        float swingBell = (float)Math.sin(Math.PI * (double)MotorcycleMountKinematics.clamp((s - 0.14f) / 0.68f, 0.0f, 1.0f));
        float arcLiftBlocks = (seatIndex == 0 ? 0.12f : 0.102f) * swingBell;
        if (mounting) {
            bodyYawDeg = (float)side * 52.0f * (1.0f - MotorcycleMountKinematics.smootherStep(0.16f, 0.74f, u));
        } else {
            float turnOut = MotorcycleMountKinematics.smootherStep(0.14f, 0.44f, u) * (1.0f - MotorcycleMountKinematics.smootherStep(0.72f, 0.96f, u));
            bodyYawDeg = (float)side * 36.0f * turnOut;
        }
        float settlePulse = mounting ? MotorcycleMountKinematics.bellPulse(0.78f, 0.2f, u) : MotorcycleMountKinematics.bellPulse(0.22f, 0.2f, u);
        float leanEnvelope = mounting ? MotorcycleMountKinematics.bellPulse(0.56f, 0.34f, u) : MotorcycleMountKinematics.bellPulse(0.42f, 0.34f, u);
        float bikeLeanLeftDeg = (float)side * 2.6f * leanEnvelope;
        float bikeSuspensionDipBlocks = 0.036f * settlePulse;
        float fpPitchDeg = mounting ? 5.5f * swingBell - 4.0f * settlePulse : -4.5f * settlePulse + 5.0f * swingBell;
        float fpRollDeg = (float)(-side) * (3.6f * swingBell + 1.8f * leanEnvelope);
        float fpDipBlocks = 0.06f * swingBell + 0.03f * settlePulse;
        KawasakiZ900Kinematics.RiderPose animatedPose = MotorcycleMountKinematics.evaluateAnimatedRiderPose(s, swingBell, settlePulse, seatIndex, side, slim, hasDriver, posture, targetPose);
        return new MountFrame(animatedPose, localLeftBlocks, localUpBlocks, localFwdBlocks, groundBlend, arcLiftBlocks, bodyYawDeg, bikeLeanLeftDeg, bikeSuspensionDipBlocks, 0.0f, fpPitchDeg, fpRollDeg, fpDipBlocks);
    }

    private static KawasakiZ900Kinematics.RiderPose evaluateAnimatedRiderPose(float s, float swingBell, float settlePulse, int seatIndex, int side, boolean slim, boolean hasDriver, KawasakiZ900Kinematics.Posture posture, KawasakiZ900Kinematics.RiderPose targetPose) {
        float targetBlend = MotorcycleMountKinematics.smootherStep(0.68f, 1.0f, s);
        if (targetBlend >= 0.99999f) {
            return targetPose;
        }
        float reachBlend = MotorcycleMountKinematics.smootherStep(0.06f, 0.45f, s);
        float targetWaistX = 0.5f * (targetPose.leftLegX() + targetPose.rightLegX());
        float targetWaistY = 0.5f * (targetPose.leftLegY() + targetPose.rightLegY());
        float targetWaistZ = 0.5f * (targetPose.leftLegZ() + targetPose.rightLegZ());
        float swingLean = (posture == KawasakiZ900Kinematics.Posture.SUPERSPORT ? 0.42f : 0.28f) + 0.06f * settlePulse;
        float activeBodyXRot = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, swingLean) + 0.12f * swingBell;
        float activeBodyYRot = (float)(-side) * 0.14f * swingBell;
        float activeBodyZRot = (float)(-side) * 0.11f * swingBell;
        float bodyXRot = MotorcycleMountKinematics.lerp(targetBlend, activeBodyXRot, targetPose.bodyXRot());
        float bodyYRot = MotorcycleMountKinematics.lerp(targetBlend, activeBodyYRot, targetPose.bodyYRot());
        float bodyZRot = MotorcycleMountKinematics.lerp(targetBlend, activeBodyZRot, targetPose.bodyZRot());
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float cosZ = (float)Math.cos(bodyZRot);
        float sinZ = (float)Math.sin(bodyZRot);
        float waistX = MotorcycleMountKinematics.lerp(targetBlend, 0.0f, targetWaistX);
        float waistY = MotorcycleMountKinematics.lerp(targetBlend, 12.0f + 0.35f * swingBell, targetWaistY);
        float waistZ = MotorcycleMountKinematics.lerp(targetBlend, 0.0f, targetWaistZ);
        float bodyX = waistX + 12.0f * sinZ;
        float bodyY = waistY - 12.0f * cosX * cosZ;
        float bodyZ = waistZ - 12.0f * sinX;
        float headX = bodyX;
        float headY = bodyY;
        float headZ = bodyZ;
        float headZRot = MotorcycleMountKinematics.lerp(targetBlend, -activeBodyZRot * 0.55f, targetPose.headZRot());
        float baseArmY = slim ? 2.5f : 2.0f;
        float shoulderTwistZ = 5.0f * (float)Math.sin(bodyYRot);
        float rightArmX = bodyX - 5.0f * cosZ - baseArmY * sinZ;
        float rightArmY = bodyY + baseArmY * cosX * cosZ - 5.0f * sinZ;
        float rightArmZ = bodyZ + baseArmY * sinX - shoulderTwistZ;
        float leftArmX = bodyX + 5.0f * cosZ - baseArmY * sinZ;
        float leftArmY = bodyY + baseArmY * cosX * cosZ + 5.0f * sinZ;
        float leftArmZ = bodyZ + baseArmY * sinX + shoulderTwistZ;
        float reachPitch = seatIndex == 0 ? -0.78f : (hasDriver ? -0.72f : -0.3f);
        float nearArmPitch = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, reachPitch);
        float farArmPitch = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, reachPitch * 0.9f);
        float nearElbow = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, -0.58f);
        float farElbow = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, -0.48f);
        float activeRightArmXRot = side < 0 ? nearArmPitch : farArmPitch;
        float activeLeftArmXRot = side > 0 ? nearArmPitch : farArmPitch;
        float activeRightElbow = side < 0 ? nearElbow : farElbow;
        float activeLeftElbow = side > 0 ? nearElbow : farElbow;
        float activeRightArmYRot = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, targetPose.rightArmYRot());
        float activeRightArmZRot = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, targetPose.rightArmZRot());
        float activeLeftArmYRot = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, targetPose.leftArmYRot());
        float activeLeftArmZRot = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, targetPose.leftArmZRot());
        float targetHipHalfSpan = 0.5f * (targetPose.leftLegX() - targetPose.rightLegX());
        float targetHipTiltY = 0.5f * (targetPose.leftLegY() - targetPose.rightLegY());
        float targetHipShiftZ = 0.5f * (targetPose.leftLegZ() - targetPose.rightLegZ());
        float hipHalfSpan = MotorcycleMountKinematics.lerp(targetBlend, 1.9f * cosZ, targetHipHalfSpan);
        float hipTiltY = MotorcycleMountKinematics.lerp(targetBlend, 1.9f * sinZ, targetHipTiltY);
        float hipShiftZ = MotorcycleMountKinematics.lerp(targetBlend, 0.0f, targetHipShiftZ);
        float rightLegX = waistX - hipHalfSpan;
        float rightLegY = waistY - hipTiltY;
        float rightLegZ = waistZ - hipShiftZ;
        float leftLegX = waistX + hipHalfSpan;
        float leftLegY = waistY + hipTiltY;
        float leftLegZ = waistZ + hipShiftZ;
        float supportHipPitch = MotorcycleMountKinematics.lerp(reachBlend, 0.0f, -0.22f) - 0.14f * swingBell;
        float supportKneeBend = 0.28f * swingBell + 0.14f * settlePulse;
        float supportRoll = (float)(-side) * (0.14f * swingBell);
        float swingLiftEnv = MotorcycleMountKinematics.smootherStep(0.06f, 0.26f, s);
        float swingPhase = MotorcycleMountKinematics.clamp((s - 0.12f) / 0.72f, 0.0f, 1.0f);
        float swingHipPitch = swingLiftEnv * (MotorcycleMountKinematics.lerp(swingPhase, 0.28f, targetPose.rightLegXRot()) + 0.22f * swingBell);
        float swingAbductSign = side > 0 ? 1.0f : -1.0f;
        float swingRoll = swingAbductSign * (0.06f * swingLiftEnv + 1.08f * swingBell);
        float swingYaw = swingAbductSign * 0.22f * swingBell;
        float swingKneeBend = 0.1f * swingLiftEnv + 1.18f * swingBell;
        float activeRightLegXRot = side > 0 ? swingHipPitch : supportHipPitch;
        float activeRightLegYRot = side > 0 ? swingYaw : 0.04f * swingLiftEnv;
        float activeRightLegZRot = side > 0 ? swingRoll : supportRoll;
        float activeRightKnee = side > 0 ? swingKneeBend : supportKneeBend;
        float activeLeftLegXRot = side < 0 ? swingHipPitch : supportHipPitch;
        float activeLeftLegYRot = side < 0 ? swingYaw : -0.04f * swingLiftEnv;
        float activeLeftLegZRot = side < 0 ? swingRoll : supportRoll;
        float activeLeftKnee = side < 0 ? swingKneeBend : supportKneeBend;
        return new KawasakiZ900Kinematics.RiderPose(bodyX, bodyY, bodyZ, bodyXRot, bodyYRot, bodyZRot, headX, headY, headZ, headZRot, rightArmX, rightArmY, rightArmZ, MotorcycleMountKinematics.lerp(targetBlend, activeRightArmXRot, targetPose.rightArmXRot()), MotorcycleMountKinematics.lerp(targetBlend, activeRightArmYRot, targetPose.rightArmYRot()), MotorcycleMountKinematics.lerp(targetBlend, activeRightArmZRot, targetPose.rightArmZRot()), MotorcycleMountKinematics.lerp(targetBlend, activeRightElbow, targetPose.rightElbowBend()), leftArmX, leftArmY, leftArmZ, MotorcycleMountKinematics.lerp(targetBlend, activeLeftArmXRot, targetPose.leftArmXRot()), MotorcycleMountKinematics.lerp(targetBlend, activeLeftArmYRot, targetPose.leftArmYRot()), MotorcycleMountKinematics.lerp(targetBlend, activeLeftArmZRot, targetPose.leftArmZRot()), MotorcycleMountKinematics.lerp(targetBlend, activeLeftElbow, targetPose.leftElbowBend()), rightLegX, rightLegY, rightLegZ, MotorcycleMountKinematics.lerp(targetBlend, activeRightLegXRot, targetPose.rightLegXRot()), MotorcycleMountKinematics.lerp(targetBlend, activeRightLegYRot, targetPose.rightLegYRot()), MotorcycleMountKinematics.lerp(targetBlend, activeRightLegZRot, targetPose.rightLegZRot()), MotorcycleMountKinematics.lerp(targetBlend, activeRightKnee, targetPose.rightKneeBend()), leftLegX, leftLegY, leftLegZ, MotorcycleMountKinematics.lerp(targetBlend, activeLeftLegXRot, targetPose.leftLegXRot()), MotorcycleMountKinematics.lerp(targetBlend, activeLeftLegYRot, targetPose.leftLegYRot()), MotorcycleMountKinematics.lerp(targetBlend, activeLeftLegZRot, targetPose.leftLegZRot()), MotorcycleMountKinematics.lerp(targetBlend, activeLeftKnee, targetPose.leftKneeBend()));
    }

    public record MountFrame(KawasakiZ900Kinematics.RiderPose riderPose, float localLeftBlocks, float localUpBlocks, float localFwdBlocks, float groundBlend, float arcLiftBlocks, float bodyYawDeg, float bikeLeanLeftDeg, float bikeSuspensionDipBlocks, float kickstandDeploy, float firstPersonCameraPitchDeg, float firstPersonCameraRollDeg, float firstPersonCameraDipBlocks) {
    }
}
