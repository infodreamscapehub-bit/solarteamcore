package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidExtractorRecipeSerializer;
import ro.solarstudios.flowcity.fvehicle.crafting.FluidMixerRecipeSerializer;
import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationRecipeSerializer;
import ro.solarstudios.flowcity.fvehicle.recipe.RecipeColorSprayCan;
import ro.solarstudios.flowcity.fvehicle.recipe.RecipeRefillSprayCan;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create((IForgeRegistry)ForgeRegistries.RECIPE_SERIALIZERS, (String)"fvehicle");
    public static final RegistryObject<SimpleCraftingRecipeSerializer<RecipeColorSprayCan>> COLOR_SPRAY_CAN = REGISTER.register("color_spray_can", () -> new SimpleCraftingRecipeSerializer(RecipeColorSprayCan::new));
    public static final RegistryObject<SimpleCraftingRecipeSerializer<RecipeRefillSprayCan>> REFILL_SPRAY_CAN = REGISTER.register("refill_spray_can", () -> new SimpleCraftingRecipeSerializer(RecipeRefillSprayCan::new));
    public static final RegistryObject<FluidExtractorRecipeSerializer> FLUID_EXTRACTOR = REGISTER.register("fluid_extractor", FluidExtractorRecipeSerializer::new);
    public static final RegistryObject<FluidMixerRecipeSerializer> FLUID_MIXER = REGISTER.register("fluid_mixer", FluidMixerRecipeSerializer::new);
    public static final RegistryObject<WorkstationRecipeSerializer> WORKSTATION = REGISTER.register("workstation", WorkstationRecipeSerializer::new);
}
