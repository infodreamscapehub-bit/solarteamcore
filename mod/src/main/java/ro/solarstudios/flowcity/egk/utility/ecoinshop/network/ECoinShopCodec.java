package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;

public final class ECoinShopCodec {
    private ECoinShopCodec() {
    }

    public static void writeSnapshot(FriendlyByteBuf b, ECoinShopModels.Snapshot s) {
        b.writeLong(s.balance());
        b.writeInt(s.playerId());
        b.writeVarInt(s.page());
        b.writeVarInt(s.pageCount());
        ECoinShopCodec.writeList(b, s.categories(), 64, ECoinShopCodec::writeCategory);
        ECoinShopCodec.writeList(b, s.products(), 48, ECoinShopCodec::writeProduct);
        ECoinShopCodec.writeList(b, s.topUps(), 24, ECoinShopCodec::writeTopUp);
        ECoinShopCodec.writeList(b, s.inventory(), 48, ECoinShopCodec::writePurchase);
        b.writeBoolean(s.garageFull());
        b.writeLong(s.serverTime());
    }

    public static ECoinShopModels.Snapshot readSnapshot(FriendlyByteBuf b) {
        long balance = b.readLong();
        int playerId = b.readInt();
        int page = ECoinShopCodec.bounded(b.readVarInt(), -99, 1000000, "page");
        int pages = ECoinShopCodec.bounded(b.readVarInt(), 1, 1000000, "pages");
        List<ECoinShopModels.Category> categories = ECoinShopCodec.readList(b, 64, ECoinShopCodec::readCategory);
        List<ECoinShopModels.Product> products = ECoinShopCodec.readList(b, 48, ECoinShopCodec::readProduct);
        List<ECoinShopModels.TopUpPackage> topups = ECoinShopCodec.readList(b, 24, ECoinShopCodec::readTopUp);
        List<ECoinShopModels.PurchaseSummary> inventory = ECoinShopCodec.readList(b, 48, ECoinShopCodec::readPurchase);
        return new ECoinShopModels.Snapshot(balance, playerId, page, pages, categories, products, topups, inventory, b.readBoolean(), b.readLong());
    }

    public static void writeProductDraft(FriendlyByteBuf b, ECoinShopModels.ProductDraft d) {
        b.writeLong(d.id());
        b.writeLong(d.categoryId());
        b.writeUtf(d.name(), 80);
        b.writeUtf(d.description(), 512);
        b.writeLong(d.price());
        b.writeUtf(d.icon(), 128);
        ECoinShopCodec.writeEnum(b, d.rarity());
        ECoinShopCodec.writeEnum(b, d.bentoSize());
        b.writeInt(d.sortOrder());
        b.writeBoolean(d.featured());
        b.writeBoolean(d.enabled());
        b.writeLong(d.availableFrom());
        b.writeLong(d.availableUntil());
        b.writeInt(d.purchaseLimit());
        ECoinShopCodec.writeEnum(b, d.stockMode());
        b.writeLong(d.stock());
        b.writeLong(d.stockCapacity());
        b.writeLong(d.restockIntervalMillis());
        ECoinShopCodec.writeList(b, d.inventorySlots(), 32, (x, v) -> x.writeVarInt(v.intValue()));
        ECoinShopCodec.writeList(b, d.itemQuantities(), 32, (x, v) -> x.writeVarInt(v.intValue()));
        ECoinShopCodec.writeList(b, d.commands(), 32, (x, v) -> x.writeUtf(v, 512));
        b.writeByte(d.vehicleAction());
    }

