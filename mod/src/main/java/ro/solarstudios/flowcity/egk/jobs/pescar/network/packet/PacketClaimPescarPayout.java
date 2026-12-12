package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;

public class PacketClaimPescarPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();

    public PacketClaimPescarPayout() {
    }

    public PacketClaimPescarPayout(FriendlyByteBuf buf) {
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
            int fishCount = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().getBoolean("IsPescarFish")) continue;
                fishCount += stack.getCount();
            }
            if (fishCount == 0) {
                processingPayouts.remove(uuid);
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai pesti de pescar in inventar!", true), player);
                return;
            }
            int finalFishCount = fishCount;
            int xpEarned = finalFishCount * EconomyConfig.getPescarXpPerFish();
            ((CompletableFuture)JobDatabase.getPescarProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                int currentXp;
                double basePrice = EconomyConfig.getPescarMoneyPerFish();
                double levelBonus = EconomyConfig.getPescarMoneyBonusForLevel(progress.level);
                double baseMoneyEarned = (double)finalFishCount * (basePrice + levelBonus);
                double moneyEarned = JobBoostHelper.applyBoost(player, "pescar", baseMoneyEarned);
                int currentLevel = progress.level;
                int xpRequired = EconomyConfig.getPescarXpRequiredForLevel(currentLevel);
                for (currentXp = progress.xp + xpEarned; currentLevel < 10 && currentXp >= xpRequired; currentXp -= xpRequired) {
                    xpRequired = EconomyConfig.getPescarXpRequiredForLevel(++currentLevel);
                    player.sendSystemMessage((Component)Component.literal((String)("Felicitari! Ai avansat la nivelul " + currentLevel + " ca Pescar!")));
                }
                if (currentLevel >= 10) {
                    currentLevel = 10;
                    currentXp = 0;
                }
                int finalLevel = currentLevel;
                int finalXp = currentXp;
                ((CompletableFuture)((CompletableFuture)JobDatabase.savePescarProgressAfterClaim(uuid, finalLevel, finalXp, moneyEarned, xpEarned, finalFishCount).thenCompose(v -> EconomyManager.depositBank(uuid, moneyEarned))).thenAccept(success -> player.server.execute(() -> {
                    if (((Boolean)success).booleanValue()) {
                        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                            ItemStack stack = player.getInventory().getItem(i);
                            if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().getBoolean("IsPescarFish")) continue;
                            player.getInventory().setItem(i, ItemStack.EMPTY);
                        }
                        processingPayouts.remove(uuid);
                        EconomyManager.logTransaction(uuid, "eJobs Pescar Payout", moneyEarned, "DEPOSIT", "eJobs");
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai predat " + finalFishCount + " pesti pentru " + EconomyConfig.formatMoney(moneyEarned) + " Lei si " + xpEarned + " XP!", false), player);
                        PescarRouteManager.syncPescarData(player);
                    } else {
                        ((CompletableFuture)JobDatabase.rollbackPescarPayout(uuid, moneyEarned, xpEarned, finalFishCount).thenRun(() -> player.server.execute(() -> {
                            processingPayouts.remove(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la transferul banilor! Soldul a fost returnat.", true), player);
                            PescarRouteManager.syncPescarData(player);
                        }))).exceptionally(rollbackEx -> {
                            player.server.execute(() -> {
                                processingPayouts.remove(uuid);
                                EJobs.LOGGER.error("CRITICAL: Rollback failed for pescar payout " + String.valueOf(uuid), rollbackEx);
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
                EJobs.LOGGER.error("Failed to load pescar progress for payout claim: " + String.valueOf(uuid), ex);
                return null;
            });
        });
        ctx.setPacketHandled(true);
    }
}
