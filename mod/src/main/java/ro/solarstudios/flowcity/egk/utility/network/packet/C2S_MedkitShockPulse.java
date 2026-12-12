package ro.solarstudios.flowcity.egk.utility.network.packet;

import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;

public record C2S_MedkitShockPulse(int targetEntityId, long token, boolean hit) {
    public C2S_MedkitShockPulse(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readLong(), buf.readBoolean());
        if (buf.isReadable()) {
            throw new DecoderException("Trailing medkit shock pulse bytes");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.targetEntityId);
        buf.writeLong(this.token);
        buf.writeBoolean(this.hit);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer patient;
            ServerPlayer sender = ctx.getSender();
            if (sender == null || this.token == 0L) {
                return;
            }
            if (!DownedManager.isHelpInteractor(this.targetEntityId, sender.getUUID())) {
                return;
            }
            if (!MedicalCare.matches(this.targetEntityId, this.token)) {
                return;
            }
            Entity patt1576$temp = sender.serverLevel().getEntity(this.targetEntityId);
            if (!(patt1576$temp instanceof ServerPlayer) || !DownedManager.isDowned((Player)(patient = (ServerPlayer)patt1576$temp))) {
                return;
            }
            MedkitDefibEntity defib = MedicalCare.activeDefib(sender, this.targetEntityId);
            if (defib == null || !defib.isMinigameActiveFor((Player)sender, (Player)patient)) {
                return;
            }
            if (defib.canTriggerShockPulse()) {
                defib.triggerShockPulse(patient, this.hit);
            }
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
