package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;

public class C2S_HospitalRespawn {
    public C2S_HospitalRespawn() {
    }

    public C2S_HospitalRespawn(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && DownedManager.isDowned((Player)player)) {
                int threshold;
                if (DownedManager.isBeingHelped(player.getId())) {
                    return;
                }
                CompoundTag data = player.getPersistentData();
                int bleedoutTime = data.getInt("eutility.bleedout_time");
                threshold = data.contains("eutility.bleedout_respawn_at") ? data.getInt("eutility.bleedout_respawn_at") : 120;
                if (threshold >= 0 && bleedoutTime <= threshold) {
                    DownedManager.respawnToHospital(player);
                }
            }
        });
        return true;
    }
}