    public static ECoinShopModels.ProductDraft readProductDraft(FriendlyByteBuf b) {
        long id = b.readLong();
        long category = b.readLong();
        String name = b.readUtf(80);
        String desc = b.readUtf(512);
        long price = ECoinShopCodec.nonNegative(b.readLong(), "price");
        String icon = b.readUtf(128);
        ECoinShopModels.Rarity rarity = ECoinShopCodec.readEnum(b, ECoinShopModels.Rarity.class);
        ECoinShopModels.BentoSize size = ECoinShopCodec.readEnum(b, ECoinShopModels.BentoSize.class);
        int order = b.readInt();
        boolean featured = b.readBoolean();
        boolean enabled = b.readBoolean();
        long from = b.readLong();
        long until = b.readLong();
        int limit = ECoinShopCodec.bounded(b.readInt(), 0, 1000000, "purchase limit");
        ECoinShopModels.StockMode mode = ECoinShopCodec.readEnum(b, ECoinShopModels.StockMode.class);
        long stock = ECoinShopCodec.nonNegative(b.readLong(), "stock");
        long capacity = ECoinShopCodec.nonNegative(b.readLong(), "capacity");
        long interval = ECoinShopCodec.nonNegative(b.readLong(), "interval");
        List<Integer> slots = ECoinShopCodec.readList(b, 32, x -> ECoinShopCodec.bounded(x.readVarInt(), 0, 45, "slot"));
        List<Integer> quantities = ECoinShopCodec.readList(b, 32, x -> ECoinShopCodec.bounded(x.readVarInt(), 1, 4096, "quantity"));
        if (slots.size() != quantities.size()) {
            throw new IllegalArgumentException("Reward arrays differ");
        }
        List<String> commands = ECoinShopCodec.readList(b, 32, x -> x.readUtf(512));
        return new ECoinShopModels.ProductDraft(id, category, name, desc, price, icon, rarity, size, order, featured, enabled, from, until, limit, mode, stock, capacity, interval, slots, quantities, commands, b.readByte());
    }

    public static void writePurchaseResult(FriendlyByteBuf b, ECoinShopModels.PurchaseResult r) {
        b.writeUUID(r.requestId());
        b.writeBoolean(r.success());
        b.writeUtf(r.code(), 40);
        b.writeUtf(r.message(), 512);
        b.writeLong(r.purchaseId());
        b.writeLong(r.balance());
        b.writeLong(r.productId());
        b.writeLong(r.revision());
    }

    public static ECoinShopModels.PurchaseResult readPurchaseResult(FriendlyByteBuf b) {
        return new ECoinShopModels.PurchaseResult(b.readUUID(), b.readBoolean(), b.readUtf(40), b.readUtf(512), b.readLong(), b.readLong(), b.readLong(), b.readLong());
    }

    private static void writeCategory(FriendlyByteBuf b, ECoinShopModels.Category v) {
        b.writeLong(v.id());
        b.writeUtf(v.name(), 80);
        b.writeInt(v.sortOrder());
        b.writeBoolean(v.enabled());
    }

    private static ECoinShopModels.Category readCategory(FriendlyByteBuf b) {
        return new ECoinShopModels.Category(b.readLong(), b.readUtf(80), b.readInt(), b.readBoolean());
    }

    private static void writeProduct(FriendlyByteBuf b, ECoinShopModels.Product p) {
        b.writeLong(p.id());
        b.writeLong(p.categoryId());
        b.writeUtf(p.category(), 80);
        b.writeUtf(p.name(), 80);
        b.writeUtf(p.description(), 512);
        b.writeLong(p.price());
        b.writeUtf(p.icon(), 128);
        ECoinShopCodec.writeEnum(b, p.rarity());
        ECoinShopCodec.writeEnum(b, p.bentoSize());
        b.writeInt(p.sortOrder());
        b.writeBoolean(p.featured());
        b.writeBoolean(p.enabled());
        b.writeBoolean(p.archived());
        b.writeLong(p.availableFrom());
        b.writeLong(p.availableUntil());
        b.writeInt(p.purchaseLimit());
        ECoinShopCodec.writeEnum(b, p.stockMode());
        b.writeLong(p.stock());
        b.writeLong(p.stockCapacity());
        b.writeLong(p.restockIntervalMillis());
        b.writeLong(p.nextRestockAt());
        b.writeLong(p.revision());
        b.writeUtf(p.vehicleType() == null ? "" : p.vehicleType(), 128);
        b.writeNbt(p.vehicleNbt());
        ECoinShopCodec.writeList(b, p.itemRewards(), 32, ECoinShopCodec::writeItemReward);
        ECoinShopCodec.writeList(b, p.commandRewards(), 32, ECoinShopCodec::writeCommandReward);
    }

