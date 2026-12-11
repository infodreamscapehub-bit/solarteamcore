package ro.solarstudios.flowcity.egk.utility.usigaraj.data;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;

public class GarageDoorSaveData
extends SavedData {
    private final Map<String, GarageDoor> doors = new ConcurrentHashMap<String, GarageDoor>();
    private int cooldownSeconds = 5;

    public Map<String, GarageDoor> getDoors() {
        return this.doors;
    }

    public int getCooldownSeconds() {
        return this.cooldownSeconds;
    }

    public void setCooldownSeconds(int cooldownSeconds) {
        this.cooldownSeconds = cooldownSeconds;
        this.setDirty();
    }

    public static GarageDoorSaveData load(CompoundTag nbt) {
        GarageDoorSaveData data = new GarageDoorSaveData();
        ListTag list = nbt.getList("doors", 10);
        for (int i = 0; i < list.size(); ++i) {
            GarageDoor door = GarageDoor.load(list.getCompound(i));
            data.doors.put(door.getId(), door);
        }
        data.cooldownSeconds = nbt.contains("cooldownSeconds") ? nbt.getInt("cooldownSeconds") : 5;
        return data;
    }

    public CompoundTag save(CompoundTag nbt) {
        ListTag list = new ListTag();
        for (GarageDoor door : this.doors.values()) {
            list.add(door.save());
        }
        nbt.put("doors", (Tag)list);
        nbt.putInt("cooldownSeconds", this.cooldownSeconds);
        return nbt;
    }

    public static GarageDoorSaveData get(ServerLevel level) {
        return (GarageDoorSaveData)level.getServer().overworld().getDataStorage().computeIfAbsent(GarageDoorSaveData::load, GarageDoorSaveData::new, "usi_garaj");
    }
}
