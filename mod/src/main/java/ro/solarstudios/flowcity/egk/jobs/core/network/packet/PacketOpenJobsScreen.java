package ro.solarstudios.flowcity.egk.jobs.core.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;

public class PacketOpenJobsScreen {
    private final int playtimeHours;
    private final int ownId;
    private final String activeJobId;
    private final boolean adminMode;
    private final List<Job> jobs;

    public PacketOpenJobsScreen(int playtimeHours, int ownId, String activeJobId, boolean adminMode, List<Job> jobs) {
        this.playtimeHours = playtimeHours;
        this.ownId = ownId;
        this.activeJobId = activeJobId;
        this.adminMode = adminMode;
        this.jobs = jobs;
    }

    public PacketOpenJobsScreen(FriendlyByteBuf buf) {
        this.playtimeHours = buf.readVarInt();
        this.ownId = buf.readVarInt();
        this.activeJobId = buf.readBoolean() ? buf.readUtf(32) : null;
        this.adminMode = buf.readBoolean();
        int size = buf.readVarInt();
        this.jobs = new ArrayList<Job>(size);
        for (int i = 0; i < size; ++i) {
            String id = buf.readUtf(32);
            String title = buf.readUtf(64);
            String category = buf.readUtf(16);
            int hoursRequired = buf.readVarInt();
            String salary = buf.readUtf(32);
            String difficulty = buf.readUtf(32);
            String icon = buf.readUtf(256);
            int fromColor = buf.readInt();
            int toColor = buf.readInt();
            String shortDesc = buf.readUtf(256);
            String fullDesc = buf.readUtf(4096);
            int tasksSize = buf.readVarInt();
            ArrayList<String> tasks = new ArrayList<String>(tasksSize);
            for (int t = 0; t < tasksSize; ++t) {
                tasks.add(buf.readUtf(128));
            }
            String location = buf.readUtf(128);
            boolean isActive = buf.readBoolean();
            int addSize = buf.readVarInt();
            ArrayList<String> addCmds = new ArrayList<String>(addSize);
            for (int t = 0; t < addSize; ++t) {
                addCmds.add(buf.readUtf(256));
            }
            int removeSize = buf.readVarInt();
            ArrayList<String> removeCmds = new ArrayList<String>(removeSize);
            for (int t = 0; t < removeSize; ++t) {
                removeCmds.add(buf.readUtf(256));
            }
            String requiredLicense = buf.readUtf(128);
            this.jobs.add(new Job(id, title, category, hoursRequired, salary, difficulty, icon, fromColor, toColor, shortDesc, fullDesc, tasks, location, isActive, addCmds, removeCmds, requiredLicense));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.playtimeHours);
        buf.writeVarInt(this.ownId);
        if (this.activeJobId != null) {
            buf.writeBoolean(true);
            buf.writeUtf(this.activeJobId, 32);
        } else {
            buf.writeBoolean(false);
        }
        buf.writeBoolean(this.adminMode);
        buf.writeVarInt(this.jobs.size());
        for (Job job : this.jobs) {
            buf.writeUtf(job.id, 32);
            buf.writeUtf(job.title, 64);
            buf.writeUtf(job.category, 16);
            buf.writeVarInt(job.hoursRequired);
            buf.writeUtf(job.salary, 32);
            buf.writeUtf(job.difficulty, 32);
            buf.writeUtf(job.icon, 256);
            buf.writeInt(job.fromColor);
            buf.writeInt(job.toColor);
            buf.writeUtf(job.shortDesc, 256);
            buf.writeUtf(job.fullDesc != null ? job.fullDesc : "", 4096);
            buf.writeVarInt(job.tasks.size());
            for (String string : job.tasks) {
                buf.writeUtf(string, 128);
            }
            buf.writeUtf(job.location != null ? job.location : "", 128);
            buf.writeBoolean(job.isActive);
            java.util.List<String> addCmds = job.onLicenseAddCommands != null ? job.onLicenseAddCommands : new ArrayList<String>();
            buf.writeVarInt(addCmds.size());
            for (String cmd : addCmds) {
                buf.writeUtf(cmd, 256);
            }
            java.util.List<String> arrayList = job.onLicenseRemoveCommands != null ? job.onLicenseRemoveCommands : new ArrayList<String>();
            buf.writeVarInt(arrayList.size());
            for (String cmd : arrayList) {
                buf.writeUtf(cmd, 256);
            }
            buf.writeUtf(job.requiredLicense != null ? job.requiredLicense : "", 128);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openJobsScreen(this.playtimeHours, this.ownId, this.activeJobId, this.adminMode, this.jobs)));
        ctx.get().setPacketHandled(true);
    }
}
