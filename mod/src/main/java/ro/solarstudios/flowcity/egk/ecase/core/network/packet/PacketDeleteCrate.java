package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCratesGui;

public class PacketDeleteCrate {
    private final String crateId;

    public PacketDeleteCrate(String crateId) {
        this.crateId = crateId;
    }

    public PacketDeleteCrate(FriendlyByteBuf buf) {
        this.crateId = buf.readUtf();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.crateId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiunea de a sterge crate-uri!"));
                return;
            }
            CrateManager.removeCrate(this.crateId);
            player.sendSystemMessage((Component)Component.literal((String)"\u00a7aCrate-ul a fost sters cu succes!"));
            Iterator iterator = player.server.getPlayerList().getPlayers().iterator();
            while (iterator.hasNext()) {
                ServerPlayer serverPlayer = (ServerPlayer)iterator.next();
                PacketOpenCratesGui syncPacket = new PacketOpenCratesGui(new ArrayList<Crate>(CrateManager.getCrates()), "", serverPlayer.hasPermissions(2));
                ModNetwork.sendToPlayer(syncPacket, serverPlayer);
            }
            return;
        });
        ctx.get().setPacketHandled(true);
    }
}
