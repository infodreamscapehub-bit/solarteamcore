package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerEconomySync;

public class PacketSaveFarmerAdminSettings {
    private final double plantingPrice;
    private final double fertilizingPrice;
    private final int plantingXp;
    private final int fertilizingXp;
    private final int plantingXpUnit;
    private final int fertilizingXpUnit;
    private final double safetyDistance;
    private final List<EconomyConfig.FarmerLevelConfig> levelConfigs;
    private final double priceWheat;
    private final double pricePotato;
    private final double priceCarrot;
    private final double priceSeeds;
    private final int unitWheat;
    private final int unitPotato;
    private final int unitCarrot;
    private final int unitSeeds;
    private final int xpWheat;
    private final int xpPotato;
    private final int xpCarrot;
    private final int xpSeeds;
    private final int xpUnitWheat;
    private final int xpUnitPotato;
    private final int xpUnitCarrot;
    private final int xpUnitSeeds;

    public PacketSaveFarmerAdminSettings(double plantingPrice, double fertilizingPrice, int plantingXp, int fertilizingXp, int plantingXpUnit, int fertilizingXpUnit, double safetyDistance, List<EconomyConfig.FarmerLevelConfig> levelConfigs, double priceWheat, double pricePotato, double priceCarrot, double priceSeeds, int unitWheat, int unitPotato, int unitCarrot, int unitSeeds, int xpWheat, int xpPotato, int xpCarrot, int xpSeeds, int xpUnitWheat, int xpUnitPotato, int xpUnitCarrot, int xpUnitSeeds) {
        this.plantingPrice = plantingPrice;
        this.fertilizingPrice = fertilizingPrice;
        this.plantingXp = plantingXp;
        this.fertilizingXp = fertilizingXp;
        this.plantingXpUnit = plantingXpUnit;
        this.fertilizingXpUnit = fertilizingXpUnit;
        this.safetyDistance = safetyDistance;
        this.levelConfigs = levelConfigs;
        this.priceWheat = priceWheat;
        this.pricePotato = pricePotato;
        this.priceCarrot = priceCarrot;
        this.priceSeeds = priceSeeds;
        this.unitWheat = unitWheat;
        this.unitPotato = unitPotato;
        this.unitCarrot = unitCarrot;
        this.unitSeeds = unitSeeds;
        this.xpWheat = xpWheat;
        this.xpPotato = xpPotato;
        this.xpCarrot = xpCarrot;
        this.xpSeeds = xpSeeds;
        this.xpUnitWheat = xpUnitWheat;
        this.xpUnitPotato = xpUnitPotato;
        this.xpUnitCarrot = xpUnitCarrot;
        this.xpUnitSeeds = xpUnitSeeds;
    }

