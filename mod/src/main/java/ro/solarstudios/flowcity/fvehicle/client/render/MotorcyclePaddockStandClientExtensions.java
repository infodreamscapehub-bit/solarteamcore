package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.render.MotorcyclePaddockStandItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

@OnlyIn(value=Dist.CLIENT)
public final class MotorcyclePaddockStandClientExtensions
implements IClientItemExtensions {
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return MotorcyclePaddockStandItemRenderer.getInstance();
    }
}
