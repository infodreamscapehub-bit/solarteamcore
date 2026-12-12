package ro.solarstudios.flowcity.egk.utility.medical;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalDispatch;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalFleet;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;

public final class MedicalData
extends SavedData {
    static final Gson JSON = new Gson();
    MedicalRoster roster = new MedicalRoster();
    MedicalDispatch dispatch = new MedicalDispatch();
    MedicalFleet fleet = new MedicalFleet();
    final Set<String> paying = new HashSet<String>();

    public static MedicalData get(MinecraftServer server) {
        return (MedicalData)server.overworld().getDataStorage().computeIfAbsent(MedicalData::load, MedicalData::new, "egk_medical");
    }

    static MedicalData load(CompoundTag tag) {
        MedicalRoster.Rank r3;
        MedicalData data = new MedicalData();
        data.roster = (MedicalRoster)JSON.fromJson(new String(tag.getByteArray("Roster"), StandardCharsets.UTF_8), MedicalRoster.class);
        if (data.roster != null && data.roster.ranks != null && (r3 = data.roster.ranks.get(3)) != null && r3.rights != null && r3.rights.contains(MedicalRoster.Right.COORDINATE)) {
            r3.rights.add(MedicalRoster.Right.STAFF);
        }
        if (tag.contains("Fleet")) {
            data.fleet = (MedicalFleet)JSON.fromJson(new String(tag.getByteArray("Fleet"), StandardCharsets.UTF_8), MedicalFleet.class);
        }
        if (tag.contains("Dispatch")) {
            data.dispatch = (MedicalDispatch)JSON.fromJson(new String(tag.getByteArray("Dispatch"), StandardCharsets.UTF_8), MedicalDispatch.class);
            for (MedicalDispatch.Case c : data.dispatch.cases.values()) {
                if (c.stage == MedicalDispatch.Stage.CLOSED) continue;
                c.stage = MedicalDispatch.Stage.OPEN;
                c.lead = null;
                c.support = null;
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag) {
        long now = System.currentTimeMillis();
        this.roster.active.keySet().forEach(id -> this.roster.checkpoint((UUID)id, now));
        tag.putByteArray("Roster", JSON.toJson(this.roster).getBytes(StandardCharsets.UTF_8));
        tag.putByteArray("Fleet", JSON.toJson(this.fleet).getBytes(StandardCharsets.UTF_8));
        tag.putByteArray("Dispatch", JSON.toJson(this.dispatch).getBytes(StandardCharsets.UTF_8));
        return tag;
    }
}
