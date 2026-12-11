package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.maps.database.MapDatabase;
import ro.solarstudios.flowcity.maps.logic.WaypointManager;

public class C2S_AddWaypointPacket {
    private final int id;
    private final String name;
    private final double x;
    private final double y;
    private final double z;
    private final int type;

    public C2S_AddWaypointPacket(String name, double x, double y, double z, int type) {
        this.id = -1;
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.type = type;
    }

    public C2S_AddWaypointPacket(int id, String name, double x, double y, double z, int type) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.type = type;
    }

    public C2S_AddWaypointPacket(FriendlyByteBuf buf) {
        this.id = buf.readVarInt();
        this.name = buf.readUtf(128);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.type = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.id);
        buf.writeUtf(this.name, 128);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeVarInt(this.type);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            boolean permitted;
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!(Double.isFinite(this.x) && Double.isFinite(this.y) && Double.isFinite(this.z))) {
                return;
            }
            if (Math.abs(this.x) > 3.0E7 || Math.abs(this.z) > 3.0E7) {
                return;
            }
            boolean bl = permitted = this.type == 0;
            if (this.type == 1 || this.type == 2) {
                boolean bl2 = permitted = player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
            }
            if (permitted) {
                String creatorUuid = player.getUUID().toString();
                if (this.id >= 0) {
                    WaypointManager.updateWaypoint(this.id, this.name, this.type, player);
                } else {
                    if (this.type == 0) {
                        boolean isAdmin;
                        boolean bl3 = isAdmin = player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
                        if (!isAdmin) {
                            int currentCount = 0;
                            for (MapDatabase.WaypointData wp : WaypointManager.getWaypointsCache()) {
                                if (!creatorUuid.equals(wp.creatorUuid()) || wp.type() != 0) continue;
                                ++currentCount;
                            }
                            if (currentCount >= 20) {
                                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAi atins limita maxima de 20 puncte de control personale!"));
                                return;
                            }
                        }
                    }
                    String dimension = player.level().dimension().location().toString();
                    WaypointManager.getWaypointsCache().add(new MapDatabase.WaypointData(-1, this.name, this.x, this.y, this.z, creatorUuid, this.type, dimension));
                    WaypointManager.addWaypoint(this.name, this.x, this.y, this.z, creatorUuid, this.type, dimension);
                }
            }
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
