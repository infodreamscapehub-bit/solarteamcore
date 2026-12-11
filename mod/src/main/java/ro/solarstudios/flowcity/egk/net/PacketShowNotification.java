package ro.solarstudios.flowcity.egk.net;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Mesaj scurt catre jucator (inlocuieste notificarea EGK): apare deasupra hotbar-ului, rosu daca e avertisment. */
public class PacketShowNotification {
    private final String message;
    private final boolean warning;

    public PacketShowNotification(String message, boolean warning) {
        this.message = message;
        this.warning = warning;
    }

    public PacketShowNotification(FriendlyByteBuf buf) {
        this.message = buf.readUtf(Short.MAX_VALUE);
        this.warning = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.message);
        buf.writeBoolean(this.warning);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Client.show(this.message, this.warning)));
        ctx.get().setPacketHandled(true);
    }

    static final class Client {
        static void show(String msg, boolean warning) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            String m = msg.startsWith("§") ? msg : (warning ? "§c" : "§a") + msg;
            mc.player.displayClientMessage(Component.literal(m), true);
        }
    }
}
