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

public class CourierDatabase {
    public static CompletableFuture<JobDatabase.CourierProgress> getCourierProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, delivered_packages, unpaid_money, unpaid_xp, total_money, unpaid_delivered FROM ejobs_courier_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.CourierProgress(1, 0, 0, 0.0, 0, 0.0, 0);
                    JobDatabase.CourierProgress courierProgress = new JobDatabase.CourierProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("delivered_packages"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"), rs.getInt("unpaid_delivered"));
                    return courierProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch courier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> saveCourierProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_courier_progress SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_delivered = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save courier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> saveCourierProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_courier_progress SET level = ?, xp = ?, unpaid_money = unpaid_money - ?, unpaid_xp = unpaid_xp - ?, unpaid_delivered = unpaid_delivered - ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setDouble(3, claimedMoney);
                pstmt.setInt(4, claimedXp);
                pstmt.setInt(5, claimedDelivered);
                pstmt.setString(6, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save courier progress after claim for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateLevelAndXp(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_courier_progress SET level = ?, xp = ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update courier level and xp for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> saveCourierProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_courier_progress (uuid, level, xp, delivered_packages, unpaid_money, unpaid_xp, total_money, unpaid_delivered) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, delivered_packages = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?, unpaid_delivered = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, delivered);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, unpaidXp);
                pstmt.setDouble(7, totalMoney);
                pstmt.setInt(8, unpaidDelivered);
                pstmt.setInt(9, level);
                pstmt.setInt(10, xp);
                pstmt.setInt(11, delivered);
                pstmt.setDouble(12, money);
                pstmt.setInt(13, unpaidXp);
                pstmt.setDouble(14, totalMoney);
                pstmt.setInt(15, unpaidDelivered);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save courier progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementCourierStats(UUID uuid, int delivered, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_courier_progress (uuid, level, xp, delivered_packages, unpaid_money, unpaid_xp, total_money, unpaid_delivered) VALUES (?, 1, 0, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET delivered_packages = delivered_packages + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?, unpaid_delivered = unpaid_delivered + ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, delivered);
                pstmt.setDouble(3, money);
                pstmt.setInt(4, xp);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, delivered);
                pstmt.setInt(7, delivered);
                pstmt.setDouble(8, money);
                pstmt.setInt(9, xp);
                pstmt.setDouble(10, money);
                pstmt.setInt(11, delivered);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to increment courier stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetCourierUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_courier_progress SET unpaid_money = 0.0, unpaid_xp = 0, unpaid_delivered = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset courier unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackCourierPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_courier_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_delivered = unpaid_delivered + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, unpaidDelivered);
                pstmt.setString(4, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback courier payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.CourierDestinationData>> loadCourierDestinations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.CourierDestinationData> list = new ArrayList<JobDatabase.CourierDestinationData>();
            String sql = "SELECT name, world, x, y, z, radius FROM ejobs_courier_destinations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.CourierDestinationData(rs.getString("name"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getDouble("radius")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load courier destinations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveCourierDestination(JobDatabase.CourierDestinationData dest) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_courier_destinations (name, world, x, y, z, radius) VALUES (?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save courier destination " + dest.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteCourierDestination(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_courier_destinations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete courier destination " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.CourierChestData>> loadCourierChests() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.CourierChestData> list = new ArrayList<JobDatabase.CourierChestData>();
            String sql = "SELECT name, world, x, y, z FROM ejobs_courier_chests";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.CourierChestData(rs.getString("name"), rs.getString("world"), rs.getInt("x"), rs.getInt("y"), rs.getInt("z")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load courier chests", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveCourierChest(JobDatabase.CourierChestData chest) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_courier_chests (name, world, x, y, z) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, chest.name);
                pstmt.setString(2, chest.world);
                pstmt.setInt(3, chest.x);
                pstmt.setInt(4, chest.y);
                pstmt.setInt(5, chest.z);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save courier chest " + chest.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteCourierChest(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_courier_chests WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete courier chest " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.CourierStationData>> loadCourierStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.CourierStationData> list = new ArrayList<JobDatabase.CourierStationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_courier_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.CourierStationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load courier stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveCourierStation(JobDatabase.CourierStationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_courier_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save courier station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteCourierStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_courier_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete courier station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
