package ro.solarstudios.flowcity.egk.utility.network.packet;

import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitDefibClientAnimator;

public record S2C_MedkitShockEffect(int defibEntityId, int patientEntityId, int shockSeq, boolean hit) {
    public S2C_MedkitShockEffect(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readInt(), buf.readInt(), buf.readBoolean());
        if (buf.isReadable()) {
            throw new DecoderException("Trailing medkit shock effect bytes");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.defibEntityId);
        buf.writeInt(this.patientEntityId);
        buf.writeInt(this.shockSeq);
        buf.writeBoolean(this.hit);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> MedkitDefibClientAnimator.handleShockEffect(this.defibEntityId, this.patientEntityId, this.shockSeq, this.hit)));
        ctx.setPacketHandled(true);
        return true;
    }
}