    private static ECoinShopModels.Product readProduct(FriendlyByteBuf b) {
        long id = b.readLong();
        long categoryId = b.readLong();
        String category = b.readUtf(80);
        String name = b.readUtf(80);
        String description = b.readUtf(512);
        long price = ECoinShopCodec.nonNegative(b.readLong(), "price");
        String icon = b.readUtf(128);
        ECoinShopModels.Rarity rarity = ECoinShopCodec.readEnum(b, ECoinShopModels.Rarity.class);
        ECoinShopModels.BentoSize bentoSize = ECoinShopCodec.readEnum(b, ECoinShopModels.BentoSize.class);
        int sortOrder = b.readInt();
        boolean featured = b.readBoolean();
        boolean enabled = b.readBoolean();
        boolean archived = b.readBoolean();
        long availableFrom = b.readLong();
        long availableUntil = b.readLong();
        int purchaseLimit = ECoinShopCodec.bounded(b.readInt(), 0, 1000000, "limit");
        ECoinShopModels.StockMode stockMode = ECoinShopCodec.readEnum(b, ECoinShopModels.StockMode.class);
        long stock = ECoinShopCodec.nonNegative(b.readLong(), "stock");
        long stockCapacity = ECoinShopCodec.nonNegative(b.readLong(), "capacity");
        long restockIntervalMillis = ECoinShopCodec.nonNegative(b.readLong(), "interval");
        long nextRestockAt = b.readLong();
        long revision = b.readLong();
        String vehicleType = b.readUtf(128);
        if (vehicleType.isEmpty()) {
            vehicleType = null;
        }
        CompoundTag vehicleNbt = b.readNbt();
        return new ECoinShopModels.Product(id, categoryId, category, name, description, price, icon, rarity, bentoSize, sortOrder, featured, enabled, archived, availableFrom, availableUntil, purchaseLimit, stockMode, stock, stockCapacity, restockIntervalMillis, nextRestockAt, revision, vehicleType, vehicleNbt, ECoinShopCodec.readList(b, 32, ECoinShopCodec::readItemReward), ECoinShopCodec.readList(b, 32, ECoinShopCodec::readCommandReward));
    }

    private static void writeItemReward(FriendlyByteBuf b, ECoinShopModels.ItemReward r) {
        b.writeLong(r.id());
        b.writeItem(r.stack());
        b.writeVarInt(r.quantity());
        ECoinShopCodec.writeEnum(b, r.state());
        b.writeUtf(r.error(), 512);
    }

    private static ECoinShopModels.ItemReward readItemReward(FriendlyByteBuf b) {
        long id = b.readLong();
        ItemStack stack = b.readItem();
        CompoundSizeGuard.check(stack);
        return new ECoinShopModels.ItemReward(id, stack, ECoinShopCodec.bounded(b.readVarInt(), 1, 4096, "quantity"), ECoinShopCodec.readEnum(b, ECoinShopModels.RewardState.class), b.readUtf(512));
    }

    private static void writeCommandReward(FriendlyByteBuf b, ECoinShopModels.CommandReward r) {
        b.writeLong(r.id());
        b.writeVarInt(r.sortOrder());
        b.writeUtf(r.command(), 512);
        ECoinShopCodec.writeEnum(b, r.state());
        b.writeUtf(r.error(), 512);
    }

    private static ECoinShopModels.CommandReward readCommandReward(FriendlyByteBuf b) {
        return new ECoinShopModels.CommandReward(b.readLong(), ECoinShopCodec.bounded(b.readVarInt(), 0, 32, "order"), b.readUtf(512), ECoinShopCodec.readEnum(b, ECoinShopModels.RewardState.class), b.readUtf(512));
    }

    private static void writeTopUp(FriendlyByteBuf b, ECoinShopModels.TopUpPackage p) {
        b.writeLong(p.id());
        b.writeUtf(p.name(), 80);
        b.writeLong(p.coins());
        b.writeLong(p.bonus());
        b.writeUtf(p.fiatPrice(), 32);
        b.writeUtf(p.httpsUrl(), 512);
        b.writeBoolean(p.featured());
        b.writeInt(p.sortOrder());
        b.writeBoolean(p.enabled());
        b.writeUtf(p.color(), 32);
    }

