package ro.solarstudios.flowcity.egk.utility.ecoinshop;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRateLimiter;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopVehicleService;
import ro.solarstudios.flowcity.egk.utility.id.IdStorage;

public final class ECoinShopService {
    private ECoinShopService() {
    }

    public static void purchase(ServerPlayer player, UUID requestId, long productId, long revision, Consumer<ECoinShopModels.PurchaseResult> resultConsumer) {
        if (!ECoinShopRateLimiter.allow(player.getUUID(), ECoinShopRateLimiter.Action.PURCHASE)) {
            resultConsumer.accept(new ECoinShopModels.PurchaseResult(requestId, false, "RATE_LIMIT", "Incearca din nou peste o secunda", 0L, 0L, productId, revision));
            return;
        }
        ECoinShopRepository.purchase(player.getUUID(), requestId, productId, revision).whenComplete((result, error) -> player.server.execute(() -> {
            ServerPlayer activePlayer = player.server.getPlayerList().getPlayer(player.getUUID());
            if (activePlayer == null) {
                return;
            }
            if (error != null) {
                EUtility.LOGGER.error("E-Coin purchase failed", error);
                resultConsumer.accept(new ECoinShopModels.PurchaseResult(requestId, false, "ERROR", "Eroare interna", 0L, 0L, productId, revision));
                return;
            }
            if (!result.success()) {
                resultConsumer.accept((ECoinShopModels.PurchaseResult)result);
                return;
            }
            if ("REPLAY_DELIVERED".equals(result.code())) {
                resultConsumer.accept((ECoinShopModels.PurchaseResult)result);
                return;
            }
            ECoinShopVehicleService.deliver(activePlayer, result.purchaseId(), productId, delivered -> {
                if (delivered.booleanValue()) {
                    ECoinShopRepository.markVehicleDelivered(result.purchaseId()).exceptionally(ex -> {
                        EUtility.LOGGER.error("Failed to mark vehicle delivered for purchase " + result.purchaseId(), ex);
                        return null;
                    });
                    resultConsumer.accept((ECoinShopModels.PurchaseResult)result);
                } else {
                    ECoinShopRepository.compensateVehicleFailure(result.purchaseId(), activePlayer.getUUID(), "Garage full or persistence failure").whenComplete((refunded, refundError) -> activePlayer.server.execute(() -> {
                        ServerPlayer ap = activePlayer.server.getPlayerList().getPlayer(activePlayer.getUUID());
                        if (ap == null) {
                            return;
                        }
                        if (refundError != null) {
                            EUtility.LOGGER.error("Failed to refund vehicle failure for purchase " + result.purchaseId(), refundError);
                        }
                        resultConsumer.accept(new ECoinShopModels.PurchaseResult(requestId, false, "VEHICLE_DELIVERY", "Livrarea vehiculului a esuat; soldul si stocul au fost restaurate", result.purchaseId(), result.balance(), productId, result.revision()));
                    }));
                }
            });
        }));
    }

    public static void claim(ServerPlayer player, long purchaseId, Consumer<String> done) {
        if (!ECoinShopRateLimiter.allow(player.getUUID(), ECoinShopRateLimiter.Action.CLAIM)) {
            done.accept("Asteapta putin inainte de o noua activare.");
            return;
        }
        ECoinShopRepository.purchaseForClaim(player.getUUID(), purchaseId).whenComplete((optional, error) -> player.server.execute(() -> {
            ServerPlayer activePlayer = player.server.getPlayerList().getPlayer(player.getUUID());
            if (activePlayer == null) {
                return;
            }
            if (error != null || optional == null || optional.isEmpty()) {
                done.accept("Achizitie inexistenta.");
                return;
            }
            ECoinShopModels.PurchaseSummary purchase = (ECoinShopModels.PurchaseSummary)optional.get();
            List<ECoinShopModels.ItemReward> pending = purchase.items().stream().filter(r -> r.state() == ECoinShopModels.RewardState.PENDING).toList();
            if (!ECoinShopService.canFit(activePlayer, pending)) {
                done.accept("Inventarul nu are spatiu pentru toate itemele.");
                return;
            }
            ECoinShopService.beginAndGrantItems(activePlayer, purchase, pending, done);
        }));
    }

    private static void beginAndGrantItems(ServerPlayer player, ECoinShopModels.PurchaseSummary purchase, List<ECoinShopModels.ItemReward> items, Consumer<String> done) {
        List<Long> ids = items.stream().map(ECoinShopModels.ItemReward::id).toList();
        CompletableFuture<Boolean> begin = ids.isEmpty() ? CompletableFuture.completedFuture(true) : ECoinShopRepository.beginRewards(purchase.id(), ids);
        begin.whenComplete((started, error) -> player.server.execute(() -> {
            ServerPlayer activePlayer = player.server.getPlayerList().getPlayer(player.getUUID());
            if (activePlayer == null) {
                return;
            }
            if (error != null || !Boolean.TRUE.equals(started)) {
                done.accept("Starea recompenselor s-a schimbat; reincarca magazinul.");
                return;
            }
            try {
                for (ECoinShopModels.ItemReward reward : items) {
                    for (ItemStack stack : ECoinShopService.split(reward.stack(), reward.quantity())) {
                        if (activePlayer.getInventory().add(stack)) continue;
                        activePlayer.drop(stack, false);
                    }
                }
            }
            catch (Exception ex) {
                EUtility.LOGGER.error("Item claim entered review state for purchase {}", purchase.id(), ex);
                done.accept("Livrarea necesita verificare administrativa.");
                return;
            }
            CompletableFuture[] marks = (CompletableFuture[])items.stream().map(r -> ECoinShopRepository.updateReward(r.id(), ECoinShopModels.RewardState.EXECUTING, ECoinShopModels.RewardState.DONE, "Delivered")).toArray(CompletableFuture[]::new);
            CompletableFuture.allOf(marks).whenComplete((ignored, markError) -> activePlayer.server.execute(() -> {
                ServerPlayer ap = activePlayer.server.getPlayerList().getPlayer(activePlayer.getUUID());
                if (ap == null) {
                    return;
                }
                if (markError != null) {
                    EUtility.LOGGER.error("Failed to update item reward states for purchase " + purchase.id(), markError);
                }
                ECoinShopService.runCommands(ap, purchase, 0, done);
            }));
        }));
    }

