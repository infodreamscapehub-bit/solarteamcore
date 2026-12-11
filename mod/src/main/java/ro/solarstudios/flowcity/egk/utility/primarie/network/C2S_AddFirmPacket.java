package ro.solarstudios.flowcity.egk.utility.primarie.network;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.UUID;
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

public class C2S_AddFirmPacket {
    private final String name;
    private final String type;
    private final String ownerName;
    private final double x;
    private final double y;
    private final double z;

    public C2S_AddFirmPacket(String name, String type, String ownerName, double x, double y, double z) {
        this.name = name;
        this.type = type;
        this.ownerName = ownerName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public C2S_AddFirmPacket(FriendlyByteBuf buf) {
        this.name = buf.readUtf(128);
        this.type = buf.readUtf(64);
        this.ownerName = buf.readUtf(32);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.name, 128);
        buf.writeUtf(this.type, 64);
        buf.writeUtf(this.ownerName, 32);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null) {
                return;
            }
            if (sender.hasPermissions(2)) {
                ServerPlayer target = sender.getServer().getPlayerList().getPlayerByName(this.ownerName);
                String uuid = target != null ? target.getUUID().toString() : UUID.randomUUID().toString();
                String finalOwnerName = target != null ? target.getScoreboardName() : this.ownerName;
                PrimarieDatabase.addFirma(this.name, this.type, uuid, finalOwnerName, this.x, this.y, this.z);
                sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Firma '" + this.name + "' a fost inregistrata cu succes!")));
                this.syncToAll(sender.getServer());
            } else {
                sender.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Primarie] Nu ai permisiune de Primar pentru a inregistra firme!"));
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
