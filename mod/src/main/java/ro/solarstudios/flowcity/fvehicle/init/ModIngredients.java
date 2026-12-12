package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationIngredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

public class ModIngredients {
    public static void register(RegisterEvent event) {
        if (event.getRegistryKey().equals(ForgeRegistries.Keys.RECIPE_SERIALIZERS)) {
            CraftingHelper.register((ResourceLocation)new ResourceLocation("fvehicle", "workstation"), (IIngredientSerializer)WorkstationIngredient.Serializer.INSTANCE);
        }
    }
}
