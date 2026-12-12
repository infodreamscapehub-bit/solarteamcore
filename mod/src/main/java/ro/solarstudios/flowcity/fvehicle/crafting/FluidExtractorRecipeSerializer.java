package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidEntry;
import ro.solarstudios.flowcity.fvehicle.crafting.FluidExtractorRecipe;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;

public class FluidExtractorRecipeSerializer
implements RecipeSerializer<FluidExtractorRecipe> {
    public FluidExtractorRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
        if (!json.has("ingredient")) {
            throw new JsonSyntaxException("Missing ingredient, expected to find a item");
        }
        ItemStack ingredient = CraftingHelper.getItemStack((JsonObject)json.getAsJsonObject("ingredient"), (boolean)false);
        if (!json.has("result")) {
            throw new JsonSyntaxException("Missing result, expected to find a fluid entry");
        }
        FluidEntry result = FluidEntry.fromJson(json.getAsJsonObject("result"));
        return new FluidExtractorRecipe(recipeId, ingredient, result);
    }

    @Nullable
    public FluidExtractorRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
        ItemStack ingredient = buffer.readItem();
        FluidEntry result = FluidEntry.read(buffer);
        return new FluidExtractorRecipe(recipeId, ingredient, result);
    }

    public void toNetwork(FriendlyByteBuf buffer, FluidExtractorRecipe recipe) {
        buffer.writeItem(recipe.getIngredient());
        recipe.getResult().write(buffer);
    }
}
