package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class PacketClaimGunoierPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();

    public PacketClaimGunoierPayout() {
    }

    public PacketClaimGunoierPayout(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        if (!ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            if (!processingPayouts.add(uuid)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("O plata este deja in procesare!", true), player);
                return;
            }
            ((CompletableFuture)JobDatabase.getGunoierProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                int currentXp;
                int xpRequired;
                double unpaidMoney = progress.unpaidMoney;
                int unpaidXp = progress.unpaidXp;
                int unpaidDelivered = progress.unpaidDelivered;
                if (unpaidMoney <= 0.0 && unpaidXp <= 0) {
                    processingPayouts.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai bani sau XP de colectat!", true), player);
                    return;
                }
                int currentLevel = progress.level;
                for (currentXp = progress.xp + unpaidXp; currentLevel < 10 && (xpRequired = EconomyConfig.getGunoierXpRequiredForLevel(currentLevel)) > 0 && currentXp >= xpRequired; currentXp -= xpRequired) {
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7aFelicitari! Ai avansat la nivelul " + ++currentLevel + " ca Gunoier!")));
                }
                if (currentLevel >= 10) {
                    currentLevel = 10;
                    currentXp = 0;
                }
                int finalLevel = currentLevel;
                int finalXp = currentXp;
                ((CompletableFuture)((CompletableFuture)JobDatabase.saveGunoierProgressAfterClaim(uuid, finalLevel, finalXp, unpaidMoney, unpaidXp, unpaidDelivered, progress.unpaidNightDelivered).thenCompose(v -> EconomyManager.depositBank(uuid, unpaidMoney))).thenAccept(success -> player.server.execute(() -> {
                    if (success.booleanValue()) {
                        processingPayouts.remove(uuid);
                        EconomyManager.logTransaction(uuid, "eJobs Gunoier Payout", unpaidMoney, "DEPOSIT", "eJobs");
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai incasat " + EconomyConfig.formatMoney(unpaidMoney) + " Lei si " + unpaidXp + " XP!", false), player);
                        BattlepassManager.onJobAction(player, "gunoier", "COMPLETE_ROUTE", "ejobs:garbage_bag_full", 0, 1);
                        BattlepassManager.onJobAction(player, "gunoier", "COMPLETE_ROUTE", "route", 0, 1);
                        BattlepassManager.onJobAction(player, "custom", "COMPLETE_ROUTE", "gunoier", 0, 1);
                        GunoierRouteManager.syncGunoierData(player);
                    } else {
                        ((CompletableFuture)JobDatabase.rollbackGunoierPayout(uuid, progress.level, progress.xp, unpaidMoney, unpaidXp, unpaidDelivered, progress.unpaidNightDelivered).thenRun(() -> player.server.execute(() -> {
                            processingPayouts.remove(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la transferul banilor! Soldul a fost returnat.", true), player);
                            GunoierRouteManager.syncGunoierData(player);
                        }))).exceptionally(rollbackEx -> {
                            player.server.execute(() -> {
                                processingPayouts.remove(uuid);
                                EJobs.LOGGER.error("CRITICAL: Rollback failed for gunoier payout " + String.valueOf(uuid), rollbackEx);
                            });
                            return null;
                        });
                    }
                }))).exceptionally(ex -> {
                    player.server.execute(() -> ((CompletableFuture)JobDatabase.rollbackGunoierPayout(uuid, progress.level, progress.xp, unpaidMoney, unpaidXp, unpaidDelivered, progress.unpaidNightDelivered).thenRun(() -> player.server.execute(() -> {
                        processingPayouts.remove(uuid);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare de conexiune la banca! Soldul a fost returnat.", true), player);
                        GunoierRouteManager.syncGunoierData(player);
                    }))).exceptionally(rollbackEx2 -> {
                        player.server.execute(() -> {
                            processingPayouts.remove(uuid);
                            EJobs.LOGGER.error("CRITICAL: Exceptional rollback failed for gunoier payout " + String.valueOf(uuid), rollbackEx2);
                        });
                        return null;
                    }));
                    return null;
                });
            }))).exceptionally(ex -> {
                player.server.execute(() -> processingPayouts.remove(uuid));
                EJobs.LOGGER.error("Failed to load gunoier progress for payout claim: " + String.valueOf(uuid), ex);
                return null;
            });
        });
        ctx.setPacketHandled(true);
    }
}
