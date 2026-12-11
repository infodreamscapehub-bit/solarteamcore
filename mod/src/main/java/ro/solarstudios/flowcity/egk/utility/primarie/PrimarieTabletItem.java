package ro.solarstudios.flowcity.egk.utility.primarie;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.utility.primarie.command.PrimarieCommand;

public class PrimarieTabletItem
extends Item {
    public PrimarieTabletItem(Item.Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            boolean isPrimar = serverPlayer.hasPermissions(2) || ro.solarstudios.flowcity.maps.util.PermissionHelper.hasRawPermission(serverPlayer, "flowcity.primarie.primar");
            if (isPrimar) {
                PrimarieCommand.openGui(serverPlayer, serverPlayer, true);
            } else {
                serverPlayer.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Primarie] Nu ai permisiune! Aceasta tableta este rezervata exclusiv Primarului."));
            }
        }
        return InteractionResultHolder.sidedSuccess(itemstack, (boolean)level.isClientSide());
    }
}
