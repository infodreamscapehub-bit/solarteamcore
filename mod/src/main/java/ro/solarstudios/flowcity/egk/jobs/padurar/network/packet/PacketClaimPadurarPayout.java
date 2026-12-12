package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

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
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;

public class PacketClaimPadurarPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();

    public PacketClaimPadurarPayout() {
    }

    public PacketClaimPadurarPayout(FriendlyByteBuf buf) {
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
            ((CompletableFuture)JobDatabase.getPadurarProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                int currentXp;
                int xpRequired;
                double unpaidMoney = progress.unpaidMoney;
                int unpaidXp = progress.unpaidXp;
                int unpaidLogs = progress.unpaidLogs;
                if (unpaidMoney <= 0.0 && unpaidXp <= 0) {
                    processingPayouts.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai bani sau XP de colectat!", true), player);
                    return;
                }
                int currentLevel = progress.level;
                for (currentXp = progress.xp + unpaidXp; currentLevel < 10 && currentXp >= (xpRequired = EconomyConfig.getPadurarLevelConfig((int)currentLevel).xpRequired); currentXp -= xpRequired) {
                    player.sendSystemMessage((Component)Component.literal((String)("Felicitari! Ai avansat la nivelul " + ++currentLevel + " ca Padurar!")));
                }
                int finalLevel = currentLevel;
                int finalXp = currentXp;
                ((CompletableFuture)((CompletableFuture)JobDatabase.savePadurarProgressAfterClaim(uuid, finalLevel, finalXp, unpaidMoney, unpaidXp, unpaidLogs).thenCompose(v -> EconomyManager.depositBank(uuid, unpaidMoney))).thenAccept(success -> player.server.execute(() -> {
                    if (((Boolean)success).booleanValue()) {
                        processingPayouts.remove(uuid);
                        EconomyManager.logTransaction(uuid, "eJobs Padurar Payout", unpaidMoney, "DEPOSIT", "eJobs");
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai incasat " + EconomyConfig.formatMoney(unpaidMoney) + " Lei si " + unpaidXp + " XP!", false), player);
                        PadurarRouteManager.syncPadurarData(player);
                    } else {
                        ((CompletableFuture)JobDatabase.rollbackPadurarPayout(uuid, unpaidMoney, unpaidXp, unpaidLogs).thenRun(() -> player.server.execute(() -> {
                            processingPayouts.remove(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la transferul banilor! Soldul a fost returnat.", true), player);
                            PadurarRouteManager.syncPadurarData(player);
                        }))).exceptionally(rollbackEx -> {
                            player.server.execute(() -> {
                                processingPayouts.remove(uuid);
                                EJobs.LOGGER.error("CRITICAL: Rollback failed for padurar payout " + String.valueOf(uuid), rollbackEx);
                            });
                            return null;
                        });
                    }
                }))).exceptionally(ex -> {
                    player.server.execute(() -> {
                        processingPayouts.remove(uuid);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la procesarea platii!", true), player);
                    });
                    return null;
                });
            }))).exceptionally(ex -> {
                player.server.execute(() -> processingPayouts.remove(uuid));
                EJobs.LOGGER.error("Failed to load padurar progress for payout claim: " + String.valueOf(uuid), ex);
                return null;
            });
        });
        ctx.setPacketHandled(true);
    }
}
