package ro.solarstudios.flowcity.egk.net;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Canalul de retea al sistemelor portate din EGK core (usi de garaj, coin shop, scoala de soferi, jaf, joburi...).
 * In EGK fiecare modul isi inregistra pachetele intr-un registru central care tragea dupa el tot EGK-ul; aici fiecare
 * sistem portat isi adauga doar pachetele lui, din {@code EgkInit}.
 */
public final class EgkNet {
    private EgkNet() {}

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("flowcitycore", "egk"),
        () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static int id;

    public interface Handler<T> {
        void handle(T msg, Supplier<NetworkEvent.Context> ctx);
    }

    public static <T> void toClient(Class<T> c, Function<FriendlyByteBuf, T> dec, BiConsumer<T, FriendlyByteBuf> enc, Handler<T> h) {
        CHANNEL.messageBuilder(c, id++, NetworkDirection.PLAY_TO_CLIENT).decoder(dec).encoder(enc).consumerMainThread(h::handle).add();
    }

    public static <T> void toServer(Class<T> c, Function<FriendlyByteBuf, T> dec, BiConsumer<T, FriendlyByteBuf> enc, Handler<T> h) {
        CHANNEL.messageBuilder(c, id++, NetworkDirection.PLAY_TO_SERVER).decoder(dec).encoder(enc).consumerMainThread(h::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToAllTracking(MSG message, Entity entity) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }
}
