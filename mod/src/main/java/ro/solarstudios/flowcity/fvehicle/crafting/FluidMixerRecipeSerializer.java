package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidEntry;
import ro.solarstudios.flowcity.fvehicle.crafting.FluidMixerRecipe;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;

public class FluidMixerRecipeSerializer
implements RecipeSerializer<FluidMixerRecipe> {
    public FluidMixerRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
        String s = GsonHelper.getAsString((JsonObject)json, (String)"group", (String)"");
        JsonArray input = GsonHelper.getAsJsonArray((JsonObject)json, (String)"input");
        if (input.size() != 2) {
            throw new JsonSyntaxException("Invalid input, must only have two objects");
        }
        FluidEntry inputOne = FluidEntry.fromJson(input.get(0).getAsJsonObject());
        FluidEntry inputTwo = FluidEntry.fromJson(input.get(1).getAsJsonObject());
        ItemStack ingredient = CraftingHelper.getItemStack((JsonObject)json.getAsJsonObject("ingredient"), (boolean)false);
        FluidEntry result = FluidEntry.fromJson(json.getAsJsonObject("result"));
        return new FluidMixerRecipe(recipeId, inputOne, inputTwo, ingredient, result);
    }

    @Nullable
    public FluidMixerRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
        FluidEntry inputOne = FluidEntry.read(buffer);
        FluidEntry inputTwo = FluidEntry.read(buffer);
        ItemStack ingredient = buffer.readItem();
        FluidEntry result = FluidEntry.read(buffer);
        return new FluidMixerRecipe(recipeId, inputOne, inputTwo, ingredient, result);
    }

    public void toNetwork(FriendlyByteBuf buffer, FluidMixerRecipe recipe) {
        FluidEntry[] fluidEntryArray = recipe.getInputs();
        int n = fluidEntryArray.length;
        int n2 = 0;
        while (true) {
            if (n2 >= n) {
                buffer.writeItem(recipe.getIngredient());
                recipe.getResult().write(buffer);
                return;
            }
            FluidEntry entry = fluidEntryArray[n2];
            entry.write(buffer);
            ++n2;
        }
    }
}
