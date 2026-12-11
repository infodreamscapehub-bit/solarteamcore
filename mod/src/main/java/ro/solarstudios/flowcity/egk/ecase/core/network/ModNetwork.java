package ro.solarstudios.flowcity.egk.ecase.core.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketAddSavedItem;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketCrateGuiClosed;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketCrateRollResult;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketDeleteCrate;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketDeleteSavedItem;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketGiveKey;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCrateAdminGui;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCratesGui;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketRequestOpenCrate;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketSyncSavedItems;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketUpdateCrate;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("flowcitycore", "ecase"), () -> "1", "1"::equals, "1"::equals);
    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(PacketOpenCratesGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenCratesGui::new).encoder(PacketOpenCratesGui::toBytes).consumerMainThread(PacketOpenCratesGui::handle).add();
        CHANNEL.messageBuilder(PacketRequestOpenCrate.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestOpenCrate::new).encoder(PacketRequestOpenCrate::toBytes).consumerMainThread(PacketRequestOpenCrate::handle).add();
        CHANNEL.messageBuilder(PacketCrateRollResult.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketCrateRollResult::new).encoder(PacketCrateRollResult::toBytes).consumerMainThread(PacketCrateRollResult::handle).add();
        CHANNEL.messageBuilder(PacketUpdateCrate.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketUpdateCrate::new).encoder(PacketUpdateCrate::toBytes).consumerMainThread(PacketUpdateCrate::handle).add();
        CHANNEL.messageBuilder(PacketDeleteCrate.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketDeleteCrate::new).encoder(PacketDeleteCrate::toBytes).consumerMainThread(PacketDeleteCrate::handle).add();
        CHANNEL.messageBuilder(PacketOpenCrateAdminGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenCrateAdminGui::new).encoder(PacketOpenCrateAdminGui::toBytes).consumerMainThread(PacketOpenCrateAdminGui::handle).add();
        CHANNEL.messageBuilder(PacketAddSavedItem.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketAddSavedItem::new).encoder(PacketAddSavedItem::toBytes).consumerMainThread(PacketAddSavedItem::handle).add();
        CHANNEL.messageBuilder(PacketDeleteSavedItem.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketDeleteSavedItem::new).encoder(PacketDeleteSavedItem::toBytes).consumerMainThread(PacketDeleteSavedItem::handle).add();
        CHANNEL.messageBuilder(PacketSyncSavedItems.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketSyncSavedItems::new).encoder(PacketSyncSavedItems::toBytes).consumerMainThread(PacketSyncSavedItems::handle).add();
        CHANNEL.messageBuilder(PacketGiveKey.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketGiveKey::new).encoder(PacketGiveKey::toBytes).consumerMainThread(PacketGiveKey::handle).add();
        CHANNEL.messageBuilder(PacketCrateGuiClosed.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketCrateGuiClosed::new).encoder(PacketCrateGuiClosed::toBytes).consumerMainThread(PacketCrateGuiClosed::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
