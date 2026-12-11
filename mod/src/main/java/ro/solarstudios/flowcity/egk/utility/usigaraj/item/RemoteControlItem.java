package ro.solarstudios.flowcity.egk.utility.usigaraj.item;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.net.PacketShowNotification;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.usigaraj.GarageDoorItems;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenRemoteScreenPacket;

public class RemoteControlItem
extends Item {
    public RemoteControlItem(Item.Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            GarageDoorSaveData data = GarageDoorSaveData.get(serverPlayer.serverLevel());
            ArrayList<ClientboundOpenRemoteScreenPacket.DoorInfo> nearbyDoors = new ArrayList<ClientboundOpenRemoteScreenPacket.DoorInfo>();
            for (GarageDoor door : data.getDoors().values()) {
                BlockPos pos;
                double distSq;
                if (door.getLevelDimension() != null && !door.getLevelDimension().equals(level.dimension().location().toString()) || !GarageDoorManager.hasAccess(serverPlayer, door) || door.getBlockData().isEmpty() || !((distSq = player.distanceToSqr((double)(pos = door.getBlockData().keySet().iterator().next()).getX(), (double)pos.getY(), (double)pos.getZ())) <= 900.0)) continue;
                nearbyDoors.add(new ClientboundOpenRemoteScreenPacket.DoorInfo(door.getId(), door.isOpen(), (int)Math.sqrt(distSq)));
            }
            if (nearbyDoors.isEmpty()) {
                ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cNicio usa in apropiere!", true), serverPlayer);
            } else {
                EgkNet.sendToPlayer(new ClientboundOpenRemoteScreenPacket(nearbyDoors), serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), (boolean)level.isClientSide());
    }

    public static boolean hasRemoteControl(ServerPlayer player) {
        if (player.hasPermissions(2)) {
            return true;
        }
        Item remoteItem = (Item)GarageDoorItems.TELECOMANDA.get();
        if (player.getMainHandItem().is(remoteItem) || player.getOffhandItem().is(remoteItem)) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            if (!player.getInventory().getItem(i).is(remoteItem)) continue;
            return true;
        }
        return false;
    }
}
