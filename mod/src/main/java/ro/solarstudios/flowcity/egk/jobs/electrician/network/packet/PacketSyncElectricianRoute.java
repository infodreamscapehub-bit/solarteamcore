package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncElectricianRoute {
    private final String destName;
    private final double destX;
    private final double destY;
    private final double destZ;
    private final double radius;
    private final int deliveredCount;
    private final int totalTasks;
    private final String minigameType;
    private final boolean completed;
    private final int activeTaskIndex;
    private final int completedBitmask;

    public PacketSyncElectricianRoute(String destName, double destX, double destY, double destZ, double radius, int deliveredCount, int totalTasks, String minigameType, boolean completed, int activeTaskIndex, int completedBitmask) {
        this.destName = destName;
        this.destX = destX;
        this.destY = destY;
        this.destZ = destZ;
        this.radius = radius;
        this.deliveredCount = deliveredCount;
        this.totalTasks = totalTasks;
        this.minigameType = minigameType;
        this.completed = completed;
        this.activeTaskIndex = activeTaskIndex;
        this.completedBitmask = completedBitmask;
    }

    public PacketSyncElectricianRoute(FriendlyByteBuf buf) {
        this.destName = buf.readUtf(64);
        this.destX = buf.readDouble();
        this.destY = buf.readDouble();
        this.destZ = buf.readDouble();
        this.radius = buf.readDouble();
        this.deliveredCount = buf.readVarInt();
        this.totalTasks = buf.readVarInt();
        this.minigameType = buf.readUtf(32);
        this.completed = buf.readBoolean();
        this.activeTaskIndex = buf.readVarInt();
        this.completedBitmask = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.destName, 64);
        buf.writeDouble(this.destX);
        buf.writeDouble(this.destY);
        buf.writeDouble(this.destZ);
        buf.writeDouble(this.radius);
        buf.writeVarInt(this.deliveredCount);
        buf.writeVarInt(this.totalTasks);
        buf.writeUtf(this.minigameType, 32);
        buf.writeBoolean(this.completed);
        buf.writeVarInt(this.activeTaskIndex);
        buf.writeVarInt(this.completedBitmask);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.electricianDestName = this.destName;
            ClientAccess.electricianDestX = this.destX;
            ClientAccess.electricianDestY = this.destY;
            ClientAccess.electricianDestZ = this.destZ;
            ClientAccess.electricianDestRadius = this.radius;
            ClientAccess.electricianDeliveredCount = this.deliveredCount;
            ClientAccess.electricianTotalTasks = this.totalTasks;
            ClientAccess.electricianActiveMinigame = this.minigameType;
            ClientAccess.electricianActiveTaskCompleted = this.completed;
            ClientAccess.electricianActiveTaskIndex = this.activeTaskIndex;
            ClientAccess.electricianCompletedBitmask = this.completedBitmask;
        });
        ctx.get().setPacketHandled(true);
    }
}
