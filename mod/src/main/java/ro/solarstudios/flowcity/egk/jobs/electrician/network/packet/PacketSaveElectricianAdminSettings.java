package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianAdminMenuService;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public final class PacketSaveElectricianAdminSettings {
    private static final double MAX_MONEY_PER_DELIVERY = 10000.0;
    private static final int MAX_XP_PER_DELIVERY = 100000;
    private final double moneyPerDelivery;
    private final double moneyPer10Blocks;
    private final int xpPerDelivery;
    private final List<EconomyConfig.ElectricianLevelConfig> levelConfigs;

    public PacketSaveElectricianAdminSettings(double moneyPerDelivery, double moneyPer10Blocks, int xpPerDelivery, List<EconomyConfig.ElectricianLevelConfig> levelConfigs) {
        this.moneyPerDelivery = moneyPerDelivery;
        this.moneyPer10Blocks = moneyPer10Blocks;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = levelConfigs;
    }

    public PacketSaveElectricianAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerDelivery = buf.readDouble();
        this.moneyPer10Blocks = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int size = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.ElectricianLevelConfig>(size);
        for (int i = 0; i < size; ++i) {
            this.levelConfigs.add(new EconomyConfig.ElectricianLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
        if (buf.isReadable()) {
            throw new IllegalArgumentException("Unexpected trailing electrician admin settings data");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeDouble(this.moneyPer10Blocks);
        buf.writeVarInt(this.xpPerDelivery);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.ElectricianLevelConfig c : this.levelConfigs) {
            buf.writeVarInt(c.xpRequired);
            buf.writeVarInt(c.engineStage);
            buf.writeVarInt(c.wheelStage);
            buf.writeDouble(c.deliveryMoneyBonus);
            buf.writeUtf(c.vehicleType != null ? c.vehicleType : "vehicle:benson");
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
            if (!Double.isFinite(this.moneyPerDelivery) || this.moneyPerDelivery < 0.0 || this.moneyPerDelivery > 10000.0 || !Double.isFinite(this.moneyPer10Blocks) || this.moneyPer10Blocks < 0.0 || this.moneyPer10Blocks > 10000.0 || this.xpPerDelivery < 0 || this.xpPerDelivery > 100000) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Valorile setarilor electrician sunt invalide.", true), sender);
                return;
            }
            EconomyConfig.setElectricianMoneyPerDelivery(this.moneyPerDelivery);
            EconomyConfig.setElectricianMoneyPer10Blocks(this.moneyPer10Blocks);
            EconomyConfig.setElectricianXpPerDelivery(this.xpPerDelivery);
            for (int i = 0; i < this.levelConfigs.size(); ++i) {
                int level = i + 1;
                EconomyConfig.ElectricianLevelConfig cfg = this.levelConfigs.get(i);
                EconomyConfig.setElectricianLevelConfig(level, cfg.xpRequired, cfg.engineStage, cfg.wheelStage, cfg.deliveryMoneyBonus);
                EconomyConfig.setElectricianLevelVehicle(level, cfg.vehicleType, cfg.vehicleNbt);
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile electrician au fost salvate!", false), sender);
            ElectricianAdminMenuService.openFor(sender);
        });
        context.setPacketHandled(true);
    }
}
