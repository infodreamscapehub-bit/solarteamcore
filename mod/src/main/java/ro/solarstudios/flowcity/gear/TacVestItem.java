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

/** Vesta FlowCity (slot piept) cu model 3D propriu; protectia vine din categoria de gameplay (flowcity-tactical.toml). */
public final class TacVestItem extends ArmorItem {
    private static final class Mat implements ArmorMaterial {
        private final int t;

        Mat(int t) {
            this.t = t;
        }

        @Override public int getDurabilityForType(ArmorItem.Type type) { return TacConfig.durability(t); }
        @Override public int getDefenseForType(ArmorItem.Type type) { return type == ArmorItem.Type.CHESTPLATE ? TacConfig.defense(t) : 0; }
        @Override public int getEnchantmentValue() { return 0; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
        @Override public String getName() { return FlowCity.MODID + ":vest"; }
        @Override public float getToughness() { return TacConfig.toughness(t); }
        @Override public float getKnockbackResistance() { return TacConfig.knockback(t); }
    }

    private final TacCatalog.Vest vest;

    public TacVestItem(TacCatalog.Vest vest) {
        super(new Mat(TacConfig.tierIndex(vest.tier())), ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1));
        this.vest = vest;
    }

    public TacCatalog.Vest vest() {
        return vest;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return FlowCity.MODID + ":textures/models/armor/" + vest.id() + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return TacModels.model(vest.id());
            }
        });
    }
}
