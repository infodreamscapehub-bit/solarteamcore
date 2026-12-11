package ro.solarstudios.flowcity.egk.utility.items.armor;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

public class EGKBaseArmorMaterial
implements ArmorMaterial {
    public static final EGKBaseArmorMaterial INSTANCE = new EGKBaseArmorMaterial();
    private static final int DURABILITY_MULTIPLIER = 33;
    private static final int ENCHANTABILITY = 10;
    private static final float TOUGHNESS = 2.0f;
    private static final float KNOCKBACK_RESISTANCE = 0.0f;

    private EGKBaseArmorMaterial() {
    }

    public int getDurabilityForType(ArmorItem.Type type) {
        switch (type) {
            case HELMET: {
                return 363;
            }
            case CHESTPLATE: {
                return 528;
            }
            case LEGGINGS: {
                return 495;
            }
            case BOOTS: {
                return 429;
            }
        }
        return 0;
    }

    public int getDefenseForType(ArmorItem.Type type) {
        switch (type) {
            case BOOTS: {
                return 3;
            }
            case LEGGINGS: {
                return 6;
            }
            case CHESTPLATE: {
                return 8;
            }
            case HELMET: {
                return 3;
            }
        }
        return 0;
    }

    public int getEnchantmentValue() {
        return 10;
    }

    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_DIAMOND;
    }

    public Ingredient getRepairIngredient() {
        return Ingredient.of((ItemLike[])new ItemLike[]{Items.DIAMOND});
    }

    public String getName() {
        return "egk_basic";
    }

    public float getToughness() {
        return 2.0f;
    }

    public float getKnockbackResistance() {
        return 0.0f;
    }
}
