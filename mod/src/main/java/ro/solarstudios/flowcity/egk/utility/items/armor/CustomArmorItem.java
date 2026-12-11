package ro.solarstudios.flowcity.egk.utility.items.armor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class CustomArmorItem
extends ArmorItem {
    public CustomArmorItem(ArmorMaterial material, ArmorItem.Type type, Item.Properties properties) {
        super(material, type, properties);
    }

    public int getMaxDamage(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("CustomMaxDurability")) {
            return tag.getInt("CustomMaxDurability");
        }
        return super.getMaxDamage(stack);
    }
}
