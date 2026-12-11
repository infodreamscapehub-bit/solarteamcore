package ro.solarstudios.flowcity.egk.ecase.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.core.util.AdminLogger;
import ro.solarstudios.flowcity.egk.ecase.ECase;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;
import ro.solarstudios.flowcity.egk.ecase.core.database.CrateDatabase;

public class CrateManager {
    private static final Map<String, Crate> CRATES = new ConcurrentHashMap<String, Crate>();
    private static volatile List<SavedItem> SAVED_ITEMS = new CopyOnWriteArrayList<SavedItem>();
    private static final Random RANDOM = new Random();
    private static final Map<UUID, Long> COOLDOWNS = new ConcurrentHashMap<UUID, Long>();
    private static final Map<UUID, PendingRoll> PENDING_ROLLS = new ConcurrentHashMap<UUID, PendingRoll>();

    public static void init() {
        ((CompletableFuture)CrateDatabase.init().thenRun(() -> CrateManager.reloadFromDatabase())).exceptionally(ex -> {
            ECase.LOGGER.error("Failed to initialize database tables", ex);
            return null;
        });
    }

    public static void reloadFromDatabase() {
        CrateDatabase.loadCrates().thenAccept(loaded -> {
            CRATES.clear();
            Iterator iterator = loaded.iterator();
            while (true) {
                if (!iterator.hasNext()) {
                    ECase.LOGGER.info("Loaded " + CRATES.size() + " crates from database.");
                    return;
                }
                Crate crate = (Crate)iterator.next();
                CRATES.put(crate.getId(), crate);
            }
        });
        CrateManager.reloadSavedItems();
    }

    public static void reloadSavedItems() {
        CrateDatabase.loadSavedItems().thenAccept(loaded -> {
            SAVED_ITEMS = new CopyOnWriteArrayList<SavedItem>((Collection<SavedItem>)loaded);
            ECase.LOGGER.info("Loaded " + SAVED_ITEMS.size() + " saved items from database.");
        });
    }

    public static List<SavedItem> getSavedItems() {
        return SAVED_ITEMS;
    }

    public static CompletableFuture<SavedItem> addSavedItem(ItemStack itemStack) {
        return CrateDatabase.addSavedItem(itemStack).thenApply(saved -> {
            if (saved.getId() != -1) {
                SAVED_ITEMS.add((SavedItem)saved);
            }
            return saved;
        });
    }

    public static CompletableFuture<Void> deleteSavedItem(int id) {
        return CrateDatabase.deleteSavedItem(id).thenRun(() -> SAVED_ITEMS.removeIf(item -> item.getId() == id));
    }

    public static Collection<Crate> getCrates() {
        return CRATES.values();
    }

    public static List<Crate> getVisibleCratesFor(ServerPlayer player) {
        ArrayList<Crate> visible = new ArrayList<Crate>();
        Iterator<Crate> iterator = CRATES.values().iterator();
        while (iterator.hasNext()) {
            Crate c = iterator.next();
            if (!c.isEnabled() && !player.hasPermissions(2)) continue;
            visible.add(c);
        }
        return visible;
    }

    public static Crate getCrate(String id) {
        return CRATES.get(id);
    }

    public static void registerCrate(Crate crate) {
        CRATES.put(crate.getId(), crate);
        CrateDatabase.saveCrate(crate);
    }

    public static void updateRewardStock(int rewardId, int newStock) {
        CrateDatabase.updateRewardStock(rewardId, newStock);
    }

    public static void removeCrate(String id) {
        CRATES.remove(id);
        CrateDatabase.deleteCrate(id);
    }

    public static CrateReward rollReward(Crate crate) {
        CrateReward reward;
        ArrayList<CrateReward> available = new ArrayList<CrateReward>();
        for (CrateReward reward2 : crate.getRewards()) {
            if (reward2.getStock() == 0) continue;
            available.add(reward2);
        }
        if (available.isEmpty()) {
            return null;
        }
        double totalWeight = 0.0;
        for (CrateReward reward3 : available) {
            totalWeight += reward3.getWeight();
        }
        if (totalWeight <= 0.0) {
            return (CrateReward)available.get(RANDOM.nextInt(available.size()));
        }
        double r = RANDOM.nextDouble() * totalWeight;
        Iterator iterator = available.iterator();
        do {
            if (iterator.hasNext()) continue;
            return (CrateReward)available.get(available.size() - 1);
        } while (!((r -= (reward = (CrateReward)iterator.next()).getWeight()) <= 0.0));
        return reward;
    }

