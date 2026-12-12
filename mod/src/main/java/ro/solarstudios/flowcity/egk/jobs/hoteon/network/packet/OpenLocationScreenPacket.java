package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ClientPacketHandler;

public class OpenLocationScreenPacket {
    private final List<EonLocationManager.EonLocation> locations;

    public OpenLocationScreenPacket(List<EonLocationManager.EonLocation> locations) {
        this.locations = locations;
    }

    public OpenLocationScreenPacket(FriendlyByteBuf buf) {
        this.locations = new ArrayList<EonLocationManager.EonLocation>();
        int size = buf.readInt();
        if (size < 0 || size > 1000) {
            throw new DecoderException("Invalid locations list size: " + size);
        }
        for (int i = 0; i < size; ++i) {
            String name = buf.readUtf(256);
            int guiType = buf.readInt();
            int x = buf.readInt();
            int y = buf.readInt();
            int z = buf.readInt();
            String blockId = buf.readUtf(256);
            int cooldownSeconds = buf.readInt();
            String dimension = buf.readUtf(256);
            this.locations.add(new EonLocationManager.EonLocation(name, guiType, x, y, z, blockId, cooldownSeconds, dimension));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.locations.size());
        for (EonLocationManager.EonLocation loc : this.locations) {
            buf.writeUtf(loc.name);
            buf.writeInt(loc.guiType);
            buf.writeInt(loc.x);
            buf.writeInt(loc.y);
            buf.writeInt(loc.z);
            buf.writeUtf(loc.blockId);
            buf.writeInt(loc.cooldownSeconds);
            buf.writeUtf(loc.dimension != null ? loc.dimension : "minecraft:overworld");
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandler.handleOpenLocationScreen(this.locations)));
        context.setPacketHandled(true);
        return true;
    }
}
