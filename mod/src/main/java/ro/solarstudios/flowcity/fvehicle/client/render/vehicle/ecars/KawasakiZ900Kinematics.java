package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

public final class KawasakiZ900Kinematics {
    public static final float STOP_SPEED_THRESHOLD = 0.35f;

    private KawasakiZ900Kinematics() {
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float lerp(float delta, float start, float end) {
        return start + (end - start) * delta;
    }

    public static float smoothStep(float t) {
        float c = KawasakiZ900Kinematics.clamp(t, 0.0f, 1.0f);
        return c * c * (3.0f - 2.0f * c);
    }

    public static float stepFootDownBlend(float currentBlend, float currentSpeed, boolean wheelieActive, float dtSeconds) {
        float target;
        float f = target = !wheelieActive && Math.abs(currentSpeed) < 0.35f ? 1.0f : 0.0f;
        if (dtSeconds <= 0.0f) {
            return KawasakiZ900Kinematics.clamp(currentBlend, 0.0f, 1.0f);
        }
        float clampedDt = Math.min(dtSeconds, 0.25f);
        float rate = target > currentBlend ? 6.5f : 9.5f;
        float alpha = 1.0f - (float)Math.exp(-rate * clampedDt);
        return KawasakiZ900Kinematics.clamp(KawasakiZ900Kinematics.lerp(alpha, currentBlend, target), 0.0f, 1.0f);
    }

    public static RiderPose evaluateDriverPose(boolean slim, float wheelAngleDeg, float speedNormal, float turnAngleNormal, float rawFootDownBlend) {
        return KawasakiZ900Kinematics.evaluateDriverPose(slim, wheelAngleDeg, speedNormal, turnAngleNormal, rawFootDownBlend, Posture.STREET);
    }

    public static RiderPose evaluateDriverPose(boolean slim, float wheelAngleDeg, float speedNormal, float turnAngleNormal, float rawFootDownBlend, Posture posture) {
        float stopHipShiftX;
        float footDown = KawasakiZ900Kinematics.smoothStep(rawFootDownBlend);
        float clampedSteer = KawasakiZ900Kinematics.clamp(wheelAngleDeg / 45.0f, -1.0f, 1.0f);
        float clampedSpeed = KawasakiZ900Kinematics.clamp(speedNormal, -1.0f, 1.0f);
        float cornerLean = KawasakiZ900Kinematics.clamp(turnAngleNormal * Math.abs(clampedSpeed), -1.0f, 1.0f);
        float bodyXRot = KawasakiZ900Kinematics.lerp(footDown, posture.movingLean + 0.05f * Math.abs(clampedSpeed), posture.stoppedLean);
        float bodyYRot = -clampedSteer * 0.08f;
        float bodyZRot = KawasakiZ900Kinematics.lerp(footDown, -cornerLean * 0.08f, -0.075f);
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float cosZ = (float)Math.cos(bodyZRot);
        float sinZ = (float)Math.sin(bodyZRot);
        float stopHipDropY = posture == Posture.SUPERSPORT ? 0.0f : 1.35f * footDown;
        float waistTargetX = stopHipShiftX = 0.55f * footDown;
        float waistTargetY = 12.0f + stopHipDropY;
        float waistTargetZ = 0.0f;
        float bodyX = waistTargetX + 12.0f * sinZ;
        float bodyY = waistTargetY - 12.0f * cosX * cosZ;
        float bodyZ = waistTargetZ - 12.0f * sinX;
        float headX = bodyX;
        float headY = bodyY;
        float headZ = bodyZ;
        float headZRot = -bodyZRot * 0.55f;
        float baseArmY = slim ? 2.5f : 2.0f;
        float shoulderTwistZ = 5.0f * (float)Math.sin(bodyYRot);
        float rightArmX = bodyX - 5.0f * cosZ - baseArmY * sinZ;
        float rightArmY = bodyY + baseArmY * cosX * cosZ - 5.0f * sinZ;
        float rightArmZ = bodyZ + baseArmY * sinX - shoulderTwistZ;
        float leftArmX = bodyX + 5.0f * cosZ - baseArmY * sinZ;
        float leftArmY = bodyY + baseArmY * cosX * cosZ + 5.0f * sinZ;
        float leftArmZ = bodyZ + baseArmY * sinX + shoulderTwistZ;
        float steerReachRad = clampedSteer * 0.16f;
        float baseArmPitch = KawasakiZ900Kinematics.lerp(footDown, posture.movingArm, posture.stoppedArm);
        float rightArmXRot = baseArmPitch - steerReachRad;
        float rightArmYRot = -0.11f - clampedSteer * 0.06f;
        float rightArmZRot = 0.15f;
        float rightElbowBend = KawasakiZ900Kinematics.clamp(-0.52f + clampedSteer * 0.18f, -0.95f, -0.18f);
        float leftArmXRot = baseArmPitch + steerReachRad;
        float leftArmYRot = 0.11f - clampedSteer * 0.06f;
        float leftArmZRot = -0.15f;
        float leftElbowBend = KawasakiZ900Kinematics.clamp(-0.52f - clampedSteer * 0.18f, -0.95f, -0.18f);
        float hipHalfSpanX = KawasakiZ900Kinematics.lerp(footDown, 1.9f * cosZ, 2.05f);
        float hipTiltY = KawasakiZ900Kinematics.lerp(footDown, 1.9f * sinZ, posture == Posture.SUPERSPORT ? 0.3f : 1.25f);
        float hipShiftZ = -0.18f * footDown;
        float rightLegX = waistTargetX - hipHalfSpanX;
        float rightLegY = waistTargetY - hipTiltY;
        float rightLegZ = waistTargetZ - hipShiftZ;
        float rightLegXRot = posture.hipPitch;
        float rightLegYRot = 0.22f;
        float rightLegZRot = 0.06f;
        float rightKneeBend = posture.kneeBend;
        float leftLegX = waistTargetX + hipHalfSpanX;
        float leftLegY = waistTargetY + hipTiltY;
        float leftLegZ = waistTargetZ + hipShiftZ;
        float leftLegXRot = KawasakiZ900Kinematics.lerp(footDown, posture.hipPitch, -0.06f);
        float leftLegYRot = KawasakiZ900Kinematics.lerp(footDown, -0.22f, -0.12f);
        float leftLegZRot = KawasakiZ900Kinematics.lerp(footDown, -0.06f, -0.2f);
        float leftKneeBend = KawasakiZ900Kinematics.lerp(footDown, posture.kneeBend, 0.08f);
        return new RiderPose(bodyX, bodyY, bodyZ, bodyXRot, bodyYRot, bodyZRot, headX, headY, headZ, headZRot, rightArmX, rightArmY, rightArmZ, rightArmXRot, rightArmYRot, rightArmZRot, rightElbowBend, leftArmX, leftArmY, leftArmZ, leftArmXRot, leftArmYRot, leftArmZRot, leftElbowBend, rightLegX, rightLegY, rightLegZ, rightLegXRot, rightLegYRot, rightLegZRot, rightKneeBend, leftLegX, leftLegY, leftLegZ, leftLegXRot, leftLegYRot, leftLegZRot, leftKneeBend);
    }

    public static RiderPose evaluatePassengerPose(boolean slim, boolean hasDriver, float speedNormal, float turnAngleNormal) {
        return KawasakiZ900Kinematics.evaluatePassengerPose(slim, hasDriver, speedNormal, turnAngleNormal, Posture.STREET);
    }

    public static RiderPose evaluatePassengerPose(boolean slim, boolean hasDriver, float speedNormal, float turnAngleNormal, Posture posture) {
        float leftElbowBend;
        float leftArmZRot;
        float leftArmYRot;
        float leftArmXRot;
        float rightElbowBend;
        float rightArmZRot;
        float rightArmYRot;
        float rightArmXRot;
        float clampedSpeed = KawasakiZ900Kinematics.clamp(speedNormal, -1.0f, 1.0f);
        float cornerLean = KawasakiZ900Kinematics.clamp(turnAngleNormal * Math.abs(clampedSpeed), -1.0f, 1.0f);
        float forwardLean = posture == Posture.SUPERSPORT ? 0.79f : 0.22f;
        float bodyXRot = hasDriver ? forwardLean + 0.03f * Math.abs(clampedSpeed) : 0.1f;
        float bodyYRot = 0.0f;
        float bodyZRot = -cornerLean * 0.06f;
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float cosZ = (float)Math.cos(bodyZRot);
        float sinZ = (float)Math.sin(bodyZRot);
        float bodyX = 12.0f * sinZ;
        float bodyY = 12.0f - 12.0f * cosX * cosZ;
        float bodyZ = -12.0f * sinX;
        float headX = bodyX;
        float headY = bodyY;
        float headZ = bodyZ;
        float headZRot = -bodyZRot * 0.5f;
        float baseArmY = slim ? 2.5f : 2.0f;
        float rightArmX = bodyX - 5.0f * cosZ - baseArmY * sinZ;
        float rightArmY = bodyY + baseArmY * cosX * cosZ - 5.0f * sinZ;
        float rightArmZ = bodyZ + baseArmY * sinX;
        float leftArmX = bodyX + 5.0f * cosZ - baseArmY * sinZ;
        float leftArmY = bodyY + baseArmY * cosX * cosZ + 5.0f * sinZ;
        float leftArmZ = bodyZ + baseArmY * sinX;
        if (hasDriver) {
            rightArmXRot = -0.8f;
            rightArmYRot = 0.24f;
            rightArmZRot = -0.06f;
            rightElbowBend = -0.6f;
            leftArmXRot = -0.8f;
            leftArmYRot = -0.24f;
            leftArmZRot = 0.06f;
            leftElbowBend = -0.6f;
        } else {
            rightArmXRot = 0.16f;
            rightArmYRot = -0.08f;
            rightArmZRot = 0.14f;
            rightElbowBend = -0.3f;
            leftArmXRot = 0.16f;
            leftArmYRot = 0.08f;
            leftArmZRot = -0.14f;
            leftElbowBend = -0.3f;
        }
        float rightLegX = -1.9f * cosZ;
        float rightLegY = 12.0f - 1.9f * sinZ;
        float rightLegZ = 0.0f;
        float rightLegXRot = -0.76f;
        float rightLegYRot = 0.25f;
        float rightLegZRot = 0.05f;
        float rightKneeBend = 1.26f;
        float leftLegX = 1.9f * cosZ;
        float leftLegY = 12.0f + 1.9f * sinZ;
        float leftLegZ = 0.0f;
        float leftLegXRot = -0.76f;
        float leftLegYRot = -0.25f;
        float leftLegZRot = -0.05f;
        float leftKneeBend = 1.26f;
        return new RiderPose(bodyX, bodyY, bodyZ, bodyXRot, bodyYRot, bodyZRot, headX, headY, headZ, headZRot, rightArmX, rightArmY, rightArmZ, rightArmXRot, rightArmYRot, rightArmZRot, rightElbowBend, leftArmX, leftArmY, leftArmZ, leftArmXRot, leftArmYRot, leftArmZRot, leftElbowBend, rightLegX, rightLegY, rightLegZ, rightLegXRot, rightLegYRot, rightLegZRot, rightKneeBend, leftLegX, leftLegY, leftLegZ, leftLegXRot, leftLegYRot, leftLegZRot, leftKneeBend);
    }

    public static enum Posture {
        STREET(0.38f, 0.24f, -0.88f, -0.8f, -0.82f, 1.3f),
        SUPERSPORT(0.95f, 0.89f, -0.65f, -0.56f, -0.68f, 0.88f);

        final float movingLean;
        final float stoppedLean;
        final float movingArm;
        final float stoppedArm;
        final float hipPitch;
        final float kneeBend;

        private Posture(float movingLean, float stoppedLean, float movingArm, float stoppedArm, float hipPitch, float kneeBend) {
            this.movingLean = movingLean;
            this.stoppedLean = stoppedLean;
            this.movingArm = movingArm;
            this.stoppedArm = stoppedArm;
            this.hipPitch = hipPitch;
            this.kneeBend = kneeBend;
        }
    }

    public record RiderPose(float bodyX, float bodyY, float bodyZ, float bodyXRot, float bodyYRot, float bodyZRot, float headX, float headY, float headZ, float headZRot, float rightArmX, float rightArmY, float rightArmZ, float rightArmXRot, float rightArmYRot, float rightArmZRot, float rightElbowBend, float leftArmX, float leftArmY, float leftArmZ, float leftArmXRot, float leftArmYRot, float leftArmZRot, float leftElbowBend, float rightLegX, float rightLegY, float rightLegZ, float rightLegXRot, float rightLegYRot, float rightLegZRot, float rightKneeBend, float leftLegX, float leftLegY, float leftLegZ, float leftLegXRot, float leftLegYRot, float leftLegZRot, float leftKneeBend) {
    }
}
