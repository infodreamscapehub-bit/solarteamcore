package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZoneManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenFarmerAdminGui;

public class PacketFarmerAdminAction {
    public static final int ACTION_TELEPORT = 1;
    public static final int ACTION_DELETE_STATION = 2;
    public static final int ACTION_DELETE_LAND = 3;
    public static final int ACTION_DELETE_SAFETY_ZONE = 4;
    public static final int ACTION_SET_VEHICLE_FROM_CURRENT = 5;
    public static final int ACTION_RESET_VEHICLE = 6;
    private final int actionType;
    private final String idName;
    private final double x;
    private final double y;
    private final double z;

    public PacketFarmerAdminAction(int actionType, String idName, double x, double y, double z) {
        this.actionType = actionType;
        this.idName = idName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PacketFarmerAdminAction(FriendlyByteBuf buf) {
        this.actionType = buf.readVarInt();
        this.idName = buf.readUtf();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.actionType);
        buf.writeUtf(this.idName != null ? this.idName : "");
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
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
            if (this.actionType == 1) {
                player.teleportTo(player.serverLevel(), this.x, this.y, this.z, player.getYRot(), player.getXRot());
                ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai teleportat cu succes!", false), player);
            } else if (this.actionType == 2) {
                FarmerLandManager.removeStation(this.idName);
                ModNetwork.sendToPlayer(new PacketShowNotification("Statia a fost stearsa!", false), player);
                this.resyncAdminGui(player);
            } else if (this.actionType == 3) {
                FarmerLandManager.removeLand(this.idName);
                ModNetwork.sendToPlayer(new PacketShowNotification("Terenul a fost sters!", false), player);
                this.resyncAdminGui(player);
            } else if (this.actionType == 4) {
                FarmerSafetyZoneManager.removeSafetyZone(this.idName);
                ModNetwork.sendToPlayer(new PacketShowNotification("Zona de siguranta a fost stearsa!", false), player);
                this.resyncAdminGui(player);
            } else if (this.actionType == 5) {
                Entity vehicle = player.getVehicle();
                if (vehicle == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii urcat intr-un vehicul pentru a-l seta!", true), player);
                    return;
                }
                String entityTypeId = EntityType.getKey((EntityType)vehicle.getType()).toString();
                CompoundTag tag = new CompoundTag();
                vehicle.saveWithoutId(tag);
                tag.remove("UUID");
                tag.remove("Passengers");
                tag.remove("owner");
                tag.remove("ownerUuid");
                tag.remove("owner_uuid");
                tag.remove("lock");
                tag.remove("Pos");
                tag.remove("Rotation");
                tag.remove("Motion");
                String nbtString = tag.toString();
                int targetLvl = Integer.parseInt(this.idName);
                EconomyConfig.setFarmerVehicleForLevel(targetLvl, entityTypeId, nbtString);
                ModNetwork.sendToPlayer(new PacketShowNotification("Tractorul pentru nivelul " + targetLvl + " a fost salvat!", false), player);
                this.resyncAdminGui(player);
            } else if (this.actionType == 6) {
                int targetLvl = Integer.parseInt(this.idName);
                EconomyConfig.setFarmerVehicleForLevel(targetLvl, "vehicle:tractor", "");
                ModNetwork.sendToPlayer(new PacketShowNotification("Tractorul custom pentru nivelul " + targetLvl + " a fost sters!", false), player);
                this.resyncAdminGui(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private void resyncAdminGui(ServerPlayer player) {
        JobDatabase.loadStations().thenAccept(stations -> JobDatabase.loadLands().thenAccept(lands -> JobDatabase.loadSafetyZones().thenAccept(safetyZones -> {
            ArrayList<EconomyConfig.FarmerLevelConfig> levelConfigs = new ArrayList<EconomyConfig.FarmerLevelConfig>();
            for (int l = 1; l <= 10; ++l) {
                levelConfigs.add(EconomyConfig.getFarmerLevelConfig(l));
            }
            ModNetwork.sendToPlayer(new PacketOpenFarmerAdminGui((List<JobDatabase.StationData>)stations, (List<JobDatabase.FarmerLandData>)lands, (List<JobDatabase.SafetyZoneData>)safetyZones, EconomyConfig.getPlantingPrice(), EconomyConfig.getFertilizingPrice(), EconomyConfig.getPlantingXp(), EconomyConfig.getFertilizingXp(), EconomyConfig.getPlantingXpUnit(), EconomyConfig.getFertilizingXpUnit(), EconomyConfig.getSafetyDistance(), (List<EconomyConfig.FarmerLevelConfig>)levelConfigs, EconomyConfig.getPrice("minecraft:wheat"), EconomyConfig.getPrice("minecraft:potato"), EconomyConfig.getPrice("minecraft:carrot"), EconomyConfig.getPrice("minecraft:wheat_seeds"), EconomyConfig.getCropUnit("minecraft:wheat"), EconomyConfig.getCropUnit("minecraft:potato"), EconomyConfig.getCropUnit("minecraft:carrot"), EconomyConfig.getCropUnit("minecraft:wheat_seeds"), EconomyConfig.getXp("minecraft:wheat"), EconomyConfig.getXp("minecraft:potato"), EconomyConfig.getXp("minecraft:carrot"), EconomyConfig.getXp("minecraft:wheat_seeds"), EconomyConfig.getXpUnit("minecraft:wheat"), EconomyConfig.getXpUnit("minecraft:potato"), EconomyConfig.getXpUnit("minecraft:carrot"), EconomyConfig.getXpUnit("minecraft:wheat_seeds")), player);
        })));
    }
}
