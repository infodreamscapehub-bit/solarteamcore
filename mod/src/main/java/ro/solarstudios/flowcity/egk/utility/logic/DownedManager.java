package ro.solarstudios.flowcity.egk.utility.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.bankrobbery.BankRobberyLifecycle;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalDispatch;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_RoleplayPopup;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncCarryRelation;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncDownedState;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncInteractionState;

public class DownedManager {
    public static final UUID DOWNED_SPEED_MODIFIER_UUID = UUID.fromString("e574fb3a-fb5d-4090-b19b-6dbb72de396d");
    private static final Map<Integer, UUID> ACTIVE_HELP_INTERACTIONS = new ConcurrentHashMap<Integer, UUID>();
    private static final Map<Integer, Long> HELP_INTERACTION_START_TIMES = new ConcurrentHashMap<Integer, Long>();

    public static boolean isDowned(Player player) {
        if (player == null) {
            return false;
        }
        return player.getPersistentData().getBoolean("eutility.is_downed");
    }

    public static void down(ServerPlayer player) {
        if (DownedManager.isDowned((Player)player)) {
            return;
        }
        MedicalTransport.cancelTransitionFor(player);
        MedicalService.endShift(player);
        if (player.isPassenger() || player.getVehicle() != null) {
            Entity vehicle = player.getVehicle();
            player.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
            player.stopRiding();
            player.getPersistentData().remove("eutility.bypass_cuff_dismount");
            player.getPersistentData().remove("eutility.carrier_uuid");
            player.getPersistentData().putBoolean("eutility.is_carried", false);
            if (vehicle instanceof ServerPlayer) {
                ServerPlayer carrier = (ServerPlayer)vehicle;
                HandcuffManager.removeSpeedModifier(carrier);
                ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(carrier.getId(), player.getId(), false), (Entity)carrier);
            } else if (vehicle instanceof VehicleEntity) {
                VehicleEntity veh = (VehicleEntity)vehicle;
                veh.getSeatTracker().remove(player.getUUID());
            }
        }
        if (!player.getPassengers().isEmpty()) {
            for (Entity passenger : player.getPassengers()) {
                if (!(passenger instanceof ServerPlayer)) continue;
                ServerPlayer sPassenger = (ServerPlayer)passenger;
                sPassenger.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
                sPassenger.getPersistentData().remove("eutility.carrier_uuid");
                sPassenger.getPersistentData().putBoolean("eutility.is_carried", false);
                sPassenger.stopRiding();
                sPassenger.getPersistentData().remove("eutility.bypass_cuff_dismount");
                HandcuffManager.removeSpeedModifier(player);
                ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(player.getId(), sPassenger.getId(), false), (Entity)player);
                sPassenger.teleportTo(player.getX(), player.getY(), player.getZ());
            }
            player.ejectPassengers();
        }
        player.closeContainer();
        CompoundTag data = player.getPersistentData();
        data.putBoolean("eutility.is_downed", true);
        if (data.getLong("MedicalHitTick") != player.level().getGameTime()) {
            data.remove("MedicalConscious");
        }
        data.remove("MedicalAnchorX");
        data.putLong("MedicalFallTick", player.level().getGameTime());
        boolean medicsAvailable = MedicalService.availableOnlineMedics(player.server, player.getUUID()) > 0;
        int bleedoutSeconds = MedicalCare.downedBleedoutSeconds(medicsAvailable);
        int respawnThreshold = MedicalCare.earlyRespawnThresholdSeconds(bleedoutSeconds);
        data.putInt("eutility.bleedout_time", bleedoutSeconds);
        data.putInt("eutility.bleedout_max", bleedoutSeconds);
        data.putInt("eutility.bleedout_respawn_at", respawnThreshold);
        data.putFloat("eutility.downed_yaw", player.getYRot());
        data.putBoolean("eutility.is_stabilized", false);
        data.putInt("eutility.stabilization_time", 0);
        data.putBoolean("eutility.is_struggling", false);
        player.setForcedPose(Pose.SWIMMING);
        player.setHealth(1.0f);
        player.removeAllEffects();
        DownedManager.applySpeedModifier(player);
        ModNetwork.sendToAllTracking(new S2C_SyncDownedState(player), (Entity)player);
        boolean conscious = MedicalCare.conscious((Player)player);
        DownedManager.sendTitle(player, conscious ? "RANIT CONSTIENT" : "STARE CRITICA", conscious ? "Te poti tari si solicita ambulanta." : "Solicita ambulanta.", ChatFormatting.RED, ChatFormatting.YELLOW);
        DownedManager.disconnectPhone(player);
    }

    private static void clearDownedTags(CompoundTag data) {
        data.putBoolean("eutility.is_downed", false);
        data.remove("eutility.bleedout_time");
        data.remove("eutility.bleedout_max");
        data.remove("eutility.bleedout_respawn_at");
        data.remove("eutility.downed_yaw");
        data.remove("eutility.is_stabilized");
        data.remove("eutility.stabilization_time");
        data.remove("eutility.is_struggling");
    }

    public static void revive(ServerPlayer player, float health, boolean applyDebuffs) {
        if (!DownedManager.isDowned((Player)player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        MedicalTransport.release(player);
        DownedManager.clearDownedTags(data);
        player.setForcedPose(null);
        MedicalDispatch.outcome(player, applyDebuffs ? "Tratat la fata locului" : "Recuperat");
        player.setHealth(health);
        DownedManager.removeSpeedModifier(player);
        ModNetwork.sendToAllTracking(new S2C_SyncDownedState(player.getUUID(), false, 0.0f, 300, false), (Entity)player);
        DownedManager.sendTitle(player, "REVIVE REUSIT", "Te-ai trezit!", ChatFormatting.GREEN, ChatFormatting.YELLOW);
    }

    public static void clearDownedState(ServerPlayer player) {
        if (!DownedManager.isDowned((Player)player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        MedicalTransport.release(player);
        DownedManager.clearDownedTags(data);
        player.setForcedPose(null);
        DownedManager.removeSpeedModifier(player);
        ModNetwork.sendToAllTracking(new S2C_SyncDownedState(player.getUUID(), false, 0.0f, 300, false), (Entity)player);
    }

    public static void stabilize(ServerPlayer player, int seconds) {
        if (!DownedManager.isDowned((Player)player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        data.putBoolean("eutility.is_stabilized", true);
        data.putInt("eutility.stabilization_time", seconds);
        ModNetwork.sendToAllTracking(new S2C_SyncDownedState(player), (Entity)player);
        DownedManager.sendTitle(player, "STABILIZAT", "Sangerarea a fost oprita pentru " + seconds + " secunde", ChatFormatting.GREEN, ChatFormatting.YELLOW);
    }

    public static void tickDowned(ServerPlayer player) {
        boolean isStabilized;
        Player medic;
        Entity entity;
        if (!DownedManager.isDowned((Player)player)) {
            return;
        }
        if (!(!player.isPassenger() || MedicalTransport.supported((Player)player) || (entity = player.getVehicle()) instanceof Player && MedicalTransport.carryingPatient(medic = (Player)entity))) {
            player.stopRiding();
        }
        if (!player.getPassengers().isEmpty()) {
            player.ejectPassengers();
        }
        if (player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        CompoundTag data = player.getPersistentData();
        if (DownedManager.isBeingHelped(player.getId())) {
            data.putBoolean("eutility.is_struggling", false);
            player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
        }
        if (isStabilized = data.getBoolean("eutility.is_stabilized")) {
            int stabTime = data.getInt("eutility.stabilization_time");
            if (--stabTime <= 0) {
                data.putBoolean("eutility.is_stabilized", false);
                data.remove("eutility.stabilization_time");
                isStabilized = false;
                DownedManager.sendTitle(player, "SANGERARE RE-ACTIVATA", "Bandajul s-a desfacut!", ChatFormatting.RED, ChatFormatting.YELLOW);
            } else {
                data.putInt("eutility.stabilization_time", stabTime);
            }
        }
        if (!isStabilized) {
            int rate;
            int bleedout = data.getInt("eutility.bleedout_time");
            boolean struggling = data.getBoolean("eutility.is_struggling");
            rate = struggling ? 2 : 1;
            if ((bleedout -= rate) <= 0) {
                DownedManager.respawnToHospital(player);
                return;
            }
            data.putInt("eutility.bleedout_time", bleedout);
        }
        if (!isStabilized && player.getRandom().nextFloat() < 0.3f) {
            player.level().broadcastEntityEvent((Entity)player, (byte)2);
            Level struggling = player.level();
            if (struggling instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)struggling;
                double px = player.getX();
                double py = player.getY() + 0.2;
                double pz = player.getZ();
                BlockParticleOption particleOptions = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
                serverLevel.sendParticles((ParticleOptions)particleOptions, px, py, pz, 8, 0.25, 0.1, 0.25, 0.05);
            }
        }
        boolean beingHelped = DownedManager.isBeingHelped(player.getId());
        ModNetwork.sendToAllTracking(new S2C_SyncDownedState(player), (Entity)player);
    }

    public static void respawnToHospital(ServerPlayer player) {
        if (player == null) {
            return;
        }
        BankRobberyLifecycle.checkParticipantDeath(player);
        if (HandcuffManager.isHandcuffed((Player)player)) {
            HandcuffManager.uncuff(player);
        }
        MedicalDispatch.outcome(player, "Transfer de urgenta la spital");
        DownedManager.revive(player, 6.0f, false);
        HospitalManager.HospitalSpawn spawn = HospitalManager.getNearestHospital(player);
        if (spawn != null) {
            ResourceLocation dimLoc = new ResourceLocation(spawn.dimension);
            ResourceKey dimKey = ResourceKey.create((ResourceKey)Registries.DIMENSION, (ResourceLocation)dimLoc);
            ServerLevel destLevel = player.server.getLevel(dimKey);
            if (destLevel != null) {
                player.teleportTo(destLevel, spawn.x, spawn.y, spawn.z, spawn.yaw, 0.0f);
            } else {
                player.teleportTo(spawn.x, spawn.y, spawn.z);
                player.setYRot(spawn.yaw);
            }
        } else {
            BlockPos spawnPos = player.serverLevel().getSharedSpawnPos();
            player.teleportTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5);
        }
        player.containerMenu.broadcastChanges();
        DownedManager.sendTitle(player, "TRANSPORTAT LA SPITAL", "Ai fost transferat la spital pentru ingrijiri medicale!", ChatFormatting.RED, ChatFormatting.YELLOW);
    }

    public static void applySpeedModifier(ServerPlayer player) {
        AttributeInstance speedAttribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttribute != null && speedAttribute.getModifier(DOWNED_SPEED_MODIFIER_UUID) == null) {
            speedAttribute.addTransientModifier(new AttributeModifier(DOWNED_SPEED_MODIFIER_UUID, "eutility_downed_speed_penalty", MedicalCare.conscious((Player)player) ? -0.78 : -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    public static void removeSpeedModifier(ServerPlayer player) {
        AttributeInstance speedAttribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttribute != null) {
            speedAttribute.removeModifier(DOWNED_SPEED_MODIFIER_UUID);
        }
    }

    public static void sendTitle(ServerPlayer player, String titleText, String subtitleText, ChatFormatting titleColor, ChatFormatting subtitleColor) {
        if (player == null) {
            return;
        }
        MutableComponent titleComp = Component.literal((String)titleText).withStyle(titleColor != null ? titleColor : ChatFormatting.WHITE);
        MutableComponent subtitleComp = subtitleText != null ? Component.literal((String)subtitleText).withStyle(subtitleColor != null ? subtitleColor : ChatFormatting.GRAY) : null;
        ModNetwork.sendToPlayer(new S2C_RoleplayPopup((Component)titleComp, (Component)subtitleComp), player);
    }

    public static void cleanHelpInteractionsOnDisconnect(UUID playerUuid, int playerId) {
        DownedManager.cleanHelpInteractionsOnDisconnect(playerUuid, playerId, null);
    }

    public static void cleanHelpInteractionsOnDisconnect(UUID playerUuid, int playerId, MinecraftServer server) {
        DownedManager.stopHelpInteraction(playerId);
        for (Map.Entry<Integer, UUID> entry : ACTIVE_HELP_INTERACTIONS.entrySet()) {
            if (!entry.getValue().equals(playerUuid)) continue;
            int victimId = entry.getKey();
            DownedManager.stopHelpInteraction(victimId);
            if (server == null) continue;
            DownedManager.sendSyncInteractionToVictim(victimId, server, false);
        }
    }

    public static void checkHelpInteractionsTick(MinecraftServer server) {
        if (server == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Map.Entry<Integer, UUID> entry : ACTIVE_HELP_INTERACTIONS.entrySet()) {
            int victimId = entry.getKey();
            UUID helperUuid = entry.getValue();
            Long startTime = HELP_INTERACTION_START_TIMES.get(victimId);
            if (startTime != null && now - startTime > 30000L) {
                DownedManager.stopHelpInteraction(victimId);
                DownedManager.sendSyncInteractionToVictim(victimId, server, false);
                continue;
            }
            ServerPlayer helper = server.getPlayerList().getPlayer(helperUuid);
            if (helper == null) {
                DownedManager.stopHelpInteraction(victimId);
                DownedManager.sendSyncInteractionToVictim(victimId, server, false);
                continue;
            }
            Entity victim = helper.level().getEntity(victimId);
            if (victim != null && !(helper.distanceToSqr(victim) > 36.0)) continue;
            DownedManager.stopHelpInteraction(victimId);
            DownedManager.sendSyncInteractionToVictim(victimId, server, false);
        }
    }

    private static void sendSyncInteractionToVictim(int victimId, MinecraftServer server, boolean interacting) {
        if (server == null) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.getId() != victimId) continue;
            ModNetwork.sendToPlayer(new S2C_SyncInteractionState(interacting), p);
            break;
        }
    }

    public static boolean isBeingHelped(int victimId) {
        UUID interactor = ACTIVE_HELP_INTERACTIONS.get(victimId);
        if (interactor == null) {
            return false;
        }
        Long startTime = HELP_INTERACTION_START_TIMES.get(victimId);
        if (startTime != null && System.currentTimeMillis() - startTime > 30000L) {
            DownedManager.stopHelpInteraction(victimId);
            return false;
        }
        return true;
    }

    public static boolean isHelping(UUID helper) {
        for (Map.Entry<Integer, UUID> entry : List.copyOf(ACTIVE_HELP_INTERACTIONS.entrySet())) {
            if (!helper.equals(entry.getValue()) || !DownedManager.isBeingHelped(entry.getKey())) continue;
            return true;
        }
        return false;
    }

    public static boolean isHelpInteractor(int victimId, UUID playerUuid) {
        if (playerUuid == null) {
            return false;
        }
        if (!DownedManager.isBeingHelped(victimId)) {
            return false;
        }
        UUID interactor = ACTIVE_HELP_INTERACTIONS.get(victimId);
        return interactor != null && interactor.equals(playerUuid);
    }

    public static void startHelpInteraction(int victimId, UUID playerUuid) {
        ACTIVE_HELP_INTERACTIONS.put(victimId, playerUuid);
        HELP_INTERACTION_START_TIMES.put(victimId, System.currentTimeMillis());
    }

    public static void refreshHelpInteraction(int victimId) {
        if (ACTIVE_HELP_INTERACTIONS.containsKey(victimId)) {
            HELP_INTERACTION_START_TIMES.put(victimId, System.currentTimeMillis());
        }
    }

    public static long getHelpInteractionDuration(int victimId) {
        Long startTime = HELP_INTERACTION_START_TIMES.get(victimId);
        return startTime != null ? System.currentTimeMillis() - startTime : -1L;
    }

    public static void stopHelpInteraction(int victimId) {
        MedicalCare.clear(victimId);
        ACTIVE_HELP_INTERACTIONS.remove(victimId);
        HELP_INTERACTION_START_TIMES.remove(victimId);
    }

    public static void cleanup() {
        MedicalCare.clearAll();
        ACTIVE_HELP_INTERACTIONS.clear();
        HELP_INTERACTION_START_TIMES.clear();
    }

    private static void disconnectPhone(ServerPlayer player) {
        if (player == null) {
            return;
        }
        try {
            player.closeContainer();
            try {
                Class<?> callManagerClass = Class.forName("ro.solarstudios.flowcity.egk.phone.server.call.CallManager");
                Method hangupMethod = callManagerClass.getMethod("hangup", UUID.class);
                hangupMethod.invoke(null, player.getUUID());
            }
            catch (ClassNotFoundException callManagerClass) {
                // empty catch block
            }
            try {
                Class<?> voiceManagerClass = Class.forName("ro.solarstudios.flowcity.egk.phone.server.voice.VoiceManager");
                Method leaveEcordMethod = voiceManagerClass.getMethod("leaveEcordVoice", UUID.class);
                leaveEcordMethod.invoke(null, player.getUUID());
            }
            catch (ClassNotFoundException voiceManagerClass) {
                // empty catch block
            }
            try {
                Class<?> musicManagerClass = Class.forName("ro.solarstudios.flowcity.egk.phone.server.music.MusicManager");
                Method stopStreamingMethod = musicManagerClass.getMethod("stopStreaming", ServerPlayer.class);
                stopStreamingMethod.invoke(null, player);
            }
            catch (ClassNotFoundException musicManagerClass) {}
        }
        catch (Exception e) {
            EUtility.LOGGER.error("Failed to disconnect player phone on down", (Throwable)e);
        }
    }
}
