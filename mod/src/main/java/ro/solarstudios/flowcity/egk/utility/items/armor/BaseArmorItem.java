package ro.solarstudios.flowcity.egk.utility.items.armor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.utility.items.armor.CustomArmorItem;

public class BaseArmorItem
extends CustomArmorItem {
    private final String armorName;

    public BaseArmorItem(String armorName, ArmorMaterial material, ArmorItem.Type type, Item.Properties properties) {
        super(material, type, properties);
        this.armorName = armorName;
    }

    public String getArmorName() {
        return this.armorName;
    }

    public static void setCustomDurability(ItemStack stack, int durability) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("CustomMaxDurability", durability);
        stack.setDamageValue(0);
    }

    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        String name = this.armorName.toLowerCase();
        if (slot == EquipmentSlot.LEGS) {
            return "egk:textures/models/armor/" + name + "_layer_2.png";
        }
        return "egk:textures/models/armor/" + name + "_layer_1.png";
    }
}
