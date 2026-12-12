package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.ClientMedicalHandler;

public class S2C_OpenMedicalMinigame {
    private final int targetEntityId;
    private final boolean isMedkit;
    private final int tier;
    private final long token;
    private final int defibEntityId;

    public S2C_OpenMedicalMinigame(int targetEntityId, boolean isMedkit, int tier) {
        this(targetEntityId, isMedkit, tier, 0L, -1);
    }

    public S2C_OpenMedicalMinigame(int targetEntityId, boolean isMedkit, int tier, long token) {
        this(targetEntityId, isMedkit, tier, token, -1);
    }

    public S2C_OpenMedicalMinigame(int targetEntityId, boolean isMedkit, int tier, long token, int defibEntityId) {
        this.token = token;
        this.targetEntityId = targetEntityId;
        this.isMedkit = isMedkit;
        this.tier = tier;
        this.defibEntityId = defibEntityId;
    }

    public S2C_OpenMedicalMinigame(FriendlyByteBuf buf) {
        this.targetEntityId = buf.readInt();
        this.isMedkit = buf.readBoolean();
        this.tier = buf.readInt();
        this.token = buf.readLong();
        this.defibEntityId = buf.isReadable() ? buf.readInt() : -1;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.targetEntityId);
        buf.writeBoolean(this.isMedkit);
        buf.writeInt(this.tier);
        buf.writeLong(this.token);
        buf.writeInt(this.defibEntityId);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientMedicalHandler.openMinigame(this.targetEntityId, this.isMedkit, this.tier, this.token, this.defibEntityId)));
        return true;
    }
}
