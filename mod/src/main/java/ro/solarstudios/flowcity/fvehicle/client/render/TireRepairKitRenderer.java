package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.model.TireRepairKitModel;
import ro.solarstudios.flowcity.fvehicle.client.render.WheelValveClientRenderer;
import ro.solarstudios.flowcity.fvehicle.client.util.HermiteInterpolator;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class TireRepairKitRenderer
extends EntityRenderer<TireRepairKitEntity> {
    private final TireRepairKitModel model = new TireRepairKitModel();

    public TireRepairKitRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.15f;
    }

    public ResourceLocation getTextureLocation(TireRepairKitEntity entity) {
        return TireRepairKitModel.TEXTURE_ENTITY;
    }

    public void render(TireRepairKitEntity kit, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float u;
        poseStack.pushPose();
        float yaw = Mth.lerp((float)partialTicks, (float)kit.yRotO, (float)kit.getYRot());
        float lidProgress = kit.getLidProgress(partialTicks);
        Vec3 caseOffset = Vec3.ZERO;
        float casePitchDeg = 0.0f;
        if (kit.isSettingUp()) {
            u = kit.getSetupProgress(partialTicks);
            if (u < 0.25f) {
                float dropT = TireRepairClientAnimator.smootherStep(0.0f, 0.25f, u);
                float remain = 1.0f - dropT;
                caseOffset = TireRepairKitRenderer.computeCaseCarryOffset(kit, partialTicks, remain);
                casePitchDeg = -18.0f * remain;
            }
        } else if (kit.isPickingUp() && (u = kit.getPickupProgress(partialTicks)) >= 0.48f) {
            float liftT = TireRepairClientAnimator.smootherStep(0.48f, 0.98f, u);
            caseOffset = TireRepairKitRenderer.computeCaseCarryOffset(kit, partialTicks, liftT);
            casePitchDeg = -18.0f * liftT;
        }
        double vibX = 0.0;
        double vibZ = 0.0;
        if (kit.isInflating()) {
            float t = (float)kit.tickCount + partialTicks;
            vibX = Math.sin((double)t * 2.4) * 0.002;
            vibZ = Math.cos((double)t * 2.9) * 0.002;
        }
        poseStack.pushPose();
        poseStack.translate(caseOffset.x + vibX, caseOffset.y, caseOffset.z + vibZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        if (Math.abs(casePitchDeg) > 1.0E-4f) {
            poseStack.mulPose(Axis.XP.rotationDegrees(casePitchDeg));
        }
        float setupU = kit.isSettingUp() ? kit.getSetupProgress(partialTicks) : 0.0f;
        boolean hoseDetached = kit.isCarryingPlug() || kit.isInflating() || kit.isSettingUp() && setupU >= 0.36f;
        VertexConsumer caseVc = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TireRepairKitModel.TEXTURE_ENTITY));
        this.model.renderCompressor(poseStack, caseVc, packedLight, OverlayTexture.NO_OVERLAY, lidProgress, kit.getInflationProgress(partialTicks), kit.isInflating(), hoseDetached, kit.getRemainingUses(), (float)kit.tickCount + partialTicks);
        poseStack.popPose();
        if (kit.isSettingUp()) {
            float u2 = setupU;
            if (u2 >= 0.36f) {
                Player actor = kit.getCarrierPlayer();
                WheeledVehicleEntity vehicle = kit.getTargetVehicle();
                int wheelIdx = kit.getTargetWheelIndex();
                if (vehicle != null && wheelIdx >= 0 && wheelIdx < vehicle.wheelCount()) {
                    Vec3 plugDir;
                    Vec3 plugRel;
                    Vec3 portRel = TireRepairKitRenderer.getKitHosePortRelative(yaw, vibX, vibZ);
                    Vec3 trayPlugRel = TireRepairKitRenderer.getKitDockedPlugRelative(yaw, vibX, vibZ);
                    Vec3 kitWorld = kit.getPosition(partialTicks);
                    Vec3 valveRel = TireRepairKitRenderer.getWheelValveWorldPos(vehicle, wheelIdx, partialTicks).subtract(kitWorld);
                    Vec3 outwardNormal = TireRepairKitRenderer.getWheelOutwardNormal(vehicle, wheelIdx, partialTicks);
                    Vec3 handRel = actor != null ? TireRepairKitRenderer.getSetupHandPlugRelative(kit, actor, partialTicks, portRel, valveRel) : portRel.lerp(valveRel, 0.45);
                    Vec3 handDir = actor != null ? TireRepairKitRenderer.getPlayerHandTangent(actor, partialTicks) : outwardNormal;
                    Vec3 preInsertRel = valveRel.add(outwardNormal.scale(0.14));
                    if (u2 < 0.48f) {
                        float emergeT = TireRepairClientAnimator.smootherStep(0.36f, 0.48f, u2);
                        plugRel = portRel.lerp(trayPlugRel, (double)emergeT);
                        plugDir = new Vec3(0.0, -1.0, 0.0);
                    } else if (u2 < 0.7f) {
                        float grabT = TireRepairClientAnimator.smootherStep(0.48f, 0.7f, u2);
                        plugRel = trayPlugRel.lerp(handRel, (double)grabT).add(0.0, 0.14 * Math.sin((double)grabT * Math.PI), 0.0);
                        plugDir = new Vec3(0.0, -1.0, 0.0).lerp(handDir.normalize(), (double)grabT);
                        if (plugDir.lengthSqr() < 1.0E-4) {
                            plugDir = handDir;
                        }
                    } else if (u2 < 0.86f) {
                        float carryT = TireRepairClientAnimator.smootherStep(0.7f, 0.86f, u2);
                        plugRel = handRel.lerp(preInsertRel, (double)carryT).add(0.0, 0.06 * Math.sin((double)carryT * Math.PI), 0.0);
                        plugDir = handDir.normalize().lerp(outwardNormal.normalize(), (double)carryT);
                        if (plugDir.lengthSqr() < 1.0E-4) {
                            plugDir = outwardNormal;
                        }
                    } else {
                        float seatT = TireRepairClientAnimator.smootherStep(0.82f, 0.92f, u2);
                        plugRel = preInsertRel.lerp(valveRel, (double)seatT);
                        plugDir = outwardNormal.normalize();
                    }
                    this.renderHoseAndPlug(poseStack, buffer, packedLight, yaw, vibX, vibZ, plugRel, plugDir, (float)plugRel.subtract(portRel).length(), 6.5f);
                }
            }
        } else if (kit.isCarryingPlug()) {
            Player carrier = kit.getCarrierPlayer();
            if (carrier != null) {
                Vec3 handRel = TireRepairKitRenderer.getPlayerHandPlugRelative(kit, carrier, partialTicks);
                Vec3 handTangent = TireRepairKitRenderer.getPlayerHandTangent(carrier, partialTicks);
                this.renderHoseAndPlug(poseStack, buffer, packedLight, yaw, vibX, vibZ, handRel, handTangent, (float)handRel.length(), 6.0f);
            }
        } else if (kit.isInflating()) {
            WheeledVehicleEntity vehicle = kit.getTargetVehicle();
            int wheelIdx = kit.getTargetWheelIndex();
            if (vehicle != null && wheelIdx >= 0 && wheelIdx < vehicle.wheelCount()) {
                Vec3 valveWorld = TireRepairKitRenderer.getWheelValveWorldPos(vehicle, wheelIdx, partialTicks);
                Vec3 kitWorld = kit.getPosition(partialTicks);
                Vec3 valveRel = valveWorld.subtract(kitWorld);
                Vec3 outwardNormal = TireRepairKitRenderer.getWheelOutwardNormal(vehicle, wheelIdx, partialTicks);
                this.renderHoseAndPlug(poseStack, buffer, packedLight, yaw, vibX, vibZ, valveRel, outwardNormal, (float)valveRel.length(), 6.5f);
            }
        }
        poseStack.popPose();
        super.render((Entity)kit, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private void renderHoseAndPlug(PoseStack poseStack, MultiBufferSource buffer, int packedLight, float kitYaw, double vibX, double vibZ, Vec3 endRel, Vec3 endOutwardDir, float distance, float maxDistance) {
        Vec3 dir = endOutwardDir.lengthSqr() > 1.0E-5 ? endOutwardDir.normalize() : new Vec3(0.0, 1.0, 0.0);
        float yawRad = kitYaw * ((float)Math.PI / 180);
        Vec3 vibOffset = new Vec3(vibX, 0.0, vibZ);
        Vec3 endLocal = endRel.subtract(vibOffset).yRot(yawRad);
        Vec3 dirLocal = dir.yRot(yawRad).normalize();
        HermiteInterpolator localSpline = TireRepairKitRenderer.buildLocalHoseSpline(endLocal, dirLocal);
        float ratio = Mth.clamp((float)(distance / maxDistance), (float)0.0f, (float)1.0f);
        float warnRed = Math.max(0.05f, ratio * ratio * ratio * ratio * ratio * ratio);
        poseStack.pushPose();
        poseStack.translate(vibX, 0.0, vibZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-kitYaw));
        TireRepairKitRenderer.drawHose(localSpline, poseStack, buffer, packedLight, warnRed, 0.05f, 0.05f);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(endRel.x, endRel.y, endRel.z);
        float yawDeg = (float)Math.toDegrees(Math.atan2(dir.x, dir.z));
        float pitchDeg = (float)Math.toDegrees(Math.asin(Mth.clamp((double)(-dir.y), (double)-1.0, (double)1.0)));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        VertexConsumer plugVc = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TireRepairKitModel.TEXTURE_ENTITY));
        this.model.renderPlug(poseStack, plugVc, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    public static HermiteInterpolator buildLocalHoseSpline(Vec3 endLocal, Vec3 endOutwardLocal) {
        double closeLow;
        Vec3 port = TireRepairKitModel.HOSE_PORT_LOCAL;
        Vec3 d = endOutwardLocal.lengthSqr() > 1.0E-5 ? endOutwardLocal.normalize() : new Vec3(0.0, 1.0, 0.0);
        Vec3 hoseEnd = endLocal.add(d.scale(0.036));
        double span = port.distanceTo(hoseEnd);
        double tScale = Mth.clamp((double)(span * 0.85), (double)0.025, (double)1.85);
        Vec3 baseT0 = new Vec3(0.0, 0.2 * tScale, tScale);
        Vec3 baseT3 = d.scale(-tScale * 1.1);
        double toZ = hoseEnd.z - port.z;
        double toX = hoseEnd.x - port.x;
        double horizDistSq = toX * toX + toZ * toZ;
        double horizDist = Math.sqrt(horizDistSq);
        double rawCos = toZ / Math.max(0.04, horizDist);
        double cosFront = 1.0 + (rawCos - 1.0) * TireRepairKitRenderer.smoothStep(0.0, 0.05, horizDist);
        double angleWrap = TireRepairKitRenderer.smoothStep(0.85, 0.2, cosFront);
        double wrapW = Math.max(angleWrap, closeLow = TireRepairKitRenderer.smoothStep(0.95, 0.35, horizDist) * TireRepairKitRenderer.smoothStep(0.32, 0.12, hoseEnd.y) * TireRepairKitRenderer.smoothStep(0.95, 0.65, cosFront)) * TireRepairKitRenderer.smoothStep(0.09, 0.18, span);
        if (wrapW <= 1.0E-5) {
            return new HermiteInterpolator(new HermiteInterpolator.Point(port, baseT0), new HermiteInterpolator.Point(hoseEnd, baseT3));
        }
        HermiteInterpolator base = new HermiteInterpolator(new HermiteInterpolator.Point(port, baseT0), new HermiteInterpolator.Point(hoseEnd, baseT3));
        HermiteInterpolator.Result split1 = base.get(0, 0.33333334f);
        HermiteInterpolator.Result split2 = base.get(0, 0.6666667f);
        Vec3 directP1 = split1.getPoint();
        Vec3 directP2 = split2.getPoint();
        Vec3 directT0 = baseT0.scale(0.3333333333333333);
        Vec3 directT1 = split1.getDir().scale(0.3333333333333333);
        Vec3 directT2 = split2.getDir().scale(0.3333333333333333);
        Vec3 directT3 = baseT3.scale(0.3333333333333333);
        double ux = horizDistSq > 1.0E-8 ? toX / horizDist : 0.0;
        double uz = horizDistSq > 1.0E-8 ? toZ / horizDist : 1.0;
        double lowDrop = TireRepairKitRenderer.smoothStep(0.28, -0.15, hoseEnd.y);
        double highLift = TireRepairKitRenderer.smoothStep(0.3, 1.0, hoseEnd.y);
        Vec3 pFront = new Vec3(port.x + Mth.clamp((double)(ux * 0.07), (double)-0.08, (double)0.08), 0.255 + 0.04 * highLift, 0.165);
        double doorWeight = TireRepairKitRenderer.smoothStep(-0.05, 0.4, ux) * TireRepairKitRenderer.smoothStep(0.65, 0.05, uz);
        double rx = ux >= 0.0 ? 0.195 + 0.22 * doorWeight : 0.195;
        double rz = uz >= 0.0 ? 0.17 : 0.185 + 0.04 * doorWeight;
        double denom = Math.max(1.0E-8, Math.pow(ux / rx, 4.0) + Math.pow(uz / rz, 4.0));
        double exitR = Math.pow(denom, -0.25) + 0.03;
        double endR = Math.hypot(hoseEnd.x, hoseEnd.z);
        double usedR = endR >= exitR * 0.55 ? Math.max(exitR, Math.min(exitR + 0.05, endR * 0.72)) : exitR;
        double poY = Math.max(0.275 + 0.045 * doorWeight, Math.min(0.65, 0.275 + (hoseEnd.y - 0.28) * 0.3));
        if (hoseEnd.y < 0.22) {
            poY = Math.max(poY, 0.275 + 0.055 * lowDrop);
        }
        Vec3 pOver = new Vec3(ux * usedR, poY, uz * usedR);
        double s1 = port.distanceTo(pFront);
        Vec3 archT0 = new Vec3(0.0, 0.05 * s1, Math.max(0.11, s1 * 1.05));
        double s2 = pFront.distanceTo(pOver);
        Vec3 in1 = new Vec3(pFront.x - port.x, Math.max(0.04, pFront.y - port.y), pFront.z - port.z).normalize();
        Vec3 out1 = pOver.subtract(pFront).normalize();
        Vec3 dir1 = in1.scale(0.35).add(out1.scale(0.65)).normalize();
        Vec3 archT1 = dir1.scale(Mth.clamp((double)(Math.min(s1, s2) * 0.95), (double)0.1, (double)0.45));
        double s3 = pOver.distanceTo(hoseEnd);
        double dy3 = hoseEnd.y - pOver.y;
        double out2Y = dy3 >= 0.0 ? Math.max(0.0, dy3 / Math.max(0.35, s3)) : Math.max(-0.02, dy3 / Math.max(1.0, s3) * (1.0 - 0.92 * lowDrop));
        Vec3 out2 = new Vec3(hoseEnd.x - pOver.x, out2Y * s3, hoseEnd.z - pOver.z).normalize();
        Vec3 dir2 = out1.scale(0.35).add(out2.scale(0.65)).normalize();
        Vec3 archT2 = dir2.scale(Mth.clamp((double)Math.min(s2 * 1.25, s3 * 0.65), (double)0.08, (double)1.1));
        double clearDist = Math.max(0.0, endR - exitR);
        double endCap = 0.02 + TireRepairKitRenderer.smoothStep(0.03, 0.45, clearDist) * 1.5;
        double t3Mag = Math.min(endCap, Math.max(0.02, s3 * 0.65));
        Vec3 archT3 = d.scale(-t3Mag);
        return new HermiteInterpolator(new HermiteInterpolator.Point(port, directT0.lerp(archT0, wrapW)), new HermiteInterpolator.Point(directP1.lerp(pFront, wrapW), directT1.lerp(archT1, wrapW)), new HermiteInterpolator.Point(directP2.lerp(pOver, wrapW), directT2.lerp(archT2, wrapW)), new HermiteInterpolator.Point(hoseEnd, directT3.lerp(archT3, wrapW)));
    }

    private static double smoothStep(double edge0, double edge1, double x) {
        double t = Mth.clamp((double)((x - edge0) / (edge1 - edge0)), (double)0.0, (double)1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static Vec3 getKitHosePortRelative(float yawDeg, double vibX, double vibZ) {
        return TireRepairKitModel.HOSE_PORT_LOCAL.yRot(-yawDeg * ((float)Math.PI / 180)).add(vibX, 0.0, vibZ);
    }

    private static Vec3 getKitDockedPlugRelative(float yawDeg, double vibX, double vibZ) {
        return TireRepairKitModel.DOCKED_PLUG_LOCAL.yRot(-yawDeg * ((float)Math.PI / 180)).add(vibX, 0.0, vibZ);
    }

    private static Vec3 computeCaseCarryOffset(TireRepairKitEntity kit, float partialTicks, float weight) {
        if (weight <= 1.0E-4f) {
            return Vec3.ZERO;
        }
        Player actor = kit.getCarrierPlayer();
        if (actor == null) {
            return new Vec3(0.0, 0.48 * (double)weight, 0.0);
        }
        Vec3 actorPos = actor.getPosition(partialTicks);
        Vec3 kitPos = kit.getPosition(partialTicks);
        Vec3 horizToActor = new Vec3(actorPos.x - kitPos.x, 0.0, actorPos.z - kitPos.z);
        double horizDist = horizToActor.horizontalDistance();
        double pullBack = horizDist > 1.0E-4 ? Math.min(Math.max(0.0, horizDist - 0.58), 0.95) : 0.0;
        Vec3 horizOffset = horizDist > 1.0E-4 ? horizToActor.scale(pullBack / horizDist * (double)weight) : Vec3.ZERO;
        double heightDiff = Mth.clamp((double)(actorPos.y + 0.86 - kitPos.y), (double)0.44, (double)0.96);
        return new Vec3(horizOffset.x, heightDiff * (double)weight, horizOffset.z);
    }

    private static Vec3 getSetupHandPlugRelative(TireRepairKitEntity kit, Player player, float partialTicks, Vec3 portRel, Vec3 valveRel) {
        Minecraft mc = Minecraft.getInstance();
        if (player.equals(mc.player) && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            float u = kit.getSetupProgress(partialTicks);
            boolean rightMain = player.getMainArm() == HumanoidArm.RIGHT;
            float mainSign = rightMain ? 1.0f : -1.0f;
            float lateral = TireRepairClientAnimator.computeFirstPersonWheelLateral(player, kit);
            TireRepairClientAnimator.FirstPersonArmPose fpHand = TireRepairClientAnimator.computeFirstPersonSetupPose(u, rightMain, lateral).mainArm();
            CameraBasis cam = CameraBasis.from(mc.gameRenderer.getMainCamera());
            double worldFovDeg = Mth.clamp((int)((Integer)mc.options.fov().get()), (int)30, (int)110);
            double fovScale = Math.tan(Math.toRadians(worldFovDeg * 0.5)) / Math.tan(Math.toRadians(35.0));
            double handDepth = Math.max(0.45, (double)(-fpHand.wz()));
            double plugDepth = handDepth + 0.075;
            double projScale = fovScale * (plugDepth / handDepth);
            Vec3 plugWorld = cam.pos().add(cam.fwd().scale(plugDepth)).add(cam.right().scale(((double)fpHand.wx() - (double)mainSign * 0.015) * projScale)).add(cam.up().scale(((double)fpHand.wy() + 0.038) * projScale));
            return plugWorld.subtract(kit.getPosition(partialTicks));
        }
        Vec3 kitPos = kit.getPosition(partialTicks);
        Vec3 playerPos = player.getPosition(partialTicks);
        Vec3 base = playerPos.subtract(kitPos).add(0.0, 0.56, 0.0);
        double handSide = player.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
        float bodyRot = Mth.lerp((float)partialTicks, (float)player.yBodyRotO, (float)player.yBodyRot);
        Vec3 hand = base.add(new Vec3(-0.26 * handSide, 0.05, 0.28).yRot(-bodyRot * ((float)Math.PI / 180)));
        return hand.lerp(portRel.lerp(valveRel, 0.45), 0.3);
    }

    private static Vec3 getPlayerHandPlugRelative(TireRepairKitEntity kit, Player player, float partialTicks) {
        AbstractClientPlayer acp;
        Vec3 kitPos = kit.getPosition(partialTicks);
        Vec3 playerPos = player.getPosition(partialTicks);
        Vec3 base = playerPos.subtract(kitPos).add(0.0, 0.88, 0.0);
        Minecraft mc = Minecraft.getInstance();
        if (player.equals(mc.player) && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            return base.add(new Vec3(-0.3, 0.42, 0.36).yRot(-player.getYRot() * ((float)Math.PI / 180)));
        }
        double handSide = player.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
        Vec3 offset = new Vec3(-0.36 * handSide, -0.02, 0.14);
        if (player instanceof AbstractClientPlayer && "slim".equals((acp = (AbstractClientPlayer)player).getModelName())) {
            offset = offset.add(0.03 * handSide, -0.03, 0.0);
        }
        float bodyRot = Mth.lerp((float)partialTicks, (float)player.yBodyRotO, (float)player.yBodyRot);
        return base.add(offset.yRot(-bodyRot * ((float)Math.PI / 180)));
    }

    private static Vec3 getPlayerHandTangent(Player player, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (player.equals(mc.player) && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            CameraBasis cam = CameraBasis.from(mc.gameRenderer.getMainCamera());
            float mainSign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
            return cam.fwd().scale(-0.85).add(cam.up().scale(0.35)).add(cam.right().scale((double)mainSign * 0.22)).normalize();
        }
        float bodyRot = Mth.lerp((float)partialTicks, (float)player.yBodyRotO, (float)player.yBodyRot);
        return Vec3.directionFromRotation((float)20.0f, (float)bodyRot).scale(-1.0);
    }

    public static Vec3 getWheelValveWorldPos(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks) {
        return WheelValveClientRenderer.getWheelValveChuckWorldPos(vehicle, wheelIndex, partialTicks);
    }

    private static Vec3 getWheelOutwardNormal(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks) {
        return WheelValveClientRenderer.getWheelValveOutwardDir(vehicle, wheelIndex, partialTicks);
    }

    private static void drawHose(HermiteInterpolator spline, PoseStack poseStack, MultiBufferSource buffer, int light, float red, float green, float blue) {
        double half = 0.011;
        int segCount = spline.getSize() - 1;
        if (segCount <= 0) {
            return;
        }
        poseStack.pushPose();
        VertexConsumer builder = buffer.getBuffer(RenderType.leash());
        Matrix4f parent = poseStack.last().pose();
        int segments = 18;
        Vec3 prevNormal = null;
        Vec3 prevBinormal = null;
        Vec3[] prevRing = null;
        int i = 0;
        while (true) {
            if (i >= segCount) {
                poseStack.popPose();
                return;
            }
            for (int j = 0; j <= segments; ++j) {
                Vec3 normal;
                Vec3 tangent;
                if (i > 0 && j == 0) continue;
                float p = (float)j / (float)segments;
                HermiteInterpolator.Result sample = spline.get(i, p);
                Vec3 rawDir = sample.getDir();
                if (rawDir.lengthSqr() <= 1.0E-8) {
                    float fallbackP = j == 0 ? 1.0f / (float)segments : (float)(j - 1) / (float)segments;
                    rawDir = spline.get(i, fallbackP).getDir();
                }
                Vec3 vec3 = tangent = rawDir.lengthSqr() > 1.0E-8 ? rawDir.normalize() : new Vec3(0.0, 0.0, 1.0);
                if (prevNormal == null) {
                    Vec3 upRef = Math.abs(tangent.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(0.0, 0.0, 1.0);
                    normal = upRef.cross(tangent).normalize();
                } else {
                    Vec3 proj = prevNormal.subtract(tangent.scale(prevNormal.dot(tangent)));
                    normal = proj.lengthSqr() > 1.0E-8 ? proj.normalize() : prevBinormal.cross(tangent).normalize();
                }
                Vec3 binormal = tangent.cross(normal).normalize();
                Vec3 pos = sample.getPoint();
                Vec3 nOff = normal.scale(half);
                Vec3 bOff = binormal.scale(half);
                Vec3[] ring = new Vec3[]{pos.add(nOff).subtract(bOff), pos.add(nOff).add(bOff), pos.subtract(nOff).add(bOff), pos.subtract(nOff).subtract(bOff)};
                if (prevRing != null) {
                    for (int s = 0; s < 4; ++s) {
                        int sNext = s + 1 & 3;
                        TireRepairKitRenderer.emitHoseVertex(builder, parent, prevRing[s], red, green, blue, light);
                        TireRepairKitRenderer.emitHoseVertex(builder, parent, prevRing[sNext], red, green, blue, light);
                        TireRepairKitRenderer.emitHoseVertex(builder, parent, ring[sNext], red, green, blue, light);
                        TireRepairKitRenderer.emitHoseVertex(builder, parent, ring[s], red, green, blue, light);
                    }
                }
                prevNormal = normal;
                prevBinormal = binormal;
                prevRing = ring;
            }
            ++i;
        }
    }

    private static void emitHoseVertex(VertexConsumer buffer, Matrix4f parent, Vec3 pos, float red, float green, float blue, int light) {
        buffer.vertex(parent, (float)pos.x, (float)pos.y, (float)pos.z).color(red, green, blue, 1.0f).uv2(light).endVertex();
    }

    private record CameraBasis(Vec3 pos, Vec3 fwd, Vec3 up, Vec3 right) {
        static CameraBasis from(Camera camera) {
            Vector3f lookVec = camera.getLookVector();
            Vector3f upVec = camera.getUpVector();
            Vec3 fwd = new Vec3((double)lookVec.x, (double)lookVec.y, (double)lookVec.z).normalize();
            Vec3 up = new Vec3((double)upVec.x, (double)upVec.y, (double)upVec.z).normalize();
            Vec3 right = fwd.cross(up).normalize();
            return new CameraBasis(camera.getPosition(), fwd, up, right);
        }
    }
}
