package ro.solarstudios.flowcity.fvehicle.client.audio;

import ro.solarstudios.flowcity.fvehicle.audio.SportExhaustProfile;
import ro.solarstudios.flowcity.fvehicle.audio.SportExhaustSimulator;
import ro.solarstudios.flowcity.fvehicle.client.VehicleHelper;
import ro.solarstudios.flowcity.fvehicle.client.audio.SportExhaustLayerSound;
import ro.solarstudios.flowcity.fvehicle.client.audio.SportExhaustOneShotSound;
import ro.solarstudios.flowcity.fvehicle.entity.EngineTier;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.FORGE, value={Dist.CLIENT})
public final class SportExhaustController {
    private static final double HEARING_RADIUS = 56.0;
    private static final double HEARING_RADIUS_SQR = 3136.0;
    private static final Map<Integer, ExhaustRig> ACTIVE_RIGS = new HashMap<Integer, ExhaustRig>();

    private SportExhaustController() {
    }

    public static void ensureVehicleActive(PoweredVehicleEntity vehicle) {
        SportExhaustProfile profile = vehicle.getSportExhaustProfile();
        if (profile == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            ExhaustRig rig = ACTIVE_RIGS.computeIfAbsent(vehicle.getId(), id -> new ExhaustRig(vehicle, profile));
            rig.tick(mc);
            return;
        }
    }

