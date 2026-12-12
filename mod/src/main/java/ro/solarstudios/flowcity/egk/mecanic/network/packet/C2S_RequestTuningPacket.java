package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.mecanic.command.MecanicCommand;

/** Clientul cere meniul de tuning pentru masina lui de pe locul de mecanic (NPC-ul de tuning, butonul din garaj). */
public class C2S_RequestTuningPacket {
    public C2S_RequestTuningPacket() {}

    public C2S_RequestTuningPacket(FriendlyByteBuf buf) {}

    public void toBytes(FriendlyByteBuf buf) {}

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p != null) MecanicCommand.openFor(p);
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
