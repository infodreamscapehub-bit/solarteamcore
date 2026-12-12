package ro.solarstudios.flowcity.egk.jobs.core.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.command.JobsCommand;
import ro.solarstudios.flowcity.egk.jobs.core.logic.JobConfigManager;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;

public class PacketUpdateJobConfig {
    private final String jobId;
    private final String salary;
    private final int hoursRequired;
    private final String location;
    private final String difficulty;
    private final boolean isActive;
    private final List<String> addCmds;
    private final List<String> removeCmds;
    private final String shortDesc;
    private final String fullDesc;
    private final String requiredLicense;

    public PacketUpdateJobConfig(String jobId, String salary, int hoursRequired, String location, String difficulty, boolean isActive, List<String> addCmds, List<String> removeCmds, String shortDesc, String fullDesc, String requiredLicense) {
        this.jobId = jobId;
        this.salary = salary;
        this.hoursRequired = hoursRequired;
        this.location = location;
        this.difficulty = difficulty;
        this.isActive = isActive;
        this.addCmds = addCmds != null ? addCmds : new ArrayList();
        this.removeCmds = removeCmds != null ? removeCmds : new ArrayList();
        this.shortDesc = shortDesc;
        this.fullDesc = fullDesc;
        this.requiredLicense = requiredLicense;
    }

    public PacketUpdateJobConfig(FriendlyByteBuf buf) {
        this.jobId = buf.readUtf(32);
        this.salary = buf.readUtf(32);
        this.hoursRequired = buf.readVarInt();
        this.location = buf.readUtf(128);
        this.difficulty = buf.readUtf(32);
        this.isActive = buf.readBoolean();
        int addSize = buf.readVarInt();
        this.addCmds = new ArrayList<String>();
        for (int i = 0; i < addSize; ++i) {
            this.addCmds.add(buf.readUtf(256));
        }
        int removeSize = buf.readVarInt();
        this.removeCmds = new ArrayList<String>();
        for (int i = 0; i < removeSize; ++i) {
            this.removeCmds.add(buf.readUtf(256));
        }
        this.shortDesc = buf.readUtf(1024);
        this.fullDesc = buf.readUtf(4096);
        this.requiredLicense = buf.readUtf(256);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jobId, 32);
        buf.writeUtf(this.salary, 32);
        buf.writeVarInt(this.hoursRequired);
        buf.writeUtf(this.location, 128);
        buf.writeUtf(this.difficulty, 32);
        buf.writeBoolean(this.isActive);
        buf.writeVarInt(this.addCmds.size());
        for (String cmd : this.addCmds) {
            buf.writeUtf(cmd, 256);
        }
        buf.writeVarInt(this.removeCmds.size());
        for (String cmd : this.removeCmds) {
            buf.writeUtf(cmd, 256);
        }
        buf.writeUtf(this.shortDesc, 1024);
        buf.writeUtf(this.fullDesc, 4096);
        buf.writeUtf(this.requiredLicense, 256);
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
        int ADMIN_PERMISSION_LEVEL = 2;
        if (!player.hasPermissions(2)) {
            context.enqueueWork(() -> ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea sa modifici joburile!", true), player));
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            Job existing = JobConfigManager.getJob(this.jobId);
            if (existing != null) {
                Job updated = new Job(existing.id, existing.title, existing.category, this.hoursRequired, this.salary, this.difficulty, existing.icon, existing.fromColor, existing.toColor, this.shortDesc, this.fullDesc, existing.tasks, this.location, this.isActive, this.addCmds, this.removeCmds, this.requiredLicense);
                updated.hasCustomGps = existing.hasCustomGps;
                updated.gpsX = existing.gpsX;
                updated.gpsY = existing.gpsY;
                updated.gpsZ = existing.gpsZ;
                updated.gpsWorld = existing.gpsWorld;
                JobConfigManager.updateJob(updated);
                ModNetwork.sendToPlayer(new PacketShowNotification("Configuratie salvata pentru " + existing.title + "!", false), player);
                JobsCommand.openJobsScreenForPlayerEx(player, true);
            }
        });
        context.setPacketHandled(true);
    }
}
