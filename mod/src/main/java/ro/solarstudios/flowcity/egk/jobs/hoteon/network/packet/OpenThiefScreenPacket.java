package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ClientPacketHandler;

public class OpenThiefScreenPacket {
    private final BlockPos pos;
    private final int antennaTypeOrdinal;

    public OpenThiefScreenPacket(BlockPos pos, int antennaTypeOrdinal) {
        this.pos = pos;
        this.antennaTypeOrdinal = antennaTypeOrdinal;
    }

    public OpenThiefScreenPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.antennaTypeOrdinal = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeInt(this.antennaTypeOrdinal);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandler.handleOpenScreen(this.pos, this.antennaTypeOrdinal)));
        context.setPacketHandled(true);
        return true;
    }
}
