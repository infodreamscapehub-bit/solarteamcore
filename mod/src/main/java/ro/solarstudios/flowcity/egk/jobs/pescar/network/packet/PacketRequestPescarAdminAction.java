package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZone;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketSyncPescarZonesAndDrops;

public class PacketRequestPescarAdminAction {
    private final String action;
    private final String zoneName;
    private final String itemId;
    private final int weight;
    private final int minQty;
    private final int maxQty;
    private final int x1;
    private final int y1;
    private final int z1;
    private final int x2;
    private final int y2;
    private final int z2;
    private final double x;
    private final double y;
    private final double z;
    private final double moneyVal;
    private final int xpVal;

    public PacketRequestPescarAdminAction(String action, String zoneName, String itemId, int weight, int minQty, int maxQty) {
        this.action = action;
        this.zoneName = zoneName;
        this.itemId = itemId;
        this.weight = weight;
        this.minQty = minQty;
        this.maxQty = maxQty;
        this.z2 = 0;
        this.y2 = 0;
        this.x2 = 0;
        this.z1 = 0;
        this.y1 = 0;
        this.x1 = 0;
        this.z = 0.0;
        this.y = 0.0;
        this.x = 0.0;
        this.moneyVal = 0.0;
        this.xpVal = 0;
    }

    public PacketRequestPescarAdminAction(String action, String zoneName, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.action = action;
        this.zoneName = zoneName;
        this.itemId = "";
        this.weight = 0;
        this.minQty = 0;
        this.maxQty = 0;
        this.x1 = x1;
        this.y1 = y1;
        this.z1 = z1;
        this.x2 = x2;
        this.y2 = y2;
        this.z2 = z2;
        this.z = 0.0;
        this.y = 0.0;
        this.x = 0.0;
        this.moneyVal = 0.0;
        this.xpVal = 0;
    }

    public PacketRequestPescarAdminAction(String action) {
        this.action = action;
        this.zoneName = "";
        this.itemId = "";
        this.weight = 0;
        this.minQty = 0;
        this.maxQty = 0;
        this.z2 = 0;
        this.y2 = 0;
        this.x2 = 0;
        this.z1 = 0;
        this.y1 = 0;
        this.x1 = 0;
        this.z = 0.0;
        this.y = 0.0;
        this.x = 0.0;
        this.moneyVal = 0.0;
        this.xpVal = 0;
    }

    public PacketRequestPescarAdminAction(String action, String zoneName, double x, double y, double z) {
        this.action = action;
        this.zoneName = zoneName;
        this.itemId = "";
        this.weight = 0;
        this.minQty = 0;
        this.maxQty = 0;
        this.z2 = 0;
        this.y2 = 0;
        this.x2 = 0;
        this.z1 = 0;
        this.y1 = 0;
        this.x1 = 0;
        this.x = x;
        this.y = y;
        this.z = z;
        this.moneyVal = 0.0;
        this.xpVal = 0;
    }

    public PacketRequestPescarAdminAction(String action, double moneyVal, int xpVal) {
        this.action = action;
        this.zoneName = "";
        this.itemId = "";
        this.weight = 0;
        this.minQty = 0;
        this.maxQty = 0;
        this.z2 = 0;
        this.y2 = 0;
        this.x2 = 0;
        this.z1 = 0;
        this.y1 = 0;
        this.x1 = 0;
        this.z = 0.0;
        this.y = 0.0;
        this.x = 0.0;
        this.moneyVal = moneyVal;
        this.xpVal = xpVal;
    }

    public PacketRequestPescarAdminAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(64);
        this.zoneName = buf.readUtf(64);
        this.itemId = buf.readUtf(128);
        this.weight = buf.readInt();
        this.minQty = buf.readInt();
        this.maxQty = buf.readInt();
        this.x1 = buf.readInt();
        this.y1 = buf.readInt();
        this.z1 = buf.readInt();
        this.x2 = buf.readInt();
        this.y2 = buf.readInt();
        this.z2 = buf.readInt();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.moneyVal = buf.readDouble();
        this.xpVal = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action, 64);
        buf.writeUtf(this.zoneName, 64);
        buf.writeUtf(this.itemId, 128);
        buf.writeInt(this.weight);
        buf.writeInt(this.minQty);
        buf.writeInt(this.maxQty);
        buf.writeInt(this.x1);
        buf.writeInt(this.y1);
        buf.writeInt(this.z1);
        buf.writeInt(this.x2);
        buf.writeInt(this.y2);
        buf.writeInt(this.z2);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeDouble(this.moneyVal);
        buf.writeInt(this.xpVal);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        if (ctx.getDirection().getReceptionSide().isClient()) {
            ctx.setPacketHandled(true);
            return;
        }
        ServerPlayer player = ctx.getSender();
        if (player == null) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea de a folosi meniul admin!", true), player);
                return;
            }
            player.getServer().execute(() -> {
                if ("OPEN_ADMIN".equals(this.action)) {
                    PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                } else if ("ADD_DROP".equals(this.action)) {
                    PescarZoneManager.addZoneDrop(this.zoneName, this.itemId, this.weight, this.minQty, this.maxQty).thenRun(() -> player.getServer().execute(() -> {
                        PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Drop adaugat cu succes!", false), player);
                    }));
                } else if ("REMOVE_DROP".equals(this.action)) {
                    PescarZoneManager.removeZoneDrop(this.zoneName, this.itemId).thenRun(() -> player.getServer().execute(() -> {
                        PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Drop sters cu succes!", false), player);
                    }));
                } else if ("DELETE_ZONE".equals(this.action)) {
                    PescarZoneManager.removeZone(this.zoneName).thenRun(() -> player.getServer().execute(() -> {
                        PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Zona stearsa cu succes!", false), player);
                    }));
                } else if ("ADD_ZONE".equals(this.action)) {
                    String world = player.level().dimension().location().toString();
                    PescarZoneManager.addZone(this.zoneName, world, this.x1, this.y1, this.z1, this.x2, this.y2, this.z2).thenRun(() -> player.getServer().execute(() -> {
                        PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Zona '" + this.zoneName + "' adaugata cu succes!", false), player);
                    }));
                } else if ("DELETE_STATION".equals(this.action)) {
                    PescarZoneManager.removeStation(this.zoneName);
                    PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Statia a fost stearsa!", false), player);
                } else if ("TELEPORT".equals(this.action)) {
                    player.teleportTo(player.serverLevel(), this.x, this.y, this.z, player.getYRot(), player.getXRot());
                    ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai teleportat cu succes!", false), player);
                } else if ("SAVE_SETTINGS".equals(this.action)) {
                    EconomyConfig.setPescarMoneyPerFish(this.moneyVal);
                    EconomyConfig.setPescarXpPerFish(this.xpVal);
                    EconomyConfig.save();
                    PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Setarile au fost salvate cu succes!", false), player);
                }
            });
        });
        ctx.setPacketHandled(true);
    }

    public static void syncAndOpenAdmin(ServerPlayer player) {
        ArrayList<JobDatabase.PescarZoneData> zones = new ArrayList<JobDatabase.PescarZoneData>();
        ArrayList<JobDatabase.PescarDropData> drops = new ArrayList<JobDatabase.PescarDropData>();
        ArrayList<JobDatabase.StationData> stations = new ArrayList<JobDatabase.StationData>();
        for (PescarZone z : PescarZoneManager.getZones()) {
            zones.add(new JobDatabase.PescarZoneData(z.getName(), z.getWorld(), z.getX1(), z.getY1(), z.getZ1(), z.getX2(), z.getY2(), z.getZ2()));
            List<JobDatabase.PescarDropData> zDrops = PescarZoneManager.getZoneDrops(z.getName());
            if (zDrops == null) continue;
            drops.addAll(zDrops);
        }
        for (PescarZoneManager.Station s : PescarZoneManager.getStations().values()) {
            stations.add(new JobDatabase.StationData(s.name, s.type, s.world, s.x, s.y, s.z, s.yaw));
        }
        double moneyPerFish = EconomyConfig.getPescarMoneyPerFish();
        int xpPerFish = EconomyConfig.getPescarXpPerFish();
        ArrayList<EconomyConfig.PescarLevelConfig> levelConfigs = new ArrayList<EconomyConfig.PescarLevelConfig>();
        for (int i = 1; i <= 10; ++i) {
            levelConfigs.add(EconomyConfig.getPescarLevelConfig(i));
        }
        ModNetwork.sendToPlayer(new PacketSyncPescarZonesAndDrops(zones, drops, stations, moneyPerFish, xpPerFish, levelConfigs), player);
    }
}
