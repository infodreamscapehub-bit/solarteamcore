package ro.solarstudios.flowcity.egk.utility.medical.client;

import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.PatientPose;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_MedicalCarryTransition;
import ro.solarstudios.flowcity.fvehicle.compat.RadioPresentation;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class StretcherAnimation {
    static final float DEPLOYED_SCALE = 1.2f;
    static final Vec3 CASTER_CENTER = new Vec3(1.2, 1.72, -17.62);
    static final AABB DEPLOYED_LOCAL_BOX = new AABB(-0.5, 0.0, -1.22, 0.5, 0.78, 1.14);
    private static final Set<StretcherEntity> visible = Collections.newSetFromMap(new IdentityHashMap());
    private static final Map<Integer, CarryTransition> carryTransitions = new HashMap<Integer, CarryTransition>();
    private static final float ARM_PITCH = -0.32f;
    private static final float INWARD_ROLL = 0.35f;
    private static final float PLAYER_SCALE = 0.9375f;

    public static void setCarryTransition(S2C_MedicalCarryTransition.Phase phase, int medicId, int patientId, int cartId, long startTick, int durationTicks) {
        carryTransitions.values().removeIf(t -> t.medicId == medicId || t.patientId == patientId);
        if (phase != null && phase != S2C_MedicalCarryTransition.Phase.NONE) {
            carryTransitions.put(medicId, new CarryTransition(phase, medicId, patientId, cartId, startTick, durationTicks));
        }
    }

    public static void clearCarryTransitions() {
        carryTransitions.clear();
    }

    public static CarryTransition carryTransitionForPatient(Player p) {
        if (p == null || p.level() == null) {
            return null;
        }
        for (CarryTransition t : carryTransitions.values()) {
            if (t.patientId != p.getId() || t.medic(p.level()) == null || t.isPlace() && t.cart(p.level()) == null) continue;
            return t;
        }
        return null;
    }

    public static boolean isPatientInCarryOrTransition(Player p) {
        CarryTransition t = StretcherAnimation.carryTransitionForPatient(p);
        if (t == null) {
            return false;
        }
        if (t.isPlace()) {
            return true;
        }
        return StretcherAnimation.pickupLiftArc(t.progress(p.level(), 0.0f)) > 0.35f;
    }

    public static boolean isLocalTransitioning(Player p) {
        if (p == null || p.level() == null) {
            return false;
        }
        CarryTransition t = carryTransitions.get(p.getId());
        return t != null && p.level().getEntity(t.patientId) instanceof Player;
    }

    private static CarryTransition transitionFor(Player p) {
        if (p == null || p.level() == null) {
            return null;
        }
        CarryTransition byMedic = carryTransitions.get(p.getId());
        if (byMedic != null && p.level().getEntity(byMedic.patientId) instanceof Player && (!byMedic.isPlace() || byMedic.cart(p.level()) != null)) {
            return byMedic;
        }
        return StretcherAnimation.carryTransitionForPatient(p);
    }

    static float pickupCrouch(float u) {
        return StretcherAnimation.smooth(u / 0.45f) * (1.0f - StretcherAnimation.smooth((u - 0.4f) / 0.6f));
    }

    public static float pickupLiftArc(float u) {
        return StretcherAnimation.smooth((u - 0.35f) / 0.65f);
    }

    public static float placeTransfer(float u) {
        return StretcherAnimation.smooth(u / 0.72f);
    }

    static float placeRetract(float u) {
        return StretcherAnimation.smooth((u - 0.72f) / 0.28f);
    }

    static float placeLean(float u) {
        return StretcherAnimation.smooth(u / 0.4f) * (1.0f - StretcherAnimation.placeRetract(u));
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent e) {
        Entity entity;
        if (e.getLevel().isClientSide() && (entity = e.getEntity()) instanceof StretcherEntity) {
            StretcherEntity s = (StretcherEntity)entity;
            visible.add(s);
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        Entity entity;
        if (e.getLevel().isClientSide() && (entity = e.getEntity()) instanceof StretcherEntity) {
            StretcherEntity s = (StretcherEntity)entity;
            visible.remove(s);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            visible.removeIf(s -> s.level() == e.getLevel());
            carryTransitions.clear();
        }
    }

    static Player holder(StretcherEntity cart) {
        UUID id = cart.handle();
        return id == null ? null : cart.level().getPlayerByUUID(id);
    }

    static float heading(Player holder, float partial) {
        return holder == Minecraft.getInstance().player ? holder.getYRot() : Mth.rotLerp((float)partial, (float)holder.yRotO, (float)holder.getYRot());
    }

    static Vec3 renderPosition(Entity e, float partial) {
        return new Vec3(Mth.lerp((double)partial, (double)e.xOld, (double)e.getX()), Mth.lerp((double)partial, (double)e.yOld, (double)e.getY()), Mth.lerp((double)partial, (double)e.zOld, (double)e.getZ()));
    }

    static float cartYaw(StretcherEntity cart, Player holder, float partial) {
        return holder == null || cart.obstructed() ? Mth.rotLerp((float)partial, (float)cart.yRotO, (float)cart.getYRot()) : StretcherAnimation.heading(holder, partial);
    }

    public static float patientYaw(StretcherEntity cart, float partial) {
        Player holder = StretcherAnimation.holder(cart);
        if (holder != null) {
            return StretcherAnimation.cartYaw(cart, holder, partial) + 180.0f;
        }
        return StretcherAnimation.dockYaw(cart, Mth.rotLerp((float)partial, (float)cart.yRotO, (float)cart.getYRot()), partial) + 180.0f;
    }

    static Vec3 center(StretcherEntity cart, Player holder, float partial) {
        if (holder == null || cart.obstructed()) {
            return StretcherAnimation.renderPosition(cart, partial);
        }
        return StretcherEntity.heldCenter(StretcherAnimation.renderPosition((Entity)holder, partial), StretcherAnimation.heading(holder, partial));
    }

    public static void dock(StretcherEntity s, PoseStack pose, float partial) {
        Entity entity;
        if (s.dockingVehicle() < 0 || !((entity = s.level().getEntity(s.dockingVehicle())) instanceof AmbulanceEntity)) {
            return;
        }
        AmbulanceEntity van = (AmbulanceEntity)entity;
        float t = StretcherAnimation.smooth(s.dockPhase(partial));
        VehicleProperties props = van.getProperties();
        PartPosition body = props.getBodyPosition();
        Vec3 localDeck = CASTER_CENTER.add(0.0, (double)(props.getWheelOffset() + props.getAxleOffset()), 0.0).scale(body.getScale() / 16.0).add(body.getX(), body.getY(), body.getZ());
        Vec3 deck = van.position().add(localDeck.yRot(-van.getYRot() * ((float)Math.PI / 180)));
        Vec3 offset = deck.subtract(s.position()).scale((double)t);
        float lift = (float)Math.sin(Math.PI * (double)t);
        pose.translate(offset.x, offset.y + 0.12 * (double)lift, offset.z);
        float scale = Mth.lerp((float)t, (float)1.0f, (float)((float)body.getScale() / 1.2f));
        pose.scale(scale, scale * (1.0f - 0.18f * lift), scale);
    }

    public static float dockYaw(StretcherEntity s, float yaw, float partial) {
        Entity entity;
        if (s.dockingVehicle() < 0 || !((entity = s.level().getEntity(s.dockingVehicle())) instanceof AmbulanceEntity)) {
            return yaw;
        }
        AmbulanceEntity van = (AmbulanceEntity)entity;
        return Mth.rotLerp((float)StretcherAnimation.smooth(s.dockPhase(partial)), (float)yaw, (float)van.getYRot());
    }

    public static Vec3 raycastStretcherObb(Vec3 eye, Vec3 end, Vec3 pos, float yaw) {
        float yawRad = yaw * ((float)Math.PI / 180);
        Vec3 localEye = eye.subtract(pos).yRot(yawRad);
        Vec3 localEnd = end.subtract(pos).yRot(yawRad);
        Optional<Vec3> hit = DEPLOYED_LOCAL_BOX.contains(localEye) ? Optional.of(localEye) : DEPLOYED_LOCAL_BOX.clip(localEye, localEnd);
        return hit.map(p -> p.yRot(-yawRad).add(pos)).orElse(null);
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        EntityHitResult entityHit;
        Vec3 end;
        if (event.getButton() != 1 || event.getAction() != 1) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen != null || mc.player == null || mc.level == null || mc.gameMode == null || mc.player.isSpectator() || mc.player.isPassenger()) {
            return;
        }
        ItemStack tool = mc.player.getMainHandItem();
        if (tool.is((Item)ModItems.KEY1.get()) || tool.is((Item)ModItems.WRENCH.get()) || tool.is((Item)ModItems.HAMMER.get())) {
            return;
        }
        double reach = mc.gameMode.getPickRange();
        Vec3 eye = mc.player.getEyePosition(1.0f);
        BlockHitResult blockHit = mc.level.clip(new ClipContext(eye, end = eye.add(mc.player.getViewVector(1.0f).scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)mc.player));
        double maxDistSq = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation().distanceToSqr(eye) : reach * reach;
        HitResult hitResult = mc.hitResult;
        if (hitResult instanceof EntityHitResult && (entityHit = (EntityHitResult)hitResult).getEntity().getVehicle() != mc.player && !(entityHit.getEntity() instanceof StretcherEntity) && !(entityHit.getEntity() instanceof AmbulanceEntity)) {
            maxDistSq = Math.min(maxDistSq, entityHit.getLocation().distanceToSqr(eye));
        }
        StretcherEntity best = null;
        double bestDistSq = maxDistSq;
        for (StretcherEntity s : visible) {
            double distSq;
            float yaw;
            float partial;
            Player holder;
            Vec3 base;
            Vec3 hit;
            if (s.level() != mc.level || !s.isAlive() || s.isRemoved() || s.dockingVehicle() >= 0 || (hit = StretcherAnimation.raycastStretcherObb(eye, end, base = StretcherAnimation.center(s, holder = StretcherAnimation.holder(s), partial = mc.getFrameTime()), yaw = StretcherAnimation.cartYaw(s, holder, partial))) == null || !((distSq = hit.distanceToSqr(eye)) < bestDistSq)) continue;
            bestDistSq = distSq;
            best = s;
        }
        if (best == null) {
            return;
        }
        InteractionResult result = mc.gameMode.interact((Player)mc.player, best, InteractionHand.MAIN_HAND);
        if (result.consumesAction()) {
            if (result.shouldSwing()) {
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
            event.setCanceled(true);
        }
    }

    private static StretcherEntity nearby(Player p) {
        for (StretcherEntity s : visible) {
            if (s.level() != p.level() || s.patient() != p.getId() && s.medic() != p.getId() && !p.getUUID().equals(s.handle())) continue;
            return s;
        }
        return null;
    }

    public static void position(Player p, PoseStack pose, float partial) {
        StretcherEntity cart;
        CarryTransition transition;
        Entity entity = p.getVehicle();
        if (entity instanceof StretcherEntity) {
            StretcherEntity support = (StretcherEntity)entity;
            Player holder = StretcherAnimation.holder(support);
            if (holder == null) {
                StretcherAnimation.dock(support, pose, partial);
            } else {
                Vec3 offset = StretcherAnimation.center(support, holder, partial).add(0.0, 0.62, 0.0).subtract(StretcherAnimation.renderPosition((Entity)p, partial));
                pose.translate(offset.x, offset.y, offset.z);
            }
            p.yBodyRotO = StretcherAnimation.patientYaw(support, 0.0f);
            p.yBodyRot = StretcherAnimation.patientYaw(support, 1.0f);
        }
        if ((transition = StretcherAnimation.transitionFor(p)) != null && p.getId() == transition.patientId) {
            StretcherEntity targetCart;
            float u = transition.progress(p.level(), partial);
            if (transition.isPickup()) {
                Player medic = transition.medic(p.level());
                if (medic != null) {
                    float lift = StretcherAnimation.pickupLiftArc(u);
                    float medicYaw = Mth.rotLerp((float)partial, (float)medic.yBodyRotO, (float)medic.yBodyRot);
                    Vec3 target = StretcherAnimation.renderPosition((Entity)medic, partial).add(new Vec3(0.0, 0.83, 0.38).yRot(-medicYaw * ((float)Math.PI / 180)));
                    Vec3 delta = target.subtract(StretcherAnimation.renderPosition((Entity)p, partial));
                    pose.translate(delta.x * (double)lift, delta.y * (double)lift + 0.08 * Math.sin((double)lift * Math.PI), delta.z * (double)lift);
                    return;
                }
            } else if (transition.isPlace() && (targetCart = transition.cart(p.level())) != null) {
                float transfer = StretcherAnimation.placeTransfer(u);
                Vec3 target = StretcherAnimation.renderPosition(targetCart, partial).add(0.0, 0.62, 0.0);
                Vec3 delta = target.subtract(StretcherAnimation.renderPosition((Entity)p, partial));
                pose.translate(delta.x * (double)transfer, delta.y * (double)transfer + 0.1 * Math.sin((double)transfer * Math.PI), delta.z * (double)transfer);
                return;
            }
        }
        if ((cart = StretcherAnimation.nearby(p)) == null) {
            return;
        }
        if (p.getUUID().equals(cart.handle())) {
            p.yBodyRotO = StretcherAnimation.heading(p, 0.0f);
            p.yBodyRot = p.getYRot();
            return;
        }
        float phase = cart.progress(partial);
        if (cart.patient() == p.getId()) {
            float t = StretcherAnimation.smooth((phase - 0.22f) / 0.78f);
            Vec3 delta = cart.position().add(0.0, 0.62, 0.0).subtract(p.position());
            pose.translate(delta.x * (double)t, delta.y * (double)t + 0.14 * Math.sin((double)t * Math.PI), delta.z * (double)t);
        } else if (cart.medic() == p.getId()) {
            pose.translate(0.0, -0.32 * Math.sin(Math.PI * (double)phase), 0.0);
        }
    }

    public static boolean medic(Player p, PlayerModel<Player> m, float partial) {
        CarryTransition transition = StretcherAnimation.transitionFor(p);
        if (transition != null && p.getId() == transition.medicId) {
            float u = transition.progress(p.level(), partial);
            if (transition.isPickup()) {
                float crouch = StretcherAnimation.pickupCrouch(u);
                float rise = StretcherAnimation.smooth((u - 0.4f) / 0.6f);
                m.body.setPos(0.0f, 3.2f * crouch, -1.2f * crouch);
                m.body.xRot = 0.68f * crouch;
                m.head.setPos(0.0f, 3.2f * crouch, -1.2f * crouch);
                m.head.xRot = Mth.lerp((float)crouch, (float)m.head.xRot, (float)0.35f);
                m.leftArm.y = 2.0f + 3.2f * crouch;
                m.leftArm.z = -1.2f * crouch;
                m.rightArm.y = 2.0f + 3.2f * crouch;
                m.rightArm.z = -1.2f * crouch;
                float armPitch = -1.18f * crouch - 1.08f * rise;
                m.leftArm.setRotation(armPitch, 0.18f * rise, -0.2f * rise - 0.14f * crouch);
                m.rightArm.setRotation(armPitch, -0.18f * rise, 0.2f * rise + 0.14f * crouch);
                m.leftLeg.xRot = Mth.lerp((float)crouch, (float)m.leftLeg.xRot, (float)-0.78f);
                m.rightLeg.xRot = Mth.lerp((float)crouch, (float)m.rightLeg.xRot, (float)0.22f);
                float elbow = -0.35f * crouch - 0.96f * rise;
                PatientPose.bend(m, elbow, elbow, -0.95f * crouch, -1.25f * crouch);
                PatientPose.layers(m);
                PatientPose.markDirty(m);
                return true;
            }
            if (transition.isPlace()) {
                float transfer = StretcherAnimation.placeTransfer(u);
                float retract = StretcherAnimation.placeRetract(u);
                float lean = StretcherAnimation.placeLean(u);
                m.body.setPos(0.0f, 2.4f * lean, -1.0f * lean);
                m.body.xRot = 0.58f * lean;
                m.head.setPos(0.0f, 2.4f * lean, -1.0f * lean);
                m.head.xRot = Mth.lerp((float)lean, (float)m.head.xRot, (float)0.3f);
                m.leftArm.y = 2.0f + 2.4f * lean;
                m.leftArm.z = -1.0f * lean;
                m.rightArm.y = 2.0f + 2.4f * lean;
                m.rightArm.z = -1.0f * lean;
                float activeArm = 1.0f - retract;
                float armPitch = Mth.lerp((float)transfer, (float)-1.08f, (float)-1.35f) * activeArm;
                float armYaw = 0.18f * (1.0f - transfer) * activeArm;
                float armRoll = 0.2f * (1.0f - transfer * 0.6f) * activeArm;
                m.leftArm.setRotation(armPitch, armYaw, -armRoll);
                m.rightArm.setRotation(armPitch, -armYaw, armRoll);
                m.leftLeg.xRot = Mth.lerp((float)lean, (float)m.leftLeg.xRot, (float)-0.45f);
                m.rightLeg.xRot = Mth.lerp((float)lean, (float)m.rightLeg.xRot, (float)0.25f);
                float elbow = Mth.lerp((float)transfer, (float)-0.96f, (float)-0.22f) * activeArm;
                PatientPose.bend(m, elbow, elbow, -0.65f * lean, -0.85f * lean);
                PatientPose.layers(m);
                PatientPose.markDirty(m);
                return true;
            }
        }
        if (MedicalTransport.carryingPatient(p)) {
            m.rightArm.setRotation(-1.08f, -0.18f, 0.2f);
            m.leftArm.setRotation(-1.08f, 0.18f, -0.2f);
            PatientPose.bend(m, -0.96f, -0.96f, 0.0f, 0.0f);
            PatientPose.layers(m);
            PatientPose.markDirty(m);
            return true;
        }
        StretcherEntity cart = StretcherAnimation.nearby(p);
        if (cart == null || cart.patient() == p.getId()) {
            return false;
        }
        if (p.getUUID().equals(cart.handle())) {
            StretcherAnimation.gripPose(p, m);
            return true;
        }
        float phase = cart.progress(partial);
        float crouch = (float)Math.sin((double)phase * Math.PI);
        m.body.xRot = 0.09f + crouch * 0.55f;
        m.leftArm.setRotation(-0.9f - crouch * 0.35f, -0.18f, 0.0f);
        m.rightArm.setRotation(-0.9f - crouch * 0.35f, 0.18f, 0.0f);
        m.leftLeg.xRot = -0.65f * crouch;
        m.rightLeg.xRot = 0.3f * crouch;
        PatientPose.bend(m, 0.36f + crouch * 0.5f, 0.36f + crouch * 0.5f, -crouch * 0.95f, -crouch * 1.28f);
        PatientPose.layers(m);
        return true;
    }

    private static void gripPose(Player p, PlayerModel<Player> model) {
        AbstractClientPlayer skin;
        model.body.setPos(0.0f, 3.5f, -1.8f);
        model.body.setRotation(0.22f, 0.0f, 0.0f);
        model.head.setPos(0.0f, 3.5f, -1.8f);
        float renderOffset = p.isCrouching() ? -0.125f : 0.0f;
        float wristY = (float)(((double)1.501f + ((double)renderOffset - 0.53475) / 0.9375) * 16.0);
        boolean slim = p instanceof AbstractClientPlayer && "slim".equals((skin = (AbstractClientPlayer)p).getModelName());
        StretcherAnimation.gripArm(model.rightArm, model.rightSleeve, true, slim, wristY);
        StretcherAnimation.gripArm(model.leftArm, model.leftSleeve, false, slim, wristY);
        PatientPose.layers(model);
        PatientPose.markDirty(model);
    }

    static void gripArm(ModelPart arm, ModelPart sleeve, boolean right, boolean slim, float wristY) {
        int side = right ? -1 : 1;
        float roll = (float)side * 0.35f;
        float wristX = (float)side * (slim ? 0.5f : 1.0f);
        float dy = 10.0f * Mth.cos((float)-0.32f);
        arm.setRotation(-0.32f, 0.0f, roll);
        arm.setPos((float)((double)side * 0.15 * 16.0 / 0.9375) - wristX * Mth.cos((float)roll) + dy * Mth.sin((float)roll), wristY - wristX * Mth.sin((float)roll) - dy * Mth.cos((float)roll), -5.12f - 10.0f * Mth.sin((float)-0.32f));
        CasualLocomotionPlayerAnimator.applyLimbBend(arm, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(sleeve, 0.0f, 0.0f);
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void heldHands(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getCameraEntity() != mc.player) {
            return;
        }
        CarryTransition transition = StretcherAnimation.transitionFor((Player)mc.player);
        if (transition != null && mc.player.getId() == transition.medicId) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                float zRoll;
                float xPitch;
                float z;
                float y;
                float u = transition.progress((Level)mc.level, event.getPartialTick());
                if (transition.isPickup()) {
                    float reach = StretcherAnimation.smooth(u / 0.45f);
                    float rise = StretcherAnimation.pickupLiftArc(u);
                    y = Mth.lerp((float)rise, (float)-0.86f, (float)-0.61f) - 0.35f * (1.0f - reach);
                    z = Mth.lerp((float)rise, (float)-0.66f, (float)-0.43f);
                    xPitch = Mth.lerp((float)rise, (float)-80.0f, (float)-58.0f);
                    zRoll = Mth.lerp((float)rise, (float)10.0f, (float)20.0f);
                } else {
                    float transfer = StretcherAnimation.placeTransfer(u);
                    float retract = StretcherAnimation.placeRetract(u);
                    y = Mth.lerp((float)transfer, (float)-0.61f, (float)-0.76f) - 0.45f * retract;
                    z = Mth.lerp((float)transfer, (float)-0.43f, (float)-0.72f);
                    xPitch = Mth.lerp((float)transfer, (float)-58.0f, (float)-82.0f);
                    zRoll = Mth.lerp((float)transfer, (float)20.0f, (float)12.0f);
                }
                StretcherAnimation.renderFirstPersonCarryArms(event.getPoseStack(), event.getMultiBufferSource(), (AbstractClientPlayer)mc.player, y, z, zRoll, xPitch, event.getPackedLight());
            }
            return;
        }
        if (MedicalTransport.carryingPatient((Player)mc.player)) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                StretcherAnimation.renderFirstPersonCarryArms(event.getPoseStack(), event.getMultiBufferSource(), (AbstractClientPlayer)mc.player, -0.61f, -0.43f, 20.0f, -58.0f, event.getPackedLight());
            }
            return;
        }
        StretcherEntity cart = StretcherAnimation.nearby((Player)mc.player);
        if (cart != null && mc.player.getUUID().equals(cart.handle())) {
            event.setCanceled(true);
        }
    }

    private static void renderFirstPersonCarryArms(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, float y, float z, float zRollDeg, float xPitchDeg, int light) {
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate((double)side * 0.32, (double)y, (double)z);
            pose.mulPose(Axis.ZP.rotationDegrees((float)side * zRollDeg));
            pose.mulPose(Axis.XP.rotationDegrees(xPitchDeg));
            RadioPresentation.arm(pose, buffers, player, side > 0, 0.55f, light);
            pose.popPose();
        }
    }

    static void firstPersonGrip(Player holder, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (holder != mc.player || mc.getCameraEntity() != holder || !mc.options.getCameraType().isFirstPerson() || holder.isInvisible() || mc.options.hideGui) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate((double)side * 0.15, 0.53475, -1.1722499999999998);
            pose.mulPose(Axis.XP.rotationDegrees(180.0f));
            pose.mulPose(Axis.ZP.rotation((float)side * 0.35f));
            pose.mulPose(Axis.XP.rotation(-0.32f));
            pose.scale(0.9375f, 0.9375f, 0.9375f);
            RadioPresentation.arm(pose, buffers, (AbstractClientPlayer)mc.player, side < 0, 0.0f, light);
            pose.popPose();
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp((float)t, (float)0.0f, (float)1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public record CarryTransition(S2C_MedicalCarryTransition.Phase phase, int medicId, int patientId, int cartId, long startTick, int durationTicks) {
        public boolean isPickup() {
            return this.phase == S2C_MedicalCarryTransition.Phase.PICKUP;
        }

        public boolean isPlace() {
            return this.phase == S2C_MedicalCarryTransition.Phase.PLACE;
        }

        public float progress(Level level, float partial) {
            return Mth.clamp((float)(((float)(level.getGameTime() - this.startTick) + partial) / (float)this.durationTicks), (float)0.0f, (float)1.0f);
        }

        public Player medic(Level level) {
            Player m;
            Entity entity;
            return level != null && (entity = level.getEntity(this.medicId)) instanceof Player ? (m = (Player)entity) : null;
        }

        public StretcherEntity cart(Level level) {
            StretcherEntity s;
            Entity entity;
            return level != null && this.cartId >= 0 && (entity = level.getEntity(this.cartId)) instanceof StretcherEntity ? (s = (StretcherEntity)entity) : null;
        }
    }
}
