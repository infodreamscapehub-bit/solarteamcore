package ro.solarstudios.flowcity.egk.jobs.core.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class CocaDatabase {
    public static CompletableFuture<JobDatabase.CocaProgress> getProgress(UUID uuid) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "SELECT level, xp FROM ejobs_coca_progress WHERE uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return new JobDatabase.CocaProgress(1, 0);
                    JobDatabase.CocaProgress cocaProgress = new JobDatabase.CocaProgress(rs.getInt("level"), rs.getInt("xp"));
                    return cocaProgress;
                }
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to fetch coca progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
        });
    }

    public static CompletableFuture<Void> saveProgress(UUID uuid, int level, int xp) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ejobs_coca_progress (uuid, level, xp) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET level = ?, xp = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setInt(2, level);
                pstmt.setInt(3, xp);
                pstmt.setInt(4, level);
                pstmt.setInt(5, xp);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                EJobs.LOGGER.error("Failed to save coca progress for " + String.valueOf(uuid), (Throwable)e);
                throw new RuntimeException("Database error occurred", e);
            }
            return null;
        });
    }
}
