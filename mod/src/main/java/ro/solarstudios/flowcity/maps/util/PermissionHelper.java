package ro.solarstudios.flowcity.maps.util;

import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;

/**
 * Permisiuni pentru harta. Pe Arclight jucatorul are si o parte Bukkit (LuckPerms): o cerem prin reflexie, ca modul sa
 * mearga si pe un server Forge simplu (acolo conteaza doar nivelul de OP). Nodul vechi EGK "emaps.admin" e acceptat in
 * continuare; cel nou e "flowcity.maps.admin".
 */
public final class PermissionHelper {
    private PermissionHelper() {}

    public static boolean checkPermission(ServerPlayer player, String node) {
        if (player == null) return false;
        if (bukkit(player, node)) return true;
        if ("emaps.admin".equals(node)) return bukkit(player, "flowcity.maps.admin");
        if ("flowcity.maps.admin".equals(node)) return bukkit(player, "emaps.admin");
        return false;
    }

    /** Doar permisiunea (fara OP), ca in EGK. */
    public static boolean hasRawPermission(ServerPlayer player, String node) {
        return player != null && bukkit(player, node);
    }

    /** EGK: permisiune explicita (fara OP). */
    public static boolean hasStrictPermission(ServerPlayer player, String node) {
        return hasRawPermission(player, node);
    }

    /** Acces la vehiculele unei factiuni (aceleasi noduri ca la fVehicle). */
    public static boolean hasGangAccess(ServerPlayer player, String faction) {
        return player != null && faction != null && !faction.isEmpty() && bukkit(player, "flowcity.vehicle.faction." + faction.toLowerCase(java.util.Locale.ROOT));
    }

    public static boolean hasAnyPolicePermission(ServerPlayer player) {
        return hasGangAccess(player, "police") || bukkit(player, "flowcity.police");
    }

    public static boolean hasAnyMafiaPermission(ServerPlayer player) {
        return hasGangAccess(player, "mafie");
    }

    private static boolean bukkit(ServerPlayer player, String node) {
        try {
            Method m = player.getClass().getMethod("getBukkitEntity");
            Object b = m.invoke(player);
            if (b == null) return false;
            Method hp = b.getClass().getMethod("hasPermission", String.class);
            return Boolean.TRUE.equals(hp.invoke(b, node));
        } catch (Throwable t) {
            return false;
        }
    }
}
