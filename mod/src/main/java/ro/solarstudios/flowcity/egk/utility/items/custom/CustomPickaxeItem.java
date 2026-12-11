package ro.solarstudios.flowcity.egk.utility.items.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;

public class CustomPickaxeItem
extends PickaxeItem {
    public CustomPickaxeItem(Tier tier, int damage, float speed, Item.Properties props) {
        super(tier, damage, speed, props);
    }

    public int getMaxDamage(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("CustomMaxDurability")) {
            return tag.getInt("CustomMaxDurability");
        }
        return super.getMaxDamage(stack);
    }
}
