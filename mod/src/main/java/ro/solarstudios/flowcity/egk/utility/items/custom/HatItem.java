package ro.solarstudios.flowcity.egk.utility.items.custom;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HatItem
extends Item {
    public HatItem(Item.Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack heldItem = player.getItemInHand(hand);
        ItemStack currentHelmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!world.isClientSide) {
            boolean added;
            if (!currentHelmet.isEmpty() && !(added = player.getInventory().add(currentHelmet))) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cInventarul tau este plin!"));
                return InteractionResultHolder.fail(heldItem);
            }
            player.setItemSlot(EquipmentSlot.HEAD, heldItem.copy());
            heldItem.shrink(1);
        }
        return InteractionResultHolder.success(heldItem);
    }

    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.HEAD;
    }
}
