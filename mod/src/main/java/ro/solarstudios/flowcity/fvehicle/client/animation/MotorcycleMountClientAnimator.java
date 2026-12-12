package ro.solarstudios.flowcity.fvehicle.client.animation;

import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.KawasakiZ900Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.MotorcycleMountKinematics;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_MotorcycleMountAnimPacket;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.FORGE, value={Dist.CLIENT})
public final class MotorcycleMountClientAnimator {
    private static final Map<Integer, ActiveSequence> ACTIVE_BY_PLAYER = new ConcurrentHashMap<Integer, ActiveSequence>();

    private MotorcycleMountClientAnimator() {
    }

    public static void handleAnimPacket(S2C_MotorcycleMountAnimPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || packet == null) {
            return;
        }
        if (packet.mode() == 0) {
            ACTIVE_BY_PLAYER.remove(packet.actorEntityId());
            return;
        }
        if (packet.mode() == 3) {
            PoweredVehicleEntity powered;
            Entity entity;
            ACTIVE_BY_PLAYER.computeIfPresent(packet.actorEntityId(), (id, existing) -> existing.withServerCompleted());
            if (mc.player != null && packet.actorEntityId() == mc.player.getId() && (entity = level.getEntity(packet.vehicleEntityId())) instanceof PoweredVehicleEntity && (powered = (PoweredVehicleEntity)entity).getControllingPassenger() == mc.player) {
                powered.setAcceleration(PoweredVehicleEntity.AccelerationDirection.NONE);
                powered.setTurnDirection(PoweredVehicleEntity.TurnDirection.FORWARD);
                powered.setPower(0.0f);
            }
            return;
        }
        if (packet.mode() != 4 && packet.durationTicks() <= 0) {
            ACTIVE_BY_PLAYER.remove(packet.actorEntityId());
            return;
        }
        float sub = Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f);
        ActiveSequence seq = new ActiveSequence(packet.actorEntityId(), packet.vehicleEntityId(), packet.mode(), packet.seatIndex(), packet.sideSign(), level.getGameTime(), sub, packet.durationTicks(), packet.targetLocalLeft(), packet.targetLocalUp(), packet.targetLocalFwd(), false);
        ACTIVE_BY_PLAYER.put(packet.actorEntityId(), seq);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            ACTIVE_BY_PLAYER.clear();
            return;
        }
        long gameTime = level.getGameTime();
        Iterator<Map.Entry<Integer, ActiveSequence>> it = ACTIVE_BY_PLAYER.entrySet().iterator();
        while (it.hasNext()) {
            ActiveSequence seq = it.next().getValue();
            float elapsed = (float)(gameTime - seq.startGameTime()) - seq.startSubTick();
            Entity vehicle = level.getEntity(seq.vehicleEntityId());
            Entity actor = level.getEntity(seq.actorEntityId());
            float maxWait = seq.mode() == 4 ? 80.0f : (seq.mode() == 2 ? (float)seq.durationTicks() + 10.0f : (float)seq.durationTicks() + 2.0f);
            if (!(elapsed > maxWait) && vehicle != null && vehicle.isAlive() && actor != null && actor.isAlive() && (!(elapsed > 3.0f) || actor.getVehicle() == vehicle)) continue;
            it.remove();
        }
        return;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            ACTIVE_BY_PLAYER.clear();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE_BY_PLAYER.clear();
    }

    @Nullable
    public static ActiveSequence findActiveVisual(@Nullable Player player, float partialTick) {
        ActiveSequence seq;
        ClientLevel level;
        block11: {
            block9: {
                block10: {
                    block8: {
                        Level level2;
                        if (player == null || !((level2 = player.level()) instanceof ClientLevel)) break block8;
                        level = (ClientLevel)level2;
                        seq = ACTIVE_BY_PLAYER.get(player.getId());
                        if (seq == null) break block9;
                        break block10;
                    }
                    return null;
                }
                if (seq.mode() != 4) break block11;
            }
            return null;
        }
        float elapsed = MotorcycleMountClientAnimator.computeElapsedTicks(level, seq, partialTick);
        if (elapsed < 0.0f) {
            return null;
        }
        if (seq.mode() == 2) {
            if (player.getVehicle() != null && !(elapsed > (float)seq.durationTicks() + 10.0f)) {
                return seq;
            }
            return null;
        }
        if (seq.serverCompleted() && elapsed >= (float)seq.durationTicks() - 1.0f) {
            return null;
        }
        if (elapsed >= (float)seq.durationTicks()) {
            return null;
        }
        return seq;
    }

    public static boolean isPlayerInputLocked(@Nullable Player player) {
        ActiveSequence seq;
        ClientLevel level;
        block7: {
            block5: {
                block6: {
                    block4: {
                        Level level2;
                        if (player == null || !((level2 = player.level()) instanceof ClientLevel)) break block4;
                        level = (ClientLevel)level2;
                        seq = ACTIVE_BY_PLAYER.get(player.getId());
                        if (seq == null) break block5;
                        break block6;
                    }
                    return false;
                }
                if (!seq.serverCompleted()) break block7;
            }
            return false;
        }
        if (seq.mode() == 4) {
            return player.getVehicle() != null;
        }
        float elapsed = MotorcycleMountClientAnimator.computeElapsedTicks(level, seq, Minecraft.getInstance().getFrameTime());
        return elapsed >= 0.0f && elapsed <= (float)seq.durationTicks() + 2.0f;
    }

    public static boolean isDriverLocked(@Nullable MotorcycleEntity bike) {
        ClientLevel level;
        block5: {
            LivingEntity driver;
            block6: {
                block4: {
                    Level level2;
                    if (bike == null || !((level2 = bike.level()) instanceof ClientLevel)) break block4;
                    level = (ClientLevel)level2;
                    driver = bike.getControllingPassenger();
                    if (!(driver instanceof Player)) break block5;
                    break block6;
                }
                return false;
            }
            Player player = (Player)driver;
            if (MotorcycleMountClientAnimator.isPlayerInputLocked(player)) {
                return true;
            }
        }
        float pt = Minecraft.getInstance().getFrameTime();
        Iterator<ActiveSequence> iterator = ACTIVE_BY_PLAYER.values().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                return false;
            }
            ActiveSequence seq = iterator.next();
            if (seq.vehicleEntityId() != bike.getId() || seq.seatIndex() != 0 || seq.serverCompleted()) continue;
            if (seq.mode() == 4) {
                return true;
            }
            float elapsed = MotorcycleMountClientAnimator.computeElapsedTicks(level, seq, pt);
            if (elapsed >= 0.0f && elapsed <= (float)seq.durationTicks() + 2.0f) break;
        }
        return true;
    }

    public static boolean isLocalDriverLocked(@Nullable Entity entity) {
        MotorcycleEntity bike;
        if (!(entity instanceof LocalPlayer)) {
            return false;
        }
        LocalPlayer player = (LocalPlayer)entity;
        Entity entity2 = player.getVehicle();
        if (!(entity2 instanceof MotorcycleEntity) || !(bike = (MotorcycleEntity)entity2).supportsMountDismountAnimation()) {
            return false;
        }
        return MotorcycleMountClientAnimator.isPlayerInputLocked((Player)player) && bike.getControllingPassenger() == player;
    }

    @Nullable
    public static MotorcycleMountKinematics.MountFrame sampleFrameForRider(@Nullable MotorcycleEntity bike, @Nullable Player player, float partialTick, float seatLocalLeft, float seatLocalUp, float seatLocalFwd, boolean slim, KawasakiZ900Kinematics.Posture posture, KawasakiZ900Kinematics.RiderPose targetPose) {
        ActiveSequence seq;
        ClientLevel level;
        block5: {
            block3: {
                block4: {
                    block2: {
                        Level level2;
                        if (bike == null || player == null || !((level2 = bike.level()) instanceof ClientLevel)) break block2;
                        level = (ClientLevel)level2;
                        seq = MotorcycleMountClientAnimator.findActiveVisual(player, partialTick);
                        if (seq == null) break block3;
                        break block4;
                    }
                    return null;
                }
                if (seq.vehicleEntityId() == bike.getId()) break block5;
            }
            return null;
        }
        float u = MotorcycleMountClientAnimator.getSequenceProgress(seq, level, partialTick);
        boolean mounting = seq.mode() == 1;
        boolean hasDriver = bike.getControllingPassenger() != null && bike.getControllingPassenger() != player;
        float baseKickstand = bike.isKickstandDown() && !bike.isOnPaddockStands() ? 1.0f : 0.0f;
        return MotorcycleMountKinematics.evaluate(mounting, seq.seatIndex(), seq.sideSign(), u, baseKickstand, seq.targetLocalLeft(), seq.targetLocalUp(), seq.targetLocalFwd(), seatLocalLeft, seatLocalUp, seatLocalFwd, slim, hasDriver, posture, targetPose);
    }

    public static BikeBodyVisuals sampleBikeBodyVisuals(@Nullable MotorcycleEntity bike, float partialTick) {
        float u;
        ClientLevel level;
        block10: {
            block8: {
                block9: {
                    block7: {
                        Level level2;
                        if (bike == null || !bike.supportsMountDismountAnimation() || !((level2 = bike.level()) instanceof ClientLevel)) break block7;
                        level = (ClientLevel)level2;
                        if (bike.isOnPaddockStands()) break block8;
                        break block9;
                    }
                    return BikeBodyVisuals.NONE;
                }
                if (!bike.isPaddockStandAnimating()) break block10;
            }
            return BikeBodyVisuals.NONE;
        }
        float baseKickstand = bike.isKickstandDown() ? 1.0f : 0.0f;
        KawasakiZ900Kinematics.Posture posture = bike instanceof HondaCbrRrEntity ? KawasakiZ900Kinematics.Posture.SUPERSPORT : KawasakiZ900Kinematics.Posture.STREET;
        KawasakiZ900Kinematics.RiderPose dummy = KawasakiZ900Kinematics.evaluateDriverPose(false, 0.0f, 0.0f, 0.0f, 1.0f, posture);
        ActiveSequence driverSeq = null;
        ActiveSequence passengerSeq = null;
        for (ActiveSequence seq : ACTIVE_BY_PLAYER.values()) {
            float elapsed;
            if (seq.vehicleEntityId() != bike.getId() || seq.mode() == 4 || (elapsed = MotorcycleMountClientAnimator.computeElapsedTicks(level, seq, partialTick)) < 0.0f || seq.mode() != 2 && elapsed >= (float)seq.durationTicks() || seq.mode() == 2 && elapsed > (float)seq.durationTicks() + 10.0f) continue;
            if (seq.seatIndex() == 0) {
                driverSeq = seq;
                continue;
            }
            passengerSeq = seq;
        }
        float leanLeftDeg = 8.5f * baseKickstand;
        float dipBlocks = 0.0f;
        float kickstandDeploy = baseKickstand;
        if (driverSeq != null) {
            u = MotorcycleMountClientAnimator.getSequenceProgress(driverSeq, level, partialTick);
            MotorcycleMountKinematics.MountFrame frame = MotorcycleMountKinematics.evaluate(driverSeq.mode() == 1, 0, driverSeq.sideSign(), u, baseKickstand, driverSeq.targetLocalLeft(), driverSeq.targetLocalUp(), driverSeq.targetLocalFwd(), 0.0f, 0.4f, -0.3f, false, false, posture, dummy);
            leanLeftDeg = frame.bikeLeanLeftDeg();
            dipBlocks = frame.bikeSuspensionDipBlocks();
            kickstandDeploy = frame.kickstandDeploy();
        }
        if (passengerSeq != null) {
            u = MotorcycleMountClientAnimator.getSequenceProgress(passengerSeq, level, partialTick);
            MotorcycleMountKinematics.MountFrame pFrame = MotorcycleMountKinematics.evaluate(passengerSeq.mode() == 1, 1, passengerSeq.sideSign(), u, kickstandDeploy, passengerSeq.targetLocalLeft(), passengerSeq.targetLocalUp(), passengerSeq.targetLocalFwd(), 0.0f, 0.5f, -0.8f, false, false, posture, dummy);
            leanLeftDeg += (pFrame.bikeLeanLeftDeg() - 8.5f * kickstandDeploy) * 0.72f;
            dipBlocks = Math.max(dipBlocks, pFrame.bikeSuspensionDipBlocks() * 0.72f);
        }
        return new BikeBodyVisuals(Mth.clamp((float)leanLeftDeg, (float)-12.0f, (float)12.0f), Mth.clamp((float)dipBlocks, (float)0.0f, (float)0.045f), Mth.clamp((float)kickstandDeploy, (float)0.0f, (float)1.0f));
    }

    public static double getFirstPersonCameraDipBlocks(@Nullable Player player, float partialTick) {
        KawasakiZ900Kinematics.Posture posture;
        float u;
        ActiveSequence seq;
        MotorcycleEntity bike;
        block5: {
            block3: {
                block4: {
                    block1: {
                        Level level;
                        block2: {
                            block0: {
                                Entity entity;
                                if (player == null || !((entity = player.getVehicle()) instanceof MotorcycleEntity)) break block0;
                                bike = (MotorcycleEntity)entity;
                                seq = MotorcycleMountClientAnimator.findActiveVisual(player, partialTick);
                                if (seq == null) break block1;
                                break block2;
                            }
                            return 0.0;
                        }
                        if (seq.vehicleEntityId() != bike.getId() || !((level = player.level()) instanceof ClientLevel)) break block1;
                        ClientLevel level2 = (ClientLevel)level;
                        u = MotorcycleMountClientAnimator.getSequenceProgress(seq, level2, partialTick);
                        if (!(bike instanceof HondaCbrRrEntity)) break block3;
                        break block4;
                    }
                    return 0.0;
                }
                posture = KawasakiZ900Kinematics.Posture.SUPERSPORT;
                break block5;
            }
            posture = KawasakiZ900Kinematics.Posture.STREET;
        }
        KawasakiZ900Kinematics.Posture posture2 = posture;
        KawasakiZ900Kinematics.RiderPose dummy = KawasakiZ900Kinematics.evaluateDriverPose(false, 0.0f, 0.0f, 0.0f, 1.0f, posture2);
        float baseKickstand = bike.isKickstandDown() && !bike.isOnPaddockStands() ? 1.0f : 0.0f;
        MotorcycleMountKinematics.MountFrame frame = MotorcycleMountKinematics.evaluate(seq.mode() == 1, seq.seatIndex(), seq.sideSign(), u, baseKickstand, seq.targetLocalLeft(), seq.targetLocalUp(), seq.targetLocalFwd(), 0.0f, 0.4f, -0.3f, false, false, posture2, dummy);
        return frame.firstPersonCameraDipBlocks();
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof LocalPlayer)) {
            return;
        }
        LocalPlayer player2 = (LocalPlayer)player;
        if (MotorcycleMountClientAnimator.isPlayerInputLocked((Player)player2)) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0f;
            input.leftImpulse = 0.0f;
            input.jumping = false;
            input.shiftKeyDown = false;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            player2.setSprinting(false);
            return;
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        KawasakiZ900Kinematics.Posture posture;
        float u;
        ActiveSequence seq;
        MotorcycleEntity bike;
        block5: {
            block3: {
                block4: {
                    block2: {
                        Level level;
                        Minecraft mc = Minecraft.getInstance();
                        LocalPlayer player = mc.player;
                        if (player == null || mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
                            return;
                        }
                        Entity entity = player.getVehicle();
                        if (!(entity instanceof MotorcycleEntity)) {
                            return;
                        }
                        bike = (MotorcycleEntity)entity;
                        float pt = (float)event.getPartialTick();
                        seq = MotorcycleMountClientAnimator.findActiveVisual((Player)player, pt);
                        if (seq == null || seq.vehicleEntityId() != bike.getId() || !((level = player.level()) instanceof ClientLevel)) break block2;
                        ClientLevel level2 = (ClientLevel)level;
                        u = MotorcycleMountClientAnimator.getSequenceProgress(seq, level2, pt);
                        if (!(bike instanceof HondaCbrRrEntity)) break block3;
                        break block4;
                    }
                    return;
                }
                posture = KawasakiZ900Kinematics.Posture.SUPERSPORT;
                break block5;
            }
            posture = KawasakiZ900Kinematics.Posture.STREET;
        }
        KawasakiZ900Kinematics.Posture posture2 = posture;
        KawasakiZ900Kinematics.RiderPose dummy = KawasakiZ900Kinematics.evaluateDriverPose(false, 0.0f, 0.0f, 0.0f, 1.0f, posture2);
        float baseKickstand = bike.isKickstandDown() && !bike.isOnPaddockStands() ? 1.0f : 0.0f;
        MotorcycleMountKinematics.MountFrame frame = MotorcycleMountKinematics.evaluate(seq.mode() == 1, seq.seatIndex(), seq.sideSign(), u, baseKickstand, seq.targetLocalLeft(), seq.targetLocalUp(), seq.targetLocalFwd(), 0.0f, 0.4f, -0.3f, false, false, posture2, dummy);
        event.setPitch(event.getPitch() + frame.firstPersonCameraPitchDeg());
        event.setRoll(event.getRoll() + frame.firstPersonCameraRollDeg());
    }

    private static float getSequenceProgress(ActiveSequence seq, ClientLevel level, float partialTick) {
        float elapsed = MotorcycleMountClientAnimator.computeElapsedTicks(level, seq, partialTick);
        return Mth.clamp((float)(elapsed / Math.max(1.0f, (float)seq.durationTicks())), (float)0.0f, (float)1.0f);
    }

    private static float computeElapsedTicks(ClientLevel level, ActiveSequence seq, float partialTick) {
        return (float)(level.getGameTime() - seq.startGameTime()) + partialTick - seq.startSubTick();
    }

    public record ActiveSequence(int actorEntityId, int vehicleEntityId, byte mode, int seatIndex, int sideSign, long startGameTime, float startSubTick, int durationTicks, float targetLocalLeft, float targetLocalUp, float targetLocalFwd, boolean serverCompleted) {
        ActiveSequence withServerCompleted() {
            return new ActiveSequence(this.actorEntityId, this.vehicleEntityId, this.mode, this.seatIndex, this.sideSign, this.startGameTime, this.startSubTick, this.durationTicks, this.targetLocalLeft, this.targetLocalUp, this.targetLocalFwd, true);
        }
    }

    public record BikeBodyVisuals(float leanLeftDeg, float suspensionDipBlocks, float kickstandDeploy) {
        public static final BikeBodyVisuals NONE = new BikeBodyVisuals(0.0f, 0.0f, 0.0f);
    }
}
