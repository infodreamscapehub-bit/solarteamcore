package ro.solarstudios.flowcity.egk.utility.ecoinshop;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class ECoinShopModels {
    private ECoinShopModels() {
    }

    public record ProductDraft(long id, long categoryId, String name, String description, long price, String icon, Rarity rarity, BentoSize bentoSize, int sortOrder, boolean featured, boolean enabled, long availableFrom, long availableUntil, int purchaseLimit, StockMode stockMode, long stock, long stockCapacity, long restockIntervalMillis, List<Integer> inventorySlots, List<Integer> itemQuantities, List<String> commands, int vehicleAction) {
    }

    public record Dashboard(long totalBalances, long sales, long soldOut, long pendingClaims, long needsReview) {
    }

    public record LeaderboardEntry(UUID playerId, long value) {
    }

    public record LedgerEntry(long id, UUID playerId, long delta, long resultingBalance, String source, String actor, String reason, long createdAt) {
    }

    public record PurchaseResult(UUID requestId, boolean success, String code, String message, long purchaseId, long balance, long productId, long revision) {
    }

    public record Snapshot(long balance, int playerId, int page, int pageCount, List<Category> categories, List<Product> products, List<TopUpPackage> topUps, List<PurchaseSummary> inventory, boolean garageFull, long serverTime) {
    }

    public record AdminPurchasesPage(List<PurchaseSummary> purchases, int page, int totalPages) {
    }

    public record PurchaseSummary(long id, UUID requestId, long productId, String productName, long paid, PurchaseState state, long createdAt, List<ItemReward> items, List<CommandReward> commands, String error, String playerUsername) {
    }

    public record TopUpPackage(long id, String name, long coins, long bonus, String fiatPrice, String httpsUrl, boolean featured, int sortOrder, boolean enabled, String color) {
    }

    public record Product(long id, long categoryId, String category, String name, String description, long price, String icon, Rarity rarity, BentoSize bentoSize, int sortOrder, boolean featured, boolean enabled, boolean archived, long availableFrom, long availableUntil, int purchaseLimit, StockMode stockMode, long stock, long stockCapacity, long restockIntervalMillis, long nextRestockAt, long revision, String vehicleType, CompoundTag vehicleNbt, List<ItemReward> itemRewards, List<CommandReward> commandRewards) {
        public boolean available(long now) {
            return !(!this.enabled || this.archived || this.availableFrom > 0L && this.availableFrom > now || this.availableUntil > 0L && now >= this.availableUntil);
        }

        public boolean inStock() {
            return this.stockMode == StockMode.INFINITE || this.stock > 0L;
        }
    }

    public record CommandReward(long id, int sortOrder, String command, RewardState state, String error) {
    }

    public record ItemReward(long id, ItemStack stack, int quantity, RewardState state, String error) {
    }

    public record Category(long id, String name, int sortOrder, boolean enabled) {
    }

    public static enum Leaderboard {
        BALANCE,
        SPENT,
        RECEIVED;

    }

    public static enum BentoSize {
        STANDARD,
        MEDIUM,
        HERO,
        TALL;

    }

    public static enum Rarity {
        COMMON,
        RARE,
        EPIC,
        LEGENDARY,
        MYTHIC;

    }

    public static enum PurchaseState {
        PENDING_DELIVERY,
        READY,
        PARTIAL,
        DONE,
        FAILED,
        FAILED_REFUNDED,
        REFUNDED;

    }

    public static enum RewardState {
        PENDING,
        EXECUTING,
        DONE,
        FAILED,
        NEEDS_REVIEW;

    }

    public static enum StockMode {
        INFINITE,
        FINITE,
        AUTO_RESTOCK;

    }
}
