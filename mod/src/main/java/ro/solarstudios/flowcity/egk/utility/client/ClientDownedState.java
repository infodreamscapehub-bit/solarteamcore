package ro.solarstudios.flowcity.egk.utility.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public class ClientDownedState {
    public static final float GET_UP_TICKS = 15.0f;
    private static final Map<UUID, DownedInfo> DOWNED_PLAYERS = new HashMap<UUID, DownedInfo>();
    private static final Set<UUID> conscious = new HashSet<UUID>();
    private static final Map<UUID, Long> starts = new HashMap<UUID, Long>();
    private static final Map<UUID, Boolean> LAST_CONSCIOUS = new HashMap<UUID, Boolean>();
    private static final Map<UUID, ReviveTransition> REVIVE_TRANSITIONS = new HashMap<UUID, ReviveTransition>();

    public static void medicalPose(UUID id, boolean canCrawl, long start) {
        if (canCrawl) {
            conscious.add(id);
        } else {
            conscious.remove(id);
        }
        if (start >= 0L) {
            starts.put(id, start);
            LAST_CONSCIOUS.put(id, canCrawl);
        } else {
            starts.remove(id);
        }
    }

    public static boolean conscious(UUID id) {
        return conscious.contains(id);
    }

    public static long fallTick(UUID id) {
        return starts.getOrDefault(id, 0L);
    }

    public static void clear() {
        conscious.clear();
        starts.clear();
        LAST_CONSCIOUS.clear();
        REVIVE_TRANSITIONS.clear();
        DOWNED_PLAYERS.clear();
    }

    public static void setDowned(UUID uuid, boolean downed, float yaw) {
        ClientDownedState.setDowned(uuid, downed, yaw, 300, false, false);
    }

    public static void setDowned(UUID uuid, boolean downed, float yaw, int bleedoutTime, boolean stabilized) {
        ClientDownedState.setDowned(uuid, downed, yaw, bleedoutTime, stabilized, false);
    }

    public static void setDowned(UUID uuid, boolean downed, float yaw, int bleedoutTime, boolean stabilized, boolean beingHelped) {
        ClientDownedState.setDowned(uuid, downed, yaw, bleedoutTime, Math.max(300, bleedoutTime), 120, stabilized, beingHelped);
    }

    public static void setDowned(UUID uuid, boolean downed, float yaw, int bleedoutTime, int maxBleedoutTime, int respawnThreshold, boolean stabilized, boolean beingHelped) {
        if (downed) {
            REVIVE_TRANSITIONS.remove(uuid);
            DOWNED_PLAYERS.put(uuid, new DownedInfo(yaw, bleedoutTime, maxBleedoutTime, respawnThreshold, stabilized, beingHelped));
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && mc.player.getUUID().equals(uuid) && mc.screen != null && mc.screen.getClass().getName().equals("ro.solarstudios.flowcity.egk.phone.client.screen.PhoneScreen")) {
                    mc.setScreen(null);
                }
            }
            catch (Exception mc) {}
        } else {
            DownedInfo removed = DOWNED_PLAYERS.remove(uuid);
            if (removed != null) {
                try {
                    Player p;
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.level != null && (p = mc.level.getPlayerByUUID(uuid)) != null && p.isAlive() && !p.isDeadOrDying() && !p.isPassenger() && !p.isSpectator()) {
                        boolean wasSupine = LAST_CONSCIOUS.getOrDefault(uuid, false) == false;
                        REVIVE_TRANSITIONS.put(uuid, new ReviveTransition(mc.level.getGameTime(), wasSupine, p.getX(), p.getY(), p.getZ()));
                    }
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
            LAST_CONSCIOUS.remove(uuid);
        }
    }

    public static float getUpProgress(Player player, float partialTick) {
        if (player == null || player.level() == null) {
            return -1.0f;
        }
        UUID uuid = player.getUUID();
        if (ClientDownedState.isDowned(uuid)) {
            REVIVE_TRANSITIONS.remove(uuid);
            return -1.0f;
        }
        ReviveTransition transition = REVIVE_TRANSITIONS.get(uuid);
        if (transition == null) {
            return -1.0f;
        }
        if (!player.isAlive() || player.isDeadOrDying() || player.isPassenger() || player.isSpectator() || player.distanceToSqr(transition.x, transition.y, transition.z) > 9.0) {
            REVIVE_TRANSITIONS.remove(uuid);
            return -1.0f;
        }
        float elapsed = (float)(player.level().getGameTime() - transition.startTick) + partialTick;
        if (elapsed < 0.0f || elapsed >= 15.0f) {
            if (elapsed >= 15.0f) {
                REVIVE_TRANSITIONS.remove(uuid);
            }
            return -1.0f;
        }
        return Mth.clamp((float)(elapsed / 15.0f), (float)0.0f, (float)1.0f);
    }

    public static boolean wasReviveSupine(UUID uuid) {
        ReviveTransition transition = REVIVE_TRANSITIONS.get(uuid);
        return transition != null && transition.wasSupine;
    }

    public static boolean isDowned(UUID uuid) {
        return DOWNED_PLAYERS.containsKey(uuid);
    }

    public static float getDownedYaw(UUID uuid) {
        DownedInfo info = DOWNED_PLAYERS.get(uuid);
        return info != null ? info.yaw : 0.0f;
    }

    public static int getBleedoutTime(UUID uuid) {
        DownedInfo info = DOWNED_PLAYERS.get(uuid);
        return info != null ? info.bleedoutTime : 300;
    }

    public static int getMaxBleedoutTime(UUID uuid) {
        DownedInfo info = DOWNED_PLAYERS.get(uuid);
        return info != null ? info.maxBleedoutTime : 300;
    }

    public static int getRespawnThreshold(UUID uuid) {
        DownedInfo info = DOWNED_PLAYERS.get(uuid);
        return info != null ? info.respawnThreshold : 120;
    }

    public static boolean isStabilized(UUID uuid) {
        DownedInfo info = DOWNED_PLAYERS.get(uuid);
        return info != null && info.stabilized;
    }

    public static boolean isBeingHelped(UUID uuid) {
        DownedInfo info = DOWNED_PLAYERS.get(uuid);
        return info != null && info.beingHelped;
    }

    public static class DownedInfo {
        public final float yaw;
        public final int bleedoutTime;
        public final int maxBleedoutTime;
        public final int respawnThreshold;
        public final boolean stabilized;
        public final boolean beingHelped;

        public DownedInfo(float yaw, int bleedoutTime, boolean stabilized) {
            this(yaw, bleedoutTime, stabilized, false);
        }

        public DownedInfo(float yaw, int bleedoutTime, boolean stabilized, boolean beingHelped) {
            this(yaw, bleedoutTime, Math.max(300, bleedoutTime), 120, stabilized, beingHelped);
        }

        public DownedInfo(float yaw, int bleedoutTime, int maxBleedoutTime, int respawnThreshold, boolean stabilized, boolean beingHelped) {
            this.yaw = yaw;
            this.bleedoutTime = bleedoutTime;
            this.maxBleedoutTime = Math.max(1, maxBleedoutTime);
            this.respawnThreshold = respawnThreshold;
            this.stabilized = stabilized;
            this.beingHelped = beingHelped;
        }
    }

    private record ReviveTransition(long startTick, boolean wasSupine, double x, double y, double z) {
    }
}
