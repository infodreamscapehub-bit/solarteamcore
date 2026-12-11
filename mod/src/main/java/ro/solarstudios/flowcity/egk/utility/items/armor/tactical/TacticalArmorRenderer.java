package ro.solarstudios.flowcity.egk.utility.items.armor.tactical;

import ro.solarstudios.flowcity.egk.utility.items.armor.tactical.TacticalArmorItem;
import ro.solarstudios.flowcity.egk.utility.items.armor.tactical.TacticalArmorModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class TacticalArmorRenderer
extends GeoArmorRenderer<TacticalArmorItem> {
    public TacticalArmorRenderer(String armorName) {
        super((GeoModel)new TacticalArmorModel(armorName));
    }

    public GeoBone getHeadBone() {
        GeoBone bone = super.getHeadBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("head").or(() -> this.getGeoModel().getBone("Head")).or(() -> this.getGeoModel().getBone("helmet")).or(() -> this.getGeoModel().getBone("bipedHead")).orElse(null);
    }

    public GeoBone getBodyBone() {
        GeoBone bone = super.getBodyBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("body").or(() -> this.getGeoModel().getBone("uniform")).or(() -> this.getGeoModel().getBone("bipedBody")).or(() -> this.getGeoModel().getBone("atf")).or(() -> this.getGeoModel().getBone("dea")).or(() -> this.getGeoModel().getBone("dea_armed")).or(() -> this.getGeoModel().getBone("fbi")).or(() -> this.getGeoModel().getBone("fbi_armed")).or(() -> this.getGeoModel().getBone("irs")).or(() -> this.getGeoModel().getBone("armor")).orElse(null);
    }

    public GeoBone getRightArmBone() {
        GeoBone bone = super.getRightArmBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("rightarm").or(() -> this.getGeoModel().getBone("rightArm")).or(() -> this.getGeoModel().getBone("bipedRightArm")).orElse(null);
    }

    public GeoBone getLeftArmBone() {
        GeoBone bone = super.getLeftArmBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("leftarm").or(() -> this.getGeoModel().getBone("leftArm")).or(() -> this.getGeoModel().getBone("bipedLeftArm")).orElse(null);
    }

    public GeoBone getRightLegBone() {
        GeoBone bone = super.getRightLegBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("Rightleg").or(() -> this.getGeoModel().getBone("rightleg")).or(() -> this.getGeoModel().getBone("rightLeg")).or(() -> this.getGeoModel().getBone("RightLeg")).or(() -> this.getGeoModel().getBone("bipedRightLeg")).orElse(null);
    }

    public GeoBone getLeftLegBone() {
        GeoBone bone = super.getLeftLegBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("leftleg").or(() -> this.getGeoModel().getBone("leftLeg")).or(() -> this.getGeoModel().getBone("LeftLeg")).or(() -> this.getGeoModel().getBone("bipedLeftLeg")).orElse(null);
    }

    public GeoBone getRightBootBone() {
        GeoBone bone = super.getRightBootBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("rightBoot").or(() -> this.getGeoModel().getBone("rightboot")).orElse(null);
    }

    public GeoBone getLeftBootBone() {
        GeoBone bone = super.getLeftBootBone();
        if (bone != null) {
            return bone;
        }
        return this.getGeoModel().getBone("leftBoot").or(() -> this.getGeoModel().getBone("leftboot")).orElse(null);
    }
}
