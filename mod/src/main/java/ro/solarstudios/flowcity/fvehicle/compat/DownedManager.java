package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class DownedManager {
    private DownedManager() {}
    public static boolean isDowned(Player p) { return p != null && MedicalHooks.downed.test(p); }
}
