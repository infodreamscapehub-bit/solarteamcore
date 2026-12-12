package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.mecanic.client.ClientAccess;

public class S2C_OpenAdminGuiPacket {
    private final Map<String, Double> prices;

    public S2C_OpenAdminGuiPacket(Map<String, Double> prices) {
        this.prices = prices;
    }

    public S2C_OpenAdminGuiPacket(FriendlyByteBuf buf) {
        int size = buf.readInt();
        this.prices = new HashMap<String, Double>();
        for (int i = 0; i < size; ++i) {
            this.prices.put(buf.readUtf(128), buf.readDouble());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.prices.size());
        for (Map.Entry<String, Double> entry : this.prices.entrySet()) {
            buf.writeUtf(entry.getKey(), 128);
            buf.writeDouble(entry.getValue().doubleValue());
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openAdminGui(this.prices)));
        ctx.setPacketHandled(true);
        return true;
    }
}
