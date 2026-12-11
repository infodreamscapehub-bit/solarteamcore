package ro.solarstudios.flowcity.egk.ecase.core.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.ecase.ECase;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;

public class CrateDatabase {
    public static CompletableFuture<Void> init() {
        return DatabaseManager.queryAsync(conn -> {
            try (Statement stmt = conn.createStatement();){
                stmt.execute("CREATE TABLE IF NOT EXISTS ecase_crates (id VARCHAR(64) PRIMARY KEY,display_name VARCHAR(128) NOT NULL,key_item VARCHAR(128) NOT NULL,particles VARCHAR(64) DEFAULT 'NONE',enabled INTEGER DEFAULT 1);");
                try {
                    stmt.execute("ALTER TABLE ecase_crates ADD COLUMN enabled INTEGER DEFAULT 1;");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                try {
                    stmt.execute("ALTER TABLE ecase_crates ADD COLUMN animation_type VARCHAR(64) DEFAULT 'CHEST_3D';");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                stmt.execute("CREATE TABLE IF NOT EXISTS ecase_rewards (id INTEGER PRIMARY KEY AUTOINCREMENT,crate_id VARCHAR(64) NOT NULL,item_nbt TEXT NOT NULL,weight DOUBLE NOT NULL,rarity VARCHAR(32) NOT NULL,height_offset DOUBLE DEFAULT 0.0,scale DOUBLE DEFAULT 1.0,win_command VARCHAR(512) DEFAULT '');");
                try {
                    stmt.execute("ALTER TABLE ecase_rewards ADD COLUMN height_offset DOUBLE DEFAULT 0.0;");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                try {
                    stmt.execute("ALTER TABLE ecase_rewards ADD COLUMN scale DOUBLE DEFAULT 1.0;");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                try {
                    stmt.execute("ALTER TABLE ecase_rewards ADD COLUMN win_command VARCHAR(512) DEFAULT '';");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                try {
                    stmt.execute("ALTER TABLE ecase_rewards ADD COLUMN stock INTEGER DEFAULT -1;");
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                stmt.execute("CREATE TABLE IF NOT EXISTS ecase_saved_items (id INTEGER PRIMARY KEY AUTOINCREMENT,item_nbt TEXT NOT NULL);");
                ECase.LOGGER.info("eCase database tables initialized.");
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to initialize eCase database tables", (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<Crate>> loadCrates() {
        return DatabaseManager.queryAsync(CrateDatabase::lambda$loadCrates$1);
    }

    public static CompletableFuture<Void> saveCrate(Crate crate) {
        return DatabaseManager.queryAsync(conn -> {
            try {
                conn.setAutoCommit(false);
                String sqlCrate = "INSERT OR REPLACE INTO ecase_crates (id, display_name, key_item, particles, enabled, animation_type) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlCrate);){
                    pstmt.setString(1, crate.getId());
                    pstmt.setString(2, crate.getDisplayName());
                    pstmt.setString(3, crate.getKeyItem());
                    pstmt.setString(4, crate.getParticles());
                    pstmt.setInt(5, crate.isEnabled() ? 1 : 0);
                    pstmt.setString(6, crate.getAnimationType());
                    pstmt.executeUpdate();
                }
                String sqlDelete = "DELETE FROM ecase_rewards WHERE crate_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlDelete);){
                    pstmt.setString(1, crate.getId());
                    pstmt.executeUpdate();
                }
                String sqlReward = "INSERT INTO ecase_rewards (crate_id, item_nbt, weight, rarity, height_offset, scale, win_command, stock) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlReward);){
                    for (CrateReward reward : crate.getRewards()) {
                        CompoundTag tag = new CompoundTag();
                        reward.getItemStack().save(tag);
                        String nbtStr = tag.toString();
                        pstmt.setString(1, crate.getId());
                        pstmt.setString(2, nbtStr);
                        pstmt.setDouble(3, reward.getWeight());
                        pstmt.setString(4, reward.getRarity());
                        pstmt.setDouble(5, reward.getHeightOffset());
                        pstmt.setDouble(6, reward.getScale());
                        pstmt.setString(7, reward.getWinCommand());
                        pstmt.setInt(8, reward.getStock());
                        pstmt.executeUpdate();
                    }
                }
                conn.commit();
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to save crate to DB: " + crate.getId(), (Throwable)e);
                try {
                    conn.rollback();
                }
                catch (SQLException ex) {
                    ECase.LOGGER.error("Failed to rollback transaction", (Throwable)ex);
                }
            }
            finally {
                try {
                    conn.setAutoCommit(true);
                }
                catch (SQLException sQLException) {}
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateRewardStock(int rewardId, int newStock) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ecase_rewards SET stock = ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, newStock);
                pstmt.setInt(2, rewardId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to update reward stock in DB for reward " + rewardId, (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteCrate(String crateId) {
        return DatabaseManager.queryAsync(conn -> {
            try {
                conn.setAutoCommit(false);
                String sqlCrate = "DELETE FROM ecase_crates WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlCrate);){
                    pstmt.setString(1, crateId);
                    pstmt.executeUpdate();
                }
                String sqlRewards = "DELETE FROM ecase_rewards WHERE crate_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlRewards);){
                    pstmt.setString(1, crateId);
                    pstmt.executeUpdate();
                }
                conn.commit();
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to delete crate: " + crateId, (Throwable)e);
                try {
                    conn.rollback();
                }
                catch (SQLException ex) {
                    ECase.LOGGER.error("Failed to rollback transaction", (Throwable)ex);
                }
            }
            finally {
                try {
                    conn.setAutoCommit(true);
                }
                catch (SQLException sQLException) {}
            }
            return null;
        });
    }

    public static CompletableFuture<List<SavedItem>> loadSavedItems() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<SavedItem> list = new ArrayList<SavedItem>();
            String sql = "SELECT id, item_nbt FROM ecase_saved_items";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql);){
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String nbtStr = rs.getString("item_nbt");
                    try {
                        CompoundTag tag = TagParser.parseTag((String)nbtStr);
                        ItemStack itemStack = ItemStack.of((CompoundTag)tag);
                        if (itemStack.isEmpty()) continue;
                        list.add(new SavedItem(id, itemStack));
                    }
                    catch (Exception e) {
                        ECase.LOGGER.error("Failed to parse item NBT for saved item: " + nbtStr, (Throwable)e);
                    }
                }
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to load saved items from DB", (Throwable)e);
            }
            return list;
        });
    }

    public static CompletableFuture<SavedItem> addSavedItem(ItemStack itemStack) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ecase_saved_items (item_nbt) VALUES (?)";
            CompoundTag tag = new CompoundTag();
            itemStack.save(tag);
            String nbtStr = tag.toString();
            try (PreparedStatement pstmt = conn.prepareStatement(sql, 1);){
                pstmt.setString(1, nbtStr);
                pstmt.executeUpdate();
                try (ResultSet keys = pstmt.getGeneratedKeys();){
                    if (keys.next()) {
                        int generatedId = keys.getInt(1);
                        SavedItem savedItem = new SavedItem(generatedId, itemStack.copy());
                        return savedItem;
                    }
                }
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to add saved item to DB", (Throwable)e);
            }
            return new SavedItem(-1, itemStack.copy());
        });
    }

    public static CompletableFuture<Void> deleteSavedItem(int id) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ecase_saved_items WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, id);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to delete saved item " + id + " from DB", (Throwable)e);
            }
            return null;
        });
    }

    /*
     * Unable to fully structure code
     */
    private static /* synthetic */ List lambda$loadCrates$1(Connection conn) {
        crates = new ArrayList<Crate>();
        sqlCrates = "SELECT id, display_name, key_item, particles, enabled, animation_type FROM ecase_crates";
        try {
            stmt = conn.createStatement();
            try {
                rs = stmt.executeQuery(sqlCrates);
                try {
                    while (rs.next()) {
                        id = rs.getString("id");
                        displayName = rs.getString("display_name");
                        keyItem = rs.getString("key_item");
                        particles = rs.getString("particles");
                        enabled = rs.getInt("enabled") != 0;
                        animationType = "CHEST_3D";
                        try {
                            animationType = rs.getString("animation_type");
                            if (animationType == null) {
                                animationType = "CHEST_3D";
                            }
                        }
                        catch (Exception var11_26) {
                            // empty catch block
                        }
                        crate = new Crate(id, displayName, keyItem, particles, enabled);
                        crate.setAnimationType(animationType);
                        crates.add(crate);
                    }
                }
                finally {
                    if (rs != null) {
                        rs.close();
                    }
                }
            }
            finally {
                if (stmt != null) {
                    stmt.close();
                }
            }
        }
        catch (SQLException e) {
            ECase.LOGGER.error("Failed to load crates from DB", (Throwable)e);
        }
        var3_3 = crates.iterator();
        block29: while (true) {
            if (!var3_3.hasNext()) {
                return crates;
            }
            crate = (Crate)var3_3.next();
            sqlRewards = "SELECT id, item_nbt, weight, rarity, height_offset, scale, win_command, stock FROM ecase_rewards WHERE crate_id = ?";
            try {
                pstmt = conn.prepareStatement(sqlRewards);
                try {
                    pstmt.setString(1, crate.getId());
                    rs = pstmt.executeQuery();
                    while (true) lbl-1000:
                    // 4 sources

                    {
                        if (!rs.next()) continue block29;
                        id = rs.getInt("id");
                        nbtStr = rs.getString("item_nbt");
                        weight = rs.getDouble("weight");
                        rarity = rs.getString("rarity");
                        heightOffset = rs.getDouble("height_offset");
                        scale = rs.getDouble("scale");
                        winCommand = rs.getString("win_command");
                        stock = rs.getInt("stock");
                        try {
                            tag = TagParser.parseTag((String)nbtStr);
                            itemStack = ItemStack.of((CompoundTag)tag);
                            if (itemStack.isEmpty()) ** GOTO lbl-1000
                            crate.addReward(new CrateReward(id, itemStack, weight, rarity, heightOffset, scale, winCommand, stock));
                        }
                        catch (Exception e) {
                            ECase.LOGGER.error("Failed to parse item NBT for reward: " + nbtStr, (Throwable)e);
                            continue;
                        }
                        break;
                    }
                    ** GOTO lbl-1000
                    finally {
                        if (rs == null) continue;
                        rs.close();
                        continue;
                    }
                }
                finally {
                    if (pstmt == null) continue;
                    pstmt.close();
                }
            }
            catch (SQLException e) {
                ECase.LOGGER.error("Failed to load rewards for crate: " + crate.getId(), (Throwable)e);
                continue;
            }
            break;
        }
    }
}
