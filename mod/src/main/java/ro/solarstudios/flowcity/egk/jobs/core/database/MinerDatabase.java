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

public class MinerDatabase {
    public static CompletableFuture<JobDatabase.MinerProgress> getMinerProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, unpaid_logs, unpaid_money, unpaid_xp, total_money FROM ejobs_miner_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.MinerProgress(1, 0, 0, 0.0, 0, 0.0);
                    JobDatabase.MinerProgress minerProgress = new JobDatabase.MinerProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("unpaid_logs"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"));
                    return minerProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch miner progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> saveMinerProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_miner_progress SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_logs = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save miner progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> saveMinerProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedLogs) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_miner_progress SET level = ?, xp = ?, unpaid_money = unpaid_money - ?, unpaid_xp = unpaid_xp - ?, unpaid_logs = unpaid_logs - ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setDouble(3, claimedMoney);
                pstmt.setInt(4, claimedXp);
                pstmt.setInt(5, claimedLogs);
                pstmt.setString(6, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save miner progress after claim for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateLevelAndXp(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_miner_progress SET level = ?, xp = ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update miner level and xp for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> saveMinerProgress(UUID uuid, int level, int xp, int logs, double money, int unpaidXp, double totalMoney) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_miner_progress (uuid, level, xp, unpaid_logs, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_logs = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, logs);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, unpaidXp);
                pstmt.setDouble(7, totalMoney);
                pstmt.setInt(8, level);
                pstmt.setInt(9, xp);
                pstmt.setInt(10, logs);
                pstmt.setDouble(11, money);
                pstmt.setInt(12, unpaidXp);
                pstmt.setDouble(13, totalMoney);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save miner progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementMinerStats(UUID uuid, int logs, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_miner_progress (uuid, level, xp, unpaid_logs, unpaid_money, unpaid_xp, total_money) VALUES (?, 1, 0, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET unpaid_logs = unpaid_logs + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, logs);
                pstmt.setDouble(3, money);
                pstmt.setInt(4, xp);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, logs);
                pstmt.setDouble(7, money);
                pstmt.setInt(8, xp);
                pstmt.setDouble(9, money);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to increment miner stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetMinerUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_miner_progress SET unpaid_money = 0.0, unpaid_xp = 0, unpaid_logs = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset miner unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackMinerPayout(UUID uuid, double money, int xp, int unpaidLogs) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_miner_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_logs = unpaid_logs + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, unpaidLogs);
                pstmt.setString(4, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback miner payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.MinerZoneData>> loadMinerZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.MinerZoneData> list = new ArrayList<JobDatabase.MinerZoneData>();
            String sql = "SELECT name, world, x1, y1, z1, x2, y2, z2 FROM ejobs_miner_zones";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.MinerZoneData(rs.getString("name"), rs.getString("world"), rs.getInt("x1"), rs.getInt("y1"), rs.getInt("z1"), rs.getInt("x2"), rs.getInt("y2"), rs.getInt("z2")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load miner zones", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveMinerZone(JobDatabase.MinerZoneData zone) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT OR REPLACE INTO ejobs_miner_zones (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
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
                EJobs.LOGGER.error("Failed to save miner zone " + zone.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteMinerZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_miner_zones WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete miner zone " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.StationData>> loadMinerStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.StationData> list = new ArrayList<JobDatabase.StationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_miner_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.StationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load miner stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveMinerStation(JobDatabase.StationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT OR REPLACE INTO ejobs_miner_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)");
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
                EJobs.LOGGER.error("Failed to save miner station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteMinerStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_miner_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete miner station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<String>> loadAllowedOreTypes() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<String> list = new ArrayList<String>();
            String sql = "SELECT block_id FROM ejobs_miner_allowed_wood";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(rs.getString("block_id"));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load miner allowed ore types", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveAllowedOreType(String blockId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT OR REPLACE INTO ejobs_miner_allowed_wood (block_id) VALUES (?)");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, blockId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save miner allowed ore type " + blockId, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteAllowedOreType(String blockId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_miner_allowed_wood WHERE block_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, blockId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete miner allowed ore type " + blockId, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    @Deprecated
    public static CompletableFuture<List<String>> loadAllowedWoodTypes() {
        return MinerDatabase.loadAllowedOreTypes();
    }

    @Deprecated
    public static CompletableFuture<Void> saveAllowedWoodType(String blockId) {
        return MinerDatabase.saveAllowedOreType(blockId);
    }

    @Deprecated
    public static CompletableFuture<Void> deleteAllowedWoodType(String blockId) {
        return MinerDatabase.deleteAllowedOreType(blockId);
    }
}
