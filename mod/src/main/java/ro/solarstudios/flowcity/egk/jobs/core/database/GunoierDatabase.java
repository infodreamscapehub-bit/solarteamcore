package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class GunoierDatabase {
    public static CompletableFuture<JobDatabase.GunoierProgress> getGunoierProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, delivered_bags, unpaid_money, unpaid_xp, total_money, unpaid_delivered, unpaid_night_delivered FROM ejobs_gunoier_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.GunoierProgress(1, 0, 0, 0.0, 0, 0.0, 0, 0);
                    JobDatabase.GunoierProgress gunoierProgress = new JobDatabase.GunoierProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("delivered_bags"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"), rs.getInt("unpaid_delivered"), rs.getInt("unpaid_night_delivered"));
                    return gunoierProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch gunoier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> saveGunoierProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_gunoier_progress SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_delivered = 0, unpaid_night_delivered = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save gunoier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> saveGunoierProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered, int claimedNightDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_gunoier_progress SET level = ?, xp = ?, unpaid_money = unpaid_money - ?, unpaid_xp = unpaid_xp - ?, unpaid_delivered = unpaid_delivered - ?, unpaid_night_delivered = unpaid_night_delivered - ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setDouble(3, claimedMoney);
                pstmt.setInt(4, claimedXp);
                pstmt.setInt(5, claimedDelivered);
                pstmt.setInt(6, claimedNightDelivered);
                pstmt.setString(7, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save gunoier progress after claim for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackGunoierPayout(UUID uuid, int prevLevel, int prevXp, double claimedMoney, int claimedXp, int claimedDelivered, int claimedNightDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_gunoier_progress SET level = ?, xp = ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_delivered = unpaid_delivered + ?, unpaid_night_delivered = unpaid_night_delivered + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, prevLevel);
                pstmt.setInt(2, prevXp);
                pstmt.setDouble(3, claimedMoney);
                pstmt.setInt(4, claimedXp);
                pstmt.setInt(5, claimedDelivered);
                pstmt.setInt(6, claimedNightDelivered);
                pstmt.setString(7, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback gunoier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateLevelAndXp(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_gunoier_progress SET level = ?, xp = ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update gunoier level and xp for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> saveGunoierProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered, int unpaidNightDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_gunoier_progress (uuid, level, xp, delivered_bags, unpaid_money, unpaid_xp, total_money, unpaid_delivered, unpaid_night_delivered) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, delivered_bags = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?, unpaid_delivered = ?, unpaid_night_delivered = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, delivered);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, unpaidXp);
                pstmt.setDouble(7, totalMoney);
                pstmt.setInt(8, unpaidDelivered);
                pstmt.setInt(9, unpaidNightDelivered);
                pstmt.setInt(10, level);
                pstmt.setInt(11, xp);
                pstmt.setInt(12, delivered);
                pstmt.setDouble(13, money);
                pstmt.setInt(14, unpaidXp);
                pstmt.setDouble(15, totalMoney);
                pstmt.setInt(16, unpaidDelivered);
                pstmt.setInt(17, unpaidNightDelivered);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save gunoier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementGunoierStats(UUID uuid, int delivered, int nightDelivered, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_gunoier_progress (uuid, level, xp, delivered_bags, unpaid_money, unpaid_xp, total_money, unpaid_delivered, unpaid_night_delivered) VALUES (?, 1, 0, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET delivered_bags = delivered_bags + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?, unpaid_delivered = unpaid_delivered + ?, unpaid_night_delivered = unpaid_night_delivered + ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, delivered);
                pstmt.setDouble(3, money);
                pstmt.setInt(4, xp);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, delivered);
                pstmt.setInt(7, nightDelivered);
                pstmt.setInt(8, delivered);
                pstmt.setDouble(9, money);
                pstmt.setInt(10, xp);
                pstmt.setDouble(11, money);
                pstmt.setInt(12, delivered);
                pstmt.setInt(13, nightDelivered);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to increment gunoier stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetGunoierUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_gunoier_progress SET unpaid_money = 0.0, unpaid_xp = 0, unpaid_delivered = 0, unpaid_night_delivered = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset gunoier unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackGunoierPayout(UUID uuid, double money, int xp, int unpaidDelivered, int unpaidNightDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_gunoier_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_delivered = unpaid_delivered + ?, unpaid_night_delivered = unpaid_night_delivered + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, unpaidDelivered);
                pstmt.setInt(4, unpaidNightDelivered);
                pstmt.setString(5, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback gunoier payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.GunoierDestinationData>> loadGunoierDestinations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.GunoierDestinationData> list = new ArrayList<JobDatabase.GunoierDestinationData>();
            String sql = "SELECT name, world, x, y, z, radius FROM ejobs_gunoier_destinations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.GunoierDestinationData(rs.getString("name"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getDouble("radius")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load gunoier destinations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveGunoierDestination(JobDatabase.GunoierDestinationData dest) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_gunoier_destinations (name, world, x, y, z, radius) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, dest.name);
                pstmt.setString(2, dest.world);
                pstmt.setDouble(3, dest.x);
                pstmt.setDouble(4, dest.y);
                pstmt.setDouble(5, dest.z);
                pstmt.setDouble(6, dest.radius);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save gunoier destination " + dest.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteGunoierDestination(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_gunoier_destinations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete gunoier destination " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.GunoierStationData>> loadGunoierStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.GunoierStationData> list = new ArrayList<JobDatabase.GunoierStationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_gunoier_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.GunoierStationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load gunoier stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveGunoierStation(JobDatabase.GunoierStationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_gunoier_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save gunoier station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteGunoierStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_gunoier_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete gunoier station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
