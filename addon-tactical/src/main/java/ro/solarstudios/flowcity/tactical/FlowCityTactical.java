package ro.solarstudios.flowcity.tactical;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/**
 * FlowCity Tactical Gear: veste 3D originale pentru facțiuni. Independent de TaCZ (nu atinge armele/damage-ul lor);
 * accesul pe facțiune/grad il decide pluginul FlowCityBridge (vests.yml). Protectia si durabilitatea pe categorii se
 * configureaza in flowcity-tactical.toml.
 */
@Mod(FlowCityTactical.MODID)
public final class FlowCityTactical {
    public static final String MODID = "flowcitytactical";

    public FlowCityTactical() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TConfig.SPEC, "flowcity-tactical.toml");
    }
}
