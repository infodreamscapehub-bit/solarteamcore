package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;

public class ServerboundGraveJobActionPacket {
    private final boolean hireAction;

    public ServerboundGraveJobActionPacket(boolean hireAction) {
        this.hireAction = hireAction;
    }

    public ServerboundGraveJobActionPacket(FriendlyByteBuf buf) {
        this.hireAction = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hireAction);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                UUID uuid = player.getUUID();
                if (this.hireAction) {
                    MinecraftServer server = player.getServer();
                    if (server != null) {
                        JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> server.execute(() -> {
                            ServerPlayer activePlayer = server.getPlayerList().getPlayer(uuid);
                            if (activePlayer == null) {
                                return;
                            }
                            if ("spart_cavouri".equals(activeJob)) {
                                CompoundTag forgeData = activePlayer.getPersistentData();
                                CompoundTag persistentData = forgeData.getCompound("PlayerPersisted");
                                persistentData.putBoolean("IsGraveRobber", true);
                                forgeData.put("PlayerPersisted", (Tag)persistentData);
                                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7aTe-ai angajat cu succes ca Jefuitor de Morminte! Acum poti forta cavourile noaptea.", false), activePlayer);
                            } else {
                                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7cNu poti incepe munca deoarece nu detii licenta de Jefuitor de Cavouri din /jobs!", true), activePlayer);
                            }
                        }));
                    }
                } else {
                    CompoundTag forgeData = player.getPersistentData();
                    CompoundTag persistentData = forgeData.getCompound("PlayerPersisted");
                    persistentData.putBoolean("IsGraveRobber", false);
                    forgeData.put("PlayerPersisted", (Tag)persistentData);
                    ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7aTi-ai dat demisia! Nu mai poti jefui cavouri.", false), player);
                }
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
