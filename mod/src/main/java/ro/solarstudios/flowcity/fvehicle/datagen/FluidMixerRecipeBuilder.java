package ro.solarstudios.flowcity.fvehicle.datagen;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidEntry;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class FluidMixerRecipeBuilder {
    private final RecipeSerializer<?> serializer;
    private final FluidEntry[] input;
    private final Ingredient ingredient;
    private final FluidEntry output;

    public FluidMixerRecipeBuilder(RecipeSerializer<?> serializer, FluidEntry inputOne, FluidEntry inputTwo, Ingredient ingredient, FluidEntry output) {
        this.serializer = serializer;
        this.input = new FluidEntry[]{inputOne, inputTwo};
        this.ingredient = ingredient;
        this.output = output;
    }

    public static FluidMixerRecipeBuilder mixing(FluidEntry inputOne, FluidEntry inputTwo, Ingredient ingredient, FluidEntry output) {
        return new FluidMixerRecipeBuilder((RecipeSerializer)ModRecipeSerializers.FLUID_MIXER.get(), inputOne, inputTwo, ingredient, output);
    }

    public void save(Consumer<FinishedRecipe> consumer, String name) {
        this.save(consumer, new ResourceLocation(name));
    }

    public void save(Consumer<FinishedRecipe> consumer, ResourceLocation id) {
        consumer.accept(new Result(id, this.serializer, this.input, this.ingredient, this.output));
    }

    public static class Result
    implements FinishedRecipe {
        private final ResourceLocation id;
        private final RecipeSerializer<?> serializer;
        private final FluidEntry[] input;
        private final Ingredient ingredient;
        private final FluidEntry output;

        private Result(ResourceLocation id, RecipeSerializer<?> serializer, FluidEntry[] input, Ingredient ingredient, FluidEntry output) {
            this.id = id;
            this.serializer = serializer;
            this.input = input;
            this.ingredient = ingredient;
            this.output = output;
        }

        public void serializeRecipeData(JsonObject object) {
            JsonArray inputArray = new JsonArray();
            inputArray.add((JsonElement)this.input[0].toJson());
            inputArray.add((JsonElement)this.input[1].toJson());
            object.add("input", (JsonElement)inputArray);
            object.add("ingredient", this.ingredient.toJson());
            object.add("result", (JsonElement)this.output.toJson());
        }

        public ResourceLocation getId() {
            return this.id;
        }

        public RecipeSerializer<?> getType() {
            return this.serializer;
        }

        @Nullable
        public JsonObject serializeAdvancement() {
            return null;
        }

        @Nullable
        public ResourceLocation getAdvancementId() {
            return null;
        }
    }
}
