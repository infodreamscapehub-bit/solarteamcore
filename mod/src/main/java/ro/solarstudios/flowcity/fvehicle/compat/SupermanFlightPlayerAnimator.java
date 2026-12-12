package ro.solarstudios.flowcity.fvehicle.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.player.Player;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class SupermanFlightPlayerAnimator {
    private SupermanFlightPlayerAnimator() {}
    public static void applyPreRenderPoseStack(Player p, PoseStack pose, float pt) {}
    public static boolean isControllingPlayer(Player p) { return false; }
}
