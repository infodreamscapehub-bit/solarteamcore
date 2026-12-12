package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;

public final class MedicalFleet {
    final Map<UUID, UUID> deployed = new HashMap<UUID, UUID>();
    final Map<UUID, Berth> berths = new HashMap<UUID, Berth>();

    public static boolean inUse(MinecraftServer server, UUID van) {
        MedicalFleet fleet = MedicalData.get((MinecraftServer)server).fleet;
        return fleet.deployed.containsKey(van) || fleet.berths.containsKey(van);
    }

    void move(UUID from, UUID to, Berth berth) {
        if (from != null) {
            this.berths.remove(from);
        }
        this.berths.put(to, berth);
    }

    public static void observe(Entity support) {
        UUID resident;
        AmbulanceEntity van;
        Level level = support.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        MedicalData data = MedicalData.get(level2.getServer());
        if (support instanceof AmbulanceEntity && (van = (AmbulanceEntity)support).stretcherOut() && !data.fleet.deployed.containsKey(van.getUUID())) {
            van.setStretcherOut(false);
        }
        if ((resident = MedicalTransport.uuid(support, "MedicalOccupant")) == null) {
            return;
        }
        Berth old = data.fleet.berths.get(support.getUUID());
        if (old == null || !old.patient.equals(resident)) {
            support.getPersistentData().remove("MedicalOccupant");
            return;
        }
        Berth here = Berth.at(resident, support);
        if (!here.equals(old)) {
            data.fleet.berths.put(support.getUUID(), here);
            data.setDirty();
        }
    }

    static Entity find(MinecraftServer server, Berth berth, UUID support) {
        ServerLevel level = server.getLevel(ResourceKey.create((ResourceKey)Registries.DIMENSION, (ResourceLocation)new ResourceLocation(berth.dimension)));
        if (level == null) {
            return null;
        }
        if (level.getEntity(support) == null) {
            level.getChunk(berth.chunkX, berth.chunkZ);
        }
        return level.getEntity(support);
    }

    record Berth(UUID patient, String dimension, int chunkX, int chunkZ) {
        static Berth at(UUID id, Entity e) {
            return new Berth(id, e.level().dimension().location().toString(), e.chunkPosition().x, e.chunkPosition().z);
        }
    }
}