    private static void runCommands(ServerPlayer player, ECoinShopModels.PurchaseSummary purchase, int index, Consumer<String> done) {
        List<ECoinShopModels.CommandReward> commands = purchase.commands();
        while (index < commands.size() && commands.get(index).state() != ECoinShopModels.RewardState.PENDING) {
            ++index;
        }
        if (index >= commands.size()) {
            ECoinShopRepository.refreshPurchaseState(purchase.id()).whenComplete((v, e) -> player.server.execute(() -> {
                ServerPlayer activePlayer = player.server.getPlayerList().getPlayer(player.getUUID());
                if (activePlayer == null) {
                    return;
                }
                if (e != null) {
                    EUtility.LOGGER.error("Failed to refresh purchase state for " + purchase.id(), e);
                }
                done.accept(e == null ? "Recompense activate." : "Recompense livrate; actualizarea starii a esuat.");
            }));
            return;
        }
        ECoinShopModels.CommandReward reward = commands.get(index);
        int next = index + 1;
        ECoinShopRepository.beginRewards(purchase.id(), List.of(Long.valueOf(reward.id()))).whenComplete((started, error) -> player.server.execute(() -> {
            Object result;
            boolean ok;
            ServerPlayer activePlayer = player.server.getPlayerList().getPlayer(player.getUUID());
            if (activePlayer == null) {
                return;
            }
            if (error != null || !Boolean.TRUE.equals(started)) {
                done.accept("Comanda necesita verificare administrativa.");
                return;
            }
            String expanded = ECoinShopService.expand(reward.command(), activePlayer, 1);
            try {
                CommandSourceStack source = activePlayer.server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
                int code = activePlayer.server.getCommands().performPrefixedCommand(source, expanded);
                ok = code > 0;
                result = "exit=" + code;
            }
            catch (Exception ex) {
                ok = false;
                result = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            }
            ECoinShopModels.RewardState state = ok ? ECoinShopModels.RewardState.DONE : ECoinShopModels.RewardState.FAILED;
            ECoinShopRepository.updateReward(reward.id(), ECoinShopModels.RewardState.EXECUTING, state, (String)result).whenComplete((v, e) -> activePlayer.server.execute(() -> {
                ServerPlayer ap = activePlayer.server.getPlayerList().getPlayer(activePlayer.getUUID());
                if (ap == null) {
                    return;
                }
                if (e != null) {
                    EUtility.LOGGER.error("Failed to update command reward state for " + reward.id(), e);
                }
                ECoinShopService.runCommands(ap, purchase, next, done);
            }));
        }));
    }

    public static String expand(String command, ServerPlayer player, int quantity) {
        Integer id = IdStorage.getId(player.getUUID());
        return command.replace("{player}", player.getGameProfile().getName()).replace("{uuid}", player.getUUID().toString()).replace("{id}", id == null ? "-1" : id.toString()).replace("{quantity}", Integer.toString(quantity));
    }

    private static boolean canFit(ServerPlayer player, List<ECoinShopModels.ItemReward> rewards) {
        ArrayList<ItemStack> simulated = new ArrayList<ItemStack>();
        for (ItemStack current : player.getInventory().items) {
            simulated.add(current.copy());
        }
        for (ECoinShopModels.ItemReward reward : rewards) {
            for (ItemStack incoming : ECoinShopService.split(reward.stack(), reward.quantity())) {
                int move;
                int left = incoming.getCount();
                for (ItemStack slot : simulated) {
                    if (left <= 0) break;
                    if (slot.isEmpty() || !ItemStack.isSameItemSameTags((ItemStack)slot, (ItemStack)incoming)) continue;
                    move = Math.min(left, slot.getMaxStackSize() - slot.getCount());
                    slot.grow(move);
                    left -= move;
                }
                for (int i = 0; i < simulated.size() && left > 0; ++i) {
                    if (!((ItemStack)simulated.get(i)).isEmpty()) continue;
                    ItemStack placed = incoming.copy();
                    move = Math.min(left, placed.getMaxStackSize());
                    placed.setCount(move);
                    simulated.set(i, placed);
                    left -= move;
                }
                if (left <= 0) continue;
                return false;
            }
        }
        return true;
    }

    private static List<ItemStack> split(ItemStack template, int quantity) {
        int count;
        ArrayList<ItemStack> out = new ArrayList<ItemStack>();
        for (int left = quantity; left > 0; left -= count) {
            ItemStack part = template.copy();
            count = Math.min(left, part.getMaxStackSize());
            part.setCount(count);
            out.add(part);
        }
        return out;
    }
}
