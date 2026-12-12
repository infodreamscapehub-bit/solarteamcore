package ro.solarstudios.flowcity.fvehicle.client.animation;

public final class VehicleWeaponKinematics {
    private static final float PI = (float)Math.PI;

    private VehicleWeaponKinematics() {
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float lerp(float delta, float start, float end) {
        return start + (end - start) * delta;
    }

    public static float smoothStep(float t) {
        float c = VehicleWeaponKinematics.clamp(t, 0.0f, 1.0f);
        return c * c * (3.0f - 2.0f * c);
    }

    public static float bellPulse(float center, float halfWidth, float u) {
        if (halfWidth <= 1.0E-5f) {
            return 0.0f;
        }
        float dist = Math.abs(u - center) / halfWidth;
        if (dist >= 1.0f) {
            return 0.0f;
        }
        float s = 0.5f + 0.5f * (float)Math.cos(dist * (float)Math.PI);
        return s * s;
    }

    public static float computeSeatSideSign(double seatX, float seatYawOffsetDeg) {
        double yawRad = Math.toRadians(seatYawOffsetDeg);
        double cos = Math.cos(yawRad);
        double sideMetric = seatX * cos;
        if (Math.abs(sideMetric) <= 1.0) {
            return 0.0f;
        }
        return sideMetric < 0.0 ? -1.0f : 1.0f;
    }

    public static float[] rotateLocalVector(float vx, float vy, float vz, float rx, float ry, float rz) {
        float cosX = (float)Math.cos(rx);
        float sinX = (float)Math.sin(rx);
        float cosY = (float)Math.cos(ry);
        float sinY = (float)Math.sin(ry);
        float cosZ = (float)Math.cos(rz);
        float sinZ = (float)Math.sin(rz);
        float x1 = vx;
        float y1 = vy * cosX - vz * sinX;
        float z1 = vy * sinX + vz * cosX;
        float x2 = x1 * cosY + z1 * sinY;
        float y2 = y1;
        float z2 = -x1 * sinY + z1 * cosY;
        float x3 = x2 * cosZ - y2 * sinZ;
        float y3 = x2 * sinZ + y2 * cosZ;
        float z3 = z2;
        return new float[]{x3, y3, z3};
    }

    public static WeaponPose evaluatePose(PoseInput input) {
        float oppArmZRot;
        float oppArmYRot;
        float oppArmXRot;
        float oppElbow;
        float magInsertPulse;
        float targetBodyYRot;
        BaseTorsoPose base = input.baseTorso() != null ? input.baseTorso() : BaseTorsoPose.ZERO;
        WeaponCategory weaponCat = input.weaponCategory() != null ? input.weaponCategory() : WeaponCategory.ONE_HANDED_SHORT;
        VehicleCategory vehicleCat = input.vehicleCategory() != null ? input.vehicleCategory() : VehicleCategory.CLOSED_CABIN;
        float yaw = VehicleWeaponKinematics.clamp(input.relativeYawRad(), -2.1f, 2.1f);
        float pitch = VehicleWeaponKinematics.clamp(input.headPitchRad(), -1.22f, 1.05f);
        float recoil = VehicleWeaponKinematics.clamp(input.recoilImpulse(), 0.0f, 1.5f);
        float reload = VehicleWeaponKinematics.clamp(input.reloadProgress(), 0.0f, 1.0f);
        float bolt = VehicleWeaponKinematics.clamp(input.boltProgress(), 0.0f, 1.0f);
        float aim = VehicleWeaponKinematics.clamp(input.aimBlend(), 0.0f, 1.0f);
        float clampedSteer = VehicleWeaponKinematics.clamp(input.steeringWheelAngleDeg() / 45.0f, -1.0f, 1.0f);
        boolean weaponOnRight = input.rightMainHand() ^ input.weaponInOffhand();
        float weaponSide = weaponOnRight ? 1.0f : -1.0f;
        float oppSide = -weaponSide;
        boolean twoHanded = !input.isDriver() || weaponCat == WeaponCategory.TWO_HANDED_LONG;
        boolean longWeapon = weaponCat == WeaponCategory.TWO_HANDED_LONG;
        float[] baseWaistOffset = VehicleWeaponKinematics.rotateLocalVector(0.0f, 12.0f, 0.0f, base.bodyXRot(), base.bodyYRot(), base.bodyZRot());
        float baseWaistX = base.bodyX() + baseWaistOffset[0];
        float baseWaistY = base.bodyY() + baseWaistOffset[1];
        float baseWaistZ = base.bodyZ() + baseWaistOffset[2];
        float sideWindowDir = 0.0f;
        if (vehicleCat == VehicleCategory.CLOSED_CABIN && Math.abs(input.seatLocalSideX()) > 1.0f) {
            sideWindowDir = input.seatLocalSideX() < 0.0f ? -1.0f : 1.0f;
        }
        float outwardLook = 0.0f;
        if (sideWindowDir != 0.0f) {
            float signedYawTowardWindow = yaw * sideWindowDir;
            outwardLook = VehicleWeaponKinematics.smoothStep(VehicleWeaponKinematics.clamp((signedYawTowardWindow - 0.26f) / 1.15f, 0.0f, 1.0f));
        }
        float maxLeanZ = input.isDriver() ? 0.14f : 0.24f;
        float leanZRot = -sideWindowDir * maxLeanZ * outwardLook;
        float bodyZRot = VehicleWeaponKinematics.lerp(0.65f, base.bodyZRot(), 0.0f) + leanZRot;
        float waistShiftX = !input.isDriver() ? -sideWindowDir * 0.55f * outwardLook : 0.0f;
        float forwardStanceWeight = 1.0f - VehicleWeaponKinematics.clamp(Math.abs(yaw) / 1.35f, 0.0f, 0.6f);
        float rifleShoulderTwist = twoHanded ? weaponSide * (longWeapon ? 0.14f : 0.08f) * forwardStanceWeight : 0.0f;
        float bodyYRot = targetBodyYRot = VehicleWeaponKinematics.clamp(yaw * (twoHanded ? 0.44f : 0.34f) + rifleShoulderTwist, -0.74f, 0.74f);
        float basePitchActive = vehicleCat == VehicleCategory.MOTORCYCLE_OR_OPEN ? VehicleWeaponKinematics.clamp(base.bodyXRot(), -0.18f, 0.36f) : VehicleWeaponKinematics.lerp(0.55f, base.bodyXRot(), -0.04f);
        float reloadBodyNod = reload > 0.0f ? 0.05f * (float)Math.sin(reload * (float)Math.PI) : 0.0f;
        float recoilBodyKick = -recoil * (longWeapon ? 0.085f : 0.055f);
        float bodyXRot = VehicleWeaponKinematics.clamp(basePitchActive + pitch * 0.14f + recoilBodyKick + reloadBodyNod, -0.35f, 0.48f);
        float[] waistOffset = VehicleWeaponKinematics.rotateLocalVector(0.0f, 12.0f, 0.0f, bodyXRot, bodyYRot, bodyZRot);
        float waistX = baseWaistX + waistShiftX;
        float waistY = baseWaistY;
        float waistZ = baseWaistZ;
        float bodyX = waistX - waistOffset[0];
        float bodyY = waistY - waistOffset[1];
        float bodyZ = waistZ - waistOffset[2];
        float headX = bodyX;
        float headY = bodyY;
        float headZ = bodyZ;
        float reloadHeadNod = reload > 0.0f ? 0.12f * (float)Math.sin(reload * (float)Math.PI) : 0.0f;
        float headXRot = VehicleWeaponKinematics.clamp(pitch - bodyXRot * 0.32f + reloadHeadNod - recoil * 0.03f, -1.25f, 1.05f);
        float headYRot = VehicleWeaponKinematics.clamp(yaw - bodyYRot, -1.55f, 1.55f);
        float cheekWeldRoll = twoHanded && longWeapon ? weaponSide * (0.045f + 0.035f * aim) : 0.0f;
        float headZRot = -bodyZRot * 0.55f + cheekWeldRoll;
        float baseArmY = input.slim() ? 2.5f : 2.0f;
        float[] rightShoulder = VehicleWeaponKinematics.rotateLocalVector(-5.0f, baseArmY, 0.0f, bodyXRot, bodyYRot, bodyZRot);
        float[] leftShoulder = VehicleWeaponKinematics.rotateLocalVector(5.0f, baseArmY, 0.0f, bodyXRot, bodyYRot, bodyZRot);
        float rightArmX = bodyX + rightShoulder[0];
        float rightArmY = bodyY + rightShoulder[1];
        float rightArmZ = bodyZ + rightShoulder[2];
        float leftArmX = bodyX + leftShoulder[0];
        float leftArmY = bodyY + leftShoulder[1];
        float leftArmZ = bodyZ + leftShoulder[2];
        float aimYawLocal = VehicleWeaponKinematics.clamp(yaw - bodyYRot, -1.35f, 1.35f);
        float recoilUpKick = recoil * (longWeapon ? 0.17f : 0.21f);
        float recoilElbowFlex = -recoil * (longWeapon ? 0.15f : 0.18f);
        float weaponElbowBase = twoHanded ? VehicleWeaponKinematics.lerp(aim, longWeapon ? -0.54f : -0.44f, longWeapon ? -0.62f : -0.5f) : VehicleWeaponKinematics.lerp(aim, -0.36f, -0.28f);
        float weaponElbow = VehicleWeaponKinematics.clamp(weaponElbowBase + recoilElbowFlex, -1.15f, -0.1f);
        float desiredForearmPitch = -1.5f + pitch - bodyXRot * 0.22f - recoilUpKick;
        float weaponArmXRot = desiredForearmPitch - weaponElbow;
        float weaponInwardYaw = twoHanded ? -weaponSide * (longWeapon ? 0.24f : 0.3f) : -weaponSide * 0.05f;
        float weaponArmYRot = aimYawLocal + weaponInwardYaw - weaponSide * 0.03f * recoil;
        float weaponArmZRot = weaponSide * (twoHanded ? 0.08f : 0.04f) - bodyZRot * 0.25f;
        if (bolt > 0.0f) {
            float bEnv = (float)Math.sin(bolt * (float)Math.PI);
            weaponElbow = VehicleWeaponKinematics.clamp(weaponElbow - 0.36f * bEnv, -1.3f, -0.1f);
            weaponArmXRot += 0.34f * bEnv;
            weaponArmYRot += weaponSide * 0.16f * bEnv;
        }
        float reloadGunEnv = reload > 0.0f ? VehicleWeaponKinematics.smoothStep(VehicleWeaponKinematics.clamp(reload / 0.2f, 0.0f, 1.0f)) * (1.0f - VehicleWeaponKinematics.smoothStep(VehicleWeaponKinematics.clamp((reload - 0.78f) / 0.22f, 0.0f, 1.0f))) : 0.0f;
        float reloadMagDip = reload > 0.0f ? (float)Math.sin(VehicleWeaponKinematics.clamp((reload - 0.08f) / 0.84f, 0.0f, 1.0f) * (float)Math.PI) : 0.0f;
        float f = magInsertPulse = reload > 0.0f ? VehicleWeaponKinematics.bellPulse(0.66f, 0.14f, reload) : 0.0f;
        if (reloadGunEnv > 0.0f) {
            weaponArmXRot += 0.22f * reloadGunEnv;
            weaponArmYRot += -weaponSide * 0.22f * reloadGunEnv;
            weaponArmZRot += -weaponSide * 0.26f * reloadGunEnv;
            weaponElbow = VehicleWeaponKinematics.clamp(weaponElbow - 0.16f * reloadGunEnv, -1.25f, -0.1f);
        }
        if (twoHanded) {
            float supportYawOffset = longWeapon ? weaponSide * 0.74f : weaponSide * 0.56f;
            float supportElbowBase = longWeapon ? VehicleWeaponKinematics.lerp(aim, -0.6f, -0.68f) : VehicleWeaponKinematics.lerp(aim, -0.48f, -0.54f);
            oppElbow = VehicleWeaponKinematics.clamp(supportElbowBase - recoil * 0.11f, -1.15f, -0.12f);
            float supportForearmPitch = -1.46f + pitch - bodyXRot * 0.22f - recoilUpKick * 0.85f;
            oppArmXRot = supportForearmPitch - oppElbow;
            oppArmYRot = aimYawLocal + supportYawOffset;
            oppArmZRot = oppSide * 0.06f - bodyZRot * 0.25f;
        } else {
            boolean handlebar = vehicleCat == VehicleCategory.MOTORCYCLE_OR_OPEN;
            float baseSteerPitch = handlebar ? -0.86f : -1.16f;
            float steerLift = clampedSteer * (handlebar ? 0.16f : 0.22f);
            float steerArmDir = weaponOnRight ? 1.0f : -1.0f;
            oppElbow = VehicleWeaponKinematics.clamp(-0.52f + steerArmDir * clampedSteer * 0.14f, -0.88f, -0.18f);
            oppArmXRot = baseSteerPitch + steerArmDir * steerLift - bodyXRot * 0.45f;
            oppArmYRot = oppSide * (handlebar ? -0.11f : -0.14f) - clampedSteer * 0.07f - bodyYRot * 0.55f;
            oppArmZRot = oppSide * (handlebar ? -0.14f : -0.07f) - bodyZRot * 0.35f;
        }
        if (reloadMagDip > 0.0f) {
            float reachX = -0.64f - 0.34f * magInsertPulse;
            float reachY = weaponSide * (0.34f + 0.16f * magInsertPulse);
            float reachZ = oppSide * 0.12f;
            float reachElbow = -0.96f + 0.26f * magInsertPulse;
            oppArmXRot = VehicleWeaponKinematics.lerp(reloadMagDip, oppArmXRot, reachX);
            oppArmYRot = VehicleWeaponKinematics.lerp(reloadMagDip, oppArmYRot, reachY);
            oppArmZRot = VehicleWeaponKinematics.lerp(reloadMagDip, oppArmZRot, reachZ);
            oppElbow = VehicleWeaponKinematics.lerp(reloadMagDip, oppElbow, reachElbow);
        }
        float rightArmXRot = weaponOnRight ? weaponArmXRot : oppArmXRot;
        float rightArmYRot = weaponOnRight ? weaponArmYRot : oppArmYRot;
        float rightArmZRot = weaponOnRight ? weaponArmZRot : oppArmZRot;
        float rightElbowBend = weaponOnRight ? weaponElbow : oppElbow;
        float leftArmXRot = weaponOnRight ? oppArmXRot : weaponArmXRot;
        float leftArmYRot = weaponOnRight ? oppArmYRot : weaponArmYRot;
        float leftArmZRot = weaponOnRight ? oppArmZRot : weaponArmZRot;
        float leftElbowBend = weaponOnRight ? oppElbow : weaponElbow;
        return new WeaponPose(twoHanded, bodyX, bodyY, bodyZ, bodyXRot, bodyYRot, bodyZRot, headX, headY, headZ, headXRot, headYRot, headZRot, rightArmX, rightArmY, rightArmZ, rightArmXRot, rightArmYRot, rightArmZRot, rightElbowBend, leftArmX, leftArmY, leftArmZ, leftArmXRot, leftArmYRot, leftArmZRot, leftElbowBend);
    }

    public record PoseInput(boolean slim, boolean isDriver, WeaponCategory weaponCategory, VehicleCategory vehicleCategory, boolean rightMainHand, boolean weaponInOffhand, float seatLocalSideX, float relativeYawRad, float headPitchRad, float steeringWheelAngleDeg, float recoilImpulse, float reloadProgress, float boltProgress, float aimBlend, BaseTorsoPose baseTorso) {
    }

    public record BaseTorsoPose(float bodyX, float bodyY, float bodyZ, float bodyXRot, float bodyYRot, float bodyZRot) {
        public static final BaseTorsoPose ZERO = new BaseTorsoPose(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
    }

    public static enum WeaponCategory {
        ONE_HANDED_SHORT,
        TWO_HANDED_LONG;

    }

    public static enum VehicleCategory {
        CLOSED_CABIN,
        MOTORCYCLE_OR_OPEN,
        WATER_OR_AIR;

    }

    public record WeaponPose(boolean twoHandedGrip, float bodyX, float bodyY, float bodyZ, float bodyXRot, float bodyYRot, float bodyZRot, float headX, float headY, float headZ, float headXRot, float headYRot, float headZRot, float rightArmX, float rightArmY, float rightArmZ, float rightArmXRot, float rightArmYRot, float rightArmZRot, float rightElbowBend, float leftArmX, float leftArmY, float leftArmZ, float leftArmXRot, float leftArmYRot, float leftArmZRot, float leftElbowBend) {
    }
}
