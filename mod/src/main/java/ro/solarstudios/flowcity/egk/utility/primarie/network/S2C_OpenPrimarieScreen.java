package ro.solarstudios.flowcity.egk.utility.primarie.network;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.primarie.client.PrimarieClientHandlers;

public class S2C_OpenPrimarieScreen {
    private final String configJson;
    private final String firmsJson;
    private final boolean isAdmin;
    private final List<Integer> allowedFirms;

    public S2C_OpenPrimarieScreen(String configJson, String firmsJson, boolean isAdmin, List<Integer> allowedFirms) {
        this.configJson = configJson;
        this.firmsJson = firmsJson;
        this.isAdmin = isAdmin;
        this.allowedFirms = allowedFirms != null ? allowedFirms : new ArrayList();
    }

    public S2C_OpenPrimarieScreen(FriendlyByteBuf buf) {
        this.configJson = buf.readUtf(262144);
        this.firmsJson = buf.readUtf(262144);
        this.isAdmin = buf.readBoolean();
        int size = buf.readInt();
        this.allowedFirms = new ArrayList<Integer>();
        int i = 0;
        while (i < size) {
            this.allowedFirms.add(buf.readInt());
            ++i;
        }
        return;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.configJson, 262144);
        buf.writeUtf(this.firmsJson, 262144);
        buf.writeBoolean(this.isAdmin);
        buf.writeInt(this.allowedFirms.size());
        Iterator<Integer> iterator = this.allowedFirms.iterator();
        while (iterator.hasNext()) {
            int id = iterator.next();
            buf.writeInt(id);
        }
        return;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> PrimarieClientHandlers.openScreen(this.configJson, this.firmsJson, this.isAdmin, this.allowedFirms)));
        return true;
    }
}