    public static boolean checkAndConsumeKey(Player player, Crate crate) {
        String keyReg = crate.getKeyItem();
        if (keyReg == null || keyReg.isEmpty() || keyReg.equalsIgnoreCase("NONE")) {
            return true;
        }
        ResourceLocation keyLoc = new ResourceLocation(keyReg);
        Item keyItem = (Item)ForgeRegistries.ITEMS.getValue(keyLoc);
        if (keyItem == null || keyItem == Items.AIR) {
            return false;
        }
        if (player.isCreative()) {
            return true;
        }
        int i = 0;
        while (i < player.getInventory().getContainerSize()) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() == keyItem && stack.hasTag() && crate.getId().equals(stack.getTag().getString("eCaseKey"))) {
                stack.shrink(1);
                player.containerMenu.broadcastChanges();
                return true;
            }
            ++i;
        }
        return false;
    }

    public static void giveReward(ServerPlayer player, CrateReward reward) {
        ItemStack copy = reward.getItemStack().copy();
        if (!player.getInventory().add(copy)) {
            player.drop(copy, false);
        }
        player.containerMenu.broadcastChanges();
    }

    public static boolean canOpenCrate(UUID playerUuid) {
        long last;
        if (PENDING_ROLLS.containsKey(playerUuid)) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - (last = COOLDOWNS.getOrDefault(playerUuid, 0L).longValue()) < 6500L) {
            return false;
        }
        COOLDOWNS.put(playerUuid, now);
        return true;
    }

    public static void clearCooldown(UUID playerUuid) {
        COOLDOWNS.remove(playerUuid);
    }

    public static void startPendingRoll(ServerPlayer player, String crateId, CrateReward reward) {
        UUID uuid = player.getUUID();
        CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {}, CompletableFuture.delayedExecutor(6000L, TimeUnit.MILLISECONDS));
        PendingRoll pendingRoll = new PendingRoll(crateId, reward, future);
        PENDING_ROLLS.put(uuid, pendingRoll);
        future.thenRun(() -> player.server.execute(() -> CrateManager.completeRoll(player, uuid, false)));
    }

    public static void forceCompletePendingRoll(ServerPlayer player) {
        CrateManager.completeRoll(player, player.getUUID(), true);
    }

    private static void completeRoll(ServerPlayer player, UUID uuid, boolean forceInstant) {
        ServerPlayer activePlayer;
        PendingRoll roll = PENDING_ROLLS.remove(uuid);
        if (roll == null || roll.isCompleted()) {
            return;
        }
        roll.setCompleted(true);
        if (forceInstant) {
            roll.getFuture().cancel(false);
            COOLDOWNS.remove(uuid);
        }
        if ((activePlayer = player.server.getPlayerList().getPlayer(uuid)) != null) {
            CrateManager.giveReward(activePlayer, roll.getReward());
            try {
                String itemId = ForgeRegistries.ITEMS.getKey(roll.getReward().getItemStack().getItem()).toString();
                AdminLogger.logCrateRoll(activePlayer.getUUID().toString(), "ROLL", roll.getCrateId(), itemId, roll.getReward().getRarity().toString(), "Castigat: " + roll.getReward().getItemStack().getHoverName().getString());
            }
            catch (Exception itemId) {
                // empty catch block
            }
            String cmd = roll.getReward().getWinCommand();
            if (cmd != null && !cmd.trim().isEmpty()) {
                String processedCmd = cmd.replace("%player%", activePlayer.getGameProfile().getName());
                activePlayer.server.getCommands().performPrefixedCommand(activePlayer.server.createCommandSourceStack().withSuppressedOutput(), processedCmd);
            }
        }
    }

    public static class PendingRoll {
        private final String crateId;
        private final CrateReward reward;
        private final CompletableFuture<Void> future;
        private boolean completed = false;

        public PendingRoll(String crateId, CrateReward reward, CompletableFuture<Void> future) {
            this.crateId = crateId;
            this.reward = reward;
            this.future = future;
        }

        public String getCrateId() {
            return this.crateId;
        }

        public CrateReward getReward() {
            return this.reward;
        }

        public CompletableFuture<Void> getFuture() {
            return this.future;
        }

        public boolean isCompleted() {
            return this.completed;
        }

        public void setCompleted(boolean completed) {
            this.completed = completed;
        }
    }
}