    public PacketSaveFarmerAdminSettings(FriendlyByteBuf buf) {
        this.plantingPrice = buf.readDouble();
        this.fertilizingPrice = buf.readDouble();
        this.plantingXp = buf.readVarInt();
        this.fertilizingXp = buf.readVarInt();
        this.plantingXpUnit = buf.readVarInt();
        this.fertilizingXpUnit = buf.readVarInt();
        this.safetyDistance = buf.readDouble();
        int size = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.FarmerLevelConfig>(size);
        for (int i = 0; i < size; ++i) {
            this.levelConfigs.add(new EconomyConfig.FarmerLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readUtf()));
        }
        this.priceWheat = buf.readDouble();
        this.pricePotato = buf.readDouble();
        this.priceCarrot = buf.readDouble();
        this.priceSeeds = buf.readDouble();
        this.unitWheat = buf.readVarInt();
        this.unitPotato = buf.readVarInt();
        this.unitCarrot = buf.readVarInt();
        this.unitSeeds = buf.readVarInt();
        this.xpWheat = buf.readVarInt();
        this.xpPotato = buf.readVarInt();
        this.xpCarrot = buf.readVarInt();
        this.xpSeeds = buf.readVarInt();
        this.xpUnitWheat = buf.readVarInt();
        this.xpUnitPotato = buf.readVarInt();
        this.xpUnitCarrot = buf.readVarInt();
        this.xpUnitSeeds = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.plantingPrice);
        buf.writeDouble(this.fertilizingPrice);
        buf.writeVarInt(this.plantingXp);
        buf.writeVarInt(this.fertilizingXp);
        buf.writeVarInt(this.plantingXpUnit);
        buf.writeVarInt(this.fertilizingXpUnit);
        buf.writeDouble(this.safetyDistance);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.FarmerLevelConfig c : this.levelConfigs) {
            buf.writeVarInt(c.xpRequired);
            buf.writeVarInt(c.engineStage);
            buf.writeVarInt(c.wheelStage);
            buf.writeUtf(c.vehicleType != null ? c.vehicleType : "vehicle:tractor");
            buf.writeUtf(c.vehicleNbt != null ? c.vehicleNbt : "");
        }
        buf.writeDouble(this.priceWheat);
        buf.writeDouble(this.pricePotato);
        buf.writeDouble(this.priceCarrot);
        buf.writeDouble(this.priceSeeds);
        buf.writeVarInt(this.unitWheat);
        buf.writeVarInt(this.unitPotato);
        buf.writeVarInt(this.unitCarrot);
        buf.writeVarInt(this.unitSeeds);
        buf.writeVarInt(this.xpWheat);
        buf.writeVarInt(this.xpPotato);
        buf.writeVarInt(this.xpCarrot);
        buf.writeVarInt(this.xpSeeds);
        buf.writeVarInt(this.xpUnitWheat);
        buf.writeVarInt(this.xpUnitPotato);
        buf.writeVarInt(this.xpUnitCarrot);
        buf.writeVarInt(this.xpUnitSeeds);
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
            EconomyConfig.setPlantingPrice(this.plantingPrice);
            EconomyConfig.setFertilizingPrice(this.fertilizingPrice);
            EconomyConfig.setPlantingXp(this.plantingXp);
            EconomyConfig.setFertilizingXp(this.fertilizingXp);
            EconomyConfig.setPlantingXpUnit(this.plantingXpUnit);
            EconomyConfig.setFertilizingXpUnit(this.fertilizingXpUnit);
            EconomyConfig.setSafetyDistance(this.safetyDistance);
            EconomyConfig.setPrice("minecraft:wheat", this.priceWheat);
            EconomyConfig.setPrice("minecraft:potato", this.pricePotato);
            EconomyConfig.setPrice("minecraft:carrot", this.priceCarrot);
            EconomyConfig.setPrice("minecraft:wheat_seeds", this.priceSeeds);
            EconomyConfig.setCropUnit("minecraft:wheat", this.unitWheat);
            EconomyConfig.setCropUnit("minecraft:potato", this.unitPotato);
            EconomyConfig.setCropUnit("minecraft:carrot", this.unitCarrot);
            EconomyConfig.setCropUnit("minecraft:wheat_seeds", this.unitSeeds);
            EconomyConfig.setXp("minecraft:wheat", this.xpWheat);
            EconomyConfig.setXp("minecraft:potato", this.xpPotato);
            EconomyConfig.setXp("minecraft:carrot", this.xpCarrot);
            EconomyConfig.setXp("minecraft:wheat_seeds", this.xpSeeds);
            EconomyConfig.setXpUnit("minecraft:wheat", this.xpUnitWheat);
            EconomyConfig.setXpUnit("minecraft:potato", this.xpUnitPotato);
            EconomyConfig.setXpUnit("minecraft:carrot", this.xpUnitCarrot);
            EconomyConfig.setXpUnit("minecraft:wheat_seeds", this.xpUnitSeeds);
            for (int i = 0; i < this.levelConfigs.size(); ++i) {
                int level = i + 1;
                EconomyConfig.FarmerLevelConfig cfg = this.levelConfigs.get(i);
                EconomyConfig.setFarmerLevelConfig(level, cfg.xpRequired, cfg.engineStage, cfg.wheelStage);
                EconomyConfig.setFarmerVehicleForLevel(level, cfg.vehicleType, cfg.vehicleNbt);
            }
            FarmerEconomySync.syncEconomyToAll();
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile au fost salvate cu succes!", false), player);
        });
        ctx.get().setPacketHandled(true);
    }
}
