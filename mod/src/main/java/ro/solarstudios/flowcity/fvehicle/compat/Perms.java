package ro.solarstudios.flowcity.fvehicle.compat;

import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;

/** Permisiuni Bukkit (LuckPerms pe Arclight) prin reflexie; pe Forge simplu raspunde false. */
public final class Perms {
    private Perms() {}

    public static boolean hasRawPermission(ServerPlayer player, String node) {
        if (player == null) return false;
        try {
            Method m = player.getClass().getMethod("getBukkitEntity");
            Object b = m.invoke(player);
            if (b == null) return false;
            return Boolean.TRUE.equals(b.getClass().getMethod("hasPermission", String.class).invoke(b, node));
        } catch (Throwable t) {
            return false;
        }
    }
}
