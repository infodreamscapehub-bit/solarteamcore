package ro.solarstudios.flowcity.egk.ecapes.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.C2S_EquipCapePacket;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.S2C_OpenCapesGuiPacket;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.S2C_SyncCapesPacket;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("flowcitycore", "ecapes"), () -> "1", "1"::equals, "1"::equals);
    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(S2C_SyncCapesPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncCapesPacket::new).encoder(S2C_SyncCapesPacket::toBytes).consumerMainThread(S2C_SyncCapesPacket::handle).add();
        CHANNEL.messageBuilder(C2S_EquipCapePacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_EquipCapePacket::new).encoder(C2S_EquipCapePacket::toBytes).consumerMainThread(C2S_EquipCapePacket::handle).add();
        CHANNEL.messageBuilder(S2C_OpenCapesGuiPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_OpenCapesGuiPacket::new).encoder(S2C_OpenCapesGuiPacket::toBytes).consumerMainThread(S2C_OpenCapesGuiPacket::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }
}
