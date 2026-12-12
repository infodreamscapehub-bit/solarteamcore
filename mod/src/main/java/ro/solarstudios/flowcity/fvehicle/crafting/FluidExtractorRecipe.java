package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidEntry;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeTypes;
import ro.solarstudios.flowcity.fvehicle.tileentity.FluidExtractorTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class FluidExtractorRecipe
implements Recipe<FluidExtractorTileEntity> {
    private ResourceLocation id;
    private ItemStack ingredient;
    private FluidEntry result;

    public FluidExtractorRecipe(ResourceLocation id, ItemStack ingredient, FluidEntry result) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result;
    }

    public ItemStack getIngredient() {
        return this.ingredient;
    }

    public FluidEntry getResult() {
        return this.result;
    }

    public boolean matches(FluidExtractorTileEntity fluidExtractor, Level worldIn) {
        ItemStack source = fluidExtractor.getItem(1);
        return InventoryUtil.areItemStacksEqualIgnoreCount(source, this.ingredient);
    }

    public ItemStack assemble(FluidExtractorTileEntity inv, RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    public ResourceLocation getId() {
        return this.id;
    }

    public RecipeSerializer<?> getSerializer() {
        return (RecipeSerializer)ModRecipeSerializers.FLUID_EXTRACTOR.get();
    }

    public RecipeType<?> getType() {
        return (RecipeType)ModRecipeTypes.FLUID_EXTRACTOR.get();
    }
}
