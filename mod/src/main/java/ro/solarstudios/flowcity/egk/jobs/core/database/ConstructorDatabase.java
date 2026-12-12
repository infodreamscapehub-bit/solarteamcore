package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.core.db.SQLDialectHelper;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class ConstructorDatabase {
    public static CompletableFuture<JobDatabase.ConstructorProgress> getConstructorProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks FROM ejobs_constructor_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.ConstructorProgress(1, 0, 0.0, 0, 0.0, 0, 0);
                    JobDatabase.ConstructorProgress constructorProgress = new JobDatabase.ConstructorProgress(rs.getInt("level"), rs.getInt("xp"), rs.getDouble("unpaid_money"), rs.getInt("unpaid_xp"), rs.getDouble("total_money"), rs.getInt("unpaid_tasks"), rs.getInt("total_tasks"));
                    return constructorProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch constructor progress for " + String.valueOf(uuid), (Throwable)e);
            }
            return new JobDatabase.ConstructorProgress(1, 0, 0.0, 0, 0.0, 0, 0);
        });
    }

    public static CompletableFuture<Void> saveConstructorProgress(UUID uuid, int level, int xp, double unpaidMoney, int unpaidXp, double totalMoney, int unpaidTasks, int totalTasks) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.isMySQL ? "INSERT INTO ejobs_constructor_progress (uuid, level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE level = VALUES(level), xp = VALUES(xp), unpaid_money = VALUES(unpaid_money), unpaid_xp = VALUES(unpaid_xp), total_money = VALUES(total_money), unpaid_tasks = VALUES(unpaid_tasks), total_tasks = VALUES(total_tasks)" : "INSERT INTO ejobs_constructor_progress (uuid, level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?, unpaid_money = ?, unpaid_xp = ?, total_money = ?, unpaid_tasks = ?, total_tasks = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setDouble(4, unpaidMoney);
                pstmt.setInt(5, unpaidXp);
                pstmt.setDouble(6, totalMoney);
                pstmt.setInt(7, unpaidTasks);
                pstmt.setInt(8, totalTasks);
                if (!SQLDialectHelper.isMySQL) {
                    pstmt.setInt(9, level);
                    pstmt.setInt(10, xp);
                    pstmt.setDouble(11, unpaidMoney);
                    pstmt.setInt(12, unpaidXp);
                    pstmt.setDouble(13, totalMoney);
                    pstmt.setInt(14, unpaidTasks);
                    pstmt.setInt(15, totalTasks);
                }
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save constructor progress for " + String.valueOf(uuid), (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> addUnpaidEarnings(UUID uuid, double money, int xp, int tasks) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.isMySQL ? "INSERT INTO ejobs_constructor_progress (uuid, level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks) VALUES (?, 1, 0, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE unpaid_money = unpaid_money + VALUES(unpaid_money), unpaid_xp = unpaid_xp + VALUES(unpaid_xp), total_money = total_money + VALUES(total_money), unpaid_tasks = unpaid_tasks + VALUES(unpaid_tasks), total_tasks = total_tasks + VALUES(total_tasks)" : "INSERT INTO ejobs_constructor_progress (uuid, level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks) VALUES (?, 1, 0, ?, ?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, total_money = total_money + ?, unpaid_tasks = unpaid_tasks + ?, total_tasks = total_tasks + ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setDouble(2, money);
                pstmt.setInt(3, xp);
                pstmt.setDouble(4, money);
                pstmt.setInt(5, tasks);
                pstmt.setInt(6, tasks);
                if (!SQLDialectHelper.isMySQL) {
                    pstmt.setDouble(7, money);
                    pstmt.setInt(8, xp);
                    pstmt.setDouble(9, money);
                    pstmt.setInt(10, tasks);
                    pstmt.setInt(11, tasks);
                }
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to add constructor earnings for " + String.valueOf(uuid), (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> addCompletedContractCareerTotals(UUID uuid, double moneyEarned, int tasksCount) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.isMySQL ? "INSERT INTO ejobs_constructor_progress (uuid, level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks) VALUES (?, 1, 0, 0.0, 0, ?, 0, ?) ON DUPLICATE KEY UPDATE total_money = total_money + VALUES(total_money), total_tasks = total_tasks + VALUES(total_tasks)" : "INSERT INTO ejobs_constructor_progress (uuid, level, xp, unpaid_money, unpaid_xp, total_money, unpaid_tasks, total_tasks) VALUES (?, 1, 0, 0.0, 0, ?, 0, ?) ON CONFLICT(uuid) DO UPDATE SET total_money = total_money + ?, total_tasks = total_tasks + ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setDouble(2, moneyEarned);
                pstmt.setInt(3, tasksCount);
                if (!SQLDialectHelper.isMySQL) {
                    pstmt.setDouble(4, moneyEarned);
                    pstmt.setInt(5, tasksCount);
                }
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to add constructor career totals for " + String.valueOf(uuid), (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> cleanOrphanedUnpaidEarnings(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_constructor_progress SET unpaid_xp = 0, unpaid_tasks = 0 WHERE uuid = ? AND unpaid_money <= 0.0";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to clean orphaned constructor unpaid earnings for " + String.valueOf(uuid), (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> claimUnpaidEarnings(UUID uuid, int newLevel, int newXp, double moneyClaimed, int xpClaimed, int tasksClaimed) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_constructor_progress SET level = ?, xp = ?, unpaid_money = MAX(0.0, unpaid_money - ?), unpaid_xp = MAX(0, unpaid_xp - ?), unpaid_tasks = MAX(0, unpaid_tasks - ?) WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setInt(1, newLevel);
                pstmt.setInt(2, newXp);
                pstmt.setDouble(3, moneyClaimed);
                pstmt.setInt(4, xpClaimed);
                pstmt.setInt(5, tasksClaimed);
                pstmt.setString(6, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to claim constructor earnings for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> rollbackConstructorPayout(UUID uuid, double money, int xp, int tasks) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "UPDATE ejobs_constructor_progress SET unpaid_money = unpaid_money + ?, unpaid_xp = unpaid_xp + ?, unpaid_tasks = unpaid_tasks + ? WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setDouble(1, money);
                pstmt.setInt(2, xp);
                pstmt.setInt(3, tasks);
                pstmt.setString(4, uuid.toString());
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to rollback constructor payout for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }

    public static CompletableFuture<List<JobDatabase.ConstructorZoneData>> loadConstructorZones() {
        return DatabaseManager.queryAsync(conn -> {
            ArrayList<JobDatabase.ConstructorZoneData> list = new ArrayList<JobDatabase.ConstructorZoneData>();
            String sql = "SELECT * FROM ejobs_constructor_zones";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                ResultSetMetaData meta = rs.getMetaData();
                boolean hasX1 = false;
                for (int i = 1; i <= meta.getColumnCount(); ++i) {
                    if (!"x1".equalsIgnoreCase(meta.getColumnName(i))) continue;
                    hasX1 = true;
                    break;
                }
                while (rs.next()) {
                    double z2;
                    double y2;
                    double x2;
                    double z1;
                    double y1;
                    double x1;
                    String name = rs.getString("name");
                    String world = rs.getString("world");
                    if (hasX1) {
                        x1 = rs.getDouble("x1");
                        y1 = rs.getDouble("y1");
                        z1 = rs.getDouble("z1");
                        x2 = rs.getDouble("x2");
                        y2 = rs.getDouble("y2");
                        z2 = rs.getDouble("z2");
                    } else {
                        double cx = 0.0;
                        double cy = 0.0;
                        double cz = 0.0;
                        double r = 30.0;
                        try {
                            cx = rs.getDouble("x");
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
                        try {
                            cy = rs.getDouble("y");
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
                        try {
                            cz = rs.getDouble("z");
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
                        try {
                            r = rs.getDouble("radius");
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
                        x1 = cx - r;
                        y1 = Math.max(0.0, cy - 20.0);
                        z1 = cz - r;
                        x2 = cx + r;
                        y2 = cy + 40.0;
                        z2 = cz + r;
                    }
                    list.add(new JobDatabase.ConstructorZoneData(name, world, x1, y1, z1, x2, y2, z2));
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to load constructor zones", (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return list;
        });
    }

    public static CompletableFuture<Void> saveConstructorZone(JobDatabase.ConstructorZoneData zone) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = SQLDialectHelper.isMySQL ? "INSERT INTO ejobs_constructor_zones (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE world = VALUES(world), x1 = VALUES(x1), y1 = VALUES(y1), z1 = VALUES(z1), x2 = VALUES(x2), y2 = VALUES(y2), z2 = VALUES(z2)" : "INSERT INTO ejobs_constructor_zones (name, world, x1, y1, z1, x2, y2, z2) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(name) DO UPDATE SET world = ?, x1 = ?, y1 = ?, z1 = ?, x2 = ?, y2 = ?, z2 = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, zone.name);
                pstmt.setString(2, zone.world);
                pstmt.setDouble(3, zone.x1);
                pstmt.setDouble(4, zone.y1);
                pstmt.setDouble(5, zone.z1);
                pstmt.setDouble(6, zone.x2);
                pstmt.setDouble(7, zone.y2);
                pstmt.setDouble(8, zone.z2);
                if (!SQLDialectHelper.isMySQL) {
                    pstmt.setString(9, zone.world);
                    pstmt.setDouble(10, zone.x1);
                    pstmt.setDouble(11, zone.y1);
                    pstmt.setDouble(12, zone.z1);
                    pstmt.setDouble(13, zone.x2);
                    pstmt.setDouble(14, zone.y2);
                    pstmt.setDouble(15, zone.z2);
                }
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save constructor zone: " + zone.name, (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Void> deleteConstructorZone(String name) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "DELETE FROM ejobs_constructor_zones WHERE name = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, name);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to delete constructor zone: " + name, (Throwable)e);
            }
            return null;
        });
    }
}
