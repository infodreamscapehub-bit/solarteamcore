package ro.solarstudios.flowcity.egk.utility.items.armor;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.Level;

public class HeadItemWithArmorAttributes
extends Item {
    private static final UUID ARMOR_MODIFIER_UUID = UUID.fromString("d4e56aa6-70c2-4aaf-8c38-90a3f311cc13");
    private final ArmorMaterial material;
    private final Multimap<Attribute, AttributeModifier> defaultModifiers;

    public HeadItemWithArmorAttributes(ArmorMaterial material, Item.Properties properties) {
        super(properties);
        this.material = material;
        ImmutableMultimap.Builder builder = ImmutableMultimap.builder();
        builder.put(Attributes.ARMOR, new AttributeModifier(ARMOR_MODIFIER_UUID, "Armor modifier", (double)material.getDefenseForType(ArmorItem.Type.HELMET), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(ARMOR_MODIFIER_UUID, "Armor toughness", (double)material.getToughness(), AttributeModifier.Operation.ADDITION));
        if (material.getKnockbackResistance() > 0.0f) {
            builder.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(ARMOR_MODIFIER_UUID, "Armor knockback", (double)material.getKnockbackResistance(), AttributeModifier.Operation.ADDITION));
        }
        this.defaultModifiers = builder.build();
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!helmet.isEmpty()) {
            return InteractionResultHolder.fail(held);
        }
        player.setItemSlot(EquipmentSlot.HEAD, held.copy());
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_DIAMOND, SoundSource.PLAYERS, 1.0f, 1.0f);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(held, (boolean)world.isClientSide());
    }

    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.HEAD;
    }

    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD ? this.defaultModifiers : super.getDefaultAttributeModifiers(slot);
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.ARMOR || enchantment.category == EnchantmentCategory.ARMOR_HEAD || enchantment.category == EnchantmentCategory.BREAKABLE || enchantment.category == EnchantmentCategory.WEARABLE || enchantment.category == EnchantmentCategory.VANISHABLE;
    }

    public boolean isDamageable(ItemStack stack) {
        return true;
    }

    public boolean isFoil(ItemStack stack) {
        return stack.isEnchanted();
    }

    public int getMaxDamage(ItemStack stack) {
        return this.material.getDurabilityForType(ArmorItem.Type.HELMET);
    }

    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return armorType == EquipmentSlot.HEAD;
    }
}
