package ro.solarstudios.flowcity.fvehicle.flowcars;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

/**
 * Masinile sport/lux EGK desenate din modele JSON proprii (tools/gen_sport.py), fiindca modelele lor GeckoLib
 * existau doar criptat. Modelele se inregistreaza in {@link FlowCarsClient}.
 */
public final class SportBodies {
    public static final List<String> IDS = List.of("bugatti_chiron", "lamburghini_aventador", "porche_911_turbo_s",
        "porche_930", "corvette_c7", "mercedes_amg_gt", "mercedes_amg_one", "bmw_m3_competition", "bmw_m3_gtr", "audi_sport_e1");

    private SportBodies() {}

    public static ResourceLocation location(String id) {
        return new ResourceLocation("fvehicle", "vehicle/sport/" + id);
    }

    public static BakedModel model(String id) {
        return Minecraft.getInstance().getModelManager().getModel(location(id));
    }
}
