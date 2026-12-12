package ro.solarstudios.flowcity.egk.core.util;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** In EGK: economia proprie. Aici: banca FlowCity din pluginul FlowCityBridge (prin reflexie, pe Arclight). */
public final class EconomyManager {
    private EconomyManager() {}

    private static Object bank() throws Exception {
        Class<?> bukkit = Class.forName("org.bukkit.Bukkit");
        Object pm = bukkit.getMethod("getPluginManager").invoke(null);
        Object plugin = pm.getClass().getMethod("getPlugin", String.class).invoke(pm, "FlowCityBridge");
        if (plugin == null) throw new IllegalStateException("FlowCityBridge lipseste");
        return plugin.getClass().getMethod("bank").invoke(plugin);
    }

    public static double getBank(UUID u) {
        try {
            Object b = bank();
            return ((Number) b.getClass().getMethod("balance", UUID.class).invoke(b, u)).doubleValue();
        } catch (Throwable e) {
            return 0;
        }
    }

    /** Ia bani din contul bancar; true daca a reusit. */
    public static CompletableFuture<Boolean> withdrawBank(UUID u, double amount) {
        try {
            Object b = bank();
            return CompletableFuture.completedFuture((Boolean) b.getClass().getMethod("withdraw", UUID.class, double.class).invoke(b, u, amount));
        } catch (Throwable e) {
            return CompletableFuture.completedFuture(false);
        }
    }

    public static CompletableFuture<Boolean> depositBank(UUID u, double amount) {
        try {
            Object b = bank();
            return CompletableFuture.completedFuture((Boolean) b.getClass().getMethod("deposit", UUID.class, double.class).invoke(b, u, amount));
        } catch (Throwable e) {
            return CompletableFuture.completedFuture(false);
        }
    }

    public static CompletableFuture<Double> getBankBalance(UUID u) {
        return CompletableFuture.completedFuture(getBank(u));
    }

    /** In EGK: istoricul tranzactiilor. Aici doar in log (banca FlowCity isi tine propriul istoric). */
    public static void logTransaction(UUID u, String desc, double amount, String type, String source) {
        org.apache.logging.log4j.LogManager.getLogger("FlowCity-Economie").info("[{}] {} {} {} ({})", source, u, type, amount, desc);
    }

    /** EGK trimitea soldul nou la client; in FlowCity soldul se vede din meniul bancii. */
    public static void syncBankBalance(UUID u) {
    }
}
