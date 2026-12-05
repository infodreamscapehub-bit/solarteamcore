package ro.solarstudios.flowcity.gear;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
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

    private static final UUID U_ARMOR = UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E");
    private static final UUID U_TOUGH = UUID.fromString("5A1C0E2B-7D54-4C0B-9B16-3E5B0D6A1F01");
    private static final UUID U_KB = UUID.fromString("5A1C0E2B-7D54-4C0B-9B16-3E5B0D6A1F02");
    private static final UUID U_BULLET = UUID.fromString("5A1C0E2B-7D54-4C0B-9B16-3E5B0D6A1F03");

    /** Atributul oficial TaCZ de rezistenta la gloante (cautat in registru dupa nume, fara dependenta de TaCZ); null daca TaCZ nu e instalat. */
    private static Attribute taczBulletResistance() {
        return ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("tacz", "tacz.bullet_resistance"));
    }

    /** Atribute calculate pe stack: protectia scade odata cu uzura (TacWear). Se recalculeaza cand se schimba durabilitatea. */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot, ItemStack stack) {
        if (slot != net.minecraft.world.entity.EquipmentSlot.CHEST) return ImmutableMultimap.of();
        int t = TacConfig.tierIndex(vest.tier());
        double f = TacWear.factor(stack);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ARMOR, new AttributeModifier(U_ARMOR, "Vest armor", TacConfig.defense(t) * f, AttributeModifier.Operation.ADDITION));
        if (TacConfig.toughness(t) > 0) b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(U_TOUGH, "Vest toughness", TacConfig.toughness(t) * f, AttributeModifier.Operation.ADDITION));
        if (TacConfig.knockback(t) > 0) b.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(U_KB, "Vest knockback", TacConfig.knockback(t), AttributeModifier.Operation.ADDITION));
        Attribute bullet = TacConfig.taczOn() ? taczBulletResistance() : null;
        if (bullet != null && TacConfig.bulletResistance(t) > 0) {
            b.put(bullet, new AttributeModifier(U_BULLET, "Vest bullet resistance", TacConfig.bulletResistance(t) * f, AttributeModifier.Operation.ADDITION));
        }
        return b.build();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        int t = TacConfig.tierIndex(vest.tier());
        double r = TacWear.ratio(stack);
        tip.add(Component.literal("Categorie: " + vest.tier()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x9AA4B2))));
        tip.add(Component.literal("Stare: " + TacWear.label(r) + " (" + Math.round(r * 100) + "%)").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(TacWear.color(r)))));
        double f = TacWear.factor(stack);
        tip.add(Component.literal("Protecție: " + String.format("%.1f", TacConfig.defense(t) * f) + " / " + TacConfig.defense(t)).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x9AA4B2))));
        if (TacConfig.taczOn() && taczBulletResistance() != null) {
            tip.add(Component.literal("Gloanțe: -" + Math.round(TacConfig.bulletResistance(t) * f * 100) + "% damage").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x9AA4B2))));
        }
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

            /** Copiem explicit pozitia/rotatia/animatiile corpului pe modelul vestei si fortam partile vizibile (nu ne bazam pe hook-ul implicit). */
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public net.minecraft.client.model.Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                HumanoidModel<?> m = TacModels.model(vest.id());
                original.copyPropertiesTo((HumanoidModel) m);
                m.head.visible = false;
                m.hat.visible = false;
                m.body.visible = true;
                m.rightArm.visible = true;
                m.leftArm.visible = true;
                m.rightLeg.visible = false;
                m.leftLeg.visible = false;
                TacModels.rendered++;
                return m;
            }
        });
    }
}
