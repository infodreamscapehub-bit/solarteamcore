package ro.solarstudios.flowcity.egk.core.util;

import net.minecraft.server.level.ServerPlayer;

/** Battle Pass-ul EGK nu e adus in FlowCity: progresul din joburi se ignora. */
public final class BattlepassManager {
    private BattlepassManager() {}

    public static void onJobAction(ServerPlayer player, String job, String action, String target, int level, int amount) {}
}