    private static ECoinShopModels.TopUpPackage readTopUp(FriendlyByteBuf b) {
        long id = b.readLong();
        String name = b.readUtf(80);
        return new ECoinShopModels.TopUpPackage(id, name, ECoinShopCodec.nonNegative(b.readLong(), "coins"), ECoinShopCodec.nonNegative(b.readLong(), "bonus"), b.readUtf(32), b.readUtf(512), b.readBoolean(), b.readInt(), b.readBoolean(), b.readUtf(32));
    }

    private static void writePurchase(FriendlyByteBuf b, ECoinShopModels.PurchaseSummary p) {
        b.writeLong(p.id());
        b.writeUUID(p.requestId());
        b.writeLong(p.productId());
        b.writeUtf(p.productName(), 80);
        b.writeLong(p.paid());
        ECoinShopCodec.writeEnum(b, p.state());
        b.writeLong(p.createdAt());
        ECoinShopCodec.writeList(b, p.items(), 32, ECoinShopCodec::writeItemReward);
        ECoinShopCodec.writeList(b, p.commands(), 32, ECoinShopCodec::writeCommandReward);
        b.writeUtf(p.error(), 512);
        b.writeUtf(p.playerUsername(), 64);
    }

    private static ECoinShopModels.PurchaseSummary readPurchase(FriendlyByteBuf b) {
        return new ECoinShopModels.PurchaseSummary(b.readLong(), b.readUUID(), b.readLong(), b.readUtf(80), ECoinShopCodec.nonNegative(b.readLong(), "paid"), ECoinShopCodec.readEnum(b, ECoinShopModels.PurchaseState.class), b.readLong(), ECoinShopCodec.readList(b, 32, ECoinShopCodec::readItemReward), ECoinShopCodec.readList(b, 32, ECoinShopCodec::readCommandReward), b.readUtf(512), b.readUtf(64));
    }

    public static void writePurchaseList(FriendlyByteBuf b, List<ECoinShopModels.PurchaseSummary> list) {
        ECoinShopCodec.writeList(b, list, 48, ECoinShopCodec::writePurchase);
    }

    public static List<ECoinShopModels.PurchaseSummary> readPurchaseList(FriendlyByteBuf b) {
        return ECoinShopCodec.readList(b, 48, ECoinShopCodec::readPurchase);
    }

    private static <T> void writeList(FriendlyByteBuf b, List<T> list, int max, BiConsumer<FriendlyByteBuf, T> writer) {
        if (list.size() > max) {
            throw new IllegalArgumentException("List too large");
        }
        b.writeVarInt(list.size());
        for (T value : list) {
            writer.accept(b, (FriendlyByteBuf)value);
        }
    }

    private static <T> List<T> readList(FriendlyByteBuf b, int max, Function<FriendlyByteBuf, T> reader) {
        int count = b.readVarInt();
        if (count < 0 || count > max) {
            throw new IllegalArgumentException("Invalid list size: " + count);
        }
        ArrayList<T> out = new ArrayList<T>(count);
        for (int i = 0; i < count; ++i) {
            out.add(reader.apply(b));
        }
        return List.copyOf(out);
    }

    private static void writeEnum(FriendlyByteBuf b, Enum<?> value) {
        b.writeByte(value.ordinal());
    }

    private static <E extends Enum<E>> E readEnum(FriendlyByteBuf b, Class<E> type) {
        Enum[] values;
        short ordinal = b.readUnsignedByte();
        if (ordinal >= (values = (Enum[])type.getEnumConstants()).length) {
            throw new IllegalArgumentException("Invalid " + type.getSimpleName());
        }
        return (E)values[ordinal];
    }

    private static int bounded(int value, int min, int max, String name) {
        if (value < min || value > max) {
            throw new IllegalArgumentException("Invalid " + name);
        }
        return value;
    }

    private static long nonNegative(long value, String name) {
        if (value < 0L) {
            throw new IllegalArgumentException("Invalid " + name);
        }
        return value;
    }

    private static final class CompoundSizeGuard {
        private CompoundSizeGuard() {
        }

        static void check(ItemStack stack) {
            if (stack.isEmpty()) {
                throw new IllegalArgumentException("Empty reward stack");
            }
            CompoundTag tag = new CompoundTag();
            stack.save(tag);
            ECoinShopRepository.writeTag(tag);
        }
    }
}
