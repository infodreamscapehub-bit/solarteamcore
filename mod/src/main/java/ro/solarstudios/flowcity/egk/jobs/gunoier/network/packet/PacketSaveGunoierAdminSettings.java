package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierAdminMenuService;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;

public final class PacketSaveGunoierAdminSettings {
    private static final double MAX_MONEY_PER_BAG = 10000.0;
    private static final int MAX_XP_PER_BAG = 100000;
    private final double moneyPerDelivery;
    private final double moneyPer10Blocks;
    private final double dumpsiteRadius;
    private final int xpPerDelivery;
    private final List<EconomyConfig.GunoierLevelConfig> levelConfigs;

    public PacketSaveGunoierAdminSettings(double moneyPerDelivery, double moneyPer10Blocks, double dumpsiteRadius, int xpPerDelivery, List<EconomyConfig.GunoierLevelConfig> levelConfigs) {
        this.moneyPerDelivery = moneyPerDelivery;
        this.moneyPer10Blocks = moneyPer10Blocks;
        this.dumpsiteRadius = dumpsiteRadius;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = levelConfigs;
    }

    public PacketSaveGunoierAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerDelivery = buf.readDouble();
        this.moneyPer10Blocks = buf.readDouble();
        this.dumpsiteRadius = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int size = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.GunoierLevelConfig>(size);
        for (int i = 0; i < size; ++i) {
            this.levelConfigs.add(new EconomyConfig.GunoierLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
        if (buf.isReadable()) {
            throw new IllegalArgumentException("Unexpected trailing Gunoier admin settings data");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeDouble(this.moneyPer10Blocks);
        buf.writeDouble(this.dumpsiteRadius);
        buf.writeVarInt(this.xpPerDelivery);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.GunoierLevelConfig c : this.levelConfigs) {
            buf.writeVarInt(c.xpRequired);
            buf.writeVarInt(c.maxBags);
            buf.writeVarInt(c.engineStage);
            buf.writeVarInt(c.wheelStage);
            buf.writeDouble(c.deliveryMoneyBonus);
            buf.writeUtf(c.vehicleType != null ? c.vehicleType : "vehicle:garbage");
            buf.writeUtf(c.vehicleNbt != null ? c.vehicleNbt : "");
        }
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_SERVER) {
            context.setPacketHandled(true);
            return;
        }
        ServerPlayer sender = context.getSender();
        if (sender == null) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            if (!sender.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea de admin!", true), sender);
                return;
            }
            if (!Double.isFinite(this.moneyPerDelivery) || this.moneyPerDelivery < 0.0 || this.moneyPerDelivery > 10000.0 || !Double.isFinite(this.moneyPer10Blocks) || this.moneyPer10Blocks < 0.0 || this.moneyPer10Blocks > 1000.0 || !Double.isFinite(this.dumpsiteRadius) || this.dumpsiteRadius < 1.0 || this.dumpsiteRadius > 50.0 || this.xpPerDelivery < 0 || this.xpPerDelivery > 100000) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Valorile setarilor Gunoier sunt invalide.", true), sender);
                return;
            }
            EconomyConfig.setGunoierMoneyPerDelivery(this.moneyPerDelivery);
            EconomyConfig.setGunoierMoneyPer10Blocks(this.moneyPer10Blocks);
            EconomyConfig.setGunoierDumpsiteRadius(this.dumpsiteRadius);
            EconomyConfig.setGunoierXpPerDelivery(this.xpPerDelivery);
            for (int i = 0; i < this.levelConfigs.size(); ++i) {
                int level = i + 1;
                EconomyConfig.GunoierLevelConfig cfg = this.levelConfigs.get(i);
                EconomyConfig.setGunoierLevelConfig(level, cfg.xpRequired, cfg.maxBags, cfg.engineStage, cfg.wheelStage, cfg.deliveryMoneyBonus);
                EconomyConfig.setGunoierVehicleForLevel(level, cfg.vehicleType, cfg.vehicleNbt);
            }
            if (sender.server != null) {
                for (ServerPlayer onlinePlayer : sender.server.getPlayerList().getPlayers()) {
                    GunoierRouteManager.syncGunoierData(onlinePlayer);
                }
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile Gunoier au fost salvate!", false), sender);
            GunoierAdminMenuService.openFor(sender);
        });
        context.setPacketHandled(true);
    }
}
