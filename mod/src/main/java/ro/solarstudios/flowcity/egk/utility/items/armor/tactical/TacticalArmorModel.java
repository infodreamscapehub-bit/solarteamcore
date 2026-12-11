package ro.solarstudios.flowcity.egk.utility.items.armor.tactical;

import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.egk.utility.items.armor.tactical.TacticalArmorItem;
import software.bernie.geckolib.model.GeoModel;

public class TacticalArmorModel
extends GeoModel<TacticalArmorItem> {
    private final String armorName;

    public TacticalArmorModel(String armorName) {
        this.armorName = armorName;
    }

    public ResourceLocation getModelResource(TacticalArmorItem animatable) {
        return new ResourceLocation("egk", "geo/armor/" + this.armorName + ".geo.json");
    }

    public ResourceLocation getTextureResource(TacticalArmorItem animatable) {
        return new ResourceLocation("egk", "textures/armor/" + this.armorName + ".png");
    }

    public ResourceLocation getAnimationResource(TacticalArmorItem animatable) {
        return new ResourceLocation("egk", "animations/armor/default.animation.json");
    }
}
