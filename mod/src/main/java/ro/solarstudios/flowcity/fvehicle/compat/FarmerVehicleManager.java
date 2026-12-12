package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class FarmerVehicleManager {
    private FarmerVehicleManager() {}
    public static boolean markWarnedOutside(UUID u) { return false; }
    public static void clearWarnedOutside(UUID u) {}
    public static void sendRateLimitedNotification(ServerPlayer p, String msg, boolean actionBar, int ticks) {
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(msg), actionBar);
    }
}
