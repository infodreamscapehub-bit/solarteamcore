package ro.solarstudios.flowcity.fvehicle.datagen;

import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationIngredient;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;

public class WorkstationRecipeBuilder {
    private final RecipeSerializer<?> serializer;
    private final ResourceLocation entityId;
    private final List<WorkstationIngredient> ingredients;
    private final List<ICondition> conditions = new ArrayList<ICondition>();

    public WorkstationRecipeBuilder(RecipeSerializer<?> serializer, ResourceLocation entityId, List<WorkstationIngredient> ingredients) {
        this.serializer = serializer;
        this.entityId = entityId;
        this.ingredients = ingredients;
    }

    public static WorkstationRecipeBuilder crafting(ResourceLocation entityId, List<WorkstationIngredient> ingredients) {
        return new WorkstationRecipeBuilder((RecipeSerializer)ModRecipeSerializers.WORKSTATION.get(), entityId, ingredients);
    }

    public WorkstationRecipeBuilder addCondition(ICondition condition) {
        this.conditions.add(condition);
        return this;
    }

    public void save(Consumer<FinishedRecipe> consumer, String name) {
        this.save(consumer, new ResourceLocation(name));
    }

    public void save(Consumer<FinishedRecipe> consumer, ResourceLocation id) {
        consumer.accept(new Result(id, this.serializer, this.entityId, this.ingredients, this.conditions));
    }

    public static class Result
    implements FinishedRecipe {
        private final ResourceLocation id;
        private final ResourceLocation entityId;
        private final List<WorkstationIngredient> ingredients;
        private final List<ICondition> conditions;
        private final RecipeSerializer<?> serializer;

        private Result(ResourceLocation id, RecipeSerializer<?> serializer, ResourceLocation entityId, List<WorkstationIngredient> ingredients, List<ICondition> conditions) {
            this.id = id;
            this.serializer = serializer;
            this.entityId = entityId;
            this.ingredients = ingredients;
            this.conditions = conditions;
        }

        public void serializeRecipeData(JsonObject object) {
            object.addProperty("fvehicle", this.entityId.toString());
            JsonArray conditions = new JsonArray();
            this.conditions.forEach(condition -> conditions.add((JsonElement)CraftingHelper.serialize((ICondition)condition)));
            if (conditions.size() > 0) {
                object.add("conditions", (JsonElement)conditions);
            }
            JsonArray materials = new JsonArray();
            this.ingredients.forEach(ingredient -> materials.add(ingredient.toJson()));
            object.add("materials", (JsonElement)materials);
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
