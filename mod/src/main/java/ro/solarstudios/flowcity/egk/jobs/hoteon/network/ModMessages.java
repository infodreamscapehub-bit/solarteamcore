package ro.solarstudios.flowcity.egk.jobs.hoteon.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenLocationScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenLootScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenThiefScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.RemoveLocationPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.SetLootPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ThiefActionPacket;

public class ModMessages {
    private static SimpleChannel INSTANCE;
    private static int packetId;

    private static int nextId() {
        return packetId++;
    }

    public static void register() {
        SimpleChannel net;
        INSTANCE = net = NetworkRegistry.ChannelBuilder.named((ResourceLocation)new ResourceLocation("ejobs", "hoteon_messages")).networkProtocolVersion(() -> "1").clientAcceptedVersions("1"::equals).serverAcceptedVersions("1"::equals).simpleChannel();
        net.messageBuilder(OpenThiefScreenPacket.class, ModMessages.nextId(), NetworkDirection.PLAY_TO_CLIENT).decoder(OpenThiefScreenPacket::new).encoder(OpenThiefScreenPacket::toBytes).consumerMainThread(OpenThiefScreenPacket::handle).add();
        net.messageBuilder(ThiefActionPacket.class, ModMessages.nextId(), NetworkDirection.PLAY_TO_SERVER).decoder(ThiefActionPacket::new).encoder(ThiefActionPacket::toBytes).consumerMainThread(ThiefActionPacket::handle).add();
        net.messageBuilder(OpenLootScreenPacket.class, ModMessages.nextId(), NetworkDirection.PLAY_TO_CLIENT).decoder(OpenLootScreenPacket::new).encoder(OpenLootScreenPacket::toBytes).consumerMainThread(OpenLootScreenPacket::handle).add();
        net.messageBuilder(SetLootPacket.class, ModMessages.nextId(), NetworkDirection.PLAY_TO_SERVER).decoder(SetLootPacket::new).encoder(SetLootPacket::toBytes).consumerMainThread(SetLootPacket::handle).add();
        net.messageBuilder(OpenLocationScreenPacket.class, ModMessages.nextId(), NetworkDirection.PLAY_TO_CLIENT).decoder(OpenLocationScreenPacket::new).encoder(OpenLocationScreenPacket::toBytes).consumerMainThread(OpenLocationScreenPacket::handle).add();
        net.messageBuilder(RemoveLocationPacket.class, ModMessages.nextId(), NetworkDirection.PLAY_TO_SERVER).decoder(RemoveLocationPacket::new).encoder(RemoveLocationPacket::toBytes).consumerMainThread(RemoveLocationPacket::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    static {
        packetId = 0;
    }
}
