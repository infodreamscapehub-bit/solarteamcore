package ro.solarstudios.flowcity.fvehicle.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Collection;
import java.util.Collections;
import java.util.stream.Stream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.crafting.IIngredientSerializer;

public class WorkstationIngredient
extends Ingredient {
    private final Ingredient.Value itemList;
    private final int count;

    protected WorkstationIngredient(Stream<? extends Ingredient.Value> itemList, int count) {
        super(itemList);
        this.itemList = null;
        this.count = count;
    }

    private WorkstationIngredient(Ingredient.Value itemList, int count) {
        super(Stream.of(itemList));
        this.itemList = itemList;
        this.count = count;
    }

    public int getCount() {
        return this.count;
    }

    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    public static WorkstationIngredient fromJson(JsonObject object) {
        Ingredient.Value value = WorkstationIngredient.valueFromJson((JsonObject)object);
        int count = GsonHelper.getAsInt((JsonObject)object, (String)"count", (int)1);
        return new WorkstationIngredient(Stream.of(value), count);
    }

    public JsonElement toJson() {
        JsonObject object = this.itemList.serialize();
        object.addProperty("count", (Number)this.count);
        return object;
    }

    public static WorkstationIngredient of(ItemLike provider, int count) {
        return new WorkstationIngredient((Ingredient.Value)new Ingredient.ItemValue(new ItemStack(provider)), count);
    }

    public static WorkstationIngredient of(ItemStack stack, int count) {
        return new WorkstationIngredient((Ingredient.Value)new Ingredient.ItemValue(stack), count);
    }

    public static WorkstationIngredient of(TagKey<Item> tag, int count) {
        return new WorkstationIngredient((Ingredient.Value)new Ingredient.TagValue(tag), count);
    }

    public static WorkstationIngredient of(ResourceLocation id, int count) {
        return new WorkstationIngredient(new MissingSingleItemList(id), count);
    }

    public static class Serializer
    implements IIngredientSerializer<WorkstationIngredient> {
        public static final Serializer INSTANCE = new Serializer();

        public WorkstationIngredient parse(FriendlyByteBuf buffer) {
            int itemCount = buffer.readVarInt();
            int count = buffer.readVarInt();
            Stream<Ingredient.ItemValue> values = Stream.generate(() -> new Ingredient.ItemValue(buffer.readItem())).limit(itemCount);
            return new WorkstationIngredient(values, count);
        }

        public WorkstationIngredient parse(JsonObject object) {
            return WorkstationIngredient.fromJson(object);
        }

        public void write(FriendlyByteBuf buffer, WorkstationIngredient ingredient) {
            buffer.writeVarInt(ingredient.getItems().length);
            buffer.writeVarInt(ingredient.count);
            ItemStack[] itemStackArray = ingredient.getItems();
            int n = itemStackArray.length;
            int n2 = 0;
            while (n2 < n) {
                ItemStack stack = itemStackArray[n2];
                buffer.writeItem(stack);
                ++n2;
            }
            return;
        }
    }

    public static class MissingSingleItemList
    implements Ingredient.Value {
        private final ResourceLocation id;

        public MissingSingleItemList(ResourceLocation id) {
            this.id = id;
        }

        public Collection<ItemStack> getItems() {
            return Collections.emptyList();
        }

        public JsonObject serialize() {
            JsonObject object = new JsonObject();
            object.addProperty("item", this.id.toString());
            return object;
        }
    }
}
