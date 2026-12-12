package ro.solarstudios.flowcity.egk.mecanic.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ApplyTuningPacket;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_SavePricesPacket;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_OpenAdminGuiPacket;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_OpenTuningGuiPacket;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ShowNotificationPacket;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("flowcitycore", "emecanic"), () -> "1", "1"::equals, "1"::equals);
    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(S2C_OpenTuningGuiPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_OpenTuningGuiPacket::new).encoder(S2C_OpenTuningGuiPacket::toBytes).consumerMainThread(S2C_OpenTuningGuiPacket::handle).add();
        CHANNEL.messageBuilder(S2C_OpenAdminGuiPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_OpenAdminGuiPacket::new).encoder(S2C_OpenAdminGuiPacket::toBytes).consumerMainThread(S2C_OpenAdminGuiPacket::handle).add();
        CHANNEL.messageBuilder(S2C_ShowNotificationPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_ShowNotificationPacket::new).encoder(S2C_ShowNotificationPacket::toBytes).consumerMainThread(S2C_ShowNotificationPacket::handle).add();
        CHANNEL.messageBuilder(C2S_ApplyTuningPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_ApplyTuningPacket::new).encoder(C2S_ApplyTuningPacket::toBytes).consumerMainThread(C2S_ApplyTuningPacket::handle).add();
        CHANNEL.messageBuilder(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_RequestTuningPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_RequestTuningPacket::new).encoder(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_RequestTuningPacket::toBytes).consumerMainThread(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_RequestTuningPacket::handle).add();
        CHANNEL.messageBuilder(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ZoneActionPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ZoneActionPacket::new).encoder(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ZoneActionPacket::toBytes).consumerMainThread(ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ZoneActionPacket::handle).add();
        CHANNEL.messageBuilder(ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ZonesPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ZonesPacket::new).encoder(ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ZonesPacket::toBytes).consumerMainThread(ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ZonesPacket::handle).add();
        CHANNEL.messageBuilder(C2S_SavePricesPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_SavePricesPacket::new).encoder(C2S_SavePricesPacket::toBytes).consumerMainThread(C2S_SavePricesPacket::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
