package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketSaveCourierAdminSettings {
    private final double moneyPerDelivery;
    private final int xpPerDelivery;
    private final List<EconomyConfig.CourierLevelConfig> levelConfigs;

    public PacketSaveCourierAdminSettings(double moneyPerDelivery, int xpPerDelivery, List<EconomyConfig.CourierLevelConfig> levelConfigs) {
        this.moneyPerDelivery = moneyPerDelivery;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = levelConfigs;
    }

    public PacketSaveCourierAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerDelivery = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int size = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.CourierLevelConfig>(size);
        for (int i = 0; i < size; ++i) {
            this.levelConfigs.add(new EconomyConfig.CourierLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeVarInt(this.xpPerDelivery);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.CourierLevelConfig c : this.levelConfigs) {
            buf.writeVarInt(c.xpRequired);
            buf.writeVarInt(c.maxPackages);
            buf.writeVarInt(c.engineStage);
            buf.writeVarInt(c.wheelStage);
            buf.writeDouble(c.deliveryMoneyBonus);
            buf.writeUtf(c.vehicleType != null ? c.vehicleType : "vehicle:amazon");
            buf.writeUtf(c.vehicleNbt != null ? c.vehicleNbt : "");
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea de admin!", true), player);
                return;
            }
            EconomyConfig.setCourierMoneyPerDelivery(this.moneyPerDelivery);
            EconomyConfig.setCourierXpPerDelivery(this.xpPerDelivery);
            for (int i = 0; i < this.levelConfigs.size(); ++i) {
                int level = i + 1;
                EconomyConfig.CourierLevelConfig cfg = this.levelConfigs.get(i);
                EconomyConfig.setCourierLevelConfig(level, cfg.xpRequired, cfg.maxPackages, cfg.engineStage, cfg.wheelStage, cfg.deliveryMoneyBonus);
                EconomyConfig.setCourierVehicleForLevel(level, cfg.vehicleType, cfg.vehicleNbt);
            }
            if (player.server != null) {
                for (ServerPlayer onlinePlayer : player.server.getPlayerList().getPlayers()) {
                    CourierRouteManager.syncCourierData(onlinePlayer);
                }
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile au fost salvate cu succes!", false), player);
        });
        ctx.get().setPacketHandled(true);
    }
}
