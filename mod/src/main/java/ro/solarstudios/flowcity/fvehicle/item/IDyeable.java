package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.util.CommonUtils;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;

public interface IDyeable {
    default public boolean hasColor(ItemStack stack) {
        CompoundTag compound = stack.getTag();
        return compound != null && compound.contains("Color", 3);
    }

    default public int getColor(ItemStack stack) {
        CompoundTag compound = stack.getTag();
        return compound != null ? compound.getInt("Color") : -1;
    }

    default public void setColor(ItemStack stack, int color) {
        CompoundTag compound = CommonUtils.getOrCreateStackTag(stack);
        compound.putInt("Color", color);
    }

    public static ItemStack dyeStack(ItemStack stack, List<DyeItem> dyes) {
        ItemStack resultStack = ItemStack.EMPTY;
        int[] combinedColors = new int[3];
        int maxColor = 0;
        int colorCount = 0;
        IDyeable dyeable = null;
        if (stack.getItem() instanceof IDyeable) {
            dyeable = (IDyeable)stack.getItem();
            resultStack = stack.copy();
            resultStack.setCount(1);
            if (dyeable.hasColor(stack)) {
                int color = dyeable.getColor(resultStack);
                float red = (float)(color >> 16 & 0xFF) / 255.0f;
                float green = (float)(color >> 8 & 0xFF) / 255.0f;
                float blue = (float)(color & 0xFF) / 255.0f;
                maxColor = (int)((float)maxColor + Math.max(red, Math.max(green, blue)) * 255.0f);
                combinedColors[0] = (int)((float)combinedColors[0] + red * 255.0f);
                combinedColors[1] = (int)((float)combinedColors[1] + green * 255.0f);
                combinedColors[2] = (int)((float)combinedColors[2] + blue * 255.0f);
                ++colorCount;
            }
            for (DyeItem dyeitem : dyes) {
                float[] colorComponents = dyeitem.getDyeColor().getTextureDiffuseColors();
                int red = (int)(colorComponents[0] * 255.0f);
                int green = (int)(colorComponents[1] * 255.0f);
                int blue = (int)(colorComponents[2] * 255.0f);
                maxColor += Math.max(red, Math.max(green, blue));
                combinedColors[0] = combinedColors[0] + red;
                combinedColors[1] = combinedColors[1] + green;
                combinedColors[2] = combinedColors[2] + blue;
                ++colorCount;
            }
        }
        if (dyeable == null) {
            return ItemStack.EMPTY;
        }
        int red = combinedColors[0] / colorCount;
        int green = combinedColors[1] / colorCount;
        int blue = combinedColors[2] / colorCount;
        float averageColor = (float)maxColor / (float)colorCount;
        float maxValue = Math.max(red, Math.max(green, blue));
        red = (int)((float)red * averageColor / maxValue);
        green = (int)((float)green * averageColor / maxValue);
        blue = (int)((float)blue * averageColor / maxValue);
        int finalColor = (red << 8) + green;
        finalColor = (finalColor << 8) + blue;
        dyeable.setColor(resultStack, finalColor);
        return resultStack;
    }

    public static int getColorFromStack(ItemStack stack) {
        if (stack.getItem() instanceof IDyeable) {
            return ((IDyeable)stack.getItem()).getColor(stack);
        }
        return -1;
    }
}
