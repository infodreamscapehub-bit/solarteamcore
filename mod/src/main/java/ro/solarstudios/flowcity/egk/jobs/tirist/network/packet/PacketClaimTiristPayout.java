package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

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
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;

public class PacketClaimTiristPayout {
    private static final Set<UUID> processingPayouts = ConcurrentHashMap.newKeySet();
    private final boolean payToBank;

    public PacketClaimTiristPayout(boolean payToBank) {
        this.payToBank = payToBank;
    }

    public PacketClaimTiristPayout(FriendlyByteBuf buf) {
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
            ((CompletableFuture)JobDatabase.getTiristProgress(playerUuid).thenAccept(progress -> player.server.execute(() -> {
                try {
                    double rawPayout = progress.unpaidMoney;
                    double payoutAmount = Math.floor(rawPayout);
                    int xpGained = progress.unpaidXp;
                    if (payoutAmount <= 0.0 && xpGained <= 0) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio activitate de Tirist neplatita!", true), player);
                        processingPayouts.remove(playerUuid);
                        return;
                    }
                    if (true /* FlowCity: plata doar in banca */ || this.payToBank) {
                        int newXp;
                        int xpRequired;
                        int newLvl = progress.level;
                        for (newXp = progress.xp + xpGained; newLvl < 10 && (xpRequired = EconomyConfig.getTiristXpRequiredForLevel(newLvl)) > 0 && newXp >= xpRequired; newXp -= xpRequired) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("FELICITARI! Ai avansat la nivelul de Tirist " + ++newLvl + "!", false), player);
                        }
                        if (newLvl >= 10) {
                            newLvl = 10;
                            newXp = 0;
                        }
                        int finalLvl = newLvl;
                        int finalXp = newXp;
                        ((CompletableFuture)JobDatabase.saveTiristProgressAfterClaim(playerUuid, finalLvl, finalXp, payoutAmount, xpGained, progress.unpaidDelivered).thenRun(() -> ((CompletableFuture)EconomyManager.depositBank(playerUuid, payoutAmount).thenAccept(success -> player.server.execute(() -> {
                            if (success.booleanValue()) {
                                ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Ai primit %.2f Lei in contul bancar si %d XP!", payoutAmount, xpGained), false), player);
                                TiristRouteManager.syncTiristData(player);
                                processingPayouts.remove(playerUuid);
                            } else {
                                JobDatabase.rollbackTiristPayout(playerUuid, payoutAmount, xpGained, progress.unpaidDelivered).thenRun(() -> player.server.execute(() -> {
                                    ModNetwork.sendToPlayer(new PacketShowNotification("Plata in contul bancar a esuat! Payout-ul a fost anulat si returnat.", true), player);
                                    TiristRouteManager.syncTiristData(player);
                                    processingPayouts.remove(playerUuid);
                                }));
                            }
                        }))).exceptionally(ex -> {
                            player.server.execute(() -> JobDatabase.rollbackTiristPayout(playerUuid, payoutAmount, xpGained, progress.unpaidDelivered).thenRun(() -> player.server.execute(() -> {
                                ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la tranzactia bancara! Payout-ul a fost anulat si returnat.", true), player);
                                TiristRouteManager.syncTiristData(player);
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
                        int xpRequired;
                        Map<Item, Integer> breakdown = MoneyHelper.breakdownAmount(payoutAmount);
                        if (!MoneyHelper.canPlayerFitMoney((Player)player, breakdown)) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai destul spatiu in inventar pentru plata cash!", true), player);
                            processingPayouts.remove(playerUuid);
                            return;
                        }
                        int newLvl = progress.level;
                        for (newXp = progress.xp + xpGained; newLvl < 10 && (xpRequired = EconomyConfig.getTiristXpRequiredForLevel(newLvl)) > 0 && newXp >= xpRequired; newXp -= xpRequired) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("FELICITARI! Ai avansat la nivelul de Tirist " + ++newLvl + "!", false), player);
                        }
                        if (newLvl >= 10) {
                            newLvl = 10;
                            newXp = 0;
                        }
                        int finalLvl = newLvl;
                        int finalXp = newXp;
                        ((CompletableFuture)JobDatabase.saveTiristProgressAfterClaim(playerUuid, finalLvl, finalXp, payoutAmount, xpGained, progress.unpaidDelivered).thenRun(() -> player.server.execute(() -> {
                            try {
                                for (Map.Entry entry : breakdown.entrySet()) {
                                    player.getInventory().add(new ItemStack((ItemLike)entry.getKey(), ((Integer)entry.getValue()).intValue()));
                                }
                                ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Ai primit %.2f Lei cash si %d XP!", payoutAmount, xpGained), false), player);
                                TiristRouteManager.syncTiristData(player);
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
