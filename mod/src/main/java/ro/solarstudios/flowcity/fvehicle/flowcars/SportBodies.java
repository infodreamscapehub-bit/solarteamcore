package ro.solarstudios.flowcity.fvehicle.flowcars;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

/**
 * Masinile fVehicle desenate din modele Blockbench (JSON) proprii, cu interior (tools/gen_cars.py), in locul
 * modelelor GeckoLib EGK, care existau doar criptat. Modelele se inregistreaza in {@link FlowCarsClient}.
 */
public final class SportBodies {
    public static final List<String> IDS = List.of(
        "bugatti_chiron", "lamburghini_aventador", "porche_911_turbo_s", "porche_930", "corvette_c7", "mercedes_amg_gt", "mercedes_amg_one", "bmw_m3_competition", "bmw_m3_gtr", "audi_sport_e1", "dacia_1310", "dacia_1310_v2", "vw_polo_9n", "mercedes_amg_c63", "mercedes_gle_63", "mercedes_amg_g63", "mercedes_amg_6x6", "sodayo", "van_transport", "van_marfa", "ambulanta", "utb", "shark_car", "bmw_m8", "camion_transport", "camion_transport_1", "garbage", "portcontainer");

    private SportBodies() {}

    public static ResourceLocation location(String id) {
        return new ResourceLocation("fvehicle", "vehicle/flowrp/" + id);
    }

    public static boolean has(String id) {
        return id != null && IDS.contains(id);
    }

    public static BakedModel model(String id) {
        return Minecraft.getInstance().getModelManager().getModel(location(id));
    }
}
