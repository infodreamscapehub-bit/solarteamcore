package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;

public class PacketBuySupply {
    private static final Set<UUID> ACTIVE_PURCHASES = ConcurrentHashMap.newKeySet();
    private final String supplyType;
    private final int amount;

    public PacketBuySupply(String supplyType, int amount) {
        this.supplyType = supplyType;
        this.amount = amount;
    }

    public PacketBuySupply(FriendlyByteBuf buf) {
        this.supplyType = buf.readUtf(32);
        this.amount = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.supplyType, 32);
        buf.writeVarInt(this.amount);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (this.amount <= 0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Cantitate invalida!", true), player);
                return;
            }
            UUID uuid = player.getUUID();
            MinecraftServer server = player.server;
            if (!ACTIVE_PURCHASES.add(uuid)) {
                return;
            }
            ((CompletableFuture)JobDatabase.getPizzaChefProgress(uuid).thenCompose(progress -> {
                int currentStock = 0;
                if (this.supplyType.equalsIgnoreCase("DOUGH")) {
                    currentStock = progress.stockDough;
                } else if (this.supplyType.equalsIgnoreCase("SAUCE")) {
                    currentStock = progress.stockSauce;
                } else if (this.supplyType.equalsIgnoreCase("CHEESE")) {
                    currentStock = progress.stockCheese;
                } else if (this.supplyType.equalsIgnoreCase("TOPPINGS")) {
                    currentStock = progress.stockToppings;
                }
                if (currentStock >= 30) {
                    return CompletableFuture.completedFuture(-1);
                }
                int buyAmount = this.amount;
                if (currentStock + buyAmount > 30) {
                    buyAmount = 30 - currentStock;
                }
                int finalBuyAmount = buyAmount;
                int newDough = progress.stockDough;
                int newSauce = progress.stockSauce;
                int newCheese = progress.stockCheese;
                int newToppings = progress.stockToppings;
                if (this.supplyType.equalsIgnoreCase("DOUGH")) {
                    newDough += finalBuyAmount;
                } else if (this.supplyType.equalsIgnoreCase("SAUCE")) {
                    newSauce += finalBuyAmount;
                } else if (this.supplyType.equalsIgnoreCase("CHEESE")) {
                    newCheese += finalBuyAmount;
                } else if (this.supplyType.equalsIgnoreCase("TOPPINGS")) {
                    newToppings += finalBuyAmount;
                }
                return JobDatabase.updatePizzaChefStock(uuid, newDough, newSauce, newCheese, newToppings).thenApply(v -> finalBuyAmount);
            })).whenComplete((result, throwable) -> {
                ACTIVE_PURCHASES.remove(uuid);
                server.execute(() -> {
                    int code;
                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                    if (targetPlayer == null) {
                        return;
                    }
                    if (throwable != null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la preluarea ingredientelor. Incearca din nou.", true), targetPlayer);
                        EJobs.LOGGER.error("Take supply failed for " + String.valueOf(uuid), throwable);
                        return;
                    }
                    code = result == null ? 0 : (Integer)result;
                    if (code > 0) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai luat " + code + "x " + this.supplyType + " (Gratis)!", false), targetPlayer);
                        PizzaChefRouteManager.syncPizzaChefData(targetPlayer);
                    } else if (code == -1) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Stocul de " + this.supplyType + " este deja plin (max 30)!", true), targetPlayer);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Actiunea a esuat. Incearca din nou.", true), targetPlayer);
                    }
                });
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
