package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

public final class Dacia1310V2Kinematics {
    private Dacia1310V2Kinematics() {
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static RiderPose evaluateDriverPose(boolean slim, float wheelAngleDeg, float speedNormal, float turnAngleNormal) {
        float clampedSteer = Dacia1310V2Kinematics.clamp(wheelAngleDeg / 45.0f, -1.0f, 1.0f);
        float clampedSpeed = Dacia1310V2Kinematics.clamp(speedNormal, -1.0f, 1.2f);
        float gForceLean = Dacia1310V2Kinematics.clamp(turnAngleNormal * Math.abs(clampedSpeed), -1.0f, 1.0f);
        float bodyXRot = -0.14f;
        float bodyYRot = -clampedSteer * 0.05f;
        float bodyZRot = gForceLean * 0.055f;
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float cosZ = (float)Math.cos(bodyZRot);
        float sinZ = (float)Math.sin(bodyZRot);
        float waistTargetX = 0.0f;
        float waistTargetY = 11.6f;
        float waistTargetZ = 0.0f;
        float bodyX = waistTargetX + 12.0f * sinZ;
        float bodyY = waistTargetY - 12.0f * cosX * cosZ;
        float bodyZ = waistTargetZ - 12.0f * sinX;
        float headX = bodyX;
        float headY = bodyY;
        float headZ = bodyZ;
        float headZRot = -bodyZRot * 0.5f;
        float baseArmY = slim ? 2.5f : 2.0f;
        float shoulderTwistZ = 5.0f * (float)Math.sin(bodyYRot);
        float rightArmX = bodyX - 5.0f * cosZ - baseArmY * sinZ;
        float rightArmY = bodyY + baseArmY * cosX * cosZ - 5.0f * sinZ;
        float rightArmZ = bodyZ + baseArmY * sinX - shoulderTwistZ;
        float leftArmX = bodyX + 5.0f * cosZ - baseArmY * sinZ;
        float leftArmY = bodyY + baseArmY * cosX * cosZ + 5.0f * sinZ;
        float leftArmZ = bodyZ + baseArmY * sinX + shoulderTwistZ;
        float steerLift = clampedSteer * 0.22f;
        float baseArmPitch = -1.16f;
        float rightArmXRot = baseArmPitch - steerLift;
        float rightArmYRot = -0.14f - clampedSteer * 0.08f;
        float rightArmZRot = 0.07f;
        float rightElbowBend = Dacia1310V2Kinematics.clamp(-0.52f + clampedSteer * 0.14f, -0.82f, -0.18f);
        float leftArmXRot = baseArmPitch + steerLift;
        float leftArmYRot = 0.14f - clampedSteer * 0.08f;
        float leftArmZRot = -0.07f;
        float leftElbowBend = Dacia1310V2Kinematics.clamp(-0.52f - clampedSteer * 0.14f, -0.82f, -0.18f);
        float hipHalfSpanX = 1.9f * cosZ;
        float hipTiltY = 1.9f * sinZ;
        float rightLegX = waistTargetX - hipHalfSpanX;
        float rightLegY = waistTargetY - hipTiltY;
        float rightLegZ = waistTargetZ;
        float rightLegXRot = -1.28f;
        float rightLegYRot = 0.11f;
        float rightLegZRot = 0.03f;
        float rightKneeBend = 0.62f;
        float leftLegX = waistTargetX + hipHalfSpanX;
        float leftLegY = waistTargetY + hipTiltY;
        float leftLegZ = waistTargetZ;
        float leftLegXRot = -1.28f;
        float leftLegYRot = -0.11f;
        float leftLegZRot = -0.03f;
        float leftKneeBend = 0.66f;
        return new RiderPose(bodyX, bodyY, bodyZ, bodyXRot, bodyYRot, bodyZRot, headX, headY, headZ, headZRot, rightArmX, rightArmY, rightArmZ, rightArmXRot, rightArmYRot, rightArmZRot, rightElbowBend, leftArmX, leftArmY, leftArmZ, leftArmXRot, leftArmYRot, leftArmZRot, leftElbowBend, rightLegX, rightLegY, rightLegZ, rightLegXRot, rightLegYRot, rightLegZRot, rightKneeBend, leftLegX, leftLegY, leftLegZ, leftLegXRot, leftLegYRot, leftLegZRot, leftKneeBend);
    }

    public static RiderPose evaluatePassengerPose(boolean slim, int seatIndex, float speedNormal, float turnAngleNormal) {
        float clampedSpeed = Dacia1310V2Kinematics.clamp(speedNormal, -1.0f, 1.2f);
        float gForceLean = Dacia1310V2Kinematics.clamp(turnAngleNormal * Math.abs(clampedSpeed), -1.0f, 1.0f);
        boolean isRear = seatIndex >= 2;
        boolean isLeftSide = seatIndex == 2;
        float bodyXRot = isRear ? -0.15f : -0.13f;
        float bodyYRot = 0.0f;
        float bodyZRot = gForceLean * 0.065f;
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float cosZ = (float)Math.cos(bodyZRot);
        float sinZ = (float)Math.sin(bodyZRot);
        float waistTargetX = 0.0f;
        float waistTargetY = 11.6f;
        float waistTargetZ = 0.0f;
        float bodyX = waistTargetX + 12.0f * sinZ;
        float bodyY = waistTargetY - 12.0f * cosX * cosZ;
        float bodyZ = waistTargetZ - 12.0f * sinX;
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
        float rightArmXRot = isLeftSide ? -0.52f : -0.44f;
        float rightArmYRot = isLeftSide ? 0.18f : -0.06f;
        float rightArmZRot = isLeftSide ? 0.04f : 0.12f;
        float rightElbowBend = isLeftSide ? -0.52f : -0.62f;
        float leftArmXRot = isLeftSide ? -0.44f : -0.52f;
        float leftArmYRot = isLeftSide ? 0.06f : -0.18f;
        float leftArmZRot = isLeftSide ? -0.12f : -0.04f;
        float leftElbowBend = isLeftSide ? -0.62f : -0.52f;
        float hipHalfSpanX = 1.9f * cosZ;
        float hipTiltY = 1.9f * sinZ;
        float legPitch = isRear ? -1.32f : -1.26f;
        float kneeBend = isRear ? 1.02f : 0.82f;
        float rightLegX = waistTargetX - hipHalfSpanX;
        float rightLegY = waistTargetY - hipTiltY;
        float rightLegZ = waistTargetZ;
        float rightLegXRot = legPitch;
        float rightLegYRot = 0.1f;
        float rightLegZRot = 0.02f;
        float leftLegX = waistTargetX + hipHalfSpanX;
        float leftLegY = waistTargetY + hipTiltY;
        float leftLegZ = waistTargetZ;
        float leftLegXRot = legPitch;
        float leftLegYRot = -0.1f;
        float leftLegZRot = -0.02f;
        return new RiderPose(bodyX, bodyY, bodyZ, bodyXRot, bodyYRot, bodyZRot, headX, headY, headZ, headZRot, rightArmX, rightArmY, rightArmZ, rightArmXRot, rightArmYRot, rightArmZRot, rightElbowBend, leftArmX, leftArmY, leftArmZ, leftArmXRot, leftArmYRot, leftArmZRot, leftElbowBend, rightLegX, rightLegY, rightLegZ, rightLegXRot, rightLegYRot, rightLegZRot, kneeBend, leftLegX, leftLegY, leftLegZ, leftLegXRot, leftLegYRot, leftLegZRot, kneeBend);
    }

    public record RiderPose(float bodyX, float bodyY, float bodyZ, float bodyXRot, float bodyYRot, float bodyZRot, float headX, float headY, float headZ, float headZRot, float rightArmX, float rightArmY, float rightArmZ, float rightArmXRot, float rightArmYRot, float rightArmZRot, float rightElbowBend, float leftArmX, float leftArmY, float leftArmZ, float leftArmXRot, float leftArmYRot, float leftArmZRot, float leftElbowBend, float rightLegX, float rightLegY, float rightLegZ, float rightLegXRot, float rightLegYRot, float rightLegZRot, float rightKneeBend, float leftLegX, float leftLegY, float leftLegZ, float leftLegXRot, float leftLegYRot, float leftLegZRot, float leftKneeBend) {
    }
}
