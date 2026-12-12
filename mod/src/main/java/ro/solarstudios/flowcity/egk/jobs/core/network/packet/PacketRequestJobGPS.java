package ro.solarstudios.flowcity.egk.jobs.core.network.packet;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.constructor.logic.ConstructorZoneManager;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.logic.JobConfigManager;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketSetClientGPS;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZoneManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.sudor.logic.SudorRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;

public class PacketRequestJobGPS {
    private final String jobId;

    public PacketRequestJobGPS(String jobId) {
        this.jobId = jobId;
    }

    public PacketRequestJobGPS(FriendlyByteBuf buf) {
        this.jobId = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jobId, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.setPacketHandled(true);
            return;
        }
        ServerPlayer player = context.getSender();
        if (player == null) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            List<JobDatabase.ConstructorZoneData> zones;
            String jobTitle;
            double x = 0.0;
            double y = 0.0;
            double z = 0.0;
            boolean found = false;
            Job job = JobConfigManager.getJob(this.jobId);
            String string = jobTitle = job != null ? job.title : this.jobId;
            if (job != null && job.hasCustomGps) {
                x = job.gpsX;
                y = job.gpsY;
                z = job.gpsZ;
                found = true;
            } else if ("fermier".equals(this.jobId)) {
                Map<String, FarmerLandManager.Station> stations = FarmerLandManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    FarmerLandManager.Station station = stations.values().iterator().next();
                    x = station.x;
                    y = station.y;
                    z = station.z;
                    found = true;
                }
            } else if ("courier".equals(this.jobId)) {
                List<JobDatabase.CourierStationData> stations = CourierRouteManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    JobDatabase.CourierStationData best = null;
                    for (JobDatabase.CourierStationData s : stations) {
                        if (!"SPAWN".equalsIgnoreCase(s.type) && !"LOAD".equalsIgnoreCase(s.type)) continue;
                        best = s;
                        break;
                    }
                    if (best == null) {
                        best = stations.get(0);
                    }
                    x = best.x;
                    y = best.y;
                    z = best.z;
                    found = true;
                }
            } else if ("tirist".equals(this.jobId)) {
                List<JobDatabase.TiristStationData> stations = TiristRouteManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    JobDatabase.TiristStationData best = null;
                    for (JobDatabase.TiristStationData s : stations) {
                        if (!"LOAD".equalsIgnoreCase(s.type) && !"SPAWN".equalsIgnoreCase(s.type)) continue;
                        best = s;
                        break;
                    }
                    if (best == null) {
                        best = stations.get(0);
                    }
                    x = best.x;
                    y = best.y;
                    z = best.z;
                    found = true;
                }
            } else if ("pizzachef".equals(this.jobId)) {
                List<JobDatabase.PizzaChefStationData> stations = PizzaChefRouteManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    JobDatabase.PizzaChefStationData best = null;
                    for (JobDatabase.PizzaChefStationData s : stations) {
                        if (!"SPAWN".equalsIgnoreCase(s.type) && !"DOUGH".equalsIgnoreCase(s.type)) continue;
                        best = s;
                        break;
                    }
                    if (best == null) {
                        best = stations.get(0);
                    }
                    x = best.x;
                    y = best.y;
                    z = best.z;
                    found = true;
                }
            } else if ("electrician".equals(this.jobId)) {
                List<JobDatabase.ElectricianStationData> stations = ElectricianRouteManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    JobDatabase.ElectricianStationData best = null;
                    for (JobDatabase.ElectricianStationData s : stations) {
                        if (!"HQ".equalsIgnoreCase(s.type) && !"SPAWN".equalsIgnoreCase(s.type)) continue;
                        best = s;
                        break;
                    }
                    if (best == null) {
                        best = stations.get(0);
                    }
                    x = best.x;
                    y = best.y;
                    z = best.z;
                    found = true;
                }
            } else if ("sudor".equals(this.jobId)) {
                List<JobDatabase.SudorStationData> stations = SudorRouteManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    JobDatabase.SudorStationData best = null;
                    for (JobDatabase.SudorStationData s : stations) {
                        if (!"SPAWN".equalsIgnoreCase(s.type) && !"HQ".equalsIgnoreCase(s.type)) continue;
                        best = s;
                        break;
                    }
                    if (best == null) {
                        best = stations.get(0);
                    }
                    x = best.x;
                    y = best.y;
                    z = best.z;
                    found = true;
                }
            } else if ("gunoier".equals(this.jobId)) {
                List<JobDatabase.GunoierStationData> stations = GunoierRouteManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    JobDatabase.GunoierStationData best = null;
                    for (JobDatabase.GunoierStationData s : stations) {
                        if (!"SPAWN".equalsIgnoreCase(s.type) && !"HQ".equalsIgnoreCase(s.type)) continue;
                        best = s;
                        break;
                    }
                    if (best == null) {
                        best = stations.get(0);
                    }
                    x = best.x;
                    y = best.y;
                    z = best.z;
                    found = true;
                }
            } else if ("miner".equals(this.jobId)) {
                Map<String, MinerZoneManager.Station> stations = MinerZoneManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    MinerZoneManager.Station station = stations.values().iterator().next();
                    x = station.x;
                    y = station.y;
                    z = station.z;
                    found = true;
                }
            } else if ("padurar".equals(this.jobId)) {
                Map<String, PadurarZoneManager.Station> stations = PadurarZoneManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    PadurarZoneManager.Station station = stations.values().iterator().next();
                    x = station.x;
                    y = station.y;
                    z = station.z;
                    found = true;
                }
            } else if ("pescar".equals(this.jobId)) {
                Map<String, PescarZoneManager.Station> stations = PescarZoneManager.getStations();
                if (stations != null && !stations.isEmpty()) {
                    PescarZoneManager.Station station = stations.values().iterator().next();
                    x = station.x;
                    y = station.y;
                    z = station.z;
                    found = true;
                }
            } else if ("constructor".equals(this.jobId) && (zones = ConstructorZoneManager.getZones()) != null && !zones.isEmpty()) {
                JobDatabase.ConstructorZoneData best = zones.get(0);
                double pX = player.getX();
                double pZ = player.getZ();
                double minD = Double.MAX_VALUE;
                for (JobDatabase.ConstructorZoneData zData : zones) {
                    double dist = (zData.getCenterX() - pX) * (zData.getCenterX() - pX) + (zData.getCenterZ() - pZ) * (zData.getCenterZ() - pZ);
                    if (!(dist < minD)) continue;
                    minD = dist;
                    best = zData;
                }
                x = best.getCenterX();
                y = best.getCenterY();
                z = best.getCenterZ();
                found = true;
            }
            if (found) {
                ModNetwork.sendToPlayer(new PacketSetClientGPS(jobTitle, x, y, z), player);
            } else {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio locatie configurata pentru acest job pe server!", true), player);
            }
        });
        context.setPacketHandled(true);
    }
}
