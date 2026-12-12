package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.server.level.ServerPlayer;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class BattlepassManager {
    private BattlepassManager() {}
    public static void onJobAction(ServerPlayer p, String job, String action, String target, int a, int b) {}
}
