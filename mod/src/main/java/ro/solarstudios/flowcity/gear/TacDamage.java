package ro.solarstudios.flowcity.gear;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.FlowCity;

/**
 * Adaptor TaCZ (fara dependenta de codul lui): protectia impotriva gloantelor vine din atributul oficial TaCZ
 * (tacz:tacz.bullet_resistance, pus de vesta, vezi TacVestItem), pe care TaCZ il aplica singur. Aici ramane doar uzura:
 * gloantele care ignora armura (tag minecraft:bypasses_armor) nu uzeaza vesta in mod vanilla, deci o uzam noi. Nu
 * pretinde protectie pentru alte tipuri de damage (explozii, foc etc. raman sub regulile vanilla ale armurii).
 */
@Mod.EventBusSubscriber(modid = FlowCity.MODID)
public final class TacDamage {
    private static final TagKey<DamageType> BULLETS = TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("tacz", "bullets"));

    private TacDamage() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer) || !TacConfig.taczOn() || !TacConfig.wearOn()) return;
        if (!e.getSource().is(BULLETS) || !e.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        ServerPlayer p = (ServerPlayer) e.getEntity();
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof TacVestItem)) return;
        int dmg = Math.max(1, (int) Math.round(e.getAmount() / TacConfig.bypassDivisor()));
        chest.hurtAndBreak(dmg, p, pl -> pl.broadcastBreakEvent(EquipmentSlot.CHEST));
    }
}
