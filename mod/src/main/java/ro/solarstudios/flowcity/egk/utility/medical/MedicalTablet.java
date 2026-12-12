package ro.solarstudios.flowcity.egk.utility.medical;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;

public final class MedicalTablet
extends Item {
    public MedicalTablet() {
        super(new Item.Properties().stacksTo(1));
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer) {
            ServerPlayer medic = (ServerPlayer)player;
            MedicalService.open(medic);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), (boolean)level.isClientSide);
    }
}
