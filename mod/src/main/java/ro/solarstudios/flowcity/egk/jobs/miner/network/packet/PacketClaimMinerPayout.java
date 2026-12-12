package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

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
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;

public class PacketClaimMinerPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();

    public PacketClaimMinerPayout() {
    }

    public PacketClaimMinerPayout(FriendlyByteBuf buf) {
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
            ((CompletableFuture)JobDatabase.getMinerProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                int currentXp;
                int xpRequired;
                double unpaidMoney = progress.unpaidMoney;
                int unpaidXp = progress.unpaidXp;
                int unpaidOres = progress.unpaidOres;
                if (unpaidMoney <= 0.0 && unpaidXp <= 0) {
                    processingPayouts.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai bani sau XP de colectat!", true), player);
                    return;
                }
                int currentLevel = progress.level;
                for (currentXp = progress.xp + unpaidXp; currentLevel < 10 && currentXp >= (xpRequired = EconomyConfig.getMinerLevelConfig((int)currentLevel).xpRequired); currentXp -= xpRequired) {
                    player.sendSystemMessage((Component)Component.literal((String)("Felicitari! Ai avansat la nivelul " + ++currentLevel + " ca Miner!")));
                }
                int finalLevel = currentLevel;
                int finalXp = currentXp;
                ((CompletableFuture)((CompletableFuture)JobDatabase.saveMinerProgressAfterClaim(uuid, finalLevel, finalXp, unpaidMoney, unpaidXp, unpaidOres).thenCompose(v -> EconomyManager.depositBank(uuid, unpaidMoney))).thenAccept(success -> player.server.execute(() -> {
                    if (((Boolean)success).booleanValue()) {
                        processingPayouts.remove(uuid);
                        EconomyManager.logTransaction(uuid, "eJobs Miner Payout", unpaidMoney, "DEPOSIT", "eJobs");
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai incasat " + EconomyConfig.formatMoney(unpaidMoney) + " Lei si " + unpaidXp + " XP!", false), player);
                        MinerRouteManager.syncMinerData(player);
                    } else {
                        ((CompletableFuture)JobDatabase.rollbackMinerPayout(uuid, unpaidMoney, unpaidXp, unpaidOres).thenRun(() -> player.server.execute(() -> {
                            processingPayouts.remove(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la transferul banilor! Soldul a fost returnat.", true), player);
                            MinerRouteManager.syncMinerData(player);
                        }))).exceptionally(rollbackEx -> {
                            player.server.execute(() -> {
                                processingPayouts.remove(uuid);
                                EJobs.LOGGER.error("CRITICAL: Rollback failed for miner payout " + String.valueOf(uuid), rollbackEx);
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
                EJobs.LOGGER.error("Failed to load miner progress for payout claim: " + String.valueOf(uuid), ex);
                return null;
            });
        });
        ctx.setPacketHandled(true);
    }
}
