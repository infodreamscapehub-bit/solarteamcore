package ro.solarstudios.flowcity.egk.jobs.cavou.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class CavouSavedData
extends SavedData {
    private static final String DATA_NAME = "cavou_saved_data";
    private final Set<BlockPos> pendingGraveUnlocks = new HashSet<BlockPos>();
    private final Set<BlockPos> pendingGraveDefeats = new HashSet<BlockPos>();

    public static CavouSavedData load(CompoundTag tag) {
        int i;
        ListTag list;
        CavouSavedData data = new CavouSavedData();
        if (tag.contains("PendingUnlocks", 9)) {
            list = tag.getList("PendingUnlocks", 4);
            for (i = 0; i < list.size(); ++i) {
                data.pendingGraveUnlocks.add(BlockPos.of((long)((LongTag)list.get(i)).getAsLong()));
            }
        }
        if (tag.contains("PendingDefeats", 9)) {
            list = tag.getList("PendingDefeats", 4);
            for (i = 0; i < list.size(); ++i) {
                data.pendingGraveDefeats.add(BlockPos.of((long)((LongTag)list.get(i)).getAsLong()));
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag unlocksList = new ListTag();
        for (BlockPos pos : this.pendingGraveUnlocks) {
            unlocksList.add((Object)LongTag.valueOf((long)pos.asLong()));
        }
        tag.put("PendingUnlocks", (Tag)unlocksList);
        ListTag defeatsList = new ListTag();
        for (BlockPos pos : this.pendingGraveDefeats) {
            defeatsList.add((Object)LongTag.valueOf((long)pos.asLong()));
        }
        tag.put("PendingDefeats", (Tag)defeatsList);
        return tag;
    }

    public static CavouSavedData get(ServerLevel level) {
        return (CavouSavedData)level.getDataStorage().computeIfAbsent(CavouSavedData::load, CavouSavedData::new, DATA_NAME);
    }

    public void queueGraveUnlock(BlockPos pos) {
        if (pos != null && this.pendingGraveUnlocks.add(pos.immutable())) {
            this.setDirty();
        }
    }

    public void queueGraveDefeat(BlockPos pos) {
        if (pos != null && this.pendingGraveDefeats.add(pos.immutable())) {
            this.setDirty();
        }
    }

    public boolean isUnlockPending(BlockPos pos) {
        return pos != null && this.pendingGraveUnlocks.contains(pos);
    }

    public boolean isDefeatPending(BlockPos pos) {
        return pos != null && this.pendingGraveDefeats.contains(pos);
    }

    public boolean hasPendingUnlock(BlockPos pos) {
        return this.isUnlockPending(pos);
    }

    public void clearPending(BlockPos pos) {
        boolean changed;
        if (pos != null && (changed = this.pendingGraveUnlocks.remove(pos) | this.pendingGraveDefeats.remove(pos))) {
            this.setDirty();
        }
    }

    public void removePendingUnlock(BlockPos pos) {
        this.clearPending(pos);
    }
}
