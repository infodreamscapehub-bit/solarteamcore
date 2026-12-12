package ro.solarstudios.flowcity.egk.jobs.hoteon.block;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

public class EonAntennaBlockEntity
extends BlockEntity {
    private final Map<UUID, Long> playerCooldowns = new HashMap<UUID, Long>();

    public EonAntennaBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModBlockEntities.EON_ANTENNA.get(), pos, state);
    }

    public void startCooldown(UUID player, long seconds) {
        if (this.level != null) {
            this.playerCooldowns.put(player, this.level.getGameTime() + seconds * 20L);
            this.setChanged();
        }
    }

    public boolean isOnCooldown(UUID player) {
        if (this.level == null) {
            return false;
        }
        return this.playerCooldowns.getOrDefault(player, 0L) > this.level.getGameTime();
    }

    public long getCooldownSeconds(UUID player) {
        if (this.level == null) {
            return 0L;
        }
        long endTick = this.playerCooldowns.getOrDefault(player, 0L);
        long diff = endTick - this.level.getGameTime();
        return diff > 0L ? diff / 20L : 0L;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, EonAntennaBlockEntity blockEntity) {
        if (!level.isClientSide && level.getGameTime() % 100L == 0L && !blockEntity.playerCooldowns.isEmpty()) {
            long currentTime = level.getGameTime();
            boolean removed = blockEntity.playerCooldowns.entrySet().removeIf(entry -> (Long)entry.getValue() <= currentTime);
            if (removed) {
                blockEntity.setChanged();
            }
        }
    }

    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Long> entry : this.playerCooldowns.entrySet()) {
            CompoundTag cdTag = new CompoundTag();
            cdTag.putUUID("player", entry.getKey());
            cdTag.putLong("endTick", entry.getValue().longValue());
            list.add((Object)cdTag);
        }
        tag.put("playerCooldowns", (Tag)list);
    }

    public void load(CompoundTag tag) {
        super.load(tag);
        this.playerCooldowns.clear();
        if (tag.contains("playerCooldowns")) {
            ListTag list = tag.getList("playerCooldowns", 10);
            for (int i = 0; i < list.size(); ++i) {
                CompoundTag cdTag = list.getCompound(i);
                if (!cdTag.hasUUID("player")) continue;
                this.playerCooldowns.put(cdTag.getUUID("player"), cdTag.getLong("endTick"));
            }
        }
    }

    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create((BlockEntity)this);
    }

    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag);
        return tag;
    }
}
