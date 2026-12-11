package ro.solarstudios.flowcity.egk.utility.id;

import java.util.UUID;

/**
 * ID-ul de joc al unui jucator (cel din FlowCityBridge, modulul "ids"), citit prin reflexie din plugin pe Arclight.
 * Fara plugin intoarce null.
 */
public final class IdStorage {
    private IdStorage() {}

    public static Integer getId(UUID uuid) {
        try {
            Class<?> bukkit = Class.forName("org.bukkit.Bukkit");
            Object pm = bukkit.getMethod("getPluginManager").invoke(null);
            Object plugin = pm.getClass().getMethod("getPlugin", String.class).invoke(pm, "FlowCityBridge");
            if (plugin == null) return null;
            Object ids = plugin.getClass().getMethod("ids").invoke(plugin);
            Object id = ids.getClass().getMethod("idOf", UUID.class).invoke(ids, uuid);
            return id instanceof Number ? ((Number) id).intValue() : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
