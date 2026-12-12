package ro.solarstudios.flowcity.fvehicle.client.render.item;

import ro.solarstudios.flowcity.fvehicle.client.render.item.SpoilerItemModel;
import ro.solarstudios.flowcity.fvehicle.item.SpoilerItem;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class SpoilerItemRenderer
extends GeoItemRenderer<SpoilerItem> {
    public SpoilerItemRenderer() {
        super((GeoModel)new SpoilerItemModel());
    }
}
