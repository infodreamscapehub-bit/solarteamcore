package ro.solarstudios.flowcity.egk.utility.medical.client;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.util.HermiteInterpolator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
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
import ro.solarstudios.flowcity.egk.utility.medical.MedkitBackAnchor;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitConvulsionState;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitDefibClientAnimator;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitDefibModel;
import ro.solarstudios.flowcity.egk.utility.medical.client.PatientPose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class MedkitDefibRenderer
extends EntityRenderer<MedkitDefibEntity> {
    private final MedkitDefibModel model = new MedkitDefibModel();

    public MedkitDefibRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.16f;
    }

    public ResourceLocation getTextureLocation(MedkitDefibEntity entity) {
        return MedkitDefibModel.getTextureForTier(entity.getTier());
    }

    public void render(MedkitDefibEntity kit, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Player patient;
        float u;
        poseStack.pushPose();
        float yaw = Mth.lerp((float)partialTicks, (float)kit.yRotO, (float)kit.getYRot());
        float lidProgress = kit.getLidProgress(partialTicks);
        float shockU = kit.getClientShockProgress(partialTicks);
        boolean shockFlash = shockU >= 0.0f && shockU < 0.55f;
        Vec3 caseOffset = Vec3.ZERO;
        float casePitchDeg = 0.0f;
        if (kit.isSettingUp()) {
            u = kit.getSetupProgress(partialTicks);
            if (u < 0.24f) {
                float dropT = TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.24f, (float)u);
                float remain = 1.0f - dropT;
                caseOffset = MedkitDefibRenderer.computeCaseCarryOffset(kit, partialTicks, remain);
                casePitchDeg = -16.0f * remain;
            }
        } else if (kit.isPickingUp() && (u = kit.getPickupProgress(partialTicks)) >= 0.46f) {
            float liftT = TireRepairClientAnimator.smootherStep((float)0.46f, (float)0.98f, (float)u);
            caseOffset = MedkitDefibRenderer.computeCaseCarryOffset(kit, partialTicks, liftT);
            casePitchDeg = -16.0f * liftT;
        }
        double vibX = 0.0;
        double vibZ = 0.0;
        if (shockFlash) {
            float t = (float)kit.tickCount + partialTicks;
            vibX = Math.sin((double)t * 4.5) * 0.003;
            vibZ = Math.cos((double)t * 5.2) * 0.003;
        }
        float setupU = kit.isSettingUp() ? kit.getSetupProgress(partialTicks) : 0.0f;
        boolean cablesDetached = kit.isMinigameActive() || kit.isDetaching() || kit.isSettingUp() && setupU >= 0.34f;
        ResourceLocation texture = this.getTextureLocation(kit);
        poseStack.pushPose();
        poseStack.translate(caseOffset.x + vibX, caseOffset.y, caseOffset.z + vibZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        if (Math.abs(casePitchDeg) > 1.0E-4f) {
            poseStack.mulPose(Axis.XP.rotationDegrees(casePitchDeg));
        }
        VertexConsumer caseVc = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)texture));
        this.model.renderKit(poseStack, caseVc, packedLight, OverlayTexture.NO_OVERLAY, lidProgress, kit.isMinigameActive(), shockFlash, cablesDetached);
        poseStack.popPose();
        if (cablesDetached && (patient = kit.getPatientPlayer()) != null) {
            this.renderPadsAndCables(kit, patient, yaw, vibX, vibZ, setupU, shockU, partialTicks, poseStack, buffer, packedLight, texture);
        }
        poseStack.popPose();
        super.render((Entity)kit, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private void renderPadsAndCables(MedkitDefibEntity kit, Player patient, float kitYaw, double vibX, double vibZ, float setupU, float shockU, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, ResourceLocation texture) {
        Vec3 rightPadDir;
        Vec3 leftPadDir;
        Vec3 rightPadRel;
        Vec3 leftPadRel;
        Vec3 kitWorld = kit.getPosition(partialTicks);
        float fall = PatientPose.fall(patient, partialTicks);
        MedkitConvulsionState.ConvulsionSample shockSample = MedkitConvulsionState.sample(patient.getUUID());
        MedkitBackAnchor.PadPair pads = MedkitBackAnchor.computeWorldPads(patient, partialTicks, fall, shockSample.chestLiftBlocks(), shockSample.rollDeg());
        Vec3 leftTargetRel = pads.leftPos().subtract(kitWorld);
        Vec3 rightTargetRel = pads.rightPos().subtract(kitWorld);
        Vec3 targetNormal = pads.outwardNormal();
        Vec3 redPortRel = MedkitDefibRenderer.rotateLocalToWorld(MedkitDefibModel.LEAD_RED_PORT_LOCAL, kitYaw, vibX, vibZ);
        Vec3 cyanPortRel = MedkitDefibRenderer.rotateLocalToWorld(MedkitDefibModel.LEAD_CYAN_PORT_LOCAL, kitYaw, vibX, vibZ);
        Vec3 redDockRel = MedkitDefibRenderer.rotateLocalToWorld(MedkitDefibModel.DOCKED_PAD_RED_LOCAL, kitYaw, vibX, vibZ);
        Vec3 cyanDockRel = MedkitDefibRenderer.rotateLocalToWorld(MedkitDefibModel.DOCKED_PAD_CYAN_LOCAL, kitYaw, vibX, vibZ);
        if (kit.isSettingUp()) {
            Player medic = kit.getMedicPlayer();
            Vec3 leftHandRel = medic != null ? MedkitDefibRenderer.getHandPadRelative(kit, medic, true, setupU, partialTicks, redDockRel, leftTargetRel) : redDockRel.lerp(leftTargetRel, 0.45);
            Vec3 rightHandRel = medic != null ? MedkitDefibRenderer.getHandPadRelative(kit, medic, false, setupU, partialTicks, cyanDockRel, rightTargetRel) : cyanDockRel.lerp(rightTargetRel, 0.45);
            Vec3 preLeftRel = leftTargetRel.add(targetNormal.scale(0.13));
            Vec3 preRightRel = rightTargetRel.add(targetNormal.scale(0.13));
            if (setupU < 0.46f) {
                float emergeT = TireRepairClientAnimator.smootherStep((float)0.34f, (float)0.46f, (float)setupU);
                leftPadRel = redDockRel.lerp(redDockRel.add(0.0, 0.08, 0.0), (double)emergeT);
                rightPadRel = cyanDockRel.lerp(cyanDockRel.add(0.0, 0.08, 0.0), (double)emergeT);
                leftPadDir = new Vec3(0.0, 1.0, 0.0);
                rightPadDir = new Vec3(0.0, 1.0, 0.0);
            } else if (setupU < 0.68f) {
                float grabT = TireRepairClientAnimator.smootherStep((float)0.46f, (float)0.68f, (float)setupU);
                leftPadRel = redDockRel.add(0.0, 0.08, 0.0).lerp(leftHandRel, (double)grabT).add(0.0, 0.12 * Math.sin((double)grabT * Math.PI), 0.0);
                rightPadRel = cyanDockRel.add(0.0, 0.08, 0.0).lerp(rightHandRel, (double)grabT).add(0.0, 0.12 * Math.sin((double)grabT * Math.PI), 0.0);
                Vec3 up = new Vec3(0.0, 1.0, 0.0);
                leftPadDir = up.lerp(targetNormal, (double)grabT * 0.55).normalize();
                rightPadDir = up.lerp(targetNormal, (double)grabT * 0.55).normalize();
            } else if (setupU < 0.84f) {
                float carryT = TireRepairClientAnimator.smootherStep((float)0.68f, (float)0.84f, (float)setupU);
                leftPadRel = leftHandRel.lerp(preLeftRel, (double)carryT).add(0.0, 0.05 * Math.sin((double)carryT * Math.PI), 0.0);
                rightPadRel = rightHandRel.lerp(preRightRel, (double)carryT).add(0.0, 0.05 * Math.sin((double)carryT * Math.PI), 0.0);
                rightPadDir = leftPadDir = new Vec3(0.0, 1.0, 0.0).lerp(targetNormal, 0.55 + 0.45 * (double)carryT).normalize();
            } else {
                float pressT = TireRepairClientAnimator.smootherStep((float)0.84f, (float)0.94f, (float)setupU);
                leftPadRel = preLeftRel.lerp(leftTargetRel, (double)pressT);
                rightPadRel = preRightRel.lerp(rightTargetRel, (double)pressT);
                leftPadDir = targetNormal;
                rightPadDir = targetNormal;
            }
        } else if (kit.isDetaching()) {
            float u = kit.getDetachProgress(partialTicks);
            float retractT = TireRepairClientAnimator.smootherStep((float)0.05f, (float)0.95f, (float)u);
            Vec3 liftLeft = leftTargetRel.add(targetNormal.scale(0.16 * Math.sin((double)retractT * Math.PI)));
            Vec3 liftRight = rightTargetRel.add(targetNormal.scale(0.16 * Math.sin((double)retractT * Math.PI)));
            leftPadRel = liftLeft.lerp(redDockRel, (double)retractT);
            rightPadRel = liftRight.lerp(cyanDockRel, (double)retractT);
            rightPadDir = leftPadDir = targetNormal.lerp(new Vec3(0.0, 1.0, 0.0), (double)retractT).normalize();
        } else {
            leftPadRel = leftTargetRel;
            rightPadRel = rightTargetRel;
            leftPadDir = targetNormal;
            rightPadDir = targetNormal;
        }
        boolean standbyActive = kit.isMinigameActive();
        float animTime = (float)kit.tickCount + partialTicks;
        this.renderSingleLeadAndPad(poseStack, buffer, packedLight, texture, kitYaw, vibX, vibZ, MedkitDefibModel.LEAD_RED_PORT_LOCAL, redPortRel, leftPadRel, leftPadDir, true, standbyActive, shockU, animTime);
        this.renderSingleLeadAndPad(poseStack, buffer, packedLight, texture, kitYaw, vibX, vibZ, MedkitDefibModel.LEAD_CYAN_PORT_LOCAL, cyanPortRel, rightPadRel, rightPadDir, false, standbyActive, shockU, animTime);
    }

    private void renderSingleLeadAndPad(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ResourceLocation texture, float kitYaw, double vibX, double vibZ, Vec3 portLocal, Vec3 portRel, Vec3 endRel, Vec3 outwardDir, boolean redPad, boolean standbyActive, float shockU, float animTime) {
        Vec3 dir = outwardDir.lengthSqr() > 1.0E-5 ? outwardDir.normalize() : new Vec3(0.0, 1.0, 0.0);
        float yawRad = kitYaw * ((float)Math.PI / 180);
        Vec3 vibOffset = new Vec3(vibX, 0.0, vibZ);
        Vec3 endLocal = endRel.subtract(vibOffset).yRot(yawRad);
        Vec3 dirLocal = dir.yRot(yawRad).normalize();
        HermiteInterpolator localSpline = MedkitDefibRenderer.buildLocalLeadSpline(portLocal, endLocal, dirLocal);
        poseStack.pushPose();
        poseStack.translate(vibX, 0.0, vibZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-kitYaw));
        MedkitDefibRenderer.drawLeadCable(localSpline, poseStack, buffer, packedLight, redPad, standbyActive, shockU, animTime);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(endRel.x, endRel.y, endRel.z);
        float yawDeg = (float)Math.toDegrees(Math.atan2(dir.x, dir.z));
        float pitchDeg = (float)Math.toDegrees(Math.asin(Mth.clamp((double)(-dir.y), (double)-1.0, (double)1.0)));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        VertexConsumer padVc = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)texture));
        this.model.renderSuctionPad(poseStack, padVc, packedLight, OverlayTexture.NO_OVERLAY, redPad);
        poseStack.popPose();
        if (shockU >= 0.25f && shockU <= 0.9f) {
            MedkitDefibRenderer.drawPadShockFlash(poseStack, buffer, endRel, dir, animTime, shockU);
        }
    }

    public static HermiteInterpolator buildLocalLeadSpline(Vec3 portLocal, Vec3 endLocal, Vec3 endOutwardLocal) {
        Vec3 d = endOutwardLocal.lengthSqr() > 1.0E-5 ? endOutwardLocal.normalize() : new Vec3(0.0, 1.0, 0.0);
        Vec3 cableEnd = endLocal.add(d.scale(0.019));
        double span = portLocal.distanceTo(cableEnd);
        double tScale = Mth.clamp((double)(span * 0.72), (double)0.04, (double)1.4);
        Vec3 t0 = new Vec3(0.0, 0.28 * tScale, Math.max(0.08, tScale * 0.85));
        Vec3 t1 = d.scale(-tScale * 0.85);
        Vec3 mid = portLocal.lerp(cableEnd, 0.5).add(0.0, Math.max(0.04, span * 0.14), 0.0);
        if (mid.y < 0.04) {
            mid = new Vec3(mid.x, 0.04, mid.z);
        }
        Vec3 midTangent = cableEnd.subtract(portLocal).normalize().scale(span * 0.48);
        return new HermiteInterpolator(new HermiteInterpolator.Point[]{new HermiteInterpolator.Point(portLocal, t0.scale(0.65)), new HermiteInterpolator.Point(mid, midTangent), new HermiteInterpolator.Point(cableEnd, t1.scale(0.65))});
    }

    private static void drawLeadCable(HermiteInterpolator spline, PoseStack poseStack, MultiBufferSource buffer, int packedLight, boolean redPad, boolean standbyActive, float shockU, float animTime) {
        double baseHalf = 0.0085;
        int segCount = spline.getSize() - 1;
        if (segCount <= 0) {
            return;
        }
        poseStack.pushPose();
        VertexConsumer builder = buffer.getBuffer(RenderType.leash());
        Matrix4f parent = poseStack.last().pose();
        int segments = 16;
        int totalSteps = segCount * segments;
        float baseR = redPad ? 0.76f : 0.12f;
        float baseG = redPad ? 0.15f : 0.6f;
        float baseB = redPad ? 0.18f : 0.88f;
        float standbyTravel = animTime * 0.055f % 1.0f;
        float shockCenter = shockU >= 0.0f ? shockU * 1.12f : -1.0f;
        Vec3 prevNormal = null;
        Vec3 prevBinormal = null;
        Vec3[] prevRing = null;
        float prevR = baseR;
        float prevG = baseG;
        float prevB = baseB;
        int prevLight = packedLight;
        int stepIdx = 0;
        for (int i = 0; i < segCount; ++i) {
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
                float u = (float)stepIdx / (float)Math.max(1, totalSteps);
                ++stepIdx;
                float glowWeight = 0.0f;
                if (standbyActive) {
                    float d = Math.abs(u - standbyTravel);
                    d = Math.min(d, 1.0f - d);
                    glowWeight = Math.max(glowWeight, 0.38f * Mth.clamp((float)(1.0f - d / 0.16f), (float)0.0f, (float)1.0f));
                }
                if (shockCenter >= 0.0f) {
                    float ds = Math.abs(u - shockCenter);
                    float surge = Mth.clamp((float)(1.0f - ds / 0.18f), (float)0.0f, (float)1.0f);
                    glowWeight = Math.max(glowWeight, surge * surge);
                }
                float curR = Mth.lerp((float)glowWeight, (float)baseR, (float)0.72f);
                float curG = Mth.lerp((float)glowWeight, (float)baseG, (float)0.96f);
                float curB = Mth.lerp((float)glowWeight, (float)baseB, (float)1.0f);
                int curLight = glowWeight > 0.22f ? 0xF000F0 : packedLight;
                double half = baseHalf * (1.0 + 0.55 * (double)glowWeight);
                Vec3 pos = sample.getPoint();
                Vec3 nOff = normal.scale(half);
                Vec3 bOff = binormal.scale(half);
                Vec3[] ring = new Vec3[]{pos.add(nOff).subtract(bOff), pos.add(nOff).add(bOff), pos.subtract(nOff).add(bOff), pos.subtract(nOff).subtract(bOff)};
                if (prevRing != null) {
                    for (int s = 0; s < 4; ++s) {
                        int sNext = s + 1 & 3;
                        MedkitDefibRenderer.emitVertex(builder, parent, prevRing[s], prevR, prevG, prevB, prevLight);
                        MedkitDefibRenderer.emitVertex(builder, parent, prevRing[sNext], prevR, prevG, prevB, prevLight);
                        MedkitDefibRenderer.emitVertex(builder, parent, ring[sNext], curR, curG, curB, curLight);
                        MedkitDefibRenderer.emitVertex(builder, parent, ring[s], curR, curG, curB, curLight);
                    }
                }
                prevNormal = normal;
                prevBinormal = binormal;
                prevRing = ring;
                prevR = curR;
                prevG = curG;
                prevB = curB;
                prevLight = curLight;
            }
        }
        poseStack.popPose();
    }

    private static void drawPadShockFlash(PoseStack poseStack, MultiBufferSource buffer, Vec3 padRel, Vec3 normal, float animTime, float shockU) {
        float fade = (float)Math.sin((double)Mth.clamp((float)((shockU - 0.25f) / 0.65f), (float)0.0f, (float)1.0f) * Math.PI);
        if (fade <= 0.02f) {
            return;
        }
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f mat = poseStack.last().pose();
        Vec3 sideA = Math.abs(normal.y) < 0.9 ? normal.cross(new Vec3(0.0, 1.0, 0.0)).normalize() : normal.cross(new Vec3(1.0, 0.0, 0.0)).normalize();
        Vec3 sideB = normal.cross(sideA).normalize();
        for (int arc = 0; arc < 3; ++arc) {
            float angle = animTime * 1.8f + (float)arc * 2.0943952f;
            Vec3 radial = sideA.scale(Math.cos(angle)).add(sideB.scale(Math.sin(angle)));
            Vec3 p0 = padRel.add(normal.scale(0.015));
            Vec3 p1 = padRel.add(radial.scale(0.035)).add(normal.scale(0.032));
            Vec3 p2 = padRel.add(radial.scale(0.055)).add(normal.scale(0.012));
            Vec3 wOff = sideB.scale(0.005);
            MedkitDefibRenderer.emitLightQuad(vc, mat, p0, p1, wOff, 0.45f, 0.92f, 1.0f, 0.78f * fade);
            MedkitDefibRenderer.emitLightQuad(vc, mat, p1, p2, wOff, 0.45f, 0.92f, 1.0f, 0.55f * fade);
        }
    }

    private static void emitLightQuad(VertexConsumer vc, Matrix4f mat, Vec3 a, Vec3 b, Vec3 w, float r, float g, float bl, float alpha) {
        vc.vertex(mat, (float)(a.x - w.x), (float)(a.y - w.y), (float)(a.z - w.z)).color(r, g, bl, alpha).endVertex();
        vc.vertex(mat, (float)(a.x + w.x), (float)(a.y + w.y), (float)(a.z + w.z)).color(r, g, bl, alpha).endVertex();
        vc.vertex(mat, (float)(b.x + w.x), (float)(b.y + w.y), (float)(b.z + w.z)).color(r, g, bl, alpha).endVertex();
        vc.vertex(mat, (float)(b.x - w.x), (float)(b.y - w.y), (float)(b.z - w.z)).color(r, g, bl, alpha).endVertex();
    }

    private static void emitVertex(VertexConsumer buffer, Matrix4f parent, Vec3 pos, float red, float green, float blue, int light) {
        buffer.vertex(parent, (float)pos.x, (float)pos.y, (float)pos.z).color(red, green, blue, 1.0f).uv2(light).endVertex();
    }

    private static Vec3 rotateLocalToWorld(Vec3 local, float yawDeg, double vibX, double vibZ) {
        return local.yRot(-yawDeg * ((float)Math.PI / 180)).add(vibX, 0.0, vibZ);
    }

    private static Vec3 computeCaseCarryOffset(MedkitDefibEntity kit, float partialTicks, float weight) {
        if (weight <= 1.0E-4f) {
            return Vec3.ZERO;
        }
        Player actor = kit.getMedicPlayer();
        if (actor == null) {
            return new Vec3(0.0, 0.46 * (double)weight, 0.0);
        }
        Vec3 actorPos = actor.getPosition(partialTicks);
        Vec3 kitPos = kit.getPosition(partialTicks);
        Vec3 horiz = new Vec3(actorPos.x - kitPos.x, 0.0, actorPos.z - kitPos.z);
        double dist = horiz.horizontalDistance();
        double pullBack = dist > 1.0E-4 ? Math.min(Math.max(0.0, dist - 0.56), 0.9) : 0.0;
        Vec3 horizOffset = dist > 1.0E-4 ? horiz.scale(pullBack / dist * (double)weight) : Vec3.ZERO;
        double heightDiff = Mth.clamp((double)(actorPos.y + 0.84 - kitPos.y), (double)0.42, (double)0.94);
        return new Vec3(horizOffset.x, heightDiff * (double)weight, horizOffset.z);
    }

    private static Vec3 getHandPadRelative(MedkitDefibEntity kit, Player medic, boolean isMainPad, float setupU, float partialTicks, Vec3 dockRel, Vec3 targetRel) {
        Minecraft mc = Minecraft.getInstance();
        if (medic.equals(mc.player) && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            boolean rightMain = medic.getMainArm() == HumanoidArm.RIGHT;
            TireRepairClientAnimator.FirstPersonPoseSample fpSample = MedkitDefibClientAnimator.computeFirstPersonSetupPose(setupU, rightMain);
            TireRepairClientAnimator.FirstPersonArmPose fpHand = isMainPad ? fpSample.mainArm() : fpSample.supportArm();
            float sideSign = isMainPad == rightMain ? 1.0f : -1.0f;
            Camera cam = mc.gameRenderer.getMainCamera();
            Vector3f lookVec = cam.getLookVector();
            Vector3f upVec = cam.getUpVector();
            Vec3 fwd = new Vec3((double)lookVec.x, (double)lookVec.y, (double)lookVec.z).normalize();
            Vec3 up = new Vec3((double)upVec.x, (double)upVec.y, (double)upVec.z).normalize();
            Vec3 right = fwd.cross(up).normalize();
            double worldFovDeg = Mth.clamp((int)((Integer)mc.options.fov().get()), (int)30, (int)110);
            double fovScale = Math.tan(Math.toRadians(worldFovDeg * 0.5)) / Math.tan(Math.toRadians(35.0));
            double handDepth = Math.max(0.45, (double)(-fpHand.wz()));
            double padDepth = handDepth + 0.06;
            double projScale = fovScale * (padDepth / handDepth);
            Vec3 padWorld = cam.getPosition().add(fwd.scale(padDepth)).add(right.scale(((double)fpHand.wx() - (double)sideSign * 0.015) * projScale)).add(up.scale(((double)fpHand.wy() + 0.035) * projScale));
            return padWorld.subtract(kit.getPosition(partialTicks));
        }
        Vec3 kitPos = kit.getPosition(partialTicks);
        Vec3 medicPos = medic.getPosition(partialTicks);
        Vec3 base = medicPos.subtract(kitPos).add(0.0, 0.56, 0.0);
        double handSide = isMainPad == (medic.getMainArm() == HumanoidArm.RIGHT) ? 1.0 : -1.0;
        float bodyRot = Mth.lerp((float)partialTicks, (float)medic.yBodyRotO, (float)medic.yBodyRot);
        Vec3 hand = base.add(new Vec3(-0.22 * handSide, 0.06, 0.28).yRot(-bodyRot * ((float)Math.PI / 180)));
        return hand.lerp(dockRel.lerp(targetRel, 0.45), 0.25);
    }
}
