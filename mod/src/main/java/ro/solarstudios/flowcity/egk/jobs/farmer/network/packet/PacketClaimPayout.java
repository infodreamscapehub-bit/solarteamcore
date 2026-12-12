package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.fvehicle.compat.MoneyHelper;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncFarmerStats;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class PacketClaimPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();
    private final boolean payToBank;

    public PacketClaimPayout(boolean payToBank) {
        this.payToBank = payToBank;
    }

    public PacketClaimPayout(FriendlyByteBuf buf) {
        this.payToBank = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.payToBank);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            UUID playerUuid = player.getUUID();
            if (!processingPayouts.add(playerUuid)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("O plata este deja in procesare!", true), player);
                return;
            }
            ((CompletableFuture)((CompletableFuture)FarmerStatSyncManager.syncPlayerToDatabase(playerUuid).thenCompose(v -> JobDatabase.getProgress(playerUuid))).thenAccept(progress -> player.server.execute(() -> {
                try {
                    double rawPayout = progress.unpaidMoney;
                    double payoutAmount = Math.floor(rawPayout);
                    int xpGained = progress.unpaidXp;
                    if (payoutAmount <= 0.0 && xpGained <= 0) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio activitate neplatita inregistrata!", true), player);
                        processingPayouts.remove(playerUuid);
                        return;
                    }
                    if (true /* FlowCity: plata doar in banca */ || this.payToBank) {
                        int newXp;
                        int newLvl = progress.level;
                        int xpRequired = EconomyConfig.getFarmerXpRequiredForLevel(newLvl);
                        for (newXp = progress.xp + xpGained; xpRequired > 0 && newXp >= xpRequired && newLvl < 10; newXp -= xpRequired) {
                            xpRequired = EconomyConfig.getFarmerXpRequiredForLevel(++newLvl);
                            ModNetwork.sendToPlayer(new PacketShowNotification("FELICITARI! Ai avansat la nivelul " + newLvl + "!", false), player);
                        }
                        if (newLvl >= 10) {
                            newLvl = 10;
                            newXp = 0;
                        }
                        int finalLvl = newLvl;
                        int finalXp = newXp;
                        ((CompletableFuture)JobDatabase.saveProgress(playerUuid, finalLvl, finalXp, 0, 0, 0, 0.0, 0).thenAccept(v -> ((CompletableFuture)EconomyManager.depositBank(playerUuid, payoutAmount).thenAccept(success -> player.server.execute(() -> {
                            int boost = JobBoostHelper.getBoostPercent(player, "farmer");
                            if (success.booleanValue()) {
                                ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Ai primit %s Lei in contul bancar si %d XP!", EconomyConfig.formatMoney(payoutAmount), xpGained), false), player);
                                ModNetwork.sendToPlayer(new PacketSyncFarmerStats(finalLvl, finalXp, 0, 0, 0, 0.0, 0, boost), player);
                                BattlepassManager.onJobAction(player, "farmer", "COMPLETE_ROUTE", "wheat", 0, 1);
                                BattlepassManager.onJobAction(player, "farmer", "COMPLETE_ROUTE", "route", 0, 1);
                                BattlepassManager.onJobAction(player, "custom", "COMPLETE_ROUTE", "farmer", 0, 1);
                                processingPayouts.remove(playerUuid);
                            } else {
                                JobDatabase.rollbackFarmerPayout(playerUuid, payoutAmount, xpGained, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested).thenRun(() -> player.server.execute(() -> {
                                    ModNetwork.sendToPlayer(new PacketShowNotification("Plata in contul bancar a esuat! Payout-ul a fost anulat si returnat.", true), player);
                                    ModNetwork.sendToPlayer(new PacketSyncFarmerStats(progress.level, progress.xp, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested, progress.unpaidMoney, progress.unpaidXp, boost), player);
                                    processingPayouts.remove(playerUuid);
                                }));
                            }
                        }))).exceptionally(ex -> {
                            player.server.execute(() -> JobDatabase.rollbackFarmerPayout(playerUuid, payoutAmount, xpGained, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested).thenRun(() -> player.server.execute(() -> {
                                int boost = JobBoostHelper.getBoostPercent(player, "farmer");
                                ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la tranzactia bancara! Payout-ul a fost anulat si returnat.", true), player);
                                ModNetwork.sendToPlayer(new PacketSyncFarmerStats(progress.level, progress.xp, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested, progress.unpaidMoney, progress.unpaidXp, boost), player);
                                processingPayouts.remove(playerUuid);
                            })));
                            return null;
                        }))).exceptionally(ex -> {
                            player.server.execute(() -> {
                                ModNetwork.sendToPlayer(new PacketShowNotification("Salvarea progresului a esuat in baza de date!", true), player);
                                processingPayouts.remove(playerUuid);
                            });
                            return null;
                        });
                    } else {
                        int newXp;
                        Map<Item, Integer> breakdown = MoneyHelper.breakdownAmount(payoutAmount);
                        if (!MoneyHelper.canPlayerFitMoney((Player)player, breakdown)) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai destul spatiu in inventar pentru plata cash!", true), player);
                            processingPayouts.remove(playerUuid);
                            return;
                        }
                        int newLvl = progress.level;
                        int xpRequired = EconomyConfig.getFarmerXpRequiredForLevel(newLvl);
                        for (newXp = progress.xp + xpGained; xpRequired > 0 && newXp >= xpRequired && newLvl < 10; newXp -= xpRequired) {
                            xpRequired = EconomyConfig.getFarmerXpRequiredForLevel(++newLvl);
                            ModNetwork.sendToPlayer(new PacketShowNotification("FELICITARI! Ai avansat la nivelul " + newLvl + "!", false), player);
                        }
                        if (newLvl >= 10) {
                            newLvl = 10;
                            newXp = 0;
                        }
                        int finalLvl = newLvl;
                        int finalXp = newXp;
                        ((CompletableFuture)JobDatabase.saveProgress(playerUuid, finalLvl, finalXp, 0, 0, 0, 0.0, 0).thenAccept(v -> player.server.execute(() -> {
                            try {
                                for (Map.Entry entry : breakdown.entrySet()) {
                                    player.getInventory().add(new ItemStack((ItemLike)entry.getKey(), ((Integer)entry.getValue()).intValue()));
                                }
                                int boost = JobBoostHelper.getBoostPercent(player, "farmer");
                                ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Ai primit %s Lei cash si %d XP!", EconomyConfig.formatMoney(payoutAmount), xpGained), false), player);
                                ModNetwork.sendToPlayer(new PacketSyncFarmerStats(finalLvl, finalXp, 0, 0, 0, 0.0, 0, boost), player);
                                BattlepassManager.onJobAction(player, "farmer", "COMPLETE_ROUTE", "wheat", 0, 1);
                                BattlepassManager.onJobAction(player, "farmer", "COMPLETE_ROUTE", "route", 0, 1);
                                BattlepassManager.onJobAction(player, "custom", "COMPLETE_ROUTE", "farmer", 0, 1);
                            }
                            finally {
                                processingPayouts.remove(playerUuid);
                            }
                        }))).exceptionally(ex -> {
                            player.server.execute(() -> {
                                ModNetwork.sendToPlayer(new PacketShowNotification("Salvarea progresului a esuat in baza de date!", true), player);
                                processingPayouts.remove(playerUuid);
                            });
                            return null;
                        });
                    }
                }
                catch (Exception e) {
                    processingPayouts.remove(playerUuid);
                }
            }))).exceptionally(ex -> {
                player.server.execute(() -> {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la citirea progresului din baza de date!", true), player);
                    processingPayouts.remove(playerUuid);
                });
                return null;
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
