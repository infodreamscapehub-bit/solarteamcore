package ro.solarstudios.flowcity.egk.jobs.core.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenConfigPacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenGraveJobScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenMinigamePacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundGraveAdminActionPacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundGraveJobActionPacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundPryCompletePacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundSaveConfigPacket;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketOpenJobsScreen;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketRequestJobAction;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketRequestJobGPS;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketSetClientGPS;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketUpdateJobConfig;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketClaimMinerPayout;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketMinerAdminAction;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerAdminGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerDeliveryGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerPayoutGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketRequestMinerAction;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketSaveMinerAdminSettings;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketSyncMinerStats;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketClaimPadurarPayout;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarAdminGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarDeliveryGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarPayoutGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketPadurarAdminAction;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketRequestPadurarAction;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketSavePadurarAdminSettings;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketSyncPadurarStats;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketClaimPescarPayout;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketOpenPescarGui;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketOpenPescarMinigame;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketOpenPescarPayoutGui;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketRequestPescarAction;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketRequestPescarAdminAction;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketSavePescarAdminSettings;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketSyncPescarStats;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketSyncPescarZonesAndDrops;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("ejobs", "main"), () -> "1", "1"::equals, "1"::equals);
    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(PacketShowNotification.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketShowNotification::new).encoder(PacketShowNotification::toBytes).consumerMainThread(PacketShowNotification::handle).add();
        CHANNEL.messageBuilder(PacketSyncPadurarStats.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketSyncPadurarStats::new).encoder(PacketSyncPadurarStats::toBytes).consumerMainThread(PacketSyncPadurarStats::handle).add();
        CHANNEL.messageBuilder(PacketOpenPadurarDeliveryGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPadurarDeliveryGui::new).encoder(PacketOpenPadurarDeliveryGui::toBytes).consumerMainThread(PacketOpenPadurarDeliveryGui::handle).add();
        CHANNEL.messageBuilder(PacketRequestPadurarAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestPadurarAction::new).encoder(PacketRequestPadurarAction::toBytes).consumerMainThread(PacketRequestPadurarAction::handle).add();
        CHANNEL.messageBuilder(PacketClaimPadurarPayout.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketClaimPadurarPayout::new).encoder(PacketClaimPadurarPayout::toBytes).consumerMainThread(PacketClaimPadurarPayout::handle).add();
        CHANNEL.messageBuilder(PacketOpenPadurarPayoutGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPadurarPayoutGui::new).encoder(PacketOpenPadurarPayoutGui::toBytes).consumerMainThread(PacketOpenPadurarPayoutGui::handle).add();
        CHANNEL.messageBuilder(PacketOpenPadurarGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPadurarGui::new).encoder(PacketOpenPadurarGui::toBytes).consumerMainThread(PacketOpenPadurarGui::handle).add();
        CHANNEL.messageBuilder(PacketOpenPadurarAdminGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPadurarAdminGui::new).encoder(PacketOpenPadurarAdminGui::toBytes).consumerMainThread(PacketOpenPadurarAdminGui::handle).add();
        CHANNEL.messageBuilder(PacketPadurarAdminAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketPadurarAdminAction::new).encoder(PacketPadurarAdminAction::toBytes).consumerMainThread(PacketPadurarAdminAction::handle).add();
        CHANNEL.messageBuilder(PacketSavePadurarAdminSettings.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketSavePadurarAdminSettings::new).encoder(PacketSavePadurarAdminSettings::toBytes).consumerMainThread(PacketSavePadurarAdminSettings::handle).add();
        CHANNEL.messageBuilder(PacketSyncMinerStats.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketSyncMinerStats::new).encoder(PacketSyncMinerStats::toBytes).consumerMainThread(PacketSyncMinerStats::handle).add();
        CHANNEL.messageBuilder(PacketOpenMinerDeliveryGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenMinerDeliveryGui::new).encoder(PacketOpenMinerDeliveryGui::toBytes).consumerMainThread(PacketOpenMinerDeliveryGui::handle).add();
        CHANNEL.messageBuilder(PacketRequestMinerAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestMinerAction::new).encoder(PacketRequestMinerAction::toBytes).consumerMainThread(PacketRequestMinerAction::handle).add();
        CHANNEL.messageBuilder(PacketClaimMinerPayout.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketClaimMinerPayout::new).encoder(PacketClaimMinerPayout::toBytes).consumerMainThread(PacketClaimMinerPayout::handle).add();
        CHANNEL.messageBuilder(PacketOpenMinerPayoutGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenMinerPayoutGui::new).encoder(PacketOpenMinerPayoutGui::toBytes).consumerMainThread(PacketOpenMinerPayoutGui::handle).add();
        CHANNEL.messageBuilder(PacketOpenMinerGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenMinerGui::new).encoder(PacketOpenMinerGui::toBytes).consumerMainThread(PacketOpenMinerGui::handle).add();
        CHANNEL.messageBuilder(PacketOpenMinerAdminGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenMinerAdminGui::new).encoder(PacketOpenMinerAdminGui::toBytes).consumerMainThread(PacketOpenMinerAdminGui::handle).add();
        CHANNEL.messageBuilder(PacketMinerAdminAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketMinerAdminAction::new).encoder(PacketMinerAdminAction::toBytes).consumerMainThread(PacketMinerAdminAction::handle).add();
        CHANNEL.messageBuilder(PacketSaveMinerAdminSettings.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketSaveMinerAdminSettings::new).encoder(PacketSaveMinerAdminSettings::toBytes).consumerMainThread(PacketSaveMinerAdminSettings::handle).add();
        CHANNEL.messageBuilder(PacketRequestPescarAdminAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestPescarAdminAction::new).encoder(PacketRequestPescarAdminAction::toBytes).consumerMainThread(PacketRequestPescarAdminAction::handle).add();
        CHANNEL.messageBuilder(PacketSyncPescarZonesAndDrops.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketSyncPescarZonesAndDrops::new).encoder(PacketSyncPescarZonesAndDrops::toBytes).consumerMainThread(PacketSyncPescarZonesAndDrops::handle).add();
        CHANNEL.messageBuilder(PacketSavePescarAdminSettings.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketSavePescarAdminSettings::new).encoder(PacketSavePescarAdminSettings::toBytes).consumerMainThread(PacketSavePescarAdminSettings::handle).add();
        CHANNEL.messageBuilder(PacketOpenPescarPayoutGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPescarPayoutGui::new).encoder(PacketOpenPescarPayoutGui::toBytes).consumerMainThread(PacketOpenPescarPayoutGui::handle).add();
        CHANNEL.messageBuilder(PacketClaimPescarPayout.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketClaimPescarPayout::new).encoder(PacketClaimPescarPayout::toBytes).consumerMainThread(PacketClaimPescarPayout::handle).add();
        CHANNEL.messageBuilder(PacketOpenPescarGui.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPescarGui::new).encoder(PacketOpenPescarGui::toBytes).consumerMainThread(PacketOpenPescarGui::handle).add();
        CHANNEL.messageBuilder(PacketOpenPescarMinigame.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenPescarMinigame::new).encoder(PacketOpenPescarMinigame::toBytes).consumerMainThread(PacketOpenPescarMinigame::handle).add();
        CHANNEL.messageBuilder(PacketRequestPescarAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestPescarAction::new).encoder(PacketRequestPescarAction::toBytes).consumerMainThread(PacketRequestPescarAction::handle).add();
        CHANNEL.messageBuilder(PacketSyncPescarStats.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketSyncPescarStats::new).encoder(PacketSyncPescarStats::toBytes).consumerMainThread(PacketSyncPescarStats::handle).add();
        CHANNEL.messageBuilder(PacketOpenJobsScreen.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketOpenJobsScreen::new).encoder(PacketOpenJobsScreen::toBytes).consumerMainThread(PacketOpenJobsScreen::handle).add();
        CHANNEL.messageBuilder(PacketRequestJobAction.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestJobAction::new).encoder(PacketRequestJobAction::toBytes).consumerMainThread(PacketRequestJobAction::handle).add();
        CHANNEL.messageBuilder(PacketRequestJobGPS.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketRequestJobGPS::new).encoder(PacketRequestJobGPS::toBytes).consumerMainThread(PacketRequestJobGPS::handle).add();
        CHANNEL.messageBuilder(PacketSetClientGPS.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PacketSetClientGPS::new).encoder(PacketSetClientGPS::toBytes).consumerMainThread(PacketSetClientGPS::handle).add();
        CHANNEL.messageBuilder(PacketUpdateJobConfig.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(PacketUpdateJobConfig::new).encoder(PacketUpdateJobConfig::toBytes).consumerMainThread(PacketUpdateJobConfig::handle).add();
        CHANNEL.messageBuilder(ClientboundOpenConfigPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(ClientboundOpenConfigPacket::new).encoder(ClientboundOpenConfigPacket::toBytes).consumerMainThread(ClientboundOpenConfigPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundOpenMinigamePacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(ClientboundOpenMinigamePacket::new).encoder(ClientboundOpenMinigamePacket::toBytes).consumerMainThread(ClientboundOpenMinigamePacket::handle).add();
        CHANNEL.messageBuilder(ServerboundPryCompletePacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(ServerboundPryCompletePacket::new).encoder(ServerboundPryCompletePacket::encode).consumerMainThread(ServerboundPryCompletePacket::handle).add();
        CHANNEL.messageBuilder(ServerboundSaveConfigPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(ServerboundSaveConfigPacket::new).encoder(ServerboundSaveConfigPacket::toBytes).consumerMainThread(ServerboundSaveConfigPacket::handle).add();
        CHANNEL.messageBuilder(ClientboundOpenGraveJobScreenPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(ClientboundOpenGraveJobScreenPacket::new).encoder(ClientboundOpenGraveJobScreenPacket::toBytes).consumerMainThread(ClientboundOpenGraveJobScreenPacket::handle).add();
        CHANNEL.messageBuilder(ServerboundGraveJobActionPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(ServerboundGraveJobActionPacket::new).encoder(ServerboundGraveJobActionPacket::toBytes).consumerMainThread(ServerboundGraveJobActionPacket::handle).add();
        CHANNEL.messageBuilder(ServerboundGraveAdminActionPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(ServerboundGraveAdminActionPacket::new).encoder(ServerboundGraveAdminActionPacket::toBytes).consumerMainThread(ServerboundGraveAdminActionPacket::handle).add();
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
