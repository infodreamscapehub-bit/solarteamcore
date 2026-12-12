package ro.solarstudios.flowcity.egk.core.util;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Minute jucate (pentru cerintele de nivel la joburi), din statistica vanilla a jucatorului online. */
public final class PlaytimeBridge {
    private PlaytimeBridge() {}

    public static int getMinutes(UUID uuid) {
        MinecraftServer srv = ServerLifecycleHooks.getCurrentServer();
        if (srv == null) return 0;
        ServerPlayer p = srv.getPlayerList().getPlayer(uuid);
        if (p == null) return 0;
        return p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 20 / 60;
    }
}
