package ro.solarstudios.flowcity.egk.ecapes.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.ecapes.ECapes;

public class ModDatabase {
    public static void init() {
        DatabaseManager.queryAsync(conn -> {
            try (Statement stmt = conn.createStatement();){
                stmt.execute("    CREATE TABLE IF NOT EXISTS ecapes_data (\n        player_uuid TEXT PRIMARY KEY,\n        active_cape_id TEXT NOT NULL,\n        updated_at BIGINT NOT NULL\n    )\n");
                stmt.execute("    CREATE TABLE IF NOT EXISTS ecapes_unlocked (\n        player_uuid TEXT,\n        cape_id TEXT,\n        unlocked_at BIGINT NOT NULL,\n        PRIMARY KEY (player_uuid, cape_id)\n    )\n");
            }
            catch (Exception e) {
                ECapes.LOGGER.error("Failed to init ecapes DB", (Throwable)e);
            }
            return null;
        });
    }

    public static CompletableFuture<Map<UUID, String>> getAllActiveCapes() {
        return DatabaseManager.queryAsync(conn -> {
            HashMap<UUID, String> capes = new HashMap<UUID, String>();
            String sql = "SELECT player_uuid, active_cape_id FROM ecapes_data";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery();){
                while (rs.next()) {
                    try {
                        UUID uuid = UUID.fromString(rs.getString("player_uuid"));
                        String capeId = rs.getString("active_cape_id");
                        capes.put(uuid, capeId);
                    }
                    catch (IllegalArgumentException illegalArgumentException) {}
                }
            }
            catch (Exception e) {
                ECapes.LOGGER.error("SQL Error in getAllActiveCapes", (Throwable)e);
            }
            return capes;
        });
    }

    public static CompletableFuture<Boolean> isCapeUnlocked(UUID playerUuid, String capeId) {
        return DatabaseManager.queryAsync(conn -> {
            /*
             * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
             * 
             * org.benf.cfr.reader.util.ConfusedCFRException: Tried to end blocks [1[TRYBLOCK]], but top level block is 6[CATCHBLOCK]
             *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.processEndingBlocks(Op04StructuredStatement.java:435)
             *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:484)
             *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement.createInitialStructuredBlock(Op03SimpleStatement.java:736)
             *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisInner(CodeAnalyser.java:850)
             *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisOrWrapFail(CodeAnalyser.java:278)
             *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysis(CodeAnalyser.java:201)
             *     at org.benf.cfr.reader.entities.attributes.AttributeCode.analyse(AttributeCode.java:94)
             *     at org.benf.cfr.reader.entities.Method.analyse(Method.java:531)
             *     at org.benf.cfr.reader.entities.ClassFile.analyseMid(ClassFile.java:1050)
             *     at org.benf.cfr.reader.entities.ClassFile.analyseTop(ClassFile.java:942)
             *     at org.benf.cfr.reader.Driver.doClass(Driver.java:84)
             *     at org.benf.cfr.reader.CfrDriverImpl.analyse(CfrDriverImpl.java:78)
             *     at org.benf.cfr.reader.Main.main(Main.java:54)
             */
            throw new IllegalStateException("Decompilation failed");
        });
    }

    public static CompletableFuture<Boolean> unlockCape(UUID playerUuid, String capeId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT OR IGNORE INTO ecapes_unlocked (player_uuid, cape_id, unlocked_at) VALUES (?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, playerUuid.toString());
                pstmt.setString(2, capeId);
                pstmt.setLong(3, System.currentTimeMillis() / 1000L);
                Boolean bl = pstmt.executeUpdate() > 0;
                return bl;
            }
            catch (Exception e) {
                ECapes.LOGGER.error("SQL Error in unlockCape", (Throwable)e);
                return false;
            }
        });
    }

    public static CompletableFuture<Boolean> updateActiveCape(UUID playerUuid, String capeId) {
        return DatabaseManager.queryAsync(conn -> {
            String sql = "INSERT INTO ecapes_data (player_uuid, active_cape_id, updated_at) VALUES (?, ?, ?) ON CONFLICT(player_uuid) DO UPDATE SET active_cape_id = excluded.active_cape_id, updated_at = excluded.updated_at";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);){
                pstmt.setString(1, playerUuid.toString());
                pstmt.setString(2, capeId);
                pstmt.setLong(3, System.currentTimeMillis() / 1000L);
                Boolean bl = pstmt.executeUpdate() > 0;
                return bl;
            }
            catch (Exception e) {
                ECapes.LOGGER.error("SQL Error in updateActiveCape", (Throwable)e);
                return false;
            }
        });
    }
}
