package ro.solarstudios.flowcity.egk.utility.primarie.network;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.primarie.PrimarieDatabase;
import ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen;

public class C2S_UpdateConfigPacket {
    private final String key;
    private final String value;

    public C2S_UpdateConfigPacket(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public C2S_UpdateConfigPacket(FriendlyByteBuf buf) {
        this.key = buf.readUtf(64);
        this.value = buf.readUtf(Short.MAX_VALUE);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.key, 64);
        buf.writeUtf(this.value, Short.MAX_VALUE);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null) {
                return;
            }
            if (sender.hasPermissions(2)) {
                PrimarieDatabase.setConfigValue(this.key, this.value);
                sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Configuratia '" + this.key + "' a fost salvata.")));
                this.syncToAll(sender.getServer());
            } else {
                sender.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Primarie] Nu ai permisiune de Primar pentru a schimba configuratii!"));
            }
        });
        context.setPacketHandled(true);
        return true;
    }

    private void syncToAll(MinecraftServer server) {
        Gson gson = new Gson();
        String configJson = gson.toJson(PrimarieDatabase.getConfig());
        String firmsJson = gson.toJson(PrimarieDatabase.getFirme().values());
        Iterator iterator = server.getPlayerList().getPlayers().iterator();
        while (iterator.hasNext()) {
            ServerPlayer player = (ServerPlayer)iterator.next();
            boolean isAdmin = player.hasPermissions(2);
            ArrayList<Integer> allowedFirms = new ArrayList<Integer>();
            for (PrimarieDatabase.Firma f : PrimarieDatabase.getFirme().values()) {
                String permNode = "firma." + f.nume.toLowerCase().replaceAll("[^a-zA-Z0-9]", "");
                if (!isAdmin && !PermissionHelper.hasRawPermission(player, permNode)) continue;
                allowedFirms.add(f.id);
            }
            EgkNet.sendToPlayer(new S2C_OpenPrimarieScreen(configJson, firmsJson, isAdmin, allowedFirms), player);
        }
        return;
    }
}
