package ro.solarstudios.flowcity.gear;

import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import ro.solarstudios.flowcity.FlowCity;

/** Vesta tactica FlowCity (slot piept): 3 trepte de protectie, model 3D propriu pe client. */
public final class TacVestItem extends ArmorItem {
    /** Materialele celor trei trepte: usoara, medie, grea. */
    private enum Mat implements ArmorMaterial {
        LIGHT(3, 0f, 0f, 180), MEDIUM(5, 1f, 0f, 330), HEAVY(7, 2f, 0.1f, 520);

        private final int defense;
        private final float toughness;
        private final float knockback;
        private final int durability;

        Mat(int defense, float toughness, float knockback, int durability) {
            this.defense = defense;
            this.toughness = toughness;
            this.knockback = knockback;
            this.durability = durability;
        }

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return durability;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return type == ArmorItem.Type.CHESTPLATE ? defense : 0;
        }

        @Override
        public int getEnchantmentValue() {
            return 5;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return FlowCity.MODID + ":tacvest";
        }

        @Override
        public float getToughness() {
            return toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return knockback;
        }
    }

    private final int tier;
    private final String id;

    public TacVestItem(int tier, String id) {
        super(Mat.values()[tier], ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1));
        this.tier = tier;
        this.id = id;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return FlowCity.MODID + ":textures/models/armor/" + id + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return TacModels.model(tier);
            }
        });
    }
}
