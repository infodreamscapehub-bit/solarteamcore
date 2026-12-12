package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ClientHarnessDogTransitionManager {
    private ClientHarnessDogTransitionManager() {}
    public static double getFirstPersonCameraDipBlocks(Player p, float pt) { return 0; }
}
