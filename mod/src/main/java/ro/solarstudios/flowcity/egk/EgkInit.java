package ro.solarstudios.flowcity.egk;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import ro.solarstudios.flowcity.egk.net.EgkNet;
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
 * Sistemele portate din EGK core in FlowCityCore. Etapa 1: usile de garaj (usigaraj). Pornit din {@code FlowCity}.
 */
public final class EgkInit {
    private EgkInit() {}

    public static void init(IEventBus modBus) {
        GarageDoorItems.register(modBus);
        MinecraftForge.EVENT_BUS.register(GarageDoorEvents.class);
        modBus.addListener(EgkInit::setup);
    }

    private static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(EgkInit::packets);
    }

    private static void packets() {
        EgkNet.toClient(PacketShowNotification.class, PacketShowNotification::new, PacketShowNotification::toBytes, PacketShowNotification::handle);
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
