package ro.solarstudios.flowcity.fvehicle.client.render.item;

import ro.solarstudios.flowcity.fvehicle.item.SpoilerItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SpoilerItemModel
extends GeoModel<SpoilerItem> {
    public ResourceLocation getModelResource(SpoilerItem animatable) {
        return animatable.getModelResource();
    }

    public ResourceLocation getTextureResource(SpoilerItem animatable) {
        return animatable.getTextureResource();
    }

    public ResourceLocation getAnimationResource(SpoilerItem animatable) {
        return null;
    }
}
