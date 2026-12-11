package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestShareGuiPacket;

public class ServerboundShareKeyPacket {
    private final String doorId;
    private final String targetPlayerName;
    private final boolean add;
    private final boolean fromRemote;

    public ServerboundShareKeyPacket(String doorId, String targetPlayerName, boolean add) {
        this(doorId, targetPlayerName, add, false);
    }

    public ServerboundShareKeyPacket(String doorId, String targetPlayerName, boolean add, boolean fromRemote) {
        this.doorId = doorId;
        this.targetPlayerName = targetPlayerName;
        this.add = add;
        this.fromRemote = fromRemote;
    }

    public ServerboundShareKeyPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
        this.targetPlayerName = buf.readUtf(64);
        this.add = buf.readBoolean();
        this.fromRemote = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
        buf.writeUtf(this.targetPlayerName);
        buf.writeBoolean(this.add);
        buf.writeBoolean(this.fromRemote);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            GarageDoorSaveData data = GarageDoorSaveData.get(player.serverLevel());
            GarageDoor door = data.getDoors().get(this.doorId);
            if (door == null) return;
            if (!door.getOwner().equals(player.getUUID()) && !player.hasPermissions(2)) {
                player.displayClientMessage((Component)Component.literal((String)"\u00a7cDoar proprietarul modifica cheile!"), true);
                return;
            }
            ServerPlayer target = player.server.getPlayerList().getPlayerByName(this.targetPlayerName);
            if (target == null && this.add) {
                player.displayClientMessage((Component)Component.literal((String)"\u00a7cJucatorul nu e online!"), true);
                return;
            }
            if (this.add && target != null) {
                if (target.getUUID().equals(player.getUUID())) {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cEsti deja proprietar!"), true);
                    return;
                }
                door.getSharedPlayers().add(target.getUUID());
                data.setDirty();
                player.displayClientMessage((Component)Component.literal((String)("\u00a7aCheie oferita lui " + target.getGameProfile().getName())), true);
                target.displayClientMessage((Component)Component.literal((String)("\u00a7aAi primit cheia '" + this.doorId + "' de la " + player.getGameProfile().getName())), true);
            } else if (!this.add) {
                UUID targetUuid;
                block14: {
                    String cleanName;
                    String string = cleanName = this.targetPlayerName == null ? "" : this.targetPlayerName.replace("...", "").trim();
                    if (cleanName.isEmpty()) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7cNume invalid!"), true);
                        return;
                    }
                    targetUuid = null;
                    if (target != null) {
                        targetUuid = target.getUUID();
                    } else {
                        try {
                            targetUuid = UUID.fromString(cleanName);
                        }
                        catch (IllegalArgumentException ignored) {
                            if (cleanName.length() < 8) break block14;
                            for (UUID uuid : door.getSharedPlayers()) {
                                if (!uuid.toString().substring(0, 8).equalsIgnoreCase(cleanName.substring(0, 8))) continue;
                                targetUuid = uuid;
                                break;
                            }
                        }
                    }
                }
                if (targetUuid != null && door.getSharedPlayers().remove(targetUuid)) {
                    data.setDirty();
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7aCheie revocata!"), true);
                } else {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cJucatorul nu are cheie!"), true);
                }
            }
            new ServerboundRequestShareGuiPacket(this.doorId, this.fromRemote).handle(supplier);
        });
        return true;
    }
}
