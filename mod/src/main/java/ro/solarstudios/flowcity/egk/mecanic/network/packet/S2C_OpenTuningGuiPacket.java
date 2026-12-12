package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.mecanic.client.ClientAccess;

public class S2C_OpenTuningGuiPacket {
    private final int vehicleEntityId;
    private final Map<String, Double> prices;
    private final boolean ownerAccess;

    public S2C_OpenTuningGuiPacket(int vehicleEntityId, Map<String, Double> prices) {
        this(vehicleEntityId, prices, false);
    }

    public S2C_OpenTuningGuiPacket(int vehicleEntityId, Map<String, Double> prices, boolean ownerAccess) {
        this.vehicleEntityId = vehicleEntityId;
        this.prices = prices;
        this.ownerAccess = ownerAccess;
    }

    public S2C_OpenTuningGuiPacket(FriendlyByteBuf buf) {
        this.vehicleEntityId = buf.readInt();
        int size = buf.readInt();
        this.prices = new HashMap<String, Double>();
        for (int i = 0; i < size; ++i) {
            this.prices.put(buf.readUtf(128), buf.readDouble());
        }
        this.ownerAccess = buf.readableBytes() >= 1 && buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.vehicleEntityId);
        buf.writeInt(this.prices.size());
        for (Map.Entry<String, Double> entry : this.prices.entrySet()) {
            buf.writeUtf(entry.getKey(), 128);
            buf.writeDouble(entry.getValue().doubleValue());
        }
        buf.writeBoolean(this.ownerAccess);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openTuningGui(this.vehicleEntityId, this.prices, this.ownerAccess)));
        ctx.setPacketHandled(true);
        return true;
    }
}
