package ro.solarstudios.flowcity.fvehicle.datagen;

import ro.solarstudios.flowcity.fvehicle.crafting.FluidEntry;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class FluidExtractorRecipeBuilder {
    private final RecipeSerializer<?> serializer;
    private final Ingredient ingredient;
    private final FluidEntry entry;

    public FluidExtractorRecipeBuilder(RecipeSerializer<?> serializer, Ingredient ingredient, FluidEntry entry) {
        this.serializer = serializer;
        this.ingredient = ingredient;
        this.entry = entry;
    }

    public static FluidExtractorRecipeBuilder extracting(Ingredient ingredient, FluidEntry entry) {
        return new FluidExtractorRecipeBuilder((RecipeSerializer)ModRecipeSerializers.FLUID_EXTRACTOR.get(), ingredient, entry);
    }

    public void save(Consumer<FinishedRecipe> consumer, String name) {
        this.save(consumer, new ResourceLocation(name));
    }

    public void save(Consumer<FinishedRecipe> consumer, ResourceLocation id) {
        consumer.accept(new Result(id, this.serializer, this.ingredient, this.entry));
    }

    public static class Result
    implements FinishedRecipe {
        private final ResourceLocation id;
        private final RecipeSerializer<?> serializer;
        private final Ingredient ingredient;
        private final FluidEntry entry;

        private Result(ResourceLocation id, RecipeSerializer<?> serializer, Ingredient ingredient, FluidEntry entry) {
            this.id = id;
            this.serializer = serializer;
            this.ingredient = ingredient;
            this.entry = entry;
        }

        public void serializeRecipeData(JsonObject object) {
            object.add("ingredient", this.ingredient.toJson());
            object.add("result", (JsonElement)this.entry.toJson());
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
