package ro.solarstudios.flowcity.egk.utility.logic;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Catusele raman cele din pluginul FlowCity; sistemul medical EGK are nevoie doar de cateva verificari.
 * "Catusat" = eticheta flowcity.handcuffed pusa de plugin (scoreboard tag) sau vechiul flag eutility.
 */
public final class HandcuffManager {
    private static final Set<Integer> INTERACTING = ConcurrentHashMap.newKeySet();

    private HandcuffManager() {}

    public static boolean isHandcuffed(Player p) {
        return p != null && (p.getTags().contains("flowcity.handcuffed") || p.getPersistentData().getBoolean("eutility.is_handcuffed"));
    }

    public static boolean isLegCuffed(Player p) {
        return false;
    }

    public static boolean isInteracting(int entityId) {
        return INTERACTING.contains(entityId);
    }

    public static void startInteraction(int entityId) {
        INTERACTING.add(entityId);
    }

    public static void stopInteraction(int entityId) {
        INTERACTING.remove(entityId);
    }

    public static void removeSpeedModifier(Player p) {
    }

    public static void uncuff(Player p) {
    }

    public static void sendTitle(ServerPlayer p, String title, String subtitle, ChatFormatting tc, ChatFormatting sc) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 10));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(tc)));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle).withStyle(sc)));
    }
}
