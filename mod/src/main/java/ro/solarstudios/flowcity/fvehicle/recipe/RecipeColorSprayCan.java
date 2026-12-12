package ro.solarstudios.flowcity.fvehicle.recipe;

import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;

public class RecipeColorSprayCan
extends CustomRecipe {
    public RecipeColorSprayCan(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public boolean matches(CraftingContainer inventory, Level worldIn) {
        ItemStack dyeableItem = ItemStack.EMPTY;
        java.util.List<ItemStack> dyes = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof IDyeable) {
                if (!dyeableItem.isEmpty()) {
                    return false;
                }
                dyeableItem = stack.copy();
                continue;
            }
            if (!stack.is(Tags.Items.DYES)) {
                return false;
            }
            dyes.add(stack);
        }
        return !dyeableItem.isEmpty() && !dyes.isEmpty();
    }

    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        ItemStack dyeableItem = ItemStack.EMPTY;
        java.util.List<DyeItem> dyes = new java.util.ArrayList<DyeItem>();
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof IDyeable) {
                if (!dyeableItem.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                dyeableItem = stack.copy();
                continue;
            }
            if (!(stack.getItem() instanceof DyeItem)) {
                return ItemStack.EMPTY;
            }
            dyes.add((DyeItem)stack.getItem());
        }
        return !dyeableItem.isEmpty() && !dyes.isEmpty() ? IDyeable.dyeStack(dyeableItem, dyes) : ItemStack.EMPTY;
    }

    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    public RecipeSerializer<?> getSerializer() {
        return (RecipeSerializer)ModRecipeSerializers.COLOR_SPRAY_CAN.get();
    }
}