    public static void stopAll() {
        Minecraft mc = Minecraft.getInstance();
        SoundManager soundManager = mc.getSoundManager();
        Iterator<ExhaustRig> iterator = ACTIVE_RIGS.values().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                ACTIVE_RIGS.clear();
                return;
            }
            ExhaustRig rig = iterator.next();
            rig.stop(soundManager);
        }
    }

    public static Vec3 computeTailpipeWorldPosition(PoweredVehicleEntity vehicle, SportExhaustProfile profile) {
        Vec3 localOffset = profile.getExhaustLocalOffset();
        Vec3 rotated = localOffset.yRot(-vehicle.getModifiedRotationYaw() * ((float)Math.PI / 180));
        return vehicle.position().add(rotated);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            if (!ACTIVE_RIGS.isEmpty()) {
                SportExhaustController.stopAll();
            }
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        LocalPlayer camera = mc.cameraEntity != null ? mc.cameraEntity : player;
        AABB searchBox = camera.getBoundingBox().inflate(56.0);
        var nearby = level.getEntitiesOfClass(PoweredVehicleEntity.class, searchBox, v -> v.isAlive() && v.getSportExhaustProfile() != null && v.isEnginePowered() && v.getControllingPassenger() != null);
        for (PoweredVehicleEntity vehicle : (Iterable<PoweredVehicleEntity>)(Iterable)nearby) {
            ACTIVE_RIGS.computeIfAbsent(vehicle.getId(), id -> new ExhaustRig(vehicle, vehicle.getSportExhaustProfile()));
        }
        SoundManager soundManager = mc.getSoundManager();
        Iterator<Map.Entry<Integer, ExhaustRig>> it = ACTIVE_RIGS.entrySet().iterator();
        while (it.hasNext()) {
            ExhaustRig rig = it.next().getValue();
            if (rig.tick(mc)) continue;
            rig.stop(soundManager);
            it.remove();
        }
        return;
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SportExhaustController.stopAll();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            SportExhaustController.stopAll();
        }
    }

    private static final class ExhaustRig {
        private final WeakReference<PoweredVehicleEntity> vehicleRef;
        private final SportExhaustProfile profile;
        private final SportExhaustSimulator simulator;
        private final RandomSource random = RandomSource.create();
        private SportExhaustLayerSound idleSound;
        private SportExhaustLayerSound lowMidSound;
        private SportExhaustLayerSound highMidSound;
        private SportExhaustLayerSound highSound;
        private boolean currentRiderMode;
        private long lastTickedGameTime = Long.MIN_VALUE;

        ExhaustRig(PoweredVehicleEntity vehicle, SportExhaustProfile profile) {
            this.vehicleRef = new WeakReference<PoweredVehicleEntity>(vehicle);
            this.profile = profile;
            this.simulator = new SportExhaustSimulator(profile);
        }

        boolean tick(Minecraft mc) {
            HondaCbrRrEntity cbr;
            MotorcycleEntity moto;
            LivingEntity living;
            LocalPlayer camera;
            PoweredVehicleEntity vehicle = (PoweredVehicleEntity)this.vehicleRef.get();
            LocalPlayer localPlayer = mc.player;
            if (vehicle == null || !vehicle.isAlive() || vehicle.isRemoved() || localPlayer == null) {
                return false;
            }
            Object object = camera = mc.cameraEntity != null ? mc.cameraEntity : localPlayer;
            if (vehicle.distanceToSqr((Entity)camera) > 3136.0) {
                return false;
            }
            if (mc.level != null) {
                long gameTime = mc.level.getGameTime();
                if (gameTime == this.lastTickedGameTime) {
                    return true;
                }
                this.lastTickedGameTime = gameTime;
            }
            LivingEntity driver = vehicle.getControllingPassenger();
            boolean hasDriver = driver instanceof Player;
            boolean enginePowered = vehicle.isEnginePowered();
            PoweredVehicleEntity.AccelerationDirection accel = driver instanceof LivingEntity && (living = driver).equals(localPlayer) ? VehicleHelper.getAccelerationDirection(living) : vehicle.getAcceleration();
            boolean throttleForward = accel == PoweredVehicleEntity.AccelerationDirection.FORWARD;
            boolean brakingOrReverse = accel == PoweredVehicleEntity.AccelerationDirection.REVERSE;
            boolean onPaddockStands = vehicle instanceof MotorcycleEntity && (moto = (MotorcycleEntity)vehicle).isOnPaddockStands();
            boolean stationaryRevving = accel == PoweredVehicleEntity.AccelerationDirection.CHARGING || onPaddockStands && throttleForward;
            boolean aggressiveTier = vehicle instanceof HondaCbrRrEntity && (cbr = (HondaCbrRrEntity)vehicle).hasNetheriteSmallEngine() || vehicle.getEngineTier().map(tier -> tier == EngineTier.NETHERITE).orElse(false) != false;
            SportExhaustSimulator.StepResult result = this.simulator.step(new SportExhaustSimulator.Input(enginePowered, hasDriver, vehicle.getSpeed(), vehicle.getActualMaxSpeed(), throttleForward, brakingOrReverse, stationaryRevving, aggressiveTier, this.random.nextFloat()));
            SoundManager soundManager = mc.getSoundManager();
            if (!result.active()) {
                this.stopLoops(soundManager);
                return hasDriver;
            }
            boolean riderMode = vehicle.hasPassenger((Entity)localPlayer);
            this.ensureLoops(vehicle, soundManager, riderMode);
            float master = riderMode ? this.profile.getRiderMasterVolume() : this.profile.getBystanderMasterVolume();
            this.idleSound.applyState(result.idleVolume() * master, result.idlePitch());
            this.lowMidSound.applyState(result.lowMidVolume() * master, result.lowMidPitch());
            this.highMidSound.applyState(result.highMidVolume() * master, result.highMidPitch());
            this.highSound.applyState(result.highVolume() * master, result.highPitch());
            if (result.triggerStart()) {
                this.playOneShot(vehicle, soundManager, this.profile.getStartSound(), riderMode, 0.9f * master, 1.0f);
            }
            if (result.triggerShift()) {
                this.playOneShot(vehicle, soundManager, this.profile.getShiftSound(), riderMode, result.shiftVolume() * master, result.shiftPitch());
            }
            if (result.triggerDecelPop()) {
                this.playOneShot(vehicle, soundManager, this.profile.getDecelPopSound(), riderMode, result.decelPopVolume() * master, result.decelPopPitch());
            }
            return true;
        }

        private void ensureLoops(PoweredVehicleEntity vehicle, SoundManager soundManager, boolean riderMode) {
            if (this.idleSound != null && this.currentRiderMode != riderMode) {
                this.stopLoops(soundManager);
            }
            this.currentRiderMode = riderMode;
            if (ExhaustRig.isInactive(this.idleSound, soundManager)) {
                this.idleSound = new SportExhaustLayerSound(vehicle, this.profile, this.profile.getIdleSound(), riderMode);
                soundManager.play((SoundInstance)this.idleSound);
            }
            if (ExhaustRig.isInactive(this.lowMidSound, soundManager)) {
                this.lowMidSound = new SportExhaustLayerSound(vehicle, this.profile, this.profile.getLowMidSound(), riderMode);
                soundManager.play((SoundInstance)this.lowMidSound);
            }
            if (ExhaustRig.isInactive(this.highMidSound, soundManager)) {
                this.highMidSound = new SportExhaustLayerSound(vehicle, this.profile, this.profile.getHighMidSound(), riderMode);
                soundManager.play((SoundInstance)this.highMidSound);
            }
            if (ExhaustRig.isInactive(this.highSound, soundManager)) {
                this.highSound = new SportExhaustLayerSound(vehicle, this.profile, this.profile.getHighSound(), riderMode);
                soundManager.play((SoundInstance)this.highSound);
            }
        }

        private static boolean isInactive(SportExhaustLayerSound sound, SoundManager soundManager) {
            return sound == null || sound.isStopped() || !soundManager.isActive((SoundInstance)sound);
        }

        private void playOneShot(PoweredVehicleEntity vehicle, SoundManager soundManager, SoundEvent soundEvent, boolean riderMode, float volume, float pitch) {
            if (volume <= 0.005f) {
                return;
            }
            soundManager.play((SoundInstance)new SportExhaustOneShotSound(vehicle, this.profile, soundEvent, riderMode, volume, pitch));
        }

        private void stopLoops(SoundManager soundManager) {
            if (this.idleSound != null) {
                this.idleSound.stopNow();
                soundManager.stop((SoundInstance)this.idleSound);
                this.idleSound = null;
            }
            if (this.lowMidSound != null) {
                this.lowMidSound.stopNow();
                soundManager.stop((SoundInstance)this.lowMidSound);
                this.lowMidSound = null;
            }
            if (this.highMidSound != null) {
                this.highMidSound.stopNow();
                soundManager.stop((SoundInstance)this.highMidSound);
                this.highMidSound = null;
            }
            if (this.highSound != null) {
                this.highSound.stopNow();
                soundManager.stop((SoundInstance)this.highSound);
                this.highSound = null;
            }
        }

        void stop(SoundManager soundManager) {
            this.stopLoops(soundManager);
            this.simulator.reset();
        }
    }
}
