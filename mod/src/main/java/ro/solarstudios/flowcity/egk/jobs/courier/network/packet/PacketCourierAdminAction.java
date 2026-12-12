package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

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
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketOpenCourierAdminGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketCourierAdminAction {
    public static final int ACTION_TELEPORT = 1;
    public static final int ACTION_DELETE_STATION = 2;
    public static final int ACTION_DELETE_CHEST = 3;
    public static final int ACTION_DELETE_DEST = 4;
    public static final int ACTION_SET_VEHICLE_FROM_CURRENT = 5;
    public static final int ACTION_RESET_VEHICLE = 6;
    private final int actionType;
    private final String idName;
    private final double x;
    private final double y;
    private final double z;

    public PacketCourierAdminAction(int actionType, String idName, double x, double y, double z) {
        this.actionType = actionType;
        this.idName = idName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PacketCourierAdminAction(FriendlyByteBuf buf) {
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
                JobDatabase.deleteCourierStation(this.idName).thenRun(() -> player.server.execute(() -> {
                    CourierRouteManager.reloadFromDatabase();
                    ModNetwork.sendToPlayer(new PacketShowNotification("Statia a fost stearsa!", false), player);
                    this.resyncAdminGui(player);
                }));
            } else if (this.actionType == 3) {
                JobDatabase.deleteCourierChest(this.idName).thenRun(() -> player.server.execute(() -> {
                    CourierRouteManager.reloadFromDatabase();
                    ModNetwork.sendToPlayer(new PacketShowNotification("Chest-ul a fost sters!", false), player);
                    this.resyncAdminGui(player);
                }));
            } else if (this.actionType == 4) {
                JobDatabase.deleteCourierDestination(this.idName).thenRun(() -> player.server.execute(() -> {
                    CourierRouteManager.reloadFromDatabase();
                    ModNetwork.sendToPlayer(new PacketShowNotification("Destinatia a fost stearsa!", false), player);
                    this.resyncAdminGui(player);
                }));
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
                EconomyConfig.setCourierVehicleForLevel(targetLvl, entityTypeId, nbtString);
                ModNetwork.sendToPlayer(new PacketShowNotification("Vehiculul pentru nivelul " + targetLvl + " a fost salvat!", false), player);
                this.resyncAdminGui(player);
            } else if (this.actionType == 6) {
                int targetLvl = Integer.parseInt(this.idName);
                EconomyConfig.setCourierVehicleForLevel(targetLvl, "vehicle:amazon", "");
                ModNetwork.sendToPlayer(new PacketShowNotification("Vehiculul custom pentru nivelul " + targetLvl + " a fost sters!", false), player);
                this.resyncAdminGui(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private void resyncAdminGui(ServerPlayer player) {
        JobDatabase.loadCourierStations().thenAccept(stations -> JobDatabase.loadCourierChests().thenAccept(chests -> JobDatabase.loadCourierDestinations().thenAccept(destinations -> {
            ArrayList<EconomyConfig.CourierLevelConfig> levelConfigs = new ArrayList<EconomyConfig.CourierLevelConfig>();
            for (int l = 1; l <= 10; ++l) {
                levelConfigs.add(EconomyConfig.getCourierLevelConfig(l));
            }
            ModNetwork.sendToPlayer(new PacketOpenCourierAdminGui((List<JobDatabase.CourierStationData>)stations, (List<JobDatabase.CourierChestData>)chests, (List<JobDatabase.CourierDestinationData>)destinations, EconomyConfig.getCourierMoneyPerDelivery(), EconomyConfig.getCourierXpPerDelivery(), (List<EconomyConfig.CourierLevelConfig>)levelConfigs), player);
        })));
    }
}
