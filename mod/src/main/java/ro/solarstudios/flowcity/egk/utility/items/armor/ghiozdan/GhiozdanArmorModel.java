package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;
import software.bernie.geckolib.model.GeoModel;

public class GhiozdanArmorModel
extends GeoModel<GhiozdanItem> {
    public ResourceLocation getModelResource(GhiozdanItem animatable) {
        return new ResourceLocation("egk", "geo/armor/ghiozdan_armor.geo.json");
    }

    public ResourceLocation getTextureResource(GhiozdanItem animatable) {
        return animatable != null ? animatable.getTextureLocation() : new ResourceLocation("egk", "textures/armor/ghiozdan.png");
    }

    public ResourceLocation getAnimationResource(GhiozdanItem animatable) {
        return new ResourceLocation("egk", "animations/armor/ghiozdan.animation.json");
    }
}
