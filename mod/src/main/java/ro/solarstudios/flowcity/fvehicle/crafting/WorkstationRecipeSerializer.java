package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationIngredient;
import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationRecipe;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.ForgeRegistries;

public class WorkstationRecipeSerializer
implements RecipeSerializer<WorkstationRecipe> {
    public WorkstationRecipe fromJson(ResourceLocation recipeId, JsonObject parent) {
        ImmutableList.Builder builder = ImmutableList.builder();
        JsonArray input = GsonHelper.getAsJsonArray((JsonObject)parent, (String)"materials");
        for (int i = 0; i < input.size(); ++i) {
            JsonObject object = input.get(i).getAsJsonObject();
            builder.add(WorkstationIngredient.fromJson(object));
        }
        if (!parent.has("fvehicle")) {
            throw new JsonSyntaxException("Missing vehicle entry");
        }
        ResourceLocation vehicle = new ResourceLocation(GsonHelper.getAsString((JsonObject)parent, (String)"fvehicle"));
        Optional optional = EntityType.byString((String)GsonHelper.getAsString((JsonObject)parent, (String)"fvehicle"));
        if (!optional.isPresent()) {
            throw new JsonSyntaxException("Invalid vehicle entity: " + String.valueOf(vehicle));
        }
        return new WorkstationRecipe(recipeId, (EntityType)optional.get(), (ImmutableList<WorkstationIngredient>)builder.build());
    }

    @Nullable
    public WorkstationRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
        EntityType entityType = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(buffer.readResourceLocation());
        ImmutableList.Builder builder = ImmutableList.builder();
        int size = buffer.readVarInt();
        int i = 0;
        while (i < size) {
            builder.add(((WorkstationIngredient)Ingredient.fromNetwork((FriendlyByteBuf)buffer)));
            ++i;
        }
        return new WorkstationRecipe(recipeId, entityType, (ImmutableList<WorkstationIngredient>)builder.build());
    }

    public void toNetwork(FriendlyByteBuf buffer, WorkstationRecipe recipe) {
        buffer.writeResourceLocation(ForgeRegistries.ENTITY_TYPES.getKey(recipe.getVehicle()));
        buffer.writeVarInt(recipe.getMaterials().size());
        UnmodifiableIterator unmodifiableIterator = recipe.getMaterials().iterator();
        while (unmodifiableIterator.hasNext()) {
            WorkstationIngredient stack = (WorkstationIngredient)(unmodifiableIterator.next());
            stack.toNetwork(buffer);
        }
        return;
    }
}
