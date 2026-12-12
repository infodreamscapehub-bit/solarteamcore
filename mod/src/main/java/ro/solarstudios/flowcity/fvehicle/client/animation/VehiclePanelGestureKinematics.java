package ro.solarstudios.flowcity.fvehicle.client.animation;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehiclePanelGestureType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public final class VehiclePanelGestureKinematics {
    private VehiclePanelGestureKinematics() {
    }

    public static float smootherStep(float edge0, float edge1, float x) {
        float span = edge1 - edge0;
        if (!(Math.abs(span) < 1.0E-5f)) {
            float t = Mth.clamp((float)((x - edge0) / span), (float)0.0f, (float)1.0f);
            return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
        }
        return x >= edge1 ? 1.0f : 0.0f;
    }

    public static float bellPulse(float center, float halfWidth, float x) {
        if (halfWidth <= 1.0E-5f) {
            return 0.0f;
        }
        float dist = Math.abs(x - center) / halfWidth;
        if (dist >= 1.0f) {
            return 0.0f;
        }
        float c = 1.0f - dist;
        return c * c * (3.0f - 2.0f * c);
    }

    public static ThirdPersonPoseSample computeThirdPersonPose(VehiclePanelGestureType type, boolean opening, boolean exitPush, boolean seatedInside, boolean rightPrimary, boolean useTwoHands, float rawU, float sideDot, float heightDelta) {
        float push = 0.0f;
        float pull = 0.0f;
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float enter = VehiclePanelGestureKinematics.smootherStep(0.0f, 0.22f, u);
        float release = VehiclePanelGestureKinematics.smootherStep(0.7f, 1.0f, u);
        float primaryWeight = enter * (1.0f - release);
        float dirSign = rightPrimary ? 1.0f : -1.0f;
        float aimYaw = Mth.clamp((float)(sideDot * 0.42f), (float)-0.45f, (float)0.45f);
        float heightPitch = Mth.clamp((float)(-heightDelta * 0.55f), (float)-0.42f, (float)0.38f);
        float pXRot = 0.0f;
        float pYRot = 0.0f;
        float pZRot = 0.0f;
        float pElbow = 0.0f;
        float sXRot = -0.3f;
        float sYRot = 0.0f;
        float sZRot = 0.0f;
        float sElbow = -0.25f;
        float supportWeight = 0.0f;
        float torsoWeight = primaryWeight * (seatedInside ? 0.35f : 0.55f);
        float torsoPitchAdd = 0.0f;
        float torsoYawAdd = -aimYaw * 0.55f * primaryWeight;
        if (exitPush) {
            push = VehiclePanelGestureKinematics.smootherStep(0.08f, 0.52f, u);
            pXRot = -1.05f - 0.15f * VehiclePanelGestureKinematics.bellPulse(0.32f, 0.22f, u);
            pYRot = -dirSign * (0.24f + 0.32f * push);
            pZRot = dirSign * Mth.lerp((float)push, (float)0.16f, (float)0.62f);
            pElbow = Mth.lerp((float)push, (float)-0.92f, (float)-0.22f);
            torsoYawAdd = dirSign * 0.14f * primaryWeight;
        } else if (seatedInside) {
            if (type == VehiclePanelGestureType.HOOD) {
                pull = VehiclePanelGestureKinematics.bellPulse(0.48f, 0.24f, u);
                pXRot = -0.78f - 0.18f * pull + heightPitch * 0.35f;
                pYRot = -dirSign * 0.16f + aimYaw * 0.3f;
                pZRot = dirSign * (0.14f + 0.08f * pull);
                pElbow = -0.58f - 0.32f * pull;
                torsoPitchAdd = 0.14f * pull;
                torsoYawAdd = dirSign * 0.12f * pull;
            } else if (opening) {
                float pushOut = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.68f, u);
                pXRot = Mth.lerp((float)pushOut, (float)-0.95f, (float)-1.16f) + heightPitch * 0.35f;
                pYRot = dirSign * Mth.lerp((float)pushOut, (float)-0.18f, (float)0.26f) + aimYaw * 0.25f;
                pZRot = dirSign * Mth.lerp((float)pushOut, (float)0.18f, (float)0.64f);
                pElbow = Mth.lerp((float)pushOut, (float)-0.78f, (float)-0.24f);
                torsoYawAdd = dirSign * (0.16f * pushOut) * primaryWeight;
            } else {
                float reachOut = VehiclePanelGestureKinematics.smootherStep(0.05f, 0.3f, u);
                float pullShut = VehiclePanelGestureKinematics.smootherStep(0.3f, 0.72f, u);
                pXRot = Mth.lerp((float)pullShut, (float)(-1.18f * reachOut - 0.3f), (float)-0.88f) + heightPitch * 0.35f;
                pYRot = dirSign * Mth.lerp((float)pullShut, (float)(0.32f * reachOut), (float)-0.34f) + aimYaw * 0.25f;
                pZRot = dirSign * Mth.lerp((float)pullShut, (float)(0.66f * reachOut), (float)0.12f);
                pElbow = Mth.lerp((float)pullShut, (float)-0.25f, (float)-0.86f);
                torsoYawAdd = dirSign * Mth.lerp((float)pullShut, (float)0.18f, (float)-0.12f) * primaryWeight;
            }
        } else {
            switch (type) {
                case DOOR_SWING: {
                    if (opening) {
                        pull = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.7f, u);
                        pXRot = Mth.lerp((float)pull, (float)-1.12f, (float)-0.76f) + heightPitch;
                        pYRot = -dirSign * Mth.lerp((float)pull, (float)0.12f, (float)0.3f) + aimYaw * 0.45f;
                        pZRot = dirSign * (0.14f + 0.36f * pull);
                        pElbow = Mth.lerp((float)pull, (float)-0.4f, (float)-0.96f);
                        torsoPitchAdd = 0.08f * VehiclePanelGestureKinematics.bellPulse(0.26f, 0.2f, u) * primaryWeight;
                        torsoYawAdd = (-aimYaw * 0.45f + dirSign * 0.16f * pull) * primaryWeight;
                        break;
                    }
                    push = VehiclePanelGestureKinematics.smootherStep(0.28f, 0.72f, u);
                    pXRot = Mth.lerp((float)push, (float)-1.04f, (float)-1.18f) + heightPitch;
                    pYRot = aimYaw * 0.45f + dirSign * Mth.lerp((float)push, (float)0.18f, (float)-0.34f);
                    pZRot = dirSign * Mth.lerp((float)push, (float)0.56f, (float)0.1f);
                    pElbow = Mth.lerp((float)push, (float)-0.26f, (float)-0.74f);
                    torsoPitchAdd = 0.1f * VehiclePanelGestureKinematics.bellPulse(0.55f, 0.24f, u) * primaryWeight;
                    torsoYawAdd = (-aimYaw * 0.4f - dirSign * 0.18f * push) * primaryWeight;
                    break;
                }
                case HOOD: {
                    float grabPulse = VehiclePanelGestureKinematics.bellPulse(0.22f, 0.16f, u);
                    if (opening) {
                        float lift = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.74f, u);
                        pXRot = Mth.lerp((float)lift, (float)(-0.96f + heightPitch * 0.65f), (float)-2.08f);
                        pYRot = -dirSign * 0.12f + aimYaw * 0.3f;
                        pZRot = dirSign * Mth.lerp((float)lift, (float)0.1f, (float)0.18f);
                        pElbow = Mth.lerp((float)lift, (float)(-0.38f - 0.18f * grabPulse), (float)-0.68f);
                        torsoPitchAdd = Mth.lerp((float)lift, (float)0.2f, (float)-0.05f) * primaryWeight;
                    } else {
                        float slam = VehiclePanelGestureKinematics.smootherStep(0.26f, 0.72f, u);
                        pXRot = Mth.lerp((float)slam, (float)-2.02f, (float)(-0.72f + heightPitch * 0.55f));
                        pYRot = -dirSign * 0.12f + aimYaw * 0.3f;
                        pZRot = dirSign * Mth.lerp((float)slam, (float)0.18f, (float)0.08f);
                        pElbow = Mth.lerp((float)slam, (float)-0.58f, (float)(-0.88f * (1.0f - 0.35f * VehiclePanelGestureKinematics.smootherStep(0.62f, 0.74f, u))));
                        torsoPitchAdd = Mth.lerp((float)slam, (float)-0.04f, (float)0.22f) * primaryWeight;
                    }
                    if (!useTwoHands) break;
                    supportWeight = primaryWeight * 0.92f;
                    sXRot = pXRot + 0.06f;
                    sYRot = -pYRot * 0.85f;
                    sZRot = -pZRot;
                    sElbow = pElbow + 0.06f;
                    break;
                }
                case TRUNK: {
                    if (opening) {
                        float lift = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.7f, u);
                        pXRot = Mth.lerp((float)lift, (float)(-1.04f + heightPitch * 0.6f), (float)-1.78f);
                        pYRot = -dirSign * 0.12f + aimYaw * 0.3f;
                        pZRot = dirSign * 0.12f;
                        pElbow = Mth.lerp((float)lift, (float)-0.34f, (float)-0.74f);
                        torsoPitchAdd = Mth.lerp((float)lift, (float)0.18f, (float)-0.03f) * primaryWeight;
                    } else {
                        float pullDown = VehiclePanelGestureKinematics.smootherStep(0.26f, 0.72f, u);
                        pXRot = Mth.lerp((float)pullDown, (float)-1.76f, (float)(-0.78f + heightPitch * 0.55f));
                        pYRot = -dirSign * 0.12f + aimYaw * 0.3f;
                        pZRot = dirSign * 0.12f;
                        pElbow = Mth.lerp((float)pullDown, (float)-0.62f, (float)-0.84f);
                        torsoPitchAdd = Mth.lerp((float)pullDown, (float)-0.02f, (float)0.19f) * primaryWeight;
                    }
                    if (!useTwoHands) break;
                    supportWeight = primaryWeight * 0.9f;
                    sXRot = pXRot + 0.05f;
                    sYRot = -pYRot * 0.8f;
                    sZRot = -pZRot;
                    sElbow = pElbow + 0.05f;
                    break;
                }
                case SLIDING_DOOR: {
                    float slide = VehiclePanelGestureKinematics.smootherStep(0.22f, 0.74f, u);
                    float sweepYaw = opening ? Mth.lerp((float)slide, (float)-0.18f, (float)0.48f) : Mth.lerp((float)slide, (float)0.46f, (float)-0.18f);
                    pXRot = -1.16f + heightPitch * 0.55f;
                    pYRot = aimYaw * 0.35f + dirSign * sweepYaw;
                    pZRot = dirSign * (0.14f + 0.22f * VehiclePanelGestureKinematics.bellPulse(0.5f, 0.26f, u));
                    pElbow = opening ? Mth.lerp((float)slide, (float)-0.4f, (float)-0.88f) : Mth.lerp((float)slide, (float)-0.82f, (float)-0.44f);
                    torsoPitchAdd = 0.08f * primaryWeight;
                    torsoYawAdd = (-aimYaw * 0.35f + dirSign * sweepYaw * 0.42f) * primaryWeight;
                    if (!useTwoHands) break;
                    supportWeight = primaryWeight * 0.85f;
                    sXRot = pXRot + 0.08f;
                    sYRot = pYRot * 0.85f;
                    sZRot = -dirSign * 0.08f;
                    sElbow = pElbow + 0.08f;
                    break;
                }
                case REAR_DOORS: {
                    float swing = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.74f, u);
                    if (opening) {
                        pXRot = Mth.lerp((float)swing, (float)-1.14f, (float)-0.94f) + heightPitch * 0.55f;
                        pYRot = -dirSign * Mth.lerp((float)swing, (float)0.14f, (float)0.34f) + aimYaw * 0.3f;
                        pZRot = dirSign * Mth.lerp((float)swing, (float)0.12f, (float)0.68f);
                        pElbow = Mth.lerp((float)swing, (float)-0.34f, (float)-0.82f);
                    } else {
                        pXRot = Mth.lerp((float)swing, (float)-1.04f, (float)-1.16f) + heightPitch * 0.55f;
                        pYRot = dirSign * Mth.lerp((float)swing, (float)0.34f, (float)-0.22f) + aimYaw * 0.3f;
                        pZRot = dirSign * Mth.lerp((float)swing, (float)0.66f, (float)0.08f);
                        pElbow = Mth.lerp((float)swing, (float)-0.28f, (float)-0.78f);
                    }
                    torsoPitchAdd = 0.08f * VehiclePanelGestureKinematics.bellPulse(0.45f, 0.3f, u) * primaryWeight;
                    torsoYawAdd = dirSign * (opening ? 0.16f * swing : -0.14f * swing) * primaryWeight;
                    if (!useTwoHands) break;
                    supportWeight = primaryWeight * 0.82f;
                    sXRot = pXRot + 0.04f;
                    sYRot = -pYRot * 0.7f;
                    sZRot = -dirSign * 0.22f;
                    sElbow = pElbow;
                    break;
                }
            }
        }
        float headPitch = torsoPitchAdd * 0.55f + heightPitch * 0.3f * primaryWeight;
        float headYaw = -aimYaw * 0.45f * primaryWeight;
        if (rightPrimary) {
            return new ThirdPersonPoseSample(primaryWeight, supportWeight, torsoWeight, torsoPitchAdd, torsoYawAdd, headPitch, headYaw, pXRot, pYRot, pZRot, pElbow, sXRot, sYRot, sZRot, sElbow);
        }
        return new ThirdPersonPoseSample(primaryWeight, supportWeight, torsoWeight, torsoPitchAdd, torsoYawAdd, headPitch, headYaw, sXRot, sYRot, sZRot, sElbow, pXRot, pYRot, pZRot, pElbow);
    }

    public static FirstPersonPoseSample computeFirstPersonPose(VehiclePanelGestureType type, boolean opening, boolean exitPush, boolean seatedInside, boolean rightPrimary, boolean useTwoHands, float rawU, float sideDot, float heightDelta) {
        float push = 0.0f; float pull = 0.0f;
        FirstPersonArmTransform support;
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float enter = VehiclePanelGestureKinematics.smootherStep(0.0f, 0.22f, u);
        float release = VehiclePanelGestureKinematics.smootherStep(0.72f, 1.0f, u);
        float active = enter * (1.0f - release);
        float side = rightPrimary ? 1.0f : -1.0f;
        float oppSide = -side;
        float lateralBias = Mth.clamp((float)(-sideDot * 0.12f), (float)-0.12f, (float)0.12f);
        float heightBias = Mth.clamp((float)(heightDelta * 0.18f), (float)-0.12f, (float)0.12f);
        float restX = side * 0.36f;
        float restY = -0.64f;
        float restZ = -0.44f;
        float restP = -38.0f;
        float restYaw = -side * 12.0f;
        float restRoll = side * 34.0f;
        float workX = restX;
        float workY = restY;
        float workZ = restZ;
        float workP = restP;
        float workYaw = restYaw;
        float workRoll = restRoll;
        float camPitch = 0.0f;
        float camRoll = 0.0f;
        float camDip = 0.0f;
        if (exitPush) {
            push = VehiclePanelGestureKinematics.smootherStep(0.1f, 0.56f, u);
            workX = side * Mth.lerp((float)push, (float)0.16f, (float)0.26f);
            workY = Mth.lerp((float)push, (float)-0.24f, (float)-0.18f);
            workZ = Mth.lerp((float)push, (float)-0.58f, (float)-0.78f);
            workP = Mth.lerp((float)push, (float)-52.0f, (float)-72.0f);
            workYaw = -side * Mth.lerp((float)push, (float)10.0f, (float)24.0f);
            workRoll = side * Mth.lerp((float)push, (float)24.0f, (float)36.0f);
            camRoll = side * 1.4f * active;
        } else if (seatedInside) {
            if (type == VehiclePanelGestureType.HOOD) {
                pull = VehiclePanelGestureKinematics.bellPulse(0.48f, 0.24f, u);
                workX = side * (0.24f - 0.04f * pull);
                workY = -0.34f + 0.04f * pull;
                workZ = -0.62f + 0.08f * pull;
                workP = -46.0f + 8.0f * pull;
                workYaw = -side * 12.0f;
                workRoll = side * (22.0f + 10.0f * pull);
                camPitch = 2.0f * pull;
                camRoll = side * 1.5f * active;
            } else if (opening) {
                float pushOut = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.68f, u);
                workX = side * Mth.lerp((float)pushOut, (float)0.18f, (float)0.3f);
                workY = -0.24f;
                workZ = Mth.lerp((float)pushOut, (float)-0.62f, (float)-0.76f);
                workP = Mth.lerp((float)pushOut, (float)-54.0f, (float)-68.0f);
                workYaw = side * Mth.lerp((float)pushOut, (float)-12.0f, (float)14.0f);
                workRoll = side * Mth.lerp((float)pushOut, (float)24.0f, (float)38.0f);
                camRoll = side * 1.6f * active;
            } else {
                float reachOut = VehiclePanelGestureKinematics.smootherStep(0.05f, 0.3f, u);
                float pullIn = VehiclePanelGestureKinematics.smootherStep(0.3f, 0.72f, u);
                workX = side * Mth.lerp((float)pullIn, (float)(0.32f * reachOut + 0.1f), (float)0.18f);
                workY = -0.22f;
                workZ = Mth.lerp((float)pullIn, (float)-0.76f, (float)-0.54f);
                workP = Mth.lerp((float)pullIn, (float)-68.0f, (float)-48.0f);
                workYaw = side * Mth.lerp((float)pullIn, (float)16.0f, (float)-16.0f);
                workRoll = side * Mth.lerp((float)pullIn, (float)38.0f, (float)20.0f);
                camRoll = side * Mth.lerp((float)pullIn, (float)1.8f, (float)-0.8f) * active;
            }
        } else {
            switch (type) {
                case DOOR_SWING: {
                    if (opening) {
                        pull = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.7f, u);
                        float unlatch = VehiclePanelGestureKinematics.bellPulse(0.24f, 0.1f, u);
                        workX = side * Mth.lerp((float)pull, (float)0.16f, (float)0.25f) + lateralBias;
                        workY = Mth.lerp((float)pull, (float)-0.24f, (float)-0.2f) + heightBias;
                        workZ = Mth.lerp((float)pull, (float)-0.76f, (float)-0.54f);
                        workP = Mth.lerp((float)pull, (float)-68.0f, (float)-48.0f);
                        workYaw = -side * (16.0f + 10.0f * pull);
                        workRoll = side * (22.0f + 14.0f * unlatch + 8.0f * pull);
                        camPitch = 1.6f * VehiclePanelGestureKinematics.bellPulse(0.26f, 0.2f, u);
                        camRoll = side * 1.8f * active;
                        camDip = 0.02f * active;
                        break;
                    }
                    push = VehiclePanelGestureKinematics.smootherStep(0.28f, 0.72f, u);
                    workX = side * Mth.lerp((float)push, (float)0.26f, (float)0.13f) + lateralBias;
                    workY = -0.21f + heightBias;
                    workZ = Mth.lerp((float)push, (float)-0.78f, (float)-0.62f);
                    workP = Mth.lerp((float)push, (float)-70.0f, (float)-56.0f);
                    workYaw = side * Mth.lerp((float)push, (float)12.0f, (float)-18.0f);
                    workRoll = side * Mth.lerp((float)push, (float)36.0f, (float)22.0f);
                    camPitch = 1.4f * VehiclePanelGestureKinematics.bellPulse(0.55f, 0.22f, u);
                    camRoll = -side * 1.6f * push * active;
                    camDip = 0.02f * active;
                    break;
                }
                case HOOD: {
                    float lift;
                    if (opening) {
                        lift = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.74f, u);
                        workX = side * 0.16f + lateralBias * 0.6f;
                        workY = Mth.lerp((float)lift, (float)-0.34f, (float)0.06f) + heightBias * 0.5f;
                        workZ = Mth.lerp((float)lift, (float)-0.78f, (float)-0.66f);
                        workP = Mth.lerp((float)lift, (float)-72.0f, (float)-44.0f);
                        workYaw = -side * 12.0f;
                        workRoll = side * Mth.lerp((float)lift, (float)26.0f, (float)34.0f);
                        camPitch = Mth.lerp((float)lift, (float)2.4f, (float)-2.6f) * active;
                        camDip = Mth.lerp((float)lift, (float)0.045f, (float)0.005f) * active;
                        break;
                    }
                    float slam = VehiclePanelGestureKinematics.smootherStep(0.26f, 0.72f, u);
                    workX = side * 0.16f + lateralBias * 0.6f;
                    workY = Mth.lerp((float)slam, (float)0.06f, (float)-0.36f) + heightBias * 0.5f;
                    workZ = Mth.lerp((float)slam, (float)-0.68f, (float)-0.76f);
                    workP = Mth.lerp((float)slam, (float)-44.0f, (float)-72.0f);
                    workYaw = -side * 12.0f;
                    workRoll = side * Mth.lerp((float)slam, (float)34.0f, (float)24.0f);
                    camPitch = Mth.lerp((float)slam, (float)-2.0f, (float)2.8f) * active;
                    camDip = slam * 0.048f * active;
                    break;
                }
                case TRUNK: {
                    float lift;
                    if (opening) {
                        lift = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.7f, u);
                        workX = side * 0.17f + lateralBias * 0.6f;
                        workY = Mth.lerp((float)lift, (float)-0.32f, (float)0.0f) + heightBias * 0.5f;
                        workZ = Mth.lerp((float)lift, (float)-0.78f, (float)-0.66f);
                        workP = Mth.lerp((float)lift, (float)-70.0f, (float)-48.0f);
                        workYaw = -side * 14.0f;
                        workRoll = side * Mth.lerp((float)lift, (float)26.0f, (float)32.0f);
                        camPitch = Mth.lerp((float)lift, (float)2.0f, (float)-1.8f) * active;
                        camDip = Mth.lerp((float)lift, (float)0.04f, (float)0.008f) * active;
                        break;
                    }
                    float pullDown = VehiclePanelGestureKinematics.smootherStep(0.26f, 0.72f, u);
                    workX = side * 0.17f + lateralBias * 0.6f;
                    workY = Mth.lerp((float)pullDown, (float)0.0f, (float)-0.34f) + heightBias * 0.5f;
                    workZ = Mth.lerp((float)pullDown, (float)-0.68f, (float)-0.74f);
                    workP = Mth.lerp((float)pullDown, (float)-48.0f, (float)-70.0f);
                    workYaw = -side * 14.0f;
                    workRoll = side * Mth.lerp((float)pullDown, (float)32.0f, (float)24.0f);
                    camPitch = Mth.lerp((float)pullDown, (float)-1.6f, (float)2.4f) * active;
                    camDip = pullDown * 0.04f * active;
                    break;
                }
                case SLIDING_DOOR: {
                    float slide = VehiclePanelGestureKinematics.smootherStep(0.22f, 0.74f, u);
                    float sweep = opening ? Mth.lerp((float)slide, (float)-0.06f, (float)0.22f) : Mth.lerp((float)slide, (float)0.2f, (float)-0.06f);
                    workX = side * 0.16f + side * sweep + lateralBias * 0.5f;
                    workY = -0.22f + heightBias * 0.5f;
                    workZ = -0.74f;
                    workP = -66.0f;
                    workYaw = -side * (12.0f + sweep * 45.0f);
                    workRoll = side * 28.0f;
                    camRoll = side * (sweep * 7.5f) * active;
                    camDip = 0.025f * active;
                    break;
                }
                case REAR_DOORS: {
                    float swing = VehiclePanelGestureKinematics.smootherStep(0.24f, 0.74f, u);
                    if (opening) {
                        workX = side * Mth.lerp((float)swing, (float)0.14f, (float)0.3f) + lateralBias * 0.5f;
                        workY = -0.2f + heightBias * 0.5f;
                        workZ = Mth.lerp((float)swing, (float)-0.78f, (float)-0.62f);
                        workP = Mth.lerp((float)swing, (float)-70.0f, (float)-54.0f);
                        workYaw = -side * (12.0f + 18.0f * swing);
                        workRoll = side * Mth.lerp((float)swing, (float)26.0f, (float)40.0f);
                        camRoll = side * 2.0f * active;
                    } else {
                        workX = side * Mth.lerp((float)swing, (float)0.3f, (float)0.14f) + lateralBias * 0.5f;
                        workY = -0.2f + heightBias * 0.5f;
                        workZ = Mth.lerp((float)swing, (float)-0.66f, (float)-0.76f);
                        workP = Mth.lerp((float)swing, (float)-54.0f, (float)-68.0f);
                        workYaw = side * Mth.lerp((float)swing, (float)18.0f, (float)-14.0f);
                        workRoll = side * Mth.lerp((float)swing, (float)40.0f, (float)24.0f);
                        camRoll = -side * 1.8f * swing * active;
                    }
                    camDip = 0.025f * active;
                    break;
                }
            }
        }
        FirstPersonArmTransform primary = new FirstPersonArmTransform(active > 0.01f, Mth.lerp((float)active, (float)restX, (float)workX), Mth.lerp((float)active, (float)restY, (float)workY), Mth.lerp((float)active, (float)restZ, (float)workZ), Mth.lerp((float)active, (float)restP, (float)workP), Mth.lerp((float)active, (float)restYaw, (float)workYaw), Mth.lerp((float)active, (float)restRoll, (float)workRoll));
        if (useTwoHands && !seatedInside && !exitPush && active > 0.01f) {
            float sRestX = oppSide * 0.36f;
            float sRestY = -0.64f;
            float sRestZ = -0.44f;
            float sRestYaw = -oppSide * 12.0f;
            float sRestRoll = oppSide * 34.0f;
            float sWorkX = oppSide * Math.abs(workX) + (type == VehiclePanelGestureType.SLIDING_DOOR ? oppSide * 0.04f : 0.0f);
            float sWorkYaw = -oppSide * Math.abs(workYaw);
            float sWorkRoll = oppSide * Math.abs(workRoll);
            support = new FirstPersonArmTransform(true, Mth.lerp((float)active, (float)sRestX, (float)sWorkX), Mth.lerp((float)active, (float)sRestY, (float)(workY - 0.02f)), Mth.lerp((float)active, (float)sRestZ, (float)(workZ + 0.02f)), Mth.lerp((float)active, (float)restP, (float)(workP + 2.0f)), Mth.lerp((float)active, (float)sRestYaw, (float)sWorkYaw), Mth.lerp((float)active, (float)sRestRoll, (float)sWorkRoll));
        } else {
            support = new FirstPersonArmTransform(false, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        }
        return new FirstPersonPoseSample(primary, support, camPitch, camRoll, camDip);
    }

    public record ThirdPersonPoseSample(float primaryArmWeight, float supportArmWeight, float torsoWeight, float torsoPitchAddRad, float torsoYawAddRad, float headPitchAddRad, float headYawAddRad, float rightArmXRot, float rightArmYRot, float rightArmZRot, float rightElbowBend, float leftArmXRot, float leftArmYRot, float leftArmZRot, float leftElbowBend) {
    }

    public record FirstPersonArmTransform(boolean visible, float wx, float wy, float wz, float pitchDeg, float yawDeg, float rollDeg) {
    }

    public record FirstPersonPoseSample(FirstPersonArmTransform primaryArm, FirstPersonArmTransform supportArm, float cameraPitchNudgeDeg, float cameraRollNudgeDeg, float cameraDipBlocks) {
    }
}
