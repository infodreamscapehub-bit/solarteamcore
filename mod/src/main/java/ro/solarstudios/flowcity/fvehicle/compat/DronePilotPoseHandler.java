package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class DronePilotPoseHandler {
    private DronePilotPoseHandler() {}
    public static void onSetupPlayerAngles(Player p, PlayerModel<?> m) {}
}
