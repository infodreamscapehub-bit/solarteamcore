package ro.solarstudios.flowcity.fvehicle.client.render.tileentity;

import ro.solarstudios.flowcity.fvehicle.tileentity.EgkMotorsportSignBlockEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class EgkMotorsportSignBlockModel
extends GeoModel<EgkMotorsportSignBlockEntity> {
    private static final ResourceLocation MODEL = new ResourceLocation("fvehicle", "geo/block/egk_motorsport_sign.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation("fvehicle", "textures/block/egk_motorsport_sign.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation("fvehicle", "animations/block/egk_motorsport_sign.animation.json");

    public ResourceLocation getModelResource(EgkMotorsportSignBlockEntity animatable) {
        return MODEL;
    }

    public ResourceLocation getTextureResource(EgkMotorsportSignBlockEntity animatable) {
        return TEXTURE;
    }

    public ResourceLocation getAnimationResource(EgkMotorsportSignBlockEntity animatable) {
        return ANIMATION;
    }
}
