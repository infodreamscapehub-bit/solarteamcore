package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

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
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class PacketClaimElectricianPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();

    public PacketClaimElectricianPayout() {
    }

    public PacketClaimElectricianPayout(FriendlyByteBuf buf) {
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
            ((CompletableFuture)JobDatabase.getElectricianProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                double unpaidMoney = progress.unpaidMoney;
                int unpaidXp = progress.unpaidXp;
                int unpaidDelivered = progress.unpaidDelivered;
                if (unpaidMoney <= 0.0 && unpaidXp <= 0) {
                    processingPayouts.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai bani sau XP de colectat!", true), player);
                    return;
                }
                int currentLevel = progress.level;
                int currentXp = progress.xp + unpaidXp;
                int xpRequired = EconomyConfig.getElectricianLevelConfig((int)currentLevel).xpRequired;
                if (xpRequired <= 0) {
                    xpRequired = 100;
                }
                while (currentXp >= xpRequired && currentLevel < 10) {
                    currentXp -= xpRequired;
                    xpRequired = EconomyConfig.getElectricianLevelConfig((int)(++currentLevel)).xpRequired;
                    if (xpRequired <= 0) {
                        xpRequired = 100;
                    }
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7aFelicitari! Ai avansat la nivelul " + currentLevel + " ca Electrician!")));
                }
                int finalLevel = currentLevel;
                int finalXp = currentXp;
                ((CompletableFuture)((CompletableFuture)JobDatabase.saveElectricianProgressAfterClaim(uuid, finalLevel, finalXp, unpaidMoney, unpaidXp, unpaidDelivered).thenCompose(v -> EconomyManager.depositBank(uuid, unpaidMoney))).thenAccept(success -> player.server.execute(() -> {
                    if (success.booleanValue()) {
                        processingPayouts.remove(uuid);
                        EconomyManager.logTransaction(uuid, "eJobs Electrician Payout", unpaidMoney, "DEPOSIT", "eJobs");
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai incasat " + EconomyConfig.formatMoney(unpaidMoney) + " Lei si " + unpaidXp + " XP!", false), player);
                        BattlepassManager.onJobAction(player, "electrician", "COMPLETE_ROUTE", "ejobs:power_box", 0, 1);
                        BattlepassManager.onJobAction(player, "electrician", "COMPLETE_ROUTE", "route", 0, 1);
                        BattlepassManager.onJobAction(player, "custom", "COMPLETE_ROUTE", "ejobs:power_box", 0, 1);
                        ElectricianRouteManager.syncElectricianData(player);
                    } else {
                        ((CompletableFuture)JobDatabase.rollbackElectricianPayout(uuid, unpaidMoney, unpaidXp, unpaidDelivered).thenRun(() -> player.server.execute(() -> {
                            processingPayouts.remove(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la transferul banilor! Soldul a fost returnat.", true), player);
                            ElectricianRouteManager.syncElectricianData(player);
                        }))).exceptionally(rollbackEx -> {
                            player.server.execute(() -> {
                                processingPayouts.remove(uuid);
                                EJobs.LOGGER.error("CRITICAL: Rollback failed for electrician payout " + String.valueOf(uuid), rollbackEx);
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
                EJobs.LOGGER.error("Failed to load electrician progress for payout claim: " + String.valueOf(uuid), ex);
                return null;
            });
        });
        ctx.setPacketHandled(true);
    }
}
