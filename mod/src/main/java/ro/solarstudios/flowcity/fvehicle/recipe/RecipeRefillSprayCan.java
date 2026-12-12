package ro.solarstudios.flowcity.fvehicle.recipe;

import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import ro.solarstudios.flowcity.fvehicle.item.SprayCanItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class RecipeRefillSprayCan
extends CustomRecipe {
    public RecipeRefillSprayCan(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public boolean matches(CraftingContainer inventory, Level worldIn) {
        ItemStack sprayCan = ItemStack.EMPTY;
        ItemStack emptySprayCan = ItemStack.EMPTY;
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof SprayCanItem)) continue;
            if (((SprayCanItem)stack.getItem()).hasColor(stack)) {
                if (!sprayCan.isEmpty()) {
                    return false;
                }
                sprayCan = stack.copy();
                continue;
            }
            if (!emptySprayCan.isEmpty()) {
                return false;
            }
            emptySprayCan = stack.copy();
        }
        return !sprayCan.isEmpty() && !emptySprayCan.isEmpty();
    }

    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        ItemStack sprayCan = ItemStack.EMPTY;
        ItemStack emptySprayCan = ItemStack.EMPTY;
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof SprayCanItem)) continue;
            if (((SprayCanItem)stack.getItem()).hasColor(stack)) {
                if (!sprayCan.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                sprayCan = stack.copy();
                continue;
            }
            if (!emptySprayCan.isEmpty()) {
                return ItemStack.EMPTY;
            }
            emptySprayCan = stack.copy();
        }
        if (!sprayCan.isEmpty() && !emptySprayCan.isEmpty()) {
            ItemStack copy = sprayCan.copy();
            ((SprayCanItem)copy.getItem()).refill(copy);
            return copy;
        }
        return ItemStack.EMPTY;
    }

    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    public RecipeSerializer<?> getSerializer() {
        return (RecipeSerializer)ModRecipeSerializers.REFILL_SPRAY_CAN.get();
    }
}
