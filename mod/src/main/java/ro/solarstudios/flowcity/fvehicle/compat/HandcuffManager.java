package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class HandcuffManager {
    private HandcuffManager() {}
    public static boolean isHandcuffed(Player p) { return p != null && MedicalHooks.handcuffed.test(p); }
    public static void sendTitle(ServerPlayer p, String title, String sub, ChatFormatting color) {
        p.displayClientMessage(Component.literal(title + ": " + sub).withStyle(color), true);
    }
}
