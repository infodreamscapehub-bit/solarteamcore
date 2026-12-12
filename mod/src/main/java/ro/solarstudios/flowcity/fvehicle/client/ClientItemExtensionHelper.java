package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.render.item.SpoilerItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class ClientItemExtensionHelper {
    public static IClientItemExtensions getSpoilerItemExtension() {
        return new IClientItemExtensions(){
            private BlockEntityWithoutLevelRenderer renderer = null;

            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new SpoilerItemRenderer();
                }
                return this.renderer;
            }
        };
    }
}
