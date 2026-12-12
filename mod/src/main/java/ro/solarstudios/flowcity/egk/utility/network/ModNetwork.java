package ro.solarstudios.flowcity.egk.utility.network;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.network.packet.*;

/** Reteaua sistemului medical EGK (spital, la pamant, targa, defibrilator) in FlowCityCore. */
public final class ModNetwork {
    private static final String V = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("flowcitycore", "emedical"), () -> V, V::equals, V::equals);
    private static final SimpleChannel EXTRA_CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("flowcitycore", "emedical_extra"), () -> V, V::equals, V::equals);
    private static final Set<Class<?>> EXTRA_TYPES = new HashSet<>();
    private static int packetId = 0;

    private ModNetwork() {}

    private static int id() {
        return packetId++;
    }

    private static <T> SimpleChannel.MessageBuilder<T> extraMessage(Class<T> type, NetworkDirection direction) {
        int id = EXTRA_TYPES.size();
        EXTRA_TYPES.add(type);
        return EXTRA_CHANNEL.messageBuilder(type, id, direction);
    }

    static SimpleChannel channelFor(Object message) {
        return EXTRA_TYPES.contains(message.getClass()) ? EXTRA_CHANNEL : CHANNEL;
    }

    public static void register() {
        CHANNEL.messageBuilder(S2C_SyncCarryRelation.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncCarryRelation::new).encoder(S2C_SyncCarryRelation::toBytes).consumerMainThread(S2C_SyncCarryRelation::handle).add();
        CHANNEL.messageBuilder(S2C_SyncInteractionState.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncInteractionState::new).encoder(S2C_SyncInteractionState::toBytes).consumerMainThread(S2C_SyncInteractionState::handle).add();
        CHANNEL.messageBuilder(S2C_RoleplayPopup.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_RoleplayPopup::new).encoder(S2C_RoleplayPopup::toBytes).consumerMainThread(S2C_RoleplayPopup::handle).add();
        CHANNEL.messageBuilder(S2C_SyncDownedState.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncDownedState::new).encoder(S2C_SyncDownedState::toBytes).consumerMainThread(S2C_SyncDownedState::handle).add();
        CHANNEL.messageBuilder(C2S_HospitalRespawn.class, id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_HospitalRespawn::new).encoder(C2S_HospitalRespawn::toBytes).consumerMainThread(C2S_HospitalRespawn::handle).add();
        CHANNEL.messageBuilder(S2C_OpenMedicalMinigame.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_OpenMedicalMinigame::new).encoder(S2C_OpenMedicalMinigame::toBytes).consumerMainThread(S2C_OpenMedicalMinigame::handle).add();
        CHANNEL.messageBuilder(C2S_MedicalMinigameResult.class, id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_MedicalMinigameResult::new).encoder(C2S_MedicalMinigameResult::toBytes).consumerMainThread(C2S_MedicalMinigameResult::handle).add();
        CHANNEL.messageBuilder(S2C_OpenMedicalAdminGui.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_OpenMedicalAdminGui::new).encoder(S2C_OpenMedicalAdminGui::toBytes).consumerMainThread(S2C_OpenMedicalAdminGui::handle).add();
        CHANNEL.messageBuilder(C2S_SaveMedicalConfig.class, id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_SaveMedicalConfig::new).encoder(C2S_SaveMedicalConfig::toBytes).consumerMainThread(C2S_SaveMedicalConfig::handle).add();
        CHANNEL.messageBuilder(S2C_SyncMedicalConfig.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncMedicalConfig::new).encoder(S2C_SyncMedicalConfig::toBytes).consumerMainThread(S2C_SyncMedicalConfig::handle).add();
        CHANNEL.messageBuilder(S2C_SyncSelfHealState.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncSelfHealState::new).encoder(S2C_SyncSelfHealState::toBytes).consumerMainThread(S2C_SyncSelfHealState::handle).add();
        extraMessage(MedicalPackets.Request.class, NetworkDirection.PLAY_TO_SERVER).decoder(MedicalPackets.Request::new).encoder(MedicalPackets.Request::encode).consumerMainThread(MedicalPackets.Request::handle).add();
        extraMessage(MedicalPackets.State.class, NetworkDirection.PLAY_TO_CLIENT).decoder(MedicalPackets.State::new).encoder(MedicalPackets.State::encode).consumerMainThread(MedicalPackets.State::handle).add();
        extraMessage(MedicalPackets.RespawnAdminState.class, NetworkDirection.PLAY_TO_CLIENT).decoder(MedicalPackets.RespawnAdminState::new).encoder(MedicalPackets.RespawnAdminState::encode).consumerMainThread(MedicalPackets.RespawnAdminState::handle).add();
        extraMessage(MedicalPackets.SaveRespawnTimings.class, NetworkDirection.PLAY_TO_SERVER).decoder(MedicalPackets.SaveRespawnTimings::new).encoder(MedicalPackets.SaveRespawnTimings::encode).consumerMainThread(MedicalPackets.SaveRespawnTimings::handle).add();
        extraMessage(C2S_MedkitShockPulse.class, NetworkDirection.PLAY_TO_SERVER).decoder(C2S_MedkitShockPulse::new).encoder(C2S_MedkitShockPulse::toBytes).consumerMainThread(C2S_MedkitShockPulse::handle).add();
        extraMessage(S2C_MedkitShockEffect.class, NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_MedkitShockEffect::new).encoder(S2C_MedkitShockEffect::toBytes).consumerMainThread(S2C_MedkitShockEffect::handle).add();
        extraMessage(S2C_MedicalCarryTransition.class, NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_MedicalCarryTransition::new).encoder(S2C_MedicalCarryTransition::toBytes).consumerMainThread(S2C_MedicalCarryTransition::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        channelFor(message).sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        channelFor(message).send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToAllPlayers(MSG message) {
        channelFor(message).send(PacketDistributor.ALL.noArg(), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        channelFor(message).send(PacketDistributor.ALL.noArg(), message);
    }

    public static <MSG> void sendToAllTracking(MSG message, Entity entity) {
        channelFor(message).send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    public static void sendGuiNotification(ServerPlayer player, String message, int color) {
        sendGuiNotification(player, message, color, 3000);
    }

    public static void sendGuiNotification(ServerPlayer player, String message, int color, int durationMs) {
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(message).withStyle(s -> s.withColor(color & 0xFFFFFF)), true);
    }

    public static void sendGuiNotification(ServerPlayer player, String message, String type) {
        sendGuiNotification(player, message, type, 3000);
    }

    public static void sendGuiNotification(ServerPlayer player, String message, String type, int durationMs) {
        int color = switch (type.toLowerCase()) {
            case "success" -> 0x10B981;
            case "error" -> 0xEF4444;
            case "warning" -> 0xF59E0B;
            default -> 0xFFFFFF;
        };
        sendGuiNotification(player, message, color, durationMs);
    }
}
