package ro.solarstudios.flowcity.egk.utility.medical.client;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import ro.solarstudios.flowcity.egk.utility.medical.client.IvStandItemRenderer;

public final class IvStandClientExtensions
implements IClientItemExtensions {
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return IvStandItemRenderer.getInstance();
    }
}
