package ro.solarstudios.flowcity.fvehicle.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class RadioPresentation {
    private RadioPresentation() {}
    public static void arm(PoseStack pose, MultiBufferSource buf, AbstractClientPlayer p, boolean right, float f, int light) {}
}
