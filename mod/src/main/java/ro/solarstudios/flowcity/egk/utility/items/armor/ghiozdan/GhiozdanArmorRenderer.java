package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanArmorModel;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.DyeableGeoArmorRenderer;

public class GhiozdanArmorRenderer
extends DyeableGeoArmorRenderer<GhiozdanItem> {
    public GhiozdanArmorRenderer() {
        super((GeoModel)new GhiozdanArmorModel());
    }

    protected Color getColorForBone(GeoBone bone) {
        if (this.currentStack != null) {
            int color = ((GhiozdanItem)this.animatable).getColor(this.currentStack) & 0xFFFFFF;
            return Color.ofOpaque((int)color);
        }
        return Color.ofOpaque((int)0xFFFFFF);
    }

    protected boolean isBoneDyeable(GeoBone bone) {
        if (bone == null) {
            return false;
        }
        String name = bone.getName();
        return "armorBody".equalsIgnoreCase(name) || "bipedBody".equalsIgnoreCase(name);
    }
}
