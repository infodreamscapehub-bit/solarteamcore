package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class HotbarToast {
    private HotbarToast() {}
    public static void warning(Player p, Component msg) { if (p != null) p.displayClientMessage(msg, true); }
}
