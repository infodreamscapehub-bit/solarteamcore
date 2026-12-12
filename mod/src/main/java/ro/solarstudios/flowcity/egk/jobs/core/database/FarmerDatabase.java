package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class FarmerDatabase {
    public static CompletableFuture<JobDatabase.FarmerProgress> getProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, unpaid_planted, unpaid_fertilized, unpaid_harvested, unpaid_money, unpaid_xp FROM ejobs_farmer_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.FarmerProgress(1, 0, 0, 0, 0, 0.0, 0);
                    int level = rs.getInt("level");
                    int xp = rs.getInt("xp");
                    int planted = rs.getInt("unpaid_planted");
                    int fertilized = rs.getInt("unpaid_fertilized");
                    int harvested = rs.getInt("unpaid_harvested");
                    double money = rs.getDouble("unpaid_money");
                    int unpaidXp = rs.getInt("unpaid_xp");
                    JobDatabase.FarmerProgress farmerProgress = new JobDatabase.FarmerProgress(level, xp, planted, fertilized, harvested, money, unpaidXp);
                    return farmerProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch farmer progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> saveProgress(UUID uuid, int level, int xp, int planted, int fertilized, int harvested, double money, int unpaidXp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_farmer_progress (uuid, level, xp, unpaid_planted, unpaid_fertilized, unpaid_harvested, unpaid_money, unpaid_xp) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_planted = ?, unpaid_fertilized = ?, unpaid_harvested = ?, unpaid_money = ?, unpaid_xp = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, planted);
                pstmt.setInt(5, fertilized);
                pstmt.setInt(6, harvested);
                pstmt.setDouble(7, money);
                pstmt.setInt(8, unpaidXp);
                pstmt.setInt(9, level);
                pstmt.setInt(10, xp);
                pstmt.setInt(11, planted);
                pstmt.setInt(12, fertilized);
                pstmt.setInt(13, harvested);
                pstmt.setDouble(14, money);
                pstmt.setInt(15, unpaidXp);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementUnpaidStats(UUID uuid, int planted, int fertilized, int harvested, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_farmer_progress (uuid, level, xp, unpaid_planted, unpaid_fertilized, unpaid_harvested, unpaid_money, unpaid_xp) VALUES (?, 1, 0, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET unpaid_planted = unpaid_planted + ?, unpaid_fertilized = unpaid_fertilized + ?, unpaid_harvested = unpaid_harvested + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, planted);
                pstmt.setInt(3, fertilized);
                pstmt.setInt(4, harvested);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, xp);
                pstmt.setInt(7, planted);
                pstmt.setInt(8, fertilized);
                pstmt.setInt(9, harvested);
                pstmt.setDouble(10, money);
                pstmt.setInt(11, xp);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to increment unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_farmer_progress SET level = 1, xp = 0, unpaid_planted = 0, unpaid_fertilized = 0, unpaid_harvested = 0, unpaid_money = 0.0, unpaid_xp = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_farmer_progress SET unpaid_planted = 0, unpaid_fertilized = 0, unpaid_harvested = 0, unpaid_money = 0.0, unpaid_xp = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackFarmerPayout(UUID uuid, double money, int xp, int planted, int fertilized, int harvested) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_farmer_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_planted = unpaid_planted + ?, unpaid_fertilized = unpaid_fertilized + ?, unpaid_harvested = unpaid_harvested + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, planted);
                pstmt.setInt(4, fertilized);
                pstmt.setInt(5, harvested);
                pstmt.setString(6, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback farmer payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetAllProgress() {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_farmer_progress SET level = 1, xp = 0, unpaid_planted = 0, unpaid_fertilized = 0, unpaid_harvested = 0, unpaid_money = 0.0, unpaid_xp = 0";
            try (Statement stmt = conn.createStatement();){
                stmt.executeUpdate(sql);
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset all progress", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.FarmerLandData>> loadLands() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.FarmerLandData> list = new ArrayList<JobDatabase.FarmerLandData>();
            String sql = "SELECT name, world, x1, y1, z1, x2, y2, z2 FROM ejobs_farmer_lands";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.FarmerLandData(rs.getString("name"), rs.getString("world"), rs.getInt("x1"), rs.getInt("y1"), rs.getInt("z1"), rs.getInt("x2"), rs.getInt("y2"), rs.getInt("z2")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load lands", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveLand(JobDatabase.FarmerLandData land) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_farmer_lands (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, land.name);
                pstmt.setString(2, land.world);
                pstmt.setInt(3, land.x1);
                pstmt.setInt(4, land.y1);
                pstmt.setInt(5, land.z1);
                pstmt.setInt(6, land.x2);
                pstmt.setInt(7, land.y2);
                pstmt.setInt(8, land.z2);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save land " + land.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteLand(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_farmer_lands WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete land " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.StationData>> loadStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.StationData> list = new ArrayList<JobDatabase.StationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_farmer_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.StationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveStation(JobDatabase.StationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_farmer_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_farmer_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.SafetyZoneData>> loadSafetyZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.SafetyZoneData> list = new ArrayList<JobDatabase.SafetyZoneData>();
            String sql = "SELECT name, world, x1, y1, z1, x2, y2, z2 FROM ejobs_farmer_safety_zones";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.SafetyZoneData(rs.getString("name"), rs.getString("world"), rs.getInt("x1"), rs.getInt("y1"), rs.getInt("z1"), rs.getInt("x2"), rs.getInt("y2"), rs.getInt("z2")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load safety zones", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveSafetyZone(JobDatabase.SafetyZoneData zone) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_farmer_safety_zones (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save safety zone " + zone.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteSafetyZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_farmer_safety_zones WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete safety zone " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
