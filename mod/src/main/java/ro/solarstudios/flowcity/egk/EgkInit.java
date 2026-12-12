package ro.solarstudios.flowcity.egk;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_RequestECoinSnapshot;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinSnapshot;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_PurchaseECoinProduct;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinPurchaseResult;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_ClaimECoinPurchase;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinMessage;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_ECoinAdminAction;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_SaveECoinProduct;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinDashboard;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_SaveECoinTopUp;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_RequestAdminPurchases;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_SendAdminPurchases;
import ro.solarstudios.flowcity.egk.net.PacketShowNotification;
import ro.solarstudios.flowcity.egk.utility.usigaraj.GarageDoorItems;
import ro.solarstudios.flowcity.egk.utility.usigaraj.event.GarageDoorEvents;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenControlGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenPinGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenRemoteScreenPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenShareGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenTransferGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestControlGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestRemoteMenuPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestShareGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundSetPinPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundShareKeyPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundToggleDoorFromRemotePacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundToggleDoorPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundTransferDoorPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundVerifyPinPacket;

/**
 * Sistemele portate din EGK core in FlowCityCore: usile de garaj (usigaraj), E-Coin shop. Pornit din {@code FlowCity}.
 */
public final class EgkInit {
    private EgkInit() {}

    public static void init(IEventBus modBus) {
        GarageDoorItems.register(modBus);
        ro.solarstudios.flowcity.egk.ecapes.ECapes.init(modBus);
        ro.solarstudios.flowcity.egk.ecase.ECase.init(modBus);
        ro.solarstudios.flowcity.egk.utility.items.EgkItemsInit.register(modBus);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            ro.solarstudios.flowcity.egk.utility.items.EgkItemsClient.init(modBus);
        }
        MinecraftForge.EVENT_BUS.register(GarageDoorEvents.class);
        ro.solarstudios.flowcity.egk.mecanic.EMecanic.init(modBus);
        ro.solarstudios.flowcity.egk.jobs.EJobs.init(modBus);
        ro.solarstudios.flowcity.egk.utility.medical.EMedical.init(modBus);
        ro.solarstudios.flowcity.fvehicle.compat.GarageManager.TUNING_SAVER = ro.solarstudios.flowcity.cars.CarsServer::snapshot;
        modBus.addListener(EgkInit::setup);
        MinecraftForge.EVENT_BUS.addListener(EgkInit::commands);
        MinecraftForge.EVENT_BUS.addListener(EgkInit::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(EgkInit::serverStopped);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) ->
            ro.solarstudios.flowcity.egk.core.db.DatabaseManager.rememberName(e.getEntity().getUUID(), e.getEntity().getGameProfile().getName()));
    }

    private static void commands(net.minecraftforge.event.RegisterCommandsEvent e) {
        ro.solarstudios.flowcity.egk.utility.ecoinshop.command.ECoinCommand.register(e.getDispatcher());
        ro.solarstudios.flowcity.egk.utility.ecoinshop.command.ECoinShopCommand.register(e.getDispatcher());
        ro.solarstudios.flowcity.egk.utility.primarie.command.PrimarieCommand.register(e.getDispatcher());
    }

    private static void serverStarted(net.minecraftforge.event.server.ServerStartedEvent e) {
        ro.solarstudios.flowcity.egk.utility.primarie.PrimarieDatabase.init();
        ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository.initialize().whenComplete((v, err) -> {
            if (err != null) ro.solarstudios.flowcity.egk.utility.EUtility.LOGGER.error("E-Coin: initializarea bazei de date a esuat: " + (err.getCause() != null && err.getCause().getCause() != null ? err.getCause().getCause().getMessage() : err.getMessage()));
        });
    }

    private static void serverStopped(net.minecraftforge.event.server.ServerStoppedEvent e) {
        ro.solarstudios.flowcity.egk.core.db.DatabaseManager.shutdown();
    }

    private static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(EgkInit::packets);
    }

    private static void packets() {
        EgkNet.toClient(ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncBackpackVisual.class, ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncBackpackVisual::decode, ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncBackpackVisual::encode, ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncBackpackVisual::handle);
        // Primaria
        EgkNet.toServer(ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_AddFirmPacket.class, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_AddFirmPacket::new, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_AddFirmPacket::toBytes, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_AddFirmPacket::handle);
        EgkNet.toServer(ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_ModifyFirmPacket.class, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_ModifyFirmPacket::new, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_ModifyFirmPacket::toBytes, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_ModifyFirmPacket::handle);
        EgkNet.toServer(ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_UpdateConfigPacket.class, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_UpdateConfigPacket::new, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_UpdateConfigPacket::toBytes, ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_UpdateConfigPacket::handle);
        EgkNet.toClient(ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen.class, ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen::new, ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen::toBytes, ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen::handle);
        EgkNet.toClient(PacketShowNotification.class, PacketShowNotification::new, PacketShowNotification::toBytes, PacketShowNotification::handle);
        // E-Coin shop
        EgkNet.toServer(C2S_RequestECoinSnapshot.class, C2S_RequestECoinSnapshot::new, C2S_RequestECoinSnapshot::encode, C2S_RequestECoinSnapshot::handle);
        EgkNet.toClient(S2C_ECoinSnapshot.class, S2C_ECoinSnapshot::new, S2C_ECoinSnapshot::encode, S2C_ECoinSnapshot::handle);
        EgkNet.toServer(C2S_PurchaseECoinProduct.class, C2S_PurchaseECoinProduct::new, C2S_PurchaseECoinProduct::encode, C2S_PurchaseECoinProduct::handle);
        EgkNet.toClient(S2C_ECoinPurchaseResult.class, S2C_ECoinPurchaseResult::new, S2C_ECoinPurchaseResult::encode, S2C_ECoinPurchaseResult::handle);
        EgkNet.toServer(C2S_ClaimECoinPurchase.class, C2S_ClaimECoinPurchase::new, C2S_ClaimECoinPurchase::encode, C2S_ClaimECoinPurchase::handle);
        EgkNet.toClient(S2C_ECoinMessage.class, S2C_ECoinMessage::new, S2C_ECoinMessage::encode, S2C_ECoinMessage::handle);
        EgkNet.toServer(C2S_ECoinAdminAction.class, C2S_ECoinAdminAction::new, C2S_ECoinAdminAction::encode, C2S_ECoinAdminAction::handle);
        EgkNet.toServer(C2S_SaveECoinProduct.class, C2S_SaveECoinProduct::new, C2S_SaveECoinProduct::encode, C2S_SaveECoinProduct::handle);
        EgkNet.toClient(S2C_ECoinDashboard.class, S2C_ECoinDashboard::new, S2C_ECoinDashboard::encode, S2C_ECoinDashboard::handle);
        EgkNet.toServer(C2S_SaveECoinTopUp.class, C2S_SaveECoinTopUp::new, C2S_SaveECoinTopUp::encode, C2S_SaveECoinTopUp::handle);
        EgkNet.toServer(C2S_RequestAdminPurchases.class, C2S_RequestAdminPurchases::new, C2S_RequestAdminPurchases::encode, C2S_RequestAdminPurchases::handle);
        EgkNet.toClient(S2C_SendAdminPurchases.class, S2C_SendAdminPurchases::new, S2C_SendAdminPurchases::encode, S2C_SendAdminPurchases::handle);
        // usi de garaj
        EgkNet.toClient(ClientboundOpenControlGuiPacket.class, ClientboundOpenControlGuiPacket::new, ClientboundOpenControlGuiPacket::encode, ClientboundOpenControlGuiPacket::handle);
        EgkNet.toClient(ClientboundOpenPinGuiPacket.class, ClientboundOpenPinGuiPacket::new, ClientboundOpenPinGuiPacket::encode, ClientboundOpenPinGuiPacket::handle);
        EgkNet.toClient(ClientboundOpenRemoteScreenPacket.class, ClientboundOpenRemoteScreenPacket::new, ClientboundOpenRemoteScreenPacket::encode, ClientboundOpenRemoteScreenPacket::handle);
        EgkNet.toClient(ClientboundOpenShareGuiPacket.class, ClientboundOpenShareGuiPacket::new, ClientboundOpenShareGuiPacket::encode, ClientboundOpenShareGuiPacket::handle);
        EgkNet.toClient(ClientboundOpenTransferGuiPacket.class, ClientboundOpenTransferGuiPacket::new, ClientboundOpenTransferGuiPacket::encode, ClientboundOpenTransferGuiPacket::handle);
        EgkNet.toServer(ServerboundRequestControlGuiPacket.class, ServerboundRequestControlGuiPacket::new, ServerboundRequestControlGuiPacket::encode, ServerboundRequestControlGuiPacket::handle);
        EgkNet.toServer(ServerboundRequestRemoteMenuPacket.class, ServerboundRequestRemoteMenuPacket::new, ServerboundRequestRemoteMenuPacket::encode, ServerboundRequestRemoteMenuPacket::handle);
        EgkNet.toServer(ServerboundRequestShareGuiPacket.class, ServerboundRequestShareGuiPacket::new, ServerboundRequestShareGuiPacket::encode, ServerboundRequestShareGuiPacket::handle);
        EgkNet.toServer(ServerboundSetPinPacket.class, ServerboundSetPinPacket::new, ServerboundSetPinPacket::encode, ServerboundSetPinPacket::handle);
        EgkNet.toServer(ServerboundShareKeyPacket.class, ServerboundShareKeyPacket::new, ServerboundShareKeyPacket::encode, ServerboundShareKeyPacket::handle);
        EgkNet.toServer(ServerboundToggleDoorFromRemotePacket.class, ServerboundToggleDoorFromRemotePacket::new, ServerboundToggleDoorFromRemotePacket::encode, ServerboundToggleDoorFromRemotePacket::handle);
        EgkNet.toServer(ServerboundToggleDoorPacket.class, ServerboundToggleDoorPacket::new, ServerboundToggleDoorPacket::encode, ServerboundToggleDoorPacket::handle);
        EgkNet.toServer(ServerboundTransferDoorPacket.class, ServerboundTransferDoorPacket::new, ServerboundTransferDoorPacket::encode, ServerboundTransferDoorPacket::handle);
        EgkNet.toServer(ServerboundVerifyPinPacket.class, ServerboundVerifyPinPacket::new, ServerboundVerifyPinPacket::encode, ServerboundVerifyPinPacket::handle);
    }
}
