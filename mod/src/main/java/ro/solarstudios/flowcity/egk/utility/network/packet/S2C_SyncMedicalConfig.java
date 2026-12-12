package ro.solarstudios.flowcity.egk.utility.network.packet;

import com.google.gson.Gson;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;

public class S2C_SyncMedicalConfig {
    private final String jsonConfig;

    public S2C_SyncMedicalConfig(String jsonConfig) {
        this.jsonConfig = jsonConfig;
    }

    public S2C_SyncMedicalConfig(FriendlyByteBuf buf) {
        this.jsonConfig = buf.readUtf(262144);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jsonConfig, 262144);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            try {
                MedicalConfigManager.ConfigHolder holder = (MedicalConfigManager.ConfigHolder)new Gson().fromJson(this.jsonConfig, MedicalConfigManager.ConfigHolder.class);
                if (holder != null && holder.items != null) {
                    MedicalConfigManager.updateConfig(holder);
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }));
        return true;
    }
}
