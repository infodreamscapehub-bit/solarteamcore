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

public class PizzaChefDatabase {
    public static CompletableFuture<JobDatabase.PizzaChefProgress> getPizzaChefProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, delivered_pizzas, unpaid_money, unpaid_xp, total_money, unpaid_delivered, stock_dough, stock_sauce, stock_cheese, stock_toppings, upgrade_engine, upgrade_thermal, upgrade_neon FROM ejobs_pizzachef_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.PizzaChefProgress(1, 0, 0, 0.0, 0, 0.0, 0, 10, 10, 10, 10, 0, 0, 0);
                    JobDatabase.PizzaChefProgress pizzaChefProgress = new JobDatabase.PizzaChefProgress(rs.getInt("level"), rs.getInt("xp"), rs.getInt("delivered_pizzas"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"), rs.getInt("unpaid_delivered"), rs.getInt("stock_dough"), rs.getInt("stock_sauce"), rs.getInt("stock_cheese"), rs.getInt("stock_toppings"), rs.getInt("upgrade_engine"), rs.getInt("upgrade_thermal"), rs.getInt("upgrade_neon"));
                    return pizzaChefProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch pizzachef progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> savePizzaChefProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pizzachef_progress SET level = ?, xp = ?, unpaid_money = 0.0, unpaid_xp = 0, unpaid_delivered = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pizzachef progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePizzaChefProgressAfterClaim(UUID uuid, int level, int xp, double claimedMoney, int claimedXp, int claimedDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pizzachef_progress SET level = ?, xp = ?, unpaid_money = unpaid_money - ?, unpaid_xp = unpaid_xp - ?, unpaid_delivered = unpaid_delivered - ? WHERE uuid = ?";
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
                EJobs.LOGGER.error("Failed to save pizzachef progress after claim for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updateLevelAndXp(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pizzachef_progress SET level = ?, xp = ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, level);
                pstmt.setInt(2, xp);
                pstmt.setString(3, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update pizzachef level and xp for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePizzaChefProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_pizzachef_progress (uuid, level, xp, delivered_pizzas, unpaid_money, unpaid_xp, total_money, unpaid_delivered) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, delivered_pizzas = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?, unpaid_delivered = ?";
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
                EJobs.LOGGER.error("Failed to save pizzachef progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> savePizzaChefProgress(UUID uuid, int level, int xp, int delivered, double money, int unpaidXp, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_pizzachef_progress (uuid, level, xp, delivered_pizzas, unpaid_money, unpaid_xp, total_money, unpaid_delivered, stock_dough, stock_sauce, stock_cheese, stock_toppings, upgrade_engine, upgrade_thermal, upgrade_neon) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, delivered_pizzas = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?, unpaid_delivered = ?, stock_dough = ?, stock_sauce = ?, stock_cheese = ?, stock_toppings = ?, upgrade_engine = ?, upgrade_thermal = ?, upgrade_neon = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, delivered);
                pstmt.setDouble(5, money);
                pstmt.setInt(6, unpaidXp);
                pstmt.setDouble(7, totalMoney);
                pstmt.setInt(8, unpaidDelivered);
                pstmt.setInt(9, stockDough);
                pstmt.setInt(10, stockSauce);
                pstmt.setInt(11, stockCheese);
                pstmt.setInt(12, stockToppings);
                pstmt.setInt(13, upgradeEngine);
                pstmt.setInt(14, upgradeThermal);
                pstmt.setInt(15, upgradeNeon);
                pstmt.setInt(16, level);
                pstmt.setInt(17, xp);
                pstmt.setInt(18, delivered);
                pstmt.setDouble(19, money);
                pstmt.setInt(20, unpaidXp);
                pstmt.setDouble(21, totalMoney);
                pstmt.setInt(22, unpaidDelivered);
                pstmt.setInt(23, stockDough);
                pstmt.setInt(24, stockSauce);
                pstmt.setInt(25, stockCheese);
                pstmt.setInt(26, stockToppings);
                pstmt.setInt(27, upgradeEngine);
                pstmt.setInt(28, upgradeThermal);
                pstmt.setInt(29, upgradeNeon);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save pizzachef progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> updatePizzaChefStock(UUID uuid, int dough, int sauce, int cheese, int toppings) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pizzachef_progress SET stock_dough = ?, stock_sauce = ?, stock_cheese = ?, stock_toppings = ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, dough);
                pstmt.setInt(2, sauce);
                pstmt.setInt(3, cheese);
                pstmt.setInt(4, toppings);
                pstmt.setString(5, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to update pizzachef stock for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> buyPizzaChefUpgrade(UUID uuid, String upgradeType, int levelValue) {
        return DatabaseManager.queryAsync(conn -> {
            String colName = "upgrade_" + upgradeType.toLowerCase();
            if (colName.equals("upgrade_engine") || colName.equals("upgrade_thermal") || colName.equals("upgrade_neon")) {
                String sql = "UPDATE ejobs_pizzachef_progress SET " + colName + " = ? WHERE uuid = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                    pstmt.setInt(1, levelValue);
                    pstmt.setString(2, uuid.toString());
                    pstmt.executeUpdate();
                }
                catch (SQLException e) {
                    EJobs.LOGGER.error("Failed to buy pizzachef upgrade for " + String.valueOf(uuid), (Throwable)e);
                    throw new RuntimeException("Database error occurred", e);
                }
            }
            return null;
        });
    }

    public static CompletableFuture<Void> incrementPizzaChefStats(UUID uuid, int delivered, double money, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_pizzachef_progress (uuid, level, xp, delivered_pizzas, unpaid_money, unpaid_xp, total_money, unpaid_delivered) VALUES (?, 1, 0, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET delivered_pizzas = delivered_pizzas + ?, unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?, unpaid_delivered = unpaid_delivered + ?";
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
                EJobs.LOGGER.error("Failed to increment pizzachef stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> resetPizzaChefUnpaidStats(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pizzachef_progress SET unpaid_money = 0.0, unpaid_xp = 0, unpaid_delivered = 0 WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to reset pizzachef unpaid stats for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackPizzaChefPayout(UUID uuid, double money, int xp, int unpaidDelivered) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_pizzachef_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_delivered = unpaid_delivered + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, unpaidDelivered);
                pstmt.setString(4, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback pizzachef payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.PizzaChefDestinationData>> loadPizzaChefDestinations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.PizzaChefDestinationData> list = new ArrayList<JobDatabase.PizzaChefDestinationData>();
            String sql = "SELECT name, world, x, y, z, radius FROM ejobs_pizzachef_destinations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.PizzaChefDestinationData(rs.getString("name"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getDouble("radius")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load pizzachef destinations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePizzaChefDestination(JobDatabase.PizzaChefDestinationData dest) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_pizzachef_destinations (name, world, x, y, z, radius) VALUES (?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save pizzachef destination " + dest.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deletePizzaChefDestination(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_pizzachef_destinations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete pizzachef destination " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.PizzaChefStationData>> loadPizzaChefStations() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.PizzaChefStationData> list = new ArrayList<JobDatabase.PizzaChefStationData>();
            String sql = "SELECT name, type, world, x, y, z, yaw FROM ejobs_pizzachef_stations";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    list.add(new JobDatabase.PizzaChefStationData(rs.getString("name"), rs.getString("type"), rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw")));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load pizzachef stations", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> savePizzaChefStation(JobDatabase.PizzaChefStationData station) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR REPLACE INTO ejobs_pizzachef_stations (name, type, world, x, y, z, yaw) VALUES (?, ?, ?, ?, ?, ?, ?)";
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
                EJobs.LOGGER.error("Failed to save pizzachef station " + station.name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deletePizzaChefStation(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_pizzachef_stations WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete pizzachef station " + name, (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
