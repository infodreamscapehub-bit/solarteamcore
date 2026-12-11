package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.BackpackVisualState;

public record S2C_SyncBackpackVisual(int playerId, int backpackItemId, int color) {
    private static final int NO_BACKPACK = -1;

    public S2C_SyncBackpackVisual {
        if (playerId < 0) {
            throw new IllegalArgumentException("Player entity ID must be non-negative");
        }
        if (backpackItemId < -1) {
            throw new IllegalArgumentException("Invalid backpack item ID");
        }
        if (backpackItemId == -1) {
            if (color != 0) {
                throw new IllegalArgumentException("Absent backpack must not have a colour");
            }
        } else if ((color & 0xFF000000) != 0) {
            throw new IllegalArgumentException("Backpack colour must be a 24-bit RGB value");
        }
    }

    public boolean hasBackpack() {
        return this.backpackItemId != -1;
    }

    public static S2C_SyncBackpackVisual decode(FriendlyByteBuf buffer) {
        int playerId = buffer.readVarInt();
        int serializedItemId = buffer.readVarInt();
        if (serializedItemId < 0) {
            throw new IllegalArgumentException("Invalid serialized backpack item ID");
        }
        return new S2C_SyncBackpackVisual(playerId, serializedItemId - 1, buffer.readInt());
    }

    public static void encode(S2C_SyncBackpackVisual message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.playerId);
        buffer.writeVarInt(message.backpackItemId + 1);
        buffer.writeInt(message.color);
    }

    public boolean handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> BackpackVisualState.apply(this)));
        context.setPacketHandled(true);
        return true;
    }
}
