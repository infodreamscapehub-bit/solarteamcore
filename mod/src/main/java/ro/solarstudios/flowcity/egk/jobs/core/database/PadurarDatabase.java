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

public class PadurarDatabase {
    public static CompletableFuture<JobDatabase.PadurarProgress> getPadurarProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, unpaid_logs, unpaid_money, unpaid_xp, total_money FROM ejobs_padurar_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.PadurarProgress(1, 0, 0, 0.0, 0, 0.0);
                    JobDatabase.PadurarProgress padurarProgress = new JobDatabase.PadurarProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("unpaid_logs"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"));
                    return padurarProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch padurar progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> savePadurarProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_padurar_progress SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_logs = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save padurar progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePadurarProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedLogs) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_padurar_progress SET level = ?, xp = ?, unpaid_money = unpaid_money - ?, unpaid_xp = unpaid_xp - ?, unpaid_logs = unpaid_logs - ? WHERE uuid = ?";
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
                EJobs.LOGGER.error("Failed to save padurar progress after claim for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateLevelAndXp(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_padurar_progress SET level = ?, xp = ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update padurar level and xp for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePadurarProgress(UUID uuid, int level, int xp, int logs, double money, int unpaidXp, double totalMoney) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_padurar_progress (uuid, level, xp, unpaid_logs, unpaid_money, unpaid_xp, total_money) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_logs = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?");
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
                EJobs.LOGGER.error("Failed to save padurar progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementPadurarStats(UUID uuid, int logs, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT INTO ejobs_padurar_progress (uuid, level, xp, unpaid_logs, unpaid_money, unpaid_xp, total_money) VALUES (?, 1, 0, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET unpaid_logs = unpaid_logs + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?");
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
                EJobs.LOGGER.error("Failed to increment padurar stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetPadurarUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_padurar_progress SET unpaid_money = 0.0, unpaid_xp = 0, unpaid_logs = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset padurar unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackPadurarPayout(UUID uuid, double money, int xp, int unpaidLogs) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_padurar_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_logs = unpaid_logs + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, unpaidLogs);
                pstmt.setString(4, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback padurar payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.PadurarZoneData>> loadPadurarZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.PadurarZoneData> list = new ArrayList<JobDatabase.PadurarZoneData>();
            String sql = "SELECT name, world, x1, y1, z1, x2, y2, z2 FROM ejobs_padurar_zones";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.PadurarZoneData(rs.getString("name"), rs.getString("world"), rs.getInt("x1"), rs.getInt("y1"), rs.getInt("z1"), rs.getInt("x2"), rs.getInt("y2"), rs.getInt("z2")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load padurar zones", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePadurarZone(JobDatabase.PadurarZoneData zone) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT OR REPLACE INTO ejobs_padurar_zones (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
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
                EJobs.LOGGER.error("Failed to save padurar zone " + zone.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deletePadurarZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_padurar_zones WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete padurar zone " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.StationData>> loadPadurarStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.StationData> list = new ArrayList<JobDatabase.StationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_padurar_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.StationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load padurar stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePadurarStation(JobDatabase.StationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT OR REPLACE INTO ejobs_padurar_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)");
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
                EJobs.LOGGER.error("Failed to save padurar station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deletePadurarStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_padurar_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete padurar station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<String>> loadAllowedWoodTypes() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<String> list = new ArrayList<String>();
            String sql = "SELECT block_id FROM ejobs_padurar_allowed_wood";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(rs.getString("block_id"));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load padurar allowed wood types", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveAllowedWoodType(String blockId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.format("INSERT OR REPLACE INTO ejobs_padurar_allowed_wood (block_id) VALUES (?)");
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, blockId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save padurar allowed wood type " + blockId, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteAllowedWoodType(String blockId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_padurar_allowed_wood WHERE block_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, blockId);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete padurar allowed wood type " + blockId, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
