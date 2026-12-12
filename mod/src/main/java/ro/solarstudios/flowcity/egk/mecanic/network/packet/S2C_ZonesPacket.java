package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.mecanic.database.MecanicDatabase;

/** Lista zonelor de mecanic pentru ecranul de admin. */
public class S2C_ZonesPacket {
    public final List<MecanicDatabase.MechanicZone> zones;

    public S2C_ZonesPacket(List<MecanicDatabase.MechanicZone> zones) {
        this.zones = new ArrayList<>(zones);
    }

    public S2C_ZonesPacket(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        this.zones = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            this.zones.add(new MecanicDatabase.MechanicZone(0, buf.readUtf(64), buf.readUtf(128), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zones.size());
        for (MecanicDatabase.MechanicZone z : this.zones) {
            buf.writeUtf(z.name(), 64);
            buf.writeUtf(z.world(), 128);
            buf.writeDouble(z.x());
            buf.writeDouble(z.y());
            buf.writeDouble(z.z());
            buf.writeDouble(z.radius());
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ro.solarstudios.flowcity.egk.mecanic.client.gui.ZonesScreen.show(this.zones)));
        ctx.setPacketHandled(true);
        return true;
    }
}
