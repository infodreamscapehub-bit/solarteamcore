package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;

public class PacketRefillFertilizer {
    private final float fillPercentage;

    public PacketRefillFertilizer(float fillPercentage) {
        this.fillPercentage = fillPercentage;
    }

    public PacketRefillFertilizer(FriendlyByteBuf buf) {
        this.fillPercentage = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(this.fillPercentage);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            BlockPos playerPos = player.blockPosition();
            String world = player.level().dimension().location().toString();
            FarmerLandManager.Station station = FarmerLandManager.getNearestStation("FERTILIZER", world, playerPos, 10.0);
            if (station == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa statia de fertilizant!", true), player);
                return;
            }
            FarmerVehicleManager.refillFertilizer(player, station, this.fillPercentage);
        });
        ctx.get().setPacketHandled(true);
    }
}
