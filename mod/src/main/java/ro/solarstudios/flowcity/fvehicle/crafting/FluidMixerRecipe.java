package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidEntry;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeTypes;
import ro.solarstudios.flowcity.fvehicle.tileentity.FluidMixerTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import java.util.Objects;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;

public class FluidMixerRecipe
implements Recipe<FluidMixerTileEntity> {
    private ResourceLocation id;
    private FluidEntry[] inputs;
    private ItemStack ingredient;
    private FluidEntry result;
    private int hashCode;

    public FluidMixerRecipe(ResourceLocation id, FluidEntry fluidOne, FluidEntry fluidTwo, ItemStack ingredient, FluidEntry result) {
        this.id = id;
        this.inputs = new FluidEntry[]{fluidOne, fluidTwo};
        this.ingredient = ingredient;
        this.result = result;
    }

    public FluidEntry[] getInputs() {
        return this.inputs;
    }

    public ItemStack getIngredient() {
        return this.ingredient;
    }

    public FluidEntry getResult() {
        return this.result;
    }

    public int getFluidAmount(Fluid fluid) {
        int i = 0;
        while (i < 2) {
            FluidEntry entry = this.inputs[i];
            if (entry.getFluid().equals(fluid)) {
                return entry.getAmount();
            }
            ++i;
        }
        return -1;
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof FluidMixerRecipe)) {
            return false;
        }
        FluidMixerRecipe other = (FluidMixerRecipe)obj;
        int index = -1;
        for (int i = 0; i < 2; ++i) {
            if (!other.inputs[0].getFluid().equals(this.inputs[i].getFluid())) continue;
            index = i == 1 ? 0 : 1;
        }
        if (index == -1) {
            return false;
        }
        if (!other.inputs[1].getFluid().equals(this.inputs[index].getFluid())) {
            return false;
        }
        return InventoryUtil.areItemStacksEqualIgnoreCount(other.ingredient, this.ingredient);
    }

    public int hashCode() {
        if (this.hashCode == 0) {
            this.hashCode = Objects.hash(ForgeRegistries.FLUIDS.getKey(this.inputs[0].getFluid()), ForgeRegistries.FLUIDS.getKey(this.inputs[1].getFluid()), ForgeRegistries.ITEMS.getKey(this.ingredient.getItem()));
        }
        return this.hashCode;
    }

    public boolean matches(FluidMixerTileEntity fluidMixer, Level worldIn) {
        if (fluidMixer.getEnderSapTank().isEmpty() || fluidMixer.getBlazeTank().isEmpty()) {
            return false;
        }
        Fluid inputOne = fluidMixer.getEnderSapTank().getFluid().getFluid();
        int index = -1;
        for (int i = 0; i < 2; ++i) {
            if (!inputOne.equals(this.inputs[i].getFluid())) continue;
            index = i == 1 ? 0 : 1;
        }
        if (index == -1) {
            return false;
        }
        Fluid inputTwo = fluidMixer.getBlazeTank().getFluid().getFluid();
        if (!inputTwo.equals(this.inputs[index].getFluid())) {
            return false;
        }
        return InventoryUtil.areItemStacksEqualIgnoreCount(fluidMixer.getItem(1), this.ingredient);
    }

    public ItemStack assemble(FluidMixerTileEntity inv, RegistryAccess registries) {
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
        return (RecipeSerializer)ModRecipeSerializers.FLUID_MIXER.get();
    }

    public RecipeType<?> getType() {
        return (RecipeType)ModRecipeTypes.FLUID_MIXER.get();
    }
}
