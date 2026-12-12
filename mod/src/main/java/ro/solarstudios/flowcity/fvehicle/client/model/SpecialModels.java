package ro.solarstudios.flowcity.fvehicle.client.model;

import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.MOD)
public enum SpecialModels implements ISpecialModel
{
    ATV_BODY("atv_body"),
    ATV_HANDLES("atv_handles"),
    DUNE_BUGGY_BODY("dune_buggy_body"),
    DUNE_BUGGY_HANDLES("dune_buggy_handles"),
    GO_KART_BODY("go_kart_body"),
    GO_KART_STEERING_WHEEL("go_kart_steering_wheel"),
    SHOPPING_CART_BODY("shopping_cart_body"),
    MINI_BIKE_BODY("mini_bike_body"),
    MINI_BIKE_HANDLES("mini_bike_handles"),
    BUMPER_CAR_BODY("bumper_car_body"),
    JET_SKI_BODY("jet_ski_body"),
    SPEED_BOAT_BODY("speed_boat_body"),
    ALUMINUM_BOAT_BODY("aluminum_boat_body"),
    SMART_CAR_BODY("smart_car_body"),
    LAWN_MOWER_BODY("lawn_mower_body"),
    MOPED_BODY("moped_body"),
    MOPED_MUD_GUARD("moped_mud_guard"),
    MOPED_HANDLES("moped_handles"),
    SPORTS_PLANE("sports_plane_body"),
    SPORTS_PLANE_WING("sports_plane_wing"),
    SPORTS_PLANE_WHEEL_COVER("sports_plane_wheel_cover"),
    SPORTS_PLANE_LEG("sports_plane_leg"),
    SPORTS_PLANE_PROPELLER("sports_plane_propeller"),
    GOLF_CART_BODY("golf_cart_body"),
    OFF_ROADER_BODY("off_roader_body"),
    TRACTOR("tractor_body"),
    MINI_BUS_BODY("mini_bus_body"),
    DIRT_BIKE_BODY("dirt_bike_body"),
    DIRT_BIKE_HANDLES("dirt_bike_handles"),
    VEHICLE_TRAILER("trailer_body"),
    STORAGE_TRAILER("trailer_chest_body"),
    SEEDER_TRAILER("trailer_seeder_body"),
    FERTILIZER_TRAILER("trailer_fertilizer_body"),
    FLUID_TRAILER("trailer_fluid_body"),
    VEHICLE_CRATE_SIDE("vehicle_crate_panel_side"),
    VEHICLE_CRATE_TOP("vehicle_crate_panel_top"),
    JACK_PISTON_HEAD("jack_piston_head"),
    SEED_SPIKER("seed_spiker"),
    NOZZLE("nozzle"),
    TOW_BAR("tow_bar"),
    BIG_TOW_BAR("big_tow_bar"),
    FUEL_DOOR_CLOSED("fuel_door_closed"),
    FUEL_DOOR_OPEN("fuel_door_open"),
    SMALL_FUEL_DOOR_CLOSED("small_fuel_door_closed"),
    SMALL_FUEL_DOOR_OPEN("small_fuel_door_open"),
    KEY_HOLE("key_hole"),
    TRUNK_HANDLE("trunk_handle"),
    SOFA_HELICOPTER_ARM("sofa_helicopter_arm"),
    SOFA_HELICOPTER_SKID("sofa_helicopter_skid"),
    AMAZON_BODY("amazon_body"),
    BETI_BODY("beti_body"),
    BMWM3_BODY("bmwm3_body"),
    BRABUS_BODY("brabus_body"),
    DACIA_LOGAN_POLICE_BODY("dacia_logan_police_body"),
    DACIA_LOGAN_BODY("dacialogan_body"),
    DUBA_POLICE_BODY("duba_police"),
    DUBA_PRIMARIE_BODY("duba_primarie"),
    DUSTER_JANDARMERIE_BODY("duster_jandarmerie"),
    DUSTER_POLICE_BODY("duster_police"),
    DUSTER_BODY("duster_body"),
    FIAT_BODY("fiat_body"),
    FORMULA1_BODY("formula1"),
    GCLASS_OFFROAD_BODY("gclass_offroad"),
    GCLASS_BODY("gclass"),
    GOLF3_BODY("golf3_body"),
    GOLF_POLICE_BODY("golf_police_body"),
    JEEP_BODY("jeep_body"),
    MECANIC_BODY("mecanic"),
    MINI_COPPER_BODY("mini_copper"),
    POLICECLASSIC_BODY("policeclassic_body"),
    RAVEX_BODY("ravex_body"),
    SALVORA_BODY("salvora_body"),
    RED_SOFA((ResourceLocation)new ModelResourceLocation(new ResourceLocation("cfm:red_sofa"), "inventory"), false),
    RAINBOW_SOFA((ResourceLocation)new ModelResourceLocation(new ResourceLocation("cfm:rainbow_sofa"), "inventory"), false);

    private ResourceLocation modelLocation;
    private boolean specialModel;
    @OnlyIn(value=Dist.CLIENT)
    private BakedModel cachedModel;

    private SpecialModels(String modelName) {
        this(new ResourceLocation("fvehicle", "vehicle/" + modelName), true);
    }

    private SpecialModels(ResourceLocation resource, boolean specialModel) {
        this.modelLocation = resource;
        this.specialModel = specialModel;
    }

    @Override
    @OnlyIn(value=Dist.CLIENT)
    public BakedModel getModel() {
        if (this.cachedModel == null) {
            BakedModel model = Minecraft.getInstance().getModelManager().getModel(this.modelLocation);
            if (model == Minecraft.getInstance().getModelManager().getMissingModel()) {
                return model;
            }
            this.cachedModel = model;
        }
        return this.cachedModel;
    }

    @SubscribeEvent
    @OnlyIn(value=Dist.CLIENT)
    public static void register(ModelEvent.RegisterAdditional event) {
        SpecialModels[] specialModelsArray = SpecialModels.values();
        int n = specialModelsArray.length;
        int n2 = 0;
        while (n2 < n) {
            SpecialModels model = specialModelsArray[n2];
            if (model.specialModel) {
                event.register(model.modelLocation);
            }
            ++n2;
        }
        return;
    }

    @OnlyIn(value=Dist.CLIENT)
    public static void clearModelCache() {
        SpecialModels[] specialModelsArray = SpecialModels.values();
        int n = specialModelsArray.length;
        int n2 = 0;
        while (n2 < n) {
            SpecialModels model = specialModelsArray[n2];
            model.cachedModel = null;
            ++n2;
        }
        return;
    }
}
