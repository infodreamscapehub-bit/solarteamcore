package ro.solarstudios.flowcity.egk.utility.ecoinshop;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.invoke.CallSite;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;

public final class ECoinShopRepository {
    private static final Object PURCHASE_LOCK = new Object();

    private ECoinShopRepository() {
    }

    public static CompletableFuture<Void> initialize() {
        return DatabaseManager.queryAsync(conn -> {
            try (Statement s = conn.createStatement();){
                s.execute("CREATE TABLE IF NOT EXISTS eadmin_player_names (uuid VARCHAR(36) PRIMARY KEY, username VARCHAR(80) NOT NULL)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_accounts (player_uuid VARCHAR(36) PRIMARY KEY, balance BIGINT NOT NULL DEFAULT 0, updated_at BIGINT NOT NULL)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_ledger (id INTEGER PRIMARY KEY AUTOINCREMENT, player_uuid VARCHAR(36) NOT NULL, delta BIGINT NOT NULL, resulting_balance BIGINT NOT NULL, source VARCHAR(40) NOT NULL, actor VARCHAR(80) NOT NULL, reason VARCHAR(256) NOT NULL, created_at BIGINT NOT NULL)");
                s.execute("CREATE INDEX IF NOT EXISTS idx_ecoin_ledger_player ON ecoin_ledger(player_uuid, id)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_categories (id INTEGER PRIMARY KEY AUTOINCREMENT, name VARCHAR(80) NOT NULL UNIQUE, sort_order INTEGER NOT NULL DEFAULT 0, enabled BOOLEAN NOT NULL DEFAULT 1)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_products (id INTEGER PRIMARY KEY AUTOINCREMENT, category_id INTEGER NOT NULL, name VARCHAR(80) NOT NULL, description VARCHAR(512) NOT NULL DEFAULT '', price BIGINT NOT NULL, icon VARCHAR(128) NOT NULL DEFAULT 'minecraft:emerald', rarity VARCHAR(16) NOT NULL DEFAULT 'COMMON', bento_size VARCHAR(16) NOT NULL DEFAULT 'STANDARD', sort_order INTEGER NOT NULL DEFAULT 0, featured BOOLEAN NOT NULL DEFAULT 0, enabled BOOLEAN NOT NULL DEFAULT 1, archived BOOLEAN NOT NULL DEFAULT 0, available_from BIGINT NOT NULL DEFAULT 0, available_until BIGINT NOT NULL DEFAULT 0, purchase_limit INTEGER NOT NULL DEFAULT 0, stock_mode VARCHAR(20) NOT NULL DEFAULT 'INFINITE', stock BIGINT NOT NULL DEFAULT 0, stock_capacity BIGINT NOT NULL DEFAULT 0, restock_interval BIGINT NOT NULL DEFAULT 0, next_restock_at BIGINT NOT NULL DEFAULT 0, revision BIGINT NOT NULL DEFAULT 1, created_at BIGINT NOT NULL, FOREIGN KEY(category_id) REFERENCES ecoin_categories(id))");
                s.execute("CREATE INDEX IF NOT EXISTS idx_ecoin_products_catalog ON ecoin_products(archived, enabled, category_id, sort_order)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_item_rewards (id INTEGER PRIMARY KEY AUTOINCREMENT, product_id INTEGER NOT NULL, sort_order INTEGER NOT NULL, stack_nbt BLOB NOT NULL, quantity INTEGER NOT NULL, FOREIGN KEY(product_id) REFERENCES ecoin_products(id) ON DELETE CASCADE)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_command_rewards (id INTEGER PRIMARY KEY AUTOINCREMENT, product_id INTEGER NOT NULL, sort_order INTEGER NOT NULL, command_text VARCHAR(512) NOT NULL, FOREIGN KEY(product_id) REFERENCES ecoin_products(id) ON DELETE CASCADE)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_vehicle_templates (product_id INTEGER PRIMARY KEY, entity_type VARCHAR(128) NOT NULL, vehicle_nbt BLOB NOT NULL, captured_at BIGINT NOT NULL, FOREIGN KEY(product_id) REFERENCES ecoin_products(id) ON DELETE CASCADE)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_topups (id INTEGER PRIMARY KEY AUTOINCREMENT, name VARCHAR(80) NOT NULL, coins BIGINT NOT NULL, bonus BIGINT NOT NULL DEFAULT 0, fiat_price VARCHAR(32) NOT NULL, https_url VARCHAR(512) NOT NULL, featured BOOLEAN NOT NULL DEFAULT 0, sort_order INTEGER NOT NULL DEFAULT 0, enabled BOOLEAN NOT NULL DEFAULT 1, color VARCHAR(32) NOT NULL DEFAULT '#F28518')");
                try {
                    s.execute("ALTER TABLE ecoin_topups ADD COLUMN color VARCHAR(32) NOT NULL DEFAULT '#F28518'");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_purchases (id INTEGER PRIMARY KEY AUTOINCREMENT, request_id VARCHAR(36) NOT NULL UNIQUE, player_uuid VARCHAR(36) NOT NULL, product_id BIGINT NOT NULL, product_name VARCHAR(80) NOT NULL, paid BIGINT NOT NULL, quantity INTEGER NOT NULL DEFAULT 1, state VARCHAR(24) NOT NULL, stock_debited BOOLEAN NOT NULL DEFAULT 0, refunded BOOLEAN NOT NULL DEFAULT 0, error VARCHAR(512) NOT NULL DEFAULT '', created_at BIGINT NOT NULL, updated_at BIGINT NOT NULL)");
                s.execute("CREATE INDEX IF NOT EXISTS idx_ecoin_purchase_player ON ecoin_purchases(player_uuid, id)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_purchase_rewards (id INTEGER PRIMARY KEY AUTOINCREMENT, purchase_id INTEGER NOT NULL, reward_kind VARCHAR(16) NOT NULL, template_id BIGINT NOT NULL, sort_order INTEGER NOT NULL, payload_nbt BLOB, quantity INTEGER NOT NULL DEFAULT 0, command_text VARCHAR(512), state VARCHAR(20) NOT NULL, result_text VARCHAR(512) NOT NULL DEFAULT '', updated_at BIGINT NOT NULL, FOREIGN KEY(purchase_id) REFERENCES ecoin_purchases(id) ON DELETE CASCADE)");
                s.execute("CREATE INDEX IF NOT EXISTS idx_ecoin_rewards_state ON ecoin_purchase_rewards(state, purchase_id)");
                s.execute("CREATE TABLE IF NOT EXISTS ecoin_admin_audit (id INTEGER PRIMARY KEY AUTOINCREMENT, actor VARCHAR(80) NOT NULL, action VARCHAR(40) NOT NULL, target VARCHAR(128) NOT NULL, reason VARCHAR(256) NOT NULL, detail VARCHAR(512) NOT NULL, created_at BIGINT NOT NULL)");
                s.execute("UPDATE ecoin_purchase_rewards SET state='NEEDS_REVIEW', result_text='Server restart during execution', updated_at=" + System.currentTimeMillis() + " WHERE state='EXECUTING'");
            }
            catch (SQLException e) {
                throw ECoinShopRepository.failure(e);
            }
            return null;
        });
    }

    public static CompletableFuture<Long> balance(UUID player) {
        return DatabaseManager.queryAsync(conn -> {
            try {
                ECoinShopRepository.ensureAccount(conn, player, System.currentTimeMillis());
                return ECoinShopRepository.readBalance(conn, player);
            }
            catch (SQLException e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    public static CompletableFuture<Long> give(UUID player, long amount, String actor, String reason) {
        if (amount <= 0L) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Amount must be positive"));
        }
        return ECoinShopRepository.adjust(player, amount, "GIVE", actor, reason);
    }

    public static CompletableFuture<Long> take(UUID player, long amount, String actor, String reason) {
        if (amount <= 0L) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Amount must be positive"));
        }
        return ECoinShopRepository.adjust(player, -amount, "TAKE", actor, reason);
    }

    public static CompletableFuture<Long> set(UUID player, long amount, String actor, String reason) {
        if (amount < 0L) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Balance cannot be negative"));
        }
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            long now = System.currentTimeMillis();
            ECoinShopRepository.ensureAccount(c, player, now);
            long old = ECoinShopRepository.readBalance(c, player);
            long delta = Math.subtractExact(amount, old);
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_accounts SET balance=?, updated_at=? WHERE player_uuid=?");){
                ps.setLong(1, amount);
                ps.setLong(2, now);
                ps.setString(3, player.toString());
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Account disappeared");
            }
            ECoinShopRepository.insertLedger(c, player, delta, amount, "SET", actor, ECoinShopRepository.clean(reason, 256), now);
            return amount;
        }));
    }

    private static CompletableFuture<Long> adjust(UUID player, long delta, String source, String actor, String reason) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            long now = System.currentTimeMillis();
            ECoinShopRepository.ensureAccount(c, player, now);
            long old = ECoinShopRepository.readBalance(c, player);
            long next = Math.addExact(old, delta);
            if (next < 0L) {
                throw new IllegalStateException("Insufficient E-Coins");
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_accounts SET balance=?, updated_at=? WHERE player_uuid=? AND balance=?");){
                ps.setLong(1, next);
                ps.setLong(2, now);
                ps.setString(3, player.toString());
                ps.setLong(4, old);
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Concurrent balance update");
            }
            ECoinShopRepository.insertLedger(c, player, delta, next, source, actor, ECoinShopRepository.clean(reason, 256), now);
            return next;
        }));
    }

    public static CompletableFuture<ECoinShopModels.PurchaseResult> purchase(UUID player, UUID request, long productId, long revision) {
        return DatabaseManager.queryAsync(conn -> {
            Object object = PURCHASE_LOCK;
            synchronized (object) {
                return ECoinShopRepository.inTransaction(conn, c -> ECoinShopRepository.purchaseSync(c, player, request, productId, revision));
            }
        });
    }

    private static ECoinShopModels.PurchaseResult purchaseSync(Connection c, UUID player, UUID request, long productId, long expectedRevision) throws SQLException {
        long purchaseId;
        ECoinShopModels.PurchaseResult replay = ECoinShopRepository.findPurchaseResult(c, request, player);
        if (replay != null) {
            return replay;
        }
        long now = System.currentTimeMillis();
        ECoinShopRepository.ensureAccount(c, player, now);
        try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_accounts SET updated_at=? WHERE player_uuid=?");){
            ps.setLong(1, now);
            ps.setString(2, player.toString());
            ECoinShopRepository.requireOne(ps.executeUpdate(), "Account disappeared");
        }
        ECoinShopRepository.normalizeRestock(c, productId, now);
        ECoinShopModels.Product product = ECoinShopRepository.loadProduct(c, productId, true);
        if (product == null || !product.available(now)) {
            return ECoinShopRepository.rejected(request, "UNAVAILABLE", "Produsul nu este disponibil", productId, expectedRevision);
        }
        if (product.revision() != expectedRevision) {
            return ECoinShopRepository.rejected(request, "STALE", "Catalogul s-a modificat", productId, product.revision());
        }
        if (!product.inStock()) {
            return ECoinShopRepository.rejected(request, "OUT_OF_STOCK", "Produs epuizat", productId, product.revision());
        }
        if (product.purchaseLimit() > 0 && ECoinShopRepository.completedPurchaseCount(c, player, productId) >= product.purchaseLimit()) {
            return ECoinShopRepository.rejected(request, "LIMIT", "Limita personala a fost atinsa", productId, product.revision());
        }
        long oldBalance = ECoinShopRepository.readBalance(c, player);
        if (oldBalance < product.price()) {
            return ECoinShopRepository.rejected(request, "INSUFFICIENT", "E-Coins insuficiente", productId, product.revision());
        }
        if (product.stockMode() != ECoinShopModels.StockMode.INFINITE) {
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_products SET stock=stock-1, revision=revision+1 WHERE id=? AND stock>0 AND revision=?");){
                ps.setLong(1, productId);
                ps.setLong(2, product.revision());
                if (ps.executeUpdate() != 1) {
                    ECoinShopModels.PurchaseResult purchaseResult = ECoinShopRepository.rejected(request, "STALE_STOCK", "Stocul s-a modificat", productId, product.revision() + 1L);
                    return purchaseResult;
                }
            }
        }
        long nextBalance = Math.subtractExact(oldBalance, product.price());
        try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_accounts SET balance=?, updated_at=? WHERE player_uuid=? AND balance=?");){
            ps.setLong(1, nextBalance);
            ps.setLong(2, now);
            ps.setString(3, player.toString());
            ps.setLong(4, oldBalance);
            ECoinShopRepository.requireOne(ps.executeUpdate(), "Concurrent balance update");
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO ecoin_purchases(request_id,player_uuid,product_id,product_name,paid,quantity,state,stock_debited,created_at,updated_at) VALUES(?,?,?,?,?,1,?,?,?,?)", 1);){
            ps.setString(1, request.toString());
            ps.setString(2, player.toString());
            ps.setLong(3, productId);
            ps.setString(4, product.name());
            ps.setLong(5, product.price());
            ps.setString(6, product.vehicleType() != null ? "PENDING_DELIVERY" : "READY");
            ps.setBoolean(7, product.stockMode() != ECoinShopModels.StockMode.INFINITE);
            ps.setLong(8, now);
            ps.setLong(9, now);
            ECoinShopRepository.requireOne(ps.executeUpdate(), "Could not create purchase");
            purchaseId = ECoinShopRepository.generatedId(ps);
        }
        ECoinShopRepository.copyRewards(c, purchaseId, productId, now);
        ECoinShopRepository.insertLedger(c, player, -product.price(), nextBalance, "PURCHASE", "SYSTEM", "Purchase #" + purchaseId + " - " + product.name(), now);
        return new ECoinShopModels.PurchaseResult(request, true, "OK", "Achizitie confirmata", purchaseId, nextBalance, productId, product.stockMode() == ECoinShopModels.StockMode.INFINITE ? product.revision() : product.revision() + 1L);
    }

    public static CompletableFuture<Boolean> compensateVehicleFailure(long purchaseId, UUID player, String error) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            long now = System.currentTimeMillis();
            PurchaseRow row = ECoinShopRepository.purchaseRow(c, purchaseId, player);
            if (row == null || !"PENDING_DELIVERY".equals(row.state) || ECoinShopRepository.anyRewardDone(c, purchaseId)) {
                return false;
            }
            ECoinShopRepository.ensureAccount(c, player, now);
            long old = ECoinShopRepository.readBalance(c, player);
            long next = Math.addExact(old, row.paid);
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_accounts SET balance=?,updated_at=? WHERE player_uuid=? AND balance=?");){
                ps.setLong(1, next);
                ps.setLong(2, now);
                ps.setString(3, player.toString());
                ps.setLong(4, old);
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Concurrent refund");
            }
            if (row.stockDebited) {
                ps = c.prepareStatement("UPDATE ecoin_products SET stock=stock+1,revision=revision+1 WHERE id=? AND stock_mode<>'INFINITE'");
                try {
                    ps.setLong(1, row.productId);
                    ps.executeUpdate();
                }
                finally {
                    if (ps != null) {
                        ps.close();
                    }
                }
            }
            ps = c.prepareStatement("UPDATE ecoin_purchases SET state='FAILED_REFUNDED',refunded=1,error=?,updated_at=? WHERE id=? AND state='PENDING_DELIVERY'");
            try {
                ps.setString(1, ECoinShopRepository.clean(error, 512));
                ps.setLong(2, now);
                ps.setLong(3, purchaseId);
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Purchase changed during refund");
            }
            finally {
                if (ps != null) {
                    ps.close();
                }
            }
            ECoinShopRepository.insertLedger(c, player, row.paid, next, "AUTO_REFUND", "SYSTEM", "Vehicle delivery failed for purchase #" + purchaseId, now);
            return true;
        }));
    }

    public static CompletableFuture<Void> markVehicleDelivered(long purchaseId) {
        return DatabaseManager.queryAsync(conn -> {
            Void void_;
            block8: {
                long rewards = ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_purchase_rewards WHERE purchase_id=?", purchaseId);
                PreparedStatement ps = conn.prepareStatement("UPDATE ecoin_purchases SET state=?,error='',updated_at=? WHERE id=? AND state='PENDING_DELIVERY'");
                try {
                    ps.setString(1, rewards == 0L ? "DONE" : "READY");
                    ps.setLong(2, System.currentTimeMillis());
                    ps.setLong(3, purchaseId);
                    ps.executeUpdate();
                    void_ = null;
                    if (ps == null) break block8;
                }
                catch (Throwable throwable) {
                    try {
                        if (ps != null) {
                            try {
                                ps.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        throw ECoinShopRepository.failure(e);
                    }
                }
                ps.close();
            }
            return void_;
        });
    }

    public static CompletableFuture<Optional<VehicleTemplate>> vehicleTemplate(long productId) {
        return DatabaseManager.queryAsync(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT entity_type,vehicle_nbt FROM ecoin_vehicle_templates WHERE product_id=?");){
                Optional<VehicleTemplate> optional;
                block18: {
                    ResultSet rs;
                    block16: {
                        Optional optional2;
                        block17: {
                            ps.setLong(1, productId);
                            rs = ps.executeQuery();
                            try {
                                if (rs.next()) break block16;
                                optional2 = Optional.empty();
                                if (rs == null) break block17;
                            }
                            catch (Throwable throwable) {
                                if (rs != null) {
                                    try {
                                        rs.close();
                                    }
                                    catch (Throwable throwable2) {
                                        throwable.addSuppressed(throwable2);
                                    }
                                }
                                throw throwable;
                            }
                            rs.close();
                        }
                        return optional2;
                    }
                    optional = Optional.of(new VehicleTemplate(rs.getString(1), ECoinShopRepository.readTag(rs.getBytes(2))));
                    if (rs == null) break block18;
                    rs.close();
                }
                return optional;
            }
            catch (Exception e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    public static CompletableFuture<ECoinShopModels.Snapshot> snapshot(UUID player, int playerId, int page, boolean garageFull) {
        int safePage = Math.max(0, page);
        return DatabaseManager.queryAsync(conn -> {
            try {
                int actualPage;
                int pages;
                long now = System.currentTimeMillis();
                ECoinShopRepository.normalizeAllRestocks(conn, now);
                ECoinShopRepository.ensureAccount(conn, player, now);
                long count = ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_products WHERE enabled=1 AND archived=0", null);
                if (page == -99) {
                    pages = 1;
                    actualPage = -99;
                } else {
                    pages = (int)Math.max(1.0, Math.ceil((double)count / 24.0));
                    actualPage = Math.min(safePage, pages - 1);
                }
                return new ECoinShopModels.Snapshot(ECoinShopRepository.readBalance(conn, player), playerId, actualPage, pages, ECoinShopRepository.loadCategories(conn), ECoinShopRepository.loadProducts(conn, actualPage), ECoinShopRepository.loadTopUps(conn), ECoinShopRepository.loadInventory(conn, player), garageFull, now);
            }
            catch (Exception e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    public static CompletableFuture<List<ECoinShopModels.LedgerEntry>> history(UUID player, int limit) {
        int safe = Math.max(1, Math.min(100, limit));
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<ECoinShopModels.LedgerEntry> arrayList;
            block16: {
                ArrayList<ECoinShopModels.LedgerEntry> out = new ArrayList<ECoinShopModels.LedgerEntry>();
                PreparedStatement ps = conn.prepareStatement("SELECT id,delta,resulting_balance,source,actor,reason,created_at FROM ecoin_ledger WHERE player_uuid=? ORDER BY id DESC LIMIT ?");
                try {
                    ps.setString(1, player.toString());
                    ps.setInt(2, safe);
                    try (ResultSet rs = ps.executeQuery();){
                        while (rs.next()) {
                            out.add(new ECoinShopModels.LedgerEntry(rs.getLong(1), player, rs.getLong(2), rs.getLong(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getLong(7)));
                        }
                    }
                    arrayList = out;
                    if (ps == null) break block16;
                }
                catch (Throwable throwable) {
                    try {
                        if (ps != null) {
                            try {
                                ps.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        throw ECoinShopRepository.failure(e);
                    }
                }
                ps.close();
            }
            return arrayList;
        });
    }

    public static CompletableFuture<List<ECoinShopModels.LeaderboardEntry>> leaderboard(ECoinShopModels.Leaderboard type, int page, int size) {
        int safeSize = Math.max(1, Math.min(100, size));
        int offset = Math.max(0, page) * safeSize;
        String sql = switch (type) {
            default -> throw new IncompatibleClassChangeError();
            case ECoinShopModels.Leaderboard.BALANCE -> "SELECT player_uuid,balance AS value FROM ecoin_accounts ORDER BY value DESC LIMIT ? OFFSET ?";
            case ECoinShopModels.Leaderboard.SPENT -> "SELECT player_uuid,COALESCE(SUM(-delta),0) AS value FROM ecoin_ledger WHERE delta<0 GROUP BY player_uuid ORDER BY value DESC LIMIT ? OFFSET ?";
            case ECoinShopModels.Leaderboard.RECEIVED -> "SELECT player_uuid,COALESCE(SUM(delta),0) AS value FROM ecoin_ledger WHERE delta>0 GROUP BY player_uuid ORDER BY value DESC LIMIT ? OFFSET ?";
        };
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<ECoinShopModels.LeaderboardEntry> arrayList;
            block16: {
                ArrayList<ECoinShopModels.LeaderboardEntry> out = new ArrayList<ECoinShopModels.LeaderboardEntry>();
                PreparedStatement ps = conn.prepareStatement(sql);
                try {
                    ps.setInt(1, safeSize);
                    ps.setInt(2, offset);
                    try (ResultSet rs = ps.executeQuery();){
                        while (rs.next()) {
                            out.add(new ECoinShopModels.LeaderboardEntry(UUID.fromString(rs.getString(1)), rs.getLong(2)));
                        }
                    }
                    arrayList = out;
                    if (ps == null) break block16;
                }
                catch (Throwable throwable) {
                    try {
                        if (ps != null) {
                            try {
                                ps.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        throw ECoinShopRepository.failure(e);
                    }
                }
                ps.close();
            }
            return arrayList;
        });
    }

    public static CompletableFuture<ECoinShopModels.Dashboard> dashboard() {
        return DatabaseManager.queryAsync(conn -> {
            try {
                return new ECoinShopModels.Dashboard(ECoinShopRepository.scalar(conn, "SELECT COALESCE(SUM(balance),0) FROM ecoin_accounts", null), ECoinShopRepository.scalar(conn, "SELECT COALESCE(SUM(paid),0) FROM ecoin_purchases WHERE refunded=0", null), ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_products WHERE archived=0 AND stock_mode<>'INFINITE' AND stock<=0", null), ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_purchase_rewards WHERE state='PENDING'", null), ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_purchase_rewards WHERE state='NEEDS_REVIEW'", null));
            }
            catch (SQLException e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    public static CompletableFuture<Long> createCategory(String name, int order, String actor) {
        String safe = ECoinShopRepository.required(name, 80);
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            long id;
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO ecoin_categories(name,sort_order,enabled) VALUES(?,?,1)", 1);){
                ps.setString(1, safe);
                ps.setInt(2, order);
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Category not created");
                id = ECoinShopRepository.generatedId(ps);
            }
            ECoinShopRepository.audit(c, actor, "CREATE_CATEGORY", Long.toString(id), "", safe);
            return id;
        }));
    }

    public static CompletableFuture<Boolean> archiveProduct(long productId, boolean archived, String actor, String reason) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_products SET archived=?,enabled=?,revision=revision+1 WHERE id=?");){
                boolean changed;
                ps.setBoolean(1, archived);
                ps.setBoolean(2, !archived);
                ps.setLong(3, productId);
                boolean bl = changed = ps.executeUpdate() == 1;
                if (changed) {
                    ECoinShopRepository.audit(c, actor, archived ? "ARCHIVE_PRODUCT" : "RESTORE_PRODUCT", Long.toString(productId), ECoinShopRepository.clean(reason, 256), "");
                }
                Boolean bl2 = changed;
                return bl2;
            }
        }));
    }

    public static CompletableFuture<Boolean> forceRestock(long productId, String actor, String reason) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_products SET stock=stock_capacity,next_restock_at=?,revision=revision+1 WHERE id=? AND stock_mode='AUTO_RESTOCK'");){
                boolean changed;
                ps.setLong(1, System.currentTimeMillis());
                ps.setLong(2, productId);
                boolean bl = changed = ps.executeUpdate() == 1;
                if (changed) {
                    ECoinShopRepository.audit(c, actor, "FORCE_RESTOCK", Long.toString(productId), ECoinShopRepository.clean(reason, 256), "");
                }
                Boolean bl2 = changed;
                return bl2;
            }
        }));
    }

    public static CompletableFuture<Long> saveProduct(ECoinShopModels.ProductDraft d, List<ItemStack> stacks, VehicleTemplate vehicle, String actor) {
        Objects.requireNonNull(d, "draft");
        if (d.price() < 0L || d.purchaseLimit() < 0 || d.stock() < 0L || d.stockCapacity() < 0L || d.restockIntervalMillis() < 0L) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Negative product value"));
        }
        if (stacks.size() > 32 || d.commands().size() > 32) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Too many rewards"));
        }
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            int i;
            PreparedStatement ps;
            String sql;
            long now = System.currentTimeMillis();
            long id = d.id();
            String name = ECoinShopRepository.required(d.name(), 80);
            String description = ECoinShopRepository.clean(d.description(), 512);
            String icon = ECoinShopRepository.required(d.icon(), 128);
            if (id <= 0L) {
                sql = "INSERT INTO ecoin_products(category_id,name,description,price,icon,rarity,bento_size,sort_order,featured,enabled,available_from,available_until,purchase_limit,stock_mode,stock,stock_capacity,restock_interval,next_restock_at,revision,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?)";
                ps = c.prepareStatement(sql, 1);
                try {
                    ECoinShopRepository.bindProduct(ps, d, name, description, icon, now, false);
                    ECoinShopRepository.requireOne(ps.executeUpdate(), "Product not created");
                    id = ECoinShopRepository.generatedId(ps);
                }
                finally {
                    if (ps != null) {
                        ps.close();
                    }
                }
            }
            sql = "UPDATE ecoin_products SET category_id=?,name=?,description=?,price=?,icon=?,rarity=?,bento_size=?,sort_order=?,featured=?,enabled=?,available_from=?,available_until=?,purchase_limit=?,stock_mode=?,stock=?,stock_capacity=?,restock_interval=?,next_restock_at=?,revision=revision+1 WHERE id=? AND archived=0";
            ps = c.prepareStatement(sql);
            try {
                ECoinShopRepository.bindProduct(ps, d, name, description, icon, now, true);
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Product not found");
            }
            finally {
                if (ps != null) {
                    ps.close();
                }
            }
            try (PreparedStatement a = c.prepareStatement("DELETE FROM ecoin_item_rewards WHERE product_id=?");){
                a.setLong(1, id);
                a.executeUpdate();
            }
            a = c.prepareStatement("DELETE FROM ecoin_command_rewards WHERE product_id=?");
            try {
                a.setLong(1, id);
                a.executeUpdate();
            }
            finally {
                if (a != null) {
                    a.close();
                }
            }
            if (d.vehicleAction() == 1 || d.vehicleAction() == 2) {
                a = c.prepareStatement("DELETE FROM ecoin_vehicle_templates WHERE product_id=?");
                try {
                    a.setLong(1, id);
                    a.executeUpdate();
                }
                finally {
                    if (a != null) {
                        a.close();
                    }
                }
            }
            for (i = 0; i < stacks.size(); ++i) {
                int quantity;
                ItemStack stack = ((ItemStack)stacks.get(i)).copy();
                int n = quantity = i < d.itemQuantities().size() ? d.itemQuantities().get(i).intValue() : stack.getCount();
                if (stack.isEmpty() || quantity <= 0 || quantity > 4096) {
                    throw new IllegalArgumentException("Invalid item reward");
                }
                stack.setCount(1);
                CompoundTag tag = new CompoundTag();
                stack.save(tag);
                try (PreparedStatement ps2 = c.prepareStatement("INSERT INTO ecoin_item_rewards(product_id,sort_order,stack_nbt,quantity) VALUES(?,?,?,?)");){
                    ps2.setLong(1, id);
                    ps2.setInt(2, i);
                    ps2.setBytes(3, ECoinShopRepository.writeTag(tag));
                    ps2.setInt(4, quantity);
                    ps2.executeUpdate();
                    continue;
                }
            }
            for (i = 0; i < d.commands().size(); ++i) {
                String command = ECoinShopRepository.required(d.commands().get(i), 512);
                while (command.startsWith("/")) {
                    command = command.substring(1);
                }
                try (PreparedStatement ps3 = c.prepareStatement("INSERT INTO ecoin_command_rewards(product_id,sort_order,command_text) VALUES(?,?,?)");){
                    ps3.setLong(1, id);
                    ps3.setInt(2, i);
                    ps3.setString(3, command);
                    ps3.executeUpdate();
                    continue;
                }
            }
            if (vehicle != null) {
                try (PreparedStatement ps4 = c.prepareStatement("INSERT INTO ecoin_vehicle_templates(product_id,entity_type,vehicle_nbt,captured_at) VALUES(?,?,?,?)");){
                    ps4.setLong(1, id);
                    ps4.setString(2, ECoinShopRepository.required(vehicle.entityType(), 128));
                    ps4.setBytes(3, ECoinShopRepository.writeTag(vehicle.tag()));
                    ps4.setLong(4, now);
                    ps4.executeUpdate();
                }
            }
            ECoinShopRepository.audit(c, actor, d.id() <= 0L ? "CREATE_PRODUCT" : "UPDATE_PRODUCT", Long.toString(id), "", name);
            return id;
        }));
    }

    private static void bindProduct(PreparedStatement ps, ECoinShopModels.ProductDraft d, String name, String description, String icon, long now, boolean update) throws SQLException {
        int i = 1;
        ps.setLong(i++, d.categoryId());
        ps.setString(i++, name);
        ps.setString(i++, description);
        ps.setLong(i++, d.price());
        ps.setString(i++, icon);
        ps.setString(i++, d.rarity().name());
        ps.setString(i++, d.bentoSize().name());
        ps.setInt(i++, d.sortOrder());
        ps.setBoolean(i++, d.featured());
        ps.setBoolean(i++, d.enabled());
        ps.setLong(i++, d.availableFrom());
        ps.setLong(i++, d.availableUntil());
        ps.setInt(i++, d.purchaseLimit());
        ps.setString(i++, d.stockMode().name());
        ps.setLong(i++, d.stockMode() == ECoinShopModels.StockMode.INFINITE ? 0L : d.stock());
        ps.setLong(i++, d.stockCapacity());
        ps.setLong(i++, d.restockIntervalMillis());
        ps.setLong(i++, d.stockMode() == ECoinShopModels.StockMode.AUTO_RESTOCK && d.restockIntervalMillis() > 0L ? Math.addExact(now, d.restockIntervalMillis()) : 0L);
        if (update) {
            ps.setLong(i, d.id());
        } else {
            ps.setLong(i, now);
        }
    }

    public static CompletableFuture<Boolean> deleteCategory(long categoryId, long destinationId, String actor, String reason) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_products SET category_id=?, archived=1, revision=revision+1 WHERE category_id=?");){
                ps.setLong(1, destinationId);
                ps.setLong(2, categoryId);
                ps.executeUpdate();
            }
            ps = c.prepareStatement("DELETE FROM ecoin_categories WHERE id=?");
            try {
                boolean changed;
                ps.setLong(1, categoryId);
                boolean bl = changed = ps.executeUpdate() == 1;
                if (changed) {
                    ECoinShopRepository.audit(c, actor, "DELETE_CATEGORY", Long.toString(categoryId), ECoinShopRepository.clean(reason, 256), "archived_products");
                }
                Boolean bl2 = changed;
                return bl2;
            }
            finally {
                if (ps != null) {
                    ps.close();
                }
            }
        }));
    }

    public static CompletableFuture<Void> moveProduct(long productId, int direction, String actor) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            int targetIdx;
            long categoryId;
            block34: {
                categoryId = 0L;
                try (PreparedStatement ps = c.prepareStatement("SELECT category_id FROM ecoin_products WHERE id=?");){
                    ps.setLong(1, productId);
                    try (ResultSet rs = ps.executeQuery();){
                        if (rs.next()) {
                            categoryId = rs.getLong(1);
                            break block34;
                        }
                        throw new SQLException("Product not found");
                    }
                }
            }
            ArrayList<Long> productIds = new ArrayList<Long>();
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM ecoin_products WHERE category_id=? AND archived=0 ORDER BY sort_order, id");){
                ps.setLong(1, categoryId);
                try (ResultSet rs = ps.executeQuery();){
                    while (rs.next()) {
                        productIds.add(rs.getLong(1));
                    }
                }
            }
            int idx = productIds.indexOf(productId);
            if (idx != -1 && (targetIdx = idx + direction) >= 0 && targetIdx < productIds.size()) {
                Collections.swap(productIds, idx, targetIdx);
                try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_products SET sort_order=?, revision=revision+1 WHERE id=?");){
                    for (int i = 0; i < productIds.size(); ++i) {
                        ps.setInt(1, i);
                        ps.setLong(2, (Long)productIds.get(i));
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                ECoinShopRepository.audit(c, actor, "MOVE_PRODUCT", Long.toString(productId), "dir=" + direction, "category=" + categoryId);
            }
            return null;
        }));
    }

    public static CompletableFuture<Long> saveTopUp(ECoinShopModels.TopUpPackage p, String actor) {
        if (p.coins() <= 0L || p.bonus() < 0L || !p.httpsUrl().startsWith("https://")) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid top-up package"));
        }
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            long id = p.id();
            if (id <= 0L) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO ecoin_topups(name,coins,bonus,fiat_price,https_url,featured,sort_order,enabled,color) VALUES(?,?,?,?,?,?,?,?,?)", 1);){
                    ECoinShopRepository.bindTopUp(ps, p);
                    ps.executeUpdate();
                    id = ECoinShopRepository.generatedId(ps);
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_topups SET name=?,coins=?,bonus=?,fiat_price=?,https_url=?,featured=?,sort_order=?,enabled=?,color=? WHERE id=?");){
                ECoinShopRepository.bindTopUp(ps, p);
                ps.setLong(10, id);
                ECoinShopRepository.requireOne(ps.executeUpdate(), "Top-up not found");
            }
            ECoinShopRepository.audit(c, actor, "SAVE_TOPUP", Long.toString(id), "", p.name());
            return id;
        }));
    }

    private static void bindTopUp(PreparedStatement ps, ECoinShopModels.TopUpPackage p) throws SQLException {
        ps.setString(1, ECoinShopRepository.required(p.name(), 80));
        ps.setLong(2, p.coins());
        ps.setLong(3, p.bonus());
        ps.setString(4, ECoinShopRepository.required(p.fiatPrice(), 32));
        ps.setString(5, ECoinShopRepository.required(p.httpsUrl(), 512));
        ps.setBoolean(6, p.featured());
        ps.setInt(7, p.sortOrder());
        ps.setBoolean(8, p.enabled());
        ps.setString(9, ECoinShopRepository.required(p.color(), 32));
    }

    public static CompletableFuture<Boolean> refundEligible(long purchaseId, String actor, String reason) {
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            try (PreparedStatement q = c.prepareStatement("SELECT player_uuid,product_id,paid,state,stock_debited FROM ecoin_purchases WHERE id=?");){
                Boolean bl;
                block42: {
                    boolean stock;
                    long paid;
                    long product;
                    UUID player;
                    ResultSet rs;
                    block37: {
                        Boolean bl2;
                        block38: {
                            block35: {
                                Boolean bl3;
                                block36: {
                                    q.setLong(1, purchaseId);
                                    rs = q.executeQuery();
                                    try {
                                        if (rs.next()) break block35;
                                        bl3 = false;
                                        if (rs == null) break block36;
                                    }
                                    catch (Throwable throwable) {
                                        if (rs != null) {
                                            try {
                                                rs.close();
                                            }
                                            catch (Throwable throwable2) {
                                                throwable.addSuppressed(throwable2);
                                            }
                                        }
                                        throw throwable;
                                    }
                                    rs.close();
                                }
                                return bl3;
                            }
                            player = UUID.fromString(rs.getString(1));
                            product = rs.getLong(2);
                            paid = rs.getLong(3);
                            stock = rs.getBoolean(5);
                            if (!ECoinShopRepository.anyRewardDone(c, purchaseId) && !"REFUNDED".equals(rs.getString(4)) && !"FAILED_REFUNDED".equals(rs.getString(4))) break block37;
                            bl2 = false;
                            if (rs == null) break block38;
                            rs.close();
                        }
                        return bl2;
                    }
                    long now = System.currentTimeMillis();
                    ECoinShopRepository.ensureAccount(c, player, now);
                    long old = ECoinShopRepository.readBalance(c, player);
                    long next = Math.addExact(old, paid);
                    try (PreparedStatement up = c.prepareStatement("UPDATE ecoin_accounts SET balance=?,updated_at=? WHERE player_uuid=? AND balance=?");){
                        up.setLong(1, next);
                        up.setLong(2, now);
                        up.setString(3, player.toString());
                        up.setLong(4, old);
                        ECoinShopRepository.requireOne(up.executeUpdate(), "Concurrent refund");
                    }
                    if (stock) {
                        up = c.prepareStatement("UPDATE ecoin_products SET stock=stock+1,revision=revision+1 WHERE id=? AND stock_mode<>'INFINITE'");
                        try {
                            up.setLong(1, product);
                            up.executeUpdate();
                        }
                        finally {
                            if (up != null) {
                                up.close();
                            }
                        }
                    }
                    up = c.prepareStatement("UPDATE ecoin_purchases SET state='REFUNDED',refunded=1,updated_at=? WHERE id=?");
                    try {
                        up.setLong(1, now);
                        up.setLong(2, purchaseId);
                        up.executeUpdate();
                    }
                    finally {
                        if (up != null) {
                            up.close();
                        }
                    }
                    ECoinShopRepository.insertLedger(c, player, paid, next, "ADMIN_REFUND", actor, ECoinShopRepository.clean(reason, 256), now);
                    ECoinShopRepository.audit(c, actor, "REFUND", Long.toString(purchaseId), ECoinShopRepository.clean(reason, 256), "");
                    bl = true;
                    if (rs == null) break block42;
                    rs.close();
                }
                return bl;
            }
        }));
    }

    public static CompletableFuture<Void> updateReward(long rewardId, ECoinShopModels.RewardState expected, ECoinShopModels.RewardState next, String result) {
        return DatabaseManager.queryAsync(conn -> {
            Void void_;
            block8: {
                PreparedStatement ps = conn.prepareStatement("UPDATE ecoin_purchase_rewards SET state=?,result_text=?,updated_at=? WHERE id=? AND state=?");
                try {
                    ps.setString(1, next.name());
                    ps.setString(2, ECoinShopRepository.clean(result, 512));
                    ps.setLong(3, System.currentTimeMillis());
                    ps.setLong(4, rewardId);
                    ps.setString(5, expected.name());
                    ECoinShopRepository.requireOne(ps.executeUpdate(), "Reward state changed");
                    void_ = null;
                    if (ps == null) break block8;
                }
                catch (Throwable throwable) {
                    try {
                        if (ps != null) {
                            try {
                                ps.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        throw ECoinShopRepository.failure(e);
                    }
                }
                ps.close();
            }
            return void_;
        });
    }

    public static CompletableFuture<Void> refreshPurchaseState(long purchaseId) {
        return DatabaseManager.queryAsync(conn -> {
            try {
                long pending = ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_purchase_rewards WHERE purchase_id=? AND state IN ('PENDING','EXECUTING')", purchaseId);
                long bad = ECoinShopRepository.scalar(conn, "SELECT COUNT(*) FROM ecoin_purchase_rewards WHERE purchase_id=? AND state IN ('FAILED','NEEDS_REVIEW')", purchaseId);
                String state = pending > 0L ? (bad > 0L ? "PARTIAL" : "READY") : (bad > 0L ? "PARTIAL" : "DONE");
                try (PreparedStatement ps = conn.prepareStatement("UPDATE ecoin_purchases SET state=?,updated_at=? WHERE id=? AND state NOT IN ('FAILED_REFUNDED','REFUNDED')");){
                    ps.setString(1, state);
                    ps.setLong(2, System.currentTimeMillis());
                    ps.setLong(3, purchaseId);
                    ps.executeUpdate();
                }
                return null;
            }
            catch (SQLException e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    public static CompletableFuture<Optional<ECoinShopModels.PurchaseSummary>> purchaseForClaim(UUID player, long purchaseId) {
        return DatabaseManager.queryAsync(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT p.id,p.request_id,p.product_id,p.product_name,p.paid,p.state,p.created_at,p.error,COALESCE(pn.username, ?) FROM ecoin_purchases p LEFT JOIN eadmin_player_names pn ON p.player_uuid=pn.uuid WHERE p.id=? AND p.player_uuid=? AND p.state NOT IN ('FAILED_REFUNDED','REFUNDED','PENDING_DELIVERY')");){
                Optional<ECoinShopModels.PurchaseSummary> optional;
                block18: {
                    ResultSet rs;
                    block16: {
                        Optional optional2;
                        block17: {
                            ps.setString(1, player.toString());
                            ps.setLong(2, purchaseId);
                            ps.setString(3, player.toString());
                            rs = ps.executeQuery();
                            try {
                                if (rs.next()) break block16;
                                optional2 = Optional.empty();
                                if (rs == null) break block17;
                            }
                            catch (Throwable throwable) {
                                if (rs != null) {
                                    try {
                                        rs.close();
                                    }
                                    catch (Throwable throwable2) {
                                        throwable.addSuppressed(throwable2);
                                    }
                                }
                                throw throwable;
                            }
                            rs.close();
                        }
                        return optional2;
                    }
                    optional = Optional.of(new ECoinShopModels.PurchaseSummary(rs.getLong(1), UUID.fromString(rs.getString(2)), rs.getLong(3), rs.getString(4), rs.getLong(5), ECoinShopRepository.enumValue(ECoinShopModels.PurchaseState.class, rs.getString(6), ECoinShopModels.PurchaseState.PARTIAL), rs.getLong(7), ECoinShopRepository.loadPurchaseItems(conn, purchaseId), ECoinShopRepository.loadPurchaseCommands(conn, purchaseId), rs.getString(8), rs.getString(9)));
                    if (rs == null) break block18;
                    rs.close();
                }
                return optional;
            }
            catch (Exception e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    public static CompletableFuture<Boolean> beginRewards(long purchaseId, List<Long> rewardIds) {
        if (rewardIds.isEmpty() || rewardIds.size() > 32) {
            return CompletableFuture.completedFuture(false);
        }
        return DatabaseManager.queryAsync(conn -> ECoinShopRepository.inTransaction(conn, c -> {
            long now = System.currentTimeMillis();
            try (PreparedStatement ps = c.prepareStatement("UPDATE ecoin_purchase_rewards SET state='EXECUTING',updated_at=? WHERE id=? AND purchase_id=? AND state='PENDING'");){
                Iterator iterator = rewardIds.iterator();
                while (iterator.hasNext()) {
                    long id = (Long)iterator.next();
                    ps.setLong(1, now);
                    ps.setLong(2, id);
                    ps.setLong(3, purchaseId);
                    if (ps.executeUpdate() == 1) continue;
                    throw new SQLException("Reward is no longer pending: " + id);
                }
            }
            return true;
        }));
    }

    private static List<ECoinShopModels.Category> loadCategories(Connection c) throws SQLException {
        ArrayList<ECoinShopModels.Category> out = new ArrayList<ECoinShopModels.Category>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id,name,sort_order,enabled FROM ecoin_categories WHERE enabled=1 ORDER BY sort_order,id");
             ResultSet rs = ps.executeQuery();){
            while (rs.next() && out.size() < 64) {
                out.add(new ECoinShopModels.Category(rs.getLong(1), rs.getString(2), rs.getInt(3), rs.getBoolean(4)));
            }
        }
        return List.copyOf(out);
    }

    private static List<ECoinShopModels.Product> loadProducts(Connection c, int page) throws Exception {
        ArrayList<ECoinShopModels.Product> out = new ArrayList<ECoinShopModels.Product>();
        String sql = page == -99 ? "SELECT p.*,c.name AS category_name, v.entity_type AS vehicle_type, v.vehicle_nbt AS vehicle_nbt FROM ecoin_products p JOIN ecoin_categories c ON c.id=p.category_id LEFT JOIN ecoin_vehicle_templates v ON v.product_id=p.id WHERE p.enabled=1 AND p.archived=0 ORDER BY p.featured DESC,p.sort_order,p.id" : "SELECT p.*,c.name AS category_name, v.entity_type AS vehicle_type, v.vehicle_nbt AS vehicle_nbt FROM ecoin_products p JOIN ecoin_categories c ON c.id=p.category_id LEFT JOIN ecoin_vehicle_templates v ON v.product_id=p.id WHERE p.enabled=1 AND p.archived=0 ORDER BY p.featured DESC,p.sort_order,p.id LIMIT ? OFFSET ?";
        try (PreparedStatement ps = c.prepareStatement(sql);){
            if (page != -99) {
                ps.setInt(1, 24);
                ps.setInt(2, page * 24);
            }
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    out.add(ECoinShopRepository.readProduct(c, rs, true));
                }
            }
        }
        return List.copyOf(out);
    }

    /*
     * Enabled aggressive exception aggregation
     */
    private static ECoinShopModels.Product loadProduct(Connection c, long id, boolean rewards) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT p.*,c.name AS category_name, v.entity_type AS vehicle_type, v.vehicle_nbt AS vehicle_nbt FROM ecoin_products p JOIN ecoin_categories c ON c.id=p.category_id LEFT JOIN ecoin_vehicle_templates v ON v.product_id=p.id WHERE p.id=?");){
            ECoinShopModels.Product product;
            block15: {
                ps.setLong(1, id);
                ResultSet rs = ps.executeQuery();
                try {
                    ECoinShopModels.Product product2 = product = rs.next() ? ECoinShopRepository.readProduct(c, rs, rewards) : null;
                    if (rs == null) break block15;
                }
                catch (Throwable throwable) {
                    if (rs != null) {
                        try {
                            rs.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                rs.close();
            }
            return product;
        }
        catch (Exception e) {
            if (e instanceof SQLException) {
                SQLException se = (SQLException)e;
                throw se;
            }
            throw new SQLException(e);
        }
    }

    private static ECoinShopModels.Product readProduct(Connection c, ResultSet rs, boolean rewards) throws Exception {
        long id = rs.getLong("id");
        byte[] vNbtBytes = rs.getBytes("vehicle_nbt");
        CompoundTag vehicleNbt = vNbtBytes != null ? ECoinShopRepository.readTag(vNbtBytes) : null;
        return new ECoinShopModels.Product(id, rs.getLong("category_id"), rs.getString("category_name"), rs.getString("name"), rs.getString("description"), rs.getLong("price"), rs.getString("icon"), ECoinShopRepository.enumValue(ECoinShopModels.Rarity.class, rs.getString("rarity"), ECoinShopModels.Rarity.COMMON), ECoinShopRepository.enumValue(ECoinShopModels.BentoSize.class, rs.getString("bento_size"), ECoinShopModels.BentoSize.STANDARD), rs.getInt("sort_order"), rs.getBoolean("featured"), rs.getBoolean("enabled"), rs.getBoolean("archived"), rs.getLong("available_from"), rs.getLong("available_until"), rs.getInt("purchase_limit"), ECoinShopRepository.enumValue(ECoinShopModels.StockMode.class, rs.getString("stock_mode"), ECoinShopModels.StockMode.INFINITE), rs.getLong("stock"), rs.getLong("stock_capacity"), rs.getLong("restock_interval"), rs.getLong("next_restock_at"), rs.getLong("revision"), rs.getString("vehicle_type"), vehicleNbt, rewards ? ECoinShopRepository.loadItemTemplates(c, id) : List.of(), rewards ? ECoinShopRepository.loadCommandTemplates(c, id) : List.of());
    }

    private static List<ECoinShopModels.ItemReward> loadItemTemplates(Connection c, long productId) throws Exception {
        ArrayList<ECoinShopModels.ItemReward> out = new ArrayList<ECoinShopModels.ItemReward>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id,stack_nbt,quantity FROM ecoin_item_rewards WHERE product_id=? ORDER BY sort_order,id");){
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next() && out.size() < 32) {
                    out.add(new ECoinShopModels.ItemReward(rs.getLong(1), ItemStack.of((CompoundTag)ECoinShopRepository.readTag(rs.getBytes(2))), rs.getInt(3), ECoinShopModels.RewardState.PENDING, ""));
                }
            }
        }
        return List.copyOf(out);
    }

    private static List<ECoinShopModels.CommandReward> loadCommandTemplates(Connection c, long productId) throws SQLException {
        ArrayList<ECoinShopModels.CommandReward> out = new ArrayList<ECoinShopModels.CommandReward>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id,sort_order,command_text FROM ecoin_command_rewards WHERE product_id=? ORDER BY sort_order,id");){
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next() && out.size() < 32) {
                    out.add(new ECoinShopModels.CommandReward(rs.getLong(1), rs.getInt(2), rs.getString(3), ECoinShopModels.RewardState.PENDING, ""));
                }
            }
        }
        return List.copyOf(out);
    }

    private static List<ECoinShopModels.TopUpPackage> loadTopUps(Connection c) throws SQLException {
        ArrayList<ECoinShopModels.TopUpPackage> out = new ArrayList<ECoinShopModels.TopUpPackage>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id,name,coins,bonus,fiat_price,https_url,featured,sort_order,enabled,color FROM ecoin_topups WHERE enabled=1 ORDER BY featured DESC,sort_order,id");
             ResultSet rs = ps.executeQuery();){
            while (rs.next() && out.size() < 24) {
                out.add(new ECoinShopModels.TopUpPackage(rs.getLong(1), rs.getString(2), rs.getLong(3), rs.getLong(4), rs.getString(5), rs.getString(6), rs.getBoolean(7), rs.getInt(8), rs.getBoolean(9), rs.getString(10)));
            }
        }
        return List.copyOf(out);
    }

    private static List<ECoinShopModels.PurchaseSummary> loadInventory(Connection c, UUID player) throws Exception {
        ArrayList<ECoinShopModels.PurchaseSummary> out = new ArrayList<ECoinShopModels.PurchaseSummary>();
        try (PreparedStatement ps = c.prepareStatement("SELECT p.id,p.request_id,p.product_id,p.product_name,p.paid,p.state,p.created_at,p.error,COALESCE(pn.username, ?) FROM ecoin_purchases p LEFT JOIN eadmin_player_names pn ON p.player_uuid=pn.uuid WHERE p.player_uuid=? AND p.state NOT IN ('FAILED_REFUNDED','REFUNDED','DONE') ORDER BY p.id DESC LIMIT ?");){
            ps.setString(1, player.toString());
            ps.setString(2, player.toString());
            ps.setInt(3, 48);
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    long purchaseId = rs.getLong(1);
                    out.add(new ECoinShopModels.PurchaseSummary(purchaseId, UUID.fromString(rs.getString(2)), rs.getLong(3), rs.getString(4), rs.getLong(5), ECoinShopRepository.enumValue(ECoinShopModels.PurchaseState.class, rs.getString(6), ECoinShopModels.PurchaseState.PARTIAL), rs.getLong(7), ECoinShopRepository.loadPurchaseItems(c, purchaseId), ECoinShopRepository.loadPurchaseCommands(c, purchaseId), rs.getString(8), rs.getString(9)));
                }
            }
        }
        return List.copyOf(out);
    }

    public static CompletableFuture<ECoinShopModels.AdminPurchasesPage> loadAdminPurchases(String searchPlayerName, int page) {
        int limit = 9;
        int offset = Math.max(0, page) * limit;
        return DatabaseManager.queryAsync(conn -> {
            try {
                ArrayList<ECoinShopModels.PurchaseSummary> purchases = new ArrayList<ECoinShopModels.PurchaseSummary>();
                int totalCount = 0;
                String baseSql = "FROM ecoin_purchases p LEFT JOIN eadmin_player_names pn ON p.player_uuid = pn.uuid";
                String whereSql = "";
                ArrayList<CallSite> params = new ArrayList<CallSite>();
                if (searchPlayerName != null && !searchPlayerName.isBlank()) {
                    whereSql = " WHERE pn.username LIKE ?";
                    params.add((CallSite)(("%" + searchPlayerName.trim() + "%")));
                }
                try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) " + baseSql + whereSql);){
                    for (int i = 0; i < params.size(); ++i) {
                        ps.setObject(i + 1, params.get(i));
                    }
                    try (ResultSet rs = ps.executeQuery();){
                        if (rs.next()) {
                            totalCount = rs.getInt(1);
                        }
                    }
                }
                ps = conn.prepareStatement("SELECT p.id, p.request_id, p.product_id, p.product_name, p.paid, p.state, p.created_at, p.error, COALESCE(pn.username, 'Unknown') " + baseSql + whereSql + " ORDER BY p.id DESC LIMIT ? OFFSET ?");
                try {
                    int idx = 1;
                    for (Object e : params) {
                        ps.setObject(idx++, e);
                    }
                    ps.setInt(idx++, limit);
                    ps.setInt(idx, offset);
                    try (ResultSet rs = ps.executeQuery();){
                        while (rs.next()) {
                            long l = rs.getLong(1);
                            purchases.add(new ECoinShopModels.PurchaseSummary(l, UUID.fromString(rs.getString(2)), rs.getLong(3), rs.getString(4), rs.getLong(5), ECoinShopRepository.enumValue(ECoinShopModels.PurchaseState.class, rs.getString(6), ECoinShopModels.PurchaseState.PARTIAL), rs.getLong(7), ECoinShopRepository.loadPurchaseItems(conn, l), ECoinShopRepository.loadPurchaseCommands(conn, l), rs.getString(8), rs.getString(9)));
                        }
                    }
                }
                finally {
                    if (ps != null) {
                        ps.close();
                    }
                }
                int totalPages = (int)Math.max(1.0, Math.ceil((double)totalCount / (double)limit));
                return new ECoinShopModels.AdminPurchasesPage(purchases, page, totalPages);
            }
            catch (Exception e) {
                throw ECoinShopRepository.failure(e);
            }
        });
    }

    private static List<ECoinShopModels.ItemReward> loadPurchaseItems(Connection c, long purchaseId) throws Exception {
        ArrayList<ECoinShopModels.ItemReward> out = new ArrayList<ECoinShopModels.ItemReward>();
        String sql = "SELECT pr.id,pr.payload_nbt,pr.quantity,pr.state,pr.result_text FROM ecoin_purchase_rewards pr WHERE pr.purchase_id=? AND pr.reward_kind='ITEM' ORDER BY pr.sort_order,pr.id";
        try (PreparedStatement ps = c.prepareStatement(sql);){
            ps.setLong(1, purchaseId);
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    out.add(new ECoinShopModels.ItemReward(rs.getLong(1), ItemStack.of((CompoundTag)ECoinShopRepository.readTag(rs.getBytes(2))), rs.getInt(3), ECoinShopRepository.enumValue(ECoinShopModels.RewardState.class, rs.getString(4), ECoinShopModels.RewardState.FAILED), rs.getString(5)));
                }
            }
        }
        return List.copyOf(out);
    }

    private static List<ECoinShopModels.CommandReward> loadPurchaseCommands(Connection c, long purchaseId) throws SQLException {
        ArrayList<ECoinShopModels.CommandReward> out = new ArrayList<ECoinShopModels.CommandReward>();
        String sql = "SELECT pr.id,pr.sort_order,pr.command_text,pr.state,pr.result_text FROM ecoin_purchase_rewards pr WHERE pr.purchase_id=? AND pr.reward_kind='COMMAND' ORDER BY pr.sort_order,pr.id";
        try (PreparedStatement ps = c.prepareStatement(sql);){
            ps.setLong(1, purchaseId);
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    out.add(new ECoinShopModels.CommandReward(rs.getLong(1), rs.getInt(2), rs.getString(3), ECoinShopRepository.enumValue(ECoinShopModels.RewardState.class, rs.getString(4), ECoinShopModels.RewardState.FAILED), rs.getString(5)));
                }
            }
        }
        return List.copyOf(out);
    }

    private static void copyRewards(Connection c, long purchaseId, long productId, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO ecoin_purchase_rewards(purchase_id,reward_kind,template_id,sort_order,payload_nbt,quantity,state,updated_at) SELECT ?, 'ITEM', id, sort_order, stack_nbt,quantity,'PENDING', ? FROM ecoin_item_rewards WHERE product_id=?");){
            ps.setLong(1, purchaseId);
            ps.setLong(2, now);
            ps.setLong(3, productId);
            ps.executeUpdate();
        }
        ps = c.prepareStatement("INSERT INTO ecoin_purchase_rewards(purchase_id,reward_kind,template_id,sort_order,command_text,state,updated_at) SELECT ?, 'COMMAND', id, sort_order,command_text,'PENDING', ? FROM ecoin_command_rewards WHERE product_id=?");
        try {
            ps.setLong(1, purchaseId);
            ps.setLong(2, now);
            ps.setLong(3, productId);
            ps.executeUpdate();
        }
        finally {
            if (ps != null) {
                ps.close();
            }
        }
    }

    private static void normalizeAllRestocks(Connection c, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM ecoin_products WHERE stock_mode='AUTO_RESTOCK' AND restock_interval>0 AND next_restock_at>0 AND next_restock_at<=?");){
            ps.setLong(1, now);
            ArrayList<Long> ids = new ArrayList<Long>();
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
            }
            Iterator iterator = ids.iterator();
            while (iterator.hasNext()) {
                long id = (Long)iterator.next();
                ECoinShopRepository.normalizeRestock(c, id, now);
            }
        }
    }

    private static void normalizeRestock(Connection c, long productId, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT restock_interval,next_restock_at FROM ecoin_products WHERE id=? AND stock_mode='AUTO_RESTOCK'");){
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery();){
                long newNext;
                if (!rs.next()) {
                    return;
                }
                long interval = rs.getLong(1);
                long next = rs.getLong(2);
                if (interval <= 0L || next <= 0L || next > now) {
                    return;
                }
                long steps = Math.max(1L, Math.floorDiv(now - next, interval) + 1L);
                try {
                    newNext = Math.addExact(next, Math.multiplyExact(steps, interval));
                }
                catch (ArithmeticException ex) {
                    newNext = Long.MAX_VALUE;
                }
                try (PreparedStatement up = c.prepareStatement("UPDATE ecoin_products SET stock=stock_capacity,next_restock_at=?,revision=revision+1 WHERE id=? AND next_restock_at=?");){
                    up.setLong(1, newNext);
                    up.setLong(2, productId);
                    up.setLong(3, next);
                    up.executeUpdate();
                }
            }
        }
    }

    private static ECoinShopModels.PurchaseResult findPurchaseResult(Connection c, UUID request, UUID player) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id,player_uuid,product_id,paid,state FROM ecoin_purchases WHERE request_id=?");){
            ECoinShopModels.PurchaseResult purchaseResult;
            block20: {
                UUID owner;
                ResultSet rs;
                block18: {
                    ECoinShopModels.PurchaseResult purchaseResult2;
                    block19: {
                        block16: {
                            ECoinShopModels.PurchaseResult purchaseResult3;
                            block17: {
                                ps.setString(1, request.toString());
                                rs = ps.executeQuery();
                                try {
                                    if (rs.next()) break block16;
                                    purchaseResult3 = null;
                                    if (rs == null) break block17;
                                }
                                catch (Throwable throwable) {
                                    if (rs != null) {
                                        try {
                                            rs.close();
                                        }
                                        catch (Throwable throwable2) {
                                            throwable.addSuppressed(throwable2);
                                        }
                                    }
                                    throw throwable;
                                }
                                rs.close();
                            }
                            return purchaseResult3;
                        }
                        owner = UUID.fromString(rs.getString(2));
                        if (owner.equals(player)) break block18;
                        purchaseResult2 = ECoinShopRepository.rejected(request, "REQUEST_CONFLICT", "Request UUID apartine altei achizitii", rs.getLong(3), 0L);
                        if (rs == null) break block19;
                        rs.close();
                    }
                    return purchaseResult2;
                }
                long balance = ECoinShopRepository.readBalance(c, owner);
                String state = rs.getString("state");
                String code = "PENDING_DELIVERY".equals(state) ? "REPLAY" : "REPLAY_DELIVERED";
                purchaseResult = new ECoinShopModels.PurchaseResult(request, true, code, "Rezultat idempotent", rs.getLong(1), balance, rs.getLong(3), 0L);
                if (rs == null) break block20;
                rs.close();
            }
            return purchaseResult;
        }
    }

    private static ECoinShopModels.PurchaseResult rejected(UUID request, String code, String message, long product, long revision) {
        return new ECoinShopModels.PurchaseResult(request, false, code, message, 0L, 0L, product, revision);
    }

    private static int completedPurchaseCount(Connection c, UUID player, long product) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM ecoin_purchases WHERE player_uuid=? AND product_id=? AND refunded=0 AND state<>'FAILED_REFUNDED'");){
            int n;
            block12: {
                ps.setString(1, player.toString());
                ps.setLong(2, product);
                ResultSet rs = ps.executeQuery();
                try {
                    int n2 = n = rs.next() ? rs.getInt(1) : 0;
                    if (rs == null) break block12;
                }
                catch (Throwable throwable) {
                    if (rs != null) {
                        try {
                            rs.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                rs.close();
            }
            return n;
        }
    }

    private static boolean anyRewardDone(Connection c, long purchase) throws SQLException {
        return ECoinShopRepository.scalar(c, "SELECT COUNT(*) FROM ecoin_purchase_rewards WHERE purchase_id=? AND state='DONE'", purchase) > 0L;
    }

    private static PurchaseRow purchaseRow(Connection c, long id, UUID player) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT product_id,paid,state,stock_debited FROM ecoin_purchases WHERE id=? AND player_uuid=?");){
            PurchaseRow purchaseRow;
            block12: {
                ps.setLong(1, id);
                ps.setString(2, player.toString());
                ResultSet rs = ps.executeQuery();
                try {
                    PurchaseRow purchaseRow2 = purchaseRow = rs.next() ? new PurchaseRow(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getBoolean(4)) : null;
                    if (rs == null) break block12;
                }
                catch (Throwable throwable) {
                    if (rs != null) {
                        try {
                            rs.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                rs.close();
            }
            return purchaseRow;
        }
    }

    private static CompletableFuture<Void> updatePurchaseState(long id, String state, String error) {
        return DatabaseManager.queryAsync(c -> {
            Void void_;
            block8: {
                PreparedStatement ps = c.prepareStatement("UPDATE ecoin_purchases SET state=?,error=?,updated_at=? WHERE id=?");
                try {
                    ps.setString(1, state);
                    ps.setString(2, ECoinShopRepository.clean(error, 512));
                    ps.setLong(3, System.currentTimeMillis());
                    ps.setLong(4, id);
                    ps.executeUpdate();
                    void_ = null;
                    if (ps == null) break block8;
                }
                catch (Throwable throwable) {
                    try {
                        if (ps != null) {
                            try {
                                ps.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        throw ECoinShopRepository.failure(e);
                    }
                }
                ps.close();
            }
            return void_;
        });
    }

    private static void ensureAccount(Connection c, UUID player, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT OR IGNORE INTO ecoin_accounts(player_uuid,balance,updated_at) VALUES(?,0,?)");){
            ps.setString(1, player.toString());
            ps.setLong(2, now);
            ps.executeUpdate();
        }
    }

    private static long readBalance(Connection c, UUID player) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT balance FROM ecoin_accounts WHERE player_uuid=?");){
            ps.setString(1, player.toString());
            try (ResultSet rs = ps.executeQuery();){
                if (rs.next()) {
                    long l = rs.getLong(1);
                    return l;
                }
                throw new SQLException("Missing account");
            }
        }
    }

    private static void insertLedger(Connection c, UUID player, long delta, long result, String source, String actor, String reason, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO ecoin_ledger(player_uuid,delta,resulting_balance,source,actor,reason,created_at) VALUES(?,?,?,?,?,?,?)");){
            ps.setString(1, player.toString());
            ps.setLong(2, delta);
            ps.setLong(3, result);
            ps.setString(4, source);
            ps.setString(5, ECoinShopRepository.clean(actor, 80));
            ps.setString(6, reason);
            ps.setLong(7, now);
            ECoinShopRepository.requireOne(ps.executeUpdate(), "Ledger insert failed");
        }
    }

    private static void audit(Connection c, String actor, String action, String target, String reason, String detail) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO ecoin_admin_audit(actor,action,target,reason,detail,created_at) VALUES(?,?,?,?,?,?)");){
            ps.setString(1, ECoinShopRepository.clean(actor, 80));
            ps.setString(2, action);
            ps.setString(3, target);
            ps.setString(4, reason);
            ps.setString(5, ECoinShopRepository.clean(detail, 512));
            ps.setLong(6, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    private static long scalar(Connection c, String sql, Long argument) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql);){
            long l;
            block13: {
                if (argument != null) {
                    ps.setLong(1, argument);
                }
                ResultSet rs = ps.executeQuery();
                try {
                    long l2 = l = rs.next() ? rs.getLong(1) : 0L;
                    if (rs == null) break block13;
                }
                catch (Throwable throwable) {
                    if (rs != null) {
                        try {
                            rs.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                rs.close();
            }
            return l;
        }
    }

    private static long generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys();){
            if (rs.next()) {
                long l = rs.getLong(1);
                return l;
            }
        }
        throw new SQLException("Missing generated key");
    }

    private static void requireOne(int count, String message) throws SQLException {
        if (count != 1) {
            throw new SQLException(message + " (rows=" + count + ")");
        }
    }

    private static String required(String value, int max) {
        String s = ECoinShopRepository.clean(value, max).trim();
        if (s.isEmpty()) {
            throw new IllegalArgumentException("Required value");
        }
        return s;
    }

    private static String clean(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, E fallback) {
        try {
            return Enum.valueOf(type, value);
        }
        catch (Exception ignored) {
            return fallback;
        }
    }

    private static RuntimeException failure(Throwable e) {
        RuntimeException runtimeException;
        if (e instanceof RuntimeException) {
            RuntimeException r = (RuntimeException)e;
            runtimeException = r;
        } else {
            runtimeException = new IllegalStateException(e);
        }
        return runtimeException;
    }

    private static <T> T inTransaction(Connection c, SqlWork<T> work) {
        T t;
        boolean old = true;
        try {
            old = c.getAutoCommit();
            c.setAutoCommit(false);
            T out = work.run(c);
            c.commit();
            t = out;
        }
        catch (Exception e) {
            try {
                c.rollback();
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            throw ECoinShopRepository.failure(e);
        }
        finally {
            try {
                c.setAutoCommit(old);
            }
            catch (SQLException sQLException) {}
        }
        return t;
    }

    public static byte[] writeTag(CompoundTag tag) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            NbtIo.writeCompressed((CompoundTag)tag, (OutputStream)out);
            byte[] bytes = out.toByteArray();
            if (bytes.length > 0x100000) {
                throw new IllegalArgumentException("NBT too large");
            }
            return bytes;
        }
        catch (Exception e) {
            throw ECoinShopRepository.failure(e);
        }
    }

    public static CompoundTag readTag(byte[] bytes) {
        if (bytes == null || bytes.length > 0x100000) {
            throw new IllegalArgumentException("Invalid NBT size");
        }
        try {
            return NbtIo.readCompressed((InputStream)new ByteArrayInputStream(bytes));
        }
        catch (Exception e) {
            throw ECoinShopRepository.failure(e);
        }
    }

    public record VehicleTemplate(String entityType, CompoundTag tag) {
    }

    private record PurchaseRow(long productId, long paid, String state, boolean stockDebited) {
    }

    @FunctionalInterface
    private static interface SqlWork<T> {
        public T run(Connection var1) throws Exception;
    }
}
