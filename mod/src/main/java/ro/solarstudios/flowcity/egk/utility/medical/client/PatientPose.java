package ro.solarstudios.flowcity.egk.utility.medical.client;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.egk.utility.client.ClientDownedState;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitBackAnchor;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitConvulsionState;
import ro.solarstudios.flowcity.egk.utility.medical.client.StretcherAnimation;

public final class PatientPose {
    private static final Set<PlayerModel<?>> DIRTY_MODELS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap()));

    private PatientPose() {
    }

    public static void markDirty(PlayerModel<?> model) {
        if (model != null) {
            DIRTY_MODELS.add(model);
        }
    }

    public static void resetIfDirty(PlayerModel<Player> model) {
        if (model != null && DIRTY_MODELS.remove(model)) {
            PatientPose.resetModel(model);
        }
    }

    public static float fall(Player p, float partial) {
        return Mth.clamp((float)(((float)(p.level().getGameTime() - ClientDownedState.fallTick(p.getUUID())) + partial) / 18.0f), (float)0.0f, (float)1.0f);
    }

    public static float crawlBodyRollDeg(Player p, float partial) {
        float swing = p.walkAnimation.position(partial);
        float amount = p.walkAnimation.speed(partial);
        float moveBlend = Mth.clamp((float)(amount * 5.0f), (float)0.0f, (float)1.0f);
        return (float)Math.sin(swing * 0.78f) * 5.5f * moveBlend;
    }

    public static void resetModel(PlayerModel<Player> m) {
        m.body.setPos(0.0f, 0.0f, 0.0f);
        m.head.setPos(0.0f, 0.0f, 0.0f);
        m.leftLeg.setPos(1.9f, 12.0f, 0.0f);
        m.rightLeg.setPos(-1.9f, 12.0f, 0.0f);
        m.leftArm.x = m.leftArm.getInitialPose().x;
        m.leftArm.y = 2.0f;
        m.leftArm.z = 0.0f;
        m.rightArm.x = m.rightArm.getInitialPose().x;
        m.rightArm.y = 2.0f;
        m.rightArm.z = 0.0f;
        PatientPose.bend(m, 0.0f, 0.0f, 0.0f, 0.0f);
        PatientPose.layers(m);
    }

    public static void limbs(Player p, PlayerModel<Player> m, float swing, float amount, float age) {
        float armPivotX;
        AbstractClientPlayer acp;
        float partial = Mth.clamp((float)(age - (float)p.tickCount), (float)0.0f, (float)1.0f);
        boolean forceSupine = p.isPassenger() || p.getVehicle() instanceof StretcherEntity || StretcherAnimation.isPatientInCarryOrTransition(p);
        float rawFall = forceSupine ? 1.0f : PatientPose.fall(p, partial);
        boolean conscious = ClientDownedState.conscious(p.getUUID()) && !forceSupine;
        boolean isSlim = p instanceof AbstractClientPlayer && "slim".equals((acp = (AbstractClientPlayer)p).getModelName());
        armPivotX = isSlim ? 4.5f : 5.0f;
        if (conscious) {
            PatientPose.applyProneCrawlPose(p, m, swing, amount, age, rawFall, armPivotX);
        } else {
            PatientPose.applySupinePose(p, m, age, rawFall, armPivotX);
        }
        PatientPose.layers(m);
    }

    public static void blendGetUp(Player p, PlayerModel<Player> m, float getUp, boolean wasSupine) {
        float lRKnee;
        float lLKnee;
        float lRElbow;
        float lLElbow;
        float lRLegZ;
        float lRLegY;
        float lRLegX;
        float lLLegZ;
        float lLLegY;
        float lLLegX;
        float lRArmZ;
        float lRArmY;
        float lRArmX;
        float lLArmZ;
        float lLArmY;
        float lLArmX;
        float lHeadZ;
        float lHeadY;
        float lHeadX;
        float lBodyZ;
        float lBodyY;
        float lBodyX;
        float t = getUp * getUp * (3.0f - 2.0f * getUp);
        float lying = 1.0f - t;
        float pushImpulse = (float)Math.sin((double)t * Math.PI);
        float sBodyX = m.body.xRot;
        float sBodyY = m.body.yRot;
        float sBodyZ = m.body.zRot;
        float sHeadX = m.head.xRot;
        float sHeadY = m.head.yRot;
        float sHeadZ = m.head.zRot;
        float sLArmX = m.leftArm.xRot;
        float sLArmY = m.leftArm.yRot;
        float sLArmZ = m.leftArm.zRot;
        float sRArmX = m.rightArm.xRot;
        float sRArmY = m.rightArm.yRot;
        float sRArmZ = m.rightArm.zRot;
        float sLLegX = m.leftLeg.xRot;
        float sLLegY = m.leftLeg.yRot;
        float sLLegZ = m.leftLeg.zRot;
        float sRLegX = m.rightLeg.xRot;
        float sRLegY = m.rightLeg.yRot;
        float sRLegZ = m.rightLeg.zRot;
        if (wasSupine) {
            lBodyX = 0.0f;
            lBodyY = 0.0f;
            lBodyZ = 0.0f;
            lHeadX = 0.12f;
            lHeadY = 0.24f;
            lHeadZ = 0.08f;
            lLArmX = -0.04f;
            lLArmY = 0.0f;
            lLArmZ = -0.34f;
            lRArmX = -0.08f;
            lRArmY = 0.0f;
            lRArmZ = 0.42f;
            lLLegX = -0.14f;
            lLLegY = -0.12f;
            lLLegZ = -0.11f;
            lRLegX = -0.09f;
            lRLegY = 0.16f;
            lRLegZ = 0.14f;
            lLElbow = -0.16f;
            lRElbow = -0.22f;
            lLKnee = 0.24f;
            lRKnee = 0.16f;
        } else {
            lBodyX = -0.05f;
            lBodyY = 0.0f;
            lBodyZ = 0.0f;
            lHeadX = -0.52f;
            lHeadY = 0.06f;
            lHeadZ = 0.0f;
            lLArmX = -2.02f;
            lLArmY = 0.0f;
            lLArmZ = -0.26f;
            lRArmX = -1.96f;
            lRArmY = 0.0f;
            lRArmZ = 0.26f;
            lLLegX = 0.0f;
            lLLegY = -0.05f;
            lLLegZ = -0.12f;
            lRLegX = 0.0f;
            lRLegY = 0.05f;
            lRLegZ = 0.13f;
            lLElbow = PatientPose.crawlElbow(lLArmX, 0.0f);
            lRElbow = PatientPose.crawlElbow(lRArmX, 0.0f);
            lLKnee = PatientPose.crawlKnee(0.0f);
            lRKnee = PatientPose.crawlKnee(0.0f);
        }
        float pushBody = 0.36f * pushImpulse;
        float pushArm = -0.7f * pushImpulse;
        float pushElbow = -0.55f * pushImpulse;
        float pushThigh = -0.68f * pushImpulse;
        float pushKnee = 1.15f * pushImpulse;
        m.body.setRotation(Mth.lerp((float)lying, (float)sBodyX, (float)lBodyX) + pushBody, Mth.lerp((float)lying, (float)sBodyY, (float)lBodyY), Mth.lerp((float)lying, (float)sBodyZ, (float)lBodyZ));
        m.head.setRotation(Mth.lerp((float)lying, (float)sHeadX, (float)lHeadX) - 0.15f * pushImpulse, Mth.lerp((float)lying, (float)sHeadY, (float)lHeadY), Mth.lerp((float)lying, (float)sHeadZ, (float)lHeadZ));
        m.leftArm.setRotation(Mth.lerp((float)lying, (float)sLArmX, (float)lLArmX) + pushArm, Mth.lerp((float)lying, (float)sLArmY, (float)lLArmY), Mth.lerp((float)lying, (float)sLArmZ, (float)lLArmZ));
        m.rightArm.setRotation(Mth.lerp((float)lying, (float)sRArmX, (float)lRArmX) + pushArm * 0.7f, Mth.lerp((float)lying, (float)sRArmY, (float)lRArmY), Mth.lerp((float)lying, (float)sRArmZ, (float)lRArmZ));
        m.leftLeg.setRotation(Mth.lerp((float)lying, (float)sLLegX, (float)lLLegX) + pushThigh, Mth.lerp((float)lying, (float)sLLegY, (float)lLLegY), Mth.lerp((float)lying, (float)sLLegZ, (float)lLLegZ));
        m.rightLeg.setRotation(Mth.lerp((float)lying, (float)sRLegX, (float)lRLegX) + pushThigh * 0.5f, Mth.lerp((float)lying, (float)sRLegY, (float)lRLegY), Mth.lerp((float)lying, (float)sRLegZ, (float)lRLegZ));
        float leftElbow = lLElbow * lying + pushElbow;
        float rightElbow = lRElbow * lying + pushElbow * 0.7f;
        float leftKnee = lLKnee * lying + pushKnee;
        float rightKnee = lRKnee * lying + pushKnee * 0.65f;
        PatientPose.bend(m, leftElbow, rightElbow, leftKnee, rightKnee);
        PatientPose.layers(m);
    }

    private static void applySupinePose(Player p, PlayerModel<Player> m, float age, float rawFall, float armPivotX) {
        float buckle = MedkitBackAnchor.buckleProgress(rawFall);
        float collapse = MedkitBackAnchor.collapseProgress(rawFall, true);
        float phase1Weight = buckle * (1.0f - collapse);
        float thighBuckle = -0.82f * phase1Weight;
        float kneeBuckle = 1.48f * phase1Weight;
        float hipDropY = 12.0f - (6.0f * (float)Math.cos(thighBuckle) + 6.0f * (float)Math.cos(thighBuckle + kneeBuckle));
        float hipShiftZ = -(6.0f * (float)Math.sin(thighBuckle) + 6.0f * (float)Math.sin(thighBuckle + kneeBuckle));
        float pivotBlend = phase1Weight;
        float bodyLean = 0.22f * phase1Weight;
        float bodyY = hipDropY * pivotBlend;
        float bodyZ = hipShiftZ * pivotBlend;
        m.body.setPos(0.0f, bodyY, bodyZ);
        m.head.setPos(0.0f, bodyY, bodyZ);
        m.leftArm.setPos(armPivotX, 2.0f + bodyY, bodyZ);
        m.rightArm.setPos(-armPivotX, 2.0f + bodyY, bodyZ);
        m.leftLeg.setPos(1.9f, 12.0f + bodyY, bodyZ);
        m.rightLeg.setPos(-1.9f, 12.0f + bodyY, bodyZ);
        float breathing = (float)Math.sin(age * 0.075f) * 0.018f * collapse;
        m.body.setRotation(bodyLean + breathing, 0.0f, 0.0f);
        m.head.setRotation(Mth.lerp((float)collapse, (float)(0.18f * phase1Weight), (float)0.12f), Mth.lerp((float)collapse, (float)(0.06f * phase1Weight), (float)0.26f), Mth.lerp((float)collapse, (float)0.0f, (float)0.1f));
        m.leftArm.setRotation(Mth.lerp((float)collapse, (float)(-0.35f * phase1Weight), (float)-0.04f), 0.0f, Mth.lerp((float)collapse, (float)(-0.38f * phase1Weight), (float)-0.34f));
        m.rightArm.setRotation(Mth.lerp((float)collapse, (float)(-0.28f * phase1Weight), (float)-0.08f), 0.0f, Mth.lerp((float)collapse, (float)(0.42f * phase1Weight), (float)0.44f));
        m.leftLeg.setRotation(Mth.lerp((float)collapse, (float)thighBuckle, (float)-0.14f), Mth.lerp((float)collapse, (float)0.0f, (float)-0.12f), Mth.lerp((float)collapse, (float)(-0.06f * phase1Weight), (float)-0.11f));
        m.rightLeg.setRotation(Mth.lerp((float)collapse, (float)(thighBuckle * 0.9f), (float)-0.09f), Mth.lerp((float)collapse, (float)0.0f, (float)0.16f), Mth.lerp((float)collapse, (float)(0.08f * phase1Weight), (float)0.14f));
        float leftElbow = Mth.lerp((float)collapse, (float)(-0.45f * phase1Weight), (float)-0.16f);
        float rightElbow = Mth.lerp((float)collapse, (float)(-0.38f * phase1Weight), (float)-0.24f);
        float leftKnee = Mth.lerp((float)collapse, (float)kneeBuckle, (float)0.24f);
        float rightKnee = Mth.lerp((float)collapse, (float)(kneeBuckle * 0.92f), (float)0.16f);
        MedkitConvulsionState.ConvulsionSample shock = MedkitConvulsionState.sample(p.getUUID());
        if (shock.active()) {
            float amp = shock.intensity();
            float tremor = shock.tremorWave();
            m.head.xRot += -0.14f * amp + 0.07f * tremor;
            m.head.zRot += 0.09f * tremor;
            m.body.xRot += -0.08f * amp;
            m.leftArm.xRot += -0.22f * amp + 0.14f * tremor;
            m.leftArm.zRot += -0.12f * amp - 0.06f * tremor;
            m.rightArm.xRot += -0.22f * amp - 0.14f * tremor;
            m.rightArm.zRot += 0.12f * amp + 0.06f * tremor;
            m.leftLeg.xRot += -0.18f * amp - 0.09f * tremor;
            m.rightLeg.xRot += -0.18f * amp + 0.09f * tremor;
            leftElbow += -0.2f * amp + 0.08f * tremor;
            rightElbow += -0.2f * amp - 0.08f * tremor;
            leftKnee += 0.24f * amp + 0.08f * tremor;
            rightKnee += 0.24f * amp - 0.08f * tremor;
        }
        PatientPose.bend(m, leftElbow, rightElbow, leftKnee, rightKnee);
    }

    private static void applyProneCrawlPose(Player p, PlayerModel<Player> m, float swing, float amount, float age, float rawFall, float armPivotX) {
        float collapse = MedkitBackAnchor.collapseProgress(rawFall, false);
        float moveBlend = Mth.clamp((float)(amount * 5.0f), (float)0.0f, (float)1.0f) * collapse;
        float cycle = swing * 0.78f;
        float leftReach = (float)Math.sin(cycle);
        float rightReach = (float)Math.sin(cycle + 2.55f);
        m.body.setPos(0.0f, 0.0f, 0.0f);
        m.head.setPos(0.0f, 0.0f, 0.0f);
        m.leftArm.setPos(armPivotX, 2.0f, 0.0f);
        m.rightArm.setPos(-armPivotX, 2.0f, 0.0f);
        m.leftLeg.setPos(1.9f, 12.0f, 0.0f);
        m.rightLeg.setPos(-1.9f, 12.0f, 0.0f);
        float breathing = (float)Math.sin(age * 0.11f) * 0.026f;
        m.body.setRotation(-0.06f + breathing, leftReach * 0.11f * moveBlend, leftReach * 0.1f * moveBlend);
        m.head.setRotation(-0.54f + 0.04f * (float)Math.sin(age * 0.11f), 0.08f - leftReach * 0.12f * moveBlend, -leftReach * 0.06f * moveBlend);
        float leftShoulder = -2.02f + leftReach * 0.36f * moveBlend;
        float rightShoulder = -1.96f + rightReach * 0.36f * moveBlend;
        m.leftArm.setRotation(leftShoulder, -0.1f * leftReach * moveBlend, -0.26f + 0.08f * leftReach * moveBlend);
        m.rightArm.setRotation(rightShoulder, 0.1f * rightReach * moveBlend, 0.26f - 0.08f * rightReach * moveBlend);
        float leftLoad = Math.max(0.0f, -leftReach) * moveBlend;
        float rightLoad = Math.max(0.0f, -rightReach) * moveBlend;
        m.leftLeg.setRotation(PatientPose.crawlLegPitch(leftLoad), -0.05f, -0.12f);
        m.rightLeg.setRotation(PatientPose.crawlLegPitch(rightLoad), 0.05f, 0.13f);
        float leftElbow = PatientPose.crawlElbow(leftShoulder, leftReach * moveBlend);
        float rightElbow = PatientPose.crawlElbow(rightShoulder, rightReach * moveBlend);
        float leftKnee = PatientPose.crawlKnee(leftLoad);
        float rightKnee = PatientPose.crawlKnee(rightLoad);
        MedkitConvulsionState.ConvulsionSample shock = MedkitConvulsionState.sample(p.getUUID());
        if (shock.active()) {
            float amp = shock.intensity();
            float tremor = shock.tremorWave();
            m.head.xRot += -0.1f * amp + 0.06f * tremor;
            m.head.zRot += 0.08f * tremor;
            m.body.xRot += 0.07f * amp;
            m.leftArm.xRot += -0.14f * amp + 0.12f * tremor;
            m.leftArm.zRot += -0.09f * amp - 0.06f * tremor;
            m.rightArm.xRot += -0.14f * amp - 0.12f * tremor;
            m.rightArm.zRot += 0.09f * amp + 0.06f * tremor;
            m.leftLeg.xRot += -0.1f * amp - 0.08f * tremor;
            m.rightLeg.xRot += -0.1f * amp + 0.08f * tremor;
            leftElbow += 0.16f * amp + 0.06f * tremor;
            rightElbow += 0.16f * amp - 0.06f * tremor;
            leftKnee += 0.15f * amp + 0.08f * tremor;
            rightKnee += 0.15f * amp - 0.08f * tremor;
        }
        PatientPose.bend(m, leftElbow, rightElbow, leftKnee, rightKnee);
    }

    static float crawlElbow(float shoulderPitch, float reach) {
        return Mth.clamp((float)(-3.04f + reach * 0.08f - shoulderPitch), (float)-1.85f, (float)-0.35f);
    }

    static float crawlLegPitch(float load) {
        return -0.26f * load;
    }

    static float crawlKnee(float load) {
        return 0.14f + 0.5f * load;
    }

    static void bend(PlayerModel<Player> m, float left, float right, float leftKnee, float rightKnee) {
        CasualLocomotionPlayerAnimator.applyLimbBend(m.leftArm, 0.0f, left);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.leftSleeve, 0.0f, left);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.rightArm, 0.0f, right);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.rightSleeve, 0.0f, right);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.leftLeg, 0.0f, leftKnee);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.leftPants, 0.0f, leftKnee);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.rightLeg, 0.0f, rightKnee);
        CasualLocomotionPlayerAnimator.applyLimbBend(m.rightPants, 0.0f, rightKnee);
    }

    static void layers(PlayerModel<Player> m) {
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
    }
}
