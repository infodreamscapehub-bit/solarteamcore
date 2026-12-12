package ro.solarstudios.flowcity.fvehicle.network;

import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAccelerating;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAltitude;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAttachChest;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAttachTrailer;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageCraftVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageCycleSeats;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDacia1310V2Action;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDrift;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageEntityFluid;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageFlaps;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageFuelVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageGasPumpAction;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageGasPumpAdminSave;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageHitchTrailer;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageHorn;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageInteractKey;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageOpenStorage;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageOpenTrunk;
import ro.solarstudios.flowcity.fvehicle.network.message.MessagePickupVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessagePower;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSiren;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncHeldVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncInventory;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncPlayerSeat;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageThrowVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTireRepairPlug;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTireRepairStart;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTravelProperties;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTurnAngle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTurnDirection;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageVehiclePanelAction;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageWheelService;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_MotorcycleMountAnimPacket;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_MotorcycleStandAnimPacket;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_VehiclePanelGesturePacket;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    public static final String PROTOCOL_VERSION = "5";
    public static SimpleChannel instance;
    private static int nextId;

    public static void register() {
        instance = NetworkRegistry.ChannelBuilder.named((ResourceLocation)new ResourceLocation("fvehicle", "play")).networkProtocolVersion(() -> PROTOCOL_VERSION).clientAcceptedVersions(PROTOCOL_VERSION::equals).serverAcceptedVersions(PROTOCOL_VERSION::equals).simpleChannel();
        PacketHandler.register(MessageTurnDirection.class, new MessageTurnDirection());
        PacketHandler.register(MessageTurnAngle.class, new MessageTurnAngle());
        PacketHandler.register(MessageAccelerating.class, new MessageAccelerating());
        PacketHandler.register(MessageDrift.class, new MessageDrift());
        PacketHandler.register(MessageHorn.class, new MessageHorn());
        PacketHandler.register(MessageSiren.class, new MessageSiren());
        PacketHandler.register(MessageThrowVehicle.class, new MessageThrowVehicle());
        PacketHandler.register(MessagePickupVehicle.class, new MessagePickupVehicle());
        PacketHandler.register(MessageFlaps.class, new MessageFlaps());
        PacketHandler.register(MessageAttachChest.class, new MessageAttachChest());
        PacketHandler.register(MessageAttachTrailer.class, new MessageAttachTrailer());
        PacketHandler.register(MessageFuelVehicle.class, new MessageFuelVehicle());
        PacketHandler.register(MessageInteractKey.class, new MessageInteractKey());
        PacketHandler.register(MessageAltitude.class, new MessageAltitude());
        PacketHandler.register(MessageCraftVehicle.class, new MessageCraftVehicle());
        PacketHandler.register(MessageHitchTrailer.class, new MessageHitchTrailer());
        PacketHandler.register(MessageSyncInventory.class, new MessageSyncInventory());
        PacketHandler.register(MessageOpenStorage.class, new MessageOpenStorage());
        PacketHandler.register(MessageTravelProperties.class, new MessageTravelProperties());
        PacketHandler.register(MessagePower.class, new MessagePower());
        PacketHandler.register(MessageEntityFluid.class, new MessageEntityFluid());
        PacketHandler.register(MessageSyncPlayerSeat.class, new MessageSyncPlayerSeat());
        PacketHandler.register(MessageCycleSeats.class, new MessageCycleSeats());
        PacketHandler.register(MessageSyncHeldVehicle.class, new MessageSyncHeldVehicle());
        PacketHandler.register(MessageGasPumpAction.class, new MessageGasPumpAction());
        PacketHandler.register(MessageGasPumpAdminSave.class, new MessageGasPumpAdminSave());
        PacketHandler.register(MessageOpenTrunk.class, new MessageOpenTrunk());
        PacketHandler.register(MessageDacia1310V2Action.class, new MessageDacia1310V2Action());
        instance.registerMessage(nextId++, MessageVehiclePanelAction.class, MessageVehiclePanelAction::encode, MessageVehiclePanelAction::decode, MessageVehiclePanelAction::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        instance.registerMessage(nextId++, MessageAmbulanceControl.class, MessageAmbulanceControl::encode, MessageAmbulanceControl::decode, MessageAmbulanceControl::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        instance.registerMessage(nextId++, MessageWheelService.class, MessageWheelService::encode, MessageWheelService::decode, MessageWheelService::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        instance.registerMessage(nextId++, MessageTireRepairPlug.class, MessageTireRepairPlug::encode, MessageTireRepairPlug::decode, MessageTireRepairPlug::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        instance.registerMessage(nextId++, MessageTireRepairStart.class, MessageTireRepairStart::encode, MessageTireRepairStart::decode, MessageTireRepairStart::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        instance.registerMessage(nextId++, S2C_VehiclePanelGesturePacket.class, S2C_VehiclePanelGesturePacket::encode, S2C_VehiclePanelGesturePacket::decode, S2C_VehiclePanelGesturePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        instance.registerMessage(nextId++, S2C_MotorcycleStandAnimPacket.class, S2C_MotorcycleStandAnimPacket::encode, S2C_MotorcycleStandAnimPacket::decode, S2C_MotorcycleStandAnimPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        instance.registerMessage(nextId++, S2C_MotorcycleMountAnimPacket.class, S2C_MotorcycleMountAnimPacket::encode, S2C_MotorcycleMountAnimPacket::decode, S2C_MotorcycleMountAnimPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static <T> void register(Class<T> clazz, IMessage<T> message) {
        instance.registerMessage(nextId++, clazz, message::encode, message::decode, message::handle);
    }

    static {
        nextId = 0;
    }
}
