package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRateLimiter;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopNetwork;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinMessage;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public record C2S_ECoinAdminAction(Action action, long target, long secondary, boolean flag, String text) {
    public C2S_ECoinAdminAction(FriendlyByteBuf b) {
        this(C2S_ECoinAdminAction.readAction(b), b.readLong(), b.readLong(), b.readBoolean(), b.readUtf(256));
    }

    private static Action readAction(FriendlyByteBuf b) {
        short i = b.readUnsignedByte();
        if (i >= Action.values().length) {
            throw new IllegalArgumentException("Invalid admin action");
        }
        return Action.values()[i];
    }

    public void encode(FriendlyByteBuf b) {
        b.writeByte(this.action.ordinal());
        b.writeLong(this.target);
        b.writeLong(this.secondary);
        b.writeBoolean(this.flag);
        b.writeUtf(this.text, 256);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null || !ECoinShopPermissions.admin(p) || !ECoinShopRateLimiter.allow(p.getUUID(), ECoinShopRateLimiter.Action.ADMIN)) {
                return;
            }
            String actor = p.getGameProfile().getName();
            CompletableFuture<Object> future = switch (this.action) {
                default -> throw new IncompatibleClassChangeError();
                case CREATE_CATEGORY -> ECoinShopRepository.createCategory(this.text, (int)Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, this.target)), actor);
                case DELETE_CATEGORY -> ECoinShopRepository.deleteCategory(this.target, this.secondary, actor, this.text);
                case ARCHIVE_PRODUCT -> ECoinShopRepository.archiveProduct(this.target, this.flag, actor, this.text);
                case FORCE_RESTOCK -> ECoinShopRepository.forceRestock(this.target, actor, this.text);
                case REFUND -> ECoinShopRepository.refundEligible(this.target, actor, this.text);
                case MOVE_PRODUCT -> ECoinShopRepository.moveProduct(this.target, (int)this.secondary, actor);
            };
            future.whenComplete((value, error) -> p.server.execute(() -> {
                EgkNet.sendToPlayer(new S2C_ECoinMessage((String)(error == null ? "Actiune salvata." : "Actiunea a esuat: " + error.getMessage()), error == null), p);
                ECoinShopNetwork.sendSnapshot(p, 0, true);
            }));
        });
        ctx.setPacketHandled(true);
    }

    public static enum Action {
        CREATE_CATEGORY,
        DELETE_CATEGORY,
        ARCHIVE_PRODUCT,
        FORCE_RESTOCK,
        REFUND,
        MOVE_PRODUCT;

    }
}
