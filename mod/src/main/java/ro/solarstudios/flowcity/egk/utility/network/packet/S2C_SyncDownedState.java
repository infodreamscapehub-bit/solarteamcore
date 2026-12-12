package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.ClientDownedState;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;

public class S2C_SyncDownedState {
    private final UUID playerUuid;
    private final boolean downed;
    private final float yaw;
    private final int bleedoutTime;
    private final int maxBleedoutTime;
    private final int respawnThreshold;
    private final boolean stabilized;
    private final boolean beingHelped;
    private boolean conscious;
    private long start;

    public S2C_SyncDownedState(UUID playerUuid, boolean downed, float yaw) {
        this(playerUuid, downed, yaw, 300, false, false);
    }

    public S2C_SyncDownedState(UUID playerUuid, boolean downed, float yaw, int bleedoutTime, boolean stabilized) {
        this(playerUuid, downed, yaw, bleedoutTime, stabilized, false);
    }

    public S2C_SyncDownedState(UUID playerUuid, boolean downed, float yaw, int bleedoutTime, boolean stabilized, boolean beingHelped) {
        this(playerUuid, downed, yaw, bleedoutTime, Math.max(300, bleedoutTime), 120, stabilized, beingHelped);
    }

    public S2C_SyncDownedState(UUID playerUuid, boolean downed, float yaw, int bleedoutTime, int maxBleedoutTime, int respawnThreshold, boolean stabilized, boolean beingHelped) {
        this.playerUuid = playerUuid;
        this.downed = downed;
        this.yaw = yaw;
        this.bleedoutTime = bleedoutTime;
        this.maxBleedoutTime = Math.max(1, maxBleedoutTime);
        this.respawnThreshold = respawnThreshold;
        this.stabilized = stabilized;
        this.beingHelped = beingHelped;
    }

    public S2C_SyncDownedState(ServerPlayer p) {
        this(p.getUUID(), DownedManager.isDowned((Player)p), p.getPersistentData().getFloat("eutility.downed_yaw"), p.getPersistentData().getInt("eutility.bleedout_time"), p.getPersistentData().contains("eutility.bleedout_max") ? p.getPersistentData().getInt("eutility.bleedout_max") : 300, p.getPersistentData().contains("eutility.bleedout_respawn_at") ? p.getPersistentData().getInt("eutility.bleedout_respawn_at") : 120, p.getPersistentData().getBoolean("eutility.is_stabilized"), DownedManager.isBeingHelped(p.getId()));
        this.conscious = MedicalCare.conscious((Player)p);
        this.start = p.getPersistentData().getLong("MedicalFallTick");
    }

    public S2C_SyncDownedState(FriendlyByteBuf buf) {
        this.playerUuid = buf.readUUID();
        this.downed = buf.readBoolean();
        this.yaw = buf.readFloat();
        this.bleedoutTime = buf.readInt();
        this.maxBleedoutTime = Math.max(1, buf.readInt());
        this.respawnThreshold = buf.readInt();
        this.stabilized = buf.readBoolean();
        this.beingHelped = buf.readBoolean();
        this.conscious = buf.readBoolean();
        this.start = buf.readLong();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUUID(this.playerUuid);
        buf.writeBoolean(this.downed);
        buf.writeFloat(this.yaw);
        buf.writeInt(this.bleedoutTime);
        buf.writeInt(this.maxBleedoutTime);
        buf.writeInt(this.respawnThreshold);
        buf.writeBoolean(this.stabilized);
        buf.writeBoolean(this.beingHelped);
        buf.writeBoolean(this.conscious);
        buf.writeLong(this.start);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            ClientDownedState.medicalPose(this.playerUuid, this.downed && this.conscious, this.downed ? this.start : -1L);
            ClientDownedState.setDowned(this.playerUuid, this.downed, this.yaw, this.bleedoutTime, this.maxBleedoutTime, this.respawnThreshold, this.stabilized, this.beingHelped);
        }));
        return true;
    }
}
