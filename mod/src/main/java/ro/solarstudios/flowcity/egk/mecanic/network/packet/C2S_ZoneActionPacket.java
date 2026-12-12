package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.mecanic.logic.MechanicManager;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

/** Zonele de mecanic din interfata de admin: 0 = adauga la pozitia ta, 1 = sterge, 2 = cere lista. */
public class C2S_ZoneActionPacket {
    private final int action;
    private final String name;
    private final double radius;

    public C2S_ZoneActionPacket(int action, String name, double radius) {
        this.action = action;
        this.name = name;
        this.radius = radius;
    }

    public C2S_ZoneActionPacket(FriendlyByteBuf buf) {
        this.action = buf.readVarInt();
        this.name = buf.readUtf(64);
        this.radius = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.action);
        buf.writeUtf(this.name, 64);
        buf.writeDouble(this.radius);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null) return;
            if (!p.hasPermissions(2) && !PermissionHelper.checkPermission(p, "emecanic.command.admin")) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu ai acces la zonele de mecanic!", true), p);
                return;
            }
            String n = this.name == null ? "" : this.name.trim().replaceAll("[^A-Za-z0-9_\\-]", "_");
            if (this.action == 0) {
                if (n.isEmpty() || this.radius < 1.0 || this.radius > 64.0) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nume gol sau raza in afara limitelor (1-64)!", true), p);
                    return;
                }
                MechanicManager.createZone(n, p.level().dimension().location().toString(), p.getX(), p.getY(), p.getZ(), this.radius);
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Zona '" + n + "' a fost creata aici.", false), p);
            } else if (this.action == 1) {
                MechanicManager.deleteZone(n);
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Zona '" + n + "' a fost stearsa.", false), p);
            }
            // lista se trimite dupa ce baza de date a terminat (create/delete sunt asincrone)
            MechanicManager.afterZonesChanged((() -> ModNetwork.sendToPlayer(new S2C_ZonesPacket(MechanicManager.getZones()), p));
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
