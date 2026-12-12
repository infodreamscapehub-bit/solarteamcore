package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.core.db.SQLDialectHelper;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class PescarDatabase {
    public static CompletableFuture<JobDatabase.PescarProgress> getPescarProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, unpaid_fish, unpaid_money, unpaid_xp, total_money FROM ejobs_pescar_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.PescarProgress(1, 0, 0, 0.0, 0, 0.0);
                    JobDatabase.PescarProgress pescarProgress = new JobDatabase.PescarProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("unpaid_fish"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"));
                    return pescarProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch pescar progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> savePescarProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_pescar_progress (uuid, level, xp, unpaid_fish, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, 0, 0.0, 0, 0.0) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_fish = 0");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, level);
                pstmt.setInt(5, xp);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pescar progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePescarProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedFish) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_pescar_progress (uuid, level, xp, unpaid_fish, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, 0, 0.0, 0, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_fish = 0, total_money = total_money + ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setDouble(4, claimedMoney);
                pstmt.setInt(5, level);
                pstmt.setInt(6, xp);
                pstmt.setDouble(7, claimedMoney);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pescar progress after claim for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateLevelAndXp(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_pescar_progress (uuid, level, xp, unpaid_fish, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, 0, 0.0, 0, 0.0) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, level);
                pstmt.setInt(5, xp);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update pescar level and xp for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePescarProgress(UUID uuid, int level, int xp, int fish, double money, int unpaidXp, double totalMoney) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_pescar_progress (uuid, level, xp, unpaid_fish, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_fish = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, fish);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, unpaidXp);
                pstmt.setDouble(7, totalMoney);
                pstmt.setInt(8, level);
                pstmt.setInt(9, xp);
                pstmt.setInt(10, fish);
                pstmt.setDouble(11, money);
                pstmt.setInt(12, unpaidXp);
                pstmt.setDouble(13, totalMoney);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pescar progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementPescarStats(UUID uuid, int fish, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_pescar_progress (uuid, level, xp, unpaid_fish, unpaid_money, unpaid_xp, total_money) VALUES (?, 1, 0, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET unpaid_fish = unpaid_fish + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, fish);
                pstmt.setDouble(3, money);
                pstmt.setInt(4, xp);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, fish);
                pstmt.setDouble(7, money);
                pstmt.setInt(8, xp);
                pstmt.setDouble(9, money);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to increment pescar stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetPescarUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pescar_progress SET unpaid_money = 0.0, unpaid_xp = 0, unpaid_fish = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset pescar unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackPescarPayout(UUID uuid, double money, int xp, int unpaidFish) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pescar_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_fish = unpaid_fish + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, unpaidFish);
                pstmt.setString(4, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback pescar payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.PescarZoneData>> loadPescarZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.PescarZoneData> list = new ArrayList<JobDatabase.PescarZoneData>();
            String sql = "SELECT name, world, x1, y1, z1, x2, y2, z2 FROM ejobs_pescar_zones";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.PescarZoneData(rs.getString("name"), rs.getString("world"), rs.getInt("x1"), rs.getInt("y1"), rs.getInt("z1"), rs.getInt("x2"), rs.getInt("y2"), rs.getInt("z2")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load pescar zones", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePescarZone(JobDatabase.PescarZoneData zone) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_pescar_zones (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, zone.name);
                pstmt.setString(2, zone.world);
                pstmt.setInt(3, zone.x1);
                pstmt.setInt(4, zone.y1);
                pstmt.setInt(5, zone.z1);
                pstmt.setInt(6, zone.x2);
                pstmt.setInt(7, zone.y2);
                pstmt.setInt(8, zone.z2);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pescar zone " + zone.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deletePescarZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_pescar_zones WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete pescar zone " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.StationData>> loadPescarStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.StationData> list = new ArrayList<JobDatabase.StationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_pescar_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.StationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load pescar stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePescarStation(JobDatabase.StationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_pescar_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, station.name);
                pstmt.setString(2, station.type);
                pstmt.setString(3, station.world);
                pstmt.setDouble(4, station.x);
                pstmt.setDouble(5, station.y);
                pstmt.setDouble(6, station.z);
                pstmt.setFloat(7, station.yaw);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pescar station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deletePescarStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_pescar_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete pescar station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.PescarDropData>> loadPescarZoneDrops(String zoneName) {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.PescarDropData> list = new ArrayList<JobDatabase.PescarDropData>();
            String sql = "SELECT item_id, weight, min_qty, max_qty FROM ejobs_pescar_zone_drops WHERE zone_name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, zoneName);
                try (ResultSet rs = pstmt.executeQuery();){
                    while (rs.next()) {
                        list.add(new JobDatabase.PescarDropData(zoneName, rs.getString("item_id"), rs.getInt("weight"), rs.getInt("min_qty"), rs.getInt("max_qty")));
                    }
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load pescar drops for zone " + zoneName, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePescarZoneDrop(String zoneName, String itemId, int weight, int minQty, int maxQty) {
        return DatabaseManager.queryAsync(conn -> {
            String sqlDel = "DELETE FROM ejobs_pescar_zone_drops WHERE zone_name = ? AND item_id = ?";
            String sqlIns = "INSERT INTO ejobs_pescar_zone_drops (zone_name, item_id, weight, min_qty, max_qty) VALUES (?, ?, ?, ?, ?)";
            try {
                conn.setAutoCommit(false);
                try (PreparedStatement pstmtDel = conn.prepareStatement(sqlDel);){
                    pstmtDel.setString(1, zoneName);
                    pstmtDel.setString(2, itemId);
                    pstmtDel.executeUpdate();
                }
                try (PreparedStatement pstmtIns = conn.prepareStatement(sqlIns);){
                    pstmtIns.setString(1, zoneName);
                    pstmtIns.setString(2, itemId);
                    pstmtIns.setInt(3, weight);
                    pstmtIns.setInt(4, minQty);
                    pstmtIns.setInt(5, maxQty);
                    pstmtIns.executeUpdate();
                }
                conn.commit();
            }
            catch (SQLException e) {
                try {
                    conn.rollback();
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                EJobs.LOGGER.error("Failed to save pescar drop " + itemId + " for zone " + zoneName, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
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

    public static CompletableFuture<Void> deletePescarZoneDrop(String zoneName, String itemId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_pescar_zone_drops WHERE zone_name = ? AND item_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, zoneName);
                pstmt.setString(2, itemId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete pescar drop " + itemId + " from zone " + zoneName, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
