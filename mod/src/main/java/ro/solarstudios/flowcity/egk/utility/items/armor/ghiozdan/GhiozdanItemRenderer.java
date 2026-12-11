package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItemModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GhiozdanItemRenderer
extends GeoItemRenderer<GhiozdanItem> {
    public GhiozdanItemRenderer() {
        super((GeoModel)new GhiozdanItemModel());
    }

    public Color getRenderColor(GhiozdanItem animatable, float partialTick, int packedLight) {
        if (this.currentItemStack != null) {
            int color = animatable.getColor(this.currentItemStack) & 0xFFFFFF;
            return Color.ofOpaque((int)color);
        }
        return super.getRenderColor((GeoAnimatable)animatable, partialTick, packedLight);
    }
}
