package ro.solarstudios.flowcity.egk.utility.items.custom;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.items.custom.RepairItem;
import org.jetbrains.annotations.Nullable;

public class ArmorRepairItem
extends Item {
    public static final int COOLDOWN_TICKS = 12000;
    private final float repairPercent;

    public ArmorRepairItem(float repairPercent, Item.Properties properties) {
        super(properties);
        this.repairPercent = repairPercent;
    }

    public float getRepairPercent() {
        return this.repairPercent;
    }

    public static boolean isGroupOnCooldown(Player player) {
        return player.getCooldowns().isOnCooldown((Item)ModItems.ARMOR_REPAIR_KIT_25.get()) || player.getCooldowns().isOnCooldown((Item)ModItems.ARMOR_REPAIR_KIT_50.get()) || player.getCooldowns().isOnCooldown((Item)ModItems.ARMOR_REPAIR_KIT.get());
    }

    public static void applyGroupCooldown(Player player) {
        player.getCooldowns().addCooldown((Item)ModItems.ARMOR_REPAIR_KIT_25.get(), 12000);
        player.getCooldowns().addCooldown((Item)ModItems.ARMOR_REPAIR_KIT_50.get(), 12000);
        player.getCooldowns().addCooldown((Item)ModItems.ARMOR_REPAIR_KIT.get(), 12000);
    }

    public boolean overrideStackedOnOther(ItemStack thisStack, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        if (!slot.allowModification(player)) {
            return false;
        }
        ItemStack target = slot.getItem();
        if (target.isEmpty()) {
            return false;
        }
        if (target.isDamageableItem() && target.isDamaged()) {
            if (!RepairItem.isArmor(target)) {
                if (!player.level().isClientSide) {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cAcest kit repara doar armuri! Pentru unelte si arme foloseste Kitul de Reparatii Unelte."), true);
                }
                return true;
            }
            if (ArmorRepairItem.isGroupOnCooldown(player)) {
                if (!player.level().isClientSide) {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cKitul de reparatii armuri este in cooldown (10 minute intre utilizari)!"), true);
                }
                return true;
            }
            this.applyRepair(target);
            thisStack.shrink(1);
            slot.setChanged();
            ArmorRepairItem.applyGroupCooldown(player);
            if (!player.level().isClientSide) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
                int percentDisplay = (int)(this.repairPercent * 100.0f);
                player.displayClientMessage((Component)Component.literal((String)("\u00a7aArmura a fost reparata (" + percentDisplay + "%)! Cooldown: 10 minute.")), true);
            }
            return true;
        }
        return false;
    }

    public boolean overrideOtherStackedOnMe(ItemStack thisStack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        if (!slot.allowModification(player)) {
            return false;
        }
        if (other.isDamageableItem() && other.isDamaged()) {
            if (!RepairItem.isArmor(other)) {
                if (!player.level().isClientSide) {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cAcest kit repara doar armuri! Pentru unelte si arme foloseste Kitul de Reparatii Unelte."), true);
                }
                return true;
            }
            if (ArmorRepairItem.isGroupOnCooldown(player)) {
                if (!player.level().isClientSide) {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cKitul de reparatii armuri este in cooldown (10 minute intre utilizari)!"), true);
                }
                return true;
            }
            this.applyRepair(other);
            access.set(other);
            thisStack.shrink(1);
            if (thisStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.set(thisStack);
            }
            slot.setChanged();
            ArmorRepairItem.applyGroupCooldown(player);
            if (!player.level().isClientSide) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
                int percentDisplay = (int)(this.repairPercent * 100.0f);
                player.displayClientMessage((Component)Component.literal((String)("\u00a7aArmura a fost reparata (" + percentDisplay + "%)! Cooldown: 10 minute.")), true);
            }
            return true;
        }
        return false;
    }

    private void applyRepair(ItemStack target) {
        int currentDamage = target.getDamageValue();
        int maxDurability = target.getMaxDamage();
        if (this.repairPercent >= 1.0f) {
            target.setDamageValue(0);
        } else {
            int repairAmount = Math.max(1, (int)Math.ceil((float)maxDurability * this.repairPercent));
            int newDamage = Math.max(0, currentDamage - repairAmount);
            target.setDamageValue(newDamage);
        }
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int percentDisplay = (int)(this.repairPercent * 100.0f);
        tooltip.add((Component)Component.literal((String)"Click Dreapta peste o armura").withStyle(ChatFormatting.GRAY));
        tooltip.add((Component)Component.literal((String)("deteriorata pentru a repara " + percentDisplay + "% din durabilitate.")).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add((Component)Component.literal((String)("Repara: " + percentDisplay + "%")).withStyle(ChatFormatting.GOLD));
        tooltip.add((Component)Component.literal((String)"Cooldown: 10 minute per utilizare").withStyle(ChatFormatting.RED));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
