package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.ClientMedicalHandler;

public class S2C_OpenMedicalAdminGui {
    private final String jsonConfig;

    public S2C_OpenMedicalAdminGui(String jsonConfig) {
        this.jsonConfig = jsonConfig;
    }

    public S2C_OpenMedicalAdminGui(FriendlyByteBuf buf) {
        this.jsonConfig = buf.readUtf(262144);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jsonConfig, 262144);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientMedicalHandler.openAdminGui(this.jsonConfig)));
        return true;
    }
}
