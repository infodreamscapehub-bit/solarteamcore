package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class MedkitDefibClientAnimator {
    private MedkitDefibClientAnimator() {}
    public static double getFirstPersonCameraDipBlocks(Player p, float pt) { return 0; }
    public static Object findActiveKit(net.minecraft.world.entity.player.Player p) { return null; }
}
