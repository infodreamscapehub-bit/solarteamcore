package ro.solarstudios.flowcity.egk.utility.usigaraj.data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public class GarageDoor {
    private final String id;
    private UUID owner;
    private String pin;
    private final Set<UUID> sharedPlayers = new HashSet<UUID>();
    private final Map<BlockPos, BlockState> blockData = new HashMap<BlockPos, BlockState>();
    private boolean isOpen = false;
    private String levelDimension;

    public GarageDoor(String id, UUID owner) {
        this.id = id;
        this.owner = owner;
    }

    public String getId() {
        return this.id;
    }

    public UUID getOwner() {
        return this.owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public String getPin() {
        return this.pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }

    public Set<UUID> getSharedPlayers() {
        return this.sharedPlayers;
    }

    public Map<BlockPos, BlockState> getBlockData() {
        return this.blockData;
    }

    public boolean isOpen() {
        return this.isOpen;
    }

    public void setOpen(boolean open) {
        this.isOpen = open;
    }

    public String getLevelDimension() {
        return this.levelDimension;
    }

    public void setLevelDimension(String levelDimension) {
        this.levelDimension = levelDimension;
    }

    public void addBlock(BlockPos pos, BlockState state) {
        this.blockData.put(pos, state);
    }

    public void scanAndOpen(ServerLevel level) {
        if (this.levelDimension == null) {
            this.levelDimension = level.dimension().location().toString();
        }
        for (BlockPos pos : this.blockData.keySet()) {
            BlockState currentState = level.getBlockState(pos);
            if (currentState.isAir()) continue;
            this.blockData.put(pos, currentState);
        }
        this.isOpen = true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", this.id);
        tag.putUUID("owner", this.owner);
        if (this.pin != null) {
            tag.putString("pin", this.pin);
        }
        if (this.levelDimension != null) {
            tag.putString("dimension", this.levelDimension);
        }
        ListTag sharedList = new ListTag();
        for (UUID uuid : this.sharedPlayers) {
            CompoundTag uTag = new CompoundTag();
            uTag.putUUID("uuid", uuid);
            sharedList.add(uTag);
        }
        tag.put("shared", (Tag)sharedList);
        ListTag blockList = new ListTag();
        for (Map.Entry<BlockPos, BlockState> entry : this.blockData.entrySet()) {
            CompoundTag bTag = new CompoundTag();
            bTag.put("pos", (Tag)NbtUtils.writeBlockPos((BlockPos)entry.getKey()));
            bTag.put("state", (Tag)NbtUtils.writeBlockState((BlockState)entry.getValue()));
            blockList.add(bTag);
        }
        tag.put("blocks", (Tag)blockList);
        tag.putBoolean("isOpen", this.isOpen);
        return tag;
    }

    public static GarageDoor load(CompoundTag tag) {
        String id = tag.getString("id");
        UUID owner = tag.getUUID("owner");
        GarageDoor door = new GarageDoor(id, owner);
        if (tag.contains("pin")) {
            door.pin = tag.getString("pin");
        }
        if (tag.contains("dimension")) {
            door.levelDimension = tag.getString("dimension");
        }
        ListTag sharedList = tag.getList("shared", 10);
        for (int i = 0; i < sharedList.size(); ++i) {
            door.sharedPlayers.add(sharedList.getCompound(i).getUUID("uuid"));
        }
        ListTag blockList = tag.getList("blocks", 10);
        for (int i = 0; i < blockList.size(); ++i) {
            CompoundTag bTag = blockList.getCompound(i);
            BlockPos pos = NbtUtils.readBlockPos((CompoundTag)bTag.getCompound("pos"));
            BlockState state = NbtUtils.readBlockState((HolderGetter)BuiltInRegistries.BLOCK.asLookup(), (CompoundTag)bTag.getCompound("state"));
            door.blockData.put(pos, state);
        }
        if (tag.contains("isOpen")) {
            door.isOpen = tag.getBoolean("isOpen");
        }
        return door;
    }
}
