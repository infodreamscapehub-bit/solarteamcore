package ro.solarstudios.flowcity.egk.utility.medical;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import org.jetbrains.annotations.Nullable;

public class BloodBagItem
extends Item {
    public static final int MAX_BLOOD_TICKS = 3600;
    public static final String TAG_BLOOD_TICKS = "BloodTicksRemaining";

    public BloodBagItem(Item.Properties properties) {
        super(properties);
    }

    public static int getBloodTicks(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_BLOOD_TICKS)) {
            return 3600;
        }
        return Mth.clamp((int)tag.getInt(TAG_BLOOD_TICKS), (int)0, (int)3600);
    }

    public static int getBloodPercent(int ticks) {
        if (ticks <= 0) {
            return 0;
        }
        return Mth.clamp((int)Math.round((float)ticks * 100.0f / 3600.0f), (int)1, (int)100);
    }

    public static ItemStack createWithTicks(int ticks) {
        return BloodBagItem.createWithTicks((Item)ModItems.PUNGA_SANGE.get(), ticks);
    }

    public static ItemStack createWithTicks(Item bagItem, int ticks) {
        int clamped = Mth.clamp((int)ticks, (int)1, (int)3600);
        ItemStack stack = new ItemStack((ItemLike)bagItem);
        if (clamped < 3600) {
            stack.getOrCreateTag().putInt(TAG_BLOOD_TICKS, clamped);
        }
        return stack;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int ticks = BloodBagItem.getBloodTicks(stack);
        int pct = BloodBagItem.getBloodPercent(ticks);
        ChatFormatting color = pct > 50 ? ChatFormatting.RED : (pct > 20 ? ChatFormatting.YELLOW : ChatFormatting.DARK_RED);
        tooltip.add((Component)Component.literal((String)("Nivel sange: " + pct + "%")).withStyle(color));
        tooltip.add((Component)Component.literal((String)"Click dreapta pe trepied pentru atasare").withStyle(ChatFormatting.GRAY));
    }
}
