package ro.solarstudios.flowcity.fvehicle.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class IvStandModel {
    private static final IvStandModel INSTANCE = new IvStandModel();
    public static IvStandModel getInstance() { return INSTANCE; }
    public void renderStand(PoseStack pose, MultiBufferSource buf, int light, int overlay, boolean bag, float fill, float sway) {}
}
