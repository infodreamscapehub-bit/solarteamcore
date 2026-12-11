package ro.solarstudios.flowcity.maps.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.ClientAccess;

public class S2C_SyncWaypointsPacket {
    private final List<WaypointEntry> entries;

    public S2C_SyncWaypointsPacket(List<WaypointEntry> entries) {
        this.entries = entries;
    }

    public S2C_SyncWaypointsPacket(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > 10000) {
            throw new IllegalArgumentException("Numar prea mare de waypoints!");
        }
        this.entries = new ArrayList<WaypointEntry>(count);
        for (int i = 0; i < count; ++i) {
            this.entries.add(new WaypointEntry(buf.readVarInt(), buf.readUtf(128), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entries.size());
        for (WaypointEntry entry : this.entries) {
            buf.writeVarInt(entry.id());
            buf.writeUtf(entry.name(), 128);
            buf.writeDouble(entry.x());
            buf.writeDouble(entry.y());
            buf.writeDouble(entry.z());
            buf.writeVarInt(entry.type());
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.updateWaypoints(this.entries)));
        ctx.setPacketHandled(true);
        return true;
    }

    public static class WaypointEntry {
        private final int id;
        private final String name;
        private final double x;
        private final double y;
        private final double z;
        private final int type;
        private final String cleanName;
        private final String displayName;
        private final String shortName;
        private final int iconIndex;

        public WaypointEntry(int id, String name, double x, double y, double z, int type) {
            int endTag;
            this.id = id;
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            String rawName = name == null ? "" : name;
            rawName = rawName.replace("\u00c2\u00a7", "\u00a7");
            rawName = rawName.replace("\ufffd", "\u00a7");
            int index = -1;
            int startTag = rawName.indexOf("[icon=");
            if (startTag != -1 && (endTag = rawName.indexOf("]", startTag)) != -1) {
                try {
                    String numStr = rawName.substring(startTag + 6, endTag).trim();
                    index = Integer.parseInt(numStr);
                }
                catch (Exception numStr) {
                    // empty catch block
                }
            }
            this.iconIndex = index;
            String clean = rawName;
            if (clean.contains(" [icon=")) {
                clean = clean.substring(0, clean.indexOf(" [icon="));
            } else if (clean.contains("[icon=")) {
                clean = clean.substring(0, clean.indexOf("[icon="));
            }
            if (clean.contains(" [item=")) {
                clean = clean.substring(0, clean.indexOf(" [item="));
            } else if (clean.contains("[item=")) {
                clean = clean.substring(0, clean.indexOf("[item="));
            }
            this.cleanName = clean;
            String disp = clean;
            if (disp.startsWith("\u00a7") && disp.length() >= 2) {
                disp = disp.substring(2);
            }
            this.displayName = disp;
            this.shortName = disp.length() > 3 ? disp.substring(0, 3) : disp;
        }

        public int id() {
            return this.id;
        }

        public String name() {
            return this.name;
        }

        public double x() {
            return this.x;
        }

        public double y() {
            return this.y;
        }

        public double z() {
            return this.z;
        }

        public int type() {
            return this.type;
        }

        public String cleanName() {
            return this.cleanName;
        }

        public String displayName() {
            return this.displayName;
        }

        public String shortName() {
            return this.shortName;
        }

        public int iconIndex() {
            return this.iconIndex;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || this.getClass() != o.getClass()) {
                return false;
            }
            WaypointEntry that = (WaypointEntry)o;
            return this.id == that.id;
        }

        public int hashCode() {
            return Objects.hash(this.id);
        }
    }
}
