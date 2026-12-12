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
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;

public class PacketBuyUpgrade {
    private static final Set<UUID> ACTIVE_PURCHASES = ConcurrentHashMap.newKeySet();
    private final String upgradeType;

    public PacketBuyUpgrade(String upgradeType) {
        this.upgradeType = upgradeType;
    }

    public PacketBuyUpgrade(FriendlyByteBuf buf) {
        this.upgradeType = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.upgradeType, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            MinecraftServer server = player.server;
            if (!ACTIVE_PURCHASES.add(uuid)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("O tranzactie este deja in curs...", true), player);
                return;
            }
            double cost = 0.0;
            String upgradeDisplayName = "";
            if (this.upgradeType.equalsIgnoreCase("ENGINE")) {
                cost = 500.0;
                upgradeDisplayName = "Motor Vespa (Viteza)";
            } else if (this.upgradeType.equalsIgnoreCase("THERMAL")) {
                cost = 300.0;
                upgradeDisplayName = "Cutie Termica (Mentinere Caldura)";
            } else if (this.upgradeType.equalsIgnoreCase("NEON")) {
                cost = 200.0;
                upgradeDisplayName = "Vopsea Neon (Cosmetic)";
            } else {
                ACTIVE_PURCHASES.remove(uuid);
                return;
            }
            double finalCost = cost;
            String finalDisplayName = upgradeDisplayName;
            ((CompletableFuture)JobDatabase.getPizzaChefProgress(uuid).thenCompose(progress -> {
                int currentUpgradeVal = 0;
                if (this.upgradeType.equalsIgnoreCase("ENGINE")) {
                    currentUpgradeVal = progress.upgradeEngine;
                } else if (this.upgradeType.equalsIgnoreCase("THERMAL")) {
                    currentUpgradeVal = progress.upgradeThermal;
                } else if (this.upgradeType.equalsIgnoreCase("NEON")) {
                    currentUpgradeVal = progress.upgradeNeon;
                }
                if (currentUpgradeVal >= 1) {
                    return CompletableFuture.completedFuture(false);
                }
                return EconomyManager.getBankBalance(uuid).thenCompose(balance -> {
                    if (balance < finalCost) {
                        return CompletableFuture.completedFuture(false);
                    }
                    return EconomyManager.withdrawBank(uuid, finalCost).thenCompose(success -> {
                        if (!success.booleanValue()) {
                            return CompletableFuture.completedFuture(false);
                        }
                        return JobDatabase.buyPizzaChefUpgrade(uuid, this.upgradeType, 1).thenApply(v -> true);
                    });
                });
            })).whenComplete((success, throwable) -> {
                ACTIVE_PURCHASES.remove(uuid);
                server.execute(() -> {
                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                    if (targetPlayer == null) {
                        return;
                    }
                    if (throwable != null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare de tranzactie. Incearca din nou.", true), targetPlayer);
                        EJobs.LOGGER.error("Buy upgrade failed for " + String.valueOf(uuid), throwable);
                        return;
                    }
                    if (Boolean.TRUE.equals(success)) {
                        PizzaChefRouteManager.PizzaChefRoute activeRoute = PizzaChefRouteManager.getActiveRoute(uuid);
                        if (activeRoute != null) {
                            if (this.upgradeType.equalsIgnoreCase("ENGINE")) {
                                activeRoute.upgradeEngine = 1;
                            } else if (this.upgradeType.equalsIgnoreCase("THERMAL")) {
                                activeRoute.upgradeThermal = 1;
                            } else if (this.upgradeType.equalsIgnoreCase("NEON")) {
                                activeRoute.upgradeNeon = 1;
                            }
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai cumparat " + finalDisplayName + " pentru " + finalCost + " Lei!", false), targetPlayer);
                        PizzaChefRouteManager.syncPizzaChefData(targetPlayer);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Tranzactia a esuat (fonduri insuficiente sau upgrade deja detinut).", true), targetPlayer);
                    }
                });
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
