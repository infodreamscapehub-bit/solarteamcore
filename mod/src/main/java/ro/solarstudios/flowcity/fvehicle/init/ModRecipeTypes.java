package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidExtractorRecipe;
import ro.solarstudios.flowcity.fvehicle.crafting.FluidMixerRecipe;
import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModRecipeTypes {
    public static final DeferredRegister<RecipeType<?>> REGISTER = DeferredRegister.create((IForgeRegistry)ForgeRegistries.RECIPE_TYPES, (String)"fvehicle");
    public static final RegistryObject<RecipeType<FluidExtractorRecipe>> FLUID_EXTRACTOR = REGISTER.register("fluid_extractor", () -> RecipeType.simple((ResourceLocation)new ResourceLocation("fvehicle:fluid_extractor")));
    public static final RegistryObject<RecipeType<FluidMixerRecipe>> FLUID_MIXER = REGISTER.register("fluid_mixer", () -> RecipeType.simple((ResourceLocation)new ResourceLocation("fvehicle:fluid_mixer")));
    public static final RegistryObject<RecipeType<WorkstationRecipe>> WORKSTATION = REGISTER.register("workstation", () -> RecipeType.simple((ResourceLocation)new ResourceLocation("fvehicle:workstation")));
}
