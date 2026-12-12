package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.medical.client.StretcherAnimation;

public final class S2C_MedicalCarryTransition {
    private final Phase phase;
    private final int medicId;
    private final int patientId;
    private final int cartId;
    private final long startTick;
    private final int durationTicks;

    public S2C_MedicalCarryTransition(Phase phase, int medicId, int patientId, int cartId, long startTick, int durationTicks) {
        this.phase = phase == null ? Phase.NONE : phase;
        this.medicId = medicId;
        this.patientId = patientId;
        this.cartId = cartId;
        this.startTick = startTick;
        this.durationTicks = Math.max(1, durationTicks);
    }

    public S2C_MedicalCarryTransition(FriendlyByteBuf buf) {
        int ord = buf.readByte() & 0xFF;
        Phase[] values = Phase.values();
        if (ord >= values.length) {
            throw new IllegalArgumentException("Invalid medical carry transition phase: " + ord);
        }
        this.phase = values[ord];
        this.medicId = buf.readVarInt();
        this.patientId = buf.readVarInt();
        this.cartId = buf.readVarInt();
        this.startTick = buf.readVarLong();
        this.durationTicks = Math.max(1, buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeByte(this.phase.ordinal());
        buf.writeVarInt(this.medicId);
        buf.writeVarInt(this.patientId);
        buf.writeVarInt(this.cartId);
        buf.writeVarLong(this.startTick);
        buf.writeVarInt(this.durationTicks);
    }

    public Phase phase() {
        return this.phase;
    }

    public int medicId() {
        return this.medicId;
    }

    public int patientId() {
        return this.patientId;
    }

    public int cartId() {
        return this.cartId;
    }

    public long startTick() {
        return this.startTick;
    }

    public int durationTicks() {
        return this.durationTicks;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientOnly.apply(this.phase, this.medicId, this.patientId, this.cartId, this.startTick, this.durationTicks)));
        return true;
    }

    public static enum Phase {
        NONE,
        PICKUP,
        PLACE;

    }

    private static final class ClientOnly {
        private ClientOnly() {
        }

        private static void apply(Phase phase, int medicId, int patientId, int cartId, long startTick, int durationTicks) {
            StretcherAnimation.setCarryTransition(phase, medicId, patientId, cartId, startTick, durationTicks);
        }
    }
}
